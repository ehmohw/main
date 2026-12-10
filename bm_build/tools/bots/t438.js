// t438 (3.2t): WRAITHFIRE EMMA DOESN'T DIP AS YOU SET OFF (phase57 p57/state_eth) - the owner: "Stand idle, Emma will fly in her
// wraithfire form. Walk (I have speed II) she suddenly jerks to the ground and then immediately rises back up to fly. Stop walking
// and repeat the process to see it happen again." Setting off, she sped up through her walking band for a few ticks and touched
// down (state 1, her body 1 block lower), then flew (state 5). Now she touches down only after walking slowly for 12 ticks running.
// rcon sets the stage (a floor, the ribbon and the heart in TestRat's hands, Speed II). A regular Survival player does the rest: the
// ribbon used, the heart given to Emma by right-clicking her, then standing and walking off, three times. Her body's height is read
// read every ~50 ms (rcon, as fast as it answers) - a dip lasts several ticks, so none slips between two reads.
//   idle: she hovers (her body 1.58 above the floor; walking, 0.58)
//   each of three set-offs (stand 4 s, then walk 14 blocks at a sprint's pace): her body never drops below 1.2 above the floor (the old dip: to 0.58, all three times)
//   walking slowly beside you on the ground for a while (state 1 seen), she still walks - t432's walk kept
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 200) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 22700, Y = 120, Z = 22700;
  const EM = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]';
  const ems = async () => +((await run(`scoreboard players get ${EM} bm.ems`)).match(/has (-?\d+)/) || [0, -99])[1];
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`); await sleep(1500);
  await run(`${O}fill ${X - 22} ${Y} ${Z - 6} ${X + 22} ${Y} ${Z + 6} minecraft:stone`);
  await run(`${O}fill ${X - 22} ${Y + 1} ${Z - 6} ${X + 22} ${Y + 10} ${Z + 6} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..40]`); await run(`kill ${EM.replace(',limit=1', '')}`);
  const A = await bot('TestRat'); await sleep(800); await run(`${O}tp TestRat ${X - 14.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(1200); A.stand();
  const eidOf = async sel => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => ((+v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
    const e = Object.values(A.ents).find(e => e.objectUUID === u); return e ? e.entityId : null; };
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('effect give TestRat minecraft:speed 900 1 true'); await run('time set 6000');
  await run('scoreboard players reset TestRat bm.emcd'); await run('scoreboard players set TestRat bm.emws 0');
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await run('loot replace entity TestRat hotbar.1 loot bm:items/wraithfire_heart'); await sleep(400);
  A.slot(0); await sleep(250); A.use(); await sleep(400); A.release();
  ok('Emma called with her ribbon', await wait(5000, async () => /Found|count: 1|passed/i.test(await run(`${O}execute if entity ${EM}`)))); await sleep(3500);
  A.slot(1); await sleep(300); A.interact(await eidOf(EM)); await sleep(2500);
  ok('the heart given to her (right-clicked holding it): her Wraithfire Form', await wait(4000, async () => /Found|count: 1|passed/i.test(await run(`${O}execute if entity @e[type=minecraft:cat,tag=bm.emmapet,tag=bm.emwl]`))));
  A.slot(8); await sleep(3000);
  // her body part, followed through its move packets
  const BODY = '@e[type=minecraft:item_display,tag=bm.ep_body,sort=nearest,limit=1]';
  const bid = await wait(4000, async () => (await eidOf(`${BODY.replace('sort=nearest', `x=${X - 14},y=${Y + 1},z=${Z},sort=nearest`)}`)) != null) ? await eidOf(BODY.replace('sort=nearest', `x=${X - 14},y=${Y + 1},z=${Z},sort=nearest`)) : null;
  ok('her body part, as the client has it', bid != null);   // (one Emma on this floor: her body is the only ep_body here)
  // (her body's height, read as fast as rcon answers - about every 50 ms: the library doesn't decode this version's move packets)
  let by = NaN, live = true;
  const BSEL = `@e[type=minecraft:item_display,tag=bm.ep_body,tag=!bm.emfade,x=${X},y=${Y + 1},z=${Z},distance=..30,limit=1]`;
  (async () => { while (live) { const m = (await run(`${O}data get entity ${BSEL} Pos[1]`)).match(/data: (-?[\d.]+)d?/); if (m) by = +m[1]; await sleep(30); } })();
  const floor = Y + 1;
  ok('standing by you: she hovers (her body well above the floor)', await wait(4000, async () => by - floor > 1.2), `${(by - floor).toFixed(2)} above the floor`);
  // three set-offs: stand, then walk off at a sprint's pace (Speed II) - her body's lowest while she sets off
  const lows = [], states = new Set();
  for (let k = 0; k < 3; k++) {
    A.stand(); await sleep(4000);
    let low = by - floor; const tr = setInterval(() => { low = Math.min(low, by - floor); }, 10);
    const st = setInterval(async () => states.add(await ems()), 150);
    const tx = k % 2 ? X - 14.5 : X + 14.5; await A.walkTo(tx, Z + 0.5, 0.42);
    await sleep(1500); clearInterval(tr); clearInterval(st); lows.push(low);
  }
  ok('three times, standing then walking off: she never touches down on the way (her body stays over 1.2 above the floor: 1.58 hovering, 0.58 walking)',
     lows.every(l => l > 1.2), `lowest each time: ${lows.map(l => l.toFixed(2)).join(', ')}; states seen ${[...states].join(',')}`);
  // walking slowly beside you: after a while she touches down and walks (state 1) - the ground walk kept
  A.stand(); await sleep(3000);
  let walked = false; const seen = new Set();
  const slow = (async () => { for (let i = 0; i < 2; i++) await A.walkTo(i % 2 ? X - 14.5 : X + 14.5, Z + 0.5, 0.06); })();
  const t0 = Date.now(); while (Date.now() - t0 < 30000 && !walked) { const s = await ems(); seen.add(s); if (s === 1) walked = true; await sleep(100); }
  await slow.catch(() => {});
  ok('walking slowly a good while: she touches down and walks (state 1) - not only a glide', walked, `states seen ${[...seen].join(',')}`);
  live = false; await sleep(100);
  await run(`kill ${EM.replace(',limit=1', '')}`); await run('effect clear TestRat'); await run('clear TestRat');
  await run(`${O}forceload remove ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`);
  console.log(`${res.filter(x => x).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})();
