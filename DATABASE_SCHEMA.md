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
    users ||--o{ workout_sessions : "logs"
    workout_plans ||--o{ workout_sessions : "guides"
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
- **`user_goals`** : `id` (PK), `user_id` (FK → `users.id`), `goal_type`, `target_weight_kg`, `daily_calorie_target`, `daily_protein_g`, `weekly_workout_target`, `active`, `notes`, `created_at`, `updated_at`.

### 3.2 Entraînement et Exercices (compatible `gym-tracker`)
- **`exercises`** : `id` (PK), `external_id` (UNIQUE, lien vers `kinetic:...`/`repdb:...` de `coach_health_ml`), `name`, `muscle_group`, `secondary_muscle`, `equipment`, `description`, `instructions`, `image_url`, `level`, `category`, `source`, `is_custom`, `user_id` (FK nullable → `users.id`), `created_at`, `updated_at`.
- **`workout_plans`** : `id` (PK), `user_id` (FK), `title`, `description`, `goal`, `difficulty_level`, `duration_minutes`, `frequency_per_week`, `source` (`MANUAL` | `AI_GENERATED`), `created_at`, `updated_at`.
- **`workout_plan_exercises`** : `id` (PK), `workout_plan_id` (FK), `exercise_id` (FK nullable), `external_exercise_id`, `exercise_name`, `order_index`, `target_sets`, `target_reps`, `rest_seconds`, `notes`.
- **`workout_sessions`** : `id` (PK), `user_id` (FK), `workout_plan_id` (FK nullable → `workout_plans.id`), `session_date`, `title`, `notes`, `duration_minutes`, `created_at`, `updated_at`.
- **`workout_exercises`** et **`exercise_sets`** : implémentent l'enregistrement détaillé des exercices et séries effectués par séance (`set_number`, `weight_kg`, `reps`, `rpe`, `is_warmup`) tout en préservant l'existant `gym-tracker`.

### 3.3 Nutrition
- **`food_items`** : `id` (PK), `slug` (UNIQUE), `name`, `category`, `serving_label`, `serving_g`, `kcal`, `protein_g`, `fiber_g`, `carbs_g`, `fat_g`, `sugar_g`, `sat_fat_g`, `sodium_mg`, `magnesium_mg`, `potassium_mg`, `created_at`.
- **`nutrition_plans`** : `id` (PK), `user_id` (FK), `title`, `goal`, `diet`, `daily_calories`, `notes`, `created_at`, `updated_at`.
- **`meal_items`** : `id` (PK), `nutrition_plan_id` (FK), `food_item_id` (FK nullable), `food_slug`, `food_name`, `category`, `meal_type`, `servings`, `kcal`, `protein_g`, `carbs_g`, `fat_g`, `score`, `matched_reason`.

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
