// t425 (3.2l): THE HARD FIGHTS, HARDER - the companion mod's side of the hard bosses (mod/.../boss/Fights.java, phase287).
// Fabric with the companion mod only:  BM_MOD=1 BM_PORT=25566 BM_RCON=25576 node t425.js
// Two regular (non-op) players against a real Malevolent Snowbeast, risen at a spot rcon clears (rcon sets the stage: the arena,
// the boss's rise, items handed over, a staged blow from the boss for the parry and the combo, a marker for the warnings).
//   CHEESE     an ender pearl thrown in the fight is refused (and the boss opens a sigil under the thrower); a block placed
//              crumbles; a boat is no refuge (out of it at once)
//   SUSTAIN    a golden apple eaten: its cooldown (20 s); healing at 60%; one totem a fight (the second doesn't save you)
//   PRECISION  a shield raised just before a blow parries it (no harm; the boss hurt); raised too long ago, the blow lands; two
//              different blows in a row both land in full; the same blow twice doesn't; strong gear: "takes your measure"
//   WEAK POINT a blow on the Snowbeast's hat counts for more than one on its body (the player aims, /bmcompanion aim says where)
//   TARGET     the one shooting it from afar becomes its target (bm.mpick, bm.dbtgt) - though the other stands nearer
//   WARNINGS   a modded player (the bot registers the mod's channel) is sent each hazard near them, filling as its moment comes
//   HEALTH     max health past 1024
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 150) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const num = async (cmd) => { const r = await run(cmd); const m = r.match(/(-?\d+(?:\.\d+)?(?:E-?\d+)?)[dfbsL]?\s*$/); return m ? +m[1] : NaN; };
  const X = 21300, Y = 120, Z = 21300;
  const HOST = '@e[type=minecraft:husk,tag=bm.db_snow,limit=1]';
  const hp = async () => num(`${O}data get entity ${HOST} Health`);
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);

  const A = await bot('TestRat'); await sleep(2000);
  const B = await bot('TestRat2'); await sleep(2000);
  // (the mod's channel: a modded client says it can take bmcompanion:show - then it's sent the hazards near it)
  const warns = [];
  A.on('custom_payload', (p) => { if (p.channel !== 'bmcompanion:show') return;
    try { const t = nbt.simplify(nbt.protos.big.parsePacketBuffer('anonymousNbt', p.data).data); if (t.screen === 'warn') warns.push(t); } catch (e) {} });
  A.write('custom_payload', { channel: 'minecraft:register', data: Buffer.from('bmcompanion:show\0bmcompanion:ask') });
  const cools = []; A.on('set_cooldown', (p) => cools.push(p));
  A.stand(); B.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  for (const n of ['TestRat', 'TestRat2']) { await run(`gamemode survival ${n}`); await run(`clear ${n}`); await run(`effect clear ${n}`); }
  await run('time set 6000'); await run('weather clear');
  const diff = ((await run('difficulty')).match(/is (\w+)/) || [0, 'easy'])[1].toLowerCase(); await run('difficulty normal');      // (blows as dealt: Easy would shrink a mob's)
  await run(`${O}forceload add ${X - 40} ${Z - 40} ${X + 40} ${Z + 40}`); await sleep(1500);
  await run(`${O}fill ${X - 30} ${Y} ${Z - 30} ${X + 30} ${Y} ${Z + 30} minecraft:stone`);
  for (let y = Y + 1; y <= Y + 24; y += 8) await run(`${O}fill ${X - 30} ${y} ${Z - 30} ${X + 30} ${y + 7} ${Z + 30} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..60]`);
  // (the stage: the boss rises at the middle; the players a little way off)
  await run(`${O}kill @e[tag=bm.db_snow]`); await run(`${O}kill @e[tag=bm.dbr_snow]`);
  const tp = async (who, x, z, yaw = 0, pitch = 0) => { await run(`${O}tp ${who} ${x} ${Y + 1} ${z} ${yaw} ${pitch}`); await sleep(400); };
  await tp('TestRat', X + 0.5, Z - 8.5, 0); await tp('TestRat2', X + 0.5, Z - 3.5, 0);
  await run(`${O}execute positioned ${X + 0.5} ${Y + 1} ${Z - 5} run function bm:p197/snow/rise`);
  ok('the Snowbeast rises', await wait(4000, async () => (await cnt(HOST)) === 1));
  await run(`${O}data merge entity ${HOST} {NoAI:1b}`);
  ok('...and wakes: the fight is on (it can be hurt)', await wait(8000, async () => /0b/.test(await run(`${O}data get entity ${HOST} Invulnerable`))));
  for (const n of ['TestRat', 'TestRat2']) await run(`effect give ${n} minecraft:resistance 600 4 true`);     // (the Nullify spares it: the boss's own blows can't end the test)
  // (its Nullify, every 45 s, strips every blessing - Instant Health and the shelter included: held off while the test needs them)
  const calm = async () => { await run(`${O}scoreboard players set ${HOST} bm.nuc -900`); await run(`${O}scoreboard players set ${HOST} bm.dba 0`); await run(`${O}scoreboard players set ${HOST} bm.dbx 900`);      // (and no attack of its own)
    for (const n of ['TestRat', 'TestRat2']) await run(`scoreboard players set ${n} bm.nul 0`); await sleep(150); };
  await calm();
  await sleep(1500);

  // ================================================================== cheese
  console.log('---- cheese');
  A.bars.length = 0;
  await run('item replace entity TestRat hotbar.1 with minecraft:ender_pearl 4'); A.slot(1); await sleep(300);
  A.use(); await sleep(800);
  ok('an ender pearl thrown in the fight: refused - no pearl flies', (await cnt(`@e[type=minecraft:ender_pearl,x=${X},y=${Y},z=${Z},distance=..40]`)) === 0 &&
     A.bars.some(b => /holds you here/.test(b)), A.bars.slice(-1).join(''));
  ok('...still in their pocket', /Count: 1|passed/i.test(await run('execute if items entity TestRat hotbar.1 minecraft:ender_pearl[count=4]')));
  ok('...and the Snowbeast answers: a sigil opens under them', await wait(1500, async () => (await cnt(`@e[type=minecraft:marker,tag=bm.dbfzm_snow,x=${X},y=${Y},z=${Z},distance=..40]`)) >= 1));
  await sleep(2500);
  await run('item replace entity TestRat hotbar.2 with minecraft:cobblestone 8'); A.slot(2); await sleep(300);
  await tp('TestRat', X + 0.5, Z - 8.5, 0, 60);
  A.useOn(X, Y, Z - 7, 1); await sleep(400);
  const placed = /passed/i.test(await run(`${O}execute if block ${X} ${Y + 1} ${Z - 7} minecraft:cobblestone`));
  ok('a block placed in the fight...', placed);
  ok('...crumbles a moment later', await wait(3500, async () => /passed/i.test(await run(`${O}execute if block ${X} ${Y + 1} ${Z - 7} minecraft:air`))));
  await run(`${O}summon minecraft:oak_boat ${X + 0.5} ${Y + 1} ${Z - 10.5} {Tags:["bm.t425"]}`); await sleep(300);
  await run('ride TestRat mount @e[type=minecraft:oak_boat,tag=bm.t425,limit=1]');
  ok('a boat is no refuge: out of it at once', await wait(1500, async () => /passed/i.test(await run('execute as TestRat unless predicate bm:p238/ground if entity @s[nbt=!{RootVehicle:{}}]')) ||
     !/RootVehicle/.test(await run('data get entity TestRat RootVehicle'))));
  await run(`${O}kill @e[tag=bm.t425]`); await tp('TestRat', X + 0.5, Z - 8.5, 0);

  // ================================================================== sustain
  console.log('---- sustain');
  await calm();
  cools.length = 0;
  await run('item replace entity TestRat hotbar.3 with minecraft:golden_apple 3'); await run('effect give TestRat minecraft:hunger 2 255 true'); await sleep(2200);
  A.slot(3); await sleep(300); A.use(); await sleep(2400); A.release(); await sleep(400);
  ok('a golden apple eaten in the fight: then a cooldown (20 s)', cools.some(c => /golden_apple/.test(JSON.stringify(c)) && (c.cooldownTicks || c.ticks) >= 300), JSON.stringify(cools).slice(0, 200));
  await run('effect clear TestRat'); await run('effect give TestRat minecraft:saturation 1 0 true');
  await run('effect clear TestRat'); await run('effect give TestRat minecraft:instant_health 1 3 true'); await sleep(900);
  await run(`${O}execute as ${HOST} run damage TestRat 10 bm:dread by @s`); await sleep(100);
  const h0 = await num('data get entity TestRat Health'); await run('effect give TestRat minecraft:instant_health 1 0 true'); await sleep(150);
  const h1 = await num('data get entity TestRat Health'), gain = h1 - h0;
  ok('healing in the fight: 60% (Instant Health: 2.4 of 4)', Math.abs(gain - 2.4) < 0.15, `+${gain.toFixed(2)} (${h0} -> ${h1})`);
  await run('effect give TestRat minecraft:instant_health 1 3 true'); await sleep(500);
  A.chats.length = 0;
  await run('item replace entity TestRat weapon.offhand with minecraft:totem_of_undying');
  await run(`${O}execute as ${HOST} run damage TestRat 200 bm:dread by @s`); await sleep(800);
  ok('a totem: it saves them, once', A.health > 0 && A.chats.some(c => /won't again/.test(c)), `health ${A.health} | ${A.chats.slice(-1)}`);
  await run('effect clear TestRat'); await run('effect give TestRat minecraft:instant_health 1 3 true'); await sleep(500);
  await run('item replace entity TestRat weapon.offhand with minecraft:totem_of_undying');
  await run(`${O}execute as ${HOST} run damage TestRat 200 bm:dread by @s`); await sleep(800);
  ok('...a second totem in the same fight: nothing left to give', A.chats.some(c => /nothing left to give/.test(c)) && /passed/i.test(await run('execute if items entity TestRat weapon.offhand minecraft:totem_of_undying')),
     A.chats.slice(-2).join(' | '));
  await sleep(2500);       // (they respawn)
  await tp('TestRat', X + 0.5, Z - 8.5, 0); await run('clear TestRat');

  // ================================================================== precision: parry, combo, measure
  console.log('---- precision');
  await calm();
  await run('effect clear TestRat'); await run('effect give TestRat minecraft:instant_health 1 3 true'); await sleep(400);
  await run('item replace entity TestRat hotbar.4 with minecraft:shield'); A.slot(4); await sleep(300);
  await tp('TestRat', X + 0.5, Z - 8.5, 0, 10);
  A.bars.length = 0; let bh = await hp(), ph = A.health;
  A.use(); await sleep(120);
  await run(`${O}execute as ${HOST} run damage TestRat 6 bm:dread by @s`); await sleep(500);
  ok('a shield raised just before its blow: PARRIED - no harm', A.health === ph && A.bars.some(b => /PARRIED/.test(b)), `health ${ph} -> ${A.health} | ${A.bars.slice(-1)}`);
  ok('...the blow turned back on it', (await hp()) < bh, `${bh} -> ${await hp()}`);
  await sleep(1200);           // (held up too long now)
  ph = A.health; A.bars.length = 0;
  await run(`${O}execute as ${HOST} run damage TestRat 6 bm:dread by @s`); await sleep(500);
  ok('...held up too long: the blow lands', A.health < ph && !A.bars.some(b => /PARRIED/.test(b)), `health ${ph} -> ${A.health}`);
  A.release(); await sleep(800);
  await run('effect give TestRat minecraft:instant_health 1 3 true'); await sleep(700);
  const php = async () => num('data get entity TestRat Health');
  ph = await php();
  await run(`${O}execute as ${HOST} run damage TestRat 4 minecraft:generic by @s`); await run(`${O}execute as ${HOST} run damage TestRat 3 bm:dread by @s`);
  let ph2 = await php();
  ok('two different blows in a row: both land in full (7)', Math.abs((ph - ph2) - 7) < 0.3, `${ph} -> ${ph2}`);
  await sleep(1000); await run('effect give TestRat minecraft:instant_health 1 3 true'); await sleep(700);
  ph = await php();
  await run(`${O}execute as ${HOST} run damage TestRat 4 bm:dread by @s`); await run(`${O}execute as ${HOST} run damage TestRat 3 bm:dread by @s`);
  ph2 = await php();
  ok('...the same blow twice: the second does not (4)', Math.abs((ph - ph2) - 4) < 0.3, `${ph} -> ${ph2}`);
  A.chats.length = 0;
  for (const [s, i] of [['armor.head', 'netherite_helmet'], ['armor.chest', 'netherite_chestplate'], ['armor.legs', 'netherite_leggings'], ['armor.feet', 'netherite_boots']])
    for (const n of ['TestRat', 'TestRat2']) await run(`item replace entity ${n} ${s} with minecraft:${i}`);
  for (const n of ['TestRat', 'TestRat2']) await run(`item replace entity ${n} weapon.mainhand with minecraft:netherite_sword`);
  ok('strong gear: it "takes your measure - and hits harder for it"', await wait(3000, async () => A.chats.some(c => /takes your measure/.test(c))), A.chats.slice(-1).join(''));
  for (const n of ['TestRat', 'TestRat2']) await run(`clear ${n}`);

  // ================================================================== a weak point: the hat
  console.log('---- weak point');
  await run('item replace entity TestRat hotbar.0 with minecraft:iron_sword'); A.slot(0);
  await run('effect give TestRat minecraft:strength 60 2 true');
  const aim = async () => (await run('execute as TestRat at @s run bmcompanion aim')).replace(/^.*Aimed at: /, '');
  const eidOf = async (sel) => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => ((+v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
    const e = Object.values(A.ents).find(e => e.objectUUID === u); return e ? e.entityId : null; };
  const eid = await eidOf(HOST);
  // (it walks and turns as it fights: each time, stand 4.5 in front of where it is now, face it, and sweep the crosshair up it)
  const find = async (want) => {
    const m = (await run(`${O}data get entity ${HOST} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/);
    const yaw = +((await run(`${O}data get entity ${HOST} Rotation[0]`)).match(/(-?[\d.]+)f?\s*$/) || [0, 0])[1];
    const a = yaw * Math.PI / 180, px = +m[1] - Math.sin(a) * 4.5, pz = +m[3] + Math.cos(a) * 4.5, face = (yaw + 180) % 360;
    for (let pitch = -60; pitch <= 30; pitch += 2) {
      await run(`${O}tp TestRat ${px.toFixed(2)} ${Y + 1} ${pz.toFixed(2)} ${face.toFixed(1)} ${pitch}`); await sleep(60);
      if ((await aim()).includes(`: ${want} x`)) return pitch;
    }
    return null; };
  const blow = async (want) => { await sleep(900); const p = await find(want); if (p === null) return null; const b = await hp(); A.attack(eid); await sleep(600); return b - (await hp()); };
  const dh = await blow('hat'), db = await blow('body');
  ok('the crosshair finds the hat and the body', dh !== null && db !== null, `eid ${eid}`);
  ok('a blow on its hat counts for more than one on its body', dh !== null && db !== null && db > 0 && dh > db * 1.5, `hat ${dh} body ${db}`);
  await run('effect clear TestRat'); await run('effect give TestRat minecraft:resistance 600 4 true');

  // ================================================================== its target: the archer
  console.log('---- target');
  await calm();
  // (the archer off to one side, out past 6; the other close in on the far side - nearer to it, and out of the line of fire)
  const AX = X + 12.5, AZ = Z - 8.5;
  await tp('TestRat2', X + 0.5, Z + 4.5, 180); await tp('TestRat', AX, AZ, 0, 0);
  await run('item replace entity TestRat hotbar.5 with minecraft:bow'); await run('item replace entity TestRat hotbar.6 with minecraft:arrow 64'); A.slot(5); await sleep(300);
  const sh = async () => { const d = await run(`${O}data get entity ${HOST} Pos`); const m = d.match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/);
    const dz = +m[3] - AZ, dx = +m[1] - AX, dy = (+m[2] + 2.5) - (Y + 2.62);
    const yaw = -Math.atan2(dx, dz) * 180 / Math.PI, pitch = -Math.atan2(dy, Math.hypot(dx, dz)) * 180 / Math.PI;
    await run(`${O}tp TestRat ${AX} ${Y + 1} ${AZ} ${yaw.toFixed(1)} ${pitch.toFixed(1)}`); await sleep(250); const b = await hp(); A.use(); await sleep(1100); A.release(); await sleep(120); const ar = await cnt(`@e[type=minecraft:arrow,x=${X},y=${Y},z=${Z},distance=..40]`); await sleep(400);
    console.log(`   shot at ${m.slice(1).map(v => (+v).toFixed(1)).join(',')} yaw ${yaw.toFixed(1)} pitch ${pitch.toFixed(1)}: boss ${b} -> ${await hp()}, TestRat2 ${await num('data get entity TestRat2 Health')}, arrows ${ar}`); };
  const hb = await hp();
  for (let i = 0; i < 8 && !/bm\.mpick/.test(await run('data get entity TestRat Tags')); i++) await sh();
  ok('the one shooting it from afar: its target now (bm.mpick)', await wait(1500, async () => /bm\.mpick/.test(await run('data get entity TestRat Tags'))),
     `boss ${hb} -> ${await hp()}; arrows ${await cnt(`@e[type=minecraft:arrow,x=${X},y=${Y},z=${Z},distance=..40]`)}; holding ${await run('data get entity TestRat SelectedItem.id')}; invulnerable ${await run(`${O}data get entity ${HOST} Invulnerable`)}`);
  ok('...it turns on them (bm.dbtgt), though the other stands nearer', await wait(1500, async () => /bm\.dbtgt/.test(await run('data get entity TestRat Tags'))) &&
     !/bm\.dbtgt/.test(await run('data get entity TestRat2 Tags')));
  ok('..."turns on you, archer!"', A.bars.some(b => /archer/.test(b)));

  // ================================================================== warnings, for a modded player
  console.log('---- warnings');
  warns.length = 0;
  await tp('TestRat', X + 0.5, Z - 12.5, 0);
  await run(`${O}summon minecraft:marker ${X + 6.5} ${Y + 1.1} ${Z - 12.5} {Tags:["bm.dbcurse"]}`);
  ok('a curse ring near a modded player: they are sent it', await wait(2000, async () => warns.some(w => (w.h || []).some(h => h.k === 0 && Math.abs(h.r - 2.5) < 0.01))),
     JSON.stringify(warns.slice(-1)).slice(0, 200));
  await sleep(1000);
  const ps = warns.flatMap(w => (w.h || []).filter(h => h.k === 0 && Math.abs(h.r - 2.5) < 0.01).map(h => h.p));
  ok('...filling as its moment comes', ps.length > 3 && ps[ps.length - 1] > ps[0], ps.map(p => p.toFixed(2)).join(' '));
  ok('...and cleared once it bursts', await wait(2500, async () => warns.length && (warns[warns.length - 1].h || []).length === 0));

  // ================================================================== the Sovereign's sweep: its true arc, and real cover (a host staged with a pool of its own)
  console.log('---- the sweep and cover');
  await run(`${O}kill @e[tag=bm.db_snow]`); await run(`${O}kill @e[tag=bm.dbr_snow]`); await sleep(500);
  await run(`${O}summon minecraft:husk ${X + 0.5} ${Y + 1} ${Z + 0.5} {Tags:["bm.usov","bm.svlive","bm.t425"],NoAI:1b,Silent:1b,Invulnerable:1b,Rotation:[0f,0f],attributes:[{id:"minecraft:max_health",base:740d}],Health:740f}`);
  await run(`${O}scoreboard players set @e[tag=bm.t425] bm.svph 1`); await run(`${O}scoreboard players set @e[tag=bm.t425] bm.svhp 640`); await sleep(800);
  const mt = async () => (await run('data get entity TestRat Tags')).match(/bm\.m(arc|cov)\b/g) || [];
  const where = async (x, z) => { await run(`${O}tp TestRat ${X + x} ${Y + 1} ${Z + z}`); await sleep(400); return mt(); };
  ok('the sweep\'s arc: in front of it', (await where(0.5, 6.5)).includes('bm.marc'));
  ok('...out to the side, ahead', (await where(6.5, 3.5)).includes('bm.marc'));
  ok('...not behind it', !(await where(0.5, -6.5)).includes('bm.marc'));
  ok('...nor beyond its reach', !(await where(0.5, 18.5)).includes('bm.marc'));
  ok('cover: in the open, none', !(await where(0.5, 8.5)).includes('bm.mcov'));
  await run(`${O}fill ${X - 2} ${Y + 1} ${Z + 5} ${X + 2} ${Y + 6} ${Z + 5} minecraft:stone`);
  ok('...a wall between: covered', (await where(0.5, 8.5)).includes('bm.mcov'));
  await run(`${O}fill ${X - 2} ${Y + 1} ${Z + 5} ${X + 2} ${Y + 6} ${Z + 5} minecraft:air`); await run(`${O}kill @e[tag=bm.t425]`);

  // ================================================================== max health past 1024
  await run(`${O}summon minecraft:husk ${X + 20} ${Y + 1} ${Z + 20} {Tags:["bm.t425"],NoAI:1b,attributes:[{id:"minecraft:max_health",base:3000d}],Health:3000f}`); await sleep(300);
  ok('max health past 1024 (3000)', (await num(`${O}data get entity @e[tag=bm.t425,limit=1] Health`)) === 3000);
  await run(`${O}kill @e[tag=bm.t425]`);

  await run(`${O}kill @e[tag=bm.db_snow]`); await run(`${O}kill @e[tag=bm.dbr_snow]`); await run(`${O}kill @e[type=minecraft:marker,tag=bm.dbfzm]`);
  await run(`${O}forceload remove ${X - 40} ${Z - 40} ${X + 40} ${Z + 40}`);
  for (const n of ['TestRat', 'TestRat2']) { await run(`clear ${n}`); await run(`effect clear ${n}`); }
  await run(`difficulty ${diff}`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`);
  A.end(); B.end(); R.end(); process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
