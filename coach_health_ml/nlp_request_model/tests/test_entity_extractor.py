import unittest

from src.entity_extractor import RulesExtractor, is_negative
from src.normalizer import duration_to_minutes, normalize_entity


class EntityExtractorTests(unittest.TestCase):
    def setUp(self):
        self.extractor = RulesExtractor()

    def test_negation_cues(self):
        text = "I want to swap barbell for dumbbells"
        barbell = text.index("barbell")
        dumbbells = text.index("dumbbells")
        self.assertTrue(is_negative(text, barbell))
        self.assertFalse(is_negative(text, dumbbells))

    def test_core_entities_and_exclusion(self):
        text = "I want chest and triceps with dumbbells, 45 minutes, no barbell."
        entities = self.extractor.extract(text)
        found = {(item.label, item.value, item.polarity) for item in entities}
        self.assertIn(("MUSCLE", "chest", "positive"), found)
        self.assertIn(("MUSCLE", "triceps_brachii", "positive"), found)
        self.assertIn(("EQUIPMENT", "dumbbell", "positive"), found)
        self.assertIn(("EQUIPMENT", "barbell", "negative"), found)
        self.assertIn(("DURATION", "45", "positive"), found)

    def test_lexical_durations(self):
        self.assertEqual(duration_to_minutes("half an hour"), 30)
        self.assertEqual(duration_to_minutes("one hour"), 60)
        self.assertIn(
            "30",
            {item.value for item in self.extractor.extract("Train for half an hour")},
        )

    def test_goal_synonyms(self):
        self.assertEqual(normalize_entity("GOAL", "shed pounds"), "endurance")
        self.assertEqual(normalize_entity("GOAL", "muscle gain"), "hypertrophy")
        entities = self.extractor.extract("Help me shed pounds twice a week.")
        found = {(item.label, item.value) for item in entities}
        self.assertIn(("GOAL", "endurance"), found)
        self.assertIn(("FREQUENCY", "twice a week"), found)


if __name__ == "__main__":
    unittest.main()
