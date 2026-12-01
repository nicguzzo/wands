#!/usr/bin/env python3
"""Build animated .webp handbook demos from in-game Minecraft screenshots.

Expected folder structure under test-env/handbook_shots/ (matches the capture layout):
    test-env/handbook_shots/
    ├── actions_overview/          # Flat frames -> actions_overview.webp
    ├── blueprint_workflow/        # Flat frames -> blueprint_workflow.webp
    ├── pin_nudge/                 # Flat frames -> pin_nudge.webp
    ├── palette_modes/             # Sectioned animation -> palette_modes.webp
    │   ├── random/
    │   ├── sequential/
    │   └── gradient/
    └── modes/                     # Group directory -> one .webp per subfolder
        ├── mode_direction/
        ├── mode_row_col/
        ├── mode_fill/
        └── ...

Usage:
    # Preview what will be built from test-env/handbook_shots:
    python3 scripts/build_handbook_webp.py --dry-run

    # Build all 18 animations into src/main/resources/assets/wands/textures/handbook/:
    python3 scripts/build_handbook_webp.py

    # Build specific animations only:
    python3 scripts/build_handbook_webp.py --only mode_fill palette_modes blueprint_workflow

    # Build without step badges, or with custom size/quality:
    python3 scripts/build_handbook_webp.py --no-badges
    python3 scripts/build_handbook_webp.py --width 400 --height 232 --quality 88

    # Scaffold folders + starter manifest.json if starting fresh:
    python3 scripts/build_handbook_webp.py --init
"""
from __future__ import annotations

import argparse
import json
import re
import sys
from dataclasses import dataclass
from pathlib import Path
from typing import Any

try:
    from PIL import Image, ImageDraw, ImageFont
except ImportError as exc:
    sys.exit(f"Pillow is required (pip install pillow): {exc}")

ROOT = Path(__file__).resolve().parents[1]
DEFAULT_INPUT = ROOT / "test-env" / "handbook_shots"
DEFAULT_OUTPUT = ROOT / "src" / "main" / "resources" / "assets" / "wands" / "textures" / "handbook"

IMAGE_EXTS = {".png", ".jpg", ".jpeg", ".webp", ".bmp"}

# Category directories whose immediate subdirectories are individual animations.
GROUP_DIRS = {"modes"}

# All 18 handbook animations (matches WebPDecoderTest.ALL_WEBPS) with default paths,
# frame/section durations (ms), and optional badges tuned to the captured sequences.
DEFAULT_MANIFEST: dict[str, dict[str, Any]] = {
    "mode_direction": {
        "path": "modes/mode_direction",
        "durations": [700, 700, 700, 800, 1100],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_row_col": {
        "path": "modes/mode_row_col",
        "durations": [700, 700, 900, 800, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_fill": {
        "path": "modes/mode_fill",
        "durations": [550, 550, 550, 550, 550, 750, 650, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_area": {
        "path": "modes/mode_area",
        "durations": [700, 700, 700, 850, 750, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_box": {
        "path": "modes/mode_box",
        "durations": [600, 650, 700, 550, 650, 700, 550, 650, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_grid": {
        "path": "modes/mode_grid",
        "durations": [650, 650, 650, 700, 850, 750, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_line": {
        "path": "modes/mode_line",
        "durations": [800, 900, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_circle": {
        "path": "modes/mode_circle",
        "durations": [800, 900, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_sphere": {
        "path": "modes/mode_sphere",
        "durations": [750, 750, 800, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_rock": {
        "path": "modes/mode_rock",
        "durations": [650, 750, 750, 750, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_copy": {
        "path": "modes/mode_copy",
        "durations": [800, 900, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_paste": {
        "path": "modes/mode_paste",
        "durations": [800, 850, 850, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_vein": {
        "path": "modes/mode_vein",
        "durations": [800, 950, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "mode_blast": {
        "path": "modes/mode_blast",
        "durations": [850, 850, 1200],
        "badges": [],
        "zoom": 1.0,
    },
    "actions_overview": {
        "path": "actions_overview",
        "durations": [650, 750, 1000, 650, 750, 1000, 750, 1000, 650, 750, 1200],
        "badges": [
            "1. Place", "1. Place", "1. Place",
            "2. Replace", "2. Replace", "2. Replace",
            "3. Destroy", "3. Destroy",
            "4. Use", "4. Use", "4. Use",
        ],
        "zoom": 1.0,
    },
    "pin_nudge": {
        "path": "pin_nudge",
        "durations": [700, 700, 450, 450, 450, 450, 500, 1200],
        "badges": ["Pin", "Pin", "Nudge", "Nudge", "Nudge", "Nudge", "Nudge", "Placed!"],
        "zoom": 1.0,
    },
    "palette_modes": {
        "path": "palette_modes",
        "sections": [
            {"dir": "random", "badge": "Random", "durations": [600, 750, 1150]},
            {"dir": "sequential", "badge": "Sequential", "durations": [600, 750, 1150]},
            {"dir": "gradient", "badge": "Gradient", "durations": [600, 750, 1150]},
        ],
        "zoom": 1.0,
    },
    "blueprint_workflow": {
        "path": "blueprint_workflow",
        "durations": [850, 800, 1000, 900, 1250],
        "badges": ["1. Copy", "2. Paste", "2. Paste", "3. Swap Block", "3. Swap Block"],
        "zoom": 1.0,
    },
}


@dataclass
class FrameSpec:
    path: Path
    duration_ms: int
    badge: str
    zoom: float
    crop: list[float] | None


def frame_sort_key(path: Path) -> list[tuple[int, int | str]]:
    """Natural sort on filename stem so foo_18.59.41.png sorts strictly before foo_18.59.41_2.png."""
    parts = re.split(r"(\d+)", path.stem)
    return [(0, int(p)) if p.isdigit() else (1, p.lower()) for p in parts if p]


def list_images(folder: Path) -> list[Path]:
    return sorted(
        (p for p in folder.iterdir() if p.is_file() and p.suffix.lower() in IMAGE_EXTS),
        key=frame_sort_key,
    )


def list_subdirs(folder: Path) -> list[Path]:
    return sorted(
        (p for p in folder.iterdir() if p.is_dir() and not p.name.startswith(".")),
        key=frame_sort_key,
    )


def init_workspace(input_dir: Path, force_manifest: bool = False) -> None:
    input_dir.mkdir(parents=True, exist_ok=True)
    folder_count = 0
    for name, cfg in DEFAULT_MANIFEST.items():
        rel = cfg.get("path", name)
        target = input_dir / rel
        target.mkdir(parents=True, exist_ok=True)
        folder_count += 1
        for sec in cfg.get("sections", []):
            (target / sec["dir"]).mkdir(parents=True, exist_ok=True)

    manifest_path = input_dir / "manifest.json"
    if force_manifest or not manifest_path.exists():
        manifest_data = {
            "_notes": (
                "Optional per-animation settings. "
                "'path': relative folder path under handbook_shots; "
                "'durations': ms per frame; "
                "'badges': optional bottom-left labels per frame (set to [] or pass --no-badges to omit); "
                "'sections': ordered list of {dir, badge, durations, zoom, crop} for sectioned folders like palette_modes; "
                "'zoom': center-zoom factor >= 1.0; "
                "'crop': optional normalized [left, top, right, bottom] in 0..1 before aspect-crop."
            ),
            "animations": DEFAULT_MANIFEST,
        }
        manifest_path.write_text(json.dumps(manifest_data, indent=2) + "\n", encoding="utf-8")
        print(f"Wrote {manifest_path}")
    else:
        print(f"Manifest already exists: {manifest_path} (kept untouched; pass --force-manifest to overwrite)")

    print(f"Initialized {folder_count} animation folders under {input_dir}")


def load_manifest(input_dir: Path) -> dict[str, dict[str, Any]]:
    manifest_path = input_dir / "manifest.json"
    merged = {k: json.loads(json.dumps(v)) for k, v in DEFAULT_MANIFEST.items()}
    if manifest_path.exists():
        raw = json.loads(manifest_path.read_text(encoding="utf-8"))
        entries = raw.get("animations", raw) if isinstance(raw, dict) else {}
        if isinstance(entries, dict):
            for key, val in entries.items():
                if key.startswith("_") or not isinstance(val, dict):
                    continue
                base = merged.get(key, {})
                base.update(val)
                merged[key] = base
    return merged


def resolve_animation_dir(input_dir: Path, name: str, cfg: dict[str, Any]) -> Path | None:
    """Locate an animation's folder by configured path, flat name, or group subdirectory."""
    candidates: list[Path] = []
    if "path" in cfg and cfg["path"]:
        candidates.append(input_dir / cfg["path"])
    candidates.append(input_dir / name)
    for group in sorted(GROUP_DIRS):
        candidates.append(input_dir / group / name)

    for cand in candidates:
        if cand.is_dir():
            return cand
    return None


def discover_extra_animations(input_dir: Path, known_dirs: set[Path], known_names: set[str]) -> list[tuple[str, Path]]:
    """Find additional animation folders at top-level or inside GROUP_DIRS."""
    extras: list[tuple[str, Path]] = []
    seen_names = set(known_names)
    seen_dirs = {p.resolve() for p in known_dirs}

    for child in list_subdirs(input_dir):
        if child.name in GROUP_DIRS:
            for sub in list_subdirs(child):
                if sub.resolve() not in seen_dirs and sub.name not in seen_names:
                    extras.append((sub.name, sub))
                    seen_names.add(sub.name)
                    seen_dirs.add(sub.resolve())
        elif child.resolve() not in seen_dirs and child.name not in seen_names:
            extras.append((child.name, child))
            seen_names.add(child.name)
            seen_dirs.add(child.resolve())
    return extras


def resolve_durations(n_frames: int, cfg_durations: list[int] | None, default_ms: int, last_ms: int) -> list[int]:
    if cfg_durations and len(cfg_durations) >= n_frames:
        return [max(16, int(d)) for d in cfg_durations[:n_frames]]
    if cfg_durations and len(cfg_durations) > 0:
        res = [max(16, int(d)) for d in cfg_durations]
        while len(res) < n_frames:
            res.append(last_ms if len(res) == n_frames - 1 else default_ms)
        return res
    if n_frames == 1:
        return [max(1000, last_ms)]
    return [default_ms] * (n_frames - 1) + [last_ms]


def collect_frame_specs(folder: Path, cfg: dict[str, Any], args: argparse.Namespace) -> list[FrameSpec]:
    """Collect ordered frames from either flat images or sectioned subfolders (e.g. palette_modes/*)."""
    base_zoom = args.zoom if args.zoom is not None else float(cfg.get("zoom", 1.0))
    base_crop = cfg.get("crop")
    cfg_badges = cfg.get("badges") or []

    direct_images = list_images(folder)
    subdirs = list_subdirs(folder)
    cfg_sections = cfg.get("sections") or []

    # Sectioned mode: either explicitly configured via "sections", or folder has only subfolders.
    if cfg_sections or (not direct_images and subdirs):
        specs: list[FrameSpec] = []
        used_dirs: set[str] = set()

        ordered_sections: list[dict[str, Any]] = []
        for sec in cfg_sections:
            sec_name = sec["dir"]
            sec_path = folder / sec_name
            if sec_path.is_dir():
                ordered_sections.append(sec)
                used_dirs.add(sec_name)

        # Append any additional subfolders not listed in manifest in natural order.
        for sub in subdirs:
            if sub.name not in used_dirs:
                ordered_sections.append({
                    "dir": sub.name,
                    "badge": sub.name.replace("_", " ").title(),
                })

        for sec in ordered_sections:
            sec_path = folder / sec["dir"]
            imgs = list_images(sec_path)
            if not imgs:
                continue
            sec_zoom = args.zoom if args.zoom is not None else float(sec.get("zoom", base_zoom))
            sec_crop = sec.get("crop", base_crop)
            sec_durations = resolve_durations(len(imgs), sec.get("durations"), args.duration, args.last_duration)
            sec_badges = sec.get("badges")
            sec_badge_label = str(sec.get("badge", ""))
            for idx, p in enumerate(imgs):
                if sec_badges and idx < len(sec_badges):
                    badge = str(sec_badges[idx] or "")
                else:
                    badge = sec_badge_label
                specs.append(FrameSpec(p, sec_durations[idx], badge, sec_zoom, sec_crop))
        return specs

    # Flat folder mode: direct images inside folder.
    if not direct_images:
        return []
    durations = resolve_durations(len(direct_images), cfg.get("durations"), args.duration, args.last_duration)
    specs = []
    for idx, p in enumerate(direct_images):
        badge = str(cfg_badges[idx]) if idx < len(cfg_badges) and cfg_badges[idx] else ""
        specs.append(FrameSpec(p, durations[idx], badge, base_zoom, base_crop))
    return specs


def crop_and_resize(
    img: Image.Image,
    target_w: int,
    target_h: int,
    zoom: float = 1.0,
    crop_norm: list[float] | None = None,
) -> Image.Image:
    # Convert via RGB -> RGBA so alpha is always opaque 255 (required by WebPDecoderTest).
    img = img.convert("RGB")
    w, h = img.size

    if crop_norm and len(crop_norm) == 4:
        l, t, r, b = crop_norm
        x0 = max(0, min(w - 1, int(round(l * w))))
        y0 = max(0, min(h - 1, int(round(t * h))))
        x1 = max(x0 + 1, min(w, int(round(r * w))))
        y1 = max(y0 + 1, min(h, int(round(b * h))))
        img = img.crop((x0, y0, x1, y1))
        w, h = img.size

    zoom = max(1.0, float(zoom))
    if zoom > 1.0:
        zw = max(1, int(round(w / zoom)))
        zh = max(1, int(round(h / zoom)))
        x0 = (w - zw) // 2
        y0 = (h - zh) // 2
        img = img.crop((x0, y0, x0 + zw, y0 + zh))
        w, h = img.size

    target_aspect = target_w / float(target_h)
    cur_aspect = w / float(h)
    if cur_aspect > target_aspect:
        new_w = max(1, int(round(h * target_aspect)))
        x0 = (w - new_w) // 2
        img = img.crop((x0, 0, x0 + new_w, h))
    elif cur_aspect < target_aspect:
        new_h = max(1, int(round(w / target_aspect)))
        y0 = (h - new_h) // 2
        img = img.crop((0, y0, w, y0 + new_h))

    img = img.resize((target_w, target_h), Image.Resampling.LANCZOS)
    return img.convert("RGBA")


def draw_badge(img: Image.Image, text: str) -> Image.Image:
    if not text:
        return img
    out = img.copy()
    w, h = out.size
    scale = max(1, round(w / 200.0))

    font = ImageFont.load_default()
    tmp_draw = ImageDraw.Draw(out, "RGBA")
    bbox = tmp_draw.textbbox((0, 0), text, font=font)
    tw = bbox[2] - bbox[0]
    th = bbox[3] - bbox[1]

    pad_x = 5
    pad_y = 3
    bw = tw + pad_x * 2
    bh = max(13, th + pad_y * 2)

    badge = Image.new("RGBA", (bw, bh), (0, 0, 0, 0))
    bdraw = ImageDraw.Draw(badge, "RGBA")
    bdraw.rectangle(
        [0, 0, bw - 1, bh - 1],
        fill=(34, 24, 16, 210),
        outline=(204, 172, 120, 235),
    )
    bdraw.text((pad_x - bbox[0], pad_y - bbox[1] - 1), text, fill=(250, 240, 214, 255), font=font)

    if scale > 1:
        badge = badge.resize((bw * scale, bh * scale), Image.Resampling.NEAREST)

    bx = 5 * scale
    by = h - badge.height - 4 * scale
    out.alpha_composite(badge, (bx, by))
    return out


def verify_webp(path: Path, expected_w: int, expected_h: int) -> tuple[bool, list[str]]:
    warnings: list[str] = []
    data = path.read_bytes()
    if len(data) < 30 or data[0:4] != b"RIFF" or data[8:12] != b"WEBP":
        return False, ["Not a valid RIFF/WEBP file"]
    if data[12:16] != b"VP8X" or (data[20] & 0x02) == 0:
        return False, ["Missing animated VP8X header (needs >= 2 distinct frames)"]

    with Image.open(path) as im:
        if im.size != (expected_w, expected_h):
            warnings.append(f"size {im.size} != expected {(expected_w, expected_h)}")
        n_frames = getattr(im, "n_frames", 1)
        if n_frames < 3:
            warnings.append(f"only {n_frames} frame(s); WebPDecoderTest requires >= 3")
        total_ms = 0
        for i in range(n_frames):
            im.seek(i)
            total_ms += int(im.info.get("duration", 0))
            top_left = im.convert("RGBA").getpixel((0, 0))
            if top_left[3] != 255:
                warnings.append(f"frame {i} top-left pixel alpha={top_left[3]} (expected 255)")
        if total_ms < 1000:
            warnings.append(f"total duration {total_ms}ms < 1000ms (WebPDecoderTest requires >= 1000ms)")

    return True, warnings


def build_one(
    name: str,
    folder: Path,
    out_dir: Path,
    cfg: dict[str, Any],
    args: argparse.Namespace,
) -> tuple[str, str, int]:
    specs = collect_frame_specs(folder, cfg, args)
    if not specs:
        return "skipped", "empty folder", 0
    if len(specs) < 2:
        return "error", f"needs at least 2 screenshots for an animation (found {len(specs)})", 0

    durations = [s.duration_ms for s in specs]
    out_path = out_dir / f"{name}.webp"
    if args.dry_run:
        rel_folder = folder.relative_to(args.input) if folder.is_relative_to(args.input) else folder
        badges_summary = list(dict.fromkeys(s.badge for s in specs if s.badge)) if not args.no_badges else []
        badge_note = f", badges={badges_summary}" if badges_summary else ""
        return "dry-run", f"{rel_folder} -> {len(specs)} frames, {sum(durations)}ms{badge_note}", 0

    frames: list[Image.Image] = []
    for spec in specs:
        with Image.open(spec.path) as raw:
            frame = crop_and_resize(raw, args.width, args.height, zoom=spec.zoom, crop_norm=spec.crop)
        if not args.no_badges and spec.badge:
            frame = draw_badge(frame, spec.badge)
        frames.append(frame)

    out_dir.mkdir(parents=True, exist_ok=True)
    frames[0].save(
        out_path,
        format="WEBP",
        save_all=True,
        append_images=frames[1:],
        duration=durations,
        loop=0,
        lossless=args.lossless,
        quality=args.quality,
        method=4,
    )

    ok, warnings = verify_webp(out_path, args.width, args.height)
    size_bytes = out_path.stat().st_size
    if not ok:
        return "error", f"{out_path.name}: {'; '.join(warnings)}", 0
    msg = f"{len(frames):2d} frames, {sum(durations):5d}ms, {size_bytes / 1024.0:5.1f} KB"
    if warnings:
        msg += f"  [WARN: {'; '.join(warnings)}]"
    return "built", msg, size_bytes


def normalize_target_name(raw: str) -> str:
    cleaned = raw.strip().rstrip("/").removesuffix(".webp")
    return Path(cleaned).name


def parse_args() -> argparse.Namespace:
    ap = argparse.ArgumentParser(
        description="Convert Minecraft screenshot folders under handbook_shots into animated handbook .webp demos."
    )
    ap.add_argument(
        "--init",
        action="store_true",
        help="Create the screenshot folders (modes/*, palette_modes/*, etc.) and starter manifest.json inside --input",
    )
    ap.add_argument(
        "--force-manifest",
        action="store_true",
        help="With --init, overwrite an existing manifest.json",
    )
    ap.add_argument(
        "-i", "--input",
        type=Path,
        default=DEFAULT_INPUT,
        help=f"Directory containing screenshot folders (default: {DEFAULT_INPUT.relative_to(ROOT)})",
    )
    ap.add_argument(
        "-o", "--output",
        type=Path,
        default=DEFAULT_OUTPUT,
        help=f"Output directory for .webp files (default: {DEFAULT_OUTPUT.relative_to(ROOT)})",
    )
    ap.add_argument(
        "--only",
        nargs="+",
        metavar="NAME",
        help="Only build the named animation(s), e.g. --only mode_fill palette_modes",
    )
    ap.add_argument(
        "--width",
        type=int,
        default=200,
        help="Output width in pixels (default: 200; matches WebPDecoderTest)",
    )
    ap.add_argument(
        "--height",
        type=int,
        default=116,
        help="Output height in pixels (default: 116; matches WebPDecoderTest)",
    )
    ap.add_argument(
        "--duration",
        type=int,
        default=750,
        help="Fallback duration per frame in ms when not specified in manifest (default: 750)",
    )
    ap.add_argument(
        "--last-duration",
        type=int,
        default=1200,
        help="Fallback duration for the final frame in ms (default: 1200)",
    )
    ap.add_argument(
        "--quality",
        type=int,
        default=85,
        help="WebP compression quality 0..100 (default: 85)",
    )
    ap.add_argument(
        "--lossless",
        action="store_true",
        help="Use lossless WebP encoding (larger files)",
    )
    ap.add_argument(
        "--zoom",
        type=float,
        default=None,
        help="Override center-zoom factor for all animations (e.g. 1.2 zooms in 20%%)",
    )
    ap.add_argument(
        "--no-badges",
        action="store_true",
        help="Do not draw bottom-left step label badges on frames",
    )
    ap.add_argument(
        "--dry-run",
        action="store_true",
        help="Report discovered folders, frame counts, and durations without writing files",
    )
    return ap.parse_args()


def main() -> int:
    args = parse_args()

    if args.init:
        init_workspace(args.input, force_manifest=args.force_manifest)
        return 0

    if not args.input.exists():
        print(f"Input directory does not exist: {args.input}", file=sys.stderr)
        print("Run with --init first to scaffold folders and manifest.json.", file=sys.stderr)
        return 1

    manifest = load_manifest(args.input)

    resolved: list[tuple[str, Path | None]] = []
    if args.only:
        for raw in args.only:
            name = normalize_target_name(raw)
            cfg = manifest.get(name, {})
            resolved.append((name, resolve_animation_dir(args.input, name, cfg)))
    else:
        known_dirs: set[Path] = set()
        for name, cfg in manifest.items():
            folder = resolve_animation_dir(args.input, name, cfg)
            resolved.append((name, folder))
            if folder is not None:
                known_dirs.add(folder)
        for extra_name, extra_dir in discover_extra_animations(args.input, known_dirs, set(manifest.keys())):
            resolved.append((extra_name, extra_dir))

    built = 0
    skipped = 0
    errors = 0
    total_bytes = 0

    for name, folder in resolved:
        if folder is None or not folder.is_dir():
            if args.only:
                print(f"[ERROR]   {name}: folder not found under {args.input}", file=sys.stderr)
                errors += 1
            else:
                skipped += 1
            continue

        status, msg, size_bytes = build_one(name, folder, args.output, manifest.get(name, {}), args)
        if status == "built":
            print(f"[BUILT]   {name + '.webp':24s} — {msg}")
            built += 1
            total_bytes += size_bytes
        elif status == "dry-run":
            print(f"[DRY-RUN] {name + '.webp':24s} — {msg}")
            built += 1
        elif status == "skipped":
            if args.only:
                print(f"[SKIP]    {name:24s} — {msg}")
            skipped += 1
        else:
            print(f"[ERROR]   {name:24s} — {msg}", file=sys.stderr)
            errors += 1

    print()
    if built > 0 and not args.dry_run:
        print(f"Summary: {built} built ({total_bytes / 1024.0:.1f} KB total), {skipped} skipped, {errors} errors.")
    else:
        print(f"Summary: {built} matched, {skipped} skipped, {errors} errors.")
    if built > 0 and not args.dry_run and (args.width != 200 or args.height != 116):
        print(
            f"Note: WebPDecoderTest.java asserts 200x116; update it to {args.width}x{args.height} "
            "if you keep custom dimensions."
        )
    return 1 if errors else 0


if __name__ == "__main__":
    raise SystemExit(main())
