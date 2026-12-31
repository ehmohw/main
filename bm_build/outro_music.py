"""6.9: HOW THE NEW MUSIC ENDS, AND HOW IT TURNS. The owner: "Pls give all the new music tracks smooth end transitions and also smooth transitions between phases".
  <who>/turn   from the first phase to the second: the tune runs down like something that's been unplugged; almost nothing; and it's wound back up, to a blow that lands on the tick the fight does (five seconds in: Shadows, Elites, k 100)
  <who>/end    the last chord of it, that lets go: what plays as it falls, over the loop as that fades
  night/end_<blood|lucky|invasion>   a few quiet bars to go out on, at sunrise
Played once each (client BattleMusic, NightMusic). python3 outro_music.py <assets> [names]"""
import os, subprocess, sys, wave
import numpy as np
from shadow_music import *            # noqa: F401,F403
from shadow_music import SR, _saw, low, band, env, noise, tone, hz, piano, voices, brass, bass, strg, boom, crash, taiko, chant, toll, slide
from rage_music import Song, ther, hive, bow as fiddle, stomp, vox, toy, semi, up, growl, steam, edge, ar
import night_music as NM

CREST = 5.0                          # (the blow)


def rundown(notes, n, g=1.0):
    """a chord, and the power going"""
    t = ar(n); f = np.exp(-(t / (n * .55)) ** 2 * 1.6); x = sum(2 * ((np.cumsum(hz(w) * d * f) / SR) % 1) - 1 for w in notes for d in (.996, 1.004)); return edge(low(x, 1500) * (1 - t / n) ** .8, .01, .3) * .16 * g


def swell(x, a=.8):
    """backwards: up out of nothing"""
    return x[::-1] * np.linspace(0, 1, len(x)) ** a


def turn(vorn):
    s = Song(120, 5); s.T = 7.6; s.L = int(SR * 7.6); s.D = np.zeros((2, s.L + SR * 5)); s.W = np.zeros_like(s.D); P = lambda x, t, g=1.0, pan=0.0, wet=.4: s.put(x, t, g, pan, wet)
    if vorn:
        P(rundown(('Gb2', 'Db3', 'Gb3', 'A3'), 1.9, 1.5), 0, .8, 0, .4); P(ther('Gb3', 1.7, 'Eb6'), 0, .22, .3, .7); P(stomp(.8), .02, .5); P(steam(1.2), .7, .16, -.3, .5)
        for t, k in ((2.0, .5), (2.3, .55), (2.5, .7)): P(stomp(k + .5), t, .16 + k * .16, 0, .5)                                                       # (thump. Thump. THUMP)
        for i, w in enumerate(('Gb5', 'Db6', 'C6')): P(toy(w), 1.45 + i * .3, .16, .4 - .3 * i, .8)
        for i in range(5): P(hive(('Gb2', 'Db3', 'Gb3', 'C4', 'Eb4')[i], CREST - 2.5 - i * .2 + .1), 2.5 + i * .2, .10 + .03 * i, (-.5, .5, -.2, .3, 0)[i], .6)                      # (the lights, one after another)
        P(ther('Gb6', 2.4, 'Gb4'), 2.6, .30, 0, .7); P(growl('Gb1', 2.4, 11, 1.0), 2.6, .22, 0, .1)
        for i in range(12): P(taiko(1.0 + i * .02), CREST - 1.5 * (1 - i / 12) ** 1.0, .12 + .03 * i, (-.4, .4)[i % 2], .3)
        P(stomp(1.2), CREST, .9); P(hive('Gb2', 2.2), CREST, .30, 0, .7); P(ther('Gb5', 2.0, 'Gb6'), CREST, .22, 0, .7)
    else:
        P(rundown(('D2', 'A2', 'D3', 'F3', 'Ab3'), 2.2, 1.5), 0, .8, 0, .5); P(slide('D5', 'D2', 2.0, 3), 0, .16, 0, .6); P(boom(), .02, .5)
        for t in (.3, .9, 1.5, 2.1, 2.9, 3.3, 3.65, 3.95, 4.2, 4.4, 4.6): P(NM.beat(), t, .6 if t > 2.8 else .42, 0, .3)                                                          # (hearts)
        for i, w in enumerate(('A5', 'Ab5', 'F5', 'D5')): P(piano(w, 1.6, .25), 1.5 + i * .34, .20, .3 - .2 * i, .8)
        for i, w in enumerate(('D3', 'F3', 'Ab3', 'Db4', 'D4')): P(chant(w, CREST - 2.7 - i * .15 + .1, 0), 2.7 + i * .15, .12 + .02 * i, (-.5, .5, -.3, .3, 0)[i], .7)
        for i, w in enumerate(('D4', 'Eb4', 'Ab4', 'A4')): P(strg(w, 1.9, .3 + .5 * i / 4) * np.linspace(0, 1, int(SR * 1.9)) ** 1.6, CREST - 1.9, .16, (-.6, .6, -.2, .2)[i], .4)
        for i in range(10): P(piano(('D1', 'Eb1')[i % 2], .5, .5 + .05 * i), CREST - 1.2 * (1 - i / 10), .10 + .025 * i, 0, .2)
        P(piano('D1', 2.4, 1), CREST, .6, 0, .4); P(voices('D4', 2.2), CREST, .28, -.3, .7); P(voices('F4', 2.2), CREST, .24, .3, .7); P(toll(), CREST, .3, 0, .6)
    c = crash(); P(swell(c[:int(SR * 1.7)], 1.4), CREST - 1.7, .55, 0, .3); P(c, CREST, .5, -.2, .4); P(boom(), CREST, 1.0, 0, .3); return s, 7.6


def end(which):
    s = Song(120, 5); T = 11.0; s.T = T; s.L = int(SR * T); s.D = np.zeros((2, s.L + SR * 5)); s.W = np.zeros_like(s.D); P = lambda x, t, g=1.0, pan=0.0, wet=.5: s.put(x, t, g, pan, wet)
    if which == 'vorn':                                                    # (the machine's tune, half of it; and then what the little one hums, as he's leaving)
        P(boom(), 0, .7); P(crash(), 0, .4, .2); P(rundown(('Gb2', 'Db3', 'Bb3'), 3.4, 1.3), 0, .7); P(ther('Gb5', 3.0, 'Bb5'), .3, .24, 0, .8); P(ther('Db5', 4.0, 'Gb5'), 3.3, .18, 0, .8)
        for i, w in enumerate(('Db6', 'Bb5', 'Gb5', 'Ab5', 'F5', 'Gb5')): P(toy(w), 4.0 + i * (.36 + .05 * i), .26 - .02 * i, .4 - .15 * i, .8)
        for w, g in (('Gb2', .16), ('Db3', .13), ('Bb3', .11), ('F4', .08)): P(hive(w, 6.5), 2.4, g, 0, .8)
        P(steam(2.2), 7.4, .10, 0, .7)
    else:                                                                  # (it was only ever a minor third away: the light, and it stays)
        P(boom(), 0, .7); P(crash(), 0, .4, .2); P(toll(), 0, .4, 0, .7); P(slide('D4', 'D1', 2.6, 4), 0, .14, 0, .7)
        for i, w in enumerate(('D3', 'A3', 'D4', 'Gb4', 'A4', 'D5')): P(voices(w, 7.0 - i * .3), 1.6 + i * .3, .17 - .012 * i, (-.5, .5, -.3, .3, -.1, .1)[i], .85)
        for i, w in enumerate(('D5', 'Gb5', 'A5', 'D6', 'Gb6', 'A6')): P(NM.harp(w), 3.2 + i * .42, .16, -.5 + .2 * i, .85)
        P(piano('D2', 5, .3), 2.6, .3); P(piano('A5', 4, .2), 6.4, .16, .2, .9); P(piano('Gb5', 4, .2), 7.0, .14, -.2, .9)
    return s, T


def victory(vorn):
    """7.0: you've won. The Sovereign's four notes, that every shadow's music is made of, the right way up at last; or the Armada's, on toys and brass"""
    s = Song(120, 5); T = 8.6; s.T = T; s.L = int(SR * T); s.D = np.zeros((2, s.L + SR * 5)); s.W = np.zeros_like(s.D); P = lambda x, t, g=1.0, pan=0.0, wet=.35: s.put(x, t, g, pan, wet); k = 1 if vorn else 0
    tr = {'D': 'Eb', 'Gb': 'G', 'A': 'Bb', 'B': 'C', 'E': 'F', 'G': 'Ab', 'Db': 'D'}; n = lambda w: w if not k else tr[w[:-1]] + str(int(w[-1]) + (w[:-1] == 'B'))
    for t, w, d in ((0, 'A3', .2), (.25, 'A3', .2), (.5, 'A3', .2), (.75, 'D4', .7), (1.5, 'A3', .2), (1.75, 'D4', .2), (2.0, 'Gb4', .7), (2.75, 'E4', .2), (3.0, 'Gb4', .45), (3.5, 'G4', .45), (4.0, 'A4', 2.6)):
        P(brass(n(w), d + .15, .8), t, .34, -.2); P(brass(n(w[:-1] + str(int(w[-1]) - 1)), d + .15, .6), t, .22, .25)
        P((toy if vorn else NM.harp)(n(w[:-1] + str(int(w[-1]) + 1))), t, .22, .4, .6)
    if vorn: P(ther(n('A5'), 2.6, n('D5')), 4.0, .20, 0, .7)
    for t, ch in ((.75, ('D3', 'A3', 'D4')), (2.0, ('B2', 'Gb3', 'D4')), (3.0, ('G2', 'D3', 'B3')), (4.0, ('D3', 'A3', 'Gb4', 'D4'))):
        for i, w in enumerate(ch): P(strg(n(w), 1.2 if t < 4 else 3.8, .5), t, .13, (-.5, .5, 0, .2)[i], .5); P(voices(n(w), 1.2 if t < 4 else 3.8), t, .07, (.4, -.4, .1, 0)[i], .8)
        P(bass(n(ch[0]), .9 if t < 4 else 3), t, .22)
    for t in (.75, 1.5, 1.75, 2.0, 2.75, 3.0, 3.25, 3.5, 3.625, 3.75, 3.875, 4.0): P((stomp if vorn else taiko)(1.1), t, .30 if t < 4 else .7, 0, .3)
    c = crash(); P(swell(c[:SR], 1.3), 3.0, .4, 0, .3); P(c, 4.0, .55, -.2, .4); P(c, .75, .3, .2, .4); P(boom(), 4.0, .8); P(toll() if not vorn else steam(1.4), 4.0, .22, 0, .7)
    for i, w in enumerate(('D5', 'Gb5', 'A5', 'D6', 'Gb6', 'A6', 'D7')): P((toy if vorn else NM.harp)(n(w)), 4.5 + i * .16, .15, -.6 + .2 * i, .8)
    return s, T


def fled(vorn):
    """7.0: you ran. It goes down, and down, and there's no end on it: whatever it was hasn't finished"""
    s = Song(120, 5); T = 5.6; s.T = T; s.L = int(SR * T); s.D = np.zeros((2, s.L + SR * 5)); s.W = np.zeros_like(s.D); P = lambda x, t, g=1.0, pan=0.0, wet=.5: s.put(x, t, g, pan, wet)
    for i, (w, lo) in enumerate((('Ab4', 'D3'), ('G4', 'Db3'), ('Gb4', 'C3'), ('F4', 'B2'))):
        t, d = i * .55, .5 if i < 3 else 2.6; P(brass(w, d, .45), t, .26, -.2); P(strg(lo, d, .3), t, .20, .3); P(bass(lo, d), t, .20); P(taiko(.8), t, .26)
        if vorn: P(ther(w[:-1] + '5', d + .2, w), t, .22, .2, .7); P(toy(w[:-1] + '5'), t + .06, .16, .5, .7)
        else: P(piano(w[:-1] + '3', d + .4, .5), t, .20, .2)
    if vorn: P(rundown(('B2', 'F3', 'B3'), 2.6, 1.0), 1.7, .5); P(steam(1.6), 3.2, .12, 0, .7)
    else: P(slide('F4', 'D1', 2.8, 6), 1.7, .20, 0, .7); [P(NM.beat(), t, .5, 0, .3) for t in (2.6, 3.3, 4.0, 4.7)]
    P(boom(), 1.65, .7); return s, T


def night(which):
    s = NM.Mix(10.0, 4.0); P = s.put
    if which == 'blood':
        for i, w in enumerate(('G5', 'Eb5', 'D5', 'C5')): P(NM.box(w), .2 + i * (.62 + .12 * i), .3, .3 - .2 * i, .7)
        P(NM.pad(('C3', 'G3', 'Eb4'), 7.5, 700), .2, .3, 0, .7); P(NM.bell('C4'), 4.4, .16, .3, .8); [P(NM.beat(), t, .3 * (1 - t / 8), 0, .3) for t in (0, 1.1, 2.4, 4.0, 6.0)]
    elif which == 'lucky':
        for i, w in enumerate(('D5', 'G5', 'B5', 'D6', 'G6', 'B6', 'D7')): P(NM.harp(w), .1 + i * .3, .24, -.5 + .16 * i, .7)
        P(NM.pad(('G2', 'D3', 'B3', 'Gb4'), 7.5, 1500), .2, .3, 0, .7); P(NM.box('D6'), 3.6, .2, .3, .8); P(NM.box('G6'), 4.6, .16, -.3, .8)
    elif which == 'dread':                                                           # (it's only the sun that saves you: the string that wouldn't settle does, at last)
        P(NM.pad(('C2', 'G2', 'C3'), 7.5, 420, 1.0), .1, .4, 0, .6); P(NM.pad(('G3', 'C4', 'Eb4', 'F4'), 3.0, 1300, .6), .3, .22, 0, .7); P(NM.pad(('G3', 'C4', 'E4', 'G4'), 6.0, 1500, 1.2), 2.7, .3, 0, .8); P(NM.bell('C4'), 3.4, .12, .3, .9); [P(NM.beat(), t, .3 * (1 - t / 7), 0, .3) for t in (.1, 1.5, 3.2, 5.4)]
    else:
        P(ther('E5', 2.6, 'A5'), .1, .2, 0, .8); P(ther('A4', 4.0, 'E5'), 2.7, .16, 0, .8); P(NM.pad(('A2', 'E3', 'C4'), 7.5, 900), .1, .3, 0, .7); P(NM.sub('A1', 6), .1, .2); P(NM.bell('A4'), 4.8, .10, .3, .8)
    return s, 10.0


ALL = {'shadow_victory': ('shadow/won_music', lambda: victory(False)), 'vorn_victory': ('vorn/won_music', lambda: victory(True)), 'shadow_fled': ('shadow/fled_music', lambda: fled(False)), 'vorn_fled': ('vorn/fled_music', lambda: fled(True)), 'shadow_turn': ('shadow/turn_music', lambda: turn(False)), 'vorn_turn': ('vorn/turn_music', lambda: turn(True)), 'shadow_end': ('shadow/end_music', lambda: end('shadow')), 'vorn_end': ('vorn/end_music', lambda: end('vorn')), **{f'night_{w}': (f'night/end_{w}', (lambda w=w: night(w))) for w in ('blood', 'lucky', 'invasion', 'dread')}}


def make(k, assets):
    name, how = ALL[k]; s, T = how(); n = int(SR * T); wet = np.stack([low(np.convolve(s.W[c], env(noise(2.6, 90 + c), .01, .62)[:int(SR * 2.4)], 'full')[:s.W.shape[1]] if False else _hall(s.W[c], c), 4200) for c in (0, 1)]); x = (s.D + .55 * wet)[:, :n]
    x = x / max(1e-6, np.abs(x).max()) * 1.25; x = np.tanh(x) * (.80 if not k.startswith('night') else .55); f = int(SR * (1.4 if 'turn' in k or 'fled' in k else 3.2)); x[:, -f:] *= np.linspace(1, 0, f) ** 1.5; p = f'{assets}/sounds/{name}.ogg'; os.makedirs(os.path.dirname(p), exist_ok=True); w = p[:-4] + '.wav'
    with wave.open(w, 'wb') as q: q.setnchannels(2); q.setsampwidth(2); q.setframerate(SR); q.writeframes((x.T * 32000).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-v', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', p], check=True, stdin=subprocess.DEVNULL); os.remove(w); print(k, T, [float(round(np.sqrt((z ** 2).mean()), 2)) for z in np.array_split(x.mean(0), 12)], flush=True)


def _hall(x, c):
    """a big dark room: the reverb, by way of a transform (it's a lot of samples)"""
    r = np.random.default_rng(90 + c); m = int(SR * 2.6); h = r.standard_normal(m) * np.exp(-np.arange(m) / SR / .6) * .035; N = 1 << int(np.ceil(np.log2(len(x) + m))); return np.fft.irfft(np.fft.rfft(x, N) * np.fft.rfft(h, N), N)[:len(x)]



def tell(assets):
    import json
    f = assets + '/sounds.json'; o = json.load(open(f)); [o.__setitem__(n, {'sounds': [{'name': 'bmcompanion:' + p, 'stream': True}]}) for n, p in (('shadow.victory', 'shadow/won_music'), ('vorn.victory', 'vorn/won_music'), ('shadow.fled', 'shadow/fled_music'), ('vorn.fled', 'vorn/fled_music'), ('shadow.turning', 'shadow/turn_music'), ('vorn.turning', 'vorn/turn_music'), ('shadow.ending', 'shadow/end_music'), ('vorn.ending', 'vorn/end_music'), *((f'night.end_{w}', f'night/end_{w}') for w in ('blood', 'lucky', 'invasion', 'dread')))]; json.dump(o, open(f, 'w'), indent='\t')


if __name__ == '__main__':
    for k in sys.argv[2:] or ALL: make(k, sys.argv[1])
    if not sys.argv[2:]: tell(sys.argv[1])
