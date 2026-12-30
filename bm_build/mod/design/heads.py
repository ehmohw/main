"""The companion mod's follower head icons, 32 x 32, from each follower's chibi doll (doll_<who>; Emma's own: emma3d).
Each is framed BY HAND (CROP), read off every doll rendered whole: top and bottom of the head as a share of the doll's height,
the head's middle as a share of its width, and which side shows its face (VIEW). A doll that IS a head (a bubble, a cake, a pumpkin)
keeps all of itself. python3 mod/design/heads.py <out dir> [size]  (from bm_build/, after gen_rp.py --phase2)"""
import sys, os, numpy as np
sys.path.insert(0, 'tools'); sys.path.insert(0, '.')
from PIL import Image, ImageFilter
import render as R

RP = 'out_p2/BlackMarket_RP'
MODEL = {'trivyrn': 'tw_hs', 'knight': 'hk_hollow_head', 'stalker': 'st_head', 'emma': 'em_head', 'vivi': 'vv_head', 'dragon': 'dmzo_head'}          # (6.4b, the owner: "Emma's UI portrait doesn't match her face much anymore": it was a doll from years ago. Her own head, as she wears it)
VIEW = {'pxemma': 'back', 'pxcecil': 'back', 'pxleo': 'back', 'rex': (90, 10)}            # (their faces are on the other side)
# who: (top, bottom, middle across) - shares of the whole doll's height and width
CROP = {
    'apo': (0, .55, .5), 'ashur': (0, .52, .5), 'ava': (0, .52, .5), 'batty': (0, .62, .5), 'bender': (0, .66, .5), 'bloo': (0, .52, .5),
    'bones': (0, 1, .5), 'cairn': (.04, .62, .5), 'cake': (0, 1, .5), 'capshun': (0, .45, .5), 'cecil': (0, .62, .56), 'celi': (0, .52, .55),
    'chef': (0, .62, .5), 'count': (0, .85, .5), 'cursor': (0, 1, .5), 'demo': (.04, .48, .38), 'dennis': (0, .52, .5), 'don': (0, .42, .5),
    'dragon': (0, 1, .5), 'dryad': (0, .58, .5), 'eggbert': (0, .75, .5), 'emma': (0, .8, .4), 'eraser': (0, .75, .5), 'ferro': (0, 1, .5),
    'fishy': (0, .6, .5), 'frog': (0, .6, .5), 'gdoodle': (0, .6, .5), 'gem': (.3, .99, .5), 'glitch': (.04, .75, .5), 'henry': (0, .7, .5),
    'inkblot': (0, 1, .5), 'keeper': (0, .5, .5), 'kettle': (0, .48, .5), 'knight': (0, 1, .5), 'kw': (0, .5, .5), 'lantern': (0, .85, .5),
    'leo': (0, .4, .5), 'lightbringer': (0, .5, .5), 'mimic': (0, .6, .5), 'mireling': (0, .6, .5), 'neighbor': (0, .6, .5), 'nia': (0, .68, .5),
    'omega': (0, .6, .5), 'pearl': (0, .52, .5), 'pearlq': (0, .55, .48), 'pistachio': (0, .6, .5), 'pxcecil': (.08, .6, .5), 'pxemma': (0, .45, .5),
    'pxleo': (0, .4, .5), 'ratking': (0, .5, .5), 'rex': (0, .6, .22), 'rufus': (0, .55, .5), 'sapling': (.12, .8, .5), 'sky': (0, .62, .3),
    'sovereign': (0, .55, .5), 'spawner': (0, 1, .5), 'speech': (0, .85, .5), 'stalker': (0, 1, .5), 'talus': (0, .55, .5), 'trivyrn': (0, 1, .5),
    'emerson': (0, .52, .5), 'axel': (0, .52, .5), 'gameboy': (0, .8, .5), 'aristo': (0, .5, .5), 'axiom': (0, .9, .5), 'patch': (0, .6, .5), 'allie': (0, .52, .5), 'vivi': (.06, .84, .5), 'steve': (0, .5, .5), 'fract': (.2, .8, .5), 'galax': (0, .84, .53),
    'tul': (0, .52, .5), 'vexis': (0, .5, .5), 'wil': (0, .45, .5), 'zib': (0, .55, .5),
}
BG = np.array([0.78, 0.86, 0.95]) * 255
GRID = [np.array(c, np.float32) * 255 for c in ([0.55, 0.62, 0.55], [0.2, 0.5, 0.2])]


PARTS = {'gem': ('cg_body_a', 'cg_head_a')}      # (the Gem wears the owner's art skin by default: its icon is that, not its plain doll)


def whole(who):
    """the doll rendered whole, cropped to itself: (rgb array, mask)"""
    s = R.Scene(RP)
    for mid in PARTS.get(who, (MODEL.get(who, f'doll_{who}'),)):
        s.display(f'bm:item/{mid}', pos=(0, 0, 0))
    im = s.render(VIEW.get(who, 'front'), size=640, span=2.6, center=(0, 0.4, 0))
    a = np.asarray(im if not isinstance(im, Image.Image) else im.convert('RGB')).astype(np.float32)
    if a.max() <= 1.0: a = a * 255
    a = a[..., :3]
    m = np.abs(a - BG).sum(-1) > 12
    for g in GRID: m &= ~(np.abs(a - g).sum(-1) < 3)
    ys, xs = np.where(m)
    y0, y1, x0, x1 = ys.min(), ys.max() + 1, xs.min(), xs.max() + 1
    return a[y0:y1, x0:x1], m[y0:y1, x0:x1]


def icon(who, size=32):
    a, m = whole(who)
    t, b, cxs = CROP[who]
    H, W = m.shape
    y0, y1 = int(t * H), max(int(t * H) + 4, int(b * H))
    m = m.copy(); m[y1:] = False; m[:y0] = False
    cols = np.where(m.any(0))[0]
    side = max(y1 - y0, 4) if b < 1 else max(H, cols.max() - cols.min() + 1)
    if b >= 1: y0 = 0
    cx = int(cxs * W) if b < 1 else (cols.min() + cols.max()) // 2
    side = int(side * 1.06) + 2
    x0 = cx - side // 2; yc0 = (y0 + y1) // 2 - side // 2 if b < 1 else (H - side) // 2
    rgba = Image.fromarray(np.dstack([a, m * 255]).astype('uint8'), 'RGBA')
    canvas = Image.new('RGBA', (side, side)); canvas.alpha_composite(rgba, (-x0, -yc0))
    img = canvas.resize((size - 2, size - 2), Image.NEAREST)
    out = Image.new('RGBA', (size, size)); out.alpha_composite(img, (1, 1))
    al = out.split()[3].point(lambda v: 255 if v > 0 else 0)
    ring = Image.new('RGBA', (size, size), (0, 0, 0, 255)); ring.putalpha(al.filter(ImageFilter.MaxFilter(3)))
    ring.alpha_composite(out)
    return ring


def chaos(size=32):
    """7.1, the owner: "The Gem Of Chaos's icon isn't actually its head": the middle of the real one, with the eye in it"""
    s = R.Scene(RP); s.display('bm:item/cx_figurine', pos=(0, 0, 0)); im = s.render('front', size=960, span=2.6, center=(0, 0, 0))
    a = np.asarray(im if not isinstance(im, Image.Image) else im.convert('RGB')).astype(np.float32); a = a * 255 if a.max() <= 1.0 else a; a = a[..., :3]
    m = np.abs(a - BG).sum(-1) > 12
    for g in GRID: m &= ~(np.abs(a - g).sum(-1) < 3)
    ys, xs = np.where(m); H = ys.max() - ys.min(); cy = ys.min() + int(H * .505); cx = (xs.min() + xs.max()) // 2; r = int(H * .185)
    c = np.dstack([(a * 1.5).clip(0, 255), m * 255]).astype('uint8')[cy - r:cy + r, cx - r:cx + r]; t = Image.fromarray(c, 'RGBA').resize((size - 2, size - 2), Image.BOX); t.putalpha(t.split()[3].point(lambda v: 255 if v > 127 else 0))
    e = Image.open(f'{RP}/assets/bm/textures/item/cx_eye_calm.png').convert('RGBA') if os.path.exists(f'{RP}/assets/bm/textures/item/cx_eye_calm.png') else None
    out = Image.new('RGBA', (size, size)); out.alpha_composite(t, (1, 1)); ring = Image.new('RGBA', (size, size), (0, 0, 0, 255)); ring.putalpha(out.split()[3].filter(ImageFilter.MaxFilter(3))); ring.alpha_composite(out); return ring


if __name__ == '__main__':
    out, size = sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 32
    os.makedirs(out, exist_ok=True)
    for w in CROP:
        if w != 'emma' and not os.path.exists(f'{RP}/assets/bm/models/item/doll_{w}.json'): print('no doll:', w); continue
        icon(w, size).save(os.path.join(out, f'{w}.png'))
    print(len(CROP), 'heads')
