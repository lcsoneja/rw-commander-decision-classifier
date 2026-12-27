#!/usr/bin/env python3
"""Generate rw-commander-mod/assets/mechanics-stats.tsv from unit INI definitions.

Provenance:
- Vanilla rows: rwx/assets/units/**/*.ini (source column "rwx-ini").
  Classic built-in defaults are used only when no INI row exists ("classic-default").
- MDA rows: Desktop/RW_Commander_Playtest/mods/units/1284801238/units/**/*.ini
  (Moo's Defence Agency v3.1, source column "mda-v3.1-ini").
- AEA rows: Desktop/RW_Commander_Playtest/mods/units/1857293239/**/*.ini
  (AEA Mod Pack 1.6, source column "aea-v1.6-ini").

Duplicate ids are resolved by load order: vanilla < classic-default < MDA < AEA, so
each later source wins (in particular every mod row wins over a vanilla/classic row).

The mod parser reuses the vanilla parser's conventions: copyFrom / ROOT template and
@copyFromSection inheritance, turret weapons, delay seconds-to-ms conversion and price
strings with resources. Resource costs that are not credits use the documented 4x scalar
weight for the single price column (the runtime learning cache uses the same 4x weight).

Every value comes from the INIs or classic defaults; there are no hand-tuned balance numbers.
"""
import contextlib
import glob
import os
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
INI_DIR = ROOT / "rwx" / "assets" / "units"
OUT = ROOT / "rw-commander-mod" / "assets" / "mechanics-stats.tsv"

PLAYTEST_UNITS_DIR = Path(os.environ.get(
    "RW_PLAYTEST_UNITS_DIR",
    str(ROOT.parent / "RW_Commander_Playtest" / "mods" / "units"),
))

# Numeric Steam Workshop folder ids under PLAYTEST_UNITS_DIR. The source labels are kept
# distinct so every TSV row states which mod provided it.
MOD_SOURCES = [
    {
        "id": "mda",
        "dir": "1284801238",
        "source": "mda-v3.1-ini",
        "title": "Moo's Defence Agency v3.1",
    },
    {
        "id": "aea",
        "dir": "1857293239",
        "source": "aea-v1.6-ini",
        "title": "AEA Mod Pack 1.6",
    },
]

RESOURCE_PRICE_WEIGHT = 4.0
ENERGY_PRICE_WEIGHT = 1.0


def parse(path):
    sections = {}
    sec = "core"
    sections.setdefault(sec, {})
    for raw in Path(path).read_text(encoding="utf-8", errors="ignore").splitlines():
        line = raw.split("#", 1)[0].strip()
        if not line:
            continue
        m = re.match(r"^\[([^\]]+)\]", line)
        if m:
            sec = m.group(1).strip()
            sections.setdefault(sec, {})
            continue
        m = re.match(r"^([A-Za-z_][A-Za-z0-9_]*)\s*:\s*(.*)$", line)
        if m:
            sections.setdefault(sec, {})[m.group(1)] = m.group(2).strip()
    return sections


def num(d, k, default=""):
    v = d.get(k, "")
    return v if v != "" else default


def to_float(v):
    v = (v or "").strip()
    if not v:
        return "0"
    try:
        f = float(v)
        if f != f or f in (float("inf"), float("-inf")):
            return "0"
        return f"{f:g}"
    except ValueError:
        m = re.match(r"[-+]?[0-9.]+", v)
        return m.group(0) if m else "0"


def to_num(v):
    try:
        return float(to_float(v))
    except ValueError:
        return 0.0


def to_ms(v):
    """Vanilla convention: s suffix -> *1000, ms suffix -> value, bare number -> value."""
    v = (v or "").strip().lower()
    if not v:
        return "0"
    try:
        if v.endswith("ms"):
            return f"{float(v[:-2]):g}"
        if v.endswith("s"):
            return f"{float(v[:-1]) * 1000.0:g}"
        return f"{float(v):g}"
    except ValueError:
        m = re.match(r"[-+]?[0-9.]+", v)
        return m.group(0) if m else "0"


def to_ticks(v):
    """Convert a delay value to engine ticks so plain numeric INI delays stay comparable.

    Plain numbers are already engine ticks (60 ticks per second). Explicit 's' values are
    converted at 60 TPS; explicit 'ms' values are divided by the ms per tick.
    """
    v = (v or "").strip().lower()
    if not v:
        return 0.0
    try:
        if v.endswith("ms"):
            return float(v[:-2]) * 60.0 / 1000.0
        if v.endswith("s"):
            return float(v[:-1]) * 60.0
        return float(v)
    except ValueError:
        m = re.match(r"[-+]?[0-9.]+", v)
        try:
            return float(m.group(0)) if m else 0.0
        except ValueError:
            return 0.0


def bval(v, default=False):
    if v is None:
        return default
    s = str(v).strip().lower()
    if s.startswith("if "):
        return True
    if s in ("true", "1", "yes", "on"):
        return True
    if s in ("false", "0", "no", "off", ""):
        return False
    return default


def parse_price(value):
    """Parse a core price string into one scalar.

    Examples: '1500' -> 1500; '42000, uranium=2000' -> 42000 + 4*2000;
    'credits=1500' -> 1500; '3000,energy=1' -> 3001.
    """
    if value is None:
        return 0.0
    text = str(value).strip()
    if not text:
        return 0.0
    total = 0.0
    positional = 0
    for token in re.split(r"[,;]", text):
        token = token.strip()
        if not token:
            continue
        m = re.match(r"^([A-Za-z_][A-Za-z0-9_.\-]*)\s*[:=]\s*([-+]?[0-9.]+)$", token)
        if m:
            key = m.group(1).strip().lower()
            val = float(m.group(2))
            if key == "credits":
                total += val
            elif key == "energy":
                total += val * ENERGY_PRICE_WEIGHT
            else:
                total += val * RESOURCE_PRICE_WEIGHT
            continue
        m = re.search(r"[-+]?[0-9.]+", token)
        if not m:
            continue
        val = float(m.group(0))
        if positional == 0:
            total += val
        elif positional == 1:
            total += val * RESOURCE_PRICE_WEIGHT
        else:
            total += val * RESOURCE_PRICE_WEIGHT
        positional += 1
    if total != total or total in (float("inf"), float("-inf")):
        return 0.0
    return max(0.0, total)


def split_refs(value):
    if not value:
        return []
    return [r.strip().strip('"').strip("'") for r in str(value).split(",") if r.strip().strip('"').strip("'")]


class ModParser:
    """Resolves copyFrom / ROOT / @copyFromSection for one mod directory."""

    def __init__(self, mod_dir):
        self.mod_dir = Path(mod_dir)
        self._parsed = {}
        self._resolved = {}
        self.templates = {}
        self.warnings = []

    def parse_file(self, path):
        key = str(Path(path).resolve())
        cached = self._parsed.get(key)
        if cached is not None:
            return cached
        sections = parse(path)
        self._parsed[key] = sections
        return sections

    def load_templates(self):
        for path in sorted(self.mod_dir.rglob("*.template")):
            sections = self.parse_file(path)
            for name, data in sections.items():
                self.templates.setdefault(name, data)

    def find_ref_file(self, ref, current_dir):
        ref = (ref or "").strip().replace("\\", "/")
        if not ref:
            return None
        if ref.lower().startswith("root:"):
            rel = ref.split(":", 1)[1].strip().lstrip("/")
            cand = self.mod_dir / rel
        else:
            cand = Path(current_dir) / ref
        if cand.is_file():
            return cand
        for suffix in (".ini", ".template"):
            alt = cand.with_name(cand.name + suffix)
            if alt.is_file():
                return alt
        name = cand.name
        for base in (Path(current_dir), self.mod_dir):
            try:
                for p in base.rglob(name):
                    if p.is_file():
                        return p
            except OSError:
                pass
        return None

    def load_unit_file(self, path, stack=None):
        key = str(Path(path).resolve())
        cached = self._resolved.get(key)
        if cached is not None:
            return cached
        if stack is None:
            stack = set()
        if key in stack:
            return {}
        stack = set(stack)
        stack.add(key)
        sections = self.parse_file(path)
        core = sections.get("core", {})
        base = {}
        for ref in split_refs(core.get("copyFrom", "")):
            target = self.find_ref_file(ref, Path(path).parent)
            if target is None:
                self.warnings.append(f"copyFrom target not found: {ref} in {path}")
                continue
            ref_sections = self.load_unit_file(target, stack)
            for sec, data in ref_sections.items():
                base.setdefault(sec, {}).update(data)
        result = {sec: dict(data) for sec, data in base.items()}
        for sec, data in sections.items():
            result.setdefault(sec, {}).update(data)
        self._resolved[key] = result
        return result

    def resolve_section(self, name, sections, stack=None):
        if not name:
            return {}
        if stack is None:
            stack = set()
        if name in stack:
            return {}
        raw = sections.get(name)
        if raw is None:
            raw = self.templates.get(name)
        if raw is None:
            return {}
        stack = set(stack)
        stack.add(name)
        out = {}
        for ref in split_refs(raw.get("@copyFromSection", "")):
            out.update(self.resolve_section(ref, sections, stack))
        out.update(raw)
        return out

    def turret_section(self, name, sections):
        resolved = self.resolve_section(name, sections)
        seen = {name}
        while True:
            cf = (resolved.get("copyFrom") or "").strip()
            if not cf or cf.lower().startswith("root:"):
                break
            candidates = []
            if re.fullmatch(r"[0-9]+", cf):
                candidates.append("turret_" + cf)
            else:
                candidates.append("turret_" + cf)
                candidates.append(cf)
            base_name = next((c for c in candidates if c in sections or c in self.templates), None)
            if base_name is None or base_name in seen:
                break
            seen.add(base_name)
            base = self.resolve_section(base_name, sections)
            merged = dict(base)
            merged.update(resolved)
            resolved = merged
        return resolved

    def unit_row(self, path, source):
        sections = self.load_unit_file(path)
        core = sections.get("core", {})
        name = (core.get("name") or "").strip()
        if not name or name.lower() in ("null", "none", "missing_unit"):
            return None
        price = parse_price(core.get("price", "0"))
        if price <= 0.0:
            return None
        hp = to_num(num(core, "maxHp", num(core, "hitPoints", "0")))
        armor = to_num(num(core, "armour", num(core, "armor", "0")))
        radius = to_num(num(core, "radius", "0"))
        attack = self.resolve_section("attack", sections) if "attack" in sections else {}
        movement = self.resolve_section("movement", sections) if "movement" in sections else {}
        mt = (movement.get("movementType") or core.get("movementType") or "").upper()
        is_building = bval(core.get("isBuilding"), False) or mt == "NONE"
        built_from = (core.get("builtFrom_1_name") or core.get("builtFrom_2_name")
                       or core.get("builtFrom_1") or "")
        speed = to_num(num(movement, "moveSpeed", num(movement, "speed", "0")))
        build_speed = to_num(num(core, "buildSpeed", "0"))
        energy_max = to_num(num(core, "energyMax", "0"))
        energy_usage = to_num(num(core, "energyUsage", "0"))
        can_build = sum(1 for k in core if re.match(r"^canBuild_[0-9]+_name$", k))
        transport_cap = to_num(num(core, "maxTransportingUnits", "0"))

        # Projectile sections available in this unit file.
        projectiles = {}
        for sec in sections:
            if not sec.lower().startswith("projectile_"):
                continue
            data = self.resolve_section(sec, sections)
            key = sec[len("projectile_"):].strip()
            dmg = to_num(data.get("directDamage", "0")) + to_num(data.get("areaDamage", "0"))
            projectiles[key] = {
                "damage": dmg,
                "areaDamage": to_num(data.get("areaDamage", "0")),
                "areaRadius": to_num(data.get("areaRadius", "0")),
            }
            if re.fullmatch(r"[0-9]+", key):
                projectiles[str(int(key))] = projectiles[key]

        def find_projectile(pid):
            if pid is None:
                pid = "1"
            key = str(pid).strip()
            for k in (key, key.lower(), key.lstrip("0") or "0"):
                if k in projectiles:
                    return projectiles[k]
                for pk, pv in projectiles.items():
                    if pk.lower() == k.lower():
                        return pv
            return None

        turret_names = sorted(
            sec for sec in sections
            if re.match(r"^turret_(?!template_)", sec, re.IGNORECASE)
        )
        base_delay = to_ticks(attack.get("shootDelay", core.get("shootDelay", "0")))
        turrets = []
        for tname in turret_names:
            t = self.turret_section(tname, sections)
            if not bval(t.get("canShoot"), True):
                continue
            proj = find_projectile(t.get("projectile", "1"))
            if proj is None:
                continue
            tdelay = to_ticks(t.get("delay", "")) or base_delay
            turrets.append((t, proj, tdelay))
        if base_delay <= 0.0:
            for _, _, td in turrets:
                if td > 0.0:
                    base_delay = td
                    break

        volley = 0.0
        max_projectile_damage = max([p["damage"] for p in projectiles.values()] or [0.0])
        max_range = to_num(attack.get("maxAttackRange", "0"))
        flags_seen = False
        ground = air = sea = False

        def absorb_flags(data):
            nonlocal flags_seen, ground, air, sea
            for key, idx in (("canAttackLandUnits", 0), ("canAttackFlyingUnits", 1),
                              ("canAttackUnderwaterUnits", 2)):
                if key in data:
                    flags_seen = True
                    val = bval(data.get(key), False)
                    if idx == 0:
                        ground = ground or val
                    elif idx == 1:
                        air = air or val
                    else:
                        sea = sea or val

        absorb_flags(attack)
        for t, proj, tdelay in turrets:
            absorb_flags(t)
            dmg = proj["damage"]
            if dmg <= 0.0:
                continue
            scale = 1.0
            if base_delay > 0.0 and tdelay > 0.0:
                scale = base_delay / tdelay
            volley += dmg * scale
            max_range = max(max_range, to_num(t.get("maxAttackRange", "0")))

        can_attack = bval(attack.get("canAttack"), False) or volley > 0.0
        if not can_attack:
            ground = air = sea = False
            volley = 0.0
        elif volley <= 0.0:
            volley = max_projectile_damage
        if not flags_seen and can_attack:
            ground = mt != "AIR"
            air = mt == "AIR"
            sea = mt == "WATER"

        area_dmg = 0.0
        splash_radius = 0.0
        for data in sections.values():
            area_dmg = max(area_dmg, to_num(data.get("areaDamage", "0")))
            splash_radius = max(splash_radius, to_num(data.get("areaRadius", "0")))

        return {
            "id": name,
            "price": f"{price:g}",
            "hp": f"{max(0.0, hp):g}",
            "armor": f"{max(0.0, armor):g}",
            "radius": f"{max(0.0, radius):g}",
            "movement": mt or "STATIC",
            "canAttack": "1" if can_attack else "0",
            "canHitGround": "1" if ground else "0",
            "canHitAir": "1" if air else "0",
            "canHitSea": "1" if sea else "0",
            "range": f"{max(0.0, max_range):g}",
            "reload": f"{max(0.0, base_delay):g}",
            "damage": f"{max(0.0, volley):g}",
            "isBuilding": "1" if is_building else "0",
            "builtFrom": built_from,
            "source": source,
            "speed": f"{max(0.0, speed):g}",
            "buildSpeed": f"{max(0.0, build_speed):g}",
            "areaDamage": f"{max(0.0, area_dmg):g}",
            "splashRadius": f"{max(0.0, splash_radius):g}",
            "energyMax": f"{max(0.0, energy_max):g}",
            "energyUsage": f"{max(0.0, energy_usage):g}",
            "canBuildCount": str(can_build),
            "transportCap": f"{max(0.0, transport_cap):g}",
        }


def parse_vanilla():
    rows = {}
    for f in sorted(glob.glob(os.path.join(str(INI_DIR), "**", "*.ini"), recursive=True)):
        s = parse(f)
        core = s.get("core", {})
        name = core.get("name")
        if not name or name.lower() in ("null", "none", "missing_unit"):
            continue
        attack = s.get("attack", {})
        movement = s.get("movement", {})
        dmg = 0.0
        area_dmg = 0.0
        splash_radius = 0.0
        for _sec, d in s.items():
            for k in ("directDamage", "areaDamage"):
                with contextlib.suppress(ValueError):
                    dmg = max(dmg, float(d.get(k, 0)))
            with contextlib.suppress(ValueError):
                area_dmg = max(area_dmg, float(d.get("areaDamage", 0)))
            with contextlib.suppress(ValueError):
                splash_radius = max(splash_radius, float(d.get("areaRadius", 0)))
        mt = (movement.get("movementType") or core.get("movementType") or "").upper()
        is_building = "1" if (core.get("isBuilding", "").lower() in ("true", "1") or mt == "NONE") else "0"
        built_from = core.get("builtFrom_1_name", "") or core.get("builtFrom_2_name", "") or ""
        speed = to_float(num(movement, "moveSpeed", num(movement, "speed", "0")))
        build_speed = to_float(num(core, "buildSpeed", "0"))
        energy_max = to_float(num(core, "energyMax", "0"))
        energy_usage = to_float(num(core, "energyUsage", "0"))
        can_build = sum(1 for k in core if re.match(r"^canBuild_[0-9]+_name$", k))
        transport_cap = to_float(num(core, "maxTransportingUnits", "0"))
        rows[name] = {
            "id": name,
            "price": to_float(num(core, "price", "0")),
            "hp": to_float(num(core, "maxHp", num(core, "hitPoints", "0"))),
            "armor": to_float(num(core, "armour", num(core, "armor", "0"))),
            "radius": to_float(num(core, "radius", "0")),
            "movement": mt or "STATIC",
            "canAttack": "1" if attack.get("canAttack", "").lower() in ("true", "1") else "0",
            "canHitGround": "1" if attack.get("canAttackLandUnits", "").lower() in ("true", "1") else "0",
            "canHitAir": "1" if attack.get("canAttackFlyingUnits", "").lower() in ("true", "1") else "0",
            "canHitSea": "1" if attack.get("canAttackUnderwaterUnits", "").lower() in ("true", "1") else "0",
            "range": to_float(num(attack, "maxAttackRange", "0")),
            "reload": to_ms(num(attack, "shootDelay", "0")),
            "damage": f"{dmg:g}",
            "isBuilding": is_building,
            "builtFrom": built_from,
            "source": "rwx-ini",
            "speed": speed,
            "buildSpeed": build_speed,
            "areaDamage": f"{area_dmg:g}",
            "splashRadius": f"{splash_radius:g}",
            "energyMax": energy_max,
            "energyUsage": energy_usage,
            "canBuildCount": str(can_build),
            "transportCap": transport_cap,
        }
    return rows


def add_classic_defaults(rows):
    # Classic built-in types (not shipped as INI in this RWX repo): values from classic
    # Rusted Warfare 1.x defaults, used only when no INI row exists.
    classic = [
        # id, price, hp, armor, radius, movement, canAttack, ground, air, sea, range, reload, damage, isBuilding, builtFrom
        ("builder", 500, 1000, 0, 12, "LAND", 0, 0, 0, 0, 0, 0, 0, 0, "commandCenter"),
        ("commandCenter", 3000, 6000, 0, 60, "STATIC", 0, 0, 0, 0, 0, 0, 0, 1, ""),
        ("landFactory", 700, 2000, 0, 40, "STATIC", 0, 0, 0, 0, 0, 0, 0, 1, "builder"),
        ("airFactory", 1000, 1500, 0, 40, "STATIC", 0, 0, 0, 0, 0, 0, 0, 1, "builder"),
        ("seaFactory", 1000, 2000, 0, 40, "STATIC", 0, 0, 0, 0, 0, 0, 0, 1, "builder"),
        ("extractor", 700, 1200, 0, 30, "STATIC", 0, 0, 0, 0, 0, 0, 0, 1, "builder"),
        ("hoverTank", 450, 800, 0, 18, "HOVER", 1, 1, 0, 1, 200, 60, 60, 0, "landFactory"),
        ("gunShip", 800, 1500, 0, 24, "AIR", 1, 1, 1, 0, 220, 60, 70, 0, "airFactory"),
        ("megaTank", 800, 2500, 0, 26, "LAND", 1, 1, 0, 0, 240, 90, 90, 0, "landFactory"),
        ("laserTank", 1300, 2200, 0, 24, "LAND", 1, 1, 1, 0, 260, 110, 120, 0, "landFactory"),
        ("laserDefence", 1200, 2000, 0, 30, "STATIC", 1, 1, 1, 0, 280, 120, 100, 1, "builder"),
        ("repairbay", 1500, 2500, 0, 40, "STATIC", 0, 0, 0, 0, 0, 0, 0, 1, "builder"),
        ("experimentalLandFactory", 11000, 12000, 0, 60, "STATIC", 0, 0, 0, 0, 0, 0, 0, 1, "builder"),
        ("turretT1", 500, 1000, 0, 20, "STATIC", 1, 1, 0, 0, 220, 80, 50, 1, "builder"),
        ("antiAirTurret", 700, 1000, 0, 20, "STATIC", 1, 0, 1, 0, 240, 60, 60, 1, "builder"),
    ]
    for c in classic:
        if c[0] in rows:
            continue
        keys = ["id", "price", "hp", "armor", "radius", "movement", "canAttack", "canHitGround",
                "canHitAir", "canHitSea", "range", "reload", "damage", "isBuilding", "builtFrom"]
        d = dict(zip(keys, c, strict=True))
        d["source"] = "classic-default"
        rows[c[0]] = d
    extra_defaults = {
        "speed": "0", "buildSpeed": "0", "areaDamage": "0", "splashRadius": "0",
        "energyMax": "0", "energyUsage": "0", "canBuildCount": "0", "transportCap": "0",
    }
    for r in rows.values():
        for k, v in extra_defaults.items():
            r.setdefault(k, v)
    # Classic fallback values for the classic-only rows (RW classic defaults; INI wins when present).
    classic_extras = {
        "builder": {"speed": "0.8", "buildSpeed": "1", "canBuildCount": "16"},
        "landFactory": {"buildSpeed": "1"},
        "airFactory": {"buildSpeed": "1"},
        "seaFactory": {"buildSpeed": "1"},
        "extractor": {"energyUsage": "0"},
        "hoverTank": {"speed": "1.4"},
        "gunShip": {"speed": "2.0"},
        "megaTank": {"speed": "1.0"},
        "laserTank": {"speed": "1.0"},
        "turretT1": {"buildSpeed": "1"},
        "antiAirTurret": {"buildSpeed": "1"},
    }
    for name, extra in classic_extras.items():
        if name in rows and rows[name].get("source") == "classic-default":
            rows[name].update(extra)


def add_mod_rows(rows):
    counts = {}
    warnings = []
    for mod in MOD_SOURCES:
        mod_dir = PLAYTEST_UNITS_DIR / mod["dir"]
        if not mod_dir.is_dir():
            raise SystemExit(f"MISSING mod directory for {mod['title']}: {mod_dir}")
        parse_root = mod_dir / "units" if (mod_dir / "units").is_dir() else mod_dir
        parser = ModParser(mod_dir)
        parser.load_templates()
        added = 0
        skipped_zero_price = 0
        ini_files = sorted(parse_root.rglob("*.ini"))
        for path in ini_files:
            row = parser.unit_row(path, mod["source"])
            if row is None:
                skipped_zero_price += 1
                continue
            rows[row["id"]] = row
            added += 1
        counts[mod["source"]] = {"ini": len(ini_files), "emitted": added, "skipped": skipped_zero_price}
        warnings.extend(parser.warnings)
    return counts, warnings


def main():
    rows = parse_vanilla()
    vanilla_count = len(rows)
    add_classic_defaults(rows)
    classic_count = len(rows) - vanilla_count
    mod_counts, warnings = add_mod_rows(rows)

    cols = ["id", "price", "hp", "armor", "radius", "movement", "canAttack", "canHitGround",
            "canHitAir", "canHitSea", "range", "reload", "damage", "isBuilding", "builtFrom",
            "source", "speed", "buildSpeed", "areaDamage", "splashRadius", "energyMax",
            "energyUsage", "canBuildCount", "transportCap"]
    OUT.parent.mkdir(parents=True, exist_ok=True)
    lines = ["\t".join(cols)]
    for name in sorted(rows):
        r = rows[name]
        lines.append("\t".join(str(r[c]) for c in cols))
    OUT.write_text("\n".join(lines) + "\n", encoding="utf-8", newline="\n")
    print(f"wrote {len(rows)} rows to {OUT}")
    print(f"vanilla ini rows: {vanilla_count}, classic-default rows: {classic_count}")
    for src, c in mod_counts.items():
        print(f"mod {src}: {c['ini']} ini files, {c['emitted']} rows emitted, {c['skipped']} skipped (no positive price)")
    print("attack-capable:", sum(1 for r in rows.values() if r["canAttack"] == "1"),
          "buildings:", sum(1 for r in rows.values() if r["isBuilding"] == "1"))
    if warnings:
        print(f"warnings ({len(warnings)}):")
        for w in warnings[:25]:
            print("  " + w)
        if len(warnings) > 25:
            print(f"  ... {len(warnings) - 25} more")


if __name__ == "__main__":
    main()
