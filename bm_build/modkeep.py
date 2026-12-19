"""3.4r: FOLLOWER BOOKKEEPING, KEPT BY THE COMPANION - a build pass (the mod's half: body/Keep.java). The Companion is required
(3.4r), so the lines this pass reads go from the pack entirely; whatever isn't in exactly these shapes stays with it.

Five families of once-a-second lines, one per follower (or part kind), that loop/second ran for every one of them:
- UNRIDDEN  a part, hitbox or head with no vehicle (`unless function bm:p20/frog/has_vehicle`): killed, or - a head with an id
            - its follower faints (p65/faint_<w>);
- SALVE     a follower whose owner wears the Gutter's fire salve (p173/salve_owner) shares its fire resistance (3 s, no particles);
- BLOOD     a follower in the Gutter within reach of a blood pool (bm.blood) is healed (p174/blood_pet);
- WHEEL     the Partner Wheel's keep (phase179 k/seen<i>, k/lost<i>): a follower out sets its owner's bm.pwo<i> to 5 (unless
            sent home, ..-1); each second it counts down; at 0 the follower was lost - k/lost<i>;
- UNLIT     a model part not yet lit (tag=!bm.rplit, and not fading): its fixed brightness cleared, tagged bm.rplit;
- BACK      a follower that fainted comes back on its own (phase173 ar): the rest running down marks the player bm.arw<i>; once
            over (and the retry clock bm.arwt with it), p173/ar/back_<i>.
The tables: data/bm/mod/keep.json. The pack's functions still do every moment (the faint, lost, back, blood_pet calls)."""
import re

_G = r'(?:unless score #[\w.]+ bm\.mtag matches 0 )*'
UNR = re.compile(r'^execute ' + _G + r'as @e\[(?:type=([\w:]+))?((?:,?tag=!?[\w.]+)+)\] unless function bm:(?:p20/frog|p41)/has_vehicle '
                 r'(if score @s bm\.pid matches 1\.\. )?(?:at @s )?run (kill @s|function bm:([\w/]+))$')
SALVE = re.compile(r'^execute ' + _G + r'as @e\[type=([\w:]+),tag=([\w.]+)\] if function bm:p173/salve_owner '
                   r'run effect give @s minecraft:fire_resistance 3 0 true$')
BLOOD = re.compile(r'^execute ' + _G + r'in bm:gutter as @e\[type=([\w:]+),tag=([\w.]+),distance=0\.\.\] at @s '
                   r'if entity @e\[tag=(bm\.blood),distance=\.\.(\d+)\] run function bm:(p174/blood_pet)$')
SEEN = re.compile(r'^execute ' + _G + r'as @e\[type=([\w:]+),tag=([\w.]+)\] run function bm:p179/k/seen(\d+)$')
MARK = re.compile(r'^execute as @a\[tag=!bm\.arw(\d+)\] at @s unless dimension bm:gutter if score @s ([\w.]+) matches (-?\d+)\.\. '
                  r'run tag @s add bm\.arw(\d+)$')
UNLIT = re.compile(r'^execute ' + _G + r'as @e\[type=minecraft:item_display((?:,tag=!?[\w.]+)+)\] run function bm:([\w/]+/unlit)$')
UNLIT_BODY = ['data remove entity @s brightness', 'tag @s add bm.rplit']
BACK = re.compile(r'^execute as @a\[tag=bm\.arw(\d+)\] unless score @s ([\w.]+) matches 1\.\. unless score @s bm\.arwt matches 1\.\. '
                  r'at @s run function bm:p173/ar/back_(\d+)$')
HEAD = ['execute store result score #fmode bm.rng run scoreboard players get @s bm.fmode',
        'scoreboard players operation #fmp bm.rng = @s bm.pid',
        'execute store result score #fpart bm.rng if entity @s[tag=bm.fnop]']


def seen_body(i):
    return HEAD + ['scoreboard players operation #pwg bm.rng = @s bm.pid',
                   f'execute as @a[tag=bm.pwkeep] if score @s bm.pid = #pwg bm.rng unless score @s bm.pwo{i} matches ..-1 run scoreboard players set @s bm.pwo{i} 5']


def apply(G):
    F = G.FUNCS
    L = F['loop/second']
    unr, salve, blood, wheel, back, unlit, drop = [], [], [], [], [], [], set()
    vehicle_ok = all(F.get(f) == ['return run execute on vehicle if entity @s'] for f in ('p20/frog/has_vehicle', 'p41/has_vehicle'))
    salve_ok = F.get('p173/salve_owner') == ['execute on owner if entity @s[tag=bm.gvfire] run return 1', 'return 0']
    marks = {}
    for n, l in enumerate(L):
        m = MARK.match(l)
        if m and m.group(1) == m.group(4): marks[m.group(1)] = (n, m.group(2), int(m.group(3)))
    for n, l in enumerate(L):
        m = UNR.match(l) if vehicle_ok else None
        if m and (m.group(5) is None or m.group(5) in F):
            tags = [t for t in m.group(2).lstrip(',').split(',') if t]
            tags = [t[4:] for t in tags]
            unr.append(dict(type=m.group(1), tags=[t for t in tags if not t.startswith('!')], nots=[t[1:] for t in tags if t.startswith('!')],
                            pid=bool(m.group(3)), fn=('bm:' + m.group(5)) if m.group(5) else None))
            drop.add(n); continue
        m = SALVE.match(l) if salve_ok else None
        if m:
            salve.append(dict(type=m.group(1), tag=m.group(2))); drop.add(n); continue
        m = BLOOD.match(l)
        if m and m.group(5) in F:
            blood.append(dict(type=m.group(1), tag=m.group(2), r=int(m.group(4)), fn='bm:' + m.group(5))); drop.add(n); continue
        m = SEEN.match(l)
        if m:
            i = m.group(3)
            rm = f'scoreboard players remove @a[tag=bm.pwkeep,scores={{bm.pwo{i}=1..}}] bm.pwo{i} 1'
            lo = f'execute as @a[tag=bm.pwkeep,scores={{bm.pwo{i}=0}}] run function bm:p179/k/lost{i}'
            if F.get(f'p179/k/seen{i}') in (seen_body(i), seen_body(i)[len(HEAD):]) and f'p179/k/lost{i}' in F and L.count(rm) == 1 and L.count(lo) == 1:
                wheel.append(dict(i=int(i), type=m.group(1), tag=m.group(2), obj=f'bm.pwo{i}', lost=f'bm:p179/k/lost{i}'))
                drop |= {n, L.index(rm), L.index(lo)}; continue
        m = UNLIT.match(l)
        if m and F.get(m.group(2)) == UNLIT_BODY:
            tags = [t[4:] for t in m.group(1).lstrip(',').split(',')]
            if '!bm.rplit' in tags:
                unlit.append(dict(tags=[t for t in tags if not t.startswith('!')], nots=[t[1:] for t in tags if t.startswith('!')]))
                drop.add(n); continue
        m = BACK.match(l)
        if m and m.group(1) == m.group(3) and m.group(1) in marks and marks[m.group(1)][1] == m.group(2) and f'p173/ar/back_{m.group(1)}' in F:
            i = m.group(1)
            back.append(dict(i=int(i), tag=f'bm.arw{i}', cd=m.group(2), min=marks[i][2], fn=f'bm:p173/ar/back_{i}'))
            drop |= {n, marks[i][0]}
    L[:] = [l for n, l in enumerate(L) if n not in drop]
    G.wjson('bm/mod/keep.json', {'v': 1, 'unridden': unr, 'salve': salve, 'blood': blood, 'blood_tag': 'bm.blood', 'gutter': 'bm:gutter',
                                 'wheel': wheel, 'keep_tag': 'bm.pwkeep', 'back': back, 'unlit': unlit})
    G.MTAG_EXTRA = (set(getattr(G, 'MTAG_EXTRA', ())) | {u['tags'][0] for u in unr} | {s['tag'] for s in salve} | {b['tag'] for b in blood}
                    | {w['tag'] for w in wheel} | {b['tag'] for b in back} | {u['tags'][0] for u in unlit} | {'bm.blood', 'bm.pwkeep', 'bm.gvfire'})
    assert all(u['tags'] for u in unr)
    left = [l for l in L if 'has_vehicle' in l or 'salve_owner' in l or 'blood_pet' in l or 'p179/k/' in l or 'ar/back_' in l or l.endswith('/unlit')]
    if left: print('   bookkeeping lines left to the pack (an unusual shape):', len(left), left[0][:120])
    return len(unr), len(salve), len(blood), len(wheel), len(back), len(unlit), len(drop)
