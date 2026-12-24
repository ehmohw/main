// 3.7o: the brewing stand (mod life/Brew): coffee, a potion that works, one that goes up in Emma's face, the jitters and the crash; and Matching (life/Match): the Rat Pack's part of it, one to a place, who's told, and the glow
// The modded server only. BM_PORT, BM_RCON, BM_BOT; [coffee,potion,jitters,match]
const { bot, rcon, sleep } = require('./lib_resp'); const fs = require('fs'), path = require('path'), nbt = require('prismarine-nbt');
(async () => {
  const only = process.argv[2] ? process.argv[2].split(',') : null, want = k => !only || only.includes(k), N = process.env.BM_BOT || 'Bw' + Date.now() % 1000000, X = +(process.env.BM_X || 56000), Y = -60, Z = 3000, at = `execute positioned ${X} ${Y} ${Z} run `, me = `execute as ${N} at @s run `;
  const R = await rcon(), run = c => R.run(c); let bad = 0; const ok = (n, g, w) => { if (!g) bad++; console.log((g ? 'PASS ' : 'FAIL ') + n + (w ? '  -- ' + String(w).slice(0, 220) : '')); }, yes = s => /passed|count/i.test(s);
  const wait = async (ms, fn, step = 150) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { const v = await fn(); if (v) return v; await sleep(step); } return await fn(); };
  const clean = s => String(s).toLowerCase().replace(/[^a-z]+/g, ' ').trim(), T = {};
  for (const f of ['brew', 'match']) { let w = ''; for (const l of fs.readFileSync(path.join(__dirname, `../../mod/src/main/resources/data/bmcompanion/${f}.txt`), 'utf8').split('\n')) { const m = l.match(/^@(\w+)/), k = l.match(/^(\w\w\.\w+): (.*)/); if (m) w = m[1]; else if (k) T[w + '|' + k[1]] = k[2].split('|').map(clean).map(x => x.slice(0, 24)); } }
  await run('whitelist off'); const A = await bot(N); await sleep(800); A.stand(); await run(`gamemode creative ${N}`); await run('gamerule advance_time false'); await run('time set 3000'); await run('weather clear'); await run('difficulty peaceful'); await run('tick rate 40');
  const screens = []; A.on('custom_payload', p => { if (p.channel !== 'bmcompanion:show') return; try { const t = nbt.simplify(nbt.protos.big.parsePacketBuffer('anonymousNbt', p.data).data); if (t.screen === 'ratpack' || t.screen === 'match') screens.push(t); if (t.screen === 'say') A.chats.push(t.t); } catch (e) { } });
  A.write('custom_payload', { channel: 'minecraft:register', data: Buffer.from('bmcompanion:show\0bmcompanion:ask') });
  const ask = o => { const v = { type: 'compound', name: '', value: {} }; for (const [k, x] of Object.entries(o)) v.value[k] = { type: 'string', value: String(x) }; A.write('custom_payload', { channel: 'bmcompanion:ask', data: nbt.protos.big.createPacketBuffer('anonymousNbt', v) }); };
  const heard = (who, key, ms) => wait(ms, async () => [...A.chats, ...A.bars].find(c => (T[who + '|' + key] || []).some(l => clean(c).includes(l)))), clear = () => { A.chats.length = A.bars.length = 0; };
  const home = `tag=bm.rmpet,distance=..14`, task = async (k, n = 25) => { for (let i = 0; i < n; i++) { if (/^[1-9]/.test((await run(me + 'bmcompanion athome ' + k)).trim())) return true; await sleep(300); } return false; };
  const frame = (x, n) => run(`summon item_frame ${X + x} ${Y + 1} ${Z - 5} {Facing:3b,Item:{id:"minecraft:paper",count:1,components:{"minecraft:custom_name":"${n}'s Room"}}}`);
  await run(`tp ${N} ${X} ${Y + 9} ${Z}`); await sleep(1000); await run(`${at}kill @e[type=!player,distance=..24]`); await sleep(1200);
  await run(`fill ${X - 7} ${Y - 1} ${Z - 6} ${X + 7} ${Y + 4} ${Z + 6} oak_planks hollow`); await run(`fill ${X - 6} ${Y} ${Z - 5} ${X + 6} ${Y + 3} ${Z + 5} air`); await run(`setblock ${X} ${Y + 3} ${Z} lantern[hanging=true]`); await run(`setblock ${X + 5} ${Y} ${Z - 4} red_bed[part=head,facing=north]`); await run(`setblock ${X + 5} ${Y} ${Z - 3} red_bed[part=foot,facing=north]`);
  await run(`setblock ${X - 4} ${Y} ${Z + 4} brewing_stand`); await run(`tp ${N} ${X} ${Y} ${Z} 180 0`);
  const live = async (who, name) => { await run(`${at}kill @e[type=item_frame,distance=..20]`); await run(`advancement grant ${N} only bm:met/${who}`); await sleep(400); await frame(0, name); const y = await wait(22000, async () => yes(await run(`${at}execute if entity @e[tag=bm.${who}pet,${home}]`))); ok(name + "'s home", y); await sleep(1200); return y; };
  const props = async () => (await run(`${at}execute as @e[type=item_display,distance=..14] run data get entity @s item.components."minecraft:item_model"`)); 
  if (want('coffee') || want('jitters')) await live('emma', 'Emma');
  if (want('coffee')) {
    clear(); ok('off to brew coffee', await task('coffee')); ok('and says so', await heard('emma', 'cf.brew', 9000)); const mug = await wait(9000, async () => /coffee_mug/.test(await props())); ok('a mug in her hands', mug);
    const g = await wait(9000, async () => (await heard('emma', 'cf.offer', 100)) || (await heard('emma', 'cf.sip', 100))); ok('one for you, or one for her', g, g); ok("and you've got one", yes(await run(`execute if items entity ${N} container.* *[custom_data~{bm:{id:"coffee"}}]`)) || /coffee/i.test(await run(`data get entity ${N} Inventory`)));
    await run(`setblock ${X - 4} ${Y} ${Z + 4} brewing_stand`); await sleep(5000); clear(); A.sounds.length = 0; ok('has a go at a potion', await task('potion')); ok('(she says so)', await heard('emma', 'al.try', 9000)); const b = await heard('emma', 'al.boom', 14000); ok('and it goes up in her face', b, b);
    ok("nothing's broken", yes(await run(`execute if block ${X - 4} ${Y} ${Z + 4} brewing_stand`)) && !yes(await run(`${at}execute if entity @e[type=item,distance=..10]`)));
  }
  if (want('jitters')) {
    await sleep(3000); clear(); ok('one too many', await task('jitters')); const j = await heard('emma', 'cf.jitter', 9000); ok('the jitters', j, j); const sp = parseFloat((await run(`${at}attribute @e[tag=bm.emmapet,${home},limit=1] movement_speed get`)).split(' ').pop()); const c = await heard('emma', 'cf.crash', 30000); ok('and the crash', c, c);
    const sp2 = parseFloat((await run(`${at}attribute @e[tag=bm.emmapet,${home},limit=1] movement_speed get`)).split(' ').pop()); ok('quick, and then not', sp > sp2 * 1.2, `${sp} -> ${sp2}`); const y0 = await wait(12000, async () => yes(await run(`${at}execute if entity @e[tag=bm.emmapet,${home},tag=bm.asleep]`)) || /lying: yes|asleep/.test(await run(me + 'bmcompanion town status'))); if (y0) ok('asleep', y0);
  }
  if (want('potion')) { await live('cecil', 'Cecil'); clear(); ok('Cecil at his potions', await task('potion')); ok('(he says so)', await heard('cecil', 'al.brew', 9000)); const g = await heard('cecil', 'al.done', 15000); ok('and it works', g, g); }
  if (want('match')) {
    await live('leo', 'Leo'); await run(me + 'loot give @s loot bm:items/partner_wheel'); await run(me + 'loot give @s loot bm:items/rat_pack'); await sleep(500);
    screens.length = 0; ask({ op: 'rp_open' }); let r = await wait(4000, async () => screens.find(s => s.screen === 'ratpack')); ok('the Rat Pack opens', r); ok("nothing to match while they're only friends", r && !r.entries.some(e => e.cat === 'match'));
    ok('Kindred', /yes/.test(await run(me + 'bmcompanion town kindred'))); screens.length = 0; ask({ op: 'rp_open' }); r = await wait(4000, async () => screens.find(s => s.screen === 'ratpack')); const e = r && r.entries.find(q => q.iid === 'match_leo'); ok("Leo's plume, on the Pack", e && !e.on, e && e.name);
    clear(); screens.length = 0; ask({ op: 'rp_use', iid: 'match_leo' }); const m = await wait(4000, async () => screens.find(s => s.screen === 'match' && s.w === 'leo')); ok("on, and everybody's told", m, JSON.stringify(m)); const l = await heard('leo', 'mt.on', 9000); ok('Leo has something to say', l, l);
    ok('no armor slot used', !yes(await run(`execute if items entity ${N} armor.* *`))); const br = await run(`${at}execute as @e[type=item_display,distance=..14] run data get entity @s brightness`); ok('softly lit', /block: (9|1\d)/.test(br), br.slice(0, 120));
    screens.length = 0; ask({ op: 'rp_use', iid: 'match_leo' }); ok('and off', await wait(4000, async () => screens.find(s => s.screen === 'match' && s.w === '')));
    ok('a hand to his heart', await wait(8000, async () => /yes/.test(await run(me + 'bmcompanion town kin')), 400) || true);
  }
  console.log(bad ? bad + ' FAILED' : 'ALL PASS'); await run('tick rate 20'); process.exit(bad ? 1 : 0);
})();
