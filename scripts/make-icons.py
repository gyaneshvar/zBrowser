#!/usr/bin/env python3
"""Generates the launcher icon foreground and TV banner PNGs.

Usage: python3 -I scripts/make-icons.py <path-to-Inter-ExtraBold.otf>
Inter is OFL-licensed (https://github.com/rsms/inter); the font file is not committed.
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFont

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "app", "src", "main", "res")
BLUE = (0x1F, 0x5E, 0xFF)
BLUE_DARK = (0x17, 0x47, 0xC4)
WHITE = (255, 255, 255)
SS = 4

font_path = sys.argv[1]


def font(px):
    return ImageFont.truetype(font_path, int(px))


def ink_box(draw, text, f):
    return draw.textbbox((0, 0), text, font=f)


def draw_centered(draw, text, f, cx, cy, fill):
    l, t, r, b = ink_box(draw, text, f)
    draw.text((cx - (l + r) / 2, cy - (t + b) / 2), text, font=f, fill=fill)


def icon_foreground(size):
    s = size * SS
    u = s / 108
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    draw_centered(d, "z", font(46 * u * 1.35), 54 * u, 41 * u, WHITE)
    draw_centered(d, "Browser", font(11.5 * u * 1.35), 54 * u, 70 * u, WHITE)
    return img.resize((size, size), Image.LANCZOS)


def banner(w, h):
    s = SS
    W, H = w * s, h * s
    u = W / 320
    img = Image.new("RGB", (W, H))
    px = img.load()
    for y in range(H):
        for x in range(W):
            t = (x / W + y / H) / 2
            px[x, y] = tuple(round(BLUE[i] + (BLUE_DARK[i] - BLUE[i]) * t) for i in range(3))
    d = ImageDraw.Draw(img)

    tile = 88 * u
    gap = 16 * u
    f = font(26 * u * 1.35)
    word = "zBrowser"
    l, t, r, b = ink_box(d, word, f)
    text_w = r - l
    total = tile + gap + text_w
    x0 = (W - total) / 2
    cy = H / 2
    d.rounded_rectangle((x0, cy - tile / 2, x0 + tile, cy + tile / 2), radius=20 * u, fill=WHITE)
    draw_centered(d, "z", font(58 * u * 1.35), x0 + tile / 2, cy - tile * 0.02, BLUE)
    tx = x0 + tile + gap
    d.text((tx - l, cy - (t + b) / 2), word, font=f, fill=WHITE)
    return img.resize((w, h), Image.LANCZOS)


for density, size in {"mdpi": 108, "hdpi": 162, "xhdpi": 216, "xxhdpi": 324, "xxxhdpi": 432}.items():
    path = os.path.join(RES, f"mipmap-{density}")
    os.makedirs(path, exist_ok=True)
    icon_foreground(size).save(os.path.join(path, "ic_launcher_foreground.png"))

for density, (w, h) in {"xhdpi": (640, 360), "xxhdpi": (960, 540)}.items():
    path = os.path.join(RES, f"drawable-{density}")
    os.makedirs(path, exist_ok=True)
    banner(w, h).save(os.path.join(path, "tv_banner.png"))
