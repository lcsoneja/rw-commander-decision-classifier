# Rusted Warfare Fog-Legal Commander — Execution Plan (to playable mod)

**Companion to:** `RW_FogLegal_CommanderClassifier_Plan.md` (design rationale).
**Status (2026-12-26): IMPLEMENTED through Phase 7 and verified by automated headless runs; Phase 8 (your live play test) is next.** Final classifier: **MobileBERT-MNLI int8 ONNX, 26,967,165 bytes (25.7 MiB)**, bundled inside `dist/rw-commander.jar` (63.1 MiB total). The 244 MB DeBERTa model mentioned below was evaluated in Phase 0.7 and replaced by this smaller model. See `README.md` for install, measured results, and evidence.
**This document:** the build order, module by module, from zero to a playable
test jar. Scope is Rusted Warfare (RWX fork) only. No model training at any
phase; classifier weights stay frozen (threshold calibration only, Phase 8).

**End state (one sentence):** an RWX JVM mod jar + local classifier model that,
bound to an Impossible enemy slot, makes fog-legal strategic decisions every
N ticks (expand / defend / produce / scout / attack / hold) while the engine
executes per-tick movement and combat — then the user play-tests it.

**How to read effort estimates:** ranges for one developer, part-time.
Phases are sequential where marked “gate”; earlier phases de-risk later ones.

---

## Phase 0 — Verify the ground (nothing is built on assumptions)

Goal: replace every unknown marked “verify” in the design plan with a fact.

| # | Task | Output / evidence |
|---|---|---|
| 0.1 | Pin an RWX version; build/run it desktop; confirm JVM mod/agent loading path and manifest format from RWX docs (`api.ai`: `registerAgent`/`bindAgent`, `configurePlayer`, `currentObservation()`, `submitActions()`) | Notes file: exact registration call sequence + manifest spec |
| 0.2 | **Fog semantics test:** spawn own scout + hidden enemy army in fog; dump raw `currentObservation()`; check whether enemies outside own sight are present, absent, or marked stale | Written verdict: snapshot fog-filtered? (determines how hard our own filter must work — filter is built regardless) |
| 0.3 | Sight data: confirm per-unit `fogOfWarSightRange` readable from unit definitions at runtime (default 15); confirm explored-vs-visible cell states are exposed or derivable | Stat-source decision recorded |
| 0.4 | Tick rate: measure engine ticks/sec in a live skirmish; convert “5–10 s” to a tick interval `N` | `decisionIntervalTicks` default value |
| 0.5 | Bound-agent conflict test: bind a no-op agent to an AI player; observe whether built-in strategic AI still issues build/production orders for that slot | Verdict: commander owns strategy exclusively, or advisor-mode fallback design (Section 8) is required |
| 0.6 | Impossible slot semantics: what difficulty parameters (credits/income/multipliers) apply to a bound agent player; can they be read/set via API | “Impossible equivalence” definition for the mod config |
| 0.7 | ONNX Runtime for JVM: pick a version compatible with the RWX JDK; verify a hello-world inference of MobileBERT-MNLI int8 (26,967,165 bytes; DeBERTa-v3-base-mnli int8 244 MB was evaluated and rejected in favor of the smaller model) outside the game | Latency/memory measurement on this laptop (CPU threads capped so the game is never starved) |

**Gate 0 (go/no-go):** proceed only if 0.2 lets us legally filter sight,
0.5 has a clean ownership mode, and 0.7 inference fits in budget.
If 0.5 fails both exclusive and advisor modes → stop, document, redesign.

## Phase 1 — Legal-vision core (observe-only agent)

Files (proposed layout, language per RWX mod conventions confirmed in 0.1):

```text
mod/
  manifest        (per RWX docs, from 0.1)
  agent/CommanderAgent        binds slot, runs tick scheduler, owns pipeline
  vision/FogFilter            own sight radii → visible-now set
  vision/ExploredMemory       ever-seen cells, pools, last-seen buildings + stamps
  tracker/ContactTracker      clusters visible enemies → tracks (Section 5 of design)
  log/DecisionLogger          structured log lines (also used by later phases)
```

| Task | Detail |
|---|---|
| 1.1 Scheduler | Tick counter; commander cycle stub every `decisionIntervalTicks`; runs observe-only (logs, no orders) |
| 1.2 FogFilter | Visible-now computation exactly as design Section 4; audit counters logged every cycle (`raw → visible → remembered`) |
| 1.3 ExploredMemory | Cell memory with last-seen tick; static pools recorded when first explored |
| 1.4 ContactTracker | Track fields per design Section 5 (composition, centroid, velocity from last 2 sightings, age, decaying confidence, trend label) |
| 1.5 Observe-only soak | Run agent bound to enemy slot in a scripted match; collect logs; **no orders issued** |

**Gate 1:** anti-cheat tests “hidden-army blindness”, “hidden-economy
invariance”, “sight-range audit” (design Section 9) pass on logged fixtures;
tracker trends match ground truth in scripted scenarios.

## Phase 2 — Mechanics knowledge base (counters in code)

```text
  mechanics/UnitStatTable     stats parsed from unit definitions at startup
  mechanics/CounterMatrix     candidate scoring vs seen compositions
```

| Task | Detail |
|---|---|
| 2.1 Stat extraction | Per unit: cost, build time, tech, HP/shield/armor, damage by target class, reload, range, projectile speed, movement type/speed, sight. Fail-soft: missing stat → unit excluded from counters, logged |
| 2.2 Counter scoring | `score = effDPS_vs_seen_classes × survivability ÷ cost`; hard disqualifiers: cannot target seen classes, tech locked, cannot reach threatened site in time, needs spotter it lacks |
| 2.3 Shortlist output | For a track: top-N counter unit types + reasons (stat-derived, auditable) |

**Gate 2:** counter fixtures (seen armor / seen air / seen artillery-at-range)
produce the stat-correct shortlists; randomly changing a unit’s damage in a
test definition changes the shortlist accordingly (proves derivation, not hardcoding).

## Phase 3 — Summarizer + option generator

```text
  planning/Summarizer         legal state → ≤512-token text + numeric fact block
  planning/OptionGenerator    legal, priced decision bundles (catalog below)
```

Decision-bundle catalog (v1 — exact `submitActions` payloads confirmed in 0.1):

| Bundle | Generated when | Contains |
|---|---|---|
| `EXPAND_POOL` | Explored free/unknown pool exists, economy healthy, no visible threat to expansion | Pool site (explored cell), builder assignment, extractor + starter defence cost |
| `DEFEND_BASE` | Visible/stale track trending toward a base, or base visibly under attack | Chokepoint/base site, turret/wall bundle + army redirect target |
| `PRODUCE_MIX` | Always a candidate; weighted by counter shortlist vs seen tracks | Factory queue additions (unit types + counts capped by affordability) |
| `SCOUT_TRACK` | A track is stale with low confidence and material size | Fastest available scout-type unit → predicted area (labeled estimate) |
| `ATTACK_VISIBLE` | Visible enemy force weaker than own available force (code comparison) | Rally/move bundle vs visible group only — never vs fog positions |
| `RETREAT_EXPOSED` | Exposed expansion cannot be held vs visible force in time | Evacuate orders for builder/army at that base |
| `HOLD` | Always available (abstention/default) | No orders; previous plan continues |

Option schema (internal): `id, kind, summaryText, estCost, prerequisites,
sites[], submitPayloads[]`. **Rules:** every option priced from own resources;
sites only in explored/reachable cells; bundle size capped so one cycle never
commits more than a configurable % of the economy.

## Phase 4 — Validator + executor (strategic orders, engine executes ticks)

```text
  planning/Validator          affordability, existence, reachability, cooldowns
  planning/ActionExecutor     Option → submitActions() payloads (per 0.1 API)
  planning/FallbackRules      deterministic decisions used on abstain/timeout
```

| Task | Detail |
|---|---|
| 4.1 Validator vetoes | Builder/unit alive *at submit tick*; credits ≥ cost at submit tick; site explored + reachable; tech available; action-space legality (engine filtering is the last line, not the only line) |
| 4.2 Anti-oscillation | Incumbent-posture bonus; minimum dwell (config, ticks) per posture except emergency defence; per-bundle cooldowns |
| 4.3 Fallback rules | Visible threat trending to base → defend; stale material track + scout available → scout; else produce-to-shortlist or hold |
| 4.4 Executor | Translate chosen bundle into `submitActions` calls on the background worker thread; game thread only applies finished orders; one bundle per cycle |

**Gate 4:** fuzz the validator with dead builders, drained credits, fogged
sites — zero illegal orders reach `submitActions`; posture flip-flop rate in
soak logs ≈ 0 absent real events.

## Phase 5 — Classifier integration (frozen, zero-shot, abstaining)

```text
  classifier/OnnxNliClassifier   session lifecycle, text→entailment probs
  classifier/OptionScorer        hypothesis per option → normalized scores
  config/CommanderConfig         thresholds, tick interval, dwell, caps
```

| Task | Detail |
|---|---|
| 5.1 Session lifecycle | Model loaded once at agent bind; single background worker; CPU thread cap from 0.7; load failure → rules-only mode (mod still playable) |
| 5.2 Scoring method | Premise = summarizer text (≤512 tokens); hypothesis per option (e.g. “the commander should defend the east expansion”); entailment probability per option, renormalized across options. Alternative (reranker) only if bench (Phase 6) rejects NLI |
| 5.3 Abstention | If top score < `abstainMinProb` or top-2 margin < `abstainMinMargin` → FallbackRules decide; abstention always legal |
| 5.4 Caching/timeout | Cache by hash of legal input; >1 s (config) → hold/fallback, never block the game thread |
| 5.5 Numbers discipline | Classifier sees only code-computed facts (costs, adequacy flags like “counter affordable: yes”); it never computes prices or counters itself |

**Gate 5:** on the Phase-6 bench the classifier+fallback system is never
worse than FallbackRules alone, and abstains rather than forcing close calls.

## Phase 5B — Decision journal, history, and post-game performance report

Every commander decision leaves a durable, human-readable record — enough to
reconstruct *why* the enemy did anything.

### 5B.1 Journal format (append-only, one JSON object per line, flushed per decision)

```json
{
  "seq": 42, "tick": 183450, "wallTime": "2026-12-27T10:14:22.133",
  "map": "...", "matchId": "...", "decisionReason": "timer|event:new_contact|event:base_attack",
  "legalInput": {
    "economy": {"credits": 620, "incomePerMin": 85},
    "own": {"bases": [...], "armyByClass": {...}, "scouts": 1},
    "tracks": [{"id": "T1", "state": "visible|stale", "ageSec": 0,
                 "composition": {"armor": 4}, "trend": "approaching",
                 "confidence": 0.95, "seenTick": 183440}],
    "exploredPools": [...], "counters": {"artillery": {"affordable": true}},
    "summaryText": "<=512-token text fed to classifier",
    "auditCounts": {"rawEnemies": 11, "visibleEnemies": 4, "rememberedTracks": 2}
  },
  "options": [{"id": "defend_east", "cost": 450, "score": 0.72},
              {"id": "expand_east", "cost": 300, "score": 0.18},
              {"id": "hold", "cost": 0, "score": 0.10}],
  "classifier": {"mode": "onnx|rules|rules_fallback_error", "abstained": false,
                 "latencyMs": 180, "cacheHit": false},
  "chosen": "defend_east", "vetoes": [], "fallbackReason": null,
  "executed": {"ordersSubmitted": 3, "illegalRejected": 0}
}
```

| Requirement | How it is met |
|---|---|
| History of each decision | `seq` + `tick` + `matchId`; append-only file per match `logs/commander-<matchId>.jsonl`; a compact recent-decisions ring buffer in memory for quick inspection |
| Each decision checkable | `legalInput.summaryText` = exactly what the classifier saw; `options` = every legal option with scores; `chosen`; `vetoes`/`fallbackReason` = why it changed from the raw pick; `executed` = what was actually submitted |
| Verify fog-legality after the fact | `auditCounts` (raw ≥ visible ≥ remembered) + tracks with `state/ageSec/confidence`; any suspected leak is queryable by script over the journal |
| Log survives crashes | One line flushed per decision; partial last line is ignored by the reader; never buffers a whole match in memory |
| Private/safe content | Only game-derived data; file path configurable (`CommanderConfig.logDir`); no secrets |

### 5B.2 Post-game performance report (auto-generated at match end, plus on demand)

At match end (and via a periodic checkpoint every N decisions in case the game
is closed abruptly) the mod writes `logs/report-<matchId>.txt` and prints the
same to console:

| Metric | Meaning |
|---|---|
| Decisions total / per minute; mode share (onnx vs rules vs fallback-error); abstention rate | Was the classifier actually used, and how often did it dodge? |
| Latency: count, mean, p50, p95, max (ms per decision) | Never-stall evidence |
| Veto counts by reason (unaffordable, builder dead, site unreachable, cooldown) | Where code overruled the pick |
| Chosen bundle distribution (expand/defend/produce/scout/attack/hold) and posture changes per minute | Did it flip-flop? Did it actually expand/defend? |
| Fog audit: max raw→visible drop, number of decisions with stale tracks, lowest confidence acted upon | Legality evidence for the user |
| Match outcome line: enemy resources/income/army value at end, bases built/lost, units produced/lost | Simple ground truth for “did it perform?” |
| Errors: count of fallback-triggering errors with last message | Health check |

The report is written even if the match is quit early (periodic checkpoint),
and the next match simply starts a new `matchId`. The Commander **never stops
playing** because of a report error — report generation is wrapped so a
reporting failure cannot propagate.

**Gate 5B:** a full scripted match produces a parseable journal with one line
per decision, and a report whose computed metrics match the journal when
recounted by an external script.

## Failure modes & continuity (the commander always keeps playing)

Every failure has a defined degradation — never a crash, never a game stall,
never an illegal order. Ordered from least to most severe:

| Failure | Detection | Behaviour | Recover |
|---|---|---|---|
| Model file missing/corrupt at load | Load exception | Log `model_unavailable`; **rules-only mode**; game plays on | Restart with model present |
| Inference timeout (>1 s config) | Worker deadline | Use cached prior decision if input hash matches, else rules fallback; log `timeout` | Next cycle retries normally |
| Inference exception / ONNX crash | Catch around worker call | Rules fallback for that cycle; increment error counter; after 3 consecutive failures → rules-only until next match (log it) | Auto-retry next cycle |
| Low confidence / close top-2 | Abstention rule | Deterministic FallbackRules (defend if visible threat, scout if stale track, else produce/hold) | Normal |
| Classifier output malformed | Schema check | Same as abstention | Normal |
| Legal option list empty | Generator check | `HOLD` (always legal); log | Normal next cycle |
| Chosen option becomes invalid before submit | Validator at submit tick | Re-validate → next-best option → else `HOLD`; every veto logged | Normal |
| `submitActions` rejects / throws | API return / exception | Log rejection; try next-best option once; else `HOLD` | Normal |
| Tracker/memory corruption | Defensive checks (NaN ages, negative counts) | Reset that track; log; continue | Normal |
| Log write fails (disk/permission) | IOException | Keep playing; retry next decision; surface one console warning per match | User fixes path |
| Game thread never waits on inference | Design: worker + cache + timeout | Decisions are asynchronous; worst case the old plan continues | — |
| Watchdog: decision worker dead >3 cycles | Health check on scheduler | Log; restart worker; if repeated → rules-only mode | Restart match |

**Rule of thumb:** the judge (classifier) is optional; the safety code (fog
filter, validator, fallback rules) is always on. If anything in the ML path
fails, the enemy still plays as a normal rules-based commander.

## Phase 6 — Verification suite (built alongside, run as release gate)

| Test | Procedure | Pass condition |
|---|---|---|
| Hidden-army blindness | Army parked in fog, never scouted vs same scenario with army deleted | Identical commander inputs and decisions |
| Hidden-economy invariance | Mutate only hidden enemy credits/queues | Decision identical |
| Stale honesty | Track exits sight; summaries at 5 s / 30 s / 90 s stale | Age + decaying confidence printed; low-confidence + high-stakes → scout/hold |
| Counter correctness | Fixtures per Gate 2 | Shortlists match stat-derived expectations; disqualified counters vetoed |
| Sight audit | Enemy crosses scout-range boundary | Visibility flips exactly at each observer’s radius; audit counts sane |
| No hallucination | Empty/contradictory observations | Only generated legal sites; abstain/hold; nothing invented submitted |
| Perf soak | Full match vs built-in AI, several difficulties | No frame stalls attributable to inference; p95 decision latency < 1 s; zero illegal-input violations in logs |
| Baseline comparison | Same map/settings: plain Impossible AI vs classifier commander | Classifier commander ≥ baseline on recorded metrics (outcome, losses traded, expansion timing) or differences documented honestly |
| Continuity: model removed mid-project | Delete/rename the model file before launch | Match completes rules-only; journal records rules-only mode; no console errors from the mod |
| Continuity: forced inference failure | Test hook that throws / times out | Rules fallback used; game not stalled; journal records fallback reason; after 3 consecutive failures switches to rules-only |
| Journal integrity | Parse every line of a full-match journal | One valid JSON object per decision; `seq` contiguous; report metrics reproduce from journal |

## Phase 7 — Packaging (the playable jar)

```text
  RW_Commander_DecisionClassifier/          (project folder)
    RW_FogLegal_CommanderClassifier_Plan.md (design)
    EXECUTION_PLAN.md                       (this file)
    mod-src/                                (Phase 1–5 sources)
    build/ ...                              (build scripts per 0.1)
    dist/
      rw-commander.jar                      final mod
      assets/models/mobilebert_mnli_int8.onnx (25.7 MiB, bundled in the jar)
      logs/                                   created at runtime: commander-<matchId>.jsonl,
                                              report-<matchId>.txt
    dist/install.txt                        copy-to-RWX instructions + where to find logs

| Task | Detail |
|---|---|
| 7.1 Build | Reproducible build script → jar; model file placed per Phase-0 packaging verdict (bundled vs external `models/` path in config) |
| 7.2 Config | `CommanderConfig` defaults shipped sensible: tick interval from 0.4, abstain thresholds from Phase 6, dwell/cooldowns, log path |
| 7.3 Clean-machine dry run | Fresh RWX install in a test folder: jar loads, agent binds, model loads, rules fallback works with model file renamed away, full match completes |

**Gate 7:** dry run passes with zero console errors attributable to the mod.

## Phase 8 — Play-test handoff (user runs it) + calibration loop

| # | Step | Who |
|---|---|---|
| 8.1 | Install per `dist/install.txt`; skirmish: fog map, enemy slot = Impossible with commander enabled | User |
| 8.2 | Play ≥3 matches (different maps if available); after each match the mod writes `logs/report-<matchId>.txt` + `logs/commander-<matchId>.jsonl`. Note anything that felt wrong (reacted to unseen info? ignored sighted attack? flip-flopping?) | User |
| 8.3 | Return logs + notes; failures classified: legality bug vs tracker bug vs threshold tuning vs classifier quality | Both |
| 8.4 | Calibration-only fix round: adjust `abstainMinProb/Margin`, dwell, bundle caps from logs; rebuild jar; retest. **Weights are never retrained** | Developer |
| 8.5 | v1.1 only if 8.4 shows classifier (not thresholds) is the bottleneck: evaluate reranker swap behind the same `OptionScorer` interface | Developer |

## Timeline (planning ranges, gates may stop the line)

| Phase | Effort | Cumulative |
|---|---|---|
| 0 Verify ground | 1–2 days | ← kill criteria live here |
| 1 Legal-vision core | 3–5 days | |
| 2 Mechanics/counters | 2–3 days | |
| 3 Summarizer + options | 3–4 days | |
| 4 Validator + executor | 2–3 days | |
| 5 Classifier integration | 2–4 days | |
| 6 Verification suite | runs throughout; +1–2 days formal gate | |
| 7 Packaging + dry run | 1–2 days | **≈ 3–4 weeks part-time to playable jar** |
| 8 Play-test + calibration | user-paced | |

## Risk register (top risks, with the phase that owns them)

| Risk | Owner phase | Mitigation / kill criterion |
|---|---|---|
| Snapshot semantics differ from docs | 0.2 | Self-built fog filter regardless; kill only if sight cannot be computed legally |
| Built-in AI fights the bound agent for the same slot | 0.5 | Exclusive mode preferred; advisor mode fallback; kill if neither is clean |
| Impossible params don’t apply to bound agents | 0.6 | Replicate params in mod config; document deltas honestly in `install.txt` |
| ONNX runtime conflicts with RWX JDK/native libs | 0.7 | Version pin + hello-world gate before any mod code depends on it |
| NLI quality too weak for commander choices | 5–6 | Abstain-to-rules floor; reranker swap (8.5) behind stable interface |
| Classifier latency stutters the game | 5.4 / 6 | Background worker, cache, thread cap, timeout→hold |
| Multiplayer desync/fairness | — | Out of scope for v1 (single-player play-test only), stated in `install.txt` |

## Definition of done (v1)

A clean RWX install loads the jar; the Impossible enemy commander completes
full fog-of-war matches deciding only from visible/remembered/mechanical
information (Section 9-style tests + log audit clean); the game never stalls
on inference and never stops playing on any classifier/logging failure
(rules-only fallback keeps it running); every decision is written to the
journal with the exact legal input, options, scores, vetoes and submitted
orders; each match produces an automatic performance report (mode share,
latency, vetoes, bundle mix, fog audit, outcome); and the user can read the
journal and explain every major enemy choice. Nothing is ever trained from
player games. Anything less is a Phase-8 calibration item, not a ship.

