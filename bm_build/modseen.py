"""3.4p: THE NEW-MOB ROLLS WAIT FOR A NEW MOB - a build pass (the mod's half: body/Unseen.java).

Every second the pack looks through each kind of mob it dresses for one it hasn't seen yet
(`execute as @e[type=minecraft:zombie,tag=!bm.seen] at @s run function bm:mobs/init/zombie`, ~40 kinds), and marks it seen -
so nearly always each line scans every loaded entity for nothing.

With the Companion each such line first asks `unless score #<kind> bm.mseen matches 0`. The mod keeps that 0 while no loaded
mob of the kind is without bm.seen (it notes each one as it loads, and as bm.seen comes off one). Without the mod the scores are
never set (load resets them all) and every line runs."""
import re

LOOPS = ['tick', 'loop/fast', 'loop/second']
_L = re.compile(r'^(execute as @e\[type=minecraft:(\w+),tag=!bm\.seen\] .*)$')
OBJ = 'bm.mseen'


def apply(G):
    F = G.FUNCS
    kinds, n = set(), 0
    for loop in LOOPS:
        out = []
        for l in F.get(loop, []):
            m = _L.match(l)
            if m:
                out.append(f'execute unless score #{m.group(2)} {OBJ} matches 0 {m.group(1)[8:]}')
                kinds.add(m.group(2)); n += 1
            else:
                out.append(l)
        F[loop][:] = out
    G.wjson('bm/mod/unseen.json', {'v': 1, 'kinds': sorted(kinds)})
    F['load'][-1:-1] = [f'scoreboard objectives add {OBJ} dummy', f'scoreboard players reset * {OBJ}']
    if 'admin/uninstall' in F: F['admin/uninstall'][-1:-1] = [f'scoreboard objectives remove {OBJ}']
    return n, len(kinds)
