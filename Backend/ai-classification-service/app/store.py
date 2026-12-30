"""Stockage des classifications dans MongoDB (base cityfix_ai).
Si MongoDB est injoignable, le service continue avec un stockage en mémoire."""
import logging
import os
from datetime import datetime, timezone

from pymongo import MongoClient

log = logging.getLogger("ai.store")


class ClassificationStore:
    def __init__(self):
        self._memory: dict[str, dict] = {}
        self._col = None
        try:
            client = MongoClient(os.getenv("MONGO_URI", "mongodb://localhost:27017/cityfix_ai"),
                                 serverSelectionTimeoutMS=3000)
            client.admin.command("ping")
            self._col = client.get_default_database("cityfix_ai")["classifications"]
            self._col.create_index("reportId", unique=True)
            log.info("MongoDB connecté")
        except Exception as e:  # noqa: BLE001
            log.warning("MongoDB indisponible (%s) : stockage en mémoire", e)

    def save(self, report_id: str, data: dict) -> dict:
        doc = {**data, "reportId": report_id, "classifiedAt": datetime.now(timezone.utc).isoformat()}
        if self._col is not None:
            self._col.replace_one({"reportId": report_id}, doc, upsert=True)
        else:
            self._memory[report_id] = doc
        return doc

    def get(self, report_id: str) -> dict | None:
        if self._col is not None:
            return self._col.find_one({"reportId": report_id}, {"_id": 0})
        return self._memory.get(report_id)

    def review_queue(self) -> list[dict]:
        if self._col is not None:
            return list(self._col.find({"needsReview": True}, {"_id": 0}).limit(100))
        return [d for d in self._memory.values() if d.get("needsReview")]
