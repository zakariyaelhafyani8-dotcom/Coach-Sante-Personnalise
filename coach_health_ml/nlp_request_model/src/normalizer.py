"""Synonym lexicons and normalization to the recommender's controlled values.

Surface forms are mapped to canonical labels derived from the bundle. Negative
cues are handled in :mod:`src.entity_extractor` before normalization.
"""

from __future__ import annotations

import re
from collections import defaultdict
from functools import lru_cache

from .vocabulary import load_vocabulary


NEGATION_CUES = {
    "no", "not", "without", "avoid", "skip", "exclude", "cannot",
    "dont", "never", "neither", "nor",
}

ENTITY_LABELS = (
    "MUSCLE", "EQUIPMENT", "GOAL", "LEVEL", "DURATION",
    "LOCATION", "FREQUENCY", "EXERCISE", "INJURY", "PREFERENCE",
)


def normalize_surface(text: str) -> str:
    """Lowercase and reduce punctuation/whitespace without changing length semantics."""

    value = str(text).lower().replace("’", "'").replace("-", " ")
    value = re.sub(r"[^a-z0-9' ]+", " ", value)
    return re.sub(r"\s+", " ", value).strip()


def _build_lexicons() -> dict[str, dict[str, str]]:
    vocabulary = load_vocabulary()
    lexicons: dict[str, dict[str, str]] = {label: {} for label in ENTITY_LABELS}

    def register(label: str, canonical: str, phrases: list[str]) -> None:
        for phrase in phrases:
            lexicons[label][normalize_surface(phrase)] = canonical

    for column, label in (
        ("primary_muscles", "MUSCLE"),
        ("secondary_muscles", "MUSCLE"),
        ("equipment", "EQUIPMENT"),
        ("goals", "GOAL"),
    ):
        for value in vocabulary.values(column):
            register(label, value, [value, value.replace("_", " ")])

    register("MUSCLE", "chest", ["pecs", "pectorals", "chest muscles", "pectoralis major"])
    register("MUSCLE", "triceps_brachii", ["triceps", "tricep", "triceps muscles", "back of my arms"])
    register("MUSCLE", "biceps_brachii", ["biceps", "bis", "biceps muscles", "arms"])
    register("MUSCLE", "shoulders", ["shoulders", "delts", "deltoids", "shoulder muscles"])
    register("MUSCLE", "latissimus_dorsi", ["lats", "back", "lattisimus dorsi"])
    register("MUSCLE", "quadriceps", ["quads", "thighs"])
    register("MUSCLE", "hamstrings", ["back of my thighs"])
    register("MUSCLE", "glutes", ["glutes", "glute muscles", "hips", "butt"])
    register("MUSCLE", "abdominals", ["abs", "stomach muscles", "six pack"])
    register("MUSCLE", "calves", ["calf", "calf muscles"])
    register("MUSCLE", "lower_back", ["lower back"])
    register("MUSCLE", "trapezius", ["traps", "upper back"])
    register("MUSCLE", "forearms", ["forearm muscles"])
    register("MUSCLE", "obliques", ["obliques", "side abs"])
    register("MUSCLE", "neck", ["neck muscles"])

    register("EQUIPMENT", "dumbbell", ["dumbbells", "hand weights", "dbs", "db"])
    register("EQUIPMENT", "barbell", ["bar", "barbells", "the bar"])
    register("EQUIPMENT", "body_only", ["bodyweight", "body weight", "just body weight"])
    register("EQUIPMENT", "resistance_band", ["bands", "band", "resistance bands", "superband"])
    register("EQUIPMENT", "kettlebell", ["kettlebells"])
    register("EQUIPMENT", "cable", ["cables", "cable machine", "the cable machine"])
    register("EQUIPMENT", "pull_up_bar", ["pull up bars", "pullup bar", "chin up bar"])
    register("EQUIPMENT", "bench_press_station", ["bench", "benches", "bench press station"])
    register("EQUIPMENT", "treadmill", ["treadmills"])
    register("EQUIPMENT", "jump_rope", ["jump ropes"])
    register("EQUIPMENT", "medicine_ball", ["medicine balls"])

    register("GOAL", "strength", [
        "strength", "strength training", "get stronger", "build strength",
        "increase my strength", "strength base", "stronger",
    ])
    register("GOAL", "hypertrophy", [
        "hypertrophy", "muscle growth", "muscle building", "build muscle",
        "gain size", "pack on muscle", "muscle gain", "gain mass",
    ])
    register("GOAL", "endurance", [
        "endurance", "stamina", "cardio", "cardiovascular work", "lose weight",
        "burn fat", "shed pounds", "drop some weight", "fat loss", "weight loss",
        "fat burning",
    ])
    register("GOAL", "mobility", [
        "mobility", "flexibility", "move better", "improve my flexibility",
    ])
    register("GOAL", "power", ["power", "explosive power", "get more explosive"])
    register("GOAL", "rehabilitation", [
        "rehabilitation", "rehab", "rehab my injury", "recover from injury",
    ])
    register("GOAL", "core", ["core strength", "core training", "strengthen my core", "core"])

    register("LEVEL", "beginner", ["beginner", "novice", "newbie", "just starting out"])
    register("LEVEL", "intermediate", ["intermediate", "somewhat experienced", "intermediate lifter"])
    register("LEVEL", "advanced", ["advanced", "experienced", "advanced lifter"])
    register("LEVEL", "expert", ["expert", "elite lifter"])

    register("LOCATION", "home", ["home", "at home", "from home", "in my living room"])
    register("LOCATION", "gym", ["gym", "at the gym", "in the gym"])
    register("LOCATION", "outdoors", ["outdoors", "outside", "in the park"])

    register("FREQUENCY", "three times a week", ["three times a week", "3 times a week"])
    register("FREQUENCY", "twice a week", ["twice a week", "2 times a week"])
    register("FREQUENCY", "every other day", ["every other day"])
    register("FREQUENCY", "daily", ["daily", "every day"])

    register("EXERCISE", "bench press", ["bench press", "barbell bench press"])
    register("EXERCISE", "squat", ["squat", "back squat"])
    register("EXERCISE", "deadlift", ["deadlift", "conventional deadlift"])
    register("EXERCISE", "pull up", ["pull up", "pullup", "chin up"])
    register("EXERCISE", "plank", ["plank", "forearm plank"])
    register("EXERCISE", "bicep curl", ["bicep curl", "dumbbell curl"])
    register("EXERCISE", "dumbbell row", ["dumbbell row", "one arm row"])
    register("EXERCISE", "lat pulldown", ["lat pulldown", "cable pulldown"])
    register("EXERCISE", "shoulder press", ["shoulder press", "overhead press"])
    register("EXERCISE", "lunge", ["lunge", "lunges", "walking lunges"])

    register("INJURY", "bad knee", ["bad knee", "knee injury"])
    register("INJURY", "shoulder injury", ["shoulder injury", "hurt shoulder"])
    register("INJURY", "lower back pain", ["lower back pain", "sore lower back"])
    register("INJURY", "wrist pain", ["wrist pain", "hurt wrist"])

    register("PREFERENCE", "low impact", ["low impact", "no jumping"])
    register("PREFERENCE", "quick session", ["a quick session", "something short", "quick session"])
    register("PREFERENCE", "with warm up", ["with a warm up", "include a warm up", "with warm up"])
    register("PREFERENCE", "high intensity", ["high intensity", "intense work"])
    register("PREFERENCE", "minimal equipment", ["minimal equipment", "very little gear"])

    return lexicons


@lru_cache(maxsize=1)
def lexicons() -> dict[str, dict[str, str]]:
    return _build_lexicons()


def normalize_entity(label: str, surface: str) -> str | None:
    """Return the canonical value for a surface form, or None if unknown."""

    key = normalize_surface(surface)
    return lexicons().get(label, {}).get(key)


def duration_to_minutes(surface: str) -> int | None:
    """Convert an English duration expression to minutes."""

    text = surface.lower()
    if re.search(r"\bhalf an? hour\b", text):
        return 30
    if re.search(r"\b(?:an|one) hour\b", text):
        return 60
    match = re.search(r"(\d+)\s*(minute|minutes|min|mins|hour|hours|hr|hrs)", text)
    if not match:
        return None
    amount = int(match.group(1))
    return amount * 60 if "hour" in match.group(2) or match.group(2).startswith("hr") else amount


EXCLUDABLE_FIELDS = {
    "EQUIPMENT": ("equipment", "excluded_equipment"),
    "MUSCLE": ("primary_muscles", "excluded_muscles"),
}
MULTI_FIELDS = {
    "GOAL": "goals",
    "EXERCISE": "exercises",
    "INJURY": "injuries",
    "PREFERENCE": "preferences",
}
SINGLE_FIELDS = {
    "LEVEL": "level",
    "DURATION": "duration_minutes",
    "LOCATION": "location",
    "FREQUENCY": "frequency",
}


def _unique(values: list[str]) -> list[str]:
    return list(dict.fromkeys(values))


def normalize_entities(entities) -> dict:
    """Map extracted entities to controlled JSON fields.

    An excluded value always wins over a positive mention of the same value.
    The first non-excluded muscle becomes the primary target; the others become
    secondary targets.
    """

    positive: dict[str, list[str]] = defaultdict(list)
    negative: dict[str, list[str]] = defaultdict(list)
    for entity in entities:
        bucket = negative if getattr(entity, "polarity", "positive") == "negative" else positive
        bucket[getattr(entity, "label", "")].append(getattr(entity, "value", ""))

    result: dict = {}

    for label, (positive_field, negative_field) in EXCLUDABLE_FIELDS.items():
        excluded = _unique([value for value in negative[label] if value])
        kept = [value for value in _unique(positive[label]) if value and value not in excluded]
        result[negative_field] = excluded
        if label == "MUSCLE":
            result["primary_muscles"] = kept[:1]
            result["secondary_muscles"] = kept[1:]
        else:
            result[positive_field] = kept

    for label, field in MULTI_FIELDS.items():
        excluded = set(negative[label])
        result[field] = [
            value for value in _unique(positive[label])
            if value and value not in excluded
        ]

    for label, field in SINGLE_FIELDS.items():
        values = [
            value for value in _unique(positive[label])
            if value and value not in set(negative[label])
        ]
        value = values[0] if values else None
        if field == "duration_minutes" and value is not None:
            value = int(value)
        result[field] = value

    return result
