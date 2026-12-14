#!/usr/bin/env python3
"""
Auto-ports all 13 authentic Silence's Turrets v2.14.3 Blockbench 3D Projectile LayerDefinitions
directly from the original JAR bytecode via `javap -c` (zero external decompiler required!)
and extracts all 16 projectile textures into common/src/main/resources/assets/silence_turrets/textures/entity/projectile/.
"""
import io
import pathlib
import re
import subprocess
import zipfile
from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
JAR_PATH = ROOT / "temp/silence_s_turrets-2.14.3-forge-1.20.1.jar"
JAVAP = "/usr/lib/jvm/zulu-25-amd64/bin/javap"
JAVA_OUT = ROOT / "common/src/main/java/com/silenceturrets/client/model/PortedProjectileModels.java"
TEX_OUT = ROOT / "common/src/main/resources/assets/silence_turrets/textures/entity/projectile"

PROJECTILE_MODEL_MAP = {
    "cannonball": "Modeljnppd",
    "ice_shard": "ModelBXJNP4pd",
    "candy_1": "ModelCandytzw1",
    "candy_2": "ModelCandytzw2",
    "firework": "Modelfireworkpd2",
    "giant_dart_1": "ModelGBiaopd",
    "giant_dart_2": "ModelGBiao2pd",
    "hell_orb": "Modeldiepd3",
    "tyrant_shell": "ModelBJ1pd",
    "heavy_bolt": "Modelzhongnutzw2",
    "bolt": "Modelgj",
    "electro_bolt": "ModelBgj",
    "torpedo": "ModelQTpd",
    "amethyst_cage": "ModelZJ1",
}

PROJECTILE_TEXTURE_MAP = {
    "cannonball.png": ("jnppd.png", None),
    "ice_ball.png": ("bxjnppd.png", None),
    "ice_shard.png": ("bxjnp4pd.png", None),
    "candy_1.png": ("candytzw1.png", None),
    "candy_2.png": ("candytzw2.png", None),
    "firework.png": ("fireworkpd.png", None),
    "firework_hostile.png": ("firework2pd.png", None),
    "giant_dart_1.png": ("gbiaopd.png", None),
    "giant_dart_2.png": ("gbiao2pd1.png", "gbiao2pd2.png"),
    "hell_orb.png": ("diepd3.png", None),
    "sticky_bomb.png": ("diepd4.png", None),
    "tyrant_shell.png": ("bj1pd.png", None),
    "heavy_bolt.png": ("zhongnutzw2.png", None),
    "bolt.png": ("gj.png", None),
    "soul_bolt.png": ("gj2.png", None),
    "electro_bolt.png": ("bgj.png", None),
    "acid_glob.png": ("acidmorter1a.png", None),
    "torpedo.png": ("qtpd.png", None),
    "amethyst_shard.png": ("zj1.png", None),
}


def fmt_float(v: float) -> str:
    s = f"{v:.6f}".rstrip("0").rstrip(".")
    if "." not in s:
        s += ".0"
    return s + "F"


def decompile_create_body_layer(cls_name: str) -> list[str]:
    fqcn = f"net.mcreator.silencesdefensivetower.client.model.{cls_name}"
    out = subprocess.check_output([JAVAP, "-c", "-p", "-cp", str(JAR_PATH), fqcn], text=True)
    m = re.search(r"public static net\.minecraft\.client\.model\.geom\.builders\.LayerDefinition createBodyLayer\(\);\s*Code:(.*?)(?:\n\n|\Z)", out, re.S)
    if not m:
        raise ValueError(f"createBodyLayer not found in {cls_name}")

    lines = [l.strip() for l in m.group(1).strip().splitlines() if re.match(r"^\d+:", l.strip())]

    # Tiny symbolic stack interpreter for Blockbench createBodyLayer()
    stack = []
    locals_map = {}
    java_stmts = [
        "MeshDefinition meshdefinition = new MeshDefinition();",
        "PartDefinition partdefinition = meshdefinition.getRoot();",
    ]
    part_counter = 0

    for line in lines:
        parts = line.split(":", 1)[1].strip()
        comment = ""
        if "//" in parts:
            instr_part, comment = parts.split("//", 1)
            instr_part = instr_part.strip()
            comment = comment.strip()
        else:
            instr_part = parts

        tokens = instr_part.split()
        op = tokens[0]

        if op == "new":
            cls = comment.split()[-1]
            if cls.endswith("MeshDefinition"):
                stack.append(("mesh", "meshdefinition"))
            elif cls.endswith("CubeDeformation"):
                stack.append(("new_deform", None))
            else:
                stack.append(("new", cls))
        elif op == "dup":
            stack.append(stack[-1])
        elif op.startswith("astore"):
            idx = int(op.split("_")[1]) if "_" in op else int(tokens[1])
            val = stack.pop()
            if idx == 0:
                locals_map[idx] = "meshdefinition"
            elif idx == 1:
                locals_map[idx] = "partdefinition"
            else:
                locals_map[idx] = val[1]
        elif op.startswith("aload"):
            idx = int(op.split("_")[1]) if "_" in op else int(tokens[1])
            stack.append(("var", locals_map[idx]))
        elif op == "pop":
            stack.pop()
        elif op.startswith("iconst_"):
            v = -1 if op == "iconst_m1" else int(op.split("_")[1])
            stack.append(("int", v))
        elif op in ("bipush", "sipush"):
            stack.append(("int", int(tokens[1])))
        elif op.startswith("fconst_"):
            stack.append(("float", float(op.split("_")[1])))
        elif op == "ldc" or op == "ldc_w":
            if comment.startswith("String "):
                stack.append(("str", comment[len("String "):]))
            elif comment.startswith("float "):
                stack.append(("float", float(comment[len("float "):].rstrip("fF"))))
            elif comment.startswith("int "):
                stack.append(("int", int(comment[len("int "):])))
            else:
                raise ValueError(f"Unsupported ldc in {cls_name}: {line}")
        elif op == "invokespecial":
            if "MeshDefinition.\"<init>\"" in comment:
                stack.pop()
            elif "CubeDeformation.\"<init>\":(F)" in comment:
                arg = stack.pop()[1]
                stack.pop()  # dup
                stack.pop()  # new_deform
                stack.append(("expr", f"new CubeDeformation({fmt_float(arg)})"))
            elif "CubeDeformation.\"<init>\":(FFF)" in comment:
                z = stack.pop()[1]
                y = stack.pop()[1]
                x = stack.pop()[1]
                stack.pop()
                stack.pop()
                stack.append(("expr", f"new CubeDeformation({fmt_float(x)}, {fmt_float(y)}, {fmt_float(z)})"))
            else:
                raise ValueError(f"Unsupported invokespecial in {cls_name}: {line}")
        elif op == "invokestatic":
            if "CubeListBuilder.m_171558_" in comment:
                stack.append(("expr", "CubeListBuilder.create()"))
            elif "PartPose.m_171419_" in comment:
                z, y, x = stack.pop()[1], stack.pop()[1], stack.pop()[1]
                stack.append(("expr", f"PartPose.offset({fmt_float(x)}, {fmt_float(y)}, {fmt_float(z)})"))
            elif "PartPose.m_171423_" in comment:
                rz, ry, rx, z, y, x = (
                    stack.pop()[1], stack.pop()[1], stack.pop()[1],
                    stack.pop()[1], stack.pop()[1], stack.pop()[1],
                )
                stack.append(("expr", f"PartPose.offsetAndRotation({fmt_float(x)}, {fmt_float(y)}, {fmt_float(z)}, {fmt_float(rx)}, {fmt_float(ry)}, {fmt_float(rz)})"))
            elif "LayerDefinition.m_171565_" in comment:
                h, w, mesh = stack.pop()[1], stack.pop()[1], stack.pop()[1]
                java_stmts.append(f"return LayerDefinition.create({mesh}, {w}, {h});")
                stack.append(("ret", "done"))
            else:
                raise ValueError(f"Unsupported invokestatic in {cls_name}: {line}")
        elif op == "invokevirtual":
            if "MeshDefinition.m_171576_" in comment:
                stack.pop()
                stack.append(("var", "partdefinition"))
            elif "CubeListBuilder.m_171514_" in comment:
                v, u, builder = stack.pop()[1], stack.pop()[1], stack.pop()[1]
                stack.append(("expr", f"{builder}.texOffs({u}, {v})"))
            elif "CubeListBuilder.m_171480_" in comment:
                builder = stack.pop()[1]
                stack.append(("expr", f"{builder}.mirror()"))
            elif "CubeListBuilder.m_171555_" in comment:
                flag, builder = stack.pop()[1], stack.pop()[1]
                stack.append(("expr", f"{builder}.mirror({'true' if flag else 'false'})"))
            elif "CubeListBuilder.m_171488_" in comment:
                deform = stack.pop()[1]
                d, h, w = stack.pop()[1], stack.pop()[1], stack.pop()[1]
                z, y, x = stack.pop()[1], stack.pop()[1], stack.pop()[1]
                builder = stack.pop()[1]
                stack.append(("expr", f"{builder}.addBox({fmt_float(x)}, {fmt_float(y)}, {fmt_float(z)}, {fmt_float(w)}, {fmt_float(h)}, {fmt_float(d)}, {deform})"))
            elif "PartDefinition.m_171599_" in comment:
                pose = stack.pop()[1]
                cubes = stack.pop()[1]
                name = stack.pop()[1]
                parent = stack.pop()[1]
                part_counter += 1
                var_name = f"p{part_counter}"
                java_stmts.append(f'PartDefinition {var_name} = {parent}.addOrReplaceChild("{name}", {cubes}, {pose});')
                stack.append(("var", var_name))
            else:
                raise ValueError(f"Unsupported invokevirtual in {cls_name}: {line}")
        elif op == "areturn":
            break
        else:
            raise ValueError(f"Unsupported opcode `{op}` in {cls_name}: {line}")

    return java_stmts


def generate_models_java():
    lines = [
        "package com.silenceturrets.client.model;",
        "",
        "import com.silenceturrets.SilenceTurrets;",
        "import java.util.Collections;",
        "import java.util.LinkedHashMap;",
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
        " * Auto-ported 3D Blockbench projectile LayerDefinitions from Silence's Turrets v2.14.3.",
        " * Generated directly from original bytecode by scripts/port_projectile_models.py.",
        " */",
        "public final class PortedProjectileModels {",
        "    public record ModelEntry(Identifier id, ModelLayerLocation layer, Supplier<LayerDefinition> supplier) {",
        "    }",
        "",
        "    private static final Map<Identifier, ModelEntry> ENTRIES = new LinkedHashMap<>();",
        "",
        "    static {",
    ]

    method_blocks = []
    for key, cls_name in PROJECTILE_MODEL_MAP.items():
        stmts = decompile_create_body_layer(cls_name)
        method_name = "layer_" + key
        lines.append(f'        register("{key}", PortedProjectileModels::{method_name});')
        method_blocks.append(f"    private static LayerDefinition {method_name}() {{")
        for st in stmts:
            method_blocks.append("        " + st)
        method_blocks.append("    }")
        method_blocks.append("")

    lines.extend([
        "    }",
        "",
        "    private PortedProjectileModels() {",
        "    }",
        "",
        "    private static void register(String path, Supplier<LayerDefinition> supplier) {",
        '        Identifier id = SilenceTurrets.id("proj_" + path);',
        '        ModelLayerLocation layer = new ModelLayerLocation(id, "main");',
        "        ENTRIES.put(SilenceTurrets.id(path), new ModelEntry(SilenceTurrets.id(path), layer, supplier));",
        "    }",
        "",
        "    public static Map<Identifier, ModelEntry> all() {",
        "        return Collections.unmodifiableMap(ENTRIES);",
        "    }",
        "",
        "    public static ModelEntry getOrDefault(Identifier id) {",
        '        return ENTRIES.getOrDefault(id, ENTRIES.get(SilenceTurrets.id("cannonball")));',
        "    }",
        "",
    ])
    lines.extend(method_blocks)
    lines.append("}")

    JAVA_OUT.parent.mkdir(parents=True, exist_ok=True)
    JAVA_OUT.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Generated {JAVA_OUT.relative_to(ROOT)} with {len(PROJECTILE_MODEL_MAP)} ported 3D projectile models.")


def extract_textures():
    TEX_OUT.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(JAR_PATH, "r") as zf:
        count = 0
        for dst, (base_src, glow_src) in PROJECTILE_TEXTURE_MAP.items():
            base_bytes = zf.read(f"assets/silence_s_defense_tower/textures/entities/{base_src}")
            if glow_src:
                glow_bytes = zf.read(f"assets/silence_s_defense_tower/textures/entities/{glow_src}")
                b_img = Image.open(io.BytesIO(base_bytes)).convert("RGBA")
                g_img = Image.open(io.BytesIO(glow_bytes)).convert("RGBA")
                if b_img.size == g_img.size:
                    Image.alpha_composite(b_img, g_img).save(TEX_OUT / dst)
                else:
                    (TEX_OUT / dst).write_bytes(base_bytes)
            else:
                (TEX_OUT / dst).write_bytes(base_bytes)
            count += 1
    print(f"Extracted {count} projectile textures to {TEX_OUT.relative_to(ROOT)}.")


if __name__ == "__main__":
    generate_models_java()
    extract_textures()
