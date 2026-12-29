#!/usr/bin/env python3
"""Normalize Pixellab source art and compose Virus Defend's runtime PNGs.

Usage: python3 tools/build_assets.py [sprites|ui|board|contact|all]
The board routes are read from art/board-layout.json; src/virusdefend/Level.java mirrors them.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageEnhance

ROOT = Path(__file__).resolve().parents[1]
SOURCE = ROOT / "art" / "pixellab"
ASSETS = ROOT / "assets"
PALETTE_PATH = SOURCE / "palette.hex"
LAYOUT_PATH = ROOT / "art" / "board-layout.json"

SPRITE_SIZES = {
    "cpu": (64, 64),
    "bit_bug": (32, 32),
    "worm": (32, 32),
    "pulse": (32, 32),
    "pulse_base": (32, 32),
    "pulse_head": (32, 32),
    "firewall": (32, 32),
    "emp": (32, 32),
    "socket": (32, 32),
    "pulse_shot": (16, 16),
}

# Numbered Pixellab sources and runtime files: <name>1.png through <name>8.png.
ANIMATION_FRAMES = {
    "bit_bug_walk": 8,
    "worm_walk": 8,
}


def rgb(value: str) -> tuple[int, int, int]:
    value = value.lstrip("#")
    return tuple(int(value[i:i + 2], 16) for i in (0, 2, 4))


def palette() -> list[tuple[int, int, int]]:
    return [rgb(line.strip()) for line in PALETTE_PATH.read_text().splitlines()
            if line.strip() and not line.startswith(("//", ";"))]


# Colour names used by the programmatic UI and board composition.
C = {value: rgb(value) for value in [
    "#0d1b1e", "#102a2a", "#123f32", "#1d5c3f", "#2d7b4f", "#5f3d29",
    "#8f5b2d", "#d59a45", "#ffd77a", "#52616b", "#8fa3a3", "#d8e3d7",
    "#1c6e8c", "#39c6d6", "#a4f4eb", "#7a1f5c", "#e33d8f", "#527a35",
    "#9dcf4a", "#e2f56b",
]}


def palette_image() -> Image.Image:
    colors = palette()
    image = Image.new("P", (len(colors), 1))
    flat = [channel for color in colors for channel in color]
    # Pillow considers all 256 palette slots; repeat a real colour instead of
    # leaving unused slots black, which would introduce an off-palette colour.
    image.putpalette(flat + list(colors[0]) * ((768 - len(flat)) // 3))
    image.putdata(list(range(len(colors))))
    return image


def snap(image: Image.Image, size: tuple[int, int] | None = None,
         alpha_threshold: int | None = None) -> Image.Image:
    """Nearest-neighbour resize, fixed-palette RGB, and optional hard alpha."""
    source = image.convert("RGBA")
    if size is not None and source.size != size:
        source = source.resize(size, Image.Resampling.NEAREST)
    alpha = source.getchannel("A")
    snapped = source.convert("RGB").quantize(
        palette=palette_image(), dither=Image.Dither.NONE).convert("RGBA")
    if alpha_threshold is not None:
        hard_alpha = alpha.point(lambda a: 255 if a >= alpha_threshold else 0)
        snapped.putalpha(hard_alpha)
    return snapped


def normalize_sprites() -> None:
    destination = ASSETS / "sprites"
    destination.mkdir(parents=True, exist_ok=True)
    missing = []
    for name, size in SPRITE_SIZES.items():
        path = SOURCE / f"{name}.png"
        if not path.exists():
            missing.append(name)
            continue
        with Image.open(path) as image:
            result = snap(image, size, alpha_threshold=112)
        result.save(destination / f"{name}.png")
        print(f"sprite {name}: {image.size} -> {size}")
    for name, count in ANIMATION_FRAMES.items():
        for frame in range(1, count + 1):
            filename = f"{name}{frame}.png"
            path = SOURCE / filename
            if not path.exists():
                missing.append(filename)
                continue
            with Image.open(path) as image:
                result = snap(image, (32, 32), alpha_threshold=112)
            result.save(destination / filename)
            print(f"animation {filename}: {image.size} -> (32, 32)")
    if missing:
        raise SystemExit("Missing Pixellab sources: " + ", ".join(missing))


def rectangle(draw: ImageDraw.ImageDraw, box, fill, outline="#0d1b1e", width=1):
    draw.rectangle(box, fill=C[fill] if isinstance(fill, str) else fill,
                   outline=C[outline] if isinstance(outline, str) else outline, width=width)


def button(path: Path, fill: str, edge: str, pressed: bool = False) -> None:
    image = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(image)
    rectangle(draw, (0, 1, 15, 15), "#0d1b1e")
    rectangle(draw, (1, 0 if pressed else 1, 14, 13 if pressed else 14), fill, edge)
    if not pressed:
        draw.line((2, 1, 13, 1), fill=C[edge])
        draw.line((1, 2, 1, 12), fill=C[edge])
        draw.line((2, 14, 14, 14), fill=C["#0d1b1e"])
    else:
        draw.line((2, 2, 13, 2), fill=C["#0d1b1e"])
        draw.line((2, 2, 2, 12), fill=C["#0d1b1e"])
    image.save(path)


def build_ui() -> None:
    destination = ASSETS / "ui"
    destination.mkdir(parents=True, exist_ok=True)
    button(destination / "button.png", "#123f32", "#8f5b2d")
    button(destination / "button_hover.png", "#1d5c3f", "#ffd77a")
    button(destination / "button_pressed.png", "#102a2a", "#d59a45", pressed=True)
    button(destination / "button_disabled.png", "#102a2a", "#52616b")
    button(destination / "button_cyan.png", "#1c6e8c", "#39c6d6")
    button(destination / "button_cyan_hover.png", "#39c6d6", "#a4f4eb")

    panel = Image.new("RGBA", (24, 24), (0, 0, 0, 0))
    draw = ImageDraw.Draw(panel)
    rectangle(draw, (0, 0, 23, 23), "#0d1b1e")
    rectangle(draw, (1, 1, 22, 22), "#2d7b4f")
    rectangle(draw, (2, 2, 21, 21), "#102a2a")
    for x, y in [(2, 2), (20, 2), (2, 20), (20, 20)]:
        rectangle(draw, (x, y, x + 1, y + 1), "#d59a45", "#d59a45")
    panel.save(destination / "panel.png")

    card = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    draw = ImageDraw.Draw(card)
    rectangle(draw, (0, 1, 31, 31), "#0d1b1e")
    rectangle(draw, (1, 0, 30, 29), "#123f32", "#8f5b2d")
    draw.line((2, 1, 29, 1), fill=C["#2d7b4f"])
    card.save(destination / "card.png")

    highlight = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    draw = ImageDraw.Draw(highlight)
    cyan = C["#39c6d6"]
    for points in [((2, 10), (2, 2), (10, 2)), ((21, 2), (29, 2), (29, 10)),
                   ((2, 21), (2, 29), (10, 29)), ((21, 29), (29, 29), (29, 21))]:
        draw.line(points, fill=cyan, width=2)
    highlight.save(destination / "socket_highlight.png")

    range_ring = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    draw = ImageDraw.Draw(range_ring)
    draw.ellipse((4, 4, 251, 251), outline=C["#39c6d6"] + (255,), width=4)
    draw.ellipse((10, 10, 245, 245), outline=C["#1c6e8c"] + (255,), width=2)
    range_ring.save(destination / "range.png")

    shield = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(shield)
    draw.polygon([(8, 1), (14, 4), (13, 10), (8, 15), (3, 10), (2, 4)], fill=C["#0d1b1e"])
    draw.polygon([(8, 3), (12, 5), (11, 9), (8, 12), (5, 9), (4, 5)], fill=C["#39c6d6"])
    draw.line((8, 4, 8, 10), fill=C["#a4f4eb"], width=2)
    shield.save(destination / "shield.png")

    integrity = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(integrity)
    rectangle(draw, (3, 3, 12, 12), "#52616b", "#0d1b1e", 2)
    rectangle(draw, (5, 5, 10, 10), "#d59a45", "#ffd77a")
    for p in (4, 8, 12):
        draw.line((p, 0, p, 2), fill=C["#8fa3a3"], width=1)
        draw.line((p, 13, p, 15), fill=C["#8fa3a3"], width=1)
        draw.line((0, p, 2, p), fill=C["#8fa3a3"], width=1)
        draw.line((13, p, 15, p), fill=C["#8fa3a3"], width=1)
    integrity.save(destination / "integrity.png")

    credit = Image.new("RGBA", (12, 12), (0, 0, 0, 0))
    draw = ImageDraw.Draw(credit)
    draw.ellipse((1, 1, 10, 10), fill=C["#0d1b1e"])
    draw.ellipse((2, 2, 9, 9), fill=C["#d59a45"])
    draw.line((4, 3, 7, 3), fill=C["#ffd77a"], width=1)
    credit.save(destination / "credit.png")

    Image.new("RGBA", (4, 4), C["#d8e3d7"] + (255,)).save(destination / "white.png")
    print("UI tiles written")


def load_layout() -> dict:
    return json.loads(LAYOUT_PATH.read_text())


def draw_route(draw: ImageDraw.ImageDraw, points: list[list[int]]) -> None:
    xy = [tuple(point) for point in points]
    for width, color in [(12, "#0d1b1e"), (8, "#8f5b2d"), (4, "#d59a45"), (2, "#ffd77a")]:
        draw.line(xy, fill=C[color], width=width, joint="curve")
        radius = width // 2
        for x, y in xy[1:-1]:
            draw.ellipse((x - radius, y - radius, x + radius, y + radius), fill=C[color])


def compose_board() -> None:
    layout = load_layout()
    width, height = layout["width"], layout["height"]
    with Image.open(SOURCE / "board.png") as source:
        base = source.convert("RGB").resize((width, height), Image.Resampling.NEAREST)
    base = ImageEnhance.Brightness(base).enhance(0.52)
    base = Image.blend(base, Image.new("RGB", base.size, C["#102a2a"]), 0.22)
    base = snap(base).convert("RGB")
    draw = ImageDraw.Draw(base)

    # Quiet decorative board landmarks, kept away from the actual routes.
    for box in [(584, 62, 620, 94), (588, 254, 624, 282), (404, 54, 448, 72)]:
        rectangle(draw, box, "#102a2a", "#52616b", 2)
        x0, y0, x1, y1 = box
        for x in range(x0 + 5, x1 - 2, 7):
            draw.line((x, y0 - 3, x, y0), fill=C["#8fa3a3"])
            draw.line((x, y1, x, y1 + 3), fill=C["#8fa3a3"])

    for points in layout["routes"].values():
        draw_route(draw, points)
        y = points[0][1]
        rectangle(draw, (0, y - 13, 20, y + 13), "#0d1b1e", "#52616b", 2)
        rectangle(draw, (3, y - 9, 18, y + 9), "#8f5b2d", "#d59a45")
        for py in (y - 6, y, y + 6):
            draw.line((5, py, 16, py), fill=C["#ffd77a"], width=2)

    cpu = layout["cpu"]
    cx, cy = cpu["x"], cpu["y"]
    half_w, half_h = cpu["width"] // 2, cpu["height"] // 2
    rectangle(draw, (cx - half_w - 6, cy - half_h - 6, cx + half_w + 6, cy + half_h + 6),
              "#102a2a", "#52616b", 2)
    for x, y, sx, sy in [(cx - half_w - 4, cy - half_h - 4, 1, 1),
                         (cx + half_w + 4, cy - half_h - 4, -1, 1),
                         (cx - half_w - 4, cy + half_h + 4, 1, -1),
                         (cx + half_w + 4, cy + half_h + 4, -1, -1)]:
        draw.line((x, y, x + sx * 10, y), fill=C["#d59a45"], width=2)
        draw.line((x, y, x, y + sy * 10), fill=C["#d59a45"], width=2)

    destination = ASSETS / "backgrounds"
    destination.mkdir(parents=True, exist_ok=True)
    base.save(destination / "title.png")
    rectangle(draw, (0, 0, width - 1, 42), "#0d1b1e", "#0d1b1e")
    rectangle(draw, (0, 300, width - 1, height - 1), "#0d1b1e", "#0d1b1e")
    draw.line((0, 42, width, 42), fill=C["#2d7b4f"], width=2)
    draw.line((0, 300, width, 300), fill=C["#2d7b4f"], width=2)
    base.save(destination / "board.png")
    print("Board backgrounds written")


def contact_sheet() -> None:
    names = [name for name in SPRITE_SIZES if (ASSETS / "sprites" / f"{name}.png").exists()]
    columns = 4
    cell_w, cell_h = 160, 166
    rows = (len(names) + columns - 1) // columns
    sheet = Image.new("RGB", (columns * cell_w, max(1, rows) * cell_h), C["#102a2a"])
    draw = ImageDraw.Draw(sheet)
    for index, name in enumerate(names):
        with Image.open(ASSETS / "sprites" / f"{name}.png") as source:
            image = source.convert("RGBA")
        scale = max(1, min(128 // image.width, 128 // image.height))
        image = image.resize((image.width * scale, image.height * scale), Image.Resampling.NEAREST)
        x = (index % columns) * cell_w + (cell_w - image.width) // 2
        y = (index // columns) * cell_h + 4 + (128 - image.height) // 2
        sheet.paste(image, (x, y), image)
        draw.text(((index % columns) * cell_w + 6, (index // columns) * cell_h + 142),
                  f"{name} {source.size}", fill=C["#d8e3d7"])
    sheet.save(ROOT / "art" / "contact-sheet.png")
    print(f"Contact sheet: {ROOT / 'art' / 'contact-sheet.png'}")


def animation_contact_sheet() -> None:
    """Build visual inspection sheets for walk frames and turret-head rotation."""
    for name, count in ANIMATION_FRAMES.items():
        cell = 136
        sheet = Image.new("RGB", (count * cell, 158), C["#102a2a"])
        draw = ImageDraw.Draw(sheet)
        for frame in range(1, count + 1):
            with Image.open(ASSETS / "sprites" / f"{name}{frame}.png") as source:
                image = source.convert("RGBA").resize((128, 128), Image.Resampling.NEAREST)
            x = (frame - 1) * cell + 4
            sheet.paste(image, (x, 2), image)
            draw.text((x + 4, 136), f"{frame}", fill=C["#d8e3d7"])
        target = ROOT / "art" / f"{name}-contact.png"
        sheet.save(target)
        print(f"Animation contact sheet: {target}")

    angles = [0, 45, 90, 135, 180, 225, 270, 315]
    cell = 136
    sheet = Image.new("RGBA", (len(angles) * cell, 158), C["#102a2a"] + (255,))
    draw = ImageDraw.Draw(sheet)
    with Image.open(ASSETS / "sprites" / "pulse_base.png") as source:
        base = source.convert("RGBA").resize((128, 128), Image.Resampling.NEAREST)
    with Image.open(ASSETS / "sprites" / "pulse_head.png") as source:
        head = source.convert("RGBA").resize((128, 128), Image.Resampling.NEAREST)
    for index, angle in enumerate(angles):
        composite = base.copy()
        # Match DefenseView: head origin (18,16) sits on base origin (16,16).
        rotated = head.rotate(-angle, resample=Image.Resampling.NEAREST, center=(72, 64))
        composite.paste(rotated, (-8, 0), rotated)
        x = index * cell + 4
        sheet.paste(composite, (x, 2), composite)
        draw.text((x + 4, 136), str(angle), fill=C["#d8e3d7"])
    target = ROOT / "art" / "pulse-rotation-contact.png"
    sheet.save(target)
    print(f"Turret rotation contact sheet: {target}")


def main() -> None:
    command = sys.argv[1] if len(sys.argv) > 1 else "all"
    if command in ("sprites", "all"):
        normalize_sprites()
    if command in ("ui", "all"):
        build_ui()
    if command in ("board", "all"):
        compose_board()
    if command in ("contact", "all"):
        contact_sheet()
    if command in ("animation-contact", "all"):
        animation_contact_sheet()
    if command not in ("sprites", "ui", "board", "contact", "animation-contact", "all"):
        raise SystemExit(__doc__)


if __name__ == "__main__":
    main()
