"""8.1a: WORLD'S END GROUND-FORGE RITUAL MUSIC.
Synthesizes a tasteful, tense, mythological 13.0-second cue (`worldsend/forge.ogg`) in the exact sonic
palette of the pack's dread/mythic tracks (`shadow_music`, `rage_music`, `night_music`, `outro_music`),
choreographed to every beat of the 4-item Ground-Forge Ritual (Dread + Shadow + Holy + Vorn DNA):
  0.0s - 2.6s : Beautiful Convergence — soft clockwork ticks, luminous harp & warm choir swell.
  2.6s - 5.4s : Earth Rumbles & The Dark Hand — deep sub rumble, tense dread chant, minor-second strings,
                subtle alien Vorn theremin overtone, accelerating clock/heart ticks.
  5.4s - 6.8s : The Toss Skyward — rising cymbal swell & climbing mythic arpeggio.
  6.8s - 9.6s : Slow Descent & Divine Lightning — resonant cathedral bell toll, radiant D-major/Lydian
                choir & brass resolution (the pack's 'a minor third away: the light, and it stays' motif),
                punctuated by lightning-synced crystalline harp accents.
  9.6s - 13.0s: Gentle Ending — hushed music-box & harp cadence with two final slow clock ticks fading softly.
Run with numpy + soundfile (or ffmpeg):
  python worldsend_music.py <assets/bmcompanion>
"""
import json, os, sys
import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from shadow_music import SR, low, band, env, noise, tone, hz, piano, voices, brass, bass, strg, boom, crash, chant, toll, slide
from rage_music import Song, ther, hive, edge, ar
import night_music as NM
from outro_music import swell, _hall


def tick_clock(bright=1.0):
    """Crisp antique pocket-watch / astronomical clockwork tick."""
    t = ar(0.09)
    click = band(noise(0.09, int(bright * 733)), 2200 * bright, 900) * np.exp(-t * 85.0)
    ping = np.sin(2 * np.pi * (1480.0 * bright) * t) * np.exp(-t * 48.0) * 0.45
    ping2 = np.sin(2 * np.pi * (2960.0 * bright) * t) * np.exp(-t * 68.0) * 0.22
    return (click * 0.9 + ping + ping2) * 0.35


def forge_cue():
    T = 13.0
    s = Song(120, 6)
    s.T = T
    s.L = int(SR * T)
    s.D = np.zeros((2, s.L + SR * 5))
    s.W = np.zeros_like(s.D)
    P = lambda x, t, g=1.0, pan=0.0, wet=.55: s.put(x, t, g, pan, wet)

    # ---- PHASE 1 (0.0s - 2.6s): Beautiful Convergence of the 4 relics ----
    # Steady antique clockwork ticks
    for i in range(6):
        P(tick_clock(1.0 if i % 2 == 0 else 0.84), 0.1 + i * 0.42, 0.26, -0.18 if i % 2 == 0 else 0.18, 0.35)
    # Warm luminous crystalline harp & soft choir pad
    P(NM.pad(('D3', 'A3', 'E4'), 2.9, 1300, 0.8), 0.05, 0.26, 0.0, 0.78)
    for i, w in enumerate(('D5', 'A5', 'E6', 'F5', 'A5', 'D6')):
        P(NM.harp(w), 0.18 + i * 0.38, 0.20, -0.45 + 0.18 * i, 0.82)
    P(voices('A4', 2.4), 0.4, 0.12, 0.25, 0.85)
    # Subtle Vorn alien shimmer entering near 1.6s
    P(ther('E5', 1.2, 'A5'), 1.5, 0.09, -0.35, 0.80)

    # ---- PHASE 2 (2.6s - 5.4s): Ground Rumbles, Dark Hand Rises & Grasps ----
    P(boom(), 2.6, 0.78, 0.0, 0.40)
    P(NM.sub('D1', 3.0), 2.6, 0.34, 0.0, 0.20)
    P(slide('A4', 'D2', 2.2, 3), 2.65, 0.13, 0.0, 0.70)
    # Dread chant & tense minor-second string cluster (Dread motif!)
    for i, w in enumerate(('D3', 'F3', 'Ab3', 'Eb4')):
        P(chant(w, 2.7 - i * 0.18, 0), 2.75 + i * 0.22, 0.15 + 0.02 * i, (-0.5, 0.5, -0.25, 0.25)[i], 0.75)
    for i, w in enumerate(('D4', 'Eb4', 'Ab4')):
        st_x = strg(w, 2.4, 0.35 + 0.15 * i)
        st_x = st_x * np.linspace(0.15, 1.0, len(st_x)) ** 1.3
        P(st_x, 2.95, 0.15, (-0.55, 0.55, 0.0)[i], 0.55)
    # Alien Vorn xenite harmonic tension swirling with archaic magic
    P(hive('D2', 2.4), 3.0, 0.11, 0.0, 0.65)
    P(ther('Ab5', 1.9, 'D5'), 3.2, 0.13, 0.32, 0.75)
    # Accelerating tense clock ticks & heartbeat pulses
    tick_times = (2.8, 3.16, 3.48, 3.76, 4.00, 4.22, 4.42, 4.60, 4.76, 4.92, 5.06, 5.20)
    for idx, tt in enumerate(tick_times):
        P(tick_clock(0.78 + 0.04 * idx), tt, 0.24 + 0.015 * idx, -0.22 if idx % 2 == 0 else 0.22, 0.40)
        if idx % 2 == 0:
            P(NM.beat(), tt, 0.34 + 0.03 * idx, 0.0, 0.30)

    # ---- PHASE 3 (5.4s - 6.8s): Dark Hand Tosses It Straight Up ----
    c = crash()
    P(swell(c[:int(SR * 1.4)], 1.4), 5.4, 0.48, 0.0, 0.35)
    for i, w in enumerate(('D4', 'F4', 'A4', 'D5', 'E5', 'A5', 'D6')):
        P(NM.harp(w), 5.45 + i * 0.18, 0.20 + 0.015 * i, -0.6 + 0.2 * i, 0.80)
    P(ther('D5', 1.35, 'D6'), 5.45, 0.14, 0.0, 0.80)
    P(piano('D2', 1.4, 0.75), 5.45, 0.34, 0.0, 0.50)

    # ---- PHASE 4 (6.8s - 9.6s): Slow Descent & Divine Lightning Strikes ----
    # Radiant mythological resolution in D major / Lydian (a minor third away: the light)
    P(boom(), 6.8, 0.88, 0.0, 0.35)
    P(toll(), 6.8, 0.36, 0.0, 0.75)
    P(c, 6.8, 0.34, -0.15, 0.50)
    P(bass('D2', 3.4), 6.8, 0.28, 0.0, 0.35)
    P(piano('D2', 3.6, 0.65), 6.8, 0.32, 0.0, 0.55)
    for i, w in enumerate(('D3', 'A3', 'D4', 'Gb4', 'A4', 'E5')):
        P(voices(w, 3.6 - i * 0.15), 6.85 + i * 0.14, 0.16 - 0.01 * i, (-0.5, 0.5, -0.3, 0.3, -0.15, 0.15)[i], 0.88)
    for w, pan in (('D4', -0.25), ('A4', 0.25), ('Gb4', 0.0)):
        P(brass(w, 2.2, 0.42), 6.88, 0.16, pan, 0.60)
    # 5 divine lightning-bolt crystalline sparkles during slow descent
    for i, (lt, w) in enumerate(((7.15, 'D6'), (7.65, 'Gb6'), (8.15, 'A6'), (8.65, 'E6'), (9.15, 'D6'))):
        P(NM.bell(w[:-1] + '5'), lt, 0.14, -0.4 + 0.2 * i, 0.88)
        P(NM.harp(w), lt + 0.04, 0.22, 0.4 - 0.2 * i, 0.85)

    # ---- PHASE 5 (9.6s - 13.0s): Gentle, Tender Ending ----
    P(NM.pad(('D3', 'A3', 'Gb4'), 3.4, 950, 0.9), 9.4, 0.20, 0.0, 0.88)
    for i, (t0, w) in enumerate(((9.75, 'A5'), (10.30, 'Gb5'), (10.88, 'E5'), (11.52, 'D5'))):
        P(NM.box(w), t0, 0.24 - 0.025 * i, 0.22 - 0.14 * i, 0.88)
        P(NM.harp(w), t0 + 0.06, 0.15 - 0.02 * i, -0.22 + 0.14 * i, 0.90)
    # Two last serene clock ticks fading into peace
    P(tick_clock(0.95), 10.65, 0.16, -0.1, 0.55)
    P(tick_clock(0.82), 11.45, 0.11, 0.1, 0.65)
    P(piano('D5', 2.4, 0.22), 11.52, 0.16, 0.0, 0.92)
    return s, T


def make(assets):
    import soundfile as sf
    s, T = forge_cue()
    n = int(SR * T)
    wet = np.stack([low(_hall(s.W[c], c), 4400) for c in (0, 1)])
    x = (s.D + 0.58 * wet)[:, :n]
    x = x / max(1e-6, np.abs(x).max()) * 1.18
    x = np.tanh(x) * 0.72
    fade = int(SR * 2.1)
    x[:, -fade:] *= np.linspace(1.0, 0.0, fade) ** 1.7
    out_ogg = os.path.join(assets, 'sounds', 'worldsend', 'forge.ogg')
    os.makedirs(os.path.dirname(out_ogg), exist_ok=True)
    sf.write(out_ogg, x.T.astype(np.float32), SR, format='OGG', subtype='VORBIS')

    # Register in assets/bmcompanion/sounds.json
    sj = os.path.join(assets, 'sounds.json')
    if os.path.isfile(sj):
        with open(sj, 'r', encoding='utf-8') as f:
            o = json.load(f)
        o['worldsend.forge'] = {'sounds': [{'name': 'bmcompanion:worldsend/forge', 'stream': True}]}
        with open(sj, 'w', encoding='utf-8') as f:
            json.dump(o, f, indent='\t')
    rms = [float(round(np.sqrt((z ** 2).mean()), 3)) for z in np.array_split(x.mean(0), 13)]
    print(f'worldsend_music: wrote {out_ogg} ({os.path.getsize(out_ogg)} bytes), 1s-RMS={rms}')


if __name__ == '__main__':
    assets = sys.argv[1] if len(sys.argv) >= 2 else os.path.join(
        os.path.dirname(os.path.abspath(__file__)), 'mod', 'src', 'main', 'resources', 'assets', 'bmcompanion')
    make(assets)
