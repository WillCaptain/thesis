# Ones live Brick smoke turn `fb5dfd90-4e30-4015-9cc0-d2ba3adb196f`

**Status:** `pilot` (not formal)  
**When:** 2026-10-03 13:53:53–13:57:03 +08  
**World:** `769db209-e589-4f54-8190-8932959868f3` (production, dry_run evals)  
**Source:** Ones `agent_turn_events` (assistant_display + world_runtime tool results)

## Operator prompt (summary)

Report counts; run smoke VirtualSet expressions; 3 illegal probes; forced-Stream parity if possible; markdown table only; no schema/promote.

## Reported table

| # | Check | Result |
|---|---|---|
| 1 | `equipments.count()` | 24 |
| 2 | `points.count()` | 63 |
| 3 | Air_Flow_Sensor filter count | 1 |
| 4 | `points.map(p -> p.equipment().iri).to_list()` | 63 rows |
| 5 | reverse points sum | 63.0 |
| 6 | ordered skip/take IRIs | 3 IRIs (AHU02.CCV …) |
| 7 | empty `id < 0` | 0 |
| 8–10 | additional legal variants | pass (agent-chosen; not identical to frozen 8 sample_ids) |
| 11 | `not_a_field` | HTTP 400 `not_a_field field not found` |
| 12 | `equipment().not_a_nav` | HTTP 400 `not_a_nav field not found` |
| 13 | `widgets.count()` | reject `Cannot access member 'count' on null` |
| 14 | forced-Stream parity | **NOT TESTABLE** via `world_runtime` / Ones tool surface |

## Extra findings (keep as pilot notes)

1. **Stream selector absent on Ones eval surface** — cannot close RQ2 path-parity from this UI alone; use `experiments/scripts/brick_smoke.py` (normal + forced Stream + dual oracle).
2. **Silent type coercion:** agent reported `filter(x -> x > "three")` and `filter(p -> p.iri > 5)` executed without reject (coerced to 0 / 63). Structural unknown-field probes reject; type-mismatch illegal probes need a dedicated protocol bucket.

## Verdict for next move

Counts + structural illegal rejects OK on live world. **Next:** run sealed `brick_smoke.py` for Stream parity (and keep type-coercion as an open RQ2 illegal-class gap).
