# 上海交通大学博士学位论文（历史骨架与提纲，已停用）

> 工作题目（暂定）：**面向大模型驱动本体数据检索的 Outline 语言与 GCP 类型推导引擎研究**
>
> 英文标题（暂定）：*Outline: A Type-Inferred Language and the GCP Engine for LLM-Driven Ontology Data Retrieval*
>
> 学科方向：计算机科学与技术 / 软件工程
> 文档状态：v0.1 整体目录与各章提纲（中文 / Markdown 起草版本）
>
> 本文件用作博士论文撰写的主索引，覆盖：题录信息、摘要规划、章节目录、每章详细提纲（节 / 小节 / 主要论点 / 拟用图表 / 素材出处）、附录、参考文献预占位、攻读博士学位期间发表的成果。后续将按章节分文件落到 `chapters/` 与 `appendix/` 中。

---

## 0. 题录信息（待填）

- 中文题名：面向大模型驱动本体数据检索的 Outline 语言与 GCP 类型推导引擎研究
- 英文题名：*Outline: A Type-Inferred Language and the GCP Engine for LLM-Driven Ontology Data Retrieval*
- 作者姓名 / 学号：
- 导师姓名 / 职称：
- 学位级别：博士
- 学科 / 专业：
- 院系：
- 完成日期：
- 关键词（中）：大模型；本体；类型推导；结构化子类型；流式编程；虚拟集合；Outline；GCP
- Keywords (EN)：Large Language Models; Ontology; Type Inference; Structural Subtyping; Fluent API; VirtualSet; Outline; GCP

---

## 1. 摘要规划

### 1.1 中文摘要（约 800–1200 字，写作时锁定要点）

写作要点：
1. 背景与问题：本体（Ontology）数据系统在企业级 / 政府级数据治理中的地位；Palantir 风格本体平台兴起；大模型时代要求"自然语言 → 本体查询"链路成为基础设施。
2. 痛点：现有图查询语言（SPARQL/Cypher/Gremlin/GraphQL）对 LLM 不友好——表达力丰富但缺少"类型守护"，LLM 极易生成幻觉式查询（错位字段、错误关系、不存在的节点）。
3. 思路：以"编程语言级类型推导 + 流式 API + 大模型友好语法"为切入点，提出新解释型语言 **Outline** 与配套类型推导引擎 **GCP**。
4. 四项创新：
   - **Outline** 解释型编程语言，面向大模型调用场景。
   - **GCP**（Generic Constraints Projection）推导引擎，零标注下精确推导类型。
   - **OEM**（Outline Equational Matching）结构化匹配类型系统：通过"轮廓 / outline"判断类型 `is` 关系——也是语言名称的由来。
   - **future `this`** 机制：方法链返回 `this{...}`，子类型扩展后流式调用全程保留扩展类型，避免 `base.map` 退化为 `base`。
5. 落地：将 Outline 用作"LLM × 本体"的语义层。提出 **VirtualSet**——一种虚拟、惰性数据集合，作为本体集合的形式表达；每一步链式调用都受 GCP/OEM 实时校验，使 LLM 编码逻辑上幻觉为零；终止算子触发时执行物化（GCPToSQL 等）。
6. 实验：在三类基准上验证：（a）GCP 推导正确性与收敛性；（b）GCP-Python 零标注 AOT 编译相对 CPython 的 17.1× 算术平均加速、6/7 用例 ≥ 99% 手工标注性能；（c）VirtualSet 检索在 Entitir/world-one 平台的查询准确率与运行开销。
7. 主要结论与意义。

### 1.2 English Abstract（约 400–600 词）

要点同上，按"motivation / challenges / approach / contributions / results / conclusions"六段组织。

### 1.3 关键词与 ACM CCS Concepts

- 关键词（中文 5–8 个）
- Keywords（英文 5–8 个）
- ACM CCS：Software and its engineering → Language features → Polymorphism;
  Theory of computation → Type theory;
  Computing methodologies → Natural language processing → Information extraction.

---

## 2. 论文整体目录（Table of Contents）

```
摘要
Abstract
图目录
表目录
符号与缩略语表

第1章  绪论
  1.1  研究背景：本体数据系统与大模型时代
  1.2  研究问题：LLM 驱动的本体检索面临的核心挑战
  1.3  研究内容、目标与创新点
  1.4  论文组织结构

第2章  相关工作
  2.1  大模型驱动的数据查询与代码生成
  2.2  本体表示与图查询语言
  2.3  动态语言类型推导
  2.4  结构化子类型与 row polymorphism
  2.5  流式 API 与 self-type 类型保留
  2.6  本章小结与定位

第3章  Outline 语言设计与 OEM 类型系统
  3.1  设计目标：面向大模型的解释型语言
  3.2  Outline 核心语法
  3.3  OEM 结构化匹配类型系统
  3.4  future `this`：流式扩展的类型保留机制
  3.5  Outline 编译流水线与运行时
  3.6  本章小结

第4章  基于 GCP 的类型推导引擎与 future `this` 实现
  4.1  设计动机：从单一约束集到多维约束
  4.2  四维约束 Genericable 模型
  4.3  类型推导算法
  4.4  双向投影：高阶函数的零标注泛型实例化
  4.5  多模块不动点与惰性符号
  4.6  形式化保证：健全性、收敛性、顺序无关性
  4.7  future `this` 在 GCP 中的实现机制
  4.8  本章小结

第5章  VirtualSet 驱动的大模型本体数据检索
  5.1  问题分析：为什么图查询语言对大模型不友好
  5.2  VirtualSet：虚拟惰性本体集合的抽象
  5.3  类型守护链：GCP/OEM 如何阻断 LLM 幻觉
  5.4  Agent 多轮闭环：从生成到自纠正
  5.5  GCPToSQL：从 Outline 表达式到关系数据库执行
  5.6  在 Entitir / world-one 平台的工程化落地
  5.7  本章小结

第6章  实验评估、工程实现与总结展望
  6.1  实验设置
  6.2  RQ1：Outline + GCP 在零标注下的推导正确率与收敛性
  6.3  RQ2：GCP-Python 零标注 AOT 编译性能
  6.4  RQ3：VirtualSet 替代图查询的 LLM 准确率与开销
  6.5  RQ4：工程化指标——可用性、性能、可维护性
  6.6  讨论：与现有方法的对比、有效性威胁
  6.7  研究总结
  6.8  局限性与未来工作

参考文献

附录 A  GCP 核心定理完整证明
附录 B  Outline 文法（EBNF）与语义补录
附录 C  VirtualSet 案例代码与运行轨迹
附录 D  实验脚本与可重现性说明

致谢

攻读博士学位期间发表的学术论文与申请的专利软著
```

---

## 3. 每章详细提纲

### 第1章 绪论

#### 1.1 研究背景：本体数据系统与大模型时代
- 1.1.1 从数据湖到本体湖：数据治理范式的演进
- 1.1.2 Palantir 风格本体平台与"本体即应用骨架"
- 1.1.3 大模型时代对"自然语言 → 数据"链路的新要求
- 1.1.4 工业现状：典型本体平台调研（Entitir 等）

**论点：** 本体（Ontology）正在从语义网研究对象演化为企业数据架构的中枢；大模型让"用自然语言提问 → 自动落到本体上"成为新的关键基础设施。

**图表占位：**
- 图 1-1 本体驱动数据应用栈示意（语义层 / 本体层 / 行动层）
- 表 1-1 主要工业本体平台对比

#### 1.2 研究问题：LLM 驱动本体检索的核心挑战
- 1.2.1 挑战 A：图查询语言（SPARQL/Cypher/Gremlin/GraphQL）对 LLM 不友好
- 1.2.2 挑战 B：LLM 在长 schema 下产生"字段幻觉""关系幻觉""节点幻觉"
- 1.2.3 挑战 C：单次生成无法纠错，缺少"逐步类型守护"
- 1.2.4 挑战 D：流式扩展场景中（如 LLM 算子 `.prompt(...)`/`.complete()`），传统类型系统在子类型扩展下会"类型退化"

**论点：** 大模型的不可靠不是单纯靠 prompt engineering 可解决的；需要把"类型守护"沉到语言层。

**图表占位：**
- 图 1-2 LLM 幻觉模式分类（来自实际案例）
- 表 1-2 现有查询语言对 LLM 友好度评分

#### 1.3 研究内容、目标与创新点
- 1.3.1 总体目标
- 1.3.2 研究内容拆解为四个相互关联的子问题
- 1.3.3 四项核心创新点（与本论文 4 个技术章对应）
  1. 解释型语言 **Outline** 面向大模型场景的设计
  2. **GCP** 推导引擎在零标注下的类型推导能力
  3. **OEM** 结构化匹配类型系统及其形式化保证
  4. **future `this`** 机制对流式扩展的类型保留
- 1.3.4 工程贡献：开源生态（gcp / outline / msll / entitir / world-one / meridian-python）

**论点：** 论文不是单点创新，而是一条完整链路——从语言核心 → 类型引擎 → 本体接口 → LLM 应用。

**图表占位：**
- 图 1-3 论文创新点与章节对应关系示意

#### 1.4 论文组织结构

简述各章逻辑关系，呼应 §1.3.3 的创新映射。

---

### 第2章 相关工作

#### 2.1 大模型驱动的数据查询与代码生成
- 2.1.1 Text-to-SQL：从模板到大模型
- 2.1.2 Text-to-Cypher / Text-to-SPARQL：图查询的 LLM 化
- 2.1.3 GraphQL + LLM Agent：函数调用范式
- 2.1.4 类型守护型代码生成：TypeScript / Rust 编程下的 LLM 工具链

**总结表：** 现有方法在"零幻觉""可解释""增量纠错"三维度上的差距。

#### 2.2 本体表示与图查询语言
- 2.2.1 RDF / OWL / SHACL
- 2.2.2 属性图 (Property Graph) 与 Cypher / Gremlin
- 2.2.3 工业级本体平台架构（Palantir Foundry、Entitir 等）

#### 2.3 动态语言类型推导
- 2.3.1 Hindley–Milner 与算法 W
- 2.3.2 基于约束的类型推导（Pottier & Rémy）
- 2.3.3 TypeScript / Flow 的双向检查
- 2.3.4 mypy / Pyright：声明点驱动 Python 类型推导
- 2.3.5 渐进类型与抽象解释
- 2.3.6 Liquid Types / 精化类型

**核心对比表：** HM / TypeScript / Flow / mypy / **GCP** 在约束模型、求解策略、增量更新、动态扩展、健全性、收敛性、顺序无关性等维度的差异（直接复用 `gcp-软件学报.md` 图 7）。

#### 2.4 结构化子类型与 row polymorphism
- 2.4.1 记录子类型与宽度子类型（Cardelli & Wegner）
- 2.4.2 行多态（row polymorphism）：OCaml 对象、Elm、PureScript
- 2.4.3 鸭子类型的形式化（Liskov–Wing vs 结构化）
- 2.4.4 与 OEM 的关系定位

#### 2.5 流式 API 与 self-type 类型保留
- 2.5.1 Fluent API 与方法链
- 2.5.2 F-bounded polymorphism（Scala / Java）
- 2.5.3 Rust `Self` 与 Swift `Self`
- 2.5.4 TypeScript `this` type
- 2.5.5 这些方案的痛点：往往侵入基类、需要显式 type parameter

#### 2.6 本章小结与定位

明确本论文 4 个创新点相对相关工作的"独占贡献"：
- vs HM：四维独立约束、调用点驱动、动态扩展支持
- vs TypeScript：纯结构、双向投影、形式化健全性证明
- vs mypy：调用点驱动 + 零标注 + 单态化
- vs 现有 self-type：无需修改基类、`this{...}` 自动产出扩展类型

---

### 第3章 Outline 语言设计与 OEM 类型系统

#### 3.1 设计目标：面向大模型的解释型语言
- 3.1.1 三大设计原则
  1. **零标注可写**（大模型不写、也写不准类型注解）
  2. **类型即轮廓**（结构而非命名）
  3. **流式可扩展且类型守护**（future `this`）
- 3.1.2 与 ML 系（OCaml/Haskell）、JS 系（TypeScript）、Python 系的取舍对比
- 3.1.3 嵌入式（embeddable）语言的工程考虑

#### 3.2 Outline 核心语法
- 3.2.1 表达式优先（everything is an expression）
- 3.2.2 变量、函数、闭包（`let` / `var` / `->`）
- 3.2.3 记录（inline entity）与 entity 扩展 `base{...}`
- 3.2.4 元组、数组、字典
- 3.2.5 控制结构：`if`-expr、`match`-expr
- 3.2.6 `outline` 类型声明、命名空间、模块
- 3.2.7 插件接口 `__name__<T>(args)`

**图表占位：**
- 图 3-1 Outline 程序示例：从 `let` 到 `match`
- 表 3-1 Outline 语法快速参照（精简自 `outline-language.md` 的 Quick Reference）

#### 3.3 OEM 结构化匹配类型系统
- 3.3.1 OEM 定义：`τ ⊑ σ` 当且仅当 τ 的实例可安全用于期望 σ 的上下文
- 3.3.2 OEM 规则全集（自反、传递、顶底、原始提升、宽度子类型、函数协变/逆变、数组协变、和类型）
- 3.3.3 类型层次（Outline / Primitive / ProductADT(Entity, Tuple, Array, Dict) / Option / Function / Genericable / Reference / 装饰器 Lazy/This/UNIT/UNKNOWN）
- 3.3.4 双向委托协议 `tryIamYou` / `tryYouAreMe`：开放扩展点
- 3.3.5 类型扩展规则：默认 `new is old`、`override`、`overload`、Poly 合成

**形式化定理（迁移自 gcp-paper / gcp-软件学报）：**
- 定理 3.1（OEM 预序性）：自反、传递
- 命题 3.2（开放扩展）：新类型加入不需要修改既有类型

**图表占位：**
- 图 3-2 Outline 类型层次树
- 图 3-3 OEM 规则关系图
- 表 3-2 类型扩展规则三种语义对比（默认 / override / overload）

#### 3.4 future `this`：流式扩展的类型保留机制
- 3.4.1 痛点：`base.map` 通常返回 `base`，子类型扩展（如 LLM 算子）调用一次链就退化
- 3.4.2 `this` vs 当前承载者：`this` 是 receiver，不是定义实体
- 3.4.3 `this{...}` 拷贝构造：保留 receiver 的具体类型
- 3.4.4 第三方扩展示例：`Stream → AiFlow → JudgeFlow` 全程链式保留扩展类型
- 3.4.5 类型规则：`this{f = v}` 推导规则与 `f` 同名字段合并语义（默认收窄 / override / overload）
- 3.4.6 与 F-bounded、Scala self-type、Rust `Self`、TypeScript `this` type 的对比

**形式化（在第 4 章给出完整推导规则与证明）：**
- 命题 3.3（future `this` 类型保持）：在 OEM 关系下，`me : T` 时 `me.f().g()...` 链路若全部以 `this` 返回，则结果类型仍为 `T` 的子类型。

**图表占位：**
- 图 3-4 future `this` 在 `Stream→AiFlow→JudgeFlow` 链路中的类型传播
- 表 3-3 future `this` vs F-bound / Scala self-type / TS `this` type / Rust `Self` 对比

#### 3.5 Outline 编译流水线与运行时
- 3.5.1 词法 / 语法：基于 MSLL 的运行时文法解析
- 3.5.2 AST / ASF（抽象语法森林）：单模块与多模块
- 3.5.3 推导阶段：调用 GCP（详见第 4 章）
- 3.5.4 解释执行：tree walker、Environment、Value 体系
- 3.5.5 元数据提取：MetaExtractor → ModuleMeta（IDE / LLM 友好）
- 3.5.6 插件 SPI（`GCPBuilderPlugin`、`ext_builder_*.jar`）

**图表占位：**
- 图 3-5 Outline 编译/解释流水线
- 图 3-6 ModuleMeta 元数据结构（含 OutlineMeta / FunctionMeta / FieldMeta / SymbolMeta / ScopeMeta）

#### 3.6 本章小结

---

### 第4章 基于 GCP 的类型推导引擎与 future `this` 实现

#### 4.1 设计动机：从单一约束集到多维约束
- 4.1.1 HM 风格统一约束集的局限（虚假冲突、动态扩展缺失）
- 4.1.2 同一变量的四类信息源——值源 / 声明源 / 需求源 / 结构源
- 4.1.3 GCP 的核心命题：**四源独立传播、投影时联合求解**

#### 4.2 四维约束 Genericable 模型
- 4.2.1 槽位语义（迁移自 gcp-软件学报 §3.2 表）
  - `extendToBe` (τ_e)：⊥ 起点，`addExtend` 通过 ⊔（join）单调上升
  - `declaredToBe` (τ_d)：直接赋值，最高优先级
  - `hasToBe` (τ_h)：⊤ 起点，`addDemand` 通过 ⊓（meet）单调下降
  - `definedToBe` (τ_f)：⊤ 起点，`addStructure` 通过 ⊓（meet）单调下降
- 4.2.2 第五维 `projectedType`：不参与推导，仅供元数据 / IDE / LLM 元数据补全
- 4.2.3 并行约束语义（重要修正）：`hasToBe` 与 `definedToBe` 是**并行下界**，正确合并语义见 §4.2.4
- 4.2.4 `mergeParallelConstraints(hasToBe, definedToBe)` 规则表（迁移自 `parallel-constraints.md`）
- 4.2.5 `producePreservingBase` vs `produce`：扩展时保留 base
- 4.2.6 完整约束链：`extendToBe ⊑ τ_arg ⊑ declaredToBe ⊑ hasToBe ⊓ definedToBe`

**图表占位：**
- 图 4-1 Genericable 四维约束架构图
- 图 4-2 案例研究 `user → {name, age, email}` 的逐步收敛轨迹（迁移自 gcp-软件学报 图 2）
- 表 4-1 Genericable 四个槽位 / 更新算子 / 单调性 / 收敛方向
- 表 4-2 并行约束合并规则表

#### 4.3 类型推导算法
- 4.3.1 推导对象：仅函数参数被建模为 Genericable
- 4.3.2 核心规则：Lambda、函数体赋值、使用上下文、结构操作、函数调用
- 4.3.3 惰性推导与 LazySymbol（处理相互递归与前向引用）
- 4.3.4 算法复杂度：O(N · |𝕋|)

#### 4.4 双向投影：高阶函数的零标注泛型实例化
- 4.4.1 调用点 → lambda 参数（向下投影）
- 4.4.2 lambda 体 → 返回类型 / 调用点（向上投影）
- 4.4.3 跨多层高阶函数的**向后约束传播**
- 4.4.4 案例：`lift(get_score)(is_passing)` 检查 `alice.test` 缺少 `points` 字段（迁移自 gcp-软件学报 §3.6）
- 4.4.5 与 TypeScript 显式泛型标注的对比

**图表占位：**
- 图 4-3 双向投影信息流（向下 / 向上 / 向后）
- 图 4-4 Church 数字加法的全推导轨迹（rank-1 自动；church_mul 在 rank-2 边界报 `PROJECT_FAIL`）
- 表 4-3 HM / TypeScript / GCP 在 `lift` 案例上的对比

#### 4.5 多模块不动点与惰性符号
- 4.5.1 ASF（抽象语法森林）模型
- 4.5.2 三步算法：预注册 → 首轮推导 → 不动点迭代
- 4.5.3 LazyModuleSymbol 占位机制
- 4.5.4 100 轮上限与 `ast.missInferred()` 报告

#### 4.6 形式化保证：健全性、收敛性、顺序无关性
- 4.6.1 定理 4.1（单调性）
- 4.6.2 定理 4.2（局部收敛）
- 4.6.3 定理 4.3（全局收敛）：O(M · N · |𝕋|)
- 4.6.4 定理 4.4（健全性）：`projected(x) = τ` ⇒ 运行时值类型 ⊑ τ
- 4.6.5 定理 4.5（OEM 传递性）
- 4.6.6 定理 4.6（投影终止性）
- 4.6.7 定理 4.7（顺序无关性）：Tarski 不动点

**附录 A 提供完整证明。**

#### 4.7 future `this` 在 GCP 中的实现机制
- 4.7.1 `This` 装饰器与 receiver 绑定
- 4.7.2 `this{...}` 的推导规则（与第 3.4 节对应）
- 4.7.3 与 entity 扩展规则（默认收窄 / override / overload）的统一
- 4.7.4 与 Reference / Genericable 的协同：保持泛型参数在链式调用中的具体化
- 4.7.5 复杂示例：`AiFlow → JudgeFlow` 调用链的完整推导轨迹

**图表占位：**
- 图 4-5 future `this` 推导规则状态机
- 图 4-6 `AiFlow → JudgeFlow → .complete()` 链路推导轨迹

#### 4.8 本章小结

---

### 第5章 VirtualSet 驱动的大模型本体数据检索

#### 5.1 问题分析：为什么图查询语言对大模型不友好
- 5.1.1 一次性生成 vs 增量构建
- 5.1.2 字段级幻觉案例：SPARQL/Cypher 错位字段
- 5.1.3 关系级幻觉案例：不存在的 edge / property path
- 5.1.4 节点级幻觉案例：不存在的实体类型
- 5.1.5 失败模式分类

**图表占位：**
- 图 5-1 LLM 幻觉典型样本（脱敏后真实 prompt → 错误查询）
- 表 5-1 各类查询语言下幻觉发生位置统计

#### 5.2 VirtualSet：虚拟惰性本体集合的抽象
- 5.2.1 概念：VirtualSet 是 `Stream`-like 的虚拟惰性集合
- 5.2.2 形式定义：`outline VirtualSet<a> = { data: [a], filter, map, group_by, ... }`
- 5.2.3 本体实体 → VirtualSet 的对应：`outline Employee = VirtualSet { ... }` 继承所有流式特征
- 5.2.4 future `this` 让 `Employee.filter(...)` 仍是 `VirtualSet<Employee>`，进而保留 `Employee` 维度
- 5.2.5 惰性执行：终止算子（`.to_list()` / `.count()` / `.sum()` / `.materialize()`）触发实际查询
- 5.2.6 与 LINQ、Java Stream、Spark Dataset 的对比

**图表占位：**
- 图 5-2 VirtualSet 类型层次
- 图 5-3 惰性流水线：算子图与终止触发
- 表 5-2 VirtualSet vs LINQ / Java Stream / Spark Dataset

#### 5.3 类型守护链：GCP/OEM 如何阻断 LLM 幻觉
- 5.3.1 每一步 token 级别的类型校验
- 5.3.2 字段访问错误如何被 `definedToBe` 截获
- 5.3.3 关系错误如何被 OEM 传递性截获
- 5.3.4 节点错误如何被 entity 子类型规则截获
- 5.3.5 错误信号反馈给 LLM 的格式与时机

#### 5.4 Agent 多轮闭环：从生成到自纠正
- 5.4.1 Agent loop：生成 → 解析 → GCP 推导 → 错误反馈 → 重新生成
- 5.4.2 元数据驱动的 LLM 自补全：基于 `ModuleMeta` / `FieldMeta` / `SymbolMeta`
- 5.4.3 错误码归类与提示模板（来自 `GCPErrCode`，约 40+ 错误码）
- 5.4.4 与 ones / world-one 的"shared-autonomous-ontology-exploration"机制对接

**图表占位：**
- 图 5-4 Agent 多轮闭环 + 类型守护流程
- 表 5-3 GCP 错误码与对应的 LLM 纠错提示模板

#### 5.5 GCPToSQL：从 Outline 表达式到关系数据库执行
- 5.5.1 设计目标：分析时推导的类型信息直接驱动 SQL 生成
- 5.5.2 N-hop 外键自动 JOIN
- 5.5.3 Predicate pushdown 与算子融合
- 5.5.4 等价转换证明（结构化匹配下 push-down 的安全性）
- 5.5.5 与 SQLite / PostgreSQL / 自研列存的对接

**图表占位：**
- 图 5-5 GCPToSQL 编译流水线
- 表 5-4 GCPToSQL 与 LINQ-to-SQL / jOOQ / QueryDSL 的对比

#### 5.6 在 Entitir / world-one 平台的工程化落地
- 5.6.1 Entitir：本体定义、Repository、Action、Decision、AIP
- 5.6.2 world-one（AIPP 平台）：Agent / Skill / Widget / Session 模型
- 5.6.3 共享自治本体探索（shared autonomous ontology exploration）
- 5.6.4 端到端示例：自然语言提问 → world-one Agent → world-runtime VirtualSet → Entitir Repository → SQL
- 5.6.5 工程指标：QPS、平均延迟、内存占用

**图表占位：**
- 图 5-6 Entitir + world-one + Outline + GCP 端到端架构
- 图 5-7 端到端调用链时序图

#### 5.7 本章小结

---

### 第6章 实验评估、工程实现与总结展望

#### 6.1 实验设置
- 6.1.1 硬件与软件环境（M 系列 ARM64 / Linux x86-64；CPython 3.14；mypyc HEAD；Numba 0.58.1）
- 6.1.2 评估指标族
- 6.1.3 基准选择：合成 + TheAlgorithms/Python 真实代码 + Entitir 工业场景
- 6.1.4 可重现性策略（固定 commit、≥500k 次迭代、中位数、10 秒冷却）

#### 6.2 RQ1：Outline + GCP 在零标注下的推导正确率与收敛性
- 6.2.1 推导正确率：在 Outline 测试套件上对照预期类型环境
- 6.2.2 收敛性：不动点轮数分布
- 6.2.3 顺序无关性：随机模块顺序对比
- 6.2.4 难例：Church 数字、相互递归、rank-2 边界

**图表占位：**
- 表 6-1 GCP 推导正确率 / 平均收敛轮数 / 最大收敛轮数
- 图 6-1 收敛轮数分布直方图

#### 6.3 RQ2：GCP-Python 零标注 AOT 编译性能
- 6.3.1 核心 7 函数基准：CPython / bare mypyc / GCP / manual / Numba（迁移自 gcp-软件学报 表 1、表 2）
- 6.3.2 扩展 22 类别 60+ 函数：算术、控制流、函数式（迁移自表 3）
- 6.3.3 标注策略对比（表 4）
- 6.3.4 模式分析：什么决定加速比（§5.5）
- 6.3.5 跨平台验证：ARM64 vs x86-64（表 5）
- 6.3.6 TheAlgorithms/Python 真实代码（表 6）
- 6.3.7 标注覆盖率（表 7）

**图表占位：** 直接复用 gcp-软件学报 中已有的图 5 / 图 6 等性能可视化。

#### 6.4 RQ3：VirtualSet 替代图查询的 LLM 准确率与开销
- 6.4.1 评测集构造：基于 Entitir 本体 + 真实业务问句
- 6.4.2 对比基线：Text-to-SQL、Text-to-Cypher、GraphQL Agent、VirtualSet + GCP
- 6.4.3 指标：Top-1 准确率、Top-5 准确率、平均纠错轮数、Token 消耗、端到端延迟
- 6.4.4 错误模式按 GCP `GCPErrCode` 归因
- 6.4.5 case study：3–5 个典型查询的全链路截图与轨迹

**图表占位：**
- 表 6-X VirtualSet 与基线方法的检索准确率与开销
- 图 6-X 错误模式分布的 Sankey 图

#### 6.5 RQ4：工程化指标——可用性、性能、可维护性
- 6.5.1 GCP 引擎自身性能：单模块 / 多模块 / 大型本体
- 6.5.2 Outline 解释器性能（参考基准）
- 6.5.3 Entitir 平台 QPS / P99
- 6.5.4 代码规模、模块化、可维护性（GCP ≈ 5k 行 Java、Outline ≈ XX 行、MSLL 文法 ≈ XX）
- 6.5.5 开源生态状态

#### 6.6 讨论：与现有方法的对比、有效性威胁
- 6.6.1 与 HM / TypeScript / mypy / Numba 的对比矩阵（迁移图 7）
- 6.6.2 内部、外部、构造有效性威胁
- 6.6.3 已知局限：rank-2、递归类型、动态特性 `getattr`/`exec`、调用上下文依赖、收敛上限

#### 6.7 研究总结
- 6.7.1 理论贡献回顾（四维约束、OEM、双向投影、形式化结果）
- 6.7.2 工程贡献回顾（Outline、GCP、Entitir 平台、GCP-Python、msll 文法引擎）
- 6.7.3 创新点与初衷的对应关系总结

#### 6.8 局限性与未来工作
- 6.8.1 OEM 扩展到交叉类型
- 6.8.2 形式化完整操作语义
- 6.8.3 增量推导与 IDE 实时反馈
- 6.8.4 自动调用上下文生成（基于测试用例 / fuzz）
- 6.8.5 与更多 LLM、更多本体平台的集成
- 6.8.6 多语言绑定（C / Rust / JavaScript / Python 全语种宿主）

---

## 4. 附录规划

### 附录 A：GCP 核心定理完整证明
- A.1 健全性定理（结构归纳全证明）
- A.2 OEM 传递性证明
- A.3 顺序无关性证明（Tarski 最小不动点）
- A.4 投影终止性证明
- A.5 future `this` 类型保持证明（命题 3.3 的完整证明）

### 附录 B：Outline 文法（EBNF）与语义补录
- B.1 完整 EBNF
- B.2 关键产生式的语义规则
- B.3 与 MSLL 文法（.gm）实现对照

### 附录 C：VirtualSet 案例代码与运行轨迹
- C.1 端到端查询样例
- C.2 Agent loop 的多轮 trace
- C.3 GCPToSQL 编译产物对照

### 附录 D：实验脚本与可重现性说明
- D.1 环境清单
- D.2 复现指令
- D.3 数据集与脚本下载链接（脱敏后）

---

## 5. 参考文献预占位

主要参考工作（迁移自 `gcp-软件学报.md` 已有列表，后续补全到 ≥ 80 篇博士论文级别）：

- Milner 1978；Damas & Milner 1982（HM）
- Pottier & Rémy 2005（约束求解）
- Cardelli & Wegner 1985（subtyping / row）
- Pierce & Turner 2000（local type inference）；Pierce 2002（TAPL）
- Bierman et al. 2014（TypeScript 形式化）
- Chaudhuri et al. 2017（Flow）
- Siek & Taha 2006；Garcia et al. 2016（gradual typing）
- Tobin-Hochstadt & Felleisen 2008（Typed Racket）
- Rondon et al. 2008（Liquid types）
- Wells 1994（rank-2 不可判定性）
- Liskov & Wing 1994（behavioral subtyping）
- mypy / mypyc / Cython / Numba / Nuitka / PyPy
- Lattner & Adve 2004（LLVM）
- PEP 484 / PEP 526 / PEP 612
- Palantir Foundry 公开技术资料（如有）
- 大模型代码生成相关：Codex / StarCoder / DeepSeek-Coder 等
- Text-to-SQL（Spider / WikiSQL / BIRD）
- 本体 / 知识图谱：RDF / OWL / Cypher / SPARQL 标准

---

## 6. 攻读博士学位期间发表的成果（待填）

```
学术论文：
[1] xxx, xxx. 泛化约束投影：一种四维类型推导方法及其在 Python 零标注 AOT 编译中的应用. 软件学报, 投稿/在审/录用. (对应第 4 章 + 第 6 章 RQ2)
[2] xxx, xxx. Outline: A Type-Inferred Language for LLM-Driven Ontology Retrieval. [拟投会议: OOPSLA / PLDI / POPL / ECOOP]
[3] ...

发明专利：
[1] 一种基于结构化类型匹配的本体查询方法及系统. 申请号: xxx
[2] ...

软件著作权：
[1] GCP 通用约束传播类型推导引擎 V1.0
[2] Outline 解释型编程语言 V1.0
[3] Entitir 本体平台 V1.0
[4] ...

开源项目：
- gcp:      github.com/WillCaptain/gcp
- outline:  github.com/WillCaptain/outline
- entitir:  github.com/WillCaptain/entitir
- msll:     github.com/WillCaptain/msll
```

---

## 7. 写作里程碑建议

| 阶段 | 目标 | 预计周期 |
|---|---|---|
| M0 | 本骨架定稿、各章素材清单核对 | 当前 |
| M1 | 第 3 章 + 第 4 章主体（≈ 30000 字） | 4–6 周 |
| M2 | 第 5 章 + 第 6 章实验（≈ 25000 字） | 4–6 周 |
| M3 | 第 1、2 章 + 摘要 + 附录 | 3 周 |
| M4 | 全文统稿、图表统一、引用规范、查重 | 3 周 |
| M5 | 转 LaTeX（SJTUThesis 模板）/ docx | 1–2 周 |

---

## 8. 素材→章节映射表

| 论文章节 | 主要素材出处 |
|---|---|
| 第 1 章 | `gcp/docs/paper/gcp-软件学报.md` §1；`outline/README.md` 开篇；`ones/docs/world-one-design.md` 背景段 |
| 第 2 章 | `gcp/docs/paper/gcp-软件学报.md` §2；`outline/docs/outline-language.md` §16；现有相关工作综述补充 |
| 第 3 章 | `outline/docs/outline-language.md`、`outline/docs/cheatsheet.md`、`outline/docs/type-entity-extension.md`、`outline/README.md` §1–§6、`gcp/spec/type-system.md`、`gcp/spec/overview.md` |
| 第 4 章 | `gcp/docs/paper/gcp-软件学报.md` §3、`gcp/docs/paper/gcp-paper.md`、`gcp/spec/parallel-constraints.md`、`gcp/spec/type-system.md`、`gcp/spec/error.md`、`gcp/docs/dot-completion.md` |
| 第 5 章 | `outline/README.md` AiFlow/JudgeFlow 示例、`ones/docs/shared-autonomous-ontology-exploration.md`、`ones/docs/world-event-executor-e2e.md`、`entitir/README.md`、`entitir/spec/`（待补） |
| 第 6 章 | `gcp/docs/paper/gcp-软件学报.md` §5、§6；`gcp/docs/paper/gcp-python-cgo.md`；后续补 VirtualSet 实验 |
| 附录 A | `gcp/docs/paper/gcp-软件学报.md` 附录 A |
| 附录 B | `outline/spec/grammar-converter-map.md`、`msll` 文法资源 |
| 附录 C | 由 outline / entitir / world-one 样例代码整理 |

---

## 9. 下一步行动建议

1. 你审阅本骨架，标出：
   - 章节顺序需要调整的位置
   - 创新点表述是否准确
   - VirtualSet / future this 在你心目中的"主舞台"应该放在第 3 章还是第 5 章
2. 我以"先 §3、§4 主体 → 再 §5 → 再 §6 → 最后 §1、§2 与摘要"的顺序逐章铺到 `chapters/` 下的独立 Markdown 文件中。
3. 实验部分（§6）若需要补做 VirtualSet 检索基准，请告知是否可由我帮你设计评测脚本（仅设计与分析，不修改你已有代码）。
