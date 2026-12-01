import os
import unittest
import warnings

import joblib

warnings.filterwarnings("ignore", message="Trying to unpickle estimator")

from api.nlp_api import app  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402
from src.recommender_adapter import BUNDLE_PATH, get_recommender, load_project_module  # noqa: E402


@unittest.skipUnless(os.getenv("DATABASE_URL"), "DATABASE_URL is not set")
class DatabaseTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        database = load_project_module("coach_health_database", "database.py")
        with warnings.catch_warnings():
            warnings.filterwarnings("ignore", message="Trying to unpickle estimator")
            cls.bundle = joblib.load(BUNDLE_PATH)
        cls.state = database.load_recommender_state()

    @staticmethod
    def _as_text(frame, columns=None):
        if columns is not None:
            frame = frame[columns]
        return frame.fillna("").astype(str).reset_index(drop=True)

    def test_counts(self):
        self.assertEqual(len(self.state["df_model"]), 1466)
        self.assertEqual(len(self.state["profiles"]), 374)

    def test_bundle_data_matches_database(self):
        for key in ("df_model", "profiles"):
            expected = self._as_text(self.bundle[key])
            actual = self._as_text(self.state[key], list(self.bundle[key].columns))
            self.assertTrue(expected.equals(actual), key)

    def test_image_urls(self):
        self.assertGreater(self.state["df_model"]["image_url"].notna().sum(), 1400)

    def test_repdb_image_from_site(self):
        frame = self.state["df_model"].set_index("exercise_id")
        url = frame.loc["repdb:archer-pull-ups", "image_url"]
        self.assertIn("exercise-dataset.com", url)
        self.assertTrue(url.endswith("-peak.webp"))

    def test_recommender_uses_database_data(self):
        recommender = get_recommender()
        self.assertEqual(len(recommender.df_model), 1466)
        self.assertTrue(self._as_text(recommender.df_model).equals(
            self._as_text(self.state["df_model"])
        ))

    def test_exercises_endpoint(self):
        client = TestClient(app)
        response = client.get("/exercises", params={"limit": 5})
        self.assertEqual(response.status_code, 200)
        payload = response.json()
        self.assertEqual(payload["total"], 1466)
        self.assertEqual(len(payload["items"]), 5)

    def test_recommendation_has_image_and_description(self):
        client = TestClient(app)
        response = client.post(
            "/nlp/recommend", json={"text": "a chest workout", "top_n": 10}
        )
        self.assertEqual(response.status_code, 200)
        items = response.json()["recommendations"]
        self.assertTrue(any(item.get("image_url") for item in items))
        self.assertTrue(any(item.get("description") for item in items))


if __name__ == "__main__":
    unittest.main()
