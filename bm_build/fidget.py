"""3.2k: IDLE FIDGETS - a follower standing about now and then does something, instead of only breathing on a loop.

Every rigpet-built follower, standing idle (state 0) for a couple of seconds, rolls about once every half minute for a
fidget. The pool:
- LOOK: glances one way, then the other, and blinks (a head to turn needed);
- TILT: cocks its head at you, surprised, then pleased;
- STRETCH: leans into a stretch, head up;
- SKY: looks up at the sky a moment;
- its SIGNATURE (twice as likely): a move only it makes, from its own poses, with its own particles and sound -
  Bloo shakes off water, Henry kneads, the Glitch stutters, the Mimic disguises itself, and so on (SIG, below);
- at NIGHT the pool leans to a YAWN: head droops, eyes heavy.
How (as the host, from <pfx>/anim/0): bm.fdt counts the fidget's ticks (unset or -1: none), bm.fdk says which; each beat
runs a pose made from the follower's own (its idle with the head or body turned, or a spare pose it already has), timed
to the next beat; the last puts it back to idle. Leaving the idle state ends a fidget at once."""
import phase57_art as EM
import phase95 as FX
import rigfol as RF

# (3.5t: not while it sleeps - the Companion's tag, life/Life.lie - nor while it's told to sit)
AWAKE = {'condition': 'minecraft:inverted', 'term': {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'minecraft:nbt': '{Tags:["bm.lfz"]}'}}}
ROLL = 0.0018                       # (a tick's chance, once settled: about one every 28 s)


def _rot(pz, part, axis, deg, pre=True):
    q = pz.get(part) or (0.0, 0.0, 0.0, 1.0)
    pz[part] = EM.qmul(EM.qa(axis, deg), q) if pre else EM.qmul(q, EM.qa(axis, deg))


def derive(A, base='idle_a', turns=()):
    """a pose: one of A's (base), its parts turned [(part, axis, degrees)]"""
    pz = dict(A.POSES[base])
    for part, axis, deg in turns:
        if part in A.PARTS:
            _rot(pz, part, axis, deg)
    return pz


def P(name, *turns):
    return ('pose', name, turns)


def H(axis, deg, *more):
    return ('pose', 'idle_a', (('head', axis, deg),) + tuple(more))


def B(axis, deg, *more):
    return ('pose', 'idle_a', (('body', axis, deg),) + tuple(more))


IDLE = P('idle_a')


def px(kind, dy, spread, speed, n):
    return ('px', f'particle {kind} ~ ~{{h{dy:+.2f}}} ~ {spread} {spread} {spread} {speed} {n}')


def snd(name, vol=0.5, pitch=1.0):
    return ('cmd', f'playsound {name} neutral @a[distance=..16] ~ ~ ~ {vol} {pitch}')


def face(expr, ticks):
    return ('face', expr, ticks)


# ---- the shared fidgets: [(tick, pose spec, [extras])]
GENERIC = {
    'look': [(1, H('y', 38), []), (14, H('y', 38), [face('blink', 3)]), (20, H('y', -38), []), (34, H('y', -38), [face('blink', 3)]), (40, IDLE, [])],
    'tilt': [(1, H('z', 16, ('head', 'x', -6)), [face('surprised', 12)]), (16, H('z', 16, ('head', 'x', -6)), [face('happy', 18)]), (30, IDLE, [])],
    'stretch': [(1, B('x', 14, ('head', 'x', -22)), [face('squint', 22)]), (12, B('x', 18, ('head', 'x', -30)), []), (26, IDLE, [face('blink', 3)])],
    'sky': [(1, H('x', -28), []), (22, H('x', -28, ('head', 'y', 15)), [face('blink', 3)]), (34, IDLE, [])],
}
YAWN = [(1, H('x', 20), [face('sleepy', 44)]), (8, H('x', -24), [snd('minecraft:entity.fox.sleep', 0.3, 1.3)]), (24, H('x', 22), []), (44, IDLE, [])]


def shake(n, deg, gap, extras):
    """turns the body side to side n times, gap ticks apart (Bloo shaking off water)"""
    out = [(1 + i * gap, B('z', deg if i % 2 == 0 else -deg), extras if i % 2 == 0 else []) for i in range(n)]
    return out + [(1 + n * gap, IDLE, [])]


def alt(a, b, n, gap, extras_a=(), extras_b=(), lead=None, end=6):
    """two poses in turn n times (kneading, chewing, beating a chest)"""
    out = [lead] if lead else []
    t0 = out[0][0] + 6 if lead else 1
    for i in range(n):
        out.append((t0 + i * gap, a if i % 2 == 0 else b, list(extras_a if i % 2 == 0 else extras_b)))
    return out + [(t0 + n * gap + end, IDLE, [])]


def hold(pose, ticks, extras):
    return [(1, pose, extras), (1 + ticks, IDLE, [])]


# ---- the signatures: each its own move, look and sound (a missing pose or face is skipped where it's used)
SIG = {
    'bloo': shake(6, 13, 3, [px('minecraft:splash', -0.1, 0.35, 0.1, 10), snd('minecraft:entity.wolf.shake', 0.5, 1.2)]),
    'ava': hold(P('curtsey'), 26, [px('minecraft:bubble_pop', 0.2, 0.35, 0.02, 12), snd('minecraft:entity.dolphin.play', 0.4, 1.2), face('happy', 26)]),
    'pearlq': [(1, P('twirl'), [px('minecraft:end_rod', 0.0, 0.4, 0.02, 6), snd('minecraft:block.amethyst_block.chime', 0.6, 1.2)]),
               (14, P('flick'), [face('wink', 16)]), (30, IDLE, [])],
    'stalker': [(1, P('tilt'), [px('minecraft:sculk_soul', 0.0, 0.3, 0.02, 3), snd('minecraft:entity.warden.sniff', 0.3, 1.4)]),
                (20, P('tilt', ('head', 'z', -20)), []), (38, IDLE, [])],
    'lantern': hold(P('flare'), 18, [px('minecraft:flame', 0.1, 0.2, 0.02, 10), snd('minecraft:item.firecharge.use', 0.3, 1.5)]),
    'bender': alt(P('dig_a'), P('dig_b'), 6, 4, [px('minecraft:composter', -0.4, 0.3, 0.0, 4), snd('minecraft:block.rooted_dirt.break', 0.4, 1.0)], (),
                  lead=(1, P('sniff'), [snd('minecraft:entity.fox.sniff', 0.5, 0.9)])),
    'bones': alt(P('thrash_a'), P('thrash_b'), 6, 3, [px('minecraft:bubble_pop', -0.1, 0.4, 0.02, 8), snd('minecraft:entity.guardian.flop', 0.4, 1.3)], [], end=4),
    'capshun': alt(P('scribble_a'), P('scribble_b'), 6, 4, [px('minecraft:dust{color:[0.95,0.3,0.3],scale:0.8}', -0.1, 0.3, 0.0, 3), snd('minecraft:item.book.page_turn', 0.6, 1.2)],
                   [px('minecraft:dust{color:[0.3,0.5,0.95],scale:0.8}', -0.1, 0.3, 0.0, 3)]),
    'sky': hold(P('drizzle'), 30, [px('minecraft:falling_water', 0.6, 0.4, 0.0, 14), snd('minecraft:weather.rain', 0.25, 1.4)]),
    'kettle': [(1, P('kick'), [px('minecraft:cloud', -0.5, 0.2, 0.02, 4), snd('minecraft:block.note_block.hat', 0.5, 1.3)]), (10, P('wave_a'), [face('happy', 20)]), (30, IDLE, [])],
    'rufus': alt(P('count_coins'), P('count_coins', ('head', 'x', 12)), 5, 5, [snd('minecraft:entity.item.pickup', 0.3, 1.6)], [px('minecraft:wax_on', -0.2, 0.2, 0.0, 2)]),
    'henry': alt(P('knead_a'), P('knead_b'), 8, 5, [snd('minecraft:entity.cat.purr', 0.6, 1.0)], [px('minecraft:heart', 0.1, 0.3, 0.0, 1)]),
    'nia': hold(P('groom'), 34, [px('minecraft:end_rod', 0.2, 0.35, 0.01, 4), snd('minecraft:entity.cat.purreow', 0.4, 1.2)]),
    'gem': hold(P('conjure'), 26, [px('minecraft:enchant', 0.2, 0.4, 0.6, 16), snd('minecraft:block.amethyst_block.resonate', 0.5, 1.4), face('happy', 26)]),
    'batty': alt(P('wing_flap'), IDLE, 6, 3, [snd('minecraft:entity.bat.takeoff', 0.25, 1.4)], [], end=4),
    'eggbert': shake(4, 9, 4, [px('minecraft:item_slime', -0.2, 0.3, 0.0, 5), snd('minecraft:entity.slime.squish_small', 0.5, 1.2)]),
    'count': hold(P('tip_hat'), 26, [px('minecraft:dust{color:[0.6,0.05,0.1],scale:0.9}', 0.2, 0.3, 0.0, 6), snd('minecraft:item.armor.equip_leather', 0.6, 1.0)]),
    'dragon': [(1, H('x', -20), [face('puff', 20), px('minecraft:smoke', 0.0, 0.1, 0.02, 8), snd('minecraft:entity.ender_dragon.flap', 0.3, 1.8)]), (22, P('happy'), []), (36, IDLE, [])],
    'eraser': alt(P('rub_0'), P('rub_1'), 6, 4, [px('minecraft:white_ash', -0.4, 0.3, 0.0, 6), snd('minecraft:block.wool.hit', 0.6, 1.4)], []),
    'cursor': alt(P('wait_0'), P('wait_1'), 6, 4, [snd('minecraft:ui.button.click', 0.25, 1.8)], [], lead=(1, IDLE, [face('glitch', 12)])),
    'inkblot': hold(P('wonder'), 30, [px('minecraft:squid_ink', 0.0, 0.3, 0.02, 6), snd('minecraft:entity.squid.squirt', 0.3, 1.3)]),
    'speech': hold(P('think'), 32, [px('minecraft:cloud', 0.3, 0.25, 0.0, 4), snd('minecraft:entity.villager.ambient', 0.3, 1.5)]),
    'lightbringer': hold(P('pray'), 34, [px('minecraft:end_rod', 0.4, 0.5, 0.02, 8), snd('minecraft:block.beacon.ambient', 0.4, 1.6)]),
    'dryad': hold(P('bloom'), 30, [px('minecraft:cherry_leaves', 0.3, 0.6, 0.0, 10), snd('minecraft:block.azalea_leaves.place', 0.6, 1.2)]),
    'sovereign': shake(4, 6, 4, [px('minecraft:electric_spark', 0.0, 0.3, 0.05, 6), snd('minecraft:block.respawn_anchor.charge', 0.25, 1.6)]),
    'vexis': hold(P('well'), 30, [px('minecraft:witch', 0.0, 0.35, 0.0, 8), snd('minecraft:entity.vex.ambient', 0.4, 1.0)]),
    'mireling': hold(P('happy_b'), 24, [px('minecraft:dripping_water', 0.0, 0.3, 0.0, 6), snd('minecraft:block.mud.step', 0.6, 1.0)]),
    'keeper': alt(P('tend_a'), P('tend_b'), 4, 6, [px('minecraft:happy_villager', -0.3, 0.3, 0.0, 3), snd('minecraft:item.bone_meal.use', 0.4, 1.3)], []),
    'ratking': hold(P('whistle'), 26, [px('minecraft:note', 0.4, 0.2, 0.5, 2), snd('minecraft:block.note_block.flute', 0.5, 1.6)]),
    'glitch': [(1, P('jit_1'), [face('snow', 10), snd('minecraft:block.note_block.bit', 0.4, 0.6)]), (4, P('snap_l'), []), (7, P('jit_2'), [px('minecraft:electric_spark', 0.0, 0.3, 0.1, 6)]),
               (10, IDLE, [face('rew', 10), snd('minecraft:block.note_block.bit', 0.4, 1.6)]), (14, P('jit_1'), []), (17, IDLE, [])],
    'cake': hold(P('sprinkle'), 26, [px('minecraft:dust{color:[1.0,0.55,0.8],scale:0.7}', 0.3, 0.4, 0.0, 10), snd('minecraft:entity.experience_orb.pickup', 0.3, 1.8)]),
    'sapling': hold(P('seeds'), 26, [px('minecraft:composter', -0.3, 0.4, 0.0, 6), snd('minecraft:item.crop.plant', 0.6, 1.2)]),
    'spawner': alt(P('chew'), P('chew2'), 6, 4, [px('minecraft:small_flame', 0.0, 0.15, 0.01, 2), snd('minecraft:entity.generic.eat', 0.4, 0.8)], []),
    'cairn': [(1, P('asm_2'), [px('minecraft:ash', -0.3, 0.5, 0.0, 10), face('dim', 8)]), (9, IDLE, [snd('minecraft:block.stone.place', 0.5, 0.8)]),
              (17, P('asm_2'), [px('minecraft:ash', -0.3, 0.5, 0.0, 6)]), (25, IDLE, [snd('minecraft:block.stone.place', 0.5, 1.0), face('blink', 3)]), (31, IDLE, [])],
              # (its stones loosen and click back together, twice: block displays, moved by its own pose extras)
    'knight': [(1, P('coil'), [face('hiss', 14), snd('minecraft:entity.cat.hiss', 0.4, 1.4)]), (16, P('statue'), []), (34, IDLE, [])],
    'mimic': [(1, P('disguise'), [snd('minecraft:block.chest.close', 0.5, 1.0)]), (24, P('disguise'), [face('greedy', 14)]), (36, IDLE, [snd('minecraft:block.chest.open', 0.5, 1.2)])],
    'ferro': [(1, P('melt'), [px('minecraft:dust{color:[0.15,0.15,0.2],scale:1.0}', -0.3, 0.3, 0.0, 8), snd('minecraft:block.honey_block.slide', 0.5, 0.8)]),
              (18, P('grin'), [face('grin', 18), snd('minecraft:block.honey_block.place', 0.5, 1.0)]), (36, IDLE, [])],
    'rex': [(1, P('stomp_0'), [snd('minecraft:block.piston.extend', 0.3, 1.2)]), (8, P('stomp_1'), [px('minecraft:cloud', -0.6, 0.3, 0.02, 4), snd('minecraft:entity.iron_golem.step', 0.6, 1.0)]), (18, IDLE, [])],
    'talus': alt(P('beat_0'), P('beat_1'), 6, 4, [snd('minecraft:block.note_block.basedrum', 0.6, 0.8)], [px('minecraft:crit', 0.0, 0.2, 0.05, 2)]),
    'trivyrn': [(1, P('roar'), [px('minecraft:small_flame', 0.2, 0.2, 0.03, 8), snd('minecraft:entity.ender_dragon.growl', 0.2, 1.6)]), (24, IDLE, [])],
    # (the 8-bit trio: sprites - every move steps frame to frame, to a chip-tune blip)
    'pxemma': [(1, P('power_0'), [snd('minecraft:block.note_block.bit', 0.4, 1.2)]), (4, P('power_1'), []), (7, P('power_2'), [snd('minecraft:block.note_block.bit', 0.4, 1.5)]),
               (10, P('power_3'), [px('minecraft:dust{color:[1.0,0.42,0.78],scale:1.0}', 0.0, 0.4, 0.0, 8)]), (16, P('power_2'), []), (19, IDLE, [snd('minecraft:block.note_block.bit', 0.4, 1.8)]), (22, IDLE, [])],
    'pxleo': [(1, P('block_0'), [snd('minecraft:block.note_block.bit', 0.4, 0.9)]), (4, P('block_1'), []), (7, P('block_2'), [snd('minecraft:item.shield.block', 0.3, 1.6),
              px('minecraft:dust{color:[0.29,0.69,1.0],scale:1.0}', 0.0, 0.3, 0.0, 6)]), (16, P('block_1'), []), (19, IDLE, [snd('minecraft:block.note_block.bit', 0.4, 1.2)]), (22, IDLE, [])],
    'pxcecil': [(1, P('hex_0'), [snd('minecraft:block.note_block.bit', 0.4, 0.8)]), (4, P('hex_1'), []), (7, P('hex_2'), [px('minecraft:witch', 0.0, 0.3, 0.0, 6)]),
                (10, P('hex_3'), [snd('minecraft:block.note_block.bit', 0.4, 1.4)]), (16, P('hex_1'), []), (19, IDLE, []), (22, IDLE, [])],
    'emerson': hold(P('idle_c'), 40, [px('minecraft:end_rod', 0.0, 0.3, 0.01, 2), snd('item.armor.equip_leather' if False else 'minecraft:item.armor.equip_leather', 0.4, 0.8)]),
    'axel': hold(P('idle_c'), 34, [px('minecraft:dust{color:[0.94,0.48,0.12],scale:1.0}', 0.4, 0.4, 0.0, 8), snd('minecraft:block.azalea_leaves.break', 0.4, 1.4)]),
    'gameboy': [(1, P('press'), [snd('minecraft:block.note_block.bit', 0.4, 1.2)]), (8, IDLE, []), (12, P('press'), [snd('minecraft:block.note_block.bit', 0.4, 1.5)]), (20, IDLE, [face('happy', 14), snd('minecraft:block.note_block.bit', 0.4, 1.9)]), (34, IDLE, [])],
    'aristo': hold(P('idle_b'), 34, [snd('minecraft:entity.generic.drink', 0.35, 1.2), face('blink', 14)]),
    'axiom': [(1, P('idle_c'), [snd('minecraft:block.piston.extend', 0.2, 0.7)]), (20, P('idle_b'), [px('minecraft:electric_spark', 0.6, 0.4, 0.05, 6)]), (40, IDLE, [snd('minecraft:block.piston.contract', 0.2, 0.7)]), (46, IDLE, [])],
    'patch': [(1, P('wobble'), [snd('minecraft:block.note_block.xylophone', 0.4, 1.0)]), (8, P('apart'), [px('minecraft:wax_on', 0.0, 0.4, 0.02, 6), snd('minecraft:block.amethyst_block.break', 0.4, 1.2)]), (18, P('together'), [face('happy', 14), snd('minecraft:block.amethyst_block.chime', 0.5, 1.5)]), (32, IDLE, [])],
    'fract': [(1, P('idle_b'), [snd('minecraft:block.amethyst_block.chime', 0.4, 1.4)]), (14, P('happy'), [px('minecraft:end_rod', 0.6, 0.6, 0.01, 6)]), (32, P('idle_c'), []), (48, IDLE, [])],
    'galax': [(1, P('idle_b'), [face('happy', 20), snd('minecraft:entity.allay.ambient_without_item', 0.5, 1.8)]), (10, P('happy'), [px('minecraft:end_rod', 0.5, 0.2, 0.03, 5)]), (24, P('idle_b'), []), (36, IDLE, [])],
    'vivi': [(1, P('cast_up'), [face('happy', 14), snd('minecraft:block.chain.place', 0.4, 1.8)]), (14, P('happy'), [snd('minecraft:block.note_block.bell', 0.4, 1.9), px('minecraft:wax_on', 0.3, 0.3, 0.0, 3)]), (34, IDLE, [])],
    'allie': [(1, P('great_up'), [face('serious', 14), snd('minecraft:block.note_block.bell', 0.4, 1.4)]), (14, P('hurt'), [snd('minecraft:entity.player.small_fall', 0.4, 1.4)]), (22, P('happy'), [face('happy', 14), px('minecraft:heart', 0.4, 0.3, 0.0, 2)]), (38, IDLE, [])],
    'steve': [(1, P('crouch'), []), (6, IDLE, []), (11, P('crouch'), []), (16, IDLE, []), (24, P('swing'), [snd('minecraft:entity.player.attack.nodamage', 0.3, 1.0)]), (30, IDLE, [])],
    'gdoodle': [(1, P('alert'), [face('surprised', 10)]), (10, P('proud'), [face('happy', 20), px('minecraft:wax_on', 0.2, 0.3, 0.0, 5), snd('minecraft:entity.wolf.ambient', 0.4, 1.3)]), (32, IDLE, [])],
}


def _ok(A, beats):
    names = {spec[1] for _t, spec, _x in beats}
    return all(n in A.POSES for n in names)


def hook(G, C, A, SP, psel, pfx, fr):
    """(rigpet.build, after RF.cycles) the fidgets of follower C: <pfx>/fid/*, hooked into <pfx>/anim/0"""
    W = C.W
    if f'{pfx}/anim/0' not in G.FUNCS or 'idle_a' not in A.POSES:
        return
    if 'bm.fdt' not in G.OBJECTIVES:
        G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.fdt dummy', 'scoreboard objectives add bm.fdk dummy']
        G.OBJECTIVES += ['bm.fdt', 'bm.fdk']
        G.wjson('bm/predicate/fid/roll.json', {'condition': 'minecraft:all_of', 'terms': [{'condition': 'minecraft:random_chance', 'chance': ROLL}, AWAKE]})
        G.wjson('bm/predicate/fid/half.json', {'condition': 'minecraft:random_chance', 'chance': 0.6})
    try:
        faces = set(FX.exprs(W) or ())
    except Exception:
        faces = set()
    head = 'head' in A.PARTS
    hy = A.PIVOT.get('head', A.PIVOT[A.PARTS[0]])[1] * SP / 16
    pool = []
    if head:
        pool += [(k, v) for k, v in GENERIC.items()]
    elif 'body' in A.PARTS:
        pool.append(('stretch', [(1, B('x', 10), [face('squint', 16)]), (16, IDLE, [face('blink', 3)])]))
    sig = SIG.get(W)
    if sig and _ok(A, sig):
        pool += [('sig', sig), ('sig', sig)]
    yawn = None
    if head:
        yawn = YAWN
    elif 'tired' in A.POSES:
        yawn = hold(P('tired'), 36, [face('sleepy', 36)])
    if yawn:
        pool.append(('yawn', yawn))
    if not pool:
        return
    made = {}

    def pose_fn(spec, dur):
        _k, base, turns = spec
        if not turns:                       # (a pose of its own, as it is: its own pose function - what a phase adds to those, the Cairn's
            name = f'{pfx}/pose/{base}'    # stones, comes along; made here if no cycle made it)
            if name not in G.FUNCS:
                G.fn(name, RF.pose(A, A.POSES[base], SP, C.DUR.get(base, 6), psel, swap=C.SWAP, keep=True) + C.POSE_EXTRA(base, psel))
            return name
        key = (base, turns, dur)
        if key not in made:
            name = f'{pfx}/fid/p{len(made)}'
            made[key] = name
            G.fn(name, RF.pose(A, derive(A, base, turns), SP, dur, psel, swap=C.SWAP, keep=True) + C.POSE_EXTRA(base, psel))
        return made[key]

    def extra(x):
        if x[0] == 'face':
            return FX.face_cmd(W, x[1], x[2]) if x[1] in faces else []
        if x[0] == 'px':
            return [_h(x[1], hy)]
        return [x[1]]

    run = ['scoreboard players add @s bm.fdt 1']
    for k, (kind, beats) in enumerate(pool):
        lines = []
        for i, (t, spec, xs) in enumerate(beats):
            nxt = beats[i + 1][0] if i + 1 < len(beats) else t + 6
            body = [f'function bm:{pose_fn(spec, max(2, min(nxt - t, 12)))}'] + [l for x in xs for l in extra(x)]
            lines += [f'execute if score @s bm.fdt matches {t} run {l}' for l in body]
        end = beats[-1][0]
        lines.append(f'execute if score @s bm.fdt matches {end}.. run scoreboard players set @s bm.fdt -1')
        G.fn(f'{pfx}/fid/{k}', lines)
        run.append(f'execute if score @s bm.fdk matches {k} run return run function bm:{pfx}/fid/{k}')
    G.fn(f'{pfx}/fid/run', run)
    night = [k for k, (kind, _b) in enumerate(pool) if kind == 'yawn']
    G.fn(f'{pfx}/fid/start', ['scoreboard players set @s bm.fdt 0',
                              f'execute store result score @s bm.fdk run random value 0..{len(pool) - 1}'] +
         ([f'execute if predicate bm:p229/night if predicate bm:fid/half run scoreboard players set @s bm.fdk {night[0]}'] if night else []))
    a0 = G.FUNCS[f'{pfx}/anim/0']
    a0[0:0] = [f'execute if score @s {fr} matches 0 run scoreboard players set @s bm.fdt -1',
               f'execute if score @s bm.fdt matches 0.. run return run function bm:{pfx}/fid/run']
    a0.append(f'execute if score @s {fr} matches 50.. unless score @s bm.fdt matches 0.. if predicate bm:fid/roll run function bm:{pfx}/fid/start')


def _h(line, hy):
    """{h+0.20} -> the head's height plus 0.20"""
    import re
    return re.sub(r'\{h([+-][\d.]+)\}', lambda m: f'{max(0.05, hy + float(m.group(1))):.2f}', line)
