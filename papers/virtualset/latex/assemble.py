#!/usr/bin/env python3
"""Assemble the VirtualSet manuscript: markdown sections -> latex/body.tex (via pandoc).

Idempotent; run from papers/virtualset/. Figure markers `**[FIGURE N HERE — caption (draft: ...)]**`
become placeholder figure environments with the caption; the owner replaces placeholders
with TikZ/pgfplots per FIGURES.md.
"""
import re, subprocess, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SECTIONS = [
    "01-intro.md", "02-motivation.md", "03-background.md", "04-virtualset.md",
    "05-gcptosql.md", "06-agent-loop.md", "07-deployment.md",
    "08-evaluation.md", "08b-results.md", "09-related.md", "10-conclusion.md",
]

FIG_RE = re.compile(r"\*\*\[FIGURE (\w+) HERE — (.*?)\s*\(draft: FIGURES\.md Fig\.\s*([\w.]+)\)\]\*\*")

def figure_block(m):
    num, caption, fig = m.group(1), m.group(2), m.group(3)
    caption = caption.replace("\n", " ")
    for ch, esc in [("_", "\\_"), ("&", "\\&"), ("%", "\\%"), ("#", "\\#")]:
        caption = caption.replace(ch, esc)
    return (
        "```{=latex}\n"
        "\\begin{figure}[t]\\centering\n"
        f"\\fbox{{\\parbox{{0.9\\linewidth}}{{\\centering\\vspace{{2em}}[Figure {fig} — see FIGURES.md]\\vspace{{2em}}}}}}\n"
        f"\\caption{{{caption}}}\\label{{fig:{fig.replace('.','-')}}}\n"
        "\\end{figure}\n"
        "```\n"
    )

def main():
    body_md = []
    for name in SECTIONS:
        text = (ROOT / name).read_text()
        text = FIG_RE.sub(figure_block, text)
        body_md.append(text)
    merged = "\n\n".join(body_md)
    (ROOT / "latex" / "body.md").write_text(merged)
    subprocess.run(
        ["pandoc", "-f", "markdown+smart", "-t", "latex", "--natbib",
         "--top-level-division=section", "--wrap=preserve", "--no-highlight",
         "-o", str(ROOT / "latex" / "body.tex"), str(ROOT / "latex" / "body.md")],
        check=True)
    print("wrote latex/body.tex")

if __name__ == "__main__":
    main()
