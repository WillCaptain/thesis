# 20261005 Brick live-world read-only recheck

**Status:** `pilot` — operator-reported Ones eval. **Not formal.**  
**Constraint:** no ingest / build / promote / schema / catalog / session-metadata writes.

## Observed

Ones report 2026-10-05, world `769db209-e589-4f54-8190-8932959868f3` (`thesis-brick-experiment`):

| Pointer | Value |
|---|---|
| staging_version | 10 (Ones: v11 exists as a later build, not current staging) |
| production_version | 10 |
| eval env | production, `dry_run: true`, `persisted: false` |

| Expression | Observed | Fixture |
|---|---|---|
| `equipments.count()` | 24 | 24 |
| `points.count()` | 63 | 63 |
| Air_Flow_Sensor count | 1 | 1 |
| reverse nav sum | 63.0 | 63 (display `63.0` vs integer 63; cardinality matches) |

Graph: 13 definition nodes. Data-bearing: Equipment 24, Point 63. Empty types: Location, Meter, Sensor + 8 joined subtypes (Alarm, Temperature_Sensor, Humidity_Sensor, CO2_Sensor, Pressure_Sensor, Flow_Sensor, Power_Sensor, Occupancy_Sensor).

## Scope

This restores the 2026-10-03 denotation counts after the entitir-server data wipe/rebuild. It does **not** freeze identity, does **not** rerun the 24-sample smoke matrix, and does **not** make the extra empty types a formal compatibility oracle. Independent additive/breaking labels are the local `20261005-rq4-compatibility-label-pilot`.
