# Overleaf Build Notes

Set `virtualset.tex` as the main/root file in Overleaf.

Required files/directories:

- `virtualset.tex`
- `main.tex`
- `body.tex`
- `appendix.tex`
- `refs.bib`
- `generated/`

The `generated/` directory is required because `body.tex` and `appendix.tex` input figure
snippets from it. Those snippets are generated from the canonical long-draft figures in
`../latex/body.tex` by `extract_figures.py`.

If Overleaf reports:

```text
File `generated/fig-01-failure-modes.tex' not found
```

then the `generated/` directory was not uploaded into the Overleaf project root.

The project is intended to compile with pdfLaTeX on Overleaf. The preamble includes Unicode
declarations for symbols used by the generated figure snippets.
