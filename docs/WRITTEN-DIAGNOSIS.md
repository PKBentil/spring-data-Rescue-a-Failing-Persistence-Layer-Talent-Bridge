# What was wrong with Talent Bridge, and what fixed it

[DIAGNOSIS.md](../DIAGNOSIS.md) is the observation list I committed before changing any code.
This is the full diagnosis. The design decisions are in [DESIGN.md](DESIGN.md).

## In plain words, for the product manager

- **Candidates went missing because a failed import kept some rows and dropped the rest.** Now a
  failed import saves nothing.
- **The audit record was tied to the import, so it could be undone with it.** Now it is saved
  separately, and says who ran the import, when, and why it failed.
- **The dashboard asked the database 121 questions to draw one page.** Now it asks one, and usually none.
- **Each page kept its database connection until it had finished sending.** Now it hands the
  connection back as soon as the data is read.

**What you can tell employers:** from now on, an import is either completely in or not in at all, and
every attempt is on record.

**What you should not promise yet:** this does not repair past imports. See
[Before going live](#before-going-live).

## The problems, most dangerous first

| Rank | Problem | Why it ranks here |
|---|---|---|
| 1 | Failed imports save part of the batch | Loses candidates silently, and makes the figures wrong |
| 2 | The audit record is lost or misleading | Removes the means of finding out about problem 1 |
| 3 | Connections held too long | Can stop the whole site, but everyone notices and no data is harmed |
| 4 | Name search builds SQL from user text | Could expose every candidate, but no page calls it yet |
| 5 | Slow dashboard | Painful every day and worsens with growth, but the figures are right |
| 6 | Candidate listing loads everyone | The same cause as 5, on a less used page |

**Partial imports are the most dangerous for this business.** A job board is trusted to pass every
application on. A slow page annoys people; a missing candidate is someone who applied and was never
considered, and nobody is told. It also blocks its own repair: the rows that were saved are refused as
"already imported" when the corrected batch is run again.

### 1. Failed imports save part of the batch

- **Evidence:** `BATCH-RERUN` had three rows and failed on the second. The log shows the insert for
  `NEW-1`, then the check that found the duplicate. Afterwards `NEW-1` was in the database
  ([before-probe.txt](../evidence/before-probe.txt), `afterSim`).
- **Root cause:** `importBatch` was `@Transactional`, but Spring rolls back only on unchecked exceptions
  by default. `ImportException` is checked, so Spring **committed** the work done so far.
- **Why the tests passed:** the only import test used a batch with no errors, and checked nothing afterwards.
- **Fix:** the rows are saved in one transaction with `rollbackFor = Exception.class`
  ([ImportBatchWriter](../src/main/java/com/talent/bridge/service/ImportBatchWriter.java)). A unique
  constraint on the job reference also stops two imports running at once from both adding the same row.

### 2. The audit record is lost or misleading

- **Evidence:** the result depended on the kind of failure. After a repeated row, the record survived but
  said `STARTED` for ever. After an unknown candidate, it was gone.
- **Root cause:** the record was saved in the same transaction as the rows. A checked exception committed
  both; an unchecked one (`IllegalArgumentException`) rolled both back. Nothing ever updated the status,
  and no column said who ran the import.
- **The trap:** fixing only problem 1 would have made the audit vanish on *every* failure.
- **Why the tests passed:** no test looked at the audit table.
- **Fix:** the audit is written in its own transaction
  ([ImportAuditService](../src/main/java/com/talent/bridge/service/ImportAuditService.java)).

### 3. Connections held too long

- **Evidence:** with `spring.jpa.open-in-view=true`, one connection was still in use while each response was
  being written. With it off, the dashboard worked but `/api/candidates` failed with
  `LazyInitializationException`.
- **Root cause:** the setting keeps the database session open for the whole request. It was hiding a
  controller that loaded applications lazily after the query had finished. Under load, connections sit idle
  behind slow responses until the pool runs out.
- **Why the tests passed:** they called services directly and never made a web request.
- **Fix:** the listing now gets everything from its query, so the setting could be switched off.

### 4. Name search builds SQL from user text

- **Evidence:** searching for `zzz' OR '1'='1' -- ` returned all 120 candidates.
- **Root cause:** the text was joined into the SQL string, so the database ran it as SQL. An ordinary name
  such as O'Brien crashed the search for the same reason.
- **Why the tests passed:** search had no test.
- **Fix:** a Spring Data query that sends the text as a parameter.

### 5 and 6. Slow dashboard and candidate listing

- **Evidence:** 121 statements each: one for the candidates, then one per candidate.
- **Root cause:** applications were lazy-loaded inside a loop (N+1), so the count grows with the number of
  candidates. Every refresh also loaded all the free-text notes, which neither page shows.
- **Why the tests passed:** the test only checked that the dashboard was not empty. The database was in memory,
  where 121 queries take about a tenth of a second. Over a network each one waits for a round trip: at roughly
  80 ms each, 121 would take the ten seconds reported. That 80 ms is my arithmetic, not a staging measurement.
- **Fix:** the dashboard is one query that counts in the database, then cached. The listing is paged by the
  database.

## Before and after

| | Before | After |
|---|---|---|
| Dashboard refresh, SQL statements | 121 | 1, or 0 when cached |
| Candidate listing, SQL statements | 121, all candidates | 2, one page |
| Rows left by the failed `BATCH-RERUN` | 1 of 3 | 0 |
| Audit after a repeated row | `STARTED`, no reason | `FAILED`, with the reason |
| Audit after an unknown candidate | Missing | `FAILED`, with the reason |
| Connections in use while writing a response | 1 | 0 |
| Injection attack on search | 120 candidates | 0 |

| Evidence | Before | After |
|---|---|---|
| SQL log of the staging simulation | [log](../evidence/before-staging-run.log) | [log](../evidence/after-staging-run.log) |
| Database contents and page requests | [probe](../evidence/before-probe.txt) | [probe](../evidence/after-probe.txt) |
| Test results | | [tests](../evidence/after-tests.txt) |

The SQL logs print each statement twice, once by Hibernate's logger and once by `show-sql`. I counted only the logger lines.

**The proof that a failed import rolls back while the audit survives** is in
[ImportTransactionTests](../src/test/java/com/talent/bridge/ImportTransactionTests.java). It compares the whole
applications table before and after three kinds of failure. It is deliberately not `@Transactional`, because a test
transaction would hide the real commit. I also broke the fix on purpose, and the tests failed.

## Limits

- I saw connections held too long, but did not run a load test that empties the pool.
- I measured on an in-memory database, so I report statement counts, not staging timings.
- The brief describes employers and job postings. This code has only candidates and applications, so the dashboard
  counts applications per candidate.

## Before going live

1. **Check past imports.** Under the old code every surviving audit record says `STARTED`, whether the import worked
   or not, so the table cannot show which ones were partial. Compare the partner files with the applications table.
2. **Remove duplicate job references, then add the unique constraint with a migration.** It cannot be created
   while duplicates exist.
3. **Put a staff login in front of the app.** There is none, and the import history shows staff names.
4. **Pass the importer's name.** The original `importBatch(batchRef, rows)` has no name to give and records
   `unknown`; the partner feed should call the version that takes one.
5. **Update anything that reads `/api/candidates`.** The list is now under `content`, with totals under `page`.
