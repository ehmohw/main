"""3.2n: BATTLE MODES AND QUIET FOLLOWERS - the owner: "Need a few battle options implemented for every follower:
  Passive: They never attack other mobs.
  Neutral: They attack whatever mobs the player attacks (Passive, neutral, and other players included)
  Aggressive: Their current behavior, where they attack every hostile mob in range."
and "also need to be able to disable all follower particles".

Both are the player's own settings, on the Partners page (two switches beside Sort and Show), and reach every follower they
have out: each second their hosts are given their owner's mode (bm.fmode: 0 Aggressive - the default, 1 Neutral, 2 Passive)
and particle switch (tag bm.fnop).

HOW A FOLLOWER PICKS A FOE  every follower fights from its own functions, run as its host (`execute as @e[...,tag=bm.leopet]
              ... run function bm:p96/tick`), choosing foes by `type=#bm:hostile`. Those functions - every one reached from such
              a line, and reached ONLY from a follower's own (a helper a boss shares is left alone) - choose by the predicate
              bm:fm/foe instead, which asks the mode of the follower now running (#fmode, set as each root starts):
                Aggressive  #bm:hostile, as before;
                Neutral     whatever its owner hit in the last 15 seconds (bm.ptg = the owner's pid, bm.ptt the time left -
                            set by the advancement bm:fm/hit as the owner lands a blow): a cow, a villager, a player;
                Passive     nothing. Its host also deals no damage of its own (the game's own wolf AI): attack_damage x0.
QUIET         the same functions' particle lines are skipped while #fpart is 1 (the root's host carries bm.fnop), and so are the
              life moments' (arrivals, fidgets, going home: life/), by the owner of the marker playing them.
"""
import re
from items import T
from nbt import snbt

MODE_CODE, PART_CODE = 3530, 3531
MODES = [('Aggressive', '#ff6a5a', 'they attack every hostile mob in range'),
         ('Neutral', '#ffd36a', 'they attack whatever you attack - any mob, or a player'),
         ('Passive', '#8ad8a0', 'they never attack')]
HUNT = 15                      # (seconds a mob you hit stays your followers' foe, in Neutral)
CALL = re.compile(r'function bm:([\w/.-]+)')


def generate(G):
    import phase125
    import phase28 as P28
    F, fn = G.FUNCS, G.fn
    WHO = phase125.WHO
    pets = {tag for (_n, _p, _c, _h, tag, *_r) in WHO.values()}
    hosts = sorted({h for (_n, _p, _c, h, *_r) in WHO.values()})

    # ---------------------------------------------------------------- the call graph
    callers = {}
    for f, L in F.items():
        for l in L:
            for g in CALL.findall(l):
                callers.setdefault(g, set()).add(f)
    # (a function named in JSON - an advancement's reward, a tag - is called from outside)
    outside = set()
    for rel, (_site, obj) in G.JSITE.items():
        outside |= set(re.findall(r'bm:([\w/.-]+)', str(obj)))
    # ---------------------------------------------------------------- the roots: run as a follower's own host
    roots = set()
    pet_re = re.compile(r'as @e\[[^\]]*tag=(bm\.\w+)[^\]]*\]')
    for f, L in F.items():
        for l in L:
            if 'run function bm:' not in l: continue
            m = pet_re.search(l)
            if not m or m.group(1) not in pets: continue
            tail = l[m.end():]
            if ' as ' in tail or ' on ' in tail: continue          # (someone else runs it)
            g = l.rsplit('run function bm:', 1)[1].split(' ')[0]
            if g in F: roots.add(g)
    # ---------------------------------------------------------------- the domain: reached from the roots, and only from the domain
    dom = set(roots)
    stack = list(roots)
    while stack:
        f = stack.pop()
        for l in F[f]:
            for g in CALL.findall(l):
                if g in F and g not in dom and ' as @' not in l.split('function bm:' + g)[0][-200:]:
                    dom.add(g); stack.append(g)
    changed = True
    while changed:
        changed = False
        for f in list(dom - roots):
            if f in outside or any(c not in dom for c in callers.get(f, ())):
                dom.discard(f); changed = True
    # (life moments are their own: below)
    dom = {f for f in dom if not f.startswith('life/') and not f.startswith('fm/')}

    # ---------------------------------------------------------------- the predicate
    fixed = lambda n: {'type': 'minecraft:score', 'target': {'type': 'minecraft:fixed', 'name': n}, 'score': 'bm.rng'}
    mode_is = lambda v: {'condition': 'minecraft:int_value_check', 'value': fixed('#fmode'), 'test': {'min': v, 'max': v}}
    G.wjson('bm/predicate/fm/foe.json', {'condition': 'minecraft:any_of', 'terms': [
        {'condition': 'minecraft:all_of', 'terms': [mode_is(0), {'condition': 'minecraft:entity_properties', 'entity': 'this',
                                                                 'predicate': {'minecraft:entity_type': '#bm:hostile'}},
                                                    {'condition': 'minecraft:inverted', 'term': {'condition': 'minecraft:entity_properties', 'entity': 'this',
                                                     'predicate': {'minecraft:nbt': '{Tags:["bm.named"]}'}}}]},
        {'condition': 'minecraft:all_of', 'terms': [mode_is(1), {'condition': 'minecraft:entity_scores', 'entity': 'this',
                                                                 'scores': {'bm.ptg': {'min': fixed('#fmp'), 'max': fixed('#fmp')}}}]}]})
    n_sel = n_part = 0
    gate = 'unless score #fpart bm.rng matches 1 '
    for f in dom:
        L = F[f]
        for i, l in enumerate(L):
            if 'type=#bm:hostile' in l:
                n_sel += l.count('type=#bm:hostile')
                l = l.replace('type=#bm:hostile', 'predicate=bm:fm/foe')
            l2 = quiet(l, gate)
            if l2 != l: n_part += 1
            L[i] = l2
    head = ['execute store result score #fmode bm.rng run scoreboard players get @s bm.fmode',
            'scoreboard players operation #fmp bm.rng = @s bm.pid',
            'execute store result score #fpart bm.rng if entity @s[tag=bm.fnop]']
    for r in roots:
        L = F[r]
        k = 0
        while k < len(L) and L[k].startswith('#'): k += 1
        L[k:k] = head
    # ---------------------------------------------------------------- life moments: quiet by their owner
    lt = [f for f in F if f.startswith('life/')]
    for f in lt:
        F[f][:] = [quiet(l, gate) for l in F[f]]
    if 'life/tick' in F:
        F['life/tick'][0:0] = ['execute store result score #fpart bm.rng if entity @s[tag=bm.fnop]']      # (as each moment's marker)
    # (each moment's marker: its follower's owner chose quiet -> the marker carries bm.fnop; life/<W>/... runs as it)
    import life
    G.FUNCS['loop/second'].append('execute if entity @e[type=minecraft:marker,tag=bm.lfa,tag=!bm.fnop,limit=1] as @a[scores={bm.pid=1..}] run function bm:fm/mark_moments')
    fn('fm/mark_moments', ['scoreboard players operation #me bm.pid = @s bm.pid',
                           'execute if entity @s[tag=bm.fnopp] as @e[type=minecraft:marker,tag=bm.lfa] if score @s bm.pid = #me bm.pid run tag @s add bm.fnop'] +
       [f'execute if entity @s[tag=bm.fnp_{w}] as @e[type=minecraft:marker,tag=bm.lfa_{w}] if score @s bm.pid = #me bm.pid run tag @s add bm.fnop'
        for w in sorted(set(WHO) & set(life.HOSTS))])

    # ---------------------------------------------------------------- the settings, onto the hosts (each second)
    G.wjson('bm/tags/entity_type/fm_hosts.json', {'values': [f'minecraft:{h}' for h in hosts]})
    G.OBJECTIVES += ['bm.fmode', 'bm.ptg', 'bm.ptt']
    F['load'][-1:-1] = ['scoreboard objectives add bm.fmode dummy', 'scoreboard objectives add bm.ptg dummy', 'scoreboard objectives add bm.ptt dummy']
    sel = '@e[type=#bm:fm_hosts,scores={bm.pid=1..}]'
    pet_any = ','.join([])
    fn('fm/push', ['scoreboard players operation #me bm.pid = @s bm.pid',
                   'execute store result score #fmv bm.rng run scoreboard players get @s bm.fmode',
                   'execute store result score #fnp bm.rng if entity @s[tag=bm.fnopp]',
                   'tag @s add bm.fmme', f'execute as {sel} if score @s bm.pid = #me bm.pid run function bm:fm/host', 'tag @s remove bm.fmme'])
    # (its particles: off for all of yours - the Partners page - or for this one - its own Settings page, tag bm.fnp_<w> on you)
    fn('fm/host', ['execute unless function bm:fm/is_pet run return 0',
                   'scoreboard players operation @s bm.fmode = #fmv bm.rng',
                   'scoreboard players operation #fnq bm.rng = #fnp bm.rng',
                   'function bm:fm/one',
                   'execute if score #fnq bm.rng matches 1 run tag @s add bm.fnop', 'execute if score #fnq bm.rng matches 0 run tag @s remove bm.fnop',
                   'execute if score #fmv bm.rng matches 2 unless entity @s[tag=bm.fmpas] run function bm:fm/pas_on',
                   'execute unless score #fmv bm.rng matches 2 if entity @s[tag=bm.fmpas] run function bm:fm/pas_off'])
    one = []
    for w, (_n, _p, _c, _h, tag, *_r) in sorted(WHO.items()):
        one.append(f'execute if entity @s[tag={tag}] if entity @a[tag=bm.fmme,tag=bm.fnp_{w},limit=1] run return run scoreboard players set #fnq bm.rng 1')
    fn('fm/one', one + ['return 0'])
    fn('fm/is_pet', [f'execute if entity @s[tag={t}] run return 1' for t in sorted(pets)] + ['return fail'])
    fn('fm/pas_on', ['tag @s add bm.fmpas', 'attribute @s minecraft:attack_damage modifier add bm:fm_passive -1 add_multiplied_total',
                     'data remove entity @s angry_at', 'data modify entity @s anger_end_time set value 0L'])
    fn('fm/pas_off', ['tag @s remove bm.fmpas', 'attribute @s minecraft:attack_damage modifier remove bm:fm_passive'])
    G.FUNCS['loop/second'].append('execute as @a[scores={bm.pid=1..}] run function bm:fm/push')
    # ---------------------------------------------------------------- Neutral: what you hit becomes your followers' foe
    G.wjson('bm/advancement/fm/hit.json', {'criteria': {'hit': {'trigger': 'minecraft:player_hurt_entity'}}, 'rewards': {'function': 'bm:fm/hit'}})
    fn('fm/hit', ['advancement revoke @s only bm:fm/hit',
                  'execute unless score @s bm.fmode matches 1 run return 0',
                  'scoreboard players operation #me bm.pid = @s bm.pid', 'tag @s add bm.fmme',
                  'execute as @e[distance=..10,tag=!bm.fmme,nbt={HurtTime:10s}] unless function bm:fm/mine run function bm:fm/mark',
                  'tag @s remove bm.fmme'])
    fn('fm/mine', ['execute if score @s bm.pid = #me bm.pid if function bm:fm/is_pet run return 1', 'return fail'])
    fn('fm/mark', ['scoreboard players operation @s bm.ptg = #me bm.pid', f'scoreboard players set @s bm.ptt {HUNT}'])
    G.FUNCS['loop/second'] += ['scoreboard players remove @e[scores={bm.ptt=1..}] bm.ptt 1',
                               'execute as @e[scores={bm.ptt=0}] run function bm:fm/forget']
    fn('fm/forget', ['scoreboard players reset @s bm.ptg', 'scoreboard players reset @s bm.ptt'])

    # ---------------------------------------------------------------- the two switches, on the Partners page
    op = F['p179/w/open']
    k = op.index('function bm:p179/w/show with storage bm:tmp pw')
    add = lambda b: f'data modify storage bm:tmp pw.acts append value {snbt(b)}'
    btns = []
    for v, (nm, col, what) in enumerate(MODES):
        nxt = MODES[(v + 1) % 3][0]
        b = P28.btn([T('⚔ Battle: ', 'gray'), T(nm, col, bold=True)], MODE_CODE, width=150,
                    tooltip=T(f'Your followers\' battle mode: {nm} - {what}. (Press: {nxt})', 'gray'))
        btns.append((f'if score @s bm.fmode matches {v}' if v else 'unless score @s bm.fmode matches 1..2', b))
    p_on = P28.btn([T('✨ Particles: ', 'gray'), T('On', 'white', bold=True)], PART_CODE, width=150,
                   tooltip=T('Your followers\' particles are on (press: turn them all off)', 'gray'))
    p_off = P28.btn([T('✨ Particles: ', 'gray'), T('Off', '#8a8a8a', bold=True)], PART_CODE, width=150,
                    tooltip=T('Your followers\' particles are off (press: turn them back on)', 'gray'))
    op[k:k] = [f'execute {c} run ' + add(b) for c, b in btns] + \
              ['execute unless entity @s[tag=bm.fnopp] run ' + add(p_on), 'execute if entity @s[tag=bm.fnopp] run ' + add(p_off)]
    # (no partners on the wheel - a follower called by its own item still fights by your mode: the page keeps both switches)
    pre = 'execute unless data storage bm:tmp pw.acts[0] run return run dialog show @s '
    e = next(j for j, l in enumerate(op) if l.startswith(pre))
    dlg = op[e][len(pre):]
    assert dlg.count('actions:[') == 1, 'p179/w/open: the no-partners page changed shape'
    pc = [('unless entity @s[tag=bm.fnopp]', p_on), ('if entity @s[tag=bm.fnopp]', p_off)]
    fn('fm/empty', [f'execute {c} {q} run return run dialog show @s ' + dlg.replace('actions:[', f'actions:[{snbt(b)},{snbt(pb)},', 1)
                    for c, b in btns for q, pb in pc])
    op[e] = 'execute unless data storage bm:tmp pw.acts[0] run return run function bm:fm/empty'
    act = F['p259/w/act']
    assert act[-1] == 'function bm:p28/stale', act[-1]
    act[-1:-1] = [f'execute if score #act bm.pay matches {MODE_CODE} run return run function bm:fm/mode',
                  f'execute if score #act bm.pay matches {PART_CODE} if entity @s[tag=bm.fnopp] run return run function bm:fm/part_on',
                  f'execute if score #act bm.pay matches {PART_CODE} run return run function bm:fm/part_off']
    click = 'playsound minecraft:ui.button.click player @s ~ ~ ~ 0.5 1.4'
    say = lambda parts: 'tellraw @s ' + snbt([T('[', 'dark_gray'), T('Partners', '#b48cff', bold=True), T('] ', 'dark_gray')] + parts)
    fn('fm/mode', ['scoreboard players add @s bm.fmode 1', 'execute unless score @s bm.fmode matches 0..2 run scoreboard players set @s bm.fmode 0', click] +
       [f'execute if score @s bm.fmode matches {v} run ' + say([T('Battle mode: ', 'gray'), T(nm, col, bold=True), T(f' - {what}.', 'gray')])
        for v, (nm, col, what) in enumerate(MODES)] + ['function bm:fm/push', 'function bm:p179/w/open'])
    fn('fm/part_off', ['tag @s add bm.fnopp', click, say([T('Follower particles off.', 'gray')]), 'function bm:fm/push', 'function bm:p179/w/open'])
    fn('fm/part_on', ['tag @s remove bm.fnopp', click, say([T('Follower particles on.', 'gray')]), 'function bm:fm/push', 'function bm:p179/w/open'])
    return len(roots), len(dom), n_sel, n_part


def quiet(l, gate):
    """a particle line, run only while #fpart isn't 1"""
    pre = '$' if l.startswith('$') else ''
    b = l[len(pre):]
    if b.startswith('particle '):
        return f'{pre}execute {gate}run {b}'
    if b.startswith('execute ') and ' run particle ' in b and gate not in b:
        return f'{pre}execute {gate}{b[len("execute "):]}'
    return l
