# 7. Related Work

> Status: **DRAFT 1.0** — 2026-05-14. ~3000 words / ~3 pages TOSEM.
> Owner: paper-virtualset session.
> All 39 references verified against primary sources between
> 2026-05-14 and the present (see `meta/sync-notes.md`).

VirtualSet sits at the intersection of four research traditions, each
of which has worked on a part of the LLM-to-ontology pipeline without
addressing all three prerequisites of member-access-level type-guarded
generation simultaneously (P1, P2, P3 from §2.5). We discuss each
tradition in turn, locating what we share and what we deliberately do
not. We close §7.5 with a positioning paragraph that draws the four
threads together.

---

## 7.1 LLM-Driven Structured Query Generation

The lineage closest to ours by topic is the body of work on LLMs
producing structured queries against schemas. Three sub-threads matter.

### Text-to-SQL

The pre-LLM state of the art is set by **RAT-SQL** \cite{wang2020ratsql},
which introduced relation-aware self-attention for schema linking and
brought exact-match accuracy on Spider from below 50% to 65.6%.
\citet{rajkumar2022evaluating} reset the field by showing that an
unfine-tuned Codex with schema in the prompt was a strong Spider
baseline — opening the prompt-engineering era. The wave that followed
takes four shapes. **DIN-SQL** \cite{pourreza2023dinsql} decomposes
generation into schema linking, classification, and self-correction
steps, reaching 85.3% execution accuracy on Spider. **C3-SQL**
\cite{dong2023c3sql} retains the zero-shot setting and pushes Spider
to 82.3% with a Clear-Prompting + Calibration + Consistent-Output
recipe at ≈ 1 000 tokens per query. **RESDSQL** \cite{li2023resdsql}
decouples schema linking from skeleton parsing and injects only the
top-ranked schema items into the seq2seq decoder. **DAIL-SQL**
\cite{gao2024dailsql} carries the prompt-engineering thread to its
systematic conclusion, refreshing Spider to 86.6% by ablating
question representation, example selection, and example organisation
independently. **SQL-PaLM** \cite{sun2023sqlpalm} adds execution-based
self-consistency on top of PaLM-2, reporting 77.3% on Spider test-suite.
**MAC-SQL** \cite{wang2024macsql} decomposes the task across a
Selector/Decomposer/Refiner agent triad, reaching 59.59% on the harder
**BIRD** benchmark \cite{li2023bird} where GPT-4 alone obtains 54.89%
(human performance is 92.96%).

All of these systems treat the schema as *input context* to the LLM
and improve quality through better prompting, better decomposition, or
better post-hoc validation. None inserts a type lattice between the
LLM and the schema that filters candidate tokens at generation time.

### Knowledge-Base Question Answering

The KBQA thread shares the structured-query objective but operates
over RDF or property-graph knowledge bases instead of relational
schemas. **RNG-KBQA** \cite{ye2022rngkbqa} rank-and-generates against
GrailQA and WebQSP, addressing the unseen-schema generalisation
problem. **TIARA** \cite{shu2022tiara} adds multi-grained retrieval
over entities, exemplary logical forms, and schema items, and uses
constrained decoding to limit output space. **KB-BINDER**
\cite{li2023kbbinder} pushes into the few-shot in-context era by
generating draft logical forms with an LLM and binding to the
knowledge base via BM25 retrieval. **Pangu** \cite{gu2023pangu}
inverts the generation paradigm: a symbolic agent enumerates valid
plans and an LLM *discriminates* their plausibility, opening
few-shot in-context KBQA with large models. **ChatKBQA**
\cite{luo2024chatkbqa} returns to a generate-then-retrieve framework
in which the LLM emits the logical form first and entity-relation
binding follows. **Xu et al.** \cite{xu2023wikidata} fine-tune
LLMs over a Wikidata sequence-to-sequence semantic parsing task and
report measurable reductions in hallucination — a direct empirical
companion to the failure mode that motivates §2.

The recurring shape of this thread is: generate a candidate logical
form, then bind or rank it against the live knowledge base. Binding
fixes some hallucinations after the fact; it does not stop the LLM
from emitting a hallucinated edge or field in the first place.

### Agentic Patterns

A third sub-thread is orthogonal to the schema and treats the LLM as
a loop. **ReAct** \cite{yao2023react} interleaves reasoning traces
with action calls into external sources; **Toolformer**
\cite{schick2023toolformer} self-teaches the LLM to invoke a fixed
API surface for arithmetic, search, calendar, and translation;
**Reflexion** \cite{shinn2023reflexion} reinforces the agent through
verbal reflection on task feedback; **Self-Refine**
\cite{madaan2023selfrefine} iteratively refines outputs by routing
the LLM through its own feedback channel. **Teaching LLMs to
Self-Debug** \cite{chen2023selfdebug} demonstrates that a few-shot
rubber-duck debugger can outperform much heavier methods.

These works establish that loops can recover from one-shot errors,
but the signals they iterate on — execution traces, free-form
explanations, self-critiques — are unstructured. The convergence
guarantees in §4.4 of our paper do not follow from any of these
designs and were not (to our reading) attempted there.

### What This Sub-thread Misses

Read together, §7.1 has produced impressive improvements in the
*quality* of the single query the LLM emits, but the locus of
intervention is always *after* an emission attempt: prompt
engineering before, post-hoc validation or retry after. The
structural failure mode that motivates this paper — the LLM emitting
a token that names a non-existent schema element and the system
discovering this only at execution time — recurs across the entire
sub-thread because nothing constrains the LLM's vocabulary at the
point of emission.

---

## 7.2 Type-Guarded Code Generation

The work that comes closest to our methodology is the small but
growing literature on constraining LLM output at the generation step
itself. We distinguish four flavours.

**Grammar-constrained decoding.** **PICARD** \cite{scholak2021picard}
introduced incremental parsing of partial outputs as a filter on
the auto-regressive decoder, with explicit application to text-to-SQL.
**Synchromesh** \cite{poesia2022synchromesh} extended the idea with
Constrained Semantic Decoding (CSD) over completion engines derived
from Lark grammars, evaluated on SQL, Vega-Lite, and SMCalFlow.
**Grammar-Constrained Decoding (GCD)** \cite{geng2023gcd} generalises
the framework to arbitrary structured NLP tasks without finetuning,
including input-dependent grammars. All three operate at the
*context-free-grammar level*: tokens that would violate the grammar
are masked. They guarantee parseability; they do not guarantee that
the parsed output references entities or fields that exist in the
target ontology.

**Token-level constrained decoding for prompting.** **LMQL**
\cite{beurerkellner2023lmql} and **Outlines**
\cite{willard2023outlines} push the constraint mechanism into the
prompting language itself: a developer writes a prompt with
schema-typed holes, and the underlying decoder is restricted to
tokens that respect the hole's regex or finite-state grammar.
These systems are strictly finer-grained than ours: their
verification runs *per emitted token*, ours runs *per emitted
`.operator` step* (§1.5). The trade-off is latency. Token-level
constrained decoding requires the LLM and the constraint engine
to round-trip on every token; for a 50-token chain against a
non-trivial ontology, that is fifty sequential type-system
invocations per LLM call, which we measured at ~1 minute end-to-
end on the reference stack. The member-access-level checkpoint
keeps latency in the analyst-interactive regime (§6.4 Pareto)
while still admitting the closure-presentation strategy that
makes hallucinated members never appear as candidates. LMQL and
Outlines are therefore not competing methods to compare against
in §6 — they are positioned at a different point on the
granularity / latency curve, and the §1.5 rationale argues that
the member-access point is the right one for analyst-facing
ontology-query workloads.

**Completion-engine repair.** **Repilot** \cite{wei2023repilot}
co-located a completion engine and an LLM in an interactive loop
specifically for automated program repair, pruning infeasible tokens
suggested by the LLM and proactively completing tokens based on
completion-engine suggestions. The contrast with our agent loop
(§4) is the locus of authority: Repilot's completion engine answers
the question *"is this Java token syntactically legal at this
position"*; our GCP engine answers *"is this Outline token
type-legal against the live ontology lattice at this position"*.
Repilot's contribution to program repair is real, but it relies on
the host language already having compile-time types — VirtualSet
makes the type system the central artefact rather than a passive
checker.

**Industrial type-schema constraints.** **TypeChat**
\cite{microsoft2023typechat} is the most visible industrial datapoint:
Microsoft's open-source library validates LLM-emitted JSON against
TypeScript type definitions and triggers an LLM-driven repair on
mismatch. TypeChat is closest in *spirit* to our agent loop; it
differs in *grain* (JSON document × type, vs token × type-lattice
projection) and in *scope* (a single round-trip vs the iterated
chain with future `this`).

### Few-Shot Exemplar Dependence: A Sharper Comparison

The NL-to-structured-query systems above and in §7.1 differ from
ours in a dimension worth surfacing separately: **how essential
are few-shot exemplars to baseline accuracy?** The systems split
cleanly into two camps.

| System | Baseline mode | Exemplar role | Curation discipline |
|---|---|---|---|
| RAT-SQL \cite{wang2020ratsql} | Schema-linked seq2seq | None at inference (schema embedded in encoder) | Training-data curation |
| DIN-SQL \cite{pourreza2023dinsql} | In-context, 4-stage pipeline | **Required**: 4–8 exemplars per stage, hand-curated for Spider | Pre-curated; static; updated by paper authors |
| MAC-SQL \cite{wang2024macsql} | Multi-agent in-context | **Required**: exemplars in Selector and Decomposer prompts | Pre-curated per benchmark |
| ChatKBQA \cite{luo2024chatkbqa} | Logical-form-first | **Required**: dense exemplar library + retrieval | Pre-curated; retrieval-augmented |
| Self-Refine / Reflexion | Agent loop, free-form | Optional; varies by deployment | n/a |
| TypeChat \cite{microsoft2023typechat} | JSON × type validation | None at baseline | n/a |
| **VirtualSet (ours)** | Substrate-level closure presentation | **None at baseline**; error-driven contrastive layer optional (Phase A.0, §4.6) | **Deferred**: curated only after observed errors; not pre-baked |

Two observations follow.

**First, baseline-exemplar-required systems implicitly accept a
training-data scale problem.** DIN-SQL's authors note that their
4–8 hand-curated Spider exemplars per stage are part of the
*system*, not the *deployment*: porting DIN-SQL to a new schema
requires re-curating exemplars by hand. ChatKBQA's exemplar
library is roughly 8 000 entries on a single KBQA benchmark.
These systems are not really *zero-shot* in the sense their
abstracts imply; they are *few-shot at training-data scale*
with the exemplars selected by the system author for each
benchmark.

**Second, VirtualSet's exemplar story is qualitatively
different.** The substrate-level baseline (§6 RQ1) uses zero
exemplars; ontology metadata alone suffices for identifier
validity. The deployment-optional Phase A.0 layer kicks in only
when an actual deployment error has been observed and a human
reviewer has authored the corrective quadruple
`(question, wrong_chain, why_wrong, correct_chain)`. Library
growth is **error-driven, contrastive, and deferred** —
qualitatively distinct from the pre-curated, positive-only,
benchmark-scale exemplar libraries of DIN-SQL and ChatKBQA.

The implication for the §6 comparison matrix: when we measure
VirtualSet against DIN-SQL / MAC-SQL / ChatKBQA, we run their
methods with their authors' exemplars, and ours with no
exemplars (substrate-only) and separately with the deployment
layer enabled. The headline accuracy number is reported for the
substrate-only configuration; the deployment-layer configuration
is reported as a sensitivity bound.

**Refinement and liquid-type filters.** Filters over generated
code via refinement types or property-based checks form a related
adjacent thread; we touch on the foundational ideas only insofar as
the conjunction of refinement reasoning with LLM emission has been
studied. The thread's contribution is post-generation; the
constraint is not consulted by the LLM during emission.

### Why VirtualSet Is Not a Member of This Sub-thread

We share with §7.2 the conviction that LLM output must be constrained
during emission, not after. We differ in three respects. **First,
the constraint runs at the type-lattice level**, not the grammar or
JSON-schema level — `GCPErrCode = FIELD_NOT_FOUND` is detectable
only against a typed ontology, not against any grammar of valid
Outline syntax. **Second, the candidate set is dynamically
projected via P3** (`can_chain`) rather than statically derived from
a fixed grammar — terminal operators, mid-chain receiver-type
switches, and edge navigations all change the candidate set in ways
that no context-free grammar captures. **Third, the chain preserves
the entity dimension via P2** (future `this`); JSON-schema and
grammar-level constraints have no analogue.

---

## 7.3 Fluent / Streaming APIs and Self-Type Retention

The third tradition VirtualSet inherits from is the family of
type-preserving fluent APIs. The historical thread starts with
**F-bounded polymorphism** \cite{canning1989fbounded}, which provided
the first general account of recursive type definitions interacting
with subtyping — the formal substrate of every "fluent chain that
preserves the concrete receiver type" we see in modern languages.
**LINQ** \cite{meijer2006linq} ported a comprehensible fluent
algebra into .NET, demonstrating that relational, object, and XML
data could share a single query operator set and motivating much of
the industrial adoption of fluent typed querying.

The static-typing thread continues with **TypeScript's `this` type**
\cite{bierman2014typescript}, which gives a precise account of how
the `this` polymorphic type lets inherited methods retain the
concrete subtype in chains, and with the corresponding mechanisms in
Scala (`this.type`), Rust (`Self`), and Swift (`Self`). On the
data-engineering side, **Spark SQL's** \cite{armbrust2015sparksql}
Dataset/DataFrame API extended the fluent algebra to distributed
computation with a Catalyst-driven optimiser, validating that the
LINQ idea scaled to ad-hoc analytics over very large data.

The closest precedent to our use of type-checked chains as a
correctness barrier is **Safe Fluent APIs** \cite{yamazaki2019fluentapi},
which generate a fluent API from an LR grammar such that the host
language's type system reports incorrect chaining as a type error.
The motivation is identical to ours in framing: *prevent malformed
chains by typing them*. The difference is the consumer of the
guarantee. Yamazaki et al. target human API users writing chains in
Scala, Haskell, and C++; the generated types reject ill-formed
chains at compile time. VirtualSet targets an LLM emitting chains
at generation time; the GCP engine projects the type lattice into a
candidate set that the LLM is asked to choose from.

### What Future `this` Adds

Future `this` (Outline's terminology for the receiver-preserving
return-type form \cite{author2026outline}) is technically a member
of the F-bounded family but differs in two practically important
ways. First, it is *zero-effort* on the operator author: a new
operator inherits the property by closing with `this{...}`, without
having to thread `Self` through generics. Second, the GCP engine
\cite{author2026gcp} propagates the binding through inferred types,
so the chain's concrete receiver remains visible even for chains
constructed entirely by an LLM that has never seen a Self-type in
its prompt. The §6 ablation A1 (no-future-this) quantifies what is
lost when this property is removed: type retention through chain
steps falls, the LLM's candidate set after one filter collapses to
the base `VirtualSet<a>` operators, and convergence breaks.

---

## 7.4 Ontology Platforms and Authority Layers

The fourth tradition we relate to is the design of ontology
platforms themselves. **\citet{gruber1993ontology}** gave the
ontology its still-standard definition as a specification of a
conceptualisation, anchoring three decades of work on
explicit-knowledge representation. **\citet{studer1998kbe}** crystallised
the knowledge-engineering methodology — modelling rather than
transfer, with role-limiting methods and generic tasks — that
underlies frameworks like CommonKADS and PROTÉGÉ-II. The semantic
web stack contributed concrete technology: **Apache Jena**
\cite{carroll2004jena} as a reference RDF + RDFS + OWL toolkit and
**SPARQL** \cite{sparql2008} as the standard query language for RDF
graphs.

Industrial platforms have taken the same ideas to enterprise scale.
**Palantir Foundry** \cite{palantirfoundry} composes an Ontology
backend (Actions Service, Object Data Funnel, Object Set Service)
around a microservice-decomposed architecture in which application
code interacts with object types, actions, and policies rather than
with raw tables. **Stardog** \cite{stardog} provides enterprise
knowledge-graph services anchored on W3C reasoning standards with
production users including BNY Mellon and NASA. Both have rich
typing and authority discipline; neither, however, ships an
open-source language-level interpreter at which an LLM can be
type-guarded during generation.

The most recent thread relevant to us is the convergence of LLMs
and knowledge graphs. **\citet{lan2022kbqasurvey}** surveys complex
KBQA methods up to 2022, organising the literature into
semantic-parsing and information-retrieval families. The very
recent **\citet{pan2024llmkg}** roadmap argues that LLMs and KGs
should "play equal roles" with bidirectional reasoning — LLMs
providing flexibility and KGs providing factual grounding. The
roadmap names the integration problem; VirtualSet contributes one
concrete answer at the *language* level.

### Where Entitir + VirtualSet Sit

Entitir \cite{entitirrepo} is in this tradition's lineage: it is an
open-source, interpreter-centric authority layer with explicit
Action and Policy primitives, modelled to the architectural shape
the Palantir literature has popularised. The novelty in the
*language* part of the stack is that Entitir's interpreter loads
Outline ontologies as typed VirtualSets — the same artefacts the
GCP engine consults during LLM generation. The ontology platform
and the type system are the same artefact, viewed from different
angles.

---

## 7.5 Positioning: Where VirtualSet Is, in One Paragraph

VirtualSet is not a member of any one of the four sub-threads above.
It is positioned at their intersection. Compared to §7.1, we
intervene during LLM emission instead of after it, and we operate
on a type lattice rather than a string. Compared to §7.2, we
operate at the type-lattice level rather than at the grammar or
JSON-schema level, with dynamic per-step candidate projection (P3)
that no context-free grammar can express, and with concrete-receiver
preservation (P2) that no JSON schema can express. Compared to
§7.3, we use F-bounded-style type retention as a generator-time
guidance signal rather than as a developer-time correctness check.
Compared to §7.4, we contribute a typed language layer to an
existing ontology-platform architecture, replacing the role that
SPARQL or property-graph query languages have played with one
designed for LLM emission rather than human writing. The
combination — member-access-level type guarding, future-`this`-driven entity
retention, structured `GCPErrCode` repair, and the VirtualSet
interpreter's dual-path execution (SQL when the L1/L2/L3 tiers
cover all lambdas, bounded streaming as the completeness fallback)
— is what makes the §2 motivating example recoverable in three
rounds rather than failing silently at execution. None of the systems surveyed above attempts the same
combination. We do not claim a single piece of VirtualSet is
unprecedented; we claim the assembly is.

---

## 7.6 Substrate Requirements: A Comparative Matrix

The §1.1 substrate-requirements framing positions the paper's
central contribution as the identification of three properties
that the present-before-emit paradigm (§3) requires from its
substrate, together with a reference realisation that delivers
all three as zero-boilerplate intrinsics. To make the comparative
claim falsifiable rather than self-favouring, we restate the
properties as **architecture-agnostic acceptance criteria** —
phrased in terms of what the chain-author observes, not in terms
of how Outline + GCP implements them:

> **P1 (substrate-level operator naming).** *For any chain
> prefix, a finite enumeration of legally-appendable symbols
> exists, fully determined by schema declarations alone — no
> human-side documentation or external indexer required.*
>
> **P2 (entity-dimension retention).** *For any non-terminal
> operator applied to a receiver of concrete entity type E,
> the receiver type of the resulting expression remains E (or
> a subtype of E), automatically and without requiring the
> chain author to spell a self-type parameter, an F-bound
> generic, or any other type-system annotation.*
>
> **P3 (runtime candidate-closure projection).** *A
> program-readable API exists that, given any chain prefix at
> runtime, returns the type-checked legal-next-symbol set within
> an upper-bound latency budget of `100 ms` per call. The 100 ms
> threshold is the level at which the closure-presentation
> checkpoint becomes per-`.operator` rather than per-chain
> (§1.5).*
>
> **P4 (semantically-annotated members).** *Every declared
> member carries machine-readable, runtime-accessible metadata
> fields (synonyms, description, hint) delivered to the
> chain-author through the same call that returns the type —
> not through a separate documentation indexer.*

The P3 latency bound and the P4 "same-call delivery" requirement
are the two criteria that turn the comparison from qualitative
to falsifiable. A substrate passes P3 iff a programmer can write
the closure call and measure it at sub-100-ms; a substrate
passes P4 iff one API call returns both the type and the metadata
of a member. Other substrates may meet the qualitative spirit of
these properties (e.g., JSDoc *describes* members; a TypeScript
language server *projects* candidates) but fail the falsifiable
criteria: JSDoc requires an external indexer, language servers
are typically out of the sub-100-ms band for non-trivial
schemas.

For each substrate we evaluate each property against the
criteria above, and additionally record the boilerplate cost to
the chain-author and the interpreter-native status. The cost
dimension is decisive because any property the LLM has to spell
explicitly is a property the LLM will misspell.

| Substrate | P1 | P2 | P3 | P4 metadata | Boilerplate cost to LLM | Interpreter-native |
|---|---|---|---|---|---|---|
| **Outline + GCP (ours)** | ✓ intrinsic | ✓ intrinsic (future `this`) | ✓ intrinsic (`can_chain`) | ✓ intrinsic (synonyms / description / hint as schema declarations) | **none** | ✓ |
| TypeScript | △ via reflective `tsc` API | △ via F-bounded `<T extends Self<T>>` | ✗ no runtime projection | △ JSDoc (source-bound, not type-lattice-accessible) | high (`class C extends Stream<T, C>` per entity) | ✗ (needs ts-morph adapter) |
| Kotlin | △ via annotation processing | △ via F-bounded `<T : Foo<T>>` | ✗ no runtime projection | △ KDoc (same as JSDoc) | high (same shape as TypeScript) | ✗ (needs kotlinc-script driver) |
| Scala | △ via reflection / shapeless | △ via self-type `self: T =>` | ✗ no runtime projection | △ ScalaDoc (source-bound) | medium (self-types + path-dependent types brittle) | partial (Ammonite REPL) |
| Haskell | △ via `Data.Reflection` | △ via singletons / `DataKinds` | ✗ no runtime projection | △ Haddock (source-bound) | very high (expert-only) | ✗ |
| Java | △ via reflection | △ via F-bounded | ✗ | △ Javadoc (source-bound) | high | ✗ |
| LMQL \cite{beurerkellner2023lmql} / Outlines \cite{willard2023outlines} | ✗ (regex / FSA, not type) | ✗ | partial (per-token mask) | ✗ | n/a (different paradigm) | ✓ (token-level) |
| TypeChat \cite{microsoft2023typechat} | ✓ (TypeScript schema) | ✗ (single round-trip) | ✗ | △ JSDoc | medium | ✗ |
| RAT-SQL \cite{wang2020ratsql} / DIN-SQL \cite{pourreza2023dinsql} | partial (schema linking) | ✗ | ✗ | ✗ (exemplar-encoded, not schema-encoded) | n/a (prompt-time only) | ✗ |
| PICARD \cite{scholak2021picard} / Synchromesh \cite{poesia2022synchromesh} | ✗ (grammar, not type) | ✗ | partial (per-token) | ✗ | n/a | ✓ (decoder-level) |

Legend: ✓ provides as zero-boilerplate intrinsic; △ provides with
substantial boilerplate at the chain-author site; ✗ does not
provide.

The P4 column tracks **semantically-annotated members** (§3.1):
whether every legal member of the schema is accompanied by
machine-readable synonyms / description / hint metadata that
runtime tools can pull as part of the closure projection. The
distinction between ✓ and △ is critical for LLM-facing use:
JSDoc / KDoc / ScalaDoc strings exist for human readers but are
**source-bound** — they live in code comments and require an
external indexer (e.g., a language server) to surface them at
runtime. They are not accessible to the type-lattice projection
the LLM consults. Outline + GCP makes the metadata a
**first-class declaration in the schema**, retrievable by the same
call that retrieves the type — so the closure presented to the
LLM at every chain step (§3.4) includes the schema-attached
metadata without any extra indexer. This is the substrate
difference that makes the GCPErrCode.hint signal of §4.2 sourcable
from the schema rather than invented at runtime.

The matrix surfaces three observations.

**First, no mainstream typed language is in the ✓✓✓ row.** The
P3 column is the hardest gate: even substrates with strong
type systems (Haskell, Scala) lack a runtime `can_chain`
projection because their tooling is designed for static analysis
in IDE/CI workflows, not for LLM-runtime feedback. Implementing
P3 in TypeScript or Kotlin requires building a custom adapter
layer over the language's compiler API (ts-morph,
kotlin-compile-embeddable) that exposes incremental type-inference
results on partial code — engineering that is feasible but not
intrinsic, and not what the language designers optimised for.

**Second, the constrained-decoding line (LMQL, Outlines, PICARD,
Synchromesh, GCD) sits at a different point on the granularity
curve.** They guard at the token level, not the member-access
level; their candidate sets are regexes / CFG productions, not
type lattices; and they have no concept of receiver-dependent
projection (P2). We discussed the latency / granularity trade-off
in §1.5; the matrix above records the substrate-property
difference.

**Third, the prompt-engineering line (RAT-SQL, DIN-SQL, MAC-SQL,
ChatKBQA) does not provide any of the three properties as
*substrate*.** Schema awareness is delivered as a *prompt artefact*
— the schema is serialised into the system prompt and the LLM is
asked to attend to it. There is no closure presented at every
chain step; there is no entity-dimension retention; there is no
runtime feedback. These systems are positioned in §7.1 as
methodologically different from ours, but the substrate matrix
makes the distinction precise.

The matrix is not a claim of Outline's exclusivity, and we
invite the community to submit other substrates that pass the
four acceptance criteria above. The criteria are deliberately
falsifiable: for any candidate substrate, a program-readable
benchmark suite can verify P3's sub-100-ms latency, P4's
same-call metadata delivery, P1's schema-bounded enumeration,
and P2's automatic entity-dimension retention. We will treat any
substrate passing all four — whether realised in a typed
mainstream language with appropriate tooling layered on top, in
a different DSL, or in an entirely different paradigm — as a
peer realisation of the substrate-requirements claim.

A natural candidate worth a head-to-head evaluation in future
work is **TypeScript + Language Server Protocol + ts-morph**
plumbed into a chain-emitting agent. The LSP exposes type
information at incremental positions; ts-morph provides
programmatic AST navigation; F-bounded generics expressed with
explicit class subtyping can carry P2. Whether this stack meets
the P3 latency bound on non-trivial schemas, and whether the
required class-subtyping boilerplate is tolerable for LLM
generation, are empirical questions a future paper could answer
directly. If yes, the substrate-requirements claim of this paper
is corroborated by a second realisation; if no, the
boilerplate-cost column quantifies the gap.

The paper's contribution is therefore not "we are the only ones
who can do this" but **"we identify the substrate requirements
necessary for the present-before-emit paradigm, demonstrate the
first realisation that delivers all four as zero-boilerplate
intrinsics, and provide falsifiable criteria by which other
substrates can be evaluated."** This positioning is more
defensible than a we-are-first claim and is also, we believe,
the more useful one for the community.
