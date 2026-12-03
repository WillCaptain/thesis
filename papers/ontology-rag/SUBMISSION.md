# Ontology-RAG — IEEE TKDE, arXiv & Zenodo Release Package (`2026-12-02.v11-ccfa`)

- **Target Primary Venue**: **IEEE Transactions on Knowledge and Data Engineering (IEEE TKDE)** (CCF-A)
- **IEEE TKDE Main Manuscript PDF**: `main.pdf` (**strict 14 pages** in `\documentclass[10pt,journal,compsoc]{IEEEtran}` including references & biography, `0` Overfull boxes, `0` undefined refs)
- **IEEE TKDE Electronic Supplemental Material PDF**: `supplement.pdf` (**strict 2 pages**, `0` Overfull boxes, `0` undefined refs)
- **Cover Letter**: `COVER_LETTER_TKDE.md`
- **Overleaf / IEEE Author Portal Source Zip**: `ontology-rag-overleaf.zip`
- **Pure-LaTeX arXiv Upload Bundle**: `ontology-rag-arxiv.tar.gz` (includes compiled `main.bbl` for arXiv AutoTeX)
- **Standalone Zenodo / GitHub Release Artifact Archive**: `ontology-rag-artifact-v11-ccfa.tar.gz` (`artifact/` directory with `61/61` SHA-256 checksums in `artifact/MANIFEST.json`)
- **Published Zenodo DOI**: [`10.5281/zenodo.24768577`](https://doi.org/10.5281/zenodo.24768577) (Concept DOI: [`10.5281/zenodo.24768576`](https://doi.org/10.5281/zenodo.24768576); Record: [`https://zenodo.org/records/24768577`](https://zenodo.org/records/24768577))
- **GitHub Release**: [`https://github.com/WillCaptain/thesis/releases/tag/ontology-rag-v11-ccfa`](https://github.com/WillCaptain/thesis/releases/tag/ontology-rag-v11-ccfa)
- **arXiv Preprint Submission**: `submit/8419177` (`cs.IR`, status: `submitted`)

## Abstract (`184` words, `< 200`-word IEEE TKDE limit)

```text
Multi-hop retrieval-augmented generation confronts a sharp cost-accuracy dilemma: flat retrieval misses cross-document bridges, OpenIE Graph-RAG invokes tens of thousands of indexing LLM calls, parent-boosted containment trees monopolize single documents, and standard cross-encoders demote unstated second-hop passages. We present Ontology-RAG, a generic retrieval architecture built purely on Entitir's executable OntologyWorld and receiver-typed Outline VirtualSet algebra. With zero offline LLM calls, raw repositories compile into a normalized 12-definition subject-document ontology whose sentence-scoped SubjectMention incidences raise complete gold-chain connectivity to 88.1%, 69.1%, and 88.9% on MuSiQue, 2WikiMultiHopQA, and HotpotQA. Over this single ontology, Ontology-RAG exposes two generic modes: Light Mode, which evaluates one fixed VirtualSet expression across every corpus with zero query LLM calls using residual-gated bipartite propagation and lazy edge-sentence provenance inside VirtualSet.rerank; and Heavy Mode, which performs multi-round receiver-typed VirtualSet traversal with pre-execution Generic Constraints Projection (GCP) self-type (~this) inference and member-guided repair. Across 3,000 Wikipedia queries and MultiHop-RAG news queries, Light Mode reaches 86.48% macro Recall@5 (+12.64 pp EM / +13.98 F1 in same-reader QA) and 78.45% Hits@4 (78.23% verbatim StrictFact@4), while Heavy Mode reaches 94.81% macro Recall@5 and 74.36 F1 across 1,000 queries.
```

---

## Step-by-Step Upload & Publication Checklist

### Step 1 — Pre-Upload Integrity Gate (Local 2-Second Check)
```bash
cd papers/ontology-rag
python3 artifact/scripts/verify_paper_tables.py
```
Expected: `ALL 7/7 PURE-ENTITIR CCF-A VERIFICATION CHECKS PASSED WITH ZERO DISCREPANCIES.`

### Step 2 — Mint Archival Artifact DOI (Zenodo / GitHub Release)
1. Upload **`ontology-rag-artifact-v11-ccfa.tar.gz`** to **Zenodo** (Dataset / Software record) or attach it to a tagged GitHub Release (`v2026.12.02-v11-ccfa`).
2. Suggested Title: *Ontology-RAG Pure-Entitir Reproducibility Artifact (v11-ccfa): 4 Zero-LLM Worlds, 5,255 Light & 1,300 Heavy Trajectories, Causal GCP-for-RAG Ablation, and 100K pgvector Benchmarks*.
3. Copy the minted Zenodo DOI (if desired for camera-ready) alongside the bundled `artifact/` directory.

### Step 3 — Post Preprint on arXiv (`cs.IR` primary; cross-list `cs.DB`, `cs.CL`, `cs.PL`)
1. Start a new submission at `https://arxiv.org/submit` under **Computer Science -> Information Retrieval (`cs.IR`)**, cross-listed to **`cs.DB`** and **`cs.CL`**.
2. Upload **`ontology-rag-arxiv.tar.gz`** (contains `main.tex`, `main.bbl`, `refs.bib`, `sections/00-metrics.tex`..`06-conclusion.tex`; you may also attach `supplement.pdf` as an Ancillary File or toggle `\includeappendixtrue` if single-PDF appendix is preferred).
3. Paste the `184`-word plain-text Abstract above and verify AutoTeX PDF preview (`14` pages, `0` `??` references).

### Step 4 — Submit Regular Paper to IEEE TKDE (`https://ieee.atyponrex.com/journal/tkde-cs`)
1. Open the IEEE TKDE Author Portal at `https://ieee.atyponrex.com/journal/tkde-cs` (IEEE Research Exchange `siteName=tkde-cs`) and select **Regular Paper**.
2. Upload:
   - **Main Manuscript PDF**: `main.pdf` (`14` pages exact, `IEEEtran` `10pt,journal,compsoc`)
   - **Electronic Supplemental Material**: `supplement.pdf` (`2` pages exact)
   - **LaTeX Source Archive (if requested at initial or revision stage)**: `ontology-rag-overleaf.zip`
   - **Cover Letter**: upload `cover_letter_tkde.pdf` (or paste `COVER_LETTER_TKDE.md`)
3. Paste the `184`-word plain-text Abstract above and keywords: `Retrieval-augmented generation, multi-hop question answering, executable ontology, type-safe query algebra, provenance reranking, hybrid vector-relational databases.`
