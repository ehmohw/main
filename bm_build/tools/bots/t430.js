// t430 (3.2n): BATTLE MODES AND QUIET FOLLOWERS (phase292) - the owner: "Passive: They never attack other mobs. Neutral: They attack
// whatever mobs the player attacks (Passive, neutral, and other players included). Aggressive: Their current behavior"; "also
// need to be able to disable all follower particles". BM_PORT/BM_RCON as usual.
// rcon sets the stage (a stone floor, the items, a husk and a cow held still, health read back). A regular Survival player does the
// rest: Leo's crest used, the Partner Wheel used to open the Partners page, its Battle and Particles buttons pressed (each the
// button's own command, as the client received it), and the cow hit with a real attack.
//   Aggressive (the default): Leo goes for the husk; the cow left alone
//   Neutral: the husk left alone; the cow you hit becomes his foe (bm.ptg = your pid) and he hurts it
//   Passive: nothing is hurt by him, even what you hit; his own bite does nothing (attack_damage x0)
//   Particles: Off - his host carries bm.fnop within a second; On again - gone
//   Leo's own Settings page: Particles on / off - for him alone (bm.fnp_leo), his host quiet, the others' switch untouched
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 200) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const score = async (o, who = 'TestRat') => +((await run(`scoreboard players get ${who} ${o}`)).match(/has (-?\d+)/) || [0, -99])[1];
  const hpOf = async sel => { const m = (await run(`${O}data get entity ${sel} Health`)).match(/([\d.]+)f/); return m ? +m[1] : NaN; };
  const X = 22600, Y = 120, Z = 22600;
  const A = await bot('TestRat'); await sleep(2000); A.stand();
  const eidOf = async sel => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => ((+v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
    const e = Object.values(A.ents).find(e => e.objectUUID === u); return e ? e.entityId : null; };
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('scoreboard players set TestRat bm.fmode 0'); await run('tag TestRat remove bm.fnopp');
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`); await sleep(1500);
  await run(`${O}fill ${X - 20} ${Y} ${Z - 20} ${X + 20} ${Y} ${Z + 20} minecraft:stone`);
  await run(`${O}fill ${X - 20} ${Y + 1} ${Z - 20} ${X + 20} ${Y + 10} ${Z + 20} minecraft:air`);
  const clean = async () => run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..40]`);
  await clean(); await run('kill @e[type=minecraft:wolf,tag=bm.leopet]');
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(800);
  const use = async (slot) => { A.slot(slot); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(600); };
  await run('loot replace entity TestRat hotbar.0 loot bm:items/leo_crest'); await run('loot replace entity TestRat hotbar.1 loot bm:items/pwheel');
  await run('loot replace entity TestRat hotbar.2 minecraft:wooden_sword'); await sleep(600);
  const LEO = '@e[type=minecraft:wolf,tag=bm.leopet,limit=1]';
  await use(0);
  ok('Leo called', await wait(5000, async () => /count: 1|Found 1/i.test(await run(`${O}execute if entity ${LEO}`))));
  await sleep(4000);                                                   // (his arrival)
  const mob = (t, tag, dx) => run(`${O}summon minecraft:${t} ${X + dx} ${Y + 1} ${Z + 3} {Tags:["${tag}","bm.seen"],PersistenceRequired:1b,NoAI:1b,Health:200f,attributes:[{id:"minecraft:max_health",base:200d}]}`);
  const HUSK = `@e[type=minecraft:husk,tag=bm.t430h,limit=1]`, COW = `@e[type=minecraft:cow,tag=bm.t430c,limit=1]`;
  const stage = async () => { await run(`${O}kill @e[tag=bm.t430h]`); await run(`${O}kill @e[tag=bm.t430c]`); await mob('husk', 'bm.t430h', 3); await mob('cow', 'bm.t430c', -3); await sleep(500); };
  const hurt = async (sel, ms) => wait(ms, async () => (await hpOf(sel)) < 199);
  // the Partners page: the wheel used; a button pressed by its own words
  const page = async () => { await use(1); await wait(3000, async () => (await score('bm.menu')) === 3350); await sleep(300); };
  const press = async (re) => { await page(); const b = A.buttons().find(b => re.test(b.label || b.text || '')); if (!b) return false; A.click(re); await sleep(900); return true; };

  // ---- Aggressive (the default)
  console.log('---- Aggressive');
  await stage();
  ok('Aggressive (the default): Leo goes for the husk', await hurt(HUSK, 15000), `husk ${await hpOf(HUSK)}`);
  ok('...and leaves the cow alone', (await hpOf(COW)) >= 200, `cow ${await hpOf(COW)}`);

  // ---- Neutral
  console.log('---- Neutral');
  ok('the Partners page\'s Battle button: "Aggressive" - pressed: Neutral', (await press(/Battle: Aggressive/)) && (await score('bm.fmode')) === 1, `mode ${await score('bm.fmode')}`);
  await wait(2500, async () => (await score('bm.fmode', LEO.replace(',limit=1', ',limit=1'))) === 1);
  await stage();
  ok('Neutral: the husk left alone', !(await hurt(HUSK, 8000)), `husk ${await hpOf(HUSK)}`);
  A.slot(2); await sleep(300);
  const cow = await eidOf(COW); A.attack(cow); await sleep(600);
  const c0 = await hpOf(COW);
  ok('...you hit the cow: it is marked as your followers\' foe (bm.ptg = your pid)', (await score('bm.ptg', COW)) === (await score('bm.pid')), `ptg ${await score('bm.ptg', COW)}`);
  ok('...and Leo goes for it', await wait(12000, async () => (await hpOf(COW)) < c0 - 0.5), `cow ${c0} -> ${await hpOf(COW)}`);

  // ---- Passive
  console.log('---- Passive');
  ok('pressed again: Passive', (await press(/Battle: Neutral/)) && (await score('bm.fmode')) === 2, `mode ${await score('bm.fmode')}`);
  await sleep(1500);
  await stage();
  const husk = await eidOf(HUSK); A.slot(2); await sleep(300); A.attack(husk); await sleep(600);
  const h0 = await hpOf(HUSK);
  ok('Passive: even the husk you hit is left alone', !(await wait(8000, async () => (await hpOf(HUSK)) < h0 - 0.5)), `husk ${h0} -> ${await hpOf(HUSK)}`);
  ok('...and his own bite does nothing (attack_damage 0)', /\b0(\.0+)?\b/.test(await run(`${O}attribute ${LEO} minecraft:attack_damage get`)), await run(`${O}attribute ${LEO} minecraft:attack_damage get`));
  ok('pressed again: back to Aggressive', (await press(/Battle: Passive/)) && (await score('bm.fmode')) === 0);

  // ---- particles
  console.log('---- Particles');
  ok('Particles: On - pressed: Off', (await press(/Particles: On/)) && /bm\.fnopp/.test(await run('tag TestRat list')));
  ok('...his host is quiet (bm.fnop) within a second or two', await wait(3000, async () => /bm\.fnop\b/.test(await run(`${O}tag ${LEO} list`))));
  ok('Particles: Off - pressed: On again', (await press(/Particles: Off/)) && !/bm\.fnopp/.test(await run('tag TestRat list')));
  ok('...his host loud again', await wait(3000, async () => !/bm\.fnop\b/.test(await run(`${O}tag ${LEO} list`))));

  // ---- one follower's own: Leo's Settings page
  console.log('---- Leo\'s Settings page');
  await run('execute as TestRat at @s run function bm:p260/fs/open/leo'); await sleep(900);        // (stage: his Settings page open, as his menu's Settings button does)
  const pb = A.buttons().find(b => /^Particles: on/.test(b.label));
  ok('Leo\'s Settings page has "Particles: on"', !!pb, A.buttons().map(b => b.label).join(' | ').slice(0, 300));
  if (pb) { A.click(/^Particles: on/); await sleep(1200); }
  ok('...pressed: off for Leo (bm.fnp_leo), the page again showing "off"', /bm\.fnp_leo/.test(await run('tag TestRat list')) && A.buttons().some(b => /^Particles: off/.test(b.label)));
  ok('...his host is quiet (bm.fnop), the all-followers switch still on', !/bm\.fnopp/.test(await run('tag TestRat list')) && await wait(3000, async () => /bm\.fnop\b/.test(await run(`${O}tag ${LEO} list`))));
  A.click(/^Particles: off/); await sleep(1200);
  ok('...pressed again: on, and his host loud again', !/bm\.fnp_leo/.test(await run('tag TestRat list')) && await wait(3000, async () => !/bm\.fnop\b/.test(await run(`${O}tag ${LEO} list`))));

  await run('kill @e[type=minecraft:wolf,tag=bm.leopet]'); await clean();
  await run(`${O}fill ${X - 20} ${Y} ${Z - 20} ${X + 20} ${Y + 10} ${Z + 20} minecraft:air`);
  await run('clear TestRat'); await run('effect clear TestRat'); await run('scoreboard players set TestRat bm.menu 0'); await run('scoreboard players set TestRat bm.fmode 0');
  await run(`${O}forceload remove ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
