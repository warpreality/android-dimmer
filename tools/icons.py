#!/usr/bin/env python3
"""Генерирует иконки Dimmer: SVG (для README) и VectorDrawable (для приложения) из одних контуров."""
import math, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app/src/main/res/drawable")
DOCS = os.path.join(ROOT, "docs")


def crescent(cx, cy, r, ox, oy, r2):
    """Полумесяц: круг (cx,cy,r) минус круг (cx+ox, cy+oy, r2)."""
    x2, y2 = cx + ox, cy + oy
    d = math.hypot(ox, oy)
    a = (r * r - r2 * r2 + d * d) / (2 * d)
    h = math.sqrt(r * r - a * a)
    mx, my = cx + a * ox / d, cy + a * oy / d
    p1 = (mx + h * oy / d, my - h * ox / d)
    p2 = (mx - h * oy / d, my + h * ox / d)
    f = lambda v: f"{v:.3f}".rstrip("0").rstrip(".")
    return (f"M{f(p1[0])},{f(p1[1])}"
            f"A{f(r)},{f(r)} 0 1,0 {f(p2[0])},{f(p2[1])}"
            f"A{f(r2)},{f(r2)} 0 0,1 {f(p1[0])},{f(p1[1])}Z")


def sparkle(x, y, s):
    """Четырёхлучевая звёздочка."""
    k = s * 0.28
    return (f"M{x},{y - s}Q{x + k},{y - k} {x + s},{y}Q{x + k},{y + k} {x},{y + s}"
            f"Q{x - k},{y + k} {x - s},{y}Q{x - k},{y - k} {x},{y - s}Z")


def sun(cx, cy, r, rays_r1, rays_r2, w):
    parts = [f"M{cx - r},{cy}a{r},{r} 0 1,0 {2 * r},0a{r},{r} 0 1,0 {-2 * r},0Z"]
    for i in range(8):
        a = i * math.pi / 4
        c, s = math.cos(a), math.sin(a)
        px, py = -s * w / 2, c * w / 2
        x1, y1, x2, y2 = cx + c * rays_r1, cy + s * rays_r1, cx + c * rays_r2, cy + s * rays_r2
        parts.append(f"M{x1 + px:.2f},{y1 + py:.2f}L{x2 + px:.2f},{y2 + py:.2f}"
                     f"L{x2 - px:.2f},{y2 - py:.2f}L{x1 - px:.2f},{y1 - py:.2f}Z")
    return "".join(parts)


# --- контуры ---
MOON_108 = crescent(50, 56, 23, 12, -9, 19)          # лаунчер, viewport 108
STARS_108 = sparkle(72, 34, 6) + sparkle(80, 52, 3.5)
MOON_24 = crescent(11, 12.5, 8.5, 4.5, -3.5, 7)      # плитки/уведомления, viewport 24
STAR_24 = sparkle(18.5, 5, 2.6)
MOON_SMALL_24 = crescent(9, 10.5, 7, 3.8, -2.9, 5.8)
SUN_SMALL_24 = sun(9, 9, 3, 5, 7.5, 1.6)
PLUS_24 = "M18,14h2v3h3v2h-3v3h-2v-3h-3v-2h3z"
MINUS_24 = "M15,17h8v2h-8z"
BG_FROM, BG_TO, MOON_COLOR, STAR_COLOR = "#1E1B4B", "#4338CA", "#FDE68A", "#FEF3C7"


def vector(name, paths, size=24, vp=24, tint=None):
    body = "".join(f'\n    <path android:fillColor="{c}" android:pathData="{d}"/>' for d, c in paths)
    t = f'\n    android:tint="{tint}"' if tint else ""
    xml = (f'<?xml version="1.0" encoding="utf-8"?>\n'
           f'<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
           f'    android:width="{size}dp" android:height="{size}dp"\n'
           f'    android:viewportWidth="{vp}" android:viewportHeight="{vp}"{t}>{body}\n</vector>\n')
    open(os.path.join(RES, name + ".xml"), "w").write(xml)


def main():
    os.makedirs(RES, exist_ok=True)
    os.makedirs(DOCS, exist_ok=True)
    W = "#FFFFFFFF"
    # монохромные иконки (уведомление, плитки) — система сама красит
    vector("ic_moon", [(MOON_24 + STAR_24, W)])
    vector("ic_darker", [(MOON_SMALL_24, W), (PLUS_24, W)])
    vector("ic_brighter", [(SUN_SMALL_24, W), (MINUS_24, W)])
    vector("ic_power", [("M11,2h2v10h-2z M6.4,5.6L7.8,7A7,7 0 1,0 16.2,7L17.6,5.6A9,9 0 1,1 6.4,5.6Z", W)])
    # адаптивная иконка: фон, передний план, монохром (Android 13 themed icons)
    bg = (f'<?xml version="1.0" encoding="utf-8"?>\n'
          f'<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
          f'    xmlns:aapt="http://schemas.android.com/aapt"\n'
          f'    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">\n'
          f'    <path android:pathData="M0,0h108v108h-108z">\n'
          f'        <aapt:attr name="android:fillColor">\n'
          f'            <gradient android:type="linear" android:startX="0" android:startY="108" android:endX="108" android:endY="0">\n'
          f'                <item android:offset="0" android:color="#FF{BG_FROM[1:]}"/>\n'
          f'                <item android:offset="1" android:color="#FF{BG_TO[1:]}"/>\n'
          f'            </gradient>\n'
          f'        </aapt:attr>\n'
          f'    </path>\n</vector>\n')
    open(os.path.join(RES, "ic_launcher_background.xml"), "w").write(bg)
    vector("ic_launcher_foreground", [(MOON_108, "#FF" + MOON_COLOR[1:]), (STARS_108, "#FF" + STAR_COLOR[1:])], 108, 108)
    vector("ic_launcher_monochrome", [(MOON_108 + STARS_108, "#FFFFFFFF")], 108, 108)

    svg = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108" width="512" height="512">'
           f'<defs><linearGradient id="g" x1="0" y1="1" x2="1" y2="0">'
           f'<stop offset="0" stop-color="{BG_FROM}"/><stop offset="1" stop-color="{BG_TO}"/></linearGradient>'
           f'<clipPath id="c"><circle cx="54" cy="54" r="54"/></clipPath></defs>'
           f'<g clip-path="url(#c)"><rect width="108" height="108" fill="url(#g)"/>'
           f'<path d="{MOON_108}" fill="{MOON_COLOR}"/><path d="{STARS_108}" fill="{STAR_COLOR}"/></g></svg>\n')
    open(os.path.join(DOCS, "icon.svg"), "w").write(svg)
    print("icons written")


if __name__ == "__main__":
    main()
