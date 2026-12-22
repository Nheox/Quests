#!/usr/bin/env python3
"""Makes Quests-background.tiff, what is behind the icons in the disk image's window.

    pip install cairosvg pillow
    python3 packaging/macos/dmg/render.py

It holds background.svg at two sizes, for ordinary and for Retina screens. The
Finder tells them apart by their resolution, 72 and 144 dots an inch.
"""

import io
from pathlib import Path

import cairosvg
from PIL import Image

HERE = Path(__file__).parent
WRITTEN = HERE / "Quests-background.tiff"


def draw(scale: int) -> Image.Image:
    # Drawn at four times the size and averaged down, which keeps the small shapes even.
    picture = Image.open(io.BytesIO(cairosvg.svg2png(url=str(HERE / "background.svg"), scale=4)))
    return picture.convert("RGB").resize((picture.width * scale // 4, picture.height * scale // 4), Image.Resampling.BOX)


small, large = draw(1), draw(2)
large.encoderinfo = {"dpi": (144, 144)}
small.save(WRITTEN, save_all=True, append_images=[large], dpi=(72, 72), compression="tiff_lzw", tiffinfo={317: 2})

with Image.open(WRITTEN) as picture:
    for frame in range(picture.n_frames):
        picture.seek(frame)
        picture.load()
        print(picture.size, [float(dots) for dots in picture.info["dpi"]])
