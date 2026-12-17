#!/usr/bin/env bash
# Rebuild docs/screenshots from a fresh natural village world with the mod loaded.
# Runs the client on its own Xvfb display and never on the user's desktop.
set -euo pipefail
cd "$(dirname "$0")/.."

if [ -z "${JAVA_HOME:-}" ] && [ -x /usr/lib/jvm/java-21-openjdk/bin/java ]; then
  export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
fi

shots=(zombie-golem iron-golem-vs-zombie-golem infected-core-tooltip advancements golem-rising golem-curing infected-core-drop)
rm -rf run/saves/zombie-golems-capture
rm -f run/config/zombiegolems.json
mkdir -p run/docs/screenshots run/logs docs/screenshots
for shot in "${shots[@]}"; do
  rm -f "run/screenshots/${shot}.png"
  rm -f "docs/screenshots/${shot}.png"
done

pid=
cleanup() {
  set +e
  trap - EXIT INT TERM
  if [ -n "$pid" ]; then
    kill -- -"$pid" 2>/dev/null
    sleep 1
    kill -9 -- -"$pid" 2>/dev/null
    wait "$pid" 2>/dev/null
  fi
}
trap cleanup EXIT INT TERM

setsid env ZOMBIEGOLEMS_CAPTURE=1 LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null \
  timeout --signal=TERM --kill-after=15s 600s \
  xvfb-run -a -s "-screen 0 1600x900x24" nice ./gradlew --no-daemon runCaptureClient --console=plain \
  > run/capture.log 2>&1 &
pid=$!
if ! wait "$pid"; then
  tail -n 80 run/capture.log >&2
  exit 1
fi
pid=

if ! grep -q 'Zombie Golems screenshots captured' run/capture.log; then
  tail -n 80 run/capture.log >&2
  echo "Capture run did not finish" >&2
  exit 1
fi

for shot in "${shots[@]}"; do
  if [ ! -s "run/screenshots/${shot}.png" ]; then
    echo "Missing capture run/screenshots/${shot}.png" >&2
    exit 1
  fi
  mv "run/screenshots/${shot}.png" "docs/screenshots/${shot}.png"
done
echo "Captured ${shots[*]}"
