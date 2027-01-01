# Fitness Coach

A personal fitness and diet coach for one household with two profiles. Meals, recipes and the
shopping list will be shared; weight and measurements are private to each person unless they
choose to share them.

Done so far: the Phase 0 foundation (sign-up and sign-in, the household with its two profiles,
body data logging with privacy rules, an installable web app, deployment and backups), Phase 2,
training, Phase 3, food, and Phase 4, progress and coaching (see below). Motivation (push notifications,
couple dashboard) and the extra AI flows come next.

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
| Warm-up, stretching and cardio finisher with short versions; never miss twice | `routine/`, `CardioPlanner`, `NeverMissTwice` |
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

## Food (Phase 3)

The plan is the log: planned portions count as eaten, and each person only taps what changed.

| Piece | Where |
| --- | --- |
| Food table, values per 100 g from CIQUAL and USDA, tagged for food rules and shop aisle (in code) | `food/catalog/FoodCatalog.java` |
| Household custom foods from a package label (calories checked against the macros) | `CustomFood`, `POST /api/foods` |
| Pasted ingredient lines ("500 g chicken breast", "2 tbsp olive oil", "1 c.à.s huile d'olive") matched to foods | `RecipeTextParser`, `FoodNames` |
| Whole-pot macros from the ingredients | `RecipeMath`, `Unit` |
| Daily targets: Mifflin-St Jeor, activity factor, goal pace, calorie floors, protein 1.8–2.0 g/kg | `TargetCalculator` |
| Pot split per person from their targets; how much to cook; practical units (ladles) | `PortionSplitter` |
| Hard food rules (halal, no pork, vegetarian, allergies) and soft dislikes | `FoodRule`, `RuleChecker` |
| Meal timing around the training slot, whey top-up when protein falls short | `MealTiming`, `ProteinTopUp` |
| Rough estimates for meals out | `OutsideMeal` |
| Shopping list from the week's pots | `ShoppingList` |
| AI recipe ideas (Claude API) | `food/ai/SuggestionService.java` |

Every number is deterministic Java with unit tests. The AI only proposes recipes: it picks foods and grams
from a list that already leaves out everyone's hard-rule foods. Java checks each idea again, drops any that
break a rule or name an unknown food, and computes all calories and macros. Nothing is saved until someone
taps "Save". Without `ANTHROPIC_API_KEY` the suggest button answers 503 and everything else works.

Who sees what: recipes, the week plan, portions and the shopping list are shared by the household (either
person can log a change on the other's portion). Your targets, food settings, extras and day totals are
yours alone. A hard rule of anyone who eats a portion blocks planning that recipe for them.

A pot belongs to the week it feeds: a Sunday batch for Monday-to-Thursday lunches shows in that week's plan
and on that week's shopping list.

| Method and path | What it does |
| --- | --- |
| `GET /api/foods?q=`, `POST /api/foods` | Search the food table; add a custom food |
| `GET/PUT /api/food/profile` | Your food rules, dislikes, activity, goal pace, targets and the calculated suggestion |
| `PUT /api/food/targets`, `POST /api/food/targets/accept-suggested` | Type your targets, or save the calculated ones |
| `GET/POST /api/recipes`, `GET/PUT/DELETE /api/recipes/{id}` | Household recipes with computed macros and rule warnings |
| `POST /api/recipes/parse` | Preview pasted ingredient lines |
| `POST /api/recipes/suggest` | Three AI ideas, checked and computed in Java, not saved |
| `GET /api/food/week?date=` | The household's week |
| `POST /api/food/cooks/preview`, `POST /api/food/cooks` | Split a pot (batch or tonight), then save it |
| `PUT /api/food/cooks/{id}/units`, `DELETE /api/food/cooks/{id}` | Count the pot in ladles; remove it from the plan |
| `GET /api/food/day/{date}` | Your day: portions, extras, totals, timing tips, whey suggestion |
| `PUT /api/food/portions/{id}` | Declare a change: more, less, skipped, swapped, ate out |
| `POST /api/food/extras`, `DELETE /api/food/extras/{id}`, `POST /api/food/day/{date}/whey` | Things eaten on top of the plan |
| `GET /api/food/outside-meals` | Preset estimates for meals out |
| `GET /api/shopping?week=`, `PUT /api/shopping/checks`, `/api/shopping/extras` | The shared shopping list |

## Progress and coaching (Phase 4)

The coach never changes anything on its own: every change is a proposal you accept or decline with one tap.
All numbers are deterministic Java with unit tests; the AI only writes the weekly note around them.

| Piece | Where |
| --- | --- |
| Weight trend: smoothed line (10% a day, gap-aware), weekly rate from a line through 14 days of weigh-ins (needs 4) | `progress/WeightTrend.java` |
| Waist and hips: change over 4 weeks from a line through 5 weeks of entries | `MeasurementTrend` |
| Strength per main lift: best estimated 1RM per session (Epley, ≤12 reps), 4-week change, "best before the break" | `StrengthTrend`, `LiftReference` |
| Sleep: 7-night averages and poor nights (under 6 h or rated 1–2) | `SleepSummary` |
| Best training slot, compared against each lift's own trend so a comeback doesn't bias it | `SlotInsight` |
| On-track band per goal (fat loss pace, lean bulk +0.1–0.5%/week, recomp ±0.25%) | `GoalPace` |
| Sunday check-in decisions: calorie nudges of 100–150 kcal, no cut after 2 poor nights, under 80% meals on plan, within 2 weeks of a change, or at the calorie floor; recomp-to-lean-bulk review at 8 weeks or when a lift is back to its pre-break best | `coach/WeeklyReview.java` |
| Applying a calorie change: protein stays, carbs (then fat) absorb it, never below the floor | `CoachService.adjustTargets` |
| Weekly note: Claude writes 2–4 sentences in your tone from facts Java computed; a template without an API key | `CoachNoteWriter`, `ClaudeCoachWriter` |

The check-in reviews the current week on Sunday and the last full week (Monday to Sunday) on other days. A turned-down
proposal isn't repeated that week (the recomp review comes back after 4 weeks). Everything here is private to its owner:
there is no endpoint for someone else's progress or check-in.

| Method and path | What it does |
| --- | --- |
| `GET /api/progress?days=90` | Weight, waist and hips, main lifts, sleep and best slot (14 to 366 days) |
| `PUT /api/progress/lift-references/{exerciseId}` | Your best before the break for a lift (`{"e1rmKg": null}` clears it) |
| `GET /api/coach/checkin` | The week's check-in; brings its proposals up to date |
| `GET /api/coach/summary` | Pending proposals and whether the note is written, for the Today tab |
| `POST /api/coach/checkin/note` | Writes the week's note once (later calls return the same note) |
| `POST /api/coach/proposals/{id}/accept`, `/reject` | Apply a proposal, or decline it |

## Motivation and extra AI (Phase 5)

| Piece | Where |
| --- | --- |
| Web push with no third-party service: RFC 8291 encryption and RFC 8292 VAPID signing in plain JDK crypto, tested against the RFC's vector. The VAPID key pair is generated on first start and kept in `app_settings` unless you set it | `push/WebPushCrypto`, `Vapid`, `VapidKeys` |
| Which notification goes out when: at most 3 a day, never in quiet hours (they can wrap past midnight), a missed window is skipped rather than sent late; order of importance is Sunday check-in, never miss twice, morning plan, evening nudge (only when the check-in or creatine is missing). Ill or travelling: lighter morning text, no nudges | `push/NotificationPlanner.java` |
| Scheduler: every 5 minutes, per person in their time zone; a unique key per notification stops repeats | `NotificationScheduler`, `NotificationService` |
| Injury check: red flags (pain 7/10 or more, sharp pain, numbness, pain at rest, swelling after a fall, can't use it) mean "see a doctor or physio" and no workaround. Otherwise: swaps that don't load the area (machines first), 60% / 80% / normal over 3 weeks, the 3/10 pain rule | `life/InjuryTriage`, `BodyArea` |
| Illness: the neck check (cold above the neck and no fever means a light session is OK), one tap to eat at maintenance, usual targets come back when you're better. The weekly review proposes no calorie cut while you're ill or away | `life/IllnessPlan`, `LifeEventService` |
| Travel or a busy week: 2 short sessions, a no-gym or hotel-gym circuit, protein, steps | `life/TravelPlan` |
| Couple dashboard and wins feed: sessions, warm-ups, cardio, a shared session goal, new bests, full weeks and streaks. Completion only: no endpoint here touches body data | `household/Wins`, `DashboardService` |
| Meal estimate from words or a photo: Claude (fast model) picks foods from the table with grams, or typical dishes with portions; Java computes the calories | `food/ai/MealEstimateService` |
| Recipe from a link: schema.org JSON-LD first, Claude reads the page only when there is none. Fetches public addresses only (no private or local networks), at most 3 redirects and 2 MB | `food/ai/RecipeImportService`, `RecipeHtml` |

| Method and path | What it does |
| --- | --- |
| `GET /api/notifications/config` | VAPID public key, your device count and settings |
| `POST /api/notifications/subscriptions`, `/subscriptions/remove` | Add or remove this browser |
| `POST /api/notifications/test` | Sends a test to your devices (outside the daily cap) |
| `GET`, `PUT /api/notifications/settings` | On/off, quiet hours, morning and evening times |
| `GET /api/notifications/recent` | Your last 20 notifications |
| `GET /api/life-events/options`, `/active` | Questions, and what's going on now |
| `POST /api/life-events/preview`, `POST /api/life-events` | See the plan, then start it |
| `POST /api/life-events/{id}/maintenance`, `/end` | Eat at maintenance while ill; end it |
| `GET /api/household/dashboard` | The household's week and wins |
| `POST /api/food/estimate` | `{"text", "image" (base64 JPEG/PNG/WebP, 5 MB max), "mediaType"}` |
| `POST /api/recipes/import` | `{"url"}`: name, ingredients, steps, and the macro preview |

On iPhone, push only works once the app is added to the home screen (iOS 16.4 and later).

## Deploy to a VPS

1. A small EU VPS with Docker and the Compose plugin; point your domain's DNS at it.
2. Clone the repo to `/opt/coach`, then:
   ```bash
   cd /opt/coach/deploy
   cp .env.example .env    # set DOMAIN and POSTGRES_PASSWORD (ANTHROPIC_API_KEY for AI recipe ideas and weekly notes)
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
