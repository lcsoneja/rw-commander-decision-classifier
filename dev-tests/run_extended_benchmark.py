#!/usr/bin/env python3
"""Two-jar extended Rusted Warfare benchmark harness (measurement-only).

The harness never edits classifier logic, AI logic, map originals, or existing
frozen baselines.  It creates derived TMX copies under test-assets/bench-maps/
(teams shifted by +1) and records every run under
dev-tests/extended-benchmark-runs/<run_id>/.

Commands:
  manifest   build/verify derived maps, smoke-load them, write the manifest
  smoke      run the 24 smoke rows and enforce Gate B
  official   run the 768 official rows (requires Gate B pass)
  report     recompute summary, Markdown report and final results JSON
  all        manifest -> smoke -> official -> report
"""
from __future__ import annotations

import argparse
import gzip
import json
import math
import os
import re
import shutil
import subprocess
import sys
import threading
import time
import traceback
from collections import Counter
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
from typing import Any

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import bench_common as bc  # noqa: E402

ROOT = bc.ROOT
RUN_ROOT = bc.RUN_ROOT
MANIFEST_PATH = bc.MANIFEST_PATH
RESULTS_PATH = bc.RESULTS_PATH
SUMMARY_PATH = ROOT / "EXTENDED_BENCHMARK_SUMMARY.json"
PROGRESS_PATH = ROOT / "progress.json"
LIVE_PATH = ROOT / "live.html"
REPORT_PATH = ROOT / "EXTENDED_BENCHMARK_REPORT.md"
MAP_SMOKE_PATH = ROOT / "EXTENDED_BENCHMARK_MAP_SMOKE.json"
COMMANDS_PATH = ROOT / "EXTENDED_BENCHMARK_COMMANDS.txt"

REPORT_RESULT_DIR = RUN_ROOT / "results"
HISTORICAL_0_1_0 = {
    "sourceFiles": [
        "PHASE36_0_1_0_BASELINE_REPORT.md",
        "PHASE36_REGRESSION_REPORT.md",
        "PHASE36_0_1_0_BASELINE_ANALYSIS.json",
        "PHASE36_0_1_0_BASELINE_RESULTS.json",
    ],
    "protocol": ("50 seeds x 2 teams, [p3]King of the Middle_spectator_1v1 (2AI).tmx, "
                 "36,000 ticks, interval 480, Impossible"),
    "jarPath": "dist/rw-commander-0.1.0.jar",
    "jarSha256": "d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920",
    "win": 88, "loss": 10, "unknown": 2, "matches": 100,
    "decidedWinRatePct": 89.80,
    "decidedCi95Pct": [82.23, 94.36],
    "winSharePct": 88.00,
    "winShareCi95Pct": [80.19, 93.00],
}

# Official replay sample: one map, seed 20270001, both target teams, every jar x mod.
REPLAY_SAMPLE_MAP = "[p4]Ice Lake (4p) [by hxyy].tmx"
REPLAY_SAMPLE_SEED = 20270001

SMOKE_MAPS = {
    "1v1": "[p2]Lake (2p).tmx",
    "2v2": "[p4]Ice Lake (4p) [by hxyy].tmx",
    "3v3": "[p6]Crossing (6p).tmx",
}

MOD_BY_NAME = {m["name"]: m for m in bc.MOD_CONFIGS}
FIXED_MOD_TITLES = [t["title"] for t in bc.FIXED_HARNESS_MODS]
JAR_BY_LABEL = {j["label"]: j for j in bc.JARS}
MAP_BY_FILE = {m["file"]: m for m in bc.MAPS}


def iso_now() -> str:
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())


def rel(path: Path) -> str:
    try:
        return path.resolve().relative_to(ROOT.resolve()).as_posix()
    except Exception:
        return path.as_posix()


def team_letter(team_id: int) -> str:
    return chr(ord("A") + team_id)


def owned_teams(formation: str, target_team: int):
    return bc.commanded_teams(formation, target_team)


def opponent_teams(formation: str, target_team: int, player_count: int):
    commanded = set(owned_teams(formation, target_team))
    return [t for t in range(1, player_count + 1) if t not in commanded]


def wilson(w: int, n: int, z: float = 1.959963984540054):
    if n == 0:
        return [0.0, 0.0]
    p = w / n
    den = 1.0 + z * z / n
    c = (p + z * z / (2.0 * n)) / den
    h = z * math.sqrt(p * (1.0 - p) / n + z * z / (4.0 * n * n)) / den
    return [max(0.0, c - h), min(1.0, c + h)]


def sha256_file(path: Path) -> str:
    return bc.sha256_file(path)


def read_mod_title(mod_id: str) -> str:
    info = bc.MODS_UNITS / mod_id / "mod-info.txt"
    if not info.is_file():
        raise RuntimeError(f"installed mod folder missing mod-info.txt: {mod_id}")
    text = info.read_text(encoding="utf-8", errors="replace")
    m = re.search(r"(?m)^title\s*:\s*(.+?)\s*$", text)
    if not m:
        raise RuntimeError(f"installed mod {mod_id} has no title in mod-info.txt")
    return m.group(1).strip().strip('"')


def verify_installed_mods():
    out = {}
    for cfg in bc.MOD_CONFIGS:
        if not cfg.get("folderId"):
            continue
        title = read_mod_title(cfg["folderId"])
        if title != cfg["title"]:
            raise RuntimeError(
                f"installed mod title mismatch for {cfg['folderId']}: got {title!r}, "
                f"expected {cfg['title']!r}")
        out[cfg["folderId"]] = title
    return out


def verify_jars():
    out = {}
    for j in bc.JARS:
        p = ROOT / j["path"]
        if not p.is_file():
            raise RuntimeError(f"missing jar: {p}")
        size = p.stat().st_size
        sha = sha256_file(p)
        if size != j["size"] or sha != j["sha256"]:
            raise RuntimeError(
                f"jar mismatch for {j['path']}: size={size} sha={sha} "
                f"expected size={j['size']} sha={j['sha256']}")
        out[j["label"]] = {"path": j["path"], "size": size, "sha256": sha, "absPath": str(p)}
    return out


# ---------------------------------------------------------------------------
# Manifest and map validation
# ---------------------------------------------------------------------------

def build_map_manifest():
    maps = []
    for spec in bc.MAPS:
        src, dst, before, after = bc.build_derived_map(spec)
        if not src.is_file() or not dst.is_file():
            raise RuntimeError(f"derived map missing for {spec['file']}")
        before_clean = [{k: s[k] for k in ("index", "x", "y", "team", "unit", "tileId")} for s in before]
        after_clean = [{k: s[k] for k in ("index", "x", "y", "team", "unit", "tileId")} for s in after]
        kept = {s["index"] for s in after_clean}
        dropped = [s for s in before_clean if s["index"] not in kept]
        maps.append({
            "file": spec["file"],
            "slug": spec["slug"],
            "formation": spec["formation"],
            "role": spec["role"],
            "teams": spec["teams"],
            "originalPath": rel(src),
            "originalSha256": sha256_file(src),
            "derivedPath": rel(dst),
            "derivedSha256": sha256_file(dst),
            "startsBefore": before_clean,
            "startsAfter": after_clean,
            "droppedStarts": dropped,
        })
    return maps


def smoke_load_derived_map(map_entry: dict):
    """Load a derived map headlessly with area-control enabled and verify AI starts."""
    tmp_home = Path.home() / "AppData/Local/Temp" / "rw_bench_map_smoke" / map_entry["slug"]
    bc.prepare_launch_home(tmp_home, ROOT / bc.JARS[0]["path"], bc.MOD_CONFIGS[0])
    env = os.environ.copy()
    env["APPDATA"] = str(tmp_home / "appdata")
    expected_ai = set(range(1, map_entry["teams"] + 1))
    cmd = [
        str(bc.JAVA), "-Drwx.headless.turbo=true",
        f"-Dlaunch.dir={tmp_home.as_posix()}",
        f"-Drwx.assetsDir={bc.TEST_ASSETS.as_posix()}",
        "-Drwcommander.targetTeam=1",
        "-Drwcommander.commandedTeams=1",
        "-Drwcommander.teamStrategyShare=true",
        "-Drwcommander.tickIntervalTicks=480",
        "-cp", str(bc.DESKTOP_JAR), "io.github.rwx.DesktopMain",
        "--headless", f"--map=bench-maps/{map_entry['file']}", "--ticks=10",
    ]
    proc = subprocess.run(cmd, cwd=str(ROOT), env=env,
                          stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                          text=True, timeout=180)
    out = proc.stdout or ""
    (tmp_home / "stdout.txt").write_text(out, encoding="utf-8")
    no_start = set()
    for m in re.finditer(r"had no starting units \(Team: ([A-Z])\)", out):
        no_start.add(m.group(1))
    expected_no_start = {team_letter(0)} | {team_letter(t) for t in range(map_entry["teams"] + 1, 8)}
    ai_missing = sorted(team_letter(t) for t in expected_ai if team_letter(t) in no_start)
    unexpected_missing = sorted(expected_no_start - no_start)
    load_errors = [line.strip() for line in out.splitlines()
                    if re.search(r"Error loading map|MapLoadException|Failed to load map", line, re.I)]
    ok = (proc.returncode == 0 and not ai_missing and not unexpected_missing
          and not load_errors and "Headless session started" in out)
    result = {
        "slug": map_entry["slug"],
        "file": map_entry["file"],
        "exitCode": proc.returncode,
        "passed": ok,
        "expectedAiTeams": sorted(expected_ai),
        "aiTeamsMissingStartingUnits": ai_missing,
        "expectedNoStartTeams": sorted(expected_no_start),
        "observedNoStartTeams": sorted(no_start),
        "unexpectedNoStartObservations": unexpected_missing,
        "loadErrors": load_errors[:10],
        "command": cmd,
        "stdoutPath": str(tmp_home / "stdout.txt"),
    }
    if not ok:
        raise RuntimeError(f"derived map smoke-load failed for {map_entry['file']}: {result}")
    return result


def compute_manifest():
    jars = verify_jars()
    installed_mods = verify_installed_mods()
    maps = build_map_manifest()
    map_smoke = {}
    print("== Smoke-loading 12 derived maps ==", flush=True)
    for m in maps:
        r = smoke_load_derived_map(m)
        map_smoke[m["slug"]] = r
        print(f"   PASS {m['slug']} teams={m['teams']} noStart={r['observedNoStartTeams']}",
              flush=True)
    MAP_SMOKE_PATH.write_text(json.dumps({
        "generatedAt": iso_now(),
        "note": "Derived-map load verification only; not a match result.",
        "maps": [map_smoke[m["slug"]] for m in maps],
    }, indent=2), encoding="utf-8")

    runs = []

    def add_run(kind, jar_label, cfg, map_entry, target_team, seed, ticks):
        commanded = owned_teams(map_entry["formation"], target_team)
        opponents = opponent_teams(map_entry["formation"], target_team, map_entry["teams"])
        jar = jars[jar_label]
        if kind == "smoke":
            run_id = f"smoke-{jar_label}-{cfg['name']}-{map_entry['formation']}-s{seed}"
        else:
            run_id = (f"official-{jar_label}-{cfg['name']}-{map_entry['slug']}"
                      f"-t{target_team}-s{seed}")
        record_replay = (
            kind == "smoke"
            or (kind == "official"
                and map_entry["file"] == REPLAY_SAMPLE_MAP
                and seed == REPLAY_SAMPLE_SEED)
        )
        replay_name = f"{run_id}.replay" if record_replay else None
        home = RUN_ROOT / run_id
        stdout_path = home / "stdout.txt"
        active_titles = [bc.AREA_CONTROL_TITLE, bc.CLASSIFIER_TITLE]
        if cfg.get("title"):
            active_titles.append(cfg["title"])
        props = {
            "rwcommander.targetTeam": target_team,
            "rwcommander.commandedTeams": ",".join(str(t) for t in commanded),
            "rwcommander.teamStrategyShare": "true",
            "rwcommander.tickIntervalTicks": bc.TICK_INTERVAL,
            "rwcommander.observeOnly": "false",
            "rwcommander.rng_seed": seed,
        }
        for t in commanded:
            props[f"rwcommander.team{t}.rng_seed"] = seed
        cmd = [
            str(bc.JAVA), "-Drwx.headless.turbo=true",
            f"-Dlaunch.dir={home.as_posix()}",
            f"-Drwx.assetsDir={bc.TEST_ASSETS.as_posix()}",
        ]
        for k, v in props.items():
            cmd.append(f"-D{k}={v}")
        cmd += [
            "-cp", str(bc.DESKTOP_JAR), "io.github.rwx.DesktopMain",
            "--headless", f"--map=bench-maps/{map_entry['file']}", f"--ticks={ticks}",
        ]
        if replay_name:
            cmd.append(f"--record-replay={replay_name}")
        runs.append({
            "run_id": run_id,
            "kind": kind,
            "jarLabel": jar_label,
            "jarPath": jar["path"],
            "jarSize": jar["size"],
            "jarSha256": jar["sha256"],
            "modName": cfg["name"],
            "modLabel": cfg["label"],
            "modId": cfg.get("folderId"),
            "modTitle": cfg.get("title"),
            "installedModTitleVerified": (installed_mods.get(cfg["folderId"])
                                            if cfg.get("folderId") else None),
            "activeModTitles": active_titles,
            "mapSlug": map_entry["slug"],
            "mapFile": map_entry["file"],
            "mapPath": map_entry["derivedPath"],
            "mapSha256": map_entry["derivedSha256"],
            "originalMapPath": map_entry["originalPath"],
            "originalMapSha256": map_entry["originalSha256"],
            "formation": map_entry["formation"],
            "role": map_entry["role"],
            "playerTeamCount": map_entry["teams"],
            "targetTeam": target_team,
            "commandedTeams": commanded,
            "opponentTeams": opponents,
            "allianceGroups": {
                "0": [t for t in range(1, map_entry["teams"] + 1) if bc.ally_group(t) == 0],
                "1": [t for t in range(1, map_entry["teams"] + 1) if bc.ally_group(t) == 1],
            },
            "seed": seed,
            "ticks": ticks,
            "tickInterval": bc.TICK_INTERVAL,
            "difficulty": "Impossible",
            "selectedStarts": map_entry["startsAfter"],
            "recordReplay": record_replay,
            "replayName": replay_name,
            "properties": props,
            "command": cmd,
            "commandDisplay": " ".join(
                f'"{a}"' if (" " in a or "[" in a) else a for a in cmd),
            "outputDir": rel(home),
            "stdoutPath": rel(stdout_path),
        })

    # Smoke: 2 jars x 4 mods x 3 formations = 24, targetTeam=1, one seed.
    for jar in bc.JARS:
        for cfg in bc.MOD_CONFIGS:
            for formation in ("1v1", "2v2", "3v3"):
                m = next(x for x in maps if x["file"] == SMOKE_MAPS[formation])
                add_run("smoke", jar["label"], cfg, m, 1, bc.SMOKE_SEED, bc.SMOKE_TICKS)
    # Official: 2 jars x 4 mods x 12 maps x 2 teams x 4 seeds = 768.
    for jar in bc.JARS:
        for cfg in bc.MOD_CONFIGS:
            for spec in bc.MAPS:
                m = next(x for x in maps if x["file"] == spec["file"])
                for target_team in (1, 2):
                    for seed in bc.OFFICIAL_SEEDS:
                        add_run("official", jar["label"], cfg, m, target_team, seed,
                                bc.OFFICIAL_TICKS)

    ids = [r["run_id"] for r in runs]
    if len(ids) != len(set(ids)):
        raise RuntimeError("duplicate run_id in generated manifest")
    manifest = {
        "schema": "rw-commander-extended-benchmark-manifest-v1",
        "generatedAt": iso_now(),
        "taskNote": ("Section 6 protocol is authoritative. The named external mods are exactly "
                      "the three explicitly listed in section 3 (EK, AVP, ChaosRust); the "
                      "unidentified 'fourth external mod' placeholder was treated as not part of "
                      "the list because section 3 explicitly excludes every other mod."),
        "protocol": {
            "officialSeeds": bc.OFFICIAL_SEEDS,
            "smokeSeed": bc.SMOKE_SEED,
            "officialTicks": bc.OFFICIAL_TICKS,
            "smokeTicks": bc.SMOKE_TICKS,
            "decisionIntervalTicks": bc.TICK_INTERVAL,
            "difficulty": "Impossible",
            "workers": bc.WORKERS,
            "modConfigCount": len(bc.MOD_CONFIGS),
            "mapCount": len(bc.MAPS),
            "officialPerJar": 384,
            "officialTotal": 768,
            "smokeTotal": 24,
            "totalRows": 792,
            "matrixFormula": "2 jars x 4 mod configs x 12 maps x 2 teams x 4 seeds = 768 official; + 24 smoke = 792",
        },
        "jars": [{
            "label": j["label"], "path": j["path"], "size": j["size"],
            "sha256": j["sha256"],
        } for j in bc.JARS],
        "modConfigs": [{
            "name": m["name"], "label": m["label"], "folderId": m.get("folderId"),
            "title": m.get("title"),
        } for m in bc.MOD_CONFIGS],
        "fixedHarnessMods": bc.FIXED_HARNESS_MODS,
        "excludedMods": [
            {"folderId": "1284801238", "title": "Moo's Defence Agency v3.1"},
            {"folderId": "1857293239", "title": "AEA Mod Pack 1.6"},
        ],
        "replayPolicy": {
            "smoke": "all 24 smoke runs",
            "officialSample": ("2 per jar x mod config, one per target team = 16: map "
                                f"{REPLAY_SAMPLE_MAP}, seed {REPLAY_SAMPLE_SEED}, teams 1 and 2"),
            "flag": "--record-replay=<run_id>.replay",
            "default": "off",
        },
        "rwxJar": {
            "path": rel(bc.DESKTOP_JAR),
            "sha256": sha256_file(bc.DESKTOP_JAR),
            "size": bc.DESKTOP_JAR.stat().st_size,
        },
        "maps": maps,
        "runs": runs,
    }
    return manifest


def validate_manifest(manifest):
    """Gate A: full matrix, unique ids, no missing maps/jars, all evidence recorded."""
    runs = manifest["runs"]
    jars = [j["label"] for j in bc.JARS]
    mods = [m["name"] for m in bc.MOD_CONFIGS]
    maps = [m["file"] for m in bc.MAPS]
    official_keys = []
    smoke_keys = []
    for r in runs:
        key = (r["jarLabel"], r["modName"], r["mapFile"], r["targetTeam"], r["seed"])
        if r["kind"] == "official":
            official_keys.append(key)
        else:
            smoke_keys.append((r["jarLabel"], r["modName"], r["formation"], r["seed"]))
    expected_official = [(j, m, mp, t, s) for j in jars for m in mods for mp in maps
                          for t in (1, 2) for s in bc.OFFICIAL_SEEDS]
    expected_smoke = [(j, m, f, bc.SMOKE_SEED) for j in jars for m in mods
                       for f in ("1v1", "2v2", "3v3")]
    checks = {
        "totalRows792": len(runs) == 792,
        "officialRows768": len(official_keys) == 768,
        "smokeRows24": len(smoke_keys) == 24,
        "uniqueRunIds": len({r["run_id"] for r in runs}) == len(runs),
        "uniqueOfficialKeys": len(set(official_keys)) == len(official_keys),
        "uniqueSmokeKeys": len(set(smoke_keys)) == len(smoke_keys),
        "officialMatrixComplete": sorted(official_keys) == sorted(expected_official),
        "smokeMatrixComplete": sorted(smoke_keys) == sorted(expected_smoke),
        "allJarHashesPresent": all(
            r.get("jarSha256") and r.get("jarSize") for r in runs),
        "allMapPathsExist": all((ROOT / r["mapPath"]).is_file() for r in runs),
        "allMapHashesPresent": all(r.get("mapSha256") for r in runs),
        "allDerivedMapHashesDistinctOrRecorded": all(
            r.get("originalMapSha256") != r.get("mapSha256") for r in runs),
        "eachOfficialPerJar384": all(
            sum(1 for r in runs if r["kind"] == "official" and r["jarLabel"] == j) == 384
            for j in jars),
        "replaySampleCount16OfficialPlus24Smoke": (
            sum(1 for r in runs if r["kind"] == "official" and r["recordReplay"]) == 16
            and sum(1 for r in runs if r["kind"] == "smoke" and r["recordReplay"]) == 24),
    }
    gate = {
        "schema": "rw-commander-extended-benchmark-gate-a-v1",
        "generatedAt": iso_now(),
        "passed": all(checks.values()),
        "checks": checks,
        "counts": {
            "totalRows": len(runs),
            "officialRows": len(official_keys),
            "smokeRows": len(smoke_keys),
        },
    }
    return gate


def write_manifest(manifest):
    MANIFEST_PATH.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    sha = sha256_file(MANIFEST_PATH)
    gate = validate_manifest(manifest)
    (ROOT / "EXTENDED_BENCHMARK_GATE_A.json").write_text(
        json.dumps(gate, indent=2), encoding="utf-8")
    print(f"WROTE {MANIFEST_PATH} rows={len(manifest['runs'])} sha256={sha} "
          f"gateA={gate['passed']}", flush=True)
    if not gate["passed"]:
        raise RuntimeError(f"Gate A failed: {gate['checks']}")
    return sha


def load_manifest():
    if not MANIFEST_PATH.is_file():
        raise SystemExit(f"manifest not found: {MANIFEST_PATH}; run the manifest command first")
    return json.loads(MANIFEST_PATH.read_text(encoding="utf-8"))


# ---------------------------------------------------------------------------
# Per-match execution and evidence parsing
# ---------------------------------------------------------------------------

def parse_report_file(text: str):
    def grab(pattern, cast=int):
        m = re.search(pattern, text, re.M)
        return cast(m.group(1)) if m else None
    return {
        "decisions": grab(r"^decisions:\s*(\d+)"),
        "ordersSubmitted": grab(r"^orders submitted:\s*(\d+)"),
        "ordersFailed": grab(r"^orders failed:\s*(\d+)"),
        "ordersVetoedSubmit": grab(r"^orders vetoed at submit:\s*(\d+)"),
        "layer1OrdersSubmitted": grab(r"^Layer 1 orders submitted:\s*(\d+)"),
        "layer1OrdersFailed": grab(r"^Layer 1 orders failed:\s*(\d+)"),
        "errorCount": grab(r"^error count:\s*(\d+)"),
    }


def parse_stdout_log(text: str):
    lines = text.splitlines()
    active_mods = []
    disabled_mods = []
    for line in lines:
        m = re.search(r"Mod: '([^']+)' - Memory use:[^\n]*?mb(.*)$", line)
        if not m:
            continue
        title = m.group(1)
        tail = m.group(2) or ""
        if "disabled" in tail.lower():
            if title not in disabled_mods:
                disabled_mods.append(title)
        else:
            if title not in active_mods:
                active_mods.append(title)
    no_start = set()
    for m in re.finditer(r"had no starting units \(Team: ([A-Z])\)", text):
        no_start.add(m.group(1))
    defeated = set()
    for m in re.finditer(r"(?:was defeated|has been wiped out) \(Team: ([A-Z])\)", text):
        defeated.add(m.group(1))
    kept = []
    for m in re.finditer(r"\[RWCommander\] team (\d+) kept on built-in AI", text):
        tid = int(m.group(1))
        if tid not in kept:
            kept.append(tid)
    multi = re.search(
        r"\[RWCommander\] multi-team controller active: commandedTeams=\[([^\]]*)\]", text)
    multi_teams = None
    if multi:
        multi_teams = [int(x.strip()) for x in multi.group(1).split(",") if x.strip()]
    init_lines = [line.strip() for line in lines if "[RWCommander] init v" in line]
    model_lines = [line.strip() for line in lines if "[RWCommander] architecture models:" in line]
    terminal = re.search(r"match terminal \(tick (\d+)\)", text)
    stopped = re.search(r"Headless session stopped at tick (\d+)", text)
    replay_started = re.search(r"Headless replay recording started: (.+)$", text, re.M)
    replay_stopped = re.search(r"Headless replay recording stopped: (.+)$", text, re.M)
    error_lines = [line.strip() for line in lines
                    if (" ERROR " in line or "Exception" in line or "Error loading map" in line)]
    return {
        "activeMods": active_mods,
        "disabledMods": disabled_mods,
        "noStartingUnitsTeams": sorted(no_start),
        "defeatedTeams": sorted(defeated),
        "keptOnBuiltInAiTeams": sorted(kept),
        "multiTeamControllerTeams": multi_teams,
        "initLines": init_lines,
        "modelLines": model_lines,
        "terminalTick": int(terminal.group(1)) if terminal else None,
        "stoppedTick": int(stopped.group(1)) if stopped else None,
        "replayStarted": replay_started.group(1).strip() if replay_started else None,
        "replayStopped": replay_stopped.group(1).strip() if replay_stopped else None,
        "logErrorLines": error_lines[:20],
        "logErrorCount": len(error_lines),
    }


def read_jsonl(path: Path):
    entries = []
    if not path.is_file():
        return entries
    with open(path, encoding="utf-8", errors="replace") as fh:
        for line in fh:
            if line.strip():
                try:
                    entries.append(json.loads(line))
                except Exception:
                    entries.append({"_parseError": line[:200]})
    return entries


def judge_outcome(expected_ai_teams, commanded_teams, no_start_teams, defeated_teams):
    commanded = {team_letter(t) for t in commanded_teams}
    opponents = {team_letter(t) for t in expected_ai_teams} - commanded
    if any(t in no_start_teams for t in commanded):
        return "U", "n/a (commanded team had no starting units)", []
    if commanded and commanded <= defeated_teams:
        return "L", "commander-alliance loss (all commanded teams defeated)", []
    if opponents and opponents <= defeated_teams and any(t not in defeated_teams for t in commanded):
        return "W", "commander-alliance win (all opponent teams defeated)", []
    if defeated_teams or no_start_teams:
        return "U", "undefined (not all opponent teams defeated / no terminal winner)", []
    return "U", "undefined (tick limit / no defeat line)", []


def run_match(row: dict, manifest: dict) -> dict:
    """Launch one manifest row, verify evidence, and return a raw result record."""
    run_id = row["run_id"]
    out_dir = ROOT / row["outputDir"]
    out_dir.mkdir(parents=True, exist_ok=True)
    stdout_path = out_dir / "stdout.txt"
    started_at = iso_now()
    t0 = time.time()

    # --- verification before launch ---
    jar_abs = ROOT / row["jarPath"]
    map_abs = ROOT / row["mapPath"]
    if not jar_abs.is_file():
        raise RuntimeError(f"jar missing: {jar_abs}")
    if not map_abs.is_file():
        raise RuntimeError(f"map missing: {map_abs}")
    jar_sha = sha256_file(jar_abs)
    map_sha = sha256_file(map_abs)
    if jar_sha != row["jarSha256"]:
        raise RuntimeError(f"jar hash mismatch before launch: {jar_sha} != {row['jarSha256']}")
    if map_sha != row["mapSha256"]:
        raise RuntimeError(f"map hash mismatch before launch: {map_sha} != {row['mapSha256']}")
    cfg = MOD_BY_NAME[row["modName"]]
    if cfg.get("folderId"):
        title = read_mod_title(cfg["folderId"])
        if title != cfg["title"]:
            raise RuntimeError(f"installed mod title mismatch: {title} != {cfg['title']}")
    prelaunch_verify = {
        "jarSha256": jar_sha,
        "mapSha256": map_sha,
        "modTitle": cfg.get("title"),
        "expectedActiveMods": row["activeModTitles"],
        "verifiedAt": iso_now(),
    }

    bc.prepare_launch_home(out_dir, jar_abs, cfg)
    env = os.environ.copy()
    env["APPDATA"] = str(out_dir / "appdata")
    cmd = row["command"]
    timeout_sec = 300 if row["kind"] == "smoke" else 1200
    timed_out = False
    proc_rc = None
    stderr_note = None
    with open(stdout_path, "w", encoding="utf-8", errors="replace") as fh:
        try:
            proc = subprocess.run(cmd, cwd=str(ROOT), stdout=fh, stderr=subprocess.STDOUT,
                                  env=env, timeout=timeout_sec)
            proc_rc = proc.returncode
        except subprocess.TimeoutExpired:
            timed_out = True
            proc_rc = -999
            stderr_note = f"timeout after {timeout_sec}s"
        except Exception as exc:
            proc_rc = -998
            stderr_note = f"{type(exc).__name__}: {exc}"
            traceback.print_exc()
    elapsed = time.time() - t0
    finished_at = iso_now()

    text = stdout_path.read_text(encoding="utf-8", errors="replace") if stdout_path.is_file() else ""
    parsed = parse_stdout_log(text)
    logs_dir = out_dir / "commander-logs"
    journal_files = sorted(logs_dir.glob("commander-*.jsonl"))
    arch_files = sorted(logs_dir.glob("architecture-*.jsonl"))
    report_files = sorted(logs_dir.glob("report-*.txt"))
    journals = {f.name: read_jsonl(f) for f in journal_files}
    arch_journals = {f.name: read_jsonl(f) for f in arch_files}
    reports = {f.name: parse_report_file(f.read_text(encoding="utf-8", errors="replace"))
               for f in report_files}
    all_entries = [e for entries in journals.values() for e in entries]

    decisions_by_journal = {name: len(entries) for name, entries in journals.items()}
    first_decision_ticks = {
        name: (entries[0].get("tick") if entries else None)
        for name, entries in journals.items()
    }
    last_decision_ticks = {
        name: (entries[-1].get("tick") if entries else None)
        for name, entries in journals.items()
    }
    arch_first_ticks = {
        name: (entries[0].get("tick") if entries else None)
        for name, entries in arch_journals.items()
    }
    arch_last_ticks = {
        name: (entries[-1].get("tick") if entries else None)
        for name, entries in arch_journals.items()
    }
    arch_model_statuses = sorted({
        str(e.get("modelStatus")) for entries in arch_journals.values()
        for e in entries if e.get("modelStatus") is not None
    })

    duration_ticks = parsed["terminalTick"]
    if duration_ticks is None:
        duration_ticks = parsed["stoppedTick"]
    if duration_ticks is None and all_entries:
        duration_ticks = max(int(e.get("tick") or 0) for e in all_entries)

    expected_ai_teams = list(range(1, row["playerTeamCount"] + 1))
    expected_no_start = [team_letter(0)] + [
        team_letter(t) for t in range(row["playerTeamCount"] + 1, 8)
    ]
    no_start = set(parsed["noStartingUnitsTeams"])
    defeated = set(parsed["defeatedTeams"])
    commanded = list(row["commandedTeams"])
    opponents = list(row["opponentTeams"])

    # --- verification of evidence ---
    reasons = []
    if timed_out:
        reasons.append("timeout")
    if proc_rc != 0:
        reasons.append(f"exit_code_{proc_rc}")
    if set(parsed["activeMods"]) != set(row["activeModTitles"]):
        reasons.append(
            f"active_mods_mismatch observed={parsed['activeMods']} expected={row['activeModTitles']}")
    for title in row["activeModTitles"]:
        if title not in parsed["activeMods"]:
            reasons.append(f"missing_mod:{title}")
    if parsed["keptOnBuiltInAiTeams"] != sorted(commanded):
        reasons.append(
            f"commanded_teams_mismatch observed={parsed['keptOnBuiltInAiTeams']} expected={sorted(commanded)}")
    if len(commanded) > 1 and parsed["multiTeamControllerTeams"] != commanded:
        reasons.append(
            f"multi_team_controller_mismatch observed={parsed['multiTeamControllerTeams']} expected={commanded}")
    if set(no_start) != set(expected_no_start):
        reasons.append(
            f"starting_teams_mismatch observed_no_start={sorted(no_start)} expected_no_start={sorted(expected_no_start)}")
    for t in expected_ai_teams:
        if team_letter(t) in no_start:
            reasons.append(f"team_missing_starting_units:{t}")
    if not journal_files:
        reasons.append("missing_journals")
    if not report_files:
        reasons.append("missing_reports")
    if len(journal_files) < len(commanded):
        reasons.append(f"journal_count_{len(journal_files)}_below_commanded_{len(commanded)}")
    if len(arch_files) < len(commanded):
        reasons.append(f"architecture_journal_count_{len(arch_files)}_below_commanded_{len(commanded)}")
    if any(len(v) == 0 for v in journals.values()):
        reasons.append("zero_decisions_in_a_commanded_team_journal")
    if len(all_entries) == 0:
        reasons.append("zero_decisions")
    if parsed["modelLines"] and any("ready" not in line for line in parsed["modelLines"]):
        reasons.append("classifier_model_not_ready")
    if not parsed["modelLines"]:
        reasons.append("missing_classifier_init_signature")
    if len(parsed["modelLines"]) < len(commanded):
        reasons.append(f"model_ready_lines_{len(parsed['modelLines'])}_below_commanded_{len(commanded)}")
    if any(not s.startswith("ready") for s in arch_model_statuses):
        reasons.append(f"architecture_model_status_not_ready:{arch_model_statuses}")
    if parsed["logErrorCount"] > 0:
        reasons.append(f"log_error_lines:{parsed['logErrorCount']}")
    if not parsed["terminalTick"] and parsed["stoppedTick"] is None:
        reasons.append("missing_terminal_or_stopped_marker")
    # classifier active through the match: last decision must be near the end
    for name, tick in last_decision_ticks.items():
        if tick is None:
            reasons.append(f"no_last_decision_tick:{name}")
        elif duration_ticks is not None and (duration_ticks - int(tick)) > (2 * bc.TICK_INTERVAL):
            reasons.append(f"last_decision_too_early:{name}:{tick}/{duration_ticks}")
    for name, tick in first_decision_ticks.items():
        if tick is None:
            reasons.append(f"no_first_decision_tick:{name}")
    # reports present for every commanded team and non-zero decision counts
    report_decisions = sum((r.get("decisions") or 0) for r in reports.values())
    report_errors = sum((r.get("errorCount") or 0) for r in reports.values())
    report_orders_failed = sum((r.get("ordersFailed") or 0) for r in reports.values())
    report_orders_submitted = sum((r.get("ordersSubmitted") or 0) for r in reports.values())
    if report_decisions != len(all_entries):
        reasons.append(f"report_decisions_{report_decisions}_vs_journal_{len(all_entries)}")
    if len(reports) < len(commanded):
        reasons.append(f"report_count_{len(reports)}_below_commanded_{len(commanded)}")
    if report_errors != 0:
        reasons.append(f"report_error_count:{report_errors}")
    if report_orders_failed != 0:
        reasons.append(f"orders_failed:{report_orders_failed}")
    # replay evidence if requested
    replay_info = None
    if row.get("recordReplay"):
        rp = out_dir / "replays" / row["replayName"]
        replay_info = {
            "requested": True,
            "name": row["replayName"],
            "path": rel(rp),
            "exists": rp.is_file(),
            "bytes": rp.stat().st_size if rp.is_file() else 0,
            "startedLog": parsed["replayStarted"],
            "stoppedLog": parsed["replayStopped"],
        }
        if not rp.is_file() or rp.stat().st_size <= 0:
            reasons.append("replay_missing_or_empty")
        if parsed["replayStarted"] is None or parsed["replayStopped"] is None:
            reasons.append("replay_log_evidence_missing")
    else:
        rp = out_dir / "replays" / (row.get("replayName") or "")
        replay_info = {"requested": False, "name": None, "path": None,
                        "exists": bool(rp and rp.is_file()),
                        "bytes": rp.stat().st_size if (rp and rp.is_file()) else 0,
                        "startedLog": parsed["replayStarted"],
                        "stoppedLog": parsed["replayStopped"]}

    outcome, outcome_label, _ = judge_outcome(
        expected_ai_teams, commanded, no_start, defeated)

    # Keep stdout, commander reports, gzipped JSONL evidence and requested replays.
    # The launch mod copies and the auxiliary enemy-movement stream are disposable.
    mods_dir = out_dir / "mods"
    mods_cleaned = False
    if mods_dir.is_dir():
        shutil.rmtree(mods_dir, ignore_errors=True)
        mods_cleaned = not mods_dir.exists()
    enemy_movement_files = sorted(logs_dir.glob("enemy-movement-*.jsonl"))
    for f in enemy_movement_files:
        f.unlink(missing_ok=True)
    compressed_paths = {}
    for f in list(journal_files) + list(arch_files):
        gz = f.with_name(f.name + ".gz")
        raw_bytes = f.read_bytes()
        gz.write_bytes(gzip.compress(raw_bytes, compresslevel=6))
        f.unlink()
        compressed_paths[f.name] = rel(gz)
    journal_paths = [compressed_paths.get(f.name, rel(f)) for f in journal_files]
    architecture_journal_paths = [compressed_paths.get(f.name, rel(f)) for f in arch_files]
    enemy_movement_logs_deleted = len(enemy_movement_files)

    l2_hold = sum(1 for e in all_entries if str(e.get("chosen")) == "hold")
    l1_hold = sum(1 for e in all_entries
                   if str((e.get("layer1") or {}).get("chosen")) == "L1_HOLD")
    decisions = len(all_entries)
    failed = bool(reasons)
    result = {
        "run_id": run_id,
        "kind": row["kind"],
        "jarLabel": row["jarLabel"],
        "jarPath": row["jarPath"],
        "jarSize": row["jarSize"],
        "jarSha256": row["jarSha256"],
        "modName": row["modName"],
        "modLabel": row["modLabel"],
        "modId": row["modId"],
        "modTitle": row["modTitle"],
        "activeModTitles": row["activeModTitles"],
        "observedActiveMods": parsed["activeMods"],
        "observedDisabledMods": parsed["disabledMods"],
        "mapSlug": row["mapSlug"],
        "mapFile": row["mapFile"],
        "mapPath": row["mapPath"],
        "mapSha256": row["mapSha256"],
        "originalMapPath": row["originalMapPath"],
        "originalMapSha256": row["originalMapSha256"],
        "formation": row["formation"],
        "role": row["role"],
        "playerTeamCount": row["playerTeamCount"],
        "targetTeam": row["targetTeam"],
        "commandedTeams": commanded,
        "opponentTeams": opponents,
        "expectedAiTeams": expected_ai_teams,
        "expectedNoStartTeams": expected_no_start,
        "observedNoStartTeams": sorted(no_start),
        "defeatedTeams": sorted(defeated),
        "seed": row["seed"],
        "ticks": row["ticks"],
        "tickInterval": row["tickInterval"],
        "difficulty": row["difficulty"],
        "selectedStarts": row["selectedStarts"],
        "recordReplay": bool(row.get("recordReplay")),
        "replay": replay_info,
        "command": row["command"],
        "commandDisplay": row["commandDisplay"],
        "outputDir": row["outputDir"],
        "stdoutPath": row["stdoutPath"],
        "disposableLaunchModsCleaned": mods_cleaned,
        "startedAt": started_at,
        "finishedAt": finished_at,
        "elapsedSec": round(elapsed, 3),
        "exitCode": proc_rc,
        "timedOut": timed_out,
        "stderrNote": stderr_note,
        "outcome": outcome,
        "outcomeLabel": outcome_label,
        "result": outcome_label,
        "failed": failed,
        "failureReasons": reasons,
        "prelaunchVerification": prelaunch_verify,
        "decisions": decisions,
        "decisionsByJournal": decisions_by_journal,
        "firstDecisionTicks": first_decision_ticks,
        "lastDecisionTicks": last_decision_ticks,
        "architectureFirstTicks": arch_first_ticks,
        "architectureLastTicks": arch_last_ticks,
        "architectureModelStatuses": arch_model_statuses,
        "classifierInitSignature": parsed["modelLines"][0] if parsed["modelLines"] else None,
        "classifierInitLines": parsed["initLines"],
        "classifierModelLines": parsed["modelLines"],
        "classifierInitLineCount": len(parsed["modelLines"]),
        "keptOnBuiltInAiTeams": parsed["keptOnBuiltInAiTeams"],
        "multiTeamControllerTeams": parsed["multiTeamControllerTeams"],
        "ordersSubmitted": report_orders_submitted,
        "failedOrders": report_orders_failed,
        "errors": report_errors,
        "logErrorCount": parsed["logErrorCount"],
        "logErrorLines": parsed["logErrorLines"],
        "reportMeta": {
            "perReport": reports,
            "ordersSubmitted": report_orders_submitted,
            "ordersFailed": report_orders_failed,
            "errorCount": report_errors,
            "decisions": report_decisions,
        },
        "l1HoldCount": l1_hold,
        "l2HoldCount": l2_hold,
        "durationTicks": duration_ticks,
        "terminalTick": parsed["terminalTick"],
        "stoppedTick": parsed["stoppedTick"],
        "journalPaths": journal_paths,
        "architectureJournalPaths": architecture_journal_paths,
        "enemyMovementLogsDeleted": enemy_movement_logs_deleted,
        "jsonlLogsGzipped": True,
        "reportPaths": [rel(f) for f in report_files],
    }
    return result


def config_verification_status(result: dict) -> str:
    pre = result.get("prelaunchVerification") or {}
    expected = pre.get("expectedActiveMods") or result.get("activeModTitles") or []
    observed = result.get("observedActiveMods") or []
    if not pre:
        return "UNVERIFIED (no prelaunch record)"
    if result.get("failed"):
        return "FAILED: " + "; ".join(result.get("failureReasons") or ["failed"])
    if sorted(expected) == sorted(observed):
        return "OK"
    return f"MISMATCH expected={expected} observed={observed}"


def trim_for_progress(result: dict):
    return {
        "run_id": result["run_id"],
        "kind": result["kind"],
        "jarLabel": result["jarLabel"],
        "jarSha256": result.get("jarSha256"),
        "modName": result["modName"],
        "modLabel": result["modLabel"],
        "formation": result["formation"],
        "mapSlug": result["mapSlug"],
        "mapFile": result["mapFile"],
        "mapSha256": result.get("mapSha256"),
        "role": result["role"],
        "targetTeam": result["targetTeam"],
        "playerTeamCount": result.get("playerTeamCount"),
        "commandedTeams": result["commandedTeams"],
        "expectedActiveMods": (result.get("prelaunchVerification") or {}).get(
            "expectedActiveMods") or result.get("activeModTitles") or [],
        "observedActiveMods": result.get("observedActiveMods") or [],
        "configVerified": config_verification_status(result),
        "seed": result["seed"],
        "status": "failed" if result["failed"] else "completed",
        "outcome": result["outcome"],
        "result": result["result"],
        "failed": result["failed"],
        "failureReasons": result["failureReasons"],
        "exitCode": result["exitCode"],
        "elapsedSec": result["elapsedSec"],
        "decisions": result["decisions"],
        "errors": result["errors"],
        "failedOrders": result["failedOrders"],
        "replay": bool(result.get("replay", {}).get("requested")),
        "replayPath": (result.get("replay") or {}).get("path"),
        "replayBytes": (result.get("replay") or {}).get("bytes"),
        "startedAt": result["startedAt"],
        "finishedAt": result["finishedAt"],
    }


# ---------------------------------------------------------------------------
# Progress, live dashboard and resume-safe result store
# ---------------------------------------------------------------------------

class ProgressTracker:
    def __init__(self, manifest: dict, mode: str, workers: int):
        self.manifest = manifest
        self.mode = mode
        self.workers = workers
        self.lock = threading.Lock()
        self.rows = {}
        self.startedAt = iso_now()
        self.lastEventAt = self.startedAt
        self.lastEventEpoch = time.time()
        self.currentProcessStartedAt = time.time()
        self.running = {}
        self.results = {}
        for row in manifest["runs"]:
            expected_mods = list(FIXED_MOD_TITLES) + ([row["modTitle"]] if row.get("modTitle") else [])
            self.rows[row["run_id"]] = {
                "run_id": row["run_id"],
                "kind": row["kind"],
                "jarLabel": row["jarLabel"],
                "jarSha256": row.get("jarSha256"),
                "modName": row["modName"],
                "modLabel": row["modLabel"],
                "formation": row["formation"],
                "mapSlug": row["mapSlug"],
                "mapFile": row["mapFile"],
                "mapSha256": row.get("mapSha256"),
                "role": row["role"],
                "targetTeam": row["targetTeam"],
                "playerTeamCount": row.get("playerTeamCount"),
                "commandedTeams": row["commandedTeams"],
                "expectedActiveMods": expected_mods,
                "observedActiveMods": [],
                "configVerified": "pending (expected mods: " + ", ".join(expected_mods) + ")",
                "seed": row["seed"],
                "status": "pending",
                "outcome": None,
                "result": None,
                "failed": None,
                "failureReasons": [],
                "exitCode": None,
                "elapsedSec": None,
                "decisions": None,
                "errors": None,
                "failedOrders": None,
                "replay": bool(row.get("recordReplay")),
                "replayPath": None,
                "replayBytes": None,
                "startedAt": None,
                "finishedAt": None,
            }
        self.load_existing_results()

    def load_existing_results(self):
        if not REPORT_RESULT_DIR.is_dir():
            return
        for f in sorted(REPORT_RESULT_DIR.glob("*.json")):
            res = None
            try:
                res = json.loads(f.read_text(encoding="utf-8"))
            except (OSError, json.JSONDecodeError) as exc:
                print(f"warning: skipping unreadable result {f}: {exc}", file=sys.stderr)
            if isinstance(res, dict):
                rid = res.get("run_id")
                if rid in self.rows:
                    self.results[rid] = res
                    self.rows[rid].update(trim_for_progress(res))

    def mark_running(self, row: dict):
        with self.lock:
            self.running[row["run_id"]] = {
                "run_id": row["run_id"],
                "jarLabel": row["jarLabel"],
                "modName": row["modName"],
                "formation": row["formation"],
                "mapSlug": row["mapSlug"],
                "targetTeam": row["targetTeam"],
                "seed": row["seed"],
                "startedAt": iso_now(),
                "startedEpoch": time.time(),
            }
            self.rows[row["run_id"]]["status"] = "running"
            self.rows[row["run_id"]]["startedAt"] = iso_now()
            self.lastEventAt = iso_now()
            self.lastEventEpoch = time.time()
            self.write()

    def mark_done(self, result: dict):
        rid = result["run_id"]
        with self.lock:
            self.running.pop(rid, None)
            self.results[rid] = result
            self.rows[rid].update(trim_for_progress(result))
            self.lastEventAt = iso_now()
            self.lastEventEpoch = time.time()
            self.write()
            self.write_results_file()

    def write_results_file(self):
        RESULTS_PATH.write_text(json.dumps({
            "schema": "rw-commander-extended-benchmark-results-v1",
            "generatedAt": iso_now(),
            "partial": len(self.results) < len(self.rows),
            "completedRuns": len(self.results),
            "totalRows": len(self.rows),
            "results": list(self.results.values()),
        }, indent=2), encoding="utf-8")

    def progress_payload(self):
        now = time.time()
        rows = list(self.rows.values())
        counts = Counter(r["status"] for r in rows)
        for r in rows:
            if r["status"] == "pending" and r["kind"] == "smoke":
                pass
        # per-kind counts
        by_kind = {}
        for kind in ("smoke", "official"):
            sub = [r for r in rows if r["kind"] == kind]
            kc = Counter(r["status"] for r in sub)
            by_kind[kind] = {
                "total": len(sub),
                "pending": kc.get("pending", 0),
                "running": kc.get("running", 0),
                "completed": kc.get("completed", 0),
                "failed": kc.get("failed", 0),
            }
        finished = [r for r in rows if r["status"] in ("completed", "failed")]
        eta_pool = finished
        if self.mode == "official" and any(r["kind"] == "official" for r in finished):
            eta_pool = [r for r in finished if r["kind"] == "official"]
        elapsed_list = [r["elapsedSec"] for r in eta_pool if r["elapsedSec"] is not None]
        max_elapsed = max(elapsed_list) if elapsed_list else 0.0
        mean_elapsed = (sum(elapsed_list) / len(elapsed_list)) if elapsed_list else 0.0
        expected_longest = max(60.0, max_elapsed)
        stalled_threshold = 2.0 * expected_longest
        idle_sec = max(0.0, time.time() - self.lastEventEpoch)
        stalled = bool(self.running) and idle_sec > stalled_threshold
        remaining = sum(1 for r in rows if r["status"] == "pending") + len(self.running)
        eta_sec = None
        if self.running and elapsed_list:
            eta_sec = round((remaining * mean_elapsed) / max(1, self.workers), 1)
        running_list = []
        for rid, info in list(self.running.items()):
            running_list.append({
                "run_id": rid,
                "jarLabel": info["jarLabel"],
                "modName": info["modName"],
                "formation": info["formation"],
                "mapSlug": info["mapSlug"],
                "targetTeam": info["targetTeam"],
                "seed": info["seed"],
                "startedAt": info["startedAt"],
                "elapsedSec": round(now - info["startedEpoch"], 1),
            })
        return {
            "schema": "rw-commander-extended-benchmark-progress-v1",
            "mode": self.mode,
            "workers": self.workers,
            "startedAt": self.startedAt,
            "updatedAt": iso_now(),
            "lastEventAt": self.lastEventAt,
            "heartbeatAgeSec": round(idle_sec, 1),
            "expectedLongestMatchSec": round(expected_longest, 1),
            "stalledThresholdSec": round(stalled_threshold, 1),
            "stalled": stalled,
            "etaSec": eta_sec,
            "counts": {
                "total": len(rows),
                "pending": counts.get("pending", 0),
                "running": counts.get("running", 0),
                "completed": counts.get("completed", 0),
                "failed": counts.get("failed", 0),
                "finished": len(finished),
            },
            "byKind": by_kind,
            "runningList": running_list,
            "rows": rows,
        }

    def write(self):
        payload = self.progress_payload()
        tmp = PROGRESS_PATH.with_suffix(".json.tmp")
        tmp.write_text(json.dumps(payload, indent=2), encoding="utf-8")
        os.replace(tmp, PROGRESS_PATH)
        LIVE_PATH.write_text(render_live_html(payload), encoding="utf-8")


LIVE_CSS = """
body{font-family:system-ui,Segoe UI,Arial,sans-serif;margin:16px;background:#0f172a;color:#e2e8f0}
h1,h2,h3{color:#f8fafc} .cards{display:flex;gap:12px;flex-wrap:wrap;margin:12px 0}
.card{background:#1e293b;border:1px solid #334155;border-radius:8px;padding:10px 14px;min-width:130px}
.card .v{font-size:22px;font-weight:700} .card .k{font-size:12px;color:#94a3b8}
table{border-collapse:collapse;width:100%;margin:8px 0 18px;font-size:13px}
th,td{border:1px solid #334155;padding:4px 6px;text-align:left} th{background:#1e293b}
tr:nth-child(even) td{background:#111c2e}
.warn{background:#7c2d12;border:1px solid #fb923c;padding:8px 12px;border-radius:6px;margin:8px 0}
.ok{color:#86efac}.bad{color:#fca5a5}.run{color:#93c5fd}.mut{color:#94a3b8}
small{color:#94a3b8} details{margin:8px 0} summary{cursor:pointer;color:#93c5fd}
"""

LIVE_JS = """
const EMBEDDED_PROGRESS = __PROGRESS_JSON__;
function esc(s){return String(s==null?'':s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;','\\'':'&#39;'}[c]));}
function pct(x){return (x*100).toFixed(1)+'%';}
function hms(sec){if(sec==null)return '-';sec=Math.round(sec);const h=Math.floor(sec/3600),m=Math.floor(sec%3600/60),s=sec%60;return (h?h+'h ':'')+(h||m?m+'m ':'')+s+'s';}
function aggBy(rows,keyFn){const m=new Map();for(const r of rows){const k=keyFn(r);if(!m.has(k))m.set(k,{w:0,l:0,u:0,failed:0,total:0});const a=m.get(k);a.total++;if(r.failed)a.failed++;if(r.outcome==='W')a.w++;else if(r.outcome==='L')a.l++;else a.u++;}return m;}
function wr(a){const dec=a.w+a.l;return dec?pct(a.w/dec):'-';}
function wilson(w,n){if(!n)return '-';const z=1.959963984540054,p=w/n,den=1+z*z/n,c=(p+z*z/(2*n))/den,h=z*Math.sqrt(p*(1-p)/n+z*z/(4*n*n))/den;return ((Math.max(0,c-h))*100).toFixed(1)+'%–'+((Math.min(1,c+h))*100).toFixed(1)+'%';}
function aggTable(title,rows,keyFn,headers,note){
  let h='<h3>'+esc(title)+'</h3>';if(note)h+='<small>'+esc(note)+'</small>';
  h+='<table><tr><th>'+headers.map(esc).join('</th><th>')+'</th><th>Matches</th><th>W</th><th>L</th><th>U</th><th>Decided win rate</th><th>Wilson 95% CI (decided)</th><th>Win share</th><th>Failed</th></tr>';
  const m=aggBy(rows,keyFn);
  for(const [k,a] of m){h+='<tr><td>'+esc(k)+'</td><td>'+a.total+'</td><td>'+a.w+'</td><td>'+a.l+'</td><td>'+a.u+'</td><td>'+wr(a)+'</td><td>'+wilson(a.w,a.w+a.l)+'</td><td>'+(a.total?pct(a.w/a.total):'-')+'</td><td>'+(a.failed?a.failed:0)+'</td></tr>';}
  return h+'</table>';
}
function render(P){
  const rows=P.rows||[];const finished=rows.filter(r=>r.status==='completed'||r.status==='failed');
  const c=P.counts||{};
  let h='<h1>RW Commander extended benchmark — live progress</h1>';
  h+='<div class="mut">Mode: '+esc(P.mode)+' | Workers: '+esc(P.workers)+' | Started: '+esc(P.startedAt)+' | Updated: '+esc(P.updatedAt)+' | Last event: '+esc(P.lastEventAt)+' ('+hms(P.heartbeatAgeSec)+' ago)</div>';
  if(P.stalled){h+='<div class="warn"><b>STALLED?</b> No start/completion event for '+hms(P.heartbeatAgeSec)+' (threshold '+hms(P.stalledThresholdSec)+' = 2 x longest expected match '+hms(P.expectedLongestMatchSec)+').</div>';}
  h+='<div class="warn"><b>PROVISIONAL</b> while counts are incomplete: '+((c.finished||0))+' / '+(c.total||0)+' rows finished. Remaining outcomes are pending/running, not wins or losses.</div>';
  h+='<div class="cards">';
  const cards=[['Total rows',c.total],['Pending',c.pending],['Running',c.running],['Completed',c.completed],['Failed',c.failed],['Finished',c.finished],['ETA',hms(P.etaSec)],['Expected longest',hms(P.expectedLongestMatchSec)]];
  for(const [k,v] of cards){h+='<div class="card"><div class="v">'+esc(v)+'</div><div class="k">'+esc(k)+'</div></div>';}
  h+='</div>';
  h+='<h2>Running now ('+((P.runningList||[]).length)+')</h2>';
  if((P.runningList||[]).length){h+='<table><tr><th>Jar</th><th>Mod</th><th>Formation</th><th>Map</th><th>Target</th><th>Seed</th><th>Started</th><th>Elapsed</th></tr>';for(const r of P.runningList){h+='<tr><td>'+esc(r.jarLabel)+'</td><td>'+esc(r.modName)+'</td><td>'+esc(r.formation)+'</td><td>'+esc(r.mapSlug)+'</td><td>'+esc(r.targetTeam)+'</td><td>'+esc(r.seed)+'</td><td>'+esc(r.startedAt)+'</td><td>'+hms(r.elapsedSec)+'</td></tr>';}h+='</table>';}else{h+='<div class="mut">None</div>';}
  h+=aggTable('By jar',finished,r=>r.jarLabel,['Jar']);
  h+=aggTable('By jar x target team',finished,r=>r.jarLabel+' | team '+r.targetTeam,['Jar | target team']);
  h+=aggTable('By jar x mod config',finished,r=>r.jarLabel+' | '+r.modName,['Jar | mod']);
  h+=aggTable('By jar x mod config x target team',finished,r=>r.jarLabel+' | '+r.modName+' | team '+r.targetTeam,['Jar | mod | target team']);
  h+=aggTable('By jar x map',finished,r=>r.jarLabel+' | '+r.mapSlug+' ('+r.formation+')',['Jar | map']);
  const failed=rows.filter(r=>r.status==='failed');
  h+='<h2>Failed rows ('+failed.length+')</h2>';
  if(failed.length){h+='<table><tr><th>Run ID</th><th>Reasons</th></tr>';for(const r of failed.slice(0,100)){h+='<tr><td>'+esc(r.run_id)+'</td><td>'+esc((r.failureReasons||[]).join('; '))+'</td></tr>';}h+='</table>';}else{h+='<div class="mut">None</div>';}
  h+='<details><summary>By jar x map x mod config (all finished rows)</summary>'+aggTable('By jar x map x mod config',finished,r=>r.jarLabel+' | '+r.mapSlug+' | '+r.modName,['Jar | map | mod'])+'</details>';
  h+='<details><summary>All rows ('+rows.length+')</summary><table><tr><th>Run ID</th><th>Kind</th><th>Status</th><th>Outcome</th><th>Failed</th><th>Reasons</th><th>Jar SHA</th><th>Map SHA</th><th>Target team</th><th>Commanded teams</th><th>Expected mods</th><th>Observed mods</th><th>Config verified</th><th>Decisions</th><th>Errors</th><th>Failed orders</th><th>Sec</th><th>Replay</th></tr>';
  for(const r of rows){h+='<tr><td>'+esc(r.run_id)+'</td><td>'+esc(r.kind)+'</td><td>'+esc((r.status==='pending'||r.status==='running')?'PROVISIONAL: '+r.status:r.status)+'</td><td>'+esc(r.outcome)+'</td><td>'+esc(r.failed)+'</td><td>'+esc((r.failureReasons||[]).join('; '))+'</td><td>'+esc(r.jarSha256||'')+'</td><td>'+esc(r.mapSha256||'')+'</td><td>'+esc(r.targetTeam)+'</td><td>'+esc((r.commandedTeams||[]).join(','))+'</td><td>'+esc((r.expectedActiveMods||[]).join(', '))+'</td><td>'+esc((r.observedActiveMods||[]).join(', '))+'</td><td>'+esc(r.configVerified||'')+'</td><td>'+esc(r.decisions)+'</td><td>'+esc(r.errors)+'</td><td>'+esc(r.failedOrders)+'</td><td>'+esc(r.elapsedSec)+'</td><td>'+esc(r.replayPath||'')+'</td></tr>';}
  h+='</table></details>';
  document.getElementById('root').innerHTML=h;
}
async function refreshFromProgressJson(){
  try{const r=await fetch('progress.json?ts='+Date.now(),{cache:'no-store'});if(r.ok){render(await r.json());}}catch(e){/* file:// fallback uses embedded snapshot */}
}
render(EMBEDDED_PROGRESS);
setInterval(refreshFromProgressJson,10000);
"""


def render_live_html(progress: dict) -> str:
    data = json.dumps(progress, ensure_ascii=False).replace("</", "<\\/")
    js = LIVE_JS.replace("__PROGRESS_JSON__", data)
    return ("<!doctype html><html><head><meta charset='utf-8'>"
            "<meta http-equiv='refresh' content='10'>"
            "<title>RW Commander benchmark — live</title>"
            f"<style>{LIVE_CSS}</style></head><body><div id='root'>Loading…</div>"
            f"<script>{js}</script></body></html>")


# ---------------------------------------------------------------------------
# Summary, statistics and report
# ---------------------------------------------------------------------------

def rate_block(wins: int, losses: int, unknowns: int):
    n = wins + losses + unknowns
    decided = wins + losses
    dci = wilson(wins, decided) if decided else [0.0, 0.0]
    sci = wilson(wins, n) if n else [0.0, 0.0]
    return {
        "matches": n,
        "win": wins,
        "loss": losses,
        "unknown": unknowns,
        "decided": decided,
        "decidedWinRatePct": (100.0 * wins / decided) if decided else None,
        "decidedWinRateCi95Pct": [100.0 * dci[0], 100.0 * dci[1]],
        "winSharePct": (100.0 * wins / n) if n else None,
        "winShareCi95Pct": [100.0 * sci[0], 100.0 * sci[1]],
    }


def aggregate(rows):
    rows = list(rows)
    w = sum(1 for r in rows if r.get("outcome") == "W")
    losses = sum(1 for r in rows if r.get("outcome") == "L")
    u = sum(1 for r in rows if r.get("outcome") == "U")
    decisions = sum((r.get("decisions") or 0) for r in rows)
    l1_hold = sum((r.get("l1HoldCount") or 0) for r in rows)
    l2_hold = sum((r.get("l2HoldCount") or 0) for r in rows)
    elapsed = [r["elapsedSec"] for r in rows if r.get("elapsedSec") is not None]
    durations = [r["durationTicks"] for r in rows if r.get("durationTicks") is not None]
    out = rate_block(w, losses, u)
    out.update({
        "rows": len(rows),
        "errors": sum((r.get("errors") or 0) for r in rows),
        "failedOrders": sum((r.get("failedOrders") or 0) for r in rows),
        "logErrorCount": sum((r.get("logErrorCount") or 0) for r in rows),
        "failedRuns": sum(1 for r in rows if r.get("failed")),
        "decisions": decisions,
        "l1HoldCount": l1_hold,
        "l2HoldCount": l2_hold,
        "l1HoldPct": (100.0 * l1_hold / decisions) if decisions else None,
        "l2HoldPct": (100.0 * l2_hold / decisions) if decisions else None,
        "meanDurationTicks": (sum(durations) / len(durations)) if durations else None,
        "meanElapsedSec": (sum(elapsed) / len(elapsed)) if elapsed else None,
        "maxElapsedSec": max(elapsed) if elapsed else None,
    })
    return out


def mcnemar_exact_p(b: int, c: int) -> float:
    """Two-sided exact binomial test on discordant pairs (b, c)."""
    n = b + c
    if n == 0:
        return 1.0
    k = min(b, c)
    tail = sum(math.comb(n, i) for i in range(k + 1)) / (2 ** n)
    return min(1.0, 2.0 * tail)


def fisher_exact_p_two_sided(a: int, b: int, c: int, d: int) -> float:
    """Two-sided Fisher exact p for [[a, b], [c, d]]."""
    try:
        from scipy.stats import fisher_exact
        res: Any = fisher_exact([[a, b], [c, d]], alternative="two-sided")
        return float(res[1])
    except Exception:
        n = a + b + c + d
        r1 = a + b
        c1 = a + c
        if n == 0 or r1 == 0 or r1 == n or c1 == 0 or c1 == n:
            return 1.0
        lo = max(0, c1 - (n - r1))
        hi = min(r1, c1)
        denom = math.comb(n, c1)
        probs = {x: (math.comb(r1, x) * math.comb(n - r1, c1 - x)) / denom
                 for x in range(lo, hi + 1)}
        obs = probs.get(a, 0.0)
        return min(1.0, sum(p for p in probs.values() if p <= obs * (1.0 + 1e-9)))


def fisher_block(base_rows, cur_rows):
    """Unpaired Fisher exact comparison of the two jars (decided W/L and W/non-W)."""
    def counts(rows):
        rows = list(rows)
        w = sum(1 for r in rows if r.get("outcome") == "W")
        lo = sum(1 for r in rows if r.get("outcome") == "L")
        u = sum(1 for r in rows if r.get("outcome") == "U")
        return w, lo, u
    bw, bl, bu = counts(base_rows)
    cw, cl, cu = counts(cur_rows)
    return {
        "base": {"win": bw, "loss": bl, "unknown": bu, "matches": bw + bl + bu},
        "current": {"win": cw, "loss": cl, "unknown": cu, "matches": cw + cl + cu},
        "decidedTable": [[bw, bl], [cw, cl]],
        "winShareTable": [[bw, bl + bu], [cw, cl + cu]],
        "decidedWinRateFisherP": fisher_exact_p_two_sided(bw, bl, cw, cl),
        "winShareFisherP": fisher_exact_p_two_sided(bw, bl + bu, cw, cl + cu),
    }


def classifier_health(rows):
    rows = list(rows)
    init_ok = sum(1 for r in rows if (r.get("classifierInitLineCount") or 0) > 0)
    model_ready = sum(1 for r in rows if (r.get("classifierModelLines") or [])
                       and all("ready" in line for line in r.get("classifierModelLines") or []))
    decisions_total = sum((r.get("decisions") or 0) for r in rows)
    zero_decisions = sum(1 for r in rows if (r.get("decisions") or 0) == 0)
    active_before = 0
    active_through = 0
    for r in rows:
        first = r.get("firstDecisionTicks") or {}
        last = r.get("lastDecisionTicks") or {}
        if first and min(first.values()) <= (r.get("tickInterval") or 480):
            active_before += 1
        dur = r.get("durationTicks") or 0
        interval = r.get("tickInterval") or 480
        if last and max(last.values()) >= max(0, dur - interval):
            active_through += 1
    fallbacks = sum(1 for r in rows if any(
        "fallback" in str(x).lower() or "failed" in str(x).lower()
        for x in (r.get("failureReasons") or [])))
    signatures = sorted({r.get("classifierInitSignature") for r in rows
                          if r.get("classifierInitSignature")})
    non_ready = sorted({str(s) for r in rows for s in (r.get("architectureModelStatuses") or [])
                          if "ready" not in str(s).lower()})
    return {
        "runs": len(rows),
        "initializedRuns": init_ok,
        "initFailures": len(rows) - init_ok,
        "modelReadyRuns": model_ready,
        "modelNotReadyRuns": len(rows) - model_ready,
        "activeBeforeDecisionsRuns": active_before,
        "activeThroughMatchRuns": active_through,
        "decisionsTotal": decisions_total,
        "zeroDecisionRuns": zero_decisions,
        "initFailureOrFallbackRuns": fallbacks,
        "nonReadyModelStatuses": non_ready,
        "initSignatures": signatures,
    }


def failure_rate_block(rows):
    rows = list(rows)
    failed = sum(1 for r in rows if r.get("failed"))
    timeouts = sum(1 for r in rows if r.get("timedOut"))
    return {
        "runs": len(rows),
        "failedRuns": failed,
        "failureRatePct": (100.0 * failed / len(rows)) if rows else None,
        "timeoutRuns": timeouts,
        "errors": sum((r.get("errors") or 0) for r in rows),
        "failedOrders": sum((r.get("failedOrders") or 0) for r in rows),
        "logErrorCount": sum((r.get("logErrorCount") or 0) for r in rows),
    }


def replay_impact(rows):
    rows = list(rows)
    replay_rows = [r for r in rows if (r.get("replay") or {}).get("requested")]
    diffs = []
    details = []
    for r in replay_rows:
        peers = [x for x in rows if x is not r and not (x.get("replay") or {}).get("requested")
                 and x.get("kind") == r.get("kind") and x.get("jarLabel") == r.get("jarLabel")
                 and x.get("modName") == r.get("modName") and x.get("mapFile") == r.get("mapFile")
                 and x.get("targetTeam") == r.get("targetTeam")
                 and x.get("elapsedSec") is not None]
        if peers and r.get("elapsedSec") is not None:
            peer_mean = sum(x["elapsedSec"] for x in peers) / len(peers)
            diff = r["elapsedSec"] - peer_mean
            diffs.append(diff)
            details.append({
                "run_id": r["run_id"], "replaySec": r["elapsedSec"],
                "nonReplayPeerMeanSec": round(peer_mean, 3),
                "diffSec": round(diff, 3), "peerCount": len(peers),
            })
    return {
        "replayRuns": len(replay_rows),
        "replayFailedRuns": sum(1 for r in replay_rows if r.get("failed")),
        "replayMissingFiles": sum(1 for r in replay_rows
                                   if not (r.get("replay") or {}).get("exists")),
        "comparableRuns": len(diffs),
        "meanElapsedDiffSec": (sum(diffs) / len(diffs)) if diffs else None,
        "minElapsedDiffSec": min(diffs) if diffs else None,
        "maxElapsedDiffSec": max(diffs) if diffs else None,
        "details": details,
    }


def paired_block(base_rows, cur_rows):
    base = {r["run_id"].replace("rw-commander-0.1.0-", "JAR-"): r for r in base_rows}
    cur = {r["run_id"].replace("rw-commander-current-", "JAR-"): r for r in cur_rows}
    keys = sorted(set(base) & set(cur))
    transitions = Counter()
    b = c = 0
    for k in keys:
        bo = base[k].get("outcome")
        co = cur[k].get("outcome")
        transitions[f"{bo}->{co}"] += 1
        if bo == "W" and co == "L":
            b += 1
        elif bo == "L" and co == "W":
            c += 1
    return {
        "paired": len(keys),
        "transitions": dict(sorted(transitions.items())),
        "baseWinCurrentLoss": b,
        "baseLossCurrentWin": c,
        "mcnemarExactP": mcnemar_exact_p(b, c),
    }


def build_summary(manifest, results):
    smoke = [r for r in results if r["kind"] == "smoke"]
    official = [r for r in results if r["kind"] == "official"]
    jars = [j["label"] for j in bc.JARS]
    mods = [m["name"] for m in bc.MOD_CONFIGS]
    maps = [m["file"] for m in bc.MAPS]

    def subset(rows, **kw):
        out = rows
        for k, v in kw.items():
            out = [r for r in out if r.get(k) == v]
        return out

    summary = {
        "schema": "rw-commander-extended-benchmark-summary-v1",
        "generatedAt": iso_now(),
        "manifestPath": rel(MANIFEST_PATH),
        "manifestSha256": sha256_file(MANIFEST_PATH) if MANIFEST_PATH.is_file() else None,
        "historicalBaselineCheck": HISTORICAL_0_1_0,
        "protocol": manifest["protocol"],
        "jars": manifest["jars"],
        "modConfigs": manifest["modConfigs"],
        "fixedHarnessMods": manifest["fixedHarnessMods"],
        "excludedMods": manifest["excludedMods"],
        "rwxJar": manifest["rwxJar"],
        "counts": {
            "manifestRows": len(manifest["runs"]),
            "resultsRows": len(results),
            "smokeResults": len(smoke),
            "officialResults": len(official),
            "smokeFailed": sum(1 for r in smoke if r.get("failed")),
            "officialFailed": sum(1 for r in official if r.get("failed")),
        },
        "smokeGatePassed": bool(smoke) and len(smoke) == manifest["protocol"]["smokeTotal"] and all(
            not r.get("failed") for r in smoke),
        "officialGateComplete": len(official) == manifest["protocol"]["officialTotal"],
        "overallByJar": {j: aggregate(subset(official, jarLabel=j)) for j in jars},
        "byJarMod": {
            j: {m: aggregate([r for r in official if r["jarLabel"] == j and r["modName"] == m])
                for m in mods}
            for j in jars
        },
        "byJarMap": {
            j: {m: aggregate([r for r in official if r["jarLabel"] == j and r["mapFile"] == m])
                for m in maps}
            for j in jars
        },
        "byJarMapMod": {
            j: {m: {mod: aggregate([r for r in official if r["jarLabel"] == j
                                      and r["mapFile"] == m and r["modName"] == mod])
                    for mod in mods}
                for m in maps}
            for j in jars
        },
        "byJarTeam": {
            j: {t: aggregate([r for r in official if r["jarLabel"] == j
                              and r.get("targetTeam") == t]) for t in (1, 2)}
            for j in jars
        },
        "byJarModTeam": {
            j: {m: {t: aggregate([r for r in official if r["jarLabel"] == j
                                   and r["modName"] == m and r.get("targetTeam") == t])
                    for t in (1, 2)} for m in mods}
            for j in jars
        },
        "byJarMapModTeam": {
            j: {m: {mod: {t: aggregate([r for r in official if r["jarLabel"] == j
                                          and r["mapFile"] == m and r["modName"] == mod
                                          and r.get("targetTeam") == t])
                           for t in (1, 2)} for mod in mods} for m in maps}
            for j in jars
        },
        "smokeByJar": {j: aggregate(subset(smoke, jarLabel=j)) for j in jars},
        "pairedComparisons": {},
        "fisherComparisons": {},
        "classifierHealth": {
            "officialByJar": {j: classifier_health(subset(official, jarLabel=j)) for j in jars},
            "officialByJarMod": {
                j: {m: classifier_health([r for r in official if r["jarLabel"] == j
                                           and r["modName"] == m]) for m in mods}
                for j in jars
            },
            "smokeByJar": {j: classifier_health(subset(smoke, jarLabel=j)) for j in jars},
        },
        "failureRates": {
            "overall": failure_rate_block(results),
            "smokeOverall": failure_rate_block(smoke),
            "officialOverall": failure_rate_block(official),
            "officialByJarMod": {
                j: {m: failure_rate_block([r for r in official if r["jarLabel"] == j
                                            and r["modName"] == m]) for m in mods}
                for j in jars
            },
        },
        "replayImpact": replay_impact(results),
        "failures": [{
            "run_id": r["run_id"],
            "kind": r["kind"],
            "failureReasons": r.get("failureReasons", []),
            "exitCode": r.get("exitCode"),
            "outcome": r.get("outcome"),
            "stdoutPath": r.get("stdoutPath"),
        } for r in results if r.get("failed")],
        "timeouts": [{
            "run_id": r["run_id"],
            "outcome": r.get("outcome"),
            "exitCode": r.get("exitCode"),
            "stderrNote": r.get("stderrNote"),
        } for r in results if r.get("timedOut")],
        "replaySample": [{
            "run_id": r["run_id"],
            "path": (r.get("replay") or {}).get("path"),
            "bytes": (r.get("replay") or {}).get("bytes"),
            "exists": (r.get("replay") or {}).get("exists"),
        } for r in results if (r.get("replay") or {}).get("requested")],
    }
    if len(jars) >= 2:
        base_j, cur_j = jars[0], jars[1]
        summary["pairedComparisons"]["overall"] = paired_block(
            subset(official, jarLabel=base_j), subset(official, jarLabel=cur_j))
        for m in mods:
            summary["pairedComparisons"][m] = paired_block(
                [r for r in official if r["jarLabel"] == base_j and r["modName"] == m],
                [r for r in official if r["jarLabel"] == cur_j and r["modName"] == m])
        summary["fisherComparisons"]["overall"] = fisher_block(
            subset(official, jarLabel=base_j), subset(official, jarLabel=cur_j))
        summary["fisherComparisons"]["byMod"] = {
            m: fisher_block(
                [r for r in official if r["jarLabel"] == base_j and r["modName"] == m],
                [r for r in official if r["jarLabel"] == cur_j and r["modName"] == m])
            for m in mods
        }
        summary["fisherComparisons"]["byMap"] = {
            m: fisher_block(
                [r for r in official if r["jarLabel"] == base_j and r["mapFile"] == m],
                [r for r in official if r["jarLabel"] == cur_j and r["mapFile"] == m])
            for m in maps
        }
    return summary


def fmt_pct(x, digits=2):
    return "-" if x is None else f"{x:.{digits}f}%"


def fmt_ci(pct, ci, digits=2):
    if pct is None:
        return "-"
    return f"{pct:.{digits}f}% ({ci[0]:.{digits}f}–{ci[1]:.{digits}f}%)"


def fmt_num(x, digits=1):
    return "-" if x is None else f"{x:,.{digits}f}"


def render_report(summary, manifest):
    lines = []
    add = lines.append
    add("# RW Commander — Two-Jar Extended Benchmark Report")
    add("")
    add(f"Generated: {summary['generatedAt']}")
    add("")
    add("Measurement-only benchmark. Classifier logic, AI logic, original maps and frozen "
        "baselines were not changed. Derived maps live under `test-assets/bench-maps/`.")
    add("")
    add("## 1. Baseline verification (step 1)")
    add("")
    add("Historical highest decided win rate among previously tested jars belongs to "
        "`0.1.0`:")
    add("")
    add(f"- 0.1.0: {HISTORICAL_0_1_0['win']}W/{HISTORICAL_0_1_0['loss']}L/"
        f"{HISTORICAL_0_1_0['unknown']}U = {HISTORICAL_0_1_0['decidedWinRatePct']}% decided "
        f"(95% CI {HISTORICAL_0_1_0['decidedCi95Pct'][0]}–{HISTORICAL_0_1_0['decidedCi95Pct'][1]}), "
        f"win share {HISTORICAL_0_1_0['winSharePct']}% "
        f"(95% CI {HISTORICAL_0_1_0['winShareCi95Pct'][0]}–{HISTORICAL_0_1_0['winShareCi95Pct'][1]}).")
    add(f"- Protocol: {HISTORICAL_0_1_0['protocol']}.")
    add(f"- Source files: {', '.join('`' + f + '`' for f in HISTORICAL_0_1_0['sourceFiles'])}.")
    add("- This ranking is NOT assumed to hold on the new extended matrix; independent results "
        "follow below.")
    add("")
    add("## 2. Surveyed and compared jars")
    add("")
    add("| Label | Path | Bytes | SHA-256 |")
    add("|---|---|---:|---|")
    for j in summary["jars"]:
        add(f"| {j['label']} | `{j['path']}` | {j['size']:,} | `{j['sha256']}` |")
    add("")
    add("## 3. Protocol")
    add("")
    p = summary["protocol"]
    add(f"- Official: {p['officialTotal']} matches = 2 jars x {p['modConfigCount']} mod configs x "
        f"{p['mapCount']} maps x 2 target teams x {len(p['officialSeeds'])} seeds "
        f"({p['officialSeeds']}), {p['officialTicks']:,} ticks, decision interval "
        f"{p['decisionIntervalTicks']} ticks, {p['difficulty']}.")
    add(f"- Smoke: {p['smokeTotal']} matches (2 jars x 4 mods x 3 formations), "
        f"seed {p['smokeSeed']}, {p['smokeTicks']:,} ticks.")
    add("- Mod configs: classifier-only; classifier + EK_Definitive_Edition_2026h59; "
        "classifier + AVP 1.4.1; classifier + WarRust \"Chaos & Order\" 1.6.4.")
    add("- Fixed harness mods in every run: `area-control` (built-in) + "
        "`rw-commander-classifier`. The mod under test is at most one external mod.")
    add("- Excluded: Moo's Defence Agency v3.1; AEA Mod Pack 1.6; every other mod.")
    add("- Alliances: alternating slots. 2v2: {1,3} vs {2,4}; 3v3: {1,3,5} vs {2,4,6}. "
        "targetTeam=1 controls odd teams, targetTeam=2 controls even teams, via "
        "`commandedTeams` and `teamStrategyShare`.")
    add(f"- Rebuilt RWX desktop jar: `{summary['rwxJar']['path']}` "
        f"({summary['rwxJar']['size']:,} bytes, SHA-256 `{summary['rwxJar']['sha256']}`).")
    add(f"- Manifest: `{summary['manifestPath']}` "
        f"SHA-256 `{summary['manifestSha256']}`.")
    add("")
    add("## 4. Gate A — matrix and manifest validation")
    add("")
    add(f"- Manifest rows: {summary['counts']['manifestRows']}")
    add(f"- Result rows available: {summary['counts']['resultsRows']}")
    add(f"- Smoke results: {summary['counts']['smokeResults']} / {p['smokeTotal']}")
    add(f"- Official results: {summary['counts']['officialResults']} / {p['officialTotal']}")
    add(f"- Manifest row count is {len(manifest['runs'])} (expected 792: 768 official + 24 smoke).")
    add("")
    add("## 5. Gate B — smoke test")
    add("")
    add(f"- Smoke gate passed: **{summary['smokeGatePassed']}**")
    add(f"- Smoke failed rows: {summary['counts']['smokeFailed']}")
    for j in [x["label"] for x in summary["jars"]]:
        a = summary["smokeByJar"][j]
        add(f"- {j}: {a['win']}W/{a['loss']}L/{a['unknown']}U, failed runs {a['failedRuns']}, "
            f"decisions {a['decisions']}, errors {a['errors']}, failed orders {a['failedOrders']}.")
    add("")
    add("## 6. Official results — overall by jar")
    add("")
    add("Historical 0.1.0 and the current classifier are different jars/classifiers and are "
        "never pooled; every row below is labeled by jar. The old King-of-the-Middle 0.1.0 "
        "baseline in section 1 is a separate historical reference protocol.")
    add("")
    add("| Jar | Matches | W | L | U | Decided win rate (95% CI) | Win share (95% CI) | "
        "Decisions | Mean ticks | L1_HOLD | L2 hold | Errors | Failed orders | Failed runs |")
    add("|---|---:|---:|---:|---:|---|---|---:|---:|---:|---:|---:|---:|---:|")
    for j in [x["label"] for x in summary["jars"]]:
        a = summary["overallByJar"][j]
        add(f"| {j} | {a['matches']} | {a['win']} | {a['loss']} | {a['unknown']} | "
            f"{fmt_ci(a['decidedWinRatePct'], a['decidedWinRateCi95Pct'])} | "
            f"{fmt_ci(a['winSharePct'], a['winShareCi95Pct'])} | {a['decisions']} | "
            f"{fmt_num(a['meanDurationTicks'])} | {fmt_pct(a['l1HoldPct'])} | "
            f"{fmt_pct(a['l2HoldPct'])} | {a['errors']} | {a['failedOrders']} | "
            f"{a['failedRuns']} |")
    add("")
    add("Win rate = W / (W + L); U never becomes a win or loss. "
        "Win share = W / all matches. CIs are Wilson 95%.")
    add("")
    add("### 6.1 Per target team (both teams separately, per jar)")
    add("")
    add("| Jar | Target team | Matches | W | L | U | Decided win rate (95% CI) | "
        "Win share (95% CI) | Decisions | L1_HOLD | L2 hold | Errors | Failed orders | Failed runs |")
    add("|---|---:|---:|---:|---:|---:|---|---|---:|---:|---:|---:|---:|---:|")
    for j in [x["label"] for x in summary["jars"]]:
        for t in (1, 2):
            row = summary["byJarTeam"][j]
            a = row.get(t) or row.get(str(t))
            add(f"| {j} | {t} | {a['matches']} | {a['win']} | {a['loss']} | {a['unknown']} | "
                f"{fmt_ci(a['decidedWinRatePct'], a['decidedWinRateCi95Pct'])} | "
                f"{fmt_ci(a['winSharePct'], a['winShareCi95Pct'])} | {a['decisions']} | "
                f"{fmt_pct(a['l1HoldPct'])} | {fmt_pct(a['l2HoldPct'])} | {a['errors']} | "
                f"{a['failedOrders']} | {a['failedRuns']} |")
    add("")
    add("## 7. Official results — per fixed mod configuration")
    add("")
    add("| Jar | Mod config | Matches | W | L | U | Decided win rate (95% CI) | "
        "Win share (95% CI) | Decisions | Mean ticks | L1_HOLD | L2 hold | Errors | "
        "Failed orders | Failed runs |")
    add("|---|---|---:|---:|---:|---:|---|---|---:|---:|---:|---:|---:|---:|---:|")
    for j in [x["label"] for x in summary["jars"]]:
        for mod in [m["name"] for m in summary["modConfigs"]]:
            a = summary["byJarMod"][j][mod]
            add(f"| {j} | {mod} | {a['matches']} | {a['win']} | {a['loss']} | "
                f"{a['unknown']} | {fmt_ci(a['decidedWinRatePct'], a['decidedWinRateCi95Pct'])} | "
                f"{fmt_ci(a['winSharePct'], a['winShareCi95Pct'])} | {a['decisions']} | "
                f"{fmt_num(a['meanDurationTicks'])} | {fmt_pct(a['l1HoldPct'])} | "
                f"{fmt_pct(a['l2HoldPct'])} | {a['errors']} | {a['failedOrders']} | "
                f"{a['failedRuns']} |")
    add("")
    add("## 8. Official results — every map (aggregated over mods, target teams, seeds)")
    add("")
    for j in [x["label"] for x in summary["jars"]]:
        add(f"### {j}")
        add("")
        add("| Formation | Role | Map | Derived SHA-256 (first 12) | Matches | W | L | U | "
            "Decided win rate | Win share | Decisions | L1_HOLD | L2 hold | Errors | "
            "Failed orders | Failed runs |")
        add("|---|---|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
        for m in manifest["maps"]:
            a = summary["byJarMap"][j][m["file"]]
            add(f"| {m['formation']} | {m['role']} | `{m['file']}` | "
                f"`{m['derivedSha256'][:12]}` | {a['matches']} | {a['win']} | {a['loss']} | "
                f"{a['unknown']} | {fmt_pct(a['decidedWinRatePct'])} | "
                f"{fmt_pct(a['winSharePct'])} | {a['decisions']} | "
                f"{fmt_pct(a['l1HoldPct'])} | {fmt_pct(a['l2HoldPct'])} | "
                f"{a['errors']} | {a['failedOrders']} | {a['failedRuns']} |")
        add("")
    add("## 9. Paired comparison between jars (same mod, map, team, seed)")
    add("")
    add("| Scope | Pairs | 0.1.0 W -> current L | 0.1.0 L -> current W | "
        "Exact McNemar p | Transitions |")
    add("|---|---:|---:|---:|---:|---|")
    for scope, blk in summary["pairedComparisons"].items():
        tr = ", ".join(f"{k}: {v}" for k, v in blk["transitions"].items())
        add(f"| {scope} | {blk['paired']} | {blk['baseWinCurrentLoss']} | "
            f"{blk['baseLossCurrentWin']} | {blk['mcnemarExactP']:.4g} | {tr} |")
    add("")
    add("### 9.1 Fisher exact 0.1.0 vs current (per condition and overall)")
    add("")
    add("Decided win rate uses the 2x2 table W/L; win share uses W vs (L+U). "
        "Two-sided Fisher exact p-values.")
    add("")
    add("| Scope | 0.1.0 W/L/U | current W/L/U | Fisher p (decided W/L) | "
        "Fisher p (win share W vs non-W) |")
    add("|---|---|---|---:|---:|")
    fisher_scopes = [("overall", summary["fisherComparisons"].get("overall"))]
    for mod in [m["name"] for m in summary["modConfigs"]]:
        fisher_scopes.append((f"mod:{mod}", summary["fisherComparisons"].get("byMod", {}).get(mod)))
    for mp in [m["file"] for m in manifest["maps"]]:
        fisher_scopes.append((f"map:{mp}", summary["fisherComparisons"].get("byMap", {}).get(mp)))
    for scope, fb in fisher_scopes:
        if not fb:
            continue
        b, c = fb["base"], fb["current"]
        add(f"| {scope} | {b['win']}/{b['loss']}/{b['unknown']} | "
            f"{c['win']}/{c['loss']}/{c['unknown']} | "
            f"{fb['decidedWinRateFisherP']:.4g} | {fb['winShareFisherP']:.4g} |")
    add("")
    add("## 10. Classifier health summary")
    add("")
    add("Per-run health fields are recorded in every result record (init line, model-ready "
        "signature, first/last decision ticks, decision count, errors, failed orders).")
    add("")
    add("| Scope | Runs | Init OK | Init failures | Model ready | Active before decisions | "
        "Active through match | Decisions | Zero-decision runs | Init failure/fallback runs |")
    add("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
    ch = summary["classifierHealth"]
    for j in [x["label"] for x in summary["jars"]]:
        a = ch["officialByJar"][j]
        add(f"| official: {j} | {a['runs']} | {a['initializedRuns']} | {a['initFailures']} | "
            f"{a['modelReadyRuns']} | {a['activeBeforeDecisionsRuns']} | "
            f"{a['activeThroughMatchRuns']} | {a['decisionsTotal']} | {a['zeroDecisionRuns']} | "
            f"{a['initFailureOrFallbackRuns']} |")
        for mod in [m["name"] for m in summary["modConfigs"]]:
            b = ch["officialByJarMod"][j][mod]
            add(f"| official: {j} / {mod} | {b['runs']} | {b['initializedRuns']} | "
                f"{b['initFailures']} | {b['modelReadyRuns']} | "
                f"{b['activeBeforeDecisionsRuns']} | {b['activeThroughMatchRuns']} | "
                f"{b['decisionsTotal']} | {b['zeroDecisionRuns']} | "
                f"{b['initFailureOrFallbackRuns']} |")
    for j in [x["label"] for x in summary["jars"]]:
        a = ch["smokeByJar"][j]
        add(f"| smoke: {j} | {a['runs']} | {a['initializedRuns']} | {a['initFailures']} | "
            f"{a['modelReadyRuns']} | {a['activeBeforeDecisionsRuns']} | "
            f"{a['activeThroughMatchRuns']} | {a['decisionsTotal']} | {a['zeroDecisionRuns']} | "
            f"{a['initFailureOrFallbackRuns']} |")
    add("")
    add("### 10.1 Failure-rate table")
    add("")
    add("| Scope | Runs | Failed runs | Failure rate | Timeouts | Errors | Failed orders | "
        "Log error lines |")
    add("|---|---:|---:|---:|---:|---:|---:|---:|")
    fr = summary["failureRates"]
    for scope, b in [("all (smoke + official)", fr["overall"]),
                      ("smoke overall", fr["smokeOverall"]),
                      ("official overall", fr["officialOverall"])]:
        add(f"| {scope} | {b['runs']} | {b['failedRuns']} | {fmt_pct(b['failureRatePct'])} | "
            f"{b['timeoutRuns']} | {b['errors']} | {b['failedOrders']} | {b['logErrorCount']} |")
    for j in [x["label"] for x in summary["jars"]]:
        for mod in [m["name"] for m in summary["modConfigs"]]:
            b = fr["officialByJarMod"][j][mod]
            add(f"| official: {j} / {mod} | {b['runs']} | {b['failedRuns']} | "
                f"{fmt_pct(b['failureRatePct'])} | {b['timeoutRuns']} | {b['errors']} | "
                f"{b['failedOrders']} | {b['logErrorCount']} |")
    add("")
    add("## 11. Failures, timeouts and undefined matches")
    add("")
    add(f"- Failed runs: {len(summary['failures'])}")
    add(f"- Timeouts: {len(summary['timeouts'])}")
    for f in summary["failures"][:200]:
        add(f"  - `{f['run_id']}` ({f['kind']}): exit={f['exitCode']}; "
            f"{'; '.join(f['failureReasons'])}")
    add("")
    add("Undefined outcomes (U) are counted separately above and are never converted to W or L. "
        "Per-run reasons are recorded in each result record.")
    add("")
    add("## 12. Replay sample and replay overhead check")
    add("")
    add(f"Replay flag: `--record-replay=<run_id>.replay` (off by default). "
        f"Replay sample: all 24 smoke runs + 16 official runs "
        f"(map `{REPLAY_SAMPLE_MAP}`, seed {REPLAY_SAMPLE_SEED}, target teams 1 and 2, "
        f"every jar x mod).")
    ri = summary.get("replayImpact") or {}
    add("")
    add(f"Replay runs: {ri.get('replayRuns')} | failed: {ri.get('replayFailedRuns')} | "
        f"missing files: {ri.get('replayMissingFiles')} | comparable non-replay peers: "
        f"{ri.get('comparableRuns')} | mean elapsed difference vs same cell non-replay peers: "
        f"{fmt_num(ri.get('meanElapsedDiffSec'), 2)} s "
        f"(min {fmt_num(ri.get('minElapsedDiffSec'), 2)} s, max "
        f"{fmt_num(ri.get('maxElapsedDiffSec'), 2)} s).")
    add("")
    add("| Run | Replay path | Bytes | Exists |")
    add("|---|---|---:|---|")
    for r in summary["replaySample"]:
        add(f"| `{r['run_id']}` | `{r['path']}` | {r['bytes']} | {r['exists']} |")
    add("")
    add("## 13. Detailed per-cell results (jar x mod x map x target team, 4 seeds)")
    add("")
    add("| Jar | Mod | Formation | Map | Team | Matches | W | L | U | Decided win rate | "
        "Win share | Decisions | L1_HOLD | L2 hold | Errors | Failed orders | Failed runs |")
    add("|---|---|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
    for j in [x["label"] for x in summary["jars"]]:
        for mod in [m["name"] for m in summary["modConfigs"]]:
            for mp in manifest["maps"]:
                for t in (1, 2):
                    a = summary["byJarMapModTeam"][j][mp["file"]][mod][t]
                    add(f"| {j} | {mod} | {mp['formation']} | `{mp['file']}` | {t} | "
                        f"{a['matches']} | {a['win']} | {a['loss']} | {a['unknown']} | "
                        f"{fmt_pct(a['decidedWinRatePct'])} | {fmt_pct(a['winSharePct'])} | "
                        f"{a['decisions']} | {fmt_pct(a['l1HoldPct'])} | "
                        f"{fmt_pct(a['l2HoldPct'])} | {a['errors']} | {a['failedOrders']} | "
                        f"{a['failedRuns']} |")
    add("")
    add("## 14. Evidence and reproduction")
    add("")
    add("- Manifest: `EXTENDED_BENCHMARK_MANIFEST.json`")
    add("- Results JSON: `EXTENDED_BENCHMARK_RESULTS.json`")
    add("- Summary JSON: `EXTENDED_BENCHMARK_SUMMARY.json`")
    add("- Per-run evidence: `dev-tests/extended-benchmark-runs/<run_id>/` "
        "(stdout.txt, commander-logs, reports, replays when requested)")
    add("- Commands: `EXTENDED_BENCHMARK_COMMANDS.txt`")
    add("- Runner: `dev-tests/run_extended_benchmark.py`")
    add("- Map smoke verification: `EXTENDED_BENCHMARK_MAP_SMOKE.json`")
    add("")
    add("## 15. Limits")
    add("")
    add("- Engine global seed is not controlled by the harness (same limitation as earlier baselines); "
        "per-team classifier RNG seed is set to the run seed.")
    add("- `U` includes tick-limit draws and any non-terminal matches; they are excluded from the "
        "win-rate denominator and shown separately.")
    add("- Smoke rows are quick smoke coverage, not included in official win rates.")
    add("- The task's section 6 named four mod configs but only three external mods were identified; "
        "the three explicitly listed mods are used. See manifest taskNote.")
    add("")
    return "\n".join(lines)


def write_commands_txt(manifest):
    lines = ["# Commands used for the extended benchmark", "",
             "# Fixed harness mods: " + ", ".join(t["title"] for t in bc.FIXED_HARNESS_MODS),
             "# Mod configs:"]
    for m in bc.MOD_CONFIGS:
        lines.append(f"#   {m['name']}: {m.get('title') or '(none)'} folderId={m.get('folderId')}")
    lines += ["", "# Map transform: every start team i -> team i+1; originals untouched.", ""]
    for row in manifest["runs"]:
        lines.append(f"[{row['run_id']}]")
        lines.append(row["commandDisplay"])
        lines.append("")
    COMMANDS_PATH.write_text("\n".join(lines), encoding="utf-8")


def load_all_results():
    if not RESULTS_PATH.is_file():
        return []
    data = json.loads(RESULTS_PATH.read_text(encoding="utf-8"))
    return data.get("results", [])


def make_tracker(manifest, mode, workers):
    tracker = ProgressTracker(manifest, mode, workers)
    tracker.write()
    return tracker


def execute_rows(manifest, rows, tracker, workers):
    if not rows:
        return []
    REPORT_RESULT_DIR.mkdir(parents=True, exist_ok=True)
    results = []
    failures = []

    def work(row):
        tracker.mark_running(row)
        try:
            res = run_match(row, manifest)
        except Exception as exc:
            now = iso_now()
            res = {
                "run_id": row["run_id"], "kind": row["kind"],
                "jarLabel": row["jarLabel"], "jarPath": row["jarPath"],
                "jarSize": row["jarSize"], "jarSha256": row["jarSha256"],
                "modName": row["modName"], "modLabel": row["modLabel"],
                "modId": row["modId"], "modTitle": row["modTitle"],
                "activeModTitles": row["activeModTitles"], "observedActiveMods": [],
                "observedDisabledMods": [],
                "mapSlug": row["mapSlug"], "mapFile": row["mapFile"],
                "mapPath": row["mapPath"], "mapSha256": row["mapSha256"],
                "originalMapPath": row["originalMapPath"],
                "originalMapSha256": row["originalMapSha256"],
                "formation": row["formation"], "role": row["role"],
                "playerTeamCount": row["playerTeamCount"],
                "targetTeam": row["targetTeam"], "commandedTeams": row["commandedTeams"],
                "opponentTeams": row["opponentTeams"],
                "expectedAiTeams": list(range(1, row["playerTeamCount"] + 1)),
                "expectedNoStartTeams": [team_letter(0)] + [
                    team_letter(t) for t in range(row["playerTeamCount"] + 1, 8)],
                "observedNoStartTeams": [], "defeatedTeams": [],
                "seed": row["seed"], "ticks": row["ticks"],
                "tickInterval": row["tickInterval"], "difficulty": row["difficulty"],
                "selectedStarts": row["selectedStarts"],
                "recordReplay": bool(row.get("recordReplay")),
                "replay": {"requested": bool(row.get("recordReplay")),
                           "name": row.get("replayName"), "path": None,
                           "exists": False, "bytes": 0, "startedLog": None,
                           "stoppedLog": None},
                "command": row["command"], "commandDisplay": row["commandDisplay"],
                "outputDir": row["outputDir"], "stdoutPath": row["stdoutPath"],
                "startedAt": now, "finishedAt": now, "elapsedSec": 0.0,
                "exitCode": -997, "timedOut": False,
                "stderrNote": f"{type(exc).__name__}: {exc}",
                "outcome": "U", "outcomeLabel": "undefined (runner exception)",
                "result": "undefined (runner exception)",
                "failed": True, "failureReasons": [f"runner_exception:{type(exc).__name__}:{exc}"],
                "decisions": 0, "ordersSubmitted": 0, "failedOrders": 0,
                "errors": 0, "logErrorCount": 0, "logErrorLines": [],
                "l1HoldCount": 0, "l2HoldCount": 0, "durationTicks": None,
                "terminalTick": None, "stoppedTick": None,
            }
        rid = res["run_id"]
        tmp = REPORT_RESULT_DIR / f"{rid}.json.tmp"
        tmp.write_text(json.dumps(res, indent=2), encoding="utf-8")
        os.replace(tmp, REPORT_RESULT_DIR / f"{rid}.json")
        tracker.mark_done(res)
        return res

    with ThreadPoolExecutor(max_workers=max(1, workers)) as pool:
        fut_map = {pool.submit(work, row): row for row in rows}
        for fut in as_completed(fut_map):
            row = fut_map[fut]
            try:
                res = fut.result()
            except Exception as exc:
                failures.append((row["run_id"], str(exc)))
                continue
            results.append(res)
            print(f"[{len(results)}/{len(rows)}] {res['run_id']} outcome={res['outcome']} "
                  f"failed={res['failed']} exit={res['exitCode']} "
                  f"sec={res['elapsedSec']} reasons={res['failureReasons']}", flush=True)
    if failures:
        print(f"WORKER EXCEPTIONS: {failures}", file=sys.stderr)
    return results


def gate_b(summary):
    return {
        "passed": bool(summary["smokeGatePassed"]),
        "smokeResults": summary["counts"]["smokeResults"],
        "smokeFailed": summary["counts"]["smokeFailed"],
        "failures": [f for f in summary["failures"] if f["kind"] == "smoke"],
    }


def cmd_manifest(args):
    manifest = compute_manifest()
    write_manifest(manifest)
    write_commands_txt(manifest)
    tracker = make_tracker(manifest, "manifest-ready", args.workers)
    print(f"Manifest ready. Progress rows: {len(tracker.rows)}", flush=True)
    return 0


def cmd_smoke(args):
    manifest = load_manifest()
    tracker = make_tracker(manifest, "smoke", args.workers)
    rows = [r for r in manifest["runs"] if r["kind"] == "smoke"]
    print(f"== Running {len(rows)} smoke rows with {args.workers} workers ==", flush=True)
    execute_rows(manifest, rows, tracker, args.workers)
    results = load_all_results()
    summary = build_summary(manifest, results)
    gate = gate_b(summary)
    (ROOT / "EXTENDED_BENCHMARK_GATE_B.json").write_text(
        json.dumps(gate, indent=2), encoding="utf-8")
    print(f"GATE B passed={gate['passed']} smokeResults={gate['smokeResults']} "
          f"smokeFailed={gate['smokeFailed']}", flush=True)
    return 0 if gate["passed"] else 1


def result_is_good(run_id: str) -> bool:
    p = REPORT_RESULT_DIR / f"{run_id}.json"
    if not p.is_file():
        return False
    try:
        res = json.loads(p.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError):
        return False
    return isinstance(res, dict) and res.get("failed") is False


def cmd_official(args):
    manifest = load_manifest()
    results = load_all_results()
    summary = build_summary(manifest, results)
    gate = gate_b(summary)
    if not gate["passed"]:
        print("GATE B has not passed; refusing to run official matches.", file=sys.stderr)
        return 1
    rows = [r for r in manifest["runs"] if r["kind"] == "official"]
    if args.resume:
        rows = [r for r in rows if not result_is_good(r["run_id"])]
        print(f"== Resume: {len(rows)} official rows remaining ==", flush=True)
    tracker = make_tracker(manifest, "official", args.workers)
    print(f"== Running {len(rows)} official rows with {args.workers} workers ==", flush=True)
    execute_rows(manifest, rows, tracker, args.workers)
    results = load_all_results()
    summary = build_summary(manifest, results)
    if summary["officialGateComplete"]:
        write_final_outputs(manifest, results, summary)
        return 0
    return 1


def write_final_outputs(manifest, results, summary):
    SUMMARY_PATH.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    report = render_report(summary, manifest)
    REPORT_PATH.write_text(report, encoding="utf-8")
    # Regenerate the dashboard from the final result records with the latest template.
    try:
        tracker = ProgressTracker(manifest, "official", bc.WORKERS)
        if PROGRESS_PATH.is_file():
            old = json.loads(PROGRESS_PATH.read_text(encoding="utf-8"))
            tracker.startedAt = old.get("startedAt", tracker.startedAt)
        tracker.write()
    except Exception as exc:  # dashboard regeneration must not hide report success
        print(f"WARNING: dashboard regeneration failed: {exc}", file=sys.stderr)
    print(f"WROTE {REPORT_PATH} and {SUMMARY_PATH}", flush=True)


def cmd_report(args):
    manifest = load_manifest()
    results = load_all_results()
    summary = build_summary(manifest, results)
    write_final_outputs(manifest, results, summary)
    ok = (summary["counts"]["manifestRows"] == 792
          and summary["counts"]["resultsRows"] == 792
          and summary["smokeGatePassed"])
    if not ok:
        print(f"REPORT INCOMPLETE/GATE FAILED: rows={summary['counts']['resultsRows']}/"
              f"792 smokeGate={summary['smokeGatePassed']}", file=sys.stderr)
        return 1
    return 0


def cmd_all(args):
    manifest = compute_manifest()
    write_manifest(manifest)
    write_commands_txt(manifest)
    tracker = make_tracker(manifest, "smoke", args.workers)
    smoke_rows = [r for r in manifest["runs"] if r["kind"] == "smoke"]
    print(f"== Running {len(smoke_rows)} smoke rows ==", flush=True)
    execute_rows(manifest, smoke_rows, tracker, args.workers)
    results = load_all_results()
    summary = build_summary(manifest, results)
    gate = gate_b(summary)
    (ROOT / "EXTENDED_BENCHMARK_GATE_B.json").write_text(
        json.dumps(gate, indent=2), encoding="utf-8")
    if not gate["passed"]:
        print(f"GATE B FAILED: {gate}", file=sys.stderr)
        return 1
    tracker = make_tracker(manifest, "official", args.workers)
    official_rows = [r for r in manifest["runs"] if r["kind"] == "official"]
    print(f"== Running {len(official_rows)} official rows ==", flush=True)
    execute_rows(manifest, official_rows, tracker, args.workers)
    results = load_all_results()
    summary = build_summary(manifest, results)
    write_final_outputs(manifest, results, summary)
    return 0 if (summary["officialGateComplete"] and summary["smokeGatePassed"]) else 1


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=["manifest", "smoke", "official", "report", "all"])
    parser.add_argument("--workers", type=int, default=bc.WORKERS)
    parser.add_argument("--resume", action="store_true",
                        help="skip official rows that already have a non-failed result file")
    args = parser.parse_args(argv)
    if args.command == "manifest":
        return cmd_manifest(args)
    if args.command == "smoke":
        return cmd_smoke(args)
    if args.command == "official":
        return cmd_official(args)
    if args.command == "report":
        return cmd_report(args)
    if args.command == "all":
        return cmd_all(args)
    return 2


if __name__ == "__main__":
    raise SystemExit(main())
