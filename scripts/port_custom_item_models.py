#!/usr/bin/env python3
"""
Ports the original 3D Blockbench JSON item models (models/custom/*.json + textures/block/*.png)
for the 12 turret placers that used 3D isometric/top-down inventory models in v2.14.3
(including Firework Launcher, Cloud Cannon, Biological Jammer, Giant Dart, Tyrant Cannon, Healing Pylons).
"""
import json
import pathlib
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
JAR_PATH = ROOT / "temp/silence_s_turrets-2.14.3-forge-1.20.1.jar"
ASSETS = ROOT / "common/src/main/resources/assets/silence_turrets"

# Our placer item ID -> original models/item/*.json filename
CUSTOM_PLACER_MAP = {
    "firework_launcher_placer": "firework_launcher_p.json",
    "modified_firework_launcher_placer": "firework_launcher_p.json",
    "cloud_cannon_placer": "cloud_cannon_p.json",
    "biological_jamming_device_placer": "biological_jamming_device_p.json",
    "giant_dart_launcher_level1_placer": "giant_dart_launcher_level1_p.json",
    "giant_dart_launcher_level2_placer": "giant_dart_launcher_level2_p.json",
    "tyrant_cannon_level1_placer": "tyrant_cannon_level1_p.json",
    "tyrant_cannon_level2_placer": "tyrant_cannon_level2_p.json",
    "healing_pylon_level1_placer": "healing_pylon_level1_p.json",
    "healing_pylon_level2_placer": "healing_pylon_level2_p.json",
    "healing_pylon_level3_placer": "healing_pylon_level3_p.json",
    "healing_pylon_level4_placer": "healing_pylon_level4_p.json",
}


def port():
    custom_dir = ASSETS / "models/custom"
    item_model_dir = ASSETS / "models/item"
    block_tex_dir = ASSETS / "textures/block"
    item_tex_dir = ASSETS / "textures/item"
    custom_dir.mkdir(parents=True, exist_ok=True)
    block_tex_dir.mkdir(parents=True, exist_ok=True)

    ported_custom = set()
    ported_tex = set()

    with zipfile.ZipFile(JAR_PATH, "r") as zf:
        for dst_item, orig_item_json in CUSTOM_PLACER_MAP.items():
            orig_model = json.loads(zf.read(f"assets/silence_s_defense_tower/models/item/{orig_item_json}").decode("utf-8"))
            parent = orig_model["parent"]
            assert "custom/" in parent, f"Expected custom parent for {orig_item_json}, got {parent}"
            custom_name = parent.split("custom/", 1)[1]

            # 1. Copy custom model JSON (normalizing any texture namespace references)
            if custom_name not in ported_custom:
                raw_custom = zf.read(f"assets/silence_s_defense_tower/models/custom/{custom_name}.json").decode("utf-8")
                raw_custom = raw_custom.replace("silence_s_defense_tower:", "silence_turrets:")
                (custom_dir / f"{custom_name}.json").write_text(raw_custom, encoding="utf-8")
                ported_custom.add(custom_name)

            # 2. Extract referenced textures & rewrite textures map
            new_textures = {}
            for k, v in orig_model.get("textures", {}).items():
                if v.startswith("silence_s_defense_tower:"):
                    rel = v.split(":", 1)[1]  # e.g. block/firework4 or item/firework0
                    if rel == "item/air":
                        # Avoid missing invisible placeholder particle texture
                        continue
                    src_png = f"assets/silence_s_defense_tower/textures/{rel}.png"
                    if src_png in zf.namelist():
                        dst_png = ASSETS / f"textures/{rel}.png"
                        dst_png.parent.mkdir(parents=True, exist_ok=True)
                        if rel not in ported_tex:
                            dst_png.write_bytes(zf.read(src_png))
                            ported_tex.add(rel)
                        new_textures[k] = f"silence_turrets:{rel}"
                else:
                    new_textures[k] = v

            # Ensure particle is always set to a valid texture
            if "particle" not in new_textures and new_textures:
                new_textures["particle"] = next(iter(new_textures.values()))

            out_model = {
                "parent": f"silence_turrets:custom/{custom_name}",
                "textures": new_textures,
            }
            (item_model_dir / f"{dst_item}.json").write_text(json.dumps(out_model, indent=2) + "\n", encoding="utf-8")

    print(f"Ported {len(CUSTOM_PLACER_MAP)} 3D turret placer models ({len(ported_custom)} custom geometries, {len(ported_tex)} textures).")


if __name__ == "__main__":
    port()
