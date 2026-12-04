"""Draws the launcher icon (a foamy beer mug on an amber circle) at every density.

Run: python3 tools/make_icons.py   (needs Pillow). Writes res/mipmap-*/ic_launcher.png.
"""
import os
from PIL import Image, ImageDraw, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "res")
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def draw(n=1024):
    img = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    s = n / 100.0

    # background disc with a soft rim
    d.ellipse([2 * s, 2 * s, 98 * s, 98 * s], fill=(35, 20, 10, 255))
    d.ellipse([5 * s, 5 * s, 95 * s, 95 * s], fill=(255, 179, 0, 255))
    d.ellipse([9 * s, 9 * s, 91 * s, 91 * s], fill=(255, 202, 60, 255))

    # mug handle
    d.rounded_rectangle([58 * s, 38 * s, 80 * s, 72 * s], radius=10 * s, outline=(240, 240, 235, 255), width=int(6 * s))
    # mug body (glass) and beer
    d.rounded_rectangle([24 * s, 30 * s, 64 * s, 82 * s], radius=6 * s, fill=(250, 250, 245, 255))
    d.rounded_rectangle([28 * s, 38 * s, 60 * s, 78 * s], radius=4 * s, fill=(230, 140, 10, 255))
    # vertical shine
    d.rounded_rectangle([32 * s, 42 * s, 36 * s, 74 * s], radius=2 * s, fill=(255, 200, 90, 255))
    # bubbles
    for (x, y, r) in [(46, 66, 2), (52, 56, 1.6), (44, 50, 1.3), (54, 70, 1.4)]:
        d.ellipse([(x - r) * s, (y - r) * s, (x + r) * s, (y + r) * s], fill=(255, 215, 120, 255))
    # foam head
    for (x, y, r) in [(28, 32, 8), (38, 28, 9), (49, 29, 9), (59, 33, 7), (33, 37, 6), (54, 37, 6)]:
        d.ellipse([(x - r) * s, (y - r) * s, (x + r) * s, (y + r) * s], fill=(255, 253, 240, 255))
    # drip
    d.rounded_rectangle([25 * s, 34 * s, 29 * s, 46 * s], radius=2 * s, fill=(255, 253, 240, 255))
    return img


def main():
    big = draw()
    for name, px in SIZES.items():
        out = os.path.join(RES, "mipmap-" + name)
        os.makedirs(out, exist_ok=True)
        big.resize((px, px), Image.LANCZOS).save(os.path.join(out, "ic_launcher.png"))
    print("icons written")


if __name__ == "__main__":
    main()
