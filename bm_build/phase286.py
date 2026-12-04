"""3.2l: THE CHARACTERS' THEMES - the owner: "from the story-writing thread, please incorporate the boss themes for Democratus &
KillerWatt. Also find a way to incorporate Emma's theme (such as having it play occasionally if she's present with the player
in the UW Kingdom). Summoning the Neighbor alongside characters with their own theme will result in a neat animation where a
record drops for their theme. Also, add a medley record for all 3 themes when the player has obtained all of the individual
records."

The music is the story's own (the Ethereal Gem's companion guide: vendor/boss_democratus.ogg, boss_killerwatt.ogg,
disc_emma.ogg, disc_medley.ogg, disc_apophiss.ogg - the approved "fuller" versions, Emma's reworked one).

  THE BOSSES      Democratus's duel plays The Fall of the Second Son, KillerWatt's fight What's Left After the Fall (phase152
                  themes 40 and 41 - they had shared Stormborn). A first win over either gives its record too.
  EMMA AT HOME    in the Underwater Kingdom (inside the dome), with your own Emma by you: now and then (about one minute in
                  four, never twice inside ten minutes, never over a boss's theme, never for anyone with the music off) her
                  theme plays on the music channel - "Emma hums..." - and stops if you leave the dome or she goes.
  THE NEIGHBOR    out with one of your followers who has a theme of their own (Emma, Democratus, KillerWatt, Tullius, the
                  Bound Sovereign, Vexis, the Golden Doodle, King Omega, Apophiss, Wilfrey, the Arachno-Lantern): PLACE A
                  JUKEBOX by them (the owner: not every summon) and the Neighbor turns to it and conducts - notes spiral up,
                  a record spins into being over the jukebox, rising through a scale, and drops onto it. One follower per
                  jukebox; each pairing once per summon (the Neighbor's host remembers); the record only if you haven't it.
  THE MEDLEY      own Emma's, Democratus's and KillerWatt's records and the fourth comes to you: The Ethereal Gem, all three
                  in the story's order (an advancement: "The Whole Story").
"""
import math
from items import T, ITEMS
from nbt import snbt
import phase124 as P124

NB = '@e[type=minecraft:wolf,tag=bm.nbpet'
# follower: (its host selector body, its record, its name)
PAIRS = {
    'emma': ('type=minecraft:cat,tag=bm.emmapet', 'emma', 'Emma'),
    'demo': ('type=minecraft:wolf,tag=bm.dmpet', 'democratus', 'Democratus'),
    'kw': ('type=minecraft:wolf,tag=bm.kxpet', 'killerwatt', 'KillerWatt'),
    'tul': ('type=minecraft:wolf,tag=bm.tupet', 'tullius', 'Tullius'),
    'sovereign': ('type=minecraft:wolf,tag=bm.xvpet', 'sovereign', 'the Bound Sovereign'),
    'vexis': ('type=minecraft:wolf,tag=bm.xbpet', 'vexis', 'Vexis'),
    'gdoodle': ('type=minecraft:wolf,tag=bm.gqpet', 'gdoodle', 'the Golden Doodle'),
    'omega': ('type=minecraft:wolf,tag=bm.ompet', 'omega', 'King Omega'),
    'apo': ('type=minecraft:wolf,tag=bm.appet', 'apophiss', 'Apophiss'),
    'wil': ('tag=bm.wilfrey', 'hollow', 'Wilfrey'),
    'lantern': ('type=minecraft:wolf,tag=bm.lnpet', 'blood_moon', 'the Arachno-Lantern'),
}
REACH = 12                      # (both within this of you)
RISE = 1.7                      # (the record grows this far over the jukebox, and drops back onto it)
LEN = 64                        # (the moment, in ticks)
SCALE = [0.5, 0.56, 0.63, 0.67, 0.75, 0.84, 0.94, 1.0]      # (a major scale, as note-block pitches)
EMMA_LEN = 190                  # (seconds)
EMMA_GAP = 600                  # (seconds between: at least)
EMMA_ODDS = 240                 # (one second in this many, once it may)


def disc_item(rec):
    iid = f'music_disc_{rec}'
    it = ITEMS[iid]
    return {'id': it['base'], 'count': 1, 'components': {'minecraft:item_model': it['comps'].get('minecraft:item_model', f'bm:{iid}')}}


def generate(G):
    fn, wjson, tellraw, title = G.fn, G.wjson, G.tellraw, G.title
    second, tick = G.FUNCS['loop/second'], G.FUNCS['tick']
    objs = ['bm.nrt', 'bm.nrk', 'bm.emt', 'bm.emc']      # (the moment's clock, its pairing; Emma's theme playing (s left), her cooldown (s))
    G.FUNCS['load'][-1:-1] = [f'scoreboard objectives add {o} dummy' for o in objs]
    G.OBJECTIVES += objs
    idx = {k: i + 1 for i, k in enumerate(PAIRS)}
    for _k, (_sel, rec, _n) in PAIRS.items():
        assert rec in P124.DISCS or rec == 'blood_moon', rec

    # ================================================================== the bosses' first wins give their records
    for f in ('p79/first', 'p79/first_eth'):
        G.FUNCS[f].append('loot give @s loot bm:items/music_disc_killerwatt')
    pz = G.FUNCS['p97/duel/prize']
    i = pz.index('scoreboard players set @s bm.dmsc 1')
    pz.insert(i + 1, 'loot give @s loot bm:items/music_disc_democratus')

    # ================================================================== the Neighbor's records
    # (3.2l, the owner: "doesn't spawn a record every single time - maybe a trigger, such as placing down a jukebox". So: you place a
    #  jukebox with your Neighbor and a themed follower of yours by you - the moment plays over that jukebox, for one of them; the next
    #  jukebox, the next of them. Each pairing once per summon (the Neighbor's host remembers), and the record only if you haven't it.)
    G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.jbp minecraft.used:minecraft.jukebox']
    G.OBJECTIVES += ['bm.jbp']
    tick.append('execute as @a[scores={bm.jbp=1..}] at @s run function bm:p286/nb/placed')
    placed = ['scoreboard players set @s bm.jbp 0',
              'execute store result score #me bm.pid run scoreboard players get @s bm.pid',
              'tag @e[type=minecraft:wolf,tag=bm.nbpet] remove bm.nbmine',
              f'execute as {NB},distance=..{REACH}] if score @s bm.pid = #me bm.pid run tag @s add bm.nbmine',
              'execute unless entity @e[type=minecraft:wolf,tag=bm.nbmine] run return 0',
              'execute unless function bm:p286/nb/anyone run return 0',
              # (one moment at a time, per Neighbor)
              'execute if entity @e[type=minecraft:marker,tag=bm.nrec,distance=..48] run return 0',
              # (the jukebox just placed: the one you're looking at)
              'kill @e[type=minecraft:marker,tag=bm.nrnew]', 'scoreboard players set #ray bm.rng 0',
              'execute anchored eyes positioned ^ ^ ^ run function bm:p286/nb/ray',
              'execute unless entity @e[type=minecraft:marker,tag=bm.nrnew] run return 0']
    for k, (sel, rec, nm) in PAIRS.items():
        placed.append(f'execute as @e[{sel},distance=..{REACH}] if score @s bm.pid = #me bm.pid unless entity @e[type=minecraft:wolf,tag=bm.nbmine,tag=bm.nbr_{k}] '
                      f'at @s run return run function bm:p286/nb/begin_{k}')
    placed += ['kill @e[type=minecraft:marker,tag=bm.nrnew]',
               title('@s', 'actionbar', [T('The Neighbor', '#7ab8ff', bold=True), T(' has played for everyone here already - call them afresh for an encore.', 'gray')])]
    fn('p286/nb/placed', placed)
    fn('p286/nb/anyone', [f'execute as @e[{sel},distance=..{REACH}] if score @s bm.pid = #me bm.pid run return 1' for sel, _r, _n in PAIRS.values()] + ['return 0'])
    fn('p286/nb/ray', ['execute if block ~ ~ ~ minecraft:jukebox align xyz positioned ~0.5 ~1 ~0.5 run return run summon minecraft:marker ~ ~ ~ {Tags:["bm.nrec","bm.nrnew"]}',
                       'scoreboard players add #ray bm.rng 1', 'execute if score #ray bm.rng matches 28.. run return 0',
                       'execute positioned ^ ^ ^0.25 run function bm:p286/nb/ray'])
    for k, (sel, rec, nm) in PAIRS.items():
        # (as the partner, at it - the marker on the jukebox's top): the Neighbor remembers this pairing; its owner tagged
        fn(f'p286/nb/begin_{k}', [f'tag @e[type=minecraft:wolf,tag=bm.nbmine] add bm.nbr_{k}',
                                  'tag @a remove bm.nrown', 'execute as @a if score @s bm.pid = #me bm.pid run tag @s add bm.nrown',
                                  f'scoreboard players set @e[type=minecraft:marker,tag=bm.nrnew] bm.nrk {idx[k]}',
                                  'scoreboard players operation @e[type=minecraft:marker,tag=bm.nrnew] bm.pid = #me bm.pid',
                                  'scoreboard players set @e[type=minecraft:marker,tag=bm.nrnew] bm.nrt 0',
                                  # (the record, not there yet: a display that will grow out of nothing over the jukebox)
                                  f'execute at @e[type=minecraft:marker,tag=bm.nrnew] run summon minecraft:item_display ~ ~{RISE} ~ {snbt(_disc_display(rec))}',
                                  'execute at @e[type=minecraft:marker,tag=bm.nrnew] run scoreboard players operation @e[type=minecraft:item_display,tag=bm.nrdnew,distance=..4] bm.pid = #me bm.pid',
                                  'tag @e[type=minecraft:item_display,tag=bm.nrdnew] remove bm.nrdnew',
                                  # (both turn to the jukebox, and the Neighbor conducts - his own signature, the baton)
                                  'rotate @s facing entity @e[type=minecraft:marker,tag=bm.nrnew,limit=1] feet',
                                  'execute as @e[type=minecraft:wolf,tag=bm.nbmine] at @s run rotate @s facing entity @e[type=minecraft:marker,tag=bm.nrnew,limit=1] feet',
                                  'execute as @e[type=minecraft:wolf,tag=bm.nbmine] at @s unless entity @e[type=minecraft:marker,tag=bm.lfa_neighbor,distance=..30] run function bm:life/neighbor/fidget',
                                  'execute as @e[type=minecraft:wolf,tag=bm.nbmine] at @s run scoreboard players set @e[type=minecraft:marker,tag=bm.lfa_neighbor,distance=..30,sort=nearest,limit=1] bm.lfm 11',
                                  title('@a[tag=bm.nrown]', 'actionbar', [T('The Neighbor', '#7ab8ff', bold=True), T(' raises his baton to ', 'gray'), T(nm, 'white'), T('...', 'gray')]),
                                  'tag @e[type=minecraft:marker,tag=bm.nrnew] remove bm.nrnew'])
    tick.append('execute as @e[type=minecraft:marker,tag=bm.nrec] at @s run function bm:p286/nb/tick')
    D = '@e[type=minecraft:item_display,tag=bm.nrdisc,distance=..6,sort=nearest,limit=1]'
    t = lambda n, *c: [f'execute if score @s bm.nrt matches {n} run {x}' for x in c]
    body = ['scoreboard players add @s bm.nrt 1']
    # notes spiral up between them (0..40), a rising scale on the harp and the bell
    for n in range(2, 42, 2):
        a = n * 0.42
        body += t(n, f'particle minecraft:note ~{1.1 * math.cos(a):.2f} ~{0.4 + n * 0.055:.2f} ~{1.1 * math.sin(a):.2f} {(n % 24) / 24:.2f} 0 0 1 1',
                  f'particle minecraft:end_rod ~{0.8 * math.cos(a + 3.1):.2f} ~{0.4 + n * 0.05:.2f} ~{0.8 * math.sin(a + 3.1):.2f} 0 0 0 0 1')
    for j, n in enumerate(range(6, 38, 4)):
        body += t(n, f'playsound minecraft:block.note_block.harp neutral @a[distance=..24] ~ ~ ~ 0.8 {SCALE[j]}',
                  f'playsound minecraft:block.note_block.bell neutral @a[distance=..24] ~ ~ ~ 0.35 {SCALE[j]}')
    # the record: grows out of nothing, spinning (8 → 36), glows with a chime at the top of the scale
    body += t(8, f'data merge entity {D} {{start_interpolation:0,interpolation_duration:28,transformation:{{left_rotation:[0f,1f,0f,0f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.9f,0.9f,0.9f]}}}}')
    body += t(36, f'data merge entity {D} {{start_interpolation:0,interpolation_duration:6,transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1.05f,1.05f,1.05f]}}}}',
              'playsound minecraft:block.amethyst_block.chime neutral @a[distance=..24] ~ ~ ~ 1 1.2', 'playsound minecraft:block.note_block.chime neutral @a[distance=..24] ~ ~ ~ 1 1.0',
              f'particle minecraft:totem_of_undying ~ ~{RISE} ~ 0.3 0.3 0.3 0.2 30', f'particle minecraft:note ~ ~{RISE + 0.3} ~ 0.6 0.3 0.6 1 8')
    # ...and drops (44 → 52), landing with a bump
    body += t(44, f'execute as {D} at @s run tp @s ~ ~-{RISE - 0.25:.2f} ~', 'playsound minecraft:entity.item.pickup neutral @a[distance=..24] ~ ~ ~ 0.8 0.5')
    body += t(52, 'playsound minecraft:block.wood.place neutral @a[distance=..24] ~ ~ ~ 1 1.4', 'playsound minecraft:block.note_block.basedrum neutral @a[distance=..24] ~ ~ ~ 0.8 0.8',
              'particle minecraft:poof ~ ~0.2 ~ 0.3 0.05 0.3 0.02 10', 'function bm:p286/nb/land')
    body += t(LEN, f'kill {D}', 'kill @s')
    fn('p286/nb/tick', body)
    # (landing: the record, if its owner hasn't one with them; else a bow and the notes)
    land = ['tag @a remove bm.nrown', 'scoreboard players operation #np bm.rng = @s bm.pid', 'execute as @a if score @s bm.pid = #np bm.rng run tag @s add bm.nrown',
            f'data merge entity {D} {{transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0f,0f,0f]}},start_interpolation:0,interpolation_duration:2}}']
    for k, (sel, rec, nm) in PAIRS.items():
        ttl, col = _ttl(rec)
        land.append(f'execute if score @s bm.nrk matches {idx[k]} run function bm:p286/nb/land_{k}')
        fn(f'p286/nb/land_{k}', [f'execute if entity @a[tag=bm.nrown] unless items entity @a[tag=bm.nrown,limit=1] container.* *[minecraft:custom_data~{{bm:"music_disc_{rec}"}}] '
                                 f'run return run function bm:p286/nb/give_{k}',
                                 title('@a[tag=bm.nrown]', 'actionbar', [T('♪ ', '#7ab8ff'), T(ttl, col, bold=True), T(' - you have it already; the Neighbor takes a bow.', 'gray')])])
        fn(f'p286/nb/give_{k}', [f'loot spawn ~ ~0.2 ~ loot bm:items/music_disc_{rec}',
                                 tellraw('@a[tag=bm.nrown]', [T('♪ ', '#7ab8ff'), T('The Neighbor', '#7ab8ff', bold=True), T(' conducted ', 'gray'), T(nm, 'white'),
                                                              T("'s theme - and a record dropped: ", 'gray'), T(ttl, col, bold=True), T('.', 'gray')]),
                                 'playsound minecraft:entity.player.levelup neutral @a[tag=bm.nrown] ~ ~ ~ 0.6 1.6'])
    fn('p286/nb/land', land)
    G.FUNCS['admin/uninstall'][0:0] = ['kill @e[type=minecraft:marker,tag=bm.nrec]', 'kill @e[type=minecraft:item_display,tag=bm.nrdisc]']
    # (a moment whose marker went (an unload, a reload): its display goes with it)
    second.append('execute as @e[type=minecraft:item_display,tag=bm.nrdisc] at @s unless entity @e[type=minecraft:marker,tag=bm.nrec,distance=..5] run kill @s')

    # ================================================================== Emma's theme, at home
    emma = '@e[type=minecraft:cat,tag=bm.emmapet,distance=..16]'
    second += ['scoreboard players remove @a[scores={bm.emc=1..}] bm.emc 1',
               'execute as @a[scores={bm.emt=1..}] at @s run function bm:p286/em/on',
               'execute as @a[gamemode=!spectator] unless score @s bm.emt matches 1.. unless score @s bm.emc matches 1.. at @s if function bm:p199/adv/inside run function bm:p286/em/maybe']
    fn('p286/em/maybe', ['execute if entity @s[tag=bm.nomus] run return 0',
                         'execute if score @s bm.bmt matches 1.. run return 0',
                         'execute store result score #me bm.pid run scoreboard players get @s bm.pid',
                         'execute unless function bm:p286/em/here run return 0',
                         'execute store result score #r bm.rng run random value 1..%d' % EMMA_ODDS,
                         'execute if score #emforce bm.cfg matches 1 run scoreboard players set #r bm.rng 1',      # (a test's stage: the roll comes up)
                         'execute unless score #r bm.rng matches 1 run return 0',
                         'function bm:p286/em/play'])
    fn('p286/em/here', [f'execute as {emma} if score @s bm.pid = #me bm.pid run return 1', 'return 0'])
    fn('p286/em/play', ['stopsound @s music', f'playsound bm:music.emma_theme music @s[tag=!bm.nomus] ~ ~ ~ 1000 1 1',
                        f'scoreboard players set @s bm.emt {EMMA_LEN}', f'scoreboard players set @s bm.emc {EMMA_LEN + EMMA_GAP}',
                        title('@s', 'actionbar', [T('♪ ', '#ff8ad8'), T('Emma', '#ff8ad8', bold=True), T(' hums a tune you know... ', 'gray'), T("Emma's Theme", '#ff8ad8', italic=True)])])
    # (playing: on while you're in the dome, she's by you and no boss's theme has started)
    fn('p286/em/on', ['scoreboard players remove @s bm.emt 1',
                      'execute store result score #me bm.pid run scoreboard players get @s bm.pid',
                      'execute unless function bm:p199/adv/inside run return run function bm:p286/em/stop',
                      'execute unless function bm:p286/em/here run return run function bm:p286/em/stop',
                      'execute if score @s bm.bmt matches 1.. run return run function bm:p286/em/stop',
                      'execute if entity @s[tag=bm.nomus] run return run function bm:p286/em/stop'])
    fn('p286/em/stop', ['stopsound @s music bm:music.emma_theme', 'scoreboard players set @s bm.emt 0'])
    G.FUNCS['p104/login'] += ['scoreboard players set @s bm.emt 0']
    G.FUNCS['admin/uninstall'][0:0] = ['stopsound @a music bm:music.emma_theme']
    if 'p260/ps/stop_mus' in G.FUNCS:
        G.FUNCS['p260/ps/stop_mus'].append('stopsound @s * bm:music.emma_theme')

    # ================================================================== the medley: all three records, the fourth
    three = ['emma', 'democratus', 'killerwatt']
    wjson('bm/advancement/story/medley.json', {
        'display': {'icon': _icon('music_disc_medley'), 'title': T('The Whole Story', 'gold'),
                    'description': T("Own Emma's, Democratus's and KillerWatt's records - and the fourth comes to you", 'gray'),
                    'frame': 'goal', 'show_toast': True, 'announce_to_chat': True, 'hidden': False},
        'parent': 'bm:story/disc',
        'criteria': {k: {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': ITEMS[f'music_disc_{k}']['base'],
                         'predicates': {'minecraft:custom_data': snbt({'bm': f'music_disc_{k}'})}}]}} for k in three},
        'requirements': [[k] for k in three],
        'rewards': {'function': 'bm:p286/medley'}})
    ttl, col = _ttl('medley')
    fn('p286/medley', ['loot give @s loot bm:items/music_disc_medley',
                       tellraw('@s', [T('♪ ', '#e0a0ff'), T('All three of their songs - and a fourth record with them: ', 'gray'), T(ttl, col, bold=True),
                                      T(", Emma's, Democratus's and KillerWatt's themes in the story's order.", 'gray')]),
                       'playsound minecraft:block.note_block.chime player @s ~ ~ ~ 1 1.2', 'playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.6 1.4'])
    return len(PAIRS)


def _ttl(rec):
    if rec == 'blood_moon':
        return 'Blood Moon', '#c01818'
    ttl, _l, _s, _p, col = P124.DISCS[rec]
    return ttl, col


def _icon(iid):
    it = ITEMS[iid]
    return {'id': it['base'], 'components': {'minecraft:item_model': it['comps'].get('minecraft:item_model', it['base'])}}


def _disc_display(rec):
    from nbt import F, B, Int
    return {'Tags': ['bm.nrdisc', 'bm.nrdnew'], 'item': disc_item(rec), 'billboard': 'fixed', 'item_display': 'fixed',
            'teleport_duration': Int(8), 'brightness': {'block': Int(15), 'sky': Int(15)},
            'transformation': {'left_rotation': [F(0), F(0), F(0), F(1)], 'right_rotation': [F(0), F(0), F(0), F(1)],
                               'translation': [F(0), F(0), F(0)], 'scale': [F(0), F(0), F(0)]}}


def rp(R):
    """Emma's theme on the music channel: her record's file, its own event (so it stops alone)"""
    import json, os
    def post(R2):
        sj = R2.p('assets', 'bm', 'sounds.json')
        snd = json.load(open(sj)) if os.path.exists(sj) else {}
        snd['music.emma_theme'] = {'sounds': [{'name': 'bm:records/emma', 'stream': True}]}
        R2.wj('assets/bm/sounds.json', snd)
    R.POST.append(post)
