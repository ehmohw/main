"""Wraithfire Emma in each battle style's colour (3.2p): her real model, as the server placed her parts
(tools/bots/snap_emma.js -> emma_wf_parts.json), with each style's particles drawn where phase130 puts them:
her armour in the style's own set (ew1_/ew2_/ew3_), the aura ring (8 points, 0.8 out, 1.1 up) and its drift (4 a second, 1.5 up), plus a strike's burst on a target in front.
Particles are drawn as small cubes of the dust's colour, at its size. Writes emma_styles_32p.png beside this file."""
import json, math, os, random, sys
here = os.path.dirname(os.path.abspath(__file__)); sys.path[:0] = [os.path.join(here, '..'), os.path.join(here, '..', '..')]
from render import Scene
from PIL import Image, ImageDraw, ImageFont
import phase130 as P130

RP = os.path.join(here, '..', '..', 'out_p2', 'BlackMarket_RP')
snap = json.load(open(os.path.join(here, 'emma_wf_parts.json')))
FONT = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
hexc = lambda rgb: '#%02x%02x%02x' % tuple(int(round(v * 255)) for v in rgb)


def scene(st, burst):
    s = Scene(rp=RP)
    for k, p in snap['parts'].items():
        mid = p['model'].replace('bm:', 'bm:item/')
        if k in P130.WPARTS: mid = mid.replace('/ew_', '/ew%d_' % st['n'])        # (3.2p: her armour in the style's colour)
        s.display(mid, pos=p['pos'], yaw=p['rot'][0], pitch=p['rot'][1], translation=p['translation'] or (0, 0, 0),
                  scale=p['scale'], left=p['left'], right=p['right'])
    rnd = random.Random(7); col = hexc(st['rgb'])
    dot = lambda x, y, z, r: s.solid((x - r, y - r, z - r), (x + r, y + r, z + r), col)
    for j in range(8):                                               # the ring (dust 1.1)
        a = math.radians(45 * j); dot(0.8 * math.cos(a), 1.1, 0.8 * math.sin(a), 0.055)
    for _ in range(4 * 3):                                           # its drift, three seconds' worth (dust 0.9)
        dot(rnd.gauss(0, 0.35), 1.5 + rnd.gauss(0, 0.45), rnd.gauss(0, 0.35), 0.045)
    if burst:                                                        # a strike: its burst on a foe 2.2 in front of her
        for _ in range(24):
            dot(rnd.gauss(0, st['sr'] * 0.3 * 0.5), 1 + rnd.gauss(0, 0.4 * 0.5), -2.2 + rnd.gauss(0, st['sr'] * 0.3 * 0.5), 0.07)
    return s


cols = []
for n, st in P130.STYLES.items():
    st = dict(st, n=n)
    a = scene(st, False).render((180, 8), size=360, span=3.0, center=(0, 1.5, 0))
    b = scene(st, True).render((215, 22), size=360, span=4.6, center=(0, 1.3, -1.0))
    col = Image.new('RGB', (360, 800), (24, 24, 28)); col.paste(a, (0, 0)); col.paste(b, (0, 360))
    d = ImageDraw.Draw(col); f = ImageFont.truetype(FONT, 22); g = ImageFont.truetype(FONT.replace('-Bold', ''), 15)
    d.text((14, 752), '⚔ Style: ', font=f, fill=(170, 170, 170), anchor='ls'); w = d.textlength('⚔ Style: ', font=f)
    d.text((14 + w, 752), st['name'], font=f, fill=st['col'], anchor='ls')
    d.text((14, 782), f"menu {st['col']}   particles {hexc(st['rgb'])}", font=g, fill=(140, 140, 140), anchor='ls')
    cols.append(col)
out = Image.new('RGB', (360 * 3 + 16, 800), (24, 24, 28))
for i, c in enumerate(cols): out.paste(c, (i * 368, 0))
p = os.path.join(here, 'emma_styles_32p.png'); out.save(p); print(p)
