"""Tests for the deterministic workout program generator endpoint."""

from __future__ import annotations

import sys
import unittest
import warnings
from pathlib import Path

from fastapi.testclient import TestClient

ROOT = Path(__file__).resolve().parents[1]
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

warnings.filterwarnings("ignore", message="Trying to unpickle estimator")
warnings.filterwarnings("ignore", message="Using `httpx`")

from services.exercise_service import app as exercise_app  # noqa: E402
from services.program_generator import EQUIPMENT_ALIASES, MUSCLE_SYNONYMS  # noqa: E402


class ProgramGeneratorTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls._cm = TestClient(exercise_app)
        cls.client = cls._cm.__enter__()

    @classmethod
    def tearDownClass(cls):
        cls._cm.__exit__(None, None, None)

    def _generate(self, **overrides):
        payload = {
            "request": "beginner muscle gain with dumbbells",
            "goal": "muscle_gain",
            "experience_level": "beginner",
            "days_per_week": 3,
            "session_duration_minutes": 60,
            "weeks": 4,
        }
        payload.update(overrides)
        response = self.client.post("/programs/generate", json=payload)
        self.assertEqual(response.status_code, 200, response.text)
        return response.json()

    @staticmethod
    def _equipment_tokens(value: str | None) -> set[str]:
        if not value:
            return set()
        return set(value.lower().replace("_", " ").replace("|", " ").split())

    def test_health_exposes_generator(self):
        response = self.client.get("/health")
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.json()["program_generator_version"], "1.0.0")

    def test_full_body_three_day_program_is_well_formed(self):
        program = self._generate()

        self.assertEqual(program["split"], "full_body")
        self.assertEqual(program["days_per_week"], 3)
        self.assertEqual(len(program["sessions"]), 3)
        self.assertEqual(program["goal"], "muscle_gain")
        self.assertEqual(program["experience_level"], "beginner")

        total_sets = 0
        for day in program["sessions"]:
            self.assertEqual(day["day_index"], program["sessions"].index(day) + 1)
            self.assertTrue(day["exercises"], "each training day should contain exercises")
            self.assertGreater(day["estimated_duration_minutes"], 0)
            ids = [exercise["exercise_id"] for exercise in day["exercises"]]
            self.assertEqual(len(ids), len(set(ids)), "a day must not repeat an exercise")
            for exercise in day["exercises"]:
                self.assertGreaterEqual(exercise["sets"], 2)
                self.assertLess(exercise["reps_min"], exercise["reps_max"])
                self.assertGreaterEqual(exercise["rir"], 0)
                self.assertGreater(exercise["rest_seconds"], 0)
                self.assertTrue(exercise["progression_note"])
                total_sets += exercise["sets"]

        self.assertEqual(sum(program["weekly_volume_sets"].values()), total_sets)

    def test_days_per_week_selects_matching_split(self):
        four = self._generate(days_per_week=4)
        self.assertEqual(four["split"], "upper_lower")
        self.assertEqual(len(four["sessions"]), 4)

        six = self._generate(days_per_week=6)
        self.assertEqual(six["split"], "push_pull_legs")
        self.assertEqual(len(six["sessions"]), 6)

    def test_generation_is_deterministic(self):
        first = self._generate(seed=1234)
        second = self._generate(seed=1234)
        self.assertEqual(first["seed"], 1234)
        self.assertEqual(first, second)

        different = self._generate(seed=99)
        self.assertEqual(different["seed"], 99)

    def test_excluded_muscles_and_equipment_are_respected(self):
        program = self._generate(
            days_per_week=4,
            excluded_muscles=["chest"],
            excluded_equipment=["barbell"],
            equipment_available=["dumbbell", "bodyweight"],
        )

        excluded_muscle_tokens = set(MUSCLE_SYNONYMS["chest"])
        allowed_equipment = {
            EQUIPMENT_ALIASES.get(item, item).lower().replace("_", " ")
            for item in ("dumbbell", "bodyweight")
        }

        for day in program["sessions"]:
            for exercise in day["exercises"]:
                primaries = " ".join(exercise["primary_muscles"]).lower().replace("_", " ")
                for token in excluded_muscle_tokens:
                    self.assertNotIn(token, primaries)

                equipment = self._equipment_tokens(exercise["equipment"])
                self.assertTrue(
                    any(set(item.split()).issubset(equipment) for item in allowed_equipment),
                    f"exercise {exercise['name']} uses disallowed equipment {exercise['equipment']}",
                )

    def test_strength_goal_uses_lower_rep_ranges(self):
        program = self._generate(goal="strength", experience_level="advanced")
        compounds = [
            exercise
            for day in program["sessions"]
            for exercise in day["exercises"]
            if exercise["is_compound"]
            and not any(
                marker in " ".join(exercise["primary_muscles"]).lower()
                for marker in ("abdomin", "oblique")
            )
        ]
        self.assertTrue(compounds)
        for exercise in compounds:
            self.assertLessEqual(exercise["reps_max"], 12)
            self.assertGreaterEqual(exercise["rest_seconds"], 90)

    def test_progression_contains_reassessment_hook(self):
        program = self._generate(weeks=4)
        progression = program["progression"]
        self.assertEqual(progression["type"], "double_progression")
        self.assertEqual(progression["weeks"], 4)
        self.assertEqual(progression["deload_week"], 4)
        self.assertIn("reassessment", progression["reassessment"].lower())

    def test_validation_and_unknown_profile(self):
        blank = self.client.post("/programs/generate", json={"request": "   "})
        self.assertEqual(blank.status_code, 422)

        too_many_days = self.client.post(
            "/programs/generate",
            json={"request": "full body", "days_per_week": 9},
        )
        self.assertEqual(too_many_days.status_code, 422)

        unknown_profile = self.client.post(
            "/programs/generate",
            json={"request": "full body", "profile_id": 999999},
        )
        self.assertEqual(unknown_profile.status_code, 404)

    def test_seven_days_are_capped_with_rest_day_assumption(self):
        program = self._generate(days_per_week=7)
        self.assertEqual(program["days_per_week"], 6)
        self.assertTrue(any("rest day" in note.lower() for note in program["assumptions"]))


if __name__ == "__main__":
    unittest.main()
