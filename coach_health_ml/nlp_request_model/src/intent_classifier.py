"""Supervised intent classification.

TF-IDF word n-grams feed three linear classifiers. Selection is performed on
the validation split only; the test split is touched once at final evaluation.
"""

from __future__ import annotations

import json
from functools import lru_cache
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
    precision_score,
    recall_score,
)
from sklearn.naive_bayes import MultinomialNB
from sklearn.pipeline import Pipeline
from sklearn.svm import LinearSVC

from .preprocessing import TextPreprocessor


SEED = 42
ARTIFACTS = Path(__file__).resolve().parents[1] / "artifacts" / "intent_classifier"
DATA = Path(__file__).resolve().parents[1] / "data" / "annotated" / "requests_annotated.jsonl"

processor = TextPreprocessor()


def load_splits(path: Path | None = None) -> pd.DataFrame:
    """Load the annotated dataset into a dataframe."""

    with (path or DATA).open(encoding="utf-8") as handle:
        rows = [json.loads(line) for line in handle]
    frame = pd.DataFrame(rows)
    frame["clean_text"] = frame["text"].apply(processor.normalize)
    return frame


def build_candidates() -> dict[str, Pipeline]:
    """Return the three candidate pipelines with fixed seeds."""

    def vectorizer() -> TfidfVectorizer:
        return TfidfVectorizer(
            ngram_range=(1, 2),
            min_df=2,
            sublinear_tf=True,
            strip_accents="unicode",
        )

    return {
        "logistic_regression": Pipeline([
            ("tfidf", vectorizer()),
            ("clf", LogisticRegression(
                C=5.0, class_weight="balanced", max_iter=2000,
                random_state=SEED,
            )),
        ]),
        "linear_svc": Pipeline([
            ("tfidf", vectorizer()),
            ("clf", LinearSVC(C=1.0, class_weight="balanced", random_state=SEED)),
        ]),
        "multinomial_nb": Pipeline([
            ("tfidf", vectorizer()),
            ("clf", MultinomialNB(alpha=0.3)),
        ]),
    }


def score_model(model: Pipeline, frame: pd.DataFrame) -> dict:
    """Compute classification metrics for one split."""

    predictions = model.predict(frame["clean_text"])
    return {
        "accuracy": accuracy_score(frame["intent"], predictions),
        "precision_macro": precision_score(
            frame["intent"], predictions, average="macro", zero_division=0
        ),
        "recall_macro": recall_score(
            frame["intent"], predictions, average="macro", zero_division=0
        ),
        "f1_macro": f1_score(
            frame["intent"], predictions, average="macro", zero_division=0
        ),
    }


def train_and_compare(frame: pd.DataFrame) -> tuple[dict[str, Pipeline], pd.DataFrame]:
    """Fit every candidate on train and score them on validation."""

    train = frame[frame["split"] == "train"]
    validation = frame[frame["split"] == "validation"]
    models = {}
    rows = []

    for name, pipeline in build_candidates().items():
        pipeline.fit(train["clean_text"], train["intent"])
        models[name] = pipeline
        rows.append({"model": name, **score_model(pipeline, validation)})

    return models, pd.DataFrame(rows).sort_values("f1_macro", ascending=False)


def evaluate(model: Pipeline, frame: pd.DataFrame) -> dict:
    """Final test evaluation with report and confusion matrix."""

    predictions = model.predict(frame["clean_text"])
    return {
        "metrics": score_model(model, frame),
        "report": classification_report(
            frame["intent"], predictions, output_dict=True, zero_division=0
        ),
        "confusion_matrix": confusion_matrix(frame["intent"], predictions),
        "labels": sorted(frame["intent"].unique()),
    }


def save_model(model: Pipeline, directory: Path | None = None) -> Path:
    target = directory or ARTIFACTS
    target.mkdir(parents=True, exist_ok=True)
    path = target / "intent_pipeline.joblib"
    joblib.dump(model, path)
    return path


@lru_cache(maxsize=1)
def load_intent_model(path: str | Path | None = None) -> Pipeline:
    target = Path(path) if path else ARTIFACTS / "intent_pipeline.joblib"
    return joblib.load(target)


class IntentClassifier:
    """Inference wrapper returning an intent and a calibrated-ish confidence."""

    def __init__(self, model: Pipeline | None = None) -> None:
        self.model = model or load_intent_model()

    def predict(self, text: str) -> tuple[str, float]:
        cleaned = processor.normalize(text)
        label = self.model.predict([cleaned])[0]

        if hasattr(self.model, "predict_proba"):
            probabilities = self.model.predict_proba([cleaned])[0]
            confidence = float(max(probabilities))
        else:
            scores = self.model.decision_function([cleaned])[0]
            exponent = np.exp(scores - np.max(scores))
            confidence = float(np.max(exponent / exponent.sum()))

        return str(label), confidence


if __name__ == "__main__":
    data = load_splits()
    fitted, comparison = train_and_compare(data)
    print(comparison.to_string(index=False))
    best_name = comparison.iloc[0]["model"]
    best = fitted[best_name]
    test = data[data["split"] == "test"]
    result = evaluate(best, test)
    print(f"\nselected: {best_name}")
    print("test metrics:", result["metrics"])
    print("saved:", save_model(best))
