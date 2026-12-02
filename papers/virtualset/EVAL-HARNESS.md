# VirtualSet — minimal evaluation harness (index)

> **Created**: 2026-06-16
> **Purpose**: the smallest *runnable, honest* evaluation that exercises the implemented system — the four-step loop (§6.0.1) over a small corpus — and produces the four headline metrics. Start here before the full Spider/KQA-Pro matrix (§8 / TODO #11).
> **Integrity rules**: (1) no fabricated numbers — every metric is produced by a real run; (2) live-LLM runs are **gated on `LLM_API_KEY`** and skip cleanly without it; (3) offline tests are deterministic (scripted LLM or pure white-box) so CI stays green and the harness wiring is self-verifying.

All runners live in `entitir/aip` and write CSVs to `entitir/aip/target/paper-reports/`.

## Measured results (2026-06-16, DeepSeek-chat, full 4-step loop)

Full writeup in [RESULTS-2026-06-16.md](RESULTS-2026-06-16.md). Real runs, no fabricated numbers; small samples (DeepSeek-chat) — directional.

- **Gold self-check**: 50/50 canonical gold expressions match their oracle (100%) — pipeline sound across all 6 categories.
- **EX@1** (full 50, full orchestrator loop): **15/50 = 30%**. All failures semantic/shape, **zero identifier hallucinations** (substrate holds). Caveat: FILTER_TO_LIST 0/8 is largely an oracle artifact (agent returns name-structs, oracle expects id-lists) → true semantic accuracy higher.
- **VERIFIER efficacy** (synthetic 3 correct / 4 wrong): baseline FA 0% / catch 50% → **after operation-type/predicate checklist: FA 0% / catch 100%**. On real output: baseline flagged 0/50; improved flagged 2/15 (both genuine, 0 false-alarms).

The verifier-prompt fix (terminal-op must match the question's quantity word; predicate literal not inverted) was applied and re-measured — catch-rate 50%→100% with no new false alarms.

## The four metrics → their runners

| Metric | What it measures | Runner | Mode | Status |
|---|---|---|---|---|
| **HALL** | identifier-hallucination rate of converged chains (should ≈ 0 by substrate construction) | `paper/ExperimentB_HallucinationInterception` | offline white-box (`EvalExpressionTool`) | exists |
| **RS-VIOL** | receiver-level violation: a *globally-valid-but-receiver-invalid* identifier accepted on a multi-hop trap (RQ6) | `paper/ExperimentRQ6_ReceiverLevel` (trap corpus `resources/paper/experiment-rq6/receiver-trap-corpus.json`) | offline white-box | exists |
| **EX@1** | end-to-end execution accuracy: full 4-step orchestrator loop over the 50-question gold corpus, scored by oracle | `org.twelve.entitir.aip.EndToEndAccuracyHarness` (gold `ExperimentA_Corpus.corpus()`, oracle `PaperEvalOracle`, corpus-seeded world) | offline gold self-check **+** live (`LLM_API_KEY`) | **wired this session, in-repo (no missing data)** |
| **VERIFIER** *(new, 2026-06-16)* | does the step-3 clean-session verifier catch intent-mismatched-but-clean answers (the silent-wrong class)? catch-rate / false-alarm | `org.twelve.entitir.aip.VerifierEfficacyHarness` | offline scripted **+** live (`LLM_API_KEY`) | **new this session** |

The VERIFIER metric is the one that validates the code we just built (`verifyAnswerConfidence`). HALL/RS-VIOL/EX@1 reuse the pre-existing paper harness.

## How to run

```bash
cd entitir/aip
# offline, deterministic (no network, always runnable):
mvn -DforkCount=0 -Dtest=VerifierEfficacyHarness#scripted_harness_classifies_deterministically test
mvn -DforkCount=0 -Dtest=ExperimentRQ6_ReceiverLevel test          # RS-VIOL (white-box)
mvn -DforkCount=0 -Dtest=ExperimentB_HallucinationInterception test # HALL (white-box)

# live (real LLM) — set a key first; runners skip cleanly without it:
export LLM_API_KEY=sk-...           # optional: LLM_BASE_URL, LLM_MODEL (default DeepSeek)
mvn -DforkCount=0 -Dtest=VerifierEfficacyHarness#live_verifier_efficacy test
mvn -DforkCount=0 -Dtest=ExperimentA_EndToEndAccuracy test          # EX@1 end-to-end
```

CSVs land in `target/paper-reports/` (`verifier-efficacy-{scripted,live}.csv`, `experimentB-*.csv`, RQ6 CSV, table-6-A).

## VERIFIER harness shape (`VerifierEfficacyHarness`)

A labelled corpus of `(question, VirtualSet expression, result, gold ∈ {CORRECT, WRONG})`. WRONG cases execute fine but answer a *different* question (inverted filter, count-instead-of-sum, avg-age-instead-of-salary, dropped filter) — the silent-plausibly-wrong class from §2. Per case it calls the real `verifyAnswerConfidence`; "accept" = confidence ≥ `LOW_CONFIDENCE_THRESHOLD` (0.4). Reports:
- **catch-rate** = WRONG cases rejected / total WRONG (recall on intent-mismatch — higher better);
- **false-alarm** = CORRECT cases rejected / total CORRECT (lower better).

The offline test scripts the verdicts and asserts the harness classifies + aggregates correctly (catch-rate 1.0, false-alarm 0.0). The live test runs the real judge and **reports** the measured rates — it asserts only validity (confidence ∈ [0,1], CSV written), never a predicted accuracy.

## Status / next

- ✅ VERIFIER harness built + offline-verified this session; run live with a key to get the first real catch-rate.
- ✅ EX@1 wired in-repo (`EndToEndAccuracyHarness`): runs the full orchestrator over the 50-question gold corpus, no external dataset files. Offline gold self-check passes — **all 50/50 canonical gold expressions match their oracle (100%)** across every category (SIMPLE_FILTER_COUNT, FILTER_TO_LIST, AGGREGATION, MULTI_HOP, SORT_LIMIT, COMPOUND), confirming the seeded world + dual-path eval + oracle pipeline is sound. Run live with a key for the orchestrator's EX@1.
- ⬜ Scale-out (Spider 1.0 / KQA Pro subset, B1/B5/B8/B9 baselines) is TODO #11 — gated on the schema→Outline translator.
- ⛔ `ExperimentC_Ablation` is `@Disabled` (its numbers were fabricated placeholders; re-enable only after a real ablation run).

Once these produce numbers with a key, fold them into a results section per §8.7's three-column plan (substrate-only / +A.0 / deployment-stack) — keeping design and results separate (reviewer #2 W3).
