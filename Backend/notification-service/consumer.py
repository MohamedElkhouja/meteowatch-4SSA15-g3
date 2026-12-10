import os
import time
from datetime import datetime, timezone

import pika
from pymongo import MongoClient

MONGODB_URI = os.getenv("MONGODB_URI", "mongodb://localhost:27017")
MONGODB_DATABASE = os.getenv("MONGODB_DATABASE", "notification_db")
USER_ID = "demo"

notifications = MongoClient(MONGODB_URI)[MONGODB_DATABASE].notifications


def recevoir(channel, method, properties, body):
    try:
        message = body.decode("utf-8", errors="replace")
        print("Message reçu :", message, flush=True)
        notifications.insert_one(
            {
                "userId": USER_ID,
                "title": "Nouvelle station",
                "message": message,
                "channel": "PUSH",
                "read": False,
                "createdAt": datetime.now(timezone.utc),
                "readAt": None,
            }
        )
        channel.basic_ack(delivery_tag=method.delivery_tag)
        print("Notification enregistrée", flush=True)
    except Exception as erreur:
        print("Erreur d'enregistrement :", erreur, flush=True)
        time.sleep(5)
        channel.basic_nack(delivery_tag=method.delivery_tag, requeue=True)


def demarrer_consumer():
    credentials = pika.PlainCredentials("guest", "guest")
    parameters = pika.ConnectionParameters(
        host="localhost", port=5672, credentials=credentials
    )
    connection = pika.BlockingConnection(parameters)
    channel = connection.channel()
    channel.queue_declare(queue="stationQueue", durable=True)
    channel.basic_consume(queue="stationQueue", on_message_callback=recevoir)
    print("En attente des messages...", flush=True)
    channel.start_consuming()


if __name__ == "__main__":
    demarrer_consumer()