// 3.2l: THE LAST FOUR DEATHS, as a regular (non-op) player (phase285) - the Blood Moon Monstrosity and the Vorn's three die
// staged now. rcon sets the stage (a Blood Moon / an Invasion Night, the arena, a boss held still near death, a pillar to
// reach a flier from) and spawns the two Vorn bosses no item calls; the Monstrosity is called with the player's own
// Crimson War Horn and the Overseer with the Overcharged Beacon. Each: armed when seen (its bar its true health and true
// max), the player's own sword starts its death (frozen, the bar gone), it plays out - and it falls as the player's kill.
//   THE MONSTROSITY  its heart beats slower (the player hears it); the Crimson Herald is thrown clear and fights on (unfrozen);
//                    its heart and a trophy (a player's kill only) on the ground; "Monster Hunter" earned
//   THE WARLORD      lifted off the ground by the recall beam, dropped; its loot; "Take Me to Your Leader" earned
//   THE ABDUCTOR     spirals down from the sky to crash, its saucer gone with it
//   THE OVERSEER     sinks as it comes apart; its saucer gone with it
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 150) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const num = async (cmd) => { const r = await run(cmd); const m = r.match(/has (-?\d+) \[/) || r.match(/(-?\d+(?:\.\d+)?)[dfbsL]?\s*$/); return m ? +m[1] : NaN; };
  const eidOf = async (sel) => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => ((+v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
    const e = Object.values(A.ents).find(e => e.objectUUID === u); return e ? e.entityId : null; };
  const use = async (slot) => { A.slot(slot); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(300); };
  const X = 19700, Y = 150, Z = 17000;
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true'); await run('effect give TestRat minecraft:regeneration 900 4 true'); await run('clear TestRat');
  await run('advancement revoke TestRat only bm:story/monstrosity'); await run('advancement revoke TestRat only bm:story/overseer');
  await run(`${O}forceload add ${X - 48} ${Z - 48} ${X + 48} ${Z + 48}`);
  await run(`${O}fill ${X - 40} ${Y} ${Z - 40} ${X + 40} ${Y} ${Z + 40} minecraft:grass_block`);
  for (let y = Y + 1; y <= Y + 48; y += 8) await run(`${O}fill ${X - 40} ${y} ${Z - 40} ${X + 40} ${Math.min(y + 7, Y + 48)} ${Z + 40} minecraft:air`);
  const clear = async () => { await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..70]`); await sleep(300); };
  await clear();
  const at = async (x, y, z, yaw = 0) => { await run(`${O}tp TestRat ${x} ${y} ${z} ${yaw} 0`); await sleep(500); };
  const tags = async (sel) => run(`${O}data get entity ${sel} Tags`);
  const setReal = async (sel, real) => { const b = await num(`${O}scoreboard players get ${sel} bm.cbuf`); await run(`${O}data modify entity ${sel} Health set value ${b + real}f`); };
  const bar = async (id, what) => num(`bossbar get ${id} ${what}`);
  const hidden = async (id) => /hidden/.test(await run(`bossbar get ${id} visible`));
  const items = async (iid) => cnt(`@e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..70,nbt={Item:{components:{"minecraft:custom_data":{bm:"${iid}"}}}}]`);
  const hit = async (sel) => {                    // (the player's own sword)
    await run(`${O}execute at TestRat run tp TestRat ~ ~ ~ facing entity ${sel} eyes`);
    await run('item replace entity TestRat hotbar.1 with minecraft:netherite_sword'); A.slot(1); await sleep(1300);
    const id = await eidOf(sel); if (id) A.attack(id); await sleep(250); return id; };
  const pillar = async (h) => { await run(`${O}fill ${X} ${Y + 1} ${Z} ${X} ${Y + h} ${Z} minecraft:stone`); await at(X + 0.5, Y + h + 1, Z + 0.5); };
  const unpillar = async (h) => run(`${O}fill ${X} ${Y + 1} ${Z} ${X} ${Y + h} ${Z} minecraft:air`);

  // =========================================================== THE MONSTROSITY (a Blood Moon; the player's horn)
  console.log('---- the Monstrosity');
  await run('scoreboard players set #forced bm.bm 1'); await run('time set midnight');
  ok('a Blood Moon is up', await wait(15000, async () => (await num('scoreboard players get #active bm.bm')) === 1, 500));
  await run('kill @e[type=minecraft:pillager,tag=bm.herald]'); await run('kill @e[type=minecraft:ravager,tag=bm.monstrosity]');     // (none left from an earlier run)
  await at(X + 0.5, Y + 1, Z + 0.5);
  await run('loot replace entity TestRat hotbar.0 loot bm:items/sum_monstrosity'); await sleep(300); A.chats.length = 0; A.titles.length = 0;
  await use(0);
  const MON = '@e[type=minecraft:ravager,tag=bm.monstrosity,limit=1]', HER = '@e[type=minecraft:pillager,tag=bm.herald,limit=1]';
  ok('the horn blown: the Monstrosity answers, the Herald on its back', await wait(3000, async () => (await cnt(MON)) === 1) &&
     await wait(4000, async () => /count: 1|passed/i.test(await run(`${O}execute as ${HER} on vehicle if entity @s[tag=bm.monstrosity]`))),
     `mon ${await cnt(MON)} herald ${await cnt(HER)} | ${A.chats.slice(-2).join(' / ')} | ${A.titles.slice(-2).join(' / ')}`);
  ok('...armed once seen', await wait(3000, async () => /bm\.carm/.test(await tags(MON))));
  await wait(4000, async () => !(await hidden('bm:monst')));
  const mv = await bar('bm:monst', 'value'), mmx = await bar('bm:monst', 'max');
  ok('...its bar reads its true health (no buffer)', mv > 0 && mv <= mmx && mmx < 1000, `${mv}/${mmx}`);
  // (the stage: held still near death, the player beside it)
  await run(`${O}data merge entity ${MON} {NoAI:1b}`); await run(`${O}tp ${MON} ${X + 0.5} ${Y + 1} ${Z + 4.5}`);
  await setReal(MON, 1); await at(X + 0.5, Y + 1, Z + 1.5);
  A.sounds.length = 0;
  const id1 = await hit(MON);
  ok('the player\'s blow: its death begins (frozen)', await wait(1500, async () => /bm\.cdie/.test(await tags(MON)), 100) && /bm\.cfrz/.test(await tags(MON)), `eid ${id1}`);
  ok('...its bar gone', await wait(1500, async () => hidden('bm:monst')));
  ok('...the Crimson Herald is thrown clear - and fights on (not frozen)', await wait(1500, async () =>
     (await cnt(HER)) === 1 && !/count: 1/i.test(await run(`${O}execute as ${HER} on vehicle`)) && !/1b/.test(await run(`${O}data get entity ${HER} NoAI`))));
  await sleep(2200);
  ok('...its heart slowing: the player hears it beat', A.sounds.filter(s => /warden\.heartbeat/.test(s.name)).length >= 2, A.sounds.map(s => s.name).filter(n => /heart/.test(n)).length + ' beats');
  ok('...still there, two seconds on', (await cnt(MON)) === 1);
  ok('...then it falls', await wait(6000, async () => (await cnt(MON)) === 0));
  ok('...as the player\'s kill: its Ravenous Heart and a trophy on the ground', await wait(2500, async () => (await items('ravenous_heart')) > 0 && (await items('trophy')) > 0));
  ok('..."Monster Hunter" earned', /passed|count: 1/i.test(await run('execute if entity @a[name=TestRat,advancements={bm:story/monstrosity=true}]')));
  ok('...the Herald still standing', (await cnt(HER)) === 1);
  await clear();
  await run('scoreboard players set #forced bm.bm 0'); await run('function bm:bloodmoon/end');

  // =========================================================== THE VORN (an Invasion Night)
  // (a real Invasion Night, as an admin sets one - not a Blood Moon day; the night's own boss already down (#iboss), so none lands here)
  await run('time set 13000'); await sleep(2500); await run('scoreboard players set #bday bm.bm 0'); await run('function bm:admin/invasion_now'); await run('time add 4000');   // (time set would start a new day count: the admin's night re-rolled)
  ok('an Invasion Night is on', await wait(15000, async () => /has 1/.test(await run('scoreboard players get #inv bm.bm')), 500));
  await run('scoreboard players set #iboss bm.bm 1');
  await run(`${O}kill @e[tag=bm.vorn,tag=!bm.vboss,x=${X},y=${Y},z=${Z},distance=..80]`);
  const K = {
    warlord: { sel: '@e[type=minecraft:husk,tag=bm.vb_warlord,limit=1]', max: 400, y: 1, h: 0 },
    abductor: { sel: '@e[type=minecraft:phantom,tag=bm.vb_abductor,limit=1]', max: 320, y: 8, h: 7, ufo: 'bm:ufo3d' },
    overseer: { sel: '@e[type=minecraft:phantom,tag=bm.vb_overseer,limit=1]', max: 824, y: 10, h: 9, beacon: true, ufo: 'bm:ufo3d_red' },
  };
  for (const [b, k] of Object.entries(K).filter(([b]) => !process.env.ONLY || process.env.ONLY.split(',').includes(b))) {
    console.log(`---- the ${b}`);
    await at(X + 0.5, Y + 1, Z + 0.5);
    if (k.beacon) {
      await run('loot replace entity TestRat hotbar.0 loot bm:items/overcharged_beacon'); await sleep(300);
      A.chats.length = 0; A.titles.length = 0;
      await use(0);
      ok('[overseer] the Overcharged Beacon lit: the Overseer answers', await wait(10000, async () => (await cnt(k.sel)) === 1, 300), A.chats.slice(-2).join(' / ') + ' | ' + A.titles.slice(-2).join(' / ') + ' | ' + await run('scoreboard players get #vfell bm.cfg'));
    } else {
      await run(`${O}execute positioned ${X + 0.5} ${Y + 1} ${Z + 8.5} run function bm:p32/boss/${b}`);
      await wait(3000, async () => (await cnt(k.sel)) === 1);
    }
    ok(`[${b}] armed once seen`, await wait(3000, async () => /bm\.carm/.test(await tags(k.sel))));
    await sleep(1200);
    const v = await bar(`bm:${b}`, 'value'), mx = await bar(`bm:${b}`, 'max');
    ok(`[${b}] its bar: its true health and its true max (no buffer)`, mx === k.max && v > 0 && v <= mx && !(await hidden(`bm:${b}`)), `${v}/${mx}`);
    // (the stage: held still near death; for a flier, a pillar to reach it from)
    await run(`${O}data merge entity ${k.sel} {NoAI:1b}`);
    if (k.h) await pillar(k.h);
    await run(`${O}tp ${k.sel} ${X + 0.5} ${Y + k.y} ${Z + 4}`);
    await setReal(k.sel, 1); await sleep(300);
    const y0 = await num(`${O}data get entity ${k.sel} Pos[1]`);
    const id = await hit(k.sel);
    ok(`[${b}] the player's blow: its death begins (frozen)`, await wait(1500, async () => /bm\.cdie/.test(await tags(k.sel)), 100) && /bm\.cfrz/.test(await tags(k.sel)), `eid ${id}`);
    ok(`[${b}] ...its bar gone (and stays gone)`, await wait(1500, async () => hidden(`bm:${b}`)) && (await sleep(1200), await hidden(`bm:${b}`)));
    if (k.h) await unpillar(k.h);
    if (b === 'warlord') {
      ok('[warlord] ...the recall beam lifts him off the ground', await wait(3000, async () => (await num(`${O}data get entity ${k.sel} Pos[1]`)) > y0 + 2.5, 100),
         `y ${await num(`${O}data get entity ${k.sel} Pos[1]`)}`);
      ok('[warlord] ...and drops him', await wait(2500, async () => Math.abs((await num(`${O}data get entity ${k.sel} Pos[1]`)) - y0) < 0.3, 100));
    } else if (b === 'abductor') {
      ok('[abductor] ...it spirals down out of the sky', await wait(4500, async () => (await num(`${O}data get entity ${k.sel} Pos[1]`)) < y0 - 4, 150),
         `y ${y0} -> ${await num(`${O}data get entity ${k.sel} Pos[1]`)}`);
    } else {
      ok('[overseer] ...it sinks as it comes apart', await wait(5000, async () => (await num(`${O}data get entity ${k.sel} Pos[1]`)) < y0 - 3, 150),
         `y ${y0} -> ${await num(`${O}data get entity ${k.sel} Pos[1]`)}`);
    }
    ok(`[${b}] ...then it falls`, await wait(7000, async () => (await cnt(k.sel)) === 0));
    ok(`[${b}] ...as the player's kill: its loot on the ground`, await wait(2500, async () => (await items('power_cell')) + (await items('gravitic_core')) > 0));
    if (k.h) ok(`[${b}] ...its saucer gone with it`, await wait(2000, async () => (await cnt(`@e[type=minecraft:item_display,tag=bm.vdisp,tag=!bm.vufo,x=${X},y=${Y},z=${Z},distance=..70,nbt={item:{components:{"minecraft:item_model":"${k.ufo}"}}}]`)) === 0));
    ok(`[${b}] ..."Take Me to Your Leader" earned`, /passed|count: 1/i.test(await run('execute if entity @a[name=TestRat,advancements={bm:story/overseer=true}]')));
    await run('advancement revoke TestRat only bm:story/overseer');
    await clear();
  }
  await run('function bm:admin/invasion_stop'); await run('time set day'); await run('clear TestRat');
  await run(`${O}kill @e[type=minecraft:marker,tag=bm.becon]`);
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`); process.exit(f ? 1 : 0);
})();
