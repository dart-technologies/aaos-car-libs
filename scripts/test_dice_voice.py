#!/usr/bin/env python3
# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""python3 scripts/test_dice_voice.py: the host voice driver against an in-process gateway."""

from __future__ import annotations

import base64
import importlib.util
import json
import pathlib
import ssl
import sys
import tempfile
import threading
import unittest
from unittest import mock

ROOT = pathlib.Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools" / "a2ui-gateway"))
from a2ui_gateway import core, dice, server

spec = importlib.util.spec_from_file_location("dice_voice", ROOT / "scripts" / "dice-voice.py")
voice = importlib.util.module_from_spec(spec)
spec.loader.exec_module(voice)


class DriverTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        gw = core.Gateway(core.load_config(), {}, pathlib.Path(tmp.name),
                          which=lambda command: None)
        self.httpd = server.GatewayServer(gw, "tok", 0, dice=dice.Dice(gw))
        threading.Thread(target=self.httpd.serve_forever, daemon=True).start()
        self.addCleanup(self.httpd.server_close)
        self.addCleanup(self.httpd.shutdown)
        self.addCleanup(gw.close)

    def session(self, *argv):
        args = voice.main.__globals__["argparse"].Namespace(
            host="127.0.0.1", port=self.httpd.server_address[1], token="tok",
            cacert=pathlib.Path(__file__), serial="emulator-5554", mode="auto", restrictions=0,
            dry_run=False, no_audio=True, json=False, max_seconds=1, pause=0.7,
            bridge_after=0.05)
        plain = lambda host, port, context, timeout: voice.http.client.HTTPConnection(
            host, port, timeout=timeout)
        with mock.patch.object(voice.ssl, "create_default_context",
                               return_value=ssl.create_default_context()), \
                mock.patch.object(voice.http.client, "HTTPSConnection", plain):
            session = voice.Session(args)
        self.addCleanup(lambda: session.gateway._keep and session.gateway._keep.close())
        return session

    def test_beat_goes_to_the_car_as_one_base64_broadcast(self):
        session = self.session()
        with mock.patch.object(voice.subprocess, "run") as run:
            reply = session.beat("plan")
        self.assertEqual(reply["source"], "beat")
        command = run.call_args.args[0]
        self.assertEqual(command[:7], ["adb", "-s", "emulator-5554", "shell", "am", "broadcast",
                                       "-a"])
        extras = {command[i + 1].rsplit(".", 1)[1]: base64.b64decode(command[i + 2]).decode()
                  for i, part in enumerate(command) if part == "--es"}
        self.assertEqual(extras["SPEECH"], reply["speech"])
        self.assertEqual(json.loads(extras["PROPOSAL"]), reply["proposal"])
        self.assertTrue(extras["UTTERANCE"].startswith("Take me from Hudson Yards"))
        self.assertEqual(session.history[-1]["speech"], reply["speech"])

    def test_unanswerable_turn_still_speaks_but_sends_no_screen(self):
        session = self.session()
        with mock.patch.object(voice.subprocess, "run") as run:
            reply = session.run("is there coffee on the way")
        self.assertNotIn("proposal", reply)
        command = run.call_args.args[0]
        self.assertNotIn(voice.EXTRA + "PROPOSAL", command)
        self.assertEqual(session.history, [])

    def test_slow_answer_gets_a_holding_line_first_and_beats_do_not(self):
        session = self.session()
        slow = session.gateway.turn

        def late(*args):
            voice.time.sleep(0.2)
            return slow(*args)

        with mock.patch.object(voice.subprocess, "run") as run, \
                mock.patch.object(session.gateway, "turn", side_effect=late):
            reply = session.beat("plan")
        first, second = (c.args[0] for c in run.call_args_list)
        speech = lambda cmd: base64.b64decode(cmd[cmd.index(voice.EXTRA + "SPEECH") + 1]).decode()
        self.assertEqual(speech(first), voice.BRIDGES[0])
        self.assertNotIn(voice.EXTRA + "PROPOSAL", first)
        self.assertEqual(speech(second), reply["speech"])
        with mock.patch.object(voice.subprocess, "run") as run:
            session.beat("park")
        self.assertEqual(run.call_count, 1)

    def test_listen_transcribes_the_selected_device_and_delivers_the_cached_beat(self):
        session = self.session()
        session.args.mic_device = "Microsoft Teams Audio"
        heard = voice.beats()["plan"]["utterance"]
        with tempfile.TemporaryDirectory() as tmp, \
                mock.patch.object(voice, "CLIPS", pathlib.Path(tmp)), \
                mock.patch.object(voice, "record") as record, \
                mock.patch.object(voice, "transcribe", return_value=heard) as transcribe, \
                mock.patch.object(voice, "deliver") as deliver, \
                mock.patch("builtins.print") as show, \
                mock.patch.object(voice, "time") as clock:
            clock.monotonic.side_effect = [0, 7, 8, 8.25, 8.5]
            reply = session.listen()
        wav = pathlib.Path(tmp) / "mic.wav"
        record.assert_called_once_with(wav, 1, "Microsoft Teams Audio", 0.7)
        transcribe.assert_called_once_with(wav)
        deliver.assert_called_once_with(heard, reply, "emulator-5554")
        self.assertEqual(reply["source"], "beat")
        stats = json.loads(show.call_args.args[0])
        self.assertEqual(stats["sttMs"], 1000)
        self.assertEqual(stats["endToEndMs"], 8500)

    def test_mic_turn_ends_at_the_first_pause_after_speech(self):
        line = "[silencedetect @ 0x1] silence_{}: {}\n".format
        self.assertTrue(voice.speech_ended([line("start", 0), line("end", 1.2),
                                            line("start", 4.1)]))
        self.assertTrue(voice.speech_ended([line("start", 3.4)]))
        self.assertFalse(voice.speech_ended([line("start", 0), "size=12kB\n"]))
        self.assertFalse(voice.speech_ended([line("start", 0), line("end", 1.2)]))
        self.assertFalse(voice.speech_ended([line("start", "2.08333e-05")]))
        self.assertFalse(voice.speech_ended([line("start", 0), line("end", 1.2),
                                             line("start", 1.35)]))

    def test_token_resolves_like_the_gateway(self):
        with tempfile.TemporaryDirectory() as tmp, mock.patch.dict("os.environ", {}, clear=True):
            env = pathlib.Path(tmp) / ".env"
            self.assertEqual(voice.gateway_token(env), "a2ui-dev-local")
            env.write_text('A2UI_GATEWAY_TOKEN=first\nexport A2UI_GATEWAY_TOKEN="stage"\n')
            self.assertEqual(voice.gateway_token(env), "stage")
            env.write_text('A2UI_GATEWAY_TOKEN=first\nA2UI_GATEWAY_TOKEN=""\n')
            self.assertEqual(voice.gateway_token(env), "a2ui-dev-local")

    def test_unknown_beat_is_refused(self):
        with self.assertRaises(voice.Failure):
            self.session().beat("nope")


if __name__ == "__main__":
    unittest.main()
