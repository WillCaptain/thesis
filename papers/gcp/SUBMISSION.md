# GCP Path A — Finalize & Submit (TOPLAS)

> **Manuscript status**: theory spine closed (L0 OEM + L1 GCP + L2 Outline₀) **plus**
> principal types / relative completeness (Thm 4.8, Cor 4.9 on fragment ℱ); CRR rename done;
> §8.5 native-Python confirmation in (2026-08-13); real-world corpus **deferred** to a later revision.
> **Venue**: TOPLAS (Path A). CRR core held as OOPSLA fallback.
> **arXiv**: [`2607.19693`](https://arxiv.org/abs/2607.19693) (v2 is theory-only; v3 = full eval manuscript).
> **Upload bundle**: [`gcp-overleaf.zip`](gcp-overleaf.zip)

## Locked decisions

| Decision | Choice |
|---|---|
| Venue | TOPLAS first |
| Empirics in this paper | TypeEvalPy-paired inference (§8.2, 513/513) + native confirmation (§8.5) |
| Real-world corpus (§8.7) | **Deferred** — harness scaffolded but not in the v3 manuscript |
| VirtualSet / Python system evals | Companion papers only |
| Companion cites | `@virtualset-companion`, `@gcp-python-cgo` (arXiv placeholders) |
| Formal scope | L0 OEM + L1 GCP + L2 Outline₀ (P, T, T-this, C) + principal types (Thm 4.8) |
| Mechanization (G4) | Out of scope; bounded plan stated in §10.2 |
| Naming | "receiver-preserving `this`" (CRR) in this manuscript; companion keeps its own term |

## Done this session (2026-08-13)

- [x] Principal-types result folded: §4.9 (Def 4.5 fragment ℱ, Lem 4.2–4.3, Thm 4.8, Cor 4.9), App A.16, intro C2 / §1.3 / §1.4.
- [x] "future `this`" → "receiver-preserving `this`" across all sources + figures.
- [x] §8.2 tied to Cor 4.9; §8.4 threats upgraded.
- [x] §10.2 mechanization → bounded plan (OEM preorder + one convergence result + Thm 5.1 + Thm 4.8, Lean 4/Coq).
- [x] Meridian GT-dependence stripped: `canonicalize_facts_to_typeevalpy_gt` and helpers removed; strict oracle-free scoring only.
- [x] §8.5 native-Python confirmation written (§8.6 Takeaway); real-world corpus (§8.7) cut from the manuscript and deferred.
- [x] Corpus harness scaffolded in `meridian/scripts/corpus/` (retained as future-work scaffolding, not referenced by the paper).
- [x] Two stray backtick literals in Appendix A code blocks fixed.
- [x] Paper rebuilt (`pandoc` + Overleaf package); body.tex clean.

## Remaining author actions (in order)

1. **Rebuild** — `cd papers/gcp/latex && python3 build.py` (fix the pre-existing
   tectonic `xdvipdfmx` font issue separately, or build PDF in Overleaf).
2. **Overleaf** — upload `gcp-overleaf.zip`; `main.tex`; pdfLaTeX + BibTeX; skim
   for overfull boxes only.
3. **Authors / affiliation** — replace `Anonymous Authors` in `main.tex`.
4. **Companion arXiv IDs** — edit `latex/manual-refs.bib` (`@virtualset-companion`,
   `@gcp-python-cgo`) with `eprint`/`archivePrefix`/`primaryClass`; rebuild.
5. **arXiv v3** — replace `2607.19693` upload with the full-eval PDF; then cite v3
   from the VirtualSet/Python companions.
6. **TOPLAS** — submit via the journal portal (arXiv or publisher PDF per their rules).

## Deferred (post-v3, TOPLAS round 2 if asked)

- **Real-world corpus (§8.7)** — author `meridian/scripts/corpus/fact-manifest.csv`,
  run `run-meridian-corpus.py` + `run-baselines.py`, re-add §8.7 with numbers. The
  harness is already scaffolded; only the runs and the section re-insertion remain.

## Do not re-open for Path A

- VirtualSet BIRD / guard numbers in this paper
- Python AOT speedups / annotation-coverage tables
- Large Inferencer RQ campaign (optional insurance later, not a gate)
- DLI paper-level framing
