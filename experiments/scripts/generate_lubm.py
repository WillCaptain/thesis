#!/usr/bin/env python3
"""Compile patched UBA 1.7 and generate LUBM OWL. Optional verify against lubm1-0.checksums.json."""
from __future__ import annotations

import argparse, hashlib, json, os, shutil, subprocess, sys, tempfile, zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DS = ROOT / 'datasets/lubm-uba-1.7'
JAVA_HOME = os.environ.get('JAVA_HOME', '/opt/homebrew/opt/openjdk@21/libexec/openjdk.jdk/Contents/Home')
ONTO = 'https://swat.cse.lehigh.edu/onto/univ-bench.owl'


def sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def compile_uba(work: Path) -> Path:
    uba_zip = DS / 'raw/uba1.7.zip'
    fix_zip = DS / 'raw/GeneratorLinuxFix.zip'
    src_root = work / 'uba'
    src_root.mkdir()
    with zipfile.ZipFile(uba_zip) as z:
        z.extractall(src_root)
    with zipfile.ZipFile(fix_zip) as z:
        z.extractall(work / 'linuxfix')
    gen_src = src_root / 'src/edu/lehigh/swat/bench/uba/Generator.java'
    fix = next((work / 'linuxfix').rglob('Generator.java'))
    shutil.copyfile(fix, gen_src)
    classes = work / 'classes'
    classes.mkdir()
    java_files = list((src_root / 'src').rglob('*.java'))
    javac = Path(JAVA_HOME) / 'bin/javac'
    subprocess.check_call([str(javac), '-d', str(classes), *[str(f) for f in java_files]])
    return classes


def generate(classes: Path, dest: Path, univ: int, index: int, seed: int) -> None:
    dest.mkdir(parents=True)
    java = Path(JAVA_HOME) / 'bin/java'
    subprocess.check_call(
        [str(java), '-cp', str(classes), 'edu.lehigh.swat.bench.uba.Generator',
         '-univ', str(univ), '-index', str(index), '-seed', str(seed), '-onto', ONTO],
        cwd=dest,
    )


def verify_univ1(dest: Path) -> None:
    expect = json.loads((DS / 'lubm1-0.checksums.json').read_text())
    got = {p.name: {'bytes': p.stat().st_size, 'sha256': sha256(p)} for p in dest.glob('University0_*.owl')}
    errors = []
    for rec in expect['files']:
        g = got.get(rec['name'])
        if g is None:
            errors.append(f'missing {rec["name"]}')
        elif g['sha256'] != rec['sha256'] or g['bytes'] != rec['bytes']:
            errors.append(f'mismatch {rec["name"]}')
    extra = set(got) - {r['name'] for r in expect['files']}
    if extra:
        errors.append(f'extra {sorted(extra)}')
    if errors:
        raise SystemExit('verify failed: ' + '; '.join(errors))
    print('LUBM(1,0) checksums match', len(expect['files']), 'owl files')


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument('--univ', type=int, default=1)
    ap.add_argument('--index', type=int, default=0)
    ap.add_argument('--seed', type=int, default=0)
    ap.add_argument('--verify', action='store_true', help='require --univ 1 and check lubm1-0.checksums.json')
    ap.add_argument('--out', type=Path, help='output directory (default: temp, deleted after verify)')
    args = ap.parse_args()
    if args.verify and args.univ != 1:
        raise SystemExit('--verify only defined for --univ 1')
    work = Path(tempfile.mkdtemp(prefix='thesis-lubm-uba-'))
    dest = args.out or (work / 'out')
    try:
        classes = compile_uba(work)
        generate(classes, dest, args.univ, args.index, args.seed)
        owl = sorted(dest.glob('University*.owl'))
        print('generated', len(owl), 'owl files in', dest)
        if args.verify:
            verify_univ1(dest)
    finally:
        if args.out is None:
            shutil.rmtree(work, ignore_errors=True)
        elif work.exists():
            # keep --out, drop compile tree
            shutil.rmtree(work / 'uba', ignore_errors=True)
            shutil.rmtree(work / 'classes', ignore_errors=True)
    return 0


if __name__ == '__main__':
    sys.exit(main())
