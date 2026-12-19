// t468 (3.4r): FOLLOWER BOOKKEEPING, kept by the Companion (modkeep.py / body/Keep) - as a regular (non-op) player. Emma called
// with her ribbon (the item used as an item); rcon only sets the stage (a floor, tags and scores on the player, a stray hitbox, a
// blood pool, Emma moved) and reads tags, scores, effects and chat:
//   salve     you wear the Gutter's fire salve (bm.gvfire): Emma gets Fire Resistance within a couple of seconds
//   keep      the Partner Wheel's keep on (bm.pwkeep): with Emma out your bm.pwo<i> holds at 4-5; with her not out and the count
//             set running (3, as when a follower vanishes): it counts down and "Emma got lost" comes, bm.pwk_emma on you
//   come-back her rest over (bm.arw<i> on you, her cooldown 0): she comes back on her own, at your side
//   mark      her cooldown high again: you're marked bm.arw<i> (waiting for her rest), outside the Gutter
//   unridden  a stray hitbox (an interaction with a follower's hitbox tag, riding nothing): gone within a couple of seconds
//   unlit     a model part not yet lit (no bm.rplit) with a fixed brightness: the brightness cleared, tagged bm.rplit
//   blood     a stand-in follower host in the Gutter (a cat with Emma's host tag and bm.ffpet, held still): nothing; a blood pool (bm.blood)
//             set down beside it: Regeneration and Resistance
// The modded server only. Run: BM_PORT=25566 BM_RCON=25576 node t468.js
const fs = require('fs'), path = require('path');
const { bot, rcon, sleep, homeAll, cdObjectives } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const O = 'execute in minecraft:overworld run ', GU = 'execute in bm:gutter run ';
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const K = JSON.parse(fs.readFileSync(path.join(__dirname, '../../out_p2/BlackMarket_DP/data/bm/mod/keep.json'), 'utf8'));
  const X = 26200, Y = 120, Z = 25800;
  const A = await bot('TestRat'); await sleep(2500); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  if (!/has 1\b/.test(await run('scoreboard players get #present bm.mod'))) { console.log('FAIL the Companion is required - run on the modded server: BM_PORT=25566 BM_RCON=25576'); process.exit(1); }
  ok(`the tables loaded: ${K.unridden.length} unridden, ${K.salve.length} salve, ${K.blood.length} blood, ${K.wheel.length} wheel, ${K.back.length} come-backs`,
     K.unridden.length > 50 && K.salve.length > 50 && K.blood.length > 50 && K.wheel.length > 50 && K.back.length > 50 && K.unlit.length > 40);
  const loop = (JSON.parse(fs.readFileSync(path.join(__dirname, '../../out_p2/BlackMarket_DP/data/bm/mod/ticks.json'), 'utf8')).groups.find(g => g.n === 'loop/second') || { src: [] }).src.join('\n');   // (3.4s: the clock is the Companion's)
  ok('...and the pack\'s loop no longer runs them', !/(frog|p41)\/has_vehicle|salve_owner|blood_pet|p179\/k\/(seen|lost)|ar\/back_|\/unlit$/m.test(loop));
  const W = K.wheel.find(w => w.tag === 'bm.emmapet'), B = K.back.find(b => b.cd === 'bm.emcd');
  ok('Emma has a wheel slot and a come-back', !!W && !!B, `${W && W.obj} ${B && B.tag}`);
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run(`${O}fill ${X - 10} ${Y - 1} ${Z - 10} ${X + 10} ${Y - 1} ${Z + 10} minecraft:stone`);
  await run(`${O}fill ${X - 10} ${Y} ${Z - 10} ${X + 10} ${Y + 5} ${Z + 10} minecraft:air`);
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance infinite 4 true');
  for (const t of ['bm.gvfire', 'bm.pwkeep', 'bm.pwk_emma', B.tag]) await run(`tag TestRat remove ${t}`);
  await run(`scoreboard players reset TestRat ${W.obj}`); await run('scoreboard players set TestRat bm.arwt 0');
  const pid = (await run('scoreboard players get TestRat bm.pid')).match(/has (-?\d+)/)?.[1];
  const EM = `@e[type=minecraft:cat,tag=bm.emmapet,scores={bm.pid=${pid}},limit=1]`;
  const cnt = async (sel, pre = O) => { const m = (await run(`${pre}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const sc = async (who, o) => +((await run(`scoreboard players get ${who} ${o}`)).match(/has (-?\d+)/) || [0, -99])[1];
  const has = async (sel, eff, pre = O) => /passed/i.test(await run(`${pre}execute if entity ${sel.replace(/\]$/, `,nbt={active_effects:[{id:"minecraft:${eff}"}]}]`)}`));
  const home = async () => { await run(`${O}tp TestRat ${X + 0.5} ${Y} ${Z + 0.5} 0 0`); await sleep(800); A.stand(); };
  const call = async () => {
    await homeAll(run); for (const o of cdObjectives()) await run(`scoreboard players set TestRat ${o} 0`);
    await home(); await run('clear TestRat');
    await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await sleep(400);
    A.slot(0); await sleep(250); A.use(); await sleep(300); A.release();
    return wait(8000, async () => (await cnt(EM)) === 1);
  };
  ok('Emma called with her ribbon', await call(), `emma ${await cnt(EM)}`);
  await sleep(1500);

  // salve
  await run(`effect clear ${EM.replace('limit=1', 'limit=1')} minecraft:fire_resistance`);
  ok('no salve: Emma has no Fire Resistance', !(await has(EM, 'fire_resistance')));
  await run('tag TestRat add bm.gvfire');
  ok('salve: you wear the fire salve - Emma gets Fire Resistance', await wait(3000, () => has(EM, 'fire_resistance')));
  await run('tag TestRat remove bm.gvfire');

  // keep
  await run('tag TestRat add bm.pwkeep');
  ok(`keep: Emma out - your ${W.obj} holds at 4-5`, await wait(3000, async () => (await sc('TestRat', W.obj)) >= 4) && (await sleep(2500), (await sc('TestRat', W.obj)) >= 4), `${await sc('TestRat', W.obj)}`);
  await run('tag TestRat remove bm.pwkeep'); await run(`scoreboard players reset TestRat ${W.obj}`);
  await homeAll(run);
  ok('Emma sent home (none out)', await wait(4000, async () => (await cnt(EM)) === 0), `${await cnt(EM)}`);
  A.chats.length = 0; await run('tag TestRat add bm.pwkeep'); await run(`scoreboard players set TestRat ${W.obj} 3`);
  ok('...no Emma out and the keep running down (3): "Emma got lost" (as if she\'d vanished)', await wait(6000, async () => /Emma got lost/.test(A.chats.join(' '))), A.chats.slice(-2).join(' | '));
  ok('...the count reset, and Emma back at your side (you\'re on solid ground)', (await sc('TestRat', W.obj)) === -99 && await wait(4000, async () => (await cnt(EM)) === 1));
  await run('tag TestRat remove bm.pwkeep'); await run('tag TestRat remove bm.pwk_emma'); await run(`scoreboard players reset TestRat ${W.obj}`);
  await homeAll(run); await sleep(1000);

  // come-back
  ok('Emma is home (none out)', await wait(4000, async () => (await cnt(EM)) === 0), `${await cnt(EM)}`);
  await run('scoreboard players set TestRat bm.emcd 0'); await run('scoreboard players set TestRat bm.arwt 0'); await run(`tag TestRat add ${B.tag}`);
  ok('come-back: her rest over - Emma comes back on her own', await wait(4000, async () => (await cnt(EM)) === 1));
  ok('...at your side', /passed/i.test(await run(`${O}execute at TestRat if entity ${EM.replace(']', ',distance=..8]')}`)));
  ok(`...and ${B.tag} is off you`, !/passed/i.test(await run(`execute if entity @a[name=TestRat,tag=${B.tag}]`)));
  await run(`scoreboard players set TestRat bm.emcd ${B.min + 5}`);
  ok(`mark: her cooldown high (${B.min + 5}) - you're marked ${B.tag}`, await wait(3000, async () => /passed/i.test(await run(`execute if entity @a[name=TestRat,tag=${B.tag}]`))));
  await run(`tag TestRat remove ${B.tag}`); await run('scoreboard players set TestRat bm.emcd 0');

  // unridden
  const U = K.unridden.find(u => u.type === 'minecraft:interaction' && !u.fn && !u.nots.length);
  await run(`${O}summon minecraft:interaction ${X + 4} ${Y} ${Z + 4} {Tags:["t468u",${U.tags.map(t => `"${t}"`).join(',')}]}`);
  ok(`unridden: a stray ${U.tags[0]} hitbox riding nothing is gone`, await wait(3000, async () => (await cnt('@e[tag=t468u]')) === 0));

  // unlit: a model part not yet lit, with a fixed brightness
  const UL = K.unlit[0];
  await run(`${O}summon minecraft:item_display ${X + 3} ${Y + 1} ${Z + 3} {Tags:["t468l",${UL.tags.map(t => `"${t}"`).join(',')}],brightness:{sky:15,block:15}}`);
  ok(`unlit: a ${UL.tags[0]} part not yet lit loses its fixed brightness and is tagged bm.rplit`,
     await wait(3000, async () => /passed/i.test(await run(`${O}execute if entity @e[tag=t468l,tag=bm.rplit]`)) && !/sky/.test(await run(`${O}data get entity @e[tag=t468l,limit=1] brightness`))));
  await run(`${O}kill @e[tag=t468l]`);

  // blood: a stand-in for a follower in the Gutter (a cat with Emma's host tag and bm.ffpet, held still), a blood pool set down beside it
  const SI = '@e[type=minecraft:cat,tag=t468s,limit=1]';
  await run(`${GU}forceload add -186 -186 -154 -154`); await sleep(1500);
  await run(`${GU}fill -176 80 -176 -164 80 -164 minecraft:stone`); await run(`${GU}fill -176 81 -176 -164 85 -164 minecraft:air`);
  await run(`${GU}summon minecraft:cat -169.5 81 -170.5 {Tags:["t468s","bm.emmapet","bm.ffpet"],NoAI:1b,Silent:1b,Invulnerable:1b}`); await sleep(1200);
  const near = await cnt('@e[tag=bm.blood,x=-169.5,y=81,z=-170.5,distance=..30]', GU);
  ok('blood: the stand-in is in the Gutter', (await cnt(SI, GU)) === 1);
  if (!near) ok('...no pool near - no Regeneration', (await sleep(1500), !(await has(SI, 'regeneration', GU))));
  else console.log(`(${near} blood pools already near - the "none" step skipped)`);
  await run(`${GU}summon minecraft:marker -167.5 81 -170.5 {Tags:["bm.blood","t468b"]}`);
  ok('...a blood pool beside it - Regeneration (and Resistance)', await wait(3000, async () => (await has(SI, 'regeneration', GU)) && (await has(SI, 'resistance', GU))),
     `stand-in ${await cnt(SI, GU)}`);
  await run(`${GU}kill @e[tag=t468b]`); await run(`${GU}kill ${SI}`);
  await run(`${GU}forceload remove -186 -186 -154 -154`);
  await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run('effect clear TestRat');
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
