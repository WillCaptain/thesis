# 4. The VirtualSet Abstraction (Contribution C1, Part 1)

This section develops the VirtualSet abstraction: the user-visible base type, its operator
algebra, its lazy runtime model, its interaction with future `this`, and the schema-attached
metadata mechanism. Together with §5's dual-mode execution, this constitutes Contribution C1.

VirtualSet is the point where the GCP substrate (§3) becomes a usable target for LLMs. It gives
runtime ontology data a live, receiver-typed expression shape.

## Context Layers: Two Outlines, Two Recipes

The VirtualSet declaration is not itself a tenant ontology. It belongs to the shared **System
Outline**, loaded for every world together with shared grouping, aggregate, and terminal
carriers. A **World Outline** then instantiates that reusable algebra for one live ontology:
it declares collections, entity fields, typed edges, actions, and attached metadata. The System
and World Outlines are authoritative program text; GCP checks an emitted expression against the
live World Outline.

The LLM prompt also carries two recipe layers. The **Global Recipe** gives shared,
non-authoritative instructions for complete-expression construction, evidence use, repair, and
answer shape. The **World Recipe** records local naming, aggregation-grain, and answer-shape
conventions. Recipes can guide a model toward a semantically suitable legal expression but do
not extend the receiver closure and cannot legalize a field, edge, or action absent from the
World Outline. This distinction prevents prompt guidance from being mistaken for schema or type
authority; §6 describes its use in generation and §8 accounts for it in the evaluation.

## 4.1 The Base Type and Operator Algebra

VirtualSet is a parametric outline declared once and shared across every entity collection in the ontology:

```outline
outline VirtualSet<a> = {
  data:        [a],

  // chain operators — return another VirtualSet (or a grouped/lazy carrier)
  filter:      (a -> Bool)     -> this{ data = data.where(...) },
  map:         <b> (a -> b)    -> VirtualSet<b>,
  order_by:    <k> (a -> k)    -> this,
  order_desc_by: <k> (a -> k)  -> this,
  group_by:    <k> (a -> k)    -> Grouped<k, a>,
  take:        Int             -> this,
  skip:        Int             -> this,

  // terminal operators — return scalars, lists, or entities
  count:       ()              -> Int,
  sum:         (a -> Decimal)  -> Decimal,
  avg:         (a -> Decimal)  -> Decimal,
  min:         (a -> Decimal)  -> Decimal,
  max:         (a -> Decimal)  -> Decimal,
  first:       ()              -> a,
  last:        ()              -> a,
  exists:      ()              -> Bool,
  to_list:     ()              -> [a]
};
```

The declaration is short and exhaustive. The total operator count is small — under two dozen in
the reference implementation (the remaining few, `reduce`/`each`/`distinct`/`aggregate`, are
elided here) — and every operator's signature is visible to any tool that loads the schema.
There is no external operator catalogue that can drift from the declaration: the
Outline-declared schema is authoritative. This is the system-side commitment that delivers
property P1 of the GCP paper's paradigm (schema-bounded operator naming) — see [@dli-paper] §6.2.

Two clarifications about the inventory bear on later sections. First, the reference
implementation provides no `join` operator: cross-entity reach is expressed through
schema-declared edge navigation, which compiles to nested membership subqueries (§5.2). There
is consequently no join-reordering rewrite in §5. Second, `group_by` returns a grouped carrier
(`GroupByValue` on the SQL path, an in-memory grouped value on the streaming path) that defers
execution until a terminal (`count`/`sum`/...) fires on it. It is grouped-lazy rather than a
plain chain-to-`VirtualSet` operator. `materialise` is not a distinct operator; `to_list` is
the list-materialising terminal.

### Entity Inheritance

Every entity type in the Entitir ontology platform [@entitirrepo] is declared as a record extension of VirtualSet that adds (a) the entity's fields and (b) the entity-typed edges declared on it:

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

Two consequences follow from this inheritance pattern. First, the identifier `employees` (a
top-level `VirtualSet<Employee>` registered in the ontology platform) acquires the full algebra
of VirtualSet automatically: `employees.filter(...)`, `employees.count()`, and
`employees.order_by(e -> e.age)` are all well-typed. The LLM does not need to memorise that
`filter` is a method on `Employee`; it follows from inheritance under OEM [@dli-paper] §3.
Second, entity-specific fields and edges enrich the candidate closure at every chain step:
after `employees.filter(...)`, the receiver still offers `age`, `status`, `hireDate`, and
`assignedLaptop` in addition to inherited collection operators. Preserving this enriched
closure across chain steps is exactly the function of future `this`.

## 4.2 Three Classes of Operator

We group the operators of VirtualSet into three classes that drive the agent loop (§6) and the
SQL compiler (§5).

**Chain operators** (filter, map, order_by, take, skip, and the grouped-lazy group_by) accept a
VirtualSet and produce another VirtualSet (or, for group_by, a grouped carrier). They
accumulate symbolic structure but never trigger I/O. A chain of chain operators is a *typed
expression tree* that the type engine can validate without touching the database.

**Edge-navigation operators** are generated from the relations declared on the entity. For
`Employee` with `assignedLaptop: Laptop`, the runtime synthesises
`assignedLaptop: Employee -> Laptop` (or `Employee -> VirtualSet<Laptop>` for one-to-many
relations, disambiguated by the relation's cardinality annotation). Edge operators continue
the chain, but their distinguishing feature is that they change the receiver entity type. This
is where future `this` becomes essential (§4.4).

**Terminal operators** (count, sum, avg, min, max, first, last, exists, to_list) return scalar,
single-entity, or list types — values that the chain cannot continue to operate on with
VirtualSet operators. Their firing triggers dual-path execution (§5). The transition from a
VirtualSet to its terminal result is the point at which the checked expression tree is handed to
the interpreter, which executes it as either a single SQL statement or a bounded streaming
computation, depending on whether each lambda body lies inside the SQL-translation tiers
(§5.2).

The taxonomy lets the agent loop (§6) know, at every chain step, whether the LLM is committing
the chain to execution. At a chain operator, the loop checks the next-step operator menu and
any entity-specific fields or edges. At a terminal operator, it transitions to execution
(§6.1). At an edge-navigation operator, it refreshes the receiver type and recomputes the
closure on the new entity.

## 4.3 Lazy Semantics

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.9\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  fsixbox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.1cm, minimum height=0.78cm, align=center},
  fsixnote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=3.0cm, minimum height=0.58cm, align=center, font=\scriptsize},
  fsixarr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[fsixbox] (start) at (0,0) {\texttt{employees}\\LazySetValue};
\node[fsixbox, right=0.75cm of start] (f1) {\texttt{.filter(age>=65)}\\accumulate WHERE};
\node[fsixbox, right=0.75cm of f1] (f2) {\texttt{.filter(laptop)}\\accumulate edge predicate};
\node[fsixbox, right=0.75cm of f2] (term) {\texttt{.count()}\\terminal operator};
\node[fsixbox, below=0.85cm of term] (sql) {execute once\\\texttt{SELECT COUNT(*)...}};
\node[fsixnote, below=0.85cm of f1] (n1) {no DB touch};
\node[fsixnote, below=0.85cm of f2] (n2) {no DB touch};
\node[fsixnote, below=0.85cm of start] (n0) {symbolic tree};
\draw[fsixarr] (start) -- (f1);
\draw[fsixarr] (f1) -- (f2);
\draw[fsixarr] (f2) -- (term);
\draw[fsixarr] (term) -- (sql);
\draw[fsixarr] (n0.north) -- (start.south);
\draw[fsixarr] (n1.north) -- (f1.south);
\draw[fsixarr] (n2.north) -- (f2.south);
\end{tikzpicture}}
\caption{Lazy VirtualSet execution. Non-terminal chain operators extend a symbolic
\texttt{QuerySpec}; a terminal operator commits the accumulated chain to one SQL statement
when the chain remains translatable.}
\label{fig:6}
\end{figure}
```

A central engineering commitment of VirtualSet is **lazy evaluation**: chain operators
(`filter`, `map`, `group_by`, etc.) accumulate symbolic structure but do not execute against
the database. Execution is triggered only by a terminal operator. The runtime carries two value
forms reflecting this commitment:

- **`LazySetValue<a>`** — a symbolic VirtualSet expression tree, the in-memory representation of an unexecuted chain. Each chain operator produces a new `LazySetValue` wrapping the old one with an additional operator node.
- **`StreamSetValue<a>`** — a bounded streaming iterator over the chain's runtime evaluation, used when the chain's lambda bodies exceed what the SQL path can express (the stream mode of §5.3).

The lazy commitment matters for three reasons. First, the agent loop can check and repair a
chain without I/O until a terminal operator commits it. Second, the SQL compiler of §5 can
translate the accumulated chain into one set-oriented statement rather than one call per
operator. Third, `LazySetValue` carries enough structure for the interpreter to choose between
the SQL path and the bounded streaming path at terminal time, based on whether each lambda body
falls inside the translation tiers.

The lazy semantics is the engineering anchor for §5's mode-parity evidence: both modes execute
the same `LazySetValue` tree, and parity is checked against that tree rather than against
per-operator side effects.

## 4.4 Interaction with future `this`

The inheritance pattern of §4.1 places `Employee` as a subtype of `VirtualSet<a>`, with
entity-specific fields added by record extension. Naively, `employees.filter(p)` — invoking the
base-class `filter` method — would return a generic `VirtualSet<a>`, erasing the entity
dimension. The next step would have no typed access to `assignedLaptop`, `age`, or any other
`Employee`-specific symbol.

Future `this` prevents this erasure. The `VirtualSet.filter` declaration returns
`this{ data = data.where(...) }`, a `this{...}` extension on the receiver. When `filter` is
invoked on an `Employees` receiver, the result remains an employee collection with
entity-specific fields and edges intact.

The same applies to every chain operator declared with `this{...}` in its return type:
`order_by`, `order_desc_by`, and `take` all return the receiver's concrete type. After
`employees.filter(e -> e.age > 40).order_by(e -> e.hireDate)`, the receiver is still an
employee collection. The closure that the agent loop (§6) computes at the next step therefore
includes `Employee` fields, edges, and actions, not merely the base collection algebra.

The system-side consequence is that `VirtualSet<a>` does not need to anticipate any entity
extension. When a new entity type is declared in the ontology, no change is made to
`VirtualSet<a>`; the new entity inherits the algebra automatically and retains its own
dimension through every chain. This is what lets a live runtime ontology stay receiver-typed as
schemas evolve over deployment lifetimes.

This is the point at which VirtualSet differs from the usual live/dynamic escape hatch. A
runtime ontology can always expose fields as `get("field")`, `dict["field"]`, reflection, or
similar string-keyed access, but then the LLM emits strings whose legality is known only by
convention or by a late lookup. Future `this` keeps the fluent expression itself
receiver-typed: after `employees.filter(e -> e.age > 40)`, the next legal members are still
`Employee` members; after `.assignedLaptop()`, they are `Laptop` members. GCP can therefore
reject a globally existing but receiver-invalid symbol at the exact hop where it appears.

## 4.5 Schema-Attached Metadata

P1 in its minimal form says "every legal operator is named in the schema". In native worlds,
the LLM benefits from a little more: every member declaration can carry semantic metadata
alongside its type. Three classes of metadata are attached to collections, fields, edges, and
actions:

```outline
outline Employees = VirtualSet<Employee> {
  // members
  // (every field / edge / action declared as before)
  // metadata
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
  ...
};
```

The metadata classes serve distinct purposes:

- **`__synonyms__`** — a vocabulary alias list, widening the NL vocabulary the model can match against member names; synonyms never influence type-checking.
- **`__description__`** — a one-line gloss on what the member denotes, accompanying the member in the schema-as-code context (§6.1).
- **`__hint__`** — a domain-grounded convention attached to the member (a boundary rule, a unit, a disambiguation against a similarly-named field).

The metadata is first-class on the type lattice, retrievable by the same call that retrieves the
member's type. It is not part of type validity: synonyms and hints may help the model choose a
member, but GCP still decides legality from the declared receiver type.

Two boundaries on this mechanism matter for the evaluation. First, we assume ontology
declarations are correctly authored — synonyms accurate, hints non-misleading; authoring
discipline is outside this paper's scope (§8.8). Second, the mechanism is a facility for
native worlds. The measured evaluation runs on mechanically lifted worlds that carry no
hand-authored hints (§8.2), so the reported margin is not attributed to curation unavailable to
the SQL baseline.

## 4.6 The Running Example, Layer by Layer

The abstraction assigns each error of §2.2 to the layer that catches it. The invented field
(`e.retirementEligible`) and invented edge (`e.devices`) are rejected by inference against
the declaration — the closure names `age, status, hireDate, assignedLaptop` and nothing else
(§2.3 shows the trace). The cardinality of `assignedLaptop` is declared on the relation, so
the chain's shape follows the schema rather than the model's assumption. What the
declaration alone does not decide — the inclusive retirement boundary — is exactly the class
of knowledge §4.5's metadata exists to carry in native worlds and that the evaluation
supplies symmetrically as benchmark evidence (§8.3). Structure is enforced; semantics are
grounded; the two channels are kept distinct throughout the paper.

The next section develops the dual-mode execution layer — the second half of Contribution C1.
