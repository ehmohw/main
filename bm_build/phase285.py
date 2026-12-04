"""3.2l: THE LAST FOUR DEATHS - the owner: "work on bosses". Every boss had a staged death (cine.py) but four: the Blood
Moon Monstrosity and the Vorn's three (the Warlord, the Abductor, the Supercharged Overseer - and the Armada's cipher
guardians, which are them renamed). They simply dropped dead, a puff of vanilla smoke under a 400-1200 health fight.

Now each goes its own way, held by the staging kit (frozen, its real health spent, killed at the end as by the player who
brought it down - so its loot, its advancement and its kill all count as before):

  THE MONSTROSITY   its heart slows. Five beats, each further apart and weaker, each one a crimson pulse through it; the
                    Crimson Herald is thrown clear (and fights on, unfrozen); it sinks onto its belly, and at the last
                    beat that doesn't come, bursts. ("Its heart is yours" - the loot's own words.)
  THE WARLORD       recalled. A green beam from the mothership pulls him up off the ground, plasma leaking from his armour;
                    the beam fails, he drops, and the breach in his armour goes off.
  THE ABDUCTOR      loses power. Sparks, a dying whine, and the saucer spirals down, smoking, to crash.
  THE OVERSEER      core breach. Explosions chain over the hull as it lists and sinks, its core pulsing faster and whiter,
                    a beat of silence - and it goes up.

Their bars and health readers read their true health (cine.debuffer / cine/bar); the Vorn bars' top is the boss's own max
without the buffer (bm.cmx), and every bar hides while its boss dies.
"""
import math
import random
import cine as C
from cine import at as _at
from items import T
from nbt import snbt

D = 'bm.cdt'
d = lambda t, *c: _at(D, t, *c)
snd, stack = C.snd, C.stack
F = 'force @a[distance=..96]'
F128 = 'force @a[distance=..128]'


def dust(rgb, sc=1.6):
    return f'minecraft:dust{{color:[{rgb[0]},{rgb[1]},{rgb[2]}],scale:{sc}}}'


def flash(rgb, y=1.0, f=F):
    return f'particle minecraft:flash{{color:[{rgb[0]},{rgb[1]},{rgb[2]},1.0]}} ~ ~{y:g} ~ 0 0 0 0 1 {f}'


def bar_say(G, who, text, col, **kw):
    return f'title {who} actionbar {snbt(T(text, col, **(kw or {"italic": True})))}'


def monstrosity(G):
    RED, DARK = (0.75, 0.05, 0.05), (0.4, 0.0, 0.0)
    sc = 1.45
    die = [*d(1, 'bossbar set bm:monst visible false', flash(RED, 2.0),
              *stack(('entity.ravager.hurt', 2, 0.4), ('entity.ravager.roar', 1.6, 0.4), ('entity.wither.hurt', 0.8, 0.5))),
           *C.shake(D, 1, 8, 1.0),
           # (the Herald is thrown clear - and fights on)
           *d(2, 'execute on passengers run function bm:cine/release_v', 'execute on passengers run ride @s dismount',
              bar_say(G, '@a[distance=..48]', 'The Crimson Herald is thrown clear!', 'red')),
           *d('2..84', f'particle {dust(DARK, 1.4)} ~ ~1.6 ~ 1.2 0.6 1.2 0 3 {F}',
              f'particle minecraft:falling_lava ~ ~1.4 ~ 1 0.4 1 0 1 {F}'),
           *C.jitter(D, 4, 70, 0.06, 53, 3)]
    # five heartbeats, slowing and weakening
    beats = [(8, 1.0, 0.9), (20, 0.85, 0.8), (34, 0.7, 0.72), (50, 0.5, 0.64), (68, 0.32, 0.56)]
    for i, (t, k, p) in enumerate(beats):
        die += [*d(t, snd('entity.warden.heartbeat', 3 * k, p), snd('entity.ravager.step', 1.5 * k, 0.5),
                   flash(RED, 1.6), f'particle minecraft:block{{block_state:"minecraft:redstone_block"}} ~ ~1.5 ~ 1 0.6 1 0 {int(30 * k)} {F}'),
                *d(t, *C.ring(dust(RED, 2.2), 2.2, 20, 0.3)), *d(t + 2, *C.ring(dust(RED, 1.8), 3.6 + 2 * k, 28, 0.3)),
                *C.scale_tween(D, t, t + 2, sc, sc * (1 + 0.06 * k), C.ease_out), *C.scale_tween(D, t + 3, t + 7, sc * (1 + 0.06 * k), sc, C.ease),
                *C.shake(D, t, 4, 0.5 * k)]
    die += d(35, bar_say(G, '@a[distance=..48]', 'Its heart is slowing...', 'dark_red'))
    # down onto its belly, and the beat that never comes
    die += [*C.rise(D, 72, 82, -0.55, C.ease), *d(72, snd('entity.ravager.death', 1.2, 0.5), snd('block.mud.fall', 2, 0.5)),
            *C.scale_tween(D, 74, 86, sc, sc * 0.92, C.ease),
            *d(86, flash(RED, 1.2), f'particle minecraft:block{{block_state:"minecraft:redstone_block"}} ~ ~1.2 ~ 1.6 0.8 1.6 0.2 220 {F}',
               f'particle {dust(RED, 3.0)} ~ ~1.2 ~ 2 1 2 0.2 120 {F}', f'particle minecraft:soul ~ ~1 ~ 1.2 0.8 1.2 0.04 40 {F}',
               *stack(('entity.ravager.death', 2, 0.4), ('entity.warden.death', 1.2, 0.6), ('block.honey_block.break', 2, 0.5)),
               bar_say(G, '@a[distance=..48]', 'Its heart has stopped.', 'dark_red')),
            *d(86, *C.ring(dust(RED, 2.4), 3, 28, 0.2)), *d(88, *C.ring(dust(RED, 2.2), 5, 36, 0.2)), *d(90, *C.ring(dust(DARK, 2.0), 7, 44, 0.2)),
            *C.shake(D, 86, 8, 1.4)]
    C.stage(G, 'monst', 'ravager', 'bm.monstrosity', None, die, None, die_len=92)
    C.gate(G, ['monst/tick'])
    return ['monst/tick']


def warlord(G):
    GRN, PL = (0.45, 1.0, 0.3), (0.7, 1.0, 0.55)
    h = 4.4                                             # (his height at scale 2.2)
    die = [*d(1, 'bossbar set bm:warlord visible false', flash(GRN, 2.2),
              *stack(('item.mace.smash_ground_heavy', 2, 0.5), ('entity.iron_golem.damage', 2, 0.5), ('entity.wither.hurt', 0.8, 0.7)),
              f'particle minecraft:block{{block_state:"minecraft:dirt"}} ~ ~0.3 ~ 2 0.2 2 0.2 80 {F}'),
           *C.shake(D, 1, 8, 1.0), *C.jitter(D, 2, 18, 0.07, 61, 2),
           # (plasma leaking from his armour, the whole way)
           *d('2..86', f'particle {dust(GRN, 1.3)} ~ ~{h * 0.6:.1f} ~ 0.6 {h * 0.35:.1f} 0.6 0 3 {F}',
              f'particle minecraft:electric_spark ~ ~{h * 0.6:.1f} ~ 0.6 {h * 0.35:.1f} 0.6 0.2 2 {F}'),
           # the recall: a beam from above
           *d(12, *stack(('block.beacon.activate', 2.5, 0.7), ('block.end_portal.spawn', 0.6, 1.6)),
              bar_say(G, '@a[distance=..48]', 'The mothership tries to recall its Warlord...', 'green'))]
    for t in range(12, 56, 2):
        die += d(t, *[f'particle {dust(PL, 2.0)} ~ ~{y} ~ 0.35 0.6 0.35 0 3 {F}' for y in range(0, 30, 3)],
                 f'particle minecraft:end_rod ~ ~{h:.1f} ~ 0.5 {h:.1f} 0.5 0.02 4 {F}')
    die += [*C.rise(D, 18, 54, 3.6, C.ease), *[l for t in range(20, 54, 8) for l in d(t, snd('block.beacon.ambient', 2.5, 0.8 + t / 60))],
            # the beam fails - and he drops
            *d(56, *stack(('block.beacon.deactivate', 2.5, 0.6), ('block.glass.break', 1.5, 0.6), ('entity.zombie_villager.cure', 1, 0.5)),
               flash(PL, h)),
            *C.rise(D, 57, 63, -3.6, lambda k: k * k),
            *d(63, f'particle minecraft:explosion ~ ~0.5 ~ 2 0.2 2 0 10 {F}', f'particle minecraft:block{{block_state:"minecraft:dirt"}} ~ ~0.3 ~ 3 0.2 3 0.3 160 {F}',
               *stack(('item.mace.smash_ground_heavy', 2.5, 0.4), ('entity.generic.explode', 1.2, 0.8), ('block.anvil.land', 1, 0.5))),
            *C.shake(D, 63, 10, 1.8),
            # the breach builds
            *C.jitter(D, 66, 86, 0.09, 67, 2),
            *[l for t in range(66, 88, 4) for l in d(t, snd('block.beacon.power_select', 1.6, 0.8 + (t - 66) / 18), flash(GRN, h * 0.6))],
            *d('74..87', f'particle minecraft:end_rod ~ ~{h * 0.5:.1f} ~ 0.4 {h * 0.3:.1f} 0.4 0.15 6 {F}'),
            *d(88, flash((1.0, 1.0, 1.0), h * 0.5), f'particle minecraft:explosion_emitter ~ ~1.5 ~ 0 0 0 0 1 {F}',
               f'particle {dust(GRN, 3.0)} ~ ~{h * 0.5:.1f} ~ 2 2 2 0.3 200 {F}', f'particle minecraft:electric_spark ~ ~{h * 0.5:.1f} ~ 2 2 2 0.6 120 {F}',
               *stack(('entity.generic.explode', 2.5, 0.6), ('entity.warden.sonic_boom', 1.5, 0.8), ('block.beacon.deactivate', 2, 0.5))),
            *d(88, *C.ring(dust(GRN, 2.4), 3, 28, 0.2)), *d(90, *C.ring(dust(GRN, 2.2), 6, 40, 0.2)), *d(92, *C.ring(dust(PL, 2.0), 9, 52, 0.2)),
            *C.shake(D, 88, 10, 2.0)]
    C.stage(G, 'vwar', 'husk', 'bm.vb_warlord', None, die, None, die_len=94)
    return ['p32/boss/warlord_tick']


def abductor(G):
    GRN = (0.5, 1.0, 0.35)
    G.fn('cine/vab/fall', ['execute at @s run rotate @s ~19 ~',
                           'execute at @s on passengers run rotate @s ~ 0',
                           'execute at @s if block ~ ~-1 ~ #minecraft:replaceable if block ~1.5 ~-1 ~ #minecraft:replaceable if block ~-1.5 ~-1 ~ #minecraft:replaceable run tp @s ~ ~-0.38 ~'])
    die = [*d(1, 'bossbar set bm:abductor visible false', flash(GRN, 0),
              *stack(('block.beacon.deactivate', 3, 0.5), ('block.conduit.deactivate', 2, 0.6), ('entity.lightning_bolt.thunder', 1.2, 1.4)),
              bar_say(G, '@a[distance=..64]', 'The Abductor is losing power!', 'green')),
           *C.shake(D, 1, 6, 0.8), *C.jitter(D, 2, 16, 0.15, 71, 2),
           *d('2..80', f'particle minecraft:electric_spark ~ ~ ~ 2.5 0.5 2.5 0.3 5 {F}', f'particle minecraft:large_smoke ~ ~ ~ 1.5 0.4 1.5 0.02 3 {F}'),
           *[l for t in range(4, 80, 6) for l in d(t, snd('entity.firework_rocket.blast', 1.4, 0.6 + (t % 4) / 10))],
           # the dying whine, down and down
           *[l for t in range(16, 80, 8) for l in d(t, snd('block.beacon.ambient', 3, max(0.5, 1.6 - (t - 16) / 50)))],
           *d('16..81', 'function bm:cine/vab/fall', f'particle minecraft:campfire_cosy_smoke ~ ~0.5 ~ 0.8 0.2 0.8 0.01 2 {F}')]
    die += [*d(82, f'particle minecraft:explosion_emitter ~ ~ ~ 1.5 0.3 1.5 0 3 {F}', flash((1.0, 1.0, 0.8), 0.5),
               f'particle minecraft:item{{item:"minecraft:iron_ingot"}} ~ ~0.5 ~ 2 0.5 2 0.3 80 {F}',
               f'particle {dust(GRN, 2.6)} ~ ~0.5 ~ 2.5 0.5 2.5 0.3 120 {F}', f'particle minecraft:lava ~ ~0.5 ~ 2 0.3 2 0 30 {F}',
               *stack(('entity.generic.explode', 3, 0.5), ('block.anvil.land', 1.5, 0.5), ('entity.iron_golem.death', 2, 0.5)),
               'execute on passengers run kill @s'),
            *d(82, *C.ring(dust(GRN, 2.4), 4, 32, 0.3)), *d(84, *C.ring(dust(GRN, 2.0), 8, 48, 0.3)),
            *C.shake(D, 82, 12, 1.8),
            *d('83..95', f'particle minecraft:campfire_signal_smoke ~ ~0.5 ~ 1.5 0.3 1.5 0.02 3 {F}', f'particle minecraft:flame ~ ~0.5 ~ 1.5 0.3 1.5 0.02 4 {F}')]
    C.stage(G, 'vabd', 'phantom', 'bm.vb_abductor', None, die, None, die_len=96)
    return ['p32/boss/abductor_tick']


def overseer(G):
    RED, WHT = (1.0, 0.25, 0.2), (1.0, 0.95, 0.9)
    rs = random.Random(285)
    booms = [6, 12, 17, 22, 26, 30, 34, 38, 41, 44, 47, 50, 53, 56, 58, 60, 62, 64, 66, 68, 70, 72, 74, 76, 78, 80, 82, 84]
    die = [*d(1, 'bossbar set bm:overseer visible false', flash(RED, 0, F128),
              *stack(('entity.elder_guardian.curse', 2, 0.5), ('block.beacon.deactivate', 3, 0.4), ('entity.ender_dragon.hurt', 2, 0.5), r=128),
              bar_say(G, '@a[distance=..96]', 'CORE BREACH - the Overseer is coming apart!', 'red', bold=True)),
           *C.shake(D, 1, 8, 1.2, r=96)]
    for t in booms:
        a, rr = rs.uniform(0, 2 * math.pi), rs.uniform(3, 7.5)
        x, y, z = rr * math.cos(a), rs.uniform(-1.5, 1.5), rr * math.sin(a)
        die += d(t, f'particle minecraft:explosion ~{x:.1f} ~{y:.1f} ~{z:.1f} 0.6 0.6 0.6 0 3 {F128}',
                 f'particle minecraft:lava ~{x:.1f} ~{y:.1f} ~{z:.1f} 0.5 0.5 0.5 0 6 {F128}',
                 f'particle minecraft:large_smoke ~{x:.1f} ~{y:.1f} ~{z:.1f} 0.6 0.6 0.6 0.05 12 {F128}',
                 snd('entity.generic.explode', 2.5, round(rs.uniform(0.55, 1.0), 2), 128))
        if t % 3 == 0:
            die += C.shake(D, t, 3, 0.5, r=96, seed=t)
    die += [*C.rise(D, 20, 94, -6.0, C.ease),
            *[l for t in range(20, 94, 4) for l in d(t, 'execute at @s run rotate @s ~3 ~', 'execute at @s on passengers run rotate @s ~ 0')],
            *d('4..96', f'particle minecraft:large_smoke ~ ~ ~ 4 0.8 4 0.03 6 {F128}', f'particle minecraft:electric_spark ~ ~ ~ 4 1 4 0.4 4 {F128}')]
    # the core: pulsing faster and whiter
    pulses = [40, 52, 62, 70, 77, 83, 88, 92, 95]
    for i, t in enumerate(pulses):
        k = i / (len(pulses) - 1)
        col = tuple(round(RED[j] + (WHT[j] - RED[j]) * k, 2) for j in range(3))
        die += d(t, flash(col, 0.5, F128), f'particle {dust(col, 3.0)} ~ ~0.5 ~ 1 1 1 0 {20 + int(60 * k)} {F128}',
                 snd('block.beacon.power_select', 2.5, round(0.5 + 1.2 * k, 2), 128))
    # a beat of silence - then it goes up
    die += [*d(97, C.dark(3, 96), 'stopsound @a[distance=..128] hostile minecraft:entity.generic.explode'),
            *d(102, flash(WHT, 0.5, F128), f'particle minecraft:explosion_emitter ~ ~ ~ 4 2 4 0 10 {F128}',
               f'particle minecraft:firework ~ ~ ~ 3 3 3 0.4 200 {F128}', f'particle {dust(RED, 3.0)} ~ ~ ~ 5 3 5 0.4 300 {F128}',
               f'particle minecraft:lava ~ ~ ~ 4 2 4 0 80 {F128}', f'particle minecraft:item{{item:"minecraft:netherite_scrap"}} ~ ~ ~ 3 2 3 0.5 120 {F128}',
               *stack(('entity.generic.explode', 4, 0.4), ('entity.generic.explode', 4, 0.7), ('entity.wither.death', 1.5, 0.6),
                      ('entity.ender_dragon.growl', 2, 0.5), r=128),
               'execute on passengers run kill @s'),
            *d(102, *C.ring(dust(WHT, 3.0), 6, 40, 0.2, force=128)), *d(104, *C.ring(dust(RED, 3.0), 12, 64, 0.2, force=128)),
            *d(106, *C.ring(dust(RED, 2.6), 18, 90, 0.2, force=128)),
            *C.shake(D, 102, 16, 2.6, r=128),
            *d('103..112', f'particle minecraft:campfire_signal_smoke ~ ~ ~ 3 1 3 0.03 6 {F128}')]
    C.stage(G, 'vovr', 'phantom', 'bm.vb_overseer', None, die, None, die_len=114)
    return ['p32/boss/overseer_tick']


def generate(G):
    ticks = monstrosity(G) + warlord(G) + abductor(G) + overseer(G)
    C.gate(G, ticks[1:])
    nb, ns = C.debuffer(G, ticks)
    assert nb == 1 and ns == 2, (nb, ns)              # (the Monstrosity's bar; its enrage line and the Overseer's phases)
    sec = G.FUNCS['loop/second']
    # (armed as soon as seen - none has an arrival to arm it)
    sec += ['execute as @e[type=minecraft:ravager,tag=bm.monstrosity,tag=!bm.carm,tag=!bm.cfrz] run function bm:cine/arm'] + \
           [f'execute as @e[tag=bm.vb_{b},tag=!bm.carm,tag=!bm.cfrz] run function bm:cine/arm' for b in ('warlord', 'abductor', 'overseer')]
    # the Vorn bars: their true health, their own max (without the buffer), hidden while their boss dies
    G.fn('cine/vmax', ['$execute if entity @s[tag=bm.carm] store result bossbar $(b) max run scoreboard players get @s bm.cmx',
                       '$execute unless entity @s[tag=bm.carm] store result bossbar $(b) max run attribute @s minecraft:max_health get'])
    n = 0
    for b in ('warlord', 'abductor', 'overseer'):
        rep = {f'execute store result bossbar bm:{b} value run data get entity @e[tag=bm.vb_{b},limit=1] Health':
               f'execute as @e[tag=bm.vb_{b},limit=1] run function bm:cine/bar {{b:"bm:{b}"}}',
               f'execute if entity @e[tag=bm.vb_{b}] store result bossbar bm:{b} max run attribute @e[tag=bm.vb_{b},limit=1] minecraft:max_health get':
               f'execute as @e[tag=bm.vb_{b},limit=1] run function bm:cine/vmax {{b:"bm:{b}"}}',
               f'execute if entity @e[tag=bm.vb_{b}] run bossbar set bm:{b} visible true':
               f'execute if entity @e[tag=bm.vb_{b},tag=!bm.cdie] run bossbar set bm:{b} visible true',
               f'execute unless entity @e[tag=bm.vb_{b}] run bossbar set bm:{b} visible false':
               f'execute unless entity @e[tag=bm.vb_{b},tag=!bm.cdie] run bossbar set bm:{b} visible false'}
        for i, l in enumerate(sec):
            if l in rep:
                sec[i] = rep[l]; n += 1
    assert n == 12, n
    # (the Armada's Navigator guardian is the Overseer at its own 900: not the Overworld one's Resistance - phase32's 824 under it)
    if 'p241/guard/init_nav' in G.FUNCS:
        G.FUNCS['p241/guard/init_nav'].append('effect clear @s minecraft:resistance')
    return 4
