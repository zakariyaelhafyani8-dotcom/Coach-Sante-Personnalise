"""Deterministic workout program assembly on top of the existing recommender.

This module does not train or load any new ML model. It reuses the pre-trained
``ExerciseRecommender`` bundle exposed by ``services.exercise_service`` and turns
ranked exercise candidates into a structured, multi-day, multi-week program
template (v1 = 4-week mesocycle with a reassessment hook).
"""

from __future__ import annotations

import hashlib
from dataclasses import dataclass, field
from typing import Any, Optional

from pydantic import BaseModel, ConfigDict, Field, field_validator

GENERATOR_VERSION = "1.0.0"

# Canonical muscle tokens as they appear in the ML exercise catalog.
MUSCLE_LABELS = {
    "chest": "Chest",
    "lats": "Back",
    "middle back": "Back",
    "lower back": "Back",
    "traps": "Traps",
    "shoulders": "Shoulders",
    "biceps": "Biceps",
    "triceps": "Triceps",
    "quadriceps": "Quads",
    "hamstrings": "Hamstrings",
    "glutes": "Glutes",
    "calves": "Calves",
    "abdominals": "Core",
    "forearms": "Forearms",
}

# Catalog muscle labels are inconsistent (e.g. lats vs latissimus_dorsi), so
# every program slot resolves through these synonyms before matching.
MUSCLE_SYNONYMS: dict[str, list[str]] = {
    "chest": ["chest", "pectoralis"],
    "lats": ["lats", "latissimus"],
    "middle back": ["middle back", "rhomboids"],
    "lower back": ["lower back", "erector", "quadratus lumborum"],
    "traps": ["trapezius", "traps"],
    "shoulders": ["shoulders", "deltoid"],
    "biceps": ["biceps", "brachialis", "brachioradialis"],
    "triceps": ["triceps"],
    "quadriceps": ["quadriceps", "vastus", "rectus femoris"],
    "hamstrings": ["hamstrings", "biceps femoris"],
    "glutes": ["glutes", "gluteus"],
    "calves": ["calves", "gastrocnemius", "soleus", "tibialis"],
    "abdominals": ["abdominals", "rectus abdominis", "obliques", "transverse abdominis"],
    "forearms": ["forearms", "forearm"],
}

# Focus muscles per training day template, ordered by priority.
SPLIT_TEMPLATES: dict[str, list[list[str]]] = {
    "full_body": [
        ["chest", "lats", "quadriceps", "abdominals", "shoulders", "hamstrings"],
        ["lats", "chest", "hamstrings", "shoulders", "quadriceps", "abdominals"],
        ["quadriceps", "chest", "lats", "glutes", "triceps", "biceps"],
    ],
    "upper_lower": [
        ["chest", "lats", "shoulders", "biceps", "triceps", "abdominals"],
        ["quadriceps", "hamstrings", "glutes", "calves", "abdominals"],
    ],
    "push_pull_legs": [
        ["chest", "shoulders", "triceps", "chest", "shoulders"],
        ["lats", "middle back", "biceps", "traps", "abdominals"],
        ["quadriceps", "hamstrings", "glutes", "calves", "quadriceps"],
    ],
}

DAY_NAMES = {
    "full_body": ["Full Body A", "Full Body B", "Full Body C"],
    "upper_lower": ["Upper", "Lower"],
    "push_pull_legs": ["Push", "Pull", "Legs"],
}

# day count -> (split, template index sequence)
DAY_PLANS: dict[int, tuple[str, list[int]]] = {
    1: ("full_body", [0]),
    2: ("full_body", [0, 1]),
    3: ("full_body", [0, 1, 2]),
    4: ("upper_lower", [0, 1, 0, 1]),
    5: ("upper_lower", [0, 1, 0, 1, 0]),
    6: ("push_pull_legs", [0, 1, 2, 0, 1, 2]),
}

EQUIPMENT_ALIASES = {
    "bodyweight": "body only",
    "body weight": "body only",
    "body_only": "body only",
    "dumbbells": "dumbbell",
    "kettlebell": "kettlebells",
    "smith machine": "machine",
    "smith_machine": "machine",
    "ez bar": "ez_bar",
    "e-z bar": "ez_bar",
    "e-z curl bar": "ez_bar",
}

GOAL_ALIASES = {
    "fat_loss": "weight_loss",
    "weight loss": "weight_loss",
    "weightloss": "weight_loss",
    "cut": "weight_loss",
    "cutting": "weight_loss",
    "muscle gain": "muscle_gain",
    "muscle_gain": "muscle_gain",
    "hypertrophy": "muscle_gain",
    "bulk": "muscle_gain",
    "bulking": "muscle_gain",
    "strength": "strength",
    "powerlifting": "strength",
    "general fitness": "general_fitness",
    "general_fitness": "general_fitness",
    "general": "general_fitness",
    "maintenance": "general_fitness",
}

EXPERIENCE_ALIASES = {
    "beginner": "beginner",
    "novice": "beginner",
    "intermediate": "intermediate",
    "advanced": "advanced",
    "expert": "advanced",
    "athlete": "advanced",
}


class ProgramGenerateRequest(BaseModel):
    """Input contract for deterministic program generation."""

    model_config = ConfigDict(populate_by_name=True)

    request: str = Field(min_length=1, max_length=500)
    profile_id: Optional[int] = Field(default=None, ge=1)
    profile: Optional[dict[str, Any]] = Field(
        default=None,
        description="Optional dynamic user profile metrics from Spring Boot.",
    )
    goal: Optional[str] = None
    experience_level: Optional[str] = None
    days_per_week: int = Field(default=3, ge=1, le=7)
    session_duration_minutes: int = Field(default=60, ge=20, le=180)
    weeks: int = Field(default=4, ge=1, le=12)
    exercises_per_day: Optional[int] = Field(default=None, ge=2, le=10)
    split: Optional[str] = Field(default=None, alias="split_preference")
    equipment_available: list[str] = Field(default_factory=list)
    excluded_equipment: list[str] = Field(default_factory=list)
    excluded_muscles: list[str] = Field(default_factory=list)
    seed: Optional[int] = Field(default=None, ge=0)

    @field_validator("request")
    @classmethod
    def validate_non_blank(cls, value: str) -> str:
        stripped = value.strip()
        if not stripped:
            raise ValueError("Program request must not be blank")
        return stripped


class ExercisePrescription(BaseModel):
    """One prescribed exercise inside a training day."""

    exercise_id: str
    name: str
    description: Optional[str] = None
    image_url: Optional[str] = None
    order_index: int
    primary_muscles: list[str] = Field(default_factory=list)
    secondary_muscles: list[str] = Field(default_factory=list)
    equipment: Optional[str] = None
    level: Optional[str] = None
    is_compound: bool
    sets: int
    reps_min: int
    reps_max: int
    rir: int
    rest_seconds: int
    tempo: str
    progression_note: str
    matched: str = ""


class WorkoutDayTemplate(BaseModel):
    """A single training day inside the weekly split."""

    day_index: int
    name: str
    focus_muscles: list[str] = Field(default_factory=list)
    estimated_duration_minutes: int
    exercises: list[ExercisePrescription] = Field(default_factory=list)


class ProgressionRule(BaseModel):
    """Program-level progression and reassessment contract."""

    type: str = "double_progression"
    weeks: int
    deload_week: int
    weekly_load_increment_pct: float
    weekly_set_increment: int
    reassessment: str


class ProgramTemplate(BaseModel):
    """Structured program returned to the Gym-Tracker backend."""

    generator_version: str = GENERATOR_VERSION
    title: str
    goal: str
    experience_level: str
    split: str
    days_per_week: int
    weeks: int
    seed: int
    sessions: list[WorkoutDayTemplate] = Field(default_factory=list)
    weekly_volume_sets: dict[str, int] = Field(default_factory=dict)
    progression: ProgressionRule
    assumptions: list[str] = Field(default_factory=list)


@dataclass
class _GenerationContext:
    recommender: Any
    metadata: dict[str, dict[str, Any]]
    profile: Optional[dict[str, Any]]
    base_request: str
    experience: str
    allowed_equipment: list[str]
    excluded_equipment: list[str]
    excluded_muscles: list[str]
    recovery_day: bool = False
    used_ids: set[str] = field(default_factory=set)
    pools: dict[str, list[dict[str, Any]]] = field(default_factory=dict)
    rank_order: dict[str, int] = field(default_factory=dict)


def _tokens(recommender, value: Any) -> set[str]:
    if value is None:
        return set()
    text = str(value)
    if text.lower() == "nan":
        return set()
    return set(recommender.normalize_text(text).split())


def _as_list(value: Any) -> list[str]:
    if value is None:
        return []
    text = str(value)
    if text.lower() == "nan":
        return []
    parts = text.replace("|", ",").split(",")
    return [part.strip() for part in parts if part.strip()]


def _normalize_goal(raw: Optional[str], profile: Optional[dict[str, Any]]) -> str:
    candidate = raw or (profile or {}).get("fitnessGoal") or (profile or {}).get("goal")
    if not candidate:
        return "general_fitness"
    key = str(candidate).strip().lower().replace("-", " ")
    if key in GOAL_ALIASES:
        return GOAL_ALIASES[key]
    if "fat" in key or "loss" in key or "cut" in key:
        return "weight_loss"
    if "muscle" in key or "hyper" in key or "bulk" in key or "gain" in key:
        return "muscle_gain"
    if "strength" in key or "power" in key:
        return "strength"
    return "general_fitness"


def _normalize_experience(raw: Optional[str], profile: Optional[dict[str, Any]]) -> str:
    candidate = raw or (profile or {}).get("experienceLevel") or (profile or {}).get("level")
    if not candidate:
        return "beginner"
    key = str(candidate).strip().lower()
    return EXPERIENCE_ALIASES.get(key, "intermediate")


def _normalize_equipment(values: list[str]) -> list[str]:
    normalized = []
    for value in values or []:
        key = str(value).strip().lower()
        normalized.append(EQUIPMENT_ALIASES.get(key, key))
    return normalized


def _split_for_days(days: int, requested: Optional[str]) -> tuple[str, list[int]]:
    if days >= 7:
        return "push_pull_legs", [0, 1, 2, 0, 1, 2]
    split, sequence = DAY_PLANS[days]
    if requested:
        key = requested.strip().lower().replace("-", "_").replace(" ", "_")
        aliases = {
            "fullbody": "full_body",
            "full_body": "full_body",
            "upperlower": "upper_lower",
            "upper_lower": "upper_lower",
            "ppl": "push_pull_legs",
            "push_pull_legs": "push_pull_legs",
            "pplul": "push_pull_legs",
        }
        mapped = aliases.get(key)
        if mapped and mapped != split:
            available = len(SPLIT_TEMPLATES[mapped])
            sequence = [index % available for index in range(days)]
            split = mapped
    return split, sequence


def _exercises_per_day(duration: int) -> int:
    if duration <= 30:
        return 3
    if duration <= 45:
        return 4
    if duration <= 60:
        return 5
    if duration <= 75:
        return 6
    return 7


def _equipment_matches(row_equipment: Any, allowed: list[str], recommender) -> bool:
    if not allowed:
        return True
    row_tokens = _tokens(recommender, row_equipment)
    return any(_tokens(recommender, item).issubset(row_tokens) for item in allowed)


def _muscle_alias_tokens(muscle: str) -> list[str]:
    key = " ".join(muscle.strip().lower().replace("_", " ").split())
    return MUSCLE_SYNONYMS.get(key, [key])


def _muscle_hit(muscle: str, tokens: set[str], recommender) -> bool:
    for alias in _muscle_alias_tokens(muscle):
        alias_tokens = _tokens(recommender, alias)
        if alias_tokens and alias_tokens.issubset(tokens):
            return True
    return False


def _is_excluded(row, excluded_equipment: list[str], excluded_muscles: list[str], recommender) -> bool:
    equipment_tokens = _tokens(recommender, row.get("equipment"))
    muscle_tokens = _tokens(recommender, row.get("primary_muscles")) | _tokens(
        recommender, row.get("secondary_muscles")
    )
    for item in excluded_equipment:
        if _tokens(recommender, item).issubset(equipment_tokens):
            return True
    for item in excluded_muscles:
        if _muscle_hit(item, muscle_tokens, recommender):
            return True
    return False


def _muscle_matches(row, muscle: str, recommender) -> bool:
    primary = _tokens(recommender, row.get("primary_muscles"))
    return _muscle_hit(muscle, primary, recommender)


def _build_pool(context: _GenerationContext, muscle: str) -> list[dict[str, Any]]:
    if muscle in context.pools:
        return context.pools[muscle]

    recommender = context.recommender
    frame = recommender.df_model
    candidates: list[dict[str, Any]] = []
    for _, row in frame.iterrows():
        if not _muscle_matches(row, muscle, recommender):
            continue
        category = str(row.get("category") or "").lower()
        if category == "stretching" and not context.recovery_day:
            continue
        if context.experience == "beginner" and category in {"plyometrics", "olympicweightlifting"}:
            continue
        if not _equipment_matches(row.get("equipment"), context.allowed_equipment, recommender):
            continue
        if _is_excluded(
            row,
            context.excluded_equipment,
            context.excluded_muscles,
            recommender,
        ):
            continue
        exercise_id = str(row.get("exercise_id"))
        metadata = context.metadata.get(exercise_id, {})
        description = row.get("description")
        image_url = row.get("image_url")
        candidates.append(
            {
                "exercise_id": exercise_id,
                "name": str(row.get("name") or exercise_id),
                "description": (
                    str(description)
                    if description is not None and str(description).lower() != "nan"
                    else metadata.get("description")
                ),
                "image_url": (
                    str(image_url)
                    if image_url is not None and str(image_url).lower() != "nan"
                    else metadata.get("image_url")
                ),
                "primary_muscles": _as_list(row.get("primary_muscles")),
                "secondary_muscles": _as_list(row.get("secondary_muscles")),
                "equipment": None if row.get("equipment") is None else str(row.get("equipment")),
                "level": None if row.get("level") is None else str(row.get("level")),
                "category": category,
                "mechanic": str(row.get("mechanic") or "").lower(),
                "matched": "",
            }
        )

    def sort_key(candidate: dict[str, Any]) -> tuple:
        rank = context.rank_order.get(candidate["exercise_id"], 10**6)
        level = (candidate.get("level") or "").lower()
        level_penalty = 0 if level == context.experience else 1
        return (rank, level_penalty, candidate["name"].lower())

    candidates.sort(key=sort_key)
    context.pools[muscle] = candidates
    return candidates


def _pick_for_slot(context: _GenerationContext, muscle: str) -> Optional[dict[str, Any]]:
    pool = _build_pool(context, muscle)
    for candidate in pool:
        if candidate["exercise_id"] in context.used_ids:
            continue
        context.used_ids.add(candidate["exercise_id"])
        return candidate
    return None


def _is_compound(candidate: dict[str, Any]) -> bool:
    mechanic = (candidate.get("mechanic") or "").lower()
    if mechanic == "compound":
        return True
    if mechanic == "isolation":
        return False
    equipment = (candidate.get("equipment") or "").lower()
    return any(kind in equipment for kind in ("barbell", "machine", "cable", "dumbbell"))


def _prescription(
    candidate: dict[str, Any],
    goal: str,
    experience: str,
) -> dict[str, Any]:
    compound = _is_compound(candidate)
    muscle = " ".join(candidate.get("primary_muscles") or []).lower()
    is_core = "abdomin" in muscle or "oblique" in muscle

    base: dict[str, tuple[int, int, int, int, int]]
    # (sets, reps_min, reps_max, rir, rest_seconds)
    if goal == "strength":
        base = (4, 3, 5, 2, 180) if compound else (3, 8, 12, 2, 90)
    elif goal == "muscle_gain":
        base = (4, 6, 10, 2, 120) if compound else (3, 10, 15, 1, 75)
    elif goal == "weight_loss":
        base = (3, 10, 12, 2, 75) if compound else (3, 12, 15, 1, 60)
    else:
        base = (3, 8, 12, 2, 90) if compound else (3, 12, 15, 1, 60)

    sets, reps_min, reps_max, rir, rest = base
    if is_core:
        sets, reps_min, reps_max, rir, rest = 3, 10, 15, 2, 60
    if experience == "beginner":
        sets = max(2, sets - 1)
        rir = min(3, rir + 1)
        rest += 15
    elif experience == "advanced":
        sets = min(5, sets + 1)

    return {
        "sets": sets,
        "reps_min": reps_min,
        "reps_max": reps_max,
        "rir": rir,
        "rest_seconds": rest,
    }


def _estimate_duration(exercises: list[ExercisePrescription]) -> int:
    if not exercises:
        return 0
    work_seconds = 0.0
    for exercise in exercises:
        average_reps = (exercise.reps_min + exercise.reps_max) / 2
        work_seconds += exercise.sets * (exercise.rest_seconds + average_reps * 3)
    return int(round(8 + work_seconds / 60))


def _friendly_volume_key(primary_muscles: list[str]) -> str:
    keys = [" ".join(str(muscle).lower().replace("_", " ").split()) for muscle in primary_muscles]
    combined = " ".join(keys)
    if any(marker in combined for marker in ("abdomin", "oblique")):
        return "core"
    if any(marker in combined for marker in ("quad", "vastus", "rectus femoris")):
        return "quads"
    if any(marker in combined for marker in ("hamstrings", "biceps femoris", "semitendinosus", "semimembranosus")):
        return "hamstrings"
    if "glute" in combined:
        return "glutes"
    if any(marker in combined for marker in ("gastrocnem", "soleus", "calv", "tibialis")):
        return "calves"
    if any(marker in combined for marker in ("latissimus", "middle back", "lower back", "trapezius", "rhomboid", "erector")):
        return "back"
    if any(marker in combined for marker in ("deltoid", "shoulder")):
        return "shoulders"
    if "pectoral" in combined or "chest" in combined:
        return "chest"
    if "triceps" in combined:
        return "triceps"
    if any(marker in combined for marker in ("biceps", "brachialis", "brachioradialis")):
        return "biceps"
    if "forearm" in combined:
        return "forearms"
    return "other"


def _seed_for(payload: ProgramGenerateRequest, profile: Optional[dict[str, Any]]) -> int:
    if payload.seed is not None:
        return payload.seed
    material = "|".join(
        [
            payload.request,
            payload.goal or "",
            payload.experience_level or "",
            str(payload.days_per_week),
            str(payload.session_duration_minutes),
            str(payload.weeks),
            ",".join(sorted(payload.equipment_available)),
            ",".join(sorted(payload.excluded_equipment)),
            ",".join(sorted(payload.excluded_muscles)),
            str((profile or {}).get("fitnessGoal") or ""),
            str((profile or {}).get("experienceLevel") or ""),
        ]
    )
    digest = hashlib.md5(material.encode("utf-8")).hexdigest()
    return int(digest[:8], 16)


def _day_name(split: str, template_index: int, position: int) -> str:
    names = DAY_NAMES[split]
    base = names[template_index % len(names)]
    return f"Day {position + 1} - {base}"


def generate_program(
    payload: ProgramGenerateRequest,
    recommender,
    metadata: dict[str, dict[str, Any]],
    profile: Optional[dict[str, Any]] = None,
) -> ProgramTemplate:
    """Assemble a deterministic program template from the recommender bundle."""
    assumptions: list[str] = []
    goal = _normalize_goal(payload.goal, profile)
    experience = _normalize_experience(payload.experience_level, profile)
    allowed_equipment = _normalize_equipment(payload.equipment_available)
    excluded_equipment = _normalize_equipment(payload.excluded_equipment)
    excluded_muscles = [str(item).strip().lower() for item in payload.excluded_muscles]

    if payload.days_per_week >= 7:
        assumptions.append("7 days requested; capped at 6 training days to preserve at least one rest day.")
    split, sequence = _split_for_days(min(payload.days_per_week, 6), payload.split)
    exercises_per_day = payload.exercises_per_day or _exercises_per_day(
        payload.session_duration_minutes
    )

    context = _GenerationContext(
        recommender=recommender,
        metadata=metadata,
        profile=profile,
        base_request=payload.request,
        experience=experience,
        allowed_equipment=allowed_equipment,
        excluded_equipment=excluded_equipment,
        excluded_muscles=excluded_muscles,
    )

    try:
        ranked = recommender.recommend(
            f"{payload.request} {experience} {' '.join(allowed_equipment)}".strip(),
            profile=profile,
            top_n=min(len(recommender.df_model), 40),
        )
        context.rank_order = {
            str(row["exercise_id"]): index
            for index, (_, row) in enumerate(ranked.iterrows())
        }
    except Exception:
        context.rank_order = {}

    sessions: list[WorkoutDayTemplate] = []
    volume: dict[str, int] = {}

    for position, template_index in enumerate(sequence):
        focus = SPLIT_TEMPLATES[split][template_index % len(SPLIT_TEMPLATES[split])]
        focus = focus[:exercises_per_day]
        day_exercises: list[ExercisePrescription] = []

        for muscle in focus:
            candidate = _pick_for_slot(context, muscle)
            if candidate is None:
                if muscle not in " ".join(assumptions):
                    assumptions.append(
                        f"No eligible exercise found for '{MUSCLE_LABELS.get(muscle, muscle)}' "
                        "given the current filters."
                    )
                continue
            prescription = _prescription(candidate, goal, experience)
            day_exercises.append(
                ExercisePrescription(
                    exercise_id=candidate["exercise_id"],
                    name=candidate["name"],
                    description=candidate.get("description"),
                    image_url=candidate.get("image_url"),
                    order_index=len(day_exercises),
                    primary_muscles=candidate["primary_muscles"],
                    secondary_muscles=candidate["secondary_muscles"],
                    equipment=candidate.get("equipment"),
                    level=candidate.get("level"),
                    is_compound=_is_compound(candidate),
                    sets=prescription["sets"],
                    reps_min=prescription["reps_min"],
                    reps_max=prescription["reps_max"],
                    rir=prescription["rir"],
                    rest_seconds=prescription["rest_seconds"],
                    tempo="2-0-2" if _is_compound(candidate) else "2-1-2",
                    progression_note=(
                        "Double progression: add reps inside the range at the prescribed RIR; "
                        "when all sets reach the top of the range, increase load by 2.5-5%."
                    ),
                    matched=candidate.get("matched", ""),
                )
            )
            volume_key = _friendly_volume_key(candidate["primary_muscles"])
            volume[volume_key] = volume.get(volume_key, 0) + prescription["sets"]

        day_name = _day_name(split, template_index, position)
        sessions.append(
            WorkoutDayTemplate(
                day_index=position + 1,
                name=day_name,
                focus_muscles=[MUSCLE_LABELS.get(muscle, muscle.title()) for muscle in focus],
                estimated_duration_minutes=_estimate_duration(day_exercises),
                exercises=day_exercises,
            )
        )

    if not any(day.exercises for day in sessions):
        assumptions.append(
            "No exercises matched the requested filters; relax equipment, muscle exclusions or prompt."
        )
    if allowed_equipment:
        assumptions.append("Only exercises matching the available equipment were selected.")
    if context.excluded_muscles:
        assumptions.append("Excluded muscles were removed from the candidate pool for safety.")

    deload_week = payload.weeks
    progression = ProgressionRule(
        weeks=payload.weeks,
        deload_week=deload_week,
        weekly_load_increment_pct=2.5,
        weekly_set_increment=1,
        reassessment=(
            "Weeks 1-3 accumulate volume via double progression; the final week is a deload "
            "and reassessment checkpoint before generating the next mesocycle."
        ),
    )

    title = (
        f"{goal.replace('_', ' ').title()} "
        f"{split.replace('_', ' ').title()} Program"
    )

    return ProgramTemplate(
        title=title,
        goal=goal,
        experience_level=experience,
        split=split,
        days_per_week=min(payload.days_per_week, 6),
        weeks=payload.weeks,
        seed=_seed_for(payload, profile),
        sessions=sessions,
        weekly_volume_sets=volume,
        progression=progression,
        assumptions=assumptions,
    )
