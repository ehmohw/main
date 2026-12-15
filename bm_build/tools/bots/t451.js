// t451 (3.4l): XENITE AND LOOTING - the owner: "It's easy to farm xenite on Dreadnought ships with a high looting sword. They
// drop tons of it." A regular (non-op) player kills Vorn Troopers (the Dreadnought's crew, bm:p32/trooper) with a plain
// netherite sword, then with Looting III; every Xenite shard dropped is counted. rcon sets the stage only (the troopers summoned,
// their health set to 1, NoAI, beside you).
//   N kills each way: the Looting average may be no more than the plain average plus a little chance (no Looting bonus).
//   (3.4l) The Dreadnought's guards (bm:p32/guardian, set on them when the ship's alarm summons them - here by rcon, as staging)
//   drop about one shard a kill now, from 2.9: N guards with Looting III must average under 1.5.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const NM = 'Xen' + (Date.now() % 100000), N = +(process.env.N || 12);
  const O = 'execute in minecraft:overworld run ';
  const X = 25800, Y = 120, Z = 25400;
  const A = await bot(NM); await sleep(800);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(1500);
  await run(`${O}fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y} ${Z + 8} minecraft:stone`); await run(`${O}fill ${X - 8} ${Y + 1} ${Z - 8} ${X + 8} ${Y + 5} ${Z + 8} minecraft:air`);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(800); A.stand();
  await run(`gamemode survival ${NM}`); await run(`effect give ${NM} minecraft:resistance 900 4 true`); await run('time set midnight');
  await run(`${O}kill @e[type=minecraft:item,distance=..30,x=${X},y=${Y},z=${Z}]`);
  const shards = async () => { let n = 0;
    for (const c of ['red', 'green', 'violet', 'cyan']) {
      const m = await run(`${O}execute store result score #x bm.rng run clear ${NM} *[minecraft:custom_data~{bm:"xenite_${c}"}] 0`);
      const k = (m.match(/Found (\d+)/i) || [])[1]; n += +(k || 0); }
    return n; };
  const round = async (sword, guard) => {
    await run(`clear ${NM}`); await run(`item replace entity ${NM} weapon.mainhand with ${sword}`); await sleep(300);
    let got = 0;
    for (let i = 0; i < N; i++) {
      await run(`${O}execute positioned ${X + 2.5} ${Y + 1} ${Z + 0.5} run function bm:p32/spawn/trooper`); await sleep(300);
      await run(`${O}execute as @e[type=minecraft:husk,tag=bm.vtroop,distance=..4,x=${X + 2.5},y=${Y + 1},z=${Z + 0.5}] run data merge entity @s {NoAI:1b,Health:1f}`);
      if (guard) await run(`${O}execute as @e[type=minecraft:husk,tag=bm.vtroop,distance=..4,x=${X + 2.5},y=${Y + 1},z=${Z + 0.5}] run data modify entity @s DeathLootTable set value "bm:p32/guardian"`);
      const e = Object.entries(A.ents).find(([id, v]) => v && v.x != null && Math.hypot(v.x - (X + 2.5), v.z - (Z + 0.5)) < 2);
      if (!e) { await sleep(500); }
      const e2 = e || Object.entries(A.ents).find(([id, v]) => v && v.x != null && Math.hypot(v.x - (X + 2.5), v.z - (Z + 0.5)) < 2);
      if (e2) A.attack(+e2[0]);
      await sleep(1600);                                     // (the drops land; the player picks them up)
      await run(`${O}tp @e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..12] ${NM}`); await sleep(700);
    }
    await sleep(800);
    got = await shards();
    await run(`${O}kill @e[type=minecraft:husk,tag=bm.vtroop,x=${X},y=${Y},z=${Z},distance=..12]`);
    return got;
  };
  const plain = await round('minecraft:netherite_sword');
  const loot = await round('minecraft:netherite_sword[minecraft:enchantments={"minecraft:looting":3}]');
  console.log(`plain: ${plain} shards in ${N} kills (${(plain / N).toFixed(2)} each); Looting III: ${loot} (${(loot / N).toFixed(2)} each)`);
  ok('kills counted: some shards with the plain sword', plain > 0);
  ok('Looting III adds no more than chance would (under 1.5x plain + 3)', loot <= plain * 1.5 + 3, `${plain} vs ${loot}`);
  const gd = await round('minecraft:netherite_sword[minecraft:enchantments={"minecraft:looting":3}]', true);
  ok('Dreadnought guards drop about a shard a kill (under 1.5 each, with Looting III)', gd > 0 && gd / N < 1.5, `${gd} in ${N} (${(gd / N).toFixed(2)} each)`);
  await run(`clear ${NM}`);
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  await sleep(500); process.exit(pass === res.length ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
