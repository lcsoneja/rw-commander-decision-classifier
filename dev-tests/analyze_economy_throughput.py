#!/usr/bin/env python3
"""Measure Phase 3.6 economy-gate construction/production throughput and lost-tempo proxies.

Reads the frozen-jar 50-seed economy benchmark (100 active + 100 observer).
Deferred options in the journal do not carry the exact candidate action/cost, so:
- accepted order credits are exact (chosen option resourceCost);
- deferred credits are labelled proxies (deferred event count or
  lost-deferral-episode count multiplied by the same-family accepted average cost);
- later execution is a same-family accepted order after the deferral episode,
  not proof that the exact deferred order was issued.
"""
import json
import os
import re
import statistics
from collections import Counter

ROOT = r"C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier"
BATCHES = [
    "PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json",
    "PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json",
    "PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json",
]
FAMILIES = ("expand", "produce")


def load_results():
    out = []
    for name in BATCHES:
        with open(os.path.join(ROOT, name), encoding="utf-8") as fh:
            out.extend(json.load(fh)["results"])
    return out


def read_journal(path):
    with open(path, encoding="utf-8") as fh:
        return [json.loads(line) for line in fh if line.strip()]


def chosen_option(entry, fam):
    for o in entry.get("options") or []:
        if o.get("id") == fam:
            return o
    return None


def accepted_type(entry, fam):
    text = ";".join(entry.get("ordersSubmitted") or [])
    if fam == "produce":
        m = re.search(r"action=(u_\w+)", text)
        return m.group(1) if m else "?"
    m = re.search(r"build=(\w+)", text)
    if m:
        return m.group(1)
    if "action=" in text:
        return text.split("action=")[-1].split()[0]
    return "?"


def quantile(values, p):
    if not values:
        return None
    xs = sorted(values)
    return xs[int(round((len(xs) - 1) * p))]


def wilson(w, n):
    if n == 0:
        return None
    z = 1.959963984540054
    p = w / n
    den = 1 + z * z / n
    centre = (p + z * z / (2 * n)) / den
    half = z * ((p * (1 - p) / n + z * z / (4 * n * n)) ** 0.5) / den
    return [round(100 * (centre - half), 2), round(100 * (centre + half), 2)]


def main():
    results = load_results()
    active = [r for r in results if not r["observeOnly"]]
    observer = [r for r in results if r["observeOnly"]]

    accepted_credits = {f: [] for f in FAMILIES}
    accepted_types = {f: Counter() for f in FAMILIES}
    deferred = []
    decisions_with_deferral = []
    episodes = []

    for r in active:
        entries = read_journal(r["journalPath"])
        accepted_seq = {f: [] for f in FAMILIES}
        for e in entries:
            fam = e.get("executed") or e.get("chosen")
            if e.get("orderResult") == "accepted" and fam in FAMILIES:
                opt = chosen_option(e, fam)
                credits = float(((opt or {}).get("resourceCost") or {}).get("credits", 0.0))
                accepted_credits[fam].append(credits)
                accepted_types[fam][accepted_type(e, fam)] += 1
                accepted_seq[fam].append(e.get("seq"))
            defs = []
            for o in e.get("options") or []:
                if not o.get("economyDeferred"):
                    continue
                famo = o.get("id")
                if famo not in FAMILIES:
                    continue
                eco = e.get("economy") or {}
                q = o.get("economyQuality")
                if q is None:
                    q = eco.get("quality")
                minq = eco.get("minQuality", 0.2)
                defs.append(famo)
                deferred.append({
                    "match": r["name"],
                    "seq": e.get("seq"),
                    "tick": e.get("tick"),
                    "family": famo,
                    "quality": q,
                    "minQuality": minq,
                    "qualityBlocked": q is not None and q < minq,
                    "balance": eco.get("balance"),
                    "spendable": eco.get("spendable"),
                    "effectiveReserve": eco.get("effectiveReserve"),
                    "referenceCost": eco.get("referenceCost"),
                    "baseUnderAttack": bool(eco.get("baseUnderAttack")),
                    "chosen": e.get("chosen"),
                    "orderResult": e.get("orderResult"),
                    "matchOutcome": r["result"],
                })
            if defs:
                decisions_with_deferral.append({
                    "match": r["name"],
                    "seq": e.get("seq"),
                    "tick": e.get("tick"),
                    "chosen": e.get("chosen"),
                    "orderResult": e.get("orderResult"),
                    "deferredFamilies": sorted(set(defs)),
                    "matchOutcome": r["result"],
                })
        # Deferral episodes: consecutive decisions where a family is deferred.
        for fam in FAMILIES:
            cur = None
            for e in entries:
                has = any(
                    o.get("economyDeferred") and o.get("id") == fam
                    for o in (e.get("options") or [])
                )
                if has:
                    if cur is None:
                        cur = {
                            "match": r["name"],
                            "family": fam,
                            "startSeq": e.get("seq"),
                            "startTick": e.get("tick"),
                            "endSeq": e.get("seq"),
                            "deferredDecisions": 0,
                            "matchOutcome": r["result"],
                        }
                    cur["endSeq"] = e.get("seq")
                    cur["deferredDecisions"] += 1
                elif cur is not None:
                    cur["recoveredLater"] = any(
                        seq is not None and seq > cur["endSeq"] for seq in accepted_seq[fam]
                    )
                    episodes.append(cur)
                    cur = None
            if cur is not None:
                cur["recoveredLater"] = any(
                    seq is not None and seq > cur["endSeq"] for seq in accepted_seq[fam]
                )
                episodes.append(cur)

    avg_cost = {
        f: (sum(accepted_credits[f]) / len(accepted_credits[f]) if accepted_credits[f] else 0.0)
        for f in FAMILIES
    }
    median_cost = {
        f: (statistics.median(accepted_credits[f]) if accepted_credits[f] else 0.0)
        for f in FAMILIES
    }

    deferred_by_family = {f: [x for x in deferred if x["family"] == f] for f in FAMILIES}
    episodes_by_family = {f: [x for x in episodes if x["family"] == f] for f in FAMILIES}

    accepted_summary = {}
    for f in FAMILIES:
        cs = accepted_credits[f]
        accepted_summary[f] = {
            "acceptedOrders": len(cs),
            "creditsTotal": sum(cs),
            "creditsMean": avg_cost[f],
            "creditsMedian": median_cost[f],
            "creditsMin": min(cs) if cs else None,
            "creditsMax": max(cs) if cs else None,
            "byType": dict(accepted_types[f].most_common()),
        }
    accepted_summary["combined"] = {
        "acceptedOrders": sum(len(accepted_credits[f]) for f in FAMILIES),
        "creditsTotal": sum(sum(accepted_credits[f]) for f in FAMILIES),
        "ordersPerMatch": sum(len(accepted_credits[f]) for f in FAMILIES) / len(active),
        "creditsPerMatch": sum(sum(accepted_credits[f]) for f in FAMILIES) / len(active),
    }

    deferred_summary = {}
    for f in FAMILIES:
        xs = deferred_by_family[f]
        qs = [x["quality"] for x in xs if x["quality"] is not None]
        spends = [x["spendable"] for x in xs if x["spendable"] is not None]
        eps = episodes_by_family[f]
        lost_eps = [x for x in eps if not x["recoveredLater"]]
        rec_eps = [x for x in eps if x["recoveredLater"]]
        deferred_summary[f] = {
            "deferredEvents": len(xs),
            "qualityBlockedEvents": sum(1 for x in xs if x["qualityBlocked"]),
            "reserveBlockedEvents": sum(1 for x in xs if not x["qualityBlocked"]),
            "qualityBins": {
                "<0.05": sum(1 for q in qs if q < 0.05),
                "0.05-0.10": sum(1 for q in qs if 0.05 <= q < 0.10),
                "0.10-0.20": sum(1 for q in qs if 0.10 <= q < 0.20),
                ">=0.20": sum(1 for q in qs if q >= 0.20),
            },
            "qualityMedian": statistics.median(qs) if qs else None,
            "spendableMedian": statistics.median(spends) if spends else None,
            "spendableMax": max(spends) if spends else None,
            "episodes": len(eps),
            "recoveredEpisodes": len(rec_eps),
            "lostEpisodes": len(lost_eps),
            "lostEpisodeDeferredDecisions": sum(x["deferredDecisions"] for x in lost_eps),
            "proxyCreditsPerEventAvg": len(xs) * avg_cost[f],
            "proxyCreditsLostEpisodesAvg": len(lost_eps) * avg_cost[f],
            "proxyCreditsLostEpisodesMedian": len(lost_eps) * median_cost[f],
        }

    # Event-level later-accepted flag (strictly later seq, same family).
    for r in active:
        entries = read_journal(r["journalPath"])
        accepted_seq = {
            f: [e.get("seq") for e in entries
                if e.get("orderResult") == "accepted" and (e.get("executed") or e.get("chosen")) == f]
            for f in FAMILIES
        }
        for x in deferred:
            if x["match"] != r["name"]:
                continue
            x["laterSameFamilyAccepted"] = any(
                s is not None and s > (x["seq"] or 0) for s in accepted_seq[x["family"]]
            )

    total_deferred = len(deferred)
    total_later = sum(1 for x in deferred if x.get("laterSameFamilyAccepted"))
    deferred_summary["combined"] = {
        "deferredEvents": total_deferred,
        "laterSameFamilyAcceptedEvents": total_later,
        "neverLaterSameFamilyAcceptedEvents": total_deferred - total_later,
        "neverLaterPct": (100.0 * (total_deferred - total_later) / total_deferred) if total_deferred else None,
        "episodes": len(episodes),
        "recoveredEpisodes": sum(1 for x in episodes if x["recoveredLater"]),
        "lostEpisodes": sum(1 for x in episodes if not x["recoveredLater"]),
        "proxyCreditsPerEventAvg": sum(
            len(deferred_by_family[f]) * avg_cost[f] for f in FAMILIES
        ),
        "proxyCreditsLostEpisodesAvg": sum(
            sum(1 for x in episodes_by_family[f] if not x["recoveredLater"]) * avg_cost[f]
            for f in FAMILIES
        ),
        "proxyCreditsLostEpisodesMedian": sum(
            sum(1 for x in episodes_by_family[f] if not x["recoveredLater"]) * median_cost[f]
            for f in FAMILIES
        ),
    }

    chosen_on_deferral = Counter(
        (x["chosen"], x["orderResult"]) for x in decisions_with_deferral
    )
    chosen_no_hold = sum(
        1 for x in decisions_with_deferral if x["chosen"] != "hold"
    )

    # Threshold simulation. Candidate option costs are not logged, so use typical accepted
    # costs (700 expand / 500 produce) and alternative cost assumptions. Also respects that
    # events with baseUnderAttack=true already have defenseReserve (currently 0), so lowering
    # construction reserve cannot unlock them. 'newly' = passes candidate but not baseline
    # under the same assumed cost.
    def sim_pass(eco, fam, costs, build_factor, minq):
        ref = float(eco.get("referenceCost") or 500.0)
        construction = ref * (0.5 + build_factor)
        defense = max(0.0, construction - ref * 1.5)
        eff = defense if eco.get("baseUnderAttack") else construction
        bal = float(eco.get("balance") or 0.0)
        q = max(0.0, min(1.0, (bal - eff) / max(1e-9, ref)))
        spendable = max(0.0, bal - eff)
        return q >= minq and spendable >= costs[fam]

    cost_sets = {
        "typical_700_500": {"expand": 700.0, "produce": 500.0},
        "high_700_700": {"expand": 700.0, "produce": 700.0},
        "low_350_250": {"expand": 350.0, "produce": 250.0},
        "meanAccepted": avg_cost,
    }
    candidates = [
        ("baseline_build1.0_minQ0.20", 1.0, 0.20),
        ("build0.5_minQ0.20", 0.5, 0.20),
        ("build0.25_minQ0.20", 0.25, 0.20),
        ("build0.0_minQ0.20", 0.0, 0.20),
        ("build1.0_minQ0.10", 1.0, 0.10),
        ("build1.0_minQ0.0", 1.0, 0.0),
        ("build0.0_minQ0.0", 0.0, 0.0),
    ]
    sensitivity = {}
    for cname, costs in cost_sets.items():
        old_pass = [sim_pass(x, x["family"], costs, 1.0, 0.20) for x in deferred]
        per = {}
        for label, build_factor, minq in candidates:
            new_pass = [sim_pass(x, x["family"], costs, build_factor, minq) for x in deferred]
            by = {"expand": 0, "produce": 0}
            for x, o, n in zip(deferred, old_pass, new_pass, strict=True):
                if n and not o:
                    by[x["family"]] += 1
            per[label] = {
                "passCount": sum(new_pass),
                "newlyUnlocked": sum(1 for o, n in zip(old_pass, new_pass, strict=True) if n and not o),
                "newlyUnlockedByFamily": by,
            }
        sensitivity[cname] = per

    observer_deferred = Counter()
    for r in observer:
        for e in read_journal(r["journalPath"]):
            for o in e.get("options") or []:
                if o.get("economyDeferred") and o.get("id") in FAMILIES:
                    observer_deferred[o.get("id")] += 1

    out = {
        "definition": {
            "activeMatches": len(active),
            "observerMatches": len(observer),
            "acceptedThroughput": "accepted expand/produce orders and their chosen-option credits",
            "deferred": "option-events where economyDeferred=true; an option can be deferred repeatedly",
            "episode": "consecutive decisions with the same family deferred; recovered if a later same-family order is accepted",
            "proxyCredits": "deferred events/episodes multiplied by same-family accepted mean (or median) cost; candidate cost is not logged",
            "limitations": "engine global seed uncontrolled; no causal inference; exact deferred action identity not logged",
        },
        "matches": {
            "active": len(active),
            "observer": len(observer),
            "activeOutcomes": dict(Counter(r["result"] for r in active)),
            "observerOutcomes": dict(Counter(r["result"] for r in observer)),
        },
        "acceptedThroughput": accepted_summary,
        "deferred": deferred_summary,
        "deferredByChosenAction": {
            f"{k[0]} / {k[1]}": v for k, v in chosen_on_deferral.most_common()
        },
        "deferralDecisions": {
            "total": len(decisions_with_deferral),
            "chosenNonHold": chosen_no_hold,
            "chosenHold": len(decisions_with_deferral) - chosen_no_hold,
            "holdPct": round(100.0 * (len(decisions_with_deferral) - chosen_no_hold) / len(decisions_with_deferral), 2)
            if decisions_with_deferral else None,
        },
        "observerDeferredEvents": dict(observer_deferred),
        "thresholdSimulation": sensitivity,
    }
    print(json.dumps(out, indent=1))


if __name__ == "__main__":
    main()
