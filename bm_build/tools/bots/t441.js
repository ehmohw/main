// t441 (3.4b): THE NEW DUO SCENES (life_lines.py, mod/.../life: Scenes, Props; client Anim) - the owner: "Emma chasing and playing
// with Bender, Emma and Leo training, Leo using his trident to play fetch with Bender, the GoC animating little sketches to entertain
// Kettle, Capshun, or Emma, Democratus closing his fist as his eye glows and staff crackles, KillerWatt trying to possess Apophiss or
// Emma and being slapped/thrown off, Tullius 'accidentally' aiming his gun at Leo, Leo blushing when Celi eyes him. Please polish the
// scene of Emma hugging Cecil ... and bring into the scene group". Fabric with the mod only:
//   BM_PORT=25566 BM_RCON=25576 node t441.js
// A regular (non-op) player with the mod's channel calls each cast with their own items (rcon only plays the scene, as the stage):
//   THE HUG          the pack's own side hug (both held in it, tagged bm.emhugging) inside the scene; Cecil blushes; their lines in
//                    bubbles, none of the pack's in chat (the mod's here); after it, both free again
//   EMMA + BENDER    the play bow and the pounce; both speak
//   TRAINING         Emma blocks, Leo lunges
//   TRIDENT FETCH    Leo's trident leaves his model (hide:trident), flies (a prop), lands; Bender carries it (lifec) back; Leo has it
//                    again (show:trident, catch); no prop left
//   THE AIM          Tullius aims (the gesture), his body turned to Leo
//   LEO BLUSHES      Leo's blush face (his 8th)
//   POSSESSION       KillerWatt gone into Emma (hide:*), thrown off (show:*, and away from her); the same with Apophiss
//   SKETCHES         the Gem's drawings: the duck (waddling, then flying), the tiny Mr. Capshun, the butterfly and the crown - each
//                    a prop with its own frames; all gone after
//   DEMOCRATUS       the fist; his line
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 24640, Y = 120, Z = 24600;
  const report = async () => await run('bmcompanion life TestRat');
  const HOST = { emma: 'minecraft:cat,tag=bm.emmapet', cecil: 'minecraft:wolf,tag=bm.cecilpet', leo: 'minecraft:wolf,tag=bm.leopet', bender: 'minecraft:wolf,tag=bm.bvpet',
    celi: 'minecraft:wolf,tag=bm.celipet', tul: 'minecraft:wolf,tag=bm.tupet', kw: 'minecraft:wolf,tag=bm.kxpet', apo: 'minecraft:wolf,tag=bm.appet',
    gem: 'minecraft:wolf,tag=bm.cgpet', kettle: 'minecraft:wolf,tag=bm.ktpet', capshun: 'minecraft:wolf,tag=bm.mzpet', demo: 'minecraft:wolf,tag=bm.dmpet' };
  const ITEM = { emma: 'emma_ribbon', cecil: 'cecil_gem', leo: 'leo_crest', bender: 'bv_ball', celi: 'celi_charm', tul: 'tul_coin', kw: 'kw_spark', apo: 'apo_oath',
    gem: 'creativity_gem', kettle: 'kettle_plane', capshun: 'capshun_pencil', demo: 'demo_seal' };
  const CD = { emma: 'bm.emcd', cecil: 'bm.cpcd', leo: 'bm.lecd', bender: 'bm.bvcd', celi: 'bm.cecd', tul: 'bm.tucd', kw: 'bm.kxcd', apo: 'bm.apcd', gem: 'bm.cgcd',
    kettle: 'bm.ktcd', capshun: 'bm.mzcd', demo: 'bm.dmcd' };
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
  await run('time set 6000'); await run('weather clear');
  await run(`${O}forceload add ${X - 20} ${Z - 20} ${X + 20} ${Z + 20}`);
  await run(`${O}fill ${X - 16} ${Y} ${Z - 16} ${X + 16} ${Y} ${Z + 16} minecraft:grass_block`);
  await run(`${O}fill ${X - 16} ${Y + 1} ${Z - 16} ${X + 16} ${Y + 6} ${Z + 16} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 20`); await sleep(1500);
  ok('the roster now has the Gem of Creativity', await wait(4000, async () => seen(t => t.screen === 'liferoster' && /"gem"/.test(t.j))));
  ask({ op: 'life_opt', fetch: 1, chatter: 0 }); await sleep(400);      // (quiet: no scene of their own starts in the middle of the ones played here)

  // ================================================================ Emma, Cecil, Leo, Bender
  ok('Emma, Cecil and Leo called with their own items (three out at most)', await call(['emma', 'cecil', 'leo']), await report());
  await sleep(3000);
  const id = {};
  for (const k of ['emma', 'cecil', 'leo']) id[k] = await idOf(k);
  console.log('   ids', JSON.stringify(id));

  // ---- the hug
  A.chats.length = 0;
  ok('THE HUG: it plays as a scene', /Playing the_hug/.test(await play('the_hug')));
  const hugging = async () => /Count: 1/.test(await run(`${O}execute if entity @e[type=${HOST.emma},tag=bm.emhugging,x=${X},y=${Y},z=${Z},distance=..40]`))
    && /Count: 1/.test(await run(`${O}execute if entity @e[type=${HOST.cecil},tag=bm.emhugging,x=${X},y=${Y},z=${Z},distance=..40]`));
  ok('...the pack\'s own side hug inside it - both held in it (bm.emhugging)', await wait(8000, hugging, 200));
  ok('...Cecil gives in, and blushes (his blush face)', await wait(6000, async () => await score('cecil', 'bm.fxe') === 9, 200), `fxe ${await score('cecil', 'bm.fxe')}`);
  ok('...the scene isn\'t stopped by the pack holding them', /\[the_hug\]/.test(await report()), (await report()).split('\n').slice(1, 3).join(' / '));
  ok('...both have their lines (in bubbles)', await wait(9000, async () => says('emma') && says('cecil')), screens.filter(t => t.screen === 'say').map(t => t.k + ': ' + t.t).join(' | ').slice(0, 300));
  ok('...and the pack\'s own hug lines don\'t also come in chat (the mod is here)', !A.chats.some(c => /Personal space/.test(c)), A.chats.slice(-3).join(' | '));
  ok('...it ends, and both are free again', await ended('the_hug') && !(await hugging()) && /NoAI: 0b|^((?!NoAI: 1b).)*$/s.test(await run(`${O}data get entity ${sel('emma')} NoAI`)));

  // ---- training
  ok('TRAINING: it plays', /Playing/.test(await play('training')));
  ok('...Emma blocks and Leo lunges', await wait(12000, async () => gest(id.emma, 'block') && gest(id.leo, 'lunge')));
  ok('...both speak', await wait(10000, async () => says('emma') && says('leo')));
  await ended('training');

  await home(['cecil']);
  ok('Bender called with his ball', await call(['bender']), await report());
  await sleep(3000);
  id.bender = await idOf('bender');
  // ---- Emma and Bender
  ok('EMMA AND BENDER: it plays', /Playing/.test(await play('emma_and_bender')));
  ok('...Bender\'s play bow', await wait(6000, async () => gest(id.bender, 'playbow')));
  ok('...both speak', await wait(10000, async () => says('emma') && says('bender')));
  ok('...and he pounces', await wait(16000, async () => gest(id.bender, 'pounce')));
  await ended('emma_and_bender');

  // ---- trident fetch
  ok('TRIDENT FETCH: it plays', /Playing/.test(await play('trident_fetch')));
  ok('...Leo throws: the trident leaves his model (hide:trident)', await wait(8000, async () => gest(id.leo, 'hide:trident')));
  ok('...and flies, a prop of its own (his own trident\'s item)', await wait(2000, async () => await props() >= 1, 100), await propItem());
  ok('...Bender carries it back in his jaws (lifec: the trident\'s own model, not a sheet of paper)', await wait(20000, async () => seen(t => t.screen === 'lifec' && t.a === id.bender && t.i && t.m === 'bm:le_trident')),
     JSON.stringify(screens.filter(t => t.screen === 'lifec')));
  ok('...and Leo has it again (show:trident, a catch)', await wait(15000, async () => gest(id.leo, 'show:trident') && gest(id.leo, 'catch')));
  ok('...nothing left in Bender\'s mouth', await wait(3000, async () => seen(t => t.screen === 'lifec' && t.a === id.bender && (!t.i || t.i === 'minecraft:air'))));
  await ended('trident_fetch');
  ok('...no prop left behind', await props() === 0);

  // ================================================================ Celi and Tullius (with Leo)
  await home(['emma', 'bender']);
  ok('Celi and Tullius called with their own items', await call(['celi', 'tul']), await report());
  await sleep(3000);
  id.tul = await idOf('tul'); id.celi = await idOf('celi');
  ok('THE AIM: it plays', /Playing/.test(await play('accidental_aim')));
  ok('...Tullius aims', await wait(6000, async () => gest(id.tul, 'aim')));
  await sleep(1500);
  const tp = await pos('tul'), lp = await pos('leo'), ty = await yaw('tul');
  const want = tp && lp ? Math.atan2(-(lp[0] - tp[0]), lp[2] - tp[2]) * 180 / Math.PI : 0;
  const off = tp && lp && ty !== null ? Math.abs((((ty - want) % 360) + 540) % 360 - 180) : 999;
  ok('...his body turned to Leo', off < 30, `yaw ${ty} want ${want.toFixed(1)} (${off.toFixed(1)} off)`);
  ok('...Leo speaks to him', await wait(6000, async () => says('leo')));
  await ended('accidental_aim');
  ok('LEO BLUSHES: it plays', /Playing/.test(await play('leo_blushes')));
  ok('...his blush face (his 8th)', await wait(8000, async () => await score('leo', 'bm.fxe') === 8, 200), `fxe ${await score('leo', 'bm.fxe')}`);
  ok('...Celi speaks', await wait(10000, async () => says('celi')));
  await ended('leo_blushes');
  await home(['celi', 'tul', 'leo']);

  // ================================================================ KillerWatt, Emma, Apophiss
  ok('KillerWatt, Emma and Apophiss called with their own items', await call(['kw', 'emma', 'apo']), await report());
  await sleep(3000);
  id.kw = await idOf('kw'); id.emma = await idOf('emma'); id.apo = await idOf('apo');
  const dist = async (a, b) => { const p = await pos(a), q = await pos(b); return p && q ? Math.hypot(p[0] - q[0], p[2] - q[2]) : -1; };
  ok('POSSESSION (Emma): it plays', /Playing/.test(await play('possess_emma')));
  ok('...KillerWatt goes into her (hide:*)', await wait(12000, async () => gest(id.kw, 'hide:*')));
  ok('...she shivers', await wait(3000, async () => gest(id.emma, 'shiver')));
  ok('...she throws him out (show:*, the slap)', await wait(9000, async () => gest(id.kw, 'show:*') && gest(id.emma, 'slap')));
  await sleep(700);
  const thrown = await dist('kw', 'emma');
  ok('...and he lands away from her', thrown > 1.6, `${thrown.toFixed(2)} blocks`);
  await ended('possess_emma');
  ok('POSSESSION (Apophiss): it plays', /Playing/.test(await play('possess_apo')));
  ok('...in, and flicked off (hide:*, show:*, the swat)', await wait(16000, async () => gest(id.kw, 'hide:*') && gest(id.kw, 'show:*') && gest(id.apo, 'swat')));
  ok('...Apophiss speaks', says('apo'));
  await ended('possess_apo');

  // ================================================================ the Gem's sketches (Kettle, Capshun, Emma) and Democratus
  await home(['kw', 'apo']);
  ok('the Gem and Kettle called with their own items (Emma still out)', await call(['gem', 'kettle']), await report());
  await sleep(3000);
  const frames = new Set();
  const watch = async (ms, stop) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { const m = (await propItem()).match(/life_sk_([a-z]+_?[a-z0-9]*)/); if (m) frames.add(m[1]); if (stop && stop()) break; await sleep(150); } };
  ok('SKETCH (Kettle): it plays', /Playing/.test(await play('sketch_duck')));
  await watch(11000);
  ok('...the duck, waddling (both its walking frames)', frames.has('duck_w0') && frames.has('duck_w1'), [...frames].join(','));
  ok('...then flying (both its flying frames)', frames.has('duck_f0') && frames.has('duck_f1'));
  ok('...Kettle loves it', says('kettle'));
  await ended('sketch_duck');
  ok('...and the sketch is gone after', await props() === 0);
  await home(['kettle']);
  ok('Mr. Capshun called with his pencil', await call(['capshun']), await report());
  await sleep(3000);
  frames.clear();
  ok('SKETCH (Mr. Capshun): it plays', /Playing/.test(await play('sketch_capshun')));
  await watch(8000);
  ok('...the tiny Mr. Capshun (both frames)', frames.has('capshun_0') && frames.has('capshun_1'), [...frames].join(','));
  ok('...he narrates it', says('capshun'));
  await ended('sketch_capshun');
  frames.clear();
  ok('SKETCH (Emma): it plays', /Playing/.test(await play('sketch_butterfly')));
  await watch(13000);
  ok('...the butterfly, then the crown', frames.has('butterfly_0') && frames.has('butterfly_1') && (frames.has('crown_0') || frames.has('crown_1')), [...frames].join(','));
  ok('...Emma speaks', says('emma'));
  await ended('sketch_butterfly');
  ok('...no sketch left', await props() === 0);
  await home(['gem', 'capshun']);
  ok('Democratus called with his seal', await call(['demo']), await report());
  await sleep(3000);
  id.demo = await idOf('demo');
  ok('DEMOCRATUS: it plays (with Emma)', /Playing/.test(await play('demo_power')));
  ok('...his fist closes', await wait(4000, async () => gest(id.demo, 'fist')));
  ok('...and his line', await wait(8000, async () => says('demo')));
  await ended('demo_power');

  await home(['emma', 'demo', 'gem', 'kettle', 'capshun', 'kw', 'apo', 'celi', 'tul', 'leo', 'cecil', 'bender']);
  await run(`${O}kill @e[type=minecraft:item_display,tag=bm.lifeprop]`);
  await run('clear TestRat');
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  A.end(); await sleep(500); process.exit(pass === res.length ? 0 : 1);
})();
