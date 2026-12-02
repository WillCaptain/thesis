// C9 — polymorphic `this` / `map(): this` does not construct a new concrete family.
// `new` as `this` is unsound under subclassing (classic SO / TS handbook caveat).
// Run conceptually under tsc; do not treat as paper-proof alone.

class StreamLike<T> {
  constructor(protected xs: T[]) {}
  map<U>(f: (x: T) => U): this {
    // Unsound if subclasses add state / override construction:
    return new (this.constructor as any)(this.xs.map(f));
  }
}

class Tagged<T> extends StreamLike<T> {
  tag?: string;
  withTag(t: string): this {
    this.tag = t;
    return this;
  }
}

// After map, static type may still say Tagged, but CRR-style *family construction*
// is not what `return this` / polymorphic this provides for allocating new elements.
