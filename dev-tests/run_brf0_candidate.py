#!/usr/bin/env python3
"""Run the Phase 3.6 buildReserveFactor=0.0 candidate arm.

Uses the frozen dist/rw-commander.jar unchanged and applies only the runtime scoring
override -Drwcommander.scoringConfig=<dev-tests/rwcommander-scoring.brf0.properties>.
Runs the same 50 seeds x 2 target teams = 100 active matches as the prior
Phase 3.6 large benchmark.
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
EXPECTED_JAR_SHA = "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8"
OVERRIDE = HERE / "rwcommander-scoring.brf0.properties"
OUT_ROOT = HERE / "ab-runs-brf0"
OUT_JSON = ROOT / "PHASE36_BRF0_CANDIDATE_RESULTS.json"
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
    sha = sha256(reg.MOD_JAR)
    if sha != EXPECTED_JAR_SHA:
        raise SystemExit(f"jar hash mismatch: {sha} != {EXPECTED_JAR_SHA}")
    return sha


def verify_policy(result) -> dict:
    report = result["reportText"]
    m = None
    for line in report.splitlines():
        if line.startswith("policy:"):
            m = line
            break
    if m is None:
        raise SystemExit(f"no policy line in report for {result['name']}")
    checks = {
        "sourceOverride": "source=rwcommander-scoring.brf0.properties" in m,
        "buildReserveFactor0": "economyBuildReserveFactor=0.000" in m,
        "baseReserveFactor05": "economyBaseReserveFactor=0.500" in m,
        "defendDrawFactor15": "economyDefendDrawFactor=1.500" in m,
        "healthyFactor10": "economyHealthyFactor=1.000" in m,
        "minQuality020": "economyMinQuality=0.200" in m,
        "referenceCost500": "economyReferenceCost=500.000" in m,
        "minScoringFactor035": "economyMinScoringFactor=0.350" in m,
        "switchMargin020": "switchMargin=0.200" in m,
        "replaceFixedSwitchGapFalse": "replaceFixedSwitchGap=false" in m,
    }
    if not all(checks.values()):
        raise SystemExit(f"policy verification failed for {result['name']}: {checks}\n{m}")
    return {"policyLine": m, "checks": checks}


def run_one(seed: int, target_team: int):
    name = f"bench-kingmiddle-brf0-t{target_team}-active-s{seed}"
    props = {
        "rwcommander.targetTeam": target_team,
        "rwcommander.observeOnly": "false",
        "rwcommander.team1.rng_seed": seed,
        "rwcommander.tickIntervalTicks": INTERVAL,
        "rwcommander.scoringConfig": str(OVERRIDE),
    }
    t0 = time.time()
    result = reg.run_match(name, TICKS, props=props, map_name=MAP,
                            prefs_text=ab.impossible_prefs())
    analyzed = ab.analyze(result, TICKS, target_team, False, MAP, seed)
    analyzed["scoringOverride"] = str(OVERRIDE)
    analyzed["overrideJarSha256"] = verify_jar()
    analyzed["cmd"] = (
        f'{reg.JAVA} -Drwx.headless.turbo=true -Dlaunch.dir="{(OUT_ROOT / name).as_posix()}" '
        f'-Drwx.assetsDir="{reg.ASSETS.as_posix()}" '
        f'-Drwcommander.targetTeam={target_team} -Drwcommander.observeOnly=false '
        f'-Drwcommander.team1.rng_seed={seed} -Drwcommander.tickIntervalTicks={INTERVAL} '
        f'-Drwcommander.scoringConfig="{OVERRIDE}" '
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
                    help="Run only seed 20270001 team 1 and verify override policy")
    args = ap.parse_args()

    sha = verify_jar()
    if not OVERRIDE.is_file():
        raise SystemExit(f"missing override file: {OVERRIDE}")
    print(f"JAR_SHA256={sha}", flush=True)
    print(f"OVERRIDE={OVERRIDE}", flush=True)
    print(f"OUT_ROOT={OUT_ROOT}", flush=True)

    reg.RUNS = OUT_ROOT
    ab.AB_RUNS = OUT_ROOT
    OUT_ROOT.mkdir(parents=True, exist_ok=True)
    reg.ensure_assets()

    jobs = [(20270001, 1)] if args.smoke else [(s, t) for s in SEEDS for t in (1, 2)]

    # Preflight: run the first job alone and verify the runtime override actually loaded.
    first = jobs[0]
    print(f"== preflight seed={first[0]} team={first[1]}", flush=True)
    first_res, elapsed = run_one(*first)
    verify_policy(first_res)
    print(f"   rc={first_res['rc']} elapsed={elapsed:.1f}s policy OK "
          f"result={first_res['result']} decisions={first_res['decisions']}", flush=True)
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
        "jarPath": str(reg.MOD_JAR),
        "jarSha256": sha,
        "scoringOverride": str(OVERRIDE),
        "ticks": TICKS,
        "seeds": SEEDS,
        "mapScope": MAP,
        "cases": [{"map": MAP, "targetTeam": t} for t in (1, 2)],
        "runCount": len(results),
        "results": [trim(r) for r in results],
    }
    OUT_JSON.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    print(f"WROTE {OUT_JSON} runCount={len(results)}", flush=True)


if __name__ == "__main__":
    main()
