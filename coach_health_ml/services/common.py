"""Shared utilities for the four Coach Santé FastAPI microservices."""

from __future__ import annotations

import json
import os
import warnings
from pathlib import Path
from typing import Any

import joblib
import pandas as pd
from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse
from sklearn.exceptions import InconsistentVersionWarning

PROJECT_ROOT = Path(__file__).resolve().parents[1]
BUNDLE_PATH = PROJECT_ROOT / "models" / "exercise_recommender_bundle.joblib"
EXERCISES_CSV_PATH = PROJECT_ROOT / "datasets" / "processed" / "Exercices_data_clean.csv"
PROFILES_CSV_PATH = PROJECT_ROOT / "datasets" / "raw" / "health_profiles.csv"

PROFILE_FIELD_ALIASES = {
    "person_id": "Person ID",
    "Person ID": "Person ID",
    "gender": "Gender",
    "Gender": "Gender",
    "age": "Age",
    "Age": "Age",
    "occupation": "Occupation",
    "Occupation": "Occupation",
    "sleep_duration": "Sleep Duration",
    "Sleep Duration": "Sleep Duration",
    "quality_of_sleep": "Quality of Sleep",
    "Quality of Sleep": "Quality of Sleep",
    "physical_activity_level": "Physical Activity Level",
    "Physical Activity Level": "Physical Activity Level",
    "stress_level": "Stress Level",
    "Stress Level": "Stress Level",
    "bmi_category": "BMI Category",
    "BMI Category": "BMI Category",
    "blood_pressure": "Blood Pressure",
    "Blood Pressure": "Blood Pressure",
    "heart_rate": "Heart Rate",
    "Heart Rate": "Heart Rate",
    "daily_steps": "Daily Steps",
    "Daily Steps": "Daily Steps",
    "sleep_disorder": "Sleep Disorder",
    "Sleep Disorder": "Sleep Disorder",
}


def suppress_sklearn_pickle_warnings() -> None:
    """Ignore scikit-learn version mismatch warnings for pre-trained artifacts."""
    warnings.filterwarnings("ignore", category=InconsistentVersionWarning)
    warnings.filterwarnings("ignore", message="Trying to unpickle estimator")


def load_profiles_frame() -> pd.DataFrame:
    """Load health profiles from PostgreSQL if configured, else from CSV."""
    if os.getenv("DATABASE_URL"):
        from src.database import load_recommender_state

        return load_recommender_state()["profiles"]
    return pd.read_csv(PROFILES_CSV_PATH)


def load_exercise_recommender():
    """Load the pre-trained ExerciseRecommender from bundle (or DB + bundle)."""
    from src.recommendation import ExerciseRecommender

    suppress_sklearn_pickle_warnings()
    artifacts = joblib.load(BUNDLE_PATH)
    if os.getenv("DATABASE_URL"):
        from src.database import load_recommender_state

        artifacts.update(load_recommender_state())
    return ExerciseRecommender(artifacts)


def load_exercise_metadata() -> dict[str, dict[str, str | None]]:
    """Load description and image_url indexed by exercise_id when available."""
    metadata: dict[str, dict[str, str | None]] = {}
    if not EXERCISES_CSV_PATH.exists():
        return metadata
    frame = pd.read_csv(
        EXERCISES_CSV_PATH,
        usecols=["exercise_id", "description", "image_url"],
    )
    for row in frame.itertuples():
        metadata[str(row.exercise_id)] = {
            "description": None if pd.isna(row.description) else str(row.description),
            "image_url": None if pd.isna(row.image_url) else str(row.image_url),
        }
    try:
        from src.migrate_database import load_image_urls

        for exercise_id, image_url in load_image_urls().items():
            entry = metadata.setdefault(exercise_id, {"description": None, "image_url": None})
            if image_url:
                entry["image_url"] = image_url
    except Exception:
        pass
    return metadata


def normalize_profile_dict(raw_profile: dict[str, Any] | None) -> dict[str, Any] | None:
    """Normalize snake_case or Title Case profile keys to the ML models' schema."""
    if raw_profile is None:
        return None
    normalized: dict[str, Any] = {}
    for key, value in raw_profile.items():
        if value is None:
            continue
        target_key = PROFILE_FIELD_ALIASES.get(key, key)
        normalized[target_key] = value
    return normalized


def resolve_profile(
    profiles_df: pd.DataFrame,
    profile_id: int | None,
    dynamic_profile: dict[str, Any] | None,
    id_column: str = "Person ID",
) -> dict[str, Any] | None:
    """Resolve a profile from profile_id and/or dynamic profile overrides."""
    resolved: dict[str, Any] | None = None
    if profile_id is not None:
        rows = profiles_df[profiles_df[id_column] == profile_id]
        if rows.empty:
            raise KeyError(f"Unknown profile_id: {profile_id}")
        resolved = rows.iloc[0].to_dict()
    normalized = normalize_profile_dict(dynamic_profile)
    if normalized:
        resolved = {**(resolved or {}), **normalized}
    return resolved


def _tokens(recommender, value: Any) -> set[str]:
    text = "" if value is None or pd.isna(value) else str(value)
    return set(recommender.normalize_text(text).split())


def apply_exercise_exclusions(
    recommender,
    results: pd.DataFrame,
    excluded_equipment: list[str] | None = None,
    excluded_muscles: list[str] | None = None,
) -> pd.DataFrame:
    """Post-filter recommended exercises against excluded equipment and muscles."""
    if not excluded_equipment and not excluded_muscles:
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
            for value in (excluded_equipment or [])
        ):
            continue
        if any(
            _tokens(recommender, value).issubset(muscle_tokens)
            for value in (excluded_muscles or [])
        ):
            continue
        kept.append(row)

    if not kept:
        return results.iloc[0:0]
    return pd.DataFrame(kept).reset_index(drop=True)


def dataframe_to_records(frame: pd.DataFrame) -> list[dict[str, Any]]:
    """Convert a DataFrame to JSON-safe dicts with NaNs converted to None."""
    return json.loads(frame.to_json(orient="records"))


def register_error_handlers(app: FastAPI) -> None:
    """Register consistent JSON error handlers on a FastAPI application."""

    @app.exception_handler(Exception)
    async def unhandled_exception_handler(_request: Request, exc: Exception):
        return JSONResponse(
            status_code=500,
            content={"detail": f"Internal service error: {type(exc).__name__}"},
        )
