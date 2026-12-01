import json
import unittest

from src.json_builder import RequestBuilder, build_canonical_request, missing_information


class JsonBuilderTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.builder = RequestBuilder()

    def test_canonical_string_uses_positive_values_only(self):
        parsed = self.builder.parse(
            "I want a 45 minute beginner dumbbell workout for chest and triceps"
        )
        self.assertEqual(parsed.recommender_request, "chest triceps brachii dumbbell beginner")
        self.assertEqual(parsed.duration_minutes, 45)
        self.assertEqual(parsed.level, "beginner")
        self.assertEqual(parsed.excluded_equipment, [])

    def test_exclusion_is_not_in_recommender_string(self):
        parsed = self.builder.parse(
            "Can I do cardio twice a week without a barbell?"
        )
        self.assertNotIn("barbell", parsed.recommender_request)
        self.assertEqual(parsed.excluded_equipment, ["barbell"])
        self.assertEqual(parsed.goals, ["endurance"])
        self.assertEqual(json.loads(parsed.model_dump_json())["intent"], "cardio_training")

    def test_missing_information(self):
        self.assertEqual(
            missing_information("workout_generation", {}),
            ["primary_muscles", "equipment"],
        )
        self.assertEqual(
            missing_information(
                "workout_modification", {"excluded_equipment": ["barbell"]}
            ),
            [],
        )

    def test_canonical_request_deduplicates(self):
        fields = {
            "primary_muscles": ["chest"],
            "equipment": ["dumbbell", "dumbbell"],
            "goals": ["strength"],
        }
        self.assertEqual(
            build_canonical_request(fields),
            "chest dumbbell strength",
        )


if __name__ == "__main__":
    unittest.main()
