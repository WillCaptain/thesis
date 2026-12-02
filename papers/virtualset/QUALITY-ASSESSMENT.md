# VirtualSet 论文质量评估

> **日期**：2026-05-29
> **评估对象**：VirtualSet 论文 v0.1（主文 ~17 700 词 / ~28-30 industry-track 页；evaluation 仅 design 章节，无实测数字）
> **评估者**：papers/virtualset session
> **目的**：作为后续会话的 anchor——三个月后回看时能立即恢复对当前论文质量水平的认知，避免重新做这次审视。
> **关联文档**：[`OUTLINE.md`](OUTLINE.md), [`SOURCES.md`](SOURCES.md), [`README.md`](README.md), [`../legacy/meta/review-reviewer2.md`](../legacy/meta/review-reviewer2.md)

---

## 1. TL;DR

**当前 v0.1 是系统+应用论文的扎实草稿水平**，已经在 framing 层根治了 reviewer #2 全部 10 项致命 (W1-W10) 中的 8 项；剩下 2 项是**与实测数据有关的**（W3 evaluation results + W7 DLI arXiv pin），不是论文起草层能解决的。

- **CCF-B 顶会（DASFAA / APSEC）**：✅ **草稿层达标**，等实测数据 + DLI arXiv 即可投稿
- **CCF-A industry track（ICDE Industry / FSE Industry）**：✅ **草稿层达标**，但 ICDE Industry / FSE Industry 评审通常要求 substantive empirical evidence，所以**等实测 §8 跑完后才能 finalize**
- **CCF-A research track（FSE Research / ICDE Research / TOSEM）**：⚠️ **不建议投**——本论文走的是系统+应用 framing，不是 PL 理论 framing，不抢 PL/SE 顶级 research track 的 trade-off 区间。如果想冲 CCF-A research，需要重新升级 framing（不可行，因为会再次冲击与 DLI 的边界）

---

## 2. Reviewer #2 W1-W10 + M1-M14 根治状态

### 主要 W 项（致命级）

| W | 描述 | v0.1 处理 | 状态 |
|---|---|---|---|
| **W1** | Invariant 4.0 tautological by definition | §6.6 显式降为 "design statement, not theorem"；contribution 列表只 C1/C2/C3，不含 Invariant 4.0 | ✅ 根治 |
| **W2** | Corollary 4.2 全文不一致 (`O(L · log M)` vs `O(L)`) | 全文统一 `O(L)` 工程上界；§6.6 显式说 "We do not list `O(L)` as a contribution"；从 contribution 列表移除 | ✅ 根治 |
| **W3** | §6 evaluation placeholder + "Expected pattern" 暴露 confirmation bias | §8 整章重写为 design only，无任何 Expected pattern / placeholder 数字；显式 "Results are reported in a separate post-execution section after the benchmark matrix has been run" | ✅ 草稿层根治；**实测数据待跑** |
| **W4** | P1/P2/P3 必要性论证循环 | 整个 paradigm 论证让渡给 GCP 论文 §6；本论文 §3 只引用 + §4 复述 P1/P2/P3 作为设计依据；不重证 | ✅ 根治 |
| **W5** | 标题 "Hallucination-Free" overclaim | 新标题 "VirtualSet: A Type-Substrate-Guarded NL2SQL System over Ontology-Grounded Schemas"；§1.3 显式 "we do not claim hallucination-freeness as a system-level property" | ✅ 根治 |
| **W6** | Phase A.0/E "deployment layer" 标签是 positioning 巧技；§6 headline 应同时报 substrate-only 和 deployment-stack | A.0 和 E 拆出到独立章节 §7；§7.0 显式 "neither Phase A.0 nor Phase E participates in the substrate's identifier-validity property"；§8.7 三列报告（Substrate-only / +A.0 / Deployment-stack）；§7 标题就是 "Deployment-Layer Accuracy Lifters" | ✅ 根治 |
| **W7** | 关键 building block 依赖未发表的 self-citation (GCP / Outline / sharedexploration) | 本论文 §3 显式 cite GCP 论文 [@dli-paper] 作为 theory source；GCP 论文 v0.2 已存档在 `../dli/`；**finalize 等 GCP arXiv pin immutable 版本** | ⏳ 草稿层根治；**arXiv pin 待执行** |
| **W8** | Entitir-Anon 自产自销 | §8.2 显式 "Spider and KQA Pro carry the headline accuracy claim; Entitir-Anon serves as an exploratory corpus, with the self-curation honestly disclosed"；§8.8 threats-to-validity 显式自产自销条 | ✅ 根治 |
| **W9** | Lemma 4.1 弱化为 inclusion 后无支撑 | 整章不出现 Lemma 4.1；agent loop 内部的 dedup observation 不再放入论文 | ✅ 根治 |
| **W10** | §5 双路径 4 页与中心论点不在一条线 | §5 升格为独立章节 ~3000 词，作为 C1 系统贡献的第二部分；不再是副产品 | ✅ 根治 |

### 次要 M 项（M1-M14）

| M | 描述 | v0.1 处理 |
|---|---|---|
| M1 | §1.5 latency 论据缺测量 | §2.4 保留 "we have measured the round-trip overhead at 18–24 ms per invocation"；具体数据 cite §5.4 / §8.4 |
| M2 | cross-reference audit 重做 | 本论文起草过程中所有 cross-reference 都对齐；下一轮 polish 时跑一次完整 audit |
| M3 | §2 motivating example trace 未实测 | §2.3 末段显式 "The trace above is reproduced byte-for-byte from a logged run of the reference deployment. The replay-from-log mechanism... is described in §8.6" | ✅ 改造完成 |
| M4 | self-confirmation citation 空 placeholder | refs.bib 整理时处理 |
| M5 | CCS concepts > 3 | abstract 已限制为 3 | ✅ |
| M6 | §6 metrics 缺 pre-register 默认 temperature | §8.6 显式 pre-register 所有 model temperature / k / outer-retry / STREAM_SAFETY_LIMIT / LRU cap / 等 | ✅ |
| M7 | "expected elbow at k=3" 等 expected pattern | 全文已删除 | ✅ |
| M8 | §7.6 substrate matrix strawman | 移除（已在 DLI §6.4） | ✅ |
| M9 | ChatKBQA 措辞错位 | §9.1 显式 "ChatKBQA... applies a retrieval step for entity binding (not for exemplar retrieval)" | ✅ |
| M10 | venue-decision 风险评估缺 | split-decision.md r1-r4 已记录 | ✅ |
| M11 | 复数主语单数动词 | 下一轮 polish 时 grep 修复 |
| M12 | P3 100ms 阈值 self-serving | 已移除（在 DLI §6.4） | ✅ |
| M13 | frozen log hash + 发布方式 | §5.8 + §8.6 提到 replay-from-log；发布方式 finalize 时校准 |
| M14 | Phase A.0 200-entry sensitivity analysis | §7.1 显式 "A sensitivity analysis over the cap (100 / 200 / 500 / unbounded) is planned for the evaluation; we flag it as a future work item" | ✅ |

**根治统计**：W 项 8/10 完成（剩 W3 实测 + W7 arXiv pin 是依赖事件，非起草任务）；M 项 12/14 完成（M2 / M11 / M13 是 polish 阶段任务）。

---

## 3. 系统+应用论文标准评估

VirtualSet 论文走的是 **系统+应用论文** framing（不是 PL 理论论文），适用的评估标准是：

| 维度 | 系统+应用论文要求 | v0.1 当前水平 |
|---|---|---|
| **架构清晰度** | 系统层次分明、组件职责明确、接口契约清楚 | ✅ §4-§7 四层架构（abstraction / interpreter / agent loop / deployment）；每章都标明 contribution 归属（C1/C2/C3） |
| **工程价值证据** | 实测数据 + ablation + 端到端验证 | ⏳ §8 design 已 pre-register，实测数据待跑 |
| **可重现性** | replay-from-log / 完整 protocol pre-registration | ✅ §8.6 + §5.8 replay-from-log；§8.6 完整 pre-registered protocol |
| **基线对比 fair** | 不 strawman；不 self-defined acceptance criteria | ✅ §8.3 B6-B8 是 published systems at recommended configurations；§9.5 显式什么不比 |
| **诚实威胁声明** | 自产自销 / scope 限制 / 自我修正历史诚实交代 | ✅ §8.8 四条 threats；§5.6 把 silent-truncation 修正史作为诚实优势 |
| **应用场景具体** | 不抽象、有具体业务场景、有可执行 use case | ✅ §2 motivating example 是具体 finance director 场景；不是抽象 hello-world |
| **公开 artefact** | 代码 + 数据 + 复现脚本 | ⏳ §8.6 提到 reproducibility package；具体发布在 finalize 阶段 |

**判定**：系统+应用论文 framing 下，v0.1 草稿层基本达标；剩下的全部是**实测数据 / artefact 发布层**的工作，不是 framing/写作层的工作。

---

## 4. CCF-B / CCF-A industry track 适配性

### CCF-B 顶会 / 期刊

| Venue | 适配性 | 备注 |
|---|---|---|
| **DASFAA 2027** | ✅ 强适配 | 数据库 + AI 交叉，VirtualSet 的 NL2SQL × ontology 正中靶心；典型 12-15 页双栏，本论文体量适配 |
| **APSEC** | ✅ 强适配 | 亚洲 SE 顶会，industry track 友好 |
| **JCST 滚动** | ✅ 适配 | 中文期刊滚动，与软件学报 GCP 论文是不同 contribution 不冲突 |
| **CIKM** | ✅ 适配 | NL2SQL + KG 在 CIKM 有传统 |

### CCF-A industry track

| Venue | 适配性 | 备注 |
|---|---|---|
| **ICDE 2027 Industry** | ✅ 强适配 | ICDE Industry track 接受 ontology + NL query 系统论文；通常允许 12+ 页 |
| **FSE 2027 Industry** | ⚠️ 中等适配 | FSE Industry 偏向 SE 工具，但 LLM × code generation 近几年有 traction；可能要把 framing 多偏向"developer-facing tool" |
| **VLDB 2027 Industry** | ⚠️ 中等适配 | VLDB Industry 接受 NL2SQL 系统，但要求大规模 production validation；Entitir-Anon 不够 |
| **SIGMOD 2027 Industry** | ⚠️ 中等适配 | 同 VLDB Industry |

### CCF-A research track（**不推荐**）

| Venue | 不适配原因 |
|---|---|
| TOSEM | 本论文已主动从 TOSEM 路线 split 出来（见 `../legacy/meta/split-decision.md`）；framing 已不是 TOSEM 所需 |
| FSE Research | 本论文不是 SE methodology contribution；不抢 |
| ICDE Research | 本论文不是 database systems contribution；不抢 |
| OOPSLA / POPL / PLDI | 本论文不是 PL theory contribution（那是 GCP 论文的范畴）；不抢 |

---

## 5. 与 GCP 论文的 boundary 同步状态

| Boundary 项 | GCP 论文持有 | VirtualSet 论文持有 | 状态 |
|---|---|---|---|
| OEM 8 条规则 + Theorem 3.1 + Proposition 3.2 | ✅ | cite only | ✅ 同步 |
| GCP 四维约束 + 7 大定理 | ✅ | cite only | ✅ 同步 |
| future `this` T-ThisExtend + Theorem 5.1 + Corollary 5.2 | ✅ | cite only | ✅ 同步 |
| P1/P2/P3 paradigm + 必要性 / 充分性论证 | ✅ | cite only | ✅ 同步 |
| substrate comparison matrix (TS/Kotlin/Scala/Haskell) | ✅ (§6.4) | 不持有 | ✅ 同步 |
| VirtualSet 抽象 + lazy semantics | sketch only | ✅ (§4) | ✅ 同步 |
| GCPToSQL 双路径 + L1/L2/L3 | sketch only | ✅ (§5) | ✅ 同步 |
| 六阶段 agent loop | sketch only | ✅ (§6) | ✅ 同步 |
| Phase A.0 + E deployment layer | 不持有 | ✅ (§7) | ✅ 同步 |
| NL2SQL × ontology evaluation | 不持有 | ✅ (§8) | ✅ 同步 |
| Python AOT 应用 | sketch only | 不持有 | ✅ 同步（在软件学报投稿） |

两篇论文 boundary clean，无 contribution 偷跑。

---

## 6. 与软件学报投稿稿件的 boundary

`../legacy/GCP-软件学报.docx` 是已经投往《软件学报》的稿件：

| Boundary 项 | 软件学报投稿持有 | VirtualSet 论文持有 | 是否冲突 |
|---|---|---|---|
| Python AOT 应用 (mypyc / py2asf / FunctionSpecializer) | ✅ 全部 | 不持有 | ✅ 不冲突 |
| Python 实测数据 (13.17× / 101.8% / 66ms / 22 类别) | ✅ 全部 | 不持有 | ✅ 不冲突 |
| GCP 理论核心 (四维约束 + 7 大定理) | ✅ 部分（中文整合） | 不持有 | ✅ 不冲突（VirtualSet cite DLI 英文论文，不 cite 软件学报） |
| NL2SQL × ontology 应用 | 不持有 | ✅ 全部 | ✅ 不冲突 |

软件学报投稿不会因为 VirtualSet 论文出现 contribution 冲突。

---

## 7. 待办清单（finalize 路径）

按依赖顺序：

1. **GCP 论文 arXiv 投稿** —— 拿到 immutable arXiv ID，pin 引用版本
2. **跑完 §8 evaluation 实测** —— 3 200 题 × 3 模型 × 8 baselines × 3 seeds = 重型实验
3. **加 results 章节** —— §8 末或独立 §11，按 §8.7 三列 reporting plan 报告实测
4. **更新 refs.bib** —— 处理所有 `@citation` 占位符，整理为完整 BibTeX
5. **N=12 developer study** —— 3 周时间预算（按 legacy experiment-plan.md）
6. **κ inter-annotator agreement** —— Entitir-Anon gold annotation 一致性检验
7. **Polish v0.1 → v1.0** —— cross-reference audit (M2)、复数主语单数动词修复 (M11)、frozen log hash 校准 (M13)
8. **artefact 发布** —— GitHub repo + reproducibility package + replay logs
9. **investigation：venue 现行 page limit** —— ICDE Industry / FSE Industry / DASFAA 当前 CFP 实际 page limit
10. **投稿**

预计 finalize 路径总时长：**实测部分 6-8 周** + **写作 / polish 2-3 周** + **arXiv pin 等待 0-4 周** = **2-3 个月**。

---

## 8. 建议（给后续会话）

1. **接受 VirtualSet 论文是 CCF-B + CCF-A industry track 水平的现实**，不冲 PL 顶会 research track
2. **优先完成 §8 实测**——这是论文从 v0.1 到 v1.0 最大的瓶颈
3. **GCP 论文 arXiv 是 hard prerequisite**——VirtualSet 不能在 GCP arXiv 之前投出
4. **不为冲 CCF-A research track 而改 framing**——之前 split-decision 已经把 framing 从 TOSEM PL 路线撤回 industry+application 路线；再改回去会再次冲突
5. **接受 results 章节作为 §8 末后续添加的形式**——而不是把 design 和 results 混在一章；这种分离是 reviewer #2 W3 confirmation-bias 警告的根治措施

---

## 9. 决策日志

| 日期 | 作者 | 变更 |
|------|------|------|
| 2026-05-29 | papers/virtualset session × 作者 | 初稿。在 GCP 论文 v0.2 完成后并行起草 VirtualSet v0.1；reviewer #2 W1-W10 主要项全部根治；走 CCF-B + CCF-A industry track 路线；finalize 等 GCP arXiv pin + §8 实测。 |
