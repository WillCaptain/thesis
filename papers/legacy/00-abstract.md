# VirtualSet: A Type-Substrate for Hallucination-Free LLM-to-SQL Generation over Ontology-Grounded Schemas

> Title locked 2026-05-15 (per user pick: candidate B). Subtitle is
> intentional — "type-substrate" identifies the contribution type
> (a substrate, not a generator); "ontology-grounded schemas"
> identifies the domain.

## Abstract

> Status: **DRAFT 3.1** — 2026-05-15. ~310 words.
> Framing: **B 主 A 辅** (asking-for-numbers primary,
> language-as-ontology secondary), per author decision 2026-05-14
> R2. Paradigm-level upgrade 2026-05-15: contribution recast as
> *identifying the substrate requirements for LLM × ontology
> navigation and providing the first reference realization*.
> Scope: **focused on structured query generation (NL2SQL)**;
> demonstration of the same substrate on operational decision
> over the ontology world is left to a sequel.
> Experiment results in §6 are under revision; v1 §6.5.5
> whitebox numbers are reported as a calibrated lower bound
> only.

Large language models translate business questions into structured
queries against enterprise ontologies thousands of times per day.
When the LLM hallucinates a field, an entity type, or a relation,
the emitted query nonetheless **parses, executes, and returns a
plausibly-wrong number** that propagates into budget allocations,
audit reports, and regulatory filings before anyone notices. The
hallucination tax on LLM-driven analytics is paid silently.

We argue that the durable fix is paradigm-level, not engineering-
level. We identify **three substrate requirements** that any
LLM × ontology navigation system must satisfy and that no
mainstream typed language provides as zero-boilerplate intrinsics:
**P1** every legal operator is named in the schema; **P2** method
chains preserve the concrete entity dimension *automatically*,
without F-bounded generics or self-type annotations the LLM cannot
be expected to spell; **P3** the runtime projects the currently-
legal candidate closure at every chain step. We then present
**VirtualSet**, a virtual, lazy, type-guarded abstraction
expressed in **Outline** — a typed programming language in which
the ontology *is* a fragment of program text — together with the
**GCP** type engine acting as the LLM's *navigator* over the
ontology world. The navigator presents the legal next-member
closure to the LLM at every chain step; the LLM picks from the
presented closure rather than emits free-form and hopes the
result validates. The guard runs at the **member-access level**
(per `.operator` step, not per token), keeping latency in the
interactive regime. A second protocol catches residual type
errors in lambda bodies and predicate expressions under **zero
annotation**, a regime in which gradual checkers such as mypy are
structurally silent.

VirtualSet is the **first realisation in which P1, P2, P3 are all
intrinsic, zero-boilerplate, and interpreter-native**, and every
declared member additionally carries machine-readable synonyms,
descriptions, and hints as schema-attached metadata. We give a
correctness guarantee (Invariant 4.0: converged-chain validity is
100 % or the agent explicitly rejects) and a convergence bound
(Corollary 4.2: `O(L · log M)` rounds). The **VirtualSet
interpreter** executes a type-clean chain via a **dual-path
model**: a single SQL statement when a per-operator translation
helper (`GCPToSQL`, with three L1/L2/L3 tiers) can map each
lambda to SQL, and a bounded streaming fallback in the GCP
interpreter when it cannot — so every type-clean chain executes,
without the LLM ever having to know which path was taken. For
production deployments where the substrate's identifier-validity
guarantee is necessary but not sufficient (the chain may still
misroute the user's intent despite being identifier-clean), an
optional **heterogeneous-model judge** (Phase E) verifies
semantic intent match post-execution and surfaces a calibrated
confidence signal to the user; an **error-driven contrastive-
exemplar library** (Phase A.0) accumulates corrective
quadruples `(question, wrong_chain, why_wrong, correct_chain)`
over the deployment lifetime. Both layers are explicitly
positioned as deployment-layer accuracy lifters outside the
substrate-requirements claim.

Experimental evaluation is reported in §6 against a main matrix
of 3 200 questions across KQA Pro, Spider 1.0, and Entitir-Anon,
six baselines including DIN-SQL and ChatKBQA at their authors'
recommended in-context exemplar configurations, three vendor
models (GPT-4o, Claude 3.5 Sonnet, DeepSeek-V3), plus ablations
on each of P1, P2, P3, the structured `GCPErrCode` signal, the
Phase E judge, and the Phase A.0 exemplar layer. §6.5.5 reports
a separate whitebox study against the §2 reference ontology that
operationalises Invariant 4.0 as a regression check. The
open-source artefact and reproducibility package are released
with the paper.

---

## Keywords

Large language models · ontology query · NL2SQL ·
substrate requirements · navigable type lattice ·
type-guarded code generation · structural subtyping · future this
· present-before-emit · agent loop · Text-to-SQL · knowledge base
question answering · Outline · VirtualSet · GCP

## ACM CCS Concepts

- Software and its engineering → Language features → Polymorphism
- Software and its engineering → Software notations and tools →
  Domain specific languages
- Theory of computation → Type theory
- Computing methodologies → Natural language processing →
  Information extraction
- Information systems → Information retrieval → Specialized
  information retrieval → Structured text search

---

## Author note: framing choice

This abstract leads with the **asking-for-numbers** business case
(SE framing, B) and uses the **substrate-requirements + reference-
realization** thesis (PL framing, A) as the solution in paragraph 2.
Paragraph 3 explicitly states the contribution is paradigmatic
(first realisation with all three substrate requirements intrinsic),
not engineering-specific. Paragraph 4 mentions the experiment
results last and flags they are being redesigned — the reader
should not anchor on the v1 numbers as the headline.

Should the paper be transferred to a PL venue (TOPLAS, PACMPL) on
revision, paragraph 2's substrate-requirements thesis can become
the lead paragraph and paragraph 1 the practical motivation; the
three substrate properties P1/P2/P3 is unchanged.
