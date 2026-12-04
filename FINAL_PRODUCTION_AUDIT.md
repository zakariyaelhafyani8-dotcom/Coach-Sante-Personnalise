# Final Production Audit — Coach Health

Date: 2026-12-04  
Repository: `/home/zakariyaelhafyani/Documents/Coach_Sante_Personnalise`  
Deployment: `coach-sante-deployment`  
Branch: `main` (working tree remains dirty; no audit changes committed)

## 1. Executive summary

The application is functional and the main user flows pass smoke tests. No critical P0 defect was found. One conditional P1 risk exists: the running deployment seeds demo data and starts with a known demo account while Nginx publishes ports `80` and `443` on all host interfaces. If this host is reachable from an untrusted network, that must be treated as P1 until ingress is restricted or demo mode is disabled.

Several P2 issues affect production hardening: an exercise IDOR, disabled-account JWT enforcement gap, long-lived JWT stored in `localStorage` without revocation, public Swagger/OpenAPI, weak static-header/rate-limit posture, self-signed TLS, validation gaps, and no automated/verified backups.

No secrets were found in logs, source control, or the report. `.env` permissions were tightened from `0644` to `0600` during the audit.

## 2. Scope and environment

- Frontend: Angular 21 standalone, Nginx static serving.
- Backend: Spring Boot 3.3.4, Java 17, Maven, JWT stateless security.
- Database: PostgreSQL 16, Flyway migrations, JPA `ddl-auto: validate`, `open-in-view: false`.
- AI: four FastAPI services on an internal Docker network.
- Edge: Nginx TLS 1.2/1.3 reverse proxy.
- Only Nginx publishes host ports. PostgreSQL and AI services remain internal.
- `db-net` and `ai-net` are internal Docker networks.

## 3. Verification results

### Build and tests

| Check | Result |
|---|---|
| Backend Maven tests (last run) | 66 tests, 0 failures, 0 errors |
| Frontend tests (after translation fixes) | 48 tests passed |
| Frontend production build | Passed |
| Initial frontend bundle | 324.09 kB raw / 87.38 kB transfer |
| Docker Compose config | Valid (`docker compose config --quiet`) |
| Nginx config syntax | Passed for edge and frontend containers |
| FastAPI tests | Not runnable in this environment |

FastAPI tests are blocked by missing local dependencies and containers without `pytest`; this is a quality-gate gap, not evidence of a runtime failure.

### Runtime smoke tests

| Endpoint | Result |
|---|---|
| Frontend `/` | 200 |
| `/api/auth/login` | 200 |
| `/actuator/health` | 200 |
| `/v3/api-docs` | 200 (cold 4.75 s, warm ~0.033 s) |
| Protected endpoint without token | 401 |
| Profile with token | 200 |
| Workouts with token | 200 |
| Programs with token | 200 |
| Nutrition plans with token | 200 |
| Notifications with token | 200 |
| History with token | 200 |
| Analytics with token | 200 |
| Health dashboard with token | 200 (~0.169 s) |
| AI health with token | 200 (~0.05 s warm) |
| Admin endpoint as demo user | 403 |
| Invalid login | 401 |

All containers were healthy except Nginx, which has no healthcheck. Backend, frontend, PostgreSQL, and all four AI containers reported healthy.

### Database and migrations

- Flyway migrations V1–V7 applied successfully.
- 30 public tables.
- Database size: 11 MB.
- No invalid indexes.
- Host disk: 81 GB available, 66% used.
- PostgreSQL is not exposed on a host port.

### Logs

- 17,519 log lines reviewed.
- No bearer tokens, JWT values, authorization headers, or secret values found.
- One non-secret Spring Security password-provider warning.
- Two email matches, both expected demo-data references.
- Historical exceptions correspond to prior probes/shutdowns, not current application failures.
- No current application exception pattern found.

### Translation and branding

- Frontend and backend source scans found no remaining French UI/fallback strings outside test fixtures.
- Production bundle contains no detected French UI phrases.
- HTML language is `en`; page title is English.
- Nine remaining French fallback strings were fixed in four frontend components during this audit.
- FastAPI OpenAPI titles still contain the older brand name; not user-facing UI, tracked as P3.

### Security checks completed

- No native SQL queries or string-concatenated SQL found.
- No `innerHTML`, `eval`, or `bypassSecurityTrust` usage found.
- Angular templates rely on default escaping.
- CORS uses explicit localhost origins, not a wildcard.
- Admin routes require `ROLE_ADMIN`.
- Actuator exposes only `health` and `info`; only `/actuator/health` is public.
- No secrets detected in Git-tracked files or logs.
- Only `.env.example` is tracked for environment configuration.

## 4. Findings

### P0 — None

No critical, immediately exploitable defect with broad impact was confirmed.

### P1 — Demo mode and known credentials are enabled in the running deployment

Evidence:

- `coach-sante-deployment/.env` has `SEED_DEMO_ENABLED=true`.
- `application.yml:56` defaults `app.seed.demo-enabled` to `true`.
- `DataInitializer` creates the demo user with a hardcoded password (`DataInitializer.java:197-198`).
- The login UI contains a hardcoded demo-login action (`login.component.ts:257-260`).
- Nginx publishes `0.0.0.0:80` and `0.0.0.0:443`; host firewall state was not verified.

Impact:

- Anyone with network reachability can authenticate as the demo user and view that account's seeded health, nutrition, workout, and chat data.
- The demo account has only user privileges, not admin.
- If the deployment is intentionally local-only or firewalled, this can be downgraded to P2.

Recommended action:

- Set `SEED_DEMO_ENABLED=false` for production and remove or disable the demo-login UI.
- If a demo account is required, isolate it, rotate its password, and restrict ingress to trusted networks.
- Confirm host firewall rules before exposing this deployment.

### P2 — Custom exercise IDOR

Evidence:

- `ExerciseController.java:42-44` calls `exerciseService.getExerciseById(id)` without the authenticated principal.
- `ExerciseService.java:42` returns the exercise without owner/custom-owner checks.
- `ExerciseService.getAccessibleExercise(...)` exists but is not used on this path.
- `WorkoutService` and `WorkoutPlanService` also use the exercise repository directly when resolving exercise IDs, so cross-user custom exercise references may be possible there too.

Impact:

- Any authenticated user who knows or guesses a custom exercise ID can read another user's custom exercise details.
- Owner PII is not exposed in the exercise DTO, limiting impact.

Recommended action:

- Pass the authenticated user into the controller/service and use `getAccessibleExercise(...)`.
- Apply the same accessible-exercise check in workout and plan creation paths.

### P2 — Disabled accounts remain authenticated through existing JWTs

Evidence:

- `AuthTokenFilter.java:37-49` validates the JWT, loads current user details, and sets authentication without checking `isEnabled()`.
- `UserDetailsImpl` exposes `isEnabled()`, but the filter does not call it.
- `UserDetailsServiceImpl` loads users regardless of enabled state.

Impact:

- Disabling an account does not invalidate an already-issued token.
- With a 7-day token lifetime, a disabled user can continue accessing the API until expiry.

Recommended action:

- Reject authentication in `AuthTokenFilter` when `!userDetails.isEnabled()`.
- Add token revocation or a server-side session/version check if immediate logout is required.

### P2 — JWT stored in `localStorage` with long lifetime and no revocation

Evidence:

- `auth.service.ts:15,22,54` stores the token under `gym_auth_token`.
- `application.yml:52` sets default expiration to `604800000` ms (7 days).
- Logout removes local storage only.
- No refresh-token rotation, blacklist, or server-side revocation was found.

Impact:

- Any XSS or local device compromise exposes a long-lived bearer token.
- A stolen token cannot be revoked before expiry.
- No XSS vector was found in the current frontend, but CSP is also absent.

Recommended action:

- Prefer secure, `HttpOnly`, `SameSite` cookies or add a revocation mechanism.
- Reduce token lifetime and add refresh rotation.
- Add a restrictive CSP.

### P2 — Swagger/OpenAPI is publicly accessible

Evidence:

- `SecurityConfig.java:70-72` permits `/v3/api-docs/**`, `/swagger-ui/**`, and `/swagger-ui.html`.
- Nginx exposes the Swagger path.
- `/v3/api-docs` returned 200 without authentication.

Impact:

- Full API schema, endpoint names, and request models are publicly discoverable.
- No data is directly exposed, but this increases attack-surface discovery.

Recommended action:

- Disable Springdoc in production or require authentication/network restriction for docs.

### P2 — Missing static security headers and rate limiting

Evidence:

- Nginx edge responses for `/` include only `Server: nginx/1.27.5`.
- Spring API responses include `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, and cache headers, but static frontend responses do not.
- No HSTS, CSP, Referrer-Policy, or Permissions-Policy in the Nginx template.
- No `limit_req` in Nginx.
- No login rate limiting or account lockout found in backend authentication.
- `server_tokens` is not disabled.

Impact:

- Static responses lack defensive browser headers.
- Login and registration are open to brute-force/credential-stuffing attempts.
- Nginx version is disclosed.

Recommended action:

- Add security headers to Nginx; enable HSTS only after replacing the self-signed certificate.
- Add request-rate limiting for auth, import, and AI endpoints.
- Add login throttling and account lockout.
- Set `server_tokens off`.

### P2 — Self-signed localhost certificate

Evidence:

- Certificate subject/issuer is `CN=localhost`.
- SAN: `DNS:localhost`, `IP:127.0.0.1`.
- Valid from 2026-12-01 to 2029-03-05.
- HTTP port 80 redirects to HTTPS.

Impact:

- Remote clients will see certificate warnings.
- Certificate is not suitable for a real production domain.
- No HSTS can be safely enabled until a trusted certificate is deployed.

Recommended action:

- Obtain a trusted certificate for the production domain.
- Then enable HSTS and verify redirect behavior for all hostnames.

### P2 — Validation gaps

Evidence:

- `UserController.java:26-28` accepts `UserProfileDto` without `@Valid`.
- `ProfileController.java:44-45` accepts `HealthProfileDto` without `@Valid`.
- `UserProfileDto` and `HealthProfileDto` have no validation constraints.
- `ProgramController.java:39-52` accepts `ProgramEditRequest` without `@Valid` for preview/apply.
- Registration validates email/password/full-name but not numeric/profile fields.
- Password policy is only minimum 6 characters.

Impact:

- Invalid values such as negative or unrealistic health metrics can reach business logic and persistence.
- Oversized strings and malformed edit requests are not rejected early.
- Weak passwords are accepted.

Recommended action:

- Add `@Valid` to controller request bodies.
- Add `@Min`, `@Max`, `@Positive`, `@Size`, and enum/pattern constraints to DTOs.
- Add a stronger password policy and normalized error responses.

### P2 — Backups are not automated or verified

Evidence:

- `backup-db.sh` and `restore-db.sh` exist and use `pg_dump`/`psql`.
- `backups/` is empty.
- No cron job or systemd timer was found.
- No retention, encryption, checksum, or restore-drill evidence.
- Restore script does not use `ON_ERROR_STOP=1`.

Impact:

- No recoverable backup currently exists.
- A restore could partially fail without failing the command.
- No disaster-recovery evidence.

Recommended action:

- Schedule encrypted backups outside the host.
- Add retention, checksums, monitoring, and restore drills.
- Add `ON_ERROR_STOP=1` to restore.
- Document and test recovery objectives.

### P2 — FastAPI test suite cannot run in this environment

Evidence:

- Local runs failed on missing FastAPI/import paths.
- Containers do not include `pytest`.

Impact:

- ML service regressions are not covered by an executable automated test gate here.
- Current health checks only verify process startup.

Recommended action:

- Add a test stage to the ML image or CI with the required dependencies.
- Add contract tests for each FastAPI service.

### Resolved during this audit

- `.env` permissions were `0644`; changed to `0600`.
- `privkey.pem` is `0600`; `fullchain.pem` is `0644`.
- Nine French fallback strings were translated in `login`, `food-catalog`, `food-selector`, and `meal-entry-form`.
- Frontend was rebuilt and redeployed; the live bundle is now `main-UPY2YN6H.js`.
- No changes were committed.

### P3 — Lower-risk hardening and hygiene

- `HealthNutritionAggregationService.java:58-60` resolves the active nutrition goal inside the per-day loop; likely N+1. Measured endpoint latency is acceptable (~0.169 s).
- `GlobalExceptionHandler` has no generic `Exception` handler; unhandled errors fall back to Spring defaults.
- AI `common.py` returns the exception type name in 500 responses; low-impact information disclosure.
- No JPA `@Version` fields were found; concurrent updates are last-write-wins. The exception handler has optimistic-lock support but entities do not use it.
- Password policy is minimum 6 characters with no complexity or breached-password checks.
- AI services have no service-to-service authentication. This is acceptable only while `ai-net` remains internal and no AI host port is published.
- AI images run as root; models/datasets are mounted read-only.
- Each AI image is ~1.54 GB; runtime requirements include Jupyter/notebook tooling.
- No Docker resource limits, logging rotation, read-only root filesystems, capability drops, or `no-new-privileges`.
- Nginx has no healthcheck.
- Image/tag drift: live frontend files were copied into the running container via `docker cp`; AI containers show SHA image IDs despite tags.
- `SEED_DEMO_ENABLED` defaults to `true` in application configuration; Compose defaults it to `false`, but the deployed `.env` sets it to `true`.
- Flyway `baseline-on-migrate: true` can hide schema-history problems if history is lost.
- `server_tokens` remains on; Nginx version is disclosed.
- FastAPI OpenAPI titles still contain the previous brand name.
- `DemoDataSeeder.java` is currently untracked but is part of the running demo-data behavior.
- Untracked audit/project documents exist in the repository root.
- Stale tracked artifacts (`text.txt`, `compose_err.txt`) remain.
- No CI pipeline, dependency scanning, image scanning, load testing, or restore testing was observed.
- Frontend has no lint script; Prettier is available.

## 5. Positive controls confirmed

- Only Nginx exposes host ports; PostgreSQL and AI services are internal.
- `db-net` and `ai-net` are internal networks.
- Backend runs as non-root `appuser` (uid 10001).
- Backend uses JWT stateless security and BCrypt password hashing.
- Admin endpoints require `ROLE_ADMIN`; demo user received 403.
- Actuator exposes only `health` and `info`.
- CORS uses an explicit origin list, not a wildcard.
- JPA uses `open-in-view: false` and `ddl-auto: validate`.
- No native SQL or concatenated SQL was found.
- No `innerHTML`, `eval`, or security-bypass APIs were found in the frontend.
- No secrets or tokens were found in logs.
- TLS 1.2/1.3 is configured; HTTP redirects to HTTPS.
- AI model/dataset mounts are read-only.
- AI services use healthchecks and fail fast on model-load failure.
- Frontend production build uses output hashing and stays within configured budgets.

## 6. Recommended remediation order

1. Disable demo seeding and the hardcoded demo-login path, or restrict ingress to trusted networks.
2. Fix custom-exercise IDOR and enforce `isEnabled()` in JWT authentication.
3. Reduce JWT lifetime and add revocation or move to secure cookies.
4. Add Nginx security headers, rate limiting, login throttling, and `server_tokens off`.
5. Replace the self-signed certificate with a trusted certificate; then enable HSTS.
6. Disable or protect Swagger/OpenAPI.
7. Add `@Valid` and DTO constraints; strengthen password policy.
8. Implement automated encrypted backups, retention, monitoring, and a restore drill.
9. Run FastAPI tests in CI and add auth/authorization contract tests.
10. Harden ML and Compose: non-root AI users, slimmer images, resource limits, log rotation, and container security options.
11. Rebuild and redeploy the frontend image instead of using `docker cp`.
12. Commit the demo seeder only if it is intentionally part of the product; otherwise remove it.

## 7. Limitations

This audit did not include:

- A full penetration test or fuzzing campaign.
- Load, soak, or concurrency testing.
- Container image CVE scanning or dependency vulnerability scanning.
- Host firewall/iptables verification.
- A database restore drill.
- Exhaustive review of every FastAPI request model; NLP validation was reviewed, other services were only partially reviewed.
- A committed clean-room build from Git. The working tree is dirty and contains an untracked seeder.

## 8. Audit changes and repository state

Files changed during this audit:

- `login.component.ts`
- `food-catalog.component.ts`
- `food-selector.component.ts`
- `meal-entry-form.component.ts`
- `coach-sante-deployment/.env` permissions only (`0644` → `0600`)

No commit was created. The working tree still contains the pre-existing translation, UI, backend, and documentation changes.
