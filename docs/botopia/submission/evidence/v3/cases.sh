#!/bin/sh
# cases.sh <base|fix>: the 30 touch + voice policy cases (simulated driving) against that build's Linux daemon; prints the verdict.
cd "$HOME/v3/fix" && python3 scripts/botopia-qnx-equiv.py --linux-only --fixture touch-voice --out /tmp/o.json \
  --linux-bin "$HOME/v3/$1/build/ports/a2uid-linux" 2>&1 | grep -oE '(FAIL|PASS)( \([0-9]+ cases\))?' | head -1
