import copy
import unittest
from datetime import datetime, timezone
from types import SimpleNamespace
from unittest.mock import AsyncMock, patch

from bson import ObjectId
from fastapi.testclient import TestClient

from main import (
    EUREKA_INSTANCE_HOST,
    EUREKA_SERVER,
    MONGODB_DATABASE,
    MONGODB_URI,
    PORT,
    SERVICE_NAME,
    app,
)


class FakeCursor:
    def __init__(self, documents: list[dict]) -> None:
        self.documents = documents

    def sort(self, key: str, direction: int) -> "FakeCursor":
        self.documents.sort(
            key=lambda document: document.get(key),
            reverse=direction < 0,
        )
        return self

    async def to_list(self, length: int | None = None) -> list[dict]:
        documents = self.documents if length is None else self.documents[:length]
        return copy.deepcopy(documents)


class FakeCollection:
    def __init__(self) -> None:
        self.documents: list[dict] = []
        self.create_index = AsyncMock()

    def find(self, query: dict | None = None) -> FakeCursor:
        query = query or {}
        return FakeCursor(
            [
                document
                for document in self.documents
                if all(document.get(key) == value for key, value in query.items())
            ]
        )

    async def count_documents(self, query: dict) -> int:
        return len(self.find(query).documents)

    async def find_one_and_update(
        self,
        query: dict,
        update: dict,
        return_document: object = None,
    ) -> dict | None:
        for document in self.documents:
            if all(document.get(key) == value for key, value in query.items()):
                document.update(update["$set"])
                return copy.deepcopy(document)
        return None

    async def insert_one(self, document: dict) -> SimpleNamespace:
        inserted = copy.deepcopy(document)
        inserted["_id"] = ObjectId()
        self.documents.append(inserted)
        return SimpleNamespace(inserted_id=inserted["_id"])

    async def delete_one(self, query: dict) -> SimpleNamespace:
        for index, document in enumerate(self.documents):
            if all(document.get(key) == value for key, value in query.items()):
                self.documents.pop(index)
                return SimpleNamespace(deleted_count=1)
        return SimpleNamespace(deleted_count=0)


class FakeDatabase:
    def __init__(self) -> None:
        self.notifications = FakeCollection()
        self.templates = FakeCollection()

    def __getitem__(self, name: str) -> FakeCollection:
        return getattr(self, name)


class FakeMongoClient:
    def __init__(self) -> None:
        self.database = FakeDatabase()
        self.admin = SimpleNamespace(command=AsyncMock())
        self.close = AsyncMock()

    def __getitem__(self, name: str) -> FakeDatabase:
        self.database_name = name
        return self.database


class NotificationServiceTests(unittest.TestCase):
    def setUp(self) -> None:
        self.mongo = FakeMongoClient()
        self.mongo_factory = patch("main.AsyncMongoClient", return_value=self.mongo)
        self.eureka_factory = patch("main.EurekaClient")
        self.mongo_factory_mock = self.mongo_factory.start()
        self.eureka_factory_mock = self.eureka_factory.start()
        self.eureka_client = self.eureka_factory_mock.return_value
        self.eureka_client.start = AsyncMock()
        self.eureka_client.stop = AsyncMock()
        self.client = TestClient(app)
        self.client.__enter__()

    def tearDown(self) -> None:
        self.client.__exit__(None, None, None)
        self.mongo_factory.stop()
        self.eureka_factory.stop()

    def test_clients_connect_to_mongodb_and_register_with_eureka(self) -> None:
        self.mongo_factory_mock.assert_called_once_with(MONGODB_URI)
        self.assertEqual(self.mongo.database_name, MONGODB_DATABASE)
        self.mongo.admin.command.assert_awaited_once_with("ping")
        self.mongo.database.notifications.create_index.assert_awaited_once()
        self.eureka_factory_mock.assert_called_once_with(
            eureka_server=EUREKA_SERVER,
            app_name=SERVICE_NAME,
            instance_port=PORT,
            instance_host=EUREKA_INSTANCE_HOST,
        )
        self.eureka_client.start.assert_awaited_once()

    def test_notification_routes_require_user_and_only_return_own_records(self) -> None:
        created_at = datetime.now(timezone.utc)
        alice_notification = {
            "_id": ObjectId(),
            "userId": "alice",
            "title": "Alert",
            "message": "Rain expected",
            "channel": "PUSH",
            "read": False,
            "createdAt": created_at,
        }
        bob_notification = {
            **alice_notification,
            "_id": ObjectId(),
            "userId": "bob",
        }
        self.mongo.database.notifications.documents.extend(
            [alice_notification, bob_notification]
        )

        unauthenticated = self.client.get("/api/notifications/me")
        own_notifications = self.client.get(
            "/api/notifications/me?read=false",
            headers={"X-User-Id": "alice"},
        )
        unread_count = self.client.get(
            "/api/notifications/me/unread-count",
            headers={"X-User-Id": "alice"},
        )

        self.assertEqual(unauthenticated.status_code, 401)
        self.assertEqual(own_notifications.status_code, 200)
        self.assertEqual(len(own_notifications.json()), 1)
        self.assertEqual(own_notifications.json()[0]["title"], "Alert")
        self.assertEqual(unread_count.json(), {"count": 1})

    def test_mark_read_is_scoped_to_the_current_user(self) -> None:
        notification_id = ObjectId()
        self.mongo.database.notifications.documents.append(
            {
                "_id": notification_id,
                "userId": "alice",
                "title": "Alert",
                "message": "Rain expected",
                "channel": "EMAIL",
                "read": False,
                "createdAt": datetime.now(timezone.utc),
            }
        )

        response = self.client.patch(
            f"/api/notifications/{notification_id}/read",
            headers={"X-User-Id": "alice"},
        )
        other_user_response = self.client.patch(
            f"/api/notifications/{notification_id}/read",
            headers={"X-User-Id": "bob"},
        )

        self.assertEqual(response.status_code, 200)
        self.assertTrue(response.json()["read"])
        self.assertEqual(other_user_response.status_code, 404)

    def test_template_crud_and_invalid_input(self) -> None:
        payload = {
            "name": "Rain alert",
            "subject": "Weather alert",
            "body": "Rain is expected in your region.",
            "channel": "EMAIL",
        }
        created = self.client.post("/api/templates", json=payload)

        self.assertEqual(created.status_code, 201)
        template_id = created.json()["id"]
        self.assertEqual(
            self.client.get("/api/templates").json()[0]["name"],
            "Rain alert",
        )

        updated_payload = {**payload, "name": "Updated rain alert"}
        updated = self.client.put(
            f"/api/templates/{template_id}",
            json=updated_payload,
        )
        self.assertEqual(updated.status_code, 200)
        self.assertEqual(updated.json()["name"], "Updated rain alert")

        invalid = self.client.post("/api/templates", json={"name": ""})
        self.assertEqual(invalid.status_code, 400)
        self.assertEqual(
            self.client.delete(f"/api/templates/{template_id}").status_code,
            204,
        )
        self.assertEqual(
            self.client.delete(f"/api/templates/{template_id}").status_code,
            404,
        )

    def test_openapi_lists_all_requested_routes(self) -> None:
        paths = self.client.get("/openapi.json").json()["paths"]
        expected_methods = [
            ("/api/notifications/me", "get"),
            ("/api/notifications/{id}/read", "patch"),
            ("/api/notifications/me/unread-count", "get"),
            ("/api/templates", "post"),
            ("/api/templates", "get"),
            ("/api/templates/{id}", "put"),
            ("/api/templates/{id}", "delete"),
        ]

        for path, method in expected_methods:
            self.assertIn(method, paths[path])


if __name__ == "__main__":
    unittest.main()
