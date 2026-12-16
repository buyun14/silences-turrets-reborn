#!/usr/bin/env python3
"""
Procedural Blockbench-grade Voxel Model, Pixel-Art Material Atlas, Emissive Glowmask,
and Synced 3D Item Model Generator for Silence's Turrets Reborn.

Guarantees:
- 100% original procedural pixel-art shading (night-slate outlines, 3-step bevels, rivets,
  recessed muzzle bores, hazard stripes, wood grain, energy cores).
- Shelf-packed 128x128 UV atlases with zero overlap and mathematically guaranteed UV in [0, 16]
  for MC 1.21.4+ / 26.3 item models (zero black-purple missing textures).
- Emits SculptedTurretModels.java, entity textures + _glow.png, and 3D placer item models.
"""

from __future__ import annotations

import hashlib
import json
import math
from dataclasses import dataclass, field
from pathlib import Path
from typing import Dict, List, Optional, Tuple

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "common/src/main/resources/assets/silence_turrets"
JAVA_OUT = ROOT / "common/src/main/java/com/silenceturrets/client/model/SculptedTurretModels.java"

ATLAS = 128

# ---------------------------------------------------------------------------
# Material Palette (100% original night-slate cool-toned industrial palette)
# (base_rgb, highlight_rgb, shadow_rgb, style, emissive_rgb_or_None)
# ---------------------------------------------------------------------------
MATERIALS: Dict[str, Tuple[Tuple[int, int, int], Tuple[int, int, int], Tuple[int, int, int], str, Optional[Tuple[int, int, int]]]] = {
    "dark_iron":      ((40, 45, 58),   (64, 72, 92),    (20, 23, 32),   "rivet",  None),
    "steel":          ((86, 95, 114),  (128, 140, 164), (48, 54, 68),   "rivet",  None),
    "light_steel":    ((136, 146, 166),(182, 194, 214), (82, 90, 108),  "plate",  None),
    "gunmetal":       ((54, 60, 74),   (84, 92, 112),   (28, 32, 42),   "barrel", None),
    "obsidian":       ((24, 22, 36),   (48, 42, 68),    (12, 10, 20),   "plate",  None),
    "navy_armor":     ((32, 44, 72),   (58, 78, 118),   (16, 22, 38),   "rivet",  None),
    "military_olive": ((68, 80, 62),   (98, 114, 88),   (38, 46, 35),   "rivet",  None),
    "sentry_red":     ((156, 44, 48),  (204, 72, 74),   (92, 22, 26),   "plate",  None),
    "brass":          ((176, 134, 58), (224, 184, 92),  (108, 76, 28),  "rivet",  None),
    "copper":         ((174, 96, 62),  (222, 138, 96),  (106, 52, 32),  "plate",  None),
    "copper_oxid":    ((78, 148, 126), (118, 194, 168), (44, 92, 78),   "plate",  None),
    "gold_trim":      ((216, 168, 52), (255, 224, 118), (138, 96, 22),  "plate",  None),
    "platinum":       ((186, 198, 218),(232, 240, 255), (118, 130, 154),"plate",  None),
    "hazard":         ((214, 164, 34), (244, 200, 64),  (28, 30, 36),   "hazard", None),
    "rubber":         ((30, 33, 40),   (48, 52, 62),    (16, 18, 22),   "tread",  None),
    "oak_wood":       ((134, 96, 56),  (168, 126, 76),  (82, 56, 30),   "wood",   None),
    "dark_wood":      ((78, 52, 34),   (108, 74, 48),   (44, 28, 18),   "wood",   None),
    "nether_brick":   ((66, 32, 38),   (98, 48, 56),    (36, 16, 20),   "brick",  None),
    "basalt":         ((56, 54, 62),   (84, 82, 94),    (30, 28, 34),   "plate",  None),
    "cloud_marble":   ((212, 220, 236),(244, 248, 255), (144, 156, 182),"plate",  None),
    "frosted_ice":    ((124, 196, 236),(186, 234, 255), (68, 126, 174), "crystal",None),
    "deep_ice":       ((66, 122, 176), (108, 174, 228), (34, 70, 114),  "crystal",None),
    "acid_metal":     ((58, 76, 56),   (88, 114, 82),   (30, 42, 30),   "rivet",  None),
    "candy_pink":     ((232, 118, 168),(255, 168, 208), (168, 66, 112), "candy",  None),
    "candy_stripe":   ((244, 238, 244),(255, 255, 255), (218, 58, 78),  "stripe", None),
    "candy_mint":     ((116, 226, 196),(176, 252, 232), (62, 158, 134), "plate",  None),
    "honey_glass":    ((234, 164, 42), (255, 214, 98),  (164, 98, 16),  "glass",  None),
    # Emissive materials (also painted onto _glow.png!)
    "glow_cyan":      ((68, 224, 242), (186, 252, 255), (24, 136, 168), "glow",   (72, 232, 252)),
    "glow_violet":    ((172, 112, 252),(228, 196, 255), (96, 48, 178),  "glow",   (180, 118, 255)),
    "glow_red":       ((248, 64, 72),  (255, 172, 168), (156, 22, 28),  "glow",   (255, 68, 76)),
    "glow_orange":    ((255, 134, 38), (255, 222, 122), (176, 58, 12),  "glow",   (255, 144, 44)),
    "glow_gold":      ((255, 206, 68), (255, 246, 186), (178, 124, 20), "glow",   (255, 214, 82)),
    "glow_green":     ((92, 242, 108), (196, 255, 198), (32, 152, 48),  "glow",   (98, 248, 114)),
    "glow_ice":       ((118, 236, 255),(224, 252, 255), (46, 152, 208), "glow",   (126, 240, 255)),
    "glow_magenta":   ((218, 92, 246), (252, 186, 255), (128, 36, 168), "glow",   (224, 104, 255)),
}


@dataclass
class Box:
    """Voxel box in intuitive entity space: x centered at 0, y_up in [0..26] (0=ground), z centered at 0 (-Z=front)."""
    x0: float
    y0: float
    z0: float
    x1: float
    y1: float
    z1: float
    mat: str
    muzzle: bool = False  # Paints a dark recessed bore hole on the north (-Z) face!
    inflate: float = 0.0
    # Packed atlas origin assigned during packing
    u: int = 0
    v: int = 0
    pw: int = 1
    ph: int = 1
    pd: int = 1


@dataclass
class Part:
    name: str
    pivot: Tuple[float, float, float]  # (px, py_up, pz) in entity voxel space
    boxes: List[Box] = field(default_factory=list)
    children: List["Part"] = field(default_factory=list)
    rot_deg: Tuple[float, float, float] = (0.0, 0.0, 0.0)


@dataclass
class TurretBlueprint:
    model_id: str          # Key in PortedTurretModels / SculptedTurretModels
    tex_name: str          # Filename under textures/entity/turret/<tex_name>.png (without .png)
    placer_ids: List[str]  # Item IDs (without _placer) that should use this 3D item model
    yaw_parts: List[str]
    pitch_parts: List[str]
    parts: List[Part]
    item_scale: float = 0.0  # 0 = auto-fit inside [1.2 .. 14.8]


# ---------------------------------------------------------------------------
# Geometry Helpers
# ---------------------------------------------------------------------------
def b_center(cx: float, y0: float, cz: float, sx: float, sy: float, sz: float, mat: str, muzzle: bool = False) -> Box:
    return Box(cx - sx / 2, y0, cz - sz / 2, cx + sx / 2, y0 + sy, cz + sz / 2, mat, muzzle=muzzle)


def b_rect(x0: float, y0: float, z0: float, x1: float, y1: float, z1: float, mat: str, muzzle: bool = False) -> Box:
    return Box(min(x0, x1), min(y0, y1), min(z0, z1), max(x0, x1), max(y0, y1), max(z0, z1), mat, muzzle=muzzle)


def all_boxes(parts: List[Part]) -> List[Box]:
    out: List[Box] = []
    for p in parts:
        out.extend(p.boxes)
        out.extend(all_boxes(p.children))
    return out


# ---------------------------------------------------------------------------
# Shelf Atlas Packer (guaranteed u+2*d+2*w <= 128, v+d+h <= 128)
# ---------------------------------------------------------------------------
def pack_boxes(boxes: List[Box]) -> None:
    # Sort tallest first for compact packing
    items = []
    for box in boxes:
        pw = max(1, int(math.ceil(box.x1 - box.x0)))
        ph = max(1, int(math.ceil(box.y1 - box.y0)))
        pd = max(1, int(math.ceil(box.z1 - box.z0)))
        box.pw, box.ph, box.pd = pw, ph, pd
        fw = 2 * pd + 2 * pw + 1
        fh = pd + ph + 1
        items.append((fh, fw, box))
    items.sort(key=lambda t: (-t[0], -t[1]))

    x, y, row_h = 0, 0, 0
    for fh, fw, box in items:
        if x + fw > ATLAS:
            x = 0
            y += row_h
            row_h = 0
        if y + fh > ATLAS:
            raise RuntimeError(f"Atlas overflow! Increase ATLAS size or reduce box count (y={y}, fh={fh})")
        box.u = x
        box.v = y
        x += fw
        row_h = max(row_h, fh)


# ---------------------------------------------------------------------------
# Procedural Pixel-Art Face Painter
# ---------------------------------------------------------------------------
def _hash_noise(x: int, y: int, seed: int) -> float:
    h = ((x * 374761393) ^ (y * 668265263) ^ (seed * 2147483647)) & 0xFFFFFFFF
    h = ((h ^ (h >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((h ^ (h >> 16)) & 0xFF) / 255.0


def _clamp_rgb(r: float, g: float, b: float) -> Tuple[int, int, int]:
    return (max(0, min(255, int(round(r)))), max(0, min(255, int(round(g)))), max(0, min(255, int(round(b)))))


def _mix(c1: Tuple[int, int, int], c2: Tuple[int, int, int], t: float) -> Tuple[int, int, int]:
    return _clamp_rgb(c1[0] + (c2[0] - c1[0]) * t, c1[1] + (c2[1] - c1[1]) * t, c1[2] + (c2[2] - c1[2]) * t)


def paint_face(
    albedo: Image.Image,
    glow: Image.Image,
    x0: int,
    y0: int,
    w: int,
    h: int,
    mat_name: str,
    face: str,
    seed: int,
    is_muzzle_front: bool = False,
) -> bool:
    base, hi, sh, style, emis = MATERIALS[mat_name]
    px_a = albedo.load()
    px_g = glow.load()

    # Directional ambient shade per face
    face_mul = {"up": 1.12, "north": 1.02, "east": 0.94, "west": 0.90, "south": 0.86, "down": 0.72}[face]
    wrote_glow = False

    for dy in range(h):
        for dx in range(w):
            px, py = x0 + dx, y0 + dy
            if px < 0 or py < 0 or px >= ATLAS or py >= ATLAS:
                continue
            on_edge = (w >= 3 and (dx == 0 or dx == w - 1)) or (h >= 3 and (dy == 0 or dy == h - 1))
            on_corner = (w >= 4 and h >= 4) and (dx in (1, w - 2) and dy in (1, h - 2))
            n = (_hash_noise(px, py, seed) - 0.5) * 0.14

            col = base
            if style == "hazard":
                stripe = ((dx + dy) // 2) % 2 == 0
                col = base if stripe else sh
            elif style == "stripe":
                stripe = ((dx + dy) // 2) % 2 == 0
                col = base if stripe else sh
            elif style == "wood":
                plank = (dx % 3 == 0) if face in ("north", "south", "east", "west") else (dy % 3 == 0)
                col = _mix(base, sh, 0.35) if plank else _mix(base, hi, max(0.0, n * 2.0))
            elif style == "brick":
                mortar = (dy % 3 == 0) or ((dx + (dy // 3) * 2) % 4 == 0)
                col = sh if mortar else _mix(base, hi, max(0.0, n * 1.8))
            elif style == "tread":
                rib = (dy % 2 == 0) if face in ("north", "south") else (dx % 2 == 0)
                col = hi if rib else sh
            elif style == "crystal":
                # Faceted diamond sheen
                diag = abs((dx / max(1, w - 1)) - (dy / max(1, h - 1)))
                col = _mix(hi, base, min(1.0, diag * 1.4))
            elif style == "glass":
                if on_edge:
                    col = sh
                elif dx == 1 and dy == 1:
                    col = hi
                else:
                    col = _mix(base, hi, 0.25 + n)
            elif style == "glow":
                cx = (w - 1) / 2.0
                cy = (h - 1) / 2.0
                dist = math.hypot((dx - cx) / max(0.7, w / 2.0), (dy - cy) / max(0.7, h / 2.0))
                if dist < 0.52:
                    col = hi
                elif dist < 0.92:
                    col = base
                else:
                    col = sh
            else:
                # Metallic plate / rivet / barrel
                if on_edge:
                    if dy == 0 and h >= 3:
                        col = _mix(base, hi, 0.45)
                    elif dy == h - 1 and h >= 3:
                        col = sh
                    else:
                        col = _mix(base, sh, 0.55)
                elif style == "rivet" and on_corner:
                    col = hi
                elif style == "barrel" and h >= 4 and (dy == 1):
                    col = _mix(base, hi, 0.42)
                else:
                    col = _mix(base, hi if n > 0 else sh, abs(n) * 1.6)

            # Recessed dark muzzle bore on cannon/gun front faces
            if is_muzzle_front and w >= 3 and h >= 3:
                cx = (w - 1) / 2.0
                cy = (h - 1) / 2.0
                dist = math.hypot((dx - cx) / max(0.8, w * 0.46), (dy - cy) / max(0.8, h * 0.46))
                if dist < 0.58:
                    col = (12, 14, 20)
                elif dist < 0.80:
                    col = _mix(sh, (16, 18, 26), 0.5)

            # Apply directional shading (skip darkening on pure glow)
            if style != "glow":
                col = _clamp_rgb(col[0] * face_mul, col[1] * face_mul, col[2] * face_mul)

            px_a[px, py] = (col[0], col[1], col[2], 255)
            if emis is not None:
                # Write crisp emissive mask pixel
                px_g[px, py] = (col[0], col[1], col[2], 255)
                wrote_glow = True

    return wrote_glow


def render_atlas(bp: TurretBlueprint) -> Tuple[Image.Image, Image.Image, bool]:
    boxes = all_boxes(bp.parts)
    pack_boxes(boxes)
    albedo = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
    glow = Image.new("RGBA", (ATLAS, ATLAS), (0, 0, 0, 0))
    has_glow = False

    base_seed = int(hashlib.md5(bp.model_id.encode()).hexdigest()[:8], 16)
    for idx, box in enumerate(boxes):
        u, v, w, h, d = box.u, box.v, box.pw, box.ph, box.pd
        s = base_seed + idx * 97
        # MC standard box UV layout:
        # up:    (u + d, v, w, d)
        # down:  (u + d + w, v, w, d)
        # west:  (u, v + d, d, h)
        # north: (u + d, v + d, w, h)
        # east:  (u + d + w, v + d, d, h)
        # south: (u + 2*d + w, v + d, w, h)
        has_glow |= paint_face(albedo, glow, u + d, v, w, d, box.mat, "up", s + 1)
        has_glow |= paint_face(albedo, glow, u + d + w, v, w, d, box.mat, "down", s + 2)
        has_glow |= paint_face(albedo, glow, u, v + d, d, h, box.mat, "west", s + 3)
        has_glow |= paint_face(albedo, glow, u + d, v + d, w, h, box.mat, "north", s + 4, is_muzzle_front=box.muzzle)
        has_glow |= paint_face(albedo, glow, u + d + w, v + d, d, h, box.mat, "east", s + 5)
        has_glow |= paint_face(albedo, glow, u + 2 * d + w, v + d, w, h, box.mat, "south", s + 6)
    return albedo, glow, has_glow


# ---------------------------------------------------------------------------
# 3D Item Model JSON Exporter (mathematically guaranteed UV in [0, 16])
# ---------------------------------------------------------------------------
def build_item_model_json(bp: TurretBlueprint) -> dict:
    boxes = all_boxes(bp.parts)
    min_x = min(b.x0 for b in boxes)
    max_x = max(b.x1 for b in boxes)
    min_y = min(b.y0 for b in boxes)
    max_y = max(b.y1 for b in boxes)
    min_z = min(b.z0 for b in boxes)
    max_z = max(b.z1 for b in boxes)

    span = max(max_x - min_x, max_y - min_y, max_z - min_z, 1.0)
    scale = bp.item_scale if bp.item_scale > 0 else min(1.0, 13.6 / span)
    cx = (min_x + max_x) / 2.0
    cz = (min_z + max_z) / 2.0
    uv_div = ATLAS / 16.0  # 8.0 for 128x128

    elements = []
    for box in boxes:
        fx0 = round(8.0 + (box.x0 - cx) * scale, 3)
        fy0 = round(0.6 + (box.y0 - min_y) * scale, 3)
        fz0 = round(8.0 + (box.z0 - cz) * scale, 3)
        fx1 = round(8.0 + (box.x1 - cx) * scale, 3)
        fy1 = round(0.6 + (box.y1 - min_y) * scale, 3)
        fz1 = round(8.0 + (box.z1 - cz) * scale, 3)

        u, v, w, h, d = box.u, box.v, box.pw, box.ph, box.pd
        def uv(px0: int, py0: int, px1: int, py1: int) -> List[float]:
            vals = [round(px0 / uv_div, 4), round(py0 / uv_div, 4), round(px1 / uv_div, 4), round(py1 / uv_div, 4)]
            for val in vals:
                assert 0.0 <= val <= 16.0, f"UV out of bounds {vals} in {bp.model_id}"
            return vals

        elements.append({
            "from": [fx0, fy0, fz0],
            "to": [fx1, fy1, fz1],
            "faces": {
                "up":    {"uv": uv(u + d, v, u + d + w, v + d), "texture": "#0"},
                "down":  {"uv": uv(u + d + w, v + d, u + d + 2 * w, v), "texture": "#0"},
                "west":  {"uv": uv(u, v + d, u + d, v + d + h), "texture": "#0"},
                "north": {"uv": uv(u + d, v + d, u + d + w, v + d + h), "texture": "#0"},
                "east":  {"uv": uv(u + d + w, v + d, u + 2 * d + w, v + d + h), "texture": "#0"},
                "south": {"uv": uv(u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h), "texture": "#0"},
            },
        })

    return {
        "texture_size": [ATLAS, ATLAS],
        "gui_light": "side",
        "elements": elements,
        "display": {
            "gui": {"rotation": [28, 225, 0], "translation": [0, 0.25, 0], "scale": [0.82, 0.82, 0.82]},
            "ground": {"translation": [0, 2, 0], "scale": [0.48, 0.48, 0.48]},
            "fixed": {"rotation": [0, 180, 0], "scale": [0.75, 0.75, 0.75]},
            "thirdperson_righthand": {"rotation": [65, 45, 0], "translation": [0, 2.5, 0], "scale": [0.46, 0.46, 0.46]},
            "firstperson_righthand": {"rotation": [0, 135, 0], "translation": [0, 1.5, 0], "scale": [0.50, 0.50, 0.50]},
            "firstperson_lefthand": {"rotation": [0, 135, 0], "translation": [0, 1.5, 0], "scale": [0.50, 0.50, 0.50]},
        },
    }


# ---------------------------------------------------------------------------
# Java LayerDefinition Emitter (SculptedTurretModels.java)
# ---------------------------------------------------------------------------
def _fmt_f(val: float) -> str:
    return f"{val:.3f}F".replace(".000F", ".0F")


def _emit_part_java(part: Part, parent_var: str, parent_pivot: Tuple[float, float, float], lines: List[str], var_prefix: str) -> None:
    px, py_up, pz = part.pivot
    ppx, ppy_up, ppz = parent_pivot
    # Local offset in MC entity space (Y points DOWN; ground = 24.0)
    if parent_var == "root":
        off_x, off_y, off_z = px, 24.0 - py_up, pz
    else:
        off_x, off_y, off_z = px - ppx, ppy_up - py_up, pz - ppz

    var = f"{var_prefix}_{part.name.lower()}"
    lines.append(f'        PartDefinition {var} = {parent_var}.addOrReplaceChild("{part.name}",')
    lines.append("                CubeListBuilder.create()")
    for box in part.boxes:
        bx = box.x0 - px
        by = py_up - box.y1
        bz = box.z0 - pz
        sx = box.x1 - box.x0
        sy = box.y1 - box.y0
        sz = box.z1 - box.z0
        if abs(box.inflate) > 1e-4:
            lines.append(
                f"                        .texOffs({box.u}, {box.v}).addBox({_fmt_f(bx)}, {_fmt_f(by)}, {_fmt_f(bz)}, "
                f"{_fmt_f(sx)}, {_fmt_f(sy)}, {_fmt_f(sz)}, new CubeDeformation({_fmt_f(box.inflate)}))"
            )
        else:
            lines.append(
                f"                        .texOffs({box.u}, {box.v}).addBox({_fmt_f(bx)}, {_fmt_f(by)}, {_fmt_f(bz)}, "
                f"{_fmt_f(sx)}, {_fmt_f(sy)}, {_fmt_f(sz)})"
            )
    rx, ry, rz = part.rot_deg
    if abs(rx) > 1e-4 or abs(ry) > 1e-4 or abs(rz) > 1e-4:
        lines.append(
            f"                , PartPose.offsetAndRotation({_fmt_f(off_x)}, {_fmt_f(off_y)}, {_fmt_f(off_z)}, "
            f"{_fmt_f(math.radians(rx))}, {_fmt_f(math.radians(ry))}, {_fmt_f(math.radians(rz))}));"
        )
    else:
        lines.append(f"                , PartPose.offset({_fmt_f(off_x)}, {_fmt_f(off_y)}, {_fmt_f(off_z)}));")

    for child in part.children:
        _emit_part_java(child, var, part.pivot, lines, var)


def emit_java(blueprints: List[TurretBlueprint]) -> str:
    lines = [
        "package com.silenceturrets.client.model;",
        "",
        "import java.util.List;",
        "import java.util.function.Supplier;",
        "import net.minecraft.client.model.geom.PartPose;",
        "import net.minecraft.client.model.geom.builders.CubeDeformation;",
        "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
        "import net.minecraft.client.model.geom.builders.LayerDefinition;",
        "import net.minecraft.client.model.geom.builders.MeshDefinition;",
        "import net.minecraft.client.model.geom.builders.PartDefinition;",
        "",
        "/**",
        " * High-detail sculpted 3D turret LayerDefinitions (128x128 UV atlases + emissive glowmasks).",
        " * Generated by scripts/sculpt_turret_models.py.",
        " */",
        "public final class SculptedTurretModels {",
        "    @FunctionalInterface",
        "    public interface Registrar {",
        "        void register(String id, Supplier<LayerDefinition> supplier, List<String> yawParts, List<String> pitchParts);",
        "    }",
        "",
        "    private SculptedTurretModels() {",
        "    }",
        "",
        "    public static void registerAll(Registrar registrar) {",
    ]
    for bp in blueprints:
        yaws = ", ".join(f'"{p}"' for p in bp.yaw_parts)
        pitches = ", ".join(f'"{p}"' for p in bp.pitch_parts)
        lines.append(
            f'        registrar.register("{bp.model_id}", SculptedTurretModels::layer_{bp.model_id}, '
            f"List.of({yaws}), List.of({pitches}));"
        )
    lines.append("    }")
    lines.append("")

    for bp in blueprints:
        lines.append(f"    private static LayerDefinition layer_{bp.model_id}() {{")
        lines.append("        MeshDefinition mesh = new MeshDefinition();")
        lines.append("        PartDefinition root = mesh.getRoot();")
        for part in bp.parts:
            _emit_part_java(part, "root", (0.0, 0.0, 0.0), lines, "p")
        lines.append(f"        return LayerDefinition.create(mesh, {ATLAS}, {ATLAS});")
        lines.append("    }")
        lines.append("")

    lines.append("}")
    return "\n".join(lines) + "\n"


# ===========================================================================
# BATCH 1 BLUEPRINTS: Cannon Lv1-4, Sentry Gun Lv1-2, Plasma Rail Lv1-2
# ===========================================================================

def bp_cannon(tier: int) -> TurretBlueprint:
    """Progressive 4-tier Cannon evolution:
    Lv1: Cast-Iron Single Mortar Cannon (18 cubes)
    Lv2: Riveted Steel Long-Barrel Heavy Cannon w/ Hazard Trim & Recoil Tube (22 cubes)
    Lv3: Twin-Barrel Armored Scatter Cannon w/ Brass Cooling Fins & Ammo Drum (26 cubes)
    Lv4: Obsidian-Gold Quad Siege Battery w/ Command Dome & Glowing Core (32 cubes)
    """
    base_mat = {1: "dark_iron", 2: "steel", 3: "navy_armor", 4: "obsidian"}[tier]
    trim_mat = {1: "brass", 2: "hazard", 3: "brass", 4: "gold_trim"}[tier]
    barrel_mat = {1: "gunmetal", 2: "dark_iron", 3: "gunmetal", 4: "obsidian"}[tier]
    glow_mat = {1: "brass", 2: "glow_cyan", 3: "glow_orange", 4: "glow_gold"}[tier]

    # Base pedestal (yaw-rotating turntable + grounded feet)
    base_boxes = [
        b_center(0, 0, 0, 12 + tier * 0.5, 2.0, 12 + tier * 0.5, base_mat),
        b_center(0, 2.0, 0, 10 + tier * 0.4, 1.5, 10 + tier * 0.4, trim_mat if tier == 4 else "dark_iron"),
        # 4 corner armor stabilizers
        b_center(-5.2, 0, -5.2, 3.0, 2.6, 3.0, "steel" if tier < 4 else "gold_trim"),
        b_center(5.2, 0, -5.2, 3.0, 2.6, 3.0, "steel" if tier < 4 else "gold_trim"),
        b_center(-5.2, 0, 5.2, 3.0, 2.6, 3.0, "steel" if tier < 4 else "gold_trim"),
        b_center(5.2, 0, 5.2, 3.0, 2.6, 3.0, "steel" if tier < 4 else "gold_trim"),
    ]
    if tier >= 3:
        # Heavy side armored track pods
        base_boxes.extend([
            b_center(-6.6, 0, 0, 2.4, 3.4, 10.0, "rubber"),
            b_center(6.6, 0, 0, 2.4, 3.4, 10.0, "rubber"),
        ])

    # Rotating yoke / turret cradle (D: yaw only)
    yoke_boxes = [
        b_center(0, 3.5, 0, 8.6, 1.8, 8.6, "dark_iron"),
        b_center(-4.4, 4.5, 0.5, 1.8, 5.8, 4.6, base_mat),
        b_center(4.4, 4.5, 0.5, 1.8, 5.8, 4.6, base_mat),
        b_center(-5.2, 6.8, 0.5, 0.9, 2.4, 2.4, trim_mat),
        b_center(5.2, 6.8, 0.5, 0.9, 2.4, 2.4, trim_mat),
    ]
    if tier >= 2:
        yoke_boxes.append(b_center(0, 4.2, -4.6, 6.6, 3.2, 1.4, trim_mat))

    # Aiming gun assembly (T: yaw + pitch around y=8.5)
    gun_boxes: List[Box] = []
    if tier == 1:
        gun_boxes.extend([
            b_center(0, 5.6, 0.8, 6.4, 6.0, 8.4, base_mat),          # Breech housing
            b_center(0, 6.2, -6.2, 4.8, 4.8, 6.8, barrel_mat, muzzle=True),  # Main cast barrel
            b_center(0, 5.8, -8.8, 5.8, 5.6, 1.8, "brass"),          # Muzzle ring
            b_center(0, 6.8, 5.6, 3.4, 3.4, 1.8, "brass"),           # Rear ignition knob
            b_center(0, 11.4, 1.0, 2.2, 1.2, 3.6, "steel"),          # Iron sight rail
            b_center(0, 5.0, -3.5, 3.0, 1.4, 4.0, "dark_iron"),      # Under-lug
        ])
    elif tier == 2:
        gun_boxes.extend([
            b_center(0, 5.4, 1.2, 7.2, 6.2, 9.0, base_mat),          # Reinforced breech
            b_center(0, 6.4, -7.2, 4.6, 4.6, 9.2, barrel_mat, muzzle=True),  # Long rifled barrel
            b_center(0, 6.0, -11.4, 5.6, 5.4, 2.0, "steel"),         # Muzzle brake
            b_center(0, 6.1, -6.0, 5.4, 5.2, 1.6, "brass"),          # Mid reinforcement collar
            b_center(0, 4.6, -5.0, 2.4, 1.8, 6.4, "light_steel"),    # Hydraulic recoil cylinder
            b_center(0, 11.6, 1.2, 3.0, 1.4, 4.6, "dark_iron"),      # Optics mount
            b_center(0, 12.0, -1.0, 1.6, 1.2, 1.6, glow_mat),        # Glowing cyan loader indicator
            b_center(0, 6.4, 6.2, 4.4, 4.2, 1.8, "hazard"),          # Rear counterweight
        ])
    elif tier == 3:
        gun_boxes.extend([
            b_center(0, 5.2, 1.4, 9.2, 6.6, 9.4, base_mat),          # Wide twin breech
            # Twin heavy scatter barrels
            b_center(-2.5, 6.4, -6.8, 3.4, 3.8, 8.6, barrel_mat, muzzle=True),
            b_center(2.5, 6.4, -6.8, 3.4, 3.8, 8.6, barrel_mat, muzzle=True),
            b_center(-2.5, 6.0, -10.8, 4.2, 4.4, 1.8, "brass"),
            b_center(2.5, 6.0, -10.8, 4.2, 4.4, 1.8, "brass"),
            # Glowing central thermal pre-heat vent + top ammo drum
            b_center(0, 7.4, -5.2, 1.4, 1.8, 5.6, glow_mat),
            b_center(0, 11.8, 1.6, 6.2, 3.4, 5.2, "dark_iron"),
            b_center(0, 12.2, 1.6, 6.8, 2.2, 2.0, "brass"),
            b_center(-5.0, 7.2, 1.4, 1.2, 3.0, 5.2, "copper"),       # Side cooling fins
            b_center(5.0, 7.2, 1.4, 1.2, 3.0, 5.2, "copper"),
            b_center(0, 6.2, 6.8, 5.6, 4.4, 1.8, "steel"),
        ])
    else:  # Tier 4 Quad Obsidian-Gold Siege Battery
        gun_boxes.extend([
            b_center(0, 5.0, 1.6, 10.6, 7.2, 10.0, "obsidian"),      # Armored main block
            b_center(0, 5.2, 1.6, 11.2, 1.4, 8.4, "gold_trim"),      # Gold trim belt
            # Quad siege barrels (2x2 array)
            b_center(-2.6, 8.4, -7.6, 3.0, 3.0, 9.6, "gunmetal", muzzle=True),
            b_center(2.6, 8.4, -7.6, 3.0, 3.0, 9.6, "gunmetal", muzzle=True),
            b_center(-2.6, 4.9, -7.2, 3.0, 3.0, 8.8, "gunmetal", muzzle=True),
            b_center(2.6, 4.9, -7.2, 3.0, 3.0, 8.8, "gunmetal", muzzle=True),
            # Gold muzzle collar frame
            b_center(0, 4.6, -10.8, 8.8, 7.2, 1.4, "gold_trim"),
            # Central glowing stabilizer core & command dome
            b_center(0, 7.1, -6.2, 1.8, 2.2, 6.4, "glow_gold"),
            b_center(0, 12.2, 1.6, 6.8, 2.8, 6.4, "obsidian"),
            b_center(0, 13.0, -1.6, 3.8, 1.4, 1.2, "glow_cyan"),     # Visor slit
            b_center(-5.8, 6.8, 1.8, 1.4, 4.2, 6.0, "gold_trim"),    # Heavy side shields
            b_center(5.8, 6.8, 1.8, 1.4, 4.2, 6.0, "gold_trim"),
            b_center(0, 6.0, 7.2, 6.4, 4.8, 2.2, "dark_iron"),
            b_center(0, 7.2, 8.4, 2.8, 2.4, 1.0, "glow_gold"),       # Rear reactor cell
        ])

    return TurretBlueprint(
        model_id=f"cannon_level{tier}",
        tex_name=f"cannon_level{tier}",
        placer_ids=[f"cannon_level{tier}"],
        yaw_parts=["D", "T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("D", (0, 3.5, 0), yoke_boxes),
            Part("T", (0, 8.5, 0), gun_boxes),
        ],
    )


def bp_sentry(tier: int) -> TurretBlueprint:
    """TF2-inspired Tactical Sentry Gun Lv1 & Lv2:
    Lv1: Tripod Auto-Cannon + Side Ammo Box + Glowing Red Laser Optic (20 cubes)
    Lv2: Reinforced Quad-Leg Mount + Twin Rotary Gatlings + Top 4-Tube Rocket Pod + Laser (30 cubes)
    """
    body_mat = "military_olive" if tier == 1 else "sentry_red"
    trim_mat = "hazard" if tier == 1 else "dark_iron"

    # Tripod / Quad-leg base
    base_boxes = [
        b_center(0, 4.2, 0, 5.2, 2.0, 5.2, "dark_iron"),
        b_center(0, 0, -5.0, 2.4, 1.2, 3.2, "rubber"),
        b_center(-4.6, 0, 4.0, 2.4, 1.2, 3.2, "rubber"),
        b_center(4.6, 0, 4.0, 2.4, 1.2, 3.2, "rubber"),
        # Struts up to hub
        b_center(0, 1.0, -3.4, 1.6, 4.2, 1.8, "steel"),
        b_center(-3.2, 1.0, 2.6, 1.6, 4.2, 1.8, "steel"),
        b_center(3.2, 1.0, 2.6, 1.6, 4.2, 1.8, "steel"),
        b_center(0, 1.2, 0, 2.6, 3.8, 2.6, "dark_iron"),
    ]
    if tier == 2:
        base_boxes.extend([
            b_center(0, 0, 5.2, 2.8, 1.2, 3.0, "rubber"),
            b_center(0, 1.0, 3.6, 1.8, 4.2, 1.8, "steel"),
            b_center(0, 3.0, 0, 7.6, 1.4, 7.6, "hazard"),
        ])

    yoke_boxes = [
        b_center(0, 6.2, 0, 6.4 + tier, 1.8, 6.4 + tier, "steel"),
        b_center(0, 8.0, 0, 3.6, 1.6, 3.6, "dark_iron"),
    ]

    head_boxes: List[Box] = []
    if tier == 1:
        head_boxes.extend([
            b_center(0, 9.2, 0.6, 6.8, 5.2, 7.8, body_mat),          # Main armored receiver
            b_center(0, 14.4, 0.8, 5.4, 1.0, 6.0, "dark_iron"),      # Top plate
            b_center(0, 10.6, -6.4, 2.4, 2.4, 7.4, "gunmetal", muzzle=True),  # Auto-cannon barrel
            b_center(0, 10.1, -5.0, 3.2, 3.2, 3.0, "steel"),         # Perforated barrel shroud
            b_center(0, 10.3, -9.8, 3.0, 3.0, 1.2, "dark_iron"),     # Flash hider
            # Side ammo drum + belt feed
            b_center(-4.8, 9.6, 0.6, 2.8, 4.0, 4.8, "hazard"),
            b_center(-3.6, 11.0, 0.6, 1.2, 1.4, 2.4, "brass"),
            # Right laser targeting pod (glowing red!)
            b_center(4.4, 11.4, -0.6, 2.0, 2.2, 4.2, "dark_iron"),
            b_center(4.4, 11.9, -2.8, 1.2, 1.2, 0.8, "glow_red"),
            b_center(0, 10.4, 4.8, 4.4, 3.0, 1.4, trim_mat),         # Rear sensor pack
        ])
    else:
        head_boxes.extend([
            b_center(0, 9.0, 0.8, 8.6, 5.8, 8.6, body_mat),          # Wide armored turret core
            b_center(0, 9.2, 0.8, 9.2, 1.2, 6.8, "hazard"),          # Side hazard accent
            # Left & Right rotary Gatling pods
            b_center(-5.6, 9.4, -0.8, 3.0, 3.6, 5.2, "dark_iron"),
            b_center(5.6, 9.4, -0.8, 3.0, 3.6, 5.2, "dark_iron"),
            b_center(-5.6, 10.2, -6.8, 2.2, 2.2, 7.6, "gunmetal", muzzle=True),
            b_center(5.6, 10.2, -6.8, 2.2, 2.2, 7.6, "gunmetal", muzzle=True),
            b_center(-5.6, 9.8, -8.2, 2.8, 2.8, 1.4, "brass"),       # Barrel clamp rings
            b_center(5.6, 9.8, -8.2, 2.8, 2.8, 1.4, "brass"),
            # Top 4-tube Rocket Pod!
            b_center(0, 14.8, 1.2, 7.2, 4.2, 5.8, "dark_iron"),
            b_center(-1.8, 15.6, -1.8, 2.0, 2.0, 1.0, "glow_orange", muzzle=True),
            b_center(1.8, 15.6, -1.8, 2.0, 2.0, 1.0, "glow_orange", muzzle=True),
            b_center(0, 19.0, 1.2, 5.2, 1.0, 4.2, "sentry_red"),     # Rocket pod hood
            # Center glowing red target scanner + rear ammo drums
            b_center(0, 11.4, -3.8, 3.4, 2.2, 1.2, "dark_iron"),
            b_center(0, 11.9, -4.5, 2.2, 1.2, 0.8, "glow_red"),
            b_center(-3.0, 9.8, 5.6, 2.6, 3.8, 2.4, "brass"),
            b_center(3.0, 9.8, 5.6, 2.6, 3.8, 2.4, "brass"),
            b_center(0, 10.4, 5.4, 2.4, 2.4, 1.8, "glow_orange"),
        ])

    return TurretBlueprint(
        model_id="sentry_gun" if tier == 1 else "sentry_gun_level2",
        tex_name=f"sentry_gun_level{tier}",
        placer_ids=[f"sentry_gun_level{tier}"],
        yaw_parts=["D", "T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("D", (0, 6.2, 0), yoke_boxes),
            Part("T", (0, 11.5, 0), head_boxes),
        ],
    )


def bp_plasma_rail(tier: int) -> TurretBlueprint:
    """Sci-Fi Electromagnetic Plasma Railgun Lv1 & Lv2:
    Lv1: Twin Parallel Magnetic Accelerator Rails + Glowing Cyan Plasma Channel + Spinning Accelerator Ring (26 cubes)
    Lv2: Obsidian-Platinum Quad-Rail Singularity Sniper + Twin Superconducting Wing Capacitors + Violet-Cyan Glow (34 cubes)
    """
    armor = "navy_armor" if tier == 1 else "obsidian"
    trim = "light_steel" if tier == 1 else "platinum"
    glow_main = "glow_cyan" if tier == 1 else "glow_violet"
    glow_sub = "glow_ice" if tier == 1 else "glow_cyan"

    base_boxes = [
        b_center(0, 0, 0, 13.0, 2.2, 13.0, armor),
        b_center(0, 2.2, 0, 10.2, 1.8, 10.2, "dark_iron"),
        b_center(-5.6, 0, -5.6, 2.6, 2.8, 2.6, trim),
        b_center(5.6, 0, -5.6, 2.6, 2.8, 2.6, trim),
        b_center(-5.6, 0, 5.6, 2.6, 2.8, 2.6, trim),
        b_center(5.6, 0, 5.6, 2.6, 2.8, 2.6, trim),
        b_center(0, 2.4, -5.4, 4.4, 1.0, 1.0, glow_sub),
        b_center(0, 2.4, 5.4, 4.4, 1.0, 1.0, glow_sub),
    ]

    pedestal_boxes = [
        b_center(0, 4.0, 0, 7.6, 2.2, 7.6, armor),
        b_center(-3.6, 5.6, 0.8, 1.8, 5.4, 4.4, trim),
        b_center(3.6, 5.6, 0.8, 1.8, 5.4, 4.4, trim),
    ]

    # Pitch-aiming railgun assembly ("P" matches original plasma_rail pitch part name!)
    gun_boxes = [
        b_center(0, 7.2, 2.6, 6.8, 5.6, 7.8, armor),                 # Breech & capacitor core
        b_center(0, 8.2, 6.8, 4.6, 3.8, 2.4, trim),                  # Rear power pack
        b_center(0, 9.0, 8.2, 2.6, 2.2, 1.0, glow_main),             # Glowing capacitor gauge
        # Upper & Lower long electromagnetic rails
        b_center(0, 11.4, -6.2, 2.8, 1.6, 14.0, trim),
        b_center(0, 7.0, -6.2, 2.8, 1.6, 14.0, trim),
        # Continuous glowing inner plasma accelerator channel
        b_center(0, 9.2, -5.8, 1.4, 1.6, 12.6, glow_main),
        # Mid rail stabilizer clamps
        b_center(0, 6.8, -3.4, 4.4, 6.4, 1.4, armor),
        b_center(0, 7.0, -9.2, 3.8, 6.0, 1.2, armor),
        # Top long-range sniper optic scope
        b_center(2.8, 12.6, 0.6, 1.8, 2.0, 6.4, "dark_iron"),
        b_center(2.8, 13.0, -2.8, 1.2, 1.2, 0.8, glow_sub),
    ]
    if tier == 1:
        gun_boxes.extend([
            b_center(-4.0, 8.4, 2.2, 1.6, 3.2, 5.4, "steel"),        # Left capacitor fin
            b_center(4.0, 8.4, 2.2, 1.6, 3.2, 5.4, "steel"),         # Right capacitor fin
        ])
    else:
        gun_boxes.extend([
            # Side dual horizontal rails (completes 4-rail quad accelerator!)
            b_center(-2.6, 9.2, -6.6, 1.4, 2.2, 14.6, "platinum"),
            b_center(2.6, 9.2, -6.6, 1.4, 2.2, 14.6, "platinum"),
            # Swept superconducting capacitor wings
            b_center(-5.0, 7.6, 2.4, 2.4, 4.8, 6.4, "obsidian"),
            b_center(5.0, 7.6, 2.4, 2.4, 4.8, 6.4, "obsidian"),
            b_center(-5.6, 9.0, 2.4, 1.4, 2.0, 4.8, glow_sub),
            b_center(5.6, 9.0, 2.4, 1.4, 2.0, 4.8, glow_sub),
            # Extended glowing rail tips
            b_center(0, 11.8, -13.6, 2.2, 1.0, 1.8, glow_sub),
            b_center(0, 7.2, -13.6, 2.2, 1.0, 1.8, glow_sub),
        ])

    # Spinning electromagnetic accelerator ring around the rail barrel (animated via FAN zRot!)
    ring_y = 10.0
    ring_z = -6.4
    ring_boxes = [
        b_center(0, ring_y + 2.6, ring_z, 3.2, 1.0, 1.2, glow_sub),
        b_center(0, ring_y - 3.6, ring_z, 3.2, 1.0, 1.2, glow_sub),
        b_center(-3.1, ring_y - 1.6, ring_z, 1.0, 3.2, 1.2, trim),
        b_center(3.1, ring_y - 1.6, ring_z, 1.0, 3.2, 1.2, trim),
    ]

    p_part = Part("P", (0, 10.0, 0), gun_boxes, children=[
        Part("FAN", (0, ring_y, ring_z), ring_boxes),
    ])

    return TurretBlueprint(
        model_id="plasma_rail" if tier == 1 else "plasma_rail_2",
        tex_name="plasma_rail_turret" if tier == 1 else "plasma_rail_turret_2",
        placer_ids=["plasma_rail_turret" if tier == 1 else "plasma_rail_turret_2"],
        yaw_parts=["D", "P"],
        pitch_parts=["P"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("D", (0, 4.0, 0), pedestal_boxes),
            p_part,
        ],
    )


# ===========================================================================
# BATCH 2 BLUEPRINTS: 7 Classic TD Star Turrets
# ===========================================================================

def bp_sparky_cannon() -> TurretBlueprint:
    """CR/CoC-inspired Sparky Heavy Electro-Plasma Tank (28 cubes, animated COIL)."""
    base_boxes = [
        # Twin heavy rubber caterpillar treads + brass drive wheels
        b_center(-6.2, 0, 0, 2.8, 3.6, 13.6, "rubber"),
        b_center(6.2, 0, 0, 2.8, 3.6, 13.6, "rubber"),
        b_center(-6.6, 0.8, -4.4, 3.2, 2.2, 2.2, "brass"),
        b_center(-6.6, 0.8, 4.4, 3.2, 2.2, 2.2, "brass"),
        b_center(6.6, 0.8, -4.4, 3.2, 2.2, 2.2, "brass"),
        b_center(6.6, 0.8, 4.4, 3.2, 2.2, 2.2, "brass"),
        b_center(0, 1.0, 0, 10.0, 2.4, 11.4, "oak_wood"),
        b_center(0, 3.4, 0, 10.6, 1.2, 11.8, "dark_iron"),
    ]
    turret_boxes = [
        b_center(0, 4.6, 0.6, 9.4, 4.6, 10.4, "oak_wood"),           # Timber-steel chassis body
        b_center(0, 4.8, 0.6, 10.0, 1.4, 8.6, "brass"),              # Brass reinforcement band
        b_center(-4.6, 6.4, 1.0, 1.2, 3.2, 7.6, "copper"),           # Left copper busbar
        b_center(4.6, 6.4, 1.0, 1.2, 3.2, 7.6, "copper"),            # Right copper busbar
        # Rear high-voltage capacitor drum
        b_center(0, 8.2, 4.4, 6.8, 4.6, 3.8, "navy_armor"),
        b_center(-3.6, 9.0, 4.4, 1.2, 3.0, 2.6, "gold_trim"),
        b_center(3.6, 9.0, 4.4, 1.2, 3.0, 2.6, "gold_trim"),
        b_center(0, 9.8, 6.4, 3.4, 2.2, 1.0, "glow_cyan"),           # Rear charge indicator
        # Forward gold-ringed triple plasma discharge barrel
        b_center(0, 7.4, -5.6, 4.6, 4.6, 6.8, "dark_iron", muzzle=True),
        b_center(0, 7.0, -3.6, 5.8, 5.4, 1.2, "gold_trim"),
        b_center(0, 7.0, -6.2, 5.8, 5.4, 1.2, "gold_trim"),
        b_center(0, 7.0, -8.8, 6.2, 5.8, 1.4, "gold_trim"),
        # Glowing plasma core visible inside barrel mouth + side electrodes
        b_center(0, 8.4, -9.5, 2.8, 2.8, 0.8, "glow_cyan"),
        b_center(-3.4, 8.6, -7.4, 1.4, 1.6, 4.4, "glow_gold"),
        b_center(3.4, 8.6, -7.4, 1.4, 1.6, 4.4, "glow_gold"),
    ]
    # Animated 3-stage top Tesla charge coil (spins & scales with Sparky charge!)
    coil_boxes = [
        b_center(0, 12.8, 0.6, 2.2, 5.6, 2.2, "copper"),
        b_center(0, 13.8, 0.6, 4.8, 1.0, 4.8, "glow_gold"),
        b_center(0, 15.8, 0.6, 4.2, 1.0, 4.2, "glow_cyan"),
        b_center(0, 17.6, 0.6, 3.2, 1.8, 3.2, "glow_cyan"),
        b_center(0, 12.2, 0.6, 4.2, 1.0, 4.2, "dark_iron"),
    ]
    return TurretBlueprint(
        model_id="sparky_cannon",
        tex_name="sparky_cannon",
        placer_ids=["sparky_cannon"],
        yaw_parts=["T"],
        pitch_parts=[],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("T", (0, 4.6, 0), turret_boxes, children=[
                Part("COIL", (0, 12.8, 0.6), coil_boxes),
            ]),
        ],
    )


def bp_scattershot() -> TurretBlueprint:
    """CoC-inspired Molten Boulder Scattershot Catapult (26 cubes)."""
    base_boxes = [
        b_center(0, 0.6, 0, 12.6, 2.2, 12.6, "dark_wood"),
        b_center(0, 2.8, 0, 10.6, 1.4, 10.6, "dark_iron"),
        # Four iron-rimmed artillery wheels
        b_center(-6.6, 0, -4.4, 1.8, 4.2, 4.2, "nether_brick"),
        b_center(6.6, 0, -4.4, 1.8, 4.2, 4.2, "nether_brick"),
        b_center(-6.6, 0, 4.4, 1.8, 4.2, 4.2, "nether_brick"),
        b_center(6.6, 0, 4.4, 1.8, 4.2, 4.2, "nether_brick"),
        b_center(-7.2, 1.3, -4.4, 0.8, 1.6, 1.6, "brass"),
        b_center(7.2, 1.3, -4.4, 0.8, 1.6, 1.6, "brass"),
        b_center(-7.2, 1.3, 4.4, 0.8, 1.6, 1.6, "brass"),
        b_center(7.2, 1.3, 4.4, 0.8, 1.6, 1.6, "brass"),
    ]
    catapult_boxes = [
        # Heavy wooden-iron side A-frames
        b_center(-4.8, 4.2, 0.4, 2.0, 7.6, 8.8, "dark_wood"),
        b_center(4.8, 4.2, 0.4, 2.0, 7.6, 8.8, "dark_wood"),
        b_center(-5.2, 4.6, -2.4, 2.4, 1.8, 2.4, "steel"),
        b_center(5.2, 4.6, -2.4, 2.4, 1.8, 2.4, "steel"),
        # Crossbar & torsion axle
        b_center(0, 10.2, -2.2, 11.4, 2.0, 2.2, "dark_iron"),
        b_center(0, 5.4, 2.8, 9.6, 2.0, 2.0, "brass"),
        # Forward armored magma splash shield
        b_center(0, 4.2, -4.6, 10.4, 4.4, 1.4, "nether_brick"),
        b_center(0, 5.6, -5.2, 6.4, 1.4, 0.8, "glow_orange"),
        # Catapult throwing arm & heavy iron counterweight
        b_center(0, 7.6, 0.8, 2.4, 2.2, 10.6, "oak_wood"),
        b_center(0, 6.0, -4.0, 4.4, 3.0, 2.4, "dark_iron"),
        # Reinforced stone-iron boulder basket (at rear/top ready to hurl!)
        b_center(0, 9.6, 4.6, 6.2, 1.8, 5.6, "dark_iron"),
        b_center(-3.0, 11.0, 4.6, 1.0, 2.2, 5.2, "steel"),
        b_center(3.0, 11.0, 4.6, 1.0, 2.2, 5.2, "steel"),
        b_center(0, 11.0, 7.0, 6.2, 2.2, 1.0, "steel"),
        # Glowing cracked molten boulder nestled inside cup!
        b_center(0, 11.4, 4.4, 4.2, 4.0, 4.2, "basalt"),
        b_center(0, 12.2, 4.4, 4.6, 1.8, 2.6, "glow_orange"),
    ]
    return TurretBlueprint(
        model_id="scattershot_turret",
        tex_name="scattershot_turret",
        placer_ids=["scattershot_turret"],
        yaw_parts=["T"],
        pitch_parts=[],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("T", (0, 4.2, 0), catapult_boxes),
        ],
    )


def bp_air_sweeper() -> TurretBlueprint:
    """CoC-inspired Directional Turbine Air Sweeper (24 cubes, spinning FAN rotor)."""
    base_boxes = [
        b_center(0, 0, 0, 11.6, 2.2, 11.6, "oak_wood"),
        b_center(0, 2.2, 0, 9.2, 1.6, 9.2, "brass"),
        b_center(-4.8, 0, -4.8, 2.4, 2.8, 2.4, "dark_iron"),
        b_center(4.8, 0, -4.8, 2.4, 2.8, 2.4, "dark_iron"),
        b_center(-4.8, 0, 4.8, 2.4, 2.8, 2.4, "dark_iron"),
        b_center(4.8, 0, 4.8, 2.4, 2.8, 2.4, "dark_iron"),
    ]
    yoke_boxes = [
        b_center(0, 3.8, 0, 6.8, 2.2, 6.8, "steel"),
        b_center(-3.6, 5.6, 0.6, 1.6, 5.4, 3.8, "brass"),
        b_center(3.6, 5.6, 0.6, 1.6, 5.4, 3.8, "brass"),
    ]
    blower_boxes = [
        # Rear pressurized bellows / wind-box
        b_center(0, 7.6, 3.2, 6.6, 6.2, 5.4, "copper"),
        b_center(0, 8.6, 6.2, 4.6, 4.2, 1.6, "brass"),
        # Wide flared directional wind shroud (top/bottom/left/right cowling)
        b_center(0, 13.4, -3.2, 8.8, 1.4, 8.4, "light_steel"),
        b_center(0, 6.6, -3.2, 8.8, 1.4, 8.4, "light_steel"),
        b_center(-4.2, 8.0, -3.2, 1.4, 5.4, 8.4, "steel"),
        b_center(4.2, 8.0, -3.2, 1.4, 5.4, 8.4, "steel"),
        # Glowing cyan wind-channel trim strips at nozzle mouth
        b_center(0, 14.0, -7.2, 8.4, 0.9, 0.9, "glow_cyan"),
        b_center(0, 6.4, -7.2, 8.4, 0.9, 0.9, "glow_cyan"),
        # Side pressure canisters
        b_center(-5.2, 8.6, 2.4, 1.8, 4.0, 4.2, "dark_iron"),
        b_center(5.2, 8.6, 2.4, 1.8, 4.0, 4.2, "dark_iron"),
    ]
    # Spinning 4-blade turbine rotor inside the front nozzle (FAN spins on Z!)
    fan_y = 10.6
    fan_z = -4.2
    fan_boxes = [
        b_center(0, fan_y - 1.1, fan_z, 2.2, 2.2, 2.2, "brass"),
        b_center(0, fan_y - 0.5, fan_z - 0.3, 6.6, 1.1, 0.8, "glow_ice"),
        b_center(0, fan_y - 3.3, fan_z - 0.3, 1.1, 6.6, 0.8, "glow_ice"),
        b_center(0, fan_y - 0.7, fan_z - 1.0, 1.4, 1.4, 0.8, "glow_cyan"),
    ]
    return TurretBlueprint(
        model_id="air_sweeper",
        tex_name="air_sweeper",
        placer_ids=["air_sweeper"],
        yaw_parts=["D", "T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("D", (0, 3.8, 0), yoke_boxes),
            Part("T", (0, 10.6, 0), blower_boxes, children=[
                Part("FAN", (0, fan_y, fan_z), fan_boxes),
            ]),
        ],
    )


def bp_glaive_ricochet() -> TurretBlueprint:
    """BTD6-inspired Magnetic Glaive Ricochet Launcher (24 cubes, high-speed spinning ROTOR)."""
    base_boxes = [
        b_center(0, 0, 0, 12.4, 2.0, 12.4, "navy_armor"),
        b_center(0, 2.0, 0, 9.6, 1.8, 9.6, "dark_iron"),
        b_center(-5.4, 0, -5.4, 2.4, 2.6, 2.4, "gold_trim"),
        b_center(5.4, 0, -5.4, 2.4, 2.6, 2.4, "gold_trim"),
        b_center(-5.4, 0, 5.4, 2.4, 2.6, 2.4, "gold_trim"),
        b_center(5.4, 0, 5.4, 2.4, 2.6, 2.4, "gold_trim"),
    ]
    launcher_boxes = [
        b_center(0, 3.8, 0, 6.4, 5.2, 6.4, "navy_armor"),            # Central mag-lev pylon
        b_center(0, 5.4, 0, 7.2, 1.4, 7.2, "gold_trim"),             # Waist ring
        # Twin forward magnetic launch prongs
        b_center(-4.4, 8.4, -2.6, 2.0, 2.2, 10.2, "light_steel"),
        b_center(4.4, 8.4, -2.6, 2.0, 2.2, 10.2, "light_steel"),
        b_center(-4.4, 9.0, -7.8, 1.4, 1.2, 1.6, "glow_cyan"),
        b_center(4.4, 9.0, -7.8, 1.4, 1.2, 1.6, "glow_cyan"),
        # Rear disc magazine stack
        b_center(0, 6.6, 4.2, 5.2, 4.4, 3.2, "dark_iron"),
        b_center(0, 7.8, 5.8, 3.2, 2.0, 0.8, "glow_violet"),
        b_center(0, 9.0, 0, 7.6, 1.2, 6.8, "steel"),                 # Launch deck
    ]
    # Spinning glowing cross-glaive disc hovering above deck (ROTOR spins on Y!)
    ry = 11.2
    rotor_boxes = [
        b_center(0, ry, 0, 3.2, 1.6, 3.2, "gold_trim"),              # Center hub
        b_center(0, ry + 0.3, 0, 12.6, 0.9, 2.0, "glow_cyan"),       # X-axis glaive blades
        b_center(0, ry + 0.3, 0, 2.0, 0.9, 12.6, "glow_cyan"),       # Z-axis glaive blades
        b_center(-5.6, ry + 0.4, -1.2, 2.2, 0.8, 1.6, "platinum"),   # Swept wingtips
        b_center(5.6, ry + 0.4, 1.2, 2.2, 0.8, 1.6, "platinum"),
        b_center(-1.2, ry + 0.4, 5.6, 1.6, 0.8, 2.2, "platinum"),
        b_center(1.2, ry + 0.4, -5.6, 1.6, 0.8, 2.2, "platinum"),
        b_center(0, ry + 1.4, 0, 1.6, 1.2, 1.6, "glow_violet"),      # Central plasma jewel
    ]
    return TurretBlueprint(
        model_id="glaive_ricochet_turret",
        tex_name="glaive_ricochet_turret",
        placer_ids=["glaive_ricochet_turret"],
        yaw_parts=["T"],
        pitch_parts=[],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("T", (0, 3.8, 0), launcher_boxes, children=[
                Part("ROTOR", (0, ry, 0), rotor_boxes),
            ]),
        ],
    )


def bp_log_launcher() -> TurretBlueprint:
    """CR-inspired Siege Spiked Log Launcher (24 cubes)."""
    base_boxes = [
        b_center(0, 0.6, 0, 12.0, 2.2, 12.8, "dark_wood"),
        b_center(-6.2, 0, -4.2, 1.6, 4.0, 4.0, "dark_iron"),
        b_center(6.2, 0, -4.2, 1.6, 4.0, 4.0, "dark_iron"),
        b_center(-6.2, 0, 4.2, 1.6, 4.0, 4.0, "dark_iron"),
        b_center(6.2, 0, 4.2, 1.6, 4.0, 4.0, "dark_iron"),
        b_center(0, 2.8, 0, 10.6, 1.4, 11.4, "steel"),
    ]
    chute_boxes = [
        # Dual timber-steel launch chute walls + floor ramp
        b_center(0, 4.2, -0.6, 10.4, 1.4, 12.6, "oak_wood"),
        b_center(-5.2, 4.8, -0.6, 1.6, 5.6, 12.6, "dark_wood"),
        b_center(5.2, 4.8, -0.6, 1.6, 5.6, 12.6, "dark_wood"),
        b_center(-5.6, 7.6, -5.8, 2.2, 2.2, 2.4, "hazard"),          # Front chute bumper
        b_center(5.6, 7.6, -5.8, 2.2, 2.2, 2.4, "hazard"),
        # Rear spring-loaded brass ram pusher
        b_center(0, 5.6, 6.2, 7.6, 4.4, 2.2, "dark_iron"),
        b_center(0, 6.8, 4.0, 2.6, 2.2, 3.0, "brass"),
        b_center(0, 7.2, 7.4, 3.4, 1.8, 1.0, "glow_orange"),         # Rear tension indicator
        # Ready-to-launch Spiked Log resting inside the chute!
        b_center(0, 6.0, -1.8, 8.6, 4.2, 4.2, "oak_wood"),
        b_center(-2.8, 5.8, -1.8, 1.0, 4.6, 4.6, "dark_iron"),       # Iron log hoops
        b_center(2.8, 5.8, -1.8, 1.0, 4.6, 4.6, "dark_iron"),
        # Bright steel spikes bristling from the log!
        b_center(-1.4, 10.0, -2.4, 1.0, 1.6, 1.0, "light_steel"),
        b_center(1.4, 10.0, -1.2, 1.0, 1.6, 1.0, "light_steel"),
        b_center(0.0, 10.0, -2.6, 1.0, 1.6, 1.0, "light_steel"),
        b_center(-2.2, 7.8, -4.4, 1.0, 1.0, 1.4, "light_steel"),
        b_center(0.0, 7.4, -4.4, 1.0, 1.0, 1.4, "light_steel"),
        b_center(2.2, 8.2, -4.4, 1.0, 1.0, 1.4, "light_steel"),
        # Top arch bar
        b_center(0, 11.4, 1.4, 11.4, 1.4, 2.2, "dark_iron"),
    ]
    return TurretBlueprint(
        model_id="log_launcher",
        tex_name="log_launcher",
        placer_ids=["log_launcher"],
        yaw_parts=["T"],
        pitch_parts=[],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("T", (0, 4.2, 0), chute_boxes),
        ],
    )


def bp_spike_factory() -> TurretBlueprint:
    """BTD6-inspired Cast-Iron Industrial Spike Factory (24 cubes, rotating top ROTOR)."""
    body_boxes = [
        # Heavy octagonal industrial base + hazard trim
        b_center(0, 0, 0, 13.6, 2.4, 13.6, "dark_iron"),
        b_center(0, 2.4, 0, 12.0, 1.6, 12.0, "hazard"),
        # Main riveted cylindrical forge body (crossed octagonal blocks)
        b_center(0, 4.0, 0, 10.6, 7.6, 10.6, "steel"),
        b_center(0, 4.4, 0, 11.8, 6.8, 6.8, "dark_iron"),
        b_center(0, 4.4, 0, 6.8, 6.8, 11.8, "dark_iron"),
        # Glowing molten forge viewport on all 4 sides
        b_center(0, 6.2, -5.8, 3.6, 2.4, 0.8, "glow_orange"),
        b_center(0, 6.2, 5.8, 3.6, 2.4, 0.8, "glow_orange"),
        # Side copper steam exhaust pipes
        b_center(-6.4, 3.4, -3.2, 1.6, 7.4, 1.6, "copper"),
        b_center(6.4, 3.4, 3.2, 1.6, 7.4, 1.6, "copper"),
        b_center(-6.4, 10.6, -3.2, 2.2, 1.2, 2.2, "brass"),
        b_center(6.4, 10.6, 3.2, 2.2, 1.2, 2.2, "brass"),
        # Top bevel collar
        b_center(0, 11.6, 0, 9.6, 1.6, 9.6, "dark_iron"),
        b_center(0, 13.0, 0, 7.2, 1.2, 7.2, "brass"),
    ]
    # Spinning 4-chute top spike dispenser turret (ROTOR spins on Y!)
    ry = 14.2
    rotor_boxes = [
        b_center(0, ry, 0, 5.2, 2.6, 5.2, "gunmetal"),
        b_center(0, ry + 2.4, 0, 3.2, 1.2, 3.2, "glow_gold"),
        b_center(0, ry + 0.6, -3.6, 2.4, 1.8, 2.6, "light_steel", muzzle=True),
        b_center(0, ry + 0.6, 3.6, 2.4, 1.8, 2.6, "light_steel"),
        b_center(-3.6, ry + 0.6, 0, 2.6, 1.8, 2.4, "light_steel"),
        b_center(3.6, ry + 0.6, 0, 2.6, 1.8, 2.4, "light_steel"),
        b_center(-2.6, ry + 2.0, -2.6, 1.2, 1.6, 1.2, "light_steel"),
        b_center(2.6, ry + 2.0, 2.6, 1.2, 1.6, 1.2, "light_steel"),
    ]
    return TurretBlueprint(
        model_id="spike_factory",
        tex_name="spike_factory",
        placer_ids=["spike_factory"],
        yaw_parts=[],
        pitch_parts=[],
        parts=[
            Part("BASE", (0, 0, 0), body_boxes, children=[
                Part("ROTOR", (0, ry, 0), rotor_boxes),
            ]),
        ],
    )


def bp_magnetic_disarmer() -> TurretBlueprint:
    """Superconducting Horseshoe EMP Magnetic Disarmer (26 cubes, pulsing central COIL)."""
    base_boxes = [
        b_center(0, 0, 0, 13.2, 2.2, 13.2, "navy_armor"),
        b_center(0, 2.2, 0, 10.4, 1.6, 10.4, "dark_iron"),
        b_center(-5.6, 0, -5.6, 2.4, 3.2, 2.4, "copper"),
        b_center(5.6, 0, -5.6, 2.4, 3.2, 2.4, "copper"),
        b_center(-5.6, 0, 5.6, 2.4, 3.2, 2.4, "copper"),
        b_center(5.6, 0, 5.6, 2.4, 3.2, 2.4, "copper"),
    ]
    arch_boxes = [
        # Lower yoke & central capacitor block
        b_center(0, 3.8, 0, 9.6, 2.6, 5.4, "navy_armor"),
        b_center(0, 4.4, -2.8, 4.2, 1.4, 0.8, "glow_cyan"),
        # Twin huge vertical superconducting horseshoe arms
        b_center(-5.4, 5.2, 0, 3.2, 11.4, 4.4, "steel"),
        b_center(5.4, 5.2, 0, 3.2, 11.4, 4.4, "steel"),
        # Glowing violet/cyan insulator coil rings around both arms
        b_center(-5.4, 7.6, 0, 4.0, 1.2, 5.2, "glow_violet"),
        b_center(5.4, 7.6, 0, 4.0, 1.2, 5.2, "glow_violet"),
        b_center(-5.4, 11.2, 0, 4.0, 1.2, 5.2, "glow_cyan"),
        b_center(5.4, 11.2, 0, 4.0, 1.2, 5.2, "glow_cyan"),
        b_center(-5.4, 14.4, 0, 4.0, 1.2, 5.2, "glow_violet"),
        b_center(5.4, 14.4, 0, 4.0, 1.2, 5.2, "glow_violet"),
        # Inward-facing magnetic pole tips (Crimson North / Cyan South poles!)
        b_center(-3.6, 16.2, 0, 4.8, 2.6, 4.2, "sentry_red"),
        b_center(3.6, 16.2, 0, 4.8, 2.6, 4.2, "navy_armor"),
        b_center(-1.6, 16.6, 0, 1.0, 1.8, 3.0, "glow_red"),
        b_center(1.6, 16.6, 0, 1.0, 1.8, 3.0, "glow_cyan"),
    ]
    # Pulsing EMP Singularity Orb suspended between the horseshoe poles (COIL!)
    cy = 11.6
    coil_boxes = [
        b_center(0, cy - 1.5, 0, 3.0, 3.0, 3.0, "glow_violet"),
        b_center(0, cy - 0.6, 0, 4.6, 1.2, 1.2, "glow_cyan"),
        b_center(0, cy - 0.6, 0, 1.2, 1.2, 4.6, "glow_cyan"),
        b_center(0, cy - 2.3, 0, 1.2, 4.6, 1.2, "glow_cyan"),
    ]
    return TurretBlueprint(
        model_id="magnetic_disarmer",
        tex_name="magnetic_disarmer",
        placer_ids=["magnetic_disarmer"],
        yaw_parts=["T"],
        pitch_parts=[],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("T", (0, 3.8, 0), arch_boxes, children=[
                Part("COIL", (0, cy, 0), coil_boxes),
            ]),
        ],
    )


# ===========================================================================
# BATCH 3 BLUEPRINTS: Acid Eater Lv1-3, Sticky Bomb, Cloud, Candy Lv1-2, Ice Lv1-3
# ===========================================================================

def bp_acid_eater(tier: int) -> TurretBlueprint:
    """3-Tier Progressive Acid Pressure Sprayer (19 / 24 / 28 cubes)."""
    base_mat = "copper_oxid" if tier == 1 else ("acid_metal" if tier == 2 else "obsidian")
    trim_mat = "copper" if tier < 3 else "hazard"
    base_boxes = [
        b_center(0, 0, 0, 12.0 + tier * 0.4, 2.2, 12.0 + tier * 0.4, base_mat),
        b_center(0, 2.2, 0, 9.6, 1.6, 9.6, "dark_iron"),
        b_center(-5.0, 0, -5.0, 2.4, 2.8, 2.4, trim_mat),
        b_center(5.0, 0, -5.0, 2.4, 2.8, 2.4, trim_mat),
        b_center(-5.0, 0, 5.0, 2.4, 2.8, 2.4, trim_mat),
        b_center(5.0, 0, 5.0, 2.4, 2.8, 2.4, trim_mat),
    ]
    head_boxes = [
        b_center(0, 3.8, 0.6, 7.2, 5.2, 7.6, "acid_metal"),
        b_center(0, 4.4, -4.6, 4.4, 3.8, 5.0, "copper", muzzle=True),   # Corrosion nozzle
        b_center(0, 4.0, -7.2, 5.4, 4.6, 1.4, "copper_oxid"),           # Flared spray hood
        b_center(0, 5.4, -7.8, 2.6, 2.0, 0.8, "glow_green"),            # Glowing acid mist port
        # Rear pressurized glowing acid tank
        b_center(0, 4.8, 5.6, 4.8, 5.4, 3.6, "glow_green"),
        b_center(0, 4.4, 5.6, 5.4, 1.0, 4.2, "dark_iron"),
        b_center(0, 9.6, 5.6, 5.4, 1.0, 4.2, "dark_iron"),
        b_center(0, 10.6, 5.6, 2.4, 1.2, 2.4, "brass"),
        # Top pressure pipe
        b_center(0, 9.0, 1.2, 2.0, 1.6, 6.2, "copper"),
    ]
    if tier >= 2:
        head_boxes.extend([
            # Dual side glowing acid vials + brass clamps
            b_center(-4.8, 4.8, 0.6, 2.4, 4.6, 3.0, "glow_green"),
            b_center(4.8, 4.8, 0.6, 2.4, 4.6, 3.0, "glow_green"),
            b_center(-4.8, 4.4, 0.6, 2.8, 0.9, 3.4, "brass"),
            b_center(4.8, 4.4, 0.6, 2.8, 0.9, 3.4, "brass"),
            b_center(-4.8, 9.2, 0.6, 2.8, 0.9, 3.4, "brass"),
            b_center(4.8, 9.2, 0.6, 2.8, 0.9, 3.4, "brass"),
            b_center(0, 4.6, -2.6, 8.2, 1.2, 1.4, "hazard"),
        ])
    if tier >= 3:
        head_boxes.extend([
            # Twin auxiliary side sprayers + top reactor vat
            b_center(-4.0, 5.2, -5.4, 2.4, 2.4, 4.6, "dark_iron", muzzle=True),
            b_center(4.0, 5.2, -5.4, 2.4, 2.4, 4.6, "dark_iron", muzzle=True),
            b_center(0, 10.6, 0.4, 5.4, 3.4, 4.6, "glow_green"),
            b_center(0, 13.8, 0.4, 6.0, 1.0, 5.2, "obsidian"),
            b_center(0, 11.4, -2.0, 3.2, 1.4, 0.8, "hazard"),
        ])
    return TurretBlueprint(
        model_id="acid_eater" if tier == 1 else f"acid_eater_level{tier}",
        tex_name=f"acid_eater_level{tier}",
        placer_ids=[f"acid_eater_level{tier}"],
        yaw_parts=["T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("T", (0, 6.4, 0), head_boxes),
        ],
    )


def bp_sticky_bomb() -> TurretBlueprint:
    """5-Cell Honeycomb Nether Sticky-Bomb Battery (25 cubes)."""
    base_boxes = [
        b_center(0, 0, 0, 12.6, 2.2, 12.6, "nether_brick"),
        b_center(0, 2.2, 0, 10.0, 1.6, 10.0, "obsidian"),
        b_center(-5.4, 0, -5.4, 2.4, 2.8, 2.4, "brass"),
        b_center(5.4, 0, -5.4, 2.4, 2.8, 2.4, "brass"),
        b_center(-5.4, 0, 5.4, 2.4, 2.8, 2.4, "brass"),
        b_center(5.4, 0, 5.4, 2.4, 2.8, 2.4, "brass"),
    ]
    yoke_boxes = [
        b_center(0, 3.8, 0, 7.6, 2.0, 7.6, "dark_iron"),
        b_center(-4.4, 5.2, 0.6, 1.8, 5.4, 4.2, "nether_brick"),
        b_center(4.4, 5.2, 0.6, 1.8, 5.4, 4.2, "nether_brick"),
    ]
    pod_boxes = [
        # Heavy armored 5-tube launcher housing
        b_center(0, 6.2, 1.2, 8.8, 7.0, 7.4, "obsidian"),
        b_center(0, 5.8, -2.6, 9.6, 7.8, 1.8, "nether_brick"),       # Armored honeycomb faceplate
        b_center(0, 13.4, 1.0, 7.4, 1.2, 5.8, "hazard"),             # Top caution lid
        # 5 Visible Glowing Sticky-Bomb Warheads in 5-cell pattern!
        b_center(-2.6, 10.4, -3.8, 2.0, 2.0, 1.6, "glow_orange"),
        b_center(2.6, 10.4, -3.8, 2.0, 2.0, 1.6, "glow_orange"),
        b_center(0.0, 8.6, -4.0, 2.2, 2.2, 1.8, "glow_red"),
        b_center(-2.6, 6.8, -3.8, 2.0, 2.0, 1.6, "glow_orange"),
        b_center(2.6, 6.8, -3.8, 2.0, 2.0, 1.6, "glow_orange"),
        # Rear propellant canisters & blast shield
        b_center(-2.4, 7.2, 5.6, 2.6, 4.8, 2.6, "copper"),
        b_center(2.4, 7.2, 5.6, 2.6, 4.8, 2.6, "copper"),
        b_center(0, 8.6, 5.4, 1.8, 2.2, 1.8, "glow_magenta"),
        # Side armor fins
        b_center(-5.0, 7.2, 0.8, 1.2, 4.8, 5.4, "brass"),
        b_center(5.0, 7.2, 0.8, 1.2, 4.8, 5.4, "brass"),
    ]
    return TurretBlueprint(
        model_id="sticky_bomb",
        tex_name="sticky_bomb_battery",
        placer_ids=["sticky_bomb_battery"],
        yaw_parts=["D", "T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("D", (0, 3.8, 0), yoke_boxes),
            Part("T", (0, 9.6, 0), pod_boxes),
        ],
    )


def bp_cloud_cannon() -> TurretBlueprint:
    """Floating Runic Marble & Wind-Core Cloud Cannon (24 cubes, orbiting ORBIT ring)."""
    base_boxes = [
        b_center(0, 0, 0, 12.0, 2.0, 12.0, "cloud_marble"),
        b_center(0, 2.0, 0, 9.2, 1.4, 9.2, "gold_trim"),
        b_center(-5.0, 0, -5.0, 2.4, 3.2, 2.4, "cloud_marble"),
        b_center(5.0, 0, -5.0, 2.4, 3.2, 2.4, "cloud_marble"),
        b_center(-5.0, 0, 5.0, 2.4, 3.2, 2.4, "cloud_marble"),
        b_center(5.0, 0, 5.0, 2.4, 3.2, 2.4, "cloud_marble"),
        b_center(0, 3.4, 0, 4.6, 1.8, 4.6, "glow_cyan"),             # Levitation pad
    ]
    # Floating upper turret head (physically levitates above base!)
    head_boxes = [
        b_center(0, 7.2, 0.8, 7.4, 5.6, 8.0, "cloud_marble"),
        b_center(0, 7.6, 0.8, 8.0, 1.2, 6.4, "gold_trim"),
        b_center(0, 7.8, -5.6, 4.8, 4.6, 5.8, "cloud_marble", muzzle=True),
        b_center(0, 7.4, -8.4, 5.8, 5.4, 1.6, "gold_trim"),
        b_center(0, 8.8, -8.8, 2.8, 2.6, 0.8, "glow_ice"),           # Wind vortex muzzle
        b_center(0, 12.8, 0.8, 4.6, 2.0, 4.6, "cloud_marble"),
        b_center(0, 14.4, 0.8, 2.4, 2.0, 2.4, "glow_violet"),        # Levitation crystal crest
        b_center(-4.4, 8.6, 0.6, 1.4, 3.0, 5.2, "glow_ice"),
        b_center(4.4, 8.6, 0.6, 1.4, 3.0, 5.2, "glow_ice"),
        b_center(0, 8.2, 5.4, 4.4, 3.6, 1.8, "gold_trim"),
    ]
    # Hovering counter-orbiting cloud-stone runes (ORBIT!)
    oy = 5.4
    orbit_boxes = [
        b_center(-6.2, oy, 0, 1.6, 1.6, 3.4, "cloud_marble"),
        b_center(6.2, oy, 0, 1.6, 1.6, 3.4, "cloud_marble"),
        b_center(0, oy, -6.2, 3.4, 1.6, 1.6, "glow_cyan"),
        b_center(0, oy, 6.2, 3.4, 1.6, 1.6, "glow_cyan"),
    ]
    return TurretBlueprint(
        model_id="cloud_cannon",
        tex_name="cloud_cannon",
        placer_ids=["cloud_cannon"],
        yaw_parts=["T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes, children=[
                Part("ORBIT", (0, oy, 0), orbit_boxes),
            ]),
            Part("T", (0, 10.0, 0), head_boxes),
        ],
    )


def bp_candy(tier: int) -> TurretBlueprint:
    """Confectionery Candy-Cane Rotary Turret Lv1 & Lv2 (22 / 28 cubes)."""
    base_boxes = [
        b_center(0, 0, 0, 12.0 + tier, 2.4, 12.0 + tier, "candy_mint"),
        b_center(0, 2.4, 0, 9.8 + tier * 0.5, 1.6, 9.8 + tier * 0.5, "candy_pink"),
        b_center(-5.0, 0, -5.0, 2.4, 2.8, 2.4, "candy_stripe"),
        b_center(5.0, 0, -5.0, 2.4, 2.8, 2.4, "candy_stripe"),
        b_center(-5.0, 0, 5.0, 2.4, 2.8, 2.4, "candy_stripe"),
        b_center(5.0, 0, 5.0, 2.4, 2.8, 2.4, "candy_stripe"),
    ]
    yoke_boxes = [
        b_center(0, 4.0, 0, 7.6, 1.8, 7.6, "candy_stripe"),
        b_center(-4.0, 5.2, 0.4, 1.6, 4.8, 3.8, "candy_pink"),
        b_center(4.0, 5.2, 0.4, 1.6, 4.8, 3.8, "candy_pink"),
    ]
    head_boxes = [
        b_center(0, 6.0, 1.0, 7.4 + tier, 5.4, 7.8, "candy_pink"),
        # Top Honey-Glass Candy Hopper Jar!
        b_center(0, 11.4, 1.2, 5.4, 4.2, 5.4, "honey_glass"),
        b_center(0, 15.6, 1.2, 6.0, 1.2, 6.0, "candy_mint"),
        b_center(0, 16.8, 1.2, 2.4, 1.4, 2.4, "glow_gold"),
        b_center(0, 7.0, 5.4, 4.4, 3.4, 1.8, "candy_mint"),
    ]
    if tier == 1:
        head_boxes.extend([
            b_center(0, 6.6, -5.8, 4.4, 4.4, 6.8, "candy_stripe", muzzle=True),
            b_center(0, 6.2, -9.0, 5.4, 5.2, 1.6, "candy_mint"),
            b_center(0, 7.8, -1.8, 2.6, 1.4, 1.2, "glow_magenta"),
        ])
        children = []
    else:
        head_boxes.extend([
            # Twin Candy-Cane Barrels + Side Honey Boost Canisters!
            b_center(-2.4, 6.8, -6.4, 3.2, 3.4, 7.6, "candy_stripe", muzzle=True),
            b_center(2.4, 6.8, -6.4, 3.2, 3.4, 7.6, "candy_stripe", muzzle=True),
            b_center(-2.4, 6.4, -10.0, 4.0, 4.2, 1.6, "gold_trim"),
            b_center(2.4, 6.4, -10.0, 4.0, 4.2, 1.6, "gold_trim"),
            b_center(-5.0, 7.0, 1.0, 2.2, 3.8, 3.4, "honey_glass"),
            b_center(5.0, 7.0, 1.0, 2.2, 3.8, 3.4, "honey_glass"),
            b_center(0, 8.2, -3.2, 2.0, 1.8, 1.4, "glow_magenta"),
        ])
        # Spinning Lollipop Finial on top of Lv2 jar!
        ry = 17.8
        children = [Part("ROTOR", (0, ry, 1.2), [
            b_center(0, ry, 1.2, 6.8, 1.0, 1.4, "glow_magenta"),
            b_center(0, ry, 1.2, 1.4, 1.0, 6.8, "glow_gold"),
        ])]
    return TurretBlueprint(
        model_id="candy_turret" if tier == 1 else "candy_turret_level2",
        tex_name=f"candy_turret_level{tier}",
        placer_ids=[f"candy_turret_level{tier}"],
        yaw_parts=["D", "T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("D", (0, 4.0, 0), yoke_boxes),
            Part("T", (0, 8.6, 0), head_boxes, children=children),
        ],
    )


def bp_ice_cannon(tier: int) -> TurretBlueprint:
    """3-Tier Frost-Crystal Cryo Cannon Evolution (20 / 25 / 30 cubes)."""
    base_mat = {1: "deep_ice", 2: "navy_armor", 3: "platinum"}[tier]
    shell_mat = {1: "frosted_ice", 2: "frosted_ice", 3: "deep_ice"}[tier]
    trim_mat = {1: "steel", 2: "light_steel", 3: "platinum"}[tier]

    base_boxes = [
        b_center(0, 0, 0, 12.0 + tier * 0.4, 2.2, 12.0 + tier * 0.4, base_mat),
        b_center(0, 2.2, 0, 9.6, 1.6, 9.6, trim_mat),
        b_center(-5.0, 0, -5.0, 2.4, 2.8, 2.4, "frosted_ice"),
        b_center(5.0, 0, -5.0, 2.4, 2.8, 2.4, "frosted_ice"),
        b_center(-5.0, 0, 5.0, 2.4, 2.8, 2.4, "frosted_ice"),
        b_center(5.0, 0, 5.0, 2.4, 2.8, 2.4, "frosted_ice"),
    ]
    yoke_boxes = [
        b_center(0, 3.8, 0, 7.6, 2.0, 7.6, "dark_iron"),
        b_center(-4.2, 5.2, 0.4, 1.8, 5.4, 4.0, trim_mat),
        b_center(4.2, 5.2, 0.4, 1.8, 5.4, 4.0, trim_mat),
    ]
    gun_boxes = [
        b_center(0, 6.2, 1.2, 7.4 + tier * 0.4, 5.6, 8.0, shell_mat),
        b_center(0, 6.8, -5.8, 4.6, 4.6, 7.0 + tier, "deep_ice", muzzle=True),
        b_center(0, 6.4, -9.2 - tier * 0.4, 5.6, 5.4, 1.8, trim_mat),
        b_center(0, 7.6, -9.6 - tier * 0.4, 2.8, 2.6, 0.8, "glow_ice"),
        # Top Cryo Condenser Crystal
        b_center(0, 11.8, 1.0, 3.6, 2.8, 4.0, "glow_ice"),
        b_center(0, 7.0, 5.8, 4.4, 3.8, 1.8, trim_mat),
    ]
    children: List[Part] = []
    if tier >= 2:
        gun_boxes.extend([
            # Twin side liquid-nitrogen cryo cylinders
            b_center(-5.0, 6.6, 1.2, 2.2, 4.2, 5.4, "glow_ice"),
            b_center(5.0, 6.6, 1.2, 2.2, 4.2, 5.4, "glow_ice"),
            b_center(-5.0, 6.4, 1.2, 2.6, 1.0, 4.2, trim_mat),
            b_center(5.0, 6.4, 1.2, 2.6, 1.0, 4.2, trim_mat),
            b_center(0, 14.4, 1.0, 2.0, 2.0, 2.0, "frosted_ice"),
        ])
    if tier >= 3:
        gun_boxes.extend([
            # Platinum glacial crown prongs + glowing cryo rails!
            b_center(-3.6, 7.4, -7.8, 1.4, 2.4, 7.4, "platinum"),
            b_center(3.6, 7.4, -7.8, 1.4, 2.4, 7.4, "platinum"),
            b_center(0, 12.2, -6.2, 1.6, 1.4, 8.0, "glow_cyan"),
            b_center(0, 8.0, 7.2, 2.6, 2.4, 1.2, "glow_cyan"),
        ])
        # Spinning glacial prism halo around the muzzle (FAN!)
        fy, fz = 9.0, -7.2
        children.append(Part("FAN", (0, fy, fz), [
            b_center(0, fy + 3.0, fz, 2.6, 1.0, 1.2, "glow_ice"),
            b_center(0, fy - 4.0, fz, 2.6, 1.0, 1.2, "glow_ice"),
            b_center(-3.4, fy - 1.4, fz, 1.0, 2.8, 1.2, "glow_cyan"),
            b_center(3.4, fy - 1.4, fz, 1.0, 2.8, 1.2, "glow_cyan"),
        ]))
    return TurretBlueprint(
        model_id=f"ice_cannon_level{tier}",
        tex_name=f"ice_cannon_level{tier}",
        placer_ids=[f"ice_cannon_level{tier}"],
        yaw_parts=["D", "T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("D", (0, 3.8, 0), yoke_boxes),
            Part("T", (0, 9.0, 0), gun_boxes, children=children),
        ],
    )


# ===========================================================================
# BATCH 4 BLUEPRINTS: Tier-Split Upgrades (Super Crossbow, Crossbow Lv4,
# Acid Crossbow Lv2, Hurricane Lv2, Rapid Electro Lv2)
# ===========================================================================

def bp_crossbow_upgrade(super_tier: bool) -> TurretBlueprint:
    """Differentiated Crossbow Lv4 (Twin-Track Steel-Gold) & Super Crossbow (5-Burst Obsidian-Gold)."""
    armor = "obsidian" if super_tier else "navy_armor"
    trim = "gold_trim" if super_tier else "brass"
    glow = "glow_gold" if super_tier else "glow_cyan"
    base_boxes = [
        b_center(0, 0, 0, 12.4 if not super_tier else 13.4, 2.2, 12.4 if not super_tier else 13.4, armor),
        b_center(0, 2.2, 0, 9.8, 1.6, 9.8, trim),
        b_center(-5.2, 0, -5.2, 2.4, 2.8, 2.4, "steel"),
        b_center(5.2, 0, -5.2, 2.4, 2.8, 2.4, "steel"),
        b_center(-5.2, 0, 5.2, 2.4, 2.8, 2.4, "steel"),
        b_center(5.2, 0, 5.2, 2.4, 2.8, 2.4, "steel"),
    ]
    head_boxes = [
        # Heavy machined crossbow receiver & central stock
        b_center(0, 4.6, 0.8, 6.2, 4.6, 11.4, armor),
        b_center(0, 9.2, 1.6, 4.6, 3.0, 5.6, "dark_iron"),           # Top rotary bolt magazine
        b_center(0, 10.0, -1.4, 2.6, 1.4, 1.0, glow),                # Glowing laser optic
        # Wide double-tier compound mechanical bow limbs!
        b_center(-6.2, 6.6, -4.4, 7.6, 1.6, 2.2, trim),
        b_center(6.2, 6.6, -4.4, 7.6, 1.6, 2.2, trim),
        b_center(-9.8, 6.4, -3.2, 1.8, 2.0, 3.2, "dark_iron"),       # Left compound cam pulley
        b_center(9.8, 6.4, -3.2, 1.8, 2.0, 3.2, "dark_iron"),        # Right compound cam pulley
        # Tensioned glowing energy bowstring
        b_center(0, 7.0, -1.6, 18.8, 0.8, 0.8, glow),
        # Twin parallel bolt guide rails
        b_center(-1.8, 7.6, -7.2, 1.6, 1.6, 7.6, "light_steel", muzzle=True),
        b_center(1.8, 7.6, -7.2, 1.6, 1.6, 7.6, "light_steel", muzzle=True),
        b_center(0, 6.0, -8.8, 5.4, 1.4, 2.0, trim),                 # Front stabilizer
        b_center(0, 5.6, 7.0, 4.6, 3.2, 1.8, trim),                  # Rear stock butt
    ]
    if super_tier:
        head_boxes.extend([
            # Upper second compound bow tier + 5-burst gold bolt drum + twin glow tips!
            b_center(-5.6, 9.2, -4.8, 6.8, 1.4, 1.8, "platinum"),
            b_center(5.6, 9.2, -4.8, 6.8, 1.4, 1.8, "platinum"),
            b_center(0, 12.2, 1.6, 5.6, 2.4, 4.4, "gold_trim"),
            b_center(0, 9.4, -7.4, 1.4, 1.4, 7.2, "glow_cyan"),
            b_center(-9.8, 7.0, -4.8, 1.2, 1.2, 1.2, "glow_gold"),
            b_center(9.8, 7.0, -4.8, 1.2, 1.2, 1.2, "glow_gold"),
        ])
    return TurretBlueprint(
        model_id="super_crossbow_turret" if super_tier else "crossbow_level4",
        tex_name="super_crossbow_turret" if super_tier else "crossbow_turret_level4",
        placer_ids=["super_crossbow_turret" if super_tier else "crossbow_turret_level4"],
        yaw_parts=["T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("T", (0, 7.2, 0), head_boxes),
        ],
    )


def bp_acid_crossbow_lv2() -> TurretBlueprint:
    """Twin-Vat Corrosive Acid Crossbow Lv2 (24 cubes)."""
    base_boxes = [
        b_center(0, 0, 0, 12.2, 2.2, 12.2, "acid_metal"),
        b_center(0, 2.2, 0, 9.6, 1.6, 9.6, "copper_oxid"),
        b_center(-5.0, 0, -5.0, 2.4, 2.8, 2.4, "copper"),
        b_center(5.0, 0, -5.0, 2.4, 2.8, 2.4, "copper"),
        b_center(-5.0, 0, 5.0, 2.4, 2.8, 2.4, "copper"),
        b_center(5.0, 0, 5.0, 2.4, 2.8, 2.4, "copper"),
    ]
    head_boxes = [
        b_center(0, 4.4, 0.8, 6.6, 4.8, 10.6, "acid_metal"),
        b_center(0, 7.4, -6.6, 3.0, 2.0, 7.4, "copper", muzzle=True),
        b_center(0, 8.6, -6.4, 1.2, 1.0, 6.8, "glow_green"),         # Venom-coated bolt channel
        # Oxidized copper bow arms
        b_center(-6.0, 6.8, -4.4, 7.2, 1.6, 2.0, "copper_oxid"),
        b_center(6.0, 6.8, -4.4, 7.2, 1.6, 2.0, "copper_oxid"),
        b_center(-9.4, 6.4, -3.4, 1.6, 2.2, 2.8, "brass"),
        b_center(9.4, 6.4, -3.4, 1.6, 2.2, 2.8, "brass"),
        b_center(0, 7.2, -1.8, 17.8, 0.8, 0.8, "glow_green"),        # Acid energy string
        # Twin side pressurized glowing acid vials!
        b_center(-4.4, 5.4, 2.4, 2.4, 4.4, 3.6, "glow_green"),
        b_center(4.4, 5.4, 2.4, 2.4, 4.4, 3.6, "glow_green"),
        b_center(-4.4, 9.8, 2.4, 2.8, 0.9, 4.0, "dark_iron"),
        b_center(4.4, 9.8, 2.4, 2.8, 0.9, 4.0, "dark_iron"),
        b_center(0, 9.2, 1.4, 4.0, 2.2, 4.8, "hazard"),              # Top drip manifold
        b_center(0, 5.6, 6.6, 4.4, 3.2, 1.6, "copper"),
    ]
    return TurretBlueprint(
        model_id="acid_crossbow_level2",
        tex_name="acid_crossbow_turret_level2",
        placer_ids=["acid_crossbow_turret_level2"],
        yaw_parts=["T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("T", (0, 7.0, 0), head_boxes),
        ],
    )


def bp_hurricane_lv2() -> TurretBlueprint:
    """Aero-Winged Cyclone Hurricane Ballista Lv2 (25 cubes, spinning tail vortex FAN)."""
    base_boxes = [
        b_center(0, 0, 0, 12.0, 2.0, 12.0, "light_steel"),
        b_center(0, 2.0, 0, 9.4, 1.6, 9.4, "navy_armor"),
        b_center(-5.0, 0, -5.0, 2.4, 2.8, 2.4, "platinum"),
        b_center(5.0, 0, -5.0, 2.4, 2.8, 2.4, "platinum"),
        b_center(-5.0, 0, 5.0, 2.4, 2.8, 2.4, "platinum"),
        b_center(5.0, 0, 5.0, 2.4, 2.8, 2.4, "platinum"),
    ]
    head_boxes = [
        b_center(0, 4.8, 0.6, 6.0, 4.6, 11.2, "navy_armor"),
        b_center(0, 7.0, -7.2, 3.2, 2.4, 7.6, "platinum", muzzle=True),
        b_center(0, 8.6, -6.6, 1.4, 1.0, 7.2, "glow_cyan"),          # Wind-lance rail
        # Twin swept aerodynamic wing-bow limbs
        b_center(-6.2, 6.8, -3.6, 7.6, 1.4, 2.6, "cloud_marble"),
        b_center(6.2, 6.8, -3.6, 7.6, 1.4, 2.6, "cloud_marble"),
        b_center(-8.6, 8.2, -1.8, 4.6, 1.2, 2.2, "glow_ice"),        # Glowing cyan aero winglets
        b_center(8.6, 8.2, -1.8, 4.6, 1.2, 2.2, "glow_ice"),
        b_center(0, 7.2, -1.0, 18.2, 0.8, 0.8, "glow_cyan"),         # Gale energy string
        b_center(0, 9.4, 1.2, 4.2, 2.4, 5.2, "cloud_marble"),        # Dorsal cowl
        b_center(0, 10.6, 1.2, 2.2, 1.4, 3.4, "glow_cyan"),
        b_center(-3.6, 6.2, 2.2, 1.4, 2.2, 5.4, "platinum"),
        b_center(3.6, 6.2, 2.2, 1.4, 2.2, 5.4, "platinum"),
    ]
    fy, fz = 7.2, 7.0
    fan_boxes = [
        b_center(0, fy - 0.9, fz, 1.8, 1.8, 1.6, "platinum"),
        b_center(0, fy - 0.5, fz + 0.3, 6.0, 1.0, 0.8, "glow_ice"),
        b_center(0, fy - 3.0, fz + 0.3, 1.0, 6.0, 0.8, "glow_ice"),
    ]
    return TurretBlueprint(
        model_id="hurricane_level2",
        tex_name="hurricane_ballista_level2",
        placer_ids=["hurricane_ballista_level2"],
        yaw_parts=["T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("T", (0, 7.2, 0), head_boxes, children=[
                Part("FAN", (0, fy, fz), fan_boxes),
            ]),
        ],
    )


def bp_rapid_electro_lv2() -> TurretBlueprint:
    """Twin-Barrel Rotary Arc Accelerator Rapid Electro Lv2 (26 cubes, spinning FAN coils)."""
    base_boxes = [
        b_center(0, 0, 0, 12.6, 2.2, 12.6, "navy_armor"),
        b_center(0, 2.2, 0, 10.0, 1.6, 10.0, "dark_iron"),
        b_center(-5.2, 0, -5.2, 2.4, 2.8, 2.4, "copper"),
        b_center(5.2, 0, -5.2, 2.4, 2.8, 2.4, "copper"),
        b_center(-5.2, 0, 5.2, 2.4, 2.8, 2.4, "copper"),
        b_center(5.2, 0, 5.2, 2.4, 2.8, 2.4, "copper"),
    ]
    yoke_boxes = [
        b_center(0, 3.8, 0, 7.6, 2.0, 7.6, "steel"),
        b_center(-4.4, 5.2, 0.6, 1.6, 5.2, 4.0, "navy_armor"),
        b_center(4.4, 5.2, 0.6, 1.6, 5.2, 4.0, "navy_armor"),
    ]
    gun_boxes = [
        b_center(0, 6.2, 1.4, 8.6, 5.6, 8.0, "navy_armor"),
        # Twin parallel electric accelerator barrels
        b_center(-2.4, 7.4, -6.8, 2.4, 2.4, 9.6, "gunmetal", muzzle=True),
        b_center(2.4, 7.4, -6.8, 2.4, 2.4, 9.6, "gunmetal", muzzle=True),
        b_center(-2.4, 7.0, -9.6, 3.0, 3.0, 1.4, "copper"),
        b_center(2.4, 7.0, -9.6, 3.0, 3.0, 1.4, "copper"),
        # Glowing plasma arc strips between barrels
        b_center(0, 7.8, -6.6, 1.4, 1.4, 8.6, "glow_cyan"),
        # Rear twin high-voltage capacitor canisters
        b_center(-2.6, 7.0, 6.4, 2.8, 4.4, 2.6, "glow_violet"),
        b_center(2.6, 7.0, 6.4, 2.8, 4.4, 2.6, "glow_violet"),
        b_center(0, 11.8, 1.2, 5.6, 2.2, 5.2, "dark_iron"),
        b_center(0, 12.6, -1.6, 3.4, 1.2, 1.0, "glow_cyan"),         # Heat-spin visor
        b_center(-4.8, 7.6, 1.4, 1.2, 3.0, 5.0, "copper"),
        b_center(4.8, 7.6, 1.4, 1.2, 3.0, 5.0, "copper"),
    ]
    fy, fz = 8.6, -5.8
    fan_boxes = [
        b_center(0, fy + 2.4, fz, 5.6, 0.9, 1.2, "glow_violet"),
        b_center(0, fy - 3.3, fz, 5.6, 0.9, 1.2, "glow_violet"),
        b_center(-4.2, fy - 1.2, fz, 1.0, 2.6, 1.2, "glow_cyan"),
        b_center(4.2, fy - 1.2, fz, 1.0, 2.6, 1.2, "glow_cyan"),
    ]
    return TurretBlueprint(
        model_id="rapid_electro_level2",
        tex_name="rapid_electro_turret_level2",
        placer_ids=["rapid_electro_turret_level2"],
        yaw_parts=["D", "T"],
        pitch_parts=["T"],
        parts=[
            Part("BASE", (0, 0, 0), base_boxes),
            Part("D", (0, 3.8, 0), yoke_boxes),
            Part("T", (0, 8.6, 0), gun_boxes, children=[
                Part("FAN", (0, fy, fz), fan_boxes),
            ]),
        ],
    )


def generate_legacy_glowmasks() -> List[str]:
    """Generates tasteful, low-coverage (~3-12%) emissive _glow.png masks for detailed
    original Blockbench models by extracting only genuine high-saturation crystal/lava/acid/
    energy/optic pixels without touching neutral stone/metal/wood surfaces."""
    rules = [
        # (filename, predicate(r,g,b), boost_rgb_or_None)
        ("amethyst_cannon.png", lambda r, g, b: (b > g + 10 and r > g + 8 and b > 115), (205, 130, 255)),
        ("modified_amethyst_cannon.png", lambda r, g, b: (b > g + 10 and r > g + 8 and b > 115), (235, 110, 255)),
        ("tyrant_cannon_level1.png", lambda r, g, b: r > 122 and (r - b) > 60 and g < 85, (255, 118, 42)),
        ("tyrant_cannon_level2.png", lambda r, g, b: r > 122 and (r - b) > 60 and g < 85, (255, 142, 48)),
        ("firework_launcher.png", lambda r, g, b: r > 142 and g < 60 and b < 60, (255, 92, 68)),
        ("modified_firework_launcher.png", lambda r, g, b: r > 110 and g < 65 and b < 25, (255, 112, 42)),
        ("acid_mortar_level1.png", lambda r, g, b: g > 145 and (g - r) > 22 and (g - b) > 25, (112, 255, 118)),
        ("acid_mortar_level2.png", lambda r, g, b: g > 145 and (g - r) > 22 and (g - b) > 25, (112, 255, 118)),
        ("acid_crossbow_turret_level1.png", lambda r, g, b: g > 145 and (g - r) > 22 and (g - b) > 25, (112, 255, 118)),
        ("dart_launcher_level2.png", lambda r, g, b: g > 145 and (g - r) > 22 and (g - b) > 22, (112, 255, 118)),
        ("biological_jamming_device.png", lambda r, g, b: r > 180 and g > 115 and b < 105, (255, 185, 95)),
        ("clockwork_barracks.png", lambda r, g, b: (r > 215 and g > 175 and b < 115), (255, 224, 108)),
        ("test_robot.png", lambda r, g, b: (r > 200 and g < 85 and b < 85) or (g > 170 and r < 115 and b < 105), None),
    ]
    created: List[str] = []
    tex_dir = ASSETS / "textures/entity/turret"
    for fname, pred, boost in rules:
        src = tex_dir / fname
        if not src.exists():
            continue
        im = Image.open(src).convert("RGBA")
        out = Image.new("RGBA", im.size, (0, 0, 0, 0))
        sp = im.load()
        op = out.load()
        lit = 0
        for y in range(im.height):
            for x in range(im.width):
                r, g, b, a = sp[x, y]
                if a > 128 and pred(r, g, b):
                    if boost is not None:
                        op[x, y] = (boost[0], boost[1], boost[2], 210)
                    else:
                        op[x, y] = (r, g, b, a)
                    lit += 1
        if lit > 0:
            out.save(src.with_name(src.stem + "_glow.png"))
            created.append(f"textures/entity/turret/{fname}")
            print(f"Glowmask {fname:36s} -> {lit:4d} glowing px")
    return created


def all_blueprints() -> List[TurretBlueprint]:
    # Batch 1 + Batch 2 blueprints
    return [
        # Batch 1: Core Classic Frontline Turrets
        bp_cannon(1),
        bp_cannon(2),
        bp_cannon(3),
        bp_cannon(4),
        bp_sentry(1),
        bp_sentry(2),
        bp_plasma_rail(1),
        bp_plasma_rail(2),
        # Batch 2: 7 Classic TD Star Turrets
        bp_sparky_cannon(),
        bp_scattershot(),
        bp_air_sweeper(),
        bp_glaive_ricochet(),
        bp_log_launcher(),
        bp_spike_factory(),
        bp_magnetic_disarmer(),
        # Batch 3: Minimal Legacy Acid / Nether / Candy / Ice Turrets
        bp_acid_eater(1),
        bp_acid_eater(2),
        bp_acid_eater(3),
        bp_sticky_bomb(),
        bp_cloud_cannon(),
        bp_candy(1),
        bp_candy(2),
        bp_ice_cannon(1),
        bp_ice_cannon(2),
        bp_ice_cannon(3),
        # Batch 4: Tier-Split Upgrades (eliminating duplicate higher-tier silhouettes)
        bp_crossbow_upgrade(False),
        bp_crossbow_upgrade(True),
        bp_acid_crossbow_lv2(),
        bp_hurricane_lv2(),
        bp_rapid_electro_lv2(),
    ]


def main() -> None:
    bps = all_blueprints()
    glow_textures: List[str] = []

    for bp in bps:
        albedo, glow, has_glow = render_atlas(bp)
        tex_path = ASSETS / "textures/entity/turret" / f"{bp.tex_name}.png"
        tex_path.parent.mkdir(parents=True, exist_ok=True)
        albedo.save(tex_path)

        glow_path = ASSETS / "textures/entity/turret" / f"{bp.tex_name}_glow.png"
        if has_glow:
            glow.save(glow_path)
            glow_textures.append(f"textures/entity/turret/{bp.tex_name}.png")
        elif glow_path.exists():
            glow_path.unlink()

        # Export matching 3D item model JSON + item texture for every linked placer
        item_model = build_item_model_json(bp)
        custom_path = ASSETS / "models/custom" / f"{bp.model_id}_3d.json"
        custom_path.parent.mkdir(parents=True, exist_ok=True)
        custom_path.write_text(json.dumps(item_model, indent=2) + "\n")

        item_tex = ASSETS / "textures/block" / f"{bp.model_id}_item.png"
        item_tex.parent.mkdir(parents=True, exist_ok=True)
        albedo.save(item_tex)

        for pid in bp.placer_ids:
            placer_model = ASSETS / "models/item" / f"{pid}_placer.json"
            placer_model.write_text(json.dumps({
                "parent": f"silence_turrets:custom/{bp.model_id}_3d",
                "textures": {
                    "0": f"silence_turrets:block/{bp.model_id}_item",
                    "particle": f"silence_turrets:block/{bp.model_id}_item",
                },
            }, indent=2) + "\n")

        print(f"Sculpted {bp.model_id:24s} -> cubes={len(all_boxes(bp.parts)):2d} glow={has_glow} placers={bp.placer_ids}")

    JAVA_OUT.write_text(emit_java(bps))

    # Also generate UV-matched hostile variant texture for modified_sentry_gun (shares sentry_gun geometry!)
    hostile_sentry = bp_sentry(1)
    for box in all_boxes(hostile_sentry.parts):
        if box.mat == "military_olive":
            box.mat = "obsidian"
        elif box.mat == "steel":
            box.mat = "dark_iron"
        elif box.mat == "hazard":
            box.mat = "sentry_red"
    h_alb, h_glow, h_has = render_atlas(hostile_sentry)
    h_alb.save(ASSETS / "textures/entity/turret/modified_sentry_gun.png")
    if h_has:
        h_glow.save(ASSETS / "textures/entity/turret/modified_sentry_gun_glow.png")
        glow_textures.append("textures/entity/turret/modified_sentry_gun.png")

    glow_textures.extend(generate_legacy_glowmasks())

    print(f"\nWrote {JAVA_OUT.relative_to(ROOT)} ({len(bps)} sculpted models).")
    print("Emissive textures to ensure in BaseTurretRenderer.GLOWING_TEXTURES:")
    for gt in glow_textures:
        print(f'  "{gt}",')


if __name__ == "__main__":
    main()
