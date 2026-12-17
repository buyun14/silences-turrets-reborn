#!/usr/bin/env python3
"""
Wiki page / icon / JSON generation for Silence's Turrets Reborn (docs-as-code).

Imported by scripts/generate_docs.py. Everything produced here is derived from game source
(TurretDefinitions, recipes, lang, models, textures) so CI can run it in --check mode
with zero third-party packages (Pillow is imported lazily only when writing icons).
Hand-written flavour text lives in `docs_notes/<turret_id>.md` and is merged into the page.
"""
import glob
import json
import re
from collections import Counter, defaultdict
from pathlib import Path

import docgen_render

FACTIONS = {
    "DRIVING": ("驱动 / 机械", "driving", "Driving / Mechanical"),
    "ELECTRIC": ("电弧 / 等离子", "electric", "Electric / Plasma"),
    "ACID": ("酸蚀", "acid", "Acid"),
    "NETHER": ("下界 / 灵魂", "nether", "Nether / Soul"),
    "SUPPORT": ("支援 / 光环", "support", "Support / Aura"),
}
KIND_ZH = {"friendly": "友方炮台", "hostile": "敌对改装", "dummy": "DPS 测试木桩"}


def _synergy_chips(t: dict) -> list[str]:
    """Derives verified special chip / module synergies for a turret from its ID and behavior."""
    tid = t["id"]
    beh = t.get("behavior", "")
    tips = []
    if tid.startswith("hellraiser_") or beh == "BEHAVIOR_INFERNO":
        tips.append("**极寒棱镜 / 干冰芯片** → 转化为「寒冰地狱塔」（冰蓝射线 + 冻伤减速）")
        tips.append("**多重射击芯片** → 多目标模式射线数 +2（最高 8 目标）")
    if tid.startswith("eagle_artillery") or beh == "BEHAVIOR_EAGLE":
        tips.append("**极寒棱镜 / 干冰芯片** → 转化为「冰川天鹰」（冰川轰炸 + 冻伤）")
    if tid == "amethyst_cannon" or beh == "BEHAVIOR_AMETHYST":
        tips.append("**奥术畸变棱镜** → 命中可触发发光变羊缴械或 7.5 格空间回溯")
    if tid.startswith("ice_cannon_") or beh == "BEHAVIOR_ICE_CANNON":
        tips.append("**热熔过载核** → 质变为高压蒸汽迫击炮（高击退 + 蒸汽致盲）")
    if tid == "firework_launcher" or beh == "BEHAVIOR_FIREWORK":
        tips.append("**热熔过载核** → 质变为集束凝固汽油弹")
    if tid.startswith(("hurricane_ballista_", "dart_launcher_", "giant_dart_launcher_")):
        tips.append("**追踪蜂巢芯片** → 发射追踪蜂群微弹")
    if tid.startswith("soul_ballista_"):
        tips.append("**追踪蜂巢芯片** → 触发双倍溅射俘获之魂")
    if tid == "black_hole_generator":
        tips.append("**驱动核心 (3级)** → 黑洞奇点协同增幅")
    if tid == "alchemist_brew_tower":
        tips.append("**多重射击芯片** → 狂暴药水同时覆盖炮台数 3 → 4 座")
    if tid == "spike_factory":
        tips.append("**爆裂 / 点燃 / 干冰 / 酸蚀芯片** → 直接质变地面尖刺堆属性")
    return tips


class Site:
    def __init__(self, repo: Path, res: Path, docs: Path, zh: dict, en: dict, localize):
        self.repo, self.res, self.docs = repo, res, docs
        self.zh, self.en, self.localize = zh, en, localize
        self.assets = res / "assets/silence_turrets"
        self.icon_dir = docs / "assets/icons"
        self.notes_dir = repo / "docs_notes"
        self.expected_icons: list[Path] = []

    # ------------------------------------------------------------------ recipes
    def load_recipes_struct(self) -> dict:
        out = {}
        for fp in sorted(glob.glob(str(self.res / "data/silence_turrets/recipe/*.json"))):
            data = json.loads(Path(fp).read_text(encoding="utf-8"))
            res = data.get("result", {})
            rid = res.get("id")
            if not rid:
                continue
            counts = Counter()
            rtype = data.get("type", "")
            if rtype == "minecraft:crafting_shaped":
                key = data.get("key", {})
                for row in data.get("pattern", []):
                    for ch in row:
                        if ch != " " and ch in key:
                            ing = key[ch]
                            counts[ing if isinstance(ing, str) else ing.get("item", str(ing))] += 1
            elif rtype == "minecraft:crafting_shapeless":
                for ing in data.get("ingredients", []):
                    counts[ing if isinstance(ing, str) else ing.get("item", str(ing))] += 1
            out[rid] = {"count": res.get("count", 1), "ingredients": counts.most_common()}
        return out

    # -------------------------------------------------------------------- icons
    def _upscale(self, src: Path, dst: Path, factor: int):
        from PIL import Image

        img = Image.open(src).convert("RGBA")
        img = img.resize((img.width * factor, img.height * factor), Image.NEAREST)
        dst.parent.mkdir(parents=True, exist_ok=True)
        img.save(dst, optimize=True)

    def turret_icon(self, tid: str, write: bool) -> str:
        """Ensures docs/assets/icons/turrets/<id>.png exists; returns docs-relative path."""
        dst = self.icon_dir / "turrets" / f"{tid}.png"
        if dst not in self.expected_icons:
            self.expected_icons.append(dst)
        if write:
            placer = self.assets / f"models/item/{tid}_placer.json"
            flat = self.assets / f"textures/item/{tid}_placer.png"
            img = None
            if placer.exists():
                pj = json.loads(placer.read_text(encoding="utf-8"))
                parent = pj.get("parent", "")
                if "custom/" in parent:
                    model = self.assets / f"models/custom/{parent.split('/')[-1]}.json"
                    if model.exists():
                        img = docgen_render.render_model(model, pj.get("textures", {}), self.assets / "textures")
            if img is not None:
                dst.parent.mkdir(parents=True, exist_ok=True)
                img.save(dst, optimize=True)
            elif flat.exists():
                self._upscale(flat, dst, 8)
        return f"assets/icons/turrets/{tid}.png"

    def item_icon(self, item_id: str, write: bool):
        """Icon for a mod item id like 'silence_turrets:driving_core_1'; None for vanilla / unknown."""
        if not item_id.startswith("silence_turrets:"):
            return None
        path = item_id.split(":", 1)[1]
        if path.endswith("_placer"):
            tid = path[: -len("_placer")]
            if (self.icon_dir / "turrets" / f"{tid}.png").exists():
                return f"assets/icons/turrets/{tid}.png"
        src = self.assets / f"textures/item/{path}.png"
        if not src.exists():
            return None
        dst = self.icon_dir / "items" / f"{path}.png"
        if dst not in self.expected_icons:
            self.expected_icons.append(dst)
        if write:
            self._upscale(src, dst, 4)
        return f"assets/icons/items/{path}.png"

    # ------------------------------------------------------------------- helpers
    def name(self, tid: str) -> str:
        return self.zh.get(f"turret.silence_turrets.{tid}", tid)

    def name_en(self, tid: str) -> str:
        return self.en.get(f"turret.silence_turrets.{tid}", tid)

    @staticmethod
    def chain_base(tid: str) -> str:
        return re.sub(r"_level\d+$", "", tid)

    def dps(self, t) -> float:
        peak = t["max_dmg"] if t["max_dmg"] > 0 else t["dmg"]
        return peak * 20.0 / t["cd"] if t["cd"] else 0.0

    def note(self, tid: str) -> str:
        p = self.notes_dir / f"{tid}.md"
        return p.read_text(encoding="utf-8").strip() + "\n" if p.exists() else ""

    # --------------------------------------------------------------------- pages
    def build_turret_page(self, t, turrets, recipes, used_in, write_icons) -> str:
        tid = t["id"]
        fz, fcls, _ = FACTIONS.get(t["faction"], (t["faction"], t["faction"].lower(), t["faction"]))
        icon = self.turret_icon(tid, write_icons)
        name = self.name(tid)
        dmg = (f"{t['dmg']:g} → {t['max_dmg']:g}" if t["max_dmg"] > t["dmg"] else f"{t['dmg']:g}")
        if "heal_mult" in t:
            dmg = f"治疗池 {t['max_dmg']:g} (×{t['heal_mult']:g})"
        stats = [
            ("生命", f"{t['hp']:g}"),
            ("护甲", f"{t['armor']:g}"),
            ("伤害", dmg),
            ("冷却", f"{t['cd']} t · {t['cd'] / 20:.2f}s"),
            ("射程", f"{t['range']:g} 格"),
            ("峰值 DPS≈", f"{self.dps(t):.1f}" if t["dmg"] or t["max_dmg"] else "—"),
        ]
        lines = [
            "---",
            f"title: {name}",
            "tags:",
            f"  - {fz}",
            f"  - T{t['tier']}",
            "---",
            "",
            f'# <img class="title-icon" src="../../{icon}" alt="{name}"> {name}',
            "",
            f'<span class="badge faction-{fcls}">{fz}</span> <span class="badge">T{t["tier"]}</span> '
            f'<span class="badge">{KIND_ZH[t["kind"]]}</span> <span class="badge id">{tid}</span>',
            "",
            f"*English: {self.name_en(tid)}*",
            "",
            '<div class="turret-hero">',
            f'<img class="hero-icon" src="../../{icon}" alt="{name}">',
            '<div class="stat-grid">',
        ]
        for label, val in stats:
            lines.append(f'<div class="stat"><span>{label}</span><b>{val}</b></div>')
        lines += ["</div>", "</div>", ""]

        base = self.chain_base(tid)
        chain = sorted(
            (x for x in turrets if x["kind"] == "friendly" and self.chain_base(x["id"]) == base
             and x["faction"] == t["faction"]),
            key=lambda x: (x["tier"], x["id"]),
        )
        if len(chain) > 1:
            lines += ["## 升级链", "", '<div class="chain">']
            for i, c in enumerate(chain):
                cls = "chain-node current" if c["id"] == tid else "chain-node"
                ci = self.turret_icon(c["id"], write_icons)
                lines.append(
                    f'<a class="{cls}" href="../{c["id"]}/"><img src="../../{ci}" alt=""><span>{self.name(c["id"])}</span>'
                    f'<small>T{c["tier"]}</small></a>'
                )
                if i < len(chain) - 1:
                    lines.append('<span class="chain-arrow">→</span>')
            lines += ["</div>", ""]

        lines += ["## 合成配方", ""]
        rec = recipes.get(f"silence_turrets:{tid}_placer")
        if rec:
            lines += ["| 材料 | 数量 |", "| :-- | :-: |"]
            for ing, n in rec["ingredients"]:
                ic = self.item_icon(ing, write_icons)
                label = self.localize(ing, self.zh)
                cell = f'<img class="ing-icon" src="../../{ic}" alt=""> {label}' if ic else label
                lines.append(f"| {cell} | ×{n} |")
            if rec["count"] > 1:
                lines.append(f"\n*一次合成产出 ×{rec['count']}*")
        else:
            lines.append(
                "无工作台配方，通过工作站 / 特殊途径获取。"
                if t["kind"] == "friendly"
                else "不可合成。"
            )
        lines.append("")

        outs = used_in.get(f"silence_turrets:{tid}_placer", [])
        if outs:
            lines += ["## 可用于合成", ""]
            for rid in outs:
                rtid = rid.split(":", 1)[1].removesuffix("_placer")
                if any(x["id"] == rtid for x in turrets):
                    lines.append(f"- [{self.name(rtid)}]({rtid}.md)")
                else:
                    lines.append(f"- {self.localize(rid, self.zh)}")
            lines.append("")

        if t["kind"] == "friendly":
            lines += [
                "## 配件槽位与推荐芯片",
                "",
                "| 槽位 | 适配物品 | 说明 |",
                "| :-: | :-- | :-- |",
                "| 槽位 1 | 计数器 | 累计击杀并解锁核心升级条件与全局科技 |",
                "| 槽位 2 | 芯片 / 模块 | 任意攻击、射速、射程、元素或质变芯片 |",
                "| 槽位 3 | 芯片 / 模块 | 允许与槽位 2 叠加同类芯片 |",
                "| 槽位 4 | 炮台护甲 / 芯片 | 弹性槽：装护甲减伤，或装第 3 枚芯片极限输出 |",
                "",
            ]
            synergies = _synergy_chips(t)
            if synergies:
                lines += ['!!! tip "专属质变 / 协同推荐"']
                for tip in synergies:
                    lines.append(f"    - {tip}")
                lines.append("")
            lines.append("完整芯片与护甲列表见 [配件、护甲与功能方块](../reference/modules_and_blocks.md)。\n")

        note = self.note(tid)
        if note:
            lines += [note, ""]

        peers = [
            x for x in turrets
            if x["faction"] == t["faction"] and x["kind"] == "friendly"
            and x["id"] != tid and self.chain_base(x["id"]) != base
        ]
        if t["kind"] == "friendly":
            lines += [
                f"## 同阵营炮台（{fz}）",
                "",
                " · ".join(f"[{self.name(x['id'])}]({x['id']}.md)" for x in peers[:12]),
                "",
            ]
        lines += ["---", "", "> 本页数值由 `scripts/generate_docs.py` 自动生成；战术笔记来自 `docs_notes/`。", ""]
        return "\n".join(lines)

    def build_turret_index(self, turrets, write_icons) -> str:
        lines = [
            "---",
            "title: 炮台图鉴",
            "---",
            "",
            "# 炮台图鉴",
            "",
            f"共收录 **{len(turrets)}** 座炮台（含敌对改装与测试木桩）。支持按阵营、等级、关键词实时筛选、按 DPS/射程/生命排序，并可勾选 **2–4 座炮台并排对比**。",
            "",
            '<div id="turret-explorer" data-json="../data/turrets.json" data-icon-prefix="../assets/icons/turrets/"></div>',
            "",
            "---",
            "",
        ]
        for fkey, (fz, fcls, _) in FACTIONS.items():
            group = [t for t in turrets if t["faction"] == fkey]
            if not group:
                continue
            lines += [f"## {fz}（{len(group)}） {{: #{fcls} }}", "", '<div class="turret-grid">']
            for t in sorted(group, key=lambda x: (x["kind"] != "friendly", self.chain_base(x["id"]), x["tier"])):
                ic = self.turret_icon(t["id"], write_icons)
                lines.append(
                    f'<a class="turret-card faction-{fcls}" href="{t["id"]}/">'
                    f'<img src="../{ic}" alt=""><span>{self.name(t["id"])}</span><small>T{t["tier"]}</small></a>'
                )
            lines += ["</div>", ""]
        return "\n".join(lines)

    def build_turrets_json(self, turrets, recipes) -> str:
        out = []
        for t in turrets:
            rec = recipes.get(f"silence_turrets:{t['id']}_placer")
            out.append({
                "id": t["id"],
                "name_zh": self.name(t["id"]),
                "name_en": self.name_en(t["id"]),
                "faction": t["faction"].lower(),
                "faction_zh": FACTIONS.get(t["faction"], (t["faction"],))[0],
                "kind": t["kind"],
                "tier": t["tier"],
                "hp": t["hp"],
                "armor": t["armor"],
                "damage": t["dmg"],
                "damage_max": t["max_dmg"],
                "cooldown_ticks": t["cd"],
                "range": t["range"],
                "dps_estimate": round(self.dps(t), 2),
                "behavior": t["behavior"],
                "page": f"turrets/{t['id']}/",
                "recipe": [{"item": i, "count": n} for i, n in rec["ingredients"]] if rec else [],
            })
        return json.dumps({"schema": 1, "turrets": out}, ensure_ascii=False, indent=2) + "\n"

    def build_modules_json(self, modules, armors, summarize_fn, recipes) -> str:
        mod_list = []
        for m in modules:
            rec = recipes.get(f"silence_turrets:{m['id']}")
            mod_list.append({
                "id": m["id"],
                "name_zh": self.zh.get(f"item.silence_turrets.{m['id']}", m["id"]),
                "name_en": self.en.get(f"item.silence_turrets.{m['id']}", m["id"]),
                "slot": m["slot"].lower(),
                "energy_shield": m["shield"],
                "summary_zh": summarize_fn(m["body"]),
                "recipe": [{"item": i, "count": n} for i, n in rec["ingredients"]] if rec else [],
            })
        armor_list = []
        for a in armors:
            rec = recipes.get(f"silence_turrets:{a['id']}")
            armor_list.append({
                "id": a["id"],
                "name_zh": self.zh.get(f"item.silence_turrets.{a['id']}", a["id"]),
                "name_en": self.en.get(f"item.silence_turrets.{a['id']}", a["id"]),
                "protection": a["prot"],
                "socket": a["socket"],
                "summary_zh": summarize_fn(a["body"]),
                "recipe": [{"item": i, "count": n} for i, n in rec["ingredients"]] if rec else [],
            })
        return json.dumps({"schema": 1, "modules": mod_list, "armors": armor_list}, ensure_ascii=False, indent=2) + "\n"

    # ----------------------------------------------------------------- orchestrate
    def sync(self, turrets, modules, armors, summarize_fn, check: bool, drifted: list, sync_file) -> list:
        write_icons = not check
        recipes = self.load_recipes_struct()
        used_in = defaultdict(list)
        for rid, r in recipes.items():
            for ing, _ in r["ingredients"]:
                used_in[ing].append(rid)
        for t in turrets:
            self.turret_icon(t["id"], write_icons)
        for m in modules:
            self.item_icon(f"silence_turrets:{m['id']}", write_icons)
        for a in armors:
            self.item_icon(f"silence_turrets:{a['id']}", write_icons)
        for t in turrets:
            sync_file(
                self.docs / "turrets" / f"{t['id']}.md",
                self.build_turret_page(t, turrets, recipes, used_in, write_icons),
                check,
                drifted,
            )
        sync_file(self.docs / "turrets/index.md", self.build_turret_index(turrets, write_icons), check, drifted)
        sync_file(self.docs / "data/turrets.json", self.build_turrets_json(turrets, recipes), check, drifted)
        sync_file(
            self.docs / "data/modules.json",
            self.build_modules_json(modules, armors, summarize_fn, recipes),
            check,
            drifted,
        )
        missing = [str(p.relative_to(self.repo)) for p in self.expected_icons if not p.exists()]
        for m in missing:
            drifted.append(m)
        return missing
