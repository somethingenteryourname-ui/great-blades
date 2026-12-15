"""Generates every texture of the mod (pixel-art blades, runes, effect sprites, icon). Run: python3 tools/gen_textures.py"""
import math, os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'greatblades')
TEX = os.path.join(ROOT, 'textures', 'item')
os.makedirs(TEX, exist_ok=True)

def hexc(h, a=255):
    h = h.lstrip('#'); return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)

def mix(c1, c2, f):
    return tuple(int(round(c1[i] + (c2[i] - c1[i]) * f)) for i in range(4))

# ------------------------------------------------------------------ blades (32x32 pixel art)
S = 32
P0 = np.array([2.6, 29.4])           # pommel end (image coords, y down)
P1 = np.array([29.6, 2.4])           # tip
D = (P1 - P0) / np.linalg.norm(P1 - P0)
N = np.array([D[1] * -1, D[0]]) * -1  # perpendicular (points down-right)
L = np.linalg.norm(P1 - P0)

def uv(x, y):
    p = np.array([x + 0.5, y + 0.5]) - P0
    return float(p @ D), float(p @ N)

def blade_texture(spec):
    img = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    px = img.load()
    shape = {}
    for y in range(S):
        for x in range(S):
            u, v = uv(x, y)
            c = spec(u, v)
            if c is not None:
                shape[(x, y)] = c
    for (x, y), c in shape.items():
        px[x, y] = c
    # dark outline around the whole shape
    out = spec.outline
    for y in range(S):
        for x in range(S):
            if (x, y) in shape: continue
            n = sum(((x + dx, y + dy) in shape) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if n > 0:
                px[x, y] = out
    return img

class Greatsword:
    def __init__(self, blade, mid, dark, edge, outline, guard, guard_dark, grip, grip_dark, pommel, glow=None, width=3.1, spikes=False):
        self.blade, self.mid, self.dark, self.edge = hexc(blade), hexc(mid), hexc(dark), hexc(edge)
        self.outline = hexc(outline)
        self.guard, self.guard_dark = hexc(guard), hexc(guard_dark)
        self.grip, self.grip_dark, self.pommel = hexc(grip), hexc(grip_dark), hexc(pommel)
        self.glow = hexc(glow) if glow else None
        self.width = width
        self.spikes = spikes

    def __call__(self, u, v):
        if u < -0.4: return None
        if u < 2.4:                                   # pommel
            if abs(v) < 1.7: return self.pommel if v < 0.3 else self.guard_dark
            return None
        if u < 8.2:                                   # wrapped grip
            if abs(v) < 1.05:
                return self.grip if (int(u * 1.4) % 2 == 0) else self.grip_dark
            return None
        if u < 10.2:                                  # crossguard
            reach = 5.2 if not self.spikes else 5.8
            if abs(v) < reach - (0.9 if self.spikes and u > 9.4 else 0):
                if self.spikes and abs(v) > 4.6 and u < 9.0: return None
                return self.guard if v < 0 else self.guard_dark
            return None
        if u < 11.4:                                  # ricasso
            if abs(v) < self.width * 0.85: return self.mid
            return None
        # blade: wide, tapering to a point over the last part
        tip_len = 7.5
        hw = self.width if u < L - tip_len else self.width * max(0.0, (L - u) / tip_len)
        if u > L - 0.2 or abs(v) > hw + 0.15: return None
        if self.glow is not None:
            # molten core: a glowing crack line running up the blade
            wob = math.sin(u * 1.3) * 0.6
            if abs(v - wob) < 0.55 and u < L - 3: return self.glow
            if abs(v) > hw - 0.75: return self.edge
            return self.mid if v < 0 else self.dark
        if abs(v) < 0.45 and u < L - tip_len + 2: return self.dark       # fuller
        if v < -hw + 0.9: return self.edge                             # bright edge (light side)
        if v > hw - 0.9: return self.mid                               # shaded edge
        return self.blade if v < 0 else self.mid

class Katana:
    def __init__(self, blade, mid, dark, hamon, outline, tsuba, tsuba_dark, grip, grip_dark, accent):
        self.blade, self.mid, self.dark, self.hamon = hexc(blade), hexc(mid), hexc(dark), hexc(hamon)
        self.outline = hexc(outline)
        self.tsuba, self.tsuba_dark = hexc(tsuba), hexc(tsuba_dark)
        self.grip, self.grip_dark, self.accent = hexc(grip), hexc(grip_dark), hexc(accent)

    def curve(self, u):
        # gentle katana curve (sori): the blade bows toward the spine
        f = max(0.0, (u - 11.0) / (L - 11.0))
        return -1.6 * f * f

    def __call__(self, u, v):
        if u < -0.3: return None
        if u < 1.2:                                   # kashira (cap)
            return self.accent if abs(v) < 1.1 else None
        if u < 9.2:                                   # diamond wrapped grip (tsuka-ito)
            if abs(v) < 1.05:
                k = (int(u * 1.6) + (1 if v > 0 else 0)) % 2
                return self.grip if k == 0 else self.grip_dark
            return None
        if u < 10.5:                                  # round tsuba
            if abs(v) < 2.6: return self.tsuba if abs(v) < 1.9 else self.tsuba_dark
            return None
        if u < 11.4:                                  # habaki (blade collar)
            return self.accent if abs(v) < 1.0 else None
        c = self.curve(u)
        vv = v - c
        tip_len = 4.0
        hw = 1.15 if u < L - tip_len else 1.15 * max(0.0, (L - u) / tip_len) + 0.15
        if u > L - 0.1 or abs(vv) > hw: return None
        # cutting edge on the +v side, spine on the -v side, wavy hamon line between
        ham = 0.15 + 0.35 * math.sin(u * 1.7)
        if vv > ham: return self.hamon if vv < ham + 0.5 else self.blade
        if vv < -hw + 0.6: return self.dark
        return self.mid

BLADES = {
    'iron_greatsword': Greatsword('#F2F6F8', '#C3CDD5', '#8A96A0', '#FFFFFF', '#2E3338', '#A7B0B8', '#6E7780', '#6B4528', '#4A2E18', '#C9D1D7'),
    'diamond_greatsword': Greatsword('#C8FFFB', '#4DE8DC', '#1FA9A0', '#F0FFFE', '#0C3E3B', '#F0C64E', '#B48A1E', '#3D2A5A', '#271A3C', '#4DE8DC'),
    'netherite_greatsword': Greatsword('#8E8189', '#5E5359', '#3B3236', '#FF6A4A', '#140F11', '#4A3F45', '#2A2226', '#2A1414', '#160A0A', '#FF4A3A'),
    'titans_cleaver': Greatsword('#5A4A45', '#3E322F', '#2A211F', '#FFB347', '#120B09', '#E0A030', '#8A5A10', '#3A1A0A', '#200C04', '#FFE066', glow='#FFE066', width=3.8, spikes=True),
    'iron_katana': Katana('#F4F8FA', '#C6D0D8', '#8994A0', '#FFFFFF', '#262B30', '#3A3A3A', '#1E1E1E', '#2B2B4A', '#E8E8F0', '#C8A050'),
    'diamond_katana': Katana('#D6FFFC', '#5AE6DA', '#1E9C94', '#FFFFFF', '#0B3A37', '#E8C04A', '#A8801A', '#1E3A6A', '#D8F4FF', '#E8C04A'),
    'netherite_katana': Katana('#9A8D95', '#62565D', '#3A3035', '#FF7A5A', '#120D0F', '#5A1010', '#2E0808', '#151515', '#B02020', '#FF4A3A'),
    'dragonfang': Katana('#B48CFF', '#3A2452', '#24163A', '#F2C9FF', '#0C0614', '#7A2BC0', '#3E1266', '#120A1E', '#C04DFF', '#F2C9FF'),
}

for name, spec in BLADES.items():
    blade_texture(spec).save(os.path.join(TEX, name + '.png'))

# ------------------------------------------------------------------ runes (16x16)
def rune(name, glyph_color, glyph):
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    stone, stone_d, stone_l, out = hexc('#6A6470'), hexc('#4A4550'), hexc('#8C8694'), hexc('#1E1B22')
    for y in range(16):
        for x in range(16):
            inside = 2 <= x <= 13 and 1 <= y <= 14 and not ((x in (2, 13)) and (y in (1, 14)))
            if inside:
                c = stone
                if x == 3 or y == 2: c = stone_l
                if x == 12 or y == 13: c = stone_d
                if (x * 7 + y * 3) % 11 == 0: c = stone_d
                px[x, y] = c
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0:
                if any(0 <= x + dx < 16 and 0 <= y + dy < 16 and px[x + dx, y + dy][3] > 0 and px[x + dx, y + dy] != out
                       for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                    px[x, y] = out
    if glyph_color:
        g = hexc(glyph_color)
        gl = mix(g, (255, 255, 255, 255), 0.55)
        for (x, y) in glyph:
            px[x, y] = gl if (x + y) % 3 == 0 else g
    img.save(os.path.join(TEX, name + '.png'))

rune('rune_stone', None, [])
rune('rune_of_the_titan', '#FFB347', [(7, 4), (8, 4), (6, 5), (9, 5), (7, 6), (8, 6), (7, 7), (8, 7), (7, 8), (8, 8), (5, 9), (6, 9), (7, 9), (8, 9), (9, 9), (10, 9), (7, 10), (8, 10), (7, 11), (8, 11)])
rune('rune_of_rending', '#FF5A5A', [(5, 4), (6, 5), (7, 6), (8, 7), (9, 8), (10, 9), (10, 10), (9, 11), (6, 8), (5, 9), (5, 10), (6, 11), (8, 9), (7, 10)])
rune('rune_of_tempest', '#7FE3FF', [(5, 5), (6, 4), (7, 4), (8, 5), (9, 6), (10, 7), (5, 8), (6, 8), (7, 8), (8, 8), (9, 8), (10, 8), (5, 11), (6, 11), (7, 10), (8, 10), (9, 11), (10, 11)])
rune('rune_of_aftershock', '#C7A6FF', [(7, 4), (8, 4), (5, 6), (10, 6), (4, 8), (11, 8), (5, 10), (10, 10), (7, 12), (8, 12), (7, 7), (8, 7), (7, 8), (8, 8), (6, 8), (9, 8)])

# ------------------------------------------------------------------ effect sprites (128x128, white, tinted in game)
R = 128
yy, xx = np.mgrid[0:R, 0:R].astype(np.float64) + 0.5

def save_gray(name, alpha):
    a = np.clip(alpha, 0, 1)
    rgba = np.zeros((R, R, 4), np.uint8)
    rgba[..., 0:3] = 255
    rgba[..., 3] = (a * 255).astype(np.uint8)
    Image.fromarray(rgba, 'RGBA').save(os.path.join(TEX, name + '.png'))

def crescent(width_px, soft, thin):
    # arc of a circle: center (64, 72), radius 68; tip at top (y=4), ends near the sides
    cx, cy, r = 64.0, 72.0, 68.0
    d = np.sqrt((xx - cx) ** 2 + (yy - cy) ** 2)
    ang = np.arctan2(xx - cx, -(yy - cy))          # 0 at the top
    half = math.radians(70)
    along = np.clip(1 - np.abs(ang) / half, 0, 1)   # 1 in the middle, 0 at the ends
    thick = width_px * (along ** 0.7) * thin
    # crescent: thick in the middle on the inside of the arc, sharp ends
    off = d - r
    inside = np.where(off < 0, -off / np.maximum(thick, 1e-3), off / max(1.5, soft * 0.35))
    a = np.exp(-(inside ** 2) * (2.2 if soft < 6 else 1.2))
    a *= np.clip((half - np.abs(ang)) / 0.25, 0, 1)
    return a

save_gray('fx_slash_glow', crescent(30, 10, 1.0) * 0.85)
save_gray('fx_slash_core', np.clip(crescent(11, 2, 1.0) * 1.3, 0, 1))

def xslash(width_px, thin):
    out = np.zeros((R, R))
    for sgn in (1, -1):
        # a thin tapered slash along the diagonal
        ux = (xx - 64) / 64.0
        uy = (yy - 64) / 64.0
        t = (ux + sgn * uy) / math.sqrt(2)          # along
        n = (ux - sgn * uy) / math.sqrt(2)          # across
        taper = np.clip(1 - np.abs(t) / 0.95, 0, 1) ** 0.8
        w = width_px / 64.0 * taper * thin + 1e-3
        out = np.maximum(out, np.exp(-(n / w) ** 2 * 2.0) * (taper > 0))
    return out

save_gray('fx_xslash_glow', xslash(9, 1.0) * 0.85)
save_gray('fx_xslash_core', np.clip(xslash(3, 1.0) * 1.3, 0, 1))

rng = np.random.default_rng(7)
def crack(width_px):
    # a jagged crack running from bottom to top, with a few branches
    pts = []
    x = 64.0
    for i in range(17):
        y = 128 - i * 8.0
        pts.append((x, y))
        x = 64 + rng.uniform(-9, 9)
    def seg_dist(ax, ay, bx, by):
        px_, py_ = xx - ax, yy - ay
        vx, vy = bx - ax, by - ay
        t = np.clip((px_ * vx + py_ * vy) / (vx * vx + vy * vy), 0, 1)
        return np.sqrt((px_ - t * vx) ** 2 + (py_ - t * vy) ** 2)
    d = np.full((R, R), 1e9)
    for (a, b) in zip(pts, pts[1:]):
        d = np.minimum(d, seg_dist(a[0], a[1], b[0], b[1]))
    for k in (4, 9, 13):
        ax, ay = pts[k]
        bx, by = ax + rng.choice([-1, 1]) * rng.uniform(16, 26), ay - rng.uniform(6, 14)
        d = np.minimum(d, seg_dist(ax, ay, bx, by) * 1.6)
    fade = np.clip(np.minimum(yy, 128 - yy) / 14.0, 0, 1)
    return np.exp(-(d / width_px) ** 2) * fade

rng = np.random.default_rng(7); save_gray('fx_crack_glow', crack(7.0) * 0.8)
rng = np.random.default_rng(7); save_gray('fx_crack_core', np.clip(crack(2.2) * 1.4, 0, 1))

d = np.sqrt((xx - 64) ** 2 + (yy - 64) ** 2)
save_gray('fx_ring_glow', np.exp(-((d - 56) / 6.0) ** 2) * 0.85)
save_gray('fx_ring_core', np.clip(np.exp(-((d - 57) / 2.0) ** 2) * 1.2, 0, 1))
ang = np.arctan2(yy - 64, xx - 64)
rays = (np.abs(np.cos(ang * 4)) ** 24) * np.exp(-d / 40.0)
save_gray('fx_flare_glow', np.exp(-(d / 30.0) ** 2) * 0.9 + rays * 0.5)
save_gray('fx_flare_core', np.clip(np.exp(-(d / 9.0) ** 2) * 1.3 + rays * 0.6, 0, 1))

# ------------------------------------------------------------------ mod icon (128x128): a greatsword and katana crossed
icon = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
gs = blade_texture(BLADES['titans_cleaver']).resize((112, 112), Image.NEAREST)
kt = blade_texture(BLADES['dragonfang']).resize((112, 112), Image.NEAREST).transpose(Image.FLIP_LEFT_RIGHT)
icon.alpha_composite(kt, (8, 8))
icon.alpha_composite(gs, (8, 8))
os.makedirs(os.path.join(ROOT), exist_ok=True)
icon.save(os.path.join(ROOT, 'icon.png'))
print('textures written to', os.path.abspath(TEX))
