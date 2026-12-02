# 6. The AIP Loop

```{=latex}
\begin{figure}[t]
\centering
\resizebox{\linewidth}{!}{%
\begin{tikzpicture}[
  font=\small,
  loopstep/.style={draw, rounded corners=2pt, fill=gray!5, minimum width=3.1cm, minimum height=0.82cm, align=center},
  loopcheck/.style={draw, rounded corners=2pt, fill=gray!5, minimum width=2.4cm, minimum height=0.82cm, align=center},
  loopout/.style={draw, rounded corners=2pt, fill=gray!5, minimum width=2.9cm, minimum height=0.78cm, align=center},
  loopnote/.style={draw=gray!70, dashed, thin, rounded corners=2pt, fill=gray!10, text=gray!75, minimum width=2.8cm, minimum height=0.62cm, align=center, font=\scriptsize},
  arr/.style={-{Latex[length=2.2mm]}, thick}
]
\node[loopstep] (prompt) at (0,0) {Prompt\\world code + question\\evidence + values};
\node[loopstep, right=0.75cm of prompt] (gen) {Generate\\complete VirtualSet\\expression};
\node[loopcheck, right=0.85cm of gen] (gcp) {GCP\\type check};
\node[loopstep, above=1.05cm of gcp] (repair) {Repair regenerate\\token error + candidates\\$r \le 2$};
\node[loopcheck, right=0.95cm of gcp] (lazy) {lazy\\accept?};
\node[loopstep, below=1.05cm of lazy] (vote) {Draw more samples\\vote by denotation\\$K=3$};
\node[loopstep, right=0.95cm of lazy] (exec) {Execute\\GCP2SQL or\\GCP2Stream};
\node[loopcheck, right=0.95cm of exec] (conf) {confidence\\check};
\node[loopstep, above=1.05cm of conf] (retry) {Seeded retry\\$n=1$};
\node[loopout, right=0.9cm of conf] (ans) {Answer\\or guarded action};
\draw[arr] (prompt) -- (gen);
\draw[arr] (gen) -- (gcp);
\draw[arr] (gcp) -- node[above, font=\scriptsize] {clean} (lazy);
\draw[arr] (gcp.north) -- node[right, font=\scriptsize] {error} (repair.south);
\draw[arr] (repair.west) .. controls +(left:1.2cm) and +(up:1.0cm) .. (gen.north);
\draw[arr] (lazy) -- node[above, font=\scriptsize] {83\%} (exec);
\draw[arr] (lazy.south) -- node[right, font=\scriptsize] {suspicious} (vote.north);
\draw[arr] (vote.east) -- (exec.south);
\draw[arr] (exec) -- (conf);
\draw[arr] (conf) -- node[above, font=\scriptsize] {ok} (ans);
\draw[arr] (conf.north) -- node[right, font=\scriptsize] {low} (retry.south);
\draw[arr] (retry.west) .. controls +(left:1.0cm) and +(up:1.0cm) .. (exec.north);
\node[loopnote, below=0.42cm of prompt] (n1) {zero-shot both arms};
\node[loopnote, below=0.42cm of gcp] (n2) {904 first-shot clean\\41 one repair\\127 two repairs};
\node[loopnote, below=0.42cm of exec] (n3) {one accepted candidate\\is executed};
\end{tikzpicture}}
\caption{The shipped LLM-facing generation loop. The control flow is deliberately simple:
the substrate supplies the guard, bounded repair handles type failures, and lazy voting is
used only when the first result is suspicious. The measured repair counts are from the
deepseek-chat machinery audit on the 1,072-question evaluation split.}
\label{fig:8}
\end{figure}
```

This section describes the LLM-facing loop that turns a natural-language question into an
executed, type-clean VirtualSet expression. The loop is not the contribution; the substrate
makes the loop meaningful. Because GCP can reject an expression before execution and §5 gives
type-clean reads a result-or-overflow contract, the loop can remain simple: context, one-shot
generation, GCP check and repair, execution, lazy voting, and confidence.

## 6.1 The loop

**Context.** The model receives a deliberately layered prompt:

1. the **System Outline**, shared across worlds, declares the VirtualSet algebra —
   chain/grouping/aggregate/terminal operators and their shared type rules;
2. the **Global Recipe**, shared non-authoritative guidance, specifies complete-expression
   form, evidence use, answer shape, repair discipline, and terminal selection;
3. the live **World Outline**, specific to one ontology world, declares collections, entity
   fields, typed edges, actions, glossary/description metadata, and stored-value samples where
   supplied; and
4. the **World Recipe**, non-authoritative per-world guidance, records local naming,
   aggregation-grain, and answer-shape conventions.

The request then adds the question, benchmark/deployment evidence, and value dictionary. The
two Outline layers are authoritative program text: GCP checks the complete emitted expression
against the live World Outline. Recipes may help the model choose a semantically appropriate
legal expression, but cannot make an invented field, edge, receiver, or action legal. Schema
linking is therefore an ordinary act of reading a program, and the same outline text the model
reads is the text the type checker enforces. The evaluation's recipes are frozen, disclosed, and
ablated (§8); they are not a hidden type channel.

**One-shot generation.** The model writes the complete expression in one round. There is no
per-operator interaction in this operating point; §6.2 measures when per-step scaffolding
matters and when it does not.

**GCP check and bounded repair.** GCP infers the whole expression against the live world. Any
error-severity finding — a hallucinated field or edge, or a misapplied operator — triggers
regeneration seeded with token-anchored findings. For member-access failures, the message names
the offending lexeme and carries the receiver's legal-member closure, so the repair prompt
contains both the mistake and the alternatives. The budget is r = 2 regenerations. Inference
findings trigger regeneration; they do not suppress execution of a type-clean read. Measured on
the 1,072 held-out questions (§8-bis R3), 84.3% produce a type-clean, executable expression on
the first generation, and nearly all of the remainder surface one within the two-round budget.

**Execution.** The type-clean expression executes once — GCP2SQL for the compilable majority,
GCP2Stream for the complex tail (§5) — producing a scalar, list, entity result, or explicit
overflow.

**Lazy voting and confidence.** A first pass whose outcome is suspicious — empty, errored,
type-rejected, or repaired — triggers up to two further independent samples (K = 3); agreement
of two executed result denotations accepts. Voting is on results, never on text: rejections and
errors cannot "agree", so two failures cannot vote a failure into an answer. Finally, a
result-blind verifier re-derives the required query from the question and compares it to the
emitted expression item by item. It gates one seeded retry (n = 1) and surfaces confidence to
the caller. The verifier is blind to the executed result because a plausible-looking number is
the silent-wrong-number trap of §2.

Two asymmetries shaped these budgets. First, detection and repair are different problems: an
inference error is an objective, token-specific slip the model usually corrects from the
message, but a semantic diagnosis often reflects a knowledge gap in the generator. The loop
therefore spends retries on inference errors and uses semantic verification for confidence.
Second, the semantic verdict must not suppress execution: a type-clean read proceeds to the
execution stage, and the verdict drives only confidence and the seeded retry.

## 6.2 Construction modes: what the scaffold is for

The loop above is the *one-shot* operating point. The substrate also supports an
*incremental* mode in which the model extends the chain one operator at a time and, after
each step, receives the receiver's `can_chain` closure — the set of members and operators
legal on the *current* receiver type. The closure is receiver-level, not global: after
`employees.filter(...).computer().first()` the legal members are `Computer`'s, so a field
that exists elsewhere in the schema is rejected *here*. (On single-hop field validity a
flat-schema guard performs identically; the receiver-level distinction bites only on
multi-hop, receiver-changing navigation, and we are explicit that this — not single-hop
hallucination — is where typed navigation separates from global-vocabulary guards.)

Which mode a model needs is a capability question, and we measured it as a 2×2 over
generator strength × construction mode (27 held-out questions across nine query categories,
25 well-posed, EX@1; single runs, so accuracy differences within ~±12 points are noise):

| | incremental (per-step closure) | one-shot |
|---|:---:|:---:|
| deepseek-chat (mid-tier) | 88% · 367 s | 84% · 297 s |
| deepseek-reasoner (strong) | 96% · 786 s | 92% · 399 s |

Three findings are robust. First, the dominant lever is substrate genericity, not construction
mode: on a pre-fix engine the same protocol scored 72%; after false rejections were eliminated,
every cell sits in a tight 84–96% band. The precondition for one-shot construction is a type
checker that does not wrongly reject correct expressions, established by an LLM-free sweep with
zero inference false rejections across 6,004 canonical expressions over all 166 evaluation
schemas. Second, for capable generators the mode is accuracy-neutral but latency-decisive:
one-shot roughly halves wall-clock by replacing per-operator round trips with one call. Third,
the scaffold has a capability floor: a genuinely weak generator scores 8% in one-shot mode
with the full schema in front of it. The same substrate therefore supports both regimes behind
one switch.

## 6.3 What is deliberately not in the loop

The loop makes no claim to orchestration novelty, and two richer designs we prototyped are not
part of the evaluated system. A six-phase interactive protocol remains a target design; its
load-bearing primitive — receiver-level closure rejection — is already present in the shipped
loop. A finer type-error taxonomy is also future engineering: the engine today emits one
member-access code whose payload, offending lexeme plus receiver closure, already carries what
repair needs. We state both as directions rather than claims; every measured number in §8 is
produced by the loop of §6.1.

The next section turns to the write chain: what happens when the same expression language
carries an action instead of a question.
