# 20261006 RQ4 live staging_version_conflict

**Status:** `pilot` — Ones on live world after Host fix. **Not formal.**  
**World:** `769db209-e589-4f54-8190-8932959868f3`.  
**Hard rules:** no delete/archive/rename/ingest/build/schema edit; no successful promote.

## Setup

world-entitir redeployed with optional `world_promote.expected_staging_version` (entitir `cf95f8a`).

## Observed

| | staging | production |
|---|---:|---:|
| Before | 10 | 10 |
| After `world_promote({expected_staging_version:99})` | 10 | 10 |

Error body (HTTP 400):

```json
{"ok":false,"error":"staging_version_conflict","expected_staging_version":99,
 "staging_version":10,"production_version":10,
 "session_id":"769db209-e589-4f54-8190-8932959868f3"}
```

Production dry-run: `equipments.count()=24`, `points.count()=63`.  
`last_promote_error` null; promote/rebuild did not run.

**Note:** `draft_dirty: true` remained from an earlier rollback test (draft newer than staging v10). Not rebuilt in this run.

## Verdict

Live Host path now exercises the same version gate as the application service: mismatch → `staging_version_conflict`, ActiveAfter stays production v10. Narrow pilot only — not the full nine-stage matrix.
