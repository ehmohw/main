// t452 (3.4l): THE TIDE CONCH - Queen Ava's Honours anywhere (phase201). The owner: "Once Ava is recruited, and once she has
// been taken to the Underwater Kingdom once alongside Emma & Pearl... she will unlock the ability to access Ava's Honors anywhere
// in the world. She doesn't have to be out... upgrade *any* follower, whether active or not."
// A regular (non-op) player. rcon sets the stage only (the Kingdom on a sea floor, the player moved, items handed over, Cecil
// "met" - his gallery advancement - and the followers sent home between scenes).
//   BEFORE        a conch not given by Ava: "The conch is silent", no list
//   HOMECOMING    in the Kingdom's dome, Ava, Emma and Queen Pearl called with their own items: the conch, once (bm.hnany)
//   ANYWHERE      far from the Kingdom, nobody out: the conch opens "QUEEN AVA'S HONOURS · the Tide Conch"; met followers by
//                 name, the rest ???; a ??? pressed: "I have not met that one"; Cecil pressed: his page; Honour +1 with
//                 3 Royal Pearls and 16 lapis: his honours rise (bm.hn_cecil), the price taken; "« Her honours": the list again
//   LOST          the conch thrown away: the Font gives another when you next open it (not tested here - needs the Font)
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const NM = 'Conch' + (Date.now() % 100000);
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const score = async (o) => +(((await run(`scoreboard players get ${NM} ${o}`)).match(/has (-?\d+)/) || [])[1] ?? -1);
  const has = async (iid) => /count: [1-9]|Found [1-9]/i.test(await run(`clear ${NM} *[minecraft:custom_data~{bm:"${iid}"}] 0`));
  const at = async (x, y, z) => { await run(`${O}tp ${NM} ${x} ${y} ${z} 0 0`); await wait(2500, async () => A.pos && Math.abs(A.pos.x - x) < 0.1 && Math.abs(A.pos.z - z) < 0.1); await sleep(300); };
  const use = async (slot) => { A.slot(slot); await sleep(250); return A.useWait(2000); };
  const P = { ava: ['wolf', 'bm.avpet', 'av_locket', 'p189/home'], emma: ['cat', 'bm.emmapet', 'emma_ribbon', 'p98/home/emma'], pearlq: ['wolf', 'bm.pqpet', 'pq_pearls', 'p190/home'] };
  const mine = (k) => `@e[type=minecraft:${P[k][0]},tag=${P[k][1]}]`;
  const last = () => A.dialogs[A.dialogs.length - 1] || '';

  const A = await bot(NM); await sleep(1000); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`); await run(`effect give ${NM} minecraft:resistance 1200 4 true`);
  await run(`effect give ${NM} minecraft:water_breathing 1200 0 true`); await run('time set 6000');
  await run(`tag ${NM} remove bm.hnany`); await run(`advancement revoke ${NM} only bm:met/cecil`);
  for (const k in P) await run(`kill @e[tag=${P[k][1]}]`);

  // ---- BEFORE: a conch she never gave
  const X = 26200, Y = 120, Z = 25400;
  await at(X + 0.5, Y + 1, Z + 0.5);
  await run(`${O}fill ${X - 6} ${Y} ${Z - 6} ${X + 6} ${Y} ${Z + 6} minecraft:stone`);
  await at(X + 0.5, Y + 1, Z + 0.5);
  await run(`loot replace entity ${NM} hotbar.4 loot bm:items/tide_conch`);
  A.chats.length = 0; A.bars.length = 0; const n0 = A.dialogN.length;
  await use(4); await sleep(600);
  ok('BEFORE: a conch Ava never gave you is silent (no list)', A.dialogN.length === n0 && /conch is silent/i.test(A.bars.concat(A.chats).join(' ')), A.bars.slice(-2).join(' | '));
  await run(`clear ${NM}`);

  // ---- THE HOMECOMING: Ava, Emma and Queen Pearl, all at home with you
  const KX = 24000, KY = 31, KZ = 24000;
  const CORE = `@e[type=minecraft:marker,tag=bm.kingdom,x=${KX},y=${KY},z=${KZ},distance=..60,limit=1]`;
  await at(KX + 200, 120, KZ);
  await run(`${O}forceload add ${KX - 48} ${KZ - 48} ${KX + 48} ${KZ + 48}`); await sleep(2500);
  if ((await cnt(CORE)) === 0) {
    await run(`${O}kill @e[type=!minecraft:player,x=${KX},y=${KY},z=${KZ},distance=..90]`);
    for (let z = KZ - 46; z <= KZ + 46; z += 8) {
      await run(`${O}fill ${KX - 46} ${KY - 5} ${z} ${KX + 46} ${KY - 1} ${Math.min(z + 7, KZ + 46)} minecraft:sand`);
      await run(`${O}fill ${KX - 46} ${KY} ${z} ${KX + 46} ${KY + 31} ${Math.min(z + 7, KZ + 46)} minecraft:water`);
    }
    await run(`${O}execute positioned ${KX} ${KY} ${KZ} run function bm:admin/kingdom`); await sleep(4000);
  }
  ok('the Kingdom stands on the sea floor', (await cnt(CORE)) === 1);
  await at(KX + 0.5, KY + 4, KZ - 6.5);                     // (the courtyard, inside the dome)
  let slot = 1; A.chats.length = 0;
  for (const k of ['ava', 'emma', 'pearlq']) {
    await run(`loot replace entity ${NM} hotbar.${slot} loot bm:items/${P[k][2]}`); await sleep(300);
    A.slot(slot); await sleep(250); A.use(); await sleep(400); A.release();
    ok(`  ${k} called with ${P[k][2]}`, await wait(5000, async () => (await cnt(mine(k))) >= 1));
    if (k === 'ava') { const t0 = Date.now(); while (Date.now() - t0 < 1500) { await sleep(250); } ok('  (Ava alone: no conch yet)', !(await has('tide_conch'))); }
    slot++;
  }
  ok('HOMECOMING: all three at home with you - Ava gives you the Tide Conch', await wait(5000, async () => await has('tide_conch')), A.chats.slice(-3).join(' | '));
  ok('...in her words ("Home - all of us, together")', A.chats.some(c => /Home - all of us/.test(c)));
  ok('...once: the mark bm.hnany', /bm\.hnany/.test(await run(`tag ${NM} list`)));
  await sleep(2500);
  ok('...only once (still one conch after more seconds there)', /Found 1\b|count: 1\b/i.test(await run(`clear ${NM} *[minecraft:custom_data~{bm:"tide_conch"}] 0`)));
  await run(`execute as ${NM} run scoreboard players operation #me bm.pid = @s bm.pid`);
  for (const k in P) { await run(`execute as ${NM} at @s run function bm:${P[k][3]}`); }
  await sleep(1500); for (const k in P) await run(`kill @e[tag=${P[k][1]}]`);

  // ---- ANYWHERE: far from the Kingdom, nobody out
  await at(X + 0.5, Y + 1, Z + 0.5);
  await run(`clear ${NM}`); await run(`loot replace entity ${NM} hotbar.4 loot bm:items/tide_conch`);
  await run(`advancement grant ${NM} only bm:met/cecil`);
  ok('nobody out', (await cnt('@e[tag=bm.avpet]')) + (await cnt('@e[tag=bm.cecilpet]')) === 0);
  ok('ANYWHERE: the conch opens her Honours list', await use(4) && /QUEEN AVA'S HONOURS/.test(last()) && /Tide Conch/.test(last()), last().slice(0, 160));
  const labels = A.buttons().map(b => b.label);
  ok('...met followers by name (Queen Ava, Emma, Queen Pearl, Cecil)', ['Queen Ava', 'Emma', 'Queen Pearl', 'Cecil'].every(n => labels.includes(n)), labels.slice(0, 12).join(', '));
  ok('...the rest ???', labels.includes('???'));
  A.chats.length = 0; A.bars.length = 0;
  let b = await A.press(/^\?\?\?$/);
  ok('a ??? pressed: "I have not met that one" - and the list again', b && /not met that one/.test(A.bars.concat(A.chats).join(' ')) && /QUEEN AVA'S HONOURS/.test(last()), A.chats.slice(-2).join(' | '));
  b = await A.press(/^Cecil$/);
  ok('Cecil pressed: his page (away from you, not out)', b && b.next && /Cecil/.test(last()) && /Honour \+1/.test(last()), last().slice(0, 160));
  const before = await score('bm.hn_cecil');
  await run(`loot give ${NM} loot bm:items/royal_pearl`); await run(`loot give ${NM} loot bm:items/royal_pearl`); await run(`loot give ${NM} loot bm:items/royal_pearl`);
  await run(`give ${NM} minecraft:lapis_lazuli 16`); await sleep(300);
  b = await A.press(/Honour \+1/);
  const after = await score('bm.hn_cecil');
  ok('Honour +1 (3 Royal Pearls, 16 lapis): Cecil\'s honours rise though he isn\'t here', b && after > Math.max(before, 0), `${before} -> ${after}`);
  ok('...the price taken', !(await has('royal_pearl')) && !/Found [1-9]/.test(await run(`clear ${NM} minecraft:lapis_lazuli 0`)));
  b = await A.press(/Her honours/);
  ok('"« Her honours": back to the conch\'s list', b && /Tide Conch/.test(last()));
  await run(`advancement revoke ${NM} only bm:met/cecil`); await run(`tag ${NM} remove bm.hnany`); await run(`scoreboard players reset ${NM} bm.hn_cecil`);
  await run(`clear ${NM}`); await run(`${O}forceload remove ${KX - 48} ${KZ - 48} ${KX + 48} ${KZ + 48}`);
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`);
  await sleep(500); process.exit(f ? 1 : 0);
})().catch(e => { console.error(e); process.exit(2); });
