# Reviewer Report — Sharp Pass (TOSEM Reviewer #2 voice)

> **Reviewer**: Anonymous (Reviewer #2 simulated, AC-aware)
> **Paper**: VirtualSet: A Type-Substrate for Hallucination-Free LLM-to-SQL Generation over Ontology-Grounded Schemas
> **Read state**: 全部 9 个章节 1.0/2.0/3.x draft, refs.bib, README.md (2026-05-15 状态)
> **Date**: 2026-05-27
> **Tone**: 严厉、actionable；按 TOSEM 风格组织；preliminary recommendation 给在最后。

---

## 1. Summary (我读到了什么)

作者声称识别出"在 LLM × ontology 导航场景下，present-before-emit 范式所需的三条 substrate 性质 P1/P2/P3"，并把 Outline + GCP + VirtualSet 包装为"第一个把 P1/P2/P3 全部以 zero-boilerplate intrinsics 方式提供"的参考实现。围绕它建了一个六阶段 agent loop（A.0 / A / Reach / C / D / E），声称两条保证：(a) **Invariant 4.0** —— 收敛 chain 中 identifier 100% 合法或显式拒绝；(b) **Corollary 4.2** —— 在 `O(L · log M)` 轮内终止（**这一点正文已自我撤回**，见下）。§5 描述了双路径解释器（SQL ∪ bounded streaming）。§6 是 60-cell 主矩阵 + 4 个 ablation + 12 人 developer study 的占位骨架，外加一组 §6.5.5 v1 whitebox 小数（10 题 + 20 段 + 10 控制段）。§7 用 4 个相关领域 + 一张 substrate comparison matrix 定位。

简而言之：**一个雄心很大的范式级声明 + 一个尚未完工的实验骨架 + 一份非常容易被攻击的"自定义评判标准的比较表"**。

---

## 2. Strengths (有什么值得保留的)

不堆形容词，只列三条真正成立的优点：

1. **问题陈述清楚而且重要**。§1 / §2 描述的"silent plausibly-wrong number"问题是 LLM-driven analytics 部署里确实存在的、被产业界低估的风险。把它从 syntactic hallucination 与 RAG miss 中区分出来作为独立 failure mode 来研究，是个 reasonable framing。
2. **member-access 粒度的设计权衡明确**。§1.5 把"为什么不在 token level 拦截"讲清楚了（虽然论据本身有问题，见 W4），至少把架构选择的理由暴露给了审稿人。
3. **§5.2.3 的 pre-flight cardinality check + STREAMING_OVERFLOW 信号**是工程上的小亮点。作者自己也承认这是为修复早期 silent truncation 漏洞而引入的；把这种自我修正过程写进论文是诚实的。

诚实地讲：上面这三条加在一起，撑不起一篇 TOSEM 的接收线。

---

## 3. Major Concerns (致命的)

### W1. Invariant 4.0 是 **trivially true by definition**，不是 substrate guarantee

§4.4 自己写得很清楚：

> "We call this an *invariant* rather than a *theorem* deliberately. The statement above is true by construction of Phase C — the exit predicate is *defined* to accept only identifier-clean chains."（04-agent-loop.md L316-321）

把这句话翻译一下：**"Phase C 接受的 chain 都是 identifier-clean 的，因为我们把 Phase C 的接受条件定义成 identifier-clean"**。这是 definition，不是 guarantee。作者反复在 abstract、§1.2 C3、§4.4、§7.5 positioning paragraph、§8 conclusion 把"100% terminal validity"宣传为一个**与所有 post-hoc-checker baseline 区分本质的强结构性结果**。但只要 Phase C 接受谓词被定义为"全部 member access 都过 closure check 才算 converge"，这个 invariant 就是 trivial 的；同样的把戏 TypeChat、DIN-SQL Self-Correction、MAC-SQL Refiner 都可以套上一层 "我们的 exit predicate 也是这么定义的" 来取得同款保证。

真正非平凡的版本会是：**Phase C 的接受谓词不可被绕过 / 不存在某条 path 让 hallucinated chain 通过 exit predicate**。这个声明需要一个端到端的可执行规约，而不是"`assertEquals(1.0, terminalRate, 0.0001)` 是 regression check 不是经验证据"（§4.4 自语）。

→ **Action**: 要么把 Invariant 4.0 降级为 design statement / 软陈述，从 abstract / §1.2 contributions / §8 conclusion 的 "structural correctness guarantee no prior soft-prompt or post-hoc-check baseline carries" 里删掉；要么提供 mechanized proof（Coq / Lean）说明 Phase C 在所有 LLM 行为下（包括对抗性 prompt 注入）都不会接受 identifier-invalid chain。当前的 informal 表述既无法 verify 也无法 falsify。

### W2. Corollary 4.2 全文严重不一致：abstract / §1.2 / §8 仍说 `O(L · log M)`，§4.4 已自我撤回

这是一处任何审稿人**5 分钟内就能抓到**的 internal inconsistency：

- **Abstract / 00**: "convergence bound (Corollary 4.2: `O(L · log M)` rounds)"
- **§1.2 C3**: "the loop terminates or aborts in `O(L · log M)` rounds for chains of length `L` over a schema with `M` per-position symbols"
- **§4.4 (later in the same paper)**: "We **do not** prove a `O(L · log M)` bound; an earlier formulation claimed one but its proof relied on an unsubstantiated halving property of candidate-set shrinkage. The genuine bound is linear: `O(L)` with deployment constants"
- **§4.5**: "Corollary 4.2's `O(L · log M)` bound generalises to `O(outer × L · log M)` under the outer budget" —— 直接矛盾 §4.4 刚刚说的话
- **§8**: "the convergence bound of Corollary 4.2 (`O(L · log M)`)" —— 又回到了错误版本

退一步说：即使统一为 `O(L)`，这个 bound 也**不是 substrate 性质，而是工程参数 `k=3`** —— Phase C 内部重试 ≤ 3 次后必然弹出，所以 ≤ 3L 轮终止。这只是 "我们硬限 3 次然后放弃"。把它列为 contribution C3，与 baseline 自调试 loop 的 "也有重试上限" 没有 substantive 区别。

→ **Action**: (a) 立刻把全文 `O(L · log M)` 全部改为 `O(L)`；(b) 重新评估 C3 是否还构成 "no self-debugging / Reflexion / Self-Refine baseline has proven" 的独立贡献——按现在的形式它就是 "deployment-configured budget"。把它降格为 §4.5 的工程描述，不再放到 contribution 列表里。**绝不能让 abstract 和正文打架的状态进入投稿版本。**

### W3. C4 "Empirical demonstration" 是空头支票，§6 不可投稿

§6 自己的 header 写着 "**§6 EXPERIMENT DESIGN UNDER REVISION**" 和 "RQ structure / baselines / datasets / results tables 正在重建"。截止到当前 draft：

- **3200 题主矩阵**：60 cells × 3 seed，全部是 `TODO§6-FIGURE-N` placeholder。所有 RQ1 / RQ2 / RQ3 / RQ4 / RQ5 表格都是 "TODO TODO TODO"。
- **唯一的真实数字**是 §6.5.5 v1 whitebox：Protocol 1 用 10 道题、Protocol 2 用 20 段幻觉 + 10 段对照。作者自己把它定位为 "calibrated lower bound, not headline"，而且承认 100% terminal validity "is asserted by `assertEquals(1.0, ...)` ... a safety net against implementation regressions, not empirical evidence for Invariant 4.0"。
- **mypy 0%/25% 对比**：作者自己定性为 "structural observation, not a head-to-head comparison ... mypy was not designed for this regime and the comparison would be a strawman"。**那为什么还放在 §6.5.5 表格里？** 投稿后会被引用成"VirtualSet 100% 对 mypy 0%"，作者的免责声明挡不住误读。
- **真正承诺的 head-to-head 对手 TypeChat**：在 §6.4 baseline matrix（B1-B7）里**根本没有出现**。§6.5.5 说 "we include TypeChat in the §6.4 baseline matrix; the head-to-head results are reported in §6.6" —— 这不是事实。当前 §6.4 列表是 B1 Cypher / B2 SQL / B3 GraphQL FC / B4 RAG-template / B5 self-debug / B6 DIN-SQL / B7 ChatKBQA，**TypeChat 缺席**。
- **LMQL / Outlines** 在 §7.2 用一段 latency 论据（"~1 minute end-to-end on the reference stack"）直接挡掉，没有任何实测数据。这是个**不可接受的回避**，特别是因为论文的整个 narrative 围绕"为什么不在 token level 拦"。
- **README 里 2026-05-28 才完成 3200 题语料、2026-06-25 完成 60-cell 矩阵、2026-07-09 才出主表与 Pareto 图**。当前是 2026-05-27。**也就是说作者在实验数据完全不存在的状态下，已经把 abstract 和 §6.6.X 的"Expected pattern"和"Headline claim"写好了。** 这是 confirmation bias 的标准形态：先写结论再做实验。

→ **Action**: 在拿到完整 §6 数据并独立 sanity-check（最好让 lab 之外的 reviewer 独立跑一遍 reproducibility pack）之前，**不要投稿**。把 C4 从 contribution list 里临时下架，或者明确说 "deferred to §6（still pending）" 的同时不要写 "Expected" 那种暗示已经知道结果的句子。当前 abstract 的 "Experimental evaluation is reported in §6 against a main matrix of 3 200 questions ..." 这一句完全是对未来事件的现在时陈述。

### W4. "Substrate Requirements jointly necessary" 在 §3 中的必要性论证是循环的

§3 必要性论证的开头就承认了 scope：

> "the necessity arguments below apply to **the present-before-emit paradigm we propose**, not to arbitrary anti-hallucination architectures"（03-virtualset-design.md L31-33）

然后 P1 必要性的论证逻辑是：

> "If the candidate vocabulary at any chain step has no schema-bounded upper bound ... the navigator cannot present a finite closure, and the present-before-emit protocol of §3.5 collapses into validate-after-emit."

这是在说："如果不用 P1，就不能做 present-before-emit"。但是 present-before-emit **是被定义为** 一个需要在每一步呈现 finite closure 的范式。所以这个论证本质上是："如果不能呈现 closure，就不能呈现 closure"。

P2 / P3 的必要性论证同样循环：作者在定义里把"navigator 在 each step 呈现 entity-specific closure"塞进 present-before-emit 的内涵，然后证明 entity-dimension preservation 与 runtime closure projection 对这个范式是必要的。**这等价于把结论藏在前提里**。

更严重的是：作者然后用 §7.6 substrate matrix 来宣称 "Outline + GCP 是第一个把 P1/P2/P3 全部 intrinsic 提供的 substrate"。这相当于自己定义了一组性质，自己设了门槛（包括 P3 的 "<100ms per call" 和 P4 的 "same-call delivery"），然后宣布只有自己满足。**P3 的 100 ms 门槛是按 Outline+GCP 自己的实测能力反推的吗？** 论文里没有 Outline+GCP 的 `can_chain` 延迟测量，所以这条门槛本身的合理性也无法 verify。

→ **Action**: (a) 把 §3 必要性论证重写为正面的、定理风格的陈述（"any system providing finite candidate enumeration must have ..."），不要把 paradigm 名字反复塞进前提；(b) §7.6 P3 的 "<100ms" 必须给出本 paper 测出的 Outline + GCP `can_chain` 延迟分布，否则这条 acceptance criterion 是 self-serving 的；(c) 把 contribution C1 改写为 "we identify three properties that are **sufficient** for present-before-emit and present-before-emit is sufficient for substrate-level identifier validity"，删掉 "necessity" 的强声明——你的论证不支撑必要性。

### W5. 标题 "Hallucination-Free" 与正文 disclaimer 不一致，是 overclaim

标题（locked 2026-05-15）是 **"Hallucination-Free LLM-to-SQL Generation"**。但是：

- §4.4 自己限定 invariant 只覆盖 **identifier validity**，不覆盖 intent match / streaming truncation / schema metadata correctness / lambda body 内的 user-defined function 语义。
- §6.6.2 表格 "Expected pattern" 里说 "Any non-zero contribution to Ours's HALL row comes from chains accepted by the type engine that nonetheless encode a wrong business question — a distinct failure mode discussed in §6.9 (construct validity)"。也就是说 Ours 本身就预期 HALL > 0，只是把它归类为另一种 failure mode。
- §2.2 motivating example 里 GPT-4o + bare Cypher 的三个错误，其中 `e.age > 65` vs `e.age >= 65` 这个 **off-by-one** 不属于 identifier hallucination，VirtualSet 是靠 schema-attached `__hint__` 来引导 LLM 的——这把责任转嫁给了**本体作者**：他得正确地写 hint。如果他写了 `__hint__ = "age >= 65"`，LLM 就用对的；如果他没写，LLM 还是会蒙。这个 failure mode 没有被消除，只是被 relocate 到了 schema 维护层。论文用 "schema-authoring discipline is a separate research and engineering concern that falls outside this paper's scope"（§3.1）就把这个问题挡掉了——但 motivating example 的核心 selling point 就建立在 schema 写得对这个假设上。

标题宣称 hallucination-free，正文限定为 identifier-only，并把 off-by-one / wrong-cardinality / intent-mismatch 全部挪到 deployment layer（Phase E）或者 schema 作者头上。审稿人会立刻判定为 **overclaim**。

→ **Action**: 改标题。候选：
- "Identifier-Hallucination-Free LLM-to-SQL Generation via a Navigable Type Substrate"
- "Present-Before-Emit: A Type-Substrate Paradigm for Schema-Bounded LLM Query Generation"
- "A Substrate for Identifier-Validity in LLM-Generated Ontology Queries"

哪个都比当前的版本可投。

### W6. Phase A.0 与 Phase E 的 "deployment layer" 标签是 positioning 巧技，不要被它骗

作者花了大量笔墨论证：
- Phase A.0（contrastive exemplar library）**不属于 Invariant 4.0**，所以 substrate guarantee 不依赖它。
- Phase E（heterogeneous-model judge）**不属于 Invariant 4.0**，所以 substrate guarantee 不依赖它。

然后在 §7.2 Few-Shot Exemplar Dependence 表里大力批评 DIN-SQL / MAC-SQL / ChatKBQA "依赖 exemplars"，宣称 "Ours: None at baseline"。

但是 §6.6.1 的 headline 是 EX@1，**EX@1 测的是端到端 accuracy**。端到端 accuracy 在 production 部署里**必然依赖 A.0 和 E**，否则 intent-mismatch 类错误全部漏过。作者在 §6.5.5 / §7.2 的对比里使用 "substrate-only baseline" vs "deployment with A.0/E enabled"，但 readers 看到的 headline 数字其实是哪一个？§6.6.1 placeholder 没有说清楚。

更骚的操作：**Phase E (judge) 用的是不同 vendor 的 LLM 作为验证器**。判定 verdict ∈ {PASS, REVIEW, RETRY}。RETRY 会触发 outer retry。也就是说 Phase E 改变了 chain 的最终内容。这种情况下声称 "Phase E 不是 substrate component" 是 disingenuous：Phase E 直接参与了 chain 选择。

→ **Action**: (a) 在 §6 headline table 里**明确分两列报告**："substrate-only EX@1" 和 "deployment-stack EX@1"。两个数字都需要存在，且在 abstract 和 §1.2 contribution 表述里讲清楚 headline 引用的是哪一个。(b) §7.2 与 DIN-SQL 对比的 fairness check 需要：用同样的 deployment stack（A.0 + E）vs DIN-SQL 用同样数量的 exemplars，重新跑一次。否则 "substrate-only vs author-curated 8 exemplars" 是不对称比较。

### W7. 关键 building block（GCP / Outline / future `this` / can_chain / sharedexploration）全部依赖未发表的 self-citation

引用栈：
- `\cite{author2026gcp}` —— GCP 工程内部资料，README 注明 "2026-05-21 arXiv 提交 ⏳"
- `\cite{author2026outline}` —— Outline 语言 reference
- `\cite{author2026sharedexploration}` —— Shared autonomous ontology exploration protocol

P2 的 soundness（"we do not prove this property. The Outline `this{...}` mechanism, the GCP four-dimensional constraint lattice that supports it, and the soundness of the resulting subtyping behaviour are all established in the GCP paper"，§3.3 L398）完全引用到一篇可能还没投出去的 companion paper。同样，§4.4 convergence 论证 "rests entirely on the GCP lattice monotonicity result of \cite{author2026gcp}"。§3.4 `can_chain` 的实现说 "is the host-facing projection of `EvalExpressionTool` in `entitir/aip`"，但 EvalExpressionTool 的形式化在 sharedexploration paper。

**审稿人的视角**：被告知本文的核心 substrate guarantee 依赖三篇我看不到的 companion paper。即使 reproducibility pack 提供了源码，arXiv 上没有定型的伴生论文意味着任何 "soundness" / "monotonicity" 引用都不可独立验证。这是一个**结构性的提交问题**——TOSEM 大概率会 desk reject 或者退回让你先把 supporting publication 落地。

→ **Action**: (a) GCP 英文稿必须在本论文之前或同步上 arXiv，并把版本号 pin 到一个 immutable 链接；(b) Outline reference 同样；(c) 如果做不到，必须把 future `this` 的 soundness 论证、`can_chain` 的语义、GCP lattice monotonicity 引理**精简但完整地搬到本文 Appendix**——self-contained 否则不可投。

### W8. Entitir-Anon 自己设计、自己标注、自己评

§6.2 / §6.9 自己承认：

- Entitir-Anon 是作者**自己设计的**"controlled industrial-style"语料，50 entities / 100 relations。
- Gold annotations 由"两位标注员"做（身份不明，paper-virtualset session 内部？），target κ ≥ 0.8，**实际 κ 还没测**（README 显示 "3200 题数据集 corpus + κ 一致性 ⏳ 2026-05-28"）。
- §6.9 External validity 一段："we do not claim Entitir-Anon corresponds to a production system; it is a *controlled industrial-style* corpus by design."

把这些放在一起：**作者写本体 → 作者出题 → 作者编 gold → 作者写系统 → 作者跑实验 → 作者解读结果。** Entitir-Anon 上 200 题占 3200 题总数的 6%，但 §2 motivating example、§3.7 worked example、§6.5.5 v1 whitebox、§6.6.2 hallucination-split 全都是在 Entitir-Anon 上做的。Spider 和 KQA Pro 在 §6 主矩阵里固然在，但所有关键 narrative 都靠 Entitir-Anon。

→ **Action**: (a) Entitir-Anon 至少需要**第三方 reviewer 独立验证 gold**（不只是两个内部 annotator）；(b) §6 的 headline accuracy claim **必须以 Spider 和 KQA Pro 的数字为主**，Entitir-Anon 作为辅证；(c) κ 没出来之前不要写 "two annotators producing a gold corpus"——目前的 README 状态是 corpus 自己也还没 ready。

### W9. Lemma 4.1 的弱化版本没有撑起 §4 的 framing

§4.4 把 lemma 从 "strict descent" 弱化为 "C(t+1) ⊆ C(t)"，proof 说严格性依赖"navigator's own bookkeeping (e.g., a list of out-of-set tokens emitted earlier in this round-cycle to suppress immediate repetition of an already-rejected symbol)"。

也就是：**lemma 严格性依赖一个 LLM-host 实现的 dedup 列表**。这不是 substrate 性质，这是 agent loop wrapper 的一个工程选项。如果实现者没写 dedup，lemma 退化为 trivially `C(t+1) = C(t)`（候选集不变，LLM 反复试同一个非法 token），termination 完全靠 k=3 上限。

§4.4 自己说 "Termination is therefore **engineering**, not lattice-theoretic." 这等于承认 §4 整章的 "structural convergence guarantee" 名头是浮的。

→ **Action**: 删 Lemma 4.1 或者只把它作为"observational property of the navigator with dedup"陈述，不要拿它当 substrate-level 论证的支撑。§4 整章的论调（"a guarantee no prior baseline carries"）需要相应降级。

### W10. 双路径执行（SQL ∪ streaming）与论文中心论点不在一条线上，占了 4 页

§5 用 ~3400 词 / ~4 页讲 GCPToSQL L1/L2/L3 tiers、`LazySetValue` vs `StreamSetValue`、N-hop joins、predicate pushdown、operator fusion、pre-flight cardinality check、Claims 5.1/5.2/5.3 semantic preservation。这是一套**完全独立的工程贡献**，与 "P1/P2/P3 是 substrate 必要性" 的中心论点几乎不相关。

读者会发现：
- §1 / §3 / §4 / §7 / §8 都围绕 substrate-requirements paradigm。
- §5 突然变成 "我们也实现了一个 query interpreter，下面是它的双路径架构"。

如果作者想强调 substrate paradigm 是 PL 贡献，§5 的体量与 framing 应该砍掉一半，把 GCPToSQL 详尽 tier 描述挪到 Appendix。如果作者想强调 dual-path interpreter 是 SE 贡献，那 substrate paradigm 部分就别占 50% 篇幅。**现在这样脚踩两条船是 TOSEM 审稿人最不喜欢的形态**：哪个声明都不彻底。

→ **Action**: 二选一。建议：保留 substrate framing 作为主线，§5 压缩到 ~1.5 页（只讲 dual-path 的 high-level 与 Claim 5.2 的 STREAMING_OVERFLOW 修复点），把 L1/L2/L3 详细规则、N-hop join 优化、predicate pushdown 全部挪进 Appendix。Semantic preservation claims 5.1 / 5.2 / 5.3 留 statement-only，proof sketch 移到 Appendix。

---

## 4. Minor Concerns (要修，但不挡决定)

- **M1. §1.5 latency 论据缺测量**。"18–24 ms per invocation × 50 tokens ≈ minute regime" 来源 §5.4 LLM bridge —— §5.4 自己没给这个测量；论文里没有 token-level vs member-access-level latency 实测的对比图。
- **M2. abstract 与 §1.2 contribution 表述里仍然出现 `O(L · log M)`，与 §4.4 矛盾**（已在 W2）。整理一遍 cross-reference audit，README 列了 2026-05-14 "cross-reference audit ✅"，但显然漏了 §4.4 后的修订。
- **M3. §2 motivating example 没有 unauth 的版本可以验证**。`assignedLaptop` / `returnDate` schema、ground truth (89, ¥750K)、attempt 1/2/3 trace 全都需要 README 里说的 "TODO-1 in meta/sync-notes.md: the trace above is the artifact that engineering must reproduce byte-for-byte from a real GCP run before the paper is submitted"。**没做到之前 §2.3 是构造出来的例子，不是实测 trace。**
- **M4. §4.7 self-confirmation bias 的 citation 是 `\cite{...}` 空 placeholder**（04-agent-loop.md L763）。
- **M5. CCS concepts 写了 5 条，TOSEM 一般 ≤ 3**。
- **M6. §6.5 Metrics 表里 EX@5 用 temp=0.7 但 §6.3 Models 没说默认 temp**；其他 baseline 是不是同样在 temp=0.7 下评？需要 pre-register。
- **M7. §6.8 retry-budget sweep 上 "expected elbow at k=3"** —— 又是先写结论再做实验。把 "expected" 全部改成假设性表述（"if the elbow is at k=3, ..."）。
- **M8. §7.6 substrate matrix 把 PICARD / Synchromesh / LMQL / Outlines 标 ✗ on P2**——但这几个工具根本不在同一个抽象层，P2（entity-dimension retention）对它们没意义。这种打分像稻草人。要么注明 "N/A by paradigm"，要么干脆不把它们放进同一张表。
- **M9. §7.2 Few-Shot Exemplar Dependence 表里 ChatKBQA 写 "Pre-curated; retrieval-augmented"，但 ChatKBQA 的 retrieval 是在 KB 上 entity binding，不是 exemplar retrieval**。这两件事别混。重读 \cite{luo2024chatkbqa} 校对。
- **M10. README 提到 "GCP 英文稿 arXiv 提交 2026-05-21 ⏳"**—— 离 8-23 投稿仅 3 个月，但 §6 数据 7-09 才出。两者撞车需要明确风险评估写进 venue-decision.md。
- **M11. 全文 "the three properties P1/P2/P3 is jointly necessary"** —— 复数主语单数动词，至少 5 处（§1.1 / §1.2 C1 / §3 整章 / §8 / abstract）。出版前必须修。
- **M12. §7.6 P3 latency bound (100 ms)** 是作者自己设定的——必须给出 Outline+GCP 当前 `can_chain` 实测延迟分布，否则这条规则可被 "你为什么不是 50ms / 200ms" 一锤砸碎。
- **M13. §5.5 "Frozen-response mode" 对 reproducibility 是亮点**——但要明确 frozen log 的版本 hash 与发布方式（是否包含在 OSS repo）。
- **M14. Phase A.0 200-entry LRU cap** 的选择需要敏感性分析（capping at 100 / 200 / 500 / unbounded），不能只说 "200 是 well-staffed ops team 能维护的量"。

---

## 5. Cross-Section Inconsistency Audit (作者必须自己跑一遍)

我在通读中标记的内部矛盾：

| 矛盾点 | 位置 A | 位置 B | 后果 |
|--------|--------|--------|------|
| Convergence bound | abstract / §1.2 / §4.5 / §8: `O(L · log M)` | §4.4: 已撤回，正确为 `O(L)` | desk-level red flag |
| TypeChat in baselines | §6.5.5: "we include TypeChat in the §6.4 baseline matrix" | §6.4 B1-B7: TypeChat 不在表里 | 评估矩阵不完整 |
| HALL 类目 in Ours | §4.4 Invariant 4.0: HALL = 0 by construction | §6.6.2 expected: "Any non-zero contribution to Ours's HALL" | 自相矛盾 |
| Phase E 是否影响 substrate guarantee | §4.7: "optional, not part of Invariant 4.0" | §4.7 内容: RETRY verdict → outer retry → 重选 chain | functionally 影响最终输出但说不影响 |
| Lemma 4.1 严格性 | §1.2 描述: "candidate set strictly shrinks after every successful repair round (Lemma 4.1)" §2.3.4 | §4.4: "We deliberately state the lemma as an *inclusion*, not as strict subset shrinkage" | §1.2 / §2.3.4 还写着 strictly |
| Trace 实测性 | §2.3 / §3.7: 展示具体 trace 数字 | meta/sync-notes.md TODO-1: trace 还没从真实 GCP run 复现 | §2 example 当前是 mock |
| Schema metadata 必要性 | §3.1 P1 "proper form" 包含 metadata | §6.5.5 v1 实验 §2.3 trace L143: "the hint did not appear on the LLM's first attempt (it was absent from the original baseline schema)" | 实验做的是没 hint 的版本，但 framing 假装 hint 是 substrate 一部分 |

这些必须在投稿前彻底 reconcile。让一位**没参与本文写作**的 lab 同事做一次 cross-reference audit，README 里 2026-05-14 那条 "cross-reference audit ✅" 显然不够。

---

## 6. Verifiability / Artefact

正面看：作者承诺了 reproducibility pack（包括 Outline runtime、GCP engine、Entitir、benchmarks、analysis notebooks、frozen API response logs）。`§5.4 LLM bridge 的 --replay-from-log` 是审稿友好的设计。

负面看：
- 截止当前 commit，§6.5.5 v1 的 JUnit tests (`ExperimentB1_GuidedClosure` / `ExperimentB2_BlockLevelInference`) 可见；§6.6 主矩阵的 60-cell × 3-seed 实验 harness 尚未跑。
- README 里 2026-08-23 投稿目标，距离 6-25 全矩阵 + 7-09 收敛引理只有大约 1 个月做 polish。**时间预算偏紧**。任何主矩阵跑出来的数据若与 §6.6 placeholder 的 "Expected pattern" 显著背离，paper 需要主体重写，1 个月不够。

---

## 7. Recommendation

按 TOSEM 五项打分（1-5，5 最好）我的预估：

| 维度 | 分数 | 理由 |
|------|------|------|
| **Originality** | **3.5** | Substrate-requirements framing 是有意思的重新定位；但所谓 first realisation 的强声明被 self-curated rubric + self-citation 削弱 |
| **Significance** | **3.0** | 问题确实重要；substrate paradigm 对社区有方法论价值；但 hallucination-free 标题与正文 scope 严重不符；contribution 净值偏低 |
| **Soundness** | **1.5** | Invariant 4.0 trivially true by definition；Corollary 4.2 全文不一致且被作者自我撤回；Lemma 4.1 严格性已被弱化；P1/P2/P3 必要性论证循环 |
| **Verifiability** | **2.0** | §6 主矩阵不存在；唯一实测是 10 题 + 20 段的 §6.5.5；核心 building block 依赖未发表 self-citation；Entitir-Anon 自产自销 |
| **Presentation** | **3.0** | 写作清晰、组织合理、related work 39 篇覆盖到位；但 cross-section 矛盾过多，cross-reference audit 实际未做到位 |

→ **Overall preliminary verdict**: **Reject (with strong encouragement to revise and resubmit)**.

如果非要给一个 major revision 的路径：

1. **必须的硬条件**：
   - Corollary 4.2 全文统一为 `O(L)`，contribution list 重写。
   - 完整 §6 main matrix 跑完并独立 sanity check。
   - 标题改为不 overclaim 的版本。
   - 三篇 companion paper（GCP / Outline / sharedexploration）至少在 arXiv 公开。
   - Invariant 4.0 要么降格软陈述，要么提供 mechanized proof / falsifiable test。

2. **建议的软条件**：
   - §6 headline 同时报告 substrate-only / deployment-stack 两列。
   - TypeChat / LMQL 至少 sample 实测，不接受纯 latency 论据回避。
   - §5 dual-path interpreter 压缩到 1.5 页。
   - §3 P1/P2/P3 必要性论证去循环化。

3. **如果作者愿意改 framing**：
   - 把 contribution 改为 "我们提出 present-before-emit paradigm，并提供一份可工作的参考实现，**实测在 NL2SQL 上比 X baselines 提升 Y%**"，把"substrate-level guarantee"作为 design property（不是 theorem）来谈，整个论文气压立刻好转。

按 README 投稿日历 2026-08-23 TOSEM，我个人觉得**不应该按这个节奏投**。把 §6 跑完、把 cross-references 修平、把 companion paper 上 arXiv 之后，2026 末或 2027 Q1 投会显著提升中稿概率。CCF-A 65-75% 的预期偏乐观——按当前 draft 状态我会估 30-40%。

---

## 8. Editor-Visible Summary (一段)

The paper proposes a paradigm-level reframing (present-before-emit) for LLM-driven ontology query generation and identifies three substrate properties (P1/P2/P3) it argues are necessary, with Outline + GCP + VirtualSet as the first realisation. The framing is conceptually attractive and the problem motivation is solid. However, the central correctness claim (Invariant 4.0) is tautological by construction, the convergence corollary is self-retracted in §4.4 while still advertised in abstract / §1.2 / §8 in its incorrect form, the empirical section is essentially a placeholder with `TODO` cells throughout the main matrix, the comparative substrate matrix uses self-defined acceptance criteria that are not measured against any other substrate, and key building blocks rely on unpublished companion papers. Title is overclaiming. Recommend **reject** in current form with detailed guidance for major revision and resubmission.

---

*End of review. Reviewer #2 out.*
