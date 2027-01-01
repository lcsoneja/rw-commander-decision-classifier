#!/usr/bin/env python3
"""Summarize Phase 3.5 controlled ablation runs and journal-level feature firing."""
from __future__ import annotations

import json
import re
from collections import Counter
from pathlib import Path

HERE = Path(__file__).resolve().parent
RUNS = HERE / "ablation-runs"

ORDER = [
    "default",
    "default-r2",
    "default-r3",
    "default-r4",
    "no-hard-feasibility",
    "no-response-curves",
    "no-multiplicative-scoring",
    "no-momentum",
    "no-replace-fixed-switch-gap",
    "no-replace-fixed-switch-gap-r2",
    "no-replace-fixed-switch-gap-r3",
    "no-replace-fixed-switch-gap-r4",
    "no-belief-visibility",
    "no-deterministic-fallback",
    "no-production-roles",
    "no-ownership-lanes",
    "no-deterministic-tie-break",
    "phase3-control",
    "phase3-control-r2",
]

CURVE_RE = re.compile(r"\{raw=[-0-9.]+ ,?([a-z][a-z0-9_-]*),out=")
CURVE_RE2 = re.compile(r"\{raw=[-0-9.]+,([A-Za-z0-9_-]+),out=")
ROLE_RE = re.compile(r"productionRole\":\"([A-Z_]+)\"")


def source_for(entry):
    l1 = entry.get("layer1") or {}
    if entry.get("chosen") and entry.get("options") is not None:
        return "L2"
    if l1:
        return "L1"
    return "other"


def scan_journals(run_dir: Path):
    c = Counter()
    curves = Counter()
    roles = Counter()
    hard_reasons = Counter()
    hold_reasons = Counter()
    fallback = Counter()
    vetoes_l1 = Counter()
    vetoes_l2 = Counter()
    order_results = Counter()
    for jf in sorted(run_dir.glob("ablation-*/commander-logs/commander-*.jsonl")):
        with open(jf, encoding="utf-8") as fh:
            for line in fh:
                if not line.strip():
                    continue
                e = json.loads(line)
                c["decisions"] += 1
                sel = e.get("selection") or {}
                l1 = e.get("layer1") or {}
                if e.get("holdReason"):
                    c["l2_hold_entries"] += 1
                    hold_reasons[str(e.get("holdReason"))] += 1
                if l1.get("holdReason"):
                    c["l1_hold_entries"] += 1
                    hold_reasons[str(l1.get("holdReason"))] += 1
                if e.get("fallbackReason"):
                    c["fallback_entries"] += 1
                    fallback[str(e.get("fallbackReason"))] += 1
                for o in e.get("options") or []:
                    c["l2_options"] += 1
                    if o.get("factorBreakdown"):
                        c["l2_options_scored"] += 1
                    role = o.get("productionRole") or ""
                    if role:
                        c["production_roles_options"] += 1
                        roles[role] += 1
                    if o.get("hardFeasible") is False:
                        c["hard_infeasible_options"] += 1
                        hard_reasons[str(o.get("hardReason") or "")] += 1
                    if o.get("momentumMultiplier") not in (None, 1.0):
                        c["options_momentum_multiplier"] += 1
                    if (o.get("momentumBonus") or 0) > 0:
                        c["options_momentum_bonus"] += 1
                    if o.get("switchMargin") not in (None, 0.0):
                        c["options_switch_margin"] += 1
                    fb = o.get("factorBreakdown") or ""
                    for m in CURVE_RE2.finditer(fb):
                        curves[m.group(1)] += 1
                    if o.get("productionRole"):
                        pass
                for o in l1.get("options") or []:
                    c["l1_options"] += 1
                    if o.get("factorBreakdown"):
                        c["l1_options_scored"] += 1
                    role = o.get("productionRole") or ""
                    if role:
                        c["production_roles_options"] += 1
                        roles[role] += 1
                    if o.get("hardFeasible") is False:
                        c["hard_infeasible_options"] += 1
                        hard_reasons[str(o.get("hardReason") or "")] += 1
                    if o.get("momentumMultiplier") not in (None, 1.0):
                        c["options_momentum_multiplier"] += 1
                    if (o.get("momentumBonus") or 0) > 0:
                        c["options_momentum_bonus"] += 1
                    if o.get("switchMargin") not in (None, 0.0):
                        c["options_switch_margin"] += 1
                    fb = o.get("factorBreakdown") or ""
                    for m in CURVE_RE2.finditer(fb):
                        curves[m.group(1)] += 1
                if sel.get("factorBreakdown"):
                    c["l2_selections_scored"] += 1
                if l1.get("selection") and (l1.get("selection") or {}).get("factorBreakdown"):
                    c["l1_selections_scored"] += 1
                if sel.get("momentumMultiplier") not in (None, 1.0):
                    c["l2_selections_momentum_multiplier"] += 1
                if (sel.get("momentumBonus") or 0) > 0:
                    c["l2_selections_momentum_bonus"] += 1
                if ((l1.get("selection") or {}).get("momentumBonus") or 0) > 0:
                    c["l1_selections_momentum_bonus"] += 1
                if (l1.get("selection") or {}).get("momentumMultiplier") not in (None, 1.0):
                    c["l1_selections_momentum_multiplier"] += 1
                for o in e.get("options") or []:
                    if o.get("vetoReason"):
                        vetoes_l2[str(o.get("vetoReason"))] += 1
                for o in l1.get("options") or []:
                    if o.get("vetoReason"):
                        vetoes_l1[str(o.get("vetoReason"))] += 1
                order_results[str(e.get("orderResult"))] += 1
    return {
        "journal": dict(c),
        "curves": dict(curves.most_common()),
        "productionRoles": dict(roles.most_common()),
        "hardReasons": dict(hard_reasons.most_common()),
        "holdReasons": dict(hold_reasons.most_common()),
        "fallbackReasons": dict(fallback.most_common()),
        "vetoesL1": dict(vetoes_l1.most_common()),
        "vetoesL2": dict(vetoes_l2.most_common()),
        "orderResults": dict(order_results.most_common()),
    }


def main():
    out = {"order": ORDER, "runs": {}}
    for name in ORDER:
        p = RUNS / f"{name}.json"
        if not p.exists():
            out["runs"][name] = {"missing": str(p)}
            continue
        d = json.loads(p.read_text(encoding="utf-8"))
        j = scan_journals(RUNS / name)
        report_meta = Counter()
        report_patterns = [
            "idle_sweeper_fires",
            "idle_sweeper_lease_skipped",
            "orders_submitted",
            "orders_failed",
            "orders_vetoed_submit",
            "error_count",
            "decisions",
        ]
        for r in d["results"]:
            rm = r.get("reportMeta") or {}
            for k in report_patterns:
                report_meta[k] += int(rm.get(k) or 0)
        s = d["summary"]
        out["runs"][name] = {
            "name": name,
            "flags": d.get("flags"),
            "jarSha256": d.get("jarSha256"),
            "matches": s["matches"],
            "wins": s["wins"],
            "losses": s["losses"],
            "unknown": s["unknown"],
            "winRateDecided": s["winRateDecided"],
            "winShare": s["winShare"],
            "avgTicks": s["avgTicks"],
            "decisions": s["decisions"],
            "l1HoldCount": s["l1HoldCount"],
            "l1HoldPct": s["l1HoldPct"],
            "l2HoldCount": s["l2HoldCount"],
            "l2HoldPct": s["l2HoldPct"],
            "failedOrders": s["failedOrders"],
            "errors": s["errors"],
            "acceptedOrders": s["acceptedOrders"],
            "decisionsPer1000Ticks": s["decisionsPer1000Ticks"],
            "acceptedOrdersPer1000Ticks": s["acceptedOrdersPer1000Ticks"],
            "byTargetTeam": s["byTargetTeam"],
            "holdReasons": s["holdReasons"],
            "fallbackReasons": s["fallbackReasons"],
            "vetoesL1": s["vetoesL1"],
            "vetoesL2": s["vetoesL2"],
            "l2Choices": s["l2Choices"],
            "l1Choices": s["l1Choices"],
            "reportMeta": dict(report_meta),
            "journalEvidence": j,
            "results": d["results"],
        }
    out_path = HERE / "ablation-runs" / "PHASE35_ABLATION_EVIDENCE.json"
    out_path.write_text(json.dumps(out, indent=2), encoding="utf-8")

    print("run                          W-L-U  WR      ticks   L1%    L2%    failed err")
    for name in ORDER:
        r = out["runs"][name]
        if "missing" in r:
            print(f"{name:28} MISSING")
            continue
        print(f"{name:28} {r['wins']}-{r['losses']}-{r['unknown']}  "
              f"{100*r['winRateDecided']:5.1f}% {r['avgTicks']:7.1f} "
              f"{r['l1HoldPct']:5.2f} {r['l2HoldPct']:5.2f} "
              f"{r['failedOrders']:6} {r['errors']:3}")
    print(f"\nEVIDENCE: {out_path}")


if __name__ == "__main__":
    main()
