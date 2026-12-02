# 20261003 Brick live-world pilot (Ones / Entitir)

**Status:** `pilot` — interactive live Entitir world verification. **Not formal.**  
**Date (UTC):** 2026-10-03  
**Protocol alignment:** global aggregation of brick-sql-stream-smoke-v1 fixture (24 Equipment + 63 Point).  
**Operator report:** user-executed VirtualSet expressions on the injected Brick world in Ones.

## Scope

- Data loaded from `experiments/datasets/brick-1.4.4/fixture.json` into a live Entitir Brick world.
- Eight legal expressions run **once globally** (all three buildings in one world), not the full 24 per-building `sample_id` matrix.
- Two minimal illegal probes added (unknown field / unknown nav); both HTTP 400 reject.
- No forced-Stream parity, no dual SQL/Python oracle automation, no large illegal pairing set in this run.
- Does **not** close RQ2 formal, ISSUE-001—005, auth, publish, or unknown-event claims.

## Observed legal results

| # | Expression | Observed | Fixture check |
|---|---|---|---|
| 1 | `equipments.count()` | 24 | matches total equipment = 24 |
| 2 | `points.count()` | 63 | matches total points = 63 |
| 3 | `points.filter(p -> p.kind == "https://brickschema.org/schema/Brick#Air_Flow_Sensor").count()` | 1 | matches global Air_Flow_Sensor count = 1 |
| 4 | `points.map(p -> p.iri).to_list()` | 63 lines | cardinality matches |
| 5 | `points.map(p -> p.equipment().iri).to_list()` | 63 lines | cardinality matches (forward nav) |
| 6 | `equipments.map(e -> e.points().count()).sum(x -> x)` | 63 | matches reverse aggregation = 63 |
| 7 | `points.order_by(p -> p.iri).skip(1).take(3).map(p -> p.iri).to_list()` | 3 rows | cardinality matches ordered window |
| 8 | `points.filter(p -> p.id < 0).count()` | 0 | matches empty filter |

## Observed illegal rejects

| # | Expression | Observed | Check |
|---|---|---|---|
| 9 | `points.filter(p -> p.not_a_field == 1).count()` | Evaluation failed; `world_runtime: not_a_field field not found` [HTTP 400] | reject (unknown field) |
| 10 | `points.map(p -> p.equipment().not_a_nav).count()` | Evaluation failed; `world_runtime: not_a_nav field not found` [HTTP 400] | reject (unknown nav after equipment()) |

## Ones automated turn (2026-10-03 13:53–13:57 +08)

Turn `fb5dfd90-4e30-4015-9cc0-d2ba3adb196f` on world `769db209-…` reconfirmed counts and structural rejects; see `ones-turn-fb5dfd90.md`. Forced-Stream parity is **not testable** on Ones `world_runtime` (no engine selector); sealed separately as `20261003-brick-smoke-stream-parity`.

## Verdict

Pilot **pass for load + basic denotation + structural illegal rejects**.  
Forced-Stream path parity completed separately as `20261003-brick-smoke-stream-parity` (24/24). Still required before Ch.9 main-result claims: freeze identity; protocol-scale illegal set; RQ2 formal on a frozen common build.
