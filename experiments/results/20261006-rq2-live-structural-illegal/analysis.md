# 20261006 RQ2 live structural-illegal probes

**Status:** `pilot` — Ones on live world. **Not formal.**  
**World:** `769db209-e589-4f54-8190-8932959868f3`.  
**Hard rules:** read-only; no ingest/build/promote/delete/schema edit; draft_dirty left untouched.

## Before / after

staging=10, production=10, draft_dirty=true (unchanged). definition_count=13. World still exists.

## Health (production, dry_run)

| Expression | Result |
|---|---|
| `equipments.count()` | 24 |
| `points.count()` | 63 |

## Illegal rejects (all HTTP 400, ok false)

| # | Expression | Exact error |
|---|---|---|
| a | `points.filter(p -> p.not_a_field == 1).count()` | `not_a_field field not found` |
| b | `points.map(p -> p.equipment().not_a_nav).count()` | `not_a_nav field not found` |
| c | `not_a_collection.count()` | `Cannot access member 'count' on null` |

Probe (c) rejects correctly but does **not** name `not_a_collection` (null-member access). Same soft-match pattern as earlier local/live pilots; do not claim a dedicated unknown-collection diagnostic.

## Verdict

Live production rejects unknown field / unknown nav; unknown collection fails closed via null. Counts unchanged. Still not RQ2 formal (three probes only; no full illegal pairing set).
