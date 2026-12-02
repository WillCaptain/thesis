# Eval world + 50-question corpus (for accuracy review)

> Source: `entitir/aip/src/test/java/paper/ExperimentA_Corpus.java`. This is the in-repo world the EX@1 harness runs against.

## Ontology (3 entities, 2 reverse edges)

JSON definitions (`ontologyDefinitions()`) — equivalent Outline shape:

```
Company    { name: String,  <departments : [Department] (reverse) }
Department { name: String, budget: Number, company: Company, <employees : [Employee] (reverse) }
Employee   { name: String, position: String, salary: Number, years_of_service: Int,
             status: String, department: Department }
```

Top-level collections: `companies : VirtualSet<Company>`, `departments : VirtualSet<Department>`, `employees : VirtualSet<Employee>`.

Edges: `employee.department()` → Department; `department.company()` → Company; reverse `company.departments()`, `department.employees()`.

## Seed data

- **3 companies**: TechCorp(1), MediaCorp(2), GlobalCorp(3)
- **6 departments**: R&D(1, $2M, TechCorp), Sales(2, $1M, MediaCorp), Marketing(3, $500K, MediaCorp), Finance(4, $800K, GlobalCorp), HR(5, $300K, TechCorp), Operations(6, $600K, TechCorp)
- **30 employees** across the 6 depts (R&D 8, Sales 6, Marketing 4, Finance 5, HR 3, Operations 4). Positions: Engineer/Manager/Director/Specialist/Analyst/Coordinator. Status: active/on_leave/terminated. Salary $55K–$220K, years_of_service 1–15.

Notable for question design: status has 3 values (active/on_leave/terminated); salaries cluster around 100K (q05 boundary); one Director earns 220K (q47 boundary >200K); 14 employees have ≥5 yrs service.

## The 50 questions (NL → canonical VirtualSet expr)

### SIMPLE_FILTER_COUNT (8)
- q01 "How many employees are in the R&D department?" → `employees.filter(e -> e.department().name == "R&D").count()`
- q02 "How many employees are in Sales?" → `…name == "Sales").count()`
- q03 "How many active employees are there?" → `employees.filter(e -> e.status == "active").count()`
- q04 "How many managers does the company have?" → `employees.filter(e -> e.position == "Manager").count()`
- q05 "How many employees earn more than 100,000?" → `employees.filter(e -> e.salary > 100000).count()`
- q06 "How many employees have at least 5 years of service?" → `…e.years_of_service >= 5).count()`
- q07 "How many terminated employees are there?" → `…e.status == "terminated").count()`
- q08 "How many engineers does the company have?" → `…e.position == "Engineer").count()`

### FILTER_TO_LIST (8) — gold = entity-id SET
- q09 "List all employees in R&D." → `employees.filter(e -> e.department().name == "R&D").to_list()`
- q10 "List all managers." → `…e.position == "Manager").to_list()`
- q11 "List employees on leave." → `…e.status == "on_leave").to_list()`
- q12 "List employees with salary above 150,000." → `…e.salary > 150000).to_list()`
- q13 "List all employees in Finance." → `…name == "Finance").to_list()`
- q14 "List employees with 10 or more years of service." → `…years_of_service >= 10).to_list()`
- q15 "List all directors." → `…e.position == "Director").to_list()`
- q16 "List all departments with budget over 700,000." → `departments.filter(d -> d.budget > 700000).to_list()`

### AGGREGATION (8)
- q17 "Average salary in R&D?" → `…name == "R&D").avg(e -> e.salary)`
- q18 "Total budget across all departments?" → `departments.sum(d -> d.budget)`
- q19 "Highest salary in the company?" → `employees.max(e -> e.salary)`
- q20 "Sum of all manager salaries?" → `…"Manager").sum(e -> e.salary)`
- q21 "Average years of service across all employees?" → `employees.avg(e -> e.years_of_service)`
- q22 "Lowest salary in Sales?" → `…"Sales").min(e -> e.salary)`
- q23 "Highest salary in Marketing?" → `…"Marketing").max(e -> e.salary)`
- q24 "Total salary of all active employees?" → `…"active").sum(e -> e.salary)`

### MULTI_HOP (8) — traverse employee→department→company
- q25 "How many employees work in departments under TechCorp?" → `employees.filter(e -> e.department().company().name == "TechCorp").count()`
- q26 "List all departments belonging to MediaCorp." → `departments.filter(d -> d.company().name == "MediaCorp").to_list()`
- q27 "How many departments does TechCorp have?" → `departments.filter(d -> d.company().name == "TechCorp").count()`
- q28 "Average salary of employees in MediaCorp?" → `employees.filter(e -> e.department().company().name == "MediaCorp").avg(e -> e.salary)`
- q29 "How many engineers are in TechCorp companies?" → `…e.position == "Engineer" && e.department().company().name == "TechCorp").count()`
- q30 "Total budget of TechCorp's departments?" → `departments.filter(d -> d.company().name == "TechCorp").sum(d -> d.budget)`
- q31 "Which company is the Finance department part of?" → `departments.filter(d -> d.name == "Finance").first().company()`
- q32 "How many managers work in TechCorp?" → `…"Manager" && …company().name == "TechCorp").count()`

### SORT_LIMIT (8) — gold = ordered entity-id LIST
- q33 "Top 5 employees by salary, descending." → `employees.order_desc_by(e -> e.salary).take(5).to_list()`
- q34 "Top 3 departments by budget, descending." → `departments.order_desc_by(d -> d.budget).take(3).to_list()`
- q35 "Top 10 longest-serving employees." → `employees.order_desc_by(e -> e.years_of_service).take(10).to_list()`
- q36 "Bottom 5 lowest-paid employees." → `employees.order_by(e -> e.salary).take(5).to_list()`
- q37 "Top 3 employees in Sales by salary, descending." → `…"Sales").order_desc_by(e -> e.salary).take(3).to_list()`
- q38 "Top 5 R&D employees by years of service, descending." → `…"R&D").order_desc_by(e -> e.years_of_service).take(5).to_list()`
- q39 "First employee by id (lowest id)." → `employees.order_by(e -> e.id).first()`
- q40 "Top 3 managers by years of service." → `…"Manager").order_desc_by(e -> e.years_of_service).take(3).to_list()`

### COMPOUND (10)
- q41 "Active R&D employees with ≥5 yrs service, by salary desc, top 3." → `…"R&D" && e.status == "active" && e.years_of_service >= 5).order_desc_by(e -> e.salary).take(3).to_list()`
- q42 "Average salary of managers." → `…"Manager").avg(e -> e.salary)`
- q43 "Number of active managers earning more than 140,000." → `…"Manager" && e.status == "active" && e.salary > 140000).count()`
- q44 "How many active engineers are in R&D?" → `…"R&D" && e.position == "Engineer" && e.status == "active").count()`
- q45 "Top 5 highest-paid active employees." → `…"active").order_desc_by(e -> e.salary).take(5).to_list()`
- q46 "Total payroll for active employees in TechCorp departments." → `…"active" && …company().name == "TechCorp").sum(e -> e.salary)`
- q47 "Does any employee have salary above 200,000?" → `employees.filter(e -> e.salary > 200000).exists()`
- q48 "Does any active employee have less than 1 year of service?" → `…"active" && e.years_of_service < 1).exists()`
- q49 "Average salary of active employees in Finance." → `…"Finance" && e.status == "active").avg(e -> e.salary)`
- q50 "Top 3 R&D employees by salary desc among those with 5+ yrs service." → `…"R&D" && e.years_of_service >= 5).order_desc_by(e -> e.salary).take(3).to_list()`

## Levers to improve accuracy (review targets)

1. **Output shape (just fixed):** FILTER_TO_LIST/SORT_LIMIT golds are entity-id sets/lists; the agent was projecting name-structs (no id) → strict-scored wrong though rows were right. Fix = prompt now requires `.to_list()` on entities or `"id": e.id` in projections.
2. **Schema metadata:** the world has NO `__synonyms__`/`__description__`/`__hint__`. Adding them (e.g. "headcount"→count intent, "payroll"→sum salary, position/status value lists) would directly help the agent pick the right field/operation. This is the biggest untapped accuracy lever and is a clean paper ablation.
3. **Ordering:** SORT_LIMIT needs exact order; set-correct scoring credits order-insensitively. Worth checking whether the agent gets order right (order_desc_by + take).
4. **Model:** all of the above measured on DeepSeek-chat; a frontier model lifts the base rate.
