"""6.7: WHEN IT GETS WORSE. The owner: "Dread shadow fights should transition into a phase 2 (with desperate violin and electric guitar riffs, and more chaotic piano keys). Same for elite vorn (though with Vorn armada motifs)"; "Menacing, they have their own boss bar and intense alien music".
  rage     a Dread Shadow's second half: 184, in D. Guitars, a violin that knows it's losing, a piano nobody's holding on to; and the Undercrown's motif (S, tools/sovereign_music.py), at last on top of all of it.
  vorn     an Elite of the Vorn, which is a suit with somebody small in it: 132, in Gb. Feet, pistons, a bass with a mouth; MECH, which is the machine's; TOY, which is his.
  vorn2    and enraged: 174, all of that on guitars, violin and a piano, with the drums cut to pieces; and he's enjoying it more than ever.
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

# ---- the suits' own. The owner, of the first ones (which were the Armada's tunes, put together differently): "the elite vorn themes just sound like another vexis battle theme... The dread shadow has its own theme with undercrown motifs mixed in. So it's unique and menacing." So: Gb, not D; feet and pistons, not a sequencer;
# a tune that belongs to the machine (MECH: a half step up, a tritone, and back down in half steps, like something being wound) and one that belongs to whoever's driving it (TOY: he's having a lovely time). The hive's Call goes by once, underneath, if you're listening for it.
MECH = mel('Gb3:3 G3:1 Db4:2 C4:2 A3:3 Bb3:1 Gb3:4 Gb3:3 G3:1 E4:2 Eb4:2 Db4:1 C4:1 Bb3:1 A3:1 Gb3:4')
TOY = mel('Db6:.5 Db6:.5 E6:.5 Db6:.5 C6:1 A5:1 Bb5:.5 Bb5:.5 Db6:.5 Bb5:.5 A5:1 Gb5:1 A5:.5 C6:.5 Eb6:.5 E6:.5 G6:1 Eb6:1 Db6:.5 C6:.5 Bb5:.5 A5:.5 Gb5:2')
@once
def growl(note, n, rate, wide):                                                      # (a bass with a mouth: it opens and shuts, so many times to the note)
    t = ar(n); f = hz(note); x = _saw(f, n, (-.008, -.003, .002, .007), 90) + .8 * np.sign(np.sin(2 * np.pi * f * .5 * t)); m = .5 - .5 * np.cos(2 * np.pi * rate * t / n); o = np.zeros(len(t))
    for i, (lo, hi) in enumerate(((90, 260), (260, 620), (620, 1300), (1300, 2600 + wide * 1200))): o += band(x, lo, hi) * np.clip(m * 4.2 - i * .9 + (.9 if i == 0 else 0), 0, 1) * (1, 1.5, 1.7, 1.3)[i]
    return edge(np.tanh((o + .5 * np.sin(2 * np.pi * f * t)) * 1.9), .006, .04)
@once
def stomp(k): return edge(env(tone(1.0, 105 * k, 30, shape=.35), .001, .19) * 1.7 + env(low(noise(1.0, 71), 700) * 3, .001, .05) + sum(np.sin(2 * np.pi * 173 * k * q * ar(1.0) + q) * np.exp(-ar(1.0) / d) for q, d in ((1, .12), (2.41, .09), (3.9, .07), (6.2, .03))) * .35, .001, .2)
@once
def steam(n): return edge(band(noise(n, 72), 2600, 11000) * np.exp(-ar(n) / (n * .4)), .02, .05)
@once
def cog(k): t = ar(.16); return env(sum(np.sin(2 * np.pi * 760 * k * q * t) for q in (1, 1.53, 2.77, 4.1)) * .4 + band(noise(.16, 73), 2000, 9000) * .5, .001, .018)
@once
def toy(note):                                                                       # (a music box, that's been dropped)
    f = hz(note) * 1.006; t = ar(1.2); return edge(sum(g * np.sin(2 * np.pi * f * k * (1 + .004 * np.sin(2 * np.pi * 7 * t)) * t) * np.exp(-t / d) for k, g, d in ((1, 1, .28), (2.92, .5, .09), (5.7, .25, .04))) + .1 * band(noise(1.2, 74), 3000, 9000) * np.exp(-t / .006), .001, .1)
@once
def vox(note, n, v):                                                                 # (what the suit says, through whatever it says it through)
    f = hz(note); t = ar(n); x = np.sign(np.sin(2 * np.pi * f * t)) + _saw(f * 1.005, n, (-.004, .004), 75); a, b, c = ((760, 1150, 2600), (400, 850, 2400), (320, 2100, 2900), (520, 980, 2500))[v]; o = band(x, a * .82, a * 1.2) * 1.6 + band(x, b * .88, b * 1.14) * 1.2 + band(x, c * .92, c * 1.1) * .7 + low(x, 180) * .4; return edge(np.tanh(o * 1.6), .008, .03) * (1 + .5 * np.sin(2 * np.pi * 47 * t))
GR = ('Gb1:3:2 Gb1:3:3 -:2 Gb1:2:1 A1:2:2 G1:4:4', 'Gb1:3:2 Gb1:3:3 -:2 C2:2:2 Bb1:2:2 A1:4:1', 'E1:3:2 E1:3:3 -:2 E1:2:1 G1:2:2 F1:4:4', 'Gb1:3:2 Gb1:3:3 -:2 Db2:2:2 C2:2:2 A1:4:6')
def _groove(s, b, i, g, wide=0):
    q = 0
    for w in GR[i % 4].split():
        p = w.split(':'); n = int(p[1])
        if p[0] != '-': s.put(growl(p[0], n * s.S * .96, int(p[2]), wide), s.b(b, q), g, 0, .05)
        q += n
def _feet(s, b, g, more=0):                                                          # (one foot; and the other one; and everything that has to move for that to happen)
    s.put(stomp(1.0), s.b(b), g, -.15, .3); s.put(stomp(.88), s.b(b, 8), g, .15, .3); s.put(steam(s.S * 3), s.b(b, 5), g * .22, -.6, .4); s.put(steam(s.S * 3), s.b(b, 13), g * .22, .6, .4)
    for k in range(0, 16, 2 if more else 4): s.put(cog(1 if k % 8 else .8), s.b(b, k), g * .16, (-.5, .5)[k // 2 % 2], .2)
    if more: [s.put(plate(), s.b(b, k), g * .26, (.6, -.6)[k // 8], .3) for k in (4, 12)]; [s.put(kick(), s.b(b, k), g * .8, 0, .03) for k in (0, 3, 8, 11, 14)]; [s.put(snare(), s.b(b, k), g * .75, 0, .25) for k in (4, 12)]
def _toy(s, bar, g, k=1.0, o=0, off=0, wet=.5, pan=.4): s.line(bar, TOY, lambda w, n: toy(w), g, k, o, pan, wet, off=off)

def vorn():
    s = Song(132, 56)
    for i in range(4): s.put(stomp(1.0), s.b(i), .30 + .14 * i, -.2, .6 - .1 * i); s.put(stomp(.88), s.b(i, 8), .34 + .14 * i, .2, .6 - .1 * i); s.put(steam(s.S * 4), s.b(i, 12), .10 + .02 * i, .6, .5); s.put(boom(), s.b(i), .12 + .06 * i, 0, .4)
    _toy(s, 1, .16, wet=.9, pan=.7); s.put(growl('Gb1', s.Q * 4, 7, 1), s.b(3), .34, 0, .1); s.fill(3, 12)
    for i in range(8):                                                               # it's walking. It isn't walking fast
        b = 4 + i; _feet(s, b, .66, i >= 4); _groove(s, b, i, .44, i >= 4); i % 4 == 0 and s.hit(b, .4)
        for k, v in ((0, 0), (3, 1), (6, 2)) if i % 4 == 1 else ((8, 3), (10, 0), (12, 1), (14, 1)) if i % 4 == 3 else (): s.put(vox('Gb3' if k != 6 else 'A3', s.S * 2.4, v), s.b(b, k), .28, (-.4, .4)[k % 4 // 2], .35)
    for i in range(8):                                                               # what it is
        b = 12 + i; _feet(s, b, .64, 1); _groove(s, b, i, .32); i % 4 == 0 and s.hit(b, .5); i == 7 and s.fill(b)
    s.line(12, MECH, lambda w, n: brass(w, n, 1.7), .42, 1, 0, -.2, .3); s.line(12, MECH, lambda w, n: chug((semi(w, -12), semi(w, -5), w), n, True), .22, 1, 0, -.5, .1); s.line(12, MECH, lambda w, n: chug((semi(w, -12), semi(w, -5), w), n * .99, True), .22, 1, 0, .5, .1); s.line(12, MECH, lambda w, n: brass(w, n, 1.2), .30, 1, -1, .2, .3)
    for i in range(8):                                                               # who it is
        b = 20 + i; [s.put(cog(1.2 if k % 4 else .7), s.b(b, k), .17, .7 * np.sin(k), .4) for k in range(0, 16, 2)]; s.put(growl('Gb1' if i % 4 < 2 else 'E1', s.Q * 3.9, (3, 5, 4, 9)[i % 4], 1), s.b(b), .34, 0, .08); i % 2 == 1 and s.put(stomp(.8), s.b(b, 12), .5, 0, .4); i % 4 == 0 and s.hit(b, .35)
        if i >= 4: [s.put(strg('Gb4' if k % 2 else 'G4', s.S * .9, .8), s.b(b, k), .05 + .012 * i, (.6, -.6)[k % 2], .4) for k in range(16)]
    _toy(s, 20, .40); _toy(s, 24, .40, off=1); s.line(24, TOY, lambda w, n: vox(semi(w, -24), min(n, .6) * .9, 1), .20, 1, 0, -.4, .4, off=1)
    for i in range(8):                                                               # sevens and nines: it's got its stride, and it isn't yours
        b = 28 + i; i % 4 == 0 and s.hit(b, .5); i == 7 and s.fill(b, 4)
        for k in (0, 3, 6, 10, 12) if i % 2 == 0 else (2, 5, 8, 11, 14): s.put(stomp(1.0 if k % 2 else .9), s.b(b, k), .52, (k % 3 - 1) * .3, .2); s.put(chug(('Gb1', 'Db2', 'Gb2') if i % 4 < 2 else ('E1', 'B1', 'E2') if i % 4 == 2 else ('A1', 'Eb2', 'A2'), s.S * 2.2, True), s.b(b, k), .22, -.55, .06); s.put(chug(('Gb1', 'C2', 'Gb2') if i % 4 < 2 else ('E1', 'Bb1', 'E2') if i % 4 == 2 else ('A1', 'E2', 'A2'), s.S * 2.2, True), s.b(b, k), .22, .55, .06)
        [s.put(snare(), s.b(b, k), .44, 0, .25) for k in (4, 12)]; [s.put(cog(1.0), s.b(b, k), .14, .5, .2) for k in range(0, 16, 1 if i >= 4 else 2)]; [s.put(growl('Gb1', s.S * 1.9, 1, 1), s.b(b, k), .26, 0, .04) for k in (0, 6, 12)]
    s.line(28, MECH, lambda w, n: strg(up(w), n, .9), .34, .5, 0, .5, .35); s.line(30, MECH, lambda w, n: strg(up(w), n, .9), .34, .5, 0, -.5, .35, off=-5); s.line(32, MECH, lambda w, n: strg(up(w), n, .9), .36, .5, 0, .5, .35); s.line(32, MECH, lambda w, n: brass(w, n, 1.5), .30, .5, 0, 0, .3)
    for i in range(16):                                                              # and there's nothing you can do about either of them
        b = 36 + i; _feet(s, b, .60, 1); _groove(s, b, i, .30, 1); i % 2 == 0 and s.hit(b, .42); i % 4 == 3 and s.fill(b); [s.put(chant(w, s.S * 3, v), s.b(b, k), .24, p, .4) for k, v in ((0, 1), (6, 0), (10, 2)) for w, p in (('Gb2', -.4), ('Db3', .4), ('Gb3', 0))]
        if i >= 8: [s.put(acid(('Gb3', 'A3', 'C4', 'Db4', 'G4', 'Gb4', 'C4', 'A3')[k % 8], s.S * .9, 1500 + 200 * (k % 5), 1.3), s.b(b, k), .11, (.7, -.7)[k % 2], .3) for k in range(16)]
    for b0 in (36, 44): s.line(b0, MECH, lambda w, n: brass(w, n, 1.8), .36, 1, 0, -.2, .35); s.line(b0, MECH, lambda w, n: voices(up(w), n), .34, 1, 0, .2, .5); s.line(b0, MECH, lambda w, n: chug((semi(w, -12), semi(w, -5), w), n, True), .20, 1, 0, .5, .08); s.line(b0, MECH, lambda w, n: chug((semi(w, -12), semi(w, -5), w), n * .99, True), .20, 1, 0, -.5, .08)
    # (the owner: "The elite vorn songs are missing the therumin": it sings what the machine sings, high and all in one breath; and by itself, what the little one hums, slowed right down)
    s.line(20, mel('Db5:4 E5:2 Eb5:2 C5:3 A4:1 Bb4:4 Db5:2 G5:4 Gb5:2 Eb5:2 E5:2 Db5:4'), lambda w, n, f: ther(w, n, f), .30, 1, 0, -.35, .7, glide=True); s.line(28, MECH, lambda w, n, f: ther(up(w, 2), n, f), .22, 1, 0, .2, .6, glide=True)
    for b0, g in ((36, .24), (44, .30)): s.line(b0, MECH, lambda w, n, f: ther(up(w, 2), n, f), g, 1, 0, (-.4, .4)[b0 > 40], .55, glide=True)
    s.line(44, mel('Db6:4 C6:2 A5:2 Bb5:6 A5:2 Gb5:4 G5:2 E6:2 Eb6:4 Db6:4'), lambda w, n, f: ther(w, n, f), .16, 1, 0, .6, .7, glide=True); s.put(ther('Gb5', s.Q * 7, 'Gb3'), s.b(2), .20, .5, .8); s.put(ther('Gb4', s.Q * 7, 'E6'), s.b(54), .20, -.5, .8)
    _toy(s, 44, .26, 1.0, 0, 0, .4, .6); _toy(s, 48, .28, 1.0, 0, 0, .4, -.6); s.line(48, CALL, lambda w, n: hive(w, n), .16, 2, -1, -.3, .7, off=4)
    for i in range(4): b = 52 + i; _feet(s, b, .62 - .06 * i, i < 2); _groove(s, b, i, .30 - .05 * i, 1)
    _toy(s, 53, .20, wet=.8); s.put(slide('Gb2', 'C5', s.Q * 4, 12), s.b(55), .10, 0, .5)
    return s.out(1.7, 5600, .40, ((55, 1.0, -5), (170, .7, -2), (650, 1.0, 3), (1900, 1.0, 3), (9000, 1.0, -4)), .82)

BREAK = ((0, 0), (4, 1), (6, 0), (7, 1), (10, 0), (12, 1), (15, 1)), ((0, 0), (2, 0), (4, 1), (7, 1), (9, 1), (10, 0), (12, 1), (14, 1))
def vorn2():
    s = Song(174, 72)
    def brk(b, i, g):
        for k, w in BREAK[i % 2]: s.put(snare() if w else kick(), s.b(b, k), g * (1 if k in (0, 4, 10, 12) else .55), .1 * (w - .5), .15)
        for k in range(16): s.put(hat(k % 8 == 6), s.b(b, k), g * (.32 if k % 4 == 0 else .20), (.5, -.4)[k % 2], .05)
        s.put(stomp(1.0), s.b(b), g * .62, 0, .2); s.put(stomp(.88), s.b(b, 8), g * .5, 0, .2)
    R = ('Gb1 Gb1 Gb1!2 Gb1 G1!2 Gb1 Gb1 C2!3 A1!2 Gb1 Gb1', 'Gb1 Gb1 Gb1!2 Gb1 Bb1!2 A1 G1 Gb1!3 E1!2 Gb1 Gb1', 'E1 E1 E1!2 E1 F1!2 E1 E1 Bb1!3 G1!2 E1 E1', 'A1 A1 A1!2 A1 Bb1!2 A1 A1 Eb2!3 Db2!2 C2 Bb1')
    s.hit(0, .9)
    for i in range(4): s.riff(i, R[i], .28, .75); s.put(stomp(1.0), s.b(i), .7, 0, .3); s.put(stomp(.88), s.b(i, 8), .7, 0, .3); s.fists(i, (0, 6, 11), 'Gb2', .18)
    _toy(s, 0, .26, 1.0, 0, 0, .5); s.fill(3, 4)
    for i in range(8): b = 4 + i; brk(b, i, .62); s.riff(b, R[i % 4], .20); _groove(s, b, i, .24, 1); i % 4 == 0 and s.hit(b); i % 4 == 3 and s.fill(b, 10); i % 2 and s.mad(b, .13, chord='Gb A C Db Eb G')
    s.line(4, MECH, lambda w, n, f: lead(w, n, f, 2), .30, 1, 0, -.25, .3, glide=True); s.line(4, MECH, lambda w, n: brass(w, n, 1.6), .24, 1, 0, .2, .3)
    for i in range(8): b = 12 + i; brk(b, i + 1, .60); s.riff(b, R[(i + 2) % 4], .20); s.mad(b, .24, 4, 7, 32 if i % 2 == 0 else 48, 'Gb A C Db Eb G' if i % 4 < 2 else 'E G Bb B Db F'); i % 4 == 0 and s.hit(b); i % 4 == 3 and s.fill(b, 10)
    s.line(12, mel('Gb5:2 G5:1 Gb5:.5 E5:.5 Db6:3 C6:.5 Bb5:.5 A5:2 C6:1 Eb6:1 E6:3 Eb6:1 Db6:1.5 C6:.5 A5:1 G5:1 Gb5:2 A5:1 C6:1 G6:3 Gb6:1 E6:1 Eb6:1 Db6:2'), lambda w, n, f: bow(w, n, f, .95), .40, 1, 0, .2, .42, glide=True)
    for i in range(8):                                                               # (half as fast: it's got hold of you, and he's humming)
        b = 20 + i; i % 2 == 0 and s.hit(b, .5); s.put(stomp(1.0), s.b(b), .8, 0, .3); s.put(snare(), s.b(b, 8), .7, 0, .4); s.put(stomp(.8), s.b(b, 14), .5, .2, .3); s.put(growl(('Gb1', 'Gb1', 'E1', 'A1')[i % 4], s.Q * 3.9, (4, 6, 3, 12)[i % 4], 1), s.b(b), .40, 0, .06); [s.put(chug((r, semi(r, 7), up(r)), s.S * 7, True), s.b(b, k), .20, p, .1) for r in (('Gb1', 'Gb1', 'E1', 'A1')[i % 4],) for k in (0, 8) for p in (-.6, .6)]; [s.put(cog(1.1), s.b(b, k), .15, .6 * np.sin(k), .3) for k in range(0, 16, 2)]
    _toy(s, 20, .42, 1.0, 0, 0, .55, .3); _toy(s, 24, .42, 1.0, 0, 1, .55, -.3); s.line(20, MECH, lambda w, n: voices(w, n), .36, 1, 0, 0, .6); s.line(24, mel('Db6:3 C6:1 E6:3 Eb6:1 G6:2 Gb6:1 E6:1 Db6:2 C6:2'), lambda w, n, f: bow(w, n, f, 1.0), .28, 1, 0, .4, .5, glide=True)
    s.line(20, mel('Gb5:3 G5:1 Db6:4 C6:3 A5:1 Bb5:4 Gb5:2 E6:3 Eb6:1 Db6:2 C6:2 A5:2 Gb5:4'), lambda w, n, f: ther(w, n, f), .32, 1, 0, -.3, .65, glide=True); s.line(12, MECH, lambda w, n, f: ther(up(w, 2), n, f), .20, 1, 0, -.4, .5, glide=True); s.put(ther('Gb6', s.Q * 15, 'Gb4'), s.b(0), .16, .5, .7)
    for i in range(8):
        b = 28 + i; w = ('Gb2', 'G2', 'Ab2', 'A2', 'Bb2', 'B2', 'C3', 'Db3')[i]; brk(b, i, .40 + .03 * i) if i < 5 else s.beat(b, 'blast'); s.mad(b, .10 + .022 * i, chord='Gb A C Db Eb G'); i % 2 == 0 and s.hit(b, .36 + .03 * i); i == 7 and s.fill(b, 0); s.put(bow(up(w, 3), s.Q * 4, semi(up(w, 3), -3), 1.0), s.b(b), .18 + .02 * i, 0, .5)
        for k in range(16): s.put(chug((semi(w, -12), semi(w, -6), w), s.S * .9, True), s.b(b, k), .10 + .011 * i, (-.6, .6)[k % 2], .06)
        [s.put(vox(up(w), s.S * 2.4, v), s.b(b, k), .24, (-.4, .4)[v % 2], .3) for k, v in ((0, 0), (4, 1), (8, 2), (12, 3))]
    for b0, off in ((36, 0), (44, 0), (52, 1)):                                      # (everything; and then everything, up a notch)
        for i in range(8): b = b0 + i; brk(b, i, .62); s.riff(b, ' '.join(q if q == '-' else semi(q.split('!')[0], off) + (('!' + q.split('!')[1]) if '!' in q else '') for q in R[i % 4].split()), .19); s.mad(b, .13 if b0 == 36 else .18, 4, 7, 32, ' '.join(semi(q + '4', off)[:-1] for q in 'Gb A C Db Eb G'.split())); i % 2 == 0 and s.hit(b, .42); i % 4 == 3 and s.fill(b, 10); b0 >= 44 and [s.put(chant(semi(w, off), s.S * 3, v), s.b(b, k), .22, p, .4) for k, v in ((0, 1), (6, 0), (10, 2)) for w, p in (('Gb2', -.4), ('Db3', .4))]
        s.line(b0, MECH, lambda w, n, f: lead(w, n, f, 2), .30, 1, 0, -.3, .28, off=off, glide=True); s.line(b0, MECH, lambda w, n: brass(w, n, 1.8), .26, 1, 0, .1, .3, off=off); s.line(b0, MECH, lambda w, n: voices(up(w), n), .27, 1, 0, .3, .5, off=off); b0 >= 44 and s.line(b0, MECH, lambda w, n, f: bow(up(w), n, f, 1.0), .30, 1, 1, .35, .4, off=off + 3, glide=True)
        s.line(b0, MECH, lambda w, n, f: ther(up(w, 2), n, f), .22 + .04 * (b0 >= 44), 1, 0, .45, .5, off=off, glide=True)
        b0 >= 44 and (_toy(s, b0, .24, 1.0, 0, off, .35, .7), _toy(s, b0 + 4, .24, 1.0, 0, off, .35, -.7))
    # (the owner: "the armada vorn motif can be a bit stronger in phase 2, just not overpowering": the Call, that you can hear now; and the first half of the Admiral's own tune, low in the horns and up in the theremin, under theirs)
    s.line(20, CALL, lambda w, n: hive(w, n), .26, 2, -1, .4, .65, off=4); s.line(44, CALL, lambda w, n: hive(w, n), .24, 1, -1, -.4, .6, off=4); s.line(56, CALL, lambda w, n: hive(w, n), .28, 2, -1, -.3, .65, off=5)
    for b0, off, g in ((40, 4, .20), (48, 4, .25), (64, 4, .22)): s.line(b0, V, lambda w, n: brass(w, n, 1.5), g, 1, -1, .35, .35, off=off, till=16); s.line(b0, V, lambda w, n, f: ther(w, n, f), g * .55, 1, 1, -.5, .6, off=off, till=16, glide=True)
    for i in range(8):                                                               # guitar, violin, guitar, violin, and him
        b = 60 + i; brk(b, i, .60) if i < 6 else s.beat(b, 'blast'); s.riff(b, R[i % 4], .19); i % 2 == 0 and s.hit(b, .4); i == 7 and s.fill(b, 4); L = ('Gb5 A5 C6 Db6 Eb6 Db6 C6 A5 G5 Bb5 Db6 E6 Eb6 C6 A5 Gb5', 'E6 Eb6 Db6 C6 Bb5 A5 G5 Gb5 A5 C6 Eb6 G6 Gb6 Eb6 C6 A5')[i % 2].split()
        for k, w in enumerate(L):
            if i in (0, 1, 4, 6, 7): s.put(lead(semi(w, -12), s.S * 1.05, semi(L[k - 1], -12) if k else '', 1), s.b(b, k), .25, -.35, .3)
            if i in (2, 3, 5, 6, 7): s.put(bow(w, s.S * 1.05, L[k - 1] if k else '', 1.0), s.b(b, k), .32, .35, .35)
    for i in range(4):
        b = 68 + i
        for k in ((0, 3, 6, 10, 12, 14), (0, 3, 6, 8, 9, 10, 11), (0, 3, 6, 10, 12, 14), (0,))[i]: [s.put(chug(('Gb1', x, 'Gb2'), s.S * 1.8, True), s.b(b, k), .28, p, .1) for x, p in (('Db2', -.5), ('C2', .5))]; s.put(stomp(1.0), s.b(b, k), .7, 0, .15); s.put(plate(), s.b(b, k), .25, 0, .3); s.fists(b, (k,), 'Gb2', .16); s.put(vox('Gb3', s.S * 1.9, k % 4), s.b(b, k), .26, 0, .3)
    s.line(60, mel('Gb5:4 C6:4 A5:4 Eb6:4 Db6:6 G6:2 Gb6:8'), lambda w, n, f: ther(w, n, f), .24, 1, 0, 0, .6, glide=True); s.put(ther('Gb4', s.Q * 6, 'G6'), s.b(70, 8), .22, 0, .7)
    _toy(s, 71, .30, .5, 0, 0, .7); s.hit(68, .6)
    return s.out(1.5, 5600, .38, ((57, 1.0, -6), (190, .7, -3), (620, 1.0, 3), (1800, 1.0, 2), (3200, .8, -1), (9000, 1.0, -5)), .82)


ALL = {'rage': ('shadow/rage', rage), 'vorn': ('vorn/battle', vorn), 'vorn2': ('vorn/rage', vorn2)}
def make(which, assets):
    f, how = ALL[which]; f = f'{assets}/sounds/{f}.ogg'; os.makedirs(os.path.dirname(f), exist_ok=True); x = how(); x = np.tanh(x * 1.9) * .86; w = f[:-4] + '.wav'
    with wave.open(w, 'wb') as q: q.setnchannels(2); q.setsampwidth(2); q.setframerate(SR); q.writeframes((x.T * 32000).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-v', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', f], check=True, stdin=subprocess.DEVNULL); os.remove(w); return x
if __name__ == '__main__':
    for n in sys.argv[2:] or ALL:
        x = make(n, sys.argv[1]); y = x.mean(0); p = np.abs(np.fft.rfft(y)) ** 2; q = np.fft.rfftfreq(len(y), 1 / SR); c = [int(round(100 * p[(q >= a) & (q < b)].sum() / p.sum())) for a, b in ((0, 80), (80, 250), (250, 1000), (1000, 4000), (4000, 16000))]
        print(n, round(len(y) / SR, 1), 's bands', c, 'loud', [float(round(np.sqrt((z ** 2).mean()), 2)) for z in np.array_split(y, 16)], flush=True)
