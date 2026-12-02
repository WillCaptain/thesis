# Brick SQL/Stream smoke

24 preregistered samples: {'pass': 24}. All outcomes remain in the denominator.

Normal pushdown (with possible fallback) and forced in-memory execution use the real Entitir runtime. Independent SQL and Python reference operations consume the frozen mapped facts. This tests the mapped fragment, not full RDF/OWL semantic equivalence.

**2026-10-03 context.** Rebuilt disposable workspace from `audits/20260914-readiness/source-snapshot.tar.gz` (build-inputs hash-matched), installed dependency chain offline, generated ontology surefire classpath via `BoolFieldFilterTest`, then ran this sealed smoke. Purpose: close the Ones UI gap where forced-Stream is not exposed on `world_runtime`. Complements live-world pilot `20261003-brick-live-world-pilot` (counts + structural illegal rejects). Still **not formal**: same mapped-fragment limits as run-03/04; no protocol-scale illegal pairing; type-mismatch silent coercion remains an open illegal-class note from Ones.

Source mapping loss is recorded per building in inputs/fixture.json. Timings include un-warmed evaluation and process startup; they are diagnostic only. No formal result, policy validation, resource-bound proof, or unknown-event self-evolution experiment is claimed.
