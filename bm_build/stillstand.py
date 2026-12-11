"""3.4g: STATUES ON STANDS - a build pass over every rig's animation.

The owner: "armor stand followers shouldn't move at all - they're essentially statues for display only". A follower on an
armor stand (phase296: its host tagged bm.sdpet) keeps its rig's own animation (idle cycle, fidgets, walk/sit states) only
while its bm.sdmv score runs (phase296 sets it when it arrives, sits, stands or changes look, form or size, and counts it
down), so it settles into that pose and then holds it. Every function named <...>/anim is guarded; they run as the host,
so nothing else (a follower out with its owner, a framed one, a boss) is touched.

The owner, again: "Character placed on armor stands dont need to play their entry and exit animation". Going onto a stand and
coming off it, a follower's arrival and going-home moments (life.py) are run to their end in the same tick (life/ffwd: the
moment's marker ticked until the moment kills it), with #lfq set: every particle, sound and line in those moments is skipped,
so the follower is simply there, posed - and simply gone."""
import re

GUARD = 'execute if entity @s[tag=bm.sdpet] unless score @s bm.sdmv matches 1.. run return 0'


QUIET = 'execute unless score #lfq bm.rng matches 1 run '
MOMENT = re.compile(r'^life/\w+/(arrive|home)(/|_|$)')
LOUD = re.compile(r'(^|run )(particle|playsound|tellraw|title|say) ')


def apply(G):
    # arrivals and goings-home, quiet and instant when #lfq is set
    q = 0
    for name, L in G.FUNCS.items():
        if MOMENT.match(name):
            for i, l in enumerate(L):
                if LOUD.search(l) and not l.startswith(QUIET):
                    L[i] = QUIET + l; q += 1
    assert q >= 40, q
    # (stepped until the moment kills its marker: looked for in the world, since @s still answers for a marker killed this
    #  tick - and never past the moment's own limit of 240)
    G.fn('life/ffwd', ['tag @s add bm.lfff', 'function bm:life/ff_step', 'tag @e[tag=bm.lfff] remove bm.lfff'])
    G.fn('life/ff_step', ['function bm:life/tick',
                          'execute if entity @e[type=minecraft:marker,tag=bm.lfff,tag=bm.lfa,scores={bm.lft=..239},limit=1] run function bm:life/ff_step'])
    G.FUNCS['life/all'].insert(0, 'scoreboard players set #lfq bm.rng 0')       # (never left on)
    n = 0
    for name, L in G.FUNCS.items():
        if (name == 'anim' or name.endswith('/anim')) and L and L[0] != GUARD:
            L.insert(0, GUARD)
            n += 1
    assert n >= 40, n
    return n, q
