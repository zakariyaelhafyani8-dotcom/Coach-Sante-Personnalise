"""Bridge to the unchanged exercise recommender.

External modules are loaded by path to avoid a package-name collision with the
NLP ``src`` package. Exclusions are applied here as a post-filter; they are not
pushed into the matcher string, where they would become positive hard blocks.
"""

from __future__ import annotations

import importlib.util
import os
import sys
import warnings
from functools import lru_cache
from pathlib import Path

import joblib
import pandas as pd

PROJECT_ROOT = Path(__file__).resolve().parents[2]
BUNDLE_PATH = PROJECT_ROOT / "models" / "exercise_recommender_bundle.joblib"
_PROJECT_MODULES = {}


def load_project_module(name: str, filename: str):
    if name not in _PROJECT_MODULES:
        path = PROJECT_ROOT / "src" / filename
        spec = importlib.util.spec_from_file_location(name, path)
        if spec is None or spec.loader is None:
            raise ImportError(f"Cannot load module from {path}")
        module = importlib.util.module_from_spec(spec)
        sys.modules[name] = module
        spec.loader.exec_module(module)
        _PROJECT_MODULES[name] = module
    return _PROJECT_MODULES[name]


def load_bundle_artifacts() -> dict:
    with warnings.catch_warnings():
        warnings.filterwarnings("ignore", message="Trying to unpickle estimator")
        return joblib.load(BUNDLE_PATH)


def load_external_recommender():
    module = load_project_module("exercise_recommendation", "recommendation.py")
    artifacts = load_bundle_artifacts()
    if os.getenv("DATABASE_URL"):
        database = load_project_module("coach_health_database", "database.py")
        artifacts.update(database.load_recommender_state())
    return module.ExerciseRecommender(artifacts)


@lru_cache(maxsize=1)
def get_recommender():
    return load_external_recommender()


def load_nutrition_recommender():
    module = load_project_module("nutrition_recommendation", "nutrition_recommender.py")
    foods = None
    if os.getenv("DATABASE_URL"):
        database = load_project_module("coach_health_database", "database.py")
        foods = database.load_food_frame()
        if foods.empty:
            foods = None
    return module.NutritionRecommender(foods=foods)


@lru_cache(maxsize=1)
def get_nutrition_recommender():
    return load_nutrition_recommender()


def load_lifestyle_analyzer():
    module = load_project_module("lifestyle_analysis_service", "lifestyle_analysis.py")
    profiles = get_recommender().profiles
    return module.LifestyleAnalyzer(profiles=profiles)


@lru_cache(maxsize=1)
def get_lifestyle_analyzer():
    return load_lifestyle_analyzer()


def analyze_lifestyle(profile_id: int | None = None,
                      overrides: dict | None = None) -> dict:
    profile = load_profile(profile_id) if profile_id is not None else None
    return get_lifestyle_analyzer().analyze(
        profile=profile, overrides=overrides, profile_id=profile_id
    )


def infer_nutrition_goal(profile: dict | None) -> str:
    module = load_project_module(
        "nutrition_recommendation", "nutrition_recommender.py"
    )
    return module.infer_goal(profile)


def load_profile(profile_id: int):
    recommender = get_recommender()
    column = recommender.profile_id_column
    rows = recommender.profiles[recommender.profiles[column] == profile_id]
    if rows.empty:
        raise ValueError(f"Unknown profile_id: {profile_id}")
    return rows.iloc[0].to_dict()


def recommend_foods(profile_id: int | None = None, goal: str | None = None,
                    diet: str | None = None, top_n: int = 5,
                    excluded_categories: list[str] | None = None) -> tuple[pd.DataFrame, dict | None]:
    profile = load_profile(profile_id) if profile_id is not None else None
    results = get_nutrition_recommender().recommend(
        profile=profile,
        goal=goal,
        diet=diet,
        top_n=top_n,
        excluded_categories=excluded_categories,
    )
    return results, profile


def _tokens(recommender, value) -> set[str]:
    text = "" if value is None or pd.isna(value) else str(value)
    return set(recommender.normalize_text(text).split())


def apply_exclusions(recommender, results: pd.DataFrame, parsed) -> pd.DataFrame:
    if not parsed.excluded_equipment and not parsed.excluded_muscles:
        return results

    lookup = recommender.df_model.set_index("exercise_id")
    kept = []
    for _, row in results.iterrows():
        exercise = lookup.loc[row["exercise_id"]]
        equipment_tokens = _tokens(recommender, exercise.get("equipment"))
        muscle_tokens = _tokens(recommender, exercise.get("primary_muscles")) | _tokens(
            recommender, exercise.get("secondary_muscles")
        )
        if any(
            _tokens(recommender, value).issubset(equipment_tokens)
            for value in parsed.excluded_equipment
        ):
            continue
        if any(
            _tokens(recommender, value).issubset(muscle_tokens)
            for value in parsed.excluded_muscles
        ):
            continue
        kept.append(row)

    if not kept:
        return results.iloc[0:0]
    return pd.DataFrame(kept).reset_index(drop=True)


def recommend(parsed, top_n: int = 5, lambda_: float | None = None,
              apply_post_filter: bool = True,
              profile_id: int | None = None) -> pd.DataFrame:
    recommender = get_recommender()
    fetch_n = top_n * 3 if apply_post_filter else top_n
    results = recommender.recommend_for_user(
        parsed.recommender_request,
        profile_id=profile_id,
        top_n=fetch_n,
        lambda_=lambda_,
    )
    if apply_post_filter:
        results = apply_exclusions(recommender, results, parsed)
    results = results.head(top_n).reset_index(drop=True)
    lookup = recommender.df_model.set_index("exercise_id")
    for column in ("description", "image_url"):
        if column in lookup.columns:
            values = results["exercise_id"].map(lookup[column])
            results[column] = values.where(values.notna(), None)
    return results
