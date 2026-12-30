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


def night(which):
    s = NM.Mix(10.0, 4.0); P = s.put
    if which == 'blood':
        for i, w in enumerate(('G5', 'Eb5', 'D5', 'C5')): P(NM.box(w), .2 + i * (.62 + .12 * i), .3, .3 - .2 * i, .7)
        P(NM.pad(('C3', 'G3', 'Eb4'), 7.5, 700), .2, .3, 0, .7); P(NM.bell('C4'), 4.4, .16, .3, .8); [P(NM.beat(), t, .3 * (1 - t / 8), 0, .3) for t in (0, 1.1, 2.4, 4.0, 6.0)]
    elif which == 'lucky':
        for i, w in enumerate(('D5', 'G5', 'B5', 'D6', 'G6', 'B6', 'D7')): P(NM.harp(w), .1 + i * .3, .24, -.5 + .16 * i, .7)
        P(NM.pad(('G2', 'D3', 'B3', 'Gb4'), 7.5, 1500), .2, .3, 0, .7); P(NM.box('D6'), 3.6, .2, .3, .8); P(NM.box('G6'), 4.6, .16, -.3, .8)
    else:
        P(ther('E5', 2.6, 'A5'), .1, .2, 0, .8); P(ther('A4', 4.0, 'E5'), 2.7, .16, 0, .8); P(NM.pad(('A2', 'E3', 'C4'), 7.5, 900), .1, .3, 0, .7); P(NM.sub('A1', 6), .1, .2); P(NM.bell('A4'), 4.8, .10, .3, .8)
    return s, 10.0


ALL = {'shadow_turn': ('shadow/turn_music', lambda: turn(False)), 'vorn_turn': ('vorn/turn_music', lambda: turn(True)), 'shadow_end': ('shadow/end_music', lambda: end('shadow')), 'vorn_end': ('vorn/end_music', lambda: end('vorn')), **{f'night_{w}': (f'night/end_{w}', (lambda w=w: night(w))) for w in ('blood', 'lucky', 'invasion')}}


def make(k, assets):
    name, how = ALL[k]; s, T = how(); n = int(SR * T); wet = np.stack([low(np.convolve(s.W[c], env(noise(2.6, 90 + c), .01, .62)[:int(SR * 2.4)], 'full')[:s.W.shape[1]] if False else _hall(s.W[c], c), 4200) for c in (0, 1)]); x = (s.D + .55 * wet)[:, :n]
    x = x / max(1e-6, np.abs(x).max()) * 1.25; x = np.tanh(x) * (.80 if not k.startswith('night') else .55); f = int(SR * (1.4 if 'turn' in k else 3.2)); x[:, -f:] *= np.linspace(1, 0, f) ** 1.5; p = f'{assets}/sounds/{name}.ogg'; os.makedirs(os.path.dirname(p), exist_ok=True); w = p[:-4] + '.wav'
    with wave.open(w, 'wb') as q: q.setnchannels(2); q.setsampwidth(2); q.setframerate(SR); q.writeframes((x.T * 32000).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-y', '-v', 'error', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', p], check=True, stdin=subprocess.DEVNULL); os.remove(w); print(k, T, [float(round(np.sqrt((z ** 2).mean()), 2)) for z in np.array_split(x.mean(0), 12)], flush=True)


def _hall(x, c):
    """a big dark room: the reverb, by way of a transform (it's a lot of samples)"""
    r = np.random.default_rng(90 + c); m = int(SR * 2.6); h = r.standard_normal(m) * np.exp(-np.arange(m) / SR / .6) * .035; N = 1 << int(np.ceil(np.log2(len(x) + m))); return np.fft.irfft(np.fft.rfft(x, N) * np.fft.rfft(h, N), N)[:len(x)]



def tell(assets):
    import json
    f = assets + '/sounds.json'; o = json.load(open(f)); [o.__setitem__(n, {'sounds': [{'name': 'bmcompanion:' + p, 'stream': True}]}) for n, p in (('shadow.turning', 'shadow/turn_music'), ('vorn.turning', 'vorn/turn_music'), ('shadow.ending', 'shadow/end_music'), ('vorn.ending', 'vorn/end_music'), *((f'night.end_{w}', f'night/end_{w}') for w in ('blood', 'lucky', 'invasion')))]; json.dump(o, open(f, 'w'), indent='\t')


if __name__ == '__main__':
    for k in sys.argv[2:] or ALL: make(k, sys.argv[1])
    if not sys.argv[2:]: tell(sys.argv[1])
