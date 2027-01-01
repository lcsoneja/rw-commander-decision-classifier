#!/usr/bin/env python3
"""Build dist/rw-commander-adaptive.jar on top of the preserved 0.1.0 jar.

Only the adaptive implementation classes plus the small 0.1.0-path hooks are
replaced/added. Every other entry is copied byte-for-byte from the 0.1.0 jar.
Entry timestamps are fixed so repeated builds are byte-identical.
"""
from __future__ import annotations

import hashlib
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BASELINE = ROOT / "dist" / "rw-commander-0.1.0.jar"
OUT = ROOT / "dist" / "rw-commander-adaptive.jar"
CLASSES = ROOT / "rw-commander-adaptive" / "build" / "classes"

REPLACED = {
    "rwcommander/CommanderConfig.class",
    "rwcommander/CommanderMod.class",
    "rwcommander/DecisionJournal.class",
    "rwcommander/DecisionJournal$Outcome.class",
    "rwcommander/Layer1Controller.class",
    "rwcommander/Layer1Controller$1.class",
    "rwcommander/Layer1Controller$2.class",
    "rwcommander/Layer1Controller$3.class",
    "rwcommander/ObservationSnapshot.class",
    "rwcommander/ObservationSnapshot$PoolInfo.class",
    "rwcommander/OptionGenerator.class",
    "rwcommander/OptionGenerator$1.class",
    "rwcommander/OptionGenerator$2.class",
    "rwcommander/OptionGenerator$3.class",
    "rwcommander/OptionGenerator$4.class",
    "rwcommander/OptionGenerator$Candidate.class",
    "rwcommander/PerformanceReport.class",
    "rwcommander/engine/CommanderArchitecture.class",
    "rwcommander/engine/Layer2Controller.class",
}
REMOVED = {"rwcommander/CommanderMod$1.class"}
ADDED_PREFIX = "rwcommander/engine/AdaptiveTeamBandit"
FIXED_TIME = (2026, 1, 1, 0, 0, 0)


def sha256(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as fh:
        for chunk in iter(lambda: fh.read(1 << 20), b""):
            h.update(chunk)
    return h.hexdigest()


def main() -> int:
    if not BASELINE.is_file():
        raise SystemExit(f"missing baseline jar: {BASELINE}")
    if not CLASSES.is_dir():
        raise SystemExit(f"missing compiled classes: {CLASSES}")
    with zipfile.ZipFile(BASELINE, "r") as zin, zipfile.ZipFile(
        OUT, "w", zipfile.ZIP_DEFLATED
    ) as zout:
        for item in zin.infolist():
            name = item.filename
            if name in REPLACED or name in REMOVED or name.startswith(ADDED_PREFIX):
                continue
            data = zin.read(name)
            if name == "mod.toml":
                text = data.decode("utf-8")
                if 'version = "0.1.0"' not in text:
                    raise SystemExit("baseline mod.toml does not contain version = \"0.1.0\"")
                data = text.replace('version = "0.1.0"', 'version = "0.1.0-adaptive"').encode("utf-8")
            info = zipfile.ZipInfo(name, date_time=FIXED_TIME)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = item.external_attr
            zout.writestr(info, data)
        class_files = sorted(CLASSES.rglob("*.class"))
        seen = set()
        for f in class_files:
            name = f.relative_to(CLASSES).as_posix()
            if not (name in REPLACED or name.startswith(ADDED_PREFIX)):
                raise SystemExit(f"unexpected class outside adaptive hook set: {name}")
            seen.add(name)
            info = zipfile.ZipInfo(name, date_time=FIXED_TIME)
            info.compress_type = zipfile.ZIP_DEFLATED
            zout.writestr(info, f.read_bytes())
        missing = (REPLACED | {n for n in seen if n.startswith(ADDED_PREFIX)}) - seen
        if missing:
            raise SystemExit(f"missing compiled classes: {sorted(missing)}")
    print(f"built {OUT}")
    print(f"size {OUT.stat().st_size} bytes")
    print(f"sha256 {sha256(OUT)}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
