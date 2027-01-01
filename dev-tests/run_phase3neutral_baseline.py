#!/usr/bin/env python3
"""Run the frozen Phase 3.6 jar with all Phase 3.5 flags off and economy neutral.

Approximates pre-Phase-3.5 (Phase 3) behavior without modifying the jar.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import datetime
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import run_ab as ab  # noqa: E402
import run_regression as reg  # noqa: E402

ROOT = HERE.parent
BASELINE_JAR = ROOT / "dist/rw-commander.jar"
EXPECTED_JAR_SHA = "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8"
OVERRIDE = HERE / "rwcommander-scoring.phase3neutral.properties"
OUT_ROOT = HERE / "ab-runs-phase3neutral"
OUT_JSON = ROOT / "PHASE3_NEUTRAL_RESULTS.json"
MAP = "[p3]King of the Middle_spectator_1v1 (2AI).tmx"
TICKS = 36000
INTERVAL = 480
SEEDS = list(range(20270001, 20270051))


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def verify_jar() -> str:
    sha = sha256(BASELINE_JAR)
    if sha != EXPECTED_JAR_SHA:
        raise SystemExit(f"phase35 jar hash mismatch: {sha} != {EXPECTED_JAR_SHA}")
    return sha


def verify_run(result) -> dict:
    report = result["report"]
    if result["rc"] != 0:
        raise SystemExit(f"non-zero rc for {result['name']}: {result['rc']}")
    if result["journal"] is None or result["report_file"] is None:
        raise SystemExit(f"missing journal/report for {result['name']}")
    log_text = result["out"].read_text(encoding="utf-8", errors="replace")
    checks = {
        "reportPresent": bool(report),
        "modelsReady": "models=ready" in log_text,
        "errorCountZero": "error count: 0" in report,
        "ordersFailedZero": "orders failed: 0" in report,
    }
    if not all(checks.values()):
        raise SystemExit(f"run verification failed for {result['name']}: {checks}")
    return checks


def run_one(seed: int, target_team: int):
    name = f"bench-kingmiddle-phase3neutral-t{target_team}-active-s{seed}"
    props = {
        "rwcommander.targetTeam": target_team,
        "rwcommander.observeOnly": "false",
        "rwcommander.team1.rng_seed": seed,
        "rwcommander.tickIntervalTicks": INTERVAL,
        "rwcommander.scoringConfig": str(OVERRIDE),
        "rwcommander.feature.hardFeasibilityGate": "false",
        "rwcommander.feature.responseCurves": "false",
        "rwcommander.feature.multiplicativeScoring": "false",
        "rwcommander.feature.momentumModifier": "false",
        "rwcommander.feature.replaceFixedSwitchGap": "false",
        "rwcommander.feature.beliefVisibility": "false",
        "rwcommander.feature.deterministicFallback": "false",
        "rwcommander.feature.productionRoles": "false",
        "rwcommander.feature.ownershipLanes": "false",
        "rwcommander.feature.deterministicTieBreak": "false",
    }
    t0 = time.time()
    result = reg.run_match(name, TICKS, props=props, map_name=MAP,
                            prefs_text=ab.impossible_prefs())
    checks = verify_run(result)
    analyzed = ab.analyze(result, TICKS, target_team, False, MAP, seed)
    analyzed["jarPath"] = str(BASELINE_JAR)
    analyzed["jarSha256"] = verify_jar()
    analyzed["runChecks"] = checks
    analyzed["cmd"] = (
        f'{reg.JAVA} -Drwx.headless.turbo=true -Dlaunch.dir="{(OUT_ROOT / name).as_posix()}" '
        f'-Drwx.assetsDir="{reg.ASSETS.as_posix()}" '
        f'-Drwcommander.targetTeam={target_team} -Drwcommander.observeOnly=false '
        f'-Drwcommander.team1.rng_seed={seed} -Drwcommander.tickIntervalTicks={INTERVAL} '
        f'-Drwcommander.scoringConfig="{OVERRIDE}" '
        f'-Drwcommander.feature.hardFeasibilityGate=false -Drwcommander.feature.responseCurves=false '
        f'-Drwcommander.feature.multiplicativeScoring=false -Drwcommander.feature.momentumModifier=false '
        f'-Drwcommander.feature.replaceFixedSwitchGap=false -Drwcommander.feature.beliefVisibility=false '
        f'-Drwcommander.feature.deterministicFallback=false -Drwcommander.feature.productionRoles=false '
        f'-Drwcommander.feature.ownershipLanes=false -Drwcommander.feature.deterministicTieBreak=false '
        f'-cp "{reg.DESKTOP_JAR}" io.github.rwx.DesktopMain --headless '
        f'--map=maps/skirmish/{MAP} --ticks={TICKS}'
    )
    return analyzed, time.time() - t0


def trim(r: dict) -> dict:
    for k in ("journalEntries", "logText", "reportText"):
        r.pop(k, None)
    return r


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--workers", type=int, default=4)
    ap.add_argument("--smoke", action="store_true",
                    help="Run only seed 20270001 team 1")
    args = ap.parse_args()

    sha = verify_jar()
    print(f"BASELINE_JAR={BASELINE_JAR}", flush=True)
    print(f"BASELINE_JAR_SHA256={sha}", flush=True)
    print(f"OUT_ROOT={OUT_ROOT}", flush=True)

    reg.MOD_JAR = BASELINE_JAR
    reg.RUNS = OUT_ROOT
    ab.AB_RUNS = OUT_ROOT
    OUT_ROOT.mkdir(parents=True, exist_ok=True)
    reg.ensure_assets()

    jobs = [(20270001, 1)] if args.smoke else [(s, t) for s in SEEDS for t in (1, 2)]

    first = jobs[0]
    print(f"== preflight seed={first[0]} team={first[1]}", flush=True)
    first_res, elapsed = run_one(*first)
    print(f"   rc={first_res['rc']} elapsed={elapsed:.1f}s result={first_res['result']} "
          f"decisions={first_res['decisions']} checks={first_res['runChecks']}", flush=True)
    results = [first_res]

    if not args.smoke:
        remaining = jobs[1:]
        with ThreadPoolExecutor(max_workers=args.workers) as ex:
            futures = {ex.submit(run_one, s, t): (s, t) for s, t in remaining}
            for i, fut in enumerate(as_completed(futures), start=1):
                s, t = futures[fut]
                r, elapsed = fut.result()
                results.append(r)
                print(f"   [{i}/{len(remaining)}] seed={s} team={t} rc={r['rc']} "
                      f"elapsed={elapsed:.1f}s result={r['result']} "
                      f"decisions={r['decisions']} failed={r['failedOrders']} "
                      f"errors={r['reportMeta'].get('error_count')}", flush=True)

    results.sort(key=lambda r: (r["seed"], r["targetTeam"]))
    verify_jar()
    payload = {
        "date": datetime.now().isoformat(timespec="seconds"),
        "jarPath": str(BASELINE_JAR),
        "jarSha256": sha,
        "ticks": TICKS,
        "interval": INTERVAL,
        "seeds": SEEDS,
        "map": MAP,
        "cases": [{"map": MAP, "targetTeam": t} for t in (1, 2)],
        "runCount": len(results),
        "results": [trim(r) for r in results],
    }
    OUT_JSON.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    print(f"WROTE {OUT_JSON} runCount={len(results)}", flush=True)


if __name__ == "__main__":
    main()
