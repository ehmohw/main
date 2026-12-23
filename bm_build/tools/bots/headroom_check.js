// a follower as tall as a player doesn't go where only a cat would fit (mod life/Headroom); and told to sit, Emma's on the ground, skirt and all (Seat). The modded server only. node headroom_check.js
const { bot, rcon, sleep } = require('./lib_resp');
(async () => { const R = await rcon(), run = c => R.run(c); let bad = 0; const ok = (n, p, d = '') => { if (!p) bad++; console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); };
  const N = process.env.BM_BOT || 'TestRat', X = 13000, Y = -60, Z = 3000, near = `execute positioned ${X} ${Y} ${Z} `, H = '@e[tag=bm.emmapet,limit=1,sort=nearest,distance=..40]';
  const wait = async (ms, fn, step = 150) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { const v = await fn(); if (v) return v; await sleep(step); } return false; };
  const num = s => { const m = s.match(/\[([^\]]*)\]/); return m ? m[1].split(',').map(parseFloat) : [NaN, NaN, NaN]; }, pos = async (s = H) => num(await run(`${near}run data get entity ${s} Pos`));
  const part = p => `@e[type=item_display,tag=bm.ep_${p},limit=1,sort=nearest,distance=..40]`;
  await run('whitelist off'); const A = await bot(N); await sleep(1000); A.stand(); await run(`gamemode survival ${N}`); await run(`effect give ${N} minecraft:resistance 9999 4 true`); await run(`tp ${N} ${X} ${Y} ${Z} 0 0`); await run(`clear ${N}`); await sleep(1500);
  // a wall with one gap in it, a block high under a trapdoor
  await run(`fill ${X - 9} ${Y} ${Z - 9} ${X + 9} ${Y + 5} ${Z + 26} air`); await run(`fill ${X - 9} ${Y - 1} ${Z - 9} ${X + 9} ${Y - 1} ${Z + 26} stone`); await run(`fill ${X - 9} ${Y - 1} ${Z - 9} ${X + 9} ${Y + 3} ${Z + 26} glass hollow`); await run(`fill ${X - 9} ${Y} ${Z + 6} ${X + 9} ${Y + 3} ${Z + 6} glass`);
  await run(`loot replace entity ${N} hotbar.3 loot bm:items/emma_ribbon`); await sleep(300); A.slot(3); await sleep(200); A.use(); await sleep(300); A.release();
  ok('called', await wait(9000, async () => /count|passed/i.test(await run(`${near}if entity ${H}`)))); await sleep(5000);
  // told to sit: by the pack's own way (its owner's click), seen as it would be
  await run(`${near}run data merge entity ${H} {Sitting:1b}`); await sleep(2200); let h = await pos(), b = await pos(part('body')), t = num((await run(`${near}run data get entity ${part('body')} transformation.translation`)));
  const model = async p => ((await run(`${near}run data get entity ${part(p)} item.components."minecraft:item_model"`)).match(/"bm:([^"]+)"/) || [])[1];
  ok('told to sit: her waist is 0.08 off the ground, not 0.32', Math.abs(b[1] + t[1] - h[1] - 0.08) < 0.05, (b[1] + t[1] - h[1]).toFixed(3)); ok('and her skirt is on it', /^waist_/.test(await model('body')), await model('body'));
  const pool = await pos(`@e[type=item_display,tag=bm.lifeprop,limit=1,sort=nearest,distance=..40]`); ok('pool on the ground', Math.abs(pool[1] - h[1]) < 0.35, (pool[1] - h[1]).toFixed(3));
  await run(`${near}run data merge entity ${H} {Sitting:0b}`); await sleep(1800); h = await pos(); b = await pos(part('body')); ok('up again: all of her where she was', Math.abs(b[1] - h[1] - 0.584) < 0.04 && !/^waist_/.test(await model('body')), (b[1] - h[1]).toFixed(3));
  // the gap: closed under a trapdoor, then opened
  await run(`setblock ${X} ${Y} ${Z + 6} air`); await run(`setblock ${X} ${Y + 1} ${Z + 6} dark_oak_trapdoor[half=bottom]`); await run(`tp ${N} ${X} ${Y} ${Z + 22} 180 0`);
  let thru = false; for (let i = 0; i < 40; i++) { const p = await pos(); if (Math.abs(p[2] - (Z + 6.5)) < 0.7) thru = true; await sleep(200); } ok('not through the gap under a trapdoor', !thru, 'z ' + ((await pos())[2] - Z).toFixed(1));
  await run(`setblock ${X} ${Y + 1} ${Z + 6} air`); await run(`setblock ${X} ${Y + 1} ${Z + 6} dark_oak_trapdoor[half=top,open=true,facing=east]`); await run(`tp ${N} ${X} ${Y} ${Z - 2} 0 0`); await run(`${near}run tp ${H} ${X} ${Y} ${Z + 1}`); await sleep(1500); await run(`tp ${N} ${X} ${Y} ${Z + 12} 180 0`); let in2 = false;
  ok('through a doorway of two, past an open one', await wait(15000, async () => { const p = await pos(); in2 = in2 || Math.abs(p[2] - Z - 6.5) < 0.8; return in2 && p[2] > Z + 7; }, 60), 'z ' + ((await pos())[2] - Z).toFixed(1));
  // put in a hole: out of it
  await run(`fill ${X + 3} ${Y + 1} ${Z + 9} ${X + 5} ${Y + 1} ${Z + 11} glass`); await run(`${near}run tp ${H} ${X + 4.5} ${Y} ${Z + 10.5}`); ok('left somewhere too low: put out of it', await wait(9000, async () => { const p = await pos(); return !(p[0] > X + 2.9 && p[0] < X + 6.1 && p[2] > Z + 8.9 && p[2] < Z + 12.1); }));
  await run(`clear ${N}`); console.log(bad ? bad + ' FAILED' : 'ALL PASS'); process.exit(0); })().catch(e => { console.log('Error', e); process.exit(1); });
