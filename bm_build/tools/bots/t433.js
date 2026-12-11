// t433 (3.2r): YOUR CREW - the companion mod's follower HUD, orders, radial Partner Wheel and pathing (mod/.../body/Crew.java,
// body/FollowerAI.java, ui/Ui.java; the screens in menu/CrewHud, PartnerWheel, BmDialogScreen). Fabric with the mod only:
//   BM_PORT=25566 BM_RCON=25576 node t433.js
// A regular (non-op) player whose client says it has the mod (it registers the mod's channel, as a modded client does) and sends
// what the mod's keys and wheel send. rcon sets the stage: a floor, the ribbon and the Partner Wheel handed over, a zombie to fight,
// a walled room with a door, the player moved to a spot (where a walk would take too long).
//   HUD        the crew feed every half second: Emma, her colour, her health, her mode, her charge, her entity id
//   HOLD       held: she stays at her post while you walk off (12 blocks); the feed says ■; again: she follows
//   ATTACK     at a zombie: the order stands (the feed's ⚔ in red, its seconds), she's set on it; at nothing: refused
//   REGROUP    from 30 blocks off (and on hold): she comes back, the hold ended
//   RALLY      her signature move's cooldown cleared; a second rally waits out its own cooldown
//   WHEEL      no wheel: the wheel's list refused; carrying it: the list (her rows, the page's own buttons); one pressed (Send home)
//              does just what the page does; a command that isn't the page's own is refused; the key tapped: the Partners page
//   PATHING    a closed wooden door between you: she opens it and comes through (no teleport)
const { bot, rcon, sleep } = require('./lib_resp');
const nbt = require('prismarine-nbt');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 200) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 22800, Y = 120, Z = 22800;
  const EM = '@e[type=minecraft:cat,tag=bm.emmapet,limit=1]';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const pos = async (sel) => { const m = (await run(`${O}data get entity ${sel} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/); return m ? m.slice(1).map(Number) : null; };
  const dist = (a, b) => a && b ? Math.hypot(a[0] - b[0], a[2] - b[2]) : 999;
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);

  await run('gamerule spawn_mobs false');      // (no mob spawned in the dark under the floor for her to go after (⚔) - put back after)
  await run(`${O}forceload add ${X - 48} ${Z - 48} ${X + 48} ${Z + 48}`); await sleep(1500);
  await run(`${O}fill ${X - 45} ${Y} ${Z - 20} ${X + 45} ${Y} ${Z + 20} minecraft:stone`);
  for (let y = Y + 1; y <= Y + 9; y += 3) await run(`${O}fill ${X - 45} ${y} ${Z - 20} ${X + 45} ${y + 2} ${Z + 20} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..60]`); await run(`kill ${EM.replace(',limit=1', '')}`);
  const A = await bot('TestRat'); await sleep(800);
  const tp = async (x, z, yaw = 0, pitch = 0) => { await run(`${O}tp TestRat ${x} ${Y + 1} ${z} ${yaw} ${pitch}`); await sleep(500); };
  await tp(X + 0.5, Z + 0.5); await sleep(800); A.stand();
  // (the mod's channel, as a modded client has it: the crew feed and the screens come in; asks go out)
  const feeds = [], screens = [];
  A.on('custom_payload', (p) => { if (p.channel !== 'bmcompanion:show') return;
    try { const t = nbt.simplify(nbt.protos.big.parsePacketBuffer('anonymousNbt', p.data).data);
      if (t.screen === 'crew') feeds.push({ at: Date.now(), ...t }); else screens.push(t); } catch (e) {} });
  A.write('custom_payload', { channel: 'minecraft:register', data: Buffer.from('bmcompanion:show\0bmcompanion:ask') });
  const ask = (o) => { const v = { type: 'compound', name: '', value: {} };
    for (const [k, x] of Object.entries(o)) v.value[k] = typeof x === 'number' ? { type: 'int', value: x } : { type: 'string', value: String(x) };
    A.write('custom_payload', { channel: 'bmcompanion:ask', data: nbt.protos.big.createPacketBuffer('anonymousNbt', v) }); };
  const last = () => feeds.length && Date.now() - feeds[feeds.length - 1].at < 1500 ? feeds[feeds.length - 1] : null;
  const emma = () => { const f = last(); return f && (f.f || []).find(e => e.key === 'emma'); };
  const eidOf = async sel => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => ((+v) >>> 0).toString(16).padStart(8, '0')).join(''); const u = `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`;
    const e = Object.values(A.ents).find(e => e.objectUUID === u); return e ? e.entityId : null; };

  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok('TestRat is a regular player', /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run('time set 6000'); await run('difficulty normal'); await run('scoreboard players set TestRat bm.pw0 0'); await run('scoreboard players reset TestRat bm.emcd');      // (a fresh start: the wheel empty of her ribbon, her rest over)
  await run('loot replace entity TestRat hotbar.0 loot bm:items/emma_ribbon'); await sleep(400);
  A.slot(0); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(600);
  ok('Emma called with her ribbon (as a player)', await wait(15000, async () => (await cnt(EM)) === 1));
  await sleep(4000); A.slot(8); await sleep(200);

  // ================================================================== HUD
  console.log('---- the crew feed');
  ok('the crew feed arrives (every half second)', await wait(3000, async () => feeds.length >= 3), `${feeds.length} feeds`);
  const e0 = emma();
  const eid = await eidOf(EM);
  ok('...with Emma: name, colour, health, mode and her entity (for the menu\'s live model)', e0 && e0.name && e0.col > 0 && e0.hp > 0 && e0.max >= e0.hp && e0.mode >= 0 && e0.id === eid,
     JSON.stringify(e0) + ` eid ${eid}`);
  ok('...her charge (the wraithfire bar) is in it', e0 && typeof e0.ch === 'number', JSON.stringify(e0));
  ok('...following (▶)', e0 && e0.st === 0, JSON.stringify(e0));

  // ================================================================== HOLD
  console.log('---- hold');
  A.bars.length = 0;
  ask({ op: 'cmd', c: 'hold' }); await sleep(800);
  const post = await pos(EM);
  ok('Hold: "Hold here" on the action bar', A.bars.some(b => /Hold here/.test(b)), A.bars.slice(-2).join(' | '));
  ok('...the feed says ■ (holding)', await wait(2000, async () => (emma() || {}).st === 2), JSON.stringify(emma()));
  await A.walkTo(X + 12.5, Z + 0.5); await sleep(5000);
  ok('...walked 12 blocks off, 5 s: she stays at her post', dist(await pos(EM), post) < 2.5, `${dist(await pos(EM), post).toFixed(1)} from post`);
  A.bars.length = 0;
  ask({ op: 'cmd', c: 'hold' }); await sleep(600);
  ok('Hold again: "Follow me", and she comes', A.bars.some(b => /Follow me/.test(b)) &&
     await wait(10000, async () => dist(await pos(EM), [X + 12.5, 0, Z + 0.5]) < 5), `${dist(await pos(EM), [X + 12.5, 0, Z + 0.5]).toFixed(1)} from you`);

  // ================================================================== ATTACK
  console.log('---- attack');
  await run(`${O}summon minecraft:zombie ${X + 18.5} ${Y + 1} ${Z + 4.5} {Tags:["bm.t433z"],PersistenceRequired:1b,NoAI:1b,Silent:1b,Health:200f,attributes:[{id:"minecraft:max_health",base:200}]}`);
  await sleep(800);
  const zid = await eidOf('@e[tag=bm.t433z,limit=1]');
  A.bars.length = 0;
  ask({ op: 'cmd', c: 'attack', id: -5 }); await sleep(600);
  ok('Attack at nothing: refused ("Look at a mob")', A.bars.some(b => /Look at a mob/.test(b)), A.bars.slice(-1).join(''));
  ask({ op: 'cmd', c: 'attack', id: zid }); await sleep(600);
  ok('Attack at the zombie: "Get Zombie!"', A.bars.some(b => /Get Zombie/.test(b)), A.bars.slice(-1).join('') + ` (zombie id ${zid})`);
  ok('...the order stands in the feed (its seconds) and she\'s on it (⚔, red)', await wait(3000, async () => { const f = last(); const e = emma(); return f && f.foc > 0 && e && e.ord; }), JSON.stringify(last() && { foc: last().foc, e: emma() }));
  ok('...and she hurts it', await wait(12000, async () => { const m = (await run(`${O}data get entity @e[tag=bm.t433z,limit=1] Health`)).match(/([\d.]+)f/); return !m || +m[1] < 200; }));
  await run(`${O}kill @e[tag=bm.t433z]`); await sleep(500);

  // ================================================================== REGROUP
  console.log('---- regroup');
  ask({ op: 'cmd', c: 'hold' }); await sleep(600);
  // (3.2s: 30 blocks from her post, wherever the fight left it - inside the hold's leash, 48; further, she'd come by herself)
  const gp = await pos(EM), GX = Math.floor(gp[0]) - 30, GZ = Math.floor(gp[2]);
  await tp(GX + 0.5, GZ + 0.5, 90); await sleep(1500);
  const far = dist(await pos(EM), [GX + 0.5, 0, GZ + 0.5]);
  A.bars.length = 0;
  ask({ op: 'cmd', c: 'regroup' }); await sleep(600);
  ok('Regroup from 30 blocks off (on hold): she comes back', far > 20 && await wait(4000, async () => dist(await pos(EM), [GX + 0.5, 0, GZ + 0.5]) < 8),
     `was ${far.toFixed(1)}, now ${dist(await pos(EM), [GX + 0.5, 0, GZ + 0.5]).toFixed(1)}`);
  ok('...the hold ended (the feed: following)', await wait(2000, async () => (emma() || {}).st === 0), JSON.stringify(emma()));

  // ================================================================== RALLY
  console.log('---- rally');
  const kcd = async () => +((await run(`scoreboard players get ${EM} bm.kcd1`)).match(/has (-?\d+)/) || [0, NaN])[1];
  await run(`scoreboard players set ${EM} bm.kcd1 900`);
  A.bars.length = 0;
  ask({ op: 'cmd', c: 'special' }); await sleep(600);
  ok('Rally: her signature move\'s cooldown cleared', (await kcd()) <= 0 && A.bars.some(b => /Rally/.test(b)), `kcd1 ${await kcd()}; ${A.bars.slice(-1)}`);
  ok('...the feed shows the rally\'s own cooldown', await wait(2000, async () => (last() || {}).rally > 0), JSON.stringify(last() && last().rally));
  await run(`scoreboard players set ${EM} bm.kcd1 900`);
  A.bars.length = 0;
  ask({ op: 'cmd', c: 'special' }); await sleep(600);
  ok('...a second rally waits ("Rally again in")', (await kcd()) > 0 && A.bars.some(b => /Rally again in/.test(b)), `kcd1 ${await kcd()}; ${A.bars.slice(-1)}`);

  // ================================================================== WHEEL
  console.log('---- the wheel');
  screens.length = 0;
  ask({ op: 'pw_list' }); await sleep(800);
  ok('no wheel carried: the wheel\'s list refused', screens.some(s => s.screen === 'close' && /Partner Wheel/.test(s.why || '')), JSON.stringify(screens).slice(0, 200));
  await run('loot replace entity TestRat hotbar.4 loot bm:items/pwheel'); await sleep(2200);
  ok('...the wheel carried (bm.pwc)', /bm\.pwc/.test(await run('tag TestRat list')));
  // (her ribbon onto the wheel, as a player does it: the ribbon to the off hand (F), the wheel in hand, used)
  A.slot(0); await sleep(250); A.swap(); await sleep(400); A.slot(4); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(1200);
  ok('...her ribbon put on the wheel (from the off hand)', /has 1/.test(await run('scoreboard players get TestRat bm.pw0')), await run('scoreboard players get TestRat bm.pw0'));
  screens.length = 0;
  ask({ op: 'pw_list' }); await sleep(1000);
  const pl = screens.find(s => s.screen === 'partners');
  const acts = pl ? pl.acts || [] : [];
  const txt = a => JSON.stringify(a);
  const row = acts.find(a => /emma_ribbon/.test(txt(a)) && /Call Emma|Send Emma home/.test(txt(a)));
  ok('carrying it: the list - Emma\'s row, the page\'s own button', pl && row, `${acts.length} acts; ${acts.slice(0, 2).map(txt).join(' ').slice(0, 300)}`);
  const cmdOf = a => { const m = String(txt(a)).match(/trigger bm\.act set \d+/); return m ? m[0] : ''; };
  const home = row;
  await run('scoreboard objectives remove t433x');
  ask({ op: 'pw_do', cmd: 'scoreboard objectives add t433x dummy' }); await sleep(600);
  ok('a command that isn\'t one of the page\'s own /triggers: refused, nothing run', /unknown|does not exist|can't find|no objective/i.test(await run('scoreboard players get TestRat t433x')),
     await run('scoreboard players get TestRat t433x'));
  await run('scoreboard objectives remove t433x');
  // (her row pressed from the wheel, both ways: the page's own button, so Call and Send home toggle)
  const out0 = await cnt(EM);
  const dnA = A.dialogN.length;
  if (row) { ask({ op: 'pw_do', cmd: cmdOf(row) }); }
  ok(`her row pressed from the wheel (${out0 ? 'Send home' : 'Call'}): ${out0 ? 'she goes home' : 'she comes'}, as the page does it`,
     row && await wait(15000, async () => (await cnt(EM)) === (out0 ? 0 : 1)), `${cmdOf(row)}; out ${await cnt(EM)}`);
  await sleep(1500);
  ok('...and that\'s all: no menu opens (3.4h: V just calls - the Partners page stays shut)', A.dialogN.length === dnA, `${A.dialogN.length - dnA} dialog(s)`);
  if (row) { ask({ op: 'pw_do', cmd: cmdOf(row) }); }
  ok('...pressed again: the other way', row && await wait(15000, async () => (await cnt(EM)) === out0), `out ${await cnt(EM)}`);
  const dn0 = A.dialogN.length;
  ask({ op: 'pw_open' }); await sleep(1200);
  const dl = A.dialogN[A.dialogN.length - 1];
  ok('the wheel key tapped: the Partners page (its dialog)', A.dialogN.length > dn0 && /Partners/.test(JSON.stringify(dl)), JSON.stringify(dl || '').slice(0, 160));

  // ================================================================== PATHING
  console.log('---- pathing: a door');
  // (a 7x7 room of stone, one oak door; you inside, Emma called outside)
  const RX = X + 30, RZ = Z;
  await run(`${O}fill ${RX - 3} ${Y + 1} ${RZ - 3} ${RX + 3} ${Y + 3} ${RZ + 3} minecraft:stone_bricks hollow`);
  await run(`${O}setblock ${RX - 3} ${Y + 1} ${RZ} minecraft:oak_door[facing=east,half=lower,open=false]`);
  await run(`${O}setblock ${RX - 3} ${Y + 2} ${RZ} minecraft:oak_door[facing=east,half=upper,open=false]`);
  await tp(RX - 7.5, RZ + 0.5, -90); await sleep(400);
  if ((await cnt(EM)) === 0 && home) ask({ op: 'pw_do', cmd: cmdOf(home) });     // (her row again - "Call Emma": the wheel holds her ribbon)
  ok('Emma out, beside you outside the room', await wait(20000, async () => (await cnt(EM)) === 1 && dist(await pos(EM), [RX - 7.5, 0, RZ + 0.5]) < 4),
     `${dist(await pos(EM), [RX - 7.5, 0, RZ + 0.5]).toFixed(1)} from you`);
  await sleep(1500);
  await tp(RX + 1.5, RZ + 0.5, -90);
  let opened = false, through = false; const trace = [];
  // (the door's own block updates, as a client sees it swing - quicker than any poll)
  A.on('block_change', p => { const l = p.location; if (l && l.x === RX - 3 && l.z === RZ && (l.y === Y + 1 || l.y === Y + 2)) opened = true; });
  const inRoom = await wait(7000, async () => { if (/passed/i.test(await run(`${O}execute if block ${RX - 3} ${Y + 1} ${RZ} minecraft:oak_door[open=true]`))) opened = true;
    const p = await pos(EM); if (p) { trace.push(p.map(v => v.toFixed(1)).join(',')); if (p[0] > RX - 4 && p[0] < RX - 1.5 && Math.abs(p[2] - RZ - 0.5) < 1) through = true; } return p && Math.abs(p[0] - RX) < 2.6 && Math.abs(p[2] - RZ) < 2.6; }, 100);
  if (!inRoom) console.log('  (her: ' + await run(`${O}data get entity ${EM} Tags`) + ' / ' + await run(`${O}data get entity ${EM} Sitting`) + ')');
  ok('a closed wooden door between you: she opens it and walks through the doorway (inside in 7 s, no teleport)', opened && through && inRoom, `opened ${opened}, through ${through}, in ${inRoom}; ${trace.filter((t, i) => i % 3 === 0).join(' ')}`);

  await run('gamerule spawn_mobs true');
  // tidy
  await run(`kill ${EM.replace(',limit=1', '')}`); await run('clear TestRat');
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  await sleep(500); process.exit(pass === res.length ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
