# Guide d'intégration

## 1. Règle générale

Le navigateur parle **uniquement** à Nginx en HTTPS. Nginx transmet `/api/**` à Spring Boot, qui est le seul à appeler PostgreSQL et les quatre services FastAPI. Aucun appel direct Angular → IA ni Angular → PostgreSQL.

## 2. URLs internes (depuis `backend`)

| Service | URL | Endpoints utilisés |
|---|---|---|
| NLP | `http://nlp-service:8001` | `GET /health`, `GET /nlp/vocabulary`, `POST /nlp/parse` |
| Exercices | `http://exercise-service:8002` | `GET /health`, `GET /exercises`, `POST /recommendations` |
| Nutrition | `http://nutrition-service:8003` | `GET /health`, `GET /foods`, `POST /nutrition/recommend` |
| Lifestyle | `http://lifestyle-service:8004` | `GET /health`, `POST /lifestyle/analyze` |

Ces URLs sont injectées via `application.yml` : `NLP_SERVICE_URL`, `EXERCISE_SERVICE_URL`, `NUTRITION_SERVICE_URL`, `LIFESTYLE_SERVICE_URL`.

## 3. Contrats JSON à préserver

### `POST /nlp/parse`
Entrée : `{"text": "..."}` (anglais, 1 à 500 caractères).  
Sortie : `ParsedRequest` (`intent`, `primary_muscles`, `equipment`, `excluded_equipment`, `excluded_muscles`, `goals`, `level`, `duration_minutes`, `recommender_request`, ...).

### `POST /recommendations`
Entrée : `request`, `profile_id?`, `profile?`, `top_n`, `lambda`, `excluded_equipment?`, `excluded_muscles?`.  
Sortie : `request`, `profile_id`, `top_n`, `count`, `recommendations[]` avec `exercise_id`, `name`, `score`, `matched`, `description`, `image_url`.

### `POST /nutrition/recommend`
Entrée : `profile_id?`, `profile?`, `goal?`, `diet?`, `top_n`, `excluded_categories?`.  
Sortie : `profile_id`, `goal`, `inferred`, `count`, `items[]`.

### `POST /lifestyle/analyze`
Entrée : `profile_id?` et/ou `age`, `sleep_duration`, `quality_of_sleep`, `physical_activity_level`, `stress_level`, `heart_rate`, `daily_steps`.  
Sortie : `cluster`, `label`, `fit`, `distance`, `traits`, `cluster_summary`, `strengths`, `risks`, `advice`, `neighbors`.

Les champs `profile` restent **optionnels et rétrocompatibles** : `profile_id` continue de fonctionner.

## 4. Mapping du profil Spring → IA

Spring Boot construit le dictionnaire `profile` depuis `users`, `health_profiles`, `user_goals` et le dernier `lifestyle_records` :
`BMI Category`, `Physical Activity Level`, `Sleep Duration`, `Quality of Sleep`, `Stress Level`, `Heart Rate`, `Daily Steps`, `Sleep Disorder`.

Les alias snake_case sont normalisés par `services/common.py::normalize_profile_dict`.

## 5. Base de données

- Schéma `public` : géré par Flyway et JPA, `ddl-auto: validate`.
- Schéma `ml` : optionnel, lecture seule pour les catalogues Python.
- Interdiction d'exécuter `drop_all()` sur `public`.
- Un exercice recommandé est persisté via `exercise_id` (`external_id` `kinetic:` / `repdb:`).

## 6. Tests d'intégration à exécuter avant toute mise en production

```bash
cd gym-tracker/backend && ./mvnw -q test
cd coach_health_ml && .venv/bin/python -m unittest discover -s tests -v
cd coach_health_ml/nlp_request_model && ../.venv/bin/python -m unittest discover -s tests -v
cd gym-tracker/frontend && npm run build
cd coach-sante-deployment && docker compose config
```
