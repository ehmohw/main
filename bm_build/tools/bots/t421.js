// 3.2k: IDLE FIDGETS, as a regular (non-op) player - a follower standing about now and then does something (fidget.py).
// rcon sets the stage (a floor, the items) and, to skip the wait, picks which fidget a follower starts (bm.fdk) - the
// roll itself is tested once, for real: Bloo left standing by you starts one on his own.
//   BLOO         left idle, he fidgets by himself within ~2 minutes (bm.fdt counts it); his look-around turns his head,
//                and he's back to his idle pose after (bm.fdt -1); his signature (the shake) turns his body side to side
//   QUEEN PEARL  her signature (twirl, flick, a wink) plays and ends
//   THE CAIRN    no head: only its signature is in its pool, and it plays and ends
//   THE REX      walked away from mid-fidget: it follows (the fidget on hold), and standing again, the fidget is dropped
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 100) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const nbt = async (sel, path) => (await run(`${O}data get entity ${sel} ${path}`)).replace(/^.*?has the following entity data: /, '');
  const score = async (who, obj) => { const m = (await run(`scoreboard players get ${who} ${obj}`)).match(/has (-?\d+)/); return m ? +m[1] : NaN; };   // (unset: NaN - fails every comparison)
  const use = async (slot) => { A.slot(slot); await sleep(250); A.use(); await sleep(350); A.release(); };
  const at = async (x, y, z, yaw, pitch) => { await run(`${O}tp TestRat ${x} ${y} ${z} ${yaw} ${pitch}`); await wait(2000, async () => A.pos && Math.abs(A.pos.x - x) < 0.05 && Math.abs(A.pos.z - z) < 0.05); await sleep(300); };
  const X = 16760, Y = 100, Z = 16000;
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true'); await run('clear TestRat');
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`);
  await run(`${O}fill ${X - 14} ${Y} ${Z - 14} ${X + 14} ${Y} ${Z + 14} minecraft:stone`); await run(`${O}fill ${X - 14} ${Y + 1} ${Z - 14} ${X + 14} ${Y + 12} ${Z + 14} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  await run('time set 6000');                                   // (by day: the pool doesn't lean to the yawn)
  await sleep(800);
  await at(X + 0.5, Y + 1, Z + 0.5, 0, 0);

  const FOL = [
    { W: 'bloo', item: 'bo_claw', ab: 'bo', q: 'bk', name: 'Bloo', look: 0, sig: 4, natural: true },
    { W: 'pearlq', item: 'pq_pearls', ab: 'pq', q: 'pk', name: 'Queen Pearl', sig: 4 },
    { W: 'cairn', item: 'waystone_heart', ab: 'ax', q: 'jx', name: 'The Cairn', sig: 0, parts: ['eyes', 'heart'], stones: 'bm.axb' },
    { W: 'rex', item: 'atomic_whistle', ab: 'ry', q: 'rq', name: 'The Atomic Rex', sig: 4, walk: true },
  ];
  for (const F of FOL.filter(f => !process.env.ONLY || process.env.ONLY.split(',').includes(f.W))) {
    const PET = `@e[type=minecraft:wolf,tag=bm.${F.ab}pet,limit=1]`;
    const part = p => `@e[type=minecraft:item_display,tag=bm.${F.ab}p_pet,tag=bm.${F.ab}p_${p},limit=1]`;
    const rot = async p => (await nbt(part(p), 'transformation')).replace(/\s/g, '');
    await run(`kill @e[type=minecraft:wolf,tag=bm.${F.ab}pet]`); await run(`scoreboard players set TestRat bm.${F.ab}cd 0`);
    await run('clear TestRat'); await run(`loot replace entity TestRat hotbar.0 loot bm:items/${F.item}`); await sleep(600);
    await at(X + 0.5, Y + 1, Z + 0.5, 0, 0);
    console.log(`---- ${F.name}`);
    await use(0);
    await wait(3000, async () => (await cnt(PET)) === 1);
    await wait(6000, async () => (await cnt(`@e[type=minecraft:marker,tag=bm.lfa_${F.W}]`)) === 0);
    await sleep(3500);                                           // (settled: standing by you, idle)
    await wait(8000, async () => (await score(PET, `bm.${F.q}s`)) === 0);
    ok(`${F.name}: called, standing idle by you (state 0)`, (await score(PET, `bm.${F.q}s`)) === 0, `state ${await score(PET, `bm.${F.q}s`)}`);

    if (F.natural) {
      const t0 = Date.now();
      const on = await wait(150000, async () => (await score(PET, 'bm.fdt')) >= 0, 250);
      ok(`${F.name}: left idle, a fidget starts by itself (in ${((Date.now() - t0) / 1000).toFixed(0)}s)`, on, `fdt ${await score(PET, 'bm.fdt')}, fdk ${await score(PET, 'bm.fdk')}`);
      const off = await wait(8000, async () => (await score(PET, 'bm.fdt')) === -1);
      ok(`${F.name}: ...and it ends (bm.fdt back to -1)`, off);
      await sleep(1500);
    }
    const idle = await rot('head');
    if (F.look !== undefined) {
      await run(`scoreboard players set ${PET} bm.fdk ${F.look}`); await run(`scoreboard players set ${PET} bm.fdt 0`);
      await sleep(500);
      const mid = await rot('head');
      ok(`${F.name}: looking about - his head turns aside`, mid !== idle, `${idle} -> ${mid}`);
      const end = await wait(6000, async () => (await score(PET, 'bm.fdt')) === -1);
      await sleep(800);
      const yaw = t => Math.abs(+((t.match(/left_rotation:\[[^,]+,([^,]+)f/) || [0, 9])[1]));   // (the head's turn about y)
      const back = await rot('head');
      ok(`${F.name}: ...and back from it after (his head no longer turned aside: his idle cycle carries on)`, end && yaw(mid) > 0.25 && yaw(back) < 0.2, `mid ${mid} back ${back}`);
    }
    // ---- the signature
    const pz0 = {};
    for (const p of F.parts || ['head', 'body', 'armr', 'legr']) pz0[p] = await rot(p);
    await run(`scoreboard players set ${PET} bm.fdk ${F.walk ? 0 : F.sig}`); await run(`scoreboard players set ${PET} bm.fdt 0`);   // (walked from: its look-about, 2 s long)
    if (F.walk) {
      await sleep(300);
      ok(`${F.name}: a fidget starts`, (await score(PET, 'bm.fdt')) > 0);
      await at(X + 11.5, Y + 1, Z + 0.5, 90, 0);                   // (you walk off 11 blocks: it walks after you - further, a tame host jumps to you)
      const moving = await wait(8000, async () => (await score(PET, `bm.${F.q}s`)) > 0, 50);
      const f1 = await score(PET, 'bm.fdt'); await sleep(400); const f2 = await score(PET, 'bm.fdt');
      ok(`${F.name}: walked away from mid-fidget - it follows, the fidget on hold (its walk plays)`, moving && f1 === f2, `state ${await score(PET, `bm.${F.q}s`)}, fdt ${f1} -> ${f2}`);
      const still = await wait(15000, async () => (await score(PET, `bm.${F.q}s`)) === 0, 100);
      await sleep(300);
      ok(`${F.name}: ...and standing by you again, the fidget is dropped (not picked up halfway)`, still && (await score(PET, 'bm.fdt')) === -1, `fdt ${await score(PET, 'bm.fdt')}`);
    } else {
      let moved = false;
      const s0 = F.stones ? await run(`${O}execute at TestRat run data get entity @e[type=minecraft:block_display,tag=${F.stones},sort=nearest,limit=1] transformation`) : '';
      await wait(2500, async () => { for (const p in pz0) if ((await rot(p)) !== pz0[p]) moved = true;
        if (F.stones && (await run(`${O}execute at TestRat run data get entity @e[type=minecraft:block_display,tag=${F.stones},sort=nearest,limit=1] transformation`)) !== s0) moved = true; return moved; }, 150);
      ok(`${F.name}: its signature plays (its parts take its own poses)`, moved);
      const end = await wait(8000, async () => (await score(PET, 'bm.fdt')) === -1);
      ok(`${F.name}: ...and ends, idle again`, end && (await score(PET, `bm.${F.q}s`)) === 0);
    }
    await run(`kill @e[type=minecraft:wolf,tag=bm.${F.ab}pet]`); await sleep(600);
  }
  await run('clear TestRat');
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`); process.exit(f ? 1 : 0);
})();
