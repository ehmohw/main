"""Phase 1.18 (part 4): THE GILDED GUTTER - the Partners' lounge behind the terrace (Gold Key or better at its gate).

- THE CONCIERGE sells three goods that change every in-game week (regular Dark Auction lots, at their opening bid
  in Medallions) and repairs the item in your main hand for 1 Medallion (a full repair; unbreakable things politely
  refused). Paid by menu - no villager trade, so no trader's offers change.
- THE RAT BANK (the Teller): Tokens, Lucky Tokens, Medallions and Trophies kept as separate balances against your
  name - safe from death, lava and thieves. Deposit everything of one kind, or take 1, 10 or all of it back as real
  items. The Dark Auction draws on your Medallion balance when your pockets run short. A Banker's Card opens the
  account anywhere. Interest is off by default (/function bm:admin/bank_interest_on: 1 Token per 50 held, paid when
  each Dark Auction closes).
The lounge gets two counters (plain blocks, so they sit right in any rotation) - nothing outside the sealed room
changes. Importing does nothing; generate(G) runs after phase30.generate."""
from nbt import snbt, B, F, Int
from items import T, ITEMS
import mgeo
import market3 as market2

W, BF = market2.W, market2.BF
# (3.2i) SAVINGS, rebuilt: on multiplayer servers the old daily interest (every in-game day, every currency, a week's catch-up)
# made money from nothing far too fast. Now: Tokens only, once an hour of the player's own play, on the least they kept all hour.
SAVE_EVERY = 3600                                    # seconds online (with the account open) between payouts
SAVE_PER = 100                                       # 1 Token for every this many kept...
SAVE_MAX = 10                                        # ...at most this many an hour (so past 1,000 kept, more earns nothing more)
SAVE_PCT = 100 // SAVE_PER
# what earns: (currency, account score, its "least this hour" score, 1 per this many, at most this many an hour, name, colour).
# Only currencies the Exchange can't turn into Tokens (Medallions, Trophies and Dread Tokens would be Token interest past the cap).
SAVE_EARN = [('token', 'bm.bk_tok', 'bm.bklo', SAVE_PER, SAVE_MAX, 'Tokens', 'gold'),
             ('lucky_token', 'bm.bk_luck', 'bm.bklol', 100, 3, 'Lucky Tokens', 'green')]
SAVE_CAP = {}                                        # (before 3.2i: each currency's own daily cap - other phases may still set these; unused)
SAVE_CAP_ELSE = 0
XS_EXTRA = []                                        # (2.84a) more account swaps: (src, n, dst, m, 'a', 'b', code, col_a, col_b, gate)
ACCT_EXTRA = []                                      # (2.84b) more buttons on the account page: (label components, code, tooltip, function)
SAVE_PER_OF = {}                                     # (before 3.2i: a currency's own rate - unused)
AUTO_SKIP = set()                                    # (3.0g) currencies auto-deposit leaves in your pockets (Royal Pearls: Ava and the Steward take them from there)
AUTO_AWAY = {}                                       # (3.1a) currencies auto-deposit takes only under a condition (its execute subcommand: Royal Pearls away from the Kingdom)
BANK = [('token', 'bm.bk_tok', 'Tokens', 'gold'), ('lucky_token', 'bm.bk_luck', 'Lucky Tokens', 'green'),
        ('medallion', 'bm.bk_med', 'Medallions', 'light_purple'), ('trophy', 'bm.bk_tro', 'Trophies', '#ffb300')]
COUNTERS = {'concierge': ([(50, BF + 1, 5), (51, BF + 1, 5), (52, BF + 1, 5)], 'minecraft:dark_oak_planks'),
            'teller': ([(58, BF + 1, 5), (59, BF + 1, 5), (60, BF + 1, 5)], 'minecraft:polished_blackstone_bricks')}
NPC = {'concierge': (41, (51.5, BF + 1, 4.5), 0, 'concierge', 'The Concierge', 'right-click: exclusive stock & repairs'),
       'teller': (42, (59.5, BF + 1, 4.5), 0, 'teller', 'The Teller', 'right-click: your Rat Bank account')}


def generate(G):
    fn, wjson, title, tellraw, give, PREFIX = G.fn, G.wjson, G.title, G.tellraw, G.give, G.PREFIX
    import phase28 as P28
    tick, fast, second, load = [], [], [], []
    ident = [F(0), F(0), F(0), F(1)]
    objs = ['bm.bk_tok dummy', 'bm.bk_luck dummy', 'bm.bk_tro dummy']
    load += [f'scoreboard objectives add {o}' for o in objs]
    G.FUNCS['admin/uninstall'][-1:-1] = [f'scoreboard objectives remove {o.split()[0]}' for o in objs]

    # ------------------------------------------------------------------ the room: two counters + two rats
    place = G.P28_PLACE
    wjson('bm/tags/block/p31_soft.json', {'values': ['#minecraft:air', 'minecraft:light', 'minecraft:red_carpet', 'minecraft:black_carpet']})
    patch = []
    for who, (cells, block) in COUNTERS.items():
        for (x, y, z) in cells:
            if not mgeo.passable((x, y, z)): raise SystemExit(f'phase31: counter cell {(x, y, z)} is {mgeo.st((x, y, z))}')
            patch.append(f'execute positioned {mgeo.rel((x + 0.5, y + 0.5, z + 0.5))} if block ~ ~ ~ #bm:p31_soft run setblock ~ ~ ~ {block}')
    fn('p31/counters', patch)
    G.P28_INSTALL.append('function bm:p31/counters')
    fin = 'execute rotated ~ 0 run tp @e[tag=bm.n18,distance=..1.5] ~ ~ ~ ~ ~'
    untag = 'tag @e[tag=bm.n18,distance=..1.5] remove bm.n18'
    for who, (lid, pos, yaw, v, nm, hint) in NPC.items():
        rat = G.rat_sprite(f'bm:rat_{v}', ['bm.e18', 'bm.n18', 'bm.rat_sprite', f'bm.g_{who}'])
        box = {'Tags': ['bm.e18', 'bm.n18', 'bm.ledger'], 'response': B(1), 'width': F(0.9), 'height': F(1.4)}
        plate = {'Tags': ['bm.e18', 'bm.n18'], 'billboard': 'center', 'view_range': F(0.2), 'default_background': B(0), 'background': Int(0x60000000),
                 'text': [T(nm, 'gold', bold=True), T('\n' + hint, 'gray')],
                 'transformation': {'left_rotation': ident, 'right_rotation': ident, 'translation': [F(0), F(1.45), F(0)], 'scale': [F(0.45)] * 3}}
        fn(f'p31/spawn/{who}', [rat, f'summon minecraft:interaction ~ ~ ~ {snbt(box)}',
                                f'scoreboard players set @e[type=minecraft:interaction,tag=bm.n18,distance=..1.5] bm.lgid {lid}',
                                f'summon minecraft:text_display ~ ~ ~ {snbt(plate)}', fin, untag])
        place(pos, yaw, f'p31/spawn/{who}', nm, region='gutter')
    op = G.FUNCS['p28/ledger/open']
    op += ['execute if score #lg bm.pay matches 41 run return run function bm:p31/conc/open', 'execute if score #lg bm.pay matches 42 run return run function bm:p31/bank/open']

    # ------------------------------------------------------------------ the Rat Bank
    near_or_card = ['execute if entity @e[type=minecraft:interaction,tag=bm.ledger,distance=..8,scores={bm.lgid=42}] run return 1',
                    'execute if items entity @s container.* *[minecraft:custom_data~{bm:"bankers_card"}] run return 1',
                    'execute if items entity @s weapon.offhand *[minecraft:custom_data~{bm:"bankers_card"}] run return 1', 'return 0']
    fn('p31/bank/can', near_or_card)
    fn('p31/bank/card', ['execute if score @s bm.rcd2 matches 1.. run return 0', 'scoreboard players set @s bm.rcd2 10', 'function bm:p31/bank/open'])
    op_lines = [f'scoreboard players set @s bm.menu {P28.MENU["bank"]}', 'data remove storage bm:ui bk']
    for cur, obj, nm, col in BANK:
        op_lines += [f'execute unless score @s {obj} matches 0.. run scoreboard players set @s {obj} 0',
                     f'execute store result storage bm:ui bk.{cur} int 1 run scoreboard players get @s {obj}']
    op_lines += ['data modify storage bm:ui bk.sv set value "Savings: none yet - the Teller in the Gilded Gutter opens one."',
                 f'execute if score @s bm.bksv matches 1 run data modify storage bm:ui bk.sv set value "Savings: open - Tokens and Lucky Tokens earn {SAVE_PCT}% an hour you play (capped)."']
    op_lines += ['data modify storage bm:ui bk.ac set value "off"', 'execute if score @s bm.bkac matches 1 run data modify storage bm:ui bk.ac set value "ON"']
    op_lines.append('function bm:p31/bank/dlg with storage bm:ui bk')
    fn('p31/bank/open', op_lines)
    # 2.80: a page per currency. The account page lists every currency with its balance (one button each); a currency's
    # page shows its icon, what's in the account and what's on you, and the four actions - and an action brings you back
    # to that page. (The four action codes per currency are the 2.76 ones, unchanged.)
    bank_code = lambda i, k: 4010 + 4 * i + k if i < 12 else 4000 + 4 * (i - 12) + k      # (3.0g: the 13th on - 4058 on were pages)
    page_code = lambda i: 4060 + i if i < 11 else 4090 + i - 11       # (2.84a: the 12th currency on - 4071 was taken)
    _codes = [bank_code(i, k) for i in range(len(BANK)) for k in range(4)] + [page_code(i) for i in range(len(BANK))]
    assert len(set(_codes)) == len(_codes) and len(BANK) <= 14, 'the Rat Bank has outgrown its codes (4000-4009 and 4091-4099 are what is left)'
    DEP_ALL, BACK, SAVE = 4071, 4072, 4073
    assert bank_code(len(BANK) - 1, 3) < page_code(0) and page_code(min(len(BANK), 11) - 1) < DEP_ALL and page_code(len(BANK) - 1) <= 4099, \
        'the Rat Bank has outgrown its codes'
    btns = [P28.btn([T(nm, col), T('   $(' + cur + ')', 'white')], page_code(i), tooltip=T(f'Deposit or take out your {nm}', 'gray'), width=150)
            for i, (cur, obj, nm, col) in enumerate(BANK)]
    btns.append(P28.btn(T('Deposit everything', 'gold'), DEP_ALL, tooltip=T('Every currency the bank keeps, from your pockets into your account', 'gray'), width=150))
    btns.append(P28.btn(T('Savings account', '#7aff7a'), SAVE, tooltip=T('Hourly interest on the Tokens and Lucky Tokens you keep here - the Teller opens one', 'gray'), width=150))
    # (2.83) THE EXCHANGE: change Tokens, Medallions and Trophies in your account up or down - at the Fence's rates both ways
    EXCH = 4074                                       # the page; 4075-4078 its four swaps
    import economy as _EC
    TPM, MPT = _EC.TOKENS_PER_MEDALLION, _EC.MEDALLIONS_PER_TROPHY
    btns.append(P28.btn(T('Exchange', '#7ad8ff'), EXCH, tooltip=T('Change Tokens, Medallions and Trophies in your account - no fee, either way', 'gray'), width=150))
    # (2.83) AUTO-DEPOSIT, on the card: once a second, every currency the bank keeps goes from your pockets into your account
    # (Tokens above 8 - a heist's fee stays on you); it rests 30 seconds after you take anything out; never in the gutter
    AUTO, KEEP_TOK = 4079, 8
    btns.append(P28.btn([T('Auto-deposit: ', '#c8ffb0'), T('$(ac)', 'white')], AUTO,
                        tooltip=T(f'While you carry the card, what the bank keeps goes straight into your account (you keep {KEEP_TOK} Tokens for fees)', 'gray'), width=150))
    btns += [P28.btn(lbl, code, tooltip=tip, width=150) for lbl, code, tip, _f in ACCT_EXTRA]
    dlg = P28.multi([T('The Rat Bank', 'gold', bold=True), T(' - your account', 'gray')],
                    [P28.body([T('Your balance is below. Currencies › to deposit or take out.', 'gray')], 300),
                     P28.body([T('$(sv)', '#7aff7a')], 300),
                     P28.body([T('Kept against your name: safe from death, lava and thieves. The Dark Auction can draw on your Medallions.', 'dark_gray')], 300)],
                    btns, columns=2)
    fn('p31/bank/dlg', [f'$dialog show @s {P28.inline(dlg)}'])
    G.FUNCS['p28/act'].append('execute if score #act bm.pay matches 4000..4099 run return run function bm:p31/bank/act')
    act = [f'execute unless score @s bm.menu matches {P28.MENU["bank"]} run return run function bm:p28/stale',
           'execute unless function bm:p31/bank/can run return run function bm:p28/stale',
           f'execute if score #act bm.pay matches {DEP_ALL} run return run function bm:p31/bank/dep_every',
           f'execute if score #act bm.pay matches {BACK} run return run function bm:p31/bank/open',
           f'execute if score #act bm.pay matches {SAVE} run return run function bm:p31/sav/btn',
           f'execute if score #act bm.pay matches {EXCH} run return run function bm:p31/bank/xpage'] + \
          [f'execute if score #act bm.pay matches {EXCH + 1 + k} run return run function bm:p31/bank/x{k}' for k in range(4)] + \
          [f'execute if score #act bm.pay matches {AUTO} run return run function bm:p31/bank/ac_toggle'] + \
          [f'execute if score #act bm.pay matches {code} run return run function bm:{f_}' for _l, code, _t, f_ in ACCT_EXTRA]
    fn('p31/bank/ac_toggle', ['execute unless function bm:p31/bank/card_on run return run ' + title('@s', 'actionbar', T('Auto-deposit works from the Banker\'s Card - carry one.', 'gray')),
                              'execute if score @s bm.bkac matches 1 run scoreboard players set @s bm.bkac 2',
                              'execute unless score @s bm.bkac matches 2 run scoreboard players set @s bm.bkac 1',
                              'execute if score @s bm.bkac matches 2 run scoreboard players set @s bm.bkac 0',
                              'playsound minecraft:ui.button.click player @s ~ ~ ~ 0.6 1.3', 'function bm:p31/bank/open'])
    fn('p31/bank/card_on', ['execute if items entity @s container.* *[minecraft:custom_data~{bm:"bankers_card"}] run return 1',
                            'execute if items entity @s weapon.offhand *[minecraft:custom_data~{bm:"bankers_card"}] run return 1', 'return 0'])
    G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.bkac dummy', 'scoreboard objectives add bm.bkag dummy']
    G.OBJECTIVES += ['bm.bkac', 'bm.bkag']
    G.FUNCS['loop/second'] += ['scoreboard players remove @a[scores={bm.bkag=1..}] bm.bkag 1',
                               'execute as @a[scores={bm.bkac=1},gamemode=!spectator] unless score @s bm.bkag matches 1.. at @s unless dimension bm:gutter if function bm:p31/bank/card_on run function bm:p31/bank/auto']
    auto = ['scoreboard players set #atot bm.pay 0']
    for cur, obj, nm, col in BANK:
        has = f'*[minecraft:custom_data~{{bm:"{cur}"}}]'
        if cur in AUTO_SKIP: continue
        if cur == 'token':
            auto += [f'execute store result score #n bm.pay run clear @s {has} 0', f'execute if score #n bm.pay matches {KEEP_TOK + 1}.. run function bm:p31/bank/auto_tok']
            continue
        if cur in AUTO_AWAY:
            fn(f'p31/bank/auto_{cur}', [f'execute store result score #n bm.pay run clear @s {has}', f'scoreboard players operation @s {obj} += #n bm.pay', 'scoreboard players operation #atot bm.pay += #n bm.pay'])
            auto.append(f'execute {AUTO_AWAY[cur]} if items entity @s container.* {has} run function bm:p31/bank/auto_{cur}')
            continue
        auto += [f'execute store result score #n bm.pay run clear @s {has}', f'scoreboard players operation @s {obj} += #n bm.pay', 'scoreboard players operation #atot bm.pay += #n bm.pay']
    # (3.5: and what lies on the ground within 8 blocks, once it can be picked up; not a raid reward still held for its owner)
    near = '@e[type=minecraft:item,distance=..8,tag=!bm.rqwd,nbt={PickupDelay:0s}]'
    ground = []
    for cur, obj, nm, col in BANK:
        if cur in AUTO_SKIP: continue
        away = AUTO_AWAY[cur] + ' ' if cur in AUTO_AWAY else ''
        ground += ['scoreboard players set #gc bm.pay 0',
                   f'execute {away}as {near} if items entity @s contents *[minecraft:custom_data~{{bm:"{cur}"}}] run function bm:p31/bank/auto_take',
                   f'scoreboard players operation @s {obj} += #gc bm.pay', 'scoreboard players operation #atot bm.pay += #gc bm.pay']
    fn('p31/bank/auto_ground', ground)
    fn('p31/bank/auto_take', ['scoreboard players set #gn bm.pay 1', 'execute store result score #gn bm.pay run data get entity @s Item.count',
                              'scoreboard players operation #gc bm.pay += #gn bm.pay', 'kill @s'])
    auto += [f'execute if entity {near} run function bm:p31/bank/auto_ground']
    auto += ['execute if score #atot bm.pay matches 1.. run playsound minecraft:block.chain.place player @s ~ ~ ~ 0.3 1.8']
    fn('p31/bank/auto', auto)
    fn('p31/bank/auto_tok', [f'scoreboard players remove #n bm.pay {KEEP_TOK}', 'execute store result storage bm:ui at.n int 1 run scoreboard players get #n bm.pay',
                             'scoreboard players operation @s bm.bk_tok += #n bm.pay', 'scoreboard players operation #atot bm.pay += #n bm.pay',
                             'function bm:p31/bank/auto_tok_m with storage bm:ui at'])
    fn('p31/bank/auto_tok_m', ['$clear @s *[minecraft:custom_data~{bm:"token"}] $(n)'])
    # the swaps, on the account (bm.bk_tok / bm.bk_med / bm.bk_tro), then back to the page
    XS = [('bm.bk_tok', TPM, 'bm.bk_med', 1, f'{TPM} Tokens', '1 Medallion'), ('bm.bk_med', 1, 'bm.bk_tok', TPM, '1 Medallion', f'{TPM} Tokens'),
          ('bm.bk_med', MPT, 'bm.bk_tro', 1, f'{MPT} Medallions', '1 Trophy'), ('bm.bk_tro', 1, 'bm.bk_med', MPT, '1 Trophy', f'{MPT} Medallions')]
    for k, (src, n, dst, m, a, b_, code, ca, cb, gate) in enumerate(XS_EXTRA):
        fn(f'p31/bank/xe{k}', ([f'{gate} run return run function bm:p31/bank/xshut'] if gate else []) +
           [f'execute unless score @s {src} matches {n}.. run return run function bm:p31/bank/xshort {{a:"{a}"}}',
            f'scoreboard players remove @s {src} {n}', f'scoreboard players add @s {dst} {m}',
            'playsound minecraft:block.chain.place player @s ~ ~ ~ 0.6 1.2',
            title('@s', 'actionbar', [T(a, ca), T(' \u2192 ', 'white'), T(b_, cb)]), 'function bm:p31/bank/xpage'])
        act.append(f'execute if score #act bm.pay matches {code} run return run function bm:p31/bank/xe{k}')
    if XS_EXTRA:
        fn('p31/bank/xshut', [title('@s', 'actionbar', T('The bank deals in Dread Tokens once the world has turned (hard mode).', 'gray')), 'function bm:p31/bank/xpage'])
    for k, (src, n, dst, m, a, b_) in enumerate(XS):
        fn(f'p31/bank/x{k}', [f'execute unless score @s {src} matches {n}.. run return run function bm:p31/bank/xshort {{a:"{a}"}}',
                              f'scoreboard players remove @s {src} {n}', f'scoreboard players add @s {dst} {m}',
                              'playsound minecraft:block.chain.place player @s ~ ~ ~ 0.6 1.6',
                              title('@s', 'actionbar', [T(a, 'gray'), T(' \u2192 ', 'white'), T(b_, 'gold')]), 'function bm:p31/bank/xpage'])
    fn('p31/bank/xshort', ['$' + title('@s', 'actionbar', T('Your account needs $(a) for that.', 'gray')), 'function bm:p31/bank/xpage'])
    xpg = P28.multi([T('The Exchange', '#7ad8ff', bold=True), T('  \u00b7  The Rat Bank', 'gray')],
                    [P28.body([T('In your account: ', 'gray'), T('$(t) Tokens', 'gold'), T('  \u00b7  ', 'dark_gray'), T('$(m) Medallions', 'light_purple'),
                               T('  \u00b7  ', 'dark_gray'), T('$(r) Trophies', '#ffb300')], 300),
                     P28.body([T(f'{TPM} Tokens make a Medallion, {MPT} Medallions a Trophy - and they break back down the same. No fee.', 'dark_gray')], 300)],
                    [P28.btn([T(f'{TPM} Tokens', 'gold'), T(' \u2192 ', 'white'), T('1 Medallion', 'light_purple')], EXCH + 1, width=150),
                     P28.btn([T('1 Medallion', 'light_purple'), T(' \u2192 ', 'white'), T(f'{TPM} Tokens', 'gold')], EXCH + 2, width=150),
                     P28.btn([T(f'{MPT} Medallions', 'light_purple'), T(' \u2192 ', 'white'), T('1 Trophy', '#ffb300')], EXCH + 3, width=150),
                     P28.btn([T('1 Trophy', '#ffb300'), T(' \u2192 ', 'white'), T(f'{MPT} Medallions', 'light_purple')], EXCH + 4, width=150)] +
                    [P28.btn([T(a, ca), T(' \u2192 ', 'white'), T(b_, cb)], code, width=150) for (src, n, dst, m, a, b_, code, ca, cb, gate) in XS_EXTRA] +
                    [P28.btn(T('\u00ab Your account', 'gray'), BACK, width=150)], columns=2)
    fn('p31/bank/xpage', [f'scoreboard players set @s bm.menu {P28.MENU["bank"]}'] +
       [f'execute unless score @s {o} matches 0.. run scoreboard players set @s {o} 0' for o in ('bm.bk_tok', 'bm.bk_med', 'bm.bk_tro')] +
       ['data remove storage bm:ui bkx', 'execute store result storage bm:ui bkx.t int 1 run scoreboard players get @s bm.bk_tok',
        'execute store result storage bm:ui bkx.m int 1 run scoreboard players get @s bm.bk_med',
        'execute store result storage bm:ui bkx.r int 1 run scoreboard players get @s bm.bk_tro', 'function bm:p31/bank/xdlg with storage bm:ui bkx'])
    fn('p31/bank/xdlg', [f'$dialog show @s {P28.inline(xpg)}'])
    for i, (cur, obj, nm, col) in enumerate(BANK):
        has = f'*[minecraft:custom_data~{{bm:"{cur}"}}]'
        act += [f'execute if score #act bm.pay matches {page_code(i)} run return run function bm:p31/bank/page_{cur}',
                f'execute if score #act bm.pay matches {bank_code(i, 0)} run return run function bm:p31/bank/dep_{cur}',
                f'execute if score #act bm.pay matches {bank_code(i, 1)} run return run function bm:p31/bank/take_{cur} {{n:1}}',
                f'execute if score #act bm.pay matches {bank_code(i, 2)} run return run function bm:p31/bank/take_{cur} {{n:10}}',
                f'execute if score #act bm.pay matches {bank_code(i, 3)} run return run function bm:p31/bank/take_all_{cur}']
        # ---- its page
        mdl = ITEMS[cur]['comps'].get('minecraft:item_model')
        icon = {'id': ITEMS[cur]['base'], 'count': Int(1), 'components': {'minecraft:item_name': T(nm, col)}}
        if mdl: icon['components']['minecraft:item_model'] = mdl
        pg = P28.multi([T(nm, col, bold=True), T('  ·  The Rat Bank', 'gray')],
                       [{'type': 'minecraft:item', 'item': icon, 'show_decorations': B(0), 'show_tooltip': B(1), 'width': Int(22), 'height': Int(22),
                         'description': {'contents': [T('In your account: ', 'gray'), T('$(n)', col, bold=True), T(chr(10) + 'On you: ', 'gray'), T('$(h)', 'white')],
                                         'width': Int(220)}}],
                       [P28.btn([T('Deposit all ', 'white'), T(nm, col), T('  ($(h))', 'gray')], bank_code(i, 0), tooltip=T(f'Every {nm[:-3] + "y" if nm.endswith("ies") else nm[:-1] if nm.endswith("s") else nm} you carry, into your account', 'gray'), width=150),
                        P28.btn(T('Take 1', 'gray'), bank_code(i, 1), width=150), P28.btn(T('Take 10', 'gray'), bank_code(i, 2), width=150),
                        P28.btn([T('Take all', 'gray'), T('  ($(n))', 'dark_gray')], bank_code(i, 3), width=150),
                        P28.btn(T('« Your account', 'gray'), BACK, width=150)], columns=2)
        fn(f'p31/bank/page_{cur}', [f'scoreboard players set @s bm.menu {P28.MENU["bank"]}', f'execute unless score @s {obj} matches 0.. run scoreboard players set @s {obj} 0',
                                    'data remove storage bm:ui bkp', f'execute store result storage bm:ui bkp.n int 1 run scoreboard players get @s {obj}',
                                    f'execute store result storage bm:ui bkp.h int 1 run clear @s {has} 0',
                                    f'function bm:p31/bank/pdlg_{cur} with storage bm:ui bkp'])
        fn(f'p31/bank/pdlg_{cur}', [f'$dialog show @s {P28.inline(pg)}'])
        # ---- deposits (quietly, for 'everything'; with a word and back to the page, for one)
        fn(f'p31/bank/depq_{cur}', [f'execute store result score #n bm.pay run clear @s {has} 0', 'execute if score #n bm.pay matches 0 run return 0',
                                    f'clear @s {has}', f'scoreboard players operation @s {obj} += #n bm.pay', 'scoreboard players operation #tot bm.pay += #n bm.pay', 'return 1'])
        fn(f'p31/bank/dep_{cur}', ['scoreboard players set #tot bm.pay 0', f'function bm:p31/bank/depq_{cur}',
                                   'execute if score #tot bm.pay matches 0 run ' + title('@s', 'actionbar', T(f'You have no {nm} on you.', 'gray')),
                                   'execute if score #tot bm.pay matches 1.. run playsound minecraft:block.chain.place player @s ~ ~ ~ 0.8 1.4',
                                   'execute if score #tot bm.pay matches 1.. run ' + title('@s', 'actionbar', [T('Deposited ', 'gray'), {'score': {'name': '#tot', 'objective': 'bm.pay'}, 'color': col}, T(f' {nm}.', 'gray')]),
                                   f'function bm:p31/bank/page_{cur}'])
        fn(f'p31/bank/take_{cur}', ['scoreboard players set @s bm.bkag 30', '$scoreboard players set #n bm.pay $(n)', f'scoreboard players operation #n bm.pay < @s {obj}',
                                    'execute if score #n bm.pay matches ..0 run ' + title('@s', 'actionbar', T(f'No {nm} in your account.', 'gray')),
                                    f'execute if score #n bm.pay matches ..0 run return run function bm:p31/bank/page_{cur}',
                                    f'scoreboard players operation @s {obj} -= #n bm.pay',
                                    'execute store result storage bm:tmp bk.n int 1 run scoreboard players get #n bm.pay',
                                    f'function bm:p31/bank/give_{cur} with storage bm:tmp bk',
                                    'playsound minecraft:block.chain.break player @s ~ ~ ~ 0.8 1.4', f'function bm:p31/bank/page_{cur}'])
        fn(f'p31/bank/take_all_{cur}', ['scoreboard players set @s bm.bkag 30', f'scoreboard players operation #n bm.pay = @s {obj}',
                                        'execute if score #n bm.pay matches ..0 run ' + title('@s', 'actionbar', T(f'No {nm} in your account.', 'gray')),
                                        f'execute if score #n bm.pay matches ..0 run return run function bm:p31/bank/page_{cur}',
                                        f'scoreboard players set @s {obj} 0', f'function bm:p31/bank/loop_{cur}',
                                        'playsound minecraft:block.chain.break player @s ~ ~ ~ 0.8 1.2', f'function bm:p31/bank/page_{cur}'])
        # hand back in stacks of 64 (16 for Trophies)
        stack_n = ITEMS[cur]['comps'].get('minecraft:max_stack_size', 64)
        fn(f'p31/bank/loop_{cur}', [f'scoreboard players set #k bm.pay {stack_n}', 'scoreboard players operation #k bm.pay < #n bm.pay',
                                    'execute store result storage bm:tmp bk.n int 1 run scoreboard players get #k bm.pay',
                                    f'function bm:p31/bank/give_{cur} with storage bm:tmp bk', 'scoreboard players operation #n bm.pay -= #k bm.pay',
                                    f'execute if score #n bm.pay matches 1.. run function bm:p31/bank/loop_{cur}'])
        fn(f'p31/bank/give_{cur}', [f'$give @s {G.item_arg(cur)} $(n)'])
    fn('p31/bank/dep_every', ['scoreboard players set #tot bm.pay 0'] + [f'function bm:p31/bank/depq_{cur}' for cur, *_r in BANK] +
       ['execute if score #tot bm.pay matches 0 run ' + title('@s', 'actionbar', T('You carry nothing the bank keeps.', 'gray')),
        'execute if score #tot bm.pay matches 1.. run playsound minecraft:block.chain.place player @s ~ ~ ~ 0.8 1.2',
        'execute if score #tot bm.pay matches 1.. run ' + title('@s', 'actionbar', [T('Deposited ', 'gray'), {'score': {'name': '#tot', 'objective': 'bm.pay'}, 'color': 'gold'}, T(' in all.', 'gray')]),
        'function bm:p31/bank/open'])
    fn('p31/bank/act', act)
    # optional interest (off by default), paid when each Dark Auction closes: as savings pay (3.2i) - 1 Token per SAVE_PER held, at
    # most SAVE_MAX - where it was once 1 per 50 with no cap at all, which grew without end with the balance
    load.append('execute unless score #interest bm.pay matches 0.. run scoreboard players set #interest bm.pay 0')
    load.append(f'scoreboard players set #{SAVE_PER} bm.pay {SAVE_PER}')
    G.FUNCS['p30/close'].append('execute if score #interest bm.pay matches 1 run function bm:p31/bank/interest')
    fn('p31/bank/interest', [f'execute as @a[scores={{bm.bk_tok={SAVE_PER}..}}] run function bm:p31/bank/interest1'])
    fn('p31/bank/interest1', ['scoreboard players operation #i bm.pay = @s bm.bk_tok', f'scoreboard players operation #i bm.pay /= #{SAVE_PER} bm.pay',
                              f'execute if score #i bm.pay matches {SAVE_MAX + 1}.. run scoreboard players set #i bm.pay {SAVE_MAX}',
                              'scoreboard players operation @s bm.bk_tok += #i bm.pay',
                              tellraw('@s', PREFIX + [T('The Rat Bank paid you ', 'gray'), {'score': {'name': '#i', 'objective': 'bm.pay'}, 'color': 'gold'}, T(' Tokens of interest.', 'gray')])])
    fn('admin/bank_interest_on', ['scoreboard players set #interest bm.pay 1',
                                  tellraw('@s', PREFIX + [T(f'Rat Bank interest ON (1 Token per {SAVE_PER}, at most {SAVE_MAX}, each Dark Auction).', 'gray')])])
    # ------------------------------------------------------------------ SAVINGS: opened at the Teller (2.82b), rebuilt in 3.2i
    # (the Banker's Card took the Teller's old job - anywhere - so reaching him now opens what only he can: a savings account.
    #  It pays in Tokens, once for every hour you play with it open (bm.bksec counts your seconds online - the server's clock
    #  and time away count for nothing), on the LEAST you kept in the bank all that hour (bm.bklo): money moved in for the payout,
    #  or passed to someone else's account, earns nothing. 1 Token per SAVE_PER, at most SAVE_MAX an hour.)
    los = [lo for _c, _o, lo, *_r in SAVE_EARN]
    load += ['scoreboard objectives add bm.bksv dummy', 'scoreboard objectives add bm.bkday dummy', 'scoreboard objectives add bm.bkint dummy',
             'scoreboard objectives add bm.bksec dummy'] + [f'scoreboard objectives add {lo} dummy' for lo in los]
    G.OBJECTIVES += ['bm.bksv', 'bm.bkday', 'bm.bkint', 'bm.bksec'] + los
    at_teller = 'entity @e[type=minecraft:interaction,tag=bm.ledger,distance=..8,scores={bm.lgid=42}]'
    mins = SAVE_EVERY // 60
    every = 'hour' if SAVE_EVERY == 3600 else f'{mins} minutes'
    earns = ' and '.join(f'{nm} (1 per {per}, up to {mx})' for _c, _o, _l, per, mx, nm, _col in SAVE_EARN)
    fn('p31/sav/btn', ['execute if score @s bm.bksv matches 1 run return run function bm:p31/sav/page',
                       f'execute if {at_teller} run return run function bm:p31/sav/open',
                       title('@s', 'actionbar', [T('Savings accounts are opened in person: ', 'gray'), T('the Teller, in the Gilded Gutter', 'gold')]),
                       'function bm:p31/bank/open'])
    fn('p31/sav/open', ['scoreboard players set @s bm.bksv 1', 'scoreboard players set @s bm.bksec 0'] + [f'scoreboard players reset @s {lo}' for lo in los] +
                       ['scoreboard players set @s bm.bkint 0',
                        'playsound minecraft:block.chiseled_bookshelf.insert player @s ~ ~ ~ 1 1.2', 'playsound minecraft:entity.villager.yes player @s ~ ~ ~ 0.6 1.4',
                        tellraw('@s', PREFIX + [T('The Teller: ', 'gold', bold=True),
                                                T(f'"A savings account, then. For every {every} you\'re about, the bank pays interest on what you kept with us '
                                                  f'the whole {every}: {earns}. Pleasure doing business."', 'gray')]),
                        'function bm:p31/sav/page'])
    rate = []
    for _c, _o, _l, per, mx, nm, col in SAVE_EARN:
        rate.append(P28.body([T(nm, col, bold=True), T(f': 1 for every {per} kept all {every}, at most {mx}. ', 'gray'),
                              T('Next on ', 'gray'), T(f'$({_c})', col), T('.', 'gray')], 300))
    sp = P28.multi([T('Savings', '#7aff7a', bold=True), T('  ·  The Rat Bank', 'gray')],
                   [P28.body([T('Open. ', '#7aff7a'), T(f'For every {every} you play, the bank pays interest on what you kept all that {every}:', 'gray')], 300)] + rate +
                   [P28.body([T('It counts the least you held during the ' + every + ', so money put in just before payday earns nothing. '
                                'Time away earns nothing either. Your other currencies are kept safe, but don\'t earn.', 'dark_gray')], 300),
                    P28.body([T('Next payout in ', 'gray'), T('$(left)', 'white'), T(' min.  Paid in so far: ', 'gray'), T('$(int)', 'white'), T('.', 'gray')], 300)],
                   [P28.btn(T('« Back to your account', 'gray'), BACK, width=200)], columns=1)
    page = [f'scoreboard players set @s bm.menu {P28.MENU["bank"]}', 'execute store result storage bm:ui sv.int int 1 run scoreboard players get @s bm.bkint',
            'execute unless score @s bm.bksec matches 0.. run scoreboard players set @s bm.bksec 0',
            f'scoreboard players set #sl bm.pay {SAVE_EVERY}', 'scoreboard players operation #sl bm.pay -= @s bm.bksec',
            'scoreboard players operation #sl bm.pay /= #60 bm.pay', 'scoreboard players add #sl bm.pay 1',
            'execute store result storage bm:ui sv.left int 1 run scoreboard players get #sl bm.pay']
    tick = ['scoreboard players add @s bm.bksec 1']
    due = ['scoreboard players set @s bm.bksec 0', 'scoreboard players set #gt bm.pay 0']
    paid = ['playsound minecraft:block.amethyst_block.chime player @s ~ ~ ~ 0.6 1.4',
            tellraw('@s', PREFIX + [T(f'Your savings earned interest this {every} - added to your Rat Bank account:', 'gray')])]
    for c, o, lo, per, mx, nm, col in SAVE_EARN:
        load.append(f'scoreboard players set #{per} bm.pay {per}')
        fill = [f'execute unless score @s {o} matches 0.. run scoreboard players set @s {o} 0',
                f'execute unless score @s {lo} matches 0.. run scoreboard players operation @s {lo} = @s {o}']
        page += fill + [f'execute store result storage bm:ui sv.{c} int 1 run scoreboard players get @s {lo}']
        tick += fill + [f'scoreboard players operation @s {lo} < @s {o}']
        due += [f'scoreboard players operation #g_{c} bm.pay = @s {lo}', f'scoreboard players operation #g_{c} bm.pay /= #{per} bm.pay',
                f'execute if score #g_{c} bm.pay matches {mx + 1}.. run scoreboard players set #g_{c} bm.pay {mx}',
                f'scoreboard players operation @s {o} += #g_{c} bm.pay', f'scoreboard players operation @s {lo} = @s {o}',
                f'scoreboard players operation @s bm.bkint += #g_{c} bm.pay', f'scoreboard players operation #gt bm.pay += #g_{c} bm.pay']
        paid.append(f'execute if score #g_{c} bm.pay matches 1.. run ' + tellraw('@s', [T('   +', col), {'score': {'name': f'#g_{c}', 'objective': 'bm.pay'}, 'color': col}, T(f' {nm}', col)]))
    due.append('execute if score #gt bm.pay matches 1.. run function bm:p31/sav/paid')
    tick.append(f'execute if score @s bm.bksec matches {SAVE_EVERY}.. run function bm:p31/sav/due')
    fn('p31/sav/page', page + ['function bm:p31/sav/pdlg with storage bm:ui sv'])
    fn('p31/sav/pdlg', [f'$dialog show @s {P28.inline(sp)}'])
    load.append('scoreboard players set #60 bm.pay 60')
    # (every second, for each saver online: count the second, and keep the least they held this hour)
    second.append('execute as @a[scores={bm.bksv=1}] at @s run function bm:p31/sav/tick')
    fn('p31/sav/tick', tick)
    fn('p31/sav/due', due)
    fn('p31/sav/paid', paid)
    fn('admin/bank_interest_off', ['scoreboard players set #interest bm.pay 0', tellraw('@s', PREFIX + [T('Rat Bank interest off.', 'gray')])])

    # ------------------------------------------------------------------ the Concierge: weekly stock + repairs
    lots = G.P30_LOTS
    pool = [i for i, l in enumerate(lots) if l[3] == 'reg' and l[0] != 'boss_key']
    second.append('scoreboard players operation #wkn bm.pay = #day bm.bm')
    second.append('scoreboard players operation #wkn bm.pay /= #7 bm.auc')
    second.append('execute unless score #cweek bm.pay = #wkn bm.pay run function bm:p31/conc/restock')
    rs = ['scoreboard players operation #cweek bm.pay = #wkn bm.pay']
    for s_ in (1, 2, 3):
        rs += [f'execute store result score #cs{s_} bm.pay run random value 0..{len(pool) - 1}']
    rs += ['execute if score #cs2 bm.pay = #cs1 bm.pay run function bm:p31/conc/bump2', 'execute if score #cs3 bm.pay = #cs1 bm.pay run function bm:p31/conc/bump3',
           'execute if score #cs3 bm.pay = #cs2 bm.pay run function bm:p31/conc/bump3', 'execute if score #cs3 bm.pay = #cs1 bm.pay run function bm:p31/conc/bump3']
    fn('p31/conc/restock', rs)
    for s_ in (2, 3):
        fn(f'p31/conc/bump{s_}', [f'scoreboard players add #cs{s_} bm.pay 1', f'execute if score #cs{s_} bm.pay matches {len(pool)}.. run scoreboard players set #cs{s_} bm.pay 0'])
    op2 = [f'scoreboard players set @s bm.menu {P28.MENU["concierge"]}', 'data remove storage bm:ui cc']
    for s_ in (1, 2, 3):
        for k, i in enumerate(pool):
            l = lots[i]
            op2.append(f'execute if score #cs{s_} bm.pay matches {k} run data modify storage bm:ui cc merge value {snbt({f"n{s_}": l[1], f"p{s_}": l[4]})}')
    op2.append('function bm:p31/conc/dlg with storage bm:ui cc')
    fn('p31/conc/open', op2)
    dlg = P28.multi([T('The Concierge', 'gold', bold=True)],
                    [P28.body([T('"This week\'s little luxuries, for our Partners. And if anything of yours is looking tired..."', 'gray', italic=True)], 300)],
                    [P28.btn([T('$(n1)', 'white'), T('  $(p1) Medallions', 'light_purple')], 5001, width=260),
                     P28.btn([T('$(n2)', 'white'), T('  $(p2) Medallions', 'light_purple')], 5002, width=260),
                     P28.btn([T('$(n3)', 'white'), T('  $(p3) Medallions', 'light_purple')], 5003, width=260),
                     P28.btn([T('Repair the item in my main hand  ', 'white'), T('1 Medallion', 'light_purple')], 5010, width=260,
                             tooltip=T('A full repair. Unbreakable things need no help.', 'gray'))], columns=1)
    fn('p31/conc/dlg', [f'$dialog show @s {P28.inline(dlg)}'])
    G.FUNCS['p28/act'].append('execute if score #act bm.pay matches 5000..5099 run return run function bm:p31/conc/act')
    ca = [f'execute unless score @s bm.menu matches {P28.MENU["concierge"]} run return run function bm:p28/stale',
          'execute unless entity @e[type=minecraft:interaction,tag=bm.ledger,distance=..8,scores={bm.lgid=41}] run return run function bm:p28/stale',
          'execute if score #act bm.pay matches 5010 run return run function bm:p31/conc/repair']
    for s_ in (1, 2, 3):
        ca.append(f'execute if score #act bm.pay matches {5000 + s_} run return run function bm:p31/conc/buy{s_}')
        b = []
        for k, i in enumerate(pool):
            b.append(f'execute if score #cs{s_} bm.pay matches {k} run return run function bm:p31/conc/sell_{i}')
        fn(f'p31/conc/buy{s_}', b)
    for i in pool:
        l = lots[i]
        fn(f'p31/conc/sell_{i}', P28.pay_lines('medallion', l[4], 'function bm:p28/back/broke {m:"%s"}' % f'That is {l[4]} Medallions, dear.') +
           [f'function bm:p30/lot/give_{i}', 'playsound minecraft:entity.villager.yes neutral @s ~ ~ ~ 0.8 1.3',
            title('@s', 'actionbar', T(f'The Concierge wraps your {l[1]} in tissue paper.', 'gold'))])
    fn('p31/conc/act', ca)
    fn('p31/conc/repair', ['execute unless items entity @s weapon.mainhand *[minecraft:max_damage] run return run ' + title('@s', 'actionbar', T('Hold something that can wear out.', 'gray')),
                           'execute if items entity @s weapon.mainhand *[minecraft:unbreakable] run return run ' + title('@s', 'actionbar', T('That will outlive us all. No repair needed.', 'gray')),
                           'execute if items entity @s weapon.mainhand *[minecraft:damage=0] run return run ' + title('@s', 'actionbar', T('Already pristine, darling.', 'gray'))] +
       P28.pay_lines('medallion', 1, 'function bm:p28/back/broke {m:"Repairs are a Medallion."}') +
       ['item modify entity @s weapon.mainhand bm:p31/repair', 'playsound minecraft:block.anvil.use player @s ~ ~ ~ 0.8 1.2',
        title('@s', 'actionbar', T('Good as new. Better, even.', 'gold'))])
    wjson('bm/item_modifier/p31/repair.json', {'function': 'minecraft:set_damage', 'damage': 1.0})

    G.FUNCS['load'][-1:-1] = load
    G.FUNCS['tick'] += tick
    f = G.FUNCS['loop/fast']
    k = f.index('scoreboard players reset @a bm.sneak')
    f[k:k] = fast
    s = G.FUNCS['loop/second']
    s[-1:-1] = second
