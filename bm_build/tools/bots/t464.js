// t464 (3.4p): THE FOLLOW RULES, kept by the Companion (modfollow.py, body/Follow) - as a regular (non-op) player. Emma called with
// her ribbon (the item used as an item); rcon only sets the stage (takes the ribbon away, moves the player, flips the A/B switch):
//   kept      her ribbon in your pocket: five seconds on she's still out (her bm.fmis 0)
//   stash     the ribbon gone from you: within a few seconds "You put ... away - Emma heads home", and she's gone
//   far       you 150 blocks off, she held where she stands (NoAI, her chunk loaded): "Emma couldn't keep up and went home", and she's gone
// The modded server only (3.4r: the Companion is required, the pack's own way is gone).
const { bot, rcon, sleep, homeAll, cdObjectives } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const O = 'execute in minecraft:overworld run ';
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const X = 25600, Y = 120, Z = 25600;
  const A = await bot('TestRat'); await sleep(2500); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  const MODDED = /has 1\b/.test(await run('scoreboard players get #present bm.mod'));
  if (!MODDED) { console.log('FAIL the Companion is required (3.4r: the pack\'s own way is gone) - run on the modded server: BM_PORT=25566 BM_RCON=25576'); process.exit(1); }
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run(`${O}fill ${X - 10} ${Y - 1} ${Z - 10} ${X + 10} ${Y - 1} ${Z + 10} minecraft:stone`);
  await run(`${O}fill ${X - 10} ${Y} ${Z - 10} ${X + 10} ${Y + 5} ${Z + 10} minecraft:air`);
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance infinite 4 true');
  const pid = (await run('scoreboard players get TestRat bm.pid')).match(/has (-?\d+)/)?.[1];
  const EMMA = () => `@e[type=minecraft:cat,tag=bm.emmapet,scores={bm.pid=${pid}}]`;
  const cnt = async sel => { const m = (await run(`execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const home = async () => { await run(`${O}tp TestRat ${X + 0.5} ${Y} ${Z + 0.5} 0 0`); await sleep(800); A.stand(); };
  const call = async () => {
    await homeAll(run); for (const o of cdObjectives()) await run(`scoreboard players set TestRat ${o} 0`);
    await home(); await run('clear TestRat'); await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await sleep(500);
    A.slot(0); await sleep(250); A.use(); await sleep(300); A.release();
    return wait(5000, async () => (await cnt(EMMA())) === 1);
  };

  const modes = [['the Companion\'s', 0]];
  for (const [who, nf] of modes) {
    if (MODDED) await run(`scoreboard players set #nofollow bm.mod ${nf}`);
    await sleep(300);
    const fl = (await run('scoreboard players get #follow bm.mod')).match(/has (-?\d+)/)?.[1] || 'unset';
    console.log(`---- ${who}: #follow ${fl}`);
    if (MODDED) ok(`${who}: #follow bm.mod is ${nf ? 0 : 1}`, fl === String(nf ? 0 : 1), fl);
    // kept
    ok(`${who}: Emma called with her ribbon`, await call(), `emma ${await cnt(EMMA())}`);
    await sleep(5000);
    const fm = await run(`execute as ${EMMA()} run scoreboard players get @s bm.fmis`);
    ok(`${who}: her ribbon in your pocket - five seconds on she's still out`, (await cnt(EMMA())) === 1 && !/has [1-9]/.test(fm), fm);
    // stash
    A.chats.length = 0; await run('clear TestRat *[minecraft:custom_data~{bm:"emma_ribbon"}]');
    ok(`${who}: the ribbon gone from you - "You put ... away", and she goes home`,
       await wait(8000, async () => /You put .*away.*Emma/.test(A.chats.join(' ')) && (await cnt(EMMA())) === 0), A.chats.slice(-2).join(' | '));
    // far
    ok(`${who}: Emma called again`, await call(), `emma ${await cnt(EMMA())}`);
    await sleep(1500);
    A.chats.length = 0;
    // (held where she stands - NoAI, her chunk loaded - while you go 150 blocks off: past the rule's 96)
    await run(`execute as ${EMMA()} run data merge entity @s {NoAI:1b}`);
    await run(`${O}forceload add ${X + 140} ${Z - 8} ${X + 160} ${Z + 8}`);
    await run(`${O}fill ${X + 148} ${Y - 1} ${Z - 2} ${X + 152} ${Y - 1} ${Z + 2} minecraft:stone`);
    await run(`${O}tp TestRat ${X + 150.5} ${Y} ${Z + 0.5}`);
    ok(`${who}: you 150 blocks off - "Emma couldn't keep up and went home", and she's gone`,
       await wait(8000, async () => /couldn't keep up/.test(A.chats.join(' ')) && (await cnt(EMMA())) === 0), A.chats.slice(-2).join(' | '));
    await home();
  }
  if (MODDED) await run('scoreboard players set #nofollow bm.mod 0');
  await homeAll(run); await run('clear TestRat'); await run('effect clear TestRat');
  await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`); await run(`${O}forceload remove ${X + 140} ${Z - 8} ${X + 160} ${Z + 8}`);
  const p = res.filter(Boolean).length; console.log(`\n${p}/${res.length} passed`);
  A.end(); R.end(); process.exit(p === res.length ? 0 : 1);
})();
