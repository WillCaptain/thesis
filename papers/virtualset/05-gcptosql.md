# 5. Dual-Mode Execution: GCP2SQL and GCP2Stream (Contribution C1, Part 2)

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.92\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  fsevenbox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.5cm, minimum height=0.9cm, align=center},
  fsevenwide/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=4.7cm, minimum height=0.9cm, align=center},
  fsevenarr/.style={-{Latex[length=2.2mm]}, thick},
  fsevendash/.style={Latex-Latex, dashed, thick}
]
\node[fsevenwide] (expr) at (0,0) {\textbf{type-clean VirtualSet expression}\\accepted by GCP guard};
\node[fsevenwide, below=0.8cm of expr] (mode) {\textbf{mode decision}\\translate while possible; first non-translatable operator switches to stream};
\node[fsevenbox, below left=0.9cm and 1.25cm of mode] (sql) {\textbf{GCP2SQL}\\single set-oriented SQL\\read majority};
\node[fsevenbox, below right=0.9cm and 1.25cm of mode] (stream) {\textbf{GCP2Stream}\\bounded interpretation\\complex reads + actions};
\node[fsevenwide] (oracle) at ($(sql)!0.5!(stream)+(0,-2.18)$) {\textbf{parity oracle}\\reference semantics vs compiled SQL};
\node[fsevenbox, below=0.75cm of oracle] (result) {\textbf{result}\\or explicit overflow};
\draw[fsevenarr] (expr) -- (mode);
\draw[fsevenarr] (mode.south west) -- node[left, font=\scriptsize] {translatable prefix} (sql.north);
\draw[fsevenarr] (mode.south east) -- node[right, font=\scriptsize] {not fully translatable} (stream.north);
\draw[fsevendash] (sql) -- node[above, font=\scriptsize] {surface parity} (stream);
\draw[fsevenarr] (sql.south) -- (oracle.north west);
\draw[fsevenarr] (stream.south) -- (oracle.north east);
\draw[fsevenarr] (oracle) -- (result);
\end{tikzpicture}}
\caption{Dual-mode execution. GCP2SQL is the economical path for translatable read chains;
GCP2Stream is the bounded interpreter for the complex read tail and for action bodies. The
parity oracle empirically pins the two read implementations over the exercised
operator-composition space.}
\label{fig:7}
\end{figure}
```

This section develops the second half of Contribution C1: the execution layer that realises
a type-clean VirtualSet chain. **GCP2SQL** compiles a chain into a single set-oriented SQL
statement through three translation tiers; **GCP2Stream** interprets a chain in bounded
in-memory execution over world entities. Their agreement is empirical: a **parity oracle**
re-executes compositions on both engines and fails on any divergence over the exercised
operator-composition space. The division of labor is architectural. Reads run in GCP2SQL
wherever the chain translates, because bulk retrieval belongs in the database engine; the
untranslatable tail of complex reads falls back to GCP2Stream; and the write chain (§7) runs in
GCP2Stream by design, because per-entity interpretation is where the bound type guard, effect
hooks, and event emission live. The "fallback" interpreter is therefore the second half of the
architecture, not a limitation.

Together the two modes give every type-clean read chain a bounded execution contract: a chain
that defeats every SQL translation tier either runs in the bounded stream interpreter or fails
explicitly with a structured overflow signal before materialising beyond the safety limit.
This contract is what makes the substrate's rejection guarantee usable: the type checker can
be strict because passing it leads to a result or to a named, repairable failure, not to silent
truncation or an untyped runtime surprise.

## 5.1 The Mode Decision

When the loop (§6) commits a type-clean chain to execution, the interpreter chooses per
operator: as long as every lambda translates through the tiers below, the chain accumulates
a query specification in the lazy SQL carrier and executes as one statement at the terminal
operator; the first operator whose lambda falls outside the translatable tiers transitions
the chain to the stream carrier, which materialises the SQL-translatable prefix DB-side
(bounded; §5.4) and evaluates every subsequent operator in memory. The transition is
one-way — **once streaming, always streaming** — because the stream carrier no longer holds
a query specification to extend.

## 5.2 The Translation Tiers

**L1 — single-operator rewrites.** Predicates of the shape `e -> e.field op literal`
translate to SQL fragments (`e -> e.age >= 65` → `age >= 65`), compositionally over boolean
connectives with precedence-preserving parenthesisation. Arithmetic over fields and
literals translates in predicates and in sort keys (`order_by(e -> e.age * 2)` →
`ORDER BY (age * 2)`). Simple projections become SELECT lists; terminal aggregates become
`COUNT`/`SUM`/`AVG`/`MIN`/`MAX`; `map` lambdas constructing records of translatable
expressions (`map(e -> { name: e.name, annual: e.salary * 12 })`) push down as computed
SELECT columns on a projection-extended carrier that obeys the same one-way discipline.

**L2 — predicate fusion.** Consecutive `filter`s accumulate into one conjunctive `WHERE`,
so a multi-filter chain emits one statement rather than one round-trip per filter. Fusion
is append-and-conjoin, not a relational-algebra rewrite pass: the interpreter does not
reorder or simplify conjuncts, does not commute filters past projections, and emits no SQL
`JOIN` (there is no `join` operator — cross-entity reach is edge navigation). Predicate
ordering, index selection, and subquery flattening are deliberately left to the database
planner: the SQL mode inherits the planner's optimisation instead of re-implementing it.

**L3 — schema-aware edge navigation.** Predicates that traverse the ontology graph
translate through the schema-recorded foreign-key mapping into **nested membership
subqueries**, one level per hop, never a JOIN. The §2 chain compiles to:

```sql
SELECT COUNT(*) FROM (
  SELECT id FROM employee
  WHERE  age >= 65
    AND  assigned_laptop_id IN (SELECT id FROM laptop WHERE return_date IS NULL)
);
```

The edge's declared cardinality selects the subquery shape: a many-to-one forward edge
emits `fk IN (SELECT id FROM target …)`; a one-to-many reverse edge emits a correlated
subquery (`(SELECT COUNT(*) FROM employee WHERE team_id = team.id)`), including filtered
existence and comparison forms (`team.member.filter(λ).exists()`, `.count() op N`), and an
`any(...)` over a reverse edge composes as a correlated `EXISTS` under conjunction and
disjunction. Free-standing collection aggregates in predicates
(`e -> e.salary > employees.avg(s -> s.salary)`) translate to scalar subqueries, with outer
variables substituted into correlated positions. Both shapes avoid the row multiplication
an unguarded join over a one-to-many edge would introduce. The schema-declared foreign-key
mapping is what makes the tier possible: a purely textual SQL generator must ask the model
to spell out each join condition, which is precisely the error surface the typed target
removes.

## 5.3 The Stream Mode

A lambda outside every tier — a user-defined function, a captured host variable, a nested
computation — exits the SQL mode. The stream carrier executes the accumulated
SQL-translatable prefix DB-side, materialises the survivors (bounded), and evaluates the
remaining operators row-by-row in the GCP tree-walking interpreter, which is profile-tuned
for this per-row workload (inline-slot lexical environments, enum-indexed operator
dispatch; 26–34% wall-clock reduction over the untuned interpreter on collection-pipeline
microbenchmarks). Every VirtualSet operator that type inference advertises exists on every
carrier — lazy, stream, and projected — a surface-parity property enforced by the oracle's
regression families, because a member present in the type but absent on one carrier would
convert a type-clean chain into a runtime failure.

## 5.4 Bounded Materialisation and `STREAMING_OVERFLOW`

Every SQL→stream transition materialises through one guarded path. When the chain carries
no explicit row limit, a pre-flight `COUNT` round-trip checks the candidate-set size; if it
exceeds the configured safety limit (default 10,000 rows) the interpreter raises a
structured `STREAMING_OVERFLOW` — carrying the size and the limit, surfaced to the loop as
a repairable signal with a narrowing hint — and materialises nothing. There is no
silent-truncation third state: an earlier formulation truncated at the limit and returned a
plausible-but-wrong aggregate, which is exactly the failure class this paper exists to
eliminate; the guard replaced it, and a regression test pins raise-not-truncate behaviour.
Within budget, the stream mode produces the multiset the chain denotes; beyond budget, it fails
explicitly.

## 5.5 Mode Parity, Stated Exactly

The two modes are intended to implement the same read semantics, and we state the parity claim
at the strength the evidence supports: empirically pinned by the oracle and failure sweep.

**Claim (mode parity).** For type-clean chains within the translatable tiers, GCP2SQL and
GCP2Stream produce identical result multisets, verified by the parity oracle over the
operator-composition space exercised by the evaluation corpora, and confirmed at scale by
the failure sweep of §8-bis R2: across every failure of the closing runs, re-execution with
pushdown disabled produced zero divergences.

Three primitive-semantics divergences between the database engine and the host interpreter
were found by exactly this oracle during development and aligned to SQL semantics:
NULL-excluding aggregates (`AVG`/`SUM`/`MAX` over nullable columns), text-domain extrema
(`MAX` over dates/strings), and NULL propagation in arithmetic. Each is now a pinned parity
regression family. Two divergence classes remain known and open: string ordering under
database collation vs code-point comparison on locale-sensitive data, and three-valued
predicate truthiness on non-boolean predicate expressions; neither is exercised by the
evaluation workloads, and both are excluded from the claim's scope. The companion GCP
report gives a semantic-preservation argument for the translation; no claim in this paper
depends on it — the oracle and the sweep carry the execution claims.

**Claim (mode transparency).** The mode decision is the interpreter's alone. The loop
dispatches a type-clean chain and receives a result or an overflow signal; the model that
generated the chain is blind to the mode. Transparency keeps the substrate decision (is the
chain type-clean?) orthogonal to the execution decision (which engine runs it?) — and it is
what lets the write chain reuse the stream engine with the guarantees of §7 attached,
unchanged.

Mode transparency has a further consequence for the LLM-facing surface. VirtualSet is the
generation IR: the model emits a typed navigation expression, not a dialect SQL string.
GCP2SQL is then a *pluggable lowering* from that IR to a concrete database engine. The
evaluation artifact uses one such plugin (SQLite, matching BIRD's grader); other engines are
reached by swapping the lowering, not by re-authoring the expression language or the exemplars
that teach it. Prompt exemplars — whether recipe guidance, one-shot demos, or few-shot
VirtualSet traces — remain dialect-agnostic because they never encode engine-specific SQL.
This is an architectural consequence of the IR/plugin split, not a multi-dialect accuracy
claim: the measured comparison in §8 stays on a single engine. It is also orthogonal to the
prompt-lever ablations of §8-bis, which ask whether few-shot *gains transfer across BIRD
worlds*, not whether exemplars must be rewritten when the backend dialect changes.

## 5.6 Engineering Notes

**Query volume.** Lazy collection abstractions are routinely criticised for hiding query
volume, so we state ours. The classic N+1 hazard — a per-element correlated statement after
materialisation — is addressed for the common shapes: reverse-edge traversals batch into a
single union/`IN`-subquery statement (a sound-or-bail merge that falls back to per-element
statements rather than risk semantic drift), and reverse-edge `any()` under filters
compiles to `EXISTS` instead of executing per row. Two shapes still execute per-element
round-trips — a forward edge dereferenced inside an untranslatable filter, and nested
aggregates over materialised sets — and every execution records its SQL to a structured
log, so the volume is observable in the artifact rather than hidden.

**Reproducibility.** The interpreter logs every chain's mode, emitted SQL, and result;
the log replays any execution offline against a frozen schema snapshot and ships with the
artifact.

**Footprint.** The dual-mode layer is ≈3,000 lines of Java — the translation tiers plus the
three carriers and their grouping/aggregation helpers — hosted in the ontology runtime; the
Outline parser, the GCP engine, and the Entitir platform are separate, larger components
consumed by it.

The next section develops the loop that drives the model to a type-clean chain in the first
place.
