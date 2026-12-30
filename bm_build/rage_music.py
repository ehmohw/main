"""6.7: WHEN IT GETS WORSE. The owner: "Dread shadow fights should transition into a phase 2 (with desperate violin and electric guitar riffs, and more chaotic piano keys). Same for elite vorn (though with Vorn armada motifs)"; "Menacing, they have their own boss bar and intense alien music".
  rage     a Dread Shadow's second half: 184, in D. Guitars, a violin that knows it's losing, a piano nobody's holding on to; and the Undercrown's motif (S, tools/sovereign_music.py), at last on top of all of it.
  vorn     an Elite of the Vorn: 160, the Armada's own speed and key. Its sequencer, the hive's CALL (D A Eb), the Admiral's theme (V), the Link: all out of tools/armada_music.py and vexis_music.py.
  vorn2    and enraged: 180. V on guitars and violin, the brood's tune gone wrong on the piano, the choir hammering.
`python3 rage_music.py <folder> [which]`; shadow_art.apply makes any that isn't there."""
import os, subprocess, sys, wave
import numpy as np
from shadow_art import SR, env, noise, low, band, tone
from shadow_music import hz, once, _saw, N, strg, bass, brass, voices, chant, piano, chug, taiko, kick, snare, hat, crash, boom, iron, toll, slide
from night_music import Mix, edge

ar = lambda n: np.arange(int(SR * n)) / SR
NAMES = list(N)
def up(n, k=1): return n[:-1] + str(int(n[-1]) + k)
def semi(n, k): x = N[n[:-1]] + 12 * int(n[-1]) + k; return NAMES[x % 12] + str(x // 12)
def mel(s):
    o, q = [], 0
    for w in s.replace('G#', 'Ab').replace('C#', 'Db').split(): a, _, n = w.partition(':'); n = float(n or 1); o.append((a, q, n)); q += n
    return o
SOV = mel('A3:2 D4:2 F4:3 Eb4:1 D4:2 Db4:2 D4:4 Bb4:2 A4:2 G4:2 F4:1 Eb4:1 D4:2 Db4:1 Bb3:1 A3:4')
V = mel('D4:2 A4:2 Bb4:1.5 A4:.5 G#4 A4 F4:2 E4 Eb4 D4:4 D4 F4 A4 D5 Eb5:2 D5 C5 Bb4:1.5 A4:.5 G4 Eb4 A4:4')
CALL = mel('D5:3 A5:1 Eb6:4'); BROOD = mel('D5:4 Eb5:4 D5:2 C5:2 Bb4:4 A4:4 G#4:4 A4:8'); LINK = mel('D5:4 Ab5:4 G5:2 F5:2 Eb5:4 D5:4 Ab4:4 A4:8')
CRY = mel('A5:3 Bb5:.5 A5:.5 G5:1 F5:1 E5:2 D5:1 F5:1 A5:1 D6:3 Db6:1 D6:1 Eb6:3 D6:1 C6:1 Bb5:1 A5:2 Ab5:2 A5:4')             # (nobody's but its own: eight bars of asking to be let go)

@once
def bow(note, n, frm, hard):                                                         # (a violin: it slides up to its notes, and the longer it holds one the more it shakes)
    f = hz(note); t = ar(n); g = f * (hz(frm) / f) ** np.exp(-t / .035) if frm else np.full(len(t), f); v = np.minimum(1, np.maximum(0, t - .09) / .22) * (.010 + .006 * hard); g = g * (1 + v * np.sin(2 * np.pi * (5.9 + hard) * t)); p = np.cumsum(g) / SR
    x = 2 * (p % 1) - 1 + .35 * (2 * ((p * 1.003 + .3) % 1) - 1); x = band(x, 180, 9000); x = x * .35 + band(x, 260, 420) * .9 + band(x, 900, 1500) * .8 + band(x, 2400, 3900) * 1.1 + band(noise(n, 61), 2500, 8000) * (.05 + .06 * np.exp(-t / .05)); return edge(np.tanh(x * (1.1 + hard * .8)), .022, .06) * (.8 + .2 * np.exp(-t / .1))
@once
def lead(note, n, frm, scoop):                                                       # (a guitar through too much of everything: it's bent up to the note, and it sings on after)
    f = hz(note); t = ar(n); b = (hz(frm) / f if frm else 2 ** (-scoop / 12)) ** np.exp(-t / .045); v = 1 + np.minimum(1, np.maximum(0, t - .16) / .25) * .011 * np.sin(2 * np.pi * 5.4 * t); p = np.cumsum(f * b * v) / SR
    x = (2 * (p % 1) - 1) + .6 * (2 * ((p * 1.0025 + .4) % 1) - 1) + .3 * np.sin(2 * np.pi * p * 3) * np.minimum(1, t / .4); x = np.tanh(band(x, 150, 3400) * 6); x = np.tanh(band(x, 180, 5200) * 1.5) + band(noise(n, 62), 1500, 6000) * np.exp(-t / .006) * .5; return edge(low(x, 5600), .004, .05)
@once
def acid(note, n, cut, q):                                                           # (the Armada's sequencer: a saw, and a filter that whistles)
    x = _saw(hz(note), n, (-.003, .003), 71); t = ar(n); e = np.exp(-t / .09); return edge(np.tanh((low(x, cut) + q * band(x, cut * .8, cut * 1.25) * 2.2 * e) * 1.5), .003, .02) * (.4 + .6 * e)
@once
def ther(note, n, frm):
    f = hz(note); t = ar(n); g = f * (hz(frm) / f) ** np.exp(-t / .09) if frm else np.full(len(t), f); p = np.cumsum(g * (1 + .012 * np.minimum(1, t / .4) * np.sin(2 * np.pi * 5.8 * t))) / SR; return edge(np.sin(2 * np.pi * p) + .3 * np.sin(4 * np.pi * p) + .12 * np.sin(6 * np.pi * p), .05, .08)
@once
def hive(note, n):                                                                   # (many throats, one breath, and something in it that isn't a throat)
    x = voices(note, n); t = ar(n)[:len(x)]; return x * .75 + x * np.sin(2 * np.pi * hz(note) * 1.414 * t) * .8 + voices(up(note, -1), n)[:len(x)] * .4
@once
def stab(notes, n): return edge(low(sum(_saw(hz(w), n, (-.006, 0, .006), 80 + i) for i, w in enumerate(notes)), 3200), .004, .08) * np.exp(-ar(n) / (n * .9))
@once
def zap(k): t = ar(.34); return env(np.sin(2 * np.pi * np.cumsum(2600 * k * np.exp(-t / .06) + 160) / SR) + .4 * band(noise(.34, 63), 2000, 8000), .002, .09)
@once
def plate(): t = ar(.8); return sum(np.sin(2 * np.pi * 310 * k * t + k) * np.exp(-t / d) for k, d in ((1, .16), (1.83, .2), (2.77, .14), (4.21, .1), (6.3, .05))) * .5 + env(band(noise(.8, 64), 1200, 7000), .001, .02)
@once
def alarm(n): t = ar(n); return edge(low(np.sign(np.sin(2 * np.pi * np.cumsum(np.where((t * 2.6) % 1 < .5, 466.2, 622.3)) / SR)), 2600), .02, .05)


class Song(Mix):
    def __init__(s, bpm, bars): s.Q = 60 / bpm; s.S = s.Q / 4; super().__init__(bars * 4 * s.Q, 4.0); s.r = np.random.default_rng(bpm)
    def b(s, bar, six=0): return bar * 4 * s.Q + six * s.S
    def line(s, bar, tune, how, g, k=1.0, o=0, pan=0.0, wet=.35, off=0, till=999, glide=False):
        was = None
        for w, q, n in tune:
            if q >= till: break
            w = semi(up(w, o), off); a = (w, n * s.Q * k * 1.02) + ((was,) if glide else ()); s.put(how(*a), s.b(bar) + q * s.Q * k, g, pan, wet); was = w
    def riff(s, bar, pat, g, w=.55):                                                  # ("D2" muted, "D2!3" left open for three; "-" nothing) both sides, a hair apart
        i = 0
        for q in pat.split():
            if q == '-': i += 1; continue
            root, _, n = q.partition('!'); n = int(n or 1); c = (root, semi(root, 7), up(root)) if n > 1 else (root, up(root)); s.put(chug(c, n * s.S * .97, n > 1), s.b(bar, i), g, -w, .05); s.put(chug(c, n * s.S * .95, n > 1), s.b(bar, i) + .009, g * .95, w, .05); s.put(bass(up(root, -1) if int(root[-1]) > 1 else root, n * s.S * .92), s.b(bar, i), g * 1.15, 0, .02); i += n
    def beat(s, bar, how):
        K, C, H = {'run': ((0, 2, 3, 6, 8, 10, 11, 14), (4, 12), 2), 'blast': (tuple(range(0, 16)), (4, 12), 2), 'half': ((0, 3, 6, 7, 10), (8,), 4), 'gate': ((0, 6, 10), (4, 12), 1), 'trip': ((0, 1, 2, 6, 7, 8, 12, 13), (4, 10, 14), 2)}[how]
        for i in K: s.put(kick(), s.b(bar, i), .62 if how != 'blast' else .50 + .12 * (i % 4 == 0), 0, .02)
        for i in C: s.put(snare(), s.b(bar, i), .60, .05, .25)
        for i in range(0, 16, H): s.put(hat(i % 8 == 6), s.b(bar, i), .13 if i % 4 else .22, .5, .05)
    def fill(s, bar, frm=8):
        for j, i in enumerate(range(frm, 16)): s.put(taiko(1.35 - j * .07) if j % 3 == 0 else snare(), s.b(bar, i), .38 + j * .03, (j - 4) / 6, .2)
    def hit(s, bar, g=.5): s.put(crash(), s.b(bar), g * .75, -.3, .3); s.put(boom(), s.b(bar), g, 0, .3)
    def mad(s, bar, g, lo=4, hi=7, n=32, chord='D F Ab A Db Eb'):                       # (the piano: it knows which notes it wants, and has stopped caring in what order)
        c = chord.split(); x = s.r.integers(0, len(c)); o = s.r.integers(lo, hi); d = 1
        for i in range(n):
            if s.r.random() < .10: continue
            x += d * int(s.r.choice((1, 1, 2, 3))); o += x // len(c); x %= len(c); o = int(np.clip(o, lo, hi)); d = -d if s.r.random() < .22 or o in (lo, hi) and s.r.random() < .5 else d; w = f'{c[x]}{o}'; t = s.b(bar) + i * 16 / n * s.S + s.r.normal(0, .004)
            s.put(piano(w, s.S * 1.1, .95), t, g * s.r.uniform(.6, 1.25), float(np.clip((o - 5) * .35 + s.r.normal(0, .2), -.8, .8)), .22)
            if s.r.random() < .12: s.put(piano(semi(w, -1), s.S, 1.0), t + .012, g * .8, .3, .2)
    def fists(s, bar, at, root, g):                                                    # (both hands, flat, down at the bottom)
        for i in at: [s.put(piano(w, s.S * 3, 1.0), s.b(bar, i), g, -.45 + j * .1, .2) for j, w in enumerate((root, semi(root, 1), up(root), semi(up(root), 6)))]


def rage():
    s = Song(184, 64); A = 'D2 D2 D2!2 D2 D2 F2!2 D2 D2 Eb2!2 D2 Ab2!3'; A2 = 'D2 D2 D2!2 D2 D2 Bb2!2 D2 A2!2 Ab2!2 G2 F2 Eb2'; B = 'D2!3 D2 D2 Eb2!3 D2 D2 D2!2 F2!2 Eb2!2'; B2 = 'Bb1!3 Bb1 Bb1 A1!3 A1 A1 Ab1!2 A1!2 Db2!2'; H = 'D2!6 D2 D2 Ab2!4 G2!2 Eb2!2'; H2 = 'Bb1!6 Bb1 Bb1 A1!4 Ab1!4'
    for i in range(4):
        s.riff(i, A if i % 2 == 0 else A2, .30, .75); s.fists(i, (0, 10), 'D2', .22)
        if i >= 2: s.beat(i, 'gate'); [s.put(strg('D4' if k % 2 else 'Eb4', s.S * .9, .9), s.b(i, k), .05 + .012 * (k + 16 * (i - 2)) / 2, .4, .3) for k in range(16)]
    s.hit(0, .8); s.put(slide('D3', 'D6', s.Q * 8, 5), s.b(2), .10, 0, .5); s.fill(3)
    for i in range(8):                                                                 # it cries, over the riff
        b = 4 + i; s.riff(b, A if i % 2 == 0 else A2, .26); s.beat(b, 'run'); i % 4 == 0 and s.hit(b); i % 4 == 3 and s.fill(b)
        if i % 4 == 2: s.mad(b, .16)
        [s.put(chant(w, s.S * 6, 1), s.b(b, k), .20, p, .5) for k in (0, 8) for w, p in (('D3', -.4), ('A3', .4))] if i >= 4 else None
    s.line(4, CRY, lambda w, n, f: bow(w, n, f, .8), .40, 1, 0, .15, .45, glide=True)
    for i in range(8):                                                                 # nobody's holding on to the piano
        b = 12 + i; s.riff(b, B if i % 4 != 3 else B2, .26); s.beat(b, 'trip' if i % 2 else 'run'); s.mad(b, .27, 4, 7, 32 if i < 6 else 48); s.fists(b, (0, 5, 10), 'D2' if i % 4 != 3 else 'Bb1', .20); i % 4 == 0 and s.hit(b); i % 4 == 3 and s.fill(b)
    for q, (w, n) in enumerate((('D5', 2), ('F5', 2), ('Ab5', 3), ('A5', 1), ('Eb5', 4), ('D5', 1), ('Db5', 1), ('D5', 2)) * 1): pass
    s.line(16, mel('D5:1.5 F5:.5 Ab5:1 A5:1 Bb5:2 A5:1 Ab5:1 F5:1.5 Eb5:.5 D5:1 Db5:1 D5:4'), lambda w, n, f: lead(w, n, f, 2), .24, 1, 0, -.35, .35, glide=True); s.line(16, mel('D5:1.5 F5:.5 Ab5:1 A5:1 Bb5:2 A5:1 Ab5:1 F5:1.5 Eb5:.5 D5:1 Db5:1 D5:4'), lambda w, n, f: lead(w, n, f, 2), .20, 1, 0, .4, .35, off=-5, glide=True)
    for i in range(8):                                                                 # half as fast, and twice the size: the motif, sung; and the violin by itself over it
        b = 20 + i; s.riff(b, H if i % 2 == 0 else H2, .28); s.beat(b, 'half'); i % 2 == 0 and s.hit(b, .4); s.put(toll(), s.b(b), .18, .5, .6) if i % 2 == 0 else None
        for k in range(0, 16, 2): s.put(piano(('D4', 'A4', 'F4', 'Ab4', 'D5', 'A4', 'Eb5', 'Db5')[k // 2], s.S * 3, .6), s.b(b, k), .13, .4 * np.sin(k), .4)
    for o, g, p in ((0, .40, -.3), (1, .32, .3)): s.line(20, SOV, lambda w, n: voices(w, n), g, 1, o, p, .55)
    s.line(20, SOV, lambda w, n: brass(w, n, 1.4), .20, 1, -1, 0, .4)
    s.line(22, mel('D6:1 Db6:.5 D6:.5 F6:2 E6:1 D6:1 A5:2 Bb5:.5 A5:.5 Ab5:1 A5:2 F5:1 Ab5:1 D6:3 Eb6:1 F6:1.5 Eb6:.5 D6:1 Db6:1'), lambda w, n, f: bow(w, n, f, 1.0), .34, 1, 0, .1, .5, glide=True)
    for i in range(8):                                                                 # up, and up
        b = 28 + i; n = i + 1; s.beat(b, 'gate' if i < 4 else 'blast'); w = ('D3', 'Eb3', 'F3', 'Gb3', 'G3', 'Ab3', 'A3', 'Db4')[i]
        for k in range(16): s.put(chug((semi(w, -12), w), s.S * .9, True), s.b(b, k), .10 + .012 * i, (-.6, .6)[k % 2], .08); s.put(strg(up(w, 1 + k % 2), s.S * .9, .9), s.b(b, k), .10 + .012 * i, (.5, -.5)[k % 2], .3)
        s.put(bow(up(w, 2), s.Q * 4, semi(up(w, 2), -3), 1.0), s.b(b), .20 + .02 * i, 0, .5); s.mad(b, .10 + .025 * i, 4, 7, 32); i % 2 == 0 and s.hit(b, .35 + .03 * i); i == 7 and s.fill(b, 0)
    for i in range(16):                                                                # there it is
        b = 36 + i; s.riff(b, (A, 'Bb1 Bb1 Bb1!2 Bb1 Bb1 D2!2 Bb1 Bb1 C2!2 Bb1 F2!3', 'Eb2 Eb2 Eb2!2 Eb2 Eb2 G2!2 Eb2 Eb2 F2!2 Eb2 Bb2!3', 'A1 A1 A1!2 A1 A1 Db2!2 A1 A1 Bb1!2 A1 Eb2!3')[i % 4], .21); s.beat(b, 'run' if i < 8 else 'blast'); s.mad(b, .15 if i < 8 else .20, 4, 7, 32, ('D F A Eb Ab', 'Bb D F Ab A', 'Eb G Bb D Db', 'A Db E G Bb')[i % 4]); i % 2 == 0 and s.hit(b, .4); i % 4 == 3 and s.fill(b)
    for b0 in (36, 44): s.line(b0, SOV, lambda w, n, f: lead(w, n, f, 2), .27, 1, 1, -.3, .3, glide=True); s.line(b0, SOV, lambda w, n: brass(w, n, 1.6), .22, 1, 0, 0, .35); s.line(b0, SOV, lambda w, n: voices(w, n), .30, 1, 1, .3, .5); s.line(b0, SOV, lambda w, n, f: bow(w, n, f, .9), .24 + .08 * (b0 > 40), 1, 2, .35, .4, glide=True)
    s.line(44, SOV, lambda w, n, f: lead(w, n, f, 2), .18, 1, 1, .5, .3, off=3, glide=True)
    for i in range(8):                                                                 # the violin and the guitar: two bars each, and then one, and then neither'll stop
        b = 52 + i; s.riff(b, B if i % 4 != 3 else B2, .24); s.beat(b, 'run' if i < 4 else 'blast'); i % 2 == 0 and s.hit(b, .4); s.fists(b, (0, 6, 12), 'D2', .16); i == 7 and s.fill(b, 4)
        L = ('D6 F6 E6 Db6 D6 A5 Bb5 Ab5 A5 F5 Ab5 G5 F5 Eb5 D5 Db5', 'D5 Eb5 F5 Ab5 A5 Bb5 Db6 D6 Eb6 D6 Db6 Bb5 A5 Ab5 F5 A5')[i % 2].split(); vio = i in (0, 1, 4, 6, 7); gtr = i in (2, 3, 5, 6, 7)
        for k, w in enumerate(L):
            if vio: s.put(bow(w, s.S * 1.05, L[k - 1] if k else '', 1.0), s.b(b, k), .33, .3, .35)
            if gtr: s.put(lead(semi(w, -12) if i < 6 else semi(w, -9), s.S * 1.05, L[k - 1][:-1] + str(int(L[k - 1][-1]) - 1) if k and i < 6 else '', 1), s.b(b, k), .25, -.35, .3)
    for i in range(4):                                                                 # all together; and a breath, that isn't long enough
        b = 60 + i
        for k in ((0, 3, 6, 10, 12, 14), (0, 3, 6, 8, 9, 10, 11), (0, 3, 6, 10, 12, 14), (0,))[i]: s.put(chug(('D2', 'A2', 'D3'), s.S * 1.8, True), s.b(b, k), .30, -.5, .1); s.put(chug(('D2', 'Ab2', 'D3'), s.S * 1.8, True), s.b(b, k), .30, .5, .1); s.put(kick(), s.b(b, k), .8, 0, .05); s.put(snare(), s.b(b, k), .4, 0, .3); s.fists(b, (k,), 'D2', .2); s.put(voices('D5' if k % 4 else 'Eb5', s.S * 2.2), s.b(b, k), .25, 0, .5)
    s.put(bow('A5', s.Q * 3.6, 'D5', 1.0), s.b(63, 1), .34, 0, .6); s.mad(63, .16, 3, 6, 40); s.hit(60, .6)
    return s.out(1.7, 5200, .42, ((58, 1.0, -6), (200, .7, -3), (600, 1.0, 3), (1700, 1.0, 2), (3200, .8, -1), (9000, 1.0, -5)), .82)


SEQ = ('D2 D2 D3 D2 Ab2 D2 D3 Eb3 D2 D2 A2 D2 D3 D2 Eb2 F2', 'Bb1 Bb1 Bb2 Bb1 E2 Bb1 Bb2 B2 Bb1 Bb1 F2 Bb1 Bb2 Bb1 B1 Db2', 'Eb2 Eb2 Eb3 Eb2 A2 Eb2 Eb3 E3 Eb2 Eb2 Bb2 Eb2 Eb3 Eb2 E2 Gb2', 'A1 A1 A2 A1 Eb2 A1 A2 Bb2 A1 A1 E2 A1 A2 A1 Bb1 Db2')
def _seq(s, bar, i, g, cut, q=1.0, hi=0):
    for k, w in enumerate(SEQ[i % 4].split()): s.put(acid(w, s.S * .95, round(cut * (1 + .7 * np.sin((bar * 16 + k) / 23)) / 60) * 60, q), s.b(bar, k), g * (1.2 if k % 16 in (0, 3, 6, 10, 12) else .8), -.2, .1); hi and s.put(acid(up(w, 2), s.S * .9, 2400, .8), s.b(bar, k), g * .38 * hi, (.6, -.6)[k % 2], .35)
def _low(s, bar, i, g): [s.put(bass(('D1', 'Bb0', 'Eb1', 'A0')[i % 4], n * s.S * .95), s.b(bar, k), g, 0, .02) for k, n in ((0, 3), (3, 3), (6, 4), (10, 2), (12, 4))]
CH = (('D3', 'Ab3', 'D4', 'F4'), ('Bb2', 'F3', 'Bb3', 'D4'), ('Eb3', 'Bb3', 'Eb4', 'Gb4'), ('A2', 'Eb3', 'A3', 'Db4'))

def vorn():
    s = Song(160, 64)
    s.hit(0, .8); s.put(alarm(s.Q * 16), 0, .055, .6, .5); s.line(0, CALL, lambda w, n: hive(w, n), .42, 2, -1, 0, .6); s.line(2, CALL, lambda w, n, f: ther(w, n, f), .16, 1, 0, .4, .6, glide=True)
    for i in range(4): _seq(s, i, 0, .10 + .05 * i, 300 + 260 * i); [s.put(plate(), s.b(i, k), .16, .5, .4) for k in (0, 6, 12)]; i >= 2 and [s.put(taiko(.8), s.b(i, k), .5, 0, .3) for k in (0, 3, 6, 8, 11, 14)]
    s.put(slide('D2', 'D5', s.Q * 4, 9), s.b(3), .12, 0, .5)
    for i in range(8):                                                                # it's seen you: the machine
        b = 4 + i; _seq(s, b, i // 2 % 4 if i >= 4 else 0, .28, 900 + 160 * i); _low(s, b, i // 2 % 4 if i >= 4 else 0, .36); s.beat(b, 'gate'); [s.put(taiko(k_), s.b(b, k), .5, (-.4, .4)[k % 2], .3) for k, k_ in ((0, .8), (6, 1), (11, 1.2))]; i % 4 == 0 and s.hit(b); [s.put(plate(), s.b(b, k), .20, -.5, .35) for k in (4, 12)]
        for k in (3, 6, 14) if i % 2 else (10, 12): s.put(stab(CH[i // 2 % 4 if i >= 4 else 0], s.S * 2.2), s.b(b, k), .17, .3, .35)
        if i % 4 == 3: s.fill(b); s.put(zap(1.0), s.b(b, 12), .2, .6, .4); s.put(zap(.7), s.b(b, 14), .2, -.6, .4)
    for i in range(8):                                                                # the Admiral's own tune, on horns
        b = 12 + i; h = (0, 0, 1, 3, 0, 2, 1, 3)[i]; _seq(s, b, h, .24, 1300, 1, .7); _low(s, b, h, .38); s.beat(b, 'run'); i % 4 == 0 and s.hit(b); i % 4 == 3 and s.fill(b); [s.put(plate(), s.b(b, k), .16, .5, .3) for k in (4, 12)]
    s.line(12, V, lambda w, n: brass(w, n, 1.5), .40, 1, 0, -.15, .35); s.line(12, V, lambda w, n: brass(w, n, 1.2), .28, 1, -1, .2, .3)
    for i in range(8):                                                                # the vats: something turning over, and the theremin
        b = 20 + i; s.beat(b, 'half'); s.put(bass('D1' if i % 4 < 2 else 'Eb1', s.Q * 3.8), s.b(b), .42, 0, .05); [s.put(acid(('D3', 'Ab3', 'Eb3', 'A2')[(k * 3 + i) % 4], s.S * 1.4, 420 + 90 * ((k * 5) % 7), 1.6), s.b(b, k), .20, .7 * np.sin(k), .5) for k in range(0, 16, 1 if i >= 4 else 2)]; i % 2 == 0 and s.hit(b, .35); [s.put(chug(('D2', 'Ab2', 'D3'), s.S * 5, True), s.b(b, k), .20, p, .1) for k in (0, 8) for p in (-.6, .6)]
    s.line(20, BROOD, lambda w, n, f: ther(w, n, f), .24, 1, 0, .15, .6, glide=True); s.line(20, BROOD, lambda w, n: hive(w, n), .26, 1, -1, -.2, .6)
    for i in range(8):
        b = 28 + i; _seq(s, b, i // 2, .24 + .01 * i, 1200 + 200 * i, 1.2, .4 + .1 * i); _low(s, b, i // 2, .36); s.beat(b, 'run' if i < 6 else 'blast'); s.riff(b, ('D2!3 D2 D2 Ab2!3 D2 D2 Eb2!2 D2!2 F2!2', 'Bb1!3 Bb1 Bb1 E2!3 Bb1 Bb1 B1!2 Bb1!2 Db2!2', 'Eb2!3 Eb2 Eb2 A2!3 Eb2 Eb2 E2!2 Eb2!2 Gb2!2', 'A1!3 A1 A1 Eb2!3 A1 A1 Bb1!2 A1!2 Db2!2')[i // 2], .17); i % 4 == 0 and s.hit(b); i % 4 == 3 and s.fill(b)
        if i % 2 == 0: s.line(b, CALL, lambda w, n: hive(w, n), .34, 1, -1, 0, .5)
    for i in range(16):                                                               # the whole fleet
        b = 36 + i; h = (0, 0, 1, 3, 0, 2, 1, 3)[i % 8]; _seq(s, b, h, .20, 1800, 1, .9); _low(s, b, h, .40); s.beat(b, 'run' if i < 8 else 'blast'); i % 2 == 0 and s.hit(b, .42); i % 4 == 3 and s.fill(b)
        for k in (0, 6, 10): s.put(stab(CH[h], s.S * 3), s.b(b, k), .13, (-.4, .4)[k % 4 // 2], .3)
        if i >= 8: [s.put(chant(w, s.S * 2.4, 1), s.b(b, k), .24, p, .4) for k in (0, 4, 8) for w, p in (('D3', -.3), ('A3', .3))]               # (COMPLY)
        i in (3, 7, 11, 15) and [s.put(zap(1.2 - j * .15), s.b(b, 8 + j * 2), .16, (-.7, .7)[j % 2], .4) for j in range(4)]
    for b0 in (36, 44): s.line(b0, V, lambda w, n: brass(w, n, 1.7), .32, 1, 0, -.2, .35); s.line(b0, V, lambda w, n: hive(w, n), .28, 1, 0, .25, .5); s.line(b0, V, lambda w, n, f: ther(w, n, f), .15, 1, 1, .1, .5, glide=True)
    for i in range(8):                                                                # the Link: it would like you to stop, and be part of something
        b = 52 + i; s.beat(b, 'half' if i < 4 else 'gate'); _seq(s, b, (0, 0, 2, 3)[i // 2], .22, 700 + 200 * i, 1.4); _low(s, b, (0, 0, 2, 3)[i // 2], .40); i % 2 == 0 and s.hit(b, .4); [s.put(plate(), s.b(b, k), .2, (-.6, .6)[k % 8 // 4], .4) for k in (2, 6, 10, 14)]
    s.line(52, LINK, lambda w, n: hive(w, n), .42, 1, -1, 0, .6); s.line(52, LINK, lambda w, n, f: ther(w, n, f), .20, 1, 0, .3, .6, glide=True)
    for i in range(4): b = 60 + i; _seq(s, b, 0, .26 - .03 * i, 1500 - 300 * i); s.beat(b, 'gate') if i < 3 else s.fill(b, 0); [s.put(stab(CH[0], s.S * 1.6), s.b(b, k), .20, 0, .35) for k in ((0, 3, 6, 10, 12), (0, 3, 6, 10, 14), (0, 3, 6, 10, 12, 13, 14, 15), (0,))[i]]
    s.put(alarm(s.Q * 6), s.b(62), .05, -.6, .5); s.hit(60, .5)
    return s.out(1.9, 5600, .45, ((56, 1.0, -6), (180, .7, -2), (600, 1.0, 3), (1800, 1.0, 2), (9000, 1.0, -4)), .80)


def vorn2():
    s = Song(180, 64); A = 'D2 D2 D2!2 D2 Ab2!2 D2 D2 D2!2 Eb2 D2 F2!2'; A2 = 'D2 D2 D2!2 D2 A2!2 D2 Bb2!2 A2!2 Ab2!2'; R = (A, 'Bb1 Bb1 Bb1!2 Bb1 E2!2 Bb1 Bb1 Bb1!2 B1 Bb1 Db2!2', 'Eb2 Eb2 Eb2!2 Eb2 A2!2 Eb2 Eb2 Eb2!2 E2 Eb2 Gb2!2', 'A1 A1 A1!2 A1 Eb2!2 A1 A1 A1!2 Bb1 A1 Db2!2'); P = (0, 0, 1, 3, 0, 2, 1, 3)
    s.hit(0, .9); s.put(alarm(s.Q * 16), 0, .07, -.5, .4)
    for i in range(4): s.riff(i, A if i % 2 == 0 else A2, .27, .75); _seq(s, i, 0, .14, 1500); i >= 2 and s.beat(i, 'gate'); s.fists(i, (0, 7, 14), 'D2', .18)
    s.line(0, CALL, lambda w, n: hive(w, n), .44, 1, -1, 0, .5); s.line(2, CALL, lambda w, n, f: lead(w, n, f, 2), .26, 1, -1, .2, .4, glide=True); s.fill(3)
    for i in range(8):                                                                # the Admiral's tune, on a violin, in a hurry
        b = 4 + i; s.riff(b, R[P[i]], .23); _seq(s, b, P[i], .12, 2000, 1, .8); s.beat(b, 'run'); i % 4 == 0 and s.hit(b); i % 4 == 3 and s.fill(b); i % 2 and s.mad(b, .15)
    s.line(4, V, lambda w, n, f: bow(w, n, f, .8), .40, 1, 1, .15, .4, glide=True); s.line(4, V, lambda w, n: brass(w, n, 1.4), .20, 1, 0, -.2, .3)
    for i in range(8):                                                                # the brood's, on a piano that's got too many hands
        b = 12 + i; s.riff(b, R[(0, 2, 0, 3)[i % 4]], .22); s.beat(b, 'trip' if i % 2 else 'run'); s.mad(b, .27, 4, 7, 32 if i % 2 == 0 else 48, ('D F Ab A Eb', 'Eb Gb A Bb E', 'D F Ab A Eb', 'A Db Eb G Bb')[i % 4]); i % 4 == 0 and s.hit(b); i % 4 == 3 and s.fill(b); [s.put(zap(1.1), s.b(b, k), .13, (-.7, .7)[k // 8], .4) for k in (6, 14)]
    s.line(12, BROOD, lambda w, n: piano(w, n, 1.0), .40, 1, 0, .1, .4); s.line(12, BROOD, lambda w, n: hive(w, n), .32, 1, -1, 0, .5)
    for i in range(8):                                                                # the Link, at half the speed; the guitar bends every note of it
        b = 20 + i; s.riff(b, 'D2!6 D2 D2 Ab2!4 G2!2 Eb2!2' if i % 2 == 0 else 'Bb1!6 Bb1 Bb1 A1!4 Eb2!4', .27); s.beat(b, 'half'); i % 2 == 0 and s.hit(b, .45); [s.put(plate(), s.b(b, k), .22, .5, .4) for k in (4, 12)]; _seq(s, b, 0, .09, 900, 1.8)
    s.line(20, LINK, lambda w, n, f: lead(w, n, f, 3), .27, 1, 0, -.2, .45, glide=True); s.line(20, LINK, lambda w, n: hive(w, n), .40, 1, -1, .1, .55); s.line(22, mel('A5:2 Bb5:1 A5:1 Ab5:2 A5:1 F5:1 Eb6:3 D6:1 Db6:2 D6:2 F6:2 Eb6:1 D6:1 Bb5:2 A5:2'), lambda w, n, f: bow(w, n, f, 1.0), .27, 1, 0, .4, .45, glide=True)
    for i in range(8):
        b = 28 + i; w = ('D3', 'Eb3', 'E3', 'F3', 'Gb3', 'G3', 'Ab3', 'A3')[i]; s.beat(b, 'gate' if i < 4 else 'blast'); s.mad(b, .10 + .022 * i); i % 2 == 0 and s.hit(b, .36 + .03 * i); i == 7 and s.fill(b, 0)
        for k in range(16): s.put(chug((semi(w, -12), semi(w, -6)), s.S * .9, True), s.b(b, k), .10 + .012 * i, (-.6, .6)[k % 2], .08); s.put(acid(up(w, 1 + k % 3), s.S * .9, 1200 + 250 * i, 1.4), s.b(b, k), .10 + .01 * i, (.6, -.6)[k % 2], .3)
        s.put(bow(up(w, 2), s.Q * 4, semi(up(w, 2), -3), 1.0), s.b(b), .18 + .02 * i, 0, .5); i % 2 == 0 and [s.put(chant(x, s.S * 3, 1), s.b(b, k), .24, p, .4) for k in (0, 4, 8) for x, p in (('D3', -.3), ('Ab3', .3))]
    for i in range(16):                                                               # all of them, and it's still one voice
        b = 36 + i; h = P[i % 8]; s.riff(b, R[h], .20); _seq(s, b, h, .11, 2200, 1, 1.0); s.beat(b, 'run' if i < 8 else 'blast'); s.mad(b, .13 if i < 8 else .19, 4, 7, 32, ('D F A Eb Ab', 'Bb D F Ab E', 'Eb Gb Bb D A', 'A Db E G Eb')[h]); i % 2 == 0 and s.hit(b, .42); i % 4 == 3 and s.fill(b)
    for b0 in (36, 44): s.line(b0, V, lambda w, n, f: lead(w, n, f, 2), .27, 1, 0, -.3, .3, glide=True); s.line(b0, V, lambda w, n: brass(w, n, 1.7), .24, 1, 0, .1, .35); s.line(b0, V, lambda w, n: hive(w, n), .27, 1, 0, .3, .5); s.line(b0, V, lambda w, n, f: bow(w, n, f, 1.0), .24 + .06 * (b0 > 40), 1, 1, .35, .4, glide=True)
    for i in range(8):
        b = 52 + i; s.riff(b, R[(0, 2, 0, 3)[i % 4]], .23); s.beat(b, 'run' if i < 4 else 'blast'); i % 2 == 0 and s.hit(b, .4); i == 7 and s.fill(b, 4); L = ('D5 A5 Eb6 D6 A5 Ab5 A5 Bb5 A5 F5 E5 Eb5 D5 F5 Ab5 A5', 'Eb6 D6 Db6 D6 Bb5 A5 Ab5 A5 F5 Ab5 G5 Eb5 F5 E5 Eb5 Db5')[i % 2].split()
        for k, w in enumerate(L):
            if i in (0, 1, 4, 6, 7): s.put(lead(semi(w, -12), s.S * 1.05, semi(L[k - 1], -12) if k else '', 1), s.b(b, k), .25, -.35, .3)
            if i in (2, 3, 5, 6, 7): s.put(bow(w, s.S * 1.05, L[k - 1] if k else '', 1.0), s.b(b, k), .32, .35, .35)
    for i in range(4):
        b = 60 + i
        for k in ((0, 3, 6, 10, 12, 14), (0, 3, 6, 8, 9, 10, 11), (0, 3, 6, 10, 12, 14), (0,))[i]: [s.put(chug(('D2', x, 'D3'), s.S * 1.8, True), s.b(b, k), .29, p, .1) for x, p in (('A2', -.5), ('Ab2', .5))]; s.put(kick(), s.b(b, k), .8, 0, .05); s.put(plate(), s.b(b, k), .3, 0, .3); s.fists(b, (k,), 'D2', .18); s.put(hive('D4' if k % 4 else 'Eb4', s.S * 2.2), s.b(b, k), .30, 0, .5)
    s.put(ther('Eb6', s.Q * 3.6, 'D5'), s.b(63, 1), .24, 0, .6); s.mad(63, .15, 3, 6, 40); s.hit(60, .6)
    return s.out(1.7, 5400, .42, ((57, 1.0, -6), (200, .7, -3), (600, 1.0, 3), (1700, 1.0, 2), (3200, .8, -1), (9000, 1.0, -5)), .82)


ALL = {'rage': ('shadow/rage', rage), 'vorn': ('vorn/battle', vorn), 'vorn2': ('vorn/rage', vorn2)}
def make(which, assets):
    f, how = ALL[which]; f = f'{assets}/sounds/{f}.ogg'; os.makedirs(os.path.dirname(f), exist_ok=True); x = how(); x = np.tanh(x * 1.9) * .86; w = f[:-4] + '.wav'
    with wave.open(w, 'wb') as q: q.setnchannels(2); q.setsampwidth(2); q.setframerate(SR); q.writeframes((x.T * 32000).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-v', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', f], check=True, stdin=subprocess.DEVNULL); os.remove(w); return x
if __name__ == '__main__':
    for n in sys.argv[2:] or ALL:
        x = make(n, sys.argv[1]); y = x.mean(0); p = np.abs(np.fft.rfft(y)) ** 2; q = np.fft.rfftfreq(len(y), 1 / SR); c = [int(round(100 * p[(q >= a) & (q < b)].sum() / p.sum())) for a, b in ((0, 80), (80, 250), (250, 1000), (1000, 4000), (4000, 16000))]
        print(n, round(len(y) / SR, 1), 's bands', c, 'loud', [float(round(np.sqrt((z ** 2).mean()), 2)) for z in np.array_split(y, 16)], flush=True)
