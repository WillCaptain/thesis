# IS Figure Map

The canonical figure source is `papers/virtualset/latex/body.tex` (with planning notes in
`papers/virtualset/FIGURES.md`). The Information Systems version must not maintain independent
editable figure code.

Run:

```sh
python3 extract_figures.py
```

from `papers/virtualset/IS/` after changing canonical figures in `../latex/body.tex`.

## Main Paper Figures

| Original label | Original meaning | IS generated file | IS placement |
|---|---|---|---|
| `fig:1` | Two failure modes | `generated/fig-01-failure-modes.tex` | Main |
| `fig:2` | Six-layer architecture | `generated/fig-02-architecture.tex` | Main |
| `fig:7` | Dual-mode execution | `generated/fig-03-dual-mode.tex` | Main |
| `fig:8` | Generation and repair loop | `generated/fig-04-generation-loop.tex` | Main |
| `fig:9` | Guarded write chain | `generated/fig-05-write-chain.tex` | Main |
| `fig:10` | Evaluation protocol | `generated/fig-06-evaluation-protocol.tex` | Main |
| `fig:11a` | BIRD per-database margins | `generated/fig-07-bird-margins.tex` | Main |

## Appendix Figures

| Original label | Original meaning | IS generated file | IS placement |
|---|---|---|---|
| `fig:3` | GCP projection | `generated/app-fig-03-gcp-projection.tex` | Appendix |
| `fig:4` | Future `this` | `generated/app-fig-04-future-this.tex` | Appendix |
| `fig:5` | Motivating repair trace | `generated/app-fig-05-repair-trace.tex` | Appendix |
| `fig:6` | Lazy VirtualSet execution | `generated/app-fig-06-lazy-execution.tex` | Appendix |
| `fig:11b` | Repair load / baseline symmetry | `generated/app-fig-11b-repair-load.tex` | Appendix |
| `fig:11c` | Chat vs reasoner replication | `generated/app-fig-11c-model-replication.tex` | Appendix |

## Omitted Figures

None. Every current original figure environment in `../latex/body.tex` is either in the IS main
paper or the IS appendix.

## Editing Rule

Do not hand-edit files under `generated/`. If a figure needs content or data changes, update the
canonical figure in `../latex/body.tex`, then rerun `extract_figures.py`.
