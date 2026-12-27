#!/usr/bin/env python3
"""Run the 1v1 inspector/spectator match:
  Team 1 = built-in AI on Impossible (no commander layer)
  Team 2 = built-in AI on Impossible + RW Commander Decision Classifier (ONNX)

Headless spectator-equivalent: no human team is present on the map.
Outputs go to dev-tests/runs/spectator-1v1-impossible/ and .../spectator-1v1-impossible.txt.

Usage:
  python dev-tests/run_spectator_impossible.py [--ticks 18000]
"""
import argparse
import json
import os
import re
import shutil
import subprocess
import sys
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import run_regression as rr  # noqa: E402

ROOT = rr.ROOT
RUNS = rr.RUNS
NAME = "spectator-1v1-impossible"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--ticks", type=int, default=18000)
    ap.add_argument("--difficulty", type=int, default=3, help="Rusted Warfare aiDifficulty (3 = Impossible)")
    args = ap.parse_args()

    for path in (rr.JAVA, rr.DESKTOP_JAR, rr.MOD_JAR, rr.ASSETS, rr.PREFS_TEMPLATE):
        if not path.exists():
            print(f"MISSING prerequisite: {path}")
            return 2
    RUNS.mkdir(parents=True, exist_ok=True)
    rr.ensure_assets()
    rr.make_spectator_map()

    home = RUNS / NAME
    if home.exists():
        shutil.rmtree(home)
    (home / "mods/units").mkdir(parents=True)
    rr.link_or_copy(rr.MOD_JAR, home / "mods/units/rw-commander.jar")
    prefs = rr.PREFS_TEMPLATE.read_text(encoding="utf-8")
    updated, count = re.subn(r'(?m)^aiDifficulty = ".*"$', f'aiDifficulty = "{args.difficulty}"', prefs)
    if count != 1:
        raise SystemExit(f"expected exactly one aiDifficulty line in preferences template, got {count}")
    (home / "preferences.toml").write_text(updated, encoding="utf-8")

    cmd = [str(rr.JAVA), f"-Dlaunch.dir={home.as_posix()}", f"-Drwx.assetsDir={rr.ASSETS.as_posix()}",
           "-Drwcommander.targetTeam=2", "-Drwcommander.team2.rng_seed=20261226",
           "-cp", str(rr.DESKTOP_JAR), "io.github.rwx.DesktopMain", "--headless",
           f"--map=maps/skirmish/{rr.SPECTATOR_MAP}", f"--ticks={args.ticks}"]
    out_file = RUNS / f"{NAME}.txt"
    env = os.environ.copy()
    env["APPDATA"] = str(home / "appdata")
    t0 = time.time()
    print(f"Running {args.ticks} ticks at aiDifficulty={args.difficulty} ...", flush=True)
    with open(out_file, "w", encoding="utf-8", errors="replace") as fh:
        proc = subprocess.run(cmd, cwd=str(ROOT), stdout=fh, stderr=subprocess.STDOUT,
                               env=env, timeout=int(args.ticks / 60) + 240)
    elapsed = time.time() - t0
    print(f"Finished rc={proc.returncode} in {elapsed:.1f}s")

    log_text = out_file.read_text(encoding="utf-8", errors="replace")
    pref_match = re.search(r'(?m)^aiDifficulty = "(.*)"$', (home / "preferences.toml").read_text(encoding="utf-8"))
    print("Engine difficulty preference in run dir:", pref_match.group(1) if pref_match else "missing")
    print("Outcome lines from engine log:")
    found = False
    for line in log_text.splitlines():
        if re.search(r"was defeated|is victorious|has been wiped out|is victorious", line, re.I):
            print("  " + line)
            found = True
    if not found:
        print("  (no team defeated/wiped/victorious message in engine log)")

    reports = sorted((home / "commander-logs").glob("report-*.txt"))
    if reports:
        rep = reports[-1].read_text(encoding="utf-8", errors="replace")
        print("\n=== REPORT: " + str(reports[-1]) + " ===")
        print(rep)
    else:
        print("No report generated")

    journals = sorted((home / "commander-logs").glob("commander-*.jsonl"))
    if journals:
        entries = []
        with open(journals[-1], encoding="utf-8") as fh:
            for line in fh:
                if line.strip():
                    entries.append(json.loads(line))
        print(f"Journal entries: {len(entries)}; first tick={entries[0]['tick'] if entries else None}; "
              f"last tick={entries[-1]['tick'] if entries else None}")
    return proc.returncode


if __name__ == "__main__":
    raise SystemExit(main())
