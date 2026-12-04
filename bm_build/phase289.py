"""3.2l: PROTECTED GROUND, KEPT - the mod's side is mod/.../guard/Guard.java (the owner: "use the mod to ensure structures get
protected like they're supposed to ... adventure mode enforcement has been broken for a long time"; "mobs must be unable to
damage protected zones as well"). The mod keeps each protected place by the datapack's own geometry - its marker radii and
boxes, and its places' tags (guard.IN). Nothing here changes the datapack: this checks, at every build, that the places still
stand where Guard.java says, so a moved place fails the build instead of leaving its ground unguarded."""
import os
import re
import guard

JAVA = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'mod/src/main/java/net/blackmarket/companion/guard/Guard.java')
# (what the datapack says - a line fragment each - and what Guard.java must say to match it)
PLACES = [
    ('tag=bm.zone_m,distance=..28', 'new Ring("bm.zone_m", 30'),
    ('tag=bm.zone_c,distance=..30', 'new Ring("bm.zone_c", 32'),
    ('tag=bm.zone_d,distance=..32', 'new Ring("bm.zone_d", 36'),
    ('tag=bm.kingdom] at @s positioned ~ ~-4 ~-6 as @a[distance=..33', 'new Ring("bm.kingdom", 33, new Vec3(0, -4, -6))'),
    ('tag=bm.tbeam] at @s positioned ~-25 ~-5 ~-25 as @a[dx=50,dy=19,dz=50', '"bm.tbeam", "bm.tbeam_red"'),
    ('x=2560,y=6,z=-2560,dx=223,dy=111,dz=223', 'new Box("minecraft:the_nether", 2560, 6, -2560, 2783, 117, -2337)'),
    ('x=2560,y=150,z=-3328,dx=239,dy=95,dz=239', 'new Box("minecraft:the_end", 2560, 150, -3328, 2799, 245, -3089)'),
    ('x=-2600,y=262,z=2600,dx=26,dy=30,dz=26', 'new Box("minecraft:overworld", -2600, 262, 2600, -2574, 292, 2626)'),
    ('positioned -256 60 -256 as @a[dx=15,dy=12,dz=15', 'new Box("bm:gutter", -256, 60, -256, -241, 72, -241)'),
    ('positioned -321 60 -257 as @a[dx=26,dy=20,dz=26', 'new Box("bm:gutter", -321, 60, -257, -295, 80, -231)'),
]


def generate(G):
    java = open(JAVA).read()
    lines = [l for body in G.FUNCS.values() for l in body]
    for dp, jv in PLACES:
        assert any(dp in l for l in lines), f'a protected place moved in the datapack - no line has {dp!r}: update Guard.java and phase289'
        assert jv in java, f'Guard.java no longer says {jv!r} (the datapack still has {dp!r})'
    tags = set(re.search(r'TAGS = Set\.of\(([^)]*)\)', java).group(1).replace('"', '').replace(' ', '').split(','))
    assert tags == set(guard.IN.values()), f'Guard.TAGS {sorted(tags)} != guard.IN\'s places {sorted(guard.IN.values())}'
    return len(PLACES) + len(tags)
