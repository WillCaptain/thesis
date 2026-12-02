# CCF-A Gap-Closure Plan (GCP paper → TOPLAS)

> **Updated**: 2026-08-13. Supersedes the "4 gaps" of `QUALITY-ASSESSMENT.md` (G1–G3 are now DONE;
> G4 mechanization still deferred). This is the *current* view of what actually stands between the
> manuscript and a defensible CCF-A outcome.
>
> **Bottom line**: the manuscript is now a *complete, layered formal system* (L0 OEM / L1 GCP / L2
> Outline₀, Thm P/T/T-this/C) **plus a principal-types / relative-completeness result** (Thm 4.8,
> Cor 4.9 on the rank-1 read-only fragment ℱ), plus a SOTA-facing evaluation. It is no longer
> "CCF-B + CCF-A journal" — it is "CCF-A journal (TOPLAS) with two concrete, closeable gaps, both in
> the evaluation." The theory spine is closed; the empirical claim is the remaining frontier.

---

## Where the paper actually stands (vs the arXiv v2)

| Component | State | Note |
|---|---|---|
| L0 OEM (Thm 3.1, Prop 3.2) | ✅ done | App A.1–A.2 |
| L1 GCP (Thm 4.1–4.7) | ✅ done | App A.3–A.10; 4.6 outer-bound re-proofed dual-metric |
| L2 Outline₀ typing + opsem | ✅ done | `g1-outline0-typing.md`, `FORMAL-CORE.md`, App B |
| L2 safety (P, T, T-this, C) | ✅ done | App B; this closed QUALITY-ASSESSMENT gaps G1–G3 |
| §8 TypeEvalPy eval | ✅ present | **but Outline-port 513/513, not native** (see Gap 2) |
| refs.bib / LaTeX / Overleaf | ✅ done | `latex/build.py` OK |

The QUALITY-ASSESSMENT's four gaps (complete typing system, opsem+progress, runtime subject reduction,
mechanization) are **3/4 closed**. The remaining gaps below are the *new* frontier, and the first one
was never on the original list.

---

## Gap 1 — No principal-types / completeness theorem (★ highest value) — DONE

**Symptom.** The paper proved GCP is *sound* and *terminating* but never said how *precise* it is.
"513/513 exact (100%)" therefore rested on an empirical observation over a self-bounded domain, which a
TOPLAS reviewer will call tautological ("any finite abstract domain is complete on itself").

**Status: FOLDED (2026-08-13).** The principal-types result is now in the manuscript: §4.9
(Definition 4.5 fragment ℱ, Lemma 4.2 value-collection exhaustiveness, Lemma 4.3 join-completeness,
Theorem 4.8 principal types, Corollary 4.9 exact-match completeness), Appendix A.16 (full proof), and
the C2 contribution / §1.3 claim / §1.4 organisation. Lemma 4.2's value-collection enumeration was
validated against the engine (four paths to `addExtendToBe`: `Assignable.assign`, `ArgumentInference`
default values, `FunctionCallInference` projection write-back, `SumADT` option merge). The draft's
placeholder numbering (Thm 4.10 / Cor 4.11 / Lem 4.12–4.13) was renumbered to the manuscript's next free
sequential numbers (Thm 4.8 / Cor 4.9 / Lem 4.2–4.3).

**Cost.** Already paid. ~1 theorem + 1 corollary + 2 lemmas in §4.9, ~1 pp Appendix A.16.

---

## Gap 2 — Evaluation is indirect (Outline port) + weak baseline

**Symptom A (indirect).** §8 reports 513/513 on *manually adapted Outline ports*, and §8.4 concedes
"not a re-execution of Python binaries inside TypeEvalPy's harness." A reviewer's first substantive
attack is "you did not run the benchmark you are claiming to win."

**The fix already exists in the repo.** Meridian already scores **513/513 (100%) on the native Python
TypeEvalPy path in `strict` mode (no expected-type peeking)**:

- `github/meridian/meridian-python/docs/typeevalpy-micro-progress.md` — primary gate is strict exact
  `(file,line,col,kind,symbol)` pairing, `uses expected types? no`.
- `github/meridian/typeevalpy-adapter/` — Docker harness drop-in (`runner.py`, pysonar2-shaped).
- Reproducible: `python3 scripts/run-typeevalpy-micro-progress.py --mode both ...`.

**Action (recommended).** Add a §8.6 "Native-Python confirmation" that reports the Meridian strict
513/513 as an *independent* corroboration of the Outline-port result, using the same fact-ID manifest.
This does **not** reopen the locked "Python AOT speedups" decision (that is a different claim); it is
the *inference* result, which is squarely in-scope for an evaluation section. Keep the Outline port as
the primary paired comparison (it is what enables the apples-to-apples McNemar vs Codestral), and
present Meridian-native as "same engine, native harness, same fact IDs, same 100%."

**Symptom B (baseline).** The only paired baseline is Codestral-v0.1-22b (a 2024 model). For CCF-A you
need the classical tools (Pyright, Type4Py, HiTyper, HeaderGen) and at least one current LLM on the
same fact IDs. Note the ICSE-study classical numbers (HeaderGen 564/845 etc.) already exist in the
landscape text — elevate them to an actual per-ID paired comparison, and re-run a current LLM rather
than citing a frozen 2024 CSV.

**Cost.** Days of engineering (the harness exists), not months. Highest empirics ROI.

---

## Gap 3 — "future `this`" reads as a grammatical artifact

**Symptom.** The receiver-preservation mechanism is called **"future `this`"** throughout (23× in
`latex/body.tex`, plus figure captions). To a reader it reads as "in the future, this …" — a
placeholder, not a coined term — and it collides with the standard PL meaning of "future/promise."
A TOPLAS reviewer will stumble on it in the abstract.

**Fix (cheap, reversible).** In the GCP manuscript, stop using "future `this`" as a bare proper noun.
Use **"receiver-preserving `this`"** or **"the `this{…}` extension"**, and mention the coinage once
("which we call *future this* in the companion systems paper [CRR]"). This keeps the cross-reference to
`future-this-crr` intact while fixing the reading. The code's canonical term — **Concrete Receiver
Retention (CRR)** — is the natural fallback name.

**Cost.** A careful find/replace across the 12 numbered `.md` sources + `fig-04` caption, then
`python3 latex/build.py`. ~1 hour. Zero theoretical risk.

---

## Gap 4 — Mechanization (G4) — keep deferred, but state the plan

**Status.** Deliberately out of scope for Path A (see `SUBMISSION.md`). Do **not** reopen now. But the
paper's §10.2 already frames mechanization as future work; upgrade that paragraph to name the *specific*
target (OEM preorder + one convergence result + Theorem 5.1, in Lean or Coq) so a reviewer sees a
concrete, bounded plan rather than a hand-wave. If TOPLAS round 1 asks for it, this is the decision
point to re-evaluate.

---

## Recommended execution order

| Order | Action | File(s) | Risk | Payoff |
|---|---|---|---|---|
| 1 | Fix "future `this`" naming | `01`–`10`, `fig-04`, `abstract` | none | **DONE** |
| 2 | Fold in `principal-types.md` as §4.9 + App A.16 | `04-gcp.md`, `appendix-a.md`, `01-intro.md` (C2) | low | **DONE** |
| 3 | Add §8.5 native-Meridian confirmation; defer §8.7 corpus/baselines | `08-evaluation.md`, `meridian/scripts/corpus/` | low | **DONE** (native in; corpus deferred) |
| 4 | Tighten §10.2 mechanization plan | `10-conclusion.md` | none | **DONE** |
| 5 | Prove 513/513 ⊂ ℱ (benchmark lies inside the completeness fragment) | `principal-types.md` / §8.4 | low | **DONE** |
| 6 | arXiv v3 replacement + TOPLAS submit | `SUBMISSION.md` | — | ship |

Step 3 is now split: §8.5 native-Python confirmation is **in the manuscript**; the
real-world corpus (§8.7) is **deferred** — its harness lives in
`github/meridian/scripts/corpus/` (`run-meridian-corpus.py`, `run-baselines.py`,
`corpus-manifest.csv`, `fact-manifest.template.csv`, `README.md`) as scaffolding, but
it is not referenced by the v3 manuscript. The remaining work is step 6 (see
`SUBMISSION.md`).

---

## What I would *not* do (respecting locked decisions)

- ❌ Do **not** reopen "Python AOT speedups" in this paper (companion paper owns it; §8.6 native result
  is inference-only, a different claim).
- ❌ Do **not** fold VirtualSet BIRD/guard numbers in (companion owns them).
- ❌ Do **not** rename the mechanism in the *companion* CRR paper — only in this manuscript.
- ❌ Do **not** claim completeness for *all* programs; the fragment ℱ is the point.
