# GCP paper figures

Editable TikZ sources live under `figures/`. The Overleaf package copies them into
`gcp-overleaf/figures/` and `gcp-overleaf.zip`. All fills/strokes are grayscale (`black!N`).

Paper figure numbers follow **appearance order** in the assembled body (not file numbers).

| Paper | Source file | Section |
|------:|-------------|---------|
| Fig. 1 | `fig-02-constraint-geometry.tex` | §4.4 |
| Fig. 2 | `fig-01-two-phase.tex` | §4.4 (after Def. 4.4) |
| Fig. 3 | `fig-03-bidirectional.tex` | §4.5 |
| Fig. 4 | `fig-04-receiver-preserving-this.tex` | §5.2 |
| Fig. 5 | `fig-05-category-exact.tex` | §8.2 |

## Figure 1 — Mixed-direction constraint geometry

- **Source:** `figures/fig-02-constraint-geometry.tex`
- **Insert in:** `04-gcp.md` after the validity-chain discussion (§4.4)
- **Label:** `fig:gcp-constraint-geometry`
- **Caption (current):** Mixed-direction constraint geometry for a definition `f(x)`.
  Definition-time evidence builds `τ_e`; a call projects `τ_v` into
  `τ_x'=norm(τ_e⊔τ_v)`. Definition chain `τ_e ≼ τ_d ≼ requiredShape(x)`;
  projection verifies `τ_e ≼ τ_x' ≼ τ_d ≼ requiredShape(x)`.
- **Purpose:** Show join/meet polarity and the call-local validity chain.

## Figure 2 — Stable template and fresh projection

- **Source:** `figures/fig-01-two-phase.tex`
- **Insert in:** `04-gcp.md` after Definition 4.4
- **Label:** `fig:gcp-two-phase`
- **Caption (current):** Ordinary calls discard the session without write-back; a
  partial call yields a residual function that re-enters definition-time evidence
  as its own definition (original `C_def` unchanged).
- **Purpose:** Separate stable `C_def` from disposable projection sessions.

## Figure 3 — Higher-order projection flow

- **Source:** `figures/fig-03-bidirectional.tex`
- **Insert in:** `04-gcp.md` §4.5 (`lift` example)
- **Label:** `fig:gcp-bidirectional`
- **Caption (current):** Forward flow supplies the concrete argument to a copied
  `entity` template; backward flow carries the body requirement through `pred`
  and `sel` inside the same projection session. The stable definition template
  remains unchanged.
- **Purpose:** Explain higher-order session-local flow without implying call-time
  mutation of `C_def`.

## Figure 4 — Receiver preservation with receiver-preserving `this`

- **Source:** `figures/fig-04-receiver-preserving-this.tex`
- **Insert after:** the `me.walk().talk().name` example in `05-receiver-preserving-this.md` §5.2
- **Label:** `fig:gcp-receiver-preserving-this`
- **Caption (current):** Receiver preservation on the running example
  `me.walk().talk().name`. Top: conventional base return types `walk()` as the
  definer `animal`, so `talk`/`name` are unavailable. Bottom: receiver-preserving `this`
  projects the actual receiver; the chain yields `"Will"`.
- **Purpose:** Put the Outline running example in the figure; contrast
  TypeScript-like surface syntax (writable) with typed chain retention (GCP,
  without anticipated self-types). Ontology chains such as
  `Employees.filter(...).assignedLaptop()` remain prose in §5.1 / §7.1 — not
  figure content.

## Figure 5 — Per-category exact-match rates

- **Source:** `figures/fig-05-category-exact.tex`
- **Insert in:** `08-evaluation.md` §8.2
- **Label:** `fig:gcp-category-exact`
- **Caption:** Per-category exact-match rates for GCP versus Codestral Q\&A
  on the transferable TypeEvalPy fact IDs. GCP is 100\% in every category;
  the largest gaps are in `dicts` and `assignments`.
- **Purpose:** Make the paired SOTA lead scannable; complement
  Tables `tab:gcp-typeevalpy-summary` and `tab:gcp-typeevalpy-by-category`.

## Rendering

```sh
cd papers/gcp/figures
tectonic preview.tex
```

`preview.tex` is a local harness only. Submission packaging uses
`python3 papers/gcp/latex/build.py` → `gcp-overleaf/` and `gcp-overleaf.zip`.
