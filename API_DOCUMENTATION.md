# API_DOCUMENTATION.md — Documentation des API REST (Phase 9)

**Passerelle API :** Spring Boot (`http://localhost:8080`, ou via Nginx HTTPS `/api/**`)  
**Swagger UI :** `/swagger-ui.html`  
**Spécification OpenAPI :** `/v3/api-docs`  
**Authentification :** JWT Bearer (`Authorization: Bearer <token>`)  
**Configuration requise :** `JWT_SECRET` (>= 32 bytes), `SPRING_DATASOURCE_PASSWORD`, `CORS_ALLOWED_ORIGINS` ; les URL IA internes sont documentées dans `coach-sante-deployment/INTEGRATION_GUIDE.md`.

---

## 1. Authentification (`/api/auth`) — Public

| Méthode | Endpoint | Description | Corps / Paramètres |
|---|---|---|---|
| `POST` | `/api/auth/register` | Inscription + création `HealthProfile` + attribution `ROLE_USER` | `email`, `password` (≥6), `fullName`, métriques optionnelles (`age`, `gender`, `heightCm`, `weightKg`, `targetWeightKg`, `fitnessGoal`, `experienceLevel`) |
| `POST` | `/api/auth/login` | Connexion et obtention du JWT | `email`, `password` → `token`, `type`, `id`, `email`, `fullName`, `roles[]` |

---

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

---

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

---

## 4. Coach IA & Recommandations (`/api/ai/**`) — Passages vers les 4 FastAPI

| Méthode | Endpoint | Flux interne |
|---|---|---|
| `POST` | `/api/ai/coach` | `{"message": "...", "topN": 5, "lambda": 0.7}` (EN) → **NLP Service** (`/nlp/parse`) → **Exercise Service** (`/recommendations` avec profil dynamique + exclusions) → persiste `chat_messages` & `recommendation_history` |
| `GET` | `/api/ai/chat` | Historique des échanges Coach IA |
| `POST` | `/api/ai/exercises/recommend` | `{"request": "...", "topN": 5, "lambda": 0.7, "excludedEquipment": [], "excludedMuscles": []}` → **Exercise Service** |
| `POST` | `/api/ai/nutrition/recommend` | `{"goal": "weight_loss|maintenance|muscle_gain", "diet": "none|vegetarian|vegan|halal|gluten_free", "topN": 5, "excludedCategories": []}` → **Nutrition Service** |
| `POST` | `/api/ai/lifestyle/analyze` | `{"age", "sleepDuration", "qualityOfSleep", "physicalActivityLevel", "stressLevel", "heartRate", "dailySteps"}` → **Lifestyle Service** → sauvegarde `lifestyle_records`, `sleep_records`, `daily_activity`, et `notifications` si risques |
| `GET` | `/api/ai/health` | Probe `/health` des 4 services FastAPI |

---

## 5. Nutrition, Mode de Vie, Progression, Historique & Notifications

| Méthode | Endpoint | Description |
|---|---|---|
| `GET` | `/api/nutrition/foods?category=&search=` | Catalogue alimentaire local |
| `GET` / `POST` / `DELETE` | `/api/nutrition/plans` (`/{id}`) | Gestion des plans nutritionnels sauvegardés |
| `GET` | `/api/lifestyle/records` | Historique des analyses K-Means |
| `GET` / `POST` | `/api/lifestyle/sleep` | Suivi du sommeil |
| `GET` / `POST` | `/api/lifestyle/activity` | Suivi de l'activité quotidienne |
| `GET` | `/api/analytics?period=WEEK|MONTH|3MONTHS|YEAR|ALL&muscleGroup=` | Courbes 1RM Epley, volume, PRs |
| `GET` / `POST` / `DELETE` | `/api/progress` (`/{id}`) | Suivi du poids et mensurations |
| `GET` | `/api/history` | Timeline unifiée (séances + IA + lifestyle + progrès) |
| `GET` | `/api/notifications` | Liste des notifications utilisateur |
| `PATCH` | `/api/notifications/{id}/read` | Marquer une notification comme lue |
