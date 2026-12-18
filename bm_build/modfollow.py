"""3.4p: THE FOLLOW RULES, KEPT BY THE COMPANION - a build pass (the mod's half: body/Follow.java).

Once a second every follower out runs its follow rule (p73/fol/<w>, phase73 and the followers that joined it): is its owner
online and not stopped; does its ticket still match the owner's (a newer call sent it home); is the owner within 96 blocks; and
does the owner still carry its summoning item (pockets, off hand, cursor, the Partner Wheel's carry tag) - three seconds
without it and it's stashed.

With the Companion that check is made in Java from what this pass reads out of the very rule the pack built
(bm/mod/follow.json): the host's type and tags, the ticket objective, the item, the wheel tag and the three functions it calls.
The pack's own functions still run for the moments (go home, too far, stashed); the same scores (bm.fmis, the tickets) are
kept, so the pack picks up where the mod left off and back.

A rule is taken over only when it is exactly the shape below; any other is left to the pack. Its loop/second line keeps running
without the mod: gated `unless score #follow bm.mod matches 1` (the mod sets it each tick, the pack's load resets it).
`#nofollow bm.mod 1` hands every rule back to the pack (A/B)."""
import re

GATE = 'execute unless score #follow bm.mod matches 1 '
_LINE = re.compile(r'^execute (?:unless score #[\w.]+ bm\.mtag matches 0 )?as @e\[type=([\w:]+),tag=([\w.]+)((?:,tag=![\w.]+)*)\] at @s run function bm:p73/fol/(\w+)$')
HEAD = ['execute store result score #fmode bm.rng run scoreboard players get @s bm.fmode',
        'scoreboard players operation #fmp bm.rng = @s bm.pid',
        'execute store result score #fpart bm.rng if entity @s[tag=bm.fnop]']


def shape(go, tk, far, item, pw, stash):
    have = 'run return run scoreboard players set @s bm.fmis 0'
    return HEAD + [
        'scoreboard players operation #me bm.pid = @s bm.pid',
        'tag @a remove bm.fown',
        'execute as @a if score @s bm.pid = #me bm.pid run tag @s add bm.fown',
        f'execute unless entity @a[tag=bm.fown,tag=!bm.stop] run return run function {go}',
        f'execute unless score @a[tag=bm.fown,limit=1] {tk} matches 0.. run scoreboard players set @a[tag=bm.fown,limit=1] {tk} 0',
        f'execute unless score @s {tk} matches 0.. run scoreboard players operation @s {tk} = @a[tag=bm.fown,limit=1] {tk}',
        f'execute unless score @s {tk} = @a[tag=bm.fown,limit=1] {tk} run return run function {go}',
        f'execute unless entity @a[tag=bm.fown,distance=..96] run return run function {far}',
        f'execute if entity @a[tag=bm.fown,tag=bm.gvp] {have}',
        f'execute if items entity @a[tag=bm.fown,limit=1] container.* *[minecraft:custom_data~{{bm:"{item}"}}] {have}',
        f'execute if items entity @a[tag=bm.fown,limit=1] weapon.offhand *[minecraft:custom_data~{{bm:"{item}"}}] {have}',
        f'execute if items entity @a[tag=bm.fown,limit=1] player.cursor *[minecraft:custom_data~{{bm:"{item}"}}] {have}',
        f'execute if entity @a[tag=bm.fown,tag={pw}] {have}',
        'scoreboard players add @s bm.fmis 1',
        f'execute if score @s bm.fmis matches 3.. run function {stash}',
        'tag @a remove bm.fown']


def read(ls):
    """the rule's parts, or None if it isn't the usual shape"""
    if len(ls) != len(HEAD) + 16 or ls[:len(HEAD)] != HEAD:
        return None
    b = ls[len(HEAD):]
    g = lambda i, rx: re.fullmatch(rx, b[i])
    m_go = g(3, r'execute unless entity @a\[tag=bm\.fown,tag=!bm\.stop\] run return run function (bm:[\w/]+)')
    m_tk = g(4, r'execute unless score @a\[tag=bm\.fown,limit=1\] ([\w.]+) matches 0\.\. run .*')
    m_far = g(7, r'execute unless entity @a\[tag=bm\.fown,distance=\.\.96\] run return run function (bm:[\w/]+)')
    m_it = g(9, r'execute if items entity @a\[tag=bm\.fown,limit=1\] container\.\* \*\[minecraft:custom_data~\{bm:"(\w+)"\}\] .*')
    m_pw = g(12, r'execute if entity @a\[tag=bm\.fown,tag=([\w.]+)\] .*')
    m_st = g(14, r'execute if score @s bm\.fmis matches 3\.\. run function (bm:[\w/]+)')
    if not all((m_go, m_tk, m_far, m_it, m_pw, m_st)):
        return None
    r = dict(go=m_go.group(1), tk=m_tk.group(1), far=m_far.group(1), item=m_it.group(1), pw=m_pw.group(1), stash=m_st.group(1))
    return r if shape(**r) == ls else None


def apply(G):
    F = G.FUNCS
    rules, left, out = [], [], []
    for l in F['loop/second']:
        m = _LINE.match(l)
        if not m:
            out.append(l); continue
        ty, tag, nots, w = m.groups()
        r = read(F.get(f'p73/fol/{w}', []))
        if not r or not all(f[3:] in F for f in (r['go'], r['far'], r['stash'])):
            left.append(w); out.append(l); continue
        rules.append(dict(k=w, type=ty, tag=tag, nots=[t for t in nots.split(',tag=!') if t], **r))
        out.append(GATE + l[8:])
    F['loop/second'][:] = out
    G.wjson('bm/mod/follow.json', {'v': 1, 'rules': rules})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {r['tag'] for r in rules}
    F['load'][-1:-1] = ['scoreboard players reset #follow bm.mod']
    if left: print('   follow rules left to the pack (an unusual shape):', ' '.join(left))
    return len(rules), len(left)
