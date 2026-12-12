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

Select a cached chapter using the debug CASE broadcast with CASE_ID set to
`dice-chapter-route`, `dice-chapter-arrival`, or `dice-chapter-charge`. The Activity routes that selection through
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
| Route | Take me from Hudson Yards to Queens Center. Is Court Square Diner worth a stop? | Queens Center is about 35 minutes. The diner adds eight minutes in this preview. |
| Arrival | We’re at Queens Center. Show me the Samsung A11+ appointment and where to park. | In this preview, use Entrance B for the Samsung appointment at six thirty. |
| Coffee and charging | While I’m parked for coffee, show me something to watch and where I can charge afterward. | The nearby charger is point four miles away, with about 25 minutes to eighty percent. |

## Contextual chapters and live groups

The [recording beat handoff](dice-contextual-beats.json) is in gateway \`beats[]\` shape.

The cached gateway may send top-level `"chapter": "route"`, `"arrival"` or `"charge"`
inside the driver `drive` object. The host validates the envelope, replaces its contents with
the corresponding read-only bundled projection, and admits that projection. The model must not
emit `chapter`. Only the host-owned local case can invoke `checkout` or start bundled playback.
Checkout requires a current admitted `Modal`, a positive tap, and fresh authorization. It
simulates a reservation; no booking or payment is made.

Live `answer.groups` may supply two read-only lists with three rows each. The gateway emits
`List` IDs `list-<kind>-<g>`, with `Row` children `row-<kind>-<g>-<n>`, using only title and
subtitle. Keep the root-level `route-hero` Text. The host renders from the admitted nested tree
when parked; groups disappear while driving. Existing tile and proposal byte caps still apply.

| Chapter | Admitted IDs (in addition to `root`, `route-hero`, `hero-icon`) |
|---|---|
| Route | `map-route`, `tabs-route`, `tab-route`, `tab-stops`, `list-route`, `row-route-1`, `row-route-2`, `divider-route`, `slider-detour` |
| Arrival | `slides-samsung`, `slides-target`, `slides-food-court`, `tile-store-1`, `appointment-slot`, `appointment-option`, `appointment-name`, `appointment-trade-in`, `action-checkout`, `modal-checkout` |
| Coffee and charging | `video-coffee`, `audio-coffee`, `list-chargers`, `row-charger-1`, `row-charger-2`, `slider-charge` |

`tabs-route` has exactly two direct `Text` children. They are labels, not columns or data
panes; the two views share `list-route` as their admitted content.

| Asset key (exact component ID) | Bundled Android resource |
|---|---|
| `map-route` | `drawable-nodpi/dice_route_map.webp` (original illustrated route; [source artwork](dice-route-map.svg)) |
| `slides-samsung` | `drawable/dice_poi_samsung` (original illustration) |
| `slides-target` | `drawable/dice_poi_target` (original illustration) |
| `slides-food-court` | `drawable/dice_poi_food_court` (original illustration) |
| `video-coffee` | `raw/bbb_passenger` with `drawable-nodpi/dice_coffee_poster.webp` (frame from the clip) |
| `audio-coffee` | `raw/demo_placeholder_audio` |

Use cached beats for the recording; an audience prompt is a separate live turn using the same
gated catalog. Recording, recognition and speech synthesis are owned by the live voice session.
