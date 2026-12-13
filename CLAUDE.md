# Austin Transit Reliability Tracker

## What this is
A full-stack web app that measures how reliable Austin's CapMetro buses and trains actually are. CapMetro publishes real-time vehicle data but only shows the *present*. This app polls those feeds continuously, stores the history, and compares actual arrivals to the published schedule. That produces reliability stats CapMetro doesn't publish openly: on-time performance by route, stop, time of day, and day of week, plus bus bunching and service gaps.

This is a portfolio project. I (Lucas) am an entry-level software engineer. Code quality, tests, documentation, and clear design decisions matter as much as features, because recruiters and interviewers will read this repo.

## Goals
- Answer questions riders care about: "How late is Route 7 on weekday evenings?" "Which stops have the worst reliability?" "When should I really leave?"
- Show production-style engineering: scheduled data ingestion, a clean domain model, REST API, tested code, CI/CD, containerized deployment on AWS.
- Stay small enough to ship an MVP in 3–4 weeks.

## Status
MVP step 1 (backend and frontend skeletons, local database, Flyway, CI) is done. Next up: MVP step 2, the real-time poller. Decide raw snapshot storage and the poll interval first (see Open decisions).

## Commands
Prerequisites: JDK 25, Node 24 (run `nvm use` in `frontend/`), and Docker running.

| Task | Command |
|---|---|
| Run the backend (Spring Boot starts the compose database) | `cd backend && ./mvnw spring-boot:run` |
| Backend build, all tests, and format check | `cd backend && ./mvnw verify` |
| Run one backend test class | `cd backend && ./mvnw test -Dtest=ClassName` |
| Format Java | `cd backend && ./mvnw spotless:apply` |
| Frontend dev server (http://localhost:4200) | `cd frontend && npm start` |
| Frontend tests, run once | `cd frontend && npm test -- --watch=false` |
| Frontend lint / format | `cd frontend && npm run lint` / `npm run format` |
| Frontend production build | `cd frontend && npm run build` |

CI (`.github/workflows/ci.yml`) runs `mvnw verify`, plus the frontend's format check, lint, tests, and build, on every PR and every push to `main`.

## Data sources (all public, no API key)
| Feed | Format | URL | Refresh |
|---|---|---|---|
| GTFS static (routes, stops, trips, stop_times, shapes, calendar_dates) | ZIP of CSVs | https://data.texas.gov/download/r4v4-vz24/application%2Fzip | Changes with service updates (~quarterly) |
| GTFS-RT Vehicle Positions | Protobuf | https://data.texas.gov/download/eiei-9rpf/application%2Foctet-stream | ~15 s |
| GTFS-RT Vehicle Positions | JSON | https://data.texas.gov/download/cuc7-ywmd/text%2Fplain | ~15 s. Same data as the Protobuf feed; optional, handy for eyeballing |
| GTFS-RT Trip Updates | Protobuf | https://data.texas.gov/download/rmk2-acnw/application%2Foctet-stream | ~15 s |
| GTFS-RT Service Alerts | Protobuf | https://data.texas.gov/download/nusn-7fcn/application%2Foctet-stream | **Broken:** redirected to `data.texas.gov/login` on 2026-10-24. Not needed for MVP |

Verify these URLs before relying on them; they may change. Last checked 2026-12-13: the static ZIP, both Vehicle Positions feeds, and Trip Updates returned 200, and Service Alerts still redirected to the login page.

**How the URLs behave** (checked 2026-12-13):
- Every `download` URL answers with a redirect. The real-time feeds redirect to a signed S3 URL that expires after 5 minutes. The poller's HTTP client must follow redirects (`java.net.http.HttpClient` doesn't by default; cover this in a test), and must not cache the redirect target.
- The static ZIP is ~33 MB. Its `ETag` was the file's blob ID, which changes when a new file is published, so check it before downloading again.
- The static dataset was last modified on 2026-11-11, after the `261007_1345` version noted below, so expect a newer `feed_version`.

Optional later: City of Austin open data (data.austintexas.gov) and the ATP Project Connect GIS portal for light rail layers.

**What the feeds actually contain** (checked 2026-10-24):
- The static feed has **no `calendar.txt`**; service is defined entirely by `calendar_dates.txt`. `feed_info.txt` has `feed_version` (e.g. `261007_1345`) plus `feed_start_date` / `feed_end_date`.
- `stop_times.txt` has ~840k rows; ~18k have times ≥ 24:00:00. `timepoint` is populated (~15% of rows are timepoints).
- `shapes.txt` is ~117 MB. Simplify shapes before sending them to the map.
- Vehicle Positions: trip-assigned vehicles carry `trip.tripId`, `trip.startDate`, `currentStopSequence`, `stopId`, and `currentStatus` (`STOPPED_AT` / `IN_TRANSIT_TO`). Many vehicles have no trip at all (98 of 291 in one Saturday-afternoon snapshot; 61 of 238 on a Sunday morning, 2026-12-13).
- A Trip Updates snapshot is ~370–440 KB. Still unknown: whether stops a bus has already passed stay in the feed.

## Tech stack
- **Backend:** Java 25 (LTS), Spring Boot 4.2 (Web, Data JPA, Scheduling, Validation), Maven via the Maven Wrapper (`mvnw`)
- **GTFS-RT parsing:** `gtfs-realtime-bindings` (Protobuf)
- **Database:** PostgreSQL + PostGIS, schema migrations with Flyway
- **Frontend:** Angular 22 (standalone components) on Node 24 LTS, map with Leaflet or MapLibre, charts with a lightweight library
- **Testing:** JUnit (Jupiter, version managed by Spring Boot), Mockito, Testcontainers (real Postgres in integration tests), Vitest for Angular unit tests
- **Code quality:** Spotless with Palantir Java Format; angular-eslint and Prettier. CI enforces all of them (ADR 0002).
- **Infra:** Docker + docker-compose for local dev, GitHub Actions CI, deploy to AWS
- **Later:** Android client (Java) consuming the REST API

Why these versions, and what changed from the original plan: ADR 0001. In short, Spring Boot 3.x lost free support on 2026-06-30, and Boot 4.2 is supported until 2027-12-31. Boot 4 moved to Jackson 3 and split auto-configuration into per-technology modules and starters, so check any Boot 3 tutorial against the Boot 4 docs.

## Architecture
```
GTFS static ZIP ──► Static loader (on startup / on demand) ──► feed versions, routes, stops, trips, stop_times, calendar_dates
GTFS-RT feeds  ──► Poller (@Scheduled, every 30 s) ──► raw snapshot archive + poll log
                                                    │
                                                    ▼
                                   Arrival matcher (replayable): observed vs. scheduled
                                                    │
                                                    ▼
                                   Arrival events (one per trip instance × stop)
                                                    │
                                                    ▼
                                   Aggregates (per route/stop/hour/day, rebuildable)
                                                    │
                                                    ▼
                                REST API ──► Angular dashboard (map + charts)
```
Keep ingestion, domain logic, and API in separate packages (e.g. `ingest`, `gtfs`, `reliability`, `api`). Domain logic must be unit-testable without the network or a database. Inject `java.time.Clock` instead of calling `now()` directly.

Repo layout: a monorepo with `backend/` (Spring Boot) and `frontend/` (Angular) at the root, plus `docs/adr/` for decision records.
- Backend base package: `io.github.sh0nel.transit`. Feature packages (`ingest`, `gtfs`, `reliability`, `api`) go under it.
- The local database is defined in `backend/compose.yaml`; Spring Boot's Docker Compose support starts it with the app. Tests use Testcontainers with the same `postgis/postgis` image tag (`TestcontainersConfiguration`). Change both together.
- Flyway migrations go in `backend/src/main/resources/db/migration/` (`V1__description.sql`, …). There are none yet; Flyway logs "No migrations found" until step 2 adds the first.

## Domain rules to get right
- **Time zone:** all schedule times are local to `America/Chicago`. Store timestamps in UTC; convert at the edges.
- **GTFS times can exceed 24:00:00** (e.g. `25:10:00` = 1:10 AM the next calendar day, same service day). Never parse them as `LocalTime`.
- **GTFS times count from "noon minus 12h" of the service day**, not midnight. The two are the same except on the two DST-change days each year, when they differ by an hour. Compute a scheduled instant as (service date at 12:00 `America/Chicago`) − 12 h + the GTFS time's seconds.
- **Service days:** a trip runs on a date only if `calendar_dates` adds it (`exception_type = 1`). CapMetro ships no `calendar.txt`, but the GTFS spec allows either file, so treat `calendar.txt` as optional rather than assuming it's never there.
- **Trip instance = `(trip_id, start_date)`.** The same `trip_id` runs on many dates, so `trip_id` alone doesn't identify one run.
- **Matching:** link real-time data to scheduled trip instances by `(trip_id, start_date)`. Delay = observed arrival − scheduled arrival at a stop. How an "observed arrival" is inferred is an open decision (see below); document the choice in an ADR.
- **On-time definition:** make it configurable; default to the common industry window of 1 minute early to 5 minutes late, and document the choice. **Measure at timepoints** (`timepoint = 1`); schedule times at other stops are interpolated. Whether to measure arrival or departure is an open decision.
- **Define the denominator:** on-time % computed only over buses that showed up makes service look better than it is. Also count cancelled trips (`schedule_relationship = CANCELED`), missed trips (scheduled but never observed), and data coverage (the share of scheduled trips with any real-time data).
- **Static data versions:** a new GTFS static feed can change trip IDs. Key versions by `feed_info.feed_version`, match each observation against the version whose `feed_start_date`–`feed_end_date` range covers its service date, and record which version each arrival event was matched against.
- **Storage tiers:** polling adds up fast. A single Trip Updates snapshot is ~440 KB, and one row per stop-time update per poll would be tens of millions of rows a day. Instead:
  1. **Raw snapshots:** the gzipped feed bytes, skipped when the header timestamp hasn't changed. This is the source of truth: when the matcher has a bug, fix it and replay history instead of losing it. Short retention.
  2. **Arrival events:** one row per trip instance × stop, with its delay. Kept long-term. Because the on-time window is configurable, it's applied to these at aggregation/query time, so changing it doesn't strand old data.
  3. **Aggregates:** derived from arrival events and always rebuildable.

  If raw data lives in Postgres, partition those tables by day so retention means dropping old partitions instead of running a big `DELETE`.
- **Be a polite consumer:** don't poll faster than the feed updates (~15 s); default to 30 s. Handle timeouts, empty feeds, and stale timestamps gracefully. Log every poll (ok / failed / stale) so data gaps are visible and aggregates can flag low-coverage periods.

## MVP scope (build in this order)
Collect data first. Reliability stats need weeks of history, so the poller should be running in production before the rest is built.
1. Project skeleton (`backend/`, `frontend/`), docker-compose with Postgres/PostGIS, Flyway, CI running tests on every PR
2. Real-time poller → raw snapshot archive (Vehicle Positions + Trip Updates) and poll log
3. Deploy just the poller to an always-on host so history starts piling up
4. Feed spike: study a few hours of archived snapshots, settle the observed-arrival method, write it up as an ADR
5. GTFS static loader → feed versions, routes, stops, trips, stop_times, calendar_dates. Bulk-load with `COPY` or JDBC batch inserts (~840k stop_times rows is too many for JPA `saveAll`). Use JPA for simple entities and `JdbcTemplate` for bulk loads and aggregate queries.
6. Arrival matcher → arrival events + delay calculation, with thorough unit tests and replay tests against archived snapshots
7. Aggregates + REST endpoints: list routes, route reliability summary, stop reliability, live vehicles
8. Angular dashboard: live map of vehicles, one per-route on-time chart
9. Deploy the full app with a public URL; README with architecture diagram and screenshots

**Later ideas (not MVP):** bus bunching / headway-gap detection, "when should I leave?" predictions, weather correlation, service-alert history (feed currently broken), Android client, light-rail layers.

## Open decisions
Recorded here so each one gets decided on purpose. Once decided, write a short ADR in `docs/adr/` and update this file.
- **Raw snapshot storage** (needed by MVP step 2): Postgres `bytea` (one store, simplest) vs. filesystem / S3 (cheaper at volume, one more moving part).
- **AWS setup** (needed by MVP step 3): one small EC2 or Lightsail instance running compose (cheap, simple) vs. ECS Fargate + RDS (more production-like, costs more; an ALB alone has an hourly fee). Check the current free-tier terms, which changed in 2025.
- **Poll interval:** 30 s (current default) vs. 15 s. 15 s halves the arrival-time uncertainty (about ±15–30 s at 30 s without interpolation) and still matches the feed's refresh rate, but doubles the snapshot count.
- **Observed-arrival method:** vehicle-position stop-sequence transitions (`currentStopSequence` / `STOPPED_AT`), Trip Updates (depends on how passed stops are handled), or both; with or without interpolation between polls. Decide after the feed spike (MVP step 4).
- **On-time measurement point:** departure from timepoints (the usual industry choice; it penalizes leaving early) vs. arrival.
- **Vehicles with no trip assignment:** how to count them (ignored, reported as coverage, or something else).
- **PostGIS for MVP:** only needed for shape simplification or position-based arrival inference. Running the PostGIS image is free; using spatial types adds Hibernate Spatial and complexity.

## Conventions
- Work on feature branches; merge to `main` through PRs with a short description. CI must pass.
- Small, focused commits with clear messages.
- Record meaningful design decisions as short ADRs in `docs/adr/` (context, options, decision, consequences).
- Every non-trivial domain function gets unit tests; repositories and the poller get Testcontainers integration tests.
- **No secrets in the repo.** Credentials come from environment variables or GitHub Actions secrets. Keep `.env` and local config files gitignored.
- Use configuration properties (not hard-coded values) for feed URLs, poll interval, on-time window, and retention.
- Keep the README current: what it does, how to run it locally, architecture, design decisions.

## Working with me
- I make the architecture and design decisions. When there's a meaningful choice (schema design, matching approach, library), lay out the options and tradeoffs briefly, then let me decide.
- Explain *why* behind non-obvious code. I need to be able to defend every part of this project in an interview.
- Prefer clear, conventional Spring Boot and Angular patterns over clever ones.
- Ask before adding new dependencies.

## Legal and attribution
- Licensed under **AGPL-3.0**.
- Data comes from Capital Metropolitan Transportation Authority (CapMetro) open data. Credit CapMetro as the data source in the README and app footer. **Do not use the CapMetro logo** (their data terms prohibit it without written consent).
- This project is not affiliated with or endorsed by CapMetro.
