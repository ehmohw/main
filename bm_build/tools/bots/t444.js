// t444 (3.4f): ROOM TO PERFORM, AND TALKING MOUTHS. Fabric with the mod:
//   BM_PORT=25566 BM_RCON=25576 node t444.js
// A regular (non-op) player calls Emma, Celi and Leo (and the Keeper and Mr. Capshun) with their own items; rcon only sets the
// stage (everyone huddled on the player) and starts the scene:
//   SPACING  before the first line, each stands on a spot of their own: no two closer than 1.8 blocks, none within 2.6 of
//            you, the lead in the middle; a big pair (the Keeper and Mr. Capshun) wider apart still
//   MOUTHS   while Emma, Celi and Leo speak, their faces flip between the new "talk" face and their resting one; after the
//            scene no one is left with an open mouth
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 24720, Y = 120, Z = 24600;
  const report = async () => await run('bmcompanion life TestRat');
  const HOST = { emma: 'minecraft:cat,tag=bm.emmapet', celi: 'minecraft:wolf,tag=bm.celipet', cecil: 'minecraft:wolf,tag=bm.cecilpet', leo: 'minecraft:wolf,tag=bm.leopet', bender: 'minecraft:wolf,tag=bm.bvpet', tul: 'minecraft:wolf,tag=bm.tupet',
    capshun: 'minecraft:wolf,tag=bm.mzpet', keeper: 'minecraft:wolf,tag=bm.tkpet', gdoodle: 'minecraft:wolf,tag=bm.gqpet', glitch: 'minecraft:wolf,tag=bm.gxpet',
    pistachio: 'minecraft:wolf,tag=bm.pipet', chef: 'minecraft:wolf,tag=bm.kkpet' };
  const ITEM = { emma: 'emma_ribbon', celi: 'celi_charm', cecil: 'cecil_gem', leo: 'leo_crest', bender: 'bv_ball', tul: 'tul_coin', capshun: 'capshun_pencil', keeper: 'bond_thread', gdoodle: 'doodle_egg',
    glitch: 'glitch_rom', pistachio: 'pi_cloche', chef: 'chef_ladle' };
  const CD = { emma: 'bm.emcd', celi: 'bm.cecd', cecil: 'bm.cpcd', leo: 'bm.lecd', bender: 'bm.bvcd', tul: 'bm.tucd', capshun: 'bm.mzcd', keeper: 'bm.tkcd', gdoodle: 'bm.gqcd', glitch: 'bm.gxcd',
    pistachio: 'bm.picd', chef: 'bm.kkcd' };
  const sel = (k) => `@e[type=${HOST[k]},limit=1,sort=nearest,x=${X},y=${Y},z=${Z},distance=..40]`;

  const A = await bot('TestRat'); await sleep(800);
  const screens = [];
  A.on('custom_payload', (p) => { if (p.channel !== 'bmcompanion:show') return;
    try { const t = nbt.simplify(nbt.protos.big.parsePacketBuffer('anonymousNbt', p.data).data); if (t.screen !== 'crew') screens.push(t); } catch (e) {} });
  A.write('custom_payload', { channel: 'minecraft:register', data: Buffer.from('bmcompanion:show\0bmcompanion:ask') });
  const ask = (o) => { const v = { type: 'compound', name: '', value: {} };
    for (const [k, x] of Object.entries(o)) v.value[k] = typeof x === 'number' ? { type: 'int', value: x } : { type: 'string', value: String(x) };
    A.write('custom_payload', { channel: 'bmcompanion:ask', data: nbt.protos.big.createPacketBuffer('anonymousNbt', v) }); };
  const seen = (fn) => screens.some(fn);
  const idOf = async (k) => { const m = (await run(`${O}data get entity ${sel(k)} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
    const e = Object.values(A.ents).find(x => x.objectUUID === u); return e ? e.entityId : null; };
  const pos = async (k) => { const m = (await run(`${O}data get entity ${sel(k)} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const yaw = async (k) => { const m = (await run(`${O}data get entity ${sel(k)} Rotation[0]`)).match(/(-?[\d.]+)f/); return m ? +m[1] : null; };
  const score = async (k, o) => +(((await run(`${O}scoreboard players get ${sel(k)} ${o}`)).match(/has (-?\d+)/) || [])[1] ?? -1);
  const props = async () => +(((await run(`${O}execute if entity @e[type=minecraft:item_display,tag=bm.lifeprop,x=${X},y=${Y},z=${Z},distance=..40]`)).match(/count: (\d+)/i) || [0, 0])[1]);
  const propItem = async () => await run(`${O}data get entity @e[type=minecraft:item_display,tag=bm.lifeprop,limit=1,x=${X},y=${Y},z=${Z},distance=..40] item`);
  const standAll = async () => { for (const k of Object.keys(HOST))              // (the stage: anyone left sitting from before stands - sitting isn't what's tested here)
      if (/data: 1b/.test(await run(`${O}data get entity ${sel(k)} Sitting`))) await run(`${O}data modify entity ${sel(k)} Sitting set value 0b`); };
  const play = async (name) => { await standAll(); screens.length = 0; const r = await run(`bmcompanion life TestRat scene ${name}`);
    if (!/Playing/.test(r)) console.log('   ' + r + ' / ' + (await report()).replace(/\n/g, ' |')); return r; };
  const ended = async (name) => await wait(30000, async () => !new RegExp(`\\[${name}\\]`).test(await report()), 500);
  const says = (k) => seen(t => t.screen === 'say' && t.k === k);
  const gest = (id, g) => seen(t => t.screen === 'lifeg' && t.a === id && t.g === g);
  const home = async (ks) => { for (const k of ks) {                 // (its item away first: the pack calls back anyone whose item you carry)
      await run(`clear TestRat *[minecraft:custom_data~{bm:"${ITEM[k]}"}]`);
      await run(`${O}execute as @e[type=${HOST[k]},x=${X},y=${Y},z=${Z},distance=..60] run tp @s ~ -500 ~`); } await sleep(1500); };
  let stash = 9;                                   // (each one's item kept, in the inventory: a follower whose item you've let go of goes home)
  const call = async (ks) => {
    for (let i = 0; i < ks.length; i++) { await run(`scoreboard players set TestRat ${CD[ks[i]]} 0`); await run(`loot replace entity TestRat hotbar.${i} loot bm:items/${ITEM[ks[i]]}`); }
    await sleep(500);
    for (let i = 0; i < ks.length; i++) {                                // (the pack calls back anyone whose item you carry - already out, the item's
      if (/count: [1-9]/i.test(await run(`${O}execute if entity ${sel(ks[i])}`))) continue;   //  use would do its other trick: Emma's ribbon lifts you)
      A.slot(i); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(1600); }
    A.slot(8); await run('ride TestRat dismount');
    for (let i = 0; i < ks.length; i++) { await run(`item replace entity TestRat inventory.${stash - 9} from entity TestRat hotbar.${i}`); await run(`item replace entity TestRat hotbar.${i} with minecraft:air`); stash++; }
    const out = await wait(10000, async () => { const r = await report(); return ks.every(k => new RegExp(`\\n  ${k}:`).test(r)); }, 500);
    await sleep(1500);
    await standAll();
    await wait(20000, async () => !/flags (3[2-9]|[4-9]\d)/.test(await report()), 500);      // (the pack's own moments over: an arrival, KillerWatt's first jolt)
    return out;
  };


  A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');

  const EMMA_TALK = 11, CELI_TALK = 8, LEO_TALK = 9;               // (appended to each one's expressions: phase95_art / phase96_art)
  const me = async () => { const m = (await run(`${O}data get entity TestRat Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m.slice(1).map(Number); };
  const flat = (a, b) => Math.hypot(a[0] - b[0], a[2] - b[2]);
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 180 0`); await sleep(1500);
  const CAST = ['emma', 'celi', 'leo', 'keeper', 'capshun'];
  for (const k of CAST) { await run(`clear TestRat *[minecraft:custom_data~{bm:"${ITEM[k]}"}]`); await run(`${O}execute as @e[type=${HOST[k]}] run tp @s ~ -500 ~`); }   // (the stage: none of this cast out anywhere yet)
  ok('...(the stage: none of this cast out yet)', await wait(30000, async () => { for (const k of CAST) if (/count: [1-9]/i.test(await run(`${O}execute if entity @e[type=${HOST[k]}]`))) return false; return true; }, 1000));

  // ---------------------------------------------------------------- the trio, huddled on you
  ok('Emma, Celi and Leo called with their own items', await call(['emma', 'celi', 'leo']));
  for (const k of ['emma', 'celi', 'leo']) await run(`${O}tp ${sel(k)} ${X + 0.5} ${Y + 1} ${Z + 0.5}`);   // (the stage: the worst huddle - all on top of you)
  await sleep(400);
  const seenFx = { emma: new Set(), celi: new Set(), leo: new Set() };
  ok('OLD TEAM: it plays', /Playing/.test(await play('old_team_2')));
  let spots = null;
  const t0 = Date.now();
  while (Date.now() - t0 < 16000) {
    if (!spots && says('celi') || !spots && says('leo') || !spots && says('emma')) {
      spots = { emma: await pos('emma'), celi: await pos('celi'), leo: await pos('leo'), me: await me() };
    }
    for (const k of ['emma', 'celi', 'leo']) seenFx[k].add(await score(k, 'bm.fxe'));
    if (!/\[old_team_2\]/.test(await report()) && Date.now() - t0 > 3000) break;
  }
  if (ok('...the first line came', !!spots)) {
    const d = { ec: flat(spots.emma, spots.celi), el: flat(spots.emma, spots.leo), cl: flat(spots.celi, spots.leo) };
    const fromMe = ['emma', 'celi', 'leo'].map(k => flat(spots[k], spots.me));
    ok('SPACING: no two of them closer than 1.8 blocks', Math.min(d.ec, d.el, d.cl) >= 1.8, `Emma-Celi ${d.ec.toFixed(2)}, Emma-Leo ${d.el.toFixed(2)}, Celi-Leo ${d.cl.toFixed(2)}`);
    ok('...none of them on top of you (2.6+ blocks off)', Math.min(...fromMe) >= 2.6, fromMe.map(v => v.toFixed(2)).join(', '));
    ok('...Emma (the lead) in the middle', d.cl > d.ec && d.cl > d.el, `the ends, Celi-Leo, ${d.cl.toFixed(2)} apart`);
  }
  console.log('   faces seen: ' + Object.entries(seenFx).map(([k, s]) => k + ' ' + [...s].sort((a, b) => a - b).join('/')).join(', '));
  ok('MOUTHS: Emma\'s mouth moved as she spoke (talk face, then resting)', seenFx.emma.has(EMMA_TALK) && seenFx.emma.has(0));
  await ended('old_team_2'); await sleep(1500);
  // (Celi and Leo, in a scene where they talk with no face of the scene's on: Celi teases Leo)
  await home(['emma']);
  const fx2 = { celi: new Set(), leo: new Set() };
  ok('LEO BLUSHES: it plays', /Playing/.test(await play('leo_blushes')));
  const t1 = Date.now();
  while (Date.now() - t1 < 25000) { for (const k of ['celi', 'leo']) fx2[k].add(await score(k, 'bm.fxe')); if (!/\[leo_blushes\]/.test(await report()) && Date.now() - t1 > 3000) break; }
  console.log('   faces seen: ' + Object.entries(fx2).map(([k, s]) => k + ' ' + [...s].sort((a, b) => a - b).join('/')).join(', '));
  ok('...Celi\'s mouth moved as she spoke', fx2.celi.has(CELI_TALK));
  ok('...and Leo\'s', fx2.leo.has(LEO_TALK));
  await ended('leo_blushes'); await sleep(1500);
  const after = { celi: await score('celi', 'bm.fxe'), leo: await score('leo', 'bm.fxe') };
  ok('...after the scene, no one is left with an open mouth', Object.values(after).every(v => v >= 0) && after.celi !== CELI_TALK && after.leo !== LEO_TALK, JSON.stringify(after));
  await home(['emma', 'celi', 'leo']);
  await wait(30000, async () => !/count: [1-9]/i.test(await run(`${O}execute if entity @e[type=${HOST.celi}]`)) && !/count: [1-9]/i.test(await run(`${O}execute if entity @e[type=${HOST.leo}]`)), 1000);

  // ---------------------------------------------------------------- a big pair: the Keeper (a floater) and Mr. Capshun
  ok('the Keeper and Mr. Capshun called with their own items', await call(['keeper', 'capshun']));
  for (const k of ['keeper', 'capshun']) await run(`${O}tp ${sel(k)} ${X + 0.5} ${Y + 1} ${Z + 0.5}`);
  await sleep(400);
  ok('KEEPER AND CAPSHUN: it plays', /Playing/.test(await play('keeper_capshun')));
  await wait(9000, async () => says('capshun'), 200);
  const kp = await pos('keeper'), cp = await pos('capshun'), mp = await me();
  if (!kp || !cp) console.log('   raw: ' + await run(`${O}data get entity ${sel('keeper')} Pos`) + ' / ' + await run(`${O}data get entity @e[type=minecraft:wolf,tag=bm.tkpet,limit=1] Pos`));
  ok('...the big pair stands wider apart (2.4+ blocks)', kp && cp && flat(kp, cp) >= 2.4, kp && cp ? flat(kp, cp).toFixed(2) : 'no pos');
  ok('...and off you', kp && cp && Math.min(flat(kp, mp), flat(cp, mp)) >= 2.6, kp && cp ? `${flat(kp, mp).toFixed(2)}, ${flat(cp, mp).toFixed(2)}` : '');
  await ended('keeper_capshun');
  await home(['keeper', 'capshun']);
  await run('clear TestRat');
  A.end(); await sleep(800);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`); process.exit(res.every(Boolean) ? 0 : 1);
})();
