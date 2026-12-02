# Q01 — unified materialization budget contract

**Captured:** 2026-10-06T09:09:16.237879+00:00  
**ISSUE-002 remains OPEN** until Q02 implements the matrix. This file is the contract, not a pass.

## Units (measured separately)

| Unit | Meaning | Not a substitute |
|---|---|---|
| `input_scan` | rows/candidates the engine reads from the repository for this terminal | SQL `LIMIT`, `group_count`, output length |
| `retained_peak` | peak in-memory elements retained for the remainder of the chain | tiny aggregate answers |
| `output_count` | values delivered to the caller | proof that input was bounded |

Budget **B** is a triple `(B_in, B_ret, B_out)`. A path **overflows** if any component exceeds its cap.

Default implemented cap today: `LazySetValue.STREAM_SAFETY_LIMIT` (env `ENTITIR_STREAM_SAFETY_LIMIT`, default **10000**) applied in `boundedMaterialize()` **only when `spec.limit()==null`**, via `repo.count` then maybe `materialize()`. This is an **input_scan** precheck for some Stream entries, not the full triple.

## Scope

- **In contract:** client-side / Entitir materialize (`boundedMaterialize`, Stream retain, `to_list`/`map` without SQL limit, nested fallback).
- **Out of contract unless separately proven:** the SQL engine's own buffers, disk, or planner; Postgres work_mem; whole-JVM heap.
- If SQL cannot be capped, RQ2 may only claim **client materialize** safety, never “the database cannot be large.”

## Combination

1. Terminals each check the budget at materialize time, not only after `count()` lookahead.
2. Nested fallback: inner materialize still counts toward `input_scan` / `retained_peak` of the outer sample.
3. Explicit `take(n)` / SQL LIMIT is an **output/pushdown constraint**, not `B_in`. A chain with `take(3)` over an uncapped inner group_by can still overflow on `input_scan`.
4. `count()` before execute is **not** an execution-time guarantee if the store mutates (concurrent insert).
5. Multiple terminals in one expression: each terminal is a checkpoint; first overflow wins; **no partial output**.

## Overflow status

- Exception / structured error: `STREAMING_OVERFLOW` (existing) or a successor that names which unit tripped.
- **No silent truncation.** Partial lists are **fail**, not pass.
- `unsupported`: path documented as out of contract (e.g. still-uncapped group_by after Q02 if still excluded) — must not be counted as pass.

## Current implementation vs contract

| Entry | Today | Q02 obligation |
|---|---|---|
| `boundedMaterialize` without limit | count precheck vs STREAM_SAFETY_LIMIT | B−1/B/B+1 on `input_scan` |
| `boundedMaterialize` with explicit limit | **skips** count precheck | still bound retain/output; huge limit must not disable `input_scan` |
| `materializeForGroupBy` | **uncapped** `materialize()` | must join the same budget or be tagged unsupported |
| SQL-only aggregates | no Entitir retain | out of client contract; do not claim DB-wide cap |
| Concurrent mutation after count | not guaranteed | Q02: precheck ≠ execution bound |

## Pilot (Q03) implication

Brick 24/63 is far below 10000. Smoke **cannot** close ISSUE-002. Resource-bound pilot on forced-Stream map/to_list is **one cell** of the matrix.
