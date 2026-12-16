// t454 (3.4m): A BODY KEPT TOGETHER - the mod's server half (body/Glue, HostSyncMixin). The owner: "Bender's legs often get
// left behind ... the entire follower's body seems to slide around". The datapack places a follower's parts round its host at
// the start of each tick, before the host moves; with the mod, each part it placed is carried on by the host's own move that
// tick. **The modded server only** (`BM_PORT=25566 BM_RCON=25576`). A regular (non-op) player calls Bender with his ball and
// runs back and forth; rcon only samples (in ONE command, so the same tick: is Bender's body part on its place over the
// host - 0.6875 up - within 0.06?) and flips the switch (#noglue bm.mod).
//   GLUE OFF   the pack alone: running after you, his body is off its place most of the time (the old drift)
//   GLUE ON    on its place nearly always (>= 90% of the samples while he runs)
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const NM = 'Glue' + (Date.now() % 100000);
  const O = 'execute in minecraft:overworld run ';
  const X = 27000, Y = 120, Z = 25400;
  const BV = '@e[type=minecraft:wolf,tag=bm.bvpet,limit=1,sort=nearest]';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const flag = +(((await run('scoreboard players get #present bm.mod')).match(/has (-?\d+)/) || [])[1] ?? -1);
  ok('the mod is here (#present bm.mod is 1)', flag === 1, `#present ${flag}`);
  const A = await bot(NM); await sleep(1000);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(1500);
  await run(`${O}fill ${X - 4} ${Y} ${Z - 4} ${X + 40} ${Y} ${Z + 4} minecraft:stone`); await run(`${O}fill ${X - 4} ${Y + 1} ${Z - 4} ${X + 40} ${Y + 6} ${Z + 4} minecraft:air`);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} -90 0`); await sleep(800); A.stand();
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`); await run(`effect give ${NM} minecraft:resistance 900 4 true`); await run('time set 6000');
  await run('kill @e[tag=bm.bvpet]'); await run('scoreboard players set #noglue bm.mod 0');
  await run(`loot replace entity ${NM} hotbar.1 loot bm:items/bv_ball`); await sleep(300);
  A.slot(1); await sleep(250); A.use(); await sleep(400); A.release();
  ok('Bender called with his ball', await wait(5000, async () => (await cnt(BV)) === 1));
  await sleep(4000); A.slot(8);
  // (on its place: the body part 0.6875 over the host, as p195/place puts it - in the same tick as the host)
  const onPlace = async () => /passed|count: 1/i.test(await run(`${O}execute as ${BV} at @s positioned ~ ~0.6875 ~ if entity @e[type=minecraft:item_display,tag=bm.bvp_body,distance=..0.06]`));
  const moving = async () => { const m = (await run(`${O}data get entity ${BV} Motion`)).match(/\[(-?[\d.E-]+)d, (-?[\d.E-]+)d, (-?[\d.E-]+)d\]/); return m ? Math.hypot(+m[1], +m[3]) > 0.06 : false; };
  const trial = async () => {
    let n = 0, on = 0, stop = false;
    const sampler = (async () => { while (!stop) { if (await moving()) { n++; if (await onPlace()) on++; } await sleep(30); } })();
    for (let k = 0; k < 3; k++) { await A.walkTo(X + 30.5, Z + 0.5, 0.28); await sleep(300); await A.walkTo(X + 0.5, Z + 0.5, 0.28); await sleep(300); }
    stop = true; await sampler; return [on, n];
  };
  await run('scoreboard players set #noglue bm.mod 1'); await sleep(500);
  const [off1, offN] = await trial();
  ok(`GLUE OFF (the pack alone): running after you, his body is off its place much of the time`, offN >= 10 && off1 / offN < 0.6, `${off1}/${offN} on place`);
  await run('scoreboard players set #noglue bm.mod 0'); await sleep(500);
  const [on1, onN] = await trial();
  ok(`GLUE ON: his body on its place nearly always (>= 90%)`, onN >= 10 && on1 / onN >= 0.9, `${on1}/${onN} on place`);
  await run('kill @e[tag=bm.bvpet]'); await run(`clear ${NM}`); await run('scoreboard players reset #noglue bm.mod');
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`);
  await sleep(500); process.exit(f ? 1 : 0);
})().catch(e => { console.error(e); process.exit(2); });
