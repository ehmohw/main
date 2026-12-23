// [feet] Barefoot, RoomShoes and Seat on the modded server: node shoes_check.js beach|room|keeper|switch
const { bot, rcon, sleep } = require('./lib_resp');
const WHAT = process.argv[2];
(async () => { const R = await rcon(); const run = c => R.run(c); let bad = 0;
  const ok = (n, p, d = '') => { if (!p) bad++; console.log((p ? 'PASS ' : 'FAIL ') + n + (d ? '  -- ' + d : '')); };
  const wait = async (ms, fn, step = 120) => { const t0 = Date.now(); while (Date.now() - t0 < ms) { const v = await fn(); if (v) return v; await sleep(step); } return await fn(); };
  const X = WHAT === 'beach' ? 3000 : WHAT === 'keeper' ? 7000 : WHAT === 'switch' ? 9000 : 5000, Y = -60, Z = 3000, near = `x=${X},y=${Y},z=${Z},distance=..40`;
  const model = async t => ((await run(`execute positioned ${X} ${Y} ${Z} run data get entity @e[type=item_display,tag=bm.${t},limit=1,sort=nearest,distance=..60] item.components."minecraft:item_model"`)).match(/"bm:([^"]+)"/) || [])[1] || '';
  const cmd = async t => (await run(`execute positioned ${X} ${Y} ${Z} run data get entity @e[type=item_display,tag=bm.${t},limit=1,sort=nearest,distance=..60] item.components."minecraft:custom_model_data"`)).replace(/^.*data: /, '');
  const props = async () => { const out = []; const n = +((await run(`execute positioned ${X} ${Y} ${Z} if entity @e[type=item_display,tag=bm.lifeprop,distance=..60]`)).match(/count: (\d+)/i) || [0, 0])[1];
    for (const t of ['shoe_', 'pool_', 'lapr_', 'lapl_']) out.push(0); await run('tag @e[tag=bm.zz] remove bm.zz');
    const seen = []; for (let i = 0; i < n; i++) { const s = `@e[type=item_display,tag=bm.lifeprop,tag=!bm.zz,distance=..60,limit=1]`; const P = `execute positioned ${X} ${Y} ${Z} `;
      const m = ((await run(`${P}run data get entity ${s} item.components."minecraft:item_model"`)).match(/"([a-z]+:[^"]+)"/) || [])[1], p = ((await run(`${P}run data get entity ${s} Pos`)).match(/\[(.*)\]/) || [])[1]; seen.push([m, (p || '').split(',').map(parseFloat)]); await run(`${P}run tag ${s} add bm.zz`); }
    await run('tag @e[tag=bm.zz] remove bm.zz'); return seen; };
  await run('whitelist off'); const A = await bot('TestRat'); await sleep(1000); A.stand(); const said = [];
  await run('gamemode survival TestRat'); await run('gamerule advance_time false'); await run('gamerule advance_weather false'); await run('weather clear'); await run('time set 6000'); await run('effect give TestRat minecraft:resistance 9999 4 true');
  await run(`tp TestRat ${X} ${Y} ${Z} 0 0`); await sleep(1500);
  let slot = 3; await run('tick rate 20'); await run('clear TestRat'); await sleep(6000); const call = async (item, tag) => { const n = slot++; await run(`loot replace entity TestRat hotbar.${n} loot bm:items/${item}`); await sleep(250); A.slot(n); await sleep(200); A.use(); await sleep(300); A.release(); await sleep(600);
    const y = await wait(9000, async () => /count|passed/i.test(await run(`execute positioned ${X} ${Y} ${Z} if entity @e[tag=bm.${tag},distance=..60]`))); ok('called: ' + tag, y, y ? '' : A.bars.slice(-3).join(' | ') + ' // ' + A.dialogN.slice(-1)); return y; };
  if (WHAT === 'beach') {
    await run(`fillbiome ${X - 24} ${Y - 4} ${Z - 24} ${X + 24} ${Y + 8} ${Z + 24} minecraft:beach`); await run(`fill ${X - 24} ${Y - 1} ${Z - 24} ${X + 24} ${Y - 1} ${Z + 24} minecraft:sand`); await run(`fill ${X - 24} ${Y - 1} ${Z + 8} ${X + 24} ${Y - 1} ${Z + 24} minecraft:water`);
    const who = (process.argv[3] || 'emma,ava,bender').split(','), I = { emma: ['emma_ribbon', 'emmapet', 'ep_'], celi: ['celi_charm', 'celipet', 'cp6_'], ava: ['av_locket', 'avpet', 'avp_'], pearlq: ['pq_pearls', 'pqpet', 'pqp_'], bender: ['bv_ball', 'bvpet', ''] };
    for (const w of who) await call(I[w][0], I[w][1]);
    await run(`tp TestRat ${X} ${Y} ${Z} 0 0`); await run('tick rate 40'); await sleep(2500); A.slot(8); console.log((await run(`execute positioned ${X} ${Y} ${Z} run data get entity @e[type=item_display,tag=bm.ep_legr,limit=1] item`)).slice(0, 300)); console.log(A.bars.slice(-4).join(' | '));
    for (const w of who.filter(x => x !== 'bender')) { const p = I[w][2]; console.log(w, 'legs', await model(p + 'legr'), 'body', await model(p + 'body'));
      const got = await wait(35000, async () => /^(unshod|polish)_/.test(await model(p + 'legr')) && /^(unshod|polish)_/.test(await model(p + 'legl'))); if (!got) console.log((await run('execute as TestRat run bmcompanion life')).slice(0, 700)); ok(w + ': both shoes off', got, await model(p + 'legr') + ' ' + await model(p + 'body')); }
    await sleep(1500); let ps = await props(); console.log(ps.map(p => p[0] + '@' + p[1].map(v => v.toFixed(2)).join('/')).join('\n'));
    const shoes = ps.filter(p => /shoe_/.test(p[0])); ok('a pair each', shoes.length === 2 * who.filter(x => x !== 'bender').length, shoes.length + ''); ok('on the sand', shoes.every(s => Math.abs(s[1][1] - Y) < 0.02));
    ok('skirts are down', ps.some(p => /pool_/.test(p[0])) && ps.filter(p => /lap[rl]_/.test(p[0])).length >= 2);
    if (who.includes('bender')) { let hot = null; const y = await wait(70000, async () => { hot = (await props()).filter(p => /shoe_/.test(p[0]) && p[1][1] > Y + 0.4); return hot.length; }, 100); ok('Bender has one in his mouth', y, y ? hot[0][0] : '');
      const b = await wait(40000, async () => { const q = (await props()).filter(p => /shoe_/.test(p[0])); return q.length === shoes.length && q.every(s => Math.abs(s[1][1] - Y) < 0.02); }, 300); ok('and it is back with the other', b); }
    // gold, on somebody barefoot: a real crouched click
    const f = I[who.find(x => x !== "bender")]; const hostPos = async () => (await run(`execute positioned ${X} ${Y} ${Z} run data get entity @e[tag=bm.${f[1]},limit=1,distance=..60] Pos`)).match(/\[(.*)\]/)[1].split(',').map(parseFloat);
    const hex = async () => { const m = (await run(`execute positioned ${X} ${Y} ${Z} run data get entity @e[tag=bm.${f[1]},limit=1,distance=..60] UUID`)).match(/\[I; ([-\d, ]+)\]/)[1].split(',').map(v => (parseInt(v) >>> 0).toString(16).padStart(8, '0')).join(''); return m; };
    A.chats.length = 0; await run('item replace entity TestRat hotbar.1 with gold_ingot 2'); A.slot(1); await sleep(300); let u = await hostPos(); await run(`tp TestRat ${u[0] + 1.2} ${Y} ${u[2]} 90 20`); await sleep(500);
    const click = async sneak => { const h = await hex(); const k = Object.keys(A.ents).find(q => String(A.ents[q].objectUUID).replace(/-/g, '') === h); if (sneak) { A.input({ shift: true }); await sleep(300); } if (!k) console.log('no entity for', h); else A.interact(+k, sneak); await sleep(300); A.input({}); await sleep(600); };
    await click(true); console.log('data', await cmd(f[2] + 'legr')); ok('gold on', /flags: \[1b/.test(await cmd(f[2] + 'legr')), (await run('execute if items entity TestRat hotbar.1 gold_ingot[count=1]')) + ' ' + A.chats.slice(-3).join(' | '));
    await run('item replace entity TestRat hotbar.2 with shears'); A.slot(2); await sleep(300); await click(false); ok('and off with shears', !/flags: \[1b/.test(await cmd(f[2] + 'legr')), await cmd(f[2] + 'legr'));
    for (const w of who.filter(x => x === 'celi' || x === 'pearlq')) { await run(`execute as @e[tag=bm.${I[w][1]},distance=0..] run data merge entity @s {Sitting:1b}`); await sleep(1800); const b = await model(I[w][2] + 'body'), q = (await props()).filter(p => new RegExp('(pool|lap[rl])_' + b.replace('waist_', '')).test(p[0])); ok(w + ' told to sit: skirt down', b.startsWith('waist_') && q.length === 3, b + ' ' + q.map(p => p[0].slice(3, 8) + '@' + p[1][1].toFixed(2)).join(' ')); await run(`execute as @e[tag=bm.${I[w][1]},distance=0..] run data merge entity @s {Sitting:0b}`); await sleep(1500); ok(w + ' up: skirt back', !(await model(I[w][2] + 'body')).startsWith('waist_')); }
    // away: on again
    await run('weather rain'); const on = await wait(30000, async () => { let y = true; for (const w of who.filter(x => x !== 'bender')) y = y && !/^(unshod|polish)_/.test(await model(I[w][2] + 'legr')) && !(await model(I[w][2] + 'body')).startsWith('waist_'); return y; }); ok('it rains: shoes on, skirts up', on);
    await sleep(800); ps = await props(); ok('nothing left lying about', !ps.some(p => /shoe_|pool_|lap/.test(p[0])), ps.map(p => p[0]).join(' ')); await run('weather clear');
  } else if (WHAT === 'keeper') {
    const F = 'tkp_footr', flat = async (x, z, bio) => { await run(`fillbiome ${x - 20} ${Y - 4} ${z - 20} ${x + 20} ${Y + 8} ${z + 20} minecraft:${bio}`); };
    await flat(X, Z, 'plains'); await run(`fill ${X - 20} ${Y - 1} ${Z - 20} ${X + 20} ${Y - 1} ${Z + 20} minecraft:sand`);
    await run('advancement grant TestRat only bm:met/keeper'); await call('bond_thread', 'tkpet'); await run('tick rate 40'); await sleep(3500);
    ok('not on a beach: no feet', !(await model(F)), await model(F)); await flat(X, Z, 'beach');
    ok('on a beach: feet out', await wait(40000, async () => /^unshod_kb/.test(await model(F))), await model(F)); await sleep(1500);
    let ps = await props(); ok('robe down: a pool, two laps', ps.filter(p => /(pool|lap[rl])_kb/.test(p[0])).length === 3 && /^waist_kb/.test(await model('tkp_body')), await model('tkp_body'));
    let w = new Set(); for (let k = 0; k < 90 && w.size < 3; k++) { const c = await cmd(F); const m = c.match(/flags: \[([^\]]*)\]/); if (m) w.add(m[1].replace(/\s/g, '')); await sleep(60); } ok('toes wiggle', w.size >= 3, [...w].join(' / '));
    const pos = async t => ((await run(`execute positioned ${X} ${Y} ${Z} run data get entity @e[type=item_display,tag=bm.${t},limit=1,sort=nearest,distance=..60] Pos`)).match(/\[(.*)\]/) || [0, ''])[1]; ok('feet are where the skirt is', await pos(F) === await pos('tkp_skirt'), await pos(F));
    await run('weather rain'); ok('the beach is over: feet gone, robe back', await wait(15000, async () => !(await model(F)) && /^kb_body/.test(await model('tkp_body'))), await model('tkp_body')); await run('weather clear');
    // her room
    const RX = X + 40; await run(`tp TestRat ${RX} ${Y} ${Z} 0 0`); await run('tick rate 20'); await sleep(2000);
    await run(`fill ${RX - 5} ${Y - 1} ${Z - 5} ${RX + 5} ${Y + 4} ${Z + 5} oak_planks hollow`); await run(`fill ${RX - 4} ${Y} ${Z - 4} ${RX + 4} ${Y + 3} ${Z + 4} air`);
    await run(`summon item_frame ${RX} ${Y + 1} ${Z - 4} {Facing:3b,Item:{id:"minecraft:paper",count:1,components:{"minecraft:custom_name":"Keeper of Bonds's Room"}}}`); await run('clear TestRat');
    const at = `execute positioned ${RX} ${Y} ${Z} `; ok('home', await wait(30000, async () => /passed|count/i.test(await run(at + 'if entity @e[tag=bm.rmpet,distance=..12]')))); await run('tick rate 60'); await sleep(4000);
    const mr = async t => ((await run(at + `run data get entity @e[type=item_display,tag=bm.${t},limit=1,sort=nearest,distance=..12] item.components."minecraft:item_model"`)).match(/"bm:([^"]+)"/) || [])[1] || '';
    ok('no rack: no feet', !(await mr(F)), await mr(F)); await run(`setblock ${RX - 4} ${Y} ${Z} oak_shelf[facing=east]`); ok('a rack: feet', await wait(12000, async () => /^(unshod|polish)_kb/.test(await mr(F))), await mr(F));
    ok('she paints them', await wait(75000, async () => /^polish_kb/.test(await mr(F)) && /^polish_kb/.test(await mr('tkp_footl')), 300), (await run(at + `run data get entity @e[type=item_display,tag=bm.${F},limit=1,distance=..12] item.components."minecraft:custom_model_data"`)).replace(/^.*data: /, ''));
    await run(`setblock ${RX - 4} ${Y} ${Z} air`); ok('rack gone: feet gone', await wait(9000, async () => !(await mr(F))));
  } else if (WHAT === 'switch') {
    // /bmcompanion lounge: off in the middle of it, tried again on the beach, on again
    await run('bmcompanion lounge on'); await run(`fillbiome ${X - 24} ${Y - 4} ${Z - 24} ${X + 24} ${Y + 8} ${Z + 24} minecraft:beach`); await run(`fill ${X - 24} ${Y - 1} ${Z - 24} ${X + 24} ${Y - 1} ${Z + 24} minecraft:sand`);
    A.chats.length = 0; A.cmd('bmcompanion lounge off'); await sleep(700); ok('a regular player may not', /unknown|incomplete|permission|incorrect/i.test(A.chats.join(' ')), A.chats.slice(-1)[0]);
    await call('emma_ribbon', 'emmapet'); await run('tick rate 40'); const bare = async () => /^(unshod|polish)_/.test(await model('ep_legr')) && /^(unshod|polish)_/.test(await model('ep_legl'));
    ok('shoes off', await wait(40000, bare)); const said = await run('bmcompanion lounge off'); await sleep(400); ok('names nothing', !/f[e]et|foot|shoe|bare|toe/i.test(said), said.trim());
    ok('off: shoes on, skirt up, at once', !(await bare()) && /^em_leg/.test(await model('ep_legr')) && /^em_body/.test(await model('ep_body')), await model('ep_legr') + ' ' + await model('ep_body')); ok('nothing left', (await props()).filter(p => /shoe_|pool_|lap[rl]_/.test(p[0])).length === 0);
    let any = false; for (let k = 0; k < 60; k++) { any = any || await bare(); await sleep(250); } ok('and it stays off, on the beach', !any); await run('bmcompanion lounge on'); ok('on again: shoes off again', await wait(60000, bare));
  } else {
    const who = process.argv[3] || 'celi', K = { celi: ['celi_charm', 'celipet', 'cp6_', 'Celi'], pearlq: ['pq_pearls', 'pqpet', 'pqp_', 'Queen Pearl'], emma: ['emma_ribbon', 'emmapet', 'ep_', 'Emma'] }[who];
    await run(`fill ${X - 5} ${Y - 1} ${Z - 5} ${X + 5} ${Y + 4} ${Z + 5} oak_planks hollow`); await run(`fill ${X - 4} ${Y} ${Z - 4} ${X + 4} ${Y + 3} ${Z + 4} air`); await run(`setblock ${X} ${Y + 3} ${Z} lantern[hanging=true]`);
    await run(`setblock ${X - 4} ${Y} ${Z} oak_shelf[facing=east]`); await run(`setblock ${X + 4} ${Y + 1} ${Z} oak_shelf[facing=west]`);
    await run(`advancement grant TestRat only bm:met/${who}`); await call(K[0], K[1]); await sleep(1500);
    await run(`summon item_frame ${X} ${Y + 1} ${Z - 4} {Facing:3b,Item:{id:"minecraft:paper",count:1,components:{"minecraft:custom_name":"${K[3]}'s Room"}}}`); await run('clear TestRat'); await sleep(500);
    const h = await wait(25000, async () => /passed|count/i.test(await run(`execute positioned ${X} ${Y} ${Z} if entity @e[tag=bm.rmpet,distance=..12]`))); ok('home, in its room', h);
    await run('tick rate 60'); const off = await wait(40000, async () => (await model(K[2] + 'legr')).startsWith('unshod_') && (await model(K[2] + 'legl')).startsWith('unshod_')); ok('shoes off', off, await model(K[2] + 'legr'));
    await sleep(2500); let ps = (await props()).filter(p => /shoe_/.test(p[0])); console.log(ps.map(p => p[0] + '@' + p[1].map(v => v.toFixed(2)).join('/')).join(' ')); ok('on the low shelf, not the high one', ps.length === 2 && ps.every(p => Math.abs(p[1][1] - Y - 0.25) < 0.02 && p[1][0] < X - 3));
    const at = async () => (await run(`execute positioned ${X} ${Y} ${Z} run data get entity @e[tag=bm.rmpet,limit=1,distance=..12] Pos`)).match(/\[(.*)\]/)?.[1].split(',').map(parseFloat) || [0, 0, 0];
    const p0 = await at(); let far = 0, bare = true; for (let i = 0; i < 60; i++) { const p = await at(); far = Math.max(far, Math.hypot(p[0] - p0[0], p[2] - p0[2])); bare = bare && /^(unshod|polish)_/.test(await model(K[2] + 'legr')); await sleep(200); } ok('walks about barefoot, shoes on the rack', far > 1.5 && bare, far.toFixed(1) + ' blocks');
    const nails = await wait(110000, async () => (await model(K[2] + 'legr')).startsWith('polish_') && (await model(K[2] + 'legl')).startsWith('polish_'), 400); ok('nails painted', nails, await cmd(K[2] + 'legr'));
    await sleep(3000); await run('tick rate 20'); await call(K[0], K[1]); await sleep(1500); ok('called: shoes on', /^(ce|pq|em)_leg/.test(await model(K[2] + 'legr')), await model(K[2] + 'legr')); ps = (await props()).filter(p => /shoe_/.test(p[0])); ok('and the rack is empty', ps.length === 0, ps.length + '');
  }
  await run('tick rate 20'); console.log('lines:', [...new Set(A.chats)].slice(-12).join('\n  ')); console.log(bad ? bad + ' FAILED' : 'ALL PASS'); process.exit(bad ? 1 : 0); })();
