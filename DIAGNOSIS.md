# Diagnosis check-in

What I observed on the untouched starter code, before changing anything.

**How I looked:** I ran the staging simulation and read the SQL log
([evidence/before-staging-run.log](evidence/before-staging-run.log)). The simulation
does not show the database afterwards, so I also ran a temporary test that queried the
tables and called the web pages ([evidence/before-probe.txt](evidence/before-probe.txt)).

## What I saw

| # | Where | Observation |
|---|---|---|
| 1 | Dashboard | One refresh runs **121 SQL statements** for 120 candidates: 1 for the candidates, then 1 per candidate for their applications. A second refresh runs all 121 again. |
| 2 | `GET /api/candidates` | Also **121 statements**, and it returns all 120 candidates at once, with no paging. |
| 3 | Failed import, repeated row | `BATCH-RERUN` had 3 rows and failed on row 2. Row 1 (`NEW-1`) **stayed in the database**; rows 2 and 3 did not. Candidate 1 now shows 5 applications instead of 4. |
| 4 | Audit, repeated row | The audit record is there but still says **`STARTED`**. Nothing says the import failed. |
| 5 | Failed import, unknown candidate | A batch naming a candidate that does not exist left no rows, but its audit record **vanished completely**. |
| 6 | Audit contents | No column says **who** ran an import, and an application has no link to the import that created it. |
| 7 | Open session setting on | A database connection is **still held while the response is being written**, on both pages. |
| 8 | Open session setting off | The dashboard still works. `/api/candidates` returns **500** with `LazyInitializationException`. This is the crash the setting was hiding. |
| 9 | Name search | Searching `zzz` finds 0 candidates. Searching `zzz' OR '1'='1' -- ` returns **all 120**: the text is pasted into the SQL. |

## What I think is behind it (to confirm while fixing)

- **1, 2:** applications are lazy-loaded inside a loop, so the query count grows with the
  number of candidates (N+1).
- **3, 5:** the two failures behave differently because of the exception type. By default
  Spring commits on a checked exception (`ImportException`) and rolls back on an unchecked
  one (`IllegalArgumentException`).
- **4, 5:** the audit record is saved in the same transaction as the rows, so it shares
  their fate. Fixing only the rollback would make the audit vanish on *every* failure.
- **7, 8:** `spring.jpa.open-in-view=true` hides the lazy loading in the candidate page, so
  that page must be fixed before the setting can go.

## Limits of this evidence

- The dashboard took about 0.1 seconds here once warm, not ten, because the database is in
  memory on the same machine. In staging each of the 121 statements would also pay for a network
  round trip. The statement count is the evidence, not my timing.
- I saw connections being held too long. I did not reproduce the pool running out under load.
- The brief describes postings and employers. This code has only candidates and
  applications, so the dashboard counts applications per candidate.
