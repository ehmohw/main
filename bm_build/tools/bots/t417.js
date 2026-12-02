// t417 (3.2h): A FULL HOUSE - as a regular (non-op) player; rcon sets the stage only (three followers out through their own calls,
// cooldowns cleared, the summon items handed over).
//   The owner: "if 3 followers are active and the player tries to summon a 4th (excluding the Keeper of Bonds), provide a little pop up
//   that lets the player send an active follower home to summon the new one. ensure, once closed, that the player is returned to the
//   follower menu to continue working."
//   Three out (Kettle, Mr. Capshun, Bender); the Gem of Creativity's item used: the card - A FULL HOUSE - with a "Send <them> home" for
//   each of the three (no more). Pressed: that one goes home, the Gem comes, and the Gem's own menu opens (out now: "Send it home").
//   Then Kettle's item used with the three out again: "Never mind" - nobody goes, Kettle doesn't come, and Kettle's own menu opens.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, f) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await f()) return true; await sleep(200); } return await f(); };
  const A = await bot('TestRat'); await sleep(2500);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  const cnt = async s => +(((await run(`execute if entity ${s}`)).match(/Test passed, count: (\d+)/) || [])[1] || 0);
  const mine = tag => `@e[type=minecraft:wolf,tag=${tag},scores={bm.pid=${PID}}]`;
  await run('execute as TestRat unless score @s bm.pid matches 1.. run function bm:p21/pid');
  const PID = +(((await run('scoreboard players get TestRat bm.pid')).match(/has (\d+)/) || [])[1]);
  const F = { kettle: ['p227', 'kt', 'bm.ktpet', 'kettle_plane'], capshun: ['p198', 'mz', 'bm.mzpet', 'capshun_pencil'], bender: ['p195', 'bv', 'bm.bvpet', 'bv_ball'],
              gem: ['p231', 'cg', 'bm.cgpet', 'creativity_gem'] };
  // ---- the stage: everyone home, cooldowns off, three out through their own calls
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('time set 6000');
  for (const w in F) { await run(`execute as TestRat at @s run function bm:${F[w][0]}/home`); await run(`scoreboard players set TestRat bm.${F[w][1]}cd 0`); }
  await sleep(800);
  await run('execute as TestRat run function bm:p58/count');
  for (const w of ['kettle', 'capshun', 'bender']) { await run(`execute as TestRat at @s run function bm:${F[w][0]}/try_summon`); await sleep(600); }
  await sleep(1500);
  const out = async () => { const o = {}; for (const w in F) o[w] = await cnt(mine(F[w][2])); return o; };
  let o = await out();
  ok('the stage: Kettle, Mr. Capshun and Bender out (three)', o.kettle === 1 && o.capshun === 1 && o.bender === 1 && o.gem === 0, JSON.stringify(o));
  await run('loot replace entity TestRat hotbar.0 loot bm:items/creativity_gem'); await run('loot replace entity TestRat hotbar.1 loot bm:items/kettle_plane');
  const use = async (slot) => { A.slot(slot); await sleep(250); const n0 = A.dialogN.length; A.use(); await sleep(400); A.release(); await wait(3000, async () => A.dialogN.length > n0); };
  const title = () => JSON.stringify((A.dialogN[A.dialogN.length - 1] || {}).title || '');
  const labels = () => A.buttons().map(b => b.label);

  // ---- a fourth called: the card
  const n0 = A.dialogN.length; await use(0);
  ok('the Gem of Creativity\'s item used, three out: a card opens - A FULL HOUSE', A.dialogN.length > n0 && /FULL HOUSE/.test(title()), title());
  const sends = labels().filter(l => /^Send .* home$/.test(l));
  ok('...a "Send <them> home" for each of the three out - and only them', sends.length === 3 && ['Kettle', 'Mr. Capshun', 'Bender'].every(n => sends.some(l => l.includes(n))), sends.join(' | '));
  ok('...it names who you called', /Gem of Creativity/.test(JSON.stringify(A.dialogN[A.dialogN.length - 1].body || '')));
  ok('...and a "Never mind"', labels().some(l => /Never mind/.test(l)), labels().join(' | '));
  o = await out();
  ok('...nobody has moved yet (the Gem not out, the three still here)', o.gem === 0 && o.kettle === 1 && o.capshun === 1 && o.bender === 1, JSON.stringify(o));
  let b = await A.press(/^Send Kettle home$/); await sleep(1500);
  o = await out();
  ok('"Send Kettle home" pressed: Kettle goes home, and the Gem comes', o.kettle === 0 && o.gem === 1 && o.capshun === 1 && o.bender === 1, JSON.stringify(o));
  ok('...and you\'re back on the Gem\'s own menu - out now ("Send it home")', !!b && b.next && labels().some(l => /Send it home/.test(l)) && labels().some(l => /Wardrobe/.test(l)), labels().join(' | '));

  // ---- never mind
  await run(`scoreboard players set TestRat bm.ktcd 0`); await sleep(300);
  const n1 = A.dialogN.length; await use(1);
  ok('Kettle\'s item used with three out again: the card', A.dialogN.length > n1 && /FULL HOUSE/.test(title()) && labels().filter(l => /^Send .* home$/.test(l)).length === 3, labels().join(' | '));
  b = await A.press(/Never mind/); await sleep(1200);
  o = await out();
  ok('"Never mind": nobody goes home, Kettle doesn\'t come', o.kettle === 0 && o.gem === 1 && o.capshun === 1 && o.bender === 1, JSON.stringify(o));
  ok('...and you\'re back on Kettle\'s own menu (not out: "Call Kettle")', !!b && b.next && labels().some(l => /Call Kettle/.test(l)), labels().join(' | '));

  // ---- (clean up)
  for (const w in F) await run(`execute as TestRat at @s run function bm:${F[w][0]}/home`);
  await run('clear TestRat');
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
