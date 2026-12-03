// 3.2i: THE HEIST ALARM IS GONE, as a regular (non-op) player TestRat - every step a real packet (rcon sets the stage only: Tokens,
// the Ledger, an Alarm Jammer in the pockets, a switch left on from before).
//  - the tries page (the Ledger -> plan -> a tier) has no ALARM switch and no alarm line - and a switch left on from before is ignored;
//  - the old switch's button (7619), sent anyway, does nothing;
//  - the job: no alarm on it, no "Ghost" contract, the bar shows Tries and the Pot;
//  - an Alarm Jammer still carried is bought back: gone, 20 Gutter Coins each, and it says so.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const num = async c => +(((await run(c)).match(/(?:has |Found )(-?\d+)/) || [0, -1])[1]);
  const passes = async c => /passed/i.test(await run(c));
  const has = async iid => +(((await run(`clear TestRat *[minecraft:custom_data~{bm:"${iid}"}] 0`)).match(/Found (\d+)/) || [0, 0])[1]);
  const MINE = 'if score @s bm.gvi = TestRat bm.gvi';
  const iget = async (obj) => +(((await run(`execute as @e[type=minecraft:marker,tag=bm.gvinst] ${MINE} run scoreboard players get @s ${obj}`)).match(/has (-?\d+)/) || [0, -99])[1]);
  const done = () => { const n = res.filter(x => x).length; console.log(`${n}/${res.length} passed`); A.end(); R.end(); process.exit(n === res.length ? 0 : 1); };

  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));

  // ---- the Alarm Jammer, bought back
  await run('clear TestRat'); await run('gamemode survival TestRat');
  await run('loot give TestRat loot bm:items/alarm_jammer'); await run('loot give TestRat loot bm:items/alarm_jammer');
  A.bars.length = 0;
  const gone = await wait(4000, async () => (await has('alarm_jammer')) === 0, 250); await sleep(300);
  ok('two Alarm Jammers carried: bought back - gone, 40 Gutter Coins, and it says so', gone && (await has('gutter_coin')) === 40 && A.bars.some(b => /bought your Alarm Jammer back/.test(b)),
     `jammers ${await has('alarm_jammer')}, coins ${await has('gutter_coin')} | ${A.bars.join(' | ').slice(0, 160)}`);

  // ---- the tries page: no switch (one left on from before is ignored)
  for (let s = 0; s < 8; s++) await run(`function bm:p70/s${s}/clean`);
  await run('function bm:admin/plan_anywhere'); await run('function bm:admin/heist_variants_never');
  await run('clear TestRat'); await run('effect give TestRat resistance 900 4 true'); await run('effect give TestRat saturation 900 0 true');
  await run('tag TestRat remove bm.gvp'); await run('scoreboard players reset TestRat bm.pty'); await run('scoreboard players set TestRat bm.gvhc 0');
  await run('execute in minecraft:overworld run forceload add 12996 12996 13004 13004');
  await run('execute in minecraft:overworld run fill 12998 119 12998 13002 119 13002 stone'); await run('execute in minecraft:overworld run tp TestRat 13000.5 120 13000.5');
  await sleep(2000);
  for (let i = 0; i < 12; i++) await run('loot give TestRat loot bm:items/token');
  await run('loot replace entity TestRat hotbar.7 loot bm:items/fixers_ledger'); await run('scoreboard players set TestRat bm.gvu 5');
  await run('scoreboard players set TestRat bm.gval 1');      // (the stage: the switch left on from an older version)
  A.slot(7); await sleep(300); await A.useWait(); await sleep(400); A.cmd('trigger bm.act set 7809'); await sleep(800);
  A.dialogN.length = 0; A.cmd('trigger bm.act set 7603'); await sleep(1500);
  const pg = JSON.stringify(A.dialogN[A.dialogN.length - 1] || '');
  ok('the tries page: no ALARM switch, no alarm line - the tries are all there', /How many tries/.test(pg) && /3 TRIES/.test(pg) && /7 TRIES/.test(pg) && !/ALARM|alarm|7619/.test(pg),
     pg.slice(0, 200));
  A.cmd('trigger bm.act set 7619'); await sleep(800);
  ok('...the old switch\'s button, sent anyway: nothing (no page, the job not started)', !(await passes('execute if entity @a[name=TestRat,tag=bm.gvp]')));
  A.cmd('trigger bm.act set 7613');
  if (!ok('a job planned through the Ledger', await wait(40000, async () => passes('execute if entity @a[name=TestRat,tag=bm.gvp]'), 500))) return done();
  await sleep(2000);
  ok('...no alarm on it, though the old switch was on', (await iget('bm.gval')) !== 1 && (await iget('bm.gva')) <= 0, `gval ${await iget('bm.gval')} gva ${await iget('bm.gva')}`);
  ok('...and its contract isn\'t "Ghost"', (await iget('bm.gvct')) !== 1, `contract ${await iget('bm.gvct')}`);

  // ---- clean up
  for (let s = 0; s < 8; s++) await run(`function bm:p70/s${s}/clean`);
  await run('tag TestRat remove bm.gvp'); await run('clear TestRat'); await run('effect clear TestRat');
  await run('execute in minecraft:overworld run tp TestRat 13000.5 120 13000.5');
  await run('execute in minecraft:overworld run forceload remove 12996 12996 13004 13004');
  done();
})().catch(e => { console.error(e); process.exit(1); });
