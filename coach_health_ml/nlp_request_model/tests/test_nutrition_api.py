import unittest
import warnings


warnings.filterwarnings("ignore", message="Trying to unpickle estimator")
warnings.filterwarnings("ignore", message="Using `httpx`")

from api.nlp_api import app  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402


class NutritionApiTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.client = TestClient(app)

    def test_nutrition_ui(self):
        response = self.client.get("/nutrition")
        self.assertEqual(response.status_code, 200)
        self.assertIn("Nutrition recommendation tester", response.text)

    def test_health_has_foods(self):
        response = self.client.get("/health")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["foods"], 360)

    def test_recommend_with_profile(self):
        response = self.client.post(
            "/nutrition/recommend",
            json={"profile_id": 1, "top_n": 3},
        )
        self.assertEqual(response.status_code, 200)
        payload = response.json()
        self.assertEqual(payload["profile_id"], 1)
        self.assertEqual(payload["goal"], "weight_loss")
        self.assertTrue(payload["inferred"])
        self.assertEqual(payload["count"], 3)
        self.assertIn("score", payload["items"][0])
        self.assertIn("matched", payload["items"][0])

    def test_forced_goal_and_diet(self):
        response = self.client.post(
            "/nutrition/recommend",
            json={"goal": "muscle_gain", "diet": "vegetarian", "top_n": 4},
        )
        self.assertEqual(response.status_code, 200)
        payload = response.json()
        self.assertEqual(payload["goal"], "muscle_gain")
        self.assertFalse(payload["inferred"])
        self.assertEqual(payload["count"], 4)

    def test_excluded_categories(self):
        response = self.client.post(
            "/nutrition/recommend",
            json={
                "goal": "maintenance",
                "top_n": 20,
                "excluded_categories": ["treat", "condiment"],
            },
        )
        self.assertEqual(response.status_code, 200)
        categories = {item["category"] for item in response.json()["items"]}
        self.assertFalse(categories & {"treat", "condiment"})

    def test_unknown_profile_returns_404(self):
        response = self.client.post(
            "/nutrition/recommend",
            json={"profile_id": 999999},
        )
        self.assertEqual(response.status_code, 404)

    def test_invalid_goal_returns_422(self):
        response = self.client.post(
            "/nutrition/recommend",
            json={"goal": "unknown"},
        )
        self.assertEqual(response.status_code, 422)


if __name__ == "__main__":
    unittest.main()
