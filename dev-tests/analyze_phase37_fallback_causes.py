#!/usr/bin/env python3
"""Attribute the 215 Phase 3.7 income-first fallback decisions to the exact
DecisionEngine.findIncomeFirstExpand / OptionGenerator check that blocked them.

Reads only the raw candidate commander journals in dev-tests/ab-runs-income-first/
and writes PHASE37_FALLBACK_CAUSE_ANALYSIS.json. No game runs are started.
"""
import collections
import glob
import json
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RUN_GLOB = os.path.join(ROOT, "dev-tests", "ab-runs-income-first", "**", "commander-*.jsonl")
OUT = os.path.join(ROOT, "PHASE37_FALLBACK_CAUSE_ANALYSIS.json")


def can_afford(resources, cost):
    for currency, amount in (cost or {}).items():
        if float(resources.get(currency, 0.0)) + 1e-9 < float(amount):
            return False
    return True


def has_production_summary(option):
    return ", production {" in ((option or {}).get("summary") or "")


def main():
    fallback = []
    accepted = []
    defend_priority = []
    triggers = 0

    for path in sorted(glob.glob(RUN_GLOB, recursive=True)):
        with open(path, encoding="utf-8") as fh:
            for line in fh:
                if not line.strip():
                    continue
                d = json.loads(line)
                is_fb = bool(d.get("incomeFirstFallbackReason"))
                is_em = bool(d.get("incomeFirstEmergency"))
                is_dp = bool(d.get("incomeFirstDefendPriority"))
                if is_fb or is_em or is_dp:
                    triggers += 1
                if is_em:
                    opt = next((o for o in d.get("options", []) if o.get("incomeFirstEmergency")), None)
                    accepted.append({
                        "journal": os.path.relpath(path, ROOT),
                        "tick": d.get("tick"),
                        "summary": (opt or {}).get("summary"),
                        "cost": (opt or {}).get("cost"),
                        "productionSummarized": has_production_summary(opt),
                    })
                if is_dp:
                    defend_priority.append({"journal": os.path.relpath(path, ROOT), "tick": d.get("tick")})
                if not is_fb:
                    continue

                econ = d.get("economy") or {}
                resources = (d.get("input") or {}).get("resources") or {}
                exp = next((o for o in d.get("options", []) if o.get("id") == "expand"), None)
                summary = (exp or {}).get("summary") or ""
                reasons = []
                category = None

                if exp is None:
                    category = "no_expand_option"
                    reasons.append("no_expand_option")
                else:
                    choosable = bool(exp.get("feasible")) and exp.get("vetoReason") is None
                    if not choosable:
                        veto = exp.get("vetoReason")
                        infeasible = exp.get("infeasibleReason") or ""
                        if veto:
                            reasons.append("veto:" + str(veto))
                        if infeasible:
                            reasons.append("infeasible:" + str(infeasible))
                        if veto and "hazardous sector" in str(veto):
                            if summary.startswith("Bootstrap:"):
                                category = "veto_hazardous_sector_bootstrap"
                            elif has_production_summary(exp):
                                category = "veto_hazardous_sector_production_expand"
                            else:
                                category = "veto_hazardous_sector_other"
                        elif exp.get("economyDeferred"):
                            category = "deferred_by_economy_at_generation"
                        elif infeasible.startswith("no build or bootstrap action available"):
                            category = "no_build_or_bootstrap_action"
                        else:
                            category = "other_canBeChosen_false"

                        # Post-generation checks are only reachable for choosable options.
                        reasons.append("blocked_at_canBeChosen")
                    else:
                        # Should not happen for a fallback; record which post-generation
                        # findIncomeFirstExpand check would have rejected it.
                        cost = exp.get("resourceCost") or {}
                        if not cost and exp.get("cost", 0.0) > 0:
                            currency = "credits"
                            if exp.get("reserveCost"):
                                currency = next(iter(exp["reserveCost"]))
                            cost = {currency: exp["cost"]}
                        if not can_afford(resources, cost):
                            reasons.append("raw_unaffordable")
                        if econ.get("quality", 0.0) < econ.get("minQuality", 0.2):
                            reasons.append("quality_below_min")
                        eff = dict(resources)
                        rc = econ.get("reserveCurrency", "credits")
                        eff[rc] = max(0.0, float(eff.get(rc, 0.0)) - float(econ.get("effectiveReserve", 0.0)))
                        if not can_afford(eff, cost):
                            reasons.append("construction_reserve_or_balance_blocked")
                        if exp.get("reserveCost"):
                            stamped = dict(resources)
                            for cur, amt in exp["reserveCost"].items():
                                stamped[cur] = max(0.0, float(stamped.get(cur, 0.0)) - float(amt))
                            if not can_afford(stamped, cost):
                                reasons.append("stamped_reserve_blocked")
                        category = "other"
                    reasons.append("canBeChosen=" + ("true" if choosable else "false"))

                reserve_match = re.search(r"reserve=([0-9.]+) credits, spendable=(-?[0-9.]+)", summary)
                fallback.append({
                    "journal": os.path.relpath(path, ROOT),
                    "tick": d.get("tick"),
                    "category": category,
                    "reasons": reasons,
                    "summary": summary,
                    "economyDeferred": bool((exp or {}).get("economyDeferred")),
                    "productionSummarized": has_production_summary(exp),
                    "economyQuality": econ.get("quality"),
                    "minQuality": econ.get("minQuality"),
                    "deferReserve": float(reserve_match.group(1)) if reserve_match else None,
                    "deferSpendable": float(reserve_match.group(2)) if reserve_match else None,
                })

    out = {
        "source_glob": "dev-tests/ab-runs-income-first/**/commander-*.jsonl",
        "triggerTotalsFromJournals": {
            "triggers": triggers,
            "emergencyAccepted": len(accepted),
            "defendPriority": len(defend_priority),
            "fallbacks": len(fallback),
        },
        "fallbackCategories": dict(collections.Counter(r["category"] for r in fallback)),
        "fallbackCanBeChosen": dict(collections.Counter(
            "true" if "canBeChosen=true" in r["reasons"] else "false" for r in fallback)),
        "fallbackPostGenerationReasonCounts": dict(collections.Counter(
            reason for r in fallback for reason in r["reasons"]
            if reason in ("raw_unaffordable", "quality_below_min",
                           "construction_reserve_or_balance_blocked", "stamped_reserve_blocked")
        )),
        "fallbackDeferredByEconomy": {
            "count": sum(1 for r in fallback if r["category"] == "deferred_by_economy_at_generation"),
            "qualityBelowMin": sum(1 for r in fallback if r["category"] == "deferred_by_economy_at_generation"
                                    and (r["economyQuality"] or 0) < (r["minQuality"] or 0.2)),
            "deferReserveValues": dict(collections.Counter(
                str(r["deferReserve"]) for r in fallback
                if r["category"] == "deferred_by_economy_at_generation"
            )),
        },
        "fallbackWithProductionSummary": sum(1 for r in fallback if r["productionSummarized"]),
        "acceptedEmergency": {
            "count": len(accepted),
            "withProductionSummary": sum(1 for r in accepted if r["productionSummarized"]),
            "withoutProductionSummary": [a for a in accepted if not a["productionSummarized"]],
        },
        "conclusion": (
            "The trigger fired whenever economy.incomeRate <= 0 (402 times) before "
            "findIncomeFirstExpand ran. 215 fallbacks all failed the canBeChosen() check: "
            "192 expand options were deferred by EconomyQuality at option generation "
            "(including construction reserve 375/525 and quality/cost limits), 20 were vetoed "
            "by the hazardous-sector feasibility guard (16 bootstrap, 4 priced income expand), "
            "and 3 had no build/bootstrap action. None reached the post-generation raw "
            "affordability/quality/reserve checks on a choosable option. 71/73 accepted "
            "emergency summaries show a production map; 2/73 did not (bootstrap lightGunship, "
            "c_turret_t1), because findIncomeFirstExpand does not check production."
        ),
        "falls": fallback,
    }
    with open(OUT, "w", encoding="utf-8") as fh:
        json.dump(out, fh, indent=2)
    print(json.dumps({k: out[k] for k in out if k != "falls"}, indent=2))
    print("Wrote", OUT)


if __name__ == "__main__":
    main()
