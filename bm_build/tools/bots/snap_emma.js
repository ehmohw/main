// (a tool, not a test) Snapshot Wraithfire Emma's parts as the server has them - for tools/preview/emma_styles.py's renders.
// Stage as t432 does: a regular player calls her with her ribbon and gives her the Wraithfire Heart; then every part's model,
// transformation and place (relative to her host) is written to ../preview/emma_wf_parts.json.
const { bot, rcon, sleep } = require('./lib_resp');
const fs = require('fs');
(async () => { const R = await rcon(); const run = c => R.run(c);
  const O = 'execute in minecraft:overworld run ', X = 22600, Y = 120, Z = 22600;
  const EM = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]';
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`); await sleep(1500);
  await run(`${O}fill ${X - 20} ${Y} ${Z - 20} ${X + 20} ${Y} ${Z + 20} minecraft:stone`);
  await run(`${O}fill ${X - 20} ${Y + 1} ${Z - 20} ${X + 20} ${Y + 10} ${Z + 20} minecraft:air`);
  const A = await bot('TestRat'); await sleep(800); await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(1200); A.stand();
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('time set 6000');
  await run(`kill ${EM.replace(',limit=1', '')}`); await run('scoreboard players reset TestRat bm.emcd'); await run('scoreboard players set TestRat bm.emws 0');
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await run('loot replace entity TestRat hotbar.1 loot bm:items/wraithfire_heart');
  A.slot(0); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(6000);
  const m = (await run(`${O}data get entity ${EM} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/);
  const h = m.slice(1).map(v => ((+v) >>> 0).toString(16).padStart(8, '0')).join('');
  const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
  const e = Object.values(A.ents).find(e => e.objectUUID === u);
  A.slot(1); await sleep(300); A.interact(e.entityId); await sleep(8000);
  const num = s => (s.match(/-?[\d.]+(?:E-?\d+)?/gi) || []).map(Number);
  const pos = num((await run(`data get entity ${EM} Pos`)).replace(/^.*data: /, ''));
  const parts = {};
  for (const p of ['head', 'body', 'arml', 'armr', 'legl', 'legr', 'wingl', 'wingr', 'winglo', 'wingro']) {
    const sel = `@e[type=minecraft:item_display,tag=bm.ep_${p},sort=nearest,limit=1]`;
    const g = async k => (await run(`execute at ${EM} run data get entity ${sel} ${k}`)).replace(/^.*data: /, '');
    const tf = await g('transformation');
    const grab = k => num((tf.match(new RegExp(k + ': \\[([^\\]]*)\\]')) || [0, ''])[1]);
    parts[p] = { model: ((await g('item.components."minecraft:item_model"')).match(/"([\w:\/]+)"/) || [0, ''])[1],
                 pos: num(await g('Pos')).map((v, i) => v - pos[i]), rot: num(await g('Rotation')),
                 left: grab('left_rotation'), right: grab('right_rotation'), scale: grab('scale'), translation: grab('translation') };
  }
  fs.writeFileSync(__dirname + '/../preview/emma_wf_parts.json', JSON.stringify({ host: pos, parts }, null, 1));
  console.log(JSON.stringify(parts).slice(0, 600));
  await run(`kill ${EM.replace(',limit=1', '')}`); await run('scoreboard players set TestRat bm.emwf 0'); await run('scoreboard players set TestRat bm.emst 0');
  await run(`${O}forceload remove ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`); process.exit(0);
})().catch(e => { console.error(e); process.exit(2); });
