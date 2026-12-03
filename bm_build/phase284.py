"""3.2i: THE HEIST ALARM IS GONE.

It was optional since 2.9x (off by default, switched on from the tries page for extra shares). Now there is no switch: every heist
runs as an alarm-off job always did - no alarm, no patrols, no lockdown, no Ghost contract, the bar shows Tries and the Pot - and
every win gets the clean-getaway share the alarm used to pay for keeping it quiet.
The Alarm Jammer is retired: any still carried is bought back at its price, 20 Gutter Coins each (a sweep each second, as the Void
Hinge's was). Goldtooth no longer stocks it (phase117).
The alarm's machinery stays in the build, switched off for good (bm.gval is never 1 again), so nothing that reads it can break."""


from items import T


def _cut(s, st):
    """s without the compound that opens at st (and the comma after it)"""
    d, j = 0, st
    while True:
        c = s[j]
        if c == '{': d += 1
        elif c == '}':
            d -= 1
            if d == 0: break
        j += 1
    end = j + 1
    if s[end] == ',': end += 1
    elif s[st - 1] == ',': st -= 1
    return s[:st] + s[end:]


def generate(G):
    fn, give, title = G.fn, G.give, G.title
    F = G.FUNCS
    n = 0
    # ---- the tries page: no ALARM switch, no alarm line
    for k in ('p75/lives_show', 'p122/lives_show_na'):
        s = F[k][0]
        a = s.find('{label:[{text:"ALARM: "'); assert a >= 0 or k == 'p122/lives_show_na', k     # (the Endless Vault's and the Pit's page never had it)
        if a >= 0: s = _cut(s, a)
        for lead in ('{text:"The alarm is up to you: "', '{text:"The alarm: "'):
            a = s.find(lead)
            if a >= 0: s = _cut(s, s.rfind('{type:"minecraft:plain_message"', 0, a))
        assert 'ALARM: ' not in s and 'al_txt' not in s and '"The alarm' not in s, k
        F[k][0] = s; n += 1
    # ---- no switch to press (an old page's button does nothing), and nothing turns it on
    F['p28/act'] = [l for l in F['p28/act'] if 'p90/alarm_toggle' not in l]
    for k in ('p90/alarm_toggle', 'p90/alarm_off'): F.pop(k, None)
    F['p75/pick_lives'] = [l for l in F['p75/pick_lives'] if 'bm.gval matches 1' not in l]
    F['load'][-1:-1] = ['scoreboard players set @a bm.gval 0']
    # ---- every win: the clean getaway's share
    pay = F['p70/payout_inst']
    old = ['execute if score @s bm.gval matches 1 if score #ga bm.rng matches ..49 run scoreboard players add #sh bm.rng 1',
           'execute if score @s bm.gval matches 1 run scoreboard players add #sh bm.rng 1']
    k = pay.index(old[0]); assert pay[k + 1] == old[1]
    pay[k:k + 2] = ['scoreboard players add #sh bm.rng 1']
    # ---- the rooms' signs and the crew's lines: a mistake no longer rings anything
    REPL = [(' A wrong one rings the alarm.', ''), (' - set one off and the alarm rings.', ' - set one off and it blocks the way.'),
            (' RESET puts the block back (and rings the alarm).', ' RESET puts the block back.'), (' A dead end rings the alarm.', ' A dead end sends you back.'),
            (' A wrong potion rings the alarm.', ''), (' - and the alarm rings.', '.'), (' - the alarm rings.', '.')]
    hits = 0
    for k, L in F.items():
        for i, l in enumerate(L):
            if 'alarm' not in l: continue
            for a_, b_ in REPL:
                if a_ in l: l = l.replace(a_, b_); hits += 1
            L[i] = l
    assert hits >= 7, hits
    # ---- the Alarm Jammer, bought back
    holds = '*[minecraft:custom_data~{bm:"alarm_jammer"}]'
    F['loop/second'].append(f'execute as @a if items entity @s container.* {holds} run function bm:p284/jam_refund')
    fn('p284/jam_refund', [f'execute store result score #n bm.rng run clear @s {holds}', 'scoreboard players operation #n bm.rng *= #20 bm.rng',
                           'execute store result storage bm:tmp jr.n int 1 run scoreboard players get #n bm.rng',
                           'function bm:p284/jam_refund_m with storage bm:tmp jr',
                           title('@s', 'actionbar', [T('Heists have no alarm now: Goldtooth bought your Alarm Jammer back (20 Gutter Coins each).', '#7ab0ff')])])
    fn('p284/jam_refund_m', ['$' + give('gutter_coin', '$(n)')])
    F['load'][-1:-1] = ['scoreboard players set #20 bm.rng 20']
    return n
