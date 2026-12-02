"""Menu mockups for the companion mod (cel-shaded, to match the owner's art). python3 mod/design/mockup.py <heads dir> <out dir>"""
import sys, os, math, random
from PIL import Image, ImageDraw, ImageFont, ImageFilter

HEADS, OUT = sys.argv[1], sys.argv[2]
os.makedirs(OUT, exist_ok=True)
FD = '/usr/share/fonts/opentype/inter/'
def font(name, size): return ImageFont.truetype(FD + name, size)
F_TITLE = font('InterDisplay-Black.otf', 44) if os.path.exists(FD + 'InterDisplay-Black.otf') else font('Inter-ExtraBold.otf', 44)
F_BTN = font('Inter-ExtraBold.otf', 24)
F_SMALL = font('InterDisplay-Bold.otf', 18)
F_TINY = font('InterDisplay-Bold.otf', 15)
F_ICON = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 24)   # (Inter has no symbols)
INK = (28, 22, 54)            # the outline: deep indigo, as the drawing's darkest
PAPER = (252, 249, 255)
S = 2                         # (drawn at 2x, as a GUI scale of 2 shows it)


def hexc(h): h = h.lstrip('#'); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def shade(c, k): return tuple(max(0, min(255, int(v * k))) for v in c)
def tint(c, k): return tuple(int(v + (255 - v) * k) for v in c)


def backdrop(w, h):
    """a dimmed game behind: a night gradient, soft blobs of light"""
    im = Image.new('RGB', (w, h))
    d = ImageDraw.Draw(im)
    for y in range(h):
        t = y / h
        d.line([(0, y), (w, y)], fill=(int(36 + 30 * t), int(44 + 26 * t), int(78 + 20 * t)))
    blob = Image.new('L', (w, h), 0); bd = ImageDraw.Draw(blob)
    rnd = random.Random(3)
    for _ in range(9):
        x, y, r = rnd.randint(0, w), rnd.randint(0, h), rnd.randint(60, 180)
        bd.ellipse((x - r, y - r, x + r, y + r), fill=rnd.randint(30, 70))
    blob = blob.filter(ImageFilter.GaussianBlur(60))
    im = Image.composite(Image.new('RGB', (w, h), (120, 140, 210)), im, blob)
    return im.convert('RGBA')


def panel(im, box, col, r=28, title_h=0):
    """a card: paper, a hard cel shadow band at its foot, a thick ink outline, a thin white rim inside"""
    x0, y0, x1, y1 = box
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((x0 + 8, y0 + 10, x1 + 8, y1 + 10), r, fill=(14, 10, 30, 150))          # (its drop shadow, hard)
    d.rounded_rectangle(box, r, fill=INK)
    d.rounded_rectangle((x0 + 5, y0 + 5, x1 - 5, y1 - 5), r - 5, fill=PAPER)
    band = Image.new('L', im.size, 0); ImageDraw.Draw(band).rounded_rectangle((x0 + 5, y0 + 5, x1 - 5, y1 - 5), r - 5, fill=255)
    cut = Image.new('L', im.size, 0); ImageDraw.Draw(cut).rectangle((x0, y1 - 42, x1, y1), fill=255)
    from PIL import ImageChops
    m = ImageChops.multiply(band, cut)
    im.paste(Image.new('RGBA', im.size, tint(col, 0.82) + (255,)), mask=m)                       # (the cel shadow band: the follower's colour, pale)
    if title_h:
        hb = Image.new('L', im.size, 0); ImageDraw.Draw(hb).rectangle((x0, y0, x1, y0 + title_h), fill=255)
        im.paste(Image.new('RGBA', im.size, col + (255,)), mask=ImageChops.multiply(band, hb))
        sh = Image.new('L', im.size, 0); ImageDraw.Draw(sh).rectangle((x0, y0 + title_h - 16, x1, y0 + title_h), fill=255)
        im.paste(Image.new('RGBA', im.size, shade(col, 0.82) + (255,)), mask=ImageChops.multiply(band, sh))
        d.line([(x0 + 5, y0 + title_h), (x1 - 5, y0 + title_h)], fill=INK, width=4)


def outlined(d, xy, text, f, fill, stroke=INK, sw=4, anchor='la'):
    d.text(xy, text, font=f, fill=fill, stroke_width=sw, stroke_fill=stroke, anchor=anchor)


def button(im, box, label, col, icon=None, quiet=False):
    """a pill: flat colour, a hard darker band along its foot (the cel shadow), an ink outline, a white glint"""
    x0, y0, x1, y1 = box
    d = ImageDraw.Draw(im)
    r = (y1 - y0) // 2
    base = tint(col, 0.55) if quiet else col
    d.rounded_rectangle(box, r, fill=INK)
    d.rounded_rectangle((x0 + 4, y0 + 4, x1 - 4, y1 - 4), r - 4, fill=base)
    m = Image.new('L', im.size, 0); ImageDraw.Draw(m).rounded_rectangle((x0 + 4, y0 + 4, x1 - 4, y1 - 4), r - 4, fill=255)
    c = Image.new('L', im.size, 0); ImageDraw.Draw(c).rectangle((x0, y0 + (y1 - y0) * 0.62, x1, y1), fill=255)
    from PIL import ImageChops
    im.paste(Image.new('RGBA', im.size, shade(base, 0.8) + (255,)), mask=ImageChops.multiply(m, c))
    d.rounded_rectangle((x0 + 16, y0 + 9, x0 + 46, y0 + 15), 3, fill=(255, 255, 255, 200))      # (a glint)
    tx = x0 + 22
    if icon:
        outlined(d, (tx, (y0 + y1) // 2), icon, F_ICON, (255, 255, 255), sw=3, anchor='lm'); tx += 34
    outlined(d, (tx, (y0 + y1) // 2 + 1), label, F_BTN, (255, 255, 255), sw=4, anchor='lm')


def head(name, size):
    p = os.path.join(HEADS, name + '.png')
    im = Image.open(p).convert('RGBA') if os.path.exists(p) else Image.new('RGBA', (128, 128))
    return im.resize((size, size), Image.NEAREST)


def badge(im, cx, cy, r, col, who, ring=True):
    """a round badge: the follower's colour, a hard cel shadow across its lower half, ink outline, the head on it"""
    d = ImageDraw.Draw(im)
    d.ellipse((cx - r - 6, cy - r - 6, cx + r + 6, cy + r + 6), fill=INK)
    d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=tint(col, 0.15))
    m = Image.new('L', im.size, 0); ImageDraw.Draw(m).ellipse((cx - r, cy - r, cx + r, cy + r), fill=255)
    c = Image.new('L', im.size, 0); ImageDraw.Draw(c).ellipse((cx - r * 1.3, cy - r * 0.25, cx + r * 1.1, cy + r * 1.9), fill=255)
    from PIL import ImageChops
    im.paste(Image.new('RGBA', im.size, shade(col, 0.8) + (255,)), mask=ImageChops.multiply(m, c))
    if ring: d.ellipse((cx - r + 6, cy - r + 6, cx + r - 6, cy + r - 6), outline=(255, 255, 255, 230), width=3)
    h = head(who, int(r * 1.55))
    im.alpha_composite(h, (cx - h.width // 2, cy - h.height // 2 - 2))


def sparkle(d, x, y, s, col=(255, 255, 255)):
    pts = [(x, y - s), (x + s * 0.25, y - s * 0.25), (x + s, y), (x + s * 0.25, y + s * 0.25), (x, y + s), (x - s * 0.25, y + s * 0.25), (x - s, y), (x - s * 0.25, y - s * 0.25)]
    d.polygon(pts, fill=INK); s2 = s * 0.7
    d.polygon([(x, y - s2), (x + s2 * 0.25, y - s2 * 0.25), (x + s2, y), (x + s2 * 0.25, y + s2 * 0.25), (x, y + s2), (x - s2 * 0.25, y + s2 * 0.25), (x - s2, y), (x - s2 * 0.25, y - s2 * 0.25)], fill=col)


def confetti(d, x, y, s, col, rot):
    pts = [(x + s * math.cos(rot + k * math.pi / 2), y + s * math.sin(rot + k * math.pi / 2)) for k in range(4)]
    d.polygon(pts, fill=INK); pts2 = [(x + (s - 3) * math.cos(rot + k * math.pi / 2), y + (s - 3) * math.sin(rot + k * math.pi / 2)) for k in range(4)]
    d.polygon(pts2, fill=col)


# ============================================================ 1. a follower's menu (the Gem of Creativity)
W, H = 1280, 800
im = backdrop(W, H)
d = ImageDraw.Draw(im)
GEM = hexc('#5ae0a0')
panel(im, (330, 150, 950, 700), GEM, title_h=120)
badge(im, 430, 190, 92, GEM, 'gem')
outlined(d, (540, 205), 'The Gem of Creativity', F_TITLE.font_variant(size=33), (255, 255, 255), sw=5, anchor='lm')
outlined(d, (542, 250), 'Out with you  ·  Art skin  ·  happy  c:', F_SMALL, (255, 255, 255), sw=3, anchor='lm')
for (x, y, s) in ((330, 118, 14), (372, 96, 9), (520, 112, 10), (905, 140, 12)): sparkle(d, x, y, s)
for i, (x, y, c) in enumerate(((470, 86, (236, 40, 24)), (500, 70, (30, 110, 236)), (530, 96, (246, 220, 30)), (395, 80, (40, 210, 40)), (450, 60, (150, 60, 230)))):
    confetti(d, x, y, 8, c, i * 0.7)
rows = [('Sit / follow', '◆', GEM, False), ('Send it home', '⌂', hexc('#ff8a7a'), False), ('Its ways', '✦', hexc('#7ab8ff'), False),
        ('Wardrobe', '♦', hexc('#ff9ad0'), False), ('Conjure a Buddie', '★', hexc('#ffd060'), False), ('Settings', '⚙', hexc('#b8b0d8'), True)]
for i, (lab, ic, col, q) in enumerate(rows):
    cx = 360 + (i % 2) * 300; cy = 300 + (i // 2) * 86
    button(im, (cx, cy, cx + 280, cy + 64), lab, col, ic, q)
button(im, (520, 612, 760, 668), 'Close', hexc('#9a94b8'), None, True)
outlined(d, (640, 735), 'Same buttons, same commands - the datapack\'s menu, drawn by the mod', F_SMALL, (230, 230, 255), sw=3, anchor='mm')
im.convert('RGB').save(os.path.join(OUT, '1_follower_menu.png'))

# ============================================================ 2. the favourites wheel
im = backdrop(W, H)
d = ImageDraw.Draw(im)
cx, cy, R = 640, 400, 250
d.ellipse((cx - R - 70, cy - R - 70, cx + R + 70, cy + R + 70), fill=(14, 10, 30, 120))
d.ellipse((cx - R - 58, cy - R - 58, cx + R + 58, cy + R + 58), outline=INK, width=8)
d.ellipse((cx - R - 52, cy - R - 52, cx + R + 52, cy + R + 52), outline=(255, 255, 255, 120), width=3)
FAV = [('gem', '#5ae0a0', 'The Gem of Creativity'), ('leo', '#5ab8e0', 'Leo'), ('cecil', '#b48cff', 'Cecil'), ('bender', '#e0a860', 'Bender'),
       ('ashur', '#ff7a2a', 'Ashur'), ('kw', '#ffe040', 'KillerWatt'), ('pistachio', '#7ae890', 'Pistachio'), ('celi', '#9ad8ff', 'Celi')]
OUTS = {'gem', 'leo', 'bender'}
SEL = 3
for i, (w, c, nm) in enumerate(FAV):
    a = -math.pi / 2 + i * 2 * math.pi / len(FAV)
    x, y = int(cx + R * math.cos(a)), int(cy + R * math.sin(a))
    rr = 70 if i == SEL else 56
    badge(im, x, y, rr, hexc(c), w)
    if w in OUTS:
        d.ellipse((x + rr * 0.55, y - rr * 0.95, x + rr * 0.55 + 30, y - rr * 0.95 + 30), fill=INK)
        d.ellipse((x + rr * 0.55 + 4, y - rr * 0.95 + 4, x + rr * 0.55 + 26, y - rr * 0.95 + 26), fill=(110, 230, 120))
    sparkle(d, x - rr * 0.8, y - rr * 0.8, 9, (255, 236, 120)) if i == SEL else None
# the middle: who's under the cursor, and what a click does
d.ellipse((cx - 120, cy - 120, cx + 120, cy + 120), fill=INK)
d.ellipse((cx - 114, cy - 114, cx + 114, cy + 114), fill=PAPER)
from PIL import ImageChops
m = Image.new('L', im.size, 0); ImageDraw.Draw(m).ellipse((cx - 114, cy - 114, cx + 114, cy + 114), fill=255)
c2 = Image.new('L', im.size, 0); ImageDraw.Draw(c2).rectangle((0, cy + 50, W, H), fill=255)
im.paste(Image.new('RGBA', im.size, tint(hexc('#e0a860'), 0.7) + (255,)), mask=ImageChops.multiply(m, c2))
outlined(d, (cx, cy - 50), 'Bender', F_TITLE.font_variant(size=34), hexc('#e0a860'), sw=5, anchor='mm')
outlined(d, (cx, cy - 12), 'out with you', F_TINY, (90, 200, 110), sw=0, anchor='mm')
button(im, (cx - 96, cy + 14, cx + 96, cy + 58), 'Send home', hexc('#ff8a7a'))
outlined(d, (cx, cy + 82), 'right-click: his menu', F_TINY, (90, 84, 120), sw=0, anchor='mm')
outlined(d, (cx, 40), 'FAVOURITES', F_TITLE.font_variant(size=30), (255, 255, 255), sw=5, anchor='mm')
outlined(d, (cx, 760), 'Hold [R]  ·  point at a friend  ·  let go to call or send home  ·  scroll: all followers', F_SMALL, (230, 230, 255), sw=3, anchor='mm')
d.text((cx + R + 90, cy - 10), '● out', font=F_SMALL, fill=(110, 230, 120))
im.convert('RGB').save(os.path.join(OUT, '2_favourites_wheel.png'))

# ============================================================ 3. a full house
im = backdrop(W, H)
d = ImageDraw.Draw(im)
OR = hexc('#ffb46a')
panel(im, (300, 160, 980, 690), OR, title_h=96)
outlined(d, (340, 208), 'A FULL HOUSE', F_TITLE.font_variant(size=40), (255, 255, 255), sw=5, anchor='lm')
outlined(d, (342, 250), '', F_SMALL, (255, 255, 255), sw=3, anchor='lm')
d.text((340, 280), 'Three followers are out. To call', font=F_BTN, fill=INK)
xw = 340 + d.textlength('Three followers are out. To call ', font=F_BTN)
outlined(d, (xw, 280), 'Celi', F_BTN, hexc('#9ad8ff'), sw=3)
d.text((xw + d.textlength('Celi', font=F_BTN) + 4, 280), ',', font=F_BTN, fill=INK)
d.text((340, 312), 'send one of them home:', font=F_BTN, fill=INK)
for i, (w, c, nm) in enumerate((('gem', '#5ae0a0', 'The Gem'), ('leo', '#5ab8e0', 'Leo'), ('bender', '#e0a860', 'Bender'))):
    x = 420 + i * 220
    badge(im, x, 420, 62, hexc(c), w)
    button(im, (x - 92, 500, x + 92, 552), 'Home', hexc(c), '⌂')
    outlined(d, (x, 576), nm, F_SMALL, INK, sw=0, anchor='mm')
button(im, (530, 604, 750, 656), 'Never mind', hexc('#9a94b8'), None, True)
badge(im, 930, 200, 52, hexc('#9ad8ff'), 'celi')
for (x, y, s) in ((880, 150, 10), (985, 150, 12), (990, 250, 8)): sparkle(d, x, y, s)
im.convert('RGB').save(os.path.join(OUT, '3_full_house.png'))
print('ok')
