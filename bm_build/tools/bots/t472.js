// 3.5w: HeistSize - in the vault every size toggle is held at companion size; your own choices are back when you leave. (BM_PORT=25566 BM_RCON=25576)
const { bot, rcon, sleep } = require('./lib_resp');
(async () => { const R = await rcon(); const run = c => R.run(c); let bad = 0;
  const ok = (n, p, d = '') => { if (!p) bad++; console.log((p ? 'PASS ' : 'FAIL ') + n + '  -- ' + d); };
  const O = ['bm.apcs', 'bm.omcs', 'bm.xbsz', 'bm.rqcs'];                       // (Apophiss big, Omega small already, Vexis big, Rex big)
  const get = async () => { const v = []; for (const o of O) v.push((await run(`scoreboard players get TestRat ${o}`)).match(/has (-?\d+)/)?.[1] ?? '-'); return v.join(','); };
  const A = await bot('TestRat'); await sleep(1500);
  await run('gamemode creative TestRat'); for (const [o, v] of [[O[0], 0], [O[1], 1], [O[2], 1], [O[3], 1]]) await run(`scoreboard players set TestRat ${o} ${v}`);
  await run('tag TestRat add bm.gvwait'); await run('execute in bm:gutter run tp TestRat 0 200 0'); await run('tag TestRat add bm.gvp'); await sleep(1300); console.log(await run('data get entity TestRat Dimension')); ok('in the vault: all companion size', await get() === '1,1,0,0', await get());
  await run('scoreboard players set TestRat bm.apcs 0'); await sleep(1600); ok('toggled in there: put back', await get() === '1,1,0,0', await get());
  await run('execute in minecraft:overworld run tp TestRat 0 200 0'); await sleep(2500); ok('out: your own choices', await get() === '0,1,1,1', await get());
  await run('tag TestRat remove bm.gvp'); await run('tag TestRat remove bm.gvwait'); console.log(bad ? 'FAILED' : 'ALL PASS'); process.exit(bad); })();
