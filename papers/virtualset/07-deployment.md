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

External data can provision or reconcile a world through the platform's schema/loader/runtime
path, and external effects can subsequently be reflected in later world data. This is
deployment context, not a claimed closed-loop synchronization result: this paper does not
measure reconciliation latency, state fidelity, drift, digital-twin behavior, CQRS, or event
sourcing. Its architectural claim ends at the typed simulated-world mutation and the
event-gated external actualization boundary.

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
