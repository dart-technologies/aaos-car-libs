# DICE · Queens Center dashboard

Send a candidate, never a rendered layout. Use the existing `drive` envelope: version `1.0`,
catalog `automotive`, display `driver`, internal surface `dice-errand`, root `root`, flat
`components`, and an empty `dataModel`. Root is a `Column` with ordered child IDs. Keep the
admitted UTF-8 projection strictly below 4096 bytes. No URLs, layout hints, or extra wire types.

| Component | ID | Title (large) | Subtitle | Host glyph |
|---|---|---|---|---|
| Text | `route-hero` | ETA or arrival time | Short next fact, including “Preview” for cached data | None |
| Text | `route-next` (optional) | Next step | Optional detail | None |
| Card | `tile-<kind>-<n>` | Value or place | Context | See kinds below |
| CheckBox | `check-<n>` | Item name | Optional | Native checkbox |
| Button | `action-<n>` | Action label | Optional | Generic |

The recognized kinds are `route`, `dinner`, `coffee`, `store`, `parking`, `walk`, `checklist`,
`charging`, `weather`, and `info`. Unknown kinds get a generic glyph. Set title and subtitle
on each tile; no Text/Icon children are needed or drawn. Put the hero first and optional next
step second. Gateway actions are limited to `navigate`, `open` and `select` in the candidate;
the host does not execute model-generated actions. Cached checklist rows use `select` and
have a dedicated local handler; no purchases, navigation launch, live availability or garage
directions are claimed. Present the cached information as a preview.

Select a cached beat using the debug CASE broadcast with CASE_ID set to `dice-route`,
`dice-arrival`, or `dice-shopping`. The Activity routes that selection through
`PolicyRenderGate`. For live integration, call
`void A2uiCarUiActivity.onDiceVoiceTurn(String utterance, String proposalJson, String speech)`
on the main thread in the active debug host, on the driver display. Pass the full serialized
`drive` proposal. Cached beats and voice turns use the same dashboard admission path. The host
speaks once through DemoAudio after rendering a current admitted dashboard; refused, replaced
and stopped turns do not speak. Keep speech safe for the glanceable display as well as parked.

At trusted mask 0 in both AAOS and a2uid, show the full-width hero and a three-column
dashboard (two columns on narrow displays). Use a Card's title for its large value and
its subtitle for the label.
With any restriction, unknown state or untrusted reading, show at most the admitted hero; at
511 the daemon also prunes Card and CheckBox. If admission is unavailable, show no tiles or
hero. Restoration after repark requires fresh drive → admit. All interactive tiles use the
generation-bound host binder and a fresh invoke.

| Beat | Recorded input script | TTS script |
|---|---|---|
| Route | Take me from Hudson Yards to Queens Center. I’d like to grab dinner on the way, but only if it won’t add much time. | Queens Center is about 35 minutes in this preview. I’ve put the direct trip and the dinner option side by side. |
| Arrival | We’re almost there. Which garage entrance puts me closest to Target? Show me where to go after I park. | Here’s the garage entrance in the preview, with the walk to Target beside it. |
| Shopping | Before we head home, I still need paper towels and detergent. Put those on a checklist and show dinner as a separate stop. | I’ve put both items on the Target checklist and kept dinner separate. |

Use cached beats for the recording; an audience prompt is a separate live turn using the same
gated catalog. Recording, recognition and speech synthesis are owned by the live voice session.
