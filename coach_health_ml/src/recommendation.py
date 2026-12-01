import re
import unicodedata
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from scipy.sparse import csr_matrix, hstack
from sklearn.metrics.pairwise import cosine_similarity


DEFAULT_MODEL_PATH = (
    Path(__file__).resolve().parents[1]
    / "models"
    / "exercise_recommender_bundle.joblib"
)


def load_recommender(model_path=None):
    if model_path is None:
        model_path = DEFAULT_MODEL_PATH

    return ExerciseRecommender(joblib.load(model_path))


class ExerciseRecommender:

    def __init__(self, artifacts):

        for key, value in artifacts.items():
            setattr(self, key, value)

        self.id_to_position = {
            exercise_id: position
            for position, exercise_id
            in enumerate(self.df_model["exercise_id"])
        }

    def normalize_text(self, value):

        text = unicodedata.normalize(
            "NFKD",
            str(value).lower()
        )

        text = "".join(
            character for character in text
            if not unicodedata.combining(character)
        )

        text = re.sub(
            r"[^a-z0-9]+",
            " ",
            text
        )

        return text.strip()

    def normalize_request(self, request):

        tokens = [
            self.english_aliases.get(token, token)
            for token in self.normalize_text(
                request
            ).split()
        ]

        return " ".join(tokens)

    def label_index(self, labels, value):

        positions = np.where(labels == value)[0]

        if len(positions) == 0:
            return None

        return int(positions[0])

    def profile_hints(self, profile):

        if profile is None:
            return {}, set()

        hints = {}
        excluded = set()

        activity = profile.get("Physical Activity Level")
        if pd.notna(activity):
            if activity < 45:
                hints["level"] = "beginner"
            elif activity < 75:
                hints["level"] = "intermediate"
            else:
                hints["level"] = "advanced"

        bmi = str(
            profile.get("BMI Category", "")
        ).strip().lower()

        if bmi in ("overweight", "obese"):
            hints["goal"] = "endurance"

        quality = profile.get("Quality of Sleep")
        disorder = profile.get("Sleep Disorder")

        if (
            pd.notna(quality) and quality <= 5
            or pd.notna(disorder)
        ):
            hints["goal"] = "mobility"
            hints["category"] = "stretching"

        heart_rate = profile.get("Heart Rate")
        stress = profile.get("Stress Level")

        if (
            pd.notna(heart_rate) and heart_rate >= 80
            or pd.notna(stress) and stress >= 7
        ):
            excluded = {
                "plyometrics",
                "olympicweightlifting",
                "strongman"
            }

        return hints, excluded

    def build_query_blocks(self, query_text, hints):

        query_tokens = set(query_text.split())
        named_blocks = []

        for column in self.multilabel_columns:

            encoder = self.multilabel_encoders[column]
            vector = np.zeros(
                (1, len(encoder.classes_)),
                dtype=np.float32
            )

            for index, label in enumerate(
                encoder.classes_
            ):

                label_tokens = set(
                    self.normalize_text(label).split()
                )

                if (
                    label_tokens
                    and label_tokens.issubset(query_tokens)
                ):
                    vector[0, index] = 1.0

            if column == "goals" and hints.get("goal"):

                position = self.label_index(
                    encoder.classes_,
                    hints["goal"]
                )

                if position is not None:
                    vector[0, position] = 1.0

            named_blocks.append(
                (column, csr_matrix(vector))
            )

        for column in self.categorical_columns:

            encoder = self.categorical_encoders[column]
            categories = encoder.categories_[0]
            vector = np.zeros(
                (1, len(categories)),
                dtype=np.float32
            )

            value = hints.get(column)

            for category in categories:
                if category in query_tokens:
                    value = category

            position = self.label_index(
                categories,
                value
            )

            if position is not None:
                vector[0, position] = 1.0

            named_blocks.append(
                (column, csr_matrix(vector))
            )

        named_blocks.append(
            (
                "tfidf",
                self.tfidf_vectorizer.transform(
                    [query_text]
                )
            )
        )

        weighted = [
            block * self.block_weights[name]
            for name, block in named_blocks
        ]

        return hstack(weighted).tocsr(), named_blocks

    def build_candidate_mask(self, excluded_categories):

        candidate_mask = np.ones(
            len(self.df_model),
            dtype=bool
        )

        if excluded_categories:

            encoder = self.categorical_encoders["category"]
            matrix = self.categorical_matrices["category"]

            for category in excluded_categories:
                position = self.label_index(
                    encoder.categories_[0],
                    category
                )
                if position is not None:
                    candidate_mask &= (
                        matrix[:, position] == 0
                    )

        return candidate_mask

    def build_hard_mask(
        self,
        named_blocks,
        excluded_categories
    ):

        mask = self.build_candidate_mask(
            excluded_categories
        )

        for name, block in named_blocks:

            if name not in self.hard_blocks:
                continue

            query_labels = block.nonzero()[1]

            if len(query_labels) == 0:
                continue

            if name in self.multilabel_columns:
                matrix = self.multilabel_matrices[name]
            else:
                matrix = self.categorical_matrices[name]

            for position in query_labels:
                mask &= (matrix[:, position] > 0)

        return mask

    def explain_match(self, position, named_blocks):

        matched = []

        for name, block in named_blocks:

            if name == "tfidf":
                continue

            query_labels = block.nonzero()[1]

            if len(query_labels) == 0:
                continue

            if name in self.multilabel_columns:
                labels = self.multilabel_encoders[name].classes_
                matrix = self.multilabel_matrices[name]
            else:
                labels = self.categorical_encoders[name].categories_[0]
                matrix = self.categorical_matrices[name]

            for label_position in query_labels:

                if matrix[position, label_position] > 0:
                    matched.append(
                        f"{name}={labels[label_position]}"
                    )

        return ", ".join(matched) or "-"

    def select_mmr(
        self,
        query_scores,
        similarity_matrix,
        candidate_mask,
        top_n,
        lambda_
    ):

        scores = query_scores.copy().astype(float)
        scores[~candidate_mask] = -1.0

        selected = []
        remaining = np.where(candidate_mask)[0].tolist()

        while len(selected) < top_n and remaining:

            mmr_values = []

            for position in remaining:

                relevance = scores[position]

                if selected:
                    redundancy = max(
                        similarity_matrix[
                            position, item
                        ]
                        for item in selected
                    )
                else:
                    redundancy = 0.0

                mmr_values.append(
                    lambda_ * relevance
                    - (1 - lambda_) * redundancy
                )

            best = int(np.argmax(mmr_values))

            selected.append(remaining[best])
            remaining.pop(best)

        return selected

    def recommend(
        self,
        request,
        profile=None,
        top_n=5,
        lambda_=None
    ):

        if lambda_ is None:
            lambda_ = self.default_lambda

        query_text = self.normalize_request(request)
        hints, excluded = self.profile_hints(profile)

        query_vector, named_blocks = (
            self.build_query_blocks(query_text, hints)
        )

        scores = cosine_similarity(
            query_vector,
            self.item_features
        ).ravel()

        hard_mask = self.build_hard_mask(
            named_blocks,
            excluded
        )

        if hard_mask.sum() < top_n:
            hard_mask = self.build_candidate_mask(
                excluded
            )

        selected = self.select_mmr(
            scores,
            self.item_similarity,
            hard_mask,
            top_n,
            lambda_
        )

        results = []

        for position in selected:

            results.append({
                "exercise_id": self.df_model.iloc[position]["exercise_id"],
                "name": self.df_model.iloc[position]["name"],
                "score": round(float(scores[position]), 4),
                "matched": self.explain_match(
                    position,
                    named_blocks
                )
            })

        return pd.DataFrame(results)

    def recommend_for_user(
        self,
        request,
        profile_id=None,
        top_n=5,
        lambda_=None
    ):

        profile = None

        if profile_id is not None:

            column = self.profile_id_column
            rows = self.profiles[
                self.profiles[column] == profile_id
            ]

            if rows.empty:
                raise ValueError(
                    f"Unknown profile_id: {profile_id}"
                )

            profile = rows.iloc[0].to_dict()

        return self.recommend(
            request,
            profile=profile,
            top_n=top_n,
            lambda_=lambda_
        )
