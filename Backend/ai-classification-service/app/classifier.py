"""Classification d'un signalement : catégorie, priorité, département.

Version 1 : modèle à règles (mots-clés pondérés, français + anglais).
Il sera remplacé par un modèle ML entraîné (même interface classify()).
"""
import re
import unicodedata
from dataclasses import dataclass, asdict

MODEL_VERSION = "rules-v1"
REVIEW_THRESHOLD = 0.6  # en dessous : revue manuelle par un administrateur

KEYWORDS = {
    "ROADS": ["nid de poule", "nid-de-poule", "trou", "chaussee", "route", "trottoir", "asphalte",
              "goudron", "pothole", "road", "fissure", "dos d ane", "panneau", "feu rouge"],
    "LIGHTING": ["lampadaire", "eclairage", "lumiere", "ampoule", "eteint", "noir", "streetlight",
                 "lamp", "light", "poteau electrique"],
    "WASTE": ["dechet", "ordure", "poubelle", "sac", "decharge", "depot sauvage", "odeur", "trash",
              "garbage", "benne", "encombrant"],
    "WATER": ["fuite", "eau", "canalisation", "inonde", "inondation", "egout", "bouche", "tuyau",
              "leak", "water", "flood", "sewer"],
    "GREEN": ["arbre", "branche", "parc", "jardin", "pelouse", "herbe", "espace vert", "tree",
              "park", "grass", "haie"],
}

# Mots qui signalent un danger : ils font monter la priorité
CRITICAL_WORDS = ["accident", "blesse", "electrocution", "effondre", "danger de mort", "injured"]
HIGH_WORDS = ["dangereux", "danger", "ecole", "enfant", "urgent", "hopital", "nuit", "dangerous", "school"]
LOW_WORDS = ["leger", "petit", "esthetique", "minor"]


@dataclass
class Classification:
    category: str
    priority: str
    departmentCode: str
    confidence: float
    needsReview: bool
    modelVersion: str = MODEL_VERSION

    def to_dict(self):
        return asdict(self)


def _normalize(text: str) -> str:
    text = unicodedata.normalize("NFD", text.lower())
    text = "".join(c for c in text if unicodedata.category(c) != "Mn")  # enlève les accents
    return " " + re.sub(r"[^a-z0-9]+", " ", text) + " "


def _count(text: str, words) -> int:
    return sum(1 for w in words if f" {_normalize(w).strip()} " in text)


def classify(title: str, description: str = "", hint: str | None = None) -> Classification:
    text = _normalize(f"{title} {description}")
    scores = {cat: _count(text, words) for cat, words in KEYWORDS.items()}
    if hint in scores:
        scores[hint] += 1  # la catégorie choisie par le citoyen compte comme un indice

    total = sum(scores.values())
    best = max(scores, key=scores.get)
    if total == 0:
        category, confidence = (hint or "ROADS"), 0.2
    else:
        category = best
        # part du meilleur score, pénalisée quand il y a peu d'indices
        confidence = round((scores[best] / total) * min(1.0, 0.5 + 0.25 * scores[best]), 2)

    if _count(text, CRITICAL_WORDS):
        priority = "CRITICAL"
    elif _count(text, HIGH_WORDS):
        priority = "HIGH"
    elif _count(text, LOW_WORDS):
        priority = "LOW"
    else:
        priority = "MEDIUM"

    return Classification(category=category, priority=priority, departmentCode=category,
                          confidence=confidence, needsReview=confidence < REVIEW_THRESHOLD)
