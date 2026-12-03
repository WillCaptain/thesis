# Cover Letter — IEEE Transactions on Knowledge and Data Engineering (IEEE TKDE)

**Date:** December 3, 2026  
**To:** Editor-in-Chief and Associate Editors, *IEEE Transactions on Knowledge and Data Engineering (TKDE)*  
**Manuscript Type:** Regular Paper (`main.pdf`, strict 14-page `IEEEtran` `10pt,journal,compsoc` format + 3-page Electronic Supplemental Material `supplement.pdf`)  
**Title:** *Ontology-RAG: Zero-LLM-Index Subject-Document Ontologies and Receiver-Typed VirtualSet Traversal for Multi-Hop Reasoning*  
**Author:** Qunhui Zhang (School of Software, Shanghai Jiao Tong University, Shanghai 200240, China; `will_zhang@sjtu.edu.cn`)

---

Dear Editor-in-Chief and Associate Editors,

Please find enclosed our original Regular Paper manuscript entitled **"Ontology-RAG: Zero-LLM-Index Subject-Document Ontologies and Receiver-Typed VirtualSet Traversal for Multi-Hop Reasoning"** for consideration for publication in *IEEE Transactions on Knowledge and Data Engineering (TKDE)*.

### Core Technical Contributions and Fit for IEEE TKDE

1. **Zero-LLM 12-Definition `OntologyWorld`, I/O Complexity & Structural Analysis of Multi-Hop Pathologies**:
   - **Proposition 1 (Parent-Boost Tree-Monopolization Condition)**, **Proposition 2 (Batched FK & Lazy-Stream I/O Complexity)**, and **Lemma 1 (Cross-Encoder Hidden-Bridge Inversion)** establish analytical failure/complexity bounds validated empirically across all `2,255` MultiHop-RAG queries (`AllDocs@10`: `24.75% -> 16.76% -> 13.84%`) and `n = 300` paired Wikipedia queries (`85.75% -> 87.97%` R@5, `+2.22 pp`, $p = 0.0016$; strictly held-out `idx 50..99`: `+3.06 pp` R@5, `+6.00 pp` `AllGold@5`).
   - Raw document corpora compile with **zero offline LLM calls** into a single normalized 12-definition Entitir `OntologyWorld` (`793,490` tuples across four benchmarks), lifting complete gold-chain connectivity to **`88.1%`** (MuSiQue), **`69.1%`** (2WikiMultiHopQA), and **`88.9%`** (HotpotQA).

2. **Receiver-Typed `Outline` `VirtualSet` Algebra, Cold-Start GCP Stress Audits & `pgvector` HNSW Pushdown**:
   - Building upon the general-purpose GCP `~this` type system and `VirtualSet` authority-compilation substrate (cited transparently as companion preprints [19], [20]), *this paper* contributes the zero-LLM 12-definition subject-document RAG ontology spine, the analytical monopolization and batched-hydration I/O bounds, residual-gated bipartite and lazy edge-sentence provenance `VirtualSet` operators (`nearest_residual`, `fts_residual`, `gate`, `mmr`, `rerank`, `diversify`), and the dual-mode Light/Heavy/Router multi-hop retrieval architecture.
   - Normal schema-prompted Heavy Mode compiles `85.8%–99.6%` of expressions on attempt 1 (`<10 ms`, zero SQL round-trips). Under two decoupled `n = 150` schema-blind cold-start stress audits against opaque runtime errors: (i) syntax repair (`202` error states, `<= 5` rounds) converges to **`99.5%` (`201/202`, mean `1.59` rounds)** vs. `87.6%` ($p = 0.0001$); and (ii) strict pre-DB gating (`450` chains) lifts compiled chains from `5.6%` to `52.4%` and Recall@5 from `0.0%` to **`61.7%`** ($p = 0.0001$). Live `PostgreSQLRepository + pgvector` HNSW sustains **`209.8 ms`** `p50` `nearest` pushdown at `100,000` chunks (vs. `8,179.6 ms` uncached SQLite scan).

3. **Generic Light Mode & Heavy Mode Across 5,255 Light Queries and 1,300 Heavy Queries**:
   - **Light Mode (`0` indexing LLM, `0` query LLM)**: Executing *one unmodified expression* across all corpora reaches **`86.48%` macro Recall@5** across `3,000` Wikipedia queries (`83.49%` at 109M encoder-only without cross-encoder, beating 7B `NV-Embed-v2` `80.2%` and `LinearRAG` `79.6%`; `86.39%` on the disjoint `2,850` held-out split; `+13.06 pp` over `Flat Dense + Rerank`), lifts same-reader QA by **`+12.64 pp` EM / `+13.98` F1**, and transfers zero-shot across all `N = 2,255` MultiHop-RAG news queries at **`78.45%` `Hits@4`** (leading *Inference* at **`83.33%` `SF@4`**, while ontology-free `Entitir Hybrid+Rerank+Div.` leads explicit-clause queries at **`80.71%` `Hits@4`** / `66.34%` `AllDocs@10`).
   - **Heavy Mode (`0` indexing LLM, `<= 5` rounds) & Global-$\tau$ Routing**: Reaches **`94.81%` macro Recall@5** (`74.36` F1) across `1,000` queries. On paired `n = 300`, Heavy Mode (`94.61%` R@5, `88.33%` `AllGold@5`, `78.26` planner F1) significantly outperforms a thinking-enabled same-LLM `Hybrid + Rerank` flat agent (`91.94%` R@5 [`+2.67 pp`, $p = 0.0012$], `82.33%` `AllGold@5` [`+6.00 pp`, $p = 0.0008$; **`+15.00 pp` on hidden-bridge MuSiQue**, $p = 0.0007$]), while a single global threshold ($\tau = 0.75$, `40%` budget, `14.8K` tok/q) reaches **`92.46%` macro Recall@5**.

### Editorial & Ethical Declarations

This manuscript is original work, has not been published previously, and is not under consideration for publication elsewhere. In accordance with IEEE Preprint Policy, an author preprint (`arXiv:submit/8419177`) and the complete `v1.1.0` reproducibility artifact (`64/64` SHA-256-verified logs, world snapshots, and zero-dependency verifiers at `https://github.com/WillCaptain/Ontology-RAG` and Zenodo DOI `10.5281/zenodo.24773623`, Concept DOI `10.5281/zenodo.24768576`) are publicly archived. The author declares no competing financial or personal conflicts of interest.

Sincerely,

**Qunhui Zhang**  
School of Software, Shanghai Jiao Tong University (`will_zhang@sjtu.edu.cn`)
