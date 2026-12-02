# F05 — hosting / business E2E cascade closure

**Task:** 收敛 hosting 与业务 E2E 级联失败  
**Finding:** On the 20261006 frozen re-run, the P0 hosting/E2E failure clusters from Sep 14 are fully green. No additional product patch in this gate.

## Pre-fix (20260914 ontology attempt-01)

| Class | Non-pass (fail+error) | Passed |
|---|---:|---:|
| `InteractionHostingTest` | 18 | 1 |
| `WillOnboardingE2ETest` | 9 | 1 |
| `PowerGridFaultE2ETest` | 8 | 2 |
| `RetirementLaptopTraceTest` | 5 | 1 |
| `EaiOnboardingActionPersistTest` | 2 | 3 |

Verification plan P0/F05 called for tracing the first schema/enum/state/event failure and separating fixture vs implementation cascade.

## Post-fix (20261006 F03 freeze)

All of the above classes are **100% passed** on `entitir/ontology` (suite 1289/1289). Counts:

| Class | Result |
|---|---|
| `InteractionHostingTest` | 19/19 passed |
| `WillOnboardingE2ETest` | 10/10 passed |
| `PowerGridFaultE2ETest` | 10/10 passed |
| `RetirementLaptopTraceTest` | 6/6 passed |
| `EaiOnboardingActionPersistTest` | 5/5 passed |

Source: `experiments/audits/20261006-f03-failure-triage/baseline.json`. Cleared ontology keys include these classes in `failure-triage.json` → `cleared_old_failures["entitir/ontology"]`.

## Fixture vs implementation

Sep 14 symptoms mixed lowercase enum fixtures, missing world setup, and cascade NPEs/empty serials. The freeze build no longer reproduces those first-failure signatures; recovery-chain classes under the same suite also pass. Remaining open items (decision-executor validation drift, Spider corpus, PG skips) are **not** hosting/E2E cascade failures and belong to F06/F07.

## Live worlds

Untouched.
