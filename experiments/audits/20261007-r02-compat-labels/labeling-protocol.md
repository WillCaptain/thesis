# R02 labeling protocol

**Independent labels must not be produced by `WorldCompileService`, promote success, or this agent.**

## Units

| Series | File | Count (pack) |
|---|---|---|
| `REAL-###` | `real-changes.jsonl` | Brick 1.4.2→1.4.3→1.4.4 atomic ontology diffs |
| `SYN-###` | `synthetic-mutations.jsonl` | Controlled Entitir Equipment/Point world mutations |

Do not duplicate `REAL` rows to inflate N. If formal needs a different N, re-freeze with an explicit deviation note.

## Label vocab

- `compatible` — after a correct release procedure, existing supported queries/actions/permissions on the mapped fragment keep intended behavior (or change only as documented aliases).
- `breaking` — without migration/bridge, some previously supported behavior fails or silently drifts.
- `unsupported` — outside thesis support domain (ignore for RQ4 denominator, keep row).
- `needs_discussion` — rater conflict; goes to adjudication.

## Process

1. Rater A fills `independent_label` + `independent_rater_id` + `confidence` on `label-sheet.csv` (or a copy).
2. Optional Rater B on a ≥20% sample (stratify REAL/SYN); disputes → `dispute=true`.
3. Adjudicator (not the compile oracle) fills `adjudication` for disputes.
4. Freeze `denominator-frozen.json` with exact counts by label × source before R04.

## Author hypothesis column

`author_hypothesis` on SYN rows is **author design intent only**. It is not an independent label and must not be copied into `independent_label` without human review.
