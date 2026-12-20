// t472 (3.4u): A FOLLOWER'S COMING AND GOING, WHOLE AND IN ITS OWN STYLE - the modded server only (BM_PORT=25566 BM_RCON=25576).
// The owner: "when sending them home, their model quickly vanishes and then their animation plays. when i summon them, they briefly
// appear in front of me and then teleport further away to play the animation ... Followers used to summon/despawn in a
// beautiful/menacing explosion of matching particles"; and "if she exits in her wraithfire form, her summoning animation plays with
// her in her dress, but she immediately transitions ... i'd have her wait to transition until the animation is done. and the
// transition animation should be cool!"
// A regular Survival player:
//  - calls Celi with her charm: her host is first sent to the player where it then stays (never moved after it's shown), and her
//    own entrance plays there (life/celi/arrive: its anchor, moment 1);
//  - sends her home (the Partner Wheel's Send Home, run as the player): her going-home moment plays (moment 3) and her parts stay by her all through it
//    (the dying host, dropped 500 down, never takes them with it - body/Glue);
//  - with the Wraithfire Heart given to Emma and her form on (rcon sets those two scores): calls Emma with her ribbon - all through
//    her entrance she is in her dress (not ethereal); once it's over her rise plays (moment 6) and she ends it ethereal, wings out;
//  - sends her home from her menu (sneak + use, then its Send Home button): her ethereal going home plays (moment 4), and she's gone.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const nbt = async (sel, path) => (await run(`${O}data get entity ${sel} ${path}`)).replace(/^.*?has the following entity data: /, '');
  const pos = async (sel) => { const m = (await nbt(sel, 'Pos')).match(/\[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const score = async (who, obj) => { const m = (await run(`${O}scoreboard players get ${who} ${obj}`)).match(/has (-?\d+)/); return m ? +m[1] : null; };
  const X = 16760, Y = 100, Z = 16060;
  const A = await bot('TestRat'); await sleep(2500); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('weather clear');
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`); await sleep(1200);
  await run(`${O}fill ${X - 14} ${Y} ${Z - 14} ${X + 14} ${Y} ${Z + 14} minecraft:stone`); await run(`${O}fill ${X - 14} ${Y + 1} ${Z - 14} ${X + 14} ${Y + 12} ${Z + 14} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 10`); await sleep(1500);
  const use = async (slot, sneak = false) => { A.slot(slot); await sleep(250); if (sneak) { A.input({ shift: true }); await sleep(200); } A.use(); await sleep(350); A.release(); if (sneak) { A.input({}); await sleep(150); } };
  // (a moment of hers playing: its anchor marker, with the moment's number)
  const moment = async (w, n) => cnt(`@e[type=minecraft:marker,tag=bm.lfa_${w},scores={bm.lfm=${n}},x=${X},y=${Y},z=${Z},distance=..30]`);
  const uuidOf = async (sel) => { const m = (await nbt(sel, 'UUID')).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };

  // ================================================================== Celi: comes, and goes
  console.log('---- Celi');
  const CE = `@e[type=minecraft:wolf,tag=bm.celipet,limit=1]`;
  await run('scoreboard players set TestRat bm.cecd 0'); await run('loot replace entity TestRat hotbar.0 loot bm:items/celi_charm'); await sleep(600);
  const seen = new Map(); const on = p => { if (!seen.has(p.objectUUID)) seen.set(p.objectUUID, { x: p.x, y: p.y, z: p.z, t: p.type }); };
  A.on('spawn_entity', on);
  await use(0);
  await wait(3000, async () => (await cnt(CE)) === 1);
  const ent = await moment('celi', 1);
  await sleep(2500);
  A.removeListener('spawn_entity', on);
  const hu = await uuidOf(CE), hp = await pos(CE), first = hu && seen.get(hu);
  ok('Celi: her own entrance plays where she arrives (its moment)', ent === 1, `arrival moments ${ent}`);
  ok('Celi: first shown where she then stays - never moved off after she was seen', first && hp && Math.hypot(first.x - hp[0], first.z - hp[2]) < 0.5,
     first && hp ? `first ${first.x.toFixed(2)},${first.z.toFixed(2)}, now ${hp[0].toFixed(2)},${hp[2].toFixed(2)}` : `host seen ${!!first}`);
  const dx = hp[0] - (X + 0.5), dz = hp[2] - (Z + 0.5);
  ok('Celi: in front of the player, a few blocks out', dz > 0 && Math.hypot(dx, dz) >= 2 && Math.hypot(dx, dz) <= 9.5 && Math.abs(Math.atan2(dx, dz)) * 180 / Math.PI <= 60, `${Math.hypot(dx, dz).toFixed(1)} out`);
  await sleep(1500);
  await run('scoreboard players set TestRat bm.cecd 0');
  await run(`${O}execute as TestRat at @s run function bm:p98/home/celi`);   // (home, as the Partner Wheel sends her: sneak + use is her wardrobe)
  const gone = await wait(2000, async () => (await moment('celi', 3)) === 1, 50);
  ok('Celi: sent home - her going-home moment plays', gone);
  let low = 99;
  for (let k = 0; k < 12; k++) {
    const r = await run(`${O}execute as @e[type=minecraft:item_display,tag=bm.cep,x=${X},y=${Y},z=${Z},distance=..60] run data get entity @s Pos[1]`);
    for (const m of r.matchAll(/(-?[\d.]+)d/g)) low = Math.min(low, +m[1]);
    await sleep(100);
  }
  ok('Celi: her parts stay by her all through it - never carried down with the host', low > Y - 2, `lowest part y ${low === 99 ? 'none seen' : low.toFixed(2)} (floor ${Y + 1})`);
  await wait(4000, async () => (await cnt(`@e[type=minecraft:item_display,tag=bm.cep,x=${X},y=${Y},z=${Z},distance=..30]`)) === 0);
  ok('Celi: and then gone', (await cnt(`@e[type=minecraft:item_display,tag=bm.cep,x=${X},y=${Y},z=${Z},distance=..30]`)) === 0);

  // ================================================================== Emma in her Wraithfire Form
  console.log('---- Emma, Wraithfire');
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`); await run('clear TestRat');
  await run('scoreboard players set TestRat bm.emwf 1'); await run('scoreboard players set TestRat bm.emst 1');   // (stage: the heart given, her form on)
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await sleep(600);
  await use(0);
  const EM = `@e[type=minecraft:cat,tag=bm.emmapet,limit=1]`;
  await wait(3000, async () => (await cnt(EM)) === 1);
  let ethIn = 0, samples = 0, held = true;
  while (held && samples < 60) {
    held = (await cnt(`@e[type=minecraft:cat,tag=bm.emmapet,tag=bm.lfh]`)) === 1 && (await moment('emma', 1)) === 1;
    if (held) { samples++; if ((await score(EM, 'bm.eme')) > 0) ethIn++; }
    await sleep(100);
  }
  ok('Emma: her entrance plays in her dress - not ethereal till it is over', samples >= 5 && ethIn === 0, `${ethIn} of ${samples} reads ethereal during it`);
  const rose = await wait(4000, async () => (await moment('emma', 6)) === 1, 50);
  ok('Emma: once it is over, her rise into her form plays', rose);
  await wait(4000, async () => (await moment('emma', 6)) === 0, 100); await sleep(400);
  const eme = await score(EM, 'bm.eme');
  const wing = +(((await nbt(`@e[type=minecraft:item_display,tag=bm.ep_wingr,limit=1,sort=nearest,x=${X},y=${Y},z=${Z}]`, 'transformation.scale[0]')).match(/(-?[\d.]+)/) || [0, -1])[1]);
  ok('Emma: and ends it ethereal, her wings out', eme > 0 && wing > 0.5, `eme ${eme}, wing ${wing}`);
  // (home, from her menu: sneak + use her ribbon, then its Send Home button)
  await use(0, true); await sleep(800);
  A.cmd('trigger bm.act set 7309');
  const away = await wait(2000, async () => (await moment('emma', 4)) === 1, 50);
  ok('Emma: sent home in her form - her ethereal going home plays', away);
  await wait(4000, async () => (await cnt(`@e[type=minecraft:item_display,tag=bm.emp,x=${X},y=${Y},z=${Z},distance=..30]`)) === 0);
  ok('Emma: and then gone', (await cnt(`@e[type=minecraft:item_display,tag=bm.emp,x=${X},y=${Y},z=${Z},distance=..30]`)) === 0 && (await cnt(EM)) === 0);

  await run('scoreboard players set TestRat bm.emwf 0'); await run('scoreboard players set TestRat bm.emst 0');
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`); await run('clear TestRat');
  console.log(`${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
