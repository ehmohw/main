// t426 (3.2l): THE KIT - the armour sets' tricks, the pairs, trios and openings with the companion mod (mod/.../gear/Kit.java,
// phase288). Fabric with the companion mod only:  BM_MOD=1 BM_PORT=25566 BM_RCON=25576 node t426.js
// A regular (non-op) player wears each set (rcon hands it over and sets the stage: the arena, dummies, the time of day) and does
// the trick for real - presses jump in mid-air, crouches, sprints, swings, mines.
//   AMBUSH (Shadowstep)    crouched and unseen, a blow from behind counts ~40% more than one from the front
//   SHOULDER (Juggernaut)  sprinting into a monster: it takes a blow and is thrown back
//   VEIN (Architect)       crouched, one iron ore mined: the four joined to it come too
//   UNDERTOW (Tidecaller)  a blow from the water slows the foe
//   BLOOD PRICE (Crimson)  under half health, a blow heals you
//   MIST STEP (Vampire)    at night, jump again in mid-air: a blink ahead
//   LOW GRAVITY (Xenoplate) jump again in mid-air: you're sent up
//   GROUND POUND (Plumber) crouch in mid-air, land: the monster beside you is struck
//   SPIN ATTACK (Hero)     hold crouch with a sword, let go: both monsters round you struck
//   SUNSTRIKE (Dawnbringer) in daylight, a blow sets the undead alight
//   LUCKY BREAK (Lucky)    a blow, sooner or later, misses you
//   STAR-SHIELD (Starforged) an arrow turned back at its shooter
//   OPENING                Leo's Shield Charge (his signature move) lands: "an opening" - your next blow on it: "OPENING!"
//   TAG TEAM               Leo and Henry, a pair: you and either of them on one foe in a moment: "TAG TEAM!"
//   FORMATION              Emma, Leo and Celi, a trio: all four of you on one foe: "FORMATION STRIKE!"
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 150) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const num = async (cmd) => { const r = await run(cmd); const m = r.match(/(-?\d+(?:\.\d+)?(?:E-?\d+)?)[dfbsL]?\s*$/); return m ? +m[1] : NaN; };
  const X = 21700, Y = 120, Z = 21700;
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);

  const A = await bot('TestRat'); await sleep(2000);
  const vint = (buf) => { let v = 0, s = 0, i = 0, b; do { b = buf[i++]; v |= (b & 0x7f) << s; s += 7; } while (b & 0x80); return v; };      // (both packets arrive raw: the entity's id first)
  const vel = []; A.on('entity_velocity', (p) => { if (vint(p.data) === A.eid) vel.push(Date.now()); });
  A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect clear TestRat');
  await run('time set 6000'); await run('weather clear');
  const diff = ((await run('difficulty')).match(/is (\w+)/) || [0, 'easy'])[1].toLowerCase(); await run('difficulty normal');
  await run(`${O}forceload add ${X - 32} ${Z - 32} ${X + 32} ${Z + 32}`); await sleep(1500);
  await run(`${O}fill ${X - 24} ${Y} ${Z - 24} ${X + 24} ${Y} ${Z + 24} minecraft:stone`);
  for (let y = Y + 1; y <= Y + 16; y += 8) await run(`${O}fill ${X - 24} ${y} ${Z - 24} ${X + 24} ${y + 7} ${Z + 24} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..50]`);

  const at = async (x, y, z, yaw = 0, pitch = 0) => { await run(`${O}tp TestRat ${x} ${y} ${z} ${yaw} ${pitch}`);
    await wait(2000, async () => A.pos && Math.abs(A.pos.x - x) < 0.05 && Math.abs(A.pos.z - z) < 0.05); A.pos.y = y; await sleep(300); };
  const SLOT = ['armor.head', 'armor.chest', 'armor.legs', 'armor.feet'];
  const P = ['helmet', 'chestplate', 'leggings', 'boots'];
  const SETS = { shadowstep: P.map(p => `shadowstep_${p}_1`), juggernaut: P.map(p => `juggernaut_${p}_1`), architect: P.map(p => `architect_${p}_1`),
    tidecaller: P.map(p => `tidecaller_${p}_1`), crimson: P.map(p => `crimson_${p}`), vampire: P.map(p => `vampire_${p}`), hero: P.map(p => `hero_${p}`),
    lucky: P.map(p => `lucky_${p}`), solar: P.map(p => `solar_${p}`), xenoplate: P.map(p => `xenoplate_${p}`), starforged: P.map(p => `starforged_${p}`),
    plumber: ['plumber_cap', 'plumber_shirt', 'plumber_overalls', 'plumber_boots'] };
  const wear = async (k) => { await run('effect clear TestRat'); for (let i = 0; i < 4; i++) await run(`loot replace entity TestRat ${SLOT[i]} loot bm:items/${SETS[k][i]}`); await sleep(400); };
  const sword = async () => { await run('item replace entity TestRat hotbar.0 with minecraft:netherite_sword'); A.slot(0); await sleep(200); };
  // (dummies: a husk, harmless and rooted - its own body still pushed about; or wholly still (NoAI) where its facing matters)
  let dn = 0;
  const dummy = async (x, z, { still = false, yaw = 0, hp = 1000, type = 'husk' } = {}) => { const t = `bm.t426d${++dn}`;
    await run(`${O}summon minecraft:${type} ${x} ${Y + 1} ${z} {Tags:["bm.t426","${t}","bm.seen"],PersistenceRequired:1b,Silent:1b,${still ? 'NoAI:1b,' : ''}Rotation:[${yaw}f,0f],`
      + `attributes:[{id:"minecraft:max_health",base:${hp}},{id:"minecraft:movement_speed",base:0},{id:"minecraft:attack_damage",base:0},{id:"minecraft:knockback_resistance",base:0}],Health:${hp}f}`);
    await sleep(400); return `@e[tag=${t},limit=1]`; };
  const eidOf = async (sel) => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => ((+v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
    await wait(5000, async () => Object.values(A.ents).some(e => e.objectUUID === u)); const e = Object.values(A.ents).find(e => e.objectUUID === u); return e ? e.entityId : null; };
  const hp = (sel) => num(`${O}data get entity ${sel} Health`);
  const pos = async (sel) => { const m = (await run(`${O}data get entity ${sel} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const swing = async (eid) => { await sleep(1000); A.attack(eid); await sleep(300); };     // (a full swing: the cooldown over)
  const clean = async () => { await run(`${O}kill @e[tag=bm.t426]`); A.input({}); await sleep(300); };
  const air = (y, on = false) => { A.pos.y = y; A.write('position', { x: A.pos.x, y, z: A.pos.z, flags: { onGround: on, hasHorizontalCollision: false } }); A.write('tick_end', {}); };
  const hover = async (y, ms) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { air(y); await sleep(50); } };

  // ================================================================== AMBUSH
  console.log('---- the sets');
  await wear('shadowstep'); await sword();
  await at(X + 0.5, Y + 1, Z - 1.1, 0);                                    // (in place first: the bot only learns of the dummy within its view)
  let d = await dummy(X + 0.5, Z + 0.5, { still: true, yaw: 0 });          // (facing south, +Z)
  let e = await eidOf(d);
  A.input({ shift: true });
  ok('Shadowstep, crouched: unseen (the set\'s own invisibility)', await wait(3000, async () => /passed/.test(await run('execute if entity @a[name=TestRat,nbt={active_effects:[{id:"minecraft:invisibility"}]}]'))));
  A.bars.length = 0;
  let h0 = await hp(d); await swing(e); const back = h0 - await hp(d);
  const amb = A.bars.some(b => /Ambush/.test(b));
  await at(X + 0.5, Y + 1, Z + 2.1, 180); A.input({ shift: true }); await sleep(3200);
  h0 = await hp(d); await swing(e); const front = h0 - await hp(d);
  ok('AMBUSH: a blow from behind while unseen counts ~40% more than one from the front ("Ambush!")', amb && back > front * 1.3 && back < front * 1.5, `behind ${back.toFixed(2)} front ${front.toFixed(2)} (its eid ${e})`);
  await clean();

  // ================================================================== SHOULDER CHECK
  await wear('juggernaut');
  d = await dummy(X + 0.5, Z + 0.5);
  await at(X + 0.5, Y + 1, Z - 3, 0);
  const p0 = await pos(d); h0 = await hp(d);
  A.write('entity_action', { entityId: A.eid, actionId: 'start_sprinting', jumpBoost: 0 }); A.input({ forward: true, sprint: true });
  await A.walkTo(X + 0.5, Z - 0.3, 0.25);
  await sleep(800);
  const p1 = await pos(d); const took = h0 - await hp(d);
  A.write('entity_action', { entityId: A.eid, actionId: 'stop_sprinting', jumpBoost: 0 }); A.input({});
  ok('SHOULDER CHECK: sprinting into a monster - it takes a blow and is thrown back', took >= 2 && p1 && p1[2] - p0[2] > 0.8, `took ${took} moved ${p1 && (p1[2] - p0[2]).toFixed(2)}`);
  await clean();

  // ================================================================== VEIN
  await wear('architect');
  await run('item replace entity TestRat hotbar.0 with minecraft:netherite_pickaxe[enchantments={"minecraft:efficiency":5}]'); A.slot(0);
  const VX = X + 3, VZ = Z + 3;
  for (const [dx, dy, dz] of [[0, 1, 0], [0, 2, 0], [0, 3, 0], [1, 2, 0], [1, 3, 1]]) await run(`${O}setblock ${VX + dx} ${Y + dy} ${VZ + dz} minecraft:iron_ore`);
  await at(VX + 0.5, Y + 1, VZ - 1.5, 0, 30); A.input({ shift: true }); await sleep(400);
  await A.mine(VX, Y + 1, VZ, 400, 2); await sleep(800);
  let left = 0; for (const [dx, dy, dz] of [[0, 1, 0], [0, 2, 0], [0, 3, 0], [1, 2, 0], [1, 3, 1]]) if (/passed/.test(await run(`${O}execute if block ${VX + dx} ${Y + dy} ${VZ + dz} minecraft:iron_ore`))) left++;
  // (the iron, all of it: the drops merge into stacks, and some may be picked up already)
  const RI = `@e[type=minecraft:item,x=${VX},y=${Y},z=${VZ},distance=..8,nbt={Item:{id:"minecraft:raw_iron"}}]`;
  await run('scoreboard players set #t426 bm.rng 0'); await run(`${O}execute as ${RI} store result score @s bm.rng run data get entity @s Item.count`);
  await run(`${O}execute as ${RI} run scoreboard players operation #t426 bm.rng += @s bm.rng`);
  const iron = +((await run('scoreboard players get #t426 bm.rng')).match(/has (-?\d+)/) || [0, NaN])[1] + ((await run('clear TestRat minecraft:raw_iron 0')).match(/Found (\d+)/) || [0, 0])[1] * 1;
  ok('VEIN: crouched, one iron ore mined - the four joined to it come too (each dropping its iron)', left === 0 && iron >= 5, `left ${left}, raw iron ${iron}`);
  A.input({}); await run(`${O}kill @e[type=minecraft:item,x=${VX},y=${Y},z=${VZ},distance=..8]`); await clean();
  // (...and stood up, it's one block as ever)
  for (const dy of [1, 2]) await run(`${O}setblock ${VX} ${Y + dy} ${VZ} minecraft:iron_ore`);
  await sleep(300); await A.mine(VX, Y + 1, VZ, 400, 2); await sleep(600);
  ok('...standing, an ore is one block as ever', /passed/.test(await run(`${O}execute if block ${VX} ${Y + 2} ${VZ} minecraft:iron_ore`)));
  await run(`${O}fill ${VX - 1} ${Y + 1} ${VZ - 1} ${VX + 2} ${Y + 4} ${VZ + 2} minecraft:air`); await run(`${O}kill @e[type=minecraft:item,x=${VX},y=${Y},z=${VZ},distance=..8]`);

  // ================================================================== UNDERTOW
  await wear('tidecaller'); await sword();
  await run(`${O}fill ${X - 2} ${Y + 1} ${Z - 4} ${X + 2} ${Y + 1} ${Z - 2} minecraft:water`);
  d = await dummy(X + 0.5, Z + 0.5); e = await eidOf(d);
  await at(X + 0.5, Y + 1, Z - 1.5, 0);         // (at the pool's edge... in it)
  await at(X + 0.5, Y + 1, Z - 2.5, 0);
  await swing(e); await sleep(300);
  ok('UNDERTOW: a blow from the water - the foe slowed (and dragged in)', /passed/.test(await run(`${O}execute if entity ${d.replace(',limit=1]', ',nbt={active_effects:[{id:"minecraft:slowness"}]}]')}`)));
  await clean(); await run(`${O}fill ${X - 12} ${Y + 1} ${Z - 14} ${X + 12} ${Y + 1} ${Z + 8} minecraft:air replace minecraft:water`); await sleep(500);
  await run(`${O}fill ${X - 12} ${Y + 1} ${Z - 14} ${X + 12} ${Y + 1} ${Z + 8} minecraft:air replace minecraft:water`);      // (the pool's spread too)
  await at(X + 0.5, Y + 1, Z - 6.5, 0);
  d = await dummy(X + 0.5, Z - 5); e = await eidOf(d);
  await swing(e); await sleep(300);
  ok('...on dry land, not', !/passed/.test(await run(`${O}execute if entity ${d.replace(',limit=1]', ',nbt={active_effects:[{id:"minecraft:slowness"}]}]')}`)));
  await clean();

  // ================================================================== BLOOD PRICE
  await wear('crimson'); await sword();
  await run('gamerule natural_health_regeneration false');      // (no natural healing to muddle it - put back after)
  await run('damage TestRat 13 minecraft:out_of_world'); await sleep(600);
  d = await dummy(X + 0.5, Z + 0.5); e = await eidOf(d);
  await at(X + 0.5, Y + 1, Z - 1.1, 0);
  const ph0 = await num('data get entity TestRat Health');
  await swing(e); await sleep(150);
  const ph1 = await num('data get entity TestRat Health');
  ok('BLOOD PRICE: under half health, a blow heals you (a little)', ph0 < 10 && ph1 - ph0 >= 0.5 && ph1 - ph0 <= 4.2, `${ph0} -> ${ph1}`);
  await run('effect give TestRat minecraft:instant_health 1 5 true'); await run('effect give TestRat minecraft:saturation 2 5 true');
  await sleep(300);
  const ph2 = await num('data get entity TestRat Health'); await swing(e); await sleep(150);
  ok('...at full health, nothing', Math.abs(await num('data get entity TestRat Health') - ph2) < 0.4);
  await run('gamerule natural_health_regeneration true');
  await clean(); await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);      // (the Revenants the hurt raised)

  // ================================================================== MIST STEP
  await wear('vampire'); await run('time set 18000');
  await at(X + 0.5, Y + 1, Z - 6.5, 0); A.unstand();
  await hover(Y + 2.2, 400); A.input({}); await hover(Y + 2.2, 150);
  const z0 = A.pos.z; A.input({ jump: true }); await hover(Y + 2.2, 100);
  const blinked = await wait(1500, async () => A.pos.z - z0 > 4);
  ok('MIST STEP: at night, jump again in mid-air - a blink ahead', blinked, `z ${z0.toFixed(2)} -> ${A.pos.z.toFixed(2)}`);
  A.input({}); await at(X + 0.5, Y + 1, Z - 6.5, 0); A.stand(); await run('time set 6000'); await sleep(400);
  A.unstand(); await hover(Y + 2.2, 400); A.input({}); await hover(Y + 2.2, 150);
  const z1 = A.pos.z; A.input({ jump: true }); await hover(Y + 2.2, 800);
  ok('...by day, not', Math.abs(A.pos.z - z1) < 0.5);
  A.input({}); await at(X + 0.5, Y + 1, Z - 6.5, 0); A.stand();

  // ================================================================== LOW GRAVITY
  await wear('xenoplate'); await sleep(500);
  A.unstand(); await hover(Y + 2.2, 400); A.input({}); await hover(Y + 2.2, 150);
  vel.length = 0; A.input({ jump: true }); await hover(Y + 2.2, 400);
  const sent = vel.length;
  A.input({}); await hover(Y + 2.2, 150); A.input({ jump: true }); await hover(Y + 2.2, 400);
  ok('LOW GRAVITY: jump again in mid-air - sent up; once a jump', sent >= 1 && vel.length === sent, `pushes ${sent}, then ${vel.length}`);
  A.input({}); await at(X + 0.5, Y + 1, Z - 6.5, 0); A.stand();

  // ================================================================== GROUND POUND
  await wear('plumber'); await sleep(300);
  d = await dummy(X + 2, Z - 6.5); h0 = await hp(d);
  A.unstand(); await hover(Y + 4, 400); A.input({}); await hover(Y + 4, 150);
  vel.length = 0; A.input({ shift: true }); await hover(Y + 4, 200);
  const down = vel.length;
  for (let y = Y + 3.5; y > Y + 1; y -= 0.8) { air(y); await sleep(50); }
  for (let i = 0; i < 6; i++) { air(Y + 1, true); await sleep(50); }
  await sleep(400);
  const pound = h0 - await hp(d);
  ok('GROUND POUND: crouch in mid-air - slammed down; land: the monster beside you struck', down >= 1 && pound >= 4, `push ${down}, it took ${pound}`);
  A.input({}); A.stand(); await clean();

  // ================================================================== SPIN ATTACK
  await wear('hero'); await sword();
  await at(X + 0.5, Y + 1, Z + 0.5, 0);
  const d1 = await dummy(X + 3, Z + 0.5), d2 = await dummy(X - 2, Z + 0.5), d3 = await dummy(X + 0.5, Z + 7);
  const hs = [await hp(d1), await hp(d2)];
  const e3 = await eidOf(d3); const struck = new Set(); const onDmg = (p) => struck.add(p.data ? vint(p.data) : p.entityId); A.on('damage_event', onDmg);      // (the far one: by the blows it's sent, not its health - the pack may make a fresh monster something else)
  A.input({ shift: true }); await sleep(2000); A.bars.length = 0; A.input({}); await sleep(600);
  A.off('damage_event', onDmg);
  const hs2 = [await hp(d1), await hp(d2)];
  ok('SPIN ATTACK: hold crouch with a sword, let go - both monsters round you struck ("Spin Attack!"), the far one not',
     hs2[0] < hs[0] - 3 && hs2[1] < hs[1] - 3 && e3 !== null && !struck.has(e3) && A.bars.some(b => /Spin Attack/.test(b)), `${hs} -> ${hs2}, far one struck ${struck.has(e3)}`);
  A.input({ shift: true }); await sleep(500); A.input({}); await sleep(500);
  ok('...a short crouch: no spin', (await hp(d1)) === hs2[0]);
  await clean();

  // ================================================================== SUNSTRIKE
  await wear('solar'); await sword(); await sleep(1200);
  d = await dummy(X + 0.5, Z + 2); e = await eidOf(d);
  await at(X + 0.5, Y + 1, Z + 0.9, 0); await swing(e); await sleep(200);
  ok('SUNSTRIKE: in daylight under open sky, a blow sets the undead alight', (await num(`${O}data get entity ${d} Fire`)) > 0);
  await clean();

  // ================================================================== LUCKY BREAK
  await wear('lucky'); await run('effect give TestRat minecraft:resistance 120 2 true');
  d = await dummy(X + 0.5, Z + 4, { still: true });
  A.bars.length = 0; let lucky = false;
  for (let i = 0; i < 60 && !lucky; i++) { await run(`${O}damage TestRat 5 minecraft:mob_attack by ${d}`); await sleep(550); lucky = A.bars.some(b => /Lucky break/.test(b));
    if (i % 5 === 4) await run('effect give TestRat minecraft:instant_health 1 3 true'); }
  ok('LUCKY BREAK: one big blow in ten misses you ("Lucky break!")', lucky);
  await clean();

  // ================================================================== STAR-SHIELD
  await wear('starforged'); await run('effect give TestRat minecraft:resistance 60 2 true');
  await run(`${O}summon minecraft:skeleton ${X + 6.5} ${Y + 1} ${Z + 0.5} {Tags:["bm.t426","bm.t426sk","bm.seen"],NoAI:1b,PersistenceRequired:1b,Silent:1b,UUID:[I;426,426,426,426],attributes:[{id:"minecraft:max_health",base:200}],Health:200f}`);
  await at(X + 0.5, Y + 1, Z + 0.5, 0); A.stand(); A.bars.length = 0;
  const sk0 = await hp('@e[tag=bm.t426sk,limit=1]');
  await run(`${O}summon minecraft:arrow ${X + 0.5} ${Y + 4} ${Z + 0.5} {Motion:[0d,-1.6d,0d],damage:4d,Owner:[I;426,426,426,426],Tags:["bm.t426"]}`);
  await wait(3000, async () => A.bars.some(b => /Star-shield/.test(b)));
  await sleep(400);
  const sk1 = await hp('@e[tag=bm.t426sk,limit=1]');
  ok('STAR-SHIELD: an arrow turned back at whoever shot it ("Star-shield!")', A.bars.some(b => /Star-shield/.test(b)) && sk1 < sk0, `skeleton ${sk0} -> ${sk1}`);
  await clean();

  // ================================================================== the followers
  console.log('---- the followers');
  await run('clear TestRat'); await run('effect clear TestRat'); await run('effect give TestRat minecraft:resistance 600 3 true');
  await at(X + 0.5, Y + 1, Z - 8.5, 0); A.stand();
  // (a follower the stage put away faints - a rest timer (p68's stand, Henry's own): cleared, so each is called fresh)
  const fresh = async () => { await run(`${O}kill @e[type=minecraft:armor_stand,tag=bm.ffas]`); for (const o of ['bm.hycd', 'bm.lecd', 'bm.emcd', 'bm.cecd']) await run(`scoreboard players set TestRat ${o} 0`); };
  const call = async (item, tag, slot) => { await fresh(); await run(`loot replace entity TestRat hotbar.${slot} loot bm:items/${item}`); A.slot(slot); await sleep(300); A.use(); await sleep(200);
    return wait(5000, async () => (await cnt(`@e[tag=${tag}]`)) >= 1); };
  const gone = async (tag) => { await run(`${O}execute as @e[tag=${tag}] on passengers run kill @s`); await run(`${O}kill @e[tag=${tag}]`); await sleep(400); };
  ok('Leo called (a regular player\'s summons)', await call('leo_crest', 'bm.leopet', 1)); await sleep(2000);
  await sword();
  // OPENING: Leo's Shield Charge needs a foe 3.5-10 from him
  A.bars.length = 0;
  // (you fight beside it, a blow a second - your followers with you; it stands still, so you stay at its side)
  const fight = async (n, re) => { await at(X + 0.5, Y + 1, Z - 3.8, 0); for (let i = 0; i < n; i++) { A.attack(e); await sleep(1000); if (A.bars.some(b => re.test(b))) return true; } return false; };
  // (his charge needs room - a foe 3.5 to 10 from him. Followers arrive a few blocks out in front of you now (3.2u's arrival), so each
  //  round puts a fresh dummy 7 blocks on from wherever Leo stands; when the charge lands you step in beside it and strike)
  const opening = await (async () => { for (let r = 0; r < 7; r++) { await run(`${O}kill @e[tag=bm.t426]`);
    const lp = await pos('@e[tag=bm.leopet,limit=1]'); if (!lp) continue;
    const dz = Math.round(lp[2] + 7) + 0.5; d = await dummy(X + 0.5, dz, { hp: 2000, still: true }); e = await eidOf(d); A.bars.length = 0;
    if (await wait(9000, async () => A.bars.some(b => /An opening/.test(b)), 100)) { await at(X + 0.5, Y + 1, dz - 1.3, 0);
      for (let i = 0; i < 4; i++) { A.attack(e); await sleep(500); if (A.bars.some(b => /OPENING!/.test(b))) return true; } }
    await at(X + 0.5, Y + 1, Z - 8.5, 0); await sleep(1500); } return false; })();
  await run(`${O}kill @e[tag=bm.t426]`); d = await dummy(X + 0.5, Z - 2.5, { hp: 2000, still: true }); e = await eidOf(d);
  ok('OPENING: Leo\'s Shield Charge lands - "an opening" - and your next blow on it: "OPENING!"', opening && A.bars.some(b => /An opening/.test(b)), A.bars.slice(-3).join(' | '));
  // TAG TEAM: Leo and Henry, a pair
  ok('Henry called too - Leo and Henry, a pair (marked for the mod)', await call('henry_tag', 'bm.hypet', 2) &&
     await wait(5000, async () => (await cnt('@e[tag=bm.leopet,scores={bm.mduo=1..}]')) === 1 && (await cnt('@e[tag=bm.hypet,scores={bm.mduo=1..}]')) === 1));
  await sword(); A.bars.length = 0;
  const tag = await fight(45, /TAG TEAM/);
  ok('TAG TEAM: you and your pair on one foe within a moment: "TAG TEAM!"', tag, A.bars.slice(-3).join(' | '));
  // FORMATION: Emma, Leo and Celi
  await gone('bm.hypet');
  ok('Emma and Celi called - with Leo, The Princess\'s Guard (a trio, marked for the mod)', await call('emma_ribbon', 'bm.emmapet', 2) && await call('celi_charm', 'bm.celipet', 3) &&
     await wait(6000, async () => (await cnt('@e[scores={bm.mtrio=1..}]')) === 3));
  await sword(); A.bars.length = 0;
  const form = await fight(90, /FORMATION STRIKE/);
  ok('FORMATION: all four of you on one foe within 8 s: "FORMATION STRIKE!"', form, A.bars.slice(-3).join(' | '));
  for (const t of ['bm.leopet', 'bm.emmapet', 'bm.celipet']) await gone(t);
  await clean();

  await run(`difficulty ${diff}`); await run('clear TestRat'); await run('effect clear TestRat');
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..50]`);
  console.log(`\n${res.filter(Boolean).length}/${res.length} passed`);
  await run(`${O}forceload remove ${X - 32} ${Z - 32} ${X + 32} ${Z + 32}`);
  A.end(); R.end(); process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
