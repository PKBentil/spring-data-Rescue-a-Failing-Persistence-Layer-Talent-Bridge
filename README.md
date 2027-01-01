# Talent Bridge: Persistence Layer

My submission for the **Spring Data** applied lab: a persistence layer for a job board's candidates and
applications, built on Spring Data JPA (with an in-memory H2 database) on Spring Boot 4.1.

The starter passed its tests but failed in staging: a slow dashboard, half-saved imports, unreliable
audit records and connections held too long. This repository holds the diagnosis, the fixes and the evidence.

## Running it

Needs JDK 21 and Maven. Docker is needed only for Redis; without it the app still works, but nothing is cached.

```bash
mvn test                                                   # all the tests; they need neither Docker nor Redis
mvn spring-boot:run                                        # starts the app and seeds staging-sized data
mvn spring-boot:run -Dspring-boot.run.profiles=staging     # runs the staging simulation
docker compose up -d                                       # starts Redis, which caches the dashboard
```

Hibernate logs every SQL statement to the console.

Endpoints:

- `GET /api/candidates?page=0&size=20` lists candidates a page at a time (at most 100 per page)
- `GET /api/dashboard` returns the dashboard figures; cached in Redis, cleared after each import
- `GET /api/imports?status=FAILED` lists import attempts, newest first: who, when, outcome and failure reason
- `GET /api/imports/for-application?jobRef=...` shows which import brought in an application

## The write-up

- [DIAGNOSIS.md](DIAGNOSIS.md): what I observed before changing any code
- [docs/WRITTEN-DIAGNOSIS.md](docs/WRITTEN-DIAGNOSIS.md): root causes ranked by risk, the fixes, and before-and-after evidence
- [docs/DESIGN.md](docs/DESIGN.md): transactions, caching, storage, saved searches, and the extra improvement
- [evidence/](evidence/): the raw query logs and test results
