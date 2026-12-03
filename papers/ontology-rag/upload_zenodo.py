#!/usr/bin/env python3
"""Automated Zenodo REST API uploader for Ontology-RAG (v11-ccfa).

Usage:
  ZENODO_ACCESS_TOKEN="<token>" python3 upload_zenodo.py [--publish] [--orcid 0000-...]
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import sys
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent
ARCHIVE = ROOT / "ontology-rag-artifact-v11-ccfa.tar.gz"
ZENODO_META = ROOT / "zenodo.json"


def api_json(
    method: str,
    url: str,
    token: str,
    payload: dict | None = None,
) -> dict:
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    headers = {"Authorization": f"Bearer {token}"}
    if data is not None:
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=120) as resp:
            raw = resp.read().decode("utf-8")
            return json.loads(raw) if raw else {}
    except urllib.error.HTTPError as exc:
        body = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"HTTP {exc.code} on {method} {url}: {body}") from exc


def upload_bucket_file(bucket_url: str, file_path: Path, token: str) -> dict:
    target = f"{bucket_url.rstrip('/')}/{urllib.parse.quote(file_path.name)}"
    raw_bytes = file_path.read_bytes()
    md5_expected = hashlib.md5(raw_bytes).hexdigest()
    req = urllib.request.Request(
        target,
        data=raw_bytes,
        headers={
            "Authorization": f"Bearer {token}",
            "Content-Type": "application/octet-stream",
            "Content-Length": str(len(raw_bytes)),
        },
        method="PUT",
    )
    try:
        with urllib.request.urlopen(req, timeout=600) as resp:
            out = json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        body = exc.read().decode("utf-8", errors="replace")
        raise RuntimeError(f"File PUT failed ({exc.code}): {body}") from exc

    checksum = out.get("checksum", "")
    if checksum == f"md5:{md5_expected}":
        print(f"[OK] Uploaded {file_path.name} ({len(raw_bytes)/1024/1024:.2f} MiB, md5 verified)")
    else:
        print(f"[WARN] Checksum response={checksum}, expected md5:{md5_expected}")
    return out


def main() -> int:
    parser = argparse.ArgumentParser(description="Upload Ontology-RAG v11-ccfa artifact to Zenodo.")
    parser.add_argument("--token", default=os.environ.get("ZENODO_ACCESS_TOKEN", ""), help="Zenodo Personal Access Token")
    parser.add_argument("--sandbox", action="store_true", help="Use sandbox.zenodo.org instead of zenodo.org")
    parser.add_argument("--orcid", default="", help="Optional ORCID for Qunhui Zhang (e.g. 0000-0002-...)")
    parser.add_argument("--publish", action="store_true", help="Publish immediately and mint permanent DOI")
    args = parser.parse_args()

    if not args.token:
        print(
            "ERROR: Missing Zenodo token. Create one at https://zenodo.org/account/settings/applications/tokens/new/ "
            "(scopes: deposit:write, deposit:actions) and pass --token or ZENODO_ACCESS_TOKEN.",
            file=sys.stderr,
        )
        return 2

    if not ARCHIVE.exists():
        print(f"ERROR: Missing archive {ARCHIVE}", file=sys.stderr)
        return 2

    base = "https://sandbox.zenodo.org/api" if args.sandbox else "https://zenodo.org/api"
    meta = json.loads(ZENODO_META.read_text(encoding="utf-8"))
    if args.orcid and meta.get("creators"):
        meta["creators"][0]["orcid"] = args.orcid

    meta["related_identifiers"] = [
        {
            "identifier": "https://github.com/WillCaptain/thesis/releases/tag/ontology-rag-v11-ccfa",
            "relation": "isSupplementTo",
            "resource_type": "software",
        },
        {
            "identifier": "10.48550/arXiv.2607.19693",
            "relation": "cites",
            "resource_type": "publication-preprint",
        },
        {
            "identifier": "10.48550/arXiv.2607.18821",
            "relation": "cites",
            "resource_type": "publication-preprint",
        },
    ]
    meta["prereserve_doi"] = True

    print(f"[1/3] Creating Zenodo deposition at {base}/deposit/depositions ...")
    dep = api_json("POST", f"{base}/deposit/depositions", args.token, payload={})
    dep_id = dep["id"]
    bucket_url = dep["links"]["bucket"]
    prereserved = dep.get("metadata", {}).get("prereserve_doi", {}).get("doi", "")
    print(f"      Deposition ID: {dep_id} | Pre-reserved DOI: {prereserved}")

    print(f"[2/3] Uploading {ARCHIVE.name} ...")
    upload_bucket_file(bucket_url, ARCHIVE, args.token)

    print("[3/3] Attaching structured metadata from zenodo.json ...")
    updated = api_json(
        "PUT",
        f"{base}/deposit/depositions/{dep_id}",
        args.token,
        payload={"metadata": meta},
    )
    html_draft = updated.get("links", {}).get("html", f"https://zenodo.org/deposit/{dep_id}")
    doi = updated.get("metadata", {}).get("prereserve_doi", {}).get("doi", prereserved)
    print(f"[OK] Draft ready! Pre-reserved DOI: {doi}")
    print(f"     Review URL: {html_draft}")

    if args.publish:
        print("[PUBLISH] Minting permanent Zenodo DOI ...")
        pub = api_json("POST", f"{base}/deposit/depositions/{dep_id}/actions/publish", args.token)
        final_doi = pub.get("doi") or pub.get("metadata", {}).get("doi", doi)
        record_url = pub.get("links", {}).get("record_html") or pub.get("links", {}).get("html")
        print(f"[PUBLISHED] DOI: {final_doi}")
        print(f"[PUBLISHED] URL: {record_url}")
    else:
        print("Pass --publish to mint the permanent DOI immediately, or click 'Publish' at the Review URL above.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
