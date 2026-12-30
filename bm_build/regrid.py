"""7.1: A TEXTURE, DRAWN AGAIN ON EMMA'S GRID. The owner: "pretty much all of the new follower outfits suffer from too high a pixel count instead of being consistent ... Emma's entire base model is a great example of pixel consistency".
Emma stands at about a hundred pixels to a block (tools/pixels.py measures anybody). `size(w, density, want)` is how big a texture should be to come out at that; `down(im, n)` draws it that size: its own colors, boiled down to a few, and each
new pixel is whichever of them there's most of there, unless there's a fair bit of something that stands out (a button, a stitch, a line of trim), which is what would be lost."""
import numpy as np
from PIL import Image
def size(w, dens, want=101): return min((s for s in (16, 32, 48, 64, 80, 96, 128) if s <= w), key=lambda s: abs(np.log(dens * s / w / want)), default=w)
def down(im, n, colors=9, stand=.34, frame=True):
    im = im.convert('RGBA'); w, h = im.size; F = h // w if h > w and h % w == 0 else 1; out = Image.new('RGBA', (n, n * F if F > 1 else round(n * h / w)))
    a = np.asarray(im); op = a[..., 3] > 127; q = im.convert('RGB').quantize(colors, method=Image.Quantize.MEDIANCUT, dither=0, kmeans=4); idx = np.asarray(q).astype(int); pal = np.array(q.getpalette()[:colors * 3] + [0] * (colors * 3 - len(q.getpalette()[:colors * 3]))).reshape(-1, 3)
    lum = pal @ np.array([.3, .59, .11]); H = out.size[1]; o = np.zeros((H, n, 4), np.uint8); k = w / n; al = np.unique(a[..., 3])
    share = np.bincount(idx[op].ravel(), minlength=colors) / max(1, op.sum())
    for y in range(H):
        for x in range(n):
            y0, y1, x0, x1 = int(y * k), max(int(y * k) + 1, int(round((y + 1) * k))), int(x * k), max(int(x * k) + 1, int(round((x + 1) * k))); b = op[y0:y1, x0:x1]
            if b.mean() < .5: continue
            c = np.bincount(idx[y0:y1, x0:x1][b], minlength=colors) / b.sum(); m = int(c.argmax())
            r = [i for i in range(colors) if c[i] >= stand and share[i] < .16 and np.abs(pal[i] - pal[m]).sum() > 90]
            if r: m = max(r, key=lambda i: c[i] * (1.4 - share[i]))
            o[y, x] = (*pal[m], int(np.median(a[y0:y1, x0:x1, 3][b])))
    return Image.fromarray(o)
