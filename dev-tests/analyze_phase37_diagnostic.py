#!/usr/bin/env python3
"""Phase 3.7 diagnostic: break down HOLD-after-deferral using existing logs."""
from __future__ import annotations

import json
import math
import statistics
from collections import Counter
from datetime import datetime
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parent.parent
CONTROL_FILES = [
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json",
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json",
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json",
]
CANDIDATE_FILE = ROOT / "PHASE36_BRF0_CANDIDATE_RESULTS.json"
OUT_JSON = ROOT / "PHASE37_HOLD_DIAGNOSTIC.json"
FAMILIES = ("expand", "produce")
OUTCOME_MAP = {
    "commander-team win": "win",
    "commander-team loss": "loss",
}


def outcome_kind(result: str) -> str:
    return OUTCOME_MAP.get(result, "timeout")


def read_journal(path: str) -> list[dict[str, Any]]:
    with open(path, encoding="utf-8") as fh:
        return [json.loads(line) for line in fh if line.strip()]


def load_control() -> list[dict[str, Any]]:
    out = []
    for p in CONTROL_FILES:
        with open(p, encoding="utf-8") as fh:
            out.extend(json.load(fh)["results"])
    out = [r for r in out if not r["observeOnly"]]
    assert len(out) == 100, len(out)
    return out


def load_candidate() -> list[dict[str, Any]]:
    with open(CANDIDATE_FILE, encoding="utf-8") as fh:
        d = json.load(fh)
    assert d["runCount"] == 100, d["runCount"]
    return d["results"]


def percentile(xs: list[float], p: float) -> float | None:
    if not xs:
        return None
    ys = sorted(xs)
    if len(ys) == 1:
        return ys[0]
    pos = (len(ys) - 1) * p
    lo = math.floor(pos)
    hi = math.ceil(pos)
    if lo == hi:
        return ys[lo]
    return ys[lo] + (ys[hi] - ys[lo]) * (pos - lo)


def describe(xs: list[float]) -> dict[str, float | int | None]:
    xs = [float(x) for x in xs]
    if not xs:
        return {"n": 0, "mean": None, "median": None, "p25": None, "p75": None,
                "min": None, "max": None, "sum": 0.0}
    return {
        "n": len(xs),
        "mean": sum(xs) / len(xs),
        "median": statistics.median(xs),
        "p25": percentile(xs, 0.25),
        "p75": percentile(xs, 0.75),
        "min": min(xs),
        "max": max(xs),
        "sum": sum(xs),
    }


def bucket(value: float | None, edges: list[float], labels: list[str]) -> str:
    if value is None:
        return "missing"
    for i, edge in enumerate(edges):
        if value < edge:
            return labels[i]
    return labels[-1]


def collect_arm(results: list[dict[str, Any]], arm: str) -> dict[str, Any]:
    deferral_decisions = []
    holds = []
    nonholds = []
    episodes = []
    for r in results:
        entries = read_journal(r["journalPath"])
        seq_to_entry = {e.get("seq"): e for e in entries}
        outcome = outcome_kind(r["result"])
        accepted_by_family = {
            fam: [e for e in entries
                  if e.get("orderResult") == "accepted"
                  and (e.get("executed") or e.get("chosen")) == fam]
            for fam in FAMILIES
        }
        # Track consecutive deferral decisions per family and any-deferral runs.
        active_run: dict[str, dict[str, Any] | None] = dict.fromkeys(FAMILIES)
        any_run = None
        hold_run = 0

        for e in entries:
            deferred_opts = [
                o for o in (e.get("options") or [])
                if o.get("economyDeferred") and o.get("id") in FAMILIES
            ]
            fams = sorted({o.get("id") for o in deferred_opts})

            # Close family episodes when a family is not deferred on this decision.
            for fam in FAMILIES:
                if fam not in fams and active_run[fam] is not None:
                    episodes.append(active_run[fam])
                    active_run[fam] = None
            # Close any-deferral run when no family is deferred.
            if not fams and any_run is not None:
                any_run = None
                hold_run = 0

            if not fams:
                continue

            eco = e.get("economy") or {}
            balance = eco.get("balance")
            spendable = eco.get("spendable")
            ref = eco.get("referenceCost")
            income = eco.get("incomeRate")
            burn = eco.get("burnRate")
            quality = eco.get("quality")
            minq = eco.get("minQuality", 0.2)
            construction = eco.get("constructionReserve")
            defense = eco.get("defenseReserve")
            effective = eco.get("effectiveReserve")
            under_attack = bool(e.get("baseUnderAttack") or eco.get("baseUnderAttack"))
            chosen = (e.get("chosen") or "").lower()
            is_hold = chosen == "hold" or (e.get("executed") or "").lower() == "hold"

            later = {}
            for fam in fams:
                later_entries = [x for x in accepted_by_family[fam]
                                  if (x.get("seq") or 0) > (e.get("seq") or 0)]
                if later_entries:
                    nxt = later_entries[0]
                    later[fam] = {
                        "seq": nxt.get("seq"),
                        "tick": nxt.get("tick"),
                        "seqDelta": (nxt.get("seq") or 0) - (e.get("seq") or 0),
                        "tickDelta": (nxt.get("tick") or 0) - (e.get("tick") or 0),
                    }
                else:
                    later[fam] = None

            hold_opt = next((o for o in (e.get("options") or []) if o.get("id") == "hold"), {})
            other_feasible = [
                o.get("id") for o in (e.get("options") or [])
                if o.get("feasible") and o.get("id") not in ("hold", *FAMILIES)
            ]
            next_entry = seq_to_entry.get((e.get("seq") or 0) + 1)
            next_balance = (next_entry.get("economy") or {}).get("balance") if next_entry else None
            rec = {
                "match": r["name"], "seed": r["seed"], "targetTeam": r["targetTeam"],
                "outcome": outcome, "result": r["result"],
                "holdReason": hold_opt.get("holdReason"),
                "otherFeasibleOptions": sorted(other_feasible),
                "nextBalance": next_balance,
                "nextBalanceDelta": (
                    next_balance - balance
                    if next_balance is not None and balance is not None else None
                ),
                "seq": e.get("seq"), "tick": e.get("tick"),
                "chosen": e.get("chosen"), "executed": e.get("executed"),
                "orderResult": e.get("orderResult"), "isHold": is_hold,
                "families": fams,
                "categories": {o.get("id"): (
                    "expansion" if "(expansion," in (o.get("economyDeferReason") or "")
                    else "production" if "(production," in (o.get("economyDeferReason") or "")
                    else "defense" if "(defense," in (o.get("economyDeferReason") or "")
                    else "unknown"
                ) for o in deferred_opts},
                "balance": balance, "spendable": spendable, "referenceCost": ref,
                "incomeRate": income, "burnRate": burn, "quality": quality,
                "minQuality": minq, "constructionReserve": construction,
                "defenseReserve": defense, "effectiveReserve": effective,
                "baseUnderAttack": under_attack,
                "qualityBlocked": quality is not None and quality < minq,
                "balanceBelowRef": balance is not None and ref is not None and balance < ref,
                "spendableBelowRef": spendable is not None and ref is not None and spendable < ref,
                "reserveBindingAtRef": (
                    balance is not None and ref is not None and spendable is not None
                    and balance >= ref and spendable < ref
                ),
                "spendableToRef": (spendable / ref) if (spendable is not None and ref) else None,
                "later": later,
                "anyLaterSameFamily": any(v is not None for v in later.values()),
                "mechDeferOptCount": len(deferred_opts),
                "deferReasons": [o.get("economyDeferReason") for o in deferred_opts],
            }

            # Run lengths: consecutive decisions with this family deferred.
            rec["familyRunLen"] = {}
            for fam in fams:
                run = active_run[fam]
                if run is None:
                    run = {"match": r["name"], "outcome": outcome,
                           "family": fam, "startSeq": e.get("seq"),
                           "endSeq": e.get("seq"), "decisions": 0,
                           "holdDecisions": 0}
                    active_run[fam] = run
                run["endSeq"] = e.get("seq")
                run["decisions"] += 1
                if is_hold:
                    run["holdDecisions"] += 1
                rec["familyRunLen"][fam] = run["decisions"]

            if any_run is None:
                any_run = {"match": r["name"], "outcome": outcome,
                            "startSeq": e.get("seq"), "endSeq": e.get("seq"),
                            "decisions": 0, "holdDecisions": 0}
            any_run["endSeq"] = e.get("seq")
            any_run["decisions"] += 1
            if is_hold:
                hold_run += 1
                any_run["holdDecisions"] += 1
            else:
                hold_run = 0
            rec["anyRunLen"] = any_run["decisions"]
            rec["holdRunLen"] = hold_run if is_hold else 0

            deferral_decisions.append(rec)
            if is_hold:
                holds.append(rec)
            else:
                nonholds.append(rec)

        for fam in FAMILIES:
            if active_run[fam] is not None:
                episodes.append(active_run[fam])

    # A later accepted same-family order is resolved by matching the event's family.
    for rec in deferral_decisions:
        rec["laterByFamily"] = {}
        for fam in rec["families"]:
            info = rec["later"].get(fam)
            rec["laterByFamily"][fam] = info is not None
        rec["laterAny"] = any(rec["laterByFamily"].values())

    return {
        "arm": arm,
        "matches": len(results),
        "outcomeCounts": dict(Counter(r["result"] for r in results)),
        "deferralDecisions": deferral_decisions,
        "holds": holds,
        "nonholds": nonholds,
        "episodes": episodes,
    }


def summarize_group(recs: list[dict[str, Any]]) -> dict[str, Any]:
    return {
        "n": len(recs),
        "nMatches": len({x["match"] for x in recs}),
        "balance": describe([x["balance"] for x in recs if x["balance"] is not None]),
        "spendable": describe([x["spendable"] for x in recs if x["spendable"] is not None]),
        "referenceCost": describe([x["referenceCost"] for x in recs if x["referenceCost"] is not None]),
        "incomeRate": describe([x["incomeRate"] for x in recs if x["incomeRate"] is not None]),
        "quality": describe([x["quality"] for x in recs if x["quality"] is not None]),
        "baseUnderAttackPct": 100 * sum(1 for x in recs if x["baseUnderAttack"]) / len(recs) if recs else None,
        "qualityBlockedPct": 100 * sum(1 for x in recs if x["qualityBlocked"]) / len(recs) if recs else None,
        "spendableBelowRefPct": 100 * sum(1 for x in recs if x["spendableBelowRef"]) / len(recs) if recs else None,
        "balanceBelowRefPct": 100 * sum(1 for x in recs if x["balanceBelowRef"]) / len(recs) if recs else None,
        "reserveBindingAtRefPct": 100 * sum(1 for x in recs if x["reserveBindingAtRef"]) / len(recs) if recs else None,
        "laterAnyPct": 100 * sum(1 for x in recs if x["laterAny"]) / len(recs) if recs else None,
        "underAttackCount": sum(1 for x in recs if x["baseUnderAttack"]),
    }


def arm_summary(data: dict[str, Any]) -> dict[str, Any]:
    holds = data["holds"]
    all_d = data["deferralDecisions"]
    out: dict[str, Any] = {
        "arm": data["arm"],
        "matches": data["matches"],
        "deferralDecisions": len(all_d),
        "holds": len(holds),
        "nonholds": len(data["nonholds"]),
        "holdPct": 100 * len(holds) / len(all_d) if all_d else None,
        "holdsSummary": summarize_group(holds),
        "allDeferralSummary": summarize_group(all_d),
        "nonholdsSummary": summarize_group(data["nonholds"]),
        "byOutcome": {},
        "holdBySpendableBucket": {},
        "holdByUnderAttack": {},
        "holdByQualityBlocked": {},
        "episodeStats": {},
        "runStats": {},
    }
    for kind in ("win", "loss", "timeout"):
        sub_all = [x for x in all_d if x["outcome"] == kind]
        sub_hold = [x for x in holds if x["outcome"] == kind]
        out["byOutcome"][kind] = {
            "deferralDecisions": len(sub_all),
            "holds": len(sub_hold),
            "holdPct": 100 * len(sub_hold) / len(sub_all) if sub_all else None,
            "holdsSummary": summarize_group(sub_hold),
        }
    labels = ["<0.2x", "0.2-0.5x", "0.5-1x", "1-2x", "2x+"]
    edges = [0.2, 0.5, 1.0, 2.0]
    for rec in holds:
        b = bucket(rec["spendableToRef"], edges, labels)
        out["holdBySpendableBucket"].setdefault(b, []).append(rec)
    out["holdBySpendableBucket"] = {
        b: summarize_group(rs) for b, rs in sorted(out["holdBySpendableBucket"].items())
    }
    for out_key, flag_key in (("holdByUnderAttack", "baseUnderAttack"),
                                  ("holdByQualityBlocked", "qualityBlocked"),
                                  ("holdByReserveBindingAtRef", "reserveBindingAtRef"),
                                  ("holdByLaterAny", "laterAny")):
        target: dict[str, Any] = {}
        out[out_key] = target
        for val in (True, False):
            rs = [x for x in holds if bool(x[flag_key]) is val]
            target[str(val).lower()] = summarize_group(rs)
    eps = data["episodes"]
    out["episodeStats"] = {
        "count": len(eps),
        "decisions": describe([x["decisions"] for x in eps]),
        "holdDecisions": describe([x["holdDecisions"] for x in eps]),
        "holdPct": 100 * sum(x["holdDecisions"] for x in eps) / sum(x["decisions"] for x in eps) if eps else None,
    }
    # Hold streaks: consecutive HOLD-after-deferral decisions in the same match.
    hold_streaks = []
    cur = 0
    prev_match = None
    prev_seq = None
    for rec in all_d:
        if rec["match"] != prev_match or (prev_seq is not None and (rec["seq"] or 0) != prev_seq + 1):
            if cur:
                hold_streaks.append(cur)
            cur = 0
        if rec["isHold"]:
            cur += 1
        else:
            if cur:
                hold_streaks.append(cur)
            cur = 0
        prev_match = rec["match"]
        prev_seq = rec["seq"]
    if cur:
        hold_streaks.append(cur)
    out["runStats"] = {
        "holdStreakLengths": describe(hold_streaks),
        "holdStreakCount": len(hold_streaks),
        "holdStreakLengthDist": dict(Counter(hold_streaks)),
    }
    # Later accepted same-family metrics for holds.
    later_seq_deltas = []
    later_tick_deltas = []
    for rec in holds:
        for fam in rec["families"]:
            info = rec["later"].get(fam)
            if info:
                later_seq_deltas.append(info["seqDelta"])
                later_tick_deltas.append(info["tickDelta"])
    out["laterAccepted"] = {
        "holdDecisionsAnyLater": sum(1 for x in holds if x["laterAny"]),
        "holdDecisionsAnyLaterPct": 100 * sum(1 for x in holds if x["laterAny"]) / len(holds) if holds else None,
        "familyEvents": sum(len(x["families"]) for x in holds),
        "familyEventsLater": len(later_seq_deltas),
        "seqDelta": describe(later_seq_deltas),
        "tickDelta": describe(later_tick_deltas),
        "nextBalanceDelta": describe([x["nextBalanceDelta"] for x in holds if x["nextBalanceDelta"] is not None]),
        "nextBalanceIncreased": sum(1 for x in holds if (x["nextBalanceDelta"] or 0) > 0),
    }
    out["holdReasons"] = dict(Counter(x["holdReason"] for x in holds))
    out["otherFeasibleOptions"] = dict(Counter(
        ",".join(x["otherFeasibleOptions"]) or "none" for x in holds
    ))
    return out


def main():
    control = load_control()
    candidate = load_candidate()
    ctl = collect_arm(control, "control (buildReserveFactor=1.0)")
    cand = collect_arm(candidate, "candidate (buildReserveFactor=0.0)")
    out = {
        "date": datetime.now().isoformat(timespec="seconds"),
        "controlSources": [str(p) for p in CONTROL_FILES],
        "candidateSource": str(CANDIDATE_FILE),
        "control": arm_summary(ctl),
        "candidate": arm_summary(cand),
    }
    OUT_JSON.write_text(json.dumps(out, indent=2), encoding="utf-8")
    print(json.dumps({
        "date": out["date"],
        "control": {k: out["control"][k] for k in ("deferralDecisions", "holds", "holdPct",
                                                   "byOutcome", "holdBySpendableBucket", "laterAccepted",
                                                   "episodeStats", "runStats")},
        "candidate": {k: out["candidate"][k] for k in ("deferralDecisions", "holds", "holdPct",
                                                       "byOutcome", "holdBySpendableBucket", "laterAccepted",
                                                       "episodeStats", "runStats")},
        "json": str(OUT_JSON),
    }, indent=2))


if __name__ == "__main__":
    main()
