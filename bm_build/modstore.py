"""3.7b: THE PACK'S FUNCTIONS, KEPT BY THE MOD (body/Store.java reads what this writes). Every function of the built pack goes into one file in the jar, functions.bin: the text in blocks, each deflated
(functions next to each other are alike, so they pack to a fraction), then an index of name, block and place. They are left OUT of the datapack's zip (package.py)."""
import os, struct, zlib
BLOCK = 256 * 1024


def write(src, dst):
    root = os.path.join(src, 'data/bm/function'); fs = []
    for b, d, f in os.walk(root):
        d.sort()
        for x in f:
            if x.endswith('.mcfunction'): fs.append(os.path.relpath(os.path.join(b, x), root)[:-11].replace(os.sep, '/'))
    fs.sort(); blocks, idx, cur = [], [], bytearray()
    for n in fs:
        t = '\n'.join(l for l in open(os.path.join(root, n + '.mcfunction'), encoding='utf-8').read().split('\n') if l.strip() and not l.lstrip().startswith('#')).encode('utf-8')
        if cur and len(cur) + len(t) > BLOCK: blocks.append(bytes(cur)); cur = bytearray()
        idx.append((n, len(blocks), len(cur), len(t))); cur += t
    blocks.append(bytes(cur))
    out = bytearray(struct.pack('>i', len(blocks)))
    for b in blocks: z = zlib.compress(b, 9); out += struct.pack('>ii', len(b), len(z)) + z
    i = bytearray(struct.pack('>i', len(idx)))
    for n, b, a, l in idx: e = n.encode(); i += struct.pack('>H', len(e)) + e + struct.pack('>iii', b, a, l)
    z = zlib.compress(bytes(i), 9); out += struct.pack('>ii', len(i), len(z)) + z
    os.makedirs(os.path.dirname(dst), exist_ok=True); open(dst, 'wb').write(out)
    return len(fs), len(out)


if __name__ == '__main__':
    r = os.path.dirname(os.path.abspath(__file__)); print('functions.bin: %d functions, %d bytes' % write(r + '/out_p2/BlackMarket_DP', r + '/mod/gen_main/functions.bin'))
