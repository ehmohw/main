"""3.4n: THE PACK'S DIMENSIONS, KEPT BY THE COMPANION - a build pass (the mod's half: body/Dims.java).

The Gilded Gutter and the Hollow Throne have their own rules for the players in them (the heist's fall-out catch and
'belong' check, strays sent out, the Gutter's gem and crew, the lair's ward, the honours tags...): lines in tick, loop/fast and
loop/second, each a scan of every player, every tick or second, though nobody is in either place most of the time.

With the Companion (#present bm.mod 1) those lines move: each pack dimension's are written to bm:mod/dim/<dim>_<tick|fast|
second>, which the mod runs - on the same beat, at the start of the tick, as the loops did - only while a player is in that
dimension. The loops keep the same lines behind `unless score #dims bm.mod matches 1` (the mod sets it each tick it runs
them, the pack's load resets it), so without the mod nothing changes. `#nodims bm.mod 1` hands them back to the loops (A/B).

A line moves when its first test is that the player is IN one of the pack's dimensions (`execute as @a[...] at @s if
dimension bm:X ...`, or `execute in bm:X as @a[...]`): with nobody there it does nothing. A line that acts on players
OUTSIDE a dimension (`unless dimension`) stays in the loops."""
import re

DIMS = ['gutter', 'hollow_throne']
LOOPS = {'tick': 'tick', 'loop/fast': 'fast', 'loop/second': 'second'}
_IN = re.compile(r'^execute (?:as @a(?:\[[^\]]*\])? at @s if dimension bm:(\w+)\b|in bm:(\w+) as @a\b)')
GATE = 'execute unless score #dims bm.mod matches 1 run '      # (the mod sets #dims 1 while it runs them; load resets it)


def apply(G):
    F = G.FUNCS
    moved = {f'{d}_{c}': [] for d in DIMS for c in LOOPS.values()}
    n = 0
    for loop, cad in LOOPS.items():
        out = []
        for l in F[loop]:
            m = _IN.match(l)
            d = m and (m.group(1) or m.group(2))
            if d in DIMS:
                moved[f'{d}_{cad}'].append(l)
                out.append(GATE + l)
                n += 1
            else:
                out.append(l)
        F[loop][:] = out
    for k, ls in moved.items(): G.fn(f'mod/dim/{k}', ls or ['return 0'])
    F['load'][-1:-1] = ['scoreboard players reset #dims bm.mod']
    return n, sum(1 for ls in moved.values() if ls)
