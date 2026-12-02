# DATABASE_SCHEMA.md — Modèle Relationnel PostgreSQL (Phase 6)

**SGBD :** PostgreSQL 16 (compatible mode PostgreSQL H2 pour tests automatisés)  
**Gestion des migrations :** Flyway (`gym-tracker/backend/src/main/resources/db/migration/`)  
**Validation JPA :** `spring.jpa.hibernate.ddl-auto=validate`

---

## 1. Migrations Flyway

| Version | Fichier | Contenu |
|---|---|---|
| `V1` | [V1__init_schema.sql](file:///home/zakariyaelhafyani/Documents/Coach_Sante_Personnalise/gym-tracker/backend/src/main/resources/db/migration/V1__init_schema.sql) | Création des 21 tables métier, clés étrangères, contraintes d'unicité et 15 index |
| `V2` | [V2__seed_roles.sql](file:///home/zakariyaelhafyani/Documents/Coach_Sante_Personnalise/gym-tracker/backend/src/main/resources/db/migration/V2__seed_roles.sql) | Insertion idempotente des rôles `ROLE_USER` et `ROLE_ADMIN` |
| `V3` | [V3__workout_programs.sql](file:///home/zakariyaelhafyani/Documents/Coach_Sante_Personnalise/gym-tracker/backend/src/main/resources/db/migration/V3__workout_programs.sql) | Programmes structurés versionnés (`workout_programs`, `program_versions`, `workout_days`, `program_day_exercises`, `program_feedback`, `program_adaptation_history`) et liaison avec `workout_sessions` |
| `V4` | [V4__workout_program_editing.sql](file:///home/zakariyaelhafyani/Documents/Coach_Sante_Personnalise/gym-tracker/backend/src/main/resources/db/migration/V4__workout_program_editing.sql) | Édition utilisateur : `generation_constraints_json` sur `workout_programs` et colonne `origin` sur `program_versions` et `program_adaptation_history` |
| `V5` | [V5__nutrition_plan_generation.sql](file:///home/zakariyaelhafyani/Documents/Coach_Sante_Personnalise/gym-tracker/backend/src/main/resources/db/migration/V5__nutrition_plan_generation.sql) | `nutrition_plans.plan_type`, `nutrition_plans.days_count`, `meal_items.day_index` |
| `V6` | [V6__hybrid_food_catalog.sql](file:///home/zakariyaelhafyani/Documents/Coach_Sante_Personnalise/gym-tracker/backend/src/main/resources/db/migration/V6__hybrid_food_catalog.sql) | Catalogue hybride additif `food_items` + `meal_items` non touché |
| `V7` | [V7__food_tracking.sql](file:///home/zakariyaelhafyani/Documents/Coach_Sante_Personnalise/gym-tracker/backend/src/main/resources/db/migration/V7__food_tracking.sql) | Food Tracking `meal_logs`, `food_entries`, objectifs nutritionnels additifs |

> **Isolation des données ML (`coach_health_ml`) :** `src/database.py` cible désormais le schéma séparé `ml` (`ML_SCHEMA`, jamais `public`) et refuse toute reconstruction sauf `ALLOW_ML_REBUILD=true`. Le schéma `public` reste géré exclusivement par Flyway et Spring Boot.

---

## 2. Diagramme Entité-Relation (ER)

```mermaid
erDiagram
    users ||--o{ user_roles : "has"
    roles ||--o{ user_roles : "assigned"
    users ||--|| health_profiles : "owns"
    users ||--o{ user_goals : "sets"
    users ||--o{ exercises : "creates custom"
    users ||--o{ workout_plans : "owns"
    workout_plans ||--o{ workout_plan_exercises : "contains"
    exercises ||--o{ workout_plan_exercises : "referenced by"
    users ||--o{ workout_programs : "owns"
    workout_programs ||--o{ program_versions : "versions"
    program_versions ||--o{ workout_days : "contains"
    workout_days ||--o{ program_day_exercises : "schedules"
    exercises ||--o{ program_day_exercises : "linked to"
    workout_programs ||--o{ program_feedback : "receives"
    workout_programs ||--o{ program_adaptation_history : "audits"
    users ||--o{ workout_sessions : "logs"
    workout_plans ||--o{ workout_sessions : "guides"
    program_versions ||--o{ workout_sessions : "executed on"
    workout_days ||--o{ workout_sessions : "session for"
    workout_sessions ||--o{ workout_exercises : "contains"
    exercises ||--o{ workout_exercises : "performed in"
    workout_exercises ||--o{ exercise_sets : "has sets"
    users ||--o{ nutrition_plans : "owns"
    nutrition_plans ||--o{ meal_items : "contains"
    food_items ||--o{ meal_items : "referenced by"
    users ||--o{ lifestyle_records : "analyzes"
    users ||--o{ sleep_records : "logs"
    users ||--o{ daily_activity : "logs"
    users ||--o{ progress_records : "tracks"
    users ||--o{ recommendation_history : "receives"
    users ||--o{ chat_messages : "exchanges"
    users ||--o{ notifications : "receives"
```

---

## 3. Description des Tables

### 3.1 Authentification, Utilisateurs et Profils
- **`roles`** : `id` (PK), `name` (UNIQUE : `ROLE_USER`, `ROLE_ADMIN`).
- **`users`** : `id` (PK), `email` (UNIQUE, NOT NULL), `password` (hash BCrypt), `full_name`, `age`, `gender`, `height_cm`, `weight_kg`, `target_weight_kg`, `fitness_goal`, `experience_level`, `enabled`, `created_at`, `updated_at`.
- **`user_roles`** : `user_id` (FK → `users.id`), `role_id` (FK → `roles.id`), PK composite `(user_id, role_id)`.
- **`health_profiles`** : `id` (PK), `user_id` (UNIQUE FK → `users.id`), `age`, `gender`, `height_cm`, `weight_kg`, `target_weight_kg`, `fitness_goal`, `experience_level`, `activity_level`, `physical_activity_score`, `dietary_preference`, `sleep_goal_hours`, `resting_heart_rate`, `sleep_disorder`, `occupation`, `created_at`, `updated_at`.
- **`user_goals`** : `id` (PK), `user_id` (FK → `users.id`), `goal_type`, `target_weight_kg`, `daily_calorie_target`, `daily_protein_g`, `weekly_workout_target`, `active`, `notes`, `created_at`, `updated_at`, `daily_carbohydrate_g`, `daily_fat_g`, `daily_fiber_g`, `effective_from`, `version`. Nutrition `goal_type=NUTRITION`, pas `nutrition_goals`.

### 3.2 Entraînement et Exercices (compatible `gym-tracker`)
- **`exercises`** : `id` (PK), `external_id` (UNIQUE, lien vers `kinetic:...`/`repdb:...` de `coach_health_ml`), `name`, `muscle_group`, `secondary_muscle`, `equipment`, `description`, `instructions`, `image_url`, `level`, `category`, `source`, `is_custom`, `user_id` (FK nullable → `users.id`), `created_at`, `updated_at`.
- **`workout_plans`** : `id` (PK), `user_id` (FK), `title`, `description`, `goal`, `difficulty_level`, `duration_minutes`, `frequency_per_week`, `source` (`MANUAL` | `AI_GENERATED`), `created_at`, `updated_at`.
- **`workout_plan_exercises`** : `id` (PK), `workout_plan_id` (FK), `exercise_id` (FK nullable), `external_exercise_id`, `exercise_name`, `order_index`, `target_sets`, `target_reps`, `rest_seconds`, `notes`.
- **`workout_sessions`** : `id` (PK), `user_id` (FK), `workout_plan_id` (FK nullable → `workout_plans.id`), `program_version_id` (FK nullable → `program_versions.id`), `program_day_id` (FK nullable → `workout_days.id`), `week_index`, `session_date`, `title`, `notes`, `duration_minutes`, `created_at`, `updated_at`.
- **`workout_programs`** : `id` (PK), `user_id` (FK), `title`, `goal`, `experience_level`, `split`, `days_per_week`, `weeks`, `status` (`ACTIVE` | `PAUSED` | `COMPLETED` | `ARCHIVED`), `source`, `current_version_number`, `generator_version`, `seed`, `idempotency_key`, `generation_constraints_json`, `start_date`, `created_at`, `updated_at`.
- **`program_versions`** : `id` (PK), `program_id` (FK → `workout_programs.id`), `version_number` (`UNIQUE(program_id, version_number)`), `origin` (`AI_GENERATED` | `AI_ADAPTATION` | `USER_EDIT`), `generator_version`, `seed`, `progression_type`, `deload_week`, `weekly_load_increment_pct`, `weekly_set_increment`, `reassessment`, `weekly_volume_json`, `assumptions_json`, `notes`, `created_at`.
- **`workout_days`** : `id` (PK), `program_version_id` (FK), `day_index` (`UNIQUE(program_version_id, day_index)`), `name`, `focus_muscles`, `estimated_duration_minutes`.
- **`program_day_exercises`** : `id` (PK), `workout_day_id` (FK), `exercise_id` (FK nullable → `exercises.id`), `external_exercise_id`, `exercise_name`, `description`, `image_url`, `primary_muscles`, `secondary_muscles`, `equipment`, `level`, `is_compound`, `order_index`, `sets`, `reps_min`, `reps_max`, `rir`, `rest_seconds`, `tempo`, `progression_note`, `matched`.
- **`program_feedback`** et **`program_adaptation_history`** : enregistrent les retours utilisateur et l'audit immuable des transitions de versions (`origin` : `AI_ADAPTATION` | `USER_EDIT`, `from_version_id`, `to_version_id`, `reason`, `changes_json`).
- **`workout_exercises`** et **`exercise_sets`** : implémentent l'enregistrement détaillé des exercices et séries effectués par séance (`set_number`, `weight_kg`, `reps`, `rpe`, `is_warmup`) tout en préservant l'existant `gym-tracker`.

### 3.3 Nutrition
- **`food_items`** : `id` (PK), `slug` (UNIQUE), `name`, `category`, `serving_label`, `serving_g`, `kcal`, `protein_g`, `fiber_g`, `carbs_g`, `fat_g`, `sugar_g`, `sat_fat_g`, `sodium_mg`, `magnesium_mg`, `potassium_mg`, `created_at`, `description`, `brand`, `barcode`, `reference_unit` (`g`,`ml`), `nutrition_basis` (`PER_100_G`,`PER_100_ML`,`PER_SERVING`,`UNKNOWN`), `source_type` (`INTERNAL`,`EXTERNAL_IMPORTED`,`CUSTOM`), `external_provider`, `external_id`, `external_source_url`, `owner_user_id` FK users `ON DELETE CASCADE`, `imported_at`, `updated_at`, `version`. Index `barcode`, provenance, propriétaire, catégorie, marque, nom. Contraintes source/propriétaire/provenance. Pas `custom_foods`.
- **`nutrition_plans`** : `id` (PK), `user_id` (FK), `title`, `goal`, `diet`, `daily_calories`, `notes`, `created_at`, `updated_at`, `plan_type` (`MANUAL`, `DAILY`, `WEEKLY`), `days_count`.
- **`meal_items`** : `id` (PK), `nutrition_plan_id` (FK), `food_item_id` (FK nullable), `food_slug`, `food_name`, `category`, `meal_type`, `day_index`, `servings`, `kcal`, `protein_g`, `carbs_g`, `fat_g`, `score`, `matched_reason`.
- **V5** : `V5__nutrition_plan_generation.sql` ajoute `nutrition_plans.plan_type`, `nutrition_plans.days_count`, `meal_items.day_index` sans modifier les données existantes.
- **`meal_logs`** : `id`, `user_id` FK `ON DELETE CASCADE`, `meal_type` `BREAKFAST/LUNCH/DINNER/SNACK`, `meal_date`, `meal_time`, `notes`, `source_nutrition_plan_id`, `created_at`, `updated_at`, `version`. Index `(user_id,meal_date)`, `(user_id,meal_date,meal_type)`, `created_at`, source plan. Plusieurs repas même type/date.
- **`food_entries`** : `id`, `meal_log_id` FK `ON DELETE CASCADE`, `food_id` FK `food_items ON DELETE SET NULL`, `food_name_snapshot`, `quantity NUMERIC(18,6)>0`, `unit`, `original_quantity`, `original_unit`, `nutrition_basis`, `calories`, `protein_g`, `carbohydrates_g`, `fat_g`, `fiber_g`, `sugar_g`, `saturated_fat_g`, `sodium_mg` nullable `NUMERIC(18,6)`, `nutrition_snapshot JSONB`, `source_meal_item_id`, `created_at`, `updated_at`, `version`. Index meal/food, unique source meal item. Snapshot stable.
- **V7** : `V7__food_tracking.sql`, additive, V1-V6 intactes, `meal_logs` + `food_entries`, objectifs V7, pas table doublon nutrition, pas `nutrition_plans`/`meal_items` modification.

### 3.4 Mode de Vie, Progression, IA & Historique
- **`lifestyle_records`** : `id` (PK), `user_id` (FK), `recorded_date`, `age`, `sleep_duration`, `quality_of_sleep`, `physical_activity_level`, `stress_level`, `heart_rate`, `daily_steps`, `cluster_id`, `cluster_label`, `fit_score`, `distance`, `traits_json`, `strengths_json`, `risks_json`, `advice_json`, `created_at`.
- **`sleep_records`** : `id` (PK), `user_id` (FK), `record_date`, `duration_hours`, `quality_score`, `sleep_disorder`, `notes`, `created_at`.
- **`daily_activity`** : `id` (PK), `user_id` (FK), `activity_date`, `steps`, `active_minutes`, `calories_burned`, `resting_heart_rate`, `stress_level`, `created_at`.
- **`progress_records`** : `id` (PK), `user_id` (FK), `record_date`, `weight_kg`, `body_fat_pct`, `waist_cm`, `chest_cm`, `arm_cm`, `notes`, `created_at`.
- **`recommendation_history`** : `id` (PK), `user_id` (FK), `service_type` (`NLP_EXERCISE`, `EXERCISE`, `NUTRITION`, `LIFESTYLE`), `request_payload`, `response_payload`, `summary`, `created_at`.
- **`chat_messages`** : `id` (PK), `user_id` (FK), `sender` (`USER` | `COACH`), `message`, `parsed_intent`, `parsed_json`, `recommendations_json`, `created_at`.
- **`notifications`** : `id` (PK), `user_id` (FK), `title`, `message`, `category`, `is_read`, `created_at`.

---

## 4. Règles d'Intégrité et Sécurité
- Suppression en cascade (`ON DELETE CASCADE`) sur toutes les tables propres à un utilisateur (`user_id`).
- Contrôle d'appartenance systématique côté services Spring Boot (`entity.getUser().getId().equals(user.getId())`).
- Index composites sur `(user_id, date DESC)` pour des lectures rapides d'historique et de courbes de progression.
