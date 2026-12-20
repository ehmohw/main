// 3.4u: THE TIDE CONCH ON THE RAT PACK (the owner: "allow the tide conch to be added and used from the Pocket tab on the Rat Pack"),
// as a regular player - rcon only sets the stage (the conch and the Pack handed over, bm.hnany as the royal homecoming gives it):
// the conch in his off hand and the Pack used: it goes on the Pack; the Pocket page lists it; pressed: Queen Ava's Honours open
// (the Tide Conch's list), the conch still on the Pack, the Pack back in his hand; at the Font he isn't handed a second conch
// (the Font's "a lost conch" check counts the Pack); taken back once from the Pocket page.
const { bot, rcon, sleep } = require('./lib_resp');
(async () => {
  const res = [];
  const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const num = async c => +(((await run(c)).match(/(?:Count: |has |data: |Found )(-?\d+)/) || [0, -1])[1]);
  const sc = (o) => num(`scoreboard players get TestRat ${o}`);
  const has = async (iid) => Math.max(0, await num(`clear TestRat *[minecraft:custom_data~{bm:"${iid}"}] 0`));
  const X = 21140, Y = 180, Z = 16040;
  await run(`forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run(`fill ${X - 8} ${Y - 1} ${Z - 8} ${X + 8} ${Y - 1} ${Z + 8} minecraft:smooth_stone`);
  await run(`fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y + 4} ${Z + 8} minecraft:air`);
  const A = await bot('TestRat'); await sleep(2500);
  await run(`tp TestRat ${X + 0.5} ${Y} ${Z + 0.5} 0 0`); await sleep(1200); A.stand(); await sleep(300);
  { const _p = A.press.bind(A); A.press = async (re, ms) => { await sleep(500); return _p(re, ms); }; }
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('effect give TestRat resistance 600 4 true');
  await run('clear TestRat');
  const pid = await sc('bm.pid');
  await run('scoreboard players set TestRat bm.rq_tide_conch 0'); await run(`data remove storage bm:pw p${pid}.rq_tide_conch`);
  await run('tag TestRat add bm.hnany');                               // (the homecoming's gift: the conch answers him)

  await run('loot replace entity TestRat hotbar.0 loot bm:items/partner_wheel'); A.slot(0); await sleep(300);
  const openP = async () => { A.slot(0); await sleep(200); await run('scoreboard players set TestRat bm.gvhc 0'); return A.useWait(2500); };

  // ---- on from the off hand
  await run('loot replace entity TestRat weapon.offhand loot bm:items/tide_conch'); await sleep(300);
  A.chats.length = 0; A.slot(0); await sleep(250); A.use(); await sleep(350); A.release(); await sleep(900);
  ok('the Tide Conch in his off hand and the Pack used: it goes on the Pack (he is told)', (await has('tide_conch')) === 0 && (await sc('bm.rq_tide_conch')) === 1 &&
     A.chats.some(c => /goes on your Rat Pack/.test(c)), A.chats.slice(-1).join(''));

  // ---- the Pocket page lists it; pressed: her Honours, anywhere
  await openP(); await A.press(/Pocket/);
  ok('Pocket: the Tide Conch listed', A.buttons().some(b => /Tide Conch/.test(b.label)), A.buttons().map(b => b.label).join(' | ').slice(0, 200));
  const tp = await A.press(/Tide Conch/);
  const d = A.dialogs[A.dialogs.length - 1] || '';
  ok('...pressed: Queen Ava\'s Honours open (the Tide Conch\'s list), as using it', tp && tp.next && /QUEEN AVA'S HONOURS/.test(d) && /Tide Conch/.test(d), d.slice(0, 160));
  ok('...the conch stays on the Pack, the Pack back in his hand', (await sc('bm.rq_tide_conch')) === 1 && (await has('tide_conch')) === 0 &&
     /partner_wheel/.test(await run('data get entity TestRat SelectedItem')));
  ok('...« Rat Pack on its list', A.buttons().some(b => /« Rat Pack/.test(b.label)), A.buttons().map(b => b.label).join(' | ').slice(0, 200));

  // ---- the Font's "a lost conch" check counts the Pack: no second conch
  A.chats.length = 0;
  await run('execute as TestRat at @s run function bm:p201/open'); await sleep(600);
  ok('at the Font: no second conch handed over while his is on the Pack', (await has('tide_conch')) === 0 && !A.chats.some(c => /hands you back the Tide Conch/.test(c)), A.chats.join(' | ').slice(0, 160));

  // ---- taken back once
  await openP(); await A.press(/Pocket/); await A.press(/Press to:/); await A.press(/Tide Conch/); await sleep(900);
  ok('Pocket: the conch taken back once', (await has('tide_conch')) === 1 && (await sc('bm.rq_tide_conch')) === 0);

  await run('clear TestRat'); await run('tag TestRat remove bm.hnany');
  const n = res.filter(x => x).length; console.log(`\n${n}/${res.length} passed`);
  process.exit(n === res.length ? 0 : 1);
})();
