// 3.4h: a framed follower can't be hurt and never faints; one that strays (24+ blocks) vanishes and is back by the frame at once,
// with no cooldown and nothing in chat. Adapted from t146: - as a regular (non-op) player, every step a real packet: Zib's Donadian Medal,
// KillerWatt's Spark and Pearlman's card (and, 2.78a, Wilfrey's locket; 2.79, Fishy's Pocket Bowl; 2.80h, Dennis's horn and Pistachio's cloche; 2.82, Omega's Monocle) each hung in an item frame with a right-click: the follower climbs out (and says
// so), stays by the frame (nobody's - not the player's), still there ten seconds on; the item punched out of the frame:
// the follower goes with it. rcon only sets the stage (a wall, the frames, the three items).
const { bot, rcon, sleep } = require('./lib_resp');
const RK = /^ON = True/m.test(require('fs').readFileSync('/home/user/main/bm_build/rkflag.py', 'utf8'));   // (3.0k: the Rat King is in these lists only once rkflag.ON)
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 200) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const uuidOf = async (sel) => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };
  const entOf = async (C, sel) => { const u = await uuidOf(sel); return Object.values(C.ents).find(e => e.objectUUID === u); };
  const X = 16420, Y = 100, Z = 16000;
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true'); await run('clear TestRat');
  await run(`${O}forceload add ${X - 26} ${Z - 16} ${X + 26} ${Z + 16}`);
  await run('time set 1000'); await run('weather clear');   // (2.98a: by day, once - a night's Dread and Elite mobs took framed followers mid-test)
  await run(`${O}fill ${X - 24} ${Y} ${Z - 8} ${X + 24} ${Y} ${Z + 8} minecraft:stone`); await run(`${O}fill ${X - 24} ${Y + 1} ${Z - 8} ${X + 24} ${Y + 8} ${Z + 8} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`${O}fill ${X - 24} ${Y + 1} ${Z + 5} ${X + 24} ${Y + 3} ${Z + 5} minecraft:stone`);   // (3.2t: to 24 - the newest frames hang at 19-22, and TestRat stood over air there and was kicked for flying)   // (3.0a: the wall to 18 each way - the Sovereign's (15) and Vexis's (16) frames hung past its old end at 14, on nothing, and fell)
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 2.5} 0 -10`);
  await wait(2000, async () => A.pos && Math.abs(A.pos.z - (Z + 2.5)) < 0.05, 100); await sleep(400);


  const KINDS = [['Emma', 'emma_ribbon', 'cat', 'bm.emmapet', -4], ['Zib', 'donadian_medal', 'wolf', 'bm.zibpet', 4]];
  await run(`${O}fill ${X - 6} ${Y + 40} ${Z - 6} ${X + 6} ${Y + 40} ${Z - 2} minecraft:stone`);
  for (const [name, iid, host, tag, dx] of KINDS) {
    await run('time set noon');
    await run(`${O}summon minecraft:item_frame ${X + dx} ${Y + 2} ${Z + 4} {Facing:2b,Tags:["bm.t146f"]}`); await sleep(400);
    await run(`loot replace entity TestRat hotbar.0 loot bm:items/${iid}`); await sleep(300);
    await run(`${O}tp TestRat ${X + dx + 0.5} ${Y + 1} ${Z + 2.5} 0 -10`); await sleep(800);
    const frSel = `@e[type=minecraft:item_frame,tag=bm.t146f,x=${X + dx},y=${Y + 2},z=${Z + 4},distance=..2,limit=1]`;
    let fr = null; await wait(4000, async () => (fr = await entOf(A, frSel)) != null, 250);
    if (!ok(`${name}: a frame on the wall`, fr != null)) continue;
    A.slot(0); await sleep(300); A.interact(fr.entityId); await sleep(2800);
    const pet = `@e[type=minecraft:${host},tag=${tag},tag=bm.ffpet,x=${X + dx},y=${Y + 2},z=${Z + 4},distance=..12]`;
    ok(`${name} climbs out`, (await cnt(pet)) === 1);
    await sleep(8000);      // (past the arrival moment, whose end clears Invulnerable - the anchor puts it back)
    ok(`${name}: can't be hurt (Invulnerable)`, /1b/.test(await run(`${O}data get entity ${pet.slice(0, -1)},limit=1] Invulnerable`)));
    A.chats.length = 0;
    for (let i = 0; i < 5; i++) { await run(`${O}damage ${pet.slice(0, -1)},limit=1] 100 minecraft:player_attack by TestRat`); await sleep(300); }
    await sleep(3000);
    ok(`${name}: hit hard five times - still there`, (await cnt(pet)) === 1);
    await run(`${O}tp ${pet.slice(0, -1)},limit=1] ${X + 0.5} ${Y + 41} ${Z - 4.5}`);
    ok(`${name}: carried 38 blocks off - gone from there and back by the frame`, await wait(8000, async () =>
      (await cnt(`@e[type=minecraft:${host},tag=${tag},tag=bm.ffpet,x=${X},y=${Y + 41},z=${Z - 4},distance=..6]`)) === 0 && (await cnt(pet)) === 1, 250));
    await sleep(2500);
    ok(`${name}: just one of them`, (await cnt(pet.replace('distance=..12', 'distance=..60'))) === 1);
    ok('...and nothing in chat (no faint, no cooldown)', !A.chats.some(c => /faint|recover/i.test(c)), A.chats.slice(-2).join(' | '));
    A.attack(fr.entityId); await sleep(500);
    ok(`${name}: the item punched out - ${name} goes with it`, await wait(4000, async () => (await cnt(pet.replace('distance=..12', 'distance=..60'))) === 0));
    await run(`${O}kill @e[type=minecraft:item,x=${X + dx},y=${Y + 2},z=${Z + 4},distance=..5]`);
    await run(`${O}kill @e[type=minecraft:item_frame,tag=bm.t146f,x=${X + dx},y=${Y + 2},z=${Z + 4},distance=..2]`);
  }
  await run(`${O}fill ${X - 6} ${Y + 40} ${Z - 6} ${X + 6} ${Y + 40} ${Z - 2} minecraft:air`);
  await run(`${O}forceload remove ${X - 26} ${Z - 16} ${X + 26} ${Z + 16}`);
  console.log(`${res.filter(x => x).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})();
