"""3.4a: FOLLOWER LIFE - the owner: "Do all 9 [10] of the follower suggestions, but only for the most prominent followers (the ones
based directly off of art + Bender, Nia, and Henry)" - with the Lightbringer, the Bound Sovereign, the Golden Doodle, the Glitch,
Apophiss, Tullius and King Omega added; "For chat bubbles and speech blips, make it configurable ... allow them to be turned on and
off individually"; "I really like the unique interactions for duos and trios".

All of it lives in the Companion mod (life/ on the server, life/ on the client); the datapack only writes what the mod reads -
data/bm/life/roster.json - built here from the followers' own rigs (phase125.WHO, their art modules, phase95's faces) and
life_lines.py (what each says and likes, and the duo and trio scenes). Without the mod nothing reads it, and the followers are
exactly as before.

Per follower: its name, colour and pronoun; its host's tag and its parts' tag prefix (a part's role is the rest of its tag:
bm.ep_head -> head); its kind (biped, robe, quad, serpent, fish, float, bird; a robe walks and sits but has no legs to fold - Cecil) and bones (head, arms, legs, tails); its skeleton (each
part's parent, from its art's PARENT, or by name for the older rigs that have none); its springs (tails, hair, capes, wings, fins
- parts that swing behind the body); its faces (phase95: a mood is shown with bm.fxe / bm.fxt, as the pack's own faces are); its
voice, weather, gifts and lines."""
import importlib
import life_lines as LL

# key -> (art module, part tag prefix (None: bm.<ab>p_), kind)
ROSTER = {
    'emma': ('phase57_art', 'bm.ep_', 'biped'), 'celi': ('phase66_art', 'bm.cp6_', 'biped'), 'leo': ('phase96_art', 'bm.lp_', 'biped'),
    'cecil': ('cecil2_art', 'bm.cp_', 'robe'), 'kw': ('phase79_art', 'bm.kxp_', 'biped'), 'demo': ('phase97_art', 'bm.dp_', 'biped'),
    'apo': ('apophiss_art', None, 'serpent'), 'tul': ('tullius_art', None, 'biped'), 'omega': ('omega_art', None, 'serpent'),
    'fishy': ('fishy_art', None, 'biped'), 'dennis': ('dennis_art', None, 'biped'), 'pistachio': ('pistachio_art', None, 'float'),
    'ashur': ('ashur_art', None, 'biped'), 'chef': ('chef_art', None, 'biped'), 'neighbor': ('neighbor_art', None, 'biped'),
    'ava': ('ava_art', None, 'biped'), 'pearlq': ('pearl_art', None, 'biped'), 'bloo': ('bloo_art', None, 'biped'),
    'bender': ('bender_art', None, 'quad'), 'bones': ('bones_art', None, 'fish'), 'capshun': ('capshun_art', None, 'biped'),
    'kettle': ('kettle_art', None, 'biped'), 'henry': ('henry_art', None, 'quad'), 'nia': ('nia_art', None, 'quad'),
    'lightbringer': ('lightbringer_art', None, 'biped'), 'sovereign': ('dread_sovereign_art', None, 'biped'),
    'glitch': ('glitch_pet_art', None, 'float'), 'gdoodle': ('goldendoodle_pet_art', None, 'bird'),
    'gem': ('gem_art', 'bm.cgp_', 'float'),                     # (3.4b: the Gem of Creativity - its sketches for Kettle, Capshun and Emma)
    'pearl': ('pearlman_art', 'bm.pmp_', 'biped'),              # (3.6c, the owner: he had no life of his own - nothing to pet, nothing to say)
    'emerson': ('f5art_emerson', None, 'biped'), 'axel': ('f5art_axel', None, 'biped'), 'gameboy': ('f5art_gameboy', None, 'biped'), 'aristo': ('f5art_aristo', None, 'biped'),       # (5.6)
    'axiom': ('f5art_axiom', None, 'quad'), 'patch': ('f5art_patch', None, 'biped'),
    'allie': ('f5art_allie', None, 'biped'), 'steve': ('f5art_steve', None, 'biped'), 'vivi': ('f5art_vivi', None, 'biped'),        # (5.7)
    'fract': ('f5art_fract', None, 'float'), 'galax': ('f5art_galax', None, 'float'),       # (7.0)
    'vexis': ('vexis_art', None, 'biped'),                      # (3.6i, the owner: "Vexis needs to be added to the followers' full of life")
    'zib': ('phase72_art', 'bm.zbr_', 'biped'),                 # (7.3, the owner's yes: a page, a voice and a room of his own)
    'keeper': ('keeper_art', None, 'float'),                    # (3.4e: the Keeper of Bonds - its idle weaving and wings, and its threads)
}
# the parts each follower's displays really carry, where the art module's names differ (from the built pack's tags)
PARTS = {
    'zib': ('body', 'head', 'eyes', 'arml', 'armr', 'legl', 'legr', 'tail', 'gun'),          # (its "torso" is read as its body: life/Roster.role)
    'cecil': ('body', 'head', 'eyes', 'arm', 'larm'),
    'sovereign': ('body', 'chest', 'head', 'armr', 'arml', 'forer', 'forel', 'legr', 'legl', 'shinr', 'shinl', 'w1r', 'w1l', 'w2r', 'w2l', 'w3r', 'w3l', 'weapon', 'fx'),
}
# a part that swings behind the body: (part, stiffness (higher: snappier), how far it swings (degrees per block/tick of push))
SPRING_NAMES = {'tail': (9, 70), 'tail1': (10, 40), 'tail2': (8, 45), 'tail3': (7, 50), 'tail4': (6, 55), 'tails': (8, 40), 'hair': (10, 35), 'hairlo': (8, 45),
                'cape': (7, 45), 'skirt': (12, 22), 'wingl': (11, 25), 'wingr': (11, 25), 'winglo': (9, 30), 'wingro': (9, 30), 'finl': (12, 30), 'finr': (12, 30),
                'weed': (6, 60), 'fish': (14, 20), 'tend': (6, 50), 'tendl': (6, 50), 'neck1': (14, 12), 'neck2': (12, 16), 'neck3': (10, 20),
                'w1l': (11, 20), 'w1r': (11, 20), 'w2l': (10, 24), 'w2r': (10, 24), 'w3l': (9, 28), 'w3r': (9, 28), 'trail': (6, 60), 'shards': (8, 30),
                'lid': (10, 30), 'threadr': (7, 55), 'threadl': (7, 55), 'wing_r': (11, 25), 'wing_l': (11, 25), 'bubble': (6, 30), 'chunk': (8, 40), 'pool': (4, 0), 'tab': (9, 30), 'train': (18, 26), 'cart': (14, 6), 'core': (10, 14)}
NOT_SPRINGS = {'pool', 'bubble'}            # (3.4g: a bubble holds its follower - Bones's; swung, it tipped into a great flat disc)
HEAD = {'galax': 'body', 'gameboy': 'body', 'fishy': 'fish', 'cecil': 'head'}


def parts_of(key, A):
    if key in PARTS:
        return PARTS[key]
    return tuple(getattr(A, 'PARTS', None) or A.PIVOT)


def parents(key, A, parts):
    if key == 'zib': return {'body': None, 'head': 'body', 'eyes': 'head', 'arml': 'body', 'armr': 'body', 'legl': None, 'legr': None, 'tail': 'body', 'gun': 'armr'}
    par = dict(getattr(A, 'PARENT', None) or {})
    if par:
        return {p: par.get(p) for p in parts if p in par}
    # (the older rigs - Emma, Celi, Leo, Cecil, KillerWatt, Democratus - pose each part on its own: by name)
    out = {}
    for p in parts:
        if p == 'body':
            out[p] = None
        elif p in ('forer', 'trident', 'scythe', 'weapon', 'arm'):
            out[p] = 'armr' if 'armr' in parts and p != 'arm' else 'body'
        elif p == 'forel':
            out[p] = 'arml'
        elif p.startswith('wing') and p.endswith('o'):
            out[p] = p[:-1]
        elif p == 'eyes':
            out[p] = 'head'
        else:
            out[p] = 'body' if 'body' in parts else None
    return out


def bones(key, parts, kind):
    b = {'head': HEAD.get(key, 'head' if 'head' in parts else None), 'body': 'body' if 'body' in parts else ('core' if 'core' in parts else parts[0])}
    if key == 'axiom': b['body'] = 'body'
    if kind == 'quad':
        b.update(armr='legfr', arml='legfl', legs=[p for p in ('legfr', 'legfl', 'legbr', 'legbl') if p in parts], front=['legfr', 'legfl'], back=['legbr', 'legbl'])
    else:
        b['armr'] = 'armr' if 'armr' in parts else ('arm' if 'arm' in parts else ('fistr' if 'fistr' in parts else ('finr' if 'finr' in parts else ('wingr' if 'wingr' in parts else None))))
        b['arml'] = 'arml' if 'arml' in parts else ('larm' if 'larm' in parts else ('fistl' if 'fistl' in parts else ('finl' if 'finl' in parts else ('wingl' if 'wingl' in parts else None))))
        b['legs'] = [p for p in ('legr', 'legl') if p in parts]
    b['tail'] = [p for p in parts if p in ('tail', 'tail1', 'tails')]
    return b


def generate(G):
    import phase125
    import phase95 as FX
    out, faces = {}, 0
    for key, (mod, pre, kind) in ROSTER.items():
        import fol5art
        if key in fol5art._MAKERS and mod.startswith('f5art_'): fol5art.get(key)
        A = importlib.import_module(mod)
        who = phase125.WHO[key]
        name, pron, col = who[0], who[1], who[2]
        host = who[4].split(',')[0]
        ab = host[3:-3]
        parts = parts_of(key, A)
        try:
            exprs = list(FX.exprs(key) or ())
        except Exception:
            exprs = []
        faces += len(exprs)
        springs = [[p, *SPRING_NAMES[p]] for p in parts if p in SPRING_NAMES and p not in NOT_SPRINGS]
        c = LL.C[key]
        out[key] = dict(name=name, pron=pron, col=int(col[1:], 16), host=host, pre=pre or f'bm.{ab}p_', kind=kind, parts=list(parts),
                        parent=parents(key, A, parts), bones=bones(key, parts, kind), springs=springs, exprs=exprs, **c)
        # 3.4e: its doll (Cecil's appraisal conjures it), its size (Bender's sticks), its own idle moves
        out[key]['doll'] = 'bm:emma3d' if key == 'emma' else f'bm:doll_{key}'
        out[key]['size'] = LL.SIZE.get(key, 1.0)
        if key in LL.MOVES:
            out[key]['moves'] = LL.MOVES[key]
    # 3.5s: +400 lines and 26 scenes from the Companion Guide. They'd been written into the built roster only, so any rebuild lost them.
    import lore_chatter_expansion as LCE
    LCE.apply_to_roster({'f': out, 'scenes': LL.S})
    for s in LL.S:
        for w in s['who']:
            assert w == 'any' or w in out, (s['name'], w)
        for b in s['beats']:     # (3.4e: 'any' can be an animal - Bender is a dog: a fixed line there needs its wordless half, 'spoken||wordless')
            assert not (b[2] == 'say' and s['who'][b[1]] == 'any' and not b[3].startswith('@') and '||' not in b[3]), (s['name'], b)
    for key, c in out.items():
        for need in ('pet', 'idle', 'hello', 'kill', 'hurt', 'fetch', 'love', 'like', 'meh', 'hate'):
            assert c['lines'].get(need), (key, need)
        for p, q in c['parent'].items():
            assert q is None or q in c['parent'] or q in c['parts'], (key, p, q)
    generate_34b(G)
    G.wjson('bm/life/roster.json', {'v': 1, 'bond': LL.BOND, 'f': out, 'scenes': LL.S})
    return len(out), len(LL.S), sum(len(v) for c in out.values() for v in c['lines'].values())


# ==================================================================================================================== 3.4b
# THE GEM'S SKETCHES - what it draws in the air for Kettle (a duck that waddles, then flies), Mr. Capshun (a tiny glowing him,
# clipboard and caption box) and Emma (a butterfly; a little crown): line drawings in light, two frames each, flat items the mod
# shows on a display that always faces you, moving them along their own paths and flipping their frames.
SKETCHES = ('duck_w0', 'duck_w1', 'duck_f0', 'duck_f1', 'capshun_0', 'capshun_1', 'butterfly_0', 'butterfly_1', 'crown_0', 'crown_1',
            'ghost_0', 'ghost_1')                               # (3.4e: the ghost in Cecil's story)


def sketch(name):
    from PIL import Image, ImageDraw
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0)); d = ImageDraw.Draw(im)
    GLOW, MINT = (190, 255, 228, 255), (90, 224, 160, 255)
    kind, f = name.rsplit('_', 1)
    if kind == 'duck':
        Y, O = (255, 226, 102, 255), (255, 150, 60, 255)
        fly = f.startswith('f'); k = int(f[1])
        by = 16 if not fly else 13
        d.ellipse((7, by, 23, by + 9), outline=Y)                                         # the body
        d.ellipse((19, by - 7, 27, by + 1), outline=Y)                                    # the head
        d.point((24, by - 4), fill=GLOW)                                                  # the eye
        d.polygon([(27, by - 4), (31, by - 3), (27, by - 2)], outline=O)                 # the beak
        d.line((7, by + 3, 4, by + 1), fill=Y)                                            # the tail
        if fly:
            wy = by - 7 if k == 0 else by + 9
            d.line((11, by + 3, 15, wy), fill=GLOW); d.line((15, wy, 19, by + 3), fill=GLOW)
        else:
            d.line((11, by + 6, 15, by + 2), fill=GLOW); d.line((15, by + 2, 19, by + 6), fill=GLOW)
            lx = (12, 17) if k == 0 else (14, 15)
            for x, dx in zip(lx, (-1, 1)):
                d.line((x, by + 9, x + dx, 30), fill=O); d.line((x + dx, 30, x + dx + 2, 30), fill=O)
    elif kind == 'capshun':
        k = int(f)
        d.ellipse((10, 8, 18, 16), outline=GLOW)                                          # his head
        d.point((12, 11), fill=MINT); d.point((16, 11), fill=MINT); d.line((12, 14, 16, 14), fill=MINT)
        d.line((14, 16, 14, 24), fill=GLOW)                                               # body
        d.line((14, 24, 11, 30), fill=GLOW); d.line((14, 24, 17, 30), fill=GLOW)
        d.line((14, 18, 9, 22 - 3 * k), fill=GLOW)                                        # the pencil arm, writing
        d.line((9, 22 - 3 * k, 8, 20 - 3 * k), fill=(255, 226, 102, 255))
        d.rectangle((17, 18, 22, 24), outline=(255, 200, 150, 255)); d.line((14, 19, 17, 21), fill=GLOW)   # the clipboard
        d.rectangle((1, 0, 30, 6), outline=MINT)                                          # the caption box
        for i in range(3 + k): d.line((4 + i * 6, 3, 7 + i * 6, 3), fill=GLOW)
    elif kind == 'butterfly':
        k = int(f)
        P, B = (255, 140, 210, 255), (140, 200, 255, 255)
        w = 12 if k == 0 else 5
        d.ellipse((16 - w, 7, 15, 16), outline=P); d.ellipse((17, 7, 16 + w, 16), outline=P)     # upper wings
        d.ellipse((16 - w * 3 // 4, 15, 15, 23), outline=B); d.ellipse((17, 15, 16 + w * 3 // 4, 23), outline=B)
        d.line((16, 8, 16, 24), fill=GLOW)
        d.line((16, 8, 13, 3), fill=GLOW); d.line((16, 8, 19, 3), fill=GLOW)
    elif kind == 'ghost':
        k = int(f)
        W, E = (225, 235, 255, 255), (150, 110, 230, 255)
        d.arc((8, 3, 24, 19), 180, 360, fill=W)                                          # the head
        d.line((8, 11, 8, 25), fill=W); d.line((24, 11, 24, 25), fill=W)                  # the sheet
        hem = [(8, 25), (11, 28 - 2 * k), (14, 25), (17, 28 - 2 * (1 - k)), (20, 25), (24, 28 - 2 * k)]
        for a, b in zip(hem, hem[1:]): d.line((*a, *b), fill=W)
        d.ellipse((11, 10, 14, 14), outline=E); d.ellipse((18, 10, 21, 14), outline=E)     # hollow eyes
        d.ellipse((14, 17, 18, 21 + k), outline=E)                                        # "ooooo"
        d.line((4 - k, 15, 7, 17), fill=GLOW); d.line((25, 17, 28 + k, 15), fill=GLOW)  # little arms, waving
    elif kind == 'crown':
        k = int(f)
        G = (255, 214, 90, 255)
        d.line((5, 24, 27, 24), fill=G); d.line((5, 24, 5, 12), fill=G); d.line((27, 24, 27, 12), fill=G)
        d.line((5, 12, 11, 19), fill=G); d.line((11, 19, 16, 9), fill=G); d.line((16, 9, 21, 19), fill=G); d.line((21, 19, 27, 12), fill=G)
        for x, y in ((5, 11), (16, 8), (27, 11)): d.ellipse((x - 1, y - 2, x + 1, y), outline=(255, 120, 170, 255))
        for x, y in (((9, 4), (25, 6)) if k == 0 else ((3, 7), (22, 3))):
            d.line((x - 2, y, x + 2, y), fill=GLOW); d.line((x, y - 2, x, y + 2), fill=GLOW)
    return im


def rp(R):
    for n in SKETCHES:
        R.ICONS[f'life_sk_{n}'] = sketch(n)


def generate_34b(G):
    """the hug as a scene (life_lines 'the_hug'): run as Emma, Cecil tagged bm.life_o by the mod - the pack's own side hug (phase217)"""
    G.fn('p299/hug', ['tag @e[type=minecraft:wolf,tag=bm.cecilpet,tag=bm.life_o,limit=1] add bm.emhugc',
                      'execute if entity @e[type=minecraft:wolf,tag=bm.emhugc] run function bm:p217/hug/start',
                      'tag @e[type=minecraft:wolf,tag=bm.emhugc] remove bm.emhugc'])
