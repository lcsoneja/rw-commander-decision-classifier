#!/usr/bin/env python3
"""Build one compact, readable post-game summary of a Commander match.

Reads <log-dir>/commander-<matchId>.jsonl, report-<matchId>.txt and
enemy-movement-<matchId>.jsonl, then writes:
  <log-dir>/summary-<matchId>.md
  <log-dir>/summary-latest.md

Usage:
  python post_game_report.py --latest
  python post_game_report.py --list
  python post_game_report.py --match t1-20261226-154600 --full
  python post_game_report.py --latest --open
"""
from __future__ import annotations

import argparse
import contextlib
import glob
import json
import os
import re
import statistics
import sys
from collections import Counter
from datetime import datetime

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))

def resolve_default_log_dir():
    env = os.environ.get("RW_COMMANDER_LOG_DIR")
    if env:
        return env
    candidates = [
        os.path.join(SCRIPT_DIR, "commander-logs"),
        os.path.join(os.path.dirname(SCRIPT_DIR), "RW_Commander_Playtest", "commander-logs"),
        os.path.join(os.path.dirname(os.path.dirname(SCRIPT_DIR)), "RW_Commander_Playtest", "commander-logs"),
    ]
    existing = [p for p in candidates if os.path.isdir(p)]
    if existing:
        return max(existing, key=os.path.getmtime)
    return candidates[0]

DEFAULT_LOG_DIR = resolve_default_log_dir()

PERCENT = "%s"
TEXT_SECTIONS = (
    "Decisions",
    "Two-layer decision classifier",
    "Enemy movement monitor (fog-legal: visible enemies only)",
    "Veto counts by reason",
    "Orders",
    "Match outcome (end / last known)",
    "Errors",
)


def read_text(path):
    try:
        with open(path, encoding="utf-8", errors="replace") as f:
            return f.read()
    except OSError:
        return ""


def match_time(match_id):
    # matchId looks like t1-20261226-154600
    m = re.search(r"(\d{8})-(\d{6})", match_id)
    if not m:
        return ""
    try:
        dt = datetime.strptime(m.group(1) + m.group(2), "%Y%m%d%H%M%S")
        return dt.strftime("%Y-%m-%d %H:%M:%S")
    except ValueError:
        return ""


def find_matches(log_dir):
    ids = set()
    for pat in ("commander-*.jsonl", "report-*.txt", "enemy-movement-*.jsonl"):
        for p in glob.glob(os.path.join(log_dir, pat)):
            base = os.path.basename(p)
            if base.startswith("commander-"):
                ids.add(base[len("commander-"):-len(".jsonl")])
            elif base.startswith("report-"):
                ids.add(base[len("report-"):-len(".txt")])
            elif base.startswith("enemy-movement-"):
                ids.add(base[len("enemy-movement-"):-len(".jsonl")])
    out = []
    for mid in ids:
        paths = [
            os.path.join(log_dir, "commander-" + mid + ".jsonl"),
            os.path.join(log_dir, "report-" + mid + ".txt"),
            os.path.join(log_dir, "enemy-movement-" + mid + ".jsonl"),
        ]
        mtimes = [os.path.getmtime(p) for p in paths if os.path.isfile(p)]
        out.append((max(mtimes) if mtimes else 0, mid))
    out.sort(reverse=True)
    return [mid for _, mid in out]


def parse_report(report_text):
    """Pull the report's key sections out of the plain-text report."""
    sections = {}
    current = "_header"
    sections[current] = []
    for line in report_text.splitlines():
        if line.startswith("==") and line.endswith("=="):
            current = line.strip("= ").strip()
            sections[current] = []
        else:
            sections.setdefault(current, []).append(line)

    written = ""
    for line in sections.get("_header", []):
        if line.startswith("written:"):
            written = line[len("written:"):].strip()
    return {
        "written": written,
        "sections": sections,
        "final": "(final)" in written,
    }


def parse_jsonl(path):
    entries = []
    bad = 0
    if not os.path.isfile(path):
        return entries, bad
    try:
        with open(path, encoding="utf-8", errors="replace") as f:
            lines = f.readlines()
    except OSError:
        return entries, bad
    for line in lines:
        line = line.strip()
        if not line:
            continue
        try:
            entries.append(json.loads(line))
        except (json.JSONDecodeError, ValueError):
            bad += 1
    return entries, bad


def short(v, n=160):
    s = str(v)
    return s if len(s) <= n else s[: n - 3] + "..."


def arch_of(entry):
    a = entry.get("architecture")
    return a if isinstance(a, dict) else {}


def kv(counter):
    return ", ".join(f"{k}={v}" for k, v in sorted(counter.items())) or "n/a"


def build_summary(log_dir, match_id, tail=10, full=False):
    journal_path = os.path.join(log_dir, "commander-" + match_id + ".jsonl")
    report_path = os.path.join(log_dir, "report-" + match_id + ".txt")
    enemy_path = os.path.join(log_dir, "enemy-movement-" + match_id + ".jsonl")

    entries, bad_journal = parse_jsonl(journal_path)
    report_text = read_text(report_path)
    report = parse_report(report_text) if report_text else None
    enemy_entries, _ = parse_jsonl(enemy_path)

    has_journal = os.path.isfile(journal_path)
    has_report = report is not None
    if report is not None:
        status = "FINAL report" if report["final"] else "CHECKPOINT report (match was still running when written)"
    else:
        status = "NO report yet (match still running, crashed, or report not written)"
    if has_journal:
        last_ts = entries[-1].get("ts", "") if entries else ""
        status += "; journal last entry: " + (last_ts or "none")
    else:
        status += "; journal missing"

    lines = []
    add = lines.append
    add("# Commander post-game summary")
    add("")
    add(f"- **Match:** `{match_id}`")
    add(f"- **Match time:** {match_time(match_id) or 'unknown'}")
    add(f"- **Status:** {status}")
    add(f"- **Log dir:** `{log_dir}`")
    add(f"- **Files:** journal={'yes' if has_journal else 'no'} "
        f"report={'yes' if has_report else 'no'} "
        f"enemy-movement={'yes' if os.path.isfile(enemy_path) else 'no'}")
    add(f"- **Generated:** {datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
    add("")

    n = len(entries)
    modes = Counter()
    abstained = 0
    changed = 0
    layer1_modes = Counter()
    layer1_abstained = 0
    layer1_chosen = Counter()
    chosen = Counter()
    triggers = Counter()
    fallback = Counter()
    abstain_reasons = 0
    base_attack_entries = 0
    orders_total = 0
    order_fail_entries = 0
    latencies = []
    l1_latencies = []
    focus_team = Counter()
    focus_ind = Counter()
    focus_modes = Counter()
    focus_triggers = Counter()
    focus_runs = 0
    feature_counts = Counter()
    error_notes = []

    for e in entries:
        c = e.get("classifier") or {}
        modes[c.get("mode", "n/a")] += 1
        if c.get("abstained"):
            abstained += 1
        if c.get("changedFromRules"):
            changed += 1
        l1 = e.get("layer1") or {}
        l1c = l1.get("classifier") or {}
        if l1:
            layer1_modes[l1c.get("mode", "n/a")] += 1
            if l1c.get("abstained"):
                layer1_abstained += 1
            layer1_chosen[l1.get("chosen", "n/a")] += 1
        chosen[e.get("chosen", "n/a")] += 1
        triggers[e.get("trigger", "n/a")] += 1
        fr = str(e.get("fallbackReason") or "")
        if fr.startswith("abstain"):
            abstain_reasons += 1
        elif fr:
            fallback[fr] += 1
            error_notes.append(f"seq {e.get('seq')} tick {e.get('tick')}: {short(fr, 200)}")
        if e.get("baseUnderAttack"):
            base_attack_entries += 1
        orders = e.get("ordersSubmitted") or []
        orders_total += len(orders)
        ores = str(e.get("orderResult", ""))
        if "fail" in ores.lower():
            order_fail_entries += 1
            error_notes.append(f"seq {e.get('seq')} tick {e.get('tick')} orderResult: {short(ores, 200)}")
        with contextlib.suppress(TypeError, ValueError):
            latencies.append(float(e.get("latencyMs", 0)))
        with contextlib.suppress(TypeError, ValueError):
            l1_latencies.append(float(l1.get("latencyMs", 0)))
        a = arch_of(e)
        if a:
            focus_runs += 1
            tf = a.get("teamFocus")
            inf = a.get("individualFocus")
            if tf:
                focus_team[tf] += 1
            if inf:
                focus_ind[inf] += 1
            if a.get("focusMode"):
                focus_modes[a.get("focusMode")] += 1
            if a.get("focusTrigger"):
                focus_triggers[a.get("focusTrigger")] += 1
            if a.get("featureCount"):
                feature_counts[str(a.get("featureCount"))] += 1

    add("## Quick verdict")
    add("")
    add("| Question | Answer |")
    add("|---|---|")
    report_answer = "YES" if (report is not None and report["final"]) else ("checkpoint only" if report else "NO")
    add(f"| Final report written? | {report_answer} |")
    add(f"| Journal entries | {n} (malformed lines: {bad_journal}) |")
    add(f"| Classifier modes | {kv(modes)} |")
    add(f"| Classifier flipped away from rules | {changed} |")
    add(f"| Layer 1 orders submitted | {orders_total} (entries with failed orderResult: {order_fail_entries}) |")
    add(f"| Base-under-attack decisions | {base_attack_entries} |")
    add(f"| Abstain fallbacks / non-abstain fallbacks | {abstain_reasons} / {sum(fallback.values())} |")
    add(f"| Architecture focus runs in journal | {focus_runs} |")
    add(f"| Enemy movement events | {len(enemy_entries)} |")
    mean_lat = f"{statistics.mean(latencies):.2f} ms" if latencies else "n/a"
    add(f"| Mean decision latency | {mean_lat} |")
    add("")

    if error_notes:
        add("## Errors / fallbacks seen")
        add("")
        for note in error_notes[:30]:
            add("- " + note)
        if len(error_notes) > 30:
            add(f"- ... ({len(error_notes) - 30} more)")
        add("")

    add("## Decisions (from journal)")
    add("")
    add(f"- Entries: {n}")
    add(f"- Chosen: {kv(chosen)}")
    add(f"- Classifier modes: {kv(modes)}")
    add(f"- Abstentions: {abstained}")
    add(f"- Triggers: {kv(triggers)}")
    add(f"- Abstain fallbacks: {abstain_reasons}")
    add(f"- Non-abstain fallback reasons: {kv(fallback) if fallback else 'none'}")
    add(f"- Layer 1 modes: {kv(layer1_modes)} (abstentions={layer1_abstained})")
    add(f"- Layer 1 chosen: {kv(layer1_chosen)}")
    if latencies:
        add(f"- Decision latency ms: mean={statistics.mean(latencies):.2f} "
            f"p50={statistics.median(latencies):.2f} max={max(latencies):.2f}")
    if l1_latencies:
        add(f"- Layer 1 latency ms: mean={statistics.mean(l1_latencies):.2f} "
            f"p50={statistics.median(l1_latencies):.2f} max={max(l1_latencies):.2f}")
    add("")

    add("## Architecture focus (Layer 1 team / Layer 2 individual)")
    add("")
    if focus_runs == 0:
        add("- No `architecture` blocks in this journal (older build or architecture disabled).")
    else:
        add(f"- Focus runs recorded in decisions: {focus_runs}")
        add(f"- Team focus: {kv(focus_team)}")
        add(f"- Individual focus: {kv(focus_ind)}")
        add(f"- Focus mode: {kv(focus_modes)}")
        add(f"- Focus trigger: {kv(focus_triggers)}")
        add(f"- Feature vector lengths seen: {', '.join(sorted(feature_counts)) or 'n/a'}")
    add("")

    add("## Report (performance report)")
    add("")
    if report is not None:
        add(f"- Written: {report['written']}")
        for section in TEXT_SECTIONS:
            body = report["sections"].get(section)
            if body is None:
                continue
            nonempty = [x for x in body if x.strip()]
            if not nonempty:
                continue
            add(f"- **{section}:**")
            for x in nonempty:
                add("  - " + short(x, 300))
    else:
        add("- No report file found. Journal below is the only source.")
    add("")

    shown = min(tail, n)
    add(f"## Last {shown} decisions" if n else "## Last decisions")
    add("")
    if not entries:
        add("- (none)")
    else:
        for e in entries[-tail:] if tail > 0 else []:
            c = e.get("classifier") or {}
            l1 = e.get("layer1") or {}
            a = arch_of(e)
            seg = (
                f"- seq {e.get('seq')} tick {e.get('tick')} | chosen={e.get('chosen')} | "
                f"mode={c.get('mode')} abstain={c.get('abstained')} changed={c.get('changedFromRules')} | "
                f"L1={l1.get('chosen', '-')} orders={len(e.get('ordersSubmitted') or [])} | "
                f"{short(e.get('orderResult', ''), 120)}"
            )
            if a:
                seg += f" | focus={a.get('teamFocus', '-')}/{a.get('individualFocus', '-')}"
            add(seg)
    add("")

    if enemy_entries:
        add(f"## Enemy movement (last {min(10, len(enemy_entries))} events, fog-legal)")
        add("")
        for e in enemy_entries[-10:]:
            text = json.dumps(e, ensure_ascii=False) if isinstance(e, (dict, list)) else str(e)
            add("- " + short(text, 300))
        add("")

    if full and report_text:
        add("## Full performance report")
        add("")
        add("```text")
        lines.extend(report_text.rstrip("\n").splitlines())
        add("```")
        add("")

    return "\n".join(lines) + "\n"


def main():
    ap = argparse.ArgumentParser(description="Summarize a Rusted Warfare Commander match for post-game reading.")
    ap.add_argument("--log-dir", default=DEFAULT_LOG_DIR)
    ap.add_argument("--list", action="store_true", help="list available matches")
    ap.add_argument("--match", default="", help="match id or unique prefix")
    ap.add_argument("--latest", action="store_true", help="use the newest match by file mtime")
    ap.add_argument("--tail", type=int, default=10, help="how many recent decisions to include")
    ap.add_argument("--full", action="store_true", help="append the full performance report")
    ap.add_argument("--no-write", action="store_true", help="print only, do not write summary files")
    ap.add_argument("--print", action="store_true", help="print the summary to stdout")
    ap.add_argument("--open", action="store_true", help="open the generated summary file")
    args = ap.parse_args()

    log_dir = os.path.abspath(args.log_dir)
    matches = find_matches(log_dir)
    if args.list or not matches:
        print(f"Log dir: {log_dir}")
        if not matches:
            print("No matches found (no commander-*.jsonl / report-*.txt).")
            return 1
        print("Matches (newest first):")
        for mid in matches:
            j = os.path.join(log_dir, "commander-" + mid + ".jsonl")
            r = os.path.join(log_dir, "report-" + mid + ".txt")
            print(
                f"  {mid}  time={match_time(mid) or '?'}  "
                f"journal={os.path.getsize(j) if os.path.isfile(j) else '-'}  "
                f"report={os.path.getsize(r) if os.path.isfile(r) else '-'}"
            )
        return 0

    if args.match:
        cands = [m for m in matches if m == args.match] or [m for m in matches if m.startswith(args.match)]
        if not cands:
            print(f"No match matches prefix {args.match!r}. Use --list.", file=sys.stderr)
            return 2
        match_id = cands[0]
    else:
        match_id = matches[0]  # --latest, or default when no --match

    summary = build_summary(log_dir, match_id, tail=max(0, args.tail), full=args.full)
    latest_path = os.path.join(log_dir, "summary-latest.md")
    summary_path = os.path.join(log_dir, "summary-" + match_id + ".md")
    if not args.no_write:
        try:
            os.makedirs(log_dir, exist_ok=True)
            with open(summary_path, "w", encoding="utf-8") as f:
                f.write(summary)
            with open(latest_path, "w", encoding="utf-8") as f:
                f.write(summary)
        except OSError as exc:
            print(f"Could not write summary files in {log_dir}: {exc}", file=sys.stderr)
            return 3
        print(f"Wrote: {summary_path}")
        print(f"Wrote: {latest_path}")
    if args.print or args.no_write:
        sys.stdout.write(summary)
    if args.open and not args.no_write:
        try:
            if os.name == "nt":
                os.startfile(latest_path)  # type: ignore[attr-defined]
            else:
                import webbrowser
                webbrowser.open("file://" + latest_path)
        except (OSError, AttributeError) as exc:
            print(f"Could not open summary: {exc}", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
