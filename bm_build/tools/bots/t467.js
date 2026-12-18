// t467 (3.4q): THE CHAMPION'S REGALIA, ORPHANED HOSTS AND THE GOLDEN DOLLS' GIFTS, kept by the Companion (modregalia.py /
// body/Regalia, modorph.py / body/Orphans, moddolls.py / body/Dolls) - as a regular (non-op) player. Ashur called with his cinder,
// Emma's golden doll set down with sneak + use (items used as items); rcon only sets the stage (a floor, Ashur made a Champion, the
// owner's regalia choice, his head part taken, the player moved, the A/B switches) and reads tags, scores and effects:
//   regalia   Ashur a Champion: his medal, robe and crown put on, and the same pieces kept (not remade) second after second;
//             his aura tag (bm.chau) on
//   choice    you turn his medal off (bm.nomd_ashur): his medal goes, the robe stays
//   retire    no longer a Champion: every piece gone, his aura tag off
//   orphan    while his model's with him his bm.orph stays 0; his rig on hold (as in a faint) and his head part made a
//             stranger's (another id): within a few seconds the bare host is gone
//   doll      Emma's golden doll set down beside you: you're given its Regeneration; 40 blocks off, nothing; back: again
// On the modded server each runs twice: the Companion's (#regalia / #orphans / #dolls bm.mod 1) and, with #noregalia / #noorphans /
// #nodolls 1, the pack's. On the plain server, once - the pack's.
const { bot, rcon, sleep, homeAll, cdObjectives } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const O = 'execute in minecraft:overworld run ';
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const X = 26000, Y = 120, Z = 25600;
  const A = await bot('TestRat'); await sleep(2500); A.stand();
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  const MODDED = /has 1\b/.test(await run('scoreboard players get #present bm.mod'));
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 56} ${Z + 16}`);
  await run(`${O}fill ${X - 12} ${Y - 1} ${Z - 12} ${X + 52} ${Y - 1} ${Z + 12} minecraft:stone`);
  await run(`${O}fill ${X - 12} ${Y} ${Z - 12} ${X + 52} ${Y + 5} ${Z + 12} minecraft:air`);
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance infinite 4 true');
  await run('tag TestRat remove bm.nomd_ashur'); await run('tag TestRat remove bm.norg_ashur'); await run('tag TestRat remove bm.noau_ashur');
  const pid = (await run('scoreboard players get TestRat bm.pid')).match(/has (-?\d+)/)?.[1];
  const ASHUR = `@e[type=minecraft:wolf,tag=bm.aspet,scores={bm.pid=${pid}},limit=1]`;
  const PIECE = q => `@e[type=minecraft:item_display,tag=bm.chp_ashur,tag=bm.chq_${q},scores={bm.pid=${pid}}]`;
  const cnt = async sel => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const sc = async (who, o) => +((await run(`${O}execute as ${who} run scoreboard players get @s ${o}`)).match(/has (-?\d+)/) || [0, 0])[1];
  const tagged = async (sel, t) => /passed/i.test(await run(`${O}execute if entity ${sel.replace(/\]$/, `,tag=${t}]`)}`));
  const uuid = async sel => (await run(`${O}data get entity ${sel.replace(/\]$/, ',limit=1]')} UUID`)).replace(/^.*?:/, '');
  const regen = async () => /passed/i.test(await run('execute if entity @a[name=TestRat,nbt={active_effects:[{id:"minecraft:regeneration"}]}]'));
  const home = async () => { await run(`${O}tp TestRat ${X + 0.5} ${Y} ${Z + 0.5} 0 0`); await sleep(800); A.stand(); };
  const call = async () => {
    await homeAll(run); for (const o of cdObjectives()) await run(`scoreboard players set TestRat ${o} 0`);
    await home(); await run('clear TestRat');
    await run('loot replace entity TestRat hotbar.0 loot bm:items/ashur_cinder'); await sleep(400);
    A.slot(0); await sleep(250); A.use(); await sleep(300); A.release();
    return wait(8000, async () => (await cnt(ASHUR)) === 1);
  };

  const modes = MODDED ? [['the Companion\'s', 0], ['the pack\'s (#noregalia, #noorphans, #nodolls)', 1]] : [['the pack\'s (no Companion)', 0]];
  for (const [who, off] of modes) {
    if (MODDED) for (const s of ['#noregalia', '#noorphans', '#nodolls']) await run(`scoreboard players set ${s} bm.mod ${off}`);
    await sleep(300);
    const fl = [];
    for (const s of ['#regalia', '#orphans', '#dolls']) fl.push((await run(`scoreboard players get ${s} bm.mod`)).match(/has (-?\d+)/)?.[1] || 'unset');
    console.log(`---- ${who}: #regalia #orphans #dolls ${fl.join(' ')}`);
    if (MODDED) ok(`${who}: #regalia, #orphans and #dolls bm.mod are ${off ? 0 : 1}`, fl.every(f => f === String(off ? 0 : 1)), fl.join(' '));
    ok(`${who}: Ashur called with his cinder`, await call(), `ashur ${await cnt(ASHUR)}`);
    // regalia
    await run(`${O}tag ${ASHUR} add bm.champ`);
    ok(`${who}: Ashur a Champion - his medal, robe and crown put on`,
       await wait(5000, async () => (await cnt(PIECE('medal'))) === 1 && (await cnt(PIECE('body'))) === 1 && (await cnt(PIECE('head'))) === 1),
       `medal ${await cnt(PIECE('medal'))} body ${await cnt(PIECE('body'))} head ${await cnt(PIECE('head'))}`);
    const u0 = await uuid(PIECE('medal')); await sleep(4500); const u1 = await uuid(PIECE('medal'));
    ok(`${who}: ...and the same pieces kept second after second (not remade)`, u0 && u0 === u1 && (await cnt(PIECE('body'))) === 1, `${u0} / ${u1}`);
    ok(`${who}: ...his aura tag on`, await tagged(ASHUR, 'bm.chau'));
    // choice
    await run('tag TestRat add bm.nomd_ashur');
    ok(`${who}: you turn his medal off - it goes, his robe stays`,
       await wait(4000, async () => (await cnt(PIECE('medal'))) === 0) && (await cnt(PIECE('body'))) === 1, `medal ${await cnt(PIECE('medal'))} body ${await cnt(PIECE('body'))}`);
    await run('tag TestRat remove bm.nomd_ashur');
    // retire
    await run(`${O}tag ${ASHUR} remove bm.champ`);
    ok(`${who}: no longer a Champion - every piece gone, his aura tag off`,
       await wait(4000, async () => (await cnt(`@e[type=minecraft:item_display,tag=bm.chp_ashur,scores={bm.pid=${pid}}]`)) === 0 && !(await tagged(ASHUR, 'bm.chau'))),
       `pieces ${await cnt(`@e[type=minecraft:item_display,tag=bm.chp_ashur,scores={bm.pid=${pid}}]`)}`);
    // orphan
    await sleep(2000);
    ok(`${who}: his model with him - his bm.orph stays 0`, (await sc(ASHUR, 'bm.orph')) === 0, `orph ${await sc(ASHUR, 'bm.orph')}`);
    // (his rig on hold, as in a faint (bm.lfh: it doesn't rebuild), and his head part given a stranger's id)
    await run(`${O}tag ${ASHUR} add bm.lfh`);
    await run(`${O}scoreboard players set @e[type=minecraft:item_display,tag=bm.asp_head,scores={bm.pid=${pid}}] bm.pid -467`);
    for (let i = 0; i < 4 && process.env.DBG; i++) { await sleep(1000); console.log('   DBG', await sc(ASHUR, 'bm.orph'), await cnt(`@e[type=minecraft:item_display,tag=bm.asp_head,scores={bm.pid=${pid}}]`), await cnt(`@e[type=minecraft:item_display,tag=bm.asp_head,scores={bm.pid=-467}]`), await cnt('@e[type=minecraft:item_display,tag=bm.asp_head]')); }
    ok(`${who}: his model no longer his - within a few seconds the bare host is gone`, await wait(7000, async () => (await cnt(ASHUR)) === 0), `ashur ${await cnt(ASHUR)}`);
    await run(`${O}kill @e[type=minecraft:item_display,scores={bm.pid=-467}]`);
    // doll
    await home(); await run('clear TestRat'); await run('effect clear TestRat minecraft:regeneration');
    await run(`${O}kill @e[type=minecraft:marker,tag=bm.gd0m,x=${X},y=${Y},z=${Z},distance=..10]`);
    await run('loot replace entity TestRat hotbar.1 loot bm:items/gdoll_emma'); A.slot(1); await sleep(400);
    await run(`${O}tp TestRat ${X + 0.5} ${Y} ${Z - 1.5} 0 50`); await sleep(800);
    A.input({ shift: true }); await sleep(300); A.use(); await sleep(400); A.release(); await sleep(300); A.input({}); await sleep(800);
    const MK = `@e[type=minecraft:marker,tag=bm.gd0m,x=${X},y=${Y},z=${Z},distance=..6]`;
    ok(`${who}: Emma's golden doll set down (sneak + use)`, (await cnt(MK)) === 1, `markers ${await cnt(MK)}`);
    ok(`${who}: ...beside it you're given its Regeneration`, await wait(3500, regen));
    await run(`${O}tp TestRat ${X + 40.5} ${Y} ${Z + 0.5}`); await run('effect clear TestRat minecraft:regeneration'); await sleep(3500);
    ok(`${who}: ...40 blocks off, nothing`, !(await regen()));
    await run(`${O}tp TestRat ${X + 2.5} ${Y} ${Z + 0.5}`);
    ok(`${who}: ...back beside it: again`, await wait(3500, regen));
    await run(`${O}kill @e[type=minecraft:item_display,x=${X},y=${Y},z=${Z},distance=..6,nbt={item:{components:{"minecraft:item_model":"bm:gdoll_emma"}}}]`);
    await run(`${O}kill @e[type=minecraft:interaction,x=${X},y=${Y},z=${Z},distance=..6]`); await run(`${O}kill ${MK}`);
  }
  if (MODDED) for (const s of ['#noregalia', '#noorphans', '#nodolls']) await run(`scoreboard players set ${s} bm.mod 0`);
  await run(`${O}kill @e[type=minecraft:item_display,scores={bm.pid=-467}]`);
  await homeAll(run); await run('clear TestRat'); await run('effect clear TestRat');
  console.log(`${res.filter(x => x).length}/${res.length} passed`);
  A.end(); R.end(); process.exit(0);
})().catch(e => { console.error(e); process.exit(1); });
