# Extended benchmark stopped early

- Stopped on instruction at 2026-12-31 (see `progress.json` field `stoppedEarly.stoppedAt`).
- The six running worker rows and orchestrating Python runner were stopped; no new matches were started.
- Nothing was deleted: `progress.json`, `live.html`, `EXTENDED_BENCHMARK_RESULTS.json`, the run folders, the manifest, and the recorded `.replay` files remain in place.
- Remaining rows were **not** marked complete: 294 rows remain `pending`, and the 6 worker rows stopped mid-flight remain `running` (not counted as completed).
- Completed official results at stop: 468 of 768.
  - 0.1.0 jar (`d1e74d752e830e86a02b7ff5d0429dac9c22165c15aa1a6337dc7c60798e4920`): 0 wins / 4 losses / 380 undecided (0 decided).
  - current jar (`98fc934a9da01248f9e295a3c6ad63d9b5e01fcca1353ed451ae24ae5a592cb8`): 0 wins / 0 losses / 84 undecided (0 decided).
- The 4 recorded losses were all AVP 1v1 runs for the 0.1.0 jar.
