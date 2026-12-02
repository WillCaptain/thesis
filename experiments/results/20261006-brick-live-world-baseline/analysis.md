# 20261006 Brick live-world read-only baseline

**Status:** `pilot` — operator Ones report. **Not formal.**  
**Rule:** live world is the paper check surface; no delete / archive / ingest / build / promote / schema edit in this run.

## Observed

World `769db209-e589-4f54-8190-8932959868f3` (`thesis-brick-experiment`):

| Field | Value |
|---|---|
| staging_version | 10 |
| production_version | 10 |
| definition_count | 13 |
| v11 | exists as later build; not current staging or production |

| # | Expression | Result | Expected |
|---|---|---|---|
| 1 | `equipments.count()` | 24 (Long) | 24 |
| 2 | `points.count()` | 63 (Long) | 63 |
| 3 | Air_Flow_Sensor count | 1 (Long) | 1 |
| 4 | reverse nav sum | 63.0 (Double) | 63 (cardinality match; display Double) |

All four: `env=production`, `dry_run: true`, `persisted: false`, `ok: true`, `read_only: true`; no error field.

## Verdict

Live denotation baseline holds after the rebuild. Local RQ4 unit pilots remain engine regressions until the same gate observations are repeated on this world via Ones.
