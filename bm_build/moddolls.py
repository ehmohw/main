"""3.4q: THE GOLDEN DOLLS' GIFTS, RUN BY THE COMPANION ONLY WITH SOMEONE NEAR - a build pass (the mod's half: body/Dolls.java).

Once a second every golden doll set down (a marker bm.gd<N>m, phase180) gives its gift (p180/gift/<w>): an effect to players within
a few blocks and a glint of wax. With nobody within 32 blocks (the glint's own reach) that does nothing, and with the Companion
the doll waits for someone: the pack's own gift function runs, as the marker and at it, only then. A doll whose gift reaches past
32 blocks or touches anything but players is left to the pack. Gated `unless score #dolls bm.mod matches 1`; `#nodolls bm.mod 1`
hands them back to the pack (A/B)."""
import re

GATE = 'execute unless score #dolls bm.mod matches 1 '
_LINE = re.compile(r'^execute (?:unless score #[\w.]+ bm\.mtag matches 0 )?as @e\[type=minecraft:marker,tag=(bm\.gd\d+m)\] at @s run function bm:p180/gift/(\w+)$')
_PART = re.compile(r'particle minecraft:[\w]+ ~ ~[\d.]* ~ [\d.]+ [\d.]+ [\d.]+ [\d.]+ \d+')
_EFF = re.compile(r'effect give @a\[distance=\.\.(\d+(?:\.\d+)?),gamemode=!spectator\] minecraft:\w+ \d+ \d+ true')
REACH = 32


def ok(ls):
    if not ls:
        return False
    for l in ls:
        if _PART.fullmatch(l):
            continue
        m = _EFF.fullmatch(l)
        if not m or float(m.group(1)) > REACH:
            return False
    return True


def apply(G):
    F = G.FUNCS
    dolls, left, out = [], [], []
    for l in F['loop/second']:
        m = _LINE.match(l)
        if not m:
            out.append(l); continue
        tag, w = m.groups()
        if not ok(F.get(f'p180/gift/{w}', [])):
            left.append(w); out.append(l); continue
        dolls.append(dict(tag=tag, fn=f'bm:p180/gift/{w}'))
        out.append(GATE + l[8:])
    F['loop/second'][:] = out
    G.wjson('bm/mod/dolls.json', {'v': 1, 'reach': REACH, 'dolls': dolls})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {d['tag'] for d in dolls}
    F['load'][-1:-1] = ['scoreboard players reset #dolls bm.mod']
    return len(dolls), len(left)
