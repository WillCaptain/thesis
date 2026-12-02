# 20261003 RQ2 resource-bound pilot (ISSUE-002 slice)

**Status:** `pilot` — not formal.  
**Track:** Ch.9 §9.5 RQ2 resource boundary / no silent truncation.  
**Out of scope:** permission (§9.6), publish (§9.8).

## Setup

- Fixture: Brick 24 Equipment / 63 Point (remapped IDs into one world).
- Test: `BrickRq2ResourceBoundPilotTest` — forced Stream via `LazySetValue.runInMemory`.
- Knob: `LazySetValue.STREAM_SAFETY_LIMIT`.

## Cases

| Case | Limit | Expression | Result |
|---|---:|---|---|
| B−1 overflow | 10 | `points.map(p -> p.iri).to_list()` (forced Stream) | `STREAMING_OVERFLOW` — table `point`, candidates 63, limit 10; no truncated list |
| B exact | 63 | same | full `ArrayValue` size 63 |
| Explicit take | 5 (global) | `points.take(3).map(…).to_list()` | size 3 (explicit LIMIT skips preflight; still not a silent full-table truncate) |

## Verdict

On the Brick fixture, unbounded forced-Stream materialisation **refuses** when over budget instead of returning a wrong truncated projection. Narrow pilot only: one materialisation entry (`boundedMaterialize` via map/to_list), not the full ISSUE-002 entry matrix (nested fallback, concurrent, all terminals).
