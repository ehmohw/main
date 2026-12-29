"""4.4: the art made between 3.8i and 4.3o that never had a source here. It was drawn straight into the finished jar (4.3o, from the owner), so a build of the resource pack didn't have it: the statues and nanoblock dolls,
the umbrellas and the lantern, Tullius and Pearlman out of their coats, everybody's portraits, the men's shoes and socks, Emma's arm with no axe in it, a polish for each toe. vendor/gemini43.zip:
  new/   what nothing here makes: put in where there's no file of that name (a generator that learns to make one wins)
  over/  what's made here but was improved there (the nails, toe by toe): put in over it"""
import os, zipfile

HERE = os.path.dirname(os.path.abspath(__file__))


def apply(root):
    n = o = 0
    with zipfile.ZipFile(HERE + '/vendor/gemini43.zip') as z:
        for i in z.namelist():
            how, rel = i.split('/', 1); p = os.path.join(root, *rel.split('/'))
            if how == 'new' and os.path.exists(p): continue
            os.makedirs(os.path.dirname(p), exist_ok=True); open(p, 'wb').write(z.read(i)); n += how == 'new'; o += how == 'over'
    print(f'gemini43: {n} files put in, {o} put over ours')


if __name__ == '__main__':
    root = HERE + '/out_p2/BlackMarket_RP'; apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
