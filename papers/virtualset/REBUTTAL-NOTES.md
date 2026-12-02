# Rebuttal Notes — one entry per referee item (report: REVIEW-COMMENTS-2026-07-09.md)

> Status legend: **FIXED** (change in manuscript), **ANSWERED** (rebuttal answer, no change
> needed), **OWNER** (needs information only the owner has), **DECLINED** (with reason).

## Major comments

**M1 (abstract vs card_games few-shot) — FIXED (pre-session).** Headline moved to the pure
zero-shot configuration from existing data: 711/1072 = 66.3% vs 661 = 61.7% (+4.7,
p = 9.6×10⁻⁴, 10/0/1); card_games held-out = 84 zero-shot. Few-shot removed from the story
(one development note in §8-bis R4). Provenance of the headline number now stated in one
place, §8-bis R1 ("Provenance of the 711"), including the three post-freeze whole-database
reruns: first pass 696 (+35, p = 0.026) → 711 (+50, p = 9.6×10⁻⁴), one rerun adopted though
lower, SQL arm frozen throughout.

**M2 (baseline symmetry) — FIXED via option (b), decomposition from the run ledger**
(meta/LEDGER-ANALYSIS-2026-07-09.md). §8.3 states both arms' full frozen configuration
(substrate: r = 2 repair, K = 3 lazy voting, n = 1 confidence retry, ≈1.8 calls/question
measured; SQL arm: single-shot, same evidence, same 50-cap value dictionary). §8.5 argues
pre-execution repairability is a property of the target; §8-bis R1 decomposes the margin:
clean-first-generation subset (n = 890, single call, same budget as SQL): **+51**; repair/
voting tail (n = 182): −1 (parity — the machinery converts rejections into answers, it does
not out-score SQL there). Invalid-SQL bound: 18/411 SQL failures non-executing; crediting
all 18, margin stays +32 (p ≈ 0.04). A symmetric rerun (option (a)) remains available to the
owner; the decomposition bounds what it could change.

**M3 (§8 pre-registered design not executed) — FIXED.** §8 rewritten as design-as-executed;
full pre-registration preserved verbatim in supplementary S1; one deviation subsection
(§8.6) records Spider+KQA-Pro→BIRD, the dropped baseline matrix (B1–B9), and the unexecuted
RQ5–RQ7, with the two discriminating experiments named as future work. Development
campaigns' forensic record moved to supplementary S2.

**M4 (three campaigns, one claim of record) — FIXED.** §8-bis designated sole claim of
record; §8.7 compresses Spider to one robustness paragraph; §8.4 gives the freeze
discipline including its two honest qualifications (prior-campaign contact with parts of
the eventual held-out set under superseded configurations; three generic in-campaign fixes
with per-composition margins disclosed).

**M5 (single construct model) — FIXED (pre-session).** deepseek-reasoner replication merged
as §8-bis R1-bis, first-class table: 724 vs 656, +6.3 pt, p = 2.7×10⁻⁷, 11/0/0; ran once
post-freeze with no post-run modification. Cross-vendor replication acknowledged open
(§8.8, §10.1 L1).

**M6 ("provably equivalent"; unpublished sibling paper) — FIXED.** All "provably
equivalent" wording removed (abstract, §1, §5). Equivalence stated once, exactly, in §5.5:
empirically pinned by the parity oracle over the exercised composition space, confirmed by
the zero-divergence failure sweep; three divergences found-and-aligned during development
listed; two known-open classes (collation, predicate truthiness) excluded from scope. §3
reframed: [@dli-paper] cited as companion technical report, background only; no claim
depends on it. Publication status of the companion report: **OWNER** (Q7).

**M7 (≥91% direction bug) — FIXED (pre-session + this session).** Figure removed from the
abstract and §5; §8-bis R5-bis reports the mode split qualitatively with the
instrumentation limitation stated in the correct direction; exact census deferred to the
artifact.

**M8 (ExperimentD provenance) — FIXED (partially OWNER).** §7.1 now documents corpus
construction: negatives author-constructed per class taxonomy against the real schema;
positives are the production onboarding actions of the same world; both scope limits owned
(taxonomy-not-distribution; production-realistic-not-adversarial TN set). The 2.4 s is
dominated by whole-world schema fork for binding isolation (vs ~70 ms non-forked read-chain
inference), scaling with schema size. §7.3 [OWNER-INPUT] removed — the case study stands on
architecture; owner may still supply anonymized volumes (optional strengthening).

**M9 (related work) — FIXED.** §9.4: dedicated honest Palantir AIP paragraph (prior art for
the architecture; our contribution = published semantics + the controlled measurement +
measured action guard). §9.3: semantic layers (LookML, Malloy, Cube, dbt). §9.1: 2023–26
NL2SQL (DAIL-SQL, CHESS, XiYan-SQL, self-consistency, test-suite evaluation) wired to the
M2 voting disclosure. §9.5 reconciled (m9). §10.2: named durability paragraph ("reads may
erode; writes cannot").

**M10 (length/register/structure) — FIXED.** Body ~14.6k words (was ~37k): §6 → shipped
loop + 2×2 (1.2k); §8 → design-as-executed (2.0k); §5 → 1.4k; §2 → 1.2k; all status blocks,
dates, test-class names, env vars, and "Reviewer #2" annotations stripped from prose.
Figures drafted with exact data tables (FIGURES.md); TikZ conversion owner-side.

**M11 (§2 provenance) — FIXED.** §2 labeled an illustrative construction in a provenance
note (composites of measured failure classes; nothing in §2 is evidence); the
answer-encoding `__hint__` removed from the trace (closure-only feedback, matching the
shipped single-code payload); §2.4 halved.

**M12 (hints confound) — FIXED.** §8.2 states exhaustively what lifted worlds contain
(mechanical structure + BIRD's own description-CSV glossary + auto value dictionary +
ablated convention recipes; zero hand-authored hints). The glossary asymmetry (substrate
arm sees BIRD's description CSVs, the SQL arm's prompt does not) is **disclosed** rather
than hidden. §4.5/§4.6 restated so the metadata mechanism is a native-world facility the
evaluation did not use.

## Minor comments

**m1 (dangling cross-refs) — FIXED.** §2.4's phantom §5.4 latency citation removed; §1.4
updated to design-as-executed; §4.5's "§8.8" now resolves (threats); full-sweep grep after
restructuring found no dangling §-refs.

**m2 (repair convergence census) — FIXED from logs.** Corrected to the run of record:
904/41/127; of the 127 at-budget cases ≥123 surfaced an executable expression; residue (2
runtime errors, 1 never-parseable) counted as failures. Wording no longer claims universal
convergence.

**m3 (CI + noise band) — FIXED from logs.** Paired bootstrap 95% CI [+21, +80] questions
([+2.0, +7.5] pt) added to R1. Noise-band wording downgraded to an engineering estimate
(repeat + near-configuration runs; Δ ≤ 2–3 for 9/11 DBs, worst 6) — the tuning-slice
triples are disjoint thirds, not repeats, so "established by repeated runs" was overstated
and no longer appears.

**m4 (terminology drift) — FIXED.** GCP2SQL / GCP2Stream / Outline / Entitir per
ARCHITECTURE.md registry; remaining code identifiers appear only as parenthetical anchors.

**m5 (§5.8 stale limitations) — FIXED.** §5.6 reflects the frozen engine: reverse-edge
batching and EXISTS-composed `any()` landed; the two remaining per-element shapes disclosed.

**m6 (2×2 single-run cells) — FIXED.** §6.2 keeps the compact table with the ±12 pt
single-run variance stated inline; the robust findings (capability floor 8%, latency
halving, genericity precondition) are the claims; no accuracy mode-effect claimed.

**m7 (hardware) — FIXED.** Reference environment stated once in §8.1 (Apple M2, 8 cores,
8 GB, local SQLite, remote DeepSeek API); per-number hardware qualifiers removed elsewhere.

**m8 (artifact URL/DOI + data-availability) — OWNER.** Manuscript says "open source at
tagged commits"; the actual URL/DOI, the included components list (both arms, lift
pipeline, run ledger, replay logs), and a data-availability statement need the owner's
repository decision.

**m9 (§9.5 vs Palantir paragraph) — FIXED.** §9.5 now states the boundary: architectural
comparison in prose (§9.4), empirical comparison only where reproducible.

**m10 (rounding hygiene) — FIXED.** R1 table now one-decimal percentages (76.4% etc.);
tier vocabulary: BIRD uses STRICT/WELL-POSED; the Spider-only AUDITED tier now appears only
in supplementary S2 with its definition.

**m11 (token-level vs token-anchored) — FIXED.** "Token-anchored" used throughout;
"token-level" remains only where it correctly names constrained-decoding granularity.

**m12 (scaffolding in prose) — FIXED.** Status blocks, dates, test-class names, env-var
knobs, review annotations removed from all body sections (supplementary S1/S2 keep their
archival headers by design).

## Questions for the authors

**Q1 (voting in the headline run) — ANSWERED (ledger-verified).** Yes: K = 3 early-agree
voting, lazily gated, was active in the substrate arm (83.0% lazy-accepted on a clean first
generation; voting engaged on ~17%; ≈1.8 calls/question). The SQL arm is single-shot
(source-verified: one completion call, no retry). Disclosed in §8.3; the SQL arm's number
under the same voting budget was not run — the R1 decomposition (clean-first-shot +51)
bounds the question; a symmetric rerun is the owner's option.

**Q2 (SQL regenerate-on-error; invalid fraction) — ANSWERED.** No retry loop on the SQL
arm. Of its 411 failures, 18 (4.4%) are invalid/non-executing (13 no-such-column, 2
no-such-function, 3 syntax; verified by re-execution); 393 executed but wrong. §8-bis R1.

**Q3 (clean-first-shot margin) — ANSWERED.** +51 on n = 890 (70.0% vs 64.3%); tail −1 on
n = 182. §8-bis R1 table.

**Q4 (freeze commit/tag + run dates) — OWNER (partial).** The narrative freeze discipline
is in §8.4; the specific commit/tag identifiers and run dates should be published with the
artifact (owner: tag the freeze commit; the run ledger already carries dates).

**Q5 (lifted-world metadata) — ANSWERED.** §8.2: mechanical structure + BIRD description-CSV
glossary + auto value dictionary + ablated convention recipes; zero hand-written hints;
glossary asymmetry disclosed.

**Q6 (ExperimentD authorship) — ANSWERED (verify with owner).** Written to §7.1 from the
thesis record: negatives author-constructed per taxonomy; positives from production
onboarding flows. Owner should confirm the authorship statement is accurate as published.

**Q7 (DLI paper status) — OWNER.** §3/§5 restructured so no claim depends on it; the
citation now reads as a companion technical report. Owner must state its actual publication
status in the cover letter and, if unpublished, ensure the report is accessible to referees
(e.g., anonymized preprint in supplementary material).

**Q8 (multi-model per-database table) — ANSWERED.** Same protocol, same held-out set,
per-database margins in FIGURES.md Fig. 11c (grouped bars) with the R1-bis aggregate;
per-database counts verified from the reasoner logs (ledger report §bonus). Non-answer
rates balanced across arms (14 vs 11), stated in R1-bis.
