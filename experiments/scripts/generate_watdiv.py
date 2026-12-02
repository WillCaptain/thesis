#!/usr/bin/env python3
"""Build WatDiv v0.6 and emit a scale-factor NT file. Identity is the printed SHA-256, not a seed."""
from __future__ import annotations

import argparse, hashlib, os, shutil, subprocess, sys, tarfile, tempfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DS = ROOT / 'datasets/watdiv-0.6'
BOOST_HOME = os.environ.get('BOOST_HOME', '/opt/homebrew/opt/boost')


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument('--scale', type=int, default=1)
    ap.add_argument('--out', type=Path, required=True, help='NT path; not for git')
    args = ap.parse_args()
    tar = DS / 'raw/watdiv_v06.tar'
    work = Path(tempfile.mkdtemp(prefix='thesis-watdiv-'))
    try:
        with tarfile.open(tar) as t:
            t.extractall(work)
        src = work / 'watdiv'
        stats = src / 'src/statistics.cpp'
        text = stats.read_text()
        old = '        random_shuffle(eligible_list.begin(), eligible_list.end());'
        new = '        std::shuffle(eligible_list.begin(), eligible_list.end(), std::mt19937{std::random_device{}()});'
        if old in text:
            if '#include <random>' not in text:
                text = text.replace('#include <stdlib.h>', '#include <stdlib.h>\n#include <random>\n#include <algorithm>')
            stats.write_text(text.replace(old, new, 1))
            print('applied C++17 shuffle patch (not in locked tarball)', flush=True)
        env = os.environ.copy()
        env['BOOST_HOME'] = BOOST_HOME
        subprocess.check_call(
            ['make', 'CFLAGS=-std=c++17 -Wall', 'CFLAGS_DEBUG=-std=c++17 -g -w',
             'CFLAGS_RELEASE=-O3 -std=c++17 -w'],
            cwd=src, env=env,
        )
        binary = src / 'bin/Release/watdiv'
        args.out.parent.mkdir(parents=True, exist_ok=True)
        with args.out.open('wb') as fh:
            subprocess.check_call(
                [str(binary), '-d', str(src / 'model/wsdbm-data-model.txt'), str(args.scale)],
                cwd=src / 'bin/Release', stdout=fh,
            )
        data = args.out.read_bytes()
        print('scale', args.scale, 'bytes', len(data), 'sha256', hashlib.sha256(data).hexdigest())
        print('NOTE: official generator has no seed; re-running later will not match this hash.')
    finally:
        shutil.rmtree(work, ignore_errors=True)
    return 0


if __name__ == '__main__':
    sys.exit(main())
