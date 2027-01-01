#!/usr/bin/env python3
"""Compare the reconstructed Phase 1 jar with 0.1.0 and Phase 3.6 on the 100-match protocol."""
from __future__ import annotations

import json
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
sys.path.insert(0, str(HERE))
from analyze_0_1_0_baseline import summarize  # noqa: E402
from scipy.stats import fisher_exact, mannwhitneyu  # noqa: E402


def load(path: Path):
    return json.loads(path.read_text(encoding="utf-8"))


def main():
    p1_payload = load(ROOT / "PHASE1_RECON_RESULTS.json")
    b0_payload = load(ROOT / "PHASE36_0_1_0_BASELINE_RESULTS.json")
    neutral_payload = load(ROOT / "PHASE3_NEUTRAL_RESULTS.json")
    r36 = []
    for n in (1, 2, 3):
        r36 += load(ROOT / f"PHASE36_ECONOMY_LARGE_BATCH{n}_RESULTS.json")["results"]

    p1 = p1_payload["results"]
    b0 = b0_payload["results"]
    s1, s0, s36, sn = summarize(p1), summarize(b0), summarize(r36), summarize(neutral_payload["results"])

    def fisher(a, b):
        return {
            "decidedP": fisher_exact([[a["win"], a["loss"]], [b["win"], b["loss"]]])[1],
            "winShareP": fisher_exact([[a["win"], a["matches"] - a["win"]],
                                        [b["win"], b["matches"] - b["win"]]])[1],
        }

    d1 = [int(r.get("durationTicks") or 0) for r in p1]
    d0 = [int(r.get("durationTicks") or 0) for r in b0]
    out = {
        "phase1_recon": {
            "jarPath": p1_payload["jarPath"],
            "jarSha256": p1_payload["jarSha256"],
            "reconstruction": "0.1.0 jar + documented Phase 1 Validator/lease fixes; original Phase 1 jar missing",
            "map": p1_payload["map"],
            "ticks": p1_payload["ticks"],
            "interval": p1_payload["interval"],
            "seeds": p1_payload["seeds"],
            **s1,
        },
        "baseline_0_1_0": {
            "jarPath": b0_payload["jarPath"],
            "jarSha256": b0_payload["jarSha256"],
            **s0,
        },
        "phase36": {**s36},
        "phase3_neutral": {**sn},
        "comparisons": {
            "phase1_recon_vs_0_1_0": {
                "decidedDeltaPp": s1["decidedPct"] - s0["decidedPct"],
                "winShareDeltaPp": s1["winSharePct"] - s0["winSharePct"],
                "l1HoldDeltaPp": s1["l1HoldPct"] - s0["l1HoldPct"],
                "l2HoldDeltaPp": s1["l2HoldPct"] - s0["l2HoldPct"],
                "meanDurationDeltaTicks": s1["meanDurationTicks"] - s0["meanDurationTicks"],
                "durationMannWhitneyP": mannwhitneyu(d1, d0, alternative="two-sided")[1],
                **fisher(s1, s0),
            },
            "phase1_recon_vs_phase36": {
                "decidedDeltaPp": s1["decidedPct"] - s36["decidedPct"],
                "winShareDeltaPp": s1["winSharePct"] - s36["winSharePct"],
                **fisher(s1, s36),
            },
            "phase1_recon_vs_phase3_neutral": {
                "decidedDeltaPp": s1["decidedPct"] - sn["decidedPct"],
                "winShareDeltaPp": s1["winSharePct"] - sn["winSharePct"],
                **fisher(s1, sn),
            },
        },
        "unknowns": [
            {"name": r["name"], "result": r["result"], "durationTicks": r.get("durationTicks"),
             "winnerTeams": r.get("winnerTeams"), "remainingTeams": r.get("remainingTeams")}
            for r in p1 if r.get("result") not in ("commander-team win", "commander-team loss")
        ],
    }
    out_path = ROOT / "PHASE1_RECON_ANALYSIS.json"
    out_path.write_text(json.dumps(out, indent=2), encoding="utf-8")
    print(json.dumps(out, indent=2))


if __name__ == "__main__":
    main()
