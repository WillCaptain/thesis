# Papers Container — 三篇英文论文 + Legacy

> **Created**: 2026-05-29（拆分决定执行日）
> **决策依据**: [`legacy/meta/split-decision.md`](legacy/meta/split-decision.md)

## 目录定位

| 子目录 | 定位 | 状态 |
|---|---|---|
| [`gcp/`](gcp/) | **理论**：GCP / Generic Constraints Projection（OEM + 四维推断 + future-this 形式化） | 进行中 · arXiv:2607.19693 |
| [`future-this-crr/`](future-this-crr/) | **实践**：Future-This / CRR — Stream/RS 具体家族扩展（SCI/EI · COLA-class） | ✅ v1 初稿（2026-08-01）· `latex/main.pdf` |
| [`virtualset/`](virtualset/) | **应用**：VirtualSet 系统 + ontology / LLM | arXiv:2607.18821 |
| [`outline/`](outline/) | **引用源**：Outline 语言 reference (arXiv tech report)，不投顶会 | ✅ v0.1 主体完成（2026-05-29，~14 000 词 / ~22-25 页） |
| [`legacy/`](legacy/) | 原 `thesis/paper-virtualset/` 整体——TOSEM 2026-08-23 路线的 1.0 全文（已 superseded）+ meta 决策文档 | ✅ 历史快照，只读 |

## 演化叙事（为什么是现在这个布局）

**2026-05-14 至 2026-05-15**：原计划走单篇 TOSEM 投稿路线（2026-08-23 deadline，CCF-A 65-75% 预期），所有内容集中在 `paper-virtualset/`。

**2026-05-27**：Reviewer #2 模拟评审 + 策略顾问视角拆分建议两份独立诊断，同时指认"VirtualSet 一篇承担了过多 framing 任务，substrate-requirements 的形式化都在尚未发表的 GCP / Outline 里"。详见 [`legacy/meta/review-reviewer2.md`](legacy/meta/review-reviewer2.md) 与 [`legacy/meta/split-recommendation.md`](legacy/meta/split-recommendation.md)。

**2026-05-29 r1**：决定 2 篇主力 + 1 份 arXiv 引用源拆分；放弃 TOSEM 8-23 节奏；future `this` 留在主力 1 里不单飞。

**2026-05-29 r2**：作者确认 future `this` soundness 依赖 GCP lattice monotonicity 不可解耦。

**2026-05-29 r3（关键校准）**：通读博士论文 chapter 4 + appendix A 后发现：GCP 全部 7 大定理证明都依赖 OEM 传递性 (A.2)，把 GCP 单独抽出来会触发同款 self-citation 断链。修正拆分边界："GCP 论文" → "**DLI 理论篇**"（OEM + GCP + future `this` 三原理 self-contained）。

**2026-05-29 r4**：执行物理拆分，落地本目录布局。原 `paper-virtualset/` 整体迁移至 `legacy/`；三个新论文目录占位。

完整决策日志见 [`legacy/meta/split-decision.md`](legacy/meta/split-decision.md) 末尾。

## 关键路径

```
DLI（关键路径）
    ├── 从博论 chapter 3 + 4 + appendix A 抽取 + 英文化
    ├── arXiv 提交
    └── 投稿（venue 后定）
         ↓
Outline tech report（应早于或同步 DLI）
    └── arXiv pin immutable 版本
         ↓
VirtualSet（应用层）
    ├── 等 DLI arXiv pin
    ├── 从 legacy/ 搬运 C1/C2/C3 三块章节
    ├── §6 实测扎实跑完
    └── 投 CCF-B 窗口（DASFAA / JCST / ICDE Industry / FSE Industry）
```

**DLI 不落地，VirtualSet 没救**（reviewer #2 W7 结构性提交瓶颈）。

## 与博士论文的关系

英文论文与博士论文**并行**——博论是中文 + 答辩用 + 完整版（三原理 + 两载体 + 三应用 + 实验），三篇英文论文从博论里抽取 / 重新框定 / 国际投稿。两者内容重叠但各自完整。

| 博论位置 | 英文论文中的位置 |
|---|---|
| `chapters/03-outline-oem.md` | DLI §3 OEM + Outline tech report |
| `chapters/04-gcp.md` | DLI §4 GCP + §5 future `this` |
| `chapters/05-virtualset-ontology.md` 应用一/二 | VirtualSet C1 + C2 + C3 |
| `chapters/05-virtualset-ontology.md` 应用三 | Python AOT（可能后续抽出，目前留博论） |
| `chapters/06-evaluation-conclusion.md` RQ3 | VirtualSet §6 |
| `appendix/A-proofs.md` | DLI Appendix A（直接迁移） |
| `appendix/B-grammar.md` | Outline tech report |

## 元决策文档（在 legacy/meta/）

由于物理拆分时选择"meta 全部跟 legacy 走"（2026-05-29 r4 决策），以下跨论文决策文档位于 `legacy/meta/`：

- [`split-decision.md`](legacy/meta/split-decision.md) — **本目录布局的指导文档**，所有 r1–r4 决策日志
- [`split-recommendation.md`](legacy/meta/split-recommendation.md) — 策略视角拆分建议（r1 触发文档之一）
- [`review-reviewer2.md`](legacy/meta/review-reviewer2.md) — Reviewer #2 模拟评审（r1 触发文档之一）
- [`venue-decision.md`](legacy/meta/venue-decision.md) — 投稿目标决策（**已部分 superseded**，待重写）
- [`experiment-plan.md`](legacy/meta/experiment-plan.md) — 实验设计（VirtualSet §6 重写时迁入 `virtualset/meta/`）
- [`sync-notes.md`](legacy/meta/sync-notes.md) — 与博士论文 session 的同步记录

未来：每个新论文目录在工作启动后会建立自己的 `meta/` 目录管理本论文 specific 文档；跨论文决策文档保留在 `legacy/meta/` 作为历史 anchor。
