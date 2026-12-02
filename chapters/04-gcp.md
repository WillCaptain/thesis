# 第 4 章 GCP：Outline 的类型与约束基础

> **版本基线：** 本章以 arXiv:2607.19693v4（2026-08-17）为理论权威来源 [@zhang2026gcp]。本章只重组博士论文所需内容；定义、定理编号、前提和结论均以该版本为准。GCP v4 作为已发表理论基础（`Published`）引用，博士论文的新增贡献不在于重新申报 OEM/投影推导算法，而在于后续章节将其拓展至混合向量本体查询、算子级授权与世界演化治理；核心定理纸笔证明骨架见附录 A。

## 4.1 本章角色与范围

第 3 章定义了可执行本体世界的统一语义对象。要使 VirtualSet 查询、关系导航和授权义务可静态分析，语言必须在无人工标注或少标注条件下恢复表达式类型，并在流式链中保持具体本体 receiver。GCP（Generic Constraints Projection）为此提供类型与约束基础。

GCP 是已经发表的独立研究成果，而不是本博士论文重新申报的主题 [@zhang2026gcp]。本章的作用有三点：

1. 给出后续 schema、query 和 authorization 章节共同依赖的类型判定；
2. 明确 GCP 的成功状态、只读、rank-1、有限边界和载体语义前提；
3. 说明 GCP 能保证结构与类型合法性，但不自动保证授权、业务正确性、查询后端等价或 action 安全。

GCP 的理论分为三层：OEM 结构兼容关系、四维 Genericable 约束与投影、receiver-preserving `this` 扩展。其经典安全结论另在不可变核心语言 Outline$_0$ 上陈述。

## 4.2 Outline 类型空间与 OEM

### 4.2.1 类型语法

GCP 的主要形式化载体是 Outline。类型集合 $\mathbb{T}$ 包括：

$$
\begin{aligned}
\tau ::= {}& ANY \mid NOTHING \mid prim \\
          &\mid Entity(n,[m_i:\tau_i])
           \mid Tuple([f_i:\tau_i]) \\
          &\mid Array(\tau) \mid Dict(\tau_k,\tau_v)
           \mid Option(\tau_1,\ldots,\tau_n) \\
          &\mid \tau_1\rightarrow\tau_2 \mid G[C].
\end{aligned}
$$

`ANY` 与 `NOTHING` 分别充当相关片段中的顶和底。工程实现还对结构路径深度、Option/Union 宽度、generic 实例化深度和单态特化数量设置有限边界。后续收敛和完备性结论依赖这些边界，不适用于无限类型构造。

### 4.2.2 OEM 结构预序

> **定义 4.1（Outline Equational Matching，OEM）**　OEM 定义类型空间上的结构兼容关系 $\preceq$，其八类规则覆盖自反与传递、顶底元、基本类型提升、只读记录宽度子类型、函数参数逆变与返回协变、数组协变及和类型。

对只读记录，若 $\tau \preceq \sigma$，则 $\tau$ 至少包含 $\sigma$ 所需全部字段且公共字段递归满足 $\preceq$。函数子类型规则为：

$$
\frac{\sigma_1\preceq\tau_1 \qquad \tau_2\preceq\sigma_2}
     {\tau_1\rightarrow\tau_2\preceq
      \sigma_1\rightarrow\sigma_2}.
$$

OEM 通过 `tryIamYou` / `tryYouAreMe` 双向委托协议支持开放类型扩展（如原生 `Vector` 与 `VirtualSet`），满足两项基础性质 [@zhang2026gcp]：

- **定理 3.1（预序性）**：OEM 在适用类型空间上构成自反且传递的预序（无需假设全局完备格）；
- **命题 3.2（保守扩展性）**：新类型种类的委托接入不改变既有类型子空间上的 $\preceq$ 判定。

### 4.2.3 部分 join、meet 与规范化

v4 只在 OEM 兼容的片段上定义 $\tau\sqcup\sigma$ 与 $\tau\sqcap\sigma$。若共同构造子片段中存在适用的最小上界或最大下界，则相应运算有定义；不兼容时，推导进入 `ERROR`，而不是假设全局完备格或任意制造一个结果。

定义 OEM 等价：

$$
\tau\simeq\sigma \iff
(\tau\preceq\sigma)\land(\sigma\preceq\tau).
$$

固定的确定性规范化函数 $norm:\mathbb{T}\rightarrow\mathbb{T}$ 从每个等价类选择一个代表。投影的确定性依赖 $norm$，不能只由预序关系推出。

## 4.3 四维 Genericable 模型

![GCP 四维约束模型](../figures/04-1-gcp-four-dimensional-constraint.svg){#fig:gcp-four-dimensional width=92%}

图 4-1 概括了值覆盖、声明、上下文需求与结构操作四类证据的分离。图中的方向用于帮助理解信息流；严格的信息序、更新规则和成功状态边界以下文定义为准。

### 4.3.1 四类证据

一个函数参数同时可能受到四类含义不同的证据约束：

- **值覆盖**：定义体内有哪些值流入该位置；
- **程序员声明**：显式类型声明形成的边界；
- **上下文需求**：该值被赋给或传入何种期待类型的位置；
- **结构操作**：程序对该值访问了哪些字段或运算。

把四类证据统一为一个等式约束会丢失方向与来源。GCP 的核心选择是让它们在定义期模板中分别单调更新，只在调用期投影时组合。

### 4.3.2 定义期四维约束模板

> **定义 4.2（四维 Genericable 约束槽）**　对高阶参数 $x$，其定义期约束模板为四元组
>
> $$
> C(x)=\langle\tau_e,\tau_d,\tau_h,\tau_f\rangle,
> $$
>
> 其中 $\tau_e,\tau_h,\tau_f\in\mathbb{T}$，声明槽 $\tau_d\in\{\varepsilon\}\cup\mathbb{T}\cup\{DECL\_CONFLICT\}$。

**表 4-1　GCP 四个约束槽**

| 槽 | 初值 | 更新 | 方向 | 含义 |
|---|---|---|---|---|
| `extendToBe` $\tau_e$ | `NOTHING` | $\tau_e:=\tau_e\sqcup\tau$ | 由底向上 | 定义期值覆盖 |
| `declaredToBe` $\tau_d$ | $\varepsilon$ | 单次写入 | 声明围栏 | 程序员显式声明 |
| `hasToBe` $\tau_h$ | `ANY` | $\tau_h:=\tau_h\sqcap\tau$ | 由顶向下 | 上下文需求 |
| `definedToBe` $\tau_f$ | `ANY` | $\tau_f:=\tau_f\sqcap\tau$ | 由顶向下 | 字段和操作需求 |

定义期初始状态为：

$$
C_{def}^{(0)}(x)=\langle NOTHING,\varepsilon,ANY,ANY\rangle.
$$

声明槽不是另一个 meet 操作数。第一次声明从 $\varepsilon$ 转移到确定类型；不一致的第二次声明进入 `DECL_CONFLICT`。

### 4.3.3 结构 meet 的字段含义

在只读结构片段中，两个记录需求的 meet 具有字段并集：

$$
fields(\tau_1\sqcap\tau_2)
=fields(\tau_1)\cup fields(\tau_2),
$$

公共字段类型取逐字段 meet。若公共字段 meet 不可居住，结构要求不可满足，推导进入 `ERROR` 或在明确的工程回退策略下扩大为 `ANY`。该结论对应 v4 的引理 4.1。

### 4.3.4 必要性示例

考虑：

```outline
let f = x -> {
  var y = { name = "will" };
  y = x;
  let age = x.age - 1;
  age
};
```

赋值 `y = x` 产生上下文需求：

$$
\tau_h(x)=\{name:String\};
$$

访问 `x.age` 产生结构需求：

$$
\tau_f(x)=\{age:\ldots\}.
$$

二者保持不同来源，并在投影时组合为包含 `name` 与 `age` 的 `requiredShape(x)`。如果把它们当作相等的刚性记录，可能在定义内部产生虚假冲突；如果只保留其中一种，又会接受缺少另一个字段的实参。

## 4.4 稳定模板与新鲜调用投影

### 4.4.1 两阶段语义

GCP 分为两个阶段：

```text
定义期：分析函数体 → 四维约束单调更新 → 稳定模板 Cdef
调用期：复制稳定模板 → 加入本次实际参数 → 校验并特化返回类型
```

普通调用不能把实参写回函数定义模板，否则第一次调用会污染后续不同类型的调用。柯里化调用不同：它产生一个新的 residual function，其中保存尚未饱和 Genericable 的投影副本；原函数模板仍保持不变。

### 4.4.2 需求形状与有效性链

> **定义 4.3（新鲜调用投影与有效性链）**　令参数 $x$ 的值覆盖与需求形状分别为 $valueCoverage(x)=\tau_e$ 与 $requiredShape(x)=\tau_h\sqcap\tau_f$。给定调用点实参类型 $\tau_v$，新鲜投影会话构造规范化覆盖类型 $\tau_x'=norm(\tau_e\sqcup\tau_v)$，并检验有效性链：
>
> $$
> \tau_e\preceq\tau_x'\preceq\tau_d\preceq requiredShape(x) \quad (\text{有显式声明}), \qquad
> \tau_e\preceq\tau_x'\preceq requiredShape(x) \quad (\text{无显式声明}).
> $$

检验通过时生成单次会话替换 $\sigma=[x\mapsto\tau_x']$ 并将返回类型 $R$ 特化为 $\sigma(R)$；不满足或部分运算无定义时转入显式 `ERROR`。

### 4.4.3 ERROR 的适用位置

v4 将以下情况显式定义为 `ERROR`：

1. 上下文或结构 meet 不可居住；
2. 稳定模板不满足可行性链；
3. 调用期 $\tau_e\sqcup\tau_v$ 无定义或不满足有效性链；
4. 同一声明槽发生不一致的第二次声明。

定理 4.1–4.8 均有各自的成功状态前提。不能把“失败进入 ERROR”遗漏后再对全部程序声称收敛或健全。

## 4.5 高阶投影与推导算法

### 4.5.1 高阶投影流

高阶函数的参数和返回类型可能在嵌套 generic 位置共享变量。GCP 在同一新鲜会话内进行两个方向的信息流：实际参数向函数参数副本提供具体类型，函数体内的使用需求通过 selector、predicate 等嵌套函数位置返回到副本。所有具体化只发生在会话内部，稳定模板不变。

这里的“高阶投影流”不同于双向类型检查，也不同于 OEM 的双向委托协议。本章使用 v4 的术语以避免三者混淆。

### 4.5.2 核心规则

v4 将单模块推导归纳为 R0–R5：

- **R0 Declaration**：显式声明写入 `declaredToBe`；
- **R1 Lambda**：为参数建立四维初始模板；
- **R2 Assignment**：定义期 slot mutation 更新 `extendToBe`；
- **R3 Contextual use**：期待类型更新 `hasToBe`；
- **R4 Structural access**：字段或操作更新 `definedToBe`；
- **R5 Function call**：从当前定义期快照创建新鲜投影会话。

载体语义是 R2 的重要边界。Outline 的可变参数槽与 Python 参数名称重新绑定不相同；Python 重新绑定应建模为新的局部绑定，而不能直接写入入口参数 Genericable。

### 4.5.3 多模块不动点

跨模块程序先为前向引用建立 `LazySymbol`，随后迭代遍历各模块并按四个槽的单调方向累积信息直至不动点。在 $M$ 个模块、$N$ 个参数及有界类型高度 $|\mathbb{T}|$ 下，有效 Genericable 状态更新总数为 $O(N\cdot|\mathbb{T}|)$，模块求值事件上界为 $O(M\cdot N\cdot|\mathbb{T}|)$。

## 4.6 v4 形式化保证

### 4.6.1 L1 推导层

**表 4-2　GCP v4 的 L1 结论**

| 编号 | 结论 | 必要边界 |
|---|---|---|
| 定理 4.1 | 四维定义期约束在混合方向信息序上单调 | 成功状态；投影不写回模板 |
| 定理 4.2 | 单参数在 $O(|\mathbb{T}|)$ 有效变化内局部收敛 | 有限高度、成功状态 |
| 定理 4.3 | 单模块 $N$ 参数在 $O(N|\mathbb{T}|)$ 有效更新内收敛 | 同上 |
| 定理 4.4 | 条件投影健全性 | 只读；载体语义；成功状态；variance-aware substitution |
| 定理 4.5 | 有界嵌套 generic 的投影终止 | 有限深度与有限变量 |
| 定理 4.6 | 多模块收敛 | 完整 sweep；有限边界；不被 `maxRounds` 截断 |
| 定理 4.7 | 模块访问顺序无关 | 确定且单调的 transfer；交换/结合/幂等；成功状态 |
| 定理 4.8 | 片段 $\mathcal{F}$ 上恢复 principal type | rank-1、只读、成功状态、principal type 未触发工程边界 |
| 推论 4.9 | 满足前提的 TypeEvalPy port 精确匹配 oracle | oracle 是对应 port 的 principal type，且 port 属于 $\mathcal{F}$ |

定理 4.4 只证明投影成功时，实际参数满足稳定需求形状，替换后的返回类型安全近似运行结果，并且普通调用不修改定义模板。它不是整个 Outline surface、数据库查询或 action 的全局安全定理。

### 4.6.2 Principal type 与相对完备性

v4 定义 rank-1 只读片段 $\mathcal{F}$。程序属于 $\mathcal{F}$ 当且仅当：

1. 不含需要在函数位置内部全称量化的 rank-2 实例化；
2. 记录和数组成员构造后只读；
3. 推导不进入 `ERROR`；
4. principal type 严格低于结构深度、union 宽度、generic 深度和特化数量等工程边界。

令 $A(C)$ 为满足值覆盖、声明和需求形状的可居住类型集合，$Min(C)$ 为其 $\preceq$-极小元素。引理 4.2 给出值收集穷尽性，引理 4.3 保证 $\bigsqcup Min(C)$ 在 $\mathcal{F}$ 中有定义。定理 4.8 陈述：

$$
guess(C)=\bigsqcup Min(C).
$$

这是一项相对完备性结论，不应扩大到 rank-2、可变结构、ERROR 路径或触发 widening 的程序。

### 4.6.3 L2 Outline$_0$ 经典安全

$\mathcal{F}$ 与 Outline$_0$ 是两个不同片段。$\mathcal{F}$ 限制 principal-type 完备性；Outline$_0$ 限制可建立操作语义的不可变核心语言。Outline$_0$ 包括 literal、variable、lambda/application、let/var binding、record construction/access、sequencing、`this` 与 `this{...}`，不包括 module、async 和 Poly overload selection。

v4 附录 B 在 big-step 语义 $\rho\vdash e\Downarrow v$ 下证明：

- **定理 P（Progress）**：良类型表达式为值或存在求值结果；
- **定理 T（Type preservation）**：求值结果类型满足静态类型；
- **定理 T-this（Runtime receiver retention）**：运行时保持具体 receiver；
- **定理 C（Projection–evaluation coherence）**：成功投影的结果类型与应用求值一致。

这些 L2 结论不能写成完整 Outline surface 的经典安全。

## 4.7 receiver-preserving `this`

### 4.7.1 问题

本体复数类型通常扩展通用 `VirtualSet<T>`：

```outline
outline Companies = VirtualSet<Company>{
  departments: Unit -> Departments
};
```

如果继承的 `filter` 返回其定义者类型 `VirtualSet<Company>`，调用后就会丢失 `Companies.departments()`。因此，查询链不仅需要保持元素类型 `Company`，还需要保持包含实体特有关系的具体 receiver 类型 `Companies`。

### 4.7.2 Receiver 与 definer

v4 把 `this` 表示为：

$$
This(\tau_{recv},\tau_{def}),
$$

其中 $\tau_{recv}$ 是调用时接收者类型，$\tau_{def}$ 是方法定义者类型。`this{f=v}` 对 receiver 做结构扩展或字段替换，而不是从 definer 重新构造结果。

若字段合并算子为 $\oplus$，T-ThisExtend 的核心结果为：

$$
\Gamma\vdash this:This(\tau_{recv},\tau_{def})
\quad
\Gamma\vdash v_i:\sigma_i
\Rightarrow
\Gamma\vdash this\{f_i=v_i\}:
\tau_{recv}\oplus\{f_i:\sigma_i\}.
$$

### 4.7.3 保持结论

v4 的结论为：

- **定理 5.1：** T-ThisExtend 在声明前提和 OEM 关系下逐点保持 receiver 的具体类型；
- **推论 5.2：** 任意有限长度的合法 fluent chain 保持该 receiver 类型。

该扩展不需要基类使用 F-bound 参数预先枚举未来子类型。它为 VirtualSet 的本体维度保持提供类型基础，但并不保证 chain 的业务语义、权限或数据库执行正确性。

## 4.8 P1/P2/P3 与本体导航

GCP v4 提出 present-before-emit 场景的三个充分属性：

- **P1：完整 schema closure。** 当前 receiver 的合法成员在 schema/type space 中可枚举；
- **P2：实体维度保持。** 调用通用链式算子后仍保留具体本体 receiver；
- **P3：运行时投影。** 可对当前前缀计算下一步合法成员及结果类型。

Outline 对 GCP 的实例化联合提供这三个属性，从而支持在 LLM 发出下一个成员之前呈现合法候选。v4 只声称 P1/P2/P3 对所述 present-before-emit 本体导航模式是**联合充分**的，不声称它们是必要条件，也不声称 Outline 是唯一载体。

对本论文而言，`can_chain(prefix)` 产生类型合法候选；第 6–7 章进一步结合主体权限上下文，要求类型合法路径同时满足授权约束：

$$
Candidates(prefix,p)=TypeLegal(prefix)\cap Authorized(prefix,p).
$$

后一个交集不属于已发表 GCP v4 的结论，而是由本论文第 6–7 章的算子级授权模型与 `AuthorizationMonitor` 前置拦截机制（第 9.6 节评估）共同确立。

## 4.9 评价证据及其解释边界

GCP v4 在 513 个手工适配、按 fact ID 配对的 TypeEvalPy Outline ports 上报告 513/513 精确匹配，Codestral-v0.1-22b Q&A 基线为 485/513；全部不一致 pair 均支持 GCP，精确 McNemar $p=7.45\times10^{-9}$ [@zhang2026gcp; @typeevalpy; @codestral-2024]。

这项结果必须按 v4 的表述解释：

- 它使用的是手工适配的 Outline ports，而不是在 TypeEvalPy harness 上直接运行未修改 Python；
- 回答词汇受 benchmark 的 closed-world Python type vocabulary 限制；
- 推论 4.9 只覆盖 oracle 是对应 port principal type 且该 port 属于 $\mathcal{F}$ 的情况；
- 该实验评价 GCP 推导能力，不评价 VirtualSet 查询、Entitir 授权或本体决策安全。

因此，本论文把 513/513 作为类型基础证据，不把它重复计算为本体世界综合评价。

## 4.10 对可执行本体世界的支撑作用与小结

GCP 为 OG-ASEP 语言控制面提供六项关键静态机制：（1）OEM 结构兼容使 Schema、运行值与查询谓词共享类型比较准则；（2）四维模板无损融合上下文期待与成员访问需求；（3）新鲜调用投影支持通用 `VirtualSet` 算子在异构本体实体上安全多态复用；（4）多模块不动点推导支撑 `system/world/runtime` 三模块世界联合编译；（5）`This(\tau_{recv},\tau_{def})` 保证多跳关系边与专属行动沿任意有限长链式查询持续可见；（6）P1/P2/P3 属性使生成式智能体可在落笔前获取合法接收者闭包。

与此同时，GCP 的静态类型健全性仅覆盖结构与接收者合法性，并不自动蕴含持久化模式往返、SQL/向量/流式多后端等价、算子级权限合规或版本迁移隔离。下一章起，本论文将在这一类型地基之上逐层建立混合持久化解释（第 5 章）、混合集合查询与前置授权（第 6 章）、双边界受控执行与流程固化（第 7 章）以及世界演化发布门（第 8 章）。
