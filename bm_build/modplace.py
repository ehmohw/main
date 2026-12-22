"""3.4n: PARTS PLACED BY THE COMPANION - a build pass (the mod's half: body/Places.java).

A custom-modelled mob's parts are item displays the pack teleports each tick to their spots round the host: a rig's `place`
function is one line per part, `execute positioned ^x ^y ^z run tp @e[type=minecraft:item_display,tag=<sel>,tag=<role>] ~ ~ ~ ~r 0`
- every line a scan of every item display in the world (1,154 such lines over 87 rigs).

With the Companion (#present bm.mod 1), a place function now moves only its FIRST part (the root - its spot and yaw carry the
call's position and facing), marks every part of the call in one scan (bm.mpg: the call's number and the rig's table), and
returns. At the end of the tick the mod reads the marks and puts every other part where the rest of the lines would have put
it (the tables: data/bm/mod/places.json, written here from the same lines). Without the Companion - or with #noplace bm.mod
set, to compare - the lines run as ever.

A place function is taken over only when every line has that one shape (the same selector tags shared by all, one role each)
and every way it's called keeps the pitch at 0 (`rotated <yaw> 0` the last turn before the call, or a caller that's itself
called so): the mod's local axes are level ones, like the lines'."""
import re, json, collections

_LINE = re.compile(r'^execute positioned \^(-?[\d.]+) \^(-?[\d.]+) \^(-?[\d.]+) run tp @e\[type=minecraft:item_display,((?:tag=[\w.]+,?)+)\] ~ ~ ~ ~(-?[\d.]*) 0$')
_ROT = re.compile(r' (rotated (?:as \S+|\S+ \S+)|facing (?:entity \S+ \w+|\S+ \S+ \S+)|at \S+)')
MAXK = 4096


def _pure(lines):
    if len(lines) < 2: return None
    ps = []
    for l in lines:
        m = _LINE.match(l)
        if not m: return None
        tags = m.group(4).rstrip(',').replace('tag=', '').split(',')
        ps.append((tags, [float(m.group(i)) for i in (1, 2, 3)], float(m.group(5) or 0)))
    common = set(ps[0][0])
    for t, _, _ in ps: common &= set(t)
    roles = [sorted(set(t) - common) for t, _, _ in ps]
    if not common or not all(roles) or len({tuple(r) for r in roles}) != len(roles): return None
    return sorted(common), [(r, o, y) for r, (_, o, y) in zip(roles, ps)]


def apply(G):
    F = G.FUNCS
    pure = {n: p for n, ls in F.items() for p in [_pure(ls)] if p}
    calls = collections.defaultdict(list)                     # every mention of a function, by the function that mentions it
    for n, ls in F.items():
        for l in ls:
            for m in re.finditer(r'function bm:([\w/]+)\b', l):
                if m.group(1) in pure: calls[m.group(1)].append((n, l, m.start()))
    allcalls = collections.defaultdict(list)
    for n, ls in F.items():
        for l in ls:
            for m in re.finditer(r'function bm:([\w/]+)\b', l): allcalls[m.group(1)].append((n, l, m.start()))
    memo = {}

    def pinned(fn, depth=0):
        if fn in memo: return memo[fn]
        memo[fn] = False
        cs = allcalls.get(fn, [])
        if not cs or depth > 8: return False
        for g, l, at in cs:
            head = l[:at]
            if l.startswith('$') or not re.search(r'(^|run )(return run )?$', head): return False      # (a schedule, a macro, an argument)
            mods = [m.group(1) for m in _ROT.finditer(' ' + head)]
            if mods:
                if not re.fullmatch(r'rotated (?!as )\S+ 0', mods[-1]): return False
            elif not pinned(g, depth + 1): return False
        memo[fn] = True
        return True

    # (3.5: Emma's flight is placed by the pack, as in the build her model was playtested whole in)
    take = [n for n in sorted(pure) if pinned(n) and n != 'p57/place_fly']
    assert len(take) < MAXK
    tables = []
    for k, n in enumerate(take):
        sel, parts = pure[n]
        tables.append({'f': n, 'p': [{'t': r, 'o': o, 'r': y} for r, o, y in parts]})
        selector = '@e[type=minecraft:item_display,' + ','.join(f'tag={t}' for t in sel) + ']'
        G.fn(f'mod/mp/{k}', ['scoreboard players add #mpc bm.mod 4096', 'scoreboard players operation #mpv bm.mod = #mpc bm.mod',
                             f'scoreboard players add #mpv bm.mod {k}',
                             f'execute store result score {selector} bm.mpg run scoreboard players get #mpv bm.mod'])
        F[n] = F[n][:1] + [f'execute if score #present bm.mod matches 1 unless score #noplace bm.mod matches 1.. run return run function bm:mod/mp/{k}'] + F[n][1:]
    G.wjson('bm/mod/places.json', {'v': 1, 'tables': tables})
    G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.mpg dummy']
    if 'admin/uninstall' in F: F['admin/uninstall'][-1:-1] = ['scoreboard objectives remove bm.mpg']
    return len(take), sum(len(t['p']) for t in tables), len(pure) - len(take)
