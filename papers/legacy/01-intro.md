# 1. Introduction

> Status: **DRAFT 1.0** — 2026-05-14. ~1500 words / ~1.7 page TOSEM.
> Owner: paper-virtualset session.
> Forward-references §2.5 (P1/P2/P3), §4.4 (convergence corollary), §6
> (empirical numbers — currently placeholders).

Large language models have become the default interface between business
questions and operational data. An analyst types a sentence; an LLM
emits SPARQL, Cypher, GraphQL, or SQL; a query engine returns a result;
a decision follows. The pipeline is short, the prompts look reasonable,
and the throughput is high. Underneath, three failure modes that the
research community has documented for years
\cite{rajkumar2022evaluating, sun2023sqlpalm, xu2023wikidata} continue
to surface in production systems. The LLM emits a field that does not
exist on the entity. It emits a relation that does not appear in the
schema. It emits an entity type that the ontology has never declared.
Each individual error has been catalogued; collectively they constitute
the **hallucination tax** on every LLM-driven analytics deployment.

The danger is not that hallucinated queries fail with a parser error —
parser-level errors are easy to detect and easy to retry around. The
danger is the opposite. A hallucinated query that *parses* and
*executes* and *returns concrete numbers* gives the analyst — and
through the analyst, the executive — a wrong answer with no warning
label attached. A retirement-eligibility report that undercounts by
forty-seven percent because the LLM emitted `e.age > 65` instead of
`e.age >= 65` is indistinguishable, at the analyst's terminal, from a
correct report. A liability exposure summary that excludes laptops
whose `returned` field "happens to be null" because the schema never
had a `returned` field at all is indistinguishable, at the executive's
desk, from a true exposure summary. The next budget cycle commits the
wrong dollars. The audit, two quarters later, exposes the discrepancy.
The chain of accountability points back to a generated query that
nobody had a mechanism to reject.

We argue that the only durable fix is to **stop the wrong query from
being generated in the first place**. Specifically, every member
access the LLM is about to emit must be checkable against a type
lattice tied to the live ontology, and the LLM must receive a
structured correction signal — not a stack trace, and not a free-form
error string — when the access would violate that lattice. Retry loops that operate after
the query has run are too late, because the query may have *succeeded*
on the wrong rows. Schema-aware prompts that dump the entire ontology
into the system message are too coarse, because the LLM still has to
guess which operator is legal at the current chain step. Function
calling that exposes the schema as typed tools is closer, but does not
extend past the first call: there is no mechanism to type the *next*
operator after a `filter` has narrowed the receiver. The community has
been retrofitting these symptoms; this paper changes the substrate.

## 1.1 Approach

We make a paradigm-level claim, not a task-level one. We propose
the **present-before-emit** paradigm for LLM-driven ontology
querying — at every chain step, the type system (acting as the
LLM's navigator over the ontology world) computes the closure of
legal members on the current receiver and presents that closure
to the LLM; the LLM picks from inside the closure. Hallucinated
members never appear in the LLM's input prompt, so they have no
surface area through which to enter the chain. This inverts the
prevailing reactive pattern in type-guarded LLM code generation
(emit → check → error → retry) and converts an empirical
question ("how good is your post-hoc checker?") into a structural
one ("does your substrate provide the closure-projection
property?").

The paradigm requires three substrate properties from any
implementation, stated as the three properties P1/P2/P3 in §2.5
and elaborated in §3 and §7.6: schema-bounded operator naming,
entity-dimension retention through chains, and runtime
candidate-closure projection. Mainstream typed languages provide
at most one or two as zero-boilerplate intrinsics (§7.6). The
contribution of this paper is to identify these three properties
as the substrate requirements of the present-before-emit
paradigm, demonstrate **Outline + GCP** as the first
realisation in which all three are interpreter-native and
F-bound-free, prove a structural invariant on the agent loop
(Invariant 4.0, §4.4) and a bounded-convergence property
(Corollary 4.2), and report empirical results in §6.

The user-visible abstraction is **VirtualSet**, a virtual, lazy,
type-guarded ontology-set defined in Outline — the same typed
language in which the ontology itself is declared. There is no
separate query language and no schema-serialisation layer: the
ontology declaration, an analyst's chain, and an LLM-emitted
chain are all fragments of one Outline program against one GCP
type lattice. Every entity collection inherits from
`VirtualSet<a>` and acquires a uniform fluent operator algebra;
Outline's *future `this`* mechanism preserves the concrete entity
type through every step without F-bounded annotations; the GCP
engine projects a runtime candidate closure at every step via
`can_chain`. The full necessity / sufficiency arguments — under
the present-before-emit paradigm, not as a claim about arbitrary
anti-hallucination architectures — are given in §3.

## 1.2 Contributions

We make four contributions.

**C1 — Substrate requirements for present-before-emit ontology
navigation (§3, §7.6).** We identify three substrate properties
— P1 schema-bounded operator naming, P2 entity-dimension retention
through chains, P3 runtime candidate-closure projection — and
argue they are jointly necessary for the present-before-emit
paradigm we propose (not as a universal-necessity claim across
all anti-hallucination paradigms; see §3 for the scope statement).
We compare substrate provision across TypeScript, Kotlin, Scala,
Haskell, LMQL/Outlines, TypeChat, and Outline + GCP (§7.6 matrix)
under architecture-agnostic acceptance criteria; only Outline+GCP
provides all three as intrinsic, zero-boilerplate, interpreter-
native features. The substrate-requirements analysis is the
paper's central PL-side contribution; it converts the central
question from "how good is your checker?" to "does your substrate
satisfy the three properties?".

**C2 — VirtualSet: the reference realisation (§3, §5).** A virtual,
lazy, type-preserving ontology-set algebra in which P1, P2, and P3
are each delivered by a specific component of the Outline + GCP
stack: the schema declarations (P1), the future-`this` mechanism
(P2), and the `can_chain` projection (P3). The VirtualSet
**interpreter** (§5) executes a type-clean chain via a dual-path
model: a single SQL statement when a per-operator translation
helper (`GCPToSQL`, with L1/L2/L3 translation tiers) can map each
lambda to SQL, and a bounded streaming fallback evaluated by the
GCP interpreter when it cannot — so every type-clean chain
executes, regardless of lambda complexity. GCP, OEM, and future
`this` are treated as imported building blocks; we do not
reformalise them \cite{author2026gcp, author2026outline}.

**C3 — A correctness guarantee and a convergence bound (§4).** We
state Invariant 4.0 (Protocol-1 Terminal Validity, informal): the
converged chain's member-access validity rate is 100 %, or the
agent explicitly rejects — by construction, never a silent
hallucinated commit. We state Corollary 4.2 (convergence bound):
the loop terminates or aborts in `O(L · log M)` rounds for chains
of length `L` over a schema with `M` per-position symbols. The
correctness guarantee is what no soft-prompt / post-hoc-checker
baseline can claim; the convergence bound is what no
self-debugging / Reflexion / Self-Refine baseline has proven.

**C4 — Empirical demonstration (§6, deliberately deferred).**
The full experimental matrix — 3 200 questions across KQA Pro
\cite{cao2022kqapro}, Spider 1.0 \cite{yu2018spider}, and
Entitir-Anon, against six baselines including DIN-SQL
\cite{pourreza2023dinsql} and ChatKBQA \cite{luo2024chatkbqa},
on three vendor models (GPT-4o, Claude 3.5 Sonnet, DeepSeek-V3),
and the ablation suite — is being redesigned to serve the
substrate-requirements claim. The v1 whitebox lower bound
(§6.5.5) already shows Protocol-1 100 % terminal validity on
10 canonical questions and Protocol-2 100 % paragraph detection
on 20 hallucinated paragraphs against 0 % from mypy 1.19.1 on
identically translated zero-annotation Python. These v1 numbers
stand as a calibrated lower bound; the full matrix supersedes
them as the paper's headline.

The artefact, including the Outline runtime, the GCP type engine, the
Entitir ontology platform, the Entitir-Anon schema and gold-question
corpus, and the reproducibility scripts, is open-source and pinned at
a tagged commit \cite{outlinerepo, gcprepo, entitirrepo}.

## 1.3 What This Paper Claims and Does Not Claim

We sharpen the contribution by stating precisely what is and is not
inside the paper's claim.

**What we claim.** We claim that the three properties P1/P2/P3 is jointly
sufficient and (informally) jointly necessary for hallucination-free
LLM × ontology navigation; that Outline + GCP is the first
substrate to deliver all three as zero-boilerplate intrinsics; and
that the resulting `present-before-emit` navigator carries a
structural correctness guarantee (Invariant 4.0) and a bounded-
convergence guarantee (Corollary 4.2) that no prior soft-prompt
or post-hoc-check baseline carries. These claims are paradigmatic
and substrate-level; they are not "we beat DIN-SQL by X points on
Spider", although §6 also reports execution-accuracy results
against strong baselines as supporting empirical evidence.

**What we do not claim.** First, **we do not claim Outline is the
unique enabler.** The paradigm requires P1, P2, P3; any substrate
satisfying the three could in principle host it. Our claim is
narrower: Outline + GCP is the *first* substrate to do so
intrinsically. TypeScript, Kotlin, Scala, and Haskell can each
simulate one or two of the three with F-bounded generics or
self-types, but none provides all three without explicit
boilerplate the LLM cannot be expected to spell (§7.6). Porting
the paradigm to a mainstream substrate is a non-trivial future-
work exercise we leave open.

**Second, we do not reformalise GCP or OEM.** The four-dimensional
constraint model, the local and global convergence proofs, the
order-independence theorem, and the OEM transitivity proof are all
published in the GCP paper \cite{author2026gcp}; we cite them and
move on. The contribution here is *application* of those mechanisms
to member-access-level LLM generation, not a re-derivation.

**Third, we do not propose a new query language for humans.**
VirtualSet expressions are syntactically Outline — readable to
anyone who knows fluent APIs — but the design target is *LLM
generation guidance*, not analyst ergonomics. A human analyst
writes plain Outline; an LLM, guided by GCP, writes the same
plain Outline. The two paths share a type engine and a runtime
but the paper measures only the LLM path.

**Fourth, we do not claim a production deployment.** The
Entitir-Anon benchmark is a *controlled industrial-style* corpus
over a de-identified business ontology of fifty entities and one
hundred relations, designed to be representative of real schemas
rather than extracted from one. We discuss the implications of
this scope in §6.6 under threats to external validity.

**Fifth, we focus on structured query generation in this paper;
demonstration of the same substrate on operational decision over
the ontology world is left to a sequel.** The three properties P1/P2/P3
identified here is conjectured to support action and policy
selection in the ontology world's authority layer without
architectural change — the navigator's closure-presentation
protocol applies identically to "which action is legal on this
entity in this context" as to "which operator is legal on this
chain prefix". A full evaluation of the decision regime requires
a separate methodology — decisions lack the ground-truth
structure of returned numbers, so the §6 NL2SQL execution-accuracy
metrics do not transfer — and we reserve that work for a sequel.
Citing it as future work here serves two purposes: it places a
flag on the substrate's range without diluting the present paper,
and it positions the sequel as a substrate-application paper
rather than a substrate-redesign paper.

## 1.4 Paper Organisation

§2 walks through the motivating example end-to-end — schema fragment,
baseline failure, VirtualSet rescue — and crystallises the three
prerequisites P1/P2/P3 that drive the rest of the paper. §3 builds
VirtualSet as the carrier of all three. §4 wraps the type-guarded
primitive operations in the agent loop (six phases: A.0 exemplar
retrieval as deployment layer, A intent + starting collection,
reachability check, C member-access closure loop, D execution, E
heterogeneous-model semantic verification as deployment layer)
and states the convergence and correctness results. §5 describes
the VirtualSet interpreter's dual-path execution model — SQL when
the L1/L2/L3 translation tiers cover the chain, streaming fallback
otherwise — and the semantic-preservation claims for both paths.
§6
presents the experimental setup, the headline accuracy results, the
ablations, the developer study, and the threats to validity. §7
positions VirtualSet against four neighbouring traditions — LLM-driven
structured query generation, type-guarded code generation,
fluent / streaming APIs with self-type retention, and ontology
platforms with authority layers. §8 concludes.

## 1.5 Granularity Rationale: Why Member-Access, Not Token

A reader familiar with constrained-decoding work (LMQL
\cite{beurerkellner2023lmql}, Outlines \cite{willard2023outlines})
may ask why VirtualSet does not guard at the token level. The
answer is latency. Token-level constrained decoding requires the
LLM and the type system to round-trip on every emitted token; for a
50-token query against a non-trivial ontology, that is fifty
sequential type-system invocations per LLM call. We have measured
the round-trip overhead at 18–24 ms per invocation on the reference
stack (§5.4 LLM bridge); the resulting end-to-end latency for a
single chain is in the minute regime, incompatible with analyst-
facing interactive use.

VirtualSet guards at the **member-access level**: one verification
fires when the LLM has emitted a `.operator` step, not on every
token of the operator's spelling. A 50-token chain typically
contains 5–8 member accesses, so the verification budget is
roughly one order of magnitude smaller than at the token level.
The closure-presentation strategy of §1.1 compensates for the
coarser checkpoint: because the legal candidate set is presented
*before* the LLM emits, the LLM rarely needs to be corrected
mid-token. We discuss this trade-off and contrast LMQL/Outlines'
token-level position in §7 (related work). The empirical
consequence — that the member-access checkpoint suffices for
schema-level hallucination elimination at minute-budgets — is
the §6 RQ1 result.
