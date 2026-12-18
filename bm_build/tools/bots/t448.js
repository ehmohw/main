// t448 (3.4k): your own followers don't take your blows - the owner: "i can hit Emma when she's out as a follower, but not most
// other followers. and, if my followers are in neutral mode, they will begin attacking her as well." A regular (non-op) player in
// Neutral mode calls Emma, Leo and Cecil with their items and punches each one's body (a real attack packet): none loses health
// (the Companion refuses a player's blow on their own follower - Emma's body is a cat, which the game didn't spare as it does a
// wolf), none is marked as the player's foe (bm.ptg), and six seconds on Emma is still unhurt - nobody was set on her.
const { bot, rcon, sleep, homeAll } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; }; const O = 'execute in minecraft:overworld run ';
  const X = 24800, Y = 120, Z = 24800;
  const A = await bot('PunchRat'); await sleep(2000); A.stand();
  await run(`${O}forceload add ${X - 8} ${Z - 8} ${X + 8} ${Z + 8}`);
  await run(`${O}fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y} ${Z + 8} minecraft:stone`); await run(`${O}fill ${X - 8} ${Y + 1} ${Z - 8} ${X + 8} ${Y + 5} ${Z + 8} minecraft:air`);
  await run(`${O}tp PunchRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await run('gamemode survival PunchRat'); await run('clear PunchRat'); await sleep(800);
  for (const o of require('./lib_resp').cdObjectives()) await run(`scoreboard players set PunchRat ${o} 0`);   // (3.4p: from the pack's own list)
  const K = [['emma_ribbon', 'cat', 'bm.emmapet'], ['leo_crest', 'wolf', 'bm.leopet'], ['cecil_gem', 'wolf', 'bm.cecilpet']];
  for (let i = 0; i < K.length; i++) await run(`loot replace entity PunchRat hotbar.${i} loot bm:items/${K[i][0]}`);
  for (let i = 0; i < K.length; i++) { A.slot(i); await sleep(250); A.use(); await sleep(300); A.release(); await sleep(2500); }
  await sleep(8000); await run('scoreboard players set PunchRat bm.fmode 1'); A.slot(8);
  const pid = (await run('scoreboard players get PunchRat bm.pid')).match(/has (-?\d+)/)[1];
  // (3.4p: the blow refused is the Companion's - on the plain server the game's own rules apply (it spares a wolf its owner
  //  tamed, never a cat): there only the rest is checked - no foe mark, nobody set on her)
  const modded = /has 1\b/.test(await run('scoreboard players get #present bm.mod'));
  for (const [, host, tag] of K) {
    const sel = `@e[type=minecraft:${host},tag=${tag},scores={bm.pid=${pid}},limit=1]`;
    if (!/count/i.test(await run(`${O}execute if entity ${sel}`))) { ok(`${tag}: out (called with its item)`, false, await run(`${O}execute if entity @e[type=minecraft:${host},tag=${tag}]`)); continue; }
    await run(`${O}tp ${sel} ${X + 0.5} ${Y + 1} ${Z + 2.0}`); await run(`${O}data merge entity ${sel} {NoAI:1b}`); await sleep(600);
    const h0 = await run(`${O}data get entity ${sel} Health`); const inv = await run(`${O}data get entity ${sel} Invulnerable`);
    const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/);
    const hx = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${hx.slice(0, 8)}-${hx.slice(8, 12)}-${hx.slice(12, 16)}-${hx.slice(16, 20)}-${hx.slice(20)}`;
    const e = Object.values(A.ents).find(x => x.objectUUID === u);
    await run(`${O}tp PunchRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 20`); await sleep(500);
    if (e) A.attack(e.entityId); await sleep(700);
    const h1 = (await run(`${O}data get entity ${sel} Health`)).split(': ').pop();
    if (modded) ok(`${tag}: punched by its owner - not hurt`, !!e && h1 === h0.split(': ').pop(), `seen ${!!e}; ${h0.split(': ').pop()} -> ${h1}`);
    else ok(`${tag}: punched by its owner (plain server: the blow lands, as the game has it)`, !!e);
    ok('...and not marked as your foe (Neutral)', /none is set|Can't get/.test(await run(`scoreboard players get ${sel} bm.ptg`)));
    await run(`${O}data merge entity ${sel} {NoAI:0b}`);
  }
  await sleep(6000);
  { const sel = `@e[type=minecraft:cat,tag=bm.emmapet,scores={bm.pid=${pid}},limit=1]`; const h = (await run(`${O}data get entity ${sel} Health`)).split(': ').pop();
    ok('six seconds on, Emma still unhurt: nobody set on her', (modded ? /^60/ : /^(60|59\.)/).test(h), h); }   // (plain: only the punch itself, a fraction)
  await homeAll(run, 'PunchRat');
  await run(`${O}forceload remove ${X - 8} ${Z - 8} ${X + 8} ${Z + 8}`); await run('scoreboard players set PunchRat bm.fmode 0'); await run('clear PunchRat');
  console.log(`${res.filter(x => x).length}/${res.length} passed`); A.end(); process.exit(0);
})();
