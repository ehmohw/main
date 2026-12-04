"""3.2l: THE HARD FIGHTS, HARDER (with the companion mod) - the owner: "how can the companion mod be used to improve hard mode
difficulty and the difficulty of the dread bosses, the dread sovereign, and vexus?" ... "Go ahead and do all of this".

The mod does the work (mod/.../boss/Fights.java); this is the datapack's side of it, and every line here reads a tag only the mod
sets, or asks #present bm.mod first - so without the mod each fight is exactly as it was.

THE SWEEP     the Sovereign's sweep hits who is in its true arc (bm.marc: the mod's, from its facing) - not a ball in front of it.
COVER         the Sovereign's cover ray (its sweep, its ice volley, its eye beam) is the mod's: a ray through the blocks' real shapes
              (bm.mcov) - a pillar covers you, the air beside its corner doesn't.
ITS TARGET    the Sovereign, Vexis and the Dread three turn on whoever is shooting them from afar (bm.mpick), else the nearest.
BIGGER POOLS  with max health no longer stopped at 1024 (the mod), the Sovereign's and Vexis's pools keep growing with the party:
              up to SOV_MAX / VEX_MAX a phase (900 / 760 without it).
CHEESE        whoever tries to cheese a fight (builds, rides, glides, pearls - the mod stops each) is answered by the boss: the
              Sovereign's chains drag them in, Vexis drops a pod on them, a Dread boss opens a sigil under them.
"""
import phase238 as S
import phase242 as V
import phase197 as D
from items import T

SOV_MAX, VEX_MAX = 1600, 1400
MOD = 'score #present bm.mod matches 1'


def _swap(G, f, old, new, n=1):
    body = G.FUNCS[f]
    hits = [i for i, l in enumerate(body) if l == old]
    assert len(hits) == n, (f, old, len(hits))
    for i in reversed(hits):
        body[i:i + 1] = new if isinstance(new, list) else [new]


def generate(G):
    fn, title, F = G.fn, G.title, G.FUNCS
    n = 0
    # ---- the sweep's arc
    old = f'execute rotated ~ 0 positioned ^ ^ ^6 as @a[distance=..7.5,gamemode=!spectator,gamemode=!creative] at @s run function bm:p238/a/sweep_one'
    _swap(G, 'p238/a/sweep', old, [f'execute if {MOD} run return run execute as @a[tag=bm.marc,gamemode=!spectator,gamemode=!creative] at @s run function bm:p238/a/sweep_one', old])
    n += 1
    # ---- cover, by the blocks' real shapes
    F['p238/cov/start'][0:0] = [f'execute if {MOD} run return run execute if entity @s[tag=bm.mcov] run scoreboard players set #cov bm.rng 1']
    n += 1
    # ---- its target: whoever is shooting it from afar
    for f, tag, near in [('p238/tick', 'bm.svtgt', f'tag {S.FIGHT[:-1]},sort=nearest,limit=1] add bm.svtgt'),
                         ('p242/tick', 'bm.vxtgt', f'tag {V.FIGHT[:-1]},sort=nearest,limit=1] add bm.vxtgt')]:
        box = (S.FIGHT if tag == 'bm.svtgt' else V.FIGHT)[:-1]
        _swap(G, f, near, [f'execute if {MOD} run tag {box},tag=bm.mpick,limit=1] add {tag}', f'execute unless entity @a[tag={tag}] run {near}'])
        n += 1
    near = 'tag @p[distance=..36,gamemode=!spectator,gamemode=!creative] add bm.dbtgt'
    for k in D.BOSSES:
        _swap(G, f'p197/{k}/tick', near, [f'execute if {MOD} run tag @a[tag=bm.mpick,distance=..36,gamemode=!spectator,gamemode=!creative,limit=1] add bm.dbtgt',
                                          f'execute unless entity @a[tag=bm.dbtgt] run {near}'])
        n += 1
    # ---- bigger pools, with the cap lifted
    for f, mx, big in [('p238/wake', S.PH_MAX, SOV_MAX), ('p242/wake', V.PH_MAX, VEX_MAX)]:
        old = f'execute if score #n bm.rng matches {mx}.. run scoreboard players set #n bm.rng {mx}'
        _swap(G, f, old, [f'execute unless {MOD} if score #n bm.rng matches {mx}.. run scoreboard players set #n bm.rng {mx}',
                          f'execute if {MOD} if score #n bm.rng matches {big}.. run scoreboard players set #n bm.rng {big}'])
        n += 1
    # ---- the boss answers a cheat (as the player; the mod runs these, at most once in 8 s each)
    fn('mod/cheese/sov', ['tag @s add bm.svchained', 'scoreboard players set #chn bm.rng 16',
                           'playsound minecraft:block.chain.break hostile @a[distance=..48] ~ ~ ~ 2 0.5',
                           title('@s', 'title', T('')), title('@s', 'subtitle', T('The chains find you.', S.COL, bold=True))])
    fn('mod/cheese/vex', ['summon minecraft:marker ~ ~ ~ {Tags:["bm.vxfx","bm.vxpod"]}',
                           title('@s', 'subtitle', T('A drop-pod - for you.', V.RED, bold=True)), title('@s', 'title', T(''))])
    for k in D.BOSSES:
        fn(f'mod/cheese/db_{k}', [f'summon minecraft:marker ~ ~0.1 ~ {{Tags:["bm.dbfzm","bm.dbfzm_{k}"]}}',
                                   title('@s', 'subtitle', T('The ground opens under you.', D.BOSSES[k]['COL'], bold=True)), title('@s', 'title', T(''))])
    return n
