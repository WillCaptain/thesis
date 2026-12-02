# Q03 deviation report

Not formal. Compared against D04 inventory and 20261003 sealed four-way smoke.

## Legal 24

All 24 pass four-way (normal, forced-Stream, independent SQL, independent Python). `verify_results.py` verified.

Normal-path Stream fallback: **0 / 24** (same as 20261003-brick-smoke-stream-parity). Forced-Stream materialize capture: **18 / 24** (counts stay SQL even under `runInMemory`; map/filter/nav/window/empty-filter materialize).

Runtime identity **differs** from F09 seal (`812cdce` → `41c8f47`, Q02 budget). Denotation on this fragment did not change. Do not treat F09 jars as this run.

Live Ones world was **not** queried in this slice (no metadata/eval Host writes). Prior read-only packs `20261006-rq2-live-denotation-eight` and `20261006-rq2-live-structural-illegal` remain the live Case evidence.

## Illegal 5

JUnit rejects match D04 tokens. `unknown_collection` still allows the null-`count` diagnostic as well as the name (same as live structural pack). Independent expected source is the fixture schema, not “Entitir threw.”

## Budget

Brick forced-Stream `points.map(p.iri).to_list()` at B=10 overflows 63 candidates with no truncated list; B=63 returns 63. Contract tests 7/7. ISSUE-002 stays open (triple / concurrency / scale). 24/63 ≪ default 10000, so this pilot **cannot** close resource safety.

## Operator coverage (bias)

Pilot legal set still lacks union/intersect/except, group_by, exists. Formal list must add them or mark unsupported. LUBM/WatDiv remain outside the RQ2 denominator.

## Outcome classification

No reject/fail/timeout/unsupported in the legal 24. Illegal tests are a separate reject set, not mixed into the smoke summary.csv denominator.
