# Guide de déploiement VPS

## 1. Prérequis

- Docker >= 24 et Docker Compose v2.
- Un nom de domaine pointant vers le VPS, ports `80` et `443` ouverts.
- Les trois dépôts clonés **au même niveau** : `gym-tracker`, `coach_health_ml`, `coach-sante-deployment`.
- Aucun secret committé : `.env`, `certs/` et `backups/` sont ignorés par Git.

## 2. Configuration

```bash
cd coach-sante-deployment
cp .env.example .env
```

Variables obligatoires :

| Variable | Règle |
|---|---|
| `POSTGRES_DB` | Nom de la base, ex. `coach_sante` |
| `POSTGRES_USER` | Utilisateur PostgreSQL applicatif |
| `POSTGRES_PASSWORD` | Mot de passe long et aléatoire |
| `JWT_SECRET` | Au moins 32 caractères aléatoires |
| `DOMAIN` | Domaine public utilisé dans Nginx |
| `CORS_ALLOWED_ORIGINS` | URL publique exacte du frontend, ex. `https://coach.example.com` |

`SEED_DEMO_ENABLED=false` est appliqué par défaut en production : aucun compte démo n'est créé.

### Food Catalog / Open Food Facts

| Variable | Défaut | Rôle |
|---|---|---|
| `OPEN_FOOD_FACTS_ENABLED` | `true` | Activer le fournisseur externe ; le catalogue interne fonctionne sans lui |
| `OPEN_FOOD_FACTS_BASE_URL` | `https://world.openfoodfacts.org` | Base URL configurée, aucune URL arbitraire côté Angular |
| `OPEN_FOOD_FACTS_USER_AGENT` | `GymTracker/1.0 (Food Catalog)` | User-Agent requis |
| `OPEN_FOOD_FACTS_CONNECT_TIMEOUT_MS` | `2000` | Timeout connexion |
| `OPEN_FOOD_FACTS_READ_TIMEOUT_MS` | `5000` | Timeout lecture |
| `OPEN_FOOD_FACTS_MAX_RESULTS` | `20` | Taille maximale page externe |

Import ML admin `POST /api/foods/admin/import-ml`, `dryRun`, `page`, `size`; aucune reconstruction `ml`, `ALLOW_ML_REBUILD` indépendant.

## 3. Certificats TLS

Placer les fichiers obtenus via Let's Encrypt (ou fournis par l'infrastructure) :

```
certs/fullchain.pem
certs/privkey.pem
```

Le template `nginx/templates/default.conf.template` est rendu automatiquement par l'image Nginx officielle avec `${DOMAIN}`.

## 4. Démarrage

```bash
docker compose config
docker compose up -d --build
docker compose ps
```

Tous les conteneurs doivent passer en `healthy` (ou `running` pour `frontend`).

## 5. Vérifications

```bash
curl -fsS https://${DOMAIN}/actuator/health
curl -fsS -k https://localhost/actuator/health
docker compose exec backend curl -fsS http://nlp-service:8001/health
docker compose exec backend curl -fsS http://exercise-service:8002/health
docker compose exec backend curl -fsS http://nutrition-service:8003/health
docker compose exec backend curl -fsS http://lifestyle-service:8004/health
```

Les services IA ne doivent répondre **que depuis le réseau interne**.

Scénarios E2E complets sur la pile déployée :

```bash
E2E_EMAIL=user@example.com E2E_PASSWORD=... ./scripts/smoke-tests.sh
```

Le script enchaîne login JWT → profil → health IA → coach NLP→Exercise → nutrition → lifestyle → historique → notifications.

## 6. Sauvegardes

```bash
./scripts/backup-db.sh
./scripts/restore-db.sh backups/coach_sante-YYYYmmdd-HHMMSS.sql.gz
```

Exemple de cron quotidien (adapter le chemin absolu) :

```
0 2 * * * /chemin/coach-sante-deployment/scripts/backup-db.sh >> /var/log/coach-sante-backup.log 2>&1
```

Conserver les backups hors du dépôt et idéalement sur un stockage externe.

## 7. Exploitation

```bash
docker compose logs -f backend nginx
docker compose restart backend
docker compose pull && docker compose up -d --build
```

Le volume `postgres_data` conserve la base entre les redémarrages. Toute migration Flyway est appliquée au démarrage de `backend`, notamment **V6__hybrid_food_catalog.sql** et **V7__food_tracking.sql** (additives) ; ne jamais supprimer `postgres_data`, lancer `DROP`, ni `src/database.py build_database()` sur la base partagée.
