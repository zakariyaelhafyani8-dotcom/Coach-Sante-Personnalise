import unittest

from src import database


class DatabaseIsolationTests(unittest.TestCase):
    def test_validate_ml_schema_rejects_public(self):
        with self.assertRaises(RuntimeError):
            database.validate_ml_schema("public")

    def test_validate_ml_schema_rejects_blank(self):
        with self.assertRaises(RuntimeError):
            database.validate_ml_schema("   ")

    def test_validate_ml_schema_accepts_dedicated_schema(self):
        self.assertEqual(database.validate_ml_schema("ml"), "ml")

    def test_all_models_are_bound_to_ml_schema(self):
        for mapper in database.Base.registry.mappers:
            self.assertEqual(mapper.local_table.schema, database.ML_SCHEMA)


if __name__ == "__main__":
    unittest.main()
