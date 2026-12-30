"""3.2t: TRY THEM ON - a framed follower, and a display case's figurine, can wear any of their looks and forms (and a big one
can take its companion size), as a preview: nothing is unlocked, bought or changed for anyone's own follower.

THE FRAME   right-click a frame a follower lives in (phase68): its menu, where the click used to sit them down or stand them up:
            Look ›  (every outfit in their wardrobe, the locked and the hidden ones too; ‹ goes back), Form ›  (their forms:
            a gem's Ethereal / Wraithfire, a rigpet follower's second look, the Sovereign's and Vexis's shapes, the Ferro's
            copies, the Doodle Mob's mobs...), Size (companion / full, for the big ones), Sit / Stand, their own look again, and
            Into / Out of the frame (sneak + right-click still does that). The frame's anchor - the framed follower's owner -
            carries the choice, so a fainted follower comes back wearing it, and taking the item out ends it.
            HOW: a follower reads its look and form from its owner, either `on owner` (an anchor answers that as it is) or
            `as @a if score @s bm.pid = #me bm.pid` (no player has the anchor's id: twin_reads below gives each such pure read
            a twin that asks the frames' anchors too). The look is put on with the follower's own wardrobe function, run as
            the anchor (it finds the follower by the shared id).
THE CASE    punch a display case showing a figurine (phase134): its menu, where the punch used to swap it for the item: Look ›,
            Form ›, Show the item instead, Their own look. A figurine's parts are its follower's own models, so a look is the
            same "_c<k>" model a wardrobe gives the follower (or Leo's and Democratus's custom_model_data), a form its suffix or
            the Ethereal / Wraithfire tint (elemforms) - each checked against the built resource pack, so nothing it offers is
            a missing model. The case keeps it (bm.pvl / bm.pvf on its click box); a new item in the case starts plain.
Codes: 700-708 (the frame's menu, bm.menu 700), 720-727 (the case's, bm.menu 720)."""
import os
import re
import json
from items import T
from nbt import snbt
import phase28 as P28

FMENU, F_SIT, F_LOOK, F_LOOKB, F_FORM, F_FORMB, F_SIZE, F_RESET, F_IN = 700, 701, 702, 703, 704, 705, 706, 707, 708
CMENU, C_LOOK, C_LOOKB, C_FORM, C_FORMB, C_ITEM, C_RESET = 720, 721, 722, 723, 724, 725, 727
GOLD, PALE = '#ffcf40', '#e8d29a'
OBJS = ['bm.pvl', 'bm.pvf', 'bm.pvp']      # (on an anchor or a case's click box: the look's number, the form's, who opened its menu)
ANC = '@e[type=minecraft:armor_stand,tag=bm.ffa,tag=bm.pvsel,limit=1]'
CASE = '@e[type=minecraft:interaction,tag=bm.dchit,tag=bm.pvsel,limit=1]'
ITEM_D = '@e[type=minecraft:item_display,tag=bm.dcitem,distance=..0.05,limit=1]'
# the big ones' companion size (compsize: the owner's score, 1 = companion size, read `on owner` each tick)
SIZE = {'apo': 'bm.apcs', 'axiom': 'bm.xjcs', 'omega': 'bm.omcs', 'ratking': 'bm.rwcs', 'lightbringer': 'bm.lhcs'}
SIZE_FORM = {'lightbringer': 'bm.lhoph'}     # (its companion size is its Ophanim form's: Size puts that form on too)
SOV = {1: 'Armored', 2: 'Broken', 3: 'True'}
GOOSE = {1: 'Eldritch', 2: 'Lightbringer'}
OUT = {'n': 0}
# (a menu opened: whatever else you had open answers to you no more - a button finds the one you opened last)
CLEAR = 'execute as @e[type=minecraft:armor_stand,tag=bm.ffa] if score @s bm.pvp = #me bm.pid run scoreboard players reset @s bm.pvp'


def key99(w):
    return 'don' if w == 'donado' else w


def _cap(s):
    return s[:1].upper() + s[1:]


def _form_label(lab):
    """a rigpet FORM's button ('Living / ghostly form', 'Form: Herald (she)') -> its second look's name"""
    lab = lab.split(': ', 1)[-1]
    return _cap(lab.split(' / ')[-1])


def looks(w):
    """[(name, colour, lines as the anchor)] - the first, their own look"""
    import phase99 as P99
    gs = [g for g in P99.groups() if g[0] == key99(w)]
    if not gs:
        return []
    zero = [f'scoreboard players set @s {g[2]} 0' for g in gs]
    run = [f'function bm:{a}' for a in dict.fromkeys(g[7] for g in gs)]
    out = [('Their own look', 'white', zero + run)]
    for _w, _g, cur, _un, ks, _iid, _off, _apply in gs:
        for k, (nm, col) in ks.items():
            out.append((nm, col, zero + [f'scoreboard players set @s {cur} {k}'] + run))
    return out


def forms(w):
    """[(name, colour, lines as the anchor)] - the first, their own form; [] when they have none"""
    import rigpet
    import elemforms as EF
    k = key99(w)
    objs, applies, out = [], [], []
    C = rigpet.CFGS.get(w)

    def add(obj, vals, col, apply=None):
        if obj not in objs: objs.append(obj)
        if apply and apply not in applies: applies.append(apply)
        for v, nm in vals.items():
            out.append((nm, col, {obj: v}))
    if C is not None and C.FORM:
        add(C.FORM[0], {1: _form_label(C.FORM[2])}, C.COL, f'p99/{w}_now')
    if k in EF.FOL:
        add(EF.obj(k), {11: 'Ethereal', 12: 'Wraithfire'}, EF.ETH_C, f'elf/{k}/repaint')
    if w == 'pearl':
        add('bm.pmef', {11: 'Cosmic', 12: 'Soul Broker'}, '#7affb0', 'p128/fm/repaint')
    if w == 'apo':
        add('bm.apel', {10: 'Ethereal', 11: 'Wraithfire'}, '#7affb0', 'p99/apo_now')
    if w == 'sovereign':
        add('bm.xvub', SOV, '#ff6a5a')
    if w == 'vexis':
        import phase243 as P243
        add('bm.xbub', {i: _cap(n.replace('the ', '')) for i, n in P243.FORM_NAME.items() if i}, P243.COL)
    if w == 'lightbringer':
        add('bm.lhoph', {1: 'Ophanim'}, '#fff0a0')
    if w == 'mireling':
        add('bm.mlub', {1: 'Full-Grown'}, '#e0384a')
    if w == 'gdoodle':
        add('bm.gqform', GOOSE, '#ffd75a', 'p99/gdoodle_now')
    if w == 'ferro':
        import phase271 as P271
        import phase125 as P125
        add('bm.fqo', {i: P125.WHO[f][0] for i, f in enumerate(getattr(P271, 'FERRO_ORDER', []), 1)}, '#8a7aff')
    lines = lambda sets: ([f'scoreboard players set @s {o} {sets.get(o, 0)}' for o in objs] + [f'function bm:{a}' for a in applies])
    res = [(nm, col, lines(sets)) for nm, col, sets in out]
    if w == 'dragon':                       # (the Doodle Mob: each mob form is its own switch, as its wardrobe's rows)
        import phase263 as P263
        res += [(P263.NAME[f], P263.FCOL[f], [f'function bm:p263/to/{f}']) for f in P263.FORMS]
        return [('Their own form', 'white', lines({}) + ['function bm:p263/to/dragon'])] + res
    return [('Their own form', 'white', lines({}))] + res if res else []


# ------------------------------------------------------------------------------------------------ the figurines
def _rp_items(G):
    d = os.path.join(G.OUTROOT, 'BlackMarket_RP', 'assets', 'bm', 'items')
    if not os.path.isdir(d):
        return None, d
    return {f[:-5] for f in os.listdir(d) if f.endswith('.json')}, d


def case_plan(G):
    """{item: (name, colour, [part models], [looks (name, colour, k)], [forms (name, colour, ('sfx', s) | ('ef', v))], combos)} -
    combos[(l, f)] = per part: (model, cmd strings or None, floats or None)"""
    import phase134 as P134
    import phase68 as P68
    import phase99 as P99
    import rigpet
    import elemforms as EF
    have, d = _rp_items(G)
    if have is None:
        print(f'3.2t try-on: no built resource pack at {d} - the figurines offer no looks (build it with gen_rp.py first)')
        return {}
    jcache = {}

    def cmd_ok(model, k):                    # (Leo's and Democratus's outfits: custom_model_data strings c<k> on the same model)
        n = model.split(':', 1)[1]
        if n not in jcache:
            try: jcache[n] = open(os.path.join(d, n + '.json')).read()
            except OSError: jcache[n] = ''
        return f'"c{k}"' in jcache[n]
    ex = lambda model: model.split(':', 1)[1] in have
    item2w = {v[1]: w for w, v in P68.KINDS.items()}
    plan = {}
    for iid, (name, parts) in P134.figures().items():
        if iid in P134.BAKE_ONLY or iid not in item2w:
            continue
        w = item2w[iid]
        models = [p[0] for p in parts]
        gs = [g for g in P99.groups() if g[0] == key99(w)]
        col = P99.NAMES[key99(w)][1] if key99(w) in P99.NAMES else PALE
        lk = []
        if len(gs) == 1:                     # (Emma's three groups are her own way - her figurine keeps her own look)
            for k, (nm, c) in gs[0][4].items():
                if any(ex(f'{m}_c{k}') or (w in ('leo', 'demo') and cmd_ok(m, k)) for m in models):
                    lk.append((nm, c, k))
        fm = []
        C = rigpet.CFGS.get(w)
        if C is not None and C.FORM and any(ex(m + C.FORM[1]) for m in models):
            fm.append((_form_label(C.FORM[2]), C.COL, ('sfx', C.FORM[1])))
        if key99(w) in EF.FOL:
            fm += [('Ethereal', EF.ETH_C, ('ef', 1)), ('Wraithfire', EF.WR_C, ('ef', 2))]
        if not lk and not fm:
            continue
        L = [('Their own look', 'white', 0)] + lk
        F = ([('Their own form', 'white', None)] + fm) if fm else [('', 'white', None)]
        combos = {}
        for li, (_n, _c, k) in enumerate(L):
            for fi, (_n2, _c2, spec) in enumerate(F):
                row = []
                for m in models:
                    mm, cmd, fl = m, None, None
                    if spec and spec[0] == 'sfx' and ex(m + spec[1]):
                        mm = m + spec[1]
                    if spec and spec[0] == 'ef':
                        fl = float(spec[1])
                    if k:
                        if ex(f'{mm}_c{k}'): mm = f'{mm}_c{k}'
                        elif mm == m and w in ('leo', 'demo') and cmd_ok(m, k): cmd = f'c{k}'
                    row.append((mm, cmd, fl))
                combos[(li, fi)] = row
        plan[iid] = (name, col, models, L, F, combos)
    return plan


# ------------------------------------------------------------------------------------------------ the pure reads, for anchors too
def twin_reads(G):
    """every `execute as @a[..] if score @s bm.pid = #X bm.pid [if/unless ...] run scoreboard players <set|add #fake ..|operation
    #fake .. = @s ..>` - a follower reading its owner into a fake player - gets a twin asking the frames' anchors (a framed
    follower's owner). Only those: a read with no side effect on anyone. -> how many"""
    import re
    pat = re.compile(r'^execute as @a(\[[^ ]*\])? (if score @s bm\.pid = #\w+ bm\.(?:pid|rng)(?: (?:if|unless) .*?)? run scoreboard players '
                     r'(?:operation #\w+ \S+ = @s \S+|set #\w+ \S+ -?\d+|add #\w+ \S+ -?\d+))$')
    # (and a call to a function that only does such reads - Emma's p78/emma_read: her ribbon, dress and outfit into #emr, #emd, #emoo)
    rd = re.compile(r'^(?:execute (?:(?:if|unless) \S+ .*? )?run )?scoreboard players (?:operation #\w+ \S+ = @s \S+|set #\w+ \S+ -?\d+|add #\w+ \S+ -?\d+)$')
    pure = {nm for nm, ls in G.FUNCS.items() if ls and all(rd.match(x) for x in ls)}
    # (the read's own filter rides along: `@a[tag=bm.emkw_o]` must stay a filter, or every anchor passes it)
    anc = lambda f: '@e[type=minecraft:armor_stand,tag=bm.ffa' + (',' + f[1:-1] if f else '') + ']'
    call = re.compile(r'^execute as @a(\[[^ ]*\])? (if score @s bm\.pid = #\w+ bm\.(?:pid|rng)(?: (?:if|unless) .*?)? run function bm:([\w/]+))$')
    n = 0
    for name, L in G.FUNCS.items():
        out = []
        for l in L:
            out.append(l)
            m = pat.match(l)
            c = call.match(l)
            if c and c.group(3) in pure:
                out.append(f'execute as {anc(c.group(1))} {c.group(2)}')
                n += 1
            elif m:
                out.append(f'execute as {anc(m.group(1))} {m.group(2)}')
                n += 1
        if name in ('p231/dress', 'p231/eth/f'):                       # (3.8g: re-dressed at home, too, by its room's own stand: the mod's bm.rma. The Gem's art skin came off)
            out = [y for x in out for y in ([x, x.replace('tag=bm.ffa]', 'tag=bm.rma]')] if 'tag=bm.ffa]' in x else [x])]
        if len(out) != len(L):
            L[:] = out
    return n


# ------------------------------------------------------------------------------------------------ generate
def _cycle(fn, base, obj, n, apply):
    """(as the holder) base/n and base/b: the number on, or back, one - round - then apply"""
    fn(f'{base}n', [f'execute unless score @s {obj} matches 0.. run scoreboard players set @s {obj} 0', f'scoreboard players add @s {obj} 1',
                    f'execute if score @s {obj} matches {n}.. run scoreboard players set @s {obj} 0', f'function bm:{apply}'])
    fn(f'{base}b', [f'execute unless score @s {obj} matches 0.. run scoreboard players set @s {obj} 0', f'scoreboard players remove @s {obj} 1',
                    f'execute if score @s {obj} matches ..-1 run scoreboard players set @s {obj} {n - 1}', f'function bm:{apply}'])


def generate(G):
    import phase68 as P68
    import phase99 as P99
    fn, title = G.fn, G.title
    say = lambda txt, col='gray': title('@s', 'actionbar', T(txt, col))
    G.FUNCS['load'][-1:-1] = [f'scoreboard objectives add {o} dummy' for o in OBJS]
    G.OBJECTIVES += OBJS
    holds = lambda i: f'*[minecraft:custom_data~{{bm:"{i}"}}]'
    st = lambda key, comp: f'data modify storage bm:ui wd.r_{key} set value {snbt(comp)}'
    note = P28.body([T('A preview: any look or form, even the locked ones - nothing is unlocked or bought, and your own follower '
                       'isn\'t changed.', 'gray')], 300)

    # ================================================================== THE FRAME
    kinds = {w: v for w, v in P68.KINDS.items()}
    nf = {'looks': 0, 'forms': 0, 'sizes': 0}
    for w, (n, _it, _h, _t, _s, _d, _sel, name, col) in kinds.items():
        L, F, Z = looks(w), forms(w), SIZE.get(w)
        nf['looks'] += max(0, len(L) - 1); nf['forms'] += max(0, len(F) - 1); nf['sizes'] += 1 if Z else 0
        base = f'p295/f/{w}'
        if L:
            for i, (_nm, _c, lines) in enumerate(L):
                fn(f'{base}/l{i}', lines)
            fn(f'{base}/l', [f'execute if score @s bm.pvl matches {i} run return run function bm:{base}/l{i}' for i in range(len(L))])
            _cycle(fn, f'{base}/l', 'bm.pvl', len(L), f'{base}/l')
        if F:
            for i, (_nm, _c, lines) in enumerate(F):
                fn(f'{base}/f{i}', lines)
            fn(f'{base}/f', [f'execute if score @s bm.pvf matches {i} run return run function bm:{base}/f{i}' for i in range(len(F))])
            _cycle(fn, f'{base}/f', 'bm.pvf', len(F), f'{base}/f')
        if Z:
            need = []
            if w in SIZE_FORM:
                o = SIZE_FORM[w]
                i = next(i for i, (_nm, _c, ls) in enumerate(F) if f'scoreboard players set @s {o} 1' in ls)
                need = [f'execute unless score @s {o} matches 1 run scoreboard players set @s bm.pvf {i}', f'execute unless score @s {o} matches 1 run function bm:{base}/f{i}']
            fn(f'{base}/z', [f'execute if score @s {Z} matches 1 run return run scoreboard players set @s {Z} 0'] + need + [f'scoreboard players set @s {Z} 1'])
        fn(f'{base}/reset', ['scoreboard players set @s bm.pvl 0', 'scoreboard players set @s bm.pvf 0'] +
           ([f'function bm:{base}/l'] if L else []) + ([f'function bm:{base}/f'] if F else []) + ([f'scoreboard players set @s {Z} 0'] if Z else []))
        # the menu (as you; the anchor tagged bm.pvsel)
        page = [f'scoreboard players set @s bm.menu {FMENU}', 'data remove storage bm:ui wd',
                f'execute unless score {ANC} bm.pvl matches 0.. run scoreboard players set {ANC} bm.pvl 0',
                f'execute unless score {ANC} bm.pvf matches 0.. run scoreboard players set {ANC} bm.pvf 0']
        btns = []
        if len(L) > 1:
            page += [f'execute if score {ANC} bm.pvl matches {i} run ' + st('look', T(nm, c, bold=True)) for i, (nm, c, _l) in enumerate(L)]
            btns += [P28.btn([T('Look › ', 'gray'), '@@RAW:r_look@@'], F_LOOK, width=150, tooltip=T(f'The next look in {name}\'s wardrobe ({len(L) - 1} in all).', 'gray')),
                     P28.btn(T('‹ Back a look', 'gray'), F_LOOKB, width=150)]
        if len(F) > 1:
            page += [f'execute if score {ANC} bm.pvf matches {i} run ' + st('form', T(nm, c, bold=True)) for i, (nm, c, _l) in enumerate(F)]
            btns += [P28.btn([T('Form › ', 'gray'), '@@RAW:r_form@@'], F_FORM, width=150, tooltip=T(f'{name}\'s next form ({len(F) - 1} in all).', 'gray')),
                     P28.btn(T('‹ Back a form', 'gray'), F_FORMB, width=150)]
        if Z:
            page += [st('size', T('Full', 'white', bold=True)), f'execute if score {ANC} {Z} matches 1 run ' + st('size', T('Companion', GOLD, bold=True))]
            btns.append(P28.btn([T('Size: ', 'gray'), '@@RAW:r_size@@'], F_SIZE, width=150, tooltip=T('Full size, or shrunk to stand beside you.', 'gray')))
        page += [st('sit', T('Sit down', 'white')), f'execute if score {ANC} bm.ffsit matches 1 run ' + st('sit', T('Stand up', 'white')),
                 st('in', T('Back into the frame', 'white')), f'execute unless score {ANC} bm.ffon matches 1 run ' + st('in', T('Out of the frame', 'white'))]
        btns += [P28.btn('@@RAW:r_sit@@', F_SIT, width=150), P28.btn('@@RAW:r_in@@', F_IN, width=150, tooltip=T('Sneak + right-click the frame does this too.', 'gray'))]
        if L or F or Z:
            btns.append(P28.btn(T('Their own look again', 'white'), F_RESET, width=150))
        page.append(f'function bm:{base}/dlg with storage bm:ui wd')
        fn(f'{base}/page', page)
        dlg = P28.multi([T(_cap(name), col, bold=True), T('  ·  in the frame', 'gray')], [note] if (L or F or Z) else [], btns, columns=2, exit_label='Done')
        fn(f'{base}/dlg', [f'$dialog show @s {P28.inline(dlg)}'])
    # (a wardrobe's _now that leaves framed followers out - the Frog's, Donado's: written when a frame's follower shared its
    #  hanger's id; an anchor has an id of its own now, so the preview's copy takes them in)
    unf = {}
    for nm in [x for x in G.FUNCS if x.startswith('p295/f/') and re.match(r'.*/[lf]\d+$', x)]:
        L_ = G.FUNCS[nm]
        for j, l in enumerate(L_):
            m_ = re.fullmatch(r'function bm:([\w/]+)', l)
            if not m_ or not any('tag=!bm.ffpet' in x for x in G.FUNCS.get(m_.group(1), [])):
                continue
            src = m_.group(1)
            if src not in unf:
                unf[src] = 'p295/now/' + src.replace('/', '_')
                fn(unf[src], [x.replace(',tag=!bm.ffpet', '') for x in G.FUNCS[src]])
            L_[j] = f'function bm:{unf[src]}'
    OUT['unfiltered'] = len(unf)
    # (as the anchor, at it) by kind
    disp = lambda what: [f'execute if score @s bm.ffk matches {v[0]} run return run function bm:p295/f/{w}/{what}' for w, v in kinds.items()
                         if (what[0] == 'l' and len(looks(w)) > 1) or (what[0] == 'f' and len(forms(w)) > 1) or (what == 'z' and w in SIZE) or what == 'reset']
    for what in ('ln', 'lb', 'fn', 'fb', 'z', 'reset'):
        fn(f'p295/f/do_{what}', disp(what))
    fn('p295/f/page', [f'execute if score {ANC} bm.ffk matches {v[0]} run return run function bm:p295/f/{w}/page' for w, v in kinds.items()])
    # the click on the frame (phase68's rot - not sneaking): the menu, where it sat them down or stood them up
    rot = G.FUNCS['p68/rot']
    k = next(i for i, l in enumerate(rot) if l.endswith('at @s run function bm:p68/toggle_sit'))
    rot[k] = rot[k].replace('function bm:p68/toggle_sit', 'function bm:p295/f/open')
    fn('p295/f/open', ['scoreboard players operation #me bm.pid = @s bm.pid', CLEAR,
                       'scoreboard players operation @e[type=minecraft:armor_stand,tag=bm.ffas,limit=1] bm.pvp = @s bm.pid',
                       'tag @e[type=minecraft:armor_stand,tag=bm.ffas,limit=1] add bm.pvsel', 'function bm:p295/f/page', 'tag @e[tag=bm.pvsel] remove bm.pvsel',
                       'playsound minecraft:entity.item_frame.rotate_item player @s ~ ~ ~ 0.6 1.3'])
    for kk in kinds:
        L_ = G.FUNCS[f'p68/spawn_{kk}']
        L_[:] = [l.replace('(Right-click the frame: sit / stand. Sneak + right-click: in / out.)',
                           '(Right-click the frame: try on looks, sit / stand. Sneak + right-click: in / out.)') for l in L_]
    # the buttons (as you)
    fn('p295/f/find', ['execute as @e[type=minecraft:armor_stand,tag=bm.ffa,distance=..12,sort=nearest] if score @s bm.pvp = #me bm.pid run return run tag @s add bm.pvsel'])
    fn('p295/f/act', [f'execute unless score @s bm.menu matches {FMENU} run return run function bm:p28/stale',
                      'scoreboard players operation #me bm.pid = @s bm.pid', 'function bm:p295/f/find',
                      f'execute unless entity {ANC} run return run ' + say('(That frame isn\'t near you any more.)'),
                      f'execute if score #act bm.pay matches {F_SIT} run function bm:p295/f/sit',
                      f'execute if score #act bm.pay matches {F_IN} run function bm:p295/f/in',
                      f'execute if score #act bm.pay matches {F_LOOK} as {ANC} at @s run function bm:p295/f/do_ln',
                      f'execute if score #act bm.pay matches {F_LOOKB} as {ANC} at @s run function bm:p295/f/do_lb',
                      f'execute if score #act bm.pay matches {F_FORM} as {ANC} at @s run function bm:p295/f/do_fn',
                      f'execute if score #act bm.pay matches {F_FORMB} as {ANC} at @s run function bm:p295/f/do_fb',
                      f'execute if score #act bm.pay matches {F_SIZE} as {ANC} at @s run function bm:p295/f/do_z',
                      f'execute if score #act bm.pay matches {F_RESET} as {ANC} at @s run function bm:p295/f/do_reset',
                      f'execute if score #act bm.pay matches {F_LOOK}..{F_RESET} at {ANC} run particle minecraft:wax_on ~ ~0.5 ~ 0.3 0.3 0.3 0 6',
                      'function bm:p295/f/page', 'tag @e[tag=bm.pvsel] remove bm.pvsel'])
    fn('p295/f/sit', [f'tag {ANC} add bm.ffas', 'function bm:p68/toggle_sit', 'tag @e[tag=bm.ffas] remove bm.ffas'])
    fn('p295/f/in', [f'tag {ANC} add bm.ffas', 'function bm:p68/toggle_on', 'tag @e[tag=bm.ffas] remove bm.ffas'])

    # ================================================================== THE CASE
    plan = case_plan(G)
    # (each figurine part, numbered: bm.dcp<i> - the look names a part by it)
    for iid in plan:
        for side in ('floor', 'wall'):
            L_ = G.FUNCS[f'p134/fig/{side}_{iid}']
            i = 0
            for j, l in enumerate(L_):
                if l.startswith('summon minecraft:item_display'):
                    assert '"bm.dcfgnew"' in l, l[:120]
                    L_[j] = l.replace('"bm.dcfgnew"', f'"bm.dcfgnew","bm.dcp{i}"', 1)
                    i += 1
    order = list(plan)
    for x, iid in enumerate(order):
        name, col, models, L, F, combos = plan[iid]
        base = f'p295/c/{x}'
        vary = [i for i in range(len(models)) if len({combos[c][i] for c in combos}) > 1]
        for (li, fi), row in combos.items():
            lines = []
            for i in vary:
                mm, cmd, fl = row[i]
                part = f'execute as @e[type=minecraft:item_display,tag=bm.dcfg,tag=bm.dcp{i},distance=..0.8] run data '
                lines.append(part + f'modify entity @s item.components."minecraft:item_model" set value "{mm}"')
                if any(combos[c][i][1] for c in combos):
                    lines.append(part + (f'modify entity @s item.components."minecraft:custom_model_data".strings set value ["{cmd}"]' if cmd else
                                         'remove entity @s item.components."minecraft:custom_model_data".strings'))
                if any(combos[c][i][2] for c in combos):
                    lines.append(part + (f'modify entity @s item.components."minecraft:custom_model_data".floats set value [{fl}f]' if fl else
                                         'remove entity @s item.components."minecraft:custom_model_data".floats'))
            fn(f'{base}/l{li}f{fi}', lines)
        fn(f'{base}/s', ['execute unless score @s bm.pvl matches 0.. run scoreboard players set @s bm.pvl 0',
                         'execute unless score @s bm.pvf matches 0.. run scoreboard players set @s bm.pvf 0'] +
           [f'execute if score @s bm.pvl matches {li} if score @s bm.pvf matches {fi} run return run function bm:{base}/l{li}f{fi}' for li, fi in combos])
        _cycle(fn, f'{base}/l', 'bm.pvl', len(L), f'{base}/s')
        _cycle(fn, f'{base}/f', 'bm.pvf', len(F), f'{base}/s')
        page = [f'scoreboard players set @s bm.menu {CMENU}', 'data remove storage bm:ui wd']
        btns = []
        if len(L) > 1:
            page += [f'execute if score {CASE} bm.pvl matches {i} run ' + st('look', T(nm, c, bold=True)) for i, (nm, c, _k) in enumerate(L)]
            btns += [P28.btn([T('Look › ', 'gray'), '@@RAW:r_look@@'], C_LOOK, width=150, tooltip=T(f'The next look from {name}\'s wardrobe ({len(L) - 1} in all).', 'gray')),
                     P28.btn(T('‹ Back a look', 'gray'), C_LOOKB, width=150)]
        if len(F) > 1:
            page += [f'execute if score {CASE} bm.pvf matches {i} run ' + st('form', T(nm, c, bold=True)) for i, (nm, c, _k) in enumerate(F)]
            btns += [P28.btn([T('Form › ', 'gray'), '@@RAW:r_form@@'], C_FORM, width=150, tooltip=T(f'{name}\'s next form ({len(F) - 1} in all).', 'gray')),
                     P28.btn(T('‹ Back a form', 'gray'), C_FORMB, width=150)]
        btns += [P28.btn(T('Show the item instead', 'white'), C_ITEM, width=150, tooltip=T('Punch the case again for the figurine.', 'gray')),
                 P28.btn(T('Their own look again', 'white'), C_RESET, width=150)]
        page.append(f'function bm:{base}/dlg with storage bm:ui wd')
        fn(f'{base}/page', page)
        dlg = P28.multi([T(_cap(name), col, bold=True), T('  ·  figurine', 'gray')], [note], btns, columns=2, exit_label='Done')
        fn(f'{base}/dlg', [f'$dialog show @s {P28.inline(dlg)}'])
    # (as the case's click box, at it) which figurine: #pvi
    fn('p295/c/which', ['scoreboard players set #pvi bm.rng -1'] +
       [f'execute if items entity {ITEM_D} contents {holds(iid)} run return run scoreboard players set #pvi bm.rng {x}' for x, iid in enumerate(order)])
    for what in ('s', 'ln', 'lb', 'fn', 'fb'):
        fn(f'p295/c/do_{what}', ['function bm:p295/c/which'] +
           [f'execute if score #pvi bm.rng matches {x} run return run function bm:p295/c/{x}/{what}' for x in range(len(order))])
    fn('p295/c/page', [f'execute as {CASE} at @s run function bm:p295/c/which'] +
       [f'execute if score #pvi bm.rng matches {x} run return run function bm:p295/c/{x}/page' for x in range(len(order))])
    # shown again (put in, punched back to the figurine, the server's restart re-show): the case's look on it
    G.FUNCS['p134/fig/show'].append('function bm:p295/c/do_s')
    sh = G.FUNCS['p134/fig/shown']
    sh[0:0] = ['scoreboard players set @s bm.pvl 0', 'scoreboard players set @s bm.pvf 0']      # (a new item: plain)
    sh[:] = [l.replace('(Punch the case to show the item instead.)', '(Punch the case: try on their looks, or show the item.)') for l in sh]
    # punched, the figurine showing: its menu (one with nothing to try on: the item, as before)
    pu = G.FUNCS['p134/fig/punch']
    k = next(i for i, l in enumerate(pu) if l.endswith('run return run function bm:p134/fig/to_item'))
    pu[k] = pu[k].replace('function bm:p134/fig/to_item', 'function bm:p295/c/punch')
    fn('p295/c/punch', ['function bm:p295/c/which', 'execute if score #pvi bm.rng matches -1 run return run function bm:p134/fig/to_item',
                        'execute on attacker run scoreboard players operation #pv bm.pid = @s bm.pid',
                        'execute as @e[type=minecraft:interaction,tag=bm.dchit] if score @s bm.pvp = #pv bm.pid run scoreboard players reset @s bm.pvp',
                        'scoreboard players operation @s bm.pvp = #pv bm.pid',
                        'tag @s add bm.pvsel', 'execute on attacker run function bm:p295/c/page', 'tag @s remove bm.pvsel',
                        'playsound minecraft:block.amethyst_block.chime block @a[distance=..16] ~ ~ ~ 0.5 1.8'])
    fn('p295/c/find', ['execute as @e[type=minecraft:interaction,tag=bm.dchit,distance=..12,sort=nearest] if score @s bm.pvp = #me bm.pid run return run tag @s add bm.pvsel'])
    fn('p295/c/act', [f'execute unless score @s bm.menu matches {CMENU} run return run function bm:p28/stale',
                      'scoreboard players operation #me bm.pid = @s bm.pid', 'function bm:p295/c/find',
                      f'execute unless entity {CASE} run return run ' + say('(That case isn\'t near you any more.)'),
                      f'execute as {CASE} at @s unless entity @e[type=minecraft:item_display,tag=bm.dcfg,distance=..0.8] run return run function bm:p295/c/gone',
                      f'execute if score #act bm.pay matches {C_ITEM} run return run function bm:p295/c/item_p',
                      f'execute if score #act bm.pay matches {C_LOOK} as {CASE} at @s run function bm:p295/c/do_ln',
                      f'execute if score #act bm.pay matches {C_LOOKB} as {CASE} at @s run function bm:p295/c/do_lb',
                      f'execute if score #act bm.pay matches {C_FORM} as {CASE} at @s run function bm:p295/c/do_fn',
                      f'execute if score #act bm.pay matches {C_FORMB} as {CASE} at @s run function bm:p295/c/do_fb',
                      f'execute if score #act bm.pay matches {C_RESET} as {CASE} at @s run function bm:p295/c/reset',
                      f'execute at {CASE} run particle minecraft:wax_on ~ ~0.6 ~ 0.2 0.25 0.2 0 6',
                      'function bm:p295/c/page', 'tag @e[tag=bm.pvsel] remove bm.pvsel'])
    fn('p295/c/gone', ['tag @s remove bm.pvsel', 'execute on attacker run ' + say('(The figurine isn\'t in that case any more.)')])
    fn('p295/c/item', ['tag @s remove bm.pvsel', 'function bm:p134/fig/to_item'])
    # (as the player who pressed it: the case swapped, then the word the punch used to give - its "on attacker" has none here)
    fn('p295/c/item_p', [f'execute as {CASE} at @s run function bm:p295/c/item',
                         'title @s actionbar ' + snbt(T('The item itself. (Punch again for the figurine.)', '#e8d29a'))])
    fn('p295/c/reset', ['scoreboard players set @s bm.pvl 0', 'scoreboard players set @s bm.pvf 0', 'function bm:p295/c/do_s'])

    # ================================================================== the routes (exact codes: these blocks are this phase's own)
    G.FUNCS['p28/act'] += [f'execute if score #act bm.pay matches {c} run return run function bm:p295/f/act' for c in range(F_SIT, F_IN + 1)]
    G.FUNCS['p28/act'] += [f'execute if score #act bm.pay matches {c} run return run function bm:p295/c/act' for c in (C_LOOK, C_LOOKB, C_FORM, C_FORMB, C_ITEM, C_RESET)]
    P28.MENU.update({'tryon_frame': FMENU, 'tryon_case': CMENU})
    tw = twin_reads(G)
    return len([w for w in kinds if looks(w) or forms(w) or w in SIZE]), nf['looks'], nf['forms'], len(plan), tw
