import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

from src.intent_classifier import IntentClassifier, load_splits


class IntentClassifierTests(unittest.TestCase):

    @classmethod
    def setUpClass(cls):
        cls.classifier = IntentClassifier()

    def test_known_intents(self):
        cases = {
            "Show me some chest exercises": "exercise_search",
            "I want to train my chest": "muscle_training",
            "I want to do cardio for 30 minutes": "cardio_training",
            "I want to lose weight with dumbbells": "weight_loss",
            "I want to build muscle": "muscle_hypertrophy",
            "Change my workout to use dumbbells instead of a barbell": "workout_modification",
        }
        for text, expected in cases.items():
            with self.subTest(text=text):
                intent, confidence = self.classifier.predict(text)
                self.assertEqual(intent, expected)
                self.assertGreaterEqual(confidence, 0.0)
                self.assertLessEqual(confidence, 1.0)

    def test_dataset_split_integrity(self):
        frame = load_splits()
        self.assertEqual(set(frame["split"]), {"train", "validation", "test"})
        self.assertFalse(
            frame.groupby("template_id")["split"].nunique().gt(1).any()
        )


if __name__ == "__main__":
    unittest.main(verbosity=2)
