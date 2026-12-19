"""3.4s: THE FOLLOWERS' PER-TICK FUNCTIONS, RUN BY THE COMPANION - a build pass (the mod's half: body/Ticks.java).

tick.mcfunction ran `execute as @e[type=T,tag=K] at @s run function bm:<x>/tick` for every follower, boss and rig, every
tick: 161 functions, ~40 lines each, nearly all of them a test of the follower's own scores or tags and then a countdown or
a call. This pass compiles each such function into a program (data/bm/mod/ticks.json) the Companion runs in Java, once
per tick per entity, as it and at it:
- the tests Java can read itself - `if|unless score <@s|#x> <obj> matches <range>`, `if|unless score A = < > <= >= B`,
  `if|unless entity @s[tag=..]`, `if|unless data entity @s {Sitting:1b}` - are worked out in Java;
- the actions it can do itself - `scoreboard players add|remove|set|reset`, `scoreboard players operation`, `tag @s add|remove`,
  `execute on owner run tag @s add|remove`, `execute store result score .. (if entity @s[..] | run scoreboard players get ..)`,
  `function F`, `return ..`, `return run function F` - are done in Java (a function is called as the pack's own);
- any other line keeps its own command, written as a one-line function (bm:mod/ft/<n>), and runs only once the tests that
  lead it hold - so a line that waits on a score costs nothing in the ticks it would do nothing.
A function with a macro line, or a line that would `return` from inside a command Java can't read, stays with the pack."""
import re

SC = r'(@s|#[\w.\-]+)'
RANGE = r'(-?\d+)?(\.\.)?(-?\d+)?'
C_MATCH = re.compile(r'(if|unless) score ' + SC + r' ([\w.\-]+) matches ' + RANGE + r'(?= |$)')
C_CMP = re.compile(r'(if|unless) score ' + SC + r' ([\w.\-]+) (=|<|>|<=|>=) ' + SC + r' ([\w.\-]+)(?= |$)')
C_TAG = re.compile(r'(if|unless) entity @s\[((?:tag=!?[\w.\-]+,?)+)\](?= |$)')
C_SIT = re.compile(r'(if|unless) data entity @s \{Sitting:1b\}(?= |$)')
A_SB = re.compile(r'scoreboard players (add|remove|set) ' + SC + r' ([\w.\-]+) (-?\d+)$')
A_RESET = re.compile(r'scoreboard players reset ' + SC + r' ([\w.\-]+)$')
A_OP = re.compile(r'scoreboard players operation ' + SC + r' ([\w.\-]+) (=|\+=|-=|\*=|/=|%=|<|>|><) ' + SC + r' ([\w.\-]+)$')
A_TAG = re.compile(r'tag @s (add|remove) ([\w.\-]+)$')
A_OWNTAG = re.compile(r'execute on owner run tag @s (add|remove) ([\w.\-]+)$')
A_FN = re.compile(r'function (bm:[\w/]+)$')
A_RET = re.compile(r'return (-?\d+)$')
A_RETFN = re.compile(r'return run function (bm:[\w/]+)$')
S_TAG = re.compile(r'execute store result score ' + SC + r' ([\w.\-]+) if entity @s\[((?:tag=!?[\w.\-]+,?)+)\]$')
S_GET = re.compile(r'execute store result score ' + SC + r' ([\w.\-]+) run scoreboard players get ' + SC + r' ([\w.\-]+)$')
CALL = re.compile(r'^execute (?:unless score #[\w.\-]+ bm\.mtag matches 0 )?as @e\[type=([\w:]+),tag=([\w.\-]+)((?:,tag=!?[\w.\-]+)*)\] at @s '
                  r'run function bm:([\w/]+/tick)$')


def _tags(s):
    ts = [t[4:] for t in s.rstrip(',').split(',')]
    return [t for t in ts if not t.startswith('!')], [t[1:] for t in ts if t.startswith('!')]


def _rng(a, dots, b):
    lo = int(a) if a is not None else None
    hi = (int(b) if b is not None else None) if dots else lo
    return [lo, hi]


def conds(rest):
    """the leading tests Java reads: (list, the rest of the line after them)"""
    out = []
    while True:
        for kind, rx in (('m', C_MATCH), ('c', C_CMP), ('t', C_TAG), ('sit', C_SIT)):
            m = rx.match(rest)
            if not m: continue
            g = m.groups(); neg = g[0] == 'unless'
            if kind == 'm':
                if g[3] is None and g[5] is None: m = None; continue
                out.append(['m', neg, g[1], g[2]] + _rng(g[3], g[4], g[5]))
            elif kind == 'c': out.append(['c', neg, g[1], g[2], g[3], g[4], g[5]])
            elif kind == 't': out.append(['t', neg] + list(_tags(g[1])))
            else: out.append(['sit', neg])
            rest = rest[m.end():].lstrip(' ')
            break
        else:
            return out, rest


def action(a):
    for rx, f in ((A_SB, lambda g: ['sb', g[0], g[1], g[2], int(g[3])]), (A_RESET, lambda g: ['reset', g[0], g[1]]),
                  (A_OP, lambda g: ['op', g[0], g[1], g[2], g[3], g[4]]), (A_TAG, lambda g: ['tag', g[0] == 'add', g[1]]),
                  (A_OWNTAG, lambda g: ['otag', g[0] == 'add', g[1]]), (A_FN, lambda g: ['fn', g[0]]),
                  (A_RET, lambda g: ['ret']), (A_RETFN, lambda g: ['retfn', g[0]]),
                  (S_TAG, lambda g: ['stag', g[0], g[1]] + list(_tags(g[2]))), (S_GET, lambda g: ['sget', g[0], g[1], g[2], g[3]])):
        m = rx.match(a)
        if m: return f(m.groups())
    return None


def compile_fn(lines, raw):
    """a program, or None (left to the pack). raw(line) names a one-line function for a line Java can't do itself"""
    prog = []
    for l in lines:
        if l.startswith('$'): return None
        if l.startswith('#') or not l.strip(): continue
        cs, rest = conds(l[8:]) if l.startswith('execute ') else ([], l)
        a = None
        if not cs and not l.startswith('execute '):
            a = action(l)
        elif rest.startswith('run '):
            a = action(rest[4:])
        elif not cs:
            a = action(l)                          # (execute store / execute on owner, read whole)
        if a is None:
            if re.search(r'(^| )return( |$)', l): return None
            a = ['raw', raw(l)]
        prog.append([cs, a])
    return prog


def apply(G):
    F = G.FUNCS
    T = F['tick']
    raws, prog_of, out, hosts, left = {}, {}, [], [], []

    def raw(l):
        if l not in raws:
            raws[l] = f'mod/ft/{len(raws)}'
        return 'bm:' + raws[l]

    for l in T:
        m = CALL.match(l)
        if not m:
            out.append(l); continue
        ty, tag, more, f = m.groups()
        if f not in prog_of:
            prog_of[f] = compile_fn(F.get(f, ['$']), raw) if f in F else None
        if prog_of[f] is None:
            left.append(f); out.append(l); continue
        tags, nots = _tags(more.lstrip(',')) if more else ([], [])
        hosts.append(dict(type=ty, tag=tag, tags=tags, nots=nots, fn='bm:' + f))
        out.append(None)
    F['tick'][:] = [l for l in out if l is not None]
    for l, n in raws.items(): F[n] = [l]
    progs = {('bm:' + k): v for k, v in prog_of.items() if v is not None}
    G.wjson('bm/mod/ticks.json', {'v': 1, 'hosts': hosts, 'progs': progs})
    G.MTAG_EXTRA = set(getattr(G, 'MTAG_EXTRA', ())) | {h['tag'] for h in hosts}
    nat = sum(1 for p in progs.values() for _, a in p if a[0] != 'raw')
    tot = sum(len(p) for p in progs.values())
    if left: print('   per-tick functions left to the pack:', len(set(left)), ' '.join(sorted(set(left))[:12]))
    return len(hosts), len(progs), tot, nat, len(raws)
