// 3.2l: THE CHARACTERS' THEMES, as a regular (non-op) player (phase286) - the story's music in the pack. rcon sets the stage
// (an arena, the Kingdom on a sea floor, a boss's host held still for its theme, the summon cooldowns, Emma's roll forced).
//   THE BOSSES     Democratus's duel plays his own theme (The Fall of the Second Son), KillerWatt's fight his (What's Left
//                  After the Fall) - on the jukebox channel, as every boss theme; an Armada cipher guardian doesn't get the
//                  Overworld's Mothership theme (an Overworld Vorn boss still does)
//   THE NEIGHBOR   called with Emma (each with their own item): nothing yet (not every summon); a jukebox placed by them - he
//                  conducts (his baton), notes spiral up, a record grows over the jukebox and drops - Emma's Theme, at your feet; picked up, it's yours. Then Democratus's and
//                  KillerWatt's, the same way - and with all three, the fourth comes: The Ethereal Gem (the medley), and
//                  "The Whole Story". Emma called back while he's still out, a jukebox: no second moment (he remembers). Both called
//                  afresh with her record on you: the moment plays, "you have it already", nothing drops
//   EMMA AT HOME   in the Underwater Kingdom's dome with your Emma: her theme on the music channel ("Emma hums..."); she goes
//                  home - it stops
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 200) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const use = async (slot) => { A.slot(slot); await sleep(250); A.use(); await sleep(400); A.release(); await sleep(300); };
  const at = async (x, y, z, yaw = 0, pitch = 0) => { await run(`${O}tp TestRat ${x} ${y} ${z} ${yaw} ${pitch}`); await wait(2000, async () => A.pos && Math.abs(A.pos.x - x) < 0.05 && Math.abs(A.pos.z - z) < 0.05); await sleep(300); };
  const has = async (iid) => /passed|count: [1-9]/i.test(await run(`execute if items entity TestRat container.* *[minecraft:custom_data~{bm:"${iid}"}]`));
  const disc = (k, X, Y, Z) => `@e[type=minecraft:item,x=${X},y=${Y},z=${Z},distance=..30,nbt={Item:{components:{"minecraft:custom_data":{bm:"music_disc_${k}"}}}},limit=1]`;
  const P = { neighbor: ['wolf', 'bm.nbpet', 'neighbor_baton', 'bm.nbcd', 'p187/home'], emma: ['cat', 'bm.emmapet', 'emma_ribbon', 'bm.emcd', 'p98/home/emma'],
              demo: ['wolf', 'bm.dmpet', 'demo_seal', 'bm.dmcd', 'p97/send_home'], kw: ['wolf', 'bm.kxpet', 'kw_spark', 'bm.kxcd', 'p98/home/killerwatt'] };
  const sel = k => `@e[type=minecraft:${P[k][0]},tag=${P[k][1]},limit=1]`;
  const home = async (k) => { await run('execute as TestRat run scoreboard players operation #me bm.pid = @s bm.pid'); await run(`execute as TestRat at @s run function bm:${P[k][4]}`);
    await wait(4000, async () => (await cnt(sel(k))) === 0); await run(`${O}kill @e[tag=${P[k][1]}]`); await sleep(500); };
  const call = async (k, slot) => { await run(`scoreboard players set TestRat ${P[k][3]} 0`); await run(`loot replace entity TestRat hotbar.${slot} loot bm:items/${P[k][2]}`); await sleep(300);
    await use(slot); return wait(4000, async () => (await cnt(sel(k))) === 1); };
  const X = 19760, Y = 100, Z = 17400;
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 1200 4 true');
  await run('advancement revoke TestRat only bm:story/medley'); await run('time set 6000');
  for (const k in P) await run(`kill @e[tag=${P[k][1]}]`);
  await run(`${O}forceload add ${X - 32} ${Z - 32} ${X + 32} ${Z + 32}`);
  await run(`${O}fill ${X - 24} ${Y} ${Z - 24} ${X + 24} ${Y} ${Z + 24} minecraft:stone`); await run(`${O}fill ${X - 24} ${Y + 1} ${Z - 24} ${X + 24} ${Y + 12} ${Z + 24} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..40]`);
  await at(X + 0.5, Y + 1, Z + 0.5);

  // ================================================================== the bosses' own themes
  // (Democratus's duel host with no duel on goes at once (p97/duel/orphan) - staged yielded, it stays for the theme)
  for (const [k, ent, tag, snd] of [['Democratus', 'vindicator', 'bm.dmboss","bm.dmyield', 'boss_democratus'], ['KillerWatt', 'husk', 'bm.kxboss', 'boss_killerwatt']]) {
    A.sounds.length = 0;
    await run(`${O}summon minecraft:${ent} ${X + 0.5} ${Y + 1} ${Z + 8.5} {Tags:["${tag}","bm.t424"],NoAI:1b,Silent:1b,Invulnerable:1b,PersistenceRequired:1b}`);
    ok(`${k}'s fight plays his own theme (on the jukebox channel)`, await wait(4000, async () => A.sounds.some(s => s.name === `bm:music.${snd}` && s.cat === 2)),
       A.sounds.filter(s => /music/.test(s.name)).map(s => s.name).join(' '));
    ok(`...not the old Stormborn`, !A.sounds.some(s => s.name === 'bm:music.boss_storm'));
    await run(`${O}kill @e[tag=bm.t424]`); await sleep(1500);
  }

  // (the Armada's cipher guardians are the Vorn bosses renamed: the Overworld's Mothership theme is not theirs - phase244 plays the
  //  Armada's own fight music aboard; an Overworld Vorn boss keeps it)
  for (const [nm, tags, want] of [['an Armada cipher guardian', '"bm.vboss","bm.aguard"', false], ['an Overworld Vorn boss', '"bm.vboss"', true]]) {
    A.sounds.length = 0;
    await run(`${O}summon minecraft:husk ${X + 0.5} ${Y + 1} ${Z + 8.5} {Tags:[${tags},"bm.t424"],NoAI:1b,Silent:1b,Invulnerable:1b,PersistenceRequired:1b}`);
    const heard = await wait(want ? 4000 : 3000, async () => A.sounds.some(s => s.name === 'bm:music.boss_vorn'));
    ok(`${nm}: ${want ? 'the Mothership theme' : 'not the Overworld\'s Mothership theme'}`, heard === want, A.sounds.filter(s => /music/.test(s.name)).map(s => s.name).join(' '));
    await run(`${O}kill @e[tag=bm.t424]`); await sleep(1500);
  }

  // ================================================================== the Neighbor's records
  await call('neighbor', 0); await sleep(2500);
  // (a jukebox placed as a real block - the bot looks at the floor two blocks ahead and uses it; rcon clears it after)
  const JX = X + 0.5, JZ = Z + 2.5;
  const jukebox = async () => { await run(`${O}setblock ${X} ${Y + 1} ${Z + 2} minecraft:air`); await at(X + 0.5, Y + 1, Z + 0.5, 0, 30);
    // (the jukebox in the off hand - no record picked up can land there - and an empty slot in the main hand, so the off hand places it)
    // (a follower standing on the spot blocks the block, as it would a player's: the stage moves them a step aside first)
    await run(`${O}execute as @e[tag=bm.ally,type=!minecraft:item_display,type=!minecraft:block_display,type=!minecraft:text_display,type=!minecraft:interaction,x=${X},y=${Y},z=${Z},distance=..16] run tp @s ${X + 3.5} ${Y + 1} ${Z - 2.5}`);
    await run('item replace entity TestRat weapon.offhand with minecraft:jukebox'); await run('item replace entity TestRat hotbar.8 with minecraft:air');
    A.slot(8); await sleep(300);
    A.write('block_place', { hand: 'off_hand', location: { x: X, y: Y, z: Z + 2 }, direction: 1, cursorX: 0.5, cursorY: 0.5, cursorZ: 0.5, insideBlock: false, worldBorderHit: false, sequence: A.seq++ }); await sleep(600);
    const okp = /passed/.test(await run(`${O}execute if block ${X} ${Y + 1} ${Z + 2} minecraft:jukebox`));
    if (!okp) console.log('   [jukebox] block', await run(`${O}data get block ${X} ${Y + 1} ${Z + 2}`), '| ents', await run(`${O}execute positioned ${X + 0.5} ${Y + 1} ${Z + 2.5} run tag @e[distance=..1.2] list`),
      '| off', await run('data get entity TestRat equipment.offhand'), '| pos', await run('data get entity TestRat Pos'));
    return okp; };
  const moment = async (k, nm, slot) => {
    console.log(`---- the Neighbor and ${nm}`);
    A.titles.length = 0; A.bars.length = 0;
    const came = await call(k, slot);
    await sleep(3500);
    ok(`${nm} called with the Neighbor out: nothing yet - no record every summon`, came && (await cnt('@e[type=minecraft:marker,tag=bm.nrec]')) === 0);
    const placed = await jukebox();
    const on = await wait(3000, async () => (await cnt('@e[type=minecraft:marker,tag=bm.nrec]')) === 1, 100);
    const diag = `placed ${placed} on ${on} neighbors ${await cnt('@e[type=minecraft:wolf,tag=bm.nbpet,x=' + X + ',y=' + Y + ',z=' + Z + ',distance=..14]')} `
      + `nbr ${(await run('tag @e[type=minecraft:wolf,tag=bm.nbpet,limit=1] list'))} | ${A.bars.slice(-2).join(' | ')}`;
    ok(`...a jukebox placed by them: the Neighbor raises his baton to ${nm} - the moment begins, over the jukebox`, placed && on && A.bars.some(t => /raises his baton/.test(t)) &&
       /passed/.test(await run(`${O}execute positioned ${JX} ${Y + 2} ${JZ} if entity @e[type=minecraft:marker,tag=bm.nrec,distance=..0.6]`)), diag);
    ok('...he conducts (his own signature moment)', await wait(1500, async () => (await cnt('@e[type=minecraft:marker,tag=bm.lfa_neighbor,scores={bm.lfm=11}]')) === 1));
    await sleep(1300);
    ok('...a record grows over the jukebox', (await cnt('@e[type=minecraft:item_display,tag=bm.nrdisc]')) === 1);
    return on;
  };
  const pickup = async (k) => {
    const dropped = await wait(4000, async () => (await cnt(disc(k, X, Y, Z))) === 1);
    const pos = (await run(`${O}data get entity ${disc(k, X, Y, Z)} Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]/);
    if (pos) await at(+pos[1], +pos[2], +pos[3]);
    const got = await wait(3000, async () => has(`music_disc_${k}`));
    await sleep(600); await at(X + 0.5, Y + 1, Z + 0.5, 0, 0);
    return dropped && got;
  };
  for (const [k, nm, rec, slot] of [['emma', 'Emma', 'emma', 1], ['demo', 'Democratus', 'democratus', 2], ['kw', 'KillerWatt', 'killerwatt', 3]]) {
    A.chats.length = 0;
    await moment(k, nm, slot);
    ok(`...and drops: ${rec}'s record, picked up from the ground`, await pickup(rec), A.chats.filter(c => /record dropped/.test(c)).join(' '));
    await run(`${O}setblock ${X} ${Y + 1} ${Z + 2} minecraft:air`);
    ok('...its marker and display gone after', await wait(3000, async () => (await cnt('@e[type=minecraft:marker,tag=bm.nrec]')) + (await cnt('@e[type=minecraft:item_display,tag=bm.nrdisc]')) === 0));
    if (k !== 'kw') await home(k);
  }
  ok('all three records: the fourth comes - The Ethereal Gem (the medley)', await wait(3000, async () => has('music_disc_medley')), A.chats.slice(-2).join(' | '));
  ok('..."The Whole Story" earned', /passed|count: 1/i.test(await run('execute if entity @a[name=TestRat,advancements={bm:story/medley=true}]')));
  await home('kw');
  // (he remembers: Emma back while he's still out - a jukebox, and no second moment)
  await call('emma', 1); await sleep(2500); A.bars.length = 0;
  await jukebox();
  ok('Emma called back while the Neighbor is still out, a jukebox placed: no second moment - "he has played for everyone here already"',
     await wait(3000, async () => A.bars.some(t => /played for everyone here already/.test(t))) && (await cnt('@e[type=minecraft:marker,tag=bm.nrec]')) === 0, A.bars.slice(-2).join(' | '));
  await home('emma'); await home('neighbor');
  // (both afresh, her record on you: the moment, "you have it already", nothing drops)
  await call('neighbor', 0); await sleep(2500);
  A.bars.length = 0;
  await moment('emma', 'Emma', 1);
  ok('...her record already on you: "you have it already", and nothing drops', await wait(4000, async () => A.bars.some(t => /have it already/.test(t))) &&
     (await cnt(disc('emma', X, Y, Z))) === 0, A.bars.slice(-2).join(' | '));
  await run(`${O}setblock ${X} ${Y + 1} ${Z + 2} minecraft:air`);
  await home('emma'); await home('neighbor');

  // ================================================================== Emma at home: the Kingdom
  console.log('---- Emma in the Underwater Kingdom');
  const KX = 24000, KY = 31, KZ = 24000;
  const CORE = `@e[type=minecraft:marker,tag=bm.kingdom,x=${KX},y=${KY},z=${KZ},distance=..60,limit=1]`;
  await run(`${O}tp TestRat ${KX + 200} 120 ${KZ}`); await sleep(1500);
  await run(`${O}forceload add ${KX - 48} ${KZ - 48} ${KX + 48} ${KZ + 48}`); await sleep(2500);
  if ((await cnt(CORE)) === 0) {
    await run(`${O}kill @e[type=!minecraft:player,x=${KX},y=${KY},z=${KZ},distance=..90]`);
    for (let z = KZ - 46; z <= KZ + 46; z += 8) {
      await run(`${O}fill ${KX - 46} ${KY - 5} ${z} ${KX + 46} ${KY - 1} ${Math.min(z + 7, KZ + 46)} minecraft:sand`);
      await run(`${O}fill ${KX - 46} ${KY} ${z} ${KX + 46} ${KY + 31} ${Math.min(z + 7, KZ + 46)} minecraft:water`);
    }
    await run(`${O}execute positioned ${KX} ${KY} ${KZ} run function bm:admin/kingdom`); await sleep(4000);
  }
  ok('the Kingdom stands on the sea floor', (await cnt(CORE)) === 1);
  await run('scoreboard players set TestRat bm.emc 0'); await run('scoreboard players set TestRat bm.emt 0'); await run('tag TestRat remove bm.nomus');
  await at(KX + 0.5, KY + 4, KZ - 6.5);                     // (the courtyard, inside the dome)
  await call('emma', 1); await sleep(2000);
  A.sounds.length = 0; A.bars.length = 0;
  await run('scoreboard players set #emforce bm.cfg 1');     // (the stage: her roll comes up)
  ok('inside the dome with your Emma: her theme plays (the music channel) - "Emma hums a tune you know"', await wait(4000, async () =>
     A.sounds.some(s => s.name === 'bm:music.emma_theme' && s.cat === 1)) && A.bars.some(t => /Emma.*hums/.test(t)), JSON.stringify(A.sounds.filter(s => /emma/.test(s.name))) + ' | ' + A.bars.slice(-2).join(' / '));
  await run('scoreboard players set #emforce bm.cfg 0');
  A.stops.length = 0;
  await home('emma');
  ok('...she goes home: it stops', await wait(3000, async () => A.stops.some(st => st.sound === 'bm:music.emma_theme')), JSON.stringify(A.stops.slice(-2)));
  await run('clear TestRat'); await run('time set 6000');
  await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5}`);
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`); process.exit(f ? 1 : 0);
})();
