"""homelife.txt, checked: every follower has every key, two lines to each, Leo's under eight words, the animals keep to brackets, the slots are the ones that key has, everything that looks like something exists. `--leet`: put the Glitch's lines in its own lettering (write them plain first)."""
import re, sys, os
R = os.path.dirname(os.path.abspath(__file__)); N = 'nights' in sys.argv; F = R + '/mod/src/main/resources/data/bmcompanion/' + ('nights.txt' if N else 'week.txt' if 'week' in sys.argv else 'screen.txt' if 'screen' in sys.argv else 'homelife.txt')
s = open(F, encoding='utf-8').read()
if '--leet' in sys.argv:
    out = []; who = ''; M = str.maketrans('AEIO', '4310')
    for l in s.split('\n'):
        m = re.match(r'@(\w+)$', l)
        if m: who = m[1]
        elif who == 'glitch' and ': ' in l and l[0] != '#' and not l.startswith(('hd.as', 'hw.gift')): k, v = l.split(': ', 1); l = k + ': ' + ''.join(p if p.startswith('{') else p.upper().translate(M) for p in re.split(r'(\{\w+\})', v))
        out.append(l)
    s = '\n'.join(out); open(F, 'w', encoding='utf-8').write(s)
SLOTS = {'hy.help': 'other', 'wk.on': 'what', 'mr.in': 'other', 'mr.ow': 'other', 'pf.hit': 'other', 'tk.ask': 'other trick', 'tk.good': '', 'tk.not': '', 'tk.treat': 'other', 'tk.belly': 'other', 'tk.do': 'other', 'tk.no': 'other', 'hd.gift': 'other', 'hd.ta': 'other', 'hd.boo': 'costume', 'hd.trick': 'other', 'hd.treat': 'other', 'wd.mob': 'mob', 'sg.pair': 'other', 'ty.say': 'other', 'sk.see': 'other', 'hw.in': 'other gift', 'hw.ta': 'other', 'rg.miss': 'what', 'rm.tell': 'what', 'rm.no': 'other'}
MUST = {'tk.ask': 'trick', 'wd.mob': 'mob', 'hd.boo': 'costume', 'hw.in': 'gift', 'rg.miss': 'what', 'rm.tell': 'what'}
D = {}; who = ''; bad = 0
def no(*a):
    global bad; bad += 1; print('  ', *a)
for l in s.split('\n'):
    m = re.match(r'@(\w+)$', l)
    if m: who = m[1]; assert who not in D, who; D[who] = {}
    elif l and l[0] != '#':
        k, v = l.split(': ', 1)
        if k in D[who]: no('twice', who, k)
        D[who][k] = v.split(' | ')
keys = set(D['emma']) - {'hy.deep'}; print(len(D), 'followers,', len(keys), 'keys,', sum(len(v) for d in D.values() for v in d.values()), 'lines')
T = {m for m in re.findall(r'^@(\w+)$', open(os.path.join(os.path.dirname(F), 'ties.txt'), encoding='utf-8').read(), re.M)} - {'wish'}
PET = {'tk.do', 'tk.no'}; ASK = {'tk.ask', 'tk.good', 'tk.not'}
if set(D) != T: no('who', set(D) ^ T)
ANIMALS = {'bender', 'bones', 'henry', 'nia', 'gdoodle'}; seen = {}
for w, d in D.items():
    want = keys if not N else (keys - ASK) | PET if w in ANIMALS else keys
    if set(d) - {'sg.two', 'hy.deep'} != want: no(w, 'keys', want ^ set(d))
    for k, v in d.items():
        if k in ('hd.as', 'hw.gift'):
            i, n = v[0].split('=')
            if i.startswith('bm:') and not os.path.exists(f'{R}/out_p2/BlackMarket_RP/assets/bm/items/{i[3:]}.json'): no(w, k, i)
            continue
        if len(v) != 2: no(w, k, len(v), 'lines')
        for t in v:
            if t in seen: no('said by', seen[t], 'too:', t)
            seen[t] = w
            for x in re.findall(r'\{([^}]*)\}', t):
                if x not in SLOTS.get(k, '').split(): no(w, k, 'slot', x)
            if k in MUST and '{' + MUST[k] + '}' not in t: no(w, k, 'without its', MUST[k], t)
            if w == 'leo' and len(t.split()) > 7: no('leo, too long:', k, t)
            if w in ANIMALS and not (t.startswith('(') and t.endswith(')')): no('an animal, speaking:', w, k, t)
            if w == 'gem' and re.sub(r'\([^()]*(\([^()]*\)[^()]*)*\)', '', t).strip(' :()<>3^_oOx|*PD;8BX@\'"\\/!.-') : no('the Gem, speaking:', k, t)
print('ALL PASS' if not bad else f'{bad} to put right')
