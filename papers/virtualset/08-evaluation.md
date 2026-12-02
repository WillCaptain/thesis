# 8. Evaluation

The evaluation answers one question under a controlled system comparison: **with the construct
model, natural-language question, BIRD evidence, value dictionary, zero-shot condition,
timeout/concurrency envelope, and execution grader held constant, does the VirtualSet target
system outperform direct SQL generation?** The compared systems differ in the LLM-facing target
and in the machinery that target enables. VirtualSet emits a typed expression against a lifted
ontology world and can use GCP repair, lazy voting, and confidence retry; the baseline emits a
single SQLite statement against a textual schema. Glossary metadata and convention recipes are
also disclosed as system affordances of the VirtualSet arm. This is a system comparison, and
the asymmetries are audited below rather than hidden. The write chain is evaluated separately
(§7): actions cannot be graded by executing them, which is precisely why their guarantees act
before execution.

This section reports the design **as executed**. The evaluation was pre-registered in an
earlier, broader form; §8.6 records the deviation, and the full pre-registration is preserved
verbatim in supplementary material S1. The empirical claims themselves are reported in
§8-bis; no result outside §8-bis is used as a competing headline.

## 8.1 Benchmark and arms

**Benchmark.** BIRD dev [@li-bird-2023]: 1,534 questions over 11 relational databases, each
question paired with an external-knowledge *evidence* string. BIRD is deliberately chosen as
an **adversarial proxy**: it is SQL's home turf — relational schemas, SQL-shaped questions,
gold SQL — and it is harder than its predecessors (dirty data, mis-declared schemas,
evidence-dependent semantics). If the typed world wins here, where every structural
convention favors the incumbent target, the comparison cannot be attributed to a benchmark
chosen to flatter the system.

**Arms.** The *substrate arm* generates a VirtualSet expression over the lifted world (§8.2);
the expression is GCP-type-checked, repaired on type error within a fixed budget, executed by
GCP2SQL (with the GCP2Stream fallback for the non-compilable tail), and its result graded.
The *direct-SQL arm* generates a SQLite statement from a textual `CREATE TABLE` schema; the
statement is executed against the same database and its result graded by the identical
pipeline. Both arms share the construct model, the per-question evidence string, a
per-column distinct-value dictionary (identical 50-value cap on both sides), the zero-shot
condition, the concurrency and timeout envelope, and the grader. The substrate arm additionally
receives the lifted world's schema-as-code representation, BIRD's official column glossaries,
and frozen convention recipes (§8.2); the SQL arm receives the textual `CREATE TABLE` schema.
Grading is execution accuracy (EX@1): denotation comparison of the returned result multiset
against the gold SQL's result.

**One concrete BIRD case.** To make the target-system difference visible, consider
`student_club` q1451 ("Among the members who incurred expenses in more than one event, who
paid the most amount?"). In the run log, the direct-SQL arm generated:

```sql
SELECT m.first_name, m.last_name, SUM(e.cost) AS total_spent
FROM member m
JOIN expense e ON m.member_id = e.link_to_member
JOIN budget b ON e.link_to_budget = b.budget_id
WHERE m.member_id IN (
    SELECT e2.link_to_member
    FROM expense e2
    JOIN budget b2 ON e2.link_to_budget = b2.budget_id
    GROUP BY e2.link_to_member
    HAVING COUNT(DISTINCT b2.link_to_event) > 1
)
GROUP BY m.member_id
ORDER BY total_spent DESC
LIMIT 1
```

The SQL target forces the model to synthesize the join graph, nested grouping condition,
aggregation grain, ordering key, and projection shape in one string. The substrate arm
generated the navigation-level intent instead:

```text
members
  .filter(m -> m.expenses().map(e -> e.budget().event().event_id)
                         .distinct().count() > 1)
  .order_desc_by(m -> m.expenses().sum(e -> e.cost))
  .take(1)
  .map(m -> ["member_id": m.member_id,
             "first_name": m.first_name,
             "last_name": m.last_name])
  .to_list()
```

The type checker validates each receiver transition (`Member → Expense → Budget → Event`)
before execution. This case takes the stream path because the expression contains nested
per-member aggregation; the captured evaluation emits a bounded sequence of SQL probes
rather than asking the LLM to write the whole relational program. The trace has the following
shape: materialize members, follow each member's `expense` edge, compute the distinct event
count through `budget`, then rank candidates by total spending.

```sql
SELECT * FROM member  /* materialize */

SELECT * FROM expense
WHERE link_to_member = ?  /* edge: Member.expenses */

SELECT COUNT(*) FROM (
  SELECT DISTINCT (
    SELECT b.link_to_event
    FROM budget b
    WHERE b.budget_id = expense.link_to_budget)
  FROM expense
  WHERE link_to_member = ?
)

-- repeated under the stream interpreter for candidate members, then:
SELECT SUM(cost) FROM expense
WHERE link_to_member = 'rec4BLdZHS2Blfp4v'
```

This run returns `Sacha Harrison` with member id `rec4BLdZHS2Blfp4v`. The point is not that
VirtualSet always lowers to shorter SQL; it is that the LLM writes a typed, checkable
navigation program while the substrate chooses the execution strategy — single SQL where the
chain is translatable, stream interpretation where per-entity semantics are clearer.

**Reference environment.** All executions ran on a single Apple M2 machine (8 cores, 8 GB);
databases are local SQLite; construct-model calls are remote API calls to DeepSeek, so
latency figures reflect provider round-trips, not local compute.

## 8.2 The relational→world lift, and exactly what the worlds contain

BIRD schemas are lifted **mechanically** into typed ontology worlds: primary keys are pinned
to source values, declared foreign keys become typed edges (with value remap for
non-PK-target FKs), undeclared-but-conventional FKs are inferred (`<table>`, `<table>_id`
naming), multi-FK columns keep their raw names so a many-FK table remains navigable, and raw
`_ref` fields preserve SQL's ability to filter dangling keys. The lift is
evaluation-enabling in its own right: several BIRD databases mis-declare their schemas
(european_football_2's `Match.country_id`/`league_id` are real FKs absent from
`dev_tables.json`), and without recovery whole question classes are unanswerable.

Because curated metadata could confound a narrow target-language reading, we state
exhaustively what the lifted worlds contain beyond mechanical structure. (i) A per-column
**glossary** built from BIRD's own `database_description` CSVs — benchmark-provided metadata,
not authored by us. This is the one grounding input the original SQL arm's prompt did not
carry (it receives schema, value dictionary, and evidence); we disclose the asymmetry rather
than hide it, and therefore do not describe the experiment as isolating the generation target
from all other affordances. BIRD's official baselines conventionally consume the same CSVs, so
the glossary is benchmark-native rather than hand-authored by us. We therefore also run a
glossary-matched SQL audit (§8.5) and use that glossary-on comparison, with SQL-side repair
and voting in the final arm, when answering the metadata/machinery-symmetry objection.
(ii) A per-world **convention recipe** (answer-shape rules such as "project the asked
columns"), the only hand-authored content in the pipeline — disclosed and ablated to noise
in §8-bis R4. (iii) An auto-extracted **value dictionary**, symmetric with the SQL arm's.
The §4.5 curation mechanism (`__hint__`/`__synonyms__`) is **not used**: no lifted world
carries a hand-written hint. The margin is therefore earned without the curation machinery
that §4.5 makes available to native worlds.

## 8.3 Protocol: split, frozen configuration, grading tiers

**Split.** The 1,534 questions are partitioned into a 462-question development/tuning slice
and a **1,072-question evaluation split**. Every final-configuration decision — prompt
composition, recipe content, voting policy, repair budget, the few-shot exclusion — was made
on the tuning slice and frozen before the reported runs; evaluation-split questions never
contributed an exemplar, a recipe rule, or a prompt change. (§8.4 discloses the two
qualifications this statement needs.)

**Frozen configuration, both arms.** Both arms are **zero-shot**: no few-shot exemplars are
active in the reported runs. The condition matrix separates what is held constant from what is
part of the compared systems:

| condition | substrate arm | direct-SQL arm |
|---|---|---|
| Same: construct model | deepseek-reasoner for the claim of record; deepseek-chat as the earlier checkpoint | same model as substrate in each pair |
| Same: natural-language input | BIRD question + external-knowledge evidence | same BIRD question + same evidence |
| Same: few-shot exemplars | off | off |
| Same: value grounding | auto-extracted per-column value dictionary, 50-value cap | same value dictionary, same cap |
| Same: official glossary source | BIRD `database_description` metadata lifted into the world outline | same BIRD `database_description` metadata rendered as SQL-native `table.column` descriptions |
| Same: grading/envelope | EX@1 execution grader, same timeout/concurrency envelope | same grader and envelope |
| Different: schema/metadata | schema-as-code world outline plus frozen convention recipe | textual `CREATE TABLE` schema; no repair-specific type metadata |
| Different: generation machinery | one-shot generation, GCP type-check, r = 2 repair, K = 3 lazy voting, n = 1 confidence retry | K = 3 SQL generation, r = 2 repair from SQLite execution feedback, denotation voting; no pre-execution type checker |

**Prompt-layer accounting.** The substrate prompt has four layers (§6): a shared **System
Outline** declaring the VirtualSet algebra; a shared **Global Recipe** for non-authoritative
generation guidance; the per-database **World Outline** containing the lifted ontology schema,
official glossary metadata, and value samples; and a per-database **World Recipe** containing
frozen local conventions. Only the two Outlines are type authority. Recipes can guide a semantic
choice among legal expressions but cannot authorize a symbol absent from the World Outline. The
official glossary source and value dictionary are matched in the SQL prompt; recipes remain a
disclosed system affordance, were frozen on the development slice, and are ablated in §8-bis
R4. Thus the evaluation does not present recipe guidance as an unmeasured type-system benefit.

The asymmetries in schema/metadata and machinery are deliberate properties of the executed
systems and are confronted directly in §8.5 and §8-bis R1.

**Grading tiers.** Both arms are scored under mechanical gold-defect accounting carried over
from the Spider campaign that motivated it (§8.7). **STRICT** counts every question against
gold as-is and is the headline, common-denominator metric. **WELL-POSED** removes questions
whose gold a DB-decidable classifier proves defective; it is reported only as a diagnostic
tier to separate system error from benchmark error. For the final BIRD reasoner audit, the
defect classifier is applied once per benchmark item, before arm outcomes are considered, so
the WELL-POSED denominator is shared by VirtualSet and SQL. WELL-POSED is still not used for
paired statistical comparison; McNemar's exact test is computed on the STRICT paired
per-question outcomes.

## 8.4 Development history and freeze discipline

Honest accounting of what was tuned on what requires disclosing two facts.

*First, the evaluation split is held out with respect to the final configuration, not virgin
to the project.* Before the campaign of record, a development campaign (per-case ledger,
self-consistency experiments, engine-soundness search; full record in supplementary S2) had
executed overlapping portions of BIRD dev — including questions that later fell in the
evaluation split — under superseded configurations. Its durable products are generic:
engine soundness fixes (each regression-gated and none question-specific), the mechanical
gold-defect classifier family, and the convention recipes (ablated to noise, §8-bis R4). No
per-question artifact — exemplar, rule, or fix keyed to a specific question — survives from
those runs into the final system. A differential oracle
(re-evaluating every failure with SQL pushdown disabled, in-memory semantics as reference)
reported zero pushdown/in-memory divergences at the end of that campaign, which is what
justified freezing the engine.

*Second, three engine fixes landed during the chat-pair evaluation campaign itself*, each
diagnosed from evaluation-split failure triage: a harness scheduling-starvation defect that forfeited
end-of-run questions, FK-edge inference for undeclared conventional FKs, and a guard against
a multi-FK column-name collision that corrupted one world's edge navigation. All three are
generic substrate/lift repairs (none references a question), and the three affected databases were
re-run whole: the chat evaluation-split total moved from 696/1072 (first pass, +35 questions,
p = 0.026) to 711/1072 (+50, p = 9.6×10⁻⁴), with one rerun adopted although it scored
*lower*. We disclose the fold-in rather than bury it. The claim-of-record VirtualSet run
(§8-bis R1) is the cleaner deepseek-reasoner run: **724/1072**, run once after all fixes, with
no post-run modification of any kind. The paper-facing SQL comparison is the corrected
glossary-matched SQL audit with repair/voting (**681/1072**), because it exposes the same
official BIRD glossary source to the SQL prompt and gives SQL the machinery available without a
type substrate. The final SQL machinery run covers the full 1,072-question split with K = 3
voting and r = 2 execution-feedback repair. The chat pair remains as an earlier checkpoint and
machinery audit.

## 8.5 Baseline symmetry

The substrate arm carries machinery the SQL arm does not: a pre-execution type-check with
bounded repair, and lazy result voting. It also carries benchmark-provided column glossaries
inside the lifted schema representation and frozen convention recipes. We therefore report the
main system comparison against direct SQL and also run a glossary-matched SQL audit with
SQL-side repair/voting, so the metadata/machinery-symmetry question is answered using a
glossary-on, machinery-on SQL prompt rather than a glossary-free single-shot one.

The *why* is that pre-execution repairability is a property of the target, not a bolt-on:
a typed expression yields a structured, token-anchored error **before** any execution — a
signal that free-form SQL text does not possess (its first error signal is the database's,
after execution). Comparing "typed target with the loop its type system enables" against
"untyped target as-is" is comparing the two targets as deployed systems, which is the paper's
claim. It is, however, not the same as claiming the *model* constructs better expressions per
attempt, nor that metadata exposure is identical. We therefore make the asymmetry audit
explicit in §8-bis R1: the clean-first-shot subset isolates questions where both arms spend
one construct-model call in the instrumented chat checkpoint; the SQL-invalid count
upper-bounds what an execution-error retry could recover; and the repair/voting tail is
reported separately rather than folded into an unexplained aggregate. For metadata/machinery
symmetry, the corrected glossary-matched SQL audit gives the SQL prompt the same official BIRD
`database_description` source, rendered as compact SQL-native `table.column` descriptions, and
adds the SQL-side machinery available without a type substrate: K = 3 generation, r = 2 repair
from SQLite execution feedback, and denotation voting. It reaches **681/1072 (63.5%)**, while
the glossary-on VirtualSet run remains **724/1072 (67.5%)**. Thus the paper-facing audit is
**glossary-on vs glossary-on and machinery-on vs machinery-on**; the remaining difference is
the target's error signal, since VirtualSet repairs from pre-execution typed diagnostics while
SQL repairs only from post-execution database feedback.

## 8.6 Deviation from the pre-registered design

The pre-registered design (supplementary S1) specified Spider + KQA Pro as headline corpora,
a three-vendor model matrix, nine baselines including TypeChat and a typed-codegen client,
a developer study, and two discriminating experiments (receiver-level guarding on multi-hop
trap queries; live-schema consistency under ontology evolution). What was executed is
narrower: BIRD as the single headline benchmark, a two-model DeepSeek pair, and direct SQL
as the single baseline. BIRD replaced Spider as headline deliberately — it is harder,
evidence-dependent, and the current de-facto standard, and our Spider campaign found it
saturated (§8.7) — but the substitution, the dropped baselines, and the unexecuted
discriminating experiments are deviations, not refinements, and we record them as such. The
two unexecuted experiments defend the *idea* (receiver-level vs global-membership guarding;
live schema vs build-time snapshot) rather than the measured claim, and remain future work.

## 8.7 Robustness corpus: Spider

Before BIRD, the full Spider dev set [@yu-spider-2018] (1,034 questions) was run under the
same paired protocol with deepseek-reasoner on both arms. The result is not the headline
because Spider is now saturated — the same model's raw SQL reaches 80.7% under the official
evaluator — but it is an important external-validity check: the direction and size of the
effect are consistent with BIRD on a different benchmark family.

| Spider dev, deepseek-reasoner | VirtualSet | direct SQL | margin |
|---|---:|---:|---:|
| STRICT | 840/1034 (81.2%) | 792/1034 (76.6%) | +48 (+4.6 pt) |
| WELL-POSED | 840/930 (90.3%) | 792/930 (85.2%) | +5.2 pt |
| ADJUSTED | 840/900 (93.3%) | 792/900 (88.0%) | +5.3 pt |

On the ADJUSTED 900-question clean set, the paired direction is 59 VirtualSet-only wins
versus 11 SQL-only wins.

The Spider campaign also produced two methodological assets used by the BIRD evaluation.
First, a gold-defect census found 104/1,034 Spider golds (10.1%) mechanically provable as
defective, concentrated in one corrupted database. The WELL-POSED row above removes those 104
clear defects; ADJUSTED additionally removes 30 detector ambiguities, yielding the 900-question
clean set. This motivated the STRICT/WELL-POSED/ADJUSTED tiering of §8.3. Second, the campaign
was an adversarial engine-soundness search. Its
endpoint — no surviving miscompilation in any batch residual — is the substrate property that
BIRD later confirmed at scale (§8-bis R2).

## 8.8 Threats to validity

**Baseline machinery asymmetry.** The strongest threat, addressed by disclosure and
decomposition (§8.5, §8-bis R1-bis) rather than by a symmetric rerun; self-consistency is known
to lift SQL generation too, so the voting component in particular must be read against the
clean-first-shot margin.

**Single benchmark family, single model vendor.** BIRD is one benchmark; both construct
models are DeepSeek models. The margin appears in both checkpoints (§8-bis R1/R1-bis), which
kills a per-checkpoint artifact but not a vendor-level one; Spider (different distribution,
same direction, §8.7) is the second corpus. A cross-vendor replication remains open.

**Development-history contact.** Parts of the evaluation split were executed under
superseded configurations during development (§8.4); the mitigations are the generic-only
survival rule, the recipe ablation, and the untouched replication run.

**Gold quality.** BIRD gold contains defects; the tiers handle them symmetrically and
mechanically, and the margin is stable across tiers (§8-bis R6).

**Lift correctness.** An unfaithful lift would corrupt the substrate arm's data. The lift is
mechanical and published; a 200-question stratified faithfulness audit across all 11
databases found row-level parity, and every engine suspect in the failure sweep was probed
against database ground truth (§8-bis R2).

**Run-to-run variance.** Generation is stochastic; repeated identical-configuration runs on
the tuning slice put per-database variation at ±3–4 questions, the band used to interpret
per-database margins (§8-bis R1).
