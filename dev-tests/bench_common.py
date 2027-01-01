"""Shared constants and TMX helpers for the two-jar extended benchmark.

Measurement-only harness: this module never edits mod, classifier, AI, or baseline files.
"""
from __future__ import annotations

import base64
import gzip
import hashlib
import json
import os
import re
import struct
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
TEST_ASSETS = ROOT / "test-assets"
SKIRMISH = TEST_ASSETS / "maps" / "skirmish"
BENCH_MAPS = TEST_ASSETS / "bench-maps"
RUN_ROOT = ROOT / "dev-tests" / "extended-benchmark-runs"
MANIFEST_PATH = ROOT / "EXTENDED_BENCHMARK_MANIFEST.json"
RESULTS_PATH = ROOT / "EXTENDED_BENCHMARK_RESULTS.json"
DASHBOARD_PATH = ROOT / "EXTENDED_BENCHMARK_DASHBOARD.html"

JAVA = ROOT / "tools" / "jdk-25.0.5.1+2" / "bin" / "java.exe"
DESKTOP_JAR = ROOT / "rwx" / "desktop" / "build" / "compose" / "jars" / "RWX-windows-x64-1.2.1.jar"
PLAYTEST_ROOT = Path.home() / "Desktop" / "RW_Commander_Playtest"
PLAYTEST_PREFS = PLAYTEST_ROOT / "preferences.toml"
MODS_UNITS = PLAYTEST_ROOT / "mods" / "units"

JARS = [
    {
        "label": "0.1.0",
        "path": "dist/rw-commander-0.1.0.jar",
        "sha256": "d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920",
        "size": 45362563,
    },
    {
        "label": "current",
        "path": "dist/rw-commander.jar",
        "sha256": "98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8",
        "size": 45427268,
    },
]

MOD_CONFIGS = [
    {
        "name": "no-mod",
        "label": "classifier-only",
        "folderId": None,
        "title": None,
    },
    {
        "name": "EK",
        "label": "classifier + EK",
        "folderId": "2749712324",
        "title": "EK_Definitive_Edition_2026h59",
    },
    {
        "name": "AVP",
        "label": "classifier + AVP",
        "folderId": "1521492146",
        "title": "AVP 1.4.1",
    },
    {
        "name": "ChaosRust",
        "label": "classifier + ChaosRust",
        "folderId": "1677062363",
        "title": 'WarRust "Chaos & Order" 1.6.4',
    },
]

AREA_CONTROL_TITLE = "Area Control"
CLASSIFIER_TITLE = "RW Commander Decision Classifier"
FIXED_HARNESS_MODS = [
    {
        "id": "builtin:area-control",
        "title": AREA_CONTROL_TITLE,
        "note": "Enabled in every match, identical across all arms; never counted as an external mod under test.",
    }
]

# Four maps per formation, one per role.  These are the twelve maps from the task.
MAPS = [
    {"formation": "1v1", "role": "Land/Water Crossing", "teams": 2,
     "file": "[p2]Lake (2p).tmx", "slug": "1v1-land-water-crossing"},
    {"formation": "1v1", "role": "Naval Expansion", "teams": 2,
     "file": "[p2]Small_Island (2p).tmx", "slug": "1v1-naval-expansion"},
    {"formation": "1v1", "role": "Aerial, Lava-Separated", "teams": 2,
     "file": "[p2]Volcano Duel (2p).tmx", "slug": "1v1-aerial-lava-separated"},
    {"formation": "1v1", "role": "Land, Chokepoints & Siege", "teams": 2,
     "file": "[p2]Hills_(2p)_[By Tstis & KPSS].tmx", "slug": "1v1-land-chokepoints-siege"},
    {"formation": "2v2", "role": "Land/Water Crossing", "teams": 4,
     "file": "[p4]Ice Lake (4p) [by hxyy].tmx", "slug": "2v2-land-water-crossing"},
    {"formation": "2v2", "role": "Naval Expansion", "teams": 4,
     "file": "[p4]Islands (4p).tmx", "slug": "2v2-naval-expansion"},
    {"formation": "2v2", "role": "Aerial, Lava-Separated", "teams": 4,
     "file": "[p4]Lava Vortex (4p).tmx", "slug": "2v2-aerial-lava-separated"},
    {"formation": "2v2", "role": "Land, Chokepoints & Siege", "teams": 4,
     "file": "[p4]Circle Control (4p).tmx", "slug": "2v2-land-chokepoints-siege"},
    {"formation": "3v3", "role": "Land/Water Crossing", "teams": 6,
     "file": "[p6]Crossing (6p).tmx", "slug": "3v3-land-water-crossing"},
    {"formation": "3v3", "role": "Naval Expansion", "teams": 6,
     "file": "[p6]Shore to Shore (6p).tmx", "slug": "3v3-naval-expansion"},
    {"formation": "3v3", "role": "Aerial, Lava-Separated", "teams": 6,
     "file": "[p8]Bridges Over Lava (8p).tmx", "slug": "3v3-aerial-lava-separated"},
    {"formation": "3v3", "role": "Land, Chokepoints & Siege", "teams": 6,
     "file": "[p6]Valley Pass (6p).tmx", "slug": "3v3-land-chokepoints-siege"},
]

SMOKE_SEED = 20279999
SMOKE_TICKS = 1800
OFFICIAL_SEEDS = [20270001, 20270002, 20270003, 20270004]  # task section 5
OFFICIAL_TICKS = 36000
TICK_INTERVAL = 480
DIFFICULTY = 3
WORKERS = 6


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def team_letter(team_id: int) -> str:
    return chr(ord("A") + team_id)


def commanded_teams(formation: str, target_team: int):
    if formation == "1v1":
        return [target_team]
    if formation == "2v2":
        return [1, 3] if target_team == 1 else [2, 4]
    if formation == "3v3":
        return [1, 3, 5] if target_team == 1 else [2, 4, 6]
    raise ValueError(formation)


def ally_group(team_id: int) -> int:
    """Alternating slots: odd teams are alliance 0, even teams are alliance 1."""
    return 0 if team_id % 2 == 1 else 1


def _parse_tile_props(xml_text: str):
    props = {}
    for m in re.finditer(r'<tile id="(\d+)">(.*?)</tile>', xml_text, re.S):
        tile_id = int(m.group(1))
        body = m.group(2)
        team = re.search(r'<property name="team" value="(-?\d+)"/>', body)
        unit = re.search(r'<property name="unit" value="([^"]+)"/>', body)
        if team and unit:
            props[tile_id] = {"team": int(team.group(1)), "unit": unit.group(1)}
    return props


def _xml_escape_attr(v: str) -> str:
    return (v.replace("&", "&amp;").replace('"', "&quot;")
            .replace("<", "&lt;").replace(">", "&gt;"))


def _decode_layer_data(layer_tag: str, data_attrs: str, data_body: str):
    attrs = dict(re.findall(r'(\w+)="([^"]*)"', data_attrs))
    raw = data_body.strip()
    if attrs.get("encoding") != "base64":
        raise ValueError("unsupported TMX layer encoding: " + str(attrs.get("encoding")))
    blob = base64.b64decode("".join(raw.split()))
    if attrs.get("compression") == "gzip":
        blob = gzip.decompress(blob)
    elif attrs.get("compression") not in (None, "", "none"):
        raise ValueError("unsupported TMX compression: " + str(attrs.get("compression")))
    if len(blob) % 4 != 0:
        raise ValueError("TMX layer payload is not 32-bit aligned")
    return list(struct.unpack("<" + "I" * (len(blob) // 4), blob))


def _encode_layer_data(values):
    blob = struct.pack("<" + "I" * len(values), *values)
    payload = base64.b64encode(gzip.compress(blob)).decode("ascii")
    return "\r\n  " + "\r\n  ".join(payload[i:i + 120] for i in range(0, len(payload), 120))


def parse_start_units(text: str):
    """Return list of starts in the Units layer (index, x, y, team, unit, tileId)."""
    tsx = TEST_ASSETS / "tilesets" / "units.tsx"
    tsx_props = _parse_tile_props(tsx.read_text(encoding="utf-8", errors="replace"))
    # Units tileset is either inline (`name="units"`) or external (`source="units.tsx"`).
    mt = re.search(r'<tileset\b[^>]*(?:\bname="units"|\bsource="units\.tsx")[^>]*>', text)
    if not mt:
        raise ValueError("no units tileset (inline name='units' or source='units.tsx')")
    tag = mt.group(0)
    firstgid = int(re.search(r'\bfirstgid="(\d+)"', tag).group(1))
    if not tag.rstrip().endswith("/>"):
        end = text.index("</tileset>", mt.end())
        inline_props = _parse_tile_props(text[mt.end():end])
    else:
        inline_props = {}
    props = dict(tsx_props)
    props.update(inline_props)
    ml = re.search(r'<layer\b[^>]*\bname="Units"[^>]*>(.*?)</layer>', text, re.S)
    if not ml:
        raise ValueError("no Units layer")
    layer_tag = re.search(r'<layer\b[^>]*\bname="Units"[^>]*>', text).group(0)
    am = re.search(r'\bwidth="(\d+)"', layer_tag)
    width = int(am.group(1))
    dm = re.search(r'<data\b([^>]*)>(.*?)</data>', ml.group(1), re.S)
    values = _decode_layer_data(layer_tag, dm.group(1), dm.group(2))
    starts = []
    for idx, v in enumerate(values):
        if v == 0:
            continue
        tid = int(v) - firstgid
        p = props.get(tid)
        if p is None:
            continue
        starts.append({
            "index": idx,
            "x": idx % width,
            "y": idx // width,
            "team": p["team"],
            "unit": p["unit"],
            "tileId": tid,
        })
    return starts, values, firstgid, props, ml, dm, width


def build_derived_map(spec: dict):
    """Create one derived benchmark map: shift starts team i -> i+1, keep 0..5 on Bridges Over Lava.

    Adds team_info objects only to establish the approved alternating ally groups
    (odd teams = 0, even teams = 1).  No terrain/items/triggers are changed.
    """
    src = SKIRMISH / spec["file"]
    text = src.read_bytes().decode("utf-8")
    starts_before, values, firstgid, props, ml, dm, width = parse_start_units(text)
    new_values = list(values)
    spec_teams = spec["teams"]
    kept_original_teams = set(range(6)) if spec["file"].startswith("[p8]") else set(range(spec_teams))
    starts_after = []
    for s in starts_before:
        old_team = s["team"]
        idx = s["index"]
        if old_team not in kept_original_teams:
            # Drop starts 6..7 on Bridges Over Lava (approved).
            new_values[idx] = 0
            continue
        new_team = old_team + 1
        target = None
        for tid, p in props.items():
            if p["team"] == new_team and p["unit"] == s["unit"]:
                target = tid
                break
        if target is None:
            raise ValueError(f"no tile for team {new_team} unit {s['unit']}")
        new_values[idx] = firstgid + target
        starts_after.append({
            "index": idx,
            "x": s["x"],
            "y": s["y"],
            "team": new_team,
            "unit": s["unit"],
            "tileId": target,
        })
    # If the map has an inline `units` tileset that lacks the target team's tile
    # definitions, copy those <tile> entries from tilesets/units.tsx (properties only).
    mt = re.search(r'<tileset\b[^>]*\bname="units"[^>]*>', text)
    if mt and not mt.group(0).rstrip().endswith("/>"):
        end = text.index("</tileset>", mt.end())
        inline_props = _parse_tile_props(text[mt.end():end])
        tsx_text = (TEST_ASSETS / "tilesets" / "units.tsx").read_text(encoding="utf-8", errors="replace")
        inserts = []
        for s in starts_after:
            tid = s["tileId"]
            if tid in inline_props:
                continue
            tm = re.search(r'<tile id="%d">.*?</tile>' % tid, tsx_text, re.S)
            if not tm:
                raise ValueError(f"tilesets/units.tsx has no definition for tile {tid}")
            inserts.append(tm.group(0))
            inline_props[tid] = True
        if inserts:
            text = (text[:end] + "\r\n " + "\r\n ".join(inserts) +
                    "\r\n " + text[end:])
            starts_before, values, firstgid, props, ml, dm, width = parse_start_units(text)

    # Replace the Units layer data payload, preserving CRLF formatting style.
    new_data = _encode_layer_data(new_values)
    data_attrs = dm.group(1)
    new_units_layer = re.sub(
        r'(<data\b[^>]*>)(.*?)(</data>)',
        lambda m: m.group(1) + new_data + "\r\n " + m.group(3),
        ml.group(0), count=1, flags=re.S)
    out = text[:ml.start()] + new_units_layer + text[ml.end():]

    # Establish the approved alternating alliances via standard TMU team_info objects.
    # This is required because these maps have no team_info and the engine defaults
    # each team's allyGroup to its own team id. Maps that already carry a Triggers
    # objectgroup with map_info apply team_info in MissionEngine; add map_info where absent.
    team_objs = []
    for tid in range(1, spec_teams + 1):
        team_objs.append(
            f'  <object id="{19000 + tid}" name="team_{tid}_info" type="team_info" x="0" y="0" width="0" height="0">\r\n'
            f'   <properties>\r\n'
            f'    <property name="allyGroup" value="{ally_group(tid)}"/>\r\n'
            f'    <property name="credits" value="4000"/>\r\n'
            f'    <property name="team" value="{tid}"/>\r\n'
            f'   </properties>\r\n'
            f'  </object>\r\n')
    team_xml = "".join(team_objs)
    map_info_xml = (
        '  <object id="1" name="map_info" x="50" y="45" width="203" height="122">\r\n'
        '   <properties>\r\n'
        '    <property name="type" value="skirmish"/>\r\n'
        '   </properties>\r\n'
        '  </object>\r\n')
    m_og = re.search(r'<objectgroup\b[^>]*\bname="Triggers"[^>]*>', out, re.I)
    if m_og:
        tag = m_og.group(0)
        has_map_info = '<object' in out[m_og.end():] and 'name="map_info"' in out[m_og.end():]
        insert = ("" if ('name="map_info"' in out) else map_info_xml) + team_xml
        if tag.rstrip().endswith("/>"):
            new_tag = tag.rstrip()[:-2] + ">"
            out = (out[:m_og.start()] + new_tag + "\r\n" + insert +
                   " </objectgroup>" + out[m_og.end():])
        else:
            out = out[:m_og.end()] + "\r\n" + insert + out[m_og.end():]
    else:
        out = out.replace(
            "</map>",
            f' <objectgroup name="Triggers">\r\n{map_info_xml}{team_xml} </objectgroup>\r\n</map>')

    BENCH_MAPS.mkdir(parents=True, exist_ok=True)
    dst = BENCH_MAPS / spec["file"]
    dst.write_bytes(out.encode("utf-8"))
    return src, dst, starts_before, starts_after


def expected_active_titles(mod_cfg: dict):
    titles = [AREA_CONTROL_TITLE, CLASSIFIER_TITLE]
    if mod_cfg.get("title"):
        titles.append(mod_cfg["title"])
    return titles


def load_manifest():
    if not MANIFEST_PATH.is_file():
        return None
    return json.loads(MANIFEST_PATH.read_text(encoding="utf-8"))


def normalize_preferences(mod_cfg: dict) -> str:
    """Return playtest preferences with exactly the classifier + area-control + chosen external enabled."""
    text = PLAYTEST_PREFS.read_text(encoding="utf-8")
    text = re.sub(r'(?m)^aiDifficulty\s*=\s*".*"$', f'aiDifficulty = "{DIFFICULTY}"', text)

    chosen_id = mod_cfg.get("folderId")

    def update_settings(m):
        entries = m.group(1).split(",")
        out = []
        for e in entries:
            parts = e.split("|")
            token = parts[0]
            if "area-control" in e:
                enabled = True
            elif "rw-commander-classifier" in e:
                enabled = True
            elif chosen_id and (token == chosen_id or (chosen_id + "|") in e):
                enabled = True
            else:
                enabled = False
            parts[-1] = "enabled" if enabled else "disabled"
            out.append("|".join(parts))
        return 'modSettings = "' + ",".join(out) + '"'

    text, n = re.subn(r'(?m)^modSettings = "(.*)"$', update_settings, text)
    if n != 1:
        raise ValueError("could not find modSettings in playtest preferences")
    # Rebuild top-level mod entries: only active mods.
    text = re.sub(r'(?m)^"mod\.[^"]+" = \{\s*\}\r?\n', '', text)
    tops = [
        '"mod.area-control" = {  }',
        '"mod.rw-commander-classifier" = {  }',
    ]
    if chosen_id:
        tops.append(f'"mod.{chosen_id}" = {{  }}')
    text = "\n".join(tops) + "\n\n" + text
    return text


def _hardlink_or_copy(src: Path, dst: Path):
    dst.parent.mkdir(parents=True, exist_ok=True)
    try:
        os.link(src, dst)
    except OSError:
        import shutil
        shutil.copy2(src, dst)


def prepare_launch_home(home: Path, jar_path: Path, mod_cfg: dict):
    import shutil
    if home.exists():
        shutil.rmtree(home)
    (home / "mods" / "units").mkdir(parents=True)
    _hardlink_or_copy(jar_path, home / "mods" / "units" / "rw-commander.jar")
    chosen_id = mod_cfg.get("folderId")
    if chosen_id:
        src_root = MODS_UNITS / chosen_id
        dst_root = home / "mods" / "units" / chosen_id
        for src in src_root.rglob("*"):
            if src.is_file():
                _hardlink_or_copy(src, dst_root / src.relative_to(src_root))
    (home / "preferences.toml").write_text(normalize_preferences(mod_cfg), encoding="utf-8")
