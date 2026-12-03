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

2. **Receiver-Typed `Outline` `VirtualSet` Algebra, GCP Compiler-in-the-Loop Repair & `pgvector` HNSW Scale-Up**:
   - Executes 100% inside Entitir's `OntologyWorld` + `Outline` `VirtualSet` runtime (`LazySetValue` SQL pushdown + `StreamSetValue` provenance streams). On an `n = 150` zero-schema-example stress audit (`300` fresh expressions; `202` natural error states, `100%` intercepted pre-DB), Entitir's receiver-typed `ExpressionDiagnosis` (`diagnostics` + receiver `members` + `can_chain`) across `<= 5` static-check rounds converges to **`99.5%` (`201/202`, mean `1.59` rounds)** vs. `87.6%` under generic untyped errors ($p = 0.0001$), preventing silent empty results and 1-hop retreat to lift downstream multi-hop Recall@5 from `0.0%` ($k=0$) / `0.0%` (untyped loop) to **`61.7%` (`+61.7 pp`, $p = 0.0001$)**. Live `PostgreSQLRepository + pgvector` HNSW sustains **`209.8 ms`** `p50` vector pushdown at `100,000` chunks (vs. `8179.6 ms` uncached SQLite scan).

3. **Generic Light Mode & Heavy Mode Across 5,255 Light Queries and 1,300 Heavy Queries**:
   - **Light Mode (`0` indexing LLM, `0` query LLM)**: Reaches **`86.48%` macro Recall@5** (`86.39%` on the disjoint `2,850` held-out test split; `+13.06 pp` over `Flat Dense + Rerank`), lifts controlled single-turn QA by **`+12.64 pp` EM / `+13.98` F1**, and reaches **`78.45%` `Hits@4`** (`78.23%` verbatim `StrictFact@4`; **`83.33%` on *Inference*** vs. `80.71%` overall `Hits@4` / `66.34%` `AllDocs@10` for ontology-free `Entitir Hybrid + Rerank + Diversify` across all `N = 2,255` MultiHop-RAG queries).
   - **Heavy Mode (`0` indexing LLM, `<= 5` rounds)**: Reaches **`94.81%` macro Recall@5** and **`74.36` F1** across `1,000` queries (`+8.94 pp` R@5 over non-thinking and **`+2.67 pp` R@5** [$p = 0.0012$] / **`+6.00 pp` `AllGold@5`** [$p = 0.0008$; `+15.00 pp` `AllGold@5` on hidden-bridge MuSiQue, $p = 0.0007$] over a thinking-enabled same-LLM multi-round `Hybrid + Rerank` agent), while a single corpus-agnostic router threshold ($\tau = 0.75$, `40%` overall budget) reaches **`92.46%` macro Recall@5**.

Sincerely,

**Qunhui Zhang**  
School of Software, Shanghai Jiao Tong University (`will_zhang@sjtu.edu.cn`)
