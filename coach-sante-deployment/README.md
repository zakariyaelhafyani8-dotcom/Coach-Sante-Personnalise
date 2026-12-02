# coach-sante-deployment



## Arborescence attendue

Les trois dépôts doivent être frères sur la machine (VPS ou poste local) :

```
Coach_Sante_Personnalise/
├── gym-tracker/# Angular + Spring Boot (Dockerfiles inclus)
├── coach_health_ml/# 4 services FastAPI (Dockerfile inclus)
└── coach-sante-deployment/ # ce dépôt : Compose, Nginx, secrets, backups, guides
```

Les Dockerfiles vivent dans les dépôts applicatifs ; `docker-compose.yml` les référence comme contexte de build. Ce dépôt ne contient aucun secret.

## Démarrage rapide

```bash
cp .env.example .env
# éditer .env : POSTGRES_PASSWORD, JWT_SECRET (>= 32 caractères), DOMAIN, CORS_ALLOWED_ORIGINS
# placer les certificats TLS dans certs/fullchain.pem et certs/privkey.pem

docker compose config
docker compose up -d --build
```

## Services

| Service | Accès | Rôle |
|---|---|---|
| `nginx` | public `80` / `443` | Reverse proxy TLS, SPA Angular, `/api/**` |
| `frontend` | interne `frontend-net` | Fichiers statiques Angular servis par Nginx |
| `backend` | interne `backend-net`, `ai-net`, `db-net` | Spring Boot, JWT, Flyway, orchestration IA |
| `nlp-service` | interne `ai-net:8001` | NLP anglais → `ParsedRequest` |
| `exercise-service` | interne `ai-net:8002` | Recommandation d'exercices |
| `nutrition-service` | interne `ai-net:8003` | Recommandation nutritionnelle + catalogue ML `GET /foods`, consommé uniquement par Spring Boot |
| `lifestyle-service` | interne `ai-net:8004` | Analyse K-Means du mode de vie |
| `postgres` | interne `db-net:5432` | Base centrale, volume persistant |

PostgreSQL et les services IA ne publient **aucun port** sur l'hôte.
Food Catalog hybride via `/api/foods`, Open Food Facts optionnel `OPEN_FOOD_FACTS_*`, Flyway V6, `postgres_data` non supprimé. Food Tracking `/api/nutrition/meals`, `/api/nutrition/daily-summary`, `/api/nutrition/history`, `/api/nutrition/goals`, Flyway V7 `meal_logs` / `food_entries`. Unified Health Dashboard `/dashboard`, `/workout-dashboard`, `/api/health-dashboard`.

## Commandes utiles

```bash
docker compose ps
docker compose logs -f backend
./scripts/backup-db.sh
./scripts/restore-db.sh backups/coach_sante-YYYYmmdd-HHMMSS.sql.gz
E2E_EMAIL=user@example.com E2E_PASSWORD=... ./scripts/smoke-tests.sh
```

## Guides

- `DEPLOYMENT_GUIDE.md` — mise en production VPS, TLS, backups, monitoring.
- `INTEGRATION_GUIDE.md` — contrats JSON et communication Angular ↔ Spring ↔ IA ↔ PostgreSQL.
