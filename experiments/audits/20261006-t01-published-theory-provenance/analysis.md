# T01 — published GCP / VirtualSet provenance

**Task:** Record the live arXiv identity of the two published theory papers. **No `papers/` edits.**
**Captured:** 2026-10-06T04:10:34.306977+00:00

## Live arXiv (HEAD + abs parse)

| Paper | arXiv | Current version | Dateline | `refs.bib` |
|---|---|---|---|---|
| GCP | [2607.19693](https://arxiv.org/abs/2607.19693) | **v4** | submitted 22 Jul 2026; last revised **17 Aug 2026** | `zhang2026gcp` already notes Version 4, 17 August 2026 — **match** |
| VirtualSet | [2607.18821](https://arxiv.org/abs/2607.18821) | **v2** | submitted 21 Jul 2026; last revised **23 Jul 2026** | `zhang2026virtualset` title/eprint match; **version note added in this task** |

Authors on both abs pages: Qunhui Zhang. Titles match `refs.bib` and Entitir README.

HTML convenience paths (not competing bibliographic versions): `arxiv.org/html/2607.19693v3` and `arxiv.org/html/2607.18821v2` both HTTP 200. Canonical versions are the **abs datelines** (GCP **v4**, VirtualSet **v2**).

## Chapter citations already present

- `chapters/02-related-work.md` cites both keys.
- `chapters/04-gcp.md` cites `zhang2026gcp` / 2607.19693.
- `chapters/06-virtualset-query.md` cites `zhang2026virtualset`.

No chapter claim text was rewritten. `publications.md` remains certificate-gated placeholders (not inferred from `papers/` folder names).

## Boundary

T01 does not promote arXiv preprints to “已发表/已录用” in the SJTU archive table. Venue, DOI-of-record, author order, and first-affiliation still require author-held proofs (W03/T04).
