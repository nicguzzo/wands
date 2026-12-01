#!/usr/bin/env python3
"""Generate pixel-art parchment book UI PNGs and animated isometric schematic .webp demos
for the Building Wands in-game handbook.

Run from the repository root:
    python3 scripts/generate_handbook_assets.py
"""
from __future__ import annotations

import math
import random
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
GUI_OUT = ROOT / "src/main/resources/assets/wands/textures/gui/handbook"
MEDIA_OUT = ROOT / "src/main/resources/assets/wands/textures/handbook"

GUI_OUT.mkdir(parents=True, exist_ok=True)
MEDIA_OUT.mkdir(parents=True, exist_ok=True)


# =============================================================================
# 1. Book UI PNGs (book_background.png, bookmark_tabs.png, widgets.png)
# =============================================================================

def clamp(v: float, lo: int = 0, hi: int = 255) -> int:
    return max(lo, min(hi, int(round(v))))


def generate_book_background() -> None:
    w, h = 320, 216
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    rng = random.Random(42)

    # Outer leather cover rounded rectangle (4px corner notch)
    for y in range(h):
        for x in range(w):
            # Rounded corners (radius 3)
            dx = min(x, w - 1 - x)
            dy = min(y, h - 1 - y)
            if dx + dy < 2:
                continue
            # Leather cover border
            if x < 7 or x >= w - 7 or y < 5 or y >= h - 6:
                edge = min(x, w - 1 - x, y, h - 1 - y)
                if edge == 0:
                    c = (44, 24, 12, 255)
                elif edge == 1:
                    c = (94, 56, 30, 255)
                elif edge == 2:
                    c = (78, 45, 23, 255)
                else:
                    n = rng.randint(-4, 4)
                    c = (clamp(68 + n), clamp(38 + n), clamp(20 + n), 255)
                px[x, y] = c
                continue

            # Page-stack edges on left, right, and bottom
            if x in (7, 8, w - 8, w - 9) or y in (h - 7, h - 8):
                step = (x + y) % 2
                c = (196, 173, 134, 255) if step == 0 else (168, 144, 106, 255)
                px[x, y] = c
                continue
            if x in (9, w - 10) or y == h - 9 or y == 5:
                px[x, y] = (145, 118, 84, 255)
                continue

            # Inner parchment pages
            # Distance from center spine (x = 160)
            spine_dist = abs(x - 159.5)
            # Subtle curvature shading near spine and edges
            shade = 0.0
            if spine_dist < 14:
                t = (14.0 - spine_dist) / 14.0
                shade -= 58.0 * (t ** 1.75)
            if spine_dist < 1.6:
                shade -= 24.0

            edge_x = min(x - 10, w - 11 - x)
            edge_y = min(y - 6, h - 10 - y)
            if edge_x < 8:
                shade -= (8 - edge_x) * 2.2
            if edge_y < 8:
                shade -= (8 - edge_y) * 2.0

            grain = rng.randint(-3, 3)
            r = clamp(244 + shade + grain)
            g = clamp(231 + shade * 0.94 + grain)
            b = clamp(201 + shade * 0.84 + grain)
            px[x, y] = (r, g, b, 255)

    draw = ImageDraw.Draw(img)

    # Gold corner clasps on leather cover
    gold_hi = (219, 177, 84, 255)
    gold_mid = (181, 138, 52, 255)
    gold_dk = (118, 84, 28, 255)
    corners = [(2, 2, 1, 1), (w - 3, 2, -1, 1), (2, h - 3, 1, -1), (w - 3, h - 3, -1, -1)]
    for cx, cy, sx, sy in corners:
        for k in range(6):
            img.putpixel((cx + sx * k, cy), gold_hi if k < 4 else gold_dk)
            img.putpixel((cx + sx * k, cy + sy), gold_mid)
            img.putpixel((cx, cy + sy * k), gold_hi if k < 4 else gold_dk)
            img.putpixel((cx + sx, cy + sy * k), gold_mid)

    # Subtle stitched leather trim line & spine stitch marks
    for y in range(28, h - 24, 18):
        draw.line([(158, y), (161, y)], fill=(96, 68, 42, 200))

    # Faint decorative header divider rule on left and right pages (at y = 19)
    draw.line([(16, 19), (149, 19)], fill=(176, 146, 108, 120))
    draw.line([(170, 19), (303, 19)], fill=(176, 146, 108, 120))
    # Faint footer divider rule (at y = 190)
    draw.line([(16, 190), (149, 190)], fill=(176, 146, 108, 100))
    draw.line([(170, 190), (303, 190)], fill=(176, 146, 108, 100))

    img.save(GUI_OUT / "book_background.png")


def generate_bookmark_tabs() -> None:
    # 96 x 144: 6 color rows (24px tall) x 3 states (28px wide: idle, hover, active)
    w, h = 96, 144
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    palettes = [
        # (base, highlight, shadow, dark_border)
        ((168, 52, 46), (198, 76, 68), (124, 34, 30), (74, 20, 18)),    # 0 Crimson (Getting Started)
        ((52, 134, 72), (76, 166, 98), (36, 98, 50), (20, 58, 30)),     # 1 Emerald (Modes)
        ((188, 128, 42), (218, 158, 66), (142, 92, 26), (86, 54, 14)),  # 2 Amber (Actions & States)
        ((52, 102, 164), (78, 132, 196), (36, 72, 122), (20, 42, 74)),  # 3 Cobalt (Items & Storage)
        ((120, 72, 156), (150, 98, 188), (88, 50, 118), (52, 28, 70)),  # 4 Violet (Controls)
        ((48, 132, 136), (72, 164, 168), (34, 96, 100), (18, 56, 60)),  # 5 Teal (Config & Tips)
    ]

    for row, (base, hi, sh, dk) in enumerate(palettes):
        for col in range(3):
            ox = col * 28
            oy = row * 24
            boost = 0 if col == 0 else (16 if col == 1 else 26)

            for ly in range(24):
                for lx in range(28):
                    # Rounded/notched left bookmark shape
                    if (ly == 0 or ly == 23) and lx < 3:
                        continue
                    if (ly == 1 or ly == 22) and lx < 1:
                        continue
                    # Subtle ribbon notch on left middle? Keep clean rounded edge so 16x16 icon fits nicely
                    if lx == 0 or ly == 0 or ly == 23 or (lx == 1 and (ly == 1 or ly == 22)):
                        c = (218, 180, 92, 255) if col == 2 else (*dk, 255)
                    elif ly == 1 or lx == 1:
                        c = (clamp(hi[0] + boost), clamp(hi[1] + boost), clamp(hi[2] + boost), 255)
                    elif ly >= 21:
                        c = (clamp(sh[0] + boost // 2), clamp(sh[1] + boost // 2), clamp(sh[2] + boost // 2), 255)
                    else:
                        # Subtle darkening where tab tucks behind the book spine on the right
                        tuck = max(0, (lx - 21) * 7)
                        c = (
                            clamp(base[0] + boost - tuck),
                            clamp(base[1] + boost - tuck),
                            clamp(base[2] + boost - tuck),
                            255,
                        )
                    img.putpixel((ox + lx, oy + ly), c)

            # Subtle stitched dash on top/bottom inside ribbon
            stitch = (235, 212, 155, 190) if col == 2 else (255, 240, 210, 90)
            for sx in range(4, 22, 4):
                img.putpixel((ox + sx, oy + 2), stitch)
                img.putpixel((ox + sx + 1, oy + 2), stitch)
                img.putpixel((ox + sx, oy + 21), stitch)
                img.putpixel((ox + sx + 1, oy + 21), stitch)

    img.save(GUI_OUT / "bookmark_tabs.png")


def draw_page_arrow(draw: ImageDraw.ImageDraw, ox: int, oy: int, right: bool, hover: bool) -> None:
    fill = (168, 108, 36, 255) if hover else (112, 82, 52, 255)
    hi = (224, 174, 88, 255) if hover else (152, 118, 80, 255)
    out = (58, 36, 18, 255)
    if right:
        pts = [(ox + 2, oy + 4), (ox + 11, oy + 4), (ox + 11, oy + 1), (ox + 18, oy + 6),
               (ox + 11, oy + 11), (ox + 11, oy + 8), (ox + 2, oy + 8)]
    else:
        pts = [(ox + 17, oy + 4), (ox + 8, oy + 4), (ox + 8, oy + 1), (ox + 1, oy + 6),
               (ox + 8, oy + 11), (ox + 8, oy + 8), (ox + 17, oy + 8)]
    draw.polygon(pts, fill=fill, outline=out)
    # Inner highlight
    if right:
        draw.line([(ox + 3, oy + 5), (ox + 12, oy + 5)], fill=hi)
    else:
        draw.line([(ox + 7, oy + 5), (ox + 16, oy + 5)], fill=hi)


def generate_widgets() -> None:
    img = Image.new("RGBA", (128, 128), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)

    # Prev/Next arrows
    draw_page_arrow(draw, 0, 0, right=False, hover=False)
    draw_page_arrow(draw, 20, 0, right=False, hover=True)
    draw_page_arrow(draw, 0, 12, right=True, hover=False)
    draw_page_arrow(draw, 20, 12, right=True, hover=True)

    # Back arrow (0,24,14,12) idle and (14,24,14,12) hover
    for idx, ox in enumerate((0, 14)):
        col = (168, 104, 34, 255) if idx == 1 else (106, 78, 50, 255)
        out = (58, 36, 18, 255)
        pts = [(ox + 12, oy := 24 + 4), (ox + 6, oy), (ox + 6, 24 + 1), (ox + 1, 24 + 6),
               (ox + 6, 24 + 11), (ox + 6, 24 + 8), (ox + 12, 24 + 8)]
        draw.polygon(pts, fill=col, outline=out)

    # Search icon (28,24,14,12) idle and (42,24,14,12) hover
    for idx, ox in enumerate((28, 42)):
        col = (168, 104, 34, 255) if idx == 1 else (96, 70, 44, 255)
        lens = (232, 244, 248, 190) if idx == 1 else (225, 214, 190, 140)
        draw.ellipse([ox + 1, 25, ox + 9, 33], fill=lens, outline=col, width=1)
        draw.line([(ox + 8, 32), (ox + 12, 35)], fill=col, width=2)

    # Close X (56,24,12,12) idle and (68,24,12,12) hover
    for idx, ox in enumerate((56, 68)):
        col = (182, 56, 44, 255) if idx == 1 else (112, 74, 52, 255)
        draw.line([(ox + 2, 26), (ox + 9, 33)], fill=col, width=2)
        draw.line([(ox + 9, 26), (ox + 2, 33)], fill=col, width=2)

    # Play (80,24,10,10) & Pause (90,24,10,10) badges
    draw.rectangle([80, 24, 89, 33], fill=(40, 28, 18, 190), outline=(225, 198, 145, 220))
    draw.polygon([(83, 26), (83, 31), (87, 28)], fill=(246, 232, 196, 255))

    draw.rectangle([90, 24, 99, 33], fill=(40, 28, 18, 190), outline=(225, 198, 145, 220))
    draw.rectangle([92, 26, 93, 31], fill=(246, 232, 196, 255))
    draw.rectangle([96, 26, 97, 31], fill=(246, 232, 196, 255))

    # 3x3 Crafting Grid Frame at (0, 40, 114, 58)
    rx, ry, rw, rh = 0, 40, 114, 58
    draw.rectangle([rx, ry, rx + rw - 1, ry + rh - 1], fill=(226, 208, 174, 255), outline=(142, 112, 76, 255))

    # 3x3 slots: origin (3, 42), stride 18, size 18x18
    for row in range(3):
        for col in range(3):
            sx = rx + 3 + col * 18
            sy = ry + 2 + row * 18
            draw.rectangle([sx, sy, sx + 17, sy + 17], fill=(196, 175, 138, 255))
            # Recessed bevel
            draw.line([(sx, sy), (sx + 16, sy)], fill=(134, 108, 74, 255))
            draw.line([(sx, sy), (sx, sy + 16)], fill=(134, 108, 74, 255))
            draw.line([(sx + 1, sy + 17), (sx + 17, sy + 17)], fill=(242, 228, 198, 255))
            draw.line([(sx + 17, sy + 1), (sx + 17, sy + 17)], fill=(242, 228, 198, 255))

    # Arrow from 3x3 grid to output slot (x=63..82, y=63..74)
    draw.polygon(
        [(63, 66), (74, 66), (74, 62), (82, 68), (74, 74), (74, 70), (63, 70)],
        fill=(136, 104, 66, 255),
        outline=(86, 62, 36, 255),
    )

    # Output 22x22 recessed slot at (88, 58) -> inner 16x16 icon at (91, 61)
    ox, oy = 88, 58
    draw.rectangle([ox, oy, ox + 21, oy + 21], fill=(204, 182, 140, 255))
    draw.line([(ox, oy), (ox + 20, oy)], fill=(122, 94, 58, 255))
    draw.line([(ox, oy), (ox, oy + 20)], fill=(122, 94, 58, 255))
    draw.line([(ox + 1, oy + 21), (ox + 21, oy + 21)], fill=(246, 234, 206, 255))
    draw.line([(ox + 21, oy + 1), (ox + 21, oy + 21)], fill=(246, 234, 206, 255))

    img.save(GUI_OUT / "widgets.png")


# =============================================================================
# 2. Isometric Voxel Engine for Animated Schematic .webp Demos (200 x 116)
# =============================================================================

DEMO_W, DEMO_H = 200, 116

# Block color palettes: (top, left, right, outline)
PAL = {
    "grass":      ((124, 178, 86),  (118, 90, 62),  (94, 70, 48),   (64, 52, 38)),
    "stone":      ((148, 148, 150), (118, 118, 122),(96, 96, 100),  (68, 68, 72)),
    "cobble":     ((136, 134, 130), (108, 106, 102),(86, 84, 80),   (62, 60, 58)),
    "oak":        ((186, 148, 92),  (154, 118, 68), (126, 94, 52),  (88, 64, 34)),
    "brick":      ((178, 92, 74),   (146, 70, 56),  (118, 54, 42),  (82, 36, 28)),
    "deepslate":  ((86, 90, 98),    (66, 70, 78),   (50, 54, 62),   (34, 38, 44)),
    "sandstone":  ((224, 208, 158), (194, 178, 128),(164, 148, 102),(120, 106, 70)),
    "copper":     ((198, 114, 78),  (164, 88, 58),  (132, 68, 44),  (90, 46, 28)),
    "diamond_ore":((124, 168, 170), (96, 126, 132), (76, 104, 112), (48, 78, 86)),
    "gold_ore":   ((188, 166, 92),  (148, 128, 74), (118, 102, 58), (78, 68, 40)),
    "tnt":        ((210, 66, 54),   (186, 54, 44),  (150, 40, 32),  (98, 24, 20)),
    "stripped":   ((194, 160, 106), (168, 134, 82), (140, 110, 66), (96, 74, 42)),
    "wood_log":   ((126, 94, 60),   (104, 76, 46),  (84, 60, 36),   (56, 40, 24)),
    "ghost":      ((126, 206, 242), (88, 166, 212), (66, 134, 182), (218, 246, 255)),
    "ghost_green":((126, 224, 146), (86, 186, 106), (62, 148, 80),  (214, 255, 220)),
    "ghost_red":  ((236, 112, 102), (198, 78, 70),  (162, 56, 48),  (255, 214, 208)),
    "ghost_amber":((242, 198, 96),  (206, 158, 62), (170, 124, 44), (255, 242, 196)),
    "p1":         ((92, 232, 216),  (58, 192, 178), (42, 152, 142), (220, 255, 250)),
    "p2":         ((246, 182, 74),  (212, 144, 46), (174, 112, 32), (255, 242, 200)),
}


class IsoScene:
    def __init__(self, tile_w: int = 12, tile_h: int = 6, cube_h: int = 8,
                 origin_x: int = 100, origin_y: int = 86, bg=(236, 222, 192)):
        self.tw = tile_w
        self.th = tile_h
        self.ch = cube_h
        self.ox = origin_x
        self.oy = origin_y
        self.bg = bg

    def project(self, x: float, y: float, z: float) -> tuple[float, float]:
        sx = self.ox + (x - z) * (self.tw / 2.0)
        sy = self.oy + (x + z) * (self.th / 2.0) - y * self.ch
        return sx, sy

    def render(self, voxels: dict[tuple[int, int, int], str],
               badge: str = "",
               ghost_alpha: int = 165,
               wire_boxes: list[tuple[tuple[int, int, int], tuple[int, int, int], tuple[int, int, int, int]]] | None = None
               ) -> Image.Image:
        img = Image.new("RGBA", (DEMO_W, DEMO_H), (*self.bg, 255))
        # Subtle parchment backdrop gradient + floor grid
        draw = ImageDraw.Draw(img, "RGBA")
        for y in range(DEMO_H):
            t = y / float(DEMO_H)
            r = clamp(self.bg[0] - t * 14)
            g = clamp(self.bg[1] - t * 14)
            b = clamp(self.bg[2] - t * 16)
            draw.line([(0, y), (DEMO_W - 1, y)], fill=(r, g, b, 255))

        # Sort voxels back-to-front (painter's algorithm: x+z ascending, then y ascending)
        ordered = sorted(voxels.items(), key=lambda kv: (kv[0][0] + kv[0][2], kv[0][1], kv[0][0]))

        hw = self.tw / 2.0
        hh = self.th / 2.0
        ch = self.ch

        for (x, y, z), mat in ordered:
            top_c, left_c, right_c, out_c = PAL.get(mat, PAL["stone"])
            is_ghost = mat.startswith("ghost")
            alpha = ghost_alpha if is_ghost else 255

            cx, cy = self.project(x, y, z)
            # Top diamond
            p_top = (cx, cy - hh)
            p_right = (cx + hw, cy)
            p_bot = (cx, cy + hh)
            p_left = (cx - hw, cy)

            # Bottom vertices
            b_right = (cx + hw, cy + ch)
            b_bot = (cx, cy + hh + ch)
            b_left = (cx - hw, cy + ch)

            draw.polygon([p_left, p_bot, b_bot, b_left], fill=(*left_c, alpha), outline=(*out_c, min(255, alpha + 50)))
            draw.polygon([p_right, p_bot, b_bot, b_right], fill=(*right_c, alpha), outline=(*out_c, min(255, alpha + 50)))
            draw.polygon([p_top, p_right, p_bot, p_left], fill=(*top_c, alpha), outline=(*out_c, min(255, alpha + 60)))

            # Subtle ore/TNT visual accent
            if mat == "diamond_ore":
                draw.rectangle([cx - 2, cy - 1, cx + 1, cy + 1], fill=(92, 234, 240, 255))
            elif mat == "gold_ore":
                draw.rectangle([cx - 2, cy - 1, cx + 1, cy + 1], fill=(248, 212, 68, 255))
            elif mat == "tnt":
                draw.line([(cx - hw + 1, cy + ch // 2), (cx - 1, cy + hh + ch // 2)], fill=(245, 240, 232, 255), width=2)
                draw.line([(cx + 1, cy + hh + ch // 2), (cx + hw - 1, cy + ch // 2)], fill=(245, 240, 232, 255), width=2)

        # Optional bounding-box wireframes
        if wire_boxes:
            for (x0, y0, z0), (x1, y1, z1), color in wire_boxes:
                corners = {}
                for ix in (x0, x1 + 1):
                    for iy in (y0, y1 + 1):
                        for iz in (z0, z1 + 1):
                            corners[(ix, iy, iz)] = self.project(ix - 0.5, iy - 0.5, iz - 0.5)
                edges = [
                    ((x0, y0, z0), (x1 + 1, y0, z0)), ((x0, y0, z0), (x0, y0, z1 + 1)),
                    ((x1 + 1, y0, z0), (x1 + 1, y0, z1 + 1)), ((x0, y0, z1 + 1), (x1 + 1, y0, z1 + 1)),
                    ((x0, y1 + 1, z0), (x1 + 1, y1 + 1, z0)), ((x0, y1 + 1, z0), (x0, y1 + 1, z1 + 1)),
                    ((x1 + 1, y1 + 1, z0), (x1 + 1, y1 + 1, z1 + 1)), ((x0, y1 + 1, z1 + 1), (x1 + 1, y1 + 1, z1 + 1)),
                    ((x0, y0, z0), (x0, y1 + 1, z0)), ((x1 + 1, y0, z0), (x1 + 1, y1 + 1, z0)),
                    ((x0, y0, z1 + 1), (x0, y1 + 1, z1 + 1)), ((x1 + 1, y0, z1 + 1), (x1 + 1, y1 + 1, z1 + 1)),
                ]
                for a, b in edges:
                    draw.line([corners[a], corners[b]], fill=color, width=1)

        # Clean step badge at bottom-left
        if badge:
            bw = len(badge) * 6 + 10
            bh = 13
            bx, by = 5, DEMO_H - bh - 4
            draw.rectangle([bx, by, bx + bw, by + bh], fill=(46, 32, 20, 205), outline=(186, 152, 102, 230))
            draw.text((bx + 5, by + 2), badge, fill=(248, 236, 206, 255))

        return img


def floor_base(rx: range, rz: range, mat: str = "grass") -> dict[tuple[int, int, int], str]:
    return {(x, 0, z): mat for x in rx for z in rz}


def save_anim_webp(name: str, frames: list[Image.Image], durations: list[int]) -> None:
    out = MEDIA_OUT / f"{name}.webp"
    frames[0].save(
        out,
        format="WEBP",
        save_all=True,
        append_images=frames[1:],
        duration=durations,
        loop=0,
        lossless=False,
        quality=84,
        method=4,
    )


def build_all_demos() -> None:
    # 1. Direction mode
    sc = IsoScene(14, 7, 9, 100, 74)
    base = floor_base(range(-3, 4), range(-3, 4), "grass")
    base[(0, 1, 0)] = "oak"
    frames = []
    # Step 1: single block; Step 2: preview 4 blocks up/out; Step 3: placed!
    f0 = dict(base)
    frames.append(sc.render(f0, "Target face"))
    f1 = dict(base)
    for k in range(1, 5):
        f1[(k, 1, 0)] = "ghost"
    frames.append(sc.render(f1, "Preview (x4)"))
    f2 = dict(base)
    for k in range(1, 5):
        f2[(k, 1, 0)] = "oak"
    frames.append(sc.render(f2, "Placed!"))
    f3 = dict(f2)
    for k in range(2, 5):
        f3[(0, k, 0)] = "ghost"
    frames.append(sc.render(f3, "Or stack up"))
    f4 = dict(f2)
    for k in range(2, 5):
        f4[(0, k, 0)] = "oak"
    frames.append(sc.render(f4, "1-click extend"))
    save_anim_webp("mode_direction", frames, [700, 800, 900, 800, 1100])

    # 2. Row / Column mode
    sc = IsoScene(13, 6, 8, 100, 78)
    base = floor_base(range(-4, 5), range(-3, 4), "grass")
    base[(0, 1, 0)] = "brick"
    frames = []
    f_row_g = dict(base)
    for x in range(-3, 4):
        if x != 0: f_row_g[(x, 1, 0)] = "ghost"
    frames.append(sc.render(f_row_g, "Row preview"))
    f_row = dict(base)
    for x in range(-3, 4): f_row[(x, 1, 0)] = "brick"
    frames.append(sc.render(f_row, "Row placed"))
    f_col_g = dict(base)
    for y in range(2, 6): f_col_g[(0, y, 0)] = "ghost_green"
    frames.append(sc.render(f_col_g, "X -> Column"))
    f_col = dict(base)
    for y in range(1, 6): f_col[(0, y, 0)] = "brick"
    frames.append(sc.render(f_col, "Column placed"))
    save_anim_webp("mode_row_col", frames, [850, 950, 850, 1050])

    # 3. Fill mode
    sc = IsoScene(13, 6, 8, 100, 74)
    base = floor_base(range(-3, 4), range(-3, 4), "grass")
    frames = []
    f1 = dict(base); f1[(-2, 1, -2)] = "p1"
    frames.append(sc.render(f1, "Click 1: P1"))
    f2 = dict(f1); f2[(2, 1, 2)] = "p2"
    for x in range(-2, 3):
        for z in range(-2, 3):
            if (x, z) not in [(-2, -2), (2, 2)]:
                f2[(x, 1, z)] = "ghost"
    frames.append(sc.render(f2, "Click 2: P2"))
    f3 = dict(base)
    for x in range(-2, 3):
        for z in range(-2, 3):
            f3[(x, 1, z)] = "sandstone"
    frames.append(sc.render(f3, "Filled!"))
    f4 = dict(base)
    for x in range(-2, 3):
        for z in range(-2, 3):
            if x in (-2, 2) or z in (-2, 2):
                f4[(x, 1, z)] = "sandstone"
                f4[(x, 2, z)] = "sandstone"
    frames.append(sc.render(f4, "Or Hollow"))
    save_anim_webp("mode_fill", frames, [750, 900, 1000, 1050])

    # 4. Area mode (flood-fill connected blocks)
    sc = IsoScene(13, 6, 8, 100, 74)
    base = floor_base(range(-3, 4), range(-3, 4), "grass")
    wall = [(-2, 1, -1), (-1, 1, -1), (0, 1, -1), (1, 1, -1),
            (-1, 1, 0), (0, 1, 0), (1, 1, 0), (0, 1, 1), (1, 1, 1)]
    for pos in wall: base[pos] = "stone"
    frames = []
    frames.append(sc.render(base, "Matching area"))
    f1 = dict(base)
    for x, y, z in wall[:4]: f1[(x, y + 1, z)] = "ghost"
    frames.append(sc.render(f1, "Flood spread..."))
    f2 = dict(base)
    for x, y, z in wall: f2[(x, y + 1, z)] = "ghost"
    frames.append(sc.render(f2, "All connected"))
    f3 = dict(base)
    for x, y, z in wall: f3[(x, y + 1, z)] = "stone"
    frames.append(sc.render(f3, "Extended!"))
    save_anim_webp("mode_area", frames, [750, 650, 800, 1100])

    # 5. Box mode (1-click 3D box)
    sc = IsoScene(13, 6, 8, 100, 78)
    base = floor_base(range(-3, 4), range(-3, 4), "grass")
    frames = []
    f0 = dict(base); f0[(0, 1, 0)] = "p1"
    frames.append(sc.render(f0, "Aim at block"))
    f1 = dict(base)
    for x in range(-1, 3):
        for y in range(1, 4):
            for z in range(-1, 3):
                if x in (-1, 2) or y in (1, 3) or z in (-1, 2):
                    f1[(x, y, z)] = "ghost"
    frames.append(sc.render(f1, "4x3x4 Box"))
    f2 = dict(base)
    for x in range(-1, 3):
        for y in range(1, 4):
            for z in range(-1, 3):
                if x in (-1, 2) or y in (1, 3) or z in (-1, 2):
                    f2[(x, y, z)] = "oak"
    frames.append(sc.render(f2, "1-click Box!"))
    save_anim_webp("mode_box", frames, [700, 900, 1200])

    # 6. Grid mode (MxN spaced grid)
    sc = IsoScene(12, 6, 7, 100, 74)
    base = floor_base(range(-4, 5), range(-4, 5), "grass")
    frames = []
    f0 = dict(base)
    for x in (-3, -1, 1, 3):
        for z in (-3, -1, 1, 3):
            f0[(x, 1, z)] = "ghost"
    frames.append(sc.render(f0, "4x4 Grid skip=1"))
    f1 = dict(base)
    for x in (-3, -1, 1, 3):
        for z in (-3, -1, 1, 3):
            f1[(x, 1, z)] = "copper"
    frames.append(sc.render(f1, "Placed!"))
    f2 = dict(base)
    for x in (-3, 0, 3):
        for z in (-3, 0, 3):
            f2[(x, 1, z)] = "ghost_green"
    frames.append(sc.render(f2, "Adjust spacing"))
    f3 = dict(base)
    for x in (-3, 0, 3):
        for z in (-3, 0, 3):
            f3[(x, 1, z)] = "copper"
    frames.append(sc.render(f3, "3x3 skip=2"))
    save_anim_webp("mode_grid", frames, [850, 950, 850, 1050])

    # 7. Line mode (2 clicks 3D line)
    sc = IsoScene(12, 6, 7, 100, 82)
    base = floor_base(range(-4, 5), range(-4, 5), "grass")
    pts = [(-3, 1, -2), (-2, 1, -1), (-1, 2, -1), (0, 2, 0), (1, 3, 1), (2, 3, 1), (3, 4, 2)]
    frames = []
    f0 = dict(base); f0[pts[0]] = "p1"
    frames.append(sc.render(f0, "Click 1: Start"))
    f1 = dict(base); f1[pts[0]] = "p1"; f1[pts[-1]] = "p2"
    for p in pts[1:-1]: f1[p] = "ghost"
    frames.append(sc.render(f1, "Click 2: End"))
    f2 = dict(base)
    for p in pts: f2[p] = "brick"
    frames.append(sc.render(f2, "3D Line!"))
    save_anim_webp("mode_line", frames, [750, 900, 1200])

    # 8. Circle mode (hollow & filled)
    sc = IsoScene(10, 5, 6, 100, 68)
    base = floor_base(range(-5, 6), range(-5, 6), "grass")
    ring, disc = [], []
    for x in range(-4, 5):
        for z in range(-4, 5):
            d = math.hypot(x, z)
            if d <= 4.1:
                disc.append((x, 1, z))
                if d >= 3.1:
                    ring.append((x, 1, z))
    frames = []
    f0 = dict(base); f0[(0, 1, 0)] = "p1"
    frames.append(sc.render(f0, "Click 1: Center"))
    f1 = dict(base); f1[(0, 1, 0)] = "p1"
    for p in ring: f1[p] = "ghost"
    f1[(4, 1, 0)] = "p2"
    frames.append(sc.render(f1, "Click 2: Edge"))
    f2 = dict(base)
    for p in ring: f2[p] = "stone"
    frames.append(sc.render(f2, "Hollow Circle"))
    f3 = dict(base)
    for p in disc: f3[p] = "stone"
    frames.append(sc.render(f3, "K -> Filled"))
    save_anim_webp("mode_circle", frames, [700, 850, 950, 1050])

    # 9. Sphere mode
    sc = IsoScene(10, 5, 6, 100, 76)
    base = floor_base(range(-4, 5), range(-4, 5), "grass")
    sph = []
    for x in range(-3, 4):
        for y in range(1, 7):
            for z in range(-3, 4):
                d = math.sqrt(x * x + (y - 3.5) ** 2 + z * z)
                if d <= 2.9:
                    sph.append((x, y, z))
    frames = []
    f0 = dict(base); f0[(0, 3, 0)] = "p1"
    frames.append(sc.render(f0, "Click 1: Center"))
    f1 = dict(base)
    for p in sph: f1[p] = "ghost"
    frames.append(sc.render(f1, "Click 2: Radius"))
    f2 = dict(base)
    for p in sph: f2[p] = "sandstone"
    frames.append(sc.render(f2, "3D Sphere!"))
    save_anim_webp("mode_sphere", frames, [700, 900, 1200])

    # 10. Rock mode (organic terrain + R randomize)
    sc = IsoScene(11, 5, 6, 100, 76)
    base = floor_base(range(-4, 5), range(-4, 5), "grass")
    def make_rock(seed: int) -> list[tuple[int, int, int]]:
        r = random.Random(seed)
        pts = []
        for x in range(-3, 4):
            for y in range(1, 5):
                for z in range(-3, 4):
                    d = math.sqrt((x * 0.9) ** 2 + ((y - 1.5) * 1.1) ** 2 + (z * 0.9) ** 2)
                    if d < 2.2 + r.uniform(-0.6, 0.7):
                        pts.append((x, y, z))
        return pts
    frames = []
    r1 = make_rock(101)
    r2 = make_rock(202)
    f0 = dict(base)
    for p in r1: f0[p] = "ghost"
    frames.append(sc.render(f0, "Rock preview"))
    f1 = dict(base)
    for p in r2: f1[p] = "ghost_green"
    frames.append(sc.render(f1, "R -> Randomize"))
    f2 = dict(base)
    for p in r2: f2[p] = "cobble"
    frames.append(sc.render(f2, "Natural rock!"))
    save_anim_webp("mode_rock", frames, [850, 900, 1200])

    # 11. Copy mode
    sc = IsoScene(12, 6, 7, 100, 82)
    base = floor_base(range(-4, 5), range(-4, 5), "grass")
    arch = [(-1, 1, 0), (-1, 2, 0), (-1, 3, 0), (0, 3, 0), (1, 3, 0), (1, 2, 0), (1, 1, 0)]
    for p in arch: base[p] = "brick"
    frames = []
    f0 = dict(base); f0[(-1, 1, 0)] = "p1"
    frames.append(sc.render(f0, "Click 1: Corner"))
    f1 = dict(base)
    frames.append(sc.render(f1, "Click 2: Box", wire_boxes=[((-1, 1, 0), (1, 3, 0), (70, 210, 240, 255))]))
    f2 = dict(base)
    for p in arch: f2[p] = "ghost"
    frames.append(sc.render(f2, "Copied!", wire_boxes=[((-1, 1, 0), (1, 3, 0), (100, 240, 120, 255))]))
    save_anim_webp("mode_copy", frames, [750, 900, 1100])

    # 12. Paste mode (rotate 90 & paste)
    sc = IsoScene(12, 6, 7, 100, 82)
    base = floor_base(range(-4, 5), range(-4, 5), "grass")
    arch_x = [(-1, 1, 0), (-1, 2, 0), (-1, 3, 0), (0, 3, 0), (1, 3, 0), (1, 2, 0), (1, 1, 0)]
    arch_z = [(0, 1, -1), (0, 2, -1), (0, 3, -1), (0, 3, 0), (0, 3, 1), (0, 2, 1), (0, 1, 1)]
    frames = []
    f0 = dict(base)
    for p in arch_x: f0[p] = "ghost"
    frames.append(sc.render(f0, "Paste preview"))
    f1 = dict(base)
    for p in arch_z: f1[p] = "ghost_green"
    frames.append(sc.render(f1, "R -> Rotate 90"))
    f2 = dict(base)
    for p in arch_z: f2[p] = "brick"
    frames.append(sc.render(f2, "Pasted!"))
    save_anim_webp("mode_paste", frames, [850, 850, 1150])

    # 13. Vein mode (ore vein destruction)
    sc = IsoScene(13, 6, 8, 100, 78)
    base = floor_base(range(-3, 4), range(-3, 4), "stone")
    vein = [(0, 1, 0), (1, 1, 0), (1, 2, 0), (0, 2, 1), (1, 2, 1), (1, 3, 1)]
    stone_shell = [(-1, 1, 0), (-1, 2, 0), (0, 1, -1), (1, 1, -1), (2, 1, 0), (0, 1, 1)]
    for p in stone_shell: base[p] = "stone"
    for p in vein: base[p] = "diamond_ore"
    frames = []
    frames.append(sc.render(base, "Ore vein"))
    f1 = dict(base)
    for p in vein: f1[p] = "ghost_red"
    frames.append(sc.render(f1, "Vein selected"))
    f2 = dict(base)
    for p in vein: del f2[p]
    frames.append(sc.render(f2, "Mined at once!"))
    save_anim_webp("mode_vein", frames, [800, 900, 1150])

    # 14. Blast mode (explosion crater)
    sc = IsoScene(11, 5, 6, 100, 74)
    block = {}
    for x in range(-3, 4):
        for y in range(0, 3):
            for z in range(-3, 4):
                block[(x, y, z)] = "stone" if y < 2 else "grass"
    crater_pts = [p for p in block if math.sqrt(p[0] ** 2 + (p[1] - 2) ** 2 + p[2] ** 2) <= 2.3]
    frames = []
    f0 = dict(block); f0[(0, 3, 0)] = "tnt"
    frames.append(sc.render(f0, "Needs TNT"))
    f1 = dict(block)
    for p in crater_pts: f1[p] = "ghost_red"
    frames.append(sc.render(f1, "Blast radius"))
    f2 = dict(block)
    for p in crater_pts: del f2[p]
    frames.append(sc.render(f2, "Blasted!"))
    save_anim_webp("mode_blast", frames, [750, 900, 1200])

    # 15. Actions overview (Place, Replace, Destroy, Use)
    sc = IsoScene(13, 6, 8, 100, 74)
    base = floor_base(range(-3, 4), range(-3, 4), "grass")
    row = [(-2, 1, 0), (-1, 1, 0), (0, 1, 0), (1, 1, 0), (2, 1, 0)]
    frames = []
    f_place = dict(base)
    for p in row: f_place[p] = "oak"
    frames.append(sc.render(f_place, "1. Place"))
    f_rep = dict(base)
    for p in row: f_rep[p] = "brick"
    frames.append(sc.render(f_rep, "2. Replace"))
    f_des = dict(base)
    for p in row: f_des[p] = "ghost_red"
    frames.append(sc.render(f_des, "3. Destroy"))
    f_use = dict(base)
    for p in row: f_use[p] = "stripped"
    frames.append(sc.render(f_use, "4. Use (Tools)"))
    save_anim_webp("actions_overview", frames, [950, 950, 950, 1050])

    # 16. Pin & nudge demo
    sc = IsoScene(13, 6, 8, 100, 76)
    base = floor_base(range(-3, 4), range(-3, 4), "grass")
    frames = []
    for ox, label in [(-1, "G -> Pin"), (0, "Arrows: Nudge"), (1, "Shift+Up: +Y")]:
        f = dict(base)
        y_off = 2 if ox == 1 else 1
        for dx in range(-1, 2):
            f[(ox + dx, y_off, 0)] = "ghost"
        frames.append(sc.render(f, label))
    f_done = dict(base)
    for dx in range(-1, 2): f_done[(1 + dx, 2, 0)] = "copper"
    frames.append(sc.render(f_done, "Placed!"))
    save_anim_webp("pin_nudge", frames, [850, 800, 850, 1100])

    # 17. Palette modes (Random, Sequential, Gradient)
    sc = IsoScene(12, 6, 7, 100, 82)
    base = floor_base(range(-3, 4), range(-3, 4), "grass")
    mats = ["deepslate", "stone", "sandstone"]
    frames = []
    # Random
    r = random.Random(7)
    f_rand = dict(base)
    for x in range(-2, 3):
        for y in range(1, 4):
            f_rand[(x, y, 0)] = r.choice(mats)
    frames.append(sc.render(f_rand, "Random"))
    # Sequential
    f_seq = dict(base)
    idx = 0
    for y in range(1, 4):
        for x in range(-2, 3):
            f_seq[(x, y, 0)] = mats[idx % 3]
            idx += 1
    frames.append(sc.render(f_seq, "Sequential"))
    # Gradient
    f_grad = dict(base)
    for y in range(1, 4):
        for x in range(-2, 3):
            f_grad[(x, y, 0)] = mats[y - 1]
    frames.append(sc.render(f_grad, "Gradient"))
    save_anim_webp("palette_modes", frames, [1100, 1100, 1200])

    # 18. Blueprint workflow (Copy -> Swap Block -> Paste)
    sc = IsoScene(12, 6, 7, 100, 82)
    base = floor_base(range(-3, 4), range(-3, 4), "grass")
    pillar = [(-1, 1, 0), (-1, 2, 0), (-1, 3, 0), (0, 3, 0), (1, 3, 0), (1, 2, 0), (1, 1, 0)]
    frames = []
    f0 = dict(base)
    for p in pillar: f0[p] = "stone"
    frames.append(sc.render(f0, "1. Copy + Save", wire_boxes=[((-1, 1, 0), (1, 3, 0), (70, 210, 240, 255))]))
    f1 = dict(base)
    for p in pillar: f1[p] = "ghost"
    frames.append(sc.render(f1, "2. Swap Stone"))
    f2 = dict(base)
    for p in pillar: f2[p] = "deepslate"
    frames.append(sc.render(f2, "3. Paste New!"))
    save_anim_webp("blueprint_workflow", frames, [1000, 900, 1200])


def main() -> None:
    generate_book_background()
    generate_bookmark_tabs()
    generate_widgets()
    build_all_demos()

    total_bytes = sum(p.stat().st_size for p in list(GUI_OUT.glob("*.png")) + list(MEDIA_OUT.glob("*.webp")))
    webp_files = sorted(MEDIA_OUT.glob("*.webp"))
    print(f"Generated {len(list(GUI_OUT.glob('*.png')))} UI PNGs and {len(webp_files)} animated WebP demos.")
    print(f"Total handbook media size: {total_bytes / 1024:.1f} KB")
    for wf in webp_files:
        print(f"  {wf.name}: {wf.stat().st_size / 1024:.1f} KB")


if __name__ == "__main__":
    main()
