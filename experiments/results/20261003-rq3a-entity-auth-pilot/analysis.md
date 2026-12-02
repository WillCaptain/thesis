# 20261003 RQ3-A entity-level auth pilot

**Status:** `pilot` — **not** §9.6 field/edge/operator formal.  
**Paper section:** Ch.9 §9.6 RQ3-A (query authorization)  
**Engine scope today:** entity / module / world `READ` only (`PermissionRegistry`). Claims ledger C3 / ISSUE-001: operator-level authorization is proposed, not verified.

## Why not the full §9.6 matrix

- No `grantField` / `grantEdge` / `grantOperator` API.
- Live entitir-server `:8113` had **zero worlds** after the earlier server redeploy (`GET /api/worlds` → `[]`), so Brick world `769db209-…` was not available for a live matrix.

## What was tested

Local JUnit `BrickAuthEntityLevelPilotTest` (entitir `ontology` module):

| Case | Principal | Expression target | Result |
|---|---|---|---|
| Legal | full READ on Point+Equipment | `points` / kind filter / `equipments` | allow |
| Deny all | no grants | `points` / `equipments` | `PermissionDeniedException` (READ) |
| Entity isolate | Equipment READ only | `equipments` | allow |
| Entity isolate | Equipment READ only | `points` / kind filter | deny |

## Verdict

Entity-level query authorization works for Brick-shaped Point/Equipment.  
§9.6 field/edge/operator obligations and SQL/Stream auth parity remain **unimplemented / untested** — next engineering before a real RQ3-A formal.
