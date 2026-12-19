// 3.4s: the pack's clock (bm:tick, bm:zone/tick, loop/fast, loop/second, loop/second_b) is run by the Companion from
// data/bm/mod/ticks.json (modtick.py). A test that looks at what the clock does reads its lines here: clock('loop/second').
const fs = require('fs'), path = require('path');
const FILE = path.join(__dirname, '../../out_p2/BlackMarket_DP/data/bm/mod/ticks.json');
let T = null;
module.exports = (n) => { T = T || JSON.parse(fs.readFileSync(FILE, 'utf8')); const g = T.groups.find(x => x.n === n); return g ? g.src.join('\n') : ''; };
