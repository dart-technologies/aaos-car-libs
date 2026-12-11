/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.Nullable;

import art.dart.a2ui.model.A2uiComponent;
import art.dart.a2ui.model.ComponentType;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class DiceErrand {
    static final String SURFACE_ID = "dice-errand";
    private static final String PARKING_SAVE_ID = "action-1";
    enum Beat {
        ROUTE("dice-route", "Queens Center is about 35 minutes in this preview. "
                + "I’ve put the direct trip and the dinner option side by side."),
        ARRIVAL("dice-arrival", "Here’s the garage entrance in the preview, "
                + "with the walk to Target beside it."),
        SHOPPING("dice-shopping", "I’ve put both items on the Target checklist "
                + "and kept dinner separate.");

        final String id;
        final String speech;

        Beat(String id, String speech) {
            this.id = id;
            this.speech = speech;
        }

        @Nullable
        static Beat from(@Nullable String id) {
            for (Beat beat : values()) if (beat.id.equals(id)) return beat;
            return null;
        }
    }

    private enum Journey { PLAN, EN_ROUTE, ARRIVED }

    private record Store(String id, String name, String detail, List<String> items) {}

    private record Row(ComponentType type, String id, String title, @Nullable String subtitle,
            @Nullable String action, @Nullable Runnable intent) {
        JSONObject toJson() throws JSONException {
            return new JSONObject().put("id", id).put("component", type.catalogName())
                    .put("title", title).put("subtitle", subtitle).put("action", action);
        }
    }

    private final String mOrigin;
    private final String mDestination;
    private final int mEta;
    private final JSONObject mPreview;
    @Nullable private Beat mBeat;
    private final List<Store> mStores = new ArrayList<>();
    private final Map<String, Row> mRows = new LinkedHashMap<>();
    private Journey mJourney = Journey.PLAN;
    private Store mDetails;
    private Store mStop;
    private final Set<Store> mSavedLists = new LinkedHashSet<>();
    private final Set<String> mCheckedItems = new LinkedHashSet<>();
    private boolean mSawDriving;

    static DiceErrand load(Context context) throws IOException, JSONException {
        try (InputStream input = context.getAssets().open("dice-errand.json")) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int count;
            while ((count = input.read(buffer)) != -1) bytes.write(buffer, 0, count);
            return new DiceErrand(new JSONObject(new String(bytes.toByteArray(),
                    StandardCharsets.UTF_8)));
        }
    }

    DiceErrand(JSONObject data) throws JSONException {
        mOrigin = data.getString("origin");
        mDestination = data.getString("destination");
        mEta = data.getInt("etaMinutes");
        mPreview = data.getJSONObject("preview");
        JSONArray stores = data.getJSONArray("stores");
        for (int i = 0; i < stores.length(); i++) {
            JSONObject store = stores.getJSONObject(i);
            JSONArray items = store.getJSONArray("items");
            List<String> list = new ArrayList<>();
            for (int item = 0; item < items.length(); item++) list.add(items.getString(item));
            mStores.add(new Store(store.getString("id"), store.getString("name"),
                    store.getString("detail"), list));
        }
    }

    Bundle saveState() {
        Bundle state = new Bundle();
        state.putString("journey", mJourney.name());
        if (mBeat != null) state.putString("beat", mBeat.id);
        state.putBoolean("sawDriving", mSawDriving);
        if (mDetails != null) state.putString("details", mDetails.id());
        if (mStop != null) state.putString("stop", mStop.id());
        ArrayList<String> saved = new ArrayList<>();
        for (Store store : mSavedLists) saved.add(store.id());
        state.putStringArrayList("saved", saved);
        state.putStringArrayList("checked", new ArrayList<>(mCheckedItems));
        return state;
    }

    void restoreState(Bundle state) {
        mBeat = Beat.from(state.getString("beat"));
        mJourney = Journey.valueOf(state.getString("journey", Journey.PLAN.name()));
        mSawDriving = state.getBoolean("sawDriving");
        mDetails = findStore(state.getString("details"));
        mStop = findStore(state.getString("stop"));
        mSavedLists.clear();
        List<String> saved = state.getStringArrayList("saved");
        if (saved != null) {
            for (String id : saved) {
                Store store = findStore(id);
                if (store != null) mSavedLists.add(store);
            }
        }
        mCheckedItems.clear();
        List<String> checked = state.getStringArrayList("checked");
        if (checked != null) mCheckedItems.addAll(checked);
    }

    @Nullable
    private Store findStore(@Nullable String id) {
        for (Store store : mStores) {
            if (store.id().equals(id)) return store;
        }
        return null;
    }

    JSONObject compose() throws JSONException {
        mRows.clear();
        if (mBeat != null) {
            composeBeat(mBeat);
            return proposal();
        }
        String title = mJourney == Journey.ARRIVED ? "Arrived: " + mDestination : mDestination;
        String route = switch (mJourney) {
            case PLAN -> mOrigin + " · demo ETA " + mEta + " min";
            case EN_ROUTE -> "En route · demo ETA " + mEta + " min";
            case ARRIVED -> mStop == null ? "Ready to explore" : "Next stop: " + mStop.name();
        };
        add(ComponentType.TEXT, "summary", title, route, null, null);
        if (mJourney == Journey.PLAN) {
            add(ComponentType.CARD, "depart", "Start trip", "Show route context on this display",
                    "navigate", () -> mJourney = Journey.EN_ROUTE);
        }
        if (mDetails == null) {
            for (Store store : mStores) {
                add(ComponentType.CARD, "store-" + store.id(), store.name(), store.detail(),
                        "open", () -> mDetails = store);
            }
        } else {
            Store store = mDetails;
            add(ComponentType.CARD, "details", store.name(), store.detail(), null, null);
            add(ComponentType.CARD, "stop", mStop == store ? "Stop added" : "Add stop", store.name(),
                    "select", () -> mStop = store);
            if (mJourney != Journey.EN_ROUTE) {
                boolean saved = mSavedLists.contains(store);
                add(ComponentType.CARD, "save",
                        saved ? "List saved" : "Save list",
                        String.join(" · ", store.items()),
                        saved ? null : "diceSaveList", saved ? null : () -> mSavedLists.add(store));
            }
            add(ComponentType.CARD, "stores", "All stores", mDestination, "open",
                    () -> mDetails = null);
            for (int i = 0; i < store.items().size(); i++) {
                add(ComponentType.CHECK_BOX, "item-" + store.id() + "-" + i,
                        store.items().get(i), null, "select", null);
            }
        }
        if (mDetails == null) {
            for (Store store : mSavedLists) {
                add(ComponentType.CARD, "saved-" + store.id(), "Saved list: " + store.name(),
                        String.join(" · ", store.items()), null, null);
            }
        }
        return proposal();
    }

    void selectBeat(@Nullable Beat beat) {
        mBeat = beat;
    }

    private void composeBeat(Beat beat) throws JSONException {
        String minutes = mEta + " min";
        String level = mPreview.getString("level");
        String area = mPreview.getString("area");
        String dinner = mPreview.getString("dinner");
        String dinnerArea = mPreview.getString("dinnerArea");
        String walk = mPreview.getInt("walkMinutes") + " min";
        String home = mPreview.getInt("homeMinutes") + " min";
        String arrival = mPreview.getString("arrivalTime");
        String headline = switch (beat) {
            case ROUTE -> minutes;
            case ARRIVAL -> arrival;
            case SHOPPING -> home;
        };
        String next = switch (beat) {
            case ROUTE -> mOrigin + " → " + mDestination + " · arrives " + arrival;
            case ARRIVAL -> mDestination + " · garage, then walk to Target";
            case SHOPPING -> mDestination + " → " + mOrigin + " · trip home";
        };
        add(ComponentType.TEXT, "route-hero", headline, "Preview · " + next, null, null);
        switch (beat) {
            case ROUTE -> {
                card("tile-route-1", minutes, "Direct to " + mDestination);
                card("tile-dinner-1", "+" + mPreview.getInt("dinnerExtraMinutes") + " min",
                        "Dinner stop · " + dinner);
                card("tile-info-1", arrival, "Direct arrival");
                card("tile-parking-1", mPreview.getString("garage"), mDestination);
                card("tile-dinner-2", dinner, "Dinner preview · " + dinnerArea);
            }
            case ARRIVAL -> {
                card("tile-parking-1", mPreview.getString("garage"),
                        mPreview.getString("entrance"));
                card("tile-parking-2", level, area);
                card("tile-walk-1", walk, "Walk to Target");
                card("tile-store-1", mPreview.getString("targetHours"), "Target hours · preview");
                boolean saved = mCheckedItems.contains(PARKING_SAVE_ID);
                add(ComponentType.BUTTON, PARKING_SAVE_ID, saved ? "Spot saved" : "Save spot",
                        null, saved ? null : "select",
                        saved ? null : () -> mCheckedItems.add(PARKING_SAVE_ID));
            }
            case SHOPPING -> {
                Store target = findStore("target");
                card("tile-store-1", target.name(), "Household essentials");
                card("tile-dinner-1", dinner, "Separate stop · " + dinnerArea);
                card("tile-route-1", home, "Route home · " + mOrigin);
                for (int i = 0; i < target.items().size(); i++) {
                    add(ComponentType.CHECK_BOX, "check-" + (i + 1), target.items().get(i),
                            null, "select", null);
                }
            }
        }
    }

    private void card(String id, String value, String label) {
        add(ComponentType.CARD, id, value, label, null, null);
    }

    private JSONObject proposal() throws JSONException {
        JSONArray components = new JSONArray();
        components.put(new JSONObject().put("id", "root")
                .put("component", ComponentType.COLUMN.catalogName())
                .put("children", new JSONArray(new ArrayList<>(mRows.keySet()))));
        for (Row row : mRows.values()) components.put(row.toJson());
        return new JSONObject().put("op", "drive").put("surfaceId", SURFACE_ID)
                .put("version", "1.0").put("catalogId", "automotive").put("display", "driver")
                .put("root", "root").put("components", components).put("dataModel", new JSONObject());
    }

    private void add(ComponentType type, String id, String title, @Nullable String subtitle,
            @Nullable String action, @Nullable Runnable intent) {
        mRows.put(id, new Row(type, id, title, subtitle, action, intent));
    }

    boolean handles(A2uiComponent component) {
        Row row = mRows.get(component.getId());
        return row != null && row.type() == component.getType() && row.action() != null
                && row.action().equals(component.getAction());
    }

    boolean isChecked(A2uiComponent component) {
        return mCheckedItems.contains(component.getId());
    }

    void setChecked(A2uiComponent component, boolean checked) {
        if (!handles(component) || component.getType() != ComponentType.CHECK_BOX) return;
        if (checked) {
            mCheckedItems.add(component.getId());
        } else {
            mCheckedItems.remove(component.getId());
        }
    }

    boolean apply(A2uiComponent component) {
        Row row = mRows.get(component.getId());
        if (!handles(component) || row.intent() == null) return false;
        row.intent().run();
        return true;
    }

    boolean updateJourney(boolean parked, boolean driving) {
        if (mJourney != Journey.EN_ROUTE) return false;
        if (driving) mSawDriving = true;
        if (!parked || !mSawDriving) return false;
        mJourney = Journey.ARRIVED;
        mDetails = null;
        return true;
    }
}
