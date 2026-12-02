# D04 — query labels, oracles, pilot/formal split

**Captured:** 2026-10-06T09:09:16.237879+00:00  
**Does not run RQ2 formal. Does not mutate live worlds.**

## Denominator (pilot)

| Set | n | Identity |
|---|---:|---|
| Legal | **24** | `fixture.json` queries; 3 models × 8 ids; `brick-v1-bldg*-*` |
| Illegal | **5** | structural classes in `BrickRq2StructuralIllegalPilotTest` |
| LUBM 14 / WatDiv 20 | 0 in this denominator | frozen inputs (D03); not Entitir queries yet |

This is **not** the 300+ legal / 300+ illegal plan from EXECUTION-PLAN. That count is a **formal target after Q03**, not today's list.

## Paths (four-way)

1. Entitir **normal** (SQL pushdown allowed; fallback must be reported if it happens)
2. Entitir **forced-Stream**
3. Independent **SQL oracle** (`oracle_sql` + parameters in the fixture; SQLite on mapped tables)
4. Independent **Python interpreter** on mapped equipment/point facts (brick smoke script; does not call Entitir)

Illegal expected outcomes are **reject** with a named missing token. They are **not** taken from a successful Entitir derivation.

## Comparison

- scalar: equality (ints may match `63` / `63.0` only if documented)
- bag: multiset of projected values
- sequence: order-sensitive (ordered-window)
- reject: throwable/diagnostic contains the illegal token
- timeout / fail / unsupported: mutually exclusive with pass

Allowed outcomes remain the smoke set: pass, reject, fail, timeout, unsupported.

## Support domain

Brick **mapped supported fragment only** (D02: 24 equipment, 63 points). OWL/SHACL, feeds/hasPart, LUBM inference queries, WatDiv SPARQL templates = **unsupported** if someone submits them into RQ2 now.

## Pilot vs formal

| | Pilot (Q03) | Formal (G02) |
|---|---|---|
| Sample list | this inventory | freeze **after** Q03 bias report; new protocol id |
| Budget | Q01/Q02 must exist; pilot may still mark ISSUE-002 paths unsupported | no silent skip of overflow entries |
| Changing samples after freeze | forbidden without new protocol | forbidden overwrite of old run |

## Operator coverage gap (honest)

Pilot legal set covers count/filter/map/nav/order-window/empty. It does **not** cover union/intersect/except, group-by, or exists. Formal list must either add those or mark them unsupported with a reason — not pad with duplicate counts.
