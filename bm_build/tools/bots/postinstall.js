// After `npm install`: teach minecraft-protocol 1.68.0 / minecraft-data 3.117.0 to speak 26.4 (or 26.3 with BM_VER=26.3), the
// way the bots need it.
//  - minecraft-data's 26.1 protocol table is replaced by ours (patches/; the 26.1 original is kept as .orig)
//  - setProtocol.js: the handshake announces process.env.PV when set (lib.js / lib_resp.js: 778 for 26.4, 777 for 26.3)
//  - (26.4) compress.js / play.js: an offline login's compression starts only once login_acknowledged is sent
//  - client.js: bundle delimiters are passed through as packets instead of holding everything back
// Safe to run again; stops loudly if the packages ever change under it (the versions are pinned in package.json).
const fs = require('fs');
const path = require('path');
const nm = path.join(__dirname, 'node_modules');
const proto = path.join(nm, 'minecraft-data/minecraft-data/data/pc/26.1/protocol.json');
const VER = process.env.BM_VER || '26.4';
const ours = path.join(__dirname, `patches/minecraft-data-26.1-protocol-as-${VER}.json`);
if (!fs.existsSync(proto + '.orig')) fs.copyFileSync(proto, proto + '.orig');
fs.copyFileSync(ours, proto);
function edit(rel, from, to) {
  const f = path.join(nm, rel); const s = fs.readFileSync(f, 'utf8');
  if (s.includes(to)) return;
  if (!s.includes(from)) throw new Error(`postinstall: ${rel} has changed - can't patch it (expected: ${from})`);
  fs.writeFileSync(f, s.replace(from, to));
}
edit('minecraft-protocol/src/client/setProtocol.js', 'protocolVersion: options.protocolVersion,',
     'protocolVersion: process.env.PV ? parseInt(process.env.PV) : options.protocolVersion,');
edit('minecraft-protocol/src/client.js', "if (this._hasBundlePacket && parsed.metadata.name === 'bundle_delimiter') {",
     "if (false && this._hasBundlePacket && parsed.metadata.name === 'bundle_delimiter') {");
// (26.4) the server sends the threshold, but both ends switch compression on only after login_acknowledged
edit('minecraft-protocol/src/client/compress.js', '  function onCompressionRequest (packet) {\n    client.compressionThreshold = packet.threshold',
     '  function onCompressionRequest (packet) {\n    if (+process.env.PV >= 778 && client.state === \'login\') { client.bmThreshold = packet.threshold; return }\n    client.compressionThreshold = packet.threshold');
edit('minecraft-protocol/src/client/play.js', "      client.write('login_acknowledged', {})\n",
     "      client.write('login_acknowledged', {})\n      if (client.bmThreshold !== undefined) { client.compressionThreshold = client.bmThreshold; client.bmThreshold = undefined }\n");
// (26.4) the command tree is read raw - minecraft-protocol's signed-argument scan would call it impossible and disconnect
edit('minecraft-protocol/src/client/chat.js', "  client.on('declare_commands', (packet) => {\n",
     "  client.on('declare_commands', (packet) => {\n    if (!packet.nodes) return\n");
fs.writeFileSync(path.join(__dirname, 'active_version.txt'), VER + '\n');
console.log(`bm-bots: minecraft-protocol patched for ${VER}`);
