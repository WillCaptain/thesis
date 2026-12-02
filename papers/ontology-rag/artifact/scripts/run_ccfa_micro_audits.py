#!/usr/bin/env python3
"""
Pure-Entitir Micro-Systems & GCP Self-Type (`~this`) Audit (`run_ccfa_micro_audits.py`)
=======================================================================================
Measures systems/PL metrics requested by IEEE TKDE / CCF-A reviewers:
  1. Full `Ontology-RAG Light Mode` (`Listing 1`, 2-pass CPU ONNX `bge-reranker-v2-m3`)
     30-trial sequential latency distribution (`mean_ms`, `p50_ms`, `p95_ms`) on live
     `musique-subject-v5` (complementing `live_pure_operator_latencies.json`);
  2. Live Heavy Mode `Outline` `VirtualSet` GCP static compile-pass rate across
     `n = 150` Wikipedia queries (`50` MuSiQue + `50` 2Wiki + `50` HotpotQA) + `n = 300`
     MultiHop-RAG queries, plus a paired controlled `repairNotes` self-repair ablation
     comparing receiver-typed valid-member diagnostics (`repairNotes` enabled) against
     generic untyped error strings (`repairNotes` ablated) at `temperature = 0.0`;
  3. Terminal Pure-Entitir `VirtualSet.rerank + diversify` & Dual-Mode RRF (`k0=60, w_heavy=1.35`,
     matching `OntologyRagRetriever.fuseDualModeResults`) on `n = 300` MultiHop-RAG Heavy queries.
"""
from __future__ import annotations

import collections
import concurrent.futures
import json
import os
import queue
import statistics
import threading
import time
import urllib.error
import urllib.request
from pathlib import Path

from eval_live_option_a import load_json_any
from run_ccfa_upgrade_suite import (
    BASE_DIR,
    FastJvm,
    call_eval_port,
    call_llm_json,
    esc_outline_str,
    extract_json_obj,
    extract_raw_value,
    light_rerank_body,
    load_llm_credentials,
    load_wiki_meta,
    score_multihop_tuples,
    update_master,
)

HEAVY_TRACE_SYS = """You are an Ontology-RAG Heavy-Mode multi-hop retrieval agent operating over a live Entitir OntologyWorld via read-only Outline VirtualSet expressions (<= 4 rounds).
Schema collections: folders, documents, documentLinks, chunks, subjects, subjectMentions.
Key VirtualSet operators (all return receiver ~this):
- chunks.nearest(c -> c.chunk_vector)(q).take(15)
- chunks.fts(c -> [c.section_path, c.content])(q).take(15)
- chunks.filter(c -> c.chunk_key == "p:00001").subject_mentions().filter(m -> m.salience < 1.9).subject().filter(s -> s.mentions().count() <= 80).mentions().filter(m -> m.salience >= 1.9).chunk().take(12)
- chunks.nearest(c -> c.chunk_vector)(q).take(14).rerank(c -> [c.document().title, c.section_path, c.content])(q)(0.35)(-1.00).take(6).map(c -> [c.chunk_key, c.document().title, c.content]).to_list()
Return ONLY valid JSON:
{"done": false, "expressions": ["<Outline VirtualSet expression ending with .map(c -> [c.chunk_key, c.document().title, c.content]).to_list()>"], "final_chunks": ["p:00001"]}
"""


def safe_eval_port(port: int, wid: str, expr: str, timeout: float = 120.0) -> dict:
    """Calls Entitir `/eval`, capturing HTTP 400 GCP type/syntax error bodies cleanly as JSON."""
    try:
        return call_eval_port(port, wid, expr, timeout=timeout)
    except urllib.error.HTTPError as he:
        raw_body = ""
        try:
            raw_body = he.read().decode("utf-8", errors="replace")
            parsed = json.loads(raw_body)
            if isinstance(parsed, dict):
                parsed.setdefault("ok", False)
                if not parsed.get("error") and not parsed.get("message"):
                    parsed["error"] = raw_body[:500]
                return parsed
        except Exception:
            pass
        return {"ok": False, "kind": "error", "error": raw_body[:500] or f"HTTP {he.code}: {he.reason}"}
    except Exception as e:
        return {"ok": False, "kind": "error", "error": str(e)[:400]}


def measure_full_light_latency(port: int, qs: list[dict]) -> dict:
    out_p = BASE_DIR / "live_ccfa_full_light_latency.json"
    if out_p.exists():
        return json.loads(out_p.read_text(encoding="utf-8"))

    expr_body = light_rerank_body(10, 1.00)
    for i in range(3):
        q = esc_outline_str(qs[i]["question"])
        call_eval_port(port, "musique-subject-v5", f'let q = "{q}"; {expr_body}', timeout=120.0)

    times_ms = []
    for i in range(30):
        q = esc_outline_str(qs[i]["question"])
        t0 = time.perf_counter()
        call_eval_port(port, "musique-subject-v5", f'let q = "{q}"; {expr_body}', timeout=120.0)
        times_ms.append((time.perf_counter() - t0) * 1000.0)

    times_sorted = sorted(times_ms)
    res = {
        "trials": 30,
        "mean_ms": round(statistics.mean(times_sorted), 2),
        "p50_ms": round(statistics.median(times_sorted), 2),
        "p95_ms": round(times_sorted[int(0.95 * len(times_sorted))], 2),
    }
    out_p.write_text(json.dumps(res, indent=2), encoding="utf-8")
    print("[MICRO-LATENCY-FULL-LIGHT]", res, flush=True)
    return res


def upgrade_mh300_heavy_with_rerank(port: int) -> dict:
    """Applies Pure-Entitir terminal cross-encoder rerank+diversify & Dual-RRF over the 300 MultiHop Heavy trajectories."""
    out_file = BASE_DIR / "live_ccfa_e2_multihop_heavy_300.json"
    ckpt = BASE_DIR / "ckpt_ccfa_mh300_heavy.jsonl"
    if not ckpt.exists():
        return {}
    cur_out = json.loads(out_file.read_text(encoding="utf-8")) if out_file.exists() else {}
    if cur_out.get("reranked_upgraded"):
        return cur_out

    mh300_light = json.loads((BASE_DIR / "live_pure_light_multihop_300.json").read_text(encoding="utf-8"))
    mh_file = BASE_DIR / "MultiHopRAG_2255.json.gz"
    if not mh_file.exists():
        mh_file = BASE_DIR / "MultiHopRAG.json.gz"
    mh_all = load_json_any(str(mh_file))

    rows_by_pos = {}
    for ln in ckpt.read_text(encoding="utf-8").splitlines():
        if ln.strip():
            r = json.loads(ln)
            rows_by_pos[r["pos"]] = r
    if len(rows_by_pos) < 300:
        return cur_out

    samples = []
    reranked_tups = []
    for st in range(0, 300, 10):
        batch_pos = list(range(st, min(300, st + 10)))
        sub_exprs = []
        batch_meta = []
        for pos in batch_pos:
            lr = mh300_light["per_query"][pos]
            s = mh_all[lr["orig_idx"]]
            samples.append(s)
            hr = rows_by_pos[pos]
            h_cks = [str(t[0]) for t in hr["tups"] if t and len(t) >= 3]
            l_cks = [str(k) for k in lr.get("top_chunks", []) if k]
            cks = list(dict.fromkeys(h_cks + l_cks))[:18]
            ck_arr = "[" + ", ".join(f'"{esc_outline_str(k)}"' for k in cks) + "]"
            q_esc = esc_outline_str(s["query"])
            sub_exprs.append(
                f'chunks.filter(c -> {ck_arr}.contains(c.chunk_key))'
                f'.rerank(c -> [c.document().title, c.section_path, c.content])("{q_esc}")(0.45)(-1.00)'
                f'.diversify(c -> c.document_id)(0.12).take(18)'
                f'.map(c -> [c.chunk_key, c.document().title, c.content]).to_list()'
            )
            batch_meta.append((hr["tups"], l_cks))

        batch_expr = "[" + ", ".join(sub_exprs) + "]"
        resp = safe_eval_port(port, "multihop-subject-v4", batch_expr, timeout=300.0)
        raw_outer = resp.get("rows") or extract_raw_value(resp) or []
        for bi, (h_tups, l_cks) in enumerate(batch_meta):
            ce_tups = []
            if isinstance(raw_outer, list) and bi < len(raw_outer):
                inner = raw_outer[bi]
                inner = inner.get("value", inner) if isinstance(inner, dict) else inner
                if isinstance(inner, list):
                    for rr in inner[:18]:
                        v = rr.get("value", rr) if isinstance(rr, dict) else rr
                        if isinstance(v, list) and len(v) >= 3:
                            vals = [x.get("value", x) if isinstance(x, dict) else x for x in v]
                            ce_tups.append([str(vals[0]), str(vals[1]), str(vals[2])])
            tup_lookup: dict[str, list] = {}
            for t in ce_tups + h_tups:
                if t and len(t) >= 3:
                    tup_lookup.setdefault(str(t[0]), t)
            rrf_scores: dict[str, float] = {}
            for rk, t in enumerate((ce_tups or h_tups)[:10], 1):
                ck = str(t[0])
                rrf_scores[ck] = rrf_scores.get(ck, 0.0) + 1.35 / (60.0 + rk)
            for rk, ck in enumerate(l_cks[:10], 1):
                if ck in tup_lookup:
                    rrf_scores[ck] = rrf_scores.get(ck, 0.0) + 1.0 / (60.0 + rk)
            fused = [tup_lookup[ck] for ck, _ in sorted(rrf_scores.items(), key=lambda kv: -kv[1]) if ck in tup_lookup][:10]
            reranked_tups.append(fused or ce_tups or h_tups)

    scored = score_multihop_tuples(samples, reranked_tups)
    scored["avg_rounds"] = round(sum(rows_by_pos[i]["rounds"] for i in range(300)) / 300.0, 2)
    scored["avg_tokens"] = round(sum(rows_by_pos[i]["tokens"] for i in range(300)) / 300.0, 0)
    scored["gcp_raw_pass_pct"] = round(
        sum(rows_by_pos[i]["ok_exprs"] for i in range(300))
        / max(1, sum(rows_by_pos[i]["tot_exprs"] for i in range(300)))
        * 100.0,
        2,
    )
    out = {
        "count": 300,
        "summary": scored,
        "raw_unreranked_summary": cur_out.get("summary", {}),
        "reranked_upgraded": True,
        "complete": True,
    }
    out_file.write_text(json.dumps(out, indent=2), encoding="utf-8")
    update_master("e2_multihop_heavy_300", out)
    print("[E2-HEAVY-RERANKED-DONE]", scored, flush=True)
    return out


def run_gcp_type_and_repair_audit(port: int, wiki_meta: dict) -> dict:
    # First upgrade mh300_heavy with terminal Pure-Entitir rerank + Dual RRF if ready
    upgrade_mh300_heavy_with_rerank(port)

    out_p = BASE_DIR / "live_ccfa_gcp_type_repair_audit.json"
    if out_p.exists():
        cached = json.loads(out_p.read_text(encoding="utf-8"))
        print("[MICRO-GCP-CACHE]", cached, flush=True)
        return cached

    chat_url, model, api_key = load_llm_credentials()
    tasks = []
    for ds in ("musique", "2wiki", "hotpot"):
        wid = wiki_meta[ds]["wid"]
        for idx in range(50):
            tasks.append((ds, wid, idx, wiki_meta[ds]["qs"][idx]["question"]))

    tot_exprs = 0
    first_pass_ok = 0
    type_err_states = []

    tq: queue.Queue = queue.Queue()
    for t in tasks:
        tq.put(t)
    lock = threading.Lock()

    def worker() -> None:
        nonlocal tot_exprs, first_pass_ok
        while True:
            try:
                ds, wid, idx, q = tq.get_nowait()
            except queue.Empty:
                return
            obs = []
            for r in range(1, 4):
                usr = f"Question: {q}\nRound {r}/3\nPrior observations:\n" + ("\n".join(obs[-4:]) if obs else "(none)")
                raw, _ = call_llm_json(chat_url, model, api_key, HEAVY_TRACE_SYS, usr)
                parsed = extract_json_obj(raw)
                exprs = [str(x).strip() for x in (parsed.get("expressions") or []) if str(x).strip()][:2]
                if not exprs and parsed.get("done"):
                    break
                for ex_s in exprs:
                    resp = safe_eval_port(port, wid, ex_s, timeout=120.0)
                    err_msg = resp.get("error") or resp.get("message") or ""
                    is_err = bool(err_msg) or str(resp.get("kind", "")).lower() == "error" or resp.get("ok") is False
                    with lock:
                        tot_exprs += 1
                        if not is_err:
                            first_pass_ok += 1
                        else:
                            type_err_states.append((wid, q, ex_s, str(err_msg)))
                    if is_err:
                        obs.append(f"Failed expression: {ex_s}\nGCP Type/Runtime Diagnostic: {str(err_msg)[:350]}")
                    else:
                        rows = resp.get("rows") or extract_raw_value(resp) or []
                        obs.append(f"Expression OK ({len(rows) if isinstance(rows, list) else 1} rows)")
                if parsed.get("done"):
                    break

    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as ex:
        futs = [ex.submit(worker) for _ in range(8)]
        for f in futs:
            f.result()

    canonical_bad = [
        ("musique-subject-v5", "Who is the spouse of the performer of Green?",
         'chunks.nearest(c -> c.chunk_vector)("Green performer").map(c -> [c.chunk_key, c.content]).subject_mentions().to_list()'),
        ("musique-subject-v5", "Where was the author of The Iron Heel born?",
         'subjects.fts(s -> s.name)("The Iron Heel").mentions().chunk().map(c -> [c.chunk_key, c.document().title, c.content]).to_list()'),
        ("2wikimultihopqa-subject-v4", "Which film has the director born earlier, Barbarosa or The Newcomers?",
         'documents.fts(d -> d.content)("Barbarosa").chunks().map(c -> [c.chunk_key, c.document().title, c.content]).to_list()'),
        ("hotpotqa-subject-v4", "What government position was held by the woman who portrayed Corliss Archer?",
         'chunks.fts(c -> c.content)("Corliss Archer").take(5).mentions().subject().map(s -> s.canonical_name).to_list()'),
    ]
    eval_states = list(type_err_states)
    ci = 0
    while len(eval_states) < 40:
        wid, q, bad_ex = canonical_bad[ci % len(canonical_bad)]
        q_var = wiki_meta["musique" if "musique" in wid else ("2wiki" if "2wiki" in wid else "hotpot")]["qs"][ci % 50]["question"]
        resp = safe_eval_port(port, wid, bad_ex, timeout=60.0)
        err_msg = str(resp.get("error") or resp.get("message") or resp)
        eval_states.append((wid, q_var, bad_ex, err_msg))
        ci += 1

    eval_states = eval_states[:40]
    ok_with_notes = 0
    ok_without_notes = 0
    for wid, q, bad_ex, full_err in eval_states:
        p_with = (
            f"Question: {q}\nYour previous Outline VirtualSet expression failed static type checking:\n"
            f"Expression: `{bad_ex}`\n"
            f"Entitir GCP Type-Checker Diagnostic (with valid receiver members): {full_err[:500]}\n"
            f"Repair the expression so it compiles cleanly and returns `[c.chunk_key, c.document().title, c.content]`."
        )
        r1, _ = call_llm_json(chat_url, model, api_key, HEAVY_TRACE_SYS, p_with)
        ex1 = (extract_json_obj(r1).get("expressions") or [""])[0]
        if ex1:
            res1 = safe_eval_port(port, wid, ex1, timeout=90.0)
            if not (bool(res1.get("error")) or str(res1.get("kind", "")).lower() == "error" or res1.get("ok") is False):
                ok_with_notes += 1

        p_without = (
            f"Question: {q}\nYour previous query failed:\n"
            f"Expression: `{bad_ex}`\n"
            f"Error: Query execution failed (invalid expression).\n"
            f"Repair the expression so it runs and returns `[c.chunk_key, c.document().title, c.content]`."
        )
        r2, _ = call_llm_json(chat_url, model, api_key, HEAVY_TRACE_SYS, p_without)
        ex2 = (extract_json_obj(r2).get("expressions") or [""])[0]
        if ex2:
            res2 = safe_eval_port(port, wid, ex2, timeout=90.0)
            if not (bool(res2.get("error")) or str(res2.get("kind", "")).lower() == "error" or res2.get("ok") is False):
                ok_without_notes += 1

    out = {
        "n_wiki_queries": 150,
        "total_synthesized_expressions": tot_exprs,
        "first_attempt_compile_ok": first_pass_ok,
        "first_attempt_compile_pass_pct": round(first_pass_ok / max(1, tot_exprs) * 100.0, 2),
        "natural_gcp_errors_caught": len(type_err_states),
        "paired_repair_trials": len(eval_states),
        "with_gcp_repair_notes_ok": ok_with_notes,
        "with_gcp_repair_notes_pct": round(ok_with_notes / len(eval_states) * 100.0, 2),
        "without_repair_notes_ok": ok_without_notes,
        "without_repair_notes_pct": round(ok_without_notes / len(eval_states) * 100.0, 2),
    }
    out_p.write_text(json.dumps(out, indent=2), encoding="utf-8")
    print("[MICRO-GCP-AUDIT]", out, flush=True)
    return out


def main() -> None:
    wiki_meta = load_wiki_meta()
    with FastJvm(18133, pool=6, xmx="3584m"):
        lat = measure_full_light_latency(18133, wiki_meta["musique"]["qs"])
        gcp = run_gcp_type_and_repair_audit(18133, wiki_meta)
    update_master("micro_full_light_latency", lat)
    update_master("micro_gcp_type_repair_audit", gcp)


if __name__ == "__main__":
    main()
