"""4.4: adds up data/bmcompanion/tunes.txt: a tune and its chords as long as each other, no wider than two octaves (what a note block can play), every note and chord readable."""
import re, sys
P = 'mod/src/main/resources/data/bmcompanion/tunes.txt'; S = dict(c=0, d=2, e=4, f=5, g=7, a=9, b=11); bad = 0; pool = {}
def toks(t, note):
    d = 1.0
    for q in t.split():
        n, _, l = q.partition(':'); d = float(l) if l else d
        assert (n == 'r' or re.fullmatch(r'[a-g][#b]?[2-6]', n)) if note else re.fullmatch(r'N|[A-G][#b]?m?', n), q
        yield n, d
cur = None
for line in open(P, encoding='utf-8'):
    line = line.strip()
    if line.startswith('@'): cur = [x.strip() for x in line[1:].split('|')]; [pool.setdefault(w, []).append(cur[0]) for w in cur[3].split()]
    elif line.startswith('m:'):
        t = list(toks(line[2:], True)); m = sum(d for _, d in t); v = [S[n[0]] + (1 if '#' in n else -1 if n[1:2] == 'b' else 0) + 12 * int(n[-1]) for n, _ in t if n != 'r']
        if max(v) - min(v) > 24: bad += 1; print(cur[0], 'too wide', max(v) - min(v))
    elif line.startswith('k:'):
        k = sum(d for _, d in toks(line[2:], False)); s = m * 60 / float(cur[2])
        if abs(k - m) > .06: bad += 1; print(cur[0], 'tune', round(m, 3), 'chords', k)
        if not 5 < s < 40: print(cur[0], round(s, 1), 'seconds')
print({k: len(v) for k, v in pool.items()}, bad, 'bad'); sys.exit(bad > 0)
