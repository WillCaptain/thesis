# C5 — dynamic fluency, no static chain checking.
# Run: python3 python_unchecked_tag.py


class Flow:
    def __init__(self, xs):
        self.xs = list(xs)

    def map(self, f):
        return Flow(f(x) for x in self.xs)

    def filter(self, p):
        return Flow(x for x in self.xs if p(x))

    def take(self, n):
        return Flow(self.xs[:n])

    def to_list(self):
        return self.xs


def my_flow(xs):
    class MyFlow(Flow):
        def tag(self, t):
            return my_flow(f"[{t}] {x}" for x in self.xs)

        def map(self, f):
            return my_flow(f(x) for x in self.xs)

        def filter(self, p):
            return my_flow(x for x in self.xs if p(x))

        def take(self, n):
            return my_flow(self.xs[:n])

    return MyFlow(xs)


print(my_flow([1, 2, 3]).tag("a").filter(lambda x: True).tag("b").take(3).to_list())
# my_flow([1]).filter(lambda x: True).no_such(1)  → AttributeError at runtime only
