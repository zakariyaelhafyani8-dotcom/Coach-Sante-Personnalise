# NLP Request Understanding — Coach Santé Personnalise

English-only natural language parser that converts a free-text fitness request into a validated JSON object and a canonical string consumed by the existing `ExerciseRecommender.recommend(request: str)`.

## Layout

- `data/annotated/` — 3,000 synthetic English requests, annotated with entities and split by template family.
- `src/dataset.py` — deterministic generator (`SEED=42`), no family leakage between train/validation/test.
- `src/preprocessing.py` — lowercase, accent removal, contraction-safe cleaning, spelling variants, duration units.
- `src/intent_classifier.py` — TF-IDF (1–2 grams) with LogisticRegression / LinearSVC / MultinomialNB; selected on validation.
- `src/entity_extractor.py` — rules extractor, spaCy NER, and hybrid (NER primary + non-overlapping rule fallback).
- `src/normalizer.py` — synonym lexicons, negation cues, canonical bundle values, field assignment.
- `src/schemas.py` — dynamic Pydantic `ParsedRequest` generated from `models/exercise_recommender_bundle.joblib`.
- `src/json_builder.py` — end-to-end `text -> intent -> entities -> JSON` orchestration.
- `src/evaluation.py` — field-level test evaluation.
- `src/recommender_adapter.py` — loads the exercise and nutrition recommenders by path and applies exclusions as a post-filter.
- `../src/database.py` — PostgreSQL schema and state loader for recommender data.
- `../src/migrate_database.py` — one-shot migration from the bundle and food catalog into PostgreSQL.
- `../src/nutrition_recommender.py` — profile-driven food recommender (macro target, goal, diet, category filters).
- `../src/lifestyle_analysis.py` — K-Means lifestyle analyzer (sleep, stress, activity, heart rate).
- `api/nlp_api.py` — FastAPI endpoints.
- `api/static/nutrition.html` — minimal web UI to test food recommendations.
- `api/static/lifestyle.html` — minimal web UI to test lifestyle clustering.
- `notebooks/01`–`07` — executed notebooks covering every step.
- `artifacts/intent_classifier/intent_pipeline.joblib` — selected intent classifier.
- `artifacts/entity_extractor/ner/` — trained spaCy NER model.

## Key contract decision

The recommender does **not** accept JSON. `recommender_request` is therefore a canonical English string containing only positive controlled values (`chest triceps brachii dumbbell beginner`). Exclusions stay in the JSON and are applied after recommendation, because pushing them into the query would turn them into positive `hard_blocks`. When `profile_id` is provided, the recommender resolves the profile first (`recommend_for_user`) and adds its own hints/exclusions before scoring.

## PostgreSQL storage

Set `DATABASE_URL`, then migrate the bundle once:

From the project root (`coach_health_ml/`), not from this directory:

```bash
export DATABASE_URL='postgresql+psycopg://user:password@localhost:5432/coach_health'
.venv/bin/python -m src.migrate_database
```

Tables: `exercises`, `terms`, `exercise_terms`, `foods`, `profiles`, `app_users`, `model_artifacts`, `recommendation_events`, `recommendation_results`. The tabular data and config come from PostgreSQL; `exercises.image_url` is joined from `datasets/processed/Exercices_data_clean.csv` by `exercise_id`; all 708 `repdb` exercises get their image from `datasets/raw/exercise-dataset-main/exercises.json` (`main` or `peak`), for 1464 of 1466 exercises with an image overall. The 360 foods come from `datasets/raw/foods.csv`. The derived matrices, encoders and TF-IDF vectorizer stay in `models/exercise_recommender_bundle.joblib`, whose path and version are tracked in `model_artifacts`. Without `DATABASE_URL`, exercise data falls back to the bundle and foods fall back to the CSV.

## Run

From this directory, using the project virtual environment:

```bash
python -m src.dataset
python -m src.intent_classifier
python -m src.entity_extractor
python -m unittest discover -s tests -v
python -m src.evaluation
uvicorn api.nlp_api:app --reload
```

## API

- `GET /` — minimal web UI to try parsing and recommendations
- `GET /nutrition` — minimal web UI to try food recommendations
- `GET /lifestyle` — minimal web UI to try lifestyle clustering
- `GET /health`
- `GET /profiles` → available `profile_id` values with their inferred hints
- `GET /exercises?limit=20&offset=0` → paginated exercise catalog from the recommender data
- `POST /nlp/parse` with `{"text": "..."}` → `ParsedRequest`
- `POST /nlp/recommend` with `{"text": "...", "top_n": 5, "lambda": 0.7, "profile_id": 1}` → parsed JSON + recommendations (each item includes `description` and `image_url` when available)
- `POST /nutrition/recommend` with `{"profile_id": 1, "goal": "weight_loss", "diet": "vegetarian", "top_n": 5, "excluded_categories": ["treat"]}` → food recommendations with score and matched reasons
- `POST /lifestyle/analyze` with `{"profile_id": 1}` or direct fields such as `{"sleep_duration": 6, "stress_level": 8, "physical_activity_level": 30}` → cluster, traits, risks, advice and nearest profiles

Example parse:

```json
{
  "text": "Can I do cardio twice a week without a barbell?"
}
```

The output contains `intent=cardio_training`, `goals=["endurance"]`, `excluded_equipment=["barbell"]`, `frequency="twice a week"`, and `recommender_request="endurance cardio"`.

## Lifestyle analysis

`../src/lifestyle_analysis.py` loads `models/kmeans_model.pkl`, `scaler.pkl`, `imputer.pkl` and `features.pkl` (12 clusters, 7 features). Input can be a stored `profile_id` or explicit fields; missing fields are median-imputed before scaling. The response contains the assigned cluster, a heuristic label built from sleep duration/quality, stress and activity, the cluster size/share/means, strengths, risks, advice and the 5 nearest profiles in the same cluster. The fit score is `1 / (1 + distance_to_centroid)`. Cluster labels and advice are rule-based descriptions, not clinical diagnoses.

Example request:

```json
{"profile_id": 1}
```

## Nutrition recommendation

`profile_id` reuses the 374 health profiles already in PostgreSQL. The goal is inferred from BMI category and activity level unless `goal` is provided: `overweight`/`obese` → `weight_loss`, `normal` with activity >= 80 → `muscle_gain`, otherwise `maintenance`. Stress level, sleep disorder, heart rate and activity adjust the macro target (more magnesium/potassium/fiber under stress or sleep disorder, less sodium/saturated fat for high heart rate). Foods are MinMax-normalized, then ranked by weighted distance to that target; `treat`, `condiment` and `concentrate` are penalized, and goal-specific categories are boosted. `diet` applies keyword-based filters (`vegetarian`, `vegan`, `halal`, `gluten_free`) and `excluded_categories` filters by the 11 catalog categories. Diet filtering is heuristic: `foods.csv` has no allergen or certified diet tags.

Example request:

```json
{"profile_id": 1, "top_n": 3}
```

Response items include `name`, `category`, `serving_label`, `serving_g`, macros, `score` and `matched`.

## Observed test results

- Intent: macro-F1 `0.7830`, accuracy `0.7872`.
- Entities (hybrid, value-level): precision `0.9972`, recall `1.0`, F1 `0.9986`.
- Entity fields (`goals`, `equipment`, muscles, exclusions, injuries, preferences): F1 `>= 0.9936`.
- Non-empty canonical request rate: `0.9362`.
- JSON serializable: yes.

## Limitations

- English input only, as requested.
- `duration_minutes`, `location`, `frequency`, `exercises`, `injuries`, and `preferences` are richer conversation fields; the recommender only consumes the canonical controlled-value string.
- `category` is inferred from intent for `cardio_training`, `strength_training`, and `muscle_hypertrophy`; wrong intent therefore propagates to `category`.
- The original bundle was pickled with scikit-learn 1.6.1 while the environment uses 1.9.1; compatibility warnings are suppressed in the NLP loader and in the adapter.
