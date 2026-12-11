"""3.4g: STATUES ON STANDS - a build pass over every rig's animation.

The owner: "armor stand followers shouldn't move at all - they're essentially statues for display only". A follower on an
armor stand (phase296: its host tagged bm.sdpet) keeps its rig's own animation (idle cycle, fidgets, walk/sit states) only
while its bm.sdmv score runs (phase296 sets it when it arrives, sits, stands or changes look, form or size, and counts it
down), so it settles into that pose and then holds it. Every function named <...>/anim is guarded; they run as the host,
so nothing else (a follower out with its owner, a framed one, a boss) is touched."""

GUARD = 'execute if entity @s[tag=bm.sdpet] unless score @s bm.sdmv matches 1.. run return 0'


def apply(G):
    n = 0
    for name, L in G.FUNCS.items():
        if (name == 'anim' or name.endswith('/anim')) and L and L[0] != GUARD:
            L.insert(0, GUARD)
            n += 1
    assert n >= 40, n
    return n
