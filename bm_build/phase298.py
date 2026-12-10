"""3.3c: TWO OF 26.4'S NEW LISTS, PUT TO WORK - the owner: "Do 3 & 6" (of the 26.4 additions: the effect-immunity lists, and the
mob pathfinding lists).

BOSSES SHRUG OFF POTION TRICKS  26.4's "immune to" lists (tags/entity_type/immune_to_*) work per mob TYPE, and the pack's bosses
              are husks, drowned and vindicators like any other - listing those would make every husk in the world immune. So
              the list is the pack's own, #bm:boss_shrugs (mob effects), and the Companion mod reads it (boss/Shrug.java): a
              player's splash or lingering potion or tipped arrow that would slow, weaken, poison, wither, float or freeze a
              boss lasts 2 s on it at most ("It shrugs it off"). The fights' own effects and the market's ability items give
              theirs by command, and are untouched. Without the mod the list is read by nothing, and the fights are as before.
WEBS ON THE WAY  26.4's pathfinding lists (tags/block/pathfinding/*) say how walking mobs treat a block. A cobweb was open air to
              them, so a follower in a crypt or a dungeon walked straight into the webs and stuck. Cobwebs go on the "sticky"
              list (with honey): every walking mob goes round a web when there's a way (cost 8, never forbidden), and the
              mod's followers go further round (FollowerAI: 16).
"""

SHRUGS = ['minecraft:slowness', 'minecraft:weakness', 'minecraft:poison', 'minecraft:wither', 'minecraft:levitation', 'minecraft:freezing']
STICKY = ['minecraft:cobweb']


def generate(G):
    G.wjson('bm/tags/mob_effect/boss_shrugs.json', {'values': SHRUGS})
    G.wjson('minecraft/tags/block/pathfinding/sticky.json', {'replace': False, 'values': STICKY})
    return len(SHRUGS), len(STICKY)
