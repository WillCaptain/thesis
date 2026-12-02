# 2. Motivating Example: When the Number Has to Be Right

> **Provenance.** This section is an *illustrative construction*, not a measured run: the
> schema is minimal by design, and the failure and repair traces are composites of failure
> classes that recur throughout the measured evaluation (§8-bis). Every quantitative claim
> in the paper lives in §8; nothing in this section is evidence.

A finance director walks up to the corporate data analyst with a question:

> *"How many employees who became eligible for retirement this year are still holding
> company laptops they have not returned? And what is the total replacement value at risk?"*

The two answers — a count and a sum — are inputs to a budget decision. If the true count is
89 and the exposure ¥750 K, but the LLM-driven agent silently reports 47 and ¥382 K, the
budget is wrong by half and the discrepancy will not surface until quarter-end audit, by
which point the director has already signed off. The question is mundane; the schema is
small; the danger is that the model produces a query that *executes successfully* and
returns *a plausible number* that is silently wrong.

## 2.1 The Ontology Fragment

Two entity types — `Employee` and `Laptop` — connected by one edge:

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

By inheriting from `VirtualSet<a>` (§4), every entity collection supports a uniform fluent
operator algebra — `filter`, `map`, `group_by`, aggregation terminals — plus edge-navigation
members generated from the declared relations. (The 1-to-1 edge is an organizational
convention chosen for readability; a 1-to-many issuance relation types as
`VirtualSet<Laptop>` and the chain acquires a `flat_map`, with the same guarantees.)

## 2.2 Baseline: a Plausibly-Wrong Number

Given the schema serialised as text, an LLM asked for a direct graph-query answer plausibly
emits:

```cypher
MATCH (e:Employee)-[:assignedLaptop]->(l:Laptop)
WHERE e.age > 65
  AND l.returned = false
RETURN count(e) AS retiring_count, sum(l.value) AS exposure_at_risk;
```

The query parses, executes, and returns a concrete row — no syntax error, no exception, no
warning — and it is wrong twice over. `l.returned` does not exist (the schema has
`returnDate: Date?`); the query engine silently evaluates it to `NULL`, the predicate
becomes `NULL`, and an entire class of laptops is dropped. And `e.age > 65` excludes the
65-year-old cohort if eligibility is inclusive — a semantic boundary the schema alone does
not decide. Neither error is the kind a parser catches; each shifts the answer by tens of
percent; together they halve the count. **The director sees a number, signs off, and the
wrong budget propagates.**

The two errors are of different kinds, and the paper is explicit about which one the
substrate eliminates. The field hallucination (`l.returned`) is *structurally blocked*: a
typed target makes it a compile-time rejection. The boundary semantics (`>` vs `>=`) is
domain knowledge; no type system supplies it. It is addressed — like all value- and
convention-grounding — by the metadata channels the evaluation discloses and ablates
(§8.2), not by the guarantee. §1.3 draws this boundary precisely.

## 2.3 VirtualSet: Rejection Before Execution

Asked the same question against the same world, with the generation target a VirtualSet
expression type-checked by GCP before anything executes (§6), the loop behaves as follows:

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.92\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  ffivebox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.4cm, minimum height=0.78cm, align=center},
  ffivenote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=3.4cm, minimum height=0.62cm, align=center, font=\scriptsize},
  ffivearr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[ffivebox] (q) at (0,0) {question\\retiring employees\\with laptops?};
\node[ffivebox, right=0.85cm of q] (a1) {attempt 1\\\texttt{retirementEligible}};
\node[ffivenote, below=0.45cm of a1] (e1) {FIELD\_NOT\_FOUND\\members include age};
\node[ffivebox, right=0.85cm of a1] (a2) {attempt 2\\\texttt{devices()}};
\node[ffivenote, below=0.45cm of a2] (e2) {FIELD\_NOT\_FOUND\\edge is assignedLaptop};
\node[ffivebox, right=0.85cm of a2] (a3) {attempt 3\\age + assignedLaptop\\returnDate null};
\node[ffivebox, right=0.85cm of a3] (ans) {type-clean\\one SQL statement\\count = 89};
\draw[ffivearr] (q) -- (a1);
\draw[ffivearr] (a1) -- node[above, font=\scriptsize] {repair from closure} (a2);
\draw[ffivearr] (a2) -- node[above, font=\scriptsize] {repair from closure} (a3);
\draw[ffivearr] (a3) -- node[above, font=\scriptsize] {execute} (ans);
\draw[ffivearr] (e1.north) -- (a1.south);
\draw[ffivearr] (e2.north) -- (a2.south);
\end{tikzpicture}}
\caption{Generation-and-repair trace. Token-anchored GCP errors expose the missing symbol and
the receiver closure, allowing the LLM to repair the expression before any database execution.}
\label{fig:5}
\end{figure}
```

```text
# Attempt 1 — one shot.
employees.filter(e -> e.retirementEligible)
                       ^^^^^^^^^^^^^^^^^^^
FIELD_NOT_FOUND : Employee.retirementEligible
members(Employee) = [age, status, hireDate, assignedLaptop]

# Attempt 2 — repaired from the closure; a second slip on the edge name.
employees.filter(e -> e.age >= 65).filter(e -> e.devices()...
                                                ^^^^^^^
FIELD_NOT_FOUND : Employee.devices
members(Employee) = [age, status, hireDate, assignedLaptop : Employee -> Laptop]

# Attempt 3 — type-clean; executes.
let retiring = employees
  .filter(e -> e.age >= 65)
  .filter(e -> e.assignedLaptop().returnDate == null);

retiring.count();                                  // 89
retiring.map(e -> e.assignedLaptop().value).sum(); // ¥750 K
```

The whole expression is inferred by GCP — constraints built from the declared outlines,
projected against the chain; OEM decides satisfaction; future `this` keeps the entity
subtype alive through the operator chain (§3) — *before* anything executes. The feedback is
token-anchored and carries the receiver's legal members, so the repair is a focused
correction rather than a guess against a stack trace. The hallucinated identifiers of §2.2
cannot survive to execution here; what the loop does *not* supply is the `>=` boundary — in
the measured evaluation that class of knowledge arrives as benchmark-provided evidence,
identically visible to both arms (§8.3).

## 2.4 Why Member-Access Granularity, Not Token-Level

Constrained decoding (LMQL [@beurerkellner-2023-lmql], Outlines [@willard-2023]) guards
generation token by token against a precomputable grammar. An ontology-grounded target is
not grammar-bounded in that sense: which members are legal at a chain step depends on the
*receiver type*, which depends on the chain built so far — after an edge navigation the
legal vocabulary changes entirely. The natural checkpoint is therefore the **member
access**: the closure is projected at runtime against the current receiver, one check per
`.operator` step rather than per token, and a 50-token chain carries only 5–8 such checks.
The trade-off — coarser checkpoints, compensated by whole-expression checking before
execution — is contrasted with the token-level position in §9.

## 2.5 The Write Half: the Number Becomes a Decision

The director's question does not end with a number. The next sentence is an instruction:

> *"Fine — initiate laptop recovery for those 89 people, and release the ¥750 K provision."*

Now the LLM is not reading the world; it is changing it. And here the industry's standard
safety net — execution-based checking — is structurally unavailable. A wrong `SELECT` can be
caught by comparing its result against expectation; a wrong `UPDATE` has no result to
compare until its effects are irreversible. No benchmark grades writes by executing them,
for the same reason no sane operator lets an LLM's raw `UPDATE` reach a production database.

VirtualSet's answer is that the instruction compiles to the *same kind of typed expression*
as the question did:

```outline
employees
  .filter(e -> e.age >= 65)
  .filter(e -> e.assignedLaptop().returnDate == null)
  .initiate_recovery()
```

Three protections apply, in order. The action body is type-guarded **before execution**
exactly as the read chain was — a hallucinated field, edge, or receiver is a compile-time
rejection, not a mutation (§7 reports the measurement). The action executes against the
**simulated ontology world**, not against reality: the mutation is real inside the world and
nowhere else. And the world publishes the change as an event, leaving **external
listeners** — organizational policy, a human approver, a downstream system — to decide
whether the real world executes the simulated decision (§7). The LLM's reach ends at the
world boundary.

The read half of this example shows why the typed target produces *right numbers*; the
write half shows why it is the only target on which the *decision that follows* can be made
safe at all. The rest of the paper develops the substrate that makes both halves the same
mechanism — and §8-bis measures the read half against the strongest available baseline:
direct SQL generation on SQL's own benchmark.
