#!/usr/bin/env python3
"""The launcher icon: the ink dot the app listens from, inside a mihrab arch, on the app's dark indigo.

Drawn rather than painted, so it stays crisp at 48 px and needs no design file. Run from android/:
    python3 icon.py
"""
import math
from pathlib import Path
from PIL import Image, ImageDraw

HERE = Path(__file__).resolve().parent
RES = HERE / 'res'
INK = (16, 22, 52)
INK_TOP = (24, 33, 72)
GOLD = (217, 180, 95)

S = 1024


def arch_outline(cx, base_y, spring_y, half, apex_y, steps=160):
    """A two-centred (pointed) arch, as one polyline: left foot, up, arc to the apex, arc down, right foot."""
    h = spring_y - apex_y
    R = (half * half + h * h) / (2 * half)  # (half - R)^2 + h^2 = R^2
    left_cx = cx - half + R
    a0 = math.pi                                      # the springing point (cx - half, spring_y)
    a1 = math.atan2(apex_y - spring_y, cx - left_cx)  # the apex, atan2 gives it below -pi/2
    while a1 <= a0:                                   # go up the arc, never round the bottom
        a1 += 2 * math.pi
    left = [(left_cx + R * math.cos(a0 + (a1 - a0) * i / steps),
             spring_y + R * math.sin(a0 + (a1 - a0) * i / steps)) for i in range(steps + 1)]
    right = [(2 * cx - x, y) for (x, y) in reversed(left)]
    return [(cx - half, base_y)] + left + right[1:] + [(cx + half, base_y)]


def stroke_polygon(pts, width):
    """The polygon that is `width` wide along the polyline, with square ends and a clean corner at the apex."""
    half = width / 2.0
    left_side, right_side = [], []
    n = len(pts)
    for i, (x, y) in enumerate(pts):
        x0, y0 = pts[max(0, i - 1)]
        x1, y1 = pts[min(n - 1, i + 1)]
        dx, dy = x1 - x0, y1 - y0
        ln = math.hypot(dx, dy) or 1.0
        nx, ny = -dy / ln, dx / ln
        left_side.append((x + nx * half, y + ny * half))
        right_side.append((x - nx * half, y - ny * half))
    return left_side + list(reversed(right_side))


def draw_mark(img_size, scale):
    """The mark on a transparent canvas, taking `scale` of its width."""
    img = Image.new('RGBA', (img_size, img_size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    cx = img_size / 2.0
    unit = img_size * scale
    half = unit * 0.30
    apex_y = img_size / 2 - unit * 0.34
    spring_y = img_size / 2 - unit * 0.02
    base_y = img_size / 2 + unit * 0.30
    width = unit * 0.075
    pts = arch_outline(cx, base_y, spring_y, half, apex_y)
    d.polygon(stroke_polygon(pts, width), fill=GOLD)
    # the ink dot, sitting on the arch's floor
    r = unit * 0.125
    cy = base_y - r * 0.85
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=GOLD)
    return img


def rounded_square(size, radius_ratio=0.22):
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    grad = Image.new('RGB', (1, size))
    for y in range(size):
        t = y / max(1, size - 1)
        grad.putpixel((0, y), tuple(int(INK_TOP[i] + (INK[i] - INK_TOP[i]) * t) for i in range(3)))
    grad = grad.resize((size, size))
    mask = Image.new('L', (size, size), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, size - 1, size - 1], radius=int(size * radius_ratio), fill=255)
    img.paste(grad, (0, 0), mask)
    img.alpha_composite(draw_mark(size, 0.80))
    return img


def main():
    master = rounded_square(S)
    master.save(HERE / 'icon-1024.png')
    for density, px in [('mdpi', 48), ('hdpi', 72), ('xhdpi', 96), ('xxhdpi', 144), ('xxxhdpi', 192)]:
        out = RES / f'mipmap-{density}'
        out.mkdir(parents=True, exist_ok=True)
        icon = master.resize((px, px), Image.LANCZOS)
        icon.save(out / 'ic_launcher.png')
        icon.save(out / 'ic_launcher_round.png')
        fg_px = int(px * 108 / 48)  # the adaptive foreground canvas
        draw_mark(fg_px, 0.60).save(out / 'ic_launcher_foreground.png')
    print('icons written')


if __name__ == '__main__':
    main()
