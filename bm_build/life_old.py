"""3.3a: LIFE MOMENTS FOR THE OLDER FOLLOWERS - the followers built before rigpet, brought onto the same engine (life.py), each
with its own arrival, faint and going home (life_styles.py).

Each row says where that follower keeps its rig: its function folder, its art (and the game's poses, its scale), the tags its
parts and host carry. adopt() runs once every follower is generated (before compsize twins the full-size moments): it builds the
moments and wires them into the follower's own summon_here / fell / dismiss / go (life.hook) - no follower module changes.

(rigfol-built followers: their art, posed through rigfol. Each row: W (its phase95 key, which is also its moments' folder), pfx,
 the module, the part prefix K (bm.{K}p_<part>), the new tag, the host tag, the fade tag, the dismissed-host tag.)"""
import importlib
import re
import life as LF
import life_styles as LS

RIGFOL = [
    # W        pfx     module       K     new          pet          fade          sel2
    ('apo',     'p131', 'phase131', 'ap', 'bm.apnew',  'bm.appet',  'bm.apfade',  'bm.apsel2'),
    ('tul',     'p132', 'phase132', 'tu', 'bm.tunew',  'bm.tupet',  'bm.tufade',  'bm.tusel2'),
    ('fishy',   'p145', 'phase145', 'fy', 'bm.fynew',  'bm.fypet',  'bm.fyfade',  'bm.fysel2'),
    ('omega',   'p170', 'phase170', 'om', 'bm.ompnew', 'bm.ompet',  'bm.omfade',  'bm.omsel2'),
    ('ashur',   'p185', 'phase185', 'as', 'bm.aspnew', 'bm.aspet',  'bm.asfade',  'bm.assel2'),
    ('chef',    'p186', 'phase186', 'kk', 'bm.kknew',  'bm.kkpet',  'bm.kkfade',  'bm.kksel2'),
    ('neighbor', 'p187', 'phase187', 'nb', 'bm.nbnew', 'bm.nbpet',  'bm.nbfade',  'bm.nbsel2'),
]

# the oldest rigs (2.37-2.67): their own art's part_xf, each part at the rest scale its rig_here gives it.
#  W      pfx    art            host  part tag  all tag   new          pet           fade         sel2          go
OLD = [
    ('emma', 'p57', 'phase57_art', 'cat', 'bm.ep_', 'bm.emp', 'bm.emnew', 'bm.emmapet', 'bm.emfade', 'bm.emsel2', 'p62/emma_go'),
    ('celi', 'p66', 'phase66_art', 'wolf', 'bm.cp6_', 'bm.cep', 'bm.cenew', 'bm.celipet', 'bm.cefade', 'bm.cesel2', None),
    ('leo',  'p96', 'phase96_art', 'wolf', 'bm.lp_', 'bm.lep', 'bm.lenew', 'bm.leopet', 'bm.lefade', 'bm.lesel2', None),
    ('demo', 'p97', 'phase97_art', 'wolf', 'bm.dp_', 'bm.dmp', 'bm.dmnew', 'bm.dmpet', 'bm.dmfade', 'bm.dmsel2', None),
]

LINE = {'emma': '#ffd0ec', 'celi': '#d8f0ff', 'leo': '#e8f4ff', 'demo': '#e0f8d8', 'apo': '#c8f0b0', 'tul': '#d8f4ff', 'fishy': '#ffe0b0', 'omega': '#e4ecff', 'ashur': '#ffd8b0', 'chef': '#fff0d0', 'neighbor': '#d8ecff'}            # (the colour its words are said in)


class _Art:
    """the follower's art as the engine wants it: its own art object, with the game's poses and its scale"""
    def __init__(self, art, poses, scale):
        self._art, self.POSES, self.RIG_SCALE = art, poses, scale

    def __getattr__(self, k):
        return getattr(self._art, k)


def _who(pet):
    """its name and colour, from the follower registry (phase68.KINDS)"""
    import phase68 as P68
    for v in P68.KINDS.values():
        if v[3] == pet:
            return v[7], v[8]
    raise AssertionError(f'life_old: no follower registered with host tag {pet}')


def adopt(G):
    n = 0
    for W, pfx, mod, K, new, pet, fade, sel2 in RIGFOL:
        M = importlib.import_module(mod)
        assert W in LS.STYLE, f'life_old: {W} has no arrival, faint and going home of its own (life_styles.py)'
        NAME, COL = _who(pet)
        A = _Art(M.A, M.POSES if hasattr(M, 'POSES') else M.A.POSES, M.SP)
        R = LF.Rig(W=W, NAME=NAME, COL=COL, LINE=LINE[W], A=A, part_tag=lambda p, K=K: f'bm.{K}p_{p}', all_tag=f'bm.{K}p_pet', fade_tag=fade,
                   host=f'type=minecraft:wolf,tag={pet}', swap=tuple(getattr(M, 'SWAP', None) or ()), face=W, pfx=pfx, rest='idle_a' if 'idle_a' in A.POSES else 'idle')
        LF.attach(G, R, LS.STYLE[W])
        LF.hook(G, R, new, sel2)
        n += 1
    for W, pfx, art, ht, ptag, all_tag, new, pet, fade, sel2, go in OLD:
        A = importlib.import_module(art)
        assert W in LS.STYLE, f'life_old: {W} has no arrival, faint and going home of its own (life_styles.py)'
        NAME, COL = _who(pet)
        F = G.FUNCS
        pscale = {}                                   # (each part's rest scale, as its rig_here makes it - Emma's wings hidden, Demo's scythe big)
        for l in F[f'{pfx}/rig_here']:
            m = re.search(r'"' + re.escape(ptag) + r'([a-z]+)".*scale:\[([0-9.]+)f', l)
            if m:
                pscale[m.group(1)] = float(m.group(2))
        assert set(pscale) == set(A.PARTS), f'life_old {W}: rig_here scales {sorted(pscale)} vs parts {A.PARTS}'
        R = LF.Rig(W=W, NAME=NAME, COL=COL, LINE=LINE[W], A=A, part_tag=lambda p, t=ptag: f'{t}{p}', all_tag=all_tag, fade_tag=fade,
                   host=f'type=minecraft:{ht},tag={pet}', face=W, pfx=pfx, rest='idle_a' if 'idle_a' in A.POSES else 'idle', xf=A.part_xf, pscale=pscale)
        LF.attach(G, R, LS.STYLE[W])
        # (what its own fade did besides its body - Emma puts down whoever she carries, Celi's thrown spear, Leo's trident go with them)
        fd = F[f'{pfx}/fade']
        k = next(i for i, l in enumerate(fd) if f'tag={all_tag},tag=!{fade}' in l)
        pre = fd[:k] + [l for l in fd[k + 1:] if l.startswith('execute as') and 'kill @s' in l]
        LF.hook(G, R, new, sel2, go=go or None, pre=pre or None)
        # (its old stand-in faint - sat down dizzy, then gone 20 ticks later - is the real faint now, straight away)
        ck = F[f'{pfx}/check']
        k = next(i for i, l in enumerate(ck) if f'run function bm:p125/faint/{W}' in l)
        ck[k] = ck[k].replace(f'function bm:p125/faint/{W}', f'function bm:{pfx}/fell')
        ck[:] = [l for l in ck if not re.search(rf'matches 2\d\.\. run function bm:{pfx}/fell', l)]
        del F[f'p125/faint/{W}']
        n += 1
    return n
