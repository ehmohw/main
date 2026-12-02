"""Menu mockups for the companion mod - blocky, pixel by pixel, in Minecraft's own GUI language (its font, its button, its bevels),
coloured to match the owner's art. Drawn at the GUI's own pixel size and scaled up crisp (no smoothing).
python3 mod/design/pixel_mockup.py <mc assets dir> <head icons dir (32x32 each)> <out dir>"""
import sys, os, math
from PIL import Image

MC, HEADS, OUT = sys.argv[1], sys.argv[2], sys.argv[3]
os.makedirs(OUT, exist_ok=True)
W, H, UP = 427, 240, 3                     # (1280 x 720 at GUI scale 3)
BLACK = (0, 0, 0, 255)


def hexc(h): h = h.lstrip('#'); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def mul(c, k): return tuple(max(0, min(255, int(v * k))) for v in c[:3])
def lift(c, k): return tuple(int(v + (255 - v) * k) for v in c[:3])


# ---------------------------------------------------------------- Minecraft's font (ascii.png: 16 x 16 glyphs of 8 x 8)
FONT = Image.open(os.path.join(MC, 'textures/font/ascii.png')).convert('RGBA')
GW = {}
for code in range(256):
    gx, gy = (code % 16) * 8, (code // 16) * 8
    g = FONT.crop((gx, gy, gx + 8, gy + 8))
    a = g.split()[3]
    cols = [x for x in range(8) if any(a.getpixel((x, y)) for y in range(8))]
    GW[code] = (max(cols) + 1) if cols else 3


def text_w(s, bold=False):
    return sum((GW.get(ord(ch), 5) if ch != ' ' else 3) + 1 + (1 if bold else 0) for ch in s) - 1


def text(im, x, y, s, col, shadow=True, bold=False):
    def draw(x0, y0, c):
        cx = x0
        for ch in s:
            code = ord(ch) if ord(ch) < 256 else ord('?')
            if ch == ' ': cx += 4 + (1 if bold else 0); continue
            g = FONT.crop(((code % 16) * 8, (code // 16) * 8, (code % 16) * 8 + 8, (code // 16) * 8 + 8))
            tint = Image.new('RGBA', g.size, c + (255,)); tint.putalpha(g.split()[3])
            im.alpha_composite(tint, (cx, y0))
            if bold: im.alpha_composite(tint, (cx + 1, y0))
            cx += GW[code] + 1 + (1 if bold else 0)
    if shadow: draw(x + 1, y + 1, mul(col, 0.25))
    draw(x, y, col)


def text_c(im, cx, y, s, col, bold=False, shadow=True):
    text(im, cx - text_w(s, bold) // 2, y, s, col, shadow, bold)


# ---------------------------------------------------------------- blocks: a bevelled panel, a button (Minecraft's own, tinted)
def rect(im, x0, y0, x1, y1, col):
    im.paste(Image.new('RGBA', (x1 - x0, y1 - y0), col[:3] + (255,)), (x0, y0))


def panel(im, x0, y0, x1, y1, col, head_h=0):
    """a window: black outline (corners notched), a light rim top-left, a dark rim bottom-right, the body a pale tint of the
    follower's colour; a header band in the colour itself, bevelled the same way"""
    body = lift(col, 0.78)
    rect(im, x0 + 1, y0, x1 - 1, y0 + 1, BLACK); rect(im, x0 + 1, y1 - 1, x1 - 1, y1, BLACK)
    rect(im, x0, y0 + 1, x0 + 1, y1 - 1, BLACK); rect(im, x1 - 1, y0 + 1, x1, y1 - 1, BLACK)
    rect(im, x0 + 1, y0 + 1, x1 - 1, y1 - 1, body)
    rect(im, x0 + 1, y0 + 1, x1 - 2, y0 + 3, (255, 255, 255)); rect(im, x0 + 1, y0 + 1, x0 + 3, y1 - 2, (255, 255, 255))
    rect(im, x0 + 3, y1 - 3, x1 - 1, y1 - 1, mul(body, 0.62)); rect(im, x1 - 3, y0 + 3, x1 - 1, y1 - 1, mul(body, 0.62))
    if head_h:
        rect(im, x0 + 3, y0 + 3, x1 - 3, y0 + head_h, col)
        rect(im, x0 + 3, y0 + 3, x1 - 3, y0 + 4, lift(col, 0.45))
        rect(im, x0 + 3, y0 + head_h - 2, x1 - 3, y0 + head_h, mul(col, 0.7))
        rect(im, x0 + 3, y0 + head_h, x1 - 3, y0 + head_h + 1, BLACK)


BTN = Image.open(os.path.join(MC, 'textures/gui/sprites/widget/button.png')).convert('RGBA')
BTN_HI = Image.open(os.path.join(MC, 'textures/gui/sprites/widget/button_highlighted.png')).convert('RGBA') if os.path.exists(os.path.join(MC, 'textures/gui/sprites/widget/button_highlighted.png')) else BTN


def button(im, x, y, w, label, col, hover=False, icon=None):
    """Minecraft's own button (its bevel, its outline), stretched to w and tinted the follower's colour; the label in its font"""
    src = BTN_HI if hover else BTN
    b = Image.new('RGBA', (w, 20))
    b.paste(src.crop((0, 0, w - 3, 20)) if w <= 197 else src.crop((0, 0, 197, 20)).resize((w - 3, 20), Image.NEAREST), (0, 0))
    b.paste(src.crop((197, 0, 200, 20)), (w - 3, 0))
    px = b.load()
    for yy in range(20):
        for xx in range(w):
            r, g, bb, a = px[xx, yy]
            if a == 0: continue
            L = (r + g + bb) / 3 / 255
            c = tuple(int(col[i] * min(1.0, L * 1.55)) if L < 0.62 else int(col[i] + (255 - col[i]) * (L - 0.62) * 1.6) for i in range(3))
            px[xx, yy] = c + (a,)
    im.alpha_composite(b, (x, y))
    tx = x + w // 2 - text_w(label) // 2
    if icon is not None:
        tx = x + 22
        im.alpha_composite(icon, (x + 4, y + 2))
    text(im, tx, y + 6, label, (255, 255, 255) if not hover else (255, 255, 160))


def head(name, size=16):
    p = os.path.join(HEADS, name + '.png')
    im = Image.open(p).convert('RGBA') if os.path.exists(p) else Image.new('RGBA', (32, 32))
    return im.resize((size, size), Image.NEAREST) if im.size != (size, size) else im


def slot(im, cx, cy, r, col, who, selected=False, out=False):
    """a follower's place on the wheel: a stepped (pixel) round tile, black-outlined, their colour with a lighter top and a hard
    darker lower band, their head on it"""
    for yy in range(-r - 1, r + 2):
        for xx in range(-r - 1, r + 2):
            d = math.hypot(xx + 0.5, yy + 0.5)
            if d <= r + 1 and d > r: im.putpixel((cx + xx, cy + yy), BLACK)
            elif d <= r:
                c = col if yy < r * 0.35 else mul(col, 0.78)
                if yy < -r * 0.6: c = lift(col, 0.35)
                im.putpixel((cx + xx, cy + yy), c + (255,))
    if selected:
        for yy in range(-r - 3, r + 4):
            for xx in range(-r - 3, r + 4):
                d = math.hypot(xx + 0.5, yy + 0.5)
                if r + 2 < d <= r + 3: im.putpixel((cx + xx, cy + yy), (255, 255, 120, 255))
    h = head(who, 2 * r - 4 if r > 10 else 16)
    im.alpha_composite(h, (cx - h.width // 2, cy - h.height // 2))
    if out:
        rect(im, cx + r - 5, cy - r, cx + r + 1, cy - r + 6, BLACK); rect(im, cx + r - 4, cy - r + 1, cx + r, cy - r + 5, (90, 220, 90))


def backdrop():
    """the title panorama, dimmed - as a menu sits over the game"""
    p = os.path.join(MC, 'textures/gui/title/background/panorama_0.png')
    bg = Image.open(p).convert('RGBA').resize((W, int(W * 1.0)), Image.NEAREST).crop((0, 60, W, 60 + H))
    dim = Image.new('RGBA', (W, H), (16, 16, 28, 150))
    bg.alpha_composite(dim)
    return bg


def save(im, name):
    im.resize((W * UP, H * UP), Image.NEAREST).convert('RGB').save(os.path.join(OUT, name))


# ================================================================ 1. a follower's menu (the Gem of Creativity)
GEM = hexc('#5ae0a0')
im = backdrop()
x0, y0, x1, y1 = 98, 30, 330, 214
panel(im, x0, y0, x1, y1, GEM, head_h=34)
hd = head('gem', 32)
rect(im, x0 + 6, y0 + 4, x0 + 40, y0 + 38, BLACK); rect(im, x0 + 7, y0 + 5, x0 + 39, y0 + 37, lift(GEM, 0.55))
im.alpha_composite(hd, (x0 + 7, y0 + 5))
text(im, x0 + 46, y0 + 9, 'The Gem of Creativity', (255, 255, 255), bold=True)
text(im, x0 + 46, y0 + 21, 'Out with you - happy c:', lift(GEM, 0.75))
rows = [('Sit / follow', GEM), ('Send it home', hexc('#ff8a7a')), ('Its ways', hexc('#7ab8ff')), ('Wardrobe', hexc('#ff9ad0')),
        ('Conjure a Buddie', hexc('#ffd060')), ('Settings', hexc('#a8a0c8'))]
for i, (lab, col) in enumerate(rows):
    bx = x0 + 8 + (i % 2) * 110; by = y0 + 46 + (i // 2) * 24
    button(im, bx, by, 106, lab, col, hover=(i == 2))
button(im, x0 + 66, y1 - 30, 100, 'Close', (150, 146, 176))
text_c(im, W // 2, 226, 'Same buttons, same commands - the datapack\'s menu, drawn by the mod', (200, 200, 220))
save(im, 'pixel_1_follower_menu.png')

# ================================================================ 2. the favourites wheel
im = backdrop()
cx, cy, R = W // 2, 122, 78
FAV = [('gem', '#5ae0a0', 'The Gem of Creativity'), ('leo', '#5ab8e0', 'Leo'), ('cecil', '#b48cff', 'Cecil'), ('bender', '#e0a860', 'Bender'),
       ('ashur', '#ff7a2a', 'Ashur'), ('kw', '#ffe040', 'KillerWatt'), ('pistachio', '#7ae890', 'Pistachio'), ('emma', '#ff8ad8', 'Emma')]
OUTS = {'gem', 'leo', 'bender'}
SEL = 3
for yy in range(-R - 22, R + 23):                       # (the ring's shadowed backing: a pixel-stepped disc)
    for xx in range(-R - 22, R + 23):
        d = math.hypot(xx + 0.5, yy + 0.5)
        if d <= R + 22 and d > R - 22:
            im.putpixel((cx + xx, cy + yy), (0, 0, 0, 255) if d > R + 21 or d <= R - 21 else (24, 22, 40, 255))
for i, (w, c, nm) in enumerate(FAV):
    a = -math.pi / 2 + i * 2 * math.pi / len(FAV)
    slot(im, int(cx + R * math.cos(a)), int(cy + R * math.sin(a)), 18 if i == SEL else 15, hexc(c), w, i == SEL, w in OUTS)
panel(im, cx - 46, cy - 28, cx + 46, cy + 30, hexc('#e0a860'))
text_c(im, cx, cy - 22, 'Bender', (90, 54, 20), bold=True, shadow=False)
text_c(im, cx, cy - 11, 'out with you', (40, 140, 50), shadow=False)
button(im, cx - 38, cy + 2, 76, 'Send home', hexc('#ff8a7a'))
text_c(im, W // 2, 8, 'FAVOURITES', (255, 255, 255), bold=True)
text_c(im, W // 2, 226, 'Hold R - point - let go: call or send home - scroll: all', (200, 200, 220))
save(im, 'pixel_2_favourites_wheel.png')

# ================================================================ 3. a full house
OR = hexc('#ffb46a')
im = backdrop()
x0, y0, x1, y1 = 78, 36, 350, 210
panel(im, x0, y0, x1, y1, OR, head_h=20)
text(im, x0 + 8, y0 + 7, 'A FULL HOUSE', (255, 255, 255), bold=True)
text(im, x0 + 90, y0 + 7, '- three followers out', lift(OR, 0.6))
text(im, x0 + 10, y0 + 28, 'To call ', (60, 40, 20), shadow=False)
text(im, x0 + 10 + text_w('To call '), y0 + 28, 'Celi', hexc('#3a98d8'), shadow=False, bold=True)
text(im, x0 + 10 + text_w('To call ') + text_w('Celi', True), y0 + 28, ', send one of them home:', (60, 40, 20), shadow=False)
for i, (w, c, nm) in enumerate((('gem', '#5ae0a0', 'The Gem'), ('leo', '#5ab8e0', 'Leo'), ('bender', '#e0a860', 'Bender'))):
    bx = x0 + 14 + i * 86
    rect(im, bx + 20, y0 + 44, bx + 58, y0 + 82, BLACK); rect(im, bx + 21, y0 + 45, bx + 57, y0 + 81, lift(hexc(c), 0.45))
    im.alpha_composite(head(w, 32), (bx + 23, y0 + 47))
    button(im, bx, y0 + 88, 78, 'Send home', hexc(c))
    text_c(im, bx + 39, y0 + 112, nm, (60, 40, 20), shadow=False)
button(im, x0 + 86, y1 - 30, 100, 'Never mind', (150, 146, 176))
save(im, 'pixel_3_full_house.png')
print('ok')
