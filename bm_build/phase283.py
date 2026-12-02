"""3.2h: THE COMPANION MOD'S FLAG - #present bm.mod.

The datapack runs everything by itself. When the companion mod is installed it can take a feature over and do it better; the datapack
then steps aside for that feature only - and takes it back the moment the mod is gone. How it knows: on every load (a start, a reload)
the datapack sets #present bm.mod to 0; the mod sets it to 1 at the start of every server tick. Remove the mod, and nothing sets it
again: 0, and the datapack's own way runs. (The flag lives in the world's scoreboard, so it must be cleared on load - a 1 left from
the last session with the mod must never outlive the mod.)
A feature the mod takes over tests `execute if score #present bm.mod matches 1` before stepping aside; the mod keeps every bit of a
follower's state in the datapack's own scores, tags and storage, so the datapack picks up exactly where the mod left off.
Taken over so far: none of the datapack's own functions - the mod's first improvement (followers run to catch up instead of
teleporting at 12 blocks) changes vanilla's wolf behaviour, so the datapack has nothing to step aside from."""


def generate(G):
    G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.mod dummy', 'scoreboard players set #present bm.mod 0']
    G.OBJECTIVES += ['bm.mod']
    return 1
