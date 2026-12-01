import unittest
import warnings


warnings.filterwarnings("ignore", message="Trying to unpickle estimator")
warnings.filterwarnings("ignore", message="Using `httpx`")

from api.nlp_api import app  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402


class ApiTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.client = TestClient(app)

    def test_ui(self):
        response = self.client.get("/")
        self.assertEqual(response.status_code, 200)
        self.assertIn("NLP request tester", response.text)

    def test_health(self):
        response = self.client.get("/health")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["status"], "ok")
        self.assertGreater(response.json()["exercises"], 0)

    def test_parse_endpoint(self):
        response = self.client.post(
            "/nlp/parse",
            json={"text": "I want a 45 minute beginner dumbbell workout for chest"},
        )
        self.assertEqual(response.status_code, 200)
        payload = response.json()
        self.assertEqual(payload["intent"], "workout_generation")
        self.assertEqual(payload["duration_minutes"], 45)
        self.assertIn("chest", payload["recommender_request"])

    def test_profiles_endpoint(self):
        response = self.client.get("/profiles")
        self.assertEqual(response.status_code, 200)
        profiles = response.json()
        self.assertGreater(len(profiles), 0)
        self.assertEqual(profiles[0]["id"], 1)

    def test_recommend_with_profile(self):
        response = self.client.post(
            "/nlp/recommend",
            json={
                "text": "Can I do cardio twice a week without a barbell?",
                "top_n": 2,
                "profile_id": 1,
            },
        )
        self.assertEqual(response.status_code, 200)
        payload = response.json()
        self.assertEqual(payload["profile_id"], 1)
        self.assertEqual(payload["count"], 2)

    def test_recommend_unknown_profile(self):
        response = self.client.post(
            "/nlp/recommend",
            json={"text": "a light workout", "profile_id": 999999},
        )
        self.assertEqual(response.status_code, 404)

    def test_recommend_endpoint(self):
        response = self.client.post(
            "/nlp/recommend",
            json={
                "text": "Can I do cardio twice a week without a barbell?",
                "top_n": 2,
            },
        )
        self.assertEqual(response.status_code, 200)
        payload = response.json()
        self.assertEqual(payload["count"], 2)
        self.assertEqual(payload["parsed"]["excluded_equipment"], ["barbell"])
        self.assertEqual(len(payload["recommendations"]), 2)


if __name__ == "__main__":
    unittest.main()
