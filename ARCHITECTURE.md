# ARCHITECTURE.md — Architecture Cible (Phase 9 — validée)

**Plateforme :** Coach Santé Personnalisé  
**Périmètre validé :**
- **Frontend :** Application Web **Angular 21** (extension de `gym-tracker/frontend`). *Aucune application mobile Flutter.*
- **Backend central / API Gateway :** **Spring Boot 3.3 (Java 17)** (extension de `gym-tracker/backend`). Point d'entrée métier unique.
- **Services IA :** **4 services FastAPI distincts** basés sur `coach_health_ml` (NLP en **anglais uniquement**, Recommandation d'exercices, Recommandation nutritionnelle, Analyse du mode de vie).
- **Base de données centrale :** **PostgreSQL** avec migrations **Flyway**.
- **Infrastructure :** Docker, Docker Compose, Nginx (HTTPS), réseau privé Docker (`coach-sante-deployment`).

> **État :** cette architecture est implémentée dans les trois dépôts ; les gates locaux sont verts. Le déploiement VPS effectif reste à réaliser sur la machine cible.

---

## 1. Vue d'Ensemble et Diagramme d'Architecture

Les navigateurs clients communiquent **exclusivement** avec Nginx (HTTPS), qui route les requêtes statiques vers Angular et `/api/**` vers Spring Boot.  
Angular ne contacte **jamais** directement PostgreSQL ni les 4 services IA FastAPI.  
Les 4 services FastAPI et PostgreSQL ne sont exposés que sur des réseaux Docker internes privés.

```mermaid
flowchart TB
    Client["Navigateur Utilisateur"] -->|HTTPS :443| Nginx["Nginx Reverse Proxy + TLS"]

    subgraph PublicDMZ["Zone Frontend / Reverse Proxy"]
        Nginx -->|Static / SPA| Angular["Angular 21 Web App (gym-tracker/frontend)"]
        Nginx -->|/api/**| SpringBoot
    end

    subgraph AppLayer["Backend Principal (Réseau privé backend-net)"]
        SpringBoot["Spring Boot 3.3 API Gateway & Métier\n(JWT, RBAC, Validation, Orchestration IA, Flyway)"]
    end

    subgraph AILayer["Services IA Indépendants (Réseau privé ai-net)"]
        NLP["1. NLP Service (FastAPI :8001)\nIntent + NER + ParsedRequest (EN)"]
        EX["2. Exercise Recommendation API (FastAPI :8002)\nCosine + MMR + Post-filtre exclusions"]
        NUT["3. Nutrition Recommendation API (FastAPI :8003)\nMinMax + Pondération macros + Régimes"]
        LIFE["4. Lifestyle Analysis API (FastAPI :8004)\nK-Means 12 clusters + Traits + Risques"]
    end

    subgraph DataLayer["Données & Artefacts (Réseau privé db-net)"]
        PG[("PostgreSQL Central\n- schema public (Flyway + JPA)\n- schema ml (catalogue ML optionnel)")]
        Artifacts[("Modèles ML & Datasets (read-only)\njoblib, pkl, spaCy NER, CSV")]
    end

    SpringBoot -->|REST interne| NLP
    SpringBoot -->|REST interne| EX
    SpringBoot -->|REST interne| NUT
    SpringBoot -->|REST interne| LIFE
    SpringBoot -->|JDBC / JPA| PG

    NLP -.-> Artifacts
    EX -.-> Artifacts
    NUT -.-> Artifacts
    LIFE -.-> Artifacts
    EX -.->|Lecture optionnelle| PG
    NUT -.->|Lecture optionnelle| PG
```

---

## 2. Rôles et Frontières des Composants

### 2.1 Frontend Angular (`gym-tracker/frontend`)
- Conserve intégralement les composants existants de `IronPulse` (`Dashboard`, `Analytics`, `Workouts`, `Exercises`, `Profile`, `Login`, `Register`).
- Consomme uniquement l'API REST Spring Boot (`/api/**`) avec JWT (`Authorization: Bearer <token>` via `authInterceptor`).
- Navigation unifiée cible :
  1. **Dashboard** (`/dashboard`) — Vue synthétique entraînement, dernier score lifestyle, recommandations rapides.
  2. **Mon profil** (`/profile`) — Profil athlète & santé (âge, taille, poids, objectif, activité, métriques lifestyle, préférences alimentaires).
  3. **Mon entraînement** (`/workouts`) — Programmes d'entraînement (`workout_plans`) + Journal des séances (`workout_sessions`).
  4. **Exercices** (`/exercises`) — Catalogue enrichi (exercices IronPulse + catalogue ML avec images/instructions) + exercices personnalisés.
  5. **Nutrition** (`/nutrition`) — Recommandations alimentaires IA, filtrage par objectif et régime, suivi de plan nutritionnel.
  6. **Mode de vie** (`/lifestyle`) — Saisie/suivi sommeil, stress, pas, fréquence cardiaque + analyse cluster K-Means.
  7. **Progression** (`/analytics` / `/progress`) — Graphiques Chart.js existants (1RM, volume, PRs) + suivi du poids et des mesures corporelles.
  8. **Coach IA** (`/coach`) — Interface conversationnelle en **anglais** : requête libre → extraction NLP → exercices recommandés + ajout en 1 clic à un programme/séance.
  9. **Historique** (`/history`) — Historique unifié des séances, recommandations IA et analyses lifestyle.
  10. **Paramètres** (`/settings`) — Sécurité du compte, préférences, gestion des données.

### 2.2 Backend Central Spring Boot (`gym-tracker/backend`)
Rôle de **passerelle métier**, d'**orchestrateur** et d'**autorité de persistance/sécurité**.

Organisation modulaire sous `com.gymtracker` (ou refactorisation progressive par module métier) :
- `auth` : Inscription, connexion, génération/validation JWT, rôles (`ROLE_USER`, `ROLE_ADMIN`), secret externalisé.
- `user` : Gestion du compte utilisateur et administration (`ADMIN`).
- `profile` : Profil physique et santé (`health_profiles`), objectifs (`user_goals`), calcul IMC, conversion vers le format profil attendu par les APIs IA.
- `exercise` : Catalogue unifié d'exercices (`exercises` avec `external_id` / `image_url`), filtres, exercices personnalisés.
- `workout` : Programmes d'entraînement (`workout_plans`, `workout_plan_exercises`), génération assistée par IA, journal des séances (`workout_sessions`, `workout_exercises`, `exercise_sets`).
- `nutrition` : Aliments (`food_items`), plans nutritionnels (`nutrition_plans`, `meal_items`), appels au service Nutrition IA.
- `food` : `FoodCatalogService`, `CustomFoodService`, `ExternalFoodSearchService`, `FoodImportService`, `OpenFoodFactsProvider`, `ExternalFoodProvider`, `FoodNutritionNormalizer`, DTO catalogue hybride `INTERNAL` / `EXTERNAL_IMPORTED` / `CUSTOM`, sans nouveau stockage ni schéma `ml`.
- `foodtracking` : `MealLog`, `FoodEntry`, `MealLogService`, `FoodEntryService`, `NutritionCalculationService`, `NutritionGoalService`, `NutritionTrackingService`, `NutritionHistoryService`, `meal_logs`, `food_entries`, `user_goals NUTRITION`, snapshots, BigDecimal, consommation réelle séparée des recommandations `nutrition_plans` / `meal_items`, V7.

**Phase 6 Unified Health Dashboard Angular** `/dashboard`, `/workout-dashboard`, `features/health-dashboard`, `HealthDashboardService`, Phase5 `/api/health-dashboard`, `HealthDashboardDto`, Chart.js, no Angular business calculation.
**Phase 4 Angular** (`components/nutrition`, `services`, `gym.models`) : `FoodTrackingComponent`, `FoodJournalComponent`, `MealDetailsComponent`, `MealFormComponent`, `MealEntryFormComponent`, `FoodSelectorComponent`, `NutritionGoalsComponent`, `NutritionHistoryComponent`, `RecommendationConversionComponent`, `FoodTrackingService`, `MealLogService`, `FoodEntryService`, `NutritionGoalService`, `NutritionSummaryService`, `NutritionHistoryService`, routes `/nutrition/tracking*`, Chart.js. Angular no math/direct DB/FastAPI. Reuse Phase2.
- `lifestyle` : Enregistrements de mode de vie (`lifestyle_records`, `sleep_records`, `daily_activity`), appels au service Lifestyle IA.
- `progress` : Suivi du poids, mensurations (`progress_records`) et analytique sportive existante (`AnalyticsService` : 1RM Epley, tonnage, PRs).
- `history` : Journal unifié des recommandations (`recommendation_history`) et activités passées.
- `ai` : Client HTTP interne vers les 4 services FastAPI (`RestClient` avec timeouts configurables, retries bornés sur erreurs transitoires / `5xx`, circuit-breaking/fallback propre), orchestration `NLP -> Exercise Recommendation`, persistance de `chat_messages` et `recommendation_history`.
- `notification` : Alertes et rappels/conseils générés (in-app notifications persistées ou calculées).

### 2.3 Les 4 Services IA FastAPI (`coach_health_ml`)

Chaque service reste **stateless**, indépendant, sans exposition publique, avec :
- Chargement des modèles au démarrage via `lifespan` FastAPI.
- Endpoint `GET /health` dédié.
- Validation stricte Pydantic v2 en entrée et en sortie.
- Conservation des modèles préentraînés et des contrats JSON existants.

| Service | Port interne | Point d'entrée effectif (`coach_health_ml`) | Modèles / Données chargés au démarrage | Endpoints internes |
|---|---|---|---|---|
| **1. NLP Service** | `8001` | `nlp_service.py` (extrait de `nlp_api.py` + `RequestBuilder`) | `intent_pipeline.joblib`, `artifacts/entity_extractor/ner/`, vocabulaire de `exercise_recommender_bundle.joblib` | `GET /health`<br>`POST /nlp/parse`<br>`GET /nlp/vocabulary` |
| **2. Exercise Recommendation API** | `8002` | `exercise_service.py` (évolution rétrocompatible de `src/api.py` + post-filtre) | `exercise_recommender_bundle.joblib`, `Exercices_data_clean.csv` (pour `description` & `image_url`) | `GET /health`<br>`POST /recommendations`<br>`GET /exercises` |
| **3. Nutrition Recommendation API** | `8003` | `nutrition_service.py` (autour de `NutritionRecommender`) | `foods.csv` (ou table `ml.foods` en lecture seule) | `GET /health`<br>`POST /nutrition/recommend` |
| **4. Lifestyle Analysis API** | `8004` | `lifestyle_service.py` (autour de `LifestyleAnalyzer`) | `kmeans_model.pkl`, `scaler.pkl`, `imputer.pkl`, `features.pkl`, `health_profiles.csv` | `GET /health`<br>`POST /lifestyle/analyze` |

> **Décision importante sur les contrats JSON :**
> - `NLP Service` (`POST /nlp/parse`) garde **exactement** le contrat `ParsedRequest` (`intent`, `primary_muscles`, ..., `excluded_equipment`, `excluded_muscles`, `recommender_request`).
> - `Exercise Recommendation API` (`POST /recommendations`) conserve **exactement** ses champs existants (`request`, `profile_id`, `top_n`, `lambda`) et ajoute **en option rétrocompatible** :
>   - `profile: dict | None = None` (pour transmettre les métriques dynamiques de l'utilisateur connecté depuis Spring Boot sans dépendre uniquement des 374 `profile_id` CSV),
>   - `excluded_equipment: list[str] = []` et `excluded_muscles: list[str] = []` (afin d'appliquer côté Exercise API le post-filtrage déjà validé dans `recommender_adapter.py`).
> - `Nutrition Recommendation API` (`POST /nutrition/recommend`) conserve `profile_id`, `goal`, `diet`, `top_n`, `excluded_categories` et ajoute **en option rétrocompatible** `profile: dict | None = None`.
> - `Lifestyle Analysis API` (`POST /lifestyle/analyze`) supporte **déjà** les champs directs (`age`, `sleep_duration`, `quality_of_sleep`, `physical_activity_level`, `stress_level`, `heart_rate`, `daily_steps`) en plus de `profile_id`.

---

## 3. Flux d'Interactions (Diagrammes de Séquence UML)

### 3.1 Scénario Coach IA : Langage Naturel (EN) → NLP → Recommandation d'Exercices

```mermaid
sequenceDiagram
    actor U as Utilisateur (Angular)
    participant SB as Spring Boot (/api/ai/coach)
    participant DB as PostgreSQL (public)
    participant NLP as NLP Service (:8001)
    participant EX as Exercise Service (:8002)

    U->>SB: POST /api/ai/coach { "message": "45 min beginner chest dumbbell without barbell" } + JWT
    SB->>DB: Charge User + HealthProfile (activité, sommeil, stress, IMC)
    SB->>DB: Sauvegarde ChatMessage (role=USER)

    SB->>NLP: POST /nlp/parse { "text": "..." }
    NLP-->>SB: 200 ParsedRequest { intent, recommender_request, excluded_equipment, missing_information, ... }

    alt recommender_request non vide
        SB->>EX: POST /recommendations { request: parsed.recommender_request, profile: mappedProfile, excluded_equipment, excluded_muscles, top_n }
        EX-->>SB: 200 { count, recommendations: [ { exercise_id, name, score, matched, description, image_url } ] }
    end

    SB->>DB: Enregistre RecommendationHistory + ChatMessage (role=ASSISTANT)
    SB-->>U: 200 CoachResponseDto (parsed, recommendations, advice/warnings)
```

### 3.2 Scénarios Nutrition et Lifestyle

```mermaid
sequenceDiagram
    actor U as Utilisateur (Angular)
    participant SB as Spring Boot
    participant DB as PostgreSQL
    participant NUT as Nutrition Service (:8003)
    participant LIFE as Lifestyle Service (:8004)

    Note over U,LIFE: Flux 1 : Recommandation Nutritionnelle
    U->>SB: POST /api/ai/nutrition/recommend { goal, diet, topN } + JWT
    SB->>DB: Charge HealthProfile + UserGoals + dernier LifestyleRecord
    SB->>NUT: POST /nutrition/recommend { profile: mappedProfile, goal, diet, top_n }
    NUT-->>SB: 200 { goal, inferred, count, items: [...] }
    SB->>DB: Enregistre RecommendationHistory
    SB-->>U: 200 NutritionRecommendationResponseDto

    Note over U,LIFE: Flux 2 : Analyse du Mode de Vie
    U->>SB: POST /api/ai/lifestyle/analyze { sleepDuration, qualityOfSleep, stressLevel, ... } + JWT
    SB->>DB: Enregistre SleepRecord / DailyActivity / LifestyleRecord (input)
    SB->>LIFE: POST /lifestyle/analyze { age, sleep_duration, quality_of_sleep, physical_activity_level, stress_level, heart_rate, daily_steps }
    LIFE-->>SB: 200 { cluster, label, fit, traits, strengths, risks, advice, neighbors }
    SB->>DB: Met à jour LifestyleRecord (cluster, fit, risks, advice)
    SB-->>U: 200 LifestyleAnalysisResponseDto
```

---

## 4. Stratégie Base de Données PostgreSQL et Référentiels

### 4.1 Isolation des schémas
- **Schéma `public` (maître — géré par Flyway + Spring Boot) :**
  - Authentification & Profils : `users`, `roles`, `user_roles`, `health_profiles`, `user_goals`.
  - Entraînement (migration des entités existantes de `gym-tracker`) : `exercises` (enrichie avec `external_id`, `image_url`, `source`, `level`, `category`), `workout_plans`, `workout_plan_exercises`, `workout_sessions`, `workout_exercises` / `exercise_sets` (ou `workout_exercise_logs` mappant l'existant).
  - Nutrition & Mode de vie & Suivi : `food_items`, `nutrition_plans`, `meal_items`, `lifestyle_records`, `sleep_records`, `daily_activity`, `progress_records`.
  - IA & Historique : `recommendation_history`, `chat_messages`, `notifications`.
- **Schéma `ml` (optionnel — lecture seule par les services Python) :**
  - Si `DATABASE_URL` est activé côté `coach_health_ml`, les tables `ml.exercises`, `ml.terms`, `ml.exercise_terms`, `ml.foods`, `ml.profiles`, `ml.model_artifacts` vivent dans un schéma `ml` séparé.
  - **Règle stricte :** `database.py` ne doit **jamais** exécuter `drop_all()` sur `public`.

### 4.2 Mapping Profil Spring Boot → Services IA
Spring Boot construit à la volée un dictionnaire `profile` compatible avec `ExerciseRecommender.profile_hints()` et `NutritionRecommender.recommend()` à partir des données réelles de l'utilisateur :
- `"BMI Category"` : calculé depuis `weightKg` et `heightCm` (`Underweight`, `Normal`, `Overweight`, `Obese`).
- `"Physical Activity Level"` : mappé depuis le `health_profiles.activity_level` (0–100) ou le dernier `lifestyle_records`.
- `"Sleep Duration"`, `"Quality of Sleep"`, `"Stress Level"`, `"Heart Rate"`, `"Daily Steps"`, `"Sleep Disorder"` : issus du dernier `lifestyle_records` / `sleep_records` / `health_profiles`.

### 4.3 Résilience des appels IA dans Spring Boot (`ai` module)
- **Timeouts :** `connectTimeout = 2s`, `readTimeout = 5s` (ajustable par config).
- **Retries :** maximum `2` tentatives avec backoff court (`200ms`) uniquement sur erreurs réseau transitoires ou HTTP `502/503/504` pour les endpoints idempotents/stateless. Jamais de retry sur `400/404/422`.
- **Gestion d'erreur :** traduction des erreurs FastAPI (`400`, `404`, `422`, `5xx`, timeout) en réponses API uniformes (`ProblemDetail` / DTO d'erreur) sans jamais faire tomber les fonctionnalités d'entraînement principales.

---

## 5. Architecture Réseau Docker & Sécurité (Cible Phase 10)

```mermaid
flowchart LR
    Internet((Internet)) -->|HTTPS :443| Nginx["Nginx\n(TLS + Rate limit + SPA)"]
    Nginx -->|/api/**| SB["spring-boot-backend\n(:8080 interne)"]
    Nginx -->|/| Web["angular-frontend\n(fichiers statiques)"]

    subgraph PrivateBackendNet["backend-net (internal)"]
        SB
    end

    subgraph PrivateAINet["ai-net (internal)"]
        SB --> NLP["nlp-service :8001"]
        SB --> EX["exercise-service :8002"]
        SB --> NUT["nutrition-service :8003"]
        SB --> LIFE["lifestyle-service :8004"]
    end

    subgraph PrivateDBNet["db-net (internal)"]
        SB --> PG[("postgres :5432")]
    end
```

- **Exposition publique :** uniquement Nginx (`80 -> 443` redirect + `443` TLS).
- **Non exposés publiquement :** `postgres`, `spring-boot-backend`, `nlp-service`, `exercise-service`, `nutrition-service`, `lifestyle-service`.
- **Secrets :** injectés via `.env` / variables d'environnement (`JWT_SECRET`, `POSTGRES_PASSWORD`, URLs internes des services IA), jamais commités dans Git.

---

## 6. Plan d'Exécution des Phases Suivantes (Adapté sans Flutter)

| Phase | Périmètre principal | Statut |
|---|---|---|
| **Phase 3 & 5** | Backend Spring Boot + PostgreSQL + Flyway | **Terminé** — modules métier, rôles DB, Swagger, secret JWT externalisé |
| **Phase 4** | 4 Services FastAPI (`coach_health_ml`) | **Terminé** — 4 entrypoints, `lifespan`, `profile` dynamique, exclusions |
| **Phase 6 & 7** | Base de données & Contrats API | **Terminé** — schéma `public`/`ml`, documentation OpenAPI à jour |
| **Phase 8** | Intégration Frontend Angular | **Terminé** — 14 écrans, routes lazy et protégées, settings |
| **Phase 9** | Audit + tests locaux | **Terminé** — 11 backend, 32 IA, 51 NLP (7 skippés), 8 Angular |
| **Phase 10** | Docker & Déploiement (`coach-sante-deployment`) | **Socle terminé** — Compose validé, Nginx/guides prêts ; déploiement VPS et E2E réel à exécuter |
