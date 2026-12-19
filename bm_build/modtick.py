"""3.4s: THE PACK'S CLOCK, RUN BY THE COMPANION - a build pass, the last before the functions are written (the mod's half:
body/Ticks.java).

The pack's clock was the game's tick tag (bm:tick, bm:zone/tick) and three loops it scheduled itself (loop/fast every 5 ticks,
loop/second every 20, loop/second_b 10 ticks after it). This pass compiles all five, line by line and in their own order, into
data/bm/mod/ticks.json, and the Companion runs them: the tick tag empties, the loops are no longer scheduled. Each line is
- a test and an action Java can do itself: `if|unless score <@s|#x> <obj> matches <range>`, `if|unless score A <op> B`,
  `if|unless entity @s[tag=..]`, `if|unless data entity @s {Sitting:1b}`, `if|unless entity @a[distance=..N,tag=..]` (a player
  near, or anywhere); `scoreboard players add|remove|set|reset|operation`, `tag @s add|remove`, `execute on owner run tag @s ..`,
  `execute store result score .. (if entity @s[..] | run scoreboard players get ..)`, `function F`, `return ..`;
- or `execute [tests] as @e|@a[type=..,tag=..,scores={..},limit=1] [tests] at @s [tests] run <..>`: Java goes through the
  entities itself (the ones the Companion already tracks by tag - body/Present - or the players) and runs the rest as each, at
  it; a function called this way runs as its own compiled program (the followers' and bosses' tick functions, and the rest);
- or any other line: it keeps its own command, written as a one-line function (bm:mod/ft/<n>), run only once the tests that
  lead it hold. A line that would `return` from inside such a command returns through a flag (#ftr bm.mod, bm:mod/fr/<n>).
A function with a macro line stays the pack's own (called as it is). Without the Companion nothing runs the clock: the pack's
items, menus and places are still there, its living parts stand still."""
import re

SC = r'(@s|#[\w.\-]+)'
RANGE = r'(-?\d+)?(\.\.)?(-?\d+)?'
C_MATCH = re.compile(r'(if|unless) score ' + SC + r' ([\w.\-]+) matches ' + RANGE + r'(?= |$)')
C_CMP = re.compile(r'(if|unless) score ' + SC + r' ([\w.\-]+) (=|<|>|<=|>=) ' + SC + r' ([\w.\-]+)(?= |$)')
C_TAG = re.compile(r'(if|unless) entity @s\[((?:tag=!?[\w.\-]+,?)+)\](?= |$)')
C_SIT = re.compile(r'(if|unless) data entity @s \{Sitting:1b\}(?= |$)')
C_PL = re.compile(r'(if|unless) entity @a(?:\[((?:(?:distance=\.\.\d+(?:\.\d+)?|tag=!?[\w.\-]+),?)*)\])?(?= |$)')
A_SB = re.compile(r'scoreboard players (add|remove|set) ' + SC + r' ([\w.\-]+) (-?\d+)$')
A_RESET = re.compile(r'scoreboard players reset ' + SC + r' ([\w.\-]+)$')
A_OP = re.compile(r'scoreboard players operation ' + SC + r' ([\w.\-]+) (=|\+=|-=|\*=|/=|%=|<|>|><) ' + SC + r' ([\w.\-]+)$')
A_TAG = re.compile(r'tag @s (add|remove) ([\w.\-]+)$')
A_OWNTAG = re.compile(r'execute on owner run tag @s (add|remove) ([\w.\-]+)$')
A_FN = re.compile(r'function (bm:[\w/]+)$')
A_RET = re.compile(r'return (-?\d+|fail)$')
A_RETFN = re.compile(r'return run function (bm:[\w/]+)$')
S_TAG = re.compile(r'execute store result score ' + SC + r' ([\w.\-]+) if entity @s\[((?:tag=!?[\w.\-]+,?)+)\]$')
S_GET = re.compile(r'execute store result score ' + SC + r' ([\w.\-]+) run scoreboard players get ' + SC + r' ([\w.\-]+)$')
AS = re.compile(r'as (@[ae])\[([^\]]*)\] ')
LOOP = re.compile(r'schedule function bm:loop/[\w/]+ \d+t replace')
CLOCK = [('tick', 1, 0), ('zone/tick', 1, 0), ('loop/fast', 5, 0), ('loop/second', 20, 0), ('loop/second_b', 20, 10)]


def _tags(s):
    ts = [t[4:] for t in s.rstrip(',').split(',') if t]
    return [t for t in ts if not t.startswith('!')], [t[1:] for t in ts if t.startswith('!')]


def _rng(a, dots, b):
    lo = int(a) if a is not None else None
    hi = (int(b) if b is not None else None) if dots else lo
    return [lo, hi]


def conds(rest, ent=True, at=True):
    """the leading tests Java reads: (list, the rest of the line after them). ent: there's an entity (@s); at: and the
    position is its own (a player's distance)"""
    out = []
    while True:
        for kind, rx in (('m', C_MATCH), ('c', C_CMP), ('t', C_TAG), ('sit', C_SIT), ('pl', C_PL)):
            m = rx.match(rest)
            if not m: continue
            g = m.groups(); neg = g[0] == 'unless'
            if kind == 'm':
                if (g[3] is None and g[5] is None) or (g[1] == '@s' and not ent): continue
                out.append(['m', neg, g[1], g[2]] + _rng(g[3], g[4], g[5]))
            elif kind == 'c':
                if '@s' in (g[1], g[4]) and not ent: continue
                out.append(['c', neg, g[1], g[2], g[3], g[4], g[5]])
            elif kind == 't':
                if not ent: continue
                out.append(['t', neg] + list(_tags(g[1])))
            elif kind == 'sit':
                if not ent: continue
                out.append(['sit', neg])
            else:
                parts = [p for p in (g[1] or '').split(',') if p]
                d = [float(p[11:]) for p in parts if p.startswith('distance=')]
                if d and not at: continue
                tg, nt = _tags(','.join(p for p in parts if p.startswith('tag=')))
                out.append(['pl', neg, d[0] if d else None, tg, nt])
            rest = rest[m.end():].lstrip(' ')
            break
        else:
            return out, rest


def action(a, ent=True):
    for rx, f in ((A_SB, lambda g: ['sb', g[0], g[1], g[2], int(g[3])]), (A_RESET, lambda g: ['reset', g[0], g[1]]),
                  (A_OP, lambda g: ['op', g[0], g[1], g[2], g[3], g[4]]), (A_TAG, lambda g: ['tag', g[0] == 'add', g[1]]),
                  (A_OWNTAG, lambda g: ['otag', g[0] == 'add', g[1]]), (A_FN, lambda g: ['fn', g[0]]),
                  (A_RET, lambda g: ['ret']), (A_RETFN, lambda g: ['retfn', g[0]]),
                  (S_TAG, lambda g: ['stag', g[0], g[1]] + list(_tags(g[2]))), (S_GET, lambda g: ['sget', g[0], g[1], g[2], g[3]])):
        m = rx.match(a)
        if m:
            r = f(m.groups())
            if not ent and (r[0] in ('tag', 'otag', 'stag') or '@s' in r): return None
            return r
    return None


def sel(kind, s):
    """an entity selector Java can go through itself, or None"""
    out = dict(sel='a' if kind == '@a' else 'e', type=None, tneg=False, tags=[], nots=[], sc=[], limit=False)
    for p in (re.split(r',(?![^{]*\})', s) if s else []):
        k, _, v = p.partition('=')
        if k == 'type':
            if out['type']: return None
            out['tneg'] = v.startswith('!'); v = v.lstrip('!')
            out['type'] = v if (':' in v) else 'minecraft:' + v
        elif k == 'tag':
            (out['nots'] if v.startswith('!') else out['tags']).append(v.lstrip('!'))
        elif k == 'scores':
            for q in v.strip('{}').split(','):
                if not q: continue
                o, _, r = q.partition('=')
                m = re.fullmatch(RANGE, r)
                if not m or (m.group(1) is None and m.group(3) is None): return None
                out['sc'].append(['m', False, '@s', o] + _rng(*m.groups()))
        elif k == 'limit' and v == '1': out['limit'] = True
        else: return None
    if out['sel'] == 'e' and out['type'] == 'minecraft:player' and not out['tneg']: out['sel'] = 'p'; out['type'] = None
    if out['sel'] == 'a' and out['type']: return None
    return out


class Compiler:
    def __init__(self, F):
        self.F, self.raws, self.rets, self.progs, self.left = F, {}, {}, {}, set()
        self.nat = self.tot = 0

    def raw(self, l):
        """a line kept as its own command: ['raw', fn] - or ['rawr', fn] when it may return - or None"""
        k = l.rfind(' run return ') + 5 if ' run return ' in l else (0 if l.startswith('return ') else -1)
        if k >= 0 and re.fullmatch(r'return (run .+|-?\d+|fail)', l[k:]):
            tail = l[k + 7:]
            if l not in self.rets:
                n = f'mod/fr/{len(self.rets)}'
                self.rets[l] = n
                self.F[n] = ['scoreboard players set #ftr bm.mod 1'] + ([tail[4:]] if tail.startswith('run ') else [])
            return ['rawr', 'bm:' + self._ft(l[:k] + 'return run function bm:' + self.rets[l])]
        if re.search(r'(^| )return( |$)', l): return None
        return ['raw', 'bm:' + self._ft(l)]

    def _ft(self, l):
        if l not in self.raws:
            self.raws[l] = f'mod/ft/{len(self.raws)}'
            self.F[self.raws[l]] = [l]
        return self.raws[l]

    def call(self, f):
        """function f run as an entity, at it: its own program, or the pack's function when it can't be compiled"""
        if f not in self.progs:
            self.progs[f] = None                             # (a function that calls itself: the pack's, inside)
            n = f[3:]
            p = self.prog(self.F[n], ent=True) if n in self.F else None
            self.progs[f] = p
            if p is None: self.left.add(f)
        return ['prog', f] if self.progs[f] is not None else ['fn', f]

    def line(self, l, ent, at):
        """one line: [tests, action], or None (the function can't be compiled)"""
        if l.startswith('$'): return None
        ex = l.startswith('execute ')
        cs, rest = conds(l[8:], ent, at) if ex else ([], l)
        self.tot += 1
        if ex:
            m = AS.match(rest)
            if m:
                e = self.each(cs, m, rest[m.end():])
                if e: self.nat += 1; return e
        a = None
        if not ex: a = action(l, ent)
        elif rest.startswith('run '): a = action(rest[4:], ent)
        elif not cs: a = action(l, ent)
        if a is not None:
            self.nat += 1
            return [cs, a]
        r = l if not cs else (rest[4:] if rest.startswith('run ') else 'execute ' + rest)
        a = self.raw(r)
        return None if a is None else [cs, a]

    def each(self, cs, m, rest):
        s = sel(m.group(1), m.group(2))
        if s is None: return None
        if s['sel'] == 'e':
            gate = [c[2][1:] for c in cs if c[0] == 'm' and c[1] and c[3] == 'bm.mtag' and c[4] == 0 and c[5] == 0]
            gate = [g for g in gate if g in s['tags']]
            if not gate: return None                          # (not one the Companion tracks: the line as it is)
            s['tag'] = gate[0]
        mid, rest = conds(rest, True, False)
        if not rest.startswith('at @s '): return None
        post, rest = conds(rest[6:], True, True)
        if rest.startswith('run ') and A_FN.fullmatch(rest[4:]):
            a = self.call(rest[4:].split()[1])
        else:
            a = self.raw(rest[4:] if rest.startswith('run ') else 'execute ' + rest)
            if a is None: return None
        s['body'] = [[mid + post, a]]
        return [cs, ['each', s]]

    def prog(self, lines, ent, at=True):
        out = []
        for l in lines:
            if l.startswith('#') or not l.strip(): continue
            x = self.line(l, ent, at)
            if x is None: return None
            out.append(x)
        return out


def apply(G):
    F = G.FUNCS
    C = Compiler(F)
    groups = []
    for name, every, phase in CLOCK:
        if name not in F: continue
        p = C.prog([l for l in F[name] if not LOOP.fullmatch(l)], ent=False, at=False)
        assert p is not None, f'{name}: a line the clock can\'t run'
        groups.append(dict(n=name, every=every, phase=phase, prog=p, src=[l for l in F[name] if not LOOP.fullmatch(l)]))   # (src: for the checkers, clocksrc.py)
        del F[name]
    F['load'] = [l for l in F['load'] if not LOOP.fullmatch(l)] + \
        [f'schedule clear bm:{n}' for n, e, _ in CLOCK if e > 1]          # (a world from before: its loops are the mod's now)
    progs = {k: v for k, v in C.progs.items() if v is not None}
    G.wjson('bm/mod/ticks.json', {'v': 2, 'groups': groups, 'progs': progs})
    if C.left: print('   functions the clock calls as the pack\'s own (macro lines):', len(C.left), ' '.join(sorted(C.left)[:12]))
    eaches = sum(1 for g in groups for c, a in g['prog'] if a[0] == 'each')
    return len(groups), eaches, len(progs), C.tot, C.nat, len(C.raws), len(C.rets)
