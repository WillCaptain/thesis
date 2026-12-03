# Ontology-RAG — IEEE TKDE & arXiv Submission Package (`2026-12-02.v11-ccfa`)

- **Target Primary Venue**: **IEEE Transactions on Knowledge and Data Engineering (IEEE TKDE)** (CCF-A)
- **IEEE TKDE Main Manuscript PDF**: `main.pdf` (**strict 14 pages** in `\documentclass[10pt,journal,compsoc]{IEEEtran}` including references & biography)
- **IEEE TKDE Electronic Supplemental Material PDF**: `supplement.pdf`
- **Overleaf / IEEE Author Portal Source Zip**: `ontology-rag-overleaf.zip`
- **Pure-LaTeX arXiv Upload Bundle**: `ontology-rag-arxiv.tar.gz`
- **Standalone Verification Package**: `artifact/` (`python3 artifact/scripts/verify_paper_tables.py`)

## Abstract (`184` words)

```text
Multi-hop retrieval-augmented generation confronts a sharp cost-accuracy dilemma: flat retrieval misses cross-document bridges, OpenIE Graph-RAG invokes tens of thousands of indexing LLM calls, parent-boosted containment trees monopolize single documents, and standard cross-encoders demote unstated second-hop passages. We present Ontology-RAG, a generic retrieval architecture built purely on Entitir's executable OntologyWorld and receiver-typed Outline VirtualSet algebra. With zero offline LLM calls, raw repositories compile into a normalized 12-definition subject-document ontology whose sentence-scoped SubjectMention incidences raise complete gold-chain connectivity to 88.1%, 69.1%, and 88.9% on MuSiQue, 2WikiMultiHopQA, and HotpotQA. Over this single ontology, Ontology-RAG exposes two generic modes: Light Mode, which evaluates one fixed VirtualSet expression across every corpus with zero query LLM calls using residual-gated bipartite propagation and lazy edge-sentence provenance inside VirtualSet.rerank; and Heavy Mode, which performs multi-round receiver-typed VirtualSet traversal with pre-execution Generic Constraints Projection (GCP) self-type (~this) inference and member-guided repair. Across 3,000 Wikipedia queries and MultiHop-RAG news queries, Light Mode reaches 86.48% macro Recall@5 (+12.64 pp EM / +13.98 F1 in same-reader QA) and 78.45% Hits@4 (78.23% verbatim StrictFact@4), while Heavy Mode reaches 94.81% macro Recall@5 and 74.36 F1 across 1,000 queries.
```
