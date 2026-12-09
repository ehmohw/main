"""3.2p: EMMA'S MENU, TIDIED - the owner: "since Emma's menu is getting very complex, let's make it more intuitive and easier to
navigate."

Over the versions her ribbon's menu grew one flat page of 13-14 buttons (five buffs, three battle styles, flying, her look, her
wardrobe, settings, home, back) under a paragraph of rules, and her Wraithfire Form's own on / off had gone to her Settings page.
Now (built last, from the menu as every earlier phase left it):

  THE MAIN PAGE   what she's doing now in a line or two, then her buttons in groups:
                  (Wraithfire)  Wraithfire Form: on/off · Fly with me · Buff: X › · Battle style: Y › · Look: Z
                  (both)        Buff: X › (her everyday self) · Wardrobe › · Settings › · Send her home
  BUFF ›          the five, the one she's on ticked; picking one comes back to the main page
  BATTLE STYLE ›  the three, ticked, each with what it does; picking one comes back too
  Esc on a sub-page (« Back) returns to the main page; on the main page it closes - or goes back to the Partners page,
  as before, when you came from there.

Codes (her block 7301-7317, all routed by p57/act): 7315 Buff ›, 7316 Battle style ›, 7317 « Back. The older ones keep their
meaning, so every other way in (the Settings page's own proxies) still works.
"""
import re
from items import T
from nbt import snbt, Int
import phase28 as P28
import phase57 as P57
import phase130 as P130

C_BUFFS, C_STYLES, C_BACK = 7315, 7316, 7317
PINK, SOUL = P57.PINK, P130.SOUL
BUFF_TIP = {1: 'Speed + Jump Boost', 2: 'Strength', 3: 'Resistance', 4: 'Regeneration + quick heals', 5: 'Haste: dig and chop faster'}


def _split(arr):
    """the top-level {...} objects of an SNBT list body"""
    out, depth, start, q = [], 0, None, None
    for i, ch in enumerate(arr):
        if q:
            if ch == '\\': continue
            if ch == q and arr[i - 1] != '\\': q = None
            continue
        if ch in '"\'': q = ch
        elif ch in '{[':
            if depth == 0 and ch == '{': start = i
            depth += 1
        elif ch in '}]':
            depth -= 1
            if depth == 0 and start is not None: out.append(arr[start:i + 1]); start = None
    return out


def _block(s, key):
    """the balanced {...} or [...] after `key:` in s"""
    k = s.index(key + ':') + len(key) + 1
    open_ = s[k]; close = '}' if open_ == '{' else ']'
    depth, q = 0, None
    for i in range(k, len(s)):
        ch = s[i]
        if q:
            if ch == q and s[i - 1] != '\\': q = None
            continue
        if ch == '"': q = ch
        elif ch == open_: depth += 1
        elif ch == close:
            depth -= 1
            if depth == 0: return s[k:i + 1]
    raise ValueError(key)


def generate(G):
    F, fn = G.FUNCS, G.fn
    lines = [l for l in F['p57/menu_show'] if l]
    assert len(lines) == 2 and 'bm.pw0 matches 1' in lines[0], 'Emma\'s menu: expected its two ways (from Partners, and not)'
    acts = {}
    for b in _split(_block(lines[1], 'actions')[1:-1]):
        m = re.search(r'/trigger bm\.act set (\d+)', b)
        if m: acts.setdefault(int(m.group(1)), b)
    for code in (7306, 7309):
        assert code in acts, f'Emma\'s menu lost its button {code}'
    settings = next((b for c, b in acts.items() if 'Settings' in b), None)
    assert settings, 'Emma\'s menu: no Settings button to keep'
    exit_partners = _block(lines[0], 'exit_action')
    W = 150
    wide = lambda b: re.sub(r'(?<=[{,])width:\d+', f'width:{W}', b)
    wardrobe = wide(acts[7306]).replace('label:{text:"Wardrobe"', 'label:{text:"Wardrobe ›"', 1)
    home, settings = wide(acts[7309]), wide(settings)

    def page(title_bit, bodies, buttons, exit_snbt=None):
        d = P28.multi([T("Emma's Ribbon", PINK, bold=True)] + ([T('  ·  ' + title_bit[0], title_bit[1])] if title_bit else []), bodies, [], columns=2)
        s = snbt(d)
        s = s.replace('actions:[]', 'actions:[' + ','.join(buttons) + ']', 1)
        if exit_snbt: s = re.sub(r'exit_action:\{label:"Close"\}', 'exit_action:' + exit_snbt, s, count=1)
        return s
    back_exit = snbt({'label': T('« Back', 'gray'), 'tooltip': T('Back to her menu', 'gray'), 'width': Int(W),
                      'action': {'type': 'minecraft:run_command', 'command': f'/trigger bm.act set {C_BACK}'}})
    b = lambda label, code, tip: snbt(P28.btn(label, code, tooltip=T(tip, 'gray'), width=W))
    buff_btn = b([T('✦ Buff: ', 'gray'), T('$(mode)', 'white', bold=True), T(' ›', 'gray')], C_BUFFS, 'Pick what she does for you - Speed, Offense, Defense, Healing or Mining.')

    # ---- the main pages (macros: $(mode) $(c) $(st) $(sty) $(ch) $(look), as p57/menu sets them)
    base_body = [P28.body([T('Buff: ', 'gray'), T('$(mode)', 'white', bold=True), T('     Charge: ', 'gray'), T('$(c)%', 'white', bold=True)]),
                 P28.body([T('Charged to 100% with monsters near, she takes her Ethereal Form and fights.', 'dark_gray')])]
    base_btns = [buff_btn, wardrobe, settings, home]
    wf_body = [P28.body([T('Wraithfire Form: ', 'gray'), T('$(st)', SOUL, bold=True), T('     Charge: ', 'gray'), T('$(ch)%', 'white', bold=True)]),
               P28.body([T('Buff: ', 'gray'), T('$(mode)', 'white', bold=True), T(' (level II)     Style: ', 'gray'), T('$(sty)', '$(styc)', bold=True),
                         T('     Look: ', 'gray'), T('$(look)', SOUL, bold=True)], 300)]
    wf_btns = [b([T('Wraithfire Form: ', 'gray'), T('$(st)', SOUL, bold=True)], 7307,
                 'On: she stays ethereal and fights hard - crescents, lances, a ward round you, charged attacks - and can carry you. Off: her usual self.'),
               b(T('Fly with me', SOUL, bold=True), P130.C_FLY, 'She lifts you from behind and flies you. Sneak to land. (Or sneak + right-click her empty-handed.)'),
               buff_btn,
               b([T('⚔ Style: ', 'gray'), T('$(sty)', '$(styc)', bold=True), T(' ›', 'gray')], C_STYLES, 'How she fights: Guardian, Huntress or Tempest.'),
               b([T('Look: ', 'gray'), T('$(look)', SOUL, bold=True)], P130.C_LOOK,
                 'Press to change how she looks in the form: her armour, her dress or her Ethereal white - her wings and flying stay.'),
               wardrobe, settings, home]
    for name, bodies, btns, sub in (('p57/menu_show', base_body, base_btns, None), ('p127/em/menu_show', wf_body, wf_btns, ('the Wraithfire Heart', SOUL))):
        F[name] = [f'$execute if score @s bm.pw0 matches 1 run dialog show @s {page(sub, bodies, btns, exit_partners)}',
                   f'$execute unless score @s bm.pw0 matches 1 run dialog show @s {page(sub, bodies, btns)}']

    # ---- Buff ›: the five, hers ticked
    buffs = []
    for cur in P57.MODES:
        btns = [b([T('✔ ' if m == cur else '   ', 'white'), T(P57.MODES[m][0], P57.MODES[m][1], bold=True)], 7300 + m, BUFF_TIP[m]) for m in P57.MODES]
        buffs.append(f'execute if score #emm bm.rng matches {cur} run return run dialog show @s ' +
                     page(('Buff', 'white'), [P28.body([T('Every 3 seconds she buffs you, friends within 10 blocks and Cecil. With the Wraithfire Heart: level II.', 'gray')])],
                          btns, back_exit))
    fn('p57/m/buffs', ['execute store result score #emm bm.rng run scoreboard players get @e[type=minecraft:cat,tag=bm.emsel2,limit=1] bm.emm'] + buffs)
    # ---- Battle style ›: the three, hers ticked (none set yet: Huntress, as her menu says)
    styles = []
    for cur, c in P130.STYLES.items():
        btns = [b([T('✔ ' if s == cur else '   ', 'white'), T(st['name'], st['col'], bold=True)], P130.C_STYLE + s - 1, st['tip']) for s, st in P130.STYLES.items()]
        tips = [P28.body([T(st['name'] + ': ', st['col'], bold=True), T(st['tip'], 'gray')], 300) for st in P130.STYLES.values()]
        styles.append(f'execute if score #sty bm.rng matches {cur} run return run dialog show @s ' + page(('Battle style', SOUL), tips, btns, back_exit))
    fn('p130/m/styles', ['execute unless score @s bm.emwf matches 1 run return run function bm:p28/stale',
                         'scoreboard players set #sty bm.rng 2', 'execute if score @s bm.emsty matches 1..3 run scoreboard players operation #sty bm.rng = @s bm.emsty'] + styles)

    # ---- the routes: her block now runs to 7317; a buff picked comes back to the page
    act = F['p57/act']
    k = act.index('tag @e[tag=bm.emsel2] remove bm.emsel2')
    act[k:k] = [f'execute if score #act bm.pay matches {C_BUFFS} run function bm:p57/m/buffs',
                f'execute if score #act bm.pay matches {C_STYLES} run function bm:p130/m/styles',
                f'execute if score #act bm.pay matches {C_BACK} run function bm:p57/menu',
                'execute if score #act bm.pay matches 7301..7305 run function bm:p57/menu']
    pa = F['p28/act']
    old = f'execute if score #act bm.pay matches {P130.C_FLY}..{P130.C_LOOK} run return run function bm:p57/act'
    assert old in pa, 'Emma\'s Wraithfire codes moved in p28/act'
    pa[pa.index(old)] = f'execute if score #act bm.pay matches {P130.C_FLY}..{C_BACK} run return run function bm:p57/act'
    return len(base_btns), len(wf_btns)
