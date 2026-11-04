"""Generate Controller fire offline. Requires Pillow; run with --check to verify assets.

The handmade 16x16 front is never written. The opening is the four-connected
RGB(17,17,17) region containing (7,9); no other dark artwork is included.
"""
import argparse
import json
import math
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
TEXTURES = ROOT / "src/main/resources/assets/katzencraftmetals/textures/block"
FRAMES = 10
FRAME_TIME = 3
PALETTE = [(102, 24, 14), (181, 43, 13), (230, 83, 17), (248, 133, 28), (255, 193, 65)]


def generate():
    base = Image.open(TEXTURES / "foundry_controller_front.png").convert("RGBA")
    if base.size != (16, 16):
        raise ValueError("Expected the authoritative 16x16 front; do not resize it")
    opening, pending = set(), [(7, 9)]
    while pending:
        x, y = pending.pop()
        if (x, y) in opening or not (0 <= x < 16 and 0 <= y < 16):
            continue
        if base.getpixel((x, y)) != (17, 17, 17, 255):
            continue
        opening.add((x, y))
        pending.extend([(x-1, y), (x+1, y), (x, y-1), (x, y+1)])
    if len(opening) != 30:
        raise ValueError("Opening artwork changed; inspect the mask before regenerating")
    sheet = Image.new("RGBA", (16, 16 * FRAMES))
    for frame in range(FRAMES):
        image = base.copy()
        phase = math.tau * frame / FRAMES
        for x, y in sorted(opening):
            # Periodic, coherent tongues; no random noise or endpoint discontinuity.
            height = 3.4 + 1.1 * math.sin(phase + x * 1.7) + 0.4 * math.sin(2 * phase - x)
            depth = 11 - y
            heat = height - depth
            if heat > 0:
                index = min(4, max(0, int(heat + 0.25 * math.sin(phase + x))))
                image.putpixel((x, y), (*PALETTE[index], base.getpixel((x, y))[3]))
        sheet.paste(image, (0, frame * 16))
    return base, opening, sheet


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    base, opening, sheet = generate()
    output = TEXTURES / "foundry_controller_front_on.png"
    metadata = output.with_suffix(".png.mcmeta")
    animation = {"animation": {"frametime": FRAME_TIME, "interpolate": False}}
    if args.check:
        with Image.open(output) as actual:
            assert actual.size == (16, 160)
            assert actual.convert("RGBA").tobytes() == sheet.tobytes()
        assert json.loads(metadata.read_text(encoding="utf-8")) == animation
    else:
        sheet.save(output)
        metadata.write_text(json.dumps(animation, indent=2) + "\n", encoding="utf-8")
    for frame in range(FRAMES):
        for y in range(16):
            for x in range(16):
                if (x, y) not in opening:
                    assert sheet.getpixel((x, frame * 16 + y)) == base.getpixel((x, y))
    print(f"PASS: {FRAMES} frames, 16x160, {FRAME_TIME} ticks/frame; {len(opening)} opening pixels; all exterior pixels unchanged")


if __name__ == "__main__":
    main()
