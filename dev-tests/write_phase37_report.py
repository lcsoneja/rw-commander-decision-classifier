#!/usr/bin/env python3
"""Render PHASE37_HOLD_DIAGNOSTIC_REPORT.md from the diagnostic JSON and existing logs."""
from __future__ import annotations

import json
import sys
from collections import Counter
from pathlib import Path

from scipy.stats import fisher_exact

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "dev-tests"))
import analyze_phase37_diagnostic as d

JSON_PATH = ROOT / "PHASE37_HOLD_DIAGNOSTIC.json"
REPORT_PATH = ROOT / "PHASE37_HOLD_DIAGNOSTIC_REPORT.md"


def med(xs):
    xs = sorted(x for x in xs if x is not None)
    return xs[len(xs) // 2] if xs else 0.0


def pct(n, den):
    return 100.0 * n / den if den else 0.0


def fmt(x, nd=1):
    return f"{x:,.{nd}f}"


def main() -> int:
    diag = json.loads(JSON_PATH.read_text(encoding="utf-8"))
    results_by_arm = {
        "control": d.load_control(),
        "candidate": d.load_candidate(),
    }
    arms = {}
    for arm, results in results_by_arm.items():
        data = d.collect_arm(results, arm)
        holds = data["holds"]
        entries_by_match_seq = {}
        for r in results:
            for e in d.read_journal(r["journalPath"]):
                entries_by_match_seq[(r["name"], e.get("seq"))] = e

        classes = {"A": [], "B": [], "C": [], "D": []}
        for r in holds:
            if (r["spendable"] or 0.0) >= (r["referenceCost"] or 0.0):
                k = "D"
            elif r["qualityBlocked"]:
                k = "A"
            elif r["reserveBindingAtRef"]:
                k = "B"
            else:
                k = "C"
            classes[k].append(r)

        extractor0 = 0
        for r in holds:
            e = entries_by_match_seq[(r["match"], r["seq"])]
            own = (e.get("input") or {}).get("ownUnits") or []
            ex = sum(int(u.get("count") or 0) for u in own
                     if u.get("type") and "extractor" in str(u.get("type")).lower())
            if ex == 0:
                extractor0 += 1

        streaks = []
        for r in results:
            outcome = d.outcome_kind(r["result"])
            cur = 0
            prev_seq = None
            for e in d.read_journal(r["journalPath"]):
                seq = e.get("seq")
                has_defer = any(
                    o.get("economyDeferred") and o.get("id") in d.FAMILIES
                    for o in (e.get("options") or [])
                )
                is_hold = (e.get("chosen") or "").lower() == "hold" or (
                    (e.get("executed") or "").lower() == "hold"
                )
                if has_defer and is_hold:
                    if prev_seq is None or seq != prev_seq + 1:
                        if cur:
                            streaks.append((outcome, cur))
                        cur = 0
                    cur += 1
                else:
                    if cur:
                        streaks.append((outcome, cur))
                        cur = 0
                prev_seq = seq
            if cur:
                streaks.append((outcome, cur))

        arms[arm] = {
            "data": data,
            "holds": holds,
            "classes": classes,
            "extractor0": extractor0,
            "streaks": streaks,
        }

    ctrl = diag["control"]
    cand = diag["candidate"]
    c_arm = arms["control"]
    k_arm = arms["candidate"]

    lines = []
    a = lines.append
    a("# Phase 3.7 HOLD-after-Deferral Diagnostic Report")
    a("")
    a("**Date:** 2026-12-30  ")
    a("**Status:** Diagnostic complete; no new matches run; no jar or source changes  ")
    a("**Mod:** RW Commander Decision Classifier on RWX 1.2.1  ")
    a("**Frozen jar:** `dist/rw-commander.jar` — 45,427,268 bytes  ")
    a("**SHA-256:** `98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`  ")
    a("**Evidence JSON:** `PHASE37_HOLD_DIAGNOSTIC.json`  ")
    a("**Analyzer:** `dev-tests/analyze_phase37_diagnostic.py`  ")
    a("**Report renderer:** `dev-tests/write_phase37_report.py`")
    a("")
    a("## Evidence sources")
    a("")
    a("- Control (100 active matches): `PHASE36_ECONOMY_LARGE_BATCH1_RESULTS.json`, "
      "`PHASE36_ECONOMY_LARGE_BATCH2_RESULTS.json`, `PHASE36_ECONOMY_LARGE_BATCH3_RESULTS.json` "
      "(Phase 3.6 active arm, `economy.buildReserveFactor=1.0`).")
    a("- Candidate (100 active matches): `PHASE36_BRF0_CANDIDATE_RESULTS.json` "
      "(same jar, `economy.buildReserveFactor=0.0` via `dev-tests/rwcommander-scoring.brf0.properties`).")
    a("- Both arms: 50 seeds `20270001`-`20270050`, both target teams, map "
      "`[p3]King of the Middle_spectator_1v1 (2AI).tmx`, 36,000-tick cap, Impossible difficulty.")
    a("- Per-decision evidence comes from the commander JSONL journals referenced by each result; "
      "no journal was modified.")
    a("")
    a("## Definitions and done-when")
    a("")
    a("- **Deferral decision:** a decision where the `expand` or `produce` option has "
      "`economyDeferred=true`.")
    a("- **HOLD-after-deferral:** a deferral decision whose chosen/executed option is `hold`. "
      "Hold rate = holds / deferral decisions.")
    a("- **Reference cost (`ref`):** cheapest currently legal build/production action cost recorded "
      "in the economy assessment (`referenceCost`).")
    a("- **Spendable:** `max(0, balance - effectiveReserve)` as recorded in the journal.")
    a("- **Quality gate:** `quality < minQuality` with `minQuality=0.20`.")
    a("- **Reserve-binding at cheapest cost:** `balance >= ref` and `spendable < ref`; the reserve, "
      "not the raw account balance, blocks the cheapest action.")
    a("- **Balance below cheapest cost:** `balance < ref`; even with zero reserve the cheapest "
      "action is unaffordable.")
    a("- **Outcome:** `win` = commander-team win, `loss` = commander-team loss, `timeout` = "
      "tick-limit/other (counted separately; excluded from decided win rate in the prior benchmark).")
    a("- **Later accepted same-family order:** a later accepted order in the same match whose "
      "chosen/executed family is `expand` or `produce` for a family that was deferred at this decision.")
    a("- **Spendable buckets:** `<0.2x`, `0.2-0.5x`, `0.5-1x`, `1-2x` of `referenceCost`.")
    a("- **Done when:** every hold is classified by cause; loop/timing vs genuine credit shortage is "
      "concluded with numbers; one next fix is proposed without changing the jar.")
    a("")

    a("## Conclusions")
    a("")
    a(f"1. **The dominant problem is genuine credit starvation ending in zero income, not reserve "
      f"thresholds or decision timing.** In control, {ctrl['holds']}/{ctrl['deferralDecisions']} "
      f"deferral decisions ({fmt(ctrl['holdPct'],2)}%) ended in HOLD; in candidate, "
      f"{cand['holds']}/{cand['deferralDecisions']} ({fmt(cand['holdPct'],2)}%). "
      f"`incomeRate` was 0 in "
      f"{sum(1 for r in c_arm['holds'] if (r['incomeRate'] or 0) <= 0)}/{len(c_arm['holds'])} "
      f"({fmt(pct(sum(1 for r in c_arm['holds'] if (r['incomeRate'] or 0) <= 0), len(c_arm['holds'])),1)}%) "
      f"control holds and {sum(1 for r in k_arm['holds'] if (r['incomeRate'] or 0) <= 0)}/{len(k_arm['holds'])} "
      f"({fmt(pct(sum(1 for r in k_arm['holds'] if (r['incomeRate'] or 0) <= 0), len(k_arm['holds'])),1)}%) "
      f"candidate holds.")
    c_zero = sum(1 for r in c_arm["holds"] if (r["incomeRate"] or 0) <= 0 and r["laterAny"])
    k_zero = sum(1 for r in k_arm["holds"] if (r["incomeRate"] or 0) <= 0 and r["laterAny"])
    c_pos = [r for r in c_arm["holds"] if (r["incomeRate"] or 0) > 0]
    k_pos = [r for r in k_arm["holds"] if (r["incomeRate"] or 0) > 0]
    a(f"   In zero-income holds, a later accepted same-family order occurred **0 times** "
      f"(control {c_zero}/{sum(1 for r in c_arm['holds'] if (r['incomeRate'] or 0) <= 0)}, "
      f"candidate {k_zero}/{sum(1 for r in k_arm['holds'] if (r['incomeRate'] or 0) <= 0)}). "
      f"In positive-income holds it occurred {sum(r['laterAny'] for r in c_pos)}/{len(c_pos)} "
      f"({fmt(pct(sum(r['laterAny'] for r in c_pos), len(c_pos)),1)}%) control and "
      f"{sum(r['laterAny'] for r in k_pos)}/{len(k_pos)} "
      f"({fmt(pct(sum(r['laterAny'] for r in k_pos), len(k_pos)),1)}%) candidate. "
      f"A zero-income hold is effectively an absorbing deadlock.")
    a(f"2. **Reserve/quality thresholds are secondary.** Reserve-binding holds are only "
      f"{round(ctrl['holdsSummary']['reserveBindingAtRefPct']*ctrl['holds']/100)}/{ctrl['holds']} "
      f"({ctrl['holdsSummary']['reserveBindingAtRefPct']:.1f}%) of control holds and "
      f"{round(cand['holdsSummary']['reserveBindingAtRefPct']*cand['holds']/100)}/{cand['holds']} "
      f"({cand['holdsSummary']['reserveBindingAtRefPct']:.1f}%) of candidate holds; "
      f"quality-blocked holds are {ctrl['holdsSummary']['qualityBlockedPct']:.1f}% and "
      f"{cand['holdsSummary']['qualityBlockedPct']:.1f}%. Balance is already below the cheapest "
      f"action cost in {ctrl['holdsSummary']['balanceBelowRefPct']:.1f}% / "
      f"{cand['holdsSummary']['balanceBelowRefPct']:.1f}%, and spendable is below reference in "
      f"{ctrl['holdsSummary']['spendableBelowRefPct']:.1f}% / "
      f"{cand['holdsSummary']['spendableBelowRefPct']:.1f}%.")
    a(f"3. **Repeated holds are real but are a symptom of the zero-income state.** "
      f"Control has {len(c_arm['streaks'])} hold streaks, mean length "
      f"{len(c_arm['holds'])/len(c_arm['streaks']):.2f}, max "
      f"{max(length for _, length in c_arm['streaks'])}; candidate has {len(k_arm['streaks'])} streaks, "
      f"mean {len(k_arm['holds'])/len(k_arm['streaks']):.2f}, max "
      f"{max(length for _, length in k_arm['streaks'])}. Lowering the reserve shortened streaks but did not "
      f"eliminate zero-income holds. Waiting one decision did not fix credits: next-decision "
      f"balance delta had median 0.0 and increased in only "
      f"{ctrl['laterAccepted']['nextBalanceIncreased']}/{ctrl['laterAccepted']['nextBalanceDelta']['n']} "
      f"control holds and {cand['laterAccepted']['nextBalanceIncreased']}/"
      f"{cand['laterAccepted']['nextBalanceDelta']['n']} candidate holds.")
    a("")

    a("## Table 1 - Headline HOLD-after-deferral by arm")
    a("")
    a("| Metric | Control (buildReserveFactor=1.0) | Candidate (buildReserveFactor=0.0) |")
    a("|---|---:|---:|")
    a(f"| Matches | {ctrl['matches']} | {cand['matches']} |")
    a(f"| Deferral decisions | {ctrl['deferralDecisions']} | {cand['deferralDecisions']} |")
    a(f"| HOLD-after-deferral | {ctrl['holds']} | {cand['holds']} |")
    a(f"| Hold rate | {fmt(ctrl['holdPct'],2)}% | {fmt(cand['holdPct'],2)}% |")
    a(f"| Non-HOLD deferral decisions | {ctrl['nonholds']} | {cand['nonholds']} |")
    a(f"| Hold matches (distinct) | {ctrl['holdsSummary']['nMatches']} | "
      f"{cand['holdsSummary']['nMatches']} |")
    a(f"| Median balance at hold | {fmt(ctrl['holdsSummary']['balance']['median'],2)} | "
      f"{fmt(cand['holdsSummary']['balance']['median'],2)} |")
    a(f"| Median spendable at hold | {fmt(ctrl['holdsSummary']['spendable']['median'],2)} | "
      f"{fmt(cand['holdsSummary']['spendable']['median'],2)} |")
    a(f"| Median reference cost at hold | {fmt(ctrl['holdsSummary']['referenceCost']['median'],2)} | "
      f"{fmt(cand['holdsSummary']['referenceCost']['median'],2)} |")
    a(f"| Median income rate at hold | {fmt(ctrl['holdsSummary']['incomeRate']['median'],2)} | "
      f"{fmt(cand['holdsSummary']['incomeRate']['median'],2)} |")
    a(f"| Zero income at hold | "
      f"{sum(1 for r in c_arm['holds'] if (r['incomeRate'] or 0) <= 0)}/{ctrl['holds']} | "
      f"{sum(1 for r in k_arm['holds'] if (r['incomeRate'] or 0) <= 0)}/{cand['holds']} |")
    a(f"| No extractor in own units at hold | {c_arm['extractor0']}/{ctrl['holds']} | "
      f"{k_arm['extractor0']}/{cand['holds']} |")
    a(f"| Balance < reference cost | {round(ctrl['holdsSummary']['balanceBelowRefPct']*ctrl['holds']/100)}/"
      f"{ctrl['holds']} ({fmt(ctrl['holdsSummary']['balanceBelowRefPct'],1)}%) | "
      f"{round(cand['holdsSummary']['balanceBelowRefPct']*cand['holds']/100)}/{cand['holds']} "
      f"({fmt(cand['holdsSummary']['balanceBelowRefPct'],1)}%) |")
    a(f"| Spendable < reference cost | "
      f"{round(ctrl['holdsSummary']['spendableBelowRefPct']*ctrl['holds']/100)}/{ctrl['holds']} "
      f"({fmt(ctrl['holdsSummary']['spendableBelowRefPct'],1)}%) | "
      f"{round(cand['holdsSummary']['spendableBelowRefPct']*cand['holds']/100)}/{cand['holds']} "
      f"({fmt(cand['holdsSummary']['spendableBelowRefPct'],1)}%) |")
    a(f"| Reserve-binding at cheapest cost | "
      f"{round(ctrl['holdsSummary']['reserveBindingAtRefPct']*ctrl['holds']/100)}/{ctrl['holds']} "
      f"({fmt(ctrl['holdsSummary']['reserveBindingAtRefPct'],1)}%) | "
      f"{round(cand['holdsSummary']['reserveBindingAtRefPct']*cand['holds']/100)}/{cand['holds']} "
      f"({fmt(cand['holdsSummary']['reserveBindingAtRefPct'],1)}%) |")
    a(f"| Quality-blocked (quality < 0.20) | "
      f"{round(ctrl['holdsSummary']['qualityBlockedPct']*ctrl['holds']/100)}/{ctrl['holds']} "
      f"({fmt(ctrl['holdsSummary']['qualityBlockedPct'],1)}%) | "
      f"{round(cand['holdsSummary']['qualityBlockedPct']*cand['holds']/100)}/{cand['holds']} "
      f"({fmt(cand['holdsSummary']['qualityBlockedPct'],1)}%) |")
    a(f"| Base under attack at hold | {ctrl['holdsSummary']['underAttackCount']}/{ctrl['holds']} "
      f"({fmt(ctrl['holdsSummary']['baseUnderAttackPct'],1)}%) | "
      f"{cand['holdsSummary']['underAttackCount']}/{cand['holds']} "
      f"({fmt(cand['holdsSummary']['baseUnderAttackPct'],1)}%) |")
    a(f"| Later accepted same-family order | "
      f"{round(ctrl['holdsSummary']['laterAnyPct']*ctrl['holds']/100)}/{ctrl['holds']} "
      f"({fmt(ctrl['holdsSummary']['laterAnyPct'],1)}%) | "
      f"{round(cand['holdsSummary']['laterAnyPct']*cand['holds']/100)}/{cand['holds']} "
      f"({fmt(cand['holdsSummary']['laterAnyPct'],1)}%) |")
    hold_or, hold_p = fisher_exact([[ctrl["holds"], ctrl["nonholds"]],
                                     [cand["holds"], cand["nonholds"]]])
    a("")
    a(f"Fisher exact test for hold rate (control vs candidate): OR = {hold_or:.4f}, p = {hold_p:.3g}. "
      "The lower reserve significantly reduced hold rate, but the preceding Phase 3.6 paired report "
      "already found this candidate did not improve win rate and was DO NOT ADOPT.")
    a("")

    a("## Table 2 - HOLD-after-deferral by match outcome")
    a("")
    a("| Arm | Outcome | Deferral decisions | Holds | Hold rate | Median balance | "
      "Median income | Median ref | Reserve-binding | Later accepted |")
    a("|---|---|---:|---:|---:|---:|---:|---:|---:|---:|")
    for arm_name, arm_obj in (("Control", ctrl), ("Candidate", cand)):
        for oc in ("win", "loss", "timeout"):
            b = arm_obj["byOutcome"][oc]
            hs = b["holdsSummary"]
            n = hs["n"]
            a(f"| {arm_name} | {oc} | {b['deferralDecisions']} | {b['holds']} | "
              f"{fmt(b['holdPct'],2)}% | {fmt(hs['balance']['median'],2)} | "
              f"{fmt(hs['incomeRate']['median'],2)} | {fmt(hs['referenceCost']['median'],2)} | "
              f"{round(hs['reserveBindingAtRefPct']*n/100)}/{n} | "
              f"{round(hs['laterAnyPct']*n/100)}/{n} |")
    a("")
    a("Losses dominate: 118/124 control holds (95.2%) and 63/71 candidate holds (88.7%) "
      "occur in matches that ended in loss. Wins contain only 4/124 and 3/71 holds.")
    a("")

    a("## Table 3 - Mutually exclusive cause classification of holds")
    a("")
    a("Classes: **A** quality-blocked (`quality < 0.20`); **B** not quality-blocked and "
      "reserve-binding at cheapest cost (`balance >= ref`, `spendable < ref`); **C** not "
      "quality-blocked and `balance < ref` (cheapest action unaffordable even with zero reserve); "
      "**D** `spendable >= ref` but the specific requested order was still unaffordable.")
    a("")
    a("| Class | Control n (%) | Control median balance | Control median income | "
      "Control income=0 | Control later accepted | Candidate n (%) | Candidate median balance | "
      "Candidate median income | Candidate income=0 | Candidate later accepted |")
    a("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
    labels = {"A": "A. Quality-blocked", "B": "B. Reserve-binding only",
              "C": "C. Balance < ref", "D": "D. Affords ref, order cost > spendable"}
    for k in ("A", "B", "C", "D"):
        cs = c_arm["classes"][k]
        ks = k_arm["classes"][k]

        def desc(xs, den):
            if not xs:
                return "0 (0.0%)", "-", "-", "0", "0"
            return (f"{len(xs)} ({fmt(pct(len(xs), den),1)}%)",
                    fmt(med([x["balance"] for x in xs]), 2),
                    fmt(med([x["incomeRate"] for x in xs]), 2),
                    str(sum(1 for x in xs if (x["incomeRate"] or 0) <= 0)),
                    str(sum(1 for x in xs if x["laterAny"])))
        cd = desc(cs, len(c_arm["holds"]))
        kd = desc(ks, len(k_arm["holds"]))
        a(f"| {labels[k]} | {cd[0]} | {cd[1]} | {cd[2]} | {cd[3]} | {cd[4]} | "
          f"{kd[0]} | {kd[1]} | {kd[2]} | {kd[3]} | {kd[4]} |")
    a("")
    a("Note: reserve-binding at reference cost includes 2 control quality-blocked holds as well; "
      "the direct reserve-binding count is 15/124 (12.1%) control and 3/71 (4.2%) candidate. "
      "Base-under-attack reserve is zero in both configs (`defendDrawFactor=1.5`), so the "
      "defense exception cannot explain the holds; all 40/40 under-attack control holds and "
      "33/33 under-attack candidate holds already had `balance < ref`.")
    a("")

    a("## Table 4 - Holds by spendable/reference-cost bucket")
    a("")
    a("| Bucket (spendable/ref) | Control n | Control median balance | Control median spendable | "
      "Control median income | Control later accepted | Candidate n | Candidate median balance | "
      "Candidate median spendable | Candidate median income | Candidate later accepted |")
    a("|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
    for bucket_label in ("<0.2x", "0.2-0.5x", "0.5-1x", "1-2x"):
        cb = ctrl["holdBySpendableBucket"].get(bucket_label)
        kb = cand["holdBySpendableBucket"].get(bucket_label)
        def buck(b):
            if not b:
                return "0", "-", "-", "-", "0"
            return (str(b["n"]), fmt(b["balance"]["median"], 2),
                    fmt(b["spendable"]["median"], 2), fmt(b["incomeRate"]["median"], 2),
                    str(round(b["laterAnyPct"] * b["n"] / 100)))
        cbv = buck(cb)
        kbv = buck(kb)
        a(f"| {bucket_label} | {cbv[0]} | {cbv[1]} | {cbv[2]} | {cbv[3]} | {cbv[4]} | "
          f"{kbv[0]} | {kbv[1]} | {kbv[2]} | {kbv[3]} | {kbv[4]} |")
    a("")
    a("The `<0.2x` bucket is the quality-gate floor: it has zero spendable by definition and "
      "contains most control holds (97/124). Holds in that bucket have zero median income and "
      "rarely recover (6/97 control, 2/27 candidate); recovery is concentrated in the "
      "reserve-binding holds above the quality floor (Table 3).")
    a("")

    a("## Table 5 - Hold-loop/streak evidence")
    a("")
    a("| Metric | Control | Candidate |")
    a("|---|---:|---:|")
    for oc in ("win", "loss", "timeout", "all"):
        if oc == "all":
            cs = c_arm["streaks"]
            ks = k_arm["streaks"]
        else:
            cs = [(o, length) for o, length in c_arm["streaks"] if o == oc]
            ks = [(o, length) for o, length in k_arm["streaks"] if o == oc]
        def sdesc(ss):
            if not ss:
                return "0 streaks / 0 holds / 0 max"
            return (f"{len(ss)} streaks / {sum(length for _, length in ss)} holds / max "
                    f"{max(length for _, length in ss)}")
        a(f"| {oc} | {sdesc(cs)} | {sdesc(ks)} |")
    c_dist = Counter(length for _, length in c_arm["streaks"])
    k_dist = Counter(length for _, length in k_arm["streaks"])
    a("")
    a(f"Control hold-streak distribution: {dict(sorted(c_dist.items()))}. "
      f"Candidate: {dict(sorted(k_dist.items()))}. "
      f"In control, 112/124 holds (90.3%) are in streaks of length >=2 and 74/124 (59.7%) "
      f"are in streaks of length >=18; in candidate, 58/71 (81.7%) are in streaks >=2 and none "
      f"are >=10. All streaks of length >=10 occurred in loss matches.")
    a("")

    a("## Hold-reason and category notes")
    a("")
    for arm_name, arm_obj in (("Control", ctrl), ("Candidate", cand)):
        reasons = ", ".join(f"`{k}`={v}" for k, v in sorted(arm_obj["holdReasons"].items()))
        a(f"- {arm_name} hold reasons: {reasons}.")
    a("- Every HOLD deferral included `expand`; `produce` was also deferred in 79/124 (63.7%) "
      "control holds and 59/71 (83.1%) candidate holds.")
    a("- `extractor` count was zero in 102/124 (82.3%) control holds and 45/71 (63.4%) candidate "
      "holds, consistent with the `incomeRate=0` findings.")
    a("")

    a("## Proposed next fix (not implemented, not run)")
    a("")
    a("**Behavior fix: income-first emergency override when income is zero.** When the economy "
      "assessment reports `incomeRate <= 0` (equivalently, no live income capability) and an "
      "affordable income-producing `expand` action exists, treat that action as an emergency: "
      "exempt it from the base-under-attack defense reserve (allow it to use the reserve down to "
      "the action cost) and score it above non-defense options until income capability is "
      "restored. This is a behavior change, not another reserve/minQuality threshold tune.")
    a("")
    a("**Why this one:** zero-income holds never recovered with a later accepted same-family order "
      "(0/99 control, 0/45 candidate), while positive-income holds recovered in 16/25 and 11/26; "
      "reserve-binding at cheapest cost accounts for only 15/124 and 3/71 holds. A threshold "
      "change cannot create credits once `balance < ref`; preventing the zero-income state is the "
      "only lever supported by the evidence.")
    a("")
    a("**Next test, if approved:** preregister and run the same 50 seeds x both teams (100 active "
      "matches) with this behavior flag off vs on, same jar/map/difficulty/tick cap; measure "
      "accepted economy orders and credits, zero-income hold rate, HOLD-after-deferral, L1/L2 "
      "holds, win rate with 95% Wilson CIs, paired win-rate difference with a non-inferiority "
      "lower bound of -5 pp, and the 0 failed orders / 0 errors guardrail. Do not adopt solely "
      "on mechanism metrics.")
    a("")
    a("## Known defer-reason string issue (left untouched)")
    a("")
    a("`EconomyQuality.deferReason()` always formats `deferred by economy quality X < min Y` "
      "even when `X >= Y`, e.g., `bench-kingmiddle-t1-active-s20270001` seq 27: quality 0.3699, "
      "min 0.200, reason `deferred by economy quality 0.370 < min 0.200 (...)` because the "
      "specific action cost exceeded spendable. This diagnostic uses numeric fields, not that "
      "string. Per instruction, the string in the frozen jar was not modified.")
    a("")
    a("## Limits")
    a("")
    a("- Observational analysis of existing logs; the engine global seed is uncontrolled and the "
      "two arms are not deterministic pairs, so mechanism associations are not causal proof.")
    a("- Zero-income is recorded from the economy assessment (`incomeRate`); the diagnostic does "
      "not distinguish destroyed extractors from extractors that never existed.")
    a("- Small subgroups (wins, timeouts, reserve-binding holds) have limited counts; percentages "
      "are descriptive.")
    a("- No new benchmark was run for this report; the candidate win-rate result remains DO NOT "
      "ADOPT from `PHASE36_BRF0_PAIRED_REPORT.md`.")
    a("")

    REPORT_PATH.write_text("\n".join(lines), encoding="utf-8")
    print(f"wrote {REPORT_PATH} ({len(lines)} lines)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
