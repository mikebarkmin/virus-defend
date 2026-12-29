#!/usr/bin/env bash
# Drive the real desktop game on a 640x360 virtual X display.
#   tools/xplay.sh start [--game|--debug|--help]
#   tools/xplay.sh click <x> <y>   tools/xplay.sh key <KEY>
#   tools/xplay.sh shot <file.png> tools/xplay.sh stop
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
export DISPLAY=:99
case "${1:-}" in
  start)
    shift
    mvn -q -f "$ROOT/pom.xml" package -DskipTests
    setsid Xvfb :99 -screen 0 640x360x24 >/tmp/virus-defend-xvfb.log 2>&1 &
    echo $! >/tmp/virus-defend-xvfb.pid
    sleep 1
    XDG_SESSION_TYPE=x11 WAYLAND_DISPLAY= setsid java --enable-native-access=ALL-UNNAMED \
      -Dscratch4j.platform=x11 -jar "$ROOT/target/virus-defend.jar" "$@" \
      >/tmp/virus-defend-game.log 2>&1 &
    echo $! >/tmp/virus-defend-game.pid
    sleep 4
    ;;
  click)
    xdotool mousemove "$2" "$3" click 1
    ;;
  key)
    xdotool key "$2"
    ;;
  shot)
    mkdir -p "$(dirname "$2")"
    import -window root "$2"
    ;;
  stop)
    if [ -f /tmp/virus-defend-game.pid ]; then
      kill -- -"$(cat /tmp/virus-defend-game.pid)" 2>/dev/null || true
    fi
    if [ -f /tmp/virus-defend-xvfb.pid ]; then
      kill "$(cat /tmp/virus-defend-xvfb.pid)" 2>/dev/null || true
    fi
    rm -f /tmp/virus-defend-game.pid /tmp/virus-defend-xvfb.pid
    ;;
  *) echo "usage: $0 start|click <x> <y>|key <KEY>|shot <file>|stop" ;;
esac
