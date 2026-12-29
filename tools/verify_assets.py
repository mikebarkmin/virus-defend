#!/usr/bin/env python3
"""Fail if runtime art, animation, sound, palette, or board geometry is inconsistent."""
from __future__ import annotations

import math

from PIL import Image

from build_assets import ANIMATION_FRAMES, ASSETS, SPRITE_SIZES, load_layout, palette

SOUNDS = {"click", "error", "build", "upgrade", "repair", "shot", "emp", "kill",
          "leak", "wave", "win", "lose"}


def segment_distance(point, start, end) -> float:
    dx, dy = end[0] - start[0], end[1] - start[1]
    length2 = dx * dx + dy * dy
    if length2 == 0:
        return math.dist(point, start)
    t = max(0.0, min(1.0, ((point[0] - start[0]) * dx + (point[1] - start[1]) * dy) / length2))
    return math.dist(point, (start[0] + t * dx, start[1] + t * dy))


def validate_image(path, expected_size, label, errors, colors):
    """Validate one runtime PNG and return its bytes for animation comparison."""
    if not path.exists():
        errors.append(f"missing sprite: {label}")
        return None
    with Image.open(path) as source:
        image = source.convert("RGBA")
        if image.size != expected_size:
            errors.append(f"{label}: size {image.size}, expected {expected_size}")
        alphas = {value for count, value in image.getchannel("A").getcolors()}
        if not alphas <= {0, 255}:
            errors.append(f"{label}: non-hard alpha values {sorted(alphas)}")
        used = {pixel[:3] for pixel in image.getdata() if pixel[3] == 255}
        if not used <= colors:
            errors.append(f"{label}: off-palette visible colours {sorted(used - colors)}")
        return image.tobytes()


def main() -> None:
    errors: list[str] = []
    colors = set(palette())
    for name, expected_size in SPRITE_SIZES.items():
        validate_image(ASSETS / "sprites" / f"{name}.png", expected_size, name, errors, colors)

    frame_total = 0
    for name, count in ANIMATION_FRAMES.items():
        first = None
        previous = None
        changed = False
        for frame in range(1, count + 1):
            frame_total += 1
            label = f"{name}{frame}"
            current = validate_image(ASSETS / "sprites" / f"{label}.png", (32, 32),
                                     label, errors, colors)
            if current is None:
                continue
            if previous is not None:
                if current == previous:
                    errors.append(f"{label}: identical to the previous animation frame")
                else:
                    changed = True
            if first is None:
                first = current
            previous = current
        if not changed:
            errors.append(f"{name}: all animation frames are identical")
        if first is not None and previous == first:
            errors.append(f"{name}: first and last frames duplicate the loop pause")

    head_path = ASSETS / "sprites" / "pulse_head.png"
    if head_path.exists():
        with Image.open(head_path) as source:
            bbox = source.convert("RGBA").getchannel("A").getbbox()
        if bbox and (bbox[0] == 0 or bbox[1] == 0 or bbox[2] == 32 or bbox[3] == 32
                     or bbox[2] - bbox[0] > 24 or bbox[3] - bbox[1] > 24):
            errors.append(f"pulse_head: expected a small head with transparent padding, got {bbox}")

    for name in ("board", "title"):
        path = ASSETS / "backgrounds" / f"{name}.png"
        with Image.open(path) as image:
            if image.size != (640, 360):
                errors.append(f"{name} background: wrong size {image.size}")

    layout = load_layout()
    routes = list(layout["routes"].values())
    sockets = [tuple(point) for point in layout["sockets"]]
    if len(sockets) != len(set(sockets)):
        errors.append("duplicate socket coordinates")
    for index, socket in enumerate(sockets):
        distance = min(segment_distance(socket, start, end)
                       for route in routes for start, end in zip(route, route[1:]))
        if distance < 22.0:
            errors.append(f"socket {index} at {socket} overlaps a trace: distance {distance:.2f}")
    cpu = layout["cpu"]
    left = cpu["x"] - cpu["width"] // 2
    for name, route in layout["routes"].items():
        end = route[-1]
        if end[0] >= left or not (cpu["y"] - cpu["height"] // 2 <= end[1] <= cpu["y"] + cpu["height"] // 2):
            errors.append(f"{name} route does not terminate at the CPU's left edge: {end}")

    for name in sorted(SOUNDS):
        path = ASSETS / "sfx" / f"{name}.ogg"
        if not path.exists() or path.stat().st_size < 100:
            errors.append(f"missing/empty sound: {name}")

    if errors:
        raise SystemExit("Asset verification failed:\n - " + "\n - ".join(errors))
    print(f"OK: {len(SPRITE_SIZES)} sprites, {frame_total} animation frames, "
          f"2 backgrounds, {len(SOUNDS)} sounds")
    print(f"OK: {len(sockets)} unique sockets, all at least 22 px from trace centerlines")
    print(f"OK: all sprite colours belong to the {len(colors)}-colour palette; alpha is hard 0/255")
    print("OK: both virus walk cycles contain changing frames")


if __name__ == "__main__":
    main()
