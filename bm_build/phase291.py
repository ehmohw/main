"""3.2m: WHERE A FOLLOWER ARRIVES - the owner: "follower's, when summoned, spawn right on top of the player, ruining the ability to see
their summoning animation", and "a lot of the time, the followers also run in or spawn in floating off of the ground ... on flat
land, they walk in floating".

Every follower's {pfx}/summon tried one spot, `positioned ^ ^ ^2` (or 1.2) from the player - a spot that follows the player's
pitch: looking down at the ground (as you do using an item) it was inside the ground, so the summon fell back to the player's own
feet; looking up it was in the air, and the arrival holds its host with NoAI (no gravity) for the whole entrance, so it hung there.

Now each goes through p291/go: the player's facing, level (pitch ignored); three blocks out, then two and a half, two, then out
to either side, then behind, then one and a half; at each, the floor found from two blocks above to three below (room for its
body: two clear blocks on something solid), the follower set down ON it. Nowhere at all: where the player stands, as before.
Runs late: after every phase that writes a summon (a new follower's included - it matches the shape, not a list).
"""
import re

PAT = re.compile(r'^execute (?:at @s )?positioned \^[-\d.]* \^[-\d.]* \^[-\d.]* (?:if block ~ ~\d? ~ #bm:grap_pass )+run return run function (bm:\S+)$')
SPOTS = [(0, 3), (0, 2.5), (0, 2), (1.6, 2.2), (-1.6, 2.2), (2.2, 0.6), (-2.2, 0.6), (0, -2.2), (0, 1.5)]
LEVELS = [0, 1, -1, -2, 2, -3]                   # (the floor nearest the player's own level first)


def generate(G):
    F = G.FUNCS
    fn = G.fn
    n = 0
    for name, L in list(F.items()):
        if not name.endswith('/summon') or len(L) < 2:
            continue
        ms = [PAT.match(l) for l in L[:-1]]
        if not all(ms) or len({m.group(1) for m in ms}) != 1:
            continue
        t = ms[0].group(1)
        if L[-1] != f'function {t}':
            continue
        F[name] = [f'function bm:p291/go {{f:"{t}"}}']
        n += 1
    assert n >= 50, f'p291: only {n} summons found'
    # (a spot: from it, the levels in turn - two clear blocks on one that isn't, the follower at the block's floor)
    room = 'if block ~ ~ ~ #bm:grap_pass if block ~ ~1 ~ #bm:grap_pass unless block ~ ~-1 ~ #bm:grap_pass'
    fn('p291/at', [f'$execute positioned ~ ~{dy} ~ align y {room} run return run function bm:p291/do {{f:"$(f)"}}' for dy in LEVELS])
    fn('p291/do', ['scoreboard players set #p291 bm.rng 1', '$function $(f)'])
    fn('p291/go', ['scoreboard players set #p291 bm.rng 0'] +
       [f'$execute if score #p291 bm.rng matches 0 rotated ~ 0 positioned ^{x} ^ ^{z} run function bm:p291/at {{f:"$(f)"}}' for x, z in SPOTS] +
       ['$execute if score #p291 bm.rng matches 0 run function $(f)'])
    return n
