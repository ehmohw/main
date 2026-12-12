// t447 (3.4k): Emma's Wraithfire form from the Partner Wheel - the owner: "i can't seem to activate Emma's wraithfire form when I
// open her settings from the quick access wheel". A regular (non-op) player whose client has the mod: Emma called with her ribbon,
// handed the Wraithfire Heart (right-clicked holding it), her ribbon put on the wheel; her menu opened from the wheel (her row's
// Menu, as the wheel's right-click sends it), ⚙ Settings, "Ethereal / Wraithfire form": she stays ethereal (bm.emst 1); pressed
// again: off. The same from her ribbon's own menu (sneak + use), for comparison.
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 200) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 23400, Y = 120, Z = 23400;
  let EM = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const pos = async (sel) => { const m = (await run(`${O}data get entity ${sel} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const dist = (a, b) => a && b ? Math.hypot(a[0] - b[0], a[2] - b[2]) : 999;
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);

  await run('gamerule spawn_mobs false');      // (no mob spawned in the dark under the floor for her to go after (⚔) - put back after)
  await run(`${O}forceload add ${X - 48} ${Z - 48} ${X + 48} ${Z + 48}`); await sleep(1500);
  await run(`${O}fill ${X - 45} ${Y} ${Z - 20} ${X + 45} ${Y} ${Z + 20} minecraft:stone`);
  for (let y = Y + 1; y <= Y + 9; y += 3) await run(`${O}fill ${X - 45} ${y} ${Z - 20} ${X + 45} ${y + 2} ${Z + 20} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..60]`); await run(`kill ${EM.replace(',limit=1', '')}`);
  const A = await bot('WfRat'); await sleep(800);
  const tp = async (x, z, yaw = 0, pitch = 0) => { await run(`${O}tp WfRat ${x} ${Y + 1} ${z} ${yaw} ${pitch}`); await sleep(500); };
  await tp(X + 0.5, Z + 0.5); await sleep(800); A.stand();
  // (the mod's channel, as a modded client has it: the crew feed and the screens come in; asks go out)
  const feeds = [], screens = [];
  A.on('custom_payload', (p) => { if (p.channel !== 'bmcompanion:show') return;
    try { const t = nbt.simplify(nbt.protos.big.parsePacketBuffer('anonymousNbt', p.data).data);
      if (t.screen === 'crew') feeds.push({ at: Date.now(), ...t }); else screens.push(t); } catch (e) {} });
  A.write('custom_payload', { channel: 'minecraft:register', data: Buffer.from('bmcompanion:show\0bmcompanion:ask') });
  const ask = (o) => { const v = { type: 'compound', name: '', value: {} };
    for (const [k, x] of Object.entries(o)) v.value[k] = typeof x === 'number' ? { type: 'int', value: x } : { type: 'string', value: String(x) };
    A.write('custom_payload', { channel: 'bmcompanion:ask', data: nbt.protos.big.createPacketBuffer('anonymousNbt', v) }); };
  const last = () => feeds.length && Date.now() - feeds[feeds.length - 1].at < 1500 ? feeds[feeds.length - 1] : null;
  const emma = () => { const f = last(); return f && (f.f || []).find(e => e.key === 'emma'); };
  const eidOf = async sel => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => ((+v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
    const e = Object.values(A.ents).find(e => e.objectUUID === u); return e ? e.entityId : null; };

  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('WfRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival WfRat'); await run('clear WfRat'); await run('effect give WfRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('difficulty normal'); await run('scoreboard players set WfRat bm.pw0 0'); await run('scoreboard players reset WfRat bm.emcd');      // (a fresh start: the wheel empty of her ribbon, her rest over)
  await run('loot replace entity WfRat hotbar.0 loot bm:items/emma_ribbon'); await sleep(400);
  A.slot(0); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(600);
  ok('Emma called with her ribbon (as a player)', await wait(15000, async () => (await cnt(EM)) === 1));
  await sleep(4000); A.slot(8); await sleep(200);


  const pid = +((await run('scoreboard players get WfRat bm.pid')).match(/has (-?\d+)/) || [0, -9])[1];
  EM = `@e[type=minecraft:cat,tag=bm.emmapet,scores={bm.pid=${pid}},limit=1]`;
  const emst = async () => +(((await run('scoreboard players get WfRat bm.emst')).match(/has (-?\d+)/) || [0, 0])[1]);
  // the heart, handed over as a player does: held, Emma right-clicked
  await run('loot replace entity WfRat hotbar.2 loot bm:items/wraithfire_heart'); await run(`${O}tp ${EM} ${X + 0.5} ${Y + 1} ${Z + 2.0}`);
  await run(`${O}data merge entity ${EM} {NoAI:1b}`); await sleep(800);
  A.slot(2); await sleep(300); const eid = await eidOf(EM); if (eid) A.interact(eid); await sleep(1500);
  await run(`${O}data merge entity ${EM} {NoAI:0b}`);
  ok('Emma holds the Wraithfire Heart (bm.emwf 1)', /has 1/.test(await run('scoreboard players get WfRat bm.emwf')), await run('scoreboard players get WfRat bm.emwf'));
  await run('scoreboard players set WfRat bm.emst 0');
  // ---- from her ribbon's menu (sneak + use)
  const D = () => JSON.stringify(A.dialogN[A.dialogN.length - 1] || '');
  const labels = () => (D().match(/"label":\{[^}]*?"text":"[^"]*"/g) || []).map(x => x.replace(/.*"text":"/, '').replace(/"$/, '')).join(' | ');
  A.slot(0); await sleep(250); A.input({ shift: true }); await sleep(250); let n0 = A.dialogN.length; A.use(); await sleep(300); A.release(); await sleep(250); A.input({});
  await wait(3000, async () => A.dialogN.length > n0);
  ok('her ribbon, sneak + use: her menu', A.dialogN.length > n0, D().slice(0, 120));
  await A.press(/Settings/); await sleep(600);
  ok('...⚙ Settings: the form switch there', /Wraithfire Form: on|Stay ethereal/.test(D()), labels().slice(0, 600));
  await A.press(/Wraithfire Form: on|Stay ethereal/); await sleep(1200);
  ok('...pressed: she stays ethereal (bm.emst 1)', (await emst()) === 1, `emst ${await emst()}`);
  await run('scoreboard players set WfRat bm.emst 0'); await sleep(300);
  // ---- from the wheel
  await run('loot replace entity WfRat hotbar.4 loot bm:items/pwheel'); await sleep(2200);
  A.slot(0); await sleep(250); A.swap(); await sleep(400); A.slot(4); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(1200);
  ok('her ribbon on the wheel', /has 1/.test(await run('scoreboard players get WfRat bm.pw0')));
  screens.length = 0; ask({ op: 'pw_list' }); await sleep(1000);
  const pl = screens.find(s => s.screen === 'partners'); const acts = pl ? pl.acts || [] : [];
  const txt = a => JSON.stringify(a); const cmdOf = a => { const m = String(txt(a)).match(/trigger bm\.act set \d+/); return m ? m[0] : ''; };
  const menu = acts.find(a => /Menu/.test(txt(a)) && /Emma/.test(txt(a)));
  ok('the wheel\'s list: Emma\'s Menu', !!menu, acts.map(a => txt(a).slice(0, 80)).join(' | ').slice(0, 300));
  n0 = A.dialogN.length; if (menu) ask({ op: 'pw_do', cmd: cmdOf(menu) });
  await wait(3000, async () => A.dialogN.length > n0);
  ok('...her menu, from the wheel', A.dialogN.length > n0, D().slice(0, 160));
  await A.press(/Settings/); await sleep(600);
  ok('...⚙ Settings: the form switch there', /Wraithfire Form: on|Stay ethereal/.test(D()), labels().slice(0, 600));
  await A.press(/Wraithfire Form: on|Stay ethereal/); await sleep(1200);
  ok('...pressed: she stays ethereal (bm.emst 1)', (await emst()) === 1, `emst ${await emst()}; ${A.chats.slice(-2).join(' | ').slice(0, 200)}`);
  await A.press(/Wraithfire Form: on|Stay ethereal/); await sleep(1200);
  ok('...pressed again: off (bm.emst 0)', (await emst()) === 0, `emst ${await emst()}`);
  // (her heart back, Emma home: as it was)
  await run('scoreboard players set WfRat bm.emwf 0'); await run(`${O}execute as ${EM.replace(',limit=1', '')} run tp @s ~ -300 ~`);
  await run('clear WfRat'); await run('gamerule spawn_mobs true'); await run(`${O}forceload remove ${X - 48} ${Z - 48} ${X + 48} ${Z + 48}`);
  console.log(`${res.filter(x => x).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})();
