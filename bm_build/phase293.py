"""3.2n: ONE WAY BACK TO SURVIVAL - the owner: "My chat gets spammed with 'Set gamemode to survival' in protected areas like the
heist dungeon."

Each protected place (guard.IN) puts a Survival player in Adventure under its own tag and puts them back in Survival as they
leave it. Where two places meet or overlap (the Gutter round the vault, the Locker Hall and the Lounge inside it, a market's
ring), one place's "you left" ran while the player still stood in another, which switched them back to Adventure a moment later
- and round again, each second, a line in chat each time. Now every place's way back goes through guard/to_surv: the place lets
go of its own tag, and the player goes back to Survival only if no other place still holds them (another place's tag).
"""
import guard


def generate(G):
    F, fn = G.FUNCS, G.fn
    # guard's places, and any other place that switches a player to Adventure under its own tag (the Rat King's hall, bm.rwadv)
    tags = set(guard.IN.values())
    for f, L in F.items():
        if f.startswith('guard/') or f.startswith('admin/') or 'gamemode adventure @s' not in L: continue
        tags |= {l.split()[-1] for l in L if l.startswith('tag @s add ') and len(l.split()) == 4}
    tags = sorted(tags)
    fn('guard/held', [f'execute if entity @s[tag={t}] run return 1' for t in tags] +
       ['return fail'])
    # (the Gutter is a whole dimension: a place inside it - the Lounge, the Locker Hall - hands you back to it, not to Survival)
    assert 'bm.gvadv' in tags and 'p74/vault_adv' in F, 'the Gutter\'s hold moved'
    fn('guard/gutter_hold', ['execute if dimension bm:gutter run tag @s add bm.gvadv'])
    fn('guard/to_surv', ['$tag @s remove $(t)', 'execute at @s run function bm:guard/gutter_hold',
                         'execute at @s if function bm:guard/held run return 0',
                         'execute if entity @s[gamemode=adventure] run gamemode survival @s'])
    n = 0
    for f, L in F.items():
        if f.startswith('guard/') or f.startswith('admin/'): continue
        own = next((t for l in L for t in tags if l == f'tag @s remove {t}' or l.endswith(f' run tag @s remove {t}')), None)
        if own is None: continue
        for i, l in enumerate(L):
            if l.endswith('gamemode survival @s') and not l.startswith('$'):
                L[i] = l[:-len('gamemode survival @s')] + f'function bm:guard/to_surv {{t:"{own}"}}'
                n += 1
    return n
