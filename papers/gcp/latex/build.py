#!/usr/bin/env python3
"""Assemble the GCP Markdown sources into an ACM TOPLAS Overleaf submission."""

from __future__ import annotations

import re
import subprocess
import sys
import zipfile
from pathlib import Path


HERE = Path(__file__).resolve().parent
PAPER = HERE.parent
ROOT = PAPER.parents[1]

CHAPTERS = [
    "01-intro.md",
    "02-background.md",
    "03-oem.md",
    "04-gcp.md",
    "05-receiver-preserving-this.md",
    "06-paradigm.md",
    "07-applications.md",
    "08-evaluation.md",
    "09-related.md",
    "10-conclusion.md",
    "appendix-a.md",
    "appendix-b.md",
]

BIB_SOURCES = [
    HERE / "manual-refs.bib",
    ROOT / "refs" / "refs.bib",
    ROOT / "papers" / "legacy" / "refs.bib",
    ROOT / "papers" / "virtualset" / "IS" / "refs.bib",
    ROOT / "papers" / "virtualset" / "latex" / "refs.bib",
]

BIB_ALIASES = {
    "aiken-wimmers-1993": "aiken1993type",
    "bierman-typescript": "bierman2014understanding",
    "canning-1989": "canning1989fbounded",
    "cardelli-bounded": "cardelli1985understanding",
    "liskov-wing": "liskov1994behavioral",
    "luo-chatkbqa": "luo2024chatkbqa",
    "milner-1978": "milner1978theory",
    "mycroft-1980": "mycroft1984polymorphic",
    "pep-544": "pep544",
    "picard-2021": "scholak-picard-2021",
    "pierce-records": "pierce2002types",
    "pierce-turner-2000": "pierce2000local",
    "pottier-remy-2005": "pottier2005essence",
    "reflexion": "shinn2023reflexion",
    "self-refine": "madaan2023selfrefine",
    "siek-taha-2006": "siek2006gradual",
    "synchromesh": "poesia-synchromesh",
    "willard-2023-outlines": "willard2023outlines",
}

# Math atoms for formal expressions (no surrounding $).
MATH_ATOMS = {
    "𝕋": r"\mathbb{T}",
    "ℱ": r"\mathcal{F}",
    "τ": r"\tau",
    "σ": r"\sigma",
    "ρ": r"\rho",
    "α": r"\alpha",
    "ε": r"\varepsilon",
    "Γ": r"\Gamma",
    "Σ": r"\Sigma",
    "π": r"\pi",
    "γ": r"\gamma",
    "λ": r"\lambda",
    "≼": r"\preceq",
    "≽": r"\succeq",
    "⊔": r"\sqcup",
    "⊓": r"\sqcap",
    "⊕": r"\oplus",
    "⊤": r"\top",
    "⊥": r"\bot",
    "∈": r"\in",
    "∉": r"\notin",
    "∀": r"\forall ",
    "∃": r"\exists ",
    "∨": r"\lor",
    "⊆": r"\subseteq",
    "⊑": r"\sqsubseteq",
    "⊒": r"\sqsupseteq",
    "∪": r"\cup",
    "∩": r"\cap",
    "⊢": r"\vdash",
    "⊨": r"\models",
    "▹": r"\triangleright",
    "≃": r"\simeq",
    "≠": r"\neq",
    "≡": r"\equiv",
    "⟨": r"\langle ",
    "⟩": r"\rangle ",
    "→": r"\to",
    "⇒": r"\Rightarrow",
    "⇓": r"\Downarrow",
    "↦": r"\mapsto",
    "↔": r"\leftrightarrow",
    "⇔": r"\Leftrightarrow",
    "⟺": r"\Longleftrightarrow",
    "←": r"\leftarrow",
    "…": r"\ldots ",
    "⋯": r"\cdots ",
    "·": r"\cdot ",
    "×": r"\times ",
    "≤": r"\leq",
    "≥": r"\geq",
    "¬": r"\neg",
    "⋀": r"\bigwedge",
    "⋁": r"\bigvee",
    "⋯": r"\cdots",
    "ᵢ": r"_i",
    "ᵣ": r"_r",
    "ₖ": r"_k",
    "ₙ": r"_n",
    "₀": r"_0",
    "₁": r"_1",
    "₂": r"_2",
    "₃": r"_3",
    "₄": r"_4",
    "₅": r"_5",
    "₆": r"_6",
    "₇": r"_7",
    "₈": r"_8",
    "₉": r"_9",
}

CODE_SYMBOLS = {
    "𝕋": "T",
    "ℱ": "F",
    "τ": "tau",
    "σ": "sigma",
    "ρ": "rho",
    "α": "alpha",
    "ε": "epsilon",
    "Γ": "Gamma",
    "Σ": "Sigma",
    "π": "pi",
    "≼": "<:",
    "≽": ":>",
    "⊔": "join",
    "⊓": "meet",
    "⊕": "merge",
    "⊤": "TOP",
    "⊥": "BOTTOM",
    "∈": "in",
    "∉": "not-in",
    "∀": "forall",
    "∃": "exists",
    "∨": "or",
    "⊆": "subseteq",
    "⊑": "info<=",
    "⊒": "info>=",
    "∪": "union",
    "⊢": "|-",
    "⊨": "|=",
    "▹": "|>",
    "≃": "~=",
    "⟨": "<",
    "⟩": ">",
    "→": "->",
    "⇒": "=>",
    "↦": "|->",
    "↔": "<->",
    "⇔": "<=>",
    "⟺": "<=>",
    "⇓": "=>",
    "…": "...",
    "ᵢ": "_i",
    "ᵣ": "_r",
    "ₖ": "_k",
    "ₙ": "_n",
    "─": "-",
    "│": "|",
    "└": "+--",
    "├": "|--",
    "←": "<-",
    "λ": "lambda",
    "γ": "gamma",
    "∎": "QED.",
    "□": "QED.",
    "∩": "intersect",
    "≠": "!=",
    "≡": "===",
    "≤": "<=",
    "≥": ">=",
    "¬": "not ",
    "⋀": "meet-all",
    "⋁": "join-all",
    "⋯": "...",
    "⋈": "join-op",
    "∑": "sum",
    "∞": "infinity",
    "✓": "yes",
    "△": "partial",
    "✗": "no",
    "₀": "_0",
    "₁": "_1",
    "₂": "_2",
    "₃": "_3",
    "₄": "_4",
    "₅": "_5",
    "₆": "_6",
    "₇": "_7",
    "₈": "_8",
    "₉": "_9",
}

PROSE_SYMBOLS = {
    '𝕋': '\\(\\mathbb{T}\\)',
    'ℱ': '\\(\\mathcal{F}\\)',
    'τ': '\\(\\tau\\)',
    'σ': '\\(\\sigma\\)',
    'ρ': '\\(\\rho\\)',
    'α': '\\(\\alpha\\)',
    'ε': '\\(\\varepsilon\\)',
    'Γ': '\\(\\Gamma\\)',
    'Σ': '\\(\\Sigma\\)',
    'π': '\\(\\pi\\)',
    '≼': '\\(\\preceq\\)',
    '≽': '\\(\\succeq\\)',
    '⊔': '\\(\\sqcup\\)',
    '⊓': '\\(\\sqcap\\)',
    '⊕': '\\(\\oplus\\)',
    '⊤': '\\(\\top\\)',
    '⊥': '\\(\\bot\\)',
    '∈': '\\(\\in\\)',
    '∉': '\\(\\notin\\)',
    '∀': '\\(\\forall\\)',
    '∃': '\\(\\exists\\)',
    '∨': '\\(\\lor\\)',
    '⊆': '\\(\\subseteq\\)',
    '⊑': '\\(\\sqsubseteq\\)',
    '⊒': '\\(\\sqsupseteq\\)',
    '∪': '\\(\\cup\\)',
    '∩': '\\(\\cap\\)',
    '⊢': '\\(\\vdash\\)',
    '⊨': '\\(\\models\\)',
    '▹': '\\(\\triangleright\\)',
    '≃': '\\(\\simeq\\)',
    '≠': '\\(\\neq\\)',
    '≡': '\\(\\equiv\\)',
    '⟨': '\\(\\langle\\)',
    '⟩': '\\(\\rangle\\)',
    '→': '\\(\\to\\)',
    '⇒': '\\(\\Rightarrow\\)',
    '↦': '\\(\\mapsto\\)',
    '↔': '\\(\\leftrightarrow\\)',
    '⇔': '\\(\\Leftrightarrow\\)',
    '⟺': '\\(\\Longleftrightarrow\\)',
    '⇓': '\\(\\Downarrow\\)',
    '←': '\\(\\leftarrow\\)',
    '…': '\\(\\ldots\\)',
    'ᵢ': '\\(_i\\)',
    'ᵣ': '\\(_r\\)',
    'ₖ': '\\(_k\\)',
    '≤': '\\(\\leq\\)',
    '≥': '\\(\\geq\\)',
    '¬': '\\(\\neg\\)',
    '⋀': '\\(\\bigwedge\\)',
    '⋁': '\\(\\bigvee\\)',
    '⋯': '\\(\\cdots\\)',
    '⋈': '\\(\\bowtie\\)',
    '∑': '\\(\\sum\\)',
    '∞': '\\(\\infty\\)',
    'γ': '\\(\\gamma\\)',
    'λ': '\\(\\lambda\\)',
    '∎': 'QED.',
    '□': 'QED.',
    '─': '-',
    '│': '|',
    '└': '+--',
    '├': '|--',
    '┌': '+--',
    '┐': '--+',
    '┘': '--+',
    '✓': 'yes',
    '△': 'partial',
    '✗': 'no',
    '₀': '\\(_0\\)',
    '₁': '\\(_1\\)',
    '₂': '\\(_2\\)',
    '₃': '\\(_3\\)',
    '₄': '\\(_4\\)',
    '₅': '\\(_5\\)',
    '₆': '\\(_6\\)',
    '₇': '\\(_7\\)',
    '₈': '\\(_8\\)',
    '₉': '\\(_9\\)',
    'ₙ': '\\(_n\\)',
}
LATEX_UNICODE_FIXES = {
    "□": "QED.",
    "∎": "QED.",
    "∩": r"\(\cap\)",
    "∪": r"\(\cup\)",
    "≠": r"\(\neq\)",
    "≡": r"\(\equiv\)",
    "γ": r"\(\gamma\)",
    "λ": r"\(\lambda\)",
    "≃": r"\(\simeq\)",
    "⊨": r"\(\models\)",
    "▹": r"\(\triangleright\)",
    "←": r"\(\leftarrow\)",
    "└": "+--",
    "├": "|--",
    "┌": "+--",
    "┐": "--+",
    "┘": "--+",
    "─": "-",
    "│": "|",
    "…": r"\ldots{}",
    "ᵢ": r"\(_i\)",
    "ᵣ": r"\(_r\)",
    "ₖ": r"\(_k\)",
    "ₙ": r"\(_n\)",
    "§": r"\S{}",
    "·": r"\(\cdot\)",
    "×": r"\(\times\)",
    "–": "--",
    "—": "---",
}

# Only these symbols force an inline span into math mode (keep this strict).
FORMAL_TRIGGERS = re.compile(
    r"[⊢⇓≼≽⊔⊓▹ΓΣ𝕋⊨⊕τρσαε]|\\vdash|\\preceq|\\mathbb\{T\}"
)

HEADING_APPENDIX = re.compile(
    r"^(#{1,6})\s+Appendix\s+([A-Z])\.\s+(.+)$"
)
# Markdown uses both "1. Title" and "4.1 Title" styles.
HEADING_NUMBERED = re.compile(r"^(#{1,6})\s+\d+(?:\.\d+)*\.?\s+(.+)$")
HEADING_LETTERED = re.compile(r"^(#{1,6})\s+[A-Z](?:\.\d+)+\.?\s+(.+)$")
# Never span newlines: fence delimiters are ``` and must not pair across blocks.
INLINE_CODE = re.compile(r"`([^`\n]+)`")
FENCED = re.compile(r"^```([^\n]*)\n(.*?)^```\s*$", re.MULTILINE | re.DOTALL)


def strip_author_header(text: str) -> str:
    """Remove legacy author/Status frontmatter only; never drop body HRs."""
    lines = text.splitlines()
    if not lines:
        return text
    try:
        separator = lines.index("---")
    except ValueError:
        return text.strip() + "\n"
    header = "\n".join(lines[:separator])
    if re.search(r"(?im)^\*{0,2}Status\b", header) or re.search(
        r"(?im)^(Anonymous|Authors?:)", header
    ):
        return "\n".join([lines[0], *lines[separator + 1 :]]).strip() + "\n"
    return text.strip() + "\n"


def replace_symbols(text: str, mapping: dict[str, str]) -> str:
    # Named lattice ops before bare symbol replace (avoid \sqcupinfo).
    text = text.replace("⊔info", r"\sqcup_{\mathrm{info}}")
    text = text.replace("joininfo", r"\mathsf{joininfo}")
    for symbol, replacement in mapping.items():
        text = text.replace(symbol, replacement)
    # If a lattice op was glued to letters, subscript the suffix.
    text = re.sub(
        r"\\sqcup([a-zA-Z]+)",
        lambda m: "\\sqcup_{\\mathrm{" + m.group(1) + "}}",
        text,
    )
    text = re.sub(
        r"\\sqcap([a-zA-Z]+)",
        lambda m: "\\sqcap_{\\mathrm{" + m.group(1) + "}}",
        text,
    )
    # Only space after short ops that commonly glue to identifiers.
    # (A blanket \\[a-zA-Z]+ rule wrongly splits \cdot → \cdo t, \mathbb → \mathb b.)
    for control in (
        "lambda",
        "langle",
        "rangle",
        "forall",
        "exists",
        "vdash",
        "models",
        "mapsto",
    ):
        text = re.sub(rf"\\{control}(?=[A-Za-z])", rf"\\{control} ", text)
    return text


def strip_heading_numbers(text: str) -> str:
    """Remove manual section numbers so LaTeX/acmart numbering is not doubled."""
    out: list[str] = []
    for line in text.splitlines():
        match = HEADING_APPENDIX.match(line)
        if match:
            out.append(f"{match.group(1)} Appendix {match.group(2)}: {match.group(3)}")
            continue
        match = HEADING_NUMBERED.match(line)
        if match:
            out.append(f"{match.group(1)} {match.group(2)}")
            continue
        match = HEADING_LETTERED.match(line)
        if match:
            out.append(f"{match.group(1)} {match.group(2)}")
            continue
        out.append(line)
    return "\n".join(out) + "\n"


def is_formal_expr(expr: str) -> bool:
    """Promote only true judgement/type-theory snippets; leave code identifiers alone."""
    s = expr.strip()
    if not s:
        return False
    if re.search(r"(?i)\b(let|var|def|import|return|function|class)\b", s):
        return False
    return FORMAL_TRIGGERS.search(s) is not None


def escape_math_braces(math: str) -> str:
    """Escape set braces while preserving LaTeX command arguments."""
    protected: list[str] = []

    def protect(match: re.Match[str]) -> str:
        protected.append(match.group(0))
        return f"@@P{len(protected) - 1}@@"

    # Protect \command{...} and \command sequences with one brace group.
    math = re.sub(r"\\[a-zA-Z]+(?:\*?\{[^{}]*\})+", protect, math)
    math = math.replace("{", r"\{").replace("}", r"\}")
    for index, value in enumerate(protected):
        math = math.replace(f"@@P{index}@@", value)
    return math


def to_math(expr: str) -> str:
    math = replace_symbols(expr, MATH_ATOMS)
    math = escape_math_braces(math)
    # ASCII leftovers only when not already a TeX control sequence.
    math = math.replace("|>", r"\triangleright ")
    math = math.replace("|-", r"\vdash ")
    math = math.replace("|=", r"\models ")
    math = math.replace("<:", r"\preceq ")
    math = math.replace("->", r"\to ")
    math = math.replace("=>", r"\Downarrow ")
    math = math.replace("#", r"\#").replace("%", r"\%").replace("&", r"\&")
    math = re.sub(r"(?<!\\)\bjoin\b", r"\\sqcup ", math)
    math = re.sub(r"(?<!\\)\bmeet\b", r"\\sqcap ", math)
    math = re.sub(r"(?<!\\)\bGamma\b", r"\\Gamma ", math)
    math = re.sub(r"(?<!\\)\bSigma\b", r"\\Sigma ", math)
    math = re.sub(r"(?<!\\)\btau\b", r"\\tau ", math)
    math = re.sub(r"(?<!\\)\brho\b", r"\\rho ", math)
    math = re.sub(r"(?<!\\)\bsigma\b", r"\\sigma ", math)
    math = re.sub(r"\|T\|", r"|\\mathbb{T}|", math)
    return math.strip()


def is_rule_fence(content: str) -> bool:
    """Convert only compact typing/eval rules; leave OEM R-rules and algorithms verbatim."""
    if content.lstrip().startswith("Algorithm"):
        return False
    if "Require:" in content or "Ensure:" in content:
        return False
    # Prose-labelled OEM rules (R1)...(R8) are too messy for math mode.
    if re.search(r"\(R\d", content):
        return False
    markers = ("T-App", "T-Lam", "T-Lit", "T-Var", "T-Let", "T-This", "E-App", "E-Lam", "E-Lit", "E-Var", "E-This")
    if any(marker in content for marker in markers):
        return True
    # Short judgement / grammar blocks without prose labels.
    if "⊢" in content and len(content) < 800:
        return True
    if "::=" in content and len(content) < 800:
        return True
    return False


def fence_to_display(content: str) -> str:
    lines: list[str] = []
    for raw in content.rstrip("\n").splitlines():
        stripped = raw.strip()
        if not stripped:
            lines.append(r"\vspace{0.35em}")
            continue
        rule_bar = re.fullmatch(
            r"([─\-–—]{3,})\s*(?:\(([A-Za-z][A-Za-z0-9-]*)\))?",
            stripped,
        )
        if rule_bar:
            label = rule_bar.group(2)
            lines.append(r"\par\noindent\rule{0.92\linewidth}{0.4pt}")
            if label:
                lines.append(rf"\hfill $(\mathsf{{{label}}})$\\")
            continue
        math = to_math(raw.rstrip())
        # Rule labels like (T-App) at end of line: keep in math as text.
        math = re.sub(
            r"\(([A-Z][A-Za-z0-9-]*)\)\s*$",
            r"\\quad (\\mathsf{\1})",
            math,
        )
        lines.append(f"${math}$\\\\")
    body = "\n".join(lines)
    return (
        "\\begin{center}\n"
        "\\begin{minipage}{0.95\\linewidth}\\raggedright\n"
        f"{body}\n"
        "\\end{minipage}\n"
        "\\end{center}\n"
    )


def promote_formal_markup(text: str) -> str:
    """Turn formal inline/backtick and rule fences into TeX math before pandoc.

    Fenced blocks are handled first and skipped by inline promotion; otherwise the
    third backtick of a ``` opener pairs with the closer and swallows the block.
    """

    def inline_repl(match: re.Match[str]) -> str:
        inner = match.group(1)
        if not is_formal_expr(inner):
            return match.group(0)
        return f"${to_math(inner)}$"

    chunks: list[str] = []
    last = 0
    for match in FENCED.finditer(text):
        chunks.append(INLINE_CODE.sub(inline_repl, text[last : match.start()]))
        info = match.group(1).strip()
        content = match.group(2)
        if info and info.lower() not in {"", "text", "plain"}:
            chunks.append(match.group(0))
        elif is_rule_fence(content):
            chunks.append(fence_to_display(content))
        else:
            chunks.append(match.group(0))
        last = match.end()
    chunks.append(INLINE_CODE.sub(inline_repl, text[last:]))
    return "".join(chunks)


def normalize_unicode(text: str) -> str:
    """Keep remaining prose symbols renderable; ASCII-safe in leftover code spans."""
    output: list[str] = []
    fenced = False
    raw_tex = False
    for line in text.splitlines():
        if line.startswith("```"):
            fenced = not fenced
            output.append(line)
            continue
        if line.startswith(r"\begin{figure") or line.startswith(r"\begin{center}"):
            raw_tex = True
        if fenced:
            output.append(replace_symbols(line, CODE_SYMBOLS))
        elif raw_tex:
            output.append(line)
        else:
            # Do not rewrite $...$ math already promoted.
            parts = re.split(r"(\$[^$]+\$|`[^`]*`)", line)
            for index, part in enumerate(parts):
                if part.startswith("$") and part.endswith("$"):
                    parts[index] = part
                elif part.startswith("`") and part.endswith("`"):
                    parts[index] = replace_symbols(part, CODE_SYMBOLS)
                else:
                    normalized = replace_symbols(part, PROSE_SYMBOLS)
                    normalized = normalized.replace(r"\(", "$").replace(r"\)", "$")
                    parts[index] = normalized
            output.append("".join(parts))
        if line.startswith(r"\end{figure") or line.startswith(r"\end{center}"):
            raw_tex = False
    return "\n".join(output) + "\n"


def section(text: str, start: str, end: str) -> str:
    start_match = re.search(rf"(?m)^## {re.escape(start)}.*$", text)
    end_match = re.search(rf"(?m)^## {re.escape(end)}.*$", text)
    if not start_match or not end_match or end_match.start() <= start_match.end():
        raise RuntimeError(f"Could not extract {start!r} through {end!r}")
    return text[start_match.end() : end_match.start()].strip() + "\n"


def fix_appendices(tex: str) -> str:
    """Switch to \\appendix so A/B numbering is correct under acmart."""
    patterns = [
        (
            r"\\section\{Appendix A:\s*([^}]+)\}",
            r"\\appendix\n\\section{\1}",
        ),
        (
            r"\\section\{\\texorpdfstring\{Appendix A:\s*([^}]+)\}=\{[^}]*\}\}",
            r"\\appendix\n\\section{\1}",
        ),
        (
            r"\\section\{Appendix B:\s*([^}]+)\}",
            r"\\section{\1}",
        ),
        (
            r"\\section\{\\texorpdfstring\{Appendix B:\s*([^}]+)\}=\{[^}]*\}\}",
            r"\\section{\1}",
        ),
    ]
    for pattern, repl in patterns:
        tex = re.sub(pattern, repl, tex, count=1)
    return tex


def scrub_process_language(tex: str) -> str:
    """Remove internal planning wording that must not appear in the PDF."""
    tex = tex.replace("Path A develops", "This paper develops")
    tex = re.sub(
        r"\s*\(see working drafts aligned with the Inferencer/Interpreter\)",
        "",
        tex,
    )
    tex = tex.replace("working drafts aligned with the Inferencer/Interpreter", "")
    return tex


def pandoc(source: Path, target: Path) -> None:
    subprocess.run(
        [
            "pandoc",
            str(source),
            "--from=markdown+raw_tex+tex_math_dollars+citations",
            "--to=latex",
            "--natbib",
            "--syntax-highlighting=none",
            "--top-level-division=section",
            "--wrap=preserve",
            f"--output={target}",
        ],
        cwd=HERE,
        check=True,
    )
    text = target.read_text(encoding="utf-8")
    for symbol, replacement in LATEX_UNICODE_FIXES.items():
        text = text.replace(symbol, replacement)
    text = fix_appendices(text)
    text = scrub_process_language(text)
    target.write_text(text, encoding="utf-8")


def bib_entries(text: str) -> dict[str, str]:
    entries: dict[str, str] = {}
    pattern = re.compile(r"(?m)^@([A-Za-z]+)\s*\{\s*([^,\s]+)\s*,")
    for match in pattern.finditer(text):
        depth = 0
        opened = False
        end = None
        for index in range(match.start(), len(text)):
            char = text[index]
            if char == "{":
                depth += 1
                opened = True
            elif char == "}":
                depth -= 1
                if opened and depth == 0:
                    end = index + 1
                    break
        if end is not None:
            entries.setdefault(match.group(2), text[match.start() : end].strip())
    return entries


def assemble_bibliography(markdown: str) -> None:
    cited = set(re.findall(r"@([A-Za-z0-9][A-Za-z0-9_-]*)", markdown))
    available: dict[str, str] = {}
    for source in BIB_SOURCES:
        if source.exists():
            available.update(
                {
                    key: value
                    for key, value in bib_entries(source.read_text()).items()
                    if key not in available
                }
            )
    for requested, source_key in BIB_ALIASES.items():
        if requested not in available and source_key in available:
            available[requested] = re.sub(
                rf"^(@[A-Za-z]+\s*\{{\s*){re.escape(source_key)}(\s*,)",
                rf"\g<1>{requested}\2",
                available[source_key],
                count=1,
            )
    missing = sorted(cited - available.keys())
    if missing:
        raise RuntimeError(
            "Missing BibTeX entries (add verified records; placeholders are not generated):\n  "
            + "\n  ".join(missing)
        )
    selected = [available[key] for key in sorted(cited)]
    (HERE / "refs.bib").write_text("\n\n".join(selected) + "\n")


def prepare_markdown(text: str) -> str:
    text = strip_author_header(text)
    text = strip_heading_numbers(text)
    text = promote_formal_markup(text)
    text = normalize_unicode(text)
    return text


def package_overleaf() -> Path:
    """Create the submission bundle in papers/gcp/gcp-overleaf (+ zip)."""
    destination = PAPER / "gcp-overleaf"
    figures_destination = destination / "figures"
    figures_destination.mkdir(parents=True, exist_ok=True)

    files: list[Path] = []
    for name in ("main.tex", "abstract.tex", "refs.bib"):
        content = (HERE / name).read_text()
        target = destination / name
        target.write_text(content)
        files.append(target)

    body = (HERE / "body.tex").read_text().replace(
        r"\input{../figures/", r"\input{figures/"
    )
    (destination / "body.tex").write_text(body)
    files.append(destination / "body.tex")

    for name in (
        "fig-01-two-phase.tex",
        "fig-02-constraint-geometry.tex",
        "fig-03-bidirectional.tex",
        "fig-04-receiver-preserving-this.tex",
        "fig-05-category-exact.tex",
    ):
        content = (PAPER / "figures" / name).read_text()
        (figures_destination / name).write_text(content)
        files.append(figures_destination / name)

    readme = (
        "# GCP Overleaf package (TOPLAS)\n\n"
        "Upload this folder (or `gcp-overleaf.zip`) as a new Overleaf project and set "
        "`main.tex` as the main document.\n\n"
        "- Document class: `acmart` with `manuscript,review,anonymous` "
        "(ACM single-column review format).\n"
        "- Engine: pdfLaTeX + BibTeX (`ACM-Reference-Format`).\n"
        "- Figures: editable TikZ sources under `figures/`.\n"
    )
    (destination / "README.md").write_text(readme)
    files.append(destination / "README.md")

    archive = PAPER / "gcp-overleaf.zip"
    with zipfile.ZipFile(archive, "w", compression=zipfile.ZIP_DEFLATED) as bundle:
        for source in files:
            bundle.write(source, source.relative_to(destination))
    return archive


def main() -> None:
    print("extracting abstract", flush=True)
    abstract_source = prepare_markdown(
        section((PAPER / "00-abstract.md").read_text(), "Abstract", "Keywords")
    )
    (HERE / "abstract.md").write_text(abstract_source)
    pandoc(HERE / "abstract.md", HERE / "abstract.tex")

    print("assembling chapters", flush=True)
    chapters = [prepare_markdown((PAPER / name).read_text()) for name in CHAPTERS]
    body_source = "\n\n".join(chapters)
    (HERE / "body.md").write_text(body_source)
    print("assembling bibliography", flush=True)
    assemble_bibliography(abstract_source + "\n" + body_source)
    print("converting body with pandoc", flush=True)
    pandoc(HERE / "body.md", HERE / "body.tex")

    print("packaging Overleaf sources", flush=True)
    archive = package_overleaf()
    print(f"wrote {archive}", flush=True)

    if "--overleaf-only" not in sys.argv:
        print("building PDF with tectonic", flush=True)
        subprocess.run(["tectonic", "main.tex"], cwd=HERE, check=True)
        # Copy compiled PDF into the submission folder for local preview.
        pdf = HERE / "main.pdf"
        if pdf.exists():
            (PAPER / "gcp-overleaf" / "main.pdf").write_bytes(pdf.read_bytes())
            print("copied main.pdf into gcp-overleaf/", flush=True)


if __name__ == "__main__":
    main()
