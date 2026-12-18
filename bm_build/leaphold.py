"""3.4p: a leap outlives its move's timer (Bloo's pounce, among others).

A rig follower's move runs on a countdown (`bm.<q>x`, counted down in `<pfx>/act_tick`). A leap (`<pfx>/k/*`, `bm.kd`) can
still be in the air when that countdown ends, and with the move "over" the chase and the other moves start mid-air and cut
the leap short: Bloo's pounce landed 2.8 blocks off its foe and missed. So the countdown waits at 1 until the leap lands.
(No move's frame fires at 1 or 0, so holding there triggers nothing.)"""
import re

_FIRST = re.compile(r'^scoreboard players remove @s (bm\.\w+x) 1$')


def apply(G):
    F, n = G.FUNCS, 0
    for k, body in F.items():
        if not k.endswith('/act_tick') or not body:
            continue
        m = _FIRST.match(body[0])
        if not m:
            continue
        hold = f'execute if score @s {m.group(1)} matches ..0 if score @s bm.kd matches 1.. run scoreboard players set @s {m.group(1)} 1'
        if hold not in body:
            body.insert(1, hold); n += 1
    return n
