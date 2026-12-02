// C5 — dynamic fluency, no chain type checking.
// Run: node js_unchecked_tag.mjs
// Ill-typed .noSuch(1) would also "work" until runtime if called.

function fromArray(xs) {
  return {
    map(f) {
      return fromArray(xs.map(f));
    },
    filter(p) {
      return fromArray(xs.filter(p));
    },
    take(n) {
      return fromArray(xs.slice(0, n));
    },
    toList() {
      return xs;
    },
  };
}

function myFlow(xs) {
  const base = fromArray(xs);
  return {
    ...base,
    tag(t) {
      return myFlow(base.map((x) => `[${t}] ${x}`).toList());
    },
    map(f) {
      return myFlow(base.map(f).toList());
    },
    filter(p) {
      return myFlow(base.filter(p).toList());
    },
    take(n) {
      return myFlow(base.take(n).toList());
    },
  };
}

const out = myFlow([1, 2, 3]).tag("a").filter(() => true).tag("b").take(3).toList();
console.log(out);
// Typo / illegal op: myFlow([1]).filter(() => true).noSuch(1) → runtime TypeError only
