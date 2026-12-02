# API_DOCUMENTATION.md — Documentation des API REST (Phase 9)



**Passerelle API :** Spring Boot (`http://localhost:8080`, ou via Nginx HTTPS `/api/**`)
**Swagger UI :** `/swagger-ui.html`
**Spécification OpenAPI :** `/v3/api-docs`
**Authentification :** JWT Bearer (`Authorization: Bearer <token>`)
**Configuration requise :** `JWT_SECRET` (>= 32 bytes), `SPRING_DATASOURCE_PASSWORD`, `CORS_ALLOWED_ORIGINS` ; les URL IA internes sont documentées dans `coach-sante-deployment/INTEGRATION_GUIDE.md`.







## 1. Authentification (`/api/auth`) — Public



| Méthode | Endpoint | Description | Corps / Paramètres |

|---|---|---|---|

| `POST` | `/api/auth/register` | Inscription + création `HealthProfile` + attribution `ROLE_USER` | `email`, `password` (≥6), `fullName`, métriques optionnelles (`age`, `gender`, `heightCm`, `weightKg`, `targetWeightKg`, `fitnessGoal`, `experienceLevel`) |

| `POST` | `/api/auth/login` | Connexion et obtention du JWT | `email`, `password` → `token`, `type`, `id`, `email`, `fullName`, `roles[]` |







## 2. Utilisateurs, Profil Santé & Objectifs



| Méthode | Endpoint | Rôle | Description |

|---|---|---|---|

| `GET` | `/api/users/me` | `USER` | Résumé du compte connecté et rôles |

| `GET` | `/api/profiles/me` | `USER` | Profil complet (physique, activité, préférence alimentaire, IMC calculé) |

| `PUT` | `/api/profiles/me` | `USER` | Mise à jour du profil santé |

| `GET` / `PUT` | `/api/user/profile` | `USER` | Alias conservé pour compatibilité `gym-tracker` |

| `GET` | `/api/goals` | `USER` | Liste des objectifs sportifs/nutritionnels |

| `POST` | `/api/goals` | `USER` | Création d'un objectif (`goalType`, `targetWeightKg`, `dailyCalorieTarget`, `dailyProteinG`, `weeklyWorkoutTarget`) |

| `PUT` | `/api/goals/{id}` | `USER` | Mise à jour d'un objectif (propriétaire uniquement) |

| `DELETE` | `/api/goals/{id}` | `USER` | Suppression d'un objectif |

| `GET` | `/api/admin/users` | `ADMIN` | Liste de tous les comptes utilisateurs |







## 3. Exercices, Programmes & Séances d'Entraînement



| Méthode | Endpoint | Description |

|---|---|---|

| `GET` | `/api/exercises?muscleGroup=&search=` | Catalogue d'exercices filtrable |

| `GET` | `/api/exercises/{id}` | Détail d'un exercice |

| `POST` | `/api/exercises` | Créer un exercice personnalisé |

| `GET` | `/api/exercises/muscle-groups` | Liste des groupes musculaires |

| `GET` | `/api/workouts` | Historique des séances enregistrées |

| `GET` | `/api/workouts/{id}` | Détail d'une séance |

| `POST` | `/api/workouts` | Enregistrer une séance (séries, poids, reps, RPE, warmup) |

| `PUT` | `/api/workouts/{id}` | Modifier une séance |

| `DELETE` | `/api/workouts/{id}` | Supprimer une séance |

| `GET` | `/api/workout-plans` | Lister les programmes d'entraînement |

| `GET` | `/api/workout-plans/{id}` | Détail d'un programme |

| `POST` | `/api/workout-plans` | Créer un programme manuel |

| `DELETE` | `/api/workout-plans/{id}` | Supprimer un programme |

| `POST` | `/api/workouts/generate` | Générer et sauvegarder un programme via IA (`prompt` en anglais ou profil utilisateur) |

| `POST` | `/api/programs/generate` | Générer un programme structuré multi-jours/multi-semaines (`Idempotency-Key` supporté, persiste `generation_constraints_json`) |

| `GET` | `/api/programs` | Lister les programmes de l'utilisateur |

| `GET` | `/api/programs/{id}` | Détail d'un programme avec version courante (`origin`), contraintes et liste des versions |

| `GET` | `/api/programs/{id}/versions/{n}` | Version précise d'un programme (historique immuable en lecture seule) |

| `POST` | `/api/programs/{id}/edits/preview` | Prévisualiser et valider une édition de la version courante (`ProgramEditValidator`) : retourne `valid`, `errors`, `warnings`, `weeklyVolumeSets`, `estimatedDurationMinutes` et `diff` |

| `POST` | `/api/programs/{id}/edits` | Enregistrer une édition valide : verrouillage pessimiste, crée une nouvelle version `USER_EDIT`, met à jour `daysPerWeek` et journalise l'historique (`409 Conflict` si `baseVersionNumber` obsolète, `400 Bad Request` si invalide) |

| `PATCH` | `/api/programs/{id}/status` | Changer le statut (`ACTIVE`, `PAUSED`, `COMPLETED`, `ARCHIVED`) |

| `POST` / `GET` | `/api/programs/{id}/feedback` | Enregistrer / lister les retours par séance |

| `GET` | `/api/programs/{id}/evaluation` | Évaluation (adhérence, difficulté, douleur, recommandation) |

| `POST` | `/api/programs/{id}/reassess` | Réévaluer et créer la version suivante `AI_ADAPTATION` (progression/deload) |

| `GET` | `/api/programs/{id}/adaptations` | Historique des adaptations et éditions utilisateur (`origin`: `AI_ADAPTATION` \| `USER_EDIT`) |

| `DELETE` | `/api/programs/{id}` | Supprimer un programme et ses versions |







## 4. Coach IA & Recommandations (`/api/ai/**`) — Passages vers les 4 FastAPI



| Méthode | Endpoint | Flux interne |

|---|---|---|

| `POST` | `/api/ai/coach` | `{"message": "...", "topN": 5, "lambda": 0.7}` (EN) → **NLP Service** (`/nlp/parse`) → **Exercise Service** (`/recommendations` avec profil dynamique + exclusions) → persiste `chat_messages` & `recommendation_history` |

| `GET` | `/api/ai/chat` | Historique des échanges Coach IA |

| `POST` | `/api/ai/exercises/recommend` | `{"request": "...", "topN": 5, "lambda": 0.7, "excludedEquipment": [], "excludedMuscles": []}` → **Exercise Service** |

| `POST` | `/api/ai/nutrition/recommend` | `{"goal": "weight_loss|maintenance|muscle_gain", "diet": "none|vegetarian|vegan|halal|gluten_free", "topN": 5, "excludedCategories": []}` → **Nutrition Service** |

| `POST` | `/api/ai/lifestyle/analyze` | `{"age", "sleepDuration", "qualityOfSleep", "physicalActivityLevel", "stressLevel", "heartRate", "dailySteps"}` → **Lifestyle Service** → sauvegarde `lifestyle_records`, `sleep_records`, `daily_activity`, et `notifications` si risques |

| `GET` | `/api/ai/health` | Probe `/health` des 4 services FastAPI |



### Génération nutritionnelle `POST /api/nutrition/plans/generate`

Entrée : `{"planType": "daily|weekly", "days": 1-7, "goal": "weight_loss|maintenance|muscle_gain", "diet": "none|vegetarian|vegan|halal|gluten_free", "mealsPerDay": 3|4, "dailyCalories": 1100-5000, "excludedCategories": [], "seed": n}`. `goal` et `diet` sont optionnels et inférés du profil Gym-Tracker. `days=7` ou `planType=weekly` produit un plan 7 jours.



Sortie : `generatorVersion`, `planType`, `daysCount`, `title`, `goal`, `inferred`, `diet`, `seed`, `targetDailyCalories`, `targetMacros`, `averageDailyCalories`, `averageMacros`, `assumptions[]`, `days[]`. Chaque jour contient `dayIndex`, `dayName`, `totalKcal`, `totalProteinG`, `totalCarbsG`, `totalFatG`, `meals[]`; chaque repas contient `mealType`, `foodSlug`, `foodName`, `category`, `servingLabel`, `servingG`, `servings`, `kcal`, `proteinG`, `carbsG`, `fatG`, `score`, `matchedReason`.



Spring Boot injecte le profil utilisateur, appelle **Nutrition Service** (`POST /nutrition/plans/generate`) et journalise la recommandation. Le moteur existant est réutilisé ; aucun nouveau modèle ML n’est entraîné. La génération ne persiste pas automatiquement un plan : le client peut ensuite appeler `POST /api/nutrition/plans`. Les champs `planType`, `daysCount` et `meals[].dayIndex` conservent la structure quotidienne/hebdomadaire.







## 5. Nutrition, Mode de Vie, Progression, Historique & Notifications



| Méthode | Endpoint | Description |

|---|---|---|

| `GET` | `/api/nutrition/foods?category=&search=` | Catalogue alimentaire local (contrat historique `FoodItem`) |

| `GET` | `/api/foods` | Catalogue hybride interne + personnalisé, filtres `search`, `category`, `brand`, `barcode`, `source`, `includeCustom`, pagination `page`,`size`, tri contrôlé `sort` |

| `GET` | `/api/foods/{id}` / `/api/foods/search` / `/api/foods/barcode/{barcode}` | Détail, recherche interne, recherche par code-barres |

| `POST` / `GET` | `/api/foods/custom` | Créer / lister ses aliments personnalisés privés |

| `PUT` / `DELETE` | `/api/foods/custom/{id}` | Modifier / supprimer uniquement son aliment `CUSTOM` |

| `GET` | `/api/foods/external/search` / `/api/foods/external/barcode/{barcode}` | Recherche **lecture seule** externe, fournisseur `OPEN_FOOD_FACTS`, sans import automatique |

| `POST` | `/api/foods/import` | Import explicite externe `externalProvider`, `externalId`, `barcode?`, avec détection doublon |

| `POST` | `/api/foods/admin/import-ml` | **ADMIN** import contrôlé FastAPI `GET /foods`, `dryRun`, `page`, `size`; `ML_CATALOG`, aucun accès `ml` |

| `GET` / `POST` / `DELETE` | `/api/nutrition/plans` (`/{id}`) | Gestion des plans nutritionnels sauvegardés |

| `POST` | `/api/nutrition/plans/generate` | Générer une recommandation nutritionnelle personnalisée sur **1 jour ou 1 semaine** |

| `GET` | `/api/lifestyle/records` | Historique des analyses K-Means |

| `GET` / `POST` | `/api/lifestyle/sleep` | Suivi du sommeil |

| `GET` / `POST` | `/api/lifestyle/activity` | Suivi de l'activité quotidienne |

| `GET` | `/api/analytics?period=WEEK|MONTH|3MONTHS|YEAR|ALL&muscleGroup=` | Courbes 1RM Epley, volume, PRs |

| `GET` / `POST` / `DELETE` | `/api/progress` (`/{id}`) | Suivi du poids et mensurations |

| `GET` | `/api/history` | Timeline unifiée (séances + IA + lifestyle + progrès) |

| `GET` | `/api/notifications` | Liste des notifications utilisateur |



### Food Catalog hybride — modèle `FoodItem`, `FoodDto`, `ExternalFoodDto`, `CustomFoodRequest`, `FoodImportRequest`



Sources `FoodSourceType` : `INTERNAL`, `EXTERNAL_IMPORTED`, `CUSTOM`.
`CUSTOM` : `ownerUserId`, privé, pas de modification globale.
Codes : `200`, `201`, `204`, `400`, `401`, `403`, `404`, `409`, `502` (fournisseur externe).



Nutrition `NutritionBasis` : `PER_100_G`, `PER_100_ML`, `PER_SERVING`, `UNKNOWN`.
`referenceUnit` : `g`, `ml`.
`FoodDto.caloriesPer100g`, `proteinPer100g`, `carbohydratesPer100g`, `fatPer100g`, `fiberPer100g`, `sugarPer100g`, `saturatedFatPer100g`, `sodiumPer100g`, `magnesiumPer100g`, `potassiumPer100g` sont renseignés seulement si `PER_100_G` + `g`.
`*Per100ml` seulement si `PER_100_ML` + `ml`. `*PerServing` seulement si `PER_SERVING`.
Champs inconnus `null`, jamais `0`. `100ml != 100g`. `UNKNOWN` ne permet pas calcul fiable.
`PER_100_G` + `referenceUnit=g`, `PER_100_ML` + `referenceUnit=ml`.
kJ→kcal `kcal=kJ/4.184`, sel→sodium `sodium_mg=salt_g/2.5*1000`, sodium/mg→mg seulement si source claire. `servingLabel`, `servingGrams`, `servingMl`, `sourceType`, `externalProvider`, `externalId`, `externalSourceUrl`, `createdAt`, `updatedAt`, `version`.
`FoodImportService` dédoublonne `barcode`, `(externalProvider,externalId)`, nom+marque+unité, valeurs si pertinent ; pas fusion automatique par nom.
Import ML : `nutrition_basis=UNKNOWN`, valeurs nutritionnelles connues conservées, provenance `ML_CATALOG`, pas accès schéma `ml`, pas auto-import, `ALLOW_ML_REBUILD` indépendant.
Phase 2 ne crée pas `meal_logs` / `food_entries`.

| `PATCH` | `/api/notifications/{id}/read` | Marquer une notification comme lue |

## Phase 3 — Food Tracking Backend

Réellement consommé, distinct de `nutrition_plans` / `meal_items`. Authentification obligatoire. `POST /api/nutrition/meals` `201`, `PUT` `200`, `DELETE` `204`, `POST entries` `201`, `DELETE entries` `204`. `GET /api/nutrition/meals` `date/from/to`, `mealType`, `page`, `size`.

### Repas
- `POST /api/nutrition/meals` `CreateMealRequest` `mealType=BREAKFAST|LUNCH|DINNER|SNACK`, `mealDate`, `mealTime?`, `notes?`, `entries[]` atomic; `MealLogDto`, 201.
- `GET /api/nutrition/meals` `Page<MealLogDto>`.
- `GET /api/nutrition/meals/{mealId}` `MealLogDto`.
- `PUT /api/nutrition/meals/{mealId}` `UpdateMealRequest`, `mealType`, `mealDate`, `mealTime?`, `notes?`.
- `DELETE /api/nutrition/meals/{mealId}` `204`, cascade `food_entries`, jamais supprime `food_items`.
Plusieurs repas même type/date.

### Entrées alimentaires
- `POST /api/nutrition/meals/{mealId}/entries` `CreateFoodEntryRequest` `foodId`, `quantity>0`, `unit`, 201.
- `GET /api/nutrition/meals/{mealId}/entries`, `GET .../{entryId}` `FoodEntryDto`.
- `PUT /api/nutrition/meals/{mealId}/entries/{entryId}` `UpdateFoodEntryRequest` `quantity`, `unit`, recalc snapshot.
- `DELETE /api/nutrition/meals/{mealId}/entries/{entryId}` `204`.
- `POST /api/nutrition/meals/from-recommendation` `MealFromRecommendationRequest` `confirmed=true`, `recommendationId`/`planId`, `mealItemId`, `foodId`, `quantity`, `unit`, `mealType`, `mealDate`, `mealTime?`, `notes?`, `entries[]`, 201; confirmation obligatoire, plan/item ownership, no invented quantities, `@Transactional`, anti-duplicate `sourceMealItemId`, `409`.
- `FoodItem` `INTERNAL`, `EXTERNAL_IMPORTED`, `CUSTOM`, accessible CUSTOM only.
- `unit=g,kg,ml,l,cl,serving`, `PER_100_G`→g, `PER_100_ML`→ml, `PER_SERVING`→serving, `UNKNOWN`, incompatible `400`, `100ml!=100g`, no `ml→g` sans densité.
- Snapshot `nutrition_snapshot`, `nutrientsPerReference`, provenance, original quantity/unit, `foodNameSnapshot`, `food_id ON DELETE SET NULL`, history stable. Update quantity recalculates **from snapshot**, not changed catalogue.
- `BigDecimal`, `numeric(18,6)`, scale6 HALF_UP, null unknown, `@Version`, `409` concurrency.

### Objectifs
`GET /api/nutrition/goals`, `PUT /api/nutrition/goals`. `NutritionGoalDto`, `UpdateNutritionGoalRequest`. `user_goals goalType=NUTRITION`, `dailyCalorieTarget`, `daily_protein_g`, `daily_carbohydrate_g`, `daily_fat_g`, `daily_fiber_g`, `effective_from`, `active`, `version`. `dailyCalories`, `proteinGoal`, `carbohydrateGoal`, `fatGoal`, `fiberGoal`, no contradictory active. `/api/goals` unchanged. No `nutrition_goals`. **Note**: `dailyCalories/proteinGoal` stored existing integer columns, converted rounded HALF_UP, output BigDecimal; carbohydrates/fat/fiber numeric.

### Résumé journalier
`GET /api/nutrition/daily-summary?date=YYYY-MM-DD&timezone=ZoneId`. `DailyNutritionSummaryDto`. `calories.consumed/target/remaining/completionPercentage`; macros `proteinG/carbohydratesG/fatG/fiberG consumed/target`; `mealCount`, `entryCount`, `hasPartialNutritionData`. Consommations réelles only, not recommendations. Null unknown not zero, `target null`, `remaining/completion null`. `timezone`, no UTC day shift. Goal `effectiveFrom`.
### Historique
`GET /api/nutrition/history?from&to&period=TODAY|LAST_7_DAYS|LAST_30_DAYS|LAST_90_DAYS|CUSTOM&timezone&page&size`. `NutritionHistoryDto`, `Page`, pagination max100, max period366, `from<=to`, per-day totals/null/partial, no unlimited.
### HTTP
400 invalid/unit/quantity/basis, confirmation, 401, 403 ownership/`CUSTOM`, 404 meal/entry/food/plan, 409 `@Version`, sourceMealItemId, recommendation duplicate, no 422 unless existing.
### Sécurité / performance
`@AuthenticationPrincipal`, no client `userId`, JPA ownership, `@Transactional`, `@Valid`, no N+1 `@EntityGraph`, projections repository, `X-Request-Id`, no JPA entities exposed.
## Phase 5 — Health Aggregation API (`/api/health-dashboard`)
Backend Spring Boot read-only; JWT `anyRequest`; identity `@AuthenticationPrincipal`; no client `userId`; `@Validated`; invalid `400`; `from<=to`; max366; `metrics`; `X-Request-Id`, existing `GlobalExceptionHandler`. No writes. No frontend. No data invented; `null` unknown; absence of recorded data is not zero.
Params common `from`,`to`,`period=TODAY|LAST_7_DAYS|LAST_30_DAYS|LAST_90_DAYS|CUSTOM`, `timezone=ZoneId`, inclusive local dates, `timezone` not UTC shift; `metrics` `CALORIES,PROTEIN,CARBOHYDRATES,FAT,FIBER,WORKOUTS,DURATION,WEIGHT,BODY_FAT_PCT,WAIST_CM,CHEST_CM,ARM_CM`, max12; default 30 `LAST_30_DAYS`, not unlimited.
### Endpoints
- `GET /api/health-dashboard/overview`
- `GET /api/health-dashboard` alias dashboard
- `GET /api/health-dashboard/nutrition`
- `GET /api/health-dashboard/workouts`
- `GET /api/health-dashboard/body-progress`
- `GET /api/health-dashboard/goals`
- `GET /api/health-dashboard/adherence`
- `GET /api/health-dashboard/trends`
- `GET /api/health-dashboard/insights`
### DTO
`HealthDashboardDto`, `HealthOverviewDto`, `HealthPeriodDto`, `HealthDataAvailabilityDto`, `HealthNutritionSummaryDto`, `HealthWorkoutSummaryDto`, `HealthBodyProgressDto`, `HealthMeasurementDto`, `HealthMeasurementPointDto`, `HealthGoalsSummaryDto`, `HealthGoalDto`, `HealthAdherenceDto`, `HealthTrendsResponseDto`, `HealthTrendDto`, `HealthTrendPointDto`, `HealthInsightsResponseDto`, `HealthInsightDto`.
### Nutrition
`meal_logs`,`food_entries`, not `nutrition_plans`,`meal_items`; stored Phase3 totals + snapshots; `BigDecimal` scale6 HALF_UP; `NutritionBasis`,`ReferenceUnit`,`quantity`,`unit`,`meal_date`,`meal_type`,`nutritionSnapshot`; partial `hasPartialNutritionData`; `calories`,`dailyTargetCalories`,`targetCaloriesTotal`,`remainingCalories`,`completionPercentage`,`proteinG`,`dailyTargetProteinG`,`carbohydratesG`,`dailyTargetCarbohydrateG`,`fatG`,`dailyTargetFatG`,`fiberG`,`dailyTargetFiberG`,`mealCount`,`entryCount`,`daysWithConsumption`,`daysWithoutRecordedConsumption`,`averageDaily*OnRecordedDays`,`dailySummaries`,`targetsAvailable`,`dataAvailable`. Average denominator days with consumption, not zero for unrecorded days. Goals `user_goals`, `goalType=NUTRITION`, effective date, active/version.
Example:
```json
{"start":"2026-12-01","end":"2026-12-07","periodDays":7,"calories":495.000000,"dailyTargetCalories":2000.000000,"targetCaloriesTotal":14000.000000,"remainingCalories":13505.000000,"completionPercentage":3.535714,"proteinG":93.000000,"mealCount":7,"entryCount":2,"daysWithConsumption":2,"daysWithoutRecordedConsumption":5,"hasPartialNutritionData":false,"dataAvailable":true}
```
### Sport
`workout_sessions`,`workout_exercises`,`exercise_sets`,`exercises`; not `workout_plans`/`nutrition_plans`; totalSessions,sessionsPerWeek,averageSessionsPerWeek,totalDurationMinutes,averageDurationMinutes,durationRecordedSessions,totalExercises,totalSets,totalReps,totalVolumeKg=`weight_kg*reps`,volumeUnit kg,volumeDataAvailable,daysTraining,activeDays,workoutDays,sessionTypeDistribution,sessionTypeAvailable=false,completedStatusAvailable=false,dataAvailable,hasUnknownData. Existing `workout_sessions` has no completed flag; duration is not invented; `weight_kg`,`reps` required; warmups are excluded from volume; current totalSets counts all recorded sets; no claim completed; no session category beyond `title`.
### Body
`progress_records`, not `Double` `weight_kg`,`body_fat_pct`,`waist_cm`,`chest_cm`,`arm_cm`,`record_date`,`created_at`; `weight_kg NOT NULL`, others null; `kg/cm/%`, not unit conversion; `latestWeightKg`,`firstWeightKgInPeriod`,`lastWeightKgInPeriod`,`weightChangeKg`,`weightChangePercentage`,`lastWeightRecordDate`,`measurements`,`history`; first/last only known, not null→zero, not invented.
### Goals/adherence/trends/insights
`user_goals` read-only, active+effective, `version`, not `health_goals`; `NutritionGoalDto`, `weeklyWorkoutTarget`,`targetWeightKg`,`goalType`, progress not invented.
Adherence `daysWithMeals`,`daysWithWorkouts`,`activeDays`,`unrecordedDays`,`nutritionRegularity`,`sportRegularity`,`activeDayRegularity`,`sessionsCompleted`,`sessionsTarget`,`sportAdherence`,`nutritionAdherence`, consecutive days; absence is not zero; target adherence is null; denominator `periodDays`, not artificial.
Trends ordered inclusive, points `date/value/unit/dataAvailable/hasPartialNutritionData/source`, `trend`,`firstValue`,`lastValue`,`change`,`changePercentage`; null is not converted to zero.
Insights deterministic not ML/LLM/medical `type/title/description/value/unit/period/severity/dataAvailable/explanation`.
### Performance/errors
read-only transactions, no N+1 `@EntityGraph`,`@Fetch(SUBSELECT)`, no huge history, no artificial cache. `400`,`401`,`403`,`404` existing, `X-Request-Id`.
### Phase 6 Unified Health Dashboard
Angular `/dashboard`, `/workout-dashboard`, `features/health-dashboard`, `HealthDashboardService`, `HealthPeriod`,`HealthPeriodDto`,`HealthDataAvailabilityDto`,`HealthNutritionSummaryDto`,`HealthWorkoutSummaryDto`,`HealthBodyProgressDto`,`HealthGoalsSummaryDto`,`HealthAdherenceDto`,`HealthTrendsResponseDto`,`HealthInsightsResponseDto`. Consumes endpoints; no Angular business calculation.
### Phase 4 Angular Food Tracking
Angular `/nutrition/tracking`, `/nutrition/tracking/journal`, `/nutrition/tracking/history`, `/nutrition/tracking/goals`, `/nutrition/tracking/meals/:mealId`, `FoodTrackingComponent`, `FoodJournalComponent`, `MealDetailsComponent`, `MealFormComponent`, `MealEntryFormComponent`, `MealEntryListComponent`, `FoodSelectorComponent`, `FoodQuantityFormComponent`, `NutritionGoalsComponent`, `NutritionHistoryComponent`, `RecommendationConversionComponent`, `FoodTrackingService`, `MealLogService`, `FoodEntryService`, `NutritionGoalService`, `NutritionSummaryService`, `NutritionHistoryService`, `RecommendationConversionService`. `/nutrition`, `/nutrition/foods`, `/api` only, no direct FastAPI/DB, no Angular calc, no auto conversion. `@Version`/409 reload, no duplicate, `timezone`, `null`, snapshots.
