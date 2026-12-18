// t459 (3.4n): PARTS PLACED BY THE COMPANION (modplace.py, body/Places). A rig's place function now moves only its root part,
// marks the rest (bm.mpg) and returns; the mod puts each marked part where the function's own lines would have. **The modded
// server only** (`BM_PORT=25566 BM_RCON=25576`).
//   EVERY TABLE   for each of the place functions taken over (data/bm/mod/places.json): a stand-in rig (one item display per
//                 part, tagged as the real one is) placed by the mod from a set spot and facing - every part lands where its
//                 table says (the offset ^x ^y ^z turned by the facing, within 0.002) and faces the facing plus its turn. (3.4r:
//                 the pack's own placing lines are gone - the Companion is required - so the table is the reference.)
//   NO LEFTOVERS  the marks are cleared (no bm.mpg scores left on any display)
//   AS A PLAYER   a regular player calls Bender with his ball: his parts sit on their places round him (mod placing)
const fs = require('fs'), path = require('path');
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 27300, Y = 120, Z = 25400;
  const flag = async () => +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', await wait(6000, async () => (await flag()) === 1));
  const T = JSON.parse(fs.readFileSync(path.join(__dirname, '../../out_p2/BlackMarket_DP/data/bm/mod/places.json'), 'utf8')).tables;
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  await wait(5000, async () => /passed/i.test(await run(`${O}execute if loaded ${X} ${Y} ${Z}`)));   // (the chunk ready before the first stand-in)
  await run(`${O}kill @e[type=minecraft:item_display,tag=t459]`);
  const BX = X + 0.37, BY = Y + 1.21, BZ = Z + 0.63, YAW = 37;
  // the selector tags every line of a table shares (from the function itself)
  const selOf = (f) => { const l = fs.readFileSync(path.join(__dirname, `../../out_p2/BlackMarket_DP/data/bm/function/${f}.mcfunction`), 'utf8').split('\n')[0];
    const tags = [...l.matchAll(/tag=([\w.]+)/g)].map(m => m[1]); return tags; };
  const num = s => +(s.match(/(-?[\d.E-]+)[df]?$/) || [])[1];
  const read = async (sel) => { const p = await run(`${O}data get entity ${sel} Pos`), r = await run(`${O}data get entity ${sel} Rotation[0]`);
    const m = p.match(/\[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]/); return m ? [+m[1], +m[2], +m[3], num(r)] : null; };
  const want = (p) => { const a = YAW * Math.PI / 180, [x, y, z] = p.o;      // (^x is left, ^z forward; yaw 0 faces +Z)
    return [BX + x * Math.cos(a) - z * Math.sin(a), BY + y, BZ + x * Math.sin(a) + z * Math.cos(a), YAW + (p.r || 0)]; };
  const place = async (t, sel) => {
    await run(`${O}tp @e[type=minecraft:item_display,tag=t459] ${X} ${Y + 3} ${Z} 0 0`);
    for (const s of sel) await run(`${O}tag @e[type=minecraft:item_display,tag=t459] add ${s}`);
    await run(`${O}execute positioned ${BX} ${BY} ${BZ} rotated ${YAW} 0 run function bm:${t.f}`);
    await sleep(160);
    for (const s of sel) await run(`${O}tag @e[type=minecraft:item_display,tag=t459] remove ${s}`);
    const out = [];
    for (const p of t.p) out.push(await read(`@e[type=minecraft:item_display,tag=t459,${p.t.map(g => 'tag=' + g).join(',')},limit=1]`));
    return out;
  };
  let bad = [], worst = 0, nparts = 0;
  for (const t of T) {
    const sel = selOf(t.f).filter(g => !t.p[0].t.includes(g));
    for (const p of t.p) await run(`${O}summon minecraft:item_display ${X} ${Y + 3} ${Z} {Tags:["t459",${p.t.map(g => `"${g}"`).join(',')}]}`);
    const b = await place(t, sel), a = t.p.map(want);
    for (let i = 0; i < t.p.length; i++) {
      nparts++;
      if (!a[i] || !b[i]) { bad.push(`${t.f}#${i} unread`); continue; }
      const d = Math.hypot(a[i][0] - b[i][0], a[i][1] - b[i][1], a[i][2] - b[i][2]);
      let dy = Math.abs(((a[i][3] - b[i][3]) % 360 + 540) % 360 - 180);
      worst = Math.max(worst, d);
      const moved = Math.hypot(b[i][0] - X, b[i][1] - Y - 3, b[i][2] - Z) > 0.01;
      if (d > 0.002 || dy > 0.05 || !moved) bad.push(`${t.f} ${t.p[i].t.join('+')}: ${d.toFixed(4)} / ${dy.toFixed(2)}deg${moved ? '' : ' (never placed)'}`);
    }
    await run(`${O}kill @e[type=minecraft:item_display,tag=t459]`);
  }
  ok(`every table (${T.length} rigs, ${nparts} parts): the mod puts each part where its table says`, bad.length === 0, bad.length ? bad.slice(0, 6).join('; ') : `worst ${worst.toFixed(5)}`);
  const mpg = (await run(`${O}execute as @e[type=minecraft:item_display] if score @s bm.mpg matches -2147483648.. run tag @s add t459m`), await run(`${O}execute if entity @e[tag=t459m]`));
  ok('no marks left behind (bm.mpg cleared)', !/count: [1-9]/i.test(mpg), mpg.slice(-40));
  await run(`${O}tag @e[tag=t459m] remove t459m`);
  // ---- as a player: Bender, called with his ball
  const NM = 'Place' + (Date.now() % 100000);
  const A = await bot(NM); await sleep(1000);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run(`${O}fill ${X - 6} ${Y} ${Z - 6} ${X + 6} ${Y} ${Z + 6} minecraft:stone`); await run(`${O}fill ${X - 6} ${Y + 1} ${Z - 6} ${X + 6} ${Y + 6} ${Z + 6} minecraft:air`);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(1200); A.stand && A.stand();
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`); await run('kill @e[tag=bm.bvpet]');
  await run(`loot replace entity ${NM} hotbar.1 loot bm:items/bv_ball`); await sleep(300);
  A.slot(1); await sleep(250); A.use(); await sleep(400); A.release();
  const BV = '@e[type=minecraft:wolf,tag=bm.bvpet,limit=1,sort=nearest]';
  ok('Bender called with his ball', await wait(5000, async () => /count: 1|passed/i.test(await run(`${O}execute if entity ${BV}`))));
  await sleep(3500); A.slot(8);
  const onPlace = async () => /passed|count: 1/i.test(await run(`${O}execute as ${BV} at @s positioned ~ ~0.6875 ~ if entity @e[type=minecraft:item_display,tag=bm.bvp_body,distance=..0.08]`));
  let on = 0; for (let k = 0; k < 20; k++) { if (await onPlace()) on++; await sleep(100); }
  ok('...his body sits on its place round him (the mod placing)', on >= 18, `${on}/20`);
  const legs = await run(`${O}execute as ${BV} at @s if entity @e[type=minecraft:item_display,tag=bm.bvp_legfl,distance=..1.2]`);
  ok('...and his legs are with him', /passed|count: 1/i.test(legs), legs.slice(-30));
  await run('kill @e[tag=bm.bvpet]'); await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
