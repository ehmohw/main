"""Build patches/minecraft-data-26.1-protocol-as-26.4.json from the 26.3 table and the game's own packet reports
(26.3's and 26.4's `--reports` packets.json: tools/build_ref263.py makes them under $BM_MC/gen/out/reports).
usage: python3 patches/mk264.py   (from tools/bots)
What 26.4 changed on the wire, and what's done here:
 - login: hello -> key, login_compression -> setup_compression (same ids); login_finished gains a session id and an options
   byte; a new apply_options / options_applied pair (online-mode encryption only - offline it isn't sent)
 - configuration: the command tree can come here too (commands, 0x15)
 - play: add_entity_motion at 0x02 (everything after moves up one); the spawn info lost hashedSeed and isDebug;
   commands, transfer, explode and entity_position_sync changed shape - read raw (the bots don't use them)
Compression starting only after login_acknowledged is postinstall.js's job (compress.js / play.js)."""
import json
d = json.load(open('patches/minecraft-data-26.1-protocol-as-26.3.json'))
a = json.load(open('/home/claude/mc263/gen/out/reports/packets.json')); b = json.load(open('/home/claude/mc264/gen/out/reports/packets.json'))
REST = ["container", [{"name": "data", "type": "restBuffer"}]]
NEW = {('login', 'clientbound', 'minecraft:apply_options'): ('apply_options', ["container", [{"name": "options", "type": "i8"}]]),
       ('login', 'serverbound', 'minecraft:options_applied'): ('options_applied', ["container", []]),
       ('configuration', 'clientbound', 'minecraft:commands'): ('declare_commands', REST),
       ('play', 'clientbound', 'minecraft:add_entity_motion'): ('add_entity_motion', ["container", [{"name": "entityId", "type": "varint"}, {"name": "data", "type": "restBuffer"}]])}
RENAME = {'minecraft:key': 'minecraft:hello', 'minecraft:setup_compression': 'minecraft:login_compression'}
for st in ('status', 'login', 'configuration', 'play'):
    for dd, side in (('toClient', 'clientbound'), ('toServer', 'serverbound')):
        T = d[st][dd]['types']; pk = T['packet']
        mp = pk[1][0]['type'][1]['mappings']; sw = pk[1][1]['type'][1]['fields']
        van3 = {v['protocol_id']: k for k, v in a[st][side].items()}
        name_of = {van3[int(k, 16)]: v for k, v in mp.items() if int(k, 16) in van3}
        newmp = {}
        for van, v in b[st][side].items():
            i = v['protocol_id']; key = (st, side, van)
            if key in NEW:
                n, typ = NEW[key]; T['packet_' + n] = typ; sw[n] = 'packet_' + n; newmp[hex(i)] = n; continue
            n = name_of.get(van)
            if n is None and side == 'clientbound': n = name_of.get(RENAME.get(van, ''))
            if n is None: raise SystemExit(f'no name for {key}')
            newmp[hex(i)] = n
        pk[1][0]['type'][1]['mappings'] = newmp
d['login']['toClient']['types']['packet_success'][1] += [{"name": "sessionId", "type": "UUID"}, {"name": "options", "type": "i8"}]
for st in ('play', 'configuration'):
    T = d[st]['toClient']['types']
    for n in ('packet_declare_commands', 'packet_transfer', 'packet_explosion', 'packet_sync_entity_position'):
        if n in T: T[n] = REST
SI = d['play']['toClient']['types']['SpawnInfo']; si = SI[1]
SI[1] = [f for f in si if f['name'] not in ('hashedSeed', 'isDebug')]
json.dump(d, open('patches/minecraft-data-26.1-protocol-as-26.4.json', 'w'))
print('26.4 table:', len(d['play']['toClient']['types']['packet'][1][0]['type'][1]['mappings']), 'play clientbound packets')
# the play login packet carries onlineMode before enforcesSecureChat (the old table left it as a stray trailing byte)
d = json.load(open('patches/minecraft-data-26.1-protocol-as-26.4.json'))
L = d['play']['toClient']['types']['packet_login'][1]
if not any(f['name'] == 'onlineMode' for f in L):
    L.insert([f['name'] for f in L].index('enforcesSecureChat'), {"name": "onlineMode", "type": "bool"})
json.dump(d, open('patches/minecraft-data-26.1-protocol-as-26.4.json', 'w'))
