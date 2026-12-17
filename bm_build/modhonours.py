"""3.4o: QUEEN AVA'S HONOURS, KEPT BY THE COMPANION - a build pass (the mod's half: body/Honours.java).

Three of the honours' jobs ran in the pack's loops:
- KEEPING EACH FOLLOWER'S HONOURS: every second, for every follower out, a scan of every player and every stand-in (bm.ffa)
  for the owner's rank in that follower's honour (bm.hn_<who>); when it differs from the one last applied (bm.hnap), p201/apply.
- THE CHAMPION'S REGALIA: every tick, every piece (bm.chp) - a macro function, two entity searches and an NBT copy - moved onto
  the bone it's worn on (its custom_data "a"), its transformation copied when it changes; a piece with no bone near is gone.
- THE TIDE'S HASTE: every second, two scans of every player for each follower's faint timer (~120 lines), capped at 80 s / 45 s.
With the Companion those are done in Java from bm/mod/honours.json (the same scores, the same p201/apply); the loop lines are
gated `unless score #honours bm.mod matches 1` (the mod sets it each tick, load resets it). #nohonour bm.mod 1 hands them back.
A line is taken only in exactly the shape below."""
import re

GATE = 'execute unless score #honours bm.mod matches 1 '
HEAD = ['execute store result score #fmode bm.rng run scoreboard players get @s bm.fmode',
        'scoreboard players operation #fmp bm.rng = @s bm.pid',
        'execute store result score #fpart bm.rng if entity @s[tag=bm.fnop]']
_AP = re.compile(r'^execute as @e\[type=([\w:]+),tag=([\w.]+)\] at @s run function bm:(p201/ap/\w+)$')
_HASTE = re.compile(r'^execute as @a\[scores=\{bm\.fret=([12]),([\w.]+)=(\d+)\.\.\}\] run scoreboard players set @s ([\w.]+) (\d+)$')
FOLLOW_LINE = ('execute as @e[type=minecraft:item_display,tag=bm.chp,tag=!bm.chp_wil] at @s run function bm:p205/follow '
               'with entity @s item.components."minecraft:custom_data"')
FOLLOW = ['$execute unless entity @e[type=minecraft:item_display,tag=$(a),distance=..8] run return run kill @s',
          '$execute at @s run tp @s @e[type=minecraft:item_display,tag=$(a),distance=..8,sort=nearest,limit=1]',
          '$execute at @s store success score #ch bm.rng run data modify entity @s transformation set from entity @e[type=minecraft:item_display,tag=$(a),distance=..1,sort=nearest,limit=1] transformation',
          '$execute if score #ch bm.rng matches 1 run data modify entity @s interpolation_duration set from entity @e[type=minecraft:item_display,tag=$(a),distance=..1,sort=nearest,limit=1] interpolation_duration',
          'execute if score #ch bm.rng matches 1 run data modify entity @s start_interpolation set value 0']


def ap_shape(obj):
    return HEAD + ['execute unless score @s bm.pid matches 1.. run return 0', 'scoreboard players operation #me bm.pid = @s bm.pid',
                   'scoreboard players set #hv bm.rng 0',
                   f'execute as @a if score @s bm.pid = #me bm.pid run scoreboard players operation #hv bm.rng = @s {obj}',
                   f'execute as @e[type=minecraft:armor_stand,tag=bm.ffa] if score @s bm.pid = #me bm.pid run scoreboard players operation #hv bm.rng = @s {obj}',
                   'execute if score @s bm.hnap = #hv bm.rng run return 0', 'scoreboard players operation @s bm.hnap = #hv bm.rng',
                   'function bm:p201/apply']


def apply(G):
    F = G.FUNCS
    folk, cds, follow = [], {}, False
    out = []
    for l in F['loop/second']:
        m = _AP.match(l)
        if m:
            ty, tag, f = m.groups()
            body = F.get(f, [])
            om = len(body) == len(ap_shape('X')) and re.search(r'= @s (bm\.hn_\w+)$', body[len(HEAD) + 3])
            if om and body == ap_shape(om.group(1)):
                folk.append({'type': ty, 'tag': tag, 'obj': om.group(1)})
                out.append(GATE + l[8:]); continue
        h = _HASTE.match(l)
        if h and h.group(2) == h.group(4) and int(h.group(3)) == int(h.group(5)) + 1 and \
                (h.group(1), int(h.group(5))) in (('1', 80), ('2', 45)):
            cds.setdefault(h.group(2), set()).add(h.group(1))
            out.append(GATE + l[8:]); continue
        out.append(l)
    bad = [c for c, s in cds.items() if s != {'1', '2'}]
    assert not bad, f'the Tide\'s Haste: a faint timer with only one of its caps: {bad}'
    F['loop/second'][:] = out
    if F.get('p205/follow') == FOLLOW and FOLLOW_LINE in F['tick']:
        i = F['tick'].index(FOLLOW_LINE)
        F['tick'][i] = GATE + FOLLOW_LINE[8:]
        follow = True
    G.wjson('bm/mod/honours.json', {'v': 1, 'folk': folk, 'apply': 'bm:p201/apply', 'haste': sorted(cds), 'regalia': follow})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {f['tag'] for f in folk} | {'bm.ffa', 'bm.chp'}
    F['load'][-1:-1] = ['scoreboard players reset #honours bm.mod']
    return len(folk), len(cds), int(follow)
