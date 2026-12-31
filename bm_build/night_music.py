"""6.6: MUSIC FOR THE SPECIAL NIGHTS. The owner: "add ambient music for each custom night, minus dread nights (tracks that play in custom structures override these)". Written here, and nobody else's; quiet, slow and round and round, for walking about under:
  blood    a Blood Moon: a music box with some of its notes gone wrong, over a heartbeat, a bell a long way off, and people singing who aren't there (C minor, leaning on Db and Gb)
  lucky    a Lucky Night: a harp and a celesta, a flute that has all night, and everything glittering (G, with the raised fourth)
  invasion an Invasion Night: something humming overhead, signals that aren't ours, and a theremin (A minor, 92)
`python3 night_music.py <folder> [which]` ; shadow_art.apply makes any that isn't there. The client plays them (life/NightMusic)."""
import os, subprocess, sys, wave
import numpy as np
from shadow_art import SR, env, noise, low, band, tone
from shadow_music import hz, once, _saw, taiko, boom

ar = lambda n: np.arange(int(SR * n)) / SR
def edge(x, a, r): t = np.arange(len(x)) / SR; return x * np.minimum(1, t / a) * np.minimum(1, (len(x) - np.arange(len(x))) / SR / r)
@once
def box(note, cents=0):                                                             # (a music box; celesta, an octave up and clean)
    f = hz(note) * 2 ** (cents / 1200); t = ar(2.6); return edge(sum(g * np.sin(2 * np.pi * f * k * t) * np.exp(-t / d) for k, g, d in ((1, 1, .75), (2.76, .32, .22), (5.4, .16, .09), (8.9, .06, .04))) + .05 * band(noise(2.6, 31), 3000, 9000) * np.exp(-t / .008), .001, .2)
@once
def harp(note):
    f = hz(note); t = ar(2.8); d = 1.5 * (220 / f) ** .35; return edge(sum(np.sin(2 * np.pi * f * k * t * (1 + .00012 * k * k)) / k ** 1.25 * np.exp(-t * (1 + .55 * k) / d) * abs(np.sin(np.pi * k * .23)) for k in range(1, 11)) * 1.5, .002, .3)
@once
def pad(notes, n, cut, a=1.2):
    o = sum(_saw(hz(w), n, (-.0045, -.0015, .002, .005), 40 + i) for i, w in enumerate(notes)) / len(notes) ** .5; return edge(low(o, cut), a, a * 1.1)
@once
def choir(note, n, a=1.1):
    r = np.random.default_rng(int(hz(note) * 3)); t = ar(n); o = np.zeros(len(t))
    for i in range(8): g = hz(note) * (1 + r.normal(0, .004)); o += 2 * ((g * t + .0009 * g * np.sin(2 * np.pi * r.uniform(4.2, 5.4) * t + r.uniform(0, 6)) / 5 + r.random()) % 1) - 1
    return edge((low(band(o, 300, 720) * 1.2 + band(o, 850, 1200) * .55, 1700) + low(o, 260) * .35) / 6, a, a)
@once
def flute(note, n):
    f = hz(note); t = ar(n); v = np.minimum(1, np.maximum(0, t - .25) / .5); p = 2 * np.pi * f * (t + .00055 * v * np.sin(2 * np.pi * 4.8 * t)); return edge(np.sin(p) + .28 * np.sin(2 * p) + .1 * np.sin(3 * p) + .22 * band(noise(n, 51), f * .9, f * 2.6), .09, .16) * (.9 + .1 * np.sin(2 * np.pi * 4.8 * t) * v)
@once
def sub(note, n, a=.05): f = hz(note); t = ar(n); return edge(np.sin(2 * np.pi * f * t) + .35 * np.sin(4 * np.pi * f * t) + .15 * np.sin(6 * np.pi * f * t), a, min(.4, n / 3))
@once
def bell(note): f = hz(note); t = ar(7); return edge(sum(g * np.sin(2 * np.pi * f * k * t + k) * np.exp(-t / d) for k, g, d in ((.5, .5, 3.4), (1, .8, 2.6), (1.19, .6, 2), (1.5, .35, 1.4), (2, .6, 1.2), (2.74, .3, .7), (3.76, .2, .4), (5.1, .1, .25))), .004, 1)
@once
def beat(): return env(tone(.5, 78, 40, shape=.5), .008, .12) * 1.3 + env(low(noise(.5, 27), 260) * 2.2, .006, .05)
@once
def bow(f0, n, seed):                                                               # (something metal, drawn across something metal)
    t = ar(n); r = np.random.default_rng(seed); x = noise(n, seed); o = sum(band(x, f0 * k * .992, f0 * k * 1.008) * g * (.6 + .4 * np.sin(2 * np.pi * r.uniform(.2, .7) * t + r.uniform(0, 6))) for k, g in ((1, 1), (1.48, .8), (2.09, .7), (2.96, .5), (4.1, .3))); return edge(o / (np.abs(o).max() + 1e-9), n * .4, n * .4)
def air(n, seed, lo, hi, rate): t = ar(n); x = noise(n, seed); m = .5 + .5 * np.sin(2 * np.pi * t * round(rate * n) / n + seed); return band(x, lo, hi) * (.25 + .75 * m ** 2)


class Mix:
    def __init__(s, T, tail=8.0): s.T = T; s.L = int(SR * T); s.D = np.zeros((2, s.L + int(SR * tail) + SR)); s.W = np.zeros_like(s.D)
    def put(s, x, t, g=1.0, pan=0.0, wet=.4):
        i = int(round(t * SR)); x = x[:max(0, s.D.shape[1] - i)]
        for c, k in ((0, np.cos((pan + 1) * np.pi / 4) * 1.2), (1, np.sin((pan + 1) * np.pi / 4) * 1.2)): s.D[c, i:i + len(x)] += x * g * k; s.W[c, i:i + len(x)] += x * g * k * wet
    def out(s, size, damp, wet, eqs, top):
        o = []; ir = [low(noise(size, 80 + c) * np.exp(-ar(size) / (size / 4.2)), damp) for c in (0, 1)]
        for c in (0, 1):
            m = s.D.shape[1] + len(ir[c]) - 1; w = np.fft.irfft(np.fft.rfft(s.W[c], m) * np.fft.rfft(ir[c], m), m)[:s.D.shape[1]]; w *= wet * s.D[c].std() / (w.std() + 1e-9)
            x = s.D[c] + w; e = x[s.L:s.L * 2]; x = x[:s.L].copy(); x[:len(e)] += e; o.append(x)                        # (what rings on past the end is there at the start: it goes round without a seam)
        x = np.array(o); f = np.fft.rfftfreq(x.shape[1], 1 / SR); h = (f > 28) * 1.0
        for c, w, db in eqs: h = h * (1 + (10 ** (db / 20) - 1) * np.exp(-(np.log2(np.maximum(f, 1) / c) / w) ** 2))
        x = np.fft.irfft(np.fft.rfft(x) * h, x.shape[1]); x /= np.percentile(np.abs(x), 99.7); return np.tanh(x * .9) * top


def blood():
    Q = 60 / 54; B = 4 * Q; bars = 28; m = Mix(B * bars); r = np.random.default_rng(13); T = m.T
    m.put(air(T, 61, 180, 900, .07), 0, .10, -.5, .3); m.put(air(T, 62, 400, 1800, .05), 0, .05, .6, .3)
    for b in range(0, bars, 4): m.put(pad(('C2', 'G2', 'C3'), B * 4.4, 420, 3.0), b * B, .30, 0, .3); m.put(sub('C1' if b % 8 == 0 else 'Db1', B * 4.1, 2.0), b * B, .26, 0, .05)
    for b in range(bars):                                                           # (its heart: it goes away, and it's always come back a little quicker)
        k = b % 14
        if k in (4, 5, 6): continue
        for q in (0, 2) if k < 10 else (0, 1, 2, 3): g = .5 if k < 10 else .62; m.put(beat(), (b * 4 + q) * Q, g, -.1, .15); m.put(beat(), (b * 4 + q + (.36 if k < 10 else .3)) * Q, g * .62, .1, .15)
    tune = ((('C5', 0), ('Eb5', 1), ('G5', 2), ('Gb5', 3), ('Eb5', 4), ('C5', 6)), (('Db5', 0), ('F5', 1), ('Ab5', 2), ('G5', 3), ('C5', 4.5)), (('G5', 0), ('Gb5', 1), ('Eb5', 2), ('C5', 3), ('Db5', 4), ('Gb4', 6)), (('C5', 0), ('B4', 1.5), ('C5', 3), ('Eb5', 3.5), ('G4', 5)))
    for i, b in enumerate((1, 3, 5, 7, 12, 14, 16, 18, 21, 23)):
        for w, q in tune[i % 4]:
            if r.random() < .08: continue                                           # (a tooth or two gone)
            t = (b * 4 + q + r.normal(0, .025)) * Q; m.put(box(w, float(r.choice((0, 0, 0, -28, 34)))), t, .26 * r.uniform(.75, 1.1), .35 * np.sin(i + q), .8)
            if i in (4, 5, 6, 7): m.put(box(w[:-1] + str(int(w[-1]) - 1), -12.0), t + .02, .16, -.4, .8)
    for b, ch in ((4, ('C4', 'Eb4', 'G4')), (6, ('Db4', 'F4', 'Ab4')), (10, ('C4', 'Gb4', 'A4')), (15, ('C4', 'Eb4', 'G4')), (17, ('Db4', 'Eb4', 'Ab4')), (19, ('B3', 'Eb4', 'Gb4')), (24, ('C4', 'Db4', 'G4')), (26, ('C4', 'Eb4', 'G4'))):
        for i, w in enumerate(ch): m.put(choir(w, B * 2.1, 1.9), b * B, .34, (-.6, .1, .6)[i], .8)
    for b in (0, 8, 13, 20, 25): m.put(bell('C3' if b != 13 else 'Gb3'), b * B, .20, .45 if b % 2 else -.45, .9)
    for i, b in enumerate((2, 9, 11, 17, 22, 26)): m.put(bow((330, 392, 277, 415, 311, 370)[i], B * 1.7, 90 + i), b * B + Q, .13, (-.7, .7)[i % 2], .9)
    for b in (0, 14): m.put(boom(), b * B, .42, 0, .6)
    return m.out(3.6, 3600, .75, ((60, 1.0, -4), (160, .8, -3), (650, 1.2, 2), (2200, 1.1, 7)), .62)


def lucky():
    Q = 60 / 76; B = 4 * Q; bars = 32; m = Mix(B * bars); r = np.random.default_rng(7)
    A = [('G2', 'G3 B3 D4 Gb4 A4'), ('E2', 'E3 B3 D4 Gb4 G4'), ('C3', 'C3 G3 B3 E4 Gb4'), ('D3', 'D3 A3 B3 E4 Gb4'), ('G2', 'G3 B3 D4 Gb4 A4'), ('B2', 'B2 Gb3 A3 D4 Gb4'), ('C3', 'C3 G3 B3 D4 E4'), ('D3', 'D3 A3 D4 E4 A4')]
    C = [('E2', 'E3 B3 D4 Gb4 G4'), ('C3', 'C3 G3 B3 D4 E4'), ('B2', 'B2 G3 D4 G4 A4'), ('A2', 'A2 G3 B3 C4 E4'), ('E2', 'E3 B3 D4 Gb4 B4'), ('C3', 'C3 G3 B3 E4 G4'), ('A2', 'A2 E3 G3 C4 E4'), ('D3', 'D3 A3 C4 E4 Gb4')]
    a = (('D5', 0, 2), ('E5', 2, 1), ('G5', 3, 1), ('Gb5', 4, 3), ('D5', 7, 1), ('E5', 8, 2), ('G5', 10, 1), ('B5', 11, 1), ('A5', 12, 4), ('B5', 16, 2), ('A5', 18, 1), ('G5', 19, 1), ('Gb5', 20, 3), ('D5', 23, 1), ('E5', 24, 2), ('D5', 26, 1), ('E5', 27, 1), ('D5', 28, 4))
    c = (('G5', 0, 3), ('Gb5', 3, 1), ('E5', 4, 2), ('D5', 6, 2), ('D5', 8, 2), ('G5', 10, 2), ('E5', 12, 4), ('B5', 16, 3), ('A5', 19, 1), ('G5', 20, 4), ('A5', 24, 2), ('G5', 26, 1), ('E5', 27, 1), ('Gb5', 28, 4))
    for b in range(bars):
        s = b // 8; root, ch = (A, A, C, A)[s][b % 8]; ch = ch.split(); m.put(pad(tuple(ch[1:]), B * 1.25, 900 + 250 * (s == 2), .9), b * B, .22, 0, .5); m.put(sub(root, B * .98, .08), b * B, .24, 0, .08)
        order = ((0, 1, 2, 3, 4, 3, 2, 1), (0, 2, 1, 3, 2, 4, 3, 2))[b % 2]
        for i, k in enumerate(order):
            if s == 0 and b < 2 and i % 2: continue
            m.put(harp(ch[k]), (b * 4 + i / 2) * Q + r.normal(0, .008), .34 * (1.15 if i == 0 else r.uniform(.7, .95)), -.35 + .1 * k, .45)
        if b % 4 == 3: [m.put(box(w), (b * 4 + 2 + i * .25) * Q, .06 + .008 * i, .7 - i * .15, .9) for i, w in enumerate(('D6', 'E6', 'Gb6', 'A6', 'B6', 'D7', 'E7', 'Gb7'))]      # (up it goes, like something falling the wrong way)
        for _ in range(3): m.put(box(str(r.choice(('G6', 'A6', 'B6', 'D7', 'E7')))), (b * 4 + float(r.integers(0, 16)) / 4) * Q, r.uniform(.02, .05), r.uniform(-.9, .9), 1.0)
    for s, tune, how in ((0, a, 'box'), (1, a, 'flute'), (2, c, 'both'), (3, a, 'both')):
        for w, q, n in tune:
            t = (s * 32 + q) * Q
            if how != 'flute': m.put(box(w), t, .24, .2, .7); m.put(box(w[:-1] + str(int(w[-1]) + 1)), t, .07, .3, .8)
            if how != 'box': m.put(flute(w, n * Q * 1.04), t, .20 if how == 'flute' else .15, -.15, .6)
    for b in range(16, 24): [m.put(choir(w, B * 1.2, .8), b * B, .14, (-.6, .6)[i], .8) for i, w in enumerate(C[b % 8][1].split()[2:4])]
    return m.out(2.6, 6500, .55, ((75, 1.0, -3), (260, .8, -3), (1600, 1.2, 2), (4200, 1.0, 3)), .60)


def invasion():
    Q = 60 / 92; B = 4 * Q; bars = 40; m = Mix(B * bars); r = np.random.default_rng(51); T = m.T; t = ar(T); k = lambda per: round(T / per) / T
    hum = sum(np.sin(2 * np.pi * (round(f * T) / T) * t + 1.2 * np.sin(2 * np.pi * k(p) * t)) * g for f, p, g in ((55.0, .74, .8), (82.5, .37, .4), (110.6, .5, .35), (165.4, .25, .2)))       # (whatever that is, it's right overhead)
    m.put(hum * (.45 + .55 * (.5 + .5 * np.sin(2 * np.pi * k(26) * t)) ** 2), 0, .16, 0, .3); m.put(air(T, 71, 900, 3200, .09), 0, .035, .5, .4)
    CH = (('A1', 'A3 C4 E4 B4'), ('F1', 'A3 C4 E4 B4'), ('D2', 'A3 D4 F4 B4'), ('E2', 'Ab3 D4 E4 B4')); th = ((('E5', 0, 6), ('F5', 6, 2), ('E5', 8, 5), ('C5', 13, 3)), (('A5', 0, 5), ('Ab5', 5, 3), ('E5', 8, 8)), (('C6', 0, 4), ('B5', 4, 4), ('F5', 8, 5), ('E5', 13, 3)))
    def blip(f, n): return edge(np.sign(np.sin(2 * np.pi * f * ar(n))) * .3 + np.sin(2 * np.pi * f * ar(n)) * .7, .002, .01)
    def ring(f, n, w): x = ar(n); return edge(np.sin(2 * np.pi * f * x) * np.sin(2 * np.pi * f * w * x) * np.exp(-x / .25), .002, .05)
    for b in range(bars):
        root, ch = CH[b // 2 % 4]; ch = ch.split(); s = b // 8; quiet = s == 2; f = hz(root)
        if not quiet:
            for i in range(8): x = _saw(f, Q * .46, (-.003, .004), 9); cut = 260 + 420 * (.5 + .5 * np.sin(2 * np.pi * (b * 8 + i) / 40)); m.put(edge(low(x, cut), .004, .06), (b * 4 + i / 2) * Q, .30 * (1.2 if i in (0, 3, 6) else .8), 0, .06)
        if b % 2 == 0: m.put(pad(tuple(ch), B * 2.3, 700 if quiet else 520, 1.4), b * B, .24, 0, .6)
        if s in (1, 3, 4):
            for i in range(16): j = (0, 2, 1, 3, 2, 0, 3, 1)[i % 8]; m.put(edge(low(np.sign(np.sin(2 * np.pi * hz(ch[j]) * 2 * ar(Q * .22))), 1500 + 900 * np.sin(2 * np.pi * (b * 16 + i) / 128)), .002, .08), (b * 4 + i / 4) * Q, .085 * (1.3 if i % 4 == 0 else 1), .6 * np.sin(i * .8), .6)
        if s != 2 and b % 2: [m.put(env(band(noise(.2, 24), 6500, 13000), .001, .02), (b * 4 + q) * Q, .10, -.4, .2) for q in (.5, 1.5, 2.5, 3.5, 3.75)]
        if b % 8 == 0: m.put(boom(), b * B, .34, 0, .6)
        if b % 5 == 3: seq = r.integers(0, 2, 7); [m.put(blip((1318.5, 987.8)[int(z)], .07), (b * 4 + i * .25 + 1) * Q, .055, .75, .9) for i, z in enumerate(seq)]; [m.put(blip((1318.5, 987.8)[int(z)] * .749, .07), (b * 4 + i * .25 + 5) * Q, .035, -.8, 1.0) for i, z in enumerate(seq)]      # (and it's answered)
        if b % 4 == 2: m.put(ring(float(r.choice((392, 523, 622))), 1.2, 2.41), (b * 4 + 3) * Q, .10, -.6, 1.0)
        if b % 8 == 7: x = ar(B); m.put(edge(np.sin(2 * np.pi * np.cumsum(300 + 900 * (x / B) ** 2 + 60 * np.sin(2 * np.pi * 9 * x)) / SR), .4, .2), b * B, .055, .2, .8)
    for at, line in ((8, 0), (12, 1), (16, 0), (20, 2), (28, 1), (32, 2), (36, 0)):                                      # (the theremin: one hand never quite still, and it gets to a note by way of all the ones between)
        L = B * 4; x = ar(L); f = np.zeros(len(x)); g = np.zeros(len(x)); last = None
        for w, q, n in th[line]: i, j = int(q * Q * SR), min(len(x), int((q + n) * Q * SR)); f[i:j] = np.log2(hz(w)); g[i:j] = 1
        z = int(SR * .16); ker = np.hanning(z) / np.hanning(z).sum(); f = np.convolve(np.pad(f, z, 'edge'), ker, 'same')[z:-z]; v = .013 * np.sin(2 * np.pi * 5.6 * x) * (.4 + .6 * np.minimum(1, x / 1.5)); p = 2 * np.pi * np.cumsum(2 ** (f + v)) / SR
        m.put(edge(np.sin(p) + .22 * np.sin(2 * p) + .07 * np.sin(3 * p), .7, 1.2) * (.8 + .2 * np.sin(2 * np.pi * .4 * x)), at * B, .125, (-.25, .25)[line % 2], .9)
    return m.out(3.0, 4200, .6, ((55, 1.0, -5), (150, .8, -3), (700, 1.2, 4), (2400, 1.0, 3)), .60)


def dread():
    """7.7, the owner: "i actually would like a tense dread night ambience": a clock that stops when it shouldn't, strings that never quite settle, somebody breathing, and the Sovereign's own line, very slow, down where it's hardest to hear"""
    Q = 60 / 50; B = 4 * Q; bars = 28; m = Mix(B * bars); r = np.random.default_rng(66); T = m.T; t = ar(T); k = lambda f: round(f * T) / T
    m.put((np.sin(2 * np.pi * k(65.4) * t) + np.sin(2 * np.pi * k(66.05) * t) + .5 * np.sin(2 * np.pi * k(98.0) * t) + .35 * np.sin(2 * np.pi * k(103.8) * t)) * (.6 + .4 * np.sin(2 * np.pi * k(1 / 27) * t)), 0, .115, 0, .2)      # (two notes that are nearly the same one)
    m.put(air(T, 81, 120, 600, .06), 0, .10, -.6, .3); m.put(air(T, 82, 500, 2200, .045), 0, .045, .6, .4)
    tick = lambda hi: env(band(noise(.09, 5 if hi else 6), 1500 if hi else 950, 3400 if hi else 2300), .001, .012) + env(tone(.09, 880 if hi else 660, 800 if hi else 600), .001, .014) * .5
    stop = {11.5, 21.25}                                                            # (it stops, and there's nothing for a bar and a half: that's the worst of it)
    for i in range(bars * 4):
        b = i / 4
        if b < 3 or any(z <= b < z + 1.75 for z in stop) or b > 26.4: continue
        m.put(tick(i % 2 == 0), i * Q + (r.normal(0, .004)), .20 * min(1, (b - 2.5) / 2), .35, .35)
        if 17 <= b < 21.25: m.put(tick(i % 2 == 1), (i + .5) * Q, .11, -.35, .4)      # (and later there are two of them)
    def trem(w, n, seed, cut=False):                                                # (strings at the very edge of the bow, shivering)
        x = ar(n); o = _saw(hz(w), n, (-.004, .003, .007), seed); o = band(o, 900, 5200) * (.55 + .45 * np.sin(2 * np.pi * 11.5 * x + seed)); g = (x / n) ** 1.8 if cut else np.sin(np.pi * x / n) ** 1.3; return edge(o * g, .05, .015 if cut else .8)
    for b, n, ws, cut in ((2, 4, 'B4 C5 Db5', 0), (7.5, 4, 'C5 Db5 D5 Gb5', 1), (13.5, 3, 'E5 F5', 0), (17, 4.25, 'C5 Db5 G5 Ab5 A5', 1), (24, 3, 'B4 C5 Db5', 0)):
        for i, w in enumerate(ws.split()): m.put(trem(w, B * n, i + 3, cut), b * B, .16 if not cut else .24, (-.7, .7, 0, -.35, .35)[i], .5)
    def cello(w, n, i): x = ar(n); o = _saw(hz(w) * 1.0, n, (-.003, .001, .004), 20 + i) * (1 + .06 * np.sin(2 * np.pi * 4.6 * x)); return edge(low(o, 560), .35, .6)
    for at in (4, 15.0, 23.25):                                                     # (S: C F Ab Gb F E F, and she never gets home)
        q = 0.
        for i, (w, n) in enumerate((('C2', 2), ('F2', 2), ('Ab2', 3), ('Gb2', 1), ('F2', 2), ('E2', 4), ('Db2', 5)) if at != 23.25 else (('C2', 2), ('F2', 2), ('E2', 5))): m.put(cello(w, n * Q * 1.15, i), at * B + q * Q, .34, -.2, .5); m.put(sub(w, n * Q, .2), at * B + q * Q, .10); q += n
    def breath(n, seed, lo): x = ar(n); return band(noise(n, seed), lo, lo * 2.6) * np.sin(np.pi * np.minimum(1, x / n)) ** 1.7
    for b, p in ((11.75, .15), (12.4, .15), (21.5, -.1), (22.15, -.1), (22.8, -.1), (27, .3)): m.put(breath(1.5, int(b * 4), 420), b * B, .30, p, .15); m.put(breath(1.9, int(b * 4) + 1, 260), b * B + 1.6, .28, p, .15)
    def hiss(n, seed):                                                              # (whispering: nothing you could swear to)
        q = np.random.default_rng(seed); x = band(noise(n, seed), 1900, 6200); g = np.zeros(len(x)); at = 0
        while at < n - .3: z = q.uniform(.06, .2); i, j = int(at * SR), int((at + z) * SR); g[i:j] = np.hanning(j - i) * q.uniform(.3, 1); at += z * q.uniform(.8, 1.7) + (q.random() < .2) * .35
        return edge(x * g, .3, .5)
    for i, b in enumerate((6, 9.5, 14.5, 19, 25)): m.put(hiss(3.6, 200 + i), b * B, .085, (-.9, .9)[i % 2], .6); m.put(hiss(2.8, 300 + i), b * B + 1.3, .06, (.8, -.8)[i % 2], .8)
    knock = lambda: env(tone(.4, 150, 82, shape=.4), .002, .05) + env(low(noise(.4, 44), 700), .001, .025) * .9
    for b, g in ((8.5, .30), (22.6, .46)): [m.put(knock(), b * B + q, g * z, .7 if b < 10 else -.5, .7) for q, z in ((0, 1), (.55, .85), (1.1, 1.1))]
    for i, (b, f) in enumerate(((3, 92), (10, 71), (14, 104), (20, 66), (26, 88))): m.put(bow(f, B * .9, 120 + i), b * B, .20, (-.8, .8)[i % 2], .7)      # (a door, or the floor)
    for b in (11.5, 21.25): m.put(boom(), b * B, .55, 0, .7); m.put(bell('C2'), b * B, .16, 0, .8)
    for b in (0, 15): m.put(boom(), b * B, .28, 0, .8)
    for b in range(17, 21): [m.put(beat(), (b * 4 + q + z) * Q, .5 * (.6 + .1 * (b - 17)) * g, 0, .1) for q in ((0, 2) if b < 19 else (0, 1, 2, 3)) for z, g in ((0, 1), (.28, .6)) if (b * 4 + q + z) / 4 < 21.2]
    for w, p in (('C4', -.5), ('Db4', .5)): m.put(choir(w, B * 3.2, 2.6), 18 * B, .20, p, .9)
    return m.out(3.8, 3000, .8, ((58, 1.0, -3), (170, .8, -2), (900, 1.2, 3), (2600, 1.1, 5)), .60)


ALL = {'blood': blood, 'lucky': lucky, 'invasion': invasion, 'dread': dread}
def make(which, f):
    x = ALL[which](); w = f[:-4] + '.wav'; os.makedirs(os.path.dirname(f) or '.', exist_ok=True)
    with wave.open(w, 'wb') as q: q.setnchannels(2); q.setsampwidth(2); q.setframerate(SR); q.writeframes((x.T * 32000).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-v', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '3', f], check=True); os.remove(w); return x
if __name__ == '__main__':
    for n in sys.argv[2:] or ALL:
        f = f'{sys.argv[1]}/{n}.ogg'; x = make(n, f); p = np.abs(np.fft.rfft(x.mean(0))) ** 2; q = np.fft.rfftfreq(x.shape[1], 1 / SR); c = [round(100 * p[(q >= a) & (q < b)].sum() / p.sum(), 1) for a, b in ((0, 80), (80, 250), (250, 1000), (1000, 4000), (4000, 16000))]
        seg = [round(float(np.sqrt((s ** 2).mean())), 3) for s in np.array_split(x.mean(0), 10)]; print(n, round(x.shape[1] / SR, 1), 's', os.path.getsize(f) // 1024, 'KB sub/low/mid/high/air', c, 'loud', seg, 'seam', round(float(abs(x[:, 0] - x[:, -1]).max()), 3), flush=True)
