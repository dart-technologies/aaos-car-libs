# DICE live voice

Speech in, a model composing tiles from the shared DICE catalog, the a2uid policy gate, speech
out. The three recorded beats are answered from bundled data with no model call. Any other
prompt, such as one from the audience, goes live through the same catalog and the same gate.
The tile catalog and Host B rendering are specified in [dice-tile-catalog.md](dice-tile-catalog.md).

```
mic ─▶ scripts/dice-voice.py ─▶ POST /v1/dice ─▶ beat │ cache │ live (Muse contributor)
          (STT on the host)        (gateway)            └─▶ {speech, proposal}  ≤ 4 KiB
                │
                └─ adb broadcast DICE_TURN ─▶ A2uiCarUiActivity.onDiceVoiceTurn
                                               └─▶ PolicyRenderGate ─▶ a2uid admit ─▶ render
                                                                        └─▶ TextToSpeech (after admit only)
```

## What the gateway guarantees

- The model fills a small answer schema (`hero`, `next`, `tiles`, `groups`, `checklist`,
  `buttons`, `speech`). The gateway writes every id and the `drive` proposal itself, so the model cannot
  choose ids, component types, styling, image URLs or wire fields.
- The ids are artwork keys: `route-hero` (direct-child `Text`, the only line shown while
  driving), `route-next` (parked-only detail), `tile-<kind>-<n>` (`Card`), `list-<kind>-<g>` (read-only `List`, up to 2) with
  `row-<kind>-<g>-<n>` (`Row`, up to 3 each), `check-<n>` (`CheckBox`) and `action-<n>` (`Button`).
  The kinds are route, dinner, coffee, store, parking, walk, checklist, charging, weather and info.
- Actions are limited to `navigate`, `open` and `select`, all Navigation-class in a2uid. An
  unknown action name would classify as Destructive. Host B keeps model-generated actions
  read-only, and every tap still needs a fresh invoke.
- Strings are clipped and the word "errand" is rewritten. The hero subtitle always says
  "preview" because the trip, ETA and garage are bundled sample data, not live traffic. If the
  proposal goes over 4 KiB, trailing blocks (a whole list with its rows) are dropped and the hero stays.
- Only a recorded beat may set `answer.chapter` (`route`, `arrival` or `charge`). It is passed
  as `chapter` inside the `drive` proposal, Host B expands it into its own chapter tree before
  admission, and the live model schema has no such field.
- A timeout, a refusal or no configured key returns `speech` without a `proposal`. The car
  says the line and keeps its current screen.

## Latency

| Path | Measured | How |
| --- | --- | --- |
| Recorded beat | 1 ms gateway, 1 ms round trip on a warm connection | Fuzzy match (≥ 0.82 after normalizing), so STT drift still hits. Beats are composed once at startup. The request goes out while the driver's clip is still playing. |
| Repeat prompt | Disk cache under `build/a2ui-gateway-cache/dice/` | The key is the exact prompt, its context and the provider:model that answered. |
| New prompt | Not measured yet (waiting on `META_API_KEY`) | `"live"` in `dice-voice.json`: Muse `muse-spark-1.3-contributor` at minimal effort, `maxTokens` ≤ 1200, a compact schema, a 10 s deadline (`--dice-deadline-ms`). If no answer arrives within 0.4 s (`--bridge-after`), the car says a holding line ("One moment, I'm putting that together.") and keeps its screen until the answer is admitted. |

To switch models, set the other provider's key and start the gateway with
`--dice-providers gemini` (or `claude`, `chatgpt`, `grok`). That races that provider's
realtime model from `providers.json`; several names race and the first valid answer wins.

The gateway now disables Nagle, which removed a 40 ms delayed-ACK stall from every kept-alive
response, including `/v1`. The driver opens its TLS connection before the first turn.

## Run it (Tuesday)

```bash
adb reverse tcp:8787 tcp:8787
tools/a2ui-gateway/serve.py                  # keys in .env; or scripts/demo-gateway-tunnel.sh
scripts/dice-voice.py prepare                # once: driver voice for the beats (ElevenLabs or macOS say)

# Recording: deterministic, no model call
scripts/dice-voice.py --mode cached beat plan
scripts/dice-voice.py --mode cached beat park
scripts/dice-voice.py --mode cached beat charge

# Live stage loop: Enter = push-to-talk, 1-3 = beats, or type an audience prompt
scripts/dice-voice.py talk
```

Speech-to-text uses ElevenLabs Scribe when `ELEVENLABS_API_KEY` is set. Otherwise it uses a local
whisper.cpp (`WHISPER_CPP_MODEL`, `whisper-cli` on PATH). `say "<text>"` needs neither. Pass
`--restrictions 511` when the car is moving, so the model keeps the spoken reply short. a2uid
prunes the screen from the car's own reading regardless.

### Offline English STT on dart-aaos-m2

```bash
brew install whisper.cpp ffmpeg openssl@3
mkdir -p "$HOME/repos/dice-stt/models"
export WHISPER_CPP_MODEL="$HOME/repos/dice-stt/models/ggml-base.en.bin"
curl -fL https://huggingface.co/ggerganov/whisper.cpp/resolve/main/ggml-base.en.bin \
  -o "$WHISPER_CPP_MODEL"
unset ELEVENLABS_API_KEY
scripts/dice-voice.py --mode cached listen
```

Run this from the repo with the gateway and Host B running. Allow microphone access if
macOS prompts. Speak a beat; the turn ends 0.7 s after you stop talking (`--pause`), or press Enter. `--mode cached` prevents model calls;
drop it when the gateway is configured for audience prompts.

For a fresh local gateway on macOS, generate its certificates with Homebrew OpenSSL
instead of `/usr/bin/openssl`: `PATH="$(brew --prefix openssl@3)/bin:$PATH" tools/a2ui-gateway/gen-dev-ca.sh`.
Python 3.13 and later reject the server certificate created by macOS LibreSSL because
it lacks an authority key identifier. To replace that local certificate, add `--force`,
restart the gateway and rebuild/reinstall debug Host B so it trusts the replacement CA.

For a Mac without a physical mic, use an installed loopback. The commands below use
Microsoft Teams Audio; BlackHole 2ch is another option if an administrator installs it
(`brew install --cask blackhole-2ch`). List the inputs and outputs separately because
AVFoundation input indices and AudioToolbox output indices are not interchangeable:

```bash
scripts/dice-voice.py prepare
ffmpeg -f avfoundation -list_devices true -i ""
ffmpeg -i build/dice-voice/plan.mp3 -f audiotoolbox -list_devices true -
```

Start the driver with `scripts/dice-voice.py --mode cached --mic-device "Microsoft Teams Audio" listen`.
Once it is listening, play the clip from a second terminal, substituting the output index
from the AudioToolbox list (2 on dart-aaos-m2):

```bash
ffmpeg -i build/dice-voice/plan.mp3 -ac 2 -ar 48000 \
  -f audiotoolbox -audio_device_index 2 -
```

The turn ends on the pause after playback. Repeat with `park.mp3` and `charge.mp3`.
The JSON output shows the transcript (`heard`), cache hit (`source: "beat"` and the beat ID),
and `sttMs` (local transcription time). `endToEndMs` includes capture and ends when the adb
broadcast returns; it does not measure the first rendered frame or spoken reply.

## Suggested next enhancements

1. A streaming reply. Start on-device TTS on the first sentence while the tiles are admitted.
2. Streaming STT (ElevenLabs realtime or on-device), so transcription finishes as the driver stops talking.
3. An ElevenLabs voice for the reply that matches the recorded driver voice. On-device TTS stays the fallback.
4. Pre-warm the live cache with likely audience prompts (coffee, charging, parking cost, weather) using `scripts/dice-voice.py --mode live say ...`.
5. An in-car mic button in Host B that calls the same `/v1/dice` path when the AAOS image has a recognition service.
