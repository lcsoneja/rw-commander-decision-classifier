#!/usr/bin/env python3
"""Controlled Phase 3.5 ablation driver (spectator map only).

Runs the full active arm (both target-team orientations, fixed seed list) with optional
JVM system-property flags passed to the mod, then stores compact per-match and aggregate
metrics. Production code and the production jar are not modified.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sys
import time
from collections import Counter
from datetime import datetime
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import run_ab  # noqa: E402
import run_regression as reg  # noqa: E402

ROOT = reg.ROOT
SPECTATOR_MAP = "[p3]King of the Middle_spectator_1v1 (2AI).tmx"
DEFAULT_SEEDS = [20261228, 20261229, 20261230, 20261231, 20261232, 20261233]
DEFAULT_TICKS = 36000
DEFAULT_TEAMS = [1, 2]


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def parse_props(items):
    props = {}
    for item in items or []:
        if "=" not in item:
            raise SystemExit(f"invalid --prop (expected key=value): {item}")
        k, v = item.split("=", 1)
        props[k.strip()] = v.strip()
    return props


def aggregate(results):
    out = {}
    for key, fn in (
        ("matches", lambda r: 1),
        ("wins", lambda r: 1 if r["commanderTeamWon"] is True else 0),
        ("losses", lambda r: 1 if r["commanderTeamWon"] is False else 0),
        ("unknown", lambda r: 1 if r["commanderTeamWon"] is None else 0),
        ("decisions", lambda r: r["decisions"]),
        ("l1HoldCount", lambda r: r["l1HoldCount"]),
        ("l2HoldCount", lambda r: r["l2HoldCount"]),
        ("durationTicks", lambda r: r["durationTicks"]),
        ("failedOrders", lambda r: r["failedOrders"]),
        ("errors", lambda r: r["reportMeta"].get("error_count") or 0),
        ("acceptedOrders", lambda r: r["acceptedOrders"]),
    ):
        out[key] = sum(fn(r) for r in results)
    out["winRateDecided"] = round(out["wins"] / max(1, out["wins"] + out["losses"]), 4)
    out["winShare"] = round(out["wins"] / max(1, out["matches"]), 4)
    out["l1HoldPct"] = round(100.0 * out["l1HoldCount"] / max(1, out["decisions"]), 2)
    out["l2HoldPct"] = round(100.0 * out["l2HoldCount"] / max(1, out["decisions"]), 2)
    out["avgTicks"] = round(out["durationTicks"] / max(1, out["matches"]), 1)
    by_team = {}
    for t in sorted({r["targetTeam"] for r in results}):
        rs = [r for r in results if r["targetTeam"] == t]
        a = aggregate_simple(rs)
        by_team[str(t)] = a
    out["byTargetTeam"] = by_team
    hold_reasons = Counter()
    fallback = Counter()
    vetoes_l1 = Counter()
    vetoes_l2 = Counter()
    l2_choices = Counter()
    l1_choices = Counter()
    order_results = Counter()
    for r in results:
        for k, v in (r.get("holdReasons") or {}).items():
            hold_reasons[k] += v
        for k, v in (r.get("fallbackReasons") or {}).items():
            fallback[k] += v
        for k, v in (r.get("vetoesL1") or {}).items():
            vetoes_l1[k] += v
        for k, v in (r.get("vetoesL2") or {}).items():
            vetoes_l2[k] += v
        for k, v in (r.get("l2Choices") or {}).items():
            l2_choices[k] += v
        for k, v in (r.get("l1Choices") or {}).items():
            l1_choices[k] += v
        for k, v in (r.get("orderResults") or {}).items():
            order_results[k] += v
    out["holdReasons"] = dict(hold_reasons.most_common())
    out["fallbackReasons"] = dict(fallback.most_common())
    out["vetoesL1"] = dict(vetoes_l1.most_common())
    out["vetoesL2"] = dict(vetoes_l2.most_common())
    out["l2Choices"] = dict(l2_choices.most_common())
    out["l1Choices"] = dict(l1_choices.most_common())
    out["orderResults"] = dict(order_results.most_common())
    out["decisionsPer1000Ticks"] = round(1000.0 * out["decisions"] / max(1, out["durationTicks"]), 2)
    out["acceptedOrdersPer1000Ticks"] = round(1000.0 * out["acceptedOrders"] / max(1, out["durationTicks"]), 2)
    return out


def aggregate_simple(results):
    wins = sum(1 for r in results if r["commanderTeamWon"] is True)
    losses = sum(1 for r in results if r["commanderTeamWon"] is False)
    unknown = len(results) - wins - losses
    return {
        "matches": len(results),
        "wins": wins,
        "losses": losses,
        "unknown": unknown,
        "winRateDecided": round(wins / max(1, wins + losses), 4),
        "l1HoldCount": sum(r["l1HoldCount"] for r in results),
        "l2HoldCount": sum(r["l2HoldCount"] for r in results),
        "decisions": sum(r["decisions"] for r in results),
    }


def collect_hold_reasons(result):
    c = Counter()
    for e in result.get("entries", []) or []:
        for h in (e.get("holdReason"), (e.get("layer1") or {}).get("holdReason")):
            if h:
                c[str(h)] += 1
    return dict(c)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--name", required=True)
    ap.add_argument("--prop", action="append", default=[])
    ap.add_argument("--seeds", default=",".join(str(s) for s in DEFAULT_SEEDS))
    ap.add_argument("--teams", default=",".join(str(t) for t in DEFAULT_TEAMS))
    ap.add_argument("--ticks", type=int, default=DEFAULT_TICKS)
    ap.add_argument("--outdir", default=str(HERE / "ablation-runs"))
    args = ap.parse_args()

    seeds = [int(x) for x in args.seeds.split(",") if x.strip()]
    teams = [int(x) for x in args.teams.split(",") if x.strip()]
    extra = parse_props(args.prop)

    run_root = Path(args.outdir) / args.name
    run_root.mkdir(parents=True, exist_ok=True)
    reg.RUNS = run_root
    run_ab.AB_RUNS = run_root
    reg.make_spectator_map()

    jar = reg.MOD_JAR
    jar_hash = sha256(jar)
    prefs = run_ab.impossible_prefs()
    print(f"== ablation={args.name} jar_sha256={jar_hash} flags={extra} seeds={seeds} teams={teams}",
          flush=True)

    results = []
    for seed in seeds:
        for team in teams:
            name = f"ablation-{args.name}-t{team}-active-s{seed}"
            props = {
                "rwcommander.targetTeam": team,
                "rwcommander.observeOnly": "false",
                "rwcommander.team1.rng_seed": seed,
                "rwcommander.tickIntervalTicks": run_ab.DEFAULT_TICK_INTERVAL,
            }
            props.update(extra)
            t0 = time.time()
            print(f"== Running {name}: targetTeam={team} seed={seed} ticks={args.ticks} props={extra}",
                  flush=True)
            res = reg.run_match(name, args.ticks, props=props, map_name=SPECTATOR_MAP,
                                 prefs_text=prefs)
            analysis = run_ab.analyze(res, args.ticks, team, False, SPECTATOR_MAP, seed)
            analysis["elapsed_sec"] = round(time.time() - t0, 2)
            analysis["holdReasons"] = collect_hold_reasons(res)
            analysis["featureFlags"] = extra
            results.append(analysis)
            print(f"   rc={res['rc']} {analysis['result']} ticks={analysis['durationTicks']} "
                  f"decisions={analysis['decisions']} L1hold={analysis['l1HoldCount']} "
                  f"L2hold={analysis['l2HoldCount']} failed={analysis['failedOrders']} "
                  f"errors={analysis['reportMeta'].get('error_count')} elapsed={analysis['elapsed_sec']}s",
                  flush=True)

    out = {
        "name": args.name,
        "date": datetime.now().isoformat(timespec="seconds"),
        "jar": str(jar),
        "jarSha256": jar_hash,
        "flags": extra,
        "seeds": seeds,
        "teams": teams,
        "ticks": args.ticks,
        "map": SPECTATOR_MAP,
        "matches": len(results),
        "summary": aggregate(results),
        "results": results,
    }
    out_path = Path(args.outdir) / f"{args.name}.json"
    out_path.write_text(json.dumps(out, indent=2), encoding="utf-8")
    print(f"JSON: {out_path}", flush=True)
    print(json.dumps(out["summary"], indent=2), flush=True)


if __name__ == "__main__":
    main()
