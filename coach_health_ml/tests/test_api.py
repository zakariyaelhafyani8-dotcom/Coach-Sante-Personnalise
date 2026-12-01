import sys
import unittest
import warnings
from pathlib import Path

from fastapi.testclient import TestClient
from sklearn.exceptions import InconsistentVersionWarning


ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

from src.api import app, get_recommender


class ApiTests(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        with warnings.catch_warnings():
            warnings.simplefilter("ignore", InconsistentVersionWarning)
            get_recommender()

        cls.client = TestClient(app)

    def test_health(self):
        response = self.client.get("/health")

        self.assertEqual(response.status_code, 200)
        self.assertEqual(
            response.json(),
            {
                "status": "ok",
                "exercises": 1466,
                "profiles": 374,
                "default_lambda": 0.7,
            },
        )

    def test_recommendations_with_profile(self):
        response = self.client.post(
            "/recommendations",
            json={
                "request": "I want to strengthen my shoulders "
                "with dumbbells, I am a beginner",
                "profile_id": 1,
                "top_n": 3,
            },
        )

        self.assertEqual(response.status_code, 200)
        data = response.json()
        self.assertEqual(data["profile_id"], 1)
        self.assertEqual(data["top_n"], 3)
        self.assertEqual(data["count"], 3)
        self.assertEqual(
            [item["name"] for item in data["recommendations"]],
            [
                "Front Two-Dumbbell Raise",
                "Dumbbell Raise",
                "Dumbbell Shoulder Press",
            ],
        )
        self.assertTrue(
            all(
                "primary_muscles=shoulders" in item["matched"]
                for item in data["recommendations"]
            )
        )

    def test_lambda_alias_and_without_profile(self):
        response = self.client.post(
            "/recommendations",
            json={
                "request": "chest barbell intermediate",
                "lambda": 0.4,
            },
        )

        self.assertEqual(response.status_code, 200)
        data = response.json()
        self.assertIsNone(data["profile_id"])
        self.assertEqual(data["count"], 5)

    def test_unknown_profile_returns_404(self):
        response = self.client.post(
            "/recommendations",
            json={
                "request": "shoulders dumbbell beginner",
                "profile_id": 9999,
            },
        )

        self.assertEqual(response.status_code, 404)
        self.assertEqual(
            response.json(),
            {"detail": "Unknown profile_id: 9999"},
        )

    def test_invalid_payload_returns_422(self):
        response = self.client.post(
            "/recommendations",
            json={"request": "shoulders", "top_n": 0},
        )

        self.assertEqual(response.status_code, 422)

    def test_openapi_docs(self):
        response = self.client.get("/openapi.json")

        self.assertEqual(response.status_code, 200)
        self.assertIn(
            "/recommendations",
            response.json()["paths"],
        )


if __name__ == "__main__":
    unittest.main(verbosity=2)
