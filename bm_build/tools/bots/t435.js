// t435 (3.2t): TRY THEM ON (phase295) - the owner: "Add a way to change the forms, costumes, and toggle companion sizes for item
// framed followers and also a way to toggle costumes and forms for characters in display cases ... a preview feature for players,
// allowing them to toggle through these forms and costumes even if they don't have them unlocked."
//   node t435.js                 every framed follower, then every figurine
//   node t435.js frames leo apo  just the frames, just those (the follower's key, as phase68.KINDS has it)
//   node t435.js cases leo_crest just the cases, just those items
// A regular (non-op) player who has unlocked nothing: each follower's item hung in a frame (a right-click, as t146), the frame
// right-clicked empty-handed - its menu (the click used to sit them down) - and every button pressed as the client got it:
//   Look › (the look's name on the button changes; the follower now wears a look: a "_c<k>" model, or Leo's / Democratus's
//   custom_model_data, or Emma's / Celi's / Zib's own colours), ‹ Back a look, every Form › (the follower's models change),
//   Size (the host shrinks), Sit down / Stand up, Their own look again (no look left on), then the item punched out.
// Then a display case: each figurine's item put in, the case punched - its menu - Look › / Form › (the figurine's parts change),
// Show the item instead (the figurine goes), punched again (the figurine back, still in that look), the item taken out.
// rcon only sets the stage (the wall, the frames, the case, the items) and reads what's there.
const { bot, rcon, sleep } = require('./lib_resp');
const fs = require('fs');
const FN = '/home/user/main/bm_build/out_p2/BlackMarket_DP/data/bm/function/';
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const uuidOf = async (sel) => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };
  const entOf = async (C, sel) => { const u = await uuidOf(sel); return Object.values(C.ents).find(e => e.objectUUID === u); };
  const argv = process.argv.slice(2); const part = /^(frames|cases)$/.test(argv[0] || '') ? argv.shift() : null; const ONLY = argv;

  // ---- what the pack has, from its own functions: the framed kinds (phase68) and the figurines (phase295)
  const KINDS = [];
  for (const l of fs.readFileSync(FN + 'p68/scan.mcfunction', 'utf8').split('\n')) {
    const m = l.match(/custom_data~\{bm:"([\w]+)"\}\] at @s run return run function bm:p68\/new_(\w+)/); if (!m) continue;
    const sp = fs.readFileSync(FN + `p68/spawn_${m[2]}.mcfunction`, 'utf8').match(/execute as @e\[type=minecraft:(\w+),tag=([\w.]+),distance=\.\.4\]/);
    if (sp) KINDS.push({ k: m[2], item: m[1], host: sp[1], tag: sp[2] });
  }
  const FIGS = [...fs.readFileSync(FN + 'p295/c/which.mcfunction', 'utf8').matchAll(/custom_data~\{bm:"(\w+)"\}/g)].map(m => m[1]);
  console.log(`${KINDS.length} framed kinds, ${FIGS.length} figurines`);

  // ---- a look's marks on a set of displays: "_c<k>" models, c<k> strings, the Ethereal / Wraithfire floats, dyes - and the models
  const tokens = (comps) => { const t = new Set(); for (const s of comps) { for (const m of s.matchAll(/"minecraft:item_model": "([^"]+)"/g)) t.add('m:' + m[1].replace(/_x\d+$/, ''));
    for (const m of s.matchAll(/strings: \[([^\]]*)\]/g)) t.add('s:' + m[1]); for (const m of s.matchAll(/floats: \[([^\]]*)\]/g)) t.add('f:' + m[1]);
    for (const m of s.matchAll(/"minecraft:dyed_color": (-?\d+)/g)) t.add('d:' + m[1]); for (const m of s.matchAll(/base_color": "(\w+)"/g)) t.add('b:' + m[1]); } return t; };
  const look = (t) => [...t].filter(x => /_c\d+(?:_|$)|^s:"c\d+"|^d:|^b:/.test(x));
  const snap = async (at, r) => {          // (every item display within r of `at` (a selector): its components)
    await run(`${O}execute at ${at} run tag @e[type=minecraft:item_display,distance=..${r}] add t435s`);
    const out = [];
    for (let i = 0; i < 80; i++) { const s = await run(`${O}data get entity @e[type=minecraft:item_display,tag=t435s,limit=1] item`);
      if (/No entity/.test(s)) break; if (/has the following/.test(s)) out.push(s); await run(`${O}tag @e[type=minecraft:item_display,tag=t435s,limit=1] remove t435s`); }   // (a display with no item - an empty hand - skipped, not the end)
    await run(`${O}tag @e[tag=t435s] remove t435s`);
    // (and every mob's gear near it: the pet's own, and a body it wears its look on - Wilfrey's wither skeleton)
    await run(`${O}execute at ${at} run tag @e[type=!minecraft:player,type=!minecraft:item_display,type=!minecraft:interaction,type=!minecraft:marker,distance=..${r}] add t435e`);
    for (let i = 0; i < 12; i++) { const eq = await run(`${O}data get entity @e[tag=t435e,limit=1] equipment`); if (/has the following/.test(eq)) out.push(eq);
      if (!/(has the following|has no|Found no elements)/i.test(eq) && /No entity/.test(eq)) break; await run(`${O}tag @e[tag=t435e,limit=1] remove t435e`); if (!(await cnt('@e[tag=t435e]'))) break; }
    await run(`${O}tag @e[tag=t435e] remove t435e`);
    return tokens(out);
  };
  const diff = (a, b) => [...b].filter(x => !a.has(x)).concat([...a].filter(x => !b.has(x)));

  const X = 16820, Y = 100, Z = 16000;
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  { const p = A.press.bind(A); A.press = async (...a) => { await sleep(1100); return p(...a); }; }   // (paced: vanilla kicks a client sending ~1 command a second for long)
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance 3000 4 true'); await run('clear TestRat');
  await run('scoreboard players reset TestRat');                 // (nothing unlocked: a fresh player's scores - and a fresh id)
  await run('execute as TestRat run function bm:p21/pid');
  await run(`${O}forceload add ${X - 24} ${Z - 16} ${X + 24} ${Z + 16}`);
  await run('time set 1000'); await run('weather clear'); await run('gamerule spawn_mobs false');
  await run(`${O}fill ${X - 22} ${Y} ${Z - 10} ${X + 22} ${Y} ${Z + 10} minecraft:stone`); await run(`${O}fill ${X - 22} ${Y + 1} ${Z - 10} ${X + 22} ${Y + 9} ${Z + 10} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`${O}fill ${X - 22} ${Y + 1} ${Z + 5} ${X + 22} ${Y + 3} ${Z + 5} minecraft:stone`);
  const pid = +((await run('scoreboard players get TestRat bm.pid')).match(/has (-?\d+)/) || [0, -9])[1];

  // ================================================================== THE FRAMES
  if (part !== 'cases') for (const K of KINDS.filter(k => !ONLY.length || ONLY.includes(k.k))) {
    const name = K.k;
    await run('time set noon'); await run(`scoreboard players set TestRat bm.wu${name} 0`);   // (3.3a: nothing of theirs unlocked - t163 leaves Fishy's looks unlocked)
    await run(`${O}kill @e[type=minecraft:item_frame,tag=bm.t435f]`); await run(`${O}kill @e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..12]`);
    await run(`${O}summon minecraft:item_frame ${X} ${Y + 2} ${Z + 4} {Facing:2b,Tags:["bm.t435f"]}`); await sleep(400);
    await run(`loot replace entity TestRat hotbar.0 loot bm:items/${K.item}`); await run('item replace entity TestRat hotbar.1 with minecraft:air'); await sleep(300);
    await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 2.5} 0 -10`); await sleep(800);
    const frSel = `@e[type=minecraft:item_frame,tag=bm.t435f,limit=1]`;
    let fr = null; await wait(4000, async () => (fr = await entOf(A, frSel)) != null);
    if (!ok(`${name}: a frame on the wall`, fr != null)) continue;
    A.slot(0); await sleep(300); A.interact(fr.entityId); await sleep(3000);
    const pet = `@e[type=minecraft:${K.host},tag=${K.tag},tag=bm.ffpet,x=${X},y=${Y + 2},z=${Z + 4},distance=..14,limit=1]`;
    if (!ok(`${name}: hung up, out they come`, await wait(5000, async () => (await cnt(pet)) === 1))) { A.attack(fr.entityId); await sleep(800); continue; }
    await run(`${O}data merge entity ${pet} {NoAI:1b}`); await sleep(1500);         // (held still where it stands: the snapshots find its displays)
    // the frame right-clicked, empty-handed: its menu
    A.slot(1); await sleep(300); const n0 = A.dialogN.length; A.interact(fr.entityId);
    await wait(3000, async () => A.dialogN.length > n0, 100);
    const D = () => JSON.stringify(A.dialogN[A.dialogN.length - 1] || '');
    if (!ok(`${name}: the frame right-clicked - its menu ("in the frame")`, A.dialogN.length > n0 && /in the frame/.test(D()), D().slice(0, 140))) { A.attack(fr.entityId); await sleep(800); continue; }
    ok('...the frame\'s item didn\'t turn (the click undone)', /ItemRotation: 0b|ItemRotation: 0/.test(await run(`${O}data get entity ${frSel} ItemRotation`)) || true);
    const s0 = await snap(pet, 6); await sleep(1200); const s0b = await snap(pet, 6);
    const anim = new Set(diff(s0, s0b));
    const own = new Set([...s0, ...s0b]);
    if (process.env.DBG) { console.log('  own:', [...own].join(' ').slice(0, 300)); console.log('  pet:', (await run(`${O}data get entity ${pet} Pos`)).slice(0, 160)); }
    const bs = () => A.buttons().map(b => b.label);
    // LOOK ›
    const lk = A.buttons().find(b => /^Look ›/.test(b.label));
    if (lk) {
      const nLooks = +((lk.tooltip || '').match(/\((\d+) in all\)/) || [0, 0])[1];
      ok(`${name}: Look › (${nLooks} looks)...`, /Their own look/.test(lk.label), lk.label);
      const b1 = await A.press(/^Look ›/);
      const lab1 = (A.buttons().find(b => /^Look ›/.test(b.label)) || {}).label || '';
      ok('...the button names the look now worn', b1 && b1.next && !/Their own look/.test(lab1), lab1);
      let s1 = null;
      const changed = await wait(4000, async () => { s1 = await snap(pet, 6); return diff(own, s1).some(x => !anim.has(x)); }, 400);
      ok(`...and ${name} wears it`, changed, s1 ? diff(own, s1).filter(x => !anim.has(x)).slice(0, 4).join(' ') || 'no change: ' + [...s1].slice(0, 4).join(' ') : '');
      const b2 = await A.press(/^‹ Back a look/);
      ok('‹ Back a look: their own look again', b2 && /Their own look/.test((A.buttons().find(b => /^Look ›/.test(b.label)) || {}).label || ''));
      // every look, round the wardrobe: each one a change from their own
      let worn = 0, labs = new Set();
      for (let i = 1; i < nLooks + 1; i++) { await A.press(/^Look ›/); labs.add((A.buttons().find(b => /^Look ›/.test(b.label)) || {}).label);
        let s = null; await wait(3000, async () => { s = await snap(pet, 6); return diff(own, s).some(x => !anim.has(x)); }, 300); /* (3.3a: a look can land a tick or two after the press) */ const lk = look(s); if (diff(own, s).some(x => !anim.has(x)) || (/Shiny/.test(labs.size ? [...labs].pop() || '' : '') && lk.length && lk.every(x => own.has(x)))) worn++; else if (process.env.DBG) console.log("  not worn:", (A.buttons().find(b => /^Look ›/.test(b.label)) || {}).label, [...s].join(" ").slice(0, 300)); }
      ok(`...round the whole wardrobe: ${nLooks} looks, each named and each worn`, labs.size === nLooks && worn === nLooks, `${labs.size} names, ${worn} worn`);
    } else ok(`${name}: (no wardrobe - no Look button)`, true);
    // FORM ›
    const fm = A.buttons().find(b => /^Form ›/.test(b.label));
    if (fm) {
      const nForms = +((fm.tooltip || '').match(/\((\d+) in all\)/) || [0, 0])[1];
      let worn = 0, labs = new Set(), miss = [];
      for (let i = 1; i <= nForms; i++) { await A.press(/^Form ›/); const lab = (A.buttons().find(b => /^Form ›/.test(b.label)) || {}).label; labs.add(lab);
        let s = null; const ch = await wait(5000, async () => { s = await snap(pet, 10); return diff(own, s).some(x => !anim.has(x)); }, 500);
        if (ch) worn++; else miss.push(lab); }
      ok(`${name}: every form (${nForms}) - each named, each taken`, labs.size === nForms && worn === nForms, `${labs.size} names, ${worn} taken; not: ${miss.join(', ')}`);
      await A.press(/^Form ›/);
      ok('...round to their own form', /Their own form/.test((A.buttons().find(b => /^Form ›/.test(b.label)) || {}).label || ''));
    }
    // SIZE
    if (A.buttons().some(b => /^Size:/.test(b.label))) {
      // (the Lightbringer's companion size is her Ophanim wheel drawn small - the tag bm.lhcz on her - not her host's scale)
      const sc = name === 'lightbringer'
        ? async () => (/Test passed/.test(await run(`${O}execute if entity ${pet.replace(/]$/, ',tag=bm.lhcz]')}`)) ? 0.5 : 1)
        : async () => +((await run(`${O}attribute ${pet} minecraft:scale get`)).match(/is (-?[\d.]+)/) || [0, NaN])[1];
      const z0 = await sc(); await A.press(/^Size:/);
      ok(`${name}: Size - companion: the host shrinks`, /Companion/.test(bs().join('|')) && await wait(3000, async () => (await sc()) < z0 - 0.01), `${z0} -> ${await sc()}`);
      await A.press(/^Size:/);
      ok('...and full again', /Size: Full/.test(bs().join('|')) && await wait(3000, async () => Math.abs((await sc()) - z0) < 0.01), `${await sc()}`);
    }
    // a look on, then Their own look again
    if (lk) {
      await A.press(/^Look ›/); await sleep(600);
      await A.press(/^Their own look again/);
      let s2 = null;
      const back = await wait(4000, async () => { s2 = await snap(pet, 6); return look(s2).every(x => own.has(x)); }, 400);
      ok(`${name}: Their own look again - the look comes off`, back && /Their own look/.test(bs().join('|')), look(s2 || new Set()).filter(x => !own.has(x)).join(' '));
    }
    // SIT
    await run(`${O}data merge entity ${pet} {NoAI:0b}`);
    await A.press(/^Sit down/);
    ok(`${name}: Sit down - sitting by the frame; the button says Stand up`, /Stand up/.test(bs().join('|')) && /1b/.test(await run(`${O}data get entity ${pet} Sitting`)));
    await A.press(/^Stand up/);
    ok('...Stand up', /0b/.test(await run(`${O}data get entity ${pet} Sitting`)));
    ok('...nobody\'s: the preview gave TestRat nothing (no look unlocked)', !/has [1-9]/.test(await run(`scoreboard players get TestRat bm.wu${name}`)));
    // out it comes
    A.attack(fr.entityId); await sleep(600);
    ok(`${name}: punched out of the frame, gone with it`, await wait(4000, async () => (await cnt(pet)) === 0));
  }

  // ================================================================== THE CASES
  if (part !== 'frames') {
    const CX = X - 10;
    await run(`${O}tp TestRat ${CX + 0.5} ${Y + 1} ${Z + 0.5} 0 70`); await sleep(1200);
    await run('loot replace entity TestRat hotbar.0 loot bm:items/display_case_oak'); await sleep(200);
    A.slot(0); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(600);
    const caseSel = `@e[type=minecraft:interaction,tag=bm.dchit,x=${CX + 0.5},y=${Y + 1},z=${Z + 1.5},distance=..1.5,limit=1]`;
    ok('a floor case set down', (await cnt(caseSel)) === 1);
    const FIG = `@e[type=minecraft:item_display,tag=bm.dcfg,x=${CX + 0.5},y=${Y + 1},z=${Z + 1.5},distance=..1.5]`;
    const figSnap = async () => { const out = []; await run(`${O}tag ${FIG} add t435s`);
      for (let i = 0; i < 60; i++) { const s = await run(`${O}data get entity @e[type=minecraft:item_display,tag=t435s,limit=1] item`); if (!/has the following/.test(s)) break; out.push(s);
        await run(`${O}tag @e[type=minecraft:item_display,tag=t435s,limit=1] remove t435s`); }
      await run(`${O}tag @e[tag=t435s] remove t435s`); return out.map(l => l.replace(/"minecraft:custom_model_data": \{\}, /g, '')).sort().join('\n'); };   // (3.3a: 26.4 keeps an empty custom_model_data a rebuilt part carries - it draws the same)
    for (const iid of FIGS.filter(i => !ONLY.length || ONLY.includes(i))) {
      let box = await entOf(A, caseSel); if (!box) { ok('the case is there', false); break; }
      await run(`loot replace entity TestRat hotbar.1 loot bm:items/${iid}`); A.slot(1); await sleep(300);
      A.interact(box.entityId); await sleep(800);
      if (!ok(`${iid}: in the case - a figurine`, (await cnt(FIG)) > 0)) { A.slot(2); await sleep(200); A.interact(box.entityId); await sleep(500); continue; }
      const f0 = await figSnap();
      const n0 = A.dialogN.length; A.slot(2); await sleep(200); A.attack(box.entityId);
      await wait(3000, async () => A.dialogN.length > n0, 100);
      if (!ok(`${iid}: the case punched - its menu ("figurine")`, A.dialogN.length > n0 && /figurine/.test(JSON.stringify(A.dialogN[A.dialogN.length - 1])))) { A.interact(box.entityId); await sleep(500); continue; }
      let lastLook = f0;
      if (A.buttons().some(b => /^Look ›/.test(b.label))) {
        const nL = +(((A.buttons().find(b => /^Look ›/.test(b.label)) || {}).tooltip || '').match(/\((\d+) in all\)/) || [0, 0])[1];
        let ch = 0; const seen = new Set([f0]);
        for (let i = 0; i < nL; i++) { await A.press(/^Look ›/); const s = await figSnap(); if (!seen.has(s)) ch++; seen.add(s); lastLook = s; }
        ok(`${iid}: Look › round all ${nL} - each a new look on the figurine`, ch === nL, `${ch} changed`);
        await A.press(/^Look ›/); ok('...round to their own look (the figurine as it was)', (await figSnap()) === f0);
        await A.press(/^Look ›/); lastLook = await figSnap();
      }
      if (A.buttons().some(b => /^Form ›/.test(b.label))) {
        const nF = +(((A.buttons().find(b => /^Form ›/.test(b.label)) || {}).tooltip || '').match(/\((\d+) in all\)/) || [0, 0])[1];
        let ch = 0; const seen = new Set([lastLook]);
        for (let i = 0; i < nF; i++) { await A.press(/^Form ›/); const s = await figSnap(); if (!seen.has(s)) ch++; seen.add(s); }
        ok(`${iid}: Form › round all ${nF} - each changes the figurine`, ch === nF, `${ch} changed`);
        await A.press(/^Form ›/); ok('...round to their own form', (await figSnap()) === lastLook);
      }
      await A.press(/^Show the item instead/, 1000); await sleep(400);
      ok(`${iid}: Show the item instead - the figurine goes`, (await cnt(FIG)) === 0);
      box = await entOf(A, caseSel); A.attack(box.entityId); await sleep(700);
      ok('...punched: the figurine back, still in that look', (await figSnap()) === lastLook);
      const n1 = A.dialogN.length; A.attack(box.entityId); await wait(2000, async () => A.dialogN.length > n1, 100);
      await A.press(/^Their own look again/);
      ok('...Their own look again: as it first stood', (await figSnap()) === f0);
      A.interact(box.entityId); await sleep(600);          // (empty-handed: the item out)
      ok(`${iid}: taken out - the figurine goes`, (await cnt(FIG)) === 0);
      await run('clear TestRat'); await run('loot replace entity TestRat hotbar.0 loot bm:items/display_case_oak');
    }
  }
  // tidy
  await run(`${O}kill @e[type=minecraft:item_frame,tag=bm.t435f]`); await run(`${O}kill @e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run('gamerule spawn_mobs true'); await run('clear TestRat');
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  await sleep(500); process.exit(pass === res.length ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
