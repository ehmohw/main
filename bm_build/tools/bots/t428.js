// t428 (3.2m): WHERE A FOLLOWER ARRIVES, AND WHAT IT BRINGS - the owner: "follower's, when summoned, spawn right on top of the
// player, ruining the ability to see their summoning animation"; "a lot of the time, the followers also run in or spawn in floating
// off of the ground"; "weapons don't keep up with followers in certain animations (Leo, Celi, and Democratus ... in their spawning
// animations)"; "Emma's wings vanish when she performs certain animations during her wraithfire form and they do not come back";
// "players can view followers in the 3d gallery even if they haven't unlocked them yet"; and the Gem of Creativity's art skin, its
// default, as it arrives.
//   BM_PORT/BM_RCON as usual (with the mod: BM_MOD=1 BM_PORT=25566 BM_RCON=25576).
// rcon sets the stage: a stone floor, the items, a page's menu score. Everything else is a regular Survival player: the summon items
// used (looking down at the floor, and looking up at the sky - the two ways it went wrong), the wheel's own Gallery buttons pressed.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 150) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const nbt = async (sel, path) => (await run(`${O}data get entity ${sel} ${path}`)).replace(/^.*?has the following entity data: /, '');
  const pos = async (sel) => { const m = (await nbt(sel, 'Pos')).match(/\[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const X = 22400, Y = 120, Z = 22400;
  const A = await bot('TestRat'); await sleep(2000); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('weather clear');
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`); await sleep(1500);
  await run(`${O}fill ${X - 20} ${Y} ${Z - 20} ${X + 20} ${Y} ${Z + 20} minecraft:stone`);
  await run(`${O}fill ${X - 20} ${Y + 1} ${Z - 20} ${X + 20} ${Y + 10} ${Z + 20} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..40]`);
  const at = async (pitch) => { await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 ${pitch}`);
    await wait(2000, async () => A.pos && Math.abs(A.pos.x - X - 0.5) < 0.05 && Math.abs(A.pos.pitch - pitch) < 1); await sleep(300); };
  const use = async (slot) => { A.slot(slot); await sleep(250); A.use(); await sleep(150); };

  // ================================================================== where they arrive
  // [key, item, host selector, its weapon part, the hand it's held in, its arrival's own length]
  const WHO = [['leo', 'leo_crest', '@e[type=minecraft:wolf,tag=bm.leopet,limit=1]', 'bm.lp_trident', 'bm.lp_armr'],
               ['celi', 'celi_charm', '@e[type=minecraft:wolf,tag=bm.celipet,limit=1]', 'bm.cp6_spear', 'bm.cp6_armr'],
               ['demo', 'demo_seal', '@e[type=minecraft:wolf,tag=bm.dmpet,limit=1]', 'bm.dp_scythe', 'bm.dp_arml'],
               ['fishy', 'fy_bowl', '@e[type=minecraft:wolf,tag=bm.fypet,limit=1]', null, null],
               ['gem', 'creativity_gem', '@e[type=minecraft:wolf,tag=bm.cgpet,limit=1]', null, null]];
  for (const [k, iid, host, wpn, hand] of WHO) for (const [pitch, how] of [[70, 'looking down at the floor'], [-35, 'looking up']]) {
    console.log(`---- ${k}, ${how}`);
    await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..40]`); await run('clear TestRat');
    // (the one just killed fainted: its rest timer cleared, so each call is a fresh one)
    await run(`${O}kill @e[type=minecraft:armor_stand,tag=bm.ffas]`); for (const o of ['bm.lecd', 'bm.cecd', 'bm.dmcd', 'bm.fycd', 'bm.cgcd']) await run(`scoreboard players set TestRat ${o} 0`);
    await run(`loot replace entity TestRat hotbar.0 loot bm:items/${iid}`); await sleep(3000);   // (the last arrival's own run over first)
    await at(pitch); await use(0);
    const came = await wait(3000, async () => (await cnt(host)) === 1, 100);
    if (!came) { await run('execute as TestRat run function bm:p58/count'); console.log('  #fc', await run('scoreboard players get #fc bm.rng'), '|', await run(`${O}execute as @e[type=minecraft:wolf,x=${X},y=${Y},z=${Z},distance=..40] run data get entity @s Tags`), '| bars', A.bars.slice(-3).join(' / ')); }
    if (!ok(`${k}: called, ${how}`, came, came ? '' : (A.bars.slice(-2).concat(A.chats.slice(-2))).join(' | '))) continue;
    const p = await pos(host);
    const dx = p[0] - (X + 0.5), dz = p[2] - (Z + 0.5), d = Math.hypot(dx, dz);
    ok(`${k}: arrives in front of you, out where you can watch (2+ blocks), not on top of you`, d >= 1.9 && dz > 0.5, `${d.toFixed(2)} out, dz ${dz.toFixed(2)}`);
    ok(`${k}: ...on the floor, not floating`, Math.abs(p[1] - (Y + 1)) < 0.05, `y ${p[1].toFixed(3)} (floor ${Y + 1})`);
    if (wpn) {      // (a held weapon, through the arrival: at the hand's joint every tick, as the arm is)
      // (both read in ONE command, so in one tick: two separate reads can straddle a tick while the body moves)
      let miss = 0, n = 0;
      for (let i = 0; i < 12; i++) {
        const r = await run(`${O}execute as @e[type=minecraft:item_display,tag=${wpn},limit=1,sort=nearest,x=${X},y=${Y},z=${Z}] at @s if entity @e[type=minecraft:item_display,tag=${hand},distance=..0.05]`);
        if (/passed|failed/i.test(r)) { n++; if (!/passed/.test(r)) miss++; }
        await sleep(120);
      }
      ok(`${k}: the weapon keeps up through the arrival (at the hand's joint every tick)`, n >= 10 && miss === 0, `${miss} of ${n} reads off the hand`);
    }
    if (k === 'gem') {
      const m = (await nbt('@e[type=minecraft:item_display,tag=bm.cgp_body,limit=1,sort=nearest,x=' + X + ',y=' + Y + ',z=' + Z + ']', 'item.components."minecraft:item_model"')).replace(/"/g, '');
      ok('gem: arrives in its art skin (the default)', /cg_body_(a|w|e|aw|ae)$/.test(m), m);   // (3.4t: the season's art skin in its season - _w all December)
    }
  }
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..40]`); await run('clear TestRat');

  // ================================================================== Emma's wings, through a fidget in her Ethereal Form
  console.log('---- Emma');
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await at(0); await use(0);
  const EM = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]';
  await wait(3000, async () => (await cnt(EM)) === 1); await sleep(5000);
  const WING = `@e[type=minecraft:item_display,tag=bm.ep_wingr,limit=1,sort=nearest,x=${X},y=${Y},z=${Z}]`;
  const wsc = async () => +(((await nbt(WING, 'transformation.scale[0]')).match(/(-?[\d.]+)/) || [0, -1])[1]);
  await run(`${O}execute as ${EM} at @s run function bm:p57/ascend`); await sleep(1500);         // (stage: her Ethereal Form, wings out)
  const s0 = await wsc();
  await run(`${O}execute as ${EM} at @s run function bm:life/emma/fidget`); await sleep(400);    // (stage: one of her idle fidgets, as loop/second starts them)
  const fid = await cnt(`@e[type=minecraft:marker,tag=bm.lfa_emma]`);
  await wait(15000, async () => (await cnt(`@e[type=minecraft:marker,tag=bm.lfa_emma]`)) === 0, 300); await sleep(600);
  const s1 = await wsc();
  ok('Emma, ethereal: her wings out, a fidget played - and her wings still out after it', s0 > 0.1 && fid === 1 && Math.abs(s1 - s0) < 0.01, `before ${s0}, after ${s1}, fidget ${fid}`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..40]`); await run('clear TestRat');

  // ================================================================== the Gallery: nobody shown before they're met
  console.log('---- the Gallery');
  await run('scoreboard players set TestRat bm.menu 3350');            // (stage: the Partner Wheel's page open)
  for (const w of ['emma', 'celi', 'zib', 'cecil', 'killerwatt', 'leo', 'demo', 'apo']) await run(`advancement revoke TestRat only bm:met/${w}`);
  await run('advancement grant TestRat only bm:met/emma'); await run('clear TestRat'); await at(0);
  A.cmd('trigger bm.act set 3353'); await sleep(1500);
  const figs = await cnt(`@e[type=minecraft:item_display,tag=bm.galx,x=${X},y=${Y},z=${Z},distance=..12]`);
  const qs = await cnt(`@e[type=minecraft:text_display,tag=bm.galsp,x=${X},y=${Y},z=${Z},distance=..12]`);
  ok('the Gallery\'s first page: Emma (met) a figurine; the seven not met only a "?" - nothing of them', qs === 7 && figs > 0 && figs <= 12, `figure parts ${figs}, question marks ${qs}`);
  await run('kill @e[tag=bm.galx]');
  for (const w of ['celi', 'leo', 'demo']) await run(`advancement grant TestRat only bm:met/${w}`);

  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..40]`);
  await run(`${O}fill ${X - 20} ${Y} ${Z - 20} ${X + 20} ${Y + 10} ${Z + 20} minecraft:air`);
  await run('clear TestRat'); await run('effect clear TestRat');
  await run(`${O}forceload remove ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
