#!/usr/bin/env python3
"""Run the fresh old-protocol A/B: 0.1.0 jar vs current jar, 200 matches.

Protocol matches PHASE36_0_1_0_BASELINE_REPORT.md:
- seeds 20270001-20270050, targetTeam 1 and 2 (100 matches per jar)
- original map: maps/skirmish/[p3]King of the Middle_spectator_1v1 (2AI).tmx
- classifier jar only; no external mods; no Area Control
- 36,000 ticks, tickIntervalTicks=480, Impossible prefs, observeOnly=false
- same headless runner / RWX-windows-x64-1.2.1.jar

This helper does not modify jars, sources, maps, mods, or baseline files.
It parses only stdout.txt and commander-logs/report-t*.txt (no journal dump).
"""
from __future__ import annotations

import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from datetime import UTC, datetime
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import run_ab as ab  # noqa: E402
import run_regression as reg  # noqa: E402

ROOT = HERE.parent
OUT_ROOT = HERE / "ab-runs-old-protocol-200"
OUT_JSON = ROOT / "OLD_PROTOCOL_AB_RESULTS.json"
PROTOCOL_MAP = "[p3]King of the Middle_spectator_1v1 (2AI).tmx"
TICKS = 36000
INTERVAL = 480
SEEDS = list(range(20270001, 20270051))
WORKERS_DEFAULT = 6

JARS = {
    "0.1.0": {
        "path": ROOT / "dist/rw-commander-0.1.0.jar",
        "expectedSha256": "d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920",
    },
    "current": {
        "path": ROOT / "dist/rw-commander.jar",
        "expectedSha256": "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8",
    },
}


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def verify_jar(label: str) -> str:
    spec = JARS[label]
    actual = sha256(spec["path"])
    if actual != spec["expectedSha256"]:
        raise SystemExit(
            f"jar hash mismatch for {label}: {actual} != {spec['expectedSha256']}"
        )
    return actual


def team_letter(team_id: int) -> str:
    return chr(ord("A") + team_id)


def parse_report(report: str) -> dict:
    m = re.search(r"^decisions:\s*(\d+)\s*$", report, re.M)
    decisions = int(m.group(1)) if m else None
    modes = {}
    for name, count, pct in re.findall(
            r"^selection mode (.+?):\s*(\d+) \(([\d.]+)%\)\s*$", report, re.M):
        modes[name] = {"count": int(count), "pct": float(pct)}
    pm = re.search(
        r"^posture changes \(command bundle to a different command bundle\):\s*(\d+)"
        r" \(([\d.]+) per minute\)\s*$", report, re.M)
    posture_count = int(pm.group(1)) if pm else None
    posture_per_minute = float(pm.group(2)) if pm else None
    pl = re.search(r"^posture change log:\s*(.*)$", report, re.M)
    posture_log_raw = pl.group(1).strip() if pl else ""
    top_posture = [x.strip() for x in posture_log_raw.split("|") if x.strip()]
    truncated = bool(re.search(r"\.\.\. \(\d+ more\)", posture_log_raw))
    top_posture = [x for x in top_posture if not x.startswith("... (")][:5]

    def bundles(section_header: str) -> dict:
        idx = report.find(section_header)
        if idx < 0:
            return {}
        tail = report[idx + len(section_header):]
        out = {}
        for line in tail.splitlines():
            if not line.strip():
                if out:
                    break
                continue
            bm = re.match(r"^([A-Za-z0-9_]+):\s*(\d+)\s*$", line.strip())
            if bm:
                out[bm.group(1)] = int(bm.group(2))
            elif out:
                break
        return out

    l1_bundles = bundles("Layer 1 bundles:")
    l2_bundles = bundles("== Decision bundles ==")
    l1_hold = l1_bundles.get("L1_HOLD", 0)
    l2_hold = l2_bundles.get("hold", 0)
    tm = re.search(r"^ticks observed:\s*(\d+)\s*->\s*(\d+)", report, re.M)
    observed_start = int(tm.group(1)) if tm else None
    observed_end = int(tm.group(2)) if tm else None
    err = re.search(r"^error count:\s*(\d+)\s*$", report, re.M)
    failed = re.search(r"^orders failed:\s*(\d+)\s*$", report, re.M)
    return {
        "decisions": decisions,
        "selectionModes": modes,
        "postureChangeCount": posture_count,
        "postureChangesPerMinute": posture_per_minute,
        "topPostureChanges": top_posture,
        "postureLogTruncated": truncated,
        "l1Bundles": l1_bundles,
        "l1HoldCount": l1_hold,
        "l1HoldPct": round(100.0 * l1_hold / decisions, 2) if decisions else None,
        "l2Bundles": l2_bundles,
        "l2HoldCount": l2_hold,
        "l2HoldPct": round(100.0 * l2_hold / decisions, 2) if decisions else None,
        "observedStartTick": observed_start,
        "observedEndTick": observed_end,
        "errorCount": int(err.group(1)) if err else None,
        "ordersFailed": int(failed.group(1)) if failed else None,
    }


def classify_outcome(log_text: str, target_team: int) -> dict:
    own = team_letter(target_team)
    opponent = team_letter(3 - target_team)
    no_start = set(re.findall(
        r"Not showing defeated message:[^\n]*?had no starting units \(Team: ([A-Z])\)",
        log_text))
    defeated = set(re.findall(
        r"sendSystemMessage:[^\n]*?(?:was defeated|has been wiped out) \(Team: ([A-Z])\)",
        log_text))
    terminal = re.search(r"match terminal \(tick (\d+)\)", log_text)
    stopped = re.search(r"Headless session stopped at tick (\d+)", log_text)
    if own in no_start:
        outcome, label = "U", "n/a (commanded team had no starting units)"
    elif own in defeated:
        outcome, label = "L", "commander-team loss"
    elif opponent in defeated and own not in defeated:
        outcome, label = "W", "commander-team win"
    elif defeated:
        outcome, label = "U", "inconclusive (defeat recorded, other teams remain)"
    elif stopped and int(stopped.group(1)) >= TICKS:
        outcome, label = "U", "tick limit (no defeat line)"
    else:
        outcome, label = "U", "unknown (no terminal marker)"
    return {
        "outcome": outcome,
        "outcomeLabel": label,
        "commandedTeamLetter": own,
        "opponentTeamLetter": opponent,
        "noStartTeams": sorted(no_start),
        "defeatedTeams": sorted(defeated),
        "terminalTick": int(terminal.group(1)) if terminal else None,
        "stoppedTick": int(stopped.group(1)) if stopped else None,
        "durationTicks": int(terminal.group(1)) if terminal else (
            int(stopped.group(1)) if stopped else None),
    }


def run_one(label: str, seed: int, target_team: int) -> dict:
    spec = JARS[label]
    jar_path = spec["path"]
    expected = spec["expectedSha256"]
    name = f"oldproto-ab-{label}-t{target_team}-active-s{seed}"
    home = OUT_ROOT / name
    if home.exists():
        shutil.rmtree(home)
    (home / "mods/units").mkdir(parents=True)
    reg.link_or_copy(jar_path, home / "mods/units/rw-commander.jar")
    (home / "preferences.toml").write_text(ab.impossible_prefs(), encoding="utf-8")

    jar_sha_before = sha256(jar_path)
    copy_sha_before = sha256(home / "mods/units/rw-commander.jar")
    props = {
        "rwcommander.targetTeam": target_team,
        "rwcommander.observeOnly": "false",
        "rwcommander.team1.rng_seed": seed,
        "rwcommander.tickIntervalTicks": INTERVAL,
    }
    cmd = [str(reg.JAVA), reg.TURBO_PROP, f"-Dlaunch.dir={home.as_posix()}",
           f"-Drwx.assetsDir={reg.ASSETS.as_posix()}"]
    for k, v in props.items():
        cmd.append(f"-D{k}={v}")
    cmd += ["-cp", str(reg.DESKTOP_JAR), "io.github.rwx.DesktopMain", "--headless",
            f"--map=maps/skirmish/{PROTOCOL_MAP}", f"--ticks={TICKS}"]
    out_file = home / "stdout.txt"
    env = os.environ.copy()
    env["APPDATA"] = str(home / "appdata")
    t0 = time.time()
    timed_out = False
    rc = None
    proc_error = None
    try:
        with open(out_file, "w", encoding="utf-8", errors="replace") as fh:
            proc = subprocess.run(cmd, cwd=str(ROOT), stdout=fh, stderr=subprocess.STDOUT,
                                   env=env, timeout=int(TICKS / 60) + 180)
        rc = proc.returncode
    except subprocess.TimeoutExpired:
        timed_out = True
    except Exception as exc:  # noqa: BLE001
        proc_error = f"{type(exc).__name__}: {exc}"
    elapsed = time.time() - t0

    jar_sha_after = sha256(jar_path)
    copy_sha_after = sha256(home / "mods/units/rw-commander.jar") if (
        home / "mods/units/rw-commander.jar").exists() else None
    jar_hash_ok = (
        jar_sha_before == expected and copy_sha_before == expected
        and jar_sha_after == expected and copy_sha_after == expected
    )

    log_text = out_file.read_text(encoding="utf-8", errors="replace") if out_file.exists() else ""
    report_files = sorted((home / "commander-logs").glob("report-*.txt"))
    report_path = report_files[0] if report_files else None
    report_text = (report_path.read_text(encoding="utf-8", errors="replace")
                    if report_path else "")
    parsed = parse_report(report_text) if report_text else {}
    outcome = classify_outcome(log_text, target_team)
    models_ready = "models=ready" in log_text
    area_control_disabled = (
        "Mod: 'Area Control' - Memory use:0.00 mb - disabled" in log_text)
    classifier_active = (
        "Mod: 'RW Commander Decision Classifier' - Memory use:" in log_text)
    mod_lines = [ln.strip() for ln in log_text.splitlines()
                  if "RustedWarfare: Mod:" in ln and "Memory use" in ln]
    gs = re.search(r"global Seed:\s*(\d+)", log_text)

    failure_reasons = []
    if timed_out:
        failure_reasons.append("timeout")
    if rc not in (0, None):
        failure_reasons.append(f"exit_code_{rc}")
    if proc_error:
        failure_reasons.append(proc_error)
    if not jar_hash_ok:
        failure_reasons.append("jar_sha256_mismatch")
    if not report_path:
        failure_reasons.append("missing_report")
    if report_text and not models_ready:
        failure_reasons.append("models_not_ready")
    if log_text and not area_control_disabled:
        failure_reasons.append("area_control_not_disabled")
    if log_text and not classifier_active:
        failure_reasons.append("classifier_not_active")

    status = "completed"
    final_outcome = outcome["outcome"]
    final_label = outcome["outcomeLabel"]
    if timed_out:
        status = "timed_out"
        final_outcome = "TIMEOUT"
        final_label = "timed out"
    elif failure_reasons:
        status = "failed"
        final_outcome = "FAILED"
        final_label = "failed: " + ", ".join(failure_reasons)

    return {
        "name": name,
        "jar": label,
        "jarPath": str(jar_path),
        "jarSha256": jar_sha_after,
        "jarSha256Before": jar_sha_before,
        "jarCopySha256": copy_sha_after,
        "jarCopySha256Before": copy_sha_before,
        "expectedJarSha256": expected,
        "jarHashVerified": jar_hash_ok,
        "rwxJarPath": str(reg.DESKTOP_JAR),
        "rwxJarSha256": sha256(reg.DESKTOP_JAR),
        "seed": seed,
        "targetTeam": target_team,
        "commandedTeams": [target_team],
        "map": PROTOCOL_MAP,
        "ticks": TICKS,
        "tickInterval": INTERVAL,
        "observeOnly": False,
        "difficulty": "Impossible",
        "status": status,
        "failed": bool(failure_reasons) and not timed_out,
        "timedOut": timed_out,
        "failureReasons": failure_reasons,
        "rc": rc,
        "elapsedSec": round(elapsed, 2),
        "globalSeed": int(gs.group(1)) if gs else None,
        "stdoutPath": str(out_file),
        "reportPath": str(report_path) if report_path else None,
        "command": cmd,
        "modelsReady": models_ready,
        "areaControlDisabled": area_control_disabled,
        "classifierActive": classifier_active,
        "modLines": mod_lines,
        "outcome": final_outcome,
        "outcomeLabel": final_label,
        "errors": parsed.get("errorCount"),
        "failedOrders": parsed.get("ordersFailed"),
        **{k: v for k, v in outcome.items()
           if k not in ("outcome", "outcomeLabel")},
        **parsed,
    }


def sum_result(r: dict) -> dict:
    return {
        "jar": r["jar"],
        "seed": r["seed"],
        "targetTeam": r["targetTeam"],
        "outcome": r["outcome"],
        "durationTicks": r.get("durationTicks"),
        "decisions": r.get("decisions"),
        "errors": r.get("errors"),
        "failedOrders": r.get("failedOrders"),
        "jarSha256": r.get("jarSha256"),
    }


def build_payload(results: list[dict], workers: int, partial: bool) -> dict:
    results = sorted(results, key=lambda r: (r["seed"], r["targetTeam"], r["jar"]))
    summary = {}
    for label in JARS:
        sub = [r for r in results if r["jar"] == label and r["status"] == "completed"]
        summary[label] = {
            "matches": len(sub),
            "win": sum(1 for r in sub if r["outcome"] == "W"),
            "loss": sum(1 for r in sub if r["outcome"] == "L"),
            "unknown": sum(1 for r in sub if r["outcome"] == "U"),
            "failed": sum(1 for r in results if r["jar"] == label and r["status"] == "failed"),
            "timedOut": sum(1 for r in results if r["jar"] == label and r["status"] == "timed_out"),
        }
    return {
        "schema": "rw-commander-old-protocol-ab-v1",
        "date": datetime.now(UTC).isoformat(timespec="seconds"),
        "partial": partial,
        "workers": workers,
        "protocol": {
            "map": PROTOCOL_MAP,
            "mapPath": "test-assets/maps/skirmish/" + PROTOCOL_MAP,
            "mods": "classifier jar only; no external mods; no Area Control",
            "ticks": TICKS,
            "tickInterval": INTERVAL,
            "difficulty": "Impossible (run_ab.impossible_prefs)",
            "observeOnly": False,
            "runner": "io.github.rwx.DesktopMain --headless",
            "rwxJar": "rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar",
            "seeds": [
                {"seed": s, "targetTeam": t}
                for s in SEEDS for t in (1, 2)
            ],
            "totalMatches": len(SEEDS) * 2 * len(JARS),
        },
        "jars": {
            label: {
                "label": label,
                "path": str(spec["path"]),
                "expectedSha256": spec["expectedSha256"],
                "sha256": sha256(spec["path"]),
            }
            for label, spec in JARS.items()
        },
        "summary": summary,
        "results": results,
        "requiredFields": [
            "jar", "seed", "targetTeam", "outcome", "durationTicks",
            "decisions", "errors", "failedOrders", "jarSha256",
        ],
    }


def write_json(payload: dict) -> None:
    tmp = OUT_JSON.with_suffix(".json.tmp")
    tmp.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    os.replace(tmp, OUT_JSON)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--workers", type=int, default=WORKERS_DEFAULT)
    ap.add_argument("--smoke", action="store_true",
                    help="Run only seed 20270001 team 1 for both jars (separate output paths)")
    args = ap.parse_args()

    global OUT_ROOT, OUT_JSON
    if args.smoke:
        OUT_ROOT = HERE / "ab-runs-old-protocol-smoke"
        OUT_JSON = ROOT / "OLD_PROTOCOL_AB_SMOKE_RESULTS.json"

    for label in JARS:
        sha = verify_jar(label)
        print(f"JAR {label} path={JARS[label]['path']} sha256={sha}", flush=True)
    if not (reg.ASSETS / "maps/skirmish" / PROTOCOL_MAP).is_file():
        raise SystemExit(f"map missing: {reg.ASSETS / 'maps/skirmish' / PROTOCOL_MAP}")

    OUT_ROOT.mkdir(parents=True, exist_ok=True)
    jobs = []
    if args.smoke:
        jobs = [("0.1.0", 20270001, 1), ("current", 20270001, 1)]
    else:
        for seed in SEEDS:
            for team in (1, 2):
                for label in ("0.1.0", "current"):
                    jobs.append((label, seed, team))

    results: list[dict] = []
    print(f"starting {len(jobs)} matches with workers={args.workers}", flush=True)
    with ThreadPoolExecutor(max_workers=args.workers) as ex:
        futures = {ex.submit(run_one, *job): job for job in jobs}
        for i, fut in enumerate(as_completed(futures), start=1):
            label, seed, team = futures[fut]
            try:
                r = fut.result()
            except Exception as exc:  # noqa: BLE001
                r = {
                    "name": f"oldproto-ab-{label}-t{team}-active-s{seed}",
                    "jar": label, "seed": seed, "targetTeam": team,
                    "status": "failed", "failed": True, "timedOut": False,
                    "outcome": "FAILED", "outcomeLabel": f"exception: {type(exc).__name__}: {exc}",
                    "failureReasons": [f"exception: {type(exc).__name__}: {exc}"],
                    "jarSha256": None, "durationTicks": None, "decisions": None,
                    "errors": None, "failedOrders": None,
                }
            results.append(r)
            print(
                f"[{i}/{len(jobs)}] {label} s={seed} t={team} "
                f"status={r.get('status')} outcome={r.get('outcome')} "
                f"dur={r.get('durationTicks')} dec={r.get('decisions')} "
                f"err={r.get('errors')} failedOrders={r.get('failedOrders')} "
                f"elapsed={r.get('elapsedSec')}s",
                flush=True,
            )
            write_json(build_payload(results, args.workers, partial=True))

    for label in JARS:
        verify_jar(label)
    payload = build_payload(results, args.workers, partial=False)
    write_json(payload)
    print(f"WROTE {OUT_JSON} runCount={len(results)} summary={payload['summary']}",
          flush=True)
    return 0 if all(r.get("status") == "completed" for r in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
