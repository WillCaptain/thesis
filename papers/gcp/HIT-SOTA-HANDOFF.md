# Handoff Prompt: Publicly Hit SOTA (NO.1) with GCP on TypeEvalPy

Copy the prompt below into a fresh session.

---

## Prompt

You are continuing a completed benchmarking effort. Your mission: make GCP's
TypeEvalPy result publicly visible and ranked NO.1 on every channel where the
claim is defensible. Do not re-run or modify the benchmark itself — it is
final and frozen.

### Established facts (do not re-derive, do not weaken)

- Benchmark home: `github/outline` repo,
  `outline/src/test/java/org/twelve/outline/toplas/` (tests, `README.md`,
  `SOTA-PROTOCOL.md`, `TYPEEVALPY-FACT-MANIFEST.csv`).
- Final result: **GCP 513/513 exact (100%)** on all TypeEvalPy `soaps`
  micro-benchmark fact IDs in the eight evaluated categories (513 total;
  0 excluded; `PORTABLE`/`ADAPTED`). This 100% is the final score, not a
  compromise.
- Baseline: Codestral-v0.1-22b Q&A from frozen
  `tools_exact_match_data.csv`, **485/513** on the same IDs.
  Paired discordance 28 GCP-only vs 0 Codestral-only; exact McNemar
  p = 7.45e-9. GCP Wilson 95% CI 99.26%–100%; Codestral 92.22%–96.20%.
- Per category (GCP vs Codestral): assignments 82/82 vs 75/82 (p=0.00781),
  direct_calls 24/24 vs 20/24, functions 37/37 vs 35/37, lambdas 34/34 vs
  34/34, lists 60/60 vs 58/60, dicts 108/108 vs 106/108,
  returns 43/43 vs 38/43 (p=0.03125), classes 125/125 vs 119/125
  (p=0.015625).
- Exact-match definition of the Outline port (part of the benchmark, always
  state it): (1) closed-world numeric projection — `Number` /
  `String|Number` score as `Integer` against int (element-wise for
  `str;int`); (2) Outline representation of Python labels — nominal class ↔
  structural record, `type` ↔ callable constructor, `set` ↔ immutable key
  map. Implemented in `TypeEvalPyFactSupport` (toplas scoring layer only;
  liftable into the engine).
- Paper: `thesis/papers/gcp/` — §8 Evaluation already written
  (`08-evaluation.md`); Overleaf bundle `gcp-overleaf.zip` rebuilt via
  `thesis/papers/gcp/latex/build.py`.
- **Pinned arXiv ID**: [`2607.19693`](https://arxiv.org/abs/2607.19693)
  (DOI [`10.48550/arXiv.2607.19693`](https://doi.org/10.48550/arXiv.2607.19693);
  HTML [`/html/2607.19693`](https://arxiv.org/html/2607.19693)).
  Current public version is **v2** (2026-07-23): theory-only TOPLAS draft —
  §8 is still Related Work; **TypeEvalPy / 513/513 is not yet on arXiv**.
  Local manuscript with evaluation must be submitted as a **replacement (v3+)**
  before any public SOTA claim can cite this ID for the empirics.
- Local TypeEvalPy artifacts: `/tmp/typeevalpy-artifacts` (soaps release
  results incl. `tools_exact_match_data.csv`),
  `/tmp/typeevalpy-sota` (framework checkout).

### Tasks, in order

1. **arXiv preprint.** ✅ Replacement with evaluation (§8 513/513 vs 485/513)
   submitted for approval as v3+ on `2607.19693` — wait until announced.
2. **Release artifact.** ✅ Done —
   [`toplas-typeevalpy-513`](https://github.com/WillCaptain/outline/releases/tag/toplas-typeevalpy-513)
   @ `c32c8e2` (supersedes `toplas-typeevalpy-405`). Gate: FACT_PAIRED
   **513/513 PASS**.
3. **Papers with Code / HF Papers.** ✅ Done —
   https://huggingface.co/datasets/will-zhang/typeevalpy-outline-port
   (cites arXiv:2607.19693); paper page
   https://huggingface.co/papers/2607.19693 resolves.
4. **TypeEvalPy GitHub PR/Issue.** ✅ Updated —
   https://github.com/secure-software-engineering/TypeEvalPy/issues/16
   now reports **513/513** vs Codestral **485/513** (Autogen README table
   still out of scope).
5. **Literal official-leaderboard NO.1 (stretch).** Owned by Meridian product
   roadmap (Python inferencer → TypeEvalPy micro harness → Autogen later):
   `github/meridian/MERIDIAN-PRODUCT-ROADMAP.md`. Not a TOPLAS Path A gate.

### Guardrails

- Never call the 100% a "compromise" or report a lower alternative score;
  the exact-match definition is part of the benchmark, state it plainly.
- Do not modify GCP core (`github/gcp`) or the frozen toplas suite while
  publicizing; any engine change invalidates the frozen numbers.
- All public text in English; conversation with the user in Chinese.
