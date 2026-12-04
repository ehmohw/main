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
    ('dennis',  'p163/dw', lambda: _phase163('dw'), 'dw', 'bm.dwnew', 'bm.dwpet', 'bm.dwfade', 'bm.dwsel2'),
    ('pistachio', 'p163/pi', lambda: _phase163('pi'), 'pi', 'bm.pinew', 'bm.pipet', 'bm.pifade', 'bm.pisel2'),
]

# the oldest rigs (2.37-2.67): their own art's part_xf, each part at the rest scale its rig_here gives it.
#  W      pfx    art            host  part tag  all tag   new          pet           fade         sel2          go
OLD = [
    ('emma', 'p57', 'phase57_art', 'cat', 'bm.ep_', 'bm.emp', 'bm.emnew', 'bm.emmapet', 'bm.emfade', 'bm.emsel2', 'p62/emma_go'),
    ('celi', 'p66', 'phase66_art', 'wolf', 'bm.cp6_', 'bm.cep', 'bm.cenew', 'bm.celipet', 'bm.cefade', 'bm.cesel2', None),
    ('leo',  'p96', 'phase96_art', 'wolf', 'bm.lp_', 'bm.lep', 'bm.lenew', 'bm.leopet', 'bm.lefade', 'bm.lesel2', None),
    ('demo', 'p97', 'phase97_art', 'wolf', 'bm.dp_', 'bm.dmp', 'bm.dmnew', 'bm.dmpet', 'bm.dmfade', 'bm.dmsel2', None),
]

LINE = {'pearl': '#ffffff', 'cecil': '#e0d0ff', 'dennis': '#ffe0b0', 'pistachio': '#d8ffe0', 'emma': '#ffd0ec', 'celi': '#d8f0ff', 'leo': '#e8f4ff', 'demo': '#e0f8d8', 'apo': '#c8f0b0', 'tul': '#d8f4ff', 'fishy': '#ffe0b0', 'omega': '#e4ecff', 'ashur': '#ffd8b0', 'chef': '#fff0d0', 'neighbor': '#d8ecff'}            # (the colour its words are said in)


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


def _phase163(k):
    """Dennis and Pistachio, built from one config apiece (phase163.F_)"""
    import phase163 as M
    c = M.F_[k]
    return c['A'], c['poses'], c['art'].RIG_SCALE, ()


def _module(mod):
    M = importlib.import_module(mod)
    return M.A, (M.POSES if hasattr(M, 'POSES') else M.A.POSES), M.SP, tuple(getattr(M, 'SWAP', None) or ())


def adopt(G):
    n = 0
    for W, pfx, mod, K, new, pet, fade, sel2 in RIGFOL:
        art, poses, sp, swap = mod() if callable(mod) else _module(mod)
        assert W in LS.STYLE, f'life_old: {W} has no arrival, faint and going home of its own (life_styles.py)'
        NAME, COL = _who(pet)
        A = _Art(art, poses, sp)
        R = LF.Rig(W=W, NAME=NAME, COL=COL, LINE=LINE[W], A=A, part_tag=lambda p, K=K: f'bm.{K}p_{p}', all_tag=f'bm.{K}p_pet', fade_tag=fade,
                   host=f'type=minecraft:wolf,tag={pet}', swap=swap, face=W, pfx=pfx, rest='idle_a' if 'idle_a' in A.POSES else 'idle')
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
        _old_faint(G, pfx, W)
        n += 1
    n += _cecil(G)
    n += _pearlman(G)
    return n


def _old_faint(G, pfx, W):
    """its old stand-in faint (p125: sat down dizzy, gone 20 ticks later) is the real faint now, straight away"""
    ck = G.FUNCS[f'{pfx}/check']
    k = next(i for i, l in enumerate(ck) if f'run function bm:p125/faint/{W}' in l)
    ck[k] = ck[k].replace(f'function bm:p125/faint/{W}', f'function bm:{pfx}/fell')
    ck[:] = [l for l in ck if not re.search(rf'matches 2\d\.\. run function bm:{re.escape(pfx)}/fell', l)]
    del G.FUNCS[f'p125/faint/{W}']


def _cecil(G):
    """Cecil, the hex-wizard: a hand-built rig (cecil2_art) - his own place and pose functions, played by the moment (rigid mode)"""
    import types
    F, W, pfx = G.FUNCS, 'cecil', 'p46/pet'
    arm = lambda f: [l.replace(',tag=!bm.cpfade] if score @s bm.pid = #me bm.pid', ',tag=bm.lfs]') for l in F[f]]
    pz = lambda f: [l.replace('execute if score #cpa bm.rng matches 1.. as ', 'execute as ') for l in F[f]]
    poses = {'idle': pz(f'{pfx}/pose_i0'), 'idle_b': pz(f'{pfx}/pose_i1'), 'sit': pz(f'{pfx}/pose_s0'), 'sit_b': pz(f'{pfx}/pose_s1'),
             'air': pz(f'{pfx}/pose_air'), 'cast': pz(f'{pfx}/pose_i0') + arm(f'{pfx}/arm_cast')}
    poses.update({f'walk_{i}': pz(f'{pfx}/pose_w{i}') for i in range(8)})
    scales = {}
    for l in F[f'{pfx}/rig']:
        m = re.search(r'"(bm\.cp_[a-z]+)".*scale:\[([0-9.]+)f', l)
        if m:
            scales[m.group(1)] = float(m.group(2))
    NAME, COL = _who('bm.cecilpet')
    R = LF.Rig(W=W, NAME=NAME, COL=COL, LINE=LINE[W], A=types.SimpleNamespace(POSES=poses, PARTS=(), PIVOT={'body': (0, 0, 0)}, RIG_SCALE=1.0),
               part_tag=lambda p: f'bm.cp_{p}', all_tag='bm.cpet', fade_tag='bm.cpfade', host='type=minecraft:wolf,tag=bm.cecilpet', face=W, pfx=pfx,
               anchor='body', rest='idle', rigid=dict(sel='bm.cpsel', place=F[f'{pfx}/place'], poses=poses, scales=scales))
    LF.attach(G, R, LS.STYLE[W])
    LF.hook(G, R, 'bm.cpnew', 'bm.cpsel', go='p62/cecil_go', summon='p56/cecil_here')
    _old_faint(G, pfx, W)
    return 1


def _pearlman(G):
    """Pearlman, off the clock: a rigfol rig on a cat host, never knocked out (he can't be hurt) - his arrival and his going home.
    He has no fade: his own go cleared his parts on the spot, his orphan sweep any left behind."""
    import phase128 as M
    import pearlman_art as PA
    F, W, pfx = G.FUNCS, 'pearl', 'p128/pm'
    NAME, COL = _who('bm.pmpet')
    R = LF.Rig(W=W, NAME=NAME, COL=COL, LINE=LINE[W], A=_Art(PA, PA.POSES, M.PS), part_tag=lambda p: f'bm.pmp_{p}', all_tag='bm.pmd',
               fade_tag='bm.pmfade', host='type=minecraft:cat,tag=bm.pmpet', pfx=pfx)
    LF.attach(G, R, LS.STYLE[W])
    sh = F[f'{pfx}/summon_here']
    g = next(k for k, l in enumerate(sh) if l.startswith('tag @e[') and l.endswith('remove bm.pmnew'))
    sh[g:g] = ['scoreboard players operation #me bm.pid = @s bm.pid',          # (his rig is built by his tick, lazily: build it now, so he arrives whole)
               f'execute as @e[{R.host},tag=bm.pmnew,limit=1,sort=nearest] at @s run function bm:{pfx}/rig',
               'execute as @e[type=minecraft:item_display,tag=bm.pmsel,distance=..4] run tag @s add bm.lfn',
               'tag @e[type=minecraft:item_display,tag=bm.pmsel] remove bm.pmsel',
               f'execute rotated ~180 0 as @e[{R.host},tag=bm.pmnew,limit=1,sort=nearest] positioned as @s run function bm:life/{W}/arrive']
    fx = lambda L: [l for l in L if not (l.startswith('particle ') or l.startswith('playsound '))]
    sh[:] = fx(sh)
    F[f'{pfx}/tick'].insert(1, 'execute if entity @s[tag=bm.lfh] run return 0')
    F[f'{pfx}/orphan'].insert(0, 'execute if entity @s[tag=bm.lfp] run return 0')
    go = F[f'{pfx}/go']
    k = go.index('execute as @e[type=minecraft:item_display,tag=bm.pmd] if score @s bm.pid = #me bm.pid run kill @s')
    go[k] = f'function bm:life/{W}/home_host'
    go[:] = fx(go)
    dm = F[f'{pfx}/dismiss']
    dm[:] = [l for l in dm if not l.startswith('title @s actionbar')]
    return 1
