#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
: "${ANDROID_JAR:?Set ANDROID_JAR to Android SDK platform android.jar (API 36)}"
: "${JSON_JAR:?Set JSON_JAR to a JVM org.json jar}"
out="$(mktemp -d)"
trap 'rm -rf "$out"' EXIT
cp="$JSON_JAR:$ANDROID_JAR"
javac -encoding UTF-8 --release 8 -cp "$cp" -d "$out" \
  files/java/{AtlasAssistant,AtlasVoice,AtlasOffline,AtlasDataSaver,AtlasIntelligence,Reglages,Langue,Theme}.java \
  tests/AtlasForecastChecks.java
java -cp "$out:$cp" com.meteo.atlas.AtlasForecastChecks
