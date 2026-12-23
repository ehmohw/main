#!/bin/bash
# The real client on a virtual screen, on the modded test server (start tools/mod_server.sh first): tools/client.sh start [name] | shot out.png | key x | click X Y | stop
# (xdotool for the keys and the mouse; DISPLAY :77, 1280x720. For looking at a new screen before the owner does.)
BM=$(cd "$(dirname "$0")/.." && pwd); export DISPLAY=:77
case "$1" in
  start)
    pgrep -x Xvfb >/dev/null || { setsid nohup Xvfb :77 -screen 0 1280x720x24 -ac +extension GLX +render -noreset >/dev/null 2>&1 < /dev/null & sleep 2; }
    mkdir -p $BM/mod/run_client; cd $BM/mod/run_client
    SDL_VIDEO_FORCE_EGL=1 SDL_VIDEO_X11_FORCE_EGL=1 LIBGL_ALWAYS_SOFTWARE=1 setsid nohup /usr/lib/jvm/java-25-openjdk-amd64/bin/java -Xmx3g $BM_CJAVA -Dbmcompanion.debug=true -Dfabric.dli.config=$BM/mod/.gradle/loom-cache/launch.cfg \
      -Dfabric.dli.env=client -Dfabric.dli.main=net.fabricmc.loader.impl.launch.knot.KnotClient @$BM/mod/build/loom-cache/argFiles/runClient --sun-misc-unsafe-memory-access=allow --enable-native-access=ALL-UNNAMED \
      net.fabricmc.devlaunchinjector.Main --username ${2:-TestRat} --quickPlayMultiplayer 127.0.0.1:25566 --width 1280 --height 720 > client.log 2>&1 < /dev/null &
    ;;
  shot) import -window root "$2" ;;
  key) shift; xdotool key "$@" ;;
  type) shift; xdotool type --delay 40 "$*" ;;
  click) xdotool mousemove $2 $3; sleep .1; xdotool click ${4:-1} ;;
  move) xdotool mousemove $2 $3 ;;
  stop) pkill -f KnotClient; true ;;
esac
