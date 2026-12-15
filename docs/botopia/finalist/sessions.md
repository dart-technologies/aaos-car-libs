# Session evidence (from Devin API; browser on this VM is not logged in, so no live screenshots)
Chief of Staff (dartbot): https://app.devin.ai/sessions/fe13716444dd46a49816f77ebff78b6c
 - 2026-12-11 17:31:35 UTC Mike -> dartbot: "create AIDV Product Engineer Bot for a16z BOTOPIA ... Dart AIDV Product Engineer — BOTOPIA Execution Order. You are Dart Technologies' autonomous Product Engineer, reporting to Mike and dartbot, Dart's AI Chief of Staff."
 - 17:32:09 UTC dartbot calls devin_bot_create "AIDV Product Engineer"; 17:32:58 dartbot messages the new bot with the mission.
AIDV Product Engineer bot conversation: https://app.devin.ai/sessions/8ba458beec4a44929edbef07077089ca (created 2026-12-11 17:32 UTC; 50 direct child sessions as of 2026-12-15 04:36 UTC, including this deck session; child sessions also spawn their own reviewers)
Defect discovery: "Build continuous assurance loop" https://app.devin.ai/sessions/9a5028128f6340438fbcd82838eb6e13
 - 2026-12-12 17:53:53 UTC: "Baseline assurance run complete (140 unique scenarios: 110 main + 30 frozen held-out; 2,312 automated evaluations in 6.2s ...)" found two gaps: QNX ProjectionRegistry::admit caller-tag; AAOS A2uiSurface.projectOne fails open on malformed children (non-list children silently accepted as empty Row). PR a2ui-qnx#21.
Defect 1 (QNX projection admission tag): https://app.devin.ai/sessions/13c38f259edc4f1284e6680ed9d6738e
 - 17:55:27 dispatched; 17:55:31 "Starting: fix ProjectionRegistry::admit so unbound admit with a wrong tag refuses as projection-tampered"
 - 18:05:36 assurance loop independently reviewed PR 20 (Linux 31/31, frozen suite no regression); QNX native 14/14
 - 18:07:11 "Squash-merged PR #20 into botopia as d0cd497 after CI went 8/8 green."  https://github.com/dart-technologies/a2ui-qnx/pull/20
Defect 2 (AAOS malformed children fail-closed): https://app.devin.ai/sessions/0650814a62d34dc8889e63d9f80a75a1
 - 17:54:20 dispatched; 18:07:13 opened PR 113 (non-list children and non-string child IDs -> MALFORMED; 2 tests; gate 1,029 tests)
 - 18:11:15 assurance loop independently verified; 18:15:34 "Squash-merged PR #113 into botopia as 354fd4f10 after all checks passed." https://github.com/dart-technologies/aaos-car-libs/pull/113
Other: sealed challenge suite (trailing-NUL fix, a2ui-qnx PR 25) https://app.devin.ai/sessions/c33d65d6c2da4a989f5b2cee3d1230b2 ; hardening keyed-MAC (a2ui-qnx PR 37, hardening branch, not in competition candidate) https://app.devin.ai/sessions/4f38c31135ac462a9b04daad2087ffb5
