#!/usr/bin/env python3
# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Offline DICE voice tests: python3 -m unittest discover -s tools/a2ui-gateway -p 'test_*.py'"""

from __future__ import annotations

import copy
import http.client
import json
import pathlib
import sys
import tempfile
import threading
import time
import unittest

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))

from a2ui_gateway import adapters, contract, core, dice, server

KEY = "test-key-not-a-vendor-credential"
DATA = dice.load_data()
DINNER = DATA["beats"][0]
LIVE = {"speech": "There's a coffee spot on the way, it adds about 3 minutes errand-free.",
        "hero": {"title": "Queens Center · 38 min", "subtitle": "Coffee on the way"},
        "next": "Coffee adds 3 min",
        "tiles": [{"kind": "coffee", "title": "Coffee", "subtitle": "Astoria · 3 min", "action": "select"},
                  {"kind": "route", "title": "Direct", "subtitle": "35 min", "action": "navigate"}],
        "checklist": [], "buttons": [{"title": "Add coffee", "action": "select"}]}


def request(utterance, mode="auto", restrictions=0, history=None):
    return {"schema": dice.SCHEMA, "turnId": "t1", "utterance": utterance, "mode": mode,
            "display": {"activeRestrictions": restrictions, "trustworthy": True},
            "history": history or []}


class Vendor:
    def __init__(self, answers=None, delays=None, errors=None):
        self.answers, self.delays, self.errors = answers or {}, delays or {}, errors or {}
        self.calls = []

    def __call__(self, adapter, base_url, model, effort, max_tokens, key, system, user, schema,
                 timeout_s, vendor_fallback=False):
        self.calls.append({"adapter": adapter, "model": model, "max_tokens": max_tokens,
                           "system": system, "user": user, "schema": schema})
        time.sleep(self.delays.get(adapter, 0))
        if adapter in self.errors:
            raise self.errors[adapter]
        return adapters.Completion(json.dumps(self.answers.get(adapter, LIVE)), model)


class DiceCase(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.cache = pathlib.Path(tmp.name)

    def dice(self, vendor, env=None, offline=False, providers=None, deadline_ms=2000):
        gw = core.Gateway(core.load_config(), {"ANTHROPIC_API_KEY": KEY} if env is None else env,
                          self.cache, offline, complete=vendor, which=lambda command: None)
        voice = dice.Dice(gw, providers=providers or list(contract.PROVIDERS),
                          deadline_ms=deadline_ms)
        self.addCleanup(gw.close)
        self.addCleanup(voice.close)
        return voice


class ComposeTest(unittest.TestCase):
    def test_schema_uses_only_portable_keywords(self):
        def walk(node):
            if isinstance(node, dict):
                self.assertLessEqual(set(node) - {"properties"}, contract.PORTABLE_KEYWORDS)
                if node.get("type") == "object":
                    self.assertIs(node["additionalProperties"], False)
                    self.assertEqual(set(node["required"]), set(node["properties"]))
                for key, child in node.items():
                    walk(child) if key != "properties" else [walk(v) for v in child.values()]
        walk(dice.ANSWER_SCHEMA)

    def test_beats_compose_to_catalog_proposals(self):
        for beat in DATA["beats"]:
            answer = {k: v for k, v in beat["answer"].items() if k != "chapter"}
            speech, proposal = dice.compose({"speech": beat["speech"], **answer},
                                            beat["answer"]["chapter"])
            self.assertEqual(proposal["chapter"], beat["answer"]["chapter"])
            self.assertEqual(speech, beat["speech"])
            self.assertLessEqual(len(contract.compact(proposal)), dice.MAX_PROPOSAL_BYTES)
            comps = proposal["components"]
            self.assertEqual(comps[0]["component"], "Column")
            self.assertEqual(comps[0]["children"], [c["id"] for c in comps[1:]])
            self.assertEqual(comps[1]["id"], "route-hero")
            self.assertEqual(comps[1]["component"], "Text")
            self.assertIn("preview", comps[1]["subtitle"].lower())
            for c in comps[1:]:
                self.assertIn(c["component"], {"Text", "Card", "CheckBox", "Button"})
                self.assertIn(c.get("action", ""), dice.ACTIONS)
                self.assertNotIn("errand", (c["title"] + c.get("subtitle", "")).lower())
        self.assertEqual([b["answer"]["chapter"] for b in DATA["beats"]],
                         ["route", "arrival", "charge"])

    def test_model_cannot_name_ids_actions_or_the_word(self):
        sneaky = copy.deepcopy(LIVE)
        sneaky["tiles"][0]["action"] = "purchase"
        with self.assertRaises(dice.DiceError):
            dice.compose(sneaky)
        sneaky = copy.deepcopy(LIVE)
        sneaky["tiles"][0]["id"] = "root"
        with self.assertRaises(dice.DiceError):
            dice.compose(sneaky)
        speech, proposal = dice.compose(dict(LIVE, hero={"title": "Errands", "subtitle": "x"}))
        shown = [speech] + [c.get(k, "") for c in proposal["components"] for k in ("title", "subtitle")]
        self.assertNotIn("errand", " ".join(shown).lower())

    def test_oversized_answers_are_clipped_under_4k(self):
        big = copy.deepcopy(LIVE)
        big["tiles"] = [{"kind": "info", "title": "T" * 500, "subtitle": "S" * 500, "action": ""}] * 9
        big["checklist"] = [{"title": "C" * 500}] * 9
        _, proposal = dice.compose(big)
        self.assertLessEqual(len(contract.compact(proposal)), dice.MAX_PROPOSAL_BYTES)
        self.assertLessEqual(sum(c["component"] == "Card" for c in proposal["components"]), dice.MAX_TILES)

    def test_composer_clips_at_a_word_boundary_with_an_ellipsis(self):
        _, proposal = dice.compose({
            **LIVE, "hero": {"title": "Terminal 4 pickup from the Cell Phone Lot entrance", "subtitle": ""}})
        self.assertEqual(proposal["components"][1]["title"], "Terminal 4 pickup from the Cell Phone…")

    def test_composer_drops_overlong_qualified_text_instead_of_changing_meaning(self):
        for subtitle in (
                "Preview only; pass says T4, old T5 outdated, no live confirmation",
                "The Terminal 4 garage is no longer open and not available in this preview",
                "Free charging at Hudson Plaza all day, but I cannot confirm that today",
                "Hudson Plaza charging is free for drivers after six. Terms apply only to guests."):
            with self.subTest(subtitle=subtitle):
                _, proposal = dice.compose({**LIVE, "hero": {**LIVE["hero"], "subtitle": subtitle}})
                self.assertEqual(proposal["components"][1]["subtitle"], "Preview")
        _, proposal = dice.compose({
            **LIVE, "hero": {**LIVE["hero"], "subtitle": "Not available in this preview"}})
        self.assertEqual(proposal["components"][1]["subtitle"], "Not available in this preview")

    def test_word_boundary_clipping_preserves_the_utf8_proposal_cap(self):
        words = "停車場 " * 20
        big = {**LIVE, "tiles": [
            {"kind": "info", "title": words, "subtitle": words, "action": ""}] * dice.MAX_TILES,
            "groups": [{"kind": "route", "title": words, "rows": [
                {"title": words, "subtitle": words}] * dice.MAX_ROWS}] * dice.MAX_GROUPS,
            "checklist": [{"title": words}] * dice.MAX_CHECKS,
            "buttons": [{"title": words, "action": "open"}] * dice.MAX_BUTTONS}
        _, proposal = dice.compose(big)
        self.assertLessEqual(len(contract.compact(proposal)), dice.MAX_PROPOSAL_BYTES)
        self.assertNotIn("action-2", proposal["components"][0]["children"])

    def test_groups_become_read_only_lists_that_trim_whole(self):
        grouped = dict(LIVE, groups=[
            {"kind": "charging", "title": "Chargers", "rows": [
                {"title": f"Charger {n}", "subtitle": f"{n} min"} for n in range(1, 6)]},
            {"kind": "charging", "title": "More", "rows": [{"title": "Fast", "subtitle": "9 min"}]},
            {"kind": "coffee", "title": "Dropped", "rows": [{"title": "x", "subtitle": "y"}]}])
        _, proposal = dice.compose(grouped)
        comps = {c["id"]: c for c in proposal["components"]}
        self.assertEqual(comps["list-charging-1"]["children"],
                         ["row-charging-1-1", "row-charging-1-2", "row-charging-1-3"])
        self.assertEqual(comps["list-charging-2"]["children"], ["row-charging-2-1"])
        self.assertNotIn("list-coffee-1", comps)
        self.assertNotIn("row-charging-1-4", comps)
        self.assertNotIn("action", comps["list-charging-1"])
        self.assertIn("list-charging-1", comps["root"]["children"])
        self.assertNotIn("row-charging-1-1", comps["root"]["children"])
        self.assertNotIn("chapter", proposal)
        big = dict(grouped, groups=[{"kind": "info", "title": "G" * 500, "rows": [
            {"title": "T" * 500, "subtitle": "S" * 500}] * 3}] * 2,
            tiles=[{"kind": "info", "title": "T" * 500, "subtitle": "S" * 500, "action": ""}] * 6)
        _, clipped = dice.compose(big)
        self.assertLessEqual(len(contract.compact(clipped)), dice.MAX_PROPOSAL_BYTES)
        ids = {c["id"] for c in clipped["components"]}
        for c in clipped["components"]:
            for child in c.get("children", []):
                self.assertIn(child, ids)

    def test_only_recorded_beats_name_a_chapter(self):
        _, proposal = dice.compose(LIVE, "charge")
        self.assertEqual((proposal["chapter"], proposal["surfaceId"]), ("charge", "dice-errand"))
        with self.assertRaises(dice.DiceError):
            dice.compose(LIVE, "checkout")
        with self.assertRaises(dice.DiceError):
            dice.compose(dict(LIVE, chapter="route"))
        self.assertNotIn("chapter", dice.ANSWER_SCHEMA["properties"])
        data = copy.deepcopy(DATA)
        data["beats"][0]["answer"]["chapter"] = "charge"
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        gw = core.Gateway(core.load_config(), {}, pathlib.Path(tmp.name), True,
                          complete=Vendor(), which=lambda command: None)
        self.addCleanup(gw.close)
        voice = dice.Dice(gw, data)
        self.addCleanup(voice.close)
        status, body = voice.handle(request(DINNER["utterance"]))
        self.assertEqual((status, body["source"], body["proposal"]["chapter"]), (200, "beat", "charge"))


class TurnTest(DiceCase):
    def test_muse_prompt_requests_a_spoken_answer_not_a_screen_reference(self):
        vendor = Vendor()
        voice = self.dice(vendor, env={"META_API_KEY": KEY})
        status, _ = voice.handle(request("Which entrance should I use?", mode="live"))
        self.assertEqual(status, 200)
        prompt = vendor.calls[0]["system"]
        self.assertIn("Speak the essential answer", prompt)
        self.assertIn("named entrance", prompt)
        self.assertIn("read the tiles aloud verbatim", prompt)

    def test_muse_prompt_keeps_the_requested_subject_when_facts_are_missing(self):
        vendor = Vendor()
        voice = self.dice(vendor, env={"META_API_KEY": KEY})
        status, _ = voice.handle(request("Does Maple Corner have a nut-free menu?", mode="live",
                                         restrictions=511))
        self.assertEqual(status, 200)
        prompt = vendor.calls[0]
        self.assertIn("put the subject and the limitation in the hero", prompt["system"])
        self.assertIn("fact is unknown", prompt["system"])
        self.assertIn("Maple Corner", prompt["user"])

    def test_recorded_beats_answer_without_a_model_even_with_stt_drift(self):
        vendor = Vendor()
        voice = self.dice(vendor, env={})
        for said in (DINNER["utterance"],
                     "take me from hudson yards to queens center is court square diner worth a stop"):
            status, body = voice.handle(request(said))
            self.assertEqual((status, body["source"], body["beat"]), (200, "beat", "plan"))
            self.assertEqual(body["speech"], DINNER["speech"])
            self.assertLess(body["latencyMs"], 200)
        self.assertEqual(vendor.calls, [])

    def test_a_swapped_place_is_a_new_question_not_the_beat(self):
        park = next(b for b in dice.load_data()["beats"] if b["id"] == "park")
        self.assertEqual(dice.match_beat(dice.load_data(), park["utterance"])["id"], "park")
        self.assertEqual(dice.match_beat(dice.load_data(), park["utterance"].replace("\u2019", "'"))["id"],
                         "park")
        spelled_out = park["utterance"].replace("We\u2019re", "Umm, we are").replace("Show", "uhh show")
        self.assertEqual(dice.match_beat(dice.load_data(), spelled_out)["id"], "park")
        swapped = park["utterance"].replace("Samsung", "Apple")
        self.assertIsNone(dice.match_beat(dice.load_data(), swapped))

    def test_audience_prompt_goes_live_then_hits_cache(self):
        vendor = Vendor()
        voice = self.dice(vendor)
        status, body = voice.handle(request("Is there a good coffee stop on the way?"))
        self.assertEqual((status, body["source"], body["provider"]), (200, "live", "claude"))
        self.assertEqual(body["proposal"]["components"][1]["title"], "Queens Center · 38 min")
        self.assertNotIn("errand", body["speech"].lower())
        call = vendor.calls[0]
        self.assertLessEqual(call["max_tokens"], dice.LIVE_MAX_TOKENS)
        self.assertIn("claude-haiku", call["model"])
        self.assertIn("Queens Center", call["user"])
        status, again = voice.handle(request("Is there a good coffee stop on the way?"))
        self.assertEqual(again["source"], "cache")
        self.assertEqual(len(vendor.calls), 1)

    def test_live_turns_default_to_the_dice_model_and_switch_by_provider(self):
        env = {"META_API_KEY": KEY, "GEMINI_API_KEY": KEY}
        vendor = Vendor()
        gw = core.Gateway(core.load_config(), env, self.cache, complete=vendor,
                          which=lambda command: None)
        self.addCleanup(gw.close)
        muse = dice.Dice(gw)
        self.addCleanup(muse.close)
        self.assertEqual((muse.live_providers(), muse.deadline_ms), (["muse"], 10000))
        status, body = muse.handle(request("Where can I charge?"))
        self.assertEqual((status, body["provider"]), (200, "muse"))
        self.assertEqual([c["model"] for c in vendor.calls], ["muse-spark-1.3-contributor"])
        gemini = dice.Dice(gw, providers=["gemini"])
        self.addCleanup(gemini.close)
        status, body = gemini.handle(request("Where can I charge?"))
        self.assertEqual((status, body["source"], body["provider"]), (200, "live", "gemini"))
        self.assertEqual(vendor.calls[-1]["model"],
                         gw.model("gemini", "realtime_low_latency"))

    def test_primed_answers_replay_offline_without_the_key(self):
        primed = core.Gateway(core.load_config(), {"META_API_KEY": KEY}, self.cache,
                              complete=Vendor(), which=lambda command: None)
        self.addCleanup(primed.close)
        voice = dice.Dice(primed)
        self.addCleanup(voice.close)
        self.assertEqual(voice.handle(request("Where can I charge?"))[1]["source"], "live")
        offline = core.Gateway(core.load_config(), {}, self.cache, True,
                               complete=Vendor(), which=lambda command: None)
        self.addCleanup(offline.close)
        replay = dice.Dice(offline)
        self.addCleanup(replay.close)
        status, body = replay.handle(request("Where can I charge?"))
        self.assertEqual((status, body["source"], body["model"]),
                         (200, "cache", "muse-spark-1.3-contributor"))

    def test_race_takes_the_first_valid_answer(self):
        vendor = Vendor(delays={"anthropic_messages": 0.5},
                        errors={"openai_responses": adapters.AdapterError("upstream", "x")})
        voice = self.dice(vendor, env={"ANTHROPIC_API_KEY": KEY, "OPENAI_API_KEY": KEY,
                                       "GEMINI_API_KEY": KEY})
        status, body = voice.handle(request("Where can I charge?"))
        self.assertEqual((status, body["provider"]), (200, "gemini"))
        self.assertLess(body["latencyMs"], 450)

    def test_provider_timeout_uses_the_timeout_fallback(self):
        vendor = Vendor(errors={"anthropic_messages": adapters.AdapterError("timeout")})
        voice = self.dice(vendor)
        status, body = voice.handle(request("Anything nearby?", mode="live"))
        self.assertEqual((status, body["error"], body["detail"]),
                         (504, "timeout", "provider_timeout"))
        self.assertIn("too long", body["speech"])
        self.assertNotIn("proposal", body)

    def test_deadline_and_failures_answer_with_speech_not_a_screen(self):
        voice = self.dice(Vendor(delays={"anthropic_messages": 1}), deadline_ms=100)
        status, body = voice.handle(request("Anything fun near Queens Center?"))
        self.assertEqual((status, body["error"]), (504, "timeout"))
        self.assertNotIn("proposal", body)
        self.assertTrue(body["speech"])
        bad = self.dice(Vendor(answers={"anthropic_messages": {"speech": "x"}}))
        self.assertEqual(bad.handle(request("hmm what about lunch"))[0], 502)
        status, body = self.dice(Vendor(), env={}).handle(request("Where can I charge?"))
        self.assertEqual((status, body["error"]), (503, "provider_unconfigured"))
        status, body = self.dice(Vendor(), offline=True).handle(request("Where can I charge?"))
        self.assertEqual(body["error"], "cache_miss")

    def test_modes_and_bad_requests(self):
        vendor = Vendor()
        voice = self.dice(vendor)
        self.assertEqual(voice.handle(request(DINNER["utterance"], mode="live"))[1]["source"],
                         "live")
        self.assertEqual(voice.handle(request("coffee?", mode="cached"))[1]["error"],
                         "cache_miss")
        for bad in ({}, request(""), request("x" * 401), dict(request("x"), mode="fast"),
                    dict(request("x"), history="no")):
            self.assertEqual(voice.handle(bad)[0], 400)

    def test_moving_and_history_reach_the_prompt(self):
        vendor = Vendor()
        voice = self.dice(vendor)
        voice.handle(request("and after that?", restrictions=511,
                             history=[{"utterance": "go to Queens Center", "speech": "On it."}]))
        self.assertIn("moving", vendor.calls[0]["user"])
        self.assertIn("Use only the hero on screen and keep speech to 15 words or fewer.",
                      vendor.calls[0]["user"].splitlines())
        self.assertIn("go to Queens Center", vendor.calls[0]["user"])

    def test_untrusted_or_missing_state_uses_moving_limits(self):
        vendor = Vendor()
        voice = self.dice(vendor)
        for display in ({"activeRestrictions": 0, "trustworthy": False},
                        {"activeRestrictions": 511, "trustworthy": False},
                        {"trustworthy": True}, {}):
            with self.subTest(display=display):
                turn = dict(request("What is next?", mode="live"), display=display)
                self.assertEqual(voice.handle(turn)[0], 200)
                prompt = vendor.calls[-1]["user"]
                self.assertIn("Vehicle: state unknown. Apply moving-state limits.", prompt)
                self.assertIn("only the hero on screen and keep speech to 15 words or fewer", prompt)
                self.assertNotIn("Vehicle: parked.", prompt)


class ServerTest(DiceCase):
    def test_http_route_and_auth(self):
        gw = core.Gateway(core.load_config(), {}, self.cache, complete=Vendor(),
                          which=lambda command: None)
        voice = dice.Dice(gw)
        httpd = server.GatewayServer(gw, "tok", 0, dice=voice)
        threading.Thread(target=httpd.serve_forever, daemon=True).start()
        self.addCleanup(httpd.server_close)
        self.addCleanup(httpd.shutdown)
        self.addCleanup(voice.close)
        self.addCleanup(gw.close)

        def post(body, token="tok"):
            conn = http.client.HTTPConnection("127.0.0.1", httpd.server_address[1], timeout=5)
            conn.request("POST", "/v1/dice", json.dumps(body),
                         {"Authorization": f"Bearer {token}", "Content-Type": "application/json"})
            try:
                reply = conn.getresponse()
                return reply.status, reply.getheader("X-A2UI-Source"), json.loads(reply.read())
            finally:
                conn.close()

        status, source, body = post(request(DATA["beats"][1]["utterance"]))
        self.assertEqual((status, source, body["beat"]), (200, "beat", "park"))
        self.assertEqual(post(request("x"), token="nope")[0], 401)


if __name__ == "__main__":
    unittest.main()
