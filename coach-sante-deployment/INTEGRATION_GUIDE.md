# Guide d'intégration



Le navigateur parle **uniquement** à Nginx en HTTPS. Nginx transmet `/api/**` à Spring Boot, qui est le seul à appeler PostgreSQL et les quatre services FastAPI. Aucun appel direct Angular → IA ni Angular → PostgreSQL.

## 2. URLs internes (depuis `backend`)

| Service | URL | Endpoints utilisés |
|---|---|---|
| NLP | `http://nlp-service:8001` | `GET /health`, `GET /nlp/vocabulary`, `POST /nlp/parse` |
| Exercices | `http://exercise-service:8002` | `GET /health`, `GET /exercises`, `POST /recommendations`, `POST /programs/generate` |
| Nutrition | `http://nutrition-service:8003` | `GET /health`, `GET /foods`, `POST /nutrition/recommend`, `POST /nutrition/plans/generate`, `GET /foods` |
| Lifestyle | `http://lifestyle-service:8004` | `GET /health`, `POST /lifestyle/analyze` |

Ces URLs sont injectées via `application.yml` : `NLP_SERVICE_URL`, `EXERCISE_SERVICE_URL`, `NUTRITION_SERVICE_URL`, `LIFESTYLE_SERVICE_URL`.

Chaque requête HTTP reçoit un identifiant de corrélation `X-Request-Id` (fourni par le client s'il est valide, sinon généré). Il est renvoyé dans la réponse, injecté dans les logs (`[requestId]`) et transmis aux services FastAPI via le même en-tête.

## 3. Contrats JSON à préserver

### `POST /nlp/parse`
Entrée : `{"text": "..."}` (anglais, 1 à 500 caractères).
Sortie : `ParsedRequest` (`intent`, `primary_muscles`, `equipment`, `excluded_equipment`, `excluded_muscles`, `goals`, `level`, `duration_minutes`, `recommender_request`, ...).

### `POST /recommendations`
Entrée : `request`, `profile_id?`, `profile?`, `top_n`, `lambda`, `excluded_equipment?`, `excluded_muscles?`.
Sortie : `request`, `profile_id`, `top_n`, `count`, `recommendations[]` avec `exercise_id`, `name`, `score`, `matched`, `description`, `image_url`.

### `POST /programs/generate`
Entrée : `request`, `profile_id?`/`profile?`, `goal?`, `experience_level?`, `days_per_week` (1–7), `session_duration_minutes` (20–180), `weeks` (1–12), `exercises_per_day?`, `split_preference?`, `equipment_available?`, `excluded_equipment?`, `excluded_muscles?`, `seed?`.
Sortie : `generator_version`, `title`, `goal`, `experience_level`, `split`, `days_per_week`, `weeks`, `seed`, `sessions[]` (`day_index`, `name`, `focus_muscles`, `estimated_duration_minutes`, `exercises[]`), `weekly_volume_sets`, `progression` (`type`, `weeks`, `deload_week`, `weekly_load_increment_pct`, `weekly_set_increment`, `reassessment`), `assumptions[]`.

Le générateur est déterministe pour un même `seed` et réutilise le bundle de recommandation existant ; aucun second modèle n'est entraîné. Spring Boot valide puis persiste la structure (`workout_programs`, `program_versions`, `workout_days`, `program_day_exercises`) et expose `/api/programs/**`.

### Édition utilisateur et versions immuables (`POST /api/programs/{id}/edits/preview` et `/edits`)
- Seule la version courante (`currentVersionNumber`) est éditable ; les versions historiques restent immuables en lecture seule.
- `ProgramEditValidator` est partagé entre `/edits/preview` et `/edits` : validation des bornes (`sets`, `repsMin`/`repsMax`, `rir`, `restSeconds`), ajout/suppression/renommage/réordonnancement de jours (1–7), contraintes d'équipement/muscles persistées dans `generation_constraints_json`, recalcul du volume hebdomadaire (`ProgramMetrics`) et avertissements de récupération.
- `ProgramEditingService.saveEdit` utilise un verrouillage pessimiste (`findByIdForUpdate`), retourne `409 Conflict` si `baseVersionNumber` est obsolète, conserve les métadonnées riches des exercices inchangés, résout le catalogue pour les exercices ajoutés/remplacés, met à jour `daysPerWeek`, crée une nouvelle version `USER_EDIT` et trace la transition dans `program_adaptation_history`.

### `POST /nutrition/recommend`
Entrée : `profile_id?`, `profile?`, `goal?`, `diet?`, `top_n`, `excluded_categories?`.
Sortie : `profile_id`, `goal`, `inferred`, `count`, `items[]`.

### `POST /nutrition/plans/generate`
Entrée : `plan_type` (`daily`|`weekly`), `days` (1–7), `profile_id?`/`profile?`, `goal?`, `diet?`, `meals_per_day` (3|4), `daily_calories?`, `excluded_categories?`, `seed?`.
Sortie : plan structuré `days[]`, `target_daily_calories`, `target_macros`, `average_daily_calories`, `average_macros`, `assumptions[]`. `weekly` produit 7 jours ; les choix sont déterministes pour les mêmes entrées et `seed`.

Gym-Tracker expose `POST /api/nutrition/plans/generate`, injecte le profil utilisateur, applique les défauts nutritionnels et appelle ce endpoint. Angular appelle uniquement Gym-Tracker. Un plan généré n’est pas automatiquement sauvegardé ; `POST /api/nutrition/plans` peut le persister avec `planType`, `daysCount`, `mealType`, `dayIndex`.

### Catalogue hybride `/api/foods`
Angular → Spring Boot `/api/foods/**`; Spring Boot → FastAPI `GET /foods`, `POST /nutrition/plans/generate`, `POST /nutrition/recommend`.
`POST /nutrition/plans/generate` FastAPI.
`POST /api/foods/admin/import-ml` admin, dry-run, Spring `GET /foods` FastAPI `/nutrition-service:8003`, `ML_CATALOG`, `nutrition_basis=UNKNOWN`.
Open Food Facts `ExternalFoodProvider`, `OpenFoodFactsProvider`, `ExternalFoodSearchService`, `OPEN_FOOD_FACTS`, `POST /api/foods/external/search`, `/external/barcode`, `POST /api/foods/import`, `OPEN_FOOD_FACTS_*`.
Pas accès `ml`, pas fusion DB, pas auto-import, Food Tracking Phase 3 non inclus.
`nutrition_basis`, `reference_unit`, champs inconnus null, 100ml!=100g, kJ→kcal, sel→sodium explicite.
`food_items`, `FoodSourceType`, `CUSTOM`, `owner_user_id`, `/api/foods/custom`, isolation.
Flyway V6.

### Food Tracking Phase 3
`meal_logs`, `food_entries`, `com.gymtracker.foodtracking`. `POST /api/nutrition/meals`, `GET`, `PUT`, `DELETE`, `POST /meals/{id}/entries`, `GET`, `PUT`, `DELETE`, `GET /api/nutrition/daily-summary`, `GET /api/nutrition/history`, `GET/PUT /api/nutrition/goals`, `POST /api/nutrition/meals/from-recommendation`.
Auth JWT, ownership, `@Transactional`, `@Version`, `@Valid`, `X-Request-Id`.
V7 additive `meal_logs`, `food_entries`, `user_goals`; not `nutrition_plans`/`meal_items`. `food_id ON DELETE SET NULL`.
Réellement consommé vs `nutrition_plans`. `nutrition_snapshot JSONB`, `PER_100_G/PER_100_ML/PER_SERVING/UNKNOWN`, g/kg/ml/L/cl/serving, `BigDecimal`, null.
`goalType=NUTRITION`, not `nutrition_goals`.
conversion `confirmed=true`, `recommendationId/planId`, `mealItemId`, `foodId`, `quantity`, `unit`, no invented quantities, `sourceMealItemId`, transaction.
**Phase 6 Unified Health Dashboard** `/dashboard`, `/workout-dashboard`, `features/health-dashboard`, `HealthDashboardService`, `/api/health-dashboard`, no Angular calculation and no direct DB/FastAPI.
**Phase 4 Angular** `/nutrition/tracking*`, services `FoodTrackingService`, `MealLogService`, `FoodEntryService`, `NutritionGoalService`, `NutritionSummaryService`, `NutritionHistoryService`, `RecommendationConversionService`, `/api` only. `MealItemDto` no `foodId`, explicit `FoodDto`, no invented `quantity`.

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
