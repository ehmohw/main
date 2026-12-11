"""3.2t: ON A STAND - any follower on a plain vanilla armor stand, full size and holding still, as a display.

PUT ONE UP   hold a follower's summoning item (anything that brings one out of an item frame, phase68) near a plain armor stand
             (visible, not a marker, wearing and holding nothing) and right-click the stand. The item goes onto the stand, the
             stand turns invisible, and the follower takes its place on it: full size, no AI, unhurtable, facing the way the
             stand faces. (A right-click on an armor stand is the stand's own - the client never uses the item in your hand - so
             while you hold a follower's item, each plain stand near you wears a click box, bm.sdo, that takes the click
             instead. Put the item away and the boxes go: the stand is an ordinary stand again.)
ON DISPLAY   right-click: sit / stand.  Sneak + right-click: turn slowly round, or stop.  Punch: the stand's menu - Look ›,
             Form ›, Size, Sit, Turn, their own look again (as a framed follower's, phase295: any look or form, even the locked
             ones, a preview only), and Take them down (the item back in your hand, the stand plain again).
APART        the stand itself becomes the follower's owner (a phase68 anchor: bm.ffa, with an id of its own from p21/pid, so
             every read of "the owner's look" answers from this stand alone). Two stands, a frame and your own follower can all
             wear different looks of the same follower at once, and nothing on a stand touches anyone's own follower or wheel.
SAFE         the item waits in a marker on the stand (bm.sdm, its `data.item`); if the stand goes (an explosion, /kill), the
             marker drops the item where it stood and the follower goes. If the follower goes (a chunk mishap), they're back in
             3 seconds. Where followers won't come out (the market, a dungeon), nothing goes up.
Codes: 740-749 (the stand's menu, bm.menu 740)."""
from items import T
from nbt import snbt, B, F
import phase28 as P28
import phase295 as P295

SMENU, S_SIT, S_LOOK, S_LOOKB, S_FORM, S_FORMB, S_SIZE, S_RESET, S_TURN, S_DOWN = 740, 741, 742, 743, 744, 745, 746, 747, 748, 749
ANC = P295.ANC                                                            # (the anchor whose menu is open: bm.pvsel)
SEL = '@e[type=minecraft:armor_stand,tag=bm.sdsel,limit=1]'               # (the stand clicked: bm.sdsel)
ST = '@e[type=minecraft:armor_stand,tag=bm.sdst,limit=1]'                 # (a plain stand being dressed: bm.sdst)
PLAIN = 'type=minecraft:armor_stand,tag=!bm.ffa,nbt=!{Invisible:1b},nbt=!{Marker:1b}'
BOX = {'big': {'width': F(0.8), 'height': F(2.1)}, 'small': {'width': F(0.6), 'height': F(1.1)}}
TURN = 3                                                                  # (degrees a tick: a slow turn, 2 seconds a quarter)
STIR = 30                                                                 # (ticks a statue may move to settle into a pose)
OUT = {'n': 0}


def generate(G):
    import phase68 as P68
    fn, title, wjson = G.fn, G.title, G.wjson
    say = lambda txt, col='gray': title('@s', 'actionbar', T(txt, col))
    kinds = dict(P68.KINDS)
    holds = lambda i: f'*[minecraft:custom_data~{{bm:"{i}"}}]'
    st = lambda key, comp: f'data modify storage bm:ui wd.r_{key} set value {snbt(comp)}'
    fast, second = [], []

    # ---- a follower's item in the hand? (any of them)
    items = sorted({v[1] for v in kinds.values()})
    wjson('bm/predicate/p296/holds.json', {'condition': 'minecraft:any_of', 'terms': [
        {'condition': 'minecraft:entity_properties', 'entity': 'this',
         'predicate': {'slots': {'weapon.mainhand': {'predicates': {'minecraft:custom_data': G.snbt({'bm': i})}}}}} for i in items]})

    # ---- the click boxes on plain stands near someone holding one (every 5 ticks); gone when nobody near holds one
    fast += [f'execute as @a[gamemode=!spectator] at @s if entity @e[type=minecraft:armor_stand,tag=!bm.ffa,distance=..6] if predicate bm:p296/holds run function bm:p296/near',
             'execute as @e[type=minecraft:interaction,tag=bm.sdo] at @s run function bm:p296/ov_chk']
    fn('p296/near', [f'execute as @e[{PLAIN},distance=..6] at @s unless entity @e[type=minecraft:interaction,tag=bm.sdo,distance=..0.1] run function bm:p296/ov'])
    ov = lambda size: snbt(dict({'Tags': ['bm.sdo'], 'response': B(1)}, **BOX[size]))
    fn('p296/ov', [f'execute if entity @s[nbt={{Small:1b}}] run return run summon minecraft:interaction ~ ~ ~ {ov("small")}',
                   f'summon minecraft:interaction ~ ~ ~ {ov("big")}'])
    fn('p296/ov_chk', [f'execute unless entity @e[{PLAIN},distance=..0.1] run return run kill @s',
                       'execute if entity @a[distance=..8,gamemode=!spectator,predicate=bm:p296/holds] run return 0',
                       'kill @s'])
    # a click on one: the follower goes up (as the box, at it -> as the player)
    fast += ['execute as @e[type=minecraft:interaction,tag=bm.sdo] if data entity @s interaction at @s run function bm:p296/oclick',
             'execute as @e[type=minecraft:interaction,tag=bm.sdo] if data entity @s attack at @s run function bm:p296/ohit']
    fn('p296/oclick', ['tag @s add bm.sdme', f'tag @e[{PLAIN},distance=..0.1,limit=1] add bm.sdst',
                       'execute on target at @s run function bm:p296/place',
                       'tag @e[tag=bm.sdst] remove bm.sdst', 'tag @s remove bm.sdme', 'data remove entity @s interaction'])
    # (a punch on the box is meant for the stand: it goes on to it)
    fn('p296/ohit', [f'tag @e[{PLAIN},distance=..0.1,limit=1] add bm.sdst', f'execute on attacker run damage {ST} 1 minecraft:player_attack by @s',
                     'tag @e[tag=bm.sdst] remove bm.sdst', 'data remove entity @s attack'])
    fn('p296/place', [f'execute unless entity {ST} run return 0',
                      'execute unless predicate bm:p296/holds run return run ' + say('(Hold a follower\'s summoning item to put them on the stand.)'),
                      f'execute if items entity {ST} armor.* * run return run ' + say('(Take everything off the stand first - it holds just the follower.)'),
                      f'execute if items entity {ST} weapon.* * run return run ' + say('(Take everything off the stand first - it holds just the follower.)'),
                      f'execute at {ST} unless function bm:p37/allowed run return run ' + say('(Followers won\'t go on display here.)')] +
       [f'execute if items entity @s weapon.mainhand {holds(it)} run return run function bm:p296/new_{k}' for k, (n, it, *_r) in kinds.items()])
    for k, (n, *_r) in kinds.items():
        fn(f'p296/new_{k}', [f'scoreboard players set #k bm.rng {n}', 'function bm:p296/new'])
    # (as the player; the stand bm.sdst, the box bm.sdme; #k the kind)
    fn('p296/new', ['scoreboard players set #el bm.rng 0', 'execute if score @s bm.cpel matches 0.. run scoreboard players operation #el bm.rng = @s bm.cpel',
                    'kill @e[type=minecraft:interaction,tag=bm.sdme]',
                    f'execute as {ST} at @s run function bm:p296/make',
                    f'execute at {ST} run summon minecraft:marker ~ ~ ~ {{Tags:["bm.sdm","bm.sdnew"]}}',
                    'data modify entity @e[type=minecraft:marker,tag=bm.sdnew,limit=1] data.item set from entity @s SelectedItem',
                    'data modify entity @e[type=minecraft:marker,tag=bm.sdnew,limit=1] data.item.count set value 1',
                    'scoreboard players operation @e[type=minecraft:marker,tag=bm.sdnew,limit=1] bm.pid = #ff bm.pid',
                    'tag @e[tag=bm.sdnew] remove bm.sdnew',
                    'execute unless entity @s[gamemode=creative] run item modify entity @s weapon.mainhand {function:"minecraft:set_count",count:-1,add:true}',
                    'playsound minecraft:entity.armor_stand.place block @a[distance=..16] ~ ~ ~ 1 1.2',
                    f'execute as {ST} at @s run function bm:p296/spawn'])
    box = lambda size: snbt(dict({'Tags': ['bm.sdi', 'bm.sdnew'], 'response': B(1)}, **BOX[size]))
    fn('p296/make', ['function bm:p21/pid', 'scoreboard players operation #ff bm.pid = @s bm.pid',
                     'tag @s add bm.ffa', 'tag @s add bm.sda', 'execute if entity @s[nbt={NoGravity:1b}] run tag @s add bm.sdng',
                     'data merge entity @s[type=minecraft:armor_stand] {Invisible:1b,Invulnerable:1b,NoGravity:1b}',
                     'scoreboard players operation @s bm.ffk = #k bm.rng', 'scoreboard players set @s bm.ffon 1', 'scoreboard players set @s bm.ffsit 0',
                     'scoreboard players set @s bm.ffcd 0', 'scoreboard players set @s bm.ffm 0', 'scoreboard players operation @s bm.cpel = #el bm.rng',
                     'scoreboard players set @s bm.pvl 0', 'scoreboard players set @s bm.pvf 0',
                     f'execute if entity @s[nbt={{Small:1b}}] run summon minecraft:interaction ~ ~ ~ {box("small")}',
                     f'execute unless entity @s[nbt={{Small:1b}}] run summon minecraft:interaction ~ ~ ~ {box("big")}',
                     'scoreboard players operation @e[type=minecraft:interaction,tag=bm.sdnew,distance=..0.1] bm.pid = #ff bm.pid',
                     'tag @e[tag=bm.sdnew] remove bm.sdnew'])

    # ---- out they come, onto the stand (as the stand, at it: its facing)
    here = {}
    for k, v in kinds.items():
        L = G.FUNCS.get(v[4], [])
        here[k] = v[4]
        if len(L) == 1 and L[0].startswith('function bm:p291/go {f:"'):      # (phase291's: three blocks out - the stand wants them ON it)
            here[k] = L[0].split('{f:"', 1)[1].rstrip('"}').removeprefix('bm:')
    fn('p296/spawn', ['scoreboard players operation #ff bm.pid = @s bm.pid', 'scoreboard players set @s bm.ffm 0', 'scoreboard players set @s bm.ffcd 0',
                      'execute unless function bm:p37/allowed run return 0'] +
       [f'execute if score @s bm.ffk matches {n} run return run function bm:p296/spawn_{k}' for k, (n, *_r) in kinds.items()])
    for k, (n, _it, host, tag, _s, _d, _sel, name, col) in kinds.items():
        fn(f'p296/spawn_{k}', ['scoreboard players set #lfq bm.rng 1', f'function bm:{here[k]}',
                               # (3.4g, the owner: "Character placed on armor stands dont need to play their entry and exit animation" -
                               #  the arrival run to its end at once, quietly: stillstand.py)
                               #  (held first - its arrival's end lets it go, and a follower let go with no player for an owner goes home
                               #  - then held again)
                               f'execute as @e[type=minecraft:{host},tag={tag},distance=..8] if score @s bm.pid = #ff bm.pid positioned ~ ~ ~ run function bm:p296/hold',
                               'execute as @e[type=minecraft:marker,tag=bm.lfa,distance=..8] if score @s bm.pid = #ff bm.pid at @s run function bm:life/ffwd',
                               'scoreboard players set #lfq bm.rng 0',
                               f'execute as @e[type=minecraft:{host},tag={tag},distance=..8] if score @s bm.pid = #ff bm.pid positioned ~ ~ ~ run function bm:p296/hold',
                               'execute as @a[distance=..10] run ' + title('@s', 'actionbar', [
                                   T(f'{P295._cap(name)} takes their place on the stand. ', col),
                                   T('(Right-click: sit / stand. Sneak + right-click: turn. Punch: looks, forms & more.)', 'gray')])])
    fn('p296/hold', ['tag @s add bm.ffpet', 'tag @s add bm.sdpet', 'data merge entity @s {NoAI:1b,Invulnerable:1b,PersistenceRequired:1b}', 'tp @s ~ ~ ~ ~ 0',
                     f'scoreboard players set @s bm.sdmv {STIR}'])
    # (3.4g, the owner: "armor stand followers shouldn't move at all - they're essentially statues for display only" - a
    #  follower on a stand gets STIR ticks to settle into its pose (arriving, sitting or standing, a new look, form or size),
    #  then its own animation stops (stillstand.py guards every rig's anim and fidget with this score): a statue. The client
    #  draws a NoAI host exactly as posed, with no breathing, looking or swaying of its own.)
    G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.sdmv dummy']
    G.FUNCS['tick'].append('scoreboard players remove @e[tag=bm.sdpet,scores={bm.sdmv=1..}] bm.sdmv 1')
    fn('p296/stir', ['scoreboard players operation #ff bm.pid = @s bm.pid', 'function bm:p68/find',
                     f'scoreboard players set @e[tag=bm.ffp] bm.sdmv {STIR}', 'tag @e[tag=bm.ffp] remove bm.ffp'])

    # ---- each second, each stand (phase68's anchor check hands it here): the item's marker still there? the follower held still
    an = G.FUNCS['p68/anchor']
    an.insert(0, 'execute if entity @s[tag=bm.sda] run return run function bm:p296/anchor')
    fn('p296/anchor', ['scoreboard players operation #ff bm.pid = @s bm.pid',
                       'execute as @e[type=minecraft:marker,tag=bm.sdm,distance=..1.5] if score @s bm.pid = #ff bm.pid run tag @s add bm.sdok',
                       'execute unless entity @e[type=minecraft:marker,tag=bm.sdok] run return run function bm:p296/undo',
                       'tag @e[tag=bm.sdok] remove bm.sdok',
                       'execute as @e[type=minecraft:interaction,tag=bm.sdi,distance=..1.5] if score @s bm.pid = #ff bm.pid run tag @s add bm.sdok',
                       'execute unless entity @e[type=minecraft:interaction,tag=bm.sdok] run function bm:p296/rebox',
                       'tag @e[tag=bm.sdok] remove bm.sdok',
                       'function bm:p68/find',
                       'execute unless entity @e[tag=bm.ffp] run scoreboard players add @s bm.ffm 1',
                       'execute if entity @e[tag=bm.ffp] run scoreboard players set @s bm.ffm 0',
                       'execute as @e[tag=bm.ffp,sort=furthest] run function bm:p68/dup',
                       'scoreboard players operation #sit bm.rng = @s bm.ffsit',
                       'execute store result score #turn bm.rng if entity @s[tag=bm.sdturn]',
                       'execute as @e[tag=bm.ffp,tag=!bm.ffdup] positioned ~ ~ ~ run function bm:p296/keep',
                       'execute if score @s bm.ffm matches 3.. run function bm:p296/spawn',
                       'tag @e[tag=bm.ffp] remove bm.ffp', 'tag @e[tag=bm.ffdup] remove bm.ffdup'])
    fn('p296/rebox', [f'execute if entity @s[nbt={{Small:1b}}] run summon minecraft:interaction ~ ~ ~ {box("small")}',
                      f'execute unless entity @s[nbt={{Small:1b}}] run summon minecraft:interaction ~ ~ ~ {box("big")}',
                      'scoreboard players operation @e[type=minecraft:interaction,tag=bm.sdnew,distance=..0.1] bm.pid = #ff bm.pid',
                      'tag @e[tag=bm.sdnew] remove bm.sdnew'])
    # (as the follower, at the stand: right where it stands, its own way round; still; seated or not; turning or not)
    fn('p296/keep', ['data merge entity @s {NoAI:1b,Invulnerable:1b}', 'tp @s ~ ~ ~',
                     'execute if score #sit bm.rng matches 1 run data modify entity @s Sitting set value 1b',
                     'execute if score #turn bm.rng matches 1 run tag @s add bm.sdspin', 'execute unless score #turn bm.rng matches 1 run tag @s remove bm.sdspin'])
    G.FUNCS['tick'].append(f'execute as @e[tag=bm.sdspin] at @s run rotate @s ~{TURN} ~')      # (at @s: ~ is the command's own facing, not the entity's)
    # the stand gone (the marker's watch): the item drops where it stood, the follower goes
    second.append('execute as @e[type=minecraft:marker,tag=bm.sdm] at @s run function bm:p296/watch')
    fn('p296/watch', ['scoreboard players operation #ff bm.pid = @s bm.pid',
                      'execute as @e[type=minecraft:armor_stand,tag=bm.sda,distance=..1.5] if score @s bm.pid = #ff bm.pid run tag @s add bm.sdok',
                      'execute if entity @e[tag=bm.sdok] run return run tag @e[tag=bm.sdok] remove bm.sdok',
                      'execute if data entity @s data.item run summon minecraft:item ~ ~0.5 ~ {Item:{id:"minecraft:stone",count:1},PickupDelay:10s,Tags:["bm.sddrop"]}',
                      'data modify entity @e[type=minecraft:item,tag=bm.sddrop,limit=1,sort=nearest] Item set from entity @s data.item',
                      'tag @e[tag=bm.sddrop] remove bm.sddrop',
                      'scoreboard players set #lfq bm.rng 1',                    # (3.4g: gone at once, quietly)
                      'function bm:p68/find', 'execute as @e[tag=bm.ffp] at @s run function bm:p68/drop', 'tag @e[tag=bm.ffp] remove bm.ffp',
                      'execute as @e[type=minecraft:marker,tag=bm.lfa,distance=..8] if score @s bm.pid = #ff bm.pid at @s run function bm:life/ffwd',
                      'scoreboard players set #lfq bm.rng 0',
                      'execute as @e[type=minecraft:interaction,tag=bm.sdi,distance=..1.5] if score @s bm.pid = #ff bm.pid run kill @s',
                      'kill @s'])
    # (as the stand) the display taken down: the follower goes, the boxes and marker go, the stand plain again (the item: the caller's)
    fn('p296/undo', ['scoreboard players operation #ff bm.pid = @s bm.pid',
                     # (3.4g: gone at once, quietly - no going-home moment played out: stillstand.py)
                     'scoreboard players set #lfq bm.rng 1',
                     'function bm:p68/find', 'execute as @e[tag=bm.ffp] at @s run function bm:p68/drop', 'tag @e[tag=bm.ffp] remove bm.ffp',
                     'execute as @e[type=minecraft:marker,tag=bm.lfa,distance=..8] if score @s bm.pid = #ff bm.pid at @s run function bm:life/ffwd',
                     'scoreboard players set #lfq bm.rng 0',
                     'execute as @e[type=minecraft:interaction,tag=bm.sdi,distance=..1.5] if score @s bm.pid = #ff bm.pid run kill @s',
                     'execute as @e[type=minecraft:marker,tag=bm.sdm,distance=..1.5] if score @s bm.pid = #ff bm.pid run kill @s',
                     'data merge entity @s[type=minecraft:armor_stand] {Invisible:0b,Invulnerable:0b}',
                     'execute unless entity @s[tag=bm.sdng] run data merge entity @s {NoGravity:0b}',
                     'tag @s remove bm.ffa', 'tag @s remove bm.sda', 'tag @s remove bm.sdng', 'tag @s remove bm.sdturn',
                     'scoreboard players reset @s',
                     'particle minecraft:poof ~ ~1 ~ 0.3 0.6 0.3 0 10'])

    # ---- on display: the box clicked (right: sit / stand; sneaking: turn) or punched (the menu)
    fast += ['execute as @e[type=minecraft:interaction,tag=bm.sdi] if data entity @s interaction at @s run function bm:p296/click',
             'execute as @e[type=minecraft:interaction,tag=bm.sdi] if data entity @s attack at @s run function bm:p296/punch']
    pick = ['scoreboard players operation #ff bm.pid = @s bm.pid',
            'execute as @e[type=minecraft:armor_stand,tag=bm.sda,distance=..1.5] if score @s bm.pid = #ff bm.pid run tag @s add bm.sdsel']
    fn('p296/click', pick + [f'execute if entity {SEL} on target run function bm:p296/who', 'tag @e[tag=bm.sdsel] remove bm.sdsel', 'data remove entity @s interaction'])
    fn('p296/punch', pick + [f'execute if entity {SEL} on attacker run function bm:p296/open', 'tag @e[tag=bm.sdsel] remove bm.sdsel', 'data remove entity @s attack'])
    fn('p296/who', ['execute if predicate bm:p20/sneaking run return run function bm:p296/turn', 'function bm:p296/sit'])
    names = lambda line: [f'execute if score {SEL} bm.ffk matches {n} run ' + line(name, col) for k, (n, _i, _h, _t, _s, _d, _sel, name, col) in kinds.items()]
    fn('p296/sit', [f'execute as {SEL} at @s run function bm:p296/sit_a',
                    'playsound minecraft:entity.armor_stand.hit player @s ~ ~ ~ 0.4 1.6'] +
       [f'execute if score {SEL} bm.ffsit matches 1 if score {SEL} bm.ffk matches {n} run ' + title('@s', 'actionbar', T(f'{P295._cap(name)} sits down on the stand.', col))
        for k, (n, _i, _h, _t, _s, _d, _sel, name, col) in kinds.items()] +
       [f'execute if score {SEL} bm.ffsit matches 0 if score {SEL} bm.ffk matches {n} run ' + title('@s', 'actionbar', T(f'{P295._cap(name)} stands up.', col))
        for k, (n, _i, _h, _t, _s, _d, _sel, name, col) in kinds.items()])
    # (as the stand) sit or stand them now, not at the next second
    fn('p296/sit_a', ['execute store success score #s bm.rng unless score @s bm.ffsit matches 1', 'scoreboard players operation @s bm.ffsit = #s bm.rng',
                      'scoreboard players operation #ff bm.pid = @s bm.pid', 'function bm:p68/find',
                      'execute if score #s bm.rng matches 1 as @e[tag=bm.ffp] run data modify entity @s Sitting set value 1b',
                      'execute if score #s bm.rng matches 0 as @e[tag=bm.ffp] run data modify entity @s Sitting set value 0b',
                      f'scoreboard players set @e[tag=bm.ffp] bm.sdmv {STIR}',
                      'tag @e[tag=bm.ffp] remove bm.ffp'])
    fn('p296/turn', [f'execute as {SEL} at @s run function bm:p296/turn_a',
                     f'execute if entity {SEL.replace("limit=1", "tag=bm.sdturn,limit=1")} run return run ' + say('They turn slowly round. (Sneak + right-click again to stop.)'),
                     say('They hold still.')])
    fn('p296/turn_a', ['execute store success score #t bm.rng unless entity @s[tag=bm.sdturn]',
                       'execute if score #t bm.rng matches 1 run tag @s add bm.sdturn', 'execute if score #t bm.rng matches 0 run tag @s remove bm.sdturn',
                       'scoreboard players operation #ff bm.pid = @s bm.pid', 'function bm:p68/find',
                       'execute if score #t bm.rng matches 1 run tag @e[tag=bm.ffp] add bm.sdspin', 'execute if score #t bm.rng matches 0 run tag @e[tag=bm.ffp] remove bm.sdspin',
                       'playsound minecraft:block.note_block.chime block @a[distance=..12] ~ ~ ~ 0.6 1.6',
                       'tag @e[tag=bm.ffp] remove bm.ffp'])
    fn('p296/open', ['scoreboard players operation #me bm.pid = @s bm.pid', P295.CLEAR, f'scoreboard players operation {SEL} bm.pvp = @s bm.pid', f'tag {SEL} add bm.pvsel', 'function bm:p296/page',
                     'tag @e[tag=bm.pvsel] remove bm.pvsel', 'playsound minecraft:entity.armor_stand.hit player @s ~ ~ ~ 0.5 1.3'])

    # ---- the menu (as you; the stand bm.pvsel) - the frame's looks, forms and size (phase295, run as the stand)
    note = P28.body([T('A preview: any look or form, even the locked ones - nothing is unlocked or bought, and your own follower '
                       'isn\'t changed.', 'gray')], 300)
    for w, (n, _it, _h, _t, _s, _d, _sel, name, col) in kinds.items():
        L, Fm, Z = P295.looks(w), P295.forms(w), P295.SIZE.get(w)
        page = [f'scoreboard players set @s bm.menu {SMENU}', 'data remove storage bm:ui wd',
                f'execute unless score {ANC} bm.pvl matches 0.. run scoreboard players set {ANC} bm.pvl 0',
                f'execute unless score {ANC} bm.pvf matches 0.. run scoreboard players set {ANC} bm.pvf 0']
        btns = []
        if len(L) > 1:
            page += [f'execute if score {ANC} bm.pvl matches {i} run ' + st('look', T(nm, c, bold=True)) for i, (nm, c, _l) in enumerate(L)]
            btns += [P28.btn([T('Look › ', 'gray'), '@@RAW:r_look@@'], S_LOOK, width=150, tooltip=T(f'The next look in {name}\'s wardrobe ({len(L) - 1} in all).', 'gray')),
                     P28.btn(T('‹ Back a look', 'gray'), S_LOOKB, width=150)]
        if len(Fm) > 1:
            page += [f'execute if score {ANC} bm.pvf matches {i} run ' + st('form', T(nm, c, bold=True)) for i, (nm, c, _l) in enumerate(Fm)]
            btns += [P28.btn([T('Form › ', 'gray'), '@@RAW:r_form@@'], S_FORM, width=150, tooltip=T(f'{name}\'s next form ({len(Fm) - 1} in all).', 'gray')),
                     P28.btn(T('‹ Back a form', 'gray'), S_FORMB, width=150)]
        if Z:
            page += [st('size', T('Full', 'white', bold=True)), f'execute if score {ANC} {Z} matches 1 run ' + st('size', T('Companion', P295.GOLD, bold=True))]
            btns.append(P28.btn([T('Size: ', 'gray'), '@@RAW:r_size@@'], S_SIZE, width=150, tooltip=T('Full size, or shrunk to companion size.', 'gray')))
        page += [st('sit', T('Sit down', 'white')), f'execute if score {ANC} bm.ffsit matches 1 run ' + st('sit', T('Stand up', 'white')),
                 st('turn', T('Turn slowly', 'white')), f'execute if entity {ANC.replace("limit=1", "tag=bm.sdturn,limit=1")} run ' + st('turn', T('Stop turning', 'white'))]
        btns += [P28.btn('@@RAW:r_sit@@', S_SIT, width=150, tooltip=T('Right-click the stand does this too.', 'gray')),
                 P28.btn('@@RAW:r_turn@@', S_TURN, width=150, tooltip=T('Sneak + right-click the stand does this too.', 'gray'))]
        if L or Fm or Z:
            btns.append(P28.btn(T('Their own look again', 'white'), S_RESET, width=150))
        btns.append(P28.btn(T('Take them down', '#ff9a8a'), S_DOWN, width=150, tooltip=T('The item back in your hand, and the stand a plain stand again.', 'gray')))
        page.append(f'function bm:p296/{w}/dlg with storage bm:ui wd')
        fn(f'p296/{w}/page', page)
        dlg = P28.multi([T(P295._cap(name), col, bold=True), T('  ·  on the stand', 'gray')], [note] if (L or Fm or Z) else [], btns, columns=2, exit_label='Done')
        fn(f'p296/{w}/dlg', [f'$dialog show @s {P28.inline(dlg)}'])
        OUT['n'] += 1
    fn('p296/page', [f'execute if score {ANC} bm.ffk matches {v[0]} run return run function bm:p296/{w}/page' for w, v in kinds.items()])
    # the buttons (as you): the stand you opened, within 12 blocks (phase295's find: the anchor whose menu you opened)
    fn('p296/act', [f'execute unless score @s bm.menu matches {SMENU} run return run function bm:p28/stale',
                    'scoreboard players operation #me bm.pid = @s bm.pid', 'function bm:p295/f/find',
                    f'execute unless entity {ANC.replace("limit=1", "tag=bm.sda,limit=1")} run return run function bm:p296/lost',
                    f'execute if score #act bm.pay matches {S_DOWN} run return run function bm:p296/down',
                    f'tag {ANC} add bm.sdsel',
                    f'execute if score #act bm.pay matches {S_SIT} run function bm:p296/sit',
                    f'execute if score #act bm.pay matches {S_TURN} run function bm:p296/turn',
                    f'execute if score #act bm.pay matches {S_LOOK} as {ANC} at @s run function bm:p295/f/do_ln',
                    f'execute if score #act bm.pay matches {S_LOOKB} as {ANC} at @s run function bm:p295/f/do_lb',
                    f'execute if score #act bm.pay matches {S_FORM} as {ANC} at @s run function bm:p295/f/do_fn',
                    f'execute if score #act bm.pay matches {S_FORMB} as {ANC} at @s run function bm:p295/f/do_fb',
                    f'execute if score #act bm.pay matches {S_SIZE} as {ANC} at @s run function bm:p295/f/do_z',
                    f'execute if score #act bm.pay matches {S_RESET} as {ANC} at @s run function bm:p295/f/do_reset',
                    f'execute if score #act bm.pay matches {S_LOOK}..{S_RESET} at {ANC} run particle minecraft:wax_on ~ ~1 ~ 0.3 0.5 0.3 0 6',
                    f'execute if score #act bm.pay matches {S_LOOK}..{S_RESET} as {ANC} at @s run function bm:p296/stir',
                    'tag @e[tag=bm.sdsel] remove bm.sdsel',
                    'function bm:p296/page', 'tag @e[tag=bm.pvsel] remove bm.pvsel'])
    fn('p296/lost', ['tag @e[tag=bm.pvsel] remove bm.pvsel', say('(That stand isn\'t near you any more.)')])
    # Take them down (as you): the item back in your hand (or at your feet), the stand plain
    fn('p296/down', [f'scoreboard players operation #ff bm.pid = {ANC} bm.pid',
                     f'execute at {ANC} as @e[type=minecraft:marker,tag=bm.sdm,distance=..1.5] if score @s bm.pid = #ff bm.pid run tag @s add bm.sdmsel',
                     'execute if data entity @e[type=minecraft:marker,tag=bm.sdmsel,limit=1] data.item run summon minecraft:item ~ ~0.3 ~ '
                     '{Item:{id:"minecraft:stone",count:1},PickupDelay:0s,Tags:["bm.sddrop"]}',
                     'data modify entity @e[type=minecraft:item,tag=bm.sddrop,limit=1,sort=nearest] Item set from entity @e[type=minecraft:marker,tag=bm.sdmsel,limit=1] data.item',
                     'tag @e[tag=bm.sddrop] remove bm.sddrop', 'tag @e[tag=bm.sdmsel] remove bm.sdmsel',
                     f'execute as {ANC} at @s run function bm:p296/undo',
                     'tag @e[tag=bm.pvsel] remove bm.pvsel', 'scoreboard players set @s bm.menu 0', 'dialog clear @s',
                     'playsound minecraft:entity.armor_stand.break player @s ~ ~ ~ 0.6 1.2', say('Taken down - the item\'s back with you.')])

    # ---- the routes (exact codes: 740-749 are this phase's own)
    G.FUNCS['p28/act'] += [f'execute if score #act bm.pay matches {c} run return run function bm:p296/act' for c in range(S_SIT, S_DOWN + 1)]
    P28.MENU.update({'tryon_stand': SMENU})
    G.FUNCS['loop/fast'][-1:-1] = fast
    G.FUNCS['loop/second'][-1:-1] = second
    # (a follower's own "wake up" - NoAI off once their move is done - never reaches one on a stand: Bender's and Henry's skipped
    # nobody, and woke theirs every second)
    woke = 0
    for name in list(G.FUNCS):
        L = G.FUNCS[name]
        for i, l in enumerate(L):
            if 'NoAI:0b' in l and l.startswith('execute as @e[') and 'bm.sdpet' not in l and 'data merge entity @s {NoAI:0b' in l:
                L[i] = l.replace('execute as @e[', 'execute as @e[tag=!bm.sdpet,', 1); woke += 1
    assert woke >= 2, woke
    OUT['woke'] = woke
    return OUT['n'], len(items)
