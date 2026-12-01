import unittest
from types import SimpleNamespace
from unittest import mock

from src.json_builder import RequestBuilder
from src.recommender_adapter import get_recommender, recommend


class IntegrationTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.builder = RequestBuilder()
        cls.recommender = get_recommender()

    def test_parsed_request_feeds_existing_recommender(self):
        parsed = self.builder.parse(
            "I want a 45 minute beginner dumbbell workout for chest and triceps"
        )
        results = recommend(parsed, top_n=3, apply_post_filter=False)
        self.assertEqual(
            list(results.columns)[:4],
            ["exercise_id", "name", "score", "matched"],
        )
        self.assertTrue(set(results.columns) <= {
            "exercise_id", "name", "score", "matched", "image_url", "description"
        })
        self.assertLessEqual(len(results), 3)
        self.assertTrue(
            results["matched"].str.contains("primary_muscles=chest").any()
        )

    def test_profile_id_is_forwarded_to_recommender(self):
        parsed = SimpleNamespace(
            recommender_request="chest",
            excluded_equipment=[],
            excluded_muscles=[],
        )
        with mock.patch.object(
            self.recommender,
            "recommend_for_user",
            wraps=self.recommender.recommend_for_user,
        ) as spy:
            recommend(parsed, top_n=2, profile_id=1)
        self.assertEqual(spy.call_args.kwargs["profile_id"], 1)

    def test_exclusion_post_filter(self):
        parsed = SimpleNamespace(
            recommender_request="chest barbell",
            excluded_equipment=["barbell"],
            excluded_muscles=[],
        )
        before = recommend(parsed, top_n=10, apply_post_filter=False)
        after = recommend(parsed, top_n=10, apply_post_filter=True)
        lookup = self.recommender.df_model.set_index("exercise_id")

        self.assertLessEqual(len(after), len(before))
        for exercise_id in after["exercise_id"]:
            value = lookup.loc[exercise_id, "equipment"]
            tokens = set(
                self.recommender.normalize_text(str(value)).split()
            )
            self.assertNotIn("barbell", tokens)


if __name__ == "__main__":
    unittest.main()
