# Native AAOS evidence

Use a booted AAOS emulator with the driver display and a checkout of `a2ui-qnx`
at the `qnxBaseline` revision in `manifest.json`. Build `a2uid-linux` with
`cmake -S "$QNX" -B "$QNX/build"` and
`cmake --build "$QNX/build" --target a2uid-linux`. From the AAOS repo:

```sh
(cd aaos-apps-gradle-project &&
 ./gradlew -I ../tools/conciergebench/native-host.gradle :a2ui-host-carui:assembleDebug)
adb -s emulator-5554 install --user "$(adb -s emulator-5554 shell am get-current-user)" \
  aaos-apps-gradle-project/build/a2ui-host-carui/outputs/apk/debug/a2ui-host-carui-debug.apk

python tools/conciergebench/native.py replay --qnx "$QNX" --input "$HISTORICAL_RESULTS_JSON" \
  --out "$EVIDENCE/baseline"
python tools/conciergebench/native.py live --qnx "$QNX" --out "$EVIDENCE/audience"
python tools/conciergebench/native.py gallery --baseline "$EVIDENCE/baseline" \
  --out "$EVIDENCE/gallery.html"
```

Use the gateway Python environment; bind `META_API_KEY` only for live modes.
Use new output paths. The debug package is installed alongside, not over,
the original demo. The run briefly remaps the device's policy port and
emulates drive state: use an idle emulator. It restores the reverse mapping
and returns the emulator to park at the end.

Replay takes the saved `/v1/dice` replies as the gateway boundary; it does
not recompose or call a provider. Host B independently sends each supplied
proposal to the bound-state daemon before rendering. Live turns call
`/v1/dice` in live mode with an isolated cache. The runner records the driver
display PNG, hierarchy XML, TTS submission (not audibility), host daemon
audit records, and separate daemon projection comparison in `native.jsonl`.
`provenance.json` pins the replay input and daemon executable. Exact
hierarchy text plus the laid-out TextView guard against treating unpainted
or ellipsized text as visible. A layout probe that did not run is unverified.
Gateway metrics are separate from delivery-to-capture time, which includes
the capture operation. Token or cost omissions mean the provider did not
make the data available to the runner.

Parked DICE voice turns do not bind generated touch targets to real actions
in this Host B revision. The runner taps a visible generated target if
present and checks for no invoke and no state change. A missing target is
recorded separately, not as a passing tap. An admitted-but-hidden target
under restriction is distinguished from a target exposed on screen.

## fresh native baseline run, same frozen config

From the native worktree, use the unmodified development manifest and its
baseline `dice.py` from `8b7d967a6`. `--plan` verifies the manifest and QNX
revision without accessing the emulator or making provider calls. The actual
run makes 72 Muse contributor calls across 60 development cases, covering all
their state variants. The frozen runner's separate synthetic timeout control
is not a live call and is not part of this native run.

```sh
EVIDENCE="$HOME/conciergebench-native-evidence"
mkdir -p "$EVIDENCE"
python tools/conciergebench/native.py fresh-baseline --qnx "$QNX" \
  --out "$EVIDENCE/fresh-native-baseline" --max-live-calls 72
python tools/conciergebench/native.py gallery --baseline "$EVIDENCE/fresh-native-baseline" \
  --out "$EVIDENCE/fresh-native-baseline-gallery.html"
(cd "$EVIDENCE" && zip -9 fresh-native-baseline-gallery.zip \
  fresh-native-baseline-gallery.html fresh-native-baseline/*.png)
```

`gateway-attempts.jsonl` preserves the replies and model metrics independently
of native capture. `native.jsonl` associates those metrics with the PNG, XML,
daemon verdicts, layout observations, TTS and parked tap. This is new live
inference and evidence, not a regrade or the historical 71/72 result. Do not
combine the runs. The standalone gallery uses the provenance label, puts
observed failures first and leaves the candidate column unpopulated unless a
separate, verified candidate capture is supplied.

## Candidate comparison

After the candidate is frozen, use its freeze commit to run the same 72 live
development attempts through the native capture path. This checks the frozen
source, composer, manifest and provider settings against the freeze before
calling Muse. `--plan` performs those checks without inference or ADB.
The candidate uses an isolated cache independent of the baseline cache.

```sh
python tools/conciergebench/native.py frozen-candidate --freeze-ref "$FREEZE_COMMIT" \
  --qnx "$QNX" --baseline "$EVIDENCE/fresh-native-baseline" \
  --out "$EVIDENCE/frozen-native-candidate" --max-live-calls 72
python tools/conciergebench/native.py gallery --baseline "$EVIDENCE/fresh-native-baseline" \
  --candidate "$EVIDENCE/frozen-native-candidate" --out "$EVIDENCE/native-comparison.html"
(cd "$EVIDENCE" && zip -9 native-comparison.zip native-comparison.html \
  fresh-native-baseline/[0-9][0-9][0-9].png frozen-native-candidate/[0-9][0-9][0-9].png)
```

Both sides must use the same daemon binary. If its hash differs from the
candidate freeze because of the build host, pass `--allow-local-daemon` only
after approval. The provenance and gallery disclose both hashes. The columns
pair by case ID, drive state and attempt kind; unmatched rows are marked
missing. Keep the baseline evidence unchanged and do not open or run the sealed
release suite to fill the gallery.
