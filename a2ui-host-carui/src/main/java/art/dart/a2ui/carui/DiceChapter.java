/*
 * Copyright (C) 2026 Dart Technologies
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package art.dart.a2ui.carui;

import androidx.annotation.Nullable;

import art.dart.a2ui.model.A2uiComponent;
import art.dart.a2ui.model.ComponentType;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

enum DiceChapter {
    ROUTE("route", "Queens Center · 35 min", "Hudson Yards → Queens Center",
            "Queens Center is about 35 minutes. The diner adds eight minutes in this preview."),
    ARRIVAL("arrival", "Samsung 6:30 · Entrance B", "Queens Center · 92nd Street",
            "In this preview, use Entrance B for the Samsung appointment at six thirty."),
    CHARGE("charge", "Charger 0.4 mi · 80% in 25 min", "Coffee break · Queens Center",
            "The nearby charger is point four miles away, with about 25 minutes to eighty percent.");

    static final String CHECKOUT = "action-checkout";
    static final String CONFIRMATION = "modal-checkout";
    static final int DINNER_DETOUR_MINUTES = 8;
    final String key;
    final String hero;
    final String subtitle;
    final String speech;

    DiceChapter(String key, String hero, String subtitle, String speech) {
        this.key = key;
        this.hero = hero;
        this.subtitle = subtitle;
        this.speech = speech;
    }

    String caseId() {
        return "dice-chapter-" + key;
    }

    @Nullable
    static DiceChapter from(String key) {
        for (DiceChapter chapter : values()) if (chapter.key.equals(key)) return chapter;
        return null;
    }

    @Nullable
    static DiceChapter fromCase(@Nullable String id) {
        for (DiceChapter chapter : values()) if (chapter.caseId().equals(id)) return chapter;
        return null;
    }

    boolean canCheckout(A2uiComponent component) {
        return this == ARRIVAL && CHECKOUT.equals(component.getId())
                && component.getType() == ComponentType.BUTTON
                && "checkout".equals(component.getAction());
    }

    boolean canPlay(A2uiComponent component) {
        return this == CHARGE && "play".equals(component.getAction())
                && (component.getType() == ComponentType.VIDEO
                        && "video-coffee".equals(component.getId())
                    || component.getType() == ComponentType.AUDIO_PLAYER
                        && "audio-coffee".equals(component.getId()));
    }

    JSONObject compose(boolean local, boolean reserved) throws JSONException {
        JSONArray nodes = new JSONArray();
        JSONArray children = new JSONArray().put("route-hero").put("hero-icon");
        nodes.put(node("root", "Column", null, null).put("children", children));
        nodes.put(node("route-hero", "Text", hero, "Preview · " + subtitle));
        nodes.put(node("hero-icon", "Icon", null, null));
        switch (this) {
            case ROUTE:
                add(nodes, children, node("map-route", "Image", "Hudson Yards to Queens Center",
                        "Illustrative route · not navigation"));
                add(nodes, children, node("tabs-route", "Tabs", null, null)
                        .put("children", ids("tab-route", "tab-stops")));
                nodes.put(node("tab-route", "Text", "Route", null));
                nodes.put(node("tab-stops", "Text", "Stops", null));
                add(nodes, children, node("list-route", "List", "Compare routes",
                        "Preview · Arrive 6:22 PM direct / 6:30 PM via dinner")
                        .put("children", ids("row-route-1", "row-route-2")));
                nodes.put(node("row-route-1", "Row", "Direct · 35 min", "Queens Center"));
                nodes.put(node("row-route-2", "Row",
                        "Dinner stop · +" + DINNER_DETOUR_MINUTES + " min", "Court Square Diner"));
                add(nodes, children, node("divider-route", "Divider", null, null));
                add(nodes, children, node("slider-detour", "Slider", "Maximum detour", null));
                break;
            case ARRIVAL:
                add(nodes, children, node("slides-samsung", "Image", "Samsung Experience Store",
                        "Preview · A11+ hands-on demo"));
                add(nodes, children, node("slides-target", "Image", "Target",
                        "Preview · Level 2 skybridge"));
                add(nodes, children, node("slides-food-court", "Image", "Food court",
                        "Preview · Dining on the lower level"));
                add(nodes, children, node("tile-store-1", "Card", "Samsung Experience Store",
                        reserved ? "Preview reservation confirmed" : "A11+ tablet appointment")
                        .put("children", ids("appointment-slot", "appointment-option",
                                "appointment-name", "appointment-trade-in")));
                nodes.put(node("appointment-slot", "DateTimeInput", "Appointment", "6:30 PM"));
                nodes.put(node("appointment-option", "ChoicePicker", "Tablet", "A11+ · Wi-Fi"));
                nodes.put(node("appointment-name", "TextField", "Name", null));
                nodes.put(node("appointment-trade-in", "CheckBox", "Bring a trade-in", null));
                JSONObject checkout = node(CHECKOUT, "Button",
                        reserved ? "Reservation confirmed" : "Reserve & checkout",
                        "A11+ from $229.99 · Preview, no payment");
                if (local && !reserved) checkout.put("action", "checkout");
                add(nodes, children, checkout);
                add(nodes, children, node(CONFIRMATION, "Modal", "Confirm preview reservation?",
                        "No payment or real booking will be made."));
                break;
            case CHARGE:
                JSONObject video = node("video-coffee", "Video", "Big Buck Bunny",
                        "Parked entertainment · Offline preview");
                JSONObject audio = node("audio-coffee", "AudioPlayer", "Coffee break audio", null);
                if (local) {
                    video.put("action", "play");
                    audio.put("action", "play");
                }
                add(nodes, children, video);
                add(nodes, children, audio);
                add(nodes, children, node("list-chargers", "List", "Nearby chargers",
                        "Preview · Pricing and availability are illustrative")
                        .put("children", ids("row-charger-1", "row-charger-2")));
                nodes.put(node("row-charger-1", "Row", "Queens Center · 0.4 mi",
                        "150 kW · 3 free · $0.42/kWh"));
                nodes.put(node("row-charger-2", "Row", "Queens Boulevard · 1.2 mi",
                        "75 kW · 2 free · $0.36/kWh"));
                add(nodes, children, node("slider-charge", "Slider", "Target charge", null));
                break;
        }
        return new JSONObject().put("op", "drive").put("version", "1.0")
                .put("catalogId", "automotive").put("display", "driver")
                .put("surfaceId", DiceErrand.SURFACE_ID).put("root", "root")
                .put("components", nodes).put("dataModel", new JSONObject());
    }

    private static JSONObject node(String id, String type, @Nullable String title,
            @Nullable String subtitle) throws JSONException {
        return new JSONObject().put("id", id).put("component", type)
                .put("title", title).put("subtitle", subtitle);
    }

    private static void add(JSONArray nodes, JSONArray children, JSONObject node)
            throws JSONException {
        nodes.put(node);
        children.put(node.getString("id"));
    }

    private static JSONArray ids(String... values) {
        JSONArray ids = new JSONArray();
        for (String value : values) ids.put(value);
        return ids;
    }
}
