import json
import os
import time
from datetime import datetime, timezone

import pika
from pymongo import MongoClient

MONGODB_URI = os.getenv("MONGODB_URI", "mongodb://localhost:27017")
MONGODB_DATABASE = os.getenv("MONGODB_DATABASE", "notification_db")
USER_ID = "demo"

RABBIT_HOST = os.getenv("RABBIT_HOST", "localhost")
RABBIT_PORT = int(os.getenv("RABBIT_PORT", "5672"))
RABBIT_USER = os.getenv("RABBIT_USER", "guest")
RABBIT_PASSWORD = os.getenv("RABBIT_PASSWORD", "guest")

# Atelier : station-service envoie du texte directement dans cette file.
STATION_QUEUE = "stationQueue"

# Exchange commun MeteoWatch : memes parametres que le TopicExchange declare par Spring.
EXCHANGE = "meteowatch.events"
ALERT_QUEUE = "alertQueue"
RK_ALERT_TRIGGERED = "alert.triggered"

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


def construire_notification_alerte(evenement):
    """Transforme un evenement alert.triggered (JSON d'alert-service) en notification."""
    if not isinstance(evenement, dict):
        raise ValueError("l'evenement doit etre un objet JSON")
    niveau = evenement.get("niveau") or "inconnu"
    titre = evenement.get("titre") or "Alerte météo"
    description = evenement.get("description") or ""
    return {
        "userId": USER_ID,
        "alertId": evenement.get("alerteId"),
        "title": f"Alerte {niveau} : {titre}",
        "message": description or titre,
        "channel": "PUSH",
        "read": False,
        "createdAt": datetime.now(timezone.utc),
        "readAt": None,
    }


def recevoir_alerte(channel, method, properties, body):
    try:
        evenement = json.loads(body.decode("utf-8"))
        notification = construire_notification_alerte(evenement)
    except (UnicodeDecodeError, ValueError) as erreur:
        # Message illisible : le remettre en file le ferait tourner en boucle.
        print("Message alert.triggered invalide, rejeté :", erreur, "-", body[:200], flush=True)
        channel.basic_nack(delivery_tag=method.delivery_tag, requeue=False)
        return

    print("Alerte reçue :", evenement, flush=True)
    try:
        notifications.insert_one(notification)
        channel.basic_ack(delivery_tag=method.delivery_tag)
        print("Notification d'alerte enregistrée", flush=True)
    except Exception as erreur:
        print("Erreur d'enregistrement :", erreur, flush=True)
        time.sleep(5)
        channel.basic_nack(delivery_tag=method.delivery_tag, requeue=True)


def demarrer_consumer():
    credentials = pika.PlainCredentials(RABBIT_USER, RABBIT_PASSWORD)
    parameters = pika.ConnectionParameters(
        host=RABBIT_HOST, port=RABBIT_PORT, credentials=credentials
    )
    connection = pika.BlockingConnection(parameters)
    channel = connection.channel()

    channel.queue_declare(queue=STATION_QUEUE, durable=True)
    channel.basic_consume(queue=STATION_QUEUE, on_message_callback=recevoir)

    channel.exchange_declare(exchange=EXCHANGE, exchange_type="topic", durable=True)
    channel.queue_declare(queue=ALERT_QUEUE, durable=True)
    channel.queue_bind(queue=ALERT_QUEUE, exchange=EXCHANGE, routing_key=RK_ALERT_TRIGGERED)
    channel.basic_consume(queue=ALERT_QUEUE, on_message_callback=recevoir_alerte)

    print("En attente des messages...", flush=True)
    channel.start_consuming()


if __name__ == "__main__":
    demarrer_consumer()
