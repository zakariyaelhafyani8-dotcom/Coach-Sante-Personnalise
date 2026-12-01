# Coach Santé Personnalisé — 4 Services IA FastAPI

Ce package expose les modèles préentraînés de `coach_health_ml` sous forme de **4 microservices FastAPI distincts**, sans réentraînement et sans casser les contrats JSON existants.

## 1. Vue d'ensemble

| Service | Module ASGI | Port | Modèles / Données chargés au démarrage (`lifespan`) |
|---|---|---|---|
| **NLP Service** | `services.nlp_service:app` | `8001` | `intent_pipeline.joblib`, `artifacts/entity_extractor/ner/`, vocabulaire `exercise_recommender_bundle.joblib` |
| **Exercise Recommendation API** | `services.exercise_service:app` | `8002` | `exercise_recommender_bundle.joblib`, `Exercices_data_clean.csv` |
| **Nutrition Recommendation API** | `services.nutrition_service:app` | `8003` | `foods.csv` (ou PostgreSQL si `DATABASE_URL` est défini), `health_profiles.csv` |
| **Lifestyle Analysis API** | `services.lifestyle_service:app` | `8004` | `kmeans_model.pkl`, `scaler.pkl`, `imputer.pkl`, `features.pkl`, `health_profiles.csv` |

---

## 2. Lancement local (depuis `coach_health_ml/`)

```bash
.venv/bin/uvicorn services.nlp_service:app --host 0.0.0.0 --port 8001
.venv/bin/uvicorn services.exercise_service:app --host 0.0.0.0 --port 8002
.venv/bin/uvicorn services.nutrition_service:app --host 0.0.0.0 --port 8003
.venv/bin/uvicorn services.lifestyle_service:app --host 0.0.0.0 --port 8004
```

---

## 3. Documentation des Endpoints

### 3.1 NLP Service (`:8001`)
- `GET /health` — Statut et vérification du chargement des modèles Intent & NER.
- `GET /nlp/vocabulary` — Vocabulaires contrôlés (`intents`, `locations`, `multilabel`, `categorical`).
- `POST /nlp/parse`
  - **Entrée :** `{"text": "I want a 45 minute beginner dumbbell workout for chest without barbell"}` (anglais uniquement).
  - **Sortie :** `ParsedRequest` (`intent`, `primary_muscles`, `equipment`, `excluded_equipment`, `excluded_muscles`, `goals`, `level`, `duration_minutes`, `recommender_request`, etc.).
  - **Erreurs :** `422` si texte vide ou entités contradictoires.

### 3.2 Exercise Recommendation API (`:8002`)
- `GET /health` — Nombre d'exercices (`1466`), profils (`374`), `default_lambda`.
- `GET /exercises?limit=20&offset=0&muscle=&equipment=&search=` — Catalogue paginé avec `description` et `image_url`.
- `POST /recommendations`
  - **Entrée :**
    ```json
    {
      "request": "chest dumbbell beginner",
      "profile_id": null,
      "profile": {
        "bmi_category": "Normal",
        "physical_activity_level": 40,
        "quality_of_sleep": 7,
        "stress_level": 4,
        "heart_rate": 70
      },
      "top_n": 5,
      "lambda": 0.7,
      "excluded_equipment": ["barbell"],
      "excluded_muscles": []
    }
    ```
  - **Sortie :** `request`, `profile_id`, `top_n`, `count`, `recommendations[]` (`exercise_id`, `name`, `score`, `matched`, `description`, `image_url`).
  - **Erreurs :** `404` si `profile_id` inconnu, `422` si payload invalide.

### 3.3 Nutrition Recommendation API (`:8003`)
- `GET /health` — Nombre d'aliments (`360`), objectifs et régimes supportés.
- `GET /foods?limit=20&offset=0&category=&search=` — Catalogue des aliments paginé.
- `POST /nutrition/recommend`
  - **Entrée :**
    ```json
    {
      "profile_id": null,
      "profile": {
        "bmi_category": "Overweight",
        "physical_activity_level": 35,
        "stress_level": 8,
        "heart_rate": 84
      },
      "goal": null,
      "diet": "vegetarian",
      "top_n": 5,
      "excluded_categories": ["treat"]
    }
    ```
  - **Sortie :** `profile_id`, `goal`, `inferred`, `count`, `items[]` (macros, `score`, `matched`).
  - **Erreurs :** `400` / `422` si paramètres invalides, `404` si `profile_id` inconnu.

### 3.4 Lifestyle Analysis API (`:8004`)
- `GET /health` — Nombre de clusters (`12`), profils (`374`), liste des 7 features.
- `POST /lifestyle/analyze`
  - **Entrée :** `profile_id` et/ou champs directs (`age`, `sleep_duration`, `quality_of_sleep`, `physical_activity_level`, `stress_level`, `heart_rate`, `daily_steps`).
  - **Sortie :** `cluster`, `label`, `fit`, `distance`, `traits`, `values`, `cluster_summary`, `strengths`, `risks`, `advice`, `neighbors`.
  - **Erreurs :** `422` si aucun champ ni `profile_id` fourni ou hors bornes, `404` si `profile_id` inconnu.
