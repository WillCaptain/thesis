# D01 — source / license / redistribution inventory

**Task:** Freeze identities of Brick schema, Mortar instance models, and auxiliary text-to-SQL corpora used around F03/F08.
**Captured:** 2026-10-06T04:10:34.306977+00:00
**Writes:** thesis audit pack only. Locked TTL/LICENSE bytes were checksummed, not overwritten. Live Ones/Brick world metadata was not touched.

## Verdict

| Asset | Identity | License (this audit) | Redistribution |
|---|---|---|---|
| Brick 1.4.4 / 1.4.3 / 1.4.2 Turtle | SHA-256 match lock; live ETag match | BSD-3-Clause (Brick Consortium LICENSE at v1.4.4 + GitHub SPDX) | Allowed with BSD notice |
| Mortar `bldg1/2/3.ttl` | SHA-256 match lock; live ETag match; listed on brickschema.org/resources | **NOASSERTION** for instance dumps | Do not treat as BSD-cleared for public pack; software repo Mortar is BSD-3-Clause |
| Spider | Not in thesis git; local machine copy only | GitHub code Apache-2.0; dataset not SPDX-upgraded here | Do not vendor into thesis/ |
| BIRD | Not in thesis git | DAMO-ConvAI MIT; dataset dump NOASSERTION | Do not vendor into thesis/ |
| LUBM / WatDiv | Not frozen | n/a | D03 |

Checksum verification: **all_match = True**.

Live origin ETags for the seven locked URLs (three Brick TTL, three Mortar TTL, Brick LICENSE) **match** `sources.lock.json` as of this HEAD pass.

## Brick ontology

Official distribution: https://brickschema.org/resources/ — Brick 1.4.4 dated 2025-05-01. Locked retrieval 2026-09-14.

`Brick-LICENSE` in the dataset raw dir is BSD-3-Clause. GitHub `BrickSchema/Brick` SPDX is BSD-3-Clause. This closes the ontology license item.

## Mortar instances

brickschema.org/resources describes Mortardata Brick Models as anonymized representations originally published in the Mortar paper (BuildSys 2018). The three locked files still resolve at:

- https://brickschema.org/ttl/mortar/bldg1.ttl
- https://brickschema.org/ttl/mortar/bldg2.ttl
- https://brickschema.org/ttl/mortar/bldg3.ttl

The Mortar **software** repository https://github.com/SoftwareDefinedBuildings/mortar is BSD-3-Clause. That does **not** automatically SPDX the brickschema.org Turtle dumps. `sources.lock.json` already records `NOASSERTION: model-specific license not yet verified`. D01 **keeps** that field. Public artifact release of the three buildings still needs an author/legal call; research citation of the public URLs is recorded.

**Swap policy:** later Brick/Mortar revisions must not replace these SHA-256 identities for RQ2/RQ4 numbers.

## Auxiliary corpora (not Brick protocol inputs)

Spider (`yu2018spider`) and BIRD (`li2023bird`) exist as machine-local directories used by optional Entitir profiles. F08 default-offline treats them as absent. They are **not** copied into `thesis/experiments/datasets/`. Spider 2.0 is citation-only (`lei2025spider2`).

LUBM and WatDiv remain **unfrozen**; D03 owns generator/version/seed.

## What this does not claim

- Not a formal RQ2/RQ4 result.
- Not permission to ingest Brick into a live world.
- Not a license upgrade of Mortar TTL in `sources.lock.json`.
