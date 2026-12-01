"""Integration tests for the 4 distinct FastAPI microservices in services/."""

from __future__ import annotations

import sys
import unittest
import warnings
from pathlib import Path

from fastapi.testclient import TestClient

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

warnings.filterwarnings("ignore", message="Trying to unpickle estimator")
warnings.filterwarnings("ignore", message="Using `httpx`")

from services.exercise_service import app as exercise_app  # noqa: E402
from services.lifestyle_service import app as lifestyle_app  # noqa: E402
from services.nlp_service import app as nlp_app  # noqa: E402
from services.nutrition_service import app as nutrition_app  # noqa: E402


class ServicesIntegrationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls._nlp_cm = TestClient(nlp_app)
        cls._exercise_cm = TestClient(exercise_app)
        cls._nutrition_cm = TestClient(nutrition_app)
        cls._lifestyle_cm = TestClient(lifestyle_app)

        cls.nlp_client = cls._nlp_cm.__enter__()
        cls.exercise_client = cls._exercise_cm.__enter__()
        cls.nutrition_client = cls._nutrition_cm.__enter__()
        cls.lifestyle_client = cls._lifestyle_cm.__enter__()

    @classmethod
    def tearDownClass(cls):
        cls._lifestyle_cm.__exit__(None, None, None)
        cls._nutrition_cm.__exit__(None, None, None)
        cls._exercise_cm.__exit__(None, None, None)
        cls._nlp_cm.__exit__(None, None, None)

    def test_all_services_health_and_openapi(self):
        nlp_health = self.nlp_client.get("/health")
        ex_health = self.exercise_client.get("/health")
        nut_health = self.nutrition_client.get("/health")
        life_health = self.lifestyle_client.get("/health")

        self.assertEqual(nlp_health.status_code, 200)
        self.assertEqual(nlp_health.json()["service"], "nlp")
        self.assertEqual(nlp_health.json()["intent_model"], "loaded")
        self.assertEqual(nlp_health.json()["ner_model"], "loaded")

        self.assertEqual(ex_health.status_code, 200)
        self.assertEqual(ex_health.json()["service"], "exercise-recommendation")
        self.assertEqual(ex_health.json()["exercises"], 1466)

        self.assertEqual(nut_health.status_code, 200)
        self.assertEqual(nut_health.json()["service"], "nutrition-recommendation")
        self.assertEqual(nut_health.json()["foods"], 360)

        self.assertEqual(life_health.status_code, 200)
        self.assertEqual(life_health.json()["service"], "lifestyle-analysis")
        self.assertEqual(life_health.json()["lifestyle_clusters"], 12)

        for client in (
            self.nlp_client,
            self.exercise_client,
            self.nutrition_client,
            self.lifestyle_client,
        ):
            self.assertEqual(client.get("/openapi.json").status_code, 200)

    def test_nlp_parse_and_validation_errors(self):
        vocab_resp = self.nlp_client.get("/nlp/vocabulary")
        self.assertEqual(vocab_resp.status_code, 200)
        self.assertIn("chest", vocab_resp.json()["multilabel"]["primary_muscles"])

        ok_resp = self.nlp_client.post(
            "/nlp/parse",
            json={"text": "I want a 45 minute beginner dumbbell workout for chest without barbell"},
        )
        self.assertEqual(ok_resp.status_code, 200)
        parsed = ok_resp.json()
        self.assertEqual(parsed["intent"], "workout_generation")
        self.assertEqual(parsed["duration_minutes"], 45)
        self.assertIn("chest", parsed["primary_muscles"])
        self.assertIn("dumbbell", parsed["equipment"])
        self.assertIn("barbell", parsed["excluded_equipment"])
        self.assertNotIn("barbell", parsed["recommender_request"])

        blank_resp = self.nlp_client.post("/nlp/parse", json={"text": "   "})
        self.assertEqual(blank_resp.status_code, 422)

        too_long_resp = self.nlp_client.post("/nlp/parse", json={"text": "a" * 501})
        self.assertEqual(too_long_resp.status_code, 422)

        exclusion_wins_resp = self.nlp_client.post(
            "/nlp/parse",
            json={"text": "I want a dumbbell workout without dumbbell"},
        )
        self.assertEqual(exclusion_wins_resp.status_code, 200)
        excl_data = exclusion_wins_resp.json()
        self.assertEqual(excl_data["equipment"], [])
        self.assertIn("dumbbell", excl_data["excluded_equipment"])

    def test_nlp_to_exercise_recommendation_chain_with_dynamic_profile(self):
        nlp_resp = self.nlp_client.post(
            "/nlp/parse",
            json={"text": "I want a 30 minute beginner dumbbell workout for chest without barbell"},
        )
        self.assertEqual(nlp_resp.status_code, 200)
        parsed = nlp_resp.json()

        ex_resp = self.exercise_client.post(
            "/recommendations",
            json={
                "request": parsed["recommender_request"],
                "excluded_equipment": parsed["excluded_equipment"],
                "excluded_muscles": parsed["excluded_muscles"],
                "profile": {
                    "bmi_category": "Normal",
                    "physical_activity_level": 40,
                    "quality_of_sleep": 7,
                    "stress_level": 4,
                    "heart_rate": 70,
                },
                "top_n": 4,
                "lambda": 0.7,
            },
        )
        self.assertEqual(ex_resp.status_code, 200)
        data = ex_resp.json()
        self.assertEqual(data["count"], 4)
        self.assertIsNone(data["profile_id"])
        for item in data["recommendations"]:
            self.assertIn("exercise_id", item)
            self.assertIn("name", item)
            self.assertIn("score", item)
            self.assertIn("matched", item)
            self.assertNotIn("barbell", item["matched"].lower())

    def test_exercise_catalog_and_errors(self):
        catalog = self.exercise_client.get("/exercises?limit=5&muscle=chest")
        self.assertEqual(catalog.status_code, 200)
        body = catalog.json()
        self.assertGreater(body["total"], 0)
        self.assertLessEqual(len(body["items"]), 5)

        unknown_profile = self.exercise_client.post(
            "/recommendations",
            json={"request": "chest dumbbell", "profile_id": 999999},
        )
        self.assertEqual(unknown_profile.status_code, 404)

        blank_req = self.exercise_client.post(
            "/recommendations",
            json={"request": "   ", "top_n": 3},
        )
        self.assertEqual(blank_req.status_code, 422)

    def test_nutrition_service_with_dynamic_profile_and_errors(self):
        foods = self.nutrition_client.get("/foods?limit=5&category=veg")
        self.assertEqual(foods.status_code, 200)
        self.assertGreater(foods.json()["total"], 0)

        dynamic_resp = self.nutrition_client.post(
            "/nutrition/recommend",
            json={
                "profile": {
                    "bmi_category": "Overweight",
                    "physical_activity_level": 35,
                    "stress_level": 8,
                    "heart_rate": 84,
                },
                "diet": "vegetarian",
                "top_n": 4,
                "excluded_categories": ["treat"],
            },
        )
        self.assertEqual(dynamic_resp.status_code, 200)
        payload = dynamic_resp.json()
        self.assertEqual(payload["goal"], "weight_loss")
        self.assertTrue(payload["inferred"])
        self.assertEqual(payload["count"], 4)
        self.assertTrue(all(item["category"] != "treat" for item in payload["items"]))

        unknown = self.nutrition_client.post(
            "/nutrition/recommend",
            json={"profile_id": 999999},
        )
        self.assertEqual(unknown.status_code, 404)

        invalid_goal = self.nutrition_client.post(
            "/nutrition/recommend",
            json={"goal": "invalid_goal"},
        )
        self.assertEqual(invalid_goal.status_code, 422)

    def test_lifestyle_service_direct_profile_and_errors(self):
        direct_resp = self.lifestyle_client.post(
            "/lifestyle/analyze",
            json={
                "age": 29,
                "sleep_duration": 6.0,
                "quality_of_sleep": 5,
                "physical_activity_level": 30,
                "stress_level": 8,
                "heart_rate": 82,
                "daily_steps": 4000,
            },
        )
        self.assertEqual(direct_resp.status_code, 200)
        payload = direct_resp.json()
        self.assertIn("cluster", payload)
        self.assertIn("sleep duration below 7 hours", payload["risks"])
        self.assertTrue(len(payload["advice"]) > 0)
        self.assertEqual(len(payload["neighbors"]), 5)

        empty_resp = self.lifestyle_client.post("/lifestyle/analyze", json={})
        self.assertEqual(empty_resp.status_code, 422)

        unknown = self.lifestyle_client.post(
            "/lifestyle/analyze",
            json={"profile_id": 999999},
        )
        self.assertEqual(unknown.status_code, 404)


if __name__ == "__main__":
    unittest.main(verbosity=2)
