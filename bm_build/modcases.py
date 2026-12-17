"""3.4o: THE DISPLAY CASES' TURNING, KEPT BY THE COMPANION - a build pass (the mod's half: body/Cases.java).

A case set to turn (sneak + use it) turns what's in it:
- a mob figurine (bm.dcmob + bm.dcmspin): every tick its Rotation read out of NBT, 3 degrees added, written back;
- a follower figurine, an item display (bm.dcmspin): `rotate @s ~3 ~` every tick;
- an item on the cushion (bm.dcspin): every second the next of six steps of a turn (its left_rotation, interpolated over 20 ticks).
With the Companion the three are done in Java (the same turn, the same scores - bm.dca); the loop lines are gated
`unless score #cases bm.mod matches 1` (the mod sets it each tick, load resets it). #nocase bm.mod 1 hands them back (A/B)."""
import re

GATE = 'execute unless score #cases bm.mod matches 1 '
MOB = 'execute as @e[tag=bm.dcmob,tag=bm.dcmspin] run function bm:p73/dcm/spin'
MOB_FN = ['execute store result score #y bm.rng run data get entity @s Rotation[0] 100', 'scoreboard players add #y bm.rng 300',
          'execute if score #y bm.rng matches 18000.. run scoreboard players remove #y bm.rng 36000',
          'execute store result entity @s Rotation[0] float 0.01 run scoreboard players get #y bm.rng']
FIG = 'execute as @e[type=minecraft:item_display,tag=bm.dcmspin] at @s run rotate @s ~3 ~'
ITEM = 'execute as @e[type=minecraft:item_display,tag=bm.dcspin] run function bm:p72/dc/spin'
_STEP = re.compile(r'^execute if score @s bm\.dca matches (\d) run data merge entity @s \{start_interpolation:0,interpolation_duration:20,'
                   r'transformation:\{left_rotation:\[(-?[\d.]+)f,(-?[\d.]+)f,(-?[\d.]+)f,(-?[\d.]+)f\]\}\}$')


def apply(G):
    F = G.FUNCS
    took = {}
    if F.get('p73/dcm/spin') == MOB_FN and MOB in F['tick']:
        took['mob'] = True
    if FIG in F['tick']:
        took['fig'] = True
    sp = F.get('p72/dc/spin', [])
    steps = [_STEP.match(l) for l in sp[2:]]
    if sp[:2] == ['scoreboard players add @s bm.dca 1', 'execute if score @s bm.dca matches 6.. run scoreboard players set @s bm.dca 0'] and \
            len(steps) == 6 and all(steps) and [int(m.group(1)) for m in steps] == list(range(6)) and ITEM in F['loop/second']:
        took['item'] = [[float(m.group(i)) for i in range(2, 6)] for m in steps]
    for loop, line, key in (('tick', MOB, 'mob'), ('tick', FIG, 'fig'), ('loop/second', ITEM, 'item')):
        if key in took:
            L = F[loop]
            L[L.index(line)] = GATE + line[8:]
    G.wjson('bm/mod/cases.json', {'v': 1, 'mob': 'mob' in took, 'fig': 'fig' in took, 'item': took.get('item')})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {'bm.dcmspin', 'bm.dcspin'}
    F['load'][-1:-1] = ['scoreboard players reset #cases bm.mod']
    return len(took)
