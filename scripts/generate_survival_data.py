#!/usr/bin/env python3
"""
Generates MC 26.3 survival data pack assets for Silence's Turrets Reborn:
- 9 block loot tables (data/silence_turrets/loot_table/blocks/*.json)
- Vanilla mineable tags (pickaxe & axe)
- Full 15-node Advancement tree (faithful to original v2.14.3 progression)
- Full zh_cn & en_us localization entries for new entities & advancements
"""
import json
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "common/src/main/resources"


def write_json(path: Path, data: dict):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def generate_loot_tables_and_tags():
    pickaxe_blocks = [
        "turret_base",
        "core_upgrade_table",
        "maintenance_station",
        "vending_machine",
        "research_table",
        "laboratory",
        "tesla_electric_tower",
        "trap_copper_bulb",
    ]
    axe_blocks = ["variety_store"]

    for block in pickaxe_blocks + axe_blocks:
        loot = {
            "type": "minecraft:block",
            "pools": [
                {
                    "condition": {"type": "minecraft:survives_explosion"},
                    "entries": [
                        {
                            "type": "minecraft:item",
                            "name": f"silence_turrets:{block}",
                        }
                    ],
                    "rolls": 1,
                }
            ],
            "random_sequence": f"silence_turrets:blocks/{block}",
        }
        write_json(RES / f"data/silence_turrets/loot_table/blocks/{block}.json", loot)

    write_json(RES / "data/minecraft/tags/block/mineable/pickaxe.json", {
        "replace": False,
        "values": [f"silence_turrets:{b}" for b in pickaxe_blocks],
    })
    write_json(RES / "data/minecraft/tags/block/mineable/axe.json", {
        "replace": False,
        "values": [f"silence_turrets:{b}" for b in axe_blocks],
    })
    print(f"Generated {len(pickaxe_blocks) + len(axe_blocks)} block loot tables & 2 mineable tags.")


def generate_advancements():
    # (id, parent, icon, frame, item_triggers, zh_title, zh_desc, en_title, en_desc)
    nodes = [
        ("root", None, "silence_turrets:cannon_level1_placer", "task",
         ["minecraft:iron_ingot", "minecraft:redstone"],
         "炮台", "核心、击杀数、小道具、科技——开启自动化防线",
         "Silence's Turrets", "Cores, kills, modules, and global tech progression"),
        ("driving_core_1", "root", "silence_turrets:driving_core_1", "task",
         ["silence_turrets:driving_core_1"],
         "驱动核心（1级）", "在工作台合成一个“驱动核心（1级）”",
         "Driving Core (Level 1)", "Craft a Level 1 Driving Core"),
        ("first_turret", "driving_core_1", "silence_turrets:cannon_level1_placer", "task",
         ["silence_turrets:cannon_level1_placer", "silence_turrets:crossbow_turret_level1_placer",
          "silence_turrets:dart_launcher_level1_placer", "silence_turrets:ice_cannon_level1_placer"],
         "守住这片区域！", "制作你的第一座机械炮台准备部署",
         "Hold This Area!", "Craft your first defensive turret"),
        ("core_upgrade_table", "first_turret", "silence_turrets:core_upgrade_table", "task",
         ["silence_turrets:core_upgrade_table"],
         "军备竞赛", "在工作台合成一个“核心升级台”",
         "Arms Race", "Craft a Core Upgrade Table"),
        ("driving_core_2", "core_upgrade_table", "silence_turrets:driving_core_2", "task",
         ["silence_turrets:driving_core_2"],
         "驱动核心（2级）", "在核心升级台将核心升级为“驱动核心（2级）”",
         "Driving Core (Level 2)", "Upgrade a core to Driving Core (Level 2)"),
        ("driving_core_3", "driving_core_2", "silence_turrets:driving_core_3", "goal",
         ["silence_turrets:driving_core_3"],
         "驱动核心（3级）", "升级获取高阶“驱动核心（3级）”解锁重型炮台",
         "Driving Core (Level 3)", "Upgrade to Driving Core (Level 3) for heavy turrets"),
        ("research_table", "driving_core_3", "silence_turrets:research_table", "task",
         ["silence_turrets:research_table"],
         "提升科技", "在工作台合成一个“科技研究台”",
         "Advance Technology", "Craft a Research Table"),
        ("precision_components_2", "research_table", "silence_turrets:precision_components_2", "task",
         ["silence_turrets:precision_components_2"],
         "精密元件（大）", "在科技研究台获取“精密元件（小）”并合成为“精密元件（大）”",
         "Precision Components (Large)", "Salvage small components and craft Precision Components (Large)"),
        ("super_counter", "research_table", "silence_turrets:counter_2", "challenge",
         ["silence_turrets:counter_2"],
         "超级计数器", "合成“超级计数器”，双倍击杀计数并提升科技碎片掉率",
         "Super Counter", "Craft a Super Counter for 2x kills and boosted tech shard drops"),
        ("laboratory", "driving_core_3", "silence_turrets:laboratory", "goal",
         ["silence_turrets:laboratory"],
         "高级实验室", "在工作台合成一个“高级实验室”研发特种护甲",
         "Advanced Laboratory", "Craft a Laboratory to synthesize specialized turret armor"),
        ("acid_core_1", "core_upgrade_table", "silence_turrets:acid_core_1", "task",
         ["silence_turrets:acid_core_1"],
         "酸蚀核心（1级）", "合成“酸蚀核心（1级）”，开启腐蚀系炮台分支",
         "Acid Core (Level 1)", "Craft a Level 1 Acid Core to unlock the Acid faction"),
        ("vending_machine", "first_turret", "silence_turrets:vending_machine", "task",
         ["silence_turrets:vending_machine"],
         "自动售货机", "合成“自动售货机”，用交易币抽取强力芯片模组",
         "Vending Machine", "Craft a Vending Machine to trade coins for turret modules"),
        ("variety_store", "first_turret", "silence_turrets:variety_store", "task",
         ["silence_turrets:variety_store"],
         "下界杂货铺", "合成“下界杂货铺”，用下界疣菌酱兑换灵魂/下界模组",
         "Nether Variety Store", "Craft a Variety Store to trade for Nether & Soul modules"),
        ("turret_armor", "first_turret", "silence_turrets:iron_armor_1", "task",
         ["silence_turrets:bronze_armor_1", "silence_turrets:iron_armor_1",
          "silence_turrets:diamond_armor_1", "silence_turrets:thorn_armor_1",
          "silence_turrets:slime_armor_1", "silence_turrets:netherite_armor_1"],
         "加固防线", "锻造任意一套炮台护甲，大幅提升炮台生存能力",
         "Reinforced Defense", "Craft any Turret Armor to fortify your turrets"),
        ("nether_core_1", "driving_core_1", "silence_turrets:nether_core_1", "task",
         ["silence_turrets:nether_core_1"],
         "加入一点……魔法", "合成“下界核心（1级）”，解锁地狱塔与灵魂系炮台",
         "Add a Touch of... Magic", "Craft a Level 1 Nether Core to unlock Nether & Soul turrets"),
    ]

    zh_extra = {}
    en_extra = {}

    for node_id, parent, icon, frame, triggers, zh_t, zh_d, en_t, en_d in nodes:
        t_key = f"advancements.silence_turrets.{node_id}.title"
        d_key = f"advancements.silence_turrets.{node_id}.description"
        zh_extra[t_key] = zh_t
        zh_extra[d_key] = zh_d
        en_extra[t_key] = en_t
        en_extra[d_key] = en_d

        display = {
            "icon": {"id": icon},
            "title": {"translate": t_key},
            "description": {"translate": d_key},
            "frame": frame,
            "show_toast": parent is not None,
            "announce_to_chat": parent is not None,
            "hidden": False,
        }
        if parent is None:
            display["background"] = "minecraft:gui/advancements/backgrounds/stone"

        criteria = {}
        req_or = []
        for idx, item_id in enumerate(triggers):
            cname = f"has_{idx}"
            criteria[cname] = {
                "trigger": "minecraft:inventory_changed",
                "conditions": {
                    "items": [{"items": item_id}]
                },
            }
            req_or.append(cname)

        adv = {
            "display": display,
            "criteria": criteria,
            "requirements": [req_or],
            "sends_telemetry_event": False,
        }
        if parent is not None:
            adv["parent"] = f"silence_turrets:{parent}"

        write_json(RES / f"data/silence_turrets/advancement/{node_id}.json", adv)

    print(f"Generated {len(nodes)} MC 26.3 advancements.")
    return zh_extra, en_extra


def update_lang(zh_extra: dict, en_extra: dict):
    entity_zh = {
        "turret.silence_turrets.modified_firework_launcher": "被改装的烟花发射器（敌对）",
        "item.silence_turrets.modified_firework_launcher_placer": "被改装的烟花发射器（敌对刷怪器）",
        "turret.silence_turrets.modified_amethyst_cannon": "被改装的紫水晶加农炮（敌对）",
        "item.silence_turrets.modified_amethyst_cannon_placer": "被改装的紫水晶加农炮（敌对刷怪器）",
        "turret.silence_turrets.modified_sentry_gun": "被改装的哨戒炮（敌对）",
        "item.silence_turrets.modified_sentry_gun_placer": "被改装的哨戒炮（敌对刷怪器）",
        "turret.silence_turrets.test_robot": "测试机器人（DPS木桩）",
        "item.silence_turrets.test_robot_placer": "测试机器人（DPS木桩）",
        "entity.silence_turrets.submarine": "水下防御潜艇",
        "item.silence_turrets.submarine_placer": "水下防御潜艇",
        "message.silence_turrets.submarine_boarded": "已登上水下防御潜艇（水中自动启用呼吸/夜视与鱼雷防卫；潜行右键收纳）",
    }
    entity_en = {
        "turret.silence_turrets.modified_firework_launcher": "Modified Firework Launcher (Hostile)",
        "item.silence_turrets.modified_firework_launcher_placer": "Modified Firework Launcher (Hostile)",
        "turret.silence_turrets.modified_amethyst_cannon": "Modified Amethyst Cannon (Hostile)",
        "item.silence_turrets.modified_amethyst_cannon_placer": "Modified Amethyst Cannon (Hostile)",
        "turret.silence_turrets.modified_sentry_gun": "Modified Sentry Gun (Hostile)",
        "item.silence_turrets.modified_sentry_gun_placer": "Modified Sentry Gun (Hostile)",
        "turret.silence_turrets.test_robot": "Test Robot (DPS Dummy)",
        "item.silence_turrets.test_robot_placer": "Test Robot (DPS Dummy)",
        "entity.silence_turrets.submarine": "Defense Submarine",
        "item.silence_turrets.submarine_placer": "Defense Submarine",
        "message.silence_turrets.submarine_boarded": "Boarded Defense Submarine (Auto Water Breathing, Night Vision & Torpedoes underwater; Shift+Right-Click to pack)",
    }

    for fname, extra in (("zh_cn.json", {**entity_zh, **zh_extra}), ("en_us.json", {**entity_en, **en_extra})):
        path = RES / "assets/silence_turrets/lang" / fname
        data = json.loads(path.read_text(encoding="utf-8"))
        data.update(extra)
        write_json(path, data)
        print(f"Updated {fname}: now {len(data)} keys.")


if __name__ == "__main__":
    generate_loot_tables_and_tags()
    zh_adv, en_adv = generate_advancements()
    update_lang(zh_adv, en_adv)
