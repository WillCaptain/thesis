// Path B — minimal façade so MyFlow keeps tag after map/filter/take.
// Not executable against Reactor; LOC = ceremony to retain family methods.
// Count protocol: non-blank, non-// lines (same as loc-notes.md).

final class MyFlow<T> {
    private final Flux<T> inner;

    MyFlow(Flux<T> inner) { this.inner = inner; }

    static <T> MyFlow<T> fromArray(T[] xs) {
        return new MyFlow<>(Flux.fromArray(xs));
    }

    MyFlow<String> tag(String t) {
        return new MyFlow<>(inner.map(x -> "[" + t + "] " + x));
    }

    <R> MyFlow<R> map(Function<T, R> f) {
        return new MyFlow<>(inner.map(f));
    }

    MyFlow<T> filter(Predicate<T> p) {
        return new MyFlow<>(inner.filter(p));
    }

    MyFlow<T> take(long n) {
        return new MyFlow<>(inner.take(n));
    }

    List<T> toList() {
        return inner.collectList().block();
    }
}

// call site (same shape as Outline Listing 1):
// MyFlow.fromArray(...).tag("a").filter(...).tag("b").take(3).toList();
