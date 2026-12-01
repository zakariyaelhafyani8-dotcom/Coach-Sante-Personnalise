import sys
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

from src.nutrition_recommender import (  # noqa: E402
    DIET_KEYWORDS,
    NutritionRecommender,
    build_target,
    infer_goal,
)


class NutritionTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.recommender = NutritionRecommender()

    def test_food_catalog(self):
        self.assertEqual(len(self.recommender.foods), 360)
        self.assertIn("protein_g", self.recommender.foods.columns)

    def test_infer_goal(self):
        self.assertEqual(infer_goal({"BMI Category": "Overweight"}), "weight_loss")
        self.assertEqual(infer_goal({"BMI Category": "Obese"}), "weight_loss")
        self.assertEqual(
            infer_goal({"BMI Category": "Normal", "Physical Activity Level": 90}),
            "muscle_gain",
        )
        self.assertEqual(
            infer_goal({"BMI Category": "Normal Weight", "Physical Activity Level": 50}),
            "maintenance",
        )

    def test_profile_adjusts_target(self):
        base = build_target({}, "maintenance")
        with_sleep_issue = build_target({"Sleep Disorder": "Insomnia"}, "maintenance")
        self.assertGreater(with_sleep_issue["magnesium_mg"], base["magnesium_mg"])
        self.assertLess(with_sleep_issue["sodium_mg"], base["sodium_mg"])

    def test_recommendations(self):
        results = self.recommender.recommend(
            {"BMI Category": "Overweight", "Physical Activity Level": 42},
            top_n=5,
        )
        self.assertEqual(len(results), 5)
        self.assertTrue(
            {"name", "category", "score", "matched"}.issubset(results.columns)
        )
        self.assertTrue((results["score"] >= 0).all())
        self.assertTrue((results["score"] <= 1).all())
        self.assertEqual(
            list(results["score"]),
            sorted(results["score"], reverse=True),
        )

    def test_diet_filter(self):
        results = self.recommender.recommend(
            {}, goal="maintenance", diet="vegan", top_n=20
        )
        names = results["name"].str.lower()
        for keyword in DIET_KEYWORDS["vegan"]:
            self.assertFalse(names.str.contains(keyword, regex=False).any())

    def test_excluded_categories(self):
        results = self.recommender.recommend(
            {},
            goal="maintenance",
            top_n=20,
            excluded_categories=["treat", "condiment"],
        )
        self.assertFalse(results["category"].isin(["treat", "condiment"]).any())

    def test_unknown_goal(self):
        with self.assertRaises(ValueError):
            self.recommender.recommend({}, goal="unknown", top_n=3)


if __name__ == "__main__":
    unittest.main(verbosity=2)
