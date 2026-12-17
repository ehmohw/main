"""3.4n: LOOP LINES THAT WAIT FOR THEIR ITEM - a build pass (the mod's half: body/Carried.java).

~180 of the pack's loop lines look through every player for one carrying a certain item of the pack's
(`execute as @a[...] if items entity @s <slots> *[minecraft:custom_data~{bm:"<id>"}] ...`), every tick, fifth tick or second -
though most of the pack's items are in nobody's pocket most of the time.

With the Companion each such line first asks `unless score #<id> bm.mitem matches 0`. The mod keeps that 0 while no player
online carries the item anywhere about them (inventory, armour, off hand, the cursor), counting afresh at the start of each
tick. Without the mod the scores are never set (load resets them all) and every line runs. A line that tests a player
WITHOUT the item (`unless items`) is left alone. (An item picked up mid-tick is seen from the next tick: a loop line waits at
most one turn of its loop.)"""
import re

LOOPS = ['tick', 'loop/fast', 'loop/second']
_L = re.compile(r'^execute (as @a(?:\[[^\]]*\])?(?: at @s)? if items entity @s [\w.*]+ \*\[minecraft:custom_data~\{bm:"(\w+)"\}\].*)$')
OBJ = 'bm.mitem'


def apply(G):
    F = G.FUNCS
    ids, n = set(), 0
    for loop in LOOPS:
        out = []
        for l in F[loop]:
            m = _L.match(l)
            if m:
                out.append(f'execute unless score #{m.group(2)} {OBJ} matches 0 {m.group(1)}')
                ids.add(m.group(2)); n += 1
            else:
                out.append(l)
        F[loop][:] = out
    G.wjson('bm/mod/carried.json', {'v': 1, 'ids': sorted(ids)})
    F['load'][-1:-1] = [f'scoreboard objectives add {OBJ} dummy', f'scoreboard players reset * {OBJ}']
    if 'admin/uninstall' in F: F['admin/uninstall'][-1:-1] = [f'scoreboard objectives remove {OBJ}']
    return n, len(ids)
