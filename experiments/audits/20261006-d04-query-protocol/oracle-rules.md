# Dual oracle rules (independent of Entitir)

## SQL oracle

- Engine: SQLite on tables built from `fixture.json` equipments/points (not live Ones).
- Statements: the per-sample `oracle_sql` in the fixture.
- Must not be generated from `GCPToSQL` output of the run under test.

## Python oracle

- Direct list/dict operations on the same mapped facts.
- Same comparison class as the sample (`scalar` / `bag` / `sequence`).
- Must not read Entitir eval displays to build the expected value.

## Illegal expected

- Source: schema of the fixture (field/collection/method names) plus the one-token mutation rule.
- Forbidden: “Entitir threw, therefore illegal.”

## Path reporting

If normal mode falls back to Stream, the sample records `fallback=true`. Calling the path `sql` because a flag is named SQL is forbidden.
