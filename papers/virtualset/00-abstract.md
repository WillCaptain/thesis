# VirtualSet: Typed Ontology Worlds as an LLM Generation Target for Grounded Queries and Guarded Decisions

## Title (v1.0)

**VirtualSet: Typed Ontology Worlds as an LLM Generation Target for Grounded Queries and Guarded Decisions**

Alternates:
- "VirtualSet: A Typed, Sound World Interface for LLM Data Retrieval and Decision Execution"
- "Typed Worlds, Not SQL: Sound LLM Data Access with VirtualSet"

## Abstract (v1.0, ~270 words)

Large language models increasingly read enterprise data and act on it. SQL gives a late error
signal: a hallucinated field or relation may still parse, execute, and return a plausibly wrong
answer, while a wrong write cannot be graded by execution because the effect is already real.
We present **VirtualSet**, the data interface of a typed ontology world platform, as a live,
receiver-typed generation target for LLMs. Instead of SQL strings, the model emits set
expressions over an entity–edge world. GCP inference checks these dynamic-language emissions
before execution, and future `this` preserves the concrete receiver type through fluent
collection chains, so invalid fields, edges, receivers, and actions become token-anchored type
errors rather than database effects.

Type-clean reads execute by a SQL fast path or by bounded stream execution; the two paths are
empirically parity-pinned over the exercised operator-composition space, returning a result or
an explicit overflow. The same expression substrate carries decisions: actions execute first in
the simulated world under the same guard, and world-change events are actualized only through
external approval.

On BIRD, SQL's home turf, we lift relational schemas into typed worlds and compare the full
VirtualSet target system against direct SQL with the construct model, evidence,
value dictionary, zero-shot condition, timeout envelope, and execution grader held constant. On
a 1,072-question evaluation split frozen before the reported runs, VirtualSet answers 67.5%
versus 63.5% for glossary-matched direct SQL equipped with repair and voting (+4.0 points;
McNemar exact p = 0.00117) with deepseek-reasoner. This is a system comparison: the
VirtualSet arm repairs from pre-execution typed diagnostics, while SQL repairs from
post-execution database feedback. The diagnostic WELL-POSED tier, which removes mechanically
clear gold defects, preserves the comparison at 69.8% versus 65.8%. The result is not a claim of
a large text-to-SQL leap; it shows that the typed target remains competitive and statistically
ahead on SQL's home turf while providing the pre-execution semantics needed for decisions. A
full-corpus failure analysis finds no engine mis-computation of a type-clean expression;
residual errors are model semantics or gold defects. On the write chain, a 30-body guard sanity
corpus intercepts 20/20 hallucinated action bodies with zero false positives. VirtualSet is
deployed in production, and the anonymized artifact contains the substrate, both evaluation
arms, and the run ledger.

## Keywords (v1.0)

ontology platform · typed query language · LLM code generation · text-to-SQL alternative ·
sound query compilation · type-guarded actions · agentic data access · VirtualSet · Outline

## ACM CCS Concepts (≤3)

- Information systems → Data management systems → **Query languages**
- Computing methodologies → Artificial intelligence → Natural language processing
- Software and its engineering → **Software safety**
