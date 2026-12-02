# 20261005 RQ4 independent compatibility-label pilot

**Status:** `pilot` — not formal.  
**Track:** Ch.9 §9.8.1 / R02 (labels not from `WorldCompileService`).

## Oracle

Structural JSON definition diff: added type/field → additive; removed type/field or member type change → breaking. No compile/infer call.

## Cases

| Before | After | Independent label |
|---|---|---|
| Equipment+Point | same | IDENTICAL |
| Equipment+Point | + empty Location, Meter | ADDITIVE |
| Equipment+Point+Location | Equipment.location nav | ADDITIVE |
| Equipment+Point | drop Point | BREAKING |
| Equipment+Point | drop Point.kind | BREAKING |
| Equipment+Point | Equipment.iri String→Int | BREAKING |

Live Ones graph (2026-10-05) shows empty Location/Meter/Sensor family on `thesis-brick-experiment` while Equipment/Point rows match the fixture — consistent with additive empty types, not a formal recall score.

## Verdict

Independent labels exist for this Brick-shaped slice. Still not RQ4 formal: no Brick history diffs, no independent human tag set, no use-site query/decision matrix.
