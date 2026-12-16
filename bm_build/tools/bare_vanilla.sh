#!/bin/bash
# The world outlives the pack (t456). Runs a world through both phases on the plain server (~/bm_srv):
#   1. STOCK: the world with the datapack (BM_PHASE=stock): goods gathered, a player left in the Gutter.
#   2. BARE:  the same world with the datapack removed too - bare vanilla (BM_PHASE=bare).
# The plain server's own world is set aside first and put back at the end. Usage: tools/bare_vanilla.sh [source world]
# (default: the plain server's own world, copied). A copy of the world after each phase is kept in ~/bm_srv/bare_*.
set -e
cd "$(dirname "$0")/.."; BM=$PWD; SRV=~/bm_srv; SRC=${1:-$SRV/world}
stop() { python3 $BM/tools/rcon.py stop >/dev/null 2>&1 || true; while pgrep -f mc264/server.jar >/dev/null; do sleep 1; done; }
start() { (cd $SRV && bash start.sh >/dev/null); sleep 5; }
stop
rm -rf $SRV/bare_src $SRV/bare_stock $SRV/bare_bare; cp -r "$SRC" $SRV/bare_src
mv $SRV/world $SRV/world_bare_keep
trap 'stop; rm -rf $SRV/world; mv $SRV/world_bare_keep $SRV/world' EXIT
cp -r $SRV/bare_src $SRV/world; rm -f $SRV/world/session.lock
rm -rf $SRV/world/datapacks/BlackMarket_DP; cp -r $BM/out_p2/BlackMarket_DP $SRV/world/datapacks/
start; (cd $BM/tools/bots && BM_PHASE=stock node t456.js) || S1=$?
stop; cp -r $SRV/world $SRV/bare_stock
rm -rf $SRV/world/datapacks/BlackMarket_DP
start; (cd $BM/tools/bots && BM_PHASE=bare node t456.js) || S2=$?
stop; cp -r $SRV/world $SRV/bare_bare
echo "stock: ${S1:-0}  bare: ${S2:-0}"; [ -z "$S1$S2" ]
