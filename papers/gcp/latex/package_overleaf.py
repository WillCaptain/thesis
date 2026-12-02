#!/usr/bin/env python3
"""Create a source-only, Overleaf-ready GCP manuscript archive."""

from __future__ import annotations

from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile


HERE = Path(__file__).resolve().parent
PAPER = HERE.parent
OUTPUT = PAPER / "GCP-overleaf.zip"

ROOT_FILES = ("main.tex", "abstract.tex", "refs.bib")
FIGURES = (
    "fig-01-two-phase.tex",
    "fig-02-constraint-geometry.tex",
    "fig-03-bidirectional.tex",
    "fig-04-receiver-preserving-this.tex",
)

README = """# GCP Overleaf package

Compile `main.tex` with pdfLaTeX.

The archive is source-only: it contains the assembled manuscript, bibliography,
and four native TikZ figures. No generated PDF or auxiliary build files are
included.

Authoritative figure sources are under `figures/`.
"""


def main() -> None:
    required = [HERE / name for name in (*ROOT_FILES, "body.tex")]
    required += [PAPER / "figures" / name for name in FIGURES]
    missing = [path for path in required if not path.exists()]
    if missing:
        raise RuntimeError(
            "Missing generated/source files:\n  " + "\n  ".join(map(str, missing))
        )

    body = (HERE / "body.tex").read_text().replace(
        r"\input{../figures/", r"\input{figures/"
    )

    with ZipFile(OUTPUT, "w", ZIP_DEFLATED) as archive:
        for name in ROOT_FILES:
            archive.write(HERE / name, name)
        archive.writestr("body.tex", body)
        archive.writestr("README.md", README)
        for name in FIGURES:
            archive.write(PAPER / "figures" / name, f"figures/{name}")

    print(OUTPUT)


if __name__ == "__main__":
    main()
