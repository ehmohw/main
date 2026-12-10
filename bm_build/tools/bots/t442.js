// t442 (3.4b): CUSHIONS AS SEATS (the mod's life/Cushions, Idle) - the owner: "cushions have been added and could be used for
// sitting animations". 26.3's cushions are seats: a follower on one rides it, in its own seated pose. Fabric with the mod only:
//   BM_PORT=25566 BM_RCON=25576 node t442.js
// A regular (non-op) player with the mod's channel calls Leo, Bender and Cecil with their own items; rcon only sets the stage (the
// cushions, the place):
//   TOLD TO SIT    sneak + right-click Leo (dirt in hand: the pack's sit) beside a free cushion - he sits ON it (riding it,
//                  Sitting); a right-click stands him - off it, and no tag of ours left on him. Then Cecil the same (3.4d: his
//                  robe made him a "floater", left out of sitting)
//   YOU SIT DOWN   the player right-clicks a cushion and sits; with free cushions round about, Leo, Bender and Cecil each take one
//                  (riding it, seated) - never the one you're on, never the same one
//   YOU GET UP     sneak off it and walk away - all three get up off their cushions and come along
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 24680, Y = 120, Z = 24600;
  const report = async () => await run('bmcompanion life TestRat');
  const HOST = { leo: 'minecraft:wolf,tag=bm.leopet', bender: 'minecraft:wolf,tag=bm.bvpet', cecil: 'minecraft:wolf,tag=bm.cecilpet' };
  const ITEM = { leo: 'leo_crest', bender: 'bv_ball', cecil: 'cecil_gem' }, CD = { leo: 'bm.lecd', bender: 'bm.bvcd', cecil: 'bm.cpcd' };
  const sel = (k) => `@e[type=${HOST[k]},limit=1,sort=nearest,x=${X},y=${Y},z=${Z},distance=..40]`;
  const CU = `minecraft:cushion,x=${X},y=${Y},z=${Z},distance=..20`;

  const A = await bot('TestRat'); await sleep(800);
  A.write('custom_payload', { channel: 'minecraft:register', data: Buffer.from('bmcompanion:show\0bmcompanion:ask') });
  const uuidOf = async (s) => { const m = (await run(`${O}data get entity ${s} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };
  const entOf = async (s) => { const u = await uuidOf(s); return Object.values(A.ents).find(e => e.objectUUID === u); };
  const touch = async (s, sneak) => { const e = await entOf(s); if (!e) return false;
    if (sneak) { A.input({ shift: true }); await sleep(250); }
    A.interact(e.entityId, sneak); await sleep(600);
    if (sneak) { A.input({}); await sleep(200); } return true; };
  const vehicle = async (s) => await run(`${O}execute as ${s} on vehicle run data get entity @s UUID`);    // ("" when it rides nothing)
  const onCushion = async (k) => /Cushion has/.test(await run(`${O}execute as ${sel(k)} on vehicle run data get entity @s Pos`));
  const sitting = async (k) => /1b$/.test((await run(`${O}data get entity ${sel(k)} Sitting`)).trim());
  const tagged = async (k) => /bm\.lifecu/.test(await run(`${O}data get entity ${sel(k)} Tags`));

  A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('weather clear');
  await run(`${O}forceload add ${X - 20} ${Z - 20} ${X + 20} ${Z + 20}`);
  await run(`${O}fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y} ${Z + 8} minecraft:grass_block`);
  await run(`${O}fill ${X - 8} ${Y + 1} ${Z - 8} ${X + 8} ${Y + 4} ${Z + 8} minecraft:air`);
  await run(`${O}kill @e[type=${CU}]`);
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 180 0`); await sleep(1500);
  await run('bmcompanion life TestRat');
  const ask = (o) => { const v = { type: 'compound', name: '', value: {} };
    for (const [k, x] of Object.entries(o)) v.value[k] = typeof x === 'number' ? { type: 'int', value: x } : { type: 'string', value: String(x) };
    A.write('custom_payload', { channel: 'bmcompanion:ask', data: nbt.protos.big.createPacketBuffer('anonymousNbt', v) }); };
  ask({ op: 'life_opt', fetch: 1, chatter: 0 }); await sleep(400);      // (quiet: no scene of their own in the middle)

  // ================================================================ Leo, Bender and Cecil, called with their own items
  const ks = ['leo', 'bender', 'cecil'];
  for (let i = 0; i < ks.length; i++) { await run(`scoreboard players set TestRat ${CD[ks[i]]} 0`); await run(`loot replace entity TestRat hotbar.${i} loot bm:items/${ITEM[ks[i]]}`); }
  await sleep(500);
  for (let i = 0; i < ks.length; i++) {
    if (/count: [1-9]/i.test(await run(`${O}execute if entity ${sel(ks[i])}`))) continue;
    A.slot(i); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(1600); }
  A.slot(8);
  for (let i = 0; i < ks.length; i++) { await run(`item replace entity TestRat inventory.${i} from entity TestRat hotbar.${i}`); await run(`item replace entity TestRat hotbar.${i} with minecraft:air`); }
  ok('Leo, Bender and Cecil called with their own items', await wait(10000, async () => /\n  leo:/.test(await report()) && /\n  bender:/.test(await report()) && /\n  cecil:/.test(await report()), 500), await report());
  await wait(20000, async () => !/flags (3[2-9]|[4-9]\d)/.test(await report()), 500);
  for (const k of ks) if (await sitting(k)) await run(`${O}data modify entity ${sel(k)} Sitting set value 0b`);
  await sleep(1500);

  // ================================================================ told to sit beside a cushion (Leo, and Cecil: a robe, not a floater)
  await run('item replace entity TestRat hotbar.8 with minecraft:dirt 1'); await sleep(400);
  for (const [k, Name] of [['leo', 'Leo'], ['cecil', 'Cecil (a robe, not a floater: he sits like the rest)']]) {
    await run(`${O}kill @e[type=${CU}]`);
    await A.walkTo(X + 1.7, Z + 0.5); await A.walkTo(X + 0.5, Z + 0.5);   // (a step and back: no idle seat of another's takes the new cushion first)
    const lp = (await run(`${O}data get entity ${sel(k)} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/).slice(1).map(Number);
    await run(`${O}summon minecraft:cushion ${lp[0].toFixed(2)} ${Math.floor(lp[1])} ${(lp[2] + 0.6).toFixed(2)} {color:"red"}`);
    await touch(sel(k), true);
    ok(`TOLD TO SIT: sneak + right-click sits ${Name} (the pack's sit)`, await wait(3000, async () => await sitting(k)));
    ok('...and beside a free cushion, sits ON it (riding it)', await wait(3000, async () => await onCushion(k)), await report());
    ok('...still seated there a moment later', (await sleep(3000), await onCushion(k) && await sitting(k)));
    await touch(sel(k), false);
    ok('...a right-click stands them: up off the cushion', await wait(3000, async () => !(await onCushion(k)) && !(await sitting(k))), await report());
    ok('...no tag of ours left', !(await tagged(k)));
  }
  await run('item replace entity TestRat hotbar.8 with minecraft:air');
  await run(`${O}kill @e[type=${CU}]`);
  await sleep(1500);

  // ================================================================ you sit down on a cushion: they join you
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 180 0`); await sleep(1000);
  await run(`${O}summon minecraft:cushion ${X + 0.5} ${Y + 1} ${Z - 1.5} {color:"red",Tags:["bm.t442me"]}`);
  for (const [dx, dz] of [[3, -1.5], [-2, -1.5], [0.5, -4.5]]) await run(`${O}summon minecraft:cushion ${X + 0.5 + dx} ${Y + 1} ${Z + dz} {color:"blue"}`);
  await sleep(800);
  const mine = `@e[type=minecraft:cushion,tag=bm.t442me,limit=1]`;
  const me = await entOf(mine);
  A.interact(me.entityId, false); await sleep(300); A.ride(180, 0, {});
  ok('YOU SIT DOWN: TestRat right-clicks a cushion and sits on it', await wait(3000, async () => /Cushion has/.test(await run(`${O}execute as TestRat on vehicle run data get entity @s Pos`))));
  const all = async (fn) => { for (const k of ks) if (!(await fn(k))) return false; return true; };
  ok('...Leo, Bender and Cecil each take a cushion of their own (riding it, seated)', await wait(40000, async () => await all(onCushion) && await all(sitting), 500), await report());
  const vs = []; for (const k of ks) vs.push((await vehicle(sel(k))).slice(-50)); const mv = await run(`${O}data get entity ${mine} UUID`);
  ok('...not the one you\'re on, and none the same', vs.every(v => v && !mv.includes(v)) && new Set(vs).size === ks.length);
  ok('...and they stay put while you sit', (await sleep(5000), await all(onCushion)));

  // ================================================================ you get up and walk off
  A.ride(180, 0, { shift: true }); await sleep(600); A.ride(180, 0, {}); await sleep(300); A.unride();
  ok('YOU GET UP: TestRat sneaks off the cushion', await wait(3000, async () => !/Cushion has/.test(await run(`${O}execute as TestRat on vehicle run data get entity @s Pos`))));
  await sleep(500); A.stand(); await A.walkTo(X + 0.5, Z + 5.5);
  ok('...all three get up off their cushions', await wait(8000, async () => await all(async k => !(await onCushion(k)) && !(await sitting(k))), 500), await report());
  ok('...no tag of ours left on any', await all(async k => !(await tagged(k))));

  // (the stage cleared: the cushions, their items away - they go home)
  await run(`${O}kill @e[type=${CU}]`);
  for (const k of ks) await run(`clear TestRat *[minecraft:custom_data~{bm:"${ITEM[k]}"}]`);
  await sleep(1500);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`);
  A.end(); await sleep(500); process.exit(res.every(Boolean) ? 0 : 1);
})();
