# Canonical Architecture & Naming Registry (single source of truth for all sections)

> **Status**: v1.0 — 2026-07-09, per the owner's component inventory. Every section and figure
> must use THESE names and THIS layering. Older drafts' deviations (naming, unshipped layers)
> are superseded.

## Naming registry (canonical)

| Canonical name | What it is | Notes / code anchor |
|---|---|---|
| **GCP — Generic Constraints Projection** | The inference methodology: builds constraints of four kinds — `declared_to_be`, `extend_to_be`, `has_to_be`, `defined_to_be` — on generic outlines, and **projects** them when actual parameters arrive | OWNER-DEFINED expansion: **Generic Constraints Projection**. Older drafts' "Generalized Constraint Propagation", "Generalized Constraint Projection", and "Generic Constraint Projection" are superseded. Separate paper formalizes GCP + inference-capability comparison; THIS paper cites it as a building block. Code: `gcp` repo, `Genericable.addDefinedToBe/…`. Architectural consequence (§10.2): `can_chain(prefix, principal)` may intersect type-legal members with authorized members for pre-execution NL2SQL access control — not a measured security claim. |
| **OEM** | Structural matching type system — the `is` relation deciding what satisfies an outline | GCP's structural compatibility mechanism; cited from the GCP paper. |
| **Outline** | The language designed to exhibit GCP's capabilities; hosts the stream grammar | `outline` repo |
| **future `this`** | Outline's fix for the **stream-inheritance chain-broken problem**: stream operators can be extended without losing the subtype through the chain (`base.map` returns the extended subtype) | Enables VirtualSet's operator algebra to be inherited by every entity collection |
| **System Outline** | The shared Outline declaration loaded for every world: the VirtualSet algebra, grouping/aggregation carriers, terminal operators, and shared type rules | Authoritative typed program text; defines the reusable language surface, not a tenant's data model |
| **World Outline** | The live Outline declaration for one ontology world: collections, entity fields, typed edges, actions, glossary/description metadata, and value samples where supplied | Authoritative typed program text; GCP checks an emitted expression against this live world |
| **Global Recipe** | Shared, non-authoritative generation guidance for all worlds: complete-expression form, evidence use, answer shape, repair discipline, and terminal selection | Helps semantic construction; cannot make an illegal member or action legal |
| **World Recipe** | Non-authoritative, world-specific guidance for local conventions, naming, aggregation grain, and answer shape | Frozen/ablated in the evaluation; separate from typed schema authority |
| **VirtualSet Expression** | The Outline **stream-grammar DSL** for ontology traversal and action execution | One expression is parsed and inferred by GCP, then interpreted by GCP2SQL or GCP2Stream |
| **GCP2SQL** | The read-chain interpreter: compiles a type-clean chain to one set-oriented SQL statement | Code: `GCPToSQL` (translation tiers; IN(SELECT…) correlation forms) |
| **GCP2Stream** | The stream interpreter: bounded in-memory execution over world entities | Code: Outline interpreter + LazySet/StreamSet runtime. Primary engine for ACTIONS; fallback for the complex read tail |
| **Parity oracle** | The test oracle pinning GCP2SQL ≡ GCP2Stream on the operator-composition space | Code: `SoundnessParityTest` — the architecture's central guarantee: two engines, one semantics |
| **Entitir** | The ontology world platform: worlds (entities/edges/collections), repository, event bus, listeners | `entitir` repo |
| **Actualization gate** | World mutations emit `EntitirEvent`s; external listeners decide whether the REAL world executes the simulated decision | Code: `MemoEntityValue` (emits), `BusinessListener`, `IntegrationRule`; deployed listener: decision-reactor |
| **AIP loop** | The LLM-facing loop: schema-as-code context → one-shot generation → GCP type-check → token-anchored error feedback → bounded repair | Code: `AIPDecisionOrchestrator` (lean one-shot). Measured: 84.3% zero-repair, remainder repaired ≤2 rounds |

## LLM Context Architecture

The prompt is deliberately layered. It must not collapse type authority into prompt guidance:

```text
System Outline + Global Recipe
    shared across worlds

World Outline + World Recipe
    specific to one live ontology world

+ question + benchmark/deployment evidence + value dictionary
    specific to one request
```

The **System Outline** and **World Outline** are authoritative typed program text. The model
reads them and GCP enforces them. The **Global Recipe** and **World Recipe** are
non-authoritative guidance: they can help choose a semantically appropriate legal expression,
but cannot make an invented field, edge, receiver, or action legal. This separation is essential
to the evaluation: the BIRD world outline carries mechanical structure and official glossary
metadata; recipes are disclosed, frozen on the development split, and ablated. The SQL
comparator receives the matched official glossary source but has no typed Outline against which
to check an expression.

## The layered architecture (top-down)

```text
System Outline + Global Recipe    World Outline + World Recipe
          │                                   │
          └──────── question + evidence + values ───────┐
                                                         ▼
L5  AIP LOOP: one-shot VirtualSet-expression generation → bounded repair
                                                         │
L4  LANGUAGE: Outline; VirtualSet algebra; future `this`│
                                                         ▼
L3  INFERENCE: GCP (+ OEM) checks the expression against the live World Outline
                                                         │
                                                         ▼
L2  EXECUTION:  READ — GCP2SQL where translatable; GCP2Stream for the complex tail
                WRITE — GCP2Stream by design, with receiver-bound guarded actions
                PARITY ORACLE pins the two read implementations
                                                         │
                                                         ▼
L1  SIMULATED ONTOLOGY WORLD: entities · typed edges · repository state
                                                         │
                                                         ▼
L0  ACTUALIZATION GATE: typed change event → external listener → approve or veto
```

SQL is an execution strategy for a type-clean **read**; it is not the stage after an ontology
world or the language of decisions. VirtualSet is the LLM-facing IR; GCP2SQL plugins lower the
same expression to concrete engines, so exemplars need not encode dialect SQL. The same
VirtualSet expression substrate serves both chains.
A world may be provisioned or reconciled from external systems in deployment, but this paper does
not claim a closed-loop synchronization, digital-twin fidelity, CQRS, or event-sourcing result.

Mermaid source for the paper figure (fig-architecture):

```mermaid
flowchart TB
    subgraph CTX["LLM context"]
      SYS["System Outline + Global Recipe"]
      WORLD["World Outline + World Recipe"]
    end
    REQ["Question + evidence + values"]
    CTX --> REQ
    REQ --> P
    P["L5 AIP loop<br/>generate complete VirtualSet expression"] --> L4
    L4["L4 Outline / VirtualSet expression"] --> GCP
    GCP{"L3 GCP checks against<br/>live World Outline"} -- "token-anchored error + closure" --> P
    GCP -- "type-clean expression" --> SQL
    SQL["L2 GCP2SQL<br/>translatable reads"] --> STRF
    subgraph STRF["GCP2Stream"]
      STR["complex read tail"]
      ACT["receiver-bound action"]
    end
    SQL <-. "parity" .-> STR
    STRF --> W[("L1 simulated ontology world")]
    W -- "typed change event" --> GATE["L0 external actualization gate"]
    GATE -- "approve" --> REAL["real-world effect"]
    GATE -- "veto" --> STOP["no external effect"]
```

## The two-chain summary sentence (use verbatim in §1/§4)

> System and World Outlines give the model a live typed language and world; Global and World
> Recipes provide non-authoritative semantic guidance. A question's answer and the decision that
> follows it are the same checked VirtualSet expression: reads use SQL where translatable and are
> measured against direct SQL generation; writes execute in the guarded stream interpreter inside
> a simulated world, where pre-execution type guarding plus event-gated actualization are the
> required protections.

## What each layer's EVIDENCE is (so no section over-claims)

| Layer | Evidence in this paper |
|---|---|
| L5 repair loop | 84.3% zero-repair / remainder ≤2 rounds (measured, held-out) |
| L3+L4 target quality | BIRD held-out 1072: final reasoner fairness audit +4.0pt vs glossary+repair/voting SQL, p=0.00117; chat/plain-SQL checks are supporting references |
| L2 read | SQL-mode majority (exact census deferred — 08b R5-bis); parity oracle; zero mis-computed type-clean expressions |
| L2 write | ExperimentD: 20/20 hallucinated bodies intercepted, 0/10 FP, 2.4s mean / 2.2s median |
| L1+L0 | deployed architecture — §7 qualitative case study ONLY (no benchmark claim) |
| GCP itself | CITED — its formalization + inference-capability comparison is the separate GCP paper |
