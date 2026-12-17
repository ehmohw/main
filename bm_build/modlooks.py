"""3.4o: THE FOLLOWERS' LOOKS, KEPT BY THE COMPANION - a build pass (the mod's half: body/Looks.java).

Every fifth tick the pack's loop/fast asks each follower out about its looks:
- its RARE AURA (phase138): `if function bm:p138/au/on_<who>` - does its owner carry bm.au_<who>? - then the aura's particles;
- its GILDED / OUTFIT / ELEMENTAL SPARKLE (phase147, phase221): `on owner if score @s bm.cos<x> matches N` - which cosmetic
  the owner picked - then that cosmetic's particles, run as the owner at the follower.
With the Companion the asking is done in Java (the owner, its tag, its scores) and only the particles - the pack's own
functions - are run, as before. The lines are gated `unless score #looks bm.mod matches 1` (the mod sets it each tick, load
resets it); #nolooks bm.mod 1 hands them back (A/B). A line is taken only in exactly these shapes."""
import re

GATE = 'execute unless score #looks bm.mod matches 1 '
_SEL = r'@e\[type=([\w:]+),tag=([\w.]+)((?:,tag=![\w.]+)*)\]'
_AURA = re.compile(r'^execute as ' + _SEL + r' if function bm:(p138/au/on_\w+) at @s run function bm:(\S+)$')
_SPARK = re.compile(r'^execute as ' + _SEL + r' at @s on owner ((?:(?:if|unless) score @s [\w.]+ matches -?\d*(?:\.\.)?-?\d* )+)run function bm:(\S+)$')
_COND = re.compile(r'(if|unless) score @s ([\w.]+) matches (-?\d*)(\.\.)?(-?\d*) ')


def sel(m):
    return {'type': m.group(1), 'tag': m.group(2), 'not': [t for t in m.group(3).split(',tag=!') if t]}


def conds(s):
    out = []
    for c in _COND.finditer(s):
        lo = int(c.group(3)) if c.group(3) else -2 ** 31
        hi = (int(c.group(5)) if c.group(5) else 2 ** 31 - 1) if c.group(4) else lo
        out.append({'neg': c.group(1) == 'unless', 'obj': c.group(2), 'min': lo, 'max': hi})
    return out


def apply(G):
    F = G.FUNCS
    aura, spark, out = [], [], []
    for l in F['loop/fast']:
        m = _AURA.match(l)
        if m:
            on = F.get(m.group(4), [])
            t = len(on) == 2 and on[1] == 'return 0' and re.fullmatch(r'execute on owner if entity @s\[tag=([\w.]+)\] run return 1', on[0])
            if t and m.group(5) in F:
                aura.append(dict(sel(m), owner_tag=t.group(1), fn='bm:' + m.group(5)))
                out.append(GATE + l[8:]); continue
        m = _SPARK.match(l)
        if m and m.group(5) in F:
            spark.append(dict(sel(m), conds=conds(m.group(4)), fn='bm:' + m.group(5)))
            out.append(GATE + l[8:]); continue
        out.append(l)
    F['loop/fast'][:] = out
    G.wjson('bm/mod/looks.json', {'v': 1, 'aura': aura, 'spark': spark})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {a['tag'] for a in aura + spark}
    F['load'][-1:-1] = ['scoreboard players reset #looks bm.mod']
    return len(aura), len(spark)
