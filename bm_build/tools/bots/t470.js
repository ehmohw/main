// 3.4t: A FOLLOWER ARRIVES WHERE YOU CAN SEE IT, IN ONE PIECE (mod life/Arrivals, mixin/ArrivalHoldMixin) - the modded server only
// (BM_PORT=25566 BM_RCON=25576). The owner: "i want to see them arrive ... their disassembled parts appear briefly in front of and
// then shoot behind me". A regular Survival player, facing four ways in turn, uses a follower's own item (KillerWatt's spark,
// Celi's charm, Bloo's claw): its host is set down in FRONT of the player (within 60 degrees of where they face, 2-9 blocks out:
// 3.4u, where the pack put it when that's a good spot, else 3-6 out, and its own entrance plays there),
// and every model part the player's client is sent is first sent where the body is (within 3 blocks of the host) - never at the
// spot it was summoned and then moved.
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const O = 'execute in minecraft:overworld run ';
  const X = 16700, Y = 100, Z = 16000;
  const A = await bot('TestRat'); await sleep(2500); A.stand();
  await run('gamemode survival TestRat'); await run('clear TestRat'); await run('effect give TestRat minecraft:resistance 900 4 true');
  await run(`${O}forceload add ${X - 24} ${Z - 24} ${X + 24} ${Z + 24}`);
  await run(`${O}fill ${X - 14} ${Y} ${Z - 14} ${X + 14} ${Y} ${Z + 14} minecraft:stone`); await run(`${O}fill ${X - 14} ${Y + 1} ${Z - 14} ${X + 14} ${Y + 12} ${Z + 14} minecraft:air`);
  const FOL = [{ n: 'KillerWatt', item: 'kw_spark', pet: 'bm.kxpet', cd: 'bm.kxcd' }, { n: 'Celi', item: 'celi_charm', pet: 'bm.celipet', cd: 'bm.cecd' },
               { n: 'Bloo', item: 'bo_claw', pet: 'bm.bopet', cd: 'bm.bocd' }];
  const YAWS = [0, 90, 180, -90];
  let i = 0;
  for (const F of FOL) {
    const yaw = YAWS[i++ % 4];
    await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`); await sleep(600);
    await run(`${O}tp TestRat ${X + 0.5} ${Y + 1} ${Z + 0.5} ${yaw} 0`); await sleep(1200);
    await run(`scoreboard players set TestRat ${F.cd} 0`); await run('clear TestRat');
    await run(`loot replace entity TestRat hotbar.0 loot bm:items/${F.item}`); await sleep(600);
    const seen = new Map(); const on = p => { if (!seen.has(p.entityId)) seen.set(p.entityId, { x: p.x, y: p.y, z: p.z, t: p.type }); };
    A.on('spawn_entity', on);
    A.slot(0); await sleep(250); A.use(); await sleep(60); A.release();
    // (where it was set down: the host's place in the first moment after the call, before it walks in to you)
    let m = null;
    for (let k = 0; k < 20 && !m; k++) { m = (await run(`${O}data get entity @e[tag=${F.pet},limit=1] Pos`)).match(/\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d/); if (!m) await sleep(50); }
    await sleep(3000);
    A.removeListener('spawn_entity', on);
    if (!ok(`${F.name || F.n}: arrives`, !!m)) continue;
    const hx = +m[1], hz = +m[3], dx = hx - (X + 0.5), dz = hz - (Z + 0.5), dist = Math.hypot(dx, dz);
    const fx = -Math.sin(yaw * Math.PI / 180), fz = Math.cos(yaw * Math.PI / 180);
    const ang = Math.acos(Math.max(-1, Math.min(1, (dx * fx + dz * fz) / (dist || 1)))) * 180 / Math.PI;
    ok(`${F.n} (facing ${yaw}): set down in front of the player`, ang <= 60 && dist >= 2 && dist <= 9.5, `${dist.toFixed(1)} blocks out, ${ang.toFixed(0)} degrees off`);
    // (the parts: the item displays the client was sent near the arrival)
    const parts = [...seen.values()].filter(e => Math.hypot(e.x - (X + 0.5), e.z - (Z + 0.5)) < 16 && e.t === 75);
    if (process.env.DBG) console.log(parts.map(e => `${e.t}@${e.x.toFixed(1)},${e.z.toFixed(1)}`).join(" "));
    const far = parts.filter(e => Math.hypot(e.x - hx, e.z - hz) > 3);
    ok(`${F.n}: every part first sent where the body stands`, parts.length >= 3 && far.length === 0,
       `${parts.length} sent, ${far.length} off (${far.slice(0, 3).map(e => `${e.x.toFixed(1)},${e.z.toFixed(1)}`).join(' ')}; host ${hx.toFixed(1)},${hz.toFixed(1)})`);
    await run(`kill @e[tag=${F.pet}]`);
  }
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..30]`);
  console.log(`${res.filter(Boolean).length}/${res.length} passed`); process.exit(0);
})();
