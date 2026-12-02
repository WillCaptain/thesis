#!/usr/bin/env python3
"""Structural validation for A05 fair-baseline prep pack."""
from __future__ import annotations

import csv
import json
import sys
from pathlib import Path

PACK = Path(__file__).resolve().parents[1] / "audits" / "20261009-a05-fair-baselines"


def main() -> int:
    policy = json.loads((PACK / "shared-policy-intent.json").read_text())
    cat = json.loads((PACK / "task-catalog.json").read_text())
    assert policy["roles"] and policy["policy_intents"]
    assert cat["task_count"] == len(cat["tasks"]) >= 8
    rows = list(csv.DictReader((PACK / "oracle-sheet.csv").open()))
    assert len(rows) == cat["task_count"]
    blank = sum(1 for r in rows if not (r.get("independent_oracle") or "").strip())
    for req in [
        PACK / "baseline-rls" / "postgres-policies.sql",
        PACK / "baseline-sql-ast" / "checker.py",
        PACK / "baseline-combined" / "run_combined.py",
        PACK / "asymmetry.md",
    ]:
        assert req.is_file(), req
    print(f"A05 pack structurally valid; independent_oracle blank={blank}/{len(rows)}")
    return 2 if blank else 0


if __name__ == "__main__":
    sys.exit(main())
