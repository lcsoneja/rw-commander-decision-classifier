#!/usr/bin/env python3
"""Six-cell orthogonal smoke for the adaptive commander candidate.

Purpose: verify the adaptive code runs in the real headless game, logs every
decision/reward, updates only on free decisions, handles 2v2/3v3 team-share
followers, works with EK and RoN2, and records a replay for all six cells.
This is NOT a win-rate test.

Six cells (seed 20270001, 9600 ticks, tick interval 480, Impossible,
observeOnly=false, Area Control enabled, replay recorded):
  1 baseline 0.1.0 jar, no external mod, 1v1 Lake, team 1
  2 adaptive jar, adaptiveEnabled=false (rollback no-op), no external mod, 1v1 Lake, team 1
  3 adaptive jar, enabled, no external mod, 1v1 Lake, team 1
  4 adaptive jar, enabled, no external mod, 2v2 Islands, team 1 (leader + follower)
  5 adaptive jar, enabled, EK mod, 1v1 Volcano Duel, team 1
  6 adaptive jar, enabled, RoN2 (Pride of Nations 2), 3v3 Crossing, team 1

Never edits jars, sources, maps, or mods. Launches disposable hardlinked homes
under dev-tests/smoke-orthogonal-runs/ and writes:
  ADAPTIVE_SMOKE_RESULTS.json
  ADAPTIVE_SMOKE_REPORT.md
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
import bench_common as bc  # noqa: E402
import run_extended_benchmark as ext  # noqa: E402

ROOT = HERE.parent
OUT_ROOT = HERE / "smoke-orthogonal-runs"
OUT_JSON = ROOT / "ADAPTIVE_SMOKE_RESULTS.json"
OUT_MD = ROOT / "ADAPTIVE_SMOKE_REPORT.md"
REPORT_TITLE = "Adaptive Commander — Six-Cell Orthogonal Smoke Report"
BASELINE_CELL_NOTE = [
    "- Cell 1 uses the authoritative 0.1.0 jar; the adaptive layer does not",
    "  exist in it, so zero adaptive records is the expected baseline.",
]

SEED = 20270001
TICKS = 9600
INTERVAL = 480
DIFFICULTY = 3
TIMEOUT_SEC = 900

JARS = {
    "0.1.0": {
        "path": "dist/rw-commander-0.1.0.jar",
        "sha256": "d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920",
    },
    "adaptive": {
        "path": "dist/rw-commander-adaptive.jar",
        "sha256": "609652b6ffc4a9e0b88df00d0f3d3e8d0dc8bb5f474006821853ccb94bfd30c7",
    },
}

MODS = {
    "no-mod": {"name": "no-mod", "label": "classifier-only",
                "folderId": None, "title": None},
    "EK": {"name": "EK", "label": "classifier + EK",
           "folderId": "2749712324", "title": "EK_Definitive_Edition_2026h59"},
    "RoN2": {"name": "RoN2", "label": "classifier + RoN2",
             "folderId": "3752653849", "title": "Pride of Nations 2"},
}

MAPS = {m["file"]: m for m in bc.MAPS}

CELLS = [
    {
        "cell": "cell1-baseline-0.1.0",
        "purpose": "0.1.0 baseline reference; no adaptive layer exists",
        "jar": "0.1.0",
        "mod": "no-mod",
        "map": "[p2]Lake (2p).tmx",
        "formation": "1v1",
        "targetTeam": 1,
        "adaptiveProps": {},
    },
    {
        "cell": "cell2-adaptive-disabled-rollback",
        "purpose": "candidate jar with adaptiveEnabled=false is a strict no-op",
        "jar": "adaptive",
        "mod": "no-mod",
        "map": "[p2]Lake (2p).tmx",
        "formation": "1v1",
        "targetTeam": 1,
        "adaptiveProps": {"rwcommander.adaptiveEnabled": "false"},
    },
    {
        "cell": "cell3-adaptive-enabled-1v1",
        "purpose": "adaptive enabled single commander: free decisions, reward, updates, summary",
        "jar": "adaptive",
        "mod": "no-mod",
        "map": "[p2]Lake (2p).tmx",
        "formation": "1v1",
        "targetTeam": 1,
        "adaptiveProps": {},
    },
    {
        "cell": "cell4-adaptive-2v2-follower",
        "purpose": "2v2 team share: leader adapts, follower logs shared_follower without updates",
        "jar": "adaptive",
        "mod": "no-mod",
        "map": "[p4]Islands (4p).tmx",
        "formation": "2v2",
        "targetTeam": 1,
        "adaptiveProps": {},
    },
    {
        "cell": "cell5-adaptive-ek-1v1",
        "purpose": "external mod EK compatibility with adaptive layer",
        "jar": "adaptive",
        "mod": "EK",
        "map": "[p2]Volcano Duel (2p).tmx",
        "formation": "1v1",
        "targetTeam": 1,
        "adaptiveProps": {},
    },
    {
        "cell": "cell6-adaptive-ron2-3v3",
        "purpose": "RoN2 mod and 3v3 team share: three commanded teams, leader/followers",
        "jar": "adaptive",
        "mod": "RoN2",
        "map": "[p6]Crossing (6p).tmx",
        "formation": "3v3",
        "targetTeam": 1,
        "adaptiveProps": {},
    },
]


def now_iso() -> str:
    return datetime.now(UTC).strftime("%Y-%m-%dT%H:%M:%SZ")


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def rel(path: Path) -> str:
    try:
        return path.resolve().relative_to(ROOT.resolve()).as_posix()
    except Exception:
        return path.as_posix()


def read_jsonl(path: Path):
    out = []
    if not path.is_file():
        return out
    with open(path, encoding="utf-8", errors="replace") as fh:
        for line in fh:
            if line.strip():
                try:
                    out.append(json.loads(line))
                except Exception:
                    out.append({"_parseError": line[:200]})
    return out


def parse_report(text: str) -> dict:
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


def parse_stdout(text: str) -> dict:
    lines = text.splitlines()
    active_mods, disabled_mods = [], []
    for line in lines:
        m = re.search(r"Mod: '([^']+)' - Memory use:[^\n]*?mb(.*)$", line)
        if not m:
            continue
        title, tail = m.group(1), m.group(2) or ""
        bucket = disabled_mods if "disabled" in tail.lower() else active_mods
        if title not in bucket:
            bucket.append(title)
    no_start = sorted({m.group(1) for m in re.finditer(
        r"had no starting units \(Team: ([A-Z])\)", text)})
    defeated = sorted({m.group(1) for m in re.finditer(
        r"(?:was defeated|has been wiped out) \(Team: ([A-Z])\)", text)})
    kept = sorted({int(m.group(1)) for m in re.finditer(
        r"\[RWCommander\] team (\d+) kept on built-in AI", text)})
    multi = None
    mm = re.search(
        r"\[RWCommander\] multi-team controller active: commandedTeams=\[([^\]]*)\]", text)
    if mm:
        multi = [int(x.strip()) for x in mm.group(1).split(",") if x.strip()]
    init_lines = [ln.strip() for ln in lines if "[RWCommander] init v" in ln]
    model_lines = [ln.strip() for ln in lines if "[RWCommander] architecture models:" in ln]
    terminal = re.search(r"match terminal \(tick (\d+)\)", text)
    stopped = re.search(r"Headless session stopped at tick (\d+)", text)
    replay_started = re.search(r"Headless replay recording started: (.+)$", text, re.M)
    replay_stopped = re.search(r"Headless replay recording stopped: (.+)$", text, re.M)
    error_lines = [ln.strip() for ln in lines
                   if (" ERROR " in ln or "Exception" in ln or "Error loading map" in ln)]
    return {
        "activeMods": active_mods,
        "disabledMods": disabled_mods,
        "noStartingUnitsTeams": no_start,
        "defeatedTeams": defeated,
        "keptOnBuiltInAiTeams": kept,
        "multiTeamControllerTeams": multi,
        "initLines": init_lines,
        "modelLines": model_lines,
        "terminalTick": int(terminal.group(1)) if terminal else None,
        "stoppedTick": int(stopped.group(1)) if stopped else None,
        "replayStarted": replay_started.group(1).strip() if replay_started else None,
        "replayStopped": replay_stopped.group(1).strip() if replay_stopped else None,
        "logErrorLines": error_lines[:20],
        "logErrorCount": len(error_lines),
    }


def team_letter(team_id: int) -> str:
    return chr(ord("A") + team_id)


def expected_mods(mod_cfg: dict):
    titles = [bc.AREA_CONTROL_TITLE, bc.CLASSIFIER_TITLE]
    if mod_cfg.get("title"):
        titles.append(mod_cfg["title"])
    return titles


def summarize_attack_feasibility(home: Path) -> dict:
    decisions = 0
    attacker_feasible_decisions = 0
    attack_chosen = 0
    zero_mobile_decisions = 0
    ratios = []
    max_mobile = 0.0
    max_static = 0.0
    max_own = 0.0
    journals = sorted((home / "commander-logs").glob("commander-*.jsonl"))
    for journal in journals:
        with open(journal, encoding="utf-8") as fh:
            for line in fh:
                line = line.strip()
                if not line:
                    continue
                try:
                    row = json.loads(line)
                except json.JSONDecodeError:
                    continue
                decisions += 1
                inp = row.get("input") or {}
                mobile = float(inp.get("visibleEnemyMobilePower") or 0.0)
                static = float(inp.get("visibleEnemyStaticPower") or 0.0)
                own = float(inp.get("ownPower") or 0.0)
                max_mobile = max(max_mobile, mobile)
                max_static = max(max_static, static)
                max_own = max(max_own, own)
                if mobile <= 0.0:
                    zero_mobile_decisions += 1
                elif "ownToEnemyMobilePowerRatio" in inp:
                    ratios.append(float(inp["ownToEnemyMobilePowerRatio"]))
                opts = row.get("options") or []
                if any(o.get("id") == "attack" and o.get("feasible")
                       for o in opts):
                    attacker_feasible_decisions += 1
                if row.get("chosen") == "attack":
                    attack_chosen += 1
    return {
        "journals": len(journals),
        "decisions": decisions,
        "attackFeasibleDecisions": attacker_feasible_decisions,
        "attackChosen": attack_chosen,
        "zeroEnemyMobileDecisions": zero_mobile_decisions,
        "minOwnToEnemyMobilePowerRatio": round(min(ratios), 4) if ratios else None,
        "maxOwnToEnemyMobilePowerRatio": round(max(ratios), 4) if ratios else None,
        "maxOwnCombatPower": max_own,
        "maxVisibleEnemyMobilePower": max_mobile,
        "maxVisibleEnemyStaticPower": max_static,
    }


def run_cell(cell: dict) -> dict:
    jar_spec = JARS[cell["jar"]]
    jar_abs = ROOT / jar_spec["path"]
    mod_cfg = MODS[cell["mod"]]
    map_cfg = MAPS[cell["map"]]
    map_abs = bc.BENCH_MAPS / cell["map"]
    commanded = bc.commanded_teams(cell["formation"], cell["targetTeam"])
    opponents = [t for t in range(1, map_cfg["teams"] + 1) if t not in commanded]
    expected_ai = list(range(1, map_cfg["teams"] + 1))
    expected_no_start = [team_letter(0)] + [
        team_letter(t) for t in range(map_cfg["teams"] + 1, 8)]
    active_titles = expected_mods(mod_cfg)
    run_id = cell["cell"]
    home = OUT_ROOT / run_id

    # --- pre-launch verification ---
    if not jar_abs.is_file():
        raise RuntimeError(f"missing jar: {jar_abs}")
    if not map_abs.is_file():
        raise RuntimeError(f"missing map: {map_abs}")
    jar_sha_before = sha256(jar_abs)
    map_sha = sha256(map_abs)
    mod_title_now = None
    if mod_cfg.get("folderId"):
        mod_title_now = ext.read_mod_title(mod_cfg["folderId"])
        if mod_title_now != mod_cfg["title"]:
            raise RuntimeError(
                f"installed mod title mismatch for {mod_cfg['folderId']}: "
                f"{mod_title_now!r} != {mod_cfg['title']!r}")
    if jar_sha_before != jar_spec["sha256"]:
        raise RuntimeError(
            f"jar hash mismatch for {run_id}: {jar_sha_before} != {jar_spec['sha256']}")

    if home.exists():
        shutil.rmtree(home)
    bc.prepare_launch_home(home, jar_abs, mod_cfg)

    props = {
        "rwcommander.targetTeam": cell["targetTeam"],
        "rwcommander.commandedTeams": ",".join(str(t) for t in commanded),
        "rwcommander.teamStrategyShare": "true",
        "rwcommander.tickIntervalTicks": INTERVAL,
        "rwcommander.observeOnly": "false",
        "rwcommander.rng_seed": SEED,
    }
    for t in commanded:
        props[f"rwcommander.team{t}.rng_seed"] = SEED
    props.update(cell["adaptiveProps"])

    replay_name = f"{run_id}.replay"
    cmd = [
        str(bc.JAVA), "-Drwx.headless.turbo=true",
        f"-Dlaunch.dir={home.as_posix()}",
        f"-Drwx.assetsDir={bc.TEST_ASSETS.as_posix()}",
    ]
    for k, v in props.items():
        cmd.append(f"-D{k}={v}")
    cmd += [
        "-cp", str(bc.DESKTOP_JAR), "io.github.rwx.DesktopMain",
        "--headless", f"--map=bench-maps/{cell['map']}", f"--ticks={TICKS}",
        f"--record-replay={replay_name}",
    ]
    env = os.environ.copy()
    env["APPDATA"] = str(home / "appdata")
    stdout_path = home / "stdout.txt"
    started = now_iso()
    t0 = time.time()
    timed_out = False
    proc_rc = None
    stderr_note = None
    try:
        with open(stdout_path, "w", encoding="utf-8", errors="replace") as fh:
            proc = subprocess.run(cmd, cwd=str(ROOT), stdout=fh,
                                   stderr=subprocess.STDOUT, env=env,
                                   timeout=TIMEOUT_SEC)
        proc_rc = proc.returncode
    except subprocess.TimeoutExpired:
        timed_out = True
        proc_rc = -999
        stderr_note = f"timeout after {TIMEOUT_SEC}s"
    except Exception as exc:  # noqa: BLE001
        proc_rc = -998
        stderr_note = f"{type(exc).__name__}: {exc}"
    elapsed = round(time.time() - t0, 3)

    jar_sha_after = sha256(jar_abs)
    copy_path = home / "mods" / "units" / "rw-commander.jar"
    copy_sha = sha256(copy_path) if copy_path.is_file() else None

    text = stdout_path.read_text(encoding="utf-8", errors="replace") if stdout_path.is_file() else ""
    parsed = parse_stdout(text)
    logs_dir = home / "commander-logs"
    journal_files = sorted(logs_dir.glob("commander-*.jsonl"))
    arch_files = sorted(logs_dir.glob("architecture-*.jsonl"))
    report_files = sorted(logs_dir.glob("report-*.txt"))
    journals = {f.name: read_jsonl(f) for f in journal_files}
    arch_journals = {f.name: read_jsonl(f) for f in arch_files}
    reports = {f.name: parse_report(f.read_text(encoding="utf-8", errors="replace"))
               for f in report_files}
    all_decisions = [e for entries in journals.values() for e in entries]
    all_arch = [e for entries in arch_journals.values() for e in entries]
    adaptive_records = [e for e in all_arch
                         if e.get("record") in ("adaptive", "adaptive_fallback")]
    adaptive_summaries = [e for e in all_arch if e.get("record") == "adaptive_summary"]
    adaptive_fallback_records = [e for e in adaptive_records
                                  if e.get("record") == "adaptive_fallback"
                                  or e.get("fallback") is True]
    free_reason_counts = {}
    for e in adaptive_records:
        k = str(e.get("freeReason"))
        free_reason_counts[k] = free_reason_counts.get(k, 0) + 1
    adaptive_by_team = {}
    for e in adaptive_records:
        t = str(e.get("team"))
        d = adaptive_by_team.setdefault(t, {
            "records": 0, "free": 0, "forced": 0, "rewardApplied": 0,
            "maxUpdates": 0, "fallbacks": 0, "freeReasons": {},
            "sharedFollowerWithUpdates": 0,
            "sharedFollowerWithRewardApplied": 0,
        })
        d["records"] += 1
        if e.get("free") is True:
            d["free"] += 1
        else:
            d["forced"] += 1
        rc = e.get("rewardComponents") or {}
        if rc.get("applied") is True:
            d["rewardApplied"] += 1
        d["maxUpdates"] = max(d["maxUpdates"], int(e.get("updates") or 0))
        if e.get("fallback") is True:
            d["fallbacks"] += 1
        reason = str(e.get("freeReason"))
        d["freeReasons"][reason] = d["freeReasons"].get(reason, 0) + 1
        if reason == "shared_follower":
            if int(e.get("updates") or 0) != 0:
                d["sharedFollowerWithUpdates"] += 1
            if rc.get("applied") is True:
                d["sharedFollowerWithRewardApplied"] += 1
    summaries_by_team = {}
    for s in adaptive_summaries:
        summaries_by_team[str(s.get("team"))] = {
            "team": s.get("team"),
            "outcome": s.get("outcome"),
            "algorithm": s.get("algorithm"),
            "decideCalls": s.get("decideCalls"),
            "freeDecisions": s.get("freeDecisions"),
            "forcedDecisions": s.get("forcedDecisions"),
            "updates": s.get("updates"),
            "fallbacks": s.get("fallbacks"),
            "skipEmergency": s.get("skipEmergency"),
            "skipPivot": s.get("skipPivot"),
            "skipFollower": s.get("skipFollower"),
            "skipDisabled": s.get("skipDisabled"),
            "disabledForMatch": s.get("disabledForMatch"),
            "disabledReason": s.get("disabledReason"),
            "cumulativeReward": s.get("cumulativeReward"),
            "meanReward": s.get("meanReward"),
            "terminalRewardApplied": s.get("terminalRewardApplied"),
            "terminalBonus": s.get("terminalBonus"),
            "n": s.get("n"),
            "mean": s.get("mean"),
        }
    report_errors = sum((r.get("errorCount") or 0) for r in reports.values())
    report_failed_orders = sum((r.get("ordersFailed") or 0) for r in reports.values())
    report_decisions = sum((r.get("decisions") or 0) for r in reports.values())
    duration_ticks = parsed["terminalTick"] or parsed["stoppedTick"]
    replay_path = home / "replays" / replay_name
    replay_exists = replay_path.is_file()
    replay_bytes = replay_path.stat().st_size if replay_exists else 0

    # --- failure checks ---
    reasons = []
    if timed_out:
        reasons.append("timeout")
    if proc_rc != 0:
        reasons.append(f"exit_code_{proc_rc}")
    if stderr_note:
        reasons.append(f"process_error:{stderr_note}")
    if jar_sha_before != jar_spec["sha256"] or jar_sha_after != jar_spec["sha256"]:
        reasons.append("jar_hash_changed")
    if copy_sha != jar_spec["sha256"]:
        reasons.append("launch_copy_hash_mismatch")
    if set(parsed["activeMods"]) != set(active_titles):
        reasons.append(
            f"active_mods_mismatch observed={parsed['activeMods']} expected={active_titles}")
    if parsed["keptOnBuiltInAiTeams"] != sorted(commanded):
        reasons.append(
            f"commanded_teams_mismatch observed={parsed['keptOnBuiltInAiTeams']} expected={sorted(commanded)}")
    if len(commanded) > 1 and parsed["multiTeamControllerTeams"] != commanded:
        reasons.append(
            f"multi_team_controller_mismatch observed={parsed['multiTeamControllerTeams']} expected={commanded}")
    if set(parsed["noStartingUnitsTeams"]) != set(expected_no_start):
        reasons.append(
            f"starting_teams_mismatch observed_no_start={parsed['noStartingUnitsTeams']} expected_no_start={expected_no_start}")
    for t in expected_ai:
        if team_letter(t) in parsed["noStartingUnitsTeams"]:
            reasons.append(f"team_missing_starting_units:{t}")
    if not journal_files:
        reasons.append("missing_journals")
    if len(journal_files) < len(commanded):
        reasons.append(f"journal_count_{len(journal_files)}_below_commanded_{len(commanded)}")
    if len(arch_files) < len(commanded):
        reasons.append(f"architecture_journal_count_{len(arch_files)}_below_commanded_{len(commanded)}")
    if len(reports) < len(commanded):
        reasons.append(f"report_count_{len(reports)}_below_commanded_{len(commanded)}")
    if not all_decisions:
        reasons.append("zero_decisions")
    if report_decisions != len(all_decisions):
        reasons.append(f"report_decisions_{report_decisions}_vs_journal_{len(all_decisions)}")
    if report_errors != 0:
        reasons.append(f"report_error_count:{report_errors}")
    if report_failed_orders != 0:
        reasons.append(f"orders_failed:{report_failed_orders}")
    if parsed["logErrorCount"] > 0:
        reasons.append(f"log_error_lines:{parsed['logErrorCount']}")
    if not parsed["modelLines"]:
        reasons.append("missing_classifier_init_signature")
    if len(parsed["modelLines"]) < len(commanded):
        reasons.append(
            f"model_ready_lines_{len(parsed['modelLines'])}_below_commanded_{len(commanded)}")
    if any("ready" not in line for line in parsed["modelLines"]):
        reasons.append("classifier_model_not_ready")
    arch_model_statuses = sorted({str(e.get("modelStatus")) for e in all_arch
                                   if e.get("modelStatus") is not None})
    if any(not s.startswith("ready") for s in arch_model_statuses):
        reasons.append(f"architecture_model_status_not_ready:{arch_model_statuses}")
    if not parsed["terminalTick"] and parsed["stoppedTick"] is None:
        reasons.append("missing_terminal_or_stopped_marker")
    for name, entries in journals.items():
        if not entries:
            reasons.append(f"zero_decisions_in_journal:{name}")
        elif duration_ticks is not None:
            last_tick = int(entries[-1].get("tick") or 0)
            if duration_ticks - last_tick > 2 * INTERVAL:
                reasons.append(f"last_decision_too_early:{name}:{last_tick}/{duration_ticks}")
    if not replay_exists or replay_bytes <= 0:
        reasons.append("replay_missing_or_empty")
    if parsed["replayStarted"] is None or parsed["replayStopped"] is None:
        reasons.append("replay_log_evidence_missing")

    # --- cell-specific adaptive checks ---
    if cell["cell"] == "cell1-baseline-0.1.0":
        if adaptive_records:
            reasons.append(f"baseline_has_adaptive_records:{len(adaptive_records)}")
        if adaptive_summaries:
            reasons.append(f"baseline_has_adaptive_summaries:{len(adaptive_summaries)}")
    elif cell["cell"] == "cell2-adaptive-disabled-rollback":
        if adaptive_records:
            reasons.append(f"disabled_has_adaptive_records:{len(adaptive_records)}")
        if adaptive_summaries:
            reasons.append(f"disabled_has_adaptive_summaries:{len(adaptive_summaries)}")
    else:
        if not adaptive_records:
            reasons.append("no_adaptive_records")
        if len(adaptive_summaries) < len(commanded):
            reasons.append(
                f"adaptive_summary_count_{len(adaptive_summaries)}_below_commanded_{len(commanded)}")
        if adaptive_fallback_records:
            reasons.append(f"adaptive_fallbacks:{len(adaptive_fallback_records)}")
        for t in commanded:
            ts = str(t)
            if ts not in adaptive_by_team:
                reasons.append(f"no_adaptive_records_for_team:{t}")
                continue
            team_free = int(adaptive_by_team[ts]["free"])
            team_updates = int(adaptive_by_team[ts]["maxUpdates"])
            if team_free > 0 and team_updates < 1:
                reasons.append(f"no_adaptive_updates_for_leader_team:{t}")
            if team_free == 0 and team_updates != 0:
                reasons.append(f"follower_team_had_updates:{t}:{team_updates}")
            if adaptive_by_team[ts]["sharedFollowerWithUpdates"] > 0:
                reasons.append(f"follower_updated_posterior_team:{t}")
            if adaptive_by_team[ts]["sharedFollowerWithRewardApplied"] > 0:
                reasons.append(f"follower_applied_reward_team:{t}")
            summary = summaries_by_team.get(ts)
            if not summary:
                reasons.append(f"no_adaptive_summary_for_team:{t}")
            else:
                if summary.get("disabledForMatch") is True:
                    reasons.append(f"adaptive_disabled_for_match_team:{t}")
                if int(summary.get("fallbacks") or 0) != 0:
                    reasons.append(f"adaptive_summary_fallbacks_team:{t}")
        if cell["cell"] in ("cell4-adaptive-2v2-follower", "cell6-adaptive-ron2-3v3"):
            if not any(r.get("freeReason") == "shared_follower" for r in adaptive_records):
                reasons.append("no_shared_follower_records")
            follower_teams = sorted({r.get("team") for r in adaptive_records
                                      if r.get("freeReason") == "shared_follower"})
            if not any(t != 1 for t in follower_teams):
                reasons.append("no_non_leader_follower_team")
        if cell["cell"] == "cell3-adaptive-enabled-1v1":
            if not any(e.get("free") is True for e in adaptive_records):
                reasons.append("no_free_decisions")
            if not any(((e.get("rewardComponents") or {}).get("applied") is True)
                        for e in adaptive_records):
                reasons.append("no_reward_applied")

    outcome, outcome_label, _ = ext.judge_outcome(
        expected_ai, commanded, set(parsed["noStartingUnitsTeams"]),
        set(parsed["defeatedTeams"]))

    result = {
        "cell": run_id,
        "purpose": cell["purpose"],
        "passed": not reasons,
        "failureReasons": reasons,
        "jarLabel": cell["jar"],
        "jarPath": jar_spec["path"],
        "jarSha256": jar_sha_after,
        "modName": mod_cfg["name"],
        "modId": mod_cfg.get("folderId"),
        "modTitle": mod_cfg.get("title"),
        "installedModTitle": mod_title_now,
        "expectedActiveMods": active_titles,
        "observedActiveMods": parsed["activeMods"],
        "observedDisabledMods": parsed["disabledMods"],
        "map": cell["map"],
        "mapPath": rel(map_abs),
        "mapSha256": map_sha,
        "formation": cell["formation"],
        "playerTeamCount": map_cfg["teams"],
        "targetTeam": cell["targetTeam"],
        "commandedTeams": commanded,
        "opponentTeams": opponents,
        "expectedAiTeams": expected_ai,
        "seed": SEED,
        "ticks": TICKS,
        "tickInterval": INTERVAL,
        "difficulty": DIFFICULTY,
        "observeOnly": False,
        "areaControlEnabled": True,
        "adaptiveProps": cell["adaptiveProps"],
        "recordReplay": True,
        "replay": {
            "name": replay_name,
            "path": rel(replay_path) if replay_exists else None,
            "exists": replay_exists,
            "bytes": replay_bytes,
            "startedLog": parsed["replayStarted"],
            "stoppedLog": parsed["replayStopped"],
        },
        "command": cmd,
        "outputDir": rel(home),
        "stdoutPath": rel(stdout_path),
        "stdoutBytes": stdout_path.stat().st_size if stdout_path.is_file() else 0,
        "startedAt": started,
        "finishedAt": now_iso(),
        "elapsedSec": elapsed,
        "exitCode": proc_rc,
        "timedOut": timed_out,
        "outcome": outcome,
        "outcomeLabel": outcome_label,
        "terminalTick": parsed["terminalTick"],
        "stoppedTick": parsed["stoppedTick"],
        "defeatedTeams": parsed["defeatedTeams"],
        "noStartingUnitsTeams": parsed["noStartingUnitsTeams"],
        "keptOnBuiltInAiTeams": parsed["keptOnBuiltInAiTeams"],
        "multiTeamControllerTeams": parsed["multiTeamControllerTeams"],
        "decisions": len(all_decisions),
        "decisionsByJournal": {f.name: len(v) for f, v in
                                 [(f, journals[f.name]) for f in journal_files]},
        "reportDecisions": report_decisions,
        "reportErrors": report_errors,
        "reportFailedOrders": report_failed_orders,
        "reportsByFile": reports,
        "logErrorCount": parsed["logErrorCount"],
        "logErrorLines": parsed["logErrorLines"],
        "classifierInitLines": parsed["initLines"],
        "classifierModelLines": parsed["modelLines"],
        "architectureModelStatuses": arch_model_statuses,
        "adaptive": {
            "records": len(adaptive_records),
            "fallbackRecords": len(adaptive_fallback_records),
            "summaries": len(adaptive_summaries),
            "freeReasonCounts": free_reason_counts,
            "byTeam": adaptive_by_team,
            "summaryByTeam": summaries_by_team,
        },
        "attack": summarize_attack_feasibility(home),
    }
    return result


def write_outputs(results: list[dict], elapsed_total: float, workers: int = 6):
    all_ok = all(r["passed"] for r in results)
    overall = {
        "generatedAt": now_iso(),
        "protocol": "six-cell orthogonal smoke (not a win-rate test)",
        "seed": SEED,
        "ticks": TICKS,
        "tickInterval": INTERVAL,
        "difficulty": DIFFICULTY,
        "observeOnly": False,
        "areaControlEnabled": True,
        "recordReplay": True,
        "workers": workers,
        "workerModelNote": (
            f"The six cells were launched by run_orthogonal_smoke.py with "
            f"--workers {workers}; no separate model worker was invoked "
            "because the smoke is a deterministic harness run, not a "
            "model-generation task."
        ),
        "totalElapsedSec": round(elapsed_total, 3),
        "allPassed": all_ok,
        "passed": sum(1 for r in results if r["passed"]),
        "failed": sum(1 for r in results if not r["passed"]),
        "results": results,
    }
    OUT_JSON.write_text(json.dumps(overall, indent=2), encoding="utf-8")

    lines = [
        f"# {REPORT_TITLE}",
        "",
        f"Generated: {overall['generatedAt']}",
        "",
        "This is a **coding/mechanics smoke**, not a win-rate test. All six",
        f"cells use seed `{SEED}`, {TICKS:,} ticks, tick interval {INTERVAL},",
        "Impossible, `observeOnly=false`, Area Control enabled, and replay",
        "recording enabled.",
        "",
        f"**Overall: {'PASS' if all_ok else 'FAIL'}** "
        f"({overall['passed']} passed, {overall['failed']} failed; "
        f"total wall time {overall['totalElapsedSec']} s).",
        "",
        "## Results",
        "",
        "| Cell | Jar | Mod | Map / formation | Outcome | Decisions | Adaptive records | Free / forced | Updates | Fallbacks | Replay | Status |",
        "|---|---|---|---|---|---|---|---|---|---|---|---|",
    ]
    for r in results:
        a = r["adaptive"]
        free = sum(int(v.get("free") or 0) for v in a["byTeam"].values())
        forced = sum(int(v.get("forced") or 0) for v in a["byTeam"].values())
        updates = max([int(v.get("maxUpdates") or 0)
                        for v in a["byTeam"].values()] or [0])
        lines.append(
            f"| {r['cell']} | {r['jarLabel']} | {r['modName']} | "
            f"{r['map']} / {r['formation']} | {r['outcome']} | {r['decisions']} | "
            f"{a['records']} | {free} / {forced} | {updates} | "
            f"{a['fallbackRecords']} | "
            f"{'yes' if r['replay']['exists'] and r['replay']['bytes'] > 0 else 'NO'} "
            f"({r['replay']['bytes']} bytes) | "
            f"{'PASS' if r['passed'] else 'FAIL: ' + '; '.join(r['failureReasons'])} |")
    lines += ["", "## Per-cell adaptive details", ""]
    for r in results:
        a = r["adaptive"]
        lines.append(f"### {r['cell']}")
        lines.append("")
        lines.append(f"- Purpose: {r['purpose']}")
        lines.append(f"- Jar: `{r['jarPath']}` SHA-256 `{r['jarSha256']}`")
        lines.append(f"- Commands: target team {r['targetTeam']}, "
                     f"commanded teams {r['commandedTeams']}")
        lines.append(f"- Active mods observed: {r['observedActiveMods']}")
        lines.append(f"- Outcome: {r['outcome']} — {r['outcomeLabel']} "
                     f"(terminal tick {r['terminalTick']}, stopped tick {r['stoppedTick']})")
        lines.append(f"- Decisions: {r['decisions']}; report errors: "
                     f"{r['reportErrors']}; failed orders: {r['reportFailedOrders']}; "
                     f"log error lines: {r['logErrorCount']}")
        lines.append(f"- Replay: `{r['replay']['path']}` "
                     f"({r['replay']['bytes']} bytes); started log: "
                     f"`{r['replay']['startedLog']}`; stopped log: "
                     f"`{r['replay']['stoppedLog']}`")
        atk = r.get("attack") or {}
        lines.append(
            f"- Attack feasibility: {atk.get('attackFeasibleDecisions', 0)} "
            f"of {atk.get('decisions', 0)} decisions had a feasible attack "
            f"option; attacks chosen: {atk.get('attackChosen', 0)}; "
            f"zero-enemy-mobile decisions: "
            f"{atk.get('zeroEnemyMobileDecisions', 0)}; "
            f"own-to-enemy-mobile ratio range: "
            f"{atk.get('minOwnToEnemyMobilePowerRatio')}-"
            f"{atk.get('maxOwnToEnemyMobilePowerRatio')} "
            f"(mobile > 0 only); max own combat power: "
            f"{atk.get('maxOwnCombatPower')}; max visible enemy mobile: "
            f"{atk.get('maxVisibleEnemyMobilePower')}; max visible enemy "
            f"static: {atk.get('maxVisibleEnemyStaticPower')}")
        lines.append(f"- Adaptive records: {a['records']}; fallback records: "
                     f"{a['fallbackRecords']}; summaries: {a['summaries']}; "
                     f"free reasons: {a['freeReasonCounts']}")
        for team, d in a["byTeam"].items():
            lines.append(
                f"  - Team {team}: records={d['records']}, free={d['free']}, "
                f"forced={d['forced']}, rewardApplied={d['rewardApplied']}, "
                f"maxUpdates={d['maxUpdates']}, fallbacks={d['fallbacks']}, "
                f"freeReasons={d['freeReasons']}, "
                f"sharedFollowerWithUpdates={d['sharedFollowerWithUpdates']}, "
                f"sharedFollowerWithRewardApplied="
                f"{d['sharedFollowerWithRewardApplied']}")
        for team, s in a["summaryByTeam"].items():
            lines.append(
                f"  - Summary team {team}: outcome={s['outcome']}, "
                f"algorithm={s['algorithm']}, decideCalls={s['decideCalls']}, "
                f"freeDecisions={s['freeDecisions']}, "
                f"forcedDecisions={s['forcedDecisions']}, updates={s['updates']}, "
                f"fallbacks={s['fallbacks']}, skipEmergency={s['skipEmergency']}, "
                f"skipPivot={s['skipPivot']}, skipFollower={s['skipFollower']}, "
                f"disabledForMatch={s['disabledForMatch']}, "
                f"cumulativeReward={s['cumulativeReward']}, "
                f"terminalRewardApplied={s['terminalRewardApplied']}, "
                f"n={s['n']}")
        if r["failureReasons"]:
            lines.append(f"- Failure reasons: {r['failureReasons']}")
        lines.append("")
    lines += [
        "## Notes and limits",
        "",
        *BASELINE_CELL_NOTE,
        "- Cell 2 uses the candidate jar with `-Drwcommander.adaptiveEnabled=false`;",
        "  zero adaptive records proves the layer is a strict no-op.",
        "- The six-cell smoke does not establish a win rate. Cell outcomes are",
        "  recorded only for completeness.",
        "- The unit probe (`rwcommander.engine.AdaptiveBanditProbe`) covers fault",
        "  fallback, circuit breaker, determinism, UCB, and terminal summary; see",
        "  `ADAPTIVE_COMMANDER_PLAN.md`.",
        "- The attack-feasibility probe (`rwcommander.engine.AttackFeasibilityProbe`)",
        "  covers the mobile/static enemy power split, the 0.75 gate, and journal",
        "  field logging.",
        "- The six cells were launched by `run_orthogonal_smoke.py` with",
        f"  `--workers {workers}` (this run: {workers}). No separate model worker",
        "  is invoked because no model generation is needed for this smoke.",
    ]
    OUT_MD.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main(argv=None) -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--workers", type=int, default=6)
    ap.add_argument("--cell", action="append", default=None,
                    help="run only the named cell (repeatable)")
    args = ap.parse_args(argv)
    selected = CELLS
    if args.cell:
        selected = [c for c in CELLS if c["cell"] in set(args.cell)]
        if len(selected) != len(set(args.cell)):
            raise SystemExit("unknown --cell name")
    OUT_ROOT.mkdir(parents=True, exist_ok=True)
    t0 = time.time()
    results = []
    with ThreadPoolExecutor(max_workers=max(1, args.workers)) as pool:
        futs = {pool.submit(run_cell, c): c for c in selected}
        for fut in as_completed(futs):
            r = fut.result()
            results.append(r)
            print(f"[{'PASS' if r['passed'] else 'FAIL'}] {r['cell']} "
                  f"outcome={r['outcome']} decisions={r['decisions']} "
                  f"adaptive={r['adaptive']['records']} "
                  f"sec={r['elapsedSec']} "
                  f"{'reasons=' + str(r['failureReasons']) if r['failureReasons'] else ''}",
                  flush=True)
    order = {c["cell"]: i for i, c in enumerate(CELLS)}
    results.sort(key=lambda r: order.get(r["cell"], 999))
    elapsed_total = time.time() - t0
    write_outputs(results, elapsed_total, args.workers)
    print(f"wrote {OUT_JSON}")
    print(f"wrote {OUT_MD}")
    return 0 if all(r["passed"] for r in results) else 1


if __name__ == "__main__":
    raise SystemExit(main())
