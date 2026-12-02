# 3. VirtualSet: The Reference Realisation of the Substrate Requirements

> Status: **DRAFT 2.0** — 2026-05-15. ~4400 words / ~5 pages TOSEM.
> Owner: paper-virtualset session.
> Recast 2026-05-15 from "VirtualSet Design" to a substrate-
> requirements-first treatment. Trinity P1/P2/P3 from §2.5 is
> elevated to "necessary substrate properties for any LLM × ontology
> navigation system"; Outline + GCP is the *reference realisation*,
> not the *unique enabler*.
> Treats GCP, OEM, and future `this` as imported building blocks
> (cited, not reformalised \cite{author2026gcp, author2026outline}).

This section advances three coupled claims. First, that the
three properties P1/P2/P3 introduced in §2.5 is the **minimal set of
substrate properties** any LLM × ontology navigation system must
provide. Second, that mainstream typed languages provide at most
one or two of them as zero-boilerplate intrinsics (the
substrate-comparison matrix in §7.6 documents this in detail).
Third, that **Outline + GCP is the first substrate to provide all
three intrinsically, F-bound-free, and interpreter-native**, and
that VirtualSet is the user-visible abstraction the substrate
exposes for the navigation use case. The first claim is the
PL-side contribution; the second is the comparative claim that
makes the first non-vacuous; the third is what the rest of the
paper hangs on.

**Why these three properties under our paradigm.** A careful
reader will ask whether the three properties P1/P2/P3 are minimal
and complete. We address both questions, but we want to be
explicit about a scope condition: the necessity arguments below
apply to **the present-before-emit paradigm we propose**, not to
arbitrary anti-hallucination architectures for LLM-driven
ontology queries. Other paradigms (validate-after-emit with
post-hoc binding, generate-then-bind with grammar-level
constrained decoding, retrieval-augmented schema injection, …)
could exhibit different necessity profiles; this paper does not
make a universal-necessity claim across paradigms. Within
present-before-emit, the three properties are jointly necessary
and sufficient in the senses we now make precise.

*Necessity of P1 within present-before-emit (schema names every
legal operator).* If the candidate vocabulary at any chain step
has no schema-bounded upper bound — i.e., the LLM is free to
invent identifiers — then the navigator cannot present a finite
closure, and the present-before-emit protocol of §3.5 collapses
into validate-after-emit. The substrate then provides no leverage
beyond what a post-hoc checker provides, and Invariant 4.0 (§4.4)
loses its by-construction status. P1 is therefore necessary for
the paradigm.

*Necessity of P2 within present-before-emit (chains preserve
entity dimension).* If a chain like `Employees.filter(...)`
collapses to the parametric base type `VirtualSet<a>` after the
first non-terminal operator, the candidate closure at the next
step is the VirtualSet algebra alone, with no Employee-specific
edges or fields. An LLM that needs `e.assignedLaptop()` next has
no way to find it in the closure and will *invent the identifier*,
which is precisely the hallucination class §2.2 demonstrates. P2
is therefore necessary for the paradigm.

*Necessity of P3 within present-before-emit (runtime closure
projection).* If the candidate set is drawn from the static type
alone, with no runtime consultation, operators that are
statically legal on the receiver but illegal in the current chain
state — most prominently, any operator after a terminal — are
admitted into the closure. The chain ends ill-typed. P3 is
therefore necessary for the paradigm.

*Sufficiency within present-before-emit.* The §3.5 integration
argument shows that the intersection of the three closures
(schema-bounded, entity-preserved, runtime-projected) is precisely
the well-typed candidate set at any chain step. Any candidate the
navigator admits is type-clean by construction. The §4.4
Invariant 4.0 follows.

*Other paradigms are out of scope.* A generate-then-bind
architecture that emits the full chain then checks it against the
schema would correctly catch FIELD_NOT_FOUND without P3 (because
the binding step inspects the static schema, not a runtime
closure). Such an architecture trades the by-construction nature
of present-before-emit for a different cost profile (no
per-chain-step latency overhead but larger correction loops on
failure). We do not claim our three properties are necessary
*there*; we claim they are necessary for *our* paradigm. §7.1
discusses generate-then-bind systems (DIN-SQL, MAC-SQL,
ChatKBQA) and §6 reports head-to-head accuracy on the same
benchmarks.

*No fourth property is required for the navigation regime under
this paradigm.* Streaming pipelines, multi-modal LLM agents,
and other extensions may require additional properties; §8 lists
this as future work under "is there a P4?". For the synchronous
structured-query regime of this paper, P1/P2/P3 is complete
under present-before-emit.

**The substrate-requirements framing changes how the rest of §3
is read.** Each subsection below is not "here is how we did X" but
"here is how Outline + GCP delivers substrate property X without
the F-bounded boilerplate that mainstream languages demand". The
emphasis on absence-of-boilerplate is what makes the reference
realisation usable by an LLM in zero-shot generation: any
substrate property the LLM has to spell explicitly (e.g., the
F-bound parameter in `class Employees extends VirtualSet<Employee,
Employees>`) is a substrate property the LLM will misspell.

**Outline plays a dual role throughout this paper.** Outline is
the language in which the ontology is *declared* (entity types,
fields, edges, action signatures), and it is also the language
in which queries against the ontology are *emitted* — by human
analysts and by LLMs alike. There is no distinct ontology-
description format and no distinct query language; both are
fragments of the same Outline program against the same GCP type
lattice. This unification is
what turns a static schema into a *navigable ontology world*:
when the LLM stands at a particular chain step, the type engine
consults *the same declarations* that the ontology platform
consulted at load time, and exposes the legal next-member closure
on the receiver. The LLM picks from that closure; the type
lattice never sees an emission outside its declared vocabulary,
because no such emission is ever presented as a candidate.

We organise the section so that each subsection is traceable to a
specific prerequisite, and so that a reader who wants only the
headline can read §3.1, §3.3, §3.4, and §3.5 — the four subsections
that anchor the three properties — and skip the elaborations.

The reader should keep the running example from §2 nearby; we return
to it in §3.6 to validate that the constructed abstraction catches the
errors observed in §2.2 at the prerequisite layer responsible for each.

| Prerequisite from §2.5 | Subsection that pays it off |
|---|---|
| **P1** — schema names every legal operator | §3.1 + §3.2 |
| **P2** — chain preserves entity dimension | §3.3 |
| **P3** — runtime knows which operators are currently legal | §3.4 |
| Integration of P1+P2+P3 into a single present-before-emit navigator | §3.5 |
| Two protocols: ontology-internal navigation vs ontology-external code | §3.6 |
| Validation against the §2 running example | §3.7 |

---

## 3.1 Abstraction and Operator Algebra (pays P1)

VirtualSet is a parametric outline declared once in Outline and shared
across every entity collection in the ontology:

```outline
outline VirtualSet<a> = {
  data:        [a],

  // non-terminal operators — return another VirtualSet
  filter:      (a -> Bool)     -> this{ data = data.where(...) },
  map:         <b> (a -> b)    -> VirtualSet<b>,
  order_by:    <k> (a -> k)    -> this,
  order_desc_by: <k> (a -> k)  -> this,
  group_by:    <k> (a -> k)    -> VirtualSet<Group<k, a>>,
  take:        Int             -> this,
  join:        <b, k> (VirtualSet<b>, a -> k, b -> k)
                               -> VirtualSet<(a, b)>,

  // terminal operators — return scalars, lists, or entities
  count:       ()              -> Int,
  sum:         (a -> Decimal)  -> Decimal,
  avg:         (a -> Decimal)  -> Decimal,
  first:       ()              -> a,
  to_list:     ()              -> [a],
  materialise: ()              -> [a]
};
```

The declaration is short and exhaustive. The total operator count is
small — fewer than twenty in our reference implementation — and every
operator's signature is visible to any tool that loads the schema.
**There is no extra-linguistic operator catalogue that can drift from
the declaration**: the schema is authoritative.

### Entity inheritance

Every entity type in an Entitir ontology is declared as a
specialisation of VirtualSet that adds (a) the entity's fields and
(b) the entity-typed edges declared on it:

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

Two consequences follow from this inheritance pattern. First, the
identifier `employees` (a top-level VirtualSet<Employee> registered in
the ontology platform) acquires the full algebra of VirtualSet
automatically: `employees.filter(...)`, `employees.count()`,
`employees.order_by(e -> e.age)` are all well-typed by construction.
The LLM does not need to remember that filter is a method on Employee;
it follows from the inheritance. Second, the entity-specific fields
and edges enrich the candidate set at every chain step: after
`employees.filter(...)`, the candidate symbols include `assignedLaptop`
in addition to the inherited algebra. We return to this point in §3.3
when we discuss why future `this` is what keeps `assignedLaptop`
reachable.

### Three classes of operator

We group the operators of VirtualSet into three classes — a
classification that drives the agent loop's behaviour in §4 and the
SQL compiler's behaviour in §5.

**Non-terminal operators** (filter, map, order_by, group_by, take,
join) accept a VirtualSet and produce another VirtualSet. They
accumulate symbolic structure but never trigger I/O. A chain of
non-terminal operators is a *typed expression tree* that the type
engine can validate without ever touching the database.

**Edge-navigation operators** are generated from the relations
declared on the entity. For `Employee` with `assignedLaptop: Laptop`,
the runtime synthesises the operator `assignedLaptop: Employee →
Laptop` (or `Employee → VirtualSet<Laptop>` for one-to-many relations,
disambiguated by the relation's cardinality annotation). Edge
operators are technically non-terminal — they continue the chain —
but their distinguishing feature is that they *change the receiver
entity type*. This is the precise point where P2 becomes essential
(§3.3).

**Terminal operators** (count, sum, avg, first, to_list, materialise)
return scalar, single-entity, or list types — values that the chain
cannot continue to operate on with VirtualSet operators. Their
firing is the trigger for the VirtualSet interpreter's
dual-path execution (§5). The transition from VirtualSet to its
terminal result is the single point at which the type engine
"discharges" the typed expression tree to the interpreter — which
in turn executes it as either a single SQL statement or a bounded
streaming computation, depending on whether each lambda's body
lies inside the L1/L2/L3 SQL-translation tiers (§5.2.1).

### Schema metadata: synonyms, descriptions, hints

P1 in its minimal form says "every legal operator is named in the
schema". A naive reading would treat the schema declaration as a
set of typed identifier slots and nothing more. In practice the
LLM that consults the schema benefits from more — the schema
declarations carry **semantic metadata** for every collection,
field, edge, and action. This is not a deviation from the
declarative philosophy; it is an extension of the *same* artefact.

Three classes of metadata are attached to every declared member:

```outline
outline Employees = VirtualSet<Employee> {
  // ── members ─────────────────────────────────────────────────────
  // (every field / edge / action declared as before)
  // ── metadata ────────────────────────────────────────────────────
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
  status: String {
    __synonyms__:    ["employment_status"],
    __description__: "One of {active, on_leave, terminated}",
    __hint__:        "an 'active employee' means status == 'active'
                      AND hireDate <= today"
  },
  assignedLaptop: Unit -> Laptop {
    __synonyms__:    ["work_device", "company_laptop"],
    __description__: "Laptop currently issued to this employee",
    __hint__:        "null target if no laptop is currently issued"
  }
};
```

The three classes serve distinct purposes:

- **`__synonyms__`** is a vocabulary alias list — natural-language
  terms a user might use to refer to the member. Phase A consults
  this list when matching NL nouns to collections (§4.1); Phase C
  presents synonyms alongside the canonical member name in the
  closure (§3.4). Synonyms do not influence type-checking; they
  only widen the input vocabulary the LLM can recognise.
- **`__description__`** is a one-line natural-language gloss on
  what the member denotes. It accompanies the member in every
  closure presentation, giving the LLM grounding for what the
  field or edge means semantically.
- **`__hint__`** is a domain-grounded constraint or convention
  attached to the member — retirement age, what counts as
  "active", how nulls should be interpreted. Hints are the source
  the `GCPErrCode.hint` field draws from when a rejected emission
  triggers a structured repair signal (§4.2): the hint shown to
  the LLM is the schema-declared hint, never invented at runtime.

**This metadata extension is itself a substrate property.** P1's
proper form is therefore: "every legal operator is named in the
schema, and every named operator carries semantic metadata
sourcable to the schema declaration". The substrate-comparison
matrix in §7.6 records that mainstream typed languages with
docstring conventions (TypeScript JSDoc, Java Javadoc, Scala
ScalaDoc) provide *something like* `__description__` but
**bind it to source-code documentation rather than to the
runtime type lattice** — the closure presented to an LLM
inspecting a TypeScript type does not have programmatic access
to JSDoc strings unless an external indexer is built. Outline's
metadata is **first-class on the type lattice**, retrievable by
the same call that retrieves the member's type.

We assume throughout the rest of this paper that ontology
declarations are correctly authored: synonyms accurately list
the NL aliases, descriptions accurately gloss the member, hints
accurately record domain conventions. The schema-authoring
discipline is a separate research and engineering concern that
falls outside this paper's scope; the substrate-requirements
claim assumes the ontology designer has done their part. §8
returns briefly to "ontology metadata stewardship" as a
production-ops concern.

### Why this pays P1

Every operator the LLM might want to emit is declared in exactly
one place — the VirtualSet outline plus the entity-specific
extensions, each carrying its synonyms, description, and hint.
The LLM cannot invent an operator name that is not in the union
of those declarations. The type engine rejects every other
identifier. This is the static half of the prerequisite; §3.4
supplies the runtime half.

---

## 3.2 Lazy Semantics (pays P1)

Non-terminal operators do not execute. They construct.

A VirtualSet expression is, at every prefix, a typed AST whose leaves
are the original collection identifier and whose internal nodes are
operators with their lambda arguments. The AST is fully described by
the operator signatures from §3.1; nothing about it requires
inspecting the database, the LLM's prompt history, or anything outside
the type lattice.

Two consequences follow.

**The type engine can validate any prefix without executing.** A
half-written chain `employees.filter(e -> e.age >= 65)` is a
well-formed `VirtualSet<Employee>` regardless of whether any employee
in the database is over 65. Validation is a purely symbolic operation
over the AST and the type lattice; the LLM's next-token candidates
(see §3.4) are computed from that AST alone.

**The agent loop can abort at any point with no database side
effects.** This matters more than it sounds. The §2.2 baseline failure
mode — a wrong Cypher query that *succeeds* against the database —
has a structural analogue in VirtualSet: a chain that passes the type
engine could, in principle, still encode the wrong business question.
But because no chain ever touches the database until a terminal
operator fires, the agent loop can iterate, the analyst can inspect,
and the executive can sign off on the *typed expression* before any
SQL is generated. Lazy semantics give us a natural rollback point;
they also ensure that the type engine is the only authority that has
fired before any committed query reaches the database.

The transition from lazy to eager is sharp and explicit. When a
terminal operator's call node is reached in the AST, the entire
prefix is handed to the VirtualSet interpreter (§5). The
interpreter examines each lambda in the chain via the `GCPToSQL`
translation helper: if every lambda is within the L1 ∪ L2 ∪ L3
SQL tiers, the chain executes as a single SQL statement; if any
lambda falls through, the interpreter bounded-materialises the
source and evaluates the remainder via the GCP interpreter (the
streaming path, §5.2.3). Either way, by the time anything
executes, the chain has paid for itself in the type engine.

---

## 3.3 Type Retention via Future `this` (pays P2)

The single property that makes VirtualSet different from any prior
type-safe fluent algebra — LINQ-to-SQL, jOOQ, QueryDSL, Java Stream,
Spark Dataset — is that the receiver entity type is preserved
through every chain step. Specifically: after `employees.filter(e ->
e.age >= 65)`, the expression has type `VirtualSet<Employee>`, not
`VirtualSet<a>`. The `Employee`-specific edges and fields remain in
scope as candidate symbols for the next operator.

We do not prove this property. The Outline `this{...}` mechanism, the
GCP four-dimensional constraint lattice that supports it, and the
soundness of the resulting subtyping behaviour are all established
in the GCP paper \cite{author2026gcp} (§3.4, §3.6) and the Outline
language reference \cite{author2026outline}. The contribution of this
section is to explain what the property buys us in the LLM-generation
setting, and to fix the vocabulary the rest of the paper uses.

### The mechanism in one paragraph

Every Outline operator is declared with the syntax `... -> this{...}`,
where `this` refers to the *receiver*'s concrete type at the call site,
not the type at which the operator was declared. When `filter` is
inherited from VirtualSet into Employee, the `this{...}` return form
binds `this` to `Employee` at every call where the receiver is an
`Employee`. The GCP engine — specifically, the projection rule of
§3.6 of the GCP paper — propagates this binding through every
subsequent chain step. A chain of length `n` therefore preserves the
concrete receiver type at every of its `n` positions.

### Why P2 is necessary, not optional

Strip future `this` away and the type lattice loses information at
every operator. After one filter, `VirtualSet<Employee>` collapses to
`VirtualSet<a>`. The candidate symbols at the next position contract
to the VirtualSet algebra alone — the entity-specific edges and fields
disappear. The LLM, prompted to write the next chain step, is told
that `.assignedLaptop()` is not a valid candidate. It then hallucinates
something it has seen in training — perhaps `.devices()` — and the
agent loop catches *that* error, but the loop's repair candidate set
no longer contains the truth. Convergence is no longer guaranteed,
because there is no monotonic descent into a candidate set that
contains the correct symbol.

P2 is the reason the §2.3 trace converged in three rounds rather than
diverging. The ablation in §6 (A1: no-future-this) measures the
empirical price of removing P2 and confirms that the convergence
guarantee of §4.4 fails without it.

### Brief positional comparison

| Mechanism | Domain | Where it falls short of P2 |
|---|---|---|
| F-bounded polymorphism | OO type systems | Requires the chain-author to write `<T extends Self<T>>` explicitly; LLM cannot generate this fluently |
| Scala / Rust `Self` | Trait / class self-types | Requires the chain-author to thread `Self` through generics; ergonomics fail in deep chains |
| TypeScript `this` type | Method chains | Works for static code; does not extend to inheritance through new operators declared post-hoc |
| Outline future `this` | LLM generation guidance | Works zero-effort by construction; the LLM never sees self-types in the prompt |

### 3.3.X Why F-Bounded Generics and Self-Types Are Not Substitutable

Mainstream typed languages can *simulate* P2 with sufficient
boilerplate; they cannot *deliver* P2 for LLM-generation purposes.
The distinction matters because the simulation cost is paid by the
chain author — in our setting, the LLM — and an LLM that has to
spell F-bound parameters in its emitted code will misspell them.

**TypeScript.** The `this` type \cite{bierman2014typescript}
preserves the receiver type across method chains but breaks under
parametric generalisation: a `Stream<T>` whose `filter` returns
`this` will lose `T`-specific edges if the chain navigates through
a generic operator. The only way to retain entity-specific edges
on `Employees.filter(...)` is to declare
`class Employees extends Stream<Employee, Employees>` —
F-bounded \cite{canning1989fbounded} parameter `Employees` at the
subclass site. Every entity collection in the ontology requires
this declaration; every fluent method in `Stream` requires correct
F-bound propagation. An LLM cannot generate these declarations
zero-shot; they must be authored once per entity and the LLM
queries against them. Outline's future `this` makes the
declaration unnecessary in the first place.

**Kotlin.** Same shape as TypeScript: F-bounded generics via
`<T : Foo<T>>`. The ergonomics are arguably better in Kotlin
(class-level type-parameter inference is stronger), but the
LLM-side cost is identical: the LLM either receives the F-bounded
class declarations as part of the schema prompt (which inflates
token budget at every call) or cannot extend a chain past one
non-terminal step into entity territory.

**Scala.** `this.type` is the closest to future `this` in spirit;
self-type annotations (`self: T =>`) approximate the entity-
preservation behaviour. The cost is well-known in the Scala
community: self-types interact badly with path-dependent types and
type inference; many production Scala codebases (e.g., Spark) have
deliberately *removed* self-type annotations from their public
APIs because they produce inscrutable inference errors. Layering an
LLM generation path on top of Scala self-types compounds the
problem — the LLM emits chains the type inferer cannot reconstruct.

**Haskell.** Type-class hierarchies plus the `singletons` library
or `DataKinds` extension can encode entity-specific operations on
a parametric stream type, but the resulting declarations are
expert-only and several orders of magnitude more verbose than
their Outline counterparts. An LLM that has been zero-shot prompted
with the Haskell type signatures will produce ill-typed code in
the majority of attempts.

**Why Outline future `this` is not "yet another self-type
mechanism".** It is the only one of these mechanisms that is
**declaration-free at every call site**. The chain author —
human or LLM — writes `employees.filter(e -> e.age >= 65)
.assignedLaptop()` without any F-bound parameter, self-type
annotation, type-class instance, or singleton import. The type
engine reconstructs the receiver type as `VirtualSet<Employee>`
because future `this` is implicit in Outline's declaration
semantics, not a feature the user opts into. The substrate
property P2 is therefore *intrinsic and zero-boilerplate* in
Outline, whereas in TypeScript/Kotlin/Scala/Haskell it is
*opt-in and verbose*. The §7.6 substrate-comparison matrix
records this as the structural distinction.

Full discussion of related self-type mechanisms is deferred to §7.3.

---

## 3.4 `can_chain` and Runtime Completion (pays P3)

P1 ensures every legal operator is named somewhere in the schema. P2
ensures that, in principle, the LLM can chain into entity-specific
operators after an arbitrary number of non-terminal steps. Neither
property answers the question: at *this specific chain prefix*, in
*this specific runtime state*, *which operators are currently legal*?

The static schema cannot answer that question. Consider the chain
`employees.filter(e -> e.age >= 65).count()`. After `.count()`, the
expression has type `Int`, a scalar. No further VirtualSet operator
is legal. But the entity-specific edges of `Employee` are still
visible in the static schema; an LLM that consults only the schema
will be tempted to continue with, say,
`.count().assignedLaptop()` — a chain that terminates the type
expression and then attempts to navigate from a scalar. The error
class `TERMINAL_AFTER_TERMINAL` (§4.2) captures this case.

### Definition

We define `can_chain` as a function from chain prefixes to candidate
operator sets *enriched with the §3.1 schema metadata*:

> `can_chain(prefix) = { (op, synonyms_op, description_op, hint_op)`
> ` | op's receiver type matches the inferred type of prefix in the`
> ` current GCP lattice state, and the metadata fields are sourced`
> ` from op's schema declaration }`

The function consults the entire chain prefix, not just the originally
declared receiver type. It walks the AST built from the prefix, runs
the GCP projection (\cite{author2026gcp} §3.6) to obtain the prefix's
inferred type, intersects the operator catalogue (P1) with the
operators legal at that inferred type, and attaches each operator's
declaration-side metadata (synonyms, description, hint) to the
returned record. The result is delivered to the LLM as a structured
list at the moment the LLM is about to emit its next chain step.

### Implementation

In our reference stack, `can_chain` is the host-facing projection of
`EvalExpressionTool` in `entitir/aip`. The tool is invoked by the
agent loop after every successful type-check pass; its return value
flows directly into the next prompt (§4.3). The tool's static
counterpart, `GetMembersTool`, returns the union of fields, edges,
and inherited operators on a given entity type — the *static*
candidate set, similarly enriched with metadata from each member's
declaration. Both tools coexist: the static tool is used at chain
start to seed the LLM's vocabulary; the runtime tool is used at every
subsequent step to narrow the vocabulary to currently-legal symbols
only.

### What the closure presented to the LLM actually contains

To make the metadata enrichment concrete, the closure presented at
the chain step `employees.filter(e -> _)` (immediately after the
filter opens its lambda body, receiver `e : Employee`) is:

```json
{
  "chain_prefix":  "employees.filter(e -> _)",
  "receiver_type": "Employee",
  "lambda_param":  "e : Employee",
  "candidate_closure": {
    "fields": [
      {
        "name":        "age",
        "type":        "Int",
        "synonyms":    ["years_of_age"],
        "description": "Age in full years on today's date",
        "hint":        "retirement threshold = 65 inclusive; NOT 'years of service'"
      },
      {
        "name":        "status",
        "type":        "String",
        "synonyms":    ["employment_status"],
        "description": "One of {active, on_leave, terminated}",
        "hint":        "'active' means status == 'active' AND hireDate <= today"
      },
      {
        "name":        "hireDate",
        "type":        "Date",
        "synonyms":    ["onboarding_date", "start_date"],
        "description": "Date the employee joined the organisation"
      }
    ],
    "edges": [
      {
        "name":        "assignedLaptop",
        "type":        "Unit -> Laptop",
        "synonyms":    ["work_device", "company_laptop"],
        "description": "Laptop currently issued to this employee",
        "hint":        "null target if no laptop is currently issued"
      }
    ],
    "algebra": [
      {"name": "filter",   "kind": "non-terminal"},
      {"name": "map",      "kind": "non-terminal"},
      {"name": "count",    "kind": "terminal"}
      /* ... rest of VirtualSet algebra ... */
    ]
  }
}
```

The schema-attached `hint` on `age` ("retirement threshold = 65
inclusive") is what enables the LLM to emit `e.age >= 65` rather
than `e.age > 65` on the first attempt — the off-by-one error in
the §2.2 baseline failure is *structurally* preempted by the hint,
not patched after the fact. Note that the hint did not appear on
the LLM's first attempt in §2.3 (it was absent from the original
baseline schema); §2.3 demonstrates the *worst case* where hints
are unused. The expected case once ontology designers populate the
metadata is for off-by-one errors to vanish entirely.

### Why P3 is not subsumed by P1 + P2

A reader steeped in fluent APIs might object that a well-typed Outline
expression already encodes the runtime-legal operator set in its
inferred type. That is true *for an already-emitted chain*. The issue
is that the LLM is emitting the chain token-by-token, and at each
intermediate point the chain is incomplete. Inferred-type completeness
arrives only with each successful emission. P3 is the prerequisite
that the inferred type be made *accessible to the generator* as a
candidate list at every intermediate position, not just visible to the
type checker. Without that explicit projection, the LLM has no way to
consult the type lattice during emission; it can only consult its own
memory of the schema, which knows nothing of intermediate inferred
types.

The §6 ablation A4 (no-can-chain) confirms the asymmetry empirically.

---

## 3.5 The Present-Before-Emit Navigator: Integration (P1 ⨯ P2 ⨯ P3)

We can now describe how the three prerequisites combine into a
single *present-before-emit* navigator over the ontology world.
The mental model is not "the LLM emits an operator, the type
system checks it"; the mental model is "the navigator computes the
legal next-member closure on the current receiver, presents the
closure to the LLM, and the LLM picks from the closure". P3 is
the protagonist; P1 and P2 are the structural properties that
make P3 implementable.

At every chain step where the LLM is about to extend the current
prefix, three operations run in sequence to compute the closure:

1. **P1-narrow.** The candidate symbol set is initialised to the
   schema-declared operators and entity members reachable from the
   prefix's static type. This set is finite, enumerated at schema
   load time, and contains nothing the LLM could invent.

2. **P2-preserve.** The static type used in step 1 is the *concrete
   receiver type* of the prefix, not the parametric base. Because
   future `this` has propagated the entity dimension through every
   prior step, the P1-narrowed set includes entity-specific edges
   and fields, not just the VirtualSet algebra.

3. **P3-project-runtime-closure.** The P1-narrowed-with-P2-preserved
   set is projected through `can_chain(prefix)` evaluated in the
   GCP lattice. This produces the *runtime candidate closure* — the
   set of operators that are simultaneously legal on the static
   type, on the current runtime state, and not past a terminal
   node.

The navigator then presents the runtime candidate closure to the
LLM as the operator vocabulary for the next chain step. The agent
loop (§4) is what intervenes when the LLM nonetheless emits an
out-of-closure symbol (the LLM may be following a stale prompt
template, mis-tokenising, or fabricating despite the candidate
list): the deviating emission is rejected, a `GCPErrCode` is
emitted with the closure attached as a structured field, and the
loop iterates. The 100 %-or-explicit-reject hard guarantee on the
converged chain is stated formally in §4.4 as Protocol-1 Terminal
Validity.

**The three properties is jointly necessary.** Drop any one prerequisite and
the navigator cannot present a sound closure:

- Without P1, the candidate set has no upper bound; the LLM can emit
  any identifier and the type engine has no way to reject it on
  identifier grounds alone.
- Without P2, the candidate set after one filter contracts to the
  VirtualSet base operators; entity-specific edges and fields are
  unreachable and the LLM will hallucinate names like `devices()`
  to recover them.
- Without P3, the candidate set contains operators whose receiver
  type matches the static prefix type but does not match the runtime
  inferred type; chaining past terminal operators is silently
  permitted and the chain ends ill-typed.

The §6 ablations measure each leg independently and confirm that the
joint accuracy of VirtualSet does not survive removing any single
prerequisite.

---

## 3.6 Two Protocols: Ontology-Internal Navigation and Ontology-External Code

The three properties P1/P2/P3 covers the *ontology-internal* portion of an
LLM-emitted chain — the parts that name entities, edges, members,
and operators declared in the schema. It does not, by itself,
cover the *ontology-external* portion: the lambda bodies, the
free expressions inside `filter(...)` predicates, the projections
inside `map(...)` functions, and the arithmetic / comparison /
logical operators applied to primitive values. These two regions
of code are subject to different threat models and demand different
defensive protocols.

**Protocol 1 — present-before-emit, ontology-internal.** Covers
every `.operator` step the LLM emits on a receiver of declared
entity type. The navigator computes `can_chain` on the receiver,
presents the runtime candidate closure to the LLM (§3.5), and the
LLM picks from inside the closure. The hard guarantee is binary:
either the chain converges within the retry budget and every
member access in it has passed the closure check (validity =
100 %), or the chain does not converge and the agent loop
**explicitly rejects** the output. There is no third state in
which a hallucinated member is silently committed. We state this
as Protocol-1 Terminal Validity in §4.4.

**Protocol 2 — catch-the-residual, ontology-external.** Covers
every fragment of code that lives *between* navigation steps:
predicates inside `filter`, projection functions inside `map`,
arithmetic and comparison expressions on primitive fields,
user-defined helper bindings. The LLM writes these segments in
free Outline; the navigator cannot present a closure for them
because the legal vocabulary is the full Outline language, not a
bounded ontology set. Defence here is therefore reactive: after
the segment is emitted, GCP runs static inference over the
complete chain (segments included) and reports `GCPErrCode` on
every identifier, member access, and operator that is not
well-typed under the inferred receiver context.

The differentiation that matters for the §7 positioning is
**zero-annotation × static detection**. Mainstream gradual-typing
checkers — mypy, TypeScript, Pyright in default mode — are
structurally silent on untyped code: a lambda whose parameter
has no annotation is treated as `Any`, and member accesses on
`Any` are accepted. Outline + GCP infers the lambda parameter's
type from the receiver of the surrounding `filter` call (because
`filter`'s signature carries the entity-dimension type), so an
attempt to access a hallucinated field on the lambda parameter
is rejected at inference time *without any annotation in the
lambda body*. The §6.X v1 baseline (mypy 1.19.1 on the
identically-translated zero-annotation Python: 0 % detection
under default, 25 % under `--check-untyped-defs` and only on
undefined-name cases) is the empirical witness of this
distinction.

The two protocols are not parallel alternatives but complementary
layers. Protocol 1 guards the **navigation skeleton**; Protocol 2
guards the **interstitial code**. The agent loop in §4 routes
emissions to the right protocol — every `.operator` step triggers
the navigator's closure presentation (Protocol 1); every completed
segment between navigation steps triggers GCP's static inference
pass (Protocol 2). When either protocol reports an error, the
loop re-emits the offending region with the structured candidate
set or inference diagnostic as the repair signal. §4 formalises
the routing; §6 measures each protocol's contribution in
isolation through ablations.

---

## 3.7 Worked Example: Validating Against §2's Running Question

We return to the §2.3 trace, this time annotated at the prerequisite
layer responsible for each accept/reject decision.

```text
# Attempt 1.
employees.filter(e -> e.retirementEligible)
                       ^^^^^^^^^^^^^^^^^^^^
P1 rejects:    `retirementEligible` is not in the static field set of
               Employee. The P1-narrowed candidate set at this position
               is {age, status, hireDate, assignedLaptop, plus the
               VirtualSet algebra}. The emitted token is outside the
               set; the type engine emits FIELD_NOT_FOUND.

# Attempt 2.
employees.filter(e -> e.age >= 65)
                       ^^^
P1 accepts (`age` is in Employee's field set). Subsequent operations:
         .filter(e -> e.devices()...
                       ^^^^^^^
P1 rejects (`devices` is not declared on Employee).
P2 confirms that the candidate set at this position should include
               `assignedLaptop`, because future `this` has kept the
               receiver bound to `Employee`. P2 thus contributes the
               correct candidate to the hint that the agent loop
               returns: `available_edges: [assignedLaptop: Employee ->
               Laptop]`.

# Attempt 3 (passes).
employees
  .filter(e -> e.age >= 65)
  .filter(e -> e.assignedLaptop().returnDate == null)
P1 accepts every identifier.
P2 keeps `Employee` as receiver through both filters, so
               `assignedLaptop()` is legal.
P3 confirms that, at this prefix, the can_chain set includes the
               terminal operators `count`, `sum`, and the further
               non-terminals `map`, `order_desc_by`, etc.

retiring_with_laptop.count();                                   // 89
P3 confirms that after `.count()`, can_chain is empty;
               this terminates the chain. The terminal handoff to
               the VirtualSet interpreter (§5) fires; the L3 tier
               translates the edge-navigation predicate and the
               chain executes as one SQL statement.
retiring_with_laptop.map(e -> e.assignedLaptop().value).sum(); // ¥750K
Same chain rerouted to a different terminal. Both terminal
               executions honour the lazy AST; the database is
               touched twice but the type lattice is consulted at
               every intermediate position.
```

The trace shows the three prerequisites at work in their distinct
roles. P1 supplies the schema-bounded candidate set. P2 ensures the
candidate set keeps the entity-specific edges in scope across filter
steps. P3 confirms terminality and lights up GCPToSQL.

We use the same trace in §4 to illustrate the structured
`GCPErrCode + candidates + hint` repair protocol, and in §6 to drive
the consistency check between paper claims and the actual GCP
runtime. (Recall TODO-1 in `meta/sync-notes.md`: the trace above is
the artifact that engineering must reproduce byte-for-byte from a
real GCP run before the paper is submitted.)
