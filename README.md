# Fitness Coach

A personal fitness and diet coach for one household with two profiles. Meals, recipes and the
shopping list will be shared; weight and measurements are private to each person unless they
choose to share them.

This is the Phase 0 foundation: sign-up and sign-in, the household with its two profiles,
body data logging with privacy rules, an installable web app, deployment and backups.
Training, food, progress and coaching come in the next phases.

## Layout

| Folder | What it is |
| --- | --- |
| `backend/` | Spring Boot 4 on Java 25, Spring Security (session cookie + CSRF), JPA, Flyway, PostgreSQL |
| `frontend/` | React 19 + Vite + TypeScript, installable as a PWA |
| `deploy/` | Docker Compose for one VPS (Caddy, app, Postgres), Caddyfile, backup and restore scripts |
| `.github/workflows/` | CI: backend tests against Postgres, frontend typecheck/tests/build, image builds |

## Run locally

You need Java 25, Node 22+ and a PostgreSQL you can reach (16 or newer).

```bash
# Database (once)
createuser coach --pwprompt     # password: coach
createdb coach --owner coach

# Backend on :8080 (override with DB_URL, DB_USER, DB_PASSWORD)
cd backend && ./mvnw spring-boot:run

# Frontend on :5173, proxies /api to :8080
cd frontend && npm install && npm run dev
```

Tests: `cd backend && ./mvnw verify` (uses the same local database and empties it) and
`cd frontend && npm test`.

## Privacy model

Body data (weight, waist, hips) is read and written only through `BodyDataService`, which asks
`BodyDataAccessPolicy`:

- you always see and edit your own data;
- your household partner sees a category (weight, or measurements) only if you share it, and can never edit it;
- anyone outside the household gets a 404, the same answer as for a person who doesn't exist.

Sharing is off by default. The rules are covered by `BodyDataAccessPolicyTest` (unit) and
`BodyDataPrivacyApiTest` (through the HTTP API with a real database).

## API (Phase 0)

| Method and path | What it does |
| --- | --- |
| `GET /api/auth/csrf` | Sets the `XSRF-TOKEN` cookie. Send it back as `X-XSRF-TOKEN` on writes |
| `POST /api/auth/register` | Create an account. No invite code creates a household; with one, joins it |
| `POST /api/auth/login`, `POST /api/auth/logout` | Session cookie sign-in and sign-out |
| `GET /api/me`, `GET/PUT /api/profile` | Your profile, goal, coach tone and sharing settings |
| `GET /api/household`, `POST /api/household/invite-code` | Members and invite code; make a new code |
| `PUT/DELETE /api/body-entries/{date}` | Log or remove your own entry for a day |
| `GET /api/members/{id}/body-entries?from=&to=` | Someone's entries, as far as you may see them |

## Deploy to a VPS

1. A small EU VPS with Docker and the Compose plugin; point your domain's DNS at it.
2. Clone the repo to `/opt/coach`, then:
   ```bash
   cd /opt/coach/deploy
   cp .env.example .env    # set DOMAIN and POSTGRES_PASSWORD
   docker compose up -d --build
   ```
   Caddy gets the HTTPS certificate on its own.
3. Open the site on your phone, create the household, and share the invite code with your partner.
   On the phone, "Add to Home Screen" installs it as an app.
4. Once both of you have signed up, set `COACH_ALLOW_NEW_HOUSEHOLDS=false` in `.env` and run
   `docker compose up -d` so nobody else can create an account.
5. Nightly backups: `crontab -e` and add
   ```
   15 3 * * * /opt/coach/deploy/backup.sh >> /var/log/coach-backup.log 2>&1
   ```
   Dumps go to `deploy/backups/`, kept 14 days. Copy them off the VPS too (see the end of `backup.sh`).
   Restore with `./restore.sh backups/<file>.dump`.

To update: `git pull && docker compose up -d --build`. Sessions live in memory for now,
so a restart signs everyone out once.
