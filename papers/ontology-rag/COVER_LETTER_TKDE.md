# Cover Letter — IEEE Transactions on Knowledge and Data Engineering (IEEE TKDE)

**Date:** December 2, 2026  
**To:** Editor-in-Chief, *IEEE Transactions on Knowledge and Data Engineering (TKDE)*  
**Manuscript Type:** Regular Paper (`main.pdf`, strict 14-page `IEEEtran` `10pt,journal,compsoc` format + Electronic Supplemental Material `supplement.pdf`)  
**Title:** *Ontology-RAG: Zero-LLM-Index Subject-Document Ontologies and Receiver-Typed VirtualSet Traversal for Multi-Hop Reasoning*  
**Author:** Qunhui Zhang (School of Software, Shanghai Jiao Tong University, Shanghai, China; `will_zhang@sjtu.edu.cn`)

---

Dear Editor-in-Chief and Associate Editors,

Please find enclosed our original Regular Paper manuscript entitled **"Ontology-RAG: Zero-LLM-Index Subject-Document Ontologies and Receiver-Typed VirtualSet Traversal for Multi-Hop Reasoning"** for consideration for publication in *IEEE Transactions on Knowledge and Data Engineering (TKDE)*.

### Core Technical Contributions

1. **Zero-LLM 12-Definition `OntologyWorld` & Structural Analysis of Multi-Hop Pathologies**:
   - **Proposition 1 (Parent-Boost Tree-Monopolization Condition)** and **Proposition 2 (Cross-Encoder Hidden-Bridge Inversion)** are validated both analytically and empirically across all `2,255` MultiHop-RAG queries and `n = 300` paired Wikipedia queries ($p = 0.0016$).
   - Raw corpora compile with **zero offline LLM calls** into a 12-definition Entitir `OntologyWorld` (`793,490` tuples), lifting gold-chain connectivity to **`88.1%`** (MuSiQue), **`69.1%`** (2WikiMultiHopQA), and **`88.9%`** (HotpotQA).

2. **Receiver-Typed `Outline` `VirtualSet` Algebra, GCP Self-Type Repair & `pgvector` HNSW Scale-Up**:
   - Executes 100% inside Entitir's `OntologyWorld` + `Outline` `VirtualSet` runtime (`LazySetValue` SQL pushdown + `StreamSetValue` provenance streams). Across Heavy Mode synthesis, `78.4%` of expressions pass GCP static type-checking on the first attempt and receiver-typed `repairNotes` lift next-round repair recovery from `82.5%` to **`95.0%`**. Live `PostgreSQLRepository + pgvector` HNSW sustains **`209.8 ms`** `p50` vector pushdown at `100,000` chunks (vs. `8179.6 ms` uncached SQLite scan).

3. **Generic Light Mode & Heavy Mode Across 4,800+ Light Queries, 2,255 MultiHop-RAG Baselines, and 1,300 Heavy Queries**:
   - **Light Mode (`0` indexing LLM, `0` query LLM)**: Reaches **`86.48%` macro Recall@5** (`86.39%` on the disjoint `2,850` held-out test split; `+13.06 pp` over `Flat Dense + Rerank`), lifts controlled single-turn QA by **`+12.64 pp` EM / `+13.98` F1**, and reaches **`79.67%` `Hits@4`** (`79.50%` verbatim `StrictFact@4` across `n = 1,800` MultiHop-RAG queries, alongside all `N = 2,255` non-reranked upstream baselines).
   - **Heavy Mode (`0` indexing LLM, `<= 5` rounds)**: Reaches **`94.81%` macro Recall@5** and **`74.36` F1** across `1,000` queries (`+12.22 pp` R@5 over a controlled same-LLM multi-round `Hybrid + Rerank` baseline), while a single corpus-agnostic router threshold ($\tau = 0.75$, `40%` overall budget) reaches **`92.46%` macro Recall@5**.

Sincerely,

**Qunhui Zhang**  
School of Software, Shanghai Jiao Tong University (`will_zhang@sjtu.edu.cn`)
