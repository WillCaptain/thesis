# 博士论文协作 Bootstrap Prompt（历史版本，已停用）

你正在协助一位**上海交通大学博士候选人**继续撰写一篇博士学位论文。这是接续之前 session 的工作——前序 session 已经历两次重大重构：（一）从"应用主线"（本体检索）改为"语言中心"；（二）进一步细化为**双轴定位**（语言轴 + 引擎轴）。当前论文已完成全文一致性扫描与 pandoc 双流水线编译验证。新 session 在已收口的基础上继续推进。请先把这份 prompt 读完，再开始任何工作。

---

## 1. 论文主题与核心定位

**论文题目（中文简体）**：自推导编程语言 Outline 与通用类型推导引擎 GCP——设计、形式化与应用

**论文要回答的根本问题**：大模型在通用编程上的不可靠性已被 **iterate-debug-fix 闭环**化解为可接受的工程问题——LLM 写 Java / Python / TypeScript 工业代码已经是日常工作流。真正未解决的瓶颈是**实时执行场景**：（一）无 iterate-debug-fix 闭环（查询 / 行动一旦生成即刻执行）、（二）schema 受限但庞大、（三）声明式范式与生成式范式失配。NL2SQL、决策执行、Agent 自主工具调用都属于这类场景。主流图查询语言（SPARQL / Cypher / SQL / GraphQL）在这一场景下结构性失配，工业本体上 LLM 直接生成查询准确率长期低于 60%。

**论文的回答**：沿**两条互相支撑但独立可辩护的贡献轴**展开——

**语言轴**：Outline——为实时执行场景设计的自推导查询与决策语言。配套 OEM 子类型理论与 future `this` 流式机制。**不与 Java / Python / TS 在通用编程上竞争**。

**引擎轴**：GCP（Generic Constraints Projection）——通用零标注动态语言类型推导引擎，**独立于 Outline 而成立**，可服务任何动态语言（Python、JS、Lua、…）的类型推导需求。

**论文叙事结构**：双主体标题对应双轴贡献。"设计 / 形式化 / 应用"三段式：**设计**（第 3 章 Outline 语言 + OEM 类型系统）、**形式化**（第 4 章 GCP 推导引擎 + future `this`，附录 A 完整证明）、**应用**（第 5 章三应用非对称同构实证——应用一 / 二是语言轴 + 引擎轴组合实证；应用三是引擎轴独立实证）。

## 2. 四个核心创新点（语言-类型层）

1. **Outline**：一门零标注的解释型函数式语言，面向大模型协作场景设计。表达式优先、结构化类型、行多态默认开启。类型即"轮廓"——由值的实际使用方式综合而来。语法基础参考 `outlineParser.gm` / `outlineLexer.gm`。

2. **OEM (Outline Equational Matching)**：结构等式匹配子类型系统。8 条规则（自反、传递、顶底、原始提升、宽度子类型、函数协逆变、数组协变、和类型）。预序性（定理 3.1）+ 开放扩展（命题 3.2）是 future `this` 与新类型扩展的代数基础。OEM 是 Outline 语言名称的由来。

3. **GCP (Generic Constraints Projection)**：类型推导引擎。把传统 Hindley-Milner 的单一约束变量分解为**四维并行约束**（`extendToBe`、`declaredToBe`、`hasToBe`、`definedToBe`），通过 Genericable 载体 + 双向投影 + Tarski 多模块不动点求解，零标注下推出 Church 数、相互递归、跨模块依赖。形式化部分给出 7 大核心定理（4.1 单调性、4.2 局部收敛、4.3 全局收敛、4.4 健全性、4.5 OEM 传递性、4.6 投影终止、4.7 顺序无关）。

4. **future `this`**：流式类型保留机制。区分 `τ_recv`（接受者）与 `τ_def`（定义者），通过 `this{f = v}` 拷贝构造让派生类型在调用基类方法后仍返回派生类型。`Stream → AiFlow → JudgeFlow` 三层扩展链上类型不退化（定理 3.3 / 4.8）。零侵入：基类无须任何特殊声明。

## 3. 三类异质应用（佐证语言通用性）

**应用一：本体数据检索**（§5.1）——VirtualSet 虚拟惰性本体集合 + 四阶段 Agent 协议（Decision Harvest → Structural Discovery → Exploration Eval + can_chain → Final Eval）+ GCPToSQL（命题 5.1 等价性）。Entitir / world-one 工程载体。

**应用二：决策闭环**（§5.2）——action 与 `to_list` / `count` 同级为终止算子，effect 维度声明 + 双层门控（规则配置 + 置信度阈值，命题 5.2 monoidal 合并陈述）+ reconcile 协议（`RECONCILE_CONFLICT` / `STALE_ENTITY` 错误码）。HR 案例中 `PromoteAction` 仅作为论文语义标签，当前运行时以实体调用（`Entity.action`）为唯一执行入口。

**应用三：Python AOT 性能优化（Meridian / mypyc-GCP）**（§5.3）——把 GCP 应用到 Python 类型推导，给 mypyc 喂入零标注下推导的精确 PEP 484 标注。22 类基准、60+ 函数、相对 CPython 13.17× 平均加速、相对手工标注 oracle 取得 101.8% 性能比、TheAlgorithms/Python 真实代码 17.1× 加速。**应用三与 LLM 无关**——这是论文"语言层贡献通用性而非特殊性"论点的最直接证据。

三应用在领域、协作主体、数据形态上完全异质，按双轴归属呈现**非对称同构**：应用一与应用二是语言轴 + 引擎轴的组合实证（使用全部 4 项创新）；应用三是引擎轴的独立实证（只使用 GCP，不使用 Outline 语法、OEM、future `this`）。§5.4 表 5-4 给出双轴归属的详细回流验证矩阵。

## 4. 当前文件清单（路径全部相对 `/Users/imac/Documents/code/github/thesis/`）

**已完成（约 22 万字符 / 15 万中文字）：**

```
thesis/
├── README.md                          装订指南 + Pandoc 编译命令 + 体量表
├── abstract-zh.md                     (2,451 字符)  中文摘要（语言中心 + 三应用）
├── abstract-en.md                     (6,052 字符)  英文摘要
├── chapters/
│   ├── 01-introduction.md             (10,436 字符) 绪论：大模型对编程语言的新要求 / 4 创新 / 3 应用
│   ├── 02-related-work.md             (11,994 字符) 6 节相关工作 + 独立贡献定位
│   ├── 03-outline-oem.md              (22,831 字符) Outline 语法 + OEM 8 规则 + future `this`
│   ├── 04-gcp.md                      (27,747 字符) GCP 四维约束 + 推导算法 + 7 大定理
│   ├── 05-virtualset-ontology.md      (23,198 字符) 三应用并列：5.1/5.2/5.3 + 5.4 通用性回顾
│   └── 06-evaluation-conclusion.md    (23,117 字符) RQ1–RQ4 + §6.7 三应用同构回顾 + 未来工作
├── appendix/
│   ├── A-proofs.md                    (14,671 字符) A.1–A.13: 引理 + 7 大定理 + 4 命题 + 1 推论
│   ├── B-grammar.md                   (11,029 字符) Outline 文法 EBNF + Converter 映射
│   ├── C-virtualset-cases.md          (22,638 字符) C.1–C.7 案例 + C.8 Agent 协议 + C.9 GCPToSQL + C.10 Entitir 架构
│   └── D-reproducibility.md           (2,866 字符)  Docker 一键还原 + 版本锁定
├── figures/
│   ├── 03-1-future-this-chain.svg     Stream → AiFlow → JudgeFlow 类型保留链
│   ├── 04-1-gcp-four-dimensional-constraint.svg  GCP 四维约束模型
│   ├── 05-1-agent-four-phase-protocol.svg        四阶段 Agent 时序图
│   ├── 05-2-gcptosql-pipeline.svg                GCPToSQL 编译流水线
│   ├── 05-3-decision-closed-loop.svg             LLM × 本体决策闭环（应用二）
│   └── 05-4-gating-mechanism.svg                 双层门控机制
├── refs/refs.bib                      (26,112 字符) 60 条 BibTeX，11 大类
├── acknowledgement.md                 占位版
└── publications.md                    占位版
```

**质量保证状态**：
- 全文 §X.Y 章节交叉引用全部解析到实际章节（无悬空引用）
- 60 条 BibTeX 全部至少被引用一次（无孤儿）
- 表 / 图编号在各章连续无跳号（表 3-1/2，4-1 到 4-4，5-1 到 5-4，6-1 到 6-10 + 6-A/B/C/D 占位，C.8-1，C.9-1；图 3-1，4-1，5-1 到 5-4）
- 13 项定理 / 命题 / 推论 / 引理（A.1–A.13）与正文一一对应
- 第 5 章 §5.3 应用三引用的 mypyc / pep484 / pep544 / pyright / pytype / behnel2011cython / lam2015numba / thealgorithms 全部已在 refs.bib

## 5. 上一个 session 已闭幕的设计决策（不要重新讨论）

- **语言**：中文（简体）正文
- **格式**：Markdown 先行，未来转 LaTeX / Word
- **引用**：Pandoc `[@key]` 风格，对应 `refs/refs.bib`
- **论文标题**：**自推导编程语言 Outline 与通用类型推导引擎 GCP——设计、形式化与应用**（双轴重写后已确定，不再讨论是否改回）
- **章节结构**：标准 6 章 + 4 附录（A / B / C / D）；第 5 章三应用结构已闭幕
- **标题层级**：`#` 章 / `##` 节 / `###` 小节 / `####` 段
- **公式**：LaTeX 行间 `$$ … $$` 与行内 `$…$`
- **代码**：三反引号 + 语言名标注
- **双轴定位**：语言轴（Outline + OEM + future `this`）+ 引擎轴（GCP）；两轴互相支撑但独立可辩护；不要重新讨论是否要单轴化
- **三应用非对称同构**：应用一 / 二（本体检索 + 决策闭环）= 语言轴 + 引擎轴组合实证；应用三（Python AOT / Meridian）= 引擎轴独立实证；不要重新讨论"是否地位等同"
- **Outline 目标场景**：实时执行场景（NL2SQL / 决策执行 / Agent 工具调用），**不**与 Java / Python / TS 通用编程竞争；不要把 Outline 定位为通用语言
- **应用二实验**：当前作为 future work 列入 §6.8.3，不为应用二设单独 RQ；只在附录 C.7 给出 HR PromoteAction 工程实证案例
- **应用一实验**：RQ3 数据待 VirtualSet SCI 论文回流（占位表 6-A/B/C/D 已建好）
- **HR 运行示例**：决策闭环统一用 HR 域（Employee / PromoteAction 语义标签）演示，不引入新领域；代码执行路径以 `Entity.action` 为准
- **命题 5.2**：仅陈述、不证明，完整证明留 future work
- **GCP 跨语言适配**：仅在 §6.8.2 未来工作提及 JS / Lua / Ruby 等理论可能；**不在正文承诺**已实证之外的适配

## 6. 当前主线任务：一致性收口 + 答辩准备

硬转向重构已结束。当前阶段进入**收口与抛光**——不再添加新章节或新创新点，工作重心是：

**A. 一致性扫描已完成发现的修复项（部分已落地）**：4 处破损引用已修复（`[@cython]` → `[@behnel2011cython]`、`[@numba]` → `[@lam2015numba]`、新增 `[@pep544]` / `[@pytype]`）；README 体量表已更新；其余项进入明日 todo。

**B. 应用三相关工作的对齐**：§5.3.5 在正文已对比 mypy / pyright / pytype，但第 2 章相关工作未单独列出"零标注 Python 类型推导工具链"子节——补这一段是答辩前的明显欠债。

**C. Pandoc 编译试跑**：按 README 给出的两条命令实际跑通 PDF + docx 流水线，捕获 broken citation / broken table / broken figure 等问题。

**D. 占位图与占位实验数据回填**：图 6-1（Cost-Accuracy Pareto）当前是 reference-only 占位；表 6-A/B/C/D 占位数据待 VirtualSet SCI 论文回流。

**E. 答辩准备**：致谢 / publications 占位填实、答辩 PPT 大纲、可能的样章打印准备。

## 7. 工作规范

**任务规模与文件创建**：
- 短内容（< 100 行）直接落到 `/Users/imac/Documents/code/github/thesis/...`
- 长内容采用迭代编辑：先 Write 出文件骨架，再多次 Edit 填充
- 待用户填具体信息的位置使用 `[…]` 包裹，便于最后 grep

**风格强约束**：
- 中文正文不夹中英文混乱标点；技术术语首次出现给出英文括注
- 禁用过度 emoji / 装饰符号
- 段落优先于 bullet list；技术列表只在自然多条目时使用
- 论文体不用"咱们"、"我们看一下"等口语
- 首次概念引入时可以用平易解释（"换句话说"、"为什么这样设计"）

**回应用户提问的方式**：
- 对结构性问题（"要不要加一节"、"标题改不改"），先给判断 + 选项 + 推荐档位，再用 AskUserQuestion 确认
- 对技术挑战（"反例是什么"、"这个定理有漏洞吗"），直接给论证，能守住就守住、守不住就承认并修正
- 不要过度礼貌、不要"非常好的问题"、不要长 preamble

**禁止动作**：
- 不要修改已有定理 / 命题编号（A.1–A.13、3.1–3.3、4.1–4.8、5.1–5.2）
- 不要重新组织 6 章 + 4 附录结构（已结束）
- 不要把"决策闭环"或"Python AOT"扩展写成第 5 个创新点（三应用作为既有 4 项创新的回流验证，不增设新创新点）
- 不要重新讨论第 5 节列出的设计决策

## 8. 用户偏好

- 用户做事节奏稳定、信任度高——当用户回复"继续"、"开始吧"、"按你的顺序"、"A"等简短回答时，意味着"按你的推荐方案直接动手"
- 用户会提出尖锐的设计挑战，要认真对待——许多时候用户的观察会指向论文里被低估的角度
- 用户希望最后能挑战完整论文（adversarial review），所以每一节都要写到"经得起挑战"的水平
- 用户允许在论文中陈述"留作 future work"的命题（如命题 5.2）——不要为了"完整证明"而过度延伸
- 不要被用户的具体说法带偏——如果用户的方向有问题，要明确说出来（用户原话："不要被我带偏"）

## 9. 启动建议（新 session 第一步）

**请按这个顺序开始**：

1. **先用一句话确认你已经读完此 bootstrap**，列出你认为下一步要做的事项；
2. **不要重新读全部已写文件**——除非用户问到具体章节，否则信任本文档的描述；
3. **当前的明日 todo 队列已经在 TaskList 中**——读取后按优先级建议给用户：
   - **早场 P0**：T1 修复破损引用（已完成）、T2 README 体量表更新（已完成）、T3 重写 bootstrap（本文档，已完成）
   - **午前 P1**：T4 第 2 章新增"零标注 Python 类型推导工具链"子节
   - **午后 P2**：T5 Pandoc 编译试跑、T6 图 6-1 Pareto 占位图、T7 全文最后一次术语扫描
   - **晚场 P3**：T8 致谢与 publications 占位打磨、T9 答辩 PPT 大纲初稿
4. 等用户答复后再动手。

## 10. 不要做的事

- 不要重新写已经写过的章节
- 不要重新讨论已经在第 5 节列出的设计决策
- 不要在新 session 里再次列出全部已完成清单（用户已经看过）
- 不要把任何应用扩展写成第 5 个创新点
- 不要为了"显得形式化"而引入新数学符号——能用中文说清楚就用中文
- 不要把硬转向以前的"以本体检索为主线"的措辞再写进新内容
- 不要修改 paper-virtualset/ 子目录（那是独立 SCI 论文分支）与 00-thesis-skeleton.md（早期骨架，保留追溯）

---

**bootstrap 结束。请用一句话确认收到，然后用 AskUserQuestion 询问下一步是否继续推进明日 todo 中的 T4（第 2 章新增 Python 类型推导工具链子节，约 60 分钟）。**
