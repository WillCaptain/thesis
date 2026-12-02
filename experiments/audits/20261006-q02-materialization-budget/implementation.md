# Q02 implementation record

**Captured:** 2026-10-06T09:17:05Z  
**Entitir:** `41c8f471c92f14f1fc1a5fb11cada1dbeca8358b` (`main`, Q02-only)  
**Environment:** Darwin 24.2.0 arm64, OpenJDK 21.0.6 Homebrew  
**Live worlds:** not written.

## Behaviour change

`LazySetValue.ensureWithinMaterializeBudget()` always `COUNT`s the current spec (WHERE/LIMIT/OFFSET via subquery) and raises `STREAMING_OVERFLOW` if `candidateCount > STREAM_SAFETY_LIMIT`. `boundedMaterialize()` no longer skips that check when `spec.limit() != null`.

Hooked entries:

- `boundedMaterialize` / Stream fallback
- interpreter `group_by` (`materializeForGroupBy` → `boundedMaterialize`)
- `to_list`
- `each` / `reduce` (COUNT then `findAll`)
- `OntologyWorld.evalFilter` LazySet `findAll`

Unchanged / out of this client contract:

- SQL-only aggregates (`count`/`sum`/SQL `GROUP BY` that never load source rows)
- SQL engine buffers / JVM heap / Postgres `work_mem`
- already-loaded `StreamSetValue` operators (budget applies at the SQL→Stream switch)

`runtime.md` no longer describes LIMIT-injection as the overflow policy.

## Tests (local JUnit, default-offline SQLite)

| Suite | Result |
|---|---|
| `MaterializationBudgetContractTest` | 7 run, 0 fail |
| `BrickRq2ResourceBoundPilotTest` | 3 run, 0 fail |
| `EvalFilterSelectionTest` | passed (downstream `take` still cannot bypass an unbounded in-memory source) |
| `OntologyWorldTest` overflow methods | passed as part of the same Surefire invocation |

Command:

```
cd ontology && mvn -q -Dtest=MaterializationBudgetContractTest,BrickRq2ResourceBoundPilotTest,EvalFilterSelectionTest,OntologyWorldTest#test_streaming_overflow_raises_not_truncates+test_streaming_within_budget_returns_full_result test
```
