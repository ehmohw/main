// t450 (3.4l): THE WHEEL'S FULL HOUSE, AND THE GROUP HOLD. Fabric with the mod only:
//   BM_PORT=25566 BM_RCON=25576 node t450.js
// The owner: "trying to summon a follower from the quick access wheel, while 3 followers are already active, brings up the
// replace a follower menu. however, it just closes when choosing a follower to send home" - and "followers brought out while the
// group is on hold do not stay still but begin following".
// A regular (non-op) player with the mod's channel. rcon sets the stage (three followers out: Tullius, KillerWatt, Cecil - their own calls, their items carried,
// run as the player); Emma's ribbon goes on the Partner Wheel as a player puts it there (ribbon in the off hand, the wheel used).
//   FULL HOUSE   Emma's row pressed on the radial wheel: the card comes up; "Send Tullius home" pressed (its own command): Leo goes,
//                Emma comes - three out
//   GROUP HOLD   Hold (the crew command); Emma sent home and called again from the wheel: she holds where she arrives (the
//                mark bm.held), and stays put while you walk 12 blocks off; Hold again ("follow me"): she comes
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const NM = 'Wheel' + (Date.now() % 100000);
  const O = 'execute in minecraft:overworld run ';
  const X = 25400, Y = 120, Z = 25400;
  const F = { tul: '@e[type=minecraft:wolf,tag=bm.tupet]', kw: '@e[type=minecraft:wolf,tag=bm.kxpet]', cecil: '@e[type=minecraft:wolf,tag=bm.cecilpet]',
              emma: '@e[type=minecraft:cat,tag=bm.emmapet]' };
  const mine = async (k) => { await run(`${O}execute as ${F[k]} if score @s bm.pid = ${NM} bm.pid run tag @s add bm.t450m`);
    const m = (await run(`${O}execute if entity @e[tag=bm.t450m]`)).match(/count: (\d+)/i); await run(`${O}tag @e[tag=bm.t450m] remove bm.t450m`); return m ? +m[1] : 0; };
  const pos = async (sel) => { const m = (await run(`${O}data get entity ${sel} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const dist = (a, b) => a && b ? Math.hypot(a[0] - b[0], a[2] - b[2]) : 999;
  const E1 = `${F.emma.slice(0, -1)},limit=1]`;
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);

  const A = await bot(NM); await sleep(800);
  const screens = [];
  A.on('custom_payload', (p) => { if (p.channel !== 'bmcompanion:show') return;
    try { const t = nbt.simplify(nbt.protos.big.parsePacketBuffer('anonymousNbt', p.data).data); if (t.screen !== 'crew') screens.push(t); } catch (e) {} });
  A.write('custom_payload', { channel: 'minecraft:register', data: Buffer.from('bmcompanion:show\0bmcompanion:ask') });
  const ask = (o) => { const v = { type: 'compound', name: '', value: {} };
    for (const [k, x] of Object.entries(o)) v.value[k] = typeof x === 'number' ? { type: 'int', value: x } : { type: 'string', value: String(x) };
    A.write('custom_payload', { channel: 'bmcompanion:ask', data: nbt.protos.big.createPacketBuffer('anonymousNbt', v) }); };
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`); await run(`effect give ${NM} minecraft:resistance 900 4 true`);
  await run('time set 6000'); await run('gamerule doMobSpawning false');
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(1500);
  await run(`${O}fill ${X - 20} ${Y} ${Z - 20} ${X + 20} ${Y} ${Z + 20} minecraft:stone`); await run(`${O}fill ${X - 20} ${Y + 1} ${Z - 20} ${X + 20} ${Y + 6} ${Z + 20} minecraft:air`);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(500);
  A.stand();
  await run(`execute as ${NM} run function bm:p21/pid`);
  for (const o of ['bm.emcd', 'bm.lecd', 'bm.cecd', 'bm.cpcd']) await run(`scoreboard players reset ${NM} ${o}`);
  // (the three out: their own calls, run as the player, their items carried - the stage)
  for (const [i, it] of [[1, 'tul_coin'], [2, 'kw_spark'], [3, 'cecil_gem']]) await run(`loot replace entity ${NM} hotbar.${i} loot bm:items/${it}`);
  for (const f of ['p132/try_summon', 'p79/pet/try', 'p46/pet/try_summon']) { await run(`execute as ${NM} at @s run function bm:${f}`); await sleep(1200); }
  await sleep(2000);
  const three = [await mine('tul'), await mine('kw'), await mine('cecil')];
  ok('the stage: Tullius, KillerWatt and Cecil out', three.every(n => n === 1), JSON.stringify(three));

  // Emma's ribbon onto the wheel, as a player does it
  await run(`loot replace entity ${NM} hotbar.0 loot bm:items/emma_ribbon`); await run(`loot replace entity ${NM} hotbar.4 loot bm:items/pwheel`); await sleep(300);
  A.slot(0); await sleep(250); A.swap(); await sleep(400); A.slot(4); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(1500);
  A.slot(8); await sleep(300);
  const rowOf = async (re) => { screens.length = 0; ask({ op: 'pw_list' }); await sleep(1200);
    const pl = screens.find(s => s.screen === 'partners'); return pl && (pl.acts || []).find(a => re.test(JSON.stringify(a))); };
  const cmdOf = (row) => row ? JSON.stringify(row).match(/trigger bm\.act set \d+/)[0] : '';
  let row = await rowOf(/emma_ribbon/);
  ok('Emma\'s ribbon is on the wheel: "Call Emma"', row && /Call Emma/.test(JSON.stringify(row)), JSON.stringify(row || '').slice(0, 140));

  // ================================================================== the full house
  console.log('---- the full house');
  const n0 = A.dialogN.length;
  ask({ op: 'pw_do', cmd: cmdOf(row) });
  ok('the wheel: the full-house card comes up', await wait(4000, async () => A.dialogN.length > n0 && /FULL HOUSE/.test(A.dialogs[A.dialogs.length - 1])),
     (A.dialogs[A.dialogs.length - 1] || '').slice(0, 120));
  const btns = A.buttons().map(b => b.label);
  ok('...a "Send Tullius home" button on it', btns.some(l => /Send Tullius home/.test(l)), btns.join(' | '));
  const b = A.click(/Send Tullius home/);
  ok('...pressed (its own command)', !!b, b && b.command);
  ok('Tullius goes home and Emma comes: Emma out, Tullius gone', await wait(8000, async () => (await mine('emma')) === 1 && (await mine('tul')) === 0),
     `emma ${await mine('emma')}, tullius ${await mine('tul')}`);
  ok('...three out (KillerWatt, Cecil, Emma)', (await mine('kw')) === 1 && (await mine('cecil')) === 1);

  // ================================================================== the group hold
  console.log('---- the group hold');
  await sleep(6000);                                        // (Emma's been out over 5 s: a follower of the hold, not a newcomer)
  A.bars.length = 0;
  ask({ op: 'cmd', c: 'hold' }); await sleep(800);
  const held = async (k) => /count: [1-9]/i.test(await run(`${O}execute if entity ${F[k].slice(0, -1)},tag=bm.held]`));
  ok('Hold: KillerWatt, Cecil and Emma hold their posts', (await held('kw')) && (await held('cecil')) && (await held('emma')), A.bars.slice(-1).join(''));
  row = await rowOf(/emma_ribbon/);
  ask({ op: 'pw_do', cmd: cmdOf(row) });                    // (her row: "Send Emma home")
  ok('Emma sent home from the wheel', await wait(6000, async () => (await mine('emma')) === 0));
  await sleep(1500);
  row = await rowOf(/emma_ribbon/);
  ask({ op: 'pw_do', cmd: cmdOf(row) });                    // ("Call Emma")
  ok('...called again: she\'s out', await wait(8000, async () => (await mine('emma')) === 1));
  ok('...and joins the hold where she arrived (marked)', await wait(3000, async () => await held('emma')));
  await sleep(1500);
  const post = await pos(E1);
  await A.walkTo(X + 12.5, Z + 0.5); await sleep(4000);
  ok('walked 12 blocks off: she stays at her post', dist(await pos(E1), post) < 2.5, `${dist(await pos(E1), post).toFixed(1)} from her post`);
  ask({ op: 'cmd', c: 'hold' }); await sleep(800);          // (again: "follow me")
  ok('Hold again ("Follow me"): she comes to you', await wait(10000, async () => dist(await pos(E1), [X + 12.5, 0, Z + 0.5]) < 5 && !(await held('emma'))),
     `${dist(await pos(E1), [X + 12.5, 0, Z + 0.5]).toFixed(1)} from you`);

  // tidy: everyone home
  for (const k of ['kw', 'cecil', 'emma', 'tul']) await run(`${O}execute as ${F[k]} if score @s bm.pid = ${NM} bm.pid run tp @s ~ -500 ~`);
  await run(`clear ${NM}`);
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  await sleep(500); process.exit(pass === res.length ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
