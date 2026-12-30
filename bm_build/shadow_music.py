"""6.5b: THE DREAD SHADOW'S BATTLE MUSIC. The owner: "Give shadow followers their own tense battle music that kicks in when they first see/target you... It's tense and chaotic. But very cool and gears you up for a tough battle."
Written here, note by note, and nobody else's: 168 to the minute, in D, leaning on the notes that don't belong (Eb and Ab). A blow and a breath in; low strings at a gallop, and big drums in threes and twos; brass; a stretch in 7/8 that keeps tripping over
itself, with the strings sliding about; and then everybody, with a choir over it. It ends where it began, so it goes round (a little under a minute). `python3 shadow_music.py out.ogg`; shadow_art.apply makes it if it isn't there."""
import subprocess, sys, os, wave
import numpy as np
from shadow_art import SR, env, noise, low, band, tone, hall

BPM = 168.0; Q = 60 / BPM; S16 = Q / 4
N = {n: i for i, n in enumerate(('C', 'Db', 'D', 'Eb', 'E', 'F', 'Gb', 'G', 'Ab', 'A', 'Bb', 'B'))}
hz = lambda s: 440 * 2 ** ((N[s[:-1]] + 12 * (int(s[-1]) + 1) - 69) / 12)
_C = {}
def once(f):
    def g(*a): k = (f.__name__,) + a; _C[k] = _C[k] if k in _C else f(*a); return _C[k]
    return g
def _saw(f, n, det, seed):
    r = np.random.default_rng(seed); t = np.arange(int(SR * n)) / SR; o = np.zeros(len(t))
    for d in det: o += 2 * ((f * (1 + d) * t + r.random()) % 1) - 1
    return o / len(det)
@once
def strg(note, n, bright): x = _saw(hz(note), n, (-.006, -.002, .003, .007), 5); x = low(x, 500 + bright * 2600) + .12 * band(noise(n, 6), 1500, 6000) * np.exp(-np.arange(int(SR * n)) / SR / .02); a = np.minimum(1, np.arange(len(x)) / SR / .006) * np.minimum(1, (len(x) - np.arange(len(x))) / SR / .02); return x * a * np.exp(-np.arange(len(x)) / SR / (n * 1.1))
@once
def bass(note, n): x = np.tanh((_saw(hz(note), n, (-.003, .004), 9) + .7 * tone(n, hz(note) / 2)) * 2.2); return low(x, 900) * np.minimum(1, np.arange(int(SR * n)) / SR / .004) * np.minimum(1, (int(SR * n) - np.arange(int(SR * n))) / SR / .03)
@once
def brass(note, n, hard):
    f = hz(note); t = np.arange(int(SR * n)) / SR; o = np.zeros(len(t))
    for d in (-.004, 0, .005):
        ph = 2 * np.pi * f * (1 + d) * (t + .0006 * np.sin(2 * np.pi * 5.2 * t) * np.minimum(1, t / .3))
        for k in range(1, 15): o += np.sin(k * ph) / k ** .8 * np.exp(-(k - 1) * .16 / hard) * np.minimum(1, t / (.008 + k * .0035))
    return np.tanh(o * .55) * np.minimum(1, (len(t) - np.arange(len(t))) / SR / .05) * (.55 + .45 * np.exp(-t / .18))
@once
def voices(note, n):
    r = np.random.default_rng(int(hz(note))); t = np.arange(int(SR * n)) / SR; o = np.zeros(len(t))
    for i in range(7): g = hz(note) * (1 + r.normal(0, .005)); ph = g * t + .0045 * g / 5 * np.sin(2 * np.pi * r.uniform(4.6, 5.8) * t + r.uniform(0, 6)) / 6 + r.random(); o += 2 * (ph % 1) - 1
    o = band(o, 350, 800) * 1.3 + band(o, 950, 1400) * .8 + band(o, 2400, 3100) * .35 + low(o, 300) * .5; return o / 7 * np.minimum(1, t / .09) * np.minimum(1, (len(t) - np.arange(len(t))) / SR / .12) * 1.6
@once
def slide(a, b, n, seed): t = np.arange(int(SR * n)) / SR; f = hz(a) * (hz(b) / hz(a)) ** ((t / n) ** 1.7); f = f * (1 + .012 * np.sin(2 * np.pi * 11 * t + seed)); return band(2 * ((np.cumsum(f) / SR) % 1) - 1, 200, 6000) * np.minimum(1, t / .05) * np.minimum(1, (n - t) / .03) * (.5 + .5 * np.sign(np.sin(2 * np.pi * t / S16)) * .4)
@once
def taiko(k): return env(tone(.55, 118 * k, 46 * k, shape=.5), .002, .17) * 1.3 + env(low(noise(.55, 21), 900), .001, .03) * 1.6
@once
def kick(): return env(tone(.3, 150, 42, shape=.35), .001, .09) * 1.4 + env(band(noise(.3, 22), 1500, 6000), .001, .006) * .6
@once
def snare(): return env(band(noise(.34, 23), 900, 9000), .001, .07) + env(tone(.34, 210, 165), .001, .05) * .7
@once
def hat(o): return env(band(noise(.3, 24), 7500, 15000), .001, .09 if o else .022)
@once
def crash(): return env(band(noise(2.6, 25), 2600, 15000), .002, .8)
@once
def iron(): t = np.arange(int(SR * .7)) / SR; return sum(np.sin(2 * np.pi * 430 * k * t + k) * np.exp(-t / d) for k, d in ((1, .1), (2.31, .16), (3.89, .12), (5.13, .07), (7.7, .04))) * .5
@once
def boom(): return env(tone(2.6, 92, 27, shape=.3), .002, .8) * 1.5 + env(low(noise(2.6, 26), 300) * 3, .002, .35)


def compose():
    bars = [4] * 2 + [4] * 8 + [4] * 8 + [3.5] * 8 + [4] * 10; at = np.concatenate([[0], np.cumsum(bars)]) * Q; T = at[-1]; tail = 3.0; L = int(SR * T); D = np.zeros((2, L + int(SR * tail) + SR)); W = np.zeros_like(D)
    def put(x, t, g=1.0, pan=0.0, wet=.2):
        i = int(round(t * SR)); x = x[:D.shape[1] - i]; l, r = np.cos((pan + 1) * np.pi / 4) * 1.2, np.sin((pan + 1) * np.pi / 4) * 1.2
        for c, k in ((0, l), (1, r)): D[c, i:i + len(x)] += x * g * k; W[c, i:i + len(x)] += x * g * k * wet
    rr = np.random.default_rng(66)
    # ---- the gallop: what the low strings do in a bar (sixteenths), and the root it hangs from
    RIFF = {'D': 'D2 D2 D3 D2 Eb3 D2 D2 Ab2 D2 D2 A2 D2 Ab2 D2 Eb3 Db3', 'Eb': 'Eb2 Eb2 Eb3 Eb2 E3 Eb2 Eb2 A2 Eb2 Eb2 Bb2 Eb2 A2 Eb2 E3 D3', 'Ab': 'Ab2 Ab2 Ab3 Ab2 A3 Ab2 Ab2 D3 Ab2 Ab2 Eb3 Ab2 D3 Ab2 A3 G3', 'Bb': 'Bb2 Bb2 Bb3 Bb2 B3 Bb2 Bb2 E3 Bb2 Bb2 F3 Bb2 E3 Bb2 B3 A3', 'A': 'A2 A2 A3 A2 Bb3 A2 A2 Eb3 A2 A2 E3 A2 Eb3 A2 Db4 C4'}
    up = lambda n, k=1: n[:-1] + str(int(n[-1]) + k)
    def gallop(b, root, g, bright, hi=0, n=16):
        for i, w in enumerate(RIFF[root].split()[:n]):
            acc = 1.25 if i % 16 in (0, 3, 6, 10, 12) else .8; t = at[b] + i * S16; put(strg(w, S16 * .95, bright), t, g * acc, -.35, .12); put(strg(up(w), S16 * .9, bright), t + .004, g * acc * .55, .4, .15)
            if hi and i % 2 == 0: put(strg(up(w, 2), S16 * 1.6, 1.0), t, g * .32 * hi, .6 if i % 4 else -.6, .3)
    def low_(b, root, beats, g=.55):
        t = at[b]; o = {'D': 'D1', 'Eb': 'Eb1', 'Ab': 'Ab1', 'Bb': 'Bb1', 'A': 'A1'}[root]
        for s, n in beats: put(bass(o, n * S16 * .92), t + s * S16, g, 0, .04)
    def drums(b, lvl, n=16):
        t = at[b]
        for s, k in ((0, 1.0), (3, 1.12), (6, .95), (10, 1.12), (12, 1.0), (14, 1.2)):
            if s < n: put(taiko(k), t + s * S16, .62 * (1.15 if s == 0 else .9), (-.4, .4, 0)[s % 3], .28)
        if lvl >= 1:
            for s in (0, 6, 8, 11): put(kick(), t + s * S16, .62, 0, .03) if s < n else None
            for s in (4, 12): put(snare(), t + s * S16, .5, .1, .22) if s < n else None
            for s in range(0, n, 2): put(hat(s % 8 == 6), t + s * S16, .15 if s % 4 else .22, .5, .05)
        if lvl >= 2:
            for s in range(1, n, 2): put(hat(0), t + s * S16, .10, -.5, .05)
            for s in (7, 15): put(snare(), t + s * S16, .24, -.2, .2) if s < n else None
    def fill(b, n=16):
        for i, s in enumerate(range(n - 8, n)): put(snare() if i % 3 else taiko(1.3 - i * .06), at[b] + s * S16, .3 + i * .05, (i - 4) / 6, .2)
    def stab(b, s, notes, n, g=.34, hard=1.0):
        for i, w in enumerate(notes): put(brass(w, n * S16, hard), at[b] + s * S16, g, (-.5, .2, .55, -.2)[i % 4], .3)
    # ---- one: it's seen you
    put(boom(), 0, 1.0, 0, .5); put(crash(), 0, .5, .3, .4); stab(0, 0, ('D2', 'Ab2', 'Eb3', 'A3'), 9, .5, 1.6)
    for i in range(16): put(iron(), i * Q / 2, .05 + .012 * i, .6 if i % 2 else -.6, .4)
    for s in range(16): put(strg('D2' if s % 4 else 'Eb2', S16 * .9, .1 + s * .03), at[1] + s * S16, .16 + s * .022, -.2, .1)
    put(slide('D3', 'Ab5', Q * 4, 1), at[1], .13, .5, .4); fill(1)
    # ---- the chase
    roots = ('D', 'D', 'Eb', 'D', 'D', 'D', 'Ab', 'A')
    for i, r in enumerate(roots):
        b = 2 + i; gallop(b, r, .34, .35 + i * .04); low_(b, r, ((0, 3), (3, 3), (6, 4), (10, 2), (12, 4)), .42); drums(b, 0 if i < 4 else 1)
        if i in (0, 4): put(crash(), at[b], .32, -.3, .3); put(boom(), at[b], .5, 0, .3)
        if i in (3, 7): fill(b)
        if i in (1, 3, 5): stab(b, 12, ('D3', 'Eb3'), 1.6, .3, 1.4); stab(b, 14, ('Ab3', 'A3'), 1.6, .3, 1.4)
    # ---- the brass
    ch = (('D', ('D3', 'A3', 'D4', 'F4')), ('D', ('D3', 'Ab3', 'D4', 'F4')), ('Eb', ('Eb3', 'Bb3', 'Eb4', 'G4')), ('D', ('D3', 'A3', 'D4', 'Gb4'))) * 2; tune = (('D4', 0, 6), ('Eb4', 6, 4), ('Ab4', 10, 6), ('G4', 16, 6), ('F4', 22, 4), ('Eb4', 26, 6), ('D4', 32, 6), ('F4', 38, 4), ('Bb4', 42, 6), ('A4', 48, 16))
    for i, (r, c) in enumerate(ch):
        b = 10 + i; gallop(b, r, .28, .6, .6 if i >= 4 else 0); low_(b, r, ((0, 3), (3, 3), (6, 4), (10, 2), (12, 4)), .45); drums(b, 1 if i < 4 else 2)
        for s, n in ((0, 2), (3, 2), (6, 3), (12, 1.5), (14, 1.5)): stab(b, s, c, n, .17, 1.3)
        if i % 4 == 0: put(crash(), at[b], .34, .3, .3); put(boom(), at[b], .45, 0, .3)
        if i % 4 == 3: fill(b)
    for k in (0, 64):
        for w, s, n in tune: put(brass(w, n * S16 * .97, 1.5), at[10] + (k + s) * S16, .27, -.1, .4); put(brass(up(w, -1), n * S16 * .97, 1.2), at[10] + (k + s) * S16, .2, .25, .35)
    # ---- seven, and it can't keep its feet
    for i in range(8):
        b = 18 + i; r = ('D', 'Ab', 'D', 'Eb', 'D', 'Ab', 'Bb', 'A')[i]; gallop(b, r, .33, .5 + .06 * i, 0, 14); low_(b, r, ((0, 2), (2, 2), (4, 3), (7, 2), (9, 2), (11, 3)), .46)
        for s, k in ((0, 1.0), (4, 1.2), (7, .9), (9, 1.1), (11, 1.3), (12, 1.0), (13, .9)): put(taiko(k), at[b] + s * S16, .55, (-.5, .5, 0)[s % 3], .3)
        for s in (0, 7, 11): put(kick(), at[b] + s * S16, .6, 0, .03)
        for s in (4, 9) if i % 2 else (4, 11, 12, 13): put(snare(), at[b] + s * S16, .42, .15, .2)
        for s in range(14): put(hat(s % 7 == 6), at[b] + s * S16, .14, .5 - (s % 2), .05)
        for s in (2, 5, 10): put(iron(), at[b] + s * S16, .2, (-.7, .7)[(i + s) % 2], .4)
        put(slide(*(('A4', 'D5'), ('D5', 'Ab4'), ('Ab4', 'Eb5'), ('Bb4', 'E5'))[i % 4], Q * 3.5, i), at[b], .11 + .012 * i, (-.6, .6)[i % 2], .5); put(slide(*(('Eb4', 'A4'), ('Ab4', 'D4'))[i % 2], Q * 1.75, i + 20), at[b] + Q * 1.75, .11, (.6, -.6)[i % 2], .5)
        if i % 2: stab(b, 11, ('D3', 'Eb3', 'Ab3', 'A3'), 3, .24, 1.7)
        if i in (0, 4): put(crash(), at[b], .34, 0, .3); put(boom(), at[b], .5, 0, .3)
    # ---- everybody
    ch = (('D', ('D3', 'A3', 'D4', 'F4')), ('Bb', ('Bb2', 'F3', 'Bb3', 'D4')), ('Eb', ('Eb3', 'G3', 'Bb3', 'Eb4')), ('A', ('A2', 'E3', 'Bb3', 'Db4'))); sing = (('D5', 0, 14), ('Eb5', 14, 2), ('D5', 16, 8), ('Bb4', 24, 8), ('G5', 32, 12), ('F5', 44, 4), ('E5', 48, 8), ('Db5', 56, 8))
    for i in range(8):
        b = 26 + i; r, c = ch[i % 4]; gallop(b, r, .27, .8, 1.0); low_(b, r, ((0, 3), (3, 3), (6, 4), (10, 2), (12, 4)), .46); drums(b, 2)
        for s, n in ((0, 3), (6, 3), (10, 2), (12, 4)): stab(b, s, c, n, .15, 1.4)
        for w in c[1:]: put(voices(w, 16 * S16), at[b], .15, (-.6, 0, .6)[c.index(w) - 1], .5)
        if i % 2 == 0: put(crash(), at[b], .36, (-.4, .4)[i // 2 % 2], .3); put(boom(), at[b], .45, 0, .3)
        if i in (3, 7): fill(b)
    for k in (0, 64):
        for w, s, n in sing: put(voices(w, n * S16 * 1.02), at[26] + (k + s) * S16, .34, .1, .5); put(voices(up(w, -1), n * S16 * 1.02), at[26] + (k + s) * S16, .26, -.2, .5); (put(brass(up(w, -1), n * S16 * .98, 1.5), at[26] + (k + s) * S16, .22, -.1, .35) if k else None)
    # ---- and it draws its breath, and looks at you again
    b = 34; put(boom(), at[b], .8, 0, .5); put(crash(), at[b], .4, 0, .4); stab(b, 0, ('D2', 'Ab2', 'Eb3', 'A3'), 5, .45, 1.6)
    for s in range(8, 32): put(strg('D2' if s % 4 else 'Eb2', S16 * .9, .15 + (s - 8) * .025), at[b] + s * S16, .10 + s * .009, -.2, .1)
    for s in (8, 14, 16, 22, 24, 26, 28, 29, 30, 31): put(taiko(1 + (s % 5) * .06), at[b] + s * S16, .3 + s * .012, (s % 3 - 1) * .5, .3)
    put(slide('Ab3', 'D6', Q * 6, 7), at[b] + Q * 2, .13, .4, .5); put(voices('D4', Q * 6), at[b] + Q * 2, .2, 0, .5); put(voices('Eb4', Q * 6), at[b] + Q * 2, .16, .3, .5)
    ir = [low(noise(1.7, 80 + c) * np.exp(-np.arange(int(SR * 1.7)) / SR / .42), 5200) for c in (0, 1)]; out = []
    for c in (0, 1): m = D.shape[1] + len(ir[c]) - 1; w = np.fft.irfft(np.fft.rfft(W[c], m) * np.fft.rfft(ir[c], m), m)[:D.shape[1]]; w *= .5 * np.abs(D[c]).std() / (w.std() + 1e-9); x = D[c] + w; e = x[L:L * 2]; x = x[:L].copy(); x[:len(e)] += e; out.append(x)
    x = np.array(out)                                                        # (the mix: less at the very bottom, more where the strings and the brass speak)
    f = np.fft.rfftfreq(x.shape[1], 1 / SR); eq = lambda c, w, db: 1 + (10 ** (db / 20) - 1) * np.exp(-(np.log2(np.maximum(f, 1) / c) / w) ** 2); x = np.fft.irfft(np.fft.rfft(x) * eq(62, 1.0, -7) * eq(200, .7, -3) * eq(520, 1.0, 5) * eq(1500, .9, 3) * eq(8500, 1.0, -7) * (f > 28), x.shape[1])
    x = x / np.percentile(np.abs(x), 99.6); return np.tanh(x * 1.15) * .82


def make(f):
    x = compose(); w = f[:-4] + '.wav'
    with wave.open(w, 'wb') as q: q.setnchannels(2); q.setsampwidth(2); q.setframerate(SR); q.writeframes((x.T * 32000).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-v', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', f], check=True); os.remove(w); return x


if __name__ == '__main__': x = make(sys.argv[1]); print(round(x.shape[1] / SR, 2), 's', os.path.getsize(sys.argv[1]) // 1024, 'KB')
