# R01 — release and storage ownership

**Captured:** 2026-10-06T09:09:16.237879+00:00  
**ISSUE-005 remains OPEN.** This records **actual** ownership, including shared repository.

## Environments

| Env | Runtime object | Version fields | Mutable? |
|---|---|---|---|
| draft | `WorldSession` definitions / draft store | `draftDirty`, recipe | yes |
| staging | `stagingWorld` | `stagingVersion`, `stagingMinorVersion` | dirty until promote |
| production | `productionWorld` / `liveWorld()` | `productionVersion`, `productionMajorVersion` | replace-on-promote, not in-place edit |
| request infer | `inferExecutionOnPublished` extra AST | published forest identity | per request; must not append to published ASF |

`promoteToProduction()` builds a **new** `OntologyWorld` via `buildRuntimeClone`, then switches pointers. `synchronized` is process-local, not a database transaction.

## Repository fact (do not euphemize)

`buildRuntimeClone()` **reuses** `providedRepository` or `WorldSession.repository` unless the caller passes a distinct `EntitirRepository` into `promoteToProduction(runtimeRepository)` or `buildRuntimeClone(repo)`.

Therefore: **runtime instance separation ≠ storage isolation.** ISSUE-005 stays open until R03/R04 observe two connections/transactions.

`promote()` (legacy) also clones with the default shared repository.

## Live Brick world

Ones production Brick `769db209` v10 is **outside** this contract's mutation set. R02 diffs use locked TTL + fixtures, not live metadata deletes.

F07 disposable Postgres is a **test cluster**, not production isolation evidence for that live world.

## Nine failure points (named for R03; not executed here)

parse, infer, published build, DDL, policy, staging test, promotion, event, rollback.

Each later inject must observe: active release identity, visible schema/query/action, and storage version **separately**.
