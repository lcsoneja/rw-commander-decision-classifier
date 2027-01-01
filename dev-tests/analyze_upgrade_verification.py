#!/usr/bin/env python3
"""Recompute the upgrade-verification comparison from saved benchmark JSONs.

Arms (all 100 active matches: 50 seeds x 2 target teams, 36,000 ticks, interval 480,
map [p3]King of the Middle_spectator_1v1 (2AI).tmx, Impossible):
  - 0.1.0:         dist/rw-commander-0.1.0.jar (PHASE36_0_1_0_BASELINE_RESULTS.json)
  - phase3.5:      dev-tests/_ablation_tmp/rw-commander-phase35-d21a.jar
                    (PHASE35_HISTORICAL_RESULTS.json)
  - phase3-neutral: dist/rw-commander.jar (98fc934a...) with all 10 Phase 3.5
                    FeatureFlags false and economy quality gate neutralized
                    (PHASE3_NEUTRAL_RESULTS.json)
  - phase3.6-current: dist/rw-commander.jar (98fc934a...), shipped defaults
                    (PHASE36_ECONOMY_LARGE_BATCH{1,2,3}_RESULTS.json, active only)

Outputs UPGRADE_VERIFICATION_ANALYSIS.json next to the project root.
"""
from __future__ import annotations

import hashlib
import json
import math
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "UPGRADE_VERIFICATION_ANALYSIS.json"


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def wilson(k: int, n: int, z: float = 1.959963984540054) -> list[float]:
    if n == 0:
        return [0.0, 0.0]
    p = k / n
    den = 1 + z * z / n
    centre = (p + z * z / (2 * n)) / den
    half = z * ((p * (1 - p) / n + z * z / (4 * n * n)) ** 0.5) / den
    return [round(max(0.0, centre - half) * 100, 2), round(min(1.0, centre + half) * 100, 2)]


def load_arm(name: str, files: list[str], jar: Path, note: str) -> dict:
    rows = []
    for f in files:
        data = json.loads((ROOT / f).read_text(encoding="utf-8"))
        rows.extend(r for r in data["results"] if not r.get("observeOnly", False))
    if len(rows) != 100:
        raise SystemExit(f"{name}: expected 100 active rows, got {len(rows)}")
    wins = sum(r["result"] == "commander-team win" for r in rows)
    losses = sum(r["result"] == "commander-team loss" for r in rows)
    unknown = len(rows) - wins - losses
    failed = sum(int(r.get("failedOrders", 0) or 0) for r in rows)
    errors = sum(int((r.get("reportMeta") or {}).get("error_count", 0) or 0) for r in rows)
    by_team = {}
    for team in (1, 2):
        trows = [r for r in rows if int(r["targetTeam"]) == team]
        tw = sum(r["result"] == "commander-team win" for r in trows)
        tl = sum(r["result"] == "commander-team loss" for r in trows)
        by_team[str(team)] = {
            "total": len(trows),
            "wins": tw,
            "losses": tl,
            "unknown": len(trows) - tw - tl,
            "decidedPct": round(100 * tw / (tw + tl), 2) if tw + tl else None,
        }
    return {
        "name": name,
        "sources": files,
        "jarPath": str(jar),
        "jarBytes": jar.stat().st_size,
        "jarSha256": sha256(jar),
        "note": note,
        "total": len(rows),
        "wins": wins,
        "losses": losses,
        "unknown": unknown,
        "decided": wins + losses,
        "decidedPct": round(100 * wins / (wins + losses), 4),
        "decidedCi95": wilson(wins, wins + losses),
        "winSharePct": round(100 * wins / len(rows), 4),
        "winShareCi95": wilson(wins, len(rows)),
        "failedOrders": failed,
        "errors": errors,
        "byTeam": by_team,
    }


def fisher_two_sided(table: list[list[int]]) -> float:
    """Two-sided Fisher exact p-value for a 2x2 table (sum of tables no more likely)."""
    a, b = table[0]
    c, d = table[1]
    n = a + b + c + d
    row1 = a + b
    col1 = a + c
    denom = math.comb(n, row1)

    def prob(x: int) -> float:
        return math.comb(col1, x) * math.comb(n - col1, row1 - x) / denom

    observed = prob(a)
    lo = max(0, row1 - (n - col1))
    hi = min(row1, col1)
    return sum(p for x in range(lo, hi + 1) if (p := prob(x)) <= observed * (1 + 1e-12))


def compare(a: dict, b: dict) -> dict:
    # decided: wins vs losses only
    table_decided = [[a["wins"], a["losses"]], [b["wins"], b["losses"]]]
    p_decided = fisher_two_sided(table_decided)
    # win share: wins vs all non-wins
    table_share = [[a["wins"], a["total"] - a["wins"]], [b["wins"], b["total"] - b["wins"]]]
    p_share = fisher_two_sided(table_share)
    return {
        "a": a["name"],
        "b": b["name"],
        "decidedDiffPp": round(b["decidedPct"] - a["decidedPct"], 4),
        "winShareDiffPp": round(b["winSharePct"] - a["winSharePct"], 4),
        "fisherPDecided": p_decided,
        "fisherPWinShare": p_share,
    }


def main() -> None:
    arms = {
        "0.1.0": load_arm(
            "0.1.0",
            ["PHASE36_0_1_0_BASELINE_RESULTS.json"],
            ROOT / "dist/rw-commander-0.1.0.jar",
            "Historical 0.1.0 jar; 50 seeds x 2 teams active.",
        ),
        "phase3.5": load_arm(
            "phase3.5",
            ["PHASE35_HISTORICAL_RESULTS.json"],
            ROOT / "dev-tests/_ablation_tmp/rw-commander-phase35-d21a.jar",
            "Frozen Phase 3.5 jar d21a4744...; 50 seeds x 2 teams active.",
        ),
        "phase3-neutral": load_arm(
            "phase3-neutral",
            ["PHASE3_NEUTRAL_RESULTS.json"],
            ROOT / "dist/rw-commander.jar",
            "Current jar 98fc934a... with all 10 Phase 3.5 FeatureFlags false via JVM "
            "properties and rwcommander-scoring.phase3neutral.properties (economy gate "
            "neutralized, switch.replaceFixedGap=false, switch.margin=0.20). Approximate "
            "pre-Phase-3.5 behavior, not the exact unavailable Phase 3 jar.",
        ),
        "phase3.6-current": load_arm(
            "phase3.6-current",
            [
                "PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json",
                "PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json",
                "PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json",
            ],
            ROOT / "dist/rw-commander.jar",
            "Shipped current jar 98fc934a... with Phase 3.5/3.6 defaults; active rows only.",
        ),
    }
    comparisons = [
        compare(arms["0.1.0"], arms["phase3.5"]),
        compare(arms["0.1.0"], arms["phase3-neutral"]),
        compare(arms["0.1.0"], arms["phase3.6-current"]),
        compare(arms["phase3.5"], arms["phase3-neutral"]),
        compare(arms["phase3.5"], arms["phase3.6-current"]),
        compare(arms["phase3-neutral"], arms["phase3.6-current"]),
    ]
    payload = {
        "protocol": {
            "map": "[p3]King of the Middle_spectator_1v1 (2AI).tmx",
            "ticks": 36000,
            "interval": 480,
            "seeds": "20270001-20270050",
            "teams": [1, 2],
            "activeMatchesPerArm": 100,
        },
        "jars": {
            "0.1.0": {
                "bytes": arms["0.1.0"]["jarBytes"],
                "sha256": arms["0.1.0"]["jarSha256"],
            },
            "phase3.5": {
                "bytes": arms["phase3.5"]["jarBytes"],
                "sha256": arms["phase3.5"]["jarSha256"],
            },
            "phase3.6-current": {
                "bytes": arms["phase3.6-current"]["jarBytes"],
                "sha256": arms["phase3.6-current"]["jarSha256"],
            },
            "playtestDeployed": {
                "path": str(ROOT.parent / "RW_Commander_Playtest/mods/units/rw-commander.jar"),
                "bytes": (ROOT.parent / "RW_Commander_Playtest/mods/units/rw-commander.jar").stat().st_size,
                "sha256": sha256(ROOT.parent / "RW_Commander_Playtest/mods/units/rw-commander.jar"),
            },
        },
        "arms": arms,
        "comparisons": comparisons,
    }
    OUT.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    for arm in arms.values():
        print(f"{arm['name']:18s} {arm['wins']}W/{arm['losses']}L/{arm['unknown']}U "
              f"decided={arm['decidedPct']:.2f}% "
              f"CI={arm['decidedCi95']} winShare={arm['winSharePct']:.2f}% "
              f"failed={arm['failedOrders']} errors={arm['errors']}")
    for c in comparisons:
        print(f"{c['a']:18s} vs {c['b']:18s} diffDecided={c['decidedDiffPp']:+.2f}pp "
              f"pDecided={c['fisherPDecided']:.5g} pWinShare={c['fisherPWinShare']:.5g}")
    print(f"WROTE {OUT}")


if __name__ == "__main__":
    main()
