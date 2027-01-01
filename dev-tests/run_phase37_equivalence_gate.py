#!/usr/bin/env python3
"""Phase 3.7 hard pre-run gate: flag-false candidate equivalence.

Runs:
  1. existing headless regression suite (--quick) with the candidate jar injected;
  2. Phase37IncomeFirstProbe against candidate classes;
  3. deterministic frozen-vs-candidate decision probe (identical fixed inputs -> identical output);
  4. paired frozen-vs-candidate smoke matches at flag=false (process/error health only; exact
     match output is not deterministic even for frozen-vs-frozen, verified by a frozen control).

Writes the gate evidence to PHASE37_FLAGFALSE_EQUIVALENCE.txt and the full logs under
dev-tests/_ablation_tmp/phase37-gate/.
"""
from __future__ import annotations

import hashlib
import io
import json
import subprocess
import sys
import time
from concurrent.futures import ThreadPoolExecutor
from contextlib import redirect_stdout
from datetime import datetime
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
sys.path.insert(0, str(HERE))
import run_ab as ab  # noqa: E402
import run_regression as reg  # noqa: E402

FROZEN_JAR = ROOT / "dist/rw-commander.jar"
CANDIDATE_JAR = ROOT / "dist/rw-commander-income-first.jar"
EXPECTED_FROZEN_SHA = "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8"
GATE_DIR = HERE / "_ablation_tmp/phase37-gate"
OUT_TXT = ROOT / "PHASE37_FLAGFALSE_EQUIVALENCE.txt"
DIFF_TXT = ROOT / "PHASE37_SOURCE_DIFF.patch"
BASELINE_SRC = HERE / "_ablation_tmp/phase37-baseline-src"

MAP = "[p3]King of the Middle_spectator_1v1 (2AI).tmx"
TICKS = 12000
INTERVAL = 480
SEED = 20270001
VOLATILE_KEYS = {"ts", "matchId", "latencyMs", "totalLatencyMs"}


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def normalize(value):
    if isinstance(value, dict):
        return {k: normalize(v) for k, v in value.items() if k not in VOLATILE_KEYS}
    if isinstance(value, list):
        return [normalize(v) for v in value]
    return value


def run_probe() -> tuple[int, str]:
    cp = ";".join(str(x) for x in [
        ROOT / "rw-commander-mod/build/classes",
        ROOT / "rwx/mod-api/build/libs/mod-api-1.2.1.jar",
        ROOT / "libs/onnxruntime-1.32.0.jar",
        reg.DESKTOP_JAR,
    ])
    classes = ROOT / "dev-tests/classes"
    classes.mkdir(parents=True, exist_ok=True)
    javac = reg.JDK_BIN / ("javac.exe" if (reg.JDK_BIN / "javac.exe").exists() else "javac")
    c = subprocess.run([str(javac), "-encoding", "UTF-8", "-cp", cp, "-d", str(classes),
                         str(ROOT / "dev-tests/Phase37IncomeFirstProbe.java")],
                        capture_output=True, text=True, cwd=str(ROOT))
    if c.returncode != 0:
        return c.returncode, c.stdout + c.stderr
    r = subprocess.run([str(reg.JAVA), "-cp", str(classes) + ";" + cp,
                         "rwcommander.Phase37IncomeFirstProbe"],
                        capture_output=True, text=True, cwd=str(ROOT))
    return r.returncode, r.stdout + r.stderr


def run_equivalence_probe() -> tuple[int, str, int, str]:
    cp_base = ";".join(str(x) for x in [
        ROOT / "rwx/mod-api/build/libs/mod-api-1.2.1.jar",
        ROOT / "libs/onnxruntime-1.32.0.jar",
        reg.DESKTOP_JAR,
    ])
    classes = ROOT / "dev-tests/classes-equiv"
    classes.mkdir(parents=True, exist_ok=True)
    javac = reg.JDK_BIN / ("javac.exe" if (reg.JDK_BIN / "javac.exe").exists() else "javac")
    c = subprocess.run([str(javac), "-encoding", "UTF-8",
                         "-cp", str(FROZEN_JAR) + ";" + cp_base,
                         "-d", str(classes),
                         str(ROOT / "dev-tests/Phase37EquivalenceProbe.java")],
                        capture_output=True, text=True, cwd=str(ROOT))
    if c.returncode != 0:
        msg = c.stdout + c.stderr
        return c.returncode, msg, c.returncode, msg
    outs = []
    for jar in (FROZEN_JAR, CANDIDATE_JAR):
        r = subprocess.run([str(reg.JAVA), "-cp",
                             str(classes) + ";" + str(jar) + ";" + cp_base,
                             "rwcommander.Phase37EquivalenceProbe"],
                            capture_output=True, text=True, cwd=str(ROOT))
        outs.append((r.returncode, r.stdout + r.stderr))
    (GATE_DIR / "equiv-frozen.log").write_text(outs[0][1], encoding="utf-8")
    (GATE_DIR / "equiv-candidate.log").write_text(outs[1][1], encoding="utf-8")
    return outs[0][0], outs[0][1], outs[1][0], outs[1][1]


def run_regression(candidate_runs: Path) -> tuple[int, str]:
    saved_jar, saved_runs = reg.MOD_JAR, reg.RUNS
    reg.MOD_JAR = CANDIDATE_JAR
    reg.RUNS = candidate_runs
    old_argv = sys.argv
    sys.argv = ["run_regression.py", "--quick"]
    buf = io.StringIO()
    try:
        with redirect_stdout(buf):
            rc = reg.main()
    finally:
        sys.argv = old_argv
        reg.MOD_JAR = saved_jar
        reg.RUNS = saved_runs
    return int(rc), buf.getvalue()


def run_match(label: str, jar: Path, target_team: int):
    saved_jar, saved_runs = reg.MOD_JAR, reg.RUNS
    reg.MOD_JAR = jar
    reg.RUNS = GATE_DIR / "runs"
    name = f"gate-{label}-t{target_team}-s{SEED}"
    try:
        result = reg.run_match(name, TICKS, props={
            "rwcommander.targetTeam": target_team,
            "rwcommander.observeOnly": "false",
            "rwcommander.team1.rng_seed": SEED,
            "rwcommander.tickIntervalTicks": INTERVAL,
        }, map_name=MAP, prefs_text=ab.impossible_prefs())
    finally:
        reg.MOD_JAR = saved_jar
        reg.RUNS = saved_runs
    analyzed = ab.analyze(result, TICKS, target_team, False, MAP, SEED)
    analyzed["_entries_normalized"] = normalize(result["entries"])
    analyzed["_arch_entries_normalized"] = normalize(result["arch_journal_entries"])
    analyzed["_enemy_entries_normalized"] = normalize(result["enemy_entries"])
    return analyzed


def compare_pair(team: int, frozen, candidate) -> dict:
    keys = ["rc", "result", "commanderTeamWon", "decisions", "l2Choices", "l1Choices",
            "orderResults", "failedOrders", "reportMeta", "categories", "modes"]
    mismatches = {}
    for k in keys:
        if frozen.get(k) != candidate.get(k):
            mismatches[k] = {"frozen": frozen.get(k), "candidate": candidate.get(k)}
    for k in ("_entries_normalized", "_arch_entries_normalized", "_enemy_entries_normalized"):
        if frozen.get(k) != candidate.get(k):
            mismatches[k] = "DIFF"
    return {
        "team": team,
        "equal": not mismatches,
        "mismatches": mismatches,
        "frozen": {k: frozen.get(k) for k in keys},
        "candidate": {k: candidate.get(k) for k in keys},
        "entryCountFrozen": len(frozen["_entries_normalized"]),
        "entryCountCandidate": len(candidate["_entries_normalized"]),
    }


def main() -> int:
    t0 = time.time()
    if not CANDIDATE_JAR.is_file():
        raise SystemExit(f"missing candidate jar: {CANDIDATE_JAR}")
    frozen_sha = sha256(FROZEN_JAR)
    candidate_sha = sha256(CANDIDATE_JAR)
    if frozen_sha != EXPECTED_FROZEN_SHA:
        raise SystemExit(f"frozen jar changed: {frozen_sha} != {EXPECTED_FROZEN_SHA}")

    GATE_DIR.mkdir(parents=True, exist_ok=True)

    # Source diff evidence: our edits relative to the pre-edit snapshot of src+assets.
    if BASELINE_SRC.is_dir():
        diff_parts = []
        for sub in ("src", "assets"):
            diff_proc = subprocess.run(
                ["diff", "-ru", str(BASELINE_SRC / sub), str(ROOT / "rw-commander-mod" / sub)],
                capture_output=True, text=True)
            diff_parts.append(diff_proc.stdout)
        DIFF_TXT.write_text("".join(diff_parts), encoding="utf-8")

    print("== 1. regression suite with candidate jar (flag=false) ==", flush=True)
    reg_rc, reg_out = run_regression(GATE_DIR / "regression-runs")
    (GATE_DIR / "regression.log").write_text(reg_out, encoding="utf-8")
    print(f"   regression rc={reg_rc}; tail:", flush=True)
    print("\n".join(reg_out.splitlines()[-8:]), flush=True)

    print("== 2. Phase37IncomeFirstProbe ==", flush=True)
    probe_rc, probe_out = run_probe()
    (GATE_DIR / "phase37-probe.log").write_text(probe_out, encoding="utf-8")
    print(f"   probe rc={probe_rc}; tail:", flush=True)
    print("\n".join(probe_out.splitlines()[-6:]), flush=True)

    print("== 2b. deterministic frozen-vs-candidate decision probe (flag=false) ==", flush=True)
    eq = run_equivalence_probe()
    print(f"   frozen rc={eq[0]} candidate rc={eq[2]} outputs_equal={eq[1] == eq[3]}", flush=True)

    print("== 3. paired frozen-vs-candidate flag=false smoke matches (health) ==", flush=True)
    jobs = []
    for team in (1, 2):
        jobs.append(("frozen", FROZEN_JAR, team))
        jobs.append(("candidate", CANDIDATE_JAR, team))
        jobs.append(("frozen-ctl", FROZEN_JAR, team))
    results = {}
    with ThreadPoolExecutor(max_workers=4) as ex:
        futs = {ex.submit(run_match, label, jar, team): (label, team)
                for label, jar, team in jobs}
        for fut, key in futs.items():
            results[key] = fut.result()
            r = results[key]
            print(f"   {key[0]} team={key[1]} rc={r['rc']} result={r['result']} "
                  f"decisions={r['decisions']} failed={r['failedOrders']} "
                  f"errors={r['reportMeta'].get('error_count')}", flush=True)

    pairs = []
    for team in (1, 2):
        pairs.append(compare_pair(team, results[("frozen", team)],
                                   results[("candidate", team)]))
    frozen_control_equal = []
    for team in (1, 2):
        frozen_control_equal.append(
            compare_pair(team, results[("frozen", team)],
                          results[("frozen-ctl", team)])["equal"])

    smoke_healthy = all(
        r["rc"] == 0 and r["reportMeta"].get("error_count") == 0 and r["failedOrders"] == 0
        for r in results.values())
    gate_passed = (reg_rc == 0 and probe_rc == 0 and eq[0] == 0 and eq[2] == 0
                    and eq[1] == eq[3] and smoke_healthy)
    lines = []
    lines.append("Phase 3.7 flag-false equivalence hard gate")
    lines.append("Date: " + datetime.now().isoformat(timespec="seconds"))
    lines.append("Result: " + ("PASS" if gate_passed else "FAIL"))
    lines.append("")
    lines.append("Frozen jar unchanged:")
    lines.append(f"  path: {FROZEN_JAR}")
    lines.append(f"  size: {FROZEN_JAR.stat().st_size} bytes")
    lines.append(f"  sha256: {frozen_sha}")
    lines.append("Candidate jar (built from the same source plus the disabled-by-default flag):")
    lines.append(f"  path: {CANDIDATE_JAR}")
    lines.append(f"  size: {CANDIDATE_JAR.stat().st_size} bytes")
    lines.append(f"  sha256: {candidate_sha}")
    lines.append("")
    lines.append("Build command:")
    lines.append("  bash dev-tests/build_income_first_candidate.sh")
    lines.append("")
    lines.append("Source revision:")
    head = subprocess.run(["git", "rev-parse", "HEAD"], capture_output=True, text=True,
                           cwd=str(ROOT)).stdout.strip()
    lines.append(f"  git HEAD: {head}")
    lines.append(f"  pre-edit snapshot: {BASELINE_SRC}")
    lines.append(f"  diff (src+assets): {DIFF_TXT} ({DIFF_TXT.stat().st_size if DIFF_TXT.exists() else 0} bytes)")
    lines.append("  changed source paths:")
    if DIFF_TXT.exists():
        for line in DIFF_TXT.read_text(encoding="utf-8", errors="replace").splitlines():
            if line.startswith("+++ "):
                changed = line[4:].split("\t", 1)[0].strip().strip('"')
                if changed and changed != "/dev/null":
                    lines.append("    " + changed)
    lines.append("")
    lines.append("Gate 1: existing regression suite with candidate jar injected (flag=false)")
    lines.append(f"  command: python dev-tests/run_regression.py --quick  (MOD_JAR={CANDIDATE_JAR})")
    lines.append(f"  exit code: {reg_rc}")
    lines.append("  output tail:")
    for line in reg_out.splitlines()[-12:]:
        lines.append("    " + line)
    lines.append(f"  full log: {GATE_DIR / 'regression.log'}")
    lines.append("")
    lines.append("Gate 2: Phase37IncomeFirstProbe")
    lines.append("  command: javac/run rwcommander.Phase37IncomeFirstProbe with rw-commander-mod/build/classes")
    lines.append(f"  exit code: {probe_rc}")
    for line in probe_out.splitlines():
        lines.append("    " + line)
    lines.append("")
    lines.append("Gate 3: deterministic frozen-vs-candidate decision probe (flag=false)")
    lines.append("  command: javac/run rwcommander.Phase37EquivalenceProbe with frozen jar vs candidate jar")
    lines.append(f"  frozen exit code: {eq[0]}; candidate exit code: {eq[2]}; "
                 f"outputs byte-identical: {eq[1] == eq[3]}")
    lines.append(f"  frozen log: {GATE_DIR / 'equiv-frozen.log'}")
    lines.append(f"  candidate log: {GATE_DIR / 'equiv-candidate.log'}")
    for line in eq[1].splitlines():
        lines.append("    " + line)
    lines.append("")
    lines.append("Gate 4: paired frozen vs candidate smoke matches (flag=false; health only)")
    lines.append(f"  map: {MAP}; ticks: {TICKS}; interval: {INTERVAL}; seed: {SEED}")
    lines.append(f"  all matches rc=0, 0 failed orders, 0 errors: {smoke_healthy}")
    lines.append(f"  frozen-vs-frozen control exact equality (expected False: simulation is "
                 f"frame-timing nondeterministic): {frozen_control_equal}")
    for p in pairs:
        lines.append(f"  team {p['team']}: equal={p['equal']} "
                     f"journalEntries frozen={p['entryCountFrozen']} candidate={p['entryCountCandidate']}")
        if p["mismatches"]:
            lines.append("    mismatches: " + json.dumps(p["mismatches"], sort_keys=True)[:2000])
        else:
            f = p["frozen"]
            lines.append(f"    rc={f['rc']} result={f['result']} won={f['commanderTeamWon']} "
                         f"decisions={f['decisions']} l2Choices={f['l2Choices']} "
                         f"failedOrders={f['failedOrders']} errors={f['reportMeta'].get('error_count')}")
    lines.append("")
    lines.append(f"Elapsed: {time.time() - t0:.1f}s")
    OUT_TXT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"GATE {'PASS' if gate_passed else 'FAIL'} -> {OUT_TXT}", flush=True)
    return 0 if gate_passed else 1


if __name__ == "__main__":
    sys.exit(main())
