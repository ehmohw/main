// t429 (3.2l/m/n): THE PARTNER WHEEL AND THE RAT PACK, APART - the owner: "Both items should be separate and live with the Fence. The
// partner wheel can be added to the ratpack", and "partners can be added to the wheel, but not to the rat pack UNLESS the wheel has
// been added to the ratpack" (phase290). BM_PORT/BM_RCON as usual (either server).
// rcon sets the stage (the items, a page's menu score, an old world's scores); a regular Survival player does the rest, with real
// item uses and the menus' own trigger commands:
//   the Pack, a partner's item in the off hand, no wheel on it: refused ("Partners go on a Partner Wheel"), nobody added
//   the Pack's Partners › (8661) without the wheel: refused, the Pack's page back
//   the WHEEL with a partner's item in the off hand: added; the wheel used alone: the Partners page
//   the wheel in the off hand, the Pack used: the wheel goes on the Pack (bm.rq_pwheel)
//   now the Pack takes a partner, and its Partners › opens the Partners page
//   an older world (partners on, no wheel anywhere): a Partner Wheel is handed over, once
const fs = require('fs'), path = require('path');
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 150) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const score = async (o, who = 'TestRat') => +((await run(`scoreboard players get ${who} ${o}`)).match(/has (-?\d+)/) || [0, -99])[1];
  const has = async (iid) => +(((await run(`clear TestRat *[minecraft:custom_data~{bm:"${iid}"}] 0`)).match(/Found (\d+)/) || [0, 0])[1]);
  // (which wheel slot each partner is: phase179's add<i>, read from the built wheel)
  const OUT = process.env.BM_OUT || path.join(__dirname, '..', '..', 'out_p2');
  const use_ = fs.readFileSync(path.join(OUT, 'BlackMarket_DP/data/bm/function/p179/w/wuse.mcfunction'), 'utf8');
  const slot = (iid) => +(use_.match(new RegExp(`bm:"${iid}"\\}\\]\\S* run return run function bm:p179/w/add(\\d+)`)) || [0, -1])[1];
  const EM = slot('emma_ribbon'), CE = slot('celi_charm');
  ok('the wheel\'s slots read from the build (Emma, Celi)', EM >= 0 && CE >= 0, `${EM}, ${CE}`);

  // (a floor to stand on, wherever the last test left TestRat)
  await R.run('execute in minecraft:overworld run forceload add 22592 22592 22608 22608'); await sleep(1500);
  await R.run('execute in minecraft:overworld run fill 22596 120 22596 22604 120 22604 minecraft:stone');
  await R.run('execute in minecraft:overworld run fill 22596 121 22596 22604 123 22604 minecraft:air');
  const A = await bot('TestRat'); await sleep(800); await R.run('execute in minecraft:overworld run tp TestRat 22600.5 121 22600.5'); await sleep(1200); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 600 4 true');
  await run('kill @e[type=minecraft:cat,tag=bm.emmapet]'); await run('kill @e[type=minecraft:wolf,tag=bm.celipet]');
  for (const i of [EM, CE]) await run(`scoreboard players set TestRat bm.pw${i} 0`);
  await run('scoreboard players set TestRat bm.rq_pwheel 0'); await run('tag TestRat add bm.pwmig');
  const saw = (re) => wait(6000, async () => A.chats.some(c => re.test(c)));
  const menuIs = (m) => wait(6000, async () => (await score('bm.menu')) === m);
  const use = async (slotN, sneak = false) => { A.slot(slotN); await sleep(250); if (sneak) { A.input({ shift: true }); await sleep(200); } A.use(); await sleep(400); A.release(); await sleep(800); if (sneak) { A.input({}); await sleep(200); } };
  const off = async (iid) => { await run(iid ? `loot replace entity TestRat weapon.offhand loot bm:items/${iid}` : 'item replace entity TestRat weapon.offhand with minecraft:air'); await sleep(300); };
  await run('loot replace entity TestRat hotbar.0 loot bm:items/partner_wheel');          // (the Rat Pack - its item id from before 3.1)
  await run('loot replace entity TestRat hotbar.1 loot bm:items/pwheel'); await sleep(600);

  // ---- the Pack without the wheel
  console.log('---- the Rat Pack, no wheel on it');
  await off('emma_ribbon'); A.chats.length = 0; await use(0); await sleep(500);
  ok('Emma\'s ribbon in the off hand, the Pack used: refused - "Partners go on a Partner Wheel"', (await saw(/Partners\sgo\son\sa\sPartner\sWheel/)) && (await score(`bm.pw${EM}`)) !== 1, `pw ${await score(`bm.pw${EM}`)}; ` + A.chats.slice(-1).join(''));
  ok('...the ribbon still in the off hand', (await has('emma_ribbon')) === 1);
  ok('3.2n: carrying the Pack counts as the Pack carried (bm.rpc - its own tag, not the wheel\'s)', await wait(2500, async () => /bm\.rpc/.test(await run('tag TestRat list'))));
  await off(null);
  await run('scoreboard players set TestRat bm.menu 8660'); A.chats.length = 0;            // (stage: the Pack's front page open)
  A.cmd('trigger bm.act set 8661'); await sleep(1800);
  ok('the Pack\'s Partners ›, no wheel on it: refused, the Pack\'s own page back', (await saw(/Partners\sgo\son\sa\sPartner\sWheel/)) && (await score('bm.menu')) === 8660,
     `menu ${await score('bm.menu')}; ` + JSON.stringify(A.chats));

  // ---- the wheel itself
  console.log('---- the Partner Wheel');
  await off('emma_ribbon'); await use(1); await sleep(500);
  ok('the wheel used, Emma\'s ribbon in the off hand: Emma on the wheel', (await score(`bm.pw${EM}`)) === 1);
  await off(null); const n0 = A.dialogN ? A.dialogN.length : 0; await use(1); await sleep(1800);
  ok('the wheel used alone: the Partners page', (await menuIs(3350)) && (!A.dialogN || A.dialogN.length > n0), `menu ${await score('bm.menu')}`);

  // ---- onto the Pack
  console.log('---- the wheel on the Pack');
  await run('item replace entity TestRat hotbar.1 with minecraft:air'); await off('pwheel'); await use(0); await sleep(500);
  ok('the wheel in the off hand, the Pack used: the wheel goes on the Pack', (await score('bm.rq_pwheel')) >= 1 && (await has('pwheel')) === 0, `rq ${await score('bm.rq_pwheel')}`);
  await off('celi_charm'); await use(0); await sleep(500);
  ok('now the Pack takes a partner: Celi\'s charm in the off hand - Celi on', await wait(6000, async () => (await score(`bm.pw${CE}`)) === 1));
  await off(null); await run('scoreboard players set TestRat bm.menu 8660'); A.cmd('trigger bm.act set 8661'); await sleep(1800);
  ok('...and its Partners › opens the Partners page', await menuIs(3350), `menu ${await score('bm.menu')}`);
  ok('carrying the Pack with the wheel on it counts as carrying the wheel (bm.pwc)', await wait(2500, async () => /bm\.pwc/.test(await run('tag TestRat list'))));

  // ---- an older world
  console.log('---- an older world');
  await run('clear TestRat'); await run('scoreboard players set TestRat bm.rq_pwheel 0'); await run('tag TestRat remove bm.pwmig'); A.chats.length = 0;
  const got = await wait(8000, async () => (await has('pwheel')) === 1);
  ok('partners on and no wheel anywhere: a Partner Wheel handed over', got && (await saw(/live\son\sa\sPartner\sWheel/)));
  await sleep(1500);
  ok('...once', (await has('pwheel')) === 1);

  for (const i of [EM, CE]) await run(`scoreboard players set TestRat bm.pw${i} 0`);
  await run('kill @e[type=minecraft:cat,tag=bm.emmapet]'); await run('kill @e[type=minecraft:wolf,tag=bm.celipet]');
  await run('clear TestRat'); await run('effect clear TestRat'); await run('scoreboard players set TestRat bm.menu 0');
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
