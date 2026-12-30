"""7.1: A TEXTURE, DRAWN AGAIN ON EMMA'S GRID. The owner: "pretty much all of the new follower outfits suffer from too high a pixel count instead of being consistent ... Emma's entire base model is a great example of pixel consistency".
Emma stands at about a hundred pixels to a block (tools/pixels.py measures anybody). `size(w, density, want)` is how big a texture should be to come out at that; `down(im, n)` draws it that size: its own colors, boiled down to a few, and each
new pixel is whichever of them there's most of there, unless there's a fair bit of something that stands out (a button, a stitch, a line of trim), which is what would be lost."""
import numpy as np
from PIL import Image
def size(w, dens, want=101): return min((w // k for k in (1, 2, 4, 8, 16) if w // k >= 8), key=lambda s: abs(np.log(dens * s / w / want)))      # (whole halves only: anything between breaks a line that's one pixel wide)
def _runs(m, need):
    """the parts of a mask that are lines: `need` pixels or more in a row, sideways (one-pixel gaps forgiven)"""
    o = np.zeros_like(m); g = m | (np.roll(m, 1, 1) & np.roll(m, -1, 1)); H, W = m.shape
    for y in range(H):
        x = 0
        while x < W:
            if not g[y, x]: x += 1; continue
            z = x
            while z < W and g[y, z]: z += 1
            if z - x >= need: o[y, x:z] = True
            x = z
    return o
def down(im, n, colors=8, stand=.3):
    im = im.convert('RGBA'); w, h = im.size; H = round(n * h / w); a = np.asarray(im); op = a[..., 3] > 127; k = w / n
    q = im.convert('RGB').quantize(colors, method=Image.Quantize.MEDIANCUT, dither=0, kmeans=4); idx = np.asarray(q).astype(int); p = q.getpalette()[:colors * 3]; pal = np.array(p + [0] * (colors * 3 - len(p))).reshape(-1, 3).astype(int)
    share = np.bincount(idx[op].ravel(), minlength=colors) / max(1, op.sum()); order = np.argsort(-share); to = np.arange(colors)
    for i, c in enumerate(order):                              # (shades of one thing count as the one thing, when it's a question of whether it's a line)
        for d in order[:i]:
            if to[d] == d and np.abs(pal[c] - pal[d]).sum() < 75: to[c] = d; break
    fam = to[idx]; fs = np.bincount(fam[op].ravel(), minlength=colors) / max(1, op.sum()); big = int(np.argmax(fs)); line = np.full((h, w), -1)
    for i in np.argsort(-fs):
        if i == big or not 0 < fs[i] < .4 or np.abs(pal[i] - pal[big]).sum() < 90: continue
        m = (fam == i) & op; L = _runs(m, max(8, w // 6)) | _runs(m.T, max(8, w // 6)).T; line[L] = i
    o = np.zeros((H, n, 4), np.uint8)
    for y in range(H):
        for x in range(n):
            y0, y1, x0, x1 = int(y * k), max(int(y * k) + 1, round((y + 1) * k)), int(x * k), max(int(x * k) + 1, round((x + 1) * k)); b = op[y0:y1, x0:x1]
            if b.mean() < .5: continue
            I = idx[y0:y1, x0:x1][b]; Fm = fam[y0:y1, x0:x1][b]; ln = line[y0:y1, x0:x1][b]; c = np.bincount(I, minlength=colors) / b.sum(); m = int(c.argmax())
            if (ln >= 0).any(): i = np.bincount(ln[ln >= 0]).argmax(); s = c * (to == i); m = int(s.argmax()) if s.any() else int(i)
            else:
                cf = np.bincount(Fm, minlength=colors) / b.sum(); r = [i for i in range(colors) if cf[i] >= stand and fs[i] < .2 and np.abs(pal[i] - pal[m]).sum() > 110]
                if r: i = max(r, key=lambda i: cf[i]); m = int((c * (to == i)).argmax())
            o[y, x] = (*pal[m], int(np.median(a[y0:y1, x0:x1, 3][b])))
    return Image.fromarray(o)
