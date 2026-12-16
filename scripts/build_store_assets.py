#!/usr/bin/env python3
"""Build MotoRush store assets: 3 gameplay screenshots with authentic HUD + FA/EN icons."""
from PIL import Image, ImageDraw, ImageFont, ImageFilter
import arabic_reshaper
from bidi.algorithm import get_display

import os
REPO = os.environ.get("MOTORUSH_REPO", os.path.abspath(os.path.join(os.path.dirname(__file__), "..")))
STORE = os.path.join(REPO, "build/store-scenes")
OUT = os.environ.get("MOTORUSH_ASSETS_OUT", os.path.join(REPO, "store-assets"))
import os
os.makedirs(OUT, exist_ok=True)

# ---- palette (from ui/theme/Color.kt) ----
MIDNIGHT = (9, 20, 48)          # 0xFF091430
CYAN = (0, 229, 255)            # CyberCyan
ORANGE = (255, 107, 26)         # TurboOrange
GOLD = (255, 209, 59)           # TrophyGold
WHITE = (248, 250, 252)         # TextPrimary
BORDER = (51, 65, 85)           # CardBorder

CHAKRA = f"{REPO}/app/src/main/res/font/chakra_petch.ttf"
VAZIR_BLACK = f"/home/z/my-project/repo-motorush/scripts/fonts_vazirmatn_black.ttf"

def font(path, size):
    return ImageFont.truetype(path, size)

def pill(draw, x, y, text_lines, pad_x=14, pad_y=8, align_right=False, W=None):
    """Draw a rounded HUD pill; returns its width. text_lines = [(txt, fnt, color)]"""
    widths = [draw.textlength(t, font=f) for t, f, _ in text_lines]
    inner_w = max(widths)
    h = sum(f.getbbox("Ag")[3] for _, f, _ in text_lines) + pad_y * 2 + 6 * (len(text_lines) - 1)
    w = inner_w + pad_x * 2
    if align_right:
        x = W - x - w
    draw.rounded_rectangle([x, y, x + w, y + h], radius=14,
                           fill=MIDNIGHT + (185,), outline=BORDER + (180,), width=2)
    cy = y + pad_y
    for (t, f, c), tw in zip(text_lines, widths):
        draw.text((x + pad_x, cy), t, font=f, fill=c)
        cy += f.getbbox("Ag")[3] + 6
    return w, h

def coin_icon(draw, x, y, r=13):
    draw.ellipse([x - r, y - r, x + r, y + r], fill=GOLD, outline=(217, 155, 0), width=3)
    draw.ellipse([x - r + 4, y - r + 4, x + r - 4, y + r - 4], outline=(217, 155, 0), width=2)

def speedometer(img, draw, cx, cy, r, speed_kmh=148):
    # arc gauge 210deg..330deg like classic speedo
    import math
    a0, a1 = 150, 30  # degrees sweep (from left-bottom to right-bottom over top)
    draw.arc([cx - r, cy - r, cx + r, cy + r], start=200, end=340, fill=CYAN + (220,), width=6)
    # needle at speed fraction
    frac = min(speed_kmh / 200.0, 1.0)
    ang = math.radians(200 + frac * 140)
    x2 = cx + (r - 10) * math.cos(ang)
    y2 = cy + (r - 10) * math.sin(ang)
    draw.line([cx, cy, x2, y2], fill=ORANGE, width=5)
    draw.ellipse([cx - 6, cy - 6, cx + 6, cy + 6], fill=WHITE)
    f = font(CHAKRA, 22)
    t = f"{speed_kmh} km/h"
    tw = draw.textlength(t, font=f)
    draw.text((cx - tw / 2, cy + 10), t, font=f, fill=WHITE)

def compose(scene_path, level_title, env_name, coins, total, timer, combo, speed, out_name):
    img = Image.open(scene_path).convert("RGB")
    # center-crop to 16:9 then upscale to 1920x1080
    W0, H0 = img.size  # 1344x768
    target_w = int(H0 * 16 / 9)
    left = (W0 - target_w) // 2
    img = img.crop((left, 0, left + target_w, H0)).resize((1920, 1080), Image.LANCZOS)
    overlay = Image.new("RGBA", img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(overlay)

    # top-left: level & biome pill
    pill(d, 40, 36, [
        (f"LVL {level_title[0]} • {level_title[1]}", font(CHAKRA, 30), WHITE),
        (env_name, font(CHAKRA, 24), CYAN),
    ])

    # top-right cluster: pause | combo | coins | timer (right-to-left, 12px gaps, margin 36)
    xr = 1884
    d.rounded_rectangle([xr - 60, 40, xr, 100], radius=14, fill=MIDNIGHT + (185,), outline=BORDER + (180,), width=2)
    d.rectangle([xr - 37, 54, xr - 28, 86], fill=WHITE)
    d.rectangle([xr - 20, 54, xr - 11, 86], fill=WHITE)
    xr -= 60

    def right_pill(inner_w, outline):
        nonlocal xr
        xr2 = xr - 12
        d.rounded_rectangle([xr2 - inner_w, 40, xr2, 100], radius=14, fill=MIDNIGHT + (185,), outline=outline, width=2)
        xr = xr2 - inner_w
        return xr2

    # combo pill
    combo_f = font(CHAKRA, 30)
    cw = d.textlength(combo, font=combo_f) + 28
    x_right = right_pill(cw, ORANGE + (200,))
    d.text((x_right - cw + 14, 52), combo, font=combo_f, fill=ORANGE)
    # coins pill
    coins_f = font(CHAKRA, 30)
    tw = d.textlength(f"{coins}/{total}", font=coins_f)
    cw = tw + 28 + 40
    x_right = right_pill(cw, BORDER + (180,))
    coin_icon(d, x_right - cw + 20 + 13, 70)
    d.text((x_right - tw - 14, 52), f"{coins}/{total}", font=coins_f, fill=WHITE)
    # timer pill
    timer_f = font(CHAKRA, 30)
    tw = d.textlength(timer, font=timer_f) + 28
    x_right = right_pill(tw, BORDER + (180,))
    d.text((x_right - tw + 14, 52), timer, font=timer_f, fill=WHITE)

    # bottom controls
    fl = font(CHAKRA, 24)
    t1 = "HOLD LEFT  •  BRAKE"
    d.rounded_rectangle([36, 1006, 36 + d.textlength(t1, font=fl) + 28, 1046], radius=10,
                        fill=MIDNIGHT + (170,), outline=BORDER + (150,), width=2)
    d.text((50, 1016), t1, font=fl, fill=WHITE)
    t2 = "HOLD RIGHT  •  GAS"
    w2 = d.textlength(t2, font=fl)
    d.rounded_rectangle([1920 - w2 - 64, 1006, 1920 - 36, 1046], radius=10,
                        fill=MIDNIGHT + (170,), outline=ORANGE + (170,), width=2)
    d.text((1920 - w2 - 50, 1016), t2, font=fl, fill=ORANGE)

    # speedometer bottom-right above GAS pill
    speedometer(img, d, 1790, 900, 70, speed)

    out = Image.alpha_composite(img.convert("RGBA"), overlay).convert("RGB")
    out.save(f"{OUT}/{out_name}", quality=95)
    print("saved", out_name)

compose(f"{STORE}/scene_green_hills.png", (1, "First Throttle"), "Green Hills",
        12, 20, "24.3s", "x2", 148, "screenshot-1-green-hills.png")
compose(f"{STORE}/scene_desert.png", (7, "Canyon Leap"), "Desert Ride",
        8, 24, "41.7s", "x3", 172, "screenshot-2-desert-ride.png")
compose(f"{STORE}/scene_snow.png", (12, "Glacier Drop"), "Snow Mountains",
        15, 22, "58.2s", "x4", 131, "screenshot-3-snow-mountains.png")

# ---------------- ICONS ----------------
base = Image.open(f"{REPO}/app/src/main/res/drawable/moto_rush_icon_1797352950430.jpg").convert("RGBA")

def make_icon(wordmark_lines, out_name):
    ic = base.resize((1024, 1024), Image.LANCZOS)
    ov = Image.new("RGBA", ic.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(ov)
    # bottom gradient band
    grad = Image.new("L", (1, 300), 0)
    for i in range(300):
        grad.putpixel((0, i), int(min(1.0, i / 300.0) * 235))
    alpha = grad.resize((1024, 300))
    band = Image.new("RGBA", (1024, 300), MIDNIGHT + (255,))
    band.putalpha(alpha)
    ov.paste(band, (0, 724), band)
    d = ImageDraw.Draw(ov)
    # shrink main art slightly upward is not needed; just draw text
    cy = 790
    for text, fnt, color in wordmark_lines:
        tw = d.textlength(text, font=fnt)
        # subtle shadow
        d.text(((1024 - tw) / 2 + 3, cy + 3), text, font=fnt, fill=(0, 0, 0, 180))
        d.text(((1024 - tw) / 2, cy), text, font=fnt, fill=color)
        cy += fnt.getbbox("Ag")[3] + 10
    out = Image.alpha_composite(ic, ov).convert("RGB").resize((512, 512), Image.LANCZOS)
    out.save(f"{OUT}/{out_name}")
    print("saved", out_name)

f_en = font(CHAKRA, 110)
f_en_sub = font(CHAKRA, 44)
f_fa = font(VAZIR_BLACK, 108)
f_fa_sub = font(VAZIR_BLACK, 40)

make_icon([("MOTO RUSH", f_en, ORANGE), ("STUNT RACING", f_en_sub, CYAN)], "icon-motorush-EN-512.png")

fa_main = get_display(arabic_reshaper.reshape("موتوراش"))
fa_sub = get_display(arabic_reshaper.reshape("مسابقه ی شتاب و ترفند موتورسواری"))
make_icon([(fa_main, f_fa, ORANGE), (fa_sub, f_fa_sub, CYAN)], "icon-motorush-FA-512.png")

# also plain hi-res icon without text (store icon fallback)
base.convert("RGB").resize((512, 512), Image.LANCZOS).save(f"{OUT}/icon-motorush-plain-512.png")
print("saved plain icon")
