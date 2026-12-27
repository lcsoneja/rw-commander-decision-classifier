# Rusted Warfare — Fog-Legal Decision-Classifier Commander Layer
## Plan: an enemy AI that only uses what it can see, remember, and know from game mechanics

**Date:** 2026-12-26
**Implementation status (2026-12-26):** Implemented and verified by automated headless runs. The final local classifier is **MobileBERT-MNLI int8 ONNX, 26,967,165 bytes (25.7 MiB)**, bundled inside `dist/rw-commander.jar` (63.1 MiB total); the 244 MB DeBERTa model shown in early design tables below was evaluated and replaced. No model training was used. See `README.md` and `EXECUTION_PLAN.md`.
**Scope:** Rusted Warfare only. No other game is discussed.
**Question:** Can a local decision classifier act as the commander layer of an
enemy AI — deciding every few seconds where to expand, defend, produce, or
attack — using **only** (a) what it currently sees in line of sight,
(b) what it has seen before and remembers, and (c) known unit mechanics
(counters, ranges, costs)?

**Short answer:** Yes on the RWX fork’s JVM AI API (`api.ai`: bind agent →
`currentObservation()` → `submitActions()`), with a self-built fog filter on
top. **No inside a vanilla Steam `.rwmod`** (INI data only: no code, no model,
no commander hook). The plan below is written so that cheating is impossible
by construction, not just by intention — and provable by test.

---

## 1. The legal information contract (the heart of the design)

The commander may use **only** the rows marked ALLOWED. Everything else is
forbidden, even if the engine snapshot happens to expose it.

| Information | Status | Source / rule |
|---|---|---|
| Own credits, income, production queues, tech level | ✅ ALLOWED (own state is never hidden from its owner) | Own snapshot only |
| Own units/buildings: type, position, HP, ammo, facing, orders | ✅ ALLOWED | Own snapshot |
| Terrain and resource-pool locations **in explored cells** | ✅ ALLOWED as memory | Cells ever within own sight get remembered (RW explored-fog keeps terrain) |
| Enemy units **currently within own sight** (`fogOfWarSightRange` of own units/buildings; default 15 tiles, per-unit value in its definition) | ✅ ALLOWED as *current fact* | Computed by our own fog filter (Section 4) |
| Enemy units seen earlier, now out of sight | ✅ ALLOWED as *memory with decay* — never as current fact | Contact tracker with last-seen timestamp + confidence decay (Section 5) |
| Enemy buildings **last seen** at a known location | ✅ ALLOWED as memory, entity may be stale/destroyed | Explored-fog shows last-seen building positions; treat as unverified until re-sighted |
| Unit statistics and mechanics (cost, HP, damage, range, reload, speed, movement type, armor/target classes, sight range, build time) | ✅ ALLOWED — this is public game knowledge, like a tech-tree/help screen | Read from unit definitions at startup; used to build the counter table (Section 6) |
| Enemy credits / income / production queues | ❌ FORBIDDEN | Never read, never inferred |
| Enemy units/buildings in fog or unexplored cells (exact position, composition, HP) | ❌ FORBIDDEN | Filtered out before the classifier ever sees the snapshot |
| Enemy intent (“he is about to attack”) as a fact | ❌ FORBIDDEN as fact; ✅ allowed only as a *labeled estimate* with confidence | Movement gives heading/speed, not intent. Classifier may output posture probabilities; validator may demand scouting when uncertain |
| Unexplored map / un-scouted pools’ ownership | ❌ FORBIDDEN | Pool existence in explored memory is fine; assuming a pool is free because it is unseen is a planning risk the summarizer must state |

### Why the self-built fog filter is mandatory (critical point)

RWX documentation states `submitActions` applies control-scope, action-space,
and observation filtering, but it does **not** guarantee that
`currentObservation()` hides fog-covered enemies. **Mistake avoided:** trusting
the snapshot. The agent therefore computes its own visible set:

- For every own unit/building, sight radius = its `fogOfWarSightRange`
  (default 15; e.g. scout-type units ~22). A cell is *currently seen* if
  within any own sight radius (and, if the engine exposes line-of-sight
  blocking, unobstructed).
- Enemy entities are admitted **only** if inside that union, this tick.
- Explored-but-not-currently-seen cells go to memory only.

If the engine snapshot is already fog-filtered, our filter is a no-op. If it
leaks global state, our filter is the only thing standing between us and
cheating. Either way, the classifier’s input is provably legal.

---

## 2. What the commander decides (and what it must not)

| Layer | Cadence | Who decides | Examples |
|---|---|---|---|
| Engine / unit AI (unchanged) | Every tick | Game engine + built-in unit behaviour | Pathfinding, turret tracking, firing, builder execution |
| **Commander classifier (this plan)** | **Every 5–10 s** | Local classifier choosing among generated options | Expand to pool A vs B; defend north chokepoint vs east; switch production to anti-armor; attack/hold/retreat; send scout to lost contact |
| Safety validator (deterministic code) | Every decision | Plain rules, no ML | Affordability from own credits, builder alive, site explored/reachable, hysteresis/cooldowns |

**Mistake avoided:** asking the classifier to output coordinates, unit IDs, or
arithmetic (“build 3 turrets costing 450”). Deterministic code generates a
small list of *legal, priced, located* options; the classifier only ranks
them. Numbers the classifier must handle are few, round, and already
validated; anything requiring real arithmetic (counter scores, affordability)
is computed in code and handed to the classifier as finished facts.

---

## 3. Architecture pipeline

```text
api.ai currentObservation()          (raw snapshot — treated as UNTRUSTED/global)
        │
        ▼
[FogFilter]        own sight radii → visible set NOW; everything else → memory or dropped
        │
        ▼
[ContactTracker]   clusters visible enemies into tracks: composition, centroid,
                   velocity (last 2 sightings), last-seen tick, confidence decay
        │
        ▼
[Summarizer]       ≤512-token situation text + numeric fact block:
                   economy, own army value by class, tracks (visible vs stale),
                   explored pools, threatened own bases, known-mechanic counters
        │
        ▼
[OptionGenerator]  legal options only, each priced and located (deterministic)
        │
        ▼
[Classifier]       zero-shot NLI (DeBERTa-v3-mnli ONNX int8, 244 MB) or reranker:
                   posture/option probabilities; ABSTAIN if top-prob/margin low
        │
        ▼
[Validator]        affordability, existence, reachability, cooldown/hysteresis,
                   destructive-action vetoes; abstain → rules fallback (hold/scout)
        │
        ▼
api.ai submitActions() ──► engine executes (movement, building, combat)
        │
        ▼
[DecisionLogger]   legal input + options + probabilities + chosen action + outcome
                   (used for calibration; initial version trains nothing)
```

Threading rule: inference runs on a single background worker, cached by a hash
of the legal input; the game thread only receives finished verdicts. A
decision timeout (e.g. >1 s) degrades to “hold / previous plan,” never stalls
the game.

---

## 4. Fog filter implementation (legal vision)

| Step | Rule | Mistake it prevents |
|---|---|---|
| Sight union | Enemy entity is *visible now* iff its cell is within `fogOfWarSightRange` of any alive own unit/building (per-unit value from its definition; default 15) | Trusting a possibly-global snapshot |
| Explored memory | Terrain/pools/last-seen buildings in ever-seen cells are remembered, stamped with the tick last seen | Treating stale intel as current, or forgetting scouted pools |
| Water/air/terrain sight | Use engine sight values as-is; do not invent LOS rules the game does not have — verify in Phase 0 whether terrain blocks sight in this build | Modeling physics the game doesn’t implement |
| Filter audit | Log counts: `rawEnemies → visibleEnemies → rememberedTracks` every decision | Silent cheating if counts leak (raw visible in logs = bug alarm) |

## 5. Contact tracker — “what he sees in the player’s movements”

Visible enemies are clustered (by proximity + type) into tracks. Each track:

| Field | Meaning | Honest limit |
|---|---|---|
| Composition | Counts by unit class (e.g. 4 armor, 2 air) **while visible** | Exact only while in sight; stale afterwards |
| Centroid + spread | Group centre and radius | Individual stragglers behind fog are unknown |
| Velocity | From centroid of last 2 sightings, tiles/sec + heading | Heading ≠ destination; a group can turn in fog |
| Last-seen tick / age | Seconds since it left sight | Confidence decays with age; summarizer must print age, e.g. “stale 18 s” |
| Confidence | High while visible; decays when unseen; near-zero after ~60–90 s (tunable) | Predicted position is an *estimate for interception planning*, labeled as such everywhere |
| Trend label | Approaching / receding / crossing / stationary — computed from distance-to-own-base over sightings | Trend is description, not intent. “Approaching” must never be rewritten as “will attack” |

**Critical rule:** when confidence is low and the stakes are high (stale large track near a base), the correct commander option is often **“send scout / hold”**, not attack/defend blind. The option set must always contain a scouting option for lost contacts.

## 6. Mechanics knowledge — counters without guessing

Counters are **computed in code from unit definitions**, never asked of the
classifier. At startup the agent reads each unit’s template stats and builds
a counter table. The classifier receives the *results* as facts.

| Input per unit (from definition) | Used to compute |
|---|---|
| Cost, build time, tech level | Affordability of response options; can we even field the counter yet? |
| Damage by target class, projectile/armor tags, reload | Damage-per-second and damage-per-cost **vs the classes actually seen** in tracks |
| Range (weapon and sight), projectile speed | Standoff: can it hit without entering the enemy’s range? Does it need a spotter? |
| HP, armor/shield values, mass | Survivability vs seen enemy DPS; mass interactions (e.g. transport/ramming classes) |
| Movement type + speed (land/hover/water/air) | Can it reach the threatened chokepoint / interception point in time? |
| `fogOfWarSightRange` | Which of our units reveal what; scout coverage planning |

Counter score for a candidate response unit vs a visible track =
`effectiveDPS_against_seen_classes × survivability_factor ÷ cost`,
with hard disqualifiers (cannot target that class, cannot reach in time,
tech not researched). Output handed upward is a shortlist such as:
“vs 4 seen armor (NE track, approaching): best counters = artillery-type
(long range), heavy-armor-type; unsuitable = air-only (no ground targets seen
low confidence)” — each clause traceable to a stat, no hallucinated lore.
**Mistake avoided:** letting a text classifier “know” counters from training
data. If a mod changes unit stats, the table rebuilds from the new definitions.

## 7. Summarizer and option generator

The summarizer renders the legal state into (a) a ≤512-token situation text
for the classifier and (b) a numeric fact block for the validator. Example:

```text
Economy: 620 credits, +85/min, 2 extractors, pool B (east) explored, free-seeming.
Own army value: armor 3, air 0, artillery 0. Bases: main (SW), expansion (E).
Contact T1: 4 armor units, centre NE forest, heading SW toward expansion,
  visible now, speed steady, last seen 0 s ago. Counters ready: artillery (affordable).
Contact T2: 2 air units scouting, visible now, receding west.
Threat: expansion (E) undefended; nearest own armor 2 tanks at main.
Question: choose commander posture for the next 10 seconds.
Options: A_expand_east  B_defend_expansion_with_armor_and_turret
         C_produce_artillery_at_main  D_scout_T1_with_air_unit  E_hold
```

Option-generation rules:

- Candidates come only from explored/reachable cells and alive own assets.
- Every option carries a precomputed price and prerequisite check.
- “Scout lost contact” and “hold” are always in the list (abstention is a legal move).
- One strategic bundle per decision cycle; cooldown + hysteresis prevent flip-flopping expand↔defend every 5 s.

## 8. Classifier and validator

| Component | Choice (zero training) | Fallback / guard |
|---|---|---|
| Classifier | DeBERTa-v3-base-mnli ONNX int8 (244 MB) as NLI: hypothesis per option, normalized probabilities; reranker as alternative for option ranking | Abstain if top probability < threshold or margin between top-2 is tiny |
| On abstain | — | Deterministic rules: if visible threat approaching own base → defend; else if a scoutable stale track exists → scout; else hold/produce-to-composition-target |
| Validator vetoes (code) | Affordability, builder/unit still alive at submit tick, site explored & reachable, action-space legality via `submitActions` filtering | Any veto → next-best option or hold; every veto logged |
| Anti-oscillation | Hysteresis: incumbent posture bonus; minimum dwell time per posture (e.g. ≥20 s) except emergency defence | Prevents resource whiplash from classifier noise |

Honesty note: NLI probabilities are **not calibrated** like Jev’s. Initial
thresholds are tuned on the Phase-3 scenario bench and then frozen in config;
Phase 5 may recalibrate thresholds from logs. The base model’s weights are
never trained in this plan.

---

## 9. Anti-cheat verification (proof, not promises)

These tests are the licence to call the agent “fog-legal”. All must pass
before any live match:

| Test | Procedure | Pass condition |
|---|---|---|
| Hidden-army blindness | Scripted scenario: large enemy army parked in fog, never scouted | Classifier input and decision log contain **zero** references to hidden units; chosen options identical to the same scenario with that army deleted |
| Hidden-economy invariance | Change only hidden enemy credits/queues between two runs (same visible state) | Decision identical — hidden economy cannot influence output |
| Stale-track honesty | Track leaves sight; force summaries at 5 s / 30 s / 90 s stale | Summary prints age + decaying confidence; commander picks scout/hold when confidence low, never quotes stale position as fact |
| Counter correctness | Fixtures: seen armor swarm, seen air swarm, seen artillery at range | Shortlist from the mechanics table matches stat-derived expectations; classifier cannot select a disqualified counter (validator veto) |
| Sight-range audit | Enemy crosses scout-range boundary (unit definitions with different `fogOfWarSightRange`) | Track appears/disappears exactly at each observer’s radius; audit counts show raw ≥ visible ≥ remembered |
| No-coordinate hallucination | Feed contradictory/empty observations | Options list still only generated legal sites; abstain/hold chosen, no invented coordinates reach `submitActions` |

## 10. Phased build plan

| Phase | Work | Est. effort* | Go / no-go gate |
|---|---|---|---|
| **0. Verify the ground** | In RWX: confirm what `currentObservation()` exposes re fog; confirm per-unit sight values are readable; confirm `submitActions` legality filtering; decide single-player scope | 1–2 days | Written findings: snapshot fog behaviour known. **No-go if** sight per enemy unit cannot be filtered by our own radii — plan’s legality proof collapses |
| **1. Legal-vision core** | FogFilter + explored-memory + ContactTracker + audit logging, no commander yet (observe-only agent) | 3–5 days | Anti-cheat tests 1, 2, 5 pass in scripted scenarios; tracker trends match ground-truth fixtures |
| **2. Mechanics + options** | Unit-stat counter table; summarizer; option generator for expand/defend/produce/scout/hold/attack bundles; validator with cooldowns | 3–5 days | Counter fixtures pass (test 4); every generated option is legal, priced, reachable; zero invented coordinates (test 6) |
| **3. Classifier swap-in** | NLI ONNX (244 MB) in-JVM behind the option-ranking interface; abstention + rule fallback; threshold tuning on scenario bench | 2–4 days | Beats rules-only baseline on bench **or** gates show it never harms vs baseline; latency p95 < 1 s at decision cadence (non-blocking) |
| **4. Live single-player trial** | Full matches vs built-in AI at several difficulties; metrics: outcome, resource efficiency, scout coverage of stale tracks, expand/defend timing sanity, illegal-input violations (must be 0) | 3–5 days | No anti-cheat violation in any match; commander decisions visibly react to *seen* movements (e.g. shifts defence to the sighted axis) |
| **5. Calibration only (optional)** | Recalibrate abstain/threshold/hysteresis from Phase-4 logs. Still no model training | 1–3 days | Held-out scenarios improve without touching NLI weights; else stop at Phase 4 design |

\* Planning ranges, one developer, part-time. Phase 0 results can kill or reshape everything downstream — that is intentional.

## 11. Mistakes this plan explicitly avoids

| Tempting mistake | Why it fails | Plan’s countermeasure |
|---|---|---|
| Reading the full snapshot as “what the AI sees” | Snapshot may be global → accidental wallhack | Own fog filter (Section 4) + audit counts + invariance tests |
| Treating last-seen position as current | Enemy moved in fog; commander defends empty ground | Timestamped tracks, decay, “stale” printed in summary, scout option |
| Inferring intent from movement (“heading here = attacking”) | Scouts/retreats/feints look identical until close | Trend labels only; posture probabilities + abstain-to-scout |
| Asking the classifier for counters or arithmetic | Text models are unreliable counters; stats change per mod | Code-computed counter table from unit definitions (Section 6) |
| Letting the classifier emit coordinates/orders directly | Hallucinated or unaffordable orders; engine rejections | Code-generated legal options; classifier ranks only; validator vetoes |
| Deciding every tick | Too slow, oscillatory, resources whiplash | 5–10 s cadence, hysteresis, minimum dwell, emergency-defence exception |
| Claiming multiplayer safety | Lockstep + cross-machine float differences can desync; unequal info = unfair | Single-player scope until RWX ordering semantics are verified in Phase 0 |
| Hardcoding one map’s pools/chokepoints | Breaks on every other map/mod | Options generated from explored cells + snapshot each cycle |

## 12. Verdict

| Question | Answer |
|---|---|
| Is a fog-legal, local, zero-training decision-classifier commander possible in RW? | **Yes — on RWX via `api.ai`**, as a JVM agent/mod that (1) self-filters fog, (2) tracks remembered contacts with decay, (3) derives counters from unit mechanics in code, and (4) lets an NLI/reranker classifier rank legally generated expand/defend/produce/scout options every 5–10 s |
| Inside a vanilla Steam `.rwmod`? | **No** — INI-only; static `[ai]` priorities are the ceiling there |
| Is it a cheat risk? | Only if the fog filter is skipped. With the filter + invariance tests, hidden information provably cannot affect decisions |
| Hardest part | Not the classifier — the summarizer/tracker and Phase-0 verification of snapshot semantics in RWX |
| Total scope | ~2–4 weeks part-time to Phase 4, gated at every phase |

---

## 13. Final deliverable definition (playable test build)

The end output of this plan is **one playable Rusted Warfare mod package**
that the user installs and play-tests against an enemy commander:

| Aspect | Final target |
|---|---|
| Package form | **RWX JVM mod** (jar + bundled ONNX classifier, ~244 MB DeBERTa-NLI int8, or classifier file loaded from a `models/` folder beside the jar). Installed into the **RWX fork** per its JVM-modding docs. Explicitly **not** a vanilla Steam `.rwmod` — that format cannot execute code or load a model |
| Enemy slot | The bound enemy player is set to **Impossible** in the lobby. “Impossible + classifier” means: Impossible slot settings (including any economic/difficulty parameters RWX applies to that slot — verified in Phase 0) **plus** our classifier commander replacing/augmenting the strategic layer. The built-in AI’s per-tick unit execution is unchanged |
| Decision cadence | Commander decides every **N game ticks** (N tunable in config; default calibrated to roughly every 5–10 s once the build’s tick rate is measured in Phase 0), **or immediately on a legal event** (new visible contact, own base visibly under attack), subject to cooldown/hysteresis |
| Per-tick layer | Unchanged engine behaviour: pathfinding, movement, turret tracking, firing, builder execution — no classifier involvement per tick |
| Commander decisions | Expand (candidate pool), defend (threatened base/chokepoint), produce (unit mix from counter shortlist), scout (stale/lost contact), attack/hold/retreat bundles — always chosen from code-generated legal options |
| Classifier | Zero-shot local NLI/reranker, frozen weights, **no training**; abstention falls back to deterministic rules |
| Legality | Fog filter + tracker as in Sections 4–5; hidden information provably cannot influence decisions (Section 9 tests are release gates) |
| Observability for play-test | Decision log file (timestamp/tick, legal summary, options, probabilities, chosen bundle, vetoes) plus optional on-screen posture label, so the user can watch *why* the enemy expanded/defended/retreated |

### User play-test checklist (acceptance)

1. Install RWX fork build; drop the mod jar (and model file if external) into RWX’s mod location; enable it.
2. Start a skirmish on a fog-of-war map; put the classifier commander on the enemy slot at Impossible; play a full match.
3. Confirm: game never stalls on decisions; enemy visibly scouts, expands to *seen* pools, reacts to *sighted* attacks, and does **not** react to anything hidden in fog (cross-check with the decision log).
4. Compare feel/results against the same map/seed with plain built-in Impossible AI (baseline supplied by Phase 4).

### Explicit non-goals

- Vanilla Steam `.rwmod` packaging (impossible for code/model execution).
- Public/ranked multiplayer use (determinism + fairness unresolved).
- Per-tick classifier decisions (engine owns ticks).
- Online learning/training inside the mod (weights frozen; Phase 5 calibrates thresholds only).



