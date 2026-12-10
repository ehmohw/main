"""3.4a: FOLLOWER LIFE - the owner: "Do all 9 [10] of the follower suggestions, but only for the most prominent followers (the ones
based directly off of art + Bender, Nia, and Henry)" - with the Lightbringer, the Bound Sovereign, the Golden Doodle, the Glitch,
Apophiss, Tullius and King Omega added; "For chat bubbles and speech blips, make it configurable ... allow them to be turned on and
off individually"; "I really like the unique interactions for duos and trios".

All of it lives in the Companion mod (life/ on the server, life/ on the client); the datapack only writes what the mod reads -
data/bm/life/roster.json - built here from the followers' own rigs (phase125.WHO, their art modules, phase95's faces) and
life_lines.py (what each says and likes, and the duo and trio scenes). Without the mod nothing reads it, and the followers are
exactly as before.

Per follower: its name, colour and pronoun; its host's tag and its parts' tag prefix (a part's role is the rest of its tag:
bm.ep_head -> head); its kind (biped, quad, serpent, fish, float, bird) and bones (head, arms, legs, tails); its skeleton (each
part's parent, from its art's PARENT, or by name for the older rigs that have none); its springs (tails, hair, capes, wings, fins
- parts that swing behind the body); its faces (phase95: a mood is shown with bm.fxe / bm.fxt, as the pack's own faces are); its
voice, weather, gifts and lines."""
import importlib
import life_lines as LL

# key -> (art module, part tag prefix (None: bm.<ab>p_), kind)
ROSTER = {
    'emma': ('phase57_art', 'bm.ep_', 'biped'), 'celi': ('phase66_art', 'bm.cp6_', 'biped'), 'leo': ('phase96_art', 'bm.lp_', 'biped'),
    'cecil': ('cecil2_art', 'bm.cp_', 'float'), 'kw': ('phase79_art', 'bm.kxp_', 'biped'), 'demo': ('phase97_art', 'bm.dp_', 'biped'),
    'apo': ('apophiss_art', None, 'serpent'), 'tul': ('tullius_art', None, 'biped'), 'omega': ('omega_art', None, 'serpent'),
    'fishy': ('fishy_art', None, 'biped'), 'dennis': ('dennis_art', None, 'biped'), 'pistachio': ('pistachio_art', None, 'float'),
    'ashur': ('ashur_art', None, 'biped'), 'chef': ('chef_art', None, 'biped'), 'neighbor': ('neighbor_art', None, 'biped'),
    'ava': ('ava_art', None, 'biped'), 'pearlq': ('pearl_art', None, 'biped'), 'bloo': ('bloo_art', None, 'biped'),
    'bender': ('bender_art', None, 'quad'), 'bones': ('bones_art', None, 'fish'), 'capshun': ('capshun_art', None, 'biped'),
    'kettle': ('kettle_art', None, 'biped'), 'henry': ('henry_art', None, 'quad'), 'nia': ('nia_art', None, 'quad'),
    'lightbringer': ('lightbringer_art', None, 'biped'), 'sovereign': ('dread_sovereign_art', None, 'biped'),
    'glitch': ('glitch_pet_art', None, 'float'), 'gdoodle': ('goldendoodle_pet_art', None, 'bird'),
}
# the parts each follower's displays really carry, where the art module's names differ (from the built pack's tags)
PARTS = {
    'cecil': ('body', 'head', 'eyes', 'arm', 'larm'),
    'sovereign': ('body', 'chest', 'head', 'armr', 'arml', 'forer', 'forel', 'legr', 'legl', 'shinr', 'shinl', 'w1r', 'w1l', 'w2r', 'w2l', 'w3r', 'w3l', 'weapon', 'fx'),
}
# a part that swings behind the body: (part, stiffness (higher: snappier), how far it swings (degrees per block/tick of push))
SPRING_NAMES = {'tail': (9, 70), 'tail1': (10, 40), 'tail2': (8, 45), 'tail3': (7, 50), 'tail4': (6, 55), 'tails': (8, 40), 'hair': (10, 35), 'hairlo': (8, 45),
                'cape': (7, 45), 'skirt': (12, 22), 'wingl': (11, 25), 'wingr': (11, 25), 'winglo': (9, 30), 'wingro': (9, 30), 'finl': (12, 30), 'finr': (12, 30),
                'weed': (6, 60), 'fish': (14, 20), 'tend': (6, 50), 'tendl': (6, 50), 'neck1': (14, 12), 'neck2': (12, 16), 'neck3': (10, 20),
                'w1l': (11, 20), 'w1r': (11, 20), 'w2l': (10, 24), 'w2r': (10, 24), 'w3l': (9, 28), 'w3r': (9, 28), 'trail': (6, 60), 'shards': (8, 30),
                'lid': (10, 30), 'bubble': (6, 30), 'chunk': (8, 40), 'pool': (4, 0)}
NOT_SPRINGS = {'pool'}
HEAD = {'fishy': 'fish', 'cecil': 'head'}


def parts_of(key, A):
    if key in PARTS:
        return PARTS[key]
    return tuple(getattr(A, 'PARTS', None) or A.PIVOT)


def parents(key, A, parts):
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
    for s in LL.S:
        for w in s['who']:
            assert w == 'any' or w in out, (s['name'], w)
    for key, c in out.items():
        for need in ('pet', 'idle', 'hello', 'kill', 'hurt', 'fetch', 'love', 'like', 'meh', 'hate'):
            assert c['lines'].get(need), (key, need)
        for p, q in c['parent'].items():
            assert q is None or q in c['parent'] or q in c['parts'], (key, p, q)
    G.wjson('bm/life/roster.json', {'v': 1, 'bond': LL.BOND, 'f': out, 'scenes': LL.S})
    return len(out), len(LL.S), sum(len(v) for c in out.values() for v in c['lines'].values())
