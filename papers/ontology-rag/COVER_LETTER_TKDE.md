# Cover Letter — IEEE Transactions on Knowledge and Data Engineering (IEEE TKDE)

**Date:** December 3, 2026  
**To:** Editor-in-Chief, *IEEE Transactions on Knowledge and Data Engineering (TKDE)*  
**Manuscript Type:** Regular Paper (`main.pdf`, strict 14-page `IEEEtran` `10pt,journal,compsoc` format + Electronic Supplemental Material `supplement.pdf`)  
**Title:** *Ontology-RAG: Zero-LLM-Index Subject-Document Ontologies and Receiver-Typed VirtualSet Traversal for Multi-Hop Reasoning*  
**Author:** Qunhui Zhang (School of Software, Shanghai Jiao Tong University, Shanghai, China; `will_zhang@sjtu.edu.cn`)

---

Dear Editor-in-Chief and Associate Editors,

Please find enclosed our original Regular Paper manuscript entitled **"Ontology-RAG: Zero-LLM-Index Subject-Document Ontologies and Receiver-Typed VirtualSet Traversal for Multi-Hop Reasoning"** for consideration for publication in *IEEE Transactions on Knowledge and Data Engineering (TKDE)*.

### Core Technical Contributions

1. **Zero-LLM 12-Definition `OntologyWorld`, I/O Complexity & Structural Analysis of Multi-Hop Pathologies**:
   - **Proposition 1 (Parent-Boost Tree-Monopolization Condition)**, **Proposition 2 (Batched FK & Lazy-Stream I/O Complexity)**, and **Lemma 1 (Cross-Encoder Hidden-Bridge Inversion)** are validated analytically and empirically across all `2,255` MultiHop-RAG queries and `n = 300` paired Wikipedia queries (`85.75% -> 87.97%` R@5, `+2.22 pp`, $p = 0.0016$; held-out `idx 50..99`: `+3.06 pp` R@5, `+6.00 pp` `AllGold@5`).
   - Raw corpora compile with **zero offline LLM calls** into a 12-definition Entitir `OntologyWorld` (`793,490` tuples), lifting gold-chain connectivity to **`88.1%`** (MuSiQue), **`69.1%`** (2WikiMultiHopQA), and **`88.9%`** (HotpotQA).

2. **Receiver-Typed `Outline` `VirtualSet` Algebra, Cold-Start GCP Stress Audits & `pgvector` Scale-Up**:
   - Building upon the underlying GCP `~this` type system and `VirtualSet` authority-compilation substrate (cited as companion preprints [19], [20]), *this paper* contributes the zero-LLM 12-definition subject-document RAG ontology spine, analytical monopolization/I/O-complexity bounds alongside residual-gated bipartite and lazy edge-sentence provenance `VirtualSet` operators (`nearest_residual`, `fts_residual`, `gate`, `mmr`, `rerank`, `diversify`), and the generic Light/Heavy/Router multi-hop retrieval architecture.
   - In normal schema-prompted Heavy Mode, `85.8%–99.6%` of expressions compile on attempt 1 with `<10 ms` zero-SQL pre-DB validation. On two decoupled `n = 150` schema-blind cold-start member-discovery stress audits (contrasting receiver-typed `ExpressionDiagnosis` against opaque runtime errors): (i) syntax repair (`202` natural error states, `<= 5` rounds) converges to **`99.5%` (`201/202`, mean `1.59` rounds)** vs. `87.6%` untyped ($p = 0.0001$); and (ii) under strict pre-DB gating (`450` planned chains), `ExpressionDiagnosis` lifts compiled chains from `5.6%` to `52.4%` and Recall@5 from `0.0%` to **`61.7%`** ($p = 0.0001$). Live `PostgreSQLRepository + pgvector` HNSW sustains **`209.8 ms`** `p50` `nearest` pushdown on a `100,000`-chunk synthetic perturbed haystack (vs. `8179.6 ms` uncached SQLite scan).

3. **Generic Light Mode & Heavy Mode Across 5,255 Light Queries and 1,300 Heavy Queries**:
   - **Light Mode (`0` indexing LLM, `0` query LLM)**: Reaches **`86.48%` macro Recall@5** (`83.49%` without cross-encoder at 109M alone; `86.39%` on the disjoint `2,850` held-out test split; `+13.06 pp` over `Flat Dense + Rerank`), lifts controlled single-turn QA by **`+12.64 pp` EM / `+13.98` F1**, and validates our two-regime taxonomy across all `N = 2,255` MultiHop-RAG news queries (ontology-free `Entitir Hybrid+Rerank+Div.` leads explicit-clause overall at `80.71%` `Hits@4` / `66.34%` `AllDocs@10`, while unmodified Light Mode transfers zero-shot at **`78.45%` `Hits@4`** and leads on implicit *Inference* at **`83.33%` `SF@4`**).
   - **Heavy Mode (`0` indexing LLM, `<= 5` rounds)**: Reaches **`94.81%` macro Recall@5** and **`74.36` F1** across `1,000` queries (on paired `n = 300`: `94.61%` R@5, `88.33%` `AllGold@5`, `78.26` planner F1 at `34.1K` tok/q vs. `91.94%` R@5 [`+2.67 pp`, $p = 0.0012$], `82.33%` `AllGold@5` [`+6.00 pp`, $p = 0.0008$; `+15.00 pp` on hidden-bridge MuSiQue, $p = 0.0007$], and `67.16` raw / `74.93` Reader F1 at `8.4K` tok/q for thinking-enabled `Hybrid + Rerank`), while a single corpus-agnostic router threshold ($\tau = 0.75$, `40%` budget, `14.8K` tok/q) reaches **`92.46%` macro Recall@5**.
   - **Open Reproducibility**: Release `v1.1.0` (code, zero-LLM world snapshots, raw trajectory logs, and standalone SHA-256 verifiers) is archived at GitHub (`https://github.com/WillCaptain/Ontology-RAG`) and Zenodo DOI `10.5281/zenodo.24773623` (Concept DOI `10.5281/zenodo.24768576`).

Sincerely,

**Qunhui Zhang**  
School of Software, Shanghai Jiao Tong University (`will_zhang@sjtu.edu.cn`)
