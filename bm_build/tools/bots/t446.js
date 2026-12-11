// 3.4i: Emma's slim outfits - a regular player (a fresh one: no saved Emma form) calls Emma and puts her in the Flower Top, then the Cozy Sweater, then back in her
// dress (sneak + use), each time with the item as a real item: in either outfit both her arm parts carry bm.epslim (their own pose
// lines, phase57_art.slim_xf: shoulders out, the folded hands opened a little - no arms sunk in her chest), and her idle pose shows it
// (an arm's translation 1 design pixel further out than the dress's); back in the dress, the tag's gone and the dress's pose is back.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const X = 24700, Y = 120, Z = 24700;
  const A = await bot('SlimRat'); await sleep(2500); A.stand(); await sleep(300);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('SlimRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival SlimRat'); await run('effect give SlimRat minecraft:resistance 300 4 true'); await run('clear SlimRat'); await run('time set noon');
  await run(`${O}forceload add ${X - 8} ${Z - 8} ${X + 8} ${Z + 8}`);
  await run(`${O}fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y} ${Z + 8} minecraft:stone`); await run(`${O}fill ${X - 8} ${Y + 1} ${Z - 8} ${X + 8} ${Y + 5} ${Z + 8} minecraft:air`);
  await run(`${O}tp SlimRat ${X + 0.5} ${Y + 1} ${Z + 0.5}`); await sleep(800);
  await run('scoreboard players set SlimRat bm.emcd 0'); await run('scoreboard players set SlimRat bm.coso 0');
  await run('loot replace entity SlimRat hotbar.0 loot bm:items/emma_ribbon');
  await run('loot replace entity SlimRat hotbar.1 loot bm:items/cos_outfit_1'); await run('loot replace entity SlimRat hotbar.2 loot bm:items/cos_outfit_2');
  let pid = -9;
  const ARM = (t) => `@e[type=minecraft:item_display,tag=bm.ep_${t},scores={bm.pid=${pid}},x=${X},y=${Y},z=${Z},distance=..20]`;
  const use = async (s, sneak = false) => { A.slot(s); await sleep(250); if (sneak) { A.input({ shift: true }); await sleep(200); } A.use(); await sleep(300); A.release(); if (sneak) { await sleep(200); A.input({}); } await sleep(1500); };
  await use(0); await sleep(6000);
  pid = +((await run('scoreboard players get SlimRat bm.pid')).match(/has (-?\d+)/) || [0, -9])[1];
  ok('Emma out', (await cnt(ARM('armr'))) === 1, `${await cnt(ARM('armr'))} right arms`);
  const trX = async () => { const r = await run(`${O}data get entity ${ARM("armr").replace("]", ",limit=1]")} transformation.translation[0]`); const m = r.match(/(-?[\d.]+)f?$/); if (!m) console.log("  raw:", r); return m ? +m[1] : NaN; };
  ok('in her dress: no slim arms', (await cnt(ARM('armr') .replace(']', ',tag=bm.epslim]'))) === 0);
  await sleep(2500); const x0 = await trX();
  for (const [s, nm] of [[1, 'Flower Top'], [2, 'Cozy Sweater']]) {
    await use(s);
    ok(`the ${nm} on: both arms slim`, await wait(3000, async () => (await cnt(ARM('armr').replace(']', ',tag=bm.epslim]'))) === 1 && (await cnt(ARM('arml').replace(']', ',tag=bm.epslim]'))) === 1));
    await sleep(2500); const x1 = await trX();
    ok(`...her right shoulder out a little (the slim pose lines)`, x1 < x0 - 0.01, `${x0} -> ${x1}`);
  }
  await use(2, true);
  ok('back in her dress (sneak + use): the slim tag gone', await wait(3000, async () => (await cnt(ARM('armr').replace(']', ',tag=bm.epslim]'))) === 0 && (await cnt(ARM('arml').replace(']', ',tag=bm.epslim]'))) === 0));
  await sleep(2500); ok('...and the dress pose back', Math.abs((await trX()) - x0) < 0.005, `${x0} vs ${await trX()}`);
  await run(`${O}execute as @e[type=minecraft:cat,tag=bm.emmapet,x=${X},y=${Y},z=${Z},distance=..20] run tp @s ~ -300 ~`);
  await run('clear SlimRat'); await run(`${O}forceload remove ${X - 8} ${Z - 8} ${X + 8} ${Z + 8}`);
  console.log(`${res.filter(x => x).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})();
