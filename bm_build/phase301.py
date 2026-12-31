"""3.5s: THE GEM OF CHAOS, the pack's half - follower 65 lives in the Companion (life/ChaosGem.java: its rite, boss, body, menus);
what the pack still does for it is here: where it's bought (Vesper's catalyst, the Tailor's looks and aura, the Recruiter's
contract, Cecil's doll), its place on the Rat Pack and the Partner Wheel, the three-follower cap and the full-house card, the raid
crew's count, its bond advancements, and its art (vendor/chaos: models and textures as they were made in 3.5l - there is no
generator for them, so they're kept as files).

It was first patched straight into a built pack and never into the source; this is that work, written where a build makes it.

Its numbers: 90 on the Rat Pack (bm.pw90, storage bm:pw p<pid>.k90), 90 on the full-house card. (Until 5.6 they were 64 and 63; the six new followers count on through those, so a world from before is moved over once a player: p301/move, tag bm.cxm90.)
Never move them again: they're saved in worlds."""
import json, os, shutil
from items import T, item
from nbt import snbt
import phase28 as P28

NAME, COL = 'The Gem of Chaos', '#d848ff'
TCOL = '#e040c8'                       # (its name at the Tailor's)
SLOT, FHW = 90, 90
HOST = 'type=minecraft:wolf,tag=bm.cxpet'
OUT = HOST + ',tag=!bm.ffpet'          # (not a framed one)
HERE = os.path.dirname(os.path.abspath(__file__))
B_CATALYST, B_PAGE, B_AURA, B_CONTRACT, B_SWAP = 3249, 8540, 8541, 8542, 8543          # (5.6: its own block, 8540-8549: the new followers' codes had run on into the old ones)
LOOKS = [   # (code, its bit in bm.cx_wucos, name, price, colour) - ChaosGem.LOOK_NAMES, in its order
    (8544, 2, 'Crimson Dread', 64, '#ff3050'), (8545, 4, 'Abyssal Void', 64, '#a050ff'), (8546, 8, 'Gilded Spire', 640, '#ffd050'),
    (8547, 16, 'Diamond Monolith', 1024, '#48f0ff'), (8548, 32, 'Netherite Obelisk', 1536, '#8a7080')]
AURA, AURA_PRICE, CONTRACT_PRICE, CATALYST_PRICE = 'Singularity Aura', 1280, 192, 15

# ---- its items (the Companion hands them out from their own loot tables, bm:items/<id>)
item('chaos_prism', 'minecraft:amethyst_shard', 'The Fractured Reliquary', COL,
     ['Obsidian, wrapped tight around something that did not want to be kept.', 'It hums when you\'re angry. It hums louder when you aren\'t.',
      ('Use: call the Gem of Chaos (again: call it over).', 'blue'), ('Sneak + use: its menu.', 'blue'),
      ('It alone walks a Dread Night with you.', 'light_purple'), ('If it breaks: it folds itself home. Call it again.', 'gray')],
     model='bm:chaos_prism', stack=1, cat='magic', glint=True, tier=3)
item('chaos_catalyst', 'minecraft:amethyst_shard', 'Cracked Prism', '#ff3078',
     ['One of Creativity\'s prisms. It dropped this one, once, and drew over the gap.', 'Something on the other side of the crack is drawing back.',
      ('Use on a Dread Night, under the open Overworld sky:', 'blue'), ('call out what\'s in there. Bring friends, and room.', 'blue')],
     model='bm:chaos_catalyst', stack=1, cat='magic', glint=True, tier=3)
item('chaos_contract', 'minecraft:paper', 'Raid Contract: The Gem of Chaos', COL,
     ['Signed in violet ink. The signature keeps moving.', ('Use: sign it on to your Raid Crew, for good.', 'blue')], model='bm:chaos_contract', stack=1, cat='misc', glint=True)
item('doll_chaos', 'minecraft:paper', 'Gem of Chaos Doll', COL, ['A miniature obsidian Dread Spire with a glowing violet eye.', ('Right-click a block: set it down.', 'blue'),
                                                                 ('Sneak + right-click it: its other forms.', 'blue'), ('Punch: pick it up.', 'gray')],
     model='bm:doll_chaos', stack=16, cat='fun')


# ---- its bonds: pairs and trios like everyone's (phase188's, phase100's) - what they give each second side by side, how they meet, what
#      they say. (Until 3.5t the mod did its own: a burst of effects now and then, its own banners, everything granted at a glance.)
def _bonds():
    import phase100 as P100, phase125 as P125, phase188 as P188
    O, REGEN = P188.O, P188.REGEN
    P100.WHO.setdefault('chaos', ('wolf', 'bm.cxpet'))
    P188.VNAME['chaos'] = NAME; P100.VOICE.setdefault(NAME, (COL, '#ecc8ff'))
    for w in ('gem', 'sovereign', 'stalker', 'keeper', 'henry', 'nia', 'bender', 'capshun', 'emma'):
        r = P125.WHO[w]
        P100.WHO.setdefault(w, (r[3], r[4])); nm = P188.VNAME.setdefault(w, r[0][:1].upper() + r[0][1:]); P100.VOICE.setdefault(nm, (r[2], '#e8e4f0'))
    e = lambda x, t=3, a=0: f'effect give {O} minecraft:{x} {t} {a} true'
    foes = lambda x, a=0: f'effect give @e[{P188.FOE},distance=..8] minecraft:{x} 3 {a}'
    P188.PAIRS.update({
        'cx_gem': ('chaos', 'gem', 'Creation and Collapse', COL, 'The Gem of Chaos and the Gem of Creativity - one draws it, one breaks it', [e('haste'), e('luck'), e('strength')],
                   [('gem', '(it draws a small star in the air, and pushes it over: :D ?)'), ('chaos', '(it turns the star inside out. It gives it back.)')],
                   [('gem', '(a flower, in light: ^-^)', 'chaos', '(it adds one thorn. It thinks about it, and adds another.)'),
                    ('chaos', '(it cracks a pebble, very neatly, into nine)', 'gem', '(o_o ... it colours in all nine)')]),
        'cx_sovereign': ('chaos', 'sovereign', 'The Crown and the Crack', '#ff3070', 'The Gem of Chaos and the Bound Sovereign - it knew its king before the chains', [e('strength', 3, 1), e('resistance'), foes('weakness')],
                         [('sovereign', 'You. You were in the crown, once. I had wondered where you fell.'), ('chaos', '(it dips its spire. It has not dipped it to anybody else.)')],
                         [('sovereign', 'Do you miss it? The dark, whole?', 'chaos', '(a long low note. Then a shorter, lighter one.)'),
                          ('chaos', '(it settles over the Sovereign\'s head, exactly where a crown would go)', 'sovereign', '...No. Not again. But I thank you.')]),
        'cx_stalker': ('chaos', 'stalker', 'Children of the Night', '#ff2860', 'The Gem of Chaos and the Stalker - out on the one night nobody else is', [e('night_vision', 15), e('speed'), foes('slowness')],
                       [('stalker', '(it stops. It looks up at the spire for a very long time.)'), ('chaos', '(its eye narrows to a line. Then, slowly, it opens.)')],
                       [('stalker', '(it stands exactly where the spire\'s shadow falls)', 'chaos', '(it moves the shadow over, so there\'s room)')]),
        'cx_emma': ('chaos', 'emma', 'Wraithfire and Rift', '#ff7ad0', 'The Gem of Chaos and Emma - she waved first', [e('fire_resistance', 12), e('speed'), '{B} run ' + REGEN],
                    [('emma', 'Hi! I\'m Emma! Are you - oh, wow, you\'re all pointy. Can I...? No? Okay. I\'ll just stand here, then.'), ('chaos', '(it leans, about an inch, toward her)')],
                    [('emma', 'It hums when I hum! Listen - see? It does the low part.', 'chaos', '(it does the low part)'),
                     ('chaos', '(it breaks a thornbush out of her way without being asked)', 'emma', 'See, everyone\'s wrong about you.')]),
        'cx_keeper': ('chaos', 'keeper', 'Mended', '#ffd050', 'The Gem of Chaos and the Keeper of Bonds - gold in every crack', [f'execute as {O} run {REGEN}', e('resistance'), REGEN],
                      [('keeper', 'I could mend you, little one. I would only ask first.'), ('chaos', '(it considers this for longer than it considers most things. It shows one crack. Just the one.)')],
                      [('keeper', 'There. Gold, where it broke. Does it hurt?', 'chaos', '(it chimes - and for once the note is in tune)')]),
        'cx_bender': ('chaos', 'bender', 'Good Boy, Bad Omen', '#e0a860', 'The Gem of Chaos and Bender - he thinks it\'s a stick', [e('speed', 3, 1), e('strength')],
                      [('bender', '(he looks at the biggest needle on its crown. He sits. He is being SO good.)'), ('chaos', '(it looks at the dog. It lowers one needle.)')],
                      [('chaos', '(it throws a shard of itself across the field)', 'bender', '(HE BRINGS IT BACK)'),
                       ('bender', '(growls at nothing, just behind the spire)', 'chaos', '(the nothing leaves)')]),
        'cx_capshun': ('chaos', 'capshun', 'Unreliable Narrator', '#f0f0f0', 'The Gem of Chaos and Mr. Capshun - it edits', [e('luck', 3, 1), e('haste')],
                       [('capshun', '[Mr. Capshun narrates: "And then a dreadful spire appeared, and was perfectly nice about it."]'), ('chaos', '(it crosses out "nice")')],
                       [('capshun', '[Mr. Capshun narrates: "All was calm."]', 'chaos', '(it adds a comma. Things are now less calm.)')]),
        'cx_henry': ('chaos', 'henry', 'Nine Lives, No Rules', '#c8b8a8', 'The Gem of Chaos and Henry - knocking things off things', [e('speed'), e('night_vision', 15), e('jump_boost')],
                     [('henry', '(Henry looks the spire up and down, and pushes a flowerpot off a ledge, to see)'), ('chaos', '(it pushes off the ledge)')],
                     [('henry', '(bats at a drifting shard, twice, and pretends he didn\'t)', 'chaos', '(it drifts the shard back past him, slower)')]),
        'cx_nia': ('chaos', 'nia', 'Static and Purr', '#b8a8d8', 'The Gem of Chaos and Nia - it\'s warm up there', [f'execute as {O} run {REGEN}', e('absorption', 12), REGEN],
                   [('nia', '(Nia finds the warm side of the spire, and leans on it)'), ('chaos', '(it stops spinning. It doesn\'t want to wake her.)')],
                   [('chaos', '(it hums, very low, a note it has clearly practised)', 'nia', '(purrs the other half)')])})
    P188.ICON.update({k: 'bm:chaos_prism' for k in P188.PAIRS if k.startswith('cx_')} | {'cx_spectrum': 'bm:chaos_prism', 'cx_dread': 'bm:chaos_prism'})
    T3 = {'cx_spectrum': ('Every Colour and None', '#ffb300', ('chaos', 'gem', 'sovereign'), 'Every Colour and None', 'Walk with the Gem of Chaos, the Gem of Creativity and the Bound Sovereign at once'),
          'cx_dread': ('The Dread\'s Own', '#ff2458', ('chaos', 'sovereign', 'stalker'), 'The Dread\'s Own', 'Walk with the Gem of Chaos, the Bound Sovereign and the Stalker at once')}
    P100.TRIOS.update(T3); P188.TRIOS.update(T3)
    P100.BANTER.update({
        'cx_spectrum': [('The Bound Sovereign', 'Light, and its shadow, and I between you. I know this story.', 'The Gem', '(it draws a better ending: ^-^)'),
                        (NAME, '(it scratches out the last page)', 'The Gem', '(it draws the page again. It is very patient: :) )')],
        'cx_dread': [('The Bound Sovereign', 'My court. What is left of it. ...It is better company, smaller.', NAME, '(it chimes once, like a glass being raised)'),
                     ('The Stalker', '(it has not blinked in some time)', 'The Bound Sovereign', 'It is happy. That is how you can tell.')]})
    return T3


T3 = _bonds()


def extend_offers(O, offer):
    import phase141 as P141
    O['wizard'].append(offer(P141.PRICE, ('doll_chaos', 1)))


def _after(ls, needle, new):
    """new lines, right after the last line with needle in it"""
    k = max(i for i, l in enumerate(ls) if needle in l)
    ls[k + 1:k + 1] = new


def _before(ls, needle, new):
    k = next(i for i, l in enumerate(ls) if needle in l)
    ls[k:k] = new


def generate(G):
    F, fn, tellraw, PREFIX = G.FUNCS, G.fn, G.tellraw, G.PREFIX
    assert f'p179/w/add{SLOT}' not in F and f'p277/ap/f{SLOT}' not in F, f'slot {SLOT} on the Rat Pack is the Gem of Chaos: a new follower takes the next one'
    import phase282 as P282
    assert f'execute if score @s bm.fhw matches {FHW} run return run function' not in '\n'.join(F['p282/call']), f'{FHW} on the full-house card is the Gem of Chaos'
    PW = __import__('phase179').PW; LAST = len(PW) - 1                        # (5.6: whoever's the last on the wheel)
    fn('p301/move', ['tag @s add bm.cxm90', 'execute unless score @s bm.pw64 matches 1 run return 0', 'function bm:p179/w/pid', 'function bm:p301/movem with storage bm:tmp pw', f'scoreboard players set @s bm.pw{SLOT} 1', 'scoreboard players reset @s bm.pw64'])
    fn('p301/movem', [f'$data modify storage bm:pw p$(pid).k{SLOT} set from storage bm:pw p$(pid).k64', '$data remove storage bm:pw p$(pid).k64'])
    F['loop/second'].append('execute as @a[tag=!bm.cxm90] run function bm:p301/move')
    objs = [f'bm.pw{SLOT}', 'bm.cx_own', 'bm.cx_raid', 'bm.cx_wucos', 'bm.cx_aura_own', 'bm.cx_aura', 'bm.cx_swap', 'bm.cx_call']
    F['load'][-1:-1] = [f'scoreboard objectives add {o} dummy' for o in objs]
    G.OBJECTIVES += objs
    own = 'execute if score @s bm.cx_own matches 1.. '
    yes = 'playsound minecraft:entity.villager.yes player @s ~ ~ ~ 0.8 1'

    # ---- Vesper: the cracked prism (yours to buy with the Gem of Creativity on your Rat Pack or carried)
    fn('p177/chaos_buy', [
        'execute unless score @s bm.pw32 matches 1 unless items entity @s container.* *[minecraft:custom_data~{bm:"creativity_gem"}] '
        'run return run ' + G.title('@s', 'actionbar', [T('Vesper: ', '#b0102a'), T('"You do not keep the Gem that dropped it. Come back when you do."', '#c8a0a0', italic=True)]),
        f'scoreboard players set #need bm.pay {CATALYST_PRICE}', 'execute unless function bm:p177/pay run return run function bm:p177/poor',
        'loot give @s loot bm:items/chaos_catalyst', 'playsound minecraft:block.amethyst_block.chime player @s ~ ~ ~ 0.9 0.7',
        tellraw('@s', [T('Vesper: ', '#b0102a', bold=True), T('"It was mine for one night. That was enough. Do not open it indoors."', '#d8a8c8', italic=True)])])
    F['p177/act'].append(f'execute if score #act bm.pay matches {B_CATALYST} run return run function bm:p177/chaos_buy')
    b = P28.btn([T('Cracked Prism', COL, bold=True)], B_CATALYST, width=180,
                tooltip=T(f'{CATALYST_PRICE} Dread Tokens · for whoever already keeps the Gem of Creativity. Something is on the other side of the crack.', 'gray'))
    d = F['p177/open_dlg']; k = next(i for i, l in enumerate(d) if 'dialog show' in l); assert d[k].count('],columns:2,exit_action') == 1
    d[k] = d[k].replace('],columns:2,exit_action', f',{P28.inline(b)}],columns:2,exit_action')

    # ---- the Tailor: its looks, and its aura
    act = F['p103/tl/act']
    row, dlg = ['execute unless score @s bm.cx_own matches 1.. run return run function bm:p103/tl/main', 'function bm:p103/wallet', 'scoreboard players set @s bm.menu 7740'], []
    has = lambda bit: ['execute unless score @s bm.cx_wucos matches 0.. run scoreboard players set @s bm.cx_wucos 0', 'scoreboard players operation #q bm.rng = @s bm.cx_wucos',
                       f'scoreboard players set #bit bm.rng {bit}', 'scoreboard players operation #q bm.rng /= #bit bm.rng', 'scoreboard players operation #q bm.rng %= #2 bm.rng']
    unlocked = lambda what, col, how: tellraw('@s', PREFIX + [T('Unlocked ', 'gray'), T(what, col, bold=True), T(f' for {NAME}! {how}', 'gray')])
    for i, (code, bit, nm, price, col) in enumerate(LOOKS):
        row += has(bit) + [f'data modify storage bm:ui tl.r_cx{i} set value {snbt(T(f"{price} coins", "#ffcf40"))}',
                           f'execute if score #q bm.rng matches 1 run data modify storage bm:ui tl.r_cx{i} set value {snbt(T("OWNED", "#7aff7a", bold=True))}']
        dlg.append(P28.btn([T(nm, col, bold=True), T('  '), f'@@RAW:r_cx{i}@@'], code, width=220))
        fn(f'p103/tl/cx{i}', ['execute unless score @s bm.menu matches 7740 run return run function bm:p28/stale'] + has(bit) + [
            'scoreboard players set #tlp bm.rng 198', f'execute if score #q bm.rng matches 1 run return run function bm:p103/tl/note {{t:"{nm} is in {NAME}\'s wardrobe already."}}',
            'function bm:p103/wallet', f'execute if score #tw bm.rng matches ..{price - 1} run return run function bm:p103/tl/poor {{n:{price}}}',
            f'scoreboard players set #need bm.rng {price}', 'function bm:p103/spend', f'scoreboard players add @s bm.cx_wucos {bit}',
            unlocked(nm, TCOL, 'Equip it in its Wardrobe menu.'), yes, 'function bm:p103/tl/p_chaos'])
        act.append(f'execute if score #act bm.pay matches {code} run return run function bm:p103/tl/cx{i}')
    fn('p103/tl/p_chaos', row + ['function bm:p103/tl/p_chaos_dlg with storage bm:ui tl'])
    dl = P28.multi([T(NAME.upper(), TCOL, bold=True), T('  ·  the Tailor', 'gray')],
                   [P28.body([T('You have ', 'gray'), T('$(w)', '#ffcf40', bold=True), T(' coins to spend', 'gray'),
                              T(' (Gutter Bank and pockets; Medallions count 16, Trophies 128).', 'dark_gray')], 360)],
                   dlg + [P28.btn([T('« The Tailor', 'gray')], 7740, width=180)], columns=2)
    fn('p103/tl/p_chaos_dlg', [f'$dialog show @s {P28.inline(dl)}'])
    act.append(f'execute if score #act bm.pay matches {B_PAGE} run return run function bm:p103/tl/p_chaos')
    act.append(f'execute if score #act bm.pay matches {B_AURA} run return run function bm:p138/tl/a99')
    F['p103/tl/reopen'].append('execute if score #tlp bm.rng matches 198 run return run function bm:p103/tl/p_chaos')
    add = lambda st, x: f'data modify storage bm:ui {st}.acts append value {snbt(x)}'
    _before(F['p103/tl/main'], 'function bm:p261/pg/tl', [own + 'run ' + add('tl', P28.btn([T(NAME, TCOL, bold=True)], B_PAGE, width=180))])
    _before(F['p103/tl/auras'], 'function bm:p261/pg/ta', [
        own + f'{w} score @s bm.cx_aura_own matches 1.. run ' + add('tl', P28.btn([T(AURA, TCOL, bold=True), T(f' ({NAME})  ', 'gray'), t], B_AURA, width=200))
        for w, t in (('unless', T(f'{AURA_PRICE} coins', '#ffcf40')), ('if', T('OWNED', '#7aff7a', bold=True)))])
    _before(F['p28/act'], 'matches 7729 run return run function bm:p104/leave_now', [f'execute if score #act bm.pay matches {c} if score @s bm.menu matches 7740 run return run function bm:p103/tl/act' for c in (B_PAGE, B_AURA, *(l[0] for l in LOOKS))]
            + [f'execute if score #act bm.pay matches {B_CONTRACT} if score @s bm.menu matches 8000 run return run function bm:p137/rc/act', f'execute if score #act bm.pay matches {B_SWAP} run return run function bm:p282/act'])
    fn('p138/tl/a99', ['execute unless score @s bm.menu matches 7740 run return run function bm:p28/stale', f'scoreboard players set #tlp bm.rng {len(__import__("phase99").BASE) + 1}',
                       f'execute if score @s bm.cx_aura_own matches 1.. run return run function bm:p103/tl/note {{t:"{NAME} has {AURA} already."}}', 'function bm:p103/wallet',
                       f'execute if score #tw bm.rng matches ..{AURA_PRICE - 1} run return run function bm:p103/tl/poor {{n:{AURA_PRICE}}}', f'scoreboard players set #need bm.rng {AURA_PRICE}',
                       'function bm:p103/spend', 'scoreboard players set @s bm.cx_aura_own 1', 'scoreboard players set @s bm.cx_aura 1',
                       unlocked(AURA, '#ffd060', 'Toggle it in its Settings menu.'), yes, 'function bm:p103/tl/auras'])

    # ---- the Recruiter: its Raid Contract
    carried = 'if items entity @s container.* *[minecraft:custom_data~{bm:"chaos_contract"}]'
    fn('p137/rc/f99', ['scoreboard players set #rcp bm.rng 0', 'execute unless score @s bm.cx_own matches 1.. run return run function bm:p137/rc/note {t:"He only deals in names you know."}',
                       f'execute if score @s bm.cx_raid matches 1.. run return run function bm:p137/rc/note {{t:"{NAME} is signed on already."}}',
                       f'execute {carried} run return run function bm:p137/rc/note {{t:"You have that contract - use it to sign {NAME} on."}}', 'function bm:p103/wallet',
                       f'execute if score #tw bm.rng matches ..{CONTRACT_PRICE - 1} run return run function bm:p137/rc/poor {{n:{CONTRACT_PRICE}}}', f'scoreboard players set #need bm.rng {CONTRACT_PRICE}',
                       'function bm:p103/spend', 'loot give @s loot bm:items/chaos_contract', yes,
                       tellraw('@s', [T('[', 'dark_gray'), T('Heist', '#ffcf40', bold=True), T('] ', 'dark_gray'), T('The Recruiter hands you ', 'gray'),
                                      T(f'Raid Contract: {NAME}', COL, bold=True), T('. Use it once to sign it on.', 'gray')]), 'function bm:p137/rc/reopen'])
    F['p137/rc/act'].append(f'execute if score #act bm.pay matches {B_CONTRACT} run return run function bm:p137/rc/f99')
    st = lambda k, t: f'execute if score #st bm.rng matches {k} run ' + add('rc', P28.btn([T(NAME, COL, bold=True), T('  '), t], B_CONTRACT, width=180))
    _before(F['p137/rc/main'], 'execute store result storage bm:ui rc.n int 1', [
        'scoreboard players set #st bm.rng 0', own + 'run scoreboard players add #n bm.rng 1', own + 'run scoreboard players set #st bm.rng 1',
        f'execute if score #st bm.rng matches 1 {carried} run scoreboard players set #st bm.rng 2', own + 'if score @s bm.cx_raid matches 1.. run scoreboard players set #st bm.rng 3',
        st(1, T(f'{CONTRACT_PRICE} coins', '#ffcf40')), st(2, T('IN YOUR PACK', '#ffe08a', bold=True)), st(3, T('FILED', '#7aff7a', bold=True))])

    # ---- the Rat Pack and the Partner Wheel: put on from the off hand (or by the Pack's auto-pack), called back with the rest. Its row on
    #      the Partners page is the mod's own (ChaosGem.appendPartnerRow)
    HAS = 'if items entity @s weapon.offhand *[minecraft:custom_data~{bm:"chaos_prism"}] '
    word = 'The Fractured Reliquary'
    fn(f'p179/w/add{SLOT}', [f'execute if score @s bm.pw{SLOT} matches 1 run return run ' + G.title('@s', 'actionbar', T(f'{word} is on your Rat Pack already.', 'gray')),
                             'function bm:p179/w/pid', f'function bm:p179/w/addm{SLOT} with storage bm:tmp pw', 'item replace entity @s weapon.offhand with minecraft:air',
                             f'scoreboard players set @s bm.pw{SLOT} 1', 'scoreboard players set @s bm.cx_own 1',
                             'playsound minecraft:block.enchantment_table.use player @s ~ ~ ~ 0.6 1.6', 'particle minecraft:enchant ~ ~1.2 ~ 0.3 0.4 0.3 0.6 20',
                             tellraw('@s', PREFIX + [T(NAME, COL, bold=True), T(' goes on your Rat Pack. ', 'gray'), T(f'(Use the Rat Pack to call {NAME}.)', 'dark_gray')])])
    fn(f'p179/w/addm{SLOT}', [f'$data modify storage bm:pw p$(pid).k{SLOT} set from entity @s equipment.offhand'])
    use = F['p179/w/use']
    egg = f'minecraft:custom_data~{{bm:"{PW[-1][7]}"}}'
    k = next(i for i, l in enumerate(use) if l.startswith('execute unless score @s bm.rq_pwheel') and egg in l); use[k] = use[k].replace(egg, egg + '|minecraft:custom_data~{bm:"chaos_prism"}', 1)
    _after(use, f'function bm:p179/w/add{LAST}', [f'execute if score @s bm.rq_pwheel matches 1.. {HAS}run return run function bm:p179/w/add{SLOT}'])
    _after(F['p179/w/wuse'], f'function bm:p179/w/add{LAST}', [f'execute {HAS}run return run function bm:p179/w/add{SLOT}'])
    _after(F['p179/w/recall'], 'function bm:p179/w/fetch', [f'execute as @e[{OUT}] if score @s bm.pid = #me bm.pid at @s run function bm:p179/w/fetch'])
    _after(F['p259/w/rows'], f'bm.pw{LAST} matches 1', [f'execute if score @s bm.pw{SLOT} matches 1 run scoreboard players set #pwany bm.rng 1'])
    _after(F['p277/ap/k_fol'], f'function bm:p277/ap/f{LAST}', [f'execute unless score @s bm.pw{SLOT} matches 1 if items entity @s container.* *[minecraft:custom_data~{{bm:"chaos_prism"}},!minecraft:custom_data~{{bm_rpno:1b}}] run function bm:p277/ap/f{SLOT}'])
    fn(f'p277/ap/f{SLOT}', ['data modify storage bm:rp a.id set value "chaos_prism"', f'data modify storage bm:rp a.i set value {SLOT}', 'execute unless function bm:p277/ap/find run return 0',
                            'function bm:p277/ap/fol with storage bm:rp a', 'scoreboard players set @s bm.cx_own 1',
                            tellraw('@s', [T('[', 'dark_gray'), T('Rat Pack', '#b48cff', bold=True), T('] ', 'dark_gray'), T(NAME, COL, bold=True),
                                           T(' is on your Rat Pack now (Partners page). ', 'gray'), T('Take it out any time from there.', 'dark_gray')])])

    # ---- the three-follower cap, the raid crew's, and the full-house card (bm.cx_swap / bm.cx_call: the mod sends it home / calls it)
    F['p58/count'][-1:-1] = [f'execute as @e[{OUT},tag=!bm.cx_going] on owner if entity @s[tag=bm.fcme] run scoreboard players add #fc bm.rng 1']
    _before(F['p98/count'], 'scoreboard players set #np bm.rng 0', [f'execute as @e[{OUT}] if score @s bm.pid = #me bm.pid run scoreboard players add #fc bm.rng 1'])
    who = [T('You already have three followers with you. To call ', 'white'), T(NAME, COL, bold=True), T(', send one of them home:', 'white')]
    fn('p282/ask/chaos', ['scoreboard players operation #me bm.pid = @s bm.pid', f'scoreboard players set @s bm.fhw {FHW}', f'scoreboard players set @s bm.menu {P282.MENU}', 'tag @s add bm.fhcard',
                          f'data modify storage bm:ui fh set value {{acts:[],r_who:{snbt(who)}}}', 'function bm:p282/rows', 'function bm:p282/show with storage bm:ui fh', 'return 1'])
    b = P28.btn([T('Send ', 'gray'), T(NAME, COL, bold=True), T(' home', 'gray')], B_SWAP, width=240, tooltip=T(f'{NAME} goes home, and the one you called comes.', 'gray'))
    F['p282/rows'].append(f'execute as @e[{OUT}] if score @s bm.pid = #me bm.pid run data modify storage bm:ui fh.acts append value {snbt(b)}')
    fn('p282/swap/chaos', ['scoreboard players operation #me bm.pid = @s bm.pid', f'execute as @e[{OUT}] if score @s bm.pid = #me bm.pid run tag @s add bm.cx_going',
                           'scoreboard players set @s bm.cx_swap 1', 'function bm:p282/call'])
    F['p282/act'].append(f'execute if score #act bm.pay matches {B_SWAP} run return run function bm:p282/swap/chaos')
    F['p282/call'].append(f'execute if score @s bm.fhw matches {FHW} run return run scoreboard players set @s bm.cx_call 1')
    F['p282/never'].append(f'execute if score @s bm.fhw matches {FHW} run scoreboard players set @s bm.menu 0')

    shadow(G, fn, snbt)
    # ---- its trios' gifts (phase100 finds the three and calls these each second, as you)
    import phase188 as P188
    mine = lambda k: f'@e[type=minecraft:{P188.P100.WHO[k][0]},tag={P188.P100.WHO[k][1]},distance=..24]'
    each = lambda mem, cmd: [f'execute as {mine(m)} if function bm:p100/is_mine run {cmd}' for m in mem]
    fn('p100/cx_spectrum', [P188.REGEN] + [f'effect give @s minecraft:{x} 3 0 true' for x in ('strength', 'speed', 'luck', 'resistance')] + each(T3['cx_spectrum'][2], P188.REGEN) + ['function bm:p100/banter_tick'])
    fn('p100/cx_dread', ['effect give @s minecraft:strength 3 1 true', 'effect give @s minecraft:resistance 3 0 true', 'effect give @s minecraft:night_vision 15 0 true',
                         f'effect give @e[{P188.FOE},distance=..10] minecraft:weakness 3 0'] + each(T3['cx_dread'][2], 'effect give @s minecraft:resistance 3 0 true') + ['function bm:p100/banter_tick'])
    for k, (nm, col, mem, at, desc) in T3.items():
        G.wjson(f'bm/advancement/story/trio_{k}.json', {'parent': 'bm:story/root', 'criteria': {'done': {'trigger': 'minecraft:impossible'}},
                'display': {'icon': {'id': 'minecraft:totem_of_undying', 'components': {'minecraft:item_model': 'bm:chaos_prism'}}, 'title': T(at, 'yellow'), 'description': T(desc, 'gray'),
                            'frame': 'goal', 'show_toast': True, 'announce_to_chat': True, 'hidden': True}})
    # ---- its fight: no Stalker comes while it lasts (#cxfight bm.bm, kept by the mod; the ones out leave)
    F['p181/stk/try'].insert(0, 'execute if score #cxfight bm.bm matches 1 run return 0')
    return len(LOOKS), sum(k.startswith('cx_') for k in P188.PAIRS) + len(T3)


def rp(R):
    def post(R2):
        src = os.path.join(HERE, 'vendor', 'chaos')
        for d, _, fs in os.walk(src):
            for f in fs:
                p = os.path.relpath(os.path.join(d, f), src).split(os.sep)
                shutil.copy(os.path.join(d, f), R2.p('assets', 'bm', *p))
    R.POST.append(post)


def bonds():
    """shadow_bonds.txt -> [(id, who, name, desc)]"""
    out, d = [], None
    for l in open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'mod/src/main/resources/data/bmcompanion/shadow_bonds.txt'), encoding='utf-8').read().split('\n'):
        if l.startswith('@'): d = {'id': l[1:]}; out.append(d)
        elif d is not None and ': ' in l: k, v = l.split(': ', 1); d[k] = v
    return [(d['id'], d['who'].split(), d['name'], d['desc']) for d in out]


def shadow_files():
    """7.4c: your shadow (life/OwnShadow) takes one of your three places, the owner said: counted, on the full-house card, and asked for with it (77's its code there; the mod does the sending home and the calling). And an achievement for each of its duos and trios.
    -> ({function: lines to go on its end, or a whole new one}, {advancement: json})"""
    import phase282 as P282
    H = 'type=minecraft:wolf,tag=bm.zqpet,tag=!bm.ffpet'; N, C = 'The Shadow', '#e04060'; j = lambda o: json.dumps(o, ensure_ascii=False)
    who = [T('You already have three followers with you. To call ', 'white'), T(N, C, bold=True), T(', send one of them home:', 'white')]
    b = P28.btn([T('Send ', 'gray'), T(N, C, bold=True), T(' home', 'gray')], 100794, width=240, tooltip=T('The Shadow lies down again, and the one you called comes.', 'gray'))
    fns = {'p58/count': [f'execute as @e[{H}] on owner if entity @s[tag=bm.fcme] run scoreboard players add #fc bm.rng 1'],
           'p98/count': [f'execute as @e[{H}] if score @s bm.pid = #me bm.pid run scoreboard players add #fc bm.rng 1'],
           'p282/rows': [f'execute as @e[{H},limit=1] if score @s bm.pid = #me bm.pid run data modify storage bm:ui fh.acts append value {j(b)}'],
           'p282/call': ['execute if score @s bm.fhw matches 91 run return run tag @s add bm.zq_call'], 'p282/never': ['execute if score @s bm.fhw matches 91 run scoreboard players set @s bm.menu 0'],
           'p282/ask/shadow': ['scoreboard players operation #me bm.pid = @s bm.pid', 'scoreboard players set @s bm.fhw 91', f'scoreboard players set @s bm.menu {P282.MENU}', 'tag @s add bm.fhcard',
                               f'data modify storage bm:ui fh set value {{acts:[],r_who:{j(who)}}}', 'function bm:p282/rows', 'function bm:p282/show with storage bm:ui fh', 'return 1']}
    adv = {f"story/{'trio' if len(w) > 2 else 'pair'}_sh_{i}": {'parent': 'bm:story/root', 'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'display': {'icon': {'id': 'minecraft:paper', 'components': {'minecraft:item_model': 'bm:shadow_tether' if 'shadow' in w else 'bm:heirs_goblet'}},
           'title': {'text': n, 'color': 'yellow', 'italic': False}, 'description': {'text': d, 'color': 'gray', 'italic': False}, 'frame': 'goal' if len(w) > 2 else 'task', 'show_toast': True, 'announce_to_chat': True, 'hidden': True}} for i, w, n, d in bonds()}
    return fns, adv


def shadow(G, fn, snbt):
    F = G.FUNCS; fns, adv = shadow_files()
    for k, l in fns.items():
        if k not in F: fn(k, l)
        elif k == 'p58/count': F[k][-1:-1] = l
        elif k == 'p98/count': _before(F[k], 'scoreboard players set #np bm.rng 0', l)
        else: F[k] += l
    for k, a in adv.items(): G.wjson(f'bm/advancement/{k}.json', a)
