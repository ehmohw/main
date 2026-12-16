"""3.4m: THE WORLD OUTLIVES THE PACK - a build pass. The owner: "the vanilla game must continue working if both mod & datapack
are removed" (a later Minecraft the pack and the Companion never caught up with). tools/bare_vanilla.sh + t456 take a world that
ran with both, remove both and open it on bare vanilla. What vanilla does by itself: an item keeps everything but the pack's
parts of it (a pack enchantment, disc song or banner pattern is dropped, the item stays); a pack painting turns into a vanilla
one; a player in a pack dimension comes back in the Overworld. Two things it can't mend, made safe here:

  INVISIBILITY IS LEASED, NOT FOREVER  a custom-modelled mob is an invisible vanilla host. Left with infinite invisibility, it
          stays an invisible wolf (or husk, or witch...) for ever once the pack is gone - an invisible hostile, for a boss. So
          the pack's invisibility is a 60-second lease at amplifier 7 (an amplifier no potion gives and that changes nothing),
          renewed each second while it runs low: every `invisibility infinite` and every `duration:-1` invisibility the pack
          writes becomes the lease, and each second any infinite invisibility on anything (an older world's hosts, a structure's
          or another source's) is turned into the lease too. With the pack gone, nothing renews it: within a minute every host
          shows as its plain vanilla mob. A reveal still works (effect clear: nothing renews what isn't there), and a player's own
          invisibility potion (amplifier 0) is never touched.
  OUT AT THE STOP, HOME AT THE STOP   a follower's body is display entities the pack moves each tick. A server stopped with
          followers out saved them out - without the pack, the host walks off and the body stays standing where it was for
          good. Each follower already goes home when its owner is gone (its follow function's `unless entity @a[tag=bm.fown]`);
          bm:mod/stop - run by the Companion as the server stops - marks every player gone (bm.stop) and runs every follow
          function once, so every follower goes home the way it does at a logout, before the world is saved - and anything
          still fading out (a body going home fades over the next ticks, and after a stop there are none) goes at once. (Without the
          Companion nothing runs at a stop; the next start sends them home as ever.)"""
import re

LEASE_S, LOW_T, AMP = 60, 600, 7          # (seconds a lease lasts; ticks left under which it's renewed; its amplifier)
_INF = re.compile(r'(minecraft:invisibility) infinite(?: \d+)?(?: (?:true|false))?')
_EFF = re.compile(r'\{[^{}]*id:"minecraft:invisibility"[^{}]*\}')
_GO = re.compile(r'^execute unless entity @a\[tag=bm\.fown\] run return run function bm:([\w/]+)$')
_CALL = re.compile(r'execute as (@e\[)')
_FADE = re.compile(r'tag @[a-z](?:\[[^\]]*\])? add (bm\.[a-z0-9_]*fade)\b')


def _lease_nbt(m):
    s = m.group(0)
    if 'duration:-1' not in s: return s
    s = s.replace('duration:-1', f'duration:{LEASE_S * 20}')
    s, n = re.subn(r'amplifier:\d+b?', f'amplifier:{AMP}b', s)
    return s if n else s[:-1] + f',amplifier:{AMP}b}}'


def _close(s, i):
    d = 0
    for j in range(i, len(s)):
        if s[j] in '[{': d += 1
        elif s[j] in ']}':
            d -= 1
            if d == 0: return j
    raise ValueError(s)


def lease(G):
    n = 0
    for name, lines in G.FUNCS.items():
        for i, l in enumerate(lines):
            if 'invisibility' not in l: continue
            new = _INF.sub(rf'\1 {LEASE_S} {AMP} true', l)
            new = _EFF.sub(_lease_nbt, new)
            if new != l: lines[i] = new; n += 1
    G.wjson('bm/predicate/lease/low.json', {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {
        'minecraft:effects': {'minecraft:invisibility': {'amplifier': AMP, 'duration': {'max': LOW_T}}}}})
    G.wjson('bm/predicate/lease/forever.json', {'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {
        'minecraft:effects': {'minecraft:invisibility': {'duration': {'max': -1}}}}})
    G.FUNCS['loop/second'] += [f'effect give @e[predicate=bm:lease/forever] minecraft:invisibility {LEASE_S} {AMP} true',
                               f'effect give @e[predicate=bm:lease/low] minecraft:invisibility {LEASE_S} {AMP} true']
    return n


def stop(G):
    follow = {}
    for name, lines in G.FUNCS.items():
        for i, l in enumerate(lines):
            m = _GO.match(l)
            if m:
                lines[i] = l.replace('@a[tag=bm.fown]', '@a[tag=bm.fown,tag=!bm.stop]'); follow[name] = m.group(1)
    sels = []
    for name, lines in G.FUNCS.items():
        for l in lines:
            for f in follow:
                if l.endswith(f' run function bm:{f}'):
                    m = _CALL.search(l)
                    if not m: continue
                    a = m.start(1); sel = l[a:_close(l, a + 2) + 1]
                    line = f'execute as {sel} at @s run function bm:{f}'
                    if line not in sels: sels.append(line)
    found = {l.rsplit('bm:', 1)[1] for l in sels}
    missing = sorted(set(follow) - found)
    assert not missing, f'outlive: follow functions nothing calls as a host: {missing}'
    # (going home fades a body out over the next ticks - after a stop there are none: whatever is still fading goes now)
    fades = sorted({m.group(1) for ls in G.FUNCS.values() for l in ls for m in _FADE.finditer(l)})
    G.fn('mod/stop', ['tag @a add bm.stop'] + sels + ['tag @a remove bm.stop'] + [f'kill @e[tag={t},type=!minecraft:player]' for t in fades]
             + ['kill @e[type=minecraft:marker,tag=bm.lfa]'])      # (a life moment's anchor: it ends itself over a few ticks)
    return len(follow), len(sels)


def apply(G):
    return (lease(G),) + stop(G)
