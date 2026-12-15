// t453 (3.4l): THE FORM HIDDEN, ITS POWERS KEPT - Cecil (formtoggle.py). The owner: "like Emma, give the option to turn
// every follower's ethereal/wraithfire form off while they still keep the attack buffs".
// A regular (non-op) player calls Cecil with his gem. rcon sets the stage only: the Ethereal Gem "put in him" (bm.cpel 10 on you,
// then his redress - what the gem's use does), and his wardrobe opened (as t432 opens Emma's settings page).
//   WARDROBE    "Ethereal: on" shown; pressed (the command the client got): "Ethereal: hidden (powers kept)", his wolf marked bm.cpfo,
//               its bm.cpel still 10 (his blows and heals read it), his model's parts no longer the ethereal ones; pressed again: on
//   NO GEM      bm.cpel 0: the row says no gem; pressed - "no Ethereal Gem or Wraithfire Heart in him"
const { bot, rcon, sleep } = require('./lib_resp');
const res = [];
(async () => { const R = await rcon(); const run = c => R.run(c);
  const ok = (n, p, d = '') => { res.push(!!p); console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); return !!p; };
  const wait = async (ms, fn, step = 250) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { if (await fn()) return true; await sleep(step); } return await fn(); };
  const NM = 'Form' + (Date.now() % 100000);
  const O = 'execute in minecraft:overworld run ';
  const X = 26600, Y = 120, Z = 25400;
  const W = '@e[type=minecraft:wolf,tag=bm.cecilpet,limit=1]';
  const cnt = async (sel) => { const m = (await run(`${O}execute if entity ${sel}`)).match(/count: (\d+)/i); return m ? +m[1] : 0; };
  const wsc = async (o) => +(((await run(`scoreboard players get ${W} ${o}`)).match(/has (-?\d+)/) || [])[1] ?? -1);
  const models = async () => { let s = '';            // (every part's model, near him)
    for (let i = 0; i < 12; i++) s += (await run(`${O}execute as ${W} at @s run data get entity @e[type=minecraft:item_display,distance=..3,sort=nearest,limit=1,tag=!bm.t453x] item.components."minecraft:item_model"`)).replace(/^.*: /, '') + ' ',
      await run(`${O}execute as ${W} at @s run tag @e[type=minecraft:item_display,distance=..3,sort=nearest,limit=1,tag=!bm.t453x] add bm.t453x`);
    await run(`${O}tag @e[tag=bm.t453x] remove bm.t453x`); return s; };
  const A = await bot(NM); await sleep(1000);
  A.chats.length = 0; A.cmd('gamemode creative'); await sleep(600);
  ok(`${NM} is a regular player`, /unknown|incomplete|permission/i.test(A.chats.join(' ')));
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(1500);
  await run(`${O}fill ${X - 8} ${Y} ${Z - 8} ${X + 8} ${Y} ${Z + 8} minecraft:stone`); await run(`${O}fill ${X - 8} ${Y + 1} ${Z - 8} ${X + 8} ${Y + 6} ${Z + 8} minecraft:air`);
  await run(`${O}tp ${NM} ${X + 0.5} ${Y + 1} ${Z + 0.5} 0 0`); await sleep(800); A.stand();
  await run(`gamemode survival ${NM}`); await run(`clear ${NM}`); await run(`effect give ${NM} minecraft:resistance 900 4 true`); await run('time set 6000');
  await run('kill @e[tag=bm.cecilpet]'); await run(`scoreboard players set ${NM} bm.cpfo 0`); await run(`scoreboard players set ${NM} bm.cpel 10`);
  await run(`loot replace entity ${NM} hotbar.1 loot bm:items/cecil_gem`); await sleep(300);
  A.slot(1); await sleep(250); A.use(); await sleep(400); A.release();
  ok('Cecil called with his gem', await wait(5000, async () => (await cnt(W)) === 1));
  await sleep(2500); A.slot(8);
  await run(`execute as ${NM} at @s run function bm:p126/gem/redress`); await sleep(800);
  ok('the Ethereal Gem in him: his wolf\'s bm.cpel is 10', await wsc('bm.cpel') === 10);
  const m0 = await models();
  const open = async () => { const n0 = A.dialogN.length; await run(`execute as ${NM} at @s run function bm:p99/menu/cecil`); return wait(2500, async () => A.dialogN.length > n0); };
  ok('his wardrobe opens', await open());
  const lab = () => A.buttons().map(b => b.label);
  ok('...the row reads "Ethereal: on"', lab().some(l => /Ethereal: on/.test(l)), lab().join(' | ').slice(0, 300));
  A.chats.length = 0;
  let b = await A.press(/Ethereal: on/);
  ok('pressed: "Ethereal: hidden (powers kept)"', b && lab().some(l => /Ethereal: hidden \(powers kept\)/.test(l)), lab().join(' | ').slice(0, 300));
  await sleep(600);
  ok('...his wolf marked bm.cpfo (the shimmer off)', /bm\.cpfo/.test(await run(`${O}tag ${W} list`)));
  ok('...and its bm.cpel still 10 (his powers read it)', await wsc('bm.cpel') === 10);
  const m1 = await models();
  ok('...his look changed (the ethereal parts off)', m1 !== m0, `${m0.slice(-60)} -> ${m1.slice(-60)}`);
  b = await A.press(/Ethereal: hidden/);
  await sleep(600);
  ok('pressed again: "Ethereal: on", the mark gone, the form back', b && lab().some(l => /Ethereal: on/.test(l)) && !/bm\.cpfo/.test(await run(`${O}tag ${W} list`))
     && (await models()) === m0);
  await run(`scoreboard players set ${NM} bm.cpel 0`); await run(`execute as ${NM} at @s run function bm:p126/gem/redress`); await sleep(500);
  ok('no gem: the wardrobe row says so', await open() && lab().some(l => /no gem/.test(l)), lab().join(' | ').slice(0, 300));
  A.bars.length = 0;
  await A.press(/no gem/); await sleep(500);
  ok('...pressed: "no Ethereal Gem or Wraithfire Heart in him"', A.bars.some(t => /no Ethereal Gem/.test(t)), A.bars.slice(-2).join(' | '));
  await run('kill @e[tag=bm.cecilpet]'); await run(`clear ${NM}`); await run(`scoreboard players reset ${NM} bm.cpfo`); await run(`scoreboard players reset ${NM} bm.cpel`);
  const f = res.filter(x => !x).length; console.log(`\n${res.length - f}/${res.length} passed`);
  await sleep(500); process.exit(f ? 1 : 0);
})().catch(e => { console.error(e); process.exit(2); });
