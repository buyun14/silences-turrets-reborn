#!/usr/bin/env python3
"""
Single-Source-of-Truth Docs-as-Code Generator for Silence's Turrets Reborn.

Parses Java definitions, NeoForge registrations/config, MC 26.4 recipes, and localization files
to generate zero-drift Markdown reference docs & update README/index stat anchors.

Usage:
  python3 scripts/generate_docs.py          # Generate/update all docs
  python3 scripts/generate_docs.py --check  # Verify docs match code (CI drift guard)
"""
import argparse
import glob
import json
import os
import re
import sys
from collections import Counter
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
COMMON_SRC = REPO / "common/src/main/java/com/silenceturrets"
NEOFORGE_SRC = REPO / "neoforge/src/main/java/com/silenceturrets/neoforge"
RES = REPO / "common/src/main/resources"
DOCS = REPO / "docs"
REF_DIR = DOCS / "reference"


VANILLA_ZH = {
    "minecraft:iron_ingot": "铁锭",
    "minecraft:iron_block": "铁块",
    "minecraft:gold_ingot": "金锭",
    "minecraft:gold_block": "金块",
    "minecraft:copper_ingot": "铜锭",
    "minecraft:copper_block": "铜块",
    "minecraft:diamond": "钻石",
    "minecraft:diamond_block": "钻石块",
    "minecraft:netherite_ingot": "下界合金锭",
    "minecraft:redstone": "红石",
    "minecraft:redstone_block": "红石块",
    "minecraft:glowstone_dust": "萤石粉",
    "minecraft:blaze_rod": "烈焰棒",
    "minecraft:blaze_powder": "烈焰粉",
    "minecraft:amethyst_shard": "紫水晶碎片",
    "minecraft:amethyst_block": "紫水晶块",
    "minecraft:blue_ice": "蓝冰",
    "minecraft:packed_ice": "浮冰",
    "minecraft:snow_block": "雪块",
    "minecraft:blackstone": "黑石",
    "minecraft:obsidian": "黑曜石",
    "minecraft:deepslate_bricks": "深板岩砖",
    "minecraft:nether_bricks": "下界砖",
    "minecraft:oak_log": "橡木原木",
    "minecraft:soul_lantern": "灵魂灯笼",
    "minecraft:soul_sand": "灵魂沙",
    "minecraft:lightning_rod": "避雷针",
    "minecraft:brewing_stand": "酿造台",
    "minecraft:ender_eye": "末影之眼",
    "minecraft:ender_pearl": "末影珍珠",
    "minecraft:slime_ball": "粘液球",
    "minecraft:gunpowder": "火药",
    "minecraft:tnt": "TNT",
    "minecraft:crossbow": "弩",
    "minecraft:bow": "弓",
    "minecraft:arrow": "箭",
    "minecraft:sugar": "糖",
    "minecraft:honey_bottle": "蜂蜜瓶",
    "minecraft:firework_rocket": "烟花火箭",
    "minecraft:prismarine_shard": "海晶碎片",
    "minecraft:emerald": "绿宝石",
    "minecraft:flint": "燧石",
    "minecraft:glass": "玻璃",
    "minecraft:stone": "石头",
    "minecraft:cobblestone": "圆石",
    "minecraft:dispenser": "发射器",
    "minecraft:piston": "活塞",
    "minecraft:hopper": "漏斗",
    "minecraft:observer": "侦测器",
    "minecraft:phantom_membrane": "幻翼膜",
    "minecraft:ghast_tear": "恶魂之泪",
    "minecraft:nether_star": "下界之星",
    "minecraft:magma_cream": "岩浆膏",
    "minecraft:fermented_spider_eye": "发酵蛛眼",
    "minecraft:spider_eye": "蜘蛛眼",
    "minecraft:wither_skeleton_skull": "凋灵骷髅头颅",
    "minecraft:breeze_rod": "旋风棒",
    "minecraft:wind_charge": "风弹",
    "minecraft:stone_bricks": "石砖",
    "minecraft:netherite_scrap": "下界合金碎片",
    "minecraft:oak_planks": "橡木木板",
    "minecraft:feather": "羽毛",
    "minecraft:smooth_stone": "平滑石头",
    "minecraft:redstone_torch": "红石火把",
    "minecraft:end_rod": "末地烛",
    "minecraft:crying_obsidian": "哭泣的黑曜石",
    "minecraft:comparator": "红石比较器",
    "minecraft:nether_wart": "下界疣",
    "minecraft:soul_torch": "灵魂火把",
    "minecraft:slime_block": "粘液块",
    "minecraft:magma_block": "岩浆块",
    "minecraft:quartz": "下界石英",
    "minecraft:prismarine_crystals": "海晶砂粒",
    "minecraft:lapis_lazuli": "青金石",
    "minecraft:lapis_block": "青金石块",
    "minecraft:iron_bars": "铁栏杆",
    "minecraft:iron_sword": "铁剑",
    "minecraft:shield": "盾牌",
}


def load_lang():
    zh = json.loads((RES / "assets/silence_turrets/lang/zh_cn.json").read_text(encoding="utf-8"))
    en = json.loads((RES / "assets/silence_turrets/lang/en_us.json").read_text(encoding="utf-8"))
    return zh, en


def localize_item_id(item_id: str, zh: dict) -> str:
    if item_id in VANILLA_ZH:
        return VANILLA_ZH[item_id]
    if item_id.startswith("silence_turrets:"):
        path = item_id.split(":", 1)[1]
        for prefix in ("item.silence_turrets.", "block.silence_turrets."):
            if prefix + path in zh:
                return zh[prefix + path].split("（")[0]
        return path
    return item_id.split(":", 1)[-1]


def load_recipes(zh: dict) -> dict:
    """Returns map of result_id -> formatted Chinese ingredient summary."""
    out = {}
    for fp in sorted(glob.glob(str(RES / "data/silence_turrets/recipe/*.json"))):
        data = json.loads(Path(fp).read_text(encoding="utf-8"))
        res = data.get("result", {})
        res_id = res.get("id")
        if not res_id:
            continue
        count = res.get("count", 1)
        counts = Counter()
        rtype = data.get("type", "")
        if rtype == "minecraft:crafting_shaped":
            key = data.get("key", {})
            for row in data.get("pattern", []):
                for ch in row:
                    if ch != " " and ch in key:
                        ing = key[ch]
                        ing_id = ing if isinstance(ing, str) else ing.get("item", str(ing))
                        counts[ing_id] += 1
        elif rtype == "minecraft:crafting_shapeless":
            for ing in data.get("ingredients", []):
                ing_id = ing if isinstance(ing, str) else ing.get("item", str(ing))
                counts[ing_id] += 1
        parts = [f"{localize_item_id(k, zh)}×{v}" if v > 1 else localize_item_id(k, zh)
                 for k, v in counts.most_common()]
        summary = " + ".join(parts)
        if count > 1:
            summary += f" *(产出×{count})*"
        out[res_id] = summary
    return out


def parse_turrets():
    src = (COMMON_SRC / "turret/data/TurretDefinitions.java").read_text(encoding="utf-8")
    turrets = []

    # 1. turret("id", TurretFaction.X, tier, hp, armor, dmg, maxDmg, cd, range, speed, BEHAVIOR_X, ...)
    pat_turret = re.compile(
        r'turret\(\s*"([^"]+)"\s*,\s*TurretFaction\.(\w+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)[fF]?\s*,\s*(\w+)'
    )
    for m in pat_turret.finditer(src):
        turrets.append({
            "id": m.group(1),
            "faction": m.group(2),
            "tier": int(m.group(3)),
            "hp": float(m.group(4)),
            "armor": float(m.group(5)),
            "dmg": float(m.group(6)),
            "max_dmg": float(m.group(7)),
            "cd": int(m.group(8)),
            "range": float(m.group(9)),
            "behavior": m.group(11),
            "kind": "friendly",
        })

    # 2. pylon("id", tier, hp, armor, range, transferBase, transferMult, ...)
    pat_pylon = re.compile(
        r'pylon\(\s*"([^"]+)"\s*,\s*(\d+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)'
    )
    for m in pat_pylon.finditer(src):
        turrets.append({
            "id": m.group(1),
            "faction": "SUPPORT",
            "tier": int(m.group(2)),
            "hp": float(m.group(3)),
            "armor": float(m.group(4)),
            "dmg": 0.0,
            "max_dmg": float(m.group(6)),
            "cd": 70,
            "range": float(m.group(5)),
            "behavior": "BEHAVIOR_HEALING_PYLON",
            "kind": "friendly",
            "heal_mult": float(m.group(7)),
        })

    # 3. register(new TurretDefinition(SilenceTurrets.id("..."), TurretFaction.X, tier, hp, armor, dmg, maxDmg, cd, range, speed, BEHAVIOR_X, ...))
    pat_reg = re.compile(
        r'register\(new TurretDefinition\(\s*SilenceTurrets\.id\("([^"]+)"\)\s*,\s*TurretFaction\.(\w+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)[fF]?\s*,\s*(\w+)',
        re.S,
    )
    for m in pat_reg.finditer(src):
        turrets.append({
            "id": m.group(1),
            "faction": m.group(2),
            "tier": int(m.group(3)),
            "hp": float(m.group(4)),
            "armor": float(m.group(5)),
            "dmg": float(m.group(6)),
            "max_dmg": float(m.group(7)),
            "cd": int(m.group(8)),
            "range": float(m.group(9)),
            "behavior": m.group(11),
            "kind": "friendly",
        })

    # 4. special("id", TurretFaction.X, tier, hp, armor, dmg, maxDmg, cd, range, speed, BEHAVIOR_X, ..., hostile, dummy)
    pat_special = re.compile(
        r'special\(\s*"([^"]+)"\s*,\s*TurretFaction\.(\w+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*,\s*([\d.]+)[fF]?\s*,\s*(\w+)\s*,\s*"[^"]+"\s*,\s*"[^"]+"\s*,\s*(true|false)\s*,\s*(true|false)',
        re.S,
    )
    for m in pat_special.finditer(src):
        turrets.append({
            "id": m.group(1),
            "faction": m.group(2),
            "tier": int(m.group(3)),
            "hp": float(m.group(4)),
            "armor": float(m.group(5)),
            "dmg": float(m.group(6)),
            "max_dmg": float(m.group(7)),
            "cd": int(m.group(8)),
            "range": float(m.group(9)),
            "behavior": m.group(11),
            "kind": "hostile" if m.group(12) == "true" else "dummy",
        })
    return turrets


def parse_modules_and_armors():
    src = (NEOFORGE_SRC / "SilenceTurretsNeoForge.java").read_text(encoding="utf-8")
    modules = []
    pat_mod = re.compile(
        r'ITEMS\.registerItem\("([^"]+)"\s*,\s*p\s*->\s*new TurretModuleItem\(ITurretModule\.SlotKind\.(\w+)\s*,\s*b\s*->\s*(\{[^}]+\}|.+?),\s*(true|false)\s*,\s*p\)\)',
        re.S,
    )
    for m in pat_mod.finditer(src):
        modules.append({
            "id": m.group(1),
            "slot": m.group(2),
            "body": " ".join(m.group(3).split()),
            "shield": m.group(4) == "true",
        })

    armors = []
    pat_armor = re.compile(
        r'ITEMS\.registerItem\("([^"]+)"\s*,\s*p\s*->\s*new TurretArmorItem\(([\d.]+)\s*,\s*(true|false)\s*,\s*b\s*->\s*(\{[^}]*\}|[^,]+),\s*p\)\)',
        re.S,
    )
    for m in pat_armor.finditer(src):
        armors.append({
            "id": m.group(1),
            "prot": float(m.group(2)),
            "socket": m.group(3) == "true",
            "body": " ".join(m.group(4).split()),
        })
    return modules, armors


def summarize_modifier_body(body: str) -> str:
    effects = []
    for k, label, pct in [
        ("additiveDamage", "伤害", True),
        ("additiveSpeed", "攻速", True),
        ("bonusRange", "射程", False),
        ("bonusKnockback", "击退", False),
        ("pierce", "穿透", False),
        ("burstShots", "连发", False),
        ("lifesteal", "吸血", False),
        ("explosiveRatio", "爆裂溅射", True),
        ("spikeDamage", "近战反伤", False),
        ("slimeKnockback", "受击击退", False),
        ("killMultiplier", "击杀计数", False),
        ("largeFireworksBonus", "大型烟花威力", False),
        ("paralysisBonus", "麻痹增幅", True),
        ("lightningChainCount", "闪电链跳数", False),
        ("acidRampBonus", "酸蚀叠伤增速", True),
        ("acidCapBonus", "酸蚀上限", True),
        ("plagueLevel", "瘟疫等级", False),
        ("drivingCore3Count", "黑洞协同", False),
    ]:
        for m in re.finditer(rf'b\.{k}\s*([+-])=\s*([\d.]+)', body):
            sign, val = m.group(1), float(m.group(2))
            effects.append(f"{label}{sign}{val * 100:.0f}%" if pct else f"{label}{sign}{val:g}")
    for k, label in [("multDamage", "最终伤害"), ("multSpeed", "最终攻速")]:
        for m in re.finditer(rf'b\.{k}\s*\*=\s*([\d.]+)', body):
            effects.append(f"{label}×{float(m.group(1)):g}")
    if "b.multishot = true" in body:
        effects.append("多重射击 (+2 散射 / 地狱塔多射线)")
    if "b.energyShield = true" in body:
        effects.append("可充能能量护盾 (吸收伤害)")
    if "b.cryoInferno = true" in body:
        effects.append("寒冰地狱塔 / 冰川天鹰完全转化")
    if "b.arcanePrism = true" in body:
        effects.append("奥术畸变质变 (紫水晶炮变羊/7.5格回溯，通用12%微回溯)")
    if "b.thermalCore = true" in body:
        effects.append("热熔过载质变 (冰雪炮→蒸汽迫击炮，烟花→集束凝固汽油弹)")
    if "b.swarmHive = true" in body:
        effects.append("追踪蜂巢质变 (风之弩/飞镖→追踪蜂群，噬魂弩→双魂溅射)")
    if "b.fireSeconds" in body:
        m = re.search(r'b\.fireSeconds\s*\+=\s*(\d+)', body)
        if m:
            effects.append(f"点燃+{m.group(1)}s")
    if "b.dryIceLevel" in body:
        effects.append("干冰减速/冻伤 (可触发寒冰地狱塔)")
    if "b.spreadDegrees" in body:
        m = re.search(r'b\.spreadDegrees\s*\+=\s*([\d.]+)', body)
        if m:
            effects.append(f"散布+{float(m.group(1)):g}°")
    if "b.techDropMultiplier" in body:
        m = re.search(r'techDropMultiplier,\s*([\d.]+)', body)
        if m:
            effects.append(f"科技掉落×{m.group(1)}")
    return "、".join(effects) if effects else "基础防护"


def parse_config():
    src = (NEOFORGE_SRC / "config/NeoForgeTurretConfig.java").read_text(encoding="utf-8")
    entries = []
    section = "general"
    for line in src.splitlines():
        mp = re.search(r'\.push\("([^"]+)"\)', line)
        if mp:
            section = mp.group(1)
        mc = re.search(r'b\.comment\("([^"]+)"\)', line)
        if mc and ".push(" not in line:
            last_comment = mc.group(1)
        md = re.search(r'\.define(?:InRange)?\("([^"]+)"\s*,\s*([^)]+)\)', line)
        if md:
            key = md.group(1)
            args = [a.strip() for a in md.group(2).split(",")]
            default = args[0]
            rng = f"`{args[1]}` ~ `{args[2]}`" if len(args) >= 3 else "boolean"
            entries.append((section, key, default, rng, last_comment))
    return entries


def build_turrets_md(turrets, zh, recipes) -> str:
    faction_titles = [
        ("DRIVING", "驱动 / 机械阵营 (`driving`)"),
        ("ELECTRIC", "电弧 / 等离子阵营 (`electric`)"),
        ("ACID", "酸蚀阵营 (`acid`)"),
        ("NETHER", "下界 / 灵魂阵营 (`nether`)"),
        ("SUPPORT", "支援与光环阵营 (`support`)"),
    ]
    lines = [
        "# 全炮台数值与配方图鉴（自动生成）",
        "",
        "> 本文档由 `scripts/generate_docs.py` 直接解析 `TurretDefinitions.java`、`recipe/*.json` 与本地化文件自动生成，与代码保持 100% 同步。",
        "",
    ]

    friendly = [t for t in turrets if t["kind"] == "friendly"]
    for fkey, ftitle in faction_titles:
        group = [t for t in friendly if t["faction"] == fkey]
        lines += [
            f"## {ftitle}（共 {len(group)} 座）",
            "",
            "| 炮台名称 | ID | 等级 | HP | 护甲 | 基础伤害（峰值） | 冷却 (t) | 射程 | 生存合成配方 |",
            "| :--- | :--- | :-: | :-: | :-: | :-: | :-: | :-: | :--- |",
        ]
        for t in group:
            name = zh.get(f"turret.silence_turrets.{t['id']}", t["id"])
            dmg_str = (
                f"治疗池 {t['max_dmg']:g} (×{t['heal_mult']:g})"
                if "heal_mult" in t
                else (f"{t['dmg']:g} → **{t['max_dmg']:g}**" if t["max_dmg"] > t["dmg"] else f"{t['dmg']:g}")
            )
            recipe = recipes.get(f"silence_turrets:{t['id']}_placer", "工作站 / 特殊获取")
            icon_html = f'<img class="ing-icon" src="../../assets/icons/turrets/{t["id"]}.png" alt=""> '
            lines.append(
                f"| {icon_html}[**{name}**](../turrets/{t['id']}.md) | `{t['id']}` | T{t['tier']} | {t['hp']:g} | {t['armor']:g} | {dmg_str} | {t['cd']} | {t['range']:g} | {recipe} |"
            )
        lines.append("")

    specials = [t for t in turrets if t["kind"] != "friendly"]
    lines += [
        f"## 野外敌对改装炮台与测试木桩（共 {len(specials)} 座）",
        "",
        "| 名称 | ID | 类型 | HP | 护甲 | 伤害 | 冷却 (t) | 射程 |",
        "| :--- | :--- | :-: | :-: | :-: | :-: | :-: | :-: |",
    ]
    for t in specials:
        name = zh.get(f"turret.silence_turrets.{t['id']}", t["id"])
        kind_zh = "敌对改装" if t["kind"] == "hostile" else "DPS 测试木桩"
        icon_html = f'<img class="ing-icon" src="../../assets/icons/turrets/{t["id"]}.png" alt=""> '
        lines.append(
            f"| {icon_html}[**{name}**](../turrets/{t['id']}.md) | `{t['id']}` | {kind_zh} | {t['hp']:g} | {t['armor']:g} | {t['dmg']:g} | {t['cd']} | {t['range']:g} |"
        )
    lines.append("")
    return "\n".join(lines)


def build_modules_md(modules, armors, zh, recipes, site) -> str:
    lines = [
        "# 配件芯片、护甲与功能方块图鉴（自动生成）",
        "",
        "> 本文档由 `scripts/generate_docs.py` 直接解析 `SilenceTurretsNeoForge.java` 与 `recipe/*.json` 自动生成。",
        "",
        f"## 1. 计数器与芯片模组（共 {len(modules)} 种）",
        "",
        "| 名称 | ID | 槽位 | 实时属性加成 | 合成配方 / 获取方式 |",
        "| :--- | :--- | :-: | :--- | :--- |",
    ]
    for m in modules:
        name = zh.get(f"item.silence_turrets.{m['id']}", m["id"])
        ic = site.item_icon(f"silence_turrets:{m['id']}", False)
        icon_html = f'<img class="ing-icon" src="../../{ic}" alt=""> ' if ic else ""
        slot = "计数槽" if m["slot"] == "COUNTER" else "配件/弹性槽"
        eff = summarize_modifier_body(m["body"])
        rec = recipes.get(f"silence_turrets:{m['id']}", "售货机 / 杂货铺 / 敌对掉落")
        lines.append(f"| {icon_html}**{name}** | `{m['id']}` | {slot} | {eff} | {rec} |")

    lines += [
        "",
        f"## 2. 炮台护甲（共 {len(armors)} 种）",
        "",
        "| 名称 | ID | 减伤 | 额外效果 | 合成 / 实验室路线 |",
        "| :--- | :--- | :-: | :--- | :--- |",
    ]
    for a in armors:
        name = zh.get(f"item.silence_turrets.{a['id']}", a["id"])
        ic = site.item_icon(f"silence_turrets:{a['id']}", False)
        icon_html = f'<img class="ing-icon" src="../../{ic}" alt=""> ' if ic else ""
        eff = summarize_modifier_body(a["body"])
        rec = recipes.get(f"silence_turrets:{a['id']}", "高级实验室合成")
        lines.append(f"| {icon_html}**{name}** | `{a['id']}` | {a['prot']*100:.0f}% | {eff} | {rec} |")

    lines += [
        "",
        "## 3. 元素增幅柱（PvZ 火炬树桩式独立方块，共 4 种）",
        "",
        "| 名称 | ID | 合成配方 |",
        "| :--- | :--- | :--- |",
    ]
    for cid in ("blaze_catalyst", "soul_catalyst", "volt_catalyst", "frost_catalyst"):
        name = zh.get(f"block.silence_turrets.{cid}", cid)
        rec = recipes.get(f"silence_turrets:{cid}", "-")
        lines.append(f"| **{name}** | `{cid}` | {rec} |")
    lines += [
        "",
        "## 4. 战术地面陷阱方块（PvZ / CoC 灵感，共 2 种）",
        "",
        "| 名称 | ID | 合成配方 |",
        "| :--- | :--- | :--- |",
    ]
    for tid in ("tactical_landmine", "spring_trap_pad"):
        name = zh.get(f"block.silence_turrets.{tid}", tid)
        rec = recipes.get(f"silence_turrets:{tid}", "-")
        lines.append(f"| **{name}** | `{tid}` | {rec} |")
    lines.append("")
    return "\n".join(lines)


def build_config_md(cfg_entries) -> str:
    lines = [
        "# 服务端同步配置参考（自动生成）",
        "",
        "> 自动解析自 `NeoForgeTurretConfig.java`（文件位于 `config/silence_turrets-synced.toml`）。",
        "",
        "| 分组 | 配置键 | 默认值 | 取值范围 | 说明 |",
        "| :--- | :--- | :-: | :-: | :--- |",
    ]
    for sec, key, default, rng, comment in cfg_entries:
        lines.append(f"| `[{sec}]` | `{key}` | `{default}` | {rng} | {comment} |")
    lines.append("")
    return "\n".join(lines)


def build_stats_badge_block(turrets, modules, armors, recipes, zh) -> str:
    friendly_cnt = sum(1 for t in turrets if t["kind"] == "friendly")
    hostile_cnt = sum(1 for t in turrets if t["kind"] == "hostile")
    custom_3d = len(glob.glob(str(RES / "assets/silence_turrets/models/custom/*.json")))
    loot_cnt = len(glob.glob(str(RES / "data/silence_turrets/loot_table/**/*.json"), recursive=True))
    adv_cnt = len(glob.glob(str(RES / "data/silence_turrets/advancement/**/*.json"), recursive=True))
    return (
        f"<!-- AUTO-GEN:STATS:START -->\n"
        f"- **全量实时内容统计** *(由 `scripts/generate_docs.py` 自动同步)*：**{friendly_cnt} 座**友方炮台 + **{hostile_cnt} 座**敌对改装炮台 + **1 座** DPS 测试木桩 + **4 种** 3D 元素增幅场发生器 + **2 座**方块炮台 + **2 座** 3D 综合战术工作站；**{len(recipes)} 份** MC 26.4 合成配方、**{len(modules)} 种**计数器与芯片模组、**{len(armors)} 种**炮台护甲、**10 种**重构状态效果、**{custom_3d} 套** 3D 放置器模型、**{loot_cnt} 份**方块掉落表、**{adv_cnt} 节点**进度树与 **{len(zh)} 项**完整中英双语本地化。\n"
        f"<!-- AUTO-GEN:STATS:END -->"
    )


def replace_autogen_block(text: str, new_block: str) -> str:
    pat = re.compile(r"<!-- AUTO-GEN:STATS:START -->.*?<!-- AUTO-GEN:STATS:END -->", re.S)
    if pat.search(text):
        return pat.sub(new_block, text, count=1)
    return text


def sync_file(path: Path, content: str, check: bool, drifted: list):
    existing = path.read_text(encoding="utf-8") if path.exists() else None
    if existing != content:
        if check:
            drifted.append(str(path.relative_to(REPO)))
        else:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_text(content, encoding="utf-8")


def verify_coverage(turrets, modules, armors) -> list[str]:
    """Verifies 100% turret page/icon/JSON coverage and module/armor JSON coverage."""
    gaps = []
    turrets_json_path = DOCS / "data/turrets.json"
    if not turrets_json_path.exists():
        gaps.append("docs/data/turrets.json missing")
        tj_ids = set()
    else:
        tj_ids = {t["id"] for t in json.loads(turrets_json_path.read_text(encoding="utf-8")).get("turrets", [])}

    modules_json_path = DOCS / "data/modules.json"
    if not modules_json_path.exists():
        gaps.append("docs/data/modules.json missing")
        mj_ids, aj_ids = set(), set()
    else:
        mj_data = json.loads(modules_json_path.read_text(encoding="utf-8"))
        mj_ids = {m["id"] for m in mj_data.get("modules", [])}
        aj_ids = {a["id"] for a in mj_data.get("armors", [])}

    for t in turrets:
        tid = t["id"]
        if not (DOCS / "turrets" / f"{tid}.md").exists():
            gaps.append(f"docs/turrets/{tid}.md missing")
        if not (DOCS / "assets/icons/turrets" / f"{tid}.png").exists():
            gaps.append(f"docs/assets/icons/turrets/{tid}.png missing")
        if tid not in tj_ids:
            gaps.append(f"docs/data/turrets.json missing {tid}")

    for m in modules:
        if m["id"] not in mj_ids:
            gaps.append(f"docs/data/modules.json missing module {m['id']}")
    for a in armors:
        if a["id"] not in aj_ids:
            gaps.append(f"docs/data/modules.json missing armor {a['id']}")
    return gaps


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true", help="Fail if generated docs are out of sync")
    parser.add_argument("--verify-coverage", action="store_true", help="Verify every turret has page, icon, and JSON entry")
    args = parser.parse_args()

    zh, en = load_lang()
    recipes = load_recipes(zh)
    turrets = parse_turrets()
    modules, armors = parse_modules_and_armors()
    cfg_entries = parse_config()

    drifted = []
    import docgen_site
    site = docgen_site.Site(REPO, RES, DOCS, zh, en, localize_item_id)
    missing_icons = site.sync(turrets, modules, armors, summarize_modifier_body, args.check, drifted, sync_file)
    if missing_icons:
        print("MISSING WIKI ICONS:", *missing_icons, sep="\n  - ")

    sync_file(REF_DIR / "turrets.md", build_turrets_md(turrets, zh, recipes), args.check, drifted)
    sync_file(REF_DIR / "modules_and_blocks.md", build_modules_md(modules, armors, zh, recipes, site), args.check, drifted)
    sync_file(REF_DIR / "config.md", build_config_md(cfg_entries), args.check, drifted)

    stats_block = build_stats_badge_block(turrets, modules, armors, recipes, zh)
    for target in (REPO / "README.md", DOCS / "index.md"):
        if target.exists():
            orig = target.read_text(encoding="utf-8")
            updated = replace_autogen_block(orig, stats_block)
            sync_file(target, updated, args.check, drifted)

    if args.check:
        if drifted:
            print("DOCS DRIFT DETECTED! Run `python3 scripts/generate_docs.py` to update:")
            for d in drifted:
                print(f"  - {d}")
            sys.exit(1)
        print("DOCS CHECK PASSED: All generated references and stats anchors are 100% in sync with code.")
    else:
        print(f"Generated docs synced: {len(turrets)} turrets, {len(modules)} modules, {len(armors)} armors, {len(recipes)} recipes, {len(cfg_entries)} configs.")

    if args.verify_coverage:
        gaps = verify_coverage(turrets, modules, armors)
        if gaps:
            print("COVERAGE CHECK FAILED:")
            for g in gaps:
                print(f"  - {g}")
            sys.exit(1)
        print(f"COVERAGE CHECK PASSED: {len(turrets)}/{len(turrets)} turrets, {len(modules)} modules, {len(armors)} armors verified.")


if __name__ == "__main__":
    main()
