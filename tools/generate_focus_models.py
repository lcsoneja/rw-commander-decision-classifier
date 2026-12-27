#!/usr/bin/env python3
"""Generates the two optional local ONNX focus-advisor models.

Layer 2 (Team Strategy):    team_strategy.onnx     input [1, 64] float32 -> 5 probs
Layer 1 (Individual AI):    individual_tactic.onnx input [1, 69] float32 -> 7 probs
                              (64 state features + 5 team-directive one-hot)

Both models are tiny linear-softmax advisors. They never replace the deterministic
Utility AI; the Java side blends them: final = (1-w)*utility + w*onnx_prob, and falls
back to 100% Utility AI if a model is missing, corrupt, or outputs invalid values.
"""
from pathlib import Path

import numpy as np
import onnx
from onnx import TensorProto, helper, numpy_helper

ROOT = Path(__file__).resolve().parent.parent
MODELS_DIR = ROOT / "rw-commander-mod" / "models"
ASSETS_DIR = ROOT / "rw-commander-mod" / "assets" / "models"

# Feature indices (must match FeatureEncoder.java)
S_CREDITS = 0
S_INCOME = 1
S_AFFORDABLE = 2
S_OWN_UNITS = 3
S_OWN_POWER = 4
S_OWN_BUILDINGS = 5
S_OWN_BUILDERS = 6
S_OWN_HARVESTERS = 7
S_COMBAT_GROUND = 8
S_COMBAT_AIR = 9
S_ANTI_AIR = 10
S_ARTILLERY = 11
S_MOBILITY = 12
S_HARVESTER_CAP = 13
S_BUILDER_POWER = 14
S_TRANSPORT_CAP = 15
S_SCOUT = 16
S_ARMY_NEAR_BASE = 17
S_ARMY_RATIO = 18
S_FACTORIES = 19
S_TARGET_HP = 20
S_TARGET_DIST = 21
S_TARGET_BUILDING = 22
S_TARGET_THREAT = 23
S_TARGET_VALUE = 24
S_TARGET_KNOWN = 25
S_ENEMIES = 26
S_ENEMY_POWER = 27
S_THREAT_NEAR_BASE = 28
S_NEAREST_ENEMY = 29
S_ENEMY_AIR = 30
S_ENEMY_ARMORED = 31
S_ENEMY_ADVANCING = 32
S_ENEMY_RETREATING = 33
S_ENEMY_VISIBLE = 34
S_INTENT_ATTACK = 35
S_INTENT_DEFEND = 36
S_INTENT_EXPAND = 37
S_INTENT_HARASS = 38
S_INTENT_SCOUT = 39
S_INTENT_RETREAT = 40
S_INTENT_UNKNOWN = 41
S_INTENT_CONF = 42
S_INTENT_D_NEAREST = 43
S_INTENT_VISIBLE = 44
S_MAP_PASSABLE = 45
S_MAP_RESOURCES = 46
S_MAP_CHOKES = 47
S_MAP_NEAR_CHOKE = 48
S_MAP_NEAREST_RESOURCE = 49
S_MAP_BASE_NEAR_WATER = 50
S_TIME_PHASE = 51
S_TIME_EARLY = 52
S_TIME_MID = 53
S_TIME_LATE = 54
S_THREAT_BEARING_COS = 55
S_THREAT_BEARING_SIN = 56
S_THREAT_CONCENTRATION = 57
S_OWN_BEARING_COS = 58
S_OWN_BEARING_SIN = 59
S_BELIEF_UNCERTAINTY = 60
S_ENEMY_SUPERWEAPON_THREAT = 61
S_ZONE_HAZARD_AT_BASE = 62
S_STALEMATE_PRESSURE = 63

# Class order must match TeamDirective.ALL and TacticalFocus.ALL in Java exactly.
TEAM_CLASSES = ["Coordinate_Push", "Team_Defend", "Tech_Race", "Map_Control", "Economic_Boom"]
INDIVIDUAL_CLASSES = [
    "Expand_Economy", "Defend_Choke", "Flank_Harass", "Retreat_And_Regroup",
    "Send_Scout", "Tech_Up", "Push_Objective",
]


def _weights(n_features: int, rows: dict[int, dict[int, float]], bias: list[float]) -> tuple[np.ndarray, np.ndarray]:
    n_classes = len(bias)
    w = np.zeros((n_features, n_classes), dtype=np.float32)
    b = np.array(bias, dtype=np.float32).reshape(1, n_classes)
    for cls, feats in rows.items():
        for feat, weight in feats.items():
            w[feat, cls] = np.float32(weight)
    return w, b


def make_model(path: Path, input_name: str, n_features: int, classes: list[str],
               rows: dict[int, dict[int, float]], bias: list[float]) -> None:
    w, b = _weights(n_features, rows, bias)
    assert w.shape == (n_features, len(classes))
    initializers = [
        numpy_helper.from_array(w, name="W"),
        numpy_helper.from_array(b, name="B"),
    ]
    gemm = helper.make_node("Gemm", inputs=[input_name, "W", "B"], outputs=["logits"], alpha=1.0, beta=1.0, transB=0)
    softmax = helper.make_node("Softmax", inputs=["logits"], outputs=["probabilities"], axis=1)
    graph = helper.make_graph(
        [gemm, softmax],
        path.stem,
        [helper.make_tensor_value_info(input_name, TensorProto.FLOAT, [1, n_features])],
        [helper.make_tensor_value_info("probabilities", TensorProto.FLOAT, [1, len(classes)])],
        initializer=initializers,
    )
    model = helper.make_model(
        graph,
        producer_name="rw-commander-focus-models",
        opset_imports=[helper.make_opsetid("", 13)],
    )
    model.ir_version = 8
    model.doc_string = f"RW Commander focus advisor: {len(classes)} classes {classes}"
    onnx.checker.check_model(model)
    onnx.save(model, str(path))
    print(f"wrote {path} ({path.stat().st_size} bytes) input=[1,{n_features}] output=[1,{len(classes)}] {classes}")


def main() -> None:
    MODELS_DIR.mkdir(parents=True, exist_ok=True)
    ASSETS_DIR.mkdir(parents=True, exist_ok=True)

    # ---------------- Team Strategy (Layer 2, 64 features, 5 directives) ----------------
    team_rows = {
        0: {  # Coordinate_Push
            S_ARMY_RATIO: 2.5,
            S_OWN_POWER: 2.0,
            S_TARGET_KNOWN: 1.2,
            S_TARGET_VALUE: 1.0,
            S_STALEMATE_PRESSURE: 1.2,
            S_ENEMY_SUPERWEAPON_THREAT: 1.0,
            S_INTENT_VISIBLE: 1.0,
            S_ENEMY_VISIBLE: 0.6,
            S_THREAT_NEAR_BASE: -2.0,
        },
        1: {  # Team_Defend
            S_THREAT_NEAR_BASE: 4.0,
            S_NEAREST_ENEMY: 2.5,
            S_INTENT_ATTACK: 2.0,
            S_ENEMIES: 1.2,
            S_ZONE_HAZARD_AT_BASE: 1.0,
            S_ARMY_NEAR_BASE: 0.8,
            S_ARMY_RATIO: -0.4,
        },
        2: {  # Tech_Race
            S_FACTORIES: 3.0,
            S_CREDITS: 1.8,
            S_OWN_BUILDINGS: 1.0,
            S_TIME_MID: 1.2,
            S_BUILDER_POWER: 0.8,
            S_THREAT_NEAR_BASE: -1.5,
        },
        3: {  # Map_Control
            S_TIME_EARLY: 2.4,
            S_BELIEF_UNCERTAINTY: 1.6,
            S_MAP_CHOKES: 1.4,
            S_MAP_RESOURCES: 1.0,
            S_SCOUT: 0.8,
            S_ENEMY_VISIBLE: -1.4,
            S_ENEMIES: -0.8,
        },
        4: {  # Economic_Boom
            S_CREDITS: 2.6,
            S_INCOME: 2.0,
            S_AFFORDABLE: 1.4,
            S_OWN_HARVESTERS: 1.2,
            S_MAP_RESOURCES: 1.2,
            S_THREAT_NEAR_BASE: -1.8,
            S_TIME_LATE: -1.0,
        },
    }
    team_bias = [0.20, 0.10, 0.05, 0.10, 0.15]

    # ---------------- Individual AI (Layer 1, 69 features, 7 focuses) ----------------
    # Team one-hot lives at indices 64..68 in TeamDirective order:
    # 64 Coordinate_Push, 65 Team_Defend, 66 Tech_Race, 67 Map_Control, 68 Economic_Boom
    ind_rows = {
        0: {  # Expand_Economy
            S_CREDITS: 2.6,
            S_INCOME: 2.0,
            S_MAP_RESOURCES: 1.6,
            S_OWN_BUILDERS: 1.4,
            S_AFFORDABLE: 1.0,
            S_OWN_HARVESTERS: 0.8,
            68: 1.5,
            S_ENEMIES: -1.2,
            S_THREAT_NEAR_BASE: -1.0,
        },
        1: {  # Defend_Choke
            S_THREAT_NEAR_BASE: 4.0,
            S_NEAREST_ENEMY: 2.4,
            S_INTENT_ATTACK: 1.8,
            S_ENEMIES: 1.0,
            S_ZONE_HAZARD_AT_BASE: 0.8,
            S_TARGET_BUILDING: 0.4,
            65: 1.6,
            S_ARMY_RATIO: -0.3,
        },
        2: {  # Flank_Harass
            S_ENEMY_POWER: 2.2,
            S_MOBILITY: 1.6,
            S_STALEMATE_PRESSURE: 1.5,
            S_ENEMY_SUPERWEAPON_THREAT: 1.4,
            S_INTENT_HARASS: 1.8,
            S_INTENT_VISIBLE: 0.8,
            S_ENEMIES: 0.6,
            S_THREAT_NEAR_BASE: -1.6,
        },
        3: {  # Retreat_And_Regroup
            S_THREAT_NEAR_BASE: 2.0,
            S_ZONE_HAZARD_AT_BASE: 2.2,
            S_ENEMY_SUPERWEAPON_THREAT: 1.8,
            S_INTENT_RETREAT: 2.0,
            S_ENEMY_POWER: 1.2,
            S_ARMY_NEAR_BASE: 0.8,
            S_OWN_POWER: -0.8,
            S_STALEMATE_PRESSURE: -1.0,
        },
        4: {  # Send_Scout
            S_TIME_EARLY: 2.6,
            S_BELIEF_UNCERTAINTY: 2.0,
            S_MAP_CHOKES: 1.4,
            S_SCOUT: 1.2,
            S_MOBILITY: 0.8,
            67: 1.5,
            S_ENEMY_VISIBLE: -2.0,
            S_THREAT_NEAR_BASE: -1.2,
        },
        5: {  # Tech_Up
            S_FACTORIES: 2.6,
            S_CREDITS: 1.8,
            S_TIME_MID: 1.4,
            S_OWN_BUILDINGS: 0.8,
            S_BUILDER_POWER: 0.6,
            66: 1.5,
            S_THREAT_NEAR_BASE: -1.5,
        },
        6: {  # Push_Objective
            S_ARMY_RATIO: 2.4,
            S_OWN_POWER: 2.0,
            S_TARGET_KNOWN: 1.4,
            S_TARGET_VALUE: 1.2,
            S_STALEMATE_PRESSURE: 1.3,
            S_COMBAT_GROUND: 0.6,
            64: 1.5,
            S_THREAT_NEAR_BASE: -2.0,
        },
    }
    ind_bias = [0.10, 0.10, 0.08, 0.02, 0.08, 0.05, 0.18]

    make_model(MODELS_DIR / "team_strategy.onnx", "features", 64, TEAM_CLASSES, team_rows, team_bias)
    make_model(MODELS_DIR / "individual_tactic.onnx", "features", 69, INDIVIDUAL_CLASSES, ind_rows, ind_bias)
    for name in ("team_strategy.onnx", "individual_tactic.onnx"):
        (ASSETS_DIR / name).write_bytes((MODELS_DIR / name).read_bytes())
    print(f"mirrored models to {ASSETS_DIR}")


if __name__ == "__main__":
    main()
