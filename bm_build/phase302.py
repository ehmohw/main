"""3.5x: THE NEIGHBOR'S TRAVELLING JUKEBOX. The owner: "a special portable jukebox player that can take in any music disc, be added to the rat pack, and
be played from there, if you play enough unique music discs for the Neighbor". The item is here (and its place in the Rat Pack's Pocket: phase277);
what it does is the Companion's (life/Travelling): it LEARNS a disc (you keep the disc), plays where you go, and your followers hear it. Using it -
from your hand or off the Pack - only raises bm.pjk; the mod sees that and opens its menu (codes 99680-99799, the mod's).
Its look: vendor/jukebox (a little jukebox with a brass handle and horn, on the game's own jukebox wood)."""
import os
import shutil
from items import item
from useitem import hold, HOLD

item('neighbor_jukebox', 'minecraft:totem_of_undying', "The Neighbor's Travelling Jukebox", '#ffb45a',
     ['It has a handle, a horn, and a very good memory.', ('Use it with a music disc in your other hand:', 'yellow'), ('it learns the tune, and you keep the disc.', 'yellow'),
      ('Use it to play them, wherever you go.', 'yellow'), ('Goes on the Rat Pack (Pocket).', 'aqua'), ('From the Neighbor, for ten different songs.', 'dark_gray')],
     model='bm:neighbor_jukebox', stack=1, cat='misc', glint=False, comps=hold())
HOLD['neighbor_jukebox'] = 'bm:p302/use'
HERE = os.path.dirname(os.path.abspath(__file__))


def generate(G):
    G.fn('p302/use', ['scoreboard players set @s bm.pjk 1'])
    G.FUNCS['load'][-1:-1] = ['scoreboard objectives add bm.pjk dummy']
    G.OBJECTIVES.append('bm.pjk')


def rp(R):
    def post(R2):
        src = os.path.join(HERE, 'vendor', 'jukebox')
        for d, _, fs in os.walk(src):
            for f in fs: shutil.copy(os.path.join(d, f), R2.p('assets', 'bm', *os.path.relpath(os.path.join(d, f), src).split(os.sep)))
    R.POST.append(post)
