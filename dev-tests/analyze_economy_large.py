#!/usr/bin/env python3
"""Analyze the frozen-jar 50-seed Phase 3.6 economy benchmark.

Reads the three combined batch JSONs and the decision journals under dev-tests/ab-runs.
Answers:
  - active/observer outcomes with 95% Wilson CIs
  - whether deferred expansion/production decisions were later performed
  - correlation between economy-gate deferrals/quality and losses
"""
import glob
import json
import math
import os
import re
from collections import Counter, defaultdict

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
BATCHES = [f"PHASE36_ECONOMY_LARGE_BATCH{i}_RESULTS.json" for i in (1, 2, 3)]


def wilson(w, n, z=1.959963984540054):
    if n == 0:
        return [0.0, 0.0]
    p = w / n
    den = 1 + z * z / n
    c = (p + z * z / (2 * n)) / den
    h = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / den
    return [max(0.0, c - h), min(1.0, c + h)]


def outcome_kind(result):
    if result == "commander-team win":
        return "win"
    if result == "commander-team loss":
        return "loss"
    return "unknown"


def load_results():
    all_results = []
    for name in BATCHES:
        with open(os.path.join(ROOT, name), encoding="utf-8") as fh:
            all_results.extend(json.load(fh)["results"])
    return all_results


def read_journal(path):
    entries = []
    with open(path, encoding="utf-8") as fh:
        for line in fh:
            if line.strip():
                entries.append(json.loads(line))
    return entries


def analyze_match(result):
    entries = read_journal(result["journalPath"])
    family_deferred = {"expand": 0, "produce": 0}
    other_deferred = Counter()
    deferred_events = []
    accepted_family = {"expand": [], "produce": []}
    qualities = []
    levels = Counter()
    defer_decisions = 0
    for e in entries:
        econ = e.get("economy") or {}
        if "quality" in econ:
            qualities.append(float(econ["quality"]))
        levels[econ.get("level", "unknown")] += 1
        options = e.get("options") or []
        deferred_opts = [o for o in options if o.get("economyDeferred")]
        if deferred_opts:
            defer_decisions += 1
        for o in deferred_opts:
            fam = o.get("id")
            if fam in family_deferred:
                family_deferred[fam] += 1
            else:
                other_deferred[str(fam)] += 1
            q = o.get("economyQuality")
            if q is None:
                q = (e.get("economy") or {}).get("quality")
            min_q = (e.get("economy") or {}).get("minQuality", 0.2)
            deferred_events.append({
                "seq": e.get("seq"),
                "tick": e.get("tick"),
                "family": fam,
                "quality": q,
                "qualityBlocked": q is not None and q < min_q,
                "reason": o.get("economyDeferReason", ""),
            })
        if e.get("orderResult") == "accepted":
            ex = e.get("executed") or e.get("chosen")
            if ex in accepted_family:
                accepted_family[ex].append({
                    "seq": e.get("seq"),
                    "tick": e.get("tick"),
                    "orders": e.get("ordersSubmitted") or [],
                })
    # For each deferral event: was a later accepted order of the same family executed?
    event_outcomes = []
    for ev in deferred_events:
        fam = ev["family"]
        later = [a for a in accepted_family.get(fam, []) if (a["seq"] or 0) > (ev["seq"] or 0)]
        has_later_decision = any((e.get("seq") or 0) > (ev["seq"] or 0) for e in entries)
        event_outcomes.append({
            **ev,
            "laterDecisionExists": has_later_decision,
            "laterSameFamilyAccepted": bool(later),
            "laterSameFamilyAcceptedCount": len(later),
            "laterSameFamilyFirstTick": later[0]["tick"] if later else None,
        })
    return {
        "name": result["name"],
        "seed": result["seed"],
        "observeOnly": result["observeOnly"],
        "targetTeam": result["targetTeam"],
        "outcome": outcome_kind(result["result"]),
        "result": result["result"],
        "decisions": len(entries),
        "durationTicks": result["durationTicks"],
        "qualities": qualities,
        "qualityMean": sum(qualities) / len(qualities) if qualities else None,
        "qualityMin": min(qualities) if qualities else None,
        "levels": dict(levels),
        "deferDecisions": defer_decisions,
        "deferredByFamily": family_deferred,
        "otherDeferred": dict(other_deferred),
        "acceptedByFamily": {k: len(v) for k, v in accepted_family.items()},
        "deferredEvents": event_outcomes,
    }


def summarize_matches(matches):
    out = {}
    for arm, obs in (("active", False), ("observer", True)):
        ms = [m for m in matches if m["observeOnly"] == obs]
        outcomes = Counter(m["outcome"] for m in ms)
        w, l, u = outcomes.get("win", 0), outcomes.get("loss", 0), outcomes.get("unknown", 0)
        dec = w + l
        decisions = sum(m["decisions"] for m in ms)
        # deferred event totals & later performed
        events = [ev for m in ms for ev in m["deferredEvents"]]
        event_performed = sum(1 for ev in events if ev["laterSameFamilyAccepted"])
        event_with_later = [ev for ev in events if ev["laterDecisionExists"]]
        by_family = {}
        for fam in ("expand", "produce"):
            fev = [ev for ev in events if ev["family"] == fam]
            fev_later = [ev for ev in fev if ev["laterDecisionExists"]]
            by_family[fam] = {
                "deferredEvents": len(fev),
                "qualityBlocked": sum(1 for ev in fev if ev["qualityBlocked"]),
                "reserveBlocked": sum(1 for ev in fev if not ev["qualityBlocked"]),
                "withLaterDecision": len(fev_later),
                "laterSameFamilyAcceptedEvents": sum(1 for ev in fev if ev["laterSameFamilyAccepted"]),
                "laterSameFamilyAcceptedEventsAmongWithLaterDecision": sum(1 for ev in fev_later if ev["laterSameFamilyAccepted"]),
                "noLaterSameFamilyAcceptedEvents": sum(1 for ev in fev if not ev["laterSameFamilyAccepted"]),
                "matchesWithAnyDeferral": sum(1 for m in ms if m["deferredByFamily"][fam] > 0),
                "matchesWithLaterSameFamilyAccepted": sum(1 for m in ms if m["deferredByFamily"][fam] > 0 and any(ev["family"] == fam and ev["laterSameFamilyAccepted"] for ev in m["deferredEvents"])),
                "matchesWithDeferralAndNoLaterSameFamilyAccepted": sum(1 for m in ms if m["deferredByFamily"][fam] > 0 and not any(ev["family"] == fam and ev["laterSameFamilyAccepted"] for ev in m["deferredEvents"])),
            }
        # per outcome group
        group_stats = {}
        for kind in ("win", "loss", "unknown"):
            g = [m for m in ms if m["outcome"] == kind]
            if not g:
                group_stats[kind] = {"n": 0}
                continue
            defs = [sum(m["deferredByFamily"].values()) for m in g]
            qmeans = [m["qualityMean"] for m in g if m["qualityMean"] is not None]
            group_stats[kind] = {
                "n": len(g),
                "deferEvents": sum(defs),
                "deferEventsMean": sum(defs) / len(defs),
                "deferEventsMedian": sorted(defs)[len(defs) // 2],
                "deferEventsMin": min(defs),
                "deferEventsMax": max(defs),
                "deferDecisions": sum(m["deferDecisions"] for m in g),
                "qualityMean": sum(qmeans) / len(qmeans) if qmeans else None,
                "qualityMin": min((m["qualityMin"] for m in g if m["qualityMin"] is not None), default=None),
                "matchesWithAnyDeferral": sum(1 for d in defs if d > 0),
                "matchesWithDeferralAndLoss": sum(1 for d in defs if d > 0) if kind == "loss" else None,
            }
        out[arm] = {
            "n": len(ms),
            "outcomes": {"win": w, "loss": l, "unknown": u},
            "decided": w,
            "decidedDen": dec,
            "decidedPct": 100 * w / dec if dec else None,
            "decidedCi": [100 * x for x in wilson(w, dec)],
            "winsharePct": 100 * w / len(ms) if ms else None,
            "winshareCi": [100 * x for x in wilson(w, len(ms))],
            "decisions": decisions,
            "deferEvents": len(events),
            "deferEventsLaterSameFamilyAccepted": event_performed,
            "deferEventsWithLaterDecision": len(event_with_later),
            "deferEventsWithLaterDecisionAndLaterAccepted": sum(1 for ev in event_with_later if ev["laterSameFamilyAccepted"]),
            "byFamily": by_family,
            "groupStats": group_stats,
        }
    return out


def correlations(matches):
    from scipy.stats import fisher_exact, mannwhitneyu, spearmanr, pointbiserialr
    out = {}
    for arm, obs in (("active", False), ("observer", True)):
        ms = [m for m in matches if m["observeOnly"] == obs]
        decided = [m for m in ms if m["outcome"] in ("win", "loss")]
        wins = [m for m in decided if m["outcome"] == "win"]
        losses = [m for m in decided if m["outcome"] == "loss"]
        def defs(m):
            return sum(m["deferredByFamily"].values())
        dw = [defs(m) for m in wins]
        dl = [defs(m) for m in losses]
        qw = [m["qualityMean"] for m in wins if m["qualityMean"] is not None]
        ql = [m["qualityMean"] for m in losses if m["qualityMean"] is not None]
        res = {}
        # any deferral vs loss (among decided)
        any_def_win = sum(1 for m in wins if defs(m) > 0)
        any_def_loss = sum(1 for m in losses if defs(m) > 0)
        no_def_win = len(wins) - any_def_win
        no_def_loss = len(losses) - any_def_loss
        _, any_def_p = fisher_exact([[any_def_win, no_def_win], [any_def_loss, no_def_loss]]) if (any_def_win + any_def_loss) > 0 else (0.0, None)
        res["anyDeferralVsLoss"] = {
            "winAnyDeferral": any_def_win, "winNoDeferral": no_def_win,
            "lossAnyDeferral": any_def_loss, "lossNoDeferral": no_def_loss,
            "fisherP": any_def_p,
        }
        # median split on deferral events among decided
        all_defs = sorted(defs(m) for m in decided)
        med = all_defs[len(all_defs) // 2] if all_defs else 0
        high_w = sum(1 for m in wins if defs(m) >= med)
        low_w = len(wins) - high_w
        high_l = sum(1 for m in losses if defs(m) >= med)
        low_l = len(losses) - high_l
        _, med_p = fisher_exact([[high_w, low_w], [high_l, low_l]]) if (high_w + high_l) > 0 else (0.0, None)
        res["medianSplit"] = {
            "median": med, "winHigh": high_w, "winLow": low_w,
            "lossHigh": high_l, "lossLow": low_l,
            "fisherP": med_p,
        }
        if dw and dl:
            _, mw_p = mannwhitneyu(dw, dl, alternative="two-sided")
            res["deferralsWinsVsLosses"] = {
                "winsMean": sum(dw) / len(dw), "winsMedian": sorted(dw)[len(dw) // 2],
                "lossesMean": sum(dl) / len(dl), "lossesMedian": sorted(dl)[len(dl) // 2],
                "mannWhitneyP": mw_p,
            }
        if qw and ql:
            _, mw_p = mannwhitneyu(qw, ql, alternative="two-sided")
            res["qualityWinsVsLosses"] = {
                "winsMean": sum(qw) / len(qw), "winsMedian": sorted(qw)[len(qw) // 2],
                "lossesMean": sum(ql) / len(ql), "lossesMedian": sorted(ql)[len(ql) // 2],
                "mannWhitneyP": mw_p,
            }
        # correlations: win indicator (win=1, loss=0) vs defs and quality
        y = [1 if m["outcome"] == "win" else 0 for m in decided]
        x_def = [defs(m) for m in decided]
        x_q = [m["qualityMean"] for m in decided]
        if len(set(y)) > 1 and len(set(x_def)) > 1:
            sp_r, sp_p = spearmanr(x_def, y)
            pb_r, pb_p = pointbiserialr(y, x_def)
            res["deferralsVsWin"] = {"spearmanRho": float(sp_r), "spearmanP": float(sp_p),
                                       "pointBiserialR": float(pb_r), "pointBiserialP": float(pb_p)}
        if len(set(y)) > 1 and len(set(x_q)) > 1:
            sp_r, sp_p = spearmanr(x_q, y)
            pb_r, pb_p = pointbiserialr(y, x_q)
            res["qualityVsWin"] = {"spearmanRho": float(sp_r), "spearmanP": float(sp_p),
                                     "pointBiserialR": float(pb_r), "pointBiserialP": float(pb_p)}
        out[arm] = res
    return out


def main():
    results = load_results()
    matches = [analyze_match(r) for r in results]
    summary = summarize_matches(matches)
    corr = correlations(matches)
    # The earlier 24-match official run was preserved under ab-runs-phase36-baseline.
    with open(os.path.join(ROOT, "PHASE36_ECONOMY_RESULTS.json"), encoding="utf-8") as fh:
        base_results = json.load(fh)["results"]
    mapped_base = []
    for r in base_results:
        r = dict(r)
        p = r["journalPath"].replace("dev-tests\\ab-runs\\", "dev-tests\\ab-runs-phase36-baseline\\").replace(
            "dev-tests/ab-runs/", "dev-tests/ab-runs-phase36-baseline/")
        r["journalPath"] = p
        mapped_base.append(r)
    baseline24 = summarize_matches([analyze_match(r) for r in mapped_base])
    # cross-check total deferrals against report lines
    report_deferred = {"active": {"expansion": 0, "production": 0}, "observer": {"expansion": 0, "production": 0}}
    for r in results:
        arm = "observer" if r["observeOnly"] else "active"
        txt = open(r["reportPath"], encoding="utf-8", errors="ignore").read()
        for label, key in (("deferred expansions", "expansion"), ("deferred production", "production")):
            m = re.search(r"^" + label + r": (\d+)", txt, re.M)
            if m:
                report_deferred[arm][key] += int(m.group(1))
    out = {
        "totalMatches": len(matches),
        "summary": summary,
        "baseline24": baseline24,
        "correlations": corr,
        "reportDeferredTotals": report_deferred,
    }
    with open(os.path.join(ROOT, "PHASE36_ECONOMY_LARGE_ANALYSIS.json"), "w", encoding="utf-8") as fh:
        json.dump(out, fh, indent=1)
    print(json.dumps(out, indent=1))


if __name__ == "__main__":
    main()
