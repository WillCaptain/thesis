#!/usr/bin/env python3
"""Score R04 system_outcome_sheet against R02 independent labels (no label invention)."""
from __future__ import annotations

import csv
import json
import sys
from collections import Counter
from pathlib import Path

R02 = Path(__file__).resolve().parents[1] / "audits" / "20261007-r02-compat-labels"
R04 = Path(__file__).resolve().parents[1] / "audits" / "20261009-r04-pilot-prep"


def main() -> int:
    frozen = R02 / "denominator-frozen.json"
    if not frozen.is_file():
        print("Need denominator-frozen.json (run freeze_r02_denominator.py).", file=sys.stderr)
        return 2
    outcome = R04 / "system-outcome-sheet.csv"
    if not outcome.is_file():
        print("Need system-outcome-sheet.csv from R04 harness.", file=sys.stderr)
        return 2

    indep = {
        r["change_id"]: (r.get("independent_label") or "").strip()
        for r in csv.DictReader((R02 / "label-sheet.csv").open())
    }
    rows = list(csv.DictReader(outcome.open()))
    confusion: Counter[tuple[str, str]] = Counter()
    scored = 0
    skipped = 0
    for r in rows:
        cid = r["change_id"]
        sys_lab = (r.get("system_label") or "").strip()
        gold = indep.get(cid, "")
        if not gold or gold == "unsupported" or gold == "needs_discussion":
            skipped += 1
            continue
        if not sys_lab or sys_lab == "not_run":
            skipped += 1
            continue
        confusion[(gold, sys_lab)] += 1
        scored += 1

    agree = sum(v for (g, s), v in confusion.items() if g == s)
    report = {
        "task": "R04_score",
        "scored": scored,
        "skipped": skipped,
        "agreement": (agree / scored) if scored else None,
        "confusion_gold_system": {f"{g}->{s}": v for (g, s), v in sorted(confusion.items())},
        "note": "system_label is engine/harness output; never back-fill independent_label",
    }
    out = R04 / "score-vs-independent.json"
    out.write_text(json.dumps(report, indent=2) + "\n")
    print(json.dumps(report, indent=2))
    return 0


if __name__ == "__main__":
    sys.exit(main())
