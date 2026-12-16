"""Realistic 64x64 blade textures with an animated light sweep (the shine). Run: python3 tools/gen_blades.py"""
import math, os, json
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'greatblades')
TEX = os.path.join(ROOT, 'textures', 'item')
os.makedirs(TEX, exist_ok=True)
S = 64
P0 = np.array([5.2, 58.8]); P1 = np.array([59.2, 4.8])
D = (P1 - P0) / np.linalg.norm(P1 - P0)
N = np.array([D[1], -D[0]])  # perpendicular, points down-right (+v = lower-right side)
L = float(np.linalg.norm(P1 - P0))
LIGHT = -1  # light comes from the upper-left side (v < 0)

def h(c):
    c = c.lstrip('#'); return np.array([int(c[i:i + 2], 16) for i in (0, 2, 4)], float)

def noise(u, v, seed):
    return (math.sin(u * 2.7 + seed) * 0.5 + math.sin(u * 7.3 + v * 1.1 + seed * 2) * 0.3 + math.sin(u * 13.1 - v * 3.7 + seed) * 0.2)

def metal(base, f):
    """f -1..1 = dark..bright"""
    lo, hi = base * 0.35, np.minimum(255, base * 0.55 + 255 * 0.5)
    return base + (hi - base) * f if f > 0 else base + (base - lo) * f

def gem(color, s, t):
    # faceted round gem: s,t in -1..1
    r = math.hypot(s, t)
    if r > 1: return None
    c = h(color)
    shade = 0.15 + 0.5 * (-(s + t) / 1.414)
    facet = 0.18 if (int((math.atan2(t, s) + math.pi) / (math.pi / 3)) % 2) else -0.1
    col = metal(c, max(-1, min(1, shade + facet)))
    if r < 0.35 and s < 0 and t < 0: col = col * 0.4 + 255 * 0.6
    return col

# ------------------------------------------------------------------ greatsword
class Greatsword:
    def __init__(self, steel, guard, grip, pommel_gem=None, gem=None, width=6.2, molten=None, facets=False, edge_tint=None, spikes=False):
        self.steel, self.guard, self.grip = h(steel), h(guard), h(grip)
        self.gem, self.pommel_gem = gem, pommel_gem
        self.width, self.molten, self.facets, self.spikes = width, molten, facets, spikes
        self.edge_tint = h(edge_tint) if edge_tint else None

    def blade_hw(self, u):
        tip = 15.0
        b = 14.5 + (2 if self.spikes else 0)
        if u < b: return 0
        hw = self.width * (1 - 0.12 * (u - b) / (L - b))           # slight taper along the length
        if u > L - tip: hw *= max(0, (L - u) / tip) ** 0.85
        return hw

    def px(self, u, v):
        """returns (rgb, part) or None"""
        st = self
        # pommel (round, with a gem or rivet)
        if -1 <= u < 4.2:
            s, t = (u - 1.6) / 3.0, v / 3.2
            if s * s + t * t <= 1:
                if st.pommel_gem and s * s + t * t < 0.3: return gem(st.pommel_gem, s / 0.55, t / 0.55), 'gem'
                return metal(st.guard, max(-1, min(1, -0.6 * t - 0.4 * s + 0.2))), 'guard'
            return None
        # grip: leather wrapped in diagonal bands, metal rings at the ends
        if u < 13.0:
            if abs(v) > 2.0: return None
            if u < 5.0 or u > 12.2: return metal(st.guard, -0.5 * v / 2 - 0.1), 'guard'
            band = ((u * 0.9 + v * 0.55) % 2.2) / 2.2
            cyl = -v / 2.0 * 0.5
            f = cyl + (0.25 if band < 0.55 else -0.35) - (0.35 if band > 0.92 else 0)
            return metal(st.grip, max(-1, min(1, f))), 'grip'
        # crossguard: curved quillons with a center gem
        if u < 15.8 + (1.5 if st.spikes else 0):
            reach = 11.5
            curve = 1.4 * (abs(v) / reach) ** 2          # tips curve toward the blade
            uu = u - curve
            if 13.0 <= uu < 15.8 + (1.5 if st.spikes else 0) and abs(v) < reach - (0 if uu < 15.0 else 0.8):
                if st.gem and abs(v) < 2.4 and 13.4 < u < 15.6: return gem(st.gem, v / 2.4, (u - 14.5) / 1.3), 'gem'
                cyl = (uu - 14.4) / 1.6
                f = -0.75 * cyl + 0.15 + (0.35 if abs(v) > reach - 1.5 else 0)
                if st.spikes and int(abs(v)) % 4 == 3: f -= 0.5
                return metal(st.guard, max(-1, min(1, f))), 'guard'
            if not (u >= 14.5): return None
        hw = st.blade_hw(u)
        if hw <= 0 or abs(v) > hw: return None
        s = v / hw                                   # -1 .. 1 across the blade
        n = noise(u, v, 1.3) * 0.08                  # brushed steel
        light = -s * 0.25                            # upper-left side lighter
        if st.molten is not None:
            wob = math.sin(u * 0.55) * 1.6 + math.sin(u * 1.7) * 0.5
            if abs(v - wob) < 0.9 and u < L - 6: return h(st.molten) * 0.7 + 255 * 0.3, 'glow'
            if abs(v - wob) < 1.9 and u < L - 6: return h(st.molten) * 0.85, 'glow'
            for k in (24, 33, 41):
                if abs(u - k - v * 0.6) < 0.7 and abs(v) < hw * 0.8: return h(st.molten) * 0.8, 'glow'
        if abs(s) > 0.72:                            # sharpened bevel: bright toward the edge
            f = 0.35 + 0.55 * (abs(s) - 0.72) / 0.28 + (0.15 if s < 0 else -0.25)
            col = metal(st.steel, max(-1, min(1, f + n)))
            if st.edge_tint is not None and abs(s) > 0.86: col = col * 0.45 + st.edge_tint * 0.55
            return col, 'blade'
        if abs(s) < 0.16 and u < L - 10:             # fuller (groove) down the middle
            f = -0.55 + (0.5 if s < -0.05 else 0)
            return metal(st.steel, f + n), 'blade'
        f = light + n + (0.05 if s < 0 else -0.12)
        if st.facets:                                # diamond: crystal facets
            fac = (int((u + v * 1.5) / 3.5) + int((u - v * 1.5) / 3.5)) % 2
            f += 0.18 if fac else -0.12
        return metal(st.steel, max(-1, min(1, f))), 'blade'

# ------------------------------------------------------------------ katana
class Katana:
    def __init__(self, steel, hamon, tsuba, ito, same, habaki, width=2.6, glow_hamon=False):
        self.steel, self.hamon, self.tsuba, self.ito, self.same, self.habaki = map(h, (steel, hamon, tsuba, ito, same, habaki))
        self.width, self.glow_hamon = width, glow_hamon

    def curve(self, u):
        f = max(0.0, (u - 21.0) / (L - 21.0))
        return -3.0 * f * f

    def px(self, u, v):
        st = self
        if -0.5 <= u < 2.4:                           # kashira (end cap)
            return (metal(st.habaki, -0.5 * v / 2.2) if abs(v) < 2.2 else None), 'guard'
        if u < 18.0:                                  # tsuka: ito wrap in diamonds over white samegawa
            if abs(v) > 2.2: return None
            a = (u * 0.75 + v * 0.75) % 3.0 / 3.0
            b = (u * 0.75 - v * 0.75) % 3.0 / 3.0
            cyl = -v / 2.2 * 0.45
            if (a < 0.38) or (b < 0.38):
                f = cyl + (0.2 if a < 0.38 and b >= 0.38 else -0.15)
                return metal(st.ito, max(-1, min(1, f))), 'grip'
            return metal(st.same, cyl - 0.1), 'grip'
        if u < 20.2:                                  # round tsuba with a raised rim
            if abs(v) > 5.2: return None
            rim = abs(v) > 4.2
            f = (0.25 if rim else -0.1) - 0.4 * v / 5.2
            if not rim and abs(v) > 2.2 and int(abs(v) * 2) % 3 == 0: f -= 0.45
            return metal(st.tsuba, max(-1, min(1, f))), 'guard'
        if u < 22.0:                                  # habaki (blade collar)
            return (metal(st.habaki, 0.3 - 0.5 * v / 2.6) if abs(v) < 2.6 else None), 'guard'
        c = st.curve(u)
        vv = v - c
        tip = 9.0
        hw = st.width * (1 - 0.15 * (u - 22) / (L - 22))
        if u > L - tip: hw *= max(0.0, (L - u) / tip) ** 0.7
        if abs(vv) > hw or u > L - 0.3: return None
        s = vv / hw                                   # -1 spine .. +1 cutting edge
        n = noise(u, v, 4.1) * 0.07
        ham = 0.42 + 0.16 * math.sin(u * 0.85) + 0.07 * math.sin(u * 2.3)
        if u > L - tip: ham = 0.5                    # kissaki
        if abs(u - (L - tip)) < 0.6 and s > -0.6: return metal(st.steel, 0.5), 'blade'   # yokote line
        if s < -0.72: return metal(st.steel, -0.55 + n), 'blade'                          # dark spine (mune)
        if abs(s + 0.25) < 0.08: return metal(st.steel, 0.45 + n), 'blade'                 # shinogi ridge
        if s > ham:
            if s > ham + 0.18 or True:
                frost = 0.35 + 0.5 * (s - ham) + n * 2
                col = st.hamon * 0.45 + metal(st.steel, min(1, frost)) * 0.55
                if s > 0.86: col = col * 0.5 + 255 * 0.5                           # razor edge
                return col, ('glow' if st.glow_hamon else 'blade')
        if s > ham - 0.12: return st.hamon * 0.35 + metal(st.steel, 0.3) * 0.65, 'blade'   # misty hamon border
        return metal(st.steel, 0.05 - 0.35 * (s + 0.25) + n), 'blade'

def uv(x, y):
    p = np.array([x + 0.5, y + 0.5]) - P0
    return float(p @ D), float(p @ N)

def render(spec, shine=None):
    img = np.zeros((S, S, 4), float)
    mask = np.zeros((S, S), bool)
    parts = {}
    for y in range(S):
        for x in range(S):
            u, v = uv(x, y)
            r = spec.px(u, v)
            if r is None or r[0] is None: continue
            col, part = r
            if shine is not None and part in ('blade', 'glow', 'guard'):
                k = math.exp(-((u - v * 0.6 - shine) / 3.2) ** 2)
                col = col + (255 - col) * k * (0.85 if part != 'guard' else 0.4)
            img[y, x, :3] = np.clip(col, 0, 255); img[y, x, 3] = 255
            mask[y, x] = True
    # outline
    out = np.zeros_like(mask)
    pad = np.pad(mask, 1)
    for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        out |= pad[1 + dy:1 + dy + S, 1 + dx:1 + dx + S]
    out &= ~mask
    img[out] = (14, 12, 16, 255)
    return Image.fromarray(img.astype(np.uint8), 'RGBA')

BLADES = {
    'iron_greatsword': Greatsword('#B9C3CC', '#8C949C', '#5A3A22'),
    'diamond_greatsword': Greatsword('#5FE3DA', '#D9AE3E', '#2C2348', pommel_gem='#5FE3DA', gem='#7FFFF4', facets=True),
    'netherite_greatsword': Greatsword('#5B5258', '#3C3438', '#2A1414', pommel_gem='#FF3B30', gem='#FF3B30', edge_tint='#FF5A40'),
    'titans_cleaver': Greatsword('#4A3E3A', '#C98A28', '#3A1A0A', pommel_gem='#FFB020', gem='#FFD24A', width=7.6, molten='#FFA41F', spikes=True),
    'iron_katana': Katana('#BAC4CC', '#F4F8FB', '#3A3A3A', '#232342', '#E6E2D6', '#C9A24E'),
    'diamond_katana': Katana('#63D9D0', '#E6FFFD', '#C9A040', '#1B3566', '#DDF6FF', '#E8C04A'),
    'netherite_katana': Katana('#5E555A', '#FF9A80', '#4E1010', '#151515', '#9E2A2A', '#FF5A3A'),
    'dragonfang': Katana('#3A2652', '#E6B8FF', '#5A1E92', '#100A1A', '#B04DF0', '#F2C9FF', glow_hamon=True),
}

FRAMES = 12
def animated(name, spec):
    frames = [render(spec)]
    for k in range(1, FRAMES):
        frames.append(render(spec, shine=-8 + (L + 16) * (k - 1) / (FRAMES - 2)))
    strip = Image.new('RGBA', (S, S * FRAMES))
    for i, f in enumerate(frames): strip.paste(f, (0, i * S))
    strip.save(os.path.join(TEX, name + '.png'))
    meta = {"animation": {"frametime": 1, "interpolate": False,
                          "frames": [{"index": 0, "time": 70}] + list(range(1, FRAMES))}}
    with open(os.path.join(TEX, name + '.png.mcmeta'), 'w') as fh: json.dump(meta, fh, indent=1)
    return frames[0]

firsts = {}
for name, spec in BLADES.items():
    firsts[name] = animated(name, spec)

# twin katanas: two blades crossed (shown in the inventory, on the ground and in item frames)
for base in ('iron_katana', 'diamond_katana', 'netherite_katana', 'dragonfang'):
    a = firsts[base]
    b = a.transpose(Image.FLIP_LEFT_RIGHT)
    twin = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    twin.alpha_composite(b, (0, 0)); twin.alpha_composite(a, (0, 0))
    twin.save(os.path.join(TEX, 'twin_' + base + '_icon.png'))
print('blades written')
