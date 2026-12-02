# F01 source observation — 2026-10-06 (freeze refresh)

**Task:** F01 refresh — capture current work-tree bytes for freeze path (replaces Oct 3 capture as the build identity for F02+).  
**Paper focus:** Outline executable ontology world (GCP → VirtualSet → Entitir); this gate freezes *which bytes* later RQ2 formal builds may use.  
**Baseline for source-diff:** `experiments/audits/20260914-readiness/repositories-before.json`  
**Prior incomplete capture:** `experiments/audits/20261003-f01-source-capture/` (kept for history; not spliced).

## Acceptance checks

| Check | Result |
|---|---|
| Inventory recorded (`repositories.json`) | yes |
| Second read stable (`stability-check.json`) | `unexplained_changes_total = 0` |
| Protected `papers/` / `paper/` hashes | unchanged |
| Build-input snapshot | `source-snapshot.tar.gz` (2415 files) + `build-inputs.json` |
| Diff vs 20260914 attributed | `source-diff.json` |
| Disposable workspace | `/tmp/thesis-f01-workspace-20261006` |

## Heads at capture

| Repo | HEAD | Dirty at capture |
|---|---|---|
| thesis | `4ffab50e27e1` | yes — `prepare_workspace.py` (adds application/persistence/client/aipp-invocation-java to freeze snapshot); this audit dir + leftover `20261003-f02-dependency-closure/` untracked |
| entitir | `cf95f8a928c1` | clean |
| gcp | `dbfa10d3c9a2` | yes — tracked edit `src/main/java/org/twelve/gcp/outline/adt/Entity.java` (included in snapshot bytes) |
| ones | `be69c968d09b` | yes — concurrent Ones/admin local work (see below) |
| shared | `251476a77102` | clean |
| outline | `f6b5a5171d94` | yes — tracked edit `outline/src/test/java/EllipsisInheritanceTest.java` (in snapshot; tests skipped at F02) |
| msll | `0226f8962467` | clean |

## Snapshot module set (build-inputs)

Relative to github sibling root, `prepare_workspace.py` now copies:

- `gcp`, `msll`
- `outline/outline`, `outline/outline-runtime`, `outline/outline-ai-plugin`
- `shared/llm-shared`, `shared/db-ops`, `shared/aipp-protocol`, `shared/aipp-invocation-java`, `shared/aipp-protocol-spring`, `shared/outline-editor`
- `entitir/ontology`, `entitir/aip`, **`entitir/application`**, **`entitir/entitir-persistence`**, **`entitir/entitir-client`**, `entitir/world-entitir`
- `shared/theme/aipp-themes.json`

The Oct 3 snapshot omitted `application` / persistence / client / `aipp-invocation-java`, which blocked F02 at `world-entitir` compile.

## Concurrent / unattributed-to-commit work tree (Ones)

Ones dirty at capture; **not** part of the Brick/RQ2 engine freeze path. Attribute as local Ones working debris (status list in `repositories.json`). Formal RQ2 builds must use the snapshot / listed engine heads above, not Ones untracked or dirty Ones files.

## Next gate

F02 — rebuild full dependency closure from this snapshot in the isolated Maven cache under `/tmp/thesis-f01-workspace-20261006/m2`, including `application` before `world-entitir`.
