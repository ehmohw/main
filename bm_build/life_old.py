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

LINE = {'wil': '#f4f4f4', 'kw': '#d8ffc8', 'zib': '#c8fff4', 'frog': '#d8ffc8', 'donado': '#fff0d0', 'pearl': '#ffffff', 'cecil': '#e0d0ff', 'dennis': '#ffe0b0', 'pistachio': '#d8ffe0', 'emma': '#ffd0ec', 'celi': '#d8f0ff', 'leo': '#e8f4ff', 'demo': '#e0f8d8', 'apo': '#c8f0b0', 'tul': '#d8f4ff', 'fishy': '#ffe0b0', 'omega': '#e4ecff', 'ashur': '#ffd8b0', 'chef': '#fff0d0', 'neighbor': '#d8ecff'}            # (the colour its words are said in)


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
    n += _rider(G, 'frog', 'fg', 'bm.frogpet', 'bm.fp_new', 'p63/frog', 'frr')
    n += _rider(G, 'donado', 'dn', 'bm.donado', 'bm.dn_new', 'p63/don', 'dnr')
    n += _zib(G)
    n += _kw(G)
    n += _wil(G)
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


def _seated(G, W, pet, allt, head, pfx, pose_of, names, scales, rest):
    """a rig whose displays ride the wolf (the Frog, Donado, Zib), played by the moment off its seat (rider mode): its own poses
    (pose_of(name) -> the follower's own pose lines, as the host, on its passengers), lifted by the seat's height (their offsets
    are from the wolf's back); its own rest pose put back at once when it sits back on after an arrival."""
    import types
    from phase20 import WOLF_TOP as TOP
    F = G.FUNCS
    lift = lambda m: f'translation:[{m.group(1)},{float(m.group(2)[:-1]) + TOP:.4f}f,'
    def seat_off(l):                                   # (as the host, on its seat -> one of the moment's parts, off it)
        m = re.match(r'execute on passengers if entity @s\[tag=([a-z_.]+)\] run data merge entity @s\[type=minecraft:item_display\] (.*)$', l)
        assert m, f'life_old {W}: {l[:80]}'
        return f'execute as @e[type=minecraft:item_display,tag=bm.lfs,tag={m.group(1)}] run data merge entity @s ' + re.sub(r'translation:\[([^,]+),([^,]+),', lift, m.group(2))
    body = lambda n: [l for l in F[pose_of(n)] if l.startswith('execute on passengers ')]
    poses = {n: [seat_off(l) for l in body(n)] for n in names}
    rest = [re.sub(r'interpolation_duration:\d+', 'interpolation_duration:0', l) for l in body(rest)] + ['scoreboard players set @s bm.rgp 0']
    NAME, COL = _who(pet)
    R = LF.Rig(W=W, NAME=NAME, COL=COL, LINE=LINE[W],
               A=types.SimpleNamespace(POSES=poses, PARTS=(), PIVOT={'body': (0, TOP * 16, 0)}, RIG_SCALE=1.0),
               part_tag=lambda p: head, all_tag=allt, fade_tag=f'{allt}f', host=f'type=minecraft:wolf,tag={pet}', pfx=pfx,
               anchor='body', rest=names[0], rigid=dict(sel='bm.lfs', place=['tp @e[type=minecraft:item_display,tag=bm.lfs] ~ ~ ~ ~ ~'], poses=poses, scales=scales),
               rider=dict(top=TOP, rest=rest))
    LF.attach(G, R, LS.STYLE[W])
    return R


def _rider(G, W, k, pet, new, rns, rk):
    """the Frog with Mustache and Donado: jointed rigs (phase63) riding the wolf (_seated). Their bag (an item holder, never
    seen) stays out of it. Each part carries bm.lf_<k> (theirs share bm.fp_disp)."""
    import phase63 as P63
    F, pfx = G.FUNCS, f'p136/{k}'
    rig = P63.frog_rig() if k == 'fg' else P63.don_rig()
    names = list(P63.frog_poses() if k == 'fg' else P63.don_poses())
    assert names[0] == 'idle0'
    allt = f'bm.lf_{k}'
    scales = {f'bm.{rk}_{n}': rig.S for n in rig.parts}
    scales['bm.fp_weap' if k == 'fg' else 'bm.dn_weap'] = 0.6 if k == 'fg' else 0.55
    R = _seated(G, W, pet, allt, f'bm.{rk}_head', pfx, lambda n: f'{rns}/p/{n}_10', names, scales, 'idle0')
    mark = [f'execute on passengers if entity @s[type=minecraft:item_display,tag=!bm.fp_bag] run tag @s add {allt}']
    # ARRIVE: his rig is built now (it was built by the next second's sweep), his parts marked his, taken by the moment
    h = F[f'{pfx}/here']
    i = next(j for j, l in enumerate(h) if l.startswith('execute as @e[type=minecraft:item_display,tag=' + new) and 'ride @s mount' in l)
    h[i + 1:i + 1] = [f'execute as @e[type=minecraft:wolf,tag={new},limit=1,sort=nearest] at @s run function bm:{rns}/rig',
                      f'execute as @e[type=minecraft:wolf,tag={new},limit=1,sort=nearest] on passengers run tag @s add {new}',
                      f'execute as @e[type=minecraft:wolf,tag={new},limit=1,sort=nearest] run function bm:life/{W}/mark']
    G.fn(f'life/{W}/mark', ['tag @s add bm.lf_m'] + mark)
    g = next(j for j, l in enumerate(h) if l.startswith('tag @e[') and l.endswith(f'remove {new}'))
    h[g:g] = [f'execute as @e[type=minecraft:item_display,tag={allt},tag={new},distance=..4] run tag @s add bm.lfn',
              f'execute rotated ~180 0 as @e[{R.host},tag={new},limit=1,sort=nearest] positioned as @s run function bm:life/{W}/arrive']
    h[:] = [l for l in h if not (l.startswith('particle ') or l.startswith('playsound '))]
    # (one out in the world from before: his parts marked his, once)
    sec = F['loop/second']
    sec[-1:-1] = [f'execute as @e[type=minecraft:wolf,tag={pet},tag=!bm.lf_m] run function bm:life/{W}/mark']
    # FAINT: where his wolf fell (the second's sweep finds his head off its seat) - not a part in a moment, nor swept as lost
    for j, l in enumerate(sec):
        if l.startswith(f'execute as @e[type=minecraft:item_display,tag=bm.{rk}_head] unless function bm:p20/frog/has_vehicle'):
            sec[j] = l.replace(f'tag=bm.{rk}_head]', f'tag=bm.{rk}_head,tag=!bm.lfp]')
        elif l == 'execute as @e[type=minecraft:item_display,tag=bm.fp_disp] unless function bm:p20/frog/has_vehicle run kill @s':
            sec[j] = l.replace('tag=bm.fp_disp]', 'tag=bm.fp_disp,tag=!bm.lfp]')
    fa = F[f'p65/faint_{k}']
    j = next(j for j, l in enumerate(fa) if l == 'scoreboard players reset @s bm.pid')
    fa[j:j] = [f'execute if entity @s[tag={allt}] run function bm:life/{W}/faint']
    fa[j + 1] = f'execute unless entity @s[tag=bm.lfp] run {fa[j + 1]}'      # (the head in his faint keeps its owner: the moment takes it away)
    fa[:] = [l for l in fa if not (l.startswith('particle ') or l.startswith('playsound '))]
    # HOME: sent home (his menu, the follow rules) - his own going, from where he stands
    aw = F[f'{pfx}/away']
    j = aw.index('execute on passengers run kill @s[type=!minecraft:player]')
    aw[j:j] = [f'execute if entity @s[tag=bm.f136,tag=!bm.fnosave,tag=!bm.fvault,tag=!bm.ffpet] if score @s bm.pid matches 1.. run function bm:life/{W}/home_host']
    aw[:] = [l for l in aw if not (l.startswith('particle ') or l.startswith('playsound '))]
    hm = F[f'{pfx}/home']                                                     # (his menu's "send him home": his going says its own goodbye)
    hm[:] = [l for l in hm if not l.startswith('title @s actionbar')]
    return 1


def _zib(G):
    """Zib, the alien trooper: a jointed rig riding the wolf (_seated), his parts his own already (bm.zbr, his pid from his rig)"""
    F, W, pfx = G.FUNCS, 'zib', 'p72/zb'
    names = sorted((n[len(pfx) + 3:] for n in F if n.startswith(f'{pfx}/p/')), key=lambda n: (n != 'idle0', n))
    scales = {}
    for l in F[f'{pfx}/rig']:
        m = re.search(r'"(bm\.zbr_[a-z]+)".*scale:\[([0-9.]+)f', l)
        if m:
            scales[m.group(1)] = float(m.group(2))
    assert len(scales) >= 8, scales
    R = _seated(G, W, 'bm.zibpet', 'bm.zbr', 'bm.zbr_head', pfx, lambda n: f'{pfx}/p/{n}', names, scales, 'idle0')
    # ARRIVE: his rig is built in his summon - taken by the moment there
    sm = F[f'{pfx}/summon']
    i = sm.index(f'execute as @e[type=minecraft:wolf,tag=bm.zbnew,limit=1,sort=nearest] at @s run function bm:{pfx}/rig')
    sm[i + 1:i + 1] = ['execute as @e[type=minecraft:wolf,tag=bm.zbnew,limit=1,sort=nearest] on passengers run tag @s add bm.lfn',
                       f'execute rotated ~180 0 as @e[{R.host},tag=bm.zbnew,limit=1,sort=nearest] positioned as @s run function bm:life/{W}/arrive']
    sm[:] = [l for l in sm if not (l.startswith('particle ') or l.startswith('playsound '))]
    F[f'{pfx}/tick'].insert(0, 'execute if entity @s[tag=bm.lfh] run return 0')
    sec = F['loop/second']
    for j, l in enumerate(sec):
        if l == f'execute as @e[type=minecraft:wolf,tag=bm.zibpet] unless function bm:{pfx}/has_parts at @s run function bm:{pfx}/rig':
            sec[j] = l.replace('tag=bm.zibpet]', 'tag=bm.zibpet,tag=!bm.lfh]')          # (no new rig while his parts are off their seat)
        elif l.startswith('execute as @e[type=minecraft:item_display,tag=bm.zbr_head] unless function bm:p20/frog/has_vehicle'):
            sec[j] = l.replace('tag=bm.zbr_head]', 'tag=bm.zbr_head,tag=!bm.lfp]')
    # FAINT: where his wolf fell (the second's sweep finds his head off its seat)
    fa = F[f'{pfx}/faint']
    j = fa.index('scoreboard players reset @s bm.pid')
    fa[j:j + 1] = [f'function bm:life/{W}/faint', 'execute unless entity @s[tag=bm.lfp] run scoreboard players reset @s bm.pid']
    fa[:] = [l for l in fa if not (l.startswith('particle ') or l.startswith('playsound '))]
    # HOME: beamed up (his menu, the follow rules) - his own going, from where he stands; its goodbye his moment's own
    bu = F[f'{pfx}/beamup']
    j = bu.index('execute on passengers run kill @s')
    bu[j:j] = [f'execute if score @s bm.pid matches 1.. run function bm:life/{W}/home_host']
    bu[:] = [l for l in bu if not (l.startswith('particle ') or l.startswith('playsound '))]
    dm = F[f'{pfx}/dismiss']
    dm[:] = [l for l in dm if not l.startswith('title @s actionbar')]
    return 1


def _kw(G):
    """KillerWatt: a hand-built rig (his own place and pose functions, his parts matched to his host by bm.kxid), played by the
    moment (rigid mode). His faint was the orphan sweep's fall (shared with the KillerWatt boss: only his own branch is his
    moment); his going home was his vanish."""
    import types
    F, W, pfx = G.FUNCS, 'kw', 'p79/pet'
    poses = {n[len(pfx) + 6:]: F[n] for n in F if n.startswith(f'{pfx}/pose/')}
    scales = {}
    for l in F[f'{pfx}/rig']:
        m = re.search(r'"(bm\.kxp_[a-z]+)".*scale:\[([0-9.]+)f', l)
        if m:
            scales[m.group(1)] = float(m.group(2))
    by = float(re.search(r'\^([0-9.]+) \^0\.0000 run tp @e\[type=minecraft:item_display,tag=bm\.kxsel,tag=bm\.kxp_body\]', F[f'{pfx}/place'][0]).group(1))
    NAME, COL = _who('bm.kxpet')
    R = LF.Rig(W=W, NAME=NAME, COL=COL, LINE=LINE[W], A=types.SimpleNamespace(POSES=poses, PARTS=(), PIVOT={'body': (0, by * 16, 0)}, RIG_SCALE=1.0),
               part_tag=lambda p: f'bm.kxp_{p}', all_tag='bm.kxp_pet', fade_tag='bm.kxlf', host='type=#bm:kw_hosts,tag=bm.kxpet', pfx=pfx,
               anchor='body', rest='idle_a', rigid=dict(sel='bm.kxsel', place=F[f'{pfx}/place'], poses=poses, scales=scales))
    LF.attach(G, R, LS.STYLE[W])
    # ARRIVE: his rig is built in his summon (init) - taken by the moment there, facing whoever called him
    sm = F[f'{pfx}/summon']
    i = next(j for j, l in enumerate(sm) if l.endswith(f'run function bm:{pfx}/init'))
    sm[i + 1:i + 1] = ['execute as @e[type=minecraft:item_display,tag=bm.kxp_pet,distance=..5] if score @s bm.kxid = #kid bm.rng run tag @s add bm.lfn',
                       f'execute rotated ~ 0 positioned ^ ^ ^2 rotated ~180 0 as @e[type=minecraft:wolf,tag=bm.kxpet,distance=..1.5,limit=1,sort=nearest] '
                       f'positioned as @s run function bm:life/{W}/arrive']
    sm[:] = [l for l in sm if not (l.startswith('playsound ') or ' run particle ' in l)]
    F[f'{pfx}/tick'].insert(0, 'execute if entity @s[tag=bm.lfh] run return 0')
    # (a part in a moment isn't an orphan: no fall, no second faint)
    fast = F['loop/fast']
    k = fast.index('execute as @e[type=minecraft:item_display,tag=bm.kxp_body,tag=!bm.kxdying] at @s if entity @a[distance=..96] run function bm:p79/orphan')
    fast[k] = fast[k].replace('tag=!bm.kxdying]', 'tag=!bm.kxdying,tag=!bm.lfp]')
    # FAINT: his host gone (knocked out) - his own body part starts his faint, his rest of the fall (the cooldown, the note) after
    orp = F['p79/orphan']
    k = orp.index('execute if score #has bm.rng matches 1 run return 0')
    orp[k + 1:k + 1] = [f'execute if entity @s[tag=bm.kxp_pet] if score @s bm.pid matches 1.. run return run function bm:{pfx}/lfaint']
    G.fn(f'{pfx}/lfaint', [f'function bm:life/{W}/faint', f'function bm:{pfx}/fallen'])
    fl = F[f'{pfx}/fallen']
    fl[:] = [l for l in fl if not (l.startswith('particle ') or l.startswith('playsound '))]
    # HOME: his vanish (sent home, the follow rules, his owner's death) - his own going, from where he stands; the rest of his
    # rig (none, unless one was lost) cleared as before
    va = F[f'{pfx}/vanish']
    k = va.index('function bm:p79/unrig')
    va[k:k + 1] = [f'execute if score @s bm.pid matches 1.. run function bm:life/{W}/home_host', f'function bm:{pfx}/unrig_rest']
    G.fn(f'{pfx}/unrig_rest', [l.replace('tag=bm.kxp,', 'tag=bm.kxp,tag=!bm.lfp,') for l in F['p79/unrig']])
    assert any('tag=!bm.lfp' in l for l in F[f'{pfx}/unrig_rest'])
    va[:] = [l for l in va if not (l.startswith('particle ') or l.startswith('playsound '))]
    hm = F[f'{pfx}/home']
    hm[:] = [l for l in hm if not l.startswith('title @s actionbar')]
    return 1


def _wil(G):
    """Wilfrey, the Kind Lord: his body is a vanilla wither skeleton (NoAI, kept on his wolf by his follow) - the moment moves,
    turns and sizes it (mob mode); his faint was his body found without its wolf, his going home his fade."""
    import types
    F, W, pfx = G.FUNCS, 'wil', 'p2/wil'
    NAME, COL = _who('bm.wilfrey')
    R = LF.Rig(W=W, NAME=NAME, COL=COL, LINE=LINE[W], A=types.SimpleNamespace(POSES={'rest': []}, PARTS=(), PIVOT={'body': (0, 0, 0)}, RIG_SCALE=1.0),
               part_tag=lambda p: 'bm.wil_body', all_tag='bm.wil_body', fade_tag='bm.wil_lf', host='type=minecraft:wolf,tag=bm.wilfrey', pfx=pfx,
               anchor='body', rest='rest', mob='minecraft:wither_skeleton')
    LF.attach(G, R, LS.STYLE[W])
    # ARRIVE: his body is made in his summon - taken by the moment there
    sm = F[f'{pfx}/summon']
    g = next(j for j, l in enumerate(sm) if l.startswith('tag @e[') and l.endswith('remove bm.wnew'))
    sm[g:g] = ['scoreboard players operation #me bm.pid = @s bm.pid',          # (his body make cleared the new tag from both: by owner)
               'execute as @e[type=minecraft:wither_skeleton,tag=bm.wil_body,distance=..3] if score @s bm.pid = #me bm.pid run tag @s add bm.lfn',
               f'execute rotated ~180 0 as @e[{R.host},distance=..3] if score @s bm.pid = #me bm.pid positioned as @s run function bm:life/{W}/arrive']
    sm[:] = [l for l in sm if not (l.startswith('particle ') or l.startswith('playsound '))]
    F[f'{pfx}/follow'].insert(0, 'execute if entity @s[tag=bm.lfh] run return 0')         # (his body is the moment's while he arrives)
    sec = F['loop/second']
    for j, l in enumerate(sec):                                                         # (a body in a moment isn't one without its wolf)
        if l.startswith('execute as @e[type=minecraft:wither_skeleton,tag=bm.wil_body') and 'has_wolf' in l or 'p2/wil/fallen' in l:
            sec[j] = l.replace('tag=bm.wil_body', 'tag=bm.wil_body,tag=!bm.lfp', 1).replace('scores={bm.wlg=3..}', 'scores={bm.wlg=2..}')
    # FAINT: his body without its wolf - his faint where it stands, his locket's rest started as before
    fl = F[f'{pfx}/fallen']
    fl[:] = [l for l in fl if not l.startswith('particle ')]
    k = fl.index('kill @s')
    fl[k:k + 1] = [f'execute if score @s bm.pid matches 1.. run return run function bm:life/{W}/faint', 'kill @s']
    # HOME: his fade (sent home, the follow rules, his locket put away) - his own going, from where his body stands
    fd = F[f'{pfx}/fade']
    fd[:] = [l for l in fd if not l.startswith('particle ')]
    k = next(j for j, l in enumerate(fd) if 'tag=bm.wil_body]' in l)
    fd[k:k] = [f'execute if score @s bm.pid matches 1.. run function bm:life/{W}/home_host']
    fd[:] = [l.replace('tag=bm.wil_body]', 'tag=bm.wil_body,tag=!bm.lfp]') for l in fd]
    dm = F[f'{pfx}/dismiss']
    dm[:] = [l for l in dm if not l.startswith('title @s actionbar')]
    return 1
