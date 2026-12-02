# Run-Ledger Analysis — BIRD held-out campaign (paper revision audit)

**Date**: 2026-07-09. **Analyst**: log-forensics pass over `/Users/imac/bird_run_archive/` (146 files).
**Goal**: verify the numbers of record (chat pair 711/1072 vs 661/1072, McNemar 136/86; reasoner pair
724 vs 656) from the raw run ledgers, and answer referee items Q1–Q3, m2, m3, plus the post-freeze
rerun decomposition.

**Verdict up front**: every headline number of record reproduces exactly from the logs, including the
per-database R1 table row by row, both McNemar discordant counts, χ² and p. Three findings need paper
attention: (1) the headline 711 is a **mixed composition** (first-pass run + three post-engine-fix
re-runs) and the margin without any re-runs folded is +35, p=0.026 — this must stay disclosed;
(2) R3's "126 converged after two rounds" is not literally verifiable — round-2 entry is logged,
convergence is not, and ≥1 of the 126 demonstrably returned a non-parsing expression;
(3) the "±3–4 per database established by repeated identical-config runs" claim rests on weaker
evidence than the wording implies (the bv/wr "t1/t2/t3" runs are disjoint thirds of the 462, not repeats).

---

## 0. Methodology

### 0.1 Log format (reverse-engineered)

Substrate arm (`BirdEvalTest` → `EvalRunner` + `AIPDecisionOrchestrator`), one log per run:

```
subset question_ids: 500 | evidence: ON
world recipe: answer-shape=ON | glossary=ON
LLM model: deepseek-reasoner | keys: 16 (round-robin across questions)      ← banner is MISLEADING, see §0.3
SOLUTION: single-shot  construction=ONE-SHOT  can_chain=ON  j(verify-vote)=1  m(conf)=0.60  concurrency=12  300s/q  schema=LEAN-OUTLINE
[17/500] [OK|OK~|X|GOLD|AMBIG] (simple|moderate|challenging) <db> q<qid>: <question> [ ::  <expr> if pass]
LLM-TIMING ok model=deepseek-chat attempt=1 ms=2269 ...        ← one line per actual LLM call
SC-LAZY-ACCEPT [<50-char question prefix>]                     ← self-consistency disposition, 1 per question
SC-AGREE 2/2 [...] / SC-MAJORITY 1&3 [...] / SC-NO-MAJORITY [...] / SC-PICK of 2 [...]
REPAIR-ROUND 1|2 [<prefix>…] infer: <type error>               ← per repair round, per vote-sample
Q-FORFEIT q<id> db=<db> cause=TimeoutException|DbLockStarvation
CALIB q<id> conf=… correct=… tag=…
=== BIRD-subset EX@1 — STRICT: p/n = … ===                     ← STRICT pass = [OK]+[OK~]; GOLD/AMBIG count as fail
```

SQL arm (`BirdSqlBaselineTest`): same `[i/N] [MARK]` lines; failures carry `gold SQL / gen SQL /
gold vals / our vals` blocks; summary line reports `[x exact + y set-soft; z SQL-errors]`.
`our vals : null` ⇔ generated SQL failed to execute (verified §2).

Parsing notes: files contain non-UTF8 bytes (read with `errors='replace'`); `SC-*`/`REPAIR-ROUND`
bracket prefixes can span physical lines (question text contains newlines) and were re-joined; pass
lines append `  ::  <expr>` after the question, which must be stripped before prefix matching.
After fixes, SC/REPAIR attribution is 100% modulo 12 prefix-ambiguous events (duplicate 40-char
question prefixes) and 3 ambiguous repair events in `ca_heldout_v2.log` — all reported below where
they matter.

### 0.2 Integrity checks (all pass)

- Held-out identity: parsed question ids across the 1072-question runs are exactly
  `dev.json` (1534) minus `bird_subset_462.txt` (462); disjoint, union complete; per-question
  `db_id` agrees with dev.json for all 1072; reasoner-pair runs cover the identical id set.
- STRICT tallies recomputed from per-question marks match every log's own `===` summary line.
- Both arms graded by the same denotation pipeline with identical GOLD/AMBIG gold-defect
  classifiers (confirmed in source: `EvalRunner` and `BirdSqlBaselineTest` call the same
  `GoldDefects.*` predicates; GOLD/AMBIG count as failures in STRICT on both arms).

### 0.3 One config-banner trap

The header `LLM model: deepseek-reasoner` in the chat-pair substrate logs is a stale banner: every
`LLM-TIMING` line in those runs says `model=deepseek-chat` (876/876 in next500, 1065/1065 in rest,
similarly all `*_heldout_v2` logs). The true reasoner run (`reasoner_substrate.log`) shows
`model=deepseek-reasoner` on all 1683 timing lines. The chat/reasoner pairing is therefore real,
but anyone auditing from banners alone would misread it — worth fixing the banner in the harness.

---

## 1. Composition of the headline runs (+ item 7: post-freeze rerun decomposition)

### 1.1 Which files are the headline

- **SQL arm (frozen Jul 8)**: `sql_next500.log` (311/500) + `rest_sql.log` (350/572) = **661/1072** ✓.
  Never re-run.
- **Substrate arm**: `next500.log` (318/500) + `rest_substrate.log` (378/572) = **696/1072 first pass**
  (Jul 8), then three databases re-run on Jul 9 after committed engine fixes and folded in:
  - `european_football_2` ← `ef2_heldout_v4.log` (63/91), after DbLockStarvation fix `6c2eea8`
    (6 of the first-pass ef2 questions had been forfeited unattempted, cause=DbLockStarvation in
    `rest_substrate.log`) + FK-edge-inference fix `c67dd59`. Intermediate `ef2_heldout_v2` (59/91)
    = starvation fix only; `ef2_heldout_v3` (50/91) = a **recipe experiment, reverted** — v4 is the
    post-fix production config, not a best-of-3 pick.
  - `toxicology` ← `tox_heldout_v2.log` (70/103), after FK-column-collision fix `d843871` (6 ∅-class
    failures flipped).
  - `california_schools` ← `ca_heldout_v2.log` (35/67), a verification re-run after probes — adopted
    even though it is **one lower** than first pass (36).
- The other four Jul-9 re-runs (`cg_heldout_v2` 89, `cc_heldout_v2` 92, `th_heldout_v2` 51,
  `f1_heldout_v2` 75) are the **few-shot experiment arm** (memory ledger: card_games +5,
  others diluting) and are correctly **not** folded into the zero-shot headline.

### 1.2 Per-database decomposition (chat pair)

| database | n | first pass (Jul 8) | rerun (Jul 9) | in headline 711 | SQL | headline margin |
|---|---:|---:|---:|---:|---:|---:|
| california_schools | 67 | 36 | 35 (verification) | **35** (rerun) | 37 | −2 |
| card_games | 136 | 84 | (89 few-shot, excluded) | **84** (first pass) | 83 | +1 |
| codebase_community | 136 | 94 | (92 few-shot, excluded) | **94** (first pass) | 92 | +2 |
| debit_card_specializing | 41 | 28 | — | **28** (first pass) | 19 | +9 |
| european_football_2 | 91 | 53 | 59 → 63 (post-fix) | **63** (rerun v4) | 56 | +7 |
| financial | 72 | 49 | — | **49** (first pass) | 46 | +3 |
| formula_1 | 117 | 78 | (75 few-shot, excluded) | **78** (first pass) | 68 | +10 |
| student_club | 110 | 84 | — | **84** (first pass) | 73 | +11 |
| superhero | 83 | 74 | — | **74** (first pass) | 72 | +2 |
| thrombosis_prediction | 116 | 52 | (51 few-shot, excluded) | **52** (first pass) | 50 | +2 |
| toxicology | 103 | 64 | 70 (post-fix) | **70** (rerun) | 65 | +5 |
| **total** | **1072** | **696** | | **711** | **661** | **+50** |

This reconstruction reproduces the paper's R1 table **row for row**.

### 1.3 Margin under each composition (the +4.2 vs +4.7 question)

| composition | substrate | margin | per-DB | discordant b/c | McNemar exact p |
|---|---:|---:|---|---:|---:|
| first pass only (no reruns folded) | 696 | **+35 (+3.3 pt)** | 8W/0T/3L (ca −1, ef2 −3, tox −1) | 135/100 | **2.6×10⁻²** |
| + ef2 fixes only (the "706" state) | 706 | +45 (+4.2 pt) | 9W/0T/2L | 138/93 | 3.7×10⁻³ |
| + tox fix + ca verification (headline) | 711 | **+50 (+4.7 pt)** | 10W/0T/1L | 136/86 | 9.6×10⁻⁴ |

All three engine fixes are committed code with regression probes, the reruns replaced *whole
databases* (not cherry-picked questions), the SQL arm was left frozen, and the ca rerun *lowered*
the number and was adopted anyway — the procedure is defensible. But it is a form of
held-out-driven engine adaptation, and the significance level depends on it (p moves 0.026 →
0.00096). The paper should state the composition explicitly (first pass 696 + three post-fix
whole-DB reruns) rather than presenting 711 as a single run. Note the reasoner replication
(§6) ran entirely on the post-fix engine and is immune to this concern.

Residual forfeits in the headline composition: 3 (card_games q484, california_schools q30,
european_football_2 q1135; all cause=TimeoutException) — consistent with R3's "1–2 genuine
per-question timeouts per large database".

---

## 2. Q1 — was voting active in the headline substrate runs? Was the SQL arm single-shot?

**Substrate arm: YES, K=3 early-agree result voting was active — but lazily gated.**

Evidence:

- Marker counts in the headline composition (one SC disposition per non-forfeited question):
  **SC-LAZY-ACCEPT 890, SC-AGREE 78, SC-MAJORITY 19, SC-NO-MAJORITY 69**, unattributed 16
  (3 forfeits + 12 prefix-ambiguous + 1 stream artifact). So voting (≥2 samples) actually
  engaged on **~166/1072 ≈ 15.5%** of questions.
- Source (`AIPDecisionOrchestrator.java`): `SELF_CONSISTENCY_K = env AIP_SELF_CONSISTENCY,
  default "3"`; `SC_LAZY = env AIP_SC_LAZY`. Logic: a CLEAN first sample (non-null denotation key
  AND zero repair rounds) is accepted without further samples (`SC-LAZY-ACCEPT`); otherwise sample 2
  (agree → accept, `SC-AGREE 2/2`); otherwise sample 3 at `AIP_TEMPERATURE_DIVERSE=0.7`
  (`SC-MAJORITY 1&3 / 2&3`), else `SC-NO-MAJORITY` → `pickBetter` heuristic. The presence of
  SC-MAJORITY/SC-NO-MAJORITY lines in the logs proves K=3 at runtime; SC-LAZY-ACCEPT lines prove
  the lazy gate was on.
- Call accounting corroborates: 876 LLM calls / 500 questions (next500) and 1065/572 (rest),
  ≈1.8 calls/question including repair rounds — far below the 3×+ a full-vote K=3 would need.
- The `SOLUTION:` banner's `j(verify-vote)=1` refers to the *verifier* vote count (1 = single
  verifier pass), not result voting; K and the lazy gate are not printed in the banner at all.
  **Recommendation**: print K/lazy in the banner; describe the mechanism in the paper as
  "lazily-gated K=3 self-consistency (engaged on the 15% dirty tail)", not blanket "K=3 voting".

**SQL arm: YES, strictly single-shot.** `BirdSqlBaselineTest.java` makes exactly one
`llm.complete(system, user)` call per question — no retry, no repair, no vote, no error feedback
(an exception yields an empty/`SELECT 1` prediction). The logs contain zero SC-/REPAIR-/retry
markers. The prompt is schema + per-column value samples (dictCap=30) + the *same*
evidence-augmented question the substrate arm received.

Asymmetry note for the paper: the substrate arm's voting+repair budget (≈1.8 calls/q) vs the SQL
arm's 1 call/q is a real inference-budget asymmetry; §3 (Q3) below bounds its effect — the entire
paired margin lives in the subset where the substrate arm used exactly one clean generation.

---

## 3. Q2 — SQL-arm failure anatomy: invalid SQL vs wrong answer (chat pair)

Method: extracted the `gen SQL` block for all 411 STRICT failures in `sql_next500.log` +
`rest_sql.log` and re-executed each against the source SQLite DBs
(`/Users/imac/Documents/code/spider_data/bird_data/dev_20240627/dev_databases/`, opened read-only).

| class | count | share of 411 failures |
|---|---:|---:|
| executed, wrong answer (re-execution verified) | 366 | 89.1% |
| gold-defect/ambiguous fails ([GOLD] 24 + [AMBIG] 3; blocks carry no gen SQL; executed at run time) | 27 | 6.6% |
| **invalid / non-executing SQL** | **18** | **4.4%** |
| execution timeout under re-execution cap | 0 | 0% |

Invalid-SQL breakdown: 13 × `no such column`, 2 × `no such function`, 3 × syntax errors
(`near "s"`, `near ")"`, `near "Pattern"`). Zero empty generations in the chat pair.

Triangulation: the harness's own counters say 10 (next500) + 8 (rest) = **18 SQL-errors** — exact
match; and `our vals : null` appears on exactly those 18 failures (18/18 overlap).

**Bottom line**: invalid SQL is 18/411 = 4.4% of failures = 1.7% of all questions. Even if every
invalid query were repaired to a correct one, the SQL arm reaches 679 < 711. The +50 margin is
**not** an artifact of ungated SQL syntax failure; it is overwhelmingly executed-but-wrong SQL.

---

## 4. Q3 — clean-first-shot margin

Definition from the logs: **clean-first-shot** = the question's disposition is `SC-LAZY-ACCEPT`
(by orchestrator semantics: first generation type-checked with zero repair rounds AND produced a
non-empty result — no voting, no repair, single LLM call).

| subset (chat pair, headline composition) | n | substrate | SQL | margin |
|---|---:|---:|---:|---:|
| clean-first-shot (lazy-accept, 0 repairs) | 890 | 623 (70.0%) | 572 (64.3%) | **+51** |
| complement (any repair and/or voting) | 182 | 88 (48.4%) | 89 (48.9%) | **−1** |
| alt split: zero repair rounds (voting allowed) | 904 | 634 (70.1%) | 584 (64.6%) | +50 |
| alt split: ≥1 repair round | 168 | 77 (45.8%) | 77 (45.8%) | 0 |

(16 questions lack an SC label — 3 forfeits + 13 attribution gaps — and are counted in the
complement; moving them changes nothing material.)

**Finding**: the *entire* +50 paired margin comes from questions the substrate model got clean on
the first generation. On the repair/vote tail the two arms are dead even (−1 to 0) — and both drop
to ~46–49%, i.e. the tail is intrinsically harder for both arms. Two readings, both worth stating
in the paper: (a) the headline margin is not purchased by the extra inference budget of the
repair/vote machinery — a "substrate-as-better-target" story on equal single-shot terms survives;
(b) R3's "the guard is decisive on the hallucination-prone tail" is true *within-arm* (those 168
questions would otherwise mostly forfeit) but does **not** show a paired advantage over SQL on
that tail; the current R3 wording invites the stronger paired reading and should be tightened.

---

## 5. m2 — repair-loop convergence (R3's 911 / 35 / 126)

Per-question max repair round (REPAIR-ROUND markers across all vote samples):

| composition | 0 rounds | max=1 | max=2 | entered repair |
|---|---:|---:|---:|---:|
| **first pass (next500+rest)** | **911** | **35** | **126** | 161 |
| headline 711 composition | 904 | 41 | 127 | 168 |
| reasoner run | 922 | 75 | 75 | 150 |

The paper's 911/35/126 (and "85.0% clean first generation", 911/1072) matches the **first-pass**
run exactly — the numbers were not refreshed for the 711 composition (904/41/127, 84.3%). Minor,
but R3 and Fig. 11b should either say "measured on the pre-rerun pass" or use 904/41/127.

**Did all 126 converge at round 2?** Not verifiable as stated, and not literally true:

- `REPAIR-ROUND 2` logs *entry* into round 2; the harness prints no convergence marker afterwards,
  and with K=3 voting the surfaced answer can come from a *sibling sample*, so "converged after
  two rounds" is not a well-defined per-question log fact.
- Outcome evidence for the 126 (first pass): **50 pass**, **63 executed-but-wrong**, **3 AMBIG**
  (values shown ⇒ executed), **7 GOLD** (block shows expression only; execution highly likely but
  not printed), **3 eval-error**, of which:
  - `financial q91` — `AggregateGrammarSyntaxException: unexpected token: avg95` — the returned
    best-attempt **never became parseable**: budget exhausted without convergence;
  - `superhero q728`, `formula_1 q994` — parsed and type-clean but crashed at runtime
    (`RuntimeException: Cannot index …`).
- Additionally 3 `TOTAL-BUDGET exhausted — returning best attempt` events (1 next500, 2 rest)
  show chains that stopped repairing before the round budget.

**Recommended wording**: "161 questions entered the repair loop; 35 exited after one round,
126 used the full two-round budget; of those 126, ≥116 verifiably surfaced an executed expression
(50 correct), 2 surfaced runtime-erroring expressions, and 1 exhausted the budget without a
parseable expression." The ">99% executable overall" claim survives (3 forfeits + ~1–3
non-executable ≈ 0.4–0.6% of 1072).

---

## 6. m3 — statistics

### 6.1 Paired uncertainty on the +50 margin (chat pair, headline composition)

- Paired bootstrap, 10,000 resamples of the 1072 (substrate,SQL) outcome pairs, seed 42:
  margin mean +50.3, **95% CI [+21, +80] questions = [+2.0, +7.5] pts**. Zero excluded.
- Discordant pairs **b=136 / c=86** (matches paper). Wilson 95% on b/(b+c)=0.6126:
  **[0.547, 0.674]** (0.5 excluded) → implied margin CI [+20.9, +77.4] — agrees with the bootstrap.
- McNemar exact two-sided **p = 9.6×10⁻⁴** ✓; continuity-corrected χ²(1) = **10.82** ✓
  (paper's exact figures reproduce).
- Same machinery on the no-rerun composition: b=135/c=100, p=0.026; on the 706 state:
  b=138/c=93, p=0.0037 (see §1.3).

### 6.2 Run-to-run variance — scrutiny of the "±3–4 per database" noise band

**Correction needed**: `bv462_t1/t2/t3` and `wr462_t1/t2/t3` are **not** repeated runs — question-id
fingerprints show t1/t2/t3 are *disjoint 154-question thirds* of the 462 slice
(`bird_subset_462_t1/2/3.txt`); their totals (97/90/82 and —/88/88) measure subset difficulty, not
noise. `shuf462_t2` is truncated (83/154 questions). Any noise-band sentence citing "repeated runs
t1–t3" must be rewritten.

What the archive *does* support (same question set, same prompt config):

| repeat evidence | n | scores | Δ |
|---|---:|---|---:|
| ow_financial_on vs ow_financial_on2 (same day, same config — the only strict same-day repeat) | 34 | 16 vs 19 | 3 |
| std154 vs stdfix154 vs gcfix154 (same 154-q subset, standard vote arm, minor engine deltas between) | 154 | 97 / 98 / 99 | 2 |
| ow_*_on (Jul 7) vs cap_* (Jul 8), same subsets, same prompt config, 11 DBs | 22–57 | per-DB deltas: ca +2, cg +2, cc 0, debit 0, ef2 +2, fin +6, f1 0, sc −2, sh −1, th +1, tox +2 | ≤2 for 9/11 DBs; fin outlier 6 |
| ef2 heldout v2 vs v4 (one targeted FK fix between) | 91 | 59 vs 63 | 4 (real fix) |

So observed same-config per-database drift is ~0–3 questions on n≈22–57, with one outlier (financial
16→22 across a day that included engine changes). **The ±3–4 band is plausible and roughly
supported, but "established by repeated identical-config runs" overstates the evidence** — there is
exactly one strict same-config repeat pair in the archive. Also note for the ledger's hygiene:
`recipe2_toxicology.log` ≡ `ow_toxicology_on.log`, `recipe2_superhero.log` ≡ `ow_superhero_on.log`,
`final_financial_expr.log` ≡ `ow_financial_on.log` (byte-identical copies — must not be counted as
independent runs), and `sqlbase_thrombosis_prediction.log` is a broken run (0/47, 47 SQL-errors),
superseded by `sqlbase_th_small.log` (15/47). Suggested honest phrasing: "same-configuration
re-runs where available drift by ≤3 questions per database (one outlier of 6); we use ±3–4 as a
conservative band."

---

## 7. Bonus — reasoner pair verification

`reasoner_substrate.log` / `reasoner_sql.log` (both 1072, same question ids as the chat pair,
substrate all-`deepseek-reasoner` calls; run on the post-fix engine):

| database | n | substrate | SQL | margin |
|---|---:|---:|---:|---:|
| california_schools | 67 | 38 | 37 | +1 |
| card_games | 136 | 86 | 78 | +8 |
| codebase_community | 136 | 96 | 92 | +4 |
| debit_card_specializing | 41 | 28 | 23 | +5 (+12.2 pt) |
| european_football_2 | 91 | 62 | 57 | +5 |
| financial | 72 | 52 | 47 | +5 |
| formula_1 | 117 | 82 | 67 | +15 (+12.8 pt) |
| student_club | 110 | 87 | 73 | +14 (+12.7 pt) |
| superhero | 83 | 73 | 71 | +2 |
| thrombosis_prediction | 116 | 51 | 45 | +6 |
| toxicology | 103 | 69 | 66 | +3 |
| **total** | **1072** | **724 (67.5%)** | **656 (61.2%)** | **+68** |

**724 vs 656 ✓, 11 wins / 0 ties / 0 losses ✓ (california flips to +1 ✓), discordant b=121 / c=53 ✓,
exact p = 2.70×10⁻⁷ ✓**; the three largest per-point margins match the paper's +12.8/+12.7/+12.2.

One disclosure-worthy nuance: of the reasoner SQL arm's 416 failures, 20 carry `our vals : null`;
re-execution shows only **6 are genuinely invalid SQL** — the other **14 are empty generations**
(`gen SQL : (none)`, i.e. LLM-call/extraction failures in the baseline pipeline, absent in the chat
pair: 0 such). Offsetting, the reasoner substrate arm forfeited 11 questions to timeouts (vs 14
empty-gens), so pipeline losses are roughly balanced across arms, but the paper's robustness note
could mention it (worst case, granting all 14 to the SQL arm at its 61% rate shifts the margin by
~9 of +68).

---

## 8. Cross-check ledger (paper claim vs log reconstruction)

| claim (08b-results.md) | log reconstruction | verdict |
|---|---|---|
| R1 per-DB table, all 11 rows | identical | ✓ |
| 711/1072 = 66.3% vs 661/1072 = 61.7%, +50 | 711 vs 661 (mixed composition per §1) | ✓ numerically; composition must be disclosed |
| McNemar 136 vs 86, χ²=10.82, p=9.6×10⁻⁴ | 136/86, 10.82, 9.63×10⁻⁴ | ✓ |
| R1-bis 724 vs 656, 121 vs 53, p=2.7×10⁻⁷, 11/0/0 | identical | ✓ |
| R3: 85.0% clean first generation; 911/35/126 | matches first-pass run (headline composition: 904/41/127) | ✓ w/ stale-composition footnote |
| R3: "126 converge after two rounds" | 126 *entered* round 2; ≥116 executed, 2 runtime-error, 1 never parseable | ✗ as worded — soften (§5) |
| R3: forfeits 1–2 per large DB | 3 total in headline composition | ✓ |
| noise band "±3–4 established by repeated identical-config runs" | only 1 strict repeat pair (Δ3); t1/t2/t3 are disjoint thirds, not repeats | ⚠ overstated — reword (§6.2) |
| dev-slice ≈63% → held-out 66.3% | cap_* (462 slice, Jul 8 engine) sum 296/462 = 64.1%; ow_*_on ≈61.5–62.1%; 462c halves (Jul 5) 279/461 = 60.5% | ~✓ (63% consistent with mid-campaign engine state; cite which run) |
| dev-slice margin "+7 pt tuning-inflated" | cap_* 296 vs sqlbase_* (th_small) 260 → +36/462 = +7.8 pt | ✓ |

## 9. Key numbers for the revision (single table)

| quantity | value | source |
|---|---|---|
| Chat pair headline | 711 vs 661 (+50, +4.7 pt), b/c 136/86, exact p 9.6×10⁻⁴ | next500+rest (+3 post-fix DB reruns) vs sql_next500+rest_sql |
| No-rerun (pre-fix) margin | 696 vs 661 (+35, +3.3 pt), b/c 135/100, p 0.026, 8W/3L | next500+rest |
| 95% CI on +50 | bootstrap [+21, +80] q = [+2.0, +7.5] pt; Wilson-implied [+21, +77] | §6.1 |
| Voting | K=3 early-agree, lazily gated; engaged on 15.5% (890 lazy / 78 agree / 19 majority / 69 no-majority); SQL arm single-shot (source-verified) | §2 |
| SQL-arm invalid SQL (chat) | 18/411 failures (4.4%); 13 no-such-column, 2 no-such-function, 3 syntax; 0 empty gens | §3 |
| Clean-first-shot split | n=890: 623 vs 572 (+51); tail n=182: 88 vs 89 (−1) | §4 |
| Repair distribution | first pass 911/35/126 (=paper); headline comp 904/41/127; of the 126: 50 pass, ~66 executed-fail, 2 runtime-error, 1 never-parseable | §5 |
| Same-config drift | ≤3 questions/DB (one outlier 6); "t1/t2/t3" are thirds, not repeats | §6.2 |
| Reasoner pair | 724 vs 656 (+68), b/c 121/53, p 2.7×10⁻⁷, 11/0/0; SQL arm had 14 empty gens vs 11 substrate forfeits | §7 |

*Parsing/stat scripts: session scratchpad (`parse_ledger.py`, `ledger_lib.py`, `step1–9`); paired
bootstrap seed 42; SQLite re-execution read-only with step-capped progress handler.*
