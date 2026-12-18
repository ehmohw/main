// t461 (3.4n): CLICKS ANSWERED BY THE COMPANION (modclick.py, body/Clicks) and LOOP LINES THAT WAIT FOR THEIR ENTITIES
// (modtags.py, body/Present). The modded server only (3.4r: the Companion is required). A regular player sets up a Hollow Gate and works
// its sockets with REAL clicks (use_entity / attack packets on the socket's interaction, not data set by rcon):
//   CLICK      holding the Emblem of the Brood, right-click its socket: it goes in
//   PUNCH      sneak + punch it: it comes back out
//   (modded)   the loops' copies of the click lines stand down - the mod answers within a tick or two
//   PRESENCE   (modded) #bm.hgate bm.mtag is 1 while the gate stands, 0 once it's packed up
const { bot, rcon, sleep } = require('./lib_resp');
const X = 10880, Y = 200, Z = 10800;
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const flag = async () => +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? 0);
  const modded = await wait(6000, async () => (await flag()) === 1, 500);
  console.log(modded ? '(the modded server)' : '(the plain server)');
  if (!modded) { console.log('FAIL the Companion is required (3.4r: the pack\'s own way is gone) - run on the modded server: BM_PORT=25566 BM_RCON=25576'); process.exit(1); }
  const NM = 'Click' + (Date.now() % 100000);
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const inv = async (q) => { const m = (await run(`clear ${NM} ${q} 0`)).match(/Found (\d+)/); return m ? +m[1] : 0; };
  const mtag = async (t) => { const r = await run(`scoreboard players get #${t} bm.mtag`); const m = r.match(/has (-?\d+)/); return m ? +m[1] : null; };
  const A = await bot(NM); await sleep(1200);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(1500);
  await run(`${O}fill ${X - 10} ${Y} ${Z - 10} ${X + 10} ${Y} ${Z + 10} stone`); await run(`${O}fill ${X - 10} ${Y + 1} ${Z - 10} ${X + 10} ${Y + 8} ${Z + 10} air`);
  await run(`${O}kill @e[type=!player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`); await sleep(300);
  if (modded) ok('(modded) no gate anywhere: #bm.hgate bm.mtag is 0 - the gate\'s loop lines pass', await wait(2000, async () => (await mtag('bm.hgate')) === 0 || (await cnt('@e[type=minecraft:marker,tag=bm.hgate]')) > 0));
  else ok('(plain) the presence scores are never set: every loop line runs', (await mtag('bm.hgate')) === null);
  await run(`loot replace entity ${NM} hotbar.0 loot bm:items/hollow_gate`); A.slot(0); await sleep(300);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 50`); await sleep(500);
  await wait(5000, async () => /passed/i.test(await run(`${O}execute if loaded ${X} ${Y} ${Z + 2}`)), 250);
  A.use(); await sleep(250); A.release(); await sleep(700);
  if ((await cnt('@e[type=minecraft:marker,tag=bm.hgate]')) === 0) { A.use(); await sleep(250); A.release(); await sleep(700); }   // (a first use as the chunk settles)
  ok('The gate stands', (await cnt('@e[type=minecraft:marker,tag=bm.hgate]')) === 1);
  if (modded) ok('(modded) ...and #bm.hgate bm.mtag is 1', (await mtag('bm.hgate')) === 1);
  const GZ = Math.floor(+((await run(`${O}data get entity @e[type=minecraft:marker,tag=bm.hgate,limit=1] Pos[2]`)).match(/(-?[\d.]+)d$/) || [])[1]);
  // the Brood's socket: the gate faces north (yaw 180) - its own left is west
  const sx = X + 0.5 - 2, sy = Y + 1 + 1.5 - 0.27, sz = GZ + 0.5 - 0.56;
  await run(`${O}tp ${NM} ${X - 1.5} ${Y + 1} ${GZ - 1.5} 0 0`); await sleep(800);
  const find = () => Object.values(A.ents).find(e => Math.abs(e.x - sx) < 0.3 && Math.abs(e.y - sy) < 0.3 && Math.abs(e.z - sz) < 0.3);
  ok('The client sees the Brood socket', await wait(3000, async () => !!find()), JSON.stringify(Object.values(A.ents).filter(e => Math.abs(e.x - sx) < 3 && Math.abs(e.z - sz) < 3).map(e => [e.x, e.y, e.z])).slice(0, 200));
  const sock = find();
  await run(`loot replace entity ${NM} weapon.mainhand loot bm:items/emblem_brood`); A.slot(0); await sleep(300);
  const t0 = Date.now();
  if (sock) A.interact(sock.entityId);
  const went = await wait(2000, async () => (await cnt('@e[type=minecraft:interaction,tag=bm.hgs_brood,tag=bm.hgfull]')) === 1, 25);
  ok('Right-click the socket holding its Emblem: it goes in', went && (await inv('*[custom_data~{bm:"emblem_brood"}]')) === 0, `${Date.now() - t0} ms`);
  A.input({ shift: true }); await sleep(300);
  if (sock) A.attack(sock.entityId);
  const back = await wait(2000, async () => (await inv('*[custom_data~{bm:"emblem_brood"}]')) === 1, 25);
  A.input({}); await sleep(200);
  ok('Sneak + punch it: the Emblem comes back out', back && (await cnt('@e[type=minecraft:interaction,tag=bm.hgs_brood,tag=bm.hgfull]')) === 0);
  A.input({ shift: true }); await sleep(300); if (sock) A.attack(sock.entityId); await sleep(700); A.input({});
  ok('Sneak + punch the empty gate: it packs up', await wait(2000, async () => (await cnt('@e[type=minecraft:marker,tag=bm.hgate]')) === 0));
  if (modded) ok('(modded) ...and #bm.hgate bm.mtag is back to 0', await wait(1500, async () => (await mtag('bm.hgate')) === 0));
  await run(`clear ${NM}`); await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
