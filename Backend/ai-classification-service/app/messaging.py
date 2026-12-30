"""Consommateur RabbitMQ : report.created → classification → report.classified.

Un thread dédié, reconnexion automatique si RabbitMQ redémarre.
Un message illisible est rejeté sans requeue : il part dans la dead-letter queue.
"""
import json
import logging
import os
import threading
import time

import pika

from .classifier import classify

log = logging.getLogger("ai.messaging")

EXCHANGE = "cityfix.events"
DLX = "cityfix.dlx"
QUEUE = "ai-classification-service.events"
IN_KEY = "report.created"
OUT_KEY = "report.classified"


def _params():
    creds = pika.PlainCredentials(os.getenv("RABBIT_USER", "cityfix"), os.getenv("RABBIT_PASS", "cityfix"))
    return pika.ConnectionParameters(host=os.getenv("GATEWAY_HOST", "localhost"), port=15673, credentials=creds,
                                     heartbeat=30)


def handle(body: bytes, store) -> dict:
    """Traite un ReportCreated et renvoie l'événement ReportClassified à publier."""
    event = json.loads(body)
    report_id = event["reportId"]
    result = classify(event.get("title", ""), event.get("description", ""), event.get("category"))
    store.save(report_id, result.to_dict())
    return {"reportId": report_id, **result.to_dict()}


class Consumer(threading.Thread):
    def __init__(self, store):
        super().__init__(daemon=True, name="rabbit-consumer")
        self.store = store
        self.connected = False

    def run(self):
        while True:
            try:
                conn = pika.BlockingConnection(_params())
                ch = conn.channel()
                # mêmes arguments que docker/rabbitmq/definitions.json (déclaration idempotente)
                ch.exchange_declare(EXCHANGE, "topic", durable=True)
                ch.exchange_declare(DLX, "fanout", durable=True)
                ch.queue_declare(QUEUE, durable=True,
                                 arguments={"x-dead-letter-exchange": DLX, "x-queue-type": "classic"})
                ch.queue_bind(QUEUE, EXCHANGE, IN_KEY)
                ch.basic_qos(prefetch_count=10)
                ch.basic_consume(QUEUE, self._on_message)
                self.connected = True
                log.info("En écoute sur %s (%s)", QUEUE, IN_KEY)
                ch.start_consuming()
            except Exception as e:  # noqa: BLE001
                self.connected = False
                log.warning("RabbitMQ indisponible (%s), nouvel essai dans 5 s", e)
                time.sleep(5)

    def _on_message(self, ch, method, _props, body):
        try:
            out = handle(body, self.store)
        except Exception as e:  # noqa: BLE001
            log.error("Message illisible, envoyé en dead-letter : %s", e)
            ch.basic_nack(method.delivery_tag, requeue=False)
            return
        ch.basic_publish(EXCHANGE, OUT_KEY, json.dumps(out).encode(),
                         pika.BasicProperties(content_type="application/json", delivery_mode=2))
        ch.basic_ack(method.delivery_tag)
        log.info("Signalement %s classé %s / %s (confiance %.2f)", out["reportId"], out["category"],
                 out["priority"], out["confidence"])
