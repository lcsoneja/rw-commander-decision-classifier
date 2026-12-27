# Local Decision-Classifiers for Real-Time Strategy Games
## Jev-style local AI in Mindustry and Rusted Warfare — analysis and plan

**Date:** 2026-12-26
**Question:** Can local “decision classifier” models (NLI zero-shot, rerankers,
fine-tuned encoder heads, small local LLMs) replace cloud Jev as the
System-1 decision layer in a game-playing agent — for Mindustry and for
Rusted Warfare?
**Short answer:** Mindustry — **yes, feasible now**. Rusted Warfare —
**technically possible only as an external single-player research agent**,
not as a drop-in mod.

---

## 1. Definitions and ground rules

| Term | Meaning in this document |
|---|---|
| Jev (System 1) | TypeSafe cloud model: answers typed `choice` / `noul` / `score` questions with probabilities, ~70–500 ms/call, $0.042 per 1M input tokens |
| Decision classifier | A local model that maps (state, question) → probability/choice/score, without generating free text |
| NLI zero-shot | Encoder fine-tuned on entailment (e.g. DeBERTa-v3-mnli): “does statement follow from state?” → probability |
| Reranker | Cross-encoder / LLM-scorer that rates relevance of an option text against the state |
| Fine-tuned head | Small encoder + classifier head trained on labeled examples from the game itself |
| Local LLM | Generative model (e.g. Qwen2.5-3B Q4) forced to emit JSON answers |
| Bridge | The `jev-bridge` Java mod in Mindustry exposing `/state` and `/command` over localhost |
| Done when | Tables below cover: model×game fit, latency budget, integration path, risks, phased plan with go/no-go gates |

### Verified facts this analysis rests on

- `jev-mindustry` (alektebel/jev-mindustry) exists: Java bridge mod + Python
  brain; Jev is called per decision as System 1, an LLM as System 2 planner.
  Experimental (0 stars, v0.1 demo, 18 mock-based tests).
- Jev is cloud-only in that repo (`POST https://api.typesafe.ai/v1/systemone`,
  model `jev-latest`, key in `JEV_API`); a `MockJeVClient` exists for offline tests.
- Local benchmark on this laptop (i7-12650H, RTX 3050 Ti 4 GB, Ollama):
  Qwen2.5-3B Q4 = 14/15, Qwen3-4B Q2_K = 13/15 on 15 easy Jev-style prompts,
  both ~2.3 s/call steady-state — roughly 5–30× slower than cloud Jev.
- Rusted Warfare `.rwmod` mods are data files (units/weapons/targeting rules);
  they cannot run external AI code. LD `rusted-warfare-llm-pilot` and
  `RWX-Agent` are external Java-agent research projects, single-player only.
- Mindustry mods can run real Java/JS code, and a server-side bridge mod is
  exactly the pattern `jev-mindustry` already uses.

---

## 2. Verdict per game

| Game | Local decision-classifier agent feasible? | Integration path | Multiplayer? | Main blocker |
|---|---|---|---|---|
| **Mindustry** | **Yes** | Reuse `jev-bridge` mod; swap cloud Jev client for a local classifier client in Python | No (server mod + external brain = single-player/research only) | Calibrating classifier probabilities; 512-token context of NLI models |
| **Rusted Warfare** | **Only as research** | External Java agent (LLM-Pilot-style bytecode/agent injection), no mod API | **No** — lockstep determinism + fairness; external AI in public games = cheating/desync risk | No supported hook; realtime cadence; maintenance across game updates |

**My judgement:** build for Mindustry first. It is the only one of the two
where the architecture (bridge mod + external brain + typed decisions)
already exists and local classifiers slot in cleanly. Rusted Warfare should
be a later, clearly-labeled experiment, if at all.

---

## 3. Model × game suitability

Scoring: 5 = excellent fit, 1 = poor. Latency figures are expectations for
short inputs on this laptop class, except the two LLMs which were measured.

| Model (local) | Size | Mindustry fit | Rusted Warfare fit | Latency/call | Best Jev primitive | Key weakness |
|---|---:|---:|---:|---|---|---|
| DeBERTa-v3-base-mnli ONNX int8 (NLI) | 244 MB | **5** | 3 | ~10–100 ms (est.) | `noul`, `choice` | 512-token context; probs uncalibrated |
| multilingual-MiniLMv2-L6-mnli-xnli | 428 MB | 4 | 3 | ~10–50 ms (est.) | `noul`, `choice` | Weaker accuracy (~71% XNLI) |
| DeBERTa-v3-large-zeroshot ONNX int8 | ~539 MB | 4 | 3 | ~50–200 ms (est.) | `noul`, `choice` | Slower; still 512-token cap |
| Qwen3-Reranker-0.6B | ~1.2 GB fp16 | 4 | 3 | ~100–500 ms (est.) | `choice` (score each option) | Relevance ≠ quality; needs transformers/torch runtime |
| Fine-tuned encoder head (DeBERTa/ModernBERT + head, SetFit-style) | 0.2–0.9 GB | **5** (after training) | 4 (after training) | ~10–100 ms | All three, incl. calibrated `score` | Needs labeled game decisions to train |
| Qwen2.5-3B Q4_K_M (local LLM, measured) | 1.93 GB | 3 | 2 | ~2.3 s (measured) | All three, JSON-forced | Too slow for per-tick; planner-grade only |
| Qwen3-4B Q2_K (local LLM, measured) | 1.67 GB | 3 | 2 | ~2.3 s (measured) | All three, JSON-forced | Same; thinking mode must be off |
| XGBoost / random forest on numeric state | <1 MB | 4 | 4 | <1 ms | `choice`/`noul` on numeric features | Blind to free text; needs feature engineering + training data |

---

## 4. Mapping Jev question types to local mechanisms

| Jev primitive | Cloud Jev | NLI zero-shot | Reranker | Fine-tuned head | Local LLM (JSON) | Tree model |
|---|---|---|---|---|---|---|
| `choice` (pick A/B/C) | Direct, calibrated probs | One hypothesis per option, take max entailment | Score each option, take max | Multiclass head | JSON answer field | Multiclass on features |
| `noul` (yes/no prob) | Direct, calibrated | Entailment probability | Yes-token logit (Qwen reranker) | Binary head | JSON probability (self-reported, poorly calibrated) | Binary classifier prob |
| `score` (0-10) | Direct rating | Weak (binarize per threshold) | Weak (relevance, not quality) | Regression head OK | JSON number (coarse) | Regressor OK |
| Handles arbitrary new questions | Yes | Mostly (rephrase as entailment) | Partly (rephrase as relevance) | No (trained per question) | Yes | No |
| Needs training data | No | No | No | **Yes** | No | **Yes** |
| Context limit | Large | **512 tokens** | Varies (Qwen3: 32k) | 512 tokens | Large | n/a (features) |

Reading: NLI covers `noul`/`choice` immediately with zero training;
`score` is the weak spot for every off-the-shelf option — only a trained
head/regressor or an LLM does it naturally.

---

## 5. Latency budgets per game

| Decision type | Mindustry cadence | RW cadence | Cloud Jev | NLI/reranker/head | Local LLM (measured ~2.3 s) |
|---|---|---|---|---|---|
| Per-tick micro-control (unit movement) | Bridge polls 10 Hz, but decisions are event-driven | Continuous, hundreds of units | 70-500 ms, marginal even for Jev | Feasible if batched/selective | Impossible |
| Build/placement decisions | Seconds apart | Seconds apart (economy) | OK | OK | Slow but usable |
| Strategic replanning | On failure / every ~30-120 s | Every ~10-60 s | OK | OK (as gate) | OK (System 2 role) |
| Idle/safe periods | No decision needed | Early game only | - | - | Skip calls |

Conclusion: local classifiers fit Mindustry's event-driven cadence well.
In RW, only the economy/strategy layer (~every 10 s) is reachable; unit-level
tactics would need the game's built-in AI plus a classifier as an advisor.

---

## 6. Integration architecture

### 6.1 Mindustry (recommended)

- Reuse the `jev-bridge` Java mod: `GET /state`, `/catalog`; `POST /command` (hard-validated server-side).
- New Python `LocalJevClient` implements the same `ask(state, questions)` contract as the existing cloud `JeVClient`, so `executor.py` gating logic is reused; thresholds must be re-tuned (NLI probs are not Jev-calibrated).
- State compressor: render bridge state to <512 tokens for NLI (e.g. "copper at (12,10) free; wall at (15,15); enemy north; power stable").
- Deterministic rule guards stay in code (affordability, occupancy) — commands are already validated by the bridge.
- Planner role: local Qwen2.5-3B Q4 (already tested) or occasional cloud LLM.

### 6.2 Rusted Warfare (research only)

| Aspect | Reality |
|---|---|
| Mod API for external AI | None; `.rwmod` = data only |
| Existing agent experiments | `rusted-warfare-llm-pilot` (Java agent + Python), `RWX-Agent`; research-grade, fragile |
| Multiplayer | Lockstep: non-deterministic external decisions desync; using one vs humans = cheating |
| Feasible scope | Single-player vs built-in AI; classifier advises economy/strategy every ~10 s; built-in AI + scripted mods handle units |
| Maintenance | Breaks on game updates; bytecode/agent injection is brittle |

---

## 7. Risks and honest limits

| Risk | Severity | Mitigation |
|---|---|---|
| Classifier accuracy on real game states unknown (bench was 15 easy, hand-written prompts) | High | Phase 1 eval on 50-100 logged real decisions before trusting gates |
| Uncalibrated probabilities → wrong auto-execute/escalate thresholds | High | Build calibration set; tune thresholds; rule-based vetoes for destructive/irreversible actions |
| 512-token NLI context vs rich game state | Medium | State-compressor templates; candidate pre-filtering with rules before classifier call |
| Runtime deps | Medium | Prefer ONNX Runtime (small, pip) over PyTorch for Qwen3-Reranker; verify on this Windows laptop (Smart App Control blocks some unsigned binaries) |
| `jev-mindustry` itself is experimental (v0.1, mock-tested) | Medium | Treat bridge as reference; re-verify against current Mindustry build before building on it |
| RW agent fragility / fairness | High for RW | Single-player only, clearly labeled; no public multiplayer |
| Local LLM latency (2.3 s) and thinking-mode trap | Medium | `think:false` mandatory for Qwen3; LLMs only in planner role |

---

## 8. Phased plan (Mindustry first)

| Phase | Work | Est. effort* | Go / no-go gate |
|---|---|---|---|
| **0. Benchmark harness** | Extend `bench_jev.py` (already used for the two LLMs) with NLI/reranker adapters; same 15 prompts + 35 new harder ones | 0.5-1 day | Harness runs all adapters offline; shape/parse failures = 0 |
| **1. Local System 1 swap** | Implement `LocalJevClient` (DeBERTa-v3-base MNLI ONNX int8, 244 MB) behind the existing `ask()` contract; state compressor; tuned thresholds; decision logging | 1-3 days | at least 80% on the 50-prompt bench; at most ~300 ms p95 local latency; fallback rules catch all invalid builds |
| **2. Real-game trial** | Build `jev-bridge` jar (JDK 17+), run copper-extractor scenario end-to-end with classifier System 1 + local 3B (or cloud) planner; log every decision | 1-2 days | Scenario completes; failure modes logged and diagnosable; no invalid commands emitted |
| **3. Calibration and training data** | Collect labels from Phase-2 logs; fit thresholds / train a small head (SetFit-style) for the recurring questions (`score` included) | 2-4 days | Calibrated accuracy beats zero-shot NLI by a clear margin on held-out states, else keep zero-shot |
| **4. Rusted Warfare spike (optional)** | Evaluate `rusted-warfare-llm-pilot` architecture; prototype classifier-as-advisor for economy decisions in single-player only | 3-7+ days, uncertain | Only proceed if a maintained, legal single-player hook exists; otherwise stop and document |

\* Estimates are planning ranges for one developer working part-time, not commitments.

### Decision matrix: which model to start with

| Criterion (weight) | DeBERTa NLI ONNX | Qwen3-Reranker-0.6B | Fine-tuned head | Local LLM 3B Q4 |
|---|---|---|---|---|
| Zero training needed (high) | Yes | Yes | No | Yes |
| Latency (high) | Excellent | Good | Excellent | Poor (2.3 s measured) |
| `noul`/`choice` quality (high) | Good | Good (choice) | Excellent after training | Good (14/15 bench) |
| `score` support (medium) | No | No | Yes | Yes |
| Runtime footprint (medium) | Small (ONNX Runtime) | Large (PyTorch) | Small | Ollama (already installed) |
| Total download (low) | 244 MB | ~1.2 GB + torch | 244 MB + training set | 1.9 GB (already on disk) |

**Start:** DeBERTa-v3-base MNLI ONNX (Phases 0-2); trained head in Phase 3
if decision volume justifies it. Keep the local 3B LLM as planner.

---

## 9. Bottom line

- **Mindustry:** local decision classifiers are a genuine replacement for
  cloud Jev at the System-1 layer, with the bridge architecture already
  demonstrated by `jev-mindustry`. Main work is calibration + state
  compression, not new infrastructure.
- **Rusted Warfare:** no legitimate drop-in path. External-agent research
  only, single-player, high fragility: do it last, if at all.
- **Best first build:** DeBERTa-NLI System 1 (244 MB, est. 10-100 ms) +
  local Qwen2.5-3B Q4 planner: fully offline, ~2.2 GB total, reusing the
  bench harness and bridge code that already exist.

