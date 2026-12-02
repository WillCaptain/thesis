# Agent prompt: port VirtualSet IR / GCP2SQL-plugin paragraph into the released IS package

Copy everything below the line into a new agent chat.

---

## Task

Update the **released Information Systems Overleaf package** so it includes a short, understated architectural point already landed in the long draft:

> VirtualSet is the LLM-facing generation IR; GCP2SQL is a pluggable lowering to concrete DB engines; prompt exemplars (recipe / one-shot / few-shot VirtualSet traces) stay dialect-agnostic and need not be rewritten when swapping backends. This is **not** a multi-dialect accuracy claim; evaluation remains single-engine (SQLite / BIRD).

Do **not** invent new experiments, new contribution numbers, or a new C*. Do **not** contradict the paper’s zero-shot / few-shot ablation story.

## Canonical source of truth (already updated — read these first)

| File | What was added |
|------|----------------|
| `papers/virtualset/05-gcptosql.md` | Full paragraph after **Claim (mode transparency)** |
| `papers/virtualset/01-intro.md` | One sentence after the “SQL is then a read-execution strategy…” paragraph |
| `papers/virtualset/10-conclusion.md` | One sentence after the “SQL is consequently…” paragraph |
| `papers/virtualset/latex/body.md` + `papers/virtualset/latex/body.tex` | Same three insertions (Overleaf long draft) |
| `papers/virtualset/ARCHITECTURE.md` | One clarifying sentence |

**Released package to edit:**

- `papers/virtualset/IS/body.tex` (primary)
- Optionally mirror a one-line note in `papers/virtualset/IS/SUBMISSION-NOTES.md` if that file tracks architecture claims
- Recompile / refresh zip only if the package workflow expects it (`virtualset-IS-overleaf.zip`); do not invent a new build path

## Placement rules for the condensed IS body

The IS `body.tex` is much shorter than the long draft. Do **not** paste the full §5.5 essay blindly. Adapt as follows:

### 1. Dual-Mode Execution section (`\section{Dual-Mode Execution}`)

After the empirical parity / mode discussion (currently ends around the failure-sweep sentence that no residual failure is an engine mis-computation), add a **short** paragraph (≈4–6 sentences) covering:

1. VirtualSet = generation IR (LLM emits typed navigation expressions, not dialect SQL).
2. GCP2SQL = pluggable lowering; current artifact uses SQLite to match BIRD’s grader.
3. Other engines = swap lowering; do not re-author the expression language or exemplars.
4. Exemplars (recipe / one-shot / few-shot VirtualSet traces) are dialect-agnostic.
5. Explicit non-claim: architectural consequence, **not** multi-dialect accuracy; measured comparison stays on one engine.
6. Explicit orthogonality: this is **not** the same as the few-shot ablation that found gains do not transfer across BIRD *worlds*.

Use the long-draft paragraph in `05-gcptosql.md` / `latex/body.tex` as wording source; compress for IS page budget.

### 2. Introduction (early “SQL is therefore an execution strategy…” sentence)

Add **one sentence only**, matching the long draft:

> Because the LLM emits VirtualSet rather than dialect SQL, the same expression surface can be lowered by different GCP2SQL plugins without rewriting prompt exemplars — an architectural consequence of dual-mode execution, not a multi-engine evaluation claim.

(Adjust section cross-reference to whatever heading name IS uses — e.g. Dual-Mode Execution — not “§5” if IS numbering differs.)

### 3. Conclusion / closing architecture paragraph

If IS has a closing paragraph that says SQL is the execution strategy / not the IR of the ontology world, add **one sentence**:

> The generation IR stays VirtualSet; dialect choice lives behind a pluggable GCP2SQL lowering, so prompt exemplars need not encode engine-specific SQL.

If no such paragraph exists, skip rather than invent a new conclusion subsection.

## Hard constraints (do not violate)

- **Tone:** understated systems consequence; not a headline result.
- **Do not claim:** multi-DB accuracy, Postgres/MySQL numbers, “few-shot suddenly works,” or “gossip-robust emission.”
- **Do not weaken:** zero-shot final configuration; few-shot excluded because gains did not generalize across BIRD databases.
- **Do not renumber** contributions C1–C3 or add a new contribution bullet unless the user later asks.
- **Do not** change figures, tables, BIRD numbers, or related-work claims.
- Keep LaTeX style consistent with surrounding IS prose (`\emph{...}`, `---`, `\texttt{...}` as used nearby).
- Preserve anonymous / venue framing already in the IS package.

## Suggested compressed paragraph (may edit for fit)

```latex
Mode transparency has a further consequence for the LLM-facing surface.
VirtualSet is the generation IR: the model emits a typed navigation expression,
not a dialect SQL string. GCP2SQL is then a \emph{pluggable lowering} from that
IR to a concrete database engine. The evaluation artifact uses one such plugin
(SQLite, matching BIRD's grader); other engines are reached by swapping the
lowering, not by re-authoring the expression language or the exemplars that
teach it. Prompt exemplars --- recipe guidance, one-shot demos, or few-shot
VirtualSet traces --- remain dialect-agnostic because they never encode
engine-specific SQL. This is an architectural consequence of the IR/plugin
split, not a multi-dialect accuracy claim: the measured comparison stays on a
single engine. It is also orthogonal to the prompt-lever ablations, which ask
whether few-shot gains transfer across BIRD worlds, not whether exemplars must
be rewritten when the backend dialect changes.
```

## Done criteria

1. `IS/body.tex` Dual-Mode section contains the IR/plugin paragraph (compressed).
2. Intro has the one-sentence pointer (if the SQL-as-execution-strategy sentence exists).
3. Conclusion has the one-sentence echo only if a natural insertion point exists.
4. No new measured claims; no conflict with zero-shot / few-shot ablation wording.
5. Package still compiles conceptually (no broken refs); report any compile issues.

## Out of scope

- Long-draft markdown under `papers/virtualset/0*.md` and `latex/` (already updated).
- New multi-dialect experiments.
- Rewriting the abstract or contribution list unless a single clause fits without ambition creep.
