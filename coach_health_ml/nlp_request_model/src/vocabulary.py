"""Single source of truth for the recommendation model's controlled vocabularies.

Every allowed value is read from ``exercise_recommender_bundle.joblib`` so the NLP
layer cannot drift away from the existing recommender.
"""

from __future__ import annotations

import os
import warnings
from dataclasses import dataclass
from functools import lru_cache
from pathlib import Path
from typing import Mapping

import joblib
from sklearn.exceptions import InconsistentVersionWarning


DEFAULT_BUNDLE_PATH = (
    Path(__file__).resolve().parents[2]
    / "models"
    / "exercise_recommender_bundle.joblib"
)

MULTILABEL_COLUMNS = (
    "primary_muscles",
    "secondary_muscles",
    "equipment",
    "goals",
)

CATEGORICAL_COLUMNS = (
    "level",
    "category",
    "force_type",
    "mechanic",
    "body_part",
)


@dataclass(frozen=True)
class Vocabulary:
    """Controlled values extracted from the recommender bundle."""

    multilabel: Mapping[str, tuple[str, ...]]
    categorical: Mapping[str, tuple[str, ...]]
    aliases: Mapping[str, str]
    feature_columns: tuple[str, ...]

    @property
    def columns(self) -> tuple[str, ...]:
        return MULTILABEL_COLUMNS + CATEGORICAL_COLUMNS

    def values(self, column: str) -> tuple[str, ...]:
        if column in self.multilabel:
            return self.multilabel[column]
        if column in self.categorical:
            return self.categorical[column]
        raise KeyError(f"Unknown vocabulary column: {column}")

    def is_allowed(self, column: str, value: str) -> bool:
        return value in self.values(column)

    def muscle_values(self) -> tuple[str, ...]:
        return tuple(dict.fromkeys(
            self.values("primary_muscles") + self.values("secondary_muscles")
        ))


@lru_cache(maxsize=1)
def load_vocabulary(bundle_path: str | Path | None = None) -> Vocabulary:
    """Load and cache the vocabularies from the recommender bundle."""

    path = Path(bundle_path or os.getenv("NLP_BUNDLE_PATH") or DEFAULT_BUNDLE_PATH)

    if not path.exists():
        raise FileNotFoundError(f"Recommender bundle not found: {path}")

    with warnings.catch_warnings():
        warnings.simplefilter("ignore", InconsistentVersionWarning)
        bundle = joblib.load(path)

    multilabel = {
        column: tuple(str(label) for label in bundle["multilabel_encoders"][column].classes_)
        for column in MULTILABEL_COLUMNS
    }
    categorical = {
        column: tuple(
            str(category) for category in bundle["categorical_encoders"][column].categories_[0]
        )
        for column in CATEGORICAL_COLUMNS
    }

    return Vocabulary(
        multilabel=multilabel,
        categorical=categorical,
        aliases=dict(bundle["english_aliases"]),
        feature_columns=tuple(bundle["feature_columns"]),
    )
