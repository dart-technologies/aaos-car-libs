# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Separate deterministic fact ledgers without changing the v2.1 comparison score."""

from a2ui_gateway import contract
import evaluate


def raw_channels(answer):
    screen = [answer["hero"]["title"], answer["hero"]["subtitle"], answer["next"]]
    for tile in answer["tiles"]:
        screen.extend((tile["title"], tile["subtitle"]))
    for group in answer["groups"]:
        screen.append(group["title"])
        for row in group["rows"]:
            screen.extend((row["title"], row["subtitle"]))
    screen.extend(item["title"] for key in ("checklist", "buttons") for item in answer[key])
    speech = answer["speech"]
    return {"speech": speech, "screen": " ".join(screen), "any": " ".join([speech, *screen])}


def grade(row, case, rubric):
    result = evaluate.grade(row, case, rubric)
    if row["kind"] != "live":
        return {**result, "factLedger": []}
    raw = result["rawChecks"]
    channels = (raw_channels(contract.parse_json(row["model"]["rawAnswer"]))
                if raw and raw["schemaValid"] else None)
    composed = [check["pass"] for check in result["checks"] if check["name"] == "mandatory_fact"]
    ledger = []
    for index, fact in enumerate(case["mandatoryFacts"]):
        pattern, channel = (fact, "any") if isinstance(fact, str) else (
            fact["pattern"], fact.get("channel", "any"))
        ledger.append({
            "pattern": pattern,
            "channel": channel,
            "model": evaluate.matches(pattern, channels[channel]) if channels is not None else None,
            "system": composed[index] if composed else None,
        })
    return {**result, "factLedger": ledger}


def summarize_facts(attempts):
    ledger = [fact for row in attempts for fact in row["grade"]["factLedger"]]

    def count(channel):
        checked = [fact[channel] for fact in ledger if fact[channel] is not None]
        return {"passed": sum(checked), "checked": len(checked), "unmeasured": len(ledger) - len(checked)}

    return {
        "model": count("model"),
        "system": count("system"),
        "lostInComposition": sum(fact["model"] is True and fact["system"] is False for fact in ledger),
        "gainedInComposition": sum(fact["model"] is False and fact["system"] is True for fact in ledger),
    }
