# 4. Expressions and Patterns

> **Authoritative source**: `outline/outline/src/main/resources/outlineParser.gm` (expression rules `expression`, `if_expression`, `match_expression`, `lambda`, `factor_expression`, `is_expression`, `as_expression`) + `outline/docs/outline-language.md` §3–§11 + `outline/docs/cheatsheet.md` §5–§11

Outline is expression-oriented: every construct produces a value, including blocks, conditionals, and pattern matches. There are no statements that do not produce a value; what other languages call a "statement" is here an expression whose value is discarded.

## 4.1 Block Expressions

A block (`{ ... }`) is a sequence of statements; the value of the block is the **last expression** of the block. Statements inside are separated by `;`:

```outline
let result = {
    let x = 10;
    let y = 20;
    x + y                    -- no trailing semicolon; this is the block's value
};
result   -- 30
```

The block introduces a new lexical scope. Variables declared inside are not visible outside. The parser rule is `block ::= '{' statement* '}'`; a block ending in an expression (not a semicolon-terminated statement) yields that expression as its value.

## 4.2 Variable Binding and Assignment

Per parser rule `variable_declarator ::= ('let'|'var') assignment (',' assignment)* ';'`:

```outline
let x = 42;                  -- immutable, inferred type Int
let y: String = "hello";     -- immutable, with optional type annotation
var n = 0;                   -- mutable
n = n + 1;                   -- re-assignment via plain `=` to existing var
n += 5;                      -- compound assignment (parser supports +=, -=, *=, /=)
```

Type annotations are optional and act as *constraints* — a downstream misuse will surface as an inference error at the use site.

Destructuring is supported in both forms — entity (record) destructuring `{a, b}` and tuple destructuring `(a, b)`:

```outline
let {name, age} = person;
let (first, second) = pair;
```

## 4.3 Arithmetic, Comparison, and Boolean Operators

The parser defines operator precedence (lowest to highest): `||`, `&&`, equality (`==`, `!=`), relational (`<`, `<=`, `>`, `>=`), additive (`+`, `-`), multiplicative (`*`, `/`, `%`, `^`), unary (`-`, `!`, `++`, `--`), member access (`.`, `[]`):

```outline
1 + 2                          -- 3
10 / 3                         -- 3 (integer division when both Int)
10 % 3                         -- 1
"foo" + "bar"                  -- string concatenation
3 > 2                          -- true (relational, returns Bool)
1 == 1                         -- true (equality)
true && false                  -- false (logical AND)
true || false                  -- true (logical OR)
!true                          -- false (logical NOT)
```

The parser does support `&&` and `||` as boolean connectives — the `and_expression` and `or_expression` rules are explicit in the grammar. Documentation that says "no `&&` / `||`" is outdated or describes a different version; the current parser accepts both.

## 4.4 Conditional Expressions

The parser rule is `if_expression ::= 'if' '(' expression ')' expression ('else' expression)?`. The condition is **parenthesised** and there is no `then` keyword:

```outline
if (x > 0) "positive" else "non-positive"

if (age >= 65) "retired" else "working"

if (score >= 90) "A"
else if (score >= 80) "B"
else if (score >= 70) "C"
else "F"
```

The conditional is an expression. When a value is expected (the typical case), both branches must be present; when the value is discarded, the `else` branch is optional and the type is `Unit`.

The condition's parentheses are syntactically required — `if x > 0 then x else -x` (without parentheses, with `then`) is not accepted by the current parser.

## 4.5 Lambda Expressions

A lambda is written with `->`. Per parser rule `lambda ::= reference_type? lambda_args '->' expression ('&&&' lambda)*`:

```outline
let inc = x -> x + 1;                    -- single-parameter lambda (no parens needed)
let add = (a, b) -> a + b;               -- multi-parameter (tuple form)
let curry = x -> y -> x + y;             -- curried (right-associative ->)
let typed = (x: Int): Int -> x * x;      -- annotated; both annotations optional
```

Generic type parameters appear in `< >` before the lambda arguments:

```outline
let identity = <a>(x: a) -> x;
```

Functions in Outline are first-class: they can be returned, stored in fields, partially applied (via implicit currying), and passed to higher-order functions.

The `&&&` operator chains lambdas into a polymorphic combination; this is rarely used in user-facing code and is documented at the host-engine level.

## 4.6 Named Function Declarations

Per parser rule `function_declarator ::= Function ID reference_type? function_args (':' non_func_type)? block ';'?`:

```outline
fn greet(name: String): String {
    "Hello, " + name
}

fn factorial(n: Int): Int {
    if (n <= 1) 1 else n * factorial(n - 1)
}

fn <a, b> map_array(xs: [a], f: a -> b): [b] {
    match xs {
        []                -> [],
        [head, ...tail]  -> [f(head)] + map_array(tail, f)
    }
}
```

The `fn` keyword introduces a named function (lexer token `Function`). Named functions support recursion (the body can reference the function itself). Return type after `:` is optional.

## 4.7 Match Expressions

The `match` expression dispatches on patterns. Per parser rule `match_arm ::= pattern match_if? '->' expression`, **the arm separator is `->`**, and an arm may carry a guard `if condition`:

```outline
let describe = n -> match n {
    0                  -> "zero",
    1                  -> "one",
    n if n < 0         -> "negative",
    _                  -> "many"
};
```

Pattern forms supported by the parser (rule `match_arm`'s pattern positions):

- **Variant patterns**: `Ok{text}`, `Pending{name as n}`, `Circle{r}`
- **Symbol patterns**: bare `Symbol` for nullary variants (`Red`, `Done`)
- **Literal patterns**: `0`, `"hello"`, `true`
- **Wildcard**: `_`
- **Variable binding**: a lowercase identifier (binds the value)
- **Record destructuring**: `{name, age}` (binds two fields)
- **Tuple destructuring**: `(a, b)` (binds two positions)
- **is-patterns**: `is SomeType` (type-test pattern, surfaces from `is_match_pattern` rule)

```outline
match value {
    {name, age}              -> name + "/" + to_str(age),    -- record destructure
    (a, b)                   -> to_str(a) + "," + to_str(b),  -- tuple destructure
    Circle{r}                -> r * r,                          -- variant with field
    Circle{r} if r > 100    -> "big circle",                    -- variant + guard
    is Int                   -> "an int",                       -- type test
    _                        -> "other"
}
```

Exhaustiveness on finite sum types is warned at compile time; a trailing `_` arm makes the match total.

## 4.8 Member Access and Method Calls

Per parser rule `factor_expression '.' (ID|INT|Symbol)`, member access uses `.` and supports three target kinds:

- **`.ID`**: field or method access on a record (`person.name`, `vec.move_x(1)`)
- **`.INT`**: positional access on a tuple (`pt.0`, `triple.2`)
- **`.Symbol`**: qualified type / variant access (`Status.Approved`, `Maybe.None`)

Method calls combine member access with function call:

```outline
let nums = [1, 2, 3, 4, 5];
nums.map(x -> x * 2)                     -- [2, 4, 6, 8, 10]
nums.filter(x -> x > 2)                  -- [3, 4, 5]
nums.reduce(0, (acc, x) -> acc + x)       -- 15
```

Built-in array methods include `map`, `filter`, `reduce`, `some`, `every`, `take_while`, `drop_while`, `len`. String methods include `len`, `split`, `contains`, `sub_str`. Number methods include `abs`, `ceil`, `pow`.

Array indexing uses `[]`: `nums[0]`, `dict["key"]`.

## 4.9 The `is` / `as` Forms

Per parser rule `is_expression ::= 'is' declared_outline ('as' (ID | symbol_unpack))?` and `as_expression ::= 'as' declared_outline`:

```outline
if (v is Employee) (v as Employee).name else "unknown"

let described = v is Person as p
    ? "person named " + p.name              -- ternary; the `as p` binds the cast value
    : "not a person";
```

- `v is T` is a boolean type-test.
- `v as T` is a narrowing coercion; produces a value of type `T` if `v` is in fact a subtype, or raises an error.
- `v is T as id` is the combined form — tests and binds in one expression.

## 4.10 Async / Await

Per parser rules `async_expression ::= 'async' expression` and `await_expression ::= 'await' factor_expression`:

```outline
let p1 = async (3 + 4);                  -- Promise<Int> (suspended computation)
let r1 = await p1;                       -- 7 (unwraps the Promise)
```

The `async` form wraps an expression as a suspended computation; `await` blocks the caller until the suspended value is produced. The underlying executor model is host-specific (the runtime is JVM-based in the reference implementation).

## 4.11 The `this{...}` Copy-With Construction

Inside a record's method body, `this{f_1 = v_1, ..., f_n = v_n}` produces a new record carrying the receiver's concrete type, with the listed fields replaced. From `stdlib/ai_flow.outline`:

```outline
map:      (f: String -> String) -> this{ data = data.map(f) },
filter:   (p: String -> Bool)   -> this{ data = data.filter(p) },
```

When `AiFlow` is extended by `JudgeFlow` (see [@vsrepo] §3 example), invoking the inherited `map` on a `JudgeFlow` instance returns a value typed `JudgeFlow`, not `AiFlow` — because `this` is the *receiver*, not the *definer*. This is the value-level realisation of future `this` (formal typing rule in [@dli-paper] §5).

The same syntactic form `p{ field = value }` works on *any* record value (not only `this`); it is the universal record copy-constructor:

```outline
let q = person{ age = person.age + 1 };       -- new person with age incremented
```

## 4.12 Plugin Calls

The `__name__<T>(args)` form invokes a host-registered constructor. The `__name__` is an ordinary identifier (starts with `_`); there is no special parser rule — the parser handles it as a normal call site. From `stdlib/llm.outline`:

```outline
let open_ai = (model, api_key, base_url) ->
    __llm__<OpenAI>{
        model    = model,
        api_key  = api_key,
        base_url = base_url
    };
```

The host (in this case `outline-ai-plugin`) registers a constructor with name `"llm"`, which receives the type parameter `<OpenAI>` and the record literal `{ model = ..., api_key = ..., base_url = ... }`. The host-side runtime resolves the call. Other examples from the docs: `__sqlite__<Person>("jdbc:sqlite:db")`, `__ontology_repo__<Employee>`.

## 4.13 Identifier Resolution

Outline name resolution proceeds lexically:

1. Local bindings in the current and enclosing blocks
2. Module-level bindings in the current module
3. Imported bindings brought in via `import`
4. Built-in functions (`to_str`, `to_int`, `to_float`, etc.; always in scope)

Resolution failures at compile time produce structured errors via the inference engine (`outline_infer` stage; see §8).
