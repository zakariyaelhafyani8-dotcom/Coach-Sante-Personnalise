import unittest

from src.entity_extractor import Entity, RulesExtractor
from src.normalizer import normalize_entity, normalize_entities


class NormalizerTests(unittest.TestCase):
    def test_synonyms(self):
        self.assertEqual(normalize_entity("MUSCLE", "pecs"), "chest")
        self.assertEqual(normalize_entity("EQUIPMENT", "bands"), "resistance_band")
        self.assertEqual(normalize_entity("GOAL", "get stronger"), "strength")
        self.assertEqual(normalize_entity("GOAL", "weight loss"), "endurance")

    def test_entities_to_fields(self):
        entities = RulesExtractor().extract(
            "I want chest and triceps with dumbbells, no barbell, "
            "45 minutes at home, beginner, avoid kettlebells."
        )
        fields = normalize_entities(entities)
        self.assertEqual(fields["primary_muscles"], ["chest"])
        self.assertEqual(fields["secondary_muscles"], ["triceps_brachii"])
        self.assertEqual(fields["equipment"], ["dumbbell"])
        self.assertEqual(fields["excluded_equipment"], ["barbell", "kettlebell"])
        self.assertEqual(fields["duration_minutes"], 45)
        self.assertEqual(fields["location"], "home")
        self.assertEqual(fields["level"], "beginner")

    def test_excluded_value_wins(self):
        entities = [
            Entity("EQUIPMENT", "dumbbell", 0, 8, "dumbbell", "negative"),
            Entity("EQUIPMENT", "dumbbells", 20, 28, "dumbbell", "positive"),
        ]
        fields = normalize_entities(entities)
        self.assertEqual(fields["equipment"], [])
        self.assertEqual(fields["excluded_equipment"], ["dumbbell"])


if __name__ == "__main__":
    unittest.main()
