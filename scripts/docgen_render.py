#!/usr/bin/env python3
"""
Tiny dependency-light (Pillow only) isometric renderer for Minecraft block-model JSON.

Used by the docs generator to produce wiki icons for every turret placer that has a custom
3D item model, mirroring the in-game GUI view (rotation [28, 225, 0]).
"""
import json
import math
from pathlib import Path

# Corner order per face: TL, TR, BR, BL  (matches vanilla model face vertex order)
def _face_corners(face, f, t):
    x1, y1, z1 = f
    x2, y2, z2 = t
    return {
        "north": [(x2, y2, z1), (x1, y2, z1), (x1, y1, z1), (x2, y1, z1)],
        "south": [(x1, y2, z2), (x2, y2, z2), (x2, y1, z2), (x1, y1, z2)],
        "west": [(x1, y2, z1), (x1, y2, z2), (x1, y1, z2), (x1, y1, z1)],
        "east": [(x2, y2, z2), (x2, y2, z1), (x2, y1, z1), (x2, y1, z2)],
        "up": [(x1, y2, z1), (x2, y2, z1), (x2, y2, z2), (x1, y2, z2)],
        "down": [(x1, y1, z2), (x2, y1, z2), (x2, y1, z1), (x1, y1, z1)],
    }[face]


_SHADE = {"up": 1.0, "north": 0.78, "south": 0.78, "east": 0.62, "west": 0.9, "down": 0.5}


def _rot(point, axis, angle_deg, origin):
    a = math.radians(angle_deg)
    c, s = math.cos(a), math.sin(a)
    x, y, z = (point[0] - origin[0], point[1] - origin[1], point[2] - origin[2])
    if axis == "x":
        y, z = y * c - z * s, y * s + z * c
    elif axis == "y":
        x, z = x * c + z * s, -x * s + z * c
    else:
        x, y = x * c - y * s, x * s + y * c
    return (x + origin[0], y + origin[1], z + origin[2])


def render_model(model_path: Path, tex_map: dict, tex_root: Path, size: int = 128,
                 rot_x: float = 28.0, rot_y: float = 225.0):
    """Returns a PIL RGBA image or None when the model cannot be rendered."""
    from PIL import Image

    data = json.loads(model_path.read_text(encoding="utf-8"))
    elements = data.get("elements")
    if not elements:
        return None
    tw, th = data.get("texture_size", [16, 16])
    textures = {}
    for key, ref in tex_map.items():
        if key == "particle":
            continue
        rel = ref.split(":", 1)[-1]
        p = tex_root / f"{rel}.png"
        if p.exists():
            textures[key] = Image.open(p).convert("RGBA")
    if not textures:
        return None

    # World -> view transform around block centre.
    def view(pt):
        x, y, z = pt[0] - 8, pt[1] - 8, pt[2] - 8
        yaw = math.radians(rot_y)
        x, z = x * math.cos(yaw) + z * math.sin(yaw), -x * math.sin(yaw) + z * math.cos(yaw)
        pit = math.radians(rot_x)
        y, z = y * math.cos(pit) - z * math.sin(pit), y * math.sin(pit) + z * math.cos(pit)
        return x, y, z

    quads = []
    for el in elements:
        f, t = el["from"], el["to"]
        r = el.get("rotation")
        for face, fd in el["faces"].items():
            key = fd.get("texture", "#0").lstrip("#")
            if key not in textures:
                continue
            corners = _face_corners(face, f, t)
            if r and r.get("angle"):
                corners = [_rot(c, r["axis"], r["angle"], r["origin"]) for c in corners]
            pts = [view(c) for c in corners]
            u1, v1, u2, v2 = fd.get("uv", [0, 0, 16, 16])
            uvs = [(u1, v1), (u2, v1), (u2, v2), (u1, v2)]
            shift = (fd.get("rotation", 0) // 90) % 4
            uvs = uvs[shift:] + uvs[:shift]
            quads.append((face, key, pts, uvs))

    xs = [p[0] for q in quads for p in q[2]]
    ys = [p[1] for q in quads for p in q[2]]
    if not xs:
        return None
    span = max(max(xs) - min(xs), max(ys) - min(ys)) or 1.0
    scale = (size - 8) / span
    cx, cy = (max(xs) + min(xs)) / 2, (max(ys) + min(ys)) / 2

    def to_px(p):
        return ((p[0] - cx) * scale + size / 2, size / 2 - (p[1] - cy) * scale, p[2])

    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    zbuf = [[-1e9] * size for _ in range(size)]
    pix = img.load()
    for face, key, pts, uvs in quads:
        tex = textures[key]
        sw, sh = tex.size
        px = [to_px(p) for p in pts]
        # affine map from (a,b) in [0,1]^2 over TL->TR (a) and TL->BL (b)
        ox, oy, oz = px[0]
        ax, ay, az = px[1][0] - ox, px[1][1] - oy, px[1][2] - oz
        bx, by, bz = px[3][0] - ox, px[3][1] - oy, px[3][2] - oz
        det = ax * by - ay * bx
        if abs(det) < 1e-6:
            continue
        # back-face cull: view looks down -z (camera at +z), keep faces whose normal faces camera
        if det < 0:
            continue
        min_x = max(int(min(p[0] for p in px)), 0)
        max_x = min(int(max(p[0] for p in px)) + 1, size - 1)
        min_y = max(int(min(p[1] for p in px)), 0)
        max_y = min(int(max(p[1] for p in px)) + 1, size - 1)
        shade = _SHADE[face]
        (ua, va), (ub, vb), (uc, vc), (ud, vd) = uvs
        for y in range(min_y, max_y + 1):
            for x in range(min_x, max_x + 1):
                dx, dy = x + 0.5 - ox, y + 0.5 - oy
                a = (dx * by - dy * bx) / det
                b = (ax * dy - ay * dx) / det
                if a < 0 or a >= 1 or b < 0 or b >= 1:
                    continue
                z = oz + a * az + b * bz
                if z <= zbuf[y][x]:
                    continue
                # bilinear over quad uv corners
                u = (ua * (1 - a) + ub * a) * (1 - b) + (ud * (1 - a) + uc * a) * b
                v = (va * (1 - a) + vb * a) * (1 - b) + (vd * (1 - a) + vc * a) * b
                tx = min(max(int(u / 16.0 * sw), 0), sw - 1)
                ty = min(max(int(v / 16.0 * sh), 0), sh - 1)
                r_, g_, b_, a_ = tex.getpixel((tx, ty))
                if a_ < 128:
                    continue
                zbuf[y][x] = z
                pix[x, y] = (int(r_ * shade), int(g_ * shade), int(b_ * shade), 255)
    bbox = img.getbbox()
    return img if bbox else None
