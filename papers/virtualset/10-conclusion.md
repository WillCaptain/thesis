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

The LLM does not receive an undifferentiated schema dump. A shared System Outline supplies the
VirtualSet/group/aggregate algebra; a live World Outline supplies the current world's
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
