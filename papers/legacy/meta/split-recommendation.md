# 论文拆分建议报告

> 致：VirtualSet 论文作者
> 主题：论文系列拆分与投稿优先级建议
> 立场：策略顾问视角（非审稿人视角）
> 日期：2026-05-27

## 一句话建议

**不是再开第三篇 framing 论文，而是承认 GCP 就是 framing 论文**：把理论层留给 GCP，把 VirtualSet 瘦身为应用 + 系统论文，把 Outline 降为 tech report，把 sharedexploration 合并进 VirtualSet。整个系列从"4 篇松散排队"收敛为"2 篇主力 + 1 份引用源"，关键路径是 GCP。

## 现状盘点

当前实际在排队的论文 / 报告：

1. **GCP 英文稿**（`author2026gcp`，README 显示 2026-05-21 arXiv 待提交）—— 四维约束系统、future `this` soundness、lattice monotonicity、`can_chain` 语义。**PL 理论层**。
2. **Outline language reference**（`author2026outline`）—— 语法、操作语义、ontology-as-program-text。语言设计报告。
3. **shared autonomous ontology exploration**（`author2026sharedexploration`）—— Phase A/B/C/D/E agent loop 协议、`EvalExpressionTool`、`GetMembersTool`。
4. **VirtualSet**（本论文，目标 TOSEM 2026-08-23）—— 上面三者的 NL2SQL 应用 + 双路径解释器 + 评估。

问题：四篇互为引用、互相支撑，但目前 VirtualSet 一篇承担了过多 framing 任务（substrate-requirements paradigm、P1/P2/P3 必要性、Invariant 4.0、Corollary 4.2），而真正给这些声明形式化的内容都在尚未发表的 GCP 与 Outline 论文里。审稿人无法独立验证，会形成投稿瓶颈。

## 推荐拆分：2 篇主力 + 1 份引用源

| 论文 | 定位 | 内容范围 | 目标 venue |
|------|------|----------|------------|
| **GCP**（主力 1） | PL 理论 | 四维约束、future `this` soundness、lattice monotonicity、`can_chain` 形式化、**P1/P2/P3 substrate-requirements paradigm 在此首发** | OOPSLA / PACMPL / TOPLAS |
| **VirtualSet**（主力 2，重写后） | 应用 + 系统 | VirtualSet 抽象、惰性语义、GCPToSQL L1/L2/L3 双路径解释器、agent loop NL2SQL 具体化、Phase A.0 / Phase E 部署层、NL2SQL 实证 | APSEC / DASFAA / JCST（CCF-B 稳）；ICDE Industry / FSE Industry（CCF-A 有戏） |
| **Outline reference**（引用源） | 语言报告 | 语法 + 操作语义 | arXiv tech report，不必投顶会 |

**sharedexploration 合并进 VirtualSet §4**。理由：agent loop 是 VirtualSet 论文叙事的核心一环，单独拆出会让 VirtualSet §4 变成空气墙（"为什么 Phase A 这样做？请见另一篇"），而 sharedexploration 单独成篇又缺乏完整应用故事支撑。合并后 VirtualSet 论文更厚、更自包含、引用链更短。

## GCP 是关键路径

整个系列的天花板由 GCP 决定。如果 GCP 论文里：

- future `this` 的 soundness 证明不严
- lattice monotonicity 没有 mechanized 或至少 paper-length proof
- `can_chain` 的可计算性 / 复杂度没说清

那么 VirtualSet 再怎么 polish 都救不了它，因为整个 substrate-requirements 论证的根都在 GCP。**真正应该集中精力的地方是把 GCP 那篇做扎实，而不是反复打磨 VirtualSet 的 framing**。

GCP 必须先于 VirtualSet 落地：理想情况是 GCP 已被某 venue 接收（即使是 workshop / arXiv 锁定优先权也行）、或与 VirtualSet 同窗口投稿且 arXiv 上有定型版本可被引用。否则 VirtualSet 的审稿人都会卡在 "核心 building block 依赖未发表 self-citation" 这一关。

## VirtualSet 论文瘦身后的样子

把 framing 责任让渡给 GCP 之后，VirtualSet 论文的清洁版本应该是这样：

- **Contribution 清单**只剩三条：(C1) VirtualSet 抽象 + 双路径解释器架构；(C2) 集成 agent loop 在 NL2SQL × ontology 上的实证；(C3) 部署层模式（contrastive exemplar + heterogeneous judge）。
- **§1 / §3** 不再独立论证 P1/P2/P3 必要性，全部引用 GCP；本文只复述这三条作为设计依据。
- **§4 Invariant 4.0** 降级为 design statement 而非 theorem；Corollary 4.2 全文统一为 `O(L)` 工程上界，从 contribution 列表移除。
- **标题** 改为不 overclaim 的版本（候选：*"VirtualSet: A Type-Guarded NL2SQL System over Ontology-Grounded Schemas"* 这类应用导向的题）。
- **§6** 实测扎实做出来，把 headline 留给 EX@1 / HALL / 延迟 / 成本这些工程数字。

这样的 VirtualSet 论文不再试图同时拿"PL 理论"和"SE 系统"两块奖牌，而是干净地做后者一块，反而更稳。

## 行动清单

按重要性排序：

1. **优先做 GCP**。把 future `this`、lattice monotonicity、`can_chain` 形式化做完。GCP 不稳，VirtualSet 没救。
2. **决定 sharedexploration 处理方式**。建议合并进 VirtualSet §4。如坚持独立，VirtualSet §4 就需要重写到几乎只剩 phase 名字 + 引用箭头的程度。
3. **VirtualSet 按"应用 + 系统"重写**。删 substrate-necessity 强声明、删 Invariant 4.0 强表述、删 `O(L · log M)`、改标题、降 contribution 清单到三条。
4. **§6 实测跑完**。按 README 日历推进，但要做好 GCP 没及时落地就推迟 VirtualSet 投稿的预案。
5. **重新评估投稿日历**。当前 2026-08-23 TOSEM 节奏建立在"GCP 论文 5 月底投出 + VirtualSet 8 月底投出"两个截止日都按时之上，任一滑动都会引发引用链断裂。建议把 VirtualSet 目标改为 2026 末或 2027 Q1 的 CCF-B 窗口（如 ICDE 2027 / DASFAA 2027 / JCST 滚动），给 GCP 充足落地时间。

## 备注

这份建议的核心立场是：**当前 VirtualSet 论文不是工作不行，是定位错位**。把它从"想冲 CCF-A 理论顶会"拉回"扎实冲 CCF-B 系统论文 / 有机会冲 CCF-A industry track"的轨道，工作本身的价值会被更恰当地展示，而不是被一组它支撑不住的强声明拖累。GCP 那篇承担起理论责任之后，整个系列的论证压力会均匀化，VirtualSet 论文也会回到它本来就够格的位置。
