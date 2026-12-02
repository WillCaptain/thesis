# 20261006 RQ4 published-build gate pilot

**Status:** `pilot` — not formal.  
**Track:** Ch.9 §9.8.2 published-build / promotion fail injection.  
**Live world:** not written, not deleted.

## What was tested

`BrickRq4PublishedBuildGatePilotTest` on Brick-shaped Equipment/Point via
`DefaultWorldReleasePublicationService`. After production is on immutable v1,
draft adds `Location` and the second `publishBuiltDraft` is failed at four points.

| Injection | Production ActiveAfter | Notes |
|---|---|---|
| `resolveDomains` throws | stays v1 Equipment/Point | no second release row; `wentLive` unchanged |
| `releases.save` throws | stays v1 | no second release row |
| staging repository throws | stays v1; staging pointer unchanged | release row for v2 may already exist; not went-live |
| production repository throws during LIVE auto-promote | stays v1 (no Location) | staging pointer advances to 2 before auto-promote; `wentLive` stays 1 |

## Verdict

Production ActiveAfter remains the prior Brick release under these publish-path failures.
Honest limit: staging pointer can advance before LIVE auto-promote fails; this is not full
atomic publish+promote, and not the nine-stage matrix.
