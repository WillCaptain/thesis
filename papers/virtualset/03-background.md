# 3. Background: The GCP Substrate

VirtualSet is a system built on the **GCP (Generic Constraints Projection) substrate**, whose
formal development — definitions, derivation rules, theorem statements, proofs — lives in a
companion technical report [@dli-paper]. We cite that report as *background only*: no claim
of this paper depends on its results, and every execution-level guarantee claimed here is
carried by this paper's own evidence (the parity oracle and failure sweeps of §5 and
§8-bis). This section summarises what VirtualSet consumes from the substrate and fixes
notation.

## 3.1 GCP and Its Mechanisms

GCP combines a structural compatibility mechanism, four-dimensional constraint projection,
and a fluent-chain projection extension. These mechanisms are developed formally in the GCP
paper [@dli-paper] §3–§5. We describe them only at the granularity needed for the rest of
this paper:

**OEM (Outline Equational Matching).** OEM is GCP's structural subtyping mechanism
on the Outline type lattice: one type satisfies another by member shape, not by nominal class
identity. It is open to extension, so new entity declarations and edge types integrate without
revising the existing relation. The formal derivation system and preorder results are in the
GCP report [@dli-paper] §3.

For VirtualSet, OEM provides the subtyping algebra over which the `VirtualSet<a>` base type and its entity-specific extensions are organised (§4). When `Employees ≼ VirtualSet<Employee>`, the entity collection inherits the base type's operator algebra under standard structural subtyping rules.

**Four-dimensional constraint projection.** GCP projects the current chain prefix
against the live receiver type and returns the legal closure. For VirtualSet, that means the
checker can ask, at `employees.filter(...).`, which fields, edges, actions, and collection
operators are legal on the receiver that remains after the prefix. This is the mechanism that
makes dynamic-language LLM emissions legally checkable before execution. Internally, the GCP
report models unresolved parameters as generic values with monotone constraint dimensions and
proves the projection and convergence properties needed by the implementation [@dli-paper] §4.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.9\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  fthreebox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.4cm, minimum height=0.85cm, align=center},
  fthreenote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=3.3cm, minimum height=0.6cm, align=center, font=\scriptsize},
  fthreearr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[fthreebox] (generic) at (0,0) {\textbf{Genericable $\langle a\rangle$}\\four monotone\\constraints};
\node[fthreenote, above left=0.45cm and 0.65cm of generic] (decl) {declaredToBe\\annotation};
\node[fthreenote, below left=0.45cm and 0.65cm of generic] (ext) {extendToBe\\values seen};
\node[fthreenote, above right=0.45cm and 0.65cm of generic] (has) {hasToBe\\contextual requirement};
\node[fthreenote, below right=0.45cm and 0.65cm of generic] (def) {definedToBe\\structural access};
\node[fthreebox, right=1.35cm of generic] (proj) {\textbf{projection}\\actual receiver\\+ OEM check};
\node[fthreebox, right=1.35cm of proj] (ok) {concrete outline\\e.g. Employee};
\node[fthreenote, below right=0.65cm and 1.0cm of proj] (bad) {\texttt{e.retirementEligible}\\FIELD\_NOT\_FOUND};
\draw[fthreearr] (decl) -- (generic);
\draw[fthreearr] (ext) -- (generic);
\draw[fthreearr] (has) -- (generic);
\draw[fthreearr] (def) -- (generic);
\draw[fthreearr] (generic) -- (proj);
\draw[fthreearr] (proj) -- node[above, font=\scriptsize] {satisfies} (ok);
\draw[fthreearr] (bad.north) -- node[right, font=\scriptsize] {not in closure} (proj.south);
\end{tikzpicture}}
\caption{GCP constraint projection. Four dimensions populate a stable definition-time
Genericable template; a fresh projection session checks the actual receiver against a copied
template without rewriting the definition, and rejects accesses outside the receiver closure.}
\label{fig:3}
\end{figure}
```

For VirtualSet, the runtime surface of GCP is `can_chain(prefix)`. Given a chain prefix, the
engine returns the closure of operators legal at the current chain state. The expression is
therefore not merely parsed; each member access is projected against the live receiver type. A
hallucinated member becomes a failed inference obligation with a receiver-specific closure,
not a database/runtime event. The same receiver-scoped surface is where principal-aware
authorization can attach (§10.2): intersecting the type-legal closure with authorized members
turns access control into a pre-execution projection, not a post-hoc check on generated SQL.
The projection cost characterized in the GCP report is the latency-budget anchor for §5 and §6.

**The future-`this` projection extension.** Future `this` is the GCP extension that keeps a fluent expression
receiver-typed after inherited collection operators. A base operator such as `filter` can be
declared once on `VirtualSet<a>`, yet when it is called on `Employees`, the result remains an
employee collection rather than degrading to a generic container. The formal rule and
preservation result are in the GCP report [@dli-paper] §5.

```{=latex}
\begin{figure}[t]
\centering
\resizebox{0.9\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  ffourbox/.style={draw, rounded corners=3pt, fill=gray!5, minimum width=3.9cm, minimum height=0.78cm, align=center},
  ffourbad/.style={draw, rounded corners=3pt, fill=gray!12, minimum width=3.9cm, minimum height=0.78cm, align=center},
  ffourarr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[font=\bfseries] at (0,0.85) {without future \texttt{this}};
\node[font=\bfseries] at (5.4,0.85) {with future \texttt{this}};
\node[ffourbox] (a1) at (0,0) {\texttt{employees}\\VirtualSet<Employee>};
\node[ffourbad, below=0.35cm of a1] (a2) {\texttt{.filter(...)}\\VirtualSet<a>};
\node[ffourbad, below=0.35cm of a2] (a3) {\texttt{.assignedLaptop()}\\unknown member};
\node[ffourbox] (b1) at (5.4,0) {\texttt{employees}\\VirtualSet<Employee>};
\node[ffourbox, below=0.35cm of b1] (b2) {\texttt{.filter(...)}\\this = VirtualSet<Employee>};
\node[ffourbox, below=0.35cm of b2] (b3) {\texttt{.assignedLaptop()}\\entity edge visible};
\draw[ffourarr] (a1) -- (a2);
\draw[ffourarr] (a2) -- (a3);
\draw[ffourarr] (b1) -- (b2);
\draw[ffourarr] (b2) -- (b3);
\node[draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, align=center, font=\scriptsize, below=0.55cm of b3, minimum width=7.5cm]
  {chain operators can be inherited without losing entity-specific fields and edges};
\end{tikzpicture}}
\caption{Future \texttt{this}. A generic stream operator that returns the base type erases the
entity dimension; future \texttt{this} preserves the receiver's concrete VirtualSet type across
the chain.}
\label{fig:4}
\end{figure}
```

For VirtualSet, future `this` is what makes inheritance from `VirtualSet<a>` work without
losing receiver precision. An entity collection like `Employees` inherits the operator
algebra; a chain `employees.filter(...).map(...)` retains `VirtualSet<Employee>` at every step
rather than degrading to `VirtualSet<a>`. The chain-wide preservation is what keeps
entity-specific fields, edges, and actions reachable after a generic operator like
`.filter(...)`. Without it, a live ontology platform would have to recover those members by
string-keyed lookup (`get("name")`, `dict["name"]`, reflection), which is precisely the
surface an LLM can hallucinate past and the checker cannot infer through.

## 3.2 The Substrate-Requirements Paradigm (P1/P2/P3)

The GCP paper formulates a *present-before-emit ontology navigation* paradigm and identifies
three substrate properties P1, P2, P3 as jointly sufficient for that paradigm. This paper uses
the properties but does not reproduce the sufficiency argument.

The three substrate properties are:

- **P1 — Schema-bounded operator naming.** Every operator legal at any chain step is named in the schema; the closure is finite and statically enumerable.
- **P2 — Entity-dimension retention through chains.** Chain operators preserve the receiver's concrete extended type at the result.
- **P3 — Runtime candidate-closure projection.** The substrate provides `can_chain(prefix)` returning the closure of operators legal at the current chain state.

The GCP substrate delivers P1, P2, P3 as intrinsics on the Outline carrier; see [@dli-paper]
§6.3 for the mechanism-to-property correspondence. VirtualSet is the system layer
that consumes all three: P1 makes the agent loop's closure enumerable (§6.3); P2 keeps
entity-specific operators reachable across chains (§4.4); P3 is the `can_chain` projection
that the agent loop invokes at member-access checks (§6.3).

We do not claim that P1, P2, P3 are necessary for arbitrary anti-hallucination architectures.
The GCP report positions them as sufficient for this paradigm. VirtualSet's system claim is
that on this substrate, with check-before-execute applied at whole-expression granularity, the
architecture of §4–§7 yields a working typed-world data interface with the empirical profile
reported in §8-bis.

## 3.3 The Outline Carrier Language

VirtualSet is implemented on **Outline**, an expression-oriented dynamic language whose type system GCP infers. The relevant facts for this paper are:

- Outline declarations are programme text — an ontology declaration is a fragment of an Outline programme against the same type lattice as a query (Outline tech report [@outlinerepo], §2).
- Outline supports first-class functions, algebraic data types, pattern matching, and a module system.
- Outline's `this{...}` construct activates GCP's future-`this` extension; subtype extensions of a base class inherit methods that return the receiver's concrete type.

For full Outline syntax, operational semantics, and the ontology-as-program-text design, we
cite the Outline tech report [@outlinerepo]. This paper does not reproduce the language
reference.

## 3.4 Scope Boundary

This paper reformalises nothing from the substrate: the OEM derivation system, GCP's
convergence results, the future-`this` preservation theorems, and the paradigm's
sufficiency argument are the companion report's territory [@dli-paper], and the Outline
language reference is its own [@outlinerepo]. This paper builds the engineering system that
consumes them — the VirtualSet abstraction (§4), dual-mode execution (§5), the
generation-and-repair loop (§6), the guarded write chain (§7) — and carries its guarantees
on its own measurements (§8, §8-bis).

The next section develops the VirtualSet abstraction.
