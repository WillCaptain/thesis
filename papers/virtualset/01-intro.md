# 1. Introduction

Large language models increasingly stand between people and structured data — and increasingly
between people and *actions* on that data. Both directions fail unsafely, and they fail
differently. On the read side, a hallucinated field, edge, or entity type still parses and
executes as SQL: the query returns a plausibly wrong number that propagates into budgets,
audits, and filings with no warning label attached. On the write side the situation is
strictly worse: a wrong `UPDATE` cannot be caught by comparing execution results at all,
because by the time there is a result, the damage is irreversible. Execution-based grading —
the foundation of every text-to-SQL benchmark — is unavailable exactly where the stakes are
highest.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.92\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  fonebox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3cm, minimum height=0.85cm, align=center},
  fonenote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=3.2cm, minimum height=0.65cm, align=center, font=\scriptsize},
  fonearr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[fonebox] (reademit) at (0,0) {\textbf{read}\\LLM emits\\SQL SELECT};
\node[fonebox, right=2cm of reademit] (readfail) {plausibly\\wrong number};
\node[fonebox, right=2.5cm of readfail] (readcatch) {caught after\\by execution\\comparison};
\node[fonebox, below=0.85cm of reademit] (writeemit) {\textbf{write}\\LLM emits\\SQL UPDATE};
\node[fonebox, right=2cm of writeemit] (writefail) {production DB\\already mutated};
\node[fonebox, right=2.5cm of writefail] (writecatch) {no after-the-fact\\benchmark signal};
\node[fonenote, below=0.55cm of writefail] (rule) {write guarantees must act\\before the effect};
\draw[fonearr] (reademit) -- (readfail);
\draw[fonearr] (readfail) -- node[above, font=\scriptsize] {detectably after} (readcatch);
\draw[fonearr] (writeemit) -- (writefail);
\draw[fonearr] (writefail) -- node[above, font=\scriptsize] {irreversible} (writecatch);
\draw[fonearr] (rule.north) -- (writefail.south);
\end{tikzpicture}}
\caption{The two failure modes. Read errors can be detected after execution by comparing
answers; write errors must be prevented before execution because the effect itself is the
damage.}
\label{fig:1}
\end{figure}
```

This asymmetry motivates a different generation target. We present **VirtualSet**, the data
interface of a typed ontology world platform (Entitir), in which the LLM emits typed,
navigation-oriented set expressions in Outline [@outlinerepo] over an entity–edge world:
`orders.filter(o -> o.customer().city == "Paris").count()`. Every expression is checked
against the live world before anything executes: a hallucinated field, edge, receiver, or
action becomes a token-anchored type error that can drive bounded repair. Type-clean reads
execute in one of two modes — the common case compiles to a single set-oriented SQL statement,
while the complex tail runs in a bounded stream interpreter and returns a result or explicit
overflow — with agreement empirically parity-pinned over the exercised operator-composition
space. The same expression language carries decisions: an expression may terminate in an
*action*, which executes in the simulated world under the same guard, emits a world-change
event, and is actualized in the real world only if an external listener approves. The LLM never
touches reality.

The technical hinge is that VirtualSet is both **live** and **receiver-typed**. Static
generated clients are typed but stale when tenant schemas evolve after build time. Dynamic
dictionary or reflection access is live but untyped. VirtualSet occupies the harder cell:
tenant ontologies are loaded and extended at runtime, but GCP still projects the current chain
prefix against the live receiver type and rejects symbols outside that receiver's closure
before execution. Future `this` keeps the entity dimension alive through inherited collection
operators, so after `employees.filter(...)` the chain is still an employee collection with
employee fields, edges, and actions — not a generic stream that must be accessed through
`get("name")`-style strings.

The LLM context makes this live type authority explicit. A shared **System Outline** declares
the VirtualSet algebra (including grouping and aggregates), while a live **World Outline**
declares one world's collections, fields, typed edges, and actions. A shared **Global Recipe**
and a per-world **World Recipe** provide non-authoritative guidance for expression form,
evidence use, and local conventions. The prompt adds the question, evidence, and values. GCP
checks the completed expression against the World Outline, not against a recipe: guidance can
help select a legal expression but cannot make a hallucinated member legal. SQL is then a
read-execution strategy for translatable expressions, not the language into which the ontology
world itself is transformed; an action remains an action in the same expression substrate.
Because the LLM emits VirtualSet rather than dialect SQL, the same expression surface can be
lowered by different GCP2SQL plugins without rewriting prompt exemplars — an architectural
consequence developed in §5, not a multi-engine evaluation claim.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  core/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.6cm, minimum height=0.95cm, align=center},
  guard/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.6cm, minimum height=0.95cm, align=center},
  expr/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.6cm, minimum height=0.95cm, align=center},
  engine/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.1cm, minimum height=0.9cm, align=center},
  write/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.1cm, minimum height=0.9cm, align=center},
  world/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=4.1cm, minimum height=0.95cm, align=center},
  gate/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=4.1cm, minimum height=0.95cm, align=center},
  arr/.style={-{Latex[length=2.2mm]}, thick},
  parityarrow/.style={Latex-Latex, dashed, thick}
]
\node[core] (aip) at (0,0) {\textbf{L5 AIP loop}\\schema-as-code prompt\\LLM emits expression};
\node[guard, below=0.42cm of aip] (gcp) {\textbf{L4 GCP guard}\\whole-expression check\\repairable type errors};
\node[expr, below=0.42cm of gcp] (dsl) {\textbf{L3 VirtualSet DSL}\\typed navigation\\reads + actions};
\node[engine, right=1.25cm of dsl] (sql) {\textbf{GCP2SQL}\\read majority};
\node[engine, below=0.55cm of sql] (stream) {\textbf{GCP2Stream}\\complex read tail};
\node[write, below=0.55cm of stream] (action) {\textbf{Action stream}\\guarded writes};
\node[draw, dashed, rounded corners=3pt, fit=(stream)(action), inner sep=0.16cm] (streambox) {};
\node[world, right=1.25cm of stream] (world) {\textbf{L1 simulated world}\\entities + typed edges\\repository state};
\node[gate, below=0.6cm of world] (gate) {\textbf{L0 actualization gate}\\external listener\\approve / veto};
\node[core, fill=gray!5, below=0.45cm of gate] (real) {Real world\\only after approval};
\draw[arr] (aip) -- (gcp);
\draw[arr] (gcp) -- (dsl);
\draw[arr] (dsl.east) -- node[above, font=\scriptsize] {read} (sql.west);
\draw[arr] (dsl.east) .. controls +(right:0.75cm) and +(left:0.75cm) .. node[above, font=\scriptsize] {fallback} (stream.west);
\draw[arr] (dsl.east) .. controls +(right:0.75cm) and +(left:0.75cm) .. node[below, font=\scriptsize] {write} (action.west);
\draw[parityarrow] (sql) -- node[right, font=\scriptsize, align=center] {parity\\oracle} (stream);
\draw[arr] (sql.east) -- (world.north west);
\draw[arr] (stream.east) -- (world.west);
\draw[arr] (action.east) -- (world.south west);
\draw[arr] (world) -- node[right, font=\scriptsize] {event} (gate);
\draw[arr] (gate) -- (real);
\node[draw=gray!70, dashed, rounded corners=2pt, fill=gray!10, text=gray!75, font=\scriptsize, align=center, below=0.35cm of action, minimum width=3.6cm, inner sep=2pt] (streamnote)
  {same Outline/GCP\\stream runtime};
\node[draw=gray!70, dashed, rounded corners=2pt, fill=gray!5, text=gray!85, font=\scriptsize, align=left, below right= -1cm and 0.7cm of aip, minimum width=6.8cm, inner sep=3pt] (example)
  {\textbf{execution demo}\\
   \texttt{employees}\\
   \texttt{.filter(e -> e.gender=="male")} \textrm{// SQL execution}\\
   \texttt{.map(e -> \{ custom logic; e.computer \})} \textrm{// stream execution}\\
   \texttt{.retire()} \textrm{// action execution}};
\end{tikzpicture}}
\caption{Six-layer VirtualSet system architecture. The LLM-facing target is a typed
VirtualSet expression; the substrate checks it before execution, chooses SQL or stream
execution for reads, and routes writes through a simulated world plus external actualization
gate.}
\label{fig:2}
\end{figure}
```

The type-substrate theory this system uses — OEM structural compatibility, GCP's
four-dimensional constraint projection, and the future-`this` projection extension — is developed in the companion GCP
technical report [@dli-paper], supplied as background. This paper's claims do not require the
reader to accept those proofs: the system contribution is carried by the implemented
VirtualSet layer, and the execution claims are carried by the parity oracle, failure sweeps,
and controlled evaluation reported here.

## 1.1 The empirical strategy: SQL's home turf, model held constant

Claims about generation targets are easy to make and hard to ground: native ontology QA lacks
execution-graded public benchmarks at scale. We therefore evaluate on **BIRD** [@li-bird-2023],
SQL's home turf: relational schemas, SQL-shaped questions, and gold SQL. We lift its schemas
automatically into typed ontology worlds (primary-key pinning; foreign-key edges with value
remapping, including FKs that reference non-key columns; inference of undeclared conventional
FKs; faithful naming for multi-FK tables, e.g. a Match table with twenty-two player slots) and
compare the full VirtualSet target system against direct SQL generation. The construct model,
natural-language question, BIRD evidence, value dictionary, zero-shot condition,
timeout/concurrency envelope, and execution-based grader are held constant. The disclosed
differences are system affordances: VirtualSet carries schema-as-code, lifted glossary and
recipe metadata, GCP type-check and repair, lazy voting, and confidence retry; SQL receives a
textual schema plus the same official BIRD glossary source, and in the final fairness audit is
also given execute-feedback repair and denotation voting. This is a system comparison, not an
isolated grammar ablation, and §8 decomposes the measured margin where instrumentation permits.

On a 1,072-question evaluation split whose final configuration was frozen before the reported
runs (§8.3–§8.4), the headline deepseek-reasoner pair answers **67.5%** for VirtualSet against
**63.5%** for glossary-matched direct SQL with repair/voting — **+4.0 points**,
McNemar exact **p = 0.00117** — with both arms operating zero-shot and both receiving BIRD's
official glossary source. The diagnostic WELL-POSED tier, which removes mechanically clear gold
defects while leaving ambiguous cases counted as failures, gives **69.8%** versus **65.8%**
(+4.0 points). Prompt-side levers are
systematically ablated: per-database recipe guidance moves results below the per-database
noise floor, and few-shot exemplars explored during development did not generalize and were
excluded from the final configuration. The strongest attribution the current evidence supports
is to the target system — typed navigation, pre-execution rejection with repair, and the
execution substrate — rather than to few-shot prompt engineering. The same direction appears
under the cheaper deepseek-chat checkpoint and in a Spider dev-set robustness run (§8.7). BIRD
is therefore the claim of record, not the only external signal.

The margin is intentionally not sold as a large new text-to-SQL leaderboard jump. After the SQL
arm receives glossary metadata, repair, and voting, the remaining read-side advantage is modest
but statistically reliable. Its role in the paper is narrower and more important: it shows that
a typed ontology-world target remains competitive, and still improves accuracy on SQL's home
turf, while adding the pre-execution diagnostics and action guards needed by a data-grounded
decision system.

A second finding decouples substrate reliability from model accuracy. A full-corpus failure
analysis (generated expression → compiled SQL → gold, with database ground-truth probes on
every engine suspect) finds **no case in which the engine mis-computed a type-clean
expression**. Every residual failure is a model semantic error (aggregation grain, table or
edge choice, projection shape) or a gold defect. Accuracy measures the model; the engine audit
tests whether the substrate preserves the meaning of type-clean expressions.

## 1.2 Contributions

**C1 — A live, receiver-typed world abstraction with dual-mode, parity-pinned execution
(§4–§5).** The `VirtualSet` algebra over entity–edge worlds: lazy, type-guarded set
expressions whose operator collection derives structurally from the current receiver type,
even when the ontology is loaded at runtime. GCP gives dynamic-language emissions a
pre-execution legality check, and future `this` preserves the concrete entity dimension
through inherited collection operators. GCP2SQL lowers type-clean chains to single
set-oriented SQL statements; a bounded stream interpreter executes the non-translatable tail
or fails explicitly on overflow; and an empirical parity oracle compares in-memory reference
semantics with compiled SQL across the exercised operator-composition space. The stream engine
that covers the complex tail is the same engine that executes actions.

**C2 — A controlled comparison against glossary-matched direct SQL generation (§8,
§8-bis).** The relational-to-world lift; the development/evaluation split with explicit
freeze qualifications; the model-held-constant protocol; the +4.0-point STRICT headline result
against glossary-matched SQL with repair/voting; same-direction robustness checks; the engine audit that
separates substrate behavior from model accuracy; and prompt-lever ablations that bound the
role of few-shot and recipe guidance. To our knowledge this is the first execution-graded
benchmark-scale comparison of a typed ontology-world target system against direct SQL
generation with the construct model and grader held fixed.

**C3 — A guarded write chain: actions as type-checked expressions in a simulated world
(§7).** Actions share the expression language, the type guard, and the stream engine. On a
thirty-body corpus spanning four hallucination classes (field, relation, chain, receiver),
the pre-execution guard intercepts **20/20 hallucinated action bodies with 0/10 false
positives** (2.4 s mean, 2.2 s median per check). We report this as a guard sanity corpus, not
as an action benchmark. World mutations publish change events consumed by external listeners
that gate real-world actualization; we report this event-gated architecture as deployed
(production worlds on the Entitir platform), with a qualitative case study rather than a
benchmark claim.

The anonymized artifact — the Outline/GCP substrate, the Entitir world platform, the
GCP2SQL compiler, the evaluation harness with both arms, the lift pipeline, and the run
ledger — is prepared for review release at tagged commits.

## 1.3 What this paper claims and does not claim

**We claim** (i) the measured read-chain result of §1.1, exactly as scoped: the full
VirtualSet target system beats direct SQL generation under a controlled, execution-graded
BIRD comparison with explicit freeze, metadata, and baseline-machinery qualifications; (ii)
engine reliability as a decoupled property, evidenced by the full-corpus failure analysis and
the parity oracle; (iii) pre-execution interception of hallucinated action bodies at the
reported scale (30-body corpus); and (iv) a deployed architecture in which simulated-world
actions are event-gated before real-world effect.

**We do not claim** best absolute accuracy on BIRD (our construct model is a cost-efficient
commodity model; leaderboard systems use larger models and richer pipelines orthogonal to the
target-representation question we manipulate). **We do not claim** results on native ontology
benchmarks; BIRD is used because it stress-tests the typed-world target on SQL's native
terrain, not because it exhausts the ontology-world setting. **We do not claim** freedom from
hallucination: the guard rejects identifier-level hallucination, while semantic errors within
type-clean expressions remain and are quantified. **We do not claim** the interactive per-step
closure protocol ("present-before-emit") as implemented; the shipped mechanism is a lean
one-shot generation with schema-as-code in context and a type-check-reject-repair loop (§6 maps
the design onto the implementation). **We do not claim** that the BIRD comparison isolates the
generation target from every other system affordance: the glossary metadata and baseline
machinery asymmetries are disclosed in §8 and are part of the current system comparison.
Finally, the six-phase agent loop and deployment-layer lifters described in earlier drafts are
design directions, not measured contributions of this paper.

## 1.4 Organisation

§2 motivates with an end-to-end example spanning both failure modes (a plausibly-wrong read
and an ungradable write). §3 summarises the GCP substrate to the depth the paper depends on.
§4 develops the VirtualSet abstraction; §5 the dual-mode execution and the parity oracle. §6
describes the shipped generation-and-repair loop. §7 presents the write chain and the
event-gated deployment architecture with the production case study. §8 presents the evaluation design as executed —
benchmark, lift, split, frozen configuration, and the disclosed deviations from the
pre-registered plan (preserved in supplementary material); §8-bis reports the results of
record. §9 positions against
text-to-SQL, constrained decoding, typed codegen, semantic layers, and ontology platforms. §10 concludes with limitations.
