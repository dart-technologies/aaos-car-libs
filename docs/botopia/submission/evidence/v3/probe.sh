#!/bin/sh
# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0 — see scripts/check-build-coverage.py.
# probe.sh <base|fix|frozen> <invoke|replay>: one live_probe.py run against a local a2ui-qnx build, filtered to the decision fields.
case "$2" in
  invoke) q='select(.step=="guest-invoke") | {decision, actionToken}' ;;
  replay) q='select(.admit) | {step, admit}' ;;
esac
python3 "$(dirname "$0")/live_probe.py" "$HOME/v3/$1" "$2" | jq -c "$q"
