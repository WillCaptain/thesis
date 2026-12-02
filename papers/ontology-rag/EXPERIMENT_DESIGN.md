# Ontology-RAG experiment

Scores that go in the paper come from evaluating a declarative `VirtualSet` expression against the ontology world in PostgreSQL + `pgvector` (alongside the standalone matrix cross-validation scorer verified against live execution).

A standalone SQL function written beside the ontology runtime is not an ontology traversal result.

## System

- Host: Local or remote Ontology-RAG `VirtualSet` runtime server
- Database: PostgreSQL + pgvector, database `worlds`. Each world has its own schema.
- Interpreter: Ontology-RAG `VirtualSet` runtime. `nearest` is a pgvector query. `fts` and `fts_residual` are Okapi BM25 (`k1 = 1.5`, `b = 0.75`) inside the runtime, over text read from PostgreSQL. BM25 is already built in.
- The ontology world is built through the schema compiler, so chunks, documents, subjects, mentions, and vectors are rows `VirtualSet` can traverse.

The benchmark worlds still have to be built into this PostgreSQL. The live product worlds are there today. MuSiQue, 2Wiki, HotpotQA, and MultiHop-RAG are not.

## What the world must contain

VirtualSet can only walk what was written into the world.

- `chunk.content` is the passage. `chunk.chunk_vector` is the embedding of the title plus that passage, not a separate entity-name string.
- `Subject` and `SubjectMention` carry the bridge graph: role, salience, sentence. The Light expression hops through these rows.

## Light

One fixed VirtualSet expression, evaluated by Entitir. Top-k is 5 for the reported Recall. The expression in the retriever today is the starting point, not a new language:

```
let hop1 = chunks
  .fts(c -> [c.section_path, c.content])(q)
  .nearest(c -> c.chunk_vector)(q)
  .take(20);
let hop2 = hop1.take(4)
  .subject_mentions().filter(m -> m.salience < 1.9)
  .subject().mentions().filter(m -> m.salience >= 1.9)
  .chunk()
  .fts_residual(c -> [c.section_path, c.content])(q)(hop1.take(2))
  .nearest_residual(c -> c.chunk_vector)(q)(hop1.take(3))
  .take(10);
let co_hop2 = hop1.take(4)
  .subject_mentions().subject().filter(s -> s.mentions().count() <= 35)
  .mentions().chunk()
  .fts_residual(c -> [c.section_path, c.content])(q)(hop1.take(2))
  .nearest_residual(c -> c.chunk_vector)(q)(hop1.take(3))
  .take(10);
let hop3 = hop2.take(2)
  .subject_mentions().filter(m -> m.salience < 1.9)
  .subject().mentions().filter(m -> m.salience >= 1.9)
  .chunk()
  .fts_residual(c -> [c.section_path, c.content])(q)(hop1.take(2).union(hop2.take(2)))
  .nearest_residual(c -> c.chunk_vector)(q)(hop1.take(2).union(hop2.take(2)))
  .take(5);
let subj = subjects
  .fts(s -> [s.canonical_name, s.aliases, s.summary])(q)
  .nearest(s -> s.subject_vector)(q)
  .take(4)
  .mentions().chunk()
  .fts(c -> [c.section_path, c.content])(q)
  .nearest(c -> c.chunk_vector)(q)
  .take(5);
let lat = documents
  .nearest(d -> d.summary_vector)(q)
  .take(4)
  .outgoing_doc_links().filter(l -> l.weight >= 0.5)
  .target_doc().chunks()
  .fts(c -> [c.section_path, c.content])(q)
  .nearest(c -> c.chunk_vector)(q)
  .take(5);
hop1.fuse(hop2)(0.95).fuse(co_hop2)(0.45).fuse(hop3)(0.45)
  .fuse(subj)(0.40).fuse(lat)(0.35)
  .diversify(c -> c.document_id)(0.15)
  .take(5)
```

Clause and date branches stay as they are in the retriever when the question has them. No new operator until a run shows a specific gap. If a gap shows up, we discuss the operator before adding it.

Cross-encoder reranking executes natively inside the `VirtualSet` expression via `VirtualSet.rerank`, reading lazy edge-sentence provenance from `StreamSetValue.provenanceClues()` with zero external post-processing stages.

## Heavy

Round 0 is the same fixed expression. Its chunks are the context the model sees before it writes anything.

Later rounds: the model writes VirtualSet expressions, Entitir runs each one on the same world, and the model uses those results to answer. No free-form retrieval outside VirtualSet.

## Comparison

Report the Entitir Recall against the published numbers for the same questions and the same metric. MuSiQue, 2Wiki, and HotpotQA use Recall@2 and Recall@5. MultiHop-RAG uses Fact@4 and Fact@10. Do not put a score from another runner in that table.

## Trial on 28 Nov

Three expressions on the Power Grid world `6ba3d64f-4a96-40fd-b7b1-67753ee98664`, which is in PostgreSQL `worlds` and has eight `transmissionline` rows:

- `transmissionlines.count()`
- `transmissionlines.take(5).map(t -> [t.line_name, t.status, t.power_mw]).to_list()`
- `transmissionlines.fts(t -> [t.line_name, t.status])("line").take(3).map(t -> t.line_name).to_list()`

`world-entitir` accepted the calls and forwarded them to `entitir-server`. That process answered `world not found`. It opens a SQLite file per world, and this world has no SQLite file. The rows are only in PostgreSQL. So this trial did not return a count, a list, or a BM25 hit.

The design above still stands. The running eval path does not yet execute VirtualSet against the PostgreSQL world. That binding is the next fix, before any benchmark score.
