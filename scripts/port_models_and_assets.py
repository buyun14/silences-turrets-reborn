#!/usr/bin/env python3
"""
Auto-ports Silence's Turrets v2.14.3 Blockbench 3D EntityModels (SRG 1.20.1 -> Mojmap MC 26.3),
turret entity textures, item icons, mob effect icons, custom sounds, and MC 26.3 item definitions.
"""
import io
import json
import pathlib
import re
import zipfile
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
JAR_PATH = ROOT / "temp/silence_s_turrets-2.14.3-forge-1.20.1.jar"
DECOMPILED_MODELS = pathlib.Path(
    "/root/.gemini/antigravity/brain/774031e8-ac99-43b6-95d3-d74ed89b72c4/scratch/re/decompiled/net/mcreator/silencesdefensivetower/client/model"
)
ASSETS_OUT = ROOT / "common/src/main/resources/assets/silence_turrets"
JAVA_MODEL_OUT = ROOT / "common/src/main/java/com/silenceturrets/client/model/PortedTurretModels.java"

# Map clean model key -> original Model*.java class name
TURRET_MODEL_MAP = {
    "cannon_level1": "ModelJNP1t",
    "cannon_level2": "ModelJNP2t",
    "crossbow_level1": "ModelNu2t",
    "crossbow_level2": "ModelNu3t",
    "heavy_crossbow": "ModelZongNut4",
    "hurricane_level1": "ModelHurricane1t",
    "ice_cannon_level1": "ModelBXJNP2t",
    "ice_cannon_level2": "ModelBXJNP4t",
    "dart_level1": "Modelsanbiao1",
    "dart_level2": "ModelBiaoDut",
    "giant_dart_level1": "ModelGBiaot",
    "giant_dart_level2": "ModelGBiao2t1",
    "sentry_gun": "Modelbl1t",
    "candy_turret": "ModelCandyt",
    "firework_launcher": "Modelfirework2t2",
    "biological_jammer": "ModelSWGRt",
    "rapid_electro": "ModelSJP1t",
    "ball_lightning_gen": "Modelqzsdt",
    "plasma_turret": "Modeldcp5t",
    "plasma_rail": "ModelDCP2t",
    "black_hole_gen": "Modelhdt",
    "acid_eater": "ModelSuant",
    "acid_crossbow": "ModelAcidArrow1t",
    "acid_mortar_level1": "ModelAcidMortar1t",
    "acid_mortar_level2": "ModelAcidMortar2t",
    "hellraiser_level1": "ModelDie1t",
    "hellraiser_level2": "ModelDie2t",
    "hellraiser_level3": "ModelDie3t",
    "hellraiser_level4": "ModelDie4t",
    "soul_ballista_level1": "ModelSoulNu1t",
    "soul_ballista_level2": "ModelSoulNu2t",
    "sticky_bomb": "Modelnxzdt",
    "amethyst_cannon": "ModelZiJjnp1t",
    "tyrant_level1": "ModelBJt1",
    "tyrant_level2": "ModelBJt2",
    "cloud_cannon": "Modelcloud1t",
    "healing_pylon_level1": "ModelHealTower2t1",
    "healing_pylon_level3": "ModelHealTower3t1",
    "healing_pylon_level4": "ModelHealTower4t1",
}

# Map clean entity texture filename -> original textures/entities/*.png
ENTITY_TEXTURE_MAP = {
    "cannon_level1.png": "jnp1t.png",
    "cannon_level2.png": "jnpt2.png",
    "crossbow_turret_level1.png": "nu2t2.png",
    "crossbow_turret_level2.png": "nu3t2.png",
    "crossbow_turret_level3.png": "nu6t.png",
    "super_crossbow_turret.png": "nu7t.png",
    "heavy_crossbow_turret.png": "zhongnut2.png",
    "hurricane_ballista_level1.png": "hurricane1t.png",
    "hurricane_ballista_level2.png": "hurricane2t.png",
    "ice_cannon_level1.png": "bxjnp2t.png",
    "ice_cannon_level2.png": "bxjnp4t.png",
    "dart_launcher_level1.png": "sanbiao1.png",
    "dart_launcher_level2.png": "biaodu1t.png",
    "giant_dart_launcher_level1.png": "gbiaot.png",
    "giant_dart_launcher_level2.png": "gbiao2t1.png",
    "sentry_gun_level1.png": "bl1t.png",
    "candy_turret_level1.png": "candyt.png",
    "firework_launcher.png": "firework2t3.png",
    "modified_firework_launcher.png": "firework2t5.png",
    "biological_jamming_device.png": "swgrt.png",
    "rapid_electro_turret_level1.png": "sjp1t1.png",
    "rapid_electro_turret_level2.png": "sjp3t1.png",
    "ball_lightning_generator.png": "qzsdt.png",
    "plasma_turret.png": "dcp5t.png",
    "plasma_rail_turret.png": "dcp2t.png",
    "plasma_rail_turret_2.png": "dcp3t.png",
    "black_hole_generator.png": "hd2.png",
    "acid_eater_level1.png": "suant.png",
    "acid_crossbow_turret_level1.png": "acidarrow2t.png",
    "acid_mortar_level1.png": "acidmortar1t1.png",
    "acid_mortar_level2.png": "acidmortar2t1.png",
    "hellraiser_level1.png": "die1t.png",
    "hellraiser_level2.png": "die2t.png",
    "hellraiser_level3.png": "die3t.png",
    "hellraiser_level4.png": "die4t.png",
    "soul_ballista_level1.png": "soulnu1t.png",
    "soul_ballista_level2.png": "soulnu2t.png",
    "sticky_bomb_battery.png": "nxzdt.png",
    "amethyst_cannon.png": "zijjnp1t.png",
    "tyrant_cannon_level1.png": "bjt1.png",
    "tyrant_cannon_level2.png": "bjt2.png",
    "cloud_cannon.png": "cloud1t.png",
    "healing_pylon_level1.png": "healtower2t1.png",
    "healing_pylon_level2.png": "healtower3t3.png",
    "healing_pylon_level3.png": "healtower4t1.png",
    "healing_pylon_level4.png": "healtower5t1.png",
}

# Separate emissive glow overlays from the original RenderLayers (composited onto base + saved as *_glow.png)
ENTITY_GLOW_MAP = {
    "giant_dart_launcher_level2.png": "gbiao2t2.png",
    "rapid_electro_turret_level1.png": "sjp1t2.png",
    "rapid_electro_turret_level2.png": "sjp2t2.png",
    "ball_lightning_generator.png": "qzsdtg.png",
    "plasma_turret.png": "dcp5tg.png",
    "plasma_rail_turret.png": "dcp2tg.png",
    "plasma_rail_turret_2.png": "dcp2tg.png",
    "black_hole_generator.png": "hd22.png",
    "soul_ballista_level1.png": "soulnu1t2.png",
    "soul_ballista_level2.png": "soulnu2t2.png",
    "healing_pylon_level1.png": "healtower2t2.png",
    "healing_pylon_level2.png": "healtower3t4.png",
    "healing_pylon_level3.png": "healtower4t2.png",
    "healing_pylon_level4.png": "healtower5t2.png",
}

# Map our clean item IDs -> original textures/item/*.png
ITEM_TEXTURE_MAP = {
    "driving_core_1": "hx1.png",
    "driving_core_2": "hx2.png",
    "driving_core_3": "hx3.png",
    "driving_core_4": "hx4.png",
    "acid_core_1": "hxsuan1.png",
    "acid_core_2": "hxsuan2.png",
    "acid_core_3": "hxsuan3.png",
    "nether_core_1": "hxdie1.png",
    "nether_core_2": "hxdie2.png",
    "nether_core_3": "hxdie3.png",
    "nether_core_4": "hxdie4.png",
    "counter_1": "counter1.png",
    "counter_2": "counter2.png",
    "power_chip_1": "shanghai1.png",
    "power_chip_2": "shanghai2.png",
    "quick_loading_1": "speed2.png",
    "speed_force_1": "speed4.png",
    "fury_chip_1": "fury_chip.png",
    "tactical_chip_1": "impact.png",
    "multishot_1": "arrow_1.png",
    "bursts_1": "chuf.png",
    "strafing_1": "chaop.png",
    "rubber_band_1": "rubber_band.png",
    "dry_ice_1": "coldwind.png",
    "explosives_1": "explosive2.png",
    "large_fireworks_1": "largefireworks1.png",
    "large_fireworks_2": "largefireworks1.png",
    "energy_shield": "energy_shield.png",
    "piercing_1": "cjd.png",
    "lightning_chain_1": "chain1.png",
    "overload_1": "battery2.png",
    "strong_acidity_1": "strongacid.png",
    "plague_chip_1": "virus1.png",
    "soul_container_1": "soul_container.png",
    "blood_magic_1": "bmagic1.png",
    "bronze_armor_1": "hj.png",
    "iron_armor_1": "mhj.png",
    "diamond_armor_1": "zshj.png",
    "thorn_armor_1": "jjhj.png",
    "slime_armor_1": "silmearmor1.png",
    "netherite_armor_1": "ancient_armor1.png",
    "gloves": "handing2.png",
    "welding_torch": "welding_torch1.png",
    "hammer": "chui.png",
    "tech_damage": "tec1.png",
    "tech_speed": "tec2.png",
    "tech_health": "tec3.png",
    "tech_heal": "tec4.png",
    "tech_range": "range.png",
    "tech_damage_shard": "tec12.png",
    "tech_speed_shard": "tec22.png",
    "tech_health_shard": "tec32.png",
    "tech_heal_shard": "tec42.png",
    "tech_range_shard": "range2.png",
    "coin": "coin.png",
    "soul": "soul.png",
    "pile_of_materials": "resource_box1.png",
    "precision_components_1": "precision_components1.png",
    "precision_components_2": "precision_components2.png",
    "reinforcement_materials_1": "reinforcement_materials1.png",
    "nether_wart_sauce": "jar.png",
    # Turret placers
    "cannon_level1_placer": "jnp0.png",
    "cannon_level2_placer": "jnp3.png",
    "cannon_level3_placer": "jnp3.png",
    "cannon_level4_placer": "jnp3.png",
    "crossbow_turret_level1_placer": "nu1.png",
    "crossbow_turret_level2_placer": "nu2.png",
    "crossbow_turret_level3_placer": "nu3.png",
    "crossbow_turret_level4_placer": "nu3.png",
    "super_crossbow_turret_placer": "nu7.png",
    "heavy_crossbow_turret_placer": "zhongnu0.png",
    "hurricane_ballista_level1_placer": "hurricane1.png",
    "hurricane_ballista_level2_placer": "hurricane2.png",
    "ice_cannon_level1_placer": "bxjnp0.png",
    "ice_cannon_level2_placer": "icecannon4.png",
    "ice_cannon_level3_placer": "icecannon4.png",
    "dart_launcher_level1_placer": "sanbiao1.png",
    "dart_launcher_level2_placer": "biaodu1.png",
    "giant_dart_launcher_level1_placer": "biao.png",
    "giant_dart_launcher_level2_placer": "biao2.png",
    "sentry_gun_level1_placer": "bl0.png",
    "sentry_gun_level2_placer": "bl0.png",
    "candy_turret_level1_placer": "candyt.png",
    "candy_turret_level2_placer": "candyt.png",
    "firework_launcher_placer": "firework0.png",
    "biological_jamming_device_placer": "swgr0.png",
    "rapid_electro_turret_level1_placer": "sjp0.png",
    "rapid_electro_turret_level2_placer": "sjp0.png",
    "ball_lightning_generator_placer": "qzsd0.png",
    "plasma_turret_placer": "dcp5.png",
    "plasma_rail_turret_placer": "dcp2.png",
    "plasma_rail_turret_2_placer": "dcp3.png",
    "black_hole_generator_placer": "hd2.png",
    "acid_eater_level1_placer": "suan0.png",
    "acid_eater_level2_placer": "suan0.png",
    "acid_eater_level3_placer": "suan2.png",
    "acid_crossbow_turret_level1_placer": "nujian0.png",
    "acid_crossbow_turret_level2_placer": "nujian0.png",
    "acid_mortar_level1_placer": "acidmortar1.png",
    "acid_mortar_level2_placer": "acidmortar2.png",
    "hellraiser_level1_placer": "die.png",
    "hellraiser_level2_placer": "die.png",
    "hellraiser_level3_placer": "die.png",
    "hellraiser_level4_placer": "die.png",
    "soul_ballista_level1_placer": "soulnu.png",
    "soul_ballista_level2_placer": "soulnu.png",
    "sticky_bomb_battery_placer": "niao0.png",
    "amethyst_cannon_placer": "zijp1.png",
    "tyrant_cannon_level1_placer": "bjjnp1.png",
    "tyrant_cannon_level2_placer": "bjjnp1.png",
    "cloud_cannon_placer": "cloudfz.png",
    "healing_pylon_level1_placer": "heal3.png",
    "healing_pylon_level2_placer": "heal3.png",
    "healing_pylon_level3_placer": "heal3.png",
    "healing_pylon_level4_placer": "heal3.png",
}

MOB_EFFECT_ICONS = [
    "paralysis.png",
    "acid_etching.png",
    "hatred.png",
    "frailty.png",
    "sticky_bomb.png",
    "soul_burning.png",
    "plague.png",
    "hypothermia.png",
    "incineration.png",
]

BLOCK_ITEMS = [
    ("turret_base", "silence_turrets:block/turret_base"),
    ("core_upgrade_table", "minecraft:block/smithing_table"),
    ("maintenance_station", "minecraft:block/blast_furnace"),
    ("tesla_electric_tower", "minecraft:block/lightning_rod"),
    ("trap_copper_bulb", "minecraft:block/copper_bulb"),
    ("vending_machine", "minecraft:block/dispenser"),
    ("variety_store", "minecraft:block/barrel"),
    ("research_table", "minecraft:block/cartography_table"),
    ("laboratory", "minecraft:block/brewing_stand"),
]

SRG_REPLACEMENTS = [
    ("meshdefinition.m_171576_()", "meshdefinition.getRoot()"),
    (".m_171599_(", ".addOrReplaceChild("),
    ("CubeListBuilder.m_171558_()", "CubeListBuilder.create()"),
    (".m_171514_(", ".texOffs("),
    (".m_171488_(", ".addBox("),
    (".m_171480_()", ".mirror()"),
    (".m_171555_(", ".mirror("),
    ("PartPose.m_171419_(", "PartPose.offset("),
    ("PartPose.m_171423_(", "PartPose.offsetAndRotation("),
    ("LayerDefinition.m_171565_(", "LayerDefinition.create("),
]


def parse_model_java(cls_name: str):
    path = DECOMPILED_MODELS / f"{cls_name}.java"
    src = path.read_text(encoding="utf-8")

    # Extract createBodyLayer() body
    m = re.search(r"public static LayerDefinition createBodyLayer\(\)\s*\{(.*?)\n\s*\}", src, re.S)
    if not m:
        raise ValueError(f"Could not extract createBodyLayer from {cls_name}")
    body = m.group(1)
    for old, new in SRG_REPLACEMENTS:
        body = body.replace(old, new)

    # Extract top-level animated parts from setupAnim (m_6973_)
    yaw_parts = sorted(set(re.findall(r"this\.(\w+)\.f_104204_\s*=", src)))
    pitch_parts = sorted(set(re.findall(r"this\.(\w+)\.f_104203_\s*=", src)))
    # Map field name -> child name passed to root.m_171324_("...")
    field_to_child = dict(re.findall(r'this\.(\w+)\s*=\s*root\.m_171324_\("([^"]+)"\)', src))
    top_children = list(field_to_child.values())

    yaw_names = [field_to_child[f] for f in yaw_parts if f in field_to_child]
    pitch_names = [field_to_child[f] for f in pitch_parts if f in field_to_child]
    # If original model had empty setupAnim (e.g. ModelJNP1t), rotate the root child(ren) by yaw!
    if not yaw_names and not pitch_names and top_children:
        yaw_names = top_children

    return body, yaw_names, pitch_names


def generate_ported_models_java():
    lines = [
        "package com.silenceturrets.client.model;",
        "",
        "import com.silenceturrets.SilenceTurrets;",
        "import java.util.Collections;",
        "import java.util.LinkedHashMap;",
        "import java.util.List;",
        "import java.util.Map;",
        "import java.util.function.Supplier;",
        "import net.minecraft.client.model.geom.ModelLayerLocation;",
        "import net.minecraft.client.model.geom.PartPose;",
        "import net.minecraft.client.model.geom.builders.CubeDeformation;",
        "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
        "import net.minecraft.client.model.geom.builders.LayerDefinition;",
        "import net.minecraft.client.model.geom.builders.MeshDefinition;",
        "import net.minecraft.client.model.geom.builders.PartDefinition;",
        "import net.minecraft.resources.Identifier;",
        "",
        "/**",
        " * Auto-ported 3D Blockbench turret LayerDefinitions from Silence's Turrets v2.14.3 (SRG -> MC 26.3 Mojmap).",
        " * Generated by scripts/port_models_and_assets.py.",
        " */",
        "public final class PortedTurretModels {",
        "    public record ModelEntry(Identifier id, ModelLayerLocation layer, Supplier<LayerDefinition> supplier,",
        "                             List<String> yawParts, List<String> pitchParts) {",
        "    }",
        "",
        "    private static final Map<Identifier, ModelEntry> ENTRIES = new LinkedHashMap<>();",
        "",
        "    static {",
    ]

    method_blocks = []
    for key, cls_name in TURRET_MODEL_MAP.items():
        body, yaw_names, pitch_names = parse_model_java(cls_name)
        method_name = "layer_" + key
        yaw_expr = "List.of(" + ", ".join(f'"{n}"' for n in yaw_names) + ")"
        pitch_expr = "List.of(" + ", ".join(f'"{n}"' for n in pitch_names) + ")"
        lines.append(f'        register("{key}", PortedTurretModels::{method_name}, {yaw_expr}, {pitch_expr});')

        method_blocks.append(f"    private static LayerDefinition {method_name}() {{")
        for bl in body.strip("\n").splitlines():
            method_blocks.append("    " + bl)
        method_blocks.append("    }")
        method_blocks.append("")

    lines.extend([
        "    }",
        "",
        "    private PortedTurretModels() {",
        "    }",
        "",
        "    private static void register(String path, Supplier<LayerDefinition> supplier,",
        "                                 List<String> yawParts, List<String> pitchParts) {",
        "        Identifier id = SilenceTurrets.id(path);",
        '        ModelLayerLocation layer = new ModelLayerLocation(id, "main");',
        "        ENTRIES.put(id, new ModelEntry(id, layer, supplier, yawParts, pitchParts));",
        "    }",
        "",
        "    public static Map<Identifier, ModelEntry> all() {",
        "        return Collections.unmodifiableMap(ENTRIES);",
        "    }",
        "",
        "    public static ModelEntry getOrDefault(Identifier id) {",
        '        return ENTRIES.getOrDefault(id, ENTRIES.get(SilenceTurrets.id("cannon_level1")));',
        "    }",
        "",
    ])
    lines.extend(method_blocks)
    lines.append("}")

    JAVA_MODEL_OUT.parent.mkdir(parents=True, exist_ok=True)
    JAVA_MODEL_OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Generated {JAVA_MODEL_OUT.relative_to(ROOT)} with {len(TURRET_MODEL_MAP)} ported 3D models.")


def extract_assets():
    ent_dir = ASSETS_OUT / "textures/entity/turret"
    itm_dir = ASSETS_OUT / "textures/item"
    eff_dir = ASSETS_OUT / "textures/mob_effect"
    snd_dir = ASSETS_OUT / "sounds"
    items_def_dir = ASSETS_OUT / "items"
    item_models_dir = ASSETS_OUT / "models/item"

    for d in (ent_dir, itm_dir, eff_dir, snd_dir, items_def_dir, item_models_dir):
        d.mkdir(parents=True, exist_ok=True)

    with zipfile.ZipFile(JAR_PATH, "r") as zf:
        # 1. Entity textures (compositing glow overlays onto base + exporting *_glow.png for emissive RenderLayer)
        ent_count = 0
        glow_count = 0
        for dst_name, src_name in ENTITY_TEXTURE_MAP.items():
            src_path = f"assets/silence_s_defense_tower/textures/entities/{src_name}"
            base_bytes = zf.read(src_path)
            if dst_name in ENTITY_GLOW_MAP:
                glow_src = f"assets/silence_s_defense_tower/textures/entities/{ENTITY_GLOW_MAP[dst_name]}"
                glow_bytes = zf.read(glow_src)
                glow_dst = dst_name.replace(".png", "_glow.png")
                (ent_dir / glow_dst).write_bytes(glow_bytes)
                glow_count += 1
                base_img = Image.open(io.BytesIO(base_bytes)).convert("RGBA")
                glow_img = Image.open(io.BytesIO(glow_bytes)).convert("RGBA")
                if base_img.size == glow_img.size:
                    composited = Image.alpha_composite(base_img, glow_img)
                    composited.save(ent_dir / dst_name)
                else:
                    (ent_dir / dst_name).write_bytes(base_bytes)
            else:
                (ent_dir / dst_name).write_bytes(base_bytes)
            ent_count += 1

        # 2. Item textures + MC 26.3 item definition + item model JSON
        itm_count = 0
        for item_id, src_name in ITEM_TEXTURE_MAP.items():
            src_path = f"assets/silence_s_defense_tower/textures/item/{src_name}"
            (itm_dir / f"{item_id}.png").write_bytes(zf.read(src_path))
            (item_models_dir / f"{item_id}.json").write_text(
                json.dumps(
                    {"parent": "minecraft:item/generated", "textures": {"layer0": f"silence_turrets:item/{item_id}"}},
                    indent=2,
                ) + "\n",
                encoding="utf-8",
            )
            (items_def_dir / f"{item_id}.json").write_text(
                json.dumps(
                    {"model": {"type": "minecraft:model", "model": f"silence_turrets:item/{item_id}"}},
                    indent=2,
                ) + "\n",
                encoding="utf-8",
            )
            itm_count += 1

        # 3. Block item MC 26.3 definitions
        for blk_id, blk_model in BLOCK_ITEMS:
            (items_def_dir / f"{blk_id}.json").write_text(
                json.dumps({"model": {"type": "minecraft:model", "model": blk_model}}, indent=2) + "\n",
                encoding="utf-8",
            )

        # 4. Mob effect icons
        eff_count = 0
        for icon in MOB_EFFECT_ICONS:
            src_path = f"assets/silence_s_defense_tower/textures/mob_effect/{icon}"
            (eff_dir / icon).write_bytes(zf.read(src_path))
            eff_count += 1

        # 5. Custom sounds
        (snd_dir / "plasma_rail.ogg").write_bytes(zf.read("assets/silence_s_defense_tower/sounds/result_3.ogg"))
        (snd_dir / "acid_splash.ogg").write_bytes(zf.read("assets/silence_s_defense_tower/sounds/water2.ogg"))
        (ASSETS_OUT / "sounds.json").write_text(
            json.dumps(
                {
                    "plasma_rail": {"sounds": [{"name": "silence_turrets:plasma_rail", "stream": False}]},
                    "acid_splash": {"sounds": [{"name": "silence_turrets:acid_splash", "stream": False}]},
                },
                indent=2,
            ) + "\n",
            encoding="utf-8",
        )

    print(f"Extracted {ent_count} entity textures (+{glow_count} emissive glow layers), {itm_count} item textures/models, {eff_count} effect icons, and 2 sounds.")


if __name__ == "__main__":
    generate_ported_models_java()
    extract_assets()
