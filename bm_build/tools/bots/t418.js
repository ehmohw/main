// t418 (3.2h): THE MOD TAKES OVER, THE DATAPACK FALLS BACK - a follower catching up. Runs on either server:
//   plain (the datapack alone):        BM_MOD unset - a follower left 18 blocks behind SNAPS to you (vanilla's teleport at 12);
//                                      the flag #present bm.mod is 0.
//   Fabric with the companion mod:     BM_MOD=1 BM_PORT=25566 BM_RCON=25576 - it RUNS to you: no jump bigger than a stride, there in
//                                      a few seconds; the flag is 1.
// As a regular (non-op) player; rcon sets the stage only (a platform, Kettle called through his own call, the player put 18 blocks away -
// standing in for a quick dash).
const { bot, rcon, sleep } = require('./lib_resp');
const MOD = process.env.BM_MOD === '1';
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, f) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await f()) return true; await sleep(200); } return await f(); };
  const A = await bot('TestRat'); await sleep(2500);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  const O = 'execute in minecraft:overworld run ';
  const X = 17900, Y = 100, Z = 17900;
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('time set 6000'); await run('weather clear');
  await run('tag TestRat remove bm.pwkeep');                           // (Keep up: the datapack's own catch-up rule - off, so only the walk is tested)
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 48} ${Z + 16}`); await sleep(1500);
  await run(`${O}fill ${X - 8} ${Y} ${Z - 4} ${X + 40} ${Y} ${Z + 4} minecraft:sandstone`);
  await run(`${O}fill ${X - 8} ${Y + 1} ${Z - 4} ${X + 40} ${Y + 6} ${Z + 4} minecraft:air`);
  await run(`${O}tp TestRat ${X} ${Y + 1} ${Z} -90 0`); await sleep(1500);
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok(`the flag: #present bm.mod is ${MOD ? 1 : 0} (${MOD ? 'the mod is here' : 'the datapack alone'})`, flag === (MOD ? 1 : 0), `#present ${flag}`);
  // ---- Kettle, out with you (his item in your pocket, called through his own call)
  await run('execute as TestRat at @s run function bm:p227/home'); await run('scoreboard players set TestRat bm.ktcd 0'); await sleep(500);
  await run('loot replace entity TestRat hotbar.0 loot bm:items/kettle_plane');
  await run('execute as TestRat at @s run function bm:p227/try_summon'); await sleep(2500);
  const P = '@e[type=minecraft:wolf,tag=bm.ktpet,limit=1]';
  const pos = async () => { const r = await run(`data get entity ${P} Pos`); const m = r.match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m ? [+m[1], +m[2], +m[3]] : null; };
  let p0 = await pos();
  ok('Kettle is out, beside you', !!p0 && Math.hypot(p0[0] - X, p0[2] - Z) < 6, JSON.stringify(p0));
  await run(`data merge entity ${P} {Sitting:0b}`);
  // ---- you're 18 blocks off now: watch him come
  await run(`${O}tp TestRat ${X + 18} ${Y + 1} ${Z} -90 0`);
  const samples = []; const t0 = Date.now();
  while (Date.now() - t0 < 7000) { const p = await pos(); if (p) samples.push([Date.now() - t0, p]); await sleep(100); }
  let maxJump = 0, arrived = null;
  for (let i = 1; i < samples.length; i++) {
    const [ta, a] = samples[i - 1], [tb, b] = samples[i];
    maxJump = Math.max(maxJump, Math.hypot(b[0] - a[0], b[2] - a[2]));
    if (arrived === null && Math.hypot(b[0] - (X + 18), b[2] - Z) < 4) arrived = tb;
  }
  const d = samples.length ? samples[samples.length - 1][1] : null;
  if (MOD) {
    ok('with the mod: he RUNS to you - no jump bigger than a stride (no teleport)', maxJump < 3, `biggest step ${maxJump.toFixed(2)} blocks in 0.1 s`);
    ok('...and he\'s there in a few seconds', arrived !== null && arrived < 6000, `arrived ${arrived} ms`);
  } else {
    ok('without the mod (the datapack alone, vanilla\'s wolf): he SNAPS to you - a teleport', maxJump >= 8, `biggest step ${maxJump.toFixed(2)} blocks in 0.1 s`);
    ok('...and he\'s beside you', arrived !== null, `arrived ${arrived} ms`);
  }
  await run('execute as TestRat at @s run function bm:p227/home'); await run('clear TestRat');
  await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 48} ${Z + 16}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
