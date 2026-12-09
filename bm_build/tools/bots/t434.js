// t434 (3.2s): HOLD NEVER MAKES A SECOND COPY (mod/.../body/Crew.java: the leash and the bm.held mark) - the owner: "Ensure the
// hold feature won't cause issues with duplicate followers being summoned due to unloaded chunks". Fabric with the mod only:
//   BM_PORT=25566 BM_RCON=25576 node t434.js
// A regular (non-op) player with the mod's channel, Emma called with her ribbon and her row pressed from the Partner Wheel (as the
// wheel's key does it). rcon sets the stage: floors at A and, 600 blocks off (well past the view distance), B; the player moved
// between them (a teleport, the case a walk can't make); a stray's mark staged (bm.held, as a crash would leave it).
//   LEASH      held, walked 20 blocks off: still at her post; 60 off (past the leash, 48): "left the post to catch up", by you, unmarked
//   TELEPORT   held, then teleported 600 blocks: she comes along within a second - never left held in a chunk that unloads
//   BACKSTOP   a marked Emma left in a chunk that unloads (you in the Nether): the wheel can't see her ("Call Emma") - called, a new Emma; back at A
//              with the new one, the old loads... and goes: one Emma, the new one
//   NO TWIN    a marked Emma left behind (you in the Nether), no other called: back at A she stays - the mark off, the same Emma, brought to you
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const AX = 23400, BX = 24000, Y = 120, Z = 23400;
  const EM = '@e[type=minecraft:cat,tag=bm.emmapet]', E1 = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]';
  const mine = async (D = O) => { await run(`${D}execute as ${EM} if score @s bm.pid = TestRat bm.pid run tag @s add bm.t434m`);
    const m = (await run(`${D}execute if entity @e[type=minecraft:cat,tag=bm.t434m]`)).match(/count: (\d+)/i); await run(`${D}tag @e[type=minecraft:cat,tag=bm.t434m] remove bm.t434m`); return m ? +m[1] : 0; };
  // (away = the Nether: a marked stray whose owner is in another world waits - the twin check comes first, when you're back)
  const N = 'execute in minecraft:the_nether run ';
  const away = async () => { await run(`${N}fill -3 119 -3 3 119 3 minecraft:stone`); await run(`${N}fill -3 120 -3 3 123 3 minecraft:air`);
    await run(`${N}tp TestRat 0.5 120 0.5`); await sleep(1500); };
  const uuidOf = async (sel) => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; ([-\d, ]+)\]/); return m ? m[1] : null; };
  const pos = async (sel) => { const m = (await run(`${O}data get entity ${sel} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const dist = (a, b) => a && b ? Math.hypot(a[0] - b[0], a[2] - b[2]) : 999;
  const marked = async () => /passed|count: [1-9]/i.test(await run(`${O}execute if entity @e[type=minecraft:cat,tag=bm.emmapet,tag=bm.held]`));
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);

  const A = await bot('TestRat'); await sleep(800);
  const at = async (x, z) => { await run(`${O}tp TestRat ${x + 0.5} ${Y + 1} ${z + 0.5} -90 0`); await sleep(1500); };
  const floor = async (x) => { await at(x, Z); await run(`${O}fill ${x - 30} ${Y} ${Z - 12} ${x + 70} ${Y} ${Z + 12} minecraft:stone`);
    await run(`${O}fill ${x - 30} ${Y + 1} ${Z - 12} ${x + 70} ${Y + 6} ${Z + 12} minecraft:air`); };
  A.stand();
  const screens = [];
  A.on('custom_payload', (p) => { if (p.channel !== 'bmcompanion:show') return;
    try { const t = nbt.simplify(nbt.protos.big.parsePacketBuffer('anonymousNbt', p.data).data); if (t.screen !== 'crew') screens.push(t); } catch (e) {} });
  A.write('custom_payload', { channel: 'minecraft:register', data: Buffer.from('bmcompanion:show\0bmcompanion:ask') });
  const ask = (o) => { const v = { type: 'compound', name: '', value: {} };
    for (const [k, x] of Object.entries(o)) v.value[k] = typeof x === 'number' ? { type: 'int', value: x } : { type: 'string', value: String(x) };
    A.write('custom_payload', { channel: 'bmcompanion:ask', data: nbt.protos.big.createPacketBuffer('anonymousNbt', v) }); };
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('scoreboard players set TestRat bm.pw0 0'); await run('scoreboard players reset TestRat bm.emcd');
  await run(`kill ${EM}`);
  await floor(BX); await floor(AX);
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await sleep(300);
  A.slot(0); await sleep(250); A.use(); await sleep(400); A.release();
  ok('Emma called with her ribbon (as a player)', await wait(15000, async () => (await mine()) === 1));
  await sleep(3000); A.slot(8);

  // ================================================================== the leash
  console.log('---- the leash');
  A.bars.length = 0;
  ask({ op: 'cmd', c: 'hold' }); await sleep(800);
  const post = await pos(E1);
  ok('held: she carries the mark (bm.held)', await marked());
  await A.walkTo(AX + 20.5, Z + 0.5); await sleep(2500);
  ok('walked 20 blocks off: still at her post', dist(await pos(E1), post) < 2.5);
  await at(AX + 60, Z);
  ok('60 blocks off (past the leash): "left the post to catch up with you"', await wait(3000, async () => A.bars.some(b => /left the post to catch up/.test(b))), A.bars.slice(-1).join(''));
  ok('...she\'s by you, the mark off', await wait(4000, async () => dist(await pos(E1), [AX + 60.5, 0, Z + 0.5]) < 6 && !(await marked())),
     `${dist(await pos(E1), [AX + 60.5, 0, Z + 0.5]).toFixed(1)} from you, marked ${await marked()}`);

  // ================================================================== a teleport
  console.log('---- a teleport');
  await at(AX, Z); await sleep(2000);
  ask({ op: 'cmd', c: 'hold' }); await sleep(800);
  ok('held again', await marked());
  await at(BX, Z);
  ok('teleported 600 blocks: she comes along (one Emma, by you, unmarked)', await wait(5000, async () => (await mine()) === 1 && dist(await pos(E1), [BX + 0.5, 0, Z + 0.5]) < 8 && !(await marked())),
     `${await mine()} Emma, ${dist(await pos(E1), [BX + 0.5, 0, Z + 0.5]).toFixed(1)} from you`);

  // ================================================================== the backstop: a marked Emma left in a chunk that unloads
  console.log('---- the backstop');
  // (the stage, at A: her mark as a lost hold leaves it (a crash, a restart), and her held fast (NoAI) as you go - her chunk unloads)
  await at(AX, Z); await run(`${O}tp ${E1} TestRat`); await sleep(1000);
  await run(`tag ${E1} add bm.held`); await run(`${O}data merge entity ${E1} {NoAI:1b}`);
  const oldU = await uuidOf(E1);
  await away();
  ok('away in the Nether: her chunk unloaded - no Emma of yours in the loaded world', await wait(20000, async () => (await mine()) === 0, 500), `${await mine()} Emma at ${JSON.stringify(await pos(E1))}, sitting ${await run(`${O}data get entity ${E1} Sitting`)}`);
  await run('loot replace entity TestRat hotbar.4 loot bm:items/pwheel'); await sleep(300);
  A.slot(0); await sleep(250); A.swap(); await sleep(400); A.slot(4); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(1500);
  A.slot(8); screens.length = 0;
  ask({ op: 'pw_list' }); await sleep(1200);
  const pl = screens.find(s => s.screen === 'partners');
  const row = pl && (pl.acts || []).find(a => /emma_ribbon/.test(JSON.stringify(a)));
  ok('the wheel can\'t see her there: "Call Emma" (the duplicate risk)', row && /Call Emma/.test(JSON.stringify(row)), JSON.stringify(row || '').slice(0, 160));
  const cmd = row ? JSON.stringify(row).match(/trigger bm\.act set \d+/)[0] : '';
  A.bars.length = 0;
  ask({ op: 'pw_do', cmd });
  ok('...called from the wheel: a new Emma by you', await wait(15000, async () => (await mine(N)) === 1), A.bars.join(' | '));
  const newU = (await run(`${N}data get entity ${E1} UUID`)).match(/\[I; ([-\d, ]+)\]/)?.[1];
  ok('...a different Emma', newU && newU !== oldU);
  await sleep(2000);
  await run(`${N}tp ${E1} TestRat`);
  await run(`${N}execute as ${E1} in minecraft:overworld run tp @s ${AX + 1.5} ${Y + 1} ${Z + 0.5}`);       // (the new one comes back to A with you)
  await at(AX, Z);
  const both = await wait(4000, async () => (await mine()) >= 1);
  await sleep(4000);
  const left = await uuidOf(E1);
  ok('back at A with the new Emma: the old one loads and goes - one Emma, the new one', both && (await mine()) === 1 && left === newU,
     `${await mine()} Emma; kept ${left === newU ? 'the new' : left === oldU ? 'the OLD' : left}`);

  // ================================================================== no twin: the mark just comes off
  console.log('---- no twin');
  await run(`${O}data merge entity ${E1} {NoAI:1b}`); await run(`tag ${E1} add bm.held`);
  const u2 = await uuidOf(E1);
  await away();
  ok('a marked Emma left behind: unloaded', await wait(20000, async () => (await mine()) === 0, 500));
  await at(AX + 20, Z);
  await run(`${O}data merge entity ${E1} {NoAI:0b}`);
  ok('back near her (none other called): she stays - the same Emma, the mark off', await wait(8000, async () => (await mine()) === 1 && !(await marked()) && (await uuidOf(E1)) === u2),
     `${await mine()} Emma, marked ${await marked()}`);

  // tidy (she goes home, as her row does it)
  ask({ op: 'pw_do', cmd }); await sleep(2500);
  await run(`kill ${EM}`); await run('clear TestRat'); await run('scoreboard players reset TestRat bm.emcd');
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  await sleep(500); process.exit(pass === res.length ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
