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

Use the gateway Python environment; bind `META_API_KEY` for `live` only.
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

After the candidate is frozen, `replay` its recorded results into a separate
candidate directory and pass `--candidate "$EVIDENCE/candidate"` on `gallery`.
The columns pair by case ID, drive state and attempt kind; unmatched rows are
marked missing. Keep the baseline inputs and captures unchanged. Do not run
the sealed suite to fill the gallery before the candidate is frozen.
