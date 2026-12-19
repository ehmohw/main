// t437 (3.2t): A DOLL BRINGS THEM BACK (phase297) - the owner: "every character doll could be used to earn a follower's item again,
// if placed and an appropriate item is used on it. And only if the followers item isn't currently in the player's inventory or on
// their wheel/pack."
//   node t437.js                 the full walk with Cecil's doll, then Emma's, Donado's and the Atomic Rex's: back, once each
//   node t437.js all             the walk, then every doll that takes a gift
//   node t437.js doll_frog ...   the walk, then those dolls
// A regular (non-op) survival player: the doll set down (a real use on a block's top), the gift in hand, the doll right-clicked
// (a real interact on its box). Never met them: nothing (the gift kept, says why). Met, but their item in the inventory / the off
// hand / the ender chest / a shulker box carried / on the Partner Wheel: nothing (says so). Holding something else: it only
// twirls. Met and lost: the gift taken, the item given. The tooltip names the gift. The Lightbringer's doll: her own way (no gift).
// rcon only sets the stage (the floor, the items, met or not, the wheel's score, the ender chest) and reads what's there.
const { bot, rcon, sleep } = require('./lib_resp');
const fs = require('fs');
const FN = '/home/user/main/bm_build/out_p2/BlackMarket_DP/data/bm/function/';
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 200) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return false; };
  const O = 'execute in minecraft:overworld run ';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const has = async (what) => +(((await run(`clear TestRat ${what} 0`)).match(/Found (\d+)/) || [0, 0])[1]);
  const hasI = (iid) => has(`*[minecraft:custom_data~{bm:"${iid}"}]`);
  const uuidOf = async (sel) => { const m = (await run(`${O}data get entity ${sel} UUID`)).match(/\[I; (-?\d+), (-?\d+), (-?\d+), (-?\d+)\]/); if (!m) return null;
    const h = m.slice(1).map(v => (Number(v) >>> 0).toString(16).padStart(8, '0')).join(''); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20)}`; };
  const entOf = async (sel) => { const u = await uuidOf(sel); return Object.values(A.ents).find(e => e.objectUUID === u); };

  // ---- what the pack has: each doll's click (bm:mod/click), its gift and its follower's p297 function (met, item, wheel slot)
  const DOLL = {};
  const clicks = fs.readdirSync(FN + 'mod/click').map(f => fs.readFileSync(FN + 'mod/click/' + f, 'utf8')).join('\n');   // (3.4n: clicks are the Companion's - modclick.py)
  for (const l of clicks.split('\n')) {
    const m = l.match(/tag=bm\.(\w+)hit\] if data entity @s interaction at @s run function bm:(\S+)/); if (!m) continue;
    const doll = m[1] === 'emma' ? 'emma_doll' : m[1]; if (!/^doll_|^emma_doll$/.test(doll)) continue;
    const c = fs.readFileSync(FN + m[2].replace(/$/, '.mcfunction'), 'utf8');
    const g = c.match(/weapon\.mainhand (minecraft:\w+) run function bm:p297\/(\w+)/);
    if (!g) { DOLL[doll] = { doll, hit: m[1], gift: null }; continue; }
    const f = fs.readFileSync(FN + `p297/${g[2]}.mcfunction`, 'utf8');
    DOLL[doll] = { doll, hit: m[1], gift: g[1], kind: g[2], item: (f.match(/loot give @s loot bm:items\/(\w+)/) || f.match(/custom_data~\{bm:"(\w+)"\}/))[1],
                   slot: +(f.match(/bm\.pw(\d+) matches 1/) || [0, -1])[1] };
  }
  const gifted = Object.values(DOLL).filter(d => d.gift);
  console.log(`${Object.keys(DOLL).length} dolls, ${gifted.length} take a gift`);
  const argv = process.argv.slice(2);
  const sweep = argv[0] === 'all' ? gifted.map(d => d.doll) : (argv.length ? argv : ['emma_doll', 'doll_don', 'doll_rex']);

  const X = 16500, Y = 100, Z = 16200;
  const A = await bot('TestRat'); await sleep(2500); A.stand(); await sleep(300);
  { const p = A.press.bind(A); A.press = async (...a) => { await sleep(1100); return p(...a); }; }
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(500);
  ok('TestRat is a regular player', /unknown|incomplete/i.test(A.chats.join(' ')));
  await run('gamemode survival TestRat'); await run('effect give TestRat minecraft:resistance 3000 4 true'); await run('clear TestRat');
  await run(`${O}forceload add ${X - 16} ${Z - 16} ${X + 16} ${Z + 16}`); await run('time set 1000'); await run('gamerule spawn_mobs false');
  await run(`${O}fill ${X - 14} ${Y} ${Z - 10} ${X + 14} ${Y} ${Z + 10} minecraft:stone`); await run(`${O}fill ${X - 14} ${Y + 1} ${Z - 10} ${X + 14} ${Y + 6} ${Z + 10} minecraft:air`);
  await run(`${O}kill @e[type=!minecraft:player,x=${X},y=${Y},z=${Z},distance=..24]`);
  const lightbringer = DOLL['doll_lightbringer'];
  ok('the Lightbringer\'s doll keeps her own way back (no gift)', lightbringer && !lightbringer.gift);
  ok('every other doll takes a gift', Object.values(DOLL).filter(d => !d.gift && d.doll !== 'doll_lightbringer').length === 0,
     Object.values(DOLL).filter(d => !d.gift && d.doll !== 'doll_lightbringer').map(d => d.doll).join(' '));

  // (stage: the doll set down at bx,bz - a real use on the block's top)
  let spot = 0;
  const setDown = async (D) => {
    const sp = spot % 40; spot++;                 // (forty spots on the floor, cleared before reuse)
    const bx = X - 10 + (sp % 10) * 2, bz = Z - 8 + 4 * Math.floor(sp / 10);
    await run(`${O}kill @e[type=minecraft:item_display,x=${bx + 0.5},y=${Y + 1},z=${bz + 0.5},distance=..0.6]`); await run(`${O}kill @e[type=minecraft:interaction,x=${bx + 0.5},y=${Y + 1},z=${bz + 0.5},distance=..0.6]`);
    await run('clear TestRat'); await run(`loot replace entity TestRat hotbar.0 loot bm:items/${D.doll}`);
    await run(`${O}tp TestRat ${bx + 0.5} ${Y + 1} ${bz + 2.5} 180 45`); await wait(2000, async () => A.pos && Math.abs(A.pos.z - (bz + 2.5)) < 0.05, 100); await sleep(300);
    A.slot(0); await sleep(200); A.use(); await sleep(350); A.release(); await sleep(600);
    const H = `@e[type=minecraft:interaction,tag=bm.${D.hit}hit,x=${bx + 0.5},y=${Y + 1},z=${bz + 0.5},distance=..0.3,limit=1]`;
    return { H, box: await entOf(H) };
  };
  // (the gift in hand, the doll right-clicked) -> what the action bar said
  const offer = async (box, what = null) => {
    await run(`item replace entity TestRat hotbar.1 with ${what || 'minecraft:air'}`); A.slot(1); await sleep(300);
    A.bars.length = 0; A.interact(box.entityId); await sleep(900); return A.bars.slice(-1).join('');
  };
  const reset = async (D) => { await run(`advancement revoke TestRat only bm:met/${D.kind}`); await run(`scoreboard players set TestRat bm.pw${D.slot} 0`);
    await run('item replace entity TestRat enderchest.0 with minecraft:air'); };

  // ================================================================== THE WALK: Cecil's doll
  { const D = DOLL['doll_cecil'];
    await run(`loot replace entity TestRat hotbar.2 loot bm:items/${D.doll}`);
    ok('...its tooltip: "Right-click it with an amethyst shard: their item again"', /Right-click it with an amethyst shard/.test(await run('data get entity TestRat Inventory[{Slot:2b}].components')));
    await reset(D);
    const { box } = await setDown(D);
    if (ok('Cecil\'s doll set down', !!box)) {
      let b = await offer(box, `${D.gift} 1`);
      ok('never met Cecil: nothing - the gift kept, and it says why', (await hasI(D.item)) === 0 && (await has(D.gift)) === 1 && /never met/.test(b), b.slice(0, 120));
      await run(`advancement grant TestRat only bm:met/${D.kind}`);
      // (his gem about you: in the inventory, the off hand, the ender chest, a shulker box carried, on the wheel)
      const places = [
        ['in the inventory', `loot replace entity TestRat inventory.5 loot bm:items/${D.item}`, 'item replace entity TestRat inventory.5 with minecraft:air'],
        ['in the off hand', `loot replace entity TestRat weapon.offhand loot bm:items/${D.item}`, 'item replace entity TestRat weapon.offhand with minecraft:air'],
        ['in the ender chest', `loot replace entity TestRat enderchest.3 loot bm:items/${D.item}`, 'item replace entity TestRat enderchest.3 with minecraft:air'],
        ['in a shulker box carried', `item replace entity TestRat inventory.6 with minecraft:shulker_box[minecraft:container=[{slot:0,item:{id:"minecraft:totem_of_undying",count:1,components:{"minecraft:custom_data":{bm:"${D.item}"}}}}]]`,
         'item replace entity TestRat inventory.6 with minecraft:air'],
        ['on the Partner Wheel', `scoreboard players set TestRat bm.pw${D.slot} 1`, `scoreboard players set TestRat bm.pw${D.slot} 0`]];
      for (const [where, put, take] of places) {
        await run(put); b = await offer(box, `${D.gift} 1`);
        ok(`...his gem ${where}: nothing (the gift kept) - "you still have"`, (await has(D.gift)) === 1 && /still have/.test(b), b.slice(0, 120));
        await run(take);
      }
      b = await offer(box, 'minecraft:diamond 1');
      ok('...holding something else: it only twirls (no gem, the diamond kept)', (await hasI(D.item)) === 0 && (await has('minecraft:diamond')) === 1);
      b = await offer(box, `${D.gift} 3`);
      ok('...met, and the gem lost: the gift taken (one of three), the gem his again', (await hasI(D.item)) === 1 && (await has(D.gift)) === 2 && /yours again/.test(b), b.slice(0, 140));
      b = await offer(box, `${D.gift} 1`);
      ok('...and again at once: "you still have" (the gift kept) - one gem, never two', (await hasI(D.item)) === 1 && (await has(D.gift)) === 1 && /still have/.test(b), b.slice(0, 120));
    }
    await reset(D);
  }

  // ================================================================== EVERY ONE: met, lost, the gift - their item back
  for (const d of sweep) {
    const D = DOLL[d]; if (!D || !D.gift) { ok(`${d}: a doll that takes a gift`, false); continue; }
    await reset(D);
    const { box } = await setDown(D);
    if (!ok(`${d}: set down`, !!box)) continue;
    await run(`advancement grant TestRat only bm:met/${D.kind}`);
    const b = await offer(box, `${D.gift} 1`);
    ok(`${d}: met and lost - ${D.gift.replace('minecraft:', '')} taken, ${D.item} back`, (await hasI(D.item)) === 1 && (await has(D.gift)) === 0, b.slice(0, 120));
    await reset(D);
  }

  // tidy
  await run(`${O}kill @e[type=minecraft:item_display,tag=bm.dolld,x=${X},y=${Y},z=${Z},distance=..24]`); await run(`${O}kill @e[type=minecraft:item_display,tag=bm.emmad,x=${X},y=${Y},z=${Z},distance=..24]`);
  await run(`${O}kill @e[type=minecraft:interaction,tag=bm.p45hit,x=${X},y=${Y},z=${Z},distance=..24]`);
  await run('clear TestRat'); await run('gamerule spawn_mobs true');
  const pass = res.filter(Boolean).length;
  console.log(`\n${pass}/${res.length} passed`);
  await sleep(500); process.exit(pass === res.length ? 0 : 1);
})().catch(e => { console.error(e); process.exit(2); });
