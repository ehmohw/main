"""2.97: THE LIGHTBRINGER AND THE PALE DRYAD (lightbringer_art, pale_dryad_art; the machinery is rigpet's, the abilities' shape
phase235's).

THE LIGHTBRINGER (The Herald's Feather) - HARD MODE ONLY   a herald of the Divine One, the light set against the Dread: translucent,
  in white and gold, royal blue and purple at the edges. (3.0p) She comes once to every player, in hard mode: the first Golden
  Cross they set down in the Overworld by day, under the open sky, she glides down beside them out of a puff of sparkles and
  light and joins them - whether or not the Dread Sovereign has fallen. Her feather lost: her doll set down by a cross brings her
  down again with a new one (met before, the feather nowhere about you or on your wheel, hard mode). (e_light, show_light)
  SMITE a foe within 12, every 3 s: a pillar of light (8; 14 to the undead). BLESS you, hurt in a fight, every 8 s: Regeneration II
  and Absorption, your followers healed too. WARD (charged, every minute): her wings close round you - you and your followers
  Resistance II and Absorption II; the monsters near pushed back (6, the undead set alight). PRAY out of a fight: a meal's worth and
  Regeneration. THE OPHANIM (2.99a; three or more monsters near, every 90 s): her true form, a wheel within a wheel, full of eyes -
  light falls three times on every monster within 16. SHE LOVES IT WHEN YOU WEAR HOLY THINGS: beside her, wearing something holy, she beams - Regeneration while you're
  near, her smite +4, her blessing and her prayer stronger.
  (3.0) SHE OR HE: the herald may be a woman or a man - the same light. The first time you meet the Lightbringer (however: the
  cross, an admin's meet, the feather got another way and first used) it's 50/50 which, and kept for you (bm.lhform:
  0 she, 1 he); the menu's "Form: Herald (she)" / "(he)" switches it (code MENU+3, rigpet's FORM). His look: lightbringer_art's '_m'
  twin of every part (the same rig, poses, faces, Ophanim). Whoever met her before this keeps her. Every line of hers that says
  she / her has a twin for him (gender_split); her bonds and her feather's lore say "the herald" instead.
  (3.0a) ETHEREAL AND WRAITHFIRE: right-click her (yours, out) holding an Ethereal Gem or a Wraithfire Heart - one is taken from the
  hand (not in creative), she keeps it (bm.lheg / bm.lhwh) and takes its form (bm.lhel: 0 her own light, 1 Ethereal, 2 Wraithfire);
  the menu's "Element" (MENU+6) steps through the forms she holds, "Give back the gem & heart" (MENU+7) returns them. The look is a
  second suffix after the gender's (lightbringer_art's '_e' / '_w' twins: lb_<part>[_m]<el>) - she or he, in any element; Ethereal:
  her smite +3; Wraithfire: what she smites burns, and beside her, fire can't touch you (elements, below).
THE PALE DRYAD (A Glowing Mushroom)   a little spirit of the Pale Garden, all blue and orange mushrooms; she GLOWS SOFTLY AT NIGHT.
  In a Pale Garden at night she may be there among the moss; offer her a mushroom and she comes along. SWIPE a foe within 2.4 (5).
  SPORES two or more foes within 4.5, every 12 s: drowsy spores (3, poisoned, slowed). ROOTS (charged, every minute): roots burst up
  under everything near (8, held fast). HEAL you, hurt in a fight, every 10 s: Regeneration II, your followers too. BLOOM out of a
  fight: a meal's worth and Regeneration.
Both: sitting, a wardrobe, a rare aura, a shiny, the Partner Wheel, a frame, a display case, Cecil's doll, the honours, a Raid
Contract, and a pair with Bender, Mr. Capshun, Henry and Nia."""
from items import item, T, TOTEM, ITEMS
from useitem import hold, HOLD
from nbt import snbt, B, F, Int, D
import math
import lightbringer_art as LA, pale_dryad_art as PA, ophan_art as OA
import rigfol as RF
import rigpet as RP
import rigface as RF2
import phase141 as P141
import phase134 as P134
import phase235 as P235
import phase95 as FX

HOLY = '#ffe08a'
OPH_X, OPH_Y, OPH_K = 120, 3.9, 4          # (the Ophanim: 6 s; its centre 3.9 above her; a spin keyframe every 4 ticks)


def _q(axis, deg):
    h = math.radians(deg) / 2
    v = {'x': (1, 0, 0), 'y': (0, 1, 0), 'z': (0, 0, 1)}[axis]
    return [F(round(v[0] * math.sin(h), 5)), F(round(v[1] * math.sin(h), 5)), F(round(v[2] * math.sin(h), 5)), F(round(math.cos(h), 5))]
ANGEL = '*[minecraft:custom_data~{bm_angel:1b}]'
item_particle = P235.item_particle


class Lightbringer(RP.Cfg):
    W, NAME, COL, LINE, pfx, ab, q = 'lightbringer', 'The Lightbringer', '#ffe08a', '#fff4d0', 'p236l', 'lh', 'lz'
    A = RF2.art(LA)
    MENU, PET_HP, PET_CD, ITEM = 4850, 40, 120, 'herald_feather'
    pron, they = 'her', 'she'
    FACE = {'happy': 'happy', 'surprised': 'surprised', 'hurt': 'hurt', 'sleepy': 'blink', 'blink': 'blink', 'squint': 'happy', 'serious': 'fierce'}
    ATTRS = dict(armor=6, attack_damage=4, movement_speed=0.38, follow_range=32, step_height=1.1)
    SCALE, HIT = 0.9, (0.9, 1.9)
    BOX_FIT = True               # (3.0k: her click box follows the Ophanim form's size - p236l/box_fit)
    SWAP = RF2.swapping(LA)
    SWAP_START = True
    CYCLE = P235.cycle((240, [(0, 'idle_a'), (80, 'idle_b'), (160, 'idle_c'), (210, 'idle_a')]), (240, [(0, 'sit_a'), (120, 'sit_b')]),
                       (None, [(0, 'happy'), (10, 'wings_spread_up'), (16, 'wings_spread'), (26, 'happy')]),
                       {8: (None, [(0, 'smite_up'), (6, 'smite'), (14, 'smite_end')]), 13: (None, [(0, 'bless_a'), (6, 'bless'), (20, 'idle_a')]),
                        12: (None, [(0, 'ward_up'), (6, 'ward'), (24, 'wings_spread')]), 15: (None, [(0, 'ward_up')]), 14: (None, [(0, 'pray'), (30, 'happy')])})
    DUR = dict(P235._DUR, smite_up=4, smite=2, smite_end=6, bless_a=4, bless=6, ward_up=4, ward=6, pray=10, wings_spread_up=4, wings_spread=6)
    QUIPS = ['"Light holds. It always holds."', '"The Divine One sees you. Walk on."', '"Be not afraid - I am only the herald."',
             '"The Dread cannot abide the dawn."', '"Rest a moment. I will keep watch."', '(she hums something very old and very kind)']
    HELLO = ('(the Lightbringer glides back to your side, her halo brightening)', '(a pillar of soft light - and the Lightbringer steps out of it) "I am here."',
             '(she bows, and rises into the light, and is gone)')
    SIT = ('"Shall we go on?"', '(she kneels and folds her wings, the staff across her lap)')
    FAINT = '"The light... dims, but it does not go out..."'
    NOT_YOURS = '"Peace to you, traveller. I walk with another."'
    POWERS = [('Smite', 'a foe within 12, every 3 s: a pillar of light comes down on it - 8, and 14 to the undead'),
              ('Bless', 'you, hurt in a fight, every 8 s: Regeneration II and Absorption - and your followers healed too'),
              ('Ward', 'charged, every minute: her wings close round you - you and your followers Resistance II and Absorption II; the monsters near pushed back (6, the undead set alight)'),
              ('Ophanim', 'three or more monsters near, every 90 s: she takes her true form - a wheel within a wheel, full of eyes - and light falls three times on every monster within 16 (14, and 20 to the undead)'),
              ('Pray', 'out of a fight beside you, every minute: a meal\'s worth, and Regeneration'),
              ('Light in the Dark', 'by night, underground or beyond the Overworld the herald shines - every feather of light'),
              ('Holy Favour', 'she loves it when you wear holy things (anything a Golden Cross has made holy): beside her, you heal; her smite strikes harder (+4); her blessing and her prayer are stronger'),
              ('Ethereal and Wraithfire', 'right-click her with an Ethereal Gem or a Wraithfire Heart: she keeps it, and takes its form - ETHEREAL (translucent starlight, a ring of stars for a halo; her smite +3) or WRAITHFIRE (cold soul fire, a halo of flame; what she smites burns, and beside her, fire can\'t touch you). Element (her menu) switches between her own light and the forms she has; she gives the gem and the heart back there too')]
    INTRO = [T('The Lightbringer', HOLY, bold=True), T(' - a herald of the Divine One, the light against the Dread. ', 'gray'),
             T('She loves it when you wear holy things.', 'white')]
    # (3.0a: the elemental forms - Element (MENU+6) switches her own light / Ethereal / Wraithfire, the forms she holds the gem or the
    #  heart for; MENU+7 gives them back. phase236.elements)
    BUTTONS = ((6, 'Element: Ethereal / Wraithfire', 'Her elemental form: her own light, Ethereal (an Ethereal Gem) or Wraithfire (a Wraithfire Heart) - right-click her with one to hand it to her.', 'p236l/el/cycle'),
               (7, 'Give back the gem & heart', 'She gives you back the Ethereal Gem and the Wraithfire Heart she holds - and is her own light again.', 'p236l/el/take'),
               # (3.0d: the owner - "Honor 3 adds a toggle to permanently enable Ophanim form"; and a companion size for it. ophanim_form, below)
               (10, 'Ophanim form: on / off', 'Honoured by Queen Ava to rank III: the herald stands beside you as the Ophanim - a wheel within a wheel, full of eyes - for good, until you turn it off.', 'p236l/ophf/toggle'),
               (11, 'Companion size: on / off', 'The Ophanim at companion size - a small wheel of light hovering where the herald walks (its powers unchanged).', 'p236l/ophf/size'))
    # (3.0: the owner - "a toggleable male variant", the first form met chosen at random: HE - lightbringer_art's '_m' twins of
    #  every part; bm.lhform 1 on the owner. The button's words follow the form shown: "Form: Herald (she)" / "(he)" - gender_split)
    FORM = ('bm.lhform', LA.MALE, 'Form: Herald (she)', None, '"As you would see me, so I am. The light wears many faces."',
            '"As I was, then. It is the same light."', 'How the herald appears to you - a woman or a man: the same light either way. (Kept for you.)')
    FORM_FX = ['particle minecraft:end_rod ~ ~1 ~ 0.4 0.8 0.4 0.05 24', 'particle minecraft:flash{color:[1.0,0.92,0.6,1.0]} ~ ~1 ~ 0 0 0 0 1',
               'playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..16] ~ ~ ~ 1 1.4']
    BURST = ['particle minecraft:end_rod ~ ~1 ~ 0.3 0.6 0.3 0.05 20', 'particle minecraft:dust{color:[1.0,0.86,0.42],scale:1.2} ~ ~1.2 ~ 0.4 0.6 0.4 0 16']
    FADE_SOUND = 'playsound minecraft:block.beacon.deactivate neutral @a[distance=..20] ~ ~ ~ 0.8 1.4'
    SUMMON_EXTRA = ['playsound minecraft:block.beacon.activate neutral @a[distance=..24] ~ ~ ~ 0.6 1.6', 'playsound minecraft:block.amethyst_block.chime neutral @a[distance=..24] ~ ~ ~ 1 1.2']
    ENC_POSES = [(0, 'pray'), (40, 'bless_a'), (60, 'idle_a')]
    ENC_PARTICLE = 'execute if score #f bm.rng matches 20 run particle minecraft:end_rod ~ ~2 ~ 0.3 0.3 0.3 0.01 4'
    ADV = ('Herald of the Light', 'Set down a Golden Cross by day in hard mode, and meet the Lightbringer')
    ADMIN_HINT = 'Hard mode, in the Overworld: the first Golden Cross set down by day, under the open sky - she comes down. Lost the feather? Her doll set down by a cross.'
    MEET_HINT = 'Hard mode: your first Golden Cross, set down by day under the open sky.'


class Dryad(RP.Cfg):
    W, NAME, COL, LINE, pfx, ab, q = 'dryad', 'The Pale Dryad', '#6aa8f0', '#d8ecff', 'p236p', 'py', 'qd'
    A = RF2.art(PA)
    MENU, PET_HP, PET_CD, ITEM = 4900, 28, 120, 'dryad_cap'
    pron, they = 'her', 'she'
    FACE = {'happy': 'happy', 'surprised': 'surprised', 'hurt': 'sad', 'sleepy': 'sleepy', 'blink': 'blink', 'squint': 'happy', 'serious': 'fierce'}
    ATTRS = dict(armor=3, attack_damage=4, movement_speed=0.38, follow_range=32, step_height=1.1)
    SCALE, HIT = 0.65, (0.7, 1.2)
    SWAP = RF2.swapping(PA)
    SWAP_START = True
    CYCLE = P235.cycle((240, [(0, 'idle_a'), (80, 'idle_b'), (150, 'idle_c'), (210, 'idle_a')]), (240, [(0, 'sit_a'), (120, 'sit_b')]),
                       (None, [(0, 'happy')]),
                       {7: (None, [(0, 'swipe_up'), (3, 'swipe')]), 11: (None, [(0, 'spore_up'), (5, 'spore')]),
                        12: (None, [(0, 'root_up'), (6, 'root'), (16, 'root_hold'), (30, 'happy')]), 13: (None, [(0, 'heal_up'), (6, 'heal'), (20, 'idle_a')]),
                        14: (None, [(0, 'bloom_up'), (8, 'bloom'), (22, 'happy')])})
    DUR = dict(P235._DUR, swipe_up=3, swipe=2, spore_up=4, spore=3, root_up=4, root=4, root_hold=6, heal_up=4, heal=6, bloom_up=4, bloom=6)
    QUIPS = ['(she twirls, and her little mushrooms glow)', '"The moss says thank you."', '(a puff of glittering spores - she giggles)',
             '"Shh. Listen. The garden is breathing."', '"Mushrooms are just flowers that like the dark, you know."', '(she pats a mushroom on her shoulder; it glows brighter)']
    HELLO = ('(the Pale Dryad pitter-patters back to you)', '(moss rustles, and a little mushroom-capped girl pops up beside you) "Hello again!"',
             '(she waves, and sinks back into the moss)')
    SIT = ('"Up we go!"', '(she sits down in a little ring of mushrooms)')
    FAINT = '"I need... a little sleep... in the moss..."'
    NOT_YOURS = '"You smell nice - like rain! But I\'m somebody else\'s."'
    POWERS = [('Swipe', 'a foe within 2.4, every second: 5'),
              ('Spores', 'two or more foes within 4.5, every 12 s: drowsy spores - 3, poisoned and slowed'),
              ('Roots', 'charged, every minute: roots burst up under every monster near - 8, and they\'re held fast'),
              ('Heal', 'you, hurt in a fight, every 10 s: Regeneration II - and your followers too'),
              ('Bloom', 'out of a fight beside you, every minute: a meal\'s worth, and Regeneration'),
              ('Night Glow', 'by night she glows softly - blue and orange, like her mushrooms')]
    INTRO = [T('The Pale Dryad', '#6aa8f0', bold=True), T(' - a little spirit of the Pale Garden. ', 'gray'),
             T('Blue and orange mushrooms, and a soft glow by night.', 'white')]
    BUTTONS = ()
    BURST = ['particle minecraft:spore_blossom_air ~ ~0.8 ~ 0.4 0.4 0.4 0 20', 'particle minecraft:dust{color:[0.4,0.66,1.0],scale:0.9} ~ ~0.8 ~ 0.3 0.4 0.3 0 10']
    FADE_SOUND = 'playsound minecraft:block.moss.break neutral @a[distance=..20] ~ ~ ~ 1 1.2'
    SUMMON_EXTRA = ['playsound minecraft:block.creaking_heart.idle neutral @a[distance=..24] ~ ~ ~ 0.4 1.6', 'playsound minecraft:block.moss.place neutral @a[distance=..24] ~ ~ ~ 1 1.2']
    ENC_POSES = [(0, 'sit_b'), (40, 'idle_c'), (60, 'happy')]
    ENC_PARTICLE = 'execute if score #f bm.rng matches 20 run particle minecraft:dust{color:[0.4,0.66,1.0],scale:0.7} ~ ~0.8 ~ 0.3 0.3 0.3 0 4'
    ADV = ('Moss and Moonlight', 'Make friends with the little spirit of the Pale Garden')
    ADMIN_HINT = 'In a Pale Garden at night she\'s among the moss now and then. Offer her a mushroom.'
    MEET_HINT = 'A Pale Garden, at night. Bring a mushroom.'


def show_dryad(G, X):
    """(3.0a) her entrance (rigpet's ENC_SHOW, on phase235's kit): blue and orange mushroom-light flickers up through the pale moss,
    spores drift; she rises out of it, sitting, still asleep - blinks, blinks, wakes up properly, hops up, and beams at you"""
    S = P235._Show(Dryad, X, 'head')
    blue, orange = P235._dust((0.4, 0.66, 1.0), 0.9), P235._dust((1.0, 0.6, 0.25), 0.9)
    import math
    for t in range(1, 22, 2):
        a = t * 0.9
        S.at(t, f'particle {blue if t % 4 == 1 else orange} ^{0.55 * math.cos(a):.2f} ^0.1 ^{0.55 * math.sin(a):.2f} 0.02 0.05 0.02 0 3',
             'particle minecraft:spore_blossom_air ~ ~0.4 ~ 0.5 0.2 0.5 0 3')
    S.snd(1, 'block.moss.place', 0.8, 1.2).snd(8, 'block.creaking_heart.idle', 0.5, 1.6).snd(16, 'block.amethyst_block.chime', 0.5, 1.4)
    # (20-36) up out of the moss, sitting - still asleep
    S.pose(20, 'sit_a', 1, kx=0.7, ky=0.05).face(20, 'sleepy')
    S.pose(21, 'sit_a', 14, kx=1.0, ky=1.0)
    S.at(21, 'particle minecraft:spore_blossom_air ~ ~0.5 ~ 0.3 0.4 0.3 0 12', f'particle {blue} ~ ~0.5 ~ 0.3 0.3 0.3 0 8').snd(21, 'block.moss.break', 0.8, 1.4)
    # (40-56) blink, blink - awake
    S.face(40, 'blink').face(43, 'sleepy').face(48, 'blink').face(51, 'surprised')
    # (56-80) she hops up, and beams at you
    S.pose(56, 'jump', 4, lift=0.25).snd(56, 'block.azalea_leaves.step', 0.8, 1.5)
    S.pose(60, 'idle_a', 3, kx=1.1, ky=0.9).pose(63, 'happy', 4).face(63, 'happy')
    S.at(63, f'particle {orange} ~ ~1 ~ 0.3 0.3 0.3 0 8', 'particle minecraft:spore_blossom_air ~ ~1 ~ 0.4 0.4 0.4 0 10').snd(63, 'block.amethyst_block.chime', 0.7, 1.8)
    S.face(84)
    return S.done(86, resume=61)


Dryad.ENC_SHOW = show_dryad

DESCENT_UP = 7.0                  # (3.0p) how high above the ground her descent begins (blocks)
DOLL_R = 2.5                      # (3.0p) her doll brings her back set down within this of a Golden Cross


def show_light(G, X):
    """(3.0p) her entrance - THE DESCENT (the owner: "a nice and gentle entrance as she glides down from a puff of sparkles and
    light"): a soft puff of sparkles and light gathers DESCENT_UP above (end_rod, glow, wax, a soft chime); she's there in it,
    wings open, grown from a mote to herself; she GLIDES DOWN, slowing as she nears the ground - each part's transformation eased
    (start_interpolation, a lift that falls off as (1 - s)^2: a gentle stop, never a teleport) - with her wings beating slowly;
    she alights, kneels a moment (her robe pooled), rises and smiles. Every line here runs as her click box (no owner), so it says
    "the herald", never she or he. The camera is never touched."""
    S = P235._Show(Lightbringer, X, 'head')
    UP = DESCENT_UP
    gold = P235._dust((1.0, 0.86, 0.42), 0.9)
    # (1-20) the puff of sparkles and light, high above
    for t in range(1, 21, 2):
        S.at(t, f'particle minecraft:end_rod ~ ~{UP + 1.2:.1f} ~ 0.45 0.35 0.45 0.01 {2 + t // 5}',
             f'particle minecraft:wax_on ~ ~{UP + 1:.1f} ~ 0.7 0.45 0.7 0 2', f'particle minecraft:glow ~ ~{UP + 1:.1f} ~ 0.6 0.45 0.6 0 1')
    S.at(1, f'particle minecraft:flash{{color:[1.0,0.95,0.75,1.0]}} ~ ~{UP + 1:.1f} ~ 0 0 0 0 1')
    S.snd(1, 'block.amethyst_block.chime', 0.7, 1.6).snd(7, 'block.amethyst_block.chime', 0.5, 1.9).snd(13, 'block.amethyst_block.chime', 0.6, 1.4)
    # (18-27) she is there in the light: a mote, then herself, wings open
    S.pose(18, 'wings_spread', 1, kx=0.05, ky=0.05, lift=UP + 0.6).face(18, 'blink')
    S.pose(19, 'wings_spread', 9, lift=UP)
    S.at(19, f'particle minecraft:end_rod ~ ~{UP + 1:.1f} ~ 0.5 0.6 0.5 0.03 24', f'particle {gold} ~ ~{UP + 1:.1f} ~ 0.5 0.6 0.5 0 12')
    S.snd(19, 'block.beacon.activate', 0.35, 1.8).face(26, 'happy')
    # (30-150) the glide: eased down, a keyframe every 15 ticks, her wings beating slowly (open, raised, open...)
    t0, t1, step = 30, 150, 15
    h = lambda t: UP * (1 - min(1.0, max(0.0, (t - t0) / (t1 - t0)))) ** 2
    for i, t in enumerate(range(t0, t1, step)):
        S.pose(t, 'wings_spread_up' if i % 2 == 0 else 'wings_spread', step, lift=round(h(t + step), 3))
    for t in range(t0 + 2, t1, 4):
        S.at(t, f'particle minecraft:end_rod ~ ~{h(t) + 1.3:.2f} ~ 0.35 0.5 0.35 0.005 1', f'particle minecraft:wax_on ~ ~{h(t) + 1.1:.2f} ~ 0.5 0.4 0.5 0 1')
    for t in (60, 100):
        S.snd(t, 'block.amethyst_block.chime', 0.4, 1.7)
    S.at(120, f'particle {gold} ~ ~0.1 ~ 0.6 0.02 0.6 0 10')
    # (150-170) she alights, and kneels a moment, her robe pooled round her; (170-190) she rises, and smiles
    S.pose(150, 'pray', 12).face(150, 'blink')
    S.at(150, 'particle minecraft:end_rod ~ ~0.2 ~ 0.7 0.05 0.7 0.02 20', 'particle minecraft:glow ~ ~0.3 ~ 0.6 0.1 0.6 0 6', f'particle {gold} ~ ~0.15 ~ 0.8 0.02 0.8 0 16')
    S.snd(150, 'block.amethyst_block.resonate', 0.6, 1.4)
    S.pose(170, 'bless_a', 10).face(172, 'happy')
    S.at(176, 'particle minecraft:end_rod ~ ~1.6 ~ 0.4 0.5 0.4 0.02 12',
         G.title('@a[distance=..16,gamemode=!spectator]', 'actionbar', [T('The Lightbringer: ', HOLY, bold=True), T('(the herald smiles at you, and holds out a hand)', '#fff4d0')]))
    S.snd(176, 'block.amethyst_block.chime', 1.0, 1.2)
    S.pose(184, 'idle_a', 6)
    return S.done(190, resume=61)


Lightbringer.ENC_SHOW = show_light


PAIR = (Lightbringer, Dryad)
for _C in PAIR:
    RP.register(_C)
    RF2.setup(_C, 'head')

item('herald_feather', TOTEM, "The Herald's Feather", HOLY,
     ['A long white feather, its tip dipped in gold light.', 'It is warm. It is always warm.', ('Hard mode: a herald of the Divine One.', '#9a7aff'),
      ('Use: call the herald (again: call to your side).', 'blue'), ('Sneak + use: the herald\'s menu.', 'blue'), ('The herald loves it when you wear holy things.', 'blue'),
      ('An Ethereal Gem or a Wraithfire Heart: an elemental form.', 'blue'),
      ('If the herald faints: 2 minutes before returning.', 'gray')],      # (3.0: said without she/he - the herald may be either)
     model='bm:herald_feather', stack=1, cat='magic', glint=True, comps=hold('none'), tier=3)
item('dryad_cap', TOTEM, 'A Glowing Mushroom', '#6aa8f0',
     ['A little blue mushroom with orange spots,', 'from the Pale Garden. It glows softly in the dark.',
      ('Use: call the Pale Dryad (again: call her over).', 'blue'), ('Sneak + use: her menu.', 'blue'), ('Spores, roots, and healing.', 'blue'),
      ('If she faints: 2 minutes before she can return.', 'gray')],
     model='bm:dryad_cap', stack=1, cat='magic', glint=True, comps=hold('none'), tier=3)
for _C, _txt in ((Lightbringer, 'A doll of the Lightbringer - white and gold, with a tiny halo.'), (Dryad, 'A doll of the Pale Dryad - a mushroom cap bigger than she is.')):
    _w = _C.W
    item(f'doll_{_w}', TOTEM, f'{_C.NAME[4:]} Doll', _C.COL, [_txt, ('Right-click a block: set it down.', 'blue'), ('Right-click it: it twirls.', 'blue'),
                                                            ('Sneak + punch: pick it up.', 'gray')], model=f'bm:doll_{_w}', stack=16, cat='fun', comps=hold('none'))
    HOLD[f'doll_{_w}'] = f'bm:p141/doll_{_w}/use'
    P141.DOLLS.append((f'doll_{_w}', _C.NAME, _C.COL, _txt, 'minecraft:end_rod', 'minecraft:block.amethyst_block.chime', 'minecraft:poof'))
    P134.FIT[_C.ITEM] = {'lightbringer': (0.071, 1.959, -0.918, 0.918, -0.669, 0.327), 'dryad': (0.000, 1.203, -0.307, 0.285, -0.300, 0.270)}[_w]   # (measured: phase134.measure)
# (3.0p: her hair - nape to waist, and its locks to the knee - hangs from her body, not her head: guessed 'head' by its name, the
#  locks' joint at 0.85 blocks became the neck the head grew from, and it floated half a head up; her halo rides on her head)
P141.DOLL_FROM['doll_lightbringer'] = ('herald_feather', {'kh': 1.55, 'kb': 0.82, 'kl': 0.62,
                                                          'groups': {'bm:lb_hair': 'body', 'bm:lb_hairlo': 'body', 'bm:lb_halo': 'head'}})
P141.DOLL_FROM['doll_dryad'] = ('dryad_cap', {'kh': 1.4, 'kb': 0.85, 'kl': 0.7})       # (she's a chibi already: a little less warp)

# ---- their pairs with Bender and Mr. Capshun (Henry's and Nia's: cat_bonds)
import phase188 as P188
_O = P188.O
_eff = lambda *es: [f'effect give {_O} minecraft:{e} {15 if e == "night_vision" else 3} {a} true' for e, a in es]
P188.VNAME.update({'lightbringer': 'the Lightbringer', 'dryad': 'the Pale Dryad'})
P188.PAIRS.update({
    'lh_bender': ('lightbringer', 'bender', 'Blessed Boy', '#e0a860', 'The Lightbringer and Bender - the goodest boy, blessed',
                  _eff(('regeneration', 0), ('speed', 0)),
                  [('bender', '(sits, very straight, in the herald\'s light)'), ('lightbringer', '"Yes. You are a good boy. The best of them."')],
                  [('bender', '(brings the herald a stick, solemnly)', 'lightbringer', '"I shall treasure it." (and throws it anyway)')]),
    'lh_capshun': ('lightbringer', 'capshun', 'And There Was Light', '#f0f0f0', 'The Lightbringer and Mr. Capshun - the narrator meets a real angel',
                   _eff(('resistance', 0), ('haste', 0)),
                   [('capshun', '[Mr. Capshun narrates: "And there was light. Quite a lot of it, actually."]'), ('lightbringer', '"You tell it well, little one."')],
                   [('capshun', '[Mr. Capshun narrates: "He tried to draw the herald\'s halo. It came out a doughnut."]', 'lightbringer', '"I like doughnuts."')]),
    'py_bender': ('dryad', 'bender', 'Mushroom Hunt', '#e0a860', 'The Pale Dryad and Bender - he sniffs out the mushrooms, she makes them glow',
                  _eff(('luck', 0), ('speed', 0)),
                  [('bender', '(sniffs a mushroom on her shoulder, sneezes)'), ('dryad', '(giggles) "Bless you!"')],
                  [('dryad', '"Find one, Bender!"', 'bender', '(finds one. It glows. He is so proud.)')]),
    'py_capshun': ('dryad', 'capshun', 'Sketchbook Garden', '#f0f0f0', 'The Pale Dryad and Mr. Capshun - he draws the garden, she grows it',
                   _eff(('regeneration', 0), ('haste', 0)),
                   [('capshun', '[Mr. Capshun narrates: "In the pale garden, something small and kind."]'), ('dryad', '"That\'s me! Draw my mushrooms!"')],
                   [('capshun', '[Mr. Capshun narrates: "He drew her a mushroom. She made it glow."]', 'dryad', '"Now it\'s real!"')]),
})
P188.ICON.update({'lh_bender': 'bm:herald_feather', 'lh_capshun': 'bm:herald_feather', 'py_bender': 'bm:dryad_cap', 'py_capshun': 'bm:dryad_cap'})


def extend_offers(O, offer):
    pass


def _icon(w):
    from PIL import Image, ImageDraw
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    if w == 'lightbringer':                            # a white feather, its tip gold
        d.line((3, 14, 12, 3), fill=(220, 190, 120, 255))
        for i in range(8):
            x, y = 4 + i, 12 - i
            d.line((x, y, x + 2, y - 3), fill=(250, 250, 255, 255)); d.line((x, y, x - 2, y - 2), fill=(236, 236, 248, 255))
        d.point((12, 3), fill=(255, 220, 110, 255)); d.point((11, 3), fill=(255, 220, 110, 255)); d.point((12, 4), fill=(255, 220, 110, 255))
        d.point((13, 2), fill=(255, 240, 170, 255))
    else:                                              # a blue mushroom with orange spots
        d.pieslice((2, 2, 13, 12), 180, 360, fill=(60, 110, 220, 255), outline=(30, 60, 140, 255))
        d.rectangle((6, 7, 9, 14), fill=(236, 226, 200, 255), outline=(170, 150, 120, 255))
        for x, y in ((5, 4), (9, 3), (11, 6), (4, 6)):
            d.point((x, y), fill=(250, 150, 50, 255))
        d.line((3, 7, 12, 7), fill=(240, 140, 60, 255))
    return im.resize((32, 32), 0)


def rp(R):
    import sys
    R.TEXTURE_MODS.append(sys.modules[__name__])
    for _C in PAIR:
        RP.rp(_C, R, _icon(_C.W))
        RF2.faces(_C, 'head', R)

    def post(R2):
        """(3.0a) the Lightbringer's element heads (hers and his) pick the mood's face, as rigpet's do for her and him; the forms'
        animated textures (the stars, the cold fire) get their .png.mcmeta. (Before phase138's pass: it copies these for the looks.)"""
        C = Lightbringer
        mdl = lambda n: {'type': 'minecraft:model', 'model': f'bm:item/{n}'}
        for sfx in (LA.ETHEREAL, LA.MALE + LA.ETHEREAL, LA.WRAITH, LA.MALE + LA.WRAITH):
            R2.wj(f'assets/bm/items/{LA.PREFIX}head{sfx}.json', {'model': {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'index': 0,
                                                                         'cases': [{'when': e, 'model': mdl(f'{LA.PREFIX}head_x{C.FACE[e]}{sfx}' if C.FACE[e] else f'{LA.PREFIX}head{sfx}')}
                                                                                   for e in C.EXPR], 'fallback': mdl(f'{LA.PREFIX}head{sfx}')}})
        for path, meta in LA.mcmeta().items():
            R2.wj(path, meta)
    R.POST.append(post)


def textures():
    T_ = {}
    for A in (LA, PA):
        T_.update(A.textures())
    return T_


def generate_early(G):
    for _C in PAIR:
        RP.contract(_C, G)


def _light(G, X):
    fn, pfx, foe, S = G.fn, X.pfx, X.foe, X.S
    K = dict(ranged=dict(st=8, x=18, at=12, cd=60, near=0.5, far=12, face='serious', go=['playsound minecraft:block.beacon.power_select neutral @a[distance=..16] ~ ~ ~ 0.5 1.8']),
             support=dict(st=13, x=22, at=14, cd=160, face='happy'),
             charged=dict(st=12, x=30, at=22, cd=1200, r=6, face='serious', go=['playsound minecraft:item.elytra.flying neutral @a[distance=..16] ~ ~ ~ 0.3 1.6']),
             kind=dict(st=14, x=34, at=16, cd=1200, face='happy'),
             crowd=dict(st=15, x=OPH_X, at=[84, 54, 24], cd=1800, r=12, n=3, face='serious', during=(1, OPH_X - 1),
                        go=['function bm:p236l/oph/up']))
    lines = P235.kit(G, X, K)
    holy = f'function bm:p236l/holy_q'
    tg = f'@e[{foe},distance=..12,sort=nearest,limit=1]'
    # SMITE: a pillar of light - 8, the undead 14; +4 when you wear something holy
    fn(f'{pfx}/ranged', X.hit(8) + [f'execute on owner if {holy} run scoreboard players add #pd bm.rng 4', f'execute as {tg} at @s run function bm:{pfx}/smitten'] + X.end)
    fn(f'{pfx}/smitten', ['execute if entity @s[type=#minecraft:undead] run scoreboard players add #pd bm.rng 6', f'function bm:{pfx}/hurt',
                          'execute if entity @s[type=#minecraft:undead] run scoreboard players remove #pd bm.rng 6',
                          'particle minecraft:end_rod ~ ~3 ~ 0.08 2 0.08 0 50', 'particle minecraft:flash{color:[1.0,0.92,0.6,1.0]} ~ ~1 ~ 0 0 0 0 1',
                          'particle minecraft:dust{color:[1.0,0.86,0.42],scale:1.6} ~ ~1 ~ 0.3 1.2 0.3 0 30',
                          'playsound minecraft:entity.lightning_bolt.impact neutral @a[distance=..20] ~ ~ ~ 0.4 2.0'])
    # BLESS: you hurt in a fight - Regeneration II, Absorption (holy: III and II); your followers healed
    fn(f'{pfx}/support', ['execute on owner if entity @s[distance=..16] at @s run function bm:p236l/bless_you'])
    fn('p236l/bless_you', ['scoreboard players set #hf bm.rng 0', f'execute if {holy} run scoreboard players set #hf bm.rng 1',
                           'execute if score #hf bm.rng matches 0 run effect give @s minecraft:regeneration 6 1 true', 'execute if score #hf bm.rng matches 0 run effect give @s minecraft:absorption 20 0 true',
                           'execute if score #hf bm.rng matches 1 run effect give @s minecraft:regeneration 6 2 true', 'execute if score #hf bm.rng matches 1 run effect give @s minecraft:absorption 20 1 true',
                           'scoreboard players operation #me bm.pid = @s bm.pid',
                           *[f'execute as @e[type=minecraft:{t},distance=..12] if score @s bm.pid = #me bm.pid run effect give @s minecraft:regeneration 6 1 true' for t in ('wolf', 'cat')],
                           'particle minecraft:end_rod ~ ~1.2 ~ 0.4 0.6 0.4 0.02 12', 'particle minecraft:heart ~ ~1.6 ~ 0.3 0.2 0.3 0 2',
                           'playsound minecraft:block.amethyst_block.chime player @s ~ ~ ~ 1 1.6'])
    # WARD: her wings close round you
    fn(f'{pfx}/charged', X.hit(6) + ['execute on owner if entity @s[distance=..16] at @s run function bm:p236l/ward_you'] + X.end)
    fn('p236l/ward_you', ['effect give @s minecraft:resistance 10 1 true', 'effect give @s minecraft:absorption 30 1 true', 'scoreboard players operation #me bm.pid = @s bm.pid',
                          *[f'execute as @e[type=minecraft:{t},distance=..16] if score @s bm.pid = #me bm.pid run effect give @s minecraft:resistance 10 1 true' for t in ('wolf', 'cat')],
                          'tag @s add bm.lhme', 'execute as @e[type=#bm:hostile,tag=!bm.npc,distance=..5] at @s run function bm:p236l/warded', 'tag @s remove bm.lhme',
                          'particle minecraft:end_rod ~ ~1 ~ 1.2 0.8 1.2 0.05 40', 'particle minecraft:dust{color:[1.0,0.86,0.42],scale:1.4} ~ ~1 ~ 1.4 0.8 1.4 0 30',
                          'playsound minecraft:block.beacon.power_select player @a[distance=..16] ~ ~ ~ 1 1.2'])
    fn('p236l/warded', ['function bm:p236l/hurt', 'execute if entity @s[type=#minecraft:undead] run data merge entity @s {Fire:80s}',
                        'execute facing entity @a[tag=bm.lhme,limit=1] feet positioned ^ ^0.2 ^-2.5 if block ~ ~ ~ #bm:grap_pass if block ~ ~1 ~ #bm:grap_pass run tp @s ~ ~ ~',
                        'particle minecraft:end_rod ~ ~1 ~ 0.2 0.4 0.2 0.05 6'])
    # THE OPHANIM (2.99a): three or more foes near - she becomes what she truly is, a wheel within a wheel, full of eyes (ophan_art),
    # and three times over every foe within 16 is struck from above (14; 20 to the undead); then she is herself again
    for i in ('', '2', '3'):
        fn(f'{pfx}/crowd{i}', X.hit(14) + [f'execute as @e[{foe},distance=..16] at @s run function bm:{pfx}/smitten',
                                          'particle minecraft:flash{color:[1.0,0.95,0.7,1.0]} ~ ~4 ~ 0 0 0 0 1',
                                          'playsound minecraft:block.beacon.power_select neutral @a[distance=..32] ~ ~ ~ 1 0.6',
                                          'playsound minecraft:entity.lightning_bolt.thunder neutral @a[distance=..32] ~ ~ ~ 0.4 1.8'] + X.end)
    osel = lambda p=None: '@e[type=minecraft:item_display,tag=bm.ophsel' + (f',tag=bm.oph_{p}]' if p else ']')
    fn('p236l/oph/up', ['scoreboard players operation #me bm.pid = @s bm.pid',
                        'execute as @e[type=minecraft:item_display,tag=bm.oph] if score @s bm.pid = #me bm.pid run kill @s'] +
       [f'summon minecraft:item_display ~ ~{OPH_Y} ~ {RF.part_nbt(OA, p, ["bm.oph", f"bm.oph_{p}", "bm.ophnew"], OA.SCALE, scale0=True, extra=dict(view_range=F(4.0), brightness={"block": Int(15), "sky": Int(15)}, teleport_duration=Int(2)))}'
        for p in OA.PARTS] +
       ['scoreboard players operation @e[type=minecraft:item_display,tag=bm.ophnew] bm.pid = #me bm.pid', 'tag @e[type=minecraft:item_display,tag=bm.ophnew] remove bm.ophnew',
        'particle minecraft:end_rod ~ ~2 ~ 1 1.5 1 0.2 80', 'particle minecraft:flash{color:[1.0,0.95,0.7,1.0]} ~ ~2 ~ 0 0 0 0 1',
        'playsound minecraft:block.beacon.activate neutral @a[distance=..32] ~ ~ ~ 1 0.5', 'playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..32] ~ ~ ~ 1 0.5',
        'execute on owner run ' + G.title('@s', 'actionbar', T('Be not afraid.', HOLY, bold=True))])
    tl = [f'scoreboard players operation #me bm.pid = @s bm.pid',
          'execute as @e[type=minecraft:item_display,tag=bm.oph] if score @s bm.pid = #me bm.pid run tag @s add bm.ophsel',
          f'execute positioned ~ ~{OPH_Y} ~ run tp {osel()} ~ ~ ~',
          f'execute if score @s {S("x")} matches {OPH_X - 9}..{OPH_X - 1} run function bm:p236l/oph/hide',
          f'execute if score @s {S("x")} matches {OPH_X - 2} as {osel()} run data merge entity @s {{start_interpolation:0,interpolation_duration:10,transformation:{{scale:[{OA.SCALE}f,{OA.SCALE}f,{OA.SCALE}f]}}}}',
          f'execute if score @s {S("x")} matches 10 as {osel()} run data merge entity @s {{start_interpolation:0,interpolation_duration:8,transformation:{{scale:[0f,0f,0f]}}}}',
          f'execute if score @s {S("x")} matches 2 run function bm:p236l/oph/down',
          f'execute if score @s {S("x")} matches 1..{OPH_X - 2} run particle minecraft:end_rod ~ ~{OPH_Y} ~ 2 2 2 0.01 2']
    for n in range(OPH_X - 4, 8, -OPH_K):
        tl.append(f'execute if score @s {S("x")} matches {n} run function bm:p236l/oph/k{n}')
        t = OPH_X - n
        fn(f'p236l/oph/k{n}', [f'execute as {osel(p)} run data merge entity @s {{start_interpolation:0,interpolation_duration:{OPH_K},transformation:{{left_rotation:{snbt(_q(OA.SPIN_AXIS[p], OA.SPIN_RATE[p] * t))}}}}}'
                               for p in OA.PARTS])
    tl.append(f'tag {osel()} remove bm.ophsel')
    fn(f'{pfx}/crowd_tick', tl)
    # (3.0: her own parts - the rig's 'sel' tag, bm.lhsel: X.psel isn't hers yet while her abilities are built, and it had shrunk the
    #  last follower built before her - the Speech Bubble's bm.wbsel - so she never hid behind the wheel)
    fn('p236l/oph/hide', [f'execute as @e[type=minecraft:item_display,tag=bm.{Lightbringer.ab}sel] run data merge entity @s {{start_interpolation:0,interpolation_duration:3,transformation:{{scale:[0f,0f,0f]}}}}'])
    fn('p236l/oph/stray', [f'execute unless entity @e[type=minecraft:wolf,tag=bm.lhpet,distance=..8] run kill @s'])
    G.FUNCS['loop/second'].append('execute as @e[type=minecraft:item_display,tag=bm.oph] at @s run function bm:p236l/oph/stray')
    fn('p236l/oph/down', [f'kill {osel()}', 'function bm:p236l/pose/wings_spread', 'particle minecraft:end_rod ~ ~1 ~ 0.4 0.8 0.4 0.1 30',
                          'playsound minecraft:block.beacon.deactivate neutral @a[distance=..32] ~ ~ ~ 1 1.2'])
    # PRAY: out of a fight - a meal's worth and Regeneration (holy: a little health back too)
    fn(f'{pfx}/kind', ['execute on owner if entity @s[distance=..8] run function bm:p236l/pray_you'])
    fn('p236l/pray_you', ['effect give @s minecraft:saturation 1 2 true', 'effect give @s minecraft:regeneration 10 0 true',
                          f'execute if {holy} run effect give @s minecraft:instant_health 1 0 true',
                          'particle minecraft:end_rod ~ ~2 ~ 0.3 0.2 0.3 0.01 10', 'playsound minecraft:block.amethyst_block.resonate player @s ~ ~ ~ 1 1.4'])
    return lines


def _dryad(G, X):
    fn, pfx, foe = G.fn, X.pfx, X.foe
    K = dict(melee=dict(st=7, x=6, at=3, cd=20, reach=2.4),
             crowd=dict(st=11, x=12, at=6, cd=240, r=4.5, face='serious'),
             charged=dict(st=12, x=34, at=24, cd=1200, r=7, face='serious', go=['playsound minecraft:block.rooted_dirt.break neutral @a[distance=..16] ~ ~ ~ 1 0.6']),
             support=dict(st=13, x=22, at=14, cd=200, face='happy'),
             kind=dict(st=14, x=26, at=14, cd=1200, face='happy'))
    lines = P235.kit(G, X, K)
    spores = ['particle minecraft:spore_blossom_air ~ ~1 ~ 0.6 0.4 0.6 0 16', 'particle minecraft:dust{color:[0.4,0.66,1.0],scale:0.8} ~ ~1 ~ 0.5 0.4 0.5 0 8',
              'particle minecraft:dust{color:[1.0,0.6,0.25],scale:0.8} ~ ~1 ~ 0.5 0.4 0.5 0 6']
    P235.melee(G, X, 5, 2.4, ['particle minecraft:block{block_state:"minecraft:pale_moss_block"} ~ ~1 ~ 0.2 0.3 0.2 0 10'], 'minecraft:block.moss.hit')
    fn(f'{pfx}/crowd', X.hit(3) + [f'execute as @e[{foe},distance=..4.5] at @s run function bm:{pfx}/spored', 'particle minecraft:spore_blossom_air ~ ~1 ~ 1.5 0.6 1.5 0 50',
                                   'playsound minecraft:block.spore_blossom.break neutral @a[distance=..16] ~ ~ ~ 1 1.2'] + X.end)
    fn(f'{pfx}/spored', [f'function bm:{pfx}/hurt', 'effect give @s minecraft:poison 3 0', 'effect give @s minecraft:slowness 4 1'] + spores)
    fn(f'{pfx}/charged', X.hit(8) + [f'execute as @e[{foe},distance=..7] at @s run function bm:{pfx}/rooted', 'playsound minecraft:block.rooted_dirt.break neutral @a[distance=..16] ~ ~ ~ 1 0.6'] + X.end)
    fn(f'{pfx}/rooted', [f'function bm:{pfx}/hurt', 'effect give @s minecraft:slowness 5 4', 'effect give @s minecraft:weakness 4 0',
                         'particle minecraft:block{block_state:"minecraft:pale_oak_log"} ~ ~0.3 ~ 0.4 0.4 0.4 0 30', 'particle minecraft:block{block_state:"minecraft:pale_hanging_moss"} ~ ~0.6 ~ 0.3 0.6 0.3 0 16'])
    fn(f'{pfx}/support', ['execute on owner if entity @s[distance=..16] at @s run function bm:p236p/heal_you'])
    fn('p236p/heal_you', ['effect give @s minecraft:regeneration 6 1 true', 'scoreboard players operation #me bm.pid = @s bm.pid',
                          *[f'execute as @e[type=minecraft:{t},distance=..12] if score @s bm.pid = #me bm.pid run effect give @s minecraft:regeneration 6 1 true' for t in ('wolf', 'cat')]] +
       spores[:2] + ['playsound minecraft:block.azalea_leaves.place player @s ~ ~ ~ 1 1.4'])
    fn(f'{pfx}/kind', ['execute on owner if entity @s[distance=..8] run function bm:p236p/bloom_you'])
    fn('p236p/bloom_you', ['effect give @s minecraft:saturation 1 2 true', 'effect give @s minecraft:regeneration 10 0 true'] + spores +
       ['playsound minecraft:block.spore_blossom.place player @s ~ ~ ~ 1 1.2'])
    return lines


def generate(G):
    fn, wjson, tellraw, title = G.fn, G.wjson, G.tellraw, G.title
    fn('p236l/holy_q', [f'execute if items entity @s armor.* {ANGEL} run return 1', f'execute if items entity @s weapon.* {ANGEL} run return 1', 'return 0'])
    wjson('bm/predicate/p236/day_sky.json', {'condition': 'minecraft:all_of', 'terms': [
        {'condition': 'minecraft:time_check', 'clock': 'minecraft:overworld', 'value': {'min': 0, 'max': 12000}, 'period': 24000},
        {'condition': 'minecraft:location_check', 'offsetY': 1.6, 'predicate': {'can_see_sky': True}}]})
    wjson('bm/predicate/p236/pale_night.json', {'condition': 'minecraft:all_of', 'terms': [
        {'condition': 'minecraft:time_check', 'clock': 'minecraft:overworld', 'value': {'min': 13000, 'max': 23000}, 'period': 24000},
        {'condition': 'minecraft:location_check', 'predicate': {'biomes': 'minecraft:pale_garden'}}]})
    wjson('bm/predicate/p236/night.json', {'condition': 'minecraft:time_check', 'clock': 'minecraft:overworld', 'value': {'min': 13000, 'max': 23000}, 'period': 24000})

    def place(p):
        fn(f'{p}/enc/place', [f'execute if block ~ ~ ~ #bm:grap_pass if block ~ ~1 ~ #bm:grap_pass unless block ~ ~-1 ~ #bm:grap_pass run return run function bm:{p}/enc/step',
                              f'execute positioned ~ ~1 ~ if block ~ ~ ~ #bm:grap_pass if block ~ ~1 ~ #bm:grap_pass run function bm:{p}/enc/step'])

    # ---- THE LIGHTBRINGER (3.0p, the owner: "she should always appear once for each player in the overworld, once hard mode is
    #      activated"). Two ways, and only two (the old ones - by day in the open wearing something holy, now and then; the
    #      Sovereign's Summons sending her down - are gone; whoever has her keeps her):
    #  THE FIRST MEETING (once per player, bm.lhcross): hard mode, in the Overworld, by day under the open sky (p236/day_sky, at
    #   you), the first Golden Cross you set down (phase181's cross/set - P181.CROSS_SET) - she comes down beside you (DESCENT,
    #   show_light) and joins you: her feather, bm:met/lightbringer, the story advancement. Whoever met her before this is only
    #   marked (no second feather). Not the Sovereign's reckoning (bm.dfin) - she comes whether or not it has fallen.
    #  HER DOLL BY A CROSS (the feather lost): Cecil's Lightbringer Doll set down within DOLL_R of a Golden Cross brings her down
    #   the same way, with a new feather - only if you have met her (bm:met/lightbringer), her feather is nowhere about you (not on
    #   your Partner Wheel; not in your inventory, off hand, cursor, ender chest or a bag on you - as Pearlman's card) and it is
    #   hard mode. Otherwise a gentle word, and nothing. The doll stays set down (sneak + punch picks it up, as every doll).
    def e_light(G, X):
        import phase179 as P179, phase181 as P181
        lsay = lambda txt: title('@s', 'actionbar', [T('The Lightbringer: ', HOLY, bold=True), T(txt, '#fff4d0')])
        hint = lambda txt: title('@s', 'actionbar', T(txt, '#fff4d0', italic=True))
        feather = X.holds('herald_feather')
        met = 'entity @s[advancements={bm:met/lightbringer=true}]'
        G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.lhwho dummy']
        G.OBJECTIVES.append('bm.lhwho')
        # (the cross set down - as you, at it)
        P181.CROSS_SET.append('execute if entity @s[type=minecraft:player] run function bm:p236l/cross/placed')
        fn('p236l/cross/placed', ['execute unless score #hard bm.cfg matches 1 run return 0', 'execute if entity @s[tag=bm.lhcross] run return 0',
                                  'execute unless dimension minecraft:overworld run return 0',
                                  f'execute if {met} run return run tag @s add bm.lhcross', 'execute if entity @s[tag=bm.lhmet] run return run tag @s add bm.lhcross',
                                  'execute at @s unless predicate bm:p236/day_sky run return 0',
                                  'execute if entity @e[type=minecraft:interaction,tag=bm.lhenc,distance=..64] run return 0',
                                  'scoreboard players set #lre bm.rng 0', 'execute at @s run function bm:p236l/descent/find'])
        # (her doll set down - as you, at it: phase141's doll spawn)
        G.FUNCS['p141/doll_lightbringer/spawn'].append('execute if entity @s[type=minecraft:player] run function bm:p236l/doll/placed')
        fn('p236l/doll/placed', [f'execute unless entity @e[type=minecraft:marker,tag=bm.gcm,distance=..{DOLL_R}] run return 0',
                                 'execute unless score #hard bm.cfg matches 1 run return run ' + hint('The little doll\'s halo flickers by the cross, and dims. The herald is not sent yet - not until the Dread rises.'),
                                 f'execute unless {met} run return run ' + hint('Only a doll, for now. You have never met the herald it was made after.'),
                                 'execute if function bm:p236l/doll/has run return run ' + hint('The doll\'s halo glows warmly by the cross - you still have the herald\'s feather (on your wheel, or about you).'),
                                 'execute if entity @e[type=minecraft:interaction,tag=bm.lhenc,distance=..64] run return run ' + hint('The light is already gathering, close by.'),
                                 'scoreboard players set #lre bm.rng 1',
                                 'execute at @s unless function bm:p236l/descent/find run return run ' + hint('The light gathers over the doll, and has nowhere to come down. Make a little room about you.')])
        slot = list(P179.SLOTS).index('lightbringer')
        bag = '*[minecraft:container~{items:{contains:[{predicates:{"minecraft:custom_data":{bm:"herald_feather"}}}]}}]'
        fn('p236l/doll/has', [f'execute if score @s bm.pw{slot} matches 1 run return 1',          # (on the Partner Wheel - carried or not)
                              f'execute if items entity @s container.* {feather} run return 1', f'execute if items entity @s weapon.offhand {feather} run return 1',
                              f'execute if items entity @s player.cursor {feather} run return 1', f'execute if items entity @s enderchest.* {feather} run return 1',
                              f'execute if items entity @s container.* {bag} run return 1', 'return 0'])
        # (where she comes down: in front of you, beside you, behind you, or where you stand - feet and head clear, ground below,
        #  never on a doll or a cross)
        fn('p236l/descent/find', [f'execute rotated ~ 0 positioned {p} if function bm:p236l/descent/spot run return 1' for p in ('^ ^ ^2.5', '^1.6 ^ ^1.2', '^-1.6 ^ ^1.2', '^ ^ ^-2')] +
           ['execute if function bm:p236l/descent/spot run return 1', 'return fail'])
        clear = 'if block ~ ~ ~ #bm:grap_pass if block ~ ~1 ~ #bm:grap_pass if block ~ ~2 ~ #bm:grap_pass unless block ~ ~-1 ~ #bm:grap_pass'
        fn('p236l/descent/spot', ['execute if entity @e[type=minecraft:interaction,tag=bm.p45hit,distance=..0.9] run return fail',
                                  'execute if entity @e[type=minecraft:interaction,tag=bm.gci,distance=..0.9] run return fail',
                                  f'execute {clear} run return run function bm:p236l/descent/go',
                                  f'execute positioned ~ ~1 ~ {clear} run return run function bm:p236l/descent/go', 'return fail'])
        fn('p236l/descent/go', ['execute unless score @s bm.pid matches 1.. run function bm:p21/pid', 'scoreboard players operation #lw bm.rng = @s bm.pid',
                                'function bm:p236l/enc/spawn',
                                'execute as @e[type=minecraft:interaction,tag=bm.lhenc,distance=..0.6,sort=nearest,limit=1] run function bm:p236l/descent/mark',
                                'execute if score #lre bm.rng matches 0 run ' + X.tellraw('@s', [T('High over your cross the air brightens - a soft puff of sparkles and light, like breath on a cold morning. ', '#fff4d0', italic=True),
                                                                                                 T('Something is coming down through it, slowly, on open wings.', 'gray', italic=True)]),
                                'execute if score #lre bm.rng matches 1 run ' + X.tellraw('@s', [T('Over the little doll and the cross the air brightens, softly, like a held breath. ', '#fff4d0', italic=True),
                                                                                                 T('The herald is coming down to you again.', 'gray', italic=True)]),
                                'return 1'])
        fn('p236l/descent/mark', ['scoreboard players operation @s bm.lhwho = #lw bm.rng', 'tag @s add bm.lhgo', 'execute if score #lre bm.rng matches 1 run tag @s add bm.lhre'])
        # (the show over - she has come down - she greets the one she came for, and joins them, where she stands)
        G.FUNCS['tick'].append(f'execute as @e[type=minecraft:interaction,tag=bm.lhgo] unless score @s {X.S("sh")} matches 1.. at @s run function bm:p236l/descent/greet')
        fn('p236l/descent/greet', ['tag @s remove bm.lhgo', 'tag @s add bm.lhhere', 'scoreboard players operation #lw bm.rng = @s bm.lhwho',
                                   'execute as @a if score @s bm.pid = #lw bm.rng at @s run function bm:p236l/descent/join', 'tag @s remove bm.lhhere'])
        joined = G.FUNCS['p236l/enc/joined']
        gone = f'execute as {X.here} at @s run function bm:p236l/enc/gone'
        summ = 'at @s run function bm:p236l/summon'
        assert gone in joined and sum(summ in l for l in joined) == 1, joined
        tail = [l.replace(summ, f'at {X.here} run function bm:p236l/summon_here') for l in joined if l != gone]
        fn('p236l/descent/join', [f'execute if items entity @s container.* {feather} run return run function bm:p236l/descent/already',
                                  'execute if entity @e[type=minecraft:interaction,tag=bm.lhhere,tag=bm.lhre] run ' + X.tellraw('@s', [T('"You lost my feather? It is no matter. I never left you, not truly." ', '#fff4d0', italic=True),
                                                                                                    T('She plucks another feather from her wing, its tip still glowing, and puts it in your hand.', 'gray', italic=True)]),
                                  'execute unless entity @e[type=minecraft:interaction,tag=bm.lhhere,tag=bm.lhre] run ' + X.tellraw('@s', [T('"Peace, child of the light. I saw your cross shining from very far away - the Dread is rising, and you will not face it alone." ', '#fff4d0', italic=True),
                                                                                                        T('She plucks a feather from her wing, its tip still glowing, and puts it in your hand.', 'gray', italic=True)]),
                                  'tag @s add bm.lhcross', 'advancement grant @s only bm:met/lightbringer'] + tail +
           [f'execute as {X.here} at @s run function bm:p236l/descent/vanish'])
        fn('p236l/descent/already', [lsay('"I am already with you, child of the light."'), f'execute as {X.here} at @s run function bm:p236l/descent/vanish'])
        # (the descended rig gives way to her, where she stands: no poof - a soft light)
        fn('p236l/descent/vanish', [f'kill @e[type=minecraft:item_display,tag=bm.lhencp,distance=..8]', f'kill @e[tag={X.prop},distance=..16]',
                                    'particle minecraft:end_rod ~ ~1 ~ 0.4 0.8 0.4 0.03 20', 'particle minecraft:glow ~ ~1 ~ 0.4 0.6 0.4 0 6', 'kill @s'])
        # (an admin's meet - /function bm:admin/lightbringer_meet - comes down the same way, and waits to be spoken to)
        fn('p236l/enc/talk', [f'execute if items entity @s container.* {feather} run return run ' + lsay('"I am already with you, child of the light."'),
                              'execute unless score #hard bm.cfg matches 1 run return run ' + lsay('"Not yet. Not until the Dread rises."'),
                              'function bm:p236l/enc/recruit'])
        fn('p236l/enc/recruit', [f'execute as {X.here} at @s run particle minecraft:end_rod ~ ~1.5 ~ 0.5 0.8 0.5 0.05 40', 'playsound minecraft:block.amethyst_block.resonate player @s ~ ~ ~ 1 1.2',
                                 X.tellraw('@s', [T('"The Divine One sees you. The Dread is rising - you will not face it alone." ', '#fff4d0', italic=True),
                                                  T('She plucks a feather from her wing, its tip still glowing, and puts it in your hand.', 'gray', italic=True)]),
                                 'advancement grant @s only bm:met/lightbringer', 'tag @s add bm.lhcross', 'function bm:p236l/enc/joined'])
        # (3.0) SHE OR HE: the first time she's met (any way: the cross, an admin's meet - the herald
        # stands there already in the form chosen - or the feather got some other way and first used) it's 50/50 which, kept on
        # the player (bm.lhform: 0 she, 1 he; the menu's Form button switches it). Whoever had her before this keeps her.
        fn('p236l/form_roll', ['execute if score @s bm.lhform matches 0..1 run return 0',
                               'execute if entity @s[tag=bm.lhmet] run return run scoreboard players set @s bm.lhform 0',
                               f'execute if items entity @s container.* {X.holds("herald_feather")} run return run scoreboard players set @s bm.lhform 0',
                               'execute store result score @s bm.lhform run random value 0..1'])
        fn('p236l/enc/look', ['function bm:p236l/form_roll', 'execute unless score @s bm.lhform matches 1 run return 0'] +
           [f'execute as {X.psel(p)} run data modify entity @s item.components."minecraft:item_model" set value "bm:{LA.PREFIX}{p}{LA.MALE}"' for p in LA.PARTS])
    # ---- THE PALE DRYAD: a Pale Garden, at night - a mushroom wins her over
    def e_dryad(G, X):
        X.second.append('execute as @a[tag=!bm.pymet,gamemode=!spectator] at @s if dimension minecraft:overworld if predicate bm:p236/pale_night run function bm:p236p/enc/check')
        fn('p236p/enc/check', ['execute store result score #r bm.rng run random value 1..150', 'execute unless score #r bm.rng matches 1 run return 0',
                               'execute if entity @e[type=minecraft:interaction,tag=bm.pyenc,distance=..64] run return 0',
                               # (3.1a: along the ground, not along your look - looking down, ^ ^ ^4 was in the moss; the first spot with room
                               #  for her over solid ground, as Bloo's)
                               ] + [f'execute rotated ~ 0 positioned ^ ^{dy} ^{d} align xyz positioned ~0.5 ~ ~0.5 if block ~ ~ ~ #bm:grap_pass '
                                    f'if block ~ ~1 ~ #bm:grap_pass unless block ~ ~-1 ~ #bm:grap_pass run return run function bm:p236p/enc/step'
                                    for d in (4, 3, 5, 2) for dy in (0, 1, -1, 2, -2)])
        place('p236p')
        fn('p236p/enc/step', ['function bm:p236p/enc/spawn', 'particle minecraft:spore_blossom_air ~ ~1 ~ 1 0.6 1 0 40',
                              'playsound minecraft:block.creaking_heart.idle neutral @a[distance=..24] ~ ~ ~ 0.6 1.6',
                              X.tellraw('@a[tag=!bm.pymet,distance=..16]', [T('Something glows in the pale moss - blue, and orange. ', '#d8ecff', italic=True),
                                                                             T('A little girl with a mushroom for a hat sits up, rubs her eyes, and waves at you.', 'gray', italic=True)])])
        dsay = lambda txt: title('@s', 'actionbar', [T('The Pale Dryad: ', '#6aa8f0', bold=True), T(txt, '#d8ecff')])
        fn('p236p/enc/talk', [f'execute if items entity @s container.* {X.holds("dryad_cap")} run return run ' + dsay('"You\'ve got my mushroom! That means we\'re friends!"')] +
           [f'execute if items entity @s weapon.mainhand {m} run return run function bm:p236p/enc/recruit' for m in ('minecraft:red_mushroom', 'minecraft:brown_mushroom')] +
           [dsay('"Do you have a mushroom? I like mushrooms. They\'re my friends."')])
        fn('p236p/enc/recruit', ['item modify entity @s weapon.mainhand {function:"minecraft:set_count",count:-1,add:true}',
                                 f'execute as {X.here} at @s run particle minecraft:spore_blossom_air ~ ~1 ~ 0.6 0.6 0.6 0 30', 'playsound minecraft:block.moss.place player @s ~ ~ ~ 1 1.4',
                                 X.tellraw('@s', [T('She holds the mushroom up to her cheek, very pleased - and it starts to glow, blue, with orange spots. ', '#d8ecff', italic=True),
                                                  T('She gives it back to you. "Now it\'s ours. Call me with it!"', 'gray', italic=True)]),
                                 'function bm:p236p/enc/joined'])
    RP.build(Lightbringer, G, _light, e_light)
    RP.build(Dryad, G, _dryad, e_dryad)
    G.FUNCS['admin/lightbringer'].insert(0, 'function bm:p236l/form_roll')          # (3.0: handed the feather - or first calling her - she or he)
    G.FUNCS['p236l/summon_here'].insert(0, 'function bm:p236l/form_roll')
    # ---- HOLY FAVOUR (the Lightbringer): wearing something holy beside her, you heal, and she beams
    G.FUNCS['loop/second'] += ['execute as @e[type=minecraft:wolf,tag=bm.lhpet,tag=!bm.ffpet] at @s run function bm:p236l/sec']
    fn('p236l/sec', ['scoreboard players set #hf bm.rng 0', 'execute on owner if entity @s[distance=..16] if function bm:p236l/holy_q run scoreboard players set #hf bm.rng 1',
                     'execute if score #hf bm.rng matches 0 run return 0', 'execute on owner run effect give @s minecraft:regeneration 3 0 true',
                     'particle minecraft:dust{color:[1.0,0.86,0.42],scale:0.8} ~ ~2.1 ~ 0.3 0.1 0.3 0 3', 'particle minecraft:end_rod ~ ~1.4 ~ 0.4 0.6 0.4 0.005 1',
                     'execute on owner unless entity @s[tag=bm.lhseen] run function bm:p236l/noticed',
                     'execute store result score #r bm.rng run random value 1..30', 'execute if score #r bm.rng matches 1 run function bm:p236l/beam'])
    fn('p236l/noticed', ['tag @s add bm.lhseen', tellraw('@s', [T('The Lightbringer: ', HOLY, bold=True), T('"Oh - you wear the light! It suits you. Stay near me."', '#fff4d0')])])
    fn('p236l/beam', FX.face_cmd('lightbringer', 'happy', 40) +
       ['execute on owner if entity @s[tag=!bm.hush] run ' + title('@s', 'actionbar', [T('The Lightbringer: ', HOLY, bold=True), T('(she beams at your holy raiment)', '#fff4d0')])])
    # (3.0p: the final reckoning's mark, bm.dfin - phase238 - no longer keeps her away: admin/reckoned and unreckoned are gone)
    # ---- (3.0) THE LIGHTBRINGER SHINES IN THE DARK: by night, out of the Overworld or under a roof she glows all over (every
    #      part at full brightness, both forms); by day under the open sky she's lit by the world again
    wjson('bm/predicate/p236/daylit.json', {'condition': 'minecraft:all_of', 'terms': [
        {'condition': 'minecraft:inverted', 'term': {'condition': 'minecraft:time_check', 'clock': 'minecraft:overworld', 'value': {'min': 13000, 'max': 23000}, 'period': 24000}},
        {'condition': 'minecraft:location_check', 'offsetY': 1.0, 'predicate': {'can_see_sky': True, 'dimension': 'minecraft:overworld'}}]})
    G.FUNCS['loop/second'] += ['execute as @e[type=minecraft:wolf,tag=bm.lhpet,tag=!bm.ffpet] at @s run function bm:p236l/shine']
    fn('p236l/shine', ['scoreboard players operation #me bm.pid = @s bm.pid',
                       'execute unless predicate bm:p236/daylit as @e[type=minecraft:item_display,tag=bm.lhp,tag=!bm.lhglow,distance=..8] if score @s bm.pid = #me bm.pid run function bm:p236l/shine_on',
                       'execute if predicate bm:p236/daylit as @e[type=minecraft:item_display,tag=bm.lhglow,distance=..8] if score @s bm.pid = #me bm.pid run function bm:p236l/shine_off'])
    fn('p236l/shine_on', ['tag @s add bm.lhglow', 'data merge entity @s[type=minecraft:item_display] {brightness:{block:15,sky:15}}'])
    fn('p236l/shine_off', ['tag @s remove bm.lhglow', 'data remove entity @s brightness'])
    # ---- NIGHT GLOW (the Pale Dryad): blue and orange, soft, round her mushrooms by night
    G.FUNCS['loop/second'] += ['execute as @e[type=minecraft:wolf,tag=bm.pypet,tag=!bm.ffpet] at @s if predicate bm:p236/night run function bm:p236p/glow']
    fn('p236p/glow', ['particle minecraft:dust{color:[0.4,0.66,1.0],scale:0.6} ~ ~0.9 ~ 0.3 0.35 0.3 0 2', 'particle minecraft:dust{color:[1.0,0.6,0.25],scale:0.5} ~ ~0.7 ~ 0.3 0.3 0.3 0 1',
                      'particle minecraft:glow ~ ~0.8 ~ 0.25 0.3 0.25 0 1'])
    print('3.0a: the Lightbringer\'s elemental forms - %d dress lines (Ethereal / Wraithfire, on her or on him)' % elements(G))
    ophanim_form(G)
    # ---- (3.0) SHE OR HE: every line of the Lightbringer's own that says she / her gets a twin for him, picked by the form
    print('3.0: the Lightbringer, he - %d lines given his words' % gender_split(G))


# ====================================================================== (3.0a) the Lightbringer's elemental forms
# (the owner: "an ETHEREAL form and a WRAITHFIRE form - like Emma's and Cecil's"). As Cecil and Emma are given theirs: RIGHT-CLICK
# HER (your own herald, out with you) holding an ETHEREAL GEM or a WRAITHFIRE HEART - one is taken from your hand (not in
# creative), she KEEPS it (bm.lheg / bm.lhwh on you: 1) and takes its form at once (bm.lhel: 0 her own light, 1 Ethereal, 2
# Wraithfire). She can hold both. Handed one she already holds: nothing is taken - she just takes that form. Her menu's ELEMENT
# (MENU+6) steps her own light -> Ethereal -> Wraithfire -> her own light, past a form she has nothing for; GIVE BACK THE GEM &
# HEART (MENU+7) hands back whatever she holds (never lost - as Emma's heart) and she's her own light again. (Not sneak +
# right-click empty-handed, as Cecil's: on her that sits her down.)
# THE LOOK: lightbringer_art's element twins - a second suffix after the gender's (_e / _w; lb_<part>[_m]<el>), put on by her
# dress function after rigpet's FORM lines and before the wardrobe's '_c<k>' (which rides on whatever she wears): every pose,
# face, the Ophanim (it only shrinks and restores the same parts), the night glow and every look work in all six combinations;
# kept on you, so recalled, fainted, logged out - she comes back in it. (rigpet's FORM has one axis; the element is the second,
# composed here - rigpet is unchanged.)
# WHAT IT DOES: ETHEREAL - her smite (and the Ophanim's light) strikes 3 harder, a prismatic flash; WRAITHFIRE - what she smites
# burns (soul fire), and beside her (16) fire can't touch you. Both: a soft trail of their light about her.
EL = {1: ('ethereal_gem', 'Ethereal Gem', 'ETHEREAL FORM', '#e8d8ff', LA.ETHEREAL, 'bm.lheg'),
      2: ('wraithfire_heart', 'Wraithfire Heart', 'WRAITHFIRE FORM', '#5ae0ff', LA.WRAITH, 'bm.lhwh')}
EL_SAY = {0: '"As I was - the plain light of dawn."', 1: '"Starlight, all the way through. Do you see how it shines?"',
          2: '"Cold fire, gentle as a candle. It burns only what is hollow."'}
for _iid, _line in (('ethereal_gem', "The Lightbringer: the herald's Ethereal Form."), ('wraithfire_heart', "The Lightbringer: the herald's Wraithfire Form.")):
    if _iid in ITEMS:                                # (at import, before any trade or loot table is built from it - as phase127 does)
        ITEMS[_iid]['comps']['minecraft:lore'].insert(-1, T(_line, HOLY))


def elements(G):
    """(after RP.build) her elemental forms: the dress lines, the click, the menu's Element / Give back, what they do. -> dress lines"""
    fn, title, tellraw = G.fn, G.title, G.tellraw
    C = Lightbringer
    objs = ['bm.lhel', 'bm.lheg', 'bm.lhwh', 'bm.lhpw']
    G.FUNCS['load'][-1:-1] = [f'scoreboard objectives add {o} dummy' for o in objs]
    G.OBJECTIVES += objs
    csay = lambda txt: title('@s', 'actionbar', [T('The Lightbringer: ', HOLY, bold=True), T(txt, '#fff4d0')])
    holds = lambda i: f'*[minecraft:custom_data~{{bm:"{i}"}}]'
    psel = lambda p: f'@e[type=minecraft:item_display,tag=bm.{C.ab}sel,tag=bm.{C.ab}p_{p}]'
    sel_pet = f'execute as @e[type=minecraft:wolf,tag=bm.{C.ab}pet] if score @s bm.pid = #me bm.pid'
    # ---- the look: after rigpet's FORM lines (#fm: 0 she, 1 he), the element's twin of every part (#lel from her owner)
    d = G.FUNCS[f'{C.pfx}/dress']
    assert any(l.startswith('execute as @a if score @s bm.pid = #me bm.pid run scoreboard players operation #fm bm.rng') for l in d), d[:2]
    k = d.index('scoreboard players set #wk bm.rng 0')
    d[k:k] = ['scoreboard players set #lel bm.rng 0', 'execute as @a if score @s bm.pid = #me bm.pid run scoreboard players operation #lel bm.rng = @s bm.lhel'] + \
             [f'execute if score #lel bm.rng matches {n} if score #fm bm.rng matches {fm} run function bm:p236l/el/dress_{n}{g}' for n in EL for fm, g in ((0, ''), (1, LA.MALE))]
    n_lines = 0
    for n, (_i, _nm, _f, _c, sfx, _o) in EL.items():
        for g in ('', LA.MALE):
            fn(f'p236l/el/dress_{n}{g}', [f'execute as {psel(p)} run data modify entity @s item.components."minecraft:item_model" set value "bm:{LA.PREFIX}{p}{g}{sfx}"' for p in LA.PARTS])
            n_lines += len(LA.PARTS)
    # ---- (as her owner) she takes the form: her word, her parts redressed - wherever she is
    for n in (0, 1, 2):
        fn(f'p236l/el/to{n}', [f'scoreboard players set @s bm.lhel {n}', csay(EL_SAY[n]), 'scoreboard players operation #me bm.pid = @s bm.pid',
                               f'{sel_pet} at @s run function bm:p236l/el/redress'])
    fn('p236l/el/redress', ['scoreboard players operation #me bm.pid = @s bm.pid',
                            f'execute as @e[type=minecraft:item_display,tag=bm.{C.ab}p_pet,tag=!bm.{C.ab}fade] if score @s bm.pid = #me bm.pid run tag @s add bm.{C.ab}sel',
                            f'function bm:{C.pfx}/dress', f'tag @e[tag=bm.{C.ab}sel] remove bm.{C.ab}sel', 'function bm:p236l/el/q',
                            'execute if score #lhx bm.rng matches 0 run particle minecraft:end_rod ~ ~1 ~ 0.4 0.8 0.4 0.05 24',
                            'execute if score #lhx bm.rng matches 1 run function bm:p236l/el/fx1', 'execute if score #lhx bm.rng matches 2 run function bm:p236l/el/fx2',
                            'playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..16] ~ ~ ~ 1 1.4'])
    fn('p236l/el/fx1', ['particle minecraft:end_rod ~ ~1.2 ~ 0.5 0.9 0.5 0.08 40', 'particle minecraft:dust{color:[0.92,0.85,1.0],scale:1.6} ~ ~1.2 ~ 0.5 0.9 0.5 0 30',
                        'particle minecraft:flash{color:[1.0,0.95,1.0,1.0]} ~ ~1.2 ~ 0 0 0 0 1', 'playsound minecraft:block.beacon.power_select neutral @a[distance=..16] ~ ~ ~ 0.8 1.6'])
    fn('p236l/el/fx2', ['particle minecraft:soul_fire_flame ~ ~1.2 ~ 0.4 0.8 0.4 0.06 50', 'particle minecraft:soul ~ ~1.4 ~ 0.3 0.6 0.3 0.03 12',
                        'particle minecraft:flash{color:[0.43,0.94,1.0,1.0]} ~ ~1.2 ~ 0 0 0 0 1', 'playsound minecraft:particle.soul_escape neutral @a[distance=..16] ~ ~ ~ 2 1.2'])
    # (as her host) #lhx: her owner's element
    fn('p236l/el/q', ['scoreboard players set #lhx bm.rng 0', 'execute on owner run scoreboard players operation #lhx bm.rng = @s bm.lhel'])
    # ---- RIGHT-CLICK HER holding the gem or the heart (her click box's who - as you, after "not yours"; before the sit)
    who = G.FUNCS[f'{C.pfx}/who']
    k = next(i for i, l in enumerate(who) if 'bm.pid = #me bm.pid run return run' in l)
    who[k + 1:k + 1] = [f'execute if items entity @s weapon.mainhand {holds(it)} run return run function bm:p236l/el/give{n}' for n, (it, *_r) in EL.items()]
    for n, (it, nm, form, col, _sfx, obj) in EL.items():
        fn(f'p236l/el/give{n}', [f'execute if score @s {obj} matches 1 if score @s bm.lhel matches {n} run return run ' + csay('"I hold it already - and I wear it. Keep yours."'),
                                 f'execute if score @s {obj} matches 1 run return run function bm:p236l/el/to{n}',
                                 f'scoreboard players set @s {obj} 1',
                                 f'execute unless entity @s[gamemode=creative] run item modify entity @s weapon.mainhand {{function:"minecraft:set_count",count:-1,add:true}}',
                                 tellraw('@s', G.PREFIX + [T(f'The Lightbringer keeps the {nm}. ', col, bold=True), T(form, 'white', bold=True),
                                                           T(" - she can take it whenever you like: Element in her menu (sneak + use the feather) switches her form; "
                                                             'she gives it back there too.', 'gray')]),
                                 f'function bm:p236l/el/to{n}'])
    # ---- her menu: ELEMENT (her own light -> Ethereal -> Wraithfire, past a form she holds nothing for) and GIVE BACK
    show = [f'{sel_pet} run tag @s add bm.{C.ab}sel2', f'function bm:{C.pfx}/menu', f'tag @e[tag=bm.{C.ab}sel2] remove bm.{C.ab}sel2']
    fn('p236l/el/cycle', ['execute unless score @s bm.lhel matches 0..2 run scoreboard players set @s bm.lhel 0',
                          'scoreboard players operation #me bm.pid = @s bm.pid',
                          'execute unless score @s bm.lheg matches 1 unless score @s bm.lhwh matches 1 run return run function bm:p236l/el/none',
                          'scoreboard players operation #n bm.rng = @s bm.lhel', 'scoreboard players add #n bm.rng 1',
                          'execute if score #n bm.rng matches 1 unless score @s bm.lheg matches 1 run scoreboard players set #n bm.rng 2',
                          'execute if score #n bm.rng matches 2 unless score @s bm.lhwh matches 1 run scoreboard players set #n bm.rng 3',
                          'execute if score #n bm.rng matches 3.. run scoreboard players set #n bm.rng 0',
                          'execute if score #n bm.rng matches 0 run function bm:p236l/el/to0', 'execute if score #n bm.rng matches 1 run function bm:p236l/el/to1',
                          'execute if score #n bm.rng matches 2 run function bm:p236l/el/to2'] + show)
    fn('p236l/el/none', [csay('"Bring me an Ethereal Gem, or a Wraithfire Heart - put it in my hand, and I will wear its light."')] + show)
    fn('p236l/el/take', ['scoreboard players operation #me bm.pid = @s bm.pid',
                         'execute unless score @s bm.lheg matches 1 unless score @s bm.lhwh matches 1 run return run function bm:p236l/el/none',
                         'execute if score @s bm.lheg matches 1 run loot give @s loot bm:items/ethereal_gem',
                         'execute if score @s bm.lhwh matches 1 run loot give @s loot bm:items/wraithfire_heart',
                         'scoreboard players set @s bm.lheg 0', 'scoreboard players set @s bm.lhwh 0', 'scoreboard players set @s bm.lhel 0',
                         'playsound minecraft:entity.item.pickup player @s ~ ~ ~ 0.8 0.9', f'{sel_pet} at @s run function bm:p236l/el/redress',
                         csay('"Here - keep them safe. Their light was only lent to me."')] + show)
    # ---- what the forms do: Ethereal - her smite (and the Ophanim's light) +3; Wraithfire - what she smites burns, and beside her
    #      fire can't touch you
    for name in [f'{C.pfx}/ranged', f'{C.pfx}/crowd', f'{C.pfx}/crowd2', f'{C.pfx}/crowd3']:
        L = G.FUNCS[name]
        k = next(i for i, l in enumerate(L) if l.startswith('scoreboard players set #pd bm.rng')) + 1
        L[k:k] = ['function bm:p236l/el/qp', 'execute if score #lhx bm.rng matches 1 run scoreboard players add #pd bm.rng 3']
    # (3.4l, the owner: the form off, she "still keeps the attack buffs" - #lhx by the form she last wore while she still holds it
    #  (bm.lhpw), shown or not; the look and its shimmer by what shows)
    fn('p236l/el/qp', ['function bm:p236l/el/q', 'execute unless score #lhx bm.rng matches 0 run return 0',
                       'execute on owner if score @s bm.lhpw matches 1 if score @s bm.lheg matches 1 run scoreboard players set #lhx bm.rng 1',
                       'execute on owner if score @s bm.lhpw matches 2 if score @s bm.lhwh matches 1 run scoreboard players set #lhx bm.rng 2'])
    G.FUNCS['p236l/el/to1'].insert(0, 'scoreboard players set @s bm.lhpw 1')
    G.FUNCS['p236l/el/to2'].insert(0, 'scoreboard players set @s bm.lhpw 2')
    G.FUNCS[f'{C.pfx}/smitten'] += ['execute if score #lhx bm.rng matches 1 run particle minecraft:end_rod ~ ~1.2 ~ 0.3 0.5 0.3 0.12 12',
                                    'execute if score #lhx bm.rng matches 2 run function bm:p236l/el/sear']
    fn('p236l/el/sear', ['data modify entity @s Fire set value 100s', 'particle minecraft:soul_fire_flame ~ ~0.8 ~ 0.3 0.5 0.3 0.03 16'])
    G.FUNCS['p236l/sec'][0:0] = ['function bm:p236l/el/aura']
    fn('p236l/el/aura', ['function bm:p236l/el/q', 'execute if score #lhx bm.rng matches 0 run return 0',
                         'execute if score #lhx bm.rng matches 1 run particle minecraft:end_rod ~ ~1.3 ~ 0.35 0.6 0.35 0.01 2',
                         'execute if score #lhx bm.rng matches 1 run particle minecraft:dust{color:[0.92,0.85,1.0],scale:0.7} ~ ~1.3 ~ 0.4 0.6 0.4 0 2',
                         'execute if score #lhx bm.rng matches 2 run particle minecraft:soul_fire_flame ~ ~1.3 ~ 0.3 0.6 0.3 0.01 2',
                         'execute if score #lhx bm.rng matches 2 on owner if entity @s[distance=..16] run effect give @s minecraft:fire_resistance 3 0 true'])
    G.FUNCS['p236l/sec'][0:0] = ['function bm:p236l/el/fr']
    fn('p236l/el/fr', ['function bm:p236l/el/qp', 'execute unless score #lhx bm.rng matches 2 run return 0', 'function bm:p236l/el/q',
                       'execute if score #lhx bm.rng matches 2 run return 0',
                       'execute on owner if entity @s[distance=..16] run effect give @s minecraft:fire_resistance 3 0 true'])
    return n_lines


# ====================================================================== (3.0) the Lightbringer's words, for him
import re as _re
FEM = _re.compile(r'\b(she|her|hers|herself)\b', _re.I)
_TXT = _re.compile(r'text:"((?:[^"\\]|\\.)*)"')
_OBJ = {'home', 'to', 'and', 'in', 'on', 'with', 'over', 'from', 'back', 'again', 'up', 'down', 'out', 'a', 'an', 'the', 'is', 'was', 'as',
        'for', 'at', 'by', 'into', 'when', 'while', 'if', 'so', 'that', 'now', 'go', 'be', 'or', 'but', 'away', 'off', 'here', 'there', 'too'}


def he(t):
    """her words, said of him: she -> he, herself -> himself, hers -> his; her -> his before a noun ('her halo', 'her menu'), him
    otherwise ('call her over', 'Send her home', 'from her.')"""
    cap = lambda w, m: m.capitalize() if w[0].isupper() else m
    t = _re.sub(r'\b([Hh]erself)\b', lambda m: cap(m.group(1), 'himself'), t)
    t = _re.sub(r'\b([Hh]ers)\b', lambda m: cap(m.group(1), 'his'), t)
    t = _re.sub(r'\b([Ss]he)\b', lambda m: cap(m.group(1), 'he'), t)

    def her(m):
        rest = m.string[m.end():]
        nxt = _re.match(r"\s*([A-Za-z']*)", rest).group(1).lower()
        return cap(m.group(1), 'him' if (not rest[:1].isspace() or not nxt or nxt in _OBJ) else 'his')
    return _re.sub(r'\b([Hh]er)\b', her, t)


def gender_split(G, names=None):
    """each line of hers (the Lightbringer's functions: p236l/*, her wardrobe's 'wear it now', the admin's) whose words say she or her
    becomes two: his words when the form is his (#lhm, set by p236l/mk just before, from whoever runs it - the player, or her host's
    owner), hers otherwise. Run once, after she's built."""
    G.fn('p236l/mk', ['scoreboard players set #lhm bm.rng 0',
                      'execute if entity @s[type=minecraft:player] if score @s bm.lhform matches 1 run return run scoreboard players set #lhm bm.rng 1',
                      'execute if entity @s[type=minecraft:player] run return 0',
                      'execute on owner if score @s bm.lhform matches 1 run scoreboard players set #lhm bm.rng 1'])
    names = names or sorted(n for n in G.FUNCS if n.startswith('p236l/')) + ['p99/lightbringer_now', 'admin/lightbringer', 'admin/lightbringer_meet', 'p103/fol/wait_lightbringer']
    n = 0
    for name in names:
        out = []
        for l in G.FUNCS[name]:
            if not any(FEM.search(x) for x in _TXT.findall(l)):
                out.append(l); continue
            assert not l.startswith('$') and 'give ' not in l, (name, l)
            m = _TXT.sub(lambda mm: 'text:"' + he(mm.group(1)) + '"', l)
            assert not any(FEM.search(x) for x in _TXT.findall(m)), (name, m)
            when = lambda c, x: f'execute {c} {x[len("execute "):]}' if x.startswith('execute ') else f'execute {c} run {x}'
            out += ['function bm:p236l/mk', when('if score #lhm bm.rng matches 1', m), when('unless score #lhm bm.rng matches 1', l)]
            n += 1
        G.FUNCS[name] = out
    return n

# ====================================================================== (3.0d) THE OPHANIM, FOR GOOD
# (the owner: "Honor 3 adds a toggle to their menu to permanently enable Ophanim form" - and, corrected: not companion size, not
# hovering above her - SHE IS REPLACED by the Ophanim at its full size, OA.SCALE as in her charged move.) Her menu's OPHANIM FORM
# (MENU+10) - once Queen Ava has honoured her to rank III (bm.hn_lightbringer: the lowest of Vitality, Bulwark and Might at V) -
# switches it on and off, kept on you (bm.lhoph 1; recalled, fainted, logged out: she comes back as it). While it's on:
#   her rig stays, unseen (view_range 0 - so turning it off brings her back at once), and the wheel stands where she is: its centre
#   OPHF_Y up, so its lowest flames just clear the ground (ring_a's reach, 3.18 blocks at 2.2); its four rings turn on their own
#   axes for ever (a keyframe every 4 ticks from a 90-step table - storage bm:p236 ophk - each step under 60 deg, so every turn
#   interpolates the short way), it bobs gently (+-0.12, 9 s), and follows her (teleport_duration 3). It ignores her gender (the
#   art has one Ophanim) and her element (ophan_art has no Ethereal / Wraithfire twins: the plain wheel, always lit - it is light).
#   Sitting: it sinks a little and turns at half speed. Her SMITE comes from its centre (a ray of light to the foe); her charged
#   OPHANIM doesn't grow it - it FLARES: twice the spin, a burst of light, and the light falls three times as ever.
#   COMPANION SIZE (MENU+11; 3.0d's companion sizes, bm.lhcs 1): the wheel at OPHF_K of its size, hovering at OPHF_YS - small, over
#   where she walks; everything else the same.
# Off, sent home, fainted: the wheel goes (its own sweep, each second: no wheel without its host in this form).
OPHF_Y, OPHF_YS, OPHF_K, OPHF_N = 3.35, 1.9, 0.32, 90
OPHF_HIT, OPHF_HIT_S = (3.2, 5.4), (1.4, 2.9)       # (3.0k: the click box round the wheel - full (centre 3.35 up), and at companion size (1.9 up))


def ophanim_form(G):
    fn, title = G.fn, G.title
    C = Lightbringer
    S = lambda s: f'bm.{C.q}{s}'
    objs = ['bm.lhoph', 'bm.lhcs', 'bm.lhoi', 'bm.lhot']
    G.FUNCS['load'][-1:-1] = [f'scoreboard objectives add {o} dummy' for o in objs] + ['scoreboard players set #8 bm.rng 8', 'scoreboard players set #10 bm.rng 10', 'scoreboard players set #100 bm.rng 100',
                                                                                      f'scoreboard players set #{OPHF_N} bm.rng {OPHF_N}']
    G.OBJECTIVES += objs
    csay = lambda txt: title('@s', 'actionbar', [T('The Lightbringer: ', HOLY, bold=True), T(txt, '#fff4d0')])
    fsel = lambda p=None: '@e[type=minecraft:item_display,tag=bm.ophfs' + (f',tag=bm.ophf_{p}]' if p else ']')
    big, small = OA.SCALE, round(OA.SCALE * OPHF_K, 4)
    # (the table: every 4 ticks, each ring's turn - 90 steps, 360 ticks, every rate a whole number of turns - and the bob)
    rows = []
    for i in range(OPHF_N):
        t = 4 * i
        q = {p: _q(OA.SPIN_AXIS[p], OA.SPIN_RATE[p] * t) for p in OA.PARTS}
        rows.append('{' + ','.join(f'{p}:[{",".join(f"{float(v):.5f}f" for v in q[p])}]' for p in OA.PARTS) + f',b:{0.12 * math.sin(2 * math.pi * i / 45):.3f}d}}')
    G.FUNCS['load'][-1:-1] = ['data modify storage bm:p236 ophk set value [' + ','.join(rows) + ']']
    # ---- the toggles (as the player)
    fn('p236l/ophf/rank3', ['execute unless score @s bm.hn_lightbringer matches 0.. run return 0',
                            'scoreboard players operation #lv bm.rng = @s bm.hn_lightbringer', 'scoreboard players operation #lv bm.rng %= #10 bm.rng',
                            'scoreboard players operation #lb bm.rng = @s bm.hn_lightbringer', 'scoreboard players operation #lb bm.rng /= #10 bm.rng', 'scoreboard players operation #lb bm.rng %= #10 bm.rng',
                            'scoreboard players operation #lm bm.rng = @s bm.hn_lightbringer', 'scoreboard players operation #lm bm.rng /= #100 bm.rng', 'scoreboard players operation #lm bm.rng %= #10 bm.rng',
                            'scoreboard players operation #lv bm.rng < #lb bm.rng', 'scoreboard players operation #lv bm.rng < #lm bm.rng',
                            'execute if score #lv bm.rng matches 5.. run return 1', 'return 0'])
    fn('p236l/ophf/toggle', ['execute unless function bm:p236l/ophf/rank3 run return run ' + title('@s', 'actionbar', [T('"Not yet. My true form is not for every day." ', '#fff4d0', italic=True),
                                                                                                              T('(Honoured by Queen Ava to rank III, the herald may keep the Ophanim\'s form.)', 'gray')]),
                             'execute if score @s bm.lhoph matches 1 run return run function bm:p236l/ophf/toggle_off',
                             'scoreboard players set @s bm.lhoph 1', csay('"Be not afraid. This is what I am."'),
                             'playsound minecraft:block.beacon.activate player @s ~ ~ ~ 1 0.6'])
    fn('p236l/ophf/toggle_off', ['scoreboard players set @s bm.lhoph 0', csay('"As you knew me, then. The light wears a gentler face."'),
                                 'playsound minecraft:block.beacon.deactivate player @s ~ ~ ~ 1 1.2'])
    fn('p236l/ophf/size', ['execute if score @s bm.lhcs matches 1 run return run function bm:p236l/ophf/size_off', 'scoreboard players set @s bm.lhcs 1',
                           csay('"Smaller, then - a little wheel of light at your side."'),
                           'execute unless score @s bm.lhoph matches 1 run ' + G.tellraw('@s', [T('Companion size: on ', HOLY, bold=True), T('(for the Ophanim form)', 'gray')])])
    fn('p236l/ophf/size_off', ['scoreboard players set @s bm.lhcs 0', csay('"In all my glory, then."')])
    # ---- each tick, as her host (rigpet's tick: her parts tagged bm.lhsel; before they're untagged)
    k = len(G.FUNCS['p236l/tick']) - 2
    G.FUNCS['p236l/tick'][k:k] = ['scoreboard players set #lo bm.rng 0', 'execute on owner run scoreboard players operation #lo bm.rng = @s bm.lhoph',
                                  'execute if score #lo bm.rng matches 1 run function bm:p236l/ophf/on',
                                  'execute unless score #lo bm.rng matches 1 if entity @s[tag=bm.lhoph] run function bm:p236l/ophf/off']
    fn('p236l/ophf/on', ['tag @s add bm.lhoph',
                         'execute as @e[type=minecraft:item_display,tag=bm.ophf] if score @s bm.pid = #me bm.pid run tag @s add bm.ophfs',
                         'execute unless entity @e[type=minecraft:item_display,tag=bm.ophfs] run function bm:p236l/ophf/raise',
                         'execute as @e[type=minecraft:item_display,tag=bm.lhsel] run data modify entity @s view_range set value 0f',
                         'scoreboard players add @s bm.lhot 1',
                         # (its size: companion or full - the owner's bm.lhcs, carried on the host as bm.lhcz; changed: the wheel eases to it)
                         'scoreboard players set #lc bm.rng 0', 'execute on owner run scoreboard players operation #lc bm.rng = @s bm.lhcs',
                         'execute if score #lc bm.rng matches 1 unless entity @s[tag=bm.lhcz] run function bm:p236l/ophf/small',
                         'execute unless score #lc bm.rng matches 1 if entity @s[tag=bm.lhcz] run function bm:p236l/ophf/full',
                         f'execute if score @s bm.lhot matches 2 unless entity @s[tag=bm.lhcz] as {fsel()} run data merge entity @s[type=minecraft:item_display] {{start_interpolation:0,interpolation_duration:10,transformation:{{scale:[{big}f,{big}f,{big}f]}}}}',
                         f'execute if score @s bm.lhot matches 2 if entity @s[tag=bm.lhcz] as {fsel()} run data merge entity @s[type=minecraft:item_display] {{start_interpolation:0,interpolation_duration:10,transformation:{{scale:[{small}f,{small}f,{small}f]}}}}',
                         # (its turning: a step every 4 ticks - 8 sitting; two steps a time while it flares (her charged move))
                         'scoreboard players set #lk bm.rng 4', f'execute if score @s {S("s")} matches 4 run scoreboard players set #lk bm.rng 8',
                         f'execute if score @s {S("s")} matches 6 run scoreboard players set #lk bm.rng 8',
                         'scoreboard players operation #lt bm.rng = @s bm.lhot', 'scoreboard players operation #lt bm.rng %= #lk bm.rng',
                         'execute if score #lt bm.rng matches 0 run function bm:p236l/ophf/step',
                         'function bm:p236l/ophf/at',
                         f'execute if score @s {S("x")} matches 1.. if score @s {S("a")} matches 15 run function bm:p236l/ophf/flaring',
                         f'tag {fsel()} remove bm.ophfs'])
    fn('p236l/ophf/raise', [f'summon minecraft:item_display ~ ~{OPHF_Y} ~ {RF.part_nbt(OA, p, ["bm.ophf", f"bm.ophf_{p}", "bm.ophfn"], OA.SCALE, scale0=True, extra=dict(view_range=F(4.0), brightness={"block": Int(15), "sky": Int(15)}, teleport_duration=Int(3)))}'
                            for p in OA.PARTS] +
       ['execute as @e[type=minecraft:item_display,tag=bm.ophfn] run scoreboard players operation @s bm.pid = #me bm.pid',
        'tag @e[type=minecraft:item_display,tag=bm.ophfn] add bm.ophfs', 'tag @e[type=minecraft:item_display,tag=bm.ophfn] remove bm.ophfn',
        'scoreboard players set @s bm.lhot 0', 'tag @s remove bm.lhcz',
        'particle minecraft:end_rod ~ ~2 ~ 1 1.5 1 0.15 60', 'particle minecraft:flash{color:[1.0,0.95,0.7,1.0]} ~ ~2 ~ 0 0 0 0 1',
        'playsound minecraft:block.beacon.activate neutral @a[distance=..32] ~ ~ ~ 1 0.5', 'playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..32] ~ ~ ~ 1 0.5'])
    fn('p236l/ophf/small', ['tag @s add bm.lhcz', f'execute as {fsel()} run data merge entity @s[type=minecraft:item_display] {{start_interpolation:0,interpolation_duration:12,transformation:{{scale:[{small}f,{small}f,{small}f]}},view_range:2.0f}}',
                            'particle minecraft:end_rod ~ ~1.8 ~ 0.5 0.5 0.5 0.05 20', 'playsound minecraft:block.amethyst_block.chime neutral @a[distance=..16] ~ ~ ~ 1 1.6'])
    fn('p236l/ophf/full', ['tag @s remove bm.lhcz', f'execute as {fsel()} run data merge entity @s[type=minecraft:item_display] {{start_interpolation:0,interpolation_duration:12,transformation:{{scale:[{big}f,{big}f,{big}f]}},view_range:4.0f}}',
                           'particle minecraft:end_rod ~ ~3 ~ 1.5 1.5 1.5 0.08 40', 'playsound minecraft:block.beacon.power_select neutral @a[distance=..24] ~ ~ ~ 1 0.8'])
    # (a step: the index on, the four rings to its turn)
    fn('p236l/ophf/step', ['scoreboard players add @s bm.lhoi 1',
                           f'execute if score @s {S("x")} matches 1.. if score @s {S("a")} matches 15 run scoreboard players add @s bm.lhoi 1',
                           f'scoreboard players operation @s bm.lhoi %= #{OPHF_N} bm.rng',
                           'execute store result storage bm:p236 oi.i int 1 run scoreboard players get @s bm.lhoi',
                           'function bm:p236l/ophf/pick with storage bm:p236 oi',
                           'execute store result storage bm:p236 ok.d int 1 run scoreboard players get #lk bm.rng',
                           'function bm:p236l/ophf/turn with storage bm:p236 ok'])
    fn('p236l/ophf/pick', ['$data modify storage bm:p236 ok set from storage bm:p236 ophk[$(i)]'])
    fn('p236l/ophf/turn', [f'$execute as {fsel(p)} run data merge entity @s[type=minecraft:item_display] {{start_interpolation:0,interpolation_duration:$(d),transformation:{{left_rotation:$({p})}}}}' for p in OA.PARTS])
    # (where it stands: its centre over her - full size so its lowest flames clear the ground, companion size hovering - a little
    #  lower sitting; and its bob)
    fn('p236l/ophf/at', ['scoreboard players set #ly bm.rng ' + str(int(OPHF_Y * 1000)), f'execute if entity @s[tag=bm.lhcz] run scoreboard players set #ly bm.rng {int(OPHF_YS * 1000)}',
                         f'execute if score @s {S("s")} matches 4 run scoreboard players remove #ly bm.rng 500', f'execute if score @s {S("s")} matches 6 run scoreboard players remove #ly bm.rng 500',
                         'execute store result score #lb bm.rng run data get storage bm:p236 ok.b 1000', 'scoreboard players operation #ly bm.rng += #lb bm.rng',
                         'execute store result storage bm:p236 oy.y double 0.001 run scoreboard players get #ly bm.rng',
                         'function bm:p236l/ophf/tp with storage bm:p236 oy'])
    fn('p236l/ophf/tp', [f'$execute rotated as @s rotated ~ 0 positioned ~ ~$(y) ~ run tp {fsel()} ~ ~ ~ ~ 0'])
    # (her charged move, in this form: it flares - twice the spin (step), light pouring off it)
    fn('p236l/ophf/flaring', ['scoreboard players operation #lt bm.rng = @s bm.lhot', 'scoreboard players operation #lt bm.rng %= #4 bm.rng',
                              'execute if score #lt bm.rng matches 0 if entity @s[tag=bm.lhcz] run particle minecraft:end_rod ~ ~1.9 ~ 0.6 0.6 0.6 0.08 8',
                              f'execute if score #lt bm.rng matches 0 unless entity @s[tag=bm.lhcz] run particle minecraft:end_rod ~ ~{OPHF_Y} ~ 2 2 2 0.1 16',
                              f'execute if score #lt bm.rng matches 2 unless entity @s[tag=bm.lhcz] run particle minecraft:dust{{color:[1.0,0.9,0.55],scale:2.0}} ~ ~{OPHF_Y} ~ 2.4 2.4 2.4 0 10'])
    fn('p236l/ophf/flare0', ['particle minecraft:flash{color:[1.0,0.97,0.8,1.0]} ~ ~3 ~ 0 0 0 0 1', 'particle minecraft:end_rod ~ ~3 ~ 1.5 1.5 1.5 0.3 120',
                             'playsound minecraft:block.beacon.power_select neutral @a[distance=..32] ~ ~ ~ 1.2 0.6', 'playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..32] ~ ~ ~ 1 0.5',
                             'execute on owner run ' + G.title('@s', 'actionbar', T('Be not afraid.', HOLY, bold=True))])
    G.FUNCS['p236l/oph/up'].insert(0, 'execute if entity @s[tag=bm.lhoph] run return run function bm:p236l/ophf/flare0')
    G.FUNCS['p236l/oph/hide'].insert(0, 'execute if entity @s[tag=bm.lhoph] run return 0')
    # (her smite, from the wheel's centre: a ray of light to the foe)
    foe = 'type=#bm:hostile,tag=!bm.npc,tag=!bm.wil_body'
    G.FUNCS[f'{C.pfx}/ranged'].insert(0, 'execute if entity @s[tag=bm.lhoph] run function bm:p236l/ophf/ray0')
    fn('p236l/ophf/ray0', ['scoreboard players set #ry bm.rng 32',
                           f'execute unless entity @s[tag=bm.lhcz] positioned ~ ~{OPHF_Y} ~ facing entity @e[{foe},distance=..14,sort=nearest,limit=1] eyes run function bm:p236l/ophf/ray',
                           f'execute if entity @s[tag=bm.lhcz] positioned ~ ~{OPHF_YS} ~ facing entity @e[{foe},distance=..14,sort=nearest,limit=1] eyes run function bm:p236l/ophf/ray',
                           'playsound minecraft:block.beacon.power_select neutral @a[distance=..16] ~ ~ ~ 0.4 2.0'])
    fn('p236l/ophf/ray', ['particle minecraft:end_rod ~ ~ ~ 0.02 0.02 0.02 0 1 force', 'particle minecraft:dust{color:[1.0,0.92,0.6],scale:1.2} ~ ~ ~ 0 0 0 0 1 force',
                          f'execute if entity @e[{foe},distance=..1.2] run return 0',
                          'scoreboard players remove #ry bm.rng 1', 'execute if score #ry bm.rng matches 1.. positioned ^ ^ ^0.5 run function bm:p236l/ophf/ray'])
    # ---- off (or her owner's choice gone): the wheel goes, she's seen again
    # (3.0k) THE HITBOX FOLLOWS THE SIZE (compsize.resize): her own click box as herself; the full wheel's - tall and wide, round
    #  the wheel hovering over her - in the Ophanim form; and at companion size the little wheel's. Her host (her own size) stays.
    import compsize as CS, rkflag
    if rkflag.ON:
     fn('p236l/box_fit', ['execute unless entity @s[tag=bm.lhoph] run return run function bm:p236l/box/own',
                         'execute if entity @s[tag=bm.lhcz] run return run function bm:p236l/box/small', 'function bm:p236l/box/full'])
     fn('p236l/box/own', CS.resize('bm.lhhit', *Lightbringer.HIT))
     fn('p236l/box/full', CS.resize('bm.lhhit', *OPHF_HIT))
     fn('p236l/box/small', CS.resize('bm.lhhit', *OPHF_HIT_S))
     for f_ in ('p236l/ophf/raise', 'p236l/ophf/small', 'p236l/ophf/full'):
         G.FUNCS[f_].append('function bm:p236l/box_fit')
    fn('p236l/ophf/off', ['tag @s remove bm.lhoph', 'tag @s remove bm.lhcz',
                          'execute as @e[type=minecraft:item_display,tag=bm.ophf] if score @s bm.pid = #me bm.pid run kill @s',
                          'execute as @e[type=minecraft:item_display,tag=bm.lhsel] run data modify entity @s view_range set value 1.6f',
                          'particle minecraft:end_rod ~ ~1.5 ~ 0.6 1 0.6 0.1 40', 'particle minecraft:flash{color:[1.0,0.95,0.7,1.0]} ~ ~1.5 ~ 0 0 0 0 1',
                          'playsound minecraft:block.beacon.deactivate neutral @a[distance=..24] ~ ~ ~ 0.8 1.2'] + (['function bm:p236l/box_fit'] if rkflag.ON else []))
    # (no wheel without its host in this form - sent home, fainted, unloaded far off)
    G.FUNCS['loop/second'].append('execute as @e[type=minecraft:item_display,tag=bm.ophf] unless function bm:p236l/ophf/has run kill @s')
    fn('p236l/ophf/has', ['scoreboard players operation #me2 bm.pid = @s bm.pid',
                          'execute as @e[type=minecraft:wolf,tag=bm.lhpet,tag=bm.lhoph] if score @s bm.pid = #me2 bm.pid run return 1', 'return 0'])
    G.FUNCS['admin/uninstall'][0:0] = ['kill @e[type=minecraft:item_display,tag=bm.ophf]']
