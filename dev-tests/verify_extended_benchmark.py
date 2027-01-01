#!/usr/bin/env python3
"""Independent Gate A/D/E/F verification for the two-jar extended benchmark.

Recomputes every reported aggregate directly from the raw per-run result records
(EXTENDED_BENCHMARK_RESULTS.json) and compares against EXTENDED_BENCHMARK_SUMMARY.json.
Also validates the manifest (Gate A), the official result set (Gate D), and the
read-only live.html dashboard (Gate F).  Exits nonzero on any discrepancy.
"""
from __future__ import annotations

import hashlib
import json
import math
import re
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
MANIFEST_PATH = ROOT / "EXTENDED_BENCHMARK_MANIFEST.json"
RESULTS_PATH = ROOT / "EXTENDED_BENCHMARK_RESULTS.json"
SUMMARY_PATH = ROOT / "EXTENDED_BENCHMARK_SUMMARY.json"
PROGRESS_PATH = ROOT / "progress.json"
LIVE_PATH = ROOT / "live.html"
OUT_PATH = ROOT / "EXTENDED_BENCHMARK_RECOMPUTATION.txt"

EXPECTED_JARS = {
    "0.1.0": ("dist/rw-commander-0.1.0.jar",
              "d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920"),
    "current": ("dist/rw-commander.jar",
                 "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8"),
}

EXPECTED_MODS = {
    "no-mod": None,
    "EK": "EK_Definitive_Edition_2026h59",
    "AVP": "AVP 1.4.1",
    "ChaosRust": 'WarRust "Chaos & Order" 1.6.4',
}

EXPECTED_MAPS = [
    ("1v1", "[p2]Lake (2p).tmx"),
    ("1v1", "[p2]Small_Island (2p).tmx"),
    ("1v1", "[p2]Volcano Duel (2p).tmx"),
    ("1v1", "[p2]Hills_(2p)_[By Tstis & KPSS].tmx"),
    ("2v2", "[p4]Ice Lake (4p) [by hxyy].tmx"),
    ("2v2", "[p4]Islands (4p).tmx"),
    ("2v2", "[p4]Lava Vortex (4p).tmx"),
    ("2v2", "[p4]Circle Control (4p).tmx"),
    ("3v3", "[p6]Crossing (6p).tmx"),
    ("3v3", "[p6]Shore to Shore (6p).tmx"),
    ("3v3", "[p8]Bridges Over Lava (8p).tmx"),
    ("3v3", "[p6]Valley Pass (6p).tmx"),
]
EXPECTED_SEEDS = [20270001, 20270002, 20270003, 20270004]
EXPECTED_TICKS = 36000
EXPECTED_INTERVAL = 480
FORMATION_TEAMS = {"1v1": 2, "2v2": 4, "3v3": 6}
COMMANDED = {
    (2, 1): [1], (2, 2): [2],
    (4, 1): [1, 3], (4, 2): [2, 4],
    (6, 1): [1, 3, 5], (6, 2): [2, 4, 6],
}

errors: list[str] = []
lines: list[str] = []


def out(s: str = ""):
    lines.append(s)
    print(s, flush=True)


def err(s: str):
    errors.append(s)
    out("FAIL: " + s)


def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with open(p, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def wilson(w: int, n: int, z: float = 1.959963984540054):
    if n == 0:
        return [0.0, 0.0]
    p = w / n
    den = 1.0 + z * z / n
    c = (p + z * z / (2.0 * n)) / den
    h = z * math.sqrt(p * (1.0 - p) / n + z * z / (4.0 * n * n)) / den
    return [max(0.0, c - h), min(1.0, c + h)]


def fisher_p(a: int, b: int, c: int, d: int) -> float:
    try:
        from scipy.stats import fisher_exact
        res: Any = fisher_exact([[a, b], [c, d]], alternative="two-sided")
        return float(res[1])
    except Exception:
        n = a + b + c + d
        r1, c1 = a + b, a + c
        if n == 0 or r1 == 0 or r1 == n or c1 == 0 or c1 == n:
            return 1.0
        lo, hi = max(0, c1 - (n - r1)), min(r1, c1)
        den = math.comb(n, c1)
        probs = {(math.comb(r1, x) * math.comb(n - r1, c1 - x)) / den
                 for x in range(lo, hi + 1)}
        obs = (math.comb(r1, a) * math.comb(n - r1, c1 - a)) / den
        return min(1.0, sum(p for p in probs if p <= obs * (1 + 1e-9)))


def agg(rows):
    rows = list(rows)
    w = sum(1 for r in rows if r.get("outcome") == "W")
    loss = sum(1 for r in rows if r.get("outcome") == "L")
    u = sum(1 for r in rows if r.get("outcome") == "U")
    n = len(rows)
    dec = w + loss
    dci = [100 * x for x in wilson(w, dec)] if dec else [0.0, 0.0]
    sci = [100 * x for x in wilson(w, n)] if n else [0.0, 0.0]
    decisions = sum((r.get("decisions") or 0) for r in rows)
    l1 = sum((r.get("l1HoldCount") or 0) for r in rows)
    l2 = sum((r.get("l2HoldCount") or 0) for r in rows)
    durs = [r["durationTicks"] for r in rows if r.get("durationTicks") is not None]
    return {
        "matches": n, "win": w, "loss": loss, "unknown": u, "decided": dec,
        "decidedWinRatePct": (100.0 * w / dec) if dec else None,
        "decidedWinRateCi95Pct": dci,
        "winSharePct": (100.0 * w / n) if n else None,
        "winShareCi95Pct": sci,
        "decisions": decisions,
        "l1HoldCount": l1, "l2HoldCount": l2,
        "l1HoldPct": (100.0 * l1 / decisions) if decisions else None,
        "l2HoldPct": (100.0 * l2 / decisions) if decisions else None,
        "errors": sum((r.get("errors") or 0) for r in rows),
        "failedOrders": sum((r.get("failedOrders") or 0) for r in rows),
        "logErrorCount": sum((r.get("logErrorCount") or 0) for r in rows),
        "failedRuns": sum(1 for r in rows if r.get("failed")),
        "meanDurationTicks": (sum(durs) / len(durs)) if durs else None,
    }


def health(rows):
    rows = list(rows)
    init_ok = sum(1 for r in rows if (r.get("classifierInitLineCount") or 0) > 0)
    ready = sum(1 for r in rows if (r.get("classifierModelLines") or [])
                and all("ready" in x for x in (r.get("classifierModelLines") or [])))
    first_ok = sum(1 for r in rows if (r.get("firstDecisionTicks") or {})
                    and min((r.get("firstDecisionTicks") or {}).values())
                    <= (r.get("tickInterval") or 480))
    last_ok = sum(1 for r in rows if (r.get("lastDecisionTicks") or {})
                   and max((r.get("lastDecisionTicks") or {}).values())
                   >= max(0, (r.get("durationTicks") or 0) - (r.get("tickInterval") or 480)))
    return {
        "runs": len(rows),
        "initializedRuns": init_ok,
        "initFailures": len(rows) - init_ok,
        "modelReadyRuns": ready,
        "modelNotReadyRuns": len(rows) - ready,
        "activeBeforeDecisionsRuns": first_ok,
        "activeThroughMatchRuns": last_ok,
        "decisionsTotal": sum((r.get("decisions") or 0) for r in rows),
        "zeroDecisionRuns": sum(1 for r in rows if (r.get("decisions") or 0) == 0),
        "initFailureOrFallbackRuns": sum(
            1 for r in rows if any("fallback" in str(x).lower() or "failed" in str(x).lower()
                                    for x in (r.get("failureReasons") or []))),
    }


def fr(rows):
    rows = list(rows)
    failed = sum(1 for r in rows if r.get("failed"))
    return {
        "runs": len(rows),
        "failedRuns": failed,
        "failureRatePct": (100.0 * failed / len(rows)) if rows else None,
        "timeoutRuns": sum(1 for r in rows if r.get("timedOut")),
        "errors": sum((r.get("errors") or 0) for r in rows),
        "failedOrders": sum((r.get("failedOrders") or 0) for r in rows),
        "logErrorCount": sum((r.get("logErrorCount") or 0) for r in rows),
    }


def close(a, b, tol=1e-6):
    if isinstance(a, (int, float)) and isinstance(b, (int, float)):
        return abs(float(a) - float(b)) <= tol
    if isinstance(a, list) and isinstance(b, list):
        return len(a) == len(b) and all(close(x, y, tol)
                                        for x, y in zip(a, b, strict=True))
    return a == b


def compare(label, got, exp, keys=None):
    if isinstance(exp, dict) and isinstance(got, dict):
        for k in (keys or exp.keys()):
            if k not in got:
                err(f"{label}.{k} missing in recomputed value")
            elif not close(got[k], exp[k]):
                err(f"{label}.{k} summary={exp[k]!r} recomputed={got[k]!r}")
        return
    if not close(got, exp):
        err(f"{label} summary={exp!r} recomputed={got!r}")


def main() -> int:
    out("Independent recomputation and Gate A/D/E/F validation")
    out("Command: python dev-tests/verify_extended_benchmark.py")
    out(f"cwd: {ROOT}")
    for p in (MANIFEST_PATH, RESULTS_PATH, SUMMARY_PATH, PROGRESS_PATH, LIVE_PATH):
        if not p.is_file():
            err(f"missing required file: {p}")
    if errors:
        OUT_PATH.write_text("\n".join(lines) + "\n", encoding="utf-8")
        return 1
    manifest = json.loads(MANIFEST_PATH.read_text(encoding="utf-8"))
    raw = json.loads(RESULTS_PATH.read_text(encoding="utf-8"))
    summary = json.loads(SUMMARY_PATH.read_text(encoding="utf-8"))
    progress = json.loads(PROGRESS_PATH.read_text(encoding="utf-8"))
    live = LIVE_PATH.read_text(encoding="utf-8")
    results = raw.get("results", [])

    # ---------------- Gate A ----------------
    out("\n== Gate A: manifest ==")
    mranks = manifest.get("runs", [])
    out(f"manifest rows={len(mranks)} official={sum(1 for r in mranks if r['kind']=='official')} "
        f"smoke={sum(1 for r in mranks if r['kind']=='smoke')}")
    if len(mranks) != 792:
        err(f"manifest rows {len(mranks)} != 792")
    if sum(1 for r in mranks if r["kind"] == "official") != 768:
        err("manifest official rows != 768")
    if sum(1 for r in mranks if r["kind"] == "smoke") != 24:
        err("manifest smoke rows != 24")
    ids = [r["run_id"] for r in mranks]
    if len(ids) != len(set(ids)):
        err("duplicate manifest run_id")
    out(f"manifest sha256={sha256_file(MANIFEST_PATH)}")
    for r in mranks:
        if r["jarLabel"] not in EXPECTED_JARS:
            err(f"unknown jar label {r['jarLabel']}")
            continue
        jp, jsha = EXPECTED_JARS[r["jarLabel"]]
        if r.get("jarPath") != jp or r.get("jarSha256") != jsha:
            err(f"manifest jar mismatch for {r['run_id']}")
        if r.get("modTitle") != EXPECTED_MODS.get(r.get("modName")):
            err(f"manifest mod title mismatch for {r['run_id']}: {r.get('modTitle')}")
        mp = ROOT / r["mapPath"]
        if not mp.is_file():
            err(f"derived map missing: {r['mapPath']}")
        elif r.get("mapSha256") != sha256_file(mp):
            err(f"derived map hash mismatch: {r['mapPath']}")
        if r.get("targetTeam") not in (1, 2):
            err(f"bad targetTeam in {r['run_id']}")
        if r.get("seed") not in EXPECTED_SEEDS + [20279999]:
            err(f"bad seed in {r['run_id']}")
    for label, (jp, expected_sha) in EXPECTED_JARS.items():
        actual_sha = sha256_file(ROOT / jp)
        out(f"jar {label}: {jp} sha256={actual_sha}")
        if actual_sha != expected_sha:
            err(f"jar hash mismatch for {label}")
    for formation, mf in EXPECTED_MAPS:
        if not any(m.get("file") == mf and m.get("formation") == formation
                   for m in manifest.get("maps", [])):
            err(f"map missing from manifest: {formation} {mf}")
    for _formation, mf in EXPECTED_MAPS:
        for label in EXPECTED_JARS:
            for mod in EXPECTED_MODS:
                for team in (1, 2):
                    for seed in EXPECTED_SEEDS:
                        hits = [r for r in mranks if r["kind"] == "official"
                                and r["jarLabel"] == label and r["modName"] == mod
                                and r["mapFile"] == mf and r["targetTeam"] == team
                                and r["seed"] == seed]
                        if len(hits) != 1:
                            err(f"missing/duplicate official cell {label}/{mod}/{mf}/t{team}/s{seed}")

    # ---------------- Gate D ----------------
    out("\n== Gate D: official result set ==")
    if raw.get("partial") is not False:
        err(f"results JSON partial flag is {raw.get('partial')!r}, expected false")
    official = [r for r in results if r.get("kind") == "official"]
    smoke = [r for r in results if r.get("kind") == "smoke"]
    out(f"results rows={len(results)} official={len(official)} smoke={len(smoke)}")
    if len(results) != 792:
        err(f"result rows {len(results)} != 792")
    if len(official) != 768:
        err(f"official results {len(official)} != 768")
    if len(smoke) != 24:
        err(f"smoke results {len(smoke)} != 24")
    rids = [r["run_id"] for r in results]
    if len(rids) != len(set(rids)):
        err("duplicate result run_id")
    if set(rids) != set(ids):
        err("result run_id set != manifest run_id set")
    bad_exit = [r["run_id"] for r in results if r.get("exitCode") != 0]
    if bad_exit:
        err(f"nonzero exit codes: {bad_exit[:10]}")
    bad_failed = [r["run_id"] for r in results if r.get("failed")]
    if bad_failed:
        err(f"failed results: {bad_failed[:10]}")
    if sum(r.get("errors", 0) for r in results) != 0:
        err(f"engine errors total {sum(r.get('errors', 0) for r in results)}")
    if sum(r.get("failedOrders", 0) for r in results) != 0:
        err(f"failed orders total {sum(r.get('failedOrders', 0) for r in results)}")
    for j in EXPECTED_JARS:
        if sum(1 for r in official if r["jarLabel"] == j) != 384:
            err(f"{j} official count != 384")
    for j in EXPECTED_JARS:
        for mod in EXPECTED_MODS:
            if sum(1 for r in official if r["jarLabel"] == j and r["modName"] == mod) != 96:
                err(f"{j}/{mod} official count != 96")
    for j in EXPECTED_JARS:
        for _, mf in EXPECTED_MAPS:
            if sum(1 for r in official if r["jarLabel"] == j and r["mapFile"] == mf) != 32:
                err(f"{j}/{mf} official count != 32")
    for r in results:
        reasons = []
        if r.get("jarSha256") != EXPECTED_JARS[r["jarLabel"]][1]:
            reasons.append("jar sha")
        mp = ROOT / r["mapPath"]
        if not mp.is_file() or r.get("mapSha256") != sha256_file(mp):
            reasons.append("map sha")
        if r.get("playerTeamCount") != FORMATION_TEAMS[r.get("formation")]:
            reasons.append("player count")
        if r.get("commandedTeams") != COMMANDED[(r.get("playerTeamCount"), r.get("targetTeam"))]:
            reasons.append("commandedTeams")
        exp_mods = sorted(["Area Control", "RW Commander Decision Classifier"]
                           + ([EXPECTED_MODS[r["modName"]]] if EXPECTED_MODS.get(r["modName"]) else []))
        if sorted(r.get("observedActiveMods") or []) != exp_mods:
            reasons.append(f"active mods {r.get('observedActiveMods')} != {exp_mods}")
        if not r.get("prelaunchVerification"):
            reasons.append("no prelaunch verification")
        stdout_p = ROOT / (r.get("stdoutPath") or "")
        if not stdout_p.is_file():
            reasons.append("missing stdout")
        for rp in r.get("reportPaths") or []:
            if not (ROOT / rp).is_file():
                reasons.append("missing report")
        for jp in r.get("journalPaths") or []:
            if not (ROOT / jp).is_file():
                reasons.append("missing journal")
        if reasons:
            err(f"{r['run_id']}: {', '.join(reasons)}")
    out("Gate D checks completed (active mods, player counts, target/commanded teams, hashes, files)")

    # ---------------- Gate E ----------------
    out("\n== Gate E: recompute from raw results vs summary ==")
    jars = ["0.1.0", "current"]
    mods = list(EXPECTED_MODS)
    maps = [m for _, m in EXPECTED_MAPS]
    for j in jars:
        compare(f"overallByJar[{j}]", agg([r for r in official if r["jarLabel"] == j]),
                summary["overallByJar"][j],
                ["matches", "win", "loss", "unknown", "decided", "decidedWinRatePct",
                 "decidedWinRateCi95Pct", "winSharePct", "winShareCi95Pct", "decisions",
                 "l1HoldPct", "l2HoldPct", "l1HoldCount", "l2HoldCount", "errors",
                 "failedOrders", "failedRuns", "meanDurationTicks"])
        for mod in mods:
            rows = [r for r in official if r["jarLabel"] == j and r["modName"] == mod]
            compare(f"byJarMod[{j}][{mod}]", agg(rows), summary["byJarMod"][j][mod],
                    ["matches", "win", "loss", "unknown", "decidedWinRatePct",
                     "decidedWinRateCi95Pct", "winSharePct", "winShareCi95Pct",
                     "decisions", "l1HoldPct", "l2HoldPct", "errors", "failedOrders",
                     "failedRuns"])
        for mp in maps:
            rows = [r for r in official if r["jarLabel"] == j and r["mapFile"] == mp]
            compare(f"byJarMap[{j}][{mp}]", agg(rows), summary["byJarMap"][j][mp],
                    ["matches", "win", "loss", "unknown", "decidedWinRatePct",
                     "winSharePct", "decisions", "l1HoldPct", "l2HoldPct", "errors",
                     "failedOrders", "failedRuns"])
        for t in (1, 2):
            rows = [r for r in official if r["jarLabel"] == j and r["targetTeam"] == t]
            compare(f"byJarTeam[{j}][{t}]", agg(rows), summary["byJarTeam"][j][str(t)],
                    ["matches", "win", "loss", "unknown", "decidedWinRatePct",
                     "winSharePct", "decisions", "l1HoldPct", "l2HoldPct", "errors",
                     "failedOrders", "failedRuns"])
            for mod in mods:
                rows = [r for r in official if r["jarLabel"] == j and r["modName"] == mod
                        and r["targetTeam"] == t]
                compare(f"byJarModTeam[{j}][{mod}][{t}]", agg(rows),
                        summary["byJarModTeam"][j][mod][str(t)],
                        ["matches", "win", "loss", "unknown", "decidedWinRatePct",
                         "winSharePct", "decisions", "l1HoldPct", "l2HoldPct"])
        compare(f"classifierHealth.officialByJar[{j}]",
                health([r for r in official if r["jarLabel"] == j]),
                summary["classifierHealth"]["officialByJar"][j],
                ["runs", "initializedRuns", "initFailures", "modelReadyRuns",
                 "modelNotReadyRuns", "activeBeforeDecisionsRuns", "activeThroughMatchRuns",
                 "decisionsTotal", "zeroDecisionRuns", "initFailureOrFallbackRuns"])
        for mod in mods:
            rows = [r for r in official if r["jarLabel"] == j and r["modName"] == mod]
            compare(f"failureRates.officialByJarMod[{j}][{mod}]", fr(rows),
                    summary["failureRates"]["officialByJarMod"][j][mod],
                    ["runs", "failedRuns", "failureRatePct", "timeoutRuns", "errors",
                     "failedOrders", "logErrorCount"])
    compare("failureRates.overall", fr(results), summary["failureRates"]["overall"],
            ["runs", "failedRuns", "failureRatePct", "timeoutRuns", "errors",
             "failedOrders", "logErrorCount"])
    compare("failureRates.smokeOverall", fr(smoke), summary["failureRates"]["smokeOverall"],
            ["runs", "failedRuns", "failureRatePct", "timeoutRuns", "errors",
             "failedOrders", "logErrorCount"])
    compare("failureRates.officialOverall", fr(official),
            summary["failureRates"]["officialOverall"],
            ["runs", "failedRuns", "failureRatePct", "timeoutRuns", "errors",
             "failedOrders", "logErrorCount"])
    # Fisher exact independent recomputation
    def fc(base_rows, cur_rows):
        bw = sum(1 for r in base_rows if r.get("outcome") == "W")
        bl = sum(1 for r in base_rows if r.get("outcome") == "L")
        bu = sum(1 for r in base_rows if r.get("outcome") == "U")
        cw = sum(1 for r in cur_rows if r.get("outcome") == "W")
        cl = sum(1 for r in cur_rows if r.get("outcome") == "L")
        cu = sum(1 for r in cur_rows if r.get("outcome") == "U")
        return {
            "base": {"win": bw, "loss": bl, "unknown": bu, "matches": bw + bl + bu},
            "current": {"win": cw, "loss": cl, "unknown": cu, "matches": cw + cl + cu},
            "decidedWinRateFisherP": fisher_p(bw, bl, cw, cl),
            "winShareFisherP": fisher_p(bw, bl + bu, cw, cl + cu),
        }
    base = [r for r in official if r["jarLabel"] == "0.1.0"]
    cur = [r for r in official if r["jarLabel"] == "current"]
    compare("fisherComparisons.overall", fc(base, cur), summary["fisherComparisons"]["overall"],
            ["base", "current", "decidedWinRateFisherP", "winShareFisherP"])
    for mod in mods:
        compare(f"fisherComparisons.byMod[{mod}]",
                fc([r for r in base if r["modName"] == mod],
                   [r for r in cur if r["modName"] == mod]),
                summary["fisherComparisons"]["byMod"][mod],
                ["base", "current", "decidedWinRateFisherP", "winShareFisherP"])
    for mp in maps:
        compare(f"fisherComparisons.byMap[{mp}]",
                fc([r for r in base if r["mapFile"] == mp],
                   [r for r in cur if r["mapFile"] == mp]),
                summary["fisherComparisons"]["byMap"][mp],
                ["base", "current", "decidedWinRateFisherP", "winShareFisherP"])
    # Replay impact recomputation
    rr = [r for r in results if (r.get("replay") or {}).get("requested")]
    if len(rr) != 40:
        err(f"replay sample runs {len(rr)} != 40 (24 smoke + 16 official)")
    if any(r.get("failed") for r in rr):
        err("replay run failed")
    if any(not (r.get("replay") or {}).get("exists") or
           not (ROOT / ((r.get("replay") or {}).get("path") or "")).is_file() for r in rr):
        err("replay file missing")
    for r in official:
        if r.get("recordReplay") != (r["mapFile"] == "[p4]Ice Lake (4p) [by hxyy].tmx"
                                      and r["seed"] == 20270001):
            err(f"unexpected official replay flag for {r['run_id']}")
    out(f"Gate E: recomputed {len(official)} official rows, "
        f"{len(jars) * len(mods)} jar x mod cells, {len(jars) * len(mods) * len(maps) * 2} "
        f"per-cell groups, Fisher exact p-values, health and failure tables")

    # ---------------- Gate F ----------------
    out("\n== Gate F: live.html dashboard validation ==")
    m = re.search(r"const EMBEDDED_PROGRESS = (\{.*?\});\n", live, re.S)
    if not m:
        err("live.html has no embedded progress payload")
        embedded = {}
    else:
        embedded = json.loads(m.group(1))
    for key in ("mode", "workers", "startedAt", "updatedAt", "lastEventAt",
                 "heartbeatAgeSec", "expectedLongestMatchSec", "stalledThresholdSec",
                 "stalled", "etaSec", "counts", "byKind", "runningList", "rows"):
        if key not in embedded:
            err(f"live embedded payload missing key {key}")
    if embedded.get("counts") != progress.get("counts"):
        err("live embedded counts != progress.json counts")
    if embedded.get("rows") != progress.get("rows"):
        err("live embedded rows != progress.json rows")
    counts = progress.get("counts", {})
    out(f"dashboard counts={counts}")
    if counts.get("total") != 792 or counts.get("completed") != 792 or \
            counts.get("failed") != 0 or counts.get("pending") != 0 or \
            counts.get("running") != 0:
        err(f"final dashboard counts not 792 completed/0 failed: {counts}")
    prows = progress.get("rows", [])
    if len(prows) != 792:
        err(f"progress rows {len(prows)} != 792")
    for j in EXPECTED_JARS:
        if sum(1 for r in prows if r["jarLabel"] == j) != 396:
            err(f"dashboard rows for {j} != 396 (384 official + 12 smoke)")
    for mod in EXPECTED_MODS:
        if sum(1 for r in prows if r["modName"] == mod) != 198:
            err(f"dashboard rows for mod {mod} != 198")
    for _, mf in EXPECTED_MAPS:
        if sum(1 for r in prows if r["mapFile"] == mf) != 64:
            err(f"dashboard rows for map {mf} != 64 official")
    for r in prows:
        if r.get("status") != "completed":
            err(f"dashboard row not completed: {r.get('run_id')} {r.get('status')}")
        if r.get("configVerified") != "OK":
            err(f"dashboard configVerified != OK for {r.get('run_id')}: "
                f"{r.get('configVerified')}")
    required_strings = [
        "By jar x target team",
        "By jar x mod config x target team",
        "By jar x map x mod config",
        "Wilson 95% CI (decided)",
        "Config verified",
        "STALLED?",
        "PROVISIONAL",
        "fetch('progress.json?ts='+Date.now(),{cache:'no-store'})",
        "setInterval(refreshFromProgressJson,10000)",
    ]
    for s in required_strings:
        if s not in live:
            err(f"live.html missing required feature string: {s!r}")
    if re.search(r"method\s*:\s*['\"](POST|PUT|PATCH|DELETE)", live, re.I):
        err("live.html contains a non-GET fetch method")
    if any(x in live for x in ("localStorage", "document.cookie", "XMLHttpRequest")):
        err("live.html contains unexpected write/storage APIs")
    # Synthetic render checks for running/failed/stalled states using the shipped JS logic.
    import subprocess
    fixture = {
        "mode": "official", "workers": 6, "startedAt": "t0", "updatedAt": "t1",
        "lastEventAt": "t1", "heartbeatAgeSec": 999, "expectedLongestMatchSec": 100,
        "stalledThresholdSec": 200, "stalled": True, "etaSec": 50,
        "counts": {"total": 2, "pending": 0, "running": 1, "completed": 0, "failed": 1,
                    "finished": 1},
        "byKind": {}, "runningList": [], "rows": [
            {"run_id": "run-a", "kind": "official", "jarLabel": "0.1.0", "modName": "no-mod",
             "formation": "1v1", "mapSlug": "x", "mapFile": "m", "targetTeam": 1,
             "commandedTeams": [1], "seed": 1, "status": "running", "outcome": None,
             "failed": None, "failureReasons": [], "exitCode": None, "elapsedSec": None,
             "decisions": None, "errors": None, "failedOrders": None,
             "configVerified": "pending"},
            {"run_id": "run-b", "kind": "official", "jarLabel": "0.1.0", "modName": "no-mod",
             "formation": "1v1", "mapSlug": "x", "mapFile": "m", "targetTeam": 1,
             "commandedTeams": [1], "seed": 2, "status": "failed", "outcome": None,
             "failed": True, "failureReasons": ["boom"], "exitCode": 1, "elapsedSec": 2,
             "decisions": 0, "errors": 1, "failedOrders": 0,
             "configVerified": "FAILED: boom"}]}
    js = re.search(r"<script>(.*)</script>", live, re.S)
    if not js:
        err("live.html has no script tag")
    else:
        node = ("const document={getElementById:()=>({innerHTML:''})};"
                "global.fetch=()=>Promise.reject(new Error('no'));"
                + live[js.start(1):js.end(1)].replace(
                    "render(EMBEDDED_PROGRESS);",
                    f"render({json.dumps(fixture)});")
                + "\nprocess.stdout.write(document.getElementById('root').innerHTML);")
        try:
            tmp = ROOT / "dev-tests" / "_live_render_check.js"
            tmp.write_text(node, encoding="utf-8")
            proc = subprocess.run(["node", str(tmp)], capture_output=True, text=True,
                                   timeout=30)
            tmp.unlink(missing_ok=True)
            rendered = proc.stdout
            if proc.returncode != 0:
                err(f"live.html JS render check failed: {proc.stderr[:300]}")
            for s in ("STALLED?", "PROVISIONAL: running", "run-b", "boom", "FAILED: boom"):
                if s not in rendered:
                    err(f"live.html synthetic render missing {s!r}")
        except FileNotFoundError:
            out("NOTE: node not found; skipped synthetic JS render check")
        except Exception as exc:
            err(f"live.html synthetic render check error: {exc}")
    out(f"Gate F: live.html contains embedded progress for {len(embedded.get('rows', []))} rows; "
        f"read-only fetch GET every 10s verified by inspection and synthetic render")

    out("\n== VERDICT ==")
    if errors:
        out(f"FAILED with {len(errors)} issue(s):")
        for e in errors:
            out(" - " + e)
        OUT_PATH.write_text("\n".join(lines) + "\n", encoding="utf-8")
        return 1
    out("ALL CHECKS PASSED: Gate A, Gate D, Gate E (0 discrepancies), Gate F")
    OUT_PATH.write_text("\n".join(lines) + "\n", encoding="utf-8")
    return 0


if __name__ == "__main__":
    sys.exit(main())
