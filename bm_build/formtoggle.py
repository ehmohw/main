"""3.4l: THE FORM OFF, ITS POWERS KEPT - Cecil, KillerWatt and Apophiss. The owner: "like Emma, give the option to turn swap every
follower's ethereal/wraithfire form off while they still keep the attack buffs". (elemforms' ten, Emma, the Guardian of the
Cosmos and the Lightbringer had their own switch, or got it in 3.4l; these three wore the gem's look with no way to take it off.)

A row in each one's wardrobe (phase99.ROWS), shown while the Ethereal Gem or the Wraithfire Heart is in him: "Ethereal: on" /
"Ethereal: hidden (powers kept)" (Wraithfire the same). Hidden, he wears his own colours again (his chosen outfit) and loses the
form's shimmer, and everything the gem does - his blows, his heals, his flight - stays. A flag on you, per follower:
bm.cpfo (Cecil), bm.kxfo (KillerWatt), bm.apfo (Apophiss); taking the gem out or giving a new one leaves it as it is."""
import re
from items import T

ETH_C, WR_C = '#9ee8ff', '#5ad0ff'
# (code: a free one in each one's wardrobe block - BUTTON_CODES 3.4k: apo 9010-9017, cecil 9890-9898, kw 9910-9917)
ROWS = {'cecil': (9890, 'bm.cpel', 'bm.cpfo', 10, 11), 'kw': (9910, 'bm.kxel', 'bm.kxfo', 10, 11), 'apo': (9010, 'bm.apel', 'bm.apfo', 10, 11)}
NAME = {'cecil': 'Cecil', 'kw': 'KillerWatt', 'apo': 'Apophiss'}
_SET = False


def setup():
    """(at import, before phase99 builds the wardrobes) the rows"""
    global _SET
    if _SET: return
    _SET = True
    import phase99 as P99
    for w, (code, el, fo, eth, wf) in ROWS.items():
        on = lambda n: f'score @s {el} matches {n}'
        hid = lambda n: f'score @s {el} matches {n} if score @s {fo} matches 1'
        P99.ROWS.setdefault(w, []).append(
            (code, 'frm', 'Ethereal / Wraithfire look', ETH_C,
             f'With the Ethereal Gem or the Wraithfire Heart in him: show the form, or hide it - his own colours, and every power the gem gives kept.',
             [(None, 'no gem / heart in him', 'dark_gray'), (on(eth), 'Ethereal: on', ETH_C), (on(wf), 'Wraithfire: on', WR_C),
              (hid(eth), 'Ethereal: hidden (powers kept)', 'gray'), (hid(wf), 'Wraithfire: hidden (powers kept)', 'gray')], f'frm/{w}/t'))
        # (4.4, the owner: "I can't take back an ethereal gem/wraithfire heart from Apophiss, nor is the toggle for his ethereal form ... in the same place as for other followers": these three gave it back only to a sneaking, empty hand)
        P99.ROWS[w].append(
            (code + 1, 'frg', 'Give back the gem / heart', WR_C, f'{NAME[w]} hands back the Ethereal Gem or the Wraithfire Heart - and is himself again.',
             [(None, 'nothing held', 'dark_gray'), (on(eth), 'the Ethereal Gem', ETH_C), (on(wf), 'the Wraithfire Heart', WR_C)] + ([(on('1..9'), 'an elemental gem', WR_C)] if w != 'apo' else []), f'frm/{w}/take'))


def generate(G):
    F, fn, say = G.FUNCS, G.fn, (lambda t, c='gray': G.title('@s', 'actionbar', T(t, c)))
    for o in ('bm.cpfo', 'bm.kxfo', 'bm.apfo'):
        F['load'][-1:-1] = [f'scoreboard objectives add {o} dummy']
        G.OBJECTIVES.append(o)
    n = 0
    # ---- the switch (as you, from the wardrobe): flipped, he's redressed, the wardrobe again
    redress = {'cecil': ['function bm:p126/gem/redress'], 'kw': ['function bm:p126/gem/redress'],
               'apo': ['scoreboard players operation #me bm.pid = @s bm.pid',
                       'execute as @e[type=minecraft:wolf,tag=bm.appet] if score @s bm.pid = #me bm.pid at @s run function bm:p144/look']}
    for w, (code, el, fo, eth, wf) in ROWS.items():
        nm = NAME[w]
        fn(f'frm/{w}/t', [f'execute unless score @s {el} matches {eth}..{wf} run return run function bm:frm/{w}/none',
                          f'execute store success score #f0 bm.rng if score @s {fo} matches 1',
                          f'execute if score #f0 bm.rng matches 1 run scoreboard players set @s {fo} 0',
                          f'execute if score #f0 bm.rng matches 0 run scoreboard players set @s {fo} 1',
                          f'execute if score @s {fo} matches 1 run ' + say(f'{nm}\'s form is hidden - his own colours, its powers still his.', 'gray'),
                          f'execute if score @s {fo} matches 0 if score @s {el} matches {eth} run ' + say(f'{nm} shows his Ethereal Form again.', ETH_C),
                          f'execute if score @s {fo} matches 0 if score @s {el} matches {wf} run ' + say(f'{nm} burns with his Wraithfire Form again.', WR_C)] +
           redress[w] + [f'function bm:p99/menu/{w}'])
        me = 'scoreboard players operation #me bm.pid = @s bm.pid'
        # (theirs of the click also turn a sit back, that a click had begun: not from a menu)
        back = {'cecil': ['function bm:p69/give_back', 'scoreboard players set @s bm.cpel 0', me, 'scoreboard players set #el bm.rng 0', 'function bm:p46/pet/dress',
                          'execute as @e[type=minecraft:wolf,tag=bm.cecilpet] if score @s bm.pid = #me bm.pid run scoreboard players set @s bm.cpch 0',
                          say('Cecil coughs up the gem and hands it back. "Fine. Poison it is - my favorite anyway."', '#b48cff')],
                'kw': ['function bm:p79/el/give_back', 'scoreboard players set @s bm.kxel 0', me, 'scoreboard players set #el bm.rng 0',
                       'execute as @e[type=minecraft:wolf,tag=bm.kxpet] if score @s bm.pid = #me bm.pid at @s run function bm:p79/el/apply',
                       say('KillerWatt sparks the gem back out into your hand - green and gold again.', '#74d462')],
                'apo': ['function bm:p144/take']}[w]
        fn(f'frm/{w}/take', [f'execute unless score @s {el} matches 1.. run return run function bm:frm/{w}/none'] + back + [f'function bm:p99/menu/{w}'])
        fn(f'frm/{w}/none', [say(f'{nm} has no Ethereal Gem or Wraithfire Heart in him to show or hide.', 'gray'), f'function bm:p99/menu/{w}'])

    # ---- CECIL: p46/pet/dress (as you, #el the element) - the wolf keeps #el for his powers (its first line); the look reads #el 0
    d = F['p46/pet/dress']
    assert 'bm.cpel = #el bm.rng' in d[0], d[0]
    d[1:1] = ['execute as @e[type=minecraft:wolf,tag=bm.cecilpet] if score @s bm.pid = #me bm.pid run tag @s remove bm.cpfo',
              'scoreboard players set #fo bm.rng 0',
              'execute if score #el bm.rng matches 10..11 as @a if score @s bm.pid = #me bm.pid if score @s bm.cpfo matches 1 run scoreboard players set #fo bm.rng 1',
              'execute if score #fo bm.rng matches 1 as @e[type=minecraft:wolf,tag=bm.cecilpet] if score @s bm.pid = #me bm.pid run tag @s add bm.cpfo',
              'execute if score #fo bm.rng matches 1 run scoreboard players set #el bm.rng 0']
    act = F['p46/pet/act']                                   # (his wisps and blue flame: the form's shimmer)
    for i, l in enumerate(act):
        if re.match(r'execute if score @s bm\.cpel matches (10|11|10\.\.11) run particle ', l):
            act[i] = l.replace('execute if score @s bm.cpel', 'execute unless entity @s[tag=bm.cpfo] if score @s bm.cpel', 1); n += 1

    # ---- KILLERWATT: his parts' models (dress_rig, flex, unflex: as the wolf) read #kellk - #kel, or 0 with the form hidden
    hide_kw = ['scoreboard players operation #kellk bm.rng = #kel bm.rng',
               'execute if score #kellk bm.rng matches 10..11 on owner if score @s bm.kxfo matches 1 run scoreboard players set #kellk bm.rng 0']
    for name in ('p79/pet/dress_rig', 'p79/flex', 'p79/unflex'):
        L = F[name]
        out = []
        for l in L:
            if 'item_model' in l and '#kel bm.rng matches' in l:
                l = l.replace('#kel bm.rng matches', '#kellk bm.rng matches'); n += 1
            out.append(l)
        k = next((i + 1 for i, l in enumerate(out) if l.startswith('scoreboard players operation #kel bm.rng = @s bm.kxel')), 0)
        out[k:k] = hide_kw
        L[:] = out
    for i, l in enumerate(F['loop/second']):                 # (his ethereal / wraithfire motes)
        m = re.match(r'execute as @e\[type=minecraft:wolf,tag=bm\.kxpet,scores=\{bm\.kxel=(10|11)\}\] at @s run particle ', l)
        if m:
            F['loop/second'][i] = l.replace(' at @s run particle ', ' at @s unless function bm:frm/kw/hid run particle ', 1); n += 1
    fn('frm/kw/hid', ['execute on owner if score @s bm.kxfo matches 1 run return 1', 'return fail'])

    # ---- APOPHISS: his look (p138/apo/dress) puts the form on with #af 10..; hidden, it doesn't
    d = F['p138/apo/dress']
    k = next(i for i, l in enumerate(d) if l.startswith('execute if score #af bm.rng matches 10.. as @e[type=minecraft:item_display,tag=bm.apsel] run function bm:p144/form'))
    d[k:k] = ['execute if entity @s[type=minecraft:player] if score @s bm.apfo matches 1 run scoreboard players set #af bm.rng 0',
              'execute unless entity @s[type=minecraft:player] on owner if score @s bm.apfo matches 1 run scoreboard players set #af bm.rng 0']
    return n
