// 3.2l: THE OLDER FOLLOWERS' IDLE FIDGETS, as a regular (non-op) player - the 20 followers on the life engine (life_old.py) each
// have two fidgets (life_styles.fidgets: a look round, and one of their own), played like a short arrival on themselves
// (life._fidgets): its host held a moment, its parts taken, then handed back in its rest pose.
//   FISHY        left standing by you, he starts one by himself (the real roll, from loop/second)
//   every one    each of its fidgets played (rcon picks which, to skip the wait): all its parts taken (an anchor, its host held),
//                then all handed back - the anchor gone, the host let go, every part its own again, none lost
// and nothing is left behind: no anchor.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const nbt = async (sel, path) => (await run(`${O}data get entity ${sel} ${path}`)).replace(/^.*?has the following entity data: /, '');
  const use = async (slot, sneak = false) => { A.slot(slot); await sleep(250); if (sneak) { A.input({ shift: true }); await sleep(200); } A.use(); await sleep(350); A.release(); if (sneak) { A.input({}); await sleep(150); } };
  const sneakMenu = async (slot) => { const n0 = A.dialogN.length; await use(slot, true); await wait(3000, async () => A.dialogN.length > n0); return A.dialogN.length > n0; };
  const at = async (x, y, z, yaw, pitch) => { await run(`${O}tp TestRat ${x} ${y} ${z} ${yaw} ${pitch}`); await wait(2000, async () => A.pos && Math.abs(A.pos.x - x) < 0.05 && Math.abs(A.pos.z - z) < 0.05); await sleep(300); };
  const X = 16820, Y = 100, Z = 16000;
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true'); await run('clear TestRat');
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`);
  await run(`${O}fill ${X - 14} ${Y} ${Z - 14} ${X + 14} ${Y} ${Z + 14} minecraft:stone`); await run(`${O}fill ${X - 14} ${Y + 1} ${Z - 14} ${X + 14} ${Y + 12} ${Z + 14} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run('kill @e[type=minecraft:marker,tag=bm.lfa]');
  await sleep(800);
  await at(X + 0.5, Y + 1, Z + 0.5, 0, 0);

  const FOL = [
    { W: 'apo', item: 'apo_oath', ab: 'ap', name: 'Apophiss', home: /Back to my den/ },
    { W: 'tul', item: 'tul_coin', ab: 'tu', name: 'Tullius', home: /Back to the deep/ },
    { W: 'fishy', item: 'fy_bowl', ab: 'fy', name: 'Fishy', home: /Back to the Cabinet/ },
    { W: 'omega', item: 'om_monocle', ab: 'om', name: 'Omega', home: /Back to the palace/ },
    { W: 'ashur', item: 'ashur_cinder', ab: 'as', name: 'Ashur', home: /Fine, FINE/ },
    { W: 'chef', item: 'chef_ladle', ab: 'kk', name: 'The Chef', home: /return to my stove/ },
    { W: 'neighbor', item: 'neighbor_baton', ab: 'nb', name: 'The Neighbor', home: /practise my scales/ },
    { W: 'dennis', item: 'dw_horn', ab: 'dw', name: 'Dennis', home: /Mind the gold/ },
    { W: 'pistachio', item: 'pi_cloche', ab: 'pi', name: 'Pistachio', home: /wipe your feet/ },
    { W: 'cecil', item: 'cecil_gem', name: 'Cecil', home: /hexing to do/, pet: 'bm.cecilpet', parts: 'bm.cpet', cd: 'bm.cpcd' },
    { W: 'emma', item: 'emma_ribbon', name: 'Emma', home: /Bye-bye/, host: 'cat', pet: 'bm.emmapet', parts: 'bm.emp', cd: 'bm.emcd' },
    { W: 'celi', item: 'celi_charm', name: 'Celi', home: /needs stabbing/, pet: 'bm.celipet', parts: 'bm.cep', cd: 'bm.cecd' },
    { W: 'leo', item: 'leo_crest', name: 'Leo', home: /Heading back/, pet: 'bm.leopet', parts: 'bm.lep', cd: 'bm.lecd' },
    { W: 'frog', item: 'frog_signet', name: 'The Frog with Mustache', home: /To my hut/, pet: 'bm.frogpet', parts: 'bm.lf_fg', cd: 'bm.fgcd' },
    { W: 'donado', item: 'donado_tag', name: 'Donado', home: /off home/, pet: 'bm.donado', parts: 'bm.lf_dn', cd: 'bm.dncd' },
    { W: 'zib', item: 'donadian_medal', name: 'Zib', home: /Beaming up/, pet: 'bm.zibpet', parts: 'bm.zbr', cd: 'bm.zbcd' },
    { W: 'kw', item: 'kw_spark', name: 'KillerWatt', home: /goes home/, pet: 'bm.kxpet', parts: 'bm.kxp_pet', cd: 'bm.kxcd' },
    { W: 'wil', item: 'wilfrey_locket', name: 'Wilfrey', home: /Rest well/, pet: 'bm.wilfrey', parts: 'bm.wil_body', cd: 'bm.wlcd', ptype: 'minecraft:wither_skeleton', pre: ['scoreboard players set TestRat bm.conqb 6'] },
    { W: 'pearl', item: 'pearl_card', name: 'Pearlman', home: /appraisal/, host: 'cat', pet: 'bm.pmpet', parts: 'bm.pmd', nofaint: true },   // (he can't be hurt: no faint)
    { W: 'demo', item: 'demo_seal', name: 'Democratus', home: /storm calls me back/, pet: 'bm.dmpet', parts: 'bm.dmp', cd: 'bm.dmcd' },
  ];
  for (const F of FOL.filter(f => !process.env.ONLY || process.env.ONLY.split(',').includes(f.W))) {
    const PTY = F.ptype || 'minecraft:item_display', PETT = F.pet || `bm.${F.ab}pet`, PT = F.parts || `bm.${F.ab}p_pet`, CD = F.cd || `bm.${F.ab}cd`, HOST = `minecraft:${F.host || 'wolf'}`;
    const PET = `@e[type=${HOST},tag=${PETT},limit=1]`;
    const PARTS = `@e[type=${PTY},tag=${PT},x=${X},y=${Y},z=${Z},distance=..40]`;
    const ANCHOR = `@e[type=minecraft:marker,tag=bm.lfa_${F.W}]`;
    await run('time set 6000'); await run('effect give TestRat minecraft:resistance 900 4 true');      // (by day, every one: the run is long)
    await run(`${O}kill @e[type=#bm:hostile,x=${X},y=${Y},z=${Z},distance=..40]`);
    await run(`kill @e[type=${HOST},tag=${PETT}]`); await run(`scoreboard players set TestRat ${CD} 0`);
    for (const c of F.pre || []) await run(c);
    await run('clear TestRat'); await run(`loot replace entity TestRat hotbar.0 loot bm:items/${F.item}`); await sleep(600);
    await at(X + 0.5, Y + 1, Z + 0.5, 0, 0);
    console.log(`---- ${F.name}`);
    await use(0);
    await wait(3000, async () => (await cnt(PET)) === 1);
    await wait(6000, async () => (await cnt(ANCHOR)) === 0);
    await sleep(2500);
    const n0 = await cnt(PARTS);
    ok(`${F.name}: called and standing by you (its parts ${n0})`, (await cnt(PET)) === 1 && n0 > 0, `hosts ${await cnt(PET.replace(',limit=1', ''))} ${await run(`data get entity ${PET} Pos`)}`);
    if (F.W === 'fishy') {
      const t0 = Date.now();
      const on = await wait(150000, async () => (await cnt(`@e[type=minecraft:marker,tag=bm.lfa_${F.W},scores={bm.lfm=10..11}]`)) === 1, 250);   // (a fidget's anchor: moment 10 or 11)
      ok(`${F.name}: left standing by you, he fidgets by himself (in ${((Date.now() - t0) / 1000).toFixed(0)}s)`, on);
      await wait(5000, async () => (await cnt(ANCHOR)) === 0); await sleep(1000);
    }
    for (const k of [10, 11]) {
      await wait(5000, async () => (await cnt(ANCHOR)) === 0);      // (a fidget of its own just begun: let it finish first)
      await run(`${O}execute as ${PET} at @s run function bm:life/${F.W}/fidget`);
      await run(`${O}scoreboard players set ${ANCHOR} bm.lfm ${k}`);
      await sleep(300);
      const held = /1b/.test(await nbt(PET, 'NoAI')), taken = await cnt(`@e[type=${PTY},tag=${PT},tag=bm.lfp]`);
      ok(`${F.name}: fidget ${k - 9} plays - an anchor, its host held, all its parts taken`, (await cnt(ANCHOR)) === 1 && held && taken === n0, `anchor ${await cnt(ANCHOR)}, held ${held}, taken ${taken}/${n0}`);
      const done = await wait(5000, async () => (await cnt(ANCHOR)) === 0);
      await sleep(400);
      const n1 = await cnt(PARTS);
      ok(`${F.name}: ...and it ends - the host let go, every part handed back`, done && !/1b/.test(await nbt(PET, 'NoAI')) && (await cnt(`@e[type=${PTY},tag=${PT},tag=bm.lfp]`)) === 0 && n1 === n0 && (await cnt(PET)) === 1,
         `done ${done}, NoAI ${await nbt(PET, 'NoAI')}, parts ${n0} -> ${n1}, hosts ${await cnt(PET.replace(',limit=1', ''))} ${await run(`data get entity ${PET} Pos`)}`);
      await sleep(600);
    }
    await run(`kill @e[type=${HOST},tag=${PETT}]`); await run(`${O}kill ${PARTS}`); await sleep(600);
  }
  ok('nothing left anywhere: no life anchor', (await cnt('@e[type=minecraft:marker,tag=bm.lfa]')) === 0);
  await run('clear TestRat');
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`); process.exit(f ? 1 : 0);
})();
