# 8. Conclusion

> Status: **DRAFT 2.1** — 2026-05-15. ~430 words / ~0.5 page TOSEM.
> Owner: paper-virtualset session.
> Recast 2026-05-15 to lead with the substrate-requirements
> contribution. Scope is structured query generation (NL2SQL);
> decision over the same substrate is a sequel-paper topic
> (§1.3 fifth non-claim). Headline numbers remain placeholders
> pending the §6 experiment redesign.

We have argued, identified, and demonstrated. We **argued** that
the prevailing mental model for type-guarded LLM code generation —
*prompt better and validate harder after the fact* — leaves room
for a failure mode that silently corrupts LLM-driven analytics in
production today: queries that parse, execute, and return concrete
numbers that are wrong. We **identified** three substrate
requirements — P1 schema-bounded operator naming, P2 entity-
dimension retention through chains, P3 runtime candidate-closure
projection — and argued informally that the three properties is jointly
necessary and sufficient for hallucination-free LLM × ontology
navigation in the synchronous structured-query regime.
We **demonstrated** the first substrate to provide all three as
zero-boilerplate intrinsics: Outline + GCP, presented through the
user-visible **VirtualSet** abstraction together with the agent
loop and the VirtualSet interpreter's dual-path execution model
(SQL when the `GCPToSQL` L1/L2/L3 translation tiers cover all
lambdas, bounded streaming via the GCP interpreter when they do
not). The same substrate carries the converged-chain validity
guarantee of §4.4 (100 % or explicit reject), the convergence
bound of Corollary 4.2 (`O(L · log M)`), and the §7.6
substrate-matrix advantage over mainstream typed languages whose
F-bounded generics and self-types simulate one or two of the
three properties at significant boilerplate cost.

The paradigm-level move that distinguishes this work is the
inversion from **validate-after-emit** to **present-before-emit**.
The dominant approach in type-guarded LLM code generation is
reactive — the LLM emits, a checker validates post hoc, an error
returns, the LLM retries. We inverted this: the type engine
computes the legal next-member closure on the current receiver
and presents it to the LLM at every chain step; the LLM picks
from inside the closure. Hallucinated members never appear in
the prompt, so they have no surface area through which to enter
the chain. The reframing converts an empirical question ("how
good is your post-hoc checker?") into a structural one ("does
your substrate satisfy the three properties?"). A type-clean
chain is executed by the VirtualSet interpreter (§5) via a
dual-path model: a single SQL statement when the L1/L2/L3
translation tiers cover the chain, or a bounded streaming
fallback when they do not. Both paths preserve the chain's
denotation (Claims 5.1 / 5.2) and agree with each other
(Claim 5.3), so the substrate's correctness guarantee survives
end-to-end regardless of which path executes.

We see five open questions. **First**, how does VirtualSet scale
to schemas with hundreds or thousands of entities, where the
candidate closure at any chain step grows accordingly? The current
`can_chain` implementation is linear in the schema's symbol count;
richer indexing structures may be necessary at the larger end.
**Second**, can the substrate be reproduced in a mainstream typed
language — TypeScript with reified F-bounded generics, Scala with
disciplined self-type usage, Kotlin with annotation-processor-
generated F-bounds — and at what residual boilerplate cost to the
LLM-facing API? A successful port would empirically corroborate
the substrate-requirements framing of §7.6. **Third**, can the
agent loop's structured feedback be combined with fine-tuning to
reach a regime where convergence is one-shot? §5.5 deliberately
excluded fine-tuning to isolate the type-guard's contribution, but
the two are likely complementary. **Fourth**, the three properties
P1/P2/P3 is sufficient for the synchronous structured-query
setting evaluated here; the same substrate is conjectured to
support operational decision (action and policy selection within
the ontology world's authority layer), but a full demonstration —
including a decision-specific evaluation methodology, since
decisions lack the ground-truth structure of returned numbers —
is left to a sequel paper. Streaming pipelines and multi-modal
LLM agents may additionally demand a fourth substrate property
the current framework does not name; whether such a P4 exists,
and what shape it would take, is an interesting question for
future work. **Fifth**, the deployment-layer error-driven
contrastive-exemplar library introduced in §4.6 raises
longitudinal questions a single-snapshot benchmark cannot answer:
(a) How fast does Phase A starting-collection accuracy improve
as the library accumulates over weeks and months of deployment?
(b) Does the library size saturate at a bounded number of
canonical error patterns per ontology, or does it grow
unboundedly with the diversity of analyst questions? (c) How do
exemplars age as the ontology evolves — when a declaration is
renamed or a synonym added, what fraction of the library becomes
stale and what proportion of staleness requires manual review
versus mechanical update? A multi-month longitudinal study with
a production deployment would be the right instrument; we leave
it to future work and note that the question is, in spirit,
about *what an LLM-driven analytics system learns from its own
mistakes over time* — a question the SE community has the right
methodological tools to answer.

The open-source artefact — the Outline language, the GCP type
engine, the Entitir ontology platform, the world-one agent OS, the
Entitir-Anon benchmark, and the reproducibility package — is
pinned at the tagged commit cited in §1.2 and is available for
inspection and re-execution. We invite the community to test the
substrate-requirements framing against alternative substrate
implementations and to extend it beyond the navigation regime.
