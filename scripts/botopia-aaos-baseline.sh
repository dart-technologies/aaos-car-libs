#!/bin/zsh
# Copyright (C) 2026 Dart Technologies
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
# BOTOPIA AAOS Outpost baseline: toolchain, offline build + JVM suites, emulator + Host B launch.
#
#   scripts/botopia-aaos-baseline.sh <out-dir>            # host checks + offline build/tests
#   scripts/botopia-aaos-baseline.sh <out-dir> --device   # also prepare the AVD, install, screenshot
#
# Offline on purpose: the build and both JVM suites run with --offline --rerun-tasks, so a pass
# proves Gradle needs no network for them. If it fails on "No cached version", run once without
# --offline to fill ~/.gradle, then re-run this. Not covered: Robolectric fetches its android-all
# jar outside Gradle (the cached ones are listed), and ensure-test-env.sh's plugin rebuild.
# ensure-test-env.sh starts the emulator with nohup; it still dies with the shell's tmux session, so
# run this from a session that stays open if the emulator is needed afterwards.
# Exit codes: 0 pass, 1 a check failed, 2 a check could not be run.

set -o pipefail
REPO=${0:a:h:h}
GP=$REPO/aaos-apps-gradle-project
OUT=${1:?usage: botopia-aaos-baseline.sh <out-dir> [--device]}
DEVICE=0; [[ ${2:-} == --device ]] && DEVICE=1
export AVD=${AVD:-AAOS_35_1408p_GoogleAPIs}
export ANDROID_HOME=${ANDROID_HOME:-$HOME/Library/Android/sdk}
export PATH=$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH
[[ -x ${JAVA_HOME:-}/bin/java && "$($JAVA_HOME/bin/java -version 2>&1)" == *'version "21'* ]] \
  || export JAVA_HOME=/opt/homebrew/opt/openjdk@21
[[ -x $JAVA_HOME/bin/java ]] || export JAVA_HOME=$(/usr/libexec/java_home -v 21 2>/dev/null)
mkdir -p $OUT
REPORT=$OUT/baseline.txt
rc=0
note() { print -r -- "$*" | tee -a $REPORT }
fail() { note "FAIL: $*"; rc=1 }

: > $REPORT
note "repo=$(git -C $REPO rev-parse HEAD) branch=$(git -C $REPO branch --show-current)"
note "dirty=$(git -C $REPO status --porcelain | wc -l | tr -d ' ')"
note "host=$(sw_vers -productVersion 2>/dev/null || uname -sr) $(uname -m) ram=$(( $(sysctl -n hw.memsize) / 1073741824 ))GiB"
note "disk_free=$(df -h /System/Volumes/Data 2>/dev/null | awk 'NR==2{print $4}')"
note "java=$($JAVA_HOME/bin/java -version 2>&1 | grep -m1 version)"
note "gradle_wrapper=$(sed -n 's/.*gradle-\(.*\)-all.zip/\1/p' $GP/gradle/wrapper/gradle-wrapper.properties)"
note "emulator=$(emulator -version 2>/dev/null | head -1)"
note "adb=$(adb version 2>/dev/null | head -1)"
for p in platforms/android-37.0 system-images/android-35-ext15/android-automotive/arm64-v8a; do
  [[ -d $ANDROID_HOME/$p ]] && note "sdk $p: present" || fail "sdk $p missing"
done
[[ -f $HOME/.android/avd/$AVD.avd/config.ini ]] && note "avd $AVD: present" \
  || fail "avd $AVD missing; create it as in docs/DEMO.md#fresh-aaos-host"
[[ $JAVA_HOME == *21* || "$($JAVA_HOME/bin/java -version 2>&1)" == *'"21'* ]] || fail "JDK 21 not found"

note "robolectric_cached=$(ls $HOME/.m2/repository/org/robolectric/android-all-instrumented 2>/dev/null | tr '\n' ' ')"

note "=== offline build + JVM suites ==="
rm -rf $GP/build/{a2ui-host-carui,a2ui-model}/test-results/testDebugUnitTest
( cd $GP && ./gradlew --offline --rerun-tasks --console=plain assembleDebug \
    :a2ui-host-carui:testDebugUnitTest :a2ui-model:testDebugUnitTest --continue ) \
  > $OUT/gradle.log 2>&1 || fail "offline gradle build/tests (see gradle.log)"
grep -m3 "No cached version" $OUT/gradle.log | sed 's/^/  /' | tee -a $REPORT
python3 - $GP >> $REPORT <<'PY' || rc=1
import glob, sys, xml.etree.ElementTree as ET
bad = 0
for m in ("a2ui-host-carui", "a2ui-model"):
    c = dict(suites=0, tests=0, failures=0, errors=0, skipped=0)
    for p in glob.glob(f"{sys.argv[1]}/build/{m}/test-results/testDebugUnitTest/*.xml"):
        r = ET.parse(p).getroot(); c["suites"] += 1
        for k in ("tests", "failures", "errors", "skipped"): c[k] += int(r.get(k))
    print(m, " ".join(f"{k}={v}" for k, v in c.items()))
    bad |= c["tests"] == 0 or c["failures"] + c["errors"] > 0
sys.exit(1 if bad else 0)
PY
tail -n 2 $REPORT

if (( DEVICE )); then
  note "=== device: $AVD ==="
  [[ -f $HOME/.android/avd/$AVD.avd/config.ini ]] || { note "result=FAIL (no AVD, device phase not run)"; exit $(( rc ? 1 : 2 )) }
  # 8 GiB host: a resident 3 GiB Gradle daemon and the 3 GiB AVD do not fit together.
  ( cd $GP && ./gradlew --stop ) > /dev/null 2>&1
  export GRADLE_OPTS="${GRADLE_OPTS:-} -Dorg.gradle.daemon=false"
  $REPO/scripts/ensure-test-env.sh --fix > $OUT/ensure-test-env.log 2>&1 \
    || fail "ensure-test-env.sh --fix (see ensure-test-env.log)"
  APK=$GP/build/a2ui-host-carui/outputs/apk/debug/a2ui-host-carui-debug.apk
  adb install -r -t $APK > $OUT/install.log 2>&1 || fail "install Host B"
  adb shell am start --user current -W -n art.dart.a2ui.carui/.A2uiCarUiActivity \
    > $OUT/launch.log 2>&1 || fail "launch Host B"
  grep -E "Status|TotalTime" $OUT/launch.log | tee -a $REPORT
  sleep 5
  note "build=$(adb shell getprop ro.build.fingerprint | tr -d '\r')"
  DISPLAY_ID=$(adb shell dumpsys SurfaceFlinger --display-id | awk '/^Display /{print $2; exit}')
  note "display_id=$DISPLAY_ID"
  # The product story's park -> drive -> park arc, on the existing AAOS UXR path (not the policy daemon).
  adb shell dumpsys activity activities | grep -m1 topResumedActivity | grep -q art.dart.a2ui.carui \
    && note "Host B is the top resumed activity" || fail "Host B is not in front"
  n=0
  for state in park drive park; do
    adb shell cmd car_service emulate-driving-state $state || fail "emulate-driving-state $state"
    sleep 5
    note "$state: $(adb shell dumpsys car_service --services CarDrivingStateService \
      | grep -m1 'Current Driving State' | tr -d '\r')"
    shot=$OUT/host-b-$state-$((++n)).png
    $REPO/scripts/capture-screenshot.sh $shot "$DISPLAY_ID" carui art.dart.a2ui.carui live \
      "cmd car_service emulate-driving-state $state" >> $REPORT 2>&1 || fail "screenshot $state"
  done
  adb shell pidof art.dart.a2ui.carui > /dev/null && note "Host B running" || fail "Host B not running"
fi

note "result=$([[ $rc == 0 ]] && print PASS || print FAIL)"
exit $rc
