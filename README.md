# Austin Transit Reliability Tracker

How reliable are Austin's CapMetro buses and trains, really? CapMetro publishes where its vehicles are right now, but not how on time they've been. This app polls CapMetro's real-time feeds, keeps the history, and compares actual arrivals with the published schedule. That produces reliability stats CapMetro doesn't publish openly: on-time performance by route, stop, time of day, and day of week.

> **Status: early development.** The project skeleton and CI are in place. The real-time poller is next, so history can start accumulating.

## How it works (planned)

```
GTFS static ZIP ──► Static loader ──► routes, stops, trips, schedules (one set per feed version)
GTFS-RT feeds  ──► Poller (every 30 s) ──► raw snapshot archive + poll log
                                              │
                                              ▼
                        Arrival matcher: observed vs. scheduled arrival per trip and stop
                                              │
                                              ▼
                        Aggregates by route, stop, hour, and day ──► REST API ──► Angular dashboard
```

## Tech stack

| Part | Technology |
|---|---|
| Backend | Java 25, Spring Boot 4.2, Maven |
| Database | PostgreSQL 18 + PostGIS, Flyway migrations |
| Frontend | Angular 22 |
| Tests | JUnit and Testcontainers (real Postgres), Vitest |
| Code quality | Spotless (Palantir Java Format), ESLint, Prettier |
| CI | GitHub Actions on every pull request and push to `main` |
| Hosting | AWS (planned) |

## Repository layout

| Path | Contents |
|---|---|
| `backend/` | Spring Boot application, plus `compose.yaml` for the local database |
| `frontend/` | Angular dashboard |
| `docs/adr/` | Architecture decision records |
| `.github/workflows/` | CI pipeline |

## Running locally

You need JDK 25, Node 24, and Docker running.

**Backend**

```bash
cd backend
./mvnw spring-boot:run
```

Spring Boot starts the PostGIS database from `backend/compose.yaml` and connects to it, so no database setup is needed. The health check is at http://localhost:8080/actuator/health. To change the database password or port, copy `backend/.env.example` to `backend/.env`.

**Frontend**

```bash
cd frontend
nvm use
npm ci
npm start
```

Then open http://localhost:4200.

**Tests and checks**

| Command | What it runs |
|---|---|
| `cd backend && ./mvnw verify` | Backend build, all tests (Docker must be running), and the format check |
| `cd backend && ./mvnw spotless:apply` | Formats the Java code |
| `cd frontend && npm test -- --watch=false` | Frontend unit tests |
| `cd frontend && npm run lint` | Frontend lint |
| `cd frontend && npm run format` | Formats the frontend code |

## Design decisions

Each significant decision is recorded in [`docs/adr/`](docs/adr/README.md).

## Data and attribution

Transit data comes from [Capital Metropolitan Transportation Authority (CapMetro)](https://data.texas.gov/dataset/CapMetro-GTFS/r4v4-vz24) open data. This project is not affiliated with or endorsed by CapMetro.

## License

[GNU Affero General Public License v3.0](LICENSE)
