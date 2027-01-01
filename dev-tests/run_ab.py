#!/usr/bin/env python3
"""Paired A/B harness for RW Commander Decision Classifier.

Runs:
  1. Two identical matches (fixed mod RNG seed, same map/flags) for a determinism smoke check.
  2. One or more paired observeOnly=true vs observeOnly=false matches at aiDifficulty=3
     (Impossible), one pair per requested mod RNG seed.

This script only drives the existing headless runner and parses its logs/journal/report.
It does not modify RWX or the mod source.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import sys
from collections import Counter
from datetime import datetime
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import run_regression as reg  # reuse the existing headless launcher

ROOT = reg.ROOT
MOD_JAR = reg.MOD_JAR
DESKTOP_JAR = reg.DESKTOP_JAR
ASSETS = reg.ASSETS
PREFS_TEMPLATE = reg.PREFS_TEMPLATE
JAVA = reg.JAVA

DEFAULT_MAP = "[p2]Big Island (2p).tmx"
DEFAULT_SEED = 20261228
DEFAULT_TICKS = 36000
DEFAULT_TICK_INTERVAL = 480
CHECKPOINTS = (18000, 36000)
AB_RUNS = HERE / "ab-runs"

BENCHMARK_MAPS = (
    "[p2]Big Island (2p).tmx",
    "[p2]Small_Island (2p).tmx",
    "[p3]King of the Middle_spectator_1v1 (2AI).tmx",
)
BENCHMARK_SLUGS = {
    "[p2]Big Island (2p).tmx": "bigisland",
    "[p2]Small_Island (2p).tmx": "smallisland",
    "[p3]King of the Middle_spectator_1v1 (2AI).tmx": "kingmiddle",
}
DEFAULT_BENCHMARK_CASES = ";".join(f"{m}@1;{m}@2" for m in BENCHMARK_MAPS)
DEFAULT_BENCHMARK_REPORT = ROOT / "PHASE2_BENCHMARK_REPORT.md"
DEFAULT_BENCHMARK_JSON = ROOT / "PHASE2_BENCHMARK_RESULTS.json"


def impossible_prefs() -> str:
    text = PREFS_TEMPLATE.read_text(encoding="utf-8")
    new, n = re.subn(r'(?m)^aiDifficulty\s*=\s*".*"\s*$', 'aiDifficulty = "3"', text)
    if n == 0:
        new = text.rstrip("\n") + '\naiDifficulty = "3"\n'
    return new


def run_one(name: str, ticks: int, observe_only: bool, target_team: int,
            map_name: str, seed: int, tick_interval: int):
    props = {
        "rwcommander.targetTeam": target_team,
        "rwcommander.observeOnly": str(observe_only).lower(),
        "rwcommander.team1.rng_seed": seed,
        "rwcommander.tickIntervalTicks": tick_interval,
    }
    print(f"== Running {name}: observeOnly={observe_only} targetTeam={target_team} "
          f"map={map_name} seed={seed} ticks={ticks}", flush=True)
    result = reg.run_match(name, ticks, props=props, map_name=map_name,
                            prefs_text=impossible_prefs())
    print(f"   rc={result['rc']} elapsed={result['elapsed']:.1f}s "
          f"decisions={len(result['entries'])}", flush=True)
    return result


def team_letter(team_id: int) -> str:
    return chr(ord("A") + team_id) if 0 <= team_id < 26 else str(team_id)


def map_slug(map_name: str) -> str:
    if map_name in BENCHMARK_SLUGS:
        return BENCHMARK_SLUGS[map_name]
    slug = re.sub(r"[^A-Za-z0-9]+", "_", map_name).strip("_").lower()
    return slug[:40] or "map"


def parse_benchmark_cases(spec: str):
    cases = []
    for raw in spec.split(";"):
        raw = raw.strip()
        if not raw:
            continue
        if "@" not in raw:
            raise SystemExit(f"invalid --cases item (expected map@team): {raw}")
        map_name, team_text = raw.rsplit("@", 1)
        cases.append((map_name.strip(), int(team_text.strip())))
    if not cases:
        raise SystemExit("--benchmark requires at least one map@team case")
    return cases


def benchmark_run_name(map_name: str, target_team: int, observe_only: bool, seed: int) -> str:
    arm = "observe" if observe_only else "active"
    return f"bench-{map_slug(map_name)}-t{target_team}-{arm}-s{seed}"


def write_run_meta(name: str, result):
    run_dir = AB_RUNS / name
    if run_dir.exists():
        (run_dir / "bench-meta.json").write_text(json.dumps({
            "name": name,
            "rc": result.get("rc"),
            "elapsed": round(result.get("elapsed") or 0.0, 2),
        }), encoding="utf-8")


def team_desc(team: str) -> str:
    if not team or len(team) != 1 or not ("A" <= team <= "Z"):
        return str(team)
    return f"{team} (teamId={ord(team) - ord('A')})"


def norm_reason(text: str | None) -> str:
    if not text:
        return ""
    return re.sub(r"\s*\([^)]*\)", "", text).strip()


def snapshot_at(entries, tick: int):
    if not entries:
        return None
    chosen = None
    for e in entries:
        if e.get("tick", 0) <= tick:
            chosen = e
        else:
            break
    if chosen is None:
        chosen = entries[0]
        note = "before first decision"
    elif chosen.get("tick") == tick:
        note = "exact"
    elif chosen.get("tick", 0) < tick and chosen is entries[-1]:
        note = "match ended earlier; final journal state"
    else:
        note = "nearest journal tick at/before checkpoint"
    inp = chosen.get("input", {})
    own_units = sum(int(u.get("count", 0)) for u in inp.get("ownUnits", []) or [])
    combatish = sum(
        int(u.get("count", 0)) for u in (inp.get("ownUnits", []) or [])
        if not u.get("building") and str(u.get("type", "")).lower() != "builder")
    vis = inp.get("enemiesVisible", []) or []
    return {
        "requested_tick": tick,
        "tick": chosen.get("tick"),
        "note": note,
        "ownCredits": inp.get("credits"),
        "ownUnits": own_units,
        "ownCombatish": combatish,
        "ownPower": inp.get("ownPower"),
        "visibleEnemyUnits": len(vis),
        "visibleEnemyPower": inp.get("visibleEnemyPower"),
        "enemyCredits": "n/a (fog-legal observation only)",
    }


def first_combat_tick(entries):
    for e in entries:
        for u in (e.get("input") or {}).get("ownUnits", []) or []:
            if int(u.get("count", 0)) <= 0:
                continue
            if u.get("building"):
                continue
            if str(u.get("type", "")).lower() == "builder":
                continue
            return e.get("tick")
    return None


def analyze_l1_holds(entries):
    first = first_combat_tick(entries)
    out = {
        "firstCombatTick": first,
        "totalHolds": 0,
        "earlyNoCombatUnits": 0,
        "architectureHintHold": 0,
        "architectureHintHoldWithGuardVeto": 0,
        "architectureHintHoldLegal1": 0,
        "architectureHintHoldLegalMore": 0,
        "feasibilityGuardBlocksAllNonHold": 0,
        "other": 0,
        "holdTicks": [],
        "examples": [],
    }
    for e in entries:
        l1 = e.get("layer1") or {}
        if l1.get("chosen") != "L1_HOLD":
            continue
        out["totalHolds"] += 1
        tick = e.get("tick", 0)
        sel = l1.get("selection") or {}
        hint = sel.get("architectureHint") or e.get("architectureHint")
        rules = sel.get("rulesChoice")
        legal = sel.get("legalOptions")
        veto = l1.get("vetoSummary") or e.get("vetoSummary") or ""
        has_guard = "feasibility guard" in str(veto)
        if first is None or tick < first:
            cause = "early_no_combat_units"
            out["earlyNoCombatUnits"] += 1
        elif hint == "L1_HOLD":
            cause = "architecture_hint_L1_HOLD"
            out["architectureHintHold"] += 1
            if has_guard:
                out["architectureHintHoldWithGuardVeto"] += 1
            if legal is not None and int(legal) <= 1:
                out["architectureHintHoldLegal1"] += 1
            else:
                out["architectureHintHoldLegalMore"] += 1
        elif legal is not None and int(legal) <= 1:
            cause = "feasibility_guard_blocks_all_non_hold"
            out["feasibilityGuardBlocksAllNonHold"] += 1
        else:
            cause = "other"
            out["other"] += 1
        out["holdTicks"].append(tick)
        if len(out["examples"]) < 10:
            out["examples"].append({
                "tick": tick,
                "cause": cause,
                "hint": hint,
                "rulesChoice": rules,
                "legalOptions": legal,
                "vetoSummary": str(veto)[:400],
            })
    return out


def parse_persistence(report: str):
    pat = re.compile(
        r"\[RWCommander\] order-persistence (\S+) \+(30|120): "
        r"evaluated=(\d+) alivePositional=(\d+) movingCloser=(\d+)/(\d+) \(([^)]*)\) "
        r"atTarget=(\d+) nonPositional=(\d+) dead=(\d+) missing=(\d+) "
        r"retainEligible=(\d+) retainingTargetId=(\d+)/(\d+) \(([^)]*)\)")
    per_option = {}
    for m in pat.finditer(report):
        opt = m.group(1)
        lag = int(m.group(2))
        item = {
            "evaluated": int(m.group(3)),
            "alivePositional": int(m.group(4)),
            "movingCloser": int(m.group(5)),
            "movingCloserDen": int(m.group(6)),
            "movingCloserPct": m.group(7),
            "atTarget": int(m.group(8)),
            "nonPositional": int(m.group(9)),
            "dead": int(m.group(10)),
            "missing": int(m.group(11)),
            "retainEligible": int(m.group(12)),
            "retainingTargetId": int(m.group(13)),
            "retainingTargetIdDen": int(m.group(14)),
            "retainingTargetIdPct": m.group(15),
        }
        per_option.setdefault(opt, {})[lag] = item
    totals = {}
    for lag in (30, 120):
        sums = Counter()
        for opt in per_option.values():
            it = opt.get(lag)
            if it:
                for k in ("evaluated", "alivePositional", "movingCloser", "movingCloserDen",
                          "atTarget", "nonPositional", "dead", "missing",
                          "retainEligible", "retainingTargetId", "retainingTargetIdDen"):
                    sums[k] += it[k]
        totals[lag] = {
            "evaluated": sums["evaluated"],
            "alivePositional": sums["alivePositional"],
            "movingCloser": sums["movingCloser"],
            "movingCloserDen": sums["movingCloserDen"],
            "atTarget": sums["atTarget"],
            "nonPositional": sums["nonPositional"],
            "dead": sums["dead"],
            "missing": sums["missing"],
            "retainEligible": sums["retainEligible"],
            "retainingTargetId": sums["retainingTargetId"],
            "retainingTargetIdDen": sums["retainingTargetIdDen"],
        }
    return per_option, totals


def parse_report_regex(report: str):
    out = {}
    for key, pattern in [
        ("idle_sweeper_fires", r"idle_sweeper_fires:\s*(\d+)"),
        ("idle_sweeper_lease_skipped", r"idle_sweeper_lease_skipped:\s*(\d+)"),
        ("orders_submitted", r"orders submitted:\s*(\d+)"),
        ("orders_failed", r"orders failed:\s*(\d+)"),
        ("orders_vetoed_submit", r"orders vetoed at submit:\s*(\d+)"),
        ("error_count", r"error count:\s*(\d+)"),
        ("decisions", r"^decisions:\s*(\d+)"),
    ]:
        m = re.search(pattern, report, re.M)
        out[key] = int(m.group(1)) if m else None
    return out


def parse_engine_evidence(log_text: str):
    global_seed = None
    m = re.search(r"global Seed:\s*(\d+)", log_text)
    if m:
        global_seed = int(m.group(1))
    team_lines = []
    wipe_lines = []
    for raw in log_text.splitlines():
        line = raw.strip()
        if re.search(r"team \d+ kept on built-in AI|AiPlayerState\(teamId=", line):
            team_lines.append(line)
        if re.search(r"(?:was defeated|has been wiped out|had no starting units) \(Team: [A-Z]\)", line):
            wipe_lines.append(line)
    return global_seed, team_lines[:8], wipe_lines[:16]


def analyze(result, ticks: int, target_team: int, observe_only: bool,
            map_name: str = DEFAULT_MAP, seed: int = DEFAULT_SEED):
    entries = result["entries"]
    log_text = result["out"].read_text(encoding="utf-8", errors="replace")
    report = result["report"]
    l2_choices = Counter(str(e.get("chosen")) for e in entries)
    l1_choices = Counter(str((e.get("layer1") or {}).get("chosen")) for e in entries)
    authority = Counter(str(e.get("authority")) for e in entries)
    modes = Counter(str((e.get("selection") or {}).get("mode")) for e in entries)
    fallback = Counter(str(e.get("fallbackReason")) for e in entries
                       if e.get("fallbackReason"))
    veto_all = Counter()
    veto_l2 = Counter()
    veto_l1 = Counter()
    for e in entries:
        for o in e.get("options", []) or []:
            r = norm_reason(o.get("vetoReason"))
            if r:
                veto_all[r] += 1
                veto_l2[r] += 1
        for o in (e.get("layer1") or {}).get("options", []) or []:
            r = norm_reason(o.get("vetoReason"))
            if r:
                veto_all[r] += 1
                veto_l1[r] += 1
    order_results = Counter(str(e.get("orderResult")) for e in entries)
    failed_orders = sum(v for k, v in order_results.items()
                         if k.lower().startswith(("reject", "error", "fail", "veto")))
    accepted_orders = order_results.get("accepted", 0)

    terminal = re.search(r"match terminal \(tick (\d+)\)", log_text)
    stopped = re.search(r"Headless session stopped at tick (\d+)", log_text)
    duration_ticks = int(terminal.group(1)) if terminal else (
        int(stopped.group(1)) if stopped else (entries[-1]["tick"] if entries else ticks))
    own = team_letter(target_team)
    global_seed, team_ai_lines, wipe_lines = parse_engine_evidence(log_text)
    ai_name_match = re.search(
        r"AiPlayerState\(teamId=" + str(target_team) + r", name=([^,]+),", log_text)
    ai_player_name = ai_name_match.group(1).strip() if ai_name_match else "unknown"
    mod_control_teams = sorted({
        int(m.group(1)) for m in re.finditer(
            r"\[RWCommander\] team (\d+) kept on built-in AI", log_text)
    })
    journal_teams = sorted({
        int(m.group(1)) for p in (result.get("journals") or []) for m in [
            re.search(r"commander-t(\d+)-", Path(p).name)] if m
    })
    defeated = set()
    for m in re.finditer(r"sendSystemMessage:[^\n]*?(?:was defeated|has been wiped out) "
                          r"\(Team: ([A-Z])\)", log_text):
        defeated.add(m.group(1))
    no_units = set()
    for m in re.finditer(r"Not showing defeated message:[^\n]*?"
                          r"(?:had no starting units) \(Team: ([A-Z])\)", log_text):
        no_units.add(m.group(1))
    all_teams = [team_letter(i) for i in range(8)]
    starting_teams = [t for t in all_teams if t not in no_units]
    remaining_teams = [t for t in starting_teams if t not in defeated]
    commander_no_start = own in no_units
    if commander_no_start:
        result_label = "n/a (commander team had no starting units)"
        commander_won = None
        winner_teams = remaining_teams
    elif own in defeated:
        result_label = "commander-team loss"
        commander_won = False
        winner_teams = remaining_teams
    elif defeated and remaining_teams == [own]:
        result_label = "commander-team win"
        commander_won = True
        winner_teams = [own]
    elif defeated and own not in defeated:
        result_label = "inconclusive (defeat recorded, other teams remain)"
        commander_won = None
        winner_teams = remaining_teams
    elif terminal:
        result_label = "terminal without defeat line"
        commander_won = None
        winner_teams = []
    elif stopped and int(stopped.group(1)) >= ticks:
        result_label = "tick limit (no defeat line)"
        commander_won = None
        winner_teams = []
    else:
        result_label = "unknown (no terminal marker)"
        commander_won = None
        winner_teams = []
    persistence, persistence_totals = parse_persistence(report)
    report_meta = parse_report_regex(report)
    snaps = {str(c): snapshot_at(entries, c) for c in CHECKPOINTS}
    l1_holds = analyze_l1_holds(entries)
    return {
        "name": result["name"],
        "rc": result["rc"],
        "elapsed_sec": round(result.get("elapsed") or 0.0, 2),
        "observeOnly": observe_only,
        "targetTeam": target_team,
        "ownTeam": own,
        "commanderTeam": own,
        "commanderHadNoStartingUnits": commander_no_start,
        "map": map_name,
        "seed": seed,
        "globalSeed": global_seed,
        "aiPlayerName": ai_player_name,
        "teamAiLines": team_ai_lines,
        "wipeLines": wipe_lines,
        "modControlTeams": mod_control_teams,
        "journalTeamIds": journal_teams,
        "opponentTeams": [t for t in starting_teams if t != own],
        "decisions": len(entries),
        "lastDecisionTick": entries[-1]["tick"] if entries else None,
        "durationTicks": duration_ticks,
        "result": result_label,
        "commanderTeamWon": commander_won,
        "winnerTeams": winner_teams,
        "startingTeams": starting_teams,
        "remainingTeams": remaining_teams,
        "defeatedTeams": sorted(defeated),
        "noStartingUnitsTeams": sorted(no_units),
        "l2Choices": dict(l2_choices),
        "l1Choices": dict(l1_choices),
        "l2HoldCount": l2_choices.get("hold", 0),
        "l2HoldPct": round(100.0 * l2_choices.get("hold", 0) / len(entries), 2) if entries else 0.0,
        "l1HoldCount": l1_choices.get("L1_HOLD", 0),
        "l1HoldPct": round(100.0 * l1_choices.get("L1_HOLD", 0) / len(entries), 2) if entries else 0.0,
        "l1HoldDiagnostics": l1_holds,
        "categories": dict(authority),
        "modes": dict(modes),
        "fallbackReasons": dict(fallback),
        "vetoes": dict(veto_all),
        "vetoesL2": dict(veto_l2),
        "vetoesL1": dict(veto_l1),
        "orderResults": dict(order_results),
        "acceptedOrders": accepted_orders,
        "failedOrders": failed_orders,
        "reportMeta": report_meta,
        "persistence": persistence,
        "persistenceTotals": persistence_totals,
        "snapshots": snaps,
        "journalPath": str(result["journal"]),
        "reportPath": str(result["report_file"]),
        "logPath": str(result["out"]),
        "journalEntries": entries,
        "logText": log_text,
        "reportText": report,
        "cmd": (f'{JAVA} -Drwx.headless.turbo=true -Dlaunch.dir="{(AB_RUNS / result["name"]).as_posix()}" '
                f'-Drwx.assetsDir="{ASSETS.as_posix()}" -Drwcommander.targetTeam={target_team} '
                f'-Drwcommander.observeOnly={str(observe_only).lower()} '
                f'-Drwcommander.team1.rng_seed={seed} '
                f'-Drwcommander.tickIntervalTicks={DEFAULT_TICK_INTERVAL} '
                f'-cp "{DESKTOP_JAR}" io.github.rwx.DesktopMain --headless '
                f'--map=maps/skirmish/{map_name} --ticks={ticks}'),
    }


def pct(num, den):
    return f"{100.0 * num / den:.1f}%" if den else "n/a"


def veto_count(vetoes, prefix):
    for k, v in vetoes.items():
        if k.startswith(prefix):
            return v
    return 0


def persistence_cell(totals):
    parts = []
    for lag in (30, 120):
        t = totals[lag]
        move = f"{t['movingCloser']}/{t['movingCloserDen']} ({pct(t['movingCloser'], t['movingCloserDen'])})"
        keep = f"{t['retainingTargetId']}/{t['retainingTargetIdDen']} ({pct(t['retainingTargetId'], t['retainingTargetIdDen'])})"
        parts.append(f"+{lag}: moveCloser={move}, retainTarget={keep}")
    return "; ".join(parts)


def snapshot_cell(snap):
    if not snap:
        return "n/a"
    return (f"tick {snap['tick']} ({snap['note']}): own credits={snap['ownCredits']}, "
            f"units={snap['ownUnits']} (combatish={snap['ownCombatish']}), power={snap['ownPower']}; "
            f"visible enemy units={snap['visibleEnemyUnits']}, power={snap['visibleEnemyPower']}, "
            f"credits={snap['enemyCredits']}")


def veto_cell(vetoes):
    if not vetoes:
        return "none"
    return ", ".join(f"{k}={v}" for k, v in sorted(vetoes.items()))


def authority_cell(a):
    if not a:
        return "n/a"
    total = sum(a.values())
    return ", ".join(f"{k}: {v} ({100.0 * v / total:.1f}%)" for k, v in sorted(a.items()))


def outcome_word(run):
    if run is None:
        return "n/a"
    if run.get("commanderHadNoStartingUnits"):
        return "N/A (no starting units)"
    if run["commanderTeamWon"] is True:
        return "WON"
    if run["commanderTeamWon"] is False:
        return "LOST"
    return "UNKNOWN"


def winner_cell(run):
    if not run:
        return "n/a"
    return ", ".join(team_desc(t) for t in run["winnerTeams"]) or "none/undetermined"


def defeated_cell(run):
    if not run:
        return "n/a"
    return ", ".join(team_desc(t) for t in run["defeatedTeams"]) or "none"


def run_determinism(runs):
    a, b = runs
    mismatches = []
    compare_fields = [
        ("result", "outcome"),
        ("globalSeed", "engine global seed"),
        ("durationTicks", "duration/terminal tick"),
        ("decisions", "decision count"),
        ("l2HoldCount", "L2 hold count"),
        ("l2HoldPct", "L2 hold %"),
        ("l1HoldCount", "L1 hold count"),
        ("categories", "authority categories"),
        ("modes", "selection modes"),
        ("vetoes", "veto counts"),
        ("failedOrders", "failed orders"),
        ("acceptedOrders", "accepted orders"),
        ("persistenceTotals", "+30/+120 persistence totals"),
        ("snapshots", "snapshots at 18000/36000"),
        ("reportMeta", "report meta counters"),
        ("l2Choices", "L2 choice counts"),
    ]
    for field, label in compare_fields:
        va, vb = a.get(field), b.get(field)
        if va != vb:
            mismatches.append({"field": field, "label": label, "a": va, "b": vb})
    return mismatches


def detailed_log_lines(run):
    lines = []
    for line in run["logText"].splitlines():
        if "[RWCommander]" in line or "match terminal" in line or "Headless session" in line:
            lines.append(line)
    return lines


def lease_ttl_section():
    src = (ROOT / "rw-commander-mod/src/rwcommander/engine/UnitAssignmentTracker.java").read_text(encoding="utf-8")
    names = {
        "DEFAULT_LEASE_TICKS": "DEFAULT_LEASE_TICKS",
        "SHORT_LEASE_TICKS": "SHORT_LEASE_TICKS",
        "MEDIUM_LEASE_TICKS": "MEDIUM_LEASE_TICKS",
        "SCOUT_LEASE_TICKS": "SCOUT_LEASE_TICKS",
        "ENGAGE_LEASE_TICKS": "ENGAGE_LEASE_TICKS",
        "DEFEND_GUARD_LEASE_TICKS": "DEFEND_GUARD_LEASE_TICKS",
        "HARD_MAX_LEASE_TICKS": "HARD_MAX_LEASE_TICKS",
        "MAX_TRACKED_LEASES": "MAX_TRACKED_LEASES",
    }
    vals = {}
    for key in names:
        m = re.search(rf"public static final int {key}\s*=\s*(\d+);", src)
        vals[key] = int(m.group(1)) if m else None
    cfg = (ROOT / "rw-commander-mod/src/rwcommander/CommanderConfig.java").read_text(encoding="utf-8")
    m = re.search(r"public int idleStallTicks\s*=\s*(\d+);", cfg)
    idle = int(m.group(1)) if m else None
    return vals, idle


def build_report(results, ticks, map_name, seeds, mismatches, persist_path, orientation=None):
    smoke = [r for r in results if r["name"].startswith("smoke-")]
    pairs = [r for r in results if r["name"].startswith(("observe-", "active-"))]
    out = []
    out.append("# Phase 1 A/B report")
    out.append("")
    out.append(f"- Date: {datetime.now().isoformat(timespec='seconds')}")
    out.append(f"- Repo: `{ROOT}`")
    out.append(f"- Map: `{map_name}` (vanilla)")
    out.append("- AI difficulty: `aiDifficulty=3` (Impossible)")
    out.append(f"- Mod seeds tested: `{', '.join(str(s) for s in seeds)}`; tick interval: `{DEFAULT_TICK_INTERVAL}`")
    out.append(f"- Tick limit: `{ticks}`")
    jar_path = ROOT / "dist" / "rw-commander.jar"
    if jar_path.exists():
        jar_bytes = jar_path.read_bytes()
        out.append(f"- Artifact: `{jar_path}` size `{len(jar_bytes)}` bytes, SHA-256 `{hashlib.sha256(jar_bytes).hexdigest()}`")
        out.append(f"- Artifact modified: `{datetime.fromtimestamp(jar_path.stat().st_mtime).astimezone().isoformat(timespec='seconds')}`")
    out.append("- Build baseline commit: `5436cbe`; working tree contains the uncommitted Phase 1 follow-up changes.")
    reg_path = HERE / "phase1_phase1fixes_regression.txt"
    if reg_path.exists():
        matches = re.findall(r"(?m)^RESULT:\s*(.+)$",
                              reg_path.read_text(encoding="utf-8", errors="replace"))
        if matches:
            out.append(f"- Regression evidence: `{reg_path}` (`RESULT: {matches[-1].strip()}`)")
    probe_path = HERE / "phase1_phase1fixes_probe.txt"
    if probe_path.exists():
        matches = re.findall(r"(?m)^RESULT:\s*(.+)$",
                              probe_path.read_text(encoding="utf-8", errors="replace"))
        if matches:
            out.append(f"- Phase 1 fixes probe evidence: `{probe_path}` (`RESULT: {matches[-1].strip()}`)")
    out.append("- Determinism note: the RWX headless runner does not expose a match seed, so only the mod RNG seed is fixed; the game's own `global Seed` is uncontrolled. Every paired result below is descriptive, not causal evidence.")
    out.append("- Note: `currentTargetId` is the only engine order state exposed by the API. The order-persistence ratios are proxies over position and that field, not full command state.")
    out.append("")
    out.append("## Team/orientation mapping (verified from engine log before rerunning)")
    out.append("")
    evidence_run = next((r for r in pairs if not r["observeOnly"]), pairs[0] if pairs else (smoke[0] if smoke else None))
    if evidence_run:
        out.append(f"Evidence from `{evidence_run['name']}`:")
        out.append("")
        for line in evidence_run["teamAiLines"][:4]:
            out.append(f"- `{line}`")
        for line in evidence_run["wipeLines"][:8]:
            out.append(f"- `{line}`")
        out.append("")
    out.append("- Mapping: `teamId=0` is Team A, `teamId=1` is Team B. In the `targetTeam=1` runs the commander is on **Team B (teamId=1)**.")
    out.append("- The engine line saying Team A was wiped out means the **opponent** Team A lost; it does not contradict the `targetTeam=1 (team B)` label. When the log reports `defeated=['A']` with Team B remaining, the commander's team won.")
    out.append("")
    out.append("## Summary table")
    out.append("")
    out.append("| Match | Map | observeOnly | Commander team | Engine global seed | Defeated teams | Winner team(s) | Commander team outcome | Result | Duration/ticks | Authority breakdown | repeat-cap vetoes | cooldown vetoes | dwell vetoes | Other vetoes | Decisions | L2 hold % | L1 L1_HOLD % | Failed orders | Sweeper fires/skips | Economy/army @18000 | Economy/army @36000 | +30/+120 persistence |")
    out.append("|---|---|---:|---|---:|---|---|---|---|---:|---|---:|---:|---:|---|---:|---:|---:|---:|---|---|---|---|")
    for r in results:
        hold = f"{r['l2HoldCount']}/{r['decisions']} ({r['l2HoldPct']}%)"
        l1hold = f"{r['l1HoldCount']}/{r['decisions']} ({r['l1HoldPct']}%)"
        sweeps = f"{r['reportMeta'].get('idle_sweeper_fires')}/{r['reportMeta'].get('idle_sweeper_lease_skipped')}"
        known = ("repeat cap", "cooldown", "dwell")
        other = {k: v for k, v in r["vetoes"].items()
                 if not any(k.startswith(p) for p in known)}
        out.append(
            f"| {r['name']} | {r['map']} | {str(r['observeOnly']).lower()} | "
            f"{team_desc(r['commanderTeam'])} | {r['globalSeed']} | {defeated_cell(r)} | "
            f"{winner_cell(r)} | {outcome_word(r)} | {r['result']} | {r['durationTicks']} | "
            f"{authority_cell(r['categories'])} | "
            f"{veto_count(r['vetoes'], 'repeat cap')} | {veto_count(r['vetoes'], 'cooldown')} | "
            f"{veto_count(r['vetoes'], 'dwell')} | {veto_cell(other)} | {r['decisions']} | {hold} | "
            f"{l1hold} | {r['failedOrders']} | {sweeps} | {snapshot_cell(r['snapshots']['18000'])} | "
            f"{snapshot_cell(r['snapshots']['36000'])} | {persistence_cell(r['persistenceTotals'])} |")
    out.append("")
    out.append("## Paired A/B by seed (descriptive only; single pairs are INCONCLUSIVE as causal evidence)")
    out.append("")
    pair_seeds = sorted({r["seed"] for r in pairs})
    for seed in pair_seeds:
        obs = next((r for r in pairs if r["seed"] == seed and r["observeOnly"]), None)
        act = next((r for r in pairs if r["seed"] == seed and not r["observeOnly"]), None)
        out.append(f"### Seed {seed}")
        out.append("")
        if obs and act:
            out.append(f"- Commander team: {team_desc(obs['commanderTeam'])} (both runs).")
            out.append(f"- Engine global seed: observe={obs['globalSeed']}, active={act['globalSeed']} (not controlled).")
            out.append(f"- Observer/winner: observeOnly=true -> {obs['result']}, winner(s) {winner_cell(obs)}; observeOnly=false -> {act['result']}, winner(s) {winner_cell(act)}.")
            out.append(f"- Commander team outcome: observeOnly=true `{outcome_word(obs)}`; observeOnly=false `{outcome_word(act)}`.")
            out.append(f"- Duration/ticks: observeOnly=true `{obs['durationTicks']}`; observeOnly=false `{act['durationTicks']}` (active - observe = `{act['durationTicks'] - obs['durationTicks']:+d}`).")
            out.append(f"- Decisions: observeOnly=true `{obs['decisions']}`; observeOnly=false `{act['decisions']}`.")
            out.append(f"- L2 hold: observeOnly=true `{obs['l2HoldCount']}/{obs['decisions']}` ({obs['l2HoldPct']}%); observeOnly=false `{act['l2HoldCount']}/{act['decisions']}` ({act['l2HoldPct']}%).")
            out.append(f"- L1 L1_HOLD: observeOnly=true `{obs['l1HoldCount']}/{obs['decisions']}` ({obs['l1HoldPct']}%); observeOnly=false `{act['l1HoldCount']}/{act['decisions']}` ({act['l1HoldPct']}%).")
            out.append(f"- Accepted/failed orders: observeOnly=true `{obs['acceptedOrders']}/{obs['failedOrders']}`; observeOnly=false `{act['acceptedOrders']}/{act['failedOrders']}`.")
            out.append(f"- Sweeper fires/lease-skipped: observeOnly=true `{obs['reportMeta'].get('idle_sweeper_fires')}/{obs['reportMeta'].get('idle_sweeper_lease_skipped')}`; observeOnly=false `{act['reportMeta'].get('idle_sweeper_fires')}/{act['reportMeta'].get('idle_sweeper_lease_skipped')}`.")
            out.append(f"- Persistence observeOnly=true: `{persistence_cell(obs['persistenceTotals'])}`.")
            out.append(f"- Persistence observeOnly=false: `{persistence_cell(act['persistenceTotals'])}`.")
            out.append(f"- At 18000 ticks: observeOnly=true {snapshot_cell(obs['snapshots']['18000'])}; observeOnly=false {snapshot_cell(act['snapshots']['18000'])}.")
            out.append(f"- At 36000 ticks/match end: observeOnly=true {snapshot_cell(obs['snapshots']['36000'])}; observeOnly=false {snapshot_cell(act['snapshots']['36000'])}.")
        else:
            out.append("- Incomplete pair.")
        out.append("")
    obs_runs = [r for r in pairs if r["observeOnly"]]
    act_runs = [r for r in pairs if not r["observeOnly"]]
    obs_wins = sum(1 for r in obs_runs if r["commanderTeamWon"] is True)
    act_wins = sum(1 for r in act_runs if r["commanderTeamWon"] is True)
    out.append("### Win rate across seeds (descriptive only)")
    out.append("")
    out.append(f"- observeOnly=true commander-team win rate: `{obs_wins}/{len(obs_runs)}`")
    out.append(f"- observeOnly=false commander-team win rate: `{act_wins}/{len(act_runs)}`")
    out.append(f"- **Not causal evidence**: only {len(pair_seeds)} seed pair(s), the engine `global Seed` is uncontrolled, and each match diverges dynamically. A single pair is labeled **INCONCLUSIVE** for commander effect; this table only reports what happened across the small set.")
    out.append("")
    out.append("## L1_HOLD diagnostic breakdown")
    out.append("")
    out.append("| Match | Decisions | L1_HOLD total | Early: no combat unit yet | Architecture hint L1_HOLD | Hint L1_HOLD + guard veto | Hint L1_HOLD legal=1 / legal>1 | Guard blocks all non-HOLD | Other | Hold ticks |")
    out.append("|---|---:|---:|---:|---:|---:|---|---:|---:|---|")
    for r in results:
        d = r["l1HoldDiagnostics"]
        ticks_list = ",".join(str(t) for t in d["holdTicks"])
        out.append(
            f"| {r['name']} | {r['decisions']} | {d['totalHolds']} | {d['earlyNoCombatUnits']} | "
            f"{d['architectureHintHold']} | {d['architectureHintHoldWithGuardVeto']} | "
            f"{d['architectureHintHoldLegal1']} / {d['architectureHintHoldLegalMore']} | "
            f"{d['feasibilityGuardBlocksAllNonHold']} | {d['other']} | {ticks_list or 'none'} |")
    out.append("")
    for r in results:
        d = r["l1HoldDiagnostics"]
        out.append(f"- `{r['name']}` first combat-ish own unit at tick `{d['firstCombatTick']}`; "
                   f"total L1_HOLD={d['totalHolds']}: earlyNoCombat={d['earlyNoCombatUnits']}, "
                   f"hintL1_HOLD={d['architectureHintHold']} (with guard veto={d['architectureHintHoldWithGuardVeto']}), "
                   f"guardBlocksAllNonHold={d['feasibilityGuardBlocksAllNonHold']}, other={d['other']}.")
        for ex in d["examples"]:
            out.append(f"  - example tick {ex['tick']}: cause={ex['cause']}, hint={ex['hint']}, "
                       f"rulesChoice={ex['rulesChoice']}, legalOptions={ex['legalOptions']}, "
                       f"vetoSummary=`{ex['vetoSummary']}`")
    out.append("")
    out.append("Interpretation: `L1_HOLD` does not issue a hold order (`HOLD: no unit command is issued`). These holds come from (a) the early game before any own combat-ish unit exists, (b) the architecture focus choosing `L1_HOLD` (e.g. Expand_Economy/Tech_Up/NO_ACTION mapping), and/or (c) the feasibility guard vetoing `L1_ENGAGE`/`L1_SCOUT` targets (e.g. hazardous sector after mass loss, unreachable terrain), leaving only `L1_HOLD`. The counts differ with game state and the uncontrolled engine global seed, so a pair's L1_HOLD difference is not by itself a commander-issued hold effect.")
    out.append("")
    out.append("## Assignment lease TTLs")
    out.append("")
    vals, idle = lease_ttl_section()
    out.append("Implemented in `UnitAssignmentTracker.leaseTicksFor` (case-insensitive substring match, checked in this order):")
    out.append("")
    out.append("| Option id pattern | TTL ticks | Seconds at 60 ticks/s |")
    out.append("|---|---:|---:|")
    for pat, key in [
        ("DEFEND or GUARD", "DEFEND_GUARD_LEASE_TICKS"),
        ("SCOUT", "SCOUT_LEASE_TICKS"),
        ("ENGAGE or ATTACK", "ENGAGE_LEASE_TICKS"),
        ("HOLD, RALLY, or STAGE (hold-like)", "MEDIUM_LEASE_TICKS"),
        ("REGROUP or RETREAT", "MEDIUM_LEASE_TICKS"),
        ("EXPAND, PRODUCE, BUILD, or REPAIR", "SHORT_LEASE_TICKS"),
        ("MOVE", "DEFAULT_LEASE_TICKS"),
        ("anything else (default)", "DEFAULT_LEASE_TICKS"),
    ]:
        v = vals.get(key)
        out.append(f"| {pat} | {v} | {(v / 60.0) if v is not None else 'n/a'} |")
    out.append("")
    out.append(f"- Hard maximum from first command: `HARD_MAX_LEASE_TICKS={vals.get('HARD_MAX_LEASE_TICKS')}` ticks. Max tracked leases: `{vals.get('MAX_TRACKED_LEASES')}`. Idle sweep threshold: `idleStallTicks={idle}` ticks.")
    out.append("- Leases are registered only for accepted non-HOLD `ActionExecutor` submissions. Repeated accepted orders may refresh up to the hard maximum; movement/jitter cannot create or refresh leases.")
    out.append("")
    out.append("## Determinism smoke check (2 runs, same map/flags/mod seed)")
    out.append("")
    if not smoke:
        out.append("Not run.")
    else:
        for r in smoke:
            out.append(f"- `{r['name']}`: commander team {team_desc(r['commanderTeam'])}; result `{r['result']}`; winner(s) {winner_cell(r)}; engine `globalSeed={r['globalSeed']}`; duration `{r['durationTicks']}` ticks; decisions `{r['decisions']}`.")
        out.append("")
        if not mismatches:
            out.append("**No mismatches** in compared fields between the two smoke runs.")
        else:
            out.append(f"**MISMATCHES REPORTED (not blocking)**: {len(mismatches)} field(s) differ between the two identical mod-seed smoke runs:")
            out.append("")
            for m in mismatches:
                out.append(f"- `{m['field']}` ({m['label']}):")
                out.append(f"  - `{smoke[0]['name']}`: `{m['a']}`")
                out.append(f"  - `{smoke[1]['name']}`: `{m['b']}`")
        out.append("")
        out.append("**Conclusion:** The mod RNG seed is fixed, but the RWX headless runner does not expose or fix the game's own `global Seed` "
                   f"(observed: {', '.join(str(r['globalSeed']) for r in smoke)}), so identical mod-seed runs diverged in match dynamics. "
                   "The previous single-seed A/B pair is preserved and labeled **INCONCLUSIVE** at `PHASE1_AB_REPORT_single_seed_inconclusive.md`; the multi-seed pairs in this report are also descriptive only, not causal evidence.")
    out.append("")
    out.append("## Order-persistence summary (logging only; proxy over position/currentTargetId)")
    out.append("")
    for r in results:
        t = r["persistenceTotals"]
        out.append(f"- `{r['name']}` +30: evaluated={t[30]['evaluated']}, alivePositional={t[30]['alivePositional']}, dead={t[30]['dead']}, missing={t[30]['missing']}, nonPositional={t[30]['nonPositional']}, movingCloser={t[30]['movingCloser']}/{t[30]['movingCloserDen']}, retainingTargetId={t[30]['retainingTargetId']}/{t[30]['retainingTargetIdDen']}; "
                   f"+120: evaluated={t[120]['evaluated']}, alivePositional={t[120]['alivePositional']}, dead={t[120]['dead']}, missing={t[120]['missing']}, nonPositional={t[120]['nonPositional']}, movingCloser={t[120]['movingCloser']}/{t[120]['movingCloserDen']}, retainingTargetId={t[120]['retainingTargetId']}/{t[120]['retainingTargetIdDen']}.")
        prod = r["persistence"].get("produce")
        if prod:
            out.append("  - `produce` rows: " + "; ".join(
                f"+{lag}: evaluated={it['evaluated']}, dead={it['dead']}, missing={it['missing']}, nonPositional={it['nonPositional']}"
                for lag, it in sorted(prod.items())))
    out.append("")
    out.append("## targetTeam=2 orientation verification (no extra match run)")
    out.append("")
    if orientation:
        for line in orientation:
            out.append("- " + line.lstrip("- "))
    else:
        out.append("- Not checked.")
    out.append("")
    out.append("## Per-run details")
    out.append("")
    for r in results:
        out.append(f"### {r['name']}")
        out.append("")
        out.append(f"- Command: `{r['cmd']}`")
        out.append(f"- Exit code: `{r['rc']}`; wall time: {r['elapsed_sec']} s")
        out.append(f"- Headless log: `{r['logPath']}`")
        out.append(f"- Journal: `{r['journalPath']}`")
        out.append(f"- Report: `{r['reportPath']}`")
        out.append(f"- Outcome: `{r['result']}`; commander team `{team_desc(r['commanderTeam'])}`; winner(s) `{winner_cell(r)}`; commander team outcome `{outcome_word(r)}`; defeated teams `{defeated_cell(r)}`; no-start teams `{r['noStartingUnitsTeams']}`")
        out.append(f"- Engine global seed: `{r['globalSeed']}`")
        out.append(f"- Duration/ticks: `{r['durationTicks']}` (last decision tick `{r['lastDecisionTick']}`)")
        out.append(f"- Decisions: `{r['decisions']}`")
        out.append(f"- L2 choices: `{r['l2Choices']}`")
        out.append(f"- L1 choices: `{r['l1Choices']}`")
        out.append(f"- L2 hold: `{r['l2HoldCount']}/{r['decisions']} ({r['l2HoldPct']}%)`; L1 hold: `{r['l1HoldCount']}/{r['decisions']} ({r['l1HoldPct']}%)`")
        out.append(f"- L1_HOLD diagnostics: `{ {k: v for k, v in r['l1HoldDiagnostics'].items() if k not in ('examples', 'holdTicks')} }`")
        out.append(f"- Authority categories: `{r['categories']}`")
        out.append(f"- Selection modes: `{r['modes']}`")
        out.append(f"- Fallback reasons: `{r['fallbackReasons']}`")
        out.append(f"- Vetoes all: `{r['vetoes']}`")
        out.append(f"- Vetoes L2: `{r['vetoesL2']}`")
        out.append(f"- Vetoes L1: `{r['vetoesL1']}`")
        out.append(f"- Order results: `{r['orderResults']}`; accepted: `{r['acceptedOrders']}`; failed: `{r['failedOrders']}`")
        out.append(f"- Report counters: `{r['reportMeta']}`")
        out.append("- Order persistence by option:")
        if not r["persistence"]:
            out.append("  - N/A (no non-HOLD accepted submissions recorded; expected for observeOnly=true)")
        else:
            for opt, lags in sorted(r["persistence"].items()):
                for lag, it in sorted(lags.items()):
                    out.append(
                        f"  - `{opt}` +{lag}: evaluated={it['evaluated']}, "
                        f"movingCloser={it['movingCloser']}/{it['movingCloserDen']} ({it['movingCloserPct']}), "
                        f"atTarget={it['atTarget']}, nonPositional={it['nonPositional']}, "
                        f"dead={it['dead']}, missing={it['missing']}, "
                        f"retainingTargetId={it['retainingTargetId']}/{it['retainingTargetIdDen']} "
                        f"({it['retainingTargetIdPct']})")
        for c in CHECKPOINTS:
            out.append(f"- Snapshot @{c}: {snapshot_cell(r['snapshots'][str(c)])}")
        out.append("")
    out.append("## Full [RWCommander] log lines per run")
    out.append("")
    for r in results:
        out.append(f"### {r['name']} raw [RWCommander] lines")
        out.append("")
        for line in detailed_log_lines(r):
            out.append(line)
        out.append("")
    persist_path.write_text("\n".join(out) + "\n", encoding="utf-8")
    return out


def load_existing(name, observe_only, target_team, map_name, seed, tick_interval):
    run_dir = AB_RUNS / name
    out_path = AB_RUNS / f"{name}.txt"
    journals = sorted((run_dir / "commander-logs").glob(f"commander-t{target_team}-*.jsonl"))
    reports = sorted((run_dir / "commander-logs").glob(f"report-t{target_team}-*.txt"))
    if not reports or not out_path.exists():
        raise SystemExit(f"reuse: missing artifacts for {name} under {run_dir}")
    entries = ([json.loads(line) for line in journals[-1].read_text(encoding="utf-8").splitlines() if line.strip()]
               if journals else [])
    elapsed = None
    rc = 0
    meta_path = run_dir / "bench-meta.json"
    if meta_path.exists():
        meta = json.loads(meta_path.read_text(encoding="utf-8"))
        elapsed = meta.get("elapsed")
        rc = int(meta.get("rc", 0))
    console = HERE / "phase1_ab_console.txt"
    if elapsed is None and console.exists():
        m = re.search(r"== Running " + re.escape(name) + r":.*?\n\s+rc=\d+ elapsed=([0-9.]+)s",
                      console.read_text(encoding="utf-8", errors="replace"))
        if m:
            elapsed = float(m.group(1))
    return {
        "name": name,
        "rc": rc,
        "elapsed": elapsed,
        "out": out_path,
        "journal": journals[-1] if journals else None,
        "journals": journals,
        "report_file": reports[-1],
        "reports": reports,
        "report": reports[-1].read_text(encoding="utf-8", errors="replace"),
        "entries": entries,
    }


def orientation_evidence():
    lines = []
    probe_path = HERE / "phase1_target2_scope_probe.txt"
    if probe_path.exists():
        probe_out = [line for line in probe_path.read_text(encoding="utf-8").splitlines() if line.strip()]
        lines.append(f"`TargetTeam2ScopeProbe` output (`{probe_path}`): " + "; ".join(f"`{line.strip()}`" for line in probe_out))
    cfg_src = (ROOT / "rw-commander-mod/src/rwcommander/CommanderConfig.java").read_text(encoding="utf-8")
    mod_src = (ROOT / "rw-commander-mod/src/rwcommander/CommanderMod.java").read_text(encoding="utf-8")
    cmd_teams_match = re.search(r'public String commandedTeams = "([^"]*)";', cfg_src)
    cmd_teams_default = cmd_teams_match.group(1) if cmd_teams_match else "<not found>"
    lines.append(f"`CommanderConfig.commandedTeams` default: `{cmd_teams_default}` (blank).")
    lines.append("`CommanderConfig.commandedTeamList()` always starts with `targetTeam` and only appends entries from `commandedTeams`; with `targetTeam=2` and blank `commandedTeams` the list is `[2]`.")
    lines.append("`CommanderMod.init()` sets `multi = commanded.size() > 1`; with `[2]` it is false, so it creates no child `CommanderMod`, logs no `multi-team controller active`, and registers only the single commander for `cfg.targetTeam` (2). "
                 f"Source contains `boolean multi = commanded.size() > 1;`: `{'boolean multi = commanded.size() > 1;' in mod_src}`.")
    lines.append("`CommanderMod.ensureConfigured()` calls `api.getAi().configurePlayer(new AiPlayerConfig(cfg.targetTeam, ...))` only for `cfg.targetTeam`; it never calls `configurePlayer` for team 1. "
                 f"Source contains only one `configurePlayer(new AiPlayerConfig(` call: `{mod_src.count('configurePlayer(new AiPlayerConfig(') == 1}`.")
    lines.append("`AiControlScope` is built from `Collections.singletonList(cfg.targetTeam)`; with `targetTeam=2` it contains only team 2, so team 1 is left on stock `aiDifficulty=3` (Impossible) AI with no mod controller.")
    lines.append("No extra headless match was run for the targetTeam=2 flip; the sanity pairs used targetTeam=1 on `[p2]Big Island (2p).tmx`, where teams C-H have no starting units.")
    return lines


def rate_cell(count, total):
    if not total:
        return f"{count}/{total} (n/a)"
    return f"{count}/{total} ({100.0 * count / total:.1f}%)"


def compact_snapshot(snap, label):
    if not snap:
        return "n/a"
    return (f"{label} tick {snap['tick']}: credits={snap['ownCredits']} "
            f"units={snap['ownUnits']} (combatish={snap['ownCombatish']}) "
            f"power={snap['ownPower']}")


def benchmark_persistence_cell(run):
    if run["observeOnly"]:
        return "N/A (observeOnly)"
    t = run["persistenceTotals"]
    if not t[30]["evaluated"] and not t[120]["evaluated"]:
        return "N/A (no accepted non-HOLD submissions)"
    parts = []
    for lag in (30, 120):
        it = t[lag]
        parts.append(
            f"+{lag}: move={it['movingCloser']}/{it['movingCloserDen']} "
            f"({pct(it['movingCloser'], it['movingCloserDen'])})"
            f" keep={it['retainingTargetId']}/{it['retainingTargetIdDen']} "
            f"({pct(it['retainingTargetId'], it['retainingTargetIdDen'])})"
            f" dead={it['dead']} missing={it['missing']}")
    return "; ".join(parts)


def read_pref_ai_difficulty(name):
    path = AB_RUNS / name / "preferences.toml"
    if not path.exists():
        return None
    m = re.search(r'(?m)^aiDifficulty\s*=\s*"([^"]*)"', path.read_text(encoding="utf-8", errors="replace"))
    return m.group(1) if m else None


def outcome_counts(runs):
    wins = sum(1 for r in runs if r["commanderTeamWon"] is True)
    losses = sum(1 for r in runs if r["commanderTeamWon"] is False)
    unknown = len(runs) - wins - losses
    return wins, losses, unknown


def build_benchmark_report(results, ticks, cases, seeds, report_path, json_path):
    valid = [r for r in results if not r.get("commanderHadNoStartingUnits")]
    no_start = [r for r in results if r.get("commanderHadNoStartingUnits")]
    run_seeds = sorted({r["seed"] for r in results})
    run_cases = []
    case_seed_sets = {}
    for r in results:
        key = (r["map"], r["targetTeam"])
        if key not in case_seed_sets:
            run_cases.append(key)
            case_seed_sets[key] = set()
        case_seed_sets[key].add(r["seed"])
    uniform_seeds = bool(run_seeds) and all(s == set(run_seeds) for s in case_seed_sets.values())
    maps_in_report = sorted({r["map"] for r in results})
    spectator_only = len(maps_in_report) == 1 and "King of the Middle" in maps_in_report[0]
    out = []
    out.append("# RW Commander A/B Benchmark Report")
    out.append("")
    out.append(f"- Date: {datetime.now().isoformat(timespec='seconds')}")
    out.append(f"- Repo: `{ROOT}`")
    out.append("- AI difficulty: `aiDifficulty=3` (Impossible)")
    out.append(f"- Tick limit: `{ticks}`; tick interval: `{DEFAULT_TICK_INTERVAL}`")
    out.append(f"- Mod seeds: `{', '.join(str(s) for s in run_seeds)}`")
    out.append("- Maps included: " + ", ".join(f"`{m}`" for m in maps_in_report))
    if spectator_only:
        out.append("- Scope: spectator map only; all `[p2]` runs are excluded as evidence (Team A is the engine `Player` slot there).")
    if uniform_seeds:
        out.append(f"- Matrix: {len(run_cases)} map/orientation case(s) x 2 arms x {len(run_seeds)} seed(s) = {len(results)} match(es)")
    else:
        out.append(f"- Matrix: {len(results)} match(es) across {len(run_cases)} map/orientation case(s); seeds are unevenly applied (see per-map table).")
    if spectator_only:
        out.append("- Orientation note: on this spectator map, starting units exist on team 1 (Team B) and team 2 (Team C); both are `AI - Impossible`.")
    else:
        out.append("- Orientation note: on the two `[p2]` maps, starting units exist on team 0 (Team A) and team 1 (Team B); `targetTeam=2` is Team C and has no starting units there. The `targetTeam=0` cases are therefore the true opposite-side orientation for those two maps. On the spectator map, starting units exist on team 1 (Team B) and team 2 (Team C).")
    jar_path = ROOT / "dist" / "rw-commander.jar"
    if jar_path.exists():
        jar_bytes = jar_path.read_bytes()
        out.append(f"- Artifact: `{jar_path}` size `{len(jar_bytes)}` bytes, SHA-256 `{hashlib.sha256(jar_bytes).hexdigest()}`")
        out.append(f"- Artifact modified: `{datetime.fromtimestamp(jar_path.stat().st_mtime).astimezone().isoformat(timespec='seconds')}`")
    out.append("- Determinism note: only the mod RNG seed is fixed; RWX's own global seed is uncontrolled and differs per match (recorded in the JSON/logs). All results are descriptive, not causal.")
    out.append("- Persistence is a proxy over position/currentTargetId (the API exposes no fuller command state); N/A for observeOnly.")
    out.append("")
    out.append("## Per-match table")
    out.append("")
    out.append("| Run | Map | targetTeam | Commander team | observeOnly | Winner | Commander outcome | Ticks (duration) | Economy/army @18000 | Economy/army @36000 or match end | L2 hold | L1_HOLD | Failed orders / errors | Sweeper fires/skips | Persistence |")
    out.append("|---|---|---:|---|---:|---|---|---|---|---|---|---|---|---|---|")
    for r in results:
        duration = f"{r['durationTicks']} ({r['durationTicks'] / 60.0:.1f}s game; {r['elapsed_sec']}s wall)"
        sweeps = f"{r['reportMeta'].get('idle_sweeper_fires')}/{r['reportMeta'].get('idle_sweeper_lease_skipped')}"
        out.append(
            f"| {r['name']} | {r['map']} | {r['targetTeam']} | {team_desc(r['commanderTeam'])} | "
            f"{str(r['observeOnly']).lower()} | {winner_cell(r)} | {outcome_word(r)} | {duration} | "
            f"{compact_snapshot(r['snapshots'].get('18000'), '@18000')} | "
            f"{compact_snapshot(r['snapshots'].get('36000'), '@36000/end')} | "
            f"{rate_cell(r['l2HoldCount'], r['decisions'])} | "
            f"{rate_cell(r['l1HoldCount'], r['decisions'])} | "
            f"{r['failedOrders']}/{r['reportMeta'].get('error_count')} | {sweeps} | "
            f"{benchmark_persistence_cell(r)} |")
    out.append("")
    out.append("## Orientation verification")
    out.append("")
    out.append("Engine team letters are 0-based: `teamId=0` = Team A, `teamId=1` = Team B, `teamId=2` = Team C. `commanderTeam` below is derived directly from `team_letter(targetTeam)` and checked against the engine log's `[RWCommander] team N kept on built-in AI` line.")
    out.append("")
    out.append("| targetTeam | Map | Commander team | Commander AI name (log) | Had starting units | Mod-controlled teams (log) | Journal team ids | Stock opponent teams | Preferences aiDifficulty | team 1 stock check |")
    out.append("|---:|---|---:|---|---:|---|---|---|---|---|")
    for map_name, target_team in cases:
        rs = [r for r in results if r["map"] == map_name and r["targetTeam"] == target_team]
        if not rs:
            continue
        mod_teams = sorted({x for r in rs for x in r["modControlTeams"]})
        journal_teams = sorted({x for r in rs for x in r["journalTeamIds"]})
        difficulties = sorted({str(read_pref_ai_difficulty(r["name"])) for r in rs})
        ai_names = sorted({r.get("aiPlayerName", "unknown") for r in rs})
        if target_team == 2:
            team1_stock = "PASS" if (1 not in mod_teams and 1 not in journal_teams and difficulties == ["3"]) else "FAIL"
        else:
            team1_stock = "n/a (targetTeam != 2)"
        out.append(
            f"| {target_team} | {map_name} | {team_desc(team_letter(target_team))} | "
            f"{', '.join(ai_names)} | "
            f"{str(not all(r.get('commanderHadNoStartingUnits') for r in rs)).lower()} | "
            f"{mod_teams} | {journal_teams} | "
            f"{', '.join(sorted({t for r in rs for t in r.get('opponentTeams', [])})) or 'none'} | "
            f"{difficulties} | {team1_stock} |")
    out.append("")
    all_ai_names = sorted({r.get("aiPlayerName", "unknown") for r in results})
    if "Player" in all_ai_names:
        out.append("- Side/slot bias: team 0 is named `Player` in the engine log, while teams 1 and 2 are named `AI - Impossible`. On the `[p2]` maps only teams 0 and 1 have starting units: `targetTeam=1` (Team B) faces the `Player` slot (not mod-controlled; in observeOnly it stays at 1 unit and loses), while `targetTeam=0` puts the commander on that `Player` slot. Only the spectator map compares two `AI - Impossible` teams, so `[p2]` targetTeam=1 wins are ceiling-prone and are not a symmetric orientation.")
        out.append("")
    for target_team in sorted({t for _, t in cases}):
        rs = [r for r in results if r["targetTeam"] == target_team]
        if not rs:
            continue
        out.append(f"- Runtime log evidence for `targetTeam={target_team}` (first run `{rs[0]['name']}`):")
        for line in rs[0]["teamAiLines"][:2]:
            out.append(f"  - `{line}`")
    out.append("")
    out.append("`TargetTeam2ScopeProbe` evidence:")
    probe_path = HERE / "phase1_target2_scope_probe.txt"
    if probe_path.exists():
        for line in probe_path.read_text(encoding="utf-8", errors="replace").splitlines():
            if line.strip():
                out.append(f"- `{line.strip()}`")
    else:
        out.append("- Probe output file not found.")
    out.append("")
    out.append("## Summary: win rate by arm")
    out.append("")
    out.append("| Arm | Valid matches | WON | LOST | UNKNOWN | Win rate (W/(W+L)) | Win share (W/valid) | N/A (no starting units) |")
    out.append("|---|---:|---:|---:|---:|---:|---:|---:|")
    for observe in (True, False):
        rs = [r for r in valid if r["observeOnly"] == observe]
        wins, losses, unknown = outcome_counts(rs)
        na = sum(1 for r in no_start if r["observeOnly"] == observe)
        win_rate = (f"{wins}/{wins + losses} ({100.0 * wins / (wins + losses):.1f}%)"
                     if (wins + losses) else "n/a")
        win_share = f"{wins}/{len(rs)} ({100.0 * wins / len(rs):.1f}%)" if rs else "n/a"
        out.append(f"| observeOnly={str(observe).lower()} | {len(rs)} | {wins} | {losses} | {unknown} | {win_rate} | {win_share} | {na} |")
    out.append("")
    out.append("`Win rate` excludes UNKNOWN from the denominator; `Win share` counts UNKNOWN as not a win. UNKNOWN is never counted as a win.")
    out.append("")
    out.append("## Summary: win rate by map and orientation")
    out.append("")
    out.append("| Map | targetTeam | Commander team | Stock opponent team(s) | Seeds | Observe W/L/U | Active W/L/U | Observe win rate | Active win rate |")
    out.append("|---|---:|---|---|---|---|---|---|---|")
    for map_name, target_team in cases:
        rs = [r for r in results if r["map"] == map_name and r["targetTeam"] == target_team]
        if not rs:
            continue
        obs = [r for r in rs if r["observeOnly"]]
        act = [r for r in rs if not r["observeOnly"]]
        obs_valid_map = [r for r in obs if not r.get("commanderHadNoStartingUnits")]
        act_valid_map = [r for r in act if not r.get("commanderHadNoStartingUnits")]
        ow, ol, ou = outcome_counts(obs_valid_map)
        aw, al, au = outcome_counts(act_valid_map)
        obs_na = len(obs) - len(obs_valid_map)
        act_na = len(act) - len(act_valid_map)
        obs_cell = f"{ow}/{ol}/{ou}" + (f" (+{obs_na} N/A)" if obs_na else "")
        act_cell = f"{aw}/{al}/{au}" + (f" (+{act_na} N/A)" if act_na else "")
        opponents = sorted({t for r in rs for t in r.get("opponentTeams", [])})
        seed_list = sorted({r["seed"] for r in rs})
        out.append(
            f"| {map_name} | {target_team} | {team_desc(team_letter(target_team))} | "
            f"{', '.join(opponents) or 'none'} | {', '.join(str(s) for s in seed_list)} | "
            f"{obs_cell} | {act_cell} | "
            f"{f'{ow}/{ow + ol}' if (ow + ol) else 'n/a'} | {f'{aw}/{aw + al}' if (aw + al) else 'n/a'} |")
    out.append("")
    out.append("## Aggregate by orientation")
    out.append("")
    out.append("| targetTeam | Commander team | Observe W/L/U | Observe win rate | Observe win share | Active W/L/U | Active win rate | Active win share |")
    out.append("|---:|---|---:|---|---:|---|---:|---:|")
    for target_team in sorted({t for _, t in cases}):
        rs = [r for r in results if r["targetTeam"] == target_team and not r.get("commanderHadNoStartingUnits")]
        if not rs:
            continue
        obs = [r for r in rs if r["observeOnly"]]
        act = [r for r in rs if not r["observeOnly"]]
        ow, ol, ou = outcome_counts(obs)
        aw, al, au = outcome_counts(act)
        out.append(
            f"| {target_team} | {team_desc(team_letter(target_team))} | {ow}/{ol}/{ou} | "
            f"{f'{ow}/{ow + ol}' if (ow + ol) else 'n/a'} | {f'{ow}/{len(obs)}' if obs else 'n/a'} | "
            f"{aw}/{al}/{au} | {f'{aw}/{aw + al}' if (aw + al) else 'n/a'} | "
            f"{f'{aw}/{len(act)}' if act else 'n/a'} |")
    out.append("")
    out.append("## Aggregate metrics by arm (valid matches only)")
    out.append("")
    out.append("| Arm | Valid | Avg game ticks | Avg game duration | @18000 snapshots (n) | Avg @18000 credits | Avg @18000 units | Avg @18000 combat units | Avg @18000 power | L2 hold (pooled) | L2 hold (mean %) | L1_HOLD (pooled) | L1_HOLD (mean %) | Sweeper fires | Lease skips | Lease skip share | Fires per 1000 ticks | Failed orders/errors |")
    out.append("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
    for observe in (True, False):
        rs = [r for r in valid if r["observeOnly"] == observe]
        if not rs:
            out.append(f"| observeOnly={str(observe).lower()} | 0 | n/a | n/a | 0 | n/a | n/a | n/a | n/a | n/a | n/a | n/a | n/a | 0 | 0 | n/a | n/a | 0/0 |")
            continue
        avg_ticks = sum(r["durationTicks"] for r in rs) / len(rs)
        avg_secs = avg_ticks / 60.0
        snaps18 = [r["snapshots"].get("18000") for r in rs]
        snaps18 = [s for s in snaps18 if s and s.get("tick", 0) >= 17000]
        avg_credits = (sum(s["ownCredits"] for s in snaps18) / len(snaps18)) if snaps18 else None
        avg_units = (sum(s["ownUnits"] for s in snaps18) / len(snaps18)) if snaps18 else None
        avg_combat = (sum(s["ownCombatish"] for s in snaps18) / len(snaps18)) if snaps18 else None
        avg_power = (sum(s["ownPower"] for s in snaps18) / len(snaps18)) if snaps18 else None
        def fmt_num(value, digits=1):
            return "n/a" if value is None else f"{value:.{digits}f}"
        fires = sum(r["reportMeta"].get("idle_sweeper_fires") or 0 for r in rs)
        skips = sum(r["reportMeta"].get("idle_sweeper_lease_skipped") or 0 for r in rs)
        skip_share = f"{100.0 * skips / (fires + skips):.1f}%" if (fires + skips) else "n/a"
        ticks_sum = sum(r["durationTicks"] for r in rs)
        fires_per_1000 = f"{1000.0 * fires / ticks_sum:.2f}" if ticks_sum else "n/a"
        avg_l1 = sum(r["l1HoldPct"] for r in rs) / len(rs)
        avg_l2 = sum(r["l2HoldPct"] for r in rs) / len(rs)
        decisions = sum(r["decisions"] for r in rs)
        pooled_l2 = f"{100.0 * sum(r['l2HoldCount'] for r in rs) / decisions:.1f}%" if decisions else "n/a"
        pooled_l1 = f"{100.0 * sum(r['l1HoldCount'] for r in rs) / decisions:.1f}%" if decisions else "n/a"
        failed = sum(r["failedOrders"] for r in rs)
        errors = sum(r["reportMeta"].get("error_count") or 0 for r in rs)
        out.append(
            f"| observeOnly={str(observe).lower()} | {len(rs)} | {avg_ticks:.1f} | {avg_secs:.1f}s | "
            f"{len(snaps18)} | {fmt_num(avg_credits)} | {fmt_num(avg_units)} | "
            f"{fmt_num(avg_combat)} | {fmt_num(avg_power)} | "
            f"{pooled_l2} | {avg_l2:.1f}% | {pooled_l1} | {avg_l1:.1f}% | "
            f"{fires} | {skips} | {skip_share} | {fires_per_1000} | {failed}/{errors} |")
    out.append("")
    out.append("`@18000` aggregates include only matches whose last decision at/before tick 18000 was at tick >= 17000; earlier-ending matches use their final snapshot in the per-match table.")
    out.append("")
    out.append("## Distinguishability")
    out.append("")
    obs_valid = [r for r in valid if r["observeOnly"]]
    act_valid = [r for r in valid if not r["observeOnly"]]
    ow, ol, ou = outcome_counts(obs_valid)
    aw, al, au = outcome_counts(act_valid)
    if (ow + ol) and (aw + al):
        delta_pp = 100.0 * (aw / (aw + al) - ow / (ow + ol))
        out.append(f"- Win-rate difference (active - observe): {delta_pp:+.1f} percentage points ({aw}/{aw + al} vs {ow}/{ow + ol}); descriptive only, engine global seed is uncontrolled.")
        if obs_valid and act_valid:
            share_delta_pp = 100.0 * (aw / len(act_valid) - ow / len(obs_valid))
            out.append(f"- Win-share difference with UNKNOWN treated as not-win (active - observe): {share_delta_pp:+.1f} percentage points ({aw}/{len(act_valid)} vs {ow}/{len(obs_valid)}); descriptive only, engine global seed is uncontrolled.")
    if (ow, ol) != (aw, al):
        out.append(f"- Arm win/loss counts differ: observeOnly=true {ow}W/{ol}L ({ou} unknown), observeOnly=false {aw}W/{al}L ({au} unknown). Descriptive only; engine global seed is uncontrolled.")
    elif ou == au:
        out.append(f"- No arm distinguishable on win/loss counts: observeOnly=true {ow}W/{ol}L, observeOnly=false {aw}W/{al}L ({ou} unknown each).")
    else:
        out.append(f"- No arm distinguishable on win/loss counts: observeOnly=true {ow}W/{ol}L ({ou} unknown), observeOnly=false {aw}W/{al}L ({au} unknown).")
    if not valid:
        out.append("- No valid commander matches (all cases had no starting units on the commander team).")
    else:
        wins_all = sum(1 for r in valid if r["commanderTeamWon"] is True)
        losses_all = sum(1 for r in valid if r["commanderTeamWon"] is False)
        if losses_all == 0 and wins_all == len(valid):
            out.append(f"- Ceiling effect: all {len(valid)} valid matches ended with the commander team winning (both arms).")
        elif wins_all == 0 and losses_all == len(valid):
            out.append(f"- Floor effect: all {len(valid)} valid matches ended with the commander team losing (both arms).")
        else:
            out.append(f"- Mixed outcomes across valid matches: commander team {wins_all}W/{losses_all}L.")
    if no_start:
        out.append(f"- {len(no_start)} match(es) were N/A because the requested commander team had no starting units: " + ", ".join(f"`{r['name']}`" for r in no_start) + ".")
    max_seeds = max((len(s) for s in case_seed_sets.values()), default=0)
    out.append(f"- Sample size: {len(results)} matches total; at most {max_seeds} mod seed(s) per map/orientation; each match has a different uncontrolled RWX global seed, so arm differences are descriptive only.")
    out.append("")
    out.append("## L1_HOLD and sweeper cadence")
    out.append("")
    out.append("| Arm | Valid matches | Decisions | L1_HOLD total | Mean L1_HOLD % | Sweeper fires | Sweeper lease skips | Skip share | Fires per 1000 ticks |")
    out.append("|---|---:|---:|---:|---:|---:|---:|---:|---:|")
    for observe in (True, False):
        rs = [r for r in valid if r["observeOnly"] == observe]
        decisions = sum(r["decisions"] for r in rs)
        holds = sum(r["l1HoldCount"] for r in rs)
        mean_pct = (sum(r["l1HoldPct"] for r in rs) / len(rs)) if rs else 0.0
        fires = sum(r["reportMeta"].get("idle_sweeper_fires") or 0 for r in rs)
        skips = sum(r["reportMeta"].get("idle_sweeper_lease_skipped") or 0 for r in rs)
        ticks_sum = sum(r["durationTicks"] for r in rs)
        skip_share = f"{100.0 * skips / (fires + skips):.1f}%" if (fires + skips) else "n/a"
        per_1000 = f"{1000.0 * fires / ticks_sum:.2f}" if ticks_sum else "n/a"
        out.append(f"| observeOnly={str(observe).lower()} | {len(rs)} | {decisions} | {holds} | {mean_pct:.1f}% | {fires} | {skips} | {skip_share} | {per_1000} |")
    out.append("")
    out.append("| Map | targetTeam | Observer L1_HOLD | Active L1_HOLD | Observer sweeper fires/skips | Active sweeper fires/skips |")
    out.append("|---|---:|---|---|---|---|")
    for map_name, target_team in cases:
        rs = [r for r in results if r["map"] == map_name and r["targetTeam"] == target_team]
        obs = [r for r in rs if r["observeOnly"]]
        act = [r for r in rs if not r["observeOnly"]]
        if not rs:
            continue
        def arm_l1(arm):
            if not arm:
                return "n/a"
            return "; ".join(f"{r['l1HoldCount']}/{r['decisions']} ({r['l1HoldPct']}%)" for r in arm)
        def arm_sw(arm):
            if not arm:
                return "n/a"
            return "; ".join(f"{r['reportMeta'].get('idle_sweeper_fires')}/{r['reportMeta'].get('idle_sweeper_lease_skipped')}" for r in arm)
        out.append(f"| {map_name} | {target_team} | {arm_l1(obs)} | {arm_l1(act)} | {arm_sw(obs)} | {arm_sw(act)} |")
    out.append("")
    if any(not r["observeOnly"] for r in results):
        out.append("## Persistence by option (proxy, active arm only)")
        out.append("")
        out.append("The API exposes only unit position and `currentTargetId`; these are proxies, not full command state.")
        out.append("")
        out.append("| Run | Option | +30 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId | +120 evaluated: moveCloser / atTarget / nonPositional / dead / missing / retainingTargetId |")
        out.append("|---|---|---|---|")

        def persist_opt_cell(opt_items, lag):
            it = (opt_items or {}).get(lag)
            if not it:
                return "n/a"
            return (f"evaluated={it['evaluated']}; move={it['movingCloser']}/{it['movingCloserDen']} ({it['movingCloserPct']}); "
                    f"atTarget={it['atTarget']}; nonPositional={it['nonPositional']}; "
                    f"dead={it['dead']}; missing={it['missing']}; "
                    f"retain={it['retainingTargetId']}/{it['retainingTargetIdDen']} ({it['retainingTargetIdPct']})")

        for r in results:
            if r["observeOnly"]:
                continue
            per_opt = r.get("persistence") or {}
            if not per_opt:
                out.append(f"| {r['name']} | n/a | N/A (no accepted non-HOLD submissions) | N/A |")
                continue
            for opt in sorted(per_opt):
                out.append(f"| {r['name']} | {opt} | {persist_opt_cell(per_opt.get(opt), 30)} | {persist_opt_cell(per_opt.get(opt), 120)} |")
        out.append("")
    out.append("## Exact run count")
    out.append("")
    out.append(f"- Total benchmark matches in this report: **{len(results)}**.")
    out.append("- Per-case mod seeds: " + "; ".join(
        f"{m} targetTeam={t}: {', '.join(str(s) for s in sorted(case_seed_sets[(m, t)]))}"
        for m, t in run_cases) + ".")
    out.append("- Cases included: " + "; ".join(f"{m} targetTeam={t}" for m, t in run_cases) + ".")
    out.append("")
    report_path.write_text("\n".join(out) + "\n", encoding="utf-8")
    serializable = [{k: v for k, v in r.items() if k not in ("journalEntries", "logText", "reportText")}
                    for r in results]
    json_path.write_text(json.dumps({
        "date": datetime.now().isoformat(timespec="seconds"),
        "ticks": ticks,
        "seeds": run_seeds,
        "mapScope": "spectator-only" if spectator_only else "mixed",
        "cases": [{"map": m, "targetTeam": t} for m, t in cases],
        "runCount": len(results),
        "results": serializable,
    }, indent=2, default=str), encoding="utf-8")
    return out


def main():
    global DEFAULT_SEED
    ap = argparse.ArgumentParser()
    ap.add_argument("--ticks", type=int, default=DEFAULT_TICKS)
    ap.add_argument("--map", default=DEFAULT_MAP)
    ap.add_argument("--seed", type=int, default=DEFAULT_SEED,
                    help="single mod RNG seed (used when --seeds is omitted)")
    ap.add_argument("--seeds", default="",
                    help="comma-separated mod RNG seeds, e.g. 20261228,20261229,20261230")
    ap.add_argument("--observe-team", type=int, default=1)
    ap.add_argument("--active-team", type=int, default=1)
    ap.add_argument("--smoke-only", action="store_true")
    ap.add_argument("--ab-only", action="store_true")
    ap.add_argument("--reuse", action="store_true",
                    help="Rebuild report from existing ab-runs artifacts without launching matches")
    ap.add_argument("--skip-missing", action="store_true",
                    help="With --benchmark --reuse, skip missing run artifacts instead of failing")
    ap.add_argument("--report", default=str(ROOT / "PHASE1_AB_REPORT.md"))
    ap.add_argument("--benchmark", action="store_true",
                    help="run the multi-map/multi-orientation Phase 2 benchmark matrix")
    ap.add_argument("--cases", default=DEFAULT_BENCHMARK_CASES,
                    help="semicolon-separated benchmark cases: map@targetTeam;...")
    ap.add_argument("--benchmark-report", default=str(DEFAULT_BENCHMARK_REPORT))
    ap.add_argument("--benchmark-json", default=str(DEFAULT_BENCHMARK_JSON))
    args = ap.parse_args()

    seeds = [int(x.strip()) for x in args.seeds.split(",") if x.strip()] or [args.seed]
    first_seed = seeds[0]
    DEFAULT_SEED = first_seed
    AB_RUNS.mkdir(parents=True, exist_ok=True)
    reg.RUNS = AB_RUNS

    results = []
    if args.benchmark:
        cases = parse_benchmark_cases(args.cases)
        if args.reuse:
            for seed in seeds:
                for map_name, target_team in cases:
                    for observe in (True, False):
                        name = benchmark_run_name(map_name, target_team, observe, seed)
                        try:
                            res = load_existing(name, observe, target_team, map_name,
                                                 seed, DEFAULT_TICK_INTERVAL)
                        except SystemExit:
                            if args.skip_missing:
                                continue
                            raise
                        results.append(analyze(res, args.ticks, target_team, observe,
                                                map_name, seed))
        else:
            reg.ensure_assets()
            for p in (MOD_JAR, DESKTOP_JAR, ASSETS):
                if not p.exists():
                    raise SystemExit(f"missing required path: {p}")
            for seed in seeds:
                for map_name, target_team in cases:
                    for observe in (True, False):
                        name = benchmark_run_name(map_name, target_team, observe, seed)
                        res = run_one(name, args.ticks, observe, target_team, map_name,
                                       seed, DEFAULT_TICK_INTERVAL)
                        write_run_meta(name, res)
                        results.append(analyze(res, args.ticks, target_team, observe,
                                                map_name, seed))
        report_path = Path(args.benchmark_report)
        json_path = Path(args.benchmark_json)
        build_benchmark_report(results, args.ticks, cases, seeds, report_path, json_path)
        print("\n== BENCHMARK SUMMARY ==")
        for r in results:
            print(f"{r['name']}: targetTeam={r['targetTeam']} commanderTeam={team_desc(r['commanderTeam'])} "
                  f"observeOnly={r['observeOnly']} winner={winner_cell(r)} outcome={outcome_word(r)} "
                  f"globalSeed={r['globalSeed']} ticks={r['durationTicks']} decisions={r['decisions']} "
                  f"L2hold={r['l2HoldCount']}/{r['decisions']} L1hold={r['l1HoldCount']}/{r['decisions']} "
                  f"failedOrders={r['failedOrders']} errors={r['reportMeta'].get('error_count')} "
                  f"sweepers={r['reportMeta'].get('idle_sweeper_fires')}/{r['reportMeta'].get('idle_sweeper_lease_skipped')}")
        print(f"Report: {report_path}")
        print(f"JSON: {json_path}")
        print(f"RUN_COUNT={len(results)}")
        return

    if args.reuse:
        if not args.ab_only:
            for suffix in ("a", "b"):
                name = f"smoke-{suffix}-s{first_seed}"
                res = load_existing(name, False, args.observe_team, args.map,
                                     first_seed, DEFAULT_TICK_INTERVAL)
                results.append(analyze(res, args.ticks, args.observe_team, False,
                                        args.map, first_seed))
        if not args.smoke_only:
            for seed in seeds:
                for prefix, observe, team in (
                        ("observe", True, args.observe_team),
                        ("active", False, args.active_team)):
                    name = f"{prefix}-s{seed}"
                    res = load_existing(name, observe, team, args.map,
                                         seed, DEFAULT_TICK_INTERVAL)
                    results.append(analyze(res, args.ticks, team, observe,
                                            args.map, seed))
    else:
        reg.ensure_assets()
        for p in (MOD_JAR, DESKTOP_JAR, ASSETS):
            if not p.exists():
                raise SystemExit(f"missing required path: {p}")
        if not args.ab_only:
            for suffix in ("a", "b"):
                name = f"smoke-{suffix}-s{first_seed}"
                res = run_one(name, args.ticks, False, args.observe_team, args.map,
                               first_seed, DEFAULT_TICK_INTERVAL)
                results.append(analyze(res, args.ticks, args.observe_team, False,
                                        args.map, first_seed))
        if not args.smoke_only:
            for seed in seeds:
                for prefix, observe, team in (
                        ("observe", True, args.observe_team),
                        ("active", False, args.active_team)):
                    name = f"{prefix}-s{seed}"
                    res = run_one(name, args.ticks, observe, team, args.map,
                                   seed, DEFAULT_TICK_INTERVAL)
                    results.append(analyze(res, args.ticks, team, observe,
                                            args.map, seed))

    smoke = [r for r in results if r["name"].startswith("smoke-")]
    mismatches = run_determinism(smoke) if len(smoke) == 2 else []
    report_path = Path(args.report)
    build_report(results, args.ticks, args.map, seeds, mismatches, report_path,
                  orientation=orientation_evidence())

    print("\n== SUMMARY ==")
    for r in results:
        print(f"{r['name']}: rc={r['rc']} commanderTeam={team_desc(r['commanderTeam'])} "
              f"winner={winner_cell(r)} outcome={outcome_word(r)} result={r['result']} "
              f"globalSeed={r['globalSeed']} ticks={r['durationTicks']} "
              f"decisions={r['decisions']} L2hold={r['l2HoldCount']}/{r['decisions']} "
              f"({r['l2HoldPct']}%) L1hold={r['l1HoldCount']}/{r['decisions']} "
              f"({r['l1HoldPct']}%) failedOrders={r['failedOrders']} "
              f"vetoes={r['vetoes']} sweepers(fires/skip)={r['reportMeta'].get('idle_sweeper_fires')}/"
              f"{r['reportMeta'].get('idle_sweeper_lease_skipped')}")
        print(f"   persistence: {persistence_cell(r['persistenceTotals'])}")
    if len(smoke) == 2:
        print(f"Determinism mismatches: {len(mismatches)}")
        for m in mismatches:
            print(f"  - {m['field']}: {smoke[0]['name']}={m['a']} "
                  f"{smoke[1]['name']}={m['b']}")
    print(f"Report: {report_path}")
    print("AB_JSON=" + json.dumps({
        "report": str(report_path),
        "runs": [{k: v for k, v in r.items()
                   if k not in ("journalEntries", "logText", "reportText")}
                  for r in results],
        "determinismMismatches": mismatches,
    }, default=str))


if __name__ == "__main__":
    main()
