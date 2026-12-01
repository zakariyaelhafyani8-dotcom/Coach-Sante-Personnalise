"""Build and validate the final request JSON from natural language.

The output is compatible with ``ParsedRequest`` and contains a canonical English
string for the unchanged ``ExerciseRecommender.recommend`` contract.
"""

from __future__ import annotations

from collections import defaultdict

from pydantic import ValidationError

from .entity_extractor import HybridExtractor, RulesExtractor, SpacyExtractor
from .intent_classifier import IntentClassifier
from .normalizer import normalize_entities
from .schemas import ParsedRequest
from .vocabulary import load_vocabulary


INTENT_TO_CATEGORY = {
    "cardio_training": "cardio",
    "strength_training": "strength",
    "muscle_hypertrophy": "strength",
}

REQUIRED_FIELDS = {
    "workout_generation": (("primary_muscles",), ("equipment",)),
    "exercise_search": (("primary_muscles",), ("equipment",)),
    "muscle_training": (("primary_muscles",),),
    "strength_training": (("goals",),),
    "cardio_training": (("goals",),),
    "weight_loss": (("goals",),),
    "muscle_hypertrophy": (("goals",),),
    "workout_modification": (("excluded_equipment", "excluded_muscles"),),
}

CANONICAL_ORDER = (
    "primary_muscles",
    "secondary_muscles",
    "equipment",
    "goals",
    "level",
    "category",
    "force_type",
    "mechanic",
    "body_part",
    "exercises",
)


def build_canonical_request(fields: dict) -> str:
    """Render controlled values as the free-text string the matcher expects."""

    tokens: list[str] = []
    for field in CANONICAL_ORDER:
        values = fields.get(field) or []
        if isinstance(values, str):
            values = [values]
        for value in values:
            token = str(value).replace("_", " ").strip()
            if token:
                tokens.append(token)
    return " ".join(dict.fromkeys(tokens))


def collect_evidence(entities) -> dict[str, list[str]]:
    evidence: dict[str, list[str]] = defaultdict(list)
    for entity in entities:
        evidence[entity.label].append(
            f"{entity.value}:{entity.polarity}"
        )
    return dict(evidence)


def missing_information(intent: str, fields: dict) -> list[str]:
    missing = []
    for group in REQUIRED_FIELDS.get(intent, ()):
        satisfied = False
        for field in group:
            values = fields.get(field) or []
            if isinstance(values, str):
                values = [values]
            if len(values) > 0:
                satisfied = True
                break
        if not satisfied:
            missing.append(" or ".join(group))
    return missing


class RequestBuilder:
    """End-to-end parser: text → intent → entities → validated JSON."""

    def __init__(self, classifier: IntentClassifier | None = None,
                 extractor=None) -> None:
        self.classifier = classifier or IntentClassifier()
        self.extractor = extractor or HybridExtractor(
            rules=RulesExtractor(), ner=SpacyExtractor()
        )

    def parse(self, text: str, *, strict: bool = True) -> ParsedRequest:
        intent, confidence = self.classifier.predict(text)
        entities = self.extractor.extract(text)

        fields = normalize_entities(entities)
        fields["intent"] = intent
        fields["intent_confidence"] = round(float(confidence), 4)
        fields["evidence"] = collect_evidence(entities)
        fields["missing_information"] = missing_information(intent, fields)

        category = INTENT_TO_CATEGORY.get(intent)
        if category and not fields.get("category"):
            fields["category"] = category
        fields["recommender_request"] = build_canonical_request(fields)

        try:
            return ParsedRequest.model_validate(fields)
        except ValidationError:
            if strict:
                raise
            return ParsedRequest.model_validate(self._sanitize(fields))

    @staticmethod
    def _sanitize(fields: dict) -> dict:
        vocabulary = load_vocabulary()
        clean = dict(fields)
        controlled = {
            "primary_muscles": set(vocabulary.values("primary_muscles")),
            "secondary_muscles": set(vocabulary.values("secondary_muscles")),
            "equipment": set(vocabulary.values("equipment")),
            "excluded_equipment": set(vocabulary.values("equipment")),
            "goals": set(vocabulary.values("goals")),
        }
        for field, allowed in controlled.items():
            clean[field] = [
                value for value in clean.get(field, []) if value in allowed
            ]
        for field, column in (
            ("level", "level"),
            ("category", "category"),
            ("force_type", "force_type"),
            ("mechanic", "mechanic"),
            ("body_part", "body_part"),
        ):
            if clean.get(field) not in vocabulary.values(column):
                clean[field] = None
        return clean


if __name__ == "__main__":
    import json

    builder = RequestBuilder()
    for text in (
        "I want a 45 minute beginner dumbbell workout for chest and triceps",
        "Can I do cardio twice a week without a barbell?",
        "Swap barbell for resistance bands because of my bad knee",
    ):
        parsed = builder.parse(text)
        print(text)
        print(json.dumps(parsed.model_dump(), indent=2))
