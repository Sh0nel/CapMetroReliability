# 0001. Runtime and framework versions

- **Status:** Accepted
- **Date:** 2026-12-13

## Context
The project plan (October 2026) named Java 21 and Spring Boot 3. By the time the skeleton was built:
- Spring Boot 3.x had lost free (open-source) support: 3.5, its last line, ended on 2026-06-30. start.spring.io no longer offers it.
- Java 25 (September 2025) had become the newest long-term-support (LTS) release.
- Angular 22 was the current major version, and Node 20, which it no longer supports, reached end of life on 2026-04-30.
- PostgreSQL 19 had just been released, and PostGIS 3.7 images existed for both 18 and 19.

## Options
| Area | Options considered |
|---|---|
| Spring Boot | **4.2** (released 2026-11-30, free support to 2027-12-31) · 4.1 (more patch releases, free support to 2027-07-31) |
| Java | **25 LTS** · 21 LTS (already installed, as originally planned) |
| Angular | **22** (current major) · 21 (long-term support, security fixes only) |
| PostgreSQL | **18 + PostGIS 3.7** (a year of patch releases, offered by managed hosts such as RDS) · 19 + PostGIS 3.7 (newest, not yet offered everywhere) |

## Decision
Java 25, Spring Boot 4.2, Angular 22 on Node 24 LTS, and the `postgis/postgis:18-3.7` image for local development, tests, and production.

## Consequences
- Every part of the stack is supported for at least a year. Spring Boot 4.2 is the first to run out (2027-12-31): move to the next 4.x minor before then. Node 24 is supported until 2028-04-30.
- Spring Boot 4 differs from 3 in ways that make older tutorials unreliable. It uses Jackson 3, and auto-configuration is split into per-technology modules with their own starters, for example `spring-boot-starter-webmvc` and `spring-boot-starter-flyway`. Testcontainers 2 also renamed its modules and packages, for example `org.testcontainers.postgresql.PostgreSQLContainer`.
- Postgres 18 images keep data under `/var/lib/postgresql/18/`, so the compose volume is mounted at `/var/lib/postgresql`, not the older `/var/lib/postgresql/data`.
- The frontend uses Vitest for unit tests and zoneless change detection (no `zone.js`), the defaults for new Angular projects.
- The same Postgres image tag appears in `backend/compose.yaml` and `TestcontainersConfiguration`. Change both together.
