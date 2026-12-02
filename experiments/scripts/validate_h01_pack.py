#!/usr/bin/env python3
"""Structural validation for H01 representation-drift task pack."""
from __future__ import annotations
import json
import sys
from pathlib import Path

PACK = Path(__file__).resolve().parents[1] / "audits" / "20261007-h01-representation-drift"

def main() -> int:
    cat = json.loads((PACK / "task-catalog.json").read_text())
    proto = json.loads((PACK / "protocol-freeze.json").read_text())
    base = json.loads((PACK / "baselines.json").read_text())
    assert cat["logical_task_count"] == 20
    assert cat["execution_slot_count"] == 60
    assert len(cat["classes"]) == 10
    assert proto["denominator"]["executions"] == 60
    assert {c["id"] for c in base["conditions"]} == {"C_multi", "C_schema", "C_outline"}
    for t in cat["tasks"]:
        assert len(t["executions"]) == 3
        assert {e["condition"] for e in t["executions"]} == {"C_multi", "C_schema", "C_outline"}
        assert all(e["status"] == "not_run" for e in t["executions"])
    print("H01 pack structurally valid:", PACK)
    return 0

if __name__ == "__main__":
    sys.exit(main())
