# 7. Outline as a Language for Ontology Programmes

> **Authoritative sources**: The `entitir` ontology platform's *world* schema (canonical real ontology written entirely in Outline; the example in §7.5 below is taken verbatim from a live deployment), plus `stdlib/*.outline` (`stream.outline`, `ai_flow.outline`, `llm.outline`), `outline/README.md`, and the VirtualSet system [@vsrepo].
> **Reviewer-driven correction**: A previous draft described "seven ontology environments" with invented `@effect`/`@event`/`@reconcile` annotations and built ontology examples from plain records. The plain-record version is misleading: any structurally-typed language can write that. **Ontology programmes in the deployed entitir / VirtualSet stack combine (a) the library-level `VirtualSet<T>` abstraction from the companion system [@vsrepo], (b) the `__ontology_repo__<T>` host plugin that binds schema declarations to a persistent ontology store, and (c) the Outline convention of writing edges as `Unit -> RelatedEntity` lazy accessors.** These are stack mechanisms, not three intrinsic language features. This chapter uses the real `entitir` schema to show how Outline carries the stack.

## 7.1 The Three Mechanisms

Ontology programming in the entitir / VirtualSet stack relies on three mechanisms; none is invented for this report, all three exist in the deployed platform.

**(1) `VirtualSet<T>{...}` — the plural collection abstraction.** Each ontology entity `T` has a paired plural type `Ts` declared as an extension of `VirtualSet<T>`. The `VirtualSet<T>` base class provides the operator algebra (filter, map, group-by, joins, terminals, edge navigation); the plural extension adds entity-specific operations (notably `create`, and reverse edges back to other plurals). Full treatment of the VirtualSet abstraction — its lazy semantics, dual-path SQL/streaming execution, agent-loop integration — is in the VirtualSet paper [@vsrepo] §4–§7. From this report's perspective, `VirtualSet<T>` is the carrier that turns a typed entity declaration into a queryable, type-checked collection.

**(2) `__ontology_repo__<T>` — the host plugin that grounds a plural in a persistent store.** A line of the shape

```outline
let employees = __ontology_repo__<Employees>;
```

invokes a host-registered constructor (see §4.12 of this report for the general `__name__<T>` form). The host plugin (registered by the `entitir` platform's runtime) returns a live `Employees` value backed by the platform's persistence layer. The Outline programme treats `employees` as an ordinary typed value; behind the scenes it is wired to the database.

**(3) `Unit -> Entity?` lazy edge accessors.** Edges between entities are not plain field types (`field: Entity`); they are nullary functions returning the related entity:

```outline
department: Unit -> Department?,        -- forward edge
employees:  Unit -> Employees,           -- reverse edge to a plural
```

The lazy function form lets the runtime defer the edge traversal until it is actually called — important for chains that may avoid traversing a relation that the filter prunes. The on-disk relational store is hit only when the function is invoked. (The dual-path interpreter of [@vsrepo] §5 turns chains of these accessor invocations into single SQL JOINs where possible.)

These three mechanisms together are what make Outline an ontology language. The constructs themselves are ordinary Outline (`outline` declarations, record extension, function-typed fields, host plugin calls). The *combination* is what supports real ontology programmes.

## 7.2 Entities and Their Plurals

The fundamental shape of an Outline ontology declaration is a **pair**: a singular entity type `T` declaring its fields, edges, and action methods, plus a plural `Ts` declared as `VirtualSet<T>{...}` that adds collection-level operations. From the `entitir` world schema:

```outline
outline Company = {
    id:           Int,
    name:         String,
    departments:  Unit -> Departments        -- edge: 1-to-many reverse to Departments
};

outline Companies = VirtualSet<Company>{
    departments:  Unit -> Departments        -- collection-level reverse edge
};

let companies = __ontology_repo__<Companies>;
```

`Company` is the singular type; `Companies` is the plural, extending `VirtualSet<Company>` with one entity-specific extension (`departments` — the union of all departments across all companies). The third line obtains the live collection via the host plugin.

A query against this ontology then has the form:

```outline
companies
    .filter(c -> c.name == "Acme")
    .departments()                            -- reverse edge invocation
    .filter(d -> d.detail == "Engineering")
```

The chain operators (`filter`, etc.) come from `VirtualSet<T>`'s inherited algebra; the reverse edge `departments()` is the lazy accessor declared on `Companies`. The result is a `Departments` value — itself a `VirtualSet<Department>`, supporting further chaining.

The full system semantics of these chains — how they compile to SQL via L1/L2/L3 tiers, how the streaming fallback handles non-translatable lambdas, how the agent loop drives an LLM through such a chain — is in [@vsrepo] §4–§6. This report establishes only the Outline-level shape.

## 7.3 Edges Are Nullary Functions

The choice to write edges as `Unit -> Entity?` (a nullary function) rather than `Entity?` (a plain field) is a deliberate departure from the "edge is a field" convention familiar from ORMs. The reasons:

1. **Lazy evaluation.** A chain like `employees.filter(p).department()` should not load every employee's department row when only the filtered subset is needed. Field-typed edges would force materialisation at the moment the parent entity is accessed; function-typed edges defer traversal until invocation.
2. **Composable with chain operators.** When a `VirtualSet<Employee>` operator returns a new VirtualSet, the chain's next step can be either an algebra operator (`filter`, `map`) or an edge invocation (`department()`). Both have the same call syntax; the type engine distinguishes them by signature.
3. **SQL compilation surface.** The GCPToSQL compiler ([@vsrepo] §5) sees `employee.department()` and emits a JOIN; if `department` were a field, distinguishing "access already-loaded relation" from "traverse to a new table" would require additional run-time bookkeeping.

The convention applies to forward edges (singular result) and reverse edges (plural result):

```outline
-- Forward: Employee → its department (singular, nullable)
department: Unit -> Department?,

-- Reverse: Employee → its salary record (singular, nullable)
salary:     Unit -> SalaryRecord?,

-- Reverse: Department → its employees (plural)
employees:  Unit -> Employees,
```

Forward edges are typed `Unit -> Entity?` (nullable singular); reverse edges to a parent are also `Unit -> Entity?`; reverse edges to a child collection are `Unit -> Plural` (the plural is non-nullable — an empty collection is a value).

## 7.4 Actions, Updates, Deletes, and Create

In the `entitir` world schema, every entity type carries a small set of method signatures that form the entity's life-cycle interface. These are ordinary lambda-valued fields on the entity, and the host platform supplies their implementations through plugins (or generates them from the schema, depending on deployment).

The conventional life-cycle shape on a singular entity:

```outline
outline Employee = {
    -- ... fields and edges ...
    update:  {name: String?, email: String?, ...} -> Unit,
    delete:  Unit -> Unit,

    -- ... action methods (entity-specific business operations) ...
    register_onboarding: Unit -> Unit,
    apply_pc:            Unit -> Employee,
    activate:            Unit -> Unit,
    issue_badge:         Unit -> Badge,
    pickup_pc:           String -> Employee
};
```

The plural carries a `create` method:

```outline
outline Employees = VirtualSet<Employee>{
    create: {name: String, email: String, ...} -> Employee,
    -- ... plural-level reverse edges ...
};
```

The action methods (`register_onboarding`, `apply_pc`, `activate`, etc.) are entity-specific verbs — the *behaviour* of the entity in the ontology's business model. They are ordinary lambda-typed fields; the host wires them to the platform's action dispatch. The Outline type system checks their signatures against call sites; runtime behaviour is host-supplied.

The `update` method takes a record of *all-optional* fields, allowing partial updates. The pattern is to use `?`-typed fields throughout `update`'s parameter record so that only mentioned fields are written. `delete: Unit -> Unit` is the corresponding removal operation.

## 7.5 A Real Ontology — The `entitir` World Schema (Excerpt)

The following is a verbatim excerpt from a deployed `entitir` ontology — the *world* schema demonstrating company / department / employee / asset relationships. Every construct in it has been described in §7.1–§7.4 above.

```outline
outline DecisionStatus = Pending | Running | Succeeded | Failed | Skipped;

outline Decision = <e> {
    template_id:    String?,
    run_id:         String?,
    correlation_id: String?,
    status:         DecisionStatus,
    payload:        e,
    message:        String?,
    created_at:     String?
};

outline EmployeeStatus = INITIALIZED | APPROVED | REJECTED | ACTIVE;
outline ItemStatus     = PENDING | APPROVED | EXPIRED;
outline AccessLevel    = Low | Middle | High;
outline AssetType      = PC | BADGE;

outline SalaryRecord = {
    id:             Int,
    amount:         Int,
    currency:       String,
    status:         ItemStatus,
    employees:      Unit -> Employees,
    initiate_asset: Unit -> Unit,
    apply_pc:       Unit -> Unit,
    update:         {amount: Int?, currency: String?, status: ItemStatus?} -> Unit,
    delete:         Unit -> Unit
};

outline SalaryRecords = VirtualSet<SalaryRecord>{
    create:    {amount: Int, currency: String, status: ItemStatus} -> SalaryRecord,
    employees: Unit -> Employees
};

let salaryRecords = __ontology_repo__<SalaryRecords>;

outline Badge = {
    id:           Int,
    status:       ItemStatus,
    access_level: AccessLevel,
    employees:    Unit -> Employees,
    update:       {status: ItemStatus?, access_level: AccessLevel?} -> Unit,
    delete:       Unit -> Unit
};

outline Badges = VirtualSet<Badge>{
    create:    {status: ItemStatus, access_level: AccessLevel} -> Badge,
    employees: Unit -> Employees
};

let badges = __ontology_repo__<Badges>;

outline Computer = {
    id:         Int,
    serial_num: String?,
    status:     ItemStatus?,
    employees:  Unit -> Employees,
    update:     {serial_num: String?, status: ItemStatus?} -> Unit,
    delete:     Unit -> Unit
};

outline Computers = VirtualSet<Computer>{
    create:    {serial_num: String?, status: ItemStatus?} -> Computer,
    employees: Unit -> Employees
};

let computers = __ontology_repo__<Computers>;

outline Department = {
    id:         Int,
    name:       String,
    detail:     String,
    company_id: Int,
    company:    Unit -> Company,
    employees:  Unit -> Employees
};

outline Departments = VirtualSet<Department>{
    company:   Unit -> Companies,
    employees: Unit -> Employees
};

let departments = __ontology_repo__<Departments>;

outline Company = {
    id:          Int,
    name:        String,
    departments: Unit -> Departments
};

outline Companies = VirtualSet<Company>{
    departments: Unit -> Departments
};

let companies = __ontology_repo__<Companies>;

outline Employee = {
    id:                  Int,
    name:                String,
    email:               String,
    gender:              String,
    status:              EmployeeStatus,
    department_id:       Int?,
    salary_id:           Int?,
    computer_id:         Int?,
    badge_id:            Int?,
    department:          Unit -> Department?,
    salary:              Unit -> SalaryRecord?,
    computer:            Unit -> Computer?,
    badge:               Unit -> Badge?,
    register_onboarding: Unit -> Unit,
    apply_pc:            Unit -> Employee,
    activate:            Unit -> Unit,
    issue_badge:         Unit -> Badge,
    pickup_pc:           String -> Employee,
    update:              {name: String?, email: String?, gender: String?, status: EmployeeStatus?,
                          department_id: Int?, salary_id: Int?, computer_id: Int?, badge_id: Int?} -> Unit,
    delete:              Unit -> Unit
};

outline Employees = VirtualSet<Employee>{
    create:     {name: String, email: String, gender: String, status: EmployeeStatus,
                 department_id: Int?, salary_id: Int?, computer_id: Int?, badge_id: Int?} -> Employee,
    department: Unit -> Departments,
    salary:     Unit -> SalaryRecords,
    computer:   Unit -> Computers,
    badge:      Unit -> Badges
};

let employees = __ontology_repo__<Employees>;
```

Reading this schema:

- Seven entities (Company, Department, Employee, SalaryRecord, Badge, Computer; plus the generic `Decision<e>`); each with its plural `*s`.
- Five enum types (DecisionStatus, EmployeeStatus, ItemStatus, AccessLevel, AssetType) for state values and tags.
- A generic `Decision<e>` carrying a typed payload — used for state-machine / workflow representations parameterised by the actor entity.
- Edges between entities expressed as `Unit -> Related?` functions. Forward edges are nullable singulars (`Employee.department : Unit -> Department?`); reverse edges to children are plurals (`Department.employees : Unit -> Employees`).
- Every entity carries `update` (partial-update record), `delete`. Every plural carries `create`.
- Entity-specific business actions appear as additional methods. On `Employee`: `register_onboarding`, `apply_pc`, `activate`, `issue_badge`, `pickup_pc`. On `SalaryRecord`: `initiate_asset`, `apply_pc`. Each is a typed lambda; runtime behaviour is supplied by the platform.
- The `__ontology_repo__<Ts>` host plugin call at the bottom of each pair gives the live, persisted collection — `let employees = __ontology_repo__<Employees>` makes `employees` the typed, persistent `Employees` collection.

## 7.6 What This Buys

With the schema above loaded, the following are well-typed Outline queries against the live ontology:

```outline
-- "Find Acme's Engineering department's active employees who have no PC."
companies
    .filter(c -> c.name == "Acme")
    .departments()
    .filter(d -> d.name == "Engineering")
    .employees()
    .filter(e -> e.status == ACTIVE)
    .filter(e -> e.computer() == null)

-- "Apply for a PC for everyone in that subset."
companies
    .filter(c -> c.name == "Acme")
    .departments()
    .filter(d -> d.name == "Engineering")
    .employees()
    .filter(e -> e.status == ACTIVE)
    .filter(e -> e.computer() == null)
    .map(e -> e.apply_pc())                       -- invokes the action method on each
```

These are not pseudocode — they parse against the schema above and compile through GCPToSQL ([@vsrepo] §5) to SQL JOINs and updates on the underlying tables. The `apply_pc` action is dispatched per-employee through the host's action layer.

This is the substantive difference from "any structurally-typed language can do the same thing": the same chain syntax that filters records also navigates relations (via the `Unit -> Entity?` edge functions), invokes actions (via the entity's method fields), and creates new entities (via the plural's `create` method). All of it under one type system, against one persistent store, with no schema-versus-handler-versus-query language boundary.

## 7.7 Why This Works: future `this` Preserves the Plural's Type Across the Chain

The §7.6 query above appears unremarkable at first glance — `companies.filter(...).departments()` looks like any fluent-API chain. The remarkable property is **`.departments()` is reachable on the result of `.filter(...)`**, and this is structurally impossible in the conventional fluent-API treatment.

Trace the type at each step against the schema in §7.5:

```outline
companies                                    -- type: Companies (= VirtualSet<Company>{ departments: ... })
    .filter(c -> c.name == "Acme")          -- (a) what type does this return?
    .departments()                            -- (b) is this method reachable?
```

**Where `filter` is declared.** Looking at the schema, `filter` is **not** declared on `Companies` — it is inherited from `VirtualSet<Company>`. The `VirtualSet<a>` base type carries the operator algebra (filter, map, group-by, …); the plural `Companies = VirtualSet<Company>{ departments: ... }` adds only the entity-specific extensions.

**Where `departments` is declared.** Looking at the schema, `departments: Unit -> Departments` is declared **only on `Companies`**, not on `VirtualSet<Company>`. Of course — `VirtualSet<a>` is a base abstraction shared by *every* ontology plural (Employees, SalaryRecords, Badges, Computers, Departments, Companies); it has no business knowing about the relation between `Company` and `Department`.

**The crucial step (a).** What is the return type of `companies.filter(...)`?

Under the conventional rule for inherited methods, it would be the type at which `filter` is *declared*, namely `VirtualSet<Company>`. The result of `.filter(...)` would be a base-class value, and `.departments()` — declared only on the subtype `Companies` — would **not** be reachable. The query in §7.6 would fail to parse.

This is the *type degradation* problem that has motivated F-bounded polymorphism [@canning-1989], `MyType` [@bruce-1995-mytype], Scala self-types [@odersky-scala-spec], TypeScript polymorphic `this` [@bierman-typescript], Rust `Self` [@rust-reference], and Swift `Self`. Each of those mechanisms gives the *base class* a knob to anticipate that subtypes might exist — `<Self extends VirtualSet<Self>>` in F-bounded form, `this: T =>` in Scala self-type form. The base must carry a `Self` parameter or a self-type annotation; the subtype must satisfy the constraint. All five mechanisms place the cost on the *base*.

**Outline's future `this` rule.** Inside a record method body, `this` binds to the **receiver** at call time, not to the declaring record's type. The `VirtualSet<a>.filter` method has signature `(a -> Bool) -> this{ data = data.filter(p) }`. When `filter` is invoked on a `Companies` receiver, `this` is `Companies`, and `this{ data = ... }` produces a value of type `Companies` — not `VirtualSet<Company>`.

So step (a) returns `Companies`. Step (b) reaches the `departments` field declared on `Companies` directly. The chain type-checks.

**Why this matters for ontology programming specifically.** Every ontology plural extends `VirtualSet<T>` with entity-specific structure: reverse edges to other plurals (`Companies.departments`, `Departments.employees`, `Employees.salary`), the `create` constructor, and any plural-level business methods. *None* of these can live on `VirtualSet<a>` — they reference specific entity types that the base abstraction does not know about. Without future `this`, inherited operators (`filter`, `map`, `group_by`) on a plural would all return `VirtualSet<T>` and erase the entity-specific extensions. Every chain step that uses an inherited operator would have to be followed by an explicit downcast, or the schema would have to push every plural-specific method into every base class — neither workable.

With future `this`, the chain preserves the plural's concrete type through every inherited operator. The `entitir` schema in §7.5 can declare each plural's reverse edges and `create` method *once*, in the plural's own declaration, and they remain reachable through any combination of inherited algebra operators.

**Comparison summary**:

| Language / mechanism | Where the "self-type" knob lives | Base anticipates extensions? | LLM-friendly? |
|---|---|---|---|
| F-bounded polymorphism (Java, Scala) | `<Self extends Base<Self>>` on the base | Yes (explicit type parameter) | No — verbose, easy to misspell |
| Scala self-type | `this: T =>` annotation in the base trait | Yes | No |
| TypeScript polymorphic `this` | `this` return in base method signature | Yes (but propagation is empirically limited) | Partial |
| Rust `Self` | Trait bound; subtype must declare `Self` correctly | Yes | No |
| Swift `Self` | Built into protocol-with-`Self` requirements | Yes | No |
| **Outline future `this`** | **None — base writes `this{...}`; subtypes inherit transparently** | **No** | **Yes — base is unaware of extensions** |

The crucial difference is the right-most "Base anticipates extensions?" column. Every conventional mechanism requires the base class author to predict that extensions may exist and to encode that prediction in a `Self` parameter or self-type annotation. In an ontology setting where the base abstraction (`VirtualSet<a>`) was written before any specific entity (Employee, Company, ...) existed, this anticipation is structurally impossible — the base author has no entities to anticipate. Outline's future `this` removes the anticipation requirement: `VirtualSet<a>` is written with no awareness of any subtype, and every plural that extends it (`Employees`, `Companies`, `Departments`, ...) inherits the chain-preservation property for free.

The formal typing rule (T-ThisExtend), the pointwise type-preservation theorem, and the chain-wide preservation corollary are in [@dli-paper] §5. The user-visible result is the §7.6 query: a chain that combines inherited algebra operators with subtype-specific reverse edges, type-checked across the whole chain, without anyone ever having to write a `Self` parameter on `VirtualSet<a>` or anywhere else in the schema.

This is what makes Outline an ontology language and not just "any structurally-typed language with records". The schema of §7.5 — eight entities with reverse edges, `create` methods, business action methods, all extending `VirtualSet<T>` — would not type-check in any conventional self-type mechanism without inflating every base method's signature with `Self`-style parameters that the schema author has no business writing.

## 7.8 What Outline Does *Not* Provide

To preserve clear language-level boundaries, the following ontology-related concepts are **not** Outline language features. They are conventions or library/platform features supplied by VirtualSet, the `entitir` platform, or specific application code:

- **No `@effect` / `@event` / `@reconcile` annotations.** The Outline lexer does not reserve `@`; the parser has no annotation rule. Effects, events, and reconciliation in the deployed platform are implemented as ordinary method dispatch, action layers, and host-scheduled jobs.
- **No "ontology", "entity", "relation", or "action" keyword.** Every entity declaration is just `outline T = {...}`. Every relation is just `Unit -> Entity?`. Every action is just a lambda-typed field. The ontology shape emerges from the *combination* of these constructs plus the `VirtualSet<T>{}` and `__ontology_repo__<T>` mechanisms — not from dedicated keywords.
- **No built-in persistence.** The Outline language is I/O-pure; persistence is the job of the host plugin `__ontology_repo__<T>` and the underlying platform.
- **No transaction / commit / rollback primitives at the language layer.** Transactional semantics are the platform's concern.
- **No effect annotations on methods.** Whether a method mutates state is encoded in its return type and naming convention; the type system tracks the types but not the side-effect status separately.
- **No `__synonyms__` / `__description__` / `__hint__` first-class metadata.** These are conventional field names (used by application layers such as VirtualSet's LLM-facing navigator) but are ordinary string-typed fields, not language-level constructs.

This is a deliberate position: the language stays minimal, the platform supplies ontology-specific facilities, and the abstraction that bridges them — `VirtualSet<T>` — is itself written in Outline (it is a library, not a built-in). The GCP inference engine ([@dli-paper]) and the GCPToSQL compiler ([@vsrepo] §5) provide the type-safety and execution properties that make this composition trustworthy.

## 7.9 Cross-Reference to VirtualSet Paper

This chapter has described **how** ontology programmes look in Outline — the shape of declarations, the edge convention, the plural pattern, the host-plugin binding. It has not described:

- **What VirtualSet's operator algebra actually does** at runtime — the lazy / streaming execution model, the dual-path SQL compilation, the agent-loop integration. See [@vsrepo] §4–§7.
- **How GCPToSQL compiles chains to SQL** — the L1 / L2 / L3 translation tiers, foreign-key JOIN synthesis, predicate fusion. See [@vsrepo] §5.
- **How the LLM agent loop drives type-clean chain construction** against this ontology surface. See [@vsrepo] §6.
- **How `__ontology_repo__<T>` is registered host-side** and what the persistence-layer integration looks like in detail. See the `entitir` platform documentation [@entitirrepo].

The chapter here defines the language surface. The system above the language — VirtualSet, GCPToSQL, the agent loop, the platform — is the subject of the sibling papers and the platform's documentation.
