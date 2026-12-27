#!/usr/bin/env bash
set -u
ROOT="/c/Users/Leandro Soneja/Desktop/RW_Commander_DecisionClassifier"
JDK="$ROOT/tools/jdk-25.0.5.1+2/bin/java.exe"
JAR="$ROOT/rwx/desktop/build/compose/jars/RWX-windows-x64-1.2.1.jar"
MOD="$ROOT/dist/rw-commander.jar"
ASSETS="$ROOT/dev-tests/runs/visible-assets"
TICKS=15000
launch() {
  local name="$1"; shift
  local home="$ROOT/dev-tests/runs/$name"
  rm -rf "$home"
  mkdir -p "$home/mods/units" "$home/appdata"
  cp "$MOD" "$home/mods/units/rw-commander.jar"
  cp "$ROOT/dev-tests/runs/visible-1v1-far/preferences.toml" "$home/preferences.toml"
  sed -i 's/^autosaving = "true"$/autosaving = "false"/' "$home/preferences.toml"
  APPDATA="$home/appdata" "$JDK" "-Dlaunch.dir=$home" "-Drwx.assetsDir=$ASSETS" -Drwcommander.targetTeam=2 -Drwcommander.team2.rng_seed=20261226 "$@" -cp "$JAR" io.github.rwx.DesktopMain --headless "--map=maps/skirmish/0 Spectator 1v1.tmx" "--ticks=$TICKS" > "$home/out.txt" 2>&1
  echo $? > "$home/rc.txt"
}
launch ab-far-active &
P1=$!
launch ab-far-observe -Drwcommander.observeOnly=true &
P2=$!
wait $P1 $P2
echo "DONE active_rc=$(cat "$ROOT/dev-tests/runs/ab-far-active/rc.txt") observe_rc=$(cat "$ROOT/dev-tests/runs/ab-far-observe/rc.txt")"
