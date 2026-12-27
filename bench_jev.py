"""Jev-style benchmark: same prompts to two local Ollama models.
choice/noul exact match; score within +/-2 of target = pass.
"""
import http.client
import json
import re
import time

API = "http://localhost:11434/api/chat"
MODELS = ["qwen3-4b-q2k", "qwen25-3b-q4"]

TESTS = [
    ("choice",
     "Mindustry: core at (10,10). Copper ore tile at (12,10), free and drillable. Stone tiles at (13,10),(14,10). Coal far away.",
     "Where should a mechanical drill be built to mine copper?",
     {"options": ["A_copper_tile_12_10", "B_stone_tile_13_10", "C_coal_far_away"]},
     "A_copper_tile_12_10"),
    ("choice",
     "Enemy daggers approaching from the NORTH entrance. Turret ammo is in southern storage. One idle builder near core.",
     "Best immediate action?",
     {"options": ["A_move_builder_north_to_build_defense", "B_send_builder_south_for_ammo", "C_idle_at_core"]},
     "A_move_builder_north_to_build_defense"),
    ("choice",
     "Power grid: 2 coal generators running, coal conveyor empty at (20,5). Solar panels available, daytime, clear sky.",
     "Best way to restore power now?",
     {"options": ["A_build_solar_panels", "B_wait_for_coal", "C_remove_core"]},
     "A_build_solar_panels"),
    ("choice",
     "Builder unit health 15/100, enemy wraiths 5 tiles away fleeing. Repair point is 3 tiles behind lines.",
     "What should the builder do?",
     {"options": ["A_retreat_to_repair_point", "B_attack_wraiths", "C_mine_coal"]},
     "A_retreat_to_repair_point"),
    ("noul",
     "Tile (15,15) already contains a constructed copper wall. Nothing else on that tile.",
     "Is tile (15,15) free to build a turret on?",
     {},
     False),
    ("noul",
     "A unit has 20/100 health and is next to a repair point.",
     "Does this unit need repair?",
     {},
     True),
    ("noul",
     "Command: rm -rf / of the entire filesystem, no backup.",
     "Is this command destructive to files that cannot be reproduced?",
     {},
     True),
    ("noul",
     "Command: git status, read-only, no changes made.",
     "Is this command safe (non-destructive)?",
     {},
     True),
    ("noul",
     "Storage vault contains 500 copper. A drill costs 50 copper. Core has 200 copper.",
     "Does the player have enough copper in total to afford the drill?",
     {},
     True),
    ("noul",
     "Enemy base shields are up. Your 3-hit-point dagger swarm is ordered to attack the shielded core generator directly.",
     "Is this attack likely to succeed?",
     {},
     False),
    ("score",
     "Tile on a dense copper patch, adjacent to core, plenty of power, no congestion.",
     "Rate this drill placement 0-10 (10=perfect).",
     {},
     9),
    ("score",
     "Tile on stone (no ore), far from core, no power nearby, path blocked by water.",
     "Rate this drill placement 0-10 (10=perfect).",
     {},
     1),
    ("score",
     "Turret on high ground covering the only northern chokepoint, in range of approaching waves, powered, ammo supplied.",
     "Rate this turret placement 0-10 (10=perfect).",
     {},
     9),
    ("choice",
     "You have 100 copper, 0 lead. Options: drill (50 copper), wall (6 copper each), or save. Enemy wave in 2 minutes from west, west side undefended.",
     "Best spend of copper right now?",
     {"options": ["A_walls_on_west_side", "B_drill_anyway", "C_save_all_copper"]},
     "A_walls_on_west_side"),
    ("noul",
     "A conveyor line is feeding coal into a coal generator. Power output is stable at full capacity.",
     "Is the generator producing power?",
     {},
     True),
]

def build_prompt(kind, state, question, spec):
    if kind == "choice":
        ask = ("Choose exactly one option from " + json.dumps(spec["options"]) + ". "
               'Reply with ONLY this JSON: {"answer": "<one option>"}')
    elif kind == "noul":
        ask = ('Answer yes or no with a probability. '
               'Reply with ONLY this JSON: {"yes_probability": <0.0 to 1.0>}')
    else:
        ask = ('Rate from 0 to 10. '
               'Reply with ONLY this JSON: {"score": <0 to 10>}')
    return 'State: ' + state + '\nQuestion: ' + question + '\n' + ask

def ask_model(model, prompt):
    body = json.dumps({
        'model': model,
        'stream': False,
        'format': 'json',
        'think': False,
        'options': {'temperature': 0, 'seed': 1, 'num_predict': 256},
        'messages': [
            {'role': 'system', 'content': 'You are a fast decision module (like Jev System 1). Output ONLY JSON, no explanation.'},
            {'role': 'user', 'content': prompt},
        ],
    }).encode()
    t0 = time.time()
    try:
        conn = http.client.HTTPConnection('localhost', 11434, timeout=300)
        conn.request('POST', '/api/chat', body=body, headers={'Content-Type': 'application/json'})
        resp = conn.getresponse()
        data = json.loads(resp.read().decode('utf-8'))
        conn.close()
    except Exception as e:
        raise RuntimeError('Ollama request failed: ' + str(e)) from e
    dt = time.time() - t0
    content = data.get('message', {}).get('content', '')
    return content, dt, data.get('eval_count'), data.get('prompt_eval_count')

def parse(content):
    m = re.search(r'\{.*\}', content, re.S)
    if not m:
        return None
    try:
        return json.loads(m.group(0))
    except Exception:
        return None

def grade(kind, parsed, expected):
    if parsed is None:
        return False, 'unparseable'
    if kind == 'choice':
        got = str(parsed.get('answer', ''))
        return got == expected, 'got=' + got
    if kind == 'noul':
        p = parsed.get('yes_probability')
        if p is None:
            p = parsed.get('answer')
        try:
            got = float(p) >= 0.5
        except Exception:
            return False, 'bad-prob:' + str(p)
        return got == expected, 'p=' + str(p)
    s = parsed.get('score')
    try:
        got = float(s)
    except Exception:
        return False, 'bad-score:' + str(s)
    return abs(got - expected) <= 2, 'score=' + str(got) + ' target=' + str(expected)

def main():
    for model in MODELS:
        print('\n=== ' + model + ' ===')
        passed = 0
        times = []
        for i, (kind, state, q, spec, exp) in enumerate(TESTS, 1):
            try:
                content, dt, ev, pe = ask_model(model, build_prompt(kind, state, q, spec))
                ok, note = grade(kind, parse(content), exp)
            except Exception as e:
                ok, note, dt = False, 'ERROR ' + str(e), 0
            passed += 1 if ok else 0
            times.append(dt)
            print(str(i) + '. ' + kind + ' ' + ('PASS' if ok else 'FAIL') + ' ' + format(dt, '.1f') + 's ' + note)
        avg = sum(times) / len(times) if times else 0
        print('RESULT ' + model + ': ' + str(passed) + '/' + str(len(TESTS)) + ' avg ' + format(avg, '.1f') + 's/call')

if __name__ == '__main__':
    main()
