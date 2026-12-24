"""A HAND OF CARDS (the owner: "they don't hold the paper well, when playing cards"): four little playing cards for followers' game nights (life/Care.cards), each a thin card with a face and a red back.
    bm:playing_card_0..3    the ace of hearts, the king of spades, the seven of diamonds, the three of clubs
apply(root) is run by gen_rp; on its own (python3 cards_art.py) it puts them in the pack already built, and says so in its stamp."""
import json, os
from PIL import Image

INK = {'r': (206, 44, 52, 255), 'k': (38, 36, 48, 255)}
SUIT = {'heart': ('r', '.#.#.', '#####', '#####', '.###.', '..#..'), 'spade': ('k', '..#..', '.###.', '#####', '.#.#.', '..#..'),
        'diamond': ('r', '..#..', '.###.', '#####', '.###.', '..#..'), 'club': ('k', '..#..', '.#.#.', '#####', '.#.#.', '..#..')}
RANK = {'A': ('.#.', '#.#', '###', '#.#'), 'K': ('#.#', '##.', '##.', '#.#'), '7': ('###', '..#', '.#.', '.#.'), '3': ('##.', '.##', '..#', '##.')}
CARDS = (('A', 'heart'), ('K', 'spade'), ('7', 'diamond'), ('3', 'club'))
W, H = 22, 30


def _put(im, rows, x, y, c, k=1, flip=False):
    if flip: rows = [r[::-1] for r in rows[::-1]]
    for j, r in enumerate(rows):
        for i, ch in enumerate(r):
            if ch == '#':
                for a in range(k):
                    for b in range(k): im.putpixel((x + i * k + a, y + j * k + b), c)


def _sheet(rank, suit):
    """64 x 32: the face on the left, the back on the right"""
    im = Image.new('RGBA', (64, 64)); ink, *rows = SUIT[suit]; c = INK[ink]
    for y in range(H):
        for x in range(W):
            edge = x in (0, W - 1) or y in (0, H - 1)
            im.putpixel((x, y), (214, 206, 190, 255) if edge else (250, 246, 236, 255))
            v = (232, 220, 200, 255) if edge or x in (1, W - 2) or y in (1, H - 2) else (226, 92, 88, 255) if (x + y) % 6 == 0 or (x - y) % 6 == 0 else (172, 34, 48, 255)
            im.putpixel((32 + x, y), v)
    _put(im, rows, 6, 10, c, 2); _put(im, RANK[rank], 2, 2, c); _put(im, RANK[rank], W - 5, H - 6, c, 1, True)
    return im


def apply(root):
    A = root + '/assets/bm/'; os.makedirs(A + 'textures/block', exist_ok=True)
    for i, (rank, suit) in enumerate(CARDS):
        n = f'playing_card_{i}'; _sheet(rank, suit).save(A + f'textures/block/{n}.png')
        u, v = W / 4, H / 4; edge = {'uv': [0, 0, u, 0.25], 'texture': '#c'}; w = 5.5
        m = {'textures': {'c': f'bm:block/{n}', 'particle': f'bm:block/{n}'}, 'elements': [{'from': [8 - w, 0.5, 7.85], 'to': [8 + w, 15.5, 8.15], 'faces': {
            'south': {'uv': [0, 0, u, v], 'texture': '#c'}, 'north': {'uv': [8, 0, 8 + u, v], 'texture': '#c'}, 'up': edge, 'down': edge, 'east': edge, 'west': edge}}]}
        json.dump(m, open(A + f'models/item/{n}.json', 'w'), separators=(',', ':'))
        json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{n}'}}, open(A + f'items/{n}.json', 'w'), separators=(',', ':'))
    print('cards_art:', len(CARDS), 'cards')


if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
