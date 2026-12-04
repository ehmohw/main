"""3.2l: THE KIT, the datapack's side (the mod's gear/Kit.java does the rest) - the owner: "use the companion mod to add more
functionality to appropriate armor sets without making them incredibly overpowered. You may also do this with duo/trio buffs,
signature attacks, etc".

The mod reads the armour sets from their own items (bm_set) and a follower's signature move from bm.ksg (atk.sig); what it can't
see is which followers are in a pair or a trio just now - that's here: every second a pair (phase188's engine) or a trio
(phase100's) runs, its followers are marked (bm.mduo / bm.mtrio: 3, counted down each second, so it lapses ~2 s after they part).
Only with the mod (#present bm.mod): without it nothing is marked, and nothing reads the marks.
"""
import phase100 as P100
import phase188 as P188

MOD = 'score #present bm.mod matches 1'


def generate(G):
    F = G.FUNCS
    for o in ('bm.mduo', 'bm.mtrio'):
        F['load'][-1:-1] = [f'scoreboard objectives add {o} dummy']
        G.OBJECTIVES.append(o)
    n = 0
    # ---- the pairs: as the pair's first follower, at it (#me bm.pid its summoner's), each second the pair holds
    for k, (a, b, *_r) in P188.PAIRS.items():
        f = f'p188/pair/{k}'
        if f not in F: continue
        typ, tag = P100.WHO[b]
        F[f][0:0] = [f'execute if {MOD} run scoreboard players set @s bm.mduo 3',
                     f'execute if {MOD} as @e[type=minecraft:{typ},tag={tag},distance=..16] if score @s bm.pid = #me bm.pid run scoreboard players set @s bm.mduo 3']
        n += 1
    # ---- the trios: as their player (tagged bm.trme, so p100/is_mine knows the three as theirs), each second it holds
    for k, (_nm, _c, mem, *_r) in P100.TRIOS.items():
        f = f'p100/{k}'
        if f not in F: continue
        F[f][0:0] = [f'execute if {MOD} as @e[type=minecraft:{P100.WHO[m][0]},tag={P100.WHO[m][1]},distance=..24] if function bm:p100/is_mine '
                     f'run scoreboard players set @s bm.mtrio 3' for m in mem]
        n += 1
    F['loop/second'] += [f'execute if {MOD} run scoreboard players remove @e[scores={{bm.mduo=1..}}] bm.mduo 1',
                         f'execute if {MOD} run scoreboard players remove @e[scores={{bm.mtrio=1..}}] bm.mtrio 1']
    return n
