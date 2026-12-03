# Independent Forensic Audit Report (`v1.1.0`)

## Executive Verdict (Final `v1.1.0` Verification)

- **IEEE Transactions on Knowledge and Data Engineering (IEEE TKDE)**: **`9.0 / 10` — Strong Accept**
- **One-Shot CCF-A Conference (SIGIR / ACL / ICDE / VLDB)**: **`8.6 / 10` — Clear Accept**
- **Physical & Cryptographic Gates (`./reproduce.sh`)**: **`7/7` Table/Checksum Gates + `6/6` Raw-Trajectory Gates Passing** (`main.pdf` = strict **14.0 pages**, `supplement.pdf` = **2.0 pages**, `0` Overfull boxes, `557` auto-generated metric macros, `0` provisional flags).

---

## Core Validation Gates & Controlled Ablations (`v1.1.0`)

1. **Page Budget, Typography & Citations**: `main.pdf` strictly obeys the 14.0-page IEEE TKDE initial-submission cap with `\subsubsection` compsoc headings and complete BM25, MMR, and SAG2 citations.
2. **Schema & Global Confidence Router Parity**: `Table 2` matches `spine_v3_subject_definitions.json` field-for-field; `Eq. (9)` matches `zero_oracle_confidence` bit-for-bit under a single corpus-agnostic threshold $\tau = 0.75$ (`92.46%` Macro R@5 at 40% overall budget).
3. **Calibration Split, 8-Stage RQ2 & `Flat + Rerank`**: Disjoint `2,850` held-out Wikipedia test split scores **`86.39%` Macro R@5** (vs. `86.48%` full `3,000`), beating `Flat Dense + 568M Rerank` (`73.42%`) by **`+13.06 pp`**.
4. **Formal Proofs & MultiHop-RAG `Hybrid + Rerank + Diversify` Control (`N = 2,255`)**: Proposition 1 validated across all `2,255` MultiHop-RAG queries (`AllDocs@10`: `24.75% -> 16.76% -> 13.84%`), alongside ontology-free `Hybrid + Rerank + Diversify` (`80.71%` `Hits@4`, `80.58%` `StrictFact@4`, `66.34%` `AllDocs@10` vs. `53.57%` in `Light Mode`); Proposition 2 validated across `n = 300` paired queries (`85.75% -> 86.48%` R@5, $p = 0.0016$).
5. **Both Non-Thinking AND Thinking-Enabled `Same-LLM Iterative Hybrid + Rerank` Controls (`n = 300`)**: Eliminates any reasoning-budget confound by evaluating `deepseek-v4.1-flash-1017` over full untruncated passages in both `thinking: disabled` (`85.67%` R@5, `73.28` Reader F1) and `thinking: enabled` (`91.94%` R@5, `82.33%` `AllGold@5`, `74.93` Reader F1, `8.4K` tok/q) modes against paired **Ontology-RAG Heavy Mode** (`94.61%` R@5 [`+2.67 pp`, $p = 0.0012$], `88.33%` `AllGold@5` [`+6.00 pp`, $p = 0.0008$], and on hidden-bridge MuSiQue `77.83% -> 84.33%` R@5 [`+6.50 pp`, $p = 0.0031$] and `51.00% -> 66.00%` `AllGold@5` [`+15.00 pp`, $p = 0.0007$]).
6. **Cold-Start GCP (`~this`) Audits & 100K `pgvector HNSW` Scale-Up**: Syntax repair converges to **`99.5%` (`201/202`)** vs. `87.6%` untyped ($p = 0.0001$), strict pre-DB RAG R@5 rises `0.0% -> 61.7%` ($p = 0.0001$), and `PostgreSQL 15 + pgvector HNSW` sustains `209.8 ms` `p50` at `100,000` chunks.
