# Ontology-RAG — IEEE TKDE, arXiv & Zenodo Release Package (`v1.1.0`)

- **Target Primary Venue**: **IEEE Transactions on Knowledge and Data Engineering (IEEE TKDE)**
- **Live IEEE TKDE Submission Portal (IEEE Research Exchange)**: [`https://ieee.submission.researchexchange.com/journal/tkde-cs`](https://ieee.submission.researchexchange.com/journal/tkde-cs)
- **IEEE TKDE Main Manuscript PDF**: `main.pdf` (**strict 14.0 pages** in `\documentclass[10pt,journal,compsoc]{IEEEtran}` including references & biography, US Letter `612x792 pt`, `100%` embedded Type1/CID fonts, `0` Type 3 fonts, `0` Overfull boxes, `0` undefined refs)
- **IEEE TKDE Electronic Supplemental Material PDF**: `supplement.pdf` (**3.0 pages**, includes Appendix A tables + unabridged Light Mode `VirtualSet` expression + prompts, `100%` embedded fonts, `0` Overfull boxes)
- **Cover Letter PDF (1.0 Page)**: `cover_letter_tkde.pdf` (`COVER_LETTER_TKDE.md`)
- **LaTeX Source Archive (Overleaf / IEEE Portal)**: `ontology-rag-overleaf.zip` (`12` source files including `main.bbl`)
- **Published arXiv Preprint (`v1`)**: [`arXiv:2612.05414`](https://arxiv.org/abs/2612.05414) · [HTML (`arxiv.org/html/2612.05414`)](https://arxiv.org/html/2612.05414) (`submit/8419177`, `cs.IR` primary + `cs.AI`, `cs.CL`)
- **Public Flagship Code & Artifact Repository**: [`https://github.com/WillCaptain/Ontology-RAG`](https://github.com/WillCaptain/Ontology-RAG) (Release [`v1.1.0`](https://github.com/WillCaptain/Ontology-RAG/releases/tag/v1.1.0))
- **Published Zenodo Permanent DOI**: [`10.5281/zenodo.24773623`](https://doi.org/10.5281/zenodo.24773623) (Concept DOI: [`10.5281/zenodo.24768576`](https://doi.org/10.5281/zenodo.24768576))

---

## Copy-Paste Metadata for IEEE Research Exchange (`tkde-cs`)

### 1. Article Type
`Regular Paper`

### 2. Title
```text
Ontology-RAG: Zero-LLM-Index Subject-Document Ontologies and Receiver-Typed VirtualSet Traversal for Multi-Hop Reasoning
```

### 3. Plain-Text Abstract (`192` words, strictly `< 200`-word IEEE TKDE limit)
```text
Multi-hop retrieval-augmented generation confronts a sharp cost-accuracy dilemma: flat retrieval misses cross-document bridges, OpenIE Graph-RAG invokes tens of thousands of indexing LLM calls, parent-boosted containment trees monopolize single documents, and standard cross-encoders demote unstated second-hop passages. We present Ontology-RAG, a generic retrieval architecture built purely on Entitir's executable OntologyWorld and receiver-typed Outline VirtualSet algebra. With zero offline LLM calls, raw repositories compile into a normalized 12-definition subject-document ontology whose sentence-scoped SubjectMention incidences raise complete gold-chain connectivity to 88.1%, 69.1%, and 88.9% on MuSiQue, 2WikiMultiHopQA, and HotpotQA. Over this single ontology, Ontology-RAG exposes two modes: Light Mode evaluates one fixed VirtualSet expression across every corpus with zero query LLM calls via residual-gated bipartite propagation and lazy edge-sentence provenance in VirtualSet.rerank; Heavy Mode performs multi-round receiver-typed VirtualSet traversal with pre-execution Generic Constraints Projection (GCP) self-type (~this) inference and member-guided repair. Across 3,000 Wikipedia queries, Light Mode reaches 86.48% macro Recall@5 (+12.64 pp EM / +13.98 F1 in same-reader QA) and Heavy Mode reaches 94.81% Recall@5 (74.36 F1, 1,000 queries); on 2,255 MultiHop-RAG news queries, Light Mode transfers zero-shot at 78.45% Hits@4 (leading Inference at 83.33%) while ontology-free Entitir Hybrid+Rerank+Div. leads explicit-clause queries at 80.71%.
```

### 4. Keywords / Index Terms (6 terms)
```text
Multi-hop retrieval-augmented generation, executable ontology, hybrid graph-vector query processing, receiver-preserving self-types, zero-LLM graph indexing, provenance-aware reranking
```

### 5. Author Details
- **Name**: `Qunhui Zhang`
- **Affiliation**: `School of Software, Shanghai Jiao Tong University, 800 Dongchuan Road, Shanghai 200240, China`
- **Email**: `will_zhang@sjtu.edu.cn`

### 6. Files to Upload on IEEE Research Exchange
1. **Main Article File**: `/Users/imac/Documents/code/github/thesis/papers/ontology-rag/main.pdf` (`14` pages exact)
2. **Supplemental Material (for Review / Electronic Publication)**: `/Users/imac/Documents/code/github/thesis/papers/ontology-rag/supplement.pdf` (`3` pages exact)
3. **Cover Letter**: `/Users/imac/Documents/code/github/thesis/papers/ontology-rag/cover_letter_tkde.pdf` (`1` page exact)
4. **LaTeX Source Files (if requested)**: `/Users/imac/Documents/code/github/thesis/papers/ontology-rag/ontology-rag-overleaf.zip`

### 7. Standard Portal Declarations (Copy-Paste Ready)
- **Preprint / Prior Dissemination Disclosure**:
  ```text
  In accordance with IEEE Preprint Policy, an unrefereed preprint of this manuscript has been submitted to arXiv (submit/8419177), and the accompanying reproducibility artifact (v1.1.0) is archived on Zenodo (https://doi.org/10.5281/zenodo.24773623) and GitHub (https://github.com/WillCaptain/Ontology-RAG). Two cited companion preprints ([19] arXiv:2607.19693 on Generic Constraints Projection type inference; [20] arXiv:2607.18821 on general VirtualSet authority compilation) define the underlying language/runtime substrate; this manuscript presents an entirely new multi-hop RAG architecture, 12-definition Subject-Document Ontology, formal tree-monopolization / I/O / provenance bounds, residual-gated and provenance-conditioned VirtualSet operators, and all multi-hop RAG evaluations.
  ```
- **Data & Code Availability Statement**:
  ```text
  All schemas, zero-LLM world snapshots (793,490 tuples), raw per-query trajectory logs, and zero-dependency verification scripts (./reproduce.sh) are publicly available under Apache-2.0 at https://github.com/WillCaptain/Ontology-RAG and permanently archived at https://doi.org/10.5281/zenodo.24773623 (Concept DOI: 10.5281/zenodo.24768576).
  ```
- **Conflict of Interest**: `None declared.`

---

## Pre-Submission Integrity Gate (`< 10s`)
```bash
cd /Users/imac/Documents/code/github/thesis/papers/ontology-rag
./reproduce.sh && shasum -a 256 -c SHA256SUMS.txt
```
