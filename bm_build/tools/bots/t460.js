// t460 (3.4n): THE PACK'S DIMENSIONS, KEPT BY THE COMPANION (moddim.py, body/Dims). The Gutter's and the Hollow Throne's
// rules for the players in them run from bm:mod/dim/* - by the mod, only while someone's there - and the loops skip them; 
// (3.4r: the Companion is required - the loops' copies are gone). The modded server only, as a regular
// player put in place by rcon:
//   THE GUTTER     stepping into the Locker Hall: the honours note it (bm.hb_gg) and the gem rule takes you in (bm.gemlob);
//                  stepping back out to the Overworld lets the gem rule go
//                  a stray (out in the Gutter, no heist, no bag) is sent out of it
//   THE THRONE     arriving in the Hollow Throne: the honours note it (bm.hb_ht); dropping into the serpent's lair without its
//                  seal: the dark spits you back up to the den
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const flag = async () => +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? 0);
  const modded = await wait(6000, async () => (await flag()) === 1, 500);
  console.log(modded ? '(the modded server)' : '(the plain server)');
  if (!modded) { console.log('FAIL the Companion is required (3.4r: the pack\'s own way is gone) - run on the modded server: BM_PORT=25566 BM_RCON=25576'); process.exit(1); }
  const NM = 'Dim' + (Date.now() % 100000);
  const A = await bot(NM); await sleep(1200);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  const tagged = async (t) => /passed|count: 1/i.test(await run(`execute if entity @a[name=${NM},tag=${t}]`));
  const inDim = async (d) => /passed|count: 1/i.test(await run(`execute as ${NM} at @s if dimension ${d}`));
  const y = async () => +((await run(`data get entity ${NM} Pos[1]`)).match(/(-?[\d.]+)d$/) || [])[1];
  const X = 27600, Y = 120, Z = 25800;
  await run(`execute in minecraft:overworld run tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5}`); await sleep(1200);
  await run(`execute in minecraft:overworld run fill ${X - 2} ${Y} ${Z - 2} ${X + 2} ${Y} ${Z + 2} minecraft:stone`);
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`); await run(`effect give ${NM} minecraft:resistance 120 4 true`);
  for (const t of ['bm.hb_gg', 'bm.hb_ht', 'bm.gemlob', 'bm.apin', 'bm.gvok', 'bm.lgbag']) await run(`tag ${NM} remove ${t}`);
  await run(`spawnpoint ${NM} ${X} ${Y + 1} ${Z}`);
  // ---- the Gutter
  await run(`execute in bm:gutter run tp ${NM} -248.5 64 -244.5`);
  ok('Into the Gutter (the Locker Hall): the honours note it', await wait(4000, () => tagged('bm.hb_gg')));
  ok('...and the gem rule takes you in', await wait(2000, () => tagged('bm.gemlob')));
  await run(`execute in minecraft:overworld run tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5}`);
  ok('Back out to the Overworld: the gem rule lets go', await wait(3000, async () => !(await tagged('bm.gemlob'))));
  await run(`tag ${NM} remove bm.lgbag`); await run(`tag ${NM} remove bm.gvok`);
  await run(`execute in bm:gutter run tp ${NM} -150.5 80 -150.5`);
  ok('A stray out in the Gutter (no heist, no bag) is sent out of it', await wait(5000, async () => !(await inDim('bm:gutter'))));
  // ---- the Hollow Throne
  await run(`execute in bm:hollow_throne run tp ${NM} 1078.5 103 1083.5`);
  ok('Into the Hollow Throne: the honours note it', await wait(4000, () => tagged('bm.hb_ht')));
  await run(`execute in bm:hollow_throne run tp ${NM} 1078.5 12 1078.5`); await sleep(200);
  ok('Down into the serpent\'s lair without its seal: spat back up to the den', await wait(3000, async () => (await inDim('bm:hollow_throne')) && (await y()) > 60), `y ${await y()}`);
  await run(`execute in minecraft:overworld run tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5}`); await sleep(400);
  for (const t of ['bm.hb_gg', 'bm.hb_ht', 'bm.gemlob']) await run(`tag ${NM} remove ${t}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
