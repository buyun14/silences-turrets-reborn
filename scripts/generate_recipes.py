#!/usr/bin/env python3
"""
Generates all MC 26.3 survival crafting recipes (data/silence_turrets/recipe/*.json)
for Silence's Turrets Reborn: workstations, block turrets, cores, materials, tools,
counters, base armors, global tech upgrades, and all 51 turret placers.
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "common/src/main/resources/data/silence_turrets/recipe"
OUT.mkdir(parents=True, exist_ok=True)


def write_shaped(name: str, pattern: list[str], key: dict[str, str], result_id: str, count: int = 1):
    res = {"id": result_id}
    if count != 1:
        res["count"] = count
    data = {
        "type": "minecraft:crafting_shaped",
        "pattern": pattern,
        "key": key,
        "result": res,
    }
    (OUT / f"{name}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def write_shapeless(name: str, ingredients: list[str], result_id: str, count: int = 1):
    res = {"id": result_id}
    if count != 1:
        res["count"] = count
    data = {
        "type": "minecraft:crafting_shapeless",
        "ingredients": ingredients,
        "result": res,
    }
    (OUT / f"{name}.json").write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")


def st(item: str) -> str:
    return f"silence_turrets:{item}"


def mc(item: str) -> str:
    return f"minecraft:{item}"


def generate():
    # --- 1. Pedestal & All 6 Workstations ---
    write_shaped("turret_base", ["III", " R ", "SSS"],
                 {"I": mc("iron_ingot"), "R": mc("redstone"), "S": mc("smooth_stone")}, st("turret_base"))
    write_shaped("core_upgrade_table", ["III", "GCG", "BBB"],
                 {"I": mc("iron_ingot"), "G": mc("gold_ingot"), "C": st("driving_core_1"), "B": mc("deepslate_bricks")},
                 st("core_upgrade_table"))
    write_shaped("maintenance_station", ["IWI", "RCR", "SSS"],
                 {"I": mc("iron_ingot"), "W": st("welding_torch"), "R": mc("redstone"), "C": mc("crafting_table"), "S": mc("smooth_stone")},
                 st("maintenance_station"))
    write_shaped("vending_machine", ["III", "GDG", "IRI"],
                 {"I": mc("iron_ingot"), "G": mc("glass_pane"), "D": mc("dispenser"), "R": mc("redstone_block")},
                 st("vending_machine"))
    write_shaped("variety_store", ["NNN", "GBG", "CCC"],
                 {"N": mc("nether_bricks"), "G": mc("gold_ingot"), "B": mc("barrel"), "C": st("nether_core_1")},
                 st("variety_store"))
    write_shaped("research_table", ["PBP", "ICI", "SSS"],
                 {"P": mc("paper"), "B": mc("book"), "I": mc("iron_ingot"), "C": mc("cartography_table"), "S": mc("smooth_stone")},
                 st("research_table"))
    write_shaped("laboratory", ["IGI", "DBD", "IRI"],
                 {"I": mc("iron_ingot"), "G": mc("glass"), "D": mc("diamond"), "B": mc("brewing_stand"), "R": mc("redstone_block")},
                 st("laboratory"))

    # --- 2. Block Turrets ---
    write_shaped("tesla_electric_tower", [" C ", "CRC", "IDI"],
                 {"C": mc("copper_ingot"), "R": mc("lightning_rod"), "I": mc("iron_ingot"), "D": st("driving_core_2")},
                 st("tesla_electric_tower"))
    write_shaped("trap_copper_bulb", [" C ", "CBC", " R "],
                 {"C": mc("copper_ingot"), "B": mc("copper_bulb"), "R": mc("redstone")},
                 st("trap_copper_bulb"))

    # --- 3. Base Cores ---
    write_shaped("driving_core_1", [" I ", "IRI", " I "],
                 {"I": mc("iron_ingot"), "R": mc("redstone_block")}, st("driving_core_1"))
    write_shaped("acid_core_1", [" C ", "CSC", " C "],
                 {"C": mc("copper_ingot"), "S": mc("slime_ball")}, st("acid_core_1"))
    write_shaped("nether_core_1", [" G ", "GBG", " G "],
                 {"G": mc("gold_ingot"), "B": mc("blaze_powder")}, st("nether_core_1"))

    # --- 4. Materials & Economy ---
    write_shaped("pile_of_materials", ["ICG", "DRL", "QQQ"],
                 {"I": mc("iron_ingot"), "C": mc("copper_ingot"), "G": mc("gold_ingot"),
                  "D": mc("diamond"), "R": mc("redstone"), "L": mc("lapis_lazuli"), "Q": mc("quartz")},
                 st("pile_of_materials"))
    write_shaped("precision_components_2", ["PP", "PP"],
                 {"P": st("precision_components_1")}, st("precision_components_2"))
    write_shapeless("nether_wart_sauce",
                    [mc("bowl"), mc("nether_wart"), mc("nether_wart"), mc("magma_cream")],
                    st("nether_wart_sauce"), count=2)
    write_shaped("reinforcement_materials_1", [" I ", "IOI", " I "],
                 {"I": mc("iron_ingot"), "O": mc("obsidian")}, st("reinforcement_materials_1"))

    # --- 5. Tools & Counters ---
    write_shaped("gloves", ["LL ", "LIL", " LL"],
                 {"L": mc("leather"), "I": mc("iron_ingot")}, st("gloves"))
    write_shaped("welding_torch", ["  F", " I ", "C  "],
                 {"F": mc("flint_and_steel"), "I": mc("iron_ingot"), "C": mc("copper_ingot")}, st("welding_torch"))
    write_shaped("hammer", ["III", " S ", " S "],
                 {"I": mc("iron_ingot"), "S": mc("stick")}, st("hammer"))
    write_shaped("counter_1", [" I ", "RCR", " I "],
                 {"I": mc("iron_ingot"), "R": mc("redstone"), "C": mc("comparator")}, st("counter_1"))
    write_shaped("counter_2", [" G ", "DCD", " G "],
                 {"G": mc("gold_ingot"), "D": mc("diamond"), "C": st("counter_1")}, st("counter_2"))
    write_shaped("large_fireworks_1", [" F ", "FGF", " P "],
                 {"F": mc("firework_rocket"), "G": mc("gunpowder"), "P": st("precision_components_1")}, st("large_fireworks_1"))
    write_shaped("large_fireworks_2", [" F ", "DLD", " P "],
                 {"F": mc("firework_rocket"), "D": mc("diamond"), "L": st("large_fireworks_1"), "P": st("precision_components_2")}, st("large_fireworks_2"))

    # --- 6. Base Turret Armors ---
    write_shaped("bronze_armor_1", ["C C", "CCC", "CCC"], {"C": mc("copper_ingot")}, st("bronze_armor_1"))
    write_shaped("iron_armor_1", ["I I", "III", "III"], {"I": mc("iron_ingot")}, st("iron_armor_1"))
    write_shaped("diamond_armor_1", ["D D", "DDD", "DDD"], {"D": mc("diamond")}, st("diamond_armor_1"))

    # --- 7. Global Tech Upgrades (4x Shard -> 1x Tech) ---
    for stat in ("damage", "speed", "health", "heal", "range"):
        write_shaped(f"tech_{stat}", ["SS", "SS"], {"S": st(f"tech_{stat}_shard")}, st(f"tech_{stat}"))

    # --- 8. All 51 Turret Placers ---
    # 8a. Driving / Mechanical faction
    write_shaped("cannon_level1_placer", ["III", "CD ", "BBB"],
                 {"I": mc("iron_ingot"), "C": st("driving_core_1"), "D": mc("dispenser"), "B": mc("stone_bricks")},
                 st("cannon_level1_placer"))
    write_shaped("cannon_level2_placer", [" I ", "CTC", " I "],
                 {"I": mc("iron_block"), "C": st("driving_core_2"), "T": st("cannon_level1_placer")},
                 st("cannon_level2_placer"))
    write_shaped("cannon_level3_placer", [" D ", "CTC", " I "],
                 {"D": mc("diamond"), "I": mc("iron_block"), "C": st("driving_core_3"), "T": st("cannon_level2_placer")},
                 st("cannon_level3_placer"))
    write_shaped("cannon_level4_placer", [" N ", "CTC", " D "],
                 {"N": mc("netherite_scrap"), "D": mc("diamond"), "C": st("driving_core_4"), "T": st("cannon_level3_placer")},
                 st("cannon_level4_placer"))

    write_shaped("crossbow_turret_level1_placer", [" X ", "ICI", "PPP"],
                 {"X": mc("crossbow"), "I": mc("iron_ingot"), "C": st("driving_core_1"), "P": mc("oak_planks")},
                 st("crossbow_turret_level1_placer"))
    write_shaped("crossbow_turret_level2_placer", [" X ", "CTC", " I "],
                 {"X": mc("crossbow"), "I": mc("iron_ingot"), "C": st("driving_core_2"), "T": st("crossbow_turret_level1_placer")},
                 st("crossbow_turret_level2_placer"))
    write_shaped("crossbow_turret_level3_placer", [" D ", "CTC", " I "],
                 {"D": mc("diamond"), "I": mc("iron_block"), "C": st("driving_core_3"), "T": st("crossbow_turret_level2_placer")},
                 st("crossbow_turret_level3_placer"))
    write_shaped("crossbow_turret_level4_placer", [" D ", "CTC", " D "],
                 {"D": mc("diamond"), "C": st("driving_core_4"), "T": st("crossbow_turret_level3_placer")},
                 st("crossbow_turret_level4_placer"))
    write_shaped("super_crossbow_turret_placer", ["NDN", "CTC", "NDN"],
                 {"N": mc("netherite_ingot"), "D": mc("diamond_block"), "C": st("driving_core_4"), "T": st("crossbow_turret_level4_placer")},
                 st("super_crossbow_turret_placer"))

    write_shaped("heavy_crossbow_turret_placer", ["III", "XTX", "CCC"],
                 {"I": mc("iron_block"), "X": mc("crossbow"), "T": st("crossbow_turret_level3_placer"), "C": st("driving_core_3")},
                 st("heavy_crossbow_turret_placer"))
    write_shaped("hurricane_ballista_level1_placer", ["F F", "CTC", " I "],
                 {"F": mc("feather"), "I": mc("iron_ingot"), "C": st("driving_core_2"), "T": st("crossbow_turret_level1_placer")},
                 st("hurricane_ballista_level1_placer"))
    write_shaped("hurricane_ballista_level2_placer", ["W W", "CTC", " D "],
                 {"W": mc("wind_charge"), "D": mc("diamond"), "C": st("driving_core_3"), "T": st("hurricane_ballista_level1_placer")},
                 st("hurricane_ballista_level2_placer"))

    write_shaped("ice_cannon_level1_placer", ["PPP", "CTC", " I "],
                 {"P": mc("packed_ice"), "I": mc("iron_ingot"), "C": st("driving_core_1"), "T": st("cannon_level1_placer")},
                 st("ice_cannon_level1_placer"))
    write_shaped("ice_cannon_level2_placer", ["BBB", "CTC", " I "],
                 {"B": mc("blue_ice"), "I": mc("iron_ingot"), "C": st("driving_core_2"), "T": st("ice_cannon_level1_placer")},
                 st("ice_cannon_level2_placer"))
    write_shaped("ice_cannon_level3_placer", ["BDB", "CTC", " B "],
                 {"B": mc("blue_ice"), "D": mc("diamond"), "C": st("driving_core_3"), "T": st("ice_cannon_level2_placer")},
                 st("ice_cannon_level3_placer"))

    write_shaped("dart_launcher_level1_placer", ["AAA", "ICI", "SSS"],
                 {"A": mc("arrow"), "I": mc("iron_ingot"), "C": st("driving_core_1"), "S": mc("cobblestone")},
                 st("dart_launcher_level1_placer"))
    write_shaped("giant_dart_launcher_level1_placer", ["III", "CTC", "III"],
                 {"I": mc("iron_ingot"), "C": st("driving_core_2"), "T": st("dart_launcher_level1_placer")},
                 st("giant_dart_launcher_level1_placer"))
    write_shaped("giant_dart_launcher_level2_placer", ["RRR", "CTC", "DDD"],
                 {"R": mc("copper_block"), "D": mc("diamond"), "C": st("driving_core_3"), "T": st("giant_dart_launcher_level1_placer")},
                 st("giant_dart_launcher_level2_placer"))

    write_shaped("sentry_gun_level1_placer", ["III", "RCR", "IBI"],
                 {"I": mc("iron_ingot"), "R": mc("redstone_block"), "C": st("driving_core_2"), "B": mc("iron_block")},
                 st("sentry_gun_level1_placer"))
    write_shaped("sentry_gun_level2_placer", ["DDD", "CTC", "IRI"],
                 {"D": mc("diamond"), "R": mc("redstone_block"), "I": mc("iron_block"), "C": st("driving_core_3"), "T": st("sentry_gun_level1_placer")},
                 st("sentry_gun_level2_placer"))

    write_shaped("candy_turret_level1_placer", ["SSS", "CTC", "GGG"],
                 {"S": mc("sugar"), "G": mc("glowstone_dust"), "C": st("driving_core_2"), "T": st("cannon_level1_placer")},
                 st("candy_turret_level1_placer"))
    write_shaped("candy_turret_level2_placer", ["HHH", "CTC", "DDD"],
                 {"H": mc("honey_bottle"), "D": mc("diamond"), "C": st("driving_core_3"), "T": st("candy_turret_level1_placer")},
                 st("candy_turret_level2_placer"))
    write_shaped("firework_launcher_placer", ["FFF", "CTC", "GGG"],
                 {"F": mc("firework_rocket"), "G": mc("gunpowder"), "C": st("driving_core_3"), "T": st("cannon_level2_placer")},
                 st("firework_launcher_placer"))
    write_shaped("biological_jamming_device_placer", ["ECE", "RIR", "SSS"],
                 {"E": mc("ender_pearl"), "C": st("driving_core_2"), "R": mc("redstone_torch"), "I": mc("iron_block"), "S": mc("smooth_stone")},
                 st("biological_jamming_device_placer"))

    # 8b. Electric / Plasma faction
    write_shaped("rapid_electro_turret_level1_placer", ["CRC", "IDI", "BBB"],
                 {"C": mc("copper_ingot"), "R": mc("lightning_rod"), "I": mc("iron_ingot"), "D": st("driving_core_2"), "B": mc("copper_block")},
                 st("rapid_electro_turret_level1_placer"))
    write_shaped("rapid_electro_turret_level2_placer", ["DDD", "CTC", "RRR"],
                 {"D": mc("diamond"), "R": mc("redstone_block"), "C": st("driving_core_3"), "T": st("rapid_electro_turret_level1_placer")},
                 st("rapid_electro_turret_level2_placer"))
    write_shaped("ball_lightning_generator_placer", ["ECE", "CTC", "BBB"],
                 {"E": mc("ender_eye"), "C": st("driving_core_3"), "T": st("tesla_electric_tower"), "B": mc("copper_block")},
                 st("ball_lightning_generator_placer"))
    write_shaped("plasma_turret_placer", ["DDD", "CTC", "EEE"],
                 {"D": mc("diamond"), "E": mc("end_rod"), "C": st("driving_core_3"), "T": st("rapid_electro_turret_level1_placer")},
                 st("plasma_turret_placer"))
    write_shaped("plasma_rail_turret_placer", ["EEE", "CTC", "DDD"],
                 {"E": mc("end_rod"), "D": mc("diamond_block"), "C": st("driving_core_3"), "T": st("plasma_turret_placer")},
                 st("plasma_rail_turret_placer"))
    write_shaped("plasma_rail_turret_2_placer", ["NSN", "CTC", "DDD"],
                 {"N": mc("netherite_ingot"), "S": mc("nether_star"), "D": mc("diamond_block"), "C": st("driving_core_4"), "T": st("plasma_rail_turret_placer")},
                 st("plasma_rail_turret_2_placer"))
    write_shaped("black_hole_generator_placer", ["OEO", "CTC", "ODO"],
                 {"O": mc("crying_obsidian"), "E": mc("ender_eye"), "D": mc("diamond_block"), "C": st("driving_core_4"), "T": st("ball_lightning_generator_placer")},
                 st("black_hole_generator_placer"))

    # 8c. Acid faction
    write_shaped("acid_eater_level1_placer", ["SSS", "ACA", "CCC"],
                 {"S": mc("slime_ball"), "A": mc("copper_ingot"), "C": st("acid_core_1")},
                 st("acid_eater_level1_placer"))
    write_shaped("acid_eater_level2_placer", ["BBB", "CTC", "AAA"],
                 {"B": mc("slime_block"), "A": mc("copper_block"), "C": st("acid_core_2"), "T": st("acid_eater_level1_placer")},
                 st("acid_eater_level2_placer"))
    write_shaped("acid_eater_level3_placer", ["DDD", "CTC", "BBB"],
                 {"D": mc("diamond"), "B": mc("slime_block"), "C": st("acid_core_3"), "T": st("acid_eater_level2_placer")},
                 st("acid_eater_level3_placer"))
    write_shaped("dart_launcher_level2_placer", ["SSS", "CTC", "AAA"],
                 {"S": mc("slime_ball"), "A": mc("copper_ingot"), "C": st("acid_core_2"), "T": st("dart_launcher_level1_placer")},
                 st("dart_launcher_level2_placer"))
    write_shaped("acid_crossbow_turret_level1_placer", [" S ", "CTC", " A "],
                 {"S": mc("slime_ball"), "A": mc("copper_ingot"), "C": st("acid_core_1"), "T": st("crossbow_turret_level1_placer")},
                 st("acid_crossbow_turret_level1_placer"))
    write_shaped("acid_crossbow_turret_level2_placer", [" B ", "CTC", " A "],
                 {"B": mc("slime_block"), "A": mc("copper_block"), "C": st("acid_core_2"), "T": st("acid_crossbow_turret_level1_placer")},
                 st("acid_crossbow_turret_level2_placer"))
    write_shaped("acid_mortar_level1_placer", ["SCS", "ATA", "BBB"],
                 {"S": mc("slime_block"), "C": st("acid_core_2"), "A": mc("copper_block"), "T": st("acid_eater_level1_placer"), "B": mc("stone_bricks")},
                 st("acid_mortar_level1_placer"))
    write_shaped("acid_mortar_level2_placer", ["DDD", "CTC", "BBB"],
                 {"D": mc("diamond"), "B": mc("slime_block"), "C": st("acid_core_3"), "T": st("acid_mortar_level1_placer")},
                 st("acid_mortar_level2_placer"))

    # 8d. Nether / Soul faction
    write_shaped("hellraiser_level1_placer", ["BGB", "NCN", "OOO"],
                 {"B": mc("blaze_rod"), "G": mc("gold_ingot"), "N": mc("nether_bricks"), "C": st("nether_core_1"), "O": mc("blackstone")},
                 st("hellraiser_level1_placer"))
    write_shaped("hellraiser_level2_placer", ["BBB", "CTC", "GGG"],
                 {"B": mc("blaze_rod"), "G": mc("gold_block"), "C": st("nether_core_2"), "T": st("hellraiser_level1_placer")},
                 st("hellraiser_level2_placer"))
    write_shaped("hellraiser_level3_placer", ["DDD", "CTC", "OOO"],
                 {"D": mc("diamond"), "O": mc("obsidian"), "C": st("nether_core_3"), "T": st("hellraiser_level2_placer")},
                 st("hellraiser_level3_placer"))
    write_shaped("hellraiser_level4_placer", ["NNN", "CTC", "GGG"],
                 {"N": mc("netherite_scrap"), "G": mc("gold_block"), "C": st("nether_core_4"), "T": st("hellraiser_level3_placer")},
                 st("hellraiser_level4_placer"))

    write_shaped("soul_ballista_level1_placer", ["SSS", "CTC", "BBB"],
                 {"S": mc("soul_sand"), "B": mc("bone_block"), "C": st("nether_core_2"), "T": st("crossbow_turret_level2_placer")},
                 st("soul_ballista_level1_placer"))
    write_shaped("soul_ballista_level2_placer", ["LLL", "CTC", "DDD"],
                 {"L": mc("soul_lantern"), "D": mc("diamond"), "C": st("nether_core_3"), "T": st("soul_ballista_level1_placer")},
                 st("soul_ballista_level2_placer"))
    write_shaped("sticky_bomb_battery_placer", ["STS", "CNC", "GGG"],
                 {"S": mc("slime_ball"), "T": mc("tnt"), "N": st("nether_core_2"), "C": mc("magma_cream"), "G": mc("gold_ingot")},
                 st("sticky_bomb_battery_placer"))
    write_shaped("amethyst_cannon_placer", ["AAA", "CTC", "GGG"],
                 {"A": mc("amethyst_shard"), "G": mc("gold_block"), "C": st("nether_core_3"), "T": st("cannon_level2_placer")},
                 st("amethyst_cannon_placer"))
    write_shaped("tyrant_cannon_level1_placer", ["GGG", "CTC", "OOO"],
                 {"G": mc("gold_block"), "O": mc("obsidian"), "C": st("nether_core_2"), "T": st("cannon_level2_placer")},
                 st("tyrant_cannon_level1_placer"))
    write_shaped("tyrant_cannon_level2_placer", ["DDD", "CTC", "OOO"],
                 {"D": mc("diamond"), "O": mc("crying_obsidian"), "C": st("nether_core_3"), "T": st("tyrant_cannon_level1_placer")},
                 st("tyrant_cannon_level2_placer"))
    write_shaped("cloud_cannon_placer", ["WWW", "CTC", "GGG"],
                 {"W": mc("white_wool"), "G": mc("gold_block"), "C": st("nether_core_3"), "T": st("cannon_level3_placer")},
                 st("cloud_cannon_placer"))

    # 8e. Support / Healing Pylons
    write_shaped("healing_pylon_level1_placer", ["GGG", "ACA", "III"],
                 {"G": mc("golden_apple"), "A": mc("amethyst_shard"), "C": st("driving_core_1"), "I": mc("iron_ingot")},
                 st("healing_pylon_level1_placer"))
    write_shaped("healing_pylon_level2_placer", ["GGG", "CTC", "III"],
                 {"G": mc("golden_apple"), "I": mc("iron_block"), "C": st("driving_core_2"), "T": st("healing_pylon_level1_placer")},
                 st("healing_pylon_level2_placer"))
    write_shaped("healing_pylon_level3_placer", ["DDD", "CTC", "GGG"],
                 {"D": mc("diamond"), "G": mc("gold_block"), "C": st("driving_core_3"), "T": st("healing_pylon_level2_placer")},
                 st("healing_pylon_level3_placer"))
    write_shaped("healing_pylon_level4_placer", ["EGE", "CTC", "DDD"],
                 {"E": mc("emerald_block"), "G": mc("glistering_melon_slice"), "D": mc("diamond_block"), "C": st("driving_core_4"), "T": st("healing_pylon_level3_placer")},
                 st("healing_pylon_level4_placer"))

    # 8f. Utility Entities (Submarine & Test Robot DPS Dummy)
    write_shaped("submarine_placer", ["IGI", "CPC", "IRI"],
                 {"I": mc("iron_block"), "G": mc("tinted_glass"), "C": st("driving_core_2"), "P": mc("prismarine_crystals"), "R": mc("redstone_block")},
                 st("submarine_placer"))
    write_shaped("test_robot_placer", [" I ", "ATA", " I "],
                 {"I": mc("iron_ingot"), "A": mc("armor_stand"), "T": mc("target")},
                 st("test_robot_placer"))

    files = list(OUT.glob("*.json"))
    print(f"Generated {len(files)} MC 26.3 survival recipes in {OUT}")


if __name__ == "__main__":
    generate()
