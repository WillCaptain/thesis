# 20261006 RQ2 live denotation (global eight)

**Status:** `pilot` — Ones on live world. **Not formal.**  
**World:** `769db209-e589-4f54-8190-8932959868f3`.  
**Alignment:** same eight expressions as `20261003-brick-live-world-pilot` / Ch.9 live denotation pack.  
**Hard rules:** read-only; draft_dirty left untouched.

## Pointers

staging=10, production=10, draft_dirty=true, definition_count=13 (unchanged after).

## Results (production, dry_run)

| # | Expression | Observed | Expected |
|---|---|---|---|
| 1 | `equipments.count()` | 24 (Long) | 24 |
| 2 | `points.count()` | 63 (Long) | 63 |
| 3 | Air_Flow_Sensor filter count | 1 (Long) | 1 |
| 4 | `points.map(p -> p.iri).to_list()` | row_count 63 | 63 |
| 5 | `points.map(p -> p.equipment().iri).to_list()` | row_count 63; no null IRIs | 63 |
| 6 | reverse nav sum | 63.0 (Double) | 63 (cardinality) |
| 7 | order_by/skip/take window | row_count 3 | 3 |
| 8 | `points.filter(p -> p.id < 0).count()` | 0 (Long) | 0 |

All eight `ok: true`. Window IRIs reported: `…AHU.AHU02.CCV`, `…AHU.AHU02.Cooling_Valve_Output`, `…AHU.AHU02.Supply_Air_Temp`.

## Verdict

Live production denotation matches the Brick fixture global pack after rebuild. Still not RQ2 formal: not the 24 per-building smoke matrix, no forced-Stream parity, no dual oracle automation.
