# Design rationale

What was wrong, and the evidence, is in [WRITTEN-DIAGNOSIS.md](WRITTEN-DIAGNOSIS.md).

## Transaction boundaries

An import runs as separate transactions, because the rows and the audit need opposite things when it
fails: the rows must disappear and the audit must stay.

| Step | Transaction | If it fails |
|---|---|---|
| 1. Record the attempt as `STARTED` | Its own (`REQUIRES_NEW`) | The import does not run. No audit, no import. |
| 2. Save every row and mark the audit `COMPLETED` | One for the whole batch | All of it rolls back |
| 3. Record `FAILED` and the reason | Its own (`REQUIRES_NEW`) | The record stays `STARTED` |

- **`COMPLETED` is saved with the rows**, so the two can never disagree.
- **A record left at `STARTED`** means the import is still running, or the app stopped partway. Either way no
  rows from it are saved.
- **`ImportService` has no transaction of its own.** If it had, each import would hold one connection while
  asking for a second for the audit, and enough imports at once could use up the pool and wait on each other.
  The same risk returns if a caller wraps an import in its own transaction, so callers should not.
- **Three classes, not one**, because `@Transactional` works only on calls from one bean to another.
- **Reads** use short read-only transactions in the services. Controllers never touch the database, which is
  what makes it safe to keep `open-in-view` off.

**Alternative I rejected:** `noRollbackFor`, or catching the error inside one transaction. Both keep the audit only by
committing the partial rows with it.

**Cost I accepted:** one batch is one transaction, and each row still takes up to three statements. A very large partner file would hold
a connection for a long time. Checking references in bulk is the next step if batches grow. Splitting a batch is not,
because it would bring partial imports back.

## Caching, and when a figure can be out of date

The dashboard is read on every refresh and changes only after an import, so its figures are cached in Redis. They are
cleared **after** the import commits. Clearing earlier would let another request read the old figures and cache them again.

| When a user could see an old figure | For how long |
|---|---|
| Between the import committing and the cache being cleared | An instant, normally |
| A refresh reads the old figures just before the commit, then caches them just after the clear | Up to 60 seconds |
| Redis is unreachable, or the app stops, at the moment of clearing | Up to 60 seconds |
| Someone edits the database directly | Up to 60 seconds |

- **Why 60 seconds:** it limits every case above, and costs at most about one cheap query a minute. A longer limit would save almost
  nothing now that the query is fast.
- **Why this is acceptable:** the dashboard is a summary. Nothing is decided or saved from the cached copy. The candidate
  listing, search and import history always read the database.
- **A failed import clears nothing**, because nothing changed.
- **If Redis is down**, the dashboard reads the database and imports carry on. Each Redis call gives up after half a second.
- **A cached answer uses no database connection**, because the cache is checked before a transaction starts.

## Where the free-form text belongs

**Recommendation: keep it in the relational database, in its own table with an unlimited text column. Do not add a document store.**

| Question | Answer |
|---|---|
| Lengths vary enormously | A `TEXT` column handles that |
| Shapes vary enormously | The shape is in the writing. To the database it is still one piece of text, with no fields to query |
| How is it read? | One letter at a time, for a known candidate or application |
| Must it agree with other data? | Yes. If an import brings letters, a failed import must remove them too |

The last row decides it. With a second database, one transaction could no longer cover the application and its letter, so
we would rebuild the very problem this work removed. It would also mean a second system to back up, secure, and search
when a candidate asks for their data to be deleted.

**What should change:** today the text is `Candidate.notes`, limited to 2,000 characters, so a longer letter is rejected. I would add a
`cover_letter` table with one row per application. I have not built it, because the code has no cover letters yet, only staff notes.
The dashboard and listing no longer load the notes, so long text will not slow them down.

**What would change my mind:**
- *Searching inside letters:* start with the database's own full-text search. If that is not enough, add a search engine
  as a copy, with the relational database still the source of truth.
- *Uploaded files such as PDFs:* file storage, with a link in the database.
- *Forms with different fields per employer:* a JSON column first.

## The coming change: saved searches with email alerts

Not built. This is how the design takes it on. It needs job postings, which the code does not have yet.

| New table | Holds |
|---|---|
| `job_posting` | The posting and the fields people search on |
| `saved_search` | Candidate, criteria as ordinary columns, on or off |
| `alert` | Saved search, posting, status, attempts. Unique on search + posting |

1. Saving a posting also saves a "to be matched" record **in the same transaction**. A posting that rolls back alerts nobody.
2. A background job finds the matching saved searches, a page at a time, and adds an `alert` row for each.
3. A second job sends the emails outside any database transaction, then marks each alert sent. Failures are retried.

- **Why not reuse the after-commit event that clears the cache?** If the app stops just after the commit, that event is lost. For a cache
  the cost is 60 seconds of old figures. For an alert, the candidate is never told. So alerts must be saved in the database first.
- **No repeats:** the unique rule allows one alert per search and posting. One gap remains: if the app stops between
  sending an email and marking it sent, that email goes twice. I prefer a rare repeat to a missed job.
- **What carries over:** the all-or-nothing import, so a failed feed of postings sends no alerts; paging;
  queries that fetch only what is needed; and no SQL built from text, which matters more once candidates type their own criteria.

## The improvement beyond the brief: import history

`GET /api/imports` lists every attempt: who, when, how many rows were received and saved, and why it failed.
`GET /api/imports/for-application?jobRef=...` shows which import brought in an application.

**Why it matters:** all-or-nothing imports have a side effect. When one fails, *none* of its candidates arrive until someone
runs it again. An audit table that only a developer can read does not help with that. Now staff can see
`FAILED, 3 received, 0 saved, Row REF-1-2 has already been imported`, correct the row and run the batch again. They can also answer
an employer who asks where an application came from.

**Alternatives I considered:** an index or a projection. Both are already part of the dashboard fix, and neither would tell
anyone that candidates were waiting.
