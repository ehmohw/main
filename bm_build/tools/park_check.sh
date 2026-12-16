#!/bin/bash
# t457: the Companion leaves a world vanilla can open. MOD on the modded server (it stops it), BARE on a copy of that world on the
# plain server with the datapack removed too (bare vanilla; the plain server's own world set aside and put back), BACK on the
# modded server again. Needs the mod compiled and the datapack deployed to mod/run/world.
set -e
cd "$(dirname "$0")/.."; BM=$PWD; SRV=~/bm_srv
plainstop() { python3 $BM/tools/rcon.py stop >/dev/null 2>&1 || true; while pgrep -f mc264/server.jar >/dev/null; do sleep 1; done; }
plainstop; tools/mod_server.sh start
(cd tools/bots && BM_PHASE=mod BM_PORT=25566 BM_RCON=25576 node t457.js) || S1=$?
tools/mod_server.sh stop
mv $SRV/world $SRV/world_park_keep
trap 'plainstop; rm -rf $SRV/world; mv $SRV/world_park_keep $SRV/world' EXIT
cp -r mod/run/world $SRV/world; rm -rf $SRV/world/datapacks/BlackMarket_DP $SRV/world/session.lock
(cd $SRV && bash start.sh >/dev/null); sleep 5
(cd tools/bots && BM_PHASE=bare node t457.js) || S2=$?
plainstop
tools/mod_server.sh start
(cd tools/bots && BM_PHASE=back BM_PORT=25566 BM_RCON=25576 node t457.js) || S3=$?
tools/mod_server.sh stop
echo "mod: ${S1:-0}  bare: ${S2:-0}  back: ${S3:-0}"; [ -z "$S1$S2$S3" ]
