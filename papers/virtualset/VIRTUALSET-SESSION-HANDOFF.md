# Handoff Prompt: VirtualSet 论文 Evaluation & 投稿 Session

> **目标 session**：papers-virtualset session（独立 session，从此 prompt 启动）
> **来源 session**：papers-virtualset 起草 session (closed 2026-05-29)
> **日期**：2026-05-29
> **任务总览**：VirtualSet 论文主文 v0.1 已完整（~17 700 词 / ~28-30 industry-track 页）；本 session 负责完成 §8 实测、补 results 章节、refs.bib 整理、v0.1 → v1.0 polish、等 DLI arXiv pin、投稿。**预计工作量 2-3 个月**（实测部分 6-8 周）。

---

## 一句话任务

把 `thesis/papers/virtualset/` 下的 v0.1 主文打磨成 v1.0 投稿稿，**核心三件事**：(1) 按 §8 pre-registered protocol 跑完 3 200 题 × 3 模型 × 8 baselines × 3 seeds 实测；(2) 加 results 章节按 §8.7 三列报告plan；(3) 等 DLI 兄弟论文 arXiv ID 发布后 pin immutable 引用版本，然后投稿 ICDE 2027 Industry / FSE 2027 Industry / DASFAA 2027（首选顺序）。

---

## 启动前必读（按顺序）

按以下顺序读这四份 anchor 文档，建立完整上下文：

1. **[`README.md`](README.md)** —— 当前状态 tracker + 所有产出文件清单
2. **[`QUALITY-ASSESSMENT.md`](QUALITY-ASSESSMENT.md)** —— 真实质量评估 + W1-W10 根治状态（**8/10 已根治**，剩 W3 实测 + W7 arXiv pin）+ venue 适配性矩阵
3. **[`SOURCES.md`](SOURCES.md)** —— 章节级素材源映射 + **顶部 ⚠️ Application-Content Boundary**（与 DLI / 软件学报投稿的边界）
4. **[`OUTLINE.md`](OUTLINE.md)** —— 10 章详细 outline + reviewer #2 W1-W14 + M1-M14 checklist

读完这四份就有完整上下文。其余 anchor 文档（各章节 .md）按需读。

---

## 当前状态盘点

### 已完成（v0.1 主文，2026-05-29 落地）

| 章节 | 文件 | 体量 |
|---|---|---|
| Abstract | `00-abstract.md` | ~285 词 |
| §1 Introduction | `01-intro.md` | ~1500 词 |
| §2 Motivation: The Silent Plausibly-Wrong Number | `02-motivation.md` | ~1500 词 |
| §3 Background: The GCP Substrate | `03-background.md` | ~1000 词 |
| §4 VirtualSet Abstraction (C1) | `04-virtualset.md` | ~2500 词 |
| §5 GCPToSQL Dual-Path Interpreter (C1) | `05-gcptosql.md` | ~3000 词 |
| §6 Six-Phase Agent Loop (C2) | `06-agent-loop.md` | ~2500 词 |
| §7 Deployment-Layer Accuracy Lifters (C3) | `07-deployment.md` | ~1500 词 |
| §8 Evaluation Design (no numbers) | `08-evaluation.md` | ~2000 词 |
| §9 Related Work | `09-related.md` | ~1500 词 |
| §10 Discussion + Conclusion | `10-conclusion.md` | ~1000 词 |
| **总计** | | **~17 700 词 / ~28-30 industry-track 页** |

### 已做的关键 framing 决策（不要改回）

- **系统+应用论文 framing**（不是 PL 理论 framing）—— 走 ICDE Industry / FSE Industry / DASFAA 路线
- **新标题**：`VirtualSet: A Type-Substrate-Guarded NL2SQL System over Ontology-Grounded Schemas`（已删 "Hallucination-Free"）
- **3 个 contribution**（不是 4 个）：C1 系统 + C2 应用 + C3 部署；C4 paradigm 让渡给 GCP 论文
- **§8 evaluation design only, no numbers**（reviewer #2 W3 根治）—— results 章节作为后续 §11 添加
- **§7 deployment layer 独立成章**（reviewer #2 W6 根治）—— 不在 §6 agent loop 内部
- **§8.7 三列报告**：substrate-only / +A.0 / deployment-stack（reviewer #2 W6 根治）

### Reviewer #2 W1-W10 根治状态

| W | 状态 |
|---|---|
| W1 Invariant 4.0 tautological | ✅ §6.6 design statement |
| W2 `O(L · log M)` 不一致 | ✅ `O(L)` 工程上界 |
| W3 §6 placeholder | ⏳ design only, **实测待跑** |
| W4 P1/P2/P3 必要性循环 | ✅ 让渡给 GCP 论文 |
| W5 标题 overclaim | ✅ 改标题 |
| W6 Phase A.0/E positioning | ✅ §7 独立 + §8.7 三列 |
| W7 self-citation 断链 | ⏳ **等 DLI arXiv pin** |
| W8 Entitir-Anon 自产自销 | ✅ Spider/KQAPro headline |
| W9 Lemma 4.1 弱化 | ✅ 不入论文 |
| W10 §5 副产品 | ✅ §5 升格为主线 |

---

## 剩余工作（按优先级与依赖顺序）

### 优先级 1：跑完 §8 实测（**最重的工作**，6-8 周）

**目标**：执行 §8 pre-registered protocol，产出完整结果表。

**实验矩阵**：

```
3 200 questions
    × 3 vendor models (GPT-4o / Claude 3.5 Sonnet / DeepSeek-V3)
    × 8 baselines (B1 bare SQL / B2 bare Cypher / B3 GraphQL FC /
                   B4 RAG-template / B5 self-debug / B6 DIN-SQL /
                   B7 ChatKBQA / B8 TypeChat)
    × 3 fixed seeds
= 230 400 LLM calls per RQ-relevant cell
```

加上 VirtualSet 系统本身的三个 ablation 配置（substrate-only / +A.0 / deployment-stack），总规模需要 ~半年 LLM 预算的实测开销。

**实验执行步骤**：

1. **冻结 artefact**：先把 v0.1 的代码（VirtualSet runtime / GCPToSQL / agent loop / Entitir 平台 / Entitir-Anon corpus）pin 一个 commit hash；后续所有实验都基于这个 commit
2. **Entitir-Anon gold annotation**：跑 κ inter-annotator agreement（target ≥ 0.8；§8.6 已 pre-register）
3. **Baselines 部署**：B6 (DIN-SQL) / B7 (ChatKBQA) 用 published 作者代码；B8 (TypeChat) 自行 adapt 到 NL-to-SQL
4. **跑实验**：3 个模型 × 8 baselines × 3 seeds × 3 datasets；输出每 cell 的 EX@1 / EX@5 / HALL / CONV-ROUNDS / LATENCY p50/p95 / COST / PATH-COVERAGE
5. **VirtualSet 三配置**：substrate-only / +A.0 / deployment-stack 各跑一遍
6. **N=12 developer study**（RQ5）：3 周时间预算
7. **PATH-COVERAGE 实测**：§5.8 提到的 SQL path vs streaming fallback 比例
8. **§5.4 round-trip latency 实测**（§2.4 引用的 "18-24 ms per invocation"）

**预算估算**：
- LLM API 费用：~$3 000-5 000 USD（取决于 token consumption 与重试率）
- 计算时间：~6-8 周（取决于并行度）
- Developer study：~$1 200 USD（12 × $100 honorarium）

**reviewer #2 W3 警告复述**：**不要预测 results，不要写 Expected pattern，不要先写 results 再跑实验**。这是 confirmation-bias 红线。先跑实验，再看数据，再写结论。

### 优先级 2：加 results 章节（**等实测完成后**）

**目标**：把 §8 已 pre-register 的三列报告变成实际数字。

**位置**：作为新的 §11 Results（或 §8.X Results 子章节，扩展现有 §8）。

**内容**：

- **§11.1 RQ1 substrate identifier validity**：HALL 在 substrate-only 配置下的实测分布（应该是 0% 或接近 0%）
- **§11.2 RQ2 end-to-end accuracy**：8 baselines × 3 datasets × 3 models 的 EX@1 / EX@5 完整表
- **§11.3 RQ3 substrate-only vs deployment-stack 分解**：§8.7 三列报告填充实测
- **§11.4 RQ4 latency / cost / path coverage**：分布图 + p50/p95 + 三列对比
- **§11.5 RQ5 developer study**：N=12 个人级别结果 + 置信区间

**重要原则**：
- **不写 narrative 之前先看数据**——避免"先想好故事再编数据"
- **诚实报告负面结果**——如果 substrate-only 与 bare baseline 差距小，明说；如果 Phase E 实际是 dominant contributor，明说
- **三列报告强制执行**——abstract / §1 / §11 / §10.3 头条结论必须明确"deployment-stack EX@1 = X%"而非简单说"VirtualSet beats baseline by Y%"

### 优先级 3：等 DLI arXiv pin immutable 版本（**关键路径依赖**）

**触发条件**：DLI 兄弟论文 session 完成 arXiv 投稿，拿到 immutable arXiv ID（e.g., `arXiv:2606.XXXXX`）。

**动作**：
1. 更新 `SOURCES.md` 顶部"⚠️ 权威源警告"区，把 `@dli-paper` 占位符替换为 immutable arXiv ID
2. 全文 grep `[@dli-paper]` 把每个引用 pin 到 immutable 版本
3. 更新 refs.bib 加入 GCP 论文的完整 BibTeX entry（bib key `dli-paper` 保留）

**如果 DLI session 进度滞后**：本 session 可以**并行**跑完优先级 1（实测）+ polish 部分，最后投稿之前再 pin。但**不能在 DLI arXiv 之前投出**——否则 reviewer #2 W7 self-citation 断链问题复发。

### 优先级 4：refs.bib 整理

**目标**：把 v0.1 主文里 ~50+ 个 `@citation` 占位符填实。

**步骤**：
1. `grep -hoE '@[a-zA-Z0-9-]+' papers/virtualset/*.md | sort -u` 列出全部 citation key
2. 对每个 key：
   - 公开论文（Yu Spider 2018, Cao KQA Pro 2022, Pourreza DIN-SQL 2023, Luo ChatKBQA, Microsoft TypeChat, etc.）—— Google Scholar 找 BibTeX
   - 自己的（`@dli-paper` `@outlinerepo` `@gcprepo` `@vsrepo` `@entitirrepo`）—— 写为 self-reference，arXiv 后 finalize
3. 输出 `papers/virtualset/refs.bib`

**参考**：`../legacy/refs.bib`（51 条 BibTeX 可迁移）。

### 优先级 5：v0.1 → v1.0 polish

**目标**：清理草稿层 artefact，准备投稿。

| 任务 | 描述 | 工作量 |
|---|---|---|
| cross-reference audit | 章节号 / Theorem 编号 / Claim 编号 / 公式编号互引正确（reviewer #2 M2） | ~半天 |
| 复数主语单数动词修复 | grep "P1/P2/P3 is" 等 (reviewer #2 M11) | ~1 小时 |
| 删除每章顶部 Status block | v1.0 投稿稿不应保留 "Status: DRAFT v0.X" | ~1 小时 |
| frozen log hash + 发布方式 | §5.8 + §8.6 提到 replay-from-log；finalize hash + 发布 URL（reviewer #2 M13） | ~半天 |
| self-confirmation citation 占位符修复 | reviewer #2 M4 | ~半天 |
| 整体语言连贯性 | 逐章读一遍 | ~2-3 天 |

### 优先级 6：artefact 发布

**目标**：投稿前准备好 reproducibility package。

**清单**：
- VirtualSet runtime 代码（`org.twelve.entitir.ontology.runtime`）
- GCPToSQL compiler 代码
- Agent loop 实现
- Entitir-Anon ontology schema + 200 题 gold corpus
- Replay-from-log 工具 + frozen LLM 调用日志
- §11 results 数据（CSV / JSON）
- §11.5 developer study 数据（去标识化）
- Docker compose 一键复现脚本

**发布位置**：GitHub repo（与 DLI 兄弟论文同 organization）+ Zenodo DOI（如果 venue 要求）。

### 优先级 7：投稿

**首选 venue 顺序**（参考 QUALITY-ASSESSMENT.md §4）：

1. **ICDE 2027 Industry**（CCF-A industry track，DDL 约 2026-09 abstract / 2026-10 full）—— 强适配，12+ 页双栏可容纳本论文
2. **FSE 2027 Industry**（CCF-A industry track，DDL 约 2027-01）—— 中等适配
3. **DASFAA 2027**（CCF-B，DDL 约 2026-09）—— 强适配，备选
4. **APSEC**（CCF-B，亚洲）—— 备选

**关键拦路条件**：
- **不能在 DLI arXiv 之前投** —— 否则 self-citation 断链
- **不能在 results 章节缺失时投** —— 否则 reviewer 直接 desk reject (W3 复发)

---

## 验收标准

v1.0 完成时应满足：

- [ ] §11 results 章节存在，含 RQ1-RQ5 完整实测数据 + 三列报告
- [ ] 所有 W3 / W7 状态从 ⏳ 切换为 ✅
- [ ] DLI arXiv ID pin 到所有 `[@dli-paper]` 引用点
- [ ] refs.bib 完整无占位符
- [ ] cross-reference audit 通过
- [ ] PDF 编译通过，~30-35 industry-track 页（含 §11 results 后扩展）
- [ ] artefact 发布到 GitHub + 可独立 reproduce §11 主表
- [ ] 投稿成功（至少首选 venue）

---

## 不做的事

- ❌ **不在实测前写 results narrative** —— 这是 confirmation-bias 红线 (W3)
- ❌ **不在 DLI arXiv 之前投** —— 关键依赖
- ❌ **不冲 CCF-A research track**（TOSEM / FSE Research / ICDE Research） —— framing 已确定为 industry+application；不要切回
- ❌ **不加新的 contribution** —— C1/C2/C3 已稳定，不要加第 4 条（除非实测发现 surprising 强 finding）
- ❌ **不重新打开"是否补 Invariant 4.0 theorem 证明"** —— §6.6 design statement 已 commit (W1)
- ❌ **不引入 Python AOT 应用细节** —— 那是软件学报投稿稿件领域
- ❌ **不重复 GCP 三机制形式化**（OEM / GCP core / future `this`）—— 那是 GCP 兄弟论文领域；P1/P2/P3 仅称 substrate properties

---

## 重要原则

1. **DLI arXiv 是关键依赖** —— 监控 DLI session 进度；DLI arXiv 一旦出，立即 pin
2. **实测优先** —— 实测数据是本论文的 main contribution evidence；polish / refs.bib 可以等实测在跑的间隙做
3. **§7 architectural separation 是核心卖点** —— substrate-only / deployment-stack 分离报告是 reviewer #2 W6 根治的方式；不要在 §11 results 时合并报告
4. **诚实报告**：实测结果不如预期时，**不要为了 narrative 调参数**——这是 §8.6 pre-registered protocol 的目的；任何 post-hoc 调整要明示为 exploratory
5. **三个月时间预算** —— 实测 6-8 周 + polish 2-3 周 + arXiv 等待 0-4 周（与 DLI session 并行）。如果实测超期，先 hold polish，集中精力跑数据。

---

## 关联文档（在 thesis/papers/virtualset/）

- [`README.md`](README.md) — 项目总览 + 状态 tracker
- [`OUTLINE.md`](OUTLINE.md) — 10 章详细 outline + reviewer #2 W1-W10 + M1-M14 checklist
- [`SOURCES.md`](SOURCES.md) — 章节级素材源映射 + **顶部 Application-Content Boundary**
- [`QUALITY-ASSESSMENT.md`](QUALITY-ASSESSMENT.md) — 真实质量评估 + W1-W10 根治状态 + venue 适配性
- `00-abstract.md` 至 `10-conclusion.md` — v0.1 主文 10 章 + abstract
- **`11-results.md`** — 本 session 待新建（实测完成后）
- **`refs.bib`** — 本 session 待整理

## 关联文档（其他目录）

- `../legacy/meta/review-reviewer2.md` — Reviewer #2 simulated review；W1-W10 + M1-M14 checklist 原始来源
- `../legacy/meta/experiment-plan.md` — 实验计划（部分细节可参考）
- `../legacy/06-evaluation.md` — 旧 §6 evaluation（**已移除 Expected pattern**，但 dataset / baseline / RQ 设计可参考）
- `../dli/` — 兄弟主力论文；等其 arXiv ID
- `../legacy/GCP-软件学报.docx` — Python AOT 投稿稿件；本 session **不要碰**

---

## 决策日志

| 日期 | 作者 | 变更 |
|------|------|------|
| 2026-05-29 | papers/virtualset session × 作者 | 初稿。VirtualSet 主文 v0.1 完成；本 prompt handoff 给独立 evaluation + polish + 投稿 session。预计工作量 2-3 个月（实测部分 6-8 周）。 |

任务到此结束。预计 finalize 路径总时长：**~2-3 个月**（实测 6-8 周 + polish 2-3 周 + arXiv 等待与 DLI session 同步）。
