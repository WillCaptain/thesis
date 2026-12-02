# 第 5 章 本体模式、关系与持久化解释

## 5.1 本章目标

第 3 章给出了 Outline 可执行本体世界的统一语义模型与 OG-ASEP 五组件架构，第 4 章说明 GCP 如何提供类型与约束基础。本章研究模型的第一段落地链路：本体声明如何被 Entitir 解释为结构模式、关系、原生向量存储、数据库对象和运行时值，并同时支撑结构化多域分析世界（如 6 域、50 实体的 `battery-forecast`）与非结构化混合向量知识库世界（如 8 实体的 `ontology-rag`）。

本章主要回答三个问题：

1. JSON 或 Outline 声明如何规范化编译为同一运行时可消费的 `EntitySchema`；
2. 标量字段、原生 `Vector`/`~embed` 字段、正向边、反向边和 action 如何映射到关系与向量 repository 及运行值；
3. 声明—模式—运行时一致性（$\operatorname{Consistent}_{DSR}$）包含哪些可检验子条件及其存储边界。

## 5.2 声明输入与规范路径

### 5.2.1 两类输入

Entitir 当前接受两类世界定义输入：

- **JSON 定义**：适合 UI、API 和程序化构造；
- **Outline 代码**：直接声明 entity、plural、edge、action 和 repository binding。

JSON 不是与 Outline 并列的第二套运行语义。规范的生产设计路径是：

```text
JSON --convertAll--> Outline --parseFromOutline--> EntitySchema
```

当前 `OntologyWorld.Builder` 也保留 JSON 直接构造 `EntitySchema` 的路径，主要服务测试和程序化 world。两条路径并存意味着论文必须验证它们是否产生等价 schema；不能仅凭“最终类名相同”假设一致。

### 5.2.2 Outline 世界模块

Outline 世界不是简单地把字符串拼接后执行。Entitir 把 system outline、world entity outline 和 published runtime outline 组织为分离模块，并显式计算导出符号。其抽象形式为：

$$
M_W = M_{system}\oplus M_{entity}\oplus M_{runtime}.
$$

`M_system` 声明共享 VirtualSet 代数和运行约定；`M_entity` 声明特定世界的实体与关系；`M_runtime` 保存发布后的决策或行动代码。GCP 的多模块推导用于解析跨模块依赖，但模块推导成功不自动保证数据库结构已经安全迁移。

### 5.2.3 类型注册与声明顺序

解析 JSON 定义时，系统需要区分基本类型、枚举和实体引用。类型注册表提供这种上下文。实体引用决定是否创建外键列和导航信息，枚举通常作为标量存储，不生成独立实体表。

直接按文本出现顺序解析可能使前向实体引用缺少上下文，因此世界构造采用“两遍解析”协议：第一遍注册全部类型与集合身份，第二遍解析字段、外键列并按显式声明或命名规则合成反向边，从而消除声明顺序敏感性。

## 5.3 `EntitySchema` 中间模型

### 5.3.1 Schema 结构

> **定义 5.1（实体持久化模式 `EntitySchema`）**　对可持久化实体类型 $T$，其解释期中间模式定义为九元组：
>
> $$
> \operatorname{Schema}(T)=(name,table,collection,parent,columns,
> singleEdges,arrayEdges,reverseEdges,actions,flags),
> $$

涵盖表名、复数集合类型、可选父本体、有序物理列、单值/数组外键、反向边、实体级与集合级行动名称、标准写动作显式开关（`create`/`update`/`delete`）及 `singleton` 标记。该结构是连接语言类型层与底层存储引擎的唯一权威中间契约。

### 5.3.2 基本字段与向量类型映射

**表 5-1　Outline 类型到逻辑 SQL / 原生向量类型的映射规则**

| Outline 类型 | 逻辑 SQL 类型 | Java 交换值 |
|---|---|---|
| `Int` / `Long` | `INTEGER` | `Long` |
| `Bool` | `INTEGER` | `Long`/布尔转换 |
| `Float` / `Double` / `Number` | `REAL` | `Double` |
| `String`、枚举及其他文本表示 | `TEXT` | `String` |
| `Vector`（原生向量分支，配 `~embed`） | SQLite 序列化向量列 / PostgreSQL `vector(d)`（pgvector） | 固定维度浮点向量 |

SQLite 与 PostgreSQL 在物理 DDL 上进一步适配：前者使用 SQLite 类型和自增语法，后者将非 id 整数映射为 `BIGINT`、实数映射为 `DOUBLE PRECISION`，主键使用 `BIGSERIAL`。

这种映射具有信息压缩。例如枚举与普通字符串可能在存储层都表现为文本，类型含义依赖上层 schema；布尔量在 SQLite 中也可能使用整数表示。因此，类型—存储一致性应依据编码/解码函数，而不能要求物理 SQL 类型名称与 Outline 类型一一相同。

### 5.3.3 标准动作开关

`create`、`update` 和 `delete` 不因 repository 存在而默认全部开放。`EntitySchema` 记录对应显式开关；世界启用 standard actions 后，运行时还需同时检查 schema flag，才把通配 action 挂载到实体或集合。

这一设计避免“数据库支持写入”等价于“本体公开写 action”。不过，schema flag 只是能力暴露边界，不是主体授权。调用主体仍需经过第 7 章讨论的权限判定。

### 5.3.4 Singleton ontology

普通实体绑定为复数 VirtualSet；singleton ontology 绑定为单个记录：

```outline
let employees = __ontology_repo__<Employees>;
let resume = __ontology_repo__<Resume>;
```

后者在第一次访问时可根据默认值建立唯一记录。singleton 语义需要额外约束：表中至多一行、并发初始化不产生重复记录、缺少必需默认值时行为明确。当前代码提供运行路径和默认值解析测试，但数据库级唯一性与并发性质仍需验证。

## 5.4 关系解释

### 5.4.1 正向单值边

单值关系通过外键列和零参数导航函数表示：

```outline
department: Unit -> Department?
```

对应的 `EdgeInfo` 至少包含 method name、FK column 和 target type。运行时调用 `department()` 时：

1. 从当前 `MemoEntityValue` 读取外键；
2. 查找目标 `EntitySchema`；
3. 调用 repository `findById`；
4. 将数据库行加载为新的 `MemoEntityValue`。

如果外键为空、目标 schema 不存在或记录不存在，当前路径返回 `UnitValue`。语言声明中的 `Department?` 与运行时 `UnitValue` 之间需要建立明确的 Option/null 对应；否则静态可空类型和动态缺失值可能出现语义偏差。

### 5.4.2 数组外键

数组关系把多个目标 id 编码在一个列中，当前 SQLite/PostgreSQL 实现均以 JSON 文本保存数组。运行时解析 id 列表，并构造条件：

```sql
id IN (...)
```

返回值不是立即加载的列表，而是带条件的 `LazySetValue`。空 id 集合被转成恒假条件，从而保持空集合而非空指针语义。

数组外键实现简化了跨后端编码，但弱化了数据库原生外键、规范化和索引能力。论文不能把它视为所有本体多值关系的最佳存储设计；应在有效性威胁中讨论规模、完整性和查询性能。

### 5.4.3 反向边

若外键位于目标实体，源实体仍可声明反向集合导航。例如 `Country.provinces()` 通过 `Province.country_id` 构造过滤后的 `LazySetValue`：

$$
Reverse(T_s,r,T_t,fk)
\Rightarrow
Query(T_t, fk=id(T_s)).
$$

Entitir 可以根据命名约定合成部分反向边，也支持显式 `ReverseEdgeInfo`。自动合成减少重复定义，但引入了命名推导风险：复数化、snake_case 和同名关系可能造成歧义。安全实现应在构建时检测冲突，而不是静默选择。

### 5.4.4 Action 与关系的语法歧义

关系和 action 都可能具有 `Unit -> Entity` 形式。例如：

```outline
employee: Unit -> Employee       -- 可能是导航
apply_pc: Unit -> Computer       -- 可能是 action
```

当前 schema 解析使用字段名与目标实体默认导航名称是否一致来辅助分类；注册 action 还可在运行时覆盖同名导航 stub。该规则是实现约定，不是由函数类型唯一决定的语义。

这是重要的一致性风险：若分类依赖命名启发式，重命名可能把关系变成 action 或反之。论文应把显式、无歧义的 action/edge metadata 作为演化研究中的候选改进，并以冲突用例评估当前规则。

## 5.5 Repository 抽象与后端

### 5.5.1 Repository 契约

`EntitirRepository` 抽象 DDL、CRUD、过滤查询、投影、计数、聚合和分组。其核心契约可表示为：

$$
Repo=(DDL,CRUD,Select,Project,Aggregate,Group).
$$

runtime 依赖该接口而非具体 JDBC 类，使相同 `LazySetValue` 和 `MemoEntityValue` 可以绑定不同后端。

### 5.5.2 SQLite 与 PostgreSQL

当前生产源码包含两个实现：`SQLiteRepository` 和 `PostgreSQLRepository`。两者使用相同 Java 层值约定，并分别处理 DDL、主键、类型名、JSON 数组查询和 SQL 方言差异。PostgreSQL 路径还为读查询设置 statement timeout。

代码中同时提供两套后端，但工程仓库早期默认单测主要集中在内存/文件型 SQLite 上。为此，本文分三层建立后端证据：

- 多后端接口与两套关系/向量实现：**已在 `Entitir` 中落地**（含 `PostgreSQLRepository` 对 `pgvector` `OPERATOR(<=>)` 的单 SQL 下推支持）；
- SQLite 自动化覆盖：**具备完整单元与回归测试基础**；
- SQLite、强制流式、PostgreSQL 16.13 与参考 SQL 的跨后端观察等价性：**由本文第 9.5 节（`Track E2-A/C`）与第 9.8.2 节（`Track E5-B`）通过独立冻结实验完成系统验证**。

### 5.5.3 DDL 同步

世界构建时，`SchemaDdlSync` 可删除不再属于新 schema 的实体表，然后对当前 schema 调用幂等 `createTable`。SQLite/PostgreSQL 的 `createTable` 还可补充缺失列。

这不是完整 migration system。删除 orphan table 是破坏性变更；补列也未覆盖列重命名、类型收窄、非空约束变化、数据回填和外键迁移。第 8 章必须把 additive sync 与完整安全演化区分开。

### 5.5.4 原生向量字段、`~embed` 声明与混合持久化

OG-ASEP 不要求把结构化业务表与非结构化向量数据拆到两套独立系统。在 `ontology-rag` 与 Entitir 原生向量开发分支中，非结构化知识世界使用与结构化业务世界相同的 Outline 实体声明路径（`knowledge-world-definitions.json` 共 8 类实体：`KnowledgeSpace`、`Document`、`DocumentVersion`、`Chapter`、`Chunk`、`KnowledgeEntity`、`Mention` 与 `EntityRelation`），并在 `Chunk` 上声明原生向量字段与嵌入绑定：

```json
{
  "class": "Chunk",
  "text": "String",
  "vector": "Vector",
  "~embed": { "vector": "text" },
  "embedding_model": "String",
  "embedding_revision": "String",
  "dimensions": "Int"
}
```

> **定义 5.2（声明式嵌入绑定与模型指纹契约）**　带 `~embed: {v -> src}` 的实体声明将向量字段 $v:\text{Vector}(d)$ 绑定至源文本字段 $src:\text{String}$ 及不可变模型指纹 $fp = \operatorname{sha256}(\text{model\_id} \parallel \text{"\textbackslash n"} \parallel \text{revision})$，满足三项持久化不变式：

1. **同表同代次绑定**：向量列与来源文本、文档版本、章节外键和代次（`generation`）同属同一本体实体表，消除脱离本体外键的孤立向量表；
2. **短期票据与模型指纹校验**：写入或查询触发嵌入回调时，通过请求级短期票据校验 $fp$ 与维度 $d$，任一失配即在 I/O 前拒绝，阻断异构模型向量混存；
3. **双后端分工与失败关闭上界**：SQLite 路径对已过滤候选执行内存近邻排序，并在候选数超过默认 10,000 条时显式抛出 `StreamingOverflowException`；PostgreSQL/`pgvector` 路径将关系连接、权限/代次过滤与向量余弦距离排序编译为单条含 `OPERATOR(<=>)` 的参数化 SQL 下推执行（第 9.5.2 与 9.8.2 节）。

> **准则 5.1（面向多跳推理的精简知识脊柱设计准则）**　在将非结构化语料建模为可执行本体世界（8 定义生产脊柱 `OntologyRagWorld`：`Folder`、`FolderLink`、`Document`、`DocumentLink`、`Chunk` 及三类枚举）时，须同时满足：
>
> - **横向关联破除树垄断原则**：除声明 `Folder -> Document -> Chunk` 层级包含边外，必须显式声明一等横向关联实体 `FolderLink` 与 `DocumentLink` 以承载跨目录引用、共指与桥接关系，防止纯树层级扩展由首跳高分目录垄断候选槽位（第 9.5.3 节实证揭示）；
> - **单实体容量约束原则（`WorldCapacityPolicy <= 10`）**：将单个核心实体的标量与枚举属性数严格限制在 10 个以内（`OntologyRagWorld` 各实体为 3–9 个），最小化大模型在线合成多跳 `VirtualSet` 时的模式扇出。

对比两类企业世界的物理持久化形态可见 OG-ASEP 的统一抽象能力：`battery-forecast` 面向结构化多域分析（6 域、50 实体、755 标量属性、74 正向边，0 向量列，含空表特征），而 `ontology-rag` 面向非结构化知识治理与多跳检索（8 实体治理世界与 8 定义精简脊柱，原生 `Vector` 与字符偏移锚点）。二者共享同一 `EntitySchema`、外键导航与 repository 契约，只是按领域特征激活了不同的标量与向量字段子集。

## 5.6 运行时值与插件绑定

### 5.6.1 `__ontology_repo__<T>`

`OntologyRepoPlugin` 实现 repository constructor。当解释器求值：

```outline
let employees = __ontology_repo__<Employees>;
```

插件按 collection type 寻找 `EntitySchema`，普通实体返回空 `QuerySpec` 的 `LazySetValue`，singleton 返回或初始化 `MemoEntityValue`。此时不立即执行普通集合查询；条件由后续 VirtualSet 算子累积。

如果 GCP 在 published forest 中传入结构化 VirtualSet 类型而不是名义名称，插件还使用特征字段评分寻找 schema。评分阈值和忽略字段集合属于工程启发式，可能在两个结构相似实体间产生歧义。该路径需要负例和碰撞测试。

### 5.6.2 `MemoEntityValue`

`MemoEntityValue` 是持久化实体在 GCP `Value` 层的表示。它组合：

- 数据字段；
- 单值、数组和反向边函数；
- schema 声明且 registry 已注册的 action 方法；
- repository、interpreter、event bus 和 action registry 引用。

从数据库行加载时，系统必须使用携带 action registry 的构造路径，否则实体上的 action 方法不会挂载。该实现细节说明运行值的行为不仅由数据行决定，还依赖 world context。

### 5.6.3 `LazySetValue` 与 `StreamSetValue`

`LazySetValue` 保存 schema、repository 与不可变 `QuerySpec`；非终端算子主要累积条件、排序、limit 和 offset，终端算子才执行后端查询。无法下推的算子可把当前 SQL 来源封装为 supplier，进入 `StreamSetValue` 做有界内存处理。

两条路径共享实体 schema 和运行值，但不天然共享相同的数据库行为、资源消耗或授权点。第 6 章讨论查询语义，第 7 章要求授权检查发生在路径分叉之前。

### 5.6.4 Action 挂载优先级

实体加载时，已注册 action 可优先于同名导航 stub。schema 声明 action 但 registry 未提供 descriptor 时，该方法不会获得可执行实现；反之，通配 action 还受 standard-action flag 约束。

由此需要区分三种状态：

1. 语言声明存在；
2. schema metadata 已识别；
3. runtime descriptor 可执行。

只有三者满足兼容条件，action 才能视为可用。类型检查通过不应掩盖运行时 descriptor 缺失。

## 5.7 声明—Schema—运行时一致性

### 5.7.1 形式定义

> **定义 5.3（声明—模式—运行时一致性 $\operatorname{Consistent}_{DSR}$）**　令 $D$ 为世界声明，$S=\operatorname{Extract}(D)$ 为提取模式，$R=\operatorname{Bind}(S,repo)$ 为绑定后的运行时，三者满足持久化一致当且仅当：
>
> $$
> \operatorname{Consistent}_{DSR}(D,S,R) \iff C_F \land C_E \land C_A \land C_B,
> $$
>
> 其中 $C_F$ 要求标量与向量值满足按语言类型的往返可观察等价 $\operatorname{decode}_\tau(\operatorname{encode}_\tau(v))\simeq_\tau v$ 及模型指纹一致；$C_E$ 要求正向边 $\operatorname{Navigate}(s,r)=t$ 与反向边 $t\in\operatorname{Navigate}(s,r^{-1})\iff FK(t)=id(s)$ 解析无歧义；$C_A$ 要求暴露行动的声明、模式开关与运行时描述符三者兼容；$C_B$ 要求每个 `__ontology_repo__<T>` 唯一绑定至目标模式。

在此基础上，若存在双输入路径（JSON 与 Outline）及多存储后端 $r_1,r_2$，还在声明支持片段 $Q$ 上要求结构规范化等价 $\operatorname{Normalize}(\operatorname{ParseJSON}(J))=\operatorname{Normalize}(\operatorname{ParseOutline}(\operatorname{Convert}(J)))$ 与多后端观察等价 $\operatorname{Obs}(\operatorname{Exec}(q,r_1))=\operatorname{Obs}(\operatorname{Exec}(q,r_2))$（第 9.5 节在 50 实体 `battery-forecast` 上完成四路对拍检验）。

## 5.8 实现覆盖与边界讨论

**表 5-2　持久化与混合向量解释能力的验证状态**

| 能力 | 生产实现 | 验证与实验证据 | 状态 |
|---|---|---|---|
| JSON → schema | `Entitir.buildSchemas` | definition/schema 回归 + `battery-forecast` 50 实体世界构建 | 已实现并经实验覆盖 |
| Outline → schema | `EntitySchema.parseFromOutline` | FK、系统字段测试 + `OntologyRagWorld` 8 定义构建 | 已实现并经实验覆盖 |
| 正向/数组/反向边 | `EdgeInfo`、`ReverseEdgeInfo`、`MemoEntityValue` | 正反向多跳导航 + 第 9.5 节对拍 | 已实现并经实验验证 |
| repository binding | `OntologyRepoPlugin` | resolve/operation 测试 | 已实现 |
| SQLite repository | `SQLiteRepository` | 单元回归 + `Track E2/E5` 多规模基准 | 已实现并经实验验证 |
| PostgreSQL repository | `PostgreSQLRepository` | 第 9.5 节四路等价对拍 + `ones` 42 项 PG16 测试 | 已实现并经实验验证 |
| 原生 `Vector` 与 `~embed` 混合持久化 | `OntologyRagWorld`、`~embed` 指纹桥接与 `pgvector` 下推 | 第 9.5.2–9.5.3 节倾斜召回、3,255 题多跳基准与第 9.8.2 节微基准 | 已实现并经实验验证 |
| additive DDL sync | `SchemaDdlSync` | `SchemaDdlSyncTest` | 部分演化能力（非完整回滚迁移） |
| singleton/default | schema/plugin/default parser | defaults/wiki 回归测试 | 已实现（分布式并发唯一性留作边界） |
| JSON/Outline 任意输入差分等价 | 两条 parser path | 核心场景已覆盖，极端语法边角未做穷举差分 | 保留形式边界 |
| 多后端观察等价（声明支持片段） | `EntitirRepository` + `GCPToSQL` | 第 9.5.1 节 `40/40` 与 `24/24` 四路对拍（含数值可空排序修正） | 已在支持片段内验证 |

如表 5-2 所示，当前持久化层保留以下明确工程边界：（1）零参边与零参行动共享函数类型外观，部分解析仍依赖命名约定与注册表优先级；（2）数组外键采用 JSON 文本编码，牺牲了关系库原生外键约束；（3）`SchemaDdlSync` 仅支持幂等建表与补列，不构成可回退数据迁移引擎，且旧 `[Float]` 向量模式与原生 `Vector` 模式需通过新建代次重同步迁移；（4）进程内直接调用底层 `EntitirRepository` 会绕开 `OntologyWorld` 入口守卫，生产部署必须封装于受控世界门面之内。

## 5.9 本章小结

本章建立了从 Outline 本体声明到关系与原生向量存储的统一解释模型：通过 `EntitySchema`（定义 5.1）、声明式嵌入指纹契约（定义 5.2）与精简多跳知识脊柱设计准则（准则 5.1），将 50 实体结构化工业分析世界与原生向量知识库世界纳入同一持久化契约 $\operatorname{Consistent}_{DSR}$（定义 5.3）。下一章在此基础上研究关系—图—向量混合 `VirtualSet` 查询代数、三路下推语义与 lowering 前算子级授权。
