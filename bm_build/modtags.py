"""3.4n: LOOP LINES THAT WAIT FOR THEIR ENTITIES - a build pass (the mod's half: body/Present.java).

Most of the pack's loop lines start by finding its own entities - `execute as @e[type=...,tag=<K>] ...` - a scan of every
entity of that type, every tick, fifth tick or second, though most of the time there are none (no follower of that kind
out, no such boss, no such case placed). ~3,000 such lines.

With the Companion, each line is first asked one score: `execute unless score #<K> bm.mtag matches 0 <the rest of the line>`. The
mod keeps #<K> at 0 while no loaded entity carries tag K (and puts it to 1 the moment one is loaded or tagged, so a line later
in the same tick sees it), and the line is passed over. Without the mod the scores are never set (load resets them all), so
every line runs as before. The lines keep their place in the loops: nothing runs in a different order.

A line takes the check only when its first selector must find an entity for it to do anything (the line starts with
`as`, `at` or `if entity` on it, after nothing but score tests), and that selector names a non-player type and a tag."""
import re

LOOPS = ['tick', 'loop/fast', 'loop/second']
_L = re.compile(r'^execute ((?:(?:if|unless) score \S+ \S+ matches \S+ )*)(as|at|if entity) @e\[([^\]]*)\]')
OBJ = 'bm.mtag'


def apply(G):
    F = G.FUNCS
    tags, n = set(), 0
    for loop in LOOPS:
        out = []
        for l in F[loop]:
            m = _L.match(l)
            if m:
                args = m.group(3).split(',')
                ty = next((a[5:] for a in args if a.startswith('type=') and not a.startswith('type=!')), None)
                tag = next((a[4:] for a in args if a.startswith('tag=') and not a.startswith('tag=!')), None)
                if ty and tag and ty not in ('player', 'minecraft:player') and not ty.startswith('#') and re.fullmatch(r'[\w.]+', tag):
                    out.append(f'execute unless score #{tag} {OBJ} matches 0 {l[8:]}')       # (the test folded into the line's own execute)
                    tags.add(tag); n += 1
                    continue
            out.append(l)
        F[loop][:] = out
    G.wjson('bm/mod/present.json', {'v': 1, 'tags': sorted(tags)})
    F['load'][-1:-1] = [f'scoreboard objectives add {OBJ} dummy', f'scoreboard players reset * {OBJ}']
    if 'admin/uninstall' in F: F['admin/uninstall'][-1:-1] = [f'scoreboard objectives remove {OBJ}']
    return n, len(tags)
