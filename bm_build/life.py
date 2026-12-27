"""3.3a: LIFE MOMENTS - how a follower arrives, faints and goes home, played out by its own body (life_styles.py says how,
follower by follower).

A moment is a short timeline driven by a small anchor (a marker, bm.lfa) standing where the follower stands, facing its way:
  - its real parts are taken off their usual animation (tag bm.lfp) and posed by the timeline: the follower's OWN poses (a
    wave, a bow, a stagger), the whole body moved as one on top of that - grown from nothing or shrunk away (k), tipped
    forward or back (pitch), lifted or sunk (dy), turned (spin) - eased from key to key, every tick;
  - particles, sounds and faces on their beats.
ARRIVE plays on a new follower (its host held still, NoAI, until it ends); FAINT and HOME play on the parts the follower
leaves behind (the host is gone: it fell, or went home), anchored where it stood. At the end, an arrival hands the parts back
to the follower; a faint or a going home takes them away.

Beats (life_styles builds them):
  ('rig', t, (k, dy, pitch, spin, dz), ease)   the whole body's state AT tick t, eased there from the last key
  ('pose', t, name)                      the follower's pose from tick t (it moves there by the next key)
  ('cmd', t, [commands])                 at the anchor: particles, sounds (run as the anchor, at it)
  ('face', t, expr)                      the follower's face from tick t (if it has that expression)
  ('say', t, text)                       the follower's line, to its owner's action bar
End: the last tick (the moment is over after it)."""
import math
import re
from nbt import snbt, F, Int, B
import rigfol as RF
from items import T

OBJ_T, OBJ_M = 'bm.lft', 'bm.lfm'
MOMENTS = {'arrive': 1, 'faint': 2, 'home': 3, 'home_e': 4}   # (3.4u: home_e - its going home in its form, when it has one: Emma's)
EXTRA0 = 6                                   # (3.4u: a follower's extra moments - Emma's rise into her form - 6, 7, ...)
SAFETY = 240                          # (ticks: an anchor older than this is cleared away with whatever it holds)


class Rig:
    """what the engine needs of a follower: W (its key), NAME, COL, A (its art: PARTS, PIVOT, PARENT, POSES, RIG_SCALE),
    part_tag(p) (the tag a part carries), all_tag (every part of a summoned follower), fade_tag (its parts that are going),
    host (selector of its summoned host, e.g. 'type=minecraft:wolf,tag=bm.bopet'), swap (parts whose model a pose sets),
    pose_extra(name, psel) -> lines, face (phase95 key or None), billboard (sprites can't tip), form ((the owner's score, its
    poses' suffix) - Ava's ghost, Pearl's gown, the Gentry's chibi: in that form a moment plays that form's poses), pfx (its
    functions' folder: a follower with a size toggle has its moments twinned at the other size, compsize.finalize), anchor (the
    part its faint starts from - rigpet's body, or the rig's BODY_PART), blocks (a body of block_displays riding its joints, the
    Cairn's: dict(tag, pivot {part: (x, y, z)}, pose(name, dur) -> lines on tag=bm.lfs) - placed, posed and taken with it)"""
    moment = ''                                         # (the moment being written: moment())

    def __init__(self, **kw):
        self.swap, self.pose_extra, self.face, self.billboard, self.held, self.form, self.pfx, self.blocks = (), None, None, None, None, None, None, None
        self.anchor, self.rest = None, 'idle_a'          # (rest: the pose an arrival hands it back in)
        self.xf, self.pscale = None, None                # (an older rig: part_xf(pose, part) -> (turn, shift in blocks); each part's rest scale)
        self.rider = None                                # (parts that ride the host (the Frog, Donado): dict(top (the host's seat height), rest
                                                         #  (as the host: its own rest pose, at once)) - off their seat for a moment, back on after)
        self.mob = None                                  # (its body a vanilla mob (Wilfrey's wither skeleton): its entity type - moved, turned and
                                                         #  sized (attribute scale) by the moment; no poses of its own)
        self.rigid = None                                # (a hand-built rig: dict(sel (its parts' select tag), place (its own place lines), poses
                                                         #  {name: its own pose function's lines}, scales {part tag: rest scale}) - see place_lines)
        self.__dict__.update(kw)
        self.S = self.A.RIG_SCALE
        self.U = self.S / 16
        self.anchor = self.anchor or ('body' if 'body' in self.A.PARTS else self.A.PARTS[0])

    def psel(self, p=None):
        return f'@e[type={self.ptype()},tag=bm.lfs' + (f',tag={self.part_tag(p)}]' if p else ']')

    def ptype(self):
        return self.mob or 'minecraft:item_display'


def ease(e, x):
    if e == 'in': return x * x
    if e == 'out': return 1 - (1 - x) * (1 - x)
    if e == 'io': return x * x * (3 - 2 * x)
    if e == 'back':                                  # (overshoots, then settles: a pop)
        c = 1.70158
        return 1 + (c + 1) * (x - 1) ** 3 + c * (x - 1) ** 2
    if e == 'step': return 0.0 if x < 1 else 1.0     # (holds, then jumps: pixel art)
    return x


def timeline(beats, end):
    """(tick -> rig state (k, dy, pitch, spin, dz)) for every tick 0..end, from the rig keys"""
    keys = sorted((b for b in beats if b[0] == 'rig'), key=lambda b: b[1])
    assert keys and keys[0][1] == 0, 'a moment starts with a rig key at tick 0'
    out = {}
    for t in range(end + 1):
        prev = max((k for k in keys if k[1] <= t), key=lambda k: k[1])
        nxt = min((k for k in keys if k[1] > t), key=lambda k: k[1], default=None)
        if nxt is None:
            out[t] = prev[2]
            continue
        x = ease(nxt[3], (t - prev[1]) / (nxt[1] - prev[1]))
        out[t] = tuple(a + (b - a) * x for a, b in zip(prev[2], nxt[2]))
    return out


def _rigid(R, line, k):
    """one of a hand-built rig's own lines, on the moment's parts, its offsets and sizes grown by k"""
    import compsize as CS
    return CS.scaled(line.replace(f'tag={R.rigid["sel"]}', 'tag=bm.lfs'), max(k, 0.0001))


def place_lines(R, k, dy, pitch, spin, dz=0.0):
    """every part to its joint, the body grown by k, lifted dy, turned by spin, moved dz along its facing, tipped by pitch about its feet
    (a hand-built rig: its own place lines, grown by k, under the same lift, turn and step - they set no tip of their own)"""
    pitch = 0.0 if R.billboard else pitch
    pre = f'positioned ~ ~{dy:.3f} ~ ' if dy else ''
    if spin or dz:
        pre += f'rotated ~{spin:.1f} 0 ' + (f'positioned ^ ^ ^{dz:.3f} ' if dz else '')
    if pitch:
        pre += f'rotated ~ {pitch:.1f} '
    if R.mob:                                           # (a mob: moved there and turned, grown by k - it has no tip of its own)
        return [f'execute {pre}run tp {R.psel()} ~ ~ ~ ~ 0' if pre else f'tp {R.psel()} ~ ~ ~ ~ 0',
                f'execute as {R.psel()} run attribute @s minecraft:scale base set {max(k, 0.0625):.4f}']
    if R.rigid:
        out = []
        for l in R.rigid['place']:
            l = re.sub(r' ~ 0$', ' ~ ~', _rigid(R, l, k))           # (its tp keeps the moment's tip: an anchor stands level otherwise)
            out.append(f'execute {pre}{l[8:]}' if l.startswith('execute ') else f'execute {pre}run {l}' if pre else l)
        return out
    out = []
    # (3.2m, the owner: "weapons don't keep up with followers in certain animations (Leo, Celi, and Democratus ... in their spawning
    #  animations)" - a held weapon isn't in PIVOT: its art's joint() stands it at the hand's joint (Celi's forearms at her shoulders)
    #  and its part_xf reaches out to the fist. Every part is moved now, each at its own joint)
    jt = getattr(R.A, 'joint', None) if R.xf else None
    parts = [p for p in R.A.PARTS if jt] if jt else list(R.A.PIVOT)
    for p in parts:
        x, y, z = jt(p) if jt else R.A.PIVOT[p]
        u = R.U * k
        if R.W == 'gem' and R.moment == 'arrive' and p.startswith('wing_'):          # (3.5: its forms' wings cut into the body as it spun in)
            x, z = x + (1.6 if x > 0 else -1.6), z + 1.6
        out.append(f'execute {pre}positioned ^{-x * u:.4f} ^{y * u:.4f} ^{-z * u:.4f} run tp {R.psel(p)} ~ ~ ~ ~ ~')
    if R.blocks:
        u = R.U * k
        for p, (x, y, z) in R.blocks['pivot'].items():
            out.append(f'execute {pre}positioned ^{-x * u:.4f} ^{y * u:.4f} ^{-z * u:.4f} run '
                       f'tp @e[type=minecraft:block_display,tag=bm.lfs,tag={R.blocks["tag"]}_{p}] ~ ~ ~ ~ ~')
    return out


def pose_lines(R, name, k, dur):
    A = R.A
    if R.form and isinstance(name, str) and name + R.form[1] in A.POSES:       # (the form's own pose, when the owner has it on)
        return ([f'execute if score #lff bm.rng matches 0 run {l}' for l in pose_lines1(R, name, k, dur)] +
                [f'execute if score #lff bm.rng matches 1 run {l}' for l in pose_lines1(R, name + R.form[1], k, dur)])
    return pose_lines1(R, name, k, dur)


def pose_lines1(R, name, k, dur):
    A = R.A
    if R.mob:
        return []
    if R.rigid:                                         # (a hand-built rig: its own pose, grown by k, and each part at its rest size times k)
        sc = lambda t: round(R.rigid['scales'][t] * max(k, 0.0001), 4)
        return [re.sub(r'interpolation_duration:\d+', f'interpolation_duration:{max(1, dur)}', _rigid(R, l, k)) for l in R.rigid['poses'][name]] + [
            f'execute as @e[type=minecraft:item_display,tag=bm.lfs,tag={t}] run data merge entity @s {{start_interpolation:0,interpolation_duration:{max(1, dur)},'
            f'transformation:{{scale:[{sc(t)}f,{sc(t)}f,{sc(t)}f]}}}}' for t in R.rigid['scales']]
    pz = A.POSES[name] if isinstance(name, str) else name
    if R.xf:                                            # (an older rig: its art's own part_xf, each part at its own rest scale)
        k = max(k, 0.0001)
        lines = []
        for p in A.PARTS:
            q, t = R.xf(pz, p)
            sc = round(R.pscale[p] * k, 4)
            # (3.2m, the owner: "Emma's wings vanish when she performs certain animations during her wraithfire form and they do
            #  not come back" - a part built hidden (scale 0: Emma's wings) is shown by the follower's own form, never by its rest
            #  size: a moment turns and moves it, and leaves its size as the form set it)
            size = '' if R.pscale[p] == 0 else f',scale:[{sc}f,{sc}f,{sc}f]'
            # (3.4i: Emma's arms in a slim outfit - phase57_art.slim_xf - their own line)
            var = [(R.psel(p), q, t)]
            if R.W == 'emma' and p in ('armr', 'arml') and R.xf is A.part_xf:
                q2, t2 = A.slim_xf(pz, p)
                var = [(R.psel(p)[:-1] + ',tag=!bm.epslim]', q, t), (R.psel(p)[:-1] + ',tag=bm.epslim]', q2, t2)]
            for sel, q, t in var:
                lines.append(f'execute as {sel} run data merge entity @s {{start_interpolation:0,interpolation_duration:{max(1, dur)},transformation:{{'
                             f'left_rotation:{snbt(RF.qf(q))},translation:[{t[0] * k:.4f}f,{t[1] * k:.4f}f,{t[2] * k:.4f}f]{size}}}}}')
    else:
        lines = RF.pose(A, pz, max(R.S * k, 0.0001), max(1, dur), R.psel, swap=R.swap, keep=True)
    if R.pose_extra and isinstance(name, str):
        lines += R.pose_extra(name, R.psel)
    if R.blocks and isinstance(name, str):
        import compsize as CS
        lines += [CS.scaled(l, max(k, 0.0001)) for l in R.blocks['pose'](name, max(1, dur))]
    return lines


def face_lines(R, expr):
    if not R.face:
        return []
    import phase95 as FX
    try:
        ex = FX.exprs(R.face)
    except Exception:
        return []
    if expr not in ex:
        return []
    head = FX.FOLK[R.face][2] if R.face in FX.FOLK else None
    if not head:
        return []
    # (straight onto the head: the follower's own face controller isn't running for these parts)
    hs = ','.join(x for x in head.split(',') if not x.startswith('tag=!'))
    return [f'execute as @e[{hs},tag=bm.lfs] run data modify entity @s item.components."minecraft:custom_model_data" set value {{strings:["{expr}"]}}']


def moment(G, R, name, beats, end, finish):
    """the moment's functions: life/<W>/<name>/tick (run as the anchor, at it, every tick) and its ticks"""
    fn = G.fn
    base = f'life/{R.W}/{name}'
    R.moment = name
    tl = timeline(beats, end)
    events = sorted({b[1] for b in beats if b[0] in ('rig', 'pose')} | {end})
    poses = sorted((b for b in beats if b[0] == 'pose'), key=lambda b: b[1])
    cur = [None]
    per = {t: [] for t in range(end + 1)}
    last = None
    for t in range(end + 1):
        k, dy, pitch, spin, dz = st = tuple(round(v, 4) for v in tl[t])
        if st != last or t in events:
            per[t] += place_lines(R, k, dy, pitch, spin, dz)
        last = st
        if t in events and t < end:
            nt = min(e for e in events if e > t)
            ps = [b for b in poses if b[1] <= t]
            if ps:
                cur[0] = ps[-1][2]
            if cur[0] is not None:
                per[t] += pose_lines(R, cur[0], tl[nt][0], nt - t)
        for b in beats:
            if b[1] != t:
                continue
            if b[0] == 'cmd':
                # (3.4u: an effect bursts where the body is at that tick - a follower that walks or dashes off (dz) and goes in a
                #  puff had its puff back where it started. Effects a style already moved (shift) are left as they are.)
                dz_t = round(tl[t][4], 3)
                per[t] += [f'execute rotated ~{tl[t][3]:.1f} 0 positioned ^ ^ ^{dz_t:g} run {l}' if dz_t and l.startswith('particle ') else l
                           for l in b[2]]
            elif b[0] == 'face':
                per[t] += face_lines(R, b[2])
            elif b[0] == 'say':
                per[t].append(G.title('@a[tag=bm.lfo]', 'actionbar', [T(f'{R.NAME}: ', R.COL, bold=True), T(b[2], getattr(R, 'LINE', 'white'))]))
    per[end] += finish
    disp = []
    for t in range(end + 1):
        if not per[t]:
            continue
        fn(f'{base}/t{t}', per[t])
        disp.append(f'execute if score @s {OBJ_T} matches {t} run return run function bm:{base}/t{t}')
    fn(f'{base}/tick', disp)


HOSTS = {}                                   # (3.2n: W -> its host selector, for the heist's own send-home: phase290)
BY_PFX = {}                                  # (a follower's function folder -> its W: compsize.finalize twins its moments)
HOOKED = []                                  # (summon function, pfx, its take line: dress_late puts back what its grow dressed)
FID0 = 10                                    # (3.2l: its idle fidgets are moments 10, 11, ...)
ROLL = 0.035                                 # (a second's chance, once it stands idle by you: about one every half minute)


def _fidgets(G, R, fids):
    """(3.2l) IDLE FIDGETS for a follower on this engine (the older ones: rigpet's have fidget.py): each a short moment, played
    like an arrival on the follower it is - its host held still a moment, its parts taken and handed back after, in its rest pose.
    Started from loop/second while it stands idle by its owner (still, on the ground, not sitting, nothing hostile near)."""
    if not fids:
        return
    fn, W = G.fn, R.W
    for i, (beats, end) in enumerate(fids):
        bad = sorted({b[2] for b in beats if b[0] == 'pose' and b[2] not in R.A.POSES})
        assert not bad, f'life: {W} fidget {i} names poses it has not got: {bad}'
        moment(G, R, f'fid{i}', beats, end,
               [f'execute as {R.psel()} run tag @s remove bm.lfp'] + ([] if R.rider else pose_lines(R, R.rest, 1.0, 4) + place_lines(R, 1, 0, 0, 0)) +
               ['scoreboard players operation #me bm.pid = @s bm.pid',
                f'execute as @e[{R.host},tag=bm.lfh,distance=..64] if score @s bm.pid = #me bm.pid run function bm:life/{W}/release', 'kill @s'])
    if 'life/fid_roll' not in G.FUNCS:
        G.wjson('bm/predicate/life/fid_roll.json', {'condition': 'minecraft:random_chance', 'chance': ROLL})
        import fidget
        G.wjson('bm/predicate/life/still.json', {'condition': 'minecraft:all_of', 'terms': [{'condition': 'minecraft:entity_properties', 'entity': 'this',
                                                'predicate': {'minecraft:flags': {'is_on_ground': True}, 'minecraft:movement': {'horizontal_speed': {'max': 0.3}}}}, fidget.AWAKE]})   # (blocks a second)
        fn('life/fid_roll', ['# (the older followers\' idle fidgets: life._fidgets)'])
        G.FUNCS['loop/second'].append('function bm:life/fid_roll')
    hover_guard = 'unless score @s bm.eme matches 1.. ' if W == 'emma' else ''
    G.FUNCS['life/fid_roll'].append(f'execute as @e[{R.host},tag=!bm.lfh] {hover_guard}if predicate bm:life/fid_roll at @s if predicate bm:life/still '
                                    f'unless data entity @s {{Sitting:1b}} if entity @a[distance=..10,gamemode=!spectator] '
                                    f'unless entity @e[type=#bm:hostile,distance=..12] run function bm:life/{W}/fidget')
    fn(f'life/{W}/fidget', (['execute if score @s bm.eme matches 1.. run return 0'] if W == 'emma' else []) +
                           ['scoreboard players operation #me bm.pid = @s bm.pid',
                            f'execute if entity @e[type=minecraft:marker,tag=bm.lfa_{W},distance=..8] run return 0',
                            f'execute unless entity @e[type={R.ptype()},tag={R.all_tag},tag=!{R.fade_tag},tag=!bm.lfp,distance=..24] run return 0',
                            'tag @s add bm.lfh', 'data merge entity @s {NoAI:1b}',
                            f'summon minecraft:marker ~ ~ ~ {{Tags:["bm.lfa","bm.lfa_{W}","bm.lfnew"]}}',
                            'tp @e[type=minecraft:marker,tag=bm.lfnew,distance=..1,limit=1] ~ ~ ~ ~ 0',
                            f'scoreboard players set @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] {OBJ_T} {-2 if R.rider else -1}',
                            *(([f'execute unless entity @s[tag=bm.emgreet] run scoreboard players set @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] {OBJ_M} {FID0}',
                                f'execute if entity @s[tag=bm.emgreet] run scoreboard players set @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] {OBJ_M} {FID0 + 1}',
                                'tag @s remove bm.emgreet'] if W == 'emma' and len(fids) >= 2 else
                               [f'execute store result score @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] {OBJ_M} run random value {FID0}..{FID0 + len(fids) - 1}'])),
                            'scoreboard players operation @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] bm.pid = @s bm.pid',
                            'tag @e[type=minecraft:marker,tag=bm.lfnew] remove bm.lfnew',
                            # (out to 24: a part it hides (Apophiss's mace) can be parked well off its body)
                            f'execute as @e[type={R.ptype()},tag={R.all_tag},tag=!{R.fade_tag},tag=!bm.lfp,distance=..24] if score @s bm.pid = #me bm.pid run tag @s add bm.lfn'] +
       ([f'execute as @e[type=minecraft:item_display,tag=bm.lfn,distance=..24] run ride @s dismount'] if R.rider else []) +
       [f'execute as @e[type={R.ptype()},tag=bm.lfn,distance=..24] run function bm:life/take'])


def _extra(G, R, name, n, beats, end):
    """(3.4u) one of a follower's extra moments (Emma's rise into her Wraithfire Form): played like a fidget - its host held still,
    its parts taken and handed back after, in its rest pose - started by its own function, life/<W>/<name>, run as its host, at it.
    Returns 0 (and plays nothing) while another of its moments plays; `life/<W>/<name>` returns 1 when it starts."""
    fn, W = G.fn, R.W
    bad = sorted({b[2] for b in beats if b[0] == 'pose' and b[2] not in R.A.POSES})
    assert not bad, f'life: {W} {name} names poses it has not got: {bad}'
    moment(G, R, name, beats, end,
           [f'execute as {R.psel()} run tag @s remove bm.lfp'] + ([] if R.rider else pose_lines(R, R.rest, 1.0, 4) + place_lines(R, 1, 0, 0, 0)) +
           ['scoreboard players operation #me bm.pid = @s bm.pid',
            f'execute as @e[{R.host},tag=bm.lfh,distance=..8] if score @s bm.pid = #me bm.pid run function bm:life/{W}/release', 'kill @s'])
    fn(f'life/{W}/{name}', ['scoreboard players operation #me bm.pid = @s bm.pid',
                            f'execute if entity @e[type=minecraft:marker,tag=bm.lfa_{W},distance=..8] run return 0',
                            f'execute unless entity @e[type={R.ptype()},tag={R.all_tag},tag=!{R.fade_tag},tag=!bm.lfp,distance=..24] run return 0',
                            'tag @s add bm.lfh', 'data merge entity @s {NoAI:1b}',
                            f'summon minecraft:marker ~ ~ ~ {{Tags:["bm.lfa","bm.lfa_{W}","bm.lfnew"]}}',
                            'tp @e[type=minecraft:marker,tag=bm.lfnew,distance=..1,limit=1] ~ ~ ~ ~ 0',
                            f'scoreboard players set @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] {OBJ_T} {-2 if R.rider else -1}',
                            f'scoreboard players set @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] {OBJ_M} {n}',
                            'scoreboard players operation @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] bm.pid = @s bm.pid',
                            'tag @e[type=minecraft:marker,tag=bm.lfnew] remove bm.lfnew',
                            f'execute as @e[type={R.ptype()},tag={R.all_tag},tag=!{R.fade_tag},tag=!bm.lfp,distance=..24] if score @s bm.pid = #me bm.pid run tag @s add bm.lfn'] +
       ([f'execute as @e[type=minecraft:item_display,tag=bm.lfn,distance=..24] run ride @s dismount'] if R.rider else []) +
       [f'execute as @e[type={R.ptype()},tag=bm.lfn,distance=..24] run function bm:life/take', 'return 1'])


def attach(G, R, style):
    """the follower's three moments, and the ways in: life/<W>/arrive (as the new host, at it, facing its way - its parts
    tagged bm.lfn), life/<W>/faint and life/<W>/home (as the follower's anchor part - its body - at it)"""
    fn = G.fn
    W = R.W
    for m in MOMENTS:                                  # (every pose a moment names is one this follower has)
        if style.get(m) is None:                           # (a moment it never has - Pearlman can't be knocked out)
            continue
        bad = sorted({b[2] for b in style[m][0] if b[0] == 'pose' and b[2] not in R.A.POSES})
        assert not bad, f'life: {W} {m} names poses it has not got: {bad}'
    _setup(G)
    if R.pfx:
        BY_PFX[R.pfx] = W
    tagall = f'tag=bm.lfa_{W}'
    fn(f'life/{W}/run', ['scoreboard players operation #me bm.pid = @s bm.pid',
                         # (3.4p: a going moment's parts are faded, an arrival's and a fidget's aren't: so the old follower's
                         #  going-home, still playing, never takes - and at its end kills - the new one called a moment later)
                         f'execute if score @s {OBJ_M} matches 2..4 as @e[type={R.ptype()},tag={R.all_tag},tag=bm.lfp,tag={R.fade_tag},distance=..64] if score @s bm.pid = #me bm.pid run tag @s add bm.lfs',
                         f'execute unless score @s {OBJ_M} matches 2..4 as @e[type={R.ptype()},tag={R.all_tag},tag=bm.lfp,tag=!{R.fade_tag},distance=..64] if score @s bm.pid = #me bm.pid run tag @s add bm.lfs',
                         'execute as @a if score @s bm.pid = #me bm.pid run tag @s add bm.lfo'] +
       ([f'execute as @e[type=minecraft:block_display,tag={R.blocks["tag"]},distance=..64] if score @s bm.pid = #me bm.pid run tag @s add bm.lfs'] if R.blocks else []) +
       (['scoreboard players set #lff bm.rng 0', f'execute as @a[tag=bm.lfo] run scoreboard players operation #lff bm.rng = @s {R.form[0]}'] if R.form else []) +
       [f'execute if score @s {OBJ_M} matches {n} run function bm:life/{W}/{m}/tick' for m, n in MOMENTS.items() if style.get(m) is not None] +
       [f'execute if score @s {OBJ_M} matches {FID0 + i} run function bm:life/{W}/fid{i}/tick' for i in range(len(style.get('fidgets') or ()))] +
       [f'execute if score @s {OBJ_M} matches {EXTRA0 + i} run function bm:life/{W}/{x}/tick' for i, x in enumerate(style.get('extra') or {})] +
       ['tag @a[tag=bm.lfo] remove bm.lfo', 'tag @e[tag=bm.lfs] remove bm.lfs'])
    G.FUNCS['life/tick'].append(f'execute if entity @s[{tagall}] run return run function bm:life/{W}/run')
    # ARRIVE: the host held still, invulnerable, until its entrance ends; then the parts are handed back
    a_beats, a_end = style['arrive']
    moment(G, R, 'arrive', a_beats, a_end,
           [f'execute as {R.psel()} run tag @s remove bm.lfp'] + ([] if R.rider else pose_lines(R, R.rest, 1.0, 4) + place_lines(R, 1, 0, 0, 0)) +
           ['scoreboard players operation #me bm.pid = @s bm.pid',
            f'execute as @e[{R.host},tag=bm.lfh,distance=..64] if score @s bm.pid = #me bm.pid run function bm:life/{W}/release', 'kill @s'])
    fn(f'life/{W}/release', ['tag @s remove bm.lfh', 'data merge entity @s {NoAI:0b,Invulnerable:0b}'] +
       (['tag @s add bm.lfr', f'execute as {R.psel()} run ride @s mount @e[{R.host},tag=bm.lfr,limit=1]', 'tag @s remove bm.lfr']   # (back on its seat, in its own rest pose)
        + list(R.rider['rest']) if R.rider else []))
    # (3.4m) WITH THE MOD, A WALK-IN: the new host is only marked (bm.lfwalk, and which follower it is: bm.lfw_<W>) and keeps its
    #  AI; the mod (life/Arrivals) sets it down on the ground a few strides behind you, its parts with it, and it runs to you
    #  for real - over the ground, not floating in a line through the air. Where there's no good spot, or for a follower that
    #  doesn't walk, the mod runs this function again as the host with bm.lfnowalk, and the entrance below plays as ever.
    #  Without the mod (#present 0 - every load sets it), always the entrance below.
    walk = [] if R.rider else [f'execute if score #present bm.mod matches 1 unless entity @s[tag=bm.lfnowalk] run tag @s add bm.lfw_{W}',
                               'execute if score #present bm.mod matches 1 unless entity @s[tag=bm.lfnowalk] run return run tag @s add bm.lfwalk',
                               f'tag @s remove bm.lfw_{W}', 'tag @s remove bm.lfnowalk']
    fn(f'life/{W}/arrive', walk + ['tag @s add bm.lfh', 'data merge entity @s {NoAI:1b,Invulnerable:1b}',
                            f'summon minecraft:marker ~ ~ ~ {{Tags:["bm.lfa","bm.lfa_{W}","bm.lfnew"]}}',
                            'tp @e[type=minecraft:marker,tag=bm.lfnew,distance=..1,limit=1] ~ ~ ~ ~ 0',
                            f'scoreboard players set @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] {OBJ_T} -1',
                            f'scoreboard players set @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] {OBJ_M} 1',
                            'scoreboard players operation @e[type=minecraft:marker,tag=bm.lfnew,distance=..1] bm.pid = @s bm.pid',
                            'tag @e[type=minecraft:marker,tag=bm.lfnew] remove bm.lfnew'] +
       ([f'execute as @e[type=minecraft:item_display,tag=bm.lfn,distance=..4] run ride @s dismount'] if R.rider else []) +
       [f'execute as @e[type={R.ptype()},tag=bm.lfn,distance=..4] run function bm:life/take'])
    _fidgets(G, R, style.get('fidgets') or ())
    for i, (x, (beats, end)) in enumerate((style.get('extra') or {}).items()):
        _extra(G, R, x, EXTRA0 + i, beats, end)
    # FAINT and HOME: from the body part, the anchor goes where the host stood (its joint, undone), facing its way
    ax, ay, az = R.A.PIVOT[R.anchor]
    for m in ('faint', 'home', 'home_e'):
        if style.get(m) is None:
            continue
        beats, end = style[m]
        moment(G, R, m, beats, end, ([f'tp {R.psel()} ~ ~-500 ~'] if R.mob else []) + [f'kill {R.psel()}'] + (['kill @e[type=minecraft:block_display,tag=bm.lfs]'] if R.blocks else []) + ['kill @s'])
        fn(f'life/{W}/{m}', ['scoreboard players operation #me bm.pid = @s bm.pid',
                            f'execute rotated as @s rotated ~ 0 positioned ^{ax * R.U:.4f} ^{-ay * R.U:.4f} ^{az * R.U:.4f} run '
                            f'summon minecraft:marker ~ ~ ~ {{Tags:["bm.lfnew"]}}',
                            f'execute rotated as @s rotated ~ 0 positioned ^{ax * R.U:.4f} ^{-ay * R.U:.4f} ^{az * R.U:.4f} run tp @e[type=minecraft:marker,tag=bm.lfnew,distance=..1,limit=1] ~ ~ ~ ~ 0',
                            f'execute as @e[type=minecraft:marker,tag=bm.lfnew,distance=..8] run function bm:life/{W}/{m}_anchor',
                            f'execute as @e[type={R.ptype()},tag={R.all_tag},distance=..64] if score @s bm.pid = #me bm.pid at @s run function bm:life/{W}/give'] +
           ([f'execute as @e[type=minecraft:block_display,tag={R.blocks["tag"]},distance=..64] if score @s bm.pid = #me bm.pid run tag @s add bm.lfp'] if R.blocks else []))
        fn(f'life/{W}/{m}_anchor', ['tag @s remove bm.lfnew', 'tag @s add bm.lfa', f'tag @s add bm.lfa_{W}', 'scoreboard players operation @s bm.pid = #me bm.pid',
                                    f'scoreboard players set @s {OBJ_M} {MOMENTS[m]}', f'scoreboard players set @s {OBJ_T} {-2 if R.rider else -1}'])
        # (from the follower's host, wherever it is: its body part starts it)
        # (3.4u: its going home in its form - Emma ethereal or in Wraithfire - when the host says it's in it: style['home_e_if'])
        alt = [f'execute {style["home_e_if"]} run return run function bm:life/{W}/home_e_host'] if m == 'home' and style.get('home_e') and style.get('home_e_if') else []
        fn(f'life/{W}/{m}_host', alt + ['scoreboard players operation #me bm.pid = @s bm.pid',
                                 f'execute as @e[type={R.ptype()},tag={R.part_tag(R.anchor)},tag={R.all_tag},tag=!{R.fade_tag},distance=..64] if score @s bm.pid = #me bm.pid at @s run return run function bm:life/{W}/{m}'])
    fn(f'life/{W}/give', [f'tag @s add {R.fade_tag}', 'tag @s add bm.lfp', 'tag @s remove bm.pfade'] + (
        # (off its seat - where it rode, the seat's height over the feet - set down at the feet, the same height added to its
        #  offset at once: it doesn't move. A tick later the moment starts from there.)
        ['ride @s dismount', 'data merge entity @s {teleport_duration:0,interpolation_duration:0}', f'tp @s ~ ~-{R.rider["top"]} ~',
         'execute store result score #lfy bm.rng run data get entity @s transformation.translation[1] 1000',
         f'scoreboard players add #lfy bm.rng {round(R.rider["top"] * 1000)}',
         'execute store result entity @s transformation.translation[1] float 0.001 run scoreboard players get #lfy bm.rng'] if R.rider else []))


def hook(G, R, new, sel2, go=None, pre=None, summon=None):
    """wire a follower's own lifecycle to its moments (rigpet's followers, and the older rigfol-built ones that share its shape:
    {pfx}/summon_here, tick, check, fell, dismiss, go): its arrival plays instead of the grow-and-burst pop, its faint instead
    of the fade where it fell, its going home instead of the fade on dismiss / go - and the goodbye the dismiss used to say is
    the home moment's own now. new: the tag its summon_here gives the new host and parts; sel2: the host its dismiss sends; go: its
    follow rules' send-off (default {pfx}/go); pre: what its own fade did besides its body (Emma puts down whoever she carries) -
    {pfx}/unhook, run before each moment; summon: the function that makes it (default {pfx}/summon_here)."""
    W, pfx, F = R.W, R.pfx, G.FUNCS
    HOSTS[W] = R.host
    sh = F[summon or f'{pfx}/summon_here']
    take = f'execute as @e[type=minecraft:item_display,tag={new},distance=..4] run tag @s add bm.lfn'
    arrive = f'execute rotated ~180 0 as @e[{R.host},tag={new},limit=1,sort=nearest] positioned as @s run function bm:life/{W}/arrive'
    j = [k for k, l in enumerate(sh) if l.endswith(f'run function bm:{pfx}/burst')]
    assert len(j) <= 1, f'life.hook {W}: its summon bursts {len(j)} times'
    if f'function bm:{pfx}/grow' in sh:                         # (its pop - grown from nothing - is the arrival's now)
        g = sh.index(f'function bm:{pfx}/grow')
        sh[g] = take
    elif j:                                                      # (no grow: the parts are taken just before it would burst)
        sh.insert(j[0], take)
        g, j = j[0], [j[0] + 1]
    else:                                                        # (neither: just before its new parts stop being new)
        g = next(k for k, l in enumerate(sh) if l.startswith('tag @e[') and l.endswith(f'remove {new}'))
        sh.insert(g, take)
    if j:
        sh[j[0]] = arrive
    else:
        sh.insert(g + 1, arrive)
    HOOKED.append((summon or f'{pfx}/summon_here', pfx, take))
    sh[:] = [l for l in sh if not (l.startswith('particle ') or l.startswith('playsound ') or l.startswith('execute positioned ~ ~ ~ run particle '))]   # (the old pop's sparkle: the arrival has its own)
    F[f'{pfx}/tick'].insert(1, 'execute if entity @s[tag=bm.lfh] run return 0')      # (held while it arrives - after its first line, which others look for)
    F[f'{pfx}/check'].insert(0, 'execute if entity @s[tag=bm.lfp] run return 0')     # (a part in a moment isn't lost, however far it reaches)
    for k, l in enumerate(F['tick']):                    # (nor counted down and cleared by its own fade - the moment takes it away)
        if (l.startswith('kill @e[') or l.startswith('scoreboard players remove @e[')) and f'tag={R.fade_tag}]' in l:
            F['tick'][k] = l.replace(f'tag={R.fade_tag}]', f'tag={R.fade_tag},tag=!bm.lfp]')
    ht = R.host.split(',')[0]
    if pre:
        G.fn(f'{pfx}/unhook', pre)

    def swap(f, old, new_line, unhook=f'function bm:{pfx}/unhook'):
        L = F[f]
        assert old in L, f'life.hook {W}: {f} has no line {old!r}'
        i = L.index(old)
        L[i:i + 1] = ([unhook] if pre else []) + [new_line]
    swap(f'{pfx}/fell', f'function bm:{pfx}/fade', f'function bm:life/{W}/faint')
    host = f'execute as @e[{ht},tag={sel2}] at @s run function bm:'
    swap(f'{pfx}/dismiss', f'{host}{pfx}/fade', f'{host}life/{W}/home_host', unhook=f'{host}{pfx}/unhook')
    dm = F[f'{pfx}/dismiss']
    dm[:] = [l for l in dm if not l.startswith('title @s actionbar')]               # (its home moment says its own goodbye)
    go = go or f'{pfx}/go'
    if go in F:                                                                      # (sent off by the follow rules - not every older follower has it)
        swap(go, f'function bm:{pfx}/fade', f'function bm:life/{W}/home_host')


def _setup(G):
    if 'life/tick' in G.FUNCS:
        return
    fn = G.fn
    G.FUNCS['load'][-1:-1] = [f'scoreboard objectives add {OBJ_T} dummy', f'scoreboard objectives add {OBJ_M} dummy']
    G.OBJECTIVES += [OBJ_T, OBJ_M]
    fn('life/tick', [f'scoreboard players add @s {OBJ_T} 1',
                     f'execute if score @s {OBJ_T} matches {SAFETY}.. run return run function bm:life/expire'])
    fn('life/all', ['execute as @e[type=minecraft:marker,tag=bm.lfa] at @s run function bm:life/tick'])
    G.FUNCS['tick'].append('function bm:life/all')
    fn('life/take', ['tag @s remove bm.lfn', 'tag @s add bm.lfp'])
    fn('life/expire', ['scoreboard players operation #me bm.pid = @s bm.pid',
                       'execute as @e[type=minecraft:item_display,tag=bm.lfp,distance=..64] if score @s bm.pid = #me bm.pid run kill @s',
                       'execute as @e[type=minecraft:wither_skeleton,tag=bm.lfp,distance=..64] if score @s bm.pid = #me bm.pid at @s run tp @s ~ ~-500 ~',
                       'execute as @e[type=minecraft:wither_skeleton,tag=bm.lfp] if score @s bm.pid = #me bm.pid run kill @s', 'kill @s'])
    G.FUNCS['admin/uninstall'].insert(0, 'kill @e[type=minecraft:marker,tag=bm.lfa]')


def dress_late(G):
    """(compsize.finalize, after every phase) a hooked summon no longer runs its grow - the arrival took its place - so the
    looks other phases dress onto grow (a wardrobe pick: phase78, phase99, phase138) went with it, and a follower called with a
    costume on came out in its plain look (t148). Each such call is put back in the summon, just after its new parts are taken
    (their selection tags still on them), before the arrival plays."""
    n = 0
    for summon, pfx, take in HOOKED:
        sh, grow = G.FUNCS.get(summon), G.FUNCS.get(f'{pfx}/grow', [])
        if not sh or take not in sh:
            continue
        extra = [l for l in grow if re.fullmatch(r'function bm:[\w/]*dress[\w/]*', l) and l not in sh]
        i = sh.index(take) + 1
        sh[i:i] = extra
        n += len(extra)
    return n


def sizes(G, late, objs):
    """(compsize.finalize) a follower with a size toggle: its moments' ticks twinned at the other size, played when its owner
    has that size on (the anchor tagged bm.lfz each tick from the owner's choice) - so a kaiju at full size faints at full size"""
    import compsize as CS
    n = 0
    for pfx, k, tag, _ in late:
        W = BY_PFX.get(pfx)
        if not W or pfx not in objs:
            continue
        names = sorted(f for f in G.FUNCS if re.fullmatch(rf'life/{W}/(arrive|faint|home|home_e|fid\d+)/t\d+', f))
        n += CS.twin(G, names, k, 'bm.lfz')
        run = G.FUNCS[f'life/{W}/run']
        i = next(j for j, l in enumerate(run) if 'tag @s add bm.lfo' in l) + 1
        run[i:i] = ['tag @s remove bm.lfz', f'execute if entity @a[tag=bm.lfo,scores={{{objs[pfx]}=1}}] run tag @s add bm.lfz']
    return n
