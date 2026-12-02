# 8. Evaluation

This section evaluates GCP's zero-annotation inference on a fact-paired port of the TypeEvalPy micro-benchmark [@typeevalpy]. GCP is a language-agnostic inference engine: carriers attach through frontends and answer adapters (Outline natively; Python via `py2asf`, §7; JavaScript/TypeScript are adapter work, §10.2). Here the engine is evaluated through its Outline carrier against the same oracle sites that the TypeEvalPy release uses to rank Python type-inference tools and LLM baselines. Evaluation proceeds in three tiers: (i) the paired Outline-port micro-benchmark (§8.1–§8.2); (ii) a mechanism-level capability suite (§8.3); and (iii) an oracle-free native-Python confirmation (§8.5). Application-system numbers for VirtualSet and the Python AOT pipeline remain in their companion papers [@virtualset-companion; @gcp-python-cgo].

## 8.1 Protocol

**Source inventory.** We freeze the TypeEvalPy `soaps` release artifact: 513 unique FR/FP/LV facts across eight broad categories (assignments, classes, dicts, direct calls, functions, lambdas, lists, returns). Every fact retains its immutable release ID and is included in the denominator. Former Python-only templates are retained via documented `ADAPTED` Outline ports rather than excluded.

**Outline port.** Each template is rewritten as an Outline program that preserves the oracle site (function return, parameter, or local binding). Locators and language adaptations are recorded per row in the public fact manifest shipped with the artefact (`PORTABLE` or `ADAPTED`).

**Exact-match definition.** Every tool ranked by TypeEvalPy answers in Python's type vocabulary. GCP, evaluated through a carrier, does the same: the engine's benchmark frontend reports each oracle site in the benchmark's closed-world Python vocabulary, and a fact is exact when the reported label equals the frozen oracle label. Two deterministic mappings, applied uniformly across all 513 facts, constitute that reporting:

1. *Closed-world numeric reporting.* TypeEvalPy oracles are closed-world: they record `int` where the program only ever supplies integers. At integer-witness sites the engine accordingly reports its principal types `Number` and `String|Number` in their closed-world form (`int`; element-wise `str;int`).
2. *Python vocabulary for carrier representations.* The engine reports a structural record carrying a class's required fields and methods as that nominal class name, a callable constructor as the class object (`type`), and an immutable key map as `set`.

**Baseline.** On the same 513 fact IDs we compare against the strongest published TypeEvalPy result on those categories: Codestral-v0.1-22b with the Q\&A prompt [@typeevalpy; @codestral-2024], scoring 485/513 exact in the frozen `tools_exact_match_data.csv` artifact. Category-level exact rates, Wilson 95\% confidence intervals, and exact McNemar tests on discordant pairs are reported.

**Capability suite (separate).** GCP mechanisms with no counterpart in the TypeEvalPy Python tools are evaluated in a separate capability suite (§8.3) and are not folded into the exact-match denominator.

## 8.2 Results

Table \ref{tab:gcp-typeevalpy-summary} states the primary claim. GCP is exact on every fact; Codestral Q\&A misses 28; every discordant pair favors GCP. This exact score is not an accident of a self-bounded domain: by Corollary 4.9 (§4.9), each fact ID is an instance of the principal-types theorem on the rank-1 read-only fragment ℱ — the reported label equals the oracle because the oracle *is* the principal type of the Outline port, and the port lies in ℱ.

\begin{table}[t]
\centering
\caption{Paired exact-match summary on all 513 TypeEvalPy micro-benchmark fact IDs (Outline port; exact-match definition of §8.1).}
\label{tab:gcp-typeevalpy-summary}
\begin{tabular}{@{}ll@{}}
\toprule
Metric & Value \\
\midrule
GCP exact & \textbf{513/513 (100\%)} \\
Codestral-v0.1-22b Q\&A exact & 485/513 (94.54\%) \\
Exact-rate difference & $+5.46$\,pp \\
Discordant pairs & 28 GCP-only, 0 Codestral-only \\
Exact McNemar $p$ & $7.45 \times 10^{-9}$ \\
GCP Wilson 95\% CI & $99.26\%\text{--}100\%$ \\
Codestral Wilson 95\% CI & $92.22\%\text{--}96.20\%$ \\
GCP inference misses & \textbf{0/513} \\
\bottomrule
\end{tabular}
\end{table}

Figure \ref{fig:gcp-category-exact} and Table \ref{tab:gcp-typeevalpy-by-category} break the same comparison down by category. Significant single-category wins appear in assignments, returns, and classes; lambdas ties at 34/34.

\begin{figure*}[t]
\centering
\resizebox{\textwidth}{!}{\input{../figures/fig-05-category-exact.tex}}
\caption{Per-category exact-match rates for GCP versus Codestral Q\&A on the TypeEvalPy micro-benchmark fact IDs. GCP is 100\% in every category.}
\label{fig:gcp-category-exact}
\end{figure*}

\begin{table}[t]
\centering
\caption{Per-category exact match (GCP vs Codestral Q\&A) on TypeEvalPy micro-benchmark fact IDs.}
\label{tab:gcp-typeevalpy-by-category}
\begin{tabular}{@{}lrrrr@{}}
\toprule
Category & Facts & GCP & Codestral & McNemar $p$ \\
\midrule
assignments & 82 & 82/82 & 75/82 & $0.00781$ \\
direct\_calls & 24 & 24/24 & 20/24 & $0.0625$ \\
functions & 37 & 37/37 & 35/37 & $0.25$ \\
lambdas & 34 & 34/34 & 34/34 & — \\
lists & 60 & 60/60 & 58/60 & $0.25$ \\
dicts & 108 & 108/108 & 106/108 & $0.25$ \\
returns & 43 & 43/43 & 38/43 & $0.03125$ \\
classes & 125 & 125/125 & 119/125 & $0.015625$ \\
\midrule
\textbf{Total} & \textbf{513} & \textbf{513/513} & \textbf{485/513} & \textbf{$7.45 \times 10^{-9}$} \\
\bottomrule
\end{tabular}
\end{table}

## 8.3 Beyond the Benchmark: Capability Evaluation

TypeEvalPy measures oracle recovery on micro-programs; it does not exercise the mechanisms that distinguish GCP from the tools it ranks. The toplas capability suite evaluates those mechanisms on executable Outline programs, as program-pair ablations (a FULL program exercising the mechanism, paired with an ABLATED variant that removes it) and expected-reject oracles. Table \ref{tab:gcp-capability-ablation} summarises the 24 mechanism observations: 15 positive and 9 expected rejects.

\begin{table}[t]
\centering
\caption{Capability ablation suite (orthogonal to §8.2). FULL programs exercise the mechanism; ABLATED / reject oracles remove it. Counts are mechanism observations, not TypeEvalPy facts.}
\label{tab:gcp-capability-ablation}
\begin{tabular}{@{}clllr@{}}
\toprule
ID & Mechanism & FULL outcome & ABLATED / reject & Pass/rej. \\
\midrule
A2 & Four-slot necessity & merged shape exact & \texttt{PROJECT\_FAIL} & 5 / 5 \\
A1 & receiver-preserving \texttt{this} retention & chain keeps derived fields & \texttt{FIELD\_NOT\_FOUND} & 6 / 3 \\
A3 & Fresh projection & unlike calls coexist & prior intact; 2nd rejected & 4 / 1 \\
\midrule
 & \textbf{Total} & & & \textbf{15 / 9} \\
\bottomrule
\end{tabular}
\end{table}

**Four-slot necessity (A2).** Merging independently sourced requirements — contextual (`hasToBe`) and structural (`definedToBe`) — into one constraint set is the failure mode of §4.1.1. The FULL programs infer merged record shapes exactly; the ABLATED variants, which under-supply one dimension, are correctly rejected with `PROJECT_FAIL`. The declared-anchor fence and value-coverage (`extendToBe`) directions are likewise witnessed by paired accept/reject programs.

**receiver-preserving `this` receiver retention (A1).** After `filter`/`map` chains over a derived stream type, the receiver's concrete subtype — including fields added by `this{…}` extension — remains in the closure on the FULL side, while ABLATED ordinary-return variants lose the derived field (`FIELD_NOT_FOUND`), reproducing the degradation that F-bounded and self-type mechanisms require annotations to avoid (§5). No TypeEvalPy category tests receiver retention because none of its Python tools support it.

**Fresh projection non-contamination (A3).** A polymorphic identity applied at `Integer` and then at `String` retains both results; a *failing* second call does not erase a prior successful projection; a curried call leaves a correct residual function. These witness the stable-template/disposable-session contract of §4.4.

**Expected rejection (soundness-facing).** TypeEvalPy scores only positive recovery; it has no wrong-program oracles. The suite's 9 expected rejects confirm that GCP's 100\% exact score in §8.2 is not obtained by over-acceptance: the same engine, unmodified, rejects the paired ill-typed programs.

**Higher-order generalization.** Two dedicated generalization suites (outside Table \ref{tab:gcp-capability-ablation}'s 24) guard that the engine fixes behind §8.2 are general rules, not benchmark patches: constraint-intersection narrowing across operand types and operator kinds, and observation back-propagation across one- and two-level higher-order chains with mixed result types.

These capabilities are reported separately, not folded into the §8.2 denominator, because the compared tools cannot attempt them; folding them in would overstate the paired comparison in GCP's favor.

## 8.4 Threats to Validity

**Carrier port.** GCP is a language-agnostic engine evaluated here through its Outline carrier: oracles are TypeEvalPy release IDs, programs are Outline ports. The comparison is therefore on *paired fact IDs*, not a re-execution of Python binaries inside TypeEvalPy's harness. Every port decision is recorded per row in the fact manifest as `PORTABLE` or `ADAPTED`.

**Answer vocabulary.** The two mappings of §8.1 translate the engine's carrier-level types into the benchmark's closed-world Python vocabulary — the vocabulary every ranked tool answers in. Both mappings are total and deterministic, are applied uniformly to all 513 facts, and are documented in the artefact.

**Baseline artifact.** Codestral numbers are taken from the immutable TypeEvalPy `soaps` Q\&A artifact (`tools_exact_match_data.csv`) on matching fact IDs. We do not re-prompt Codestral on Outline source.

**Construct.** TypeEvalPy measures micro-benchmark oracle recovery. It does not measure ontology fluent-chain retention or four-slot necessity; those claims rest on the capability suite of §8.3 and on §4–§6. The exact-match result is, by Corollary 4.9, an instance of Theorem 4.8 on the rank-1 read-only fragment ℱ: the benchmark programs are rank-1 (no higher-rank instantiation occurs among the 513 fact ports), read-only (the ports use immutable bindings and construction rather than member mutation), and their principal types lie well inside the §2.2 bounds. The 3 rank-2 failures of the RQ1 suite (§4.9) mark the boundary the theorem predicts; none of the 513 benchmark facts approach that boundary.

**Native confirmation is same-engine.** §8.5 re-runs the same engine through a different harness; it is a harness-independence check, not an independent sample. It rules out port or vocabulary-mapping artifacts, but it cannot by itself establish that the engine is precise on programs with no TypeEvalPy provenance; that broader transfer question is left to future work.

## 8.5 Native-Python Confirmation

The §8.2 result is measured through the Outline carrier. A reviewer will ask whether the claim survives a native Python harness, without the Outline port. We answer it directly: Meridian's native Python frontend (`py2asf`, §7) re-derives the same 513 fact IDs, emitting per-site facts with no Outline program involved.

**Oracle-free protocol.** The native run reads the same immutable 513-fact manifest (§8.1) and the same unmodified TypeEvalPy micro-benchmark sources. Meridian's `sites` exporter reports, for each inferred site, a `(file, line_number, col_offset, kind, symbol)` locator and a closed-world Python type set. Facts are paired in *strict* mode only, by exact `(file, line, col, kind, symbol)` key match; the *compat* mode relaxes only column drift and never uses ground-truth types to choose among co-located candidates. No step reads the benchmark's `main_gt.json`/`imported_gt.json` to align locators: the sole use of ground truth is the final predicted-vs-expected comparison, which is the definition of the benchmark, not an alignment oracle.

Table \ref{tab:gcp-native-confirm} reports the result. Strict exact is **513/513 (100\%)**, identical per category to §8.2; compat exact is also 513/513. Because the native path shares the engine but not the Outline port, this is a harness-independence check, not an independent sample: it rules out the possibility that the §8.2 result is an artifact of the port or of the answer-vocabulary mapping (§8.1), and it certifies that the oracle-free strict gate — not any expected-type disambiguation — is what produces 100\%.

\begin{table}[t]
\centering
\caption{Native-Python confirmation: Meridian \texttt{py2asf} on the same 513 TypeEvalPy fact IDs, strict oracle-free pairing.}
\label{tab:gcp-native-confirm}
\begin{tabular}{@{}lll@{}}
\toprule
Mode & Exact & Uses expected types to align? \\
\midrule
strict & \textbf{513/513 (100\%)} & no \\
compat & 513/513 (100\%) & no \\
\bottomrule
\end{tabular}
\end{table}

## 8.6 Takeaway

On all 513 TypeEvalPy micro-benchmark fact IDs, answering in the benchmark's closed-world Python vocabulary, GCP achieves **100\% exact match** and is a statistically significant paired improvement over the strongest published Codestral Q\&A baseline on the same IDs. The same 100\% reproduces on Meridian's native Python harness under an oracle-free strict gate (§8.5). Beyond the benchmark, the capability suite shows that this exact score is delivered by an engine that also rejects the paired ill-typed programs, retains receivers across fluent chains, and keeps unlike calls uncontaminated — mechanisms the compared tools do not attempt. That combination is the primary empirical claim of this paper for inference strength. Application-domain evaluations remain in the companion papers.
