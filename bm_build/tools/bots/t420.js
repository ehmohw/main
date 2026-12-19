// 3.3a: LIFE MOMENTS, as a regular (non-op) player - each follower's own arrival, faint and going home (life.py, life_styles.py).
// rcon sets the stage (a floor, the items, a cooldown cleared, a form or a size switched on, the knock-out blow). For each of
// four kinds of follower:
//   BLOO         plain: his claw used - he arrives (his anchor plays it, his host held still and unhurtable), then is let go,
//                every part his own again; sent home from his own menu - his line, his parts play it out, then gone; called
//                again and knocked out - he faints where he stood (his parts play it out), gone, the cooldown on
//   QUEEN PEARL  in her gown (bm.pqform 1): the moment plays the gown's poses (her parts carry the _r pose's transformation)
//   THE CAIRN    its body is block displays: they're moved with it, and taken with it when it goes - none left behind
//   THE REX      at full size (bm.rqcs 1): its moments play at full size (the anchor tagged bm.lfz)
//   and every older follower, brought onto the same engine (life_old.py), each in the way its body is built:
//     rigfol rigs      Apophiss, Tullius, Fishy, Omega, Ashur, the Chef, the Neighbor, Dennis, Pistachio, Pearlman (no faint: he
//                      can't be hurt - his entry skips it)
//     older art        Emma (on a cat), Celi, Leo, Democratus
//     hand-built       Cecil, KillerWatt (rigid mode: their own place and pose functions)
//     riders           the Frog with Mustache, Donado, Zib (their displays ride the wolf: off the seat for the moment, back on after)
//     a mob            Wilfrey (his wither skeleton moved, turned and sized; his locket staged awake, bm.conqb 6)
// and nothing is left behind: no anchor, no part, no block.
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
  const X = 16700, Y = 100, Z = 16000;
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  const MODDED = /has 1\b/.test(await run('scoreboard players get #present bm.mod'));   // (3.4p: the Companion is here)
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
    { W: 'bloo', item: 'bo_claw', ab: 'bo', name: 'Bloo', home: /Don't follow me/ },
    { W: 'pearlq', item: 'pq_pearls', ab: 'pq', name: 'Queen Pearl', home: /take our leave/, form: ['bm.pqform', 1] },
    { W: 'cairn', item: 'waystone_heart', ab: 'ax', name: 'The Cairn', home: /Someone came this way/, blocks: 'bm.axb' },
    { W: 'rex', item: 'atomic_whistle', ab: 'ry', name: 'The Atomic Rex', home: /stomps off home/, size: ['bm.rqcs', 'bm.rqcz'] },
    // the older followers (life_old.py)
    { W: 'apo', item: 'apo_oath', ab: 'ap', name: 'Apophiss', home: /Back to my den/ },
    { W: 'tul', item: 'tul_coin', ab: 'tu', name: 'Tullius', home: /Back to the deep/ },
    { W: 'fishy', item: 'fy_bowl', ab: 'fy', name: 'Fishy', home: /Back to the Cabinet/ },
    { W: 'omega', item: 'om_monocle', ab: 'om', name: 'Omega', home: /Back to the palace/ },
    { W: 'ashur', item: 'ashur_cinder', ab: 'as', name: 'Ashur', home: /Fine, FINE/ },
    { W: 'chef', item: 'chef_ladle', ab: 'kk', name: 'The Chef', home: /return to my stove/ },
    { W: 'neighbor', item: 'neighbor_baton', ab: 'nb', name: 'The Neighbor', home: /practise my scales/ },
    { W: 'dennis', item: 'dw_horn', ab: 'dw', name: 'Dennis', home: /Mind the gold/ },
    { W: 'pistachio', item: 'pi_cloche', ab: 'pi', name: 'Pistachio', home: /wipe your feet/ },
    // the oldest rigs: their own tag names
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
    const ANCHOR = `@e[type=minecraft:marker,tag=bm.lfa_${F.W}]`, ANCHORZ = `@e[type=minecraft:marker,tag=bm.lfa_${F.W},tag=bm.lfz]`;
    const BLOCKS = F.blocks ? `@e[type=minecraft:block_display,tag=${F.blocks},x=${X},y=${Y},z=${Z},distance=..30]` : null;
    await run(`kill @e[type=${HOST},tag=${PETT}]`); await run(`scoreboard players set TestRat ${CD} 0`);
    if (F.form) await run(`scoreboard players set TestRat ${F.form[0]} ${F.form[1]}`);
    if (F.size) await run(`scoreboard players set TestRat ${F.size[0]} 1`);
    for (const c of F.pre || []) await run(c);                 // (its own stage: Wilfrey's locket wakes only for the Hollow King's conqueror)
    await run('clear TestRat'); await run(`loot replace entity TestRat hotbar.0 loot bm:items/${F.item}`); await sleep(600);
    console.log(`---- ${F.name}`);

    // ---- ARRIVE
    A.bars.length = 0; await use(0);
    // (3.4p: with the Companion a follower walks in - its host marked bm.lfwalk, its AI on, no anchor - and the pack's entrance
    //  plays only where there's no good spot for it; without it, always the entrance)
    //  (the mod takes its bm.lfwalk off the tick it sets it down: a walk-in shows as a host with its AI on and no anchor)
    let walked = false;
    const came = await wait(3000, async () => (await cnt(PET)) === 1 && ((await cnt(ANCHOR)) === 1 || MODDED), 50);
    if (MODDED && came) { await sleep(300); walked = (await cnt(ANCHOR)) === 0 && !/1b/.test(await nbt(PET, 'NoAI')); }
    if (walked) ok(`${F.name}: called - with the Companion it walks in (its AI on, no entrance)`, came && (await cnt(PARTS)) > 0, `parts ${await cnt(PARTS)}`);
    else ok(`${F.name}: called - the arrival plays (its anchor, its host held still and unhurtable)`, came && /1b/.test(await nbt(PET, 'NoAI')) && /1b/.test(await nbt(PET, 'Invulnerable')),
       `host ${await cnt(PET)}, anchor ${await cnt(ANCHOR)}, NoAI ${await nbt(PET, 'NoAI')}, Invulnerable ${await nbt(PET, 'Invulnerable')}`);
    if (F.form && !walked) {
      const pz = await nbt(`@e[type=${PTY},tag=${PT},tag=bm.lfp,limit=1]`, 'Tags');
      ok(`${F.name}: in her gown, her parts are the moment's (tagged bm.lfp)`, /bm\.lfp/.test(pz), pz.slice(0, 120));
    }
    if (F.size) ok(`${F.name}: at full size, the arrival plays at full size (anchor bm.lfz)`, (await cnt(ANCHORZ)) === 1);
    const n0 = await cnt(PARTS);
    const done = await wait(5000, async () => (await cnt(ANCHOR)) === 0);
    await sleep(300);
    const n1 = await cnt(PARTS); ok(`${F.name}: the arrival ends - the anchor gone, the host let go (AI on, can be hurt), every part its own again`, done && !/1b/.test(await nbt(PET, 'NoAI')) &&
       !/1b/.test(await nbt(PET, 'Invulnerable')) && (await cnt(`@e[type=${PTY},tag=${PT},tag=bm.lfp,x=${X},y=${Y},z=${Z},distance=..40]`)) === 0 && n1 === n0, `parts ${n0} -> ${n1}, done ${done}, NoAI ${await nbt(PET, "NoAI")}, inv ${await nbt(PET, "Invulnerable")}, lfp ${await cnt(`@e[type=${PTY},tag=${PT},tag=bm.lfp,x=${X},y=${Y},z=${Z},distance=..40]`)}`);
    if (BLOCKS) ok(`${F.name}: its block body stands (block displays round it)`, (await cnt(BLOCKS)) > 10, `${await cnt(BLOCKS)}`);
    await sleep(1500);

    // ---- HOME (its own menu's button)
    await sneakMenu(0); A.bars.length = 0;
    const b = A.click(/^Send .* home/);
    ok(`${F.name}: its menu's "Send ... home" pressed`, !!b, A.buttons().map(x => x.label).join(' | ').slice(0, 200));
    const going = await wait(3000, async () => (await cnt(ANCHOR)) === 1, 50);
    await wait(1000, async () => A.bars.some(x => F.home.test(x)), 50);       // (a rider's moment starts a tick after its anchor: off its seat first)
    ok(`${F.name}: sent home - its parts play it out (an anchor, the parts still there), its line said`, going && (await cnt(PARTS)) > 0 && A.bars.some(x => F.home.test(x)), `anchor ${going}, parts ${await cnt(PARTS)}, said: ` + A.bars.slice(-2).join(' / ').slice(0, 200));
    if (F.size) ok(`${F.name}: ...at full size (anchor bm.lfz)`, (await cnt(ANCHORZ)) === 1);
    const gone = await wait(5000, async () => (await cnt(ANCHOR)) === 0);
    await sleep(300);
    ok(`${F.name}: ...and gone: no anchor, no part, no host`, gone && (await cnt(PARTS)) === 0 && (await cnt(PET)) === 0);
    if (BLOCKS) ok(`${F.name}: ...no block of its body left behind`, (await cnt(BLOCKS)) === 0, `${await cnt(BLOCKS)}`);

    if (F.nofaint) continue;
    // ---- FAINT (called again, knocked out)
    await use(0); await wait(3000, async () => (await cnt(PET)) === 1); await wait(5000, async () => (await cnt(ANCHOR)) === 0); await sleep(1200);
    await run(`${O}kill ${PET}`);
    const fainting = await wait(3000, async () => (await cnt(ANCHOR)) === 1, 50);
    ok(`${F.name}: knocked out - it faints where it stood (an anchor, its parts play it out)`, fainting && (await cnt(PARTS)) > 0);
    const out = await wait(6000, async () => (await cnt(ANCHOR)) === 0);
    await sleep(300);
    ok(`${F.name}: ...gone after: no anchor, no part; the cooldown on`, out && (await cnt(PARTS)) === 0 &&
       +(((await run(`scoreboard players get TestRat ${CD}`)).match(/has (-?\d+)/) || [0, 0])[1]) > 0);
    if (BLOCKS) ok(`${F.name}: ...no block of its body left behind`, (await cnt(BLOCKS)) === 0, `${await cnt(BLOCKS)}`);
    if (F.form) await run(`scoreboard players set TestRat ${F.form[0]} 0`);
    if (F.size) await run(`scoreboard players set TestRat ${F.size[0]} 0`);
    await run(`scoreboard players set TestRat ${CD} 0`);
  }
  ok('nothing left anywhere: no life anchor', (await cnt('@e[type=minecraft:marker,tag=bm.lfa]')) === 0);
  await run('clear TestRat');
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`); process.exit(f ? 1 : 0);
})();
