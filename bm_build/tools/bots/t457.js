// t457 (3.4m): THE COMPANION LEAVES A WORLD VANILLA CAN OPEN (Park.java, Outlive.java, outlive.py). Three phases; tools/park_check.sh
// drives the servers between them:
//   MOD   (BM_PHASE=mod, the modded server: BM_PORT=25566 BM_RCON=25576)
//         NOBODY SAVED INSIDE A PACK WORLD  ParkB logs off in the Gutter: their player file says the Overworld (its spawn, on the
//                                ground), their real spot in a bm.park= tag. They log back in: straight back in the Gutter, where
//                                they were, the tag gone (in the game nothing ever saw it)
//         HOME AT THE STOP       ParkA calls Bender (a regular player, his ball), and the server stops with them both still on:
//                                the saved world holds no trace of Bender (the region file read directly - at the next start the
//                                pack would send him home anyway, which would hide it); ParkB, on at the stop, is parked too
//   BARE  (BM_PHASE=bare, that world on bare vanilla: neither datapack nor mod): ParkB wakes in the Overworld at its spawn - on the
//         ground, not in a wall, not in the air; no trace of Bender at his spot
//   BACK  (BM_PHASE=back, the modded server again): ParkB, parked at the stop, logs in straight back in the Gutter
const { bot, rcon, sleep } = require('./lib_resp');
const fs = require('fs'), zlib = require('zlib'), path = require('path');
const res = [];
const PHASE = process.env.BM_PHASE || 'mod';
const WORLD = process.env.BM_WORLD || path.join(__dirname, '../../mod/run/world');
const SRV = process.env.BM_SRV || path.join(__dirname, '../../mod/run');
const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
const X = 27500, Y = 120, Z = 25800, DEN = [-248.5, 64, -244.5];
const A = 'ParkA', B = 'ParkB';
// ---- the saved files, read directly
const uuidOf = (name) => { try { return (JSON.parse(fs.readFileSync(path.join(SRV, 'usercache.json'))).find(e => e.name === name) || {}).uuid; } catch (e) { return null; } };
const playerFile = (name) => { const u = uuidOf(name); const f = u && path.join(WORLD, 'players/data', u + '.dat'); return f && fs.existsSync(f) ? zlib.gunzipSync(fs.readFileSync(f)) : null; };
const nbtStr = (buf, key) => { const k = Buffer.concat([Buffer.from([8, 0, key.length]), Buffer.from(key)]); const i = buf.indexOf(k); if (i < 0) return null; const j = i + k.length; return buf.slice(j + 2, j + 2 + buf.readUInt16BE(j)).toString(); };
const entityChunk = (bx, bz) => {
  const cx = Math.floor(bx / 16), cz = Math.floor(bz / 16), f = path.join(WORLD, `dimensions/minecraft/overworld/entities/r.${Math.floor(cx / 32)}.${Math.floor(cz / 32)}.mca`);
  if (!fs.existsSync(f)) return Buffer.alloc(0);
  const r = fs.readFileSync(f), i = ((cx & 31) + (cz & 31) * 32) * 4, off = (r.readUIntBE(i, 3)) * 4096;
  if (!off) return Buffer.alloc(0);
  const len = r.readUInt32BE(off); return zlib.inflateSync(r.slice(off + 5, off + 4 + len));
};
const benderSaved = () => { let n = 0; for (let dx = -32; dx <= 32; dx += 16) for (let dz = -32; dz <= 32; dz += 16) { const b = entityChunk(X + dx, Z + dz); if (b.includes('bm.bvpet') || b.includes('bm.bvp_') || b.includes('bm.lfa_bender')) n++; } return n; };

(async () => { const R = await rcon(); const run = c => R.run(c);
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const pos = async (n) => { const m = (await run(`data get entity ${n} Pos`)).match(/\[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const dim = async (n) => ((await run(`data get entity ${n} Dimension`)).match(/"([a-z_:]+)"/) || [])[1];
  const near = (p, q, d = 0.6) => p && Math.hypot(p[0] - q[0], p[1] - q[1], p[2] - q[2]) <= d;
  const backInGutter = async (label) => {
    const b = await bot(B); await sleep(2500);
    const d = await dim(B), p = await pos(B), t = await run(`tag ${B} list`);
    ok(`${label}: ${B} logs in straight back in the Gutter, where they were`, d === 'bm:gutter' && near(p, DEN), `${d} ${p && p.map(v => v.toFixed(1))}`);
    ok('...and the park tag is gone (nothing in the game sees it)', !/bm\.park=/.test(t), t);
    return b;
  };

  if (PHASE === 'mod') {
    ok('the Companion is running (#present bm.mod 1)', await wait(5000, async () => /has 1\b/.test(await run('scoreboard players get #present bm.mod'))));
    const a = await bot(A); await sleep(1000);
    a.chats.length = 0; a.cmd('gamemode creative'); await sleep(600);
    ok(`${A} is a regular player`, /unknown|incomplete|permission/i.test(a.chats.join(' ')));
    await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
    await run(`${O}fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y} ${Z + 8} minecraft:stone`); await run(`${O}fill ${X - 8} ${Y + 1} ${Z - 8} ${X + 8} ${Y + 5} ${Z + 8} minecraft:air`);
    await run(`${O}tp ${A} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(800); a.stand();
    await run(`gamemode survival ${A}`); await run(`clear ${A}`); await run(`effect give ${A} minecraft:resistance 900 4 true`);
    // ---- NOBODY SAVED INSIDE A PACK WORLD
    let b = await bot(B); await sleep(1000);
    await run(`execute in bm:gutter run tp ${B} ${DEN.join(' ')} 180 0`); await sleep(2000);
    ok(`${B} is in the Gutter`, (await dim(B)) === 'bm:gutter');
    b.end(); await sleep(2000);
    let f = playerFile(B);
    ok(`${B}'s player file (logged off in the Gutter) says the Overworld`, f && nbtStr(f, 'Dimension') === 'minecraft:overworld', f ? nbtStr(f, 'Dimension') : 'no file');
    ok('...their real spot rides along in a bm.park tag', f && f.includes(`bm.park=bm:gutter@${DEN[0].toFixed(3)},${DEN[1].toFixed(3)},${DEN[2].toFixed(3)}`));
    b = await backInGutter('BACK ON');
    // ---- HOME AT THE STOP
    await run('kill @e[tag=bm.bvpet]'); await run(`scoreboard players set ${A} bm.bvcd 0`); await run(`loot replace entity ${A} hotbar.1 loot bm:items/bv_ball`); await sleep(300);
    a.slot(1); await sleep(250); a.use(); await sleep(300); a.release();
    const BV = `@e[type=minecraft:wolf,tag=bm.bvpet,x=${X},y=${Y},z=${Z},distance=..30]`;
    ok(`${A} calls Bender with his ball`, await wait(5000, async () => (await cnt(BV)) === 1));
    await sleep(2500);
    ok('...his body is out with him', (await cnt(`@e[type=minecraft:item_display,tag=bm.bvp_body,x=${X},y=${Y},z=${Z},distance=..30]`)) === 1);
    await run('kill @e[type=minecraft:armor_stand,tag=t457ref]');
    await run(`${O}summon minecraft:armor_stand ${X + 6} ${Y + 1} ${Z + 6} {Tags:["t457ref"],NoGravity:1b,Invisible:1b,Marker:1b}`);   // (a plain stand: the bare phase knows Bender's chunk is in once it sees it)
    await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
    console.log('  stopping the server with both on, Bender out...');
    run('stop').catch(() => {});
    await sleep(1500);
    for (let i = 0; i < 120 && require('child_process').spawnSync('pgrep', ['-f', 'KnotServer']).status === 0; i++) await sleep(500);
    ok('the server stopped', require('child_process').spawnSync('pgrep', ['-f', 'KnotServer']).status !== 0);
    ok('HOME AT THE STOP: the saved world holds no trace of Bender (host or body)', benderSaved() === 0, `${benderSaved()} chunks hold some`);
    f = playerFile(B);
    ok(`...and ${B}, on in the Gutter at the stop, is parked in their file too`, f && nbtStr(f, 'Dimension') === 'minecraft:overworld' && f.includes('bm.park=bm:gutter@'), f ? nbtStr(f, 'Dimension') : 'no file');
    console.log(`${res.filter(Boolean).length}/${res.length} passed`); process.exit(res.every(Boolean) ? 0 : 1);
  } else if (PHASE === 'bare') {
    ok('BARE: no pack, no mod (bare vanilla)', !/BlackMarket|bmcompanion/.test(await run('datapack list enabled')), await run('datapack list enabled'));
    const b = await bot(B); await sleep(3000);
    const d = await dim(B), p = await pos(B);
    ok(`BARE: ${B} wakes in the Overworld`, d === 'minecraft:overworld', `${d} ${p && p.map(v => v.toFixed(1))}`);
    const at = (dy, what) => run(`execute in minecraft:overworld positioned ${p[0]} ${p[1] + dy} ${p[2]} if block ~ ~ ~ ${what}`);
    const ground = !/passed/i.test(await at(-0.5, '#minecraft:replaceable')) || /passed/i.test(await at(-0.5, 'minecraft:water'));
    const free = /passed/i.test(await at(0.2, '#minecraft:replaceable')) && /passed/i.test(await at(1.2, '#minecraft:replaceable'));
    ok('...at its spawn, on the ground (something solid under their feet)', ground, (await at(-0.5, '#minecraft:replaceable')));
    ok('...not in a wall (room for feet and head)', free);
    await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
    ok("BARE: Bender's spot is loaded (the plain stand left there is in)", await wait(15000, async () => (await cnt('@e[type=minecraft:armor_stand,tag=t457ref]')) >= 1, 250));
    await sleep(1000);
    const left = [];
    for (const t of ['wolf', 'item_display', 'marker']) { const n = await cnt(`@e[type=minecraft:${t},x=${X},y=${Y},z=${Z},distance=..40]`); if (n) left.push(`${n} ${t}`); }
    ok('BARE: no trace of Bender at his spot (no host, no body)', left.length === 0, left.join(', '));
    await run('kill @e[type=minecraft:armor_stand,tag=t457ref]');
    await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
    b.end(); await sleep(800);
  } else {
    ok('the Companion is running again', await wait(5000, async () => /has 1\b/.test(await run('scoreboard players get #present bm.mod'))));
    const b = await backInGutter('BACK (parked at the stop)');
    b.end(); await sleep(800);
  }
  R.end();
  console.log(`${res.filter(Boolean).length}/${res.length} passed`); process.exit(res.every(Boolean) ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
