#!/usr/bin/env python3
"""Six-cell 36,000-tick canary for the attack-feasibility fix jars.

Uses the same orthogonal six cells as run_orthogonal_smoke.py, but:
- cell 1 uses dist/rw-commander-0.1.0-fixed.jar (fixed 0.1.0 baseline)
- cells 2-6 use dist/rw-commander-adaptive.jar (fixed base + adaptive bandit)
- 36,000 ticks per cell, seed 20270001, tick interval 480, Impossible
- outputs go to separate canary paths so the historical smoke evidence is untouched
"""
from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import run_orthogonal_smoke as smoke  # noqa: E402

smoke.TICKS = 36000
smoke.TIMEOUT_SEC = 900
smoke.OUT_ROOT = HERE / "smoke-orthogonal-36k-attackfix-runs"
smoke.OUT_JSON = smoke.ROOT / "ATTACK_FIX_CANARY_RESULTS.json"
smoke.OUT_MD = smoke.ROOT / "ATTACK_FIX_CANARY_REPORT.md"
smoke.REPORT_TITLE = "Adaptive Commander — Attack-Feasibility Fix Six-Cell 36,000-Tick Canary"
smoke.JARS = {
    "0.1.0": {
        "path": "dist/rw-commander-0.1.0-fixed.jar",
        "sha256": "d2b727d99ded5fdb2e013ee48c5f1e290bdbda08ea27b3ffa2937c825d280a14",
    },
    "adaptive": {
        "path": "dist/rw-commander-adaptive.jar",
        "sha256": "609652b6ffc4a9e0b88df00d0f3d3e8d0dc8bb5f474006821853ccb94bfd30c7",
    },
}
smoke.BASELINE_CELL_NOTE = [
    "- Cell 1 uses `dist/rw-commander-0.1.0-fixed.jar` (0.1.0 plus the",
    "  attack-feasibility input/logging fix); the adaptive layer does not exist",
    "  in it, so zero adaptive records is the expected baseline.",
    "- Cells 2-6 use `dist/rw-commander-adaptive.jar` (the same fixed 0.1.0 base",
    "  plus the adaptive bandit).",
    "- The attack gate compares own combat power with visible enemy mobile power;",
    "  enemy buildings are logged separately as `visibleEnemyStaticPower`.",
]

if __name__ == "__main__":
    raise SystemExit(smoke.main(sys.argv[1:]))
