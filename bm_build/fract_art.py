"""6.9b: FRACTURED LIGHT - what became of a Shadow Essence that the Gem of Chaos took apart. Light that's been broken, with the dark still in it, and it hasn't put either of them away: one half of it's white glass and the other black, no two pieces of it touch, and a crack of plain light runs down the middle and holds it together. Behind its head is every color that light comes to when you break it. Prefix fl_."""
import math
import random
from fol5_kit import Rig, hexc, mix, limb, T, cells, glow, put, canvas

PIVOT = {'body': (0, 14.0, 0), 'head': (0, 21.6, 0), 'halo': (0, 25.0, 2.6), 'armr': (4.6, 20.0, 0), 'arml': (-4.6, 20.0, 0), 'forer': (6.0, 15.4, 0), 'forel': (-6.0, 15.4, 0), 'legr': (2.1, 12.0, 0), 'legl': (-2.1, 12.0, 0), 'tab': (0, 13.0, 0), 'lance': (6.6, 11.6, 0), 'rose': (0, 20.0, 9.0), 'burst': (0, 14.0, 0)}
PARENT = {'body': None, 'head': 'body', 'halo': 'head', 'armr': 'body', 'arml': 'body', 'forer': 'armr', 'forel': 'arml', 'legr': None, 'legl': None, 'tab': 'body', 'lance': 'forer', 'rose': None, 'burst': None}
FACES = ('happy', 'blink', 'wide', 'hurt', 'soft', 'stern')
R = Rig('fl_', 1.0, PIVOT, PARENT, FACES, face_part='head', opt=('lance', 'rose', 'burst')); B = R.box
HUES = ('#ff5a6a', '#ff9a3c', '#ffe25a', '#6ae07a', '#4ad8e8', '#5a8aff', '#b06aff')
C = dict(lt=('#a8b8d8', '#d4e0f4', '#f0f6ff', '#ffffff'), dk=('#050308', '#120c1c', '#241a36', '#4a3a68'), hues=HUES, core='#ffffff', halo='#dff0ff', eye='#ffffff', ink='#150e22')
LOOK = {'_dawn': dict(lt=('#d89aa0', '#f4c8c0', '#ffe8dc', '#fffaf4'), dk=('#1a0610', '#3a1024', '#64203c', '#a8506a'), hues=('#ff6a7a', '#ff8a5a', '#ffb45a', '#ffd88a', '#ffb0c8', '#f07ab0', '#c86ad0'), halo='#ffe0c8'),
        '_deep': dict(lt=('#4a90a8', '#8ad0dc', '#c8f4f4', '#f4ffff'), dk=('#020c14', '#06202e', '#0e3a4c', '#2a6a80'), hues=('#5affd0', '#4ae0e8', '#4ab4ff', '#5a86ff', '#7a6aff', '#a88aff', '#d8c0ff'), halo='#c0fff4')}
SHINY = dict(lt=('#0a0810', '#1a1626', '#2c2640', '#5a5278'), dk=('#c8ccd8', '#e8eaf2', '#fafbff', '#ffffff'), hues=('#ffe9a8', '#ffd86a', '#ffc83a', '#fff4d0', '#ffd86a', '#ffc83a', '#ffe9a8'), core='#ffd86a', halo='#fff0b8', eye='#ffd86a', ink='#ffffff')


def glass(p, seed, al=255, spark=None):
    """cut glass: long slanting faces, a bright line where two of them meet, and a sheen across the lot"""
    r = random.Random(seed); cuts = sorted(r.sample(range(6, 60), 4)); lean = r.uniform(.25, .5)
    def f(x, y, q):
        u = x + y * lean; k = sum(u % 64 > c for c in cuts); d = min(abs(u % 64 - c) for c in cuts)
        if d < 1.6: return p[3]
        v = (p[1], p[2], p[1], mix(p[2], p[3], .5), p[0])[(k + seed) % 5]; s = (x - y * .8 + 80) % 46
        if s < 4: v = mix(v, p[3], .55)
        if spark and q.random() < .012: return spark[int(q.random() * len(spark))]
        return mix(v, p[0], .22 * y / 64)
    im = cells(f, seed, 2)
    if al < 255: im.putalpha(al)
    return im


def pane(c, seed, al=226):
    """a piece of a stained window: deep at the edge, lit from behind in the middle, one bright bevel"""
    def f(x, y, q): d = min(x, y, 63 - x, 63 - y); e = (x + y * 2) % 40; return mix(c, '#140c20', .55) if d < 3 else mix(c, '#ffffff', .62) if e < 5 else mix(c, '#ffffff', .30 if (x - 32) ** 2 + (y - 26) ** 2 < 420 else .06)
    im = cells(f, seed, 2); im.putalpha(al); return im


def face(kind, c):
    """8 x 9 units (64 x 72 of it drawn on 64): white on the viewer's left, black on the right, and the crack; two eyes that are only light"""
    im = canvas(64)[0]; a, b = glass(c['lt'], 3), glass(c['dk'], 4); crack = lambda y: 32 + (5 if (y // 7) % 2 else -4) * (1 - abs((y % 7) - 3) / 5) + (3 if 24 < y < 40 else 0)
    for y in range(64):
        e = crack(y)
        for x in range(64): put(im, x, y, c["core"] if abs(x - e) < 1.6 else c['halo'] if abs(x - e) < 3 else (a if x < e else b).getpixel((x, y)))
    for cx, col, rim in ((15, c['ink'], c['halo']), (48, c['eye'], c['hues'][6])):
        for y in range(-13, 14):
            for x in range(-9, 10):
                if kind in ('blink', 'soft'): on = abs(y - (round((x / 8) ** 2 * (4 if kind == 'soft' else -2)))) <= 1 and abs(x) < 9
                elif kind == 'happy': on = 0 <= y + 3 - round((x / 8) ** 2 * 6) <= 2 and abs(x) < 9
                elif kind == 'hurt': on = abs(abs(x) - abs(y) * .8) < 1.6 and abs(y) < 8
                else:
                    h = {'wide': 12, 'stern': 7}.get(kind, 10); w = 5.4 if kind != 'wide' else 6.2; on = abs(x) / w + abs(y) / h < 1 and not (kind == 'stern' and y < -2 + abs(x) * .2)
                if on: put(im, cx + x, 28 + y, col)
        if kind in ('wide', 'stern') or kind == '':
            for i in range(-2, 3): put(im, cx + i, 27, rim)
            for i in range(-3, 4): put(im, cx, 27 + i, rim)
    return im


def texs(c):
    t = {'lt': glass(c['lt'], 1), 'lt2': glass(c['lt'], 2), 'dk': glass(c['dk'], 5, spark=c['hues']), 'dk2': glass(c['dk'], 6), 'core': glow([c['core'], c['core'], c['halo']], 32), 'face': face('', c)}
    for i, h in enumerate(c['hues']): t[f'h{i}'] = pane(h, i)
    for f in FACES: t[f'face_{f}'] = face(f, c)
    return t


BASE = texs(C)
for k, v in BASE.items(): R.tex(k, v)
for sfx, ch in list(LOOK.items()) + [('_sh', SHINY)]:
    for k, v in texs(dict(C, **ch)).items(): R.tex(k + sfx, v)
    R.skin(sfx, {k: k + sfx for k in BASE})
G = lambda p, a, b, t, **k: B(p, a, b, t, light=k.pop('light', 6), **k)
# ---- the chest: two halves of a cut stone that don't meet, the crack between them, a collar of splinters
G('body', (.5, 15.6, -2.3), (4.4, 21.0, 2.3), 'lt', rot=('z', -6, (2, 18, 0)), shift=False); G('body', (.45, 13.4, -1.9), (2.9, 16.4, 1.9), 'lt2', rot=('z', -14, (1.5, 15, 0))); G('body', (2.0, 17.2, -2.75), (4.0, 20.4, -2.2), 'lt2', rot=('z', -16, (3, 19, -2.5)))
G('body', (-4.4, 15.6, -2.3), (-.5, 21.0, 2.3), 'dk', rot=('z', 6, (-2, 18, 0)), shift=False); G('body', (-2.9, 13.4, -1.9), (-.45, 16.4, 1.9), 'dk2', rot=('z', 14, (-1.5, 15, 0))); G('body', (-4.0, 17.2, -2.75), (-2.0, 20.4, -2.2), 'dk2', rot=('z', 16, (-3, 19, -2.5)))
for y, x in ((13.2, .1), (14.9, -.25), (16.6, .25), (18.3, -.2), (20.0, .15)): B('body', (x - .28, y, -1.7), (x + .28, y + 2.0, 1.7), 'core', light=15, full=True, rot=('z', 13 if x > 0 else -13, (x, y + 1, 0)))
B('body', (-.95, 17.0, -2.7), (.95, 18.9, -1.4), 'core', light=15, full=True, rot=('z', 45, (0, 17.95, -2)))
for s, t in ((1, 'lt2'), (-1, 'dk2')):                                 # (shoulders: three splinters each, lifting off)
    R.seg('body', (s * 3.6, 20.6, 0), (s * 7.4, 23.4, .3), 2.4, 2.6, t, light=6); R.seg('body', (s * 3.4, 20.4, -1.6), (s * 6.0, 21.8, -2.2), 1.3, 1.2, 'h4' if s > 0 else 'h6', light=9); R.seg('body', (s * 3.4, 20.4, 1.6), (s * 6.4, 22.2, 2.4), 1.3, 1.2, 'h2' if s > 0 else 'h5', light=9)
# ---- the head: a mask, taller than it's wide, cut to a point; and nothing behind it but light
B('head', (-4, 22.4, -2.9), (4, 31.4, -2.75), 'FACE', faces=('north',), full=True, light=7)
G('head', (.35, 22.4, -2.74), (4, 31.4, 1.8), 'lt', shift=False); G('head', (-4, 22.4, -2.74), (-.35, 31.4, 1.8), 'dk', shift=False); B('head', (-.36, 22.2, -2.6), (.36, 31.8, 2.0), 'core', light=15, full=True)
G('head', (.5, 31.2, -2.3), (3.2, 32.8, 1.3), 'lt2'); G('head', (-3.2, 31.2, -2.3), (-.5, 32.8, 1.3), 'dk2'); G('head', (.4, 20.9, -2.5), (2.5, 22.5, .6), 'lt2'); G('head', (-2.5, 20.9, -2.5), (-.4, 22.5, .6), 'dk2')
R.seg('head', (1.4, 32.2, -.4), (2.6, 36.6, .2), 1.5, 1.4, 'lt', light=7); R.seg('head', (-1.4, 32.2, -.4), (-3.0, 35.4, .2), 1.5, 1.4, 'dk', light=7)
# ---- the halo: a window that's been broken, and hung up in the order it broke in
for i in range(13):
    a = math.radians(-118 + i * 236 / 12); r0, r1 = 6.2 + (i % 2) * .5, (12.4, 10.0, 11.4)[i % 3]; cx, cy = 0, 26.6
    A, E = (cx + r0 * math.sin(a), cy + r0 * math.cos(a), 2.6 + (i % 3) * .35), (cx + r1 * math.sin(a), cy + r1 * math.cos(a), 3.0 + (i % 3) * .35); R.seg('halo', A, E, 2.1, .35, f'h{i % 7}', light=11)
    m = tuple(E[k] + (E[k] - A[k]) * .10 for k in range(3)); n = tuple(E[k] + (E[k] - A[k]) * .40 for k in range(3)); R.seg('halo', m, n, 1.1, .3, f'h{(i + 1) % 7}', light=12)
# ---- arms: a splinter, a gap, a longer one, and a hand that's three points
for s, a, b, p, q in ((1, 'lt', 'lt2', 'armr', 'forer'), (-1, 'dk', 'dk2', 'arml', 'forel')):
    R.seg(p, (s * 4.9, 20.2, 0), (s * 5.9, 16.2, 0), 1.9, 2.0, a, light=6); B(q, (s * 6.05 - .45, 14.9, -.45), (s * 6.05 + .45, 15.8, .45), 'core', light=15, full=True)
    R.seg(q, (s * 6.05, 14.6, 0), (s * 6.6, 9.8, -.2), 2.3, 2.4, b, light=6); R.seg(q, (s * 6.9, 14.2, .5), (s * 8.2, 11.4, 1.0), .9, 1.0, 'h3' if s > 0 else 'h0', light=9)
    for k, (dx, dz) in enumerate(((-.7, -.6), (.1, -1.0), (.8, -.3))): R.seg(q, (s * 6.6 + dx, 9.5, dz), (s * 6.7 + dx * 1.5, 7.2 - (k == 1) * .5, dz * 1.4), .62, .62, a, light=8)
# ---- legs: long, and down to a point; it stands on two corners of itself
for s, a, b, p in ((1, 'lt2', 'lt', 'legr'), (-1, 'dk2', 'dk', 'legl')):
    R.seg(p, (s * 2.0, 12.4, 0), (s * 2.3, 7.4, -.3), 2.6, 2.8, a, light=6); B(p, (s * 2.3 - .4, 6.5, -.7), (s * 2.3 + .4, 7.3, .1), 'core', light=15, full=True); R.seg(p, (s * 2.3, 6.2, -.3), (s * 2.35, 1.8, 0), 2.1, 2.3, b, light=6); R.seg(p, (s * 2.35, 1.8, 0), (s * 2.35, .1, -.1), 1.2, 1.3, b, light=6); R.seg(p, (s * 2.35, .5, -.2), (s * 2.35, .3, -2.4), 1.2, .7, a, light=6)
# ---- hung about its waist: seven panes, on nothing
for i in range(7):
    a = math.tau * (i + .5) / 7; x, z = 3.5 * math.sin(a), 2.7 * math.cos(a); L = (5.4, 4.2, 6.4)[i % 3]; R.seg('tab', (x * .92, 13.0, z * .92), (x * 1.42, 13.0 - L, z * 1.5), 2.0, .4, f'h{i}', up=(math.sin(a), 0, math.cos(a)), light=10)
# ---- a lance: white in, every color out
R.seg('lance', (6.6, 10.4, -1.0), (6.6, 10.4, -16.0), 1.2, 1.2, 'lt', light=12); R.seg('lance', (6.6, 10.4, -16.0), (6.6, 10.4, -21.0), .6, .6, 'core', light=15); R.seg('lance', (6.6, 10.4, -1.0), (6.6, 10.4, 5.0), .8, .8, 'dk', light=8)
for i in range(6): a = math.tau * i / 6; R.seg('lance', (6.6 + .7 * math.cos(a), 10.4 + .7 * math.sin(a), -9 - i * .6), (6.6 + 2.4 * math.cos(a), 10.4 + 2.4 * math.sin(a), -4 - i * .5), .9, .35, f'h{i}', light=12)
# ---- the rose window: it opens behind it, as big as it is
for ring_, (n, r0, r1, w) in enumerate(((8, 2.6, 8.4, 3.2), (16, 9.2, 14.6, 3.4), (16, 15.4, 20.0, 2.2))):
    for i in range(n): a = math.tau * (i + (ring_ % 2) * .5) / n; R.seg('rose', (r0 * math.sin(a), 20 + r0 * math.cos(a), 9 + ring_ * .3), (r1 * math.sin(a), 20 + r1 * math.cos(a), 9 + ring_ * .3), w, .4, f'h{(i + ring_ * 2) % 7}', light=14)
B('rose', (-1.9, 18.1, 8.7), (1.9, 21.9, 9.3), 'core', light=15, full=True, rot=('z', 45, (0, 20, 9)))
rr = random.Random(9); K = ('lt', 'dk', 'h0', 'h2', 'h4', 'h6', 'lt2', 'dk2')
for i in range(26): a, e, d = math.tau * i / 26 * 3, rr.uniform(-.9, 1.1), rr.uniform(7, 14); x, y, z = d * math.cos(a) * math.cos(e), 14 + d * math.sin(e) * .9, d * math.sin(a) * math.cos(e); n = math.hypot(x, y - 14, z); u = (x / n, (y - 14) / n, z / n); L = rr.uniform(1.4, 3.0); R.seg('burst', (x, y, z), tuple(v + u[k] * L for k, v in enumerate((x, y, z))), rr.uniform(.9, 1.9), .5, K[i % 8], light=10)


def P(lift=0.0, **kw):
    for s, a, f in ((1, 'armr', 'forer'), (-1, 'arml', 'forel')): kw.setdefault(f, limb(s, 16))
    return R.ground(kw, lift)
arms = dict(armr=limb(1, 0, 8), arml=limb(-1, 0, 8)); Q = R.POSES; ALL = tuple(p for p in PIVOT if p not in R.OPT)
Q.update({'idle_a': P(**arms, head=T(0, 0, 0)), 'idle_b': P(lift=.5, _face='soft', armr=limb(1, 8, 16), arml=limb(-1, 8, 16), head=T(-5, 0, 5), halo=T(0, 0, 12)), 'idle_c': P(armr=limb(1, 62, 4), forer=limb(1, 70), arml=limb(-1, 0, 8), head=T(10, 12, 4), halo=T(0, 0, -12), _face='wide')})
for i in range(4):
    a = math.sin(math.pi * i / 2 + math.pi / 4) * 1.35
    Q[f'walk_{i}'] = P(lift=.4 * (i % 2), body=T(3, a * 5, 0), head=T(-2, -a * 4, 0), legr=limb(1, 26 * a), legl=limb(-1, -26 * a), armr=limb(1, -20 * a, 8), arml=limb(-1, 20 * a, 8), tab=T(5), halo=T(0, 0, a * 5)); Q[f'run_{i}'] = P(lift=1.4 * (i % 2), _face='stern', body=T(18, a * 7, 0), head=T(-14, -a * 5, 0), legr=limb(1, 46 * a), legl=limb(-1, -46 * a), armr=limb(1, -46, 22), arml=limb(-1, -46, 22), tab=T(22), halo=T(10, 0, a * 5))
Q.update({'jump': P(lift=2, armr=limb(1, -20, 50), arml=limb(-1, -20, 50), legr=limb(1, 34), legl=limb(-1, -14), _face='wide'),
          'sit_a': P(legr=limb(1, 84, 9), legl=limb(-1, 84, 9), armr=limb(1, 26, 6), arml=limb(-1, 26, 6), forer=limb(1, 40), forel=limb(-1, 40), tab=T(-30), body=T(-4)), 'sit_a2': P(legr=limb(1, 84, 9), legl=limb(-1, 84, 9), armr=limb(1, 26, 6), arml=limb(-1, 80, 10), forer=limb(1, 40), forel=limb(-1, 60), tab=T(-30), body=T(-4), head=T(8, 20, 0), _face='wide'),
          'sit_b': P(_face='soft', legr=limb(1, 84, 14), legl=limb(-1, 84, 14), armr=limb(1, -16, 14), arml=limb(-1, -16, 14), body=T(-12), tab=T(-26), head=T(12, 0, 6)), 'sit_b2': P(_face='blink', legr=limb(1, 84, 14), legl=limb(-1, 84, 14), armr=limb(1, -16, 14), arml=limb(-1, -16, 14), body=T(-12), tab=T(-26), head=T(16, 0, 8), halo=T(0, 0, 10)),
          'happy': P(lift=1.6, _face='happy', armr=limb(1, 40, 76), arml=limb(-1, 40, 76), legr=limb(1, 10), legl=limb(-1, -14), head=T(-10), halo=T(0, 0, 20)), 'alert': P(_face='stern', body=T(6, -12, 0), armr=limb(1, 50, 8), arml=limb(-1, 20, 24), forer=limb(1, 40), legr=limb(1, 16, 5), legl=limb(-1, -18, 5)),
          'hurt': P(_face='hurt', body=T(-14, 0, 8), head=T(-8, 0, -14), halo=T(-12, 0, -22), armr=limb(1, 26, 50), arml=limb(-1, 26, 50)), 'tired': P(_face='blink', body=T(78), head=T(6), armr=limb(1, 40, 40), arml=limb(-1, 40, 40), legr=limb(1, -76, 8), legl=limb(-1, -76, 8)),
          'lance_up': P(_face='stern', _show=('lance',), body=T(-4, 30, 0), head=T(0, -26, 0), armr=limb(1, -34, 16), forer=limb(1, 20), lance=T(-14), arml=limb(-1, 70, 10), legl=limb(-1, 22), legr=limb(1, -20)), 'lance': P(_face='stern', _show=('lance',), body=T(12, -26, 0), head=T(-8, 22, 0), armr=limb(1, 84, -4), forer=limb(1, 6), lance=T(78), arml=limb(-1, -30, 24), legr=limb(1, 34), legl=limb(-1, -28)),
          'break_up': P(_face='wide', armr=limb(1, 30, -26), arml=limb(-1, 30, -26), forer=limb(1, 80), forel=limb(-1, 80), body=T(12), head=T(14)), 'break': dict(P(1.0, _show=('burst',)), _hide=('body', 'armr', 'arml', 'forer', 'forel', 'tab', 'legr', 'legl')),
          'ray_up': P(_face='wide', armr=limb(1, 90, 14), arml=limb(-1, 90, 14), forer=limb(1, 50), forel=limb(-1, 50), head=T(-4)), 'ray': P(_face='stern', armr=limb(1, 92, -6), arml=limb(-1, 92, -6), forer=limb(1, 4), forel=limb(-1, 4), body=T(8), head=T(-6), halo=T(0, 0, 26), legr=limb(1, 16), legl=limb(-1, -16)),
          'rose_up': P(1.0, _face='blink', _show=('rose',), rose=T(0, 0, -40), armr=limb(1, 0, 40), arml=limb(-1, 0, 40), head=T(-8)), 'rose': P(4.0, _face='wide', _show=('rose',), armr=limb(1, 0, 92), arml=limb(-1, 0, 92), forer=limb(1, 0), forel=limb(-1, 0), head=T(-14), halo=T(0, 0, 30), legr=limb(1, 6), legl=limb(-1, -8)),
          'mend_up': P(_face='soft', armr=limb(1, 70, 10), arml=limb(-1, 70, 10), forer=limb(1, 40), forel=limb(-1, 40), head=T(8)), 'mend': P(_face='happy', armr=limb(1, 100, 24), arml=limb(-1, 100, 24), forer=limb(1, 20), forel=limb(-1, 20), head=T(-6), halo=T(0, 0, 20))})
R.DRAFT = ['idle_a', 'idle_b', 'idle_c', 'walk_1', 'run_1', 'sit_a', 'sit_b', 'hurt', 'lance', 'break', 'ray', 'rose', 'happy', 'tired']
DOLL_GROUPS = {'head': 'head', 'halo': 'head', 'body': 'body', 'armr': 'body', 'arml': 'body', 'forer': 'body', 'forel': 'body', 'tab': 'body', 'legr': 'leg', 'legl': 'leg'}
