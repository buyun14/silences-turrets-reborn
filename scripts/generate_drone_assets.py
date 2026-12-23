#!/usr/bin/env python3
"""
Generates all 8 Phase 1 Portable Companion Drone assets for Silence's Turrets Reborn:
1. common/src/main/java/com/silenceturrets/client/model/DroneModels.java
2. 8x 128x128 entity textures (textures/entity/drone/<id>.png) + 8x emissive _glow.png
3. 8x synced 3D item models (models/item/<id>.json + items/<id>.json)
4. 8x survival crafting recipes (data/silence_turrets/recipe/<id>.json)
"""

from __future__ import annotations

import json
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import Dict, List, Tuple

SCRIPT_DIR = Path(__file__).resolve().parent
sys.path.insert(0, str(SCRIPT_DIR))

from sculpt_turret_models import (
    ATLAS,
    ASSETS,
    Box,
    Part,
    ROOT,
    TurretBlueprint,
    _emit_part_java,
    all_boxes,
    b_center,
    b_rect,
    build_item_model_json,
    pack_boxes,
    render_atlas,
)

JAVA_OUT = ROOT / "common/src/main/java/com/silenceturrets/client/model/DroneModels.java"
DRONE_TEX_DIR = ASSETS / "textures/entity/drone"
BLOCK_TEX_DIR = ASSETS / "textures/block"
ITEM_MODEL_DIR = ASSETS / "models/item"
ITEMS_DEF_DIR = ASSETS / "items"
RECIPE_DIR = ROOT / "common/src/main/resources/data/silence_turrets/recipe"


@dataclass
class DroneSpec:
    drone_id: str
    parts: List[Part]
    rotor_names: List[str]
    recipe_pattern: List[str]
    recipe_key: Dict[str, str]
    item_scale: float = 0.0


def make_rotor(name: str, cx: float, y: float, cz: float, span: float = 4.6,
               hub_mat: str = "steel", blade_mat: str = "light_steel") -> Part:
    """Builds a centered rotor hub + cross-blade part spinning smoothly around its Y pivot."""
    return Part(
        name=name,
        pivot=(cx, y, cz),
        boxes=[
            b_center(cx, y - 0.5, cz, 1.4, 1.2, 1.4, hub_mat),
            b_center(cx, y + 0.35, cz, span, 0.35, 0.9, blade_mat),
            b_center(cx, y + 0.35, cz, 0.9, 0.35, span, blade_mat),
        ],
    )


def add_quad_arms(boxes: List[Box], arm_len: float, y: float, arm_mat: str, ring_mat: str,
                  ring_glow: str | None = None, pod_h: float = 1.6) -> List[Tuple[float, float]]:
    """Adds 4 symmetric diagonal-feel X-arms + motor pods and returns the 4 rotor (cx, cz) coordinates."""
    coords = [(-arm_len, -arm_len), (arm_len, -arm_len), (-arm_len, arm_len), (arm_len, arm_len)]
    # Crossbar struts
    boxes.append(b_center(0, y, -arm_len * 0.55, arm_len * 1.9, 1.0, 1.2, arm_mat))
    boxes.append(b_center(0, y, arm_len * 0.55, arm_len * 1.9, 1.0, 1.2, arm_mat))
    boxes.append(b_center(-arm_len * 0.65, y, 0, 1.2, 1.0, arm_len * 1.7, arm_mat))
    boxes.append(b_center(arm_len * 0.65, y, 0, 1.2, 1.0, arm_len * 1.7, arm_mat))
    for rx, rz in coords:
        boxes.append(b_center(rx, y - 0.3, rz, 2.2, pod_h, 2.2, ring_mat))
        if ring_glow:
            boxes.append(b_center(rx, y - 0.5, rz, 1.2, 0.4, 1.2, ring_glow))
    return coords


# ---------------------------------------------------------------------------
# 1. Assault Hummingbird (Offense - Kinetic Quad-Rotor Gunship)
# ---------------------------------------------------------------------------
def spec_assault_hummingbird() -> DroneSpec:
    body_boxes: List[Box] = [
        # Sleek armored fuselage
        b_center(0, 3.0, 0.2, 5.2, 2.6, 7.6, "dark_iron"),
        b_center(0, 5.4, 0.6, 4.0, 1.2, 5.8, "steel"),
        # Forward slanted nose & cyan optical visor
        b_center(0, 3.4, -4.2, 3.8, 1.9, 2.2, "gunmetal"),
        b_center(0, 4.0, -5.35, 2.8, 1.0, 0.6, "glow_cyan"),
        # Rear thruster pack
        b_center(0, 3.6, 4.4, 3.2, 1.6, 1.4, "gunmetal"),
        b_center(0, 3.8, 5.15, 2.0, 0.8, 0.4, "glow_cyan"),
        # Twin under-slung autocannon barrels with recessed muzzle bores
        b_center(-1.8, 1.8, -2.8, 1.2, 1.2, 5.4, "gunmetal", muzzle=True),
        b_center(1.8, 1.8, -2.8, 1.2, 1.2, 5.4, "gunmetal", muzzle=True),
        b_center(0, 1.9, 0.4, 2.4, 1.2, 3.4, "brass"),
    ]
    coords = add_quad_arms(body_boxes, 5.0, 4.5, "steel", "dark_iron", "glow_cyan")
    rotors = [make_rotor(f"R{i+1}", cx, 6.2, cz, 4.8) for i, (cx, cz) in enumerate(coords)]
    return DroneSpec(
        drone_id="assault_hummingbird",
        parts=[Part("BODY", (0.0, 4.0, 0.0), body_boxes)] + rotors,
        rotor_names=["R1", "R2", "R3", "R4"],
        recipe_pattern=["IPI", "RCR", " B "],
        recipe_key={
            "I": "minecraft:iron_ingot",
            "P": "silence_turrets:precision_components_1",
            "R": "minecraft:redstone",
            "C": "silence_turrets:driving_core_1",
            "B": "minecraft:crossbow",
        },
    )


# ---------------------------------------------------------------------------
# 2. Prism Laser Drone (Offense - Ramping Thermal / Cryo Focus Beam)
# ---------------------------------------------------------------------------
def spec_prism_laser_drone() -> DroneSpec:
    body_boxes: List[Box] = [
        # Obsidian octagonal-feel core
        b_center(0, 2.8, 0.4, 5.6, 3.2, 6.4, "obsidian"),
        b_center(0, 5.8, 0.5, 4.2, 1.2, 4.8, "gold_trim"),
        # Glowing central plasma chamber visible on sides
        b_center(0, 3.5, 0.4, 6.1, 1.4, 2.8, "glow_orange"),
        # Golden front optical prism ring + emitter lens
        b_center(0, 2.5, -3.5, 4.2, 3.6, 1.6, "gold_trim"),
        b_center(0, 3.1, -4.5, 2.8, 2.4, 1.2, "dark_iron"),
        b_center(0, 3.5, -5.2, 1.8, 1.6, 0.7, "glow_gold"),
        # Twin angled rear cooling fins
        b_center(-3.0, 3.4, 3.6, 1.0, 2.8, 2.6, "gold_trim"),
        b_center(3.0, 3.4, 3.6, 1.0, 2.8, 2.6, "gold_trim"),
    ]
    coords = add_quad_arms(body_boxes, 4.8, 4.8, "obsidian", "gold_trim", "glow_orange")
    rotors = [make_rotor(f"R{i+1}", cx, 6.5, cz, 4.4, "gold_trim", "platinum") for i, (cx, cz) in enumerate(coords)]
    return DroneSpec(
        drone_id="prism_laser_drone",
        parts=[Part("BODY", (0.0, 4.0, 0.0), body_boxes)] + rotors,
        rotor_names=["R1", "R2", "R3", "R4"],
        recipe_pattern=["GPG", "ACA", " Q "],
        recipe_key={
            "G": "minecraft:gold_ingot",
            "P": "silence_turrets:precision_components_2",
            "A": "minecraft:amethyst_shard",
            "C": "silence_turrets:nether_core_1",
            "Q": "minecraft:blaze_rod",
        },
    )


# ---------------------------------------------------------------------------
# 3. Cryo Mist Drone (Offense/CC - Twin Pressurized Frost Sprayer)
# ---------------------------------------------------------------------------
def spec_cryo_mist_drone() -> DroneSpec:
    body_boxes: List[Box] = [
        # Main cryo chassis
        b_center(0, 3.0, 0.2, 4.8, 3.0, 6.6, "steel"),
        b_center(0, 5.8, 0.2, 3.6, 1.0, 5.0, "frosted_ice"),
        # Twin side pressurized cryo canisters
        b_center(-3.4, 2.8, 0.4, 2.2, 2.6, 5.4, "frosted_ice"),
        b_center(3.4, 2.8, 0.4, 2.2, 2.6, 5.4, "frosted_ice"),
        b_center(-3.4, 3.4, 0.4, 2.5, 1.2, 2.2, "glow_ice"),
        b_center(3.4, 3.4, 0.4, 2.5, 1.2, 2.2, "glow_ice"),
        # Wide twin front cryo mist nozzles
        b_center(-1.8, 2.4, -4.0, 1.8, 1.8, 2.4, "deep_ice", muzzle=True),
        b_center(1.8, 2.4, -4.0, 1.8, 1.8, 2.4, "deep_ice", muzzle=True),
        b_center(0, 4.4, -3.5, 2.6, 1.0, 0.8, "glow_ice"),
    ]
    coords = add_quad_arms(body_boxes, 5.0, 5.2, "deep_ice", "steel", "glow_ice")
    rotors = [make_rotor(f"R{i+1}", cx, 6.9, cz, 4.6, "deep_ice", "frosted_ice") for i, (cx, cz) in enumerate(coords)]
    return DroneSpec(
        drone_id="cryo_mist_drone",
        parts=[Part("BODY", (0.0, 4.0, 0.0), body_boxes)] + rotors,
        rotor_names=["R1", "R2", "R3", "R4"],
        recipe_pattern=["BGB", "PCP", " I "],
        recipe_key={
            "B": "minecraft:blue_ice",
            "G": "minecraft:glass",
            "P": "silence_turrets:precision_components_1",
            "C": "silence_turrets:driving_core_2",
            "I": "minecraft:packed_ice",
        },
    )


# ---------------------------------------------------------------------------
# 4. Micro Swarm Pod (Swarm - Compact Wasp Micro-Drone x3!)
# ---------------------------------------------------------------------------
def spec_micro_swarm_pod() -> DroneSpec:
    body_boxes: List[Box] = [
        # Agile compact wasp body
        b_center(0, 3.4, 0.0, 3.4, 2.2, 5.4, "hazard"),
        b_center(0, 4.6, 0.4, 2.6, 1.1, 4.0, "dark_iron"),
        # Glowing amber mono-eye visor
        b_center(0, 4.0, -2.9, 2.2, 1.0, 0.7, "glow_gold"),
        # Under-slung stinger dart barrel
        b_center(0, 2.2, -2.2, 1.1, 1.1, 3.8, "gunmetal", muzzle=True),
        # Twin side duct nacelles
        b_center(-2.8, 3.8, 0.0, 2.2, 1.4, 2.2, "dark_iron"),
        b_center(2.8, 3.8, 0.0, 2.2, 1.4, 2.2, "dark_iron"),
        b_center(-2.8, 3.5, 0.0, 1.2, 0.4, 1.2, "glow_orange"),
        b_center(2.8, 3.5, 0.0, 1.2, 0.4, 1.2, "glow_orange"),
    ]
    r1 = make_rotor("R1", -2.8, 5.4, 0.0, 3.8, "gold_trim", "platinum")
    r2 = make_rotor("R2", 2.8, 5.4, 0.0, 3.8, "gold_trim", "platinum")
    return DroneSpec(
        drone_id="micro_swarm_pod",
        parts=[Part("BODY", (0.0, 4.0, 0.0), body_boxes), r1, r2],
        rotor_names=["R1", "R2"],
        recipe_pattern=["HPH", "RCR", "GGG"],
        recipe_key={
            "H": "minecraft:honeycomb",
            "P": "silence_turrets:precision_components_1",
            "R": "minecraft:redstone",
            "C": "silence_turrets:driving_core_2",
            "G": "minecraft:gold_ingot",
        },
        item_scale=1.15,
    )


# ---------------------------------------------------------------------------
# 5. Medic Repair Drone (Defense - Cloud-White & Emerald Rescue Pod)
# ---------------------------------------------------------------------------
def spec_medic_repair_drone() -> DroneSpec:
    body_boxes: List[Box] = [
        # Clean rounded white medical housing
        b_center(0, 3.0, 0.0, 5.8, 3.2, 5.8, "cloud_marble"),
        b_center(0, 2.2, 0.0, 4.0, 1.0, 4.0, "steel"),
        # Signature glowing emerald medical cross on top
        b_center(0, 6.2, 0.0, 3.6, 0.7, 1.2, "glow_green"),
        b_center(0, 6.2, 0.0, 1.2, 0.7, 3.6, "glow_green"),
        # Front visor & ventral nanite heal emitter
        b_center(0, 4.2, -3.1, 3.2, 1.0, 0.5, "glow_green"),
        b_center(0, 1.4, 0.0, 2.2, 0.9, 2.2, "glow_green"),
        # Side emerald status strips
        b_center(-3.05, 4.2, 0.0, 0.4, 0.9, 3.2, "glow_green"),
        b_center(3.05, 4.2, 0.0, 0.4, 0.9, 3.2, "glow_green"),
    ]
    coords = add_quad_arms(body_boxes, 4.8, 4.6, "cloud_marble", "light_steel", "glow_green")
    rotors = [make_rotor(f"R{i+1}", cx, 6.3, cz, 4.5, "cloud_marble", "platinum") for i, (cx, cz) in enumerate(coords)]
    return DroneSpec(
        drone_id="medic_repair_drone",
        parts=[Part("BODY", (0.0, 4.0, 0.0), body_boxes)] + rotors,
        rotor_names=["R1", "R2", "R3", "R4"],
        recipe_pattern=["EGE", "PCP", " Q "],
        recipe_key={
            "E": "minecraft:emerald",
            "G": "minecraft:glistering_melon_slice",
            "P": "silence_turrets:precision_components_1",
            "C": "silence_turrets:driving_core_2",
            "Q": "minecraft:quartz_block",
        },
    )


# ---------------------------------------------------------------------------
# 6. Aegis Interceptor Drone (Defense - CIWS Point-Defense Radar Shield)
# ---------------------------------------------------------------------------
def spec_aegis_interceptor_drone() -> DroneSpec:
    body_boxes: List[Box] = [
        # Heavy angular navy-armored fuselage
        b_center(0, 2.8, 0.0, 6.0, 3.0, 6.4, "navy_armor"),
        b_center(0, 5.6, 0.4, 4.6, 1.2, 4.8, "platinum"),
        # Dorsal CIWS radar array mast & dish
        b_center(0, 6.8, 0.6, 1.4, 1.6, 1.4, "steel"),
        b_center(0, 8.2, 0.4, 4.2, 1.4, 1.0, "platinum"),
        b_center(0, 8.4, -0.2, 2.4, 0.8, 0.5, "glow_cyan"),
        # Twin side energy-shield projector pylons
        b_center(-3.6, 3.0, 0.0, 1.2, 2.6, 4.6, "navy_armor"),
        b_center(3.6, 3.0, 0.0, 1.2, 2.6, 4.6, "navy_armor"),
        b_center(-4.3, 3.5, 0.0, 0.4, 1.6, 3.4, "glow_cyan"),
        b_center(4.3, 3.5, 0.0, 0.4, 1.6, 3.4, "glow_cyan"),
        # Front rapid-tracking CIWS pulse muzzle
        b_center(0, 3.4, -3.8, 2.2, 1.6, 1.8, "gunmetal", muzzle=True),
    ]
    coords = add_quad_arms(body_boxes, 5.2, 4.4, "navy_armor", "platinum", "glow_cyan", pod_h=1.8)
    rotors = [make_rotor(f"R{i+1}", cx, 6.3, cz, 4.6, "navy_armor", "platinum") for i, (cx, cz) in enumerate(coords)]
    return DroneSpec(
        drone_id="aegis_interceptor_drone",
        parts=[Part("BODY", (0.0, 4.0, 0.0), body_boxes)] + rotors,
        rotor_names=["R1", "R2", "R3", "R4"],
        recipe_pattern=["DSD", "PCP", " L "],
        recipe_key={
            "D": "minecraft:diamond",
            "S": "minecraft:shield",
            "P": "silence_turrets:precision_components_2",
            "C": "silence_turrets:driving_core_2",
            "L": "minecraft:lapis_block",
        },
    )


# ---------------------------------------------------------------------------
# 7. Explorer Utility Drone (Utility - Brass & Gold Expedition Lantern)
# ---------------------------------------------------------------------------
def spec_explorer_utility_drone() -> DroneSpec:
    body_boxes: List[Box] = [
        # Brass & steel rugged explorer shell
        b_center(0, 3.0, 0.2, 5.2, 3.0, 5.8, "brass"),
        b_center(0, 5.8, 0.2, 3.8, 1.2, 4.2, "steel"),
        # Large warm-gold expedition headlamp + ventral floodlight
        b_center(0, 3.4, -3.2, 3.2, 2.4, 1.4, "dark_iron"),
        b_center(0, 3.7, -4.05, 2.4, 1.8, 0.6, "glow_gold"),
        b_center(0, 2.0, 0.0, 2.6, 1.0, 2.6, "glow_gold"),
        # Twin sensor antennae on rear deck
        b_center(-1.4, 6.8, 1.8, 0.5, 2.8, 0.5, "light_steel"),
        b_center(1.4, 6.8, 1.8, 0.5, 2.8, 0.5, "light_steel"),
        b_center(-1.4, 9.5, 1.8, 0.9, 0.7, 0.9, "glow_cyan"),
    ]
    coords = add_quad_arms(body_boxes, 4.8, 4.8, "brass", "steel", "glow_gold")
    rotors = [make_rotor(f"R{i+1}", cx, 6.5, cz, 4.4, "brass", "light_steel") for i, (cx, cz) in enumerate(coords)]
    return DroneSpec(
        drone_id="explorer_utility_drone",
        parts=[Part("BODY", (0.0, 4.0, 0.0), body_boxes)] + rotors,
        rotor_names=["R1", "R2", "R3", "R4"],
        recipe_pattern=["GLG", "PCP", " K "],
        recipe_key={
            "G": "minecraft:glowstone",
            "L": "minecraft:lantern",
            "P": "silence_turrets:precision_components_1",
            "C": "silence_turrets:driving_core_1",
            "K": "minecraft:compass",
        },
    )


# ---------------------------------------------------------------------------
# 8. Scavenger Aura Drone (Utility - Copper-Oxidized Magnetic Vacuum)
# ---------------------------------------------------------------------------
def spec_scavenger_aura_drone() -> DroneSpec:
    body_boxes: List[Box] = [
        # Industrial dark-iron & oxidized copper cargo frame
        b_center(0, 3.4, 0.0, 5.8, 2.6, 6.0, "dark_iron"),
        b_center(0, 5.8, 0.0, 4.4, 1.2, 4.6, "copper_oxid"),
        # Twin ventral magnetic tractor coils
        b_center(-2.4, 1.4, 0.0, 1.8, 2.2, 3.8, "copper"),
        b_center(2.4, 1.4, 0.0, 1.8, 2.2, 3.8, "copper"),
        # Glowing teal tractor-beam vortex ring underneath
        b_center(0, 1.8, 0.0, 2.8, 1.4, 2.8, "glow_cyan"),
        # Front industrial scanner eye
        b_center(0, 4.2, -3.2, 3.4, 1.0, 0.6, "glow_cyan"),
    ]
    coords = add_quad_arms(body_boxes, 5.0, 4.8, "copper_oxid", "dark_iron", "glow_cyan")
    rotors = [make_rotor(f"R{i+1}", cx, 6.5, cz, 4.6, "copper", "light_steel") for i, (cx, cz) in enumerate(coords)]
    return DroneSpec(
        drone_id="scavenger_aura_drone",
        parts=[Part("BODY", (0.0, 4.0, 0.0), body_boxes)] + rotors,
        rotor_names=["R1", "R2", "R3", "R4"],
        recipe_pattern=["UHU", "PCP", " E "],
        recipe_key={
            "U": "minecraft:copper_ingot",
            "H": "minecraft:hopper",
            "P": "silence_turrets:precision_components_1",
            "C": "silence_turrets:driving_core_1",
            "E": "minecraft:ender_pearl",
        },
    )


SPECS: List[DroneSpec] = [
    spec_assault_hummingbird(),
    spec_prism_laser_drone(),
    spec_cryo_mist_drone(),
    spec_micro_swarm_pod(),
    spec_medic_repair_drone(),
    spec_aegis_interceptor_drone(),
    spec_explorer_utility_drone(),
    spec_scavenger_aura_drone(),
]


def emit_java(specs: List[DroneSpec]) -> None:
    lines: List[str] = [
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
        " * Sculpted 3D LayerDefinitions for all 8 Phase 1 Portable Companion Drones",
        " * (128x128 procedural pixel-art atlases + full-bright emissive glowmasks + spinning rotors).",
        " * Generated by scripts/generate_drone_assets.py.",
        " */",
        "public final class DroneModels {",
        "    public record ModelEntry(Identifier id, ModelLayerLocation layer, Supplier<LayerDefinition> supplier, List<String> rotorParts) {",
        "    }",
        "",
        "    private static final Map<Identifier, ModelEntry> ENTRIES = new LinkedHashMap<>();",
        "",
        "    static {",
    ]
    for spec in specs:
        rotors_java = ", ".join(f'"{r}"' for r in spec.rotor_names)
        lines.append(
            f'        register("{spec.drone_id}", DroneModels::layer_{spec.drone_id}, List.of({rotors_java}));'
        )
    lines.extend([
        "    }",
        "",
        "    private DroneModels() {",
        "    }",
        "",
        "    private static void register(String path, Supplier<LayerDefinition> supplier, List<String> rotorParts) {",
        "        Identifier id = SilenceTurrets.id(path);",
        '        ModelLayerLocation layer = new ModelLayerLocation(SilenceTurrets.id("drone_" + path), "main");',
        "        ENTRIES.put(id, new ModelEntry(id, layer, supplier, rotorParts));",
        "    }",
        "",
        "    public static Map<Identifier, ModelEntry> all() {",
        "        return Collections.unmodifiableMap(ENTRIES);",
        "    }",
        "",
        "    public static ModelEntry getOrDefault(Identifier id) {",
        '        return ENTRIES.getOrDefault(id, ENTRIES.get(SilenceTurrets.id("assault_hummingbird")));',
        "    }",
        "",
    ])

    for spec in specs:
        lines.append(f"    private static LayerDefinition layer_{spec.drone_id}() {{")
        lines.append("        MeshDefinition mesh = new MeshDefinition();")
        lines.append("        PartDefinition root = mesh.getRoot();")
        for part in spec.parts:
            _emit_part_java(part, "root", (0.0, 0.0, 0.0), lines, "p")
        lines.append(f"        return LayerDefinition.create(mesh, {ATLAS}, {ATLAS});")
        lines.append("    }")
        lines.append("")

    lines.append("}")
    JAVA_OUT.parent.mkdir(parents=True, exist_ok=True)
    JAVA_OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main() -> None:
    DRONE_TEX_DIR.mkdir(parents=True, exist_ok=True)
    BLOCK_TEX_DIR.mkdir(parents=True, exist_ok=True)
    ITEM_MODEL_DIR.mkdir(parents=True, exist_ok=True)
    ITEMS_DEF_DIR.mkdir(parents=True, exist_ok=True)
    RECIPE_DIR.mkdir(parents=True, exist_ok=True)

    for spec in SPECS:
        boxes = all_boxes(spec.parts)
        pack_boxes(boxes)
        bp = TurretBlueprint(
            model_id=spec.drone_id,
            tex_name=spec.drone_id,
            placer_ids=[spec.drone_id],
            yaw_parts=[],
            pitch_parts=[],
            parts=spec.parts,
            item_scale=spec.item_scale,
        )
        albedo, glow, has_glow = render_atlas(bp)

        albedo_path = DRONE_TEX_DIR / f"{spec.drone_id}.png"
        glow_path = DRONE_TEX_DIR / f"{spec.drone_id}_glow.png"
        # Also mirror into textures/block/ so Minecraft's block/item atlas always stitches the 3D item texture!
        item_atlas_path = BLOCK_TEX_DIR / f"drone_{spec.drone_id}_item.png"
        albedo.save(albedo_path)
        glow.save(glow_path)
        albedo.save(item_atlas_path)

        # Build synced 3D item model JSON referencing textures/block/drone_<id>_item.png
        item_model = build_item_model_json(bp)
        item_model["textures"] = {
            "0": f"silence_turrets:block/drone_{spec.drone_id}_item",
            "particle": f"silence_turrets:block/drone_{spec.drone_id}_item",
        }
        # Center nicely vertically for airborne drones in GUI & hand
        item_model["display"]["gui"] = {"rotation": [32, 225, 0], "translation": [0, 1.5, 0], "scale": [0.92, 0.92, 0.92]}
        item_model["display"]["ground"] = {"translation": [0, 3.0, 0], "scale": [0.55, 0.55, 0.55]}
        item_model["display"]["firstperson_righthand"] = {"rotation": [12, 135, 0], "translation": [0, 2.5, 0], "scale": [0.55, 0.55, 0.55]}
        item_model["display"]["firstperson_lefthand"] = {"rotation": [12, 135, 0], "translation": [0, 2.5, 0], "scale": [0.55, 0.55, 0.55]}
        (ITEM_MODEL_DIR / f"{spec.drone_id}.json").write_text(
            json.dumps(item_model, indent=2) + "\n", encoding="utf-8"
        )

        # MC 26.3 items/<id>.json
        item_def = {
            "model": {
                "type": "minecraft:model",
                "model": f"silence_turrets:item/{spec.drone_id}",
            }
        }
        (ITEMS_DEF_DIR / f"{spec.drone_id}.json").write_text(
            json.dumps(item_def, indent=2) + "\n", encoding="utf-8"
        )

        # Survival shaped recipe JSON (MC 26.3 bare string key format)
        recipe = {
            "type": "minecraft:crafting_shaped",
            "pattern": spec.recipe_pattern,
            "key": spec.recipe_key,
            "result": {
                "id": f"silence_turrets:{spec.drone_id}",
            },
        }
        (RECIPE_DIR / f"{spec.drone_id}.json").write_text(
            json.dumps(recipe, indent=2) + "\n", encoding="utf-8"
        )
        print(f"Generated drone [{spec.drone_id}]: {len(boxes)} boxes, glow={has_glow}")

    emit_java(SPECS)
    print(f"Wrote {JAVA_OUT}")


if __name__ == "__main__":
    main()
