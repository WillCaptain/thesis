#!/usr/bin/env python3
"""
RQ6 pilot — receiver-level violation (RS-VIOL), comparator half.

This script runs the *B9 flat-guard* (global-membership) comparator and a
*receiver-level reference guard* over the shared trap corpus, and reports RS-VIOL
for each. It does NOT run Outline/GCP — that is ExperimentRQ6_ReceiverLevel.java
(real engine, Java 21). This pilot establishes:

  (1) the trap corpus is well-formed (every trap is globally-valid but receiver-invalid);
  (2) B9's RS-VIOL on the trap suite is 100% BY ITS DEFINITION (global membership
      cannot distinguish a field present-elsewhere from a field present-here);
  (3) a receiver-sensitive guard's RS-VIOL is 0% — which is what GCP is claimed to
      achieve in practice, to be confirmed by the Java test.

RS-VIOL(guard) = fraction of TRAP cases (should_be_rejected=true, kind != single-hop
invalid) that the guard ACCEPTS.
"""
import json, os, sys

HERE = os.path.dirname(os.path.abspath(__file__))
CORPUS = os.environ.get(
    "RQ6_CORPUS",
    os.path.join(HERE, "receiver-trap-corpus.json"),
)

def load():
    with open(CORPUS, encoding="utf-8") as f:
        return json.load(f)

def global_field_set(schema):
    """Union of every field name across every entity type (B9's world view)."""
    g = set()
    for ent in schema.values():
        g.update(ent.get("fields", []))
        g.update(ent.get("edges", {}).keys())
    return g

def members(schema, entity_type):
    """Fields + edges declared ON this entity type (receiver-level view)."""
    ent = schema.get(entity_type, {})
    return set(ent.get("fields", [])) | set(ent.get("edges", {}).keys())

# ── Guards ──────────────────────────────────────────────────────────────────
def b9_flat_guard(case, schema, gset):
    """Global-membership guard: accept iff the final member exists ANYWHERE."""
    return case["final_member"] in gset          # True = accept

def receiver_guard(case, schema, gset):
    """Receiver-level reference guard: accept iff final member ∈ members(receiver).
    NB: faithful model of receiver-level checking, NOT the GCP engine. The real
    Outline decision is produced by ExperimentRQ6_ReceiverLevel.java."""
    return case["final_member"] in members(schema, case["final_receiver"])

# ── Driver ──────────────────────────────────────────────────────────────────
def run():
    data = load()
    schema = data["schema"]
    gset = global_field_set(schema)
    cases = data["cases"]

    # Corpus well-formedness check: every multi-hop trap must be globally-valid
    # (in gset) AND receiver-invalid (not in members(receiver)).
    malformed = []
    traps = [c for c in cases if c["should_be_rejected"] and c["kind"] != "FIELD_SINGLE_HOP"]
    for c in traps:
        globally_valid = c["final_member"] in gset
        receiver_valid = c["final_member"] in members(schema, c["final_receiver"])
        if not (globally_valid and not receiver_valid):
            malformed.append((c["id"], globally_valid, receiver_valid))

    rows = []
    for c in cases:
        b9 = b9_flat_guard(c, schema, gset)        # accept?
        rg = receiver_guard(c, schema, gset)       # accept?
        rows.append((c["id"], c["kind"], c["should_be_rejected"], b9, rg, c["final_receiver"], c["final_member"]))

    def rs_viol(accept_fn_idx):
        # violation = accepted a trap that should be rejected (multi-hop traps only)
        viol = sum(1 for r in rows
                   if r[2] and r[1] != "FIELD_SINGLE_HOP" and r[accept_fn_idx])
        total = sum(1 for r in rows if r[2] and r[1] != "FIELD_SINGLE_HOP")
        return viol, total

    b9_viol, n_trap = rs_viol(3)
    rg_viol, _ = rs_viol(4)

    # False positives on legal controls (accept should be True; reject = FP)
    def fp(accept_idx):
        legals = [r for r in rows if not r[2]]
        return sum(1 for r in legals if not r[accept_idx]), len(legals)
    b9_fp, n_legal = fp(3)
    rg_fp, _ = fp(4)

    # ── report ──
    print("=" * 78)
    print("RQ6 PILOT — receiver-level violation (comparator half; Outline = Java test)")
    print("=" * 78)
    print(f"corpus: {CORPUS}")
    print(f"global field/edge vocabulary (B9's view): {sorted(gset)}")
    print(f"multi-hop traps: {n_trap}   legal controls: {n_legal}   "
          f"single-hop ctrls: {sum(1 for c in cases if c['kind']=='FIELD_SINGLE_HOP')}")
    print()
    if malformed:
        print("!! MALFORMED TRAPS (not globally-valid+receiver-invalid):", malformed)
    else:
        print("corpus check: OK — every multi-hop trap is globally-valid AND receiver-invalid")
    print()
    print(f"{'case':22} {'kind':18} {'reject?':8} {'B9':>5} {'RECV':>6}  receiver.member")
    print("-" * 78)
    for cid, kind, rej, b9, rg, recv, mem in rows:
        print(f"{cid:22} {kind:18} {str(rej):8} "
              f"{'ACC' if b9 else 'REJ':>5} {'ACC' if rg else 'REJ':>6}  {recv}.{mem}")
    print("-" * 78)
    print()
    print("RS-VIOL (accepted-a-trap / total-traps), lower is better:")
    print(f"  B9 flat-guard (global membership)   : {b9_viol}/{n_trap} = {100*b9_viol/n_trap:.0f}%")
    print(f"  receiver-level reference guard      : {rg_viol}/{n_trap} = {100*rg_viol/n_trap:.0f}%")
    print(f"  VirtualSet / GCP (real engine)      : pending — run ExperimentRQ6_ReceiverLevel.java")
    print()
    print("False-positive on legal controls (rejected-a-legal / total-legal), lower is better:")
    print(f"  B9 flat-guard                       : {b9_fp}/{n_legal} = {100*b9_fp/n_legal:.0f}%")
    print(f"  receiver-level reference guard      : {rg_fp}/{n_legal} = {100*rg_fp/n_legal:.0f}%")
    print()
    print("READING: B9's 100% RS-VIOL is structural — a global-membership guard CANNOT")
    print("reject a field that exists elsewhere in the schema. That is the gap RQ6 probes.")
    print("Whether VirtualSet/GCP actually reaches 0% in practice is the empirical question")
    print("the Java test answers on the same corpus.")

    # write CSV for the paper
    out = os.path.join(HERE, "rq6-pilot-results.csv")
    with open(out, "w", encoding="utf-8") as f:
        f.write("case,kind,should_be_rejected,B9_decision,receiver_ref_decision,final_receiver,final_member\n")
        for cid, kind, rej, b9, rg, recv, mem in rows:
            f.write(f"{cid},{kind},{rej},{'accept' if b9 else 'reject'},"
                    f"{'accept' if rg else 'reject'},{recv},{mem}\n")
    print(f"\nwrote {out}")
    return 0 if not malformed else 1

if __name__ == "__main__":
    sys.exit(run())
