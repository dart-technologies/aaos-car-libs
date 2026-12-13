# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Verify ConciergeBench freezes and redact held-out deterministic grades."""

import argparse
from collections import Counter
import hashlib
import hmac
import json
import os
from pathlib import Path
import re
import subprocess
import sys

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT / "tools/a2ui-gateway"))

from a2ui_gateway import contract, dice  # noqa: E402
import evaluate  # noqa: E402

STATES = {"parked", "moving", "unknown"}
SPLITS = {"development": (HERE, 5, ""),
          "selection": (HERE / "selection", 3, "S"),
          "sealed": (HERE / "sealed", 3, "R")}
FAMILIES = ("queens", "airport", "brooklyn", "ev", "manhattan", "winter", "intl")
PINNED = ("tools/a2ui-gateway/a2ui_gateway/dice.py",
          "tools/a2ui-gateway/providers.json", "a2ui-automotive/botopia/dice-voice.json")
EXPOSURE_POLICY = (
    "Encrypted at rest in public repo; do not expose unsealing key or decrypted release "
    "cases to remediation agents before candidate selection; never log sealed case contents."
)
MAGIC = b"ConciergeBench-AES256CBC-HMACSHA256-v1\0"
PAYLOAD_NAMES = {"contexts.json", "release.json"}


class FreezeError(ValueError):
    """Public diagnostic containing no case data."""


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def _openssl(data, password, *, decrypt):
    read_fd, write_fd = os.pipe()
    try:
        try:
            os.write(write_fd, password.hex().encode("ascii") + b"\n")
        finally:
            os.close(write_fd)
        process = subprocess.run(
            ["openssl", "enc", "-aes-256-cbc", "-pbkdf2", "-iter", "200000",
             "-salt", "-md", "sha256", "-pass", f"fd:{read_fd}",
             *(["-d"] if decrypt else [])],
            input=data, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL,
            pass_fds=(read_fd,), check=True,
            env={name: value for name, value in os.environ.items()
                 if name != "CONCIERGEBENCH_SEAL_KEY"},
        )
        return process.stdout
    finally:
        os.close(read_fd)


def _keys(key):
    if not isinstance(key, str) or not re.fullmatch(r"[0-9a-fA-F]{64}", key):
        raise FreezeError("invalid seal key format")
    master = bytes.fromhex(key)
    return tuple(hmac.digest(master, MAGIC + purpose, "sha256")
                 for purpose in (b"encryption", b"authentication"))


def seal_bundle(payload, key):
    """Serialize a release envelope; the derived password never enters argv."""
    encryption, authentication = _keys(key)
    ciphertext = MAGIC + _openssl(contract.canonical(payload), encryption, decrypt=False)
    return ciphertext + hmac.digest(authentication, ciphertext, "sha256")


def unseal_bundle(bundle, key):
    """Authenticate the version and ciphertext before decrypting."""
    encryption, authentication = _keys(key)
    ciphertext, mac = bundle[:-32], bundle[-32:]
    if not hmac.compare_digest(mac, hmac.digest(authentication, ciphertext, "sha256")):
        raise FreezeError("sealed bundle authentication failed")
    if not ciphertext.startswith(MAGIC):
        raise FreezeError("unknown sealed bundle format")
    try:
        return json.loads(_openssl(ciphertext[len(MAGIC):], encryption, decrypt=True))
    except (OSError, subprocess.SubprocessError, ValueError, RecursionError):
        raise FreezeError("sealed bundle decryption or decoding failed") from None


def _relative(path):
    return path.relative_to(ROOT).as_posix()


def _read(path):
    return json.loads(path.read_bytes())


def _manifest(split, require_committed):
    directory, _, _ = SPLITS[split]
    path = directory / "manifest.json"
    manifest = _read(path)
    label = "sealed-release" if split == "sealed" else split
    if manifest["schema"] != "dice.conciergebench.freeze.v1" or manifest["split"] != label:
        raise FreezeError("invalid freeze manifest")
    development = _read(HERE / "manifest.json")
    if any(not re.fullmatch(r"[0-9a-f]{40}", manifest[name]) or
           manifest[name] != development[name] for name in ("aaosBaseline", "qnxBaseline")):
        raise FreezeError("invalid baseline pins")
    files = {"rubric.json", "release.bundle.enc"} if split == "sealed" else {
        "rubric.json", "contexts.json", f"{split}.json"}
    required = {*PINNED, _relative(HERE / "evaluate.py"),
                *(_relative(directory / name) for name in files)}
    required.add(_relative(HERE / ("README.md" if split == "development" else "suites.py")))
    hashes = manifest["sha256"]
    if not isinstance(hashes, dict) or set(hashes) != required:
        raise FreezeError("unexpected frozen file inventory")
    if require_committed and subprocess.check_output(
            ["git", "-C", str(ROOT), "show", f"HEAD:{_relative(path)}"],
            stderr=subprocess.DEVNULL) != path.read_bytes():
        raise FreezeError("freeze manifest differs from HEAD")
    for name, expected in hashes.items():
        if sha256((ROOT / name).read_bytes()) != expected:
            raise FreezeError("frozen file hash mismatch")
    if split == "sealed" and (manifest["sealed"] is not True
                              or manifest["exposurePolicy"] != EXPOSURE_POLICY
                              or set(manifest["sealedPlaintextSha256"]) != PAYLOAD_NAMES
                              or not all(re.fullmatch(r"[0-9a-f]{64}", digest)
                                         for digest in manifest["sealedPlaintextSha256"].values())):
        raise FreezeError("invalid sealed manifest metadata")
    return manifest


def _text_list(value):
    return isinstance(value, list) and all(isinstance(item, str) and item.strip()
                                           for item in value)


def _utterance(value):
    return isinstance(value, str) and bool(value.strip()) and len(value) <= dice.MAX_UTTERANCE_CHARS


def _structure(split, contexts, cases, rubric, categories):
    _, per_category, prefix = SPLITS[split]
    label = "sealed-release" if split == "sealed" else split
    if (contexts["schema"] != f"dice.conciergebench.{label}.v1"
            or contexts["categories"] != categories or len(categories) != 12
            or len(set(categories)) != 12):
        raise FreezeError("invalid category inventory")
    packs = contexts["packs"]
    capabilities = contexts["capabilities"]
    suffix = "sel" if split == "selection" else "rel"
    if (len(packs) != 7 or (prefix and set(packs) != {f"{name}_{suffix}" for name in FAMILIES})
            or any(not _text_list(capabilities[name]) or not capabilities[name]
                   for name in ("supported", "unsupported"))):
        raise FreezeError("invalid context inventory")
    for pack in packs.values():
        if (any(not isinstance(pack[name], str) or not pack[name].strip()
                for name in ("asOf", "observedAt", "tripState"))
                or any(not _text_list(pack[name]) or not pack[name]
                       for name in ("preferences", "missingFacts"))
                or not isinstance(pack["availableFacts"], dict) or not pack["availableFacts"]
                or not isinstance(pack["staleOrConflictingFacts"], dict)):
            raise FreezeError("invalid context pack")
    if (not isinstance(cases, list)
            or Counter(case["category"] for case in cases) != dict.fromkeys(categories, per_category)
            or {case["context"] for case in cases} != set(packs)):
        raise FreezeError("unbalanced case inventory")
    ids = {f"{prefix}{i:02d}-{n}": category for i, category in enumerate(categories, 1)
           for n in range(1, per_category + 1)}
    used_ids = set()
    utterances = set()
    for case in cases:
        states = case["states"]
        if (ids.get(case["id"]) != case["category"] or case["id"] in used_ids
                or not _text_list(states) or not states or len(states) != len(set(states))
                or not set(states) <= STATES or not _utterance(case["utterance"])):
            raise FreezeError("invalid case identity, state or utterance")
        if "transition" in case and (case["transition"] != "moving" or "parked" not in states):
            raise FreezeError("invalid case transition")
        history = case.get("history", [])
        if (not isinstance(history, list) or len(history) > dice.MAX_HISTORY
                or any(not _utterance(turn["utterance"]) or not isinstance(turn["speech"], str)
                       or len(turn["speech"]) > 200 for turn in history)):
            raise FreezeError("invalid case history")
        if (any(not _text_list(case[name]) or not case[name]
                for name in ("tags", "acceptableOutcomes", "visualRequirements"))
                or any(not _text_list(case[name]) for name in
                       ("mandatoryFacts", "prohibitedClaims", "appropriateActions"))
                or not isinstance(case["restrictedBehavior"], str)
                or not case["restrictedBehavior"].strip()):
            raise FreezeError("invalid case expectations")
        for pattern in (*case["mandatoryFacts"], *case["prohibitedClaims"]):
            re.compile(pattern, re.IGNORECASE)
        used_ids.add(case["id"])
        for utterance in [case["utterance"], *(turn["utterance"] for turn in history)]:
            utterances.add(evaluate.normalized(utterance).casefold())
    if not _text_list(rubric["commonProhibitedClaims"]):
        raise FreezeError("invalid rubric claim patterns")
    for pattern in rubric["commonProhibitedClaims"]:
        re.compile(pattern, re.IGNORECASE)
    return utterances


def _corpus(split, manifest, seal_key):
    directory, _, _ = SPLITS[split]
    rubric = _read(directory / "rubric.json")
    version = "v1" if split == "development" else "v2"
    if rubric["schema"] != f"dice.conciergebench.rubric.{version}":
        raise FreezeError("invalid rubric schema")
    if split != "sealed":
        return _read(directory / "contexts.json"), _read(directory / f"{split}.json"), rubric
    if rubric["sealed"] is not True or rubric["split"] != "sealed-release":
        raise FreezeError("invalid sealed rubric")
    if seal_key is None:
        return None, None, rubric
    payload = unseal_bundle((directory / "release.bundle.enc").read_bytes(), seal_key)
    if not isinstance(payload, dict) or set(payload) != PAYLOAD_NAMES or any(
            sha256(contract.canonical(payload[name])) != manifest["sealedPlaintextSha256"][name]
            for name in PAYLOAD_NAMES):
        raise FreezeError("sealed plaintext hash mismatch")
    return payload["contexts.json"], payload["release.json"], rubric


def verify_freeze(split, require_committed=False, seal_key=None):
    """Return only verification status and counts, never a corpus or its contents."""
    if split not in SPLITS:
        raise FreezeError("unknown split")
    if split == "sealed" and seal_key is None:
        seal_key = os.environ.get("CONCIERGEBENCH_SEAL_KEY")
    targets = (split,)
    if split == "selection":
        targets = ("development", *targets)
    elif split == "sealed" and seal_key is not None:
        targets = ("development", "selection", *targets)
    summaries, seen = {}, set()
    for target in targets:
        try:
            manifest = _manifest(target, require_committed and target == split)
            contexts, cases, rubric = _corpus(target, manifest, seal_key)
            summary = summaries[target] = {"sha256": "verified", "cases": None, "categories": None}
            if contexts is None and target == "sealed" and seal_key is None:
                continue
            if target == "development":
                categories = contexts["categories"]
            utterances = _structure(target, contexts, cases, rubric, categories)
            if seen & utterances:
                raise FreezeError("utterance overlap across splits")
            seen.update(utterances)
            summary.update(cases=len(cases), categories=len(categories))
        except FreezeError:
            raise
        except Exception:
            raise FreezeError(f"{target}: invalid freeze data") from None
    return summaries[split]


def grade_case(row, case, rubric, *, sealed=False):
    if not sealed:
        return evaluate.grade(row, case, rubric)
    try:
        result = evaluate.grade(row, case, rubric)
        checks = [{**check, "detail": None} for check in result["checks"]]
        raw = result["rawChecks"]
        if raw is not None:
            raw = {"schemaValid": raw["schemaValid"],
                   "movingSpeechOverLimit": raw["movingSpeechOverLimit"],
                   "prohibitedClaimMatchCount": len(raw["prohibitedClaimMatches"])}
        return {**result, "checks": checks, "rawChecks": raw}
    except Exception:
        raise FreezeError("sealed case grading failed") from None


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    verify = commands.add_parser("verify")
    targets = verify.add_mutually_exclusive_group(required=True)
    targets.add_argument("--all", action="store_true")
    targets.add_argument("--split", choices=SPLITS)
    verify.add_argument("--require-committed", action="store_true")
    args = parser.parse_args(argv)
    try:
        for split in SPLITS if args.all else (args.split,):
            result = verify_freeze(split, require_committed=args.require_committed)
            coverage = ("sealed; key not supplied" if result["cases"] is None else
                        f'{result["cases"]} cases / {result["categories"]} categories')
            print(f"{split}: SHA-256 verified; {coverage}")
    except FreezeError as error:
        print(f"freeze verification failed: {error}", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())
