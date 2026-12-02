# 20261005 RQ4 isolation / observation pilot

**Status:** `pilot` — not formal.  
**Track:** Ch.9 §9.8 RQ4 (staging isolation + single-request observation).  
**Out of scope:** live Ones writes, nine-stage fail injection, independent compatibility oracle, distributed atomic pointer.

## What was tested

`BrickRq4IsolationObservationPilotTest` on Brick-shaped Equipment/Point.

| Case | Observation |
|---|---|
| Staging isolation | After promote v1, adding draft `Location` does not appear on production or the published staging runtime; staging/production use distinct in-memory repositories |
| Pinned request | A request that captured `productionWorld` before a LIVE auto-promote to v2 keeps the v1 schema (no Location); the session pointer after promote may show Location |

This is `Request(q) ⇒ observations stay on the pinned runtime object`. It does **not** prove that every Host HTTP request binds an atomic active-pointer snapshot; a later lookup of `session.productionWorld()` can move.

## Verdict

Draft Location does not leak into production queries without publish/promote. A held production world stays on R0 while the session pointer advances. Still not RQ4 formal.
