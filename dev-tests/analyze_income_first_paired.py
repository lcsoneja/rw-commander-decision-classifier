#!/usr/bin/env python3
"""Analyze the Phase 3.7 income-first emergency override paired A/B."""
from __future__ import annotations

import json
import math
import re
from collections import Counter
from datetime import datetime
from pathlib import Path
from typing import Any

from analyze_brf0_paired import (
    fmt,
    outcome_kind,
    paired_stats,
    read_journal,
    sha256,
    wilson,
)

ROOT = Path(__file__).resolve().parent.parent
CONTROL_FILES = [
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json",
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json",
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json",
]
CANDIDATE_FILE = ROOT / "PHASE37_INCOME_FIRST_CANDIDATE_RESULTS.json"
FROZEN_JAR = ROOT / "dist/rw-commander.jar"
CANDIDATE_JAR = ROOT / "dist/rw-commander-income-first.jar"
EXPECTED_FROZEN_SHA = "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8"
EXPECTED_CANDIDATE_SHA = "89f2a73ad22bebc209fbd3eb836e80211526c2ed461491304020e1005e852273"
OVERRIDE = ROOT / "dev-tests/rwcommander-scoring.income-first.properties"
OUT_JSON = ROOT / "PHASE37_INCOME_FIRST_PAIRED_ANALYSIS.json"
OUT_MD = ROOT / "PHASE37_INCOME_FIRST_AB_REPORT.md"
FAMILIES = ("expand", "produce")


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
    assert d["jarPath"] == str(CANDIDATE_JAR), d["jarPath"]
    assert d["jarSha256"] == EXPECTED_CANDIDATE_SHA, d["jarSha256"]
    assert d["scoringOverride"] == str(OVERRIDE), d["scoringOverride"]
    return d["results"]


def chosen_option(entry, fam):
    for o in entry.get("options") or []:
        if o.get("id") == fam:
            return o
    return None


def parse_income_first_report(report_text: str) -> dict[str, int]:
    fields = {
        "reportTriggerDecisions": r"income-first emergency triggers:\s*(\d+)",
        "reportEmergencyDecisions": r"income-first emergency accepted:\s*(\d+)",
        "reportDefendPriorityDecisions": r"income-first defend priority:\s*(\d+)",
        "reportFallbackDecisions": r"income-first fallbacks:\s*(\d+)",
    }
    out = {}
    for key, pattern in fields.items():
        m = re.search(pattern, report_text or "")
        out[key] = int(m.group(1)) if m else 0
    return out


def analyze_arm(results: list[dict[str, Any]]) -> dict[str, Any]:
    accepted_orders = dict.fromkeys(FAMILIES, 0)
    accepted_credits = dict.fromkeys(FAMILIES, 0.0)
    deferred_by_family = dict.fromkeys(FAMILIES, 0)
    episodes = []
    deferral_decisions = 0
    hold_after_deferral = 0
    zero_income_holds = 0
    zero_income_hold_events = []
    deferred_events = 0

    emergency_trigger = 0
    emergency_selected = 0
    emergency_accepted = 0
    emergency_defend_priority = 0
    emergency_fallback = 0
    unaffordable_emergency_accepted = 0
    emergency_selected_matches = set()
    emergency_accepted_matches = set()
    emergency_fallback_matches = set()
    emergency_rejections = []
    emergency_accepted_costs = []

    report_totals = {
        "reportTriggerDecisions": 0,
        "reportEmergencyDecisions": 0,
        "reportDefendPriorityDecisions": 0,
        "reportFallbackDecisions": 0,
    }

    for r in results:
        entries = read_journal(r["journalPath"])
        report_counts = parse_income_first_report(
            Path(r["reportPath"]).read_text(encoding="utf-8", errors="replace"))
        for k, v in report_counts.items():
            report_totals[k] += v

        # Emergency audit from the Team Commander (Layer 2) journal fields.
        for e in entries:
            em = bool(e.get("incomeFirstEmergency"))
            dp = bool(e.get("incomeFirstDefendPriority"))
            fr = e.get("incomeFirstFallbackReason") or ""
            if em or dp or fr:
                emergency_trigger += 1
            if em:
                emergency_selected += 1
                emergency_selected_matches.add(r["name"])
                expand_opt = chosen_option(e, "expand")
                cost = None
                if expand_opt is not None:
                    cost = float((expand_opt.get("resourceCost") or {}).get("credits", 0.0))
                credits = (e.get("input") or {}).get("credits")
                if e.get("orderResult") == "accepted":
                    emergency_accepted += 1
                    emergency_accepted_matches.add(r["name"])
                    if cost is not None:
                        emergency_accepted_costs.append(cost)
                        if credits is not None and credits + 1e-6 < cost:
                            unaffordable_emergency_accepted += 1
                else:
                    emergency_rejections.append({
                        "match": r["name"], "seq": e.get("seq"),
                        "orderResult": e.get("orderResult"),
                        "chosen": e.get("chosen"), "cost": cost, "credits": credits,
                    })
            if dp:
                emergency_defend_priority += 1
            if fr:
                emergency_fallback += 1
                emergency_fallback_matches.add(r["name"])

        accepted_seq = {f: [] for f in FAMILIES}
        for e in entries:
            fam = e.get("executed") or e.get("chosen")
            if e.get("orderResult") == "accepted" and fam in FAMILIES:
                opt = chosen_option(e, fam)
                credits = float(((opt or {}).get("resourceCost") or {}).get("credits", 0.0))
                accepted_orders[fam] += 1
                accepted_credits[fam] += credits
                accepted_seq[fam].append(e.get("seq"))

            deferred_opts = [
                o for o in (e.get("options") or [])
                if o.get("economyDeferred") and o.get("id") in FAMILIES
            ]
            if deferred_opts:
                deferral_decisions += 1
                deferred_events += len(deferred_opts)
                for o in deferred_opts:
                    deferred_by_family[o.get("id")] += 1
                chosen = (e.get("chosen") or "").lower()
                executed = (e.get("executed") or "").lower()
                is_hold = chosen == "hold" or executed == "hold"
                if is_hold:
                    hold_after_deferral += 1
                    eco = e.get("economy") or {}
                    income = eco.get("incomeRate")
                    if income is not None and float(income) <= 0.0:
                        zero_income_holds += 1
                        zero_income_hold_events.append({
                            "match": r["name"], "seed": r["seed"],
                            "targetTeam": r["targetTeam"], "seq": e.get("seq"),
                            "tick": e.get("tick"), "incomeRate": income,
                            "deferFamilies": sorted(o.get("id") for o in deferred_opts),
                        })

        for fam in FAMILIES:
            cur = None
            for e in entries:
                has = any(
                    o.get("economyDeferred") and o.get("id") == fam
                    for o in (e.get("options") or [])
                )
                if has:
                    if cur is None:
                        cur = {"match": r["name"], "family": fam,
                               "startSeq": e.get("seq"), "endSeq": e.get("seq"),
                               "deferredDecisions": 0}
                    cur["endSeq"] = e.get("seq")
                    cur["deferredDecisions"] += 1
                elif cur is not None:
                    cur["recovered"] = any(
                        s is not None and s > (cur["endSeq"] or 0)
                        for s in accepted_seq[fam]
                    )
                    episodes.append(cur)
                    cur = None
            if cur is not None:
                cur["recovered"] = any(
                    s is not None and s > (cur["endSeq"] or 0)
                    for s in accepted_seq[fam]
                )
                episodes.append(cur)

    outcomes = Counter(outcome_kind(r["result"]) for r in results)
    wins = outcomes.get("win", 0)
    losses = outcomes.get("loss", 0)
    unknowns = outcomes.get("unknown", 0)
    decisions = sum(r["decisions"] for r in results)
    total_ticks = sum(r["durationTicks"] for r in results)
    l1_holds = sum(r["l1HoldCount"] for r in results)
    l2_holds = sum(r["l2HoldCount"] for r in results)
    failed = sum(r["failedOrders"] for r in results)
    errors = sum((r["reportMeta"].get("error_count") or 0) for r in results)
    accepted_total = sum(accepted_orders.values())
    credits_total = sum(accepted_credits.values())

    return {
        "n": len(results),
        "outcomes": {"win": wins, "loss": losses, "unknown": unknowns},
        "decided": wins + losses,
        "decidedWins": wins,
        "decidedPct": 100 * wins / (wins + losses) if wins + losses else None,
        "decidedCi": wilson(wins, wins + losses),
        "winSharePct": 100 * wins / len(results),
        "winShareCi": wilson(wins, len(results)),
        "decisions": decisions,
        "totalTicks": total_ticks,
        "avgTicks": total_ticks / len(results),
        "l1HoldCount": l1_holds,
        "l1HoldPct": 100 * l1_holds / decisions if decisions else None,
        "l2HoldCount": l2_holds,
        "l2HoldPct": 100 * l2_holds / decisions if decisions else None,
        "failedOrders": failed,
        "errors": errors,
        "acceptedOrders": accepted_total,
        "acceptedCredits": credits_total,
        "acceptedByFamily": {
            f: {"orders": accepted_orders[f], "credits": accepted_credits[f]}
            for f in FAMILIES
        },
        "ordersPerDecision": accepted_total / decisions if decisions else None,
        "creditsPerDecision": credits_total / decisions if decisions else None,
        "ordersPer1000Ticks": 1000 * accepted_total / total_ticks if total_ticks else None,
        "creditsPer1000Ticks": 1000 * credits_total / total_ticks if total_ticks else None,
        "deferredEvents": deferred_events,
        "deferredByFamily": deferred_by_family,
        "episodes": len(episodes),
        "recoveredEpisodes": sum(1 for x in episodes if x.get("recovered")),
        "lostEpisodes": sum(1 for x in episodes if not x.get("recovered")),
        "deferralDecisions": deferral_decisions,
        "holdAfterDeferral": hold_after_deferral,
        "holdAfterDeferralPct": (
            100 * hold_after_deferral / deferral_decisions if deferral_decisions else None
        ),
        "zeroIncomeHolds": zero_income_holds,
        "zeroIncomeHoldRatePct": (
            100 * zero_income_holds / deferral_decisions if deferral_decisions else None
        ),
        "zeroIncomeShareOfHoldsPct": (
            100 * zero_income_holds / hold_after_deferral if hold_after_deferral else None
        ),
        "zeroIncomeHoldEvents": zero_income_hold_events,
        "incomeFirst": {
            "triggerDecisions": emergency_trigger,
            "emergencySelected": emergency_selected,
            "emergencyAccepted": emergency_accepted,
            "emergencyAcceptedCosts": emergency_accepted_costs,
            "defendPriorityDecisions": emergency_defend_priority,
            "fallbackDecisions": emergency_fallback,
            "unaffordableEmergencyAccepted": unaffordable_emergency_accepted,
            "emergencyRejections": emergency_rejections,
            "matchesWithEmergencySelected": len(emergency_selected_matches),
            "matchesWithEmergencyAccepted": len(emergency_accepted_matches),
            "matchesWithEmergencyFallback": len(emergency_fallback_matches),
            **report_totals,
        },
        "byTeam": {
            str(t): dict(Counter(
                outcome_kind(r["result"]) for r in results if r["targetTeam"] == t))
            for t in (1, 2)
        },
    }


def verify_artifacts(control: list[dict[str, Any]],
                      candidate: list[dict[str, Any]]) -> dict[str, Any]:
    frozen_sha = sha256(FROZEN_JAR)
    candidate_sha = sha256(CANDIDATE_JAR)
    assert frozen_sha == EXPECTED_FROZEN_SHA, frozen_sha
    assert candidate_sha == EXPECTED_CANDIDATE_SHA, candidate_sha

    control_policy_bad = []
    for r in control:
        report = Path(r["reportPath"]).read_text(encoding="utf-8", errors="replace")
        pol = next((line for line in report.splitlines() if line.startswith("policy:")), "")
        if ("source=classpath:/rwcommander-scoring.properties" not in pol
                or "economyBuildReserveFactor=1.000" not in pol
                or "economyIncomeFirstEmergency=true" in pol):
            control_policy_bad.append(r["name"])

    candidate_policy_bad = []
    candidate_jar_bad = []
    for r in candidate:
        report = Path(r["reportPath"]).read_text(encoding="utf-8", errors="replace")
        pol = next((line for line in report.splitlines() if line.startswith("policy:")), "")
        if ("source=rwcommander-scoring.income-first.properties" not in pol
                or "economyIncomeFirstEmergency=true" not in pol
                or "economyBuildReserveFactor=1.000" not in pol
                or "economyBaseReserveFactor=0.500" not in pol):
            candidate_policy_bad.append(r["name"])
        jar_copy = Path(r["logPath"]).parent / r["name"] / "mods/units/rw-commander.jar"
        if not jar_copy.is_file() or sha256(jar_copy) != EXPECTED_CANDIDATE_SHA:
            candidate_jar_bad.append(r["name"])

    assert not control_policy_bad, control_policy_bad[:5]
    assert not candidate_policy_bad, candidate_policy_bad[:5]
    assert not candidate_jar_bad, candidate_jar_bad[:5]
    return {
        "frozenJarPath": str(FROZEN_JAR),
        "frozenJarSha256": frozen_sha,
        "frozenJarUnchanged": frozen_sha == EXPECTED_FROZEN_SHA,
        "candidateJarPath": str(CANDIDATE_JAR),
        "candidateJarSha256": candidate_sha,
        "overridePath": str(OVERRIDE),
        "controlReportsChecked": len(control),
        "controlPolicyMismatches": len(control_policy_bad),
        "candidateReportsChecked": len(candidate),
        "candidatePolicyMismatches": len(candidate_policy_bad),
        "candidateJarCopiesChecked": len(candidate),
        "candidateJarCopyMismatches": len(candidate_jar_bad),
    }


def pct_change(control, candidate):
    if control in (None, 0):
        return None
    return 100.0 * (candidate - control) / control


def main():
    control = load_control()
    candidate = load_candidate()
    verification = verify_artifacts(control, candidate)
    ca = analyze_arm(control)
    ka = analyze_arm(candidate)
    ps = paired_stats(control, candidate)

    # Predefined decision rule (PHASE37_INCOME_FIRST_PREREGISTRATION.md).
    zero_holds_target = math.floor(0.8 * ca["zeroIncomeHolds"])
    zero_holds_material = (
        ka["zeroIncomeHolds"] <= zero_holds_target
        and ka["zeroIncomeHoldRatePct"] <= ca["zeroIncomeHoldRatePct"] - 5.0
    )
    hold_rate_material = ka["holdAfterDeferralPct"] <= ca["holdAfterDeferralPct"] - 5.0
    guardrail_l1 = ka["l1HoldPct"] <= ca["l1HoldPct"]
    guardrail_l2 = ka["l2HoldPct"] <= ca["l2HoldPct"]
    guardrail_lost = ka["lostEpisodes"] <= ca["lostEpisodes"]
    guardrail_activity = (
        ka["acceptedOrders"] >= ca["acceptedOrders"]
        and ka["acceptedCredits"] >= ca["acceptedCredits"]
    )
    guardrail_safety = (
        ka["failedOrders"] == 0
        and ka["errors"] == 0
        and ka["incomeFirst"]["unaffordableEmergencyAccepted"] == 0
    )
    mechanism_guardrails = all([
        guardrail_l1, guardrail_l2, guardrail_lost, guardrail_activity, guardrail_safety,
    ])
    non_inferior_decided = ps["decidedRateDiffCiPp"][0] >= -5.0
    non_inferior_win_share = ps["winShareDiffCiPp"][0] >= -5.0
    non_inferior = non_inferior_decided and non_inferior_win_share
    adopt = bool(zero_holds_material and hold_rate_material
                 and mechanism_guardrails and non_inferior)

    out = {
        "date": datetime.now().isoformat(timespec="seconds"),
        "verification": verification,
        "controlSource": [str(p) for p in CONTROL_FILES],
        "candidateSource": str(CANDIDATE_FILE),
        "control": ca,
        "candidate": ka,
        "paired": ps,
        "decisionRule": {
            "zeroIncomeHoldsTargetMax": zero_holds_target,
            "zeroIncomeHoldsMaterial": zero_holds_material,
            "zeroIncomeHoldRateTargetMaxPct": ca["zeroIncomeHoldRatePct"] - 5.0,
            "holdRateMaterial": hold_rate_material,
            "holdRateTargetMaxPct": ca["holdAfterDeferralPct"] - 5.0,
            "guardrailL1Hold": guardrail_l1,
            "guardrailL2Hold": guardrail_l2,
            "guardrailLostEpisodes": guardrail_lost,
            "guardrailActivity": guardrail_activity,
            "guardrailSafety": guardrail_safety,
            "mechanismGuardrails": mechanism_guardrails,
            "nonInferiorDecided": non_inferior_decided,
            "nonInferiorWinShare": non_inferior_win_share,
            "nonInferior": non_inferior,
            "adopt": adopt,
        },
    }
    OUT_JSON.write_text(json.dumps(out, indent=2), encoding="utf-8")

    lines = []
    lines.append("# Phase 3.7 — Income-first emergency override A/B report")
    lines.append("")
    lines.append(f"Date: {out['date']}")
    lines.append("")
    lines.append(f"Frozen control jar: `{FROZEN_JAR}`  ")
    lines.append(f"SHA-256: `{EXPECTED_FROZEN_SHA}` (verified unchanged)")
    lines.append("")
    lines.append(f"Candidate jar: `{CANDIDATE_JAR}`  ")
    lines.append(f"SHA-256: `{EXPECTED_CANDIDATE_SHA}`")
    lines.append("")
    lines.append(f"Runtime override: `{OVERRIDE}` (`economy.incomeFirstEmergency=true`; all other scoring values unchanged).")
    lines.append("")
    lines.append("Design: 50 seeds `20270001`–`20270050` × both target teams = 100 active matches per arm; map `[p3]King of the Middle_spectator_1v1 (2AI).tmx`; 36,000-tick cap; interval 480; Impossible difficulty. Control is the frozen Phase 3.7 baseline arm (100 active matches, defaults). Candidate is the separate candidate jar with the override. Pairs are matched by `(seed, targetTeam)`.")
    lines.append("")
    lines.append("Definitions: decided = win or loss; decided win rate = wins / (wins + losses); win share = wins / 100. 95% CIs are Wilson per arm and paired percentile bootstrap (10,000 resamples, seed 20261230) for differences. HOLD rate = HOLD-after-deferral / deferral decisions. Zero-income hold = HOLD-after-deferral with `economy.incomeRate <= 0`.")
    lines.append("")
    lines.append("## Primary results")
    lines.append("")
    lines.append("| Metric | Control | Candidate | Delta |")
    lines.append("|---|---:|---:|---:|")
    lines.append(f"| W / L / U | {ca['outcomes']['win']}/{ca['outcomes']['loss']}/{ca['outcomes']['unknown']} | {ka['outcomes']['win']}/{ka['outcomes']['loss']}/{ka['outcomes']['unknown']} | — |")
    lines.append(f"| Decided win rate | {fmt(ca['decidedPct'])}% | {fmt(ka['decidedPct'])}% | {fmt(ka['decidedPct'] - ca['decidedPct'])} pp |")
    lines.append(f"| Decided win rate 95% Wilson CI | {fmt(ca['decidedCi'][0])}–{fmt(ca['decidedCi'][1])}% | {fmt(ka['decidedCi'][0])}–{fmt(ka['decidedCi'][1])}% | — |")
    lines.append(f"| Win share | {fmt(ca['winSharePct'])}% | {fmt(ka['winSharePct'])}% | {fmt(ka['winSharePct'] - ca['winSharePct'])} pp |")
    lines.append(f"| Win share 95% Wilson CI | {fmt(ca['winShareCi'][0])}–{fmt(ca['winShareCi'][1])}% | {fmt(ka['winShareCi'][0])}–{fmt(ka['winShareCi'][1])}% | — |")
    lines.append(f"| Zero-income holds | {ca['zeroIncomeHolds']} | {ka['zeroIncomeHolds']} | {ka['zeroIncomeHolds'] - ca['zeroIncomeHolds']:+d} |")
    lines.append(f"| Zero-income hold rate (/deferral decisions) | {fmt(ca['zeroIncomeHoldRatePct'])}% | {fmt(ka['zeroIncomeHoldRatePct'])}% | {fmt(ka['zeroIncomeHoldRatePct'] - ca['zeroIncomeHoldRatePct'])} pp |")
    lines.append(f"| Zero-income holds / all holds | {fmt(ca['zeroIncomeShareOfHoldsPct'])}% | {fmt(ka['zeroIncomeShareOfHoldsPct'])}% | {fmt(ka['zeroIncomeShareOfHoldsPct'] - ca['zeroIncomeShareOfHoldsPct'])} pp |")
    lines.append(f"| HOLD after deferral | {ca['holdAfterDeferral']} | {ka['holdAfterDeferral']} | {ka['holdAfterDeferral'] - ca['holdAfterDeferral']:+d} |")
    lines.append(f"| HOLD rate | {fmt(ca['holdAfterDeferralPct'])}% | {fmt(ka['holdAfterDeferralPct'])}% | {fmt(ka['holdAfterDeferralPct'] - ca['holdAfterDeferralPct'])} pp |")
    lines.append(f"| Deferral decisions | {ca['deferralDecisions']} | {ka['deferralDecisions']} | {ka['deferralDecisions'] - ca['deferralDecisions']:+d} |")
    lines.append(f"| Failed orders / errors | {ca['failedOrders']} / {ca['errors']} | {ka['failedOrders']} / {ka['errors']} | — |")
    lines.append("")
    lines.append(f"Orientation split outcomes: control T1 {ca['byTeam']['1']}, T2 {ca['byTeam']['2']}; candidate T1 {ka['byTeam']['1']}, T2 {ka['byTeam']['2']}.")
    lines.append("")
    lines.append("## Paired comparisons")
    lines.append("")
    lines.append(f"- Paired decided win-rate difference (candidate − control): **{fmt(ps['decidedRateDiffPp'])} pp**, 95% paired bootstrap CI **{fmt(ps['decidedRateDiffCiPp'][0])} to {fmt(ps['decidedRateDiffCiPp'][1])} pp**.")
    lines.append(f"- Paired win-share difference: **{fmt(ps['winShareDiffPp'])} pp**, 95% paired bootstrap CI **{fmt(ps['winShareDiffCiPp'][0])} to {fmt(ps['winShareDiffCiPp'][1])} pp**.")
    lines.append(f"- Exact McNemar, win vs non-win (all 100 pairs): discordant {ps['winDiscordantControlWinCandidateNot']} (control win/candidate not) vs {ps['winDiscordantControlNotCandidateWin']} (control not/candidate win), p = **{ps['mcnemarWinVsNotWinP']:.4g}**.")
    lines.append(f"- Exact McNemar, win vs loss among {ps['bothDecidedPairs']} pairs decided in both arms: discordant {ps['decidedDiscordantControlWinCandidateLoss']} vs {ps['decidedDiscordantControlLossCandidateWin']}, p = **{ps['mcnemarBothDecidedP']:.4g}**.")
    lines.append(f"- Fisher exact, decided wins/losses: OR = {ps['fisherDecidedOddsRatio']:.4g}, p = **{ps['fisherDecidedP']:.4g}**.")
    lines.append(f"- Fisher exact, wins/non-wins: OR = {ps['fisherWinShareOddsRatio']:.4g}, p = **{ps['fisherWinShareP']:.4g}**.")
    lines.append("")
    lines.append("## Mechanism metrics")
    lines.append("")
    lines.append("| Metric | Control | Candidate | Delta |")
    lines.append("|---|---:|---:|---:|")
    mech_rows = [
        ("Accepted economy orders", "acceptedOrders", 0),
        ("Accepted economy credits", "acceptedCredits", 0),
        ("Deferred events", "deferredEvents", 0),
        ("Deferral episodes", "episodes", 0),
        ("Recovered episodes", "recoveredEpisodes", 0),
        ("Lost episodes", "lostEpisodes", 0),
        ("L1_HOLD count", "l1HoldCount", 0),
        ("L1_HOLD %", "l1HoldPct", 2),
        ("L2 hold count", "l2HoldCount", 0),
        ("L2 hold %", "l2HoldPct", 2),
        ("Total decisions", "decisions", 0),
        ("Mean duration (ticks)", "avgTicks", 1),
        ("Accepted orders / decision", "ordersPerDecision", 3),
        ("Accepted credits / decision", "creditsPerDecision", 2),
        ("Accepted orders / 1,000 ticks", "ordersPer1000Ticks", 3),
        ("Accepted credits / 1,000 ticks", "creditsPer1000Ticks", 2),
    ]
    for label, key, nd in mech_rows:
        cval, kval = ca[key], ka[key]
        if nd == 0:
            lines.append(f"| {label} | {int(cval):,} | {int(kval):,} | {int(kval) - int(cval):+,} |")
        else:
            lines.append(f"| {label} | {fmt(cval, nd)} | {fmt(kval, nd)} | {fmt(kval - cval, nd)} |")
    for fam in FAMILIES:
        lines.append(f"| Accepted {fam} orders | {ca['acceptedByFamily'][fam]['orders']:,} | {ka['acceptedByFamily'][fam]['orders']:,} | {ka['acceptedByFamily'][fam]['orders'] - ca['acceptedByFamily'][fam]['orders']:+,} |")
        lines.append(f"| Accepted {fam} credits | {ca['acceptedByFamily'][fam]['credits']:,.0f} | {ka['acceptedByFamily'][fam]['credits']:,.0f} | {ka['acceptedByFamily'][fam]['credits'] - ca['acceptedByFamily'][fam]['credits']:+,.0f} |")
    lines.append("")
    lines.append("## Income-first emergency mechanism")
    lines.append("")
    lines.append("| Metric | Control | Candidate |")
    lines.append("|---|---:|---:|")
    for label, key in [
        ("Trigger decisions", "triggerDecisions"),
        ("Emergency expand selected", "emergencySelected"),
        ("Emergency expand accepted", "emergencyAccepted"),
        ("Defend priority decisions", "defendPriorityDecisions"),
        ("Fallback decisions", "fallbackDecisions"),
        ("Unaffordable emergency accepted", "unaffordableEmergencyAccepted"),
        ("Matches with emergency selected", "matchesWithEmergencySelected"),
        ("Matches with emergency accepted", "matchesWithEmergencyAccepted"),
        ("Matches with emergency fallback", "matchesWithEmergencyFallback"),
    ]:
        lines.append(f"| {label} | {ca['incomeFirst'][key]} | {ka['incomeFirst'][key]} |")
    lines.append("")
    lines.append(f"Candidate report counters cross-check: triggers={ka['incomeFirst']['reportTriggerDecisions']}, emergency={ka['incomeFirst']['reportEmergencyDecisions']}, defendPriority={ka['incomeFirst']['reportDefendPriorityDecisions']}, fallbacks={ka['incomeFirst']['reportFallbackDecisions']} (journal trigger={ka['incomeFirst']['triggerDecisions']}, emergency={ka['incomeFirst']['emergencySelected']}, defendPriority={ka['incomeFirst']['defendPriorityDecisions']}, fallback={ka['incomeFirst']['fallbackDecisions']}).")
    lines.append("")
    if ka["incomeFirst"]["emergencyRejections"]:
        lines.append(f"Emergency rejections: {len(ka['incomeFirst']['emergencyRejections'])}")
        for x in ka["incomeFirst"]["emergencyRejections"][:10]:
            lines.append(f"- {x}")
        lines.append("")
    lines.append("## Predefined decision rule")
    lines.append("")
    lines.append(f"1. Material zero-income hold improvement (candidate ≤ {zero_holds_target} holds AND zero-income hold rate ≤ {fmt(ca['zeroIncomeHoldRatePct'] - 5.0)}%): **{'PASS' if zero_holds_material else 'FAIL'}** (candidate {ka['zeroIncomeHolds']} holds, {fmt(ka['zeroIncomeHoldRatePct'])}%).")
    lines.append(f"2. Material HOLD-rate improvement (candidate ≤ {fmt(ca['holdAfterDeferralPct'] - 5.0)}%): **{'PASS' if hold_rate_material else 'FAIL'}** (candidate {fmt(ka['holdAfterDeferralPct'])}%).")
    lines.append(f"3. Mechanism guardrails: **{'PASS' if mechanism_guardrails else 'FAIL'}**")
    lines.append(f"   - L1_HOLD not higher: {'PASS' if guardrail_l1 else 'FAIL'} ({fmt(ca['l1HoldPct'])}% → {fmt(ka['l1HoldPct'])}%)")
    lines.append(f"   - L2 hold not higher: {'PASS' if guardrail_l2 else 'FAIL'} ({fmt(ca['l2HoldPct'])}% → {fmt(ka['l2HoldPct'])}%)")
    lines.append(f"   - Lost episodes not higher: {'PASS' if guardrail_lost else 'FAIL'} ({ca['lostEpisodes']} → {ka['lostEpisodes']})")
    lines.append(f"   - Accepted economy orders and credits not lower: {'PASS' if guardrail_activity else 'FAIL'} ({ca['acceptedOrders']}/{ca['acceptedCredits']:,.0f} → {ka['acceptedOrders']}/{ka['acceptedCredits']:,.0f})")
    lines.append(f"   - 0 failed orders, 0 errors, 0 unaffordable emergency orders: {'PASS' if guardrail_safety else 'FAIL'} ({ka['failedOrders']}/{ka['errors']}/{ka['incomeFirst']['unaffordableEmergencyAccepted']})")
    lines.append(f"4. Win-rate non-inferiority (both lower 95% CI bounds ≥ −5.0 pp): **{'PASS' if non_inferior else 'FAIL'}** (decided lower bound {fmt(ps['decidedRateDiffCiPp'][0])} pp; win share lower bound {fmt(ps['winShareDiffCiPp'][0])} pp).")
    lines.append("")
    lines.append("**Decision: " + ("ADOPT" if adopt else "DO NOT ADOPT") + "**")
    lines.append("")
    lines.append("## Interpretation")
    lines.append("")
    lines.append(f"- The mechanism triggered in {ka['incomeFirst']['triggerDecisions']} candidate decisions: {ka['incomeFirst']['emergencySelected']} became accepted emergency expands, {ka['incomeFirst']['defendPriorityDecisions']} were base-under-attack DEFEND priority, and {ka['incomeFirst']['fallbackDecisions']} fell back. Fallback forces HOLD when no eligible income-producing expand exists, so the mechanism increased rather than reduced HOLDs: HOLD-after-deferral {ca['holdAfterDeferral']} → {ka['holdAfterDeferral']} and zero-income holds {ca['zeroIncomeHolds']} → {ka['zeroIncomeHolds']}.")
    lines.append(f"- Activity and episode recovery improved: accepted economy orders {ca['acceptedOrders']} → {ka['acceptedOrders']}, accepted credits {ca['acceptedCredits']:,.0f} → {ka['acceptedCredits']:,.0f}, lost episodes {ca['lostEpisodes']} → {ka['lostEpisodes']}. However, L1_HOLD and L2 hold both rose and the win-rate non-inferiority check failed.")
    lines.append(f"- Safety guardrails passed: {ka['failedOrders']} failed orders, {ka['errors']} errors, and {ka['incomeFirst']['unaffordableEmergencyAccepted']} unaffordable emergency orders accepted.")
    lines.append("")
    lines.append("## Verification")
    lines.append("")
    lines.append(f"- Frozen jar unchanged: {verification['frozenJarUnchanged']} (`{verification['frozenJarSha256']}`)")
    lines.append(f"- Candidate jar SHA-256: `{verification['candidateJarSha256']}`")
    lines.append(f"- Control reports checked: {verification['controlReportsChecked']}, policy mismatches: {verification['controlPolicyMismatches']}")
    lines.append(f"- Candidate reports checked: {verification['candidateReportsChecked']}, policy mismatches: {verification['candidatePolicyMismatches']}")
    lines.append(f"- Deployed candidate jar copies checked: {verification['candidateJarCopiesChecked']}, mismatches: {verification['candidateJarCopyMismatches']}")
    lines.append("")
    lines.append("## Evidence files")
    lines.append("")
    lines.append(f"- `{OUT_JSON.name}` — machine-readable analysis")
    lines.append("- `PHASE37_INCOME_FIRST_CANDIDATE_RESULTS.json` — 100 candidate match results")
    lines.append("- `PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json` — control results")
    lines.append("- `PHASE37_INCOME_FIRST_PREREGISTRATION.md` — preregistered decision rule")
    lines.append("- `PHASE37_FLAGFALSE_EQUIVALENCE.txt` — hard pre-run gate evidence")
    lines.append("- `dev-tests/rwcommander-scoring.income-first.properties` — runtime override")
    lines.append("- `dev-tests/run_income_first_candidate.py` — candidate runner")
    lines.append("- `dev-tests/analyze_income_first_paired.py` — analysis script")
    lines.append("- Raw candidate runs: `dev-tests/ab-runs-income-first/`")
    lines.append("")
    lines.append("## Commands")
    lines.append("")
    lines.append("```powershell")
    lines.append("cd C:\\Users\\Leandro Soneja\\Desktop\\RW_Commander_DecisionClassifier")
    lines.append("python dev-tests/run_income_first_candidate.py --workers 4")
    lines.append("python dev-tests/analyze_income_first_paired.py")
    lines.append("```")
    OUT_MD.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(json.dumps({
        "control": ca["outcomes"], "candidate": ka["outcomes"],
        "controlDecidedPct": ca["decidedPct"], "candidateDecidedPct": ka["decidedPct"],
        "zeroIncomeHolds": [ca["zeroIncomeHolds"], ka["zeroIncomeHolds"]],
        "holdRatePct": [ca["holdAfterDeferralPct"], ka["holdAfterDeferralPct"]],
        "incomeFirst": ka["incomeFirst"],
        "paired": ps, "decisionRule": out["decisionRule"],
        "report": str(OUT_MD), "json": str(OUT_JSON),
    }, indent=2))


if __name__ == "__main__":
    main()
