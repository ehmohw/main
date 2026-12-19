// t455 (3.4m): A FOLLOWER WALKS IN (life.py's arrive, the mod's life/Arrivals). The owner: followers should "arrive a few blocks
// out, not on the player", and they "float when arriving". A regular (non-op) player calls Bender with his ball; rcon sets the
// stage only (a floor; a closed stone cell). Run it on both servers - it reads #present bm.mod and expects each side's way:
//   WITH THE MOD (BM_PORT=25566 BM_RCON=25576)
//     OPEN GROUND   Bender is set down a few strides in front of you (3.4t; 4-9 blocks, on the floor, his AI on - not held), his body with
//                   him; he runs to you (within 3.5 blocks in 6 s), his body on its place as he comes
//     A CLOSED CELL no spot in front of you: his own entrance instead (held: bm.lfh, NoAI), then free
//   WITHOUT IT (the plain server, BM_PORT=25565 BM_RCON=25575): his own entrance, as ever (held by you: bm.lfh, NoAI). Also run on a
//   copy of the modded world opened on the plain server (the mod removed): it loads with no errors, and the same holds.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const NM = 'Walk' + (Date.now() % 100000);
  const O = 'execute in minecraft:overworld run ';
  const X = 27100, Y = 120, Z = 25600;
  const BV = '@e[type=minecraft:wolf,tag=bm.bvpet,limit=1,sort=nearest]';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const pos = async (sel) => { const m = (await run(`${O}data get entity ${sel} Pos`)).match(/\[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const tags = async (sel) => await run(`${O}tag ${sel} list`);
  const noAI = async () => /NoAI.*1b|: 1b/.test(await run(`${O}data get entity ${BV} NoAI`));
  const modOn = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? 0) === 1;
  console.log(modOn ? '---- with the mod' : '---- without the mod');
  const A = await bot(NM); await sleep(1000);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(1500);
  await run(`${O}fill ${X - 12} ${Y} ${Z - 12} ${X + 12} ${Y} ${Z + 12} minecraft:stone`); await run(`${O}fill ${X - 12} ${Y + 1} ${Z - 12} ${X + 12} ${Y + 6} ${Z + 12} minecraft:air`);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(800); A.stand();
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`); await run(`effect give ${NM} minecraft:resistance 900 4 true`); await run('time set 6000');
  const call = async () => { await run('kill @e[tag=bm.bvpet]'); await run('kill @e[type=minecraft:item_display,tag=bm.bvp_pet]'); await sleep(500);
    await run(`scoreboard players set ${NM} bm.bvcd 0`); await run(`loot replace entity ${NM} hotbar.1 loot bm:items/bv_ball`); await sleep(300);
    A.slot(1); await sleep(250); A.use(); await sleep(300); A.release();
    return wait(4000, async () => (await cnt(BV)) === 1); };
  const me = [X + 0.5, Y + 1, Z + 0.5];
  const flat = (a, b) => Math.hypot(a[0] - b[0], a[2] - b[2]);

  ok('Bender called with his ball (open ground)', await call());
  await sleep(150);
  const p0 = await pos(BV), t0 = await tags(BV), held0 = /bm\.lfh/.test(t0);
  if (modOn) {
    ok('OPEN GROUND: set down a few strides off (4-9 blocks), not on you', p0 && flat(p0, me) >= 4 && flat(p0, me) <= 9.2, p0 && flat(p0, me).toFixed(2));
    ok('...in front of you, where you see him (3.4t: you face east: he is east of you)', p0 && p0[0] > me[0] + 2, p0 && p0.map(v => v.toFixed(1)).join(' '));
    ok('...on the floor', p0 && Math.abs(p0[1] - (Y + 1)) < 0.05);
    ok('...free to move (not held: no bm.lfh, his AI on)', !held0 && !(await noAI()), t0);
    ok('...his body with him (its body part within 1.5 blocks)', (await cnt(`@e[type=minecraft:item_display,tag=bm.bvp_body,x=${p0[0]},y=${p0[1]},z=${p0[2]},distance=..1.5]`)) === 1);
    let on = 0, n = 0;
    const there = await wait(6000, async () => {
      if (/passed|count: 1/i.test(await run(`${O}execute as ${BV} at @s positioned ~ ~0.6875 ~ if entity @e[type=minecraft:item_display,tag=bm.bvp_body,distance=..0.06]`))) on++; n++;
      const p = await pos(BV); return p && flat(p, me) < 3.5; });
    ok('he runs to you (within 3.5 blocks in 6 s)', there, (await pos(BV) || []).map(v => v.toFixed(1)).join(' '));
    ok('...his body on its place as he comes (>= 90%)', n >= 5 && on / n >= 0.9, `${on}/${n}`);
    // ---- A CLOSED CELL: nowhere to set him down
    await run(`${O}fill ${X - 1} ${Y + 1} ${Z - 1} ${X + 1} ${Y + 3} ${Z + 1} minecraft:stone hollow`);
    await run(`${O}setblock ${X} ${Y + 1} ${Z} minecraft:air`); await run(`${O}setblock ${X} ${Y + 2} ${Z} minecraft:air`);
    await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(500);
    ok('Bender called again, in a closed cell', await call());
    const heldC = await wait(1500, async () => /bm\.lfh/.test(await tags(BV)));
    ok('A CLOSED CELL: no spot - his own entrance instead (held: bm.lfh)', heldC, await tags(BV));
    ok('...and then free (his entrance over, within 4 s)', await wait(4000, async () => !/bm\.lfh/.test(await tags(BV)) && !(await noAI())));
    await run(`${O}fill ${X - 1} ${Y + 1} ${Z - 1} ${X + 1} ${Y + 3} ${Z + 1} minecraft:air`);
  } else {
    ok('WITHOUT THE MOD: his own entrance, as ever (held on you: bm.lfh)', held0, t0);
    ok('...by you (on you, or the pack\'s own few steps ahead when there\'s room - p291)', p0 && flat(p0, me) <= 3.5, p0 && flat(p0, me).toFixed(2));
    ok('...and then free (within 4 s)', await wait(4000, async () => !/bm\.lfh/.test(await tags(BV)) && !(await noAI())));
  }
  await run('kill @e[tag=bm.bvpet]'); await run(`clear ${NM}`);
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`);
  await sleep(500); process.exit(f ? 1 : 0);
})().catch(e => { console.error(e); process.exit(2); });
