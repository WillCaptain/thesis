# Appendix B. Worked Examples

> **Authoritative sources**: All examples are drawn from or compile-tested against `outline/docs/outline-language.md`, `outline/docs/cheatsheet.md`, `outline/README.md`, or `outline/outline-ai-plugin/src/main/resources/stdlib/*.outline`.

Every code block in this appendix is taken verbatim from the canonical sources or composed from constructs that the parser (`outlineParser.gm`) accepts.

## B.1 Hello World

```outline
"Hello, " + "World"
```

A single expression. Run it through the three-stage API (`outline_parse → outline_infer → outline_interpret`) and the result is the string `"Hello, World"`.

## B.2 Variables and Functions

```outline
let x = 42;
let double = n -> n * 2;
double(x)         -- 84
```

## B.3 Records and `this`

From `docs/outline-language.md` §5 and `docs/cheatsheet.md` §3:

```outline
let vec = {
    x = 3, y = 4,
    move_x = (dx: Int) -> this{ x = x + dx },
    len2   = () -> this.x * this.x + this.y * this.y
};

vec.len2();                    -- 25
vec.move_x(1).len2();           -- 32
```

`this{ x = x + dx }` returns a new record with the receiver's concrete type and `x` updated. Chain calls preserve the type.

## B.4 Closures and Mutable State

From `docs/outline-language.md` §4 (Mutable closures):

```outline
let make_counter = () -> {
    var n = 0;
    () -> { n = n + 1; n }
};

let c = make_counter();
c()    -- 1
c()    -- 2
c()    -- 3
```

The returned closure captures the mutable `n` by reference; each invocation increments and returns the new value.

## B.5 Match and Sum Types

From `docs/cheatsheet.md` §7:

```outline
outline Status = Pending{ name: String } | Approved{ boss: String };

let show = x: Status -> match x {
    Pending{ name as n }   -> n,
    Approved{ boss as n }  -> n
};

show(Pending{ name = "Will" });       -- "Will"
show(Status.Approved{ boss = "Lina" }); -- "Lina"
```

## B.6 Pattern Matching with Guards

From `docs/cheatsheet.md` §11:

```outline
let classify = x -> match x {
    0                        -> "zero",
    n if n < 0               -> "negative",
    { name, age }            -> name + "/" + to_str(age),
    (a, b)                   -> to_str(a) + "," + to_str(b),
    Circle{ r }              -> r * r,
    Circle{ r } if r > 100   -> "big",
    _                        -> "other"
};
```

## B.7 Generic Records and Self-Type Chaining

From `docs/cheatsheet.md` §8:

```outline
outline Stream = <a> {
    data:   [a],
    filter: (p: a -> Bool)  -> this{ data = data.filter(p) },
    map:    <b>(f: a -> b) -> this{ data = data.map(f) }
};

Stream{ data = [1, 2, 3, 4, 5] }
    .filter(x -> x % 2 == 0)        -- Stream<Int>
    .map(x -> x * x)                 -- still Stream<Int>
    .data;                            -- [4, 16]
```

## B.8 AiFlow — Inheritance and Future-`this`

From `stdlib/ai_flow.outline` (verbatim):

```outline
outline AiResult = Ok{ text: String } | Denied{ reason: String } | Timeout;

outline AiFlow = {
    model:    String,
    ask:      String -> AiResult,
    data:     [String],
    map:      (f: String -> String) -> this{ data = data.map(f) },
    filter:   (p: String -> Bool)   -> this{ data = data.filter(p) },
    prompt:   (r: String -> String) -> this{ data = data.map(r) },
    complete: () -> this{
        data = data
            .map(p -> ask(p))
            .filter(r -> match r { Ok{ text } -> true, _ -> false })
            .map(r -> match r { Ok{ text } -> text, _ -> "" })
    }
};
```

Every operator closes with `this{...}`, so subtypes that extend `AiFlow` retain their concrete type through inherited calls. This is the future-`this` mechanism in real working code.

## B.9 LLM Capability with Provider Tagging

From `stdlib/llm.outline` (verbatim):

```outline
outline Chunk = Delta{ text: String } | Done | Error{ reason: String };

outline LLM = {
    ask:    String -> String,
    stream: (String, Chunk -> Unit) -> Promise<Unit>
};

outline OpenAI = LLM{
    provider: #"openai",
    model:    String,
    api_key:  String,
    base_url: String
};

let open_ai = (model, api_key, base_url) ->
    __llm__<OpenAI>{
        model    = model,
        api_key  = api_key,
        base_url = base_url
    };
```

Three constructs in one short example: an ADT (`Chunk`), a base entity (`LLM`), an extension with a literal-typed `provider` tag (`OpenAI`), and a factory function using a host plugin (`__llm__<OpenAI>{...}`).

## B.10 Backward Type Inference (Informal)

From `README.md` (the "Six things Outline does" section):

```outline
let lift = sel -> pred -> entity -> pred(sel(entity));

let get_score  = player -> player.score;
let is_passing = s      -> s >= 60;

let check = lift(get_score)(is_passing);
-- GCP projects requirements backward through copied templates:
--   is_passing needs score >= 60   ⇒ score : Int
--   get_score reads player.score   ⇒ player : { score: Int }
-- Final inferred type of `check`:  { score: Int } -> Bool
```

No annotations. At definition time, GCP records value coverage and use-site requirements in separate slots; higher-order calls then project fresh template copies to connect them without rewriting the definitions.

## B.11 Module Structure

From `docs/cheatsheet.md` §12:

```outline
module org.example.demo;

import Person, greet from org.example.people;
import * from org.example.utils;

-- ... declarations ...

export Person, greet;
```

Mutual imports across modules are legal; the lazy-symbol mechanism (§6.5) resolves the cycle.

## B.12 Church Numerals

From `README.md` ("Six things Outline does", item 6):

```outline
let zero = f -> x -> x;
let succ = n -> f -> x -> f(n(f)(x));

let two   = succ(succ(zero));
let three = succ(two);

let church_add = m -> n -> f -> x -> m(f)(n(f)(x));
let decode     = n -> n(x -> x + 1)(0);

decode(church_add(two)(three));    -- 5
```

Zero annotations, full rank-1 inference. GCP types `church_add` polymorphically over the encoding's function-of-function-of-x shape.

## B.13 A Real Ontology Programme (`entitir` World Schema)

A small but real ontology pair from the `entitir` platform's world schema, demonstrating the three mechanisms §7 covers: `VirtualSet<T>` plural, `__ontology_repo__<T>` host plugin, and `Unit -> Entity?` lazy edges. (See §7.5 for the complete eight-entity schema; here we show just the Company/Department pair to keep the example small.)

```outline
outline Company = {
    id:           Int,
    name:         String,
    departments:  Unit -> Departments        -- reverse edge to plural
};

outline Companies = VirtualSet<Company>{
    departments:  Unit -> Departments        -- collection-level reverse edge
};

let companies = __ontology_repo__<Companies>;

outline Department = {
    id:         Int,
    name:       String,
    detail:     String,
    company_id: Int,
    company:    Unit -> Company,             -- forward edge to singular
    employees:  Unit -> Employees
};

outline Departments = VirtualSet<Department>{
    company:   Unit -> Companies,
    employees: Unit -> Employees
};

let departments = __ontology_repo__<Departments>;
```

The shape: singular `Company` declares its fields and reverse edge as `Unit -> Departments` (a nullary function returning the plural); plural `Companies` extends `VirtualSet<Company>` adding a collection-level reverse edge; the `__ontology_repo__<Companies>` host plugin yields the live, persisted collection.

A typed query against the live collection:

```outline
companies
    .filter(c -> c.name == "Acme")           -- inherited from VirtualSet<Company>
    .departments()                            -- collection-level reverse edge (nullary)
    .filter(d -> d.detail == "Engineering")  -- another VirtualSet filter
```

The query is type-checked through OEM, compiled through GCPToSQL (per [@vsrepo] §5) to a single SQL statement with a JOIN, and executed against the underlying persistent store. The Outline programme that wrote it sees only types — `Companies`, `Departments` — and operations — `.filter`, `.departments()` — that are well-formed under the inferred types.

Compare to §7.7's list of what Outline does *not* provide: no `@effect`, no `@event`, no built-in persistence. The ontology emerges from the combination of Outline syntax and host conventions (lazy `Unit -> Entity?` edges, `outline` declarations, and `__ontology_repo__<T>` bindings) with the system layer above the language (`VirtualSet<T>` and its operator algebra, GCPToSQL, and persistence) — not from dedicated keywords.

## B.14 Using a Host Plugin to Read Persistent Data

From `docs/cheatsheet.md` §14 and `docs/outline-language.md` §14:

```outline
let repo = __ontology_repo__<Employee>;          -- typed binding to host data
let db   = __sqlite__<Person>("jdbc:sqlite:demo.db");
```

The `__name__<T>(args?)` syntax invokes a host-registered constructor and produces a value of the declared type. The Outline programme treats the result as an ordinary typed value.

## B.15 Async / Await

From `docs/cheatsheet.md` §13:

```outline
let p1 = async (3 + 4);              -- Promise<Int>
let r1 = await p1;                   -- 7
let r2 = await (async "hi");         -- "hi"

let doubled = async_request("/api")
    .then(r -> r.body.len())
    .catch(e -> 0);
```

`async` wraps an expression as a suspended computation; `await` blocks until it resolves. Chained `.then` / `.catch` follow standard promise patterns.
