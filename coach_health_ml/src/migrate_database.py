"""Migrate the recommender bundle data into PostgreSQL."""

from __future__ import annotations

import json
import os
import re
import warnings
from pathlib import Path

import joblib
import pandas as pd

from src.database import build_database

ROOT = Path(__file__).resolve().parents[1]
BUNDLE_PATH = ROOT / "models" / "exercise_recommender_bundle.joblib"
CSV_PATH = ROOT / "datasets" / "processed" / "Exercices_data_clean.csv"
FOODS_PATH = ROOT / "datasets" / "raw" / "foods.csv"
SITE_PATH = ROOT / "datasets" / "raw" / "exercise-dataset-main" / "exercises.json"
SITE_BASE = "https://exercise-dataset.com/"

SITE_ALIASES = {
    "abs-wheel-rollout": "ab-wheel-rollout",
    "band-assisted-pull-up": "band-assisted-pull-ups",
    "concentration-curls": "concentration-curl",
    "decline-dumbbell-flyes": "decline-db-fly",
    "donkey-calf-raises": "donkey-calf-raise",
    "dumbbell-flyes": "db-fly",
    "dumbbell-lunges": "db-lunge",
    "dumbbell-preacher-curls": "db-preacher-curl",
    "dumbbell-skullcrusher": "db-skull-crusher",
    "incline-dumbbell-flyes": "incline-dumbbell-fly",
    "incline-hammer-curls": "incline-hammer-curl",
    "kettlebell-windmill": "kettlebell-windmills",
    "leg-extensions": "leg-extension",
    "lying-leg-curls": "single-leg-lying-leg-curl",
    "machine-preacher-curls": "machine-preacher-curl",
    "one-arm-kettlebell-swings": "one-arm-kettlebell-swing",
    "rack-pulls": "rack-pull",
    "reverse-crunch": "reverse-crunches",
    "reverse-grip-bent-over-rows": "reverse-grip-bent-over-row",
    "scapular-pull-up": "scapular-pull-ups",
    "scissor-kick": "scissor-kicks",
    "seated-cable-rows": "seated-cable-row",
    "split-squats": "split-squat",
    "standing-calf-raises": "standing-calf-raise",
    "weighted-pull-ups": "weighted-pull-up",
    "worlds-greatest-stretch": "worlds-greatest-stretch",
    "zercher-squats": "zercher-squat",
}


def _slug(value) -> str:
    return re.sub(r"[^a-z0-9]+", "-", str(value).lower()).strip("-")


def load_site_data() -> tuple[dict, dict]:
    if not SITE_PATH.exists():
        return {}, {}
    entries = json.loads(SITE_PATH.read_text())["exercises"]
    images = {}
    by_name = {}
    for entry in entries:
        by_name[_slug(entry["name_en"])] = entry["id"]
        flat = entry.get("images", {}).get("flat", {})
        path = flat.get("main") or flat.get("peak")
        if path:
            images[entry["id"]] = SITE_BASE + path
    return images, by_name


def load_image_urls() -> dict:
    if not CSV_PATH.exists():
        return {}
    frame = pd.read_csv(
        CSV_PATH, usecols=["exercise_id", "image_url", "source", "name"]
    )
    site_images, site_by_name = load_site_data()
    result = {}
    for row in frame.itertuples():
        exercise_id = str(row.exercise_id)
        image_url = None if pd.isna(row.image_url) else str(row.image_url)
        source = str(row.source)
        site_id = None
        if exercise_id.startswith("repdb:"):
            site_id = exercise_id.split(":", 1)[1]
        elif "RepDB" in source and "Kinetic" in source:
            name_slug = _slug(row.name)
            site_id = SITE_ALIASES.get(name_slug) or site_by_name.get(name_slug)
        if site_id in site_images:
            image_url = site_images[site_id]
        result[exercise_id] = image_url
    return result


def load_foods() -> pd.DataFrame | None:
    if not FOODS_PATH.exists():
        return None
    return pd.read_csv(FOODS_PATH)


def main() -> None:
    if not os.getenv("DATABASE_URL"):
        raise SystemExit("DATABASE_URL is not set")
    if os.getenv("ALLOW_ML_REBUILD", "false").strip().lower() != "true":
        raise SystemExit("Set ALLOW_ML_REBUILD=true to authorize rebuilding the ML schema")
    with warnings.catch_warnings():
        warnings.filterwarnings("ignore", message="Trying to unpickle estimator")
        artifacts = joblib.load(BUNDLE_PATH)
    image_urls = load_image_urls()
    foods = load_foods()
    build_database(artifacts, BUNDLE_PATH, image_urls=image_urls, foods=foods)
    print(
        f"Migrated {len(artifacts['df_model'])} exercises, "
        f"{len(artifacts['profiles'])} profiles and "
        f"{0 if foods is None else len(foods)} foods into PostgreSQL "
        f"({sum(value is not None for value in image_urls.values())} images)"
    )


if __name__ == "__main__":
    main()
