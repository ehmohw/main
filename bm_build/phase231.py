"""2.98: THE GEM OF CREATIVITY - the follower. (gem_art.py: the emerald cut, its swirl animated; the Buddies it conjures:
gem_buddies_art.py, each a small 3D rig of its own; the machinery is rigpet's.)

The Gem made every Buddy there is. It has no face: it shows how it feels in TEXT, the way the owner imagined it - a little line
of emoticons floating over it: :) c: :o :3 o3o ^-^ ;( >:( -_- <3 and more, each for a mood (fighting, hurt, resting, playing,
happy to see you, you hurt...).

HOW IT COMES: when Mr. Capshun, Kettle and Emma walk with you at once (the trio, THE CREATIVE SPARK), the Gem notices: it comes
down to see what its first Buddy, its narrator and the princess are up to - and stays. (The Gem of Creativity: use it to call it.)
  (3.0a) It comes as a short scene, 9.5 s: high in the sky it shines, then sinks slowly in a sparkling spiral, swirls twice round
  you at shoulder height in rings of rainbow, rises over your head and DROPS - the Gem itself, an item only you can pick up,
  falling into your hands (given directly if it hasn't reached you 30 s later). Your camera is your own the whole time.
  Its halo of glints (the white squares) circles it without stopping (_spin).
CONJURE (every 4 s, a foe within 14): one of its Buddies pops out of a sparkle at the monster - Grace's DIVE-PECK, Robo's ROCKET
  PUNCH, Zapper's ZAP, Dessa's FLASH-BURST, Bubbles' POP-SPLASH, Chase's TACKLE, Limer's BODY SLAM, Chico's SWING-WHACK, Spike's
  BUZZ-SAW DASH, Cheferoni's SLICE THROW - its own wind-up and strike (8, and each its own extra), and it pops away again.
PRISM (a foe within 3, every 1.5 s): a flash of colour off its facets (5).
INSPIRATION (out of a fight beside you, every minute): Haste and Luck for you - and a sparkle of creativity.
MASTERPIECE (charged, every minute and a half; three or more foes within 10): three Buddies at once.
THE CREATIVE FORMS: any Buddy - and five more besides - beside it takes on a creative form: a pair each (see CREATIVE).
(3.0a) ITS OWN FORMS - right-click it holding the ETHEREAL GEM (the stone it was cut from) or the WRAITHFIRE HEART: it KEEPS it (one at
  a time - hand it the other and the first comes back to you), as Cecil, KillerWatt and Apophiss keep theirs, and takes on that form:
  ETHEREAL    a taller, sharper cut, a crown of crystal points, DIAMOND WINGS (ruby, topaz, emerald, sapphire, amethyst), its halo
              over its crown; its PRISM hits harder (7) and flashes every colour.
  WRAITHFIRE  smoky dark glass veined with soul-blue, a crown and wings of wraith fire; its PRISM sets foes alight, and its
              INSPIRATION keeps fire off you.
  The two gems resonate as it takes one (beams of colour, a chord, its facets flash, its wings unfold). The form is yours (bm.cgel on
  you: 10 / 11 - what it holds; bm.cgfo: shown or not) and comes back with it every time. Its menu: ITS FORM: ON / OFF, and TAKE IT
  BACK - as does sneak + right-click empty-handed. Its faces are its emoticons still, every one. (_forms; the art: gem_art FORMS.)
  The held-item dispatch on its click (who) is GIVE below; phase235 adds the Eraser's paper to the same spot (hand_to)."""
import math
from items import item, T, TOTEM, ITEMS
from useitem import hold, HOLD
from nbt import snbt, B, F, Int, D
import gem_art as A
import gem_buddies_art as GB
import rigkit as RK
import rigpet as RP
import phase141 as P141
import phase134 as P134
import phase210 as FXS

CG_C, CG_LINE = '#5ae0a0', '#d8fff0'
W = 'gem'
ORDER = list(GB.RIGS)                    # (grace, robo, zapper, dessa, bubbles, chase, limer, chico, spike, cheferoni)
BNAME = {'grace': 'Grace', 'robo': 'Robo', 'zapper': 'Zapper', 'dessa': 'Dessa', 'bubbles': 'Bubbles', 'chase': 'Chase', 'limer': 'Limer',
         'chico': 'Chico', 'spike': 'Spike', 'cheferoni': 'Cheferoni'}
# each Buddy's strike: its own extra, at the struck foe (and the sound)
EXTRA = {'grace': (['effect give @s minecraft:levitation 1 0'], 'minecraft:entity.parrot.ambient'),
         'robo': ([f'execute facing entity @p feet rotated ~ 0 run tp @s ^ ^0.2 ^-2.5', 'particle minecraft:flame ~ ~1 ~ 0.2 0.2 0.2 0.04 12'], 'minecraft:entity.iron_golem.attack'),
         'zapper': (['effect give @s minecraft:slowness 3 2', 'particle minecraft:electric_spark ~ ~1 ~ 0.4 0.6 0.4 0.3 30'], 'minecraft:entity.lightning_bolt.impact'),
         'dessa': (['effect give @s minecraft:blindness 3 0', 'effect give @s minecraft:glowing 5 0', 'particle minecraft:flash{color:[1.0,0.95,0.6,1.0]} ~ ~1 ~ 0 0 0 0 1'], 'minecraft:block.glass.break'),
         'bubbles': (['effect give @s minecraft:slowness 3 1', 'particle minecraft:splash ~ ~1 ~ 0.6 0.6 0.6 0.3 40', 'particle minecraft:bubble_pop ~ ~1 ~ 0.5 0.5 0.5 0.1 20'], 'minecraft:entity.player.splash'),
         'chase': ([f'execute facing entity @p feet rotated ~ 0 run tp @s ^ ^0.3 ^-2', 'particle minecraft:item_slime ~ ~0.6 ~ 0.4 0.3 0.4 0.1 20'], 'minecraft:entity.slime.jump'),
         'limer': (['effect give @s minecraft:slowness 2 3', 'particle minecraft:block{block_state:"minecraft:moss_block"} ~ ~0.2 ~ 0.8 0.1 0.8 0 30'], 'minecraft:entity.generic.big_fall'),
         'chico': (['effect give @s minecraft:nausea 4 0', 'particle minecraft:crit ~ ~1.2 ~ 0.3 0.3 0.3 0.3 16'], 'minecraft:entity.player.attack.strong'),
         'spike': (['effect give @s minecraft:wither 3 0', 'particle minecraft:crit ~ ~1 ~ 0.5 0.3 0.5 0.4 24', 'particle minecraft:electric_spark ~ ~0.6 ~ 0.4 0.1 0.4 0.2 16'], 'minecraft:block.grindstone.use'),
         'cheferoni': (['effect give @s minecraft:slowness 2 0', 'particle minecraft:item{item:"minecraft:bread"} ~ ~1 ~ 0.3 0.3 0.3 0.1 16'], 'minecraft:entity.player.burp')}
# the puppet's timeline (ticks): appear, its wind-up, the strike, happy, gone
PUP = [(0, 'appear', 4), (5, 'idle_a', 4), (9, 'wind', 3), (13, 'strike', 2), (14, 'HIT', 0), (20, 'happy', 5), (27, 'vanish', 4), (32, 'GONE', 0)]
# the emoticons: (mood, the faces it picks from)
EMO = {'fight': ['>_<', '>.<', ':|'], 'hurt': [';-;', ':(', ':O'], 'rest': ['-_-', 'zzz', 'uwu'], 'conjure': ['XD', ':D', ':P'],
       'love': ['<3', 'c:', '^-^'], 'idle': [':)', 'c:', ':3', 'o3o', '^-^', ':O', ';)', ':D', 'owo', '.-.', ':v', '>.>', ':/', 'lol', 'lol'], 'worry': [';-;', ':c', 'ToT']}


class C(RP.Cfg):
    W, NAME, COL, LINE, pfx, ab, q = W, 'The Gem of Creativity', CG_C, CG_LINE, 'p231', 'cg', 'cq'
    A = A
    MENU = 4400
    PET_HP, PET_CD = 40, 120
    ITEM = 'creativity_gem'
    pron, they = 'it', 'it'
    # (2.96a: its faces are its emoticons, on its table facet - gem_art.EMOTES; the moods everyone shares land on one of them,
    #  and m_<key> is each emoticon by name, for its own mood picks: p231/emo)
    EXPR = ('happy', 'surprised', 'hurt', 'sleepy', 'blink', 'squint', 'serious') + tuple(f'm_{k}' for k, _t in A.EMOTES)
    FACE = dict({'happy': 'caret', 'surprised': 'bigsmall', 'hurt': 'cry', 'sleepy': 'meh', 'blink': None, 'squint': 'angry', 'serious': 'flat'},
                **{f'm_{k}': (None if k == 'smile' else k) for k, _t in A.EMOTES})
    ATTRS = dict(armor=4, attack_damage=4, movement_speed=0.38, follow_range=32, step_height=1.1)
    SCALE = 0.7
    HIT = (0.6, 1.2)
    BRIGHT = 15             # (3.2h: it glows by its own light - as bright in the dark as at noon, like the Arachno-Lantern's pumpkin)
    CYCLE = {0: (240, [(0, 'idle_a'), (40, 'idle_b'), (80, 'idle_a'), (120, 'idle_b'), (160, 'idle_a'), (200, 'idle_b')]),   # (3.0d: a slow, never-resting bob)
             1: (16, [(0, 'walk_0'), (4, 'walk_1'), (8, 'walk_2'), (12, 'walk_3')]),
             2: (12, [(0, 'run_0'), (3, 'run_1'), (6, 'run_2'), (9, 'run_3')]), 3: (None, [(0, 'jump')]),
             4: (480, [(0, 'sit_a'), (120, 'sit_b'), (160, 'sit_c'), (200, 'sit_b'), (240, 'sit_c'), (280, 'sit_a')]),
             6: (None, [(2 * i, n) for i, n in enumerate(A.TWIRL)]),          # (3.4j: the twirl in 60-degree steps - no wings through the gem)
             7: (None, [(0, 'conjure_up'), (3, 'conjure')]),
             8: (None, [(0, 'conjure_up'), (6, 'conjure'), (14, 'idle_a')]),
             12: (None, [(0, 'conjure_up'), (8, 'conjure'), (14, 'conjure_up'), (20, 'conjure')] + [(30 + 2 * i, n) for i, n in enumerate(A.TWIRL)]),
             14: (None, [(2 * i, n) for i, n in enumerate(A.TWIRL)] + [(16, 'idle_b')]),
             10: (16, [(2 * i, f'swim_{i}') for i in range(A.SWIM_FRAMES)])}
    DUR = {'idle_a': 40, 'idle_b': 40, 'walk_0': 4, 'walk_1': 4, 'walk_2': 4, 'walk_3': 4, 'run_0': 3, 'run_1': 3, 'run_2': 3, 'run_3': 3,
           'jump': 4, 'sit_a': 30, 'sit_b': 40, 'sit_c': 40, 'happy': 3, **{f'twirl_{k}': 2 for k in range(1, 6)}, 'conjure_up': 5, 'conjure': 3, 'hurt': 3, 'tired': 20}
    QUIPS = ['(the Gem twinkles: :D)', '(the Gem spins with delight: ^-^)', '(the Gem glows: c:)', '(the Gem sparkles: :3)', '(the Gem hums happily: o3o)', '(the Gem: lol)']
    HELLO = ('(the Gem floats down to you, sparkling: :D)', '(a swirl of colour, and the Gem is there: ^-^)', '(the Gem twinkles goodbye and drifts off: c:)')
    SIT = ('(the Gem lifts and brightens: :)', '(the Gem settles low and dims: -_-)')
    FAINT = '(the Gem\'s light goes dim: ;(  )'
    NOT_YOURS = '(the Gem looks at you with a polite little :|)'
    POWERS = [('Conjure', 'every 4 s, a foe within 14: one of its Buddies pops out of a sparkle at it - its own attack (8, and its own extra)'),
              ('Prism', 'a foe within 3, every 1.5 s: a flash off its facets (5)'),
              ('Inspiration', 'out of a fight beside you, every minute: Haste and Luck for you'),
              ('Masterpiece', 'charged, every 90 s: three or more foes within 10 - three Buddies at once'),
              ('Creative Forms', 'any Buddy beside it (and Emma, Queen Ava, Democratus, KillerWatt, Queen Pearl) takes on a creative form'),
              ('Ethereal & Wraithfire Forms', 'right-click it holding the Ethereal Gem - or a Wraithfire Heart: it keeps it, and takes that form. '
               'Ethereal: diamond wings, and its Prism hits harder (7). Wraithfire: wings of soul fire - its Prism sets foes alight, its '
               'Inspiration keeps fire off you. On or off, or take it back: here in its menu (or sneak + right-click it empty-handed)')]
    INTRO = [T('The Gem of Creativity', CG_C, bold=True), T(' - it made every Buddy there is. ', 'gray'), T('It can\'t talk; it shows you how it feels :)', 'white')]
    # (3.0a: its forms - shown only while it holds the Ethereal Gem or a Wraithfire Heart; _forms words them for the one it holds)
    BUTTONS = ((3, 'Its form: on / off', 'Wear the form - or be its own self.', 'p231/eth/toggle'),
               (6, 'Take it back', 'It gives back what you gave it - and is its own self again.', 'p231/eth/take'),
               # (3.2g: the art skin - the owner's drawing: on by default, off for the plain gem; and over its forms, if you like)
               (7, 'Art skin: on / off', 'Its look from the story art - painted sides, glass wings, a crown of shards and confetti. Off: the plain gem.', 'p231/sk/skin'),
               (10, 'Art skin over forms: on / off', 'Its Ethereal and Wraithfire Forms in the art skin\'s shape too - their own colours and fire (their powers stay the same).', 'p231/sk/forms'),
               # (3.2m, the owner: "need a way to disable forced creative forms when the GoC is out" - phase233's outfits, yours to switch off)
               (11, 'Creative forms: on / off', 'Whether your followers beside it put on their creative outfits. Off: they keep their own look (the pair\'s gifts stay).', 'p231/sk/cf'))
    BURST = ['particle minecraft:end_rod ~ ~1 ~ 0.4 0.4 0.4 0.03 12', 'particle minecraft:dust{color:[0.4,1.0,0.7],scale:1.2} ~ ~1 ~ 0.4 0.4 0.4 0 10']
    FADE_SOUND = 'playsound minecraft:block.note_block.bit neutral @a[distance=..20] ~ ~ ~ 0.9 1.0'
    SUMMON_EXTRA = ['playsound minecraft:block.note_block.bit neutral @a[distance=..24] ~ ~ ~ 0.9 1.0',
                    'playsound minecraft:block.note_block.bit neutral @a[distance=..24] ~ ~ ~ 0.8 1.5',
                    'playsound minecraft:block.note_block.bit neutral @a[distance=..24] ~ ~ ~ 0.8 2.0']
    ENC_POSES = [(0, 'idle_a')] + [(40 + 2 * i, n) for i, n in enumerate(A.TWIRL)] + [(60, 'idle_b')]
    ADV = ('The Creative Spark', 'The Gem of Creativity comes to you')
    ADMIN_HINT = 'Walk with Mr. Capshun, Kettle and Emma at once.'
    MEET_HINT = 'Mr. Capshun, Kettle and Emma, together.'


RP.register(C)
item('creativity_gem', TOTEM, 'The Gem of Creativity', CG_C,
     ['An emerald-cut gem, and all the colours there are swirling inside it.', 'Every Buddy began here.',
      ('Use: call the Gem (again: call it over).', 'blue'), ('Sneak + use: its menu.', 'blue'), ('It conjures its Buddies to fight beside you.', 'blue'),
      ('Hand it the Ethereal Gem or a Wraithfire Heart: a new form.', 'light_purple'),
      ('If it dims: 2 minutes before it can return.', 'gray'), ('(it says: :) )', 'dark_gray')],
     model='bm:creativity_gem', stack=1, cat='magic', glint=True, comps=hold('none'), tier=3)
item('doll_gem', TOTEM, 'Gem of Creativity Doll', CG_C, ['A little plush gem - it still swirls, somehow.', ('Right-click a block: set it down.', 'blue'),
                                                         ('Right-click it: it twirls.', 'blue'), ('Sneak + punch: pick it up.', 'gray')],
     model='bm:doll_gem', stack=16, cat='fun', comps=hold('none'))
HOLD['doll_gem'] = 'bm:p141/doll_gem/use'
P141.DOLLS.append(('doll_gem', 'The Gem of Creativity', CG_C, 'A little plush gem - it still swirls, somehow.', 'minecraft:end_rod',
                   'minecraft:block.amethyst_block.chime', 'minecraft:poof'))
P141.DOLL_FROM['doll_gem'] = ('creativity_gem', {'kh': 1.3, 'kb': 0.9, 'kl': 0.8, 'groups': {'bm:cg_body': 'head'}, 'height': 7.0})   # (a gem: no legs to shorten, so it stood as tall as the set - a little smaller, like a plush)
P134.FIT['creativity_gem'] = (0.0, 1.2, -0.4, 0.4, -0.4, 0.4)
POSES = A.POSES

# (3.0a) its forms' wings are a speck at rest: the figurine (and the doll baked from it) is its own form - the gem, its face, its halo
_figs = P134.figures


def _figures():
    F2 = _figs()
    n, parts = F2['creativity_gem']
    F2['creativity_gem'] = (n, [e for e in parts if not any(f'bm:cg_{w}' == e[0] for w in A.WINGS)])
    return F2


P134.figures = _figures
# (3.0a) the looks on the Ethereal Form: its swirl is the plain gem's (recoloured already); its shards and crystal points are recoloured
# on the swirl's range (phase138 SIDE), so a Ruby look makes ruby wings. The Wraithfire Form keeps its own colours.
import phase138 as P138
P138.RECOL['gem'] = (P138.RECOL['gem'][0], tuple(P138.RECOL['gem'][1]) + tuple(k for k in A.LOOK_SIDE if k not in P138.RECOL['gem'][1]))
P138.SIDE |= set(A.LOOK_SIDE)
# (3.2h) ...and the art skin's painted sides, table and wing panes, the same way (gem_art.ART_LOOK_SIDE)
P138.RECOL['gem'] = (P138.RECOL['gem'][0], tuple(P138.RECOL['gem'][1]) + tuple(k for k in A.ART_LOOK_SIDE if k not in P138.RECOL['gem'][1]))
P138.SIDE |= set(A.ART_LOOK_SIDE)
# (3.0h) ...but its SHINY look reaches the Wraithfire Form too: its smoky glass in Shiny Harlequin's black and pearl (gem_art.SHINY_W) -
# every other look leaves it its own colours (phase138: LOOK_SHINY_ONLY, worn as they are)
P138.RECOL['gem'] = (P138.RECOL['gem'][0], tuple(P138.RECOL['gem'][1]) + tuple(k for k in A.LOOK_SHINY_ONLY if k not in P138.RECOL['gem'][1]))
# (each gem says what it does for the Gem - at import, before any trade or loot table is built from it)
for _iid, _line in (('ethereal_gem', 'The Gem of Creativity: its Ethereal Form.'), ('wraithfire_heart', 'The Gem of Creativity: its Wraithfire Form.')):
    if _iid in ITEMS:
        ITEMS[_iid]['comps']['minecraft:lore'].insert(-1, T(_line, CG_C))

# ---- the trio that brings it: Mr. Capshun, Kettle and Emma - THE CREATIVE SPARK
import phase100 as P100
import phase188 as P188
P188.VNAME['gem'] = 'The Gem'
P100.VOICE['The Gem'] = (CG_C, CG_LINE)
P100.TRIOS['creative_spark'] = ('The Creative Spark', CG_C, ('capshun', 'kettle', 'emma'), 'The Creative Spark', 'Walk with Mr. Capshun, Kettle and Emma at once')
P188.ICON['creative_spark'] = 'bm:creativity_gem'
P100.BANTER['creative_spark'] = [('Mr. Capshun', '[Mr. Capshun narrates: "The narrator, the first Buddy and the princess - the story is about to get creative."]', 'Kettle', '"What does creative mean? Is it a game?"'),
                                 ('Emma', 'Kettle, you were the very first Buddy? Ever?', 'Kettle', '"The FIRST! Before anyone! Before breakfast, even!"')]


def extend_offers(O, offer):
    pass


def _icon():
    from PIL import Image
    T_ = A.textures()
    im = T_['cg_table'].crop((0, 0, 64, 64)) if 'cg_table' in T_ else Image.new('RGBA', (32, 32), (90, 224, 160, 255))
    return im.resize((32, 32), Image.LANCZOS)


def rp(R):
    import sys
    R.TEXTURE_MODS.append(sys.modules[__name__])
    RP.rp(C, R, _icon())
    for n, rig in GB.RIGS.items():                       # (the Buddies: their parts as models)
        for name, (tex, els) in rig.models().items():
            R.HATS[name] = (tex, els)
    R.DISPLAY_3D_EXTRA = getattr(R, 'DISPLAY_3D_EXTRA', ()) + tuple(f'gz_{n}_' for n in GB.RIGS)
    R.POST.append(lambda R2: A.write_mcmeta(R2))

    def faces(R2):                                       # (3.0a: each form's head - every emoticon, as its own form's head picks them)
        mdl = lambda n: {'type': 'minecraft:model', 'model': f'bm:item/{n}'}
        for sfx in A.LOOKS:
            R2.wj(f'assets/bm/items/cg_head{sfx}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'index': 0,
                                                                      'cases': [{'when': e, 'model': mdl(f'cg_head_x{C.FACE[e]}{sfx}' if C.FACE[e] else f'cg_head{sfx}')}
                                                                                for e in C.EXPR], 'fallback': mdl(f'cg_head{sfx}')}})
    R.POST.insert(0, faces)                              # (before phase138 copies the item definitions for the looks)


def textures():
    T_ = dict(A.textures())
    for rig in GB.RIGS.values():
        T_.update(rig.textures())
    return T_


def generate_early(G):
    RP.contract(C, G)


def _xf(rig, pose, part, scale):
    """a Buddy part's transformation for a pose (as the figurines are posed: the solved hierarchy)"""
    U = scale / 16
    xf = RK.solve(rig.PIVOT, rig.PARENT, pose)
    x, y, z = rig.PIVOT[part]
    q, t = xf[part]
    tr = (-x * U + t[0] * U, y * U + t[1] * U, -z * U + t[2] * U)
    return (f'left_rotation:[{q[0]:.4f}f,{q[1]:.4f}f,{q[2]:.4f}f,{q[3]:.4f}f],right_rotation:[0f,0f,0f,1f],'
            f'translation:[{tr[0]:.4f}f,{tr[1]:.4f}f,{tr[2]:.4f}f],scale:[{scale:.4f}f,{scale:.4f}f,{scale:.4f}f]')


def generate(G):
    fn, wjson, tellraw, title = G.fn, G.wjson, G.tellraw, G.title
    pet = 'bm.cgpet'
    objs = ['bm.cgbt', 'bm.cgbk', 'bm.cgbid', 'bm.cgemt']
    G.FUNCS['load'][-1:-1] = [f'scoreboard objectives add {o} dummy' for o in objs]
    G.OBJECTIVES += objs
    foe = 'type=#bm:hostile,tag=!bm.npc,tag=!bm.wil_body'

    # ================================================================== THE BUDDIES: a puppet each - its parts at the foe, posed by the timeline
    # (as a marker, bm.cgbd: bm.cgbk which Buddy, bm.cgbt its clock, bm.cgbid its id - its parts carry the same id; bm.pid the summoner)
    G.FUNCS['load'][-1:-1] = ['scoreboard players set #cgbid bm.rng 0']
    for k, n in enumerate(ORDER, 1):
        rig = GB.RIGS[n]
        S = rig.RIG_SCALE * 1.0
        grow = GB.GROW
        def part_nbt(p, pose, sc):
            return {'Tags': ['bm.cgbd', 'bm.cgbdp', 'bm.cgbdnew', f'bm.cgbd_{p}'], 'item': {'id': 'minecraft:paper', 'count': Int(1),
                    'components': {'minecraft:item_model': f'bm:{rig.model_name(p, pose)}'}}, 'item_display': 'fixed', 'teleport_duration': Int(1),
                    'brightness': {'block': Int(15), 'sky': Int(15)}, 'view_range': F(1.2), 'interpolation_duration': Int(3)}
        appear = rig.POSES['appear']
        sp = [f'summon minecraft:item_display ~ ~ ~ {snbt(part_nbt(p, appear, S))}' for p in rig.PARTS]
        sp += ['scoreboard players operation @e[type=minecraft:item_display,tag=bm.cgbdnew,distance=..1] bm.cgbid = #cgbid bm.rng',
               'execute as @e[type=minecraft:item_display,tag=bm.cgbdnew,distance=..1] run tp @s ~ ~ ~ ~ 0',
               'tag @e[type=minecraft:item_display,tag=bm.cgbdnew,distance=..1] remove bm.cgbdnew']
        fn(f'p231/bd/{n}/spawn', sp)
        for t, pose_name, dur in PUP:
            if pose_name in ('HIT', 'GONE'): continue
            pose = rig.POSES.get(pose_name) or rig.POSES['idle_a']
            g = {'appear': grow['appear'][2], 'vanish': grow['vanish'][2]}.get(pose_name, 1.0)
            L = []
            for p in rig.PARTS:
                if rig.HIDDEN(p, pose):
                    L.append(f'execute as @e[type=minecraft:item_display,tag=bm.cgbd_{p},distance=..4] if score @s bm.cgbid = #bid bm.rng run data merge entity @s '
                             f'{{start_interpolation:0,interpolation_duration:{dur},transformation:{{scale:[0f,0f,0f]}}}}')
                    continue
                L.append(f'execute as @e[type=minecraft:item_display,tag=bm.cgbd_{p},distance=..4] if score @s bm.cgbid = #bid bm.rng run data merge entity @s '
                         f'{{start_interpolation:0,interpolation_duration:{dur},item:{{id:"minecraft:paper",count:1,components:{{"minecraft:item_model":"bm:{rig.model_name(p, pose)}"}}}},'
                         f'transformation:{{{_xf(rig, pose, p, S * max(g, 0.001))}}}}}')
            fn(f'p231/bd/{n}/pose_{pose_name}', L)
        # the strike: 8 and its own extra, as the Gem (its pid: the summoner's)
        ex, snd = EXTRA[n]
        fn(f'p231/bd/{n}/hit', ['scoreboard players operation #me bm.pid = @s bm.pid',
                                f'execute as @e[type=minecraft:wolf,tag={pet}] if score @s bm.pid = #me bm.pid run tag @s add bm.cgme',
                                f'execute as @e[{foe},distance=..3,sort=nearest,limit=1] at @s run function bm:p231/bd/{n}/struck',
                                'tag @e[tag=bm.cgme] remove bm.cgme', f'playsound {snd} neutral @a[distance=..20] ~ ~ ~ 1 1.1',
                                'playsound minecraft:block.note_block.bit neutral @a[distance=..20] ~ ~ ~ 0.7 1.78'])
        fn(f'p231/bd/{n}/struck', ['damage @s 8 minecraft:mob_attack by @e[type=minecraft:wolf,tag=bm.cgme,limit=1]'] + ex)
        tl = []
        for t, pose_name, dur in PUP:
            if pose_name == 'HIT': tl.append(f'execute if score @s bm.cgbt matches {t} run function bm:p231/bd/{n}/hit')
            elif pose_name == 'GONE': tl.append(f'execute if score @s bm.cgbt matches {t}.. run function bm:p231/bd/gone')
            else: tl.append(f'execute if score @s bm.cgbt matches {t} run function bm:p231/bd/{n}/pose_{pose_name}')
        fn(f'p231/bd/{n}/tick', tl)
    # (at a foe, #me the summoner's pid: a random Buddy conjured there - a marker for its clock, its parts round it, facing the Gem)
    fn('p231/bd/conjure', ['execute store result score #bk bm.rng run random value 1..10', 'scoreboard players add #cgbid bm.rng 1',
                           'summon minecraft:marker ~ ~ ~ {Tags:["bm.cgbdm","bm.cgbdnew"]}',
                           'execute as @e[type=minecraft:marker,tag=bm.cgbdnew,distance=..1] run function bm:p231/bd/mark'] +
       [f'execute if score #bk bm.rng matches {k} run function bm:p231/bd/{n}/spawn' for k, n in enumerate(ORDER, 1)] +
       [FXS.fx('cg_conjure', 1.6, 0.8) if 'cg_conjure' in FXS.names() else 'particle minecraft:end_rod ~ ~0.8 ~ 0.4 0.4 0.4 0.05 16',
        'playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..24] ~ ~ ~ 1 1.6',
        'playsound minecraft:block.note_block.bit neutral @a[distance=..24] ~ ~ ~ 0.85 1.26',
        'playsound minecraft:block.note_block.bit neutral @a[distance=..24] ~ ~ ~ 0.75 1.68'])
    fn('p231/bd/mark', ['tag @s remove bm.cgbdnew', 'scoreboard players operation @s bm.cgbk = #bk bm.rng', 'scoreboard players operation @s bm.cgbid = #cgbid bm.rng',
                        'scoreboard players operation @s bm.pid = #me bm.pid', 'scoreboard players set @s bm.cgbt 0'])
    G.FUNCS['tick'].append('execute as @e[type=minecraft:marker,tag=bm.cgbdm] at @s run function bm:p231/bd/tick')
    fn('p231/bd/tick', ['scoreboard players add @s bm.cgbt 1', 'scoreboard players operation #bid bm.rng = @s bm.cgbid'] +
       [f'execute if score @s bm.cgbk matches {k} run function bm:p231/bd/{n}/tick' for k, n in enumerate(ORDER, 1)])
    fn('p231/bd/gone', ['scoreboard players operation #bid bm.rng = @s bm.cgbid',
                        'execute as @e[type=minecraft:item_display,tag=bm.cgbdp] if score @s bm.cgbid = #bid bm.rng run kill @s',
                        'particle minecraft:end_rod ~ ~0.6 ~ 0.3 0.3 0.3 0.02 8',
                        'playsound minecraft:block.note_block.bit neutral @a[distance=..20] ~ ~ ~ 0.5 0.89', 'kill @s'])
    G.FUNCS['loop/second'].append('execute as @e[type=minecraft:marker,tag=bm.cgbdm,scores={bm.cgbt=80..}] at @s run function bm:p231/bd/gone')
    G.FUNCS['admin/uninstall'].insert(0, 'kill @e[tag=bm.cgbd]')
    G.FUNCS['admin/uninstall'].insert(0, 'kill @e[type=minecraft:marker,tag=bm.cgbdm]')

    def abilities(G, X):
        S, go, hit, end, face, pfx = X.S, X.go, X.hit, X.end, X.face, X.pfx
        idle = X.idle_fight
        lines = [f'execute if score @s {S("k")} matches 1.. run scoreboard players remove @s {S("k")} 1',
                 f'execute store result score #nf bm.rng if entity @e[{foe},distance=..10]',
                 f'execute {idle} unless score @s {S("gc")} matches 1.. if score #nf bm.rng matches 3.. run function bm:{pfx}/master_go',
                 f'execute {idle} unless score @s {S("mc")} matches 1.. if entity @e[{foe},distance=..3] run function bm:{pfx}/prism_go',
                 f'execute {idle} unless score @s {S("rc")} matches 1.. if entity @e[{foe},distance=..14] run function bm:{pfx}/conj_go',
                 f'execute {idle} unless score @s {S("k")} matches 1.. unless entity @e[{foe},distance=..12] if function bm:{pfx}/near_owner run function bm:{pfx}/insp_go']
        fn(f'{pfx}/near_owner', ['execute on owner if entity @s[distance=..8] run return 1', 'return 0'])
        fn(f'{pfx}/prism_go', go(7, 6, 'mc', 30, []))
        fn(f'{pfx}/conj_go', go(8, 16, 'rc', 80, ['scoreboard players set @s bm.cgemt 30']))
        fn(f'{pfx}/master_go', go(12, 32, 'gc', 1800, ['scoreboard players set @s bm.cgemt 40',
                                                        'execute on owner if entity @s[distance=..24] run ' + X.csay('(\\o/ - a masterpiece!)')]))
        fn(f'{pfx}/insp_go', go(14, 20, 'k', 1200, []))
        fn(f'{pfx}/act_tick', [f'scoreboard players remove @s {S("x")} 1',
                               f'execute if score @s {S("a")} matches 7 if score @s {S("x")} matches 3 run function bm:{pfx}/prism',
                               f'execute if score @s {S("a")} matches 8 if score @s {S("x")} matches 10 run function bm:{pfx}/conj',
                               f'execute if score @s {S("a")} matches 12 if score @s {S("x")} matches 24 run function bm:{pfx}/conj',
                               f'execute if score @s {S("a")} matches 12 if score @s {S("x")} matches 18 run function bm:{pfx}/conj',
                               f'execute if score @s {S("a")} matches 12 if score @s {S("x")} matches 12 run function bm:{pfx}/conj',
                               f'execute if score @s {S("a")} matches 14 if score @s {S("x")} matches 10 run function bm:{pfx}/insp'])
        fn(f'{pfx}/prism', hit(5) + [f'execute as @e[{foe},distance=..3.5,sort=nearest,limit=1] at @s run function bm:{pfx}/prismed'] + end)
        fn(f'{pfx}/prismed', [f'function bm:{pfx}/hurt', 'particle minecraft:dust{color:[1.0,0.3,0.6],scale:1.0} ~ ~1 ~ 0.3 0.4 0.3 0 6',
                              'particle minecraft:dust{color:[0.3,0.7,1.0],scale:1.0} ~ ~1 ~ 0.3 0.4 0.3 0 6', 'particle minecraft:dust{color:[0.4,1.0,0.5],scale:1.0} ~ ~1 ~ 0.3 0.4 0.3 0 6',
                              'playsound minecraft:block.amethyst_block.hit neutral @a[distance=..16] ~ ~ ~ 1 1.4',
                              'playsound minecraft:block.note_block.bit neutral @a[distance=..16] ~ ~ ~ 0.8 1.5'])
        # (a Buddy at the monster - a random one near it, facing the Gem)
        fn(f'{pfx}/conj', [f'execute as @e[{foe},distance=..14,sort=random,limit=1] at @s facing entity @e[type=minecraft:wolf,tag={pet},distance=..16,sort=nearest,limit=1] feet '
                           f'rotated ~ 0 positioned ^ ^ ^1.1 run function bm:p231/bd/conjure_as',
                           f'function bm:{pfx}/blow'])
        fn('p231/bd/conjure_as', ['execute as @e[type=minecraft:wolf,tag=bm.cgpet,distance=..16,sort=nearest,limit=1] run scoreboard players operation #me bm.pid = @s bm.pid',
                                  'function bm:p231/bd/conjure'])
        fn(f'{pfx}/insp', ['execute on owner if entity @s[distance=..8] run function bm:p231/insp_you',
                           FXS.fx('cg_sparkle', 1.4, 1.0) if 'cg_sparkle' in FXS.names() else 'particle minecraft:end_rod ~ ~1 ~ 0.4 0.4 0.4 0.03 12'])
        fn('p231/insp_you', ['effect give @s minecraft:haste 60 0 true', 'effect give @s minecraft:luck 60 0 true',
                             'particle minecraft:end_rod ~ ~1.2 ~ 0.3 0.4 0.3 0.02 10', 'playsound minecraft:block.note_block.bit player @s ~ ~ ~ 0.85 1.5',
                             'playsound minecraft:block.note_block.bit player @s ~ ~ ~ 0.85 2.0'])
        return lines

    def encounter(G, X):
        # (it comes when the Creative Spark forms: Capshun, Kettle and Emma together - p100/creative_spark gives it once)
        fn('p231/enc/talk', [X.csay('(:o)')])

    RP.build(C, G, abilities, encounter)
    del G.FUNCS['p231/enc/joined']
    X = RP.X

    # ================================================================== THE CREATIVE SPARK: its buffs - and, once, the Gem comes
    REGEN = 'execute unless predicate bm:p100/regen run effect give @s minecraft:regeneration 5 0 true'
    mine = lambda k: f'@e[type=minecraft:{P100.WHO[k][0]},tag={P100.WHO[k][1]},distance=..24]'
    fn('p100/creative_spark', ['effect give @s minecraft:haste 3 0 true', 'effect give @s minecraft:luck 3 0 true', 'effect give @s minecraft:speed 3 0 true'] +
       [f'execute as {mine(m)} if function bm:p100/is_mine run {REGEN}' for m in ('capshun', 'kettle', 'emma')] +
       ['execute unless entity @s[tag=bm.cgmet] at @s run function bm:p231/arrives', 'function bm:p100/banter_tick'])
    _cinematic(G, X)
    wjson('bm/advancement/story/trio_creative_spark.json', {'parent': 'bm:story/root', 'criteria': {'done': {'trigger': 'minecraft:impossible'}},
                                                         'display': {'icon': {'id': 'minecraft:totem_of_undying', 'components': {'minecraft:item_model': 'bm:creativity_gem'}},
                                                                     'title': T('The Creative Spark', 'yellow'), 'description': T('Walk with Mr. Capshun, Kettle and Emma at once', 'gray'),
                                                                     'frame': 'goal', 'show_toast': True, 'announce_to_chat': True, 'hidden': True}})

    # ================================================================== ITS FEELINGS: an emoticon on its face, by mood (each second)
    # (2.96a: on the gem itself - its head's faces, gem_art.EMOTES - where a line of text floated over it before)
    import phase95 as FX
    KEY = {t: k for k, t in A.EMOTES}
    assert all(t in KEY for faces in EMO.values() for t in faces), [t for faces in EMO.values() for t in faces if t not in KEY]
    G.FUNCS['loop/second'].append(f'execute as @e[type=minecraft:wolf,tag={pet}] at @s run function bm:p231/emo/sec')
    # (3.2h) ITS OWN GLOW: it shines by itself (Cfg BRIGHT) and, every second, two faint motes of light drift off it - each second the next
    #  colour of the rainbow (#cgh, round six). Soft: tiny dust, two at a time - not the glowing outline, which shows through walls.
    RAINBOW = ((1.0, 0.35, 0.45), (1.0, 0.75, 0.3), (0.95, 1.0, 0.4), (0.35, 1.0, 0.6), (0.4, 0.75, 1.0), (0.75, 0.45, 1.0))
    G.FUNCS['loop/second'] += ['scoreboard players add #cgh bm.rng 1', f'execute if score #cgh bm.rng matches {len(RAINBOW)}.. run scoreboard players set #cgh bm.rng 0',
                               f'execute as @e[type=minecraft:wolf,tag={pet}] at @s run function bm:p231/glow']
    fn('p231/glow', [f'execute if score #cgh bm.rng matches {i} run particle minecraft:dust{{color:[{r},{g},{b}],scale:0.55}} ~ ~0.75 ~ 0.28 0.3 0.28 0 2'
                     for i, (r, g, b) in enumerate(RAINBOW)])
    pick = lambda mood: ([f'execute store result score #e bm.rng run random value 1..{len(EMO[mood])}'] +
                         [f'execute if score #e bm.rng matches {i + 1} run return run function bm:p231/emo/x/{KEY[e]}' for i, e in enumerate(EMO[mood])])
    for mood in EMO:
        fn(f'p231/emo/{mood}', pick(mood))
    for k, _t in A.EMOTES:
        fn(f'p231/emo/x/{k}', FX.face_cmd(W, f'm_{k}', 30))
    fn('p231/emo/sec', ['execute if score @s bm.cgemt matches 1.. run scoreboard players remove @s bm.cgemt 1',
                        'scoreboard players operation #me bm.pid = @s bm.pid', 'scoreboard players set #lowhp bm.rng 0',
                        'execute on owner store result score #ph bm.rng run data get entity @s Health', 'execute if score #ph bm.rng matches ..6 run scoreboard players set #lowhp bm.rng 1',
                        'execute store result score #mh bm.rng run data get entity @s Health', 'execute store result score #mm bm.rng run attribute @s minecraft:max_health get',
                        'scoreboard players operation #mm bm.rng /= #3 bm.rng',
                        'execute if score @s bm.cgemt matches 1.. run return run function bm:p231/emo/conjure',
                        'execute if score #lowhp bm.rng matches 1 run return run function bm:p231/emo/worry',
                        'execute if score #mh bm.rng < #mm bm.rng run return run function bm:p231/emo/hurt',
                        'execute if data entity @s {Sitting:1b} run return run function bm:p231/emo/rest',
                        f'execute if entity @e[{foe},distance=..10] run return run function bm:p231/emo/fight',
                        'execute store result score #r bm.rng run random value 1..4', 'execute unless score #r bm.rng matches 1 run return 0',
                        'execute on owner if entity @s[distance=..3] run return run function bm:p231/emo/love',
                        'function bm:p231/emo/idle'])
    G.FUNCS['load'][-1:-1] = ['scoreboard players set #3 bm.rng 3']
    # (the line of text it wore before 2.96a: put out wherever one is left)
    G.FUNCS['loop/second'].append('kill @e[type=minecraft:text_display,tag=bm.cgemo]')
    G.FUNCS['admin/uninstall'].insert(0, 'kill @e[type=minecraft:text_display,tag=bm.cgemo]')

    # ================================================================== (3.0a) THE HALO: always circling (gem_art.HALO_TURN)
    _spin(G)
    # ================================================================== (3.0a) ITS FORMS: the Ethereal Gem, the Wraithfire Heart
    _forms(G, X)


SPIN_N = 24                                     # (the halo's spin: SPIN_N steps a turn, each its own interpolated ticks)
SPIN_K = A.HALO_TURN // SPIN_N                  # (5 ticks a step: 15 deg)


def _yq(deg):
    h = math.radians(deg) / 2
    return [F(0), F(round(math.sin(h), 5)), F(0), F(round(math.cos(h), 5))]


def _spin(G):
    """(3.0a) the white squares, the halo's glints, circle the gem without stopping. Every SPIN_K ticks, each halo display's
    right_rotation steps a little further round the vertical, interpolated over those same ticks. The poses only ever set
    its left_rotation, translation and scale, so the turn rides on top of every pose. This runs after the followers' own tick,
    so a step taken in the same tick as a pose keeps its own pace. The halos: the Gem's rig (bm.cgp_halo) and the cinematic's
    (bm.cgcz_halo)."""
    fn = G.fn
    G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.cgsp dummy', f'scoreboard players set #k bm.cgsp {SPIN_K}']
    G.OBJECTIVES.append('bm.cgsp')
    G.FUNCS['tick'] += ['scoreboard players add #t bm.cgsp 1', f'execute if score #t bm.cgsp matches {SPIN_N * SPIN_K}.. run scoreboard players set #t bm.cgsp 0',
                        'scoreboard players operation #m bm.cgsp = #t bm.cgsp', 'scoreboard players operation #m bm.cgsp %= #k bm.cgsp',
                        'execute if score #m bm.cgsp matches 0 run function bm:p231/spin']
    fn('p231/spin', ['scoreboard players operation #s bm.cgsp = #t bm.cgsp', 'scoreboard players operation #s bm.cgsp /= #k bm.cgsp'] +
       [f'execute if score #s bm.cgsp matches {k} run return run function bm:p231/spin/{k}' for k in range(SPIN_N)])
    for k in range(SPIN_N):
        m = f'data merge entity @s {{start_interpolation:0,interpolation_duration:{SPIN_K},transformation:{{right_rotation:{snbt(_yq(360.0 * k / SPIN_N))}}}}}'
        fn(f'p231/spin/{k}', [f'execute as @e[type=minecraft:item_display,tag=bm.cgp_halo,tag=!bm.cgfade] run {m}',
                              f'execute as @e[type=minecraft:item_display,tag=bm.cgcz_halo] run {m}'])


# ---------------------------------------------------------------------------------------------------- (3.0a) THE GEM COMES DOWN
# A short scene (CIN_END ticks, 9.5 s), played round the player where they stand. The camera is never taken, and they can walk:
# the scene follows them. DOWN (0-120): high in the sky (26 up, 4 out) the Gem shines, then sinks slowly in a wide, tightening
# spiral, trailing sparkles, with a chime at every step down, each higher. SWIRL (121-170): twice round you at shoulder height,
# 2 out, rings of rainbow rising round you. RISE (171-190): in over your head and up. Then it DROPS: the summoning item,
# as an item entity just over your head, falls into your hands. Only you can pick it up (its Owner), it can't burn, and if it
# hasn't reached you within CIN_LATE ticks of the start (30 s after it drops), it is given to you directly. Nothing is given
# before then: the drop is the reward.
# (a marker, bm.cgcin, carries the clock (bm.cgct), the turn (bm.cgca, tenths of a degree) and the player's pid; the gem is three
#  displays (bm.cgcz: the body, the face (:D), the halo), set every tick by a macro: rotated by the turn, up by the height,
#  out by the radius. The player waits under bm.cgwait (bm.cgwt counts their ticks) until the Gem is in their inventory.)
CIN_DOWN, CIN_SWIRL, CIN_END = 120, 170, 190
SWIRL_STEP = 720 * 10 // (CIN_SWIRL - CIN_DOWN)                # (tenths of a degree a tick: twice round in the swirl)
CIN_LATE = CIN_END + 600
RAINBOW = ['1.0,0.3,0.35', '1.0,0.65,0.2', '1.0,0.95,0.3', '0.4,1.0,0.5', '0.35,0.75,1.0', '0.75,0.45,1.0']


def _cinematic(G, X):
    fn, tellraw, title = G.fn, G.tellraw, G.title
    objs = ['bm.cgct', 'bm.cgca', 'bm.cgwt']
    G.FUNCS['load'][-1:-1] = [f'scoreboard objectives add {o} dummy' for o in objs] + \
        [f'scoreboard players set #{n} bm.cgct {n}' for n in (6, 20)]
    G.OBJECTIVES += objs
    ME = '@a[tag=bm.cgcme,limit=1]'
    DISP = '@e[type=minecraft:item_display,tag=bm.cgcsel]'
    has_gem = [f'execute if items entity @s {sl} *[minecraft:custom_data~{{bm:"creativity_gem"}}] run return 1' for sl in ('container.*', 'weapon.offhand', 'player.cursor')]

    def disp(p, model, extra=None):
        n = {'Tags': ['bm.cgcz', 'bm.cgcznew', f'bm.cgcz_{p}'], 'item': {'id': 'minecraft:paper', 'count': Int(1), 'components': dict({'minecraft:item_model': model}, **(extra or {}))},
             'item_display': 'fixed', 'teleport_duration': Int(2), 'interpolation_duration': Int(0), 'brightness': {'block': Int(15), 'sky': Int(15)}, 'view_range': F(4.0),
             'transformation': {'left_rotation': [F(0), F(0), F(0), F(1)], 'right_rotation': [F(0), F(0), F(0), F(1)], 'translation': [F(0)] * 3, 'scale': [F(0)] * 3}}
        return f'summon minecraft:item_display ~ ~ ~ {snbt(n)}'
    scale = lambda s, d: f'execute as {DISP} run data merge entity @s {{start_interpolation:0,interpolation_duration:{d},transformation:{{scale:[{s}f,{s}f,{s}f]}}}}'

    # ---- it begins (as the player, once: p100/creative_spark, the first time the trio forms)
    fn('p231/arrives', ['tag @s add bm.cgmet', 'tag @s add bm.cgwait', 'scoreboard players set @s bm.cgwt 0',
                        'execute unless score @s bm.pid matches 1.. run function bm:p21/pid', 'scoreboard players operation #me bm.pid = @s bm.pid',
                        'function bm:p231/cin/end_mine',
                        'summon minecraft:marker ~ ~ ~ {Tags:["bm.cgcin","bm.cgcznew"]}',
                        'execute positioned ~ ~26 ~ run function bm:p231/cin/spawn',
                        'execute as @e[tag=bm.cgcznew] run scoreboard players operation @s bm.pid = #me bm.pid',
                        'scoreboard players set @e[type=minecraft:marker,tag=bm.cgcznew] bm.cgct 0',
                        'execute store result score @e[type=minecraft:marker,tag=bm.cgcznew] bm.cgca run data get entity @s Rotation[0] 10',
                        'tag @e[tag=bm.cgcznew] remove bm.cgcznew',
                        'playsound minecraft:block.beacon.activate player @s ~ ~ ~ 1 1.6', 'playsound minecraft:block.amethyst_block.resonate player @s ~ ~ ~ 1 0.6',
                        tellraw('@s', [T('High above you, something shines - and a swirl of every colour comes down out of the sky: ', CG_LINE, italic=True),
                                       T('the Gem of Creativity', CG_C, bold=True), T(', come to see its first Buddy, its narrator and the princess.', CG_LINE, italic=True)]),
                        title('@s', 'actionbar', T('(look up!)', CG_LINE))])
    fn('p231/cin/spawn', [disp('body', 'bm:cg_body'), disp('head', 'bm:cg_head', {'minecraft:custom_model_data': {'strings': ['m_grin']}}), disp('halo', 'bm:cg_halo')])
    # (as anyone, #me the pid: any scene of theirs still playing, ended; any drop of theirs, gone)
    fn('p231/cin/end_mine', ['execute as @e[type=minecraft:marker,tag=bm.cgcin] if score @s bm.pid = #me bm.pid run kill @s',
                             'execute as @e[type=minecraft:item_display,tag=bm.cgcz] if score @s bm.pid = #me bm.pid run kill @s',
                             'execute as @e[type=minecraft:item,tag=bm.cgdrop] if score @s bm.pid = #me bm.pid run kill @s'])

    # ---- the scene, each tick (as its marker): follows the player; the path; the cues
    G.FUNCS['tick'] += ['execute as @e[type=minecraft:marker,tag=bm.cgcin] at @s run function bm:p231/cin/tick',
                        'execute as @a[tag=bm.cgwait] at @s run function bm:p231/cin/wait']
    fn('p231/cin/tick', ['scoreboard players add @s bm.cgct 1', 'scoreboard players operation #me bm.pid = @s bm.pid',
                         'execute as @e[type=minecraft:item_display,tag=bm.cgcz] if score @s bm.pid = #me bm.pid run tag @s add bm.cgcsel',
                         'execute as @a[tag=bm.cgwait] if score @s bm.pid = #me bm.pid run tag @s add bm.cgcme',
                         f'execute unless entity {ME} run return run function bm:p231/cin/gone',
                         f'tp @s {ME}',
                         'function bm:p231/cin/path',
                         'execute at @s run function bm:p231/cin/put with storage bm:tmp cgc',
                         'execute at @s run function bm:p231/cin/cue',
                         f'execute if score @s bm.cgct matches {CIN_END}.. at @s run function bm:p231/cin/drop',
                         f'tag {DISP} remove bm.cgcsel', 'tag @a[tag=bm.cgcme] remove bm.cgcme'])
    fn('p231/cin/gone', [f'kill {DISP}', 'kill @s'])
    # the path: #h the height, #r the radius (thousandths of a block), the turn's step (tenths of a degree a tick)
    fn('p231/cin/path', ['scoreboard players operation #ct bm.cgct = @s bm.cgct',
                         f'execute if score #ct bm.cgct matches ..{CIN_DOWN} run function bm:p231/cin/p_down',
                         f'execute if score #ct bm.cgct matches {CIN_DOWN + 1}..{CIN_SWIRL} run function bm:p231/cin/p_swirl',
                         f'execute if score #ct bm.cgct matches {CIN_SWIRL + 1}.. run function bm:p231/cin/p_rise',
                         'scoreboard players operation @s bm.cgca += #cst bm.cgct',
                         'execute store result storage bm:tmp cgc.h double 0.001 run scoreboard players get #ch bm.cgct',
                         'execute store result storage bm:tmp cgc.r double 0.001 run scoreboard players get #cr bm.cgct',
                         'execute store result storage bm:tmp cgc.a float 0.1 run scoreboard players get @s bm.cgca'])
    # DOWN: d = CIN_DOWN - t; the height 1.6 + 24.4 (d/D + (d/D)^2) / 2 (gentle from the start, slowing as it nears), 4 out -> 2,
    # the turn 4 -> 14.4 deg a tick
    D = CIN_DOWN
    op = lambda a, o, b: f'scoreboard players operation #{a} bm.cgct {o} #{b} bm.cgct'
    k = lambda v: f'scoreboard players set #ck bm.cgct {v}'
    fn('p231/cin/p_down', [f'scoreboard players set #cd bm.cgct {D}', op('cd', '-=', 'ct'),
                           op('ch', '=', 'cd'), k(12200), op('ch', '*=', 'ck'), k(D), op('ch', '/=', 'ck'),
                           op('cq', '=', 'cd'), op('cq', '*=', 'cd'), k(12200), op('cq', '*=', 'ck'), k(D * D), op('cq', '/=', 'ck'),
                           op('ch', '+=', 'cq'), 'scoreboard players add #ch bm.cgct 1600',
                           op('cr', '=', 'cd'), k(2000), op('cr', '*=', 'ck'), k(D), op('cr', '/=', 'ck'), 'scoreboard players add #cr bm.cgct 2000',
                           op('cst', '=', 'ct'), k(SWIRL_STEP - 40), op('cst', '*=', 'ck'), k(D), op('cst', '/=', 'ck'), 'scoreboard players add #cst bm.cgct 40'])
    # SWIRL: twice round you, shoulder high, 2 out
    fn('p231/cin/p_swirl', ['scoreboard players set #ch bm.cgct 1600', 'scoreboard players set #cr bm.cgct 2000', f'scoreboard players set #cst bm.cgct {SWIRL_STEP}'])
    # RISE: u = t - CIN_SWIRL (1..20): in over your head (2 -> 0 out) and up (1.6 -> 3.0), slowing its turn
    R_ = CIN_END - CIN_SWIRL
    fn('p231/cin/p_rise', [op('cu', '=', 'ct'), f'scoreboard players remove #cu bm.cgct {CIN_SWIRL}',
                           f'execute if score #cu bm.cgct matches {R_}.. run scoreboard players set #cu bm.cgct {R_}',
                           op('cr', '=', 'cu'), k(2000 // R_), op('cr', '*=', 'ck'), k(2000), op('ck', '-=', 'cr'), op('cr', '=', 'ck'),
                           op('ch', '=', 'cu'), k(1400 // R_), op('ch', '*=', 'ck'), 'scoreboard players add #ch bm.cgct 1600',
                           op('cst', '=', 'cu'), k(4), op('cst', '*=', 'ck'), k(SWIRL_STEP), op('ck', '-=', 'cst'), op('cst', '=', 'ck')])
    # (as the marker, at the player) the gem where the path puts it, facing you; its trail there
    fn('p231/cin/put', ['$execute rotated $(a) 0 positioned ^ ^$(h) ^$(r) run function bm:p231/cin/at_gem'])
    trail = [f'execute if score #cf bm.cgct matches {i} run particle minecraft:dust{{color:[{c}],scale:1.4}} ~ ~ ~ 0.12 0.12 0.12 0 2' for i, c in enumerate(RAINBOW)]
    fn('p231/cin/at_gem', [f'execute facing entity {ME} eyes run tp {DISP} ~ ~ ~ ~ ~',
                           'scoreboard players operation #cf bm.cgct = @s bm.cgct', 'scoreboard players operation #cf bm.cgct %= #6 bm.cgct'] + trail +
       ['particle minecraft:end_rod ~ ~ ~ 0.1 0.1 0.1 0.01 1',
        'scoreboard players operation #cf bm.cgct = @s bm.cgct', 'scoreboard players operation #cf bm.cgct %= #20 bm.cgct',
        f'execute if score #cf bm.cgct matches 0 if score @s bm.cgct matches ..{CIN_SWIRL} run ' + (FXS.fx('cg_sparkle', 1.6, 0.0) if 'cg_sparkle' in FXS.names() else 'particle minecraft:wax_off ~ ~ ~ 0.3 0.3 0.3 1 8')])
    # the cues: the gem growing in, chimes climbing as it comes down, rings round you as it swirls, the rise
    cue = [f'execute if score @s bm.cgct matches 1 run {scale(1.4, 30)}',
           f'execute if score @s bm.cgct matches {CIN_DOWN} run {scale(0.9, 20)}',
           f'execute if score @s bm.cgct matches {CIN_SWIRL + 5} run {scale(0.5, 15)}']
    for i, t in enumerate(range(20, CIN_DOWN + 1, 20)):
        cue.append(f'execute if score @s bm.cgct matches {t} run playsound minecraft:block.amethyst_block.chime player {ME} ~ ~ ~ 1 {0.8 + 0.2 * i:.1f}')
    for i, t in enumerate(range(CIN_DOWN + 1, CIN_SWIRL + 1, 10)):
        cue += [f'execute if score @s bm.cgct matches {t} run function bm:p231/cin/ring_{i}',
                f'execute if score @s bm.cgct matches {t} run playsound minecraft:block.note_block.bit player {ME} ~ ~ ~ 0.8 {1.0 + 0.15 * i:.2f}']
        y = 0.2 + 0.35 * i
        fn(f'p231/cin/ring_{i}', [f'execute rotated {a} 0 positioned ^ ^{y:.2f} ^1.6 run particle minecraft:dust{{color:[{RAINBOW[(k + i) % 6]}],scale:1.2}} ~ ~ ~ 0.05 0.05 0.05 0 2'
                                  for k, a in enumerate(range(0, 360, 30))] + ['particle minecraft:end_rod ~ ~1 ~ 0.6 0.6 0.6 0.02 6'])
    cue += [f'execute if score @s bm.cgct matches {CIN_DOWN + 1} run ' + tellraw(ME, [T('It swirls round you, sparkling, every color there is. ', CG_LINE, italic=True), T(':D', '#ffffff', bold=True)]),
            f'execute if score @s bm.cgct matches {CIN_DOWN + 1} run ' + (FXS.fx('cg_doodles', 1.6, 1.0) if 'cg_doodles' in FXS.names() else 'particle minecraft:end_rod ~ ~1 ~ 0.6 0.6 0.6 0.02 12'),
            f'execute if score @s bm.cgct matches {CIN_DOWN + 20} run ' + tellraw(ME, [T('Mr. Capshun: ', '#f0f0f0', bold=True), T('"[Mr. Capshun narrates: \'And the Gem chose them. Obviously. Look at them.\']"', '#d8e4ff')]),
            f'execute if score @s bm.cgct matches {CIN_DOWN + 45} run ' + tellraw(ME, [T('Kettle: ', '#8ad8ff', bold=True), T('"It\'s the GEM! It made me! Hi, Gem! HI!"', '#e0f4ff')]),
            f'execute if score @s bm.cgct matches {CIN_SWIRL + 1} run playsound minecraft:block.beacon.power_select player {ME} ~ ~ ~ 1 1.6',
            f'execute if score @s bm.cgct matches {CIN_SWIRL + 1}.. run particle minecraft:end_rod ~ ~2.2 ~ 0.3 0.4 0.3 0.02 2']
    fn('p231/cin/cue', cue)
    # the DROP (as the marker, at the player): the summoning item just over their head (or at their chest, under a low roof)
    fn('p231/cin/drop', ['execute positioned ~ ~2.9 ~ if block ~ ~ ~ #bm:grap_pass run return run function bm:p231/cin/drop_here',
                         'execute positioned ~ ~1.2 ~ run function bm:p231/cin/drop_here'])
    fn('p231/cin/drop_here', ['summon minecraft:item ~ ~ ~ {Item:{id:"minecraft:stone",count:1},PickupDelay:12s,Invulnerable:1b,Motion:[0.0d,0.08d,0.0d],Tags:["bm.cgdrop","bm.cgdropnew"]}',
                              f'item replace entity @e[type=minecraft:item,tag=bm.cgdropnew,limit=1] contents with {G.item_arg("creativity_gem")} 1',
                              f'data modify entity @e[type=minecraft:item,tag=bm.cgdropnew,limit=1] Owner set from entity {ME} UUID',
                              'scoreboard players operation @e[type=minecraft:item,tag=bm.cgdropnew] bm.pid = #me bm.pid',
                              'tag @e[type=minecraft:item,tag=bm.cgdropnew] remove bm.cgdropnew',
                              FXS.fx('cg_conjure', 1.4, 0.0) if 'cg_conjure' in FXS.names() else 'particle minecraft:flash{color:[1.0,1.0,1.0,1.0]} ~ ~ ~ 0 0 0 0 1',
                              'particle minecraft:totem_of_undying ~ ~ ~ 0.4 0.4 0.4 0.3 30', 'particle minecraft:end_rod ~ ~ ~ 0.2 0.2 0.2 0.08 20',
                              f'playsound minecraft:block.amethyst_block.resonate player {ME} ~ ~ ~ 1 1.4', f'playsound minecraft:entity.player.levelup player {ME} ~ ~ ~ 0.6 1.6',
                              f'kill {DISP}', 'kill @s'])

    # ---- the player, each tick while it's theirs to catch: caught (in their inventory, no drop or scene left), or late (given)
    fn('p231/cin/wait', ['scoreboard players add @s bm.cgwt 1', 'scoreboard players operation #me bm.pid = @s bm.pid',
                         f'execute if score @s bm.cgwt matches {CIN_LATE}.. run return run function bm:p231/cin/late',
                         'execute as @e[type=minecraft:marker,tag=bm.cgcin] if score @s bm.pid = #me bm.pid run return 0',
                         'execute as @e[type=minecraft:item,tag=bm.cgdrop] if score @s bm.pid = #me bm.pid run return 0',
                         'execute if function bm:p231/cin/has run return run function bm:p231/cin/caught',
                         'function bm:p231/cin/late'])
    # ((3.0a: an "execute as ... run return 0" inside a function returns from it - the scene or the drop still out: wait))
    fn('p231/cin/has', has_gem + ['return 0'])
    fn('p231/cin/late', ['function bm:p231/cin/end_mine', X.give('creativity_gem'), 'function bm:p231/cin/caught'])
    fn('p231/cin/caught', ['tag @s remove bm.cgwait', 'scoreboard players reset @s bm.cgwt', 'advancement grant @s only bm:story/gem_friend',
                           'particle minecraft:end_rod ~ ~1.2 ~ 0.4 0.6 0.4 0.03 20', 'playsound minecraft:block.amethyst_block.chime player @s ~ ~ ~ 1 1.8',
                           tellraw('@s', [T('The Gem drops into your hands, warm and humming. ', CG_LINE, italic=True), T(':)', '#ffffff', bold=True),
                                          T('  (use it to call the Gem)', 'gray')])])
    # (a drop or a scene whose player isn't waiting any more - given it late, or gone: put out)
    G.FUNCS['loop/second'] += ['execute as @e[type=minecraft:item,tag=bm.cgdrop] run function bm:p231/cin/stale',
                               'execute as @e[type=minecraft:item_display,tag=bm.cgcz] run function bm:p231/cin/stale']
    fn('p231/cin/stale', ['scoreboard players operation #me bm.pid = @s bm.pid',
                          'execute as @a[tag=bm.cgwait] if score @s bm.pid = #me bm.pid run return 0', 'kill @s'])
    G.FUNCS['admin/uninstall'][0:0] = ['kill @e[type=minecraft:marker,tag=bm.cgcin]', 'kill @e[type=minecraft:item_display,tag=bm.cgcz]',
                                       'kill @e[type=minecraft:item,tag=bm.cgdrop]', 'tag @a remove bm.cgwait']


# ---------------------------------------------------------------------------------------------------- (3.0a) ITS FORMS
# Right-click the Gem holding one of GIVE (who, after "not yours"): it keeps it (one at a time: the other comes back to you) and takes on
# that form, in a short resonance (eth/rs, as the Gem, RS_END ticks): a chord, beams of colour from you to it, its facets flashing, then
# the change - its parts' models to the form's ('_e' / '_w', dress), its wings unfolding - and a cheer on its face. The form is yours:
# bm.cgel on you (10 the Ethereal Gem, 11 the Wraithfire Heart - what it holds), bm.cgfo (1: worn). dress puts it on every time it comes.
# Its menu, while it holds one: ITS FORM: ON / OFF (4403, eth/toggle) and TAKE IT BACK (4406, eth/take - and sneak + right-click it
# empty-handed). Nothing is lost: what it holds is given back on the take.
GIVE = {10: ('ethereal_gem', 'Ethereal', '#e8d8ff', '_e'), 11: ('wraithfire_heart', 'Wraithfire', '#5ae0ff', '_w')}
RS_END = 44


def _forms(G, X):
    import phase28 as P28
    fn, tellraw, title = G.fn, G.tellraw, G.title
    say = lambda txt, col='gray': title('@s', 'actionbar', T(txt, col))
    csay = X.csay
    holds = lambda i: f'*[minecraft:custom_data~{{bm:"{i}"}}]'
    objs = ['bm.cgel', 'bm.cgfo', 'bm.cgrs']
    G.FUNCS['load'][-1:-1] = [f'scoreboard objectives add {o} dummy' for o in objs]
    G.OBJECTIVES += objs
    pet, sel = 'bm.cgpet', 'bm.cgsel'
    mine = 'if score @s bm.pid = #me bm.pid'
    psel = lambda p: f'@e[type=minecraft:item_display,tag={sel},tag=bm.cgp_{p}]'
    gem_of_me = f'execute as @e[type=minecraft:wolf,tag={pet}] {mine} at @s run'

    # ---- the form it wears (#cgf: 0 its own, 10 / 11) - as its owner (@s) or as anyone with #me set
    fn('p231/eth/f', ['scoreboard players set #cgf bm.rng 0',
                      f'execute as @a {mine} if score @s bm.cgfo matches 1 run scoreboard players operation #cgf bm.rng = @s bm.cgel'])
    dress = G.FUNCS['p231/dress']
    assert dress[0] == 'scoreboard players set #wk bm.rng 0', dress[0]          # (no rigpet FORM: the wardrobe's look is all it did)
    # (3.2g) the look it wears, #cgs: the form's (#cgf) - or the ART SKIN (20), its owner's choice: on unless they've turned it off
    #  (tag bm.cgplain), over a form only if they've asked (bm.cgskf 1). Only the look: what it can do still follows #cgf.
    lines = ['function bm:p231/eth/f', 'scoreboard players operation #cgs bm.rng = #cgf bm.rng',
             f'execute as @a {mine} unless entity @s[tag=bm.cgplain] if score #cgs bm.rng matches 0 run scoreboard players set #cgs bm.rng 20',
             f'execute as @a {mine} unless entity @s[tag=bm.cgplain] if score @s bm.cgskf matches 1.. if score #cgs bm.rng matches 10..11 run scoreboard players add #cgs bm.rng 20']   # (3.2h: 30 / 31 - the form in the art skin's shape)
    for p in A.PARTS:
        lines.append(f'execute if score #cgs bm.rng matches 0 as {psel(p)} run data modify entity @s item.components."minecraft:item_model" set value "bm:cg_{p}"')
        for n, sfx in [(n, sfx) for n, (_i, _nm, _c, sfx) in GIVE.items()] + [(20, A.ART), (30, '_ae'), (31, '_aw')]:
            lines.append(f'execute if score #cgs bm.rng matches {n} as {psel(p)} run data modify entity @s item.components."minecraft:item_model" set value "bm:cg_{p}{sfx}"')
    dress[0:0] = lines

    # ---- (3.2g) the art skin's two switches (yours, as the Gem's owner; its Settings page): written so phase260 shows their state -
    #  the skin a tag that means OFF (bm.cgplain), the forms a score that means ON (bm.cgskf)
    G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.cgskf dummy']
    G.OBJECTIVES += ['bm.cgskf']
    re_dress = ['scoreboard players operation #me bm.pid = @s bm.pid', f'{gem_of_me} function bm:p231/eth/redress', f'{gem_of_me} function bm:p231/eth/puff']
    fn('p231/sk/skin', ['execute if entity @s[tag=bm.cgplain] run return run function bm:p231/sk/skin_on', 'tag @s add bm.cgplain'] + re_dress +
       [csay('(the Gem folds its wings away and is a plain gem again: c:)')])
    fn('p231/sk/skin_on', ['tag @s remove bm.cgplain'] + re_dress + [csay('(the Gem shakes out its glass wings, confetti everywhere: ^-^)')])
    fn('p231/sk/forms', ['execute if score @s bm.cgskf matches 1.. run return run function bm:p231/sk/forms_off', 'scoreboard players set @s bm.cgskf 1'] + re_dress +
       ['execute if entity @s[tag=bm.cgplain] run ' + say('Its forms will wear the art skin - once the art skin is on.', CG_LINE),
        'execute unless entity @s[tag=bm.cgplain] run ' + csay('(the Gem keeps its new shape, whatever form it takes: :D)')])
    import phase233 as P233
    fn('p231/sk/cf', ['execute if entity @s[tag=bm.cfoff] run return run function bm:p231/sk/cf_on', 'tag @s add bm.cfoff'] +
       [f'scoreboard players set @s bm.cf{w} 0' for w in P233.FORMS] +
       [csay('(the Gem nods: everyone keeps their own look, then - c:)')])
    fn('p231/sk/cf_on', ['tag @s remove bm.cfoff', csay('(the Gem bounces: dress-up time again! ^-^)')])
    fn('p231/sk/forms_off', ['scoreboard players set @s bm.cgskf 0'] + re_dress + [csay('(the Gem will wear each form\'s own look again: c:)')])
    # (as the Gem, at it) dressed again, now
    fn('p231/eth/redress', ['scoreboard players operation #me bm.pid = @s bm.pid',
                            f'execute as @e[type=minecraft:item_display,tag=bm.cgp_pet,tag=!bm.cgfade] {mine} run tag @s add {sel}',
                            'function bm:p231/dress', f'tag @e[tag={sel}] remove {sel}'])

    # ---- the click (who, as you, at you; the Gem tagged bm.cgclk): the held-item dispatch, after "not yours"
    who = G.FUNCS['p231/who']
    k = next(i for i, l in enumerate(who) if 'bm.pid = #me bm.pid run return run' in l)
    who[k + 1:k + 1] = [f'execute if items entity @s weapon.mainhand {holds(it)} run return run function bm:p231/eth/give_{n}' for n, (it, *_r) in GIVE.items()] + \
                       ['execute if predicate bm:p20/sneaking unless items entity @s weapon.mainhand * if score @s bm.cgel matches 10.. run return run function bm:p231/eth/take']
    give_back = [f'execute if score @s bm.cgel matches {n} run loot give @s loot bm:items/{it}' for n, (it, *_r) in GIVE.items()]
    WORDS = {10: [T('The Gem rings like a struck bell. ', '#e8d8ff', italic=True), T('It knows this light - it was cut from it, long ago. ', CG_LINE, italic=True),
                  T('Every colour there is pours through it, and it opens a pair of diamond wings. ', '#e8d8ff', italic=True), T('*o*', '#ffffff', bold=True)],
             11: [T('The Gem drinks the heart\'s cold blue fire. ', '#5ae0ff', italic=True), T('Its colours go dark as smoke, veined with soul-light, ', CG_LINE, italic=True),
                  T('and wings of wraith fire unfold behind it. ', '#5ae0ff', italic=True), T('\\o/', '#ffffff', bold=True)]}
    for n, (it, nm, col, sfx) in GIVE.items():
        fn(f'p231/eth/give_{n}', [f'execute if score @s bm.cgel matches {n} run return run ' + csay('(the Gem already holds one, and hums at this one too: <3)'),
                                  # (3.2e: the new one taken from your hand FIRST, so the slot it leaves can take the old one - with a full
                                  #  inventory the old one used to land at your feet, unsaid, easy to walk away from)
                                  'item modify entity @s weapon.mainhand bm:p2/consume_one',
                                  *[l for l in give_back if f'matches {n} ' not in l],
                                  *[tellraw('@s', [T(f'It hands you back the {ITEMS[GIVE[m][0]]["name"]}.', 'gray')]).replace('tellraw', f'execute if score @s bm.cgel matches {m} run tellraw', 1)
                                    for m in GIVE if m != n],
                                  f'scoreboard players set @s bm.cgel {n}', 'scoreboard players set @s bm.cgfo 1',
                                  'scoreboard players set @e[type=minecraft:wolf,tag=bm.cgclk] bm.cgrs 1',
                                  tellraw('@s', WORDS[n]),
                                  tellraw('@s', [T(f'The Gem keeps the {ITEMS[it]["name"]}: its ', 'gray'), T(f'{nm.upper()} FORM', col, bold=True),
                                                 T('. (Its menu: the form on or off, or take it back - or sneak + right-click it empty-handed.)', 'dark_gray')]),
                                  'return 1'])
    fn('p231/eth/take', ['execute unless score @s bm.cgel matches 10.. run return run ' + say('The Gem holds nothing of yours.', CG_LINE)] + give_back +
       ['scoreboard players set @s bm.cgel 0', 'scoreboard players set @s bm.cgfo 0', 'scoreboard players operation #me bm.pid = @s bm.pid',
        f'{gem_of_me} function bm:p231/eth/redress', f'{gem_of_me} particle minecraft:end_rod ~ ~1 ~ 0.4 0.5 0.4 0.03 16',
        f'{gem_of_me} playsound minecraft:block.amethyst_block.chime neutral @a[distance=..16] ~ ~ ~ 1 0.9',
        csay('(the Gem gives it back - and it\'s its own self again: c:)')])
    fn('p231/eth/toggle', ['execute unless score @s bm.cgel matches 10.. run return run ' + say('The Gem has no other form to wear - hand it the Ethereal Gem, or a Wraithfire Heart.', CG_LINE),
                           'execute store success score #f0 bm.rng if score @s bm.cgfo matches 1',
                           'execute if score #f0 bm.rng matches 1 run scoreboard players set @s bm.cgfo 0', 'execute if score #f0 bm.rng matches 0 run scoreboard players set @s bm.cgfo 1',
                           'execute if score @s bm.cgfo matches 0 run ' + csay('(the Gem settles back into its own colours: c:)'),
                           'execute if score @s bm.cgfo matches 1 if score @s bm.cgel matches 10 run ' + csay('(the Gem flares with every colour, its diamond wings open: *o*)'),
                           'execute if score @s bm.cgfo matches 1 if score @s bm.cgel matches 11 run ' + csay('(the Gem burns cold and blue, its wings of fire open: \\o/)'),
                           'scoreboard players operation #me bm.pid = @s bm.pid',
                           f'{gem_of_me} function bm:p231/eth/redress', f'{gem_of_me} function bm:p231/eth/puff',
                           # (the menu again, knowing the Gem is out: act returns into here before it tags it)
                           f'{X.sel_pet} run tag @s add {X.sel2}', 'function bm:p231/menu', f'tag @e[tag={X.sel2}] remove {X.sel2}'])
    fn('p231/eth/puff', ['function bm:p231/eth/f',
                         'execute if score #cgf bm.rng matches 0 run particle minecraft:end_rod ~ ~1 ~ 0.4 0.5 0.4 0.03 14',
                         'execute if score #cgf bm.rng matches 10 run particle minecraft:end_rod ~ ~1.2 ~ 0.7 0.6 0.7 0.05 30',
                         'execute if score #cgf bm.rng matches 10 run particle minecraft:dust{color:[1.0,0.4,0.6],scale:1.2} ~ ~1.2 ~ 0.7 0.6 0.7 0 12',
                         'execute if score #cgf bm.rng matches 10 run particle minecraft:dust{color:[0.4,0.7,1.0],scale:1.2} ~ ~1.2 ~ 0.7 0.6 0.7 0 12',
                         'execute if score #cgf bm.rng matches 10 run playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..16] ~ ~ ~ 1 1.4',
                         'execute if score #cgf bm.rng matches 11 run particle minecraft:soul_fire_flame ~ ~1.2 ~ 0.6 0.6 0.6 0.04 30',
                         'execute if score #cgf bm.rng matches 11 run playsound minecraft:particle.soul_escape neutral @a[distance=..16] ~ ~ ~ 2 1.0'])

    # ---- the menu: the two buttons only while it holds one - worded for the one it holds
    menu = G.FUNCS['p231/menu']
    assert len(menu) == 3 and menu[1].startswith('execute if entity @e[type=minecraft:wolf,tag=bm.cgsel2] run return run dialog show @s ') and menu[2].startswith('dialog show @s '), menu
    btn = {n: snbt(P28.btn(T(lbl, C.COL, bold=True), C.MENU + n, width=150, tooltip=T(tip, 'gray'))) for n, lbl, tip, _f in C.BUTTONS}
    assert all(b in menu[1] and b in menu[2] for b in btn.values())
    plain = lambda l: l.replace(',' + btn[3], '').replace(',' + btn[6], '')
    worded = lambda l, n: l.replace('Its form: on / off', f'{GIVE[n][1]} Form: on / off').replace('Take it back', f'Take back the {ITEMS[GIVE[n][0]]["name"]}')
    out_, in_ = menu[1], menu[2]
    G.FUNCS['p231/menu'] = [menu[0]] + [f'execute if score @s bm.cgel matches {n} run return run function bm:p231/eth/menu_{n}' for n in GIVE] + [plain(out_), plain(in_)]
    for n in GIVE:
        fn(f'p231/eth/menu_{n}', [worded(out_, n), worded(in_, n)])
    for l in G.FUNCS['p231/menu'][1:]:
        assert btn[3] not in l or 'eth/menu_' in l

    # ---- the resonance (as the Gem, at it; bm.cgrs its clock, from 1): the chord, the beams, the flashes, the change, the wings
    G.FUNCS['tick'].append(f'execute as @e[type=minecraft:wolf,tag={pet},scores={{bm.cgrs=1..}}] at @s run function bm:p231/eth/rs')
    fn('p231/eth/rs', ['scoreboard players add @s bm.cgrs 1', 'scoreboard players operation #me bm.pid = @s bm.pid',
                       'scoreboard players set #cge bm.rng 0', 'execute on owner run scoreboard players operation #cge bm.rng = @s bm.cgel',
                       'tag @s add bm.cgrsme', 'scoreboard players operation #rs bm.rng = @s bm.cgrs'] +
       [f'execute if score #cge bm.rng matches {n} run function bm:p231/eth/rs_{n}' for n in GIVE] +
       ['tag @s remove bm.cgrsme', f'execute if score @s bm.cgrs matches {RS_END}.. run scoreboard players set @s bm.cgrs 0'])
    parts = f'@e[type=minecraft:item_display,tag=bm.cgp_pet,tag=!bm.cgfade,distance=..4]'
    at = lambda t, cmd: f'execute if score #rs bm.rng matches {t} run {cmd}'
    RAIN = ['1.0,0.25,0.35', '1.0,0.7,0.15', '0.2,0.95,0.45', '0.25,0.5,1.0', '0.7,0.35,1.0']
    for n, (it, nm, col, sfx) in GIVE.items():
        e = n == 10
        notes = (('minecraft:block.note_block.chime', 1.0), ('minecraft:block.note_block.chime', 1.26), ('minecraft:block.note_block.chime', 1.5),
                 ('minecraft:block.amethyst_block.resonate', 0.75)) if e else \
                (('minecraft:block.note_block.chime', 0.75), ('minecraft:block.note_block.chime', 0.89), ('minecraft:block.note_block.chime', 1.12),
                 ('minecraft:particle.soul_escape', 0.6))
        L = [at(2, f'playsound {s} neutral @a[distance=..20] ~ ~ ~ 1 {p}') for s, p in notes]
        L += [at(2, 'function bm:p231/emo/x/stars' if e else 'function bm:p231/emo/x/oh')]
        for t in (2, 7, 12):                         # (beams of colour from you to it, pulsing)
            L.append(at(t, f'execute on owner at @s anchored eyes positioned ^0.3 ^-0.35 ^0.5 facing entity @e[type=minecraft:wolf,tag=bm.cgrsme,limit=1] eyes run function bm:p231/eth/beam_{n}'))
            L.append(at(t, 'scoreboard players set #bs bm.rng 0'))
        for t in (5, 10, 15):                        # (its facets flash)
            L += [at(t, f'execute as {parts} {mine} run data merge entity @s[type=minecraft:item_display] {{brightness:{{block:15,sky:15}}}}'),
                  at(t, f'particle minecraft:flash{{color:[{"1.0,1.0,1.0" if e else "0.45,0.9,1.0"},1.0]}} ~ ~1 ~ 0 0 0 0 1'),
                  at(t + 2, f'execute as {parts} {mine} run data merge entity @s[type=minecraft:item_display] {{brightness:{{block:15,sky:15}}}}')]   # (3.2h: back to its own glow, not the world's light)
        L += [at(14, f'playsound minecraft:block.beacon.power_select neutral @a[distance=..20] ~ ~ ~ 1 {1.4 if e else 0.8}')]
        # the change: its models, the wings out of nothing - unfolding - and a burst
        L += [at(18, 'function bm:p231/eth/redress'), at(18, f'execute as {parts} {mine} run data merge entity @s[type=minecraft:item_display] {{brightness:{{block:15,sky:15}}}}'),
              at(18, f'execute as {parts} {mine} if entity @s[tag=bm.cgp_wing_r] run data merge entity @s {{start_interpolation:-1,interpolation_duration:0,transformation:{{scale:[0f,0f,0f]}}}}'),
              at(18, f'execute as {parts} {mine} if entity @s[tag=bm.cgp_wing_l] run data merge entity @s {{start_interpolation:-1,interpolation_duration:0,transformation:{{scale:[0f,0f,0f]}}}}'),
              at(19, 'function bm:p231/eth/pose_conjure'),
              at(19, f'execute as {parts} {mine} if entity @s[tag=bm.cgp_wing_r] run data merge entity @s {{start_interpolation:0,interpolation_duration:12,transformation:{{scale:[{A.RIG_SCALE}f,{A.RIG_SCALE}f,{A.RIG_SCALE}f]}}}}'),
              at(19, f'execute as {parts} {mine} if entity @s[tag=bm.cgp_wing_l] run data merge entity @s {{start_interpolation:0,interpolation_duration:12,transformation:{{scale:[{A.RIG_SCALE}f,{A.RIG_SCALE}f,{A.RIG_SCALE}f]}}}}'),
              at(19, 'function bm:p231/emo/x/cheer'),
              at(19, 'function bm:p231/eth/puff'),
              at(19, 'particle minecraft:totem_of_undying ~ ~1.2 ~ 0.5 0.6 0.5 0.4 40' if e else 'particle minecraft:soul ~ ~1.2 ~ 0.5 0.6 0.5 0.05 24'),
              at(19, f'playsound {"minecraft:block.amethyst_cluster.break" if e else "minecraft:block.respawn_anchor.charge"} neutral @a[distance=..20] ~ ~ ~ 1 {1.2 if e else 1.0}'),
              at(19, f'execute on owner run ' + title('@s', 'actionbar', [T('The Gem of Creativity - ', CG_C), T(f'{nm.upper()} FORM', col, bold=True)])),
              at(34, 'function bm:p231/emo/x/heart' if e else 'function bm:p231/emo/x/grin'),
              at(34, 'function bm:p231/eth/pose_idle_a')]
        fn(f'p231/eth/rs_{n}', L)
        # the beam: a step at a time toward the Gem (40 at most), a colour each
        dot = [f'execute if score #bc bm.rng matches {i} run particle minecraft:dust{{color:[{c}],scale:0.9}} ~ ~ ~ 0.03 0.03 0.03 0 2' for i, c in enumerate(RAIN)] if e else \
              ['particle minecraft:soul_fire_flame ~ ~ ~ 0.02 0.02 0.02 0.005 1', 'particle minecraft:dust{color:[0.43,0.94,1.0],scale:0.8} ~ ~ ~ 0.03 0.03 0.03 0 1']
        fn(f'p231/eth/beam_{n}', ['scoreboard players add #bs bm.rng 1', 'scoreboard players operation #bc bm.rng = #bs bm.rng', 'scoreboard players operation #bc bm.rng %= #5 bm.rng'] + dot +
           ['particle minecraft:end_rod ~ ~ ~ 0 0 0 0 1' if e else 'particle minecraft:soul ~ ~ ~ 0 0 0 0.01 0',
            'execute if score #bs bm.rng matches 40.. run return 0',
            'execute if entity @e[type=minecraft:wolf,tag=bm.cgrsme,distance=..0.9] run return 0',
            f'execute positioned ^ ^ ^0.3 run function bm:p231/eth/beam_{n}'])
    G.FUNCS['load'][-1:-1] = ['scoreboard players set #5 bm.rng 5']
    # (as the Gem, #me its pid) a pose of its own, now: the pose functions move the parts tagged {sel}, as its own tick does
    for pz in ('conjure', 'idle_a'):
        fn(f'p231/eth/pose_{pz}', [f'execute as @e[type=minecraft:item_display,tag=bm.cgp_pet,tag=!bm.cgfade] {mine} run tag @s add {sel}',
                                   f'function bm:p231/pose/{pz}', f'tag @e[tag={sel}] remove {sel}'])

    # ---- its powers in a form: PRISM (Ethereal: 7, every colour; Wraithfire: it sets them alight); INSPIRATION (Wraithfire: Fire Resistance)
    pr = G.FUNCS['p231/prism']
    i = pr.index('scoreboard players set #pd bm.rng 5')
    # (3.4l, the owner: the form off, it "still keeps the attack buffs" - its powers by what it holds (p231/eth/fp), worn or not)
    fn('p231/eth/fp', ['scoreboard players set #cgf bm.rng 0', f'execute as @a {mine} run scoreboard players operation #cgf bm.rng = @s bm.cgel'])
    pr[i + 1:i + 1] = ['scoreboard players operation #me bm.pid = @s bm.pid', 'function bm:p231/eth/fp', 'execute if score #cgf bm.rng matches 10 run scoreboard players set #pd bm.rng 7']
    G.FUNCS['p231/prismed'] += ['execute if score #cgf bm.rng matches 10 run particle minecraft:end_rod ~ ~1 ~ 0.3 0.4 0.3 0.06 8',
                                'execute if score #cgf bm.rng matches 10 run particle minecraft:dust{color:[1.0,0.85,0.2],scale:1.0} ~ ~1 ~ 0.3 0.4 0.3 0 6',
                                'execute if score #cgf bm.rng matches 10 run particle minecraft:dust{color:[0.7,0.35,1.0],scale:1.0} ~ ~1 ~ 0.3 0.4 0.3 0 6',
                                'execute if score #cgf bm.rng matches 11 run data modify entity @s Fire set value 100s',
                                'execute if score #cgf bm.rng matches 11 run particle minecraft:soul_fire_flame ~ ~1 ~ 0.3 0.5 0.3 0.03 14']
    G.FUNCS['p231/insp_you'] += ['execute if score @s bm.cgel matches 11 run effect give @s minecraft:fire_resistance 60 0 true']
    # ---- a modest shimmer about it while it wears one (each second, with its feelings)
    G.FUNCS['p231/emo/sec'].insert(0, 'function bm:p231/eth/aura')
    fn('p231/eth/aura', ['scoreboard players operation #me bm.pid = @s bm.pid', 'function bm:p231/eth/f',
                         'execute if score #cgf bm.rng matches 10 run particle minecraft:end_rod ~ ~1.3 ~ 0.5 0.4 0.5 0.01 2',
                         'execute if score #cgf bm.rng matches 10 run particle minecraft:dust{color:[1.0,0.4,0.6],scale:0.8} ~ ~1.3 ~ 0.6 0.4 0.6 0 2',
                         'execute if score #cgf bm.rng matches 10 run particle minecraft:dust{color:[0.35,0.7,1.0],scale:0.8} ~ ~1.3 ~ 0.6 0.4 0.6 0 2',
                         'execute if score #cgf bm.rng matches 11 run particle minecraft:soul_fire_flame ~ ~1.3 ~ 0.4 0.4 0.4 0.01 3'])
    G.FUNCS['admin/help'].append(tellraw('@s', [T('/function bm:admin/gem_forms', 'yellow'), T('  the Ethereal Gem and a Wraithfire Heart, to hand the Gem', 'gray')]))
    fn('admin/gem_forms', [G.give('ethereal_gem'), G.give('wraithfire_heart')])
