import unittest
import warnings


warnings.filterwarnings("ignore", message="Trying to unpickle estimator")
warnings.filterwarnings("ignore", message="Using `httpx`")

from api.nlp_api import app  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402


class LifestyleApiTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.client = TestClient(app)

    def test_lifestyle_ui(self):
        response = self.client.get("/lifestyle")
        self.assertEqual(response.status_code, 200)
        self.assertIn("Lifestyle analysis tester", response.text)

    def test_health_has_clusters(self):
        response = self.client.get("/health")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["lifestyle_clusters"], 12)

    def test_analyze_with_profile(self):
        response = self.client.post(
            "/lifestyle/analyze",
            json={"profile_id": 1},
        )
        self.assertEqual(response.status_code, 200)
        payload = response.json()
        self.assertEqual(payload["cluster"], 10)
        self.assertIn("short sleep", payload["label"])
        self.assertTrue(all(item["profile_id"] != 1 for item in payload["neighbors"]))

    def test_analyze_direct_values(self):
        response = self.client.post(
            "/lifestyle/analyze",
            json={
                "sleep_duration": 6,
                "quality_of_sleep": 5,
                "stress_level": 8,
                "physical_activity_level": 30,
            },
        )
        self.assertEqual(response.status_code, 200)
        payload = response.json()
        self.assertIn("sleep duration below 7 hours", payload["risks"])
        self.assertTrue(payload["advice"])

    def test_unknown_profile_returns_404(self):
        response = self.client.post(
            "/lifestyle/analyze",
            json={"profile_id": 999999},
        )
        self.assertEqual(response.status_code, 404)

    def test_missing_data_returns_422(self):
        response = self.client.post("/lifestyle/analyze", json={})
        self.assertEqual(response.status_code, 422)

    def test_invalid_value_returns_422(self):
        response = self.client.post(
            "/lifestyle/analyze",
            json={"stress_level": 20},
        )
        self.assertEqual(response.status_code, 422)


if __name__ == "__main__":
    unittest.main()
