"""3.2h: A FULL HOUSE - three followers out, and you call a fourth.

The cap stays as it was (phase58: three at once; the Keeper of Bonds never counts - phase254). What changes is the refusal: calling a
fourth used to say "Send one home first" and stop there. Now a little card asks instead - YOUR THREE ARE OUT: each of them a button,
"Send <them> home" - and the one you press goes home, the one you called comes, and you're back on the menu of the one you called (its
own menu, out now, as its summon item's sneak + use opens it). "Never mind" (or Esc) sends nobody and takes you back to that menu too.

How: every follower's own call (phase125 WHO: its try function) asks p58/full first. Here that refusal opens p282/ask/<who> instead
(nothing else changes - every other way in, a meeting, a recruit, the vault's Raid Crew, still just says it). The card is built
when it opens: a button for each follower of yours that's out (their host, your bm.pid), in the Partner Wheel's order.
Codes: 7010 the card's menu (bm.menu), 7011.. one per follower (send that one home), 7090 never mind (its exit too).
"""
from items import T
from nbt import snbt
import phase28 as P28
import phase125 as P125

MENU = 7010
SEND0 = 7011
NEVER = 7090
GATE = 'execute if function bm:p58/full run return 0'
COL = '#ffb46a'


def generate(G):
    F, fn = G.FUNCS, G.fn
    WHO = P125.WHO
    ws = [w for w in WHO if w != 'keeper']
    assert SEND0 + len(ws) <= NEVER, ('too many followers for the full-house block', len(ws))
    idx = {w: i for i, w in enumerate(ws)}
    G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.fhw dummy']
    G.OBJECTIVES += ['bm.fhw']

    # ---- the refusal opens the card: in each follower's own call (its try function), the gate is the card's way in
    gated = 0
    for w in ws:
        tf = WHO[w][5]
        L = F.get(tf)
        if not L or GATE not in L: continue
        L[L.index(GATE)] = f'execute if function bm:p58/full run return run function bm:p282/ask/{w}'
        gated += 1
    assert gated >= 40, f'only {gated} followers\' calls ask p58/full the way the full-house card expects'

    # ---- the menu to come back to: the follower's own (phase260 wrote p260/main/<who>_<menu> - its main menu, opened as the item does)
    def menu_of(w):
        mains = sorted(n for n in F if n.startswith(f'p260/main/{w}_'))
        return mains[0] if mains else None

    def back_to(w):
        m = menu_of(w)
        return [f'function bm:{m}'] if m else []

    # ---- the card
    head = [T('A FULL HOUSE', COL, bold=True), T('  ·  three followers out', 'gray')]
    d = P28.multi(head, [P28.body(['@@RAW:r_who@@'], 280),
                         P28.body([T('Send one of them home to make room - or never mind.', 'gray')], 280)], [], columns=1, exit_label='Never mind')
    d['actions'] = '@@RAW:acts@@'
    d['exit_action'] = {'label': T('Never mind', 'gray'), 'action': {'type': 'minecraft:run_command', 'command': f'/trigger bm.act set {NEVER}'}}
    fn('p282/show', [f'$dialog show @s {P28.inline(d)}'])
    rows = []
    for v in ws:
        nm, _pr, col, host, tag, _try, home = WHO[v]
        b = P28.btn([T('Send ', 'gray'), T(nm, col, bold=True), T(' home', 'gray')], SEND0 + idx[v], width=240,
                    tooltip=T(f'{nm} goes home, and the one you called comes.', 'gray'))
        rows.append(f'execute as @e[type=minecraft:{host},tag={tag}] if score @s bm.pid = #me bm.pid run data modify storage bm:ui fh.acts append value {snbt(b)}')
    fn('p282/rows', rows)
    for w in ws:
        nm, _pr, col, *_r = WHO[w]
        who = [T('You already have three followers with you. To call ', 'white'), T(nm, col, bold=True), T(', send one of them home:', 'white')]
        fn(f'p282/ask/{w}', ['scoreboard players operation #me bm.pid = @s bm.pid', f'scoreboard players set @s bm.fhw {idx[w]}',
                             f'scoreboard players set @s bm.menu {MENU}', 'tag @s add bm.fhcard',
                             f'data modify storage bm:ui fh set value {{acts:[],r_who:{snbt(who)}}}', 'function bm:p282/rows',
                             'function bm:p282/show with storage bm:ui fh', 'return 1'])

    # ---- its buttons (as you): send that one home, call the one you asked for, and back to its menu
    # (3.4l: the owner - from the wheel, "it just closes when choosing a follower to send home": a press counted stale once anything
    #  else had set bm.menu while the card was up. The card keeps its own mark (bm.fhcard) till it's answered)
    picks = [f'execute unless score @s bm.menu matches {MENU} unless entity @s[tag=bm.fhcard] run return run function bm:p28/stale',
             'tag @s remove bm.fhcard',
             f'execute if score #act bm.pay matches {NEVER} run return run function bm:p282/never']
    for v in ws:
        picks.append(f'execute if score #act bm.pay matches {SEND0 + idx[v]} run return run function bm:p282/swap/{v}')
        fn(f'p282/swap/{v}', ['scoreboard players operation #me bm.pid = @s bm.pid', f'function bm:{WHO[v][6]}', 'function bm:p282/call'])
    fn('p282/act', picks)
    fn('p282/call', [f'execute if score @s bm.fhw matches {idx[w]} run return run function bm:p282/call/{w}' for w in ws])
    fn('p282/never', [f'execute if score @s bm.fhw matches {idx[w]} run return run function bm:p282/back/{w}' for w in ws])
    for w in ws:
        # 8.2v: After swapping a follower from Full House, summon the new one and close cleanly (do NOT pop open its menu!)
        fn(f'p282/call/{w}', ['scoreboard players operation #me bm.pid = @s bm.pid', f'function bm:{WHO[w][5]}', 'scoreboard players set @s bm.menu 0'])
        fn(f'p282/back/{w}', back_to(w) or ['scoreboard players set @s bm.menu 0'])
    F['p28/act'].append(f'execute if score #act bm.pay matches {MENU + 1}..{NEVER} run return run function bm:p282/act')
    return gated, sum(1 for w in ws if menu_of(w))
