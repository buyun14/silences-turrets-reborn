#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
JAR_PATH="$ROOT_DIR/temp/silence_s_turrets-2.14.3-forge-1.20.1.jar"
TEX_OUT="$ROOT_DIR/common/src/main/resources/assets/silence_turrets/textures"

mkdir -p "$TEX_OUT/entity/turret" "$TEX_OUT/item" "$TEX_OUT/mob_effect"

extract_one() {
  local src="$1"
  local dst="$2"
  unzip -p "$JAR_PATH" "assets/silence_s_defense_tower/textures/$src" > "$TEX_OUT/$dst"
}

# MVP Turret entity textures (normalized names)
extract_one "entities/jnp1t.png"         "entity/turret/cannon_level1.png"
extract_one "entities/jnpt2.png"         "entity/turret/cannon_level2.png"
extract_one "entities/nu2t2.png"         "entity/turret/crossbow_turret_level1.png"
extract_one "entities/die1t.png"         "entity/turret/hellraiser_level1.png"
extract_one "entities/dcp2tg.png"        "entity/turret/plasma_rail_turret.png"
extract_one "entities/suant.png"         "entity/turret/acid_eater_level1.png"
extract_one "entities/healtower2t2.png"  "entity/turret/healing_pylon_level1.png"

echo "Migrated MVP turret entity textures to $TEX_OUT/entity/turret/"
