// t469 (3.4s): THE PACK'S CLOCK, run by the Companion (modtick.py / body/Ticks) - as a regular (non-op) player. KillerWatt called
// with his spark (the item used as an item); rcon only sets the stage (a floor, the debug switches, KillerWatt moved, falling
// blocks) and reads scores, positions and the pack's files:
//   tables    ticks.json loaded: the tick, zone tick and the three loops; the tick tag empty, no loop function left in the pack
//   runs      KillerWatt out: his frame count (bm.kxf, added to each tick by his tick function, run in Java) climbs ~20 a second
//   places    KillerWatt moved 5 blocks: his body (placed from his tick) is back on him within a second
//   second    the once-a-second loop runs: its count of falling blocks (#fbn bm.rng) sees three set down
//   off       #noticks 1 (the debug switch): his count stops - nothing else runs the clock; back to 0, it climbs again
//   A/B       #tickpack 1 (debug: the pack's own function run as each one instead of its program): it still climbs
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
  const G = Object.fromEntries(T.groups.map(g => [g.n, g]));
  ok(`the tables loaded: ${T.groups.map(g => g.n).join(', ')}; ${Object.keys(T.progs).length} programs`,
     ['tick', 'loop/fast', 'loop/second', 'loop/second_b'].every(n => G[n]) && G['loop/second'].every === 20 && G['loop/second_b'].phase === 10);
  const tag = JSON.parse(fs.readFileSync(path.join(DP, '../minecraft/tags/function/tick.json'), 'utf8'));
  ok('...the tick tag is empty, and the pack has no tick or loop function of its own', tag.values.length === 0 &&
     ['tick', 'loop/fast', 'loop/second', 'loop/second_b'].every(n => !fs.existsSync(path.join(DP, `function/${n}.mcfunction`))));
  const kwl = G.tick.prog.find(([c, a]) => a[0] === 'each' && a[1].tag === 'bm.kxpet');
  ok('KillerWatt\'s tick is a loop of the clock, running his compiled program', !!kwl && kwl[1][1].body[0][1][0] === 'prog' && kwl[1][1].body[0][1][1] === 'bm:p79/pet/tick');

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

  for (let i = 0; i < 3; i++) await run(`${O}summon minecraft:falling_block ${X - 6 + i} ${Y + 2} ${Z - 6} {NoGravity:1b,BlockState:{Name:"minecraft:sand"},Time:-2000,Tags:["t469fb"]}`);
  const fbn = async () => +(((await run('scoreboard players get #fbn bm.rng')).match(/has (-?\d+)/) || [0, -1])[1]);
  ok('second: the once-a-second loop counts the falling blocks (#fbn bm.rng)', await wait(2500, async () => (await fbn()) >= 3), `${await fbn()}`);
  await run(`${O}kill @e[type=minecraft:falling_block,tag=t469fb]`);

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
