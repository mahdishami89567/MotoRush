#!/usr/bin/env python3
"""
Faithful port of MotoRush GameRenderer.kt (Canvas code) + TrackBuilder.kt terrain
+ GameCamera.kt, so screenshots exactly match what the real game renders.
Sources: app/src/main/java/com/example/{game,levels,entities}
"""
import math
from PIL import Image, ImageDraw, ImageFont
import numpy as np

W, H = 1920, 1080
PPM = 46.0  # GameCamera: minDim(1080)/15.5=69.7 -> coerceIn(22,46)

def argb(a, rgb): return (rgb[0], rgb[1], rgb[2], a)
def hx(h):
    h = h.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16))

# ---------- LevelEnvironment colors (from LevelEnvironment.kt) ----------
ENVS = {
    "GREEN_HILLS": dict(skyTop=hx("1B6CA8"), skyBottom=hx("88D4F7"), sun=hx("FFE066"),
        far=hx("3B8EA5"), mid=hx("2D936C"), top=hx("4ADE80"), fillTop=hx("784B2A"),
        fillBot=hx("3F2312"), glow=hx("22C55E"), stars=False, snow=False, neon=False),
    "DESERT_RIDE": dict(skyTop=hx("C2410C"), skyBottom=hx("FDE047"), sun=hx("FFFBEB"),
        far=hx("B45309"), mid=hx("D97706"), top=hx("FBBF24"), fillTop=hx("C26D27"),
        fillBot=hx("6B3410"), glow=hx("FF6B1A"), stars=False, snow=False, neon=False),
    "SNOW_MOUNTAINS": dict(skyTop=hx("0F294A"), skyBottom=hx("93C5FD"), sun=hx("E0F2FE"),
        far=hx("335C81"), mid=hx("4F7CAC"), top=hx("F8FAFC"), fillTop=hx("475569"),
        fillBot=hx("1E293B"), glow=hx("38BDF8"), stars=False, snow=True, neon=False),
}

# ---------- TrackBuilder port (TerrainGenerator.kt) ----------
class Builder:
    def __init__(self):
        self.anchors = [(-12, 0), (-4, 0), (0, 0), (10, 0)]
        self.coins = []
        self.boost_pads = []
        self.saws = []
        self.platforms = []      # high platforms (startX,endX,y)
        self.moving = []         # moving platforms
        self.cx, self.cy = 10.0, 0.0

    def flat(self, length, coin_line=False):
        nxt = self.cx + length
        if coin_line and length >= 8:
            cnt = max(2, min(6, int((length - 4) / 3)))
            for i in range(cnt):
                t = i / (cnt - 1)
                self.coins.append((self.cx + 2.5 + (nxt - 2.5 - self.cx - 2.5) * t, self.cy + 1.15, i * 0.6))
        self.anchors.append((nxt, self.cy))
        self.cx = nxt

    def hill(self, length, dh, coins_along=False):
        steps = max(6, int(length / 1.5))
        sx, sy = self.cx, self.cy
        for i in range(1, steps + 1):
            t = i / steps
            ease = 0.5 * (1 - math.cos(t * math.pi))
            px, py = sx + length * t, sy + dh * ease
            self.anchors.append((px, py))
            if coins_along and i % 3 == 0 and i < steps:
                self.coins.append((px, py + 1.2, 0))
        self.cx, self.cy = sx + length, sy + dh

    def bump(self, length, peak):
        steps = max(8, int(length / 1.25))
        sx, sy = self.cx, self.cy
        for i in range(1, steps + 1):
            t = i / steps
            self.anchors.append((sx + length * t, sy + math.sin(t * math.pi) * peak))
        self.cx = sx + length

    def ramp(self, run, rise, boost=False):
        steps = max(5, int(run / 1.2))
        sx, sy = self.cx, self.cy
        for i in range(1, steps + 1):
            t = i / steps
            self.anchors.append((sx + run * t, sy + rise * (t * t * 0.65 + t * 0.35)))
        if boost:
            self.boost_pads.append((sx + run * 0.55, sy + rise * 0.45, 3.2, 0.35))
        self.cx, self.cy = sx + run, sy + rise

    def gap(self, gw, drop=-1.2, arc_h=2.6, cnt=4):
        gs, ge = self.cx, self.cx + gw
        ly = self.cy + drop
        base = max(self.cy, ly) + 1.1
        for i in range(cnt):
            t = i / (cnt - 1)
            self.coins.append((gs + 0.8 + (ge - 0.8 - gs - 0.8) * t, base + math.sin(t * math.pi) * arc_h, i * 0.55))
        self.anchors += [(gs + 0.05, self.cy - 12), (ge - 0.05, ly - 12), (ge, ly), (ge + 7, ly - 0.4)]
        self.cx, self.cy = ge + 7, ly - 0.4

    def boost_strip(self):
        self.boost_pads.append((self.cx - 2.5, self.cy, 3.6, 0.3))

    def build(self):
        self.flat(10, coin_line=True)
        self.finish_x = self.cx - 2
        self.flat(22)
        self.xs = [a[0] for a in self.anchors]
        self.ys = [a[1] for a in self.anchors]

    def ground(self, x):
        """interpolated terrain height (Kotlin linear between anchors; gaps fall to pit)"""
        for i in range(len(self.xs) - 1):
            if self.xs[i] <= x <= self.xs[i + 1]:
                t = (x - self.xs[i]) / (self.xs[i + 1] - self.xs[i])
                return self.ys[i] + (self.ys[i + 1] - self.ys[i]) * t
        return self.ys[-1]

def level1():
    b = Builder()
    b.flat(16, coin_line=True); b.bump(14, 2.2); b.flat(12)
    b.hill(16, 2.8, coins_along=True); b.hill(16, -2.8); b.ramp(10, 2.6)
    b.flat(16, coin_line=True); b.build(); return b

def level7():
    b = Builder()
    b.flat(10); b.hill(14, 3.5); b.ramp(10, 3.2, boost=True)
    b.gap(8.5, -2.2, 3.4, 5); b.flat(10, coin_line=True); b.ramp(9, 2.8)
    b.gap(6.5, -1.0); b.build(); return b

def level12():
    b = Builder()
    b.flat(9); b.hill(18, -4.8, coins_along=True); b.flat(8); b.boost_strip()
    b.ramp(11, 3.8); b.gap(9.2, -2.0, 3.6, 5); b.flat(9); b.build(); return b

# ---------- camera (GameCamera.kt) ----------
def sx(world_x, cam_x): return W * 0.34 + (world_x - cam_x) * PPM
def sy(world_y, cam_y): return H * 0.58 - (world_y - cam_y) * PPM

def vgrad(w, h, c_top, c_bot):
    t = np.linspace(0, 1, h)[:, None, None]
    top = np.array(c_top, float)[None, None, :]
    bot = np.array(c_bot, float)[None, None, :]
    return Image.fromarray((top + (bot - top) * t).astype(np.uint8).repeat(w, axis=1))

def render_level(builder, env_id, bike_x, throttle=0.8, time_sec=2.0, out="shot.png",
                 hud=None):
    env = ENVS[env_id]
    # bike pose (on terrain, angle = slope)
    wr_x, wf_x = bike_x - 0.82, bike_x + 0.82
    wr_y = builder.ground(wr_x) + 0.36
    wf_y = builder.ground(wf_x) + 0.36
    angle = math.degrees(math.atan2(wf_y - wr_y, wf_x - wr_x))
    bike_y = (wr_y + wf_y) / 2   # chassis aligns with wheel centers (suspension = 0)
    cam_x = bike_x + 4.2          # lookAhead
    cam_y = bike_y + 1.6

    img = vgrad(W, H, env["skyTop"], env["skyBottom"]).convert("RGBA")
    d = ImageDraw.Draw(img, "RGBA")

    # --- sun (drawSkyAndAtmosphere) ---
    sun_x = W * 0.78 - (cam_x * 0.35) % (W * 0.25)
    sun_y, sun_r = H * 0.24, min(W, H) * 0.085
    d.ellipse([sun_x - sun_r * 1.85, sun_y - sun_r * 1.85, sun_x + sun_r * 1.85, sun_y + sun_r * 1.85],
              fill=argb(55, env["sun"]))
    d.ellipse([sun_x - sun_r, sun_y - sun_r, sun_x + sun_r, sun_y + sun_r], fill=env["sun"] + (255,))

    # --- stars / clouds / snowfall ---
    if env["snow"]:
        for i in range(5):
            cx = ((i * 310 - cam_x * 3.5) % (W + 240) + (W + 240)) % (W + 240) - 120
            cy = H * (0.14 + (i % 3) * 0.07)
            d.ellipse([cx - 52, cy - 16, cx + 52, cy + 16], fill=(255, 255, 255, 65))
            d.ellipse([cx - 42, cy - 26, cx - 2, cy + 14], fill=(255, 255, 255, 65))
            d.ellipse([cx - 6, cy - 28, cx + 42, cy + 20], fill=(255, 255, 255, 65))
        for i in range(16):
            fx = ((i * 137 - cam_x * 14 + math.sin(time_sec + i) * 18) % W + W) % W
            fy = ((i * 97 + time_sec * (45 + (i % 4) * 12)) % H + H) % H
            d.ellipse([fx - 2.2 - (i % 2), fy - 2.2 - (i % 2), fx + 2.2 + (i % 2), fy + 2.2 + (i % 2)],
                      fill=(255, 255, 255, 165))
    else:
        for i in range(5):
            cx = ((i * 310 - cam_x * 3.5) % (W + 240) + (W + 240)) % (W + 240) - 120
            cy = H * (0.14 + (i % 3) * 0.07)
            d.ellipse([cx - 52, cy - 16, cx + 52, cy + 16], fill=(255, 255, 255, 65))
            d.ellipse([cx - 22 - 20, cy - 10 - 20, cx - 22 + 20, cy - 10 + 20], fill=(255, 255, 255, 65))
            d.ellipse([cx + 16 - 24, cy - 12 - 24, cx + 16 + 24, cy - 12 + 24], fill=(255, 255, 255, 65))

    # --- parallax far layer (0.14x, step 140) ---
    def parallax(color, step, factor, fn, extra=None):
        pts = [(-step, H)]
        off = cam_x * PPM * factor
        start = int(off / step) - 1
        cnt = int(W / step) + 4
        for i in range(cnt + 1):
            idx = start + i
            px = idx * step - off
            pts.append((px, fn(idx)))
        pts.append((W + step, H))
        d.polygon(pts, fill=color + (255,))
        return
    parallax(env["far"], 140, 0.14, lambda idx: H * (0.50 + math.sin(idx * 0.85) * 0.10 + math.cos(idx * 0.35) * 0.06))
    parallax(env["mid"], 110, 0.30, lambda idx: H * (0.64 + math.sin(idx * 0.65 + 1.2) * 0.08))

    # --- terrain (drawTerrainAndPlatforms) ---
    left_x = cam_x - (W * 0.42) / PPM - 3
    right_x = cam_x + (W * 0.72) / PPM + 3
    idxs = [i for i, x in enumerate(builder.xs) if left_x - 5 <= x <= right_x + 5]
    if not idxs:
        idxs = [0, len(builder.xs) - 1]
    i0, i1 = min(idxs), max(idxs)
    pts = [(sx(builder.xs[i], cam_x), sy(builder.ys[i], cam_y)) for i in range(i0, i1 + 1)]
    poly = [(pts[0][0], H + 60)] + pts + [(pts[-1][0], H + 60)]
    # gradient fill via mask (shader: 0.45H -> H screen)
    mask = Image.new("L", (W, H), 0)
    ImageDraw.Draw(mask).polygon(poly, fill=255)
    yy = np.clip((np.arange(H) - 0.45 * H) / (0.55 * H), 0, 1)[:, None, None]
    top = np.array(env["fillTop"], float)[None, None, :]
    bot = np.array(env["fillBot"], float)[None, None, :]
    grad = Image.fromarray((top + (bot - top) * yy).astype(np.uint8).repeat(W, axis=1))
    img.paste(grad, (0, 0), mask)
    d = ImageDraw.Draw(img, "RGBA")
    # crust stroke + glow
    d.line(pts, fill=env["top"] + (255,), width=int(min(12, max(5, PPM * 0.24))), joint="curve")
    d.line(pts, fill=argb(90, env["glow"]), width=int(min(18, max(8, PPM * 0.45))), joint="curve")

    # --- boost pads (ObstacleType.BOOST_PAD) ---
    for bx, by, bw, bh in builder.boost_pads:
        px, py = sx(bx, cam_x), sy(by, cam_y)
        hw, hh = bw * 0.5 * PPM, bh * 0.5 * PPM
        d.rounded_rectangle([px - hw, py - hh, px + hw, py + hh], radius=6, fill=hx("00E5FF") + (255,))
        shift = (time_sec * 36) % 24
        for k in range(-1, 2):
            cxp = px + k * 20 + shift - 12
            d.line([(cxp - 6, py - hh * 0.5), (cxp + 4, py)], fill=hx("091430") + (255,), width=4)
            d.line([(cxp + 4, py), (cxp - 6, py + hh * 0.5)], fill=hx("091430") + (255,), width=4)

    # --- finish arch (drawFinishArch) ---
    fx = sx(builder.finish_x, cam_x)
    if -160 < fx < W + 160:
        gy = builder.ground(builder.finish_x)
        base = sy(gy, cam_y)
        arch_h = PPM * 4.2
        d.line([(fx, base), (fx, base - arch_h)], fill=hx("F8FAFC") + (255,), width=8)
        fw, fh = PPM * 2.2, PPM * 1.15
        cols, rows = 4, 2
        cw, ch = fw / cols, fh / rows
        for r in range(rows):
            for c in range(cols):
                wave = math.sin(time_sec * 6 + c * 0.9) * 3
                col = (255, 255, 255) if (r + c) % 2 == 0 else hx("0F172A")
                d.rectangle([fx + c * cw, base - arch_h + r * ch + wave,
                             fx + (c + 1) * cw, base - arch_h + (r + 1) * ch + wave], fill=col + (255,))
        d.rectangle([fx - 12, base - arch_h, fx + 12, base], fill=(34, 197, 94, 65))

    # --- coins (drawCoins) ---
    for (cxw, cyw, phase) in builder.coins:
        px = sx(cxw, cam_x)
        if px < -60 or px > W + 60:
            continue
        bob = math.sin(time_sec * 4.2 + phase) * 0.12
        py = sy(cyw + bob, cam_y)
        r = 0.42 * PPM * 0.65
        spin = max(0.28, abs(math.cos(time_sec * 3.8 + phase)))
        d.ellipse([px - r * 1.45, py - r * 1.45, px + r * 1.45, py + r * 1.45], fill=(255, 209, 59, 60))
        d.ellipse([px - r * spin, py - r, px + r * spin, py + r], fill=hx("FFD13B") + (255,),
                  outline=hx("D97706") + (255,), width=3)
        if spin > 0.55:
            d.rectangle([px - r * 0.14, py - r * 0.42, px + r * 0.14, py + r * 0.42], fill=hx("FEF08A") + (255,))

    # --- motorcycle (drawWorldMotorcycle + drawWheel + body/rider) ---
    primary, accent = hx("FF6B1A"), hx("00E5FF")   # Trail Spark 125
    for wx, wy, spin in [(wr_x, wr_y, 0.6), (wf_x, wf_y, 0.6)]:
        cxp, cyp = sx(wx, cam_x), sy(wy, cam_y)
        rp = 0.36 * PPM
        d.ellipse([cxp - rp, cyp - rp, cxp + rp, cyp + rp], fill=hx("0F172A") + (255,))
        d.ellipse([cxp - rp * 0.86, cyp - rp * 0.86, cxp + rp * 0.86, cyp + rp * 0.86],
                  outline=hx("334155") + (255,), width=int(rp * 0.22))
        d.ellipse([cxp - rp * 0.56, cyp - rp * 0.56, cxp + rp * 0.56, cyp + rp * 0.56],
                  outline=primary + (255,), width=int(rp * 0.14))
        for i in range(5):
            a = spin + i * (2 * math.pi / 5)
            d.line([(cxp, cyp), (cxp + math.cos(a) * rp * 0.54, cyp + math.sin(a) * rp * 0.54)],
                   fill=hx("CBD5E1") + (255,), width=max(2, int(rp * 0.08)))
        d.ellipse([cxp - rp * 0.18, cyp - rp * 0.18, cxp + rp * 0.18, cyp + rp * 0.18], fill=accent + (255,))

    # body in local space (translate+rotate) — direct port of drawMotorcycleBodyAndRider
    # Kotlin canvas coords: x right, y DOWN (negative = above chassis). We map 1:1.
    ch_x, ch_y = sx(bike_x, cam_x), sy(bike_y, cam_y)
    body = Image.new("RGBA", (600, 400), (0, 0, 0, 0))
    bd = ImageDraw.Draw(body)
    o = (300, 200)  # chassis origin in local image
    ppm = PPM
    def L(mx, my): return (o[0] + mx * ppm, o[1] + my * ppm)  # 1:1 canvas mapping
    # suspension swingarms
    bd.line([L(-0.82, 0), L(-0.15, -0.35)], fill=hx("94A3B8") + (255,), width=max(3, int(ppm * 0.12)))
    bd.line([L(0.82, 0), L(0.34, -0.78)], fill=hx("94A3B8") + (255,), width=max(3, int(ppm * 0.12)))
    # exhaust flame
    if throttle > 0.35:
        fl = (0.35 + throttle * 0.45) * ppm
        bd.polygon([L(-0.78, -0.25), (o[0] - 0.78 * ppm - fl, o[1] - 0.18 * ppm), L(-0.78, -0.10)],
                   fill=hx("FF6B1A") + (255,))
    # exhaust pipe
    bd.line([L(-0.15, -0.16), L(-0.78, -0.24)], fill=hx("64748B") + (255,), width=max(3, int(ppm * 0.11)))
    # engine
    bd.rounded_rectangle([L(-0.24, -0.38), L(0.24, -0.04)], radius=4, fill=hx("334155") + (255,))
    # frame (DIRT_BIKE default path)
    frame = [L(-0.76, -0.48), L(-0.15, -0.54), L(0.45, -0.76), L(0.78, -0.54), L(0.26, -0.28), L(-0.50, -0.28)]
    bd.polygon(frame, fill=primary + (255,))
    # accent stripe
    bd.line([L(-0.42, -0.44), L(0.36, -0.66)], fill=accent + (255,), width=max(3, int(ppm * 0.08)))
    # handlebars
    bd.line([L(0.32, -0.74), L(0.24, -0.92)], fill=hx("E2E8F0") + (255,), width=max(2, int(ppm * 0.07)))
    # seat
    bd.rounded_rectangle([L(-0.45, -0.58), L(0.06, -0.46)], radius=4, fill=hx("0F172A") + (255,))
    # rider (translate(-0.18,-0.54) then draw in canvas coords)
    rorg = (-0.18, -0.54)
    def LR(mx, my): return (o[0] + (rorg[0] + mx) * ppm, o[1] + (rorg[1] + my) * ppm)
    bd.line([LR(0, 0), LR(0.14, 0.28)], fill=hx("1E293B") + (255,), width=max(4, int(ppm * 0.14)))   # leg
    bd.line([LR(0, 0), LR(0.18, -0.36)], fill=primary + (255,), width=max(5, int(ppm * 0.18)))       # torso
    bd.line([LR(0.16, -0.30), LR(0.42, -0.35)], fill=hx("E2E8F0") + (255,), width=max(3, int(ppm * 0.10)))  # arm
    hxp, hyp = LR(0.22, -0.52)
    rr = 0.19 * ppm
    bd.ellipse([hxp - rr, hyp - rr, hxp + rr, hyp + rr], fill=hx("F8FAFC") + (255,))                 # helmet
    bd.rounded_rectangle([hxp + 0.03 * ppm, hyp - 0.08 * ppm, hxp + 0.19 * ppm, hyp + 0.04 * ppm],
                         radius=3, fill=accent + (255,))                                             # visor
    body = body.rotate(angle, resample=Image.BICUBIC, center=o)  # CCW for rising slope
    img.alpha_composite(body, (int(ch_x - o[0]), int(ch_y - o[1])))
    d = ImageDraw.Draw(img, "RGBA")

    img.convert("RGB").save(out, quality=95)
    print("saved", out, "| bike angle", round(angle, 1), "| cam", round(cam_x, 1), round(cam_y, 1))
    return cam_x, cam_y

# ---------- HUD (GameScreen.kt overlay, Compose port) ----------
CHAKRA = os.path.join(os.path.dirname(__file__), "..", "app/src/main/res/font/chakra_petch.ttf")
MIDNIGHT, BORDER = (9, 20, 48), (51, 65, 85)
ORANGE, CYAN, WHITE, GOLD = (255, 107, 26), (0, 229, 255), (248, 250, 252), (255, 209, 59)

def add_hud(src, lvl, title, env_name, coins, total, timer, combo, speed):
    img = src.convert("RGBA")
    d = ImageDraw.Draw(img, "RGBA")
    def F(s): return ImageFont.truetype(CHAKRA, s)
    # LVL pill
    lines = [(f"LVL {lvl} • {title}", F(30), WHITE), (env_name, F(24), CYAN)]
    wmax = max(d.textlength(t, font=f) for t, f, _ in lines)
    d.rounded_rectangle([40, 36, 40 + wmax + 28, 36 + 30 + 24 + 6 + 16], radius=14,
                        fill=MIDNIGHT + (185,), outline=BORDER + (180,), width=2)
    d.text((54, 48), lines[0][0], font=lines[0][1], fill=WHITE)
    d.text((54, 86), lines[1][0], font=lines[1][1], fill=CYAN)
    # right cluster
    xr = 1884
    d.rounded_rectangle([xr - 60, 40, xr, 100], radius=14, fill=MIDNIGHT + (185,), outline=BORDER + (180,), width=2)
    d.rectangle([xr - 37, 54, xr - 28, 86], fill=WHITE); d.rectangle([xr - 20, 54, xr - 11, 86], fill=WHITE)
    xr -= 60
    def pill_right(inner_w, outline):
        nonlocal xr
        xr2 = xr - 12
        d.rounded_rectangle([xr2 - inner_w, 40, xr2, 100], radius=14, fill=MIDNIGHT + (185,), outline=outline, width=2)
        xr = xr2 - inner_w
        return xr2
    f30 = F(30)
    cw = d.textlength(combo, font=f30) + 28
    xr2 = pill_right(cw, ORANGE + (200,)); d.text((xr2 - cw + 14, 52), combo, font=f30, fill=ORANGE)
    tw = d.textlength(f"{coins}/{total}", font=f30); cw = tw + 28 + 40
    xr2 = pill_right(cw, BORDER + (180,))
    d.ellipse([xr2 - cw + 20, 57, xr2 - cw + 46, 83], fill=GOLD, outline=(217, 155, 0, 255), width=3)
    d.text((xr2 - tw - 14, 52), f"{coins}/{total}", font=f30, fill=WHITE)
    tw = d.textlength(timer, font=f30) + 28
    xr2 = pill_right(tw, BORDER + (180,)); d.text((xr2 - tw + 14, 52), timer, font=f30, fill=WHITE)
    # bottom controls
    f24 = F(24)
    t1 = "HOLD LEFT  •  BRAKE"
    d.rounded_rectangle([36, 1006, 36 + d.textlength(t1, font=f24) + 28, 1046], radius=10,
                        fill=MIDNIGHT + (170,), outline=BORDER + (150,), width=2)
    d.text((50, 1016), t1, font=f24, fill=WHITE)
    t2 = "HOLD RIGHT  •  GAS"
    w2 = d.textlength(t2, font=f24)
    d.rounded_rectangle([1920 - w2 - 64, 1006, 1920 - 36, 1046], radius=10,
                        fill=MIDNIGHT + (170,), outline=ORANGE + (170,), width=2)
    d.text((1920 - w2 - 50, 1016), t2, font=f24, fill=ORANGE)
    # speedometer
    import math as m
    cxp, cyp, r = 1790, 900, 70
    d.arc([cxp - r, cyp - r, cxp + r, cyp + r], start=200, end=340, fill=CYAN + (220,), width=6)
    frac = min(speed / 200.0, 1.0)
    ang = m.radians(200 + frac * 140)
    d.line([(cxp, cyp), (cxp + (r - 10) * m.cos(ang), cyp + (r - 10) * m.sin(ang))], fill=ORANGE, width=5)
    d.ellipse([cxp - 6, cyp - 6, cxp + 6, cyp + 6], fill=WHITE)
    t = f"{speed} km/h"
    d.text((cxp - d.textlength(t, font=F(22)) / 2, cyp + 10), t, font=F(22), fill=WHITE)
    img.convert("RGB").save(src if isinstance(src, str) else src.filename, quality=95)
    print("hud added ->", src)

OUT = os.environ.get("MOTORUSH_SHOTS_OUT", os.path.join(REPO_ROOT, "store-assets"))

# Shot 1: L1 on the elevated flat after ramp, coin row overhead, finish arch visible
b1 = level1()
render_level(b1, "GREEN_HILLS", bike_x=98.0, out=f"{OUT}/shot1_raw.png")
add_hud(Image.open(f"{OUT}/shot1_raw.png"), 1, "First Throttle", "Green Hills",
        5, 17, "9.4s", "x2", 132)

# Shot 2: L7 on ramp right after boost pad, gap + coin arc ahead
b7 = level7()
render_level(b7, "DESERT_RIDE", bike_x=41.5, out=f"{OUT}/shot2_raw.png")
add_hud(Image.open(f"{OUT}/shot2_raw.png"), 7, "Canyon Leap", "Desert Ride",
        6, 13, "12.8s", "x3", 154)

# Shot 3: L12 on ramp before big gap
b12 = level12()
render_level(b12, "SNOW_MOUNTAINS", bike_x=52.0, out=f"{OUT}/shot3_raw.png")
add_hud(Image.open(f"{OUT}/shot3_raw.png"), 12, "Glacier Drop", "Snow Mountains",
        8, 13, "15.2s", "x4", 118)

print("done")
