import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

from src.preprocessing import TextPreprocessor


class PreprocessingTests(unittest.TestCase):

    def setUp(self):
        self.processor = TextPreprocessor()

    def test_accents_and_whitespace(self):
        result = self.processor.clean("  I   want  a  work-out!\n")
        self.assertEqual(result, "i want a workout!")

    def test_negation_is_preserved(self):
        result = self.processor.clean("I don't want to use a barbell.")
        self.assertIn("do not", result)
        self.assertIn("barbell", result)

    def test_temporal_units(self):
        self.assertEqual(
            self.processor.clean("Train for 45 min, then 1 hr"),
            "train for 45 minutes, then 60 minutes",
        )
        self.assertEqual(
            self.processor.clean("half an hour of cardio"),
            "30 minutes of cardio",
        )

    def test_spelling_variants(self):
        self.assertEqual(
            self.processor.clean("I train with dumb bells"),
            "i train with dumbbells",
        )

    def test_tokenize_keeps_important_terms(self):
        tokens = self.processor.tokenize("Chest and triceps, 45 min, no barbell")
        self.assertEqual(
            tokens,
            ["chest", "and", "triceps", "45", "minutes", "no", "barbell"],
        )

    def test_negation_mask(self):
        tokens = self.processor.tokenize("I want a workout without a barbell")
        flags = self.processor.negation_mask("I want a workout without a barbell")
        self.assertTrue(tokens[flags.index(True) + 1 :].count("barbell"))

    def test_no_negation(self):
        self.assertFalse(self.processor.has_negation("Chest workout with dumbbells"))
        self.assertTrue(self.processor.has_negation("No barbell please"))


if __name__ == "__main__":
    unittest.main(verbosity=2)
