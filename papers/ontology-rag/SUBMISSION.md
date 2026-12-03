# Ontology-RAG — IEEE TKDE, arXiv & Zenodo Release Package (`v1.1.0`)

- **Target Primary Venue**: **IEEE Transactions on Knowledge and Data Engineering (IEEE TKDE)**
- **IEEE TKDE Main Manuscript PDF**: `main.pdf` (**strict 14 pages** in `\documentclass[10pt,journal,compsoc]{IEEEtran}` including references & biography, `0` Overfull boxes, `0` undefined refs)
- **IEEE TKDE Electronic Supplemental Material PDF**: `supplement.pdf` (`0` Overfull boxes, `0` undefined refs)
- **Cover Letter**: `COVER_LETTER_TKDE.md` (`cover_letter_tkde.pdf`)
- **Overleaf / IEEE Author Portal Source Zip**: `ontology-rag-overleaf.zip`
- **Pure-LaTeX arXiv Upload Bundle**: `ontology-rag-arxiv.tar.gz` (`submit/8419177`, includes compiled `main.bbl` for arXiv AutoTeX)
- **Public Flagship Code & Artifact Repository**: [`https://github.com/WillCaptain/Ontology-RAG`](https://github.com/WillCaptain/Ontology-RAG) (Release [`v1.1.0`](https://github.com/WillCaptain/Ontology-RAG/releases/tag/v1.1.0))
- **Published Zenodo Permanent DOI**: [`10.5281/zenodo.24773623`](https://doi.org/10.5281/zenodo.24773623) (Concept DOI: [`10.5281/zenodo.24768576`](https://doi.org/10.5281/zenodo.24768576))

## Abstract (`192` words, `< 200`-word IEEE TKDE limit)

```text
Multi-hop retrieval-augmented generation confronts a sharp cost-accuracy dilemma: flat retrieval misses cross-document bridges, OpenIE Graph-RAG invokes tens of thousands of indexing LLM calls, parent-boosted containment trees monopolize single documents, and standard cross-encoders demote unstated second-hop passages. We present Ontology-RAG, a generic retrieval architecture built purely on Entitir's executable OntologyWorld and receiver-typed Outline VirtualSet algebra. With zero offline LLM calls, raw repositories compile into a normalized 12-definition subject-document ontology whose sentence-scoped SubjectMention incidences raise complete gold-chain connectivity to 88.1%, 69.1%, and 88.9% on MuSiQue, 2WikiMultiHopQA, and HotpotQA. Over this single ontology, Ontology-RAG exposes two modes: Light Mode evaluates one fixed VirtualSet expression across every corpus with zero query LLM calls via residual-gated bipartite propagation and lazy edge-sentence provenance in VirtualSet.rerank; Heavy Mode performs multi-round receiver-typed VirtualSet traversal with pre-execution Generic Constraints Projection (GCP) self-type (~this) inference and member-guided repair. Across 3,000 Wikipedia queries, Light Mode reaches 86.48% macro Recall@5 (+12.64 pp EM / +13.98 F1 in same-reader QA) and Heavy Mode reaches 94.81% Recall@5 (74.36 F1, 1,000 queries); on 2,255 MultiHop-RAG news queries, Light Mode transfers zero-shot at 78.45% Hits@4 (leading Inference at 83.33%) while ontology-free Entitir Hybrid+Rerank+Div. leads explicit-clause queries at 80.71%.
```

---

## Step-by-Step Upload & Publication Checklist

### Step 1 — Pre-Upload Integrity Gate (Local 7.5-Second Check)
```bash
cd papers/ontology-rag
./reproduce.sh
```
Expected: `ALL 7/7 PURE-ENTITIR CCF-A VERIFICATION CHECKS PASSED WITH ZERO DISCREPANCIES.` + `ALL 6/6 RAW-TRAJECTORY & ZERO-LLM EXTRACTION REPRODUCTION GATES PASSED.`

### Step 2 — Archival Artifact DOI (Zenodo `10.5281/zenodo.24773623` / GitHub `v1.1.0`)
1. Published on **Zenodo** (`v1.1.0`): [`https://zenodo.org/records/24773623`](https://zenodo.org/records/24773623) (`10.5281/zenodo.24773623`).
2. Published on **GitHub**: [`https://github.com/WillCaptain/Ontology-RAG/releases/tag/v1.1.0`](https://github.com/WillCaptain/Ontology-RAG/releases/tag/v1.1.0).
3. Cited in `sections/06-conclusion.tex` (`Data and Code Availability`) and `COVER_LETTER_TKDE.md`.

### Step 3 — Post Preprint on arXiv (`cs.IR` primary; cross-list `cs.DB`, `cs.CL`, `cs.PL`)
1. Submission `submit/8419177` at `https://arxiv.org/user/` under **Computer Science -> Information Retrieval (`cs.IR`)**, cross-listed to **`cs.DB`**, **`cs.CL`**, and **`cs.PL`**.
2. Upload **`ontology-rag-arxiv.tar.gz`** (contains `main.tex`, `main.bbl`, `refs.bib`, `sections/00-metrics.tex`..`07-appendix.tex`, and `anc/supplement.pdf`).
3. Paste the `192`-word plain-text Abstract above and verify AutoTeX PDF preview (`14` pages, `0` `??` references).

### Step 4 — Submit Regular Paper to IEEE TKDE (ScholarOne / IEEE Author Portal)
1. Select **Regular Paper** in the IEEE TKDE submission portal.
2. Upload:
   - **Main Manuscript PDF**: `main.pdf` (`14` pages exact, `IEEEtran` `10pt,journal,compsoc`)
   - **Electronic Supplemental Material**: `supplement.pdf`
   - **LaTeX Source Archive (if requested at initial or revision stage)**: `ontology-rag-overleaf.zip`
   - **Cover Letter**: paste or PDF-export `COVER_LETTER_TKDE.md` (`cover_letter_tkde.pdf`)
3. Paste the `192`-word plain-text Abstract above and keywords: `Multi-hop retrieval-augmented generation, executable ontology, hybrid graph-vector query processing, receiver-preserving self-types, zero-LLM graph indexing, provenance-aware reranking.`
