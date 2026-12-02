# 20261003 RQ2 structural-illegal pilot (no auth)

**Status:** `pilot` — not formal.  
**Track:** Ch.9 §9.5 RQ2 (query correctness / reject-before-I/O for structural illegals).  
**Out of scope:** permission/field grants (§9.6), unknown-event loop (§9.7).

## Setup

- Fixture: `experiments/datasets/brick-1.4.4/fixture.json` (24 Equipment + 63 Point).
- Runtime: local ontology JUnit `BrickRq2StructuralIllegalPilotTest` (current entitir + gcp).
- Building-local IDs remapped into one world so global totals match the Ones pilot.

## Legal denotation

| Expression | Observed |
|---|---|
| `equipments.count()` | 24 |
| `points.count()` | 63 |
| Air_Flow_Sensor filter count | 1 |
| reverse `sum(points().count())` | 63 / 63.0 |
| empty filter `id < 0` | 0 |

## Structural illegal rejects (expanded)

| Probe | Rejected |
|---|---|
| unknown field `p.not_a_field` | yes |
| unknown nav `p.equipment().not_a_nav` | yes |
| unknown collection `not_a_collection.count()` | yes (null host / missing binding) |
| unknown set method `points.not_a_method()` | yes |
| unknown equipment field `e.not_a_attr` | yes |

## Verdict

RQ2 structural reject class expanded beyond the earlier two Ones probes; legal globals still match fixture totals. Still not formal (no frozen identity, no protocol-scale pairing, no resource-bound claim).
