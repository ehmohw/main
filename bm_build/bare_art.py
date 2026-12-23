"""3.7f: AN ARM WITHOUT WHAT IT HOLDS. (The owner: "ensure characters with weapons put them away whilst sleeping".) Most followers' weapons are a part of their own, and the mod hides it (Anim.STOWED); Cecil's staff is
drawn on their arm. So each of Cecil's arms (every color, every form) gets a twin without the staff, bm:bare_<arm>, worn while asleep (life/Life.bare).
apply(root) is run by gen_rp at the end of its build; on its own (python3 bare_art.py) it does the same to the pack already built, and says so in its stamp."""
import glob, json, os
STAFF = {'cec2_arm': {'#w', '#g', '#p'}}


def apply(root):
    A = root + '/assets/bm/'; n = 0
    for arm, tex in STAFF.items():
        for it in sorted(glob.glob(A + f'items/{arm}*.json')):
            d = json.load(open(it)); done = {}

            def walk(x):
                if isinstance(x, dict):
                    if x.get('type') in ('minecraft:model', 'model') and isinstance(x.get('model'), str): x['model'] = bare(x['model'])
                    for v in x.values(): walk(v)
                elif isinstance(x, list):
                    for v in x: walk(v)

            def bare(m):
                ns, p = m.split(':'); src = f'{root}/assets/{ns}/models/{p}.json'
                if m in done or not os.path.exists(src): return done.get(m, m)
                j = json.load(open(src)); els = j.get('elements')
                if not els: return m
                keep = [e for e in els if not any(f.get('texture') in tex for f in e['faces'].values())]
                assert 0 < len(keep) < len(els), (m, len(keep), len(els))
                j['elements'] = keep; out = p.rsplit('/', 1); out = '/'.join(out[:-1] + ['bare_' + out[-1]])
                json.dump(j, open(f'{root}/assets/{ns}/models/{out}.json', 'w'), separators=(',', ':')); done[m] = f'{ns}:{out}'
                return done[m]
            walk(d); json.dump(d, open(A + 'items/bare_' + os.path.basename(it), 'w'), separators=(',', ':')); n += 1
    print('bare_art:', n, 'arms without what they hold')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
