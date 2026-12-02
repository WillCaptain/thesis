# Paper draft — Future-This / CRR

| Field | Value |
|-------|--------|
| **Working title** | *Future-This: Constructing Concrete Stream Families for Extensible Reactive Programming* |
| **Short name** | `future-this-crr` |
| **Formal property** | Concrete Receiver Retention (CRR) |
| **Venue aim** | **SCI / EI practice · COLA-class** (not CCF-A; GCP owns TOPLAS/A-track) |
| **LaTeX (SSOT)** | [`latex/main.tex`](latex/main.tex) · PDF: [`latex/main.pdf`](latex/main.pdf) |
| **Markdown scratch** | [`paper.md`](paper.md) — notes only; do not diverge from LaTeX |
| **Evidence** | [`EVIDENCE.md`](EVIDENCE.md) · [`snippets/`](snippets/) · [`measurements/`](measurements/) |
| **Outline demos** | [`outline/docs/future-this-comparison.md`](../../../outline/docs/future-this-comparison.md) · [`outline/examples/future-this-compare/`](../../../outline/examples/future-this-compare/) |
| **Companions** | [`gcp/`](../gcp/) · [arXiv:2607.19693](https://arxiv.org/abs/2607.19693) · [`virtualset/`](../virtualset/) · [arXiv:2607.18821](https://arxiv.org/abs/2607.18821) |

## Claim in one sentence

Path A extends **behavior** but drops concrete family methods; Path B keeps the family only by **rewriting operators**; JS/Python keep fluency by **dropping chain checking**. Outline **future-this** constructs the family **and** type-checks the chain, with **JS-like, annotation-light** grammar (Flowable · AiFlow).

## Build

```bash
cd latex
tectonic main.tex
# or: pdflatex main && bibtex main && pdflatex main && pdflatex main
```

**v1 draft** in `latex/`: Abstract → Conclusion (Fig.~1, Listings, Tables, bib).

## Division of papers

| Paper | Track |
|-------|--------|
| **GCP** ([`../gcp/`](../gcp/)) | TOPLAS / CCF-A-oriented theory |
| **This (Future-This)** | SCI/EI practice · COLA |
| **VirtualSet** ([`../virtualset/`](../virtualset/)) | Application / ontology / LLM target |

Moved from `outline/docs/paper/future-this-crr/` (2026-08-01). Implementation SSOT remains in the Outline repo.
