#!/usr/bin/env python3
"""Freeze R02 denominator after validate_r02_labels.py returns 0."""
from __future__ import annotations

import csv
import json
import sys
from collections import Counter
from datetime import datetime, timezone
from pathlib import Path

PACK = Path(__file__).resolve().parents[1] / "audits" / "20261007-r02-compat-labels"
VOCAB = {"compatible", "breaking", "unsupported", "needs_discussion"}


def main() -> int:
    from validate_r02_labels import main as validate

    rc = validate()
    if rc != 0:
        print("Refuse freeze: validate_r02_labels.py failed.", file=sys.stderr)
        return rc

    rows = list(csv.DictReader((PACK / "label-sheet.csv").open()))
    by_source: dict[str, Counter] = {"real": Counter(), "synthetic": Counter()}
    by_label = Counter()
    disputes = []
    for r in rows:
        lab = r["independent_label"].strip()
        src = "real" if r["change_id"].startswith("REAL-") else "synthetic"
        by_source[src][lab] += 1
        by_label[lab] += 1
        if (r.get("dispute") or "").strip().lower() in {"true", "1", "yes"}:
            disputes.append(
                {
                    "change_id": r["change_id"],
                    "independent_label": lab,
                    "adjudication": (r.get("adjudication") or "").strip(),
                }
            )

    denom = {
        "captured_at_utc": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "task": "R02",
        "status": "denominator_frozen",
        "human_input_required": False,
        "label_vocab": sorted(VOCAB),
        "counts": {
            "real": sum(by_source["real"].values()),
            "synthetic": sum(by_source["synthetic"].values()),
            "total_change_units": len(rows),
            "by_label": dict(by_label),
            "by_source_and_label": {k: dict(v) for k, v in by_source.items()},
            "rq4_denominator_excluding_unsupported": len(rows) - by_label.get("unsupported", 0),
            "needs_discussion_remaining": by_label.get("needs_discussion", 0),
        },
        "disputes": disputes,
        "forbidden_oracle": "WorldCompileService / promote success must not author independent labels",
        "inputs": {
            "label_sheet": "label-sheet.csv",
            "real_changes": "real-changes.jsonl",
            "synthetic_mutations": "synthetic-mutations.jsonl",
        },
    }
    if denom["counts"]["needs_discussion_remaining"]:
        print(
            "WARNING: needs_discussion remains; adjudicate before formal R04.",
            file=sys.stderr,
        )
    out = PACK / "denominator-frozen.json"
    out.write_text(json.dumps(denom, indent=2, ensure_ascii=False) + "\n")
    print("Wrote", out)
    return 0


if __name__ == "__main__":
    sys.exit(main())
