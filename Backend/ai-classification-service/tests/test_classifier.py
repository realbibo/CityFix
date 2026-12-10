import json

from fastapi.testclient import TestClient

from app.classifier import classify
from app.messaging import handle


def test_detects_category_from_french_text():
    assert classify("Nid-de-poule", "Grand trou sur la chaussée").category == "ROADS"
    assert classify("Lampadaire éteint", "La rue est noire").category == "LIGHTING"
    assert classify("Fuite d'eau", "La canalisation déborde").category == "WATER"
    assert classify("Dépôt sauvage", "Des sacs de déchets partout").category == "WASTE"
    assert classify("Arbre tombé", "Une grosse branche dans le parc").category == "GREEN"


def test_priority_rises_with_danger_words():
    assert classify("Trou", "Accident hier, un cycliste blessé").priority == "CRITICAL"
    assert classify("Trou dangereux", "Devant l'école").priority == "HIGH"
    assert classify("Trou", "Sur la route").priority == "MEDIUM"


def test_unclear_text_goes_to_manual_review():
    result = classify("Problème", "Venez voir s'il vous plaît")
    assert result.needsReview is True
    assert result.confidence < 0.6


def test_department_matches_category():
    r = classify("Lampadaire", "éteint")
    assert r.departmentCode == r.category


class FakeStore:
    def __init__(self):
        self.saved = {}

    def save(self, rid, data):
        self.saved[rid] = data


def test_report_created_event_becomes_report_classified():
    store = FakeStore()
    out = handle(json.dumps({"reportId": "r1", "title": "Fuite d'eau", "description": "rue inondée"}).encode(), store)
    assert out["reportId"] == "r1" and out["category"] == "WATER"
    assert "r1" in store.saved


def test_api_classify(monkeypatch):
    monkeypatch.setenv("RABBIT_ENABLED", "false")
    monkeypatch.setenv("EUREKA_ENABLED", "false")
    monkeypatch.setenv("MONGO_URI", "mongodb://localhost:1/cityfix_ai")
    from app.main import app
    with TestClient(app) as client:
        r = client.post("/api/ai/classify", json={"title": "Lampadaire éteint", "description": "près de l'école"})
        assert r.status_code == 200
        assert r.json()["category"] == "LIGHTING" and r.json()["priority"] == "HIGH"
        assert client.post("/api/ai/classify", json={"title": ""}).status_code == 422
        assert client.get("/api/ai/classifications/unknown").status_code == 404
