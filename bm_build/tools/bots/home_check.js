// What they do with what's in their room (mod life/Care, Size, Rooms.JUNK): teeth, a wash at the cauldron, weights, cooking at a furnace and a campfire, throwing something of their own out; and noticing the room's bigger or smaller (furniture along a wall doesn't count).
// The modded server only. BM_PORT, BM_RCON, BM_BOT; [care,loo,cards,trash,size]
const { bot, rcon, sleep } = require('./lib_resp'); const fs = require('fs'), path = require('path');
(async () => {
  const N = process.env.BM_BOT || 'HomeRat', only = process.argv[2] ? process.argv[2].split(',') : null, want = k => !only || only.includes(k), X = 37000, Y = -60, Z = 3000, near = `execute positioned ${X} ${Y} ${Z} run `, me = `execute as ${N} at @s run `;
  const R = await rcon(), run = c => R.run(c); let bad = 0; const ok = (n, g, w) => { if (!g) bad++; console.log((g ? 'PASS ' : 'FAIL ') + n + (w ? '  -- ' + String(w).slice(0, 260) : '')); };
  const dir = path.join(__dirname, '../../mod/src/main/resources/data/bmcompanion/'), clean = s => String(s).toLowerCase().replace(/[^a-z]+/g, ' ').trim(), T = {};
  for (const f of ['zoomies.txt', 'abode.txt']) { let w = ''; for (const l of fs.readFileSync(dir + f, 'utf8').split('\n')) { const m = l.match(/^@(\w+)/); if (m) w = m[1]; else if (/^[\w.]+: /.test(l) && w) { const i = l.indexOf(':'); T[w + '|' + l.slice(0, i)] = l.slice(i + 1).split(' | ').map(x => clean(x.split(/\{\w+\}/).sort((a, b) => b.length - a.length)[0])); } } }
  await run('whitelist off'); const A = await bot(N); await sleep(800); A.stand(); await run(`gamemode creative ${N}`); await run('gamerule advance_time false'); await run('time set 1000'); await run('weather clear'); await run('difficulty peaceful'); await run('tick rate 40');
  const heard = async (key, ms) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { for (const k of ['emma', 'leo']) for (const l of T[k + '|' + key] || []) { const g = [...A.chats, ...A.bars].find(c => l.length > 5 && clean(c).includes(l)); if (g) return String(g); } await sleep(150); } return ''; }, clear = () => { A.chats.length = A.bars.length = 0; };
  const town = async (k, n = 60) => { let r = ''; for (let i = 0; i < n; i++) { r = await run(me + 'bmcompanion town ' + k); if (/: yes/.test(r)) return r.trim(); await sleep(400); } return r.trim(); };
  const shell = async (x0, x1, top = 4) => { await run(`fill ${X - 9} ${Y - 1} ${Z - 7} ${X + 9} ${Y + 7} ${Z + 7} air`); await run(`fill ${X - 9} ${Y - 1} ${Z - 7} ${X + 9} ${Y - 1} ${Z + 7} oak_planks`); await run(`fill ${x0} ${Y} ${Z - 5} ${x1} ${Y + top} ${Z + 5} oak_planks hollow`); await run(`fill ${x0 + 1} ${Y} ${Z - 4} ${x1 - 1} ${Y + top - 1} ${Z + 4} air`); };
  await run(`tp ${N} ${X} ${Y + 12} ${Z}`); await sleep(1500); await run(`${near}kill @e[type=item_frame,distance=..24]`); await sleep(2500); await shell(X - 6, X + 6);
  for (const [b, x, z] of [['water_cauldron[level=3]', 4, 4], ['furnace[facing=west]', 5, 0], ['chest[facing=east]', -5, 3], ['lantern', 0, -4], ['red_bed[part=head,facing=north]', -4, -4], ['red_bed[part=foot,facing=north]', -4, -3]]) await run(`setblock ${X + x} ${Y} ${Z + z} ${b}`);
  await run(`tp ${N} ${X} ${Y} ${Z} 0 0`); for (const [i, [k, n]] of [['emma', 'Emma'], ['leo', 'Leo']].entries()) { await run(`advancement grant ${N} only bm:met/${k}`); await sleep(200); await run(`summon item_frame ${X - 1 + 2 * i} ${Y + 1} ${Z - 4} {Facing:3b,Item:{id:"minecraft:paper",count:1,components:{"minecraft:custom_name":"${n}'s Room"}}}`); }
  const has = async t => /passed|count/i.test(await run(`${near}execute if entity @e[tag=bm.${t},tag=bm.rmpet,distance=..14]`)); for (let i = 0; i < 60 && !(await has('emmapet') && await has('leopet')); i++) await sleep(500); ok('both at home', await has('emmapet') && await has('leopet')); await sleep(6000);
  if (want('care')) {
    for (const [k, key, n] of [['teeth', 'sc.teeth', 'teeth'], ['clean', 'sc.clean', 'a wash at the cauldron'], ['lift', 'sc.lift', 'weights'], ['grill', 'sc.cook', 'cooking at a furnace']]) { let r = '', g = ''; for (let i = 0; i < 4 && !g; i++) { clear(); r = await town(k); g = await heard(key, 7000); } ok(n, g, r + ' ' + g); }
    await run(`setblock ${X + 5} ${Y} ${Z} campfire`); await sleep(5000); let r = '', g = ''; for (let i = 0; i < 4 && !g; i++) { clear(); r = await town('grill'); g = await heard('sc.cook', 7000); } ok('and at a campfire', g, r + ' ' + g); await run(`setblock ${X + 5} ${Y} ${Z} air`);
    ok('the water is all there', /passed|count/i.test(await run(`execute if block ${X + 4} ${Y} ${Z + 4} water_cauldron[level=3]`)));
  }
  if (want('loo')) {
    // (a trapdoor on a cauldron: gone to and stood at, and no longer a sink)
    const C = `${X + 4} ${Y} ${Z + 4}`, at = async () => /passed|count/i.test(await run(`execute positioned ${X + 4.5} ${Y} ${Z + 4.5} if entity @e[tag=bm.rmpet,tag=bm.lfz,distance=..1.6]`));
    for (const [n, b] of [['full', 'water_cauldron[level=3]'], ['empty', 'cauldron']]) {
      await run(`setblock ${C} ${b}`); await run(`setblock ${X + 4} ${Y + 1} ${Z + 4} oak_trapdoor`); await sleep(5000); const w = await town('clean', 3); ok(`${n}, with a lid: nobody washes in it`, !/: yes/.test(w), w);
      let r = '', g = false; for (let i = 0; i < 4 && !g; i++) { r = await town('loo'); for (let k = 0; k < 40 && !g; k++) { g = await at(); await sleep(150); } } ok(`${n}, with a lid: somebody goes`, g, r); await sleep(9000); ok('and is done with it', !(await at()));
    }
    await run(`setblock ${X + 4} ${Y + 1} ${Z + 4} air`); await sleep(5000); const r = await town('loo', 3); ok('no lid, no toilet', !/: yes/.test(r), r); await run(`setblock ${C} water_cauldron[level=3]`);
  }
  if (want('cards')) {
    // (a hand of cards each: a fan of three and one to play, held in front, and all of it under the chin)
    await sleep(3000); const at = `execute positioned ${X} ${Y} ${Z} run `, sel = 'type=item_display,tag=bm.lifeprop,distance=..14', n = async () => +((await run(`${at}execute if entity @e[${sel},nbt={item:{id:"minecraft:paper"}}]`)).match(/count: (\d+)/i) || [0, 0])[1];
    let r = '', k = 0; for (let i = 0; i < 4 && k !== 8; i++) { r = await run(me + 'bmcompanion athome game'); for (let j = 0; j < 50 && k !== 8; j++) { await sleep(200); k = await n(); } } await sleep(1500); k = await n(); ok('four cards each', k === 8, `${k}; ${r}`);
    const high = []; for (let j = 0; j < 12; j++) { for (const y of (await run(`${at}execute as @e[${sel},nbt={item:{id:"minecraft:paper"}}] run data get entity @s Pos[1]`)).matchAll(/data: (-?[\d.]+)d/g)) high.push(+y[1] - Y); await sleep(250); }
    ok('held between the waist and the chin', high.length > 40 && Math.min(...high) > 0.4 && Math.max(...high) < 1.25, `${high.length} looks, ${Math.min(...high).toFixed(2)} to ${Math.max(...high).toFixed(2)}`);
  }
  if (want('trash')) {
    const L = `${X - 5} ${Y} ${Z + 3}`, box = async () => { const o = { mine: [], stone: 0, raw: [] }; for (let k = 0; k < 27; k++) { const s = await run(`data get block ${L} Items[{Slot:${k}b}]`); const m = s.match(/bmb: "(\w+:\d+)/); if (m) { o.mine.push(m[1]); o.raw.push(s); } else if (/cobblestone/.test(s)) o.stone++; } return o; };
    let b = await box(); for (let i = 0; i < 40 && b.mine.length < 1; i++) { await sleep(1500); b = await box(); }
    // (what's been put away by now may be nothing but keepsakes, and nobody throws those out: so here's something they would)
    const own = (JSON.stringify(b.raw).match(/\w+:\d+:(\w{8})/) || [])[1]; for (const [k, m] of [[24, 'emma:3'], [25, 'leo:4']]) await run(`item replace block ${L} container.${k} with paper[custom_data={bmb:"${m}:${own}"}]`); await sleep(2500); const used = new Set(); for (let k = 0; k < 26; k++) if (!/has the following/.test(await run(`data get block ${L} Items[{Slot:${k}b}]`))) await run(`item replace block ${L} container.${k} with cobblestone`);
    const was = await box(); clear(); const r = await town('trash', 20), g = await heard('bl.toss', 9000); await sleep(1500); const is = await box(), gone = was.mine.filter(x => !is.mine.includes(x)); ok('one of its own goes, and nothing of yours', gone.length === 1 && is.stone === was.stone, `${r}: ${was.mine.length} of theirs, ${gone} went; cobblestone ${was.stone} to ${is.stone}; ${g}`); ok('with a word about it', g, g);
  }
  if (want('size')) {
    const size = async () => (await run(me + 'bmcompanion town size')).trim(); await sleep(3000); const s0 = await size();
    await run(`fill ${X + 5} ${Y} ${Z - 4} ${X + 5} ${Y + 3} ${Z + 3} bookshelf`); await run(`fill ${X} ${Y} ${Z + 1} ${X + 1} ${Y + 1} ${Z + 2} oak_planks`); await sleep(9000); clear(); const s1 = await size(); ok('shelves from floor to ceiling, and a counter: the same room', !/smaller|bigger/.test(s1) && s1 === s0, s0 + ' / ' + s1);
    await run(`fill ${X + 3} ${Y} ${Z - 4} ${X + 3} ${Y + 3} ${Z + 4} oak_planks`); clear(); let g = await heard('sz.shrink', 30000); ok('a wall brought in: smaller', g, (await size()) + ' ' + g); await sleep(3000);
    await run(`fill ${X + 3} ${Y} ${Z - 4} ${X + 3} ${Y + 3} ${Z + 4} air`); await run(`fill ${X + 5} ${Y} ${Z - 4} ${X + 5} ${Y + 3} ${Z + 3} air`); clear(); g = await heard('sz.grow', 30000); ok('and out again: bigger', g, (await size()) + ' ' + g); await sleep(3000);
    await run(`fill ${X - 5} ${Y + 2} ${Z - 4} ${X + 5} ${Y + 2} ${Z + 4} oak_planks`); clear(); g = await heard('sz.shrink', 30000); ok('the ceiling brought down: smaller', g, (await size()) + ' ' + g);
  }
  console.log(bad ? bad + ' FAILED' : 'ALL PASS'); await run('tick rate 20'); process.exit(bad ? 1 : 0);
})();
