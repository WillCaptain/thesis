# R02 implementation record

## Delivered

- `real-changes.jsonl` / `real-changes-index.json`
- `synthetic-mutations.jsonl`
- `label-sheet.csv` (blank independent columns)
- `labeling-protocol.md`
- `denominator-proposal.json` (not frozen)

## Tooling (2026-10-09)

| Script | Purpose |
|---|---|
| `experiments/scripts/validate_r02_labels.py` | Structural + vocab check; exit 2 while blanks remain |
| `experiments/scripts/freeze_r02_denominator.py` | Writes `denominator-frozen.json` only after validate OK |
| `experiments/scripts/score_r04_system_vs_independent.py` | Post-R04 scoring vs frozen labels |

## Not delivered (blocks R02 completion)

- Independent rater labels
- Dispute adjudication log
- `denominator-frozen.json` for R04

## Non-claims

- Author `compatible_candidate` / `breaking_candidate` tags are not independent oracle labels.
- Compile/promote outcomes must not back-fill labels.
