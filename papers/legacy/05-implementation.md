# 5. Implementation: The VirtualSet Interpreter

> Status: **DRAFT 2.0** — 2026-05-15. ~3400 words / ~4 pages TOSEM.
> Owner: paper-virtualset session.
> Recast 2026-05-15 from the "GCPToSQL is the compiler" framing
> to the actual architecture: the VirtualSet **interpreter**
> implements a **dual-path execution model** in which a per-
> operator helper called `GCPToSQL` tries to translate each
> lambda into a SQL fragment, and falls back to **streaming
> computation** when translation is not possible. The two paths
> are complementary, not alternatives.
> §3 and §4 specified what VirtualSet and the agent loop *must*
> do. This section describes how the reference runtime does it,
> how complex chains are executed, and how we argue end-to-end
> semantic preservation for both execution paths.

This section pulls together the engineering pieces: which component
hosts which prerequisite, how the **VirtualSet interpreter**
executes a Phase-C-clean chain via either a single SQL statement
or an in-memory streaming pipeline, how the per-operator decision
between the two paths is made by the `GCPToSQL` utility's L1/L2/L3
translation tiers, and how we argue end-to-end semantic
preservation for both paths. We keep this section technical but
compact; the full operational semantics of the language live in
the Outline language reference \cite{author2026outline}, and the
GCP type engine's internals are reported in the GCP arXiv preprint
\cite{author2026gcp}.

---

## 5.1 Stack Map

The user-visible surface of VirtualSet is a single language —
Outline — in which the ontology is declared and against which both
human analysts and LLM agents emit chains. Everything else in this
section is infrastructure that makes that single-language story
true. The reference stack decomposes the infrastructure into four
layers, each authoritative for a different responsibility
(Table 5-1).

| Layer | Authority | Component | LOC (approx.) |
|---|---|---|---|
| Language | Surface syntax, AST, operator semantics | Outline parser + AST (Java) | ~12 kLOC |
| Type engine | P1 narrow, P2 retention, P3 `can_chain`, `GCPErrCode` | GCP engine (Java) | ~5 kLOC |
| **VirtualSet interpreter** | **Dual-path execution: SQL ∪ streaming, per-operator path choice** | **Entitir runtime (`org.twelve.entitir.ontology.runtime`)** | **~3 kLOC** |
| Ontology platform | Authority, persistence, action dispatch, repository | Entitir AIP (Java) | ~8 kLOC |
| Agent OS | Phase A / B harvest, Phase D handoff, LLM bridge | world-one (Java + TypeScript) | ~10 kLOC |

Two boundaries matter for the rest of this section.

**Type engine ↔ VirtualSet interpreter.** The GCP type engine
provides type inference and `can_chain` projection (§3.4). It does
**not** generate SQL, and it has no notion of which operators are
ultimately executed against a database vs in memory. The
VirtualSet interpreter (this section's focus) consumes type-clean
AST nodes from GCP and decides, per operator, how to execute them.

**VirtualSet interpreter ↔ ontology platform.** The interpreter
calls into the platform's `EntitirRepository` for SQL execution and
row materialisation. The platform is otherwise blind to chain
structure.

The point of the layered architecture is that **VirtualSet
emerges at the boundary**, not inside any single layer. P1 is
enforced by the language; P2 by the type engine; P3 by the type
engine consulting the platform's live registry. None of the three
properties is the private contribution of any one component. The
dual-path execution model is the private contribution of the
interpreter layer alone.

---

## 5.2 The VirtualSet Interpreter: Dual-Path Execution

When Phase C of the agent loop (§4.1) produces a type-clean
VirtualSet chain ending in a terminal operator, Phase D dispatches
the chain to the **VirtualSet interpreter** — the runtime hosted
in `org.twelve.entitir.ontology.runtime`. The interpreter realises
the chain via one of two execution paths, chosen *per operator*:

| Path | Carrier | Triggered when | Cost model |
|---|---|---|---|
| **SQL** | `LazySetValue` accumulating a `QuerySpec` | Every lambda in the chain translates into SQL via `GCPToSQL.tryX(...)` (L1 ∪ L2 ∪ L3 tier coverage) | One DB round-trip on the terminal operator |
| **Streaming** | `StreamSetValue` over a bounded materialised list | Any lambda in the chain returns `Optional.empty()` from `GCPToSQL.tryX(...)` — i.e., it uses Outline syntax outside the translatable tiers | Bounded materialisation (up to `STREAM_SAFETY_LIMIT = 10 000` rows by default) plus an in-memory fold via the GCP interpreter |

The two paths are **complementary**, not alternatives. The SQL path
is the *fast path*: a chain that fully translates stays in
`LazySetValue` and executes as a single SQL statement on the
terminal operator. The streaming path is the *completeness path*:
ANY type-clean chain executes, including chains whose lambdas use
host-language constructs (string distance, custom predicates,
nested lambda captures) that no fixed SQL translation tier could
ever cover.

The completeness property is the architectural feature no
comparable system has. LMQL / Outlines have only the
constrained-decoding path; TypeChat has only validation; DIN-SQL /
RAT-SQL / PICARD have only SQL generation. A type-clean VirtualSet
chain that defeats every SQL tier still executes — slower, with
bounded materialisation — rather than failing.

### 5.2.0 The Lazy / Materialised Semantic Boundary

Before stepping into the tier ladder and the per-path mechanics,
we draw the conceptual line that the rest of §5.2 sits on. The
SQL path and the streaming path are not "two ways to execute the
same operator"; they are **two distinct semantic regimes**
separated by a single sharp event — the moment data crosses from
the database into the JVM heap. We call this event
*materialisation*. Everything in the SQL path is **before**
materialisation; everything in the streaming path is **after**.

**The SQL path is purely lazy: no rows fetched.** A
`LazySetValue` is, formally, just a pair `(EntitySchema, QuerySpec)`
— a description of *which table* the set is over, plus an
accumulator of WHERE / JOIN / ORDER BY / LIMIT fragments. Every
non-terminal operator on a `LazySetValue` clones the
`LazySetValue` with an extended `QuerySpec` and returns. **The
database is not consulted. No row is materialised. No memory cost
above the QuerySpec itself is paid.** A chain
`employees.filter(...).filter(...).order_by(...).take(50)` that
stays entirely in the SQL path can hold an arbitrarily long
prefix in O(QuerySpec) memory, regardless of the actual table
size. Only a terminal operator (`count`, `sum`, `to_list`,
`first`, etc.) emits a single SQL statement built from the
accumulated spec and executes it in one DB round-trip.

**The streaming path is post-materialisation: rows are in memory.**
A `StreamSetValue` is, formally, a `Supplier<List<Value>>` plus a
pipeline of GCP-interpreter-evaluated operations. When a
LazySetValue operator falls back (because `GCPToSQL.tryX(...)`
returns `Optional.empty()`), the LazySetValue calls
`toStreamSet()` which wraps `boundedMaterialize()` in a
StreamSetValue. The materialisation is deferred until the next
terminal operator, but **once it fires, the rows live in the JVM
heap** and every subsequent operator is `interp.apply(predicate,
entity)` over a Java collection. There is no second DB
round-trip; the rest of the chain is in-memory iteration.

**The transition is unidirectional.** Once a chain has entered
`StreamSetValue`, every subsequent operator returns another
`StreamSetValue` — there is no method on `StreamSetValue` that
returns a `LazySetValue`. The reason is structural rather than
stylistic: a `StreamSetValue` no longer holds a `QuerySpec`; the
table-side QuerySpec has been consumed by the materialisation
that produced the in-memory list. We summarise this **once-
streaming-always-streaming** property formally in §5.3 Claim 5.2.

**The transition trigger is per-operator.** The decision to stay
in SQL mode or fall back to streaming is made at every
non-terminal operator on a `LazySetValue`, by inspecting the
operator's lambda body via `GCPToSQL.tryX(...)` (§5.2.1). A chain
can therefore zig-zag conceptually — first three operators stay
in SQL, fourth falls back — but operationally there is only one
transition point, and after it the chain is permanently
streaming.

Why does this distinction matter for the reader? Because it
governs three things the rest of the paper depends on:

- **Cost model.** SQL path: one DB round-trip on the terminal,
  cost dominated by the database engine's optimisation of the
  emitted SQL. Streaming path: bounded materialisation (up to
  10 000 rows by default) plus in-memory iteration with
  `interp.apply` overhead per row.
- **Correctness scope.** SQL path semantic preservation
  (Claim 5.1) holds unconditionally on the database. Streaming
  path semantic preservation (Claim 5.2) holds **subject to the
  bounded-materialisation cap**: if the candidate set's true size
  exceeds the cap, the streaming `.count()` returns the cap, not
  the true count. We discuss the implications honestly in §5.5.
- **What "type-clean" means at execution time.** A chain that
  passes Phase C (§4) is guaranteed type-clean and therefore
  executable. The dual-path model is what makes "executable" hold
  even when SQL translation cannot — without it, "type-clean but
  SQL-untranslatable" chains would crash, and the §4 correctness
  guarantee would lose meaning at the execution boundary.

### 5.2.1 Per-operator path selection: the `GCPToSQL` translation tiers

`GCPToSQL` is the utility class that decides path selection. It is
hosted inside the VirtualSet interpreter (`org.twelve.entitir.
ontology.runtime.GCPToSQL`), not inside the GCP type engine. Its
public methods return `Optional<String>`: a non-empty `Optional`
holds a SQL fragment, and `Optional.empty()` means *"the lambda
cannot be translated to plain SQL — fall back to the interpreter"*.
Three translation tiers are defined and the public methods step
through them.

**L1 — simple field-level SQL.** Predicates of the shape
`e -> e.field op literal` and their logical conjunctions /
disjunctions translate directly: `e -> e.age >= 65` ⇒
`age >= 65`; `e -> e.status == "active" && e.age >= 65` ⇒
`status = 'active' AND age >= 65`. The tier covers comparison
operators (`==`, `!=`, `<`, `<=`, `>`, `>=`, `IS NULL`, `IS NOT
NULL`), logical connectives, and string / integer literals.

**L2 — unary NOT.** Predicates of the shape `e -> !e.flag` for
boolean fields translate to `flag = 0` under the SQLite Bool-as-
INTEGER convention; arbitrary `!(predicate)` translates to `NOT
(...)`. The tier is a small extension of L1 but is documented
separately because it adds the unary-operator code path.

**L3 — schema-aware edge navigation.** The most substantial tier
covers predicates that traverse the ontology graph:
`e -> e.assignedLaptop().returnDate == null` translates by
consulting the type-engine-recorded foreign-key mapping
(`employee.assigned_laptop_id` → `laptop.id`) and emitting a
correlated subquery or a JOIN, depending on the surrounding
chain shape. The tier supports single-edge forward navigation,
multi-edge chains (`e -> e.assignedLaptop().issuer().region().
name`), reverse-edge `.exists()`, reverse-edge `.count() op N`,
and reverse-edge `.filter(λ).exists()` / `.count() op N`.

A predicate that uses any construct outside L1 ∪ L2 ∪ L3 — a
user-defined function call, a captured variable, a nested lambda,
a string-distance computation — falls through the tier ladder and
`GCPToSQL.tryX(...)` returns `Optional.empty()`. The interpreter
then exits the SQL path and materialises into streaming.

### 5.2.2 The SQL path: `LazySetValue` and `QuerySpec` (purely lazy)

The SQL path is the *before-materialisation* regime of §5.2.0.
The carrier is `LazySetValue`, which is just an
`(EntitySchema, QuerySpec)` pair plus a pointer to the
repository and the interpreter. Every non-terminal operator
clones the `LazySetValue` with an extended `QuerySpec` and
returns. **No DB round-trip. No row materialised. No memory
allocated for data.** A 100-operator chain stays in `O(QuerySpec)`
memory because the QuerySpec stores SQL fragments, not rows.
Only a terminal operator (`count`, `sum`, `to_list`, `first`,
…) builds the final SQL from the accumulated spec and executes
it in one round-trip.

```java
// Schematic (paraphrasing org.twelve.entitir.ontology.runtime.
// LazySetValue#populateFields):

setField("filter", new FunctionValue(fn -> {
    Optional<String> sqlCondition =
        GCPToSQL.tryConditionWithSchema(fn, schema, allSchemas);
    if (sqlCondition.isPresent()) {
        return newWith(spec.withCondition(sqlCondition.get()));  // SQL path
    }
    return applyOp(self.toStreamSet(), "filter", fn);            // streaming fallback
}));

setField("count", new FunctionValue(__ -> {
    return new IntValue(repo.count(schema.tableName(), spec));
}));
```

For the §2 running chain
`employees.filter(e -> e.age >= 65)
          .filter(e -> e.assignedLaptop().returnDate == null)
          .count()`, both `filter` lambdas translate via L1 (the
age predicate) and L3 (the edge navigation), so the chain stays in
LazySetValue throughout. The accumulated `QuerySpec` on the
terminal `.count()` corresponds to:

```sql
SELECT COUNT(*)
FROM   employee e
JOIN   laptop   l ON e.assigned_laptop_id = l.id
WHERE  e.age >= 65
   AND l.return_date IS NULL;
```

One round-trip; result `89` (per the §2 ground truth).

### 5.2.3 The streaming path: `StreamSetValue` and bounded materialisation (post-materialisation)

The streaming path is the *after-materialisation* regime of
§5.2.0. The carrier is `StreamSetValue`, which holds a
`Supplier<List<Value>>` source and a pipeline of
GCP-interpreter-evaluated operations. When a `LazySetValue`
operator's lambda falls through the L1/L2/L3 tiers (i.e.,
`GCPToSQL.tryX(...)` returns `Optional.empty()`), the operator
calls `toStreamSet()`, which constructs a `StreamSetValue`
backed by `boundedMaterialize` as the source supplier. The
actual database fetch is deferred until the next terminal
operator fires; **the conceptual transition into streaming
happens at the operator that falls through, even though the
heap cost is paid lazily**.

When the terminal operator does fire, `boundedMaterialize`
proceeds in four steps; **the first is a pre-flight guard**
introduced as a direct response to the silent-truncation concern
of an earlier draft:

1. **Pre-flight cardinality check.** Before materialising any
   rows, the interpreter executes a `repo.count(QuerySpec)`
   round-trip against the database. If the count exceeds
   `STREAM_SAFETY_LIMIT` (default `10 000`), the interpreter
   **does not materialise**. It raises a `STREAMING_OVERFLOW`
   signal that the agent loop surfaces as a paper-level
   `GCPErrCode` (§4.2 taxonomy entry) carrying the candidate-set
   size and the limit. Phase C receives the signal at the
   fall-through chain step and may either re-emit the step with
   an additional narrowing filter or abort the chain after the
   inner-retry budget is exhausted (§4.5).
2. **DB-side projection.** If the cardinality check passes,
   `boundedMaterialize` executes the QuerySpec accumulated
   before the fall-through. Any WHERE / ORDER BY / LIMIT
   already in the spec is applied DB-side; the materialised
   list contains only rows that already passed the
   SQL-translatable prefix.
3. **Entity wrapping.** The result rows are wrapped as Entity
   Values and placed in a `List<Value>` in the JVM heap.
   **This is the moment data crosses from DB to memory.**
4. **In-memory pipeline.** Every subsequent operator on the
   `StreamSetValue` is evaluated via
   `interp.apply(predicate, entity)` — the GCP interpreter
   evaluates each lambda body against each row in turn. No
   further DB round-trip occurs in the rest of the chain.

The pre-flight cardinality check is the structural mechanism that
keeps the dual-path model honest. An earlier formulation allowed
the interpreter to **silently truncate** at `STREAM_SAFETY_LIMIT`
and return whatever answer was computed against the truncated
list; that formulation broke the §4.4 invariant scope, because a
chain that passed Phase C could nonetheless return a
denotationally-wrong answer with no signal to the agent loop or
the user. The pre-flight guard replaces that silent regime with
a structured signal: either the chain materialises within budget
and the result is denotationally correct, or the interpreter
raises `STREAMING_OVERFLOW` and the loop repairs. **There is no
silent-truncation third state.**

```java
// Schematic (paraphrasing StreamSetValue#materialize):

List<Value> result = source.get();           // bounded load from DB or
                                             // upstream stream
if (!predicates.isEmpty())
    result = result.stream()
        .filter(v -> predicates.stream().allMatch(pred ->
            isTruthy(interp.apply(pred, v))))
        .toList();
if (sortKeyFn != null) result = result.stream().sorted(...).toList();
if (limit != null)      result = result.stream().limit(limit).toList();
return result;
```

Consider a chain that defeats SQL translation:
`employees.filter(e -> string_distance(e.status, "active") < 2)
          .count()`. The lambda calls a user-defined function
`string_distance` that is not in any GCPToSQL tier. The `filter`
call returns `Optional.empty()` from `tryConditionWithSchema`,
the LazySetValue calls `toStreamSet()`, up to 10 000 employees
materialise, and the lambda is evaluated row-by-row via
`interp.apply(stringDistanceLambda, employee)`. The terminal
`.count()` on the StreamSetValue returns the size of the filtered
list directly (no second DB round-trip).

**Why the safety limit matters.** Without `STREAM_SAFETY_LIMIT`,
a streaming fallback on a million-row table would silently load
the whole table into memory. The limit makes the cost of falling
back **predictable and bounded**: at most 10 000 rows × in-memory
predicate evaluation per fallback. We discuss the limit's
implications in §6.X — including its threats-to-validity for
queries against very large tables — and the strategies for
extending it (chunked materialisation; SQL-side prefiltering
before fallback; user-overridable per-query budgets).

### 5.2.4 Why the dual-path model is the right architecture

A purely-SQL VirtualSet would be brittle: any lambda outside the
L1/L2/L3 tier set would fail, and the LLM would either have to
learn what is SQL-translatable (defeating the zero-shot setting)
or the agent loop would generate type-clean chains that nonetheless
crash at execution time (defeating the §4 correctness guarantee).
A purely-streaming VirtualSet would be too slow: every chain would
materialise the source table, even when a one-line SQL would
suffice.

The dual-path design — SQL when the L1/L2/L3 tiers cover the
lambda, streaming otherwise — gives the LLM **execution
completeness without latency cost on the common case**. Empirically,
across the §6 evaluation matrix, the SQL path covers
`TODO§6-FIGURE-S` % of chains; the streaming fallback is reserved
for the long-tail lambdas that exist in any realistic ontology
deployment.

### 5.2.5 N-hop foreign-key joins (SQL path)

Edge-navigation operators inside L3 are the place where the typed
chain pays a structural dividend on the SQL path. The operator
`assignedLaptop()` carries its declared type `Employee → Laptop`
(or `Employee → VirtualSet<Laptop>` for multi-cardinality
relations), and the Entitir ontology declaration carries the
schema-level foreign-key mapping (which column on `employee`
references `laptop.id`). GCPToSQL's L3 tier composes these into
either a JOIN clause or a correlated subquery, depending on the
surrounding context.

For chains with N edge navigations in sequence (e.g.
`e.assignedLaptop().issuer().region()`), L3 emits N JOINs or N
nested correlated subqueries. The decision between JOIN-form and
subquery-form is made by the surrounding chain shape: a terminal
`.count()` with a single-target navigation chain prefers
correlated subquery (cheaper to optimise); a `.map(f).sum()` on
a navigation chain prefers JOINs (the projection needs columns
from multiple tables). The L3 tier does *not* consult the LLM or
any post-hoc heuristic for join-key inference; the typed ontology
declaration is authoritative.

### 5.2.6 Predicate pushdown and operator fusion (SQL path)

When the chain contains predicates that operate purely on a single
relation, the L1 / L3 tiers push the predicate as close to the
relation as possible. In the running example, `e.age >= 65` is a
predicate on `employee` alone; it is emitted as a WHERE clause
against the employee scan rather than against the joined relation.
The optimisation is not novel — every modern SQL planner does it —
but the interpreter explicitly emits the pushed form because (a)
the dialect engine then optimises predictably, and (b) the emitted
SQL is human-readable in the reproducibility package.

A chain like `employees.filter(p₁).filter(p₂)` accumulates both
WHERE fragments into the QuerySpec and emits a single
`WHERE p₁ AND p₂` clause; chains like `.map(f).map(g)` fuse to
`map(g ∘ f)` before the SQL is emitted. The fusion rules apply
the standard algebraic identities of relational algebra; their
correctness depends on the type system having verified the
intermediate types, which §3 has done.

The empirical effect of operator fusion is small (a few percent in
emitted SQL size, a few percent in execution time on most DBMSes
because their planners do similar fusion internally). The
methodological reason we report it is that fusion is the place
where the interpreter most visibly *uses* the typed nature of the
chain: a naive operator-by-operator pass would emit nested
subqueries; the typed pass emits flat operator sequences with
collapsed predicates.

---

## 5.3 Semantic Preservation: Dual-Path Claims

The dual-path execution model demands a *dual* semantic-preservation
claim: both paths must preserve the denotation of the chain, and
the two paths must agree on every database state. We make three
claims; the proofs are sketched here and the full versions deferred
to Appendix A.2.

**Claim 5.1** (*SQL path preserves chain denotation*).
*Let C be a type-clean VirtualSet chain whose every operator
remains in `LazySetValue` (i.e., every `GCPToSQL.tryX(...)` call
inside C returns a non-empty `Optional`). Let \[\[C\]\] denote the
denotation of C in the Outline operational semantics
\cite{author2026outline} evaluated against the live Entitir
ontology. Let `LazySQL(C)` denote the single SQL statement
`LazySetValue` executes on C's terminal operator. Then for every
database state s consistent with the Outline ontology declaration,
the result of executing `LazySQL(C)` against s equals \[\[C\]\]
evaluated against s.*

**Claim 5.2** (*Streaming path preserves chain denotation,
under the size precondition*).
*Let C be a type-clean VirtualSet chain that falls through to
`StreamSetValue` at operator k (i.e., the k-th
`GCPToSQL.tryX(...)` call in C returns `Optional.empty()`).
Let `n_k` be the number of database rows that satisfy the
QuerySpec accumulated through the first k − 1 operators (the
SQL-translatable prefix). Then for every database state s with
`n_k ≤ STREAM_SAFETY_LIMIT`, the streaming path's result equals
\[\[C\]\] evaluated against s.*

**Pre-materialisation guard.** Before the first invocation of
`StreamSetValue.materialize()` on a chain that fell through at
step k, the interpreter executes a cheap pre-flight
`repo.count(spec_k-1)` against the database. The cost is one
`COUNT(*)` round-trip — negligible compared to the materialisation
it gates. If the count exceeds `STREAM_SAFETY_LIMIT`, the
interpreter **does not materialise**; it raises a runtime signal
that the agent loop translates into a paper-level
`STREAMING_OVERFLOW` GCPErrCode (§4.2 taxonomy) carrying
`(candidate_set_size = n_k, limit = STREAM_SAFETY_LIMIT)`.

The signal is delivered to Phase C, which treats it as an
out-of-set repair signal at chain step k: the LLM is shown the
chain prefix, the overflow signal, and the suggestion that the
prefix be **narrowed** by an additional filter before the
fall-through step. The repair attempts a chain that adds a
SQL-translatable filter; if successful, the new prefix's
`spec_k-1` has a smaller candidate set, and the streaming path
materialises within the cap. Phase C's k=3 retry budget bounds
the number of such narrowing attempts.

Under this pre-materialisation guard, the **silent-truncation
regime is structurally eliminated**: the chain either
materialises a denotationally-correct result (Claim 5.2's
precondition met), or it raises `STREAMING_OVERFLOW` and Phase C
either repairs or aborts. No third state exists in which a chain
returns a truncated answer to the user without an accompanying
signal. This is a strengthening of the §4.4 Invariant 4.0 scope:
*identifier validity AND execution-size determinism* are both
maintained by construction.

**Claim 5.3** (*The two paths agree*).
*For every type-clean chain C whose lambdas happen to all be
within L1 ∪ L2 ∪ L3 (so the SQL path is taken) AND whose source
table has at most `STREAM_SAFETY_LIMIT` rows (so the streaming
path is also definitionally well-formed), the SQL and streaming
paths produce the same result on every database state s.*

We sketch the proof of each.

*Claim 5.1 (SQL path).* The Outline operational semantics evaluates
a chain by reducing operators in order against the data:
`filter(p)` is the identity-tested ⟨a⟩-loop over the receiver's
`data` field; `map(f)` is the pointwise application of f to `data`;
edge navigations are dictionary lookups on the live entity graph;
terminals reduce to scalars or lists by standard fold semantics.
The SQL path emits a SQL statement whose evaluation is, by SQL
standard semantics, an equivalent extended relational-algebra
expression. The correspondence is direct: σ ↔ WHERE,
π ↔ SELECT, ⨝ ↔ JOIN, γ ↔ aggregation. The non-trivial steps —
predicate pushdown and operator fusion — preserve the relational
algebra denotation by standard identities provided the type system
has verified the intermediate types. The *type-clean* qualifier is
load-bearing because predicate pushdown requires the type system
to have confirmed the predicate references attributes of the right
relation.

*Claim 5.2 (Streaming path).* `StreamSetValue.materialize()`
applies the predicates / sort key / limit by calling `interp.apply
(...)` on each materialised row. The GCP interpreter's operational
semantics is the Outline operational semantics (the type engine
shares its AST evaluation rules with the language reference). So
`materialize()` is, modulo the bounded-materialisation cap,
identical to Outline's evaluation rule on a finite list. The
bounded-materialisation cap is the additional precondition stated
in the claim; we discuss the threats-to-validity in §6.X.

*Claim 5.3 (Path agreement).* Combining Claim 5.1 and Claim 5.2:
both paths preserve \[\[C\]\]; therefore they produce the same
result.

What makes Claim 5.1 non-vacuous is the *type-clean* qualifier and
the L1 ∪ L2 ∪ L3 coverage qualifier. The argument relies on every
operator in the chain having (a) its receiver type and argument
types verified during Phase C, and (b) its lambda body
translatable by the L1/L2/L3 tier set. A chain that passes the
engine and stays in SQL has both qualifiers; without either, the
operator-to-algebra correspondence above does not hold. The agent
loop's Phase C exit predicate (§4.5) is therefore the precondition
for Claim 5.1 / 5.2's clean statement.

This is the engineering payoff of putting the type system on the
generation side rather than the post-execution side. By the time
either execution path sees a chain, the chain has the full strength
of the GCP lattice behind every node — predicate pushdown and
operator fusion become applicable rewrites rather than risky
transformations.

---

## 5.4 The LLM Bridge

The four layers of §5.1 do not, by themselves, talk to an LLM. A
final thin adapter — the *LLM bridge* — sits between Phase C and
the model. The bridge has a deliberately small surface: it accepts
a chain prefix and the structured candidate-set descriptor (the
output of `can_chain`), constructs the §4.3 repair prompt, makes a
single API call to the configured vendor, and returns the LLM's
emission verbatim to the type engine for verification.

The adapter pattern follows Outline's `__llm__` host-plugin
convention \cite{author2026outline}. The reference stack ships
plugins for OpenAI (`openai-plugin`), Anthropic
(`anthropic-plugin`), and DeepSeek (`deepseek-plugin`); a
`MockAiPlugin` is used in regression tests. Three engineering
properties matter.

**Vendor uniformity.** Every plugin exposes the same Outline
function signature, so the type engine's repair prompt does not
need to know which vendor is hosting the model. The §6 evaluation
matrix swaps the plugin at configuration time, never in code.

**Token-budget accounting.** Each LLM call is wrapped in an
accounting decorator that records input tokens, output tokens, and
wall-clock latency. The decorator's output feeds the §6.4 cost-
accuracy Pareto analysis directly. We instrument at the bridge
rather than at each vendor SDK to ensure consistency across
vendors.

**Frozen-response mode.** For reproducibility (per §6.9), every
LLM response is archived as a JSON log keyed by
`{vendor, model, prompt_hash, seed}`. A `--replay-from-log`
runtime flag re-executes the agent loop against the archived
responses instead of making live API calls, allowing reviewers
to reproduce the §6 numbers offline.

---

## 5.5 What We Did Not Build, and Why

Three pieces a reader might expect are deliberately absent from the
reference stack:

**No vector-retrieval-augmented schema injection.** Retrieval-
augmented prompting (B4 in §6.4) is a baseline we compare against;
it is not part of Ours because the type engine's static candidate
set (P1 + P2) already names every legal operator. Adding RAG over
the schema would either be redundant with P1 or would re-introduce
the soft-grounding failure mode that §2 motivates against.

**No fine-tuning.** The §6 results are obtained with off-the-shelf
vendor models, instructed only by §4.3's repair prompt. Fine-tuning
on Outline syntax would likely help, but it would obscure the
attribution claim: any accuracy gain could be credited to the
fine-tune rather than to the type-guard. Future work may explore
whether fine-tuning is complementary or substitutable; this paper
deliberately restricts to the zero-shot inference setting.

**No static few-shot exemplars in the substrate; error-driven
deployment layer optional.** The substrate-level baseline accuracy
reported in §6 is measured with **no exemplars in any prompt**.
We do not curate question/chain Q/A pairs at training-data scale
the way DIN-SQL \cite{pourreza2023dinsql}, MAC-SQL
\cite{wang2024macsql}, or ChatKBQA \cite{luo2024chatkbqa} do; the
substrate-requirements claim of §1.1 is intentionally that
"ontology metadata alone suffices" for the substrate-level
correctness guarantee (Invariant 4.0). Where the substrate's
empirical accuracy on intent match (§4.4) is insufficient for a
production deployment, our reference implementation supports an
optional **error-driven contrastive-exemplar layer** (Phase A.0
in §4.6). Library entries are curated only after a real error,
take the contrastive quadruple form
`(question, wrong_chain, why_wrong, correct_chain)`, are retrieved
at the top-K most similar past errors, and are surfaced to both
Phase A and Phase C step 1. Two design notes:

- This layer is **not part of Invariant 4.0**. The deployment-vs-
  substrate distinction is structural: the substrate guarantees
  identifier validity by construction, while the exemplar layer is
  an empirical accuracy lifter whose effectiveness depends on
  library quality.
- This layer is **paradigm-aligned**, not a concession. The
  exemplars are *contrastive*, not purely positive; they are
  *error-driven*, not pre-curated; they are *retrieved at runtime*,
  not statically baked into the prompt. The combination
  distinguishes our deployment pattern from DIN-SQL/MAC-SQL/ChatKBQA
  (whose exemplar dependence is at baseline), and §7.2 makes this
  distinction explicit.

**No partial-result streaming UI.** A production deployment of
VirtualSet would need a progressive-result UI that surfaces partial
rows to the analyst before the terminal operator completes. We
chose to defer that engineering layer to Entitir's product team.
The reference implementation that powers §6 returns full results
synchronously per query; the developer study (§6.7) inherits the
synchronous behaviour and is therefore conservative about
interaction tempo. *(Note: the "streaming path" of §5.2.3 is an
internal execution mode of the interpreter, not a UI streaming
feature. The two are independent.)*

**No L4 SQL translation tier.** The current L1 / L2 / L3 tier
ladder covers the cases that arise in the §6 benchmarks; pushing
further (e.g., translating a small fragment of GCP host-language
expressions into SQL via window functions) would increase SQL
path coverage at the cost of compiler complexity. We chose to
stop at L3 and rely on the streaming fallback for the long tail.
Future work may add an L4 tier targeting common analytic SQL
constructs (`OVER`, `PARTITION BY`, recursive CTEs) where the
type-engine-side cost analysis indicates it is profitable.

**Streaming overflow surfaces as a structured signal, not silent
truncation.** When the SQL-translatable prefix of a chain would
leave more than `STREAM_SAFETY_LIMIT = 10 000` candidate rows
for the streaming path, the interpreter aborts the materialisation
and raises `STREAMING_OVERFLOW` (§4.2 paper-level taxonomy). The
agent loop's Phase C receives the signal, presents the cap and
candidate-set size to the LLM, and asks for a narrowing filter
that brings the prefix back under the cap. If Phase C exhausts
its retry budget without finding a narrowing filter, the chain is
aborted with `repair_failed`; control returns to the caller via
the §4.5 outer retry. **No silent-truncation regime exists.**
`STREAM_SAFETY_LIMIT` is exposed as a per-runtime override so
operators can tune the cap to their deployment's dataset; the
default `10 000` reflects the cardinality of Entitir-Anon's
largest table plus a 2x headroom, and the §6.9 threats-to-validity
discussion records the cap value used in each experimental cell.
An earlier implementation honoured the cap silently — that
behaviour was withdrawn in response to a substantive review
comment: a chain that passed Phase C and returned a
denotationally-wrong truncated answer would break the §4.4
invariant scope. The pre-flight cardinality check of §5.2.3 is
the structural mechanism that closes the hole.
