"""Pydantic contract for the NLP output.

The schema is generated at import time from the recommender bundle. It exposes
only values the existing recommender knows how to encode, plus the canonical
text string that ``ExerciseRecommender.recommend`` actually consumes.
"""

from __future__ import annotations

from enum import Enum
from typing import Annotated, Literal

from pydantic import BaseModel, ConfigDict, Field, create_model, model_validator

from .vocabulary import Vocabulary, load_vocabulary


class Intent(str, Enum):
    WORKOUT_GENERATION = "workout_generation"
    EXERCISE_SEARCH = "exercise_search"
    MUSCLE_TRAINING = "muscle_training"
    STRENGTH_TRAINING = "strength_training"
    CARDIO_TRAINING = "cardio_training"
    WEIGHT_LOSS = "weight_loss"
    MUSCLE_HYPERTROPHY = "muscle_hypertrophy"
    WORKOUT_MODIFICATION = "workout_modification"


class Location(str, Enum):
    HOME = "home"
    GYM = "gym"
    OUTDOORS = "outdoors"


INTENTS = tuple(intent.value for intent in Intent)
LOCATIONS = tuple(location.value for location in Location)

NON_RECOMMENDER_FIELDS = (
    "intent",
    "excluded_equipment",
    "excluded_muscles",
    "duration_minutes",
    "location",
    "frequency",
    "exercises",
    "injuries",
    "preferences",
    "evidence",
    "intent_confidence",
    "missing_information",
)


def _literal(vocabulary: Vocabulary, column: str) -> type:
    return Literal[tuple(vocabulary.values(column))]


def build_parsed_request_model(vocabulary: Vocabulary) -> type[BaseModel]:
    """Create the request model from the recommender's controlled values."""

    muscle = _literal(vocabulary, "primary_muscles")
    secondary = _literal(vocabulary, "secondary_muscles")
    equipment = _literal(vocabulary, "equipment")
    goals = _literal(vocabulary, "goals")

    fields: dict[str, tuple[object, object]] = {
        "intent": (Literal[INTENTS], ...),
        "primary_muscles": (list[muscle], Field(default_factory=list)),
        "secondary_muscles": (list[secondary], Field(default_factory=list)),
        "equipment": (list[equipment], Field(default_factory=list)),
        "excluded_equipment": (list[equipment], Field(default_factory=list)),
        "excluded_muscles": (list[muscle], Field(default_factory=list)),
        "goals": (list[goals], Field(default_factory=list)),
        "level": (Literal[vocabulary.values("level")] | None, None),
        "category": (Literal[vocabulary.values("category")] | None, None),
        "force_type": (Literal[vocabulary.values("force_type")] | None, None),
        "mechanic": (Literal[vocabulary.values("mechanic")] | None, None),
        "body_part": (Literal[vocabulary.values("body_part")] | None, None),
        "duration_minutes": (Annotated[int, Field(ge=1, le=600)] | None, None),
        "location": (Literal[LOCATIONS] | None, None),
        "frequency": (str | None, None),
        "exercises": (list[str], Field(default_factory=list)),
        "injuries": (list[str], Field(default_factory=list)),
        "preferences": (list[str], Field(default_factory=list)),
        "evidence": (dict[str, list[str]], Field(default_factory=dict)),
        "intent_confidence": (Annotated[float, Field(ge=0.0, le=1.0)], 0.0),
        "missing_information": (list[str], Field(default_factory=list)),
        "recommender_request": (str, ...),
    }

    def check_no_contradiction(instance):
        overlap_equipment = set(instance.equipment) & set(instance.excluded_equipment)
        if overlap_equipment:
            raise ValueError(
                f"Equipment both available and excluded: {sorted(overlap_equipment)}"
            )
        overlap_muscles = set(instance.primary_muscles) & set(instance.excluded_muscles)
        if overlap_muscles:
            raise ValueError(
                f"Muscles both targeted and excluded: {sorted(overlap_muscles)}"
            )
        return instance

    return create_model(
        "ParsedRequest",
        __config__=ConfigDict(extra="forbid"),
        __validators__={
            "check_no_contradiction": model_validator(mode="after")(
                check_no_contradiction
            )
        },
        **fields,
    )


ParsedRequest = build_parsed_request_model(load_vocabulary())
