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
the VirtualSet algebra, including grouping and aggregation operators, while a live **World
Outline** declares one world's collections, fields, typed edges, and actions. A shared **Global
Recipe** and per-world **World Recipe** provide non-authoritative guidance for expression form,
evidence use, and local conventions. The prompt adds the question, evidence, and values. GCP
checks the completed expression against the World Outline, not against a recipe: guidance can
help select a legal expression but cannot make a hallucinated member legal. SQL is therefore a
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


# 2. Motivating Example: When the Number Has to Be Right

> **Provenance.** This section is an *illustrative construction*, not a measured run: the
> schema is minimal by design, and the failure and repair traces are composites of failure
> classes that recur throughout the measured evaluation (§8-bis). Every quantitative claim
> in the paper lives in §8; nothing in this section is evidence.

A finance director walks up to the corporate data analyst with a question:

> *"How many employees who became eligible for retirement this year are still holding
> company laptops they have not returned? And what is the total replacement value at risk?"*

The two answers — a count and a sum — are inputs to a budget decision. If the true count is
89 and the exposure ¥750 K, but the LLM-driven agent silently reports 47 and ¥382 K, the
budget is wrong by half and the discrepancy will not surface until quarter-end audit, by
which point the director has already signed off. The question is mundane; the schema is
small; the danger is that the model produces a query that *executes successfully* and
returns *a plausible number* that is silently wrong.

## 2.1 The Ontology Fragment

Two entity types — `Employee` and `Laptop` — connected by one edge:

```outline
outline Employee = VirtualSet {
  age:        Int,
  status:     String,
  hireDate:   Date,
  assignedLaptop: Laptop
};

outline Laptop = VirtualSet {
  model:      String,
  value:      Decimal,
  returnDate: Date?
};
```

By inheriting from `VirtualSet<a>` (§4), every entity collection supports a uniform fluent
operator algebra — `filter`, `map`, `group_by`, aggregation terminals — plus edge-navigation
members generated from the declared relations. (The 1-to-1 edge is an organizational
convention chosen for readability; a 1-to-many issuance relation types as
`VirtualSet<Laptop>` and the chain acquires a `flat_map`, with the same guarantees.)

## 2.2 Baseline: a Plausibly-Wrong Number

Given the schema serialised as text, an LLM asked for a direct graph-query answer plausibly
emits:

```cypher
MATCH (e:Employee)-[:assignedLaptop]->(l:Laptop)
WHERE e.age > 65
  AND l.returned = false
RETURN count(e) AS retiring_count, sum(l.value) AS exposure_at_risk;
```

The query parses, executes, and returns a concrete row — no syntax error, no exception, no
warning — and it is wrong twice over. `l.returned` does not exist (the schema has
`returnDate: Date?`); the query engine silently evaluates it to `NULL`, the predicate
becomes `NULL`, and an entire class of laptops is dropped. And `e.age > 65` excludes the
65-year-old cohort if eligibility is inclusive — a semantic boundary the schema alone does
not decide. Neither error is the kind a parser catches; each shifts the answer by tens of
percent; together they halve the count. **The director sees a number, signs off, and the
wrong budget propagates.**

The two errors are of different kinds, and the paper is explicit about which one the
substrate eliminates. The field hallucination (`l.returned`) is *structurally blocked*: a
typed target makes it a compile-time rejection. The boundary semantics (`>` vs `>=`) is
domain knowledge; no type system supplies it. It is addressed — like all value- and
convention-grounding — by the metadata channels the evaluation discloses and ablates
(§8.2), not by the guarantee. §1.3 draws this boundary precisely.

## 2.3 VirtualSet: Rejection Before Execution

Asked the same question against the same world, with the generation target a VirtualSet
expression type-checked by GCP before anything executes (§6), the loop behaves as follows:

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.92\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  ffivebox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.4cm, minimum height=0.78cm, align=center},
  ffivenote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=3.4cm, minimum height=0.62cm, align=center, font=\scriptsize},
  ffivearr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[ffivebox] (q) at (0,0) {question\\retiring employees\\with laptops?};
\node[ffivebox, right=0.85cm of q] (a1) {attempt 1\\\texttt{retirementEligible}};
\node[ffivenote, below=0.45cm of a1] (e1) {FIELD\_NOT\_FOUND\\members include age};
\node[ffivebox, right=0.85cm of a1] (a2) {attempt 2\\\texttt{devices()}};
\node[ffivenote, below=0.45cm of a2] (e2) {FIELD\_NOT\_FOUND\\edge is assignedLaptop};
\node[ffivebox, right=0.85cm of a2] (a3) {attempt 3\\age + assignedLaptop\\returnDate null};
\node[ffivebox, right=0.85cm of a3] (ans) {type-clean\\one SQL statement\\count = 89};
\draw[ffivearr] (q) -- (a1);
\draw[ffivearr] (a1) -- node[above, font=\scriptsize] {repair from closure} (a2);
\draw[ffivearr] (a2) -- node[above, font=\scriptsize] {repair from closure} (a3);
\draw[ffivearr] (a3) -- node[above, font=\scriptsize] {execute} (ans);
\draw[ffivearr] (e1.north) -- (a1.south);
\draw[ffivearr] (e2.north) -- (a2.south);
\end{tikzpicture}}
\caption{Generation-and-repair trace. Token-anchored GCP errors expose the missing symbol and
the receiver closure, allowing the LLM to repair the expression before any database execution.}
\label{fig:5}
\end{figure}
```

```text
# Attempt 1 — one shot.
employees.filter(e -> e.retirementEligible)
                       ^^^^^^^^^^^^^^^^^^^
FIELD_NOT_FOUND : Employee.retirementEligible
members(Employee) = [age, status, hireDate, assignedLaptop]

# Attempt 2 — repaired from the closure; a second slip on the edge name.
employees.filter(e -> e.age >= 65).filter(e -> e.devices()...
                                                ^^^^^^^
FIELD_NOT_FOUND : Employee.devices
members(Employee) = [age, status, hireDate, assignedLaptop : Employee -> Laptop]

# Attempt 3 — type-clean; executes.
let retiring = employees
  .filter(e -> e.age >= 65)
  .filter(e -> e.assignedLaptop().returnDate == null);

retiring.count();                                  // 89
retiring.map(e -> e.assignedLaptop().value).sum(); // ¥750 K
```

The whole expression is inferred by GCP — constraints built from the declared outlines,
projected against the chain; OEM decides satisfaction; future `this` keeps the entity
subtype alive through the operator chain (§3) — *before* anything executes. The feedback is
token-anchored and carries the receiver's legal members, so the repair is a focused
correction rather than a guess against a stack trace. The hallucinated identifiers of §2.2
cannot survive to execution here; what the loop does *not* supply is the `>=` boundary — in
the measured evaluation that class of knowledge arrives as benchmark-provided evidence,
identically visible to both arms (§8.3).

## 2.4 Why Member-Access Granularity, Not Token-Level

Constrained decoding (LMQL [@beurerkellner-2023-lmql], Outlines [@willard-2023]) guards
generation token by token against a precomputable grammar. An ontology-grounded target is
not grammar-bounded in that sense: which members are legal at a chain step depends on the
*receiver type*, which depends on the chain built so far — after an edge navigation the
legal vocabulary changes entirely. The natural checkpoint is therefore the **member
access**: the closure is projected at runtime against the current receiver, one check per
`.operator` step rather than per token, and a 50-token chain carries only 5–8 such checks.
The trade-off — coarser checkpoints, compensated by whole-expression checking before
execution — is contrasted with the token-level position in §9.

## 2.5 The Write Half: the Number Becomes a Decision

The director's question does not end with a number. The next sentence is an instruction:

> *"Fine — initiate laptop recovery for those 89 people, and release the ¥750 K provision."*

Now the LLM is not reading the world; it is changing it. And here the industry's standard
safety net — execution-based checking — is structurally unavailable. A wrong `SELECT` can be
caught by comparing its result against expectation; a wrong `UPDATE` has no result to
compare until its effects are irreversible. No benchmark grades writes by executing them,
for the same reason no sane operator lets an LLM's raw `UPDATE` reach a production database.

VirtualSet's answer is that the instruction compiles to the *same kind of typed expression*
as the question did:

```outline
employees
  .filter(e -> e.age >= 65)
  .filter(e -> e.assignedLaptop().returnDate == null)
  .initiate_recovery()
```

Three protections apply, in order. The action body is type-guarded **before execution**
exactly as the read chain was — a hallucinated field, edge, or receiver is a compile-time
rejection, not a mutation (§7 reports the measurement). The action executes against the
**simulated ontology world**, not against reality: the mutation is real inside the world and
nowhere else. And the world publishes the change as an event, leaving **external
listeners** — organizational policy, a human approver, a downstream system — to decide
whether the real world executes the simulated decision (§7). The LLM's reach ends at the
world boundary.

The read half of this example shows why the typed target produces *right numbers*; the
write half shows why it is the only target on which the *decision that follows* can be made
safe at all. The rest of the paper develops the substrate that makes both halves the same
mechanism — and §8-bis measures the read half against the strongest available baseline:
direct SQL generation on SQL's own benchmark.


# 3. Background: The GCP Substrate

VirtualSet is a system built on the **GCP (Generic Constraints Projection) substrate**, whose
formal development — definitions, derivation rules, theorem statements, proofs — lives in a
companion technical report [@dli-paper]. We cite that report as *background only*: no claim
of this paper depends on its results, and every execution-level guarantee claimed here is
carried by this paper's own evidence (the parity oracle and failure sweeps of §5 and
§8-bis). This section summarises what VirtualSet consumes from the substrate and fixes
notation.

## 3.1 GCP and Its Mechanisms

GCP combines a structural compatibility mechanism, four-dimensional constraint projection,
and a fluent-chain projection extension. These mechanisms are developed formally in the GCP
paper [@dli-paper] §3–§5. We describe them only at the granularity needed for the rest of
this paper:

**OEM (Outline Equational Matching).** OEM is GCP's structural subtyping mechanism
on the Outline type lattice: one type satisfies another by member shape, not by nominal class
identity. It is open to extension, so new entity declarations and edge types integrate without
revising the existing relation. The formal derivation system and preorder results are in the
GCP report [@dli-paper] §3.

For VirtualSet, OEM provides the subtyping algebra over which the `VirtualSet<a>` base type and its entity-specific extensions are organised (§4). When `Employees ≼ VirtualSet<Employee>`, the entity collection inherits the base type's operator algebra under standard structural subtyping rules.

**Four-dimensional constraint projection.** GCP projects the current chain prefix
against the live receiver type and returns the legal closure. For VirtualSet, that means the
checker can ask, at `employees.filter(...).`, which fields, edges, actions, and collection
operators are legal on the receiver that remains after the prefix. This is the mechanism that
makes dynamic-language LLM emissions legally checkable before execution. Internally, the GCP
report models unresolved parameters as generic values with monotone constraint dimensions and
proves the projection and convergence properties needed by the implementation [@dli-paper] §4.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.9\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  fthreebox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.4cm, minimum height=0.85cm, align=center},
  fthreenote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=3.3cm, minimum height=0.6cm, align=center, font=\scriptsize},
  fthreearr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[fthreebox] (generic) at (0,0) {\textbf{Genericable $\langle a\rangle$}\\four monotone\\constraints};
\node[fthreenote, above left=0.45cm and 0.65cm of generic] (decl) {declaredToBe\\annotation};
\node[fthreenote, below left=0.45cm and 0.65cm of generic] (ext) {extendToBe\\values seen};
\node[fthreenote, above right=0.45cm and 0.65cm of generic] (has) {hasToBe\\contextual requirement};
\node[fthreenote, below right=0.45cm and 0.65cm of generic] (def) {definedToBe\\structural access};
\node[fthreebox, right=1.35cm of generic] (proj) {\textbf{projection}\\actual receiver\\+ OEM check};
\node[fthreebox, right=1.35cm of proj] (ok) {concrete outline\\e.g. Employee};
\node[fthreenote, below right=0.65cm and 1.0cm of proj] (bad) {\texttt{e.retirementEligible}\\FIELD\_NOT\_FOUND};
\draw[fthreearr] (decl) -- (generic);
\draw[fthreearr] (ext) -- (generic);
\draw[fthreearr] (has) -- (generic);
\draw[fthreearr] (def) -- (generic);
\draw[fthreearr] (generic) -- (proj);
\draw[fthreearr] (proj) -- node[above, font=\scriptsize] {satisfies} (ok);
\draw[fthreearr] (bad.north) -- node[right, font=\scriptsize] {not in closure} (proj.south);
\end{tikzpicture}}
\caption{GCP constraint projection. Four dimensions populate a stable definition-time
Genericable template; a fresh projection session checks the actual receiver against a copied
template without rewriting the definition, and rejects accesses outside the receiver closure.}
\label{fig:3}
\end{figure}
```

For VirtualSet, the runtime surface of GCP is `can_chain(prefix)`. Given a chain prefix, the
engine returns the closure of operators legal at the current chain state. The expression is
therefore not merely parsed; each member access is projected against the live receiver type. A
hallucinated member becomes a failed inference obligation with a receiver-specific closure,
not a database/runtime event. The same receiver-scoped surface is where principal-aware
authorization can attach (§10.2): intersecting the type-legal closure with authorized members
turns access control into a pre-execution projection, not a post-hoc check on generated SQL.
The projection cost characterized in the GCP report is the latency-budget anchor for §5 and §6.

**The future-`this` projection extension.** Future `this` is the GCP extension that keeps a fluent expression
receiver-typed after inherited collection operators. A base operator such as `filter` can be
declared once on `VirtualSet<a>`, yet when it is called on `Employees`, the result remains an
employee collection rather than degrading to a generic container. The formal rule and
preservation result are in the GCP report [@dli-paper] §5.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.9\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  ffourbox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.9cm, minimum height=0.78cm, align=center},
  ffourbad/.style={draw, rounded corners=3pt, fill=gray!12, minimum width=3.9cm, minimum height=0.78cm, align=center},
  ffourarr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[font=\bfseries] at (0,0.85) {without future \texttt{this}};
\node[font=\bfseries] at (5.4,0.85) {with future \texttt{this}};
\node[ffourbox] (a1) at (0,0) {\texttt{employees}\\VirtualSet<Employee>};
\node[ffourbad, below=0.35cm of a1] (a2) {\texttt{.filter(...)}\\VirtualSet<a>};
\node[ffourbad, below=0.35cm of a2] (a3) {\texttt{.assignedLaptop()}\\unknown member};
\node[ffourbox] (b1) at (5.4,0) {\texttt{employees}\\VirtualSet<Employee>};
\node[ffourbox, below=0.35cm of b1] (b2) {\texttt{.filter(...)}\\this = VirtualSet<Employee>};
\node[ffourbox, below=0.35cm of b2] (b3) {\texttt{.assignedLaptop()}\\entity edge visible};
\draw[ffourarr] (a1) -- (a2);
\draw[ffourarr] (a2) -- (a3);
\draw[ffourarr] (b1) -- (b2);
\draw[ffourarr] (b2) -- (b3);
\node[draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, align=center, font=\scriptsize, below=0.55cm of b3, minimum width=7.5cm]
  {chain operators can be inherited without losing entity-specific fields and edges};
\end{tikzpicture}}
\caption{Future \texttt{this}. A generic stream operator that returns the base type erases the
entity dimension; future \texttt{this} preserves the receiver's concrete VirtualSet type across
the chain.}
\label{fig:4}
\end{figure}
```

For VirtualSet, future `this` is what makes inheritance from `VirtualSet<a>` work without
losing receiver precision. An entity collection like `Employees` inherits the operator
algebra; a chain `employees.filter(...).map(...)` retains `VirtualSet<Employee>` at every step
rather than degrading to `VirtualSet<a>`. The chain-wide preservation is what keeps
entity-specific fields, edges, and actions reachable after a generic operator like
`.filter(...)`. Without it, a live ontology platform would have to recover those members by
string-keyed lookup (`get("name")`, `dict["name"]`, reflection), which is precisely the
surface an LLM can hallucinate past and the checker cannot infer through.

## 3.2 The Substrate-Requirements Paradigm (P1/P2/P3)

The GCP paper formulates a *present-before-emit ontology navigation* paradigm and identifies
three substrate properties P1, P2, P3 as jointly sufficient for that paradigm. This paper uses
the properties but does not reproduce the sufficiency argument.

The three substrate properties are:

- **P1 — Schema-bounded operator naming.** Every operator legal at any chain step is named in the schema; the closure is finite and statically enumerable.
- **P2 — Entity-dimension retention through chains.** Chain operators preserve the receiver's concrete extended type at the result.
- **P3 — Runtime candidate-closure projection.** The substrate provides `can_chain(prefix)` returning the closure of operators legal at the current chain state.

The GCP substrate delivers P1, P2, P3 as intrinsics on the Outline carrier; see [@dli-paper]
§6.3 for the mechanism-to-property correspondence. VirtualSet is the system layer
that consumes all three: P1 makes the agent loop's closure enumerable (§6.3); P2 keeps
entity-specific operators reachable across chains (§4.4); P3 is the `can_chain` projection
that the agent loop invokes at member-access checks (§6.3).

We do not claim that P1, P2, P3 are necessary for arbitrary anti-hallucination architectures.
The GCP report positions them as sufficient for this paradigm. VirtualSet's system claim is
that on this substrate, with check-before-execute applied at whole-expression granularity, the
architecture of §4–§7 yields a working typed-world data interface with the empirical profile
reported in §8-bis.

## 3.3 The Outline Carrier Language

VirtualSet is implemented on **Outline**, an expression-oriented dynamic language whose type system GCP infers. The relevant facts for this paper are:

- Outline declarations are programme text — an ontology declaration is a fragment of an Outline programme against the same type lattice as a query (Outline tech report [@outlinerepo], §2).
- Outline supports first-class functions, algebraic data types, pattern matching, and a module system.
- Outline's `this{...}` construct activates GCP's future-`this` extension; subtype extensions of a base class inherit methods that return the receiver's concrete type.

For full Outline syntax, operational semantics, and the ontology-as-program-text design, we
cite the Outline tech report [@outlinerepo]. This paper does not reproduce the language
reference.

## 3.4 Scope Boundary

This paper reformalises nothing from the substrate: the OEM derivation system, GCP's
convergence results, the future-`this` preservation theorems, and the paradigm's
sufficiency argument are the companion report's territory [@dli-paper], and the Outline
language reference is its own [@outlinerepo]. This paper builds the engineering system that
consumes them — the VirtualSet abstraction (§4), dual-mode execution (§5), the
generation-and-repair loop (§6), the guarded write chain (§7) — and carries its guarantees
on its own measurements (§8, §8-bis).

The next section develops the VirtualSet abstraction.


# 4. The VirtualSet Abstraction (Contribution C1, Part 1)

This section develops the VirtualSet abstraction: the user-visible base type, its operator
algebra, its lazy runtime model, its interaction with future `this`, and the schema-attached
metadata mechanism. Together with §5's dual-mode execution, this constitutes Contribution C1.

VirtualSet is the point where the GCP substrate (§3) becomes a usable target for LLMs. It gives
runtime ontology data a live, receiver-typed expression shape.

### Context Layers: Two Outlines, Two Recipes

The VirtualSet declaration is not itself a tenant ontology. It belongs to the shared **System
Outline**, loaded for every world together with shared grouping, aggregate, and terminal
carriers. A **World Outline** then instantiates that reusable algebra for one live ontology:
it declares collections, entity fields, typed edges, actions, and attached metadata. The System
and World Outlines are authoritative program text; GCP checks an emitted expression against the
live World Outline.

The LLM prompt also carries two recipe layers. The **Global Recipe** gives shared,
non-authoritative instructions for complete-expression construction, evidence use, repair, and
answer shape. The **World Recipe** records local naming, aggregation-grain, and answer-shape
conventions. Recipes can guide a model toward a semantically suitable legal expression but do
not extend the receiver closure and cannot legalize a field, edge, or action absent from the
World Outline. This distinction prevents prompt guidance from being mistaken for schema or type
authority; §6 describes its use in generation and §8 accounts for it in the evaluation.

## 4.1 The Base Type and Operator Algebra

VirtualSet is a parametric outline declared once and shared across every entity collection in the ontology:

```outline
outline VirtualSet<a> = {
  data:        [a],

  // chain operators — return another VirtualSet (or a grouped/lazy carrier)
  filter:      (a -> Bool)     -> this{ data = data.where(...) },
  map:         <b> (a -> b)    -> VirtualSet<b>,
  order_by:    <k> (a -> k)    -> this,
  order_desc_by: <k> (a -> k)  -> this,
  group_by:    <k> (a -> k)    -> Grouped<k, a>,
  take:        Int             -> this,
  skip:        Int             -> this,

  // terminal operators — return scalars, lists, or entities
  count:       ()              -> Int,
  sum:         (a -> Decimal)  -> Decimal,
  avg:         (a -> Decimal)  -> Decimal,
  min:         (a -> Decimal)  -> Decimal,
  max:         (a -> Decimal)  -> Decimal,
  first:       ()              -> a,
  last:        ()              -> a,
  exists:      ()              -> Bool,
  to_list:     ()              -> [a]
};
```

The declaration is short and exhaustive. The total operator count is small — under two dozen in
the reference implementation (the remaining few, `reduce`/`each`/`distinct`/`aggregate`, are
elided here) — and every operator's signature is visible to any tool that loads the schema.
There is no external operator catalogue that can drift from the declaration: the
Outline-declared schema is authoritative. This is the system-side commitment that delivers
property P1 of the GCP paper's paradigm (schema-bounded operator naming) — see [@dli-paper] §6.2.

Two clarifications about the inventory bear on later sections. First, the reference
implementation provides no `join` operator: cross-entity reach is expressed through
schema-declared edge navigation, which compiles to nested membership subqueries (§5.2). There
is consequently no join-reordering rewrite in §5. Second, `group_by` returns a grouped carrier
(`GroupByValue` on the SQL path, an in-memory grouped value on the streaming path) that defers
execution until a terminal (`count`/`sum`/...) fires on it. It is grouped-lazy rather than a
plain chain-to-`VirtualSet` operator. `materialise` is not a distinct operator; `to_list` is
the list-materialising terminal.

### Entity Inheritance

Every entity type in the Entitir ontology platform [@entitirrepo] is declared as a record extension of VirtualSet that adds (a) the entity's fields and (b) the entity-typed edges declared on it:

```outline
outline Employee = VirtualSet {
  age:            Int,
  status:         String,
  hireDate:       Date,
  assignedLaptop: Laptop      // edge to another entity
};

outline Laptop = VirtualSet {
  model:      String,
  value:      Decimal,
  returnDate: Date?
};
```

Two consequences follow from this inheritance pattern. First, the identifier `employees` (a
top-level `VirtualSet<Employee>` registered in the ontology platform) acquires the full algebra
of VirtualSet automatically: `employees.filter(...)`, `employees.count()`, and
`employees.order_by(e -> e.age)` are all well-typed. The LLM does not need to memorise that
`filter` is a method on `Employee`; it follows from inheritance under OEM [@dli-paper] §3.
Second, entity-specific fields and edges enrich the candidate closure at every chain step:
after `employees.filter(...)`, the receiver still offers `age`, `status`, `hireDate`, and
`assignedLaptop` in addition to inherited collection operators. Preserving this enriched
closure across chain steps is exactly the function of future `this`.

## 4.2 Three Classes of Operator

We group the operators of VirtualSet into three classes that drive the agent loop (§6) and the
SQL compiler (§5).

**Chain operators** (filter, map, order_by, take, skip, and the grouped-lazy group_by) accept a
VirtualSet and produce another VirtualSet (or, for group_by, a grouped carrier). They
accumulate symbolic structure but never trigger I/O. A chain of chain operators is a *typed
expression tree* that the type engine can validate without touching the database.

**Edge-navigation operators** are generated from the relations declared on the entity. For
`Employee` with `assignedLaptop: Laptop`, the runtime synthesises
`assignedLaptop: Employee -> Laptop` (or `Employee -> VirtualSet<Laptop>` for one-to-many
relations, disambiguated by the relation's cardinality annotation). Edge operators continue
the chain, but their distinguishing feature is that they change the receiver entity type. This
is where future `this` becomes essential (§4.4).

**Terminal operators** (count, sum, avg, min, max, first, last, exists, to_list) return scalar,
single-entity, or list types — values that the chain cannot continue to operate on with
VirtualSet operators. Their firing triggers dual-path execution (§5). The transition from a
VirtualSet to its terminal result is the point at which the checked expression tree is handed to
the interpreter, which executes it as either a single SQL statement or a bounded streaming
computation, depending on whether each lambda body lies inside the SQL-translation tiers
(§5.2).

The taxonomy lets the agent loop (§6) know, at every chain step, whether the LLM is committing
the chain to execution. At a chain operator, the loop checks the next-step operator menu and
any entity-specific fields or edges. At a terminal operator, it transitions to execution
(§6.1). At an edge-navigation operator, it refreshes the receiver type and recomputes the
closure on the new entity.

## 4.3 Lazy Semantics

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.9\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  fsixbox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.1cm, minimum height=0.78cm, align=center},
  fsixnote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=3.0cm, minimum height=0.58cm, align=center, font=\scriptsize},
  fsixarr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[fsixbox] (start) at (0,0) {\texttt{employees}\\LazySetValue};
\node[fsixbox, right=0.75cm of start] (f1) {\texttt{.filter(age>=65)}\\accumulate WHERE};
\node[fsixbox, right=0.75cm of f1] (f2) {\texttt{.filter(laptop)}\\accumulate edge predicate};
\node[fsixbox, right=0.75cm of f2] (term) {\texttt{.count()}\\terminal operator};
\node[fsixbox, below=0.85cm of term] (sql) {execute once\\\texttt{SELECT COUNT(*)...}};
\node[fsixnote, below=0.85cm of f1] (n1) {no DB touch};
\node[fsixnote, below=0.85cm of f2] (n2) {no DB touch};
\node[fsixnote, below=0.85cm of start] (n0) {symbolic tree};
\draw[fsixarr] (start) -- (f1);
\draw[fsixarr] (f1) -- (f2);
\draw[fsixarr] (f2) -- (term);
\draw[fsixarr] (term) -- (sql);
\draw[fsixarr] (n0.north) -- (start.south);
\draw[fsixarr] (n1.north) -- (f1.south);
\draw[fsixarr] (n2.north) -- (f2.south);
\end{tikzpicture}}
\caption{Lazy VirtualSet execution. Non-terminal chain operators extend a symbolic
\texttt{QuerySpec}; a terminal operator commits the accumulated chain to one SQL statement
when the chain remains translatable.}
\label{fig:6}
\end{figure}
```

A central engineering commitment of VirtualSet is **lazy evaluation**: chain operators
(`filter`, `map`, `group_by`, etc.) accumulate symbolic structure but do not execute against
the database. Execution is triggered only by a terminal operator. The runtime carries two value
forms reflecting this commitment:

- **`LazySetValue<a>`** — a symbolic VirtualSet expression tree, the in-memory representation of an unexecuted chain. Each chain operator produces a new `LazySetValue` wrapping the old one with an additional operator node.
- **`StreamSetValue<a>`** — a bounded streaming iterator over the chain's runtime evaluation, used when the chain's lambda bodies exceed what the SQL path can express (the stream mode of §5.3).

The lazy commitment matters for three reasons. First, the agent loop can check and repair a
chain without I/O until a terminal operator commits it. Second, the SQL compiler of §5 can
translate the accumulated chain into one set-oriented statement rather than one call per
operator. Third, `LazySetValue` carries enough structure for the interpreter to choose between
the SQL path and the bounded streaming path at terminal time, based on whether each lambda body
falls inside the translation tiers.

The lazy semantics is the engineering anchor for §5's mode-parity evidence: both modes execute
the same `LazySetValue` tree, and parity is checked against that tree rather than against
per-operator side effects.

## 4.4 Interaction with future `this`

The inheritance pattern of §4.1 places `Employee` as a subtype of `VirtualSet<a>`, with
entity-specific fields added by record extension. Naively, `employees.filter(p)` — invoking the
base-class `filter` method — would return a generic `VirtualSet<a>`, erasing the entity
dimension. The next step would have no typed access to `assignedLaptop`, `age`, or any other
`Employee`-specific symbol.

Future `this` prevents this erasure. The `VirtualSet.filter` declaration returns
`this{ data = data.where(...) }`, a `this{...}` extension on the receiver. When `filter` is
invoked on an `Employees` receiver, the result remains an employee collection with
entity-specific fields and edges intact.

The same applies to every chain operator declared with `this{...}` in its return type:
`order_by`, `order_desc_by`, and `take` all return the receiver's concrete type. After
`employees.filter(e -> e.age > 40).order_by(e -> e.hireDate)`, the receiver is still an
employee collection. The closure that the agent loop (§6) computes at the next step therefore
includes `Employee` fields, edges, and actions, not merely the base collection algebra.

The system-side consequence is that `VirtualSet<a>` does not need to anticipate any entity
extension. When a new entity type is declared in the ontology, no change is made to
`VirtualSet<a>`; the new entity inherits the algebra automatically and retains its own
dimension through every chain. This is what lets a live runtime ontology stay receiver-typed as
schemas evolve over deployment lifetimes.

This is the point at which VirtualSet differs from the usual live/dynamic escape hatch. A
runtime ontology can always expose fields as `get("field")`, `dict["field"]`, reflection, or
similar string-keyed access, but then the LLM emits strings whose legality is known only by
convention or by a late lookup. Future `this` keeps the fluent expression itself
receiver-typed: after `employees.filter(e -> e.age > 40)`, the next legal members are still
`Employee` members; after `.assignedLaptop()`, they are `Laptop` members. GCP can therefore
reject a globally existing but receiver-invalid symbol at the exact hop where it appears.

## 4.5 Schema-Attached Metadata

P1 in its minimal form says "every legal operator is named in the schema". In native worlds,
the LLM benefits from a little more: every member declaration can carry semantic metadata
alongside its type. Three classes of metadata are attached to collections, fields, edges, and
actions:

```outline
outline Employees = VirtualSet<Employee> {
  // members
  // (every field / edge / action declared as before)
  // metadata
  __synonyms__:    ["staff", "workers", "personnel", "headcount"],
  __description__: "All persons employed by the organisation",
  __hint__:        "use this collection for any question whose
                    subject is the human side of the business"
};

outline Employee = {
  age: Int {
    __synonyms__:    ["years_of_age"],
    __description__: "Age in full years on today's date",
    __hint__:        "retirement threshold = 65 inclusive in
                      this jurisdiction; NOT 'years of service' —
                      that is `tenure`"
  },
  ...
};
```

The metadata classes serve distinct purposes:

- **`__synonyms__`** — a vocabulary alias list, widening the NL vocabulary the model can match against member names; synonyms never influence type-checking.
- **`__description__`** — a one-line gloss on what the member denotes, accompanying the member in the schema-as-code context (§6.1).
- **`__hint__`** — a domain-grounded convention attached to the member (a boundary rule, a unit, a disambiguation against a similarly-named field).

The metadata is first-class on the type lattice, retrievable by the same call that retrieves the
member's type. It is not part of type validity: synonyms and hints may help the model choose a
member, but GCP still decides legality from the declared receiver type.

Two boundaries on this mechanism matter for the evaluation. First, we assume ontology
declarations are correctly authored — synonyms accurate, hints non-misleading; authoring
discipline is outside this paper's scope (§8.8). Second, the mechanism is a facility for
native worlds. The measured evaluation runs on mechanically lifted worlds that carry no
hand-authored hints (§8.2), so the reported margin is not attributed to curation unavailable to
the SQL baseline.

## 4.6 The Running Example, Layer by Layer

The abstraction assigns each error of §2.2 to the layer that catches it. The invented field
(`e.retirementEligible`) and invented edge (`e.devices`) are rejected by inference against
the declaration — the closure names `age, status, hireDate, assignedLaptop` and nothing else
(§2.3 shows the trace). The cardinality of `assignedLaptop` is declared on the relation, so
the chain's shape follows the schema rather than the model's assumption. What the
declaration alone does not decide — the inclusive retirement boundary — is exactly the class
of knowledge §4.5's metadata exists to carry in native worlds and that the evaluation
supplies symmetrically as benchmark evidence (§8.3). Structure is enforced; semantics are
grounded; the two channels are kept distinct throughout the paper.

The next section develops the dual-mode execution layer — the second half of Contribution C1.


# 5. Dual-Mode Execution: GCP2SQL and GCP2Stream (Contribution C1, Part 2)

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.92\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  fsevenbox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.5cm, minimum height=0.9cm, align=center},
  fsevenwide/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=4.7cm, minimum height=0.9cm, align=center},
  fsevenarr/.style={-{Latex[length=2.2mm]}, thick},
  fsevendash/.style={Latex-Latex, dashed, thick}
]
\node[fsevenwide] (expr) at (0,0) {\textbf{type-clean VirtualSet expression}\\accepted by GCP guard};
\node[fsevenwide, below=0.8cm of expr] (mode) {\textbf{mode decision}\\translate while possible; first non-translatable operator switches to stream};
\node[fsevenbox, below left=0.9cm and 1.25cm of mode] (sql) {\textbf{GCP2SQL}\\single set-oriented SQL\\read majority};
\node[fsevenbox, below right=0.9cm and 1.25cm of mode] (stream) {\textbf{GCP2Stream}\\bounded interpretation\\complex reads + actions};
\node[fsevenwide] (oracle) at ($(sql)!0.5!(stream)+(0,-2.18)$) {\textbf{parity oracle}\\reference semantics vs compiled SQL};
\node[fsevenbox, below=0.75cm of oracle] (result) {\textbf{result}\\or explicit overflow};
\draw[fsevenarr] (expr) -- (mode);
\draw[fsevenarr] (mode.south west) -- node[left, font=\scriptsize] {translatable prefix} (sql.north);
\draw[fsevenarr] (mode.south east) -- node[right, font=\scriptsize] {not fully translatable} (stream.north);
\draw[fsevendash] (sql) -- node[above, font=\scriptsize] {surface parity} (stream);
\draw[fsevenarr] (sql.south) -- (oracle.north west);
\draw[fsevenarr] (stream.south) -- (oracle.north east);
\draw[fsevenarr] (oracle) -- (result);
\end{tikzpicture}}
\caption{Dual-mode execution. GCP2SQL is the economical path for translatable read chains;
GCP2Stream is the bounded interpreter for the complex read tail and for action bodies. The
parity oracle empirically pins the two read implementations over the exercised
operator-composition space.}
\label{fig:7}
\end{figure}
```

This section develops the second half of Contribution C1: the execution layer that realises
a type-clean VirtualSet chain. **GCP2SQL** compiles a chain into a single set-oriented SQL
statement through three translation tiers; **GCP2Stream** interprets a chain in bounded
in-memory execution over world entities. Their agreement is empirical: a **parity oracle**
re-executes compositions on both engines and fails on any divergence over the exercised
operator-composition space. The division of labor is architectural. Reads run in GCP2SQL
wherever the chain translates, because bulk retrieval belongs in the database engine; the
untranslatable tail of complex reads falls back to GCP2Stream; and the write chain (§7) runs in
GCP2Stream by design, because per-entity interpretation is where the bound type guard, effect
hooks, and event emission live. The "fallback" interpreter is therefore the second half of the
architecture, not a limitation.

Together the two modes give every type-clean read chain a bounded execution contract: a chain
that defeats every SQL translation tier either runs in the bounded stream interpreter or fails
explicitly with a structured overflow signal before materialising beyond the safety limit.
This contract is what makes the substrate's rejection guarantee usable: the type checker can
be strict because passing it leads to a result or to a named, repairable failure, not to silent
truncation or an untyped runtime surprise.

## 5.1 The Mode Decision

When the loop (§6) commits a type-clean chain to execution, the interpreter chooses per
operator: as long as every lambda translates through the tiers below, the chain accumulates
a query specification in the lazy SQL carrier and executes as one statement at the terminal
operator; the first operator whose lambda falls outside the translatable tiers transitions
the chain to the stream carrier, which materialises the SQL-translatable prefix DB-side
(bounded; §5.4) and evaluates every subsequent operator in memory. The transition is
one-way — **once streaming, always streaming** — because the stream carrier no longer holds
a query specification to extend.

## 5.2 The Translation Tiers

**L1 — single-operator rewrites.** Predicates of the shape `e -> e.field op literal`
translate to SQL fragments (`e -> e.age >= 65` → `age >= 65`), compositionally over boolean
connectives with precedence-preserving parenthesisation. Arithmetic over fields and
literals translates in predicates and in sort keys (`order_by(e -> e.age * 2)` →
`ORDER BY (age * 2)`). Simple projections become SELECT lists; terminal aggregates become
`COUNT`/`SUM`/`AVG`/`MIN`/`MAX`; `map` lambdas constructing records of translatable
expressions (`map(e -> { name: e.name, annual: e.salary * 12 })`) push down as computed
SELECT columns on a projection-extended carrier that obeys the same one-way discipline.

**L2 — predicate fusion.** Consecutive `filter`s accumulate into one conjunctive `WHERE`,
so a multi-filter chain emits one statement rather than one round-trip per filter. Fusion
is append-and-conjoin, not a relational-algebra rewrite pass: the interpreter does not
reorder or simplify conjuncts, does not commute filters past projections, and emits no SQL
`JOIN` (there is no `join` operator — cross-entity reach is edge navigation). Predicate
ordering, index selection, and subquery flattening are deliberately left to the database
planner: the SQL mode inherits the planner's optimisation instead of re-implementing it.

**L3 — schema-aware edge navigation.** Predicates that traverse the ontology graph
translate through the schema-recorded foreign-key mapping into **nested membership
subqueries**, one level per hop, never a JOIN. The §2 chain compiles to:

```sql
SELECT COUNT(*) FROM (
  SELECT id FROM employee
  WHERE  age >= 65
    AND  assigned_laptop_id IN (SELECT id FROM laptop WHERE return_date IS NULL)
);
```

The edge's declared cardinality selects the subquery shape: a many-to-one forward edge
emits `fk IN (SELECT id FROM target …)`; a one-to-many reverse edge emits a correlated
subquery (`(SELECT COUNT(*) FROM employee WHERE team_id = team.id)`), including filtered
existence and comparison forms (`team.member.filter(λ).exists()`, `.count() op N`), and an
`any(...)` over a reverse edge composes as a correlated `EXISTS` under conjunction and
disjunction. Free-standing collection aggregates in predicates
(`e -> e.salary > employees.avg(s -> s.salary)`) translate to scalar subqueries, with outer
variables substituted into correlated positions. Both shapes avoid the row multiplication
an unguarded join over a one-to-many edge would introduce. The schema-declared foreign-key
mapping is what makes the tier possible: a purely textual SQL generator must ask the model
to spell out each join condition, which is precisely the error surface the typed target
removes.

## 5.3 The Stream Mode

A lambda outside every tier — a user-defined function, a captured host variable, a nested
computation — exits the SQL mode. The stream carrier executes the accumulated
SQL-translatable prefix DB-side, materialises the survivors (bounded), and evaluates the
remaining operators row-by-row in the GCP tree-walking interpreter, which is profile-tuned
for this per-row workload (inline-slot lexical environments, enum-indexed operator
dispatch; 26–34% wall-clock reduction over the untuned interpreter on collection-pipeline
microbenchmarks). Every VirtualSet operator that type inference advertises exists on every
carrier — lazy, stream, and projected — a surface-parity property enforced by the oracle's
regression families, because a member present in the type but absent on one carrier would
convert a type-clean chain into a runtime failure.

## 5.4 Bounded Materialisation and `STREAMING_OVERFLOW`

Every SQL→stream transition materialises through one guarded path. When the chain carries
no explicit row limit, a pre-flight `COUNT` round-trip checks the candidate-set size; if it
exceeds the configured safety limit (default 10,000 rows) the interpreter raises a
structured `STREAMING_OVERFLOW` — carrying the size and the limit, surfaced to the loop as
a repairable signal with a narrowing hint — and materialises nothing. There is no
silent-truncation third state: an earlier formulation truncated at the limit and returned a
plausible-but-wrong aggregate, which is exactly the failure class this paper exists to
eliminate; the guard replaced it, and a regression test pins raise-not-truncate behaviour.
Within budget, the stream mode produces the multiset the chain denotes; beyond budget, it fails
explicitly.

## 5.5 Mode Parity, Stated Exactly

The two modes are intended to implement the same read semantics, and we state the parity claim
at the strength the evidence supports: empirically pinned by the oracle and failure sweep.

**Claim (mode parity).** For type-clean chains within the translatable tiers, GCP2SQL and
GCP2Stream produce identical result multisets, verified by the parity oracle over the
operator-composition space exercised by the evaluation corpora, and confirmed at scale by
the failure sweep of §8-bis R2: across every failure of the closing runs, re-execution with
pushdown disabled produced zero divergences.

Three primitive-semantics divergences between the database engine and the host interpreter
were found by exactly this oracle during development and aligned to SQL semantics:
NULL-excluding aggregates (`AVG`/`SUM`/`MAX` over nullable columns), text-domain extrema
(`MAX` over dates/strings), and NULL propagation in arithmetic. Each is now a pinned parity
regression family. Two divergence classes remain known and open: string ordering under
database collation vs code-point comparison on locale-sensitive data, and three-valued
predicate truthiness on non-boolean predicate expressions; neither is exercised by the
evaluation workloads, and both are excluded from the claim's scope. The companion GCP
report gives a semantic-preservation argument for the translation; no claim in this paper
depends on it — the oracle and the sweep carry the execution claims.

**Claim (mode transparency).** The mode decision is the interpreter's alone. The loop
dispatches a type-clean chain and receives a result or an overflow signal; the model that
generated the chain is blind to the mode. Transparency keeps the substrate decision (is the
chain type-clean?) orthogonal to the execution decision (which engine runs it?) — and it is
what lets the write chain reuse the stream engine with the guarantees of §7 attached,
unchanged.

Mode transparency has a further consequence for the LLM-facing surface. VirtualSet is the
generation IR: the model emits a typed navigation expression, not a dialect SQL string.
GCP2SQL is then a *pluggable lowering* from that IR to a concrete database engine. The
evaluation artifact uses one such plugin (SQLite, matching BIRD's grader); other engines are
reached by swapping the lowering, not by re-authoring the expression language or the exemplars
that teach it. Prompt exemplars — whether recipe guidance, one-shot demos, or few-shot
VirtualSet traces — remain dialect-agnostic because they never encode engine-specific SQL.
This is an architectural consequence of the IR/plugin split, not a multi-dialect accuracy
claim: the measured comparison in §8 stays on a single engine. It is also orthogonal to the
prompt-lever ablations of §8-bis, which ask whether few-shot *gains transfer across BIRD
worlds*, not whether exemplars must be rewritten when the backend dialect changes.

## 5.6 Engineering Notes

**Query volume.** Lazy collection abstractions are routinely criticised for hiding query
volume, so we state ours. The classic N+1 hazard — a per-element correlated statement after
materialisation — is addressed for the common shapes: reverse-edge traversals batch into a
single union/`IN`-subquery statement (a sound-or-bail merge that falls back to per-element
statements rather than risk semantic drift), and reverse-edge `any()` under filters
compiles to `EXISTS` instead of executing per row. Two shapes still execute per-element
round-trips — a forward edge dereferenced inside an untranslatable filter, and nested
aggregates over materialised sets — and every execution records its SQL to a structured
log, so the volume is observable in the artifact rather than hidden.

**Reproducibility.** The interpreter logs every chain's mode, emitted SQL, and result;
the log replays any execution offline against a frozen schema snapshot and ships with the
artifact.

**Footprint.** The dual-mode layer is ≈3,000 lines of Java — the translation tiers plus the
three carriers and their grouping/aggregation helpers — hosted in the ontology runtime; the
Outline parser, the GCP engine, and the Entitir platform are separate, larger components
consumed by it.

The next section develops the loop that drives the model to a type-clean chain in the first
place.


# 6. The AIP Loop

```{=latex}
\begin{figure}[t]
\centering
\resizebox{\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  loopstep/.style={draw, rounded corners=2pt, fill=gray!5, minimum width=3.1cm, minimum height=0.82cm, align=center},
  loopcheck/.style={draw, rounded corners=2pt, fill=gray!5, minimum width=2.4cm, minimum height=0.82cm, align=center},
  loopout/.style={draw, rounded corners=2pt, fill=gray!5, minimum width=2.9cm, minimum height=0.78cm, align=center},
  loopnote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=2.8cm, minimum height=0.62cm, align=center, font=\scriptsize},
  arr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[loopstep] (prompt) at (0,0) {Prompt\\world code + question\\evidence + values};
\node[loopstep, right=0.75cm of prompt] (gen) {Generate\\complete VirtualSet\\expression};
\node[loopcheck, right=0.85cm of gen] (gcp) {GCP\\type check};
\node[loopstep, above=1.05cm of gcp] (repair) {Repair regenerate\\token error + candidates\\$r \le 2$};
\node[loopcheck, right=0.95cm of gcp] (lazy) {lazy\\accept?};
\node[loopstep, below=1.05cm of lazy] (vote) {Draw more samples\\vote by denotation\\$K=3$};
\node[loopstep, right=0.95cm of lazy] (exec) {Execute\\GCP2SQL or\\GCP2Stream};
\node[loopcheck, right=0.95cm of exec] (conf) {confidence\\check};
\node[loopstep, above=1.05cm of conf] (retry) {Seeded retry\\$n=1$};
\node[loopout, right=0.9cm of conf] (ans) {Answer\\or guarded action};
\draw[arr] (prompt) -- (gen);
\draw[arr] (gen) -- (gcp);
\draw[arr] (gcp) -- node[above, font=\scriptsize] {clean} (lazy);
\draw[arr] (gcp.north) -- node[right, font=\scriptsize] {error} (repair.south);
\draw[arr] (repair.west) .. controls +(left:1.2cm) and +(up:1.0cm) .. (gen.north);
\draw[arr] (lazy) -- node[above, font=\scriptsize] {83\%} (exec);
\draw[arr] (lazy.south) -- node[right, font=\scriptsize] {suspicious} (vote.north);
\draw[arr] (vote.east) -- (exec.south);
\draw[arr] (exec) -- (conf);
\draw[arr] (conf) -- node[above, font=\scriptsize] {ok} (ans);
\draw[arr] (conf.north) -- node[right, font=\scriptsize] {low} (retry.south);
\draw[arr] (retry.west) .. controls +(left:1.0cm) and +(up:1.0cm) .. (exec.north);
\node[loopnote, below=0.42cm of prompt] (n1) {zero-shot both arms};
\node[loopnote, below=0.42cm of gcp] (n2) {904 first-shot clean\\41 one repair\\127 two repairs};
\node[loopnote, below=0.42cm of exec] (n3) {one accepted candidate\\is executed};
\end{tikzpicture}}
\caption{The shipped LLM-facing generation loop. The control flow is deliberately simple:
the substrate supplies the guard, bounded repair handles type failures, and lazy voting is
used only when the first result is suspicious. The measured repair counts are from the
deepseek-chat machinery audit on the 1,072-question evaluation split.}
\label{fig:8}
\end{figure}
```

This section describes the LLM-facing loop that turns a natural-language question into an
executed, type-clean VirtualSet expression. The loop is not the contribution; the substrate
makes the loop meaningful. Because GCP can reject an expression before execution and §5 gives
type-clean reads a result-or-overflow contract, the loop can remain simple: context, one-shot
generation, GCP check and repair, execution, lazy voting, and confidence.

## 6.1 The loop

**Context.** The model receives a deliberately layered prompt: (1) the shared **System
Outline**, declaring the VirtualSet chain/grouping/aggregate/terminal algebra and shared type
rules; (2) the shared **Global Recipe**, non-authoritative guidance for complete-expression
form, evidence use, answer shape, repair discipline, and terminal selection; (3) the live
**World Outline**, declaring one world's collections, fields, typed edges, actions, glossary
metadata, and value samples where supplied; and (4) the **World Recipe**, non-authoritative
per-world guidance for local naming, aggregation-grain, and answer-shape conventions. The
request then adds the question, evidence, and value dictionary. GCP checks the complete
expression against the live World Outline. Recipes may help select a semantically appropriate
legal expression, but cannot make an invented field, edge, receiver, or action legal. Schema
linking is therefore an ordinary act of reading a program, and the same outline text the model
reads is the text the type checker enforces.

**One-shot generation.** The model writes the complete expression in one round. There is no
per-operator interaction in this operating point; §6.2 measures when per-step scaffolding
matters and when it does not.

**GCP check and bounded repair.** GCP infers the whole expression against the live world. Any
error-severity finding — a hallucinated field or edge, or a misapplied operator — triggers
regeneration seeded with token-anchored findings. For member-access failures, the message names
the offending lexeme and carries the receiver's legal-member closure, so the repair prompt
contains both the mistake and the alternatives. The budget is r = 2 regenerations. Inference
findings trigger regeneration; they do not suppress execution of a type-clean read. Measured on
the 1,072 held-out questions (§8-bis R3), 84.3% produce a type-clean, executable expression on
the first generation, and nearly all of the remainder surface one within the two-round budget.

**Execution.** The type-clean expression executes once — GCP2SQL for the compilable majority,
GCP2Stream for the complex tail (§5) — producing a scalar, list, entity result, or explicit
overflow.

**Lazy voting and confidence.** A first pass whose outcome is suspicious — empty, errored,
type-rejected, or repaired — triggers up to two further independent samples (K = 3); agreement
of two executed result denotations accepts. Voting is on results, never on text: rejections and
errors cannot "agree", so two failures cannot vote a failure into an answer. Finally, a
result-blind verifier re-derives the required query from the question and compares it to the
emitted expression item by item. It gates one seeded retry (n = 1) and surfaces confidence to
the caller. The verifier is blind to the executed result because a plausible-looking number is
the silent-wrong-number trap of §2.

Two asymmetries shaped these budgets. First, detection and repair are different problems: an
inference error is an objective, token-specific slip the model usually corrects from the
message, but a semantic diagnosis often reflects a knowledge gap in the generator. The loop
therefore spends retries on inference errors and uses semantic verification for confidence.
Second, the semantic verdict must not suppress execution: a type-clean read proceeds to the
execution stage, and the verdict drives only confidence and the seeded retry.

## 6.2 Construction modes: what the scaffold is for

The loop above is the *one-shot* operating point. The substrate also supports an
*incremental* mode in which the model extends the chain one operator at a time and, after
each step, receives the receiver's `can_chain` closure — the set of members and operators
legal on the *current* receiver type. The closure is receiver-level, not global: after
`employees.filter(...).computer().first()` the legal members are `Computer`'s, so a field
that exists elsewhere in the schema is rejected *here*. (On single-hop field validity a
flat-schema guard performs identically; the receiver-level distinction bites only on
multi-hop, receiver-changing navigation, and we are explicit that this — not single-hop
hallucination — is where typed navigation separates from global-vocabulary guards.)

Which mode a model needs is a capability question, and we measured it as a 2×2 over
generator strength × construction mode (27 held-out questions across nine query categories,
25 well-posed, EX@1; single runs, so accuracy differences within ~±12 points are noise):

| | incremental (per-step closure) | one-shot |
|---|:---:|:---:|
| deepseek-chat (mid-tier) | 88% · 367 s | 84% · 297 s |
| deepseek-reasoner (strong) | 96% · 786 s | 92% · 399 s |

Three findings are robust. First, the dominant lever is substrate genericity, not construction
mode: on a pre-fix engine the same protocol scored 72%; after false rejections were eliminated,
every cell sits in a tight 84–96% band. The precondition for one-shot construction is a type
checker that does not wrongly reject correct expressions, established by an LLM-free sweep with
zero inference false rejections across 6,004 canonical expressions over all 166 evaluation
schemas. Second, for capable generators the mode is accuracy-neutral but latency-decisive:
one-shot roughly halves wall-clock by replacing per-operator round trips with one call. Third,
the scaffold has a capability floor: a genuinely weak generator scores 8% in one-shot mode
with the full schema in front of it. The same substrate therefore supports both regimes behind
one switch.

## 6.3 What is deliberately not in the loop

The loop makes no claim to orchestration novelty, and two richer designs we prototyped are not
part of the evaluated system. A six-phase interactive protocol remains a target design; its
load-bearing primitive — receiver-level closure rejection — is already present in the shipped
loop. A finer type-error taxonomy is also future engineering: the engine today emits one
member-access code whose payload, offending lexeme plus receiver closure, already carries what
repair needs. We state both as directions rather than claims; every measured number in §8 is
produced by the loop of §6.1.

The next section turns to the write chain: what happens when the same expression language
carries an action instead of a question.


# 7. The Write Chain: Guarded Actions, the Simulated World, and Event-Gated Deployment

Sections 4–6 developed the read chain: a question becomes a typed VirtualSet expression, GCP
admits or rejects it, and the execution layer returns a result or explicit overflow. This
section develops what makes the typed target necessary rather than merely better: the same
expression language carries **decisions**, and decisions cannot be made safe by any
after-the-fact mechanism.

## 7.1 Actions are expressions, and they are guarded before they run

An action is declared on an entity outline like any other member — `initiate_recovery`,
`activate_employee`, `update` — and invoked at the end of a chain:

```outline
employees.filter(e -> e.age >= 65)
         .filter(e -> e.assignedLaptop().returnDate == null)
         .initiate_recovery()
```

The action's *body* is Outline code. Before it executes, the body is inferred by GCP with the
receiver bound to its declared entity type (`forkedInferWithBinding(body, varName,
entityType)`). A body that touches a non-existent field, hops a non-existent relation, chains
past a terminal operator, or is invoked on the wrong receiver type is rejected **before any
mutation occurs**, with the same receiver-specific feedback used by the read chain.

**Guard sanity corpus (ExperimentD).** On an HR-onboarding-style world (six entity types, four
declared actions plus generic `update`), a corpus of 30 action bodies — 20 hallucinated across
four classes (FIELD, RELATION, CHAIN, RECEIVER; five each) and 10 legitimate bodies drawn from
real onboarding flows — yields TP=20 / FN=0 / FP=0 / TN=10 at 2.4 s mean (2.2 s median) per
check, excluding LLM round trips. We report this at its actual scale: a controlled sanity check
of the guard plus a deployed architectural pattern, not a benchmark-scale action result.

**Corpus construction.** The 20 hallucinated bodies were authored by us, systematically —
five per class of the taxonomy, each instantiating that class's minimal error against the
world's real schema (a field absent on the entity; a hop to a field absent on the target
entity; an operator chained past a terminal; an action invoked on an entity that does not
declare it) — rather than sampled from a model. The 10 legitimate bodies are the production
onboarding actions of the world the corpus is built on (`employee.update({status =
"active"})`, `salaryRecords.create({employee_id = employee.id, ...})`, and their siblings),
so they exercise the same entities, edges, and action surface as the negatives. Two scope
limits follow and are owned: author-constructed negatives measure the guard against the
*taxonomy*, not against the distribution of hallucinations a model would emit in the wild;
and the legitimate set is production-realistic rather than adversarially near-miss, so the
zero-false-positive result describes the guard's precision only on that regime. The check
itself is deterministic — no LLM in the loop — and its 2.4 s is dominated by binding
isolation: each body is inferred in a fork of the world's full schema state
(`forkedInferWithBinding`) so that the temporary receiver binding cannot leak, and the fork
copies scale with world schema size. The read chain's non-forked incremental path runs the
same inference in ~70 ms; the forked path is the price of isolation, paid once per action
registration or edit, where seconds are acceptable.

## 7.2 Why execution-grading cannot exist for writes — and what replaces it

Every text-to-SQL benchmark, including the one this paper uses, grades by executing the query
and comparing result sets. This works because reads are idempotent: a wrong answer costs
nothing to produce. A write breaks the method twice over. Executing a candidate `UPDATE` to see
what it does is the harm, not a measurement of it; and a wrong write's "result" is a mutated
world, not a comparable value. Grading writes by execution is unavailable on live data.

The consequence is an asymmetry that the architecture must absorb: reads may be checked after
execution, but writes must be guarded before execution. VirtualSet supplies three guards, in
order:

1. **Pre-execution type guarding** (§7.1): hallucinated bodies never run, even in simulation.
2. **The simulated-world boundary**: the action executes in GCP2Stream against the *ontology
   world* — per-entity, inside the world's repository. The mutation is real in the world and
   nowhere else. The LLM's causal reach ends here.
3. **Event-gated actualization**: every world mutation publishes a typed change event
   (`EntitirEvent`, emitted by the entity runtime on CREATE/UPDATE). External listeners
   subscribe (`BusinessListener`; declarative `IntegrationRule`s fire on specific entity
   events) and decide whether the *real world* — the HR system, the procurement pipeline, the
   email gateway — executes the simulated decision. The listener may be a policy engine, a
   human approval queue, or a downstream service; from the world's perspective they are all
   the same thing: a gate the LLM cannot reach around.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.92\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  fninebox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.8cm, minimum height=0.95cm, align=center},
  fninenote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=3.1cm, minimum height=0.6cm, align=center, font=\scriptsize},
  fninearr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[fninebox] (instr) at (0,0) {\textbf{instruction}\\``initiate recovery''};
\node[fninebox, right=0.85cm of instr] (guard) {\textbf{1. type guard}\\action body checked\\before execution};
\node[fninebox, right=0.85cm of guard] (world) {\textbf{2. simulated world}\\GCP2Stream per entity\\world mutation only};
\node[fninebox, right=0.85cm of world] (gate) {\textbf{3. actualization gate}\\external listener\\approve / veto};
\node[fninebox, right=1.3cm of gate] (real) {\textbf{real world}\\executes only\\after approval};
\node[fninenote, below=0.48cm of guard] (n1) {20/20 hallucinated\\bodies intercepted};
\node[fninenote, below=0.48cm of world] (n2) {LLM causal reach\\ends in simulation};
\node[fninenote, below=0.48cm of gate] (n3) {EntitirEvent\\policy / human / service};
\node[fninenote, below=1.5cm of gate] (veto) {veto:\\no external effect};
\node[font=\scriptsize] at ($(guard.east)!0.5!(world.west)+(0,0.30)$) {clean};
\node[font=\scriptsize] at ($(world.east)!0.5!(gate.west)+(0,0.30)$) {event};
\node[font=\scriptsize] at ($(gate.east)!0.5!(real.west)+(0,0.30)$) {approve};
\draw[fninearr] (instr) -- (guard);
\draw[fninearr] (guard) -- (world);
\draw[fninearr] (world) -- (gate);
\draw[fninearr] (gate) -- (real);
\end{tikzpicture}}
\caption{The guarded write chain. Action bodies use the same type-checked expression language
as reads, execute first in the simulated world through the stream runtime, and reach external
systems only through an event-gated listener.}
\label{fig:9}
\end{figure}
```

The division of labor mirrors the execution modes of §5: reads run in GCP2SQL because
set-oriented SQL is the right engine for bulk retrieval; actions run in GCP2Stream by design,
because per-entity interpretation is where the bound type guard, effect hooks, and event
emission live. Compiling writes to bulk SQL would discard precisely the guarantees that make
them safe. The stream engine that §5 presented as the read chain's complexity fallback is the
write chain's primary engine.

## 7.3 Deployment case study: the platform the loop runs on

The architecture of §7.1–7.2 is the shipped shape of the Entitir platform in its production
configuration. We describe the deployment qualitatively: the claims of this section are
architectural, not quantitative.

The platform runs as a host ("Ones") with an app protocol (AIPP) under which capability
modules register manifests: **world-entitir** (the ontology world app hosting entity worlds
and the VirtualSet interface), **memory-one** (agent memory), and **decision-reactor** — the
deployed embodiment of the §7.2 listener: a separate service, with its own database, that
consumes world-change events and carries decisions toward real-world execution. Worlds are
provisioned per organization (instance-per-enterprise), each with its own entity schemas,
data, and hint configuration; the same VirtualSet interface serves every world. Storage is
standard relational infrastructure (PostgreSQL in production; SQLite in the evaluation
harness), reached through a shared atomic data-operations layer.

Two properties of the deployment matter to the paper's argument. First, **the evaluation
system and the production system are the same system**: the BIRD worlds of §8-bis are built
by the same schema/loader/runtime path that provisions enterprise worlds — the benchmark
exercises production code, not a research fork. Second, **the boundary is real**: in
production, nothing an LLM emits reaches an external system except through the event path
and its listeners. The guarantees argued abstractly in §7.2 are load-bearing wiring, not
aspiration.

## 7.4 What the write chain does and does not claim

**Claimed**: pre-execution interception at the measured scale (30-body sanity corpus, four
hallucination classes, TP=20/FN=0/FP=0/TN=10); the simulated-world and event-gate architecture
as deployed, with evaluation-identical code. **Not claimed**: an action benchmark; end-to-end
decision accuracy; listener-policy quality (the gate's *decision* is outside the system's
scope by design); or generalization of the interception rate beyond the corpus's classes.

## 7.5 Design directions retained from earlier drafts (not contributions)

Two deployment-layer mechanisms from earlier drafts remain on the roadmap and are explicitly
*not* contributions of this paper (cf. §1.3): a **contrastive exemplar library** accumulating
corrective quadruples over the deployment lifetime (our few-shot ablation in §8-bis R4 —
one clear win in four databases, format-sensitivity, dilution elsewhere — is the empirical
caution that shaped its design), and a **heterogeneous-model judge** for post-execution
intent verification (the shipped loop already carries a same-model clean-session confidence
check, described in §6; the heterogeneous-vendor upgrade and PASS/REVIEW/RETRY routing await
a model regime where verification, not construction, is the binding constraint — our
binary-verify experiments found it is not, at current model strength).


# 8. Evaluation

The evaluation answers one question under a controlled system comparison: **with the construct
model, natural-language question, BIRD evidence, value dictionary, zero-shot condition,
timeout/concurrency envelope, and execution grader held constant, does the VirtualSet target
system outperform direct SQL generation?** The compared systems differ in the LLM-facing target
and in the machinery that target enables. VirtualSet emits a typed expression against a lifted
ontology world and can use GCP repair, lazy voting, and confidence retry; the baseline emits a
single SQLite statement against a textual schema. Glossary metadata and convention recipes are
also disclosed as system affordances of the VirtualSet arm. This is a system comparison, and
the asymmetries are audited below rather than hidden. The write chain is evaluated separately
(§7): actions cannot be graded by executing them, which is precisely why their guarantees act
before execution.

This section reports the design **as executed**. The evaluation was pre-registered in an
earlier, broader form; §8.6 records the deviation, and the full pre-registration is preserved
verbatim in supplementary material S1. The empirical claims themselves are reported in
§8-bis; no result outside §8-bis is used as a competing headline.

## 8.1 Benchmark and arms

**Benchmark.** BIRD dev [@li-bird-2023]: 1,534 questions over 11 relational databases, each
question paired with an external-knowledge *evidence* string. BIRD is deliberately chosen as
an **adversarial proxy**: it is SQL's home turf — relational schemas, SQL-shaped questions,
gold SQL — and it is harder than its predecessors (dirty data, mis-declared schemas,
evidence-dependent semantics). If the typed world wins here, where every structural
convention favors the incumbent target, the comparison cannot be attributed to a benchmark
chosen to flatter the system.

**Arms.** The *substrate arm* generates a VirtualSet expression over the lifted world (§8.2);
the expression is GCP-type-checked, repaired on type error within a fixed budget, executed by
GCP2SQL (with the GCP2Stream fallback for the non-compilable tail), and its result graded.
The *direct-SQL arm* generates a SQLite statement from a textual `CREATE TABLE` schema; the
statement is executed against the same database and its result graded by the identical
pipeline. Both arms share the construct model, the per-question evidence string, a
per-column distinct-value dictionary (identical 50-value cap on both sides), the zero-shot
condition, the concurrency and timeout envelope, and the grader. The substrate arm additionally
receives the lifted world's schema-as-code representation, BIRD's official column glossaries,
and frozen convention recipes (§8.2); the SQL arm receives the textual `CREATE TABLE` schema.
Grading is execution accuracy (EX@1): denotation comparison of the returned result multiset
against the gold SQL's result.

**One concrete BIRD case.** To make the target-system difference visible, consider
`student_club` q1451 ("Among the members who incurred expenses in more than one event, who
paid the most amount?"). In the run log, the direct-SQL arm generated:

```sql
SELECT m.first_name, m.last_name, SUM(e.cost) AS total_spent
FROM member m
JOIN expense e ON m.member_id = e.link_to_member
JOIN budget b ON e.link_to_budget = b.budget_id
WHERE m.member_id IN (
    SELECT e2.link_to_member
    FROM expense e2
    JOIN budget b2 ON e2.link_to_budget = b2.budget_id
    GROUP BY e2.link_to_member
    HAVING COUNT(DISTINCT b2.link_to_event) > 1
)
GROUP BY m.member_id
ORDER BY total_spent DESC
LIMIT 1
```

The SQL target forces the model to synthesize the join graph, nested grouping condition,
aggregation grain, ordering key, and projection shape in one string. The substrate arm
generated the navigation-level intent instead:

```text
members
  .filter(m -> m.expenses().map(e -> e.budget().event().event_id)
                         .distinct().count() > 1)
  .order_desc_by(m -> m.expenses().sum(e -> e.cost))
  .take(1)
  .map(m -> ["member_id": m.member_id,
             "first_name": m.first_name,
             "last_name": m.last_name])
  .to_list()
```

The type checker validates each receiver transition (`Member → Expense → Budget → Event`)
before execution. This case takes the stream path because the expression contains nested
per-member aggregation; the captured evaluation emits a bounded sequence of SQL probes
rather than asking the LLM to write the whole relational program. The trace has the following
shape: materialize members, follow each member's `expense` edge, compute the distinct event
count through `budget`, then rank candidates by total spending.

```sql
SELECT * FROM member  /* materialize */

SELECT * FROM expense
WHERE link_to_member = ?  /* edge: Member.expenses */

SELECT COUNT(*) FROM (
  SELECT DISTINCT (
    SELECT b.link_to_event
    FROM budget b
    WHERE b.budget_id = expense.link_to_budget)
  FROM expense
  WHERE link_to_member = ?
)

-- repeated under the stream interpreter for candidate members, then:
SELECT SUM(cost) FROM expense
WHERE link_to_member = 'rec4BLdZHS2Blfp4v'
```

This run returns `Sacha Harrison` with member id `rec4BLdZHS2Blfp4v`. The point is not that
VirtualSet always lowers to shorter SQL; it is that the LLM writes a typed, checkable
navigation program while the substrate chooses the execution strategy — single SQL where the
chain is translatable, stream interpretation where per-entity semantics are clearer.

**Reference environment.** All executions ran on a single Apple M2 machine (8 cores, 8 GB);
databases are local SQLite; construct-model calls are remote API calls to DeepSeek, so
latency figures reflect provider round-trips, not local compute.

## 8.2 The relational→world lift, and exactly what the worlds contain

BIRD schemas are lifted **mechanically** into typed ontology worlds: primary keys are pinned
to source values, declared foreign keys become typed edges (with value remap for
non-PK-target FKs), undeclared-but-conventional FKs are inferred (`<table>`, `<table>_id`
naming), multi-FK columns keep their raw names so a many-FK table remains navigable, and raw
`_ref` fields preserve SQL's ability to filter dangling keys. The lift is
evaluation-enabling in its own right: several BIRD databases mis-declare their schemas
(european_football_2's `Match.country_id`/`league_id` are real FKs absent from
`dev_tables.json`), and without recovery whole question classes are unanswerable.

Because curated metadata could confound a narrow target-language reading, we state
exhaustively what the lifted worlds contain beyond mechanical structure. (i) A per-column
**glossary** built from BIRD's own `database_description` CSVs — benchmark-provided metadata,
not authored by us. This is the one grounding input the original SQL arm's prompt did not
carry (it receives schema, value dictionary, and evidence); we disclose the asymmetry rather
than hide it, and therefore do not describe the experiment as isolating the generation target
from all other affordances. BIRD's official baselines conventionally consume the same CSVs, so
the glossary is benchmark-native rather than hand-authored by us. We therefore also run a
glossary-matched SQL audit (§8.5) and use that glossary-on comparison, with SQL-side repair
and voting in the final arm, when answering the metadata/machinery-symmetry objection.
(ii) A per-world **convention recipe** (answer-shape rules such as "project the asked
columns"), the only hand-authored content in the pipeline — disclosed and ablated to noise
in §8-bis R4. (iii) An auto-extracted **value dictionary**, symmetric with the SQL arm's.
The §4.5 curation mechanism (`__hint__`/`__synonyms__`) is **not used**: no lifted world
carries a hand-written hint. The margin is therefore earned without the curation machinery
that §4.5 makes available to native worlds.

## 8.3 Protocol: split, frozen configuration, grading tiers

**Split.** The 1,534 questions are partitioned into a 462-question development/tuning slice
and a **1,072-question evaluation split**. Every final-configuration decision — prompt
composition, recipe content, voting policy, repair budget, the few-shot exclusion — was made
on the tuning slice and frozen before the reported runs; evaluation-split questions never
contributed an exemplar, a recipe rule, or a prompt change. (§8.4 discloses the two
qualifications this statement needs.)

**Frozen configuration, both arms.** Both arms are **zero-shot**: no few-shot exemplars are
active in the reported runs. The condition matrix separates what is held constant from what is
part of the compared systems:

| condition | substrate arm | direct-SQL arm |
|---|---|---|
| Same: construct model | deepseek-reasoner for the claim of record; deepseek-chat as the earlier checkpoint | same model as substrate in each pair |
| Same: natural-language input | BIRD question + external-knowledge evidence | same BIRD question + same evidence |
| Same: few-shot exemplars | off | off |
| Same: value grounding | auto-extracted per-column value dictionary, 50-value cap | same value dictionary, same cap |
| Same: official glossary source | BIRD `database_description` metadata lifted into the world outline | same BIRD `database_description` metadata rendered as SQL-native `table.column` descriptions |
| Same: grading/envelope | EX@1 execution grader, same timeout/concurrency envelope | same grader and envelope |
| Different: schema/metadata | schema-as-code world outline plus frozen convention recipe | textual `CREATE TABLE` schema; no repair-specific type metadata |
| Different: generation machinery | one-shot generation, GCP type-check, r = 2 repair, K = 3 lazy voting, n = 1 confidence retry | K = 3 SQL generation, r = 2 repair from SQLite execution feedback, denotation voting; no pre-execution type checker |

The asymmetries in schema/metadata and machinery are deliberate properties of the executed
systems and are confronted directly in §8.5 and §8-bis R1.

**Grading tiers.** Both arms are scored under mechanical gold-defect accounting carried over
from the Spider campaign that motivated it (§8.7). **STRICT** counts every question against
gold as-is and is the headline, common-denominator metric. **WELL-POSED** removes questions
whose gold a DB-decidable classifier proves defective; it is reported only as a diagnostic
tier to separate system error from benchmark error. For the final BIRD reasoner audit, the
defect classifier is applied once per benchmark item, before arm outcomes are considered, so
the WELL-POSED denominator is shared by VirtualSet and SQL. WELL-POSED is still not used for
paired statistical comparison; McNemar's exact test is computed on the STRICT paired
per-question outcomes.

## 8.4 Development history and freeze discipline

Honest accounting of what was tuned on what requires disclosing two facts.

*First, the evaluation split is held out with respect to the final configuration, not virgin
to the project.* Before the campaign of record, a development campaign (per-case ledger,
self-consistency experiments, engine-soundness search; full record in supplementary S2) had
executed overlapping portions of BIRD dev — including questions that later fell in the
evaluation split — under superseded configurations. Its durable products are generic:
engine soundness fixes (each regression-gated and none question-specific), the mechanical
gold-defect classifier family, and the convention recipes (ablated to noise, §8-bis R4). No
per-question artifact — exemplar, rule, or fix keyed to a specific question — survives from
those runs into the final system. A differential oracle
(re-evaluating every failure with SQL pushdown disabled, in-memory semantics as reference)
reported zero pushdown/in-memory divergences at the end of that campaign, which is what
justified freezing the engine.

*Second, three engine fixes landed during the chat-pair evaluation campaign itself*, each
diagnosed from evaluation-split failure triage: a harness scheduling-starvation defect that forfeited
end-of-run questions, FK-edge inference for undeclared conventional FKs, and a guard against
a multi-FK column-name collision that corrupted one world's edge navigation. All three are
generic substrate/lift repairs (none references a question), and the three affected databases were
re-run whole: the chat evaluation-split total moved from 696/1072 (first pass, +35 questions,
p = 0.026) to 711/1072 (+50, p = 9.6×10⁻⁴), with one rerun adopted although it scored
*lower*. We disclose the fold-in rather than bury it. The claim-of-record VirtualSet run
(§8-bis R1) is the cleaner deepseek-reasoner run: **724/1072**, run once after all fixes, with
no post-run modification of any kind. The paper-facing SQL comparison is the corrected
glossary-matched SQL audit with repair/voting (**681/1072**), because it exposes the same
official BIRD glossary source to the SQL prompt and gives SQL the machinery available without a
type substrate. The final SQL machinery run covers the full 1,072-question split with K = 3
voting and r = 2 execution-feedback repair. The chat pair remains as an earlier checkpoint and
machinery audit.

## 8.5 Baseline symmetry

The substrate arm carries machinery the SQL arm does not: a pre-execution type-check with
bounded repair, and lazy result voting. It also carries benchmark-provided column glossaries
inside the lifted schema representation and frozen convention recipes. We therefore report the
main system comparison against direct SQL and also run a glossary-matched SQL audit with
SQL-side repair/voting, so the metadata/machinery-symmetry question is answered using a
glossary-on, machinery-on SQL prompt rather than a glossary-free single-shot one.

The *why* is that pre-execution repairability is a property of the target, not a bolt-on:
a typed expression yields a structured, token-anchored error **before** any execution — a
signal that free-form SQL text does not possess (its first error signal is the database's,
after execution). Comparing "typed target with the loop its type system enables" against
"untyped target as-is" is comparing the two targets as deployed systems, which is the paper's
claim. It is, however, not the same as claiming the *model* constructs better expressions per
attempt, nor that metadata exposure is identical. We therefore make the asymmetry audit
explicit in §8-bis R1: the clean-first-shot subset isolates questions where both arms spend
one construct-model call in the instrumented chat checkpoint; the SQL-invalid count
upper-bounds what an execution-error retry could recover; and the repair/voting tail is
reported separately rather than folded into an unexplained aggregate. For metadata/machinery
symmetry, the corrected glossary-matched SQL audit gives the SQL prompt the same official BIRD
`database_description` source, rendered as compact SQL-native `table.column` descriptions, and
adds the SQL-side machinery available without a type substrate: K = 3 generation, r = 2 repair
from SQLite execution feedback, and denotation voting. It reaches **681/1072 (63.5%)**, while
the glossary-on VirtualSet run remains **724/1072 (67.5%)**. Thus the paper-facing audit is
**glossary-on vs glossary-on and machinery-on vs machinery-on**; the remaining difference is
the target's error signal, since VirtualSet repairs from pre-execution typed diagnostics while
SQL repairs only from post-execution database feedback.

## 8.6 Deviation from the pre-registered design

The pre-registered design (supplementary S1) specified Spider + KQA Pro as headline corpora,
a three-vendor model matrix, nine baselines including TypeChat and a typed-codegen client,
a developer study, and two discriminating experiments (receiver-level guarding on multi-hop
trap queries; live-schema consistency under ontology evolution). What was executed is
narrower: BIRD as the single headline benchmark, a two-model DeepSeek pair, and direct SQL
as the single baseline. BIRD replaced Spider as headline deliberately — it is harder,
evidence-dependent, and the current de-facto standard, and our Spider campaign found it
saturated (§8.7) — but the substitution, the dropped baselines, and the unexecuted
discriminating experiments are deviations, not refinements, and we record them as such. The
two unexecuted experiments defend the *idea* (receiver-level vs global-membership guarding;
live schema vs build-time snapshot) rather than the measured claim, and remain future work.

## 8.7 Robustness corpus: Spider

Before BIRD, the full Spider dev set [@yu-spider-2018] (1,034 questions) was run under the
same paired protocol with deepseek-reasoner on both arms. The result is not the headline
because Spider is now saturated — the same model's raw SQL reaches 80.7% under the official
evaluator — but it is an important external-validity check: the direction and size of the
effect are consistent with BIRD on a different benchmark family.

| Spider dev, deepseek-reasoner | VirtualSet | direct SQL | margin |
|---|---:|---:|---:|
| STRICT | 840/1034 (81.2%) | 792/1034 (76.6%) | +48 (+4.6 pt) |
| WELL-POSED | 840/930 (90.3%) | 792/930 (85.2%) | +5.2 pt |
| ADJUSTED | 840/900 (93.3%) | 792/900 (88.0%) | +5.3 pt |

On the ADJUSTED 900-question clean set, the paired direction is 59 VirtualSet-only wins
versus 11 SQL-only wins.

The Spider campaign also produced two methodological assets used by the BIRD evaluation.
First, a gold-defect census found 104/1,034 Spider golds (10.1%) mechanically provable as
defective, concentrated in one corrupted database. The WELL-POSED row above removes those 104
clear defects; ADJUSTED additionally removes 30 detector ambiguities, yielding the 900-question
clean set. This motivated the STRICT/WELL-POSED/ADJUSTED tiering of §8.3. Second, the campaign
was an adversarial engine-soundness search. Its
endpoint — no surviving miscompilation in any batch residual — is the substrate property that
BIRD later confirmed at scale (§8-bis R2).

## 8.8 Threats to validity

**Baseline machinery asymmetry.** The strongest threat, addressed by disclosure and
decomposition (§8.5, §8-bis R1-bis) rather than by a symmetric rerun; self-consistency is known
to lift SQL generation too, so the voting component in particular must be read against the
clean-first-shot margin.

**Single benchmark family, single model vendor.** BIRD is one benchmark; both construct
models are DeepSeek models. The margin appears in both checkpoints (§8-bis R1/R1-bis), which
kills a per-checkpoint artifact but not a vendor-level one; Spider (different distribution,
same direction, §8.7) is the second corpus. A cross-vendor replication remains open.

**Development-history contact.** Parts of the evaluation split were executed under
superseded configurations during development (§8.4); the mitigations are the generic-only
survival rule, the recipe ablation, and the untouched replication run.

**Gold quality.** BIRD gold contains defects; the tiers handle them symmetrically and
mechanically, and the margin is stable across tiers (§8-bis R6).

**Lift correctness.** An unfaithful lift would corrupt the substrate arm's data. The lift is
mechanical and published; a 200-question stratified faithfulness audit across all 11
databases found row-level parity, and every engine suspect in the failure sweep was probed
against database ground truth (§8-bis R2).

**Run-to-run variance.** Generation is stochastic; repeated identical-configuration runs on
the tuning slice put per-database variation at ±3–4 questions, the band used to interpret
per-database margins (§8-bis R1).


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


# 9. Related Work

VirtualSet sits at the intersection of five traditions: NL-to-SQL generation, type-guarded
LLM emission, semantic layers over relational data, fluent typed collection APIs, and ontology
platforms with action layers. The substrate-level comparison against general-purpose type
systems lives in the companion GCP report [@dli-paper] and is not duplicated here.

## 9.1 NL-to-SQL

The classic line treats the task as translation: Seq2SQL [@zhong-seq2sql] and SQLNet
[@xu-sqlnet] with grammar-aware decoding, PICARD [@scholak-picard-2021] with token-level
parsing-lookahead constrained decoding, DIN-SQL [@pourreza-2023-dinsql] with decomposed
prompting, and MAC-SQL [@wang-mac-sql] with a multi-agent refiner. Recent systems such as
DAIL-SQL [@gao-dailsql-2024], CHESS [@talaei-chess-2024], and XiYan-SQL
[@gao-xiyansql-2024] add stronger schema representation, retrieval, revision, ensembling, and
candidate selection for BIRD-scale schemas.

Two techniques from this line matter methodologically here. Self-consistency — sampling
several candidates and voting on execution results [@wang-selfconsistency-2022] — is known to
lift SQL accuracy, which is why our protocol discloses the voting asymmetry between arms and
decomposes the margin on clean-first-shot questions (§8.5, §8-bis R1). Test-suite execution
accuracy [@zhong-testsuite-2020] attacks gold fragility by grading on distilled database
variants; our tiered gold-defect accounting (§8.3) attacks the same problem from the opposite
side, mechanically excluding DB-decidable defective golds from diagnostic tiers.

Against this entire line the present paper is orthogonal by construction: we do not propose
a better SQL generator, we manipulate the *target*. Every pipeline above still emits SQL
text whose first error signal arrives from the database after execution; our claim is about
what becomes possible — pre-execution rejection, token-anchored repair, and a guarded write
chain — when the target is a typed expression over a live world. The pipeline machinery
(retrieval, pruning, ensembling) is complementary and could drive a VirtualSet generator as
well as it drives a SQL one.

## 9.2 Type-Guarded Emission and Typed-Codegen Peers

TypeChat [@microsoft-typechat] validates LLM-emitted JSON against TypeScript definitions
and repairs on mismatch — closest in spirit, different in target (a document, not a
navigation over a live world), feedback (schema mismatch vs token-anchored errors with the
receiver's legal members), and reach (validation stops at the document boundary; our guard
extends through edges and action bodies). LMQL [@beurerkellner-2023-lmql] and Outlines
[@willard-2023] constrain decoding token-by-token against a precomputable grammar; an
ontology target is not grammar-bounded in that sense, because the legal vocabulary at each
step is a runtime projection on the current receiver type (§2.4). Synchromesh
[@poesia-synchromesh] adds retrieval to constrained decoding, at the same token granularity.

The strongest peer is the **typed-codegen fluent client** — a schema-generated GraphQL client
or an ORM such as Prisma — which genuinely tracks receiver-level type flow:
`employee.computer().serialNum` is checked against `Computer`, exactly as ours is. We do not
rest the distinction on receiver-level validity over a fixed schema, which this peer has. The
distinction is the live/dynamic quadrant:

- Static typed generated clients are typed but stale when tenant schemas evolve after build
  time.
- Dictionary, reflection, or string-keyed access is live but untyped.
- VirtualSet is live and receiver-typed.

A codegen client is typed only against the schema baked in at the consuming program's compile
time; our setting — tenant ontologies loaded, versioned, and extended while the system runs —
has no such compile step. In that regime the usual choices are to regenerate clients and
redeploy whenever a tenant schema changes, or to fall back to an untyped escape hatch
(`EF.Property<T>(e, "field")`, `dict.get("field")`, reflection), where a hallucinated field is
just a string and legality is known only at a late lookup.

VirtualSet's claim is **live and receiver-typed at the same time**. GCP keeps full inference
over the runtime ontology, and future `this` keeps the current entity dimension alive through
inherited collection operators, so the checker knows that
`employees.filter(...).assignedLaptop().serialNumber` is a `Laptop` access while
`employees.filter(...).serialNumber` is not. That inference is load-bearing three ways:
hallucinations are intercepted before execution, sound lowering to SQL requires the static
type of every step (§5), and each step's result type constrains the legal next step. Over a
*static* schema, LINQ [@meijer-linq] and its descendants are fully typed and we claim no
advantage; the claimed regime is the dynamic one, which is the LLM-over-enterprise-data
regime.

## 9.3 Semantic Layers

Semantic layers — LookML [@lookml], Malloy [@malloy], Cube [@cube], and the dbt semantic
layer [@dbt-semantic-layer] — occupy the "curated typed interface over relational data"
cell: entities, dimensions, measures, and join paths declared once, queries validated
against the declaration, SQL generated underneath. Malloy in particular shares our
conviction that the *query language's shape* should follow the data's semantic graph rather
than the relational algebra. Three differences separate this work. Semantic layers validate
queries written by people (or, recently, LLMs) against a *metric catalog*; they do not carry
a type system in which an arbitrary composed expression — including lambda-valued operators
and multi-hop navigation — is inferred, so their guard is membership in the catalog, not
type-correctness of a program. Second, they are read-only by design: no semantic layer
carries actions, so the write chain (§7) has no analogue. Third, our comparison discipline
differs: we measure the typed target against direct SQL with the model held constant
(§8-bis); we are not aware of a controlled equivalent for any semantic layer, and our
protocol would apply to them directly — a comparison we would welcome.

## 9.4 Ontology Platforms with Action Layers

**Palantir AIP [@palantir-aip] is the closest commercial peer and deserves a direct statement.**
AIP puts an LLM over the Foundry ontology — entity types, links, and *actions* with a
governance layer — which is specifically the shape of this paper's system: typed world, LLM
navigation, guarded writes. We differentiate by what is public. AIP describes tool-mediated
generation against typed ontology objects and action types with platform-level guardrails; it
does not publish the guarding mechanism's semantics, the granularity at which hallucinations
are intercepted, or a controlled comparison of ontology-mediated generation against direct
SQL. This paper's contribution relative to AIP is therefore not the architecture's existence —
AIP is prior art for the architecture at industrial scale — but a published substrate with
defined inference semantics, the controlled held-out measurement against direct SQL with the
model held constant, and a measured pre-execution action guard.

Stardog, Neptune, and the RDF/SPARQL ecosystem provide knowledge-graph authority layers;
Entitir is the open platform this work is implemented on. VirtualSet is the NL-facing
navigation-and-action layer over such a platform, not a replacement for one.

## 9.5 What We Do Not Compare Against Empirically (and Why)

The measured baseline is direct SQL generation, model held constant — the strongest
available control for the target-as-variable question. We do not run: RAG/NL-to-fact
systems (a different problem class — text corpora, not typed data); NL-to-Python/pandas
(operates against a host language's full surface; restricting it to ontology query denatures
it); LMQL/Outlines as accuracy baselines (token-level granularity would have to be denatured
to fit, §9.2); and closed commercial systems including Palantir AIP — discussed
architecturally above (§9.4) precisely because they cannot be benchmarked: no public access
to the guarding mechanism, no reproducible harness, and any number we produced could not be
verified by a reader. Architectural comparison in prose, empirical comparison only where
both arms are reproducible: that is the boundary, and §9.4's discussion of AIP is the prose
side of it, not an exception to it. The typed-codegen client and TypeChat baselines that an
earlier design pre-registered were not executed (§8.6) and remain the most valuable missing
comparisons; §9.2 states what we expect them to show and why the receiver-level argument
does not rest on them.

The next section states limitations and concludes.


# 10. Discussion and Conclusion

## 10.1 Limitations

We state five limitations, each mapped to the commitment that produces it.

**L1 — Two construct models, one vendor.** The controlled comparison is replicated across two
construct models (§8-bis R1, R1-bis): the headline glossary-on reasoner comparison gives
+4.0 pt after SQL is given repair/voting, and the earlier chat checkpoint gives +4.7 pt
(p = 9.6×10⁻⁴). Both models are,
however, from one vendor; a cross-vendor replication is the cheapest remaining extension the
design admits.

**L2 — One headline benchmark, lifted.** BIRD was chosen *because* it is adversarial to our
thesis (SQL's home turf; §1.1), but it remains the only headline corpus, and the lift means
our worlds inherit relational modeling rather than native ontology design. Spider provides a
same-direction robustness result (§8.7), but not a native-ontology measurement. Native-world
evaluation remains a future measurement, not an implied result (§1.3).

**L3 — The guard is identifier-level, not semantic.** Type-clean expressions with wrong
aggregation grain, wrong edge choice, or wrong projection remain the dominant residual failure
class (§8-bis R2). The decoupling result cuts both ways: the substrate never corrupts a
type-clean expression, and it also cannot rescue one that answers the wrong question.

**L4 — Write-chain evidence is corpus-scale, not benchmark-scale.** ExperimentD's perfect
confusion matrix is measured on 30 bodies across four hallucination classes (§7.1). No public
action benchmark exists — for the structural reason §7.2 gives — so the write chain's
quantitative claim is deliberately scoped to the corpus, with the deployment case study
carrying the architectural claim qualitatively.

**L5 — Gold defects in the benchmark.** BIRD's gold carries measurable inconsistencies
(§8-bis R2). STRICT is therefore the common-denominator headline, and WELL-POSED is reported
as a diagnostic tier that removes mechanically detected clear gold defects. Grading noise
bounds any single-benchmark conclusion.

## 10.2 What the result means

The experiment compares two LLM-facing data-access systems with the construct model,
evidence, value dictionary, zero-shot condition, timeout envelope, and grader held fixed: a
typed, navigation-oriented world target system and direct SQL text. Under that scope, the
typed-world system beats SQL on SQL's own benchmark family, with BIRD as the claim of record
and Spider as a same-direction robustness corpus. The BIRD margin survives significance
testing on both construct models, while prompt-side alternatives are ablated and the baseline
asymmetries — metadata, repair, and voting — are disclosed and, in the final SQL arm, directly
addressed where SQL can support them. The resulting +4.0-point read-side margin is modest; we
do not present it as a large text-to-SQL advance. Its force is that the typed target remains
competitive and statistically ahead after SQL receives glossary metadata, repair, and voting,
and that the diagnostic WELL-POSED tier preserves rather than erases the direction after clear
gold defects are removed. The system also provides the error signal a decision substrate needs:
before execution, not after it. Three mechanisms plausibly carry the margin:
hallucinated identifiers become
pre-execution errors with repair; navigation replaces join synthesis with named, typed,
checkable edges; and execution is delegated to engines whose agreement is empirically pinned by
an oracle rather than assumed. None of these mechanisms is available to a system whose target
is SQL text alone.

The programming-language point is equally central: the useful cell is not merely "typed" and
not merely "dynamic", but **live and receiver-typed**. Static generated clients can check
receiver flow when the schema is known ahead of time; dynamic dictionary access can follow a
live tenant schema but cannot infer through strings such as `get("name")`. VirtualSet's GCP
projection plus future `this` keep the current receiver type available throughout an
LLM-emitted fluent expression over a runtime ontology, so legality is checked before the
expression reads or mutates the world.

The LLM does not receive an undifferentiated schema dump. A shared *System Outline* supplies
the VirtualSet/group/aggregate algebra; a live *World Outline* supplies the current world's
collections, fields, typed edges, and actions. Global and World Recipes supply
non-authoritative guidance for expression form and local conventions. GCP checks the emitted
expression against the World Outline, so guidance can select among legal alternatives but cannot
turn an invented identifier into a legal one. SQL is consequently the execution strategy for a
translatable read, not the intermediate representation of the ontology world or the language of
decisions. The generation IR stays VirtualSet; dialect choice lives behind a pluggable GCP2SQL
lowering (§5), so prompt exemplars need not encode engine-specific SQL.

**Authorization as receiver-scoped closure.** Because each VirtualSet step names a receiver
entity, access control can attach to the same surface that already decides legality. On a
chain such as `employees.filter(e -> e.age > 30).salary()`, `can_chain` knows the current
receiver before `.salary` is accepted. Intersecting the type-legal closure with the
principal's authorized members yields a precise pre-execution denial — not only that the
member is grammatically absent, but that this principal cannot access salary on this
receiver — before GCP2SQL emits any SQL. Free-form NL2SQL lacks this path: table and column
`GRANT`s do not reconstruct the navigational intent of an LLM-authored join string. We state
this as an architectural consequence of receiver-scoped projection, not as a measured
security evaluation. Row-level policies, aggregate leakage, and session-projected World
Outlines remain deployment concerns; authorization denials should surface as distinct
diagnostics (e.g. `ACCESS_DENIED`) rather than being collapsed into missing-member errors.
Full access-control evaluation is future work (§10.3).

The deeper claim of the architecture is the asymmetry of §7: reads can be verified after the
fact, writes cannot — so a generation target for *decisions* must carry its guarantees before
execution. The typed world is therefore not merely an alternate query interface. It is an
interface shape in which the same guarded expression language spans the question, the answer,
and the action, with reality reachable only through an event gate the LLM cannot cross.

**Durability: reads may erode; writes cannot.** The most predictable objection to any
scaffolding result is that the next model generation will not need it — and for the read
chain we grant it in advance: our own capability matrix (§6.2) shows the per-step scaffold
already matters less as generators strengthen, and a model that one day writes near-perfect
SQL would shrink the read-side margin toward zero. The write-side advantage is not of that
kind. A wrong read is detectable after execution — compare the result, re-ask, audit; a
wrong write is not gradeable by execution at all, because executing it is the harm. No
increase in model capability changes that asymmetry: however strong the generator, an
irreversible action must be checked *before* it runs, and pre-execution checking requires a
target with pre-execution semantics — a typed expression over a world, not a string whose
meaning is known only to the database that executes it. The read-chain result of this paper
is a measured margin that may narrow with model progress; the write-chain architecture is a
structural requirement that model progress does not touch.

## 10.3 Future work

Five directions follow directly. **(i) Native-world evaluation**: an execution-graded corpus
over ontologies designed as ontologies, rather than relational schemas lifted into worlds.
**(ii) Robustness checks for this result**: non-DeepSeek replication and native enterprise
schemas whose modeling is not inherited from relational benchmarks. **(iii) Action-body corpora at scale**: growing
ExperimentD's four hallucination classes into a community benchmark for guarded writes, graded
by interception and simulation rather than execution. **(iv) The stronger-model regime**:
re-ablating verification, contrastive exemplars, and heterogeneous judging as construction
models improve. **(v) Capability-aware `can_chain`**: evaluate principal-projected closures
for field/edge authorization on NL2SQL workloads, keeping auth diagnostics distinct from
type errors and retaining database RLS/`GRANT` as defense in depth.

## 10.4 Conclusion

We presented **VirtualSet**, the typed data interface of an ontology world platform, and made
the controlled empirical case that the typed-world target system outperforms direct SQL even
after SQL is given glossary metadata, execution-feedback repair, and voting in the reported
BIRD setting, with Spider as a same-direction robustness signal.
The execution substrate did not mis-compute a type-clean expression in the full-corpus audit,
and the write chain executes actions type-guarded in a simulated world whose changes reach
reality only through external listeners. The anonymized artifact contains the substrate,
platform, both evaluation arms, and the complete run ledger.

A question, its answer, and the decision that follows should be one live, receiver-typed
expression: measured where reads can be graded, guarded where writes would be harm.
