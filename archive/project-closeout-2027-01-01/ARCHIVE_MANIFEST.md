# RW Commander Decision Classifier — Project Closeout Archive

Archived: 2027-01-01T12:14:48
Status: **CLOSED / ARCHIVED**
Author: **Drewboy**

## Active deliverable: 0.1.0

- Source of truth: `dist/rw-commander-0.1.0.jar` (also `dist/rw-commander.jar`)
- Size: 45,359,438 bytes
- SHA-256: `0a2ffbc63c591ab0b0d31ef5e86996536345fa42aac518d35e7dde87c24a7e71`
- Deployed playtest jar: `C:\Users\Leandro Soneja/Desktop/RW_Commander_Playtest/mods/units/rw-commander.jar`
- Playtest jar size: 45,359,438 bytes
- Playtest jar SHA-256: `0a2ffbc63c591ab0b0d31ef5e86996536345fa42aac518d35e7dde87c24a7e71`
- Hash match: **YES**
- Playtest launch: `Desktop/RW_Commander_Playtest/Play RWX.bat`
- The playtest preferences have `mod.rw-commander-classifier` enabled and the mod jar is `rw-commander.jar`.
- Public release package: `publish/RW_Commander_DecisionClassifier_0.1.0/` and `publish/RW_Commander_DecisionClassifier_0.1.0.zip` (sanitized author metadata; no local full-name paths).

## Final decision

0.1.0 is the working architecture to keep. The post-0.1.0 Phase 3.5 / 3-neutral / 3.6 line is archived and is not active. The adaptive Layer 3 experiment (Thompson/UCB over Layer 2) is archived and is not active.

Key historical comparisons (100-match paired protocol):
- 0.1.0: 88W/10L/2U = 89.80% decided
- Phase 3.5: 68W/31L/1U = 68.69%
- Phase 3-neutral: 70W/28L/2U = 71.43%
- Phase 3.6: 73W/26L/1U = 73.74%

The six-cell 36,000-tick canary of the fixed 0.1.0 baseline and adaptive candidate ended U in all six cells; see `ATTACK_FIX_CANARY_REPORT.md` and `SIX_CELL_LEAN_SIX_SIGMA_ANALYSIS.md`.

## What is inside this archive

- `root-files/` — all top-level project reports, results, plans, logs, and scripts (142 files)
- `docs/` — project documentation files
- `dist/` — all built jars, including the authoritative 0.1.0 jar and the archived experimental jars
- `rw-commander-mod/` — mod source (`src`, `hud`, `assets`, `mod.toml`, `build.sh`)
- `rw-commander-adaptive/` — adaptive Layer 3 experiment source
- `dev-tests-top-level-files/` — top-level test scripts and summary files (182 files); raw run directories are not duplicated
- `archive/old-768-protocol/` — previously archived old-protocol evidence
- `SHA256SUMS.txt` — SHA-256 of every archived file

## Not duplicated in this archive (kept in place in the project tree)

The complete project tree remains at:
`C:\Users\Leandro Soneja\Desktop\RW_Commander_DecisionClassifier`

Large items retained in place, not copied into the archive:
- `dev-tests/` raw run directories (~10.1 GB, including `smoke-orthogonal-36k-attackfix-runs/`, `extended-benchmark-runs/`, and older `ab-runs-*`)
- `models/` (~3.7 GB), `rwx/` (~717 MB), `tools/` (~304 MB), `backups/` (~157 MB), `libs/` (~56 MB), `test-assets/` (~31 MB)
- `rw-commander-mod/build/` and other build outputs
- `.git/`

Nothing was deleted from the project tree. All raw evidence paths cited by the reports remain available.
