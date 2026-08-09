"""Generate AI DARE app icons.

#060607 background, bold #FF5A00 lightning bolt, centered, with 20% padding
on every edge so the bolt survives maskable cropping on Android.

    python tools/make_icons.py
"""

from pathlib import Path

from PIL import Image, ImageDraw

BG = (6, 6, 7, 255)          # #060607
BOLT = (255, 90, 0, 255)     # #FF5A00

PADDING = 0.20               # safe padding per edge -> art lives in central 60%
SUPERSAMPLE = 4              # draw big, downscale for clean antialiased edges

OUT_DIR = Path(__file__).resolve().parent.parent
SIZES = (192, 512)

# Lightning bolt, normalized to a 0..1 box (y grows downward).
BOLT_SHAPE = [
    (0.60, 0.00),   # top point
    (0.15, 0.58),   # down-left to the notch
    (0.42, 0.58),
    (0.30, 1.00),   # bottom point
    (0.85, 0.42),   # up-right to the upper notch
    (0.55, 0.42),
]


def bolt_points(size: int):
    """Map the normalized shape into the padded, centered, aspect-correct box."""
    box = size * (1 - 2 * PADDING)

    # keep the bolt's proportions: it is taller than it is wide
    shape_w = max(x for x, _ in BOLT_SHAPE) - min(x for x, _ in BOLT_SHAPE)
    shape_h = max(y for _, y in BOLT_SHAPE) - min(y for _, y in BOLT_SHAPE)
    scale = box / max(shape_w, shape_h)

    draw_w, draw_h = shape_w * scale, shape_h * scale
    off_x = (size - draw_w) / 2
    off_y = (size - draw_h) / 2

    min_x = min(x for x, _ in BOLT_SHAPE)
    min_y = min(y for _, y in BOLT_SHAPE)

    return [
        (off_x + (x - min_x) * scale, off_y + (y - min_y) * scale)
        for x, y in BOLT_SHAPE
    ]


def make_icon(size: int) -> Image.Image:
    big = size * SUPERSAMPLE
    img = Image.new("RGBA", (big, big), BG)
    ImageDraw.Draw(img).polygon(bolt_points(big), fill=BOLT)
    return img.resize((size, size), Image.LANCZOS)


def main() -> None:
    for size in SIZES:
        path = OUT_DIR / f"icon-{size}.png"
        make_icon(size).save(path, "PNG", optimize=True)
        print(f"wrote {path.name}  {size}x{size}  {path.stat().st_size:,} bytes")


if __name__ == "__main__":
    main()
