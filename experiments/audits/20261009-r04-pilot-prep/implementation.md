# R04 implementation record (prep)

**Captured:** 2026-10-09  
**Status:** harness + sheets ready; blocked on R02 human labels for scoring  
**Live worlds:** not written.

## Delivered

- `protocol-draft.md`
- `system-outcome-sheet.csv` (132 rows, `system_label=not_run`)
- `executable-syn-subset.json` (24 definition_diff SYN ids)
- `engine-verdict-schema.json`, `failure-matrix-link.json`
- Entitir JUnit `Rq4DefinitionDiffVerdictHarnessTest` (system verdicts only)

## Blocked

- R02 `denominator-frozen.json`
- Full formal change-unit publish for all 60 SYN / 72 REAL

## Non-claims

`system_label` ≠ independent oracle. Author SYN hypotheses unused as gold.
