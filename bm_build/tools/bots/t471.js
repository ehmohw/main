// 3.5v: WHAT'S THEIRS (mod life/Hearts) - the modded server only (BM_PORT=25566 BM_RCON=25576). A regular Survival player calls followers
// with their own items, asks one what's on its mind (its page, its wish taken on), brings what it wished for, feeds one what another
// can't stand, and calls one again a minute later for its own hello. A plain client gets the lines in chat.
const { bot, rcon, sleep } = require('./lib_resp');
(async () => { const R = await rcon(); const run = c => R.run(c); let bad = 0;
  const ok = (n, p, d = '') => { if (!p) bad++; console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); };
  const O = 'execute in minecraft:overworld run ', X = 16900, Y = 100, Z = 16000;
  const A = await bot('TestRat'); await sleep(2000); A.stand();
  const dialogs = []; for (const n of ['show_dialog', 'open_dialog']) A.on(n, p => dialogs.push(JSON.stringify(p)));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true'); await run('time set 2000'); await run('weather clear');
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`);
  await run(`${O}fill ${X - 12} ${Y} ${Z - 12} ${X + 12} ${Y} ${Z + 12} minecraft:stone`); await run(`${O}fill ${X - 12} ${Y + 1} ${Z - 12} ${X + 12} ${Y + 8} ${Z + 12} minecraft:air`);
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(1200);
  let sl = 0; const call = async (item, cd) => { const n = sl++; await run(`scoreboard players set TestRat ${cd} 0`); await run(`loot replace entity TestRat hotbar.${n} loot bm:items/${item}`); await sleep(500); A.slot(n); await sleep(200); A.use(); await sleep(60); A.release(); await sleep(3500); };
  await call('kw_spark', 'bm.kxcd'); await call('celi_charm', 'bm.cecd'); await call('bo_claw', 'bm.bocd');
  const out = await run('execute as TestRat at @s run execute if entity @e[tag=bm.kxpet,distance=..40] if entity @e[tag=bm.celipet,distance=..40] if entity @e[tag=bm.bopet,distance=..40] run scoreboard players set #t471 bm.rng 471'); ok('three called', /471/.test(out), out);
  await sleep(2500); A.chats.length = 0;
  // (99600 + Bloo's place in the lists: 17)
  A.write('chat_command', { command: 'trigger bm.act set 99617' }); await sleep(1500);
  const d = dialogs.join(' '); ok("Bloo's page opens, with a wish", /Bloo/.test(d) && /99640/.test(d), d.slice(0, 160));
  A.write('chat_command', { command: 'trigger bm.act set 99640' }); await sleep(2500);
  ok('he sets off', A.chats.some(c => /Bloo/.test(c) && /forest/i.test(c)), A.chats.slice(-3).join(' | '));
  await run(`${O}fillbiome ${X - 12} ${Y - 4} ${Z - 12} ${X + 12} ${Y + 8} ${Z + 12} minecraft:forest`); await sleep(26000);
  ok('there: his moment, and what it meant', A.chats.some(c => /afraid of you/.test(c)) && A.chats.some(c => /Brought one/.test(c)), A.chats.slice(-6).join(' | '));
  ok('the advancement', /472/.test(await run('execute if entity @a[name=TestRat,advancements={bmcompanion:wish=true}] run scoreboard players set #t471 bm.rng 472')));
  console.log('said:', A.chats.join('\n      '));
  
  console.log(bad ? `${bad} FAILED` : 'ALL PASS'); process.exit(bad ? 1 : 0);
})();
