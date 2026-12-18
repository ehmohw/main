// 3.4o: THE FACES, KEPT BY THE COMPANION (modfaces.py, body/Faces.java), as a regular (non-op) player - Emma and Leo called with
// their own items; then each face, read off their heads (custom_model_data): the greeting (Emma beams, Leo smiles); blinks keep
// coming (the blink clock wound back); a hit (hurt); a monster comes near (startled, then the fighting face) and goes (calm again);
// sitting at night (sleepy); low on health (sad / panic); Leo's worry when YOU are hurt. With the mod the per-tick work is Java's
// (#faces bm.mod 1, the pack's tick lines stand down); the modded server only (3.4r: the Companion is required,
// the pack's own way is gone). Run: BM_PORT=25566 BM_RCON=25576 node t462.js.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const sc = async (who, o) => +(((await run(`${O}scoreboard players get ${who} ${o}`)).match(/has (-?\d+)/) || [0, NaN])[1]);
  const use = async (slot) => { A.slot(slot); await sleep(300); A.use(); await sleep(400); A.release(); };
  const X = 17940, Y = 100, Z = 16040;
  const EM = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]', LE = '@e[type=minecraft:wolf,tag=bm.leopet,limit=1]';
  const fc = async (sel) => ((await run(`${O}data get entity ${sel} item.components."minecraft:custom_model_data".strings[0]`)).match(/"([^"]+)"$/) || [0, ''])[1];
  const em = () => fc('@e[type=minecraft:item_display,tag=bm.emp,tag=bm.ep_head,tag=!bm.emfade,limit=1]');
  const le = () => fc('@e[type=minecraft:item_display,tag=bm.lep,tag=bm.lp_head,tag=!bm.lefade,limit=1]');
  const full = async (sel) => run(`${O}execute store result entity ${sel} Health float 1 run attribute ${sel} minecraft:max_health get`);
  const modded = /has 1/.test(await run('scoreboard players get #present bm.mod'));
  if (!modded) { console.log('FAIL the Companion is required (3.4r: the pack\'s own way is gone) - run on the modded server: BM_PORT=25566 BM_RCON=25576'); process.exit(1); }
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('weather clear'); await run('time set 6000');
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run(`${O}fill ${X - 12} ${Y} ${Z - 12} ${X + 12} ${Y} ${Z + 12} minecraft:sandstone`); await run(`${O}fill ${X - 12} ${Y + 1} ${Z - 12} ${X + 12} ${Y + 8} ${Z + 12} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  for (const t of ['cat,tag=bm.emmapet', 'wolf,tag=bm.leopet']) await run(`kill @e[type=minecraft:${t}]`);
  await run('clear TestRat'); await run('effect clear TestRat'); await sleep(3000);
  for (const o of ['bm.emcd', 'bm.lecd']) await run(`scoreboard players set TestRat ${o} 0`);
  for (let i = 0; i < 40; i++) await run(`tag TestRat remove bm.arw${i}`);
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(800);
  for (const [i, iid] of ['emma_ribbon', 'leo_crest'].entries()) await run(`loot replace entity TestRat hotbar.${i} loot bm:items/${iid}`);
  await run('scoreboard players reset #noface bm.mod');

  for (const mode of ['mod']) {
    const tag = `[${mode}] `;
    if (mode === 'pack' && modded) await run('scoreboard players set #noface bm.mod 1');
    await sleep(300);
    ok(tag + (mode === 'mod' ? 'the Companion keeps the faces (#faces 1)' : 'the pack keeps the faces (#faces not 1)'),
       mode === 'mod' ? (await sc('#faces', 'bm.mod')) === 1 : (await sc('#faces', 'bm.mod')) !== 1, `#faces ${await sc('#faces', 'bm.mod')}`);
    // ---- called: the greeting
    await run('time set 6000'); await run('effect give TestRat minecraft:instant_health 1 5 true');
    for (const t of ['cat,tag=bm.emmapet', 'wolf,tag=bm.leopet']) await run(`kill @e[type=minecraft:${t}]`);
    await sleep(1500);
    for (const o of ['bm.emcd', 'bm.lecd']) await run(`scoreboard players set TestRat ${o} 0`);
    await use(1); const lg = await wait(4000, async () => (await le()) === 'smile', 50);
    await sleep(1500); await use(0); const eg = await wait(4000, async () => (await em()) === 'happy', 50);
    ok(tag + 'Emma and Leo called with their own items', await wait(6000, async () => (await cnt(EM)) === 1 && (await cnt(LE)) === 1));
    ok(tag + 'arriving: Emma beams (happy), Leo smiles', eg && lg, `${eg} / ${lg}`);
    // ---- the blink clock: wound back with a new count after each blink
    let wound = 0, last = await sc(EM, 'bm.fxb');
    await wait(15000, async () => { const b = await sc(EM, 'bm.fxb'); if (b > last) wound++; last = b; return wound >= 2; }, 150);
    ok(tag + 'she keeps blinking (the clock wound back twice in 15 s)', wound >= 2, `wound ${wound}`);
    // ---- a hit
    await wait(4000, async () => (await sc(EM, 'bm.fxt')) === 0);
    await full(EM); await sleep(200); await run(`${O}damage ${EM} 1 minecraft:generic`);
    ok(tag + 'hit: the hurt face', await wait(1500, async () => (await em()) === 'hurt'), await em());
    // ---- a monster comes near: startled, then the fighting face; gone: calm
    await wait(4000, async () => (await sc(EM, 'bm.fxt')) === 0);
    await full(EM); await run(`${O}tp ${EM} ${X + 2.5} ${Y + 1} ${Z + 2.5}`);
    await run(`${O}summon minecraft:zombie ${X + 6.5} ${Y + 1} ${Z + 6.5} {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:["bm.seen","bm.t462z"],Invulnerable:1b}`);
    const saw = await wait(2500, async () => (await em()) === 'surprised');
    ok(tag + 'a zombie near: startled (surprised)', saw, await em());
    ok(tag + '...then her fighting face (serious)', await wait(3000, async () => (await em()) === 'serious'), await em());
    await run(`${O}kill @e[type=minecraft:zombie,tag=bm.t462z]`);
    ok(tag + '...it gone: calm again (no serious face)', await wait(4000, async () => !['serious', 'surprised'].includes(await em())), await em());
    // ---- sitting at night
    await run('time set 18000'); await run(`${O}data modify entity ${EM} Sitting set value 1b`);
    ok(tag + 'told to sit at night: sleepy', await wait(6000, async () => (await em()) === 'sleepy'), `${await em()} sit ${await run(`${O}data get entity ${EM} Sitting`)}`);
    await run(`${O}data modify entity ${EM} Sitting set value 0b`); await run('time set 6000');
    // ---- low on health
    await run(`${O}effect clear ${EM} minecraft:regeneration`);
    await run(`${O}data merge entity ${EM} {Health:2f}`); await sleep(100); await run(`${O}scoreboard players set ${EM} bm.fxh 20`);
    ok(tag + 'low on health: sad (or her panic)', await wait(6000, async () => ['sad', 'panic'].includes(await em())), await em());
    await full(EM);
    // ---- Leo worries when you're hurt (Emma away first: she'd heal you)
    await run(`kill @e[type=minecraft:cat,tag=bm.emmapet]`); await sleep(500);
    await wait(5000, async () => (await sc(LE, 'bm.fxt')) === 0);
    await run('effect clear TestRat'); await run('damage TestRat 15 minecraft:generic'); await sleep(200);
    ok(tag + 'you hurt (a third of your health or less): Leo worried', await wait(5000, async () => (await le()) === 'worried'), `${await le()} fxo ${await sc(LE, 'bm.fxo')} hp ${await run('data get entity TestRat Health')}`);
    await run('effect give TestRat minecraft:instant_health 1 5 true');
    ok(tag + '...you healed: not worried', await wait(5000, async () => (await le()) !== 'worried'), await le());
  }
  await run('scoreboard players reset #noface bm.mod');
  for (const t of ['cat,tag=bm.emmapet', 'wolf,tag=bm.leopet']) await run(`kill @e[type=minecraft:${t}]`);
  await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  console.log(`\n${res.filter(x => x).length}/${res.length} passed`);
  process.exit(res.every(x => x) ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
