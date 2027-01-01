#!/usr/bin/env bash
# Builds the Phase 3.7 candidate jar WITHOUT modifying the frozen dist/rw-commander.jar.
# Output: dist/rw-commander-income-first.jar
# The candidate keeps economy.incomeFirstEmergency=false by default; the A/B run enables it
# via -Drwcommander.scoringConfig=dev-tests/rwcommander-scoring.income-first.properties.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MOD="$ROOT/rw-commander-mod"
JDK="${JDK:-$ROOT/tools/jdk-25.0.5.1+2}"
MOD_API="rwx/mod-api/build/libs/mod-api-1.2.1.jar"
ORT_JAR="libs/onnxruntime-1.32.0.jar"
GAME_JAR="rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar"
if [ ! -f "$GAME_JAR" ]; then GAME_JAR="$ROOT/../RW_Commander_Playtest/RWX-windows-x64-1.2.1.jar"; fi
CLASSES="rw-commander-mod/build/classes"
STAGE="rw-commander-mod/build/stage-income-first"
DIST="rw-commander-mod/dist"
JAR="$DIST/rw-commander-income-first.jar"

cd "$ROOT"
rm -rf "$CLASSES" "$STAGE"
mkdir -p "$CLASSES" "$STAGE" "$DIST"

"$JDK/bin/javac" -encoding UTF-8 -cp "$MOD_API;$ORT_JAR;$GAME_JAR" -d "$CLASSES" \
  rw-commander-mod/src/rwcommander/*.java \
  rw-commander-mod/src/rwcommander/arch/*.java \
  rw-commander-mod/src/rwcommander/engine/*.java

# Compile the Compose HUD (Kotlin, needs the Compose compiler plugin) and merge its classes.
rm -rf rw-commander-mod/hud/build/classes
JAVA_HOME="$JDK" bash rwx/gradlew --offline -p rw-commander-mod/hud compileKotlin --console=plain -q
cp -r rw-commander-mod/hud/build/classes/kotlin/main/. "$CLASSES"/

cp -r "$CLASSES"/. "$STAGE"/
cp "$MOD/mod.toml" "$STAGE/mod.toml"
unzip -q -o "$ORT_JAR" -d "$STAGE"
rm -rf "$STAGE"/ai/onnxruntime/native/*/*.dSYM
rm -rf "$STAGE/META-INF"

mkdir -p "$STAGE/assets/models"
cp "$MOD/assets/mechanics-stats.tsv" "$STAGE/assets/mechanics-stats.tsv"
cp "$MOD/assets/rwcommander-scoring.properties" "$STAGE/rwcommander-scoring.properties"
cp "$MOD/assets/models/team_strategy.onnx" "$STAGE/assets/models/team_strategy.onnx"
cp "$MOD/assets/models/individual_tactic.onnx" "$STAGE/assets/models/individual_tactic.onnx"

rm -f "$JAR"
JAR_WIN="$(cd "$DIST" && pwd -W)/rw-commander-income-first.jar"
(cd "$STAGE" && "$JDK/bin/jar" cfM "$JAR_WIN" .)
cp "$JAR" "$ROOT/dist/rw-commander-income-first.jar"
echo "Built $ROOT/dist/rw-commander-income-first.jar"
ls -l "$ROOT/dist/rw-commander-income-first.jar"
sha256sum "$ROOT/dist/rw-commander-income-first.jar"
