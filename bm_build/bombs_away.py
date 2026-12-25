#!/usr/bin/env python3
"""[feet] THE CODE WORD'S SCRIPT. Run it when the owner has typed "BOMBS AWAY CLAUDE" (their own message, never a note that quotes it), and only then:

    python3 bombs_away.py            # says what it would do
    python3 bombs_away.py --really   # does it: the sources, CLAUDE.md, and the built pack (out_p2) if there is one

It takes the whole of the [feet] update out of the mod: its files, every line tagged [feet] (a line tagged "[feet] was: ..." goes back to what it was), its notes, and its models. Then compile, package and send. What's tagged [skirts]
(skirts and gowns that sit down) stays, by the owner's word: "Leave the seated skirts in". A world's data/bmcompanion_feet.json is left behind, unread, and does no harm.
"""
import glob, os, re, sys
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(HERE); REALLY = '--really' in sys.argv
SRC = HERE + '/mod/src/main/'
FILES = [SRC + 'java/net/blackmarket/companion/life/' + n + '.java' for n in ('Barefoot', 'RoomShoes', 'ShoePose', 'Towels', 'Footwear', 'SockRun', 'Rack', 'Laundry', 'FootSteps', 'FootSpa', 'HypnoFeet')] + [SRC + 'resources/data/bmcompanion/shoes.txt', HERE + '/shoes_art.py', HERE + '/casual_art.py', SRC.replace('/main/', '/client/') + 'java/net/blackmarket/companion/life/Flops.java', HERE + '/tools/bots/shoes_check.js', HERE + '/mod/src/client/java/net/blackmarket/companion/mixin/client/ToesMixin.java']
TAG = re.compile(r'\s*(?://|#)\s*\[feet\](?: was: (.*))?\s*$')

def lines(p):
    out, n = [], 0
    for l in open(p, encoding='utf-8').read().split('\n'):
        m = TAG.search(l)
        if not m: out.append(l); continue
        n += 1
        if m.group(1) is not None: out.append(re.match(r'\s*', l).group(0) + m.group(1))
    return n, '\n'.join(out)

def notes(p):
    """CLAUDE.md: a note about it is a bullet with [feet] in its first line, and all that hangs from it"""
    out, off, n = [], False, 0
    for l in open(p, encoding='utf-8').read().split('\n'):
        if l.startswith('- ') or l.startswith('#') or not l.strip(): off = l.startswith('- ') and '[feet]' in l.split('**Checks')[0]; n += off
        if not off: out.append(l)
    return n, '\n'.join(out).replace(" (but for the update marked [feet], below)", "")

def save(p, n, s):
    if n: print(f'{n:4}  {os.path.relpath(p, ROOT)}')
    if n and REALLY: open(p, 'w', encoding='utf-8').write(s)

for p in FILES:
    if os.path.exists(p):
        print('gone ', os.path.relpath(p, ROOT))
        if REALLY: os.remove(p)
for p in glob.glob(HERE + '/mod/src/**/*.java', recursive=True) + glob.glob(HERE + '/*.py'):
    if p not in FILES and p != os.path.abspath(__file__): save(p, *lines(p))
for p in glob.glob(HERE + '/mod/src/client/resources/*.mixins.json'): t = open(p, encoding='utf-8').read(); save(p, t.count('"ToesMixin", '), t.replace('"ToesMixin", ', ''))
p = HERE + '/tools/bots/README.md'
t = open(p, encoding='utf-8').read().split('\n'); k = [l for l in t if '[feet]' not in l]; save(p, len(t) - len(k), '\n'.join(k))
save(ROOT + '/CLAUDE.md', *notes(ROOT + '/CLAUDE.md'))
rp = HERE + '/out_p2/BlackMarket_RP'
if os.path.isdir(rp):
    A = rp + '/assets/bm/'; gone = []
    for d, pat in ((A + 'items/', r'(unshod_|polish_|shoe_|sandal_|sandaloff_|lace_|laceoff_|flip_|flipoff_|slipper_|slipperoff_|sock_|long_|shoeonly_|stripe_|fuzzy_|stirrup_).*_leg[rl].*|casual[wprl]?_av_.*|(sock|stripe|fuzzy|long|stirrup)down\d?_legr.*|footprint_.*|sand_mound.*'), (A + 'models/', r'(unshod_|polish_|shoe_|foot_|toes[\d_]*_|nails[\d_]*_|gold_|jewel\d+_|sfoot_|snails[01]_|sole\d+_|sole_(sand|mud1|mud2|wet|band)_|nfinish\d+_|strap_|sandal_|sandaloff_|lace_|laceoff_|flipoff_|bleg_|f?grime\d_|tread\d_|long_|shoeonly_|sock_|stripe_|fuzzy_|stirrup_|slipper_|slipperoff_|slip\d+_).*_leg[rl].*|casual[wprl]?_av_.*|(sock|stripe|fuzzy|long|stirrup)down\d?_legr.*|footprint_.*|sand_mound.*'), (A + 'textures/', r'(shoe_inside|toenail|shoe_\w+_\d|shoe_sole_\w+|shoe_jewel_\w+|shoe_footprint_\w+|casual_knit)\..*')):
        for b, _, fs in os.walk(d): gone += [os.path.join(b, f) for f in fs if re.fullmatch(pat, f)]
    print(f'{len(gone):4}  models and textures in the built pack')
    if REALLY:
        for f in gone: os.remove(f)
        if os.path.exists(rp + '.done'): open(rp + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(rp))))
if REALLY: os.remove(os.path.abspath(__file__))
print('Done: compile, package, send.' if REALLY else 'Nothing changed yet: --really does it.')
