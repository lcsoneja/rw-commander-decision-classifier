#!/usr/bin/env python3
"""Run 5 fresh matches using the historical 0.1.0 89.8%-protocol.

This is a new helper; it does not modify the extended benchmark runner, the mod
source, or either jar.  It launches the same headless RWX desktop runner with
RWX-windows-x64-1.2.1.jar, dist/rw-commander-0.1.0.jar only (no external mods,
no Area Control), the original spectator map, Impossible preferences, 36,000
ticks, tick interval 480, observeOnly=false.

To respect the follow-up instruction to use text artefacts only and not read
the decompressed commander journals in full, this helper parses only stdout.txt
and commander-logs/report-t*.txt.
"""
from __future__ import annotations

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
BASELINE_JAR = ROOT / "dist/rw-commander-0.1.0.jar"
EXPECTED_JAR_SHA = "d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920"
OUT_ROOT = HERE / "ab-runs-old-protocol-5"
OUT_JSON = ROOT / "OLD_PROTOCOL_5_RESULTS.json"
PROTOCOL_MAP = "[p3]King of the Middle_spectator_1v1 (2AI).tmx"
TICKS = 36000
INTERVAL = 480
# Random SystemRandom.sample() draw from the 100 (seed, team) pairs
# (seeds 20270001-20270050 x teams {1,2}), constrained to include both teams.
PICKS = [
    (20270042, 2),
    (20270021, 2),
    (20270033, 1),
    (20270005, 1),
    (20270009, 2),
]
HISTORICAL = {
    "win": 88, "loss": 10, "unknown": 2, "matches": 100,
    "decidedWinRatePct": 89.80,
    "decidedCi95Pct": [82.23, 94.36],
    "winSharePct": 88.00,
    "winShareCi95Pct": [80.19, 93.00],
}


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def team_letter(team_id: int) -> str:
    return chr(ord("A") + team_id)


def parse_report(report: str) -> dict:
    m = re.search(r"^decisions:\s*(\d+)\s*$", report, re.M)
    decisions = int(m.group(1)) if m else 0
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
    top_posture = [x for x in top_posture

                    if not x.startswith("... (")][:5]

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
        "postureChangeLogRaw": posture_log_raw,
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
        "finalSection": report.split("== Match outcome (end / last known) ==")[-1].strip()
        if "== Match outcome (end / last known) ==" in report else "",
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


def run_one(seed: int, target_team: int) -> dict:
    name = f"oldproto-0.1.0-t{target_team}-active-s{seed}"
    home = OUT_ROOT / name
    if home.exists():
        shutil.rmtree(home)
    (home / "mods/units").mkdir(parents=True)
    # Only the classifier jar; no external mods and no Area Control.
    reg.link_or_copy(BASELINE_JAR, home / "mods/units/rw-commander.jar")
    (home / "preferences.toml").write_text(ab.impossible_prefs(), encoding="utf-8")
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
    with open(out_file, "w", encoding="utf-8", errors="replace") as fh:
        proc = subprocess.run(cmd, cwd=str(ROOT), stdout=fh, stderr=subprocess.STDOUT,
                               env=env, timeout=int(TICKS / 60) + 180)
    elapsed = time.time() - t0
    log_text = out_file.read_text(encoding="utf-8", errors="replace")
    report_files = sorted((home / "commander-logs").glob("report-*.txt"))
    report_path = report_files[0] if report_files else None
    report_text = (report_path.read_text(encoding="utf-8", errors="replace")
                    if report_path else "")
    parsed = parse_report(report_text)
    outcome = classify_outcome(log_text, target_team)
    active_mods = sorted(m for m in ("Area Control", "AVP", "EK Definitive Edition",
                                      "WarRust") if m in log_text)
    return {
        "name": name,
        "seed": seed,
        "targetTeam": target_team,
        "commandedTeams": [target_team],
        "map": PROTOCOL_MAP,
        "jarPath": str(BASELINE_JAR),
        "jarSha256": sha256(BASELINE_JAR),
        "rwxJarPath": str(reg.DESKTOP_JAR),
        "rwxJarSha256": sha256(reg.DESKTOP_JAR),
        "ticks": TICKS,
        "tickInterval": INTERVAL,
        "observeOnly": False,
        "difficulty": "Impossible",
        "command": cmd,
        "stdoutPath": str(out_file),
        "reportPath": str(report_path) if report_path else None,
        "rc": proc.returncode,
        "elapsedSec": round(elapsed, 2),
        "failed": proc.returncode != 0,
        "unexpectedExternalModsMentioned": active_mods,
        **outcome,
        **parsed,
    }


def main() -> int:
    jar_sha = sha256(BASELINE_JAR)
    if jar_sha != EXPECTED_JAR_SHA:
        raise SystemExit(f"0.1.0 jar hash mismatch: {jar_sha}")
    if not (reg.ASSETS / "maps/skirmish" / PROTOCOL_MAP).is_file():
        raise SystemExit(f"map missing: {reg.ASSETS / 'maps/skirmish' / PROTOCOL_MAP}")
    OUT_ROOT.mkdir(parents=True, exist_ok=True)
    print(f"0.1.0 jar sha256={jar_sha}", flush=True)
    print(f"picks={PICKS}", flush=True)
    results = []
    with ThreadPoolExecutor(max_workers=5) as ex:
        futures = {ex.submit(run_one, seed, team): (seed, team)
                   for seed, team in PICKS}
        for fut in as_completed(futures):
            seed, team = futures[fut]
            r = fut.result()
            results.append(r)
            print(f"seed={seed} targetTeam={team} outcome={r['outcome']} "
                  f"durationTicks={r['durationTicks']} decisions={r['decisions']} "
                  f"rc={r['rc']} elapsedSec={r['elapsedSec']}", flush=True)
    results.sort(key=lambda r: (r["seed"], r["targetTeam"]))
    w = sum(1 for r in results if r["outcome"] == "W")
    loss = sum(1 for r in results if r["outcome"] == "L")
    u = sum(1 for r in results if r["outcome"] == "U")
    decided = w + loss
    payload = {
        "date": datetime.now(UTC).isoformat(timespec="seconds"),
        "partial": False,
        "jarSha256": jar_sha,
        "rwxJarSha256": sha256(reg.DESKTOP_JAR),
        "protocol": {
            "jar": "dist/rw-commander-0.1.0.jar",
            "map": PROTOCOL_MAP,
            "mapPath": "test-assets/maps/skirmish/" + PROTOCOL_MAP,
            "mods": "classifier jar only; no external mods; no Area Control",
            "ticks": TICKS,
            "tickInterval": INTERVAL,
            "difficulty": "Impossible (run_ab.impossible_prefs)",
            "observeOnly": False,
            "runner": "io.github.rwx.DesktopMain --headless",
            "rwxJar": "rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar",
        },
        "picks": [{"seed": s, "targetTeam": t} for s, t in PICKS],
        "historical": HISTORICAL,
        "summary": {
            "matches": len(results), "win": w, "loss": loss, "unknown": u,
            "decided": decided,
            "decidedWinRatePct": (100.0 * w / decided) if decided else None,
            "winSharePct": (100.0 * w / len(results)) if results else None,
            "note": (
                "Directional only: n=5 cannot confirm or refute the historical "
                "88W/10L/2U (89.80% decided, 95% CI 82.23-94.36)."
            ),
        },
        "results": results,
    }
    OUT_JSON.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    print(f"WROTE {OUT_JSON}", flush=True)
    print(f"SUMMARY {payload['summary']}", flush=True)
    return 0 if all(r["rc"] == 0 for r in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
