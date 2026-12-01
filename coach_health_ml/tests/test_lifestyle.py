import sys
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT))

from src.lifestyle_analysis import LifestyleAnalyzer  # noqa: E402


class LifestyleTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.analyzer = LifestyleAnalyzer()

    def test_model_and_profiles(self):
        self.assertEqual(len(self.analyzer.profiles), 374)
        self.assertEqual(len(self.analyzer.sizes), 12)
        self.assertEqual(int(self.analyzer.sizes.sum()), 374)

    def test_analyze_known_profile(self):
        result = self.analyzer.analyze(
            self.analyzer.profiles.iloc[0].to_dict(),
            profile_id=1,
        )
        self.assertEqual(result["profile_id"], 1)
        self.assertEqual(result["cluster"], 10)
        self.assertIn("short sleep", result["label"])
        self.assertTrue(0 < result["fit"] <= 1)
        self.assertGreater(result["cluster_summary"]["size"], 0)
        self.assertTrue(all(item["profile_id"] != 1 for item in result["neighbors"]))

    def test_analyze_direct_values(self):
        result = self.analyzer.analyze(
            overrides={
                "sleep_duration": 6,
                "quality_of_sleep": 5,
                "stress_level": 8,
                "physical_activity_level": 30,
            }
        )
        self.assertIn("sleep duration below 7 hours", result["risks"])
        self.assertIn("stress level at 7 or above", result["risks"])
        self.assertTrue(result["advice"])
        self.assertEqual(result["profile_id"], None)

    def test_deterministic(self):
        values = {"sleep_duration": 7.5, "stress_level": 4, "daily_steps": 8000}
        first = self.analyzer.analyze(overrides=values)
        second = self.analyzer.analyze(overrides=values)
        self.assertEqual(first["cluster"], second["cluster"])
        self.assertEqual(first["values"], second["values"])


if __name__ == "__main__":
    unittest.main(verbosity=2)
