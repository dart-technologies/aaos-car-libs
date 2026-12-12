#!/usr/bin/env python3
# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""DICE voice driver: speech in -> gateway /v1/dice -> Host B policy gate -> on-device TTS.

The host does the listening (the AAOS emulator rarely has a recognition service) and hands the
car one DICE_TURN broadcast: utterance, candidate proposal and reply. Host B swaps the proposal
into PolicyRenderGate and speaks the reply only after a2uid admits it, so a bad or slow answer
never reaches the screen.

  scripts/dice-voice.py prepare                # record the three beats' driver voice once
  scripts/dice-voice.py beat plan              # recorded voice + cached answer (the recording)
  scripts/dice-voice.py say "is there coffee on the way"   # typed audience prompt, live
  scripts/dice-voice.py listen                 # mic until you pause, speech-to-text, live
  scripts/dice-voice.py talk                   # stage loop: Enter=mic, 1-3=beats, text=prompt

Live answers need a realtime API key in the gateway's .env (or the worker tunnel,
scripts/demo-gateway-tunnel.sh); the beats need nothing. Speech-to-text uses ELEVENLABS_API_KEY
(scribe) or a local whisper.cpp (WHISPER_CPP_MODEL); `say` works with neither.
"""

from __future__ import annotations

import argparse
import base64
import concurrent.futures
import http.client
import json
import os
import pathlib
import re
import select
import shutil
import ssl
import subprocess
import sys
import threading
import time
import urllib.request
import uuid

ROOT = pathlib.Path(__file__).resolve().parents[1]
DATA = ROOT / "a2ui-automotive" / "botopia" / "dice-voice.json"
BRIDGES = ("One moment, I'm putting that together.", "Let me check that for you.",
           "Okay, give me a second.")
CLIPS = ROOT / "build" / "dice-voice"
# Host B's debug trust bundle: the worker CA after `demo-gateway-tunnel.sh ca`, plus this
# machine's own dev CA. Without a tunnel setup, the local CA alone.
CA_BUNDLE = ROOT / "a2ui-host-carui" / "src" / "debug" / "devca" / "res" / "raw" / "a2ui_dev_ca.pem"
LOCAL_CA = ROOT / "tools" / "a2ui-gateway" / "certs" / "dev-ca.pem"
CA = CA_BUNDLE if CA_BUNDLE.is_file() else LOCAL_CA
ACTION = "art.dart.a2ui.carui.action.DICE_TURN"
EXTRA = "art.dart.a2ui.carui.extra."
SCHEMA = "dice.voice.v1"
ENV_LINE = re.compile(r"^\s*(?:export\s+)?([A-Za-z_][A-Za-z0-9_]*)\s*=\s*(.*?)\s*$")  # as core.py
DRIVER_VOICE = "JBFqnCBsd6RMkjVDRZzb"  # ElevenLabs "George", the NYC demo's guest voice.
TTS_MODEL, STT_MODEL = "eleven_multilingual_v2", "scribe_v2"


class Failure(Exception):
    pass


def beats() -> dict[str, dict]:
    return {b["id"]: b for b in json.loads(DATA.read_text(encoding="utf-8"))["beats"]}


class Gateway:
    def __init__(self, host: str, port: int, token: str, cafile: pathlib.Path):
        context = ssl.create_default_context(cafile=str(cafile)) if cafile.is_file() else None
        if context is None:
            raise Failure(f"no dev CA at {cafile}: run tools/a2ui-gateway/gen-dev-ca.sh")
        self._conn = lambda: http.client.HTTPSConnection(host, port, context=context, timeout=15)
        self._token = token
        self._keep = None
        self._lock = threading.Lock()

    def warm(self) -> None:
        """Open the TLS connection ahead of the first turn: the handshake is not on the clock."""
        with self._lock:
            self._keep = self._conn()
            self._keep.request("GET", "/healthz")
            self._keep.getresponse().read()

    def turn(self, utterance: str, mode: str, restrictions: int, history: list[dict]) -> dict:
        body = json.dumps({"schema": SCHEMA, "turnId": uuid.uuid4().hex[:12],
                           "utterance": utterance, "mode": mode, "history": history[-4:],
                           "display": {"activeRestrictions": restrictions, "trustworthy": True}})
        headers = {"Authorization": f"Bearer {self._token}", "Content-Type": "application/json"}
        with self._lock:
            for attempt in (0, 1):
                conn = self._keep or self._conn()
                try:
                    conn.request("POST", "/v1/dice", body, headers)
                    reply = conn.getresponse()
                    payload = json.loads(reply.read())
                    self._keep = conn
                    if "speech" not in payload:
                        raise Failure(f"gateway {reply.status}: {payload.get('error', payload)}")
                    return payload
                except (OSError, http.client.HTTPException):
                    conn.close()
                    self._keep = None
                    if attempt:
                        raise
        raise Failure("unreachable")


def gateway_token(env: pathlib.Path = ROOT / ".env") -> str:
    """The token serve.py ends up with: the environment, else the last .env line, else default."""
    value = os.environ.get("A2UI_GATEWAY_TOKEN", "")
    if not value and env.is_file():
        for line in env.read_text(encoding="utf-8").splitlines():
            match = ENV_LINE.match(line)
            if match and match.group(1) == "A2UI_GATEWAY_TOKEN":
                value = match.group(2)
                if len(value) >= 2 and value[0] == value[-1] and value[0] in "'\"":
                    value = value[1:-1]
    return value or "a2ui-dev-local"


def b64(text: str) -> str:
    return base64.b64encode(text.encode("utf-8")).decode("ascii")


def deliver(utterance: str, reply: dict, serial: str | None) -> None:
    command = ["adb", *(["-s", serial] if serial else []), "shell", "am", "broadcast",
               "-a", ACTION, "--es", EXTRA + "UTTERANCE", b64(utterance),
               "--es", EXTRA + "SPEECH", b64(reply["speech"])]
    if "proposal" in reply:
        command += ["--es", EXTRA + "PROPOSAL",
                    b64(json.dumps(reply["proposal"], separators=(",", ":")))]
    subprocess.run(command, check=True, capture_output=True, timeout=10)


def player() -> list[str] | None:
    for name, args in (("afplay", []), ("ffplay", ["-nodisp", "-autoexit", "-loglevel", "quiet"]),
                       ("mpg123", ["-q"])):
        if shutil.which(name):
            return [name, *args]
    return None


def play(path: pathlib.Path) -> subprocess.Popen | None:
    command = player()
    return subprocess.Popen([*command, str(path)]) if command and path.is_file() else None


def multipart(fields: dict[str, str], file_path: pathlib.Path) -> tuple[bytes, str]:
    boundary = uuid.uuid4().hex
    parts = [f'--{boundary}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n'.encode()
             for k, v in fields.items()]
    parts.append(f'--{boundary}\r\nContent-Disposition: form-data; name="file"; '
                 f'filename="{file_path.name}"\r\nContent-Type: audio/wav\r\n\r\n'.encode()
                 + file_path.read_bytes() + b"\r\n")
    parts.append(f"--{boundary}--\r\n".encode())
    return b"".join(parts), f"multipart/form-data; boundary={boundary}"


def elevenlabs(path: str, body: bytes, content_type: str, timeout: float = 30) -> bytes:
    key = os.environ.get("ELEVENLABS_API_KEY")
    if not key:
        raise Failure("ELEVENLABS_API_KEY is not set")
    request = urllib.request.Request("https://api.elevenlabs.io" + path, data=body, method="POST",
                                     headers={"xi-api-key": key, "Content-Type": content_type})
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return response.read()


SILENCE = re.compile(r"silence_(start|end): (-?[0-9.]+(?:e[-+]?[0-9]+)?)")


def speech_ended(lines, min_speech: float = 0.3) -> bool:
    """True at the first pause after at least `min_speech` s of sound, from silencedetect lines.

    Shorter bursts (a click, a door) between silences are ignored, so they cannot end a turn.
    """
    sound_from = 0.0
    for line in lines:
        match = SILENCE.search(line)
        if not match:
            continue
        at = float(match.group(2))
        if match.group(1) == "end":
            sound_from = at
        elif at - sound_from >= min_speech:
            return True
    return False


def record(path: pathlib.Path, seconds: float, device: str, pause: float = 0.7) -> None:
    """Record 16 kHz mono WAV until the speaker pauses for `pause` s, Enter, or `seconds`."""
    if not shutil.which("ffmpeg"):
        raise Failure("listen needs ffmpeg on PATH")
    source = ["-f", "avfoundation", "-i", f":{device}"] if sys.platform == "darwin" else \
        ["-f", "pulse", "-i", device]
    proc = subprocess.Popen(["ffmpeg", "-hide_banner", "-nostats", "-loglevel", "info", "-y",
                             *source, "-t", str(seconds),
                             "-af", f"silencedetect=noise=-35dB:d={pause}",
                             "-ac", "1", "-ar", "16000", str(path)],
                            stdin=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
    print("listening… stops when you pause (or press Enter)", file=sys.stderr, flush=True)
    log: list[str] = []

    def lines():
        for line in proc.stderr:
            log.append(line)
            yield line

    endpoint = threading.Thread(target=lambda: speech_ended(lines()) and _stop(proc), daemon=True)
    endpoint.start()
    deadline = time.monotonic() + seconds + 5
    while proc.poll() is None and time.monotonic() < deadline:
        # Poll stdin rather than block on it, so an auto-stopped turn leaves no reader behind
        # to swallow the next line typed into `talk`.
        if sys.stdin.isatty() and select.select([sys.stdin], [], [], 0.05)[0]:
            sys.stdin.readline()
            _stop(proc)
        else:
            time.sleep(0.05)
    if proc.wait(timeout=5):
        raise Failure(f"ffmpeg could not record from {device!r}: {''.join(log[-3:]).strip()}")
    endpoint.join(timeout=1)


def _stop(proc: subprocess.Popen) -> None:
    if proc.poll() is None and proc.stdin:
        try:
            proc.stdin.write("q")
            proc.stdin.flush()
        except (BrokenPipeError, ValueError):
            pass


def transcribe(path: pathlib.Path) -> str:
    model = os.environ.get("WHISPER_CPP_MODEL")
    if not os.environ.get("ELEVENLABS_API_KEY") and model and shutil.which("whisper-cli"):
        done = subprocess.run(["whisper-cli", "-m", model, "-f", str(path), "-nt", "-np"],
                              check=True, capture_output=True, text=True, timeout=60)
        return " ".join(done.stdout.split())
    body, content_type = multipart({"model_id": STT_MODEL, "language_code": "en"}, path)
    return json.loads(elevenlabs("/v1/speech-to-text", body, content_type))["text"].strip()


def prepare(force: bool) -> None:
    """The driver's voice for each beat, once: ElevenLabs when keyed, else macOS `say`."""
    CLIPS.mkdir(parents=True, exist_ok=True)
    for beat in beats().values():
        target = CLIPS / f"{beat['id']}.mp3"
        if target.is_file() and not force:
            print(f"{beat['id']}: kept {target.relative_to(ROOT)}")
            continue
        if os.environ.get("ELEVENLABS_API_KEY"):
            body = json.dumps({"text": beat["utterance"], "model_id": TTS_MODEL}).encode()
            target.write_bytes(elevenlabs(f"/v1/text-to-speech/{DRIVER_VOICE}", body,
                                          "application/json", timeout=60))
        elif shutil.which("say") and shutil.which("ffmpeg"):
            aiff = target.with_suffix(".aiff")
            subprocess.run(["say", "-o", str(aiff), beat["utterance"]], check=True)
            subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-i", str(aiff), str(target)],
                           check=True)
            aiff.unlink()
        else:
            raise Failure("prepare needs ELEVENLABS_API_KEY, or macOS `say` with ffmpeg")
        print(f"{beat['id']}: wrote {target.relative_to(ROOT)}")


class Session:
    def __init__(self, args: argparse.Namespace):
        self.args = args
        self.gateway = Gateway(args.host, args.port, args.token, args.cacert)
        self.history: list[dict] = []
        self.bridged = 0
        try:
            self.gateway.warm()
        except OSError as error:
            raise Failure(f"gateway not reachable at {args.host}:{args.port} ({error}); start "
                          "tools/a2ui-gateway/serve.py or scripts/demo-gateway-tunnel.sh") from None

    def run(self, utterance: str, clip: pathlib.Path | None = None,
            capture_started: float | None = None, stt_started: float | None = None) -> dict:
        started = time.monotonic()
        # The request goes out as the clip starts: by the time the driver stops talking, the
        # answer is usually back, so the car can respond the moment the sentence ends.
        audio = play(clip) if clip and not self.args.no_audio else None
        answer = concurrent.futures.ThreadPoolExecutor(max_workers=1)
        pending = answer.submit(self._ask, utterance)
        answer.shutdown(wait=False)
        if audio:
            audio.wait()
        try:
            reply, answered = pending.result(timeout=self.args.bridge_after)
        except concurrent.futures.TimeoutError:
            # A live model takes seconds: say so at once (speech only, the screen stays) instead
            # of leaving the driver in silence. Recorded beats answer long before this fires.
            if not self.args.dry_run:
                deliver(utterance, {"speech": BRIDGES[self.bridged % len(BRIDGES)]},
                        self.args.serial)
            self.bridged += 1
            reply, answered = pending.result()
        if not self.args.dry_run:
            deliver(utterance, reply, self.args.serial)
        done = time.monotonic()
        if "proposal" in reply:
            self.history.append({"utterance": utterance, "speech": reply["speech"]})
        hero = next((c for c in reply.get("proposal", {}).get("components", [])
                     if c["id"] == "route-hero"), {})
        print(json.dumps({"heard": utterance, "source": reply.get("source", reply.get("error")),
                          "provider": reply.get("provider"), "beat": reply.get("beat"),
                          "speech": reply["speech"], "hero": hero.get("title"),
                          "sttMs": int((started - stt_started) * 1000) if stt_started is not None else None,
                          "endToEndMs": int((done - capture_started) * 1000)
                          if capture_started is not None else None,
                          "gatewayMs": reply.get("latencyMs"),
                          "roundTripMs": int((answered - started) * 1000),
                          "deliverMs": int((done - max(answered, started)) * 1000)},
                         ensure_ascii=False), flush=True)
        if self.args.json:
            print(json.dumps(reply, indent=2, ensure_ascii=False))
        return reply

    def _ask(self, utterance: str) -> tuple[dict, float]:
        reply = self.gateway.turn(utterance, self.args.mode, self.args.restrictions, self.history)
        return reply, time.monotonic()

    def beat(self, name: str) -> dict:
        table = beats()
        if name not in table:
            raise Failure(f"unknown beat {name!r}; one of {', '.join(table)}")
        clip = CLIPS / f"{name}.mp3"
        if not clip.is_file() and not self.args.no_audio:
            print(f"no clip for {name}: run `scripts/dice-voice.py prepare`", file=sys.stderr)
        return self.run(table[name]["utterance"], clip)

    def listen(self) -> dict | None:
        wav = CLIPS / "mic.wav"
        CLIPS.mkdir(parents=True, exist_ok=True)
        capture_started = time.monotonic()
        record(wav, self.args.max_seconds, self.args.mic_device, self.args.pause)
        stt_started = time.monotonic()
        heard = transcribe(wav)
        if not heard:
            print("heard nothing", file=sys.stderr)
            return None
        return self.run(heard, capture_started=capture_started, stt_started=stt_started)

    def talk(self) -> None:
        names = list(beats())
        print("Enter = talk · 1-3 = recorded beat · type a prompt · q = quit", file=sys.stderr)
        while True:
            line = input("dice> ").strip()
            try:
                if line in ("q", "quit", "exit"):
                    return
                if not line:
                    self.listen()
                elif line.isdigit() and 1 <= int(line) <= len(names):
                    self.beat(names[int(line) - 1])
                elif line == "reset":
                    self.history.clear()
                else:
                    self.run(line)
            except (Failure, OSError, subprocess.SubprocessError, ValueError) as error:
                print(f"error: {error}", file=sys.stderr)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=8787)
    parser.add_argument("--token", default=gateway_token())
    parser.add_argument("--cacert", type=pathlib.Path, default=CA)
    parser.add_argument("--serial", default=os.environ.get("ANDROID_SERIAL"))
    parser.add_argument("--mode", choices=("auto", "cached", "live"), default="auto",
                        help="auto: beats from cache, anything else live; cached: never call a "
                             "model; live: always call one")
    parser.add_argument("--restrictions", type=int, default=0,
                        help="UX restriction mask the model is told (511 = moving); a2uid "
                             "prunes by the car's own reading regardless")
    parser.add_argument("--dry-run", action="store_true", help="ask the gateway; skip adb")
    parser.add_argument("--no-audio", action="store_true", help="do not play the beat clips")
    parser.add_argument("--json", action="store_true", help="also print the full reply")
    parser.add_argument("--max-seconds", type=float, default=12)
    parser.add_argument("--bridge-after", type=float, default=0.4,
                        help="seconds without an answer before the car says a short holding line")
    parser.add_argument("--pause", type=float, default=0.7,
                        help="seconds of silence after speech that end a mic turn")
    parser.add_argument("--mic-device", default="default",
                        help="ffmpeg input: AVFoundation audio name or index on macOS, PulseAudio source on Linux")
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("prepare").add_argument("--force", action="store_true")
    commands.add_parser("beat").add_argument("name")
    commands.add_parser("say").add_argument("text", nargs="+")
    commands.add_parser("listen")
    commands.add_parser("talk")
    args = parser.parse_args(argv)
    try:
        if args.command == "prepare":
            prepare(args.force)
            return 0
        session = Session(args)
        if args.command == "beat":
            reply = session.beat(args.name)
        elif args.command == "say":
            reply = session.run(" ".join(args.text))
        elif args.command == "listen":
            reply = session.listen() or {}
        else:
            session.talk()
            return 0
        return 0 if "proposal" in reply else 1
    except (Failure, subprocess.CalledProcessError) as error:
        print(f"dice-voice: {error}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
