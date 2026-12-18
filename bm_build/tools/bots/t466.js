// t466 (3.4p): PAIRS AND CHAMPION STRIKES, kept by the Companion (modpairs.py, body/Pairs) - as a regular (non-op) player. Emma
// called with her ribbon and Ashur with his cinder (items used as items); rcon only sets the stage (a floor, Emma held still, Ashur
// made a Champion, a NoAI husk, the A/B switches) and reads scores:
//   pair      Ashur and Emma near you: their pair (Bonfire) comes round each second (Ashur's bm.p188b climbs)
//   apart     Emma held 22 blocks off: it stops (his bm.p188b stays put)
//   cooldown  Ashur a Champion, his strike cooldown (bm.prcd) at 4, no hostile near: it counts down
//   idle      cooldown 0, still no hostile: he doesn't strike (bm.prgo stays 0, bm.prcd stays 0)
//   strike    a husk 5 blocks off: he strikes (bm.prgo 1, or his cooldown set again)
// On the modded server each runs twice: the Companion's (#pairs / #strikes bm.mod 1) and, with #nopairs / #nostrikes 1, the pack's.
// On the plain server, once - the pack's.
const { bot, rcon, sleep, homeAll, cdObjectives } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const O = 'execute in minecraft:overworld run ';
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const X = 25800, Y = 120, Z = 25600;
  const A = await bot('TestRat'); await sleep(2500); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  const MODDED = /has 1\b/.test(await run('scoreboard players get #present bm.mod'));
  await run(`${O}forceload add ${X - 32} ${Z - 32} ${X + 32} ${Z + 32}`);
  await run(`${O}fill ${X - 28} ${Y - 1} ${Z - 12} ${X + 12} ${Y - 1} ${Z + 12} minecraft:stone`);
  await run(`${O}fill ${X - 28} ${Y} ${Z - 12} ${X + 12} ${Y + 5} ${Z + 12} minecraft:air`);
  await run(`${O}kill @e[type=minecraft:husk,tag=t466]`);
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance infinite 4 true');
  const pid = (await run('scoreboard players get TestRat bm.pid')).match(/has (-?\d+)/)?.[1];
  const EMMA = `@e[type=minecraft:cat,tag=bm.emmapet,scores={bm.pid=${pid}},limit=1]`, ASHUR = `@e[type=minecraft:wolf,tag=bm.aspet,scores={bm.pid=${pid}},limit=1]`;
  const cnt = async sel => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const sc = async (who, o) => +((await run(`${O}execute as ${who} run scoreboard players get @s ${o}`)).match(/has (-?\d+)/) || [0, 0])[1];
  const home = async () => { await run(`${O}tp TestRat ${X + 0.5} ${Y} ${Z + 0.5} 0 0`); await sleep(800); A.stand(); };
  const call = async () => {
    await homeAll(run); for (const o of cdObjectives()) await run(`scoreboard players set TestRat ${o} 0`);
    await home(); await run('clear TestRat');
    await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await run('loot replace entity TestRat hotbar.1 loot bm:items/ashur_cinder');
    await sleep(500);
    for (const s of [0, 1]) { A.slot(s); await sleep(250); A.use(); await sleep(300); A.release(); await sleep(1500); }
    const got = await wait(8000, async () => (await cnt(EMMA)) === 1 && (await cnt(ASHUR)) === 1);
    if (!got) console.log('   DBG chats:', A.chats.slice(-4).join(' | '));
    return got;
  };
  const husk = async () => run(`${O}summon minecraft:husk ${X + 0.5} ${Y} ${Z + 5.5} {Tags:["t466","bm.seen"],NoAI:1b,Invulnerable:1b,PersistenceRequired:1b}`);

  const modes = MODDED ? [['the Companion\'s', 0], ['the pack\'s (#nopairs, #nostrikes)', 1]] : [['the pack\'s (no Companion)', 0]];
  for (const [who, off] of modes) {
    if (MODDED) { await run(`scoreboard players set #nopairs bm.mod ${off}`); await run(`scoreboard players set #nostrikes bm.mod ${off}`); }
    await sleep(300);
    const fp = (await run('scoreboard players get #pairs bm.mod')).match(/has (-?\d+)/)?.[1] || 'unset';
    const fs = (await run('scoreboard players get #strikes bm.mod')).match(/has (-?\d+)/)?.[1] || 'unset';
    console.log(`---- ${who}: #pairs ${fp}, #strikes ${fs}`);
    if (MODDED) ok(`${who}: #pairs and #strikes bm.mod are ${off ? 0 : 1}`, fp === String(off ? 0 : 1) && fs === fp, `${fp} ${fs}`);
    ok(`${who}: Emma and Ashur called with their items`, await call(), `emma ${await cnt(EMMA)} ashur ${await cnt(ASHUR)}`);
    // pair
    await sleep(1500);
    const b0 = await sc(ASHUR, 'bm.p188b'); await sleep(5000); const b1 = await sc(ASHUR, 'bm.p188b');
    ok(`${who}: Ashur and Emma near you - their pair comes round each second`, b1 - b0 >= 3, `bm.p188b ${b0} -> ${b1}`);
    // apart
    await run(`${O}execute as ${EMMA} run data merge entity @s {NoAI:1b}`);
    await run(`${O}tp ${EMMA} ${X - 21.5} ${Y} ${Z + 0.5}`);
    await sleep(2500);
    const c0 = await sc(ASHUR, 'bm.p188b'); await sleep(4000); const c1 = await sc(ASHUR, 'bm.p188b');
    ok(`${who}: Emma held 22 blocks off - it stops`, c1 === c0, `bm.p188b ${c0} -> ${c1}`);
    // cooldown
    await run(`${O}tag ${ASHUR} add bm.champ`);
    await run(`${O}execute as ${ASHUR} run scoreboard players set @s bm.prgo 0`);
    await run(`${O}execute as ${ASHUR} run scoreboard players set @s bm.prcd 4`);
    await sleep(2600);
    const cd = await sc(ASHUR, 'bm.prcd');
    ok(`${who}: Ashur a Champion, no hostile near - his strike cooldown counts down`, cd >= 1 && cd <= 3, `bm.prcd 4 -> ${cd}`);
    // idle
    await wait(5000, async () => (await sc(ASHUR, 'bm.prcd')) === 0);
    await sleep(3000);
    ok(`${who}: cooldown done, still no hostile - he doesn't strike`, (await sc(ASHUR, 'bm.prgo')) === 0 && (await sc(ASHUR, 'bm.prcd')) === 0,
       `prgo ${await sc(ASHUR, 'bm.prgo')} prcd ${await sc(ASHUR, 'bm.prcd')}`);
    // strike
    await husk();
    ok(`${who}: a husk 5 blocks off - he strikes`,
       await wait(6000, async () => (await sc(ASHUR, 'bm.prgo')) === 1 || (await sc(ASHUR, 'bm.prcd')) > 1, 200),
       `prgo ${await sc(ASHUR, 'bm.prgo')} prcd ${await sc(ASHUR, 'bm.prcd')}`);
    await run(`${O}kill @e[type=minecraft:husk,tag=t466]`);
    await run(`${O}tag @e[type=minecraft:wolf,tag=bm.aspet] remove bm.champ`);
    await sleep(2500);
  }
  if (MODDED) { await run('scoreboard players set #nopairs bm.mod 0'); await run('scoreboard players set #nostrikes bm.mod 0'); }
  await run(`${O}kill @e[type=minecraft:husk,tag=t466]`);
  await homeAll(run); await run('clear TestRat'); await run('effect clear TestRat');
  console.log(`${res.filter(x => x).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
