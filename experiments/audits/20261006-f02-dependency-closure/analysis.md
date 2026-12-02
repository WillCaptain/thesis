# F02 dependency closure — 2026-10-06

**Task:** Offline `clean install -Dmaven.test.skip=true` of the full freeze reactor from the F01 disposable workspace.  
**Workspace:** `/tmp/thesis-f01-workspace-20261006`  
**Maven local:** `/tmp/thesis-f01-workspace-20261006/m2` (copy of host `~/.m2/repository` at F01 prep; installs recorded here)  
**Source identity:** `experiments/audits/20261006-f01-source-capture/`  
**Prior incomplete attempt:** `experiments/audits/20261003-f02-dependency-closure/` (`world-entitir` exit 1 — missing `application` in install list / snapshot)

## Result

All **16** modules exited **0**. See `closure.json`, per-module `*.log`, `installed-snapshots.json` (SHA-256 of installed `*-1.0-SNAPSHOT.jar`), `module-dependency-mentions.json`.

## Bootstrap order

1. `gcp`
2. `msll`
3. `outline/outline`
4. `outline/outline-runtime`
5. `shared/llm-shared`
6. `shared/db-ops`
7. `shared/aipp-protocol`
8. `shared/aipp-invocation-java` *(required by `world-entitir`; now in snapshot + install)*
9. `shared/aipp-protocol-spring`
10. `shared/outline-editor`
11. `entitir/ontology`
12. `entitir/aip`
13. **`entitir/application`** *(fixes Oct 3 compile gap: `RuntimeEvaluate`, `WorldVersionService`, …)*
14. `entitir/entitir-persistence`
15. `entitir/entitir-client`
16. `entitir/world-entitir`

`outline/outline-ai-plugin` remains in the F01 source snapshot for later smoke/formal packaging but was not required for this Host reactor install.

## Remaining non-rebuildable notes

- Offline mode (`mvn -o`) still **resolves third-party artifacts from the seeded local cache** copied at F01 prep. SNAPSHOT **sibling** jars listed in `installed-snapshots.json` were rebuilt from the frozen source tree in this run.
- Work-tree dirties included in the F01 bytes: `gcp` `Entity.java`, `outline` test file (tests skipped here). Engine HEADs and hashes are in the F01 `repositories.json` / `build-inputs.json`.
- No live Brick world or entitir-server data-dir was touched.

## Next gate

F03 — re-run old failure clusters against this frozen build (still not formal RQ2/RQ4).
