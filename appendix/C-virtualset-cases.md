# 附录 C　VirtualSet 案例代码与运行轨迹

> **范围说明：** 下列案例为面向阅读理解的说明性代码与运行轨迹；第 9 章的全部定量统计结论均独立取自附录 D 归档的 `experiments/og-asep-20261123/results/` 冻结实验产物。

本附录给出 VirtualSet 在 Entitir / world-one 本体平台上的三组案例，并展示 Outline → GCP → SQL 的端到端运行轨迹。三组案例覆盖第 6 章的典型工作负载：**单实体复合过滤、跨实体 join、聚合与分组**。C.4 展示 LLM Agent 与 VirtualSet 的多轮交互轨迹；C.5 展示一段链路编译为 SQL 的 GCPToSQL 输出。代码位置和可执行状态须在正式复现 manifest 中按冻结 commit 核验。

## C.1　案例一：单实体复合过滤

**业务场景**：在企业本体上查询"近 30 天内入职、试用期内表现评级为 A 或 B、所在部门为研发部"的员工，按入职日期降序取前 5 人。这是典型的"多条件 AND + 排序 + 截断"模式。

```outline
// 0. 本体声明（由 entitir 自动派生为 VirtualSet<Employee>）
outline Employee = {
  id:           Long,
  name:         String,
  hire_date:    Date,
  rating:       String,         // "A" | "B" | "C" | "D"
  status:       String,
  department:   Department      // 跨实体引用
};

// 1. 直接在 VirtualSet 上链式构造，无任何手写 SQL
let r = employees                                    // VirtualSet<Employee>
  .filter(e -> e.hire_date >= now() - days(30))       // VirtualSet<Employee>
  .filter(e -> e.rating == "A" || e.rating == "B")    // VirtualSet<Employee>
  .filter(e -> e.department.name == "R&D")            // VirtualSet<Employee>
  .order_desc_by(e -> e.hire_date)                    // VirtualSet<Employee>
  .take(5)                                            // VirtualSet<Employee>
  .to_list();                                         // [Employee]
```

**GCP 推导关键点**：

1. **e 的类型反向收敛**。三个 `filter` 谓词共同推导出 `e : { hire_date: Date, rating: String, department: { name: String, ... }, ... }`——这是第 4.5 节高阶投影到 lambda 参数的直接体现。由于 `employees : VirtualSet<Employee>`，反向得到的需求形状被 `Employee` 满足，推导成功。
2. **返回 `this` 的 fluent 步骤保持 `VirtualSet<Employee>` receiver**。这是第 4.7 节 future `this` 的作用；改变结果形状的算子仍按自身签名推导。
3. **终止算子 `to_list()` 切换类型**。`to_list : <a> () -> [a]`，在 `this = VirtualSet<Employee>` 下被实例化为返回 `[Employee]`，链路终结被 GCP 精确建模。

## C.2　案例二：跨实体 Join

**业务场景**：查询"过去一季度内每位销售员的成单数 ≥ 10 单的客户列表"，需要跨 `Salesperson`、`Order`、`Customer` 三个实体。

```outline
let high_value = orders                          // VirtualSet<Order>
  .filter(o -> o.created_at >= quarter_start())  // VirtualSet<Order>
  .join(customers,                                // ⟵ 另一个 VirtualSet<Customer>
        lkey = o -> o.customer_id,
        rkey = c -> c.id)                         // VirtualSet<(Order, Customer)>
  .join(salespeople,
        lkey = oc -> oc.0.salesperson_id,         // tuple.0 = Order
        rkey = s -> s.id)                         // VirtualSet<((Order, Customer), Salesperson)>
  .group_by(t -> t.1.id)                          // [GroupKey<Long, ((Order, Customer), Salesperson)>]
  .filter(g -> g.items.count() >= 10)             // 同上，长度 ≥ 10 的分组
  .map(g -> { salesperson = g.items.at(0).1,
              customers   = g.items.map(t -> t.0.1).distinct() })
  .to_list();
```

**GCP 在此案例的两个关键证据**：

1. **元组解构通过位置访问**。`oc.0` 在 GCP 中被实例化为 `oc : (Order, Customer)` 的第 0 位投影，类型推导器自动产生约束 `oc.0 : Order`；这一访问形式来自附录 B 中 `factor_expression '.' (_ID_ | _INT_ | _Symbol_)` 这条产生式。
2. **`distinct()` 沿链返回的仍是 `[Customer]`，而不是 `Stream<a>`**。这是 future `this` 在 `[Customer]` 这一非 VirtualSet 列表上的体现——`Array<a>.distinct : this{} -> this`，意味着 distinct 在数组上也保留接收者类型。LLM 在调用 `distinct` 之后请求"可以继续访问什么"，GCP 返回的是 `[Customer]` 的字段集合，而不是泛型 `[a]`。

## C.3　案例三：聚合与分组

**业务场景**：按月份统计研发部 2025 年的人均薪酬，输出 `(month, avg_salary, headcount)` 三元组。

```outline
let monthly = employees
  .filter(e -> e.department.name == "R&D")
  .filter(e -> e.hire_date.year() == 2025)
  .group_by(e -> e.hire_date.month())              // [GroupKey<Int, Employee>]
  .map(g -> {
        month      = g.key,
        avg_salary = g.items.avg(e -> e.salary),    // 在数组上的聚合算子
        headcount  = g.items.count()
      })
  .order_asc_by(r -> r.month)
  .to_list();
```

**值得说明的设计点**：`group_by` 把 `VirtualSet<Employee>` 转换为分组结构，可能形成 SQL 与 Stream 的执行分界。只有 translator 明确接受完整后续组合时才可整体下推；否则执行器应在可翻译前缀处切断。当前 group-by fallback 未共享一般路径的统一物化上限，因此本例既是功能案例，也是第 6.4.3 节资源安全实验必须覆盖的边界。

## C.4　LLM Agent 与 VirtualSet 的交互轨迹

下面是案例 C.1 在 VirtualSet Agent 协议下的脱敏日志。模型、宿主反馈通道和运行 commit 必须在正式实验 manifest 中记录；本节展示机制，不以单条轨迹代表总体准确率。

```
[Phase 1 - Decision Harvest]
User: 帮我找最近一个月入职的、表现好的、研发部的员工 5 个。
LLM:  我需要查询 employees。我先看看可用算子。

[Phase 2 - Structural Discovery]
LLM → tell: "employees has what operations?"
Host  → LLM: VirtualSet<Employee> supports: filter, map, order_asc_by,
              order_desc_by, group_by, join, take, skip, count, sum,
              avg, to_list, distinct, first, last
              Employee fields: id, name, hire_date(Date), rating(String),
              status(String), salary(Double), department(Department)

[Phase 3 - Exploration Eval + can_chain]
LLM:  employees.filter(e -> e.hire_date >= now() - days(30))
Host  → LLM: OK, type = VirtualSet<Employee>, can_chain = [filter,
              map, order_*, group_by, join, take, ...]   ← 元数据持续返回

LLM:  ... .filter(e -> e.rating == "A" || e.rating == "B")
Host  → LLM: OK, type = VirtualSet<Employee>, can_chain unchanged.

LLM:  ... .filter(e -> e.dept.name == "R&D")
Host  → LLM: ERROR: FIELD_NOT_FOUND
              type VirtualSet<Employee>: no field 'dept'
              Did you mean 'department'?
LLM:  ... .filter(e -> e.department.name == "R&D")
Host  → LLM: OK, type = VirtualSet<Employee>.

LLM:  ... .order_desc_by(e -> e.hire_date).take(5)
Host  → LLM: OK, type = VirtualSet<Employee>, can_chain still includes to_list.

[Phase 4 - Final Eval]
LLM:  ... .to_list()
Host  → LLM: OK, type = [Employee], can_chain = [len, at, map, filter, ...]
              ← VirtualSet 算子已不再出现
LLM:  完成。结果：[Alice (2025-11-15, A), Bob (2025-11-09, B), ...]
```

**关键观察**：

第一，LLM 一次失误（`e.dept` 而非 `e.department`）被 GCPErrCode `FIELD_NOT_FOUND` 即时拦截，并在错误消息中附带候选建议。这体现了第 6 章所述的执行前类型检查与修复反馈机制。

第二，整条链路一共与宿主交换了 7 次反馈（每一步算子或字段访问都被即时校验），但 LLM 最终只产生了一条 6 算子的、完全类型安全的查询。如果换成一次性生成 SPARQL/Cypher 的方式，LLM 必须在没有任何反馈的情况下把所有字段名拼对，而 `dept` 这类常见近义词幻觉在不交互的协议下没有任何拦截机会。

第三，`can_chain` 在终止算子之后立即从 VirtualSet 算子切换到 `[Employee]` 算子，意味着 LLM 试图在 `.to_list()` 之后再调用 `.filter` 会立即得到 `METHOD_NOT_AVAILABLE` 而不是悄无声息地导致运行期错误——链路终结被精确建模。

## C.5　GCPToSQL 编译轨迹

继续以案例 C.1 为例，展示 GCPToSQL 的编译输出。源代码：

```outline
employees.filter(e -> e.hire_date >= now() - days(30))
         .filter(e -> e.rating == "A" || e.rating == "B")
         .filter(e -> e.department.name == "R&D")
         .order_desc_by(e -> e.hire_date)
         .take(5)
         .to_list()
```

GCPToSQL 输出（PostgreSQL 方言）：

```sql
SELECT e.id, e.name, e.hire_date, e.rating, e.status, e.salary,
       e.department_id
FROM   employee e
JOIN   department d ON d.id = e.department_id
WHERE  e.hire_date >= NOW() - INTERVAL '30 days'
  AND  e.rating IN ('A', 'B')                      -- ⟵ 合并的析取
  AND  d.name = 'R&D'
ORDER  BY e.hire_date DESC
LIMIT  5;
```

**优化点对照**：

1. **N-hop JOIN 自动展开**：`e.department.name` 访问被识别为跨实体路径，GCPToSQL 自动注入 `JOIN department d ON d.id = e.department_id`（关联键由本体元数据提供）。这一展开是附录 C.9.2 "N-hop 外键自动 JOIN" 的实现。
2. **析取合并为 IN**：`rating == "A" || rating == "B"` 被识别为针对同一列的有限析取，重写为 `rating IN ('A', 'B')`。
3. **过滤下推**：三个 `filter` 全部下推到 WHERE 子句，避免任何客户端过滤。
4. **`take(5)` 转为 `LIMIT`，`order_desc_by` 转为 `ORDER BY ... DESC`**：终止算子链合并为一条 SQL 而非多条 SQL 分次执行。

对于案例 C.2 的跨实体 join，若当前 translator 接受其完整组合，可生成带 JOIN 与 `GROUP BY ... HAVING ...` 的 SQL。该输出只是一个编译轨迹；其与解释执行的观察等价性必须由第 9.5 节的 parity oracle 验证，不能从类型检查成功直接推出。

## C.6　可重现性说明

以下旧命令仅表示预期的复现形态，正式运行前必须按冻结 commit 核对实际模块与入口：

```bash
git clone <repository>  &&  cd outline
mvn install -DskipTests
cd outline-aipp/examples/virtualset
java -jar ../../../outline-aipp/target/outline-aipp.jar run case-1.outline
```

正式复现应同时保存表达式、推导结果、SQL/Stream 输出和 manifest，并按附录 D 的结果契约归档。若上述示例路径或快照在冻结版本中不存在，应标为不可复现，而不是补造运行结果。

## C.7　案例四：HR 决策闭环（读链 + Action 写链 + Reconcile）

本节配合第 7 章给出一条“读 → 决策 → 执行 → 反馈”闭环案例。案例继续使用 C.1 的 `Employee` 本体，演示类型检查、审批门、effect 触发、event 发射、real-world handler 执行与 reconcile 回流。

为与当前代码一致，本节把 action 的真实驱动路径明确为：**实体/集合成员调用是唯一执行入口**。`PromoteAction` 在本附录中仅作论文语义标签，不表示当前运行时直接执行 `PromoteAction.apply(e)` 这类 DSL 对象调用。

### C.7.1 完整 Outline 代码

```outline
// 0. 复用案例 C.1 的 Employee；新增 last_review / years_of_service / position / salary 字段
outline Employee = {
  id:               Long,
  name:             String,
  position:         String,
  salary:           Double,
  years_of_service: Int,
  last_review:      { rating: Int, at: Date },
  status:           String,
  department:       Department
};

// 1. 完整闭环：读链筛选候选 → 决策执行 → 触发实体 action
let candidates = employees
  .filter(e -> e.years_of_service >= 5)
  .filter(e -> e.last_review.rating >= 4)
  .order_desc_by(e -> e.last_review.rating)
  .take(10)
  .to_list(); // [Employee]

// 当前运行时入口：实体调用（示意动作为 run）
candidates |> for_each(e -> e.run());

// 等价集合调用写法（由 LazySetValue 逐实体分发）
employees
  .filter(e -> e.years_of_service >= 5)
  .filter(e -> e.last_review.rating >= 4)
  .take(10)
  .run();
```

上面两种写法在运行时都经 `ActionRegistry` 查找 `Employee.run` 并执行，对应单实体与集合终端两条统一分发路径（`MemoEntityValue` / `LazySetValue`）。

### C.7.2 运行轨迹（脱敏）

下面的轨迹展示一次完整闭环的逐阶段事件。`C` 列表示链路累计置信度；其合并方式属于该案例配置，不作为第 7 章一般安全性质。

```
[T+0.00s] LLM 提议：候选筛选链路
  employees                                  C=1.00
  .filter(years_of_service >= 5)             C=0.95   (谓词置信度 0.95)
  .filter(last_review.rating >= 4)           C=0.90   (谓词置信度 0.90)
  .order_desc_by(... .last_review.rating)    C=0.90   (排序不降置信)
  .take(10).to_list()                        C=0.90   (终止算子不降)
  → 10 名候选员工返回，链路 C = 0.90

[T+0.18s] LLM 提议：对候选执行 Employee.run
  action threshold = 0.85
  action policy    = Approval{level=2}

[T+0.18s] 门控检查（参见第 7 章治理模型）
  机制 A：policy → Approval{level=2}  → 送 2 级审批流，状态 = pending
  机制 B：C=0.90 ≥ threshold=0.85    → 置信度满足
  → 合取门控：等待审批人响应（two-key approval）

[T+12.4s] 审批人批准（人工）
  policy → 通过；执行 apply

[T+12.5s] Action 执行（对 candidates[0] = Alice）
  OntologyMutation：Employee#1027 position "Senior" → "Staff"，salary +15%
  RestCall HRIS    /promote        → tx_id = "hris-2026-05-14-001"
  RestCall Payroll /salary-adjust  → tx_id = "pay-2026-05-14-001"
  EventEmit employee.promoted → topic 投递

[T+12.6s] Real-world Handler 订阅（G3）
  Email service：发送通知邮件
  Slack bot   ：在 #hr-announcements 频道发布
  Audit log   ：写入合规审计记录
  各 handler 异步执行（各自的 effect 类型由 OEM 开放扩展声明）

[T+15.2s] Reconcile 回流（G4）
  HRIS 反馈：position 已同步更新（OK）
  Payroll  ：salary_effective_date = 2026-06-01（OK）
  Email    ：邮件投递成功（OK）
  → 本体状态与真实世界一致，无 RECONCILE_CONFLICT

[T+15.3s] LLM 观察新状态
  next query: employees.filter(e -> e.id == 1027).first()
  → can_chain 返回 Employee 字段，position = "Staff"
  → 闭环完成
```

### C.7.3 失败路径示例

下面两条轨迹展示门控拦截与 reconcile 失败的处理。

**门控拦截（置信度不足）**：若候选筛选链路上某一谓词由 LLM 给出较低置信度（例如 `rating >= 4` 改为模糊匹配 `name LIKE "%张%"`，单步置信度 0.6），合并得到 `C = 0.6 < 0.85`，机制 B 不通过：

```
[gate] CONFIDENCE_BELOW_THRESHOLD
       chain confidence = 0.60，required = 0.85
       routed to human review queue (id = REV-2026-05-14-7831)
       LLM prompt 模板：链路置信度 {0.60} 低于阈值 {0.85}，
                       因 "name LIKE \"%张%\"" 在附录 C.8.3 表 C.8-1 中属低置信谓词。
                       建议：使用精确匹配字段（id / employee_no）替代。
```

**Reconcile 冲突（外部已被改写）**：若 Action 触发后、reconcile 到达前，外部 HRIS 系统由人事专员手工调整了 position（不通过本体），reconcile 检测到本体记录与 HRIS 当前快照不一致：

```
[reconcile] RECONCILE_CONFLICT
            entity = Employee#1027
            ontology.position = "Staff"
            hris.position     = "Principal"   (外部修改于 T+13.1s)
            建议动作：
              (a) 由 LLM 在下一轮调用 ReSyncAction 把本体对齐到 HRIS；
              (b) 或由人工裁决冲突源头。
            LLM 在下一轮提问时 can_chain 标注当前实体为 STALE_ENTITY，
            禁止再次对其触发写链 action 直到冲突解决。
```

两条失败轨迹共同体现：闭环的安全性不是单点保证、而是**门控（前）+ effect（中）+ reconcile（后）三段联防**——在所示轨迹中，失败被 GCP/工具错误码分类，LLM 可基于错误模板尝试修复。这是案例观察，不是对全部错误类或全部模型的完备保证。

### C.7.4 与正文章节的对应

C.7 对应第 7 章的 action 语义、decision 生命周期、仿真—审批—实际化边界和 reconcile 回流，并与图 7-1 的状态闭环一致。案例中的置信度聚合和具体错误码是实现配置，不自动上升为一般理论结论。完整可运行位置须在复现 manifest 中按冻结版本核验。

## C.8　四阶段 Agent 协议的完整时序与修复 prompt 模板

本节补充第 6 章 VirtualSet Agent 协议的时序细节与修复 prompt 模板。

### C.8.1 四阶段流水线

```text
                  ┌──────────────────────────────┐
                  │  Phase A: Decision Harvest    │
                  │  从 decision template 提取    │
                  │  本体的语义先验               │
                  └──────────────┬───────────────┘
                                 │
                  ┌──────────────▼───────────────┐
                  │  Phase B: Structural Discovery│
                  │  从 ontology schema 发现可用 │
                  │  实体集合、字段、关系         │
                  └──────────────┬───────────────┘
                                 │
                  ┌──────────────▼───────────────┐
                  │  Phase C: Exploration Eval    │
                  │  + can_chain                  │
                  │  增量构造、运行时获取下一步可  │
                  │  链接成员                     │
                  └──────────────┬───────────────┘
                                 │
                  ┌──────────────▼───────────────┐
                  │  Phase D: Final Eval          │
                  │  完整表达式 + 终止算子 → 结果 │
                  └──────────────────────────────┘
```

**Phase A：Decision Semantic Harvest**　LLM 接收到用户自然语言意图后，首先调用 `DecisionSearchTool`——一个对 `DecisionTemplate` 的语义搜索工具。每个 `DecisionTemplate` 由领域专家事先定义，包含 trigger（触发条件）、exploration_expressions（典型查询表达式）、available_actions（决策候选行动）等。搜索结果给 LLM 提供"该领域专家通常会问什么、用什么表达式"的先验。

**Phase B：Ontology Structural Discovery**　LLM 通过 `GetMembersTool` 查询本体的结构信息——某个实体有哪些字段、哪些关系、哪些行动。这一阶段相当于"看 schema"，但工具化使得 LLM 不需要把整个 schema 塞进 prompt——它只查询当前感兴趣的局部。

**Phase C：Exploration Eval + can_chain**　这是协议的核心阶段。LLM 增量构造 VirtualSet 表达式，每写一段就调用 `EvalExpressionTool` 试运行。该工具不仅执行表达式（如果表达式完整且类型校验通过），还**返回 `can_chain` 列表**——当前表达式结果上可以继续链接的成员集。LLM 只能从 `can_chain.members` 中选择下一步算子或字段。

**Phase D：Final Eval**　当 LLM 判断表达式已完整、并选择了终止算子后，整条 VirtualSet 链路被翻译为 SQL（详见 C.9）并触发实际数据库执行。结果以结构化形式返回，供 LLM 在自然语言回答中引用。

### C.8.2 `can_chain` 运行时投影机制

`EvalExpressionTool` 在收到一个 Outline 表达式后，调用 GCP 推导得到表达式的结果类型 `τ_result`。`can_chain` 是 `τ_result` 上的可访问成员列表，按 OEM 关系递归展开：

```
can_chain(τ_result) = {
    "type": τ_result.describe(),
    "members": [
        { "name": "filter", "kind": "method",
          "signature": "(p: Employee -> Bool) -> VirtualSet<Employee>" },
        { "name": "map", "kind": "method",
          "signature": "<b>(f: Employee -> b) -> VirtualSet<b>" },
        ...
        { "name": "name", "kind": "field", "type": "String" }
    ],
    "is_terminal": false
}
```

`can_chain` 与静态 schema 的关键差异是：它**精确反映当前表达式的"运行时类型"**，而不是某个固定实体的全部成员。`employees` 的 `can_chain` 是 `VirtualSet<Employee>` 的算子集；`employees.first()` 的 `can_chain` 是 `Employee` 的字段集；`employees.first().department` 的 `can_chain` 是 `Department` 的字段与方法；`employees.count()` 的 `can_chain` 是 `Int` 的方法集（链路终结）。

### C.8.3 GCPErrCode → LLM 修复 prompt 模板（完整表）

当 LLM 在 Phase C 产出的表达式触发 GCP 错误时，错误不是直接返回原始 `GCPError.toString()`——而是经过 Agent 层的**模板化**变成针对 LLM 的修复 prompt。下表展示几类典型错误的反馈模板。

**表 C.8-1　GCPErrCode → LLM 修复 prompt 模板**

| GCPErrCode | 反馈模板（精简） |
|---|---|
| `FIELD_NOT_FOUND` | `字段 '{field}' 在类型 {type} 上不存在。可用字段：{members}。是否想用 '{closest}'？` |
| `VARIABLE_NOT_DEFINED` | `变量 '{name}' 未定义。当前作用域可用变量：{vars}。已注册的本体集合：{collections}。` |
| `ARGUMENT_MISMATCH` | `参数 {pos} 期望类型 {expected}，实际为 {actual}。请使用 {suggestion} 或先做类型转换。` |
| `OUTLINE_MISMATCH` | `表达式类型 {actual} 与上下文要求 {expected} 不匹配。OEM 检查失败于 {detail}。` |
| `CONSTRUCT_CONSTRAINTS_FAIL` | `约束链违反：{chain}。具体在 {segment} 处。请调整以满足 {direction}。` |
| `NOT_A_FUNCTION` | `'{expr}' 不可被调用（类型 {type} 不是函数）。当前链路可能已终结。` |
| `OUTLINE_NOT_FOUND` | `实体类型 '{name}' 不存在。已声明实体：{declared}。是否想用 '{closest}'？` |
| `CONFIDENCE_BELOW_THRESHOLD` | `链路置信度 {actual} 低于阈值 {expected}，因 "{predicate}" 属低置信谓词。建议：{alternative}。` |
| `RECONCILE_CONFLICT` | `实体 {entity} 本体状态 {onto_val} 与外部 {ext_val} 不一致。建议：(a) 触发 ReSync；(b) 人工裁决。` |
| `STALE_ENTITY` | `实体 {entity} 已被其它 action 改写，请基于最新状态重试。` |

每个模板的占位符由 `GCPError.message()` 与元数据系统的查询结果填充。模板设计的原则是：**给出错误位置 + 给出可用替代方案 + 给出语义上的最接近候选**——三者结合使 LLM 在下一轮生成时几乎能立即收敛。

### C.8.4 共享 prompt 基座 `WorldSystemContext`

四阶段协议的所有 prompt 模板由 `WorldSystemContext` 统一维护：基础 prompt 框架（world-aware agent 的角色、目标、约束）；三阶段或多阶段 discovery 规则（何时调用哪个 tool）；零幻觉原则（LLM 不允许使用未在 `can_chain` 中出现的成员）；tool-first 原则（LLM 不应直接生成 SQL 或 Cypher，必须通过 VirtualSet 探索式构造）；错误反馈格式约定。

`WorldSystemContext` 是 Entitir / world-one / playground 三处部署点共享的同一份基座——确保不同部署场景下 Agent 行为的一致性。

### C.8.5 收敛条件与失败兜底

四阶段协议在大多数查询上能在 1–3 轮内收敛。收敛条件：Phase D Final Eval 返回非空结果且无错误；或 LLM 主动声明"无法基于当前 schema 构造此查询"。

当重试轮数超过阈值（实验中设为 5 轮）仍未收敛时，Agent 层执行下述兜底策略：（i）把全部失败的中间表达式 + 对应错误打包成"探索日志"返回给用户；（ii）触发"降级 fallback"——切到 Text-to-SQL 基线（虽然准确率低，但能给出"尝试性答案"）；（iii）记录失败案例到失败池，供后续 prompt 调优。

## C.9　GCPToSQL 编译流水线、优化细节与 ORM 对比

本节补充第 6 章 GCPToSQL 编译路径的工程细节。

### C.9.1 编译流水线

GCPToSQL 把 VirtualSet 操作树降低为宿主关系数据库的 SQL。与 LINQ-to-SQL、jOOQ、QueryDSL 等查询编译器相比，本论文关注的是它如何使用 GCP 分析得到的实体、字段、关系方向和路径信息，并在第 6 章规定的支持片段内采取 sound-or-bail 策略。

### C.9.2 N-hop 外键自动 JOIN

VirtualSet 中的关系跳转（例如 `employee.department`）在本体声明时已对应到外键。GCPToSQL 在编译表达式 `e.department.budget` 时：

1. 查询本体元数据，得知 `Employee.department` 对应外键 `Employee.department_id → Department.id`；
2. 生成隐式 `JOIN Department ON Employee.department_id = Department.id`；
3. 把字段访问 `.budget` 翻译为 `Department.budget`。

对多跳查询如 `e.department.manager.email`，GCPToSQL 递归应用上述规则，生成多层 `JOIN`。整个过程对 LLM 与开发者完全透明——他们只看到链式字段访问的简洁语法，底层的 JOIN 推导由编译器完成。

### C.9.3 谓词下推与算子融合

VirtualSet 操作树的特定形态可以被融合为更高效的 SQL。最常见的两类优化是**谓词下推**与**算子融合**。

**谓词下推**：`employees.filter(e -> e.age >= 65).filter(e -> e.status == "active")` 中两个 `filter` 可被合并到单个 `WHERE` 子句：`SELECT * FROM employees WHERE age >= 65 AND status = 'active'`。

**算子融合**：`employees.filter(...).count()` 不需要先获取过滤后的完整行集，可以直接生成：`SELECT COUNT(*) FROM employees WHERE age >= 65 AND status = 'active'`。

`order_by` + `take(n)` 融合为 `ORDER BY ... LIMIT n`；`group_by` + 聚合函数融合为 `GROUP BY ... HAVING ...`。

### C.9.4 等价转换的安全性

GCPToSQL 的优化以观察等价为证明义务：编译后的 SQL 与原表达式在明确的空值、顺序和多重集语义下应一致。类型正确本身不蕴含任意 lowering 优化正确；第 6.4.4 节给出 sound-or-bail 原则，附录 A.8 记录受限模型下的证明义务。

### C.9.5 与既有 ORM 查询编译器的对比

**表 C.9-1　GCPToSQL 与既有方案的对比**

| 维度 | LINQ-to-SQL | jOOQ | QueryDSL | **GCPToSQL** |
|---|---|---|---|---|
| 表达式输入 | C# Expression Tree | jOOQ DSL | QueryDSL DSL | **Outline AST** |
| 类型信息 | C# 编译器 | 代码生成 | 代码生成 | **GCP 推导的 Outline 类型** |
| N-hop JOIN | 依映射配置 | 显式 DSL | 显式 DSL | **在支持的本体关系片段内展开** |
| 谓词下推 | 支持 | 支持 | 支持 | **满足 translator 前提时下推** |
| LLM 友好性 | 弱 | 中 | 中 | **强（与 VirtualSet 一体）** |

GCPToSQL 的特殊之处不在于 JOIN 或谓词下推本身——这些能力在既有查询系统中十分成熟——而在于它接收保留本体 receiver 的 VirtualSet 表达式。GCP 可以在 lowering 前排除部分结构错误，但生成 SQL 是否保持空值、顺序、多重集和聚合语义仍需独立证明与差分测试。

## C.10　Entitir / world-one 平台架构与端到端调用链

本节补充第 5—7 章涉及的 Entitir / world-one 平台调用层次。

### C.10.1 五层数据应用栈与 Entitir 的定位

Entitir 把"AI 提议 / 本体决定"的关系制度化，作为五层数据应用栈的第三层：

```text
┌───────────────────────────────────────────┐
│  应用层（Dashboards / AI Assistants）      │
├───────────────────────────────────────────┤
│  模型层（ML / LLM / Rules / Planning）     │
├───────────────────────────────────────────┤
│  本体层（Entitir：Objects / Relations /    │
│         Actions / Decisions / Authority）  │  ← VirtualSet 在此栖息
├───────────────────────────────────────────┤
│  流水线层（Ingestion / CDC / ETL）         │
├───────────────────────────────────────────┤
│  数据层（Immutable Facts / Versioned Data）│
└───────────────────────────────────────────┘
```

该平台遵循 **“AI may propose, Entitir decides”** 的职责划分：LLM 可以提出查询、推断意图和起草行动，但受控运行时负责类型、权限与执行判定。所有 VirtualSet 表达式在完成相应检查之前不具有执行权；类型通过也不自动授予权限。

### C.10.2 Entitir 核心抽象

Entitir 的本体语言定义了六类核心抽象，VirtualSet 与其中三类直接交互：

**Objects（对象）**：表示真实世界实体（`Employee`、`Laptop`、`Shipment`）。在 Outline 中对应 `outline` 声明，在 VirtualSet 中作为 `<a>` 的具体实例化。

**Attributes（属性）**：实体上的决策相关状态字段。映射为 Outline 实体的字段，被 VirtualSet 的 `filter`、`order_by` 等使用。

**Relationships（关系）**：实体间的有向链接。映射为 VirtualSet 的关系跳转；GCPToSQL 把它翻译为外键 JOIN。

**Actions（行动）**：可能改变世界状态的显式操作，详见第 7 章与附录 C.7。Action 可产生本体或外部副作用，必须结合 precondition、权限、确认和事件轨迹理解。

**Decisions（决策）**：组合的多步行动模板。Decision 由 `DecisionTemplate` 声明，由 `AIPDecisionAgent` 在运行时由 LLM 实例化和执行。

**Authority（授权）**：所有变更必须通过的策略边界。

### C.10.3 AIP 决策层与统一 Tool 集

Entitir 的 `aip` 子模块提供 LLM 与本体世界交互所需的查询、检查和决策工具：

- `DecisionSearchTool`：BM25 搜索 DecisionTemplate
- `GetTemplateDetailsTool`：获取 Decision 完整规范
- `GetMembersTool`：本体结构查询（实体的字段、关系、行动）
- `EvalExpressionTool`：VirtualSet 表达式执行 + `can_chain`
- `WorldSystemContext`：共享 prompt 基座（见 C.8.4）

任何上层调用者——playground、world-one、第三方 Agent——在规范集成下应通过这些 Tool 与 Entitir 交互，而不是直接操作本体内部结构。该约定旨在统一类型守护与错误反馈格式；它不排除错误集成或旁路入口，也不能单独证明生产部署已消除全部绕过。

### C.10.4 world-one AIPP / Agent OS 层

world-one 是构建于 Entitir + Outline 之上的 **Agent OS**——它把"Agent 应用"作为一等抽象，提供 Session、Widget、Skill、Memory 等系统级能力。在 world-one 视角下，VirtualSet × LLM 查询是一种特定形态的 Agent Skill：每个 Skill 声明输入意图与输出形态；Skill 的实现是一段"借助 Entitir AIP Tool 完成的多轮探索流程"；Skill 的执行结果以 Widget 形式呈现给最终用户（表格、图表、自然语言摘要）。

world-one 的 Session 模型支持**跨轮记忆**——前一轮的 VirtualSet 表达式 + 结果可以被下一轮引用，使得"渐进式问答"（"那么这些员工的平均薪资呢？"）成为自然交互形态。

### C.10.5 端到端调用链

一次典型的"自然语言提问 → 数据回答"端到端调用经过下述链路：

1. 用户在 world-one 前端输入自然语言问题；
2. world-one Session 把问题包装为 Skill 调用，转发到 Entitir AIP；
3. Entitir AIP 启动 `AIPDecisionAgent`，依次触发 Phase A–D（C.8.1）；
4. Phase A：`DecisionSearchTool` 检索领域 DecisionTemplate；
5. Phase B：`GetMembersTool` 发现本体结构；
6. Phase C：LLM 增量生成 Outline 表达式，每段经 `EvalExpressionTool` 校验，得到 `can_chain` 与中间结果；
7. Phase D：最终 VirtualSet 表达式被 GCPToSQL 编译为 SQL，在 Entitir 的 `Repository` 上执行；
8. 结果包装为结构化数据，回流到 world-one Widget 层；
9. world-one 渲染结果（表格 / 图表 / 摘要）给用户。

整个流程在所示案例中可在毫秒到秒级完成；结构合法性依赖 GCP/OEM 检查，权限依赖 Entitir policy 入口——二者均受第 6–7 章所述实现边界与旁路约束，不能解读为完备安全证明。
