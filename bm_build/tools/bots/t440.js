// t440 (3.4a): FOLLOWER LIFE (mod/.../life: Life, Touch, Reactions, Idle, Fetch, Scenes, Memory, Bonds) - the owner: "do all 10 ...
// make [bubbles and blips] configurable ... I really like the unique interactions for duos and trios". Fabric with the mod only:
//   BM_PORT=25566 BM_RCON=25576 node t440.js
// A regular (non-op) player with the mod's channel calls Bender, Henry and Nia with their own items, then (every step a real packet):
//   ROSTER     on joining, the client half of the roster (liferoster: bodies, bones, voices); the bodies name each part's role
//   PETTING    sneak + right-click Bender with an empty hand: a gesture on his bones, a pet counted
//   GIFTS      a bone (his love): a line of his, taken, bond up; a pufferfish (he hates it): a line, NOT taken; dirt: passes through
//   EMOTES     the wheel's emote ring (Wave, as the client sends it): each of them waves back; one of them says so
//   SETTINGS   chatter and fetching sent from the client: the server keeps them
//   FETCHING   a drop out of reach (an emerald, no thrower): one of them carries it (lifec) and it lands in your inventory;
//              fetching off: it stays on the ground
//   SCENES     the zoomies (Bender, Henry, Nia - rcon starts it, as the stage): each of them speaks in it
// And a second regular player WITHOUT the mod: his Bender's lines come to him in chat ("Bender: ...").
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 24600, Y = 120, Z = 24600;
  const report = async (who = 'TestRat') => await run(`bmcompanion life ${who}`);
  const has = async (item, who = 'TestRat') => +(((await run(`clear ${who} ${item} 0`)).match(/Found (\d+)/) || [0, 0])[1]);
  const uuidOf = async (sel) => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };

  const A = await bot('TestRat'); await sleep(800);
  // (read after someone joins: an empty server pauses its ticks, and the mod sets the flag at the start of each tick)
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);
  const screens = [];
  A.on('custom_payload', (p) => { if (p.channel !== 'bmcompanion:show') return;
    try { const t = nbt.simplify(nbt.protos.big.parsePacketBuffer('anonymousNbt', p.data).data); if (t.screen !== 'crew') screens.push(t); } catch (e) {} });
  A.write('custom_payload', { channel: 'minecraft:register', data: Buffer.from('bmcompanion:show\0bmcompanion:ask') });
  const ask = (o) => { const v = { type: 'compound', name: '', value: {} };
    for (const [k, x] of Object.entries(o)) v.value[k] = typeof x === 'number' ? { type: 'int', value: x } : { type: 'string', value: String(x) };
    A.write('custom_payload', { channel: 'bmcompanion:ask', data: nbt.protos.big.createPacketBuffer('anonymousNbt', v) }); };
  const seen = (fn) => screens.some(fn);
  const entOf = async (who, sel) => { const u = await uuidOf(sel); return Object.values(who.ents).find(e => e.objectUUID === u); };
  const touch = async (who, sel, sneak = true) => { const e = await entOf(who, sel); if (!e) return false;
    if (sneak) { who.input({ shift: true }); await sleep(250); }
    who.interact(e.entityId, sneak); await sleep(600);
    if (sneak) { who.input({}); await sleep(200); } return true; };
  A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('weather clear');
  for (const o of ['bm.bvcd', 'bm.hycd', 'bm.nicd']) await run(`scoreboard players set TestRat ${o} 0`);
  await run(`${O}forceload add ${X - 20} ${Z - 20} ${X + 20} ${Z + 20}`);
  await run(`${O}fill ${X - 14} ${Y} ${Z - 14} ${X + 14} ${Y} ${Z + 14} minecraft:grass_block`);
  await run(`${O}fill ${X - 14} ${Y + 1} ${Z - 14} ${X + 14} ${Y + 6} ${Z + 14} minecraft:air`);
  await run(`${O}kill @e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 -80`); await sleep(1500);
  ok('on joining with the mod: the roster\'s client half (28 followers\' bodies and voices)', await wait(4000, async () => seen(t => t.screen === 'liferoster' && /"bender"/.test(t.j) && /"gdoodle"/.test(t.j))),
     screens.map(t => t.screen).join(','));

  // ---------------------------------------------------------------- called with their own items
  const kit = ['bv_ball', 'henry_tag', 'nia_bell'];
  for (let i = 0; i < kit.length; i++) await run(`loot replace entity TestRat hotbar.${i} loot bm:items/${kit[i]}`);
  await sleep(500);
  for (let i = 0; i < kit.length; i++) { A.slot(i); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(1800); }
  const BV = '@e[type=minecraft:wolf,tag=bm.bvpet,limit=1,sort=nearest]';
  ok('Bender, Henry and Nia called with their ball, tag and bell', await wait(8000, async () => /bender/.test(await report()) && /henry/.test(await report()) && /nia/.test(await report())), await report());
  ok('...the bodies name each part\'s role (Bender: head, tail, legs)', await wait(4000, async () => seen(t => t.screen === 'bodies' && (t.b || []).some(b => b.k === 'bender' && /head/.test(b.r) && /tail/.test(b.r) && /legfr/.test(b.r)))));
  await sleep(2500);

  // ---------------------------------------------------------------- petting
  await run(`${O}execute as ${BV} at @s run tp TestRat ^ ^ ^1.6 facing entity @s eyes`); await sleep(800);
  A.slot(8); await sleep(250);
  const pets0 = +(((await report()).match(/bender: [^\n]*pets (\d+)/) || [])[1] ?? -1);
  screens.length = 0;
  await touch(A, BV);
  const bvId = (await entOf(A, BV) || {}).entityId;
  ok('sneak + right-click Bender, empty-handed: he leans in (a wag on his bones)', await wait(3000, async () => seen(t => t.screen === 'lifeg' && t.a === bvId && t.g === 'wag')),
     JSON.stringify(screens.filter(t => t.screen === 'lifeg')));
  const pets = async () => +(((await report()).match(/bender: [^\n]*pets (\d+)/) || [])[1] ?? -1);
  ok('...a pet counted', await wait(2000, async () => await pets() === pets0 + 1), `${pets0} -> ${await pets()}`);

  // ---------------------------------------------------------------- gifts
  await run('item replace entity TestRat hotbar.8 with minecraft:bone 3'); await sleep(400);
  const b0 = +(((await report()).match(/bender: [^\n]*bond (\d+)/) || [])[1] || 0);
  screens.length = 0;
  await touch(A, BV);
  ok('a bone (his love): Bender says so', await wait(3000, async () => seen(t => t.screen === 'say' && t.k === 'bender')), JSON.stringify(screens.filter(t => t.screen === 'say')));
  ok('...and takes it (3 -> 2)', await has('minecraft:bone') === 2);
  ok('...the bond grows (a gift, loved: 4 points)', +(((await report()).match(/bender: [^\n]*bond (\d+)/) || [])[1] || 0) >= b0 + 4, await report());
  await run('item replace entity TestRat hotbar.8 with minecraft:pufferfish 1'); await sleep(400);
  screens.length = 0;
  await touch(A, BV);
  ok('a pufferfish (he hates it): a line - and he won\'t take it', await wait(3000, async () => seen(t => t.screen === 'say' && t.k === 'bender')) && await has('minecraft:pufferfish') === 1);
  await run('item replace entity TestRat hotbar.8 with minecraft:dirt 1'); await sleep(400);
  screens.length = 0;
  await touch(A, BV); await sleep(800);
  ok('dirt (nothing to him): passes through - no line, still held', !seen(t => t.screen === 'say' && t.k === 'bender') && await has('minecraft:dirt') === 1);
  ok('...to the pack, as before: sneak + right-click sits him down', await wait(3000, async () => /bender: [^\n]*flags 1/.test(await report())), await report());
  await touch(A, BV, false);
  ok('...and a right-click stands him up again', await wait(3000, async () => /bender: [^\n]*flags 0/.test(await report())), await report());
  await run('item replace entity TestRat hotbar.8 with minecraft:air'); await sleep(300);

  // ---------------------------------------------------------------- the emote ring
  await sleep(1500);
  screens.length = 0;
  ask({ op: 'emote', e: 'wave' });
  ok('the emote ring\'s Wave: all three wave back', await wait(3000, async () => new Set(screens.filter(t => t.screen === 'lifeg' && t.g === 'wave').map(t => t.a)).size === 3),
     JSON.stringify(screens.filter(t => t.screen === 'lifeg')));
  ok('...and one of them says something', seen(t => t.screen === 'say' && /bender|henry|nia/.test(t.k)));

  // ---------------------------------------------------------------- settings from the client
  ask({ op: 'life_opt', fetch: 0, chatter: 2 }); await sleep(600);
  ok('settings from the client: fetching off, chatter "lots"', /fetch off, chatter 2/.test(await report()), (await report()).split('\n')[0]);

  // ---------------------------------------------------------------- fetching
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(1200);
  await run(`${O}summon minecraft:item ${X + 0.5} ${Y + 1} ${Z + 7.5} {Item:{id:"minecraft:emerald",count:1}}`);
  await sleep(6000);
  const onGround = await run(`${O}execute if entity @e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..12]`);
  ok('fetching off: the emerald stays on the ground', await has('minecraft:emerald') === 0 && /count: 1/i.test(onGround), onGround + ' / ' + await report());
  ask({ op: 'life_opt', fetch: 1, chatter: 1 }); await sleep(400);
  screens.length = 0;
  ok('fetching on: one of them brings it - in your inventory', await wait(20000, async () => await has('minecraft:emerald') === 1, 500), await report());
  ok('...carried in its mouth on the way (lifec: minecraft:emerald)', seen(t => t.screen === 'lifec' && t.i === 'minecraft:emerald'));

  // ---------------------------------------------------------------- a trio scene
  await sleep(1500);
  screens.length = 0;
  const sc = await run('bmcompanion life TestRat scene zoomies');
  ok('the zoomies start (Bender, Henry, Nia)', /Playing zoomies/.test(sc), sc);
  ok('...and each of them has a line in it', await wait(12000, async () => ['bender', 'henry', 'nia'].every(k => seen(t => t.screen === 'say' && t.k === k))),
     screens.filter(t => t.screen === 'say').map(t => t.k + ': ' + t.t).join(' | '));
  ok('...with gestures on their bones (the wag, the sit)', seen(t => t.screen === 'lifeg' && t.g === 'wag') && seen(t => t.screen === 'lifeg' && t.g === 'sit'));

  // ---------------------------------------------------------------- an owner without the mod: chat
  const B = await bot('TestMouse'); await sleep(800); B.stand();
  await run('gamemode survival TestMouse'); await run('clear TestMouse'); await run('effect give TestMouse minecraft:resistance 900 4 true');
  await run('scoreboard players set TestMouse bm.bvcd 0');
  await run(`${O}tp TestMouse ${X - 8.5} ${Y + 1} ${Z + 0.5} 0 -80`); await sleep(1500);
  await run('loot replace entity TestMouse hotbar.0 loot bm:items/bv_ball'); await sleep(300);
  B.slot(0); await sleep(250); B.use(); await sleep(400); B.release();
  const BM = '@e[type=minecraft:wolf,tag=bm.bvpet,limit=1,sort=nearest]';
  ok('TestMouse (no mod) calls his own Bender', await wait(8000, async () => /bender/.test(await report('TestMouse'))));
  await sleep(2500);
  await run(`${O}execute as TestMouse at @s as ${BM} at @s run tp TestMouse ^ ^ ^1.6 facing entity @s eyes`); await sleep(800);
  await run('item replace entity TestMouse hotbar.1 with minecraft:bone 1'); B.slot(1); await sleep(400);
  B.chats.length = 0;
  await touch(B, BM);
  ok('...a bone given: Bender\'s line comes to him in chat ("Bender: ...")', await wait(3000, async () => B.chats.some(c => /Bender[: ] ?["(]/.test(c))), B.chats.slice(-3).join(' | '));

  for (const w of ['TestRat', 'TestMouse']) await run(`${O}execute as @e[type=minecraft:wolf,tag=bm.bvpet] if score @s bm.pid = ${w} bm.pid run tp @s ~ -500 ~`);
  await run('kill @e[type=minecraft:wolf,tag=bm.hypet]'); await run('kill @e[type=minecraft:wolf,tag=bm.nipet]');
  await run('clear TestRat'); await run('clear TestMouse');
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  A.end(); B.end(); await sleep(500); process.exit(pass === res.length ? 0 : 1);
})();
