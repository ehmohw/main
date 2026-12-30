"""3.2t: A DOLL BRINGS THEM BACK - the owner: "Some followers can only be recruited one time ... I'd like if every character doll
could be used to earn a follower's item again, if placed and an appropriate item is used on it. And only if the followers item
isn't currently in the player's inventory or on their wheel/pack."

Set a follower's doll down (phase141, Emma's phase46) and right-click it holding the gift that follower loves (OFFER below: a fish
for Emma, an amethyst shard for Cecil, a bone for Donado...). The gift is taken, and their summoning item is yours again - if:
  - you have met them (bm:met/<kind>: held their item once, as Cecil's doll counter asks); a stranger's doll is only a doll;
  - their item is nowhere about you: not on your Partner Wheel (bm.pw<slot>, carried or not), not in your inventory, off hand,
    cursor or ender chest, nor in a bag or shulker box you carry (as the Lightbringer's doll and Pearlman's card ask).
Otherwise a word says why, and the gift stays in your hand. The doll stays set down (and still twirls).
The Lightbringer keeps her own way back (phase236: her doll set down by a Golden Cross, in hard mode) - hers is a descent.
A doll's tooltip says so ("Right-click it with ...: their item again, if you've lost it")."""
from items import ITEMS, T

# (follower: (the gift - a vanilla item id, its words in the tooltip))
OFFER = {
    'emma': ('minecraft:cooked_salmon', 'a cooked salmon'), 'cecil': ('minecraft:amethyst_shard', 'an amethyst shard'),
    'celi': ('minecraft:blue_ice', 'blue ice'), 'leo': ('minecraft:nautilus_shell', 'a nautilus shell'),
    'demo': ('minecraft:lightning_rod', 'a lightning rod'), 'killerwatt': ('minecraft:redstone_block', 'a block of redstone'),
    'apo': ('minecraft:soul_lantern', 'a soul lantern'), 'tul': ('minecraft:prismarine_crystals', 'prismarine crystals'),
    'zib': ('minecraft:glowstone_dust', 'glowstone dust'), 'pearl': ('minecraft:cod', 'a raw cod'),
    'donado': ('minecraft:bone', 'a bone'), 'wil': ('minecraft:lily_of_the_valley', 'a lily of the valley'),
    'frog': ('minecraft:slime_ball', 'a slimeball'), 'fishy': ('minecraft:dried_kelp', 'dried kelp'),
    'dennis': ('minecraft:iron_ingot', 'an iron ingot'), 'pistachio': ('minecraft:pumpkin_pie', 'a pumpkin pie'),
    'omega': ('minecraft:soul_torch', 'a soul torch'), 'ashur': ('minecraft:magma_cream', 'magma cream'),
    'chef': ('minecraft:baked_potato', 'a baked potato'), 'neighbor': ('minecraft:note_block', 'a note block'),
    'ava': ('minecraft:blue_orchid', 'a blue orchid'), 'pearlq': ('minecraft:ender_pearl', 'an ender pearl'),
    'bloo': ('minecraft:blaze_powder', 'blaze powder'), 'stalker': ('minecraft:spider_eye', 'a spider eye'),
    'lantern': ('minecraft:carved_pumpkin', 'a carved pumpkin'), 'bender': ('minecraft:snowball', 'a snowball'),
    'bones': ('minecraft:cooked_cod', 'a cooked cod'), 'capshun': ('minecraft:paper', 'a sheet of paper'),
    'kettle': ('minecraft:feather', 'a feather'), 'rufus': ('minecraft:emerald', 'an emerald (his fee)'),
    'henry': ('minecraft:salmon', 'a raw salmon'), 'nia': ('minecraft:bell', 'a bell'),
    'gem': ('minecraft:diamond', 'a diamond'), 'batty': ('minecraft:glow_berries', 'glow berries'),
    'eggbert': ('minecraft:egg', 'an egg'), 'count': ('minecraft:clock', 'a clock'),
    'pxcecil': ('minecraft:amethyst_shard', 'an amethyst shard'), 'pxleo': ('minecraft:nautilus_shell', 'a nautilus shell'),
    'pxemma': ('minecraft:cooked_salmon', 'a cooked salmon'), 'sky': ('minecraft:white_wool', 'white wool (a cloud)'),
    'dragon': ('minecraft:black_dye', 'black dye (a crayon)'), 'eraser': ('minecraft:pink_dye', 'pink dye'),
    'cursor': ('minecraft:white_dye', 'white dye'), 'inkblot': ('minecraft:ink_sac', 'an ink sac'),
    'speech': ('minecraft:writable_book', 'a book and quill'), 'dryad': ('minecraft:brown_mushroom', 'a brown mushroom'),
    'sovereign': ('minecraft:iron_chain', 'an iron chain'), 'vexis': ('minecraft:ender_eye', 'an eye of ender'),
    'mireling': ('minecraft:lily_pad', 'a lily pad'), 'keeper': ('minecraft:lead', 'a lead'),
    'ratking': ('minecraft:gold_ingot', 'a gold ingot'), 'glitch': ('minecraft:redstone', 'redstone dust'),
    'cake': ('minecraft:sugar', 'sugar'), 'sapling': ('minecraft:bone_meal', 'bone meal'),
    'spawner': ('minecraft:blaze_rod', 'a blaze rod'), 'cairn': ('minecraft:honeycomb', 'a honeycomb (amber)'),
    'knight': ('minecraft:shield', 'a shield'), 'mimic': ('minecraft:chest', 'a chest'),
    'ferro': ('minecraft:compass', 'a compass'), 'rex': ('minecraft:glow_ink_sac', 'a glow ink sac'),
    'talus': ('minecraft:moss_block', 'a moss block'), 'trivyrn': ('minecraft:fire_charge', 'a fire charge'),
    'gdoodle': ('minecraft:golden_carrot', 'a golden carrot'), 'emerson': ('minecraft:nautilus_shell', 'a nautilus shell'), 'axel': ('minecraft:pumpkin_pie', 'a pumpkin pie'),
    'gameboy': ('minecraft:comparator', 'a comparator'), 'aristo': ('minecraft:sweet_berries', 'sweet berries'), 'axiom': ('minecraft:raw_iron', 'raw iron'), 'patch': ('minecraft:honeycomb' if False else 'minecraft:flint', 'flint'),
    'allie': ('minecraft:cake', 'a cake'), 'steve': ('minecraft:oak_log', 'an oak log'), 'vivi': ('minecraft:gold_ingot', 'a gold ingot'), 'fract': ('minecraft:amethyst_shard', 'an amethyst shard'), 'galax': ('minecraft:sugar', 'sugar'),
}
OWN_WAY = {'lightbringer'}                  # (her own way back: phase236's doll by a Golden Cross)
ALIAS = {'killerwatt': 'kw', 'donado': 'don'}   # (Cecil's doll counter's kind -> the wheel's key)
OUT = {}


def dolls():
    """[(doll, kind)] - every doll Cecil sells, and Emma's"""
    import phase158 as P158
    return list(P158.DOLL_KIND.items()) + [('emma_doll', 'emma')]


def lore_line(G=None):
    """the line each doll's tooltip gains"""
    out = {}
    for d, k in dolls():
        if k in OWN_WAY or k not in OFFER:
            continue
        out[d] = (f'Right-click it with {OFFER[k][1]}: their item again, if you\'ve lost it.', 'blue')
    return out


def lore():
    """each doll's tooltip: the gift it takes - before its "Sneak + punch: pick it up". Run early (gen_dp, at the item
    setup), before the shops copy the dolls into their trades."""
    from items import _wrap_dots
    for d, (txt, col) in lore_line().items():
        L = ITEMS[d]['comps']['minecraft:lore']
        if any(txt[:30] in str(x) for x in L):
            continue
        k = next((i for i, x in enumerate(L) if 'Sneak + punch' in str(x)), len(L))
        L[k:k] = [T(t_, c_) for t_, c_ in _wrap_dots(txt, col)]


def generate(G):
    import phase179 as P179
    fn, title, give = G.fn, G.title, G.give
    holds = lambda i: f'*[minecraft:custom_data~{{bm:"{i}"}}]'
    bag = lambda i: f'*[minecraft:container~{{items:{{contains:[{{predicates:{{"minecraft:custom_data":{{bm:"{i}"}}}}}}]}}}}]'
    fast = G.FUNCS['loop/fast']
    wheel = {e[0]: (i, e) for i, e in enumerate(P179.PW)}
    clicks = {}
    for l in fast:
        if ' if data entity @s interaction at @s run function bm:' in l and 'type=minecraft:interaction,tag=bm.' in l:
            tag = l.split('tag=bm.', 1)[1].split(']', 1)[0]
            clicks[tag] = l.rsplit('function bm:', 1)[1]
    n = 0
    for d, k in dolls():
        if k in OWN_WAY:
            continue
        assert k in OFFER, f'phase297: no gift for {k}\'s doll ({d}) - add one to OFFER'
        w = ALIAS.get(k, k)
        assert w in wheel, f'phase297: {k} ({d}) is not on the Partner Wheel'
        slot, (_w, name, col, _h, _t, _tr, _ho, iid) = wheel[w]
        assert f'bm/advancement/met/{k}.json' in G.JSITE, f'phase297: no bm:met/{k}'
        hit = 'emmahit' if d == 'emma_doll' else f'{d}hit'
        assert hit in clicks, f'phase297: no click for {d} ({hit})'
        gift, words = OFFER[k]
        met = f'entity @s[advancements={{bm:met/{k}=true}}]'
        H = holds(iid)
        word = lambda txt: title('@s', 'actionbar', T(txt, '#e8d8ff', italic=True))
        fn(f'p297/{k}', [f'execute unless {met} run return run ' + word(f'Only a doll, for now - you have never met {name}.'),
                         f'execute if score @s bm.pw{slot} matches 1 run return run function bm:p297/{k}_has',
                         f'execute if items entity @s container.* {H} run return run function bm:p297/{k}_has',
                         f'execute if items entity @s weapon.offhand {H} run return run function bm:p297/{k}_has',
                         f'execute if items entity @s player.cursor {H} run return run function bm:p297/{k}_has',
                         f'execute if items entity @s enderchest.* {H} run return run function bm:p297/{k}_has',
                         f'execute if items entity @s container.* {bag(iid)} run return run function bm:p297/{k}_has',
                         'execute unless entity @s[gamemode=creative] run item modify entity @s weapon.mainhand {function:"minecraft:set_count",count:-1,add:true}',
                         give(iid),
                         'playsound minecraft:block.amethyst_block.resonate player @a[distance=..12] ~ ~ ~ 0.8 1.3',
                         'playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.5 1.6',
                         'execute as @e[type=minecraft:interaction,tag=bm.p297me,limit=1] at @s run particle minecraft:totem_of_undying ~ ~0.6 ~ 0.25 0.35 0.25 0.25 30',
                         title('@s', 'actionbar', [T(f'The doll takes {words} - and glows. ', '#e8d8ff', italic=True),
                                                   T(f'{ITEMS[iid]["name"]} is yours again.', col)])])
        fn(f'p297/{k}_has', [word(f'The doll glows warmly - you still have {ITEMS[iid]["name"]} (on your wheel, or about you).')])
        click = G.FUNCS[clicks[hit]]
        click[0:0] = ['tag @s add bm.p297me', f'execute on target if items entity @s weapon.mainhand {gift} run function bm:p297/{k}', 'tag @s remove bm.p297me']
        n += 1
    OUT['n'] = n
    return n, len(set(g for g, _w in OFFER.values()))
