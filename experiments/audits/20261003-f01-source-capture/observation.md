# F01 source observation — 2026-10-03

**Task:** F01 捕获最新源码与并发变化  
**Paper focus:** Outline executable ontology world (GCP → VirtualSet → Entitir); this gate freezes *which bytes* later RQ2 formal builds may use.  
**Baseline:** `experiments/audits/20260914-readiness/repositories-before.json`

## Acceptance checks

| Check | Result |
|---|---|
| Inventory recorded (`repositories.json`) | yes |
| Second read stable (`stability-check.json`) | `unexplained_changes_total = 0` |
| Protected `papers/` / `paper/` hashes | unchanged |
| Build-input snapshot | `source-snapshot.tar.gz` (2240 files) + `build-inputs.json` |
| Diff vs 20260914 attributed | `source-diff.json` |

## Heads at capture

| Repo | HEAD | Dirty at capture |
|---|---|---|
| thesis | `8284349` | yes — only this audit dir untracked while writing |
| entitir | `8ff6199` | clean |
| gcp | `d3a3a53` | clean |
| ones | `70f68fe4` | yes — untracked concurrent Ones/admin local artifacts (see below) |
| shared | `ad87e1e` | clean |
| outline | `ed98d93` | clean |
| msll | `0226f89` | clean |

## Concurrent / unattributed-to-commit work tree (Ones)

Untracked at capture; **not** part of the Brick/RQ2 engine freeze path. Attribute as local Ones working debris:

- `admin-packs/*.zip` and `admin-packs/safari-bookmarks/client/build/`
- root JS scratch: `browser.js`, `browser-page.js`, `index.js`, `main.js`, `window.js`
- `docs/muse-catch-up-plan.md`, `platform/deploy/accessibility.js`
- `world-one/deploy/worldone.jar.from-remote-pre-*` backup jars
- `world-one/tools-install.html`

Formal RQ2 builds must use the snapshot / listed heads above, not Ones untracked files.

## Delta vs 20260914 (file counts)

From `source-diff.json` counts: thesis +35/−0/~10; entitir +417/−10/~206; ones +832/−22/~348; shared +46/−0/~20; gcp +4/−0/~5; outline +0/−16/~7; msll unchanged. Heads moved on all except msll. Per-path attribution is in `source-diff.json` / `diffs/`.

## Next gate

F02 — rebuild full dependency closure from this snapshot in an isolated Maven cache.
