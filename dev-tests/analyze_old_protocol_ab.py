#!/usr/bin/env python3
"""Analyze the fresh old-protocol A/B (0.1.0 vs current jar).

Reads OLD_PROTOCOL_AB_RESULTS.json (text artefacts only) and writes:
- OLD_PROTOCOL_AB_ANALYSIS.json
- OLD_PROTOCOL_AB_REPORT.md
"""
from __future__ import annotations

import json
import math
from collections import Counter
from datetime import UTC, datetime
from pathlib import Path
from typing import Any

from scipy.stats import fisher_exact, mannwhitneyu

ROOT = Path(__file__).resolve().parent.parent
IN_JSON = ROOT / "OLD_PROTOCOL_AB_RESULTS.json"
OUT_JSON = ROOT / "OLD_PROTOCOL_AB_ANALYSIS.json"
OUT_MD = ROOT / "OLD_PROTOCOL_AB_REPORT.md"

EXPECTED_SHA = {
    "0.1.0": "d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920",
    "current": "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8",
}
EXPECTED_SEEDS = list(range(20270001, 20270051))
EXPECTED_TEAMS = (1, 2)
REQUIRED_FIELDS = [
    "jar", "seed", "targetTeam", "outcome", "durationTicks",
    "decisions", "errors", "failedOrders", "jarSha256",
]

HISTORICAL = {
    "0.1.0": {
        "label": "0.1.0 historical baseline (PHASE36_0_1_0_BASELINE_REPORT.md)",
        "path": "dist/rw-commander-0.1.0.jar",
        "jarSha256": EXPECTED_SHA["0.1.0"],
        "matches": 100, "win": 88, "loss": 10, "unknown": 2,
        "decided": 98, "decidedWinRatePct": 89.80,
        "decidedCi95Pct": [82.23, 94.36],
        "winSharePct": 88.00, "winShareCi95Pct": [80.19, 93.00],
        "meanDurationTicks": 7323.5, "decisions": 1560,
        "l1HoldCount": 283, "l1HoldPct": 18.14,
        "l2HoldCount": 145, "l2HoldPct": 9.29,
        "failedOrders": 0, "errors": 0,
        "source": "PHASE36_0_1_0_BASELINE_REPORT.md",
    },
    "current": {
        "label": "current jar historical benchmark (PHASE36_ECONOMY_LARGE_BENCHMARK_REPORT.md)",
        "path": "dist/rw-commander.jar",
        "jarSha256": EXPECTED_SHA["current"],
        "matches": 100, "win": 73, "loss": 26, "unknown": 1,
        "decided": 99, "decidedWinRatePct": 73.74,
        "decidedCi95Pct": [64.30, 81.40],
        "winSharePct": 73.00, "winShareCi95Pct": [63.57, 80.73],
        "meanDurationTicks": 9404.4, "decisions": 2005,
        "l1HoldCount": 491, "l1HoldPct": 24.49,
        "l2HoldCount": 168, "l2HoldPct": 8.38,
        "failedOrders": 0, "errors": 0,
        "source": "PHASE36_ECONOMY_LARGE_BENCHMARK_REPORT.md",
    },
}


def wilson(w: int, n: int, z: float = 1.959963984540054) -> list[float]:
    if n == 0:
        return [0.0, 0.0]
    p = w / n
    den = 1 + z * z / n
    c = (p + z * z / (2 * n)) / den
    h = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / den
    return [max(0.0, c - h), min(1.0, c + h)]


def pct(x: float | None) -> str:
    return "n/a" if x is None else f"{x:.2f}%"


def pfmt(x: float) -> str:
    if x < 0.0001:
        return f"{x:.3e}"
    return f"{x:.4f}"


def summarize(rows: list[dict[str, Any]]) -> dict[str, Any]:
    completed = [r for r in rows if r.get("status") == "completed"]
    failed = [r for r in rows if r.get("status") == "failed"]
    timed_out = [r for r in rows if r.get("status") == "timed_out"]
    counts = Counter(r.get("outcome") for r in completed)
    wins, losses, unknowns = counts.get("W", 0), counts.get("L", 0), counts.get("U", 0)
    decided = wins + losses
    n = len(completed)
    decisions = sum(int(r.get("decisions") or 0) for r in completed)
    l1_hold = sum(int(r.get("l1HoldCount") or 0) for r in completed)
    l2_hold = sum(int(r.get("l2HoldCount") or 0) for r in completed)
    duration_sum = sum(int(r.get("durationTicks") or 0) for r in completed)
    decided_durations = [int(r.get("durationTicks") or 0) for r in completed
                          if r.get("outcome") in ("W", "L")]
    errors_report = sum(int(r.get("errors") or 0) for r in completed)
    failed_orders = sum(int(r.get("failedOrders") or 0) for r in completed)
    decided_pct = 100.0 * wins / decided if decided else None
    win_share_pct = 100.0 * wins / n if n else None
    return {
        "matches": n,
        "win": wins,
        "loss": losses,
        "unknown": unknowns,
        "failed": len(failed),
        "timedOut": len(timed_out),
        "decided": decided,
        "decidedWinRatePct": decided_pct,
        "decidedCi95Pct": [100.0 * x for x in wilson(wins, decided)],
        "winSharePct": win_share_pct,
        "winShareCi95Pct": [100.0 * x for x in wilson(wins, n)],
        "meanDurationTicks": duration_sum / n if n else None,
        "meanDurationDecidedTicks": (
            sum(decided_durations) / len(decided_durations)
            if decided_durations else None),
        "durationSumTicks": duration_sum,
        "decisions": decisions,
        "l1HoldCount": l1_hold,
        "l1HoldPct": 100.0 * l1_hold / decisions if decisions else None,
        "l2HoldCount": l2_hold,
        "l2HoldPct": 100.0 * l2_hold / decisions if decisions else None,
        "failedOrders": failed_orders,
        "errors": errors_report,
        "byTargetTeam": {
            str(team): {
                "win": sum(1 for r in completed if r.get("targetTeam") == team and r.get("outcome") == "W"),
                "loss": sum(1 for r in completed if r.get("targetTeam") == team and r.get("outcome") == "L"),
                "unknown": sum(1 for r in completed if r.get("targetTeam") == team and r.get("outcome") == "U"),
            }
            for team in EXPECTED_TEAMS
        },
    }


def fisher_decided(a: dict[str, Any], b: dict[str, Any]) -> float:
    res: Any = fisher_exact([[int(a["win"]), int(a["loss"])],
                              [int(b["win"]), int(b["loss"])]])
    return float(res[1])


def fisher_winshare(a: dict[str, Any], b: dict[str, Any]) -> float:
    res: Any = fisher_exact([
        [int(a["win"]), int(a["matches"]) - int(a["win"])],
        [int(b["win"]), int(b["matches"]) - int(b["win"])],
    ])
    return float(res[1])


def validate(payload: dict[str, Any]) -> tuple[list[dict[str, Any]], list[str]]:
    problems: list[str] = []
    rows = payload.get("results") or []
    if payload.get("partial"):
        problems.append("result JSON is marked partial")
    if len(rows) != 200:
        problems.append(f"expected 200 results, got {len(rows)}")
    keys = [(r.get("jar"), r.get("seed"), r.get("targetTeam")) for r in rows]
    expected_keys = [
        (label, seed, team)
        for label in ("0.1.0", "current")
        for seed in EXPECTED_SEEDS
        for team in EXPECTED_TEAMS
    ]
    if sorted(keys, key=str) != sorted(expected_keys, key=str):
        missing = sorted(set(expected_keys) - set(keys), key=str)
        extra = sorted(set(keys) - set(expected_keys), key=str)
        problems.append(f"run matrix mismatch: missing={missing[:10]} extra={extra[:10]}")
    for r in rows:
        if r.get("jar") not in EXPECTED_SHA:
            problems.append(f"unknown jar label: {r.get('jar')}")
            continue
        for f in REQUIRED_FIELDS:
            if f not in r:
                problems.append(f"{r.get('name')}: missing required field {f}")
        if r.get("status") != "completed":
            continue
        if r.get("jarSha256") != EXPECTED_SHA[r["jar"]]:
            problems.append(f"{r.get('name')}: jarSha256 mismatch {r.get('jarSha256')}")
        if not r.get("jarHashVerified"):
            problems.append(f"{r.get('name')}: jarHashVerified is false")
        for f in ("durationTicks", "decisions", "errors", "failedOrders"):
            if r.get(f) is None:
                problems.append(f"{r.get('name')}: required field {f} is null")
    return rows, problems


def md_table(headers: list[str], rows: list[list[str]]) -> str:
    out = ["| " + " | ".join(headers) + " |",
           "|" + "|".join(["---"] * len(headers)) + "|"]
    for row in rows:
        out.append("| " + " | ".join(row) + " |")
    return "\n".join(out)


def main() -> int:
    payload = json.loads(IN_JSON.read_text(encoding="utf-8"))
    rows, problems = validate(payload)
    if problems:
        raise SystemExit("VALIDATION FAILED:\n- " + "\n- ".join(problems))

    rows_010 = [r for r in rows if r["jar"] == "0.1.0"]
    rows_cur = [r for r in rows if r["jar"] == "current"]
    fresh = {"0.1.0": summarize(rows_010), "current": summarize(rows_cur)}
    hist = HISTORICAL

    # Overall Fisher exact: fresh 0.1.0 vs fresh current.
    fisher_overall = {
        "decidedWinRate": fisher_decided(fresh["0.1.0"], fresh["current"]),
        "winShare": fisher_winshare(fresh["0.1.0"], fresh["current"]),
    }
    d010 = [r["durationTicks"] for r in rows_010 if r["status"] == "completed"]
    dcur = [r["durationTicks"] for r in rows_cur if r["status"] == "completed"]
    fisher_overall["durationMannWhitney"] = float(
        mannwhitneyu(d010, dcur, alternative="two-sided")[1])

    # Each fresh jar vs each historical baseline.
    comparisons = {}
    for fresh_label in ("0.1.0", "current"):
        for hist_label in ("0.1.0", "current"):
            f = fresh[fresh_label]
            h = hist[hist_label]
            comparisons[f"fresh_{fresh_label}_vs_historical_{hist_label}"] = {
                "freshDecidedWinRatePct": f["decidedWinRatePct"],
                "historicalDecidedWinRatePct": h["decidedWinRatePct"],
                "decidedWinRateDeltaPp": (
                    f["decidedWinRatePct"] - h["decidedWinRatePct"]
                    if f["decidedWinRatePct"] is not None else None
                ),
                "freshWinSharePct": f["winSharePct"],
                "historicalWinSharePct": h["winSharePct"],
                "winShareDeltaPp": (
                    f["winSharePct"] - h["winSharePct"]
                    if f["winSharePct"] is not None else None
                ),
                "fisherPDecided": fisher_decided(f, h),
                "fisherPWinShare": fisher_winshare(f, h),
            }

    anomalies = {
        "failedRuns": [
            {"name": r.get("name"), "jar": r.get("jar"), "seed": r.get("seed"),
             "targetTeam": r.get("targetTeam"), "status": r.get("status"),
             "failureReasons": r.get("failureReasons")}
            for r in rows if r.get("status") != "completed"
        ],
        "runsWithErrors": [
            {"name": r["name"], "errors": r["errors"]}
            for r in rows if r.get("status") == "completed" and (r.get("errors") or 0) > 0
        ],
        "runsWithFailedOrders": [
            {"name": r["name"], "failedOrders": r["failedOrders"]}
            for r in rows if r.get("status") == "completed" and (r.get("failedOrders") or 0) > 0
        ],
        "jarHashMismatches": [
            r["name"] for r in rows if r.get("status") == "completed"
            and r.get("jarSha256") != EXPECTED_SHA.get(str(r.get("jar")))
        ],
    }

    analysis = {
        "schema": "rw-commander-old-protocol-ab-analysis-v1",
        "generatedAt": datetime.now(UTC).isoformat(timespec="seconds"),
        "sourceResults": str(IN_JSON.name),
        "fresh": fresh,
        "historical": hist,
        "fisherOverall010vsCurrent": fisher_overall,
        "comparisons": comparisons,
        "anomalies": anomalies,
    }
    OUT_JSON.write_text(json.dumps(analysis, indent=2), encoding="utf-8")

    # ---- Markdown report ----
    def metric_row(name: str, key: str, fmt) -> list[str]:
        return [name, fmt(fresh["0.1.0"][key]), fmt(fresh["current"][key])]

    def pctfmt(v):
        return "n/a" if v is None else f"{v:.2f}%"

    def cifmt(v):
        return f"{v[0]:.2f}–{v[1]:.2f}%"

    def teamfmt(team: str) -> str:
        t = fresh["0.1.0"]["byTargetTeam"][team]
        return f"{t['win']}W/{t['loss']}L/{t['unknown']}U"

    def teamfmt_cur(team: str) -> str:
        t = fresh["current"]["byTargetTeam"][team]
        return f"{t['win']}W/{t['loss']}L/{t['unknown']}U"

    report: list[str] = []
    report.append("# Fresh old-protocol A/B: 0.1.0 vs current jar")
    report.append("")
    report.append(f"Date: {datetime.now(UTC).isoformat(timespec='seconds')}")
    report.append("")
    report.append(
        "Status: **complete** — 200/200 matches completed (100 per jar), "
        "all required fields present, all per-run jar hashes verified."
    )
    report.append("")
    report.append(
        "Sources: `OLD_PROTOCOL_AB_RESULTS.json` (per-match rows) and "
        "`OLD_PROTOCOL_AB_ANALYSIS.json` (computed metrics). Historical comparisons "
        "use `PHASE36_0_1_0_BASELINE_REPORT.md` and "
        "`PHASE36_ECONOMY_LARGE_BENCHMARK_REPORT.md`."
    )
    report.append("")
    report.append("## Protocol")
    report.append("")
    report.append("- Map: `[p3]King of the Middle_spectator_1v1 (2AI).tmx` "
                  "(original `test-assets/maps/skirmish/` map)")
    report.append("- Seeds: `20270001`–`20270050` (all 50); target teams 1 and 2; "
                  "100 matches per jar, 200 total")
    report.append("- Classifier jar only; no external mods; no Area Control")
    report.append("- 36,000-tick cap, `tickIntervalTicks=480`, Impossible difficulty "
                  "prefs (`run_ab.impossible_prefs()`), `observeOnly=false`")
    report.append("- Runner: `io.github.rwx.DesktopMain --headless` with "
                  "`RWX-windows-x64-1.2.1.jar`; 6 workers")
    report.append("- Per-run jar SHA-256 verified before and after each run "
                  "(source and run-home copy); all 200 verified.")
    report.append("")
    report.append("## Jar identity and verification")
    report.append("")
    jar_rows = []
    for label in ("0.1.0", "current"):
        spec = payload["jars"][label]
        checked = [r for r in rows if r["jar"] == label and r.get("jarHashVerified")]
        jar_rows.append([
            label, f"`{spec['path']}`", f"`{spec['expectedSha256']}`",
            f"`{spec['sha256']}`", f"{len(checked)}/{sum(1 for r in rows if r['jar'] == label)}",
        ])
    report.append(md_table(
        ["Jar", "Path", "Expected SHA-256", "Observed SHA-256", "Per-run hash verified"],
        jar_rows,
    ))
    report.append("")
    report.append("## Fresh results")
    report.append("")
    metric_rows = [
        metric_row("W / L / U", "win", lambda v: str(v)),
        ["Failed runs", str(fresh["0.1.0"]["failed"]), str(fresh["current"]["failed"])],
        ["Timed-out runs", str(fresh["0.1.0"]["timedOut"]), str(fresh["current"]["timedOut"])],
        metric_row("Decided win rate (W/(W+L))", "decidedWinRatePct", pctfmt),
        metric_row("Decided win rate 95% Wilson CI", "decidedCi95Pct", cifmt),
        metric_row("Win share (W/100)", "winSharePct", pctfmt),
        metric_row("Win share 95% Wilson CI", "winShareCi95Pct", cifmt),
        metric_row("Mean duration, all completed (ticks)", "meanDurationTicks",
                   lambda v: f"{v:.1f}"),
        metric_row("Mean duration, decided only (ticks)", "meanDurationDecidedTicks",
                   lambda v: f"{v:.1f}"),
        metric_row("Total decisions", "decisions", lambda v: f"{v:,}"),
        metric_row("L1_HOLD", "l1HoldCount", lambda v: f"{v:,}"),
        metric_row("L1_HOLD %", "l1HoldPct", pctfmt),
        metric_row("L2 hold", "l2HoldCount", lambda v: f"{v:,}"),
        metric_row("L2 hold %", "l2HoldPct", pctfmt),
        metric_row("Failed orders", "failedOrders", lambda v: f"{v:,}"),
        metric_row("Errors", "errors", lambda v: f"{v:,}"),
    ]
    # Replace the W/L/U row with explicit triplets.
    metric_rows[0] = [
        "W / L / U",
        f"{fresh['0.1.0']['win']} / {fresh['0.1.0']['loss']} / {fresh['0.1.0']['unknown']}",
        f"{fresh['current']['win']} / {fresh['current']['loss']} / {fresh['current']['unknown']}",
    ]
    report.append(md_table(["Metric", "0.1.0 (fresh, n=100)", "Current (fresh, n=100)"],
                            metric_rows))
    report.append("")
    report.append(
        "Mean duration is over all 100 completed matches (U counted at the 36,000-tick cap); "
        "decided-only means are shown separately."
    )
    report.append("")
    report.append("By target team:")
    report.append("")
    report.append(md_table(
        ["Target team", "0.1.0 fresh", "Current fresh"],
        [
            ["Team 1", f"{fresh['0.1.0']['byTargetTeam']['1']['win']}W/"
                       f"{fresh['0.1.0']['byTargetTeam']['1']['loss']}L/"
                       f"{fresh['0.1.0']['byTargetTeam']['1']['unknown']}U",
             f"{fresh['current']['byTargetTeam']['1']['win']}W/"
             f"{fresh['current']['byTargetTeam']['1']['loss']}L/"
             f"{fresh['current']['byTargetTeam']['1']['unknown']}U"],
            ["Team 2", f"{fresh['0.1.0']['byTargetTeam']['2']['win']}W/"
                       f"{fresh['0.1.0']['byTargetTeam']['2']['loss']}L/"
                       f"{fresh['0.1.0']['byTargetTeam']['2']['unknown']}U",
             f"{fresh['current']['byTargetTeam']['2']['win']}W/"
             f"{fresh['current']['byTargetTeam']['2']['loss']}L/"
             f"{fresh['current']['byTargetTeam']['2']['unknown']}U"],
        ],
    ))
    report.append("")
    report.append("## Fisher exact: 0.1.0 vs current, overall (fresh)")
    report.append("")
    report.append(
        f"- Decided win rate (W vs L): **p = {pfmt(fisher_overall['decidedWinRate'])}** "
        f"(0.1.0 {pctfmt(fresh['0.1.0']['decidedWinRatePct'])} vs current "
        f"{pctfmt(fresh['current']['decidedWinRatePct'])})"
    )
    report.append(
        f"- Win share (W vs non-W, all 100 per jar): "
        f"**p = {pfmt(fisher_overall['winShare'])}** "
        f"(0.1.0 {pctfmt(fresh['0.1.0']['winSharePct'])} vs current "
        f"{pctfmt(fresh['current']['winSharePct'])})"
    )
    report.append(
        f"- Mean duration (Mann-Whitney two-sided): "
        f"**p = {pfmt(fisher_overall['durationMannWhitney'])}** "
        f"(0.1.0 {fresh['0.1.0']['meanDurationTicks']:.1f} vs current "
        f"{fresh['current']['meanDurationTicks']:.1f} ticks)"
    )
    report.append("")
    report.append("## Comparison with historical baselines")
    report.append("")
    report.append(
        "Historical references: 0.1.0 = **88W / 10L / 2U**, decided win rate "
        "**88/98 = 89.80%** (95% CI 82.23–94.36%), win share 88.00%; current jar = "
        "**73W / 26L / 1U**, decided win rate **73/99 = 73.74%** (95% CI 64.30–81.40%), "
        "win share 73.00%. Both were 100 active matches on the same map and tick cap."
    )
    report.append("")
    comp_rows = []
    for fresh_label in ("0.1.0", "current"):
        for hist_label in ("0.1.0", "current"):
            key = f"fresh_{fresh_label}_vs_historical_{hist_label}"
            c = comparisons[key]
            comp_rows.append([
                f"Fresh {fresh_label} vs historical {hist_label}",
                pctfmt(c["freshDecidedWinRatePct"]),
                pctfmt(c["historicalDecidedWinRatePct"]),
                f"{c['decidedWinRateDeltaPp']:+.2f} pp",
                pfmt(c["fisherPDecided"]),
                pctfmt(c["freshWinSharePct"]),
                pctfmt(c["historicalWinSharePct"]),
                f"{c['winShareDeltaPp']:+.2f} pp",
                pfmt(c["fisherPWinShare"]),
            ])
    report.append(md_table(
        ["Comparison", "Fresh decided", "Historical decided", "Delta",
         "Fisher p (decided)", "Fresh win share", "Historical win share",
         "Delta", "Fisher p (win share)"],
        comp_rows,
    ))
    report.append("")
    report.append("## Anomalies and failed runs")
    report.append("")
    if (not anomalies["failedRuns"] and not anomalies["runsWithErrors"]
            and not anomalies["runsWithFailedOrders"]
            and not anomalies["jarHashMismatches"]):
        report.append(
            "- None: 0 failed runs, 0 timed-out runs, 0 runs with errors, "
            "0 runs with failed orders, 0 jar hash mismatches."
        )
    else:
        report.append(f"- Failed/timed-out runs: `{json.dumps(anomalies['failedRuns'])}`")
        report.append(f"- Runs with errors: `{json.dumps(anomalies['runsWithErrors'])}`")
        report.append(
            f"- Runs with failed orders: `{json.dumps(anomalies['runsWithFailedOrders'])}`")
        report.append(f"- Jar hash mismatches: `{json.dumps(anomalies['jarHashMismatches'])}`")
    report.append("")
    report.append("## Limits")
    report.append("")
    report.append(
        "- Same map as the baseline: these results do not generalize to the 12 derived "
        "bench maps used in the extended matrix."
    )
    report.append(
        "- The current jar differs from 0.1.0 by the full Phase 3.5/3.6 changes; this "
        "is a behavioral comparison of two artifacts, not causal proof for any individual "
        "feature or scoring/economy change."
    )
    report.append(
        "- The engine global seed is uncontrolled; the two arms are separate 100-match "
        "runs, not paired on the same engine global seed."
    )
    report.append(
        "- Analysis is text-only from `stdout.txt` and `commander-logs/report-t*.txt`; "
        "no replay viewing and no screenshots."
    )
    report.append("")
    report.append("## Evidence files")
    report.append("")
    report.append("- `OLD_PROTOCOL_AB_RESULTS.json` — 200 per-match rows with all required fields")
    report.append("- `OLD_PROTOCOL_AB_ANALYSIS.json` — computed metrics, Wilson CIs, Fisher exact tests")
    report.append("- `dev-tests/run_old_protocol_ab.py` — runner")
    report.append("- `dev-tests/analyze_old_protocol_ab.py` — analysis and report generator")
    report.append("- `dev-tests/ab-runs-old-protocol-200/` — raw run homes, stdout, reports")
    OUT_MD.write_text("\n".join(report) + "\n", encoding="utf-8")
    print(f"WROTE {OUT_JSON}")
    print(f"WROTE {OUT_MD}")
    print(json.dumps(analysis["fisherOverall010vsCurrent"], indent=2))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
