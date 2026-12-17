// t458 (3.4n): THE HOLLOW GATE IN REAL BLOCKS (phase61). The owner: "make the hollow throne portal an actual solid block".
// Runs on either server. A regular player sets the gate up: the arch is vanilla blocks (polished / chiselled deepslate,
// deepslate tiles, a tile-slab crown, crying obsidian sockets) round a 3x3 opening, with no display model. With the Emblems
// set (as t48 sets them), the pane fills the opening. Breaking one of its blocks (the player, in creative) makes the gate
// fall: the Gate and every set Emblem drop, the rest of the arch goes, and a broken block's own drop is taken (no farming).
// A gate from before 3.4n (a display-model gate) is rebuilt in blocks, its set Emblems moving to their new sockets.
const { bot, rcon, sleep } = require('./lib_resp');
const X = 10840, Y = 200, Z = 10800;
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const NM = 'Gate' + (Date.now() % 100000);
  const cnt = async (sel) => { const r = await run(`${O}execute if entity ${sel}`); const m = r.match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const inv = async (q) => { const r = await run(`clear ${NM} ${q} 0`); const m = r.match(/Found (\d+)/); return m ? +m[1] : 0; };
  const blk = async (x, y, z, b) => /passed/i.test(await run(`${O}execute if block ${x} ${y} ${z} ${b}`));
  const A = await bot(NM); await sleep(1200);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(1500);
  await run(`${O}fill ${X - 10} ${Y} ${Z - 10} ${X + 10} ${Y} ${Z + 10} stone`); await run(`${O}fill ${X - 10} ${Y + 1} ${Z - 10} ${X + 10} ${Y + 8} ${Z + 10} air`);
  await run(`${O}kill @e[type=!player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`);
  // ---- set it up
  await run(`loot replace entity ${NM} hotbar.0 loot bm:items/hollow_gate`); A.slot(0); await sleep(300);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 50`); await sleep(500);
  A.use(); await sleep(250); A.release(); await sleep(700);
  ok('Use the Hollow Gate on the ground: it stands, and leaves your hand', (await cnt('@e[type=minecraft:marker,tag=bm.hgate,tag=bm.hgblk]')) === 1 && (await inv('*[custom_data~{bm:"hollow_gate"}]')) === 0);
  const pz = (await run(`${O}data get entity @e[type=minecraft:marker,tag=bm.hgate,limit=1] Pos[2]`)).match(/(-?[\d.]+)d$/);
  const GZ = Math.floor(+pz[1]);                         // (facing you, north: the arch runs east-west along z = GZ)
  ok('...an arch of real blocks: deepslate pillars, crying obsidian sockets, a tiled lintel and a crowned keystone',
     (await blk(X - 2, Y + 1, GZ, 'minecraft:polished_deepslate')) && (await blk(X + 2, Y + 1, GZ, 'minecraft:polished_deepslate')) &&
     (await blk(X - 2, Y + 2, GZ, 'minecraft:crying_obsidian')) && (await blk(X + 2, Y + 3, GZ, 'minecraft:crying_obsidian')) &&
     (await blk(X, Y + 4, GZ, 'minecraft:deepslate_tiles')) && (await blk(X - 2, Y + 4, GZ, 'minecraft:chiseled_deepslate')) &&
     (await blk(X, Y + 5, GZ, 'minecraft:crying_obsidian')) && (await blk(X + 1, Y + 5, GZ, 'minecraft:deepslate_tile_slab')), `z ${GZ}`);
  ok('...round an open 3x3 doorway, with no display model and five sockets', (await blk(X, Y + 1, GZ, 'minecraft:air')) && (await blk(X - 1, Y + 3, GZ, 'minecraft:air')) &&
     (await cnt('@e[type=minecraft:item_display,tag=bm.hgd]')) === 0 && (await cnt('@e[type=minecraft:interaction,tag=bm.hgs]')) === 5);
  // ---- Emblems in: the pane fills the doorway
  for (const d of ['brood', 'frost', 'tide', 'hex', 'keep']) {
    await run(`item replace entity ${NM} weapon.mainhand with air`); await run(`loot replace entity ${NM} weapon.mainhand loot bm:items/emblem_${d}`); await sleep(150);
    await run(`${O}data merge entity @e[type=minecraft:interaction,tag=bm.hgs_${d},limit=1] {interaction:{timestamp:1L,player:[I;0,0,0,1]}}`);
    await run(`${O}data modify entity @e[type=minecraft:interaction,tag=bm.hgs_${d},limit=1] interaction.player set from entity ${NM} UUID`); await sleep(500);
  }
  ok('All five Emblems set: the gate opens, its pane filling the doorway', (await cnt('@e[type=minecraft:marker,tag=bm.hgon]')) === 1 && (await cnt('@e[type=minecraft:item_display,tag=bm.hgp]')) === 1 &&
     (await cnt('@e[type=minecraft:item_display,tag=bm.hge]')) === 5);
  const model = await run(`${O}data get entity @e[type=minecraft:item_display,tag=bm.hgp,limit=1] item.components`);
  ok('...the 3x3 pane (bm:hollow_pane)', /hollow_pane/.test(model), model.slice(-60));
  // ---- break a block: the gate falls
  await run(`${O}gamemode creative ${NM}`); await run(`${O}tp ${NM} ${X - 2.5 + 0} ${Y + 1} ${GZ - 1.5} 0 30`); await sleep(500);
  A.write('block_dig', { status: 0, location: { x: X - 2, y: Y + 1, z: GZ }, face: 2, sequence: A.seq++ }); await sleep(900);
  ok('Break a block of the arch: the gate falls (no marker, sockets or Emblems left standing)', await wait(2000, async () => (await cnt('@e[type=minecraft:marker,tag=bm.hgate]')) === 0 &&
     (await cnt('@e[type=minecraft:interaction,tag=bm.hgs]')) === 0 && (await cnt('@e[type=minecraft:item_display,tag=bm.hge]')) === 0 && (await cnt('@e[type=minecraft:item_display,tag=bm.hgp]')) === 0));
  ok('...the rest of the arch crumbles away', (await blk(X + 2, Y + 1, GZ, 'minecraft:air')) && (await blk(X, Y + 5, GZ, 'minecraft:air')) && (await blk(X, Y + 4, GZ, 'minecraft:air')));
  const drops = async (id) => cnt(`@e[type=minecraft:item,x=${X},y=${Y + 2},z=${GZ},distance=..6,nbt={Item:{id:"${id}"}}]`);
  const gateDrop = await cnt(`@e[type=minecraft:item,x=${X},y=${Y + 2},z=${GZ},distance=..6,nbt={Item:{components:{"minecraft:custom_data":{bm:"hollow_gate"}}}}]`);
  let emb = 0; for (const d of ['brood', 'frost', 'tide', 'hex', 'keep']) emb += (await inv(`*[custom_data~{bm:"emblem_${d}"}]`)) + await cnt(`@e[type=minecraft:item,x=${X},y=${Y + 2},z=${GZ},distance=..6,nbt={Item:{components:{"minecraft:custom_data":{bm:"emblem_${d}"}}}}]`);
  const gateHeld = await inv('*[custom_data~{bm:"hollow_gate"}]');   // (one may already be in the hand of the player beside it)
  ok('...the Hollow Gate and all five Emblems drop', gateDrop + gateHeld === 1 && emb === 5, `gate ${gateDrop}, emblems ${emb}`);
  await run(`${O}kill @e[type=minecraft:item,x=${X},y=${Y + 2},z=${GZ},distance=..8]`);
  // ---- no farming: a block broken with its drop (an explosion's way) - the drop goes with the arch
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`);
  await run(`loot replace entity ${NM} hotbar.0 loot bm:items/hollow_gate`); A.slot(0);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 50`); await sleep(500); A.use(); await sleep(250); A.release(); await sleep(700);
  ok('Set up again', (await cnt('@e[type=minecraft:marker,tag=bm.hgate,tag=bm.hgblk]')) === 1);
  await run(`${O}setblock ${X + 2} ${Y + 2} ${GZ} minecraft:air destroy`); await sleep(700);
  const farm = (await drops('minecraft:crying_obsidian')) + (await drops('minecraft:polished_deepslate')) + (await drops('minecraft:deepslate_tiles'));
  ok('A block blown out: the gate falls, and no deepslate or crying obsidian is left to pick up', (await cnt('@e[type=minecraft:marker,tag=bm.hgate]')) === 0 && farm === 0, `drops ${farm}`);
  await run(`${O}kill @e[type=minecraft:item,x=${X},y=${Y + 2},z=${GZ},distance=..8]`);
  // ---- a gate from before 3.4n: rebuilt in blocks
  const S = 1.5, loc = (xm, ym, zm) => [-(xm - 8) / 16 * S, (ym + 14) / 16 * S, -(zm - 8) / 16 * S + 0.06];
  const OLD = { brood: [-8, 4, 4], frost: [-8, 16, 4], tide: [8, 28.5, 3], hex: [24, 16, 4], keep: [24, 4, 4] };
  const MX = X + 0.5, MY = Y + 1, MZ = Z + 3.5;                // (facing north, yaw 180: ^x is west... the marker's own left)
  await run(`${O}summon minecraft:marker ${MX} ${MY} ${MZ} {Tags:["bm.hgate"],Rotation:[180f,0f]}`);
  await run(`${O}summon minecraft:item_display ${MX} ${MY} ${MZ} {Tags:["bm.hgd"],item:{id:"minecraft:paper",count:1,components:{"minecraft:item_model":"bm:hollow_gate"}},Rotation:[180f,0f]}`);
  for (const [d, m] of Object.entries(OLD)) {
    const [x, y, z] = loc(...m);
    await run(`${O}execute positioned ${MX} ${MY} ${MZ} rotated 180 0 positioned ^${x} ^${y - 0.27} ^${z} run summon minecraft:interaction ~ ~ ~ {Tags:["bm.hgs","bm.hgs_${d}"${d === 'tide' ? ',"bm.hgfull"' : ''}],width:0.55f,height:0.55f,response:1b}`);
  }
  await run(`${O}execute positioned ${MX} ${MY} ${MZ} rotated 180 0 positioned ^${loc(...OLD.tide)[0]} ^${loc(...OLD.tide)[1]} ^${loc(...OLD.tide)[2]} run summon minecraft:item_display ~ ~ ~ {Tags:["bm.hge","bm.hge_tide"],item:{id:"minecraft:paper",count:1,components:{"minecraft:item_model":"bm:emblem_tide"}}}`);
  const rebuilt = await wait(3500, async () => (await cnt('@e[type=minecraft:marker,tag=bm.hgate,tag=bm.hgblk]')) === 1);
  const mzb = Math.floor(MZ);
  ok('A gate from before: rebuilt in blocks where its space is clear (its display model gone)', rebuilt && (await blk(X - 2, Y + 1, mzb, 'minecraft:polished_deepslate')) &&
     (await blk(X, Y + 5, mzb, 'minecraft:crying_obsidian')) && (await cnt('@e[type=minecraft:item_display,tag=bm.hgd]')) === 0);
  const tide = await run(`${O}execute positioned ${X + 0.5} ${Y + 5.5} ${mzb + 0.5} if entity @e[type=minecraft:interaction,tag=bm.hgs_tide,tag=bm.hgfull,distance=..1]`);
  const temb = await run(`${O}execute positioned ${X + 0.5} ${Y + 5.5} ${mzb + 0.5} if entity @e[type=minecraft:item_display,tag=bm.hge_tide,distance=..1]`);
  ok('...its set Emblem moved to the keystone socket with it', /passed|count: 1/i.test(tide) && /passed|count: 1/i.test(temb), tide.slice(-20) + ' / ' + temb.slice(-20));
  // pack it away (sneak + punch, every socket empty first)
  const punch = async (d) => { A.input({ shift: true }); await sleep(250); await run(`${O}data merge entity @e[type=minecraft:interaction,tag=bm.hgs_${d},limit=1] {attack:{timestamp:1L,player:[I;0,0,0,1]}}`);
    await run(`${O}data modify entity @e[type=minecraft:interaction,tag=bm.hgs_${d},limit=1] attack.player set from entity ${NM} UUID`); await sleep(500); A.input({}); await sleep(200); };
  await run(`gamemode survival ${NM}`); await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${mzb - 1.5} 0 0`); await sleep(400);
  await punch('tide'); await punch('tide');
  ok('Sneak + punch: the Emblem out, then the gate packs up - its blocks with it', (await cnt('@e[type=minecraft:marker,tag=bm.hgate]')) === 0 && (await inv('*[custom_data~{bm:"hollow_gate"}]')) >= 1 &&
     (await blk(X - 2, Y + 1, mzb, 'minecraft:air')) && (await blk(X, Y + 5, mzb, 'minecraft:air')));
  await run(`${O}kill @e[x=${X},y=${Y},z=${Z},distance=..20,type=!player]`); await run(`clear ${NM}`);
  await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
