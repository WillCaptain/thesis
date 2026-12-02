# 20261003 RQ4 release-safety pilot

**Status:** `pilot` — not formal.  
**Track:** Ch.9 §9.8 RQ4 (compile / promote / immutable release).  
**Out of scope:** permission, query denotation, full nine-stage fail injection, compatibility oracle, concurrent query/decision.

## What was tested

`BrickRq4ReleaseSafetyPilotTest` on Brick-shaped Equipment/Point via
`DefaultWorldReleasePublicationService`.

| Case | Injection | Expected ActiveAfter |
|---|---|---|
| No build | `promote(1)` before publish | no production pointer; `wentLive=0` |
| Wrong version | after promote v1, draft +`Location`, `promote(99)` | production stays v1 Equipment/Point; no Location; `wentLive` unchanged |
| Stale version | after promote v1, advance staging to 2 without auto-publish, `promote(1)` | production stays v1; draft Location does not leak |
| Missing snapshot | clear immutable release map, `promote(1)` | `staging_release_not_found`; production pointer/world unchanged |
| Production repo fail | inject failure on `production:v*` repository | promote throws; production remains null; `wentLive=0` |

This is the paper’s `GateFailure(R1) ⇒ ActiveAfter=R0` for promote gates
(version conflict, missing immutable snapshot, materialisation failure), not
full atomic pointer switching or migration rollback.

## Verdict

Failed promote leaves production on the prior immutable Brick release (or none).
Still not RQ4 formal: no Brick history diffs, no concurrent query/decision
injection, no parsing/DDL/policy-review failure matrix.
