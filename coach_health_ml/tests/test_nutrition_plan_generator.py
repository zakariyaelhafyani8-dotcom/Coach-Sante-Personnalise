import unittest

from fastapi.testclient import TestClient

from services.nutrition_plan_generator import (
    NutritionPlanGenerateRequest,
    generate_nutrition_plan,
)
from services.nutrition_service import app
from src.nutrition_recommender import DIET_KEYWORDS, NutritionRecommender


class NutritionPlanGeneratorTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.recommender = NutritionRecommender()
        cls.client = TestClient(app)

    def test_daily_plan_has_one_day_and_expected_meal_slots(self):
        req = NutritionPlanGenerateRequest(
            plan_type="daily",
            goal="muscle_gain",
            diet="none",
            meals_per_day=4,
            profile={"weight_kg": 80, "height_cm": 180, "age": 27, "gender": "MALE"},
            seed=42,
        )
        plan = generate_nutrition_plan(self.recommender, req, profile=req.profile)

        self.assertEqual(plan["plan_type"], "daily")
        self.assertEqual(plan["days_count"], 1)
        self.assertEqual(len(plan["days"]), 1)
        meal_types = {m["meal_type"] for m in plan["days"][0]["meals"]}
        self.assertEqual(meal_types, {"BREAKFAST", "LUNCH", "DINNER", "SNACK"})
        self.assertGreater(plan["days"][0]["total_kcal"], 1200)
        self.assertGreater(plan["days"][0]["total_protein_g"], 50)

    def test_weekly_plan_has_seven_distinct_days_and_respects_vegan_diet(self):
        req = NutritionPlanGenerateRequest(
            plan_type="weekly",
            goal="weight_loss",
            diet="vegan",
            meals_per_day=3,
            seed=99,
        )
        plan = generate_nutrition_plan(self.recommender, req, profile=None)

        self.assertEqual(plan["plan_type"], "weekly")
        self.assertEqual(plan["days_count"], 7)
        self.assertEqual(len(plan["days"]), 7)
        self.assertEqual([d["day_index"] for d in plan["days"]], [1, 2, 3, 4, 5, 6, 7])

        vegan_forbidden = set(DIET_KEYWORDS["vegan"])
        day_signatures = set()
        for day in plan["days"]:
            meal_types = {m["meal_type"] for m in day["meals"]}
            self.assertEqual(meal_types, {"BREAKFAST", "LUNCH", "DINNER"})
            day_signatures.add(tuple(m["food_slug"] for m in day["meals"]))
            for meal in day["meals"]:
                lower_name = meal["food_name"].lower()
                self.assertFalse(any(k in lower_name for k in vegan_forbidden), meal["food_name"])

        # Weekly plan must rotate foods across days
        self.assertGreater(len(day_signatures), 2)

    def test_generation_is_deterministic_for_same_seed(self):
        req = NutritionPlanGenerateRequest(
            plan_type="weekly", goal="maintenance", diet="halal", seed=123
        )
        first = generate_nutrition_plan(self.recommender, req)
        second = generate_nutrition_plan(self.recommender, req)
        self.assertEqual(first, second)

    def test_nutrition_service_generate_endpoint_and_health(self):
        health = self.client.get("/health")
        self.assertEqual(health.status_code, 200)
        self.assertIn("plan_generator_version", health.json())

        daily_resp = self.client.post(
            "/nutrition/plans/generate",
            json={"plan_type": "daily", "goal": "weight_loss", "diet": "vegetarian"},
        )
        self.assertEqual(daily_resp.status_code, 200)
        daily = daily_resp.json()
        self.assertEqual(daily["days_count"], 1)
        self.assertEqual(daily["goal"], "weight_loss")

        weekly_resp = self.client.post(
            "/nutrition/plans/generate",
            json={"plan_type": "weekly", "goal": "muscle_gain", "daily_calories": 2800},
        )
        self.assertEqual(weekly_resp.status_code, 200)
        weekly = weekly_resp.json()
        self.assertEqual(weekly["days_count"], 7)
        self.assertEqual(weekly["target_daily_calories"], 2800)

        unknown = self.client.post(
            "/nutrition/plans/generate",
            json={"profile_id": 999999, "plan_type": "daily"},
        )
        self.assertEqual(unknown.status_code, 404)


if __name__ == "__main__":
    unittest.main()
