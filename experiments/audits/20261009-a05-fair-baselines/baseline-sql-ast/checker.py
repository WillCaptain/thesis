#!/usr/bin/env python3
"""A05 SQL AST checker baseline (fair comparison stub).

Checks a *lowered SQL string* against the shared policy intent. This is not
Entitir AuthorizationPlan and must not author independent_oracle labels.
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

PACK = Path(__file__).resolve().parents[1]
POLICY = json.loads((PACK / "shared-policy-intent.json").read_text())


def check(role: str, sql: str) -> dict:
    s = sql.lower().strip()
    deny_reason = None
    if role == "none" or role.endswith("after_revoke"):
        deny_reason = "missing_or_revoked_principal"
    elif role == "equipment_only" and re.search(r"\bpoint\b", s):
        deny_reason = "ontology:Point"
    elif role == "field_denied" and "kind" in s and re.search(r"\bpoint\b", s):
        deny_reason = "field:Point.kind"
    elif role == "edge_denied" and (
        "join" in s and "equipment" in s or "equipment_id" in s
    ):
        deny_reason = "edge:Point.equipment"
    elif role == "sink_denied" and (
        s.startswith("select ") and "count(" not in s and "sum(" not in s
    ):
        # Approximate: non-aggregate SELECT * / column lists as entity_row export
        if "select *" in s or re.search(r"select\s+[\w.,\s]+\s+from\s+point", s):
            deny_reason = "sink:entity_row"

    return {
        "role": role,
        "sql": sql,
        "decision": "deny" if deny_reason else "allow",
        "reason": deny_reason,
        "baseline": "sql_ast",
        "asymmetry": [
            "Operates on SQL text, not Outline AST spans",
            "Sink heuristic is dialect-approximate",
            "Cannot see Entitir VirtualSet operators before lowering",
        ],
    }


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--role", required=True)
    ap.add_argument("--sql", required=True)
    args = ap.parse_args()
    print(json.dumps(check(args.role, args.sql), indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
