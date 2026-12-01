# PROJECT_AUDIT.md — État courant des projets (Phase 9)

**Date :** 2026-11-28  
**Racine :** `/home/zakariyaelhafyani/Documents/Coach_Sante_Personnalise`

## 1. Dépôts et périmètre

Trois dépôts Git indépendants (branche `main`, aucun commit créé automatiquement) :

| Dépôt | Contenu |
|---|---|
| `gym-tracker/` | Angular 21 + Spring Boot 3.3.4, Dockerfiles, scripts de démarrage |
| `coach_health_ml/` | 4 services FastAPI, modèles préentraînés, datasets, notebooks, Dockerfile |
| `coach-sante-deployment/` | Compose, Nginx/TLS, variables d'environnement, backups, guides, scripts E2E |

Décisions validées : **Angular uniquement** (aucun Flutter), **4 microservices FastAPI**, NLP **anglais uniquement**, PostgreSQL centrale + schéma `ml` isolé, Nginx seul exposé publiquement.

## 2. État d'avancement

### Backend `gym-tracker/backend`
- Java 17, Spring Boot 3.3.4, Maven, Spring Web/JPA/Security/Validation/Actuator, PostgreSQL + Flyway, JJWT 0.12.5, springdoc 2.6.0.
- `application.yml` : PostgreSQL par défaut, `ddl-auto: validate`, Flyway activé, timeouts/retries IA configurés.
- Sécurité : `JWT_SECRET` et `SPRING_DATASOURCE_PASSWORD` obligatoires, secret sans fallback en clair, validation au démarrage (`DatabaseStartupValidator`, `JwtUtils`), rôles `ROLE_USER`/`ROLE_ADMIN` en base, CORS restreint via `CORS_ALLOWED_ORIGINS`.
- Modules : auth, user, profile, goals, exercises, workouts, workout-plans, nutrition, lifestyle, progress, history, ai, notifications, admin.
- Tests : `./mvnw -q test` → **11/11 OK** (dont RBAC, isolation utilisateur, orchestration IA mocked, erreurs 503).

### Frontend `gym-tracker/frontend`
- Angular 21 standalone, Chart.js, `authGuard`, `authInterceptor` (JWT Bearer).
- Écrans : login, register, dashboard, analytics, workouts, exercises, profile, coach, nutrition, lifestyle, workout-plans, progress, history, settings.
- Toutes les routes métier sont lazy-loadées et protégées ; badge de notifications dans la navbar.
- Tests : `npm test -- --watch=false` → **8/8 OK** (Vitest : services AI, notifications, workout-plans, routes).
- Build : `npm run build` → **OK**, initial **293,93 kB** (sous le budget 500 kB), aucun warning.

### Services IA `coach_health_ml`
- 4 entrypoints officiels (`services/README.md`) : `services.nlp_service:app` (8001), `services.exercise_service:app` (8002), `services.nutrition_service:app` (8003), `services.lifestyle_service:app` (8004).
- Chargement `lifespan`, `GET /health`, contrats JSON rétrocompatibles avec `profile` dynamique et exclusions.
- Modèles conservés sans réentraînement : bundle 1466 exercices, NLP intent + spaCy NER, nutrition 360 aliments, lifestyle K-Means 12 clusters.
- `src/database.py` : tables dans le schéma `ml`, `ML_SCHEMA != public`, reconstruction refusée sauf `ALLOW_ML_REBUILD=true`.
- Tests : racine **32/32 OK**, NLP **51 tests (44 OK, 7 skippés sans `DATABASE_URL`)**.

### Déploiement `coach-sante-deployment`
- `docker-compose.yml` : nginx public, frontend statique, backend, 4 IA, PostgreSQL en réseaux privés, healthchecks, volume persistant.
- Nginx template TLS avec `${DOMAIN}`, proxy `/api/**`, Swagger et SPA fallback.
- `.env.example` sans secret, certificats et backups ignorés par Git.
- Scripts : `backup-db.sh`, `restore-db.sh`, `smoke-tests.sh` (scénarios E2E sur pile déployée).
- Validation : `docker compose config` → **OK**. `nginx -t` non exécutable localement (démon Docker absent) ; à valider sur VPS.

## 3. Tests de référence

```bash
cd gym-tracker/backend && ./mvnw -q test
cd gym-tracker/frontend && npm test -- --watch=false && npm run build
cd coach_health_ml && .venv/bin/python -m unittest discover -s tests -v
cd coach_health_ml/nlp_request_model && ../.venv/bin/python -m unittest discover -s tests -v
cd coach-sante-deployment && docker compose config
```

## 4. Écarts restants

1. **E2E réel non exécuté** : nécessite une pile déployée ; le harnais `scripts/smoke-tests.sh` est prêt mais demande `E2E_EMAIL`/`E2E_PASSWORD` et un domaine accessible.
2. **Déploiement VPS non effectué** : certificats Let's Encrypt, DNS, ouverture des ports 80/443, monitoring et cron de backup à configurer sur la machine cible.
3. **NLP anglais uniquement** : documenté et validé ; une traduction FR→EN resterait une évolution future.
4. **Legacy FastAPI conservé** (`src/api.py`, `nlp_request_model/api/nlp_api.py`) : non exposé en production, conservé comme référence.
5. **Skippés NLP** : 7 tests `DATABASE_URL` nécessitent un PostgreSQL avec le schéma `ml` initialisé pour être activés.

## 5. Réutilisation intacte

- `gym-tracker` : auth JWT, profil/IMC, bibliothèque d'exercices, journal de séances, analytique 1RM/PR, design system Angular.
- `coach_health_ml` : `ExerciseRecommender`, pipeline NLP + `ParsedRequest`, `NutritionRecommender`, `LifestyleAnalyzer`, modèles et datasets.
- Aucun modèle réentraîné, aucune suppression de fonctionnalité d'entraînement, aucun contrat JSON cassé, aucune donnée fictive ajoutée, aucun secret commité.
