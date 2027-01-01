"""3.3a: how each follower arrives, faints and goes home (life.py plays them). Every follower has its own: its own poses,
its own way of moving, its own particles and sounds - written for it, from who it is, not one effect recoloured.
(life.check: every follower has all three of its own; none plays the placeholder, and every pose named is one it has.)

The building blocks (each returns beats; a moment is a list of them and its last tick):
  rig(t, k, dy, pitch, spin, ease, dz)   the whole body at tick t (k: its size, 1 = itself; dy: lifted, blocks; pitch: tipped,
                                         + forward / - back, degrees; spin: turned, degrees; dz: moved along its facing,
                                         blocks), eased there from the last key
  pose(t, name)  face(t, expr)  say(t, text)  cmd(t, *commands)
  cycle(t0, t1, poses, every)  a run of poses, one after another (a walk, a flicker of frames)
  hops(...)  wobble(...)       bounding along; side to side (a waddle, a shiver)
and the effects (commands, at the follower's feet): puff, ring, burst, column, rise, fall, rain, zig, spiral, spread, snd."""
import math

# --------------------------------------------------------------------------------------------------- the effects
def _rgb(col):
    c = col.lstrip('#')
    return tuple(int(c[i:i + 2], 16) / 255 for i in (0, 2, 4))


def dust(col, s=1.0):
    r, g, b = _rgb(col)
    return f'minecraft:dust{{color:[{r:.2f},{g:.2f},{b:.2f}],scale:{s:g}}}'


def fade(c1, c2, s=1.0):
    a, b = _rgb(c1), _rgb(c2)
    return (f'minecraft:dust_color_transition{{from_color:[{a[0]:.2f},{a[1]:.2f},{a[2]:.2f}],'
            f'to_color:[{b[0]:.2f},{b[1]:.2f},{b[2]:.2f}],scale:{s:g}}}')


def blk(b):
    return f'minecraft:block{{block_state:"minecraft:{b}"}}'


def itm(i):
    return f'minecraft:item{{item:"minecraft:{i}"}}'


def puff(p, y=1.0, sp=0.3, n=12, v=0.02, sy=None):
    return f'particle {p} ~ ~{y:g} ~ {sp:g} {sy if sy is not None else sp:g} {sp:g} {v:g} {n}'


def ring(p, y=0.1, r=1.0, n=12, a0=0.0):
    """points round a circle, still"""
    return [f'particle {p} ~{r * math.cos(a0 + 2 * math.pi * i / n):.2f} ~{y:g} ~{r * math.sin(a0 + 2 * math.pi * i / n):.2f} 0 0 0 0 1' for i in range(n)]


def burst(p, y=1.0, n=12, v=0.15, up=0.0):
    """flung outward, level (up: a lift to each)"""
    return [f'particle {p} ~ ~{y:g} ~ {math.cos(2 * math.pi * i / n):.2f} {up:g} {math.sin(2 * math.pi * i / n):.2f} {v:g} 0' for i in range(n)]


def column(p, h=2.0, n=8, sp=0.15, y0=0.0):
    return [f'particle {p} ~ ~{y0 + h * i / max(1, n - 1):.2f} ~ {sp:g} 0.05 {sp:g} 0 2' for i in range(n)]


def rise(p, y=0.5, n=10, v=0.08, sp=0.35):
    """drifting straight up (count 0: each moves along 0 1 0)"""
    return [f'particle {p} ~{sp * math.cos(i * 2.4):.2f} ~{y:g} ~{sp * math.sin(i * 2.4):.2f} 0 1 0 {v:g} 0' for i in range(n)]


def fall(p, y=3.0, n=10, v=0.12, sp=0.5):
    """dropping straight down"""
    return [f'particle {p} ~{sp * math.cos(i * 2.4):.2f} ~{y:g} ~{sp * math.sin(i * 2.4):.2f} 0 -1 0 {v:g} 0' for i in range(n)]


def rain(p, y=2.5, sp=0.6, n=10):
    return [f'particle {p} ~ ~{y:g} ~ {sp:g} 0.1 {sp:g} 0 {n}']


def zig(p, y0=0.2, y1=1.8, w=0.6, n=7, seed=1):
    """a scribble: a zigzag of dots up the body"""
    out = []
    m = n * 3
    for i in range(m):
        f = i / (m - 1)
        side = 1 if (i // 3) % 2 == 0 else -1
        x = side * w * (1 - 2 * ((i % 3) / 2)) * (0.4 + 0.6 * ((i * 7 + seed) % 5) / 4)
        out.append(f'particle {p} ~{x:.2f} ~{y0 + (y1 - y0) * f:.2f} ~{0.15 * math.sin(i + seed):.2f} 0 0 0 0 1')
    return out


def snd(s, vol=0.8, pitch=1.0):
    return f'playsound minecraft:{s} neutral @a[distance=..32] ~ ~ ~ {vol:g} {pitch:g}'


# --------------------------------------------------------------------------------------------------- the beats
def rig(t, k=1.0, dy=0.0, pitch=0.0, spin=0.0, ease='lin', dz=0.0):
    return [('rig', t, (k, dy, pitch, spin, dz), ease)]


def pose(t, name):
    return [('pose', t, name)]


def face(t, e):
    return [('face', t, e)]


def say(t, text):
    return [('say', t, text)]


def cmd(t, *cmds):
    out = []
    for c in cmds:
        out += c if isinstance(c, list) else [c]
    return [('cmd', t, out)]


def cycle(t0, t1, poses, every=3):
    """poses one after another from t0 until t1 (a walk, a run, a flicker of frames)"""
    out = []
    for i, t in enumerate(range(t0, t1, every)):
        out += pose(t, poses[i % len(poses)])
    return out


def hops(t0, n, every, h=0.5, dz0=0.0, dz1=0.0, k=1.0, spin=0.0):
    """n hops from t0, every `every` ticks: up h at each half, down at each end, moving dz0 -> dz1"""
    out = []
    for i in range(n):
        a = t0 + i * every
        z0 = dz0 + (dz1 - dz0) * i / n
        z1 = dz0 + (dz1 - dz0) * (i + 1) / n
        out += rig(a + every // 2, k, h, 0, spin, 'out', (z0 + z1) / 2) + rig(a + every, k, 0, 0, spin, 'in', z1)
    return out


def wobble(t0, t1, every=2, a=8.0, k=1.0, dy=0.0, dz0=0.0, dz1=0.0, base=0.0):
    """side to side about `base` (a waddle, a shiver), moving dz0 -> dz1"""
    out = []
    n = max(1, (t1 - t0) // every)
    for i, t in enumerate(range(t0 + every, t1 + 1, every), 1):
        out += rig(t, k, dy, 0, base + (a if i % 2 else -a), 'io', dz0 + (dz1 - dz0) * min(1, i / n))
    return out


def spiral(t0, t1, p, y0=0.0, y1=2.0, r=0.8, turns=2.0, per=2, r1=None):
    """a trail winding round the follower over ticks t0..t1 (per points a tick; r1: the radius it ends at)"""
    out = []
    n = max(1, t1 - t0)
    for i in range(n + 1):
        f = i / n
        rr = r + ((r1 if r1 is not None else r) - r) * f
        pts = []
        for j in range(per):
            a = 2 * math.pi * (turns * f + j / per)
            pts.append(f'particle {p} ~{rr * math.cos(a):.2f} ~{y0 + (y1 - y0) * f:.2f} ~{rr * math.sin(a):.2f} 0 0 0 0 1')
        out += cmd(t0 + i, pts)
    return out


def spread(t0, t1, p, r0=0.3, r1=1.6, y=0.05, n=14):
    """a ring on the ground, widening (or closing) over t0..t1 (a puddle spreading)"""
    out = []
    for i, t in enumerate(range(t0, t1 + 1, 2)):
        f = (t - t0) / max(1, t1 - t0)
        out += cmd(t, ring(p, y, r0 + (r1 - r0) * f, n, a0=i * 0.4))
    return out


def shift(dz, beats):
    """the effects in these beats, dz along the follower's facing (where it is in a dash or a leap, not where it began)"""
    return [(b[0], b[1], [f'execute positioned ^ ^ ^{dz:g} run {l}' for l in b[2]]) if b[0] == 'cmd' else b for b in beats]


def flatten(*parts):
    out = []
    for p in parts:
        out += p
    return out


M = flatten                                  # (a moment's beats)
CRAYON = ('#ff4a4a', '#ffb02a', '#ffe84a', '#4ad84a', '#4ab0ff', '#b06aff')
RAINBOW = ('#ff5a5a', '#ffa64a', '#fff05a', '#6aff7a', '#5ab4ff', '#c07aff')
GOLD = itm('gold_nugget')

# =================================================================================================== THE FOLLOWERS
STYLE = {}


def style(W, arrive, faint, home):
    STYLE[W] = {'arrive': arrive, 'faint': faint, 'home': home}


# ---- Queen Ava: the ghost queen of the Underwater Kingdom. Rises out of a pool of tide and curtseys; her ghost slips its form and
#      drifts up as soul-light; a curtsey, and back down into the tide.
AV, AV2 = '#6ad8e8', '#e8fcff'
style('ava',
      (M(rig(0, 0.9, -1.8), pose(0, 'tide'), cmd(0, snd('block.conduit.activate', 0.7, 1.3), ring('minecraft:splash', 0.1, 1.0, 14), ring(dust(AV, 1.4), 0.05, 1.2, 18)),
         spread(0, 14, dust(AV, 1.2), 0.4, 1.5), cmd(6, rise('minecraft:dripping_water', 0.4, 10, 0.02, 0.5)),
         rig(22, 1.0, 0.0, ease='io'), cmd(12, rise('minecraft:nautilus', 0.6, 12, 0.04)), cmd(22, snd('block.amethyst_block.chime', 0.6, 0.9)),
         pose(22, 'curtsey'), face(22, 'happy'), rig(36, 1.0), pose(36, 'idle_a')), 38),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.allay.hurt', 0.7, 0.6)),
         pose(8, 'tired'), rig(14, 1.0, -0.25, 12, ease='io'), cmd(14, rise('minecraft:soul', 0.5, 8, 0.03)),
         rig(26, 1.0, -0.25, 12), cmd(24, snd('block.conduit.deactivate', 0.8, 1.2), ring(fade(AV, AV2, 1.0), 0.1, 0.9, 14)),
         rig(48, 0.0, 1.6, 12, ease='in'), cmd(30, rise(fade(AV2, AV, 1.0), 0.8, 14, 0.04)), cmd(38, rise('minecraft:nautilus', 1.2, 10, 0.06)),
         cmd(48, snd('particle.soul_escape', 1.0, 0.8), puff('minecraft:soul', 2.0, 0.3, 8, 0.02))), 48),
      (M(rig(0, 1.0), pose(0, 'curtsey'), face(0, 'happy'), say(0, 'The tide calls me home, little one. I am never far.'),
         pose(14, 'cast_up'), cmd(14, snd('block.conduit.ambient.short', 0.8, 1.0)), pose(20, 'tide'), rig(20, 1.0),
         spiral(20, 36, 'minecraft:splash', 0.1, 1.8, 0.9, 2.5, 3), rig(38, 1.0, -2.2, 0, 90, 'in'),
         cmd(36, snd('entity.player.splash', 0.7, 1.4), ring(dust(AV, 1.2), 0.05, 1.3, 18)), cmd(38, ring('minecraft:bubble_pop', 0.1, 1.2, 14))), 38))

# ---- Queen Pearl: regal, a flourish for everything. Sweeps in on a twirl of pearl light; swoons; bows out in a shower of pearls.
PQ, PQ2 = '#5ae0d8', '#f4f0ff'
style('pearlq',
      (M(rig(0, 0.0, 0, 0, 540), pose(0, 'twirl'), cmd(0, snd('block.amethyst_block.resonate', 0.8, 1.4)), spiral(0, 14, fade(PQ, PQ2, 1.1), 0.0, 2.4, 0.9, 2.0, 3),
         rig(14, 1.0, 0, 0, 0, ease='out'), cmd(14, burst('minecraft:end_rod', 1.2, 14, 0.08), snd('block.note_block.chime', 0.7, 1.6)),
         pose(15, 'proclaim'), face(15, 'happy'), pose(26, 'bow'), rig(34, 1.0), pose(34, 'idle_a')), 36),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.6, 1.6)),
         pose(6, 'tired'), rig(10, 1.0, 0, -6, 25, ease='io'),
         rig(26, 1.0, -0.2, -84, 60, ease='in'), cmd(26, snd('block.amethyst_cluster.break', 0.8, 1.2), ring(dust(PQ, 1.2), 0.05, 1.0, 16)),
         rig(40, 1.0, -0.2, -84, 60), cmd(36, rise(fade(PQ2, PQ, 0.9), 0.3, 14, 0.05)),
         rig(52, 0.0, 0.4, -84, 60, ease='in'), cmd(50, burst('minecraft:end_rod', 0.3, 16, 0.05, 0.4), snd('block.amethyst_block.chime', 0.9, 0.7))), 52),
      (M(rig(0, 1.0), pose(0, 'bow'), face(0, 'happy'), say(0, 'We take our leave. Do try to behave.'), cmd(2, snd('block.note_block.bell', 0.6, 1.2)),
         pose(12, 'wink'), pose(20, 'twirl'), rig(20, 1.0),
         rig(36, 0.0, 1.4, 0, 720, ease='in'), spiral(20, 36, dust(PQ2, 1.0), 0.0, 3.0, 0.7, 3.0, 2),
         cmd(36, burst('minecraft:end_rod', 1.4, 18, 0.12, 0.2), rain('minecraft:white_ash', 3.2, 0.8, 20), snd('block.amethyst_block.resonate', 0.9, 1.7))), 36))

# ---- Bloo: a hulking, horned, bat-winged cat-beast of the deep woods, who'd rather nobody looked at him. Drops out of the canopy
#      and roars once; goes down hard, and the wind takes him off in a gust of dark leaves; turns his back and flaps away.
LEAF = blk('spruce_leaves')
style('bloo',
      (M(rig(0, 1.0, 4.0, 10), pose(0, 'pounce'), cmd(0, snd('entity.phantom.flap', 0.9, 0.6), fall(LEAF, 4.5, 12, 0.1, 0.9)),
         cmd(3, snd('entity.phantom.flap', 0.9, 0.5)), rig(9, 1.0, 0.0, 0, ease='in'), pose(8, 'crouch'),
         cmd(9, snd('entity.ravager.step', 1.0, 0.7), burst(blk('podzol'), 0.1, 18, 0.2, 0.15), puff(LEAF, 0.4, 0.8, 12, 0.05)),
         rig(13, 1.0, 0.15, -6, ease='out'), pose(13, 'roar'), face(13, 'angry'), cmd(13, snd('entity.polar_bear.warning', 0.7, 0.7), burst('minecraft:small_gust', 1.4, 8, 0.12)),
         rig(22, 1.0, 0, 0, ease='io'), pose(26, 'hmph'), face(26, 'neutral'), rig(34, 1.0), pose(34, 'idle_a')), 36),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.polar_bear.hurt', 0.8, 0.8)),
         rig(6, 1.0, 0, -8, ease='out'), pose(8, 'tired'), cmd(10, snd('entity.wolf.growl', 0.7, 0.5)),
         rig(22, 1.0, -0.4, 80, 20, 'in'), cmd(22, snd('entity.ravager.step', 1.0, 0.5), burst(blk('podzol'), 0.1, 20, 0.18), puff(LEAF, 0.3, 1.0, 14, 0.04)),
         rig(34, 1.0, -0.4, 80, 20), cmd(30, snd('entity.phantom.flap', 0.6, 0.4)),
         rig(46, 0.0, 0.6, 80, 140, 'in'), spiral(34, 46, LEAF, 0.2, 2.2, 0.8, 1.5, 4, 1.8),
         cmd(40, snd('block.azalea_leaves.fall', 1.0, 0.7), burst('minecraft:small_gust', 0.8, 10, 0.18, 0.1))), 46),
      (M(rig(0, 1.0), pose(0, 'hmph'), face(0, 'neutral'), say(0, '...Hmph. Don\'t follow me.'),
         rig(10, 1.0, 0, 0, 180, 'io'), pose(12, 'crouch'), rig(16, 1.0, -0.15, 0, 180, 'io'),
         pose(18, 'jump'), cmd(18, snd('entity.phantom.flap', 1.0, 0.6), burst('minecraft:small_gust', 0.2, 10, 0.2), puff(LEAF, 0.3, 0.8, 16, 0.08)),
         cmd(22, snd('entity.phantom.flap', 1.0, 0.55)), cmd(26, snd('entity.phantom.flap', 0.8, 0.5), fall(LEAF, 3.5, 10, 0.06, 1.0)),
         rig(32, 0.5, 6.0, -15, 180, 'in', 2.0)), 32))

# ---- The Stalker: an eyeless Dread hunter that stopped. It doesn't speak. Unfolds out of the ground in jerks; screams, folds, and
#      comes apart into ink; backs away, crawling, into nothing.
style('stalker',
      (M(rig(0, 1.0, -1.9, 30), pose(0, 'fold'), cmd(0, snd('entity.warden.emerge', 0.6, 1.4), puff('minecraft:sculk_soul', 0.2, 0.5, 10, 0.01)),
         rig(5, 1.0, -1.2, 30, ease='step'), rig(9, 1.0, -0.7, 20, ease='step'), cmd(9, puff('minecraft:squid_ink', 0.4, 0.4, 8, 0.01)),
         rig(13, 1.0, -0.2, 10, ease='step'), pose(13, 'unfold'), rig(16, 1.0, 0, 0, ease='step'), cmd(16, snd('block.sculk.break', 0.9, 0.5)),
         pose(20, 'tilt'), rig(30, 1.0), cmd(30, snd('block.sculk_sensor.clicking', 0.6, 0.7)), pose(34, 'idle_a'), rig(36, 1.0)), 36),
      (M(rig(0, 1.0), pose(0, 'scream'), cmd(0, snd('entity.ghast.hurt', 0.8, 0.5), burst('minecraft:sculk_charge_pop', 1.6, 10, 0.1)),
         pose(8, 'hurt'), rig(10, 1.0, 0, -10, ease='step'), pose(12, 'fold'), rig(14, 1.0, -0.3, -25, ease='step'), rig(18, 1.0, -0.6, -50, ease='step'),
         rig(22, 1.0, -0.9, -80, ease='step'), cmd(22, snd('block.sculk_shrieker.break', 0.8, 0.6), puff('minecraft:squid_ink', 0.4, 0.6, 20, 0.02)),
         rig(40, 0.0, -1.3, -80, ease='in'), cmd(30, rise('minecraft:sculk_soul', 0.2, 8, 0.03)), cmd(38, puff('minecraft:large_smoke', 0.3, 0.4, 10, 0.01))), 40),
      (M(rig(0, 1.0), pose(0, 'tilt'), say(0, '(it tilts its head at you, a long moment... and backs away into the dark)'),
         rig(12, 1.0, 0, 20), cycle(12, 34, ['crawl_0', 'crawl_2', 'crawl_4', 'crawl_6'], 3),
         rig(34, 1.0, -0.3, 20, 0, 'lin', -3.5), cmd(16, puff('minecraft:large_smoke', 0.2, 0.5, 8, 0.01)), cmd(26, puff('minecraft:squid_ink', 0.3, 0.6, 10, 0.01)),
         rig(35, 0.0, -0.3, 20, 0, 'step', -3.5), cmd(35, snd('block.sculk_sensor.clicking_stop', 0.7, 0.6))), 35))

# ---- The Arachno-Lantern: a carved gourd still burning, on long black legs. Cracks and unfolds, smouldering; gutters out, legs
#      buckling, to a cold gourd in smoke; rears, flares, and skitters off trailing embers.
style('lantern',
      (M(rig(0, 0.45, 0.0), pose(0, 'tired'), cmd(0, snd('block.pumpkin.carve', 0.9, 0.7), puff('minecraft:flame', 0.4, 0.15, 6, 0.01)),
         cmd(4, snd('block.wood.break', 0.7, 1.4), burst(blk('carved_pumpkin'), 0.4, 10, 0.15)),
         rig(10, 1.0, 0.1, ease='back'), pose(10, 'rear'), cmd(10, snd('entity.spider.ambient', 0.8, 0.7), burst('minecraft:flame', 0.8, 10, 0.06)),
         pose(18, 'stomp'), rig(20, 1.0), cmd(20, snd('entity.blaze.shoot', 0.5, 1.2), puff('minecraft:lava', 0.8, 0.2, 4, 0)), pose(28, 'idle_a'), rig(30, 1.0)), 30),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.spider.hurt', 0.8, 0.7)), pose(6, 'tired'),
         rig(16, 0.9, -0.35, 8, ease='in'), cmd(12, snd('block.fire.extinguish', 0.7, 0.8), rise('minecraft:smoke', 0.9, 10, 0.04, 0.2)),
         cmd(20, puff('minecraft:small_flame', 0.7, 0.1, 3, 0)), cmd(26, snd('block.fire.extinguish', 0.6, 0.6), rise('minecraft:large_smoke', 0.6, 8, 0.03, 0.2)),
         rig(30, 0.4, -0.2, 8, ease='io'), rig(42, 0.0, -0.2, 8, ease='in'), cmd(42, puff('minecraft:campfire_cosy_smoke', 0.3, 0.1, 3, 0.01), snd('block.wood.break', 0.6, 0.8))), 42),
      (M(rig(0, 1.0), pose(0, 'rear'), say(0, '(it clacks its legs together and its gourd flares - then off it skitters, smouldering)'),
         cmd(0, snd('entity.spider.ambient', 0.9, 0.9)), pose(8, 'flare'), cmd(8, burst('minecraft:flame', 1.0, 14, 0.1), snd('entity.blaze.shoot', 0.7, 1.0)),
         rig(14, 1.0), cycle(14, 32, ['run_0', 'run_1', 'run_2', 'run_3', 'run_4', 'run_5'], 2),
         rig(32, 1.0, 0, 0, 0, 'in', 7.0), cmd(18, puff('minecraft:small_flame', 0.3, 0.3, 6, 0.01)), cmd(24, puff('minecraft:small_flame', 0.3, 0.3, 6, 0.01)),
         cmd(28, snd('entity.spider.step', 0.8, 1.2)), rig(33, 0.0, 0, 0, 0, 'step', 7.0)), 33))

# ---- Bones: Emma's shark, all grin, in his ball of water. The water gathers and he bursts in; goes belly-up and his ball bursts;
#      a flip of the tail and a dive.
style('bones',
      (M(rig(0, 0.0, 0.6), pose(0, 'charge'), cmd(0, snd('block.bubble_column.upwards_inside', 0.8, 1.2)), spiral(0, 10, 'minecraft:falling_water', 2.0, 0.6, 1.4, 1.5, 3, 0.3),
         rig(10, 1.15, 0.6, -10, ease='out'), cmd(10, snd('entity.dolphin.splash', 1.0, 0.9), burst('minecraft:splash', 0.8, 18, 0.25, 0.2), ring('minecraft:bubble_pop', 0.6, 0.9, 14)),
         rig(16, 1.0, 0.0, ease='io'), pose(16, 'happy'), face(16, 'happy'), cmd(16, snd('entity.dolphin.play', 0.7, 1.0)), pose(26, 'idle_a'), rig(28, 1.0)), 28),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.dolphin.hurt', 0.8, 0.8)), pose(6, 'thrash_a'), pose(9, 'thrash_b'), pose(12, 'tired'),
         rig(26, 1.0, 0.6, -170, 0, 'io'), cmd(26, snd('entity.player.splash', 0.8, 1.4), burst('minecraft:splash', 0.8, 22, 0.3, 0.1), puff('minecraft:falling_water', 1.0, 0.6, 16)),
         cmd(30, rise('minecraft:bubble_pop', 0.4, 10, 0.05)), rig(40, 1.0, 0.0, -170, 0, 'in'),
         rig(50, 0.0, -0.2, -170, 0, 'in'), cmd(48, snd('block.bubble_column.bubble_pop', 0.8, 0.8), ring('minecraft:dripping_water', 0.6, 0.6, 10))), 50),
      (M(rig(0, 1.0), pose(0, 'happy'), face(0, 'happy'), say(0, '(Bones grins his biggest grin, flicks his tail - and dives for home)'),
         pose(10, 'thrash_a'), pose(13, 'thrash_b'), rig(14, 1.0), rig(22, 1.0, 1.6, -40, 0, 'out', 1.0), cmd(15, snd('entity.dolphin.jump', 0.9, 1.0)),
         rig(32, 0.5, -2.0, 70, 0, 'in', 2.5), cmd(29, snd('entity.player.splash.high_speed', 1.0, 1.0), column('minecraft:splash', 2.4, 8), burst('minecraft:splash', 0.3, 20, 0.3, 0.3)),
         cmd(32, ring('minecraft:bubble_pop', 0.1, 1.3, 16)), rig(33, 0.0, -2.0, 70, 0, 'step', 2.5)), 33))

# ---- Bender: the goodest boy. Comes bounding in from afar, tail going, hearts; a yelp, a whine, a lie-down and a doze; grabs his
#      ball and trots off home.
style('bender',
      (M(rig(0, 1.0, 0, 0, 0, dz=-6.0), cycle(0, 18, ['run_0', 'run_1', 'run_2', 'run_3'], 2), cmd(0, snd('entity.wolf.ambient', 0.8, 1.3)),
         rig(18, 1.0, 0, 0, 0, 'out', 0.0), cmd(4, puff(blk('dirt'), 0.1, 0.3, 4, 0)), cmd(10, puff(blk('dirt'), 0.1, 0.3, 4, 0)), cmd(16, snd('entity.wolf.pant', 0.8, 1.2)),
         pose(18, 'jump'), rig(22, 1.0, 0.6, -10, ease='out'), rig(26, 1.0, 0, 0, ease='in'), pose(26, 'happy'), face(26, 'happy'),
         cmd(26, puff('minecraft:heart', 1.2, 0.4, 4, 0), snd('entity.wolf.ambient', 0.8, 1.5)), pose(36, 'idle_a'), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.wolf.hurt', 0.8, 1.1)), pose(8, 'tired'), cmd(10, snd('entity.wolf.whine', 0.8, 1.0)),
         pose(16, 'lie'), rig(18, 1.0, -0.05), pose(26, 'sleep'), cmd(26, snd('entity.wolf.whine', 0.6, 0.8)), rig(34, 1.0, -0.05),
         rig(48, 0.0, -0.05, ease='in'), cmd(34, rise('minecraft:white_ash', 0.4, 8, 0.02)), cmd(46, puff('minecraft:poof', 0.3, 0.3, 10, 0.02))), 48),
      (M(rig(0, 1.0), pose(0, 'sniff'), say(0, '(Bender grabs his ball, gives you one last tail-wag, and trots off home)'),
         pose(8, 'bite_up'), pose(11, 'bite'), cmd(11, snd('entity.item.pickup', 0.6, 0.8)), pose(14, 'happy'), cmd(14, snd('entity.wolf.ambient', 0.7, 1.4)),
         rig(14, 1.0), rig(20, 1.0, 0, 0, 180, 'io'), cycle(20, 40, ['walk_0', 'walk_1', 'walk_2', 'walk_3'], 3), rig(40, 1.0, 0, 0, 180, 'lin', 5.0),
         cmd(26, puff(blk('dirt'), 0.1, 0.2, 3, 0)), cmd(34, puff(blk('dirt'), 0.1, 0.2, 3, 0)), rig(41, 0.0, 0, 0, 180, 'step', 5.0)), 41))

# ---- Mr. Capshun: the narrator, a stick figure flat as paper. Peels up off the ground like a page, narrating himself; flutters
#      down flat like a dropped sheet; turns side-on - and a flat man side-on is nobody at all.
PAPER = itm('paper')
INKY = dust('#1a1a1a', 0.5)
style('capshun',
      (M(rig(0, 1.0, 0.02, -90), say(0, '"And lo - our hero RETURNS." (he says, of himself)'), cmd(0, snd('item.book.page_turn', 1.0, 0.8), zig(INKY, 0.05, 0.1, 0.8, 5)),
         rig(12, 1.0, 0.0, -20, ease='out'), cmd(8, snd('ui.cartography_table.take_result', 0.8, 1.2)),
         rig(16, 1.0, 0, 0, ease='io'), pose(16, 'paint_a'), cmd(16, zig(dust('#1a1a1a', 0.6), 0.1, 1.9, 0.5, 6)), pose(22, 'paint_b'),
         pose(28, 'wave_a'), face(28, 'happy'), cmd(28, snd('item.book.page_turn', 0.7, 1.4)), pose(38, 'idle_a'), rig(40, 1.0)), 40),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), say(0, '"Our hero... has fainted." (He narrates this, faintly.)'), cmd(0, snd('item.book.put', 0.9, 1.4)),
         pose(8, 'tired'), rig(10, 1.0, 0.3, -30, ease='out'), rig(16, 1.0, 0.25, 15, 20, 'io'), rig(22, 1.0, 0.18, -45, -10, 'io'), rig(28, 1.0, 0.1, 20, 15, 'io'),
         rig(36, 1.0, 0.02, -90, 0, 'in'), cmd(36, snd('item.book.page_turn', 0.8, 0.6), puff(PAPER, 0.1, 0.4, 6, 0.05)),
         rig(48, 0.0, 0.02, -90, ease='in'), cmd(44, zig(dust('#9a9a9a', 0.5), 0.05, 0.1, 0.8, 4))), 48),
      (M(rig(0, 1.0), pose(0, 'wave_b'), face(0, 'happy'), say(0, '"And with that, he exits. Stage left." (He points. It is stage right.)'),
         cmd(0, snd('item.book.page_turn', 0.8, 1.2)), pose(16, 'idle_a'), rig(16, 1.0), rig(24, 1.0, 0, 0, 90, 'in'), cmd(24, snd('item.book.put', 0.6, 2.0)),
         rig(30, 1.0, 0, 0, 90), rig(31, 0.0, 0, 0, 90, 'step'), cmd(31, puff(PAPER, 1.0, 0.1, 3, 0.02))), 31))

# ---- Kettle: the first Buddy, all play. Skips in on a jump rope; plops down and fades like a crayon rubbing; cartwheels off to
#      recess.
style('kettle',
      (M(rig(0, 1.0, 0, 0, 0, dz=-4.0), cmd(0, snd('block.note_block.chime', 0.6, 1.6)),
         hops(0, 5, 5, 0.45, -4.0, 0.0), cycle(0, 25, ['rope_a', 'rope_b'], 5),
         cmd(5, snd('entity.player.attack.sweep', 0.3, 2.0)), cmd(15, snd('entity.player.attack.sweep', 0.3, 2.0)),
         pose(26, 'happy'), face(26, 'happy'), cmd(26, burst(dust(CRAYON[0], 1.0), 1.4, 4, 0.08), burst(dust(CRAYON[4], 1.0), 1.4, 4, 0.08), snd('block.note_block.bell', 0.6, 1.4)),
         pose(32, 'wave_b'), rig(42, 1.0), pose(42, 'idle_a')), 44),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.6, 1.8)), pose(6, 'tired'),
         rig(14, 1.0, -0.5, -15, ease='in'), cmd(14, snd('block.wool.fall', 0.9, 1.0), puff(dust('#c8c8c8', 0.8), 0.2, 0.4, 8)),
         rig(26, 1.0, -0.5, -15), [b for i, c in enumerate(CRAYON) for b in cmd(26 + i * 2, puff(dust(c, 0.9), 0.8, 0.35, 5, 0.01))],
         rig(40, 0.0, -0.5, -15, ease='in'), cmd(40, snd('block.note_block.chime', 0.5, 0.6))), 40),
      (M(rig(0, 1.0), pose(0, 'recess_a'), face(0, 'happy'), say(0, 'Recess is over! Bye bye! BYE! ...bye!'), pose(6, 'recess_b'), pose(12, 'wave_b'),
         cmd(12, snd('block.note_block.bell', 0.6, 1.6)), rig(18, 1.0), cycle(18, 34, ['cart_0', 'cart_1', 'cart_2', 'cart_3'], 2),
         rig(34, 1.0, 0, 0, 0, 'lin', 5.5), cmd(20, puff(dust(CRAYON[2], 0.8), 0.3, 0.2, 4)), cmd(26, puff(dust(CRAYON[3], 0.8), 0.3, 0.2, 4)),
         cmd(30, snd('entity.player.attack.sweep', 0.4, 1.8)), rig(36, 0.0, 0.5, 0, 0, 'in', 6.5), cmd(36, puff(dust(CRAYON[5], 1.0), 0.6, 0.3, 8))), 36))

# ---- Rufus Gnaw: rat for hire, for keeps. Marches in, salutes and flips a coin; goes down on a knee, then flat, his purse
#      spilling; salutes, flips his coin, and is gone in a smoke bomb.
style('rufus',
      (M(rig(0, 1.0, 0, 0, 0, dz=-3.0), cycle(0, 16, ['walk_0', 'walk_1', 'walk_2', 'walk_3'], 3), cmd(0, snd('item.armor.equip_leather', 0.8, 1.0)),
         rig(16, 1.0, 0, 0, 0, 'out', 0.0), cmd(6, snd('block.gravel.step', 0.5, 1.2)), cmd(12, snd('block.gravel.step', 0.5, 1.2)),
         pose(16, 'salute'), face(16, 'happy'), cmd(17, snd('item.armor.equip_chain', 0.7, 1.4)),
         pose(26, 'count_coins'), cmd(26, rise(GOLD, 1.0, 1, 0.25, 0.0), snd('block.chain.place', 0.5, 2.0)), pose(36, 'idle_a'), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.7, 1.4)), pose(6, 'tired'),
         rig(12, 1.0, -0.35, 10, ease='in'), cmd(12, snd('item.armor.equip_chain', 0.7, 0.6), burst(GOLD, 0.6, 8, 0.15, 0.2)),
         rig(26, 1.0, -0.35, 10), rig(36, 1.0, -0.4, -82, 0, 'in'), cmd(36, snd('block.chain.fall', 0.8, 1.0), burst(blk('dirt'), 0.1, 10, 0.12)),
         rig(48, 0.0, -0.4, -82, ease='in'), cmd(44, puff('minecraft:smoke', 0.3, 0.4, 12, 0.01))), 48),
      (M(rig(0, 1.0), pose(0, 'salute'), face(0, 'happy'), say(0, 'Contract stands. Whistle when there\'s work.'), cmd(0, snd('item.armor.equip_chain', 0.6, 1.4)),
         pose(12, 'count_coins'), cmd(14, rise(GOLD, 1.2, 1, 0.3, 0.0), snd('block.chain.place', 0.6, 2.0)), pose(22, 'slash_up'), rig(22, 1.0),
         cmd(24, snd('entity.generic.extinguish_fire', 0.8, 0.8), puff('minecraft:large_smoke', 0.8, 0.5, 30, 0.04), puff('minecraft:poof', 0.6, 0.6, 20, 0.05)),
         rig(25, 0.0, ease='step'), cmd(28, puff('minecraft:smoke', 1.0, 0.6, 16, 0.02))), 28))

# ---- Henry: a black cat with flair and a temper. Flips in and lands like he meant it; hisses, curls up, melts into shadow;
#      struts off without a backward look.
style('henry',
      (M(rig(0, 1.0, 2.0, 0, 0, dz=-1.5), cycle(0, 10, ['flip_0', 'flip_1', 'flip_2', 'flip_3'], 2), cmd(0, snd('entity.cat.ambient', 0.7, 1.0)),
         rig(10, 1.0, 0, 0, 0, 'in', 0.0), pose(10, 'land'), cmd(10, snd('block.wool.step', 0.8, 1.2), puff(dust('#1a1a1a', 0.8), 0.1, 0.3, 6)),
         pose(16, 'strut'), face(16, 'happy'), pose(26, 'groom'), cmd(26, snd('entity.cat.purr', 0.6, 1.0)), pose(38, 'idle_a'), rig(40, 1.0)), 40),
      (M(rig(0, 1.0), pose(0, 'hiss'), face(0, 'angry'), cmd(0, snd('entity.cat.hiss', 0.9, 1.0)), pose(8, 'hurt'), cmd(8, snd('entity.cat.hurt', 0.8, 1.0)),
         pose(16, 'lie'), rig(18, 1.0, -0.05), pose(26, 'sleep'), cmd(26, snd('entity.cat.purr', 0.5, 0.8)),
         rig(32, 1.0, -0.05), rig(46, 0.0, -0.05, ease='io'), cmd(34, puff('minecraft:squid_ink', 0.2, 0.3, 6, 0.0)), cmd(42, puff(dust('#101018', 1.2), 0.2, 0.4, 14))), 46),
      (M(rig(0, 1.0), pose(0, 'strut'), say(0, '(Henry flicks his tail at you and saunters off - not looking back. Not even once.)'),
         rig(8, 1.0, 0, 0, 180, 'io'), cycle(8, 30, ['walk_0', 'walk_1', 'walk_2', 'walk_3'], 3), rig(30, 1.0, 0, 0, 180, 'lin', 3.5),
         pose(30, 'perch_hop'), rig(34, 1.0, 1.4, 0, 180, 'out', 4.6), cmd(31, snd('entity.cat.ambient', 0.6, 1.2)), rig(36, 0.0, 1.4, 0, 180, 'step', 4.6)), 36))

# ---- Nia: Henry's tortoiseshell, who comes on clear, starry nights. Nothing about her is sad: she is simply, gently, there.
#      Gathers out of starlight to a little bell; curls up and dims to a soft glow; blinks slowly at you and drifts up to the stars.
NI = '#e0a050'
STAR = 'minecraft:end_rod'
style('nia',
      (M(rig(0, 0.0, 0.4), cmd(0, snd('block.note_block.bell', 0.5, 2.0), fall(STAR, 3.0, 8, 0.05, 0.6)),
         rig(20, 1.0, 0.0, ease='io'), spiral(2, 18, fade('#fff4d0', NI, 0.6), 1.6, 0.2, 0.6, 1.0, 2), cmd(12, puff('minecraft:firefly', 0.6, 0.6, 4, 0)),
         pose(20, 'knead'), face(20, 'happy'), cmd(20, snd('entity.cat.purr', 0.7, 1.1)), pose(32, 'cuddle'), cmd(32, snd('block.note_block.bell', 0.4, 2.0)),
         pose(44, 'idle_a'), rig(46, 1.0)), 46),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.cat.hurt', 0.6, 1.2)), pose(6, 'lie'), pose(16, 'sleep'), cmd(16, snd('entity.cat.purr', 0.6, 0.9)),
         rig(20, 1.0, -0.05), rig(52, 0.0, -0.05, ease='io'), cmd(24, puff(fade('#fff4d0', NI, 0.7), 0.3, 0.4, 8, 0)),
         cmd(34, puff('minecraft:firefly', 0.4, 0.5, 3, 0)), cmd(44, rise(STAR, 0.3, 6, 0.03, 0.3)), cmd(52, snd('block.note_block.bell', 0.4, 1.8))), 52),
      (M(rig(0, 1.0), pose(0, 'groom'), say(0, '(Nia blinks at you, slow and soft - the way cats say "I love you" - and goes back up to the stars)'),
         pose(16, 'sleep_b'), cmd(16, snd('entity.cat.purr', 0.6, 1.0)), rig(20, 1.0), rig(44, 0.0, 2.6, 0, 0, 'in'),
         spiral(22, 44, fade('#fff4d0', '#a8c8ff', 0.6), 0.3, 3.0, 0.5, 2.0, 2), cmd(30, rise(STAR, 0.8, 6, 0.06, 0.3)),
         cmd(44, snd('block.note_block.bell', 0.5, 2.0), burst(STAR, 2.8, 8, 0.04, 0.2))), 44))

# ---- The Gem of Creativity: faceless, it speaks in emoticons. Sinks from on high in a rainbow spiral; drains grey and cracks;
#      spins up into a burst of every colour it ever made.
GM = '#5ae0a0'
style('gem',
      (M(rig(0, 0.6, 4.0), pose(0, 'happy'), cmd(0, snd('block.amethyst_block.resonate', 0.9, 1.6)),
         [b for i, c in enumerate(RAINBOW) for b in spiral(i * 3, i * 3 + 6, dust(c, 0.9), 4.0 - i * 0.6, 3.4 - i * 0.6, 1.1, 0.7, 1)],
         rig(18, 1.0, 0.0, 0, 720, 'out'), cmd(18, snd('block.amethyst_block.chime', 0.9, 1.8), burst('minecraft:end_rod', 1.0, 12, 0.06)),
         say(20, '(:D)'), pose(22, 'conjure_up'), pose(28, 'conjure'), cmd(28, puff('minecraft:totem_of_undying', 1.0, 0.4, 10, 0.05)), pose(36, 'idle_a'), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), pose(0, 'hurt'), say(0, '(;( )'), cmd(0, snd('block.amethyst_cluster.hit', 0.9, 0.7)), pose(6, 'tired'),
         rig(16, 1.0, -0.6, 0, 40, 'in'), cmd(16, snd('block.amethyst_block.fall', 1.0, 0.6), puff(fade(GM, '#6a6a6a', 1.0), 0.6, 0.3, 14)),
         cmd(22, burst(blk('emerald_block'), 0.5, 10, 0.12)), say(24, '(-_- ...)'), rig(30, 1.0, -0.6, 0, 40),
         rig(42, 0.0, -0.6, 0, 40, 'in'), cmd(40, snd('block.amethyst_cluster.break', 0.9, 0.5), puff(dust('#8a8a8a', 0.8), 0.6, 0.3, 10))), 42),
      (M(rig(0, 1.0), pose(0, 'conjure_up'), say(0, '(the Gem twinkles goodbye: c: <3)'), cmd(0, snd('block.amethyst_block.chime', 0.8, 1.5)),
         pose(10, 'conjure'), rig(12, 1.0), rig(30, 0.4, 4.5, 0, 1080, 'in'),
         [b for i, c in enumerate(RAINBOW) for b in spiral(12 + i * 2, 30, dust(c, 0.8), 0.6, 4.2, 0.4 + i * 0.1, 2.0, 1)],
         cmd(30, 'particle minecraft:firework ~ ~4.6 ~ 0.2 0.2 0.2 0.12 40', snd('entity.firework_rocket.twinkle', 1.0, 1.2)), rig(31, 0.0, 4.5, ease='step')), 31))

# ---- The Gutter Gentry: Batty, Eggbert and the Count - Buddies, gentlefolk of the gutter (in their chibi look, the chibi poses).
# Batty swoops in screeching; flips upside down - hanging, dizzy - and puffs into fluff; flaps off up into the night.
BA = '#8a8ad8'
style('batty',
      (M(rig(0, 1.0, 3.0, 25, 0, dz=-3.5), cmd(0, snd('entity.bat.takeoff', 0.9, 1.2)),
         rig(12, 1.0, 0.5, 0, 0, 'out', 0.0), cycle(0, 12, ['wing_flap', 'idle_a'], 2), cmd(6, snd('entity.bat.ambient', 0.6, 1.3)),
         rig(16, 1.0, 0.0, ease='io'), pose(16, 'screech'), cmd(16, snd('entity.bat.ambient', 0.9, 1.6), burst(dust(BA, 0.8), 1.0, 10, 0.1)),
         pose(26, 'happy'), face(26, 'happy'), pose(34, 'idle_a'), rig(36, 1.0)), 36),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.bat.hurt', 0.9, 1.0)), pose(6, 'tired'),
         rig(18, 1.0, 1.2, 180, 0, 'io'), cmd(18, snd('entity.bat.ambient', 0.6, 0.7)), [b for t in (20, 26, 32) for b in cmd(t, puff('minecraft:crit', 2.2, 0.3, 4, 0))],
         rig(34, 1.0, 1.2, 180, 20), rig(44, 0.0, 1.0, 180, 20, 'in'), cmd(42, puff('minecraft:white_ash', 1.0, 0.4, 20, 0.02), puff(dust(BA, 0.6), 1.0, 0.3, 10))), 44),
      (M(rig(0, 1.0), pose(0, 'happy'), say(0, '(Batty squeaks a goodbye and flutters off into the dark)'), cmd(0, snd('entity.bat.ambient', 0.7, 1.4)),
         rig(8, 1.0), cycle(8, 30, ['wing_flap', 'idle_a'], 2), rig(30, 0.6, 5.0, -20, 0, 'in', 4.0),
         [b for t in (8, 14, 20, 26) for b in cmd(t, snd('entity.bat.takeoff', 0.5, 1.3))], rig(31, 0.0, 5.0, ease='step')), 31))

# Eggbert hatches - a wobble, a crack, POP; wobbles over and cracks, goo spilling; rolls himself home.
style('eggbert',
      (M(rig(0, 0.55), pose(0, 'tired'), wobble(0, 12, 2, 12, 0.55), cmd(0, snd('entity.turtle.egg_crack', 0.9, 1.0)), cmd(6, snd('entity.turtle.egg_crack', 0.9, 1.2), puff('minecraft:egg_crack', 0.4, 0.3, 6, 0)),
         rig(16, 1.15, 0.2, ease='back'), pose(16, 'jump'), cmd(16, snd('entity.turtle.egg_hatch', 1.0, 1.0), burst(itm('egg'), 0.6, 10, 0.15, 0.2), puff('minecraft:egg_crack', 0.6, 0.4, 12, 0)),
         rig(22, 1.0, 0, ease='io'), pose(22, 'happy'), face(22, 'happy'), pose(32, 'idle_a'), rig(34, 1.0)), 34),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.turtle.hurt', 0.8, 1.4)), wobble(4, 20, 4, 15),
         rig(30, 1.0, -0.1, 88, 0, 'in'), cmd(30, snd('entity.turtle.egg_crack', 1.0, 0.7), puff('minecraft:egg_crack', 0.3, 0.4, 14, 0), puff('minecraft:item_slime', 0.2, 0.4, 10, 0)),
         rig(40, 1.0, -0.1, 88), rig(50, 0.0, -0.1, 88, ease='in'), cmd(48, burst(itm('egg'), 0.3, 8, 0.1, 0.15))), 50),
      (M(rig(0, 1.0), pose(0, 'goo_throw_up'), say(0, '(Eggbert waves a claw - and rolls himself home, wobbling)'), cmd(0, snd('entity.turtle.ambient_land', 0.6, 1.4)),
         pose(10, 'tired'), rig(12, 1.0), rig(16, 0.8, 0, 90, 0, 'io'), rig(36, 0.8, 0, 90 + 720, 0, 'lin', 5.0),
         cmd(20, puff('minecraft:item_slime', 0.1, 0.2, 3)), cmd(28, puff('minecraft:item_slime', 0.1, 0.2, 3)), rig(37, 0.0, 0, 90, 0, 'step', 5.0)), 37))

# The Count: a dapper gentleman, hat and cane. A conjurer's puff, a hop and a tip of the hat; topples over stiff as a plank; tips
# his hat, strolls off swinging his cane, and vanishes in a twirl of stage smoke.
style('count',
      (M(rig(0, 0.0), pose(0, 'cane_up'), cmd(0, snd('entity.evoker.prepare_summon', 0.5, 1.6), puff('minecraft:white_smoke', 1.0, 0.5, 30, 0.04), puff('minecraft:crit', 1.2, 0.4, 10, 0.1)),
         rig(4, 1.0, 0.0, ease='back'), cmd(4, snd('block.note_block.chime', 0.7, 1.2)), hops(6, 1, 6, 0.3), pose(12, 'tip_hat'), face(12, 'happy'),
         cmd(13, snd('item.armor.equip_leather', 0.6, 1.4)), pose(24, 'cane'), pose(32, 'idle_a'), rig(34, 1.0)), 34),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.6, 0.9)), pose(6, 'tired'),
         rig(16, 1.0, 0, -6, ease='io'), rig(28, 1.0, 0, -90, 0, 'in'), cmd(28, snd('block.wood.fall', 1.0, 0.8), burst(dust('#c8c8c8', 0.9), 0.1, 12, 0.12)),
         rig(40, 1.0, 0, -90), rig(50, 0.0, 0, -90, ease='in'), cmd(48, puff('minecraft:white_smoke', 0.3, 0.4, 14, 0.02))), 50),
      (M(rig(0, 1.0), pose(0, 'tip_hat'), face(0, 'happy'), say(0, '"Good day to you. Do mind the gutters."'), cmd(0, snd('item.armor.equip_leather', 0.6, 1.2)),
         rig(10, 1.0, 0, 0, 180, 'io'), cycle(10, 28, ['walk_0', 'cane', 'walk_2', 'cane_up'], 3), rig(28, 1.0, 0, 0, 180, 'lin', 2.5),
         rig(34, 0.0, 0.2, 0, 540, 'in', 2.5), cmd(31, snd('entity.evoker.prepare_summon', 0.4, 1.8)), spiral(28, 34, 'minecraft:white_smoke', 0.2, 2.0, 0.6, 1.5, 4),
         cmd(34, puff('minecraft:crit', 1.0, 0.4, 10, 0.1))), 34))

# ---- The Sky Buddies: Sunny, Snooze (and Twinkle) and Nimbus. Float down out of the sky on a sunbeam and twinkles; the sun sets
#      on them as Nimbus drizzles; up they go, past a rainbow.
SK = '#ffd04a'
style('sky',
      (M(rig(0, 1.0, 6.0), pose(0, 'forecast_a'), cmd(0, snd('block.beacon.power_select', 0.6, 1.6), column('minecraft:end_rod', 6.0, 10, 0.2)),
         rig(24, 1.0, 0.0, ease='out'), cmd(8, fall('minecraft:firework', 5.0, 6, 0.05, 0.5)), cmd(14, puff('minecraft:falling_water', 3.0, 0.6, 6, 0)),
         pose(24, 'forecast_b'), cmd(24, snd('block.amethyst_block.chime', 0.7, 1.6), ring(dust(SK, 1.2), 0.1, 1.2, 14)),
         pose(30, 'happy'), face(30, 'happy'), pose(40, 'wave_a'), rig(48, 1.0), pose(48, 'idle_a')), 50),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.5, 1.8)), pose(8, 'drizzle'), cmd(8, rain('minecraft:falling_water', 2.4, 0.5, 12)),
         cmd(14, rain('minecraft:falling_water', 2.4, 0.5, 12), snd('weather.rain', 0.4, 1.4)), pose(20, 'tired'), cmd(20, rain('minecraft:falling_water', 2.4, 0.5, 12)),
         rig(22, 1.0), rig(46, 0.0, -0.8, 10, 0, 'in'), cmd(24, puff(fade(SK, '#3a3a8a', 1.2), 1.0, 0.6, 16)), cmd(34, puff(fade('#ff8a4a', '#2a2a6a', 1.2), 0.8, 0.6, 16)),
         cmd(44, puff('minecraft:firework', 0.6, 0.4, 4, 0))), 46),
      (M(rig(0, 1.0), pose(0, 'wave_b'), face(0, 'happy'), say(0, 'Sunny: "Same time tomorrow!" - Nimbus: ":3" - Snooze: "...zzz."'), cmd(0, snd('block.note_block.chime', 0.6, 1.4)),
         pose(14, 'lull_a'), rig(16, 1.0), rig(40, 0.3, 7.0, 0, 0, 'in'),
         [b for i, c in enumerate(RAINBOW) for b in cmd(18 + i, ring(dust(c, 1.0), 2.0 + i * 0.15, 1.6 - i * 0.12, 20))],
         cmd(30, snd('block.amethyst_block.chime', 0.6, 2.0)), rig(41, 0.0, 7.0, ease='step')), 41))


# ---- The 8-bit trio: sprites out of an old cartridge. Everything steps - no smooth motion - to chip-tune blips.
def bits(t0, notes, vol=0.6):
    """a chiptune: (dt, pitch) blips on the bit note"""
    return flatten(*[cmd(t0 + dt, snd('block.note_block.bit', vol, p)) for dt, p in notes])


UP = [(0, 1.0), (2, 1.26), (4, 1.5), (6, 2.0)]
DOWN = [(0, 1.5), (3, 1.19), (6, 0.94), (9, 0.75), (12, 0.5)]
# 8-Bit Emma: drops in from the top of the screen and lands stomping; the old game-over hop, and down off the bottom of the screen;
# a power-up flash and she warps out.
style('pxemma',
      (M(rig(0, 1.0, 4.0), pose(0, 'stomp_0'), rig(2, 1.0, 3.0, ease='step'), rig(4, 1.0, 2.0, ease='step'), rig(6, 1.0, 1.0, ease='step'), rig(8, 1.0, 0.0, ease='step'),
         cycle(8, 26, ['stomp_2', 'stomp_4', 'stomp_6', 'stomp_8'], 4), cmd(8, burst(dust('#ff6ac8', 1.4), 0.1, 8, 0.15)), bits(0, [(0, 2.0), (2, 1.5), (4, 1.0), (8, 0.7)]),
         bits(26, UP), cycle(26, 36, ['idle_0', 'idle_2'], 5), rig(36, 1.0), pose(36, 'idle_a')), 38),
      (M(rig(0, 1.0), pose(0, 'rest_0'), bits(0, [(0, 2.0)]), rig(10, 1.0), rig(11, 1.0, 1.0, ease='step'), rig(14, 1.0, 1.4, ease='step'), rig(18, 1.0, 1.0, ease='step'),
         rig(21, 1.0, 0.0, ease='step'), rig(24, 1.0, -1.0, ease='step'), rig(27, 1.0, -2.0, ease='step'), rig(30, 0.0, -2.0, ease='step'), bits(14, DOWN),
         cmd(30, puff(dust('#ff6ac8', 1.2), 0.2, 0.3, 8))), 30),
      (M(rig(0, 1.0), say(0, 'GAME SAVED. Press START to continue!'), cycle(0, 21, ['power_0', 'power_1', 'power_2', 'power_3', 'power_4', 'power_5', 'power_6'], 3),
         bits(0, [(0, 1.0), (3, 1.5), (6, 2.0), (9, 1.5), (12, 2.0)]), cmd(12, burst(dust('#ffe0f4', 1.4), 1.0, 12, 0.15)),
         rig(21, 1.0), rig(23, 0.75, ease='step'), rig(25, 0.5, ease='step'), rig(27, 0.25, ease='step'), rig(29, 0.0, ease='step'), bits(21, UP, 0.7)), 29))
# 8-Bit Leo: beamed in down a column of blue pixels, flickering into place, shield up; the hurt-flicker, on and off, until he's gone;
# a sword flourish and he dashes off the edge of the screen.
style('pxleo',
      (M(rig(0, 0.0), pose(0, 'block_0'), cmd(0, column(dust('#4ab0ff', 1.6), 3.0, 8, 0.1)), bits(0, [(0, 0.8), (1, 1.0), (2, 1.2), (3, 1.4)]),
         [b for t in range(4, 16, 2) for b in rig(t, 1.0 if (t // 2) % 2 else 0.0, ease='step')], rig(16, 1.0, ease='step'),
         cycle(16, 28, ['block_2', 'block_4', 'block_6'], 4), bits(16, [(0, 1.5), (2, 2.0)]), rig(30, 1.0), pose(30, 'idle_a')), 32),
      (M(rig(0, 1.0), pose(0, 'rest_0'), bits(0, [(0, 0.6), (2, 0.5)]),
         [b for t in range(4, 32, 2) for b in rig(t, 0.0 if (t // 2) % 2 else 1.0, ease='step')], rig(32, 0.0, ease='step'), bits(20, DOWN),
         cmd(32, column(dust('#4ab0ff', 1.0), 1.6, 5, 0.1))), 32),
      (M(rig(0, 1.0), say(0, 'Quest log updated. See you next level!'), cycle(0, 18, ['slash_0', 'slash_2', 'slash_4', 'slash_6', 'slash_8'], 3),
         bits(0, [(0, 2.0), (6, 1.5)]), rig(18, 1.0), cycle(18, 30, ['walk_0', 'walk_2', 'walk_4', 'walk_6'], 2),
         [b for i, t in enumerate(range(20, 31, 2)) for b in rig(t, 1.0, 0, 0, 0, 'step', 1.2 * (i + 1))], rig(31, 0.0, 0, 0, 0, 'step', 7.2), bits(20, UP)), 31))
# 8-Bit Cecil: a hex circle of purple pixels winds up, and he's there; bursts into pixels; hexes himself small, smaller - blip.
CEX = '#b070ff'
style('pxcecil',
      (M(rig(0, 0.0), pose(0, 'hex_0'), [b for i in range(8) for b in cmd(i * 2, ring(dust(CEX, 1.4), 0.1 + i * 0.25, 1.0, 8, a0=i * 0.4))],
         bits(0, [(0, 1.0), (4, 1.19), (8, 1.5), (12, 1.78)]), rig(16, 1.0, ease='step'), cmd(16, burst(dust(CEX, 1.6), 1.0, 12, 0.2)),
         cycle(16, 30, ['hex_2', 'hex_4', 'hex_6', 'hex_8'], 3), rig(32, 1.0), pose(32, 'idle_a')), 34),
      (M(rig(0, 1.0), pose(0, 'rest_0'), bits(0, [(0, 0.7), (3, 0.6)]), pose(8, 'rest_1'), rig(14, 1.0),
         rig(15, 0.0, ease='step'), cmd(15, burst(dust(CEX, 1.8), 1.0, 16, 0.3, 0.2), burst(dust('#2a0a4a', 1.4), 0.6, 12, 0.22, 0.3)), bits(15, DOWN)), 30),
      (M(rig(0, 1.0), say(0, 'Spell complete. Reloading... later!'), cycle(0, 18, ['attack_0', 'hex_2', 'hex_4', 'hex_6', 'hex_8'], 3),
         bits(0, [(0, 1.5), (3, 1.78), (6, 2.0)]), rig(18, 1.0), rig(21, 0.6, ease='step'), rig(24, 0.3, ease='step'), rig(27, 0.1, ease='step'), rig(30, 0.0, ease='step'),
         cmd(27, ring(dust(CEX, 1.0), 0.6, 0.3, 6)), bits(21, [(0, 1.0), (3, 1.5), (6, 2.0), (9, 0.5)])), 30))

# ---- The Doodle Mob: Kettle's crayon dragon. Scribbled into being, stroke by stroke, and a puff of crayon fire; scribbled out;
#      flaps off up the page in a crayon trail.
style('dragon',
      (M(rig(0, 0.0), cmd(0, snd('ui.cartography_table.take_result', 0.8, 1.2), zig(dust(CRAYON[3], 0.8), 0.1, 1.2, 0.8, 5, 1)),
         rig(4, 0.35, ease='step'), cmd(4, zig(dust(CRAYON[5], 0.8), 0.3, 1.8, 0.7, 5, 3)), rig(8, 0.7, ease='step'), cmd(8, snd('ui.cartography_table.take_result', 0.8, 1.4), zig(dust(CRAYON[1], 0.8), 0.2, 2.0, 0.9, 6, 5)),
         rig(12, 1.0, ease='step'), pose(12, 'happy'), face(12, 'happy'), pose(16, 'breathe_up'), pose(20, 'breathe'),
         cmd(20, snd('entity.ender_dragon.growl', 0.25, 1.9), burst(dust(CRAYON[1], 1.2), 1.4, 8, 0.12), puff('minecraft:flame', 1.4, 0.2, 5, 0.03)), pose(30, 'idle_a'), rig(32, 1.0)), 32),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.5, 1.8)), pose(6, 'tired'), rig(10, 1.0),
         cmd(10, snd('ui.cartography_table.take_result', 0.9, 0.8), zig(dust('#2a2a2a', 0.9), 0.1, 1.8, 0.8, 7, 2)), rig(14, 0.75, ease='step'),
         cmd(16, zig(dust('#2a2a2a', 0.9), 0.1, 1.6, 0.8, 7, 4)), rig(20, 0.5, ease='step'), cmd(22, snd('ui.cartography_table.take_result', 0.9, 0.7), zig(dust('#2a2a2a', 0.9), 0.1, 1.2, 0.7, 6, 6)),
         rig(26, 0.25, ease='step'), rig(32, 0.0, ease='step'), cmd(32, puff(dust('#6a6a6a', 0.7), 0.4, 0.3, 8))), 32),
      (M(rig(0, 1.0), pose(0, 'happy'), say(0, '(the Doodle Mob gives a crayon roar - rawr! - and flaps off up the page)'), cmd(0, snd('entity.ender_dragon.growl', 0.2, 2.0)),
         rig(8, 1.0), cycle(8, 34, ['flap_0', 'flap_1'], 3), rig(34, 0.5, 6.0, -25, 0, 'in', 3.0),
         [b for i, t in enumerate(range(10, 34, 4)) for b in cmd(t, snd('entity.ender_dragon.flap', 0.4, 1.6), ring(dust(CRAYON[i % 6], 0.9), 0.4 + i * 0.9, 0.4, 6))],
         rig(35, 0.0, 6.0, ease='step')), 35))

# ---- The Eraser: hops in, bouncy, crumbs flying; rubs itself out, shrinking to crumbs; boings off home, squeaking.
CRUMB = 'minecraft:item{item:{id:"minecraft:paper",components:{"minecraft:item_model":"bm:er_crumb_i"}}}'
style('eraser',
      (M(rig(0, 1.0, 0, 0, 0, dz=-4.0), hops(0, 4, 5, 0.6, -4.0, 0.0), cycle(0, 20, ['hop_up', 'hop'], 5),
         [b for t in (5, 10, 15, 20) for b in cmd(t, snd('entity.slime.jump_small', 0.6, 1.6), puff(CRUMB, 0.1, 0.2, 3, 0.05))],
         pose(20, 'slam'), cmd(20, snd('block.wool.place', 0.9, 0.8), burst(CRUMB, 0.1, 8, 0.12, 0.2)), pose(28, 'happy'), face(28, 'happy'), pose(36, 'idle_a'), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), pose(0, 'wince'), face(0, 'hurt'), cmd(0, snd('entity.slime.hurt_small', 0.8, 1.4)), cycle(6, 40, ['rub_0', 'rub_1'], 3), rig(6, 1.0),
         [b for t in range(8, 40, 4) for b in cmd(t, snd('block.wool.hit', 0.6, 1.6), puff(CRUMB, 0.4, 0.3, 4, 0.08))],
         rig(40, 0.1, -0.05, ease='io'), rig(44, 0.0, ease='in'), cmd(44, burst(CRUMB, 0.1, 10, 0.1, 0.15))), 44),
      (M(rig(0, 1.0), pose(0, 'happy'), say(0, '(the Eraser squeaks goodbye - squee! - and boings off home)'), cmd(0, snd('entity.slime.jump_small', 0.7, 1.8)),
         rig(8, 1.0, 0, 0, 180, 'io'), hops(8, 5, 5, 0.9, 0.0, 6.0, spin=180), cycle(8, 33, ['hop_up', 'hop'], 5),
         [b for t in (13, 18, 23, 28, 33) for b in cmd(t, snd('entity.slime.jump_small', 0.5, 1.8))], rig(34, 0.0, 0, 0, 180, 'step', 6.0)), 34))

# ---- The Cursor: a living mouse pointer. Clicked into being; freezes, hourglass, blue-screen; drags itself off the screen.
CU = '#cfe8ff'
style('cursor',
      (M(rig(0, 0.0), cmd(0, snd('ui.button.click', 0.9, 1.6)), rig(3, 0.0), rig(4, 0.5, ease='step'), cmd(4, ring(dust(CU, 0.8), 0.6, 0.5, 8)),
         rig(6, 0.5), rig(7, 1.0, ease='step'), cmd(7, snd('ui.button.click', 0.9, 2.0), ring(dust('#ffffff', 1.0), 0.8, 0.8, 12)),
         pose(8, 'click'), rig(12, 1.0), pose(12, 'select'), face(12, 'happy'), pose(20, 'wave_a'), rig(28, 1.0), pose(28, 'idle_a')), 30),
      (M(rig(0, 1.0), pose(0, 'wait_0'), face(0, 'hurt'), cmd(0, snd('block.note_block.bass', 0.8, 0.5)),
         pose(6, 'wait_1'), pose(12, 'wait_0'), pose(18, 'wait_1'), cmd(18, snd('block.note_block.bass', 0.8, 0.5)),
         rig(24, 1.0), rig(25, 1.0, 0, 0, 90, ease='step'), cmd(25, puff(dust('#1a3aff', 1.4), 1.0, 0.4, 20)),
         rig(26, 1.0, ease='step'), rig(28, 0.6, ease='step'), rig(30, 0.3, ease='step'), rig(32, 0.0, ease='step'),
         cmd(32, snd('block.beacon.deactivate', 0.8, 1.6), ring(dust('#1a3aff', 1.0), 0.6, 0.6, 12))), 32),
      (M(rig(0, 1.0), pose(0, 'wave_b'), face(0, 'happy'), say(0, 'Logging off. Double-click me anytime!'),
         pose(10, 'drag_0'), cmd(10, snd('ui.button.click', 0.7, 1.4)), pose(14, 'drag_1'),
         rig(14, 1.0), rig(26, 1.0, 3.5, ease='in'), cmd(18, column(dust(CU, 0.7), 2.5, 8)),
         rig(27, 0.0, 3.5, ease='step'), cmd(27, snd('ui.button.click', 0.8, 2.0))), 27))

# ---- The Ink Blot: a drop of ink falls and SPLATS, and pulls itself together; spreads out into a flat puddle; flicks itself up
#      into the air and rains back down as drips.
INK = dust('#14142a', 1.3)
style('inkblot',
      (M(rig(0, 0.2, 3.5), rig(8, 0.2, 0.0, ease='in'), cmd(8, snd('entity.slime.squish', 0.9, 0.8), burst('minecraft:squid_ink', 0.2, 14, 0.15, 0.1), ring(INK, 0.05, 1.0, 14)),
         rig(9, 1.2, -0.2, ease='step'), pose(9, 'splash'), rig(16, 1.0, 0, ease='back'), pose(16, 'wonder'), face(16, 'happy'), cmd(16, snd('block.honey_block.slide', 0.6, 1.4)),
         pose(26, 'wonder_b'), pose(34, 'idle_a'), rig(36, 1.0)), 36),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.slime.hurt', 0.8, 1.0)), pose(6, 'tired'), rig(10, 1.0),
         rig(34, 0.0, -0.1, ease='io'), spread(10, 34, INK, 0.3, 1.6), cmd(14, snd('block.honey_block.slide', 0.8, 0.7)),
         cmd(26, snd('entity.slime.squish', 0.7, 0.6)), cmd(36, puff('minecraft:squid_ink', 0.1, 0.6, 10, 0.0))), 38),
      (M(rig(0, 1.0), pose(0, 'wave_b'), face(0, 'happy'), say(0, '(the Ink Blot waves a wobbly pod - then flicks itself up and away)'), cmd(0, snd('entity.slime.squish_small', 0.6, 1.3)),
         pose(10, 'spike_up'), rig(12, 1.0, -0.1, ease='io'), pose(14, 'spike'), rig(22, 0.3, 4.0, 0, 0, 'out'), cmd(14, snd('entity.slime.jump', 0.8, 1.2), puff('minecraft:squid_ink', 0.4, 0.3, 8, 0.05)),
         rig(23, 0.0, 4.0, ease='step'), cmd(24, rain(INK, 4.0, 0.4, 10)), cmd(30, rain('minecraft:squid_ink', 3.0, 0.5, 6))), 32))

# ---- The Speech Bubble: POPS up like a comic panel, "!"; deflates with a long sigh and nods off; shouts its goodbye and pops.
SB = '#ffd060'
style('speech',
      (M(rig(0, 0.0, 0.4), pose(0, 'alarm'), rig(6, 1.2, 0.2, ease='back'), rig(9, 1.0, 0.0, ease='io'), cmd(6, snd('entity.item.pickup', 0.9, 1.6), burst('minecraft:crit', 1.2, 10, 0.12)),
         say(8, '!!! HI!! HELLO!!!'), pose(14, 'happy'), face(14, 'happy'), cmd(14, snd('entity.villager.yes', 0.5, 1.8)), pose(26, 'idle_a'), rig(28, 1.0)), 28),
      (M(rig(0, 1.0), pose(0, 'awkward'), face(0, 'hurt'), cmd(0, snd('entity.villager.hurt', 0.6, 1.6)), pose(8, 'think'), say(8, '...'),
         rig(10, 1.0), rig(36, 0.35, -0.1, 25, ease='io'), [b for t in range(12, 36, 4) for b in cmd(t, puff('minecraft:cloud', 1.0, 0.1, 2, 0.04))],
         cmd(12, snd('block.fire.extinguish', 0.6, 1.8)), pose(30, 'sleep'), rig(46, 0.0, -0.1, 25, ease='in'), cmd(44, puff('minecraft:note', 0.6, 0.2, 2, 0))), 46),
      (M(rig(0, 1.0), pose(0, 'shout_up'), say(0, 'OKAY BYE!!! ...talk soon? TALK SOON!!'), cmd(0, snd('entity.villager.celebrate', 0.6, 1.6)), pose(6, 'shout'), pose(14, 'shout_b'),
         rig(16, 1.0), rig(22, 1.3, 0.1, ease='out'), rig(23, 0.0, 0.1, ease='step'),
         cmd(23, snd('entity.item.pickup', 1.0, 2.0), snd('entity.firework_rocket.blast', 0.4, 2.0), burst('minecraft:poof', 1.2, 12, 0.1), burst(dust(SB, 1.0), 1.2, 10, 0.18))), 26))

# ---- The Lightbringer: a herald of the Divine One. Glides down a beam of light, wings spread; kneels in prayer, feathers falling,
#      and fades to a glow; blesses you and ascends on a pillar of light.
LB, LB2 = '#ffe08a', '#fffaf0'
FEATHER = 'minecraft:white_ash'
style('lightbringer',
      (M(rig(0, 1.0, 5.0), pose(0, 'wings_spread_up'), cmd(0, snd('block.beacon.activate', 0.7, 1.4), column('minecraft:end_rod', 7.0, 12, 0.15)),
         rig(26, 1.0, 0.0, ease='out'), pose(12, 'wings_spread'), cmd(10, rain(FEATHER, 5.0, 0.8, 16)), cmd(20, column(dust(LB, 1.4), 4.0, 8, 0.25)),
         cmd(26, snd('block.amethyst_block.resonate', 0.8, 1.2), ring(dust(LB2, 1.4), 0.05, 1.3, 20)), pose(28, 'bless_a'), face(28, 'happy'), pose(40, 'idle_a'), rig(42, 1.0)), 42),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.allay.hurt', 0.7, 0.8)), pose(8, 'pray'), rig(14, 1.0, -0.3, ease='io'),
         cmd(14, rain(FEATHER, 2.6, 0.7, 14)), cmd(22, puff(fade(LB, LB2, 1.2), 1.0, 0.5, 14)), rig(30, 1.0, -0.3), cmd(28, snd('block.beacon.deactivate', 0.8, 1.2)),
         rig(50, 0.0, -0.3, ease='io'), cmd(34, rise('minecraft:end_rod', 0.6, 10, 0.04)), cmd(44, rise(dust(LB2, 1.0), 1.0, 10, 0.05))), 50),
      (M(rig(0, 1.0), pose(0, 'bless'), face(0, 'happy'), say(0, 'Walk in the light. I will be watching over you.'), cmd(0, snd('block.amethyst_block.chime', 0.8, 1.4)),
         pose(12, 'wings_spread_up'), pose(16, 'wings_spread'), rig(18, 1.0), rig(36, 0.6, 9.0, 0, 0, 'in'),
         cmd(18, snd('block.beacon.power_select', 0.8, 1.6), column('minecraft:end_rod', 9.0, 14, 0.2)), cmd(24, rain(FEATHER, 4.0, 0.6, 18)), rig(37, 0.0, 9.0, ease='step')), 37))

# ---- The Pale Dryad: rises out of the ground like a plant, and blooms; wilts, droops, and roots back down into the earth; a spore
#      burst, and she comes apart into a swirl of pale leaves.
PALE = 'minecraft:pale_oak_leaves'
style('dryad',
      (M(rig(0, 1.0, -2.2), pose(0, 'root_hold'), cmd(0, snd('block.moss.place', 1.0, 0.7), burst(blk('pale_moss_block'), 0.1, 16, 0.12, 0.2)),
         rig(30, 1.0, 0.0, ease='io'), [b for t in range(2, 30, 6) for b in cmd(t, puff(blk('pale_moss_block'), 0.1, 0.5, 6, 0), snd('block.grass.place', 0.5, 0.8))],
         pose(30, 'bloom_up'), pose(36, 'bloom'), face(36, 'happy'), cmd(36, snd('block.spore_blossom.place', 0.9, 1.2), rain('minecraft:falling_spore_blossom', 2.6, 0.8, 16)),
         pose(46, 'idle_a'), rig(48, 1.0)), 48),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('block.big_dripleaf.tilt_down', 0.8, 0.8)), pose(8, 'tired'),
         rig(24, 1.0, -0.1, 45, ease='io'), cmd(12, rain(PALE, 2.2, 0.6, 10)), cmd(20, rain(PALE, 2.0, 0.6, 10)), pose(26, 'root'),
         rig(52, 1.0, -2.4, 45, ease='in'), [b for t in range(28, 52, 6) for b in cmd(t, puff(blk('rooted_dirt'), 0.1, 0.4, 6, 0), snd('block.rooted_dirt.break', 0.6, 0.7))]), 52),
      (M(rig(0, 1.0), pose(0, 'spore_up'), say(0, 'Every seed comes home in the end. So do I. Mind the sprouts.'), cmd(0, snd('block.spore_blossom.break', 0.8, 1.0)),
         pose(8, 'spore'), cmd(8, burst('minecraft:spore_blossom_air', 1.0, 14, 0.1, 0.1)), rig(14, 1.0), rig(34, 0.0, 0.6, 0, 360, 'in'),
         spiral(14, 34, PALE, 0.2, 2.6, 0.5, 2.0, 3, 1.3), cmd(24, snd('block.azalea_leaves.fall', 0.8, 1.2)), cmd(34, rain('minecraft:falling_spore_blossom', 2.8, 0.8, 12))), 36))

# ---- The Bound Sovereign: what's left of the Dread Sovereign, chained to whoever broke it - and somewhere in it, Aurel listens.
#      Dragged up out of a crimson rift, chains rattling, a glint of gold in it; falls to its knees, the gold slips free, and it
#      crumbles to ash; its chains draw it back down into the dark.
SV = '#d0182e'
style('sovereign',
      (M(rig(0, 1.0, -2.6), pose(0, 'tired'), cmd(0, snd('block.chain.place', 1.0, 0.6), ring(dust(SV, 1.6), 0.05, 1.2, 16)), spread(0, 14, dust('#4a0010', 1.6), 0.6, 1.6),
         [b for t in (4, 10, 16) for b in cmd(t, snd('block.chain.break', 0.8, 0.7), rise(dust(SV, 1.2), 0.2, 6, 0.06))],
         rig(22, 1.0, 0.0, ease='io'), cmd(22, snd('entity.wither.ambient', 0.3, 0.7), puff('minecraft:soul_fire_flame', 1.6, 0.3, 8, 0.01)),
         pose(26, 'slash_up'), cmd(30, 'particle minecraft:end_rod ~ ~2.6 ~ 0 0 0 0 1'), pose(34, 'idle_a'), rig(36, 1.0)), 36),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.wither.hurt', 0.5, 0.8), snd('block.chain.fall', 1.0, 0.8)), pose(8, 'tired'), rig(14, 1.0, -0.5, 12, ease='in'),
         cmd(14, burst(dust(SV, 1.4), 0.4, 14, 0.12)), rig(26, 1.0, -0.5, 12), cmd(24, rise('minecraft:end_rod', 2.0, 3, 0.08, 0.1), snd('block.amethyst_block.chime', 0.6, 1.6)),
         rig(44, 0.0, -0.8, 12, ease='in'), cmd(28, puff('minecraft:ash', 1.2, 0.5, 30, 0.01)), cmd(36, puff('minecraft:soul', 0.6, 0.4, 8, 0.02), snd('block.sand.fall', 0.8, 0.5))), 44),
      (M(rig(0, 1.0), pose(0, 'tired'), say(0, '(it bows its head - and its chains draw it down, into the dark below)'), cmd(0, snd('block.chain.step', 0.8, 0.6)),
         rig(10, 1.0), spread(10, 22, dust(SV, 1.4), 0.4, 1.4), rig(36, 1.0, -3.0, 0, 0, 'in'),
         [b for t in (12, 20, 28) for b in cmd(t, snd('block.chain.break', 0.8, 0.6))], cmd(36, puff('minecraft:soul_fire_flame', 0.2, 0.4, 10, 0.02))), 36))

# ---- Vexis, the Unlinked: one Vorn, alone in its own head, curious about everything. A teleport shimmer in hive-green; its gravity
#      fails it, it floats up, and bursts into star dust; a beam takes it home.
VX = '#7aff6a'
style('vexis',
      (M(rig(0, 0.0), pose(0, 'well'), cmd(0, snd('block.respawn_anchor.charge', 0.6, 1.6), column(dust(VX, 1.2), 2.6, 8, 0.3)),
         [b for t in range(0, 14, 2) for b in rig(t + 1, 0.2 + t * 0.06 + (0.15 if t % 4 else 0), ease='step')],
         cmd(6, puff('minecraft:electric_spark', 1.2, 0.5, 14, 0.1)), rig(14, 1.0, ease='back'),
         cmd(14, snd('block.beacon.power_select', 0.7, 1.8), ring(dust(VX, 1.2), 0.05, 1.2, 16)), pose(18, 'happy'), face(18, 'happy'), pose(30, 'idle_a'), rig(32, 1.0)), 32),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.shulker.hurt', 0.7, 1.4)), pose(8, 'tired'),
         rig(30, 1.0, 1.2, -30, 25, 'io'), cmd(10, puff('minecraft:electric_spark', 1.0, 0.4, 10, 0.05)), cmd(20, snd('block.beacon.deactivate', 0.7, 1.4)),
         rig(32, 0.0, 1.3, -30, 25, 'step'), cmd(32, burst('minecraft:end_rod', 2.2, 16, 0.12, 0.15), burst(dust(VX, 1.0), 2.2, 12, 0.2, 0.2), snd('entity.firework_rocket.twinkle', 0.8, 0.8))), 36),
      (M(rig(0, 1.0), pose(0, 'happy'), say(0, '"Curious. All of it. I will return." (it tilts its head - and a beam takes it up)'), cmd(0, snd('entity.shulker.ambient', 0.6, 1.6)),
         rig(12, 1.0), cmd(12, column(dust(VX, 1.0), 8.0, 14, 0.4), snd('block.beacon.activate', 0.7, 1.8)), rig(28, 0.5, 7.0, 0, 180, 'in'),
         cmd(20, puff('minecraft:electric_spark', 2.0, 0.4, 10, 0.1)), rig(29, 0.0, 7.0, ease='step')), 29))

# ---- The Mireling: a young Dread Mire, creepy but endearing. Gets up out of a bubbling dread puddle; melts into goop, its puddle
#      spreading; dives head-first back into its puddle - gloop - and the puddle closes over.
MR = '#e0384a'
GOO = dust('#5a0a18', 1.4)
style('mireling',
      (M(rig(0, 1.0, -1.3), pose(0, 'getup'), cmd(0, snd('block.mud.place', 1.0, 0.6), ring(GOO, 0.05, 1.0, 14)), spread(0, 16, GOO, 0.5, 1.2),
         [b for t in (2, 8, 14) for b in cmd(t, rise(dust(MR, 1.0), 0.1, 4, 0.04), snd('entity.slime.squish', 0.5, 0.5))],
         rig(18, 1.0, 0.0, ease='out'), pose(20, 'happy_b'), face(20, 'happy'), cmd(20, snd('entity.slime.squish_small', 0.7, 1.2)), pose(32, 'idle_a'), rig(34, 1.0)), 34),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.slime.hurt', 0.8, 0.6)), pose(6, 'tired'), rig(10, 1.0),
         rig(36, 0.2, -0.25, ease='io'), spread(10, 36, GOO, 0.4, 1.8), cmd(14, puff('minecraft:item_slime', 0.4, 0.3, 6)),
         cmd(24, snd('block.mud.break', 0.8, 0.6), puff(dust(MR, 1.0), 0.3, 0.4, 10)), rig(42, 0.0, -0.25, ease='in'), cmd(42, puff('minecraft:smoke', 0.1, 0.6, 8, 0.0))), 42),
      (M(rig(0, 1.0), pose(0, 'happy_b'), say(0, '(it gurgles at you, happily - and slips back into its puddle)'), cmd(0, snd('entity.slime.squish_small', 0.6, 1.0)),
         cmd(6, ring(GOO, 0.05, 1.0, 14)), pose(10, 'lash_up'), rig(12, 1.0, 0.3, -10, ease='out'), rig(22, 0.6, -2.0, 70, 0, 'in'),
         cmd(20, snd('block.mud.place', 1.0, 0.7), burst(GOO, 0.1, 12, 0.15, 0.2)), rig(23, 0.0, -2.0, 70, ease='step'), spread(22, 30, GOO, 0.6, 0.2)), 30))

# ---- The Keeper of Bonds: a spirit woven from the threads of every bond you've made. Woven up out of coloured threads, and bows;
#      its threads unravel and fall away; a bow, a knot tied in the air, and it unravels upward into light.
KE = '#ffd6f0'
THREADS = ('#ffd6f0', '#a8e0ff', '#ffe8a8', '#c8a8ff', '#a8ffd0')
style('keeper',
      (M(rig(0, 0.3), pose(0, 'weave_hold'), cmd(0, snd('block.note_block.harp', 0.6, 1.0)),
         [b for i, c in enumerate(THREADS) for b in spiral(i * 2, i * 2 + 18, dust(c, 0.6), 0.0, 2.6, 0.9, 3.0, 1)],
         [b for i, p in enumerate((1.0, 1.26, 1.5, 2.0)) for b in cmd(6 + i * 4, snd('block.note_block.harp', 0.6, p))],
         rig(26, 1.0, 0, ease='io'), pose(26, 'rise'), pose(34, 'bow'), face(34, 'happy'), cmd(34, burst(dust(KE, 1.0), 1.4, 12, 0.06)), pose(44, 'idle_a'), rig(46, 1.0)), 46),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('block.wool.break', 0.8, 1.2)), pose(8, 'tired'), rig(12, 1.0, 0, 8),
         [b for i, c in enumerate(THREADS) for b in spiral(14 + i * 2, 40, dust(c, 0.6), 2.4, 0.1, 0.6, -2.0, 1, 1.6)],
         cmd(20, snd('block.note_block.harp', 0.5, 0.8)), cmd(30, snd('block.note_block.harp', 0.5, 0.6)), rig(46, 0.0, -0.2, 8, ease='io')), 46),
      (M(rig(0, 1.0), pose(0, 'bow'), face(0, 'happy'), say(0, 'Every thread holds. Even this one. (it ties a little knot in the air)'), cmd(0, snd('block.note_block.chime', 0.6, 1.2)),
         pose(14, 'weave_up'), pose(18, 'weave'), cmd(18, ring(dust(KE, 1.2), 1.4, 0.3, 8), snd('block.note_block.harp', 0.6, 1.5)), rig(22, 1.0),
         rig(42, 0.0, 2.4, 0, 0, 'in'), [b for i, c in enumerate(THREADS) for b in spiral(22 + i, 42, dust(c, 0.6), 0.2, 4.0, 0.7, 2.0, 1, 0.2)],
         cmd(42, snd('block.note_block.chime', 0.7, 2.0), puff('minecraft:end_rod', 3.6, 0.2, 6, 0.02))), 42))

# ---- The Rat King: he keeps count of every bond. A whistle, coins raining on him, a decree; topples back onto a heap of coins that
#      scatters; a mock bow, a flipped coin, and he sinks back down to his Counting House - as above, so below.
style('ratking',
      (M(rig(0, 1.0, -0.6), pose(0, 'whistle_a'), cmd(0, snd('entity.player.levelup', 0.4, 0.6)), pose(4, 'whistle'), cmd(4, snd('block.note_block.flute', 0.8, 1.6)),
         rig(12, 1.0, 0.0, ease='out'), cmd(6, rain(GOLD, 3.0, 0.8, 16)), cmd(12, rain(GOLD, 3.0, 0.8, 16), snd('block.chain.place', 0.6, 2.0)),
         pose(14, 'decree_up'), pose(18, 'decree'), face(18, 'happy'), say(18, 'Make way! The King has come to count you.'), cmd(18, snd('entity.villager.celebrate', 0.6, 0.6), burst('minecraft:wax_on', 2.0, 10, 0.1)),
         pose(34, 'idle_a'), rig(36, 1.0)), 36),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.7, 0.7)), pose(8, 'tired'), rig(14, 1.0, 0, -8, ease='io'),
         rig(28, 1.0, -0.25, -84, 0, 'in'), cmd(28, snd('block.chain.fall', 1.0, 1.4), burst(GOLD, 0.3, 16, 0.2, 0.25), snd('entity.item.pickup', 0.8, 0.6)),
         rig(40, 1.0, -0.25, -84), rig(50, 0.0, -0.25, -84, ease='in'), cmd(48, burst('minecraft:wax_on', 0.3, 8, 0.06), puff('minecraft:poof', 0.3, 0.4, 8, 0.02))), 50),
      (M(rig(0, 1.0), pose(0, 'bow'), say(0, 'Your debts are noted. ...Kidding. Mostly.'), cmd(0, snd('entity.villager.ambient', 0.6, 0.6)),
         pose(12, 'cut_a'), cmd(14, rise(GOLD, 1.6, 1, 0.35, 0.0), snd('block.chain.place', 0.6, 2.0)), pose(18, 'cut'), rig(20, 1.0),
         rig(36, 1.0, -3.0, 0, 0, 'in'), spiral(20, 36, 'minecraft:wax_on', 1.8, 0.0, 0.6, 2.0, 2), cmd(36, snd('block.chain.step', 0.8, 0.7), rain(GOLD, 0.4, 0.6, 8))), 36))

# ---- The Glitch: the leftover pixels of three sprites too many. Tears into view, jittering; segfaults - stutter, freeze, crash; rewinds
#      itself out of existence, blip by blip.
GL = '#ff3cc8'
JIT = [(1, 0.6, 15), (2, 1.2, -20), (3, 0.3, 30), (4, 0.9, -10), (6, 0.0, 0), (7, 1.1, 25), (8, 0.7, -15), (10, 1.0, 0)]
style('glitch',
      (M(rig(0, 0.0), [b for t, k, s in JIT for b in rig(t, k, 0, 0, s, 'step')], cycle(0, 10, ['jit_1', 'jit_2'], 1),
         [b for t in (0, 3, 7) for b in cmd(t, snd('block.note_block.bit', 0.6, 0.5 + t * 0.2), puff(dust(GL, 1.2), 1.0, 0.5, 10, 0), puff('minecraft:electric_spark', 1.0, 0.4, 6, 0.1))],
         pose(12, 'snap_l'), pose(16, 'snap_r'), face(16, 'happy'), cmd(16, snd('ui.button.click', 0.7, 0.6)), pose(26, 'idle_a'), rig(28, 1.0)), 28),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('block.note_block.bit', 0.8, 0.5)), pose(6, 'segfault'),
         cycle(10, 28, ['stutter_0', 'stutter_1'], 1), [b for t in range(10, 28, 3) for b in cmd(t, snd('block.note_block.bit', 0.5, 0.5 + (t % 5) * 0.3))],
         rig(28, 1.0), cmd(28, snd('block.note_block.bass', 0.9, 0.5)), rig(36, 1.0), rig(37, 0.0, ease='step'),
         cmd(37, burst(dust(GL, 1.6), 1.0, 14, 0.25), burst(dust('#000000', 1.2), 1.0, 10, 0.2, 0.2), snd('block.note_block.bit', 0.9, 0.5))), 40),
      (M(rig(0, 1.0), pose(0, 'rew'), say(0, '> process exited with code 0 (it rewinds itself, blip by blip, out of the world)'), cmd(0, snd('block.note_block.bit', 0.6, 2.0)),
         rig(11, 1.0), [b for t, k, s in JIT[:-1] for b in rig(12 + (10 - t), k, 0, 0, -s, 'step')], rig(23, 0.0, ease='step'),
         [b for t in (12, 15, 18, 21) for b in cmd(t, snd('block.note_block.bit', 0.6, 2.0 - (t - 12) * 0.15))], cmd(23, ring(dust(GL, 1.0), 1.0, 0.4, 8))), 24))

# ---- The Cake: Queen Pearl always wanted someone to finish the cake. Pops up off the plate in confetti and sprinkles; its candle
#      blows out and it slumps, frosting and all; a boop, and it whirls off in a sprinkle tornado.
CK = '#ff9ccb'
SPRINKLES = ('#ff4a8a', '#4ad8ff', '#ffe84a', '#8aff6a', '#ffffff')
style('cake',
      (M(rig(0, 0.0), pose(0, 'hop'), rig(6, 1.15, 0.1, ease='back'), rig(10, 1.0, 0, ease='io'),
         cmd(6, snd('entity.firework_rocket.blast', 0.5, 1.8), snd('block.note_block.chime', 0.7, 1.4), [l for c in SPRINKLES for l in burst(dust(c, 0.9), 1.0, 4, 0.18, 0.25)]),
         pose(12, 'sprinkle'), face(12, 'happy'), cmd(12, rain(dust(SPRINKLES[0], 0.7), 2.2, 0.6, 6), rain(dust(SPRINKLES[1], 0.7), 2.2, 0.6, 6), rain(dust(SPRINKLES[2], 0.7), 2.2, 0.6, 6)),
         pose(22, 'boop'), cmd(22, snd('entity.item.pickup', 0.6, 1.8)), pose(30, 'idle_a'), rig(32, 1.0)), 32),
      (M(rig(0, 1.0), pose(0, 'hurt'), face(0, 'hurt'), cmd(0, snd('block.cake.add_candle', 0.8, 0.6)), pose(8, 'tired'),
         cmd(12, snd('block.candle.extinguish', 1.0, 1.0), rise('minecraft:smoke', 1.3, 6, 0.03, 0.05)), rig(14, 1.0),
         rig(28, 0.9, -0.3, 15, ease='in'), cmd(28, snd('block.honey_block.slide', 0.8, 1.2), burst(dust(CK, 1.2), 0.2, 14, 0.12)),
         rig(44, 0.0, -0.3, 15, ease='in'), cmd(40, puff(dust('#fff4f8', 1.0), 0.2, 0.4, 10))), 44),
      (M(rig(0, 1.0), pose(0, 'boop'), face(0, 'happy'), say(0, 'I\'ll save you a slice! The BIG one!'), cmd(0, snd('entity.item.pickup', 0.6, 1.8)),
         pose(10, 'hop'), rig(12, 1.0), rig(34, 0.0, 2.4, 0, 1080, 'in'),
         [b for i, c in enumerate(SPRINKLES) for b in spiral(12 + i, 34, dust(c, 0.8), 0.0, 3.0, 0.9 - i * 0.1, 3.0, 1, 0.2)],
         cmd(24, snd('block.note_block.chime', 0.6, 1.8)), cmd(34, snd('entity.firework_rocket.twinkle', 0.6, 1.6))), 34))

# ---- The Sapling: it grows. Sprouts from a seed, stage by stage; wilts, drops its leaves, and shrinks back to a seed; scatters its
#      seeds and burrows home, spinning down into the soil.
style('sapling',
      (M(rig(0, 0.08), cmd(0, snd('item.bone_meal.use', 0.9, 1.0), puff(blk('dirt'), 0.1, 0.2, 6, 0)), rig(6, 0.08),
         rig(10, 0.35, ease='out'), cmd(10, puff('minecraft:happy_villager', 0.3, 0.3, 6, 0), snd('block.grass.place', 0.7, 1.4)), rig(16, 0.35),
         rig(20, 0.7, ease='out'), cmd(20, puff('minecraft:happy_villager', 0.6, 0.4, 8, 0), snd('block.grass.place', 0.7, 1.2)), rig(26, 0.7),
         rig(30, 1.0, ease='back'), cmd(30, puff('minecraft:composter', 1.0, 0.5, 12, 0), snd('item.bone_meal.use', 0.9, 1.3)), pose(32, 'seeds'), pose(42, 'idle_a'), rig(44, 1.0)), 44),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('block.grass.break', 0.8, 0.8)), rig(8, 1.0), rig(26, 1.0, -0.05, 40, ease='io'),
         cmd(10, rain(blk('azalea_leaves'), 1.6, 0.5, 10)), cmd(18, rain(blk('azalea_leaves'), 1.4, 0.5, 10), snd('block.azalea_leaves.fall', 0.7, 0.8)),
         rig(44, 0.08, -0.05, 0, ease='io'), cmd(44, rise(itm('wheat_seeds'), 0.3, 1, 0.15, 0.0), snd('block.grass.place', 0.6, 0.6)), rig(50, 0.0, -0.1, ease='in')), 50),
      (M(rig(0, 1.0), pose(0, 'seeds'), say(0, '(the Sapling waves a twig - and burrows back into the soil, to grow some more)'), cmd(0, snd('block.grass.hit', 0.7, 1.4)),
         cmd(6, burst(itm('wheat_seeds'), 0.6, 10, 0.14, 0.25)), pose(14, 'idle_a'), rig(16, 1.0), rig(36, 1.0, -1.6, 0, 720, 'in'),
         [b for t in range(16, 36, 4) for b in cmd(t, puff(blk('dirt'), 0.1, 0.3, 6, 0.0), snd('block.rooted_dirt.break', 0.5, 1.0))], rig(37, 0.0, -1.6, ease='step')), 37))

# ---- The Spawner: a dungeon spawner's pilot light that only makes friends now. Its flame spins up inside the cage as the cage forms;
#      the light sputters out and the cold cage tips over; it spawns itself away in a whirl of flame.
style('spawner',
      (M(rig(0, 0.0, 0, 0, 360), pose(0, 'spawn'), cmd(0, snd('block.trial_spawner.spawn_mob', 0.8, 1.2)), spiral(0, 16, 'minecraft:flame', 0.2, 1.2, 0.5, 3.0, 2),
         rig(16, 1.0, 0, 0, 0, 'out'), cmd(16, snd('block.trial_spawner.detect_player', 0.7, 1.4), puff('minecraft:poof', 0.6, 0.4, 10, 0.03)),
         pose(20, 'command'), face(20, 'happy'), cmd(20, puff('minecraft:trial_spawner_detection', 0.8, 0.4, 10, 0.02)), pose(30, 'idle_a'), rig(32, 1.0)), 32),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('block.trial_spawner.hit', 0.9, 0.8)), pose(8, 'chew'), cmd(10, puff('minecraft:small_flame', 0.6, 0.15, 3, 0)),
         cmd(16, snd('block.fire.extinguish', 0.8, 1.0), rise('minecraft:smoke', 0.8, 8, 0.04, 0.15)), rig(20, 1.0), rig(30, 0.95, -0.1, 0, 0, 'io'),
         rig(40, 0.95, -0.1, 85, 0, 'in'), cmd(40, snd('block.chain.fall', 1.0, 0.7), burst(blk('spawner'), 0.3, 10, 0.12)),
         rig(52, 0.0, -0.1, 85, ease='in'), cmd(50, puff('minecraft:smoke', 0.3, 0.4, 10, 0.01))), 52),
      (M(rig(0, 1.0), pose(0, 'command'), say(0, '(its pilot light flickers a cheery goodbye - and it spawns itself away)'), cmd(0, snd('block.trial_spawner.ambient', 0.9, 1.4)),
         pose(10, 'spawn'), rig(12, 1.0), rig(30, 0.0, 0.8, 0, 900, 'in'), spiral(12, 30, 'minecraft:flame', 0.0, 2.0, 0.8, 3.0, 2, 0.2),
         cmd(30, snd('block.trial_spawner.spawn_mob', 0.8, 1.6), puff('minecraft:trial_spawner_detection', 1.0, 0.4, 16, 0.04), puff('minecraft:poof', 0.8, 0.3, 10, 0.03))), 30))

# ---- The Cairn: a little spirit that builds itself a body out of copies of the land. Its blocks fly in and CLACK together, and its
#      amber eyes open; its body falls apart block by block; it settles into a tidy waystone, its light goes out, and it's gone.
style('cairn',
      (M(rig(0, 1.0), pose(0, 'asm_0'), cmd(0, snd('block.stone.place', 0.8, 0.8), burst(blk('cobblestone'), 0.6, 12, 0.2, 0.2)), pose(2, 'asm_1'),
         [b for t in (4, 8, 12) for b in cmd(t, snd('block.stone.place', 0.7, 0.9 + t * 0.03), puff(blk('cobblestone'), 0.8, 0.4, 6, 0))], pose(10, 'asm_2'),
         pose(18, 'asm_3'), cmd(18, snd('block.anvil.place', 0.4, 1.6), burst('minecraft:poof', 0.6, 8, 0.05)), face(22, 'happy'),
         cmd(22, 'particle minecraft:end_rod ~ ~1.4 ~ 0.1 0.05 0.1 0 4'), pose(32, 'idle_a'), rig(34, 1.0)), 34),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('block.stone.hit', 0.9, 0.7)), pose(8, 'faint'), cmd(8, snd('block.stone.break', 0.9, 0.8), burst(blk('cobblestone'), 0.8, 10, 0.12)),
         rig(16, 1.0), cmd(16, snd('block.gravel.fall', 0.8, 0.8)), pose(20, 'asm_1'), cmd(22, puff(blk('gravel'), 0.4, 0.5, 14, 0)),
         rig(34, 0.6, -0.3, ease='in'), cmd(30, snd('block.stone.break', 0.8, 0.6)), rig(42, 0.0, -0.3, ease='in'), cmd(42, puff('minecraft:poof', 0.3, 0.5, 14, 0.02))), 42),
      (M(rig(0, 1.0), pose(0, 'sit_b'), say(0, '"Someone came this way." (it settles into a tidy little waystone, and its light goes out)'), cmd(0, snd('block.stone.place', 0.7, 0.7)),
         rig(12, 1.0), cmd(12, column('minecraft:end_rod', 3.0, 8, 0.05, 1.0)), cmd(20, snd('block.beacon.deactivate', 0.6, 1.6)), rig(22, 1.0),
         rig(34, 0.0, -0.2, ease='in'), [b for t in (24, 28, 32) for b in cmd(t, puff(blk('cobblestone'), 0.5, 0.4, 6, 0), snd('block.stone.break', 0.5, 1.0))]), 34))

# ---- The Hollow Statue Knight: a statue knight's armour with a soul serpent inside - Sir Aldous Vane. The statue cracks and a soul
#      lights his helm; the serpent hisses and slips away, and the armour falls to a heap; at ease, he turns back to stone.
style('knight',
      (M(rig(0, 1.0), pose(0, 'statue'), cmd(0, snd('block.stone.break', 0.9, 0.6), puff(blk('stone'), 1.0, 0.4, 16, 0)),
         cmd(8, snd('block.stone.break', 0.9, 0.7), burst(blk('stone'), 1.2, 10, 0.15)), cmd(14, puff('minecraft:soul_fire_flame', 1.8, 0.1, 6, 0.01), snd('block.respawn_anchor.charge', 0.5, 0.8)),
         pose(18, 'swing_0'), cmd(18, snd('item.armor.equip_iron', 0.9, 0.8)), pose(26, 'happy'), face(26, 'happy'), pose(36, 'idle_a'), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.iron_golem.hurt', 0.6, 1.2)), pose(8, 'hiss_up'), pose(12, 'hiss'), cmd(12, snd('entity.cat.hiss', 0.6, 0.5)),
         cmd(16, rise('minecraft:soul', 1.4, 8, 0.05), snd('particle.soul_escape', 1.0, 0.7)), pose(22, 'heap_up'), pose(28, 'heap'),
         cmd(28, snd('block.anvil.land', 0.4, 1.4), snd('item.armor.equip_iron', 0.8, 0.6), burst(blk('iron_block'), 0.3, 10, 0.12)),
         rig(30, 1.0), rig(46, 0.0, -0.1, ease='in'), cmd(44, puff('minecraft:soul', 0.4, 0.4, 6, 0.02))), 46),
      (M(rig(0, 1.0), pose(0, 'happy'), say(0, 'Sir Aldous: "At ease. I shall stand my watch elsewhere."'), cmd(0, snd('item.armor.equip_iron', 0.7, 1.0)),
         pose(12, 'statue'), rig(14, 1.0), cmd(16, puff(dust('#8a8a8a', 1.2), 1.0, 0.4, 16), snd('block.stone.place', 0.8, 0.6)),
         cmd(22, puff('minecraft:soul_fire_flame', 1.8, 0.05, 3, 0)), rig(24, 1.0), rig(38, 0.0, -0.1, ease='in'),
         [b for t in (26, 30, 34) for b in cmd(t, puff(blk('stone'), 1.0, 0.4, 8, 0), snd('block.stone.break', 0.5, 0.8))]), 38))

# ---- The Mimic: a chest with teeth, gum and two smug eyes. "Just a chest" - then the lid flips and it spits a coin; throws a tantrum,
#      plays dead and falls over, coins spilling; licks its lips and swallows itself whole. GULP.
style('mimic',
      (M(rig(0, 1.0), pose(0, 'disguise'), cmd(0, snd('block.chest.locked', 0.6, 1.0)), rig(10, 1.0), cmd(10, snd('block.chest.open', 0.9, 0.9)), pose(10, 'snap_up'),
         rig(13, 1.0, 0.3, ease='out'), pose(14, 'snap'), cmd(14, snd('entity.player.attack.strong', 0.4, 1.6)), rig(17, 1.0, 0, ease='in'),
         pose(20, 'spit'), cmd(21, rise(GOLD, 0.8, 1, 0.3, 0.0), snd('entity.item.pickup', 0.6, 1.4)), pose(28, 'happy'), face(28, 'happy'), pose(36, 'idle_a'), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('block.chest.close', 0.9, 0.6)), pose(6, 'tantrum'), wobble(6, 18, 3, 10),
         pose(20, 'disguise'), cmd(20, snd('block.chest.close', 1.0, 0.8)), rig(30, 1.0, 0, -90, 0, 'in'), cmd(30, snd('block.wood.fall', 1.0, 0.7), burst(GOLD, 0.3, 12, 0.18, 0.2)),
         rig(40, 1.0, 0, -90), rig(48, 0.0, 0, -90, ease='in'), cmd(46, puff('minecraft:poof', 0.3, 0.3, 8, 0.02))), 48),
      (M(rig(0, 1.0), pose(0, 'stash'), say(0, '(it licks its lips at you - then swallows itself. GULP.)'), cmd(0, snd('block.chest.open', 0.8, 1.1)),
         pose(12, 'gulp'), rig(14, 1.0), cmd(14, snd('entity.generic.eat', 1.0, 0.8)), pose(18, 'swallow'), rig(26, 0.0, 0.3, 0, 0, 'in'),
         cmd(22, snd('entity.generic.eat', 1.0, 0.6)), cmd(26, snd('entity.player.burp', 1.0, 0.8), puff(GOLD, 0.3, 0.2, 3, 0.05))), 28))

# ---- The Ferro: a sheeny black ferrofluid - friendly, cute, a bit terrifying. A puddle stands up into spikes and a grin; its spikes
#      collapse with a magnetic whine to a still puddle; it melts, and the puddle slides away into the dark.
METAL = dust('#14121e', 1.4)
style('ferro',
      (M(rig(0, 1.0), pose(0, 'melt'), cmd(0, snd('block.honey_block.slide', 0.8, 0.6), ring(METAL, 0.05, 0.8, 14)), spread(0, 8, METAL, 0.8, 0.4),
         pose(10, 'burst_up'), cmd(10, snd('block.chain.place', 0.7, 0.6), puff('minecraft:electric_spark', 0.6, 0.3, 8, 0.05)), pose(14, 'burst'), rig(14, 1.08, ease='back'),
         cmd(14, burst('minecraft:crit', 0.6, 12, 0.15), snd('entity.warden.sonic_charge', 0.2, 2.0)), rig(18, 1.0, ease='io'), pose(20, 'grin'), face(20, 'happy'), pose(32, 'idle_a'), rig(34, 1.0)), 34),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.slime.hurt', 0.8, 0.5)), pose(6, 'burst'), cmd(8, burst('minecraft:crit', 0.8, 10, 0.12)),
         cmd(12, snd('block.beacon.deactivate', 0.6, 0.6)), pose(16, 'melt'), rig(18, 1.0), rig(36, 0.5, -0.2, ease='io'), spread(18, 36, METAL, 0.4, 1.4),
         cmd(30, puff('minecraft:electric_spark', 0.2, 0.6, 6, 0.0)), rig(44, 0.0, -0.2, ease='in')), 44),
      (M(rig(0, 1.0), pose(0, 'grin'), say(0, '(it grins its too-wide grin - then sinks into a puddle, and the puddle slides off into the dark)'), cmd(0, snd('block.honey_block.slide', 0.6, 1.0)),
         pose(10, 'melt'), rig(12, 1.0), rig(20, 0.5, -0.25, ease='io'), cmd(20, ring(METAL, 0.05, 0.7, 12)),
         rig(36, 0.5, -0.25, 0, 0, 'in', 5.0), [b for t in range(22, 36, 3) for b in cmd(t, snd('block.honey_block.slide', 0.4, 0.8))], rig(37, 0.0, -0.25, 0, 0, 'step', 5.0)), 37))

# ---- The Atomic Rex: the nuclear dinosaur, three rows of glowing blue plates. Stomps in from afar, the ground shaking, and roars,
#      its plates blazing; crashes down on its side, plates guttering; rumbles, turns, and stomps off home.
RX = '#5ac8ff'
STOMP = [snd('entity.ravager.step', 1.0, 0.6), puff(blk('deepslate'), 0.1, 0.8, 12, 0)]
style('rex',
      (M(rig(0, 1.0, 0, 0, 0, dz=-6.0), cycle(0, 24, ['walk_0', 'walk_1', 'walk_2', 'walk_3'], 6), rig(24, 1.0, 0, 0, 0, 'lin', 0.0),
         [b for t in (3, 9, 15, 21) for b in cmd(t, *STOMP)], pose(26, 'roar'), cmd(26, snd('entity.ravager.roar', 1.0, 0.7), column('minecraft:soul_fire_flame', 3.0, 8, 0.25, 1.0)),
         cmd(30, burst(dust(RX, 1.4), 2.4, 12, 0.15)), face(26, 'happy'), pose(40, 'idle_a'), rig(42, 1.0)), 42),
      (M(rig(0, 1.0), pose(0, 'roar'), cmd(0, snd('entity.ravager.hurt', 1.0, 0.6)), rig(10, 1.0, 0, -6, ease='out'),
         rig(24, 1.0, -0.2, 82, 30, 'in'), cmd(24, snd('entity.ravager.stunned', 1.0, 0.5), burst(blk('deepslate'), 0.2, 20, 0.25, 0.2), puff('minecraft:dust_plume', 0.2, 1.4, 20, 0.02)),
         rig(36, 1.0, -0.2, 82, 30), cmd(30, puff('minecraft:soul_fire_flame', 1.0, 0.8, 10, 0.01)), cmd(38, puff(dust(RX, 1.0), 0.8, 0.8, 10)),
         rig(52, 0.0, -0.4, 82, 30, 'in'), cmd(50, puff('minecraft:large_smoke', 0.4, 0.8, 12, 0.01))), 52),
      (M(rig(0, 1.0), pose(0, 'happy'), say(0, '(the Rex rumbles at you, low and fond - and stomps off home)'), cmd(0, snd('entity.ravager.ambient', 0.8, 0.8)),
         rig(12, 1.0, 0, 0, 180, 'io'), cycle(12, 36, ['walk_0', 'walk_1', 'walk_2', 'walk_3'], 6), rig(36, 1.0, 0, 0, 180, 'lin', 6.0),
         [b for t in (15, 21, 27, 33) for b in cmd(t, *STOMP)], rig(37, 0.0, 0, 0, 180, 'step', 6.0)), 37))

# ---- Talus, the Mossback Titan: the old mountain that guards the jungle. Leaps in, lands in a quake and beats its chest; sinks to its
#      knees and turns to a mossy boulder, amethyst glinting; pounds the ground once and bounds off for the jungle.
style('talus',
      (M(rig(0, 1.0, 5.0, 10, 0, dz=-4.0), pose(0, 'leap_0'), cmd(0, snd('entity.ravager.roar', 0.6, 0.9)), rig(10, 1.0, 0, 0, 0, 'in', 0.0), pose(9, 'leap_1'),
         cmd(10, snd('entity.generic.explode', 0.5, 1.4), burst(blk('mossy_cobblestone'), 0.2, 20, 0.3, 0.3), puff('minecraft:dust_plume', 0.2, 1.6, 20, 0.02)),
         cycle(16, 30, ['beat_0', 'beat_1'], 3), [b for t in range(16, 30, 3) for b in cmd(t, snd('block.note_block.basedrum', 0.9, 0.7))],
         pose(30, 'roar'), cmd(30, burst(blk('amethyst_cluster'), 2.0, 8, 0.12)), face(30, 'happy'), pose(42, 'idle_a'), rig(44, 1.0)), 44),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.iron_golem.hurt', 0.8, 0.6)), rig(14, 1.0, -0.6, 20, ease='in'), cmd(14, snd('block.stone.fall', 1.0, 0.6), burst(blk('stone'), 0.2, 14, 0.15)),
         cmd(20, puff(blk('moss_block'), 1.0, 0.9, 20, 0), snd('block.moss.place', 0.9, 0.6)), cmd(28, puff(blk('amethyst_cluster'), 1.6, 0.4, 6, 0), snd('block.amethyst_block.chime', 0.7, 0.8)),
         rig(30, 1.0, -0.6, 20), rig(48, 0.0, -0.9, 20, ease='in'), cmd(40, puff(dust('#5a6a4a', 1.4), 0.8, 0.8, 16))), 48),
      (M(rig(0, 1.0), pose(0, 'pound_0'), say(0, '(Talus pounds the ground once - a goodbye - and bounds off for the jungle)'),
         pose(4, 'pound_1'), cmd(4, snd('entity.generic.explode', 0.4, 1.6), burst(blk('mossy_cobblestone'), 0.2, 14, 0.2, 0.2)), rig(6, 1.0), rig(14, 1.0, 0, 0, 180, 'io'), pose(16, 'leap_0'),
         rig(28, 0.7, 5.0, -10, 180, 'out', 6.0), cmd(16, snd('entity.ravager.step', 1.0, 0.7)), rig(29, 0.0, 5.0, ease='step')), 29))

# ---- Trivyrn, the Three-World Wyrm: Squall (storm), Cinder (fire) and Hush (the void). The three worlds converge on it and it roars
#      with three voices; its heads fall one by one - fire, then wind, then the void; Squall says they're leaving, and they fly.
style('trivyrn',
      (M(rig(0, 0.0), pose(0, 'storm_0'), cmd(0, burst('minecraft:electric_spark', 1.4, 8, 0.0)), rig(16, 1.0, ease='out'),
         spiral(0, 16, 'minecraft:flame', 0.2, 2.4, 1.6, 1.0, 1, 0.3), spiral(0, 16, 'minecraft:electric_spark', 0.2, 2.4, 1.6, 1.0, 1, 0.3), spiral(0, 16, 'minecraft:portal', 0.2, 2.4, 1.6, 1.0, 1, 0.3),
         cmd(4, snd('entity.breeze.wind_burst', 0.6, 1.0)), cmd(8, snd('entity.blaze.shoot', 0.6, 0.8)), cmd(12, snd('entity.enderman.ambient', 0.5, 0.5)),
         pose(16, 'roar'), cmd(16, snd('entity.ender_dragon.growl', 0.4, 1.2), burst('minecraft:small_gust', 1.6, 8, 0.1)), face(16, 'happy'), pose(30, 'idle_a'), rig(32, 1.0)), 32),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.ender_dragon.hurt', 0.5, 1.2)), cmd(8, snd('block.fire.extinguish', 0.8, 0.8), puff('minecraft:smoke', 2.2, 0.3, 10, 0.02)),
         cmd(16, snd('entity.breeze.death', 0.5, 0.8), puff('minecraft:small_gust', 2.2, 0.3, 4, 0)), cmd(24, snd('entity.enderman.death', 0.3, 0.6), puff('minecraft:reverse_portal', 2.2, 0.3, 14, 0.02)),
         rig(26, 1.0), rig(38, 1.0, -0.3, 80, -20, 'in'), cmd(38, snd('entity.ravager.step', 1.0, 0.6), burst(blk('stone'), 0.2, 14, 0.2)),
         rig(52, 0.0, -0.5, 80, -20, 'in'), cmd(48, puff('minecraft:portal', 0.8, 0.8, 16, 0.2))), 52),
      (M(rig(0, 1.0), pose(0, 'gust_0'), say(0, 'Squall: "We\'re leaving." - Cinder: "FINALLY." - Hush: "..."'), cmd(0, snd('entity.breeze.idle_ground', 0.7, 1.0)),
         pose(12, 'gust_1'), cmd(12, snd('entity.breeze.wind_burst', 1.0, 0.8), burst('minecraft:gust', 0.4, 6, 0.1)), rig(14, 1.0),
         rig(34, 0.6, 7.0, -20, 0, 'in', 3.0), cmd(18, snd('entity.ender_dragon.flap', 0.8, 1.0)), cmd(26, snd('entity.ender_dragon.flap', 0.8, 1.0), rain('minecraft:small_flame', 3.0, 0.6, 6)),
         rig(35, 0.0, 7.0, ease='step')), 35))

# ---- The Golden Doodle: a gilded, sparkly, goofy goose. Runs in flapping, trips over her own feet, goes right round and lands on her tail; flops over dramatically, feet in the
#      air, in a burst of golden feathers; HONK - and off she tears, all over the place.
GD = '#ffd040'
HONK = snd('entity.goat.screaming.ambient', 0.5, 1.8)
style('gdoodle',
      # (3.7k, the owner: "I'd rather she run in goofily and do a roll tripping over herself before landing on her tail end and getting back up. Then waddling out wildly in a goofy manner")
      (M(rig(0, 1.0, 0, 0, 0, dz=-7.0), cycle(0, 20, ['run_0', 'run_1'], 2), wobble(0, 20, 4, 13, 1.0, 0.0, -7.0, -2.4),
         cmd(2, HONK), cmd(12, HONK), cmd(6, puff(dust(GD, 1.0), 0.2, 0.3, 5)), cmd(14, puff(dust(GD, 1.0), 0.2, 0.3, 5)),
         # over her own feet, and right round
         pose(20, 'hurt'), cmd(20, snd('entity.chicken.hurt', 1.0, 0.6), snd('entity.goat.screaming.long_jump', 0.6, 1.8)),
         rig(21, 1.0, 0.1, 25, 0, 'in', -2.1), rig(24, 1.0, 0.6, 100, 0, 'lin', -1.5), rig(28, 1.0, 1.15, 190, 0, 'lin', -0.8), rig(32, 1.0, 0.55, 285, 0, 'lin', -0.3),
         cmd(26, burst('minecraft:wax_on', 0.8, 8, 0.08), puff(dust(GD, 1.2), 0.8, 0.5, 10)),
         # bump: on her tail
         pose(33, 'sit_a'), rig(35, 1.0, 0.0, 338, 0, 'in', 0.0), cmd(35, snd('entity.generic.small_fall', 1.0, 0.7), snd('entity.chicken.hurt', 0.8, 1.1), puff('minecraft:poof', 0.1, 0.35, 8, 0.02)),
         rig(37, 1.0, 0.18, 350, 0, 'out', 0.0), rig(39, 1.0, 0.0, 356, 0, 'in', 0.0), rig(40, 1.0, 0.0, 0, 0, 'step', 0.0),
         pose(41, 'sit_b'), face(41, 'hurt'), wobble(41, 53, 3, 7), cmd(42, ring('minecraft:crit', 1.5, 0.4, 6)), cmd(47, ring('minecraft:crit', 1.5, 0.4, 6, 0.5)),
         # nobody saw that
         rig(54, 1.0), pose(54, 'alert'), rig(57, 1.0, 0.45, 0, 0, 'out'), rig(60, 1.0, 0.0, 0, 0, 'in'), cmd(55, HONK), pose(61, 'proud'), face(61, 'happy'),
         cmd(61, puff(dust(GD, 1.0), 1.2, 0.5, 10), snd('entity.chicken.ambient', 0.6, 0.7)), pose(72, 'idle_a'), rig(74, 1.0)), 74),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.chicken.hurt', 0.9, 0.6)), pose(6, 'alert'), cmd(8, HONK),
         rig(18, 1.0, 0.4, -40, 0, 'out'), rig(26, 1.0, 0.0, -170, 0, 'in'), cmd(26, snd('entity.chicken.death', 0.8, 0.7), puff('minecraft:white_ash', 0.5, 0.5, 20, 0.02), burst(dust(GD, 1.0), 0.4, 12, 0.15, 0.2)),
         rig(40, 1.0, 0.0, -170), rig(50, 0.0, 0.0, -170, ease='in'), cmd(48, puff('minecraft:wax_on', 0.4, 0.4, 8, 0.02))), 50),
      (M(rig(0, 1.0), pose(0, 'alert'), pose(3, 'proud'), say(0, "(HONK! She's got somewhere to BE!)"), cmd(3, HONK),
         # round she goes, too far, and back
         rig(5, 1.0), pose(6, 'run_0'), rig(10, 1.0, 0.25, 0, 235, 'out'), rig(13, 1.0, 0.0, 0, 150, 'io'), rig(15, 1.0, 0.0, 0, 180, 'io'),
         cycle(15, 45, ['run_0', 'run_1'], 2), wobble(15, 30, 3, 15, 1.0, 0.0, 0.0, 3.0, base=180),
         cmd(18, HONK), cmd(24, puff(dust(GD, 1.0), 0.2, 0.3, 5)),
         rig(32, 1.0, 0.5, 14, 180, 'out', 3.5), rig(35, 1.0, 0.0, 0, 180, 'in', 4.1), cmd(32, HONK, snd('entity.chicken.hurt', 0.7, 1.2)),
         wobble(35, 47, 3, 11, 1.0, 0.0, 4.1, 7.2, base=180), cmd(42, HONK), cmd(46, puff(dust(GD, 1.2), 0.6, 0.4, 12), burst('minecraft:wax_on', 0.6, 8, 0.08)),
         rig(48, 1.0, 0, 0, 180, 'lin', 7.4), rig(49, 0.0, 0, 0, 180, 'step', 7.4)), 49))


# ---- (5.7) Allie Avenger: down out of the sky in a trail of hearts, three bounces, and up with a salute. She faints as she does everything else. She leaves fist first, straight up, and comes back for her boot.
AP, AY = dust('#ff6ab0', 1.4), dust('#ffe23a', 1.3)
style('allie',
      (M(rig(0, 1.0, 5.0, 14), pose(0, 'great'), face(0, 'surprised'), cmd(0, snd('entity.firework_rocket.launch', 0.8, 1.3)), [b for t in range(1, 14, 3) for b in cmd(t, puff(AP, 5.0 - t * 0.35, 0.3, 8, 0.02))], rig(14, 1.0, 0.0, 14, ease='in'), cmd(14, snd('entity.player.small_fall', 1.0, 1.2), burst(AY, 0.9, 16, 0.2), ring('minecraft:poof', 0.1, 1.0, 10)), rig(18, 1.0, 0.7, -10, ease='out'), pose(18, 'jump'), rig(22, 1.0, 0.0, ease='in'), cmd(22, snd('entity.slime.jump_small', 0.7, 1.5)), rig(25, 1.0, 0.3, 6, ease='out'), rig(28, 1.0, 0.0, ease='in'),
         pose(30, 'happy'), face(30, 'happy'), cmd(30, snd('block.note_block.bell', 0.8, 1.6), 'particle minecraft:heart ~ ~1.5 ~ 0.4 0.2 0.4 0 4'), pose(44, 'idle_a'), rig(46, 1.0)), 46),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.7, 1.4)), pose(8, 'great_up'), face(8, 'serious'), rig(18, 1.0, -0.3, -84, 0, 'in'), cmd(18, snd('entity.player.small_fall', 1.0, 0.9), burst(AY, 0.6, 12, 0.14)), rig(34, 1.0, -0.3, -84), [b for t in range(26, 44, 5) for b in cmd(t, puff(AP, 0.3, 0.6, 10, 0.02))], rig(46, 0.0, -0.2, -84, 0, 'in')), 46),
      (M(rig(0, 1.0), pose(0, 'happy'), face(0, 'happy'), say(0, 'I\'ll be on the rooftops! Probably stuck!'), pose(14, 'great_up'), rig(14, 1.0, -0.1), cmd(16, snd('entity.firework_rocket.launch', 0.9, 1.1), burst(AP, 0.6, 14, 0.2)), pose(17, 'great'), rig(18, 1.0, 0.2), rig(32, 1.0, 6.0, 0, 0, 'in'), [b for t in range(18, 32, 3) for b in cmd(t, puff(AP, (t - 18) * 0.42, 0.2, 8, 0.02))], rig(33, 0.0, 6.0, 0, 0, 'step')), 34))

# ---- (6.5) Vivienne: the lock turns, four clicks; coins come up in a ring and she rises in the middle of them, back to you, and looks round. She runs down like a clock. She goes up under her parasol, and it rains pennies.
VG, VP = dust('#ffc84a', 1.3), dust('#d8307a', 1.1)
style('vivi',
      (M(rig(0, 0.0, -2.2, 0, 180), [b for i, t in enumerate((0, 4, 8, 12)) for b in cmd(t, snd('block.iron_trapdoor.open', 0.6, 1.0 + i * 0.25), ring(VG, 0.1, 1.5 - i * 0.25, 10, i * 20))], cmd(16, snd('block.vault.open_shutter', 1.0, 1.0), burst('minecraft:wax_on', 0.3, 26, 0.3)), rig(16, 1.0, -2.2, 0, 180, 'step'), pose(16, 'idle_a'), rig(32, 1.0, 0.0, 0, 180, 'out'), [b for t in range(18, 32, 3) for b in cmd(t, puff(VG, 0.2, 0.8, 9, 0.02), snd('block.chain.place', 0.4, 1.2 + t * 0.02))], cmd(32, snd('block.note_block.bell', 0.9, 1.8)), rig(40, 1.0, 0.0, 0, 360, 'io'),
         pose(40, 'happy'), face(40, 'happy'), cmd(40, puff(VP, 1.2, 0.4, 10, 0.02), snd('entity.experience_orb.pickup', 0.6, 1.6)), pose(54, 'idle_a'), rig(56, 1.0, 0.0, 0, 360)), 56),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.7, 1.5)), [b for i, t in enumerate((6, 13, 22, 33)) for b in cmd(t, snd('block.note_block.hat', 0.9, 1.6 - i * 0.25), puff(VG, 1.0, 0.2, 5))], rig(10, 1.0, 0.0, 8, 0), rig(20, 1.0, 0.0, 5, 0), pose(22, 'tired'), face(22, 'sleepy'), rig(34, 1.0, -0.15, 0, 0, 'in'), cmd(36, snd('block.piston.contract', 0.5, 0.7), puff('minecraft:poof', 0.4, 0.5, 16, 0.03)), rig(46, 0.0, -0.3, 0, 0, 'in')), 46),
      (M(rig(0, 1.0), pose(0, 'idle_b'), face(0, 'happy'), say(0, 'I\'ve a meeting. It\'s with my money.'), pose(14, 'jump'), cmd(14, snd('item.elytra.flying', 0.25, 1.9), snd('block.bamboo.place', 0.8, 1.4)), rig(16, 1.0, 0.1), rig(40, 1.0, 5.5, 0, 220, 'in'), [b for t in range(16, 40, 3) for b in cmd(t, puff(VG, (t - 16) * 0.2, 0.4, 7, 0.02), snd('entity.experience_orb.pickup', 0.25, 1.3 + (t % 4) * 0.15))], rig(41, 0.0, 5.5, 0, 220, 'step')), 42))

# ---- (7.0) Fractured Light: one ray, straight down; it snaps, and the pieces find each other. It goes out a pane at a time. It shuts, like a book with a lamp in it.
FLL, FLV, FLP = dust('#c8e4ff', 1.4), dust('#a88af8', 1.3), dust('#ff9ac8', 1.3)
style('fract',
      (M(rig(0, 0.0, 6.0), [b for t in range(0, 12, 2) for b in cmd(t, puff('minecraft:end_rod', 5.0 - t * 0.4, 0.06, 10, 0.01))], cmd(0, snd('block.beacon.power_select', 0.8, 1.8)), rig(12, 0.2, 3.0, 0, 0, 'step'), pose(12, 'break'), cmd(12, snd('block.glass.break', 1.0, 0.9), snd('block.amethyst_cluster.break', 1.0, 1.1), burst('minecraft:end_rod', 1.4, 40, 0.25), burst(FLP, 1.4, 24, 0.2)), rig(26, 1.1, 0.6, 0, 160, 'out'), [b for t in range(16, 40, 4) for b in cmd(t, snd('block.amethyst_block.chime', 0.6, 0.8 + t * 0.03), ring(FLV, 0.6, 2.2 - t * 0.04, 12, t * 9))], pose(34, 'ray_up'), rig(40, 1.0, 0.0, 0, 360, 'io'), pose(42, 'happy'), face(42, 'happy'), cmd(42, snd('block.amethyst_block.resonate', 1.0, 1.3), puff(FLL, 1.2, 0.8, 24, 0)), pose(56, 'idle_a'), rig(58, 1.0, 0.0, 0, 360)), 58),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('block.glass.break', 1.0, 0.7)), rig(10, 1.0, 0.0, 8, 0), pose(12, 'break_up'), rig(18, 0.9, 0.4, 0, 30, 'io'), pose(20, 'break'), cmd(20, snd('block.amethyst_cluster.break', 1.0, 0.6), burst('minecraft:end_rod', 1.0, 24, 0.12)), rig(34, 0.5, 0.2, 0, 70, 'in'), rig(44, 0.0, 0.1, 0, 90, 'in'), [b for i, t in enumerate(range(26, 44, 3)) for b in cmd(t, snd('block.amethyst_block.chime', 0.5, 1.4 - i * 0.12), puff(FLV, 0.8, 0.5, 4, 0))]), 44),
      (M(rig(0, 1.0), pose(0, 'idle_b'), face(0, 'squint'), pose(10, 'sit_b'), cmd(10, snd('item.book.page_turn', 0.8, 0.8), snd('block.amethyst_block.chime', 0.8, 1.2)), rig(14, 1.0, 0.6), rig(26, 0.7, 1.2, 0, 90, 'io'), rig(36, 0.0, 1.6, 0, 180, 'in'), cmd(30, snd('block.beacon.deactivate', 0.5, 1.8)), cmd(36, puff('minecraft:end_rod', 1.8, 0.1, 8, 0.03))), 37))
# ---- Galax-Wee: a dot, and it's getting nearer; round and round, and WEE. It shrinks to a dark marble. It loops the loop, and it's a shooting star.
GWP, GWB, GWG = dust('#d070f0', 1.3), dust('#4a9cf8', 1.2), dust('#ffe08a', 1.3)
style('galax',
      (M(rig(0, 0.05, 6.0), pose(0, 'idle_b'), cmd(0, snd('block.note_block.chime', 0.8, 2.0)), rig(12, 0.3, 4.0, 0, 340, 'in'), rig(26, 0.8, 1.2, 0, 1100, 'lin'), [b for t in range(2, 28, 2) for b in cmd(t, ring(GWP if t % 4 else GWB, 5.6 - t * 0.18, 0.3 + t * 0.04, 8, t * 23), snd('block.note_block.bit', 0.25, 0.8 + t * 0.04))], pose(28, 'happy'), face(28, 'happy'), rig(34, 1.1, 0.2, 0, 1440, 'out'), cmd(30, snd('entity.allay.ambient_with_item', 1.0, 1.8), snd('entity.firework_rocket.twinkle', 0.7, 1.4), burst('minecraft:end_rod', 0.8, 34, 0.2), burst(GWG, 0.8, 16, 0.2)), rig(40, 1.0, 0.0, 0, 1440, 'io'), pose(48, 'idle_b'), pose(54, 'idle_a'), rig(56, 1.0, 0.0, 0, 1440)), 56),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.allay.hurt', 1.0, 1.5)), rig(10, 1.0, 0.0, 10, 200, 'out'), pose(12, 'hurt'), rig(28, 0.45, 0.4, 0, 900, 'in'), rig(38, 0.12, 0.5, 0, 1700, 'in'), cmd(30, snd('block.portal.trigger', 0.4, 1.9)), cmd(38, snd('entity.item.pickup', 0.9, 0.5), burst('minecraft:portal', 0.6, 24, 0.4), puff('minecraft:smoke', 0.5, 0.1, 6, 0.01)), rig(42, 0.0, 0.5, 0, 1800, 'step')), 42),
      (M(rig(0, 1.0), pose(0, 'idle_b'), face(0, 'happy'), say(0, 'Buh-bye!'), rig(12, 1.0, 0.6, 0, 200, 'io'), pose(14, 'star'), rig(22, 0.9, 2.4, -40, 520, 'in', 1.0), rig(36, 0.2, 7.0, -40, 900, 'in', 7.0), rig(37, 0.0, 7.0, -40, 900, 'step', 7.0), [b for t in range(16, 36, 2) for b in cmd(t, puff(GWG, 1.0 + (t - 16) * 0.3, 0.3, 6, 0.02))], cmd(18, snd('entity.firework_rocket.launch', 0.8, 1.7)), cmd(36, snd('block.note_block.chime', 0.6, 2.0))), 38))

# ---- (5.7) Steve: a block of grass pops out of the ground, breaks, and he's there. He falls over sideways, red, and goes in a puff, as anybody does. He goes down through the ground, straight down, though he says never to.
GR = 'minecraft:block{block_state:"minecraft:grass_block"}'
style('steve',
      (M(rig(0, 0.0), pose(0, 'idle_a'), [b for t in (0, 5, 10) for b in cmd(t, snd('block.grass.hit', 0.7, 0.8), puff(GR, 0.4, 0.3, 10, 0.0))], cmd(15, snd('block.grass.break', 1.0, 0.9), puff(GR, 0.6, 0.6, 40, 0.1)), rig(15, 0.0, -0.4), pose(15, 'jump'), rig(18, 1.0, 0.4, 0, 0, 'out'), pose(18, 'jump'), rig(22, 1.0, 0.0, ease='in'), pose(23, 'idle_a'), pose(28, 'crouch'), pose(33, 'idle_a'), pose(37, 'crouch'), pose(41, 'idle_a'), rig(44, 1.0)), 44),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.player.hurt', 1.0, 1.0)), rig(12, 1.0, -0.2, 0, 0, 'in'), rig(20, 1.0, -0.4, -88, 0, 'in'), cmd(20, snd('entity.player.small_fall', 1.0, 1.0)), rig(30, 1.0, -0.4, -88), cmd(32, puff('minecraft:poof', 0.3, 0.7, 24, 0.04), snd('entity.experience_orb.pickup', 0.6, 1.0)), rig(33, 0.0, -0.4, -88, 0, 'step')), 34),
      (M(rig(0, 1.0), pose(0, 'crouch'), pose(5, 'idle_a'), pose(9, 'crouch'), pose(13, 'idle_a'), say(4, 'brb'), [b for t in range(16, 40, 6) for b in cmd(t, snd('block.grass.break', 0.8, 0.9), puff(GR, 0.1, 0.4, 14, 0.05))], pose(16, 'swing'), rig(22, 1.0, -0.6, ease='step'), pose(24, 'swing_up'), rig(29, 1.0, -1.3, ease='step'), pose(31, 'swing'), rig(36, 1.0, -2.0, ease='step'), rig(38, 0.0, -2.0, ease='step')), 40))

# ---- (5.6) King Emerson: the tide comes in where there's no sea, and he walks out of it. He goes down on one knee, on his sword; he goes home with it, as he came.
TD = dust('#5ac8e0', 1.4)
style('emerson',
      (M(rig(0, 1.0, -2.2), pose(0, 'idle_c'), cmd(0, snd('ambient.underwater.enter', 0.8, 0.8), ring('minecraft:splash', 0.1, 1.4, 14)), [b for t in range(2, 22, 4) for b in cmd(t, puff('minecraft:splash', 0.2, 0.9, 24, 0.2, 0.1), ring(TD, 0.1, 1.0 + t * 0.05, 12, t))], rig(22, 1.0, 0.0, ease='out'), cmd(22, snd('entity.generic.splash', 0.9, 0.7), burst(TD, 0.3, 18, 0.2)), pose(24, 'idle_a'), cmd(26, snd('item.trident.hit_ground', 0.8, 0.7)), rig(36, 1.0)), 36),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.7, 0.7)), pose(8, 'slam'), rig(16, 1.0, -0.5, 14, 0, 'in'), cmd(16, snd('item.armor.equip_chain', 0.9, 0.7)), rig(32, 1.0, -0.5, 14), [b for t in range(20, 44, 4) for b in cmd(t, puff('minecraft:splash', 0.2, 0.7, 16, 0.1, 0.1))], rig(46, 1.0, -2.6, 14, 0, 'in'), rig(47, 0.0, -2.6, 14, 0, 'step')), 47),
      (M(rig(0, 1.0), pose(0, 'happy'), say(0, 'Call when you need me. I\'ll hear it.'), rig(12, 1.0, 0, 0, 180, 'io'), cycle(12, 34, ['walk_0', 'walk_1', 'walk_2', 'walk_3'], 4), rig(34, 1.0, -0.6, 0, 180, 'lin', 1.8), [b for t in range(14, 40, 4) for b in cmd(t, puff('minecraft:splash', 0.1, 0.9, 16, 0.1, 0.1))], rig(44, 1.0, -2.6, 0, 180, 'in', 2.6), rig(45, 0.0, -2.6, 0, 180, 'step', 2.6)), 45))

# ---- King Axel: a wind full of leaves goes round once and he steps out of the middle of it, too fast, and nearly falls over. He faints like a tree. He goes up in leaves.
LF = (dust('#c8301e', 1.4), dust('#ec7a1e', 1.4), dust('#f4c438', 1.3))
style('axel',
      (M(rig(0, 0.0), cmd(0, snd('entity.breeze.wind_burst', 0.5, 1.4), snd('block.azalea_leaves.break', 1.0, 1.0)), [b for i, c in enumerate(LF) for b in spiral(i, 18 + i, c, 0.0, 2.4, 1.5, 2.5, 3, 0.4)], rig(16, 0.0), rig(18, 1.0, 0.7, 0, 0, 'out', -1.6), pose(18, 'jump'), face(18, 'happy'), rig(24, 1.0, 0.0, 0, 0, 'in', -0.6), pose(24, 'run_1'), cmd(24, puff(LF[1], 0.3, 0.6, 16, 0.02)),
         wobble(24, 34, 3, 12, 1.0, 0.0, -0.6, 0.0), rig(35, 1.0), pose(35, 'happy'), cmd(35, snd('block.note_block.flute', 0.7, 1.4)), pose(44, 'idle_a'), rig(46, 1.0)), 46),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('block.azalea_leaves.break', 1.0, 0.7)), pose(6, 'idle_c'), face(6, 'blink'), wobble(6, 14, 2, 5), rig(24, 1.0, -0.3, -84, 0, 'in'), cmd(24, snd('block.wood.fall', 1.0, 0.7), puff(LF[0], 0.3, 1.0, 24, 0.02), puff(LF[2], 0.3, 1.0, 20, 0.02)), rig(38, 1.0, -0.3, -84), rig(48, 0.0, -0.3, -84, 0, 'in'), cmd(40, rain(LF[1], 2.0, 0.8, 24))), 48),
      (M(rig(0, 1.0), pose(0, 'happy'), face(0, 'happy'), say(0, 'Come by the kingdom! Bring a coat!'), cmd(4, snd('block.azalea_leaves.break', 0.9, 1.3)), rig(14, 1.0), [b for i, c in enumerate(LF) for b in spiral(12 + i, 34, c, 0.0, 2.8, 0.7, 3.0, 3, 1.4)], rig(32, 0.0, 1.8, 0, 900, 'in'), cmd(32, snd('entity.breeze.wind_burst', 0.4, 1.6))), 32))

# ---- the GameBoy: a gray word slides down the air and goes ping, and it's under it. GAME OVER, blinking. It saves, and switches off to a dot.
GB4 = dust('#b8cc4a', 1.1)
style('gameboy',
      (M(rig(0, 1.0, 3.0), pose(0, 'idle_a'), [b for t in range(0, 24, 3) for b in rig(t + 3, 1.0, 3.0 - 3.0 * (t + 3) / 24, ease='step')], cmd(24, snd('block.note_block.bit', 1.0, 1.05), ring(GB4, 0.1, 0.9, 12)), cmd(28, snd('block.note_block.bit', 1.0, 2.0), burst(GB4, 0.8, 12, 0.14)), face(28, 'happy'), pose(30, 'idle_b'), pose(38, 'idle_a'), rig(40, 1.0)), 40),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('block.note_block.bit', 1.0, 1.2)), cmd(5, snd('block.note_block.bit', 1.0, 0.9)), cmd(10, snd('block.note_block.bit', 1.0, 0.6)), rig(8, 1.0, 0.9, 0, 0, 'out'), rig(16, 1.0, 0.9), rig(24, 1.0, 0.0, 180, 0, 'in'), [b for t in range(26, 42, 4) for b in rig(t, 0.0, 0.1, 180, 0, 'step') + rig(t + 2, 1.0, 0.1, 180, 0, 'step')], rig(44, 0.0, 0.1, 180, 0, 'step'), cmd(44, puff(GB4, 0.5, 0.4, 14, 0))), 44),
      (M(rig(0, 1.0), pose(0, 'happy'), face(0, 'happy'), say(0, 'SAVING... SAVED! SEE YOU, PLAYER ONE!'), cmd(2, snd('block.note_block.bit', 0.8, 1.4)), cmd(8, snd('block.note_block.bit', 0.8, 1.8)), rig(18, 1.0), pose(18, 'idle_a'), rig(24, 0.55, 0.4, ease='step'), rig(28, 0.25, 0.7, ease='step'), rig(32, 0.0, 0.9, ease='step'), cmd(32, snd('ui.button.click', 0.4, 2.0), 'particle minecraft:end_rod ~ ~0.9 ~ 0 0 0 0 1')), 32))

# ---- Aristocratus: a door that isn't there opens and he's through it, mid-sentence. He swoons, and checks where he'll land. He leaves by the same door, backward, bowing.
WN = dust('#7a1f38', 1.2)
style('aristo',
      (M(rig(0, 0.0), cmd(0, snd('block.dark_oak_door.open' if False else 'block.wooden_door.open', 0.9, 0.9), column('minecraft:wax_on', 2.4, 10, 0.05), ring(dust('#e8b840', 1.0), 2.3, 0.5, 8)), rig(8, 0.0), rig(9, 1.0, 0, 0, 0, 'step', -1.4), pose(9, 'walk_0'), cycle(9, 27, ['walk_0', 'walk_1', 'walk_2', 'walk_3'], 4), rig(27, 1.0, 0, 0, 0, 'lin', 0.0), cmd(14, snd('block.wooden_door.close', 0.8, 1.0)), pose(28, 'idle_b'), cmd(30, snd('item.bottle.fill', 0.6, 1.4)), pose(42, 'idle_a'), rig(44, 1.0)), 44),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.6, 1.1)), pose(8, 'idle_c'), pose(16, 'tired'), rig(26, 1.0, -0.2, 0, 0, 'io'), cmd(26, snd('block.wool.fall', 1.0, 0.8), puff(WN, 0.3, 0.6, 14, 0)), cmd(30, snd('block.glass.break', 0.4, 1.6)), rig(40, 1.0, -0.2), rig(52, 0.0, -0.2, ease='in'), cmd(46, rise(dust('#e8b840', 0.9), 0.3, 10, 0.04))), 52),
      (M(rig(0, 1.0), pose(0, 'happy'), say(0, 'I\'ll save you a place anyway.'), cmd(4, snd('block.wooden_door.open', 0.8, 0.9)), rig(16, 1.0), pose(16, 'idle_c'), rig(22, 1.0, 0, 18, 0, 'io'), cmd(18, column('minecraft:wax_on', 2.4, 8, 0.05)), rig(36, 1.0, 0, 6, 0, 'lin', -1.4), rig(37, 0.0, 0, 0, 0, 'step', -1.4), cmd(38, snd('block.wooden_door.close', 0.9, 0.9))), 39))

# ---- Axiom: an X burns into the ground, and it comes up through it, a leg at a time. It powers down and settles. It sinks back the way it came.
XB, XW = dust('#4a92e0', 1.5), dust('#e8f4ff', 1.2)
def _xmark(y=0.1, r=2.0): return [f'particle {XB if i % 2 else XW} ~{s * r * i / 9:.2f} ~{y} ~{q * r * i / 9:.2f} 0.03 0 0.03 0 1' for i in range(1, 10) for s, q in ((1, 1), (-1, 1), (1, -1), (-1, -1))]
# (6.3, the owner: "His spawn animation should be him drilling out of the blue X on the ground, breaking through as he spins rapidly and lands. In his despawn, he launches himself up and spins to drill back into the ground.")
def _drill(way, y): return ['execute as @e[type=minecraft:item_display,tag=bm.lfs,tag=bm.xjp_orbs] run data modify entity @s item.components."minecraft:item_model" set value "bm:qj_drill_%s"' % way,
                            'execute as @e[type=minecraft:item_display,tag=bm.lfs,tag=bm.xjp_orbs] run data merge entity @s {start_interpolation:0,interpolation_duration:2,transformation:{left_rotation:[%s],right_rotation:[0f,0f,0f,1f],translation:[0f,%.2ff,0f],scale:[1.5f,1.5f,1.5f]}}' % ('0f,0f,0f,1f' if way == 'down' else '1f,0f,0f,0f', y)]
def _nodrill(): return ['execute as @e[type=minecraft:item_display,tag=bm.lfs,tag=bm.xjp_orbs] run data merge entity @s {start_interpolation:0,interpolation_duration:3,transformation:{scale:[0f,0f,0f]}}']
def _dirt(n, v=0.25): return [puff(blk('stone'), 0.15, 1.1, n, v, 0.15), puff(blk('dirt'), 0.15, 1.3, n, v, 0.15)]
style('axiom',
      (M(rig(0, 1.0, -4.4), pose(0, 'sit_a'), [b for t in range(0, 14, 2) for b in cmd(t, _xmark(r=0.5 + t * 0.13))], cmd(0, snd('block.beacon.power_select', 0.9, 0.6)), cmd(6, _drill('up', 1.2), snd('block.grindstone.use', 0.7, 0.5)),
         [b for t in range(8, 20, 2) for b in cmd(t, _xmark(), _dirt(6 + t), snd('block.stone.break', 0.8, 0.5), snd('block.deepslate.break', 0.5, 0.6))], rig(12, 1.0, -4.0, 0, 90), rig(20, 1.0, -0.6, 0, 480, 'in'),
         cmd(20, _dirt(60, 0.5), burst(blk('stone'), 0.3, 24, 0.5, 0.6), burst(XB, 0.3, 24, 0.4, 0.3), snd('entity.generic.explode', 0.8, 1.1), snd('entity.warden.emerge', 0.5, 1.6)), rig(30, 1.0, 3.6, 0, 960, 'out'),
         [b for t in range(21, 30, 2) for b in cmd(t, puff('minecraft:cloud', 0.4, 0.8, 8, 0.05), puff('minecraft:electric_spark', 1.6, 1.2, 8, 0.3))], pose(29, 'jump'), cmd(29, _nodrill()), rig(33, 1.0, 3.7, 0, 1040), rig(39, 1.0, 0.0, 0, 1080, 'in'),
         pose(39, 'stomp'), cmd(39, snd('block.anvil.land', 0.9, 0.5), snd('entity.iron_golem.step', 1.0, 0.5), snd('entity.generic.explode', 0.5, 0.7), _dirt(50, 0.4), burst(blk('stone'), 0.1, 28, 0.45, 0.25), burst('minecraft:cloud', 0.1, 24, 0.3), _xmark(r=2.6)), face(39, 'serious'), pose(48, 'idle_a'), face(48, 'happy'), cmd(48, snd('block.piston.contract', 0.6, 0.6)), rig(54, 1.0, 0.0, 0, 1080)), 54),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.iron_golem.damage', 1.0, 0.7), burst('minecraft:electric_spark', 1.0, 14, 0.2)), wobble(2, 12, 2, 6), pose(14, 'tired'), face(14, 'sleepy'), cmd(14, snd('block.beacon.deactivate', 1.0, 0.6)), rig(24, 1.0, -0.2, 0, 0, 'in'), cmd(24, snd('block.anvil.land', 0.5, 0.4), puff('minecraft:smoke', 1.2, 0.6, 18, 0.02)), rig(40, 1.0, -0.2), cmd(40, _xmark()), rig(58, 1.0, -2.8, ease='in'), rig(59, 0.0, -2.8, ease='step')), 59),
      (M(rig(0, 1.0), pose(0, 'happy'), say(0, 'RETURNING TO POST. CALL IF THERE IS A PROBLEM. OR A LEAF.'), cmd(6, _xmark(r=1.2), snd('block.beacon.power_select', 0.7, 0.5)), pose(8, 'alert'), rig(8, 1.0), rig(15, 1.0, -0.45, ease='out'), cmd(10, snd('block.piston.contract', 0.9, 0.5), _xmark()),
         pose(16, 'jump'), cmd(16, snd('entity.firework_rocket.launch', 1.0, 0.5), _dirt(40, 0.35), burst('minecraft:cloud', 0.1, 24, 0.35)), rig(26, 1.0, 4.4, 0, 300, 'out'), pose(24, 'sit_a'), cmd(25, _drill('down', 0.5), snd('block.grindstone.use', 0.8, 0.6), snd('block.beacon.ambient', 0.8, 1.8)), rig(30, 1.0, 4.5, 0, 520),
         [b for t in range(27, 38, 2) for b in cmd(t, puff('minecraft:electric_spark', 3.0, 0.9, 8, 0.2), _xmark(r=2.4))], rig(37, 1.0, 0.4, 0, 860, 'in'), cmd(37, _dirt(60, 0.5), burst(blk('stone'), 0.2, 24, 0.5, 0.4), snd('entity.generic.explode', 0.7, 0.9)),
         [b for t in range(38, 48, 2) for b in cmd(t, _dirt(26, 0.3), snd('block.stone.break', 0.9, 0.5), snd('block.deepslate.break', 0.6, 0.6))], rig(48, 1.0, -4.8, 0, 1400), rig(49, 0.0, -4.8, 0, 1400, 'step'), cmd(48, _xmark(r=1.4), snd('block.beacon.deactivate', 0.7, 0.8), puff('minecraft:smoke', 0.2, 0.8, 16, 0.02))), 49))

# ---- Patch: a crash, a pile of bits; the pile sits up. It comes apart, and one piece rolls off. It throws itself away, underarm.
PCS = (dust('#9a5ce0', 1.2), dust('#e8574a', 1.2), dust('#4a92e8', 1.2), dust('#f4c93c', 1.2), dust('#5cc26a', 1.2))
style('patch',
      (M(rig(0, 1.0, 4.0), pose(0, 'apart'), rig(10, 1.0, -0.4, 0, 200, 'in'), cmd(10, snd('block.decorated_pot.shatter', 1.0, 0.8), snd('block.amethyst_cluster.break', 0.9, 0.9), [l for c in PCS for l in burst(c, 0.3, 5, 0.18, 0.3)]), rig(24, 1.0, -0.4, 0, 200), cmd(16, snd('block.note_block.xylophone', 0.5, 1.2)), cmd(20, snd('block.note_block.xylophone', 0.5, 1.6)), rig(28, 1.0, 0.5, 0, 0, 'out'), pose(27, 'together'), face(27, 'happy'), cmd(27, snd('block.amethyst_block.chime', 1.0, 1.4), puff('minecraft:wax_on', 0.8, 0.5, 14, 0.02)), rig(32, 1.0, 0.0, 0, 0, 'in'), pose(40, 'idle_b'), pose(48, 'idle_a'), rig(50, 1.0)), 50),
      (M(rig(0, 1.0), pose(0, 'wobble'), cmd(0, snd('block.amethyst_block.hit', 1.0, 0.7)), wobble(0, 12, 2, 14), pose(12, 'apart'), cmd(12, snd('block.amethyst_cluster.break', 1.0, 0.7), [l for c in PCS for l in burst(c, 0.6, 5, 0.2, 0.2)]), rig(12, 1.0), rig(22, 0.8, -0.7, 0, 120, 'in'), cmd(22, snd('block.decorated_pot.hit', 1.0, 0.8)), cmd(30, snd('block.note_block.xylophone', 0.6, 0.7)), rig(40, 0.8, -0.7, 0, 120), rig(48, 0.0, -0.7, 0, 120, 'in')), 48),
      (M(rig(0, 1.0), pose(0, 'happy'), face(0, 'happy'), say(0, 'Bye! I left you a button!'), pose(12, 'throw_up'), rig(16, 1.0), pose(18, 'apart'), rig(20, 0.8, 0.4, 0, 90, 'out', 0.6), rig(34, 0.4, 2.2, 0, 720, 'out', 5.0), rig(38, 0.0, 1.8, 0, 860, 'in', 6.4), cmd(18, snd('entity.snowball.throw', 1.0, 0.7)), cmd(40, snd('block.decorated_pot.shatter', 0.4, 1.4))), 41))


# =================================================================================================== THE OLDER FOLLOWERS (3.3a)
# (life_old.py wires these to the followers built before rigpet - each its own, like everyone else's)

# ---- Apophiss, the Serpent King: he comes in black fire. Rises coiled out of a pool of it and roars; plays dead (his old trick) - keels
#      over, still, and only then sinks away into black smoke; turns his back and slithers down into the black fire he came from.
BLACK = dust('#1a1020', 1.6)
style('apo',
      (M(rig(0, 1.0, -3.0), pose(0, 'crouch'), spread(0, 10, 'minecraft:soul_fire_flame', 0.4, 2.4, 0.1, 16), cmd(0, snd('entity.warden.emerge', 0.7, 1.2), puff(BLACK, 0.2, 1.6, 30, 0)),
         rig(16, 1.0, 0.0, ease='out'), [b for t in range(2, 16, 3) for b in cmd(t, column('minecraft:soul_fire_flame', 3.0, 6, 0.6), puff(BLACK, 1.0, 1.0, 10, 0.01))],
         pose(18, 'roar'), cmd(18, snd('entity.warden.roar', 0.6, 1.3), burst(BLACK, 2.6, 16, 0.2)), face(18, 'happy'), pose(34, 'idle_a'), rig(36, 1.0)), 36),
      (M(rig(0, 1.0), pose(0, 'tired'), cmd(0, snd('entity.warden.hurt', 0.8, 1.2)), pose(8, 'defeated'), rig(20, 1.0, -0.4, 0, 90, 'in'),
         cmd(20, snd('entity.player.attack.knockback', 1.0, 0.5), burst(blk('blackstone'), 0.2, 16, 0.2)), rig(34, 1.0, -0.4, 0, 90),
         cmd(34, snd('block.fire.extinguish', 0.8, 0.6), puff(BLACK, 0.6, 1.4, 30, 0.02)), rig(52, 0.0, -1.2, 0, 90, 'in'),
         [b for t in range(36, 52, 4) for b in cmd(t, rise('minecraft:soul', 0.4, 4, 0.05, 1.2), puff('minecraft:large_smoke', 0.4, 1.0, 6, 0.01))]), 52),
      (M(rig(0, 1.0), pose(0, 'idle_b'), say(0, 'Back to my den, then. Call when you need someone frightening.'), cmd(0, snd('entity.warden.sniff', 0.8, 1.2)),
         rig(12, 1.0, 0, 0, 180, 'io'), cycle(12, 40, ['slither_a', 'slither_b'], 5), spread(12, 24, 'minecraft:soul_fire_flame', 0.3, 2.2, 0.1, 16),
         cmd(16, snd('entity.warden.dig', 0.9, 1.0)), rig(40, 1.0, -3.4, 0, 180, 'in', 1.0), [b for t in range(20, 40, 4) for b in cmd(t, puff(BLACK, 0.3, 1.4, 12, 0.01))],
         rig(41, 0.0, -3.4, 0, 180, 'step', 1.0)), 41))

# ---- Sir Tullius, the Drowned Knight: the cold sea gives him up - he rises dripping, a ship's bell tolling, and stands on guard; the cold
#      takes him - frost climbs him on his knees and he shatters like sea ice; he walks back into the sea he came from.
ICE_C = dust('#8ad8f0', 1.2)
style('tul',
      (M(rig(0, 1.0, -2.2), pose(0, 'rise'), cmd(0, snd('block.bell.use', 0.7, 0.6), snd('entity.player.splash.high_speed', 0.8, 0.8), burst('minecraft:splash', 0.1, 16, 0.3, 0.3)),
         rig(16, 1.0, 0.0, ease='out'), [b for t in range(0, 16, 2) for b in cmd(t, rise('minecraft:bubble_column_up', 0.1, 4, 0.2, 0.6), puff('minecraft:falling_water', 1.6, 0.4, 4, 0))],
         cmd(20, snd('item.armor.equip_iron', 0.9, 0.8), burst(ICE_C, 1.2, 12, 0.1)), pose(20, 'guard'), cmd(26, puff('minecraft:snowflake', 1.4, 0.6, 12, 0.02)),
         face(20, 'happy'), pose(32, 'idle_a'), rig(34, 1.0)), 34),
      (M(rig(0, 1.0), pose(0, 'tired'), cmd(0, snd('entity.player.hurt_freeze', 1.0, 0.8)), pose(10, 'defeated'), rig(14, 1.0, -0.4, 8, ease='in'),
         spiral(10, 34, 'minecraft:snowflake', 0.0, 2.2, 0.7, 2.5, 2), cmd(18, snd('block.powder_snow.step', 1.0, 0.6)), cmd(28, snd('entity.player.hurt_freeze', 0.7, 0.6)),
         rig(36, 1.0, -0.4, 8), cmd(36, snd('block.glass.break', 1.0, 0.7), burst(blk('ice'), 1.0, 20, 0.25, 0.2), burst(blk('packed_ice'), 1.6, 12, 0.2)),
         rig(38, 0.0, -0.4, 8, ease='in'), cmd(38, puff('minecraft:snowflake', 1.0, 0.6, 20, 0.05))), 38),
      (M(rig(0, 1.0), pose(0, 'guard'), say(0, 'Back to the deep, then. You know where to find me.'), cmd(0, snd('block.bell.use', 0.6, 0.5)),
         rig(10, 1.0, 0, 0, 180, 'io'), cycle(10, 40, ['walk_a', 'walk_b'], 5), rig(40, 1.0, -2.4, 0, 180, 'in', 4.0),
         [b for t in range(22, 40, 3) for b in cmd(t, burst('minecraft:splash', 0.2, 8, 0.2, 0.2), rise('minecraft:bubble', 0.2, 3, 0.1, 0.5))],
         cmd(22, snd('entity.player.splash', 0.8, 0.7)), cmd(34, snd('entity.player.swim', 0.8, 0.6)), rig(41, 0.0, -2.4, 0, 180, 'step', 4.0)), 41))

# ---- Fishy, the gentleman goldfish: leaps up out of a splash and bows; flops, gasping, and fizzles away in bubbles; waves his fins,
#      bows once more, and floats off home in a bubble that pops.
style('fishy',
      (M(rig(0, 0.4, -0.6), pose(0, 'walk_a'), cmd(0, snd('entity.player.splash', 0.7, 1.4), burst('minecraft:splash', 0.1, 16, 0.3, 0.4)),
         rig(6, 1.0, 1.4, 0, 0, 'out'), rig(12, 1.0, 0, 0, 0, 'in'), cmd(12, snd('entity.fish.swim', 0.8, 1.2), puff('minecraft:bubble_pop', 0.8, 0.5, 14, 0.04)),
         pose(14, 'bow'), cmd(14, snd('block.note_block.chime', 0.6, 1.5)), face(14, 'happy'), pose(28, 'idle_a'), rig(30, 1.0)), 30),
      (M(rig(0, 1.0), pose(0, 'shock'), cmd(0, snd('entity.puffer_fish.blow_up', 0.9, 1.2)), wobble(4, 22, 2, 24.0),
         [b for t in range(4, 22, 4) for b in cmd(t, snd('entity.cod.flop', 0.9, 1.1), burst('minecraft:splash', 0.2, 6, 0.15, 0.2))],
         pose(22, 'tired'), rig(28, 1.0, -0.3, 85, 0, 'in'), [b for t in range(28, 46, 3) for b in cmd(t, rise('minecraft:bubble_pop', 0.6, 3, 0.06, 0.4))],
         cmd(30, snd('entity.fish.swim', 0.5, 0.6)), rig(46, 0.0, -0.3, 85, 0, 'in')), 46),
      (M(rig(0, 1.0), cycle(0, 14, ['wave_a', 'wave_b'], 3), say(0, 'Back to the Cabinet, then. Do bring me something marvellous!'),
         pose(14, 'bow'), cmd(14, snd('block.note_block.chime', 0.6, 1.2)), rig(18, 1.0), spiral(18, 34, 'minecraft:bubble_pop', 0.2, 1.4, 0.7, 1.5, 2, 0.3),
         rig(34, 0.6, 1.6, 0, 0, 'in'), cmd(34, snd('block.bubble_column.bubble_pop', 1.0, 1.0), burst('minecraft:bubble_pop', 2.0, 16, 0.12)),
         rig(35, 0.0, 1.6, ease='step')), 35))

# ---- King Omega, the ghost king: drifts up out of soul mist, spreads his arms in welcome and settles his monocle; on his knees, his
#      souls slip out of him one by one and he fades upward; a courtly bow, and he glides off home to the palace, thinning as he goes.
SOUL_C = dust('#9ad8ff', 1.4)
style('omega',
      (M(rig(0, 0.0, 0.4), pose(0, 'glide_a'), cmd(0, snd('particle.soul_escape', 1.0, 0.6), puff('minecraft:sculk_soul', 0.6, 1.4, 16, 0.02)),
         spiral(0, 20, 'minecraft:soul', 0.0, 3.0, 2.0, 2.0, 2, 0.6), rig(20, 1.0, 0.0, ease='out'), cmd(10, snd('particle.soul_escape', 1.0, 0.9)),
         pose(20, 'welcome'), cmd(20, burst(SOUL_C, 2.2, 14, 0.12)), pose(30, 'monocle'), cmd(32, snd('block.amethyst_block.chime', 0.6, 1.8), puff('minecraft:end_rod', 3.2, 0.1, 2, 0)),
         face(30, 'happy'), pose(42, 'idle_a'), rig(44, 1.0)), 44),
      (M(rig(0, 1.0), pose(0, 'shock'), cmd(0, snd('entity.vex.hurt', 0.8, 0.5)), pose(8, 'kneel'), rig(10, 1.0, -0.6, ease='in'),
         [b for t in range(12, 34, 4) for b in cmd(t, snd('particle.soul_escape', 0.9, 0.7 + t / 60), rise('minecraft:soul', 1.6, 3, 0.1, 0.8))],
         pose(26, 'fade'), rig(34, 0.8, 0.0, 0, 0, 'io'), rig(50, 0.0, 1.6, 0, 0, 'in'), cmd(44, puff(SOUL_C, 2.0, 1.0, 20, 0.02))), 50),
      (M(rig(0, 1.0), pose(0, 'bow'), say(0, 'Back to the palace, then. Do visit; the dead get so few callers.'), cmd(0, snd('entity.allay.ambient_without_item', 0.7, 0.5)),
         rig(14, 1.0), rig(22, 1.0, 0.4, 0, 180, 'io'), cycle(22, 46, ['glide_a', 'glide_b'], 6), rig(46, 0.0, 2.4, 0, 180, 'in', 5.0),
         [b for t in range(22, 46, 3) for b in cmd(t, puff('minecraft:soul_fire_flame', 1.0, 0.6, 4, 0.01))], cmd(36, snd('particle.soul_escape', 0.8, 1.2))), 46))

# ---- Ashur, fire follower: erupts up out of a column of flame, spoiling for a fight; her fire gutters out - she topples, smoking, ash
#      drifting down; a dismissive wave, a twirl, and she whirls up into a pillar of flame and is gone.
EMBER = dust('#ffb21a', 1.2)
style('ashur',
      (M(rig(0, 1.0, -1.2), pose(0, 'crouch'), cmd(0, snd('item.firecharge.use', 0.9, 0.8), column('minecraft:flame', 2.4, 8, 0.25)), rig(8, 1.0, -0.6, ease='io'),
         [b for t in range(2, 9, 2) for b in cmd(t, column('minecraft:flame', 2.4, 6, 0.3), snd('block.lava.pop', 0.7, 0.8 + t / 20))],
         pose(9, 'erupt'), rig(12, 1.0, 0.7, ease='out'), rig(16, 1.0, 0.0, ease='in'), cmd(10, snd('entity.blaze.shoot', 0.9, 0.9), burst('minecraft:flame', 1.0, 20, 0.25, 0.1), burst('minecraft:lava', 0.4, 6, 0.2)),
         cmd(16, burst(EMBER, 0.1, 12, 0.2)), pose(22, 'idle'), face(22, 'happy'), cmd(22, puff('minecraft:small_flame', 1.2, 0.1, 3, 0)), rig(30, 1.0)), 30),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.player.hurt_on_fire', 1.0, 1.1)), pose(8, 'tired'), cmd(14, snd('block.fire.extinguish', 0.9, 0.9), puff('minecraft:large_smoke', 1.2, 0.4, 16, 0.02)),
         rig(22, 1.0, -0.6, -75, 0, 'in'), cmd(22, snd('block.sand.fall', 0.8, 0.8), burst(blk('magma_block'), 0.2, 12, 0.15)),
         [b for t in range(24, 46, 4) for b in cmd(t, rain('minecraft:white_ash', 2.4, 0.8, 16), rise('minecraft:smoke', 0.3, 3, 0.05, 0.4))],
         rig(34, 1.0, -0.6, -75), rig(46, 0.0, -0.8, -75, 0, 'in')), 46),
      (M(rig(0, 1.0), pose(0, 'wave'), say(0, 'Fine, FINE. Call me when something needs burning.'), cmd(0, snd('entity.blaze.ambient', 0.6, 1.4)),
         pose(10, 'jump'), rig(10, 1.0), rig(26, 0.0, 1.0, 0, 900, 'in'), spiral(10, 26, 'minecraft:flame', 0.0, 2.6, 1.2, 2.5, 3, 0.1),
         cmd(12, snd('item.firecharge.use', 0.9, 1.0)), cmd(24, snd('entity.blaze.shoot', 0.9, 1.3), column('minecraft:flame', 3.5, 10, 0.1), burst(EMBER, 1.2, 12, 0.15))), 26))

# ---- The Chef: pops up out of a puff of flour and steam, stirs his pot and tastes - magnifique; dizzy, he spins and plops down in a
#      cloud of flour, stars round his toque; waves, and waddles back to his stove, a trail of kitchen smoke behind him.
FLOUR = dust('#f4efe4', 1.4)
style('chef',
      (M(rig(0, 0.0), pose(0, 'jump'), cmd(0, snd('block.wool.place', 0.9, 1.4), puff(FLOUR, 0.6, 0.6, 24, 0.02), puff('minecraft:cloud', 0.6, 0.4, 10, 0.02)),
         rig(6, 1.0, 0.0, ease='back'), cycle(8, 20, ['stir_a', 'stir_b'], 3), [b for t in range(8, 20, 3) for b in cmd(t, snd('block.brewing_stand.brew', 0.4, 1.4), rise('minecraft:campfire_cosy_smoke', 1.2, 1, 0.02, 0.3))],
         pose(20, 'taste'), cmd(22, snd('entity.generic.eat', 0.8, 1.2)), pose(28, 'wave_a'), face(28, 'happy'), cmd(28, snd('entity.villager.celebrate', 0.6, 1.4), puff('minecraft:happy_villager', 1.8, 0.4, 6)),
         pose(36, 'idle_a'), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), pose(0, 'hurt'), cmd(0, snd('entity.player.hurt', 0.9, 0.7)), rig(14, 1.0, 0, 0, 360, 'io'), cmd(4, snd('entity.villager.no', 0.7, 1.2)),
         [b for t in range(8, 40, 4) for b in cmd(t, ring('minecraft:crit', 1.9, 0.35, 5, a0=t * 0.5))], pose(14, 'tired'),
         rig(20, 1.0, -0.4, -80, 360, 'in'), cmd(20, snd('block.wool.fall', 1.0, 0.7), puff(FLOUR, 0.3, 0.8, 30, 0.04)), rig(32, 1.0, -0.4, -80, 360),
         rig(46, 0.0, -0.4, -80, 360, 'in'), cmd(40, puff('minecraft:cloud', 0.4, 0.6, 10, 0.01))), 46),
      (M(rig(0, 1.0), pose(0, 'wave_a'), say(0, 'I return to my stove. Call me when you are hungry!'), cmd(0, snd('entity.villager.yes', 0.6, 1.3)),
         rig(10, 1.0, 0, 0, 180, 'io'), cycle(10, 34, ['walk_a', 'walk_b'], 3), wobble(10, 34, 3, 10.0, base=180.0, dz0=0.0, dz1=4.0),
         [b for t in range(12, 34, 3) for b in cmd(t, puff('minecraft:campfire_cosy_smoke', 0.8, 0.1, 1, 0.01))],
         cmd(34, snd('block.smoker.smoke', 0.8, 1.0), puff('minecraft:poof', 0.8, 0.4, 16, 0.03)), rig(35, 0.0, 0, 0, 180, 'step', 4.0)), 35))

# ---- The Neighbor, the musical lad next door: notes swirl together and he steps out of them on a rising chord, conducts a bar and bows;
#      a sour note - he wilts as the music falls apart; a last bow, a falling scale, and he flutters off on his eighth-note wings.
def harp(t0, notes, inst='harp', vol=0.7):
    return flatten(*[cmd(t0 + dt, snd(f'block.note_block.{inst}', vol, p)) for dt, p in notes])


style('neighbor',
      (M(rig(0, 0.0), pose(0, 'idle_a'), spiral(0, 14, 'minecraft:note', 0.2, 2.2, 2.2, 1.5, 3, 0.3), rig(14, 1.0, ease='back'),
         harp(0, [(0, 0.5), (4, 0.63), (8, 0.75), (12, 1.0)]), cycle(14, 26, ['conduct_a', 'conduct_b'], 3), harp(14, [(0, 1.0), (3, 1.26), (6, 1.5), (9, 2.0)], 'bell', 0.5),
         pose(28, 'bow'), cmd(28, burst('minecraft:note', 1.8, 10, 1.0)), face(28, 'happy'), pose(36, 'wave_a'), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), pose(0, 'hurt'), harp(0, [(0, 0.53), (3, 0.5), (6, 0.56)], 'bass', 0.9), pose(10, 'tired'),
         rig(24, 1.0, -0.3, 70, 30, 'in'), [b for t in range(6, 40, 4) for b in cmd(t, fall('minecraft:note', 2.6, 2, 0.08, 0.6))],
         cmd(24, snd('block.note_block.didgeridoo', 0.8, 0.5)), rig(36, 1.0, -0.3, 70, 30), rig(46, 0.0, -0.3, 70, 30, 'in')), 46),
      (M(rig(0, 1.0), pose(0, 'bow'), say(0, 'Off home to practise my scales. Call me for the next number!'),
         harp(4, [(0, 2.0), (3, 1.78), (6, 1.59), (9, 1.5), (12, 1.33), (15, 1.19), (18, 1.06), (21, 1.0)]), pose(14, 'crescendo'),
         rig(20, 1.0), rig(40, 0.0, 2.6, 0, 90, 'in'), [b for t in range(20, 40, 3) for b in cmd(t, rise('minecraft:note', 1.2, 2, 0.6, 0.6))],
         cmd(30, snd('entity.parrot.fly', 0.8, 1.2))), 40))


# ---- Emma, the cherry-grove girl: hops in humming on a swirl of cherry petals and waves hello; sits down, sways, and topples over
#      softly as the petals cover her; blows you a hug, waves bye-bye and skips off, petals trailing behind.
PETAL = 'minecraft:cherry_leaves'
style('emma',
      (M(rig(0, 0.0, 0, 0, 0, dz=-2.0), pose(0, 'idle_hop'), spiral(0, 12, PETAL, 0.2, 2.0, 1.6, 1.5, 2, 0.4), rig(4, 1.0, 0.6, 0, 0, 'out', -1.4), rig(8, 1.0, 0, 0, 0, 'in', -0.8),
         rig(12, 1.0, 0.5, 0, 0, 'out', -0.3), rig(16, 1.0, 0, 0, 0, 'in', 0.0), harp(0, [(0, 1.19), (4, 1.5), (8, 1.33), (12, 1.78)], 'flute', 0.5),
         cmd(16, puff(PETAL, 0.4, 0.6, 12, 0.02), snd('block.cherry_leaves.place', 0.8, 1.2)), cycle(18, 30, ['wave_a', 'wave_b'], 3), face(18, 'happy'),
         cmd(20, snd('entity.player.levelup', 0.3, 1.8)), pose(32, 'idle_a'), rig(34, 1.0)), 34),
      (M(rig(0, 1.0), pose(0, 'sit_a'), cmd(0, snd('entity.player.hurt', 0.8, 1.5)), wobble(2, 16, 4, 10.0), pose(10, 'sit_b'),
         rig(26, 1.0, -0.4, 0, 0, 'in'), rig(30, 1.0, -0.4, 0, 0), rig(34, 1.0, -0.5, -80, 20, 'in'), cmd(34, snd('block.cherry_leaves.fall', 1.0, 0.9)),
         [b for t in range(14, 50, 3) for b in cmd(t, rain(PETAL, 2.0, 0.6, 3))], cmd(42, puff(PETAL, 0.4, 0.5, 20, 0)), rig(50, 0.0, -0.5, -80, 20, 'in')), 50),
      (M(rig(0, 1.0), cycle(0, 12, ['hug_a', 'hug_b'], 4), say(0, 'Bye-bye! Call me if you need me~'), cmd(4, burst(dust('#ff8ad8', 1.2), 1.4, 8, 0.1)), cmd(0, snd('entity.cat.purr', 0.6, 1.4)),
         pose(12, 'wave_b'), rig(18, 1.0, 0, 0, 180, 'io'), pose(18, 'idle_hop'), hops(18, 4, 5, 0.5, 0.0, 3.6, 1.0, 180.0),
         [b for t in range(18, 38, 3) for b in cmd(t, puff(PETAL, 0.2, 0.2, 3, 0.01))], harp(20, [(0, 1.78), (5, 1.5), (10, 1.33), (15, 1.19)], 'flute', 0.4),
         rig(39, 0.0, 0, 0, 180, 'step', 3.6), cmd(38, puff(PETAL, 0.8, 0.5, 16, 0.03))), 39))

# ---- Celi, fierce girl of the snow: drops out of the sky spear-first into a burst of ice - then huffs and taps her foot (what took you
#      so long?); she crumples into a snowdrift that buries her; huffs, and stomps off, leaving icy footprints, gone in a flurry.
SNOW_D = dust('#f0f8ff', 1.4)
style('celi',
      (M(rig(0, 1.0, 5.0), pose(0, 'stab_back'), cmd(0, snd('entity.player.attack.sweep', 0.8, 1.4)), [b for t in range(0, 7, 2) for b in cmd(t, puff('minecraft:snowflake', 1.0, 0.2, 4, 0.01))],
         rig(6, 1.0, 0.0, ease='in'), pose(5, 'stab'), cmd(6, snd('block.glass.break', 0.7, 1.4), snd('entity.player.attack.crit', 0.8, 0.8), burst(blk('packed_ice'), 0.2, 18, 0.25, 0.25)), spread(6, 14, 'minecraft:snowflake', 0.2, 1.8, 0.05, 14),
         pose(14, 'huff'), cmd(16, puff('minecraft:cloud', 1.4, 0.05, 3, 0.02), snd('entity.polar_bear.warning', 0.3, 1.8)), face(14, 'angry'),
         cycle(20, 32, ['tap', 'idle'], 3), [b for t in (20, 26) for b in cmd(t, snd('block.snow.step', 0.8, 1.2))], rig(34, 1.0)), 34),
      (M(rig(0, 1.0), pose(0, 'huff'), cmd(0, snd('entity.player.hurt_freeze', 0.9, 1.3)), pose(8, 'sit_a'), rig(14, 1.0, -0.2, ease='in'),
         [b for t in range(10, 40, 3) for b in cmd(t, rain(blk('snow_block'), 2.2, 0.5, 6), puff(SNOW_D, 0.3 + (t - 10) / 40, 0.6, 6, 0))],
         cmd(16, snd('block.snow.fall', 1.0, 0.8)), cmd(28, snd('block.snow.place', 1.0, 0.7)), rig(30, 1.0, -0.8, 0, 0, 'in'),
         rig(42, 0.0, -1.2, 0, 0, 'in'), cmd(40, snd('block.powder_snow.break', 1.0, 0.8), puff(blk('snow_block'), 0.3, 0.6, 24, 0))), 42),
      (M(rig(0, 1.0), pose(0, 'huff'), say(0, 'Fine. Call me when something actually needs stabbing.'), cmd(0, snd('entity.polar_bear.warning', 0.3, 1.6)),
         rig(8, 1.0, 0, 0, 180, 'io'), cycle(8, 32, ['walk_a', 'walk_b'], 4), rig(32, 1.0, 0, 0, 180, 'lin', 4.0),
         [b for t in range(10, 32, 4) for b in cmd(t, snd('block.snow.step', 0.9, 0.9), puff(blk('ice'), 0.05, 0.1, 3, 0))],
         cmd(32, snd('entity.player.hurt_freeze', 0.6, 1.6), burst('minecraft:snowflake', 1.0, 20, 0.2), puff(SNOW_D, 1.0, 0.5, 20, 0.05)), rig(33, 0.0, 0, 0, 180, 'step', 4.0)), 33))

# ---- Leo, knight of the shore: strides up out of the surf and plants his trident with a ring of sea-spray, then salutes; drops to a
#      knee leaning on his trident as the tide washes over and takes him; salutes, and rides a riptide away, spinning up into the sky.
style('leo',
      (M(rig(0, 1.0, 0, 0, 0, dz=-4.0), cycle(0, 16, ['run_a', 'run_up', 'run_b', 'run_up'], 4), rig(16, 1.0, 0, 0, 0, 'out', 0.0),
         [b for t in range(0, 16, 3) for b in cmd(t, burst('minecraft:splash', 0.1, 6, 0.2, 0.2), snd('entity.player.swim', 0.4, 1.2))],
         pose(16, 'guard'), cmd(17, snd('item.trident.hit_ground', 1.0, 0.9), burst('minecraft:bubble_pop', 0.4, 10, 0.1)), spread(17, 25, 'minecraft:splash', 0.3, 2.0, 0.1, 18),
         pose(26, 'salute'), cmd(26, snd('block.conduit.ambient.short', 1.0, 1.2)), face(26, 'happy'), pose(36, 'idle_a'), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), pose(0, 'guard'), cmd(0, snd('entity.player.hurt_drown', 0.9, 1.0)), pose(8, 'sit_staff'), rig(14, 1.0, -0.3, 6, ease='in'),
         spread(14, 30, 'minecraft:splash', 2.6, 0.2, 0.2, 20), cmd(16, snd('ambient.underwater.enter', 0.8, 1.0)), cmd(30, snd('block.water.ambient', 1.0, 0.8)),
         [b for t in range(24, 46, 3) for b in cmd(t, puff('minecraft:dripping_water', 1.6, 0.4, 4, 0), rise('minecraft:bubble', 0.3, 2, 0.1, 0.3))],
         rig(32, 1.0, -0.4, 6), rig(46, 0.0, -1.0, 6, 0, 'in')), 46),
      (M(rig(0, 1.0), pose(0, 'salute'), say(0, 'Heading back. Call if you need me.'), cmd(0, snd('item.armor.equip_chain', 0.8, 1.0)),
         pose(12, 'throw_back'), rig(14, 1.0, 0, 0, 0), pose(16, 'thrust'), cmd(16, snd('item.trident.riptide_3', 1.0, 1.0)),
         rig(30, 0.6, 5.0, -30, 1080, 'in', 3.0), spiral(16, 30, 'minecraft:splash', 0.2, 5.0, 0.8, 3.0, 3, 0.4), spiral(16, 30, 'minecraft:bubble', 0.2, 5.0, 0.5, 3.0, 2, 0.2),
         rig(31, 0.0, 5.0, ease='step'), cmd(30, burst('minecraft:splash', 5.0, 16, 0.2))), 31))

# ---- Democratus, the storm reaper: comes down in a bolt of green lightning, crouched where it struck, rises and whirls his scythe;
#      yields - down on one knee as the storm in him sputters out in sparks; raises his scythe and the storm takes him back up.
STORM_D = dust('#8aff6a', 1.4)
BOLT = column('minecraft:electric_spark', 6.0, 14, 0.05) + column(STORM_D, 6.0, 10, 0.05)
style('demo',
      (M(rig(0, 1.0, -0.3), pose(0, 'kneel'), cmd(0, BOLT, snd('entity.lightning_bolt.thunder', 0.5, 1.4), snd('entity.lightning_bolt.impact', 0.8, 1.0), puff('minecraft:flash{color:[0.55,1.0,0.5,1.0]}', 1.0, 0, 1, 0)),
         cmd(1, burst('minecraft:electric_spark', 0.2, 20, 0.4, 0.2), burst(blk('dirt'), 0.1, 10, 0.2, 0.3)), pose(8, 'kneel_b'), rig(14, 1.0, 0.0, ease='io'),
         pose(14, 'swing_back'), pose(18, 'spin'), cmd(18, snd('entity.player.attack.sweep', 1.0, 0.7), ring('minecraft:sweep_attack', 1.0, 1.4, 6)), rig(24, 1.0, 0, 0, 360, 'io'),
         spiral(18, 24, 'minecraft:electric_spark', 1.0, 1.0, 1.6, 1.0, 3), face(26, 'happy'), pose(28, 'idle_a'), rig(32, 1.0, 0, 0, 360)), 32),
      (M(rig(0, 1.0), pose(0, 'yield'), cmd(0, snd('entity.player.hurt', 0.8, 0.6), snd('weather.rain.above', 0.6, 0.6)), rig(10, 1.0, -0.3, ease='in'),
         [b for t in range(4, 36, 4) for b in cmd(t, puff('minecraft:electric_spark', 1.2, 0.6, 6 - t // 8, 0.2), snd('block.copper_bulb.turn_off', 0.5, 0.8 + t / 40))],
         pose(16, 'kneel_b'), rig(30, 1.0, -0.4, 10, ease='in'), cmd(36, puff(STORM_D, 1.0, 0.6, 20, 0), snd('entity.lightning_bolt.thunder', 0.2, 0.6)),
         rig(48, 0.0, -0.6, 10, 0, 'in'), cmd(46, puff('minecraft:smoke', 0.6, 0.5, 10, 0.01))), 48),
      (M(rig(0, 1.0), pose(0, 'overhead'), say(0, 'The storm calls me back. Try not to bore me while I\'m gone.'), cmd(0, snd('entity.lightning_bolt.thunder', 0.3, 1.0)),
         [b for t in range(2, 14, 3) for b in cmd(t, rise('minecraft:electric_spark', 2.4, 4, 0.3, 0.5))], rig(14, 1.0),
         cmd(14, BOLT, snd('entity.lightning_bolt.impact', 1.0, 1.2), puff('minecraft:flash{color:[0.55,1.0,0.5,1.0]}', 1.0, 0, 1, 0)),
         rig(20, 0.4, 6.0, 0, 0, 'in'), rig(21, 0.0, 6.0, ease='step'), cmd(18, rain('minecraft:electric_spark', 4.0, 0.4, 16))), 21))


# ---- Dennis, the dwarf: digs his way up out of the ground in a spray of earth and gold, and knocks his wrench on it; drops face-first
#      and his gold spills everywhere; waves, and digs himself back down, wrench and all.
GOLD_D = dust('#ffcf40', 1.2)
style('dennis',
      (M(rig(0, 1.0, -1.8), pose(0, 'slam_up'), [b for t in range(0, 14, 3) for b in cmd(t, snd('block.gravel.break', 0.9, 0.8 + t / 30), burst(blk('dirt'), 0.1, 8, 0.2, 0.3), burst(blk('stone'), 0.1, 4, 0.15, 0.3))],
         pose(4, 'slam'), pose(8, 'slam_up'), rig(14, 1.0, 0.0, ease='out'), cmd(14, burst(GOLD, 0.6, 10, 0.2, 0.3), snd('entity.item.pickup', 0.8, 0.8)),
         pose(18, 'swing_back'), pose(22, 'swing'), cmd(23, snd('block.anvil.place', 0.4, 1.6), burst('minecraft:crit', 0.2, 8, 0.2)), pose(30, 'point'), face(30, 'happy'),
         pose(38, 'idle_a'), rig(40, 1.0)), 40),
      (M(rig(0, 1.0), pose(0, 'shock'), cmd(0, snd('entity.player.hurt', 0.9, 0.6)), pose(8, 'tired'), rig(18, 1.0, -0.3, 80, 0, 'in'),
         cmd(18, snd('block.chain.fall', 1.0, 0.8), snd('entity.player.small_fall', 1.0, 0.7), burst(GOLD, 0.3, 16, 0.25, 0.2), burst(itm('gold_ingot'), 0.3, 6, 0.2, 0.3)),
         cmd(22, snd('entity.item.pickup', 0.6, 0.6)), cmd(26, snd('entity.item.pickup', 0.5, 0.5)), rig(32, 1.0, -0.3, 80),
         rig(46, 0.0, -0.5, 80, 0, 'in'), cmd(40, puff(blk('dirt'), 0.3, 0.6, 14, 0))), 46),
      (M(rig(0, 1.0), pose(0, 'wave_a'), say(0, 'Back to the market, then. Mind the gold.'), pose(6, 'wave_b'), rig(12, 1.0, 0, 0, 180, 'io'),
         cycle(12, 36, ['slam_up', 'slam'], 4), [b for t in range(14, 36, 4) for b in cmd(t, snd('block.gravel.break', 0.9, 1.0), burst(blk('dirt'), 0.1, 8, 0.2, 0.3), burst(blk('coarse_dirt'), 0.1, 4, 0.15, 0.2))],
         rig(36, 1.0, -2.0, 0, 180, 'in'), cmd(36, snd('block.rooted_dirt.place', 1.0, 0.8), puff(blk('dirt'), 0.2, 0.4, 16, 0)), rig(37, 0.0, -2.0, 0, 180, 'step')), 37))

# ---- Pistachio, the palace's dandy: served up under his cloche - the lid lifts in a puff of steam, the bell rings, and he bows; a wail,
#      and he swoons, monocle flying; bows, raises his lid, and the cloche comes down - ding - and he's gone.
STEAM = 'minecraft:cloud'
style('pistachio',
      (M(rig(0, 0.0), pose(0, 'lid_up'), cmd(0, puff(STEAM, 0.6, 0.3, 14, 0.02), snd('block.note_block.bell', 0.7, 1.6)), rig(8, 1.0, ease='out'),
         [b for t in range(0, 10, 2) for b in cmd(t, rise(STEAM, 0.8, 2, 0.04, 0.3))], cmd(10, burst('minecraft:wax_on', 1.0, 12, 1.0), snd('block.amethyst_block.chime', 0.6, 1.6)),
         pose(12, 'serve'), pose(22, 'bow'), face(22, 'happy'), cmd(22, snd('block.note_block.bell', 0.6, 2.0)), pose(32, 'idle_a'), rig(34, 1.0)), 34),
      (M(rig(0, 1.0), pose(0, 'wail'), cmd(0, snd('entity.villager.hurt', 0.8, 1.6)), wobble(2, 12, 2, 8.0), rig(14, 1.0),
         rig(24, 1.0, -0.3, -80, 0, 'in'), cmd(16, burst('minecraft:glow', 1.6, 6, 0.15, 0.3), snd('block.glass.hit', 0.8, 1.8)), cmd(24, snd('entity.player.small_fall', 0.8, 1.3), puff(STEAM, 0.3, 0.6, 10, 0.01)),
         pose(20, 'tired'), rig(34, 1.0, -0.3, -80), rig(46, 0.0, -0.4, -80, 0, 'in'), cmd(42, puff(dust('#7ae890', 1.2), 0.4, 0.6, 14, 0))), 46),
      (M(rig(0, 1.0), pose(0, 'bow'), say(0, 'I shall return to the Palace. Do wipe your feet.'), cmd(0, snd('block.note_block.bell', 0.5, 1.4)),
         pose(14, 'lid_up'), rig(18, 1.0), rig(26, 0.0, 0.0, 0, 0, 'in'), [b for t in range(14, 26, 2) for b in cmd(t, rise(STEAM, 0.6, 2, 0.05, 0.4))],
         cmd(26, snd('block.note_block.bell', 0.9, 2.0), snd('block.iron_trapdoor.close', 0.6, 1.6), puff(STEAM, 0.6, 0.4, 20, 0.03), burst('minecraft:wax_on', 0.8, 10, 1.0))), 26))


# ---- Cecil, the giggling hex-wizard: rises turning out of a summoning circle of witch-light and flings a hex; a splash of his own potion
#      goes wrong - he sits down hard, woozy, and fizzles away; bows, and steps backwards into a purple portal that swallows him.
HEX = dust('#b48cff', 1.3)
style('cecil',
      (M(rig(0, 0.0), pose(0, 'air'), cmd(0, ring('minecraft:witch', 0.1, 1.4, 16), snd('entity.evoker.prepare_summon', 0.9, 1.3)), spread(0, 12, 'minecraft:enchant', 1.6, 0.3, 0.1, 16),
         [b for t in range(0, 12, 2) for b in cmd(t, ring('minecraft:witch', 0.1, 1.4, 8, a0=t * 0.3), rise('minecraft:enchant', 0.2, 3, 0.3, 1.0))],
         rig(12, 1.0, 0, 0, 360, 'back'), pose(14, 'cast'), cmd(15, snd('entity.evoker.cast_spell', 0.8, 1.5), burst(HEX, 1.2, 14, 0.15), burst('minecraft:witch', 1.4, 8, 0.2)),
         face(15, 'roll'), pose(26, 'idle'), rig(30, 1.0, 0, 0, 360)), 30),     # (3.4p: he rolls his eyes as he comes - phase95's greet)
      (M(rig(0, 1.0), pose(0, 'idle_b'), cmd(0, snd('entity.witch.hurt', 0.9, 1.3)), cmd(6, snd('entity.splash_potion.break', 1.0, 1.0), burst('minecraft:effect', 1.0, 16, 0.2), puff(HEX, 1.0, 0.5, 20, 0)),
         pose(10, 'sit'), rig(12, 1.0, -0.3, ease='in'), wobble(14, 30, 3, 12.0, dy=-0.3), pose(22, 'sit_b'),
         [b for t in range(14, 44, 4) for b in cmd(t, rise('minecraft:witch', 1.0, 2, 0.05, 0.4))], cmd(32, snd('entity.witch.death', 0.5, 1.6)),
         rig(44, 0.0, -0.5, 0, 0, 'in'), cmd(42, puff('minecraft:portal', 0.6, 0.4, 30, 0.6))), 44),
      (M(rig(0, 1.0), pose(0, 'cast'), say(0, "Call me when there's hexing to do."), cmd(0, snd('entity.witch.celebrate', 0.6, 1.4)),
         [b for t in range(6, 28, 2) for b in cmd(t, column('minecraft:portal', 2.2, 6, 0.3), puff('minecraft:reverse_portal', 1.0, 0.5, 4, 0.05))], cmd(6, snd('block.portal.ambient', 0.5, 1.6)),
         pose(10, 'idle'), rig(10, 1.0), rig(28, 0.0, 0.0, 0, 0, 'in', -1.4), cmd(28, snd('entity.enderman.teleport', 0.8, 1.3), burst(HEX, 1.0, 14, 0.2))), 28))


# ---- Pearlman, off the clock: strolls up, tips his hat to a bell and a glint of pearl, and looks you over like a fine piece; (he can't
#      be knocked out); tips his hat again and hops - and is gone in a gleam, like a pearl catching the light.
PEARL_D = dust('#eef6ff', 1.2)
style('pearl',
      (M(rig(0, 1.0, 0, 0, 0, dz=-3.0), cycle(0, 16, ['walk_a', 'walk_up', 'walk_b', 'walk_up'], 4), rig(16, 1.0, 0, 0, 0, 'out', 0.0),
         pose(16, 'tip_up'), pose(20, 'tip'), cmd(20, snd('block.note_block.bell', 0.8, 1.6), puff('minecraft:end_rod', 2.0, 0.2, 4, 0.02), burst(PEARL_D, 1.6, 8, 0.1)),
         pose(28, 'look_l'), pose(32, 'look_r'), pose(36, 'appraise'), cmd(36, snd('entity.parrot.ambient', 0.6, 0.8)), pose(42, 'happy'), face(42, 'happy'), pose(50, 'idle_a'), rig(52, 1.0)), 52),
      None,
      (M(rig(0, 1.0), pose(0, 'tip_up'), say(0, "I'm off! Call if you need an appraisal."), pose(4, 'tip'), cmd(4, snd('block.note_block.bell', 0.8, 1.2)),
         pose(12, 'jump'), rig(16, 1.15, 0.6, 0, 0, 'out'), rig(22, 0.0, 0.9, 0, 0, 'in'), cmd(22, snd('block.amethyst_block.chime', 1.0, 1.8), burst(PEARL_D, 1.2, 16, 0.2), puff('minecraft:end_rod', 1.2, 0.3, 10, 0.08), puff('minecraft:glow', 1.2, 0.4, 8, 0.02))), 22))


def default(W, col):
    """(only until a follower's own are written) a plain grow, a fall and a fade - never shipped: life.check fails on it"""
    return {'arrive': (flatten(rig(0, 0.0), rig(10, 1.0, ease='back'), cmd(0, puff(dust(col), 1.0, 0.4, 12)), pose(0, 'idle_a')), 12),
            'faint': (flatten(rig(0, 1.0), rig(16, 0.0, -0.3, 40, ease='in'), pose(0, 'idle_a'), cmd(16, puff(dust(col), 0.6, 0.4, 16))), 16),
            'home': (flatten(rig(0, 1.0), rig(14, 0.0, 1.0, ease='in'), pose(0, 'idle_a'), cmd(14, puff(dust(col), 1.2, 0.4, 16))), 14)}


def of(W, col):
    return STYLE.get(W) or default(W, col)


# ---- The Frog with Mustache: a knight of the swamp. Drops in from a great leap into a splash of pond, lands in a crouch and
#      salutes; knocked flat on his back, legs kicking at the air, he sinks into a puddle of lily pads; sent home, he hops off in
#      three bounds and a last great leap, gone in a burst of pond water.
FG, FG2 = '#6ac850', '#b8f0a0'
style('frog',
      (M(rig(0, 0.0, 4.0), pose(0, 'air'), cmd(0, snd('entity.frog.long_jump', 0.9, 0.9)), spread(0, 6, dust(FG, 1.1), 0.3, 1.3),
         rig(4, 1.0, 3.6, 0, 180, 'out'), rig(13, 1.0, 0.0, 0, 360, 'in'), pose(9, 'hop2'),
         pose(13, 'hop0'), cmd(13, snd('entity.player.splash', 0.7, 1.5), snd('entity.frog.step', 1.0, 0.8), burst('minecraft:splash', 0.2, 16, 0.25, 0.3),
                                 ring(blk('lily_pad'), 0.1, 1.1, 10), ring(dust(FG2, 1.0), 0.05, 1.4, 16)),
         rig(16, 1.0, -0.05), rig(20, 1.0), pose(18, 'sit'), cmd(20, snd('item.armor.equip_chain', 0.8, 1.2)),
         pose(24, 'hop1'), rig(24, 1.0, 0.25, 0, 0, 'out'), rig(28, 1.0, 0.0, ease='in'), cmd(26, snd('entity.frog.ambient', 1.0, 1.2)),
         pose(28, 'idle0'), rig(32, 1.0)), 32),
      (M(rig(0, 1.0), pose(0, 'hop0'), cmd(0, snd('entity.frog.hurt', 1.0, 0.8), puff('minecraft:splash', 0.6, 0.3, 10)),
         wobble(0, 10, 2, 12.0), pose(10, 'hop1'), rig(14, 1.0, 0.25, -90, 0, 'out'), cmd(14, snd('entity.frog.death', 0.9, 1.0)),
         cycle(14, 34, ['swim1', 'swim2', 'swim1', 'swim3'], 4), rig(34, 1.0, 0.2, -90),
         pose(34, 'idle0'), cmd(34, snd('block.lily_pad.place', 0.8, 0.8)), spread(34, 46, blk('lily_pad'), 0.3, 1.3),
         rig(50, 0.0, -0.3, -90, 0, 'in'), cmd(40, puff('minecraft:bubble_pop', 0.2, 0.5, 14)), spread(46, 50, 'minecraft:splash', 0.6, 1.4),
         cmd(50, snd('entity.player.splash.high_speed', 0.5, 1.6), puff(dust(FG, 1.2), 0.2, 0.5, 12))), 50),
      (M(rig(0, 1.0), pose(0, 'sit'), say(0, "To my hut, then! Ribbit - call me if there's a dragon to see to."), cmd(0, snd('entity.frog.ambient', 1.0, 1.0)),
         pose(8, 'hop0'), cycle(10, 34, ['hop1', 'hop2', 'hop3', 'hop0'], 2), hops(10, 3, 8, 0.6, 0.0, 3.6),
         cmd(10, snd('entity.frog.step', 0.8, 1.1), ring('minecraft:splash', 0.1, 0.5, 8)), cmd(18, snd('entity.frog.step', 0.8, 1.2)), cmd(26, snd('entity.frog.step', 0.8, 1.3)),
         pose(34, 'hop1'), cmd(34, snd('entity.frog.long_jump', 1.0, 1.1)), rig(44, 0.0, 3.2, -30, 0, 'out', 6.0), pose(38, 'air'),
         shift(6.0, cmd(44, burst('minecraft:splash', 3.4, 18, 0.3, 0.2), puff(dust(FG2, 1.1), 3.4, 0.4, 14)))), 44))


# ---- Donado: Specimen 042, a pup who broke out of an alien pen. Tumbles out of a little tear in the air and dashes to your
#      side; knocked out, he wobbles, flops down with stars round his head and is gone in tufts of fur; sent home, he chases
#      his tail a round or two and zooms off, a dust trail behind him.
DN, DN2 = '#e8d29a', '#8af0e8'
style('donado',
      (M(rig(0, 0.0, 0.6, 0, 0, 'lin', -4.0), pose(0, 'jump'), shift(-4.0, cmd(0, snd('block.beacon.power_select', 0.6, 1.8), ring(dust(DN2, 1.2), 0.9, 0.5, 14))),
         shift(-4.0, spiral(0, 6, 'minecraft:reverse_portal', 0.4, 1.4, 0.6, 1.5, 3, 0.2)), shift(-4.0, cmd(6, ring(dust(DN2, 1.4), 0.9, 0.8, 18), snd('entity.wolf.ambient', 1.0, 1.4))),
         rig(7, 1.0, 0.6, 0, 0, 'back', -4.0), rig(10, 1.0, 0.0, 0, 0, 'in', -3.6), cycle(10, 24, ['run0', 'run1', 'run2', 'run3'], 2),
         rig(22, 1.0, 0.0, -8, 0, 'lin', -0.3), *[shift(-3.6 + 3.3 * (t - 10) / 12, cmd(t, puff('minecraft:cloud', 0.1, 0.15, 2, 0.01))) for t in range(12, 22, 3)],
         cmd(22, snd('block.gravel.step', 0.8, 1.2), puff(blk('dirt'), 0.1, 0.3, 10)), rig(25, 1.0), pose(24, 'sit'),
         cmd(26, snd('entity.wolf.ambient', 1.0, 1.6)), pose(30, 'idle1'), rig(32, 1.0)), 32),
      (M(rig(0, 1.0), pose(0, 'jump'), cmd(0, snd('entity.wolf.hurt', 1.0, 1.3)), wobble(0, 12, 3, 10.0), pose(6, 'walk1'),
         pose(12, 'sit'), rig(16, 1.0, -0.05), cmd(14, snd('entity.wolf.whine', 1.0, 1.2)),
         *[cmd(t, ring('minecraft:crit', 1.1, 0.35, 6, a0=t * 0.5)) for t in range(16, 36, 2)],
         rig(26, 1.0, -0.1, 70, 0, 'io'), cmd(26, snd('block.chain.place', 0.6, 1.6), puff(blk('dirt'), 0.1, 0.4, 6)),
         rig(40, 1.0, -0.1, 70), cmd(38, snd('entity.wolf.whine', 0.8, 0.9)),
         rig(50, 0.0, -0.1, 70, 0, 'in'), cmd(44, puff(blk('white_wool'), 0.4, 0.3, 14), puff(dust(DN, 1.0), 0.4, 0.4, 10)),
         cmd(50, puff('minecraft:poof', 0.3, 0.2, 8, 0.02))), 50),
      (M(rig(0, 1.0), pose(0, 'sit'), say(0, "Woof! (Donado's tail goes like a propeller. He's off home - a snack is surely waiting.)"),
         cmd(0, snd('entity.wolf.ambient', 1.0, 1.4)), pose(6, 'jump'), rig(8, 1.0, 0.2, 0, 0, 'out'), rig(10, 1.0),
         cycle(10, 30, ['run0', 'run1', 'run2', 'run3'], 2), rig(30, 1.0, 0.0, 0, 720, 'io'),
         *[cmd(t, ring('minecraft:cloud', 0.1, 0.6, 4, a0=t)) for t in range(12, 30, 3)], cmd(30, snd('entity.wolf.ambient', 1.0, 1.7)),
         cycle(30, 46, ['run0', 'run1', 'run2', 'run3'], 2), rig(46, 0.0, 0.0, -6, 720, 'in', 9.0),
         *[shift(9.0 * ((t - 30) / 16) ** 2, cmd(t, puff('minecraft:cloud', 0.1, 0.2, 3, 0.01))) for t in range(32, 46, 2)], cmd(40, snd('entity.wolf.step', 0.8, 1.4))), 46))


# ---- Zib: the alien trooper. Beamed down in a tractor beam, spinning, and lands scanning the area over his blaster; shot down,
#      his suit sparks, he goes over backwards, his distress beacon blinks red - and his ship pulls him out in a flash; sent
#      home, a salute and the beam takes him up.
ZB, ZB2, ZRED = '#3ad8c8', '#c8fff4', '#ff4040'
style('zib',
      (M(rig(0, 0.3, 6.0), pose(0, 'jump'), cmd(0, snd('block.beacon.activate', 1.0, 1.6), column('minecraft:end_rod', 7.0, 12, 0.08)),
         *[cmd(t, column(dust(ZB, 1.3), 7.0, 8, 0.25), ring(dust(ZB2, 1.0), 0.05, 0.7, 10, a0=t * 0.3)) for t in range(0, 18, 3)],
         rig(16, 1.0, 0.0, 0, 720, 'out'), cmd(16, snd('block.beacon.power_select', 0.8, 1.8), burst(dust(ZB, 1.2), 0.2, 14, 0.12), ring('minecraft:end_rod', 0.1, 0.9, 12)),
         pose(16, 'aim'), rig(20, 1.0, 0.0, 0, 735), rig(24, 1.0, 0.0, 0, 705, 'io'), rig(28, 1.0, 0.0, 0, 720, 'io'),
         cmd(20, snd('block.note_block.bit', 0.6, 1.6)), cmd(24, snd('block.note_block.bit', 0.6, 1.9)),
         pose(30, 'idle0'), rig(32, 1.0, 0.0, 0, 720)), 32),
      (M(rig(0, 1.0), pose(0, 'charge'), cmd(0, snd('block.respawn_anchor.deplete', 0.8, 1.6), puff('minecraft:electric_spark', 0.8, 0.3, 14, 0.2)),
         wobble(0, 10, 2, 9.0), cmd(6, puff('minecraft:electric_spark', 1.0, 0.3, 10, 0.2), snd('block.beacon.deactivate', 0.6, 1.8)),
         pose(10, 'jump'), rig(18, 1.0, 0.15, -80, 0, 'in'), cmd(18, snd('entity.player.hurt', 0.6, 1.6), puff(blk('gravel'), 0.1, 0.4, 8)),
         *[cmd(t, puff(dust(ZRED, 1.4), 0.5, 0.05, 4, 0.0), snd('block.note_block.bit', 0.7, 0.6)) for t in range(22, 42, 6)],
         rig(42, 1.0, 0.15, -80), cmd(42, column('minecraft:end_rod', 6.0, 10, 0.1), snd('block.beacon.activate', 0.8, 2.0)),
         rig(48, 0.0, 1.2, -80, 0, 'in'), cmd(48, burst('minecraft:end_rod', 0.5, 16, 0.2, 0.1), puff(dust(ZB2, 1.5), 0.5, 0.3, 12))), 48),
      (M(rig(0, 1.0), pose(0, 'aim'), say(0, 'Beaming up. Call if you need me!'), cmd(0, snd('block.note_block.bit', 0.7, 1.4)),
         pose(8, 'idle0'), cmd(8, snd('block.beacon.activate', 1.0, 1.4), ring(dust(ZB, 1.2), 0.05, 0.8, 14)),
         *[cmd(t, column(dust(ZB, 1.3), 7.0, 8, 0.25)) for t in range(8, 36, 3)], cmd(12, column('minecraft:end_rod', 7.0, 12, 0.08)),
         pose(14, 'jump'), rig(14, 1.0), rig(36, 0.0, 6.5, 0, 720, 'in'),
         cmd(36, snd('block.beacon.deactivate', 0.8, 1.8), *[f'execute positioned ~ ~6.5 ~ run {l}' for l in burst('minecraft:end_rod', 0.0, 12, 0.15)])), 36))


# ---- KillerWatt: the storm-beast of the Spark. Comes down as a lightning strike - a flash, and he's crouched in the scorch,
#      rises crackling and slams the ground; shorted out, he sputters, his glow drains grey and he falls on his face, his
#      charge running out into the ground; sent home, he gathers his charge in a spiral and is gone up as a bolt.
KW, KW2, KWG = '#74d462', '#e8ffd0', '#6a6a6a'
FLASH = 'minecraft:flash{color:[0.75,1.0,0.6,1.0]}'
style('kw',
      (M(rig(0, 0.0), pose(0, 'crouch'), cmd(0, snd('entity.lightning_bolt.thunder', 0.4, 1.6), column('minecraft:electric_spark', 9.0, 14, 0.15, 1.0)),
         rig(2, 1.0, 0.0, ease='step'), cmd(2, snd('entity.lightning_bolt.impact', 0.8, 1.4), f'particle {FLASH} ~ ~1 ~ 0 0 0 0 1',
                                         ring('minecraft:large_smoke', 0.1, 1.0, 10), ring(dust(KWG, 1.6), 0.05, 1.2, 16)),
         *[cmd(t, zig('minecraft:electric_spark', 0.3, 2.4, 0.9, 5, t)) for t in range(4, 16, 3)],
         pose(10, 'roar'), rig(10, 1.0), rig(16, 1.0, 0.15, -6, 0, 'out'), cmd(12, snd('entity.ravager.roar', 0.5, 1.6)),
         pose(18, 'slam_up'), pose(22, 'slam_dn'), rig(22, 1.0, 0.0, 8, 0, 'in'),
         cmd(22, snd('entity.generic.explode', 0.4, 1.8), burst('minecraft:electric_spark', 0.2, 18, 0.5)), spread(22, 30, dust(KW, 1.3), 0.4, 2.0),
         pose(28, 'idle_a'), rig(32, 1.0)), 32),
      (M(rig(0, 1.0), pose(0, 'flinch'), cmd(0, snd('block.respawn_anchor.deplete', 0.9, 1.4), puff('minecraft:electric_spark', 1.4, 0.4, 16, 0.3)),
         *[cmd(t, puff('minecraft:electric_spark', 1.6, 0.5, 5, 0.2), snd('block.redstone_torch.burnout', 0.4, 1.0 + t / 40)) for t in range(4, 24, 5)],
         pose(8, 'crouch'), rig(14, 1.0, -0.1, ease='io'), cmd(14, rise(fade(KW, KWG, 1.2), 0.6, 10, 0.03)),
         rig(30, 1.0, -0.1, 85, 0, 'in'), pose(26, 'fall'), cmd(30, snd('entity.iron_golem.death', 0.6, 1.4), puff(blk('stone'), 0.2, 0.8, 14)),
         spread(30, 42, 'minecraft:electric_spark', 0.6, 2.6), cmd(36, puff('minecraft:large_smoke', 0.4, 0.8, 10, 0.01)),
         rig(48, 0.0, -0.6, 85, 0, 'in'), cmd(48, snd('block.fire.extinguish', 0.6, 1.4), puff(dust(KWG, 1.4), 0.3, 0.8, 14))), 48),
      (M(rig(0, 1.0), pose(0, 'call'), say(0, 'KillerWatt goes home. (The air smells of rain.)'), cmd(0, snd('entity.ravager.ambient', 0.6, 1.6)),
         pose(8, 'charge'), spiral(8, 30, 'minecraft:electric_spark', 0.2, 2.6, 2.2, 3.0, 3, 0.3), cmd(8, snd('block.beacon.power_select', 0.7, 0.6)),
         *[cmd(t, snd('block.redstone_torch.burnout', 0.3, 1.2 + t / 40)) for t in range(12, 30, 6)],
         rig(26, 1.0, 0.1, ease='io'), rig(30, 0.9, 0.2), pose(30, 'roar'),
         rig(34, 0.0, 8.0, 0, 0, 'in'), cmd(30, snd('entity.lightning_bolt.thunder', 0.5, 1.8), f'particle {FLASH} ~ ~1.5 ~ 0 0 0 0 1',
                                         column('minecraft:electric_spark', 10.0, 16, 0.12), column(dust(KW2, 1.4), 10.0, 12, 0.1))), 34))


# ---- Wilfrey, the Kind Lord: the knight of the Hollow Keep, a wither skeleton who chose kindness. Rises out of the earth as
#      from his grave, soul-fire ringing him and a bell tolling; struck down, he staggers, sinks to a knee and crumbles to bone
#      and ash, his soul slipping free; sent home, he bows, turns away and fades upward into ash and soul-light.
WL, WL2 = '#f4f4f4', '#7fd8e8'
style('wil',
      (M(rig(0, 1.0, -2.4), cmd(0, snd('block.bell.resonate', 0.9, 0.7), ring('minecraft:soul_fire_flame', 0.1, 1.0, 14), puff(blk('soul_soil'), 0.1, 0.6, 16)),
         spread(0, 16, dust(WL2, 1.1), 0.4, 1.6), *[cmd(t, puff(blk('soul_soil'), 0.1, 0.4, 6), rise('minecraft:soul', 0.3, 3, 0.05, 0.5)) for t in range(2, 24, 4)],
         cmd(10, snd('block.bell.use', 0.8, 0.6)), rig(26, 1.0, 0.0, 0, 0, 'out'), cmd(26, snd('item.armor.equip_netherite', 1.0, 0.8), ring('minecraft:white_ash', 1.2, 0.8, 12)),
         rig(30, 1.0, -0.12, ease='io'), rig(36, 1.0, 0.0, ease='io'), cmd(36, snd('block.amethyst_block.resonate', 0.6, 0.8)), rig(38, 1.0)), 38),
      (M(rig(0, 1.0), cmd(0, snd('entity.wither_skeleton.hurt', 1.0, 0.7)), wobble(0, 12, 3, 10.0),
         rig(18, 0.92, -0.45, 0, 0, 'in'), cmd(18, snd('entity.skeleton.step', 0.8, 0.6), puff(blk('soul_soil'), 0.1, 0.4, 8)),
         rig(30, 0.92, -0.45), cmd(28, snd('entity.wither_skeleton.death', 0.7, 0.8)),
         rig(44, 0.0625, -0.3, 0, 0, 'in'), *[cmd(t, puff(itm('bone'), 0.8, 0.4, 4, 0.08), puff('minecraft:white_ash', 1.0, 0.5, 12)) for t in range(30, 44, 3)],
         cmd(36, rise('minecraft:soul', 0.8, 8, 0.06, 0.3)), cmd(44, snd('block.bone_block.break', 0.9, 0.7), puff(dust(WL, 1.2), 0.3, 0.5, 12))), 44),
      (M(rig(0, 1.0), say(0, 'Rest well, friend. Call, and I will come.'), cmd(0, snd('block.bell.resonate', 0.7, 1.1)),
         rig(6, 1.0, -0.15, ease='io'), rig(12, 1.0, 0.0, ease='io'), rig(22, 1.0, 0.0, 0, 180, 'io'),
         cmd(22, snd('item.armor.equip_netherite', 0.7, 0.9)), spiral(22, 44, 'minecraft:soul', 0.2, 2.6, 0.7, 2.0, 2),
         *[cmd(t, puff('minecraft:white_ash', 1.2, 0.5, 14)) for t in range(24, 44, 4)],
         rig(44, 0.0625, 1.6, 0, 180, 'in', 1.0), cmd(44, snd('block.amethyst_block.chime', 0.8, 0.7), puff('minecraft:end_rod', 2.4, 0.3, 10, 0.02))), 44))


# =================================================================================================== IDLE FIDGETS (3.2l)
# The older followers, standing about by you, now and then do something (life._fidgets plays them like a short arrival on
# themselves): each looks about, and each has a little thing of its own - who it is, in its own poses, sounds and particles.
# (rigpet's followers have theirs in fidget.py.)
def fidgets(W, *moments):
    STYLE[W]['fidgets'] = list(moments)


def look(rest, a=28):
    """a look round: turned one way, a blink, the other way, a blink, and back"""
    return (M(rig(0, 1.0), pose(0, rest) if rest else [], rig(8, 1.0, 0, 0, a, 'io'), face(9, 'blink'), rig(18, 1.0, 0, 0, a), rig(28, 1.0, 0, 0, -a, 'io'),
              face(29, 'blink'), rig(36, 1.0, 0, 0, -a), rig(44, 1.0, 0, 0, 0, 'io')), 44)


# Apophiss: tastes the air - a slither in place, the tongue's hiss, a wisp of black fire
fidgets('apo', look('idle_a', 22),
        (M(rig(0, 1.0), cycle(0, 24, ['slither_a', 'slither_b'], 6), wobble(0, 24, 6, 7.0), cmd(2, snd('entity.cat.hiss', 0.35, 1.7)),
           cmd(12, puff('minecraft:soul_fire_flame', 0.6, 0.25, 4, 0.01), snd('entity.cat.hiss', 0.3, 1.9)), pose(26, 'idle_a'), rig(30, 1.0)), 30))
# Sir Tullius: stands his watch - on guard, sea-water dripping off his plate, the ship's bell far off
fidgets('tul', look('idle_a', 20),
        (M(rig(0, 1.0), pose(0, 'guard'), cmd(0, snd('block.bell.resonate', 0.25, 0.6), rain('minecraft:dripping_water', 1.6, 0.4, 6)),
           cmd(14, rain('minecraft:dripping_water', 1.6, 0.4, 6)), pose(28, 'idle_a'), rig(34, 1.0)), 34))
# Fishy: a little wave of his fins and a stream of bubbles
fidgets('fishy', look('idle_a', 24),
        (M(rig(0, 1.0), cycle(0, 18, ['wave_a', 'wave_b'], 4), face(0, 'happy'), cmd(0, snd('entity.fish.swim', 0.5, 1.4)),
           cmd(4, rise('minecraft:bubble_pop', 0.8, 5, 0.05, 0.25)), cmd(12, rise('minecraft:bubble_pop', 0.8, 5, 0.05, 0.25)), pose(18, 'idle_a'), rig(22, 1.0)), 22))
# King Omega: settles his monocle; a soul slips out and drifts round him
fidgets('omega', look('idle_a', 20),
        (M(rig(0, 1.0), pose(0, 'monocle'), cmd(4, snd('block.amethyst_block.chime', 0.5, 1.8), puff('minecraft:end_rod', 2.8, 0.05, 1, 0)),
           rig(10, 1.0, 0.1, ease='io'), spiral(10, 28, 'minecraft:soul', 0.4, 2.2, 0.8, 1.0, 3, 0.8), rig(28, 1.0, 0.0, ease='io'), pose(30, 'idle_a'), rig(34, 1.0)), 34))
# Ashur: can't keep still - her fire flares up round her fists, a pop of lava
fidgets('ashur', look('idle', 26),
        (M(rig(0, 1.0), pose(0, 'crouch'), pose(6, 'erupt'), cmd(6, snd('block.lava.pop', 0.6, 1.2), puff('minecraft:flame', 1.0, 0.3, 10, 0.03), puff('minecraft:lava', 0.8, 0.2, 2, 0)),
           rig(6, 1.0, 0.2, ease='out'), rig(12, 1.0, 0.0, ease='in'), cmd(14, rise('minecraft:smoke', 1.2, 5, 0.04, 0.3)), pose(20, 'idle'), rig(24, 1.0)), 24))
# The Chef: stirs his pot, tastes - magnifique
fidgets('chef', look('idle_a', 22),
        (M(rig(0, 1.0), cycle(0, 18, ['stir_a', 'stir_b'], 4), cmd(0, snd('block.brewing_stand.brew', 0.4, 1.4)), cmd(6, rise('minecraft:poof', 1.0, 4, 0.03, 0.2)),
           pose(18, 'taste'), cmd(20, snd('entity.generic.drink', 0.5, 1.3)), face(22, 'happy'), cmd(24, puff('minecraft:happy_villager', 1.8, 0.25, 4, 0)),
           pose(32, 'idle_a'), rig(36, 1.0)), 36))
# The Neighbor: conducts a bar to a tune only he hears
fidgets('neighbor', look('idle_a', 22),
        (M(rig(0, 1.0), cycle(0, 24, ['conduct_a', 'conduct_b'], 4), face(0, 'happy'),
           [b for i, t in enumerate(range(0, 24, 4)) for b in cmd(t, snd('block.note_block.harp', 0.4, (0.7, 0.9, 1.06, 1.19, 1.06, 0.9)[i]), puff('minecraft:note', 2.0, 0.4, 1, 0.5))],
           pose(24, 'idle_a'), rig(28, 1.0)), 28))
# Dennis: a practice swing of his wrench, and a spark off the ground
fidgets('dennis', look('idle_a', 20),
        (M(rig(0, 1.0), pose(0, 'swing_back'), pose(8, 'swing'), cmd(10, snd('block.anvil.land', 0.25, 1.6), puff('minecraft:crit', 0.2, 0.3, 6, 0.1), puff(itm('gold_nugget'), 0.2, 0.2, 3, 0.08)),
           pose(18, 'idle_a'), rig(22, 1.0)), 22))
# Pistachio: lifts his cloche a crack to check on the dish - a puff of steam - and a little bow
fidgets('pistachio', look('idle_a', 20),
        (M(rig(0, 1.0), pose(0, 'lid_up'), cmd(2, snd('block.note_block.bell', 0.4, 1.8), rise('minecraft:cloud', 1.2, 4, 0.03, 0.2)), pose(14, 'serve'),
           pose(22, 'bow'), pose(32, 'idle_a'), rig(36, 1.0)), 36))
# Emma: a happy little hop, humming, cherry petals
fidgets('emma', look('idle_a', 24),
        (M(rig(0, 1.0), pose(0, 'idle_hop'), face(0, 'happy'), hops(0, 2, 8, 0.3), cmd(0, snd('block.note_block.chime', 0.4, 1.4)),
           cmd(8, snd('block.note_block.chime', 0.4, 1.6), puff('minecraft:cherry_leaves', 1.4, 0.4, 5, 0)), pose(16, 'wave_a'), pose(22, 'wave_b'), pose(28, 'idle_a'), rig(30, 1.0)), 30))
# ---- 3.4u, the owner: "take Emma's intro and exit animations into consideration for if she has her ethereal form active. it
#      should probably play differently. if she exits in her wraithfire form, her summoning animation plays with her in her dress,
#      but she immediately transitions, and it looks wonky. i'd have her wait to transition until the animation is done. and the
#      transition animation should be cool!"
#  RISE (her Wraithfire Form coming back once her entrance is over - p127's second, life/emma/rise): soul fire coils up round
#  her, she lifts and turns once, and at the top a flash - she's ethereal, wings opening - then she settles, hovering.
#  HOME_E (going home in her form, ethereal or Wraithfire): a wave, then up on her wings in a spiral of light, turning faster,
#  and gone in a burst of prismatic light and petals (soul fire too, in Wraithfire).
EM_ETH, EM_SOUL = '#e8d8ff', '#5ae0ff'
EM_HOST = '@e[type=minecraft:cat,tag=bm.emmapet,tag=bm.lfh,distance=..8]'
EM_WF = 'execute if entity @a[tag=bm.lfo,scores={bm.emwf=1,bm.emst=1}] run '      # (her owner has her Wraithfire on)
EM_NWF = 'execute unless entity @a[tag=bm.lfo,scores={bm.emwf=1,bm.emst=1}] run '
STYLE['emma']['extra'] = {'rise': (M(
    rig(0, 1.0), pose(0, 'cast'), face(0, 'happy'),
    cmd(0, snd('block.respawn_anchor.charge', 0.7, 1.3), snd('particle.soul_escape', 1.0, 0.8), ring('minecraft:soul_fire_flame', 0.1, 1.2, 14)),
    spiral(0, 16, 'minecraft:soul_fire_flame', 0.0, 2.6, 1.1, 2.0, 2, 0.3), spiral(2, 16, dust(EM_SOUL, 1.1), 0.0, 2.4, 0.8, 2.0, 2, 0.2),
    [b for t in (4, 8, 12) for b in cmd(t, snd('block.amethyst_block.chime', 0.6, 0.9 + t / 20))],
    rig(16, 1.0, 1.1, 0, 360, 'io'), pose(14, 'hover_0'),
    cmd(16, f'execute as {EM_HOST} if score @s bm.pid = #me bm.pid at @s run function bm:p57/ascend',
        'particle minecraft:flash{color:[0.6,0.95,1.0,1.0]} ~ ~2.0 ~ 0 0 0 0 1', burst('minecraft:end_rod', 2.0, 20, 0.16, 0.1),
        burst('minecraft:soul_fire_flame', 1.8, 16, 0.12), snd('entity.illusioner.cast_spell', 0.8, 1.3), snd('block.beacon.power_select', 0.7, 1.6)),
    spread(16, 26, dust(EM_SOUL, 1.3), 0.4, 2.2, 0.1, 16), cycle(16, 34, [f'hover_{i}' for i in range(0, 16, 2)], 2),
    cmd(24, rise('minecraft:soul', 0.6, 8, 0.04), puff(PETAL, 1.4, 0.6, 10, 0.02)),
    rig(36, 1.0, 0.0, 0, 360, 'io')), 36)}
STYLE['emma']['home_e_if'] = 'if score @s bm.eme matches 1..'
STYLE['emma']['home_e'] = (M(
    rig(0, 1.0), cycle(0, 10, ['wave_a', 'wave_b'], 3), face(0, 'happy'), say(0, 'I\'ll keep shining for you! Call me back soon~'),
    cmd(0, snd('block.amethyst_block.chime', 0.7, 1.5)),
    pose(10, 'hover_0'), rig(12, 1.0, 0.3, 0, 0, 'out'), cycle(12, 34, [f'hover_{i}' for i in range(16)], 1),
    cmd(12, snd('block.beacon.power_select', 0.6, 1.8), ring(dust(EM_ETH, 1.2), 0.1, 1.0, 14)),
    spiral(12, 32, 'minecraft:end_rod', 0.2, 3.6, 0.9, 3.0, 2, 0.3), spiral(14, 32, PETAL, 0.2, 3.4, 1.1, 2.5, 3, 0.5),
    [b for t in range(14, 32, 3) for b in cmd(t, EM_WF + puff('minecraft:soul_fire_flame', 0.4 + (t - 12) / 6, 0.3, 3, 0.01))],
    rig(32, 1.0, 3.2, 0, 720, 'in'),
    cmd(32, 'particle minecraft:flash{color:[1.0,0.9,1.0,1.0]} ~ ~3.6 ~ 0 0 0 0 1', burst('minecraft:end_rod', 3.6, 28, 0.2, 0.1),
        rain(PETAL, 4.0, 1.2, 24), [EM_WF + l for l in burst('minecraft:soul_fire_flame', 3.6, 20, 0.16)], [EM_NWF + l for l in burst(dust(EM_ETH, 1.4), 3.6, 20, 0.18)],
        snd('entity.firework_rocket.twinkle', 1.0, 1.2), snd('block.amethyst_block.break', 0.8, 1.6), snd('block.beacon.deactivate', 0.6, 1.8)),
    rig(33, 0.0, 3.2, 0, 720, 'step')), 33)
# Celi: taps her foot - what's taking you so long - and huffs, frost on her breath
fidgets('celi', look('idle', 26),
        (M(rig(0, 1.0), cycle(0, 20, ['tap', 'idle'], 4), face(0, 'tsk'), [b for t in range(0, 20, 8) for b in cmd(t, snd('block.snow.step', 0.5, 1.4))],
           pose(20, 'huff'), face(20, 'huff'), cmd(21, puff('minecraft:snowflake', 1.6, 0.15, 6, 0.02), snd('entity.polar_bear.ambient_baby', 0.25, 1.6)), pose(30, 'idle'), rig(34, 1.0)), 34))
# Leo: plants his trident and stands guard a moment, the surf at his feet
fidgets('leo', look('idle_a', 20),
        (M(rig(0, 1.0), pose(0, 'guard'), cmd(0, snd('item.trident.hit_ground', 0.4, 1.2), ring('minecraft:splash', 0.1, 0.8, 10)), pose(18, 'salute'), face(18, 'smile'),
           pose(30, 'idle_a'), rig(34, 1.0)), 34))
# Democratus: a lazy whirl of his scythe, green sparks off the blade
fidgets('demo', look('idle_a', 20),
        (M(rig(0, 1.0), pose(0, 'swing_back'), pose(6, 'spin'), rig(6, 1.0), rig(18, 1.0, 0, 0, 360, 'io'), cmd(8, snd('entity.player.attack.sweep', 0.35, 0.8), burst(dust('#7aff6a', 0.9), 1.2, 10, 0.15)),
           cmd(14, puff('minecraft:electric_spark', 1.4, 0.4, 6, 0.1)), pose(18, 'idle_a'), rig(22, 1.0, 0, 0, 360)), 22))
# Cecil: a giggle, and a little hex flicked off his fingers just to see it fizz
fidgets('cecil', look('idle', 20),
        (M(rig(0, 1.0), pose(0, 'cast'), face(0, 'sly'), cmd(4, snd('entity.witch.celebrate', 0.35, 1.5), puff('minecraft:witch', 1.4, 0.25, 8, 0.02)),
           cmd(10, puff(dust('#b070ff', 0.8), 1.6, 0.3, 6, 0.02)), pose(16, 'idle_b'), face(16, 'roll'), pose(26, 'idle'), rig(30, 1.0)), 30))
# Pearlman: looks you over like a fine piece, left, right - and a glint off his loupe
fidgets('pearl', look('idle_a', 18),
        (M(rig(0, 1.0), pose(0, 'look_l'), pose(8, 'look_r'), pose(16, 'appraise'), cmd(18, snd('block.amethyst_block.chime', 0.5, 1.9), puff('minecraft:end_rod', 1.6, 0.1, 2, 0.01), puff(PEARL_D, 1.5, 0.2, 4, 0)),
           pose(28, 'tip'), pose(34, 'idle_a'), rig(38, 1.0)), 38))
# The Frog with Mustache: a croak, and a little hop on the spot
fidgets('frog', look('idle0', 24),
        (M(rig(0, 1.0), pose(0, 'idle0'), cmd(0, snd('entity.frog.ambient', 0.7, 0.9)), pose(6, 'hop1'), rig(10, 1.0, 0.4, ease='out'), pose(10, 'hop2'),
           rig(14, 1.0, 0.0, ease='in'), pose(14, 'hop0'), cmd(14, snd('entity.frog.step', 0.6, 1.0), ring('minecraft:splash', 0.1, 0.6, 8)), pose(20, 'idle0'), rig(24, 1.0)), 24))
# Donado: chases his own tail - a little spin, then sits up pleased
fidgets('donado', look('idle1', 26),
        (M(rig(0, 1.0), cycle(0, 20, ['run0', 'run1', 'run2', 'run3'], 2), rig(20, 1.0, 0, 0, 360, 'io'), cmd(0, snd('entity.wolf.pant', 0.4, 1.5)),
           cmd(10, puff(dust(DN2, 0.7), 0.4, 0.3, 5, 0)), pose(20, 'sit'), cmd(22, snd('entity.wolf.ambient', 0.4, 1.6)), pose(32, 'idle1'), rig(34, 1.0, 0, 0, 360)), 34))
# Zib: scans the area over his blaster, a sweep of beacon-light
fidgets('zib', look('idle0', 30),
        (M(rig(0, 1.0), pose(0, 'aim'), rig(8, 1.0, 0, 0, 35, 'io'), rig(20, 1.0, 0, 0, -35, 'io'), cmd(2, snd('block.beacon.ambient', 0.4, 1.8)),
           cmd(8, puff('minecraft:end_rod', 1.2, 0.05, 1, 0)), cmd(20, puff('minecraft:end_rod', 1.2, 0.05, 1, 0)), rig(28, 1.0, 0, 0, 0, 'io'), pose(28, 'idle0'), rig(32, 1.0)), 32))
# KillerWatt: a crackle runs through him - he crouches, sparks jumping between his tendrils
fidgets('kw', look('idle_a', 22),
        (M(rig(0, 1.0), pose(0, 'crouch'), pose(8, 'charge'), cmd(8, snd('block.respawn_anchor.charge', 0.3, 1.8), puff('minecraft:electric_spark', 1.4, 0.5, 10, 0.1)),
           cmd(14, puff('minecraft:electric_spark', 1.8, 0.6, 8, 0.15), snd('entity.bee.loop_aggressive', 0.2, 2.0)), pose(22, 'idle_a'), rig(26, 1.0)), 26))
# Wilfrey: his body is the old knight's own (a wither skeleton): he looks round, and a cold wisp rises off his armour
fidgets('wil', look(None, 26),
        (M(rig(0, 1.0), rig(10, 1.0, 0.0, -6, 0, 'io'), cmd(4, snd('entity.wither_skeleton.ambient', 0.3, 1.2), rise('minecraft:soul', 1.6, 4, 0.03, 0.3)),
           rig(22, 1.0, 0.0, 0, 0, 'io'), cmd(16, puff(dust(WL2, 0.8), 1.8, 0.3, 6, 0)), rig(26, 1.0)), 26))
