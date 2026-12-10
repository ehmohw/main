// t439 (3.3c): TWO OF 26.4'S NEW LISTS, PUT TO WORK (phase298; the companion mod's boss/Shrug.java, FollowerAI).
// Fabric with the companion mod only:  BM_MOD=1 BM_PORT=25566 BM_RCON=25576 node t439.js
// A regular (non-op) Survival player - rcon only sets the stage (the arena, a real Malevolent Snowbeast risen from its own
// function and held still, a plain husk beside it, the webs):
//   SPLASH     a Splash Potion of Slowness thrown at their feet: the Snowbeast's lasts 2 s at most ("It shrugs it off"), the
//              plain husk's the potion's full time
//   LINGERING  a Lingering Potion of Weakness: the same, from its cloud
//   ARROW      a tipped Arrow of Slowness shot from a bow into the Snowbeast: 2 s at most; into the husk: its full time
//   ITS OWN    an effect the fight gives the boss by command (as its mechanics do) is left as it is
//   WEBS       Emma, called with her ribbon, comes to you round a wall of cobwebs (through the gap), never into a web
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 150) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const X = 21800, Y = 120, Z = 21800;
  const BOSS = '@e[type=minecraft:husk,tag=bm.db_snow,limit=1]', PLAIN = '@e[type=minecraft:husk,tag=bm.t439h,limit=1]';
  // (an effect's ticks left on a mob: -1 when it has none)
  const left = async (sel, eff) => { const r = await run(`${O}data get entity ${sel} active_effects`);
    const m = r.match(new RegExp(`\\{[^{}]*id: "minecraft:${eff}"[^{}]*\\}`)); if (!m) return -1; const d = m[0].match(/duration: (-?\d+)/); return d ? +d[1] : -1; };
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);

  const A = await bot('TestRat'); await sleep(2000); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect clear TestRat');
  await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('weather clear');
  await run(`${O}forceload add ${X - 32} ${Z - 32} ${X + 32} ${Z + 48}`); await sleep(1500);
  await run(`${O}fill ${X - 24} ${Y} ${Z - 24} ${X + 24} ${Y} ${Z + 40} minecraft:stone`);
  for (let y = Y + 1; y <= Y + 16; y += 8) for (const [z0, z1] of [[Z - 24, Z + 8], [Z + 9, Z + 40]]) await run(`${O}fill ${X - 24} ${y} ${z0} ${X + 24} ${y + 7} ${z1} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z + 8},distance=..56]`);
  const at = async (x, z, yaw = 0, pitch = 0) => { await run(`${O}tp TestRat ${x} ${Y + 1} ${z} ${yaw} ${pitch}`);
    await wait(2000, async () => A.pos && Math.abs(A.pos.x - x) < 0.05 && Math.abs(A.pos.z - z) < 0.05); A.pos.yaw = yaw; A.pos.pitch = pitch; await sleep(300); };

  // ================================================================== the boss and a plain husk
  console.log('---- the Snowbeast');
  await at(X + 0.5, Z - 8.5);
  await run(`${O}kill @e[tag=bm.db_snow]`); await run(`${O}kill @e[tag=bm.dbr_snow]`);
  await run(`${O}execute positioned ${X + 0.5} ${Y + 1} ${Z + 0.5} run function bm:p197/snow/rise`);
  ok('a real Snowbeast rises', await wait(4000, async () => (await cnt(BOSS)) === 1));
  await run(`${O}data merge entity ${BOSS} {NoAI:1b}`);
  await wait(8000, async () => /0b/.test(await run(`${O}data get entity ${BOSS} Invulnerable`)));
  // (its Nullify and its attacks held off: it only stands there)
  const calm = async () => { await run(`${O}scoreboard players set ${BOSS} bm.nuc -900`); await run(`${O}scoreboard players set ${BOSS} bm.dba 0`); await run(`${O}scoreboard players set ${BOSS} bm.dbx 900`); await run('scoreboard players set TestRat bm.nul 0'); };
  await calm();
  await run(`${O}summon minecraft:husk ${X + 0.5} ${Y + 1} ${Z + 3.5} {Tags:["bm.t439","bm.t439h","bm.seen"],NoAI:1b,PersistenceRequired:1b,Silent:1b,attributes:[{id:"minecraft:max_health",base:500}],Health:500f}`);
  // (its own fight still moves it about with its AI off: each part puts it back at the middle first)
  const clearFx = async () => { await run(`${O}tp ${BOSS} ${X + 0.5} ${Y + 1} ${Z + 0.5}`); await run(`${O}effect clear ${BOSS}`); await run(`${O}effect clear ${PLAIN}`); await run('effect clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true'); await calm(); };
  await clearFx();

  // SPLASH: thrown straight down between them, a block and a half from each
  await at(X + 0.5, Z + 2.0, 0, 90);
  await run('item replace entity TestRat hotbar.0 with minecraft:splash_potion[minecraft:potion_contents={potion:"minecraft:long_slowness"}]');
  A.slot(0); await sleep(250); A.bars.length = 0; A.use(); await sleep(1200);
  let b = await left(BOSS, 'slowness'), h = await left(PLAIN, 'slowness');
  ok('SPLASH: the Snowbeast shrugs off a Splash Potion of Slowness (2 s at most)', b >= 0 && b <= 40, `boss ${b} ticks left`);
  ok('...the plain husk beside it keeps it (the potion\'s own time)', h > 200, `husk ${h} ticks left`);
  ok('...and the thrower is told: "It shrugs it off"', A.bars.some(t => /shrugs it off/.test(t)), A.bars.slice(-2).join(' | '));
  await clearFx();

  // LINGERING: its cloud on both
  await sleep(3200);     // (the bar's own 3 s between tellings)
  await run('item replace entity TestRat hotbar.0 with minecraft:lingering_potion[minecraft:potion_contents={potion:"minecraft:long_weakness"}]');
  A.slot(0); await sleep(250); A.bars.length = 0; A.use(); await sleep(400);
  await at(X + 0.5, Z - 8.5);       // (out of the cloud: it is theirs)
  // (read while the cloud works: each touch gives the boss 2 s at most, and the cloud shrinks away as it's used)
  const seen = [];
  for (let i = 0; i < 20; i++) { const v = await left(BOSS, 'weakness'); if (v >= 0) seen.push(v); await sleep(120); }
  h = await left(PLAIN, 'weakness');
  if (!seen.length) console.log('   boss at', (await run(`${O}data get entity ${BOSS} Pos`)).replace(/.*: /, ''), '| clouds', await cnt(`@e[type=minecraft:area_effect_cloud,x=${X},y=${Y},z=${Z},distance=..20]`), '| boss fx', (await run(`${O}data get entity ${BOSS} active_effects`)).replace(/.*: /, '').slice(0, 200));
  ok('LINGERING: the Snowbeast shrugs off a Lingering Potion of Weakness\'s cloud (2 s at most each touch)', seen.length > 0 && Math.max(...seen) <= 40, `boss read ${seen.length}x, most ${seen.length ? Math.max(...seen) : '-'} ticks`);
  ok('...the plain husk keeps it', h > 100, `husk ${h} ticks left`);
  await run(`${O}kill @e[type=minecraft:area_effect_cloud,x=${X},y=${Y},z=${Z},distance=..20]`); await clearFx();

  // ARROW: a tipped Arrow of Slowness from a bow, 6 blocks out, at each
  // (aimed at its body: the Snowbeast's model stands taller than its host - 2.5 up, as t425 aims; the husk's middle, 1 up)
  const shoot = async (z, up) => { await run('clear TestRat'); await run('item replace entity TestRat hotbar.1 with minecraft:bow');
    await run('item replace entity TestRat inventory.0 with minecraft:tipped_arrow[minecraft:potion_contents={potion:"minecraft:long_slowness"}] 4');
    const pitch = -Math.atan2((Y + 1 + up) - (Y + 2.62), 6.5) * 180 / Math.PI;
    await at(X + 0.5, z - 6.5, 0, +pitch.toFixed(1)); A.slot(1); await sleep(250); A.use(); await sleep(1300); A.release(); await sleep(500); };
  await sleep(3200); A.bars.length = 0;
  const hp0 = await run(`${O}data get entity ${BOSS} Health`);
  const bhp = async () => +((await run(`${O}data get entity ${BOSS} Health`)).match(/(-?[\d.]+)f?\s*$/) || [0, 0])[1];
  for (let i = 0; i < 4; i++) { const h0 = await bhp(); await shoot(Z + 0.5, 2.5); if (await bhp() < h0) break; }
  b = await left(BOSS, 'slowness');
  console.log('   boss health', hp0.replace(/.*: /, ''), '->', (await run(`${O}data get entity ${BOSS} Health`)).replace(/.*: /, ''), '| bars', A.bars.slice(-2).join(' / '));
  ok('ARROW: a tipped Arrow of Slowness in the Snowbeast: 2 s at most', b >= 0 && b <= 40, `boss ${b} ticks left`);
  // (the husk moved well behind the boss: shot on its own)
  await run(`${O}tp ${PLAIN} ${X + 0.5} ${Y + 1} ${Z + 12.5}`); await sleep(300);
  await shoot(Z + 12.5, 1);
  h = await left(PLAIN, 'slowness');
  ok('...one in the plain husk: its full time', h > 100, `husk ${h} ticks left`);
  await clearFx();

  // ITS OWN: an effect the fight gives the boss by command stays as given
  await run(`${O}execute as ${BOSS} run effect give @s minecraft:slowness 10 0`); await sleep(300);
  b = await left(BOSS, 'slowness');
  ok('ITS OWN: an effect the fight gives the boss itself (by command) is left as it is', b > 150, `boss ${b} ticks left`);
  await run(`${O}kill @e[tag=bm.db_snow]`); await run(`${O}kill @e[tag=bm.dbr_snow]`); await run(`${O}kill @e[tag=bm.t439]`); await run('clear TestRat');

  // ================================================================== WEBS: Emma comes round them
  console.log('---- the webs');
  const EM = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]';
  await run(`${O}kill @e[type=minecraft:armor_stand,tag=bm.ffas]`); await run('scoreboard players set TestRat bm.emcd 0');
  await at(X + 0.5, Z + 14.5);
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await sleep(2500); A.slot(0); await sleep(250); A.use(); await sleep(200);
  ok('Emma called with her ribbon', await wait(4000, async () => (await cnt(EM)) === 1));
  await sleep(4000);
  const pos = async () => { const m = (await run(`${O}data get entity ${EM} Pos`)).match(/\[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  // (a wall of webs, two high and two thick, from well left of her to a few blocks right of her; a gap past its end; stone above)
  const e0 = await pos(); const wz = Math.floor(e0[2]) + 3;
  await run(`${O}fill ${X - 14} ${Y + 1} ${wz} ${X + 4} ${Y + 2} ${wz + 1} minecraft:cobweb`);
  await run(`${O}fill ${X - 14} ${Y + 3} ${wz} ${X + 4} ${Y + 6} ${wz + 1} minecraft:stone`);
  await at(X + 0.5, wz + 7.5);      // (within the 12 blocks a follower teleports past)
  let inWeb = 0, jumped = 0, last = await pos(), came = false;      // (from where she is now, the wall up and you across it)
  for (let i = 0; i < 120 && !came; i++) {
    await sleep(100);
    if (/passed/.test(await run(`${O}execute as ${EM} at @s if block ~ ~ ~ minecraft:cobweb`))) inWeb++;
    const p = await pos(); if (!p) continue;
    if (Math.hypot(p[0] - last[0], p[2] - last[2]) > 3) { jumped++; console.log(`   jump at ${i * 100} ms: ${last.map(v => v.toFixed(1))} -> ${p.map(v => v.toFixed(1))}`); }
    if (process.env.DBG) console.log('   ', i, p.map(v => v.toFixed(2)).join(','));
    last = p; came = p[2] > wz + 2.5 && Math.hypot(p[0] - (X + 0.5), p[2] - (wz + 7.5)) < 5;
  }
  ok('WEBS: Emma comes to you past a wall of cobwebs', came, `at ${last.map(v => v.toFixed(1)).join(', ')}, wall z ${wz}`);
  ok('...round them - never in a web on the way', came && inWeb === 0, `${inWeb} reads in a web`);
  ok('...walking, not teleported past them', came && jumped === 0, `${jumped} jumps`);
  await run(`${O}execute as ${EM} on passengers run kill @s`); await run(`${O}kill ${EM}`);
  await run(`${O}fill ${X - 14} ${Y + 1} ${wz} ${X + 4} ${Y + 6} ${wz + 1} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z + 8},distance=..56]`); await run('clear TestRat'); await run('effect clear TestRat');

  const p = res.filter(Boolean).length; console.log(`${p}/${res.length} passed`);
  process.exit(p === res.length ? 0 : 1);
})().catch(e => { console.error(e); process.exit(1); });
