// 2.99a: THE REX MOUNTS and THE MOUNTS PAGE (phase249) as a regular (non-op) player. rcon sets the stage (a flat yard, a test
// husk, a lava pool in the Nether, the items in hand); the bot plays:
//   rex      the Atomic Whistle used: the rex comes (23 parts, sat); right-clicked: on its back; forward: it walks, sprint: it
//            runs; the whistle used looking ahead and down at a husk: breath_0 (the plates charge), the beam - the husk is hurt;
//            sneak: off its back (it sits); sneak + use: home (host and rig gone)
//   egg      a Rex Egg dropped (Q) into Nether lava: it floats and counts; its 60 s run out (rcon moves the count to the end):
//            it bursts - the whistle is the thrower's, "THE ATOMIC REX HATCHES"
//   wheel    the whistle in the off hand, the Partner Wheel used: it goes on; the wheel's Mounts button: the Mounts page; "Call
//            your Atomic Rex": it comes - and stays out with the whistle only on the wheel; "Send ... home"; "Take it back off"
//   skiff    a Vorn Skiff Key onto the Mounts page the same way; "Call your Vorn Skiff": its ghast and hull appear, you aboard;
//            the wheel used aboard fires its laser; off it, left parked, it folds away and the page offers the call again
//   node t321.js [egg|skiff]   (3.4p: the rex and wheel sections retired - the rex is a follower since 3.1: t397)
const { bot, rcon, sleep } = require('./lib_resp');
const ONLY = process.argv[2];
const on = (s) => !ONLY || ONLY === s;
const O = 'execute in minecraft:overworld run ', N = 'execute in minecraft:the_nether run ';
const YX = 18600, YY = 100, YZ = 16000;                 // the yard (overworld) and the pool (the Nether)
const HOST = '@e[type=minecraft:horse,tag=bm.rxh';

(async () => {
  const res = [];
  const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const sc = async (who, o, D = '') => +((await run(`${D}scoreboard players get ${who} ${o}`)).match(/has (-?\d+)/) || [0, -99])[1];
  const has = async (iid) => +(((await run(`clear TestRat *[minecraft:custom_data~{bm:"${iid}"}] 0`)).match(/Found (\d+)/) || [0, 0])[1]);
  const cnt = async (D, sel) => { const m = (await run(`${D}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const pos = async (D, sel) => { const m = (await run(`${D}data get entity ${sel} Pos`)).match(/\[(-?[\d.]+)d?, (-?[\d.]+)d?, (-?[\d.]+)d?\]/); return m ? m.slice(1).map(Number) : null; };
  const num = async (D, cmd) => +(((await run(D + cmd)).match(/(-?[\d.]+)[fdb]?$/) || [0, NaN])[1]);
  const at = async (D, x, y, z, yaw = 0, pitch = 0) => { await run(`${D}tp TestRat ${x} ${y} ${z} ${yaw} ${pitch}`);
    await wait(4000, async () => A.pos && Math.abs(A.pos.x - x) < 0.2 && Math.abs(A.pos.z - z) < 0.2, 100); await sleep(400); };
  const uuidOf = async (D, sel) => { const m = (await run(`${D}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };
  const entOf = async (D, sel) => { const u = await uuidOf(D, sel); return Object.values(A.ents).find(e => e.objectUUID === u); };
  const riding = async (tag) => /passed/i.test(await run(`execute as TestRat on vehicle if entity @s[tag=${tag}]`));
  const useItem = async (ms = 350) => { A.use(); await sleep(ms); A.release(); };
  const yard = async () => {
    // (the yard's chunks held first: the bot may come in far off, and a fill in a chunk nobody has loaded fails - "not loaded")
    await run(`${O}forceload add ${YX - 16} ${YZ - 16} ${YX + 16} ${YZ + 20}`); await sleep(2000);
    await run(`${O}fill ${YX - 16} ${YY} ${YZ - 16} ${YX + 16} ${YY + 12} ${YZ + 20} minecraft:air`);
    await run(`${O}fill ${YX - 16} ${YY - 1} ${YZ - 16} ${YX + 16} ${YY - 1} ${YZ + 20} minecraft:stone`);
    await run(`${O}kill @e[type=!minecraft:player,distance=..40,x=${YX},y=${YY},z=${YZ}]`);
  };
  const mine = (k) => `${HOST},tag=bm.rx${k === 'atomic' ? 'a' : 'm'},distance=..40,x=${YX},y=${YY},z=${YZ}]`;
  const parts = async () => cnt(O, `@e[type=minecraft:item_display,tag=bm.rxp,distance=..40,x=${YX},y=${YY},z=${YZ}]`);

  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('function bm:admin/rex/home');
  await run('effect give TestRat minecraft:resistance infinite 4 true'); await run('effect give TestRat minecraft:fire_resistance infinite 0 true');
  await run('scoreboard players reset TestRat bm.rxrc'); await run('scoreboard players reset TestRat bm.rxcb');
  await run('time set day'); await run('weather clear');

  // (3.4p: the rex section is gone - since 3.1 the Atomic Rex is a follower (phase272); t397 covers its whistle, riding and powers)
  if (on('egg')) {
    await run('clear TestRat'); await run('tag TestRat remove bm.rxhatch'); await run('advancement revoke TestRat only bm:story/rex_atomic');
    // (the pool's chunks held first, as the yard's: it used to pass only on a stray force-load left from an older run)
    await run(`${N}forceload add ${YX - 6} ${YZ - 6} ${YX + 10} ${YZ + 6}`); await sleep(2000);
    await run(`${N}fill ${YX - 6} ${YY} ${YZ - 6} ${YX + 10} ${YY + 6} ${YZ + 6} minecraft:air`);
    await run(`${N}fill ${YX - 6} ${YY - 2} ${YZ - 6} ${YX + 10} ${YY - 1} ${YZ + 6} minecraft:obsidian`);
    await run(`${N}fill ${YX + 2} ${YY - 1} ${YZ - 2} ${YX + 6} ${YY - 1} ${YZ + 3} minecraft:lava`);
    await at(N, YX + 0.5, YY, YZ + 0.5, -90, 20); await run(`${N}kill @e[type=minecraft:item,distance=..16,x=${YX},y=${YY},z=${YZ}]`);
    await run('loot replace entity TestRat hotbar.0 loot bm:items/rex_egg'); A.slot(0); await sleep(400);
    A.drop(); await sleep(2500);
    const EGG = `@e[type=minecraft:item,distance=..12,x=${YX},y=${YY},z=${YZ}]`, EGG1 = EGG.slice(0, -1) + ',limit=1]';
    ok('the egg dropped (Q) into Nether lava: it floats there, counting', await wait(5000, async () => (await sc(EGG1, 'bm.rxl', N)) >= 1) &&
       /passed/i.test(await run(`${N}execute at ${EGG1} if block ~ ~ ~ minecraft:lava`) + (await run(`${N}execute at ${EGG1} if block ~ ~-0.3 ~ minecraft:lava`))),
       String(await sc(EGG1, 'bm.rxl', N)));
    await run(`${N}execute as ${EGG} if items entity @s contents *[minecraft:custom_data~{bm:"rex_egg"}] run scoreboard players set @s bm.rxl 58`);
    A.titles.length = 0;
    ok('...its time run out: it bursts - the whistle is yours', await wait(5000, async () => (await has('atomic_whistle')) === 1));
    ok('..."THE ATOMIC REX HATCHES", tagged, the advancement', A.titles.some(t => /ATOMIC REX HATCHES/.test(t)) &&
       /passed/i.test(await run('execute if entity @a[name=TestRat,tag=bm.rxhatch]')) && /passed|true/i.test(await run('execute if entity @a[name=TestRat,advancements={bm:story/rex_atomic=true}]')),
       A.titles.join(' / '));
    await run(`${N}fill ${YX + 1} ${YY - 1} ${YZ - 2} ${YX + 5} ${YY - 1} ${YZ + 3} minecraft:obsidian`);
  }

  // (the wheel: open it, its Mounts button, a button on the Mounts page)
  const openWheel = async () => { A.slot(1); await sleep(200); return A.useWait(1500); };
  const mounts = async () => { if (!(await openWheel())) return false; await A.press(/Rat Pack/); await sleep(300); const b = await A.press(/Mounts/); return !!(b && b.next); };   // (3.3: the Mounts page is the Rat Pack's: « Rat Pack, Mounts ›)

  // (3.4p: the wheel section is gone - the whistle goes on the Rat Pack as every follower's item does: t397's shared list)
  if (on('skiff')) {
    await yard(); await at(O, YX + 0.5, YY, YZ + 0.5, 0, 0); await run('clear TestRat');
    await run('scoreboard players reset TestRat bm.pwsk');
    await run('loot replace entity TestRat hotbar.1 loot bm:items/pwheel');
    await run('loot replace entity TestRat weapon.offhand loot bm:items/skiff_key'); await sleep(300);
    await openWheel(); await sleep(500);
    ok('a Vorn Skiff Key in the off hand, the wheel used: on the Mounts page', (await sc('TestRat', 'bm.pwsk')) === 1 && (await has('skiff_key')) === 0);
    ok('...the page: "Call your Vorn Skiff"', await mounts() && A.buttons().some(b => /Call your Vorn Skiff/.test(b.label)), A.buttons().map(b => b.label).join(' | '));
    await A.press(/Call your Vorn Skiff/); await sleep(1200);
    const SK = `@e[type=minecraft:happy_ghast,tag=bm.skiff,distance=..20,x=${YX},y=${YY},z=${YZ}]`;
    ok('...pressed: the skiff comes - its ghast and its hull - and you are aboard', (await cnt(O, SK)) === 1 &&
       (await cnt(O, `@e[type=minecraft:item_display,tag=bm.skdisp,distance=..20,x=${YX},y=${YY},z=${YZ}]`)) === 1 && await riding('bm.skiff'));
    A.ride(0, 0, {}); await sleep(300); A.pos.yaw = 0; A.pos.pitch = 0; await run('scoreboard players set TestRat bm.skl 0');
    A.slot(1); await sleep(200); A.use();
    ok('aboard, the wheel used: the skiff\'s laser fires (as its key would)', await wait(400, async () => (await sc('TestRat', 'bm.skl')) >= 1, 30));
    await sleep(300); A.release();
    A._in = { shift: true }; await sleep(800); A._in = {}; A.unride(); A.stand(); await sleep(2000);
    // (a parked skiff folds away by itself after a few seconds with nobody aboard - phase35's watch; the page then offers the call again)
    ok('...off it, left parked: it folds away by itself, ghast and hull', await wait(8000, async () => (await cnt(O, SK)) === 0 &&
       (await cnt(O, `@e[type=minecraft:item_display,tag=bm.skdisp,distance=..20,x=${YX},y=${YY},z=${YZ}]`)) === 0, 500));
    await mounts(); await sleep(400);
    ok('...and the page offers "Call your Vorn Skiff" again', A.buttons().some(b => /Call your Vorn Skiff/.test(b.label)), A.buttons().map(b => b.label).join(' | '));
    // (3.3: the Rat Pack's page: "Press to: Use" switched to "Take back", then the skiff's row)
    await mounts(); await A.press(/Press to/); await sleep(500); const tb = A.buttons().map(b => b.label).join(' | '); await A.press(/Skiff/); await sleep(800);
    ok('"Take it back off the wheel": the key is back', (await has('skiff_key')) === 1, tb);
  }

  await run('function bm:admin/rex/home'); await run('clear TestRat');
  const p = res.filter(Boolean).length; console.log(`\n${p}/${res.length} passed`);
  await run('effect clear TestRat');      // (its Resistance and Fire Resistance off again - later tests must be hurt)
  A.end(); R.end(); process.exit(p === res.length ? 0 : 1);
})();
