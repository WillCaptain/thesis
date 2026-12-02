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
