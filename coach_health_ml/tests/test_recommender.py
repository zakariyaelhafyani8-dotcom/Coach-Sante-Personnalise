import sys
import unittest
import warnings
from pathlib import Path

from sklearn.exceptions import InconsistentVersionWarning


ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

from src.recommendation import load_recommender


class ExerciseRecommenderTests(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        with warnings.catch_warnings():
            warnings.simplefilter("ignore", InconsistentVersionWarning)
            cls.api = load_recommender()

    def test_recommend_with_profile(self):
        results = self.api.recommend_for_user(
            "I want to strengthen my shoulders with dumbbells, "
            "I am a beginner",
            profile_id=1,
            top_n=5,
        )

        self.assertEqual(len(results), 5)
        self.assertEqual(
            list(results.columns),
            ["exercise_id", "name", "score", "matched"],
        )
        self.assertEqual(
            results["name"].tolist(),
            [
                "Front Two-Dumbbell Raise",
                "Dumbbell Raise",
                "Dumbbell Shoulder Press",
                "Side-Lying External Rotation",
                "Seated Dumbbell Press",
            ],
        )
        self.assertTrue((results["score"] > 0).all())
        self.assertTrue(
            results["matched"].str.contains("primary_muscles=shoulders").all()
        )

    def test_recommend_without_profile(self):
        results = self.api.recommend_for_user(
            "chest barbell intermediate",
            top_n=3,
        )

        self.assertEqual(len(results), 3)
        self.assertEqual(
            results["name"].tolist(),
            [
                "Wide-Grip Decline Barbell Pullover",
                "Barbell Bench Press",
                "Barbell Guillotine Bench Press",
            ],
        )

    def test_unknown_profile_raises(self):
        with self.assertRaises(ValueError):
            self.api.recommend_for_user(
                "shoulders dumbbell beginner",
                profile_id=9999,
            )

    def test_lambda_changes_ranking(self):
        results_04 = self.api.recommend_for_user(
            "quadriceps body only beginner",
            top_n=3,
            lambda_=0.4,
        )
        results_10 = self.api.recommend_for_user(
            "quadriceps body only beginner",
            top_n=3,
            lambda_=1.0,
        )

        self.assertNotEqual(
            results_04["exercise_id"].tolist(),
            results_10["exercise_id"].tolist(),
        )

    def test_hard_constraints_are_respected(self):
        results = self.api.recommend_for_user(
            "shoulders dumbbell beginner",
            top_n=5,
        )

        self.assertTrue(
            results["matched"].str.contains("equipment=dumbbell").all()
        )
        self.assertTrue(results["matched"].str.contains("level=beginner").all())


if __name__ == "__main__":
    unittest.main(verbosity=2)
