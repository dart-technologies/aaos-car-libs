# BOTOPIA first integrated transaction (dart-aaos-m2)

Historical Winter Commute regression. The active submission is the [DICE release candidate](botopia/DICE-RELEASE-CANDIDATE.md).

Friday 8 PM checkpoint: AAOS Host B on the `dart-aaos-m2` emulator completing live `drive → admit`
and `invoke` transactions against the real `a2ui-qnx` policy daemon (`a2uid-linux`) with
`--admit-bind-state` and the separate operator-side `safety_signal_sim.py` (`--aaos-uxr`).

## Reproduce

```bash
# 1. Build a2uid-linux on dart-aaos-m2 (use a Python with PyYAML, e.g. /usr/local/bin/python3):
cd /Users/dartbot/repos/a2ui-qnx
cmake -S . -B build -DPython3_EXECUTABLE=/usr/local/bin/python3 && cmake --build build -j4 && ctest --test-dir build

# 2. Build Host B debug APK (stop Gradle daemon before running the emulator on this 8 GiB host):
cd /Users/dartbot/repos/aaos-car-libs/aaos-apps-gradle-project
JAVA_HOME=/opt/homebrew/opt/openjdk@21 ./gradlew --no-daemon --offline :a2ui-host-carui:assembleDebug

# 3. Prepare emulator in a persistent tmux session and install Host B:
scripts/ensure-test-env.sh --fix
adb install -r -t aaos-apps-gradle-project/build/a2ui-host-carui/outputs/apk/debug/a2ui-host-carui-debug.apk

# 4. Run the automated integrated transaction check:
python3 scripts/botopia-integrated-transaction.py ~/botopia-integrated-tx/run --a2ui-qnx /Users/dartbot/repos/a2ui-qnx
```

[`scripts/botopia-integrated-transaction.py`](../scripts/botopia-integrated-transaction.py) starts
`a2uid-linux --demo-tcp 8788 --admit-bind-state --verdict-log <out>/verdicts.jsonl` (without
`--demo-allow-client-snapshot`), wires `adb reverse tcp:8788 tcp:8788`, runs
`safety_signal_sim.py --aaos-uxr` on the separate `0600` signal socket, launches Host B with
`EXTRA_WINTER_COMMUTE=true`, and asserts both the Android UI hierarchy and the daemon's JSONL
verdict log at every step.

## Recorded on dart-aaos-m2, 2026-12-11

| | |
|---|---|
| `aaos-car-libs` `botopia` | `a9c704cc9d974759d5e0ea640993c53e349933f3` |
| `a2ui-qnx` `botopia` | `15b5f4888df482b38dbac35e105e78aeb558477b` |
| `a2ui-qnx` `ctest` | 30/30 passed on macOS arm64 (AppleClang 21) |
| Host B JVM tests | `:a2ui-host-carui:testDebugUnitTest` BUILD SUCCESSFUL offline |
| Emulator / driver display | `AAOS_35_1408p_GoogleAPIs` / display `4619827259835644672` |
| Verdict log | 248 JSONL transactions (`drive`, `admit`, `invoke`) |

| Step | Daemon verdict | Host B UI verified |
|---|---|---|
| 1. Untrusted startup (no signal) | `mask=511`, `source=never-delivered`, `apply=REFUSE`, `admit=allow` | `Winter commute` shown, `Preheat cabin` pruned, `Apply` disabled |
| 2. Park (`safety_signal_sim.py --aaos-uxr`) | `mask=0`, `source=delivered`, `option=ALLOW`, `apply=CONFIRM`, `admit=allow` | `Winter commute`, `Preheat cabin`, enabled `Apply` rendered |
| 3. CheckBox toggle | `invoke select` → `ALLOW` (`mask=0`) | Tap handled under live policy verdict |
| 4. Apply → Confirm | 2× `invoke applyWinterSetup` → `CONFIRM` (`mask=0`) | Confirmation dialog opened on tap and reauthorized on Confirm |
| 5. Drive mid-dialog | `mask=511`, `source=delivered`, `apply=REFUSE`, `admit=allow` | Open `Apply?` dialog dismissed, `Preheat cabin` pruned, `Apply` disabled, summary retained |
| 6. Repark | `mask=0`, `source=delivered`, `option=ALLOW`, `apply=CONFIRM` | `Preheat cabin` and enabled `Apply` restored |
| 7. Heartbeat silence (> 2 s `stale-ms`) | `mask=511`, `source=never-delivered`, `apply=REFUSE` | `Preheat cabin` pruned and `Apply` disabled even while AAOS local UXR stayed parked |
| 8. Service loss (`a2uid-linux` stopped) | — | `"Policy service unavailable"`, 0 rows, no fallback to local demo |
| 9. Recovery (`a2uid-linux` restarted + `park`) | `mask=0`, `source=delivered`, `option=ALLOW`, `apply=CONFIRM` | Parked rows restored after fresh `drive → admit` |
