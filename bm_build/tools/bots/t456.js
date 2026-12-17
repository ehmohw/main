// t456 (3.4m): THE WORLD OUTLIVES THE PACK. The owner: "the vanilla game must continue working if both mod & datapack are
// removed". Two phases on one world; tools/bare_vanilla.sh drives the servers between them:
//   STOCK  (BM_PHASE=stock, a server WITH the datapack): regular players gather the pack's registry-bound goods - a sword with a
//          pack enchantment, a pack music disc, a banner with a pack pattern, a pack painting - and Bender (called with his
//          ball, as a player). rcon sets the stage: a chest and a jukebox holding the same goods, the painting and banner
//          placed, a trial spawner with a pack config. A second player logs off inside the Gutter (a pack dimension).
//   BARE   (BM_PHASE=bare, the same world on bare vanilla: neither datapack nor mod): it loads with no errors; the player in
//          the Gutter comes back to the Overworld (at the Gutter's coordinates - with the Companion, at its spawn: t457); every good is still there, as an item
//          (the pack's parts of it simply gone); the chest, jukebox, painting, banner and spawner are still in place; Bender's
//          host is still a tame wolf of his owner's, and within a minute a visible one (the pack's invisibility is a lease - outlive.py).
const { bot, rcon, sleep } = require('./lib_resp');
const fs = require('fs');
const res = [];
const PHASE = process.env.BM_PHASE || 'stock';
const LOG = process.env.BM_LOG || (process.env.HOME + '/bm_srv/logs/latest.log');
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const O = 'execute in minecraft:overworld run ';
  const X = 27300, Y = 120, Z = 25600;
  const A = 'BareA', B = 'BareB';
  const CH = `${X + 3} ${Y + 1} ${Z}`, JB = `${X + 3} ${Y + 1} ${Z + 2}`, BN = `${X + 3} ${Y + 1} ${Z - 2}`, TS = `${X - 3} ${Y - 2} ${Z + 3}`   /* under the floor, walled in: it never wakes */;
  const PNT = `@e[type=minecraft:painting,x=${X},y=${Y + 2},z=${Z - 4},distance=..2]`;
  const GOODS = ['diamond_sword', 'music_disc_13', 'white_banner', 'painting', 'diamond'];
  const BV = `@e[type=minecraft:wolf,x=${X},y=${Y},z=${Z},distance=..30]`;
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const invis = (txt) => (txt.match(/\{[^{}]*minecraft:invisibility[^{}]*\}/) || [null])[0];   // (the invisibility effect's own compound)
  const has = (txt, ids) => ids.filter(i => new RegExp(`id: "minecraft:${i}"`).test(txt));

  if (PHASE === 'stock') {
    const a = await bot(A); await sleep(1000);
    a.chats.length = 0; a.cmd('gamemode creative'); await sleep(600);
    ok(`${A} is a regular player`, /unknown|incomplete|permission/i.test(a.chats.join(' ')));
    await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
    await run(`${O}fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y} ${Z + 8} minecraft:stone`); await run(`${O}fill ${X - 8} ${Y + 1} ${Z - 8} ${X + 8} ${Y + 5} ${Z + 8} minecraft:air`);
    await run(`${O}fill ${X - 2} ${Y + 1} ${Z - 5} ${X + 2} ${Y + 4} ${Z - 5} minecraft:stone`);
    await run(`${O}tp ${A} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(800); a.stand();
    await run(`gamemode survival ${A}`); await run(`clear ${A}`); await run(`effect give ${A} minecraft:resistance 900 4 true`); await run('time set 6000');
    // the goods (rcon hands them over: the stage)
    const sword = 'minecraft:diamond_sword[minecraft:enchantments={"bm:vampiric":2,"minecraft:sharpness":3}]';
    const disc = 'minecraft:music_disc_13[minecraft:jukebox_playable="bm:omega"]';
    const banner = 'minecraft:white_banner[minecraft:banner_patterns=[{pattern:"bm:rat_crest",color:"red"},{pattern:"minecraft:border",color:"black"}]]';
    const paint = 'minecraft:painting[minecraft:painting/variant="bm:rat_chef"]';
    for (const g of [sword, disc, banner, paint, 'minecraft:diamond 5']) ok(`given ${g.split('[')[0]}`, !/error|unknown|invalid|expected/i.test(await run(`give ${A} ${g}`)));
    await run(`${O}setblock ${CH} minecraft:chest`);
    for (const [i, g] of [sword, disc, banner, paint, 'minecraft:diamond 5'].entries()) await run(`${O}item replace block ${CH} container.${i} with ${g}`);
    await run(`${O}setblock ${JB} minecraft:jukebox`); await run(`${O}item replace block ${JB} container.0 with ${disc}`);
    await run(`${O}setblock ${BN} minecraft:white_banner[rotation=4]{patterns:[{pattern:"bm:rat_crest",color:"red"}]}`);
    await run(`${O}fill ${X - 4} ${Y - 3} ${Z + 2} ${X - 2} ${Y - 1} ${Z + 4} minecraft:stone`);
    await run(`${O}setblock ${TS} minecraft:trial_spawner{normal_config:"bm:brood/spiders",ominous_config:"bm:brood/spiders_ominous"}`);
    ok('the painting hung (a pack variant)', !/error|unable|invalid/i.test(await run(`${O}summon minecraft:painting ${X} ${Y + 2} ${Z - 4} {facing:0,variant:"bm:rat_chef"}`)) && (await cnt(PNT)) === 1);
    ok('the chest holds 5 goods', has(await run(`${O}data get block ${CH} Items`), GOODS).length === 5);
    ok('the jukebox holds the pack disc', /bm:omega/.test(await run(`${O}data get block ${JB}`)));
    // Bender, called as a player
    await run('kill @e[tag=bm.bvpet]'); await run(`scoreboard players set ${A} bm.bvcd 0`); await run(`loot replace entity ${A} hotbar.8 loot bm:items/bv_ball`); await sleep(300);
    a.slot(8); await sleep(250); a.use(); await sleep(300); a.release();
    ok('Bender called with his ball', await wait(5000, async () => (await cnt(`${BV.slice(0, -1)},tag=bm.bvpet]`)) === 1));
    await sleep(3000);
    // B logs off in the Gutter
    const b = await bot(B); await sleep(1000);
    await run(`execute in bm:gutter run tp ${B} -248.5 64 -244.5 180 0`); await sleep(2500);   // the den's door (the pack sends strays at odd spots back out)
    ok(`${B} is in the Gutter`, /bm:gutter/.test(await run(`data get entity ${B} Dimension`)));
    b.end(); await sleep(1500);
    // the server stops with BareA still online and Bender out (an owner removing the pack between sessions): no tick runs
    // after the kick, so Bender is saved out in the world, as he stands
    const bvN = `${BV.slice(0, -1)},tag=bm.bvpet]`;
    const inv0 = await run(`${O}data get entity ${bvN.slice(0, -1)},limit=1] active_effects`);
    const iv = invis(inv0);
    ok("Bender's invisibility is the pack's lease (amplifier 7, a minute at most), not for ever", iv && /amplifier: 7b/.test(iv) && !/duration: -1\b/.test(iv), iv || inv0.slice(0, 200));
    ok('at the stop: the painting hangs, Bender is out', (await cnt(PNT)) === 1 && (await cnt(bvN)) === 1, `painting ${await cnt(PNT)}, Bender ${await cnt(bvN)}`);
    await run('save-all flush'); await sleep(1500);
    console.log(`${res.filter(Boolean).length}/${res.length} passed`);
    await run('stop').catch(() => {}); await sleep(3000);
    process.exit(res.every(Boolean) ? 0 : 1);
  } else {
    const log = fs.readFileSync(LOG, 'utf8');
    const bad = log.split('\n').filter(l => /\/(ERROR|FATAL)\]|Exception|Tried to load invalid|Couldn't (load|parse)/.test(l) && !/minecraftservices|authlib|UnknownHostException|discovery/.test(l)
      && !/Unknown structure start: bm:/.test(l));      // (3.4n: a chunk holding a pack structure's start - vanilla drops the start, keeps the blocks)
    ok('BARE: no pack loaded (bare vanilla)', !/bm:/.test(await run('datapack list enabled')) && /Missing data pack/.test(log), (await run('datapack list enabled')).slice(0, 120));
    ok('BARE: the world loaded with no errors', bad.length === 0, bad.slice(0, 4).join(' | ').slice(0, 400));
    await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`); await sleep(1500);
    const a = await bot(A); await sleep(1500);
    const inv = await run(`data get entity ${A} Inventory`);
    ok(`BARE: ${A} still holds all 5 goods`, has(inv, GOODS).length === 5, 'has ' + has(inv, GOODS).join(','));
    ok('...the sword keeps its vanilla enchantment', /minecraft:sharpness/.test(inv));
    const b = await bot(B); await sleep(2500);
    const dim = await run(`data get entity ${B} Dimension`), bp = await run(`data get entity ${B} Pos`), hp = await run(`data get entity ${B} Health`);
    ok(`BARE: ${B}, logged off in the Gutter, is back in the Overworld (vanilla's own way: the same spot - with the Companion they're kept safe at its spawn, t457)`, /minecraft:overworld/.test(dim), dim + ' ' + bp);
    ok('BARE: the chest still holds all 5 goods', has(await run(`${O}data get block ${CH} Items`), GOODS).length === 5, (await run(`${O}data get block ${CH} Items`)).slice(0, 300));
    ok('BARE: the jukebox still holds its disc', /music_disc_13/.test(await run(`${O}data get block ${JB}`)), (await run(`${O}data get block ${JB}`)).slice(0, 200));
    ok('BARE: the painting still hangs', (await cnt(PNT)) === 1, (await run(`${O}execute as ${PNT} run data get entity @s variant`)));
    ok('BARE: the banner still stands', /white_banner/.test(await run(`${O}execute if block ${BN} minecraft:white_banner`)) || /passed/i.test(await run(`${O}execute if block ${BN} minecraft:white_banner`)));
    ok('BARE: the trial spawner still stands', /passed/i.test(await run(`${O}execute if block ${TS} minecraft:trial_spawner`)));
    const own = await run(`${O}data get entity ${BV.slice(0, -1)},limit=1] Owner`);
    ok("BARE: Bender's host is still a wolf of his owner's", (await cnt(BV)) >= 1 && /\[I;/.test(own), own);
    // nothing renews the lease now: within a minute Bender's host shows as the plain wolf it is
    const W = `${BV.slice(0, -1)},limit=1]`;
    const invB = invis(await run(`${O}data get entity ${W} active_effects`));
    ok("BARE: Bender's host is invisible only for a while (the lease, not for ever)", invB && !/duration: -1\b/.test(invB), invB);
    const shown = await wait(65000, async () => !/minecraft:invisibility/.test(await run(`${O}data get entity ${W} active_effects`)), 1000);
    ok('...and within a minute it shows: a plain wolf', shown, (await run(`${O}data get entity ${W} active_effects`)).slice(0, 200));
    b.end(); a.end(); await sleep(800);
  }
  await run(`${O}forceload remove ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`);
  R.end();
  console.log(`${res.filter(Boolean).length}/${res.length} passed`); process.exit(res.every(Boolean) ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
