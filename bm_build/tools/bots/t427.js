// t427 (3.2l): PROTECTED GROUND, KEPT - the companion mod keeps a protected place's blocks (mod/.../guard/Guard.java, phase289).
// Fabric with the companion mod only:  BM_MOD=1 BM_PORT=25566 BM_RCON=25576 node t427.js
// rcon sets the stage: a market's own zone marker (bm.zone_m) at the middle of a stone floor - stone isn't a market floor block, so
// the datapack never switches anyone to Adventure here: the very gap the owner found ("adventure mode enforcement has been broken
// for a long time"). Everything after is done as a regular Survival player, or by real mobs and blasts:
//   PLAYERS   a wall block mined: it stays ("Protected ground"); a block placed: refused; a water bucket emptied: no water;
//             the wall reached from just outside the zone: it stays; a block outside the zone: mined as ever; in Creative: mined
//   MOBS      a creeper blowing up at the wall: the wall and its item frame stand (and one outside the zone: a crater); TNT the
//             same; fire against the wall: it burns nothing of it (out of the zone, the same planks burn away)
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 150) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const is = async (x, y, z, b) => /passed/.test(await run(`${O}execute if block ${x} ${y} ${z} minecraft:${b}`));
  const X = 22100, Y = 120, Z = 22100;
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);

  const A = await bot('TestRat'); await sleep(2000); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect clear TestRat'); await run('effect give TestRat minecraft:resistance 600 4 true');
  await run('time set 6000'); await run('weather clear');
  const diff = ((await run('difficulty')).match(/is (\w+)/) || [0, 'easy'])[1].toLowerCase(); await run('difficulty normal');
  await run(`${O}forceload add ${X - 70} ${Z - 40} ${X + 70} ${Z + 40}`); await sleep(1500);
  await run(`${O}fill ${X - 60} ${Y} ${Z - 30} ${X + 60} ${Y} ${Z + 30} minecraft:stone`);
  for (let y = Y + 1; y <= Y + 16; y += 8) await run(`${O}fill ${X - 60} ${y} ${Z - 30} ${X + 60} ${y + 7} ${Z + 30} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..80]`);
  await run(`${O}summon minecraft:marker ${X + 0.5} ${Y + 1} ${Z + 0.5} {Tags:["bm.zone_m","bm.t427"]}`);
  const at = async (x, y, z, yaw = 0, pitch = 0) => { await run(`${O}tp TestRat ${x} ${y} ${z} ${yaw} ${pitch}`);
    await wait(2000, async () => A.pos && Math.abs(A.pos.x - x) < 0.05 && Math.abs(A.pos.z - z) < 0.05); await sleep(300); };
  const pick = async () => { await run('item replace entity TestRat hotbar.0 with minecraft:netherite_pickaxe[enchantments={"minecraft:efficiency":5}]'); A.slot(0); await sleep(200); };

  // ================================================================== players
  console.log('---- players');
  await run(`${O}fill ${X + 3} ${Y + 1} ${Z - 2} ${X + 3} ${Y + 3} ${Z + 2} minecraft:oak_planks`);       // (a wall, inside)
  await at(X + 1.5, Y + 1, Z + 0.5, -90); await pick();
  ok('inside, on a floor the datapack doesn\'t know (still Survival)', /data: 0\b/.test(await run('data get entity TestRat playerGameType')));
  A.bars.length = 0;
  await A.mine(X + 3, Y + 1, Z, 3500, 4); await sleep(600);
  ok('a wall block mined: it stays - "Protected ground"', await is(X + 3, Y + 1, Z, 'oak_planks') && A.bars.some(b => /Protected ground/.test(b)), A.bars.slice(-1).join(''));
  await run('item replace entity TestRat hotbar.1 with minecraft:cobblestone 8'); A.slot(1); await sleep(200);
  A.useOn(X + 1, Y, Z + 2, 1); await sleep(600);
  ok('a block placed: refused (none set down, none spent)', !(await is(X + 1, Y + 1, Z + 2, 'cobblestone')) && /Found 8/.test(await run('clear TestRat minecraft:cobblestone 0')));
  await run('item replace entity TestRat hotbar.2 with minecraft:water_bucket'); A.slot(2); await sleep(200);
  A.useOn(X + 1, Y, Z - 1, 1); await sleep(200); A.use(); await sleep(600);
  ok('a water bucket emptied: no water', !(await is(X + 1, Y + 1, Z - 1, 'water')) && !(await is(X + 1, Y + 1, Z + 0, 'water')));
  // (from just outside: a wall block 29 out, the player 32 out - the datapack's way in never reaches them)
  await run(`${O}setblock ${X + 29} ${Y + 1} ${Z} minecraft:oak_planks`);
  await at(X + 32.5, Y + 1, Z + 0.5, 90); await pick(); A.bars.length = 0;
  await A.mine(X + 29, Y + 1, Z, 3500, 5); await sleep(600);
  ok('the wall reached from outside the zone: it stays', await is(X + 29, Y + 1, Z, 'oak_planks'));
  await run(`${O}setblock ${X + 36} ${Y + 1} ${Z} minecraft:oak_planks`);
  await at(X + 32.5, Y + 1, Z + 0.5, -90); // (26.4 holds a dig to the block's real break time: planks take ~3 s with a pickaxe, so dig that long, facing it)
  await A.mine(X + 36, Y + 1, Z, 3500, 4); await sleep(600);
  ok('...a block outside it: mined as ever', !(await is(X + 36, Y + 1, Z, 'oak_planks')));
  await run('gamemode creative TestRat'); await at(X + 1.5, Y + 1, Z + 0.5, -90); await sleep(300);
  await A.mine(X + 3, Y + 3, Z + 2, 100, 4); await sleep(600);
  ok('...in Creative (an operator building): mined', !(await is(X + 3, Y + 3, Z + 2, 'oak_planks')));
  await run('gamemode survival TestRat'); await run('clear TestRat');

  // ================================================================== mobs and blasts
  console.log('---- mobs and blasts');
  await at(X - 20.5, Y + 1, Z + 0.5, 0);
  const wall = async (x) => { await run(`${O}fill ${x} ${Y + 1} ${Z + 6} ${x + 4} ${Y + 3} ${Z + 6} minecraft:oak_planks`); };
  const left = async (x) => { let n = 0; for (let dx = 0; dx <= 4; dx++) for (let dy = 1; dy <= 3; dy++) if (await is(x + dx, Y + dy, Z + 6, 'oak_planks')) n++; return n; };
  await wall(X - 2); await run(`${O}summon minecraft:item_frame ${X} ${Y + 2} ${Z + 5} {Facing:2b,Tags:["bm.t427","bm.t427f"],Item:{id:"minecraft:diamond",count:1}}`);
  await sleep(500); const fr0 = await cnt('@e[type=minecraft:item_frame,tag=bm.t427f]');
  await wall(X + 44);
  await run(`${O}summon minecraft:creeper ${X + 0.5} ${Y + 1} ${Z + 5.5} {Fuse:0s,ignited:1b,Tags:["bm.t427"]}`);
  await run(`${O}summon minecraft:creeper ${X + 46.5} ${Y + 1} ${Z + 5.5} {Fuse:0s,ignited:1b,Tags:["bm.t427"]}`);
  await sleep(2500);
  const inZ = await left(X - 2), outZ = await left(X + 44);
  ok('a creeper at the wall: it stands, every block (out of the zone, the same wall is blown open)', inZ === 15 && outZ < 15, `in ${inZ}/15, out ${outZ}/15`);
  ok('...and its item frame too', fr0 === 1 && (await cnt('@e[type=minecraft:item_frame,tag=bm.t427f]')) === 1, `before ${fr0}`);
  const floorIn = await is(X, Y, Z + 5, 'stone');
  ok('...the floor under the blast: whole', floorIn);
  await run(`${O}summon minecraft:tnt ${X + 0.5} ${Y + 1} ${Z + 5.5} {fuse:0s}`); await sleep(2000);
  ok('TNT at the wall: it stands', (await left(X - 2)) === 15);
  // (fire against the wall, in and out of the zone)
  await run(`${O}fill ${X - 2} ${Y + 1} ${Z + 7} ${X + 2} ${Y + 1} ${Z + 7} minecraft:fire`); await run(`${O}fill ${X + 44} ${Y + 1} ${Z + 5} ${X + 48} ${Y + 1} ${Z + 5} minecraft:air`);
  await wall(X + 44); await run(`${O}fill ${X + 44} ${Y + 1} ${Z + 7} ${X + 48} ${Y + 1} ${Z + 7} minecraft:fire`);
  await run(`${O}fill ${X - 2} ${Y} ${Z + 7} ${X + 2} ${Y} ${Z + 7} minecraft:netherrack`); await run(`${O}fill ${X + 44} ${Y} ${Z + 7} ${X + 48} ${Y} ${Z + 7} minecraft:netherrack`);
  await run(`${O}fill ${X - 2} ${Y + 1} ${Z + 7} ${X + 2} ${Y + 1} ${Z + 7} minecraft:fire`); await run(`${O}fill ${X + 44} ${Y + 1} ${Z + 7} ${X + 48} ${Y + 1} ${Z + 7} minecraft:fire`);
  await at(X + 21.5, Y + 1, Z + 0.5, 0);
  const burnt = await wait(60000, async () => (await left(X + 44)) < 15, 1000);
  ok('fire against the wall: none of it burns away (out of the zone, the same planks burn)', burnt && (await left(X - 2)) === 15, `in ${await left(X - 2)}/15, out ${await left(X + 44)}/15`);

  await run(`${O}fill ${X - 60} ${Y + 1} ${Z - 30} ${X + 60} ${Y + 8} ${Z + 30} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..80]`);
  await run(`difficulty ${diff}`); await run('clear TestRat'); await run('effect clear TestRat');
  await run(`${O}forceload remove ${X - 70} ${Z - 40} ${X + 70} ${Z + 40}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
