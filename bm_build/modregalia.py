"""3.4q: THE CHAMPION'S REGALIA, KEPT BY THE COMPANION - a build pass (the mod's half: body/Regalia.java).

Once a second (phase205) every regalia piece (item_display bm.chp) is marked bm.chold; each Champion then runs p205/sec/<w>:
reads its owner's choices (p205/own/<w>: medal, robe and crown, aura - unless the owner has turned them off), sets its aura tag
(bm.chau), keeps each piece it wears that's within 12 blocks (p205/keep takes the mark off), puts any it's missing
(p205/put/*), counts its ability's cooldown (bm.chcd) down and, with a hostile in reach (its own, 6 to 10 blocks), uses it (p205/ab/*). A follower that's
no longer a Champion loses bm.chau, and every piece still marked is killed.

With the Companion that whole block is worked out in Java from what this pass reads out of the functions the pack built
(bm/mod/regalia.json): the pieces kept, the aura tags set, the cooldown counted, the leftovers removed. The pack's own
p205/sec/<w> runs, as the Champion and at it, only when it has something to do (a piece to put, an ability to use).

All or nothing: if any line of the block isn't exactly the shape below, the whole block is left to the pack. Its lines keep
running without the mod: gated `unless score #regalia bm.mod matches 1` (the mod sets it each tick, the pack's load resets it).
`#noregalia bm.mod 1` hands it back to the pack (A/B)."""
import re

GATE = 'execute unless score #regalia bm.mod matches 1 '
_G = r'(?:unless score #[\w.]+ bm\.mtag matches 0 )?'
MARK = re.compile(r'^(?:execute ' + _G + r'run )?tag @e\[type=minecraft:item_display,tag=bm\.chp\] add bm\.chold$')
SWEEP = re.compile(r'^(?:execute ' + _G + r'run )?kill @e\[type=minecraft:item_display,tag=bm\.chold\]$')
SEC = re.compile(r'^execute ' + _G + r'as @e\[type=([\w:]+),tag=([\w.]+),tag=bm\.champ\] at @s run function bm:p205/sec/(\w+)$')
UNAU = re.compile(r'^execute ' + _G + r'as @e\[type=([\w:]+),tag=([\w.]+),tag=!bm\.champ,tag=bm\.chau\] run tag @s remove bm\.chau$')


def own(w):
    return [f'execute unless entity @s[tag=bm.nomd_{w}] run scoreboard players set #md bm.rng 1',
            f'execute unless entity @s[tag=bm.norg_{w}] run scoreboard players set #rg bm.rng 1',
            f'execute unless entity @s[tag=bm.noau_{w}] run scoreboard players set #au bm.rng 1']


def read_sec(ls, F):
    """the Champion's pieces and ability, or None if it isn't the usual shape"""
    if len(ls) < 11:
        return None
    m = re.fullmatch(r'execute as @a if score @s bm\.pid = #me bm\.pid run function bm:p205/own/(\w+)', ls[5])
    if not m:
        return None
    w = m.group(1)
    if F.get(f'p205/own/{w}') != own(w):
        return None
    head = ['execute unless score @s bm.pid matches 1.. run return 0',
            'scoreboard players operation #me bm.pid = @s bm.pid',
            'scoreboard players set #md bm.rng 0', 'scoreboard players set #rg bm.rng 0', 'scoreboard players set #au bm.rng 0',
            ls[5]]
    if ls[:6] != head:
        return None
    if not re.fullmatch(r'execute ' + _G + r'as @e\[type=minecraft:armor_stand,tag=bm\.ffa\] if score @s bm\.pid = #me bm\.pid run function bm:p205/own/' + w, ls[6]):
        return None
    if ls[7:9] != ['tag @s remove bm.chau', 'execute if score #au bm.rng matches 1 run tag @s add bm.chau']:
        return None
    body, tail = ls[9:-2], ls[-2:]
    if len(body) % 3:
        return None
    pieces = []
    for i in range(0, len(body), 3):
        a, b, c = body[i:i + 3]
        mb = re.fullmatch(r'execute ' + _G + r'if score #(md|rg) bm\.rng matches 1 as @e\[type=minecraft:item_display,tag=([\w.]+),tag=([\w.]+),distance=\.\.12\] if score @s bm\.pid = #me bm\.pid run function bm:p205/keep', b)
        mc = re.fullmatch(r'execute if score #(md|rg) bm\.rng matches 1 if score #hp bm\.rng matches 0 run function bm:p205/put/(\w+)', c)
        if a != 'scoreboard players set #hp bm.rng 0' or not (mb and mc) or mb.group(1) != mc.group(1) or f'p205/put/{mc.group(2)}' not in F:
            return None
        pieces.append(dict(flag=mb.group(1), tags=[mb.group(2), mb.group(3)]))
    ma = re.fullmatch(r'execute unless score @s bm\.chcd matches 1\.\. if entity @e\[type=#bm:hostile,tag=!bm\.npc,tag=!bm\.wil_body,distance=\.\.(\d+),tag=!bm\.named\] run function bm:p205/ab/(\w+)', tail[1])
    if tail[0] != 'execute if score @s bm.chcd matches 1.. run scoreboard players remove @s bm.chcd 1' or not ma:
        return None
    if F.get('p205/keep') != ['tag @s remove bm.chold', 'scoreboard players set #hp bm.rng 1']:
        return None
    return dict(w=w, pieces=pieces, foe=int(ma.group(1)))


def apply(G):
    F = G.FUNCS
    L = F['loop/second']
    mi = [i for i, l in enumerate(L) if MARK.match(l)]
    si = [i for i, l in enumerate(L) if SWEEP.match(l)]
    if len(mi) != 1 or len(si) != 1 or mi[0] > si[0]:
        print('   regalia left to the pack: the mark and sweep lines aren\'t one pair'); return 0, 0
    a, b = mi[0], si[0]
    champs, unau, bad = [], [], []
    for l in L[a + 1:b]:
        m, u = SEC.match(l), UNAU.match(l)
        if m:
            ty, tag, k = m.groups()
            r = read_sec(F.get(f'p205/sec/{k}', []), F)
            if r is None: bad.append(k); continue
            champs.append(dict(k=k, type=ty, tag=tag, fn=f'bm:p205/sec/{k}', **r))
        elif u:
            unau.append(dict(type=u.group(1), tag=u.group(2)))
        else:
            bad.append(l[:80])
    if bad:
        print('   regalia left to the pack (an unusual shape):', ' | '.join(bad)); return 0, 0
    for i in range(a, b + 1):
        L[i] = GATE + L[i][8:] if L[i].startswith('execute ') else GATE + 'run ' + L[i]
    G.wjson('bm/mod/regalia.json', {'v': 1, 'champs': champs, 'unau': unau})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {c['tag'] for c in champs} | {'bm.chp', 'bm.champ', 'bm.chau'}
    F['load'][-1:-1] = ['scoreboard players reset #regalia bm.mod']
    return len(champs), sum(len(c['pieces']) for c in champs)
