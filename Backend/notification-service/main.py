import os
import threading
from collections.abc import AsyncIterator
from contextlib import asynccontextmanager
from datetime import datetime, timezone
from typing import Annotated, Any, Literal

import uvicorn
from bson import ObjectId
from bson.errors import InvalidId
from fastapi import Depends, FastAPI, Header, HTTPException, Path, Query, Request, status
from fastapi.encoders import jsonable_encoder
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from pydantic import BaseModel, ConfigDict, Field
from pymongo import ASCENDING, DESCENDING, AsyncMongoClient, ReturnDocument
from py_eureka_client.eureka_client import EurekaClient
from consumer import demarrer_consumer

SERVICE_NAME = "NOTIFICATION"
PORT = int(os.getenv("PORT", "8086"))
EUREKA_SERVER = os.getenv("EUREKA_SERVER", "http://localhost:8761/eureka")
EUREKA_INSTANCE_HOST = os.getenv("EUREKA_INSTANCE_HOST", "127.0.0.1")
MONGODB_URI = os.getenv("MONGODB_URI", "mongodb://localhost:27017")
MONGODB_DATABASE = os.getenv("MONGODB_DATABASE", "notification_db")


class NotificationResponse(BaseModel):
    model_config = ConfigDict(populate_by_name=True)

    id: str
    title: str
    message: str
    channel: Literal["EMAIL", "PUSH"]
    read: bool
    created_at: datetime = Field(alias="createdAt")
    read_at: datetime | None = Field(default=None, alias="readAt")


class UnreadCountResponse(BaseModel):
    count: int


class TemplateInput(BaseModel):
    name: str = Field(min_length=1, max_length=100)
    subject: str | None = Field(default=None, max_length=200)
    body: str = Field(min_length=1)
    channel: Literal["EMAIL", "PUSH"]


class TemplateResponse(BaseModel):
    model_config = ConfigDict(populate_by_name=True)

    id: str
    name: str
    subject: str | None = None
    body: str
    channel: Literal["EMAIL", "PUSH"]
    created_at: datetime = Field(alias="createdAt")
    updated_at: datetime = Field(alias="updatedAt")


def _serialize_document(document: dict[str, Any]) -> dict[str, Any]:
    serialized = dict(document)
    serialized["id"] = str(serialized.pop("_id"))
    return serialized


def _object_id(value: str) -> ObjectId:
    try:
        return ObjectId(value)
    except (InvalidId, TypeError):
        raise HTTPException(status_code=404, detail="Resource not found") from None


def _current_user_id(
    x_user_id: Annotated[
        str | None,
        Header(
            alias="X-User-Id",
            description="Demo-only identity header; replace with verified authentication.",
        ),
    ] = None,
) -> str:
    if x_user_id is None or not x_user_id.strip():
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="X-User-Id header is required",
        )
    return x_user_id.strip()


@asynccontextmanager
async def lifespan(app: FastAPI) -> AsyncIterator[None]:
    mongo_client = AsyncMongoClient(MONGODB_URI)
    database = mongo_client[MONGODB_DATABASE]
    eureka_client = EurekaClient(
        eureka_server=EUREKA_SERVER,
        app_name=SERVICE_NAME,
        instance_port=PORT,
        instance_host=EUREKA_INSTANCE_HOST,
    )
    eureka_started = False

    try:
        await mongo_client.admin.command("ping")
        await database.notifications.create_index(
            [
                ("userId", ASCENDING),
                ("read", ASCENDING),
                ("createdAt", DESCENDING),
            ],
            name="notifications_by_user_read_date",
        )
        app.state.database = database
        await eureka_client.start()
        eureka_started = True
        threading.Thread(target=demarrer_consumer, daemon=True).start()
        yield
    finally:
        try:
            if eureka_started:
                await eureka_client.stop()
        finally:
            await mongo_client.close()


app = FastAPI(
    title="MeteoWatch Notification Service",
    description=(
        "Notification and template APIs. Notification endpoints use the "
        "demo-only X-User-Id header to identify the current user."
    ),
    version="1.0.0",
    lifespan=lifespan,
)


@app.exception_handler(RequestValidationError)
async def validation_error_handler(
    request: Request,
    exception: RequestValidationError,
) -> JSONResponse:
    return JSONResponse(
        status_code=status.HTTP_400_BAD_REQUEST,
        content={"detail": jsonable_encoder(exception.errors())},
    )


@app.get(
    "/api/notifications/me",
    response_model=list[NotificationResponse],
    tags=["Notifications"],
    summary="List my notifications",
    responses={401: {"description": "Missing X-User-Id header"}},
)
async def list_my_notifications(
    request: Request,
    user_id: Annotated[str, Depends(_current_user_id)],
    read: bool | None = Query(default=None, description="Filter by read status."),
) -> list[NotificationResponse]:
    query: dict[str, Any] = {"userId": user_id}
    if read is not None:
        query["read"] = read

    cursor = request.app.state.database.notifications.find(query).sort(
        "createdAt", DESCENDING
    )
    documents = await cursor.to_list(length=None)
    return [
        NotificationResponse.model_validate(_serialize_document(document))
        for document in documents
    ]


@app.patch(
    "/api/notifications/{id}/read",
    response_model=NotificationResponse,
    tags=["Notifications"],
    summary="Mark a notification as read",
    responses={
        401: {"description": "Missing X-User-Id header"},
        404: {"description": "Notification not found"},
    },
)
async def mark_notification_read(
    notification_id: Annotated[str, Path(alias="id")],
    request: Request,
    user_id: Annotated[str, Depends(_current_user_id)],
) -> NotificationResponse:
    document = await request.app.state.database.notifications.find_one_and_update(
        {"_id": _object_id(notification_id), "userId": user_id},
        {"$set": {"read": True, "readAt": datetime.now(timezone.utc)}},
        return_document=ReturnDocument.AFTER,
    )
    if document is None:
        raise HTTPException(status_code=404, detail="Notification not found")
    return NotificationResponse.model_validate(_serialize_document(document))


@app.get(
    "/api/notifications/me/unread-count",
    response_model=UnreadCountResponse,
    tags=["Notifications"],
    summary="Count my unread notifications",
    responses={401: {"description": "Missing X-User-Id header"}},
)
async def unread_notification_count(
    request: Request,
    user_id: Annotated[str, Depends(_current_user_id)],
) -> UnreadCountResponse:
    count = await request.app.state.database.notifications.count_documents(
        {"userId": user_id, "read": False}
    )
    return UnreadCountResponse(count=count)


@app.post(
    "/api/templates",
    response_model=TemplateResponse,
    status_code=status.HTTP_201_CREATED,
    tags=["Templates"],
    summary="Create a notification template",
    responses={400: {"description": "Invalid template"}},
)
async def create_template(
    template: TemplateInput,
    request: Request,
) -> TemplateResponse:
    now = datetime.now(timezone.utc)
    document = template.model_dump()
    document.update({"createdAt": now, "updatedAt": now})
    result = await request.app.state.database.templates.insert_one(document)
    document["_id"] = result.inserted_id
    return TemplateResponse.model_validate(_serialize_document(document))


@app.get(
    "/api/templates",
    response_model=list[TemplateResponse],
    tags=["Templates"],
    summary="List notification templates",
)
async def list_templates(request: Request) -> list[TemplateResponse]:
    cursor = request.app.state.database.templates.find().sort("name", ASCENDING)
    documents = await cursor.to_list(length=None)
    return [
        TemplateResponse.model_validate(_serialize_document(document))
        for document in documents
    ]


@app.put(
    "/api/templates/{id}",
    response_model=TemplateResponse,
    tags=["Templates"],
    summary="Update a notification template",
    responses={
        400: {"description": "Invalid template"},
        404: {"description": "Template not found"},
    },
)
async def update_template(
    template_id: Annotated[str, Path(alias="id")],
    template: TemplateInput,
    request: Request,
) -> TemplateResponse:
    document = await request.app.state.database.templates.find_one_and_update(
        {"_id": _object_id(template_id)},
        {"$set": {**template.model_dump(), "updatedAt": datetime.now(timezone.utc)}},
        return_document=ReturnDocument.AFTER,
    )
    if document is None:
        raise HTTPException(status_code=404, detail="Template not found")
    return TemplateResponse.model_validate(_serialize_document(document))


@app.delete(
    "/api/templates/{id}",
    status_code=status.HTTP_204_NO_CONTENT,
    tags=["Templates"],
    summary="Delete a notification template",
    responses={404: {"description": "Template not found"}},
)
async def delete_template(
    template_id: Annotated[str, Path(alias="id")],
    request: Request,
) -> None:
    result = await request.app.state.database.templates.delete_one(
        {"_id": _object_id(template_id)}
    )
    if result.deleted_count == 0:
        raise HTTPException(status_code=404, detail="Template not found")


@app.get("/api/notifications/hello", tags=["Notifications"])
async def hello() -> dict[str, str]:
    return {"message": "Hello from Notification Service"}


if __name__ == "__main__":
    uvicorn.run(app, host="0.0.0.0", port=PORT)
