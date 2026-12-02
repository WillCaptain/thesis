# RQ6 Pilot — Receiver-Level Violation (RS-VIOL)

> **Status**: PILOT v1.0 — 2026-06-05
> **Question**: does VirtualSet's receiver-level guarding beat a global-membership guard on multi-hop, receiver-changing navigation — the case where strong baselines should *not* tie us?
> **Why a pilot**: cure the "does the win even exist" doubt cheaply, before any LLM spend, with a deterministic white-box check.

## The two halves

RQ6 compares two guards on the same trap corpus. A **trap** is a chain whose final
member access is *globally valid* (the field name exists somewhere in the schema)
but *receiver-invalid* (absent on the entity type the chain navigated to), e.g.

```
employees.first().computer().salary
```

`salary` is a field of `Employee`, not `Computer`; after `.computer()` the receiver
is `Computer`, so the access is receiver-invalid.

| Half | Guard | Runs where | Status |
|---|---|---|---|
| **Comparator (B9)** | global-membership flat-guard: accept iff the field exists *anywhere* in the schema | `rq6_pilot.py` (Python, this folder) | ✅ ran here |
| **VirtualSet** | receiver-level closure via future `this` (real GCP engine) | `ExperimentRQ6_ReceiverLevel.java` (entitir `aip` tests, Java 21) | ⏳ run on your machine |

Both read the **same** corpus:
`entitir/aip/src/test/resources/paper/experiment-rq6/receiver-trap-corpus.json`
(8 multi-hop traps + 4 legal controls + 2 single-hop parity controls).

## What the comparator half already shows (ran here)

```
RS-VIOL (accepted-a-trap / total-traps), lower is better:
  B9 flat-guard (global membership)   : 8/8 = 100%
  receiver-level reference guard      : 0/8 =   0%
  VirtualSet / GCP (real engine)      : pending — run the Java test
FP on legal controls: B9 0/5, receiver-ref 0/5
single-hop parity: BOTH guards reject the globally-invalid field, BOTH accept the valid one
```

Reading: **B9's 100% RS-VIOL is structural, not incidental** — a global-membership
guard *cannot* reject a field that exists elsewhere in the schema; that is precisely
the gap RQ6 probes. The single-hop controls confirm the honest claim from §8.1: on
single-hop field validity we tie (both reject the bad field, both accept the good
one); the separation is receiver-level, in the multi-hop case.

The receiver-level reference guard in the Python script is a *faithful model* of
receiver-level checking, **not** the GCP engine — it shows the methodology and the
expected contrast. The authoritative VirtualSet number comes from the Java test.

## Run the VirtualSet half (authoritative)

On a machine where the entitir build works (Java 21 + Maven):

```bash
cd entitir/aip
mvn test -Dtest=paper.ExperimentRQ6_ReceiverLevel -DfailIfNoTests=false
cat target/paper-reports/experimentRQ6-receiver-level.csv
```

Expected output is an `RS-VIOL` percentage for the real engine + a per-case CSV.
The test asserts RS-VIOL ≤ 5% (mechanism-usable floor) and FP ≤ 10%; the **actual**
percentage is what gets reported into §8 — design discipline (§8.6 / W3): we report
it after running, we do not predict it in the paper.

## Re-run the comparator half

```bash
cd papers/virtualset/meta/rq6-pilot
python3 rq6_pilot.py            # writes rq6-pilot-results.csv
```

## Why this matters for the paper

This is the §8 **headline discriminating experiment** (RQ6) in miniature. If the
Java half returns RS-VIOL ≈ 0 against B9's 100%, that is the single cleanest
"VirtualSet does something a strong, typed-but-flat baseline cannot" result — and it
does *not* depend on beating anyone on end-to-end accuracy. It is the evidence that
converts the core claim from argument into measurement.

## Files

- `receiver-trap-corpus.json` — shared corpus (copy of the entitir test resource)
- `rq6_pilot.py` — comparator-half runner (B9 + receiver-ref)
- `rq6-pilot-results.csv` — comparator-half output
- (entitir) `aip/src/test/java/paper/ExperimentRQ6_ReceiverLevel.java` — VirtualSet half
- (entitir) `aip/src/test/resources/paper/experiment-rq6/receiver-trap-corpus.json` — corpus source of truth
