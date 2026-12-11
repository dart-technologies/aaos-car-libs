# BOTOPIA AAOS baseline (dart-aaos-m2)

Critical-path step 1 for the AAOS Outpost: a reproducible, offline build and emulator baseline that
the BOTOPIA work is measured against. Nothing here changes product code.

## Git baseline

| | |
|---|---|
| Branch | `botopia`, identical to `main` at the time of recording |
| Baseline commit | `22a13c3e8e7a2b0631485a11776ef19570ceaaef` (ci: bump the minor-patch group with 2 updates (#90)) |
| Pre-existing Dart functionality | everything in that commit: `a2ui-model` (protocol model, restriction/action policy, agent client, `TrustedActionRegistry`), Host A, Host B, fail-closed per-display `CarUxRestrictionsUtil`, conformance cases, dev gateway, `scripts/` gate |

BOTOPIA contributions are recorded against that commit; anything not in it is new.

## Reproduce

```bash
# Once per Outpost: JDK 21, SDK 37, the canonical AVD (docs/DEMO.md#fresh-aaos-host).
# Use the SDK's own avdmanager: Homebrew's cannot see the SDK system images.
$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager create avd -n AAOS_35_1408p_GoogleAPIs ...
# Fill the Gradle cache once (online), after any dependency change:
(cd aaos-apps-gradle-project && ./gradlew assembleDebug :a2ui-host-carui:testDebugUnitTest :a2ui-model:testDebugUnitTest)
# The baseline, offline, from a tmux session that stays open:
scripts/botopia-aaos-baseline.sh ~/botopia-baseline/run --device
```

[`scripts/botopia-aaos-baseline.sh`](../scripts/botopia-aaos-baseline.sh) records the toolchain,
builds every module and runs the Host B and `a2ui-model` JVM suites with `--offline --rerun-tasks`
(Robolectric's own jar fetch and the device phase's plugin rebuild are outside `--offline`), then (with
`--device`) runs `ensure-test-env.sh --fix` (plugin swap, en-US, no animations), installs and starts
Host B, and captures the driver display at park → drive → park through
`cmd car_service emulate-driving-state`. Exit 0 pass, 1 fail, 2 could not run.

## Recorded on dart-aaos-m2, 2026-12-11

| | |
|---|---|
| Host | macOS 27.2.1, Apple M2, 8 GiB RAM, about 7 GiB disk free |
| JDK | OpenJDK 21.0.13 (Homebrew `openjdk@21`); `~/.zshenv` pins JDK 17, so the script selects 21 |
| Gradle / AGP | 9.9.1 wrapper / 9.5.1 |
| SDK | `platforms;android-37.0`, `system-images;android-35-ext15;android-automotive;arm64-v8a`, emulator 37.1.11.0 |
| AVD | `AAOS_35_1408p_GoogleAPIs` per DEMO.md, except `hw.gpu.mode=swiftshader_indirect`: this Mac does not use `-gpu host` |
| Image | `google/sdk_gcar_arm64/emulator_car64_arm64:15/AAI5.260516.001.A6/16618942:userdebug/test-keys` |
| Driver display | `4619827259835644672` (matches the reference AVD) |

| Check | Result |
|---|---|
| `assembleDebug`, offline, `--rerun-tasks` | BUILD SUCCESSFUL, 509 tasks executed, 1 min 8 s |
| `:a2ui-host-carui:testDebugUnitTest` | 21 suites, 173 tests, 0 failures, 0 errors |
| `:a2ui-model:testDebugUnitTest` | 21 suites, 299 tests, 0 failures, 0 errors |
| Proxy plugin | byte-identical to `:plugin:assembleDebug` (`ensure-test-env.sh`) |
| Host B launch | `Status: ok`, top resumed activity on the driver display |
| park → drive → park (existing UXR path) | Driving State 0 → 2 → 0; Host B lists 9 → 4 → 9 rows; drive drops Trailer/Search and greys the refused Buy action |

The Robolectric `android-all-instrumented:16-robolectric-13921718-i7` jar the cloud run could not
fetch (HTTP 429) is cached in `~/.m2`, so the Host B Activity suites run offline here.

## Findings

- The first offline build failed: the Gradle cache lacked `androidx.car.app:app:1.7.0`,
  `androidx.media3:*:1.11.0` and others. One online build filled it; re-check after any bump.
- The canonical AVD did not exist (only an older `AAOS_35`, 1080×600, no secondary displays).
- The emulator started by `ensure-test-env.sh` exits when the tmux server that ran it exits.
- After a manual emulator relaunch Host B was no longer installed while the swapped plugin was;
  the script always reinstalls Host B after preparing the device.
- This is the existing AAOS UXR path only. The policy-daemon `drive → admit` transaction is step 3–4.
