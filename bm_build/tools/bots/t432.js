// t432 (3.2o): EMMA - A QUIETER CHEER, AND HER ETHEREAL FORM SITS AND WALKS (phase57, phase260) - the owner: "Can you give ethereal
// Emma a sitting animation and also a walking animation if she happens to touch down on the ground?" and "she constantly throws her
// hands in the air ... Can we make that much more sparse or add an option to disable it?" BM_PORT/BM_RCON as usual.
// rcon sets the stage (a floor, the ribbon, her Ethereal Form called up - p57/ascend, what her charge does - and her state read back).
// (3.2p) Her menu as tidied: the main page's buttons, Buff › and Style › pages pressed through, « Back, and the form off from the main page.
// A regular Survival player does the rest: the ribbon used, her Settings page's Buff cheer pressed (its own command, as the client
// received it), and Emma right-clicked empty-handed to sit and stand.
//   the cheer (her hands-up pose, state 6) as she buffs, standing by you for 45 s: a few times at most (it was every 3 s: 15)
//   Buff cheer: off - never in 30 s; on again
//   Ethereal: right-clicked - she sits (state 4, not her hover); again - she stands; walking after you on the ground - she walks (state 1)
//   (3.2p) her armour in her style's colour: Huntress green unset, cavalry blue once Tempest is picked
//   Wraithfire Emma (the heart given her by the player): her menu's Look - her dress, Ethereal, Wraithfire - wings out, still in the form
//   her ribbon hung in an item frame by the player: Emma climbs out, and buffs nobody (10 s beside her, none of her effects)
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 200) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 22600, Y = 120, Z = 22600;
  const EM = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]';
  const ems = async () => +((await run(`scoreboard players get ${EM} bm.ems`)).match(/has (-?\d+)/) || [0, -99])[1];
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`); await sleep(1500);
  await run(`${O}fill ${X - 20} ${Y} ${Z - 20} ${X + 20} ${Y} ${Z + 20} minecraft:stone`);
  await run(`${O}fill ${X - 20} ${Y + 1} ${Z - 20} ${X + 20} ${Y + 10} ${Z + 20} minecraft:air`);
  const A = await bot('TestRat'); await sleep(800); await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(1200); A.stand();
  // dust particles as the client gets them (26.x, unparsed by the library: a varint particle id - 21 is dust - then its colour, ARGB)
  A.parts = []; A.on('world_particles', p => { try { const raw = p.data && (p.data.data || p.data); const b = Buffer.from(raw);
    A.parts.push({ t: Date.now(), id: b[0], rgb: b[0] === 21 ? [b[2] / 255, b[3] / 255, b[4] / 255] : null }); } catch (e) {} });
  const eidOf = async sel => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => ((+v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
    const e = Object.values(A.ents).find(e => e.objectUUID === u); return e ? e.entityId : null; };
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('tag TestRat remove bm.emnoc'); await run('scoreboard players reset TestRat bm.emcd');
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..40]`); await run(`kill ${EM.replace(',limit=1', '')}`); await sleep(500);
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await sleep(500);
  A.slot(0); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(600);
  ok('Emma called with her ribbon', await wait(5000, async () => /Found|count: 1|passed/i.test(await run(`${O}execute if entity ${EM}`))));
  await sleep(4000); A.slot(8); await sleep(200);                                // (her arrival; an empty hand from here)
  // count her cheers: each time she enters state 6
  const cheers = async ms => { let n = 0, prev = -1; const t0 = Date.now(); while (Date.now() - t0 < ms) { const s = await ems(); if (s === 6 && prev !== 6) n++; prev = s; await sleep(150); } return n; };
  const c1 = await cheers(45000);
  ok('standing by you for 45 s, her hands-up cheer plays a few times at most (it was every 3 s)', c1 <= 5, `${c1} cheers`);
  // Buff cheer: off, from her Settings page
  await run('execute as TestRat at @s run function bm:p260/fs/open/emma'); await sleep(800);
  const btn = A.buttons().find(b => /Buff cheer/.test(b.label || b.text || ''));
  ok('her Settings page has "Buff cheer: on"', btn && /Buff cheer: on/.test(btn.label || btn.text), A.buttons().map(b => b.label || b.text).join(' | ').slice(0, 300));
  A.click(/Buff cheer/); await sleep(1000);
  ok('...pressed: off (bm.emnoc), the page again showing "off"', /has \d+ tag.*bm\.emnoc/.test(await run('tag TestRat list'))
     && A.buttons().some(b => /Buff cheer: off/.test(b.label || b.text || '')));
  const c2 = await cheers(30000);
  ok('Buff cheer off: not once in 30 s', c2 === 0, `${c2} cheers`);
  A.click(/Buff cheer/); await sleep(1000);
  ok('...pressed again: on', !/bm\.emnoc/.test(await run('tag TestRat list')));
  // (3.2p) her menu, tidied: four buttons, and the buffs on a page of their own
  const lbls = () => A.buttons().map(b => b.label);
  const menu = async () => { A.slot(0); await sleep(200); A.input({ shift: true }); await sleep(300); A.use(); await sleep(400); A.release(); A.input({}); await sleep(900); };
  await menu();
  ok('her menu (sneak + use the ribbon): Buff ›, Wardrobe ›, Settings, Send her home - nothing else',
     lbls().some(l => /^✦ Buff: .* ›$/.test(l)) && lbls().includes('Wardrobe ›') && lbls().some(l => /Settings/.test(l)) && lbls().some(l => /Send her home/.test(l))
     && !lbls().some(l => /^(Speed|Offense|Defense|Healing|Mining)$/.test(l)), lbls().join(' | '));
  A.click(/^✦ Buff/); await sleep(1000);
  ok('Buff › : the five buffs, hers (Healing) ticked, and « Back', lbls().filter(l => /Speed|Offense|Defense|Healing|Mining/.test(l)).length === 5
     && lbls().some(l => /^✔ Healing/.test(l)) && lbls().includes('« Back'), lbls().join(' | '));
  A.click(/Speed$/); await sleep(1000);
  ok('...Speed picked: hers now (bm.emm 1), and her menu back, showing "Buff: Speed"',
     /has 1 /.test(await run(`scoreboard players get ${EM} bm.emm`)) && lbls().some(l => /^✦ Buff: Speed ›/.test(l)), lbls().join(' | '));
  A.click(/^✦ Buff/); await sleep(1000);
  ok('...her Buff page again, Speed ticked', lbls().some(l => /^✔ Speed/.test(l)), lbls().join(' | '));
  A.click(/^« Back$/); await sleep(1000);
  ok('« Back: her menu again', lbls().some(l => /^✦ Buff: Speed ›/.test(l)), lbls().join(' | '));
  A.click(/^✦ Buff/); await sleep(1000); A.click(/Healing$/); await sleep(1000);
  // her Ethereal Form: sits when told, walks when she's on the ground
  await run(`execute as ${EM} at @s run function bm:p57/ascend`); await sleep(1500);
  ok('Ethereal Form: she hovers (state 9)', await wait(3000, async () => [9, 5].includes(await ems())), `state ${await ems()}`);
  const eid = await eidOf(EM);
  A.interact(eid); await sleep(1500);
  ok('right-clicked empty-handed: she sits, in her Ethereal Form (state 4)', await wait(2000, async () => (await ems()) === 4), `state ${await ems()}`);
  A.interact(eid); await sleep(1500);
  ok('right-clicked again: she stands (hovering again)', await wait(3000, async () => (await ems()) !== 4), `state ${await ems()}`);
  // walk off: she follows on the ground at a walking pace (3.2t: walked slowly, as a player - setting off she flies, and touches down
  // only after walking slowly a while: teleporting away had her catch up at a flier's speed)
  let walked = false; const seen = new Set();
  await run(`scoreboard players set ${EM} bm.eme 200`);   // (staging: the form lasts ~30 s, and the walk below takes about as long)
  const slowW = (async () => { for (let i = 0; i < 3 && !walked; i++) await A.walkTo(X + 0.5 + (i % 2 ? -15 : 15), Z + 0.5, 0.06); })();
  { const t0 = Date.now(); while (Date.now() - t0 < 45000 && !walked) { const s = await ems(); seen.add(s); if (s === 1) walked = true; await sleep(100); } }
  await slowW.catch(() => {}); A.stand();
  ok('following you on the ground, she walks (state 1) - not only a glide', walked, `states seen ${[...seen].join(',')}`);
  await run(`scoreboard players set ${EM} bm.eme 1`); await sleep(2500);
  await run(`kill ${EM.replace(',limit=1', '')}`); await sleep(500);
  // (3.2o) Wraithfire Emma's look: her armour, her dress or her Ethereal white - the wings stay, and so does the form
  await run('scoreboard players reset TestRat bm.emcd'); await run('clear TestRat'); await run('scoreboard players set TestRat bm.emws 0');
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await run('loot replace entity TestRat hotbar.1 loot bm:items/wraithfire_heart');
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(500); A.stand();
  A.slot(0); await sleep(250); A.use(); await sleep(400); A.release();
  await wait(5000, async () => /Found|count: 1|passed/i.test(await run(`${O}execute if entity ${EM}`))); await sleep(3500);
  A.slot(1); await sleep(300); A.interact(await eidOf(EM)); await sleep(2500);
  const hasTag = async t => /Found|count: 1|passed/i.test(await run(`${O}execute if entity @e[type=minecraft:cat,tag=bm.emmapet,tag=${t}]`));
  ok('the heart given to Emma (right-clicked holding it): her Wraithfire Form', await wait(4000, () => hasTag('bm.emwl')));
  const mdl = async p => ((await run(`execute at ${EM} run data get entity @e[type=minecraft:item_display,tag=bm.ep_${p},sort=nearest,limit=1] item.components."minecraft:item_model"`)).match(/"bm:([\w]+)"/) || [0, '?'])[1];
  const wingOut = async () => +((await run(`execute at ${EM} run data get entity @e[type=minecraft:item_display,tag=bm.ep_wingr,sort=nearest,limit=1] transformation.scale[0]`)).match(/([\d.]+)f/) || [0, 0])[1] > 0;
  ok('...in her Wraithfire armour, in Huntress sea-glass green (her style, unset)', (await mdl('body')) === 'ew2_body' && (await mdl('armr')) === 'ew2_armr', `${await mdl('body')}, ${await mdl('armr')}`);
  await menu();
  const look = () => (A.buttons().find(b => /^Look: /.test(b.label || b.text || '')) || {}).label || '';
  ok('her menu has "Look: Wraithfire"', /Look: Wraithfire/.test(look()), A.buttons().map(b => b.label || b.text).join(' | ').slice(0, 240));
  A.click(/^Look: /); await sleep(1500);
  const b1 = await mdl('body'), w1 = await mdl('wingr');
  ok('pressed: her dress - her wings still out, still in the form', /^em_body/.test(b1) && w1 === 'ew_wingr' && await wingOut() && await hasTag('bm.emwl'), `body ${b1}, wing ${w1}`);
  ok('...the menu again, showing "Look: Her dress"', /Look: Her dress/.test(look()), look());
  A.click(/^Look: /); await sleep(1500);
  const b2 = await mdl('body'), w2 = await mdl('wingr');
  ok('pressed: Ethereal white - wings out, still in the form', b2 === 'ee_body' && w2 === 'ee_wingr' && await wingOut() && await hasTag('bm.emwl'), `body ${b2}, wing ${w2}`);
  ok('...and she still flies (hovering or flying, not walking the ground)', [5, 7, 9, 12].includes(await ems()) || await wait(3000, async () => [5, 7, 9].includes(await ems())), `state ${await ems()}`);
  A.click(/^Look: /); await sleep(1500);
  ok('pressed again: back in her Wraithfire armour', (await mdl('body')) === 'ew2_body', await mdl('body'));
  // (3.2p) the form's page: the form, flying, Buff ›, Style ›, Look - and the styles on their own page
  ok('her Wraithfire menu: Form, Fly with me, Buff ›, Style ›, Look, Wardrobe ›, Settings, Send her home',
     ['Wraithfire Form: ', 'Fly with me', '✦ Buff: ', '⚔ Style: ', 'Look: ', 'Wardrobe ›', 'Settings', 'Send her home'].every(w => lbls().some(l => l.includes(w))), lbls().join(' | '));
  A.click(/^⚔ Style/); await sleep(1000);
  ok('Style › : Guardian, Huntress, Tempest - Huntress (hers, unset) ticked, and « Back',
     ['Guardian', 'Huntress', 'Tempest'].every(w => lbls().some(l => l.endsWith(w))) && lbls().some(l => /^✔ Huntress/.test(l)) && lbls().includes('« Back'), lbls().join(' | '));
  A.click(/Tempest$/); await sleep(1200);
  ok('...Tempest picked: hers now (bm.emsty 3)', /has 3 /.test(await run('scoreboard players get TestRat bm.emsty')));
  ok('...and her armour turns cavalry blue (ew3_), her wings as they were', await wait(3000, async () => (await mdl('body')) === 'ew3_body' && (await mdl('legl')) === 'ew3_legl')
     && (await mdl('wingr')) === 'ew_wingr', `${await mdl('body')}, ${await mdl('legl')}, ${await mdl('wingr')}`);
  await menu();
  ok('...her menu shows "Style: Tempest", in Tempest\'s cavalry blue', lbls().some(l => /^⚔ Style: Tempest/.test(l))
     && JSON.stringify(A.dialogN[A.dialogN.length - 1]).toLowerCase().includes('#8498cd'), lbls().join(' | '));
  // (3.2p) her colour round her in the form: a cavalry-blue aura, each second (dust particles as the client got them)
  const blue = A.parts.filter(p => p.t > Date.now() - 4000 && p.rgb && Math.abs(p.rgb[0] - 0.52) < 0.03 && Math.abs(p.rgb[1] - 0.60) < 0.03 && Math.abs(p.rgb[2] - 0.80) < 0.03).length;
  ok('...and round her, Tempest\'s cavalry-blue aura', blue >= 8, `${blue} blue dust in 4 s; seen ${[...new Set(A.parts.slice(-200).map(p => p.rgb ? p.rgb.map(v => v.toFixed(2)).join(',') : p.id))].slice(0, 12).join(' | ')}`);
  A.click(/^⚔ Style/); await sleep(1000); A.click(/^« Back$/); await sleep(1000);
  ok('« Back from her styles: her Wraithfire menu again', lbls().some(l => /^Wraithfire Form: /.test(l)), lbls().join(' | '));
  A.click(/^Wraithfire Form: /); await sleep(1500);
  ok('Wraithfire Form: off, from the main page - her usual self', !(await hasTag('bm.emwl')) || /has 0 /.test(await run('scoreboard players get TestRat bm.emst')), await run('scoreboard players get TestRat bm.emst'));
  await run('scoreboard players reset TestRat bm.emsty');
  await run(`kill ${EM.replace(',limit=1', '')}`); await run('scoreboard players set TestRat bm.emwf 0'); await run('scoreboard players set TestRat bm.emst 0');
  await run('scoreboard players reset TestRat bm.emcd'); await sleep(500);
  // (3.2o) an Emma out of an item frame buffs nobody: the ribbon hung in a frame by the player, and 10 s (three of her buff pulses) beside her
  await run(`${O}fill ${X - 2} ${Y + 1} ${Z + 5} ${X + 2} ${Y + 3} ${Z + 5} minecraft:stone`);
  await run(`${O}summon minecraft:item_frame ${X} ${Y + 2} ${Z + 4} {Facing:2b,Tags:["bm.t432f"]}`); await sleep(400);
  await run('clear TestRat');   // (3.2t: the Wraithfire Heart kept from the steps before gives fire resistance while carried - not hers)
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await run('effect clear TestRat'); await sleep(300);
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 2.5} 0 -10`); await sleep(1000); A.stand();
  const FR = `@e[type=minecraft:item_frame,tag=bm.t432f,limit=1]`;
  let fr = null; await wait(4000, async () => (fr = await eidOf(FR)) != null, 250);
  A.slot(0); await sleep(300); if (fr) A.interact(fr); await sleep(2500);
  const FE = '@e[type=minecraft:cat,tag=bm.emmapet,tag=bm.ffpet]';
  ok('her ribbon in a frame: Emma climbs out', /Found|count: 1|passed/i.test(await run(`${O}execute if entity ${FE}`)));
  await sleep(10000);
  const eff = await run('data get entity TestRat active_effects');
  ok('...and in 10 s beside her you get none of her buffs', !/speed|jump_boost|strength|haste|regeneration|resistance|absorption/.test(eff), eff.replace(/^.*data: /, '').slice(0, 200));
  await run(`kill ${FE}`); await run(`${O}kill @e[type=minecraft:item_frame,tag=bm.t432f]`);
  await run(`${O}forceload remove ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`);
  const n = res.filter(Boolean).length; console.log(`\n${n}/${res.length} passed`); process.exit(n === res.length ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
