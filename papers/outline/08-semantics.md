# 8. Operational Semantics (Sketch)

> **Authoritative sources**: `outline/spec/architecture.md` (module boundary description) + `outline/docs/quickstart.md` (the three-stage API) + `outlineParser.gm` (block / expression evaluation order)

This section sketches Outline's operational semantics — enough to understand how programmes execute. The full small-step relation, AST representation, and runtime data layout are documented in the open-source artefact [@outlinerepo].

## 8.1 The Three Stages: parse → infer → interpret

The Outline runtime exposes the language as three sequential stages, each available as a separate SDK call:

1. **`outline_parse`** — syntactic stage. Input: source string. Output: AST (the `gcp.ast.AST` object attached to a target ASF). Syntactic errors surface here with token positions.
2. **`outline_infer`** — type-inference stage. Input: AST. Output: type-resolved AST with inferred types on every node. Type errors surface here with structured location information.
3. **`outline_interpret`** — runtime stage. Input: type-resolved AST. Output: the value of the programme's last expression.

The architecture spec (`outline/spec/architecture.md`) is explicit that the Outline module is the *language frontend* — lexing, parsing, AST construction — while type inference and interpretation are delegated to the GCP engine. The boundary keeps the three concerns separable: a host can run only `outline_parse` for syntax-aware tooling, only `outline_parse + outline_infer` for type-aware IDE features, or all three for execution.

## 8.2 Two Parsing Modes: Isolated vs Shared-ASF

From `outline/docs/quickstart.md`, the parser supports two modes:

- **Isolated** (`new OutlineParser()`): each `parse()` call creates a fresh ASF. Cross-module imports are not resolved across separate parse calls.
- **Shared-ASF** (`new OutlineParser(new GCPConverter(asf))`): multiple parse calls accumulate into one ASF. Cross-module imports are resolved against the shared ASF.

Isolated mode is the default for unit tests and single-module use; shared-ASF mode is used when a host loads multiple module files.

## 8.3 Evaluation Strategy

Outline uses **eager evaluation** for ordinary expressions: arguments to a function call are evaluated before the call dispatches. Exceptions:

- **Conditionals**: `if (cond) thenExpr else elseExpr` — only the chosen branch is evaluated.
- **Async**: `async expr` produces a suspended computation; `await` blocks until it completes.
- **Lazy module loading**: cross-module references are resolved lazily at load time (§6.6), not at every reference site.
- **Stream stdlib**: the `Stream` abstraction in `stdlib/stream.outline` is lazy by design (operators build a pipeline; `subscribe` drives execution).

Within an expression, evaluation order is left-to-right.

## 8.4 Block Evaluation

A block `{ stmt; stmt; expr }` evaluates each statement in order. The value of the block is the last expression (an expression without a trailing semicolon). From `cheatsheet.md` §5:

```outline
let f = x -> {
  let sq = x * x;
  sq + 1                          -- no trailing `;` → this is the return value
};
```

A block that ends with a semicolon-terminated statement has value `Unit`.

## 8.5 Conditional Evaluation

`if (cond) thenExpr else elseExpr`: evaluate `cond` first; if truthy, evaluate and return `thenExpr`; otherwise evaluate and return `elseExpr`. The two branches must produce compatible types (OEM-joinable).

## 8.6 Function Application

`f(arg)`: evaluate `f` to a closure, then evaluate `arg`, then apply the closure. Closures capture the lexical environment at the point of definition. From `outline-language.md` §4:

```outline
let make_counter = () -> {
    var n = 0;
    () -> { n = n + 1; n }            -- returned closure captures `n`
};
let c = make_counter();
c()    -- 1
c()    -- 2
c()    -- 3
```

The captured `n` is shared across invocations of the returned closure (the closure references the *variable* `n`, not a value snapshot).

## 8.7 Record Access and Method Calls

`record.field` accesses the field's value. If the field is a lambda (i.e., a method), `record.method(args)` evaluates: (1) the record, (2) the method's lambda value bound as `this`, (3) the arguments, (4) the lambda body with `this` bound to the receiver.

The `this{...}` form inside a method body produces a new record with the receiver's *concrete* type:

```outline
let inc_age = person.birthday();     -- assume birthday returns this{ age = this.age + 1 }
inc_age.age                          -- person.age + 1
```

If `person` is a `Manager` (an extension of `Employee`), `inc_age` is `Manager`-typed, not `Employee`-typed. This is the value-level realisation of future `this`; the formal typing rule is in [@dli-paper] §5.

## 8.8 Pattern Matching

`match e { pattern_1 -> arm_1, pattern_2 -> arm_2, ... }`: evaluate `e` to a value `v`; for each pattern in declaration order, attempt to match `v`; on match, evaluate the corresponding arm in an extended environment that binds pattern variables; return the arm's value.

Patterns include literals, wildcards (`_`), variable bindings, variant patterns (`Ok{text}`), record destructure (`{name, age}`), tuple destructure (`(a, b)`), and is-patterns (`is SomeType`). Each arm may carry a guard `if cond`; the guard is checked after the pattern matches and before the arm fires.

Exhaustiveness is checked at the inference stage for finite sum types; non-exhaustive matches produce a warning. A wildcard arm makes the match total.

## 8.9 Async and Await

`async expr` wraps `expr` as a `Promise<τ>` (where `τ` is `expr`'s type). The underlying executor model is host-specific. `await promise` blocks the current evaluation until the promise resolves and returns its value.

Promises support method-style chaining: `promise.then(f)` produces a new promise applying `f` to the resolved value; `promise.catch(g)` handles errors.

## 8.10 Host Plugin Calls

`__name__<T>(args)` is an ordinary call to a host-registered constructor. The runtime looks up the constructor by name (the `__name__` identifier is just an `ID` token; the `__` prefix is a naming convention, not a language feature). The host-side Java code receives the type argument and the value arguments and produces a value of the declared return type.

Plugin calls block the calling Outline expression until the host-side code returns; they are not asynchronous unless explicitly wrapped in `async`.

## 8.11 Multi-Module Fixed-Point Loading

When multiple modules are loaded in shared-ASF mode, the GCP engine runs a fixed-point inference algorithm: `inferModule` is called on each module; if any module's inferred state changes, the iteration repeats. The fixed-point converges in `O(M·N·|𝕋|)` steps (per [@dli-paper] §4.7 Theorem 4.6) and is order-independent (Theorem 4.7) under standard preconditions.

The user-visible consequence: mutual cross-module references "just work" without manual ordering, and any cross-module type change propagates through the type-checker in one re-load.

## 8.12 What Is Not Specified Here

The following are out of scope for this report:

- **Memory model and garbage collection** — JVM runtime in the reference implementation.
- **Concurrency model details** — the `async`/`await` syntax is described; the underlying executor (single-threaded event loop vs thread pool) is platform-specific.
- **Network and I/O semantics** — handled by host plugins; the language itself is I/O-pure.
- **Compilation strategy** — the reference interpreter is tree-walking. Future compilation strategies (JIT, AOT) are future work.

A full formal small-step semantics of expression reduction is a candidate piece of future formalisation work, but is not in scope for this language reference.
