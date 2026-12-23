"""ties.txt, checked: every follower has every key twice over, Leo's under eight words, the animals keep to brackets, the slots are real ones, every wish has a name for as.mem. `--leet`: put the Glitch's lines in its own lettering (write them plain first)."""
import re, sys, os
P = os.path.dirname(os.path.abspath(__file__)) + '/mod/src/main/resources/data/bmcompanion/'
s = open(P + 'ties.txt', encoding='utf-8').read()
if '--leet' in sys.argv:
    out = []; who = ''; M = str.maketrans('AEIO', '4310')
    for l in s.split('\n'):
        m = re.match(r'@(\w+)$', l)
        if m: who = m[1]
        elif who == 'glitch' and ': ' in l and l[0] != '#': k, v = l.split(': ', 1); l = k + ': ' + ''.join(p if p.startswith('{') else p.upper().translate(M) for p in re.split(r'(\{\w+\})', v))
        out.append(l)
    s = '\n'.join(out); open(P + 'ties.txt', 'w', encoding='utf-8').write(s)
D = {}; who = ''; bad = 0
def no(*a):
    global bad; bad += 1; print('  ', *a)
for l in s.split('\n'):
    m = re.match(r'@(\w+)$', l)
    if m: who = m[1]; D[who] = {}
    elif l and l[0] != '#': k, v = l.split(': ', 1); D[who][k] = v.split(' | ')
W = D.pop('wish'); keys = set(D['emma']); print(len(D), 'followers,', len(keys), 'keys,', sum(len(v) for d in D.values() for v in d.values()), 'lines')
ANIMALS = {'bender', 'bones', 'henry', 'nia', 'gdoodle'}
for w, d in D.items():
    if set(d) != keys: no(w, 'keys', keys ^ set(d))
    for k, v in d.items():
        if len(v) != 2: no(w, k, len(v), 'lines')
        for t in v:
            for x in re.findall(r'\{([a-z]\w*)\}', t):
                if x not in {'other', 'news', 'what', 'project', 'wish', 'you', 'sir', 'they', 'their', 'them'}: no(w, k, 'slot', x)
            if w == 'leo' and len(re.sub(r'\{news\}', '', t).split()) > 7: no('leo, too long:', k, t)
            if w in ANIMALS and not (t.startswith('(') and t.endswith(')')): no('an animal, speaking:', w, k, t)
            if w not in ANIMALS | {'gem'} and k in ('nw.tell', 'nw.you') and '{news}' not in t: no('no news in it:', w, k, t)
L = {l.split(' ~ ')[1] for f in ('hearts_1.txt', 'hearts_2.txt', 'hearts_3.txt') for l in open(P + f, encoding='utf-8') if l.startswith('wish:')}
if L != set(W): no('wishes', L ^ set(W))
print('ALL PASS' if not bad else f'{bad} to put right')
