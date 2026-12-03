#!/usr/bin/env python3
"""Turn one of the hero screenshots into an empty device frame.

The security section draws a card in HTML and puts it inside a phone. The phone
has to be this same mockup, or the page would carry two different devices; and
the card has to stay HTML, or it would stop being translated into the thirteen
languages the rest of the page is in. So the frame is lifted off a screenshot
with its screen punched out, and the card is laid in behind it:

    python3 make-device-frame.py

Reads SOURCE, writes device-frame.png beside it, then optimise.py turns that
into the .webp the page serves like any other screenshot here.

What is kept and what is dropped:

  * the metal edge and the black bezel, which are the frame itself
  * the front camera, which sits on the screen rather than beside it and would
    leave a hole in the glass if it went with the rest
  * everything else inside the glass goes transparent, the status bar and the
    navigation bar included: both are drawn in the accent colour of whichever
    set the shot came from, and the page lets a visitor change that colour.

The glass is cleared by its own geometry: the screen rectangle of Android
Studio's Pixel 10 Pro XL layout, the one the screenshots were framed with, and
the corner of the opening its frame art leaves in the bezel. Read off the pixels
instead, a dark icon touching the edge of the screen passed for more bezel and
was left behind as a black mark on the glass.

Requires Pillow (pip install pillow).
"""

import os
import sys

try:
    from PIL import Image
except ImportError:
    sys.exit("Pillow is missing: pip install pillow")

SOURCE = "green-2.png"
OUTPUT = "device-frame.png"

# The glass in the source image: where the screen sits and its size, from the
# device art's layout file, and the radius of the opening in the art's bezel
# (back.webp). The layout's own corner radius, 108, is where the screenshot is
# clipped, under the bezel: cleared to that, the black of the bezel's corners
# went with it.
SCREEN = (60, 55, 1344, 2992)
RADIUS = 156

# The camera, measured off the source rather than assumed: a disc centred on the
# screen's own midline. Restored whole to FEATHER_FROM, then faded out, so its
# antialiased rim doesn't come back as a hard circle.
CAMERA_CENTRE = (731.5, 155.5)
FEATHER_FROM = 45.0
FEATHER_TO = 49.0


def on_glass(x, y):
    """Whether the pixel centre (x, y) lies on the rounded screen."""
    sx, sy, sw, sh = SCREEN
    px, py = x + 0.5 - sx, y + 0.5 - sy
    if not (0 <= px < sw and 0 <= py < sh):
        return False
    cx = min(max(px, RADIUS), sw - RADIUS)
    cy = min(max(py, RADIUS), sh - RADIUS)
    return (px - cx) ** 2 + (py - cy) ** 2 <= RADIUS ** 2


def main():
    here = os.path.dirname(os.path.abspath(__file__))
    image = Image.open(os.path.join(here, SOURCE)).convert("RGBA")
    original = image.copy()
    pixels = image.load()
    source = original.load()

    sx, sy, sw, sh = SCREEN
    cleared = 0
    for y in range(sy, sy + sh):
        for x in range(sx, sx + sw):
            if on_glass(x, y):
                pixels[x, y] = (0, 0, 0, 0)
                cleared += 1

    cx, cy = CAMERA_CENTRE
    for y in range(int(cy - FEATHER_TO) - 1, int(cy + FEATHER_TO) + 2):
        for x in range(int(cx - FEATHER_TO) - 1, int(cx + FEATHER_TO) + 2):
            distance = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if distance > FEATHER_TO:
                continue
            r, g, b, a = source[x, y]
            if distance > FEATHER_FROM:
                fade = (FEATHER_TO - distance) / (FEATHER_TO - FEATHER_FROM)
                a = round(a * fade)
            pixels[x, y] = (r, g, b, a)

    out = os.path.join(here, OUTPUT)
    image.save(out)
    print(f"{SOURCE} -> {OUTPUT}: {cleared} pixels d'ecran effaces, appareil photo conserve")
    print("Run optimise.py next to produce the .webp the page serves.")


if __name__ == "__main__":
    main()
