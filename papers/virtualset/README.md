# Paper: VirtualSet — 系统 + 应用篇（重写后）

> **Status**: 📝 PLACEHOLDER — 占位目录，等待 GCP arXiv 落地后启动
> **Created**: 2026-05-29
> **Spec source**: [`../legacy/meta/split-decision.md`](../legacy/meta/split-decision.md) §5
> **Legacy reference**: 原 paper-virtualset 草稿在 [`../legacy/`](../legacy/)；其中大量内容（VirtualSet 抽象、双路径解释器、agent loop、§6 实验设计）会被搬过来重组

## 这是什么

VirtualSet 论文是 2026-05-29 拆分决定后的**主力 2**：一篇系统 + 应用论文，**不**承担 substrate-requirements 理论论证（让渡给 GCP 论文）。

## 新 contribution 列表（三条）

- **C1** — VirtualSet 抽象 + GCPToSQL L1/L2/L3 双路径解释器架构（**系统**贡献：lazy semantics、dual-path execution、semantic preservation claims 5.1/5.2/5.3）
- **C2** — agent loop 在 NL2SQL × ontology 上的实证（应用贡献：六阶段协议、`GCPErrCode` 反馈、收敛行为的工程描述）
- **C3** — 部署模式：contrastive exemplar (Phase A.0) + heterogeneous judge (Phase E)（部署层加固）

## 与 GCP 论文的边界

| 主题 | 本论文 | GCP 论文 |
|---|---|---|
| OEM / four-dimensional GCP / future `this` 形式化 | 引用 ≤ 0.5 页 | 主线（GCP mechanisms） |
| P1/P2/P3 substrate-requirements paradigm | 复述作为设计依据 | 首发与充分性论证 |
| Invariant 4.0 | design statement（非 theorem） | — |
| Corollary 4.2 | `O(L)` 工程上界，从 contribution 移除 | — |
| **VirtualSet 抽象 + 双路径解释器** | **主创新（C1）** | sketch 1 段 |
| **Agent loop 实证** | **主创新（C2）** | sketch 1 段 |
| **部署模式（A.0 + E）** | **主创新（C3）** | — |

## 章节级 patch 计划

参见 [`../legacy/meta/split-decision.md`](../legacy/meta/split-decision.md) §5：

- §1 / §3：删 substrate-necessity 强声明
- §4：Invariant 4.0 降为 design statement；`O(L · log M)` 全部改为 `O(L)`，从 contribution 移除
- §5：双路径解释器**升格为主线**
- §6：删 Expected pattern 类前置结论；实测扎实做出来
- §7：substrate matrix 调整或下移
- 标题：删 "Hallucination-Free"

## sharedexploration 内容并入本论文 §4

原 agent loop（六阶段 A.0 / A / Reach / C / D / E）作为本论文 §4 完整一章，不再独立成篇。

## 目标 venue

- **CCF-B 稳底盘**：DASFAA 2027 / JCST 滚动 / APSEC
- **CCF-A 有戏**：ICDE 2027 Industry / FSE 2027 Industry

不再绑定 TOSEM / CCF-A 主刊。

## 启动前置条件

⚠️ **本论文重写必须等 GCP arXiv 版本 pin 住引用之后**才能 finalize，否则 self-citation 断链问题（reviewer #2 W7）不解决。

## 工作产出（2026-05-29 启动日）

- ✅ [`OUTLINE.md`](OUTLINE.md) — 详细 outline（10 章 + 体量估算 + 章节级素材源 + reviewer #2 W1-W10 + M1-M14 根治 checklist + open questions）
- ✅ [`SOURCES.md`](SOURCES.md) — Application-content boundary（与 GCP / Python AOT）+ 章节级素材源映射表（60% 整合 + 25% 重新组织 + 10% 去循环化 + 5% 新写）
- ✅ [`00-abstract.md`](00-abstract.md) — Abstract v0.1（~285 词）+ 新标题 + 候选 + keywords + CCS
- ✅ [`01-intro.md`](01-intro.md) — §1 Introduction v0.1（~1500 词）含 C1/C2/C3 contributions + §1.3 What we claim/do not claim + §1.4 organization

## 状态

- [x] OUTLINE 草案
- [x] SOURCES 映射表 + boundary
- [x] Abstract v0.1
- [x] §1 Introduction v0.1
- [x] §2 Motivation: silent plausibly-wrong number v0.1
- [x] §3 Background: GCP mechanisms & Outline v0.1
- [x] §4 VirtualSet abstraction & lazy semantics (C1) v0.1
- [x] §5 GCPToSQL dual-path interpreter (C1) v0.1
- [x] §6 Six-phase agent loop (C2) v0.1
- [x] §7 Deployment-layer lifters (C3) v0.1
- [x] §8 Evaluation design (no numbers yet) v0.1
- [x] §9 Related Work v0.1
- [x] §10 Discussion + Conclusion v0.1
- [x] QUALITY-ASSESSMENT.md
- [x] **主文 v0.1 全部完成（2026-05-29，~17 700 词 / ~28-30 industry-track 页）**
- [x] **2026-05-29 独立 session handoff prompt** → [`VIRTUALSET-SESSION-HANDOFF.md`](VIRTUALSET-SESSION-HANDOFF.md)：独立 evaluation + polish + 投稿 session 的完整启动指令（预计 2-3 个月）
- [x] **v0.1.1 addendum（2026-06-11，§5 同步实现进展）**：§5.2 新增 expression rewrites（算术谓词 + `ORDER BY (age*2)` 排序键下推，回归测试 `OntologyWorldTest.test_mode_arithmetic_order_by_pushes_to_sql` 钉住）与 computed projections（struct map → SELECT 计算列，`ProjectedSetValue` 投影扩展载体，单向纪律不破坏 Claim 5.2）；§5.8 新增 streaming-path cost profile（GCP 解释器调优 26–34%，harness `outline/.../InterpreterPerfBenchmark.java` 入 reproducibility package）+ correlated reverse-edge N+1 诚实披露（batching 为 future work）。实现侧出处：entitir/ontology 2026-06 projection work（`GCPToSQL`/`ProjectedSetValue`/`ProjectionSQL`，`StructMapSQLTest`/`VirtualSetSQLTest` 覆盖）
- [ ] **finalize 等待 GCP arXiv 落地**
- [ ] §8 实测扎实跑完
- [ ] refs.bib 整理（~50 个 @citation 占位符）
- [ ] v0.1 → v1.0 polish + cross-reference audit
- [ ] artefact 发布
- [ ] 投稿
