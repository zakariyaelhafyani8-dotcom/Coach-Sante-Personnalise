# coach_health_ml — Services IA préentraînés

Ce dépôt contient les modèles, datasets, notebooks et services FastAPI de la plateforme **Coach Santé Personnalisé**. Les modèles ne sont pas réentraînés lors de l'intégration.

## Services officiels

Les quatre points d'entrée à utiliser sont :

| Service | Module ASGI | Port | Détail |
|---|---|---|---|
| NLP | `services.nlp_service:app` | 8001 | `services/README.md` |
| Exercices | `services.exercise_service:app` | 8002 | `services/README.md` |
| Nutrition | `services.nutrition_service:app` | 8003 | `services/README.md` |
| Mode de vie | `services.lifestyle_service:app` | 8004 | `services/README.md` |

Ils chargent leurs ressources au démarrage via `lifespan` et exposent `GET /health`.

`src/api.py` et `nlp_request_model/api/nlp_api.py` restent présents comme références historiques / outils de développement ; ils ne doivent pas être exposés dans le déploiement.

## Lancement local

```bash
.venv/bin/uvicorn services.nlp_service:app --host 0.0.0.0 --port 8001
.venv/bin/uvicorn services.exercise_service:app --host 0.0.0.0 --port 8002
.venv/bin/uvicorn services.nutrition_service:app --host 0.0.0.0 --port 8003
.venv/bin/uvicorn services.lifestyle_service:app --host 0.0.0.0 --port 8004
```

## PostgreSQL et isolation

`DATABASE_URL` est optionnel : sans lui, les services lisent les CSV et les artefacts locaux. Avec lui, les catalogues sont lus depuis le schéma dédié `ml`.

- `ML_SCHEMA` (défaut `ml`) ne peut jamais valoir `public`.
- `src.database.build_database()` refuse toute reconstruction sauf si `ALLOW_ML_REBUILD=true` est explicitement fourni.
- Le schéma `public` de la base centrale reste géré exclusivement par Flyway et Spring Boot.

```bash
DATABASE_URL=postgresql://user:password@localhost:5432/coach_sante \
ALLOW_ML_REBUILD=true \
.venv/bin/python -m src.migrate_database
```

## Tests

```bash
.venv/bin/python -m unittest discover -s tests -v
cd nlp_request_model && ../.venv/bin/python -m unittest discover -s tests -v
```
