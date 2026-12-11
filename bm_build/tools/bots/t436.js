// t436 (3.2t): ON A STAND (phase296) - the owner: "a way to display the characters on a vanilla item. Maybe right clicking an
// armor stand with a follower item could also allow them to be displayed at their regular size with no AI? And they could be
// right clicked to sit, shift right clicked to rotate continually, and also have options to change forms, costumes, etc. Ensure
// these display costumes are all separate and do not interfere with other displays, item framed followers, or actual followers
// from the wheel."
//   node t436.js                 the full walk with Emma, then each of the default kinds up and down
//   node t436.js emma apo        the full walk with the first, then those
//   node t436.js all             the full walk, then every follower an item frame takes (phase68.KINDS)
// A regular (non-op) survival player: a plain armor stand, the follower's item in hand, the stand right-clicked (a real click on
// the box the pack puts on it while the item is held) - the follower on it: still, unhurtable, where the stand stands, the item
// gone from the hand and kept on the stand. Right-click: sit / stand. Sneak + right-click: turning / still. Punch: the menu
// (Look ›, Form ›, Size, as the client got them). APART: two stands, a frame and TestRat's own Emma, each in a different look,
// one changed - the others not. Take them down: the item back, the stand plain. The stand destroyed: the item drops, they go.
// A stand wearing a helmet: refused. The item put away: the box goes (a plain stand again).
// rcon only sets the stage (the floor, the stands, the frame, the items, TestRat's own Emma) and reads what's there.
const { bot, rcon, sleep } = require('./lib_resp');
const fs = require('fs');
const FN = '/home/user/main/bm_build/out_p2/BlackMarket_DP/data/bm/function/';
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const get = async (sel, path) => { const m = (await run(`${O}data get entity ${sel} ${path}`)).match(/has the following entity data: (.*)$/); return m ? m[1] : ''; };
  const score = async (who, obj) => { const m = (await run(`${O}scoreboard players get ${who} ${obj}`)).match(/has (-?\d+)/); return m ? +m[1] : null; };
  const uuidOf = async (sel) => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };
  const entOf = async (C, sel) => { const u = await uuidOf(sel); return Object.values(C.ents).find(e => e.objectUUID === u); };
  const argv = process.argv.slice(2);

  // ---- the kinds an item frame takes (phase68), from the pack's own functions
  const KINDS = {};
  for (const l of fs.readFileSync(FN + 'p68/scan.mcfunction', 'utf8').split('\n')) {
    const m = l.match(/custom_data~\{bm:"([\w]+)"\}\] at @s run return run function bm:p68\/new_(\w+)/); if (!m) continue;
    const sp = fs.readFileSync(FN + `p68/spawn_${m[2]}.mcfunction`, 'utf8').match(/execute as @e\[type=minecraft:(\w+),tag=([\w.]+),distance=\.\.4\]/);
    if (sp) KINDS[m[2]] = { k: m[2], item: m[1], host: sp[1], tag: sp[2] };
  }
  const walk = (argv[0] && argv[0] !== 'all' && KINDS[argv[0]]) ? argv[0] : 'emma';
  const sweep = argv[0] === 'all' ? Object.keys(KINDS) : (argv.length ? argv.filter(k => KINDS[k]) : ['emma', 'apo', 'dragon', 'leo']);
  console.log(`${Object.keys(KINDS).length} kinds; the walk: ${walk}; up and down: ${sweep.length}`);

  // ---- a look's marks on the displays near something (as t435)
  const tokens = (comps) => { const t = new Set(); for (const s of comps) { for (const m of s.matchAll(/"minecraft:item_model": "([^"]+)"/g)) t.add('m:' + m[1].replace(/_x\d+$/, ''));
    for (const m of s.matchAll(/strings: \[([^\]]*)\]/g)) t.add('s:' + m[1]); for (const m of s.matchAll(/floats: \[([^\]]*)\]/g)) t.add('f:' + m[1]);
    for (const m of s.matchAll(/"minecraft:dyed_color": (-?\d+)/g)) t.add('d:' + m[1]); } return t; };
  const snap = async (at, r) => {
    await run(`${O}execute at ${at} run tag @e[type=minecraft:item_display,distance=..${r}] add t436s`);
    const out = [];
    for (let i = 0; i < 80; i++) { const s = await run(`${O}data get entity @e[type=minecraft:item_display,tag=t436s,limit=1] item`);
      if (/No entity/.test(s)) break; if (/has the following/.test(s)) out.push(s); await run(`${O}tag @e[type=minecraft:item_display,tag=t436s,limit=1] remove t436s`); }   // (a display with no item - an empty hand - skipped, not the end)
    await run(`${O}tag @e[tag=t436s] remove t436s`);
    return tokens(out);
  };
  // (3.4g: a statue - every part's pose, place and facing, as the server holds them)
  const poses = async (at, r) => {
    await run(`${O}execute at ${at} run tag @e[type=minecraft:item_display,distance=..${r}] add t436q`);
    const out = [];
    for (let i = 0; i < 80; i++) { const sel = '@e[type=minecraft:item_display,tag=t436q,limit=1]';
      const t = await run(`${O}data get entity ${sel} transformation`); if (/No entity/.test(t)) break;
      out.push(t.replace(/^.*?has the following entity data: /, '') + ' ' + (await run(`${O}data get entity ${sel} Pos`)).replace(/^.*?data: /, '') + ' ' + (await run(`${O}data get entity ${sel} Rotation`)).replace(/^.*?data: /, ''));
      await run(`${O}tag ${sel} remove t436q`); }
    await run(`${O}tag @e[tag=t436q] remove t436q`);
    return out.sort().join('\n');
  };
  const key = (t) => [...t].filter(x => !/^s:/.test(x)).sort().join(' ');   // (3.2t: a blink isn't a look; 3.3a: nor is any face - an idle mood ("happy") came and went mid-check)

  const X = 16900, Y = 100, Z = 16100;
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  { const p = A.press.bind(A); A.press = async (...a) => { await sleep(1100); return p(...a); }; }   // (paced: vanilla kicks a client sending ~1 command a second for long)
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance 3000 4 true'); await run('clear TestRat');
  await run('scoreboard players reset TestRat'); await run('execute as TestRat run function bm:p21/pid');
  await run(`${O}forceload add ${X - 24} ${Z - 16} ${X + 24} ${Z + 16}`);
  await run('time set 1000'); await run('weather clear'); await run('gamerule spawn_mobs false');
  await run(`${O}fill ${X - 22} ${Y} ${Z - 10} ${X + 22} ${Y} ${Z + 10} minecraft:stone`); await run(`${O}fill ${X - 22} ${Y + 1} ${Z - 10} ${X + 22} ${Y + 9} ${Z + 10} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`${O}fill ${X - 22} ${Y + 1} ${Z + 6} ${X + 22} ${Y + 3} ${Z + 6} minecraft:stone`);
  const mypid = await score('TestRat', 'bm.pid');
  const has = async (iid) => /count: [1-9]/i.test(await run(`execute if items entity TestRat container.* *[minecraft:custom_data~{bm:"${iid}"}]`));
  const STAND = (sx, sz) => `@e[type=minecraft:armor_stand,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..0.6,limit=1]`;
  const BOXO = (sx, sz) => `@e[type=minecraft:interaction,tag=bm.sdo,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..0.6,limit=1]`;
  const BOXI = (sx, sz) => `@e[type=minecraft:interaction,tag=bm.sdi,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..0.6,limit=1]`;
  const MARK = (sx, sz) => `@e[type=minecraft:marker,tag=bm.sdm,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..0.6,limit=1]`;
  const PET = (K, sx, sz) => `@e[type=minecraft:${K.host},tag=${K.tag},tag=bm.sdpet,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..1.2,limit=1]`;
  const D = () => JSON.stringify(A.dialogN[A.dialogN.length - 1] || '');
  const bs = () => A.buttons().map(b => b.label);

  // (stage: a plain stand at sx,sz facing TestRat, the item in hand; then a real right-click on the box) -> did they go up?
  const putUp = async (K, sx, sz, extra = '') => {
    await run(`${O}summon minecraft:armor_stand ${sx + 0.5} ${Y + 1} ${sz + 0.5} {Rotation:[180f,0f]${extra}}`);
    await run(`loot replace entity TestRat hotbar.0 loot bm:items/${K.item}`); await run('item replace entity TestRat hotbar.1 with minecraft:air');
    await run(`${O}tp TestRat ${sx + 0.5} ${Y + 1} ${sz - 2.0} 0 15`); A.slot(0); await sleep(900);
    let box = null; await wait(3000, async () => (box = await entOf(A, BOXO(sx, sz))) != null);
    if (!box) return false;
    A.bars.length = 0; A.interact(box.entityId); await sleep(1500);
    return true;
  };
  const menu = async (sx, sz) => { const b = await entOf(A, BOXI(sx, sz)); if (!b) return false; const n0 = A.dialogN.length; A.attack(b.entityId);
    await wait(3000, async () => A.dialogN.length > n0, 100); await sleep(300); return A.dialogN.length > n0 && /on the stand/.test(D()); };
  const takeDown = async (sx, sz) => { if (!(await menu(sx, sz))) return false; await A.press(/^Take them down/); await sleep(800); return true; };

  // ================================================================== THE WALK
  { const K = KINDS[walk]; const sx = X - 12, sz = Z;
    ok(`${walk}: holding the item by a plain stand - the stand takes the click (a box on it)`, await putUp(K, sx, sz));
    const petN = await wait(5000, async () => (await cnt(PET(K, sx, sz))) === 1);
    ok(`${walk}: right-clicked - on the stand`, petN, A.bars.slice(-1).join('').slice(0, 140));
    ok('...it says how ("takes their place on the stand")', /takes their place on the stand/.test(A.bars.join(' ')));
    // (3.4g, the owner: "Character placed on armor stands dont need to play their entry and exit animation" - an arrival lasts
    //  a couple of seconds; on a stand none is left running a moment after the click)
    ok('...no arrival played: no moment running there, no part held by one', (await cnt(`@e[type=minecraft:marker,tag=bm.lfa,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..6]`)) === 0
       && (await cnt(`@e[type=minecraft:item_display,tag=bm.lfp,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..6]`)) === 0);
    ok('...the stand: invisible, the owner (bm.sda)', /1b/.test(await get(STAND(sx, sz), 'Invisible')) && (await cnt(`${STAND(sx, sz).slice(0, -1)},tag=bm.sda]`)) === 1);
    const spid = await score(STAND(sx, sz), 'bm.pid');
    ok('...an id of its own: not TestRat\'s, and the follower\'s', spid != null && spid !== mypid && (await score(PET(K, sx, sz), 'bm.pid')) === spid, `${spid} / ${mypid}`);
    ok('...still and unhurtable (NoAI, Invulnerable)', /1b/.test(await get(PET(K, sx, sz), 'NoAI')) && /1b/.test(await get(PET(K, sx, sz), 'Invulnerable')));
    ok('...the item gone from the hand, kept on the stand', !(await has(K.item)) && new RegExp(K.item).test(await get(MARK(sx, sz), 'data.item')));
    ok('...the box that took the click gone, the stand\'s own there', (await cnt(BOXO(sx, sz))) === 0 && (await cnt(BOXI(sx, sz))) === 1);
    await sleep(3000);
    ok('...three seconds on, still standing on the stand', (await cnt(PET(K, sx, sz).replace('distance=..1.2', 'distance=..0.3'))) === 1);
    // (3.4g, the owner: "armor stand followers shouldn't move at all - they're essentially statues for display only")
    const still0 = await poses(STAND(sx, sz), 2.5); await sleep(3000); const still1 = await poses(STAND(sx, sz), 2.5);
    ok('...a statue: every part exactly as it was three seconds before (no idle cycle, no fidget, no turning)', still0.length > 0 && still0 === still1,
       still0 === still1 ? '' : still0.split('\n').filter(l => !still1.includes(l)).slice(0, 2).join(' | ').slice(0, 240));
    // right-click: sit / stand
    A.slot(1); await sleep(300);
    let b = await entOf(A, BOXI(sx, sz)); A.bars.length = 0; A.interact(b.entityId); await sleep(900);
    ok('right-click: they sit', /1b/.test(await get(PET(K, sx, sz), 'Sitting')), A.bars.slice(-1).join('').slice(0, 100));
    A.interact(b.entityId); await sleep(900);
    ok('...again: they stand', /0b/.test(await get(PET(K, sx, sz), 'Sitting')));
    await sleep(1200);
    // sneak + right-click: turning
    const yaw = async () => parseFloat((await get(PET(K, sx, sz), 'Rotation[0]')) || 'NaN');
    A.input({ shift: true }); await sleep(250); A.interact(b.entityId, true); await sleep(400); A.input({}); await sleep(700);
    const y0 = await yaw(); await sleep(1000); const y1 = await yaw();
    if (process.env.DBG) console.log('  spin:', await get(PET(K, sx, sz), 'Tags'), y0, y1, A.bars.slice(-2).join(' / '));
    ok('sneak + right-click: they turn slowly round', Math.abs(y1 - y0) > 10, `${y0} -> ${y1}`);
    await sleep(1300);
    A.input({ shift: true }); await sleep(250); A.interact(b.entityId, true); await sleep(400); A.input({}); await sleep(700);
    const y2 = await yaw(); await sleep(1000); const y3 = await yaw();
    ok('...again: they hold still', Math.abs(y3 - y2) < 0.5, `${y2} -> ${y3}`);
    await sleep(1200);
    // punch: the menu
    ok('punch: the stand\'s menu ("on the stand")', await menu(sx, sz), D().slice(0, 120));
    ok('...Take them down, Sit, Turn on it', ['Take them down', 'Sit down', 'Turn slowly'].every(t => bs().some(l => l.includes(t))), bs().join(' | '));
    const own = await snap(PET(K, sx, sz), 2.5);
    if (bs().some(l => /^Look ›/.test(l))) {
      await A.press(/^Look ›/); await sleep(800);
      const s1 = await snap(PET(K, sx, sz), 2.5);
      ok('Look ›: they wear the next look', key(s1) !== key(own), [...s1].filter(x => !own.has(x)).slice(0, 4).join(' '));
      ok('...the button names it', !/Their own look/.test((A.buttons().find(b2 => /^Look ›/.test(b2.label)) || {}).label || ''));
    }
    if (bs().some(l => /^Form ›/.test(l))) {
      const s0 = await snap(PET(K, sx, sz), 2.5); await A.press(/^Form ›/); await sleep(1500);
      ok('Form ›: their form changes', key(await snap(PET(K, sx, sz), 2.5)) !== key(s0));
      await A.press(/^‹ Back a form/); await sleep(800);
    }
    await A.press(/^Sit down/); await sleep(600);
    ok('the menu\'s Sit down: they sit; the button says Stand up', /1b/.test(await get(PET(K, sx, sz), 'Sitting')) && bs().some(l => /Stand up/.test(l)));
    await A.press(/^Stand up/); await sleep(600);
    await A.press(/^Turn slowly/); await sleep(800);
    ok('...Turn slowly: turning; the button says Stop turning', (await cnt(`${PET(K, sx, sz).slice(0, -1)},tag=bm.sdspin]`)) === 1 && bs().some(l => /Stop turning/.test(l)));
    await A.press(/^Stop turning/); await sleep(600);
    ok('...nobody\'s: TestRat was given nothing (no look unlocked)', !((await score('TestRat', `bm.wu${walk}`)) > 0));

    // ---- APART: a second stand, a frame and TestRat's own, each in its own look
    if (walk === 'emma') {
      const bx = X - 4, bz = Z;
      ok('APART: a second stand, the same follower', await putUp(K, bx, bz) && await wait(5000, async () => (await cnt(PET(K, bx, bz))) === 1));
      await sleep(1200);
      ok('...its menu', await menu(bx, bz)); for (let i = 0; i < 3; i++) await A.press(/^Look ›/); await sleep(800);
      // a frame on the wall, its Emma in a look of its own (two on)
      await run(`${O}summon minecraft:item_frame ${X + 4} ${Y + 2} ${Z + 5} {Facing:2b,Tags:["bm.t436f"]}`);
      await run(`loot replace entity TestRat hotbar.0 loot bm:items/${K.item}`); await run(`${O}tp TestRat ${X + 4.5} ${Y + 1} ${Z + 3.5} 0 -10`); A.slot(0); await sleep(900);
      const fr = await entOf(A, '@e[type=minecraft:item_frame,tag=bm.t436f,limit=1]'); if (fr) { A.interact(fr.entityId); await sleep(3000); }
      const FPET = `@e[type=minecraft:${K.host},tag=${K.tag},tag=bm.ffpet,tag=!bm.sdpet,x=${X + 4},y=${Y + 2},z=${Z + 5},distance=..14,limit=1]`;
      ok('...a frame with the same follower', fr && await wait(5000, async () => (await cnt(FPET)) === 1));
      await run(`${O}data merge entity ${FPET} {NoAI:1b}`); await run(`${O}tp ${FPET} ${X + 4.5} ${Y + 1} ${Z + 3}`);
      A.slot(1); await sleep(300); let n0 = A.dialogN.length; A.interact(fr.entityId); await wait(3000, async () => A.dialogN.length > n0, 100);
      await A.press(/^Look ›/); await A.press(/^Look ›/); await sleep(800);
      // TestRat's own, out the usual way (the stage: summoned as TestRat), in TestRat's own (no) look
      await run(`${O}tp TestRat ${X + 12.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(600);
      await run(`loot give TestRat loot bm:items/${K.item}`);        // (a follower goes home when you don't carry their item)
      await run(`${O}execute as TestRat at @s run function bm:${fs.readFileSync(FN + `p68/spawn_${walk}.mcfunction`, 'utf8').match(/^function bm:(\S+)/)[1]}`); await sleep(5000);
      const OWN = `@e[type=minecraft:${K.host},tag=${K.tag},tag=!bm.ffpet,x=${X + 12},y=${Y + 1},z=${Z},distance=..10,limit=1]`;
      ok('...and TestRat\'s own, out the usual way', (await cnt(OWN)) === 1 && (await score(OWN, 'bm.pid')) === mypid);
      await run(`${O}data merge entity ${OWN} {NoAI:1b}`); await run(`${O}tag ${OWN} add bm.held`); await run(`${O}tp ${OWN} ${X + 12.5} ${Y + 1} ${Z + 0.5}`); await sleep(1500);   // (3.3a: held - she stays put while TestRat walks to stand 1)
      const look4 = async () => [await snap(PET(K, sx, sz), 2.5), await snap(PET(K, bx, bz), 2.5), await snap(FPET, 2.5), await snap(OWN, 2.5)].map(key);
      const L0 = await look4();
      ok('...four of one follower, four different looks (stand 1, stand 2, frame, TestRat\'s own)', new Set(L0).size === 4);
      // stand 1's look changed: nobody else's
      await run(`${O}tp TestRat ${sx + 0.5} ${Y + 1} ${sz - 2.0} 0 15`); await sleep(900);
      ok('...stand 1\'s menu', await menu(sx, sz)); await A.press(/^Look ›/); await sleep(1200);
      const L1 = await look4();
      ok('...stand 1 in another look: stand 2, the frame and TestRat\'s own unchanged', L1[0] !== L0[0] && L1[1] === L0[1] && L1[2] === L0[2] && L1[3] === L0[3],
         ['stand 1', 'stand 2', 'frame', 'own'].map((w, j) => L0[j] === L1[j] ? '' : `${w}: ${[...L1[j].split(' ')].filter(x => !L0[j].split(' ').includes(x)).join(' ')} (was ${[...L0[j].split(' ')].filter(x => !L1[j].split(' ').includes(x)).join(' ')})`).filter(x => x).join(' | ').slice(0, 900));
      await A.press(/^Their own look again/); await sleep(1200);
      const L2 = await look4();
      ok('...stand 1 back in their own look: still nobody else changed', L2[1] === L0[1] && L2[2] === L0[2] && L2[3] === L0[3],
         ['stand 1', 'stand 2', 'frame', 'own'].map((w, j) => L0[j] === L2[j] ? '' : `${w}: ${[...L2[j].split(' ')].filter(x => !L0[j].split(' ').includes(x)).join(' ')} (was ${[...L0[j].split(' ')].filter(x => !L2[j].split(' ').includes(x)).join(' ')})`).filter(x => x).join(' | ').slice(0, 900));
      ok('...TestRat\'s own outfit scores untouched', (await score('TestRat', 'bm.cosr')) == null || (await score('TestRat', 'bm.cosr')) === 0);
      // tidy the extras: the frame's item punched out, TestRat's own sent off, stand 2 taken down
      await run(`${O}tp TestRat ${X + 4.5} ${Y + 1} ${Z + 3.5} 0 -10`); await sleep(800); A.attack(fr.entityId); await sleep(1200);
      await run(`${O}execute as ${OWN} at @s run function bm:p68/drop`);
      await run(`${O}tp TestRat ${bx + 0.5} ${Y + 1} ${bz - 2.0} 0 15`); await sleep(900);
      await takeDown(bx, bz);
      await run(`${O}kill @e[type=minecraft:${K.host},tag=${K.tag},x=${X},y=${Y},z=${Z},distance=..30,tag=!bm.sdpet]`);
      await run(`${O}kill @e[type=minecraft:item_frame,tag=bm.t436f]`); await run(`${O}kill @e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..30]`);
      await run(`${O}kill ${STAND(bx, bz)}`); await run('clear TestRat');
    }

    // ---- Take them down
    await run(`${O}tp TestRat ${sx + 0.5} ${Y + 1} ${sz - 2.0} 0 15`); await sleep(900);
    let seen = 0; const watch = (async () => { const t0 = Date.now(); while (Date.now() - t0 < 2500) {
      seen += await cnt(`@e[type=minecraft:marker,tag=bm.lfa,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..6]`); await sleep(50); } })();
    ok('Take them down (from the menu)', await takeDown(sx, sz));
    await watch;
    ok('...no going-home played: gone at once (no moment ever running there)', seen === 0
       && (await cnt(`@e[type=minecraft:item_display,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..3]`)) === 0, `moment seen ${seen}x`);
    await sleep(1500);
    ok('...the item back with TestRat', await has(K.item));
    ok('...the follower gone, the boxes and the marker gone', (await cnt(PET(K, sx, sz))) === 0 && (await cnt(BOXI(sx, sz))) === 0 && (await cnt(MARK(sx, sz))) === 0);
    ok('...the stand a plain stand again (visible, no id, not an owner)', /0b/.test(await get(STAND(sx, sz), 'Invisible')) && (await score(STAND(sx, sz), 'bm.pid')) == null
      && (await cnt(`${STAND(sx, sz).slice(0, -1)},tag=bm.ffa]`)) === 0);
    // the item put away: the box goes - the stand an ordinary stand
    A.slot(0); await sleep(1000);
    ok('...holding the item again: the box is back on it', (await cnt(BOXO(sx, sz))) === 1);
    A.slot(1); await sleep(1200);
    ok('...put away: the box goes', (await cnt(BOXO(sx, sz))) === 0);
    await run(`${O}kill ${STAND(sx, sz)}`); await run(`${O}kill @e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..30]`); await run('clear TestRat');

    // ---- the stand destroyed: the item drops, they go
    const dx = X - 8, dz = Z;
    await putUp(K, dx, dz); await wait(5000, async () => (await cnt(PET(K, dx, dz))) === 1); await sleep(1200);
    await run(`${O}kill ${STAND(dx, dz)}`); await sleep(2500);
    ok('the stand destroyed (/kill): the item drops where it stood', (await cnt(`@e[type=minecraft:item,x=${dx + 0.5},y=${Y + 1},z=${dz + 0.5},distance=..2,nbt={Item:{components:{"minecraft:custom_data":{bm:"${K.item}"}}}}]`)) === 1);
    ok('...the follower gone, the box and the marker gone', (await cnt(PET(K, dx, dz))) === 0 && (await cnt(BOXI(dx, dz))) === 0 && (await cnt(MARK(dx, dz))) === 0);
    await run(`${O}kill @e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..30]`); await run('clear TestRat');

    // ---- a stand wearing something: refused
    const hx = X, hz = Z;
    await putUp(K, hx, hz, ',equipment:{head:{id:"minecraft:iron_helmet",count:1}}'); await sleep(1500);
    ok('a stand wearing a helmet: refused (nothing goes up, the item kept)', (await cnt(PET(K, hx, hz))) === 0 && await has(K.item), A.bars.slice(-1).join('').slice(0, 100));
    ok('...and it says so', /Take everything off the stand first/.test(A.bars.join(' ')));
    await run(`${O}kill ${STAND(hx, hz)}`); await run('clear TestRat');
  }

  // ================================================================== EVERY ONE: up, held, its menu, down
  let i = 0;
  for (const k of sweep) {
    const K = KINDS[k]; const sx = X + 6 + (i % 3) * 4, sz = Z - 6; i++;
    await run(`${O}kill @e[type=minecraft:armor_stand,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..1]`);
    const up = await putUp(K, sx, sz) && await wait(6000, async () => (await cnt(PET(K, sx, sz))) === 1);
    if (!ok(`${k}: on the stand`, up, A.bars.slice(-1).join('').slice(0, 120))) { await run(`${O}kill @e[type=minecraft:armor_stand,x=${sx + 0.5},y=${Y + 1},z=${sz + 0.5},distance=..1]`); await sleep(1500); await run('clear TestRat'); continue; }
    await sleep(2500);
    ok(`${k}: ...held there (NoAI, on the stand)`, /1b/.test(await get(PET(K, sx, sz), 'NoAI')) && (await cnt(PET(K, sx, sz).replace('distance=..1.2', 'distance=..0.4'))) === 1,
       `NoAI ${await get(PET(K, sx, sz), 'NoAI')}; Pos ${await get(PET(K, sx, sz), 'Pos')} (stand at ${sx + 0.5} ${Y + 1} ${sz + 0.5})`);
    A.slot(1); await sleep(300);
    ok(`${k}: ...its menu`, await menu(sx, sz), D().slice(0, 100));
    if (bs().some(l => /^Size:/.test(l))) {
      // (the Lightbringer's companion size is her Ophanim wheel drawn small - the tag bm.lhcz - not her host's scale)
      const sc = k === 'lightbringer'
        ? async () => (/Test passed/.test(await run(`${O}execute if entity ${PET(K, sx, sz).replace(/]$/, ',tag=bm.lhcz]')}`)) ? 0.5 : 1)
        : async () => parseFloat(((await run(`${O}attribute ${PET(K, sx, sz)} minecraft:scale get`)).match(/is (-?[\d.]+)/) || [0, 'NaN'])[1]);
      const z0 = await sc(); await A.press(/^Size:/); await sleep(1500); const z1 = await sc();
      ok(`${k}: ...Size: companion (smaller)`, z1 < z0, `${z0} -> ${z1}`);
      await A.press(/^Size:/); await sleep(1500);
    }
    await A.press(/^Take them down/); await sleep(1500);
    ok(`${k}: ...taken down: the item back, the stand plain`, await has(K.item) && (await cnt(PET(K, sx, sz))) === 0 && /0b/.test(await get(STAND(sx, sz), 'Invisible')));
    await run(`${O}kill ${STAND(sx, sz)}`); await run('clear TestRat');
  }

  // tidy
  await run(`${O}kill @e[type=minecraft:armor_stand,x=${X},y=${Y},z=${Z},distance=..30]`); await run(`${O}kill @e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`${O}kill @e[type=minecraft:item_frame,tag=bm.t436f]`);
  await run('gamerule spawn_mobs true'); await run('clear TestRat');
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  await sleep(500); process.exit(pass === res.length ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
