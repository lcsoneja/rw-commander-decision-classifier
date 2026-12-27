#!/usr/bin/env python3
"""Create a 1v1 AI-vs-AI spectator map with the two bases far apart.

Based on the 3-player "King of the Middle" skirmish map. Team 0 (human slot) is removed.
Team 1 uses the original team-1 base (west side); team 2 uses the original team-0 base
(south-east corner). Each team gets a Command Center, builder and tank.
"""
import base64
import gzip
import io
import re
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "test-assets/maps/skirmish/[p3]King of the Middle (3p).tmx"
DST = ROOT / "dev-tests/runs/visible-assets/maps/skirmish/0 Spectator 1v1.tmx"

def build() -> Path:
    text = SRC.read_text(encoding="utf-8")
    pat = re.compile(r'(<layer name="Units"[^>]*>\s*<data encoding="base64" compression="gzip">\s*)([^<]+?)(\s*</data>)')
    m = pat.search(text)
    assert m, "Units layer not found"
    width = 180
    data = bytearray(gzip.decompress(base64.b64decode(m.group(2))))
    # Clear all original team unit tiles (3 teams x 31 unit tiles).
    for idx in range(width * width):
        off = idx * 4
        v = int.from_bytes(data[off:off + 4], "little")
        if 509 <= v <= 509 + 3 * 31 - 1:
            data[off:off + 4] = (0).to_bytes(4, "little")
    fg = 509
    team1_cc, team1_builder, team1_tank = fg + 51, fg + 46, fg + 47
    team2_cc, team2_builder, team2_tank = fg + 87, fg + 82, fg + 83
    placements = {
        # Team 1: original west base (24, 89).
        (89, 24): team1_cc,
        (92, 24): team1_builder,
        (90, 26): team1_tank,
        # Team 2: original south-east team-0 base (148, 151) - far side of the map.
        (151, 148): team2_cc,
        (155, 148): team2_builder,
        (152, 146): team2_tank,
    }
    for (y, x), v in placements.items():
        off = (y * width + x) * 4
        data[off:off + 4] = int(v).to_bytes(4, "little")
    buf = io.BytesIO()
    with gzip.GzipFile(fileobj=buf, mode="wb", mtime=0) as gz:
        gz.write(bytes(data))
    enc = base64.b64encode(buf.getvalue()).decode("ascii")
    DST.parent.mkdir(parents=True, exist_ok=True)
    DST.write_text(text[:m.start(2)] + enc + text[m.end(2):], encoding="utf-8")
    return DST

if __name__ == "__main__":
    print(build())
