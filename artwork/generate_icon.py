#!/usr/bin/env python3
"""Generate the UserPicker scheme-5 (glass dual-user) icon.

Outputs:
  artwork/ic_launcher.svg       - vector master
  res/mipmap-*/ic_launcher.png  - launcher assets for Android densities
"""
import math
import os
import cairo
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
W = 1024
PI = math.pi


def hexrgba(c):
    if isinstance(c, tuple):
        return c
    c = c.lstrip('#')
    if len(c) == 6:
        return (int(c[0:2], 16) / 255, int(c[2:4], 16) / 255, int(c[4:6], 16) / 255, 1)
    return (int(c[0:2], 16) / 255, int(c[2:4], 16) / 255,
            int(c[4:6], 16) / 255, int(c[6:8], 16) / 255)


def src(ctx, c):
    ctx.set_source_rgba(*hexrgba(c))


def lin(ctx, x0, y0, x1, y1, stops):
    g = cairo.LinearGradient(x0, y0, x1, y1)
    for p, c in stops:
        g.add_color_stop_rgba(p, *hexrgba(c))
    ctx.set_source(g)


def rad(ctx, cx, cy, r0, r1, stops):
    g = cairo.RadialGradient(cx, cy, r0, cx, cy, r1)
    for p, c in stops:
        g.add_color_stop_rgba(p, *hexrgba(c))
    ctx.set_source(g)


def rr(ctx, x, y, w, h, r):
    r = min(r, w / 2, h / 2)
    ctx.new_sub_path()
    ctx.arc(x + w - r, y + r, r, -PI / 2, 0)
    ctx.arc(x + w - r, y + h - r, r, 0, PI / 2)
    ctx.arc(x + r, y + h - r, r, PI / 2, PI)
    ctx.arc(x + r, y + r, r, PI, 3 * PI / 2)
    ctx.close_path()


def soft_glow(ctx, cx, cy, r, color, alpha=0.55):
    rgb = hexrgba(color)
    g = cairo.RadialGradient(cx, cy, 0, cx, cy, r)
    g.add_color_stop_rgba(0, rgb[0], rgb[1], rgb[2], alpha)
    g.add_color_stop_rgba(0.55, rgb[0], rgb[1], rgb[2], alpha * 0.35)
    g.add_color_stop_rgba(1, rgb[0], rgb[1], rgb[2], 0)
    ctx.set_source(g)
    ctx.arc(cx, cy, r, 0, 2 * PI)
    ctx.fill()


def circle_shadow(ctx, cx, cy, r, dy, alpha=0.35, spread=56):
    """Soft vector shadow using a radial alpha falloff (SVG/Cairo compatible)."""
    total = r + spread
    inner = r / total
    g = cairo.RadialGradient(cx, cy + dy, 0, cx, cy + dy, total)
    g.add_color_stop_rgba(0, 0, 0, 0, alpha)
    g.add_color_stop_rgba(inner, 0, 0, 0, alpha)
    g.add_color_stop_rgba(inner + (1 - inner) * 0.35, 0, 0, 0, alpha * 0.52)
    g.add_color_stop_rgba(inner + (1 - inner) * 0.65, 0, 0, 0, alpha * 0.18)
    g.add_color_stop_rgba(1, 0, 0, 0, 0)
    ctx.set_source(g)
    ctx.arc(cx, cy + dy, total, 0, 2 * PI)
    ctx.fill()


def user_glyph(ctx, cx, cy, s, color):
    src(ctx, color)
    ctx.arc(cx, cy - 0.15 * s, 0.185 * s, 0, 2 * PI)
    ctx.fill()
    ctx.save()
    ctx.translate(cx, cy + 0.30 * s)
    ctx.scale(1.0, 0.72)
    ctx.arc(0, 0, 0.33 * s, PI, 2 * PI)
    ctx.restore()
    ctx.close_path()
    ctx.fill()


def check(ctx, cx, cy, size, color, width=None, bg=None):
    if bg is not None:
        src(ctx, bg)
        ctx.arc(cx, cy, size * 0.72, 0, 2 * PI)
        ctx.fill()
    src(ctx, color)
    ctx.set_line_width(width or size * 0.17)
    ctx.set_line_cap(cairo.LINE_CAP_ROUND)
    ctx.set_line_join(cairo.LINE_JOIN_ROUND)
    ctx.move_to(cx - size * 0.34, cy + size * 0.02)
    ctx.line_to(cx - size * 0.08, cy + size * 0.28)
    ctx.line_to(cx + size * 0.38, cy - size * 0.24)
    ctx.stroke()


def draw_icon(ctx):
    # Rounded-square full bleed background
    ctx.save()
    rr(ctx, 0, 0, W, W, 226)
    ctx.clip()
    lin(ctx, 0, 0, W, W, [(0, '#22D3EE'), (0.45, '#0EA5E9'), (1, '#1D4ED8')])
    ctx.paint()
    soft_glow(ctx, 760, 230, 500, '#A5F3FC', 0.55)
    soft_glow(ctx, 190, 860, 470, '#1E3A8A', 0.45)
    g = cairo.LinearGradient(0, 0, 0, 520)
    g.add_color_stop_rgba(0, 1, 1, 1, 0.16)
    g.add_color_stop_rgba(1, 1, 1, 1, 0)
    ctx.set_source(g)
    ctx.rectangle(0, 0, W, 520)
    ctx.fill()
    ctx.restore()

    # Translucent bubbles
    for cx, cy, r, a in [(210, 230, 95, 0.10), (850, 760, 130, 0.09),
                         (770, 240, 55, 0.14), (190, 700, 45, 0.10)]:
        src(ctx, (1, 1, 1, a))
        ctx.arc(cx, cy, r, 0, 2 * PI)
        ctx.fill()
        src(ctx, (1, 1, 1, min(0.35, a + 0.18)))
        ctx.set_line_width(6)
        ctx.arc(cx, cy, r, 0, 2 * PI)
        ctx.stroke()

    # Back glass user disc
    circle_shadow(ctx, 385, 475, 255, 24, alpha=0.36)
    src(ctx, (1, 1, 1, 0.30))
    ctx.arc(385, 475, 255, 0, 2 * PI)
    ctx.fill()
    src(ctx, (1, 1, 1, 0.55))
    ctx.set_line_width(10)
    ctx.arc(385, 475, 255, 0, 2 * PI)
    ctx.stroke()
    user_glyph(ctx, 385, 492, 290, (1, 1, 1, 0.88))

    # Front white glass disc
    circle_shadow(ctx, 640, 600, 238, 28, alpha=0.42)
    lin(ctx, 400, 360, 880, 840, [(0, '#FFFFFF'), (0.6, '#F0F9FF'), (1, '#BAE6FD')])
    ctx.arc(640, 600, 238, 0, 2 * PI)
    ctx.fill()
    src(ctx, '#FFFFFF')
    ctx.set_line_width(8)
    ctx.arc(640, 600, 224, 0, 2 * PI)
    ctx.stroke()
    user_glyph(ctx, 640, 616, 272, '#1D4ED8')

    # Amber check badge
    check(ctx, 795, 398, 106, '#78350F', bg='#FBBF24')


def main():
    # SVG master
    svg_path = os.path.join(ROOT, 'artwork', 'ic_launcher.svg')
    svg = cairo.SVGSurface(svg_path, W, W)
    svg_ctx = cairo.Context(svg)
    draw_icon(svg_ctx)
    svg.finish()

    # Render a high-resolution master with Cairo, then downsample to densities
    master = cairo.ImageSurface(cairo.FORMAT_ARGB32, W, W)
    draw_icon(cairo.Context(master))
    master_png = os.path.join(ROOT, 'artwork', 'ic_launcher.png')
    master.write_to_png(master_png)

    densities = {
        'mdpi': 48,
        'hdpi': 72,
        'xhdpi': 96,
        'xxhdpi': 144,
        'xxxhdpi': 192,
    }
    im = Image.open(master_png).convert('RGBA')
    for name, size in densities.items():
        out_dir = os.path.join(ROOT, 'res', 'mipmap-' + name)
        os.makedirs(out_dir, exist_ok=True)
        im.resize((size, size), Image.LANCZOS).save(
            os.path.join(out_dir, 'ic_launcher.png'), optimize=True)
    print('generated:', svg_path)
    print('generated:', master_png)
    print('densities:', ', '.join(f'{k}={v}' for k, v in densities.items()))


if __name__ == '__main__':
    main()
