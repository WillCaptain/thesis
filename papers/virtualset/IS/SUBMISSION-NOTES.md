# Information Systems Submission Version

This folder is the compressed Information Systems version of the VirtualSet paper.

## Source Boundary

- Canonical long draft: `papers/virtualset/latex/`
- Canonical section documents: `papers/virtualset/00-abstract.md` through `10-conclusion.md`
- This folder must not become an independent source of truth.
- Canonical figure source: `papers/virtualset/latex/body.tex` figure environments, tracked by
  `FIGURE-MAP.md`.
- Files under `IS/generated/` are generated from the canonical long draft by
  `IS/extract_figures.py`; do not edit them by hand.

## Sync Rule

If an edit in `IS/` changes a data point, claim, interpretation, contribution boundary, threat
statement, or venue-positioning idea, sync the corresponding section document in
`papers/virtualset/` in the same work session.

Pure compression edits do not require sync:

- deleting detail already preserved in the long draft
- shortening prose without changing meaning
- moving detail to future supplementary material
- adjusting Elsevier/Information Systems formatting

Figure layout/content edits are not pure compression if they change the canonical figure. Update
the original figure in `../latex/body.tex`, then run `python3 extract_figures.py` from `IS/`.

## Current Claim Snapshot

- Headline corpus: BIRD evaluation split, 1,072 questions.
- Main comparison: VirtualSet vs direct SQL with official BIRD glossary plus SQL-side repair
  and denotation voting.
- Headline result: 724/1072 (67.5%) vs 681/1072 (63.5%), +43 questions, +4.0 points.
- McNemar exact: 106 VirtualSet-only vs 63 SQL-only, two-sided p = 0.00117.
- WELL-POSED diagnostic: 691/990 (69.8%) vs 651/990 (65.8%).
- Write-chain guard sanity corpus: TP=20, FN=0, FP=0, TN=10; 2.4 s mean, 2.2 s median.

## Intended Compression Direction

Keep the Information Systems spine:

1. LLMs need a safer generation target for reads and decisions.
2. VirtualSet is live and receiver-typed over runtime ontology worlds.
3. Reads execute by SQL pushdown or bounded stream interpretation with parity evidence.
4. BIRD shows a modest but statistically reliable advantage over matched direct SQL.
5. Actions reuse the typed expression substrate and are guarded before real-world effect.
6. Authorization can attach to receiver-scoped `can_chain` (architectural consequence only;
   not a measured security evaluation).

Do not expand this version back into the full ledger. Put detailed development history,
pre-registration deviation, extra figures, and long failure analysis in supplementary material
or the canonical long draft.

## Elsevier/IS Compliance Checklist (2026-07-25)

Done:

- Abstract compressed to 249 words (limit 250).
- Author block de-anonymized (IS uses single-anonymized review): Qunhui Zhang,
  Shanghai Jiao Tong University, corresponding author, will_zhang@sjtu.edu.cn.
- `highlights.tex` added: 5 bullets, all <= 85 characters.
- Back-matter declarations added in `main.tex`: CRediT, competing interest,
  generative-AI-in-writing, data availability, funding.
- `refs.bib` `dli-paper` entry de-anonymized.

Remaining before submission (author input required):

- Pin the GCP companion report on arXiv and add the identifier to `dli-paper`.
- Publish the reproducibility package (tagged commit / DOI) referenced in the
  Data availability statement and add its URL.
- Cover letter and 3-5 suggested reviewers in Editorial Manager.
