#!/usr/bin/env python3
"""Compare the historical 0.1.0 baseline with the Phase 3.6 baseline."""
from __future__ import annotations

import json
import math
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
CURRENT_BATCHES = [
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json",
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json",
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json",
]
BASELINE_010 = ROOT / "PHASE36_0_1_0_BASELINE_RESULTS.json"
OUT_JSON = ROOT / "PHASE36_0_1_0_BASELINE_ANALYSIS.json"


def wilson(w: int, n: int, z: float = 1.959963984540054):
    if n == 0:
        return [0.0, 0.0]
    p = w / n
    den = 1 + z * z / n
    c = (p + z * z / (2 * n)) / den
    h = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / den
    return [max(0.0, c - h), min(1.0, c + h)]


def summarize(results):
    results = [r for r in results if not r.get("observeOnly", False)]
    counts = Counter()
    for r in results:
        if r.get("result") == "commander-team win":
            counts["win"] += 1
        elif r.get("result") == "commander-team loss":
            counts["loss"] += 1
        else:
            counts["unknown"] += 1
    n = len(results)
    decisions = sum(int(r.get("decisions") or 0) for r in results)
    l1_hold = sum(int(r.get("l1HoldCount") or 0) for r in results)
    l2_hold = sum(int(r.get("l2HoldCount") or 0) for r in results)
    duration_ticks = sum(int(r.get("durationTicks") or 0) for r in results)
    failed_orders = sum(int(r.get("failedOrders") or 0) for r in results)
    errors = sum(int((r.get("reportMeta") or {}).get("error_count") or 0) for r in results)
    wins, losses, unknowns = counts["win"], counts["loss"], counts["unknown"]
    decided = wins + losses
    return {
        "matches": n,
        "win": wins,
        "loss": losses,
        "unknown": unknowns,
        "decided": decided,
        "decidedPct": 100.0 * wins / decided if decided else None,
        "decidedCi95": [100.0 * x for x in wilson(wins, decided)],
        "winSharePct": 100.0 * wins / n if n else None,
        "winShareCi95": [100.0 * x for x in wilson(wins, n)],
        "decisions": decisions,
        "l1HoldCount": l1_hold,
        "l1HoldPct": 100.0 * l1_hold / decisions if decisions else None,
        "l2HoldCount": l2_hold,
        "l2HoldPct": 100.0 * l2_hold / decisions if decisions else None,
        "meanDurationTicks": duration_ticks / n if n else None,
        "failedOrders": failed_orders,
        "errors": errors,
        "byTargetTeam": {
            str(team): {
                "win": sum(1 for r in results if r.get("targetTeam") == team and r.get("result") == "commander-team win"),
                "loss": sum(1 for r in results if r.get("targetTeam") == team and r.get("result") == "commander-team loss"),
                "unknown": sum(1 for r in results if r.get("targetTeam") == team and r.get("result") not in ("commander-team win", "commander-team loss")),
            }
            for team in (1, 2)
        },
    }


def main():
    current_results = []
    for path in CURRENT_BATCHES:
        with open(path, encoding="utf-8") as fh:
            current_results.extend(json.load(fh)["results"])
    with open(BASELINE_010, encoding="utf-8") as fh:
        old_payload = json.load(fh)
    old_results = old_payload["results"]

    current = summarize(current_results)
    old = summarize(old_results)

    from scipy.stats import fisher_exact, mannwhitneyu

    # Fisher exact: win vs non-win across the full 100-match arm.
    table_winshare = [
        [old["win"], old["matches"] - old["win"]],
        [current["win"], current["matches"] - current["win"]],
    ]
    _, p_winshare = fisher_exact(table_winshare)
    # Fisher exact: win vs loss among decided matches.
    table_decided = [
        [old["win"], old["loss"]],
        [current["win"], current["loss"]],
    ]
    _, p_decided = fisher_exact(table_decided)
    old_durations = [int(r.get("durationTicks") or 0) for r in old_results]
    current_durations = [int(r.get("durationTicks") or 0) for r in current_results]
    _, p_duration = mannwhitneyu(old_durations, current_durations, alternative="two-sided")

    out = {
        "baseline_0_1_0": {
            "jarPath": old_payload["jarPath"],
            "jarSha256": old_payload["jarSha256"],
            "sourcePlaytestJar": old_payload.get("sourcePlaytestJar"),
            "ticks": old_payload["ticks"],
            "interval": old_payload["interval"],
            "seeds": old_payload["seeds"],
            "map": old_payload["map"],
            **old,
        },
        "phase36_current": {
            "jarPath": str(ROOT / "dist/rw-commander.jar"),
            "jarSha256": "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8",
            "ticks": 36000,
            "interval": 480,
            "seeds": list(range(20270001, 20270051)),
            "map": "[p3]King of the Middle_spectator_1v1 (2AI).tmx",
            **current,
        },
        "comparison_0_1_0_vs_phase36": {
            "decidedWinRateDeltaPp": old["decidedPct"] - current["decidedPct"],
            "winShareDeltaPp": old["winSharePct"] - current["winSharePct"],
            "fisherPWinShare": p_winshare,
            "fisherPDecided": p_decided,
            "l1HoldDeltaPp": old["l1HoldPct"] - current["l1HoldPct"],
            "l2HoldDeltaPp": old["l2HoldPct"] - current["l2HoldPct"],
            "meanDurationDeltaTicks": old["meanDurationTicks"] - current["meanDurationTicks"],
            "mannWhitneyPDuration": p_duration,
        },
    }
    OUT_JSON.write_text(json.dumps(out, indent=2), encoding="utf-8")
    print(json.dumps(out, indent=2))


if __name__ == "__main__":
    main()
