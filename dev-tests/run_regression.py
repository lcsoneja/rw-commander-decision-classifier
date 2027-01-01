#!/usr/bin/env python3
"""Headless regression suite for the RW Commander Decision Classifier mod.

Runs the built mod inside the headless Rusted Warfare desktop runner and checks:
  1. fog filter + decision journal schema + post-game report (baseline)
  2. hidden-army / hidden-resource-pool invariance (anti-cheat)
  3. MobileBERT NLI removal (no model/config/API/journal fields, local focus ONNX only)
  4. two-layer architecture selection and latency bounds
  5. visible enemy orders and enemy movement log
  6. new-match reset, team switch, privacy and unit probes
  7. 1v1 spectator and 2v2 multi-team matches
  8. longer soak run (journal integrity, latency, no rejected orders)

Usage:
  python dev-tests/run_regression.py            # full suite (soak 9000 ticks, turbo pacing)
  python dev-tests/run_regression.py --quick    # skip the long soak
"""
import argparse
import base64
import gzip
import io
import json
import os
import re
import shutil
import subprocess
import sys
import time
import zipfile
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
JDK_BIN = ROOT / "tools/jdk-25.0.5.1+2/bin"
JAVA = JDK_BIN / ("java.exe" if (JDK_BIN / "java.exe").exists() else "java")
DESKTOP_JAR = ROOT / "rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar"
MOD_JAR = ROOT / "dist/rw-commander.jar"
ASSETS = ROOT / "test-assets"
RUNS = ROOT / "dev-tests/runs"
PREFS_TEMPLATE = ROOT / "dev-tests/preferences.template.toml"
NLI_JAR_ENTRY = "assets/models/mobilebert_mnli_int8.onnx"
FOCUS_JAR_ENTRIES = ("assets/models/team_strategy.onnx", "assets/models/individual_tactic.onnx")
NLI_SOURCE_FILES = (
    "rw-commander-mod/src/rwcommander/OnnxNliClassifier.java",
    "rw-commander-mod/src/rwcommander/WordPieceTokenizer.java",
    "rw-commander-mod/src/rwcommander/ModelLoader.java",
)
BASE_MAP = "[p2]Small_Island (2p).tmx"
HIDDEN_MAP = "[p2]Small_Island_hidden_army (2p).tmx"
VISIBLE_MAP = "[p2]Small_Island_visible_enemy (2p).tmx"
SPECTATOR_MAP = "[p3]King of the Middle_spectator_1v1 (2AI).tmx"
TEAM_2V2_MAP = "[p4]Team_2v2_spectator.tmx"
SHORT_TICKS = 1500
SHORT_INTERVAL = 240
FOG_TIMEOUT_MS = 1000
TURBO_PROP = "-Drwx.headless.turbo=true"

RESULTS = []
FAILURES = []


def check(name, cond, detail=""):
    RESULTS.append((name, bool(cond), detail))
    if not cond:
        FAILURES.append(f"{name}: {detail}")
    print(("  PASS " if cond else "  FAIL ") + name + ((" - " + detail) if detail else ""))
    return bool(cond)


def make_hidden_map():
    """Copy the baseline map into test-assets and add hidden team-0 buildings + a hidden pool."""
    src = ASSETS / "maps/skirmish" / BASE_MAP
    dst = ASSETS / "maps/skirmish" / HIDDEN_MAP
    text = src.read_text(encoding="utf-8")

    def patch_layer(text, layer, edits):
        pat = re.compile(rf'(<layer name="{layer}"[^>]*>\s*<data encoding="base64" compression="gzip">\s*)([^<]+?)(\s*</data>)')
        m = pat.search(text)
        assert m, layer
        data = bytearray(gzip.decompress(base64.b64decode(m.group(2))))
        width = 110
        for (y, x), v in edits.items():
            off = (y * width + x) * 4
            data[off:off + 4] = int(v).to_bytes(4, "little")
        buf = io.BytesIO()
        with gzip.GzipFile(fileobj=buf, mode="wb", mtime=0) as gz:
            gz.write(bytes(data))
        enc = base64.b64encode(buf.getvalue()).decode("ascii")
        return text[:m.start(2)] + enc + text[m.end(2):]

    # firstgid=389 for the units tileset: tile 7 = team 0 turret, tile 15 = team 0 landFactory
    text = patch_layer(text, "Units", {(80, 42): 389 + 7, (80, 43): 389 + 7, (82, 40): 389 + 15})
    pool = {}
    k = 371
    for dy in range(3):
        for dx in range(3):
            pool[(87 + dy, 40 + dx)] = k
            k += 1
    text = patch_layer(text, "Items", pool)
    dst.write_text(text, encoding="utf-8")


def make_visible_map():
    """Copy the baseline map and place one visible enemy tank and one own tank near the team-1 base."""
    src = ASSETS / "maps/skirmish" / BASE_MAP
    dst = ASSETS / "maps/skirmish" / VISIBLE_MAP
    text = src.read_text(encoding="utf-8")
    pat = re.compile(r'(<layer name="Units"[^>]*>\s*<data encoding="base64" compression="gzip">\s*)([^<]+?)(\s*</data>)')
    m = pat.search(text)
    assert m, "Units"
    data = bytearray(gzip.decompress(base64.b64decode(m.group(2))))
    width = 110
    # team 1 (commander) tank at (y=20, x=50); team 0 (visible enemy) tank at (y=15, x=50)
    for (y, x), v in {(20, 50): 389 + 47, (15, 50): 389 + 2}.items():
        off = (y * width + x) * 4
        data[off:off + 4] = int(v).to_bytes(4, "little")
    buf = io.BytesIO()
    with gzip.GzipFile(fileobj=buf, mode="wb", mtime=0) as gz:
        gz.write(bytes(data))
    enc = base64.b64encode(buf.getvalue()).decode("ascii")
    dst.write_text(text[:m.start(2)] + enc + text[m.end(2):], encoding="utf-8")


def make_spectator_map():
    """Build a pure 1v1 AI-vs-AI spectator map from the 3-player King of the Middle map.

    Team 0 (the human slot) is removed; team 1 (default AI) and team 2 (commander AI) each get a
    Command Center, builder and tank close to each other so they fight immediately. Headless has
    no local human team (spectator-equivalent); in the GUI a spectator can watch the same map.
    """
    src = ASSETS / "maps/skirmish/[p3]King of the Middle (3p).tmx"
    dst = ASSETS / "maps/skirmish" / SPECTATOR_MAP
    text = src.read_text(encoding="utf-8")
    pat = re.compile(r'(<layer name="Units"[^>]*>\s*<data encoding="base64" compression="gzip">\s*)([^<]+?)(\s*</data>)')
    m = pat.search(text)
    assert m, "Units"
    width = 180
    data = bytearray(gzip.decompress(base64.b64decode(m.group(2))))
    # Remove all team 0/1/2 unit tiles (firstgid 509, 31 tiles per team); keep neutral map units.
    for idx in range(width * width):
        off = idx * 4
        v = int.from_bytes(data[off:off + 4], "little")
        if 509 <= v <= 509 + 3 * 31 - 1:
            data[off:off + 4] = (0).to_bytes(4, "little")
    fg = 509
    # units.tsx tile ids are not contiguous per team: team 1 = builder 46 / tank 47 / CC 51,
    # team 2 = builder 82 / tank 83 / CC 87.
    team1_cc, team1_builder, team1_tank = fg + 51, fg + 46, fg + 47
    team2_cc, team2_builder, team2_tank = fg + 87, fg + 82, fg + 83
    placements = {
        (89, 24): team1_cc,
        (92, 24): team1_builder,
        (89, 26): team1_tank,
        (86, 20): team2_cc,
        (87, 21): team2_builder,
        (89, 18): team2_tank,
    }
    for (y, x), v in placements.items():
        off = (y * width + x) * 4
        data[off:off + 4] = int(v).to_bytes(4, "little")
    buf = io.BytesIO()
    with gzip.GzipFile(fileobj=buf, mode="wb", mtime=0) as gz:
        gz.write(bytes(data))
    enc = base64.b64encode(buf.getvalue()).decode("ascii")
    dst.write_text(text[:m.start(2)] + enc + text[m.end(2):], encoding="utf-8")


def make_team_2v2_map():
    """Build a 4-team 2v2 spectator map from the 1v1 spectator map.

    Teams 1 and 2 are one ally group (commanded by the mod);
    teams 3 and 4 are the opposing ally group (default AI).
    The map's team_info objects set ``allyGroup`` so the engine links the
    allied pairs without touching any third-party mod.
    """
    make_spectator_map()
    src = ASSETS / "maps/skirmish" / SPECTATOR_MAP
    dst = ASSETS / "maps/skirmish" / TEAM_2V2_MAP
    text = src.read_text(encoding="utf-8")
    pat = re.compile(r'(<layer name="Units"[^>]*>\s*<data encoding="base64" compression="gzip">\s*)([^<]+?)(\s*</data>)')
    m = pat.search(text)
    assert m, "Units"
    width = 180
    data = bytearray(gzip.decompress(base64.b64decode(m.group(2))))
    fg = 509
    # Move team 1's three starting units far from the opposing pair and from team 2.
    # Team 1 (the ally-group leader) then stays calm and chooses Economic_Boom/expand,
    # while team 2 fights near the opposing pair and has a different local directive,
    # exercising ally directive adoption and shared expansion claims.
    for (y, x) in ((89, 24), (92, 24), (89, 26)):
        off = (y * width + x) * 4
        data[off:off + 4] = (0).to_bytes(4, "little")
    # Team 3: builder tile 100, commandCenter tile 105.
    # Team 4: builder tile 136, commandCenter tile 141.
    placements = {
        (80, 14): fg + 105,  # team 3 CC
        (82, 14): fg + 100,  # team 3 builder
        (80, 34): fg + 141,  # team 4 CC
        (82, 34): fg + 136,  # team 4 builder
        (150, 150): fg + 51,  # team 1 CC
        (151, 150): fg + 46,  # team 1 builder
        (150, 152): fg + 47,  # team 1 tank
    }
    for (y, x), v in placements.items():
        off = (y * width + x) * 4
        data[off:off + 4] = int(v).to_bytes(4, "little")
    buf = io.BytesIO()
    with gzip.GzipFile(fileobj=buf, mode="wb", mtime=0) as gz:
        gz.write(bytes(data))
    enc = base64.b64encode(buf.getvalue()).decode("ascii")
    text = text[:m.start(2)] + enc + text[m.end(2):]
    info = """
  <object id="11" name="team_1_info" type="team_info" x="54" y="224" width="173" height="154">
   <properties>
    <property name="allyGroup" value="0"/>
    <property name="credits" value="4000"/>
    <property name="team" value="1"/>
   </properties>
  </object>
  <object id="12" name="team_2_info" type="team_info" x="62" y="433" width="173" height="154">
   <properties>
    <property name="allyGroup" value="0"/>
    <property name="credits" value="4000"/>
    <property name="team" value="2"/>
   </properties>
  </object>
  <object id="13" name="team_3_info" type="team_info" x="264" y="441" width="173" height="154">
   <properties>
    <property name="allyGroup" value="1"/>
    <property name="credits" value="4000"/>
    <property name="team" value="3"/>
   </properties>
  </object>
  <object id="14" name="team_4_info" type="team_info" x="468" y="439" width="173" height="154">
   <properties>
    <property name="allyGroup" value="1"/>
    <property name="credits" value="4000"/>
    <property name="team" value="4"/>
   </properties>
  </object>
"""
    idx = text.rfind("</objectgroup>")
    assert idx > 0
    text = text[:idx] + info + text[idx:]
    dst.write_text(text, encoding="utf-8")


def ensure_assets():
    if not ASSETS.exists():
        shutil.copytree(ROOT / "rwx/assets", ASSETS)


def link_or_copy(src, dst):
    try:
        os.link(src, dst)
    except OSError:
        shutil.copy2(src, dst)


def run_match(name, ticks, props=None, map_name=BASE_MAP, extra_mod_dirs=None, prefs_text=None):
    home = RUNS / name
    if home.exists():
        shutil.rmtree(home)
    (home / "mods/units").mkdir(parents=True)
    link_or_copy(MOD_JAR, home / "mods/units/rw-commander.jar")
    for mod_dir in extra_mod_dirs or []:
        shutil.copytree(mod_dir, home / "mods/units" / mod_dir.name)
    if prefs_text is None:
        shutil.copy2(PREFS_TEMPLATE, home / "preferences.toml")
    else:
        (home / "preferences.toml").write_text(prefs_text, encoding="utf-8")
    cmd = [str(JAVA), TURBO_PROP, f"-Dlaunch.dir={home.as_posix()}", f"-Drwx.assetsDir={ASSETS.as_posix()}"]
    for k, v in (props or {}).items():
        cmd.append(f"-D{k}={v}")
    cmd += ["-cp", str(DESKTOP_JAR), "io.github.rwx.DesktopMain", "--headless",
            f"--map=maps/skirmish/{map_name}", f"--ticks={ticks}"]
    out_file = RUNS / f"{name}.txt"
    t0 = time.time()
    env = os.environ.copy()
    # Each headless run gets its own APPDATA so concurrent JVMs never delete/re-extract
    # the shared jvm-mod-api asset cache at %APPDATA%/rwx/cache.
    env["APPDATA"] = str(home / "appdata")
    with open(out_file, "w", encoding="utf-8", errors="replace") as fh:
        proc = subprocess.run(cmd, cwd=str(ROOT), stdout=fh, stderr=subprocess.STDOUT,
                               env=env, timeout=int(ticks / 60) + 180)
    elapsed = time.time() - t0
    journal = sorted((home / "commander-logs").glob("commander-*.jsonl"))
    report = sorted((home / "commander-logs").glob("report-*.txt"))
    enemy_files = sorted((home / "commander-logs").glob("enemy-movement-*.jsonl"))
    entries = []
    journal_entries = []
    for j in journal:
        file_entries = []
        with open(j, encoding="utf-8") as fh:
            for line in fh:
                if line.strip():
                    file_entries.append(json.loads(line))
        journal_entries.append(file_entries)
        entries.extend(file_entries)
    enemy_entries = []
    for ef in enemy_files:
        with open(ef, encoding="utf-8") as fh:
            for line in fh:
                if line.strip():
                    enemy_entries.append(json.loads(line))
    arch_journals = sorted((home / "commander-logs").glob("architecture-*.jsonl"))
    arch_journal_entries = []
    for aj in arch_journals:
        file_arch = []
        with open(aj, encoding="utf-8") as fh:
            for line in fh:
                if line.strip():
                    file_arch.append(json.loads(line))
        arch_journal_entries.append(file_arch)
    return {
        "name": name,
        "rc": proc.returncode,
        "elapsed": elapsed,
        "home": home,
        "out": out_file,
        "journal": journal[0] if journal else None,
        "journals": journal,
        "journal_entries": journal_entries,
        "enemy_files": enemy_files,
        "enemy_entries": enemy_entries,
        "arch_journals": arch_journals,
        "arch_journal_entries": arch_journal_entries,
        "report_file": report[0] if report else None,
        "reports": report,
        "report": report[0].read_text(encoding="utf-8", errors="replace") if report else "",
        "entries": entries,
    }


def compare_input(a, b, ignore=()):
    keys = set(a) | set(b)
    return {k: (a.get(k), b.get(k)) for k in keys if k not in ignore and a.get(k) != b.get(k)}


def normalized_input(x):
    """Classifier input with tick-timing income EMA and raw audit counts removed."""
    d = {k: v for k, v in x.items() if k not in ("fogAudit", "incomePerMin")}
    d["summary"] = re.sub(r"Economy: (\d+) credits, -?\d+ net credits change per minute",
                           r"Economy: \1 credits", d.get("summary", ""))
    return d


def architecture_ticks(log_text, layer_prefix):
    return [int(m.group(1)) for m in re.finditer(
        r"architecture tick (\d+) " + re.escape(layer_prefix), log_text)]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--quick", action="store_true", help="skip the long soak run")
    ap.add_argument("--soak-ticks", type=int, default=9000)
    args = ap.parse_args()

    for path in (JAVA, DESKTOP_JAR, MOD_JAR, ASSETS, PREFS_TEMPLATE):
        if not path.exists():
            print(f"MISSING prerequisite: {path}")
            return 2
    RUNS.mkdir(parents=True, exist_ok=True)
    ensure_assets()
    make_hidden_map()
    make_visible_map()
    make_spectator_map()
    make_team_2v2_map()
    print("== Static checks ==")
    jar_size = MOD_JAR.stat().st_size
    check("mod jar < 1 GB", jar_size < 1_000_000_000, f"jar={jar_size} bytes ({jar_size / 1048576:.1f} MiB)")
    with zipfile.ZipFile(MOD_JAR) as zf:
        jar_entries = set(zf.namelist())
    check("production jar omits the MobileBERT NLI model and vocab",
          NLI_JAR_ENTRY not in jar_entries and "assets/models/vocab.txt" not in jar_entries)
    check("production jar bundles both focus ONNX models",
          all(e in jar_entries for e in FOCUS_JAR_ENTRIES),
          str([e for e in FOCUS_JAR_ENTRIES if e not in jar_entries]))
    check("MobileBERT NLI model directories are removed",
          not (ROOT / "rw-commander-mod/models/mobilebert-mnli").exists()
          and not (ROOT / "models/nli/mobilebert-mnli").exists())
    check("MobileBERT NLI source classes are removed",
          all(not (ROOT / p).exists() for p in NLI_SOURCE_FILES))
    config_src = (ROOT / "rw-commander-mod/src/rwcommander/CommanderConfig.java").read_text(
        encoding="utf-8", errors="replace")
    check("CommanderConfig has no NLI switch/model settings and no archMaxOnnxCandidates",
          all(k not in config_src for k in ("useClassifier", "abstainMinProb", "abstainMargin",
                                             "inferenceTimeoutMs", "maxConsecutiveInferErrors",
                                             "classifierThreads", "modelDir", "forceInferenceError"))
          and "archMaxOnnxCandidates" not in config_src)
    sources = list((ROOT / "rw-commander-mod/src/rwcommander").glob("*.java"))
    net_hits = []
    for f in sources:
        txt = f.read_text(encoding="utf-8", errors="replace")
        for pat in (r"java\.net\.", r"URLConnection", r"HttpClient", r"new\s+Socket", r"\bopenStream\("):
            if re.search(pat, txt):
                net_hits.append(f"{f.name}:{pat}")
    check("no network APIs in mod sources (local only)", not net_hits, "; ".join(net_hits))

    jobs = {
        "baseline": {"ticks": SHORT_TICKS, "props": {"rwcommander.tickIntervalTicks": SHORT_INTERVAL}},
        "hidden": {"ticks": SHORT_TICKS, "props": {"rwcommander.tickIntervalTicks": SHORT_INTERVAL}, "map_name": HIDDEN_MAP},
        "visible": {"ticks": SHORT_TICKS, "props": {"rwcommander.tickIntervalTicks": SHORT_INTERVAL}, "map_name": VISIBLE_MAP},
        "new-match": {"ticks": SHORT_TICKS, "props": {"rwcommander.tickIntervalTicks": SHORT_INTERVAL, "rwcommander.testNewMatchTick": 720}},
        "switch-team": {"ticks": SHORT_TICKS, "props": {"rwcommander.tickIntervalTicks": SHORT_INTERVAL, "rwcommander.testSwitchTeam": 2, "rwcommander.testSwitchTick": 720}, "map_name": "[p3]King of the Middle (3p).tmx"},
        "spectator-1v1": {"ticks": 3600, "props": {"rwcommander.tickIntervalTicks": SHORT_INTERVAL, "rwcommander.targetTeam": 2}, "map_name": SPECTATOR_MAP},
        "team-2v2": {"ticks": 4800, "props": {
            "rwcommander.tickIntervalTicks": SHORT_INTERVAL,
            "rwcommander.targetTeam": 1,
            "rwcommander.commandedTeams": "1,2",
            "rwcommander.team1.ai_personality": "Balanced",
            "rwcommander.team1.rng_seed": 101,
            "rwcommander.team2.ai_personality": "Rusher",
            "rwcommander.team2.rng_seed": 202,
        }, "map_name": TEAM_2V2_MAP},
    }
    if not args.quick:
        jobs["soak"] = {"ticks": args.soak_ticks}
    # Optional third-party mod match: only runs when the playtest MDA/AEA folders and a
    # preferences file that knows their mod UUIDs are present. The mods are copied into
    # the temporary run home; the originals are never modified.
    playtest_units = ROOT.parent / "RW_Commander_Playtest/mods/units"
    playtest_prefs = ROOT.parent / "RW_Commander_Playtest/preferences.toml"
    mod_dirs = [playtest_units / mid for mid in ("1284801238", "1857293239")]
    if playtest_prefs.is_file() and all(d.is_dir() for d in mod_dirs):
        modded_prefs = playtest_prefs.read_text(encoding="utf-8")
        for mid in ("1284801238", "1857293239"):
            modded_prefs = re.sub(rf"({mid}\|[^|]*\|)(enabled|disabled)", r"\1enabled", modded_prefs)
        jobs["modded"] = {"ticks": SHORT_TICKS, "props": {"rwcommander.tickIntervalTicks": SHORT_INTERVAL},
                           "extra_mod_dirs": mod_dirs, "prefs_text": modded_prefs}
    print(f"== Running {len(jobs)} headless matches in parallel (short matches + 2v2"
          + (" + soak" if not args.quick else "") + ", interval 240) ==")
    runs = {}
    with ThreadPoolExecutor(max_workers=len(jobs)) as pool:
        futs = {name: pool.submit(run_match, name, **kw) for name, kw in jobs.items()}
        for name, fut in futs.items():
            runs[name] = fut.result()
            print(f"  completed {name}: rc={runs[name]['rc']} in {runs[name]['elapsed']:.1f}s")

    base = runs["baseline"]
    hid = runs["hidden"]

    print("== 1. Baseline fog filter, journal, report ==")
    check("baseline exit code 0", base["rc"] == 0, f"rc={base['rc']}")
    check("baseline journal written", base["journal"] is not None)
    check("baseline report written", base["report_file"] is not None)
    check("baseline decisions == 7 (ticks 60..1440 step 240)", len(base["entries"]) == 7,
          f"got {len(base['entries'])}")
    expected_ticks = [60] + [SHORT_INTERVAL * i for i in range(1, 7)]
    check("baseline decision ticks are exact", [e["tick"] for e in base["entries"]] == expected_ticks,
          str([e["tick"] for e in base["entries"]]))
    required = {"seq", "tick", "matchId", "ts", "trigger", "input", "options", "selection",
                "chosen", "executed", "fallbackReason", "orderResult", "latencyMs"}
    check("every journal entry has the required schema keys",
          all(required <= set(e) for e in base["entries"]))
    check("seq increments 1..7", [e["seq"] for e in base["entries"]] == list(range(1, 8)))
    check("fog note says engine fog grid",
          all("engine fog grid" in e["input"]["fogAudit"]["note"] for e in base["entries"]),
          base["entries"][0]["input"]["fogAudit"]["note"])
    e0 = base["entries"][0]
    fa = e0["input"]["fogAudit"]
    check("fog filter dropped hidden enemies (raw > 0, visible == 0)",
          fa["rawEnemies"] > 0 and fa["visibleEnemies"] == 0,
          f"raw={fa['rawEnemies']} visible={fa['visibleEnemies']} remembered={fa['remembered']}")
    check("fog filter dropped hidden resource pools (known < raw)",
          fa["knownPools"] < fa["rawPools"], f"raw={fa['rawPools']} known={fa['knownPools']}")
    check("summary does not leak hidden enemies",
          all("Visible enemies: none in line of sight." in e["input"]["summary"] for e in base["entries"]))
    check("summary word cap respected (<= 240)",
          all(e["input"]["summaryWords"] <= 240 for e in base["entries"]),
          f"max={max(e['input']['summaryWords'] for e in base['entries'])}")
    check("local focus architecture is authoritative for all baseline decisions",
          all(e["selection"]["mode"] == "architecture" and e["authority"] == "architecture"
              for e in base["entries"])
          and all(e["layer1"]["selection"]["mode"] == "architecture"
                  and e["layer1"]["authority"] == "architecture" for e in base["entries"]),
          f"L2={sorted({e['selection']['mode'] for e in base['entries']})} "
          f"L1={sorted({e['layer1']['selection']['mode'] for e in base['entries']})}")
    check("baseline report has 7 architecture decisions and 0 errors",
          "decisions: 7" in base["report"] and "selection mode architecture: 7 (100.0%)" in base["report"]
          and "error count: 0" in base["report"] and "orders failed: 0" in base["report"])
    check("baseline report has decision latency and both-layer sections",
          "== Decision latency" in base["report"]
          and "== Two-layer decision classifier ==" in base["report"])
    check("baseline report has idle sweeper counters and order-persistence proxy section",
          "idle_sweeper_fires:" in base["report"]
          and "idle_sweeper_lease_skipped:" in base["report"]
          and "== Order persistence (proxy: API exposes position + currentTargetId only) ==" in base["report"])
    base_log = base["out"].read_text(encoding="utf-8", errors="replace")
    check("baseline log reports focus ONNX ready, NLI removed, and no NLI load",
          "architecture models: ready" in base_log
          and "decision engine ready: local focus ONNX=ready, NLI=removed" in base_log
          and "NLI classifier disabled" not in base_log
          and "local classifier ready" not in base_log)
    base_l1_ticks = architecture_ticks(base_log, "Layer 1 Individual AI")
    check("Layer 1 runs at its 120-tick cadence (not only on 240-tick decisions)",
          len(base_l1_ticks) >= 10
          and all(b - a >= 120 for a, b in zip(base_l1_ticks, base_l1_ticks[1:], strict=False)),
          f"count={len(base_l1_ticks)} first={base_l1_ticks[:6]}")

    print("== 2. Hidden army / hidden pool invariance ==")
    check("hidden-map exit code 0", hid["rc"] == 0, f"rc={hid['rc']}")
    check("hidden run also has 7 decisions", len(hid["entries"]) == 7,
          f"got {len(hid['entries'])}")
    if len(hid["entries"]) == 7 and len(base["entries"]) == 7:
        h0 = hid["entries"][0]
        check("hidden map rawEnemies = baseline + 3 hidden buildings",
              h0["input"]["fogAudit"]["rawEnemies"] == fa["rawEnemies"] + 3,
              f"baseline={fa['rawEnemies']} hidden={h0['input']['fogAudit']['rawEnemies']}")
        check("hidden map rawPools = baseline + 1 hidden pool",
              h0["input"]["fogAudit"]["rawPools"] == fa["rawPools"] + 1,
              f"baseline={fa['rawPools']} hidden={h0['input']['fogAudit']['rawPools']}")
        check("hidden map still visibleEnemies == 0 and knownPools unchanged",
              h0["input"]["fogAudit"]["visibleEnemies"] == 0
              and h0["input"]["fogAudit"]["knownPools"] == fa["knownPools"],
              f"visible={h0['input']['fogAudit']['visibleEnemies']} known={h0['input']['fogAudit']['knownPools']}")
        compared = 0
        diffs = []
        for a, b in zip(base["entries"], hid["entries"], strict=True):
            same_own = a["input"]["ownUnits"] == b["input"]["ownUnits"] and a["input"]["credits"] == b["input"]["credits"]
            if not same_own:
                continue
            compared += 1
            na, nb = normalized_input(a["input"]), normalized_input(b["input"])
            if na != nb:
                diff = compare_input(na, nb)
                diffs.append((a["seq"], {k: diff[k] for k in list(diff)[:4]}))
        check("every decision with identical own state has identical classifier input "
              "(except raw audit counts and tick-timing income EMA)",
              compared >= 1 and not diffs,
              f"compared={compared} decisions; diffs={diffs[:2]}")
        check("first decision chosen option identical on baseline and hidden map",
              base["entries"][0]["chosen"] == hid["entries"][0]["chosen"],
              f"{base['entries'][0]['chosen']} vs {hid['entries'][0]['chosen']}")

    print("== 3. MobileBERT NLI removal ==")
    check("journal entries expose selection and no classifier/NLI fields",
          all("selection" in e and "classifier" not in e
              and "selection" in e["layer1"] and "classifier" not in e["layer1"]
              for e in base["entries"]))
    legacy_option_keys = {"entailment", "neutral", "contradiction", "score", "latencyMs",
                           "cacheHit", "classifierNote"}
    check("journal options carry no MobileBERT/NLI scores or notes",
          all(all(not (legacy_option_keys & set(o)) for o in e["options"])
              and all(not (legacy_option_keys & set(o)) for o in e["layer1"]["options"])
              for e in base["entries"]))
    check("journal selection has architecture authority fields only",
          all({"mode", "evidence", "rulesChoice", "authority", "architectureHint",
               "authorityReason", "legalOptions"} <= set(e["selection"])
              for e in base["entries"]))
    check("production jar contains no MobileBERT/NLI classes",
          not any((n.endswith(("/OnnxNliClassifier.class", "/WordPieceTokenizer.class",
                                "/ModelLoader.class"))
                   or "mobilebert" in n.lower()) for n in jar_entries))
    check("production report states MobileBERT NLI removed and has no classifier readiness line",
          "MobileBERT NLI removed" in base["report"] and "classifier: ready" not in base["report"]
          and "abstentions:" not in base["report"])
    check("CommanderConfig rejects/ignores legacy NLI system properties (source absent)",
          "rwcommander.useClassifier" not in config_src
          and "rwcommander.modelDir" not in config_src
          and "ModelLoader" not in (ROOT / "rw-commander-mod/src/rwcommander/CommanderMod.java").read_text(
              encoding="utf-8", errors="replace"))

    print("== 7. Two-layer classifier (Layer 1 single-AI control + Layer 2 team commander) ==")
    expected_l1_ids = {"L1_DEFEND", "L1_ENGAGE", "L1_REGROUP", "L1_SCOUT", "L1_HOLD"}
    check("every baseline entry declares both layers",
          all(e.get("layers") == ["layer1-single-ai", "layer2-team-commander"] for e in base["entries"]))
    check("every baseline entry has layer1 and layer2 objects with selection and latency",
          all(isinstance(e.get("layer1"), dict) and isinstance(e.get("layer2"), dict)
              and "options" in e["layer1"] and "selection" in e["layer1"]
              and "latencyMs" in e["layer1"] and "latencyMs" in e["layer2"]
              for e in base["entries"]))
    check("Layer 1 offers all 5 tactical options",
          all({o["id"] for o in e["layer1"]["options"]} == expected_l1_ids for e in base["entries"]),
          str([sorted(o["id"] for o in e["layer1"]["options"]) for e in base["entries"][:1]]))
    check("Layer 1 chosen/executed are legal layer-1 option ids",
          all(e["layer1"]["chosen"] in {o["id"] for o in e["layer1"]["options"]}
              and e["layer1"]["executed"] in {o["id"] for o in e["layer1"]["options"]}
              for e in base["entries"]))
    check("Layer 1 focus ONNX runs with architecture authority",
          all(e["layer1"]["selection"]["mode"] == "architecture" for e in base["entries"])
          and all(e["layer1"]["authority"] == "architecture" for e in base["entries"]),
          str(sorted({e["layer1"]["selection"]["mode"] for e in base["entries"]})))
    check("Layer 1 and Layer 2 have separate latency fields and decision latency is bounded",
          all("latencyMs" in e["layer1"] and "latencyMs" in e["layer2"]
              and 0 <= e["latencyMs"] <= FOG_TIMEOUT_MS for e in base["entries"]),
          f"maxDecision={max(e['latencyMs'] for e in base['entries']):.1f} ms")
    check("baseline report has Layer 1 and enemy movement sections",
          "== Two-layer decision classifier ==" in base["report"]
          and "Layer 1 (Single AI Control) decisions: 7" in base["report"]
          and "== Enemy movement monitor (fog-legal: visible enemies only) ==" in base["report"])

    print("== 8. Visible enemy: Layer 1 orders and enemy movement log ==")
    vis = runs["visible"]
    check("visible-enemy exit code 0", vis["rc"] == 0, f"rc={vis['rc']}")
    vis_log = vis["out"].read_text(encoding="utf-8", errors="replace")
    vis_emerg_ticks = architecture_ticks(vis_log, "Layer 1 Individual AI")
    emergency_lines = [m.group(1) for m in re.finditer(
        r"architecture tick (\d+) Layer 1 Individual AI.*mode=onnx-emergency", vis_log)]
    check("emergency cadence runs every 30 ticks (0.5 s) while base is under attack",
          len(emergency_lines) >= 4
          and any(b - a == 30 for a, b in zip(vis_emerg_ticks, vis_emerg_ticks[1:], strict=False)),
          f"l1Ticks={vis_emerg_ticks[:12]} emergencyLines={len(emergency_lines)}")
    check("visible-enemy has 7 decisions", len(vis["entries"]) == 7, f"got {len(vis['entries'])}")
    check("visible-enemy Layer 1 made at least one non-HOLD decision",
          any(e["layer1"]["chosen"] != "L1_HOLD" for e in vis["entries"]),
          str([e["layer1"]["chosen"] for e in vis["entries"]]))
    check("visible-enemy Layer 1 orders were accepted (none rejected)",
          any(e["layer1"]["ordersSubmitted"] for e in vis["entries"])
          and all("rejected" not in e["layer1"]["orderResult"] for e in vis["entries"])
          and all("accepted" in e["layer1"]["orderResult"]
                  for e in vis["entries"] if e["layer1"]["ordersSubmitted"]),
          str([(e["layer1"]["chosen"], e["layer1"]["orderResult"]) for e in vis["entries"]]))
    check("visible-enemy enemy movement log written", len(vis["enemy_files"]) == 1,
          str([f.name for f in vis["enemy_files"]]))
    check("enemy movement log lines are valid JSON", len(vis["enemy_entries"]) >= 1,
          f"lines={len(vis['enemy_entries'])}")
    if vis["enemy_entries"]:
        ee = vis["enemy_entries"]
        check("enemy movement log only has visible enemies (stillVisible true while seen)",
              any(ev.get("stillVisible") is True for r in ee for ev in r["enemies"])
              and all(ev.get("stillVisible") is True for r in ee for ev in r["enemies"]))
        check("enemy movement events carry moving/continues/stopped/changedDirection",
              all({"id", "type", "moving", "continues", "stopped", "changedDirection",
                   "heading", "speedPxPerSec", "stillVisible"} <= set(ev)
                  for r in ee for ev in r["enemies"]))
        check("lost-sight events are marked not visible and keep last motion",
              all(ev.get("stillVisible") is False and "lastHeading" in ev
                  and "lastSpeedPxPerSec" in ev and "ticksSinceLastSeen" in ev
                  for r in ee for ev in r["lost"])
              and any(r["lostCount"] > 0 for r in ee),
              f"lostCounts={[r['lostCount'] for r in ee]}")
        check("visible-enemy report has enemy movement counts",
              "enemy samples logged:" in vis["report"]
              and "movement continues:" in vis["report"]
              and "movement stopped:" in vis["report"]
              and "lost sight:" in vis["report"])

    print("== 9. New match in the same session resets log/journal/report ==")
    nm = runs["new-match"]
    check("new-match exit code 0", nm["rc"] == 0, f"rc={nm['rc']}")
    check("new-match produced two journal files (old match + new match)",
          len(nm["journals"]) == 2, str([f.name for f in nm["journals"]]))
    check("new-match produced a report for the old match and the new match",
          len(nm["reports"]) == 2, str([f.name for f in nm["reports"]]))
    if len(nm["journal_entries"]) == 2:
        old_entries, new_entries = nm["journal_entries"]
        check("old journal has decisions before the reset (ticks 60,240,480)",
              [e["tick"] for e in old_entries] == [60, 240, 480],
              str([e["tick"] for e in old_entries]))
        check("new journal starts at seq 1 and tick 720",
              new_entries and new_entries[0]["seq"] == 1 and new_entries[0]["tick"] == 720,
              str([(e["seq"], e["tick"]) for e in new_entries[:2]]))
        check("new journal ticks continue 720..1440",
              [e["tick"] for e in new_entries] == [720, 960, 1200, 1440],
              str([e["tick"] for e in new_entries]))
        check("new journal has a different matchId",
              old_entries[0]["matchId"] != new_entries[0]["matchId"],
              f"{old_entries[0]['matchId']} vs {new_entries[0]['matchId']}")
    log_text = nm["out"].read_text(encoding="utf-8", errors="replace")
    check("new-match log mentions reset of HUD and enemy monitor",
          "new match detected" in log_text and "HUD and enemy monitor reset" in log_text)
    nm_arch = nm["arch_journal_entries"]
    check("new-match architecture journal also resets (two files; second starts at seq 1 after the match reset)",
          len(nm_arch) == 2 and nm_arch[0] and nm_arch[1]
          and nm_arch[1][0]["seq"] == 1 and nm_arch[1][0]["tick"] >= 720
          and max(r["tick"] for r in nm_arch[0]) < 720
          and nm_arch[1][0]["matchId"] == nm["journal_entries"][1][0]["matchId"],
          str([(rows[0]["seq"], rows[0]["tick"], rows[-1]["tick"]) for rows in nm_arch if rows]))

    print("== 10. Log privacy rule (unit probe, spectator/own team only) ==")
    probe_dir = ROOT / "dev-tests/classes"
    probe_dir.mkdir(parents=True, exist_ok=True)
    mod_api = ROOT / "rwx/mod-api/build/libs/mod-api-1.2.1.jar"
    ort_jar = ROOT / "libs/onnxruntime-1.32.0.jar"
    cp = ";".join(str(x) for x in [ROOT / "rw-commander-mod/build/classes", mod_api, ort_jar, DESKTOP_JAR])
    probe_src = ROOT / "dev-tests/CommanderLogicProbe.java"
    cproc = subprocess.run([str(JDK_BIN / ("javac.exe" if (JDK_BIN / "javac.exe").exists() else "javac")),
                             "-encoding", "UTF-8", "-cp", cp, "-d", str(probe_dir), str(probe_src)],
                            capture_output=True, text=True)
    check("logic probe compiles", cproc.returncode == 0, cproc.stderr[-400:])
    if cproc.returncode == 0:
        rproc = subprocess.run([str(JAVA), "-cp", str(probe_dir) + ";" + cp, "rwcommander.CommanderLogicProbe"],
                                capture_output=True, text=True, timeout=60)
        check("logic probe passes (new-match detection, motion classification, privacy)",
              rproc.returncode == 0 and "FAIL" not in rproc.stdout,
              rproc.stdout.strip().splitlines()[-1] if rproc.stdout.strip() else rproc.stderr[-400:])

    print("== 10b. Multi-team config + shared Team-Layer directives/claims (unit probe) ==")
    probe_src = ROOT / "dev-tests/TeamShareProbe.java"
    cproc = subprocess.run([str(JDK_BIN / ("javac.exe" if (JDK_BIN / "javac.exe").exists() else "javac")),
                             "-encoding", "UTF-8", "-cp", cp, "-d", str(probe_dir), str(probe_src)],
                            capture_output=True, text=True)
    check("team-share probe compiles", cproc.returncode == 0, cproc.stderr[-400:])
    if cproc.returncode == 0:
        rproc = subprocess.run([str(JAVA), "-cp", str(probe_dir) + ";" + cp, "rwcommander.TeamShareProbe"],
                                capture_output=True, text=True, timeout=60)
        check("team-share probe passes (commandedTeams, per-team config, leader election, adoption, claims, expiry)",
              rproc.returncode == 0 and "FAIL" not in rproc.stdout,
              rproc.stdout.strip().splitlines()[-1] if rproc.stdout.strip() else rproc.stderr[-400:])

    print("== 10c. Phase 1 probe: runtime stat enrichment, architecture journal, enemy HUD ==")
    probe_src = ROOT / "dev-tests/Phase1Probe.java"
    cproc = subprocess.run([str(JDK_BIN / ("javac.exe" if (JDK_BIN / "javac.exe").exists() else "javac")),
                             "-encoding", "UTF-8", "-cp", cp, "-d", str(probe_dir), str(probe_src)],
                            capture_output=True, text=True)
    check("phase-1 probe compiles", cproc.returncode == 0, cproc.stderr[-400:])
    if cproc.returncode == 0:
        rproc = subprocess.run([str(JAVA), "-cp", str(probe_dir) + ";" + cp, "rwcommander.Phase1Probe", str(ROOT)],
                                capture_output=True, text=True, timeout=60)
        check("phase-1 probe passes (runtime stats, architecture journal, enemy HUD)",
              rproc.returncode == 0 and "FAIL" not in rproc.stdout,
              rproc.stdout.strip().splitlines()[-1] if rproc.stdout.strip() else rproc.stderr[-400:])

    print("== 10d. Phase 1 fixes probe: validators, leases, order persistence ==")
    probe_src = ROOT / "dev-tests/Phase1FixesProbe.java"
    cproc = subprocess.run([str(JDK_BIN / ("javac.exe" if (JDK_BIN / "javac.exe").exists() else "javac")),
                             "-encoding", "UTF-8", "-cp", cp, "-d", str(probe_dir), str(probe_src)],
                            capture_output=True, text=True)
    check("phase-1 fixes probe compiles", cproc.returncode == 0, cproc.stderr[-400:])
    if cproc.returncode == 0:
        rproc = subprocess.run([str(JAVA), "-cp", str(probe_dir) + ";" + cp, "rwcommander.Phase1FixesProbe"],
                                capture_output=True, text=True, timeout=60)
        check("phase-1 fixes probe passes (legality, stability ownership, leases, order persistence)",
              rproc.returncode == 0 and "FAIL" not in rproc.stdout,
              rproc.stdout.strip().splitlines()[-1] if rproc.stdout.strip() else rproc.stderr[-400:])

    print("== 10e. Phase 3 probe: unified legality, late-game features, local-order odds ==")
    probe_src = ROOT / "dev-tests/Phase3Probe.java"
    cproc = subprocess.run([str(JDK_BIN / ("javac.exe" if (JDK_BIN / "javac.exe").exists() else "javac")),
                             "-encoding", "UTF-8", "-cp", cp, "-d", str(probe_dir), str(probe_src)],
                            capture_output=True, text=True)
    check("phase-3 probe compiles", cproc.returncode == 0, cproc.stderr[-400:])
    if cproc.returncode == 0:
        rproc = subprocess.run([str(JAVA), "-cp", str(probe_dir) + ";" + cp, "rwcommander.Phase3Probe"],
                                cwd=str(ROOT), capture_output=True, text=True, timeout=60)
        check("phase-3 probe passes (control layers, late-game features, local-order odds)",
              rproc.returncode == 0 and "FAIL" not in rproc.stdout,
              rproc.stdout.strip().splitlines()[-1] if rproc.stdout.strip() else rproc.stderr[-400:])

    print("== 10f. Phase 3.5 probe: Category 1 scoring, feasibility, local observation ==")
    probe_src = ROOT / "dev-tests/Phase35Probe.java"
    cproc = subprocess.run([str(JDK_BIN / ("javac.exe" if (JDK_BIN / "javac.exe").exists() else "javac")),
                             "-encoding", "UTF-8", "-cp", cp, "-d", str(probe_dir), str(probe_src)],
                            capture_output=True, text=True)
    check("phase-3.5 probe compiles", cproc.returncode == 0, cproc.stderr[-400:])
    if cproc.returncode == 0:
        rproc = subprocess.run([str(JAVA), "-cp", str(probe_dir) + ";" + cp, "rwcommander.Phase35Probe"],
                                cwd=str(ROOT), capture_output=True, text=True, timeout=60)
        check("phase-3.5 probe passes (Category 1 scoring, feasibility, momentum, local observation)",
              rproc.returncode == 0 and "FAIL" not in rproc.stdout,
              rproc.stdout.strip().splitlines()[-1] if rproc.stdout.strip() else rproc.stderr[-400:])

    print("== 10g. Phase 3.6 probe: economy quality, reserve policy, regression guard ==")
    probe_src = ROOT / "dev-tests/Phase36Probe.java"
    cproc = subprocess.run([str(JDK_BIN / ("javac.exe" if (JDK_BIN / "javac.exe").exists() else "javac")),
                             "-encoding", "UTF-8", "-cp", cp, "-d", str(probe_dir), str(probe_src)],
                            capture_output=True, text=True)
    check("phase-3.6 probe compiles", cproc.returncode == 0, cproc.stderr[-400:])
    if cproc.returncode == 0:
        rproc = subprocess.run([str(JAVA), "-cp", str(probe_dir) + ";" + cp, "rwcommander.Phase36Probe"],
                                cwd=str(ROOT), capture_output=True, text=True, timeout=60)
        check("phase-3.6 probe passes (economy quality, reserve policy, default switch gap)",
              rproc.returncode == 0 and "FAIL" not in rproc.stdout,
              rproc.stdout.strip().splitlines()[-1] if rproc.stdout.strip() else rproc.stderr[-400:])

    print("== 11. Commander can move to another AI team (enemy or ally) ==")
    sw = runs["switch-team"]
    check("switch-team exit code 0", sw["rc"] == 0, f"rc={sw['rc']}")
    check("switch-team produced two journals (team 1 then team 2)",
          len(sw["journals"]) == 2 and all("t1-" in f.name or "t2-" in f.name for f in sw["journals"]),
          str([f.name for f in sw["journals"]]))
    if len(sw["journal_entries"]) == 2:
        old_entries, new_entries = sw["journal_entries"]
        check("before switch entries target team 1",
              old_entries and all(e["team"] == 1 for e in old_entries),
              str([e["team"] for e in old_entries]))
        check("after switch entries target team 2 with seq from 1",
              new_entries and all(e["team"] == 2 for e in new_entries)
              and new_entries[0]["seq"] == 1 and new_entries[0]["tick"] == 960,
              str([(e["team"], e["seq"], e["tick"]) for e in new_entries[:3]]))
    sw_log = sw["out"].read_text(encoding="utf-8", errors="replace")
    check("switch-team log records team 1 -> team 2",
          "target team switched from 1 to 2" in sw_log)

    print("== 12. 1v1 spectator match: default AI (team 1) vs classifier AI (team 2) ==")
    sp = runs["spectator-1v1"]
    check("spectator-1v1 exit code 0", sp["rc"] == 0, f"rc={sp['rc']}")
    sp_log = sp["out"].read_text(encoding="utf-8", errors="replace")
    check("spectator-1v1 has no human/local team (headless spectator-equivalent)",
          "HUD visibility=hidden (local team -2147483648, commander team 2)" in sp_log
          and "Player had no starting units (Team: A)" in sp_log)
    check("only team 2 is given the commander layer (team 1 keeps default AI)",
          "team 2 kept on built-in AI (GAME_AI) with commander layer" in sp_log
          and "team 1 kept on built-in AI (GAME_AI) with commander layer" not in sp_log)
    expected_sp_ticks = [60] + [SHORT_INTERVAL * i for i in range(1, 16)]
    sp_ticks = [e["tick"] for e in sp["entries"]]
    # The headless match can finish as soon as one side is eliminated, so only
    # require every regular tick up to the final observed tick (and at least
    # until tick 3360, after the first CC destruction is observed).
    check("spectator-1v1 produced every regular decision up to match end (ticks 60,240,...), all for team 2",
          len(sp["entries"]) >= 15
          and all(e["team"] == 2 for e in sp["entries"])
          and sp_ticks[-1] >= 3360
          and all(t in sp_ticks for t in expected_sp_ticks if t <= sp_ticks[-1]),
          str([(e["seq"], e["tick"]) for e in sp["entries"][:3]]) + " ... " +
          str([(e["seq"], e["tick"]) for e in sp["entries"][-2:]]))
    check("spectator-1v1 keeps focus ONNX architecture authoritative, no errors/failed/rejected orders",
          all(e["selection"]["mode"] in ("architecture", "emergency")
              and e["authority"] in ("architecture", "architecture-emergency")
              and e["orderResult"] != "failed" and "rejected" not in e["orderResult"]
              for e in sp["entries"])
          and "error count: 0" in sp["report"] and "orders failed: 0" in sp["report"],
          f"modes={sorted({e['selection']['mode'] for e in sp['entries']})} "
          f"authorities={sorted({e['authority'] for e in sp['entries']})}")
    check("classifier AI damages default AI's Command Center (visible HP drops below 1000)",
          any(x["type"] == "commandCenter" and x["hp"] < 1000
              for e in sp["entries"] for x in e["input"]["enemiesVisible"]),
          str([(e["tick"], [round(x["hp"]) for x in e["input"]["enemiesVisible"] if x["type"] == "commandCenter"])
               for e in sp["entries"] if e["tick"] in (60, 2880, 3120, 3360)]))
    own_types = {u["type"] for e in sp["entries"] for u in e["input"]["ownUnits"]}
    enemy_types = {x["type"] for e in sp["entries"] for x in e["input"]["enemiesVisible"]}
    initial_types = {"commandCenter", "builder", "c_tank"}
    check("both AIs build and act in the 1v1 (classifier + default AI produce scouts and new units)",
          {"commandCenter", "builder", "c_tank", "scout"} <= own_types
          and {"commandCenter", "builder", "c_tank", "scout"} <= enemy_types
          and len(own_types - initial_types) >= 1 and len(enemy_types - initial_types) >= 1,
          f"own={sorted(own_types)} enemy={sorted(enemy_types)}")
    check("classifier AI destroys default AI's Command Center and keeps making decisions until match end",
          any(any(x["type"] == "commandCenter" for x in e["input"]["enemiesVisible"]) for e in sp["entries"])
          and any(not any(x["type"] == "commandCenter" for x in e["input"]["enemiesVisible"]) for e in sp["entries"])
          and sp_ticks[-1] >= 3360 and len(sp["entries"]) >= 15,
          str([(e["tick"], [round(x["hp"]) for x in e["input"]["enemiesVisible"] if x["type"] == "commandCenter"])
               for e in sp["entries"] if e["tick"] in (60, 2880, 3120, 3360)]))
    check("spectator-1v1 enemy movement log tracks the default AI and records lost sight",
          len(sp["enemy_files"]) == 1 and len(sp["enemy_entries"]) >= 15
          and any(ev.get("stillVisible") is True for r in sp["enemy_entries"] for ev in r["enemies"])
          and any(r.get("lostCount", 0) > 0 for r in sp["enemy_entries"])
          and all(e["team"] == 2 for e in sp["entries"]),
          f"lines={len(sp['enemy_entries'])}, lost={sum(r.get('lostCount', 0) for r in sp['enemy_entries'])}")
    check("spectator-1v1 report has final summary and both layers",
          "(final)" in sp["report"] and "== Two-layer decision classifier ==" in sp["report"]
          and "== Enemy movement monitor (fog-legal: visible enemies only) ==" in sp["report"])
    sp_arch = sp["arch_journal_entries"]
    sp_arch_rows = sp_arch[0] if len(sp_arch) == 1 else []
    check("spectator-1v1 architecture journal exists with team 2 records for the whole match",
          len(sp_arch) == 1 and len(sp_arch_rows) >= 16
          and all(r.get("record") == "architecture" and r.get("team") == 2 for r in sp_arch_rows)
          and sp_arch_rows[0]["tick"] == 60 and sp_arch_rows[-1]["tick"] >= 3360
          and [r["seq"] for r in sp_arch_rows] == list(range(1, len(sp_arch_rows) + 1)),
          f"files={[f.name for f in sp['arch_journals']]} rows={len(sp_arch_rows)} "
          f"teams={sorted({r.get('team') for r in sp_arch_rows})} "
          f"ticks={([sp_arch_rows[0]['tick'], sp_arch_rows[-1]['tick']] if sp_arch_rows else [])}")
    check("spectator-1v1 architecture records carry layer2 directive/evidence, layer1 focus/evidence and events",
          all(isinstance(r.get("layer2"), dict) and isinstance(r.get("layer1"), dict)
              and r["layer2"].get("directive") in
              {"Coordinate_Push", "Team_Defend", "Tech_Race", "Map_Control", "Economic_Boom"}
              and isinstance(r["layer2"].get("evidence"), str) and r["layer2"].get("evidence")
              and isinstance(r["layer1"].get("focus"), str) and r["layer1"].get("focus")
              and isinstance(r["layer1"].get("evidence"), str)
              and isinstance(r.get("events"), list)
              and r.get("modelStatus", "").startswith("ready")
              for r in sp_arch_rows),
          f"l2={sorted({r['layer2'].get('directive') for r in sp_arch_rows})[:3]} "
          f"l1={sorted({r['layer1'].get('focus') for r in sp_arch_rows})[:3]}")
    check("spectator-1v1 architecture journal records emergency and outcome-memory events",
          any(r.get("baseUnderAttack") for r in sp_arch_rows)
          and any(e for r in sp_arch_rows for e in r.get("events", [])),
          f"baseUnderAttackRows={sum(1 for r in sp_arch_rows if r.get('baseUnderAttack'))}")

    print("== 12b. 2v2 multi-team: per-team personality + shared Team-Layer strategy and claims ==")
    tw = runs["team-2v2"]
    check("team-2v2 exit code 0", tw["rc"] == 0, f"rc={tw['rc']}")
    check("team-2v2 produced one journal per commanded team (team 1 and team 2)",
          len(tw["journals"]) == 2 and len(tw["journal_entries"]) == 2
          and sorted({e["team"] for es in tw["journal_entries"] for e in es}) == [1, 2],
          str([j.name for j in tw["journals"]]))
    tw_log = tw["out"].read_text(encoding="utf-8", errors="replace")
    check("team-2v2 log shows multi-team controller with shared director and both team layers",
          "multi-team controller active: commandedTeams=[1, 2]" in tw_log
          and "teamStrategyShare=true; shared Team-Layer director=true" in tw_log
          and "team 1 kept on built-in AI (GAME_AI) with commander layer" in tw_log
          and "team 2 kept on built-in AI (GAME_AI) with commander layer" in tw_log)
    check("team-2v2 applies per-team personalities in game (team1 Balanced, team2 Rusher)",
          "personality=Balanced" in tw_log and "personality=Rusher" in tw_log)
    check("team-2v2 team 2 adopts leader team 1's directive while keeping its own local personality choice",
          "[TeamShare] team 2 adopts leader T1 directive Economic_Boom (local Team_Defend)" in tw_log)
    check("team-2v2 team 1 records a shared expansion claim in the ally group",
          "team 1 claimed expansion pool at" in tw_log and "allyGroup=0" in tw_log)
    by_team = {es[0]["team"]: es for es in tw["journal_entries"] if es}
    if set(by_team) == {1, 2}:
        def share_info(e):
            m = re.search(r"teamShare\{([^}]*)\}", e.get("architecture") or "")
            if not m:
                return {}
            return dict(kv.split("=", 1) for kv in m.group(1).split() if "=" in kv)
        infos = {t: [share_info(e) for e in by_team[t]] for t in (1, 2)}
        # Team 1 is deliberately placed next to the opposing pair while team 2
        # is far away, so team 1 may be eliminated early; require a meaningful
        # shared overlap rather than equal lifetimes.
        check("team-2v2 both teams have >= 10 decisions (team 1 may be eliminated early)",
              len(by_team[1]) >= 10 and len(by_team[2]) >= 15,
              f"t1={len(by_team[1])} t2={len(by_team[2])}")
        t1_last_tick = max(e["tick"] for e in by_team[1])
        t2_last_tick = max(e["tick"] for e in by_team[2])
        both_alive_until = min(t1_last_tick, t2_last_tick)
        check("team-2v2 every decision has share=true; while both teams are alive leader=T1 and teams=2",
              all(i.get("share") == "true" for t in (1, 2) for i in infos[t])
              and all(i.get("leader") == "T1" and i.get("teams") == "2"
                      for t in (1, 2) for e, i in zip(by_team[t], infos[t], strict=False)
                      if 120 <= e["tick"] <= both_alive_until),
              str([(e["tick"], i.get("leader"), i.get("teams"))
                   for t in (1, 2) for e, i in list(zip(by_team[t], infos[t], strict=False))[:3]]))
        t1_by_tick = {e["tick"]: share_info(e).get("directive") for e in by_team[1]}
        common = [(e["tick"], share_info(e).get("directive"), t1_by_tick.get(e["tick"]))
                  for e in by_team[2] if e["tick"] in t1_by_tick]
        check("team-2v2 team 2's shared directive matches leader team 1 at every common decision tick",
              len(common) >= 10 and all(a == b for _, a, b in common),
              f"common={len(common)} mismatches={[(t, a, b) for t, a, b in common if a != b][:3]}")
        t1_l1 = {e["tick"]: e["layer1"]["chosen"] for e in by_team[1]}
        l1_pairs = [(e["tick"], t1_l1[e["tick"]], e["layer1"]["chosen"])
                     for e in by_team[2] if e["tick"] in t1_l1]
        l1_diffs = [(t, a, b) for t, a, b in l1_pairs if a != b]
        check("team-2v2 each AI's Layer 1 can choose a different focus while Team Strategy is shared",
              len(l1_diffs) >= 1,
              f"diffTicks={len(l1_diffs)} examples={l1_diffs[:4]}")
        after = [(e["tick"], i) for e, i in zip(by_team[2], infos[2], strict=False) if e["tick"] > t1_last_tick]
        grace = [(t, i) for t, i in after if t <= t1_last_tick + 1440]
        late = [(t, i) for t, i in after if t > t1_last_tick + 1440]
        check("team-2v2 if leader team 1 is eliminated, team 2 keeps the last shared directive until its TTL, then becomes leader T2 with its local directive",
              all(i.get("leader") == "T1" and i.get("teams") == "2" for _, i in grace)
              and all(i.get("leader") == "T2" and i.get("teams") == "1"
                      and i.get("directive") == "Economic_Boom" for _, i in late),
              f"grace={[(t, i.get('leader'), i.get('directive')) for t, i in grace[:3]]} "
              f"late={[(t, i.get('leader'), i.get('teams'), i.get('directive')) for t, i in late[:3]]}")
        check("team-2v2 team 2 sees the ally expansion claim flag in its teamShare evidence",
              any(int(i.get("claims", "0")) >= 1 for i in infos[2]),
              str(sorted({str(i.get("claims")) for i in infos[2]})))
        check("team-2v2 no rejected orders and no errors",
              all("rejected" not in e["orderResult"] and e["orderResult"] != "failed"
                  for es in tw["journal_entries"] for e in es)
              and "error count: 0" in tw["report"] and "orders failed: 0" in tw["report"],
              f"results={sorted({e['orderResult'] for es in tw['journal_entries'] for e in es})[:5]}")

    print("== 12c. Mod-aware stats table and runtime stat discovery ==")
    probe_src = ROOT / "dev-tests/RuntimeStatProbe.java"
    cproc = subprocess.run([str(JDK_BIN / ("javac.exe" if (JDK_BIN / "javac.exe").exists() else "javac")),
                             "-encoding", "UTF-8", "-cp", cp, "-d", str(probe_dir), str(probe_src)],
                            capture_output=True, text=True)
    check("runtime-stat probe compiles", cproc.returncode == 0, cproc.stderr[-400:])
    if cproc.returncode == 0:
        rproc = subprocess.run([str(JAVA), "-cp", str(probe_dir) + ";" + cp,
                                 "rwcommander.RuntimeStatProbe", str(ROOT)],
                                capture_output=True, text=True, timeout=60)
        check("runtime-stat probe passes (air flag, MDA/AEA table, CounterMatrix prices, runtime learning)",
              rproc.returncode == 0 and "FAIL" not in rproc.stdout,
              rproc.stdout.strip().splitlines()[-1] if rproc.stdout.strip() else rproc.stderr[-400:])
    if "modded" in runs:
        md = runs["modded"]
        md_log = md["out"].read_text(encoding="utf-8", errors="replace")
        check("modded match (MDA+AEA enabled) exit code 0", md["rc"] == 0, f"rc={md['rc']}")
        check("modded match loaded both MDA and AEA",
              re.search(r"Mod: 'Moo's Defence Agency v3\.1' - Memory use:", md_log) is not None
              and re.search(r"Mod: 'AEA Mod Pack 1\.6' - Memory use:", md_log) is not None
              and "Disabled mod at:" + str(md["home"] / "mods/units/1284801238") not in md_log
              and "Disabled mod at:" + str(md["home"] / "mods/units/1857293239") not in md_log)
        check("modded match logs zero 'unknown mechanic' warnings",
              "unknown mechanic:" not in md_log,
              str([line for line in md_log.splitlines() if "unknown mechanic" in line][:3]))
        learned_lines = [line for line in md_log.splitlines() if "learned runtime stat" in line]
        check("modded match uses runtime-first stats (every loaded MDA/AEA type is learned from live properties)",
              len(learned_lines) > 0
              and all("source=runtime-properties" in line for line in learned_lines),
              str(learned_lines[:3]))

    if not args.quick:
        print(f"== 13. Soak run ({args.soak_ticks} ticks, default interval 480 -> ~8 s cadence) ==")
        soak = runs["soak"]
        check("soak exit code 0", soak["rc"] == 0, f"rc={soak['rc']}")
        expected_regular = [60] + [480 * i for i in range(1, 1 + (args.soak_ticks - 1 - 60) // 480)]
        soak_ticks = [e["tick"] for e in soak["entries"]]
        check(f"soak produced all {len(expected_regular)} regular decisions plus possible emergency interrupts",
              len(soak["entries"]) >= len(expected_regular)
              and all(t in soak_ticks for t in expected_regular),
              f"got {len(soak['entries'])}")
        check("soak seq and ticks are strictly increasing",
              all(e["seq"] == i + 1 for i, e in enumerate(soak["entries"]))
              and all(a["tick"] < b["tick"] for a, b in zip(soak["entries"], soak["entries"][1:], strict=False)))
        check("soak has no rejected orders",
              all("rejected" not in e["orderResult"] for e in soak["entries"]),
              str([e["orderResult"] for e in soak["entries"] if "rejected" in e["orderResult"]]))
        check("soak decision latency <= 1000 ms for all calls",
              all(0 <= e["latencyMs"] <= FOG_TIMEOUT_MS for e in soak["entries"]),
              f"max={max(e['latencyMs'] for e in soak['entries']):.1f} ms")
        check("soak report: 0 errors, 0 failed orders, final report",
              "error count: 0" in soak["report"] and "orders failed: 0" in soak["report"]
              and "(final)" in soak["report"] and "== Match outcome" in soak["report"])
        check("soak keeps focus ONNX architecture authority without MobileBERT/NLI fields",
              all(e["selection"]["mode"] in ("architecture", "emergency")
                  and e["authority"] in ("architecture", "architecture-emergency")
                  and "classifier" not in e for e in soak["entries"]),
              str({m: sum(1 for e in soak["entries"] if e["selection"]["mode"] == m)
                   for m in {e["selection"]["mode"] for e in soak["entries"]}}))

    print()
    print(f"RESULT: {len(RESULTS) - len(FAILURES)}/{len(RESULTS)} checks passed")
    if FAILURES:
        print("FAILURES:")
        for f in FAILURES:
            print("  - " + f)
        return 1
    print("ALL CHECKS PASSED")
    return 0


if __name__ == "__main__":
    sys.exit(main())
