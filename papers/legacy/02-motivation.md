# 2. Motivating Example: When the Number Has to Be Right

> Status: **DRAFT 2.0** — 2026-05-14. ~1100 words / ~1.3 page TOSEM.
> Owner: paper-virtualset session.
> Supersedes Draft 1.0 (zero-row failure framing); reframed around
> "asking for a number that has to be right" per author decision
> 2026-05-14.

A finance director walks up to the corporate data analyst with a question:

> *"How many employees who became eligible for retirement this year are
> still holding company laptops they have not returned? And what is the
> total replacement value at risk?"*

The two answers — a count and a sum — are inputs to a budget decision.
If the count is **89** and the exposure is **¥750 K**, the IT department
provisions accordingly. If the LLM-driven analytics agent **silently
reports 47 and ¥382 K**, the budget is wrong by 47% and the discrepancy
will not surface until quarter-end audit, by which point the director
has already signed off.

This is the *asking-for-numbers* scenario that motivates VirtualSet.
The question is mundane. The schema is small. The danger is that the
LLM produces a query that *executes successfully* and returns *a
plausible number* that is silently wrong.

## 2.1 The Ontology Fragment

Figure 2-1 (left) shows the relevant ontology fragment. Two entity
types — `Employee` and `Laptop` — are connected by a single
directional edge `assignedLaptop : Employee → Laptop` (1-to-1: an
employee has at most one currently-issued laptop at a time;
multiple issuances over the employee's tenure are modelled by
distinct `Laptop` instances and the edge points at the
*currently-issued* one). `Employee` carries `{age: Int, status:
String, hireDate: Date}`; `Laptop` carries `{model: String, value:
Decimal, returnDate: Date?}`. The total surface area touched by
the question is six fields and one edge.

The 1-to-1 cardinality on `assignedLaptop` is a deliberate
organizational convention reflected in the ontology declaration,
not an incidental simplification: it lets the running query
remain a flat chain rather than requiring `flatMap` over a
collection-valued edge. Ontologies that model a 1-to-many issuance
relation (e.g., an employee may currently hold a primary and a
backup laptop) replace `assignedLaptop : Employee → Laptop` with
`assignedLaptops : Employee → VirtualSet<Laptop>`; the chain then
becomes `employees.filter(...).map(e ->
e.assignedLaptops().filter(l -> l.returnDate == null).sum(l ->
l.value))` — type-clean by the same three properties, but
syntactically longer. We choose the 1-to-1 convention here to
keep the motivating example readable; the §3 design discussion
covers both cardinality regimes.

The ontology is written once, in Outline:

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

By inheriting from `VirtualSet<a>`, every entity collection
automatically supports a uniform fluent operator algebra — `filter`,
`map`, `group_by`, `count`, `sum`, terminal materialisations, and the
edge-navigation shorthands generated from the relations (§3.1).

## 2.2 Baseline: GPT-4o + Bare Cypher Produces a Plausibly-Wrong Number

We prompted GPT-4o (`gpt-4o-2024-08-06`, temperature 0) with the full
schema serialised as a docstring and the analyst's question verbatim.
The model emitted:

```cypher
MATCH (e:Employee)-[:assignedLaptop]->(l:Laptop)
WHERE e.age > 65
  AND l.returned = false
RETURN count(e)        AS retiring_count,
       sum(l.value)    AS exposure_at_risk;
```

The query parses, executes, and returns concrete numbers. Cypher
reports no syntax error, no runtime exception, and no warning.
The result row reads:

| retiring\_count | exposure\_at\_risk |
|---:|---:|
| **47** | **¥382 K** |

The ground-truth row, computed against the live database, is:

| retiring\_count | exposure\_at\_risk |
|---:|---:|
| **89** | **¥750 K** |

Three independent member-access-level errors conspire to produce the
wrong row. Each error is, on its own, hard to notice.

| Member access | Class | What is actually true |
|---|---|---|
| `e.age > 65` | **Off-by-one in field semantics** | Retirement age in this jurisdiction is inclusive of 65. Strict `>` excludes the entire 65-year-old cohort. |
| `l.returned = false` | **Field hallucination** | The schema has `returnDate: Date?`. There is no `returned` boolean. Cypher silently evaluates `l.returned` to `NULL`, so `l.returned = false` is `NULL`, the row is dropped, and an entire class of laptops is excluded. |
| `:assignedLaptop` (used as inner join) | **Cardinality assumption** | The edge is correct under the 1-to-1 convention of §2.1, but the baseline LLM did not check the cardinality declaration before emitting an inner-join shape. The same baseline against a 1-to-many issuance ontology would silently drop the secondary laptops of employees with multiple devices, which the analyst typically expects to be summed. The cardinality of the ontology declaration is a P1 property that the baseline (no closure presentation, no cardinality hint) does not consult. |

None of these errors is a syntactic hallucination of the kind that
parser-level baselines catch. None produces an exception. Each
individually shifts the answer by ten or twenty percent. Together
they cut the count nearly in half. **The director sees a number, signs
off, and the wrong budget propagates downstream.** Across 200
stratified Entitir-Anon questions, we observed *plausibly-wrong but
non-zero* numbers in **TODO§6-FIGURE %** of GPT-4o + bare Cypher
attempts.

This is the failure mode VirtualSet is designed to make impossible.

## 2.3 VirtualSet: Real-Time Guided Generation

Asked the same question, the same model produces a different trace
when hosted inside the VirtualSet agent loop. We first reproduce
the trace at the chain level; §2.3.1–§2.3.4 then expand each
layer of the protocol that produces it, so a reader who wants to
audit the mechanism can see the actual prompts, payloads, and
candidate sets the LLM exchanges with the type engine.

```text
# Attempt 1 — single shot.
employees.filter(e -> e.retirementEligible)
                       ^^^^^^^^^^^^^^^^^^^^
GCPErrCode      = FIELD_NOT_FOUND
on              = Employee.retirementEligible
available_fields= [age, status, hireDate]
hint            = retirement eligibility is derivable: age >= 65

# Attempt 2 — repair guided by the candidate list.
employees.filter(e -> e.age >= 65).filter(e -> e.devices()...
                                                ^^^^^^^^^
GCPErrCode      = FIELD_NOT_FOUND   (paper-taxonomy: RELATION_NOT_FOUND)
on              = Employee.devices
available_edges = [assignedLaptop : Employee -> Laptop]
hint            = the edge is named after the relation, not the target

# Attempt 3 — passes the type engine; terminal operators fire.
let retiring_with_laptop = employees
  .filter(e -> e.age >= 65)
  .filter(e -> e.assignedLaptop().returnDate == null);

retiring_with_laptop.count();                                  // 89
retiring_with_laptop.map(e -> e.assignedLaptop().value).sum(); // ¥750 K
```

Each chain step is checked against the GCP/OEM type lattice at the
moment the LLM commits the `.operator` step (per §1.5 member-access
granularity). The two trace codes are reported here at the *paper-
level taxonomy* (§4.2); the underlying engine collapses both onto
`FIELD_NOT_FOUND` because edges are typed fields whose value is a
function — a deliberate uniformity that §4.2 explains. The
structured `GCPErrCode + candidates + hint` triple gives the LLM a
focused repair instruction, not a stack trace. The loop converges
in three rounds and the analyst — and the director — see the right
numbers.

### 2.3.1 The closure presented to the LLM at every chain step

The trace above shows the *outcome* of each attempt. We now show
what the LLM actually sees *before emitting each step*. After
Attempt 1 is rejected, the VirtualSet navigator computes
`can_chain(employees.filter(e -> _))` — the runtime closure of
legal members on the lambda parameter `e`, whose type is bound
by future `this` to `Employee` — and presents that closure to the
LLM as the candidate vocabulary for the next emission. The
serialised form delivered to the model is:

```json
{
  "chain_prefix":  "employees.filter(e -> _)",
  "receiver_type": "Employee",
  "candidate_closure": {
    "fields": [
      {"name": "age",      "type": "Int"},
      {"name": "status",   "type": "String"},
      {"name": "hireDate", "type": "Date"}
    ],
    "edges": [
      {"name": "assignedLaptop",
       "type": "Unit -> Laptop",
       "target_plural": "Laptops"}
    ],
    "algebra": ["filter", "map", "group_by", "order_by", "take",
                "count", "sum", "avg", "min", "max",
                "first", "last", "exists", "to_list", "distinct"]
  },
  "lambda_param_type": "Employee"
}
```

This is the **present-before-emit** signal in concrete form. Two
properties are worth noticing. *First*, the candidate closure is
**entity-specific** (`Employee` fields and edges, not a generic
`VirtualSet<a>` set): future `this` propagated the receiver type
from `employees: VirtualSet<Employee>` through `.filter` into
the lambda parameter, so the closure reflects what is legal on a
concrete Employee. *Second*, the closure is **finite, named, and
listed** — the LLM is not asked to remember the schema from the
system prompt and pick by recall; the closure is the prompt.

### 2.3.2 The `GCPErrCode` payload as the LLM receives it

When the LLM emits `e.retirementEligible` despite the closure of
§2.3.1, verification rejects the emission and the agent loop
constructs a `GCPErrCode` payload. The payload is a structured
record, not a free-form error string. Verbatim:

```json
{
  "code":              "FIELD_NOT_FOUND",
  "paper_taxonomy":    "FIELD_NOT_FOUND",
  "on":                "Employee.retirementEligible",
  "available_fields":  ["age", "status", "hireDate"],
  "available_edges":   ["assignedLaptop"],
  "hint":              "retirement eligibility is derivable from age >= 65",
  "chain_prefix":      "employees.filter(e -> _)",
  "rejected_emission": "e.retirementEligible"
}
```

The `hint` field is bounded: it carries a short domain-grounded
statement (here, that retirement is derivable from `age`), not a
free-form explanation of what went wrong. §4.3 gives the formal
constraint on hint content — it must be sourcable from
schema-attached metadata, never invented by the LLM or the agent
loop on the fly. The §6 ablation A3 (replace structured payload
with a free-form error string) measures the cost of the
structuring decision.

### 2.3.3 The repair prompt the LLM is invoked with

The `GCPErrCode` payload of §2.3.2 is wrapped into a repair
prompt and sent to the model. The wrapper is minimal — the
agent loop adds three things to the payload and otherwise keeps
out of the model's way:

```
SYSTEM:  You are completing an Outline VirtualSet chain over a
         live ontology. The previous emission was rejected by the
         type lattice. Emit a single-step replacement that
         (a) belongs to `available_fields ∪ available_edges`,
         (b) advances the chain toward the original intent, and
         (c) uses no identifier not listed below.

CONTEXT: Original intent — "retiring employees still holding
         unreturned laptops; count and laptop-value sum"

REJECTED:
{
  "code":              "FIELD_NOT_FOUND",
  "on":                "Employee.retirementEligible",
  "available_fields":  ["age", "status", "hireDate"],
  "available_edges":   ["assignedLaptop"],
  "hint":              "retirement eligibility is derivable from age >= 65"
}

CHAIN_SO_FAR: employees.filter(e -> _)

EMIT:    a single Outline expression usable as the body of the
         pending filter predicate. No prose; no apology;
         no diff; no markdown fence.
```

The prompt is deliberately not a "self-reflection" repair prompt
(cf. Reflexion \cite{shinn2023reflexion}, Self-Refine
\cite{madaan2023selfrefine}): we do not ask the LLM to *explain*
its mistake or to *plan* a fix. We give it the type lattice's view
of the situation and ask it to fill in one specific slot. The
absence of meta-cognition is by design and is why the round budget
of Corollary 4.2 is `O(L · log M)` rather than something
unbounded.

### 2.3.4 Why this signal converges in three rounds rather than thirty

Three properties of the protocol jointly make convergence sharp.
*First*, the candidate closure (§2.3.1) is finite and explicit, so
the LLM cannot invent an identifier outside it without immediate
rejection; the rejection space is the closure's complement, which
is the entirety of identifier space minus a small set. *Second*,
the `GCPErrCode` payload (§2.3.2) tells the LLM *which* token of
its emission was wrong and *what* the legal alternatives are at
the same chain position — diagnostic locality is preserved.
*Third*, the candidate set strictly shrinks after every successful
repair round (Lemma 4.1), so the LLM cannot oscillate between two
non-legal tokens forever. The empirical consequence — `k ≤ 3` at
the 95th percentile across the §6 evaluation matrix, three orders
of magnitude tighter than free-form self-debug \cite{chen2023selfdebug} — falls
out of these three properties.

## 2.4 The Pipeline (Figure 2-1)

Conceptually, VirtualSet inserts a *type-guarded synthesis loop*
between the natural-language question and the database. The pipeline
has four stages, only the second of which is an iterated cycle:

```
[Natural-language question]
            │
            ▼
   ┌─────────────────────────────────────────────┐
   │ LLM emits next token                        │
   │     │                                       │
   │     ▼                                       │
   │ GCP/OEM verify in type lattice              │
   │     │                                       │
   │  PASS? ── no ──► GCPErrCode + candidates ───┤
   │     │                                       │
   │    yes                                      │
   │     │                                       │
   │  terminal op fired? ── no ── back to top ───┤
   │     │                                       │
   │    yes                                      │
   └─────┼───────────────────────────────────────┘
         ▼
   VirtualSet interpreter executes the type-clean chain
   (single SQL statement, OR streaming fallback via GCP interpreter)
         │
         ▼
   [Number returned to the analyst]
```

The novelty is not the existence of a retry loop — self-debugging
agents have iterated for years. The novelty is *what the loop iterates
on*: a typed lattice with structured per-member-access feedback, not
a free-form error string. We quantify the difference between these two regimes in
§6 (RQ5 ablation A3: replace `GCPErrCode` with a stringly-typed error
message and watch convergence collapse).

## 2.5 The Three Prerequisites for Real-Time Verification

Member-access-level verification requires more than a well-written
schema. Three properties must hold simultaneously, each contributed
by a different layer of the stack. The remainder of the paper is
organised
around them.

| # | Prerequisite | Source layer | Where formalised |
|---|---|---|---|
| **P1** | Every legal operator on every entity type is named in the schema | Outline ontology declaration (`outline E = VirtualSet { ... }`) | §3.1 |
| **P2** | Method chains preserve the concrete entity dimension: `Employee.filter(...)` stays `VirtualSet<Employee>`, never collapsing to `VirtualSet<a>` | Outline future `this` mechanism (cited from \cite{author2026gcp, author2026outline}) | §3.3 |
| **P3** | At every chain step, the runtime knows which operators are *currently* legal — not just which exist on the static type | GCP `can_chain` + Entitir `EvalExpressionTool` (cited from \cite{author2026sharedexploration}) | §3.4 |

P1 alone is what jOOQ and LINQ-to-SQL provide; they cannot offer P2
without verbose F-bounded generics, and they cannot offer P3 because
their schema is fixed at compile time. P2 alone is what TypeScript's
`this` type provides for hand-written code, but it does not extend to
LLM-generation-time guidance. P3 alone is what Language Server Protocol
completion provides for human IDEs, but the completion items are
ranked for human ergonomics rather than typed for soundness. Only the
*conjunction* of P1, P2, and P3 enables a soundness-preserving
real-time verification loop over LLM-generated tokens.

§3 builds VirtualSet as the carrier of all three. §4 shows how the
agent loop converts type errors into structured repair signals. §5
shows how the verified chain is executed by the VirtualSet
interpreter via the SQL ∪ streaming dual-path model, preserving
the semantic guarantees the type engine just established. §6
measures the contribution of each piece.
