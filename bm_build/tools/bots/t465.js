// t465 (3.4p): LOOP LINES THAT WAIT - for an item on the ground (moddrops.py, body/Dropped) and for a new mob (modseen.py,
// body/Unseen) - as a regular (non-op) player. rcon only sets the stage (a floor, the item in your hand, a zombie set down):
//   drop    a Bidding Paddle dropped with Q: out of your hand, and none on the ground within a few seconds (the pack clears paddles)
//   seen    a plain zombie set down beside you: within a few seconds it's been rolled (bm.seen)
// On the modded server it also checks the scores the lines wait on: #fallen_star bm.mdrop (a star set down out of reach) and
// #zombie bm.mseen read 0 with nothing to do, 1 while there is; and with #nogate bm.mod 1 every one reads 1 (every line runs, as without the mod). On the
// plain server the scores are never set, and every line runs.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const O = 'execute in minecraft:overworld run ';
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const sc = async (h, o) => (await run(`scoreboard players get ${h} ${o}`)).match(/has (-?\d+)/)?.[1] ?? 'unset';
  const cnt = async sel => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const X = 25700, Y = 120, Z = 25600;
  const A = await bot('TestRat'); await sleep(2500); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  const MODDED = /has 1\b/.test(await run('scoreboard players get #present bm.mod'));
  console.log(MODDED ? '---- with the Companion' : '---- the pack alone');
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run(`${O}fill ${X - 8} ${Y - 1} ${Z - 8} ${X + 8} ${Y - 1} ${Z + 8} minecraft:stone`);
  await run(`${O}fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y + 4} ${Z + 8} minecraft:air`);
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance infinite 4 true'); await run('clear TestRat');
  await run(`${O}tp TestRat ${X + 0.5} ${Y} ${Z + 0.5} 0 0`); await sleep(1500); A.stand();
  const PADDLE = `@e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..12,nbt={Item:{components:{"minecraft:custom_data":{bm:"bidding_paddle"}}}}]`;

  // ---- drop: a paddle on the ground
  if (MODDED) ok('none on the ground: #bidding_paddle bm.mdrop reads 0', await wait(3000, async () => (await sc('#bidding_paddle', 'bm.mdrop')) === '0'), await sc('#bidding_paddle', 'bm.mdrop'));
  else ok('the pack alone: #bidding_paddle bm.mdrop unset (every line runs)', (await sc('#bidding_paddle', 'bm.mdrop')) === 'unset');
  await run('loot replace entity TestRat hotbar.0 loot bm:items/bidding_paddle'); await sleep(400);
  A.slot(0); await sleep(250); A.drop(true); await sleep(300);
  const inHand = /Found [1-9]/.test(await run('clear TestRat *[minecraft:custom_data~{bm:"bidding_paddle"}] 0'));
  ok('a Bidding Paddle dropped with Q: out of your hand', !inHand);
  ok('...and within a few seconds it\'s cleared away (none on the ground)', await wait(4000, async () => (await cnt(PADDLE)) === 0), `on the ground ${await cnt(PADDLE)}`);
  if (MODDED) {
    // (the score while one lies there: a Fallen Star set down out of reach - a paddle is cleared too soon to catch)
    const STAR = `@e[type=minecraft:item,tag=t465s]`;
    await run('kill @e[type=minecraft:item,nbt={Item:{components:{"minecraft:custom_data":{bm:"fallen_star"}}}}]');   // (stars fall at night: clear any lying about)
    ok('...#fallen_star bm.mdrop 0 while none is about', await wait(2000, async () => (await sc('#fallen_star', 'bm.mdrop')) === '0'), await sc('#fallen_star', 'bm.mdrop'));
    await run(`${O}summon minecraft:item ${X + 6.5} ${Y} ${Z + 6.5} {Tags:["t465s"],PickupDelay:32767,Age:-32768,Item:{id:"minecraft:stone",count:1}}`);
    await run(`${O}loot replace entity @e[type=minecraft:item,tag=t465s,limit=1] contents loot bm:items/fallen_star`);
    ok('...one set down: #fallen_star bm.mdrop reads 1', await wait(1500, async () => (await sc('#fallen_star', 'bm.mdrop')) === '1'), await sc('#fallen_star', 'bm.mdrop'));
    await run(`${O}kill ${STAR}`);
    ok('...taken away: back to 0', await wait(1500, async () => (await sc('#fallen_star', 'bm.mdrop')) === '0'), await sc('#fallen_star', 'bm.mdrop'));
  }

  // ---- seen: a new zombie
  await run(`${O}kill @e[type=minecraft:zombie,x=${X},y=${Y},z=${Z},distance=..16]`); await sleep(1200);
  if (MODDED) ok('no new zombie about: #zombie bm.mseen reads 0', await wait(3000, async () => (await sc('#zombie', 'bm.mseen')) === '0'), await sc('#zombie', 'bm.mseen'));
  await run(`${O}summon minecraft:zombie ${X + 3.5} ${Y} ${Z + 0.5} {NoAI:1b}`); await sleep(100);
  if (MODDED) ok('...one set down: #zombie bm.mseen reads 1', (await sc('#zombie', 'bm.mseen')) === '1' || (await cnt(`@e[type=minecraft:zombie,x=${X},y=${Y},z=${Z},distance=..16,tag=bm.seen]`)) === 1);
  ok('a plain zombie set down: within a few seconds it\'s been rolled (bm.seen)', await wait(4000, async () => (await cnt(`@e[type=minecraft:zombie,x=${X},y=${Y},z=${Z},distance=..16,tag=bm.seen]`)) === 1, 200));
  if (MODDED) ok('...and #zombie bm.mseen back to 0', await wait(2000, async () => (await sc('#zombie', 'bm.mseen')) === '0'));
  await run(`${O}kill @e[type=minecraft:zombie,x=${X},y=${Y},z=${Z},distance=..16]`);

  // ---- the A/B switch
  if (MODDED) {
    await run('scoreboard players set #nogate bm.mod 1'); await sleep(300);
    ok('#nogate bm.mod 1: every score reads 1 (every line runs)', (await sc('#bidding_paddle', 'bm.mdrop')) === '1' && (await sc('#zombie', 'bm.mseen')) === '1' && (await sc('#fallen_star', 'bm.mdrop')) === '1');
    await run('scoreboard players set #nogate bm.mod 0'); await sleep(300);
    ok('...and back: 0 again', (await sc('#bidding_paddle', 'bm.mdrop')) === '0' && (await sc('#zombie', 'bm.mseen')) === '0');
  }

  await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run('clear TestRat');
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`); process.exit(f ? 1 : 0);
})();
