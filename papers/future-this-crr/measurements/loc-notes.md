# LOC / ceremony measurements (fill before Table 2)

**Protocol (2026-08-01):** non-blank lines; strip `//` and `#` full-line comments.
Two views: **full artifact** (helpers + call) vs **definition of family ops** (what Path B must maintain).

| Stack | File / sketch | LOC (full) | Date | Notes |
|-------|---------------|------------|------|-------|
| Outline | `snippets/outline_positive.outline` | 11 | 2026-08-01 | module+import+def+call; call-site+def only = **9** |
| JS unchecked | `snippets/js_unchecked_tag.mjs` | 36 | 2026-08-01 | helpers re-wrap every op; **unchecked**; ran `node` OK |
| Python unchecked | `snippets/python_unchecked_tag.py` | 23 | 2026-08-01 | same; ran `python3` OK |
| Reactor Path A | `snippets/reactor_compose_sketch.md` (java fence) | 10 | 2026-08-01 | **no** family `.tag` after filter — not apples-to-apples |
| Path B wrap façade | `snippets/path_b_wrap_facade_sketch.java` | 22 | 2026-08-01 | `{fromArray,tag,map,filter,take,toList}` only — real RS has dozens |

**Paper Table 2 suggestion:** emphasize Path B façade **grows with every core op** (22 lines for 4 ops vs Outline 9–11 for `tag` only); Path A LOC looks small because it **abandons** family methods.
