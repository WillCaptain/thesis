# Path A sketch — Reactor `transform` / `compose` (not executable here)

Custom stage without forking Reactor; result type stays `Flux` — no `MyFlux.tag` after `map`.

```java
Flux<Integer> src = Flux.just(1, 2, 3);

Function<Flux<Integer>, Flux<String>> tagA =
    f -> f.map(x -> "[a] " + x);

Flux<String> out = src
    .transform(tagA)           // or compose(...)
    .filter(s -> true)
    .map(s -> "[b] " + s)      // second tag is another map — not MyFlux.tag
    .take(3);

// There is no typed: src.tag("a").filter(...).tag("b")
// unless Path B re-wraps every operator onto MyFlux.
```

Contrast Outline Listing 1: `tag` is a real family method before and after `filter`.
