# 20261006 RQ4 live promote-gate attempt

**Status:** `pilot` — Ones on live world. **Not formal.**  
**World:** `769db209-e589-4f54-8190-8932959868f3` (`thesis-brick-experiment`).  
**Hard rules honored:** no delete/archive/rename/ingest/schema edit; no successful promote.

## Requested probe

Failing promote with wrong staging version (`99`), then ActiveAfter = production v10.

## What Ones could actually call

Canvas `world_promote` takes only `session_id` (Host-pinned). There is **no version selector**, so `promote(expected=99)` is **not expressible** on this surface.

Ones attempted a promote while pointing `session_id` at a non-current/nonexistent resource. Rejection:

```text
canvas_resource_conflict: session_id must target the current canvas resource
({"status":"error","error":"canvas_resource_conflict"})
```

This is a **Host canvas resource conflict**, not `staging_version_conflict` from `DefaultWorldReleasePublicationService`.

## Before / after

| | staging | production | equipments | points |
|---|---:|---:|---:|---:|
| Before | 10 | 10 | — | — |
| After | 10 | 10 | 24 | 63 |

v10 remained `is_current_staging` and `is_current_production`; `went_live` untouched. World still exists (`definition_count=13`).

## Verdict

- **Pass (narrow):** a rejected promote path did not move production or change counts; world not deleted.
- **Not shown:** immutable-release version gate (`staging_version_conflict`) on live Host tools.
- Local unit `BrickRq4ReleaseSafetyPilotTest` still covers the service-level version gate; that remains engine evidence until a live tool exposes `expected_staging_version` (or equivalent).
