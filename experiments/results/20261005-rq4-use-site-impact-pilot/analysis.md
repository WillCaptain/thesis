# 20261005 RQ4 use-site impact pilot

**Status:** `pilot` — not formal.  
**Track:** Ch.9 §9.8.1 use-site effect of additive vs breaking Brick schema diffs.  
**Live world:** not written.

## Cases

Fixture 24 Equipment / 63 Point, IDs remapped into one world.

| Diff (independent label) | Query | Observed |
|---|---|---|
| Additive empty Location + Meter | counts, Air_Flow_Sensor, reverse sum | 24 / 63 / 1 / 63; `locations.count()`=0, `meters.count()`=0 |
| Breaking: drop Point.kind | `points.count()` | 63 |
| Breaking: drop Point.kind | kind == Air_Flow_Sensor filter | reject (`kind`) |
| Breaking: drop Equipment.iri | `equipments.count()` | 24 |
| Breaking: drop Equipment.iri | `equipments.map(e -> e.iri).to_list()` | reject (`iri`) |

## Verdict

Additive empty types do not change Brick denotation. Removing a used field keeps unrelated counts and rejects the use-site. Still not RQ4 formal: three diffs, four queries, no Brick history set or decision/action use-sites.
