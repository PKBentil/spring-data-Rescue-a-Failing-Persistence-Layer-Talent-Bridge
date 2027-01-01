# Talent Bridge: Persistence Layer

Starter repository for the **Spring Data** applied lab. Read the lab brief
alongside this repository; it explains the business, what you must deliver, and
how your work is assessed.

## What this is

The persistence layer for a recruiter's candidates and applications, built on Spring Data JPA (with an in-memory
H2 database) on Spring Boot 4.1. The team's tests pass, so it looks healthy. In
staging, with staging-sized data, it misbehaves: the dashboard is slow, a failed
import leaves the data in a strange state, and the audit record is not what anyone
expects. Your job is to run the autopsy, find out why from the evidence, and fix
it, without changing what the code is supposed to do.

## Running it

Needs JDK 21 and Maven. Docker is needed only for Redis, when you work on caching.

```bash
mvn test                                                   # the team's tests: they pass
mvn spring-boot:run                                        # starts the app and seeds staging-sized data
mvn spring-boot:run -Dspring-boot.run.profiles=staging     # reproduces the staging behaviour
docker compose up -d                                       # starts Redis, which caches the dashboard
```

The **SQL query log is your evidence.** Hibernate is configured to log every
statement and to print query statistics; watch the console while the staging run
refreshes the dashboard and runs the import.

Endpoints:

- `GET /api/candidates?page=0&size=20` lists candidates a page at a time (at most 100 per page)
- `GET /api/dashboard` returns the dashboard figures; cached in Redis, cleared after each import
- `GET /api/imports?status=FAILED` lists import attempts, newest first: who, when, outcome and failure reason
- `GET /api/imports/for-application?jobRef=NEW-1` shows which import brought in an application

When you run the staging profile, read the log carefully and then inspect the
database (what persisted, what did not) to work out what happened and why.

## What to hand in

See the lab brief: DIAGNOSIS.md (with the query-log evidence), the fixes with
before-and-after evidence, and a short design note. The shipped tests must still
pass. You will talk through your work in a live review.
