# ⚠️ LEGACY — 已被 split-decision 取代

> **本目录状态**：HISTORICAL SNAPSHOT，只读
> **被取代日期**：2026-05-29
> **取代依据**：[`meta/split-decision.md`](meta/split-decision.md)
> **新工作位置**：[`../dli/`](../dli/) + [`../virtualset/`](../virtualset/) + [`../outline/`](../outline/)

## 这里保留的是什么

本目录是原 `thesis/paper-virtualset/` 的整体迁移。它代表的是 **2026-05-14 至 2026-05-27 之间** 的 TOSEM 单篇投稿路线的 1.0 全文（~18 350 词 / ~20 页），以及触发拆分决定的两份诊断文档（reviewer-2 模拟评审 + 策略拆分建议）。

**不要在这里继续写作**。本目录作为历史 anchor 保留——拆分后的新论文工作请去 `../dli/`、`../virtualset/`、`../outline/`。

## 内容会怎样被搬运

| 本目录章节 | 去向 |
|---|---|
| §1 / §2 / §3 的 substrate-requirements 论证 + P1/P2/P3 paradigm | → `../dli/` 论文（首发） |
| §3 VirtualSet 抽象 + 惰性语义 | → `../virtualset/` C1 |
| §4 agent loop（六阶段） | → `../virtualset/` C2 |
| §5 GCPToSQL 双路径解释器 | → `../virtualset/` C1（升格为主线） |
| §6 实验设计 + 实测（待跑） | → `../virtualset/` §6（删 Expected pattern） |
| §7 related work | → 拆分到 DLI 与 VirtualSet 两边 |
| §8 conclusion | → 各论文重写 |
| `meta/` 全部决策文档 | 留在本目录（跨论文决策的历史 anchor） |

完整搬运计划与 channel-by-channel patch 见 [`meta/split-decision.md`](meta/split-decision.md) §5 + §10。

---

# Paper: VirtualSet — A Type-Substrate for Hallucination-Free LLM-to-SQL Generation over Ontology-Grounded Schemas

> **Locked title (2026-05-15)** *(superseded 2026-05-29)*: "VirtualSet: A Type-Substrate for
> Hallucination-Free LLM-to-SQL Generation over Ontology-Grounded
> Schemas". Subtitle clarifies the contribution type (a substrate, not
> a generator); the system name VirtualSet leads (SE-paper convention).
>
> **Title superseded 2026-05-29**: "Hallucination-Free" 已确认 overclaim（reviewer #2 W5）；新 VirtualSet 论文标题待定，候选见 review-reviewer2.md W5。

> 投稿稿件工作目录。本目录只受 `paper-virtualset` session 写入；与博士论文 session 共享只读上游素材。
>
> **2026-05-29 更新**：原 paper-virtualset session 路径已变为 `thesis/papers/legacy/`。新工作请去 `../dli/`、`../virtualset/`、`../outline/`。

## Scope

本稿件聚焦博士论文第 5 章（VirtualSet 驱动的大模型本体数据检索）+ 第 6 章 RQ3
（VirtualSet 检索基准）。**不重述** GCP / OEM / future `this` 的形式化，全部
以 building block 形式引用。

## 与博士论文的边界

| 主题 | 本论文 | 博士论文 |
|------|--------|----------|
| Outline 语言 | 引用（≤ 0.5 页） | 第 3 章主线 |
| OEM 类型系统 | 引用（≤ 0.3 页） | 第 3 章 §3.3 |
| GCP 四维约束 | 引用（≤ 0.5 页） | 第 4 章主线 |
| future `this` | 引用 + 在 VirtualSet 中的"应用展开" | 第 3 章 §3.4 |
| **VirtualSet 抽象** | **主创新** | 第 5 章 §5.2 |
| **类型守护链** | **主创新** | 第 5 章 §5.3 |
| **Agent loop** | **主创新** | 第 5 章 §5.4 |
| **GCPToSQL** | **主创新** | 第 5 章 §5.5 |
| **VirtualSet 检索基准** | **主创新** | 第 6 章 §6.4 |

## 文件树

```
paper-virtualset/
├── 00-abstract.md             ← 200-word venue-ready abstract
├── 01-intro.md                ← 1.0p
├── 02-motivation.md           ← 0.5p motivating example
├── 03-virtualset-design.md    ← 2.0p VirtualSet 抽象 + 惰性语义 + 类型守护
├── 04-agent-loop.md           ← 1.0p Agent 错误反馈协议 + 重试 + 收敛
├── 05-implementation.md       ← 0.5p Entitir + world-one + GCPToSQL 集成
├── 06-evaluation.md           ← 3.0p RQ1-RQ5
├── 07-related.md              ← 1.0p 4 个子领域
├── 08-conclusion.md           ← 0.3p
├── refs.bib
├── figures/
├── tables/
└── meta/
    ├── venue-decision.md      ← 投稿目标决策书
    ├── experiment-plan.md     ← 实验设计
    └── sync-notes.md          ← 回流到博士论文 session 的记录
```

## 状态

| 日期 | 里程碑 | 状态 |
|------|--------|------|
| 2026-05-14 | 项目启动；目录建立；CFP 调研完成 | ✅ |
| 2026-05-14 | 立项书 + 实验计划 R2 sign-off（ABCDE 全要） | ✅ |
| 2026-05-14 | §1 / §2 / §3 / §4 草稿 1.0 完成（~9400 词 / ~10.5 页） | ✅ |
| 2026-05-14 | §7 Related Work 草稿 1.0（~3000 词 / ~3 页，39 真实引用） | ✅ |
| 2026-05-14 | §5 / §6 / §8 草稿 1.0 + cross-reference audit | ✅ |
| 2026-05-14 | **全文 1.0 完成** ~18 350 词 / ~20 页 | ✅ |
| **2026-05-21** | GCP 英文稿 arXiv 提交 | ⏳ |
| 2026-05-28 | 3200 题数据集 corpus + κ 一致性 | ⏳ |
| 2026-06-25 | 全 60-cell 实验矩阵 + N=12 developer study | ⏳ |
| 2026-07-09 | 收敛引理 + 主表 + Pareto 图 | ⏳ |
| 2026-07-30 | 论文 1.0 草稿 | ⏳ |
| **2026-08-23** | **TOSEM 投稿** | ⏳ |

> **投稿目标**：TOSEM (Plan A) / TSE (Plan B) / TOPLAS (hedge)。
> **CCF-A 预期概率**：65–75%（全 ABCDE 加固后）。
> **预算**：~$2900 USD（API + 12 位被试 honorarium）。
> 详见 `meta/venue-decision.md` 与 `meta/experiment-plan.md`。
