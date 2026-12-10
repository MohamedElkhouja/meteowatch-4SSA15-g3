import pika


def recevoir(channel, method, properties, body):
    print("Message reçu :", body.decode("utf-8"), flush=True)
    channel.basic_ack(delivery_tag=method.delivery_tag)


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