"""3.4o: THE FOLLOWERS' FACES, KEPT BY THE COMPANION - a build pass (the mod's half: body/Faces.java).

Every follower with a face (phase95 and the phases that joined it: 58 of them) has a controller in the pack's tick: each tick
it reads its host's Health from NBT, every half second looks for a foe within 10 blocks, counts down its face timer and blink
clock, works out its calm face (low on health, fighting, drowsy sitting at night...) and, when the face changes and once a
second besides, scans every item display for its head to keep the face shown.

With the Companion that per-tick work is done in Java, from what this pass reads out of the very functions the pack built
(bm/mod/faces.json): the host's tag, the foe selector, the calm face's rules, the head's selector. The mod still calls the
pack's own functions for the moments: greet, ouch, startle, blink (and its moods), Leo's look at his summoner, and `set`,
which puts a face on a head. Same scores, same functions - the pack's face_cmd and every other phase that shows a face
(bm.fxe / bm.fxt) work the same either way.

A follower is taken over only when its tick, calm and apply are exactly the shapes below; any other is left to the pack.
The tick lines keep running without the mod: they're gated `unless score #faces bm.mod matches 1` (the mod sets it each
tick it runs them, the pack's load resets it). `#noface bm.mod 1` hands every face back to the pack (A/B)."""
import re

GATE = 'execute unless score #faces bm.mod matches 1 '
_LINE = re.compile(r'^execute as @e\[type=([\w:]+),tag=([\w.]+)\] at @s run function bm:(p95/(\w+)/)tick$')
HEAD = ['execute store result score #fmode bm.rng run scoreboard players get @s bm.fmode',
        'scoreboard players operation #fmp bm.rng = @s bm.pid',
        'execute store result score #fpart bm.rng if entity @s[tag=bm.fnop]']
_FOE = re.compile(r'^execute if score #fxk bm\.fxt matches 0 store success score @s bm\.fxc if entity (@e\[[^\]]*\])$')
_SET = re.compile(r'^execute (.+ )?run scoreboard players set @s bm\.fxe (-?\d+)$')
_COND = re.compile(r'(if|unless) score (@s|#\w+) ([\w.]+) matches (-?\d*)(\.\.)?(-?\d*) ')
_APPLY = re.compile(r'^execute as @e\[([^\]]*)\] if score @s bm\.pid = #me bm\.pid unless score @s bm\.fxa = #fx bm\.rng run function bm:(\S+)$')


def tick_shape(p, foe, owner):
    return HEAD + [
        'execute store result score #h bm.rng run data get entity @s Health 10',
        f'execute unless score @s bm.fxh matches -2147483648.. run function bm:{p}greet',
        f'execute if score #h bm.rng < @s bm.fxh run function bm:{p}ouch',
        'scoreboard players operation @s bm.fxh = #h bm.rng',
        f'execute if score #fxk bm.fxt matches 0 store success score @s bm.fxc if entity {foe}',
        f'execute if score #fxk bm.fxt matches 10 store success score @s bm.fxc if entity {foe}',
        f'execute if score @s bm.fxc matches 1 unless score @s bm.fxp matches 1 run function bm:{p}startle',
        'scoreboard players operation @s bm.fxp = @s bm.fxc'] + \
        ([f'execute if score #fxk bm.fxt matches 5 run function bm:{p}owner'] if owner else []) + [
        'execute if score @s bm.fxt matches 1.. run scoreboard players remove @s bm.fxt 1',
        f'execute unless score @s bm.fxt matches 1.. run function bm:{p}calm',
        f'execute unless score @s bm.fxe = @s bm.fxl run return run function bm:{p}apply',
        f'execute if score #fxk bm.fxt matches 0 run function bm:{p}apply']


def calm_rules(p, ls):
    """the calm face as rules: [{c: [conds], v: face}] - None if it isn't the usual shape"""
    if len(ls) < 4 or ls[0] != 'scoreboard players remove @s bm.fxb 1' or \
            ls[1] != f'execute if score @s bm.fxb matches ..0 run return run function bm:{p}blink':
        return None
    m = re.fullmatch(r'scoreboard players set @s bm\.fxe (-?\d+)', ls[2])
    m2 = re.fullmatch(r'execute store result score #mx bm\.rng run attribute @s minecraft:max_health get ([\d.]+)', ls[3])
    if not (m and m2):
        return None
    rules = []
    for l in ls[4:]:
        s = _SET.match(l)
        if not s:
            return None
        rest, conds = (s.group(1) or ''), []
        while rest:
            if rest.startswith('if score #h bm.rng <= #mx bm.rng '):
                conds.append({'low': 1}); rest = rest[33:]; continue
            if rest.startswith('if data entity @s {Sitting:1b} '):
                conds.append({'sit': 1}); rest = rest[31:]; continue
            c = _COND.match(rest)
            if not c:
                return None
            lo = int(c.group(4)) if c.group(4) else -2 ** 31
            hi = (int(c.group(6)) if c.group(6) else 2 ** 31 - 1) if c.group(5) else lo
            conds.append({'neg': c.group(1) == 'unless', 'who': c.group(2), 'obj': c.group(3), 'min': lo, 'max': hi})
            rest = rest[c.end():]
        rules.append({'c': conds, 'v': int(s.group(2))})
    return {'base': int(m.group(1)), 'scale': float(m2.group(1)), 'rules': rules}


def head_sel(args):
    ty, tags, nots = None, [], []
    for a in args.split(','):
        if a.startswith('type=') and not a.startswith('type=!'): ty = a[5:]
        elif a.startswith('tag=!'): nots.append(a[5:])
        elif a.startswith('tag='): tags.append(a[4:])
        else: return None
    return ty and tags and {'type': ty, 'tags': tags, 'not': nots}


def apply(G):
    F = G.FUNCS
    folk, left, out = [], [], []
    for l in F['tick']:
        m = _LINE.match(l)
        if not m:
            out.append(l); continue
        ty, tag, p, k = m.groups()
        tk = F.get(p + 'tick', [])
        fm = next((_FOE.match(x) for x in tk if _FOE.match(x)), None)
        foe = fm and fm.group(1)
        owner = any(x.endswith(f'function bm:{p}owner') for x in tk)
        body = tk[len(HEAD):] if tk[:len(HEAD)] == HEAD else None
        calm = calm_rules(p, F.get(p + 'calm', []))
        ap = F.get(p + 'apply', [])
        am = len(ap) == 4 and ap[:3] == ['scoreboard players operation @s bm.fxl = @s bm.fxe', 'scoreboard players operation #fx bm.rng = @s bm.fxe',
                                         'scoreboard players operation #me bm.pid = @s bm.pid'] and _APPLY.match(ap[3])
        head = am and head_sel(am.group(1))
        if not (foe and body is not None and tick_shape(p, foe, owner)[len(HEAD):] == body and calm and head
                and all(p + f in F for f in ('greet', 'ouch', 'startle', 'blink'))):
            left.append(k); out.append(l); continue
        folk.append({'k': k, 'type': ty, 'tag': tag, 'fn': 'bm:' + p, 'foe': foe, 'owner': owner, 'calm': calm,
                     'head': head, 'set': am.group(2)})
        out.append(GATE + l[8:])
    F['tick'][:] = out
    G.wjson('bm/mod/faces.json', {'v': 1, 'folk': folk})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {f['tag'] for f in folk} | {f['head']['tags'][-1] for f in folk}
    F['load'][-1:-1] = ['scoreboard players reset #faces bm.mod']
    if left: print('   faces left to the pack (an unusual shape):', ' '.join(left))
    return len(folk), len(left)
