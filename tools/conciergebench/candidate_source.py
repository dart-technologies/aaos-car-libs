# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Byte scopes for frozen candidate source hashes."""

import hashlib


COMPOSER_SCOPES = {
    "dice.py bytes before the SYSTEM assignment, including the answer schema, limits and clipping helpers":
        b"\nSYSTEM = ",
}


def verify_candidate_source(manifest, source):
    if hashlib.sha256(source).hexdigest() != manifest["diceSha256"]:
        raise ValueError("frozen DICE source hash mismatch")
    marker = COMPOSER_SCOPES.get(manifest["composerHashScope"])
    if marker is None or source.count(marker) != 1:
        raise ValueError("unknown or ambiguous frozen composer hash scope")
    scope = source.partition(marker)[0]
    if hashlib.sha256(scope).hexdigest() != manifest["composerSha256"]:
        raise ValueError("frozen composer scope hash mismatch")
