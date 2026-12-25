#!/usr/bin/env python3
"""Generate Tiaoy's monogram launcher icons from the bundled Bodoni typeface."""
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "app/src/main/res"
FONT = RES / "font/bodoni_medium.ttf"
S = 2048
INK = (15, 15, 13)
LIME_TOP = (250, 249, 244)
LIME_BOTTOM = (234, 232, 222)


def background():
    gradient = Image.new("RGB", (1, S))
    for y in range(S):
        t = (y / (S - 1)) ** 1.05
        gradient.putpixel((0, y), tuple(
            int(a + (b - a) * t) for a, b in zip(LIME_TOP, LIME_BOTTOM)
        ))
    return gradient.resize((S, S))


def draw_monogram(image, color):
    draw = ImageDraw.Draw(image)
    font = ImageFont.truetype(str(FONT), 1050)
    tracking = -60
    text = "Ti"
    pieces = []
    total = 0
    for char in text:
        box = draw.textbbox((0, 0), char, font=font)
        width = box[2] - box[0]
        pieces.append((char, box, width))
        total += width + tracking
    total -= tracking
    x = (S - total) / 2
    y = S * 0.5 + 10
    for char, box, width in pieces:
        draw.text((x - box[0], y), char, font=font, fill=color, anchor="lm")
        x += width + tracking


def save(image, path, size):
    path.parent.mkdir(parents=True, exist_ok=True)
    image.resize((size, size), Image.LANCZOS).save(path, optimize=True)


full = background()
draw_monogram(full, INK)

transparent = Image.new("RGBA", (S, S), (0, 0, 0, 0))
draw_monogram(transparent, (*INK, 255))

mono = Image.new("RGBA", (S, S), (0, 0, 0, 0))
draw_monogram(mono, (255, 255, 255, 255))

# Legacy launcher icons.
for density, size in {
    "mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192,
}.items():
    folder = RES / f"mipmap-{density}"
    save(full, folder / "ic_launcher.png", size)
    save(full, folder / "ic_launcher_round.png", size)
    # Adaptive foreground: 108dp canvas; the monogram stays inside the 66dp safe zone.
    save(transparent, folder / "ic_launcher_foreground.png", round(size * 108 / 48))
    save(mono, folder / "ic_launcher_monochrome.png", round(size * 108 / 48))

# A 1024 preview for the README / design archive.
ROOT.joinpath("dist").mkdir(exist_ok=True)
full.resize((1024, 1024), Image.LANCZOS).save(ROOT / "dist/icon-preview.png", optimize=True)

adaptive = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
    <monochrome android:drawable="@mipmap/ic_launcher_monochrome" />
</adaptive-icon>
"""
for name in ("ic_launcher.xml", "ic_launcher_round.xml"):
    (RES / "mipmap-anydpi-v26" / name).write_text(adaptive, encoding="utf-8")

print("icons generated")
