"""Sleep, stress and activity clustering analysis."""

from __future__ import annotations

import warnings
from pathlib import Path

import joblib
import numpy as np
import pandas as pd

ROOT = Path(__file__).resolve().parents[1]
MODELS = ROOT / "models"
PROFILES_PATH = ROOT / "datasets" / "raw" / "health_profiles.csv"

PROFILE_KEYS = {
    "Age": "Age",
    "Sleep Duration": "Sleep Duration",
    "Quality of Sleep": "Quality of Sleep",
    "Physical Activity Level": "Physical Activity Level",
    "Stress Level": "Stress Level",
    "Heart Rate": "Heart Rate",
    "Daily Steps": "Daily Steps",
}

REQUEST_KEYS = {
    "age": "Age",
    "sleep_duration": "Sleep Duration",
    "quality_of_sleep": "Quality of Sleep",
    "physical_activity_level": "Physical Activity Level",
    "stress_level": "Stress Level",
    "heart_rate": "Heart Rate",
    "daily_steps": "Daily Steps",
}

ADVICE = {
    "short_sleep": "Aim for 7 to 9 hours of sleep and keep a regular bedtime.",
    "poor_sleep_quality": "Reduce evening screen time and keep the bedroom cool and dark.",
    "high_stress": "Add short recovery breaks, breathing exercises or light activity.",
    "low_activity": "Increase gradually toward 150 minutes of moderate activity per week.",
    "low_steps": "Add short walks to raise the daily step count progressively.",
    "high_heart_rate": "Track resting heart rate and discuss persistent elevation with a clinician.",
}


def _number(value, default: float = np.nan) -> float:
    try:
        if value is None or pd.isna(value):
            return default
        return float(value)
    except (TypeError, ValueError):
        return default


class LifestyleAnalyzer:
    def __init__(self, profiles: pd.DataFrame | None = None):
        with warnings.catch_warnings():
            warnings.filterwarnings("ignore", message="Trying to unpickle estimator")
            self.model = joblib.load(MODELS / "kmeans_model.pkl")
            self.scaler = joblib.load(MODELS / "scaler.pkl")
            self.imputer = joblib.load(MODELS / "imputer.pkl")
            self.features = joblib.load(MODELS / "features.pkl")
        self.profiles = (
            profiles.copy() if profiles is not None else pd.read_csv(PROFILES_PATH)
        )
        self._prepare()

    def _prepare(self) -> None:
        values = self.profiles[self.features].apply(pd.to_numeric, errors="coerce")
        imputed = self.imputer.transform(values)
        scaled = self.scaler.transform(imputed)
        self.profile_labels = pd.Series(self.model.predict(scaled), index=self.profiles.index)
        self.summaries = self.profiles.groupby(self.profile_labels)[self.features].mean()
        self.sizes = self.profile_labels.value_counts().sort_index()
        self.centroids = pd.DataFrame(
            self.scaler.inverse_transform(self.model.cluster_centers_),
            columns=self.features,
        )

    def _scale(self, values: dict) -> tuple[np.ndarray, np.ndarray]:
        frame = pd.DataFrame(
            [[values[feature] for feature in self.features]], columns=self.features
        )
        imputed = self.imputer.transform(frame)
        return imputed, self.scaler.transform(imputed)[0]

    def _values(self, profile: dict | None, overrides: dict | None) -> dict:
        values = {feature: np.nan for feature in self.features}
        profile = profile or {}
        for key, feature in PROFILE_KEYS.items():
            values[feature] = _number(profile.get(key, profile.get(feature)))
        for key, feature in REQUEST_KEYS.items():
            value = (overrides or {}).get(key)
            if value is not None:
                values[feature] = _number(value)
        return values

    @staticmethod
    def _traits(row: dict) -> list[str]:
        traits = []
        sleep = row["Sleep Duration"]
        quality = row["Quality of Sleep"]
        stress = row["Stress Level"]
        activity = row["Physical Activity Level"]
        steps = row["Daily Steps"]
        heart_rate = row["Heart Rate"]
        if sleep < 7:
            traits.append("short sleep")
        elif sleep > 8.5:
            traits.append("long sleep")
        else:
            traits.append("regular sleep")
        if quality < 6.5:
            traits.append("poor sleep quality")
        elif quality >= 8:
            traits.append("good sleep quality")
        else:
            traits.append("average sleep quality")
        if stress >= 7:
            traits.append("high stress")
        elif stress <= 4:
            traits.append("low stress")
        else:
            traits.append("moderate stress")
        if activity < 40:
            traits.append("low activity")
        elif activity >= 80:
            traits.append("high activity")
        else:
            traits.append("moderate activity")
        if heart_rate >= 80:
            traits.append("high heart rate")
        if steps < 5000:
            traits.append("low step count")
        elif steps >= 10000:
            traits.append("high step count")
        return traits

    @staticmethod
    def _assessment(row: dict, traits: list[str]) -> tuple[list[str], list[str], list[str]]:
        strengths = []
        risks = []
        advice = []
        if row["Sleep Duration"] >= 7 and row["Quality of Sleep"] >= 7:
            strengths.append("sleep duration and quality are in a healthy range")
        if row["Physical Activity Level"] >= 60 or row["Daily Steps"] >= 7000:
            strengths.append("activity level is sustained")
        if row["Stress Level"] <= 5:
            strengths.append("stress level is manageable")
        if row["Heart Rate"] < 75:
            strengths.append("resting heart rate is low")
        for trait in traits:
            if trait == "short sleep":
                risks.append("sleep duration below 7 hours")
                advice.append(ADVICE["short_sleep"])
            elif trait == "poor sleep quality":
                risks.append("sleep quality below 6.5/10")
                advice.append(ADVICE["poor_sleep_quality"])
            elif trait == "high stress":
                risks.append("stress level at 7 or above")
                advice.append(ADVICE["high_stress"])
            elif trait == "low activity":
                risks.append("physical activity below 40")
                advice.append(ADVICE["low_activity"])
            elif trait == "low step count":
                risks.append("daily steps below 5000")
                advice.append(ADVICE["low_steps"])
            elif trait == "high heart rate":
                risks.append("resting heart rate at 80 or above")
                advice.append(ADVICE["high_heart_rate"])
        return strengths, risks, advice

    def _neighbors(self, vector: np.ndarray, cluster: int, exclude_id: int | None) -> list[dict]:
        indices = self.profiles.index[self.profile_labels == cluster]
        candidates = []
        for index in indices:
            profile_id = int(self.profiles.loc[index, "Person ID"])
            if exclude_id is not None and profile_id == exclude_id:
                continue
            distance = float(
                np.linalg.norm(vector - self.scaler.transform(
                    self.imputer.transform(
                        self.profiles.loc[[index], self.features].apply(
                            pd.to_numeric, errors="coerce"
                        )
                    )
                )[0])
            )
            candidates.append({"profile_id": profile_id, "distance": round(distance, 4)})
        return sorted(candidates, key=lambda item: item["distance"])[:5]

    def analyze(
        self,
        profile: dict | None = None,
        overrides: dict | None = None,
        profile_id: int | None = None,
    ) -> dict:
        values = self._values(profile, overrides)
        _, scaled = self._scale(values)
        cluster = int(self.model.predict(scaled.reshape(1, -1))[0])
        distance = float(np.linalg.norm(scaled - self.model.cluster_centers_[cluster]))
        row = dict(zip(self.features, self.scaler.inverse_transform(scaled.reshape(1, -1))[0]))
        traits = self._traits(row)
        strengths, risks, advice = self._assessment(row, traits)
        summary = self.summaries.loc[cluster]
        return {
            "profile_id": profile_id,
            "cluster": cluster,
            "label": " · ".join(traits[:3]),
            "fit": round(float(1 / (1 + distance)), 4),
            "distance": round(distance, 4),
            "traits": traits,
            "values": {key: round(float(value), 2) for key, value in row.items()},
            "cluster_summary": {
                "size": int(self.sizes.loc[cluster]),
                "share": round(float(self.sizes.loc[cluster] / len(self.profiles)), 4),
                "means": {key: round(float(value), 2) for key, value in summary.items()},
            },
            "strengths": strengths,
            "risks": risks,
            "advice": advice,
            "neighbors": self._neighbors(scaled, cluster, profile_id),
        }
