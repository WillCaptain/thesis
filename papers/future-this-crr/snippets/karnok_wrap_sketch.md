# Path B sketch — wrap every operator (from Karnok 2016 narrative)

Primary source:  
https://akarnokd.blogspot.com/2016/03/writing-custom-reactive-base-type.html

Pattern:

```java
public class MyObservable<T> implements Publisher<T> {
    final Publisher<? extends T> actual;

    public <R> MyObservable<R> map(Function<? super T, ? extends R> mapper) {
        return create(Flowable.fromPublisher(actual).map(mapper)); // wrap again
    }
    // filter, take, flatMap, ... each re-wraps
}
```

Subclassing to share operators: base `map` returns wrong static type; F-bound + `wrap` + casts; fluent chains often must be split because inference loses the leaf subtype.

**Paper use:** Path B = “add tag” implies maintaining a full operator façade.
