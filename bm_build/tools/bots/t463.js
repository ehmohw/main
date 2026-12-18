// 3.4o: THE WHEEL, THE HONOURS, THE CASES AND THE LOOKS, KEPT BY THE COMPANION (phase179 + body/Wheel, modhonours + body/Honours,
// modcases + body/Cases, modlooks + body/Looks), as a regular (non-op) player. The modded server only (3.4r: the Companion is
// required, the pack's own way is gone):
//  WHEEL    Emma's Ribbon in the off hand and the wheel used: on it. Carrying the wheel, you carry bm.pwc and bm.pw_emma (her
//           follow rules read those); the wheel dropped (Q): both gone; picked back up: back.
//  HONOURS  Emma called; her owner's honour set (rcon, the stage: bm.hn_emma 2): she takes it (bm.hnap 2) and her health grows;
//           (the Tide's Haste) a faint timer of 120 s with Swift Return I comes down to 80, with II to 45.
//  REGALIA  a Champion's piece (bm.chp, worn on bone tag bm.t463b) rides its bone: moved onto it, its transformation copied; the
//           bone gone: the piece gone.
//  CASES    a figurine set turning (bm.dcmspin, an item display) turns ~3 degrees a tick; an item on the cushion (bm.dcspin) steps
//           a sixth of a turn a second (bm.dca, its left_rotation).
//  LOOKS    Emma's rare aura: with bm.au_emma on you, her particles come (counted off the wire); without it, none of hers.
// Run: BM_PORT=25566 BM_RCON=25576 node t463.js.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const sc = async (who, o) => +(((await run(`${O}scoreboard players get ${who} ${o}`)).match(/has (-?\d+)/) || [0, NaN])[1]);
  const num = async (c) => +(((await run(`${O}${c}`)).match(/(?:data:| is) (-?[\d.]+)/) || [0, NaN])[1]);
  const X = 18020, Y = 100, Z = 16040;
  const EM = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]';
  const modded = /has 1/.test(await run('scoreboard players get #present bm.mod'));
  if (!modded) { console.log('FAIL the Companion is required (3.4r: the pack\'s own way is gone) - run on the modded server: BM_PORT=25566 BM_RCON=25576'); process.exit(1); }
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  let parts = 0; A.on('packet', (d, m) => { if (m.name === 'world_particles') parts++; });
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('weather clear'); await run('time set 6000');
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await run(`${O}fill ${X - 12} ${Y} ${Z - 12} ${X + 12} ${Y} ${Z + 12} minecraft:sandstone`); await run(`${O}fill ${X - 12} ${Y + 1} ${Z - 12} ${X + 12} ${Y + 8} ${Z + 12} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run('kill @e[type=minecraft:cat,tag=bm.emmapet]');
  await run('clear TestRat'); await run('effect clear TestRat'); await sleep(2000);
  for (let i = 0; i < 40; i++) await run(`tag TestRat remove bm.arw${i}`);
  await run('tag TestRat remove bm.au_emma'); await run('scoreboard players set TestRat bm.emcd 0');
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(800);
  const SW = ['#nowheel', '#nohonour', '#nocase', '#nolooks'];
  for (const f of SW) await run(`scoreboard players reset ${f} bm.mod`);
  const pw0 = await sc('TestRat', 'bm.pid');

  for (const mode of ['mod']) {
    const tag = `[${mode}] `;
    if (mode === 'pack' && modded) for (const f of SW) await run(`scoreboard players set ${f} bm.mod 1`);
    await sleep(400);
    if (modded) ok(tag + (mode === 'mod' ? 'the Companion keeps them (#wheel #honours #cases #looks 1)' : 'the pack keeps them (none of them 1)'),
       (await Promise.all(['#wheel', '#honours', '#cases', '#looks'].map(h => sc(h, 'bm.mod')))).every(v => mode === 'mod' ? v === 1 : v !== 1));

    // ================================================================ WHEEL
    await run('clear TestRat'); await run('scoreboard players set TestRat bm.pw0 0');
    await run('loot replace entity TestRat hotbar.0 loot bm:items/pwheel'); await run('loot replace entity TestRat weapon.offhand loot bm:items/emma_ribbon');
    A.slot(0); await sleep(500); await A.useWait(1500);
    ok(tag + 'Emma\'s Ribbon in the off hand + the wheel used: she\'s on it', (await sc('TestRat', 'bm.pw0')) === 1);
    ok(tag + 'carrying the wheel: bm.pwc and bm.pw_emma on you', await wait(2500, async () => (await cnt('@a[name=TestRat,tag=bm.pwc,tag=bm.pw_emma]')) === 1));
    await run('clear TestRat *[minecraft:custom_data~{bm:"pwheel"}]');
    ok(tag + 'the wheel gone from you: both tags gone', await wait(2500, async () => (await cnt('@a[name=TestRat,tag=bm.pwc]')) === 0 && (await cnt('@a[name=TestRat,tag=bm.pw_emma]')) === 0));
    await run('loot replace entity TestRat hotbar.0 loot bm:items/pwheel');
    ok(tag + '...back in your pocket: both back', await wait(2500, async () => (await cnt('@a[name=TestRat,tag=bm.pwc,tag=bm.pw_emma]')) === 1));
    await run('clear TestRat'); await run('scoreboard players set TestRat bm.pw0 0');
    ok(tag + 'off the wheel (bm.pw0 0): bm.pw_emma gone', await wait(2500, async () => (await cnt('@a[name=TestRat,tag=bm.pw_emma]')) === 0));

    // ================================================================ HONOURS
    await run('kill @e[type=minecraft:cat,tag=bm.emmapet]'); await sleep(800); await run('scoreboard players set TestRat bm.emcd 0');
    await run('scoreboard players set TestRat bm.hn_emma 0');
    await run('loot replace entity TestRat hotbar.1 loot bm:items/emma_ribbon'); A.slot(1); await sleep(300); A.use(); await sleep(400); A.release();
    ok(tag + 'Emma called with her ribbon', await wait(5000, async () => (await cnt(EM)) === 1));
    await wait(3000, async () => (await sc(EM, 'bm.hnap')) === 0);
    const mh0 = await num(`attribute ${EM} minecraft:max_health get`);
    await run('scoreboard players set TestRat bm.hn_emma 2');
    ok(tag + 'her honour raised (bm.hn_emma 2): she takes it (bm.hnap 2)', await wait(3000, async () => (await sc(EM, 'bm.hnap')) === 2), `hnap ${await sc(EM, 'bm.hnap')}`);
    const mh1 = await num(`attribute ${EM} minecraft:max_health get`);
    ok(tag + '...her health grows with it', mh1 > mh0, `${mh0} -> ${mh1}`);
    await run('scoreboard players set TestRat bm.hn_emma 0');
    ok(tag + '...set back: back to her own', await wait(3000, async () => (await sc(EM, 'bm.hnap')) === 0 && (await num(`attribute ${EM} minecraft:max_health get`)) === mh0));
    await run('scoreboard players set TestRat bm.fret 1'); await run('scoreboard players set TestRat bm.cpcd 120');
    ok(tag + 'the Tide\'s Haste I: a 120 s faint comes down to 80', await wait(2500, async () => { const v = await sc('TestRat', 'bm.cpcd'); return v <= 80 && v >= 78; }), `${await sc('TestRat', 'bm.cpcd')}`);
    await run('scoreboard players set TestRat bm.fret 2'); await run('scoreboard players set TestRat bm.cpcd 120');
    ok(tag + '...II: to 45', await wait(2500, async () => { const v = await sc('TestRat', 'bm.cpcd'); return v <= 45 && v >= 43; }), `${await sc('TestRat', 'bm.cpcd')}`);
    await run('scoreboard players set TestRat bm.fret 0'); await run('scoreboard players set TestRat bm.cpcd 0');

    // ================================================================ REGALIA
    await run(`${O}summon minecraft:item_display ${X + 3.5} ${Y + 1.5} ${Z + 3.5} {Tags:["bm.t463b","bm.t463"],Rotation:[90f,0f],transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0.3f,0f],scale:[1f,1f,1f]},item:{id:"minecraft:stone",count:1}}`);
    // (a piece no Champion keeps is swept within a second (the pack's own rule, and the Companion's): set down again if it is)
    const PC = '@e[type=minecraft:item_display,tag=bm.chp,tag=bm.t463,limit=1]', BN = '@e[type=minecraft:item_display,tag=bm.t463b,limit=1]';
    const piece = async () => { if (!(await cnt(PC))) { await run(`${O}summon minecraft:item_display ${X + 6.5} ${Y + 1.5} ${Z + 3.5} {Tags:["bm.chp","bm.t463"],item:{id:"minecraft:gold_nugget",count:1,components:{"minecraft:custom_data":{a:"bm.t463b"}}}}`); await sleep(150); } };
    await piece();
    ok(tag + 'a Champion\'s piece rides its bone: on it, facing its way', await wait(3000, async () => (await piece(), await num(`data get entity ${PC} Pos[0]`)) === X + 3.5 && (await num(`data get entity ${PC} Rotation[0]`)) === 90),
       `${await num(`data get entity ${PC} Pos[0]`)} ${await num(`data get entity ${PC} Rotation[0]`)}`);
    ok(tag + '...its transformation copied from the bone', await wait(3000, async () => (await piece(), Math.abs((await num(`data get entity ${PC} transformation.translation[1]`)) - 0.3) < 0.01)));
    await run(`${O}tp ${BN} ${X + 2.5} ${Y + 1.5} ${Z + 1.5}`); await run(`${O}data merge entity ${BN} {transformation:{translation:[0f,0.7f,0f]}}`);
    ok(tag + '...the bone moved and posed: the piece keeps up', await wait(3000, async () => (await piece(), await num(`data get entity ${PC} Pos[2]`)) === Z + 1.5 && Math.abs((await num(`data get entity ${PC} transformation.translation[1]`)) - 0.7) < 0.01));
    await piece(); await run(`${O}kill ${BN}`);
    ok(tag + '...the bone gone: the piece gone', await wait(2000, async () => (await cnt(PC)) === 0));

    // ================================================================ CASES
    await run(`${O}summon minecraft:item_display ${X - 3.5} ${Y + 1.5} ${Z + 3.5} {Tags:["bm.dcmspin","bm.t463"],Rotation:[0f,0f],item:{id:"minecraft:emerald",count:1}}`);
    const FG = '@e[type=minecraft:item_display,tag=bm.dcmspin,tag=bm.t463,limit=1]';
    const y0 = await num(`data get entity ${FG} Rotation[0]`); await sleep(1000); const y1 = await num(`data get entity ${FG} Rotation[0]`);
    const turned = ((y1 - y0) % 360 + 360) % 360;
    ok(tag + 'a turning figurine: ~3 degrees a tick (about 60 in a second)', turned > 35 && turned < 80, `${y0} -> ${y1} (${turned})`);
    await run(`${O}summon minecraft:item_display ${X - 5.5} ${Y + 1.5} ${Z + 3.5} {Tags:["bm.dcspin","bm.t463"],item:{id:"minecraft:diamond",count:1}}`);
    const IT = '@e[type=minecraft:item_display,tag=bm.dcspin,tag=bm.t463,limit=1]';
    const a0 = await sc(IT, 'bm.dca');
    ok(tag + 'an item on a turning cushion: a step a second', await wait(2600, async () => { const a = await sc(IT, 'bm.dca'); return !Number.isNaN(a) && a !== a0; }), `${a0} -> ${await sc(IT, 'bm.dca')}`);
    const st = await sc(IT, 'bm.dca');
    const want = [[0, 0, 0, 1], [0, 0.5, 0, 0.866], [0, 0.866, 0, 0.5], [0, 1, 0, 0], [0, 0.866, 0, -0.5], [0, 0.5, 0, -0.866]][st];
    const q = [];
    for (let i = 0; i < 4; i++) q.push(await num(`data get entity ${IT} transformation.left_rotation[${i}]`));
    ok(tag + '...its turn the step\'s own (left_rotation)', want && q.every((v, i) => Math.abs(v - want[i]) < 0.01), `step ${st}: ${q.join(',')}`);
    await run(`${O}kill @e[tag=bm.t463]`);

    // ================================================================ LOOKS
    await run(`${O}tp ${EM} ${X + 2.5} ${Y + 1} ${Z + 0.5}`); await run(`${O}data modify entity ${EM} Sitting set value 1b`);
    await run('tag TestRat remove bm.au_emma'); await sleep(1500);
    parts = 0; await sleep(3000); const off = parts;
    await run('tag TestRat add bm.au_emma'); await sleep(500);
    parts = 0; await sleep(3000); const on = parts;
    ok(tag + 'Emma\'s rare aura: her particles with bm.au_emma on you, far fewer without', on > off + 20, `with ${on}, without ${off}`);
    await run('tag TestRat remove bm.au_emma');
    await run('kill @e[type=minecraft:cat,tag=bm.emmapet]');
  }
  for (const f of SW) await run(`scoreboard players reset ${f} bm.mod`);
  await run(`${O}kill @e[tag=bm.t463]`); await run('clear TestRat');
  await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  console.log(`\n${res.filter(x => x).length}/${res.length} passed`);
  process.exit(res.every(x => x) ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
