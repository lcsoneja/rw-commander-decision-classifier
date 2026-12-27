#!/usr/bin/env bash
# Builds dist/rw-commander.jar (mod classes + ONNX Runtime + focus ONNX models + mechanics table).
# MobileBERT NLI is diagnostic/legacy and disabled by default (useClassifier=false). It is NOT
# bundled unless INCLUDE_NLI_MODEL=1; enable it at runtime with modelDir pointing to a folder
# containing mobilebert_mnli_int8.onnx (or model_quantized.onnx) + vocab.txt.
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
MOD="$ROOT/rw-commander-mod"
JDK="${JDK:-$ROOT/tools/jdk-25.0.5.1+2}"
MOD_API="rwx/mod-api/build/libs/mod-api-1.2.1.jar"
ORT_JAR="libs/onnxruntime-1.32.0.jar"
# Compile-only classpath: provides kotlin.Unit / kotlin.jvm.functions for the Ui API. Not packaged.
GAME_JAR="rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar"
if [ ! -f "$GAME_JAR" ]; then GAME_JAR="$ROOT/../RW_Commander_Playtest/RWX-windows-x64-1.2.1.jar"; fi
CLASSES="rw-commander-mod/build/classes"
STAGE="rw-commander-mod/build/stage"
DIST="rw-commander-mod/dist"
JAR="$DIST/rw-commander.jar"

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
# Drop macOS debug-symbol bundles (~60 MB) that are never used at runtime.
rm -rf "$STAGE"/ai/onnxruntime/native/*/*.dSYM
rm -rf "$STAGE/META-INF"

mkdir -p "$STAGE/assets/models"
cp "$MOD/assets/mechanics-stats.tsv" "$STAGE/assets/mechanics-stats.tsv"
cp "$MOD/assets/models/team_strategy.onnx" "$STAGE/assets/models/team_strategy.onnx"
cp "$MOD/assets/models/individual_tactic.onnx" "$STAGE/assets/models/individual_tactic.onnx"
if [ "${INCLUDE_NLI_MODEL:-0}" = "1" ]; then
  cp "$MOD/models/mobilebert-mnli/model_quantized.onnx" "$STAGE/assets/models/mobilebert_mnli_int8.onnx"
  cp "$MOD/models/mobilebert-mnli/vocab.txt" "$STAGE/assets/models/vocab.txt"
fi

rm -f "$JAR"
JAR_WIN="$(cd "$DIST" && pwd -W)/rw-commander.jar"
(cd "$STAGE" && "$JDK/bin/jar" cfM "$JAR_WIN" .)

# Canonical ready-to-install artifact at the project root.
mkdir -p "$ROOT/dist"
cp "$JAR" "$ROOT/dist/rw-commander.jar"

echo "Built $ROOT/dist/rw-commander.jar"
ls -l "$ROOT/dist/rw-commander.jar"
"$JDK/bin/jar" tf "$ROOT/dist/rw-commander.jar" | grep -E "^mod.toml$|^assets/|^rwcommander/" | head -40
