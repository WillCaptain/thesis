# D02 — Brick mapping-loss audit (bldg1–3)

**Task:** Explain 53/3 fragment exclusions and smoke-cap truncation; separate original RDF, mapping, inference, overlay.
**Captured:** 2026-10-06T04:10:34.306977+00:00
**Source:** `fixture.json` `mapping_report` only (no re-parse that would rewrite the fixture; no live ingest).

## Layering

| Layer | This fixture |
|---|---|
| Original RDF | Locked Mortar TTL (D01). Triple totals 532 / 604 / 64. |
| Inference | **None.** Eligibility uses named `rdfs:subClassOf` fragment only. OWL equivalence, restrictions, imports, SHACL are listed unmapped. |
| Mapping | Author Entitir Equipment/Point + unique-owner `hasPoint`/`isPointOf`. `kind` = lexicographically first supported type; all original types kept as `source_types`. |
| Overlay | None (protocol limitations: no policy/action/LLM). |

**Supported:** selected pairs after eligibility + SHA-256 rank + cap 32 (seed 42).
**Unsupported:** everything in `unmapped`, plus `outside_named_subclass_fragment`, plus `omitted_by_smoke_cap`.

## Per-model loss

| Model | Triples | Explicit ownership pairs | Eligible | Excluded (outside named subclass fragment) | Smoke-cap omitted | Selected (= points) | Equipment |
|---|---:|---:|---:|---:|---:|---:|---:|
| bldg1 | 532 | 93 | 93 | 0 | **61** | 32 | 15 |
| bldg2 | 604 | 76 | 23 | **53** | 0 | 23 | 7 |
| bldg3 | 64 | 11 | 8 | **3** | 0 | 8 | 2 |
| **sum** | 1200 | 180 | 124 | **56** | **61** | **63** | **24** |

The “53/3” workboard numbers are **bldg2 / bldg3** `outside_named_subclass_fragment` counts. They are **not** smoke-cap losses. bldg1 has no fragment exclusions; its loss vs explicit pairs is the **32-pair smoke cap** (61 omitted).

## What 24/63 may be used for

Sealed smoke denotation (equipment 24, point 63) is the mapped **supported** slice, not Mortar completeness. Formal RQ2 text must say:

- original graphs are larger (1200 triples across three files);
- 56 ownership pairs are out of the named subclass fragment;
- 61 bldg1 pairs are eligible but dropped by the smoke cap;
- remaining predicates (feeds/hasPart/timeseries/external refs/labels/…) are unmapped.

This audit does **not** mint a formal RQ number.

## Files not changed

`sources.lock.json`, raw TTL, `fixture.json` — read only.
