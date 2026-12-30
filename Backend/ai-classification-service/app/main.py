"""Service Classification IA (MS5 partagé, technologie avancée) : Python FastAPI."""
import logging
import os
from contextlib import asynccontextmanager

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from .classifier import MODEL_VERSION, REVIEW_THRESHOLD, classify
from .messaging import Consumer
from .store import ClassificationStore

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s [%(name)s] %(message)s")
log = logging.getLogger("ai")

PORT = int(os.getenv("PORT", "8085"))
state: dict = {}


async def register_in_eureka():
    if os.getenv("EUREKA_ENABLED", "true").lower() != "true":
        return
    import py_eureka_client.eureka_client as eureka
    host = os.getenv("EUREKA_INSTANCE_HOSTNAME", "localhost")
    try:
        await eureka.init_async(
            eureka_server=f"http://{os.getenv('GATEWAY_HOST', 'localhost')}:18761/eureka",
            app_name="ai-classification-service", instance_host=host, instance_port=PORT,
            instance_id=f"ai-classification-service:{PORT}",
            status_page_url=f"http://{host}:{PORT}/docs", health_check_url=f"http://{host}:{PORT}/api/ai/health",
            renewal_interval_in_secs=10, duration_in_secs=30)
        log.info("Enregistré dans Eureka")
    except Exception as e:  # noqa: BLE001
        log.warning("Eureka injoignable : %s", e)


@asynccontextmanager
async def lifespan(_app: FastAPI):
    state["store"] = ClassificationStore()
    if os.getenv("RABBIT_ENABLED", "true").lower() == "true":
        state["consumer"] = Consumer(state["store"])
        state["consumer"].start()
    await register_in_eureka()
    yield


app = FastAPI(title="CityFix · Service Classification IA", version="0.1.0", lifespan=lifespan,
              description="Détecte la catégorie et la priorité d'un signalement. "
                          "Écoute report.created et publie report.classified.")

KEYCLOAK_ISSUER = os.getenv("KEYCLOAK_ISSUER", "http://localhost:8180/realms/cityfix")


def _openapi_with_keycloak():
    """Bouton « Authorize » de Swagger : token Keycloak, vérifié par l'API Gateway."""
    if app.openapi_schema:
        return app.openapi_schema
    from fastapi.openapi.utils import get_openapi
    schema = get_openapi(title=app.title, version=app.version, description=app.description, routes=app.routes)
    schema.setdefault("components", {})["securitySchemes"] = {"keycloak": {
        "type": "oauth2",
        "description": "Comptes de test : citizen / citizen123, agent / agent123, admin / admin123",
        "flows": {"password": {"tokenUrl": f"{KEYCLOAK_ISSUER}/protocol/openid-connect/token", "scopes": {}}}}}
    schema["security"] = [{"keycloak": []}]
    app.openapi_schema = schema
    return schema


app.openapi = _openapi_with_keycloak


class ClassifyRequest(BaseModel):
    title: str = Field(min_length=1, max_length=120, examples=["Lampadaire éteint"])
    description: str = Field(default="", max_length=2000, examples=["Rue noire la nuit près de l'école"])
    category: str | None = Field(default=None, description="Catégorie choisie par le citoyen (indice)")


@app.post("/api/ai/classify", tags=["Classification"], summary="Suggestion en direct (sans enregistrer)")
def classify_now(req: ClassifyRequest):
    return classify(req.title, req.description, req.category).to_dict()


@app.get("/api/ai/classifications/{report_id}", tags=["Classification"])
def get_classification(report_id: str):
    doc = state["store"].get(report_id)
    if doc is None:
        raise HTTPException(404, f"Aucune classification pour le signalement {report_id}")
    return doc


@app.get("/api/ai/review-queue", tags=["Classification"], summary=f"Confiance < {REVIEW_THRESHOLD}")
def review_queue():
    return state["store"].review_queue()


@app.get("/api/ai/models/current", tags=["Modèle"])
def current_model():
    return {"version": MODEL_VERSION, "type": "text (keywords)", "reviewThreshold": REVIEW_THRESHOLD}


@app.get("/api/ai/health", tags=["Modèle"])
def health():
    consumer = state.get("consumer")
    return {"status": "UP", "rabbitmq": "UP" if consumer and consumer.connected else "DOWN"}
