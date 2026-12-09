"""3.2l: THE PARTNER WHEEL AND THE RAT PACK, APART AGAIN - the owner: "it looks like the partner wheel got replaced with the rat pack
in cecil's shop. Both items should be separate and live with the Fence. The partner wheel can be added to the ratpack", and
"partners can be added to the wheel, but not to the rat pack UNLESS the wheel has been added to the ratpack".

  THE WHEEL      its own item again (pwheel, phase179: the six-spoked wheel, sold by the Fence beside the Rat Pack). Partners go on
                 it as they always did (a partner's item in your off hand, use the wheel); used alone it opens the Partners page;
                 sneak + use brings them to your side. Carried, its partners count as carried (phase179's bm.pwc).
  ON THE PACK    the wheel is a Pocket thing (phase277): off hand + use the Pack, and it goes on. While it's on a Pack you carry the
                 Pack does what the wheel does - it takes partners, its Partners › page opens, sneak + use brings them, and its
                 auto-pack of followers' items works. Without the wheel on it, the Pack says so and takes no partner.
  OLD WORLDS     a player who already has partners (put on through the Pack, before 3.2l) is handed a Partner Wheel once - with the
                 Pack's Pocket auto-pack on (as it is unless switched off) it goes straight onto the Pack, and nothing's lost:
                 the partners were always kept per player, never in the item.
Runs last: every phase that adds to the Pack's use (phase184's escorts, phase249's skiff keys, phase276, phase277) has.
"""
from items import T
from nbt import snbt

PURPLE = '#b48cff'
ON = 'if score @s bm.rq_pwheel matches 1..'                 # (the wheel is on this player's Pack)


def generate(G):
    F = G.FUNCS
    fn = G.fn

    # (3.2n) THE PACK CARRIED: bm.rpc - phase277's "the Pack's things count as carried" (it was bm.pwc, which since 3.2l means the wheel)
    PK = '*[minecraft:custom_data~{bm:"partner_wheel"}]'
    F['loop/second'][0:0] = ['tag @a remove bm.rpc'] + [f'execute as @a if items entity @s {sl} {PK} run tag @s add bm.rpc' for sl in ('container.*', 'weapon.offhand', 'player.cursor')]
    # (3.2n) auto-pack never takes the wheel: it goes on the Pack only when you put it there
    kp = F['p277/ap/k_pocket']; n0 = len(kp)
    kp[:] = [l for l in kp if 'p277/ap/e_pwheel' not in l]
    assert len(kp) == n0 - 1, 'ap/e_pwheel'
    del F['p277/ap/e_pwheel']
    # (3.2n) a heist's send-home (the crew over its limit, the vault's leaving) goes home properly: a rig follower's body went with
    #  its host only if it rode it - the owner: "The GoC's model seems to get stuck ... when 3 followers are active in a heist and
    #  another one is hired. it won't disappear"
    import life
    dm = F['p89/fv/dismiss']
    k = dm.index('execute on passengers run kill @s')
    dm[k:k] = [f'execute if entity @s[{h}] run function bm:life/{w}/home_host' for w, h in sorted(life.HOSTS.items()) if f'life/{w}/home_host' in F]
    # (3.2n) no Partners › on the Pack's front page: the wheel itself, used from the Pocket, opens the Partners page
    fa = F['p277/front_acts']
    k = next(j for j, l in enumerate(fa) if '/trigger bm.act set 8661"' in l)
    del fa[k]      # (3.2n, the owner: "do away with the follower tab and just have the wheel open it" - the wheel on the Pocket, used)
    tell = lambda parts: 'tellraw @s ' + snbt([T('[', 'dark_gray'), T('Rat Pack', PURPLE, bold=True), T('] ', 'dark_gray')] + parts)

    use = F['p179/w/use']
    assert use[-1] == 'function bm:p277/open', use[-1]
    is_add = lambda l: any(k in l for k in ('function bm:p179/w/add', 'function bm:p184/wesc/add', 'function bm:p249/w/add_sk'))
    adds = [l for l in use if is_add(l) and l.startswith('execute if items entity @s weapon.offhand ')]
    import re
    slots = sorted({int(m) for l in use for m in re.findall(r'function bm:p179/w/add(\d+)\b', l)})      # (phase179's add<i>: one per partner slot)
    npw = len(slots)
    assert npw >= 40 and len(adds) >= npw, (npw, len(adds))

    # ---- the wheel's own use: the Pack's, less what only the Pack does (its handbook, its Pocket and bags), opening Partners
    wuse = [l for l in use if 'p276/hb_add' not in l and 'p277/add' not in l and 'p278/pk/add' not in l]
    wuse[-1] = 'function bm:p179/w/open'
    fn('p179/w/wuse', wuse)

    # ---- the Pack: a partner (or an escort, a skiff key) goes on only with the wheel on it; sneak + use brings them only then
    preds = []
    for l in adds:
        q = l[len('execute if items entity @s weapon.offhand '):].split(' run ', 1)[0]
        preds.append(q[2:-1] if q.startswith('*[') and q.endswith(']') else None)
    anyp = '*[' + '|'.join(p for p in preds if p) + ']'
    for i, l in enumerate(use):
        if is_add(l): use[i] = l.replace('execute if items', f'execute {ON} if items', 1)
        elif l == 'execute if predicate bm:p20/sneaking run return run function bm:p179/w/recall':
            use[i] = f'execute {ON} if predicate bm:p20/sneaking run return run function bm:p179/w/recall'
    k = next(i for i, l in enumerate(use) if is_add(l))
    use.insert(k, f'execute unless score @s bm.rq_pwheel matches 1.. if items entity @s weapon.offhand {anyp} run return run function bm:p290/nowheel')
    fn('p290/nowheel', ['playsound minecraft:block.note_block.bass player @s ~ ~ ~ 0.6 0.8',
                        tell([T('Partners go on a ', 'gray'), T('Partner Wheel', PURPLE, bold=True),
                              T('. Put one on your Rat Pack first (hold it in your off hand, use the Pack) - or use the wheel itself. The Fence sells them.', 'gray')])])

    # ---- the Pack's Partners › (its front page; the mod's screen sends the same code)
    act = F['p277/act']
    old = 'execute if score #act bm.pay matches 8661 if score @s bm.menu matches 8660 run return run function bm:p179/w/open'
    assert old in act, 'p277/act 8661'
    act[act.index(old)] = 'execute if score #act bm.pay matches 8661 if score @s bm.menu matches 8660 run return run function bm:p290/partners'
    fn('p290/partners', [f'execute {ON} run return run function bm:p179/w/open',
                         'function bm:p290/nowheel', 'function bm:p277/open'])

    # ---- the Pack's auto-pack of followers' items: only onto a wheel that's on it
    n = 0
    for name, L in F.items():
        for i, l in enumerate(L):
            if 'run function bm:p277/ap/k_fol' in l and ON not in l:
                L[i] = l.replace('execute ', f'execute {ON} ', 1); n += 1
    assert n >= 1, 'k_fol'

    # ---- older worlds: partners already on (through the Pack) - a wheel, once
    has = ['scoreboard players set #pwh bm.rng 0'] + \
          [f'execute if score @s bm.pw{i} matches 1 run scoreboard players set #pwh bm.rng 1' for i in slots] + \
          ['execute if score @s bm.pwesc matches 0.. run scoreboard players set #pwh bm.rng 1']
    fn('p290/mig', ['tag @s add bm.pwmig'] + has +
       ['execute unless score #pwh bm.rng matches 1 run return 0',
        f'execute {ON} run return 0',
        'execute if items entity @s container.* *[minecraft:custom_data~{bm:"pwheel"}] run return 0',
        G.give('pwheel'),
        tell([T('Your partners live on a ', 'gray'), T('Partner Wheel', PURPLE, bold=True),
              T(' again - here it is. It goes on your Rat Pack (Pocket) like any tool: then the Pack calls them, as before.', 'gray')])])
    F['loop/second'].append('execute as @a[tag=!bm.pwmig] run function bm:p290/mig')
    return npw
