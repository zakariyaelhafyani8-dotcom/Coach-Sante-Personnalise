"""Profile-driven food recommendation."""

from __future__ import annotations

import os
from pathlib import Path

import numpy as np
import pandas as pd
from sklearn.preprocessing import MinMaxScaler

ROOT = Path(__file__).resolve().parents[1]
FOODS_PATH = ROOT / "datasets" / "raw" / "foods.csv"

FEATURES = [
    "kcal",
    "protein_g",
    "fiber_g",
    "carbs_g",
    "fat_g",
    "sugar_g",
    "sat_fat_g",
    "sodium_mg",
    "magnesium_mg",
    "potassium_mg",
]

WEIGHTS = {
    "kcal": 1.0,
    "protein_g": 1.4,
    "fiber_g": 1.3,
    "carbs_g": 0.8,
    "fat_g": 0.8,
    "sugar_g": 1.2,
    "sat_fat_g": 1.0,
    "sodium_mg": 1.0,
    "magnesium_mg": 0.7,
    "potassium_mg": 0.7,
}

GOAL_TARGETS = {
    "weight_loss": {
        "kcal": 0.10,
        "protein_g": 0.85,
        "fiber_g": 0.90,
        "carbs_g": 0.25,
        "fat_g": 0.25,
        "sugar_g": 0.05,
        "sat_fat_g": 0.05,
        "sodium_mg": 0.20,
        "magnesium_mg": 0.65,
        "potassium_mg": 0.70,
    },
    "maintenance": {
        "kcal": 0.50,
        "protein_g": 0.60,
        "fiber_g": 0.70,
        "carbs_g": 0.50,
        "fat_g": 0.50,
        "sugar_g": 0.30,
        "sat_fat_g": 0.25,
        "sodium_mg": 0.40,
        "magnesium_mg": 0.55,
        "potassium_mg": 0.60,
    },
    "muscle_gain": {
        "kcal": 0.85,
        "protein_g": 0.95,
        "fiber_g": 0.50,
        "carbs_g": 0.80,
        "fat_g": 0.55,
        "sugar_g": 0.35,
        "sat_fat_g": 0.30,
        "sodium_mg": 0.45,
        "magnesium_mg": 0.60,
        "potassium_mg": 0.70,
    },
}

DIET_KEYWORDS = {
    "vegetarian": [
        "chicken", "beef", "pork", "turkey", "fish", "salmon", "tuna",
        "shrimp", "lobster", "tilapia", "flounder", "halibut", "bacon",
        "ham", "steak", "sardine", "anchov", "crab", "clam", "oyster",
        "scallop", "duck", "lamb", "veal",
    ],
    "vegan": [
        "chicken", "beef", "pork", "turkey", "fish", "salmon", "tuna",
        "shrimp", "lobster", "tilapia", "flounder", "halibut", "bacon",
        "ham", "steak", "sardine", "anchov", "crab", "clam", "oyster",
        "scallop", "duck", "lamb", "veal", "milk", "cheese", "yogurt",
        "egg", "whey", "butter", "honey", "cream", "casein", "gelatin",
    ],
    "halal": ["pork", "bacon", "ham", "alcohol", "beer", "wine"],
    "gluten_free": [
        "wheat", "barley", "rye", "bread", "pasta", "flour", "bagel",
        "pretzel", "cereal",
    ],
}

CATEGORY_BONUSES = {
    "weight_loss": {"veg", "fruit", "legume", "protein-source"},
    "muscle_gain": {"protein-source", "grain", "nut-seed"},
}

CATEGORY_PENALTIES = {"treat": 0.25, "condiment": 0.15, "concentrate": 0.10}

GOAL_CATEGORY_PENALTIES = {
    "weight_loss": {"nut-seed": 0.10},
    "muscle_gain": {},
}


def _number(value, default: float = 0.0) -> float:
    try:
        if pd.isna(value):
            return default
        return float(value)
    except (TypeError, ValueError):
        return default


def _text(value) -> str:
    if value is None or pd.isna(value):
        return ""
    return str(value)


def infer_goal(profile: dict | None) -> str:
    profile = profile or {}
    bmi = " ".join(_text(profile.get("BMI Category")).lower().split())
    activity = _number(profile.get("Physical Activity Level"), 50)
    if bmi in {"overweight", "obese"}:
        return "weight_loss"
    if bmi == "normal" and activity >= 80:
        return "muscle_gain"
    return "maintenance"


def build_target(profile: dict | None, goal: str) -> dict:
    if goal not in GOAL_TARGETS:
        raise ValueError(f"Unknown goal: {goal}")
    profile = profile or {}
    target = dict(GOAL_TARGETS[goal])

    stress = _number(profile.get("Stress Level"), 0)
    sleep_disorder = _text(profile.get("Sleep Disorder")).strip()
    if stress >= 7 or sleep_disorder:
        for feature in ("magnesium_mg", "potassium_mg", "fiber_g"):
            target[feature] += 0.15
        target["sodium_mg"] -= 0.10

    heart_rate = _number(profile.get("Heart Rate"), 0)
    if heart_rate >= 80:
        target["sat_fat_g"] -= 0.10
        target["sodium_mg"] -= 0.10

    activity = _number(profile.get("Physical Activity Level"), 50)
    if activity >= 80:
        target["protein_g"] += 0.10
        target["carbs_g"] += 0.10
        target["kcal"] += 0.10
    elif activity <= 40:
        target["kcal"] -= 0.15
        target["carbs_g"] -= 0.10

    return {feature: float(np.clip(target[feature], 0.0, 1.0)) for feature in FEATURES}


def _diet_exclusions(diet: str | None) -> set:
    value = _text(diet).strip().lower()
    if value in {"", "none", "no restriction"}:
        return set()
    if value not in DIET_KEYWORDS:
        raise ValueError(f"Unknown diet: {diet}")
    return set(DIET_KEYWORDS[value])


def _explanation(values: pd.Series, target: dict) -> str:
    matched = []
    for feature in FEATURES:
        if target[feature] >= 0.60 and values[feature] >= 0.60:
            matched.append(f"high_{feature}")
        elif target[feature] <= 0.20 and values[feature] <= 0.20:
            matched.append(f"low_{feature}")
    return " | ".join(matched[:3]) or "balanced"


class NutritionRecommender:
    def __init__(self, foods: pd.DataFrame | None = None):
        self.foods = foods.copy() if foods is not None else self._default_foods()
        self._prepare()

    @staticmethod
    def _default_foods() -> pd.DataFrame:
        if os.getenv("DATABASE_URL"):
            from src.database import load_food_frame

            frame = load_food_frame()
            if not frame.empty:
                return frame
        return pd.read_csv(FOODS_PATH)

    def _prepare(self) -> None:
        values = self.foods[FEATURES].apply(pd.to_numeric, errors="coerce")
        values = values.fillna(values.median())
        self.scaler = MinMaxScaler()
        self.matrix = pd.DataFrame(
            self.scaler.fit_transform(values), columns=FEATURES, index=self.foods.index
        )

    def recommend(
        self,
        profile: dict | None = None,
        goal: str | None = None,
        diet: str | None = None,
        top_n: int = 5,
        excluded_categories: list[str] | None = None,
    ) -> pd.DataFrame:
        profile = profile or {}
        resolved_goal = goal or infer_goal(profile)
        target = build_target(profile, resolved_goal)
        keywords = _diet_exclusions(diet)
        excluded = {str(value).lower() for value in excluded_categories or []}

        keep = np.ones(len(self.foods), dtype=bool)
        categories = self.foods["category"].astype(str).str.lower()
        names = self.foods["name"].astype(str).str.lower()
        for category in excluded:
            keep &= categories != category
        for keyword in keywords:
            keep &= ~names.str.contains(keyword, regex=False)

        weights = np.array([WEIGHTS[feature] for feature in FEATURES])
        distance = np.average(
            np.abs(self.matrix[FEATURES].to_numpy() - np.array([target[f] for f in FEATURES])),
            axis=1,
            weights=weights,
        )
        scores = pd.Series(1.0 - distance, index=self.foods.index)
        scores -= self.foods["category"].map(CATEGORY_PENALTIES).fillna(0.0)
        scores -= self.foods["category"].map(
            GOAL_CATEGORY_PENALTIES.get(resolved_goal, {})
        ).fillna(0.0)
        for category in CATEGORY_BONUSES.get(resolved_goal, set()):
            scores[categories == category] += 0.05
        scores = scores.clip(0.0, 1.0)

        frame = self.foods.loc[keep].copy()
        frame["score"] = scores.loc[frame.index]
        frame["matched"] = [
            _explanation(self.matrix.loc[index], target) for index in frame.index
        ]
        frame = frame.sort_values(["score", "name"], ascending=[False, True]).head(top_n)

        columns = [
            "slug", "name", "category", "serving_label", "serving_g",
            "kcal", "protein_g", "fiber_g", "carbs_g", "fat_g",
            "score", "matched",
        ]
        return frame[columns].reset_index(drop=True)
