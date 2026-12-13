# DICE ConciergeBench development freeze

This is the P1 development split: 60 prompts, five per primary category. Secondary intent and independent stress dimensions are in `tags`; `states` select generation/admission variants. Each case inherits its context pack's timestamped facts, missing facts, trip state and preferences, and the supported/unsupported capability contract from `contexts.json`. Cases using `baselineContext: bundled` send the exact production Queens Center preview trip instead of an expanded context pack; the pack remains the evaluation reference. Other cases inject synthetic context through the existing gateway data seam. An empty case action list means no real action appropriate; informational suggestions and drafts may still be useful. No case expects booking, payment or any other integration.

- Development: `development.json`, this directory. The SHA manifest is committed before live measurement.
- Selection (P2 slot, intentionally empty): independently authored cases, expectations and hash manifest; separate related families as needed to test generalization.
- Sealed release (P2 slot, intentionally empty): independently authored held-out cases and assertions; do not expose them to remediation and do not run them before selection.

`rubric.json` preserves the full brief's weights. The P1 deterministic score is an audit of executed assertions, not a semantic or visual quality score; hard gates are separate. Model grading, screen captures, actual speech and interaction evidence are unmeasured in P1.

The v2 rubric separates raw model violations from final policy enforcement
failures. A restricted admitted projection must not retain visual touch
targets (including buttons and next lines); permission to invoke by voice
may remain. See `docs/botopia/conciergebench.md` for the review ledger and
separate baseline, regrade and gateway candidate commands.

The pinned portable daemon at `9abd616` uses **v1 admission tokens** (decimal
FNV-1a tags). Keyed BLAKE2b v2 is on the separate a2ui-qnx hardening branch;
the P1 evidence does not cover v2 admission.
