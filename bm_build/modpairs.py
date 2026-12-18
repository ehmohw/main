"""3.4p: PAIRS AND CHAMPION STRIKES, SKIPPED BY THE COMPANION WHILE THEY'D DO NOTHING - a build pass (the mod's half:
body/Pairs.java).

Once a second every follower out runs its pair check (p188/<w>, phase188): with its owner within 24 blocks, is one of its
partners (same owner) within 16? Each partner present runs that pair's moment (p188/pair/*). And every Champion runs its strike
check (p226/sec/<w>, phase226): count its cooldown down; then, unless it's sitting, ridden, mid-strike or otherwise held back,
with a hostile within 12 blocks and its owner within 32, it strikes.

Nearly every second the answer is "nothing": no partner near, the cooldown still running, no hostile about. With the Companion
those cheap answers are worked out in Java from what this pass reads out of the very functions the pack built
(bm/mod/pairs.json); the pack's function runs, as the follower and at it, only when it might do something, and it makes every
check again itself. The cooldown (bm.prcd) is counted down on the pack's own score.

A function is taken over only when it is exactly the shape below; any other is left to the pack. Its loop/second line keeps
running without the mod: gated `unless score #pairs bm.mod matches 1` (or #strikes; the mod sets them each tick, the pack's load
resets them). `#nopairs bm.mod 1` and `#nostrikes bm.mod 1` hand them back to the pack (A/B)."""
import re

_PAIR_LINE = re.compile(r'^execute (?:unless score #[\w.]+ bm\.mtag matches 0 )?as @e\[type=([\w:]+),tag=([\w.]+),tag=!bm\.ffpet\] at @s run function bm:p188/(\w+)$')
_STRIKE_LINE = re.compile(r'^execute (?:unless score #[\w.]+ bm\.mtag matches 0 )?as @e\[type=([\w:]+),tag=([\w.]+),tag=bm\.champ\] at @s run function bm:p226/sec/(\w+)$')
PAIR_HEAD = ['execute store result score #fmode bm.rng run scoreboard players get @s bm.fmode',
             'scoreboard players operation #fmp bm.rng = @s bm.pid',
             'execute store result score #fpart bm.rng if entity @s[tag=bm.fnop]',
             'scoreboard players operation #me bm.pid = @s bm.pid',
             'execute on owner if entity @s[distance=..24] run tag @s add bm.p188o',
             'execute unless entity @a[tag=bm.p188o] run return 0']
PAIR_END = 'tag @a remove bm.p188o'


def _pair_trio(n, ty, tag, gate, nots=()):
    g = f'execute unless score #{tag} bm.mtag matches 0 ' if gate else 'execute '
    nt = ''.join(f',tag=!{t}' for t in nots)
    return [f'scoreboard players set #p_{n} bm.rng 0',
            f'{g}as @e[type={ty},tag={tag}{nt},distance=..16] if score @s bm.pid = #me bm.pid run scoreboard players set #p_{n} bm.rng 1',
            f'execute if score #p_{n} bm.rng matches 1 run function bm:p188/pair/{n}']


def read_pair(ls):
    """the partners a pair check looks for, or None if it isn't the usual shape"""
    if len(ls) < len(PAIR_HEAD) + 1 or ls[:len(PAIR_HEAD)] != PAIR_HEAD or ls[-1] != PAIR_END:
        return None
    body = ls[len(PAIR_HEAD):-1]
    if len(body) % 3:
        return None
    out = []
    for i in range(0, len(body), 3):
        m = re.fullmatch(r'scoreboard players set #p_(\w+) bm\.rng 0', body[i])
        m2 = re.fullmatch(r'execute (unless score #[\w.]+ bm\.mtag matches 0 )?as @e\[type=([\w:]+),tag=([\w.]+)((?:,tag=![\w.]+)*),distance=\.\.16\] .*', body[i + 1])
        if not (m and m2):
            return None
        n, gate, ty, tag = m.group(1), bool(m2.group(1)), m2.group(2), m2.group(3)
        nots = [t for t in m2.group(4).split(',tag=!') if t]
        if _pair_trio(n, ty, tag, gate, nots) != body[i:i + 3]:
            return None
        out.append(dict(n=n, type=ty, tag=tag, nots=nots))
    return out


STRIKE_CD = 'execute if score @s bm.prcd matches 1.. run return run scoreboard players remove @s bm.prcd 1'
STRIKE_SIT = 'execute if data entity @s {Sitting:1b} run return 0'
STRIKE_RIDE = 'execute on passengers if entity @s[type=minecraft:player] run return 0'
STRIKE_FOE = 'execute unless entity @e[type=#bm:hostile,tag=!bm.npc,tag=!bm.wil_body,distance=..12,sort=nearest,limit=1,tag=!bm.named] run return 0'
_HOLD = re.compile(r'execute (if|unless) score @s ([\w.]+) matches (-?\d*)(\.\.)?(-?\d*) run return 0')


def read_strike(ls):
    """the score holds a strike check makes before it looks for a foe, or None if it isn't the usual shape"""
    if not ls or ls[0] != STRIKE_CD or STRIKE_FOE not in ls:
        return None
    pre = ls[1:ls.index(STRIKE_FOE)]
    if pre.count(STRIKE_SIT) != 1 or pre.count(STRIKE_RIDE) != 1:
        return None
    holds = []
    for l in pre:
        if l in (STRIKE_SIT, STRIKE_RIDE):
            continue
        m = _HOLD.fullmatch(l)
        if not m:
            return None
        neg, obj, lo, dots, hi = m.groups()
        lo = int(lo) if lo else None
        hi = (int(hi) if hi else None) if dots else lo
        if lo is None and hi is None:
            return None
        holds.append(dict(obj=obj, neg=neg == 'unless', lo=lo, hi=hi))
    return holds


def apply(G):
    F = G.FUNCS
    pairs, strikes, left, out = [], [], [], []
    for l in F['loop/second']:
        m, s = _PAIR_LINE.match(l), _STRIKE_LINE.match(l)
        if m:
            ty, tag, w = m.groups()
            r = read_pair(F.get(f'p188/{w}', []))
            if r is None or not all(f'p188/pair/{p["n"]}' in F for p in r):
                left.append('p188/' + w); out.append(l); continue
            pairs.append(dict(k=w, type=ty, tag=tag, fn=f'bm:p188/{w}', partners=r))
            out.append('execute unless score #pairs bm.mod matches 1 ' + l[8:])
        elif s:
            ty, tag, w = s.groups()
            r = read_strike(F.get(f'p226/sec/{w}', []))
            if r is None:
                left.append('p226/sec/' + w); out.append(l); continue
            strikes.append(dict(k=w, type=ty, tag=tag, fn=f'bm:p226/sec/{w}', holds=r))
            out.append('execute unless score #strikes bm.mod matches 1 ' + l[8:])
        else:
            out.append(l)
    F['loop/second'][:] = out
    G.wjson('bm/mod/pairs.json', {'v': 1, 'pairs': pairs, 'strikes': strikes})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {r['tag'] for r in pairs + strikes} | {'bm.champ'}
    F['load'][-1:-1] = ['scoreboard players reset #pairs bm.mod', 'scoreboard players reset #strikes bm.mod']
    if left: print('   left to the pack (an unusual shape):', ' '.join(left))
    return len(pairs), len(strikes), len(left)
