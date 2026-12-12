// t449 (3.4l): a mob a player names is nobody's foe; the Dread/Seraph's Treads step up a full block (and old copies are updated).
// The owner: "persistent mobs name-tagged by a player should never be targeted by followers in aggressive mode, nor should passive
// AoE armor/weapon attacks affect them" - "only mobs named by players, because many of the custom mobs in this pack have names".
// A regular (non-op) player in Aggressive mode calls Leo, then names a zombie with a real name tag (a use_entity packet). Beside it:
// an unnamed zombie and a pack-named one (a "Lucky" zombie). The named one is marked bm.named and left unhurt; the unnamed one and
// the Lucky one are fought (not marked). Then an OLD Dread Treads (no step height, item version 53) and an old Seraph's Treads in the
// inventory are re-synced: worn, each gives a step height of 1.1 (a full block) - the holy pair still holy.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; }; const O = 'execute in minecraft:overworld run ';
  const X = 24900, Y = 120, Z = 24900, P = 'NameRat';
  const A = await bot(P); await sleep(2000); A.stand();
  await run(`${O}forceload add ${X - 10} ${Z - 10} ${X + 10} ${Z + 10}`);
  await run(`${O}fill ${X - 10} ${Y} ${Z - 10} ${X + 10} ${Y} ${Z + 10} minecraft:stone`); await run(`${O}fill ${X - 10} ${Y + 1} ${Z - 10} ${X + 10} ${Y + 5} ${Z + 10} minecraft:air`);
  await run(`${O}fill ${X - 10} ${Y + 1} ${Z - 10} ${X + 10} ${Y + 4} ${Z + 10} minecraft:glass hollow`);
  await run(`${O}tp ${P} ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await run(`gamemode survival ${P}`); await run(`clear ${P}`); await run(`effect give ${P} minecraft:resistance infinite 4 true`); await run('time set midnight');
  const L = await run('scoreboard objectives list'); for (const o of (L.match(/\[[^\]]+\]/g) || []).map(x => x.slice(1, -1)).filter(x => /^bm\.\w*cd\w*$/.test(x))) await run(`scoreboard players set ${P} ${o} 0`);
  await run(`scoreboard players set ${P} bm.fmode 0`);
  // the zombies: kept still, side by side, 3 blocks out
  const Zs = [['named', X - 2], ['plain', X + 0], ['lucky', X + 2]];
  for (const [k, x] of Zs) await run(`${O}summon minecraft:zombie ${x + 0.5} ${Y + 1} ${Z + 3.5} {NoAI:1b,PersistenceRequired:1b,Tags:["t449","t449_${k}"],Silent:1b}`);
  await sleep(300);
  for (const [k] of Zs) await run(`${O}tag @e[tag=t449_${k}] remove t449`);   // (the named one must carry no tag but the pack's own check)
  for (const [k] of Zs) await run(`${O}tag @e[tag=t449_${k}] remove t449_${k}`);
  // (found again by position: x)
  const at = x => `@e[type=minecraft:zombie,x=${x + 0.5},y=${Y + 1},z=${Z + 3.5},distance=..0.6,limit=1]`;
  await run(`${O}execute as ${at(X + 2)} run function bm:mobs/lucky/zombie`);
  await sleep(2500);
  ok('the pack\'s named mob (Lucky) is not taken for a player\'s', !/bm\.named/.test(await run(`${O}data get entity ${at(X + 2)} Tags`)));
  // the name tag, used for real
  await run(`item replace entity ${P} hotbar.0 with minecraft:name_tag[minecraft:custom_name="Gerald"]`); A.slot(0); await sleep(400);
  const m = (await run(`${O}data get entity ${at(X - 2)} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/);
  const hx = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${hx.slice(0, 8)}-${hx.slice(8, 12)}-${hx.slice(12, 16)}-${hx.slice(16, 20)}-${hx.slice(20)}`;
  await run(`${O}tp ${P} ${X - 1.5} ${Y + 1} ${Z + 1.5} 0 20`); await sleep(600);
  const e = Object.values(A.ents).find(x => x.objectUUID === u); if (e) A.interact(e.entityId); await sleep(1500);
  ok('the player named it (Gerald)', /Gerald/.test(await run(`${O}data get entity ${at(X - 2)} CustomName`)));
  ok('...and it is marked bm.named', /bm\.named/.test(await run(`${O}data get entity ${at(X - 2)} Tags`)));
  ok('the unnamed one is not', !/bm\.named/.test(await run(`${O}data get entity ${at(X)} Tags`)));
  // Leo, in Aggressive
  await run(`loot replace entity ${P} hotbar.1 loot bm:items/leo_crest`); A.slot(1); await sleep(300); A.use(); await sleep(300); A.release();
  await run(`${O}tp ${P} ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 20`);
  const hp = async x => parseFloat(((await run(`${O}data get entity ${at(x)} Health`)).split(': ').pop()) || 'NaN');
  let hurtPlain = false, hurtLucky = false;
  for (let t = 0; t < 30 && !(hurtPlain && hurtLucky); t++) { await sleep(1000); const a = await hp(X), b = await hp(X + 2); hurtPlain ||= !(a >= 20); hurtLucky ||= !(b >= 45); }
  ok('Leo fights the unnamed zombie', hurtPlain);
  ok('...and the pack\'s Lucky one', hurtLucky);
  const hn = await hp(X - 2); ok('...but never Gerald', hn === 20, String(hn));
  await run(`${O}kill @e[type=minecraft:zombie,x=${X},y=${Y},z=${Z},distance=..12]`); await run(`${O}execute as @e[type=minecraft:wolf,tag=bm.leopet] run tp @s ~ -300 ~`);
  // the treads: old copies (item version 53, no step height), re-synced
  await run(`clear ${P}`); await sleep(500);
  const oldify = '[{"function":"minecraft:set_custom_data","tag":"{bmv:53}"},{"function":"minecraft:set_attributes","modifiers":[],"replace":true}]';
  await run(`loot replace entity ${P} hotbar.2 loot bm:items/dread_treads`); await run(`item modify entity ${P} hotbar.2 ${oldify}`);
  await sleep(2500);
  ok('...re-synced: it gains the step height', /step_height/.test(await run(`data get entity ${P} Inventory[{Slot:2b}].components."minecraft:attribute_modifiers"`)));
  A.slot(2); await sleep(300); A.use(); await sleep(300); A.release(); await sleep(800);
  const st = parseFloat((await run(`attribute ${P} minecraft:step_height get`)).match(/is ([\d.]+)/)?.[1]);
  ok('worn: step height 1.1 (a full block)', Math.abs(st - 1.1) < 0.01, String(st));
  await run(`clear ${P}`); await sleep(400);
  await run(`loot replace entity ${P} hotbar.3 loot bm:items/dread_treads`); await run(`item modify entity ${P} hotbar.3 bm:p182/up_dread_treads`); await run(`item modify entity ${P} hotbar.3 ${oldify}`);
  await sleep(2500);
  const c = await run(`data get entity ${P} Inventory[{Slot:3b}].components`);
  ok("an old Seraph's Treads, re-synced: steps a full block, still holy", /step_height/.test(c) && /bm_angel: 1b/.test(c) && /Seraph/.test(c));
  await run(`${O}forceload remove ${X - 10} ${Z - 10} ${X + 10} ${Z + 10}`); await run(`clear ${P}`); await run(`effect clear ${P}`);
  console.log(`${res.filter(x => x).length}/${res.length} passed`); A.end(); process.exit(0);
})();
