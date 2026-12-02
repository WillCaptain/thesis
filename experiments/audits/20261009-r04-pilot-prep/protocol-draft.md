# R04 pilot protocol (prep — not formal)

## Goal

Produce **system** release/compat outcomes for R02 change units and R03 failure phases, then score against **human** R02 labels after freeze. Never author `independent_label`.

## Inputs

- R02 pack: `20261007-r02-compat-labels/`
- R03 pack: `20261007-r03-failure-injection/`
- JUnit: `Rq4DefinitionDiffVerdictHarnessTest`, `ReleaseFailureInjectionTest`, existing BrickRq4* pilots

## Procedure

1. Wait until `denominator-frozen.json` exists (human R02 complete).
2. Run suggested Maven suite in `junit` notes / A06 `junit-suite.json`.
3. Fill `system-outcome-sheet.csv` `system_label` for executable SYN subset from harness output.
4. Record failure-phase oracle rows (pointer/schema/data/decision/event) from R03 reuse.
5. Run `score_r04_system_vs_independent.py`.
6. Keep effective counterexamples; narrow C4 rather than deleting failures.

## Executable classes

| Class | Meaning |
|---|---|
| `definition_diff` | SYN units harness can exercise via JSON schema diff ± publish |
| `protocol_deferred` | Needs richer world/Host fixtures at formal |
| `ttl_observe_only` | REAL Brick TTL; human label primary; mapping only if D02 fragment applies |

## Non-claims

This prep pack is not R04 done and not ISSUE-005 closed.
