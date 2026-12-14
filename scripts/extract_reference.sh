#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JAR_PATH="$ROOT_DIR/temp/silence_s_turrets-2.14.3-forge-1.20.1.jar"
OUT_RES="$ROOT_DIR/reference/resources"
OUT_SRC="$ROOT_DIR/reference/decompiled"

if [[ ! -f "$JAR_PATH" ]]; then
  echo "Error: Mod JAR not found at $JAR_PATH" >&2
  exit 1
fi

echo "[1/2] Extracting assets, data, and metadata to $OUT_RES ..."
mkdir -p "$OUT_RES"
unzip -q -o "$JAR_PATH" 'assets/*' 'data/*' 'META-INF/*' 'pack.mcmeta' -d "$OUT_RES"

VINEFLOWER_JAR="${VINEFLOWER_JAR:-/root/.gradle/caches/modules-2/files-2.1/org.vineflower/vineflower/1.12.0/85570609a0a5941a7d2918b6260b209de810f66f/vineflower-1.12.0.jar}"
if [[ -f "$VINEFLOWER_JAR" ]]; then
  echo "[2/2] Decompiling Java bytecode with Vineflower to $OUT_SRC ..."
  mkdir -p "$OUT_SRC"
  java -Xmx4g -jar "$VINEFLOWER_JAR" \
    --folder --threads=4 --decompile-generics=true --remove-bridge=true --remove-synthetic=true --log-level=WARN \
    "$JAR_PATH" "$OUT_SRC"
  echo "Done! Extracted resources and $(find "$OUT_SRC" -name '*.java' | wc -l) Java source files."
else
  echo "[2/2] Vineflower JAR not found at $VINEFLOWER_JAR; skipped bytecode decompilation."
  echo "      Set VINEFLOWER_JAR=/path/to/vineflower.jar and re-run to decompile Java sources."
fi
