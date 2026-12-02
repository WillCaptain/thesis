#!/usr/bin/env python3
"""Validate R02 label-sheet.csv after independent raters fill labels."""
from __future__ import annotations

import csv
import json
import sys
from collections import Counter
from pathlib import Path

PACK = Path(__file__).resolve().parents[1] / "audits" / "20261007-r02-compat-labels"
VOCAB = {"compatible", "breaking", "unsupported", "needs_discussion"}
CONF = {"high", "medium", "low", ""}


def load_ids(path: Path) -> list[str]:
    return [json.loads(line)["change_id"] for line in path.read_text().splitlines() if line.strip()]


def main() -> int:
    sheet = PACK / "label-sheet.csv"
    real_ids = load_ids(PACK / "real-changes.jsonl")
    syn_ids = load_ids(PACK / "synthetic-mutations.jsonl")
    expected = real_ids + syn_ids

    rows = list(csv.DictReader(sheet.open()))
    ids = [r["change_id"] for r in rows]
    errors: list[str] = []
    if ids != expected:
        errors.append(f"row order/ids mismatch: got {len(ids)} expected {len(expected)}")
        missing = [i for i in expected if i not in ids]
        extra = [i for i in ids if i not in expected]
        if missing:
            errors.append(f"missing {missing[:5]}{'...' if len(missing) > 5 else ''}")
        if extra:
            errors.append(f"extra {extra[:5]}")

    labels = Counter()
    blank = 0
    for r in rows:
        lab = (r.get("independent_label") or "").strip()
        if not lab:
            blank += 1
            continue
        if lab not in VOCAB:
            errors.append(f"{r['change_id']}: invalid label {lab!r}")
        else:
            labels[lab] += 1
        rater = (r.get("independent_rater_id") or "").strip()
        if lab and not rater:
            errors.append(f"{r['change_id']}: labeled but missing independent_rater_id")
        conf = (r.get("confidence") or "").strip()
        if conf and conf not in CONF:
            errors.append(f"{r['change_id']}: invalid confidence {conf!r}")
        dispute = (r.get("dispute") or "").strip().lower()
        if dispute in {"true", "1", "yes"} and not (r.get("adjudication") or "").strip():
            if lab != "needs_discussion":
                errors.append(f"{r['change_id']}: dispute=true needs adjudication or needs_discussion")

    print(f"R02 sheet rows={len(rows)} blank_independent={blank} labeled={sum(labels.values())}")
    print("label counts:", dict(labels))
    if blank:
        print(f"PENDING: {blank} rows still need independent_label (R02 incomplete).")
        return 2 if not errors else 1
    if errors:
        print("ERRORS:")
        for e in errors:
            print(" -", e)
        return 1
    print("OK: all rows labeled; ready for freeze_r02_denominator.py")
    return 0


if __name__ == "__main__":
    sys.exit(main())
