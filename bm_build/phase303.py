"""4.4: AN OPERATOR'S SWITCHES. The owner: "Add an admin command killswitch for disabling the spawning of elite & champion mobs. Also ... permanently disable bloodmoons, lucky nights, and
invasion nights (all separate, and running again turns them back on. Same for dark auctions ... enable/disable hard mode & dread nights", and "make nether eruptions and the void gravity event
incredibly rare and toggleable". The command is the Companion's (body/Switches: /bmcompanion switch <what>); each switch is a score, #sw_<what> bm.cfg, 1 = off, kept with the world; here are the
lines that ask it. An unset score is "on", so a world from before has everything as it was."""
import re


def off(w, then='return 0'): return f'execute if score #sw_{w} bm.cfg matches 1 run {then}'


def generate(G):
    F, n = G.FUNCS, 0
    # ---- the nights: never rolled; and one that's forced (an Effigy, a beacon, the bell) doesn't come either
    t = F['bloodmoon/tick']
    k = next(i for i, l in enumerate(t) if l == 'scoreboard players set #want bm.bm 0')
    t[k:k] = [off('blood', 'scoreboard players set #bday bm.bm 0'), off('blood', 'scoreboard players set #forced bm.bm 0')]
    F['bloodmoon/start'].insert(0, off('blood'))
    for roll, flag, start, w in (('p22/lucky/roll', '#lucky', 'p22/lucky/start', 'lucky'), ('p32/inv/roll', '#ivn', 'p32/inv/start', 'inv')):
        F[roll].insert(1, off(w, f'return run scoreboard players set {flag} bm.bm 0')); F[start].insert(0, off(w)); n += 2
    F['p181/roll'].insert(1, off('dread')); F['p181/start'].insert(0, off('dread'))
    F['p181/bell'].insert(1, off('dread', 'return run ' + G.title('@s', 'actionbar', G.T('Dread Nights are switched off on this server.', 'gray'))))
    # ---- the Dark Auction: no sale tonight, none owed, none announced
    s = F['p30/schedule']
    k = next(i for i, l in enumerate(s) if 'function bm:p30/doors' in l)
    s[k:k] = [off('auction', 'scoreboard players set #tonight bm.auc 0'), off('auction', 'scoreboard players set #owed bm.auc 0')]
    F['p30/warn_say'].insert(0, off('auction'))
    # ---- elites and champions: a monster that would have been one is only itself
    mk = re.compile(r'function bm:mobs/(?:elite|champion)/\w+$')
    for name, L in F.items():
        if not name.startswith(('mobs/init/', 'mobs/blood_roll/', 'mobs/lucky_roll/', 'p176/roll/')): continue
        for i, l in enumerate(L):
            if mk.search(l):
                assert l.startswith('execute if '), (name, l)
                L[i] = 'execute unless score #sw_elite bm.cfg matches 1 ' + l[len('execute '):]; n += 1
    # ---- the Nether's and the End's own
    for w, a in (('erupt', 'p200/eru'), ('storm', 'p200/vst')):
        F[f'{a}/roll'].insert(0, off(w)); F[f'{a}/start'].insert(0, off(w)); n += 2
    return n
