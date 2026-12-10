// t443 (3.4e): THE OWNER'S "do them all" - the new scenes, and the Keeper of Bonds' idle life and interactions. Fabric with the mod:
//   BM_PORT=25566 BM_RCON=25576 node t443.js
// A regular (non-op) player calls each cast with their own items (rcon plays the scene, or one idle move, as the stage):
//   THE KEEPER        in the roster; one of its own idle moves (weave / spread); its thread-tying scene; the goodest thread (Bender)
//   BENDER'S STICK    a stick in his mouth (a prop), handed over; their own stick line
//   DOLL APPRAISAL    the other's own doll (its model), conjured and appraised; gone after
//   MUSICAL CUSHIONS  three of them, two cushions: two sit (riding them), the floater sulks; the scene ends - all up, none Sitting
//   COIN FLIP         Tullius's coin (its model) tossed up and caught; heads he wins, tails you lose; Leo's rematch
//   THE GOLDEN DOODLE Leo's trident snatched (hide:trident, in her beak), chased, given back (show, catch); Tullius's coin snatched
//                     mid-flip and brought back
//   REWIND GONE WRONG the other walks backwards from the Glitch and says its line backwards
//   THE CLOCHE        the lid lifts (hide:lid) on a cake; the Chef outraged; the lid down, the cake gone
//   THE INTERVIEW     Mr. Capshun asks; they answer with their own interview line
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 24720, Y = 120, Z = 24600;
  const report = async () => await run('bmcompanion life TestRat');
  const HOST = { cecil: 'minecraft:wolf,tag=bm.cecilpet', leo: 'minecraft:wolf,tag=bm.leopet', bender: 'minecraft:wolf,tag=bm.bvpet', tul: 'minecraft:wolf,tag=bm.tupet',
    capshun: 'minecraft:wolf,tag=bm.mzpet', keeper: 'minecraft:wolf,tag=bm.tkpet', gdoodle: 'minecraft:wolf,tag=bm.gqpet', glitch: 'minecraft:wolf,tag=bm.gxpet',
    pistachio: 'minecraft:wolf,tag=bm.pipet', chef: 'minecraft:wolf,tag=bm.kkpet' };
  const ITEM = { cecil: 'cecil_gem', leo: 'leo_crest', bender: 'bv_ball', tul: 'tul_coin', capshun: 'capshun_pencil', keeper: 'bond_thread', gdoodle: 'doodle_egg',
    glitch: 'glitch_rom', pistachio: 'pi_cloche', chef: 'chef_ladle' };
  const CD = { cecil: 'bm.cpcd', leo: 'bm.lecd', bender: 'bm.bvcd', tul: 'bm.tucd', capshun: 'bm.mzcd', keeper: 'bm.tkcd', gdoodle: 'bm.gqcd', glitch: 'bm.gxcd',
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
  await run('tag TestRat add bm.tkmet');                                  // (the stage: TestRat has met the Keeper)
  await run('time set 6000'); await run('weather clear');
  await run(`${O}forceload add ${X - 20} ${Z - 20} ${X + 20} ${Z + 20}`);
  await run(`${O}fill ${X - 16} ${Y} ${Z - 16} ${X + 16} ${Y} ${Z + 16} minecraft:grass_block`);
  await run(`${O}fill ${X - 16} ${Y + 1} ${Z - 16} ${X + 16} ${Y + 6} ${Z + 16} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 20`); await sleep(1500);
  ok('the roster now has the Keeper of Bonds', await wait(4000, async () => seen(t => t.screen === 'liferoster' && /"keeper"/.test(t.j))));
  ask({ op: 'life_opt', fetch: 1, chatter: 0 }); await sleep(400);
  const animalSays = [];                    // (every line the animals said, all test long: Bender is a dog - never a word)
  A.on('custom_payload', (p) => { if (p.channel !== 'bmcompanion:show') return;
    try { const t = nbt.simplify(nbt.protos.big.parsePacketBuffer('anonymousNbt', p.data).data); if (t.screen === 'say' && /^(bender|bones|henry|nia|gdoodle)$/.test(t.k)) animalSays.push(t.k + ': ' + t.t); } catch (e) {} });
  const sayText = (k) => screens.filter(t => t.screen === 'say' && t.k === k).map(t => t.t).join(' | ');
  const propNbt = async () => await run(`${O}data get entity @e[type=minecraft:item_display,tag=bm.lifeprop,limit=1,x=${X},y=${Y},z=${Z},distance=..40]`);
  const id = {};

  // ================================================================ the Keeper, Bender, Cecil
  ok('the Keeper of Bonds, Bender and Cecil called with their own items', await call(['keeper', 'bender', 'cecil']), await report());
  await sleep(3000);
  for (const k of ['keeper', 'bender', 'cecil']) id[k] = await idOf(k);
  console.log('   ids', JSON.stringify(id));
  ok('THE KEEPER\'S IDLE: one of its own moves (weaving, or its wings spread)', /Moving/.test(await run('bmcompanion life TestRat move keeper'))
     && await wait(3000, async () => gest(id.keeper, 'weave') || gest(id.keeper, 'spread')), JSON.stringify(screens.filter(t => t.screen === 'lifeg' && t.a === id.keeper)));
  ok('...only the Keeper has moves of its own', /No moves/.test(await run('bmcompanion life TestRat move bender')));

  ok('KEEPER TIES A THREAD: it plays', /Playing/.test(await play('keeper_ties')));
  { const m = (await report()).match(/next scene in (\d+)s/), n = m ? +m[1] : -1;    // (the owner: "once every 15-30 minutes" - chatter here is quiet: 30-60)
    ok('SCENES ARE RARE: the next one can\'t start for 30-60 minutes (quiet chatter; some: 15-30)', n >= 1795 && n <= 3600, `next in ${n}s`); }
  ok('...it weaves, and speaks', await wait(10000, async () => gest(id.keeper, 'weave') && says('keeper')), sayText('keeper'));
  ok('...and the other answers', await wait(10000, async () => says('bender') || says('cecil')));
  await ended('keeper_ties');
  ok('THE GOODEST THREAD (the Keeper and Bender): it plays', /Playing/.test(await play('keeper_bender')));
  ok('...its wings spread; both speak', await wait(12000, async () => gest(id.keeper, 'spread') && says('keeper') && says('bender')));
  await ended('keeper_bender');

  ok('BENDER\'S STICK: it plays', /Playing/.test(await play('bender_stick')));
  ok('...a stick, in his mouth (a prop)', await wait(3000, async () => /minecraft:stick/.test(await propNbt()), 200), (await propNbt()).slice(0, 200));
  const stickTo = await wait(12000, async () => says('keeper') || says('cecil'));
  ok('...handed over; they say what they think of it (their own stick line)', stickTo
     && /freely given|wand\? For ME/.test(sayText('keeper') + sayText('cecil')), sayText('keeper') + ' / ' + sayText('cecil'));
  await ended('bender_stick');
  ok('...and the stick is gone after', await props() === 0);

  ok('CECIL\'S DOLL APPRAISAL: it plays', /Playing/.test(await play('doll_appraisal')));
  ok('...the other\'s own doll, conjured (its doll\'s model)', await wait(4000, async () => /doll_(keeper|bender)/.test(await propNbt()), 200), (await propNbt()).slice(0, 300));
  ok('...Cecil appraises it', await wait(12000, async () => /Eight out of ten/.test(sayText('cecil'))), sayText('cecil'));
  await ended('doll_appraisal');
  ok('...the doll gone after', await props() === 0);

  // ---- musical cushions: two cushions, three of them
  await run(`${O}summon minecraft:cushion ${X + 2.5} ${Y + 1} ${Z + 2.5} {color:"red",Tags:["bm.t443c"]}`);
  await run(`${O}summon minecraft:cushion ${X - 1.5} ${Y + 1} ${Z + 2.5} {color:"blue",Tags:["bm.t443c"]}`);
  await sleep(500);
  const riding = async () => { let n = 0; for (const k of ['keeper', 'bender', 'cecil']) if (/count: 1/i.test(await run(`${O}execute as ${sel(k)} on vehicle if entity @s[type=minecraft:cushion]`))) n++; return n; };
  ok('MUSICAL CUSHIONS: it plays (three of them, two cushions)', /Playing/.test(await play('musical_cushions')));
  ok('...round you they go, to the music', await wait(4000, async () => /\[musical_cushions\]/.test(await report())));
  ok('...the music stops: two of them sit on the two cushions', await wait(25000, async () => await riding() === 2, 500), `riding ${await riding()}`);
  ok('...and the one left standing sulks (the Keeper floats - she never sits)', /left standing/.test(sayText('keeper')), sayText('keeper'));
  await sleep(2000);
  ok('...still sat (the scene isn\'t stopped by their sitting)', await riding() === 2 && /\[musical_cushions\]/.test(await report()), await report());
  await ended('musical_cushions');
  await sleep(1000);
  ok('...it ends: up off the cushions, nobody left sitting', await riding() === 0 && !/data: 1b/.test((await run(`${O}data get entity ${sel('bender')} Sitting`)) + (await run(`${O}data get entity ${sel('cecil')} Sitting`))));
  await run(`${O}kill @e[type=minecraft:cushion,tag=bm.t443c]`);

  // ================================================================ Tullius, Leo, the Golden Doodle
  await home(['bender', 'cecil']);
  ok('Tullius, Leo and the Golden Doodle called with their own items', await call(['tul', 'leo', 'gdoodle']), await report());
  await sleep(3000);
  for (const k of ['tul', 'leo', 'gdoodle']) id[k] = await idOf(k);
  ok('THE COIN FLIP: it plays', /Playing/.test(await play('coin_flip')));
  ok('...his coin, in his hand (a prop: the coin\'s own model)', await wait(3000, async () => /tul_coin/.test(await propNbt()), 200));
  const py = async () => { const m = (await propNbt()).match(/Pos: \[(-?[\d.]+)d, (-?[\d.]+)d/); return m ? +m[2] : null; };
  const y0 = await py(); let ymax = y0 || 0;
  await wait(6000, async () => { const y = await py(); if (y !== null) ymax = Math.max(ymax, y); return false; }, 100);
  ok('...tossed up and caught (it rises well over his hand)', y0 !== null && ymax - y0 > 1.2, `from ${y0} to ${ymax}`);
  ok('...Tullius wins either way; Leo wants a rematch', await wait(14000, async () => /Heads! I win/.test(sayText('tul')) && /REMATCH/.test(sayText('leo'))), sayText('tul') + ' / ' + sayText('leo'));
  await ended('coin_flip');
  ok('...no coin left', await props() === 0);

  ok('THE GOLDEN DOODLE STEALS THE TRIDENT: it plays', /Playing/.test(await play('gdoodle_trident')));
  ok('...it leaves Leo\'s model (hide:trident) for her beak (lifec: the trident\'s own model)', await wait(9000, async () => gest(id.leo, 'hide:trident')
     && seen(t => t.screen === 'lifec' && t.a === id.gdoodle && t.m === 'bm:le_trident')));
  ok('...Leo gives chase', await wait(6000, async () => /HEY/.test(sayText('leo'))));
  ok('...she gives it back: in Leo\'s hand again (show:trident, a catch)', await wait(15000, async () => gest(id.leo, 'show:trident') && gest(id.leo, 'catch')));
  ok('...nothing left in her beak', await wait(3000, async () => seen(t => t.screen === 'lifec' && t.a === id.gdoodle && (!t.i || t.i === 'minecraft:air'))));
  await ended('gdoodle_trident');

  ok('THE GOLDEN DOODLE STEALS THE COIN: it plays', /Playing/.test(await play('gdoodle_coin')));
  const near = async (k) => { const m = (await propNbt()).match(/Pos: \[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); const p = await pos(k); return m && p ? Math.hypot(+m[1] - p[0], +m[3] - p[2]) : 99; };
  ok('...snatched mid-flip: the coin goes with her', await wait(6000, async () => await near('gdoodle') < 1.0, 200), `${(await near('gdoodle')).toFixed(2)}`);
  ok('...and comes back to Tullius', await wait(15000, async () => await near('tul') < 0.8 && /licked/.test(sayText('gdoodle')), 300), `${(await near('tul')).toFixed(2)} ${sayText('gdoodle')}`);
  await ended('gdoodle_coin');
  ok('...no coin left', await props() === 0);

  // ================================================================ the Glitch, Pistachio, the Chef
  await home(['tul', 'leo', 'gdoodle']);
  ok('the Glitch, Pistachio and the Chef called with their own items', await call(['glitch', 'pistachio', 'chef']), await report());
  await sleep(3000);
  for (const k of ['glitch', 'pistachio', 'chef']) id[k] = await idOf(k);
  ok('THE REWIND GONE WRONG: it plays', /Playing/.test(await play('rewind_wrong')));
  const dist = async (a, b) => { const p = await pos(a), q = await pos(b); return p && q ? Math.hypot(p[0] - q[0], p[2] - q[2]) : -1; };
  await wait(3000, async () => /R3W1ND/.test(sayText('glitch')), 100);
  const who2 = ['keeper', 'pistachio', 'chef'].filter(k => k !== 'glitch');
  const d0 = {}; for (const k of who2) d0[k] = await dist(k, 'glitch');
  const trail = [];
  for (let i = 0; i < 8; i++) { await sleep(280); const r = []; for (const k of who2) r.push((await dist(k, 'glitch')).toFixed(2)); trail.push(r.join('/')); }
  let backed = null; for (const k of who2) if (await dist(k, 'glitch') - d0[k] > 0.8) backed = k;
  if (!backed) console.log('   trail (' + who2.join('/') + '): ' + trail.join('  '));
  ok('...the other walks backwards, away from the Glitch', backed !== null, JSON.stringify(d0));
  ok('...and says its last line backwards', await wait(5000, async () => who2.some(k => /hctilG ehT/.test(sayText(k)))), who2.map(k => sayText(k)).join(' / '));
  await ended('rewind_wrong');

  ok('PISTACHIO\'S CLOCHE: it plays', /Playing/.test(await play('cloche_trick')));
  ok('...the lid lifts (hide:lid) on a cake', await wait(6000, async () => gest(id.pistachio, 'hide:lid') && /minecraft:cake/.test(await propNbt()), 200));
  ok('...the Chef is outraged ("I AM cake")', await wait(8000, async () => /I AM cake/.test(sayText('chef'))));
  ok('...the lid comes down again (show:lid), the cake gone', await wait(8000, async () => gest(id.pistachio, 'show:lid')) && await wait(2000, async () => await props() === 0));
  await ended('cloche_trick');

  // ================================================================ Mr. Capshun's interview
  await home(['glitch', 'pistachio']);
  ok('Mr. Capshun called with his pencil', await call(['capshun']), await report());
  await sleep(3000);
  ok('MR. CAPSHUN\'S INTERVIEW: it plays', /Playing/.test(await play('capshun_interview')));
  ok('...he asks; they answer in their own words (their interview line)', await wait(12000, async () => says('capshun')
     && /Every bond is a thread|Everyone is hungry/.test(sayText('keeper') + sayText('chef'))), sayText('keeper') + ' / ' + sayText('chef'));
  await ended('capshun_interview');

  ok('the animals never spoke a word (Bender: only barks and actions, in brackets)', animalSays.length > 0 && animalSays.every(l => /^[a-z]+: [(\[]/.test(l)), animalSays.join(' | ').slice(0, 400));
  ok('...and in the doll appraisal, Bender as the other: wordless', await (async () => {
    animalSays.length = 0; await home(['chef', 'keeper', 'capshun']); await call(['cecil', 'bender']); await sleep(3000);
    await play('doll_appraisal'); await ended('doll_appraisal'); return animalSays.some(l => /^bender: \(/.test(l)) && animalSays.every(l => /^[a-z]+: [(\[]/.test(l)); })(), animalSays.join(' | '));
  await home(['cecil', 'bender']);
  await run(`${O}kill @e[type=minecraft:item_display,tag=bm.lifeprop]`);
  await run('tag TestRat remove bm.tkmet'); await run('clear TestRat');
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  A.end(); await sleep(500); process.exit(pass === res.length ? 0 : 1);
})();
