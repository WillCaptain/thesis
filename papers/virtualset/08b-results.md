# 8-bis. Results

> **Protocol deviation (kept disclosed)**: §8 pre-registered Spider + KQA Pro as headline
> corpora; the executed matrix used BIRD dev — harder (external-knowledge evidence, dirtier
> schemas and gold), larger per-database question counts, and the current de-facto standard.
> An upgrade in difficulty, not a retreat; but a deviation, and reported as such (§8.6).

The results are organized around one claim of record and four supporting checks. R1 reports
the BIRD paired comparison between the VirtualSet target system and direct SQL using
deepseek-reasoner, the cleanest post-freeze run and the STRICT headline result. R1-bis reports
the earlier deepseek-chat checkpoint and the machinery audit for the main methodological
threat: extra machinery in the VirtualSet arm. R2 asks whether any residual error is an
execution-substrate fault. R3-R5 explain the mechanisms behind the number — repair,
prompt-side ablations, and the relational-to-world lift — and R6 collects the remaining
validity limits.

## R1. Headline: VirtualSet vs direct SQL, model held constant

Setup: BIRD dev (11 databases, 1,534 questions), with a **1,072-question evaluation split**
reported here (§8.3). The 462-question development/tuning slice was used only to freeze
configuration and is not included in the result tables. Both arms share the construct model,
the per-question evidence, the per-column value dictionary, the zero-shot condition, the
concurrency/timeout envelope, and the execution-grading pipeline (denotation multiset
comparison, EX@1). STRICT is the paired-test headline; WELL-POSED is reported below as a
diagnostic tier only. The VirtualSet arm additionally uses the lifted world's schema-as-code
representation with BIRD's official column glossary and frozen convention recipes; it runs the
full loop of §6.1 (r = 2 repair, K = 3 lazy voting, n = 1 confidence retry). The direct-SQL arm
receives the textual schema plus the same official glossary source rendered as SQL-native
`table.column` descriptions and is equipped with K = 3 generation, r = 2 repair from SQLite
execution feedback, and denotation voting. This removes the obvious call-budget objection:
the final comparison is not "typed repair/voting versus single-shot SQL", but typed
pre-execution diagnostics versus SQL post-execution feedback under comparable repair/voting
machinery. R1-bis keeps the older chat checkpoint as a machinery decomposition rather than as
the headline.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.92\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  ftenbox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.8cm, minimum height=0.85cm, align=center},
  ftenwide/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=6.0cm, minimum height=0.9cm, align=center},
  ftennote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=4.0cm, minimum height=0.65cm, align=center, font=\scriptsize},
  ftenarr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[ftenwide] (bird) at (0,0) {\textbf{BIRD dev}\\1,534 questions / 11 databases};
\node[ftenbox, below left=0.75cm and 1.45cm of bird] (dev) {\textbf{462 development}\\freeze prompt, recipe\\repair/vote budgets};
\node[ftenbox, below right=0.75cm and 1.45cm of bird] (eval) {\textbf{1,072 evaluation}\\only split used\\for BIRD claims};
\node[ftenbox, below left=0.75cm and 1.2cm of eval] (vs) {\textbf{VirtualSet arm}\\typed expression\\GCP guard + loop};
\node[ftenbox, below right=0.75cm and 1.2cm of eval] (sql) {\textbf{Direct-SQL arm}\\SQLite statement\\repair + voting};
\node[ftenwide] (held) at ($(vs)!0.5!(sql)+(0,-2.25)$) {\textbf{held constant}\\model, evidence, glossary, value dictionary, timeout, EX@1 grader, zero-shot};
\node[ftennote, below=0.65cm of held] (target) {\textbf{comparison: typed-world target system vs direct SQL}};
\draw[ftenarr] (bird.south west) -- (dev.north);
\draw[ftenarr] (bird.south east) -- (eval.north);
\draw[ftenarr] (eval.south west) -- (vs.north);
\draw[ftenarr] (eval.south east) -- (sql.north);
\draw[ftenarr] (vs.south) -- (held.north);
\draw[ftenarr] (sql.south) -- (held.north);
\draw[ftenarr] (held) -- (target);
\end{tikzpicture}}
\caption{Evaluation protocol. Configuration is frozen on the 462-question development
slice; all BIRD claims are measured on the 1,072-question evaluation split with model,
evidence, value dictionary, grading, timeout, and zero-shot condition held constant.}
\label{fig:10}
\end{figure}
```

| database | n | VirtualSet STRICT | direct SQL + glossary + repair/voting STRICT | margin |
|---|---:|---:|---:|---:|
| financial | 72 | 52 (72.2%) | 37 (51.4%) | +15 (+20.8 pt) |
| student_club | 110 | 87 (79.1%) | 73 (66.4%) | +14 (+12.7 pt) |
| debit_card_specializing | 41 | 28 (68.3%) | 23 (56.1%) | +5 (+12.2 pt) |
| formula_1 | 117 | 82 (70.1%) | 74 (63.2%) | +8 (+6.8 pt) |
| card_games | 136 | 86 (63.2%) | 80 (58.8%) | +6 (+4.4 pt) |
| codebase_community | 136 | 96 (70.6%) | 91 (66.9%) | +5 (+3.7 pt) |
| european_football_2 | 91 | 62 (68.1%) | 59 (64.8%) | +3 (+3.3 pt) |
| thrombosis_prediction | 116 | 51 (44.0%) | 52 (44.8%) | -1 (-0.9 pt) |
| superhero | 83 | 73 (88.0%) | 74 (89.2%) | -1 (-1.2 pt) |
| toxicology | 103 | 69 (67.0%) | 75 (72.8%) | -6 (-5.8 pt) |
| california_schools | 67 | 38 (56.7%) | 43 (64.2%) | -5 (-7.5 pt) |
| **total (evaluation split)** | **1072** | **724 (67.5%)** | **681 (63.5%)** | **+43 (+4.0 pt)** |

The SQL total is the corrected glossary-on machinery evaluation over the 1,072-question split.
It uses the same compact, table-scoped official BIRD glossary source, removes raw control
characters before JSON submission, and adds the SQL-side machinery available without a type
substrate: K = 3 generation, r = 2 repair from SQLite execution feedback, and denotation
voting. The run makes 266 repair calls, observes 312 vote disagreements, and leaves only 2
non-executing SQL generations.

The same evaluation split is also reported under WELL-POSED, which removes clear,
DB-decidable gold defects and leaves ambiguous golds counted as failures, as in STRICT. For
the final reasoner audit, the defect detector is applied once per benchmark item before either
arm's correctness is considered. This shared mask excludes 82 clear gold defects from
WELL-POSED and 10 additional ambiguous golds from ADJUSTED. The tier remains diagnostic rather
than a paired statistical headline, but it is informative: after removing the shared
clear-defect set, the reasoner comparison remains +4.0 points (69.8% versus 65.8%). Thus the
STRICT headline is not being propped up by obvious benchmark defects; the mechanically cleaner
tier preserves the direction under objective detector accounting.

| construct model | VirtualSet STRICT | direct SQL + glossary + repair/voting STRICT | STRICT margin | VirtualSet WELL-POSED | direct SQL + glossary + repair/voting WELL-POSED | WELL-POSED margin |
|---|---:|---:|---:|---:|---:|---:|
| deepseek-reasoner | 724/1072 (67.5%) | 681/1072 (63.5%) | +43 (+4.0 pt) | 691/990 (69.8%) | 651/990 (65.8%) | +4.0 pt |
| deepseek-chat | 711/1072 (66.3%) | 661/1072 (61.7%) | +50 (+4.7 pt) | — | — | — |

The chat row is an earlier checkpoint retained for STRICT robustness only; it is not mixed
into the corrected objective-mask WELL-POSED table. We therefore keep STRICT as the headline
because it uses the identical 1,072-question denominator for every arm and model and supports
the paired McNemar test. The paired STRICT result answers statistical significance;
WELL-POSED answers robustness to benchmark noise.

For visibility, the main BIRD result and the Spider robustness result are:

| corpus | model | VirtualSet STRICT | direct SQL comparator STRICT | STRICT margin | VirtualSet WELL-POSED | direct SQL comparator WELL-POSED | WELL-POSED margin | role |
|---|---|---:|---:|---:|---:|---:|---:|---|
| BIRD evaluation split | deepseek-reasoner | 724/1072 (67.5%) | 681/1072 (63.5%) | +43 (+4.0 pt) | 691/990 (69.8%) | 651/990 (65.8%) | +4.0 pt | claim of record; glossary-on SQL repair/voting audit |
| BIRD evaluation split | deepseek-chat | 711/1072 (66.3%) | 661/1072 (61.7%) | +50 (+4.7 pt) | — | — | — | earlier STRICT checkpoint |
| Spider dev | deepseek-reasoner | 840/1034 (81.2%) | 792/1034 (76.6%) | +48 (+4.6 pt) | 840/930 (90.3%) | 792/930 (85.2%) | +5.2 pt | robustness corpus (§8.7; ADJUSTED 840/900 vs 792/900) |

The original plain-SQL reasoner comparison was 724/1072 vs 656/1072, with McNemar exact
two-sided **p = 2.7×10⁻⁷**. For the paper-facing metadata/machinery-symmetry comparison above, the SQL
arm receives the same official BIRD glossary source as a SQL-native prompt block and is given
SQL-side repair/voting. McNemar exact on the 1,072 STRICT paired outcomes gives discordants
**106** (VirtualSet-only correct) versus **63** (SQL-only correct), two-sided
**p = 0.00117**. Per-database the final audit gives **7 wins / 0 ties / 4 losses** for
VirtualSet and a +4.0-point aggregate margin.

**Provenance of the 724.** The reasoner VirtualSet arm ran once, after the generic engine/lift
fixes disclosed in §8.4, with no post-run modification. The final SQL comparator is the
corresponding corrected glossary-on repair/voting arm over the same 1,072-question split.
This is the claim of record because it removes the main metadata and machinery objections while
preserving the target distinction: typed pre-execution diagnostics versus SQL post-execution
feedback.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.92\linewidth}{!}{%
\begin{tikzpicture}[
  font=\scriptsize,
  fbar/.style={line width=5pt, draw=gray!65},
  faxis/.style={draw=gray!55, thin}
]
\draw[faxis] (-0.35,0.4) -- (4.3,0.4);
\draw[faxis] (0,0.55) -- (0,-4.35);
\node[anchor=west] at (4.45,0.4) {STRICT margin, points};
\node[anchor=east] at (0,0) {financial};
\draw[fbar] (0,0) -- (2.50,0);
\node[anchor=west] at (2.61,0) {+20.8};
\node[anchor=east] at (0,-0.42) {student\_club};
\draw[fbar] (0,-0.42) -- (1.52,-0.42);
\node[anchor=west] at (1.63,-0.42) {+12.7};
\node[anchor=east] at (0,-0.84) {debit\_card\_specializing};
\draw[fbar] (0,-0.84) -- (1.46,-0.84);
\node[anchor=west] at (1.57,-0.84) {+12.2};
\node[anchor=east] at (0,-1.26) {formula\_1};
\draw[fbar] (0,-1.26) -- (0.82,-1.26);
\node[anchor=west] at (0.93,-1.26) {+6.8};
\node[anchor=east] at (0,-1.68) {card\_games};
\draw[fbar] (0,-1.68) -- (0.53,-1.68);
\node[anchor=west] at (0.64,-1.68) {+4.4};
\node[anchor=east] at (0,-2.10) {codebase\_community};
\draw[fbar] (0,-2.10) -- (0.44,-2.10);
\node[anchor=west] at (0.55,-2.10) {+3.7};
\node[anchor=east] at (0,-2.52) {european\_football\_2};
\draw[fbar] (0,-2.52) -- (0.40,-2.52);
\node[anchor=west] at (0.51,-2.52) {+3.3};
\node[anchor=east] at (0,-2.94) {thrombosis\_prediction};
\draw[fbar] (0,-2.94) -- (-0.11,-2.94);
\node[anchor=east] at (-0.19,-2.94) {-0.9};
\node[anchor=east] at (0,-3.36) {superhero};
\draw[fbar] (0,-3.36) -- (-0.14,-3.36);
\node[anchor=east] at (-0.22,-3.36) {-1.2};
\node[anchor=east] at (0,-3.78) {toxicology};
\draw[fbar] (0,-3.78) -- (-0.70,-3.78);
\node[anchor=east] at (-0.78,-3.78) {-5.8};
\node[anchor=east] at (0,-4.20) {california\_schools};
\draw[fbar] (0,-4.20) -- (-0.90,-4.20);
\node[anchor=east] at (-0.98,-4.20) {-7.5};
\node[draw, rounded corners=2pt, fill=gray!5, align=center, anchor=west, minimum width=3.9cm] at (4.45,-1.9)
  {\textbf{aggregate}\\+43 questions / +4.0 pt\\7 wins, 0 ties, 4 losses\\McNemar $p=0.00117$};
\end{tikzpicture}}
\caption{Per-database BIRD STRICT margins for the deepseek-reasoner glossary-on comparison. The SQL
arm receives the official BIRD glossary rendered as compact SQL-native table/column descriptions and
uses SQL-side repair/voting. The aggregate margin is +43 questions (+4.0 points). Bar length is proportional to
percentage-point margin.}
\label{fig:11a}
\end{figure}
```

**Margin decomposition (the baseline-symmetry answer, §8.5).** The clean-first-shot
decomposition was instrumented for the deepseek-chat checkpoint. It is therefore a machinery
audit rather than the reasoner headline itself. Splitting that evaluation set by whether the
substrate arm was clean on its first generation (no repair, no extra samples, lazily
accepted):

| subset | n | VirtualSet | direct SQL | margin |
|---|---:|---:|---:|---:|
| clean first generation | 890 | 623 (70.0%) | 572 (64.3%) | **+51** |
| repair / voting tail | 182 | 88 (48.4%) | 89 (48.9%) | -1 |

In this checkpoint, **the paired advantage lives on the clean-first-shot majority**, where
the substrate arm spent exactly one construct-model call — the same call budget as the SQL
arm. On the tail the arms are even: repair and voting do not produce a paired advantage
there; they keep the typed target from forfeiting when its checker rejects an expression. Two
further bounds constrain the symmetry question. Of the SQL arm's 411 failures, only **18
(4.4%) are invalid, non-executing statements** (verified by re-executing every failed query);
393 executed and returned a wrong answer, which no regenerate-on-error loop repairs without
an oracle. Even crediting the SQL arm all 18 invalid generations as wins, the chat-checkpoint
margin remains +32 (McNemar p ≈ 0.04). This audit does not by itself establish that the
reasoner headline is independent of the extra machinery, but it shows that, in the instrumented
checkpoint, repair/voting prevent typed-target forfeits rather than create the paired
advantage.

The reported margin is the post-freeze evaluation-split margin. Development-slice results
are not used as evidence.

## R1-bis. Earlier checkpoint: deepseek-chat shows the same direction

Before the reasoner run, the same paired protocol was run with deepseek-chat as the construct
model on both arms (same 1,072-question evaluation split, same evidence, same grading). This
checkpoint is weaker as a headline because three generic substrate/lift fixes were diagnosed
during the campaign and three affected databases were rerun whole (§8.4), but it is valuable
as an independent checkpoint and as the run for which the clean-first-shot machinery
decomposition was instrumented:

| | VirtualSet | direct SQL | margin |
|---|---:|---:|---:|
| **evaluation split total** | **711 (66.3%)** | 661 (61.7%) | **+50 (+4.7 pt)** |

McNemar exact: discordant 136 (VirtualSet-only correct) vs 86 (SQL-only correct), two-sided
**p = 9.6×10⁻⁴**; paired-bootstrap 95% CI on the margin **[+21, +80] questions ([+2.0,
+7.5] points)**. Per-database: **10 wins / 0 ties / 1 loss**; the loss
(california_schools, -2 questions) flips positive in the original plain-SQL reasoner run. The
direction is therefore not tied to one checkpoint; the corrected glossary-on reasoner audit is
reported in R1. Because both runs use one vendor family, this is a checkpoint replication, not
a vendor-level replication.

Robustness note: in the original plain-SQL reasoner reference, excluding card_games entirely
(the database whose development few-shot experiment preceded the freeze), the margin is +60 on
936 questions (+6.4 pt) and the per-database sweep holds.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.92\linewidth}{!}{%
\begin{tikzpicture}[
  font=\scriptsize,
  chatbar/.style={line width=3.2pt, draw=gray!45},
  reasonbar/.style={line width=3.2pt, draw=gray!80},
  negbar/.style={line width=3.2pt, draw=gray!35, dashed},
  faxis/.style={draw=gray!55, thin}
]
\draw[faxis] (0,0.35) -- (3.5,0.35);
\node[anchor=west] at (3.65,0.35) {margin points};
\node[anchor=west] at (5.7,0.35) {chat / \textbf{reasoner}};
\node[anchor=east] at (-0.6,0) {formula\_1};
\draw[chatbar] (0,0.08) -- (1.28,0.08); \draw[reasonbar] (0,-0.08) -- (1.92,-0.08); \node[anchor=west] at (2.05,0) {+8.5 / +12.8};
\node[anchor=east] at (-0.6,-0.46) {student\_club};
\draw[chatbar] (0,-0.38) -- (1.50,-0.38); \draw[reasonbar] (0,-0.54) -- (1.91,-0.54); \node[anchor=west] at (2.05,-0.46) {+10.0 / +12.7};
\node[anchor=east] at (-0.6,-0.92) {debit\_card\_specializing};
\draw[chatbar] (0,-0.84) -- (3.30,-0.84); \draw[reasonbar] (0,-1.00) -- (1.83,-1.00); \node[anchor=west] at (3.45,-0.92) {+22.0 / +12.2};
\node[anchor=east] at (-0.6,-1.38) {financial};
\draw[chatbar] (0,-1.30) -- (0.63,-1.30); \draw[reasonbar] (0,-1.46) -- (1.04,-1.46); \node[anchor=west] at (1.17,-1.38) {+4.2 / +6.9};
\node[anchor=east] at (-0.6,-1.84) {card\_games};
\draw[chatbar] (0,-1.76) -- (0.11,-1.76); \draw[reasonbar] (0,-1.92) -- (0.89,-1.92); \node[anchor=west] at (1.02,-1.84) {+0.7 / +5.9};
\node[anchor=east] at (-0.6,-2.30) {european\_football\_2};
\draw[chatbar] (0,-2.22) -- (1.16,-2.22); \draw[reasonbar] (0,-2.38) -- (0.83,-2.38); \node[anchor=west] at (1.29,-2.30) {+7.7 / +5.5};
\node[anchor=east] at (-0.6,-2.76) {thrombosis\_prediction};
\draw[chatbar] (0,-2.68) -- (0.26,-2.68); \draw[reasonbar] (0,-2.84) -- (0.78,-2.84); \node[anchor=west] at (0.91,-2.76) {+1.7 / +5.2};
\node[anchor=east] at (-0.6,-3.22) {codebase\_community};
\draw[chatbar] (0,-3.14) -- (0.23,-3.14); \draw[reasonbar] (0,-3.30) -- (0.44,-3.30); \node[anchor=west] at (0.57,-3.22) {+1.5 / +2.9};
\node[anchor=east] at (-0.6,-3.68) {toxicology};
\draw[chatbar] (0,-3.60) -- (0.74,-3.60); \draw[reasonbar] (0,-3.76) -- (0.44,-3.76); \node[anchor=west] at (0.87,-3.68) {+4.9 / +2.9};
\node[anchor=east] at (-0.6,-4.14) {superhero};
\draw[chatbar] (0,-4.06) -- (0.36,-4.06); \draw[reasonbar] (0,-4.22) -- (0.36,-4.22); \node[anchor=west] at (0.49,-4.14) {+2.4 / +2.4};
\node[anchor=east] at (-0.6,-4.60) {california\_schools};
\draw[negbar] (0,-4.52) -- (-0.45,-4.52); \draw[reasonbar] (0,-4.68) -- (0.23,-4.68); \node[anchor=west] at (0.36,-4.60) {-3.0 / +1.5};
\node[draw, rounded corners=2pt, fill=gray!5, align=center, anchor=west, minimum width=3.5cm] at (4.7,-2.2)
  {\textbf{plain-SQL reference}\\chat: +4.7, $p=9.6\times10^{-4}$\\reasoner: +6.3, $p=2.7\times10^{-7}$\\California flips positive};
\end{tikzpicture}}
\caption{Per-database margin replication across construct models for the original plain-SQL
reference comparison. The corrected glossary-on SQL audit is reported separately in Fig.~\ref{fig:11a}.
Bar length is proportional to percentage-point margin.}
\label{fig:11c}
\end{figure}
```

## R2. Engine behavior / accuracy decoupling

A full failure sweep across all 11 databases (three-way comparison: generated expression →
pushed-down SQL → gold SQL, with database ground-truth probes on every engine suspect)
found **zero cases where the engine mis-computed a type-clean expression**. Every residual
failure is a model semantic error (wrong aggregation grain, wrong table/edge choice,
projection shape) or a gold defect (BIRD gold inconsistencies — e.g. COUNT vs COUNT(DISTINCT)
on structurally identical questions). Accuracy therefore measures the model on top of the
target system; the execution substrate contributes typed rejection plus repair (R3) and does
not silently corrupt a type-clean answer in the exercised corpus. This is checked by the
parity oracle (in-memory reference semantics vs pushdown SQL) and regression probes committed
to the test suite.

## R3. The repair loop is load-bearing

Type-check rejection with token-anchored error feedback drives the regeneration loop.
Measured on the chat machinery-audit run: **84.3% of questions (904) produce a type-clean,
executable expression on the first generation**; 41 use one repair round and 127 use the
full two-round budget, of which at least 123 surface an executable expression (the residue:
two runtime errors and one never-parseable generation, all counted as failures). The pipeline
produced an executable expression for >99% of questions overall. The guard's role is
asymmetric by design: invisible on the easy majority, and on the hallucination-prone tail it
converts would-be forfeits into answered questions. As the R1-bis machinery audit shows, that
tail reaches parity with direct SQL rather than creating the paired margin.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.82\linewidth}{!}{%
\begin{tikzpicture}[
  font=\scriptsize,
  load/.style={draw=gray!70, fill=gray!35},
  loadmid/.style={draw=gray!70, fill=gray!60},
  loaddark/.style={draw=gray!70, fill=gray!80},
  fbareasy/.style={line width=7pt, draw=gray!75},
  fbartail/.style={line width=7pt, draw=gray!45, dashed}
]
\node[anchor=west] at (0,0.72) {\textbf{repair load over 1,072 questions}};
\draw[load] (0,0) rectangle (5.42,0.32);
\draw[loadmid] (5.42,0) rectangle (5.67,0.32);
\draw[loaddark] (5.67,0) rectangle (6.43,0.32);
\node[anchor=south] at (2.71,0.34) {first generation: 904 / 84.3\%};
\node[anchor=south] at (5.55,0.32) {41};
\node[anchor=south] at (6.05,0.32) {127};
\node[anchor=west] at (0,-0.75) {\textbf{where the paired margin lives}};
\node[anchor=east] at (0,-1.25) {clean first generation};
\draw[fbareasy] (0,-1.25) -- (4.08,-1.25);
\node[anchor=west] at (4.25,-1.25) {890 cases; VirtualSet 623 vs SQL 572; margin +51};
\node[anchor=east] at (0,-1.75) {repair / voting tail};
\draw[fbartail] (0,-1.75) -- (-0.08,-1.75);
\node[anchor=west] at (0.18,-1.75) {182 cases; VirtualSet 88 vs SQL 89; margin -1};
\node[draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, align=center, minimum width=4.4cm] at (3.25,-2.55)
  {repair/voting prevents forfeits;\\it does not create the paired advantage};
\end{tikzpicture}}
\caption{Repair load and baseline-asymmetry decomposition for the deepseek-chat machinery audit.
Most questions are type-clean on the first generation; the paired advantage lives in the
clean-first-shot subset, while repair/voting keeps rejected expressions from becoming forfeits.}
\label{fig:11b}
\end{figure}
```

## R4. Prompt-side levers, systematically ablated

Two prompt-side alternatives were tested during tuning and excluded from the headline
configuration.

| lever | finding | status in R1 |
|---|---|---|
| Global answer-shape rules + per-database convention recipes | Repeated on/off A/B per world; effects stay below the per-world noise floor except one durable formula_1 standings-table correction | Included only where frozen before evaluation; ablated as not explaining the margin |
| Few-shot exemplars from tuning-slice sources | Gains do not generalize across databases; formatting is fragile | Excluded; both arms are zero-shot |

These ablations support the narrower attribution this paper makes: the measured margin is not
explained by few-shot exemplars or per-database recipe tuning, and is best read as evidence for
the typed navigation target system with its rejection/repair machinery.

## R5. The relational→world lift (evaluation-enabling contribution)

BIRD schemas are lifted automatically into typed ontology worlds: PK pinning, FK→edge
construction with value remap (non-PK-target FKs supported), FK inference for undeclared
conventional FKs (`<table>`, `<table>_id` naming), faithful multi-FK column naming (a
22-FK-to-one-target table is navigable only if raw columns keep their real names), and
raw-`_ref` fields preserving SQL's ability to filter dangling keys. This lift is part of the
contribution rather than a preprocessing detail. Several BIRD databases are mis-declared
(european_football_2's `Match.country_id`/`league_id` are real FKs absent from
`dev_tables.json`); recovering them is necessary for whole question classes to be answerable.

## R6. Threats and open items

The remaining threats are bounded but not eliminated.

| threat | mitigation in this paper | remaining gap |
|---|---|---|
| Single model vendor | R1 reports the clean deepseek-reasoner run; R1-bis shows the same direction under deepseek-chat | Both construct models are DeepSeek; a non-DeepSeek replication remains open |
| Single headline benchmark | BIRD is adversarial to our thesis; Spider full-dev robustness points the same direction (§8.7) | No native-ontology public benchmark yet |
| Baseline machinery asymmetry | R1 reports the final reasoner audit with SQL given K = 3 generation, r = 2 execution-feedback repair, and denotation voting; R1-bis decomposes the older chat checkpoint | The remaining machinery difference is the error signal: typed pre-execution diagnostics vs SQLite post-execution feedback |
| Metadata/machinery asymmetry | §8.2 discloses that BIRD's official column glossary is present in the lifted world; the corrected audit gives direct SQL the same official `database_description` source plus K = 3 generation, r = 2 execution-feedback repair, and denotation voting, scoring 681/1072 (63.5%) against VirtualSet's 724/1072 (67.5%) | The remaining asymmetry is the error signal: VirtualSet repairs from pre-execution typed diagnostics, while SQL repairs from post-execution SQLite feedback |
| Gold defects | STRICT is the common-denominator headline; WELL-POSED exposes the effect of mechanically detected clear gold defects | Any single benchmark with noisy gold bounds conclusion strength |
