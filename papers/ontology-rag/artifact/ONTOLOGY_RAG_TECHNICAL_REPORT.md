# Ontology-RAG Pure-Entitir Reproducibility Artifact (`2026-12-02.v10-ccfa`)

Self-contained benchmark reproducibility archive accompanying *Ontology-RAG: Zero-LLM-Index Subject--Document Ontologies and Receiver-Typed `VirtualSet` Traversal for Multi-Hop Reasoning* (`../main.pdf`).

## Key Pure-Entitir Results (`artifact/results/`)

- `live_pure_light_3000.json` — `3,000`-query Wikipedia Light Mode (**`86.48%` Macro R@5**; **`86.39%`** on the disjoint `2,850` held-out test split).
- `live_ccfa_e2_multihop_2255.json` & `live_ccfa_e2_multihop_heavy_300.json` — MultiHop-RAG evaluation across all `N = 2,255` non-reranked pipelines + `n = 1,800` Light Mode (**`79.67%` `Hits@4`**, **`79.50%` `StrictFact@4`**) + `n = 300` Heavy + Dual-RRF (**`77.33%` `Hits@4`**) + Proposition 1 `Parent-Boosted Tree` validation.
- `live_ccfa_upgrade_master.json` — Consolidated 8-stage `VirtualSet` ablations (`N = 3,000`), `Flat Dense + Rerank` (`73.42%` R@5), paired `n = 300` Proposition 2 (`85.75% -> 87.97%` R@5, $p = 0.0016$), controlled Same-LLM `Iterative Hybrid + Rerank` agent (`82.39%` vs. `94.61%` paired Heavy R@5), GCP `repairNotes` audit (`82.5% -> 95.0%`), and `100K`-chunk `PostgreSQL + pgvector` HNSW scale benchmark (`209.8 ms` vs. `8179.6 ms`).

## One-Command Verification

```bash
python3 artifact/scripts/verify_paper_tables.py
```
