#!/bin/bash
# The Companion's dev server (mod/run: port 25566, rcon 25576), run from the compiled classes (compile first:
# cd mod; ./gradlew compileJava compileClientJava --offline). Usage: tools/mod_server.sh start|stop. Log: mod/run/srv.log
cd "$(dirname "$0")/.."; BM=$PWD
case "$1" in
  start)
    pgrep -f KnotServer >/dev/null && { echo "already running"; exit 0; }
    cd $BM/mod/run && rm -f world/session.lock
    : > srv.log
    nohup /usr/lib/jvm/java-25-openjdk-amd64/bin/java -Xmx4g $BM_JAVA -Dbmcompanion.debug=true -Dfabric.dli.config=$BM/mod/.gradle/loom-cache/launch.cfg \
      -Dfabric.dli.env=server -Dfabric.dli.main=net.fabricmc.loader.impl.launch.knot.KnotServer @$BM/mod/build/loom-cache/argFiles/runServer \
      --sun-misc-unsafe-memory-access=allow --enable-native-access=ALL-UNNAMED -Dfile.encoding=UTF-8 net.fabricmc.devlaunchinjector.Main nogui \
      < /dev/null > srv.log 2>&1 &
    for i in $(seq 1 240); do grep -q 'Done (' srv.log && break; sleep 1; done; grep -m1 'Done (' srv.log ;;
  stop)
    RCON_PORT=25576 python3 $BM/tools/rcon.py stop >/dev/null 2>&1 || true
    while pgrep -f KnotServer >/dev/null; do sleep 1; done ;;
  *) echo "usage: $0 start|stop"; exit 1 ;;
esac
