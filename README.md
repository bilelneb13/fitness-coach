# Fitness Coach

A personal fitness and diet coach for one household with two profiles. Meals, recipes and the
shopping list will be shared; weight and measurements are private to each person unless they
choose to share them.

Done so far: the Phase 0 foundation (sign-up and sign-in, the household with its two profiles,
body data logging with privacy rules, an installable web app, deployment and backups) and Phase 2,
training (see below). Food, progress and coaching come in the next phases.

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

## Training (Phase 2)

| Piece | Where |
| --- | --- |
| Exercise library, tagged by muscle, movement pattern and equipment (in code, reviewed like code) | `training/exercise/ExerciseCatalog.java` |
| Templates: upper/lower 4 days (default), full body 3 days, push/pull/legs | `training/program/ProgramTemplates.java` |
| Program import from pasted text, with name matching to the library | `ProgramTextParser`, `ExerciseNames` |
| Improvement proposals (weekly volume per muscle, push/pull balance, rep ranges, stalled lifts), accepted one at a time | `training/proposal/ProgramAnalyzer.java` |
| Double progression targets for the next session | `training/session/DoubleProgression.java` |
| Mobility warm-up and cardio finisher with minimum versions; never miss twice | `WarmupPlanner`, `NeverMissTwice` |
| Morning check-in: sleep hours and quality, steps, creatine and caffeine | `checkin/` |

All numbers (targets, volumes, streaks, the caffeine cutoff) are deterministic code with unit tests;
nothing here calls an AI. Programs, sessions and check-ins are private to their owner: a partner gets a
404 like an outsider. In a together session each person logs their own lifts; the warm-up and finisher
check-offs apply to both.

| Method and path | What it does |
| --- | --- |
| `GET /api/training/today` | Next day, open session, nudges, together invites, today's check-in |
| `GET/PUT /api/training/settings` | Usual time slot, bedtime, creatine and caffeine, step goal |
| `GET /api/exercises`, `POST /api/exercises` | The library plus household custom exercises; add one |
| `GET /api/exercises/{id}/alternatives`, `/history` | Swap suggestions; your history with estimated 1RM |
| `GET /api/program-templates`, `POST /api/programs/from-template/{key}` | Templates; start from one |
| `POST /api/programs/import/preview`, `POST /api/programs` | Read pasted text; save an imported program |
| `GET /api/programs/active`, `PUT /api/programs/{id}` | Your program; edit it (ids are kept, so history is too) |
| `GET /api/programs/{id}/proposals`, `POST .../proposals/refresh` | Pending proposals; check again |
| `POST /api/proposals/{id}/accept`, `/reject` | Apply one, or never see it again |
| `POST /api/sessions`, `GET /api/sessions?from=&to=`, `GET/DELETE /api/sessions/{id}` | Start, list, view, discard |
| `POST /api/sessions/{id}/sets`, `PUT/DELETE .../sets/{setId}` | Log or correct a set |
| `POST /api/sessions/{id}/swaps` | Swap a slot's exercise for this session, or for good |
| `PUT /api/sessions/{id}/blocks`, `/time-slot`, `POST .../together`, `.../finish` | Blocks, slot, together, finish |
| `GET/PUT /api/checkins/{date}` | Your check-in for a day |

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
