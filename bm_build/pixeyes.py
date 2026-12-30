"""7.1: eyes, square-cornered, in every mood the followers have. eye(rows, kind): `rows` is the open one, as it's seen on the side of the face at the right of the picture's middle... that is, nose to its left. K the dark of it, W its glint; '.' is skin.
Everything else is made from that one: shut, glad, narrowed, wide, sleepy, hurt, dizzy, looking off."""
SAME = {'': 'open', 'greedy': 'wide', 'grin': 'happy', 'surprised': 'wide', 'scared': 'wide', 'wow': 'wide', 'honk': 'wide', 'roar': 'fierce', 'snarl': 'fierce', 'shout': 'fierce', 'angry': 'fierce', 'narrowed': 'fierce', 'focus': 'smug', 'disg': 'smug', 'dim': 'sleepy', 'shut': 'blink', 'wince': 'hurt', 'sad': 'sad', 'maw': 'fierce'}
def eye(rows, kind='', left=False):
    """left: the other one"""
    k = SAME.get(kind, kind); H, W = len(rows), len(rows[0]); b = [r for r in rows]; dot = '.' * W
    if k == 'blink': o = [dot] * (H - 2) + ['K' * W, dot]
    elif k == 'happy':
        o = [dot] * max(0, (H - 3) // 2) + ['.' + 'K' * (W - 2) + '.'] + ['K' + '.' * (W - 2) + 'K'] * 2; o += [dot] * (H - len(o))
    elif k == 'fierce':                                        # (the brow comes down toward the nose)
        o = [('K' * max(1, W // 2) + '.' * (W - max(1, W // 2))), 'K' * W] + b[2:]; o[0] = '.' * 0 + 'K' * (W // 2) + '.' * (W - W // 2); o[0], o[1] = '.' * (W - W // 2 - W % 2 * 0) + '.' * (W // 2), 'K' * W; o[0] = dot; o[1] = 'K' * W; o[2] = 'K' * (W // 2) + b[2][W // 2:]
    elif k == 'sleepy': o = [dot] * (H // 2 - 1) + ['K' * W] + b[H // 2:]
    elif k == 'smug': o = [dot, 'K' * W] + b[2:]
    elif k == 'sad': o = ['.' * (W // 2) + b[0][W // 2:] if False else dot, '.' * (W // 2) + 'K' * (W - W // 2), 'K' * W] + b[3:] if H > 4 else [dot, 'K' * W] + b[2:]
    elif k == 'hurt':                                          # > <
        m = H // 2; o = []
        for y in range(H): d = abs(y - m); x = W - 1 - min(W - 1, d * 2); o.append(''.join('K' if x <= i <= x + 1 else '.' for i in range(W)))
        o = [r[::-1] for r in o]
    elif k in ('dizzy', 'trance'):
        n = max(4, min(H, W)); g = [['w'] * W for _ in range(H)]; x0, y0, x1, y1 = 0, 0, W - 1, H - 1
        while x0 <= x1 and y0 <= y1:
            for x in range(x0, x1 + 1): g[y0][x] = 'K'; g[y1][x] = 'K'
            for y in range(y0, y1 + 1): g[y][x1] = 'K'; g[y][x0] = 'K'
            if y0 + 1 <= y1: g[y0 + 1][x0] = 'w'
            x0, y0, x1, y1 = x0 + 2, y0 + 2, x1 - 2, y1 - 2
        o = [''.join(r) for r in g]
    elif k == 'look': o = [b[0]] + [r[1:] + r[-1] for r in b[1:-1]] + [b[-1]]
    elif k == 'derp': o = [b[0]] + ([r[1:] + r[-1] for r in b[1:-1]] if left else [r[0] + r[:-1] for r in b[1:-1]]) + [b[-1]]
    elif k == 'wide': o = [b[0]] + b[1:2] + b[1:-1] + [b[-1]]
    else: o = b
    return [r[::-1] for r in o] if left else o
def wrap(rows, y, front, kind='', pal=None, up=None):
    """both eyes, round the corners of a head: `front` of each one's columns are on its face, the rest on the side. rows: the +x one's, read from its back to its nose... so the last columns are the ones in front"""
    r = [q[::-1] for q in eye([q[::-1] for q in rows], kind)]; k = SAME.get(kind, kind); y -= 1 if k == 'wide' else 0
    l = [q[::-1] for q in (r if k != 'derp' else [q[::-1] for q in eye([q[::-1] for q in rows], kind, True)][:] )] if k != 'derp' else [q[::-1] for q in r]
    n = len(rows[0]); s = n - front
    return dict(north=[(0, y, [q[s:] for q in r], pal), (-1, y, [q[:front] for q in l], pal)] if front else [], east=[(-1, y, [q[:s] for q in r], pal)], west=[(0, y, [q[front:] for q in l], pal)])
