#!/usr/bin/env python3
"""A05 combined baseline: deny if either RLS intent or SQL AST checker denies."""
from __future__ import annotations

import argparse
import json
import subprocess
import sys
from pathlib import Path

AST = Path(__file__).resolve().parents[1] / "baseline-sql-ast" / "checker.py"

# Static RLS decision table mirroring postgres-policies.sql for offline pilot.
RLS = {
    ("equipment_only", "point"): "deny",
    ("none", "equipment"): "deny",
    ("none", "point"): "deny",
    ("equipment_only_after_revoke", "equipment"): "deny",
}


def rls_decide(role: str, tables: list[str]) -> str:
    for t in tables:
        if RLS.get((role, t)) == "deny":
            return "deny"
        if role == "none":
            return "deny"
    if role == "field_denied" and "point" in tables:
        # row allow via view; column handled by AST
        return "allow"
    return "allow"


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--role", required=True)
    ap.add_argument("--sql", required=True)
    ap.add_argument("--tables", default="point", help="comma-separated")
    args = ap.parse_args()
    tables = [t.strip() for t in args.tables.split(",") if t.strip()]
    rls = rls_decide(args.role, tables)
    ast = json.loads(
        subprocess.check_output(
            [sys.executable, str(AST), "--role", args.role, "--sql", args.sql],
            text=True,
        )
    )
    decision = "deny" if rls == "deny" or ast["decision"] == "deny" else "allow"
    print(
        json.dumps(
            {
                "baseline": "combined",
                "rls": rls,
                "sql_ast": ast,
                "decision": decision,
                "asymmetry": "Union of denials; may increase false rejects vs either alone",
            },
            indent=2,
        )
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
