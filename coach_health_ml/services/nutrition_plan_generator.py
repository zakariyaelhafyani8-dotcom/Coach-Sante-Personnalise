"""Deterministic 1-day and 1-week meal plan assembly on top of NutritionRecommender.

Reuses the pre-existing ``NutritionRecommender`` scoring engine without training
any new ML model. Builds balanced daily or weekly (7-day) meal plans tailored
to user profile, caloric/macro targets, dietary restrictions, and meal slots.
"""

from __future__ import annotations

import hashlib
from dataclasses import dataclass
from typing import Any, Optional

import pandas as pd
from pydantic import BaseModel, Field

from src.nutrition_recommender import NutritionRecommender, infer_goal

PLAN_GENERATOR_VERSION = "1.0.0"

DAY_NAMES = [
    "Monday",
    "Tuesday",
    "Wednesday",
    "Thursday",
    "Friday",
    "Saturday",
    "Sunday",
]

MEAL_SLOTS_4 = [
    ("BREAKFAST", 0.25),
    ("LUNCH", 0.35),
    ("DINNER", 0.30),
    ("SNACK", 0.10),
]

MEAL_SLOTS_3 = [
    ("BREAKFAST", 0.28),
    ("LUNCH", 0.38),
    ("DINNER", 0.34),
]

# Macro energy split ratios (protein / carbs / fat) by goal
GOAL_MACRO_SPLITS: dict[str, tuple[float, float, float]] = {
    "weight_loss": (0.35, 0.35, 0.30),
    "maintenance": (0.28, 0.44, 0.28),
    "muscle_gain": (0.30, 0.45, 0.25),
}

GOAL_CALORIE_DELTA = {
    "weight_loss": -450,
    "maintenance": 0,
    "muscle_gain": 350,
}

# Preferred component templates per meal slot: (slot_role, preferred categories)
SLOT_COMPONENTS: dict[str, list[tuple[str, set[str], int]]] = {
    "BREAKFAST": [
        ("base", {"grain", "prepared"}, 2),
        ("protein_or_fruit", {"fruit", "protein-source", "nut-seed"}, 2),
    ],
    "LUNCH": [
        ("protein", {"protein-source", "legume"}, 2),
        ("carb", {"grain", "prepared", "legume"}, 2),
        ("veg", {"veg"}, 1),
    ],
    "DINNER": [
        ("protein", {"protein-source", "legume"}, 2),
        ("carb", {"grain", "prepared", "legume"}, 2),
        ("veg", {"veg"}, 1),
    ],
    "SNACK": [
        ("snack_main", {"fruit", "nut-seed", "drink", "protein-source"}, 2),
    ],
}

SAVOURY_BREAKFAST_EXCLUDE = {
    "salmon", "tuna", "tilapia", "cod", "shrimp", "lobster", "sardine",
    "chicken breast", "beef", "steak", "pork", "broccoli", "spinach", "garlic",
}


class NutritionPlanGenerateRequest(BaseModel):
    """Input contract for generating a 1-day or 1-week meal plan."""

    profile_id: Optional[int] = Field(default=None, ge=1)
    profile: Optional[dict[str, Any]] = Field(
        default=None,
        description="Optional dynamic user profile metrics from Spring Boot.",
    )
    plan_type: str = Field(default="daily", pattern="^(daily|weekly)$")
    days: Optional[int] = Field(default=None, ge=1, le=7)
    goal: Optional[str] = Field(
        default=None, pattern="^(weight_loss|maintenance|muscle_gain)$"
    )
    diet: Optional[str] = Field(
        default=None, pattern="^(none|vegetarian|vegan|halal|gluten_free)$"
    )
    meals_per_day: int = Field(default=4, ge=3, le=4)
    daily_calories: Optional[int] = Field(default=None, ge=1100, le=5000)
    excluded_categories: list[str] = Field(default_factory=list)
    seed: Optional[int] = Field(default=None, ge=0)


@dataclass
class _Candidate:
    slug: str
    name: str
    category: str
    serving_label: str
    serving_g: float
    kcal_per_100g: float
    protein_per_100g: float
    carbs_per_100g: float
    fat_per_100g: float
    score: float
    matched: str

    @property
    def serving_kcal(self) -> float:
        return self.kcal_per_100g * (self.serving_g / 100.0)


def _float(val: Any, default: float = 0.0) -> float:
    try:
        if val is None or pd.isna(val):
            return default
        return float(val)
    except (TypeError, ValueError):
        return default


def estimate_daily_targets(
    profile: dict[str, Any] | None,
    goal: str,
    explicit_calories: int | None = None,
) -> tuple[int, dict[str, float], list[str]]:
    """Compute target daily calories and macro grams from user metrics."""
    assumptions: list[str] = []
    profile = profile or {}

    if explicit_calories is not None:
        calories = int(explicit_calories)
        assumptions.append(f"Using explicit daily target of {calories} kcal.")
    else:
        weight = _float(profile.get("weight_kg") or profile.get("Weight"), 0.0)
        height = _float(profile.get("height_cm") or profile.get("Height"), 0.0)
        age = _float(profile.get("Age") or profile.get("age"), 30.0)
        gender = str(profile.get("Gender") or profile.get("gender") or "").strip().lower()
        activity_score = _float(profile.get("Physical Activity Level"), 55.0)

        if weight > 0 and height > 0:
            # Mifflin-St Jeor BMR
            s = -161.0 if gender.startswith("f") else 5.0
            bmr = 10.0 * weight + 6.25 * height - 5.0 * age + s
            if activity_score >= 80:
                factor = 1.65
            elif activity_score >= 60:
                factor = 1.50
            elif activity_score <= 35:
                factor = 1.25
            else:
                factor = 1.38
            tdee = bmr * factor
            assumptions.append(
                f"Estimated TDEE ({round(tdee)} kcal) via Mifflin-St Jeor from profile weight/height/age/activity."
            )
        else:
            bmi = str(profile.get("BMI Category") or "").strip().lower()
            base_tdee = 2400.0 if bmi in {"overweight", "obese"} else 2200.0
            if activity_score >= 80:
                base_tdee += 250.0
            elif activity_score <= 35:
                base_tdee -= 150.0
            tdee = base_tdee
            assumptions.append(
                "Estimated maintenance calories from activity/BMI profile because weight or height was not provided."
            )

        calories = int(round(max(1300.0, min(3800.0, tdee + GOAL_CALORIE_DELTA[goal]))))
        assumptions.append(f"Adjusted target to {calories} kcal/day for goal '{goal}'.")

    p_ratio, c_ratio, f_ratio = GOAL_MACRO_SPLITS[goal]
    macros = {
        "protein_g": round((calories * p_ratio) / 4.0, 1),
        "carbs_g": round((calories * c_ratio) / 4.0, 1),
        "fat_g": round((calories * f_ratio) / 9.0, 1),
    }
    return calories, macros, assumptions


def _derive_seed(
    explicit_seed: int | None,
    goal: str,
    diet: str,
    plan_type: str,
    calories: int,
) -> int:
    if explicit_seed is not None:
        return explicit_seed
    digest = hashlib.sha256(f"{goal}:{diet}:{plan_type}:{calories}".encode()).hexdigest()
    return int(digest[:8], 16)


def _to_candidate(row: dict[str, Any]) -> _Candidate:
    serving_g = _float(row.get("serving_g"), 100.0)
    if serving_g <= 0:
        serving_g = 100.0
    return _Candidate(
        slug=str(row.get("slug") or ""),
        name=str(row.get("name") or "Food"),
        category=str(row.get("category") or "prepared").lower(),
        serving_label=str(row.get("serving_label") or f"{int(round(serving_g))}g"),
        serving_g=serving_g,
        kcal_per_100g=max(1.0, _float(row.get("kcal"), 100.0)),
        protein_per_100g=max(0.0, _float(row.get("protein_g"), 0.0)),
        carbs_per_100g=max(0.0, _float(row.get("carbs_g"), 0.0)),
        fat_per_100g=max(0.0, _float(row.get("fat_g"), 0.0)),
        score=_float(row.get("score"), 0.5),
        matched=str(row.get("matched") or "balanced"),
    )


def _is_breakfast_friendly(cand: _Candidate) -> bool:
    lower = cand.name.lower()
    if any(token in lower for token in SAVOURY_BREAKFAST_EXCLUDE):
        return False
    return True


def _pick_component(
    pool: list[_Candidate],
    categories: set[str],
    used_today: set[str],
    recent_counts: dict[str, int],
    slot_name: str,
    day_index: int,
    seed: int,
) -> Optional[_Candidate]:
    eligible = [
        c
        for c in pool
        if c.category in categories
        and c.slug not in used_today
        and (slot_name != "BREAKFAST" or _is_breakfast_friendly(c))
    ]
    if not eligible:
        eligible = [c for c in pool if c.slug not in used_today and c.category not in {"treat", "condiment"}]
    if not eligible:
        return None

    def rank_key(cand: _Candidate) -> tuple[float, str]:
        repeat_penalty = recent_counts.get(cand.slug, 0) * 0.18
        # Small deterministic rotation jitter per day & seed for variety across the week
        h = int(hashlib.md5(f"{seed}:{day_index}:{slot_name}:{cand.slug}".encode()).hexdigest()[:6], 16)
        tie_nudge = (h % 100) * 0.0008
        return (cand.score - repeat_penalty + tie_nudge, cand.name)

    chosen = max(eligible, key=rank_key)
    used_today.add(chosen.slug)
    recent_counts[chosen.slug] = recent_counts.get(chosen.slug, 0) + 1
    return chosen


def _scale_servings(items: list[_Candidate], target_meal_kcal: float) -> list[float]:
    """Scale portion multipliers in 0.5 steps so meal kcal approaches target_meal_kcal."""
    if not items:
        return []
    servings = [1.0 for _ in items]
    current_kcal = sum(c.serving_kcal * s for c, s in zip(items, servings))

    # Increase primary energy-dense items (protein/grain/nut-seed) up to 2.5 servings, veg up to 2.0
    for _ in range(8):
        if current_kcal >= target_meal_kcal * 0.90:
            break
        best_idx = -1
        best_gain = 0.0
        for idx, cand in enumerate(items):
            max_s = 1.5 if cand.category in {"nut-seed", "drink"} else (2.0 if cand.category == "veg" else 2.5)
            if servings[idx] + 0.5 > max_s:
                continue
            gain = cand.serving_kcal * 0.5
            if gain > best_gain and current_kcal + gain <= target_meal_kcal * 1.15:
                best_gain = gain
                best_idx = idx
        if best_idx == -1:
            break
        servings[best_idx] += 0.5
        current_kcal += best_gain

    return servings


def _serialize_meal_item(cand: _Candidate, meal_type: str, servings: float) -> dict[str, Any]:
    factor = (cand.serving_g / 100.0) * servings
    return {
        "meal_type": meal_type,
        "food_slug": cand.slug,
        "food_name": cand.name,
        "category": cand.category,
        "serving_label": cand.serving_label,
        "serving_g": round(cand.serving_g, 1),
        "servings": servings,
        "kcal": round(cand.kcal_per_100g * factor, 1),
        "protein_g": round(cand.protein_per_100g * factor, 1),
        "carbs_g": round(cand.carbs_per_100g * factor, 1),
        "fat_g": round(cand.fat_per_100g * factor, 1),
        "score": round(cand.score, 4),
        "matched_reason": cand.matched,
    }


def generate_nutrition_plan(
    recommender: NutritionRecommender,
    request: NutritionPlanGenerateRequest,
    profile: dict[str, Any] | None = None,
) -> dict[str, Any]:
    """Assemble a personalized 1-day or 7-day nutrition plan using NutritionRecommender."""
    resolved_goal = request.goal or infer_goal(profile)
    resolved_diet = (request.diet or "none").strip().lower()
    days_count = request.days if request.days is not None else (7 if request.plan_type == "weekly" else 1)
    plan_type = "weekly" if days_count > 1 or request.plan_type == "weekly" else "daily"

    target_kcal, target_macros, assumptions = estimate_daily_targets(
        profile, resolved_goal, request.daily_calories
    )
    seed = _derive_seed(request.seed, resolved_goal, resolved_diet, plan_type, target_kcal)

    # Score the entire eligible food catalog using the existing NutritionRecommender
    excluded = {c.strip().lower() for c in request.excluded_categories if c and c.strip()}
    excluded.update({"treat", "condiment", "concentrate"})
    scored_df = recommender.recommend(
        profile=profile,
        goal=resolved_goal,
        diet=resolved_diet,
        top_n=len(recommender.foods),
        excluded_categories=sorted(excluded),
    )

    pool = [_to_candidate(row) for row in scored_df.to_dict(orient="records")]
    if not pool:
        # Fallback without auto-excluding categories if user filters were ultra-restrictive
        scored_df = recommender.recommend(
            profile=profile,
            goal=resolved_goal,
            diet=resolved_diet,
            top_n=len(recommender.foods),
            excluded_categories=request.excluded_categories,
        )
        pool = [_to_candidate(row) for row in scored_df.to_dict(orient="records")]

    if not pool:
        raise ValueError("No eligible foods remain after applying diet and category filters.")

    slots = MEAL_SLOTS_4 if request.meals_per_day == 4 else MEAL_SLOTS_3
    recent_counts: dict[str, int] = {}
    days_payload: list[dict[str, Any]] = []

    for day_idx in range(1, days_count + 1):
        used_today: set[str] = set()
        day_meals: list[dict[str, Any]] = []

        for meal_type, kcal_ratio in slots:
            slot_kcal = target_kcal * kcal_ratio
            components = SLOT_COMPONENTS[meal_type]
            picked: list[_Candidate] = []
            for _role, cats, _limit in components:
                cand = _pick_component(pool, cats, used_today, recent_counts, meal_type, day_idx, seed)
                if cand is not None:
                    picked.append(cand)
            if not picked:
                continue

            servings_list = _scale_servings(picked, slot_kcal)
            for cand, srv in zip(picked, servings_list):
                day_meals.append(_serialize_meal_item(cand, meal_type, srv))

        day_kcal = round(sum(m["kcal"] for m in day_meals), 1)
        day_p = round(sum(m["protein_g"] for m in day_meals), 1)
        day_c = round(sum(m["carbs_g"] for m in day_meals), 1)
        day_f = round(sum(m["fat_g"] for m in day_meals), 1)
        day_name = DAY_NAMES[(day_idx - 1) % 7] if days_count > 1 else "Daily Plan"

        days_payload.append(
            {
                "day_index": day_idx,
                "day_name": day_name,
                "total_kcal": day_kcal,
                "total_protein_g": day_p,
                "total_carbs_g": day_c,
                "total_fat_g": day_f,
                "meals": day_meals,
            }
        )

    avg_kcal = round(sum(d["total_kcal"] for d in days_payload) / len(days_payload), 1)
    avg_p = round(sum(d["total_protein_g"] for d in days_payload) / len(days_payload), 1)
    avg_c = round(sum(d["total_carbs_g"] for d in days_payload) / len(days_payload), 1)
    avg_f = round(sum(d["total_fat_g"] for d in days_payload) / len(days_payload), 1)

    if resolved_diet != "none":
        assumptions.append(f"Filtered strictly for '{resolved_diet}' diet.")
    if days_count > 1:
        assumptions.append(f"Rotated food choices across {days_count} days to maximize nutritional variety.")

    goal_label = resolved_goal.replace("_", " ").title()
    span_label = f"{days_count}-Day" if days_count > 1 else "1-Day"
    title = f"{span_label} {goal_label} Nutrition Plan"

    return {
        "generator_version": PLAN_GENERATOR_VERSION,
        "plan_type": plan_type,
        "days_count": days_count,
        "title": title,
        "profile_id": request.profile_id,
        "goal": resolved_goal,
        "inferred": request.goal is None,
        "diet": resolved_diet,
        "seed": seed,
        "target_daily_calories": target_kcal,
        "target_macros": target_macros,
        "average_daily_calories": avg_kcal,
        "average_macros": {
            "protein_g": avg_p,
            "carbs_g": avg_c,
            "fat_g": avg_f,
        },
        "days": days_payload,
        "assumptions": assumptions,
    }
