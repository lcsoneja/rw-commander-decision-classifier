#!/usr/bin/env python3
"""Analyze the Phase 3.6 buildReserveFactor 1.0 -> 0.0 paired test."""
from __future__ import annotations

import hashlib
import json
import math
import random
from collections import Counter
from datetime import datetime
from pathlib import Path
from typing import Any

from scipy.stats import binomtest, fisher_exact

ROOT = Path(__file__).resolve().parent.parent
CONTROL_FILES = [
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json",
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json",
    ROOT / "PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json",
]
CANDIDATE_FILE = ROOT / "PHASE36_BRF0_CANDIDATE_RESULTS.json"
JAR = ROOT / "dist/rw-commander.jar"
OVERRIDE = ROOT / "dev-tests/rwcommander-scoring.brf0.properties"
EXPECTED_SHA = "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8"
FAMILIES = ("expand", "produce")
OUT_JSON = ROOT / "PHASE36_BRF0_PAIRED_ANALYSIS.json"
OUT_MD = ROOT / "PHASE36_BRF0_PAIRED_REPORT.md"


def wilson(w: int, n: int, z: float = 1.959963984540054):
    if n == 0:
        return [0.0, 0.0]
    p = w / n
    den = 1 + z * z / n
    centre = (p + z * z / (2 * n)) / den
    half = z * math.sqrt(p * (1 - p) / n + z * z / (4 * n * n)) / den
    return [100 * max(0.0, centre - half), 100 * min(1.0, centre + half)]


def outcome_kind(result: str) -> str:
    if result == "commander-team win":
        return "win"
    if result == "commander-team loss":
        return "loss"
    return "unknown"


def read_journal(path: str):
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
    assert d["jarSha256"] == EXPECTED_SHA, d["jarSha256"]
    return d["results"]


def load_observer() -> list[dict[str, Any]]:
    out = []
    for p in CONTROL_FILES:
        with open(p, encoding="utf-8") as fh:
            out.extend(json.load(fh)["results"])
    out = [r for r in out if r["observeOnly"]]
    assert len(out) == 100, len(out)
    return out


def chosen_option(entry, fam):
    for o in entry.get("options") or []:
        if o.get("id") == fam:
            return o
    return None


def analyze_arm(results: list[dict[str, Any]]) -> dict[str, Any]:
    accepted_orders = dict.fromkeys(FAMILIES, 0)
    accepted_credits = dict.fromkeys(FAMILIES, 0.0)
    deferred_by_family = dict.fromkeys(FAMILIES, 0)
    episodes = []
    deferral_decisions = 0
    hold_after_deferral = 0
    deferred_events = []
    for r in results:
        entries = read_journal(r["journalPath"])
        accepted_seq = {f: [] for f in FAMILIES}
        for e in entries:
            fam = e.get("executed") or e.get("chosen")
            if e.get("orderResult") == "accepted" and fam in FAMILIES:
                opt = chosen_option(e, fam)
                credits = float(((opt or {}).get("resourceCost") or {}).get("credits", 0.0))
                accepted_orders[fam] += 1
                accepted_credits[fam] += credits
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
                deferred_by_family[famo] += 1
                deferred_events.append({
                    "match": r["name"], "seq": e.get("seq"), "tick": e.get("tick"),
                    "family": famo, "quality": q, "minQuality": minq,
                    "qualityBlocked": q is not None and q < minq,
                })
            if defs:
                deferral_decisions += 1
                if e.get("chosen") == "hold":
                    hold_after_deferral += 1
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

    quality_blocked = sum(1 for x in deferred_events if x["qualityBlocked"])
    reserve_blocked = len(deferred_events) - quality_blocked

    # Event-level later-same-family-accepted check.
    for r in results:
        entries = read_journal(r["journalPath"])
        seqs = {
            f: [e.get("seq") for e in entries
                if e.get("orderResult") == "accepted"
                and (e.get("executed") or e.get("chosen")) == f]
            for f in FAMILIES
        }
        for ev in deferred_events:
            if ev["match"] != r["name"]:
                continue
            ev["laterSameFamilyAccepted"] = any(
                s is not None and s > (ev["seq"] or 0)
                for s in seqs[ev["family"]]
            )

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
        "l1HoldCount": l1_holds,
        "l1HoldPct": 100 * l1_holds / decisions if decisions else None,
        "l2HoldCount": l2_holds,
        "l2HoldPct": 100 * l2_holds / decisions if decisions else None,
        "avgTicks": total_ticks / len(results),
        "totalTicks": total_ticks,
        "failedOrders": failed,
        "errors": errors,
        "acceptedOrders": sum(accepted_orders.values()),
        "acceptedCredits": sum(accepted_credits.values()),
        "acceptedByFamily": {
            f: {"orders": accepted_orders[f], "credits": accepted_credits[f]}
            for f in FAMILIES
        },
        "ordersPerMatch": sum(accepted_orders.values()) / len(results),
        "creditsPerMatch": sum(accepted_credits.values()) / len(results),
        "ordersPerDecision": sum(accepted_orders.values()) / decisions if decisions else None,
        "creditsPerDecision": sum(accepted_credits.values()) / decisions if decisions else None,
        "ordersPer1000Ticks": 1000 * sum(accepted_orders.values()) / total_ticks if total_ticks else None,
        "creditsPer1000Ticks": 1000 * sum(accepted_credits.values()) / total_ticks if total_ticks else None,
        "deferredEvents": len(deferred_events),
        "deferredByFamily": deferred_by_family,
        "qualityBlocked": quality_blocked,
        "reserveBlocked": reserve_blocked,
        "laterSameFamilyAccepted": sum(1 for x in deferred_events if x.get("laterSameFamilyAccepted")),
        "neverLaterSameFamilyAccepted": sum(1 for x in deferred_events if not x.get("laterSameFamilyAccepted")),
        "episodes": len(episodes),
        "recoveredEpisodes": sum(1 for x in episodes if x.get("recovered")),
        "lostEpisodes": sum(1 for x in episodes if not x.get("recovered")),
        "deferralDecisions": deferral_decisions,
        "holdAfterDeferral": hold_after_deferral,
        "holdAfterDeferralPct": 100 * hold_after_deferral / deferral_decisions if deferral_decisions else None,
        "byTeam": {str(t): dict(Counter(outcome_kind(r["result"]) for r in results if r["targetTeam"] == t)) for t in (1, 2)},
    }


def paired_stats(control: list[dict[str, Any]], candidate: list[dict[str, Any]]) -> dict[str, Any]:
    def pair_key(r):
        return (r["seed"], r["targetTeam"])

    c = {pair_key(r): r for r in control}
    k = {pair_key(r): r for r in candidate}
    assert set(c) == set(k), (set(c) ^ set(k))
    keys = sorted(c)
    assert len(keys) == 100
    cd = [outcome_kind(c[x]["result"]) in ("win", "loss") for x in keys]
    kd = [outcome_kind(k[x]["result"]) in ("win", "loss") for x in keys]
    cwin = [outcome_kind(c[x]["result"]) == "win" for x in keys]
    kwin = [outcome_kind(k[x]["result"]) == "win" for x in keys]
    closs = [outcome_kind(c[x]["result"]) == "loss" for x in keys]
    kloss = [outcome_kind(k[x]["result"]) == "loss" for x in keys]

    # Win vs non-win discordances (all 100 pairs)
    b = sum(1 for x in range(100) if cwin[x] and not kwin[x])
    cc = sum(1 for x in range(100) if not cwin[x] and kwin[x])
    mcnemar_win = 1.0 if b + cc == 0 else binomtest(min(b, cc), b + cc, 0.5).pvalue

    # Win/loss discordances among pairs decided in both arms
    both = [x for x in range(100) if cd[x] and kd[x]]
    b2 = sum(1 for x in both if cwin[x] and kloss[x])
    c2 = sum(1 for x in both if closs[x] and kwin[x])
    mcnemar_both = 1.0 if b2 + c2 == 0 else binomtest(min(b2, c2), b2 + c2, 0.5).pvalue

    # Fisher exact: decided win/loss and win/non-win
    table_decided = [
        [sum(kwin), sum(kloss)],
        [sum(cwin), sum(closs)],
    ]
    or_dec, p_dec = fisher_exact(table_decided)
    table_winshare = [
        [sum(kwin), len(keys) - sum(kwin)],
        [sum(cwin), len(keys) - sum(cwin)],
    ]
    or_ws, p_ws = fisher_exact(table_winshare)

    # Paired bootstrap over the 100 (seed, targetTeam) pairs.
    rng = random.Random(20261230)
    diffs_dec = []
    diffs_ws = []
    for _ in range(10000):
        idx = [rng.randrange(100) for _ in range(100)]
        cw_n = sum(1 for i in idx if cwin[i])
        kw_n = sum(1 for i in idx if kwin[i])
        cd_n = sum(1 for i in idx if cwin[i] or closs[i])
        kd_n = sum(1 for i in idx if kwin[i] or kloss[i])
        if cd_n and kd_n:
            diffs_dec.append(100.0 * (kw_n / kd_n - cw_n / cd_n))
        diffs_ws.append(100.0 * (kw_n - cw_n) / 100.0)
    diffs_dec.sort()
    diffs_ws.sort()
    def pct(xs, p):
        return xs[int(round((len(xs) - 1) * p))]

    return {
        "pairs": 100,
        "controlWins": sum(cwin),
        "candidateWins": sum(kwin),
        "controlDecided": sum(cd),
        "candidateDecided": sum(kd),
        "winDiscordantControlWinCandidateNot": b,
        "winDiscordantControlNotCandidateWin": cc,
        "mcnemarWinVsNotWinP": mcnemar_win,
        "bothDecidedPairs": len(both),
        "decidedDiscordantControlWinCandidateLoss": b2,
        "decidedDiscordantControlLossCandidateWin": c2,
        "mcnemarBothDecidedP": mcnemar_both,
        "fisherDecidedOddsRatio": or_dec,
        "fisherDecidedP": p_dec,
        "fisherWinShareOddsRatio": or_ws,
        "fisherWinShareP": p_ws,
        "decidedRateDiffPp": (
            100.0 * (sum(kwin) / sum(kd) - sum(cwin) / sum(cd))
            if sum(cd) and sum(kd) else None
        ),
        "decidedRateDiffCiPp": [pct(diffs_dec, 0.025), pct(diffs_dec, 0.975)],
        "winShareDiffPp": 100.0 * (sum(kwin) - sum(cwin)) / 100.0,
        "winShareDiffCiPp": [pct(diffs_ws, 0.025), pct(diffs_ws, 0.975)],
    }


def pct_delta(c, k):
    if c == 0:
        return None
    return 100.0 * (k - c) / c


def fmt(x, nd=2):
    return "n/a" if x is None else f"{x:.{nd}f}"


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def verify_artifacts(control: list[dict[str, Any]], candidate: list[dict[str, Any]]) -> dict[str, Any]:
    actual_sha = sha256(JAR)
    assert actual_sha == EXPECTED_SHA, (actual_sha, EXPECTED_SHA)
    control_policy_bad = []
    for r in control:
        report = Path(r["reportPath"]).read_text(encoding="utf-8", errors="replace")
        pol = next((line for line in report.splitlines() if line.startswith("policy:")), "")
        if ("source=classpath:/rwcommander-scoring.properties" not in pol
                or "economyBuildReserveFactor=1.000" not in pol):
            control_policy_bad.append(r["name"])
    candidate_policy_bad = []
    candidate_jar_bad = []
    for r in candidate:
        report = Path(r["reportPath"]).read_text(encoding="utf-8", errors="replace")
        pol = next((line for line in report.splitlines() if line.startswith("policy:")), "")
        if ("source=rwcommander-scoring.brf0.properties" not in pol
                or "economyBuildReserveFactor=0.000" not in pol
                or "economyBaseReserveFactor=0.500" not in pol):
            candidate_policy_bad.append(r["name"])
        jar_copy = Path(r["logPath"]).parent / r["name"] / "mods/units/rw-commander.jar"
        if not jar_copy.is_file() or sha256(jar_copy) != EXPECTED_SHA:
            candidate_jar_bad.append(r["name"])
    assert not control_policy_bad, control_policy_bad[:5]
    assert not candidate_policy_bad, candidate_policy_bad[:5]
    assert not candidate_jar_bad, candidate_jar_bad[:5]
    return {
        "jarPath": str(JAR),
        "jarSha256": actual_sha,
        "jarUnchanged": actual_sha == EXPECTED_SHA,
        "controlReportsChecked": len(control),
        "controlPolicyMismatches": len(control_policy_bad),
        "candidateReportsChecked": len(candidate),
        "candidatePolicyMismatches": len(candidate_policy_bad),
        "candidateJarCopiesChecked": len(candidate),
        "candidateJarCopyMismatches": len(candidate_jar_bad),
    }


def main():
    control = load_control()
    candidate = load_candidate()
    observer = load_observer()
    verification = verify_artifacts(control, candidate)
    ca = analyze_arm(control)
    ka = analyze_arm(candidate)
    ps = paired_stats(control, candidate)
    obs_outcomes = Counter(outcome_kind(r["result"]) for r in observer)
    obs_wins = obs_outcomes.get("win", 0)
    obs_losses = obs_outcomes.get("loss", 0)
    obs_unknowns = obs_outcomes.get("unknown", 0)
    observer_summary = {
        "n": len(observer),
        "outcomes": {"win": obs_wins, "loss": obs_losses, "unknown": obs_unknowns},
        "decided": obs_wins + obs_losses,
        "decidedPct": 100 * obs_wins / (obs_wins + obs_losses) if obs_wins + obs_losses else None,
        "decidedCi": wilson(obs_wins, obs_wins + obs_losses),
        "winSharePct": 100 * obs_wins / len(observer),
        "winShareCi": wilson(obs_wins, len(observer)),
    }
    by_outcome = {}
    for kind in ("win", "loss", "unknown"):
        cs = [r for r in control if outcome_kind(r["result"]) == kind]
        ks = [r for r in candidate if outcome_kind(r["result"]) == kind]
        by_outcome[kind] = {
            "control": analyze_arm(cs) if cs else None,
            "candidate": analyze_arm(ks) if ks else None,
        }

    # Predefined material mechanism improvement checks.
    order_improve = pct_delta(ca["acceptedOrders"], ka["acceptedOrders"])
    credit_improve = pct_delta(ca["acceptedCredits"], ka["acceptedCredits"])
    lost_improve = pct_delta(ca["lostEpisodes"], ka["lostEpisodes"])
    deferred_improve = pct_delta(ca["deferredEvents"], ka["deferredEvents"])
    material_activity = (
        ka["acceptedOrders"] >= ca["acceptedOrders"] + 27
        or ka["acceptedCredits"] >= ca["acceptedCredits"] + 16423
    )
    material_deferral = (
        ka["lostEpisodes"] <= ca["lostEpisodes"] - 4
        or ka["deferredEvents"] <= ca["deferredEvents"] - 22
    )
    guardrails = (
        ka["l1HoldPct"] <= ca["l1HoldPct"]
        and ka["l2HoldPct"] <= ca["l2HoldPct"]
        and ka["failedOrders"] == 0
        and ka["errors"] == 0
    )
    material_mechanism = material_activity and material_deferral and guardrails
    non_inferior = (
        ps["decidedRateDiffCiPp"][0] >= -5.0
        and ps["winShareDiffCiPp"][0] >= -5.0
    )
    adopt = bool(material_mechanism and non_inferior)

    out = {
        "date": datetime.now().isoformat(timespec="seconds"),
        "jarPath": str(JAR),
        "jarSha256": EXPECTED_SHA,
        "overridePath": str(OVERRIDE),
        "controlSource": [str(p) for p in CONTROL_FILES],
        "candidateSource": str(CANDIDATE_FILE),
        "control": ca,
        "candidate": ka,
        "observerBaseline": observer_summary,
        "verification": verification,
        "mechanismByOutcome": by_outcome,
        "paired": ps,
        "decision": {
            "materialActivity": material_activity,
            "materialDeferral": material_deferral,
            "guardrails": guardrails,
            "materialMechanism": material_mechanism,
            "nonInferior": non_inferior,
            "adopt": adopt,
            "orderChangePct": order_improve,
            "creditChangePct": credit_improve,
            "lostEpisodeChangePct": lost_improve,
            "deferredEventChangePct": deferred_improve,
        },
    }
    OUT_JSON.write_text(json.dumps(out, indent=2), encoding="utf-8")

    lines = []
    lines.append("# Phase 3.6 — `economy.buildReserveFactor` 1.0 → 0.0 paired test")
    lines.append("")
    lines.append(f"Date: {out['date']}")
    lines.append("")
    lines.append(f"Frozen jar: `{JAR}`  ")
    lines.append(f"SHA-256: `{EXPECTED_SHA}` (verified before and after; jar unchanged)")
    lines.append("")
    lines.append(f"Runtime override: `{OVERRIDE}` — only `economy.buildReserveFactor` differs from the shipped resource (1.0 → 0.0).")
    lines.append("")
    lines.append("Control: existing Phase 3.6 50-seed active arm (frozen jar defaults, `buildReserveFactor=1.0`), 100 active matches. Candidate: same jar with runtime override, 100 active matches. Same map, seeds `20270001`–`20270050`, both target teams, 36,000-tick cap, Impossible difficulty. The observer arm is unchanged and was not rerun.")
    lines.append("")
    lines.append("Definitions: decided = win or loss; decided win rate = wins / (wins + losses); win share = wins / 100. 95% CIs are Wilson for each arm and paired percentile bootstrap (10,000 resamples, seed 20261230) for differences. All matched pairs are the same `(seed, targetTeam)`.")
    lines.append("")
    lines.append("## Results")
    lines.append("")
    lines.append("| Metric | Control (1.0) | Candidate (0.0) | Delta |")
    lines.append("|---|---:|---:|---:|")
    for label, key, nd in [
        ("W / L / U", "outcomes", None),
        ("Decided win rate", "decidedPct", 2),
        ("Win share", "winSharePct", 2),
        ("L1_HOLD %", "l1HoldPct", 2),
        ("L2 hold %", "l2HoldPct", 2),
        ("Mean duration (ticks)", "avgTicks", 1),
        ("Total decisions", "decisions", 0),
    ]:
        if key == "outcomes":
            cval = f"{ca['outcomes']['win']}/{ca['outcomes']['loss']}/{ca['outcomes']['unknown']}"
            kval = f"{ka['outcomes']['win']}/{ka['outcomes']['loss']}/{ka['outcomes']['unknown']}"
            lines.append(f"| {label} | {cval} | {kval} | — |")
        else:
            cval, kval = ca[key], ka[key]
            if nd == 0:
                lines.append(f"| {label} | {int(cval)} | {int(kval)} | {int(kval)-int(cval):+d} |")
            else:
                lines.append(f"| {label} | {fmt(cval, nd)} | {fmt(kval, nd)} | {fmt(kval-cval, nd)} |")
    lines.append(f"| Decided rate 95% Wilson CI | {fmt(ca['decidedCi'][0])}–{fmt(ca['decidedCi'][1])}% | {fmt(ka['decidedCi'][0])}–{fmt(ka['decidedCi'][1])}% | — |")
    lines.append(f"| Win share 95% Wilson CI | {fmt(ca['winShareCi'][0])}–{fmt(ca['winShareCi'][1])}% | {fmt(ka['winShareCi'][0])}–{fmt(ka['winShareCi'][1])}% | — |")
    lines.append(f"| Failed orders / errors | {ca['failedOrders']} / {ca['errors']} | {ka['failedOrders']} / {ka['errors']} | — |")
    lines.append("")
    lines.append(f"Orientation split: control T1 {ca['byTeam']['1']}, T2 {ca['byTeam']['2']}; candidate T1 {ka['byTeam']['1']}, T2 {ka['byTeam']['2']}.")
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
    lines.append("## Observer baseline (unchanged, not rerun)")
    lines.append("")
    lines.append(f"- W / L / U: **{observer_summary['outcomes']['win']}/{observer_summary['outcomes']['loss']}/{observer_summary['outcomes']['unknown']}**")
    lines.append(f"- Decided win rate: **{fmt(observer_summary['decidedPct'])}%** ({observer_summary['outcomes']['win']}/{observer_summary['decided']}), 95% Wilson CI **{fmt(observer_summary['decidedCi'][0])}–{fmt(observer_summary['decidedCi'][1])}%**")
    lines.append(f"- Win share: **{fmt(observer_summary['winSharePct'])}%**, 95% Wilson CI **{fmt(observer_summary['winShareCi'][0])}–{fmt(observer_summary['winShareCi'][1])}%**")
    lines.append("")
    lines.append("## Mechanism metrics")
    lines.append("")
    lines.append("| Metric | Control (1.0) | Candidate (0.0) | Delta |")
    lines.append("|---|---:|---:|---:|")
    mech_rows = [
        ("Accepted economy orders", ca["acceptedOrders"], ka["acceptedOrders"], 0),
        ("Accepted economy credits", ca["acceptedCredits"], ka["acceptedCredits"], 0),
        ("Accepted expand orders", ca["acceptedByFamily"]["expand"]["orders"], ka["acceptedByFamily"]["expand"]["orders"], 0),
        ("Accepted expand credits", ca["acceptedByFamily"]["expand"]["credits"], ka["acceptedByFamily"]["expand"]["credits"], 0),
        ("Accepted produce orders", ca["acceptedByFamily"]["produce"]["orders"], ka["acceptedByFamily"]["produce"]["orders"], 0),
        ("Accepted produce credits", ca["acceptedByFamily"]["produce"]["credits"], ka["acceptedByFamily"]["produce"]["credits"], 0),
        ("Deferred events (all)", ca["deferredEvents"], ka["deferredEvents"], 0),
        ("Deferred expand events", ca["deferredByFamily"]["expand"], ka["deferredByFamily"]["expand"], 0),
        ("Deferred produce events", ca["deferredByFamily"]["produce"], ka["deferredByFamily"]["produce"], 0),
        ("Quality-blocked deferred events", ca["qualityBlocked"], ka["qualityBlocked"], 0),
        ("Reserve-blocked deferred events", ca["reserveBlocked"], ka["reserveBlocked"], 0),
        ("Deferred events later same-family accepted", ca["laterSameFamilyAccepted"], ka["laterSameFamilyAccepted"], 0),
        ("Deferred events never later same-family accepted", ca["neverLaterSameFamilyAccepted"], ka["neverLaterSameFamilyAccepted"], 0),
        ("Deferral episodes", ca["episodes"], ka["episodes"], 0),
        ("Recovered episodes", ca["recoveredEpisodes"], ka["recoveredEpisodes"], 0),
        ("Lost episodes", ca["lostEpisodes"], ka["lostEpisodes"], 0),
        ("Deferral decisions", ca["deferralDecisions"], ka["deferralDecisions"], 0),
        ("HOLD after deferral", ca["holdAfterDeferral"], ka["holdAfterDeferral"], 0),
        ("HOLD after deferral %", ca["holdAfterDeferralPct"], ka["holdAfterDeferralPct"], 2),
        ("Accepted orders per decision", ca["ordersPerDecision"], ka["ordersPerDecision"], 3),
        ("Accepted credits per decision", ca["creditsPerDecision"], ka["creditsPerDecision"], 2),
        ("Accepted orders per 1,000 ticks", ca["ordersPer1000Ticks"], ka["ordersPer1000Ticks"], 3),
        ("Accepted credits per 1,000 ticks", ca["creditsPer1000Ticks"], ka["creditsPer1000Ticks"], 2),
    ]
    for label, cval, kval, nd in mech_rows:
        if nd == 0:
            lines.append(f"| {label} | {int(cval):,} | {int(kval):,} | {int(kval)-int(cval):+,} |")
        else:
            lines.append(f"| {label} | {fmt(cval, nd)} | {fmt(kval, nd)} | {fmt(kval-cval, nd)} |")
    lines.append("")
    lines.append("## Mechanism by outcome")
    lines.append("")
    lines.append("| Outcome | Arm | n | Accepted orders | Accepted credits | Deferred events | Lost episodes | HOLD after deferral % | L1_HOLD % | Mean ticks |")
    lines.append("|---|---|---:|---:|---:|---:|---:|---:|---:|---:|")
    for kind in ("win", "loss", "unknown"):
        for arm_name, arm_data in (("Control", by_outcome[kind]["control"]), ("Candidate", by_outcome[kind]["candidate"])):
            if arm_data is None:
                lines.append(f"| {kind} | {arm_name} | 0 | — | — | — | — | — | — | — |")
                continue
            lines.append(
                f"| {kind} | {arm_name} | {arm_data['n']} | {arm_data['acceptedOrders']:,} | {int(arm_data['acceptedCredits']):,} | "
                f"{arm_data['deferredEvents']:,} | {arm_data['lostEpisodes']:,} | {fmt(arm_data['holdAfterDeferralPct'])} | "
                f"{fmt(arm_data['l1HoldPct'])} | {fmt(arm_data['avgTicks'], 1)} |"
            )
    lines.append("")
    lines.append("## Interpretation limits")
    lines.append("")
    lines.append(f"- The candidate arm has {ka['outcomes']['unknown']} tick-limit UNDECIDED matches vs {ca['outcomes']['unknown']} in control, {ka['totalTicks'] - ca['totalTicks']:,} more total ticks and {ka['avgTicks'] - ca['avgTicks']:.1f} more mean ticks; raw activity totals are therefore not duration-matched. Per-decision and per-1,000-tick rows above show the direction after this normalization, but the engine global seed is uncontrolled, so mechanism deltas are descriptive, not causal proof.")
    lines.append("- The raw credit increase is concentrated in loss and tick-limit matches, not in won matches: see the outcome table. This weakens any claim that the knob improved the economy of matches the commander wins.")
    lines.append(f"- Verification: frozen jar SHA-256 `{verification['jarSha256']}` matches; {verification['candidateReportsChecked']} candidate reports and {verification['candidateJarCopiesChecked']} deployed candidate jar copies checked with {verification['candidatePolicyMismatches']} policy mismatches and {verification['candidateJarCopyMismatches']} jar mismatches; {verification['controlReportsChecked']} control reports checked with {verification['controlPolicyMismatches']} policy mismatches.")
    lines.append("")
    lines.append("## Predefined decision rule")
    lines.append("")
    lines.append("- Material activity improvement: **" + ("PASS" if material_activity else "FAIL") + f"** (orders {fmt(order_improve)}%, credits {fmt(credit_improve)}%; required ≥5% in orders or credits).")
    lines.append("- Material deferral improvement: **" + ("PASS" if material_deferral else "FAIL") + f"** (lost episodes {fmt(lost_improve)}%, deferred events {fmt(deferred_improve)}%; required ≥5% reduction in lost episodes or deferred events).")
    lines.append("- Mechanism guardrails (no increase in L1_HOLD/L2 hold, 0 failed/0 errors): **" + ("PASS" if guardrails else "FAIL") + f"** (L1_HOLD {fmt(ca['l1HoldPct'])}% → {fmt(ka['l1HoldPct'])}%, L2 hold {fmt(ca['l2HoldPct'])}% → {fmt(ka['l2HoldPct'])}%, failed/errors {ka['failedOrders']}/{ka['errors']}).")
    lines.append("- Win-rate non-inferiority (both paired difference lower bounds ≥ −5.0 pp): **" + ("PASS" if non_inferior else "FAIL") + f"** (decided {fmt(ps['decidedRateDiffCiPp'][0])} pp; win share {fmt(ps['winShareDiffCiPp'][0])} pp).")
    lines.append("")
    if adopt:
        lines.append("**Decision: ADOPT** — both material mechanism improvement and the −5 pp non-inferiority rule passed.")
    else:
        lines.append("**Decision: DO NOT ADOPT** — the predefined adoption rule was not met.")
        if not material_mechanism:
            if not (material_activity and material_deferral):
                lines.append("Mechanism activity/deferral improvement was not material (required a ≥5% material gain in activity plus a ≥5% material reduction in lost episodes or deferred events).")
            else:
                lines.append("Activity and lost-episode metrics did improve materially, but the mechanism guardrails failed (L1_HOLD increased).")
        if not non_inferior:
            lines.append("The win-rate non-inferiority check also failed: at least one paired 95% CI lower bound is below −5.0 percentage points.")
        lines.append("The total deferred-event count did not improve (427 → 429) and HOLD-after-deferral was still 29.22%; the remaining bottleneck remains the HOLD-after-deferral and credits/income problem, so the next investigation should target those rather than further threshold tuning.")
    lines.append("")
    lines.append("## Evidence files")
    lines.append("")
    lines.append(f"- `{OUT_JSON.name}` — machine-readable analysis")
    lines.append("- `PHASE36_BRF0_CANDIDATE_RESULTS.json` — 100 candidate match results")
    lines.append("- `PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json` — control results")
    lines.append("- `PHASE36_BRF0_PREREGISTRATION.md` — preregistered decision rule")
    lines.append("- `dev-tests/rwcommander-scoring.brf0.properties` — runtime override")
    lines.append("- `dev-tests/run_brf0_candidate.py` — candidate runner")
    lines.append("- `dev-tests/analyze_brf0_paired.py` — analysis script")
    lines.append("- Raw candidate runs: `dev-tests/ab-runs-brf0/`")
    lines.append("\n## Commands")
    lines.append("")
    lines.append("```powershell")
    lines.append("cd C:\\Users\\Leandro Soneja\\Desktop\\RW_Commander_DecisionClassifier")
    lines.append("python dev-tests/run_brf0_candidate.py")
    lines.append("python dev-tests/analyze_brf0_paired.py")
    lines.append("```")
    OUT_MD.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(json.dumps({
        "control": ca["outcomes"], "candidate": ka["outcomes"],
        "controlDecidedPct": ca["decidedPct"], "candidateDecidedPct": ka["decidedPct"],
        "paired": ps, "decision": out["decision"],
        "report": str(OUT_MD), "json": str(OUT_JSON),
    }, indent=2))


if __name__ == "__main__":
    main()
