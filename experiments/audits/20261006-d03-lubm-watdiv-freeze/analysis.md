# D03 — freeze LUBM and WatDiv inputs

**Task:** Pin generator/version/seed, reference queries, and supported mapping. Verify regenerate+checksum. Restrict public redistribution.  
**Captured:** 2026-10-06T06:09:24.529543+00:00  
**Live worlds:** not touched. **Generated OWL/NT:** not committed.

## Verdict

| Benchmark | Generator identity | Repeatable instance? | Queries | Entitir mapping |
|---|---|---|---|---|
| LUBM | UBA **1.7** + Linux path fix; Univ-Bench OWL; seed **0**, index **0** | **Yes** for OWL files. LUBM(1,0) 15 files checksummed (`lubm1-0.checksums.json`). `log.txt` excluded (paths). | Official 14 SPARQL (`queries-sparql.txt`); `answers.zip` is OWL-reasoning oracle for LUBM(1,0) | Planned only. Extensional candidates Q1, Q2, Q14. Q3–Q13 need hierarchy/transitive/inverse/realization |
| WatDiv | v0.6 tarball MD5 **match** `9eac247dfdec044d7fa0141ea3ad361f` | **No native seed.** Two scale-1 runs a few seconds apart produced different NT hashes. | Basic Test **20** templates L/S/F/C frozen inside tarball | None as VirtualSet in this gate |

License for both remains **NOASSERTION**. Cite Guo et al. 2005 and Aluç et al. 2014. Do not treat ontology BSD (Brick) as covering these files.

## LUBM details

Official: https://swat.cse.lehigh.edu/projects/lubm/  
UBA 1.7 “`-index 0 -seed 0` produces the same data sets as used in papers [4, 3]”.

D03 generated LUBM(1,0) twice; OWL SHA-256 matched. Independent re-run via `experiments/scripts/generate_lubm.py --univ 1 --verify` also matched. Class instances 20659, property instances 82415 (UBA stdout). Planned N ∈ {1,5,10,50,100} are **protocol**, not generated in this gate (50/100 are large).

`answers.zip` must not be used as an Entitir extensional oracle: official comments on Q4–Q13 require OWL features Brick-style mapping does not provide.

## WatDiv details

Official: https://dsg.uwaterloo.ca/watdiv/  
Must run from `bin/Release` so `../../files/firstnames.txt` resolves (otherwise immediate abort/segfault).

This host needed compile flags not in the tarball: `-std=c++17` against Boost 1.92, and `std::shuffle` instead of `random_shuffle`. Those patches are documented in `generate_watdiv.py` and are **not** applied to the locked tarball.

Scale factor 1 produced ~115k NT lines here vs official table 105257 triples; do not treat the table as a checksum. RQ2/RQ5 runs must record the **generated file** SHA in that run’s manifest.

IL/ML suites exist in the tarball but are **out of D03 freeze**.

## What this does not claim

- No Entitir LUBM/WatDiv world ingest.
- No RQ2/RQ5 numbers.
- No SPARQL-to-VirtualSet lowering.
- Mortar/Brick lock unchanged.
