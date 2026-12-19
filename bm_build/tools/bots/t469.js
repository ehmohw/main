// t469 (3.4s): THE FOLLOWERS' PER-TICK FUNCTIONS, run by the Companion (modtick.py / body/Ticks) - as a regular (non-op) player.
// KillerWatt called with his spark (the item used as an item); rcon only sets the stage (a floor, the debug switches, KillerWatt
// moved) and reads scores, positions and the pack's files:
//   tables    ticks.json loaded (hosts, programs); the pack's tick no longer runs any of those functions itself
//   runs      KillerWatt out: his frame count (bm.kxf, added to each tick by his tick function) climbs about 20 a second
//   places    KillerWatt moved 5 blocks: his body (placed from his tick) is back on him within a second
//   off       #noticks 1 (the debug switch): his count stops - nothing else runs his tick; back to 0, it climbs again
//   A/B       #tickpack 1 (debug: the pack's own function run as each host instead of the compiled program): it still climbs
// The modded server only. Run: BM_PORT=25566 BM_RCON=25576 node t469.js
const fs = require('fs'), path = require('path');
const { bot, rcon, sleep, homeAll, cdObjectives } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const O = 'execute in minecraft:overworld run ';
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const DP = path.join(__dirname, '../../out_p2/BlackMarket_DP/data/bm');
  const T = JSON.parse(fs.readFileSync(path.join(DP, 'mod/ticks.json'), 'utf8'));
  const X = 26600, Y = 120, Z = 25600;
  const A = await bot('TestRat'); await sleep(2500); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  if (!/has 1\b/.test(await run('scoreboard players get #present bm.mod'))) { console.log('FAIL the Companion is required - run on the modded server: BM_PORT=25566 BM_RCON=25576'); process.exit(1); }
  ok(`the tables loaded: ${T.hosts.length} hosts, ${Object.keys(T.progs).length} programs`, T.hosts.length > 100 && T.hosts.every(h => T.progs[h.fn]));
  const tick = fs.readFileSync(path.join(DP, 'function/tick.mcfunction'), 'utf8');
  const left = T.hosts.filter(h => tick.includes(`run function ${h.fn}\n`) || tick.endsWith(`run function ${h.fn}`));
  ok('...and the pack\'s tick no longer runs them', left.length === 0, left.map(h => h.fn).join(' '));
  ok('KillerWatt\'s tick is one of them', T.hosts.some(h => h.fn === 'bm:p79/pet/tick' && h.tag === 'bm.kxpet'));

  const KW = '@e[type=minecraft:wolf,tag=bm.kxpet,limit=1]', BODY = '@e[type=minecraft:item_display,tag=bm.kxp_body,limit=1]';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const kxf = async () => { const m = (await run(`${O}scoreboard players get ${KW} bm.kxf`)).match(/has (-?\d+)/); return m ? +m[1] : null; };
  const climb = async () => { const a = await kxf(); await sleep(1000); const b = await kxf(); return [a, b]; };
  const set = (k, v) => run(`scoreboard players set ${k} bm.mod ${v}`);
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run(`${O}fill ${X - 8} ${Y - 1} ${Z - 8} ${X + 8} ${Y - 1} ${Z + 8} minecraft:stone`);
  await run(`${O}fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y + 4} ${Z + 8} minecraft:air`);
  await set('#noticks', 0); await set('#tickpack', 0);
  await homeAll(run); for (const o of cdObjectives()) await run(`scoreboard players set TestRat ${o} 0`);
  await run(`${O}tp TestRat ${X + 0.5} ${Y} ${Z + 0.5} 0 0`); await sleep(800); A.stand();
  await run('clear TestRat'); await run('loot replace entity TestRat hotbar.0 loot bm:items/kw_spark'); await sleep(400);
  A.slot(0); await sleep(250); A.use(); await sleep(300); A.release();
  ok('KillerWatt called with his spark', await wait(4000, async () => (await cnt(KW)) === 1 && (await cnt(BODY)) === 1));
  await sleep(2500);                                                   // (his walk-in over)

  let [a, b] = await climb();
  ok('runs: his frame count climbs (his tick runs each tick)', a !== null && b - a >= 12, `${a} -> ${b}`);

  await run(`${O}data merge entity ${KW} {Sitting:1b}`);               // (held where he's put: his tick still runs)
  await run(`${O}tp ${KW} ${X + 5.5} ${Y} ${Z + 0.5}`);
  const near = async () => /passed/i.test(await run(`${O}execute at ${KW} if entity @e[type=minecraft:item_display,tag=bm.kxp_body,distance=..2.5]`));
  ok('places: moved 5 blocks, his body is back on him', await wait(1500, near, 100));

  await set('#noticks', 1); await sleep(200);
  [a, b] = await climb();
  ok('off: #noticks 1 - his count stops (nothing else runs his tick)', a !== null && b === a, `${a} -> ${b}`);
  await set('#noticks', 0); await sleep(200);
  [a, b] = await climb();
  ok('...#noticks 0 - it climbs again', b - a >= 12, `${a} -> ${b}`);

  await set('#tickpack', 1); await sleep(200);
  [a, b] = await climb();
  ok('A/B: #tickpack 1 - the pack\'s own function runs instead, and it still climbs', b - a >= 12, `${a} -> ${b}`);
  await set('#tickpack', 0);

  await homeAll(run); await run('clear TestRat');
  await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
