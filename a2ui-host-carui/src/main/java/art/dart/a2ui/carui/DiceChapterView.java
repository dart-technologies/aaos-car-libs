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

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.VideoView;

import androidx.annotation.Nullable;

import art.dart.a2ui.policy.A2uiActionBinder;
import art.dart.a2ui.policy.A2uiActionPolicy;
import art.dart.a2ui.model.A2uiComponent;
import art.dart.a2ui.model.ComponentType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

final class DiceChapterView {
    private static final int INK = 0xffebf6fb;
    private static final int MUTED = 0xffbdd5e3;
    private static final int MINT = 0xff86ebd5;
    private static final int LILAC = 0xffd6baff;
    private static final int GOLD = 0xffffd18a;
    private static final int SURFACE = 0xff142537;
    private static final int SLIDER_TRACK = 0xff58748c;

    private final LinearLayout mContent;
    @Nullable private ArtworkSlideshow mSlideshow;
    @Nullable private VideoView mVideo;
    @Nullable private View mVideoOverlay;
    @Nullable private Button mVideoStop;
    @Nullable private DemoMediaController mPlaying;
    private boolean mStops;
    private int mDetour = 10;
    private int mCharge = 80;
    private int mSlot = 1;
    private int mOption;
    private int mStorage;
    private boolean mTradeIn;
    private String mName = "";
    @Nullable private EditText mNameField;

    record Reservation(int slot, int option, int storage, String name, boolean tradeIn) {
        Bundle saveState() {
            Bundle state = new Bundle();
            state.putInt("slot", slot);
            state.putInt("option", option);
            state.putInt("storage", storage);
            state.putString("name", name);
            state.putBoolean("tradeIn", tradeIn);
            return state;
        }

        @Nullable static Reservation from(@Nullable Bundle state) {
            return state == null ? null : new Reservation(state.getInt("slot"),
                    state.getInt("option"), state.getInt("storage"),
                    state.getString("name", ""), state.getBoolean("tradeIn"));
        }
    }

    Reservation reservation() {
        return new Reservation(mSlot, mOption, mStorage,
                mNameField == null ? mName : mNameField.getText().toString(), mTradeIn);
    }

    DiceChapterView(LinearLayout content) {
        mContent = content;
    }

    static boolean hasGroups(@Nullable A2uiComponent root) {
        if (root == null) return false;
        for (A2uiComponent node : root.getChildren()) {
            if (node.getType() == ComponentType.LIST && node.getId() != null
                    && node.getId().startsWith("list-")) return true;
        }
        return false;
    }

    void clear() {
        if (mNameField != null) {
            mName = mNameField.getText().toString();
            mNameField = null;
        }
        if (mSlideshow != null) {
            mSlideshow.stop();
            mSlideshow = null;
        }
        if (mPlaying != null) {
            mPlaying.stop();
            mPlaying = null;
        }
        mVideo = null;
        mVideoOverlay = null;
        mVideoStop = null;
    }

    void reset() {
        clear();
        mStops = false;
        mDetour = 10;
        mCharge = 80;
        mSlot = 1;
        mOption = 0;
        mStorage = 0;
        mTradeIn = false;
        mName = "";
    }

    boolean render(@Nullable A2uiComponent root, boolean parked, @Nullable DiceChapter chapter,
            boolean readOnly, @Nullable Reservation reservation, A2uiActionBinder binder) {
        clear();
        mContent.removeAllViews();
        A2uiComponent hero = node(root, "route-hero", ComponentType.TEXT);
        if (hero == null) return false;
        LinearLayout heading = panel();
        LinearLayout headline = new LinearLayout(mContent.getContext());
        headline.setBaselineAligned(false);
        headline.setGravity(Gravity.CENTER_VERTICAL);
        if (node(root, "hero-icon", ComponentType.ICON) != null && chapter != null) {
            TextView icon = text(switch (chapter) {
                case ROUTE -> "↗";
                case ARRIVAL -> "◎";
                case CHARGE -> "⚡";
            }, parked ? 25 : 38, true);
            icon.setTextColor(switch (chapter) {
                case ROUTE -> MINT;
                case ARRIVAL -> LILAC;
                case CHARGE -> GOLD;
            });
            icon.setPadding(0, 0, dp(12), 0);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            headline.addView(icon);
        }
        headline.addView(text(hero.getTitle(), parked ? 26 : 40, true));
        heading.addView(headline);
        if (parked) addText(heading, hero.getSubtitle(), 14, false);
        A2uiComponent next = node(root, "route-next", ComponentType.TEXT);
        if (parked && next != null) addText(heading, next.getTitle(), 14, false);
        mContent.addView(heading, new LinearLayout.LayoutParams(-1, -2));
        if (!parked) return true;

        LinearLayout body = new LinearLayout(mContent.getContext());
        body.setBaselineAligned(false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, 0, 1);
        params.topMargin = dp(8);
        mContent.addView(body, params);
        LinearLayout left = panel();
        LinearLayout right = panel();
        boolean wideChapter = chapter != null
                && mContent.getResources().getConfiguration().screenWidthDp >= 1200;
        body.addView(left, new LinearLayout.LayoutParams(0, -1, wideChapter ? 1.5f : 1.1f));
        LinearLayout.LayoutParams other = new LinearLayout.LayoutParams(
                0, chapter == null ? -1 : -2, 1);
        other.leftMargin = dp(8);
        other.gravity = wideChapter ? Gravity.TOP : Gravity.CENTER_VERTICAL;
        body.addView(right, other);
        if (chapter == null) {
            live(root, left, right);
        } else {
            switch (chapter) {
                case ROUTE -> route(root, left, right, readOnly);
                case ARRIVAL -> arrival(root, left, right, readOnly, reservation, binder);
                case CHARGE -> charge(root, left, right, readOnly, binder);
            }
        }
        return true;
    }

    private void route(A2uiComponent root, LinearLayout left, LinearLayout right,
            boolean readOnly) {
        A2uiComponent map = node(root, "map-route", ComponentType.IMAGE);
        if (map != null) {
            FrameLayout artwork = addMediaStage(left);
            ImageView graphic = image(R.drawable.dice_route_map);
            graphic.setContentDescription(map.getTitle());
            artwork.addView(graphic, new FrameLayout.LayoutParams(-1, -1));
            addText(mediaCaption(artwork), map.getSubtitle(), 14, false);
        }
        LinearLayout comparison = new LinearLayout(mContent.getContext());
        comparison.setOrientation(LinearLayout.VERTICAL);
        A2uiComponent tabs = node(root, "tabs-route", ComponentType.TABS);
        A2uiComponent routes = node(root, "list-route", ComponentType.LIST);
        LinearLayout toolbar = new LinearLayout(mContent.getContext());
        toolbar.setBaselineAligned(false);
        toolbar.setGravity(Gravity.CENTER_VERTICAL);
        right.addView(toolbar);
        if (routes != null) toolbar.addView(text(routes.getTitle(), 19, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        if (tabs != null) {
            LinearLayout tabBar = new LinearLayout(mContent.getContext());
            toolbar.addView(tabBar, new LinearLayout.LayoutParams(0, -2, 1));
            for (A2uiComponent tab : tabs.getChildren()) {
                boolean stops = "tab-stops".equals(tab.getId());
                if (tab.getType() != ComponentType.TEXT
                        || (!stops && !"tab-route".equals(tab.getId()))) continue;
                Button button = chip(tabBar, tab.getTitle(), MINT);
                button.setSelected(stops == mStops);
                button.setEnabled(!readOnly);
                button.setOnClickListener(view -> {
                    mStops = stops;
                    for (int i = 0; i < tabBar.getChildCount(); i++) {
                        tabBar.getChildAt(i).setSelected(tabBar.getChildAt(i) == view);
                    }
                    compare(comparison, routes, mStops);
                });
            }
        }
        right.addView(comparison, new LinearLayout.LayoutParams(-1, -2));
        compare(comparison, routes, mStops);
        if (node(root, "divider-route", ComponentType.DIVIDER) != null) {
            View line = new View(mContent.getContext());
            line.setBackgroundColor(0xff426477);
            right.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
        }
        slider(right, node(root, "slider-detour", ComponentType.SLIDER), readOnly, false,
                () -> compare(comparison, routes, mStops));
    }

    private void compare(LinearLayout comparison, @Nullable A2uiComponent routes, boolean stops) {
        comparison.removeAllViews();
        if (routes == null) return;
        for (A2uiComponent row : routes.getChildren()) {
            if (row.getType() != ComponentType.ROW) continue;
            boolean direct = "row-route-1".equals(row.getId());
            boolean overLimit = !direct && mDetour < DiceChapter.DINNER_DETOUR_MINUTES;
            String badge = direct ? "Fastest" : overLimit ? "Over " + mDetour + " min limit"
                    : "Dinner";
            featureRow(comparison, row, direct ? "↗" : "◆", badge,
                    direct ? MINT : overLimit ? MUTED : GOLD, stops);
        }
        if (routes.getSubtitle() != null) {
            contextCard(comparison, "Arrival window", routes.getSubtitle(), MINT, 0xff1c3c46);
        }
    }

    private void arrival(A2uiComponent root, LinearLayout left, LinearLayout right,
            boolean readOnly, @Nullable Reservation reservation, A2uiActionBinder binder) {
        List<ArtworkSlideshow.Slide> slides = new ArrayList<>();
        addSlide(slides, root, "slides-samsung", R.drawable.dice_poi_samsung);
        addSlide(slides, root, "slides-target", R.drawable.dice_poi_target);
        addSlide(slides, root, "slides-food-court", R.drawable.dice_poi_food_court);
        if (!slides.isEmpty()) {
            LinearLayout gallery = new LinearLayout(mContent.getContext());
            gallery.setOrientation(LinearLayout.VERTICAL);
            left.addView(gallery, new LinearLayout.LayoutParams(-1, 0, 1));
            FrameLayout artwork = addMediaStage(gallery);
            ImageView foreground = image(0);
            foreground.setScaleType(ImageView.ScaleType.CENTER_CROP);
            artwork.addView(foreground, new FrameLayout.LayoutParams(-1, -1));
            LinearLayout captionPanel = mediaCaption(artwork);
            TextView title = addText(captionPanel, "", 20, true);
            TextView caption = addText(captionPanel, "", 14, false);
            TextView credit = text("", 14, false);
            TextView counter = addText(captionPanel, "", 14, false);
            counter.setTextColor(LILAC);
            mSlideshow = new ArtworkSlideshow(gallery, image(0), foreground, title, caption,
                    credit, counter, () -> true, true);
            mSlideshow.show(slides);
        }
        A2uiComponent card = node(root, "tile-store-1", ComponentType.CARD);
        if (card == null) return;
        Reservation current = reservation != null ? reservation : reservation();
        boolean locked = readOnly || reservation != null;
        summary(right, card.getTitle(), card.getSubtitle(), 22);
        LinearLayout customer = null;
        for (A2uiComponent field : card.getChildren()) {
            switch (field.getType()) {
                case DATE_TIME_INPUT -> {
                    if ("appointment-slot".equals(field.getId())) {
                        time(right, field, current.slot(), locked);
                    }
                }
                case CHOICE_PICKER -> {
                    if ("appointment-option".equals(field.getId())) {
                        choice(right, field, current, locked);
                    }
                }
                case TEXT_FIELD -> {
                    if ("appointment-name".equals(field.getId())) {
                        if (customer == null) customer = inlineFormRow(right, 40);
                        name(customer, field, current.name(), locked);
                    }
                }
                case CHECK_BOX -> {
                    if (!"appointment-trade-in".equals(field.getId())) break;
                    CheckBox trade = new CheckBox(mContent.getContext());
                    trade.setTag(field.getId());
                    trade.setText(field.getTitle());
                    trade.setTextColor(INK);
                    trade.setTextSize(14);
                    trade.setChecked(current.tradeIn());
                    trade.setEnabled(!locked);
                    trade.setOnCheckedChangeListener((view, checked) -> mTradeIn = checked);
                    trade.setButtonTintList(ColorStateList.valueOf(LILAC));
                    if (customer == null) customer = inlineFormRow(right, 40);
                    customer.addView(trade, new LinearLayout.LayoutParams(-2, dp(40)));
                }
                default -> { }
            }
        }
        A2uiComponent checkout = node(root, DiceChapter.CHECKOUT, ComponentType.BUTTON);
        if (checkout != null) action(right, checkout, binder, LILAC);
    }

    private void time(LinearLayout parent, A2uiComponent field, int slot, boolean readOnly) {
        LinearLayout slots = formChoices(parent, field.getTitle());
        choices(slots, field.getId(), slot, readOnly, value -> mSlot = value,
                "6:00 PM", "6:30 PM", "7:00 PM");
    }

    private void choice(LinearLayout parent, A2uiComponent field, Reservation current,
            boolean readOnly) {
        LinearLayout specs = formChoices(parent, field.getTitle() + " · A11+");
        choices(specs, field.getId(), current.option(), readOnly, value -> mOption = value,
                "Wi-Fi", "5G");
        choices(specs, field.getId() + "-storage", current.storage(), readOnly,
                value -> mStorage = value, "64 GB", "128 GB");
    }

    private void choices(LinearLayout parent, String id, int selected, boolean readOnly,
            IntConsumer select, String... labels) {
        LinearLayout row = new LinearLayout(mContent.getContext());
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, labels.length);
        params.leftMargin = dp(6);
        parent.addView(row, params);
        for (int i = 0; i < labels.length; i++) {
            int index = i;
            Button option = chip(row, labels[i], LILAC);
            option.setTag(id + ":" + i);
            option.setSelected(i == selected);
            option.setEnabled(!readOnly);
            option.setOnClickListener(view -> {
                select.accept(index);
                for (int j = 0; j < row.getChildCount(); j++) {
                    row.getChildAt(j).setSelected(j == index);
                }
            });
        }
    }

    private void name(LinearLayout parent, A2uiComponent field, String name, boolean readOnly) {
        EditText edit = new EditText(mContent.getContext());
        edit.setTag(field.getId());
        edit.setSingleLine();
        edit.setTextSize(14);
        edit.setTextColor(INK);
        edit.setHintTextColor(MUTED);
        edit.setHint(field.getTitle());
        edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        edit.setEnabled(!readOnly);
        edit.setText(name);
        if (!readOnly) mNameField = edit;
        edit.setPadding(dp(10), 0, dp(10), 0);
        edit.setBackground(cardBackground(0xff0d1b2a, 0xff4c5772, 8));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(36), 1);
        if (parent.getChildCount() > 0) params.leftMargin = dp(6);
        parent.addView(edit, params);
    }

    private LinearLayout formChoices(LinearLayout parent, String title) {
        LinearLayout row = inlineFormRow(parent, 40);
        TextView label = text(title, 14, true);
        label.setTextColor(LILAC);
        row.addView(label, new LinearLayout.LayoutParams(dp(94), -2));
        return row;
    }

    private LinearLayout inlineFormRow(LinearLayout parent, int height) {
        LinearLayout row = new LinearLayout(mContent.getContext());
        row.setBaselineAligned(false);
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(height));
        params.topMargin = dp(5);
        parent.addView(row, params);
        return row;
    }

    private void charge(A2uiComponent root, LinearLayout left, LinearLayout right,
            boolean readOnly, A2uiActionBinder binder) {
        A2uiComponent video = node(root, "video-coffee", ComponentType.VIDEO);
        if (video != null) {
            FrameLayout stage = addMediaStage(left);
            ImageView poster = image(R.drawable.dice_coffee_poster);
            poster.setScaleType(ImageView.ScaleType.CENTER_CROP);
            stage.addView(poster, new FrameLayout.LayoutParams(-1, -1));
            mVideo = new VideoView(mContent.getContext());
            mVideo.setVisibility(View.INVISIBLE);
            stage.addView(mVideo, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
            FrameLayout overlay = new FrameLayout(mContent.getContext());
            mVideoOverlay = overlay;
            stage.addView(overlay, new FrameLayout.LayoutParams(-1, -1));
            Button play = button("Play bundled clip");
            styleButton(play, GOLD, true);
            A2uiActionPolicy.Decision decision = binder.decisionFor(video);
            play.setEnabled(!readOnly && decision == A2uiActionPolicy.Decision.ALLOW);
            play.setOnClickListener(view -> binder.onInvoke(video));
            overlay.addView(play, new FrameLayout.LayoutParams(-2, dp(44), Gravity.CENTER));
            LinearLayout caption = mediaCaption(overlay);
            summary(caption, video.getTitle(), video.getSubtitle(), 20);
            Button stop = button("Stop video");
            mVideoStop = stop;
            styleButton(stop, GOLD, true);
            stop.setVisibility(View.GONE);
            stop.setOnClickListener(view -> stopVideo());
            FrameLayout.LayoutParams stopParams = new FrameLayout.LayoutParams(
                    -2, dp(40), Gravity.BOTTOM | Gravity.END);
            stopParams.setMargins(dp(8), dp(8), dp(8), dp(8));
            stage.addView(stop, stopParams);
        }
        A2uiComponent audio = node(root, "audio-coffee", ComponentType.AUDIO_PLAYER);
        if (audio != null) action(left, audio, binder, null);
        A2uiComponent chargers = node(root, "list-chargers", ComponentType.LIST);
        if (chargers != null) {
            LinearLayout nearby = new LinearLayout(mContent.getContext());
            nearby.setOrientation(LinearLayout.VERTICAL);
            right.addView(nearby, new LinearLayout.LayoutParams(-1, -2));
            addText(nearby, chargers.getTitle(), 19, true);
            for (A2uiComponent row : chargers.getChildren()) {
                if (row.getType() == ComponentType.ROW) {
                    boolean nearest = "row-charger-1".equals(row.getId());
                    featureRow(nearby, row, "⚡", nearest ? "Nearest" : "Alternate",
                            nearest ? GOLD : MINT, false);
                }
            }
            if (chargers.getSubtitle() != null) {
                contextCard(nearby, "Before you plug in", chargers.getSubtitle(), GOLD, 0xff3a363b);
            }
        }
        slider(right, node(root, "slider-charge", ComponentType.SLIDER), readOnly, true, null);
    }

    void play(A2uiComponent component, DemoMediaController media) {
        if (component.getType() == ComponentType.VIDEO && mVideo != null) {
            showVideo(true);
            media.playVideo(mVideo, R.raw.bbb_passenger);
        } else if (component.getType() == ComponentType.AUDIO_PLAYER) {
            showVideo(false);
            media.toggleAudio();
        } else {
            return;
        }
        mPlaying = media;
    }

    private void stopVideo() {
        if (mPlaying != null) {
            mPlaying.stop();
            mPlaying = null;
        }
        showVideo(false);
    }

    private void showVideo(boolean playing) {
        if (mVideo == null || mVideoOverlay == null || mVideoStop == null) return;
        mVideo.setVisibility(playing ? View.VISIBLE : View.INVISIBLE);
        mVideoOverlay.setVisibility(playing ? View.GONE : View.VISIBLE);
        mVideoStop.setVisibility(playing ? View.VISIBLE : View.GONE);
    }

    private void slider(LinearLayout parent, @Nullable A2uiComponent component, boolean readOnly,
            boolean charge, @Nullable Runnable onChange) {
        if (component == null) return;
        LinearLayout row = inlineFormRow(parent, 30);
        String units = charge ? "%" : " min";
        TextView label = addText(row, component.getTitle() + " · "
                + (charge ? mCharge : mDetour) + units, 15, true);
        SeekBar slider = new SeekBar(mContent.getContext());
        slider.setTag(component.getId());
        slider.setContentDescription(component.getTitle());
        slider.setProgressDrawable(sliderTrack(charge ? GOLD : MINT));
        slider.setMin(charge ? 50 : 0);
        slider.setMax(charge ? 100 : 20);
        slider.setProgress(charge ? mCharge : mDetour);
        slider.setEnabled(!readOnly);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (charge) mCharge = value;
                else mDetour = value;
                label.setText(component.getTitle() + " · " + value + units);
                if (onChange != null) onChange.run();
            }

            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        row.addView(slider, new LinearLayout.LayoutParams(0, dp(30), 1));
    }

    private LayerDrawable sliderTrack(int accent) {
        LayerDrawable track = new LayerDrawable(new Drawable[]{
                cardBackground(SLIDER_TRACK, 0, 3),
                new ClipDrawable(cardBackground(accent, 0, 3), Gravity.START,
                        ClipDrawable.HORIZONTAL)
        });
        track.setId(0, android.R.id.background);
        track.setId(1, android.R.id.progress);
        for (int layer = 0; layer < track.getNumberOfLayers(); layer++) {
            track.setLayerHeight(layer, dp(6));
            track.setLayerGravity(layer, Gravity.FILL_HORIZONTAL | Gravity.CENTER_VERTICAL);
        }
        return track;
    }

    private void live(A2uiComponent root, LinearLayout left, LinearLayout right) {
        int groupCount = 0;
        LinearLayout row = null;
        int cards = 0;
        for (A2uiComponent node : root.getChildren()) {
            switch (node.getType()) {
                case LIST:
                    if (groupCount++ < 2) list(right, node);
                    break;
                case CARD:
                case CHECK_BOX:
                case BUTTON:
                    if (cards % 3 == 0) {
                        row = new LinearLayout(mContent.getContext());
                        left.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
                    }
                    cards++;
                    LinearLayout tile = panel();
                    row.addView(tile, new LinearLayout.LayoutParams(0, -1, 1));
                    summary(tile, node.getTitle(), node.getSubtitle(), 14);
                    break;
                default:
                    break;
            }
        }
        if (cards == 0) left.setVisibility(View.GONE);
    }

    private void list(LinearLayout parent, A2uiComponent list) {
        addText(parent, list.getTitle(), 17, true);
        int count = 0;
        for (A2uiComponent row : list.getChildren()) {
            if (row.getType() == ComponentType.ROW && count++ < 3) {
                summary(parent, row.getTitle(), row.getSubtitle(), 15);
            }
        }
    }

    private void featureRow(LinearLayout parent, A2uiComponent component, String glyph,
            String badge, int accent, boolean subtitleFirst) {
        LinearLayout row = new LinearLayout(mContent.getContext());
        row.setBaselineAligned(false);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(3), dp(8), dp(3));
        row.setBackground(cardBackground(0xff1c3349, 0xff354d65, 12));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(52));
        params.topMargin = dp(6);
        parent.addView(row, params);
        TextView icon = text(glyph, 21, true);
        icon.setTextColor(accent);
        icon.setGravity(Gravity.CENTER);
        icon.setBackground(cardBackground(0xff294357, 0, 10));
        row.addView(icon, new LinearLayout.LayoutParams(dp(32), dp(32)));
        LinearLayout copy = new LinearLayout(mContent.getContext());
        copy.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0, -2, 1);
        copyParams.leftMargin = dp(8);
        copyParams.rightMargin = dp(8);
        row.addView(copy, copyParams);
        String title = component.getTitle();
        String subtitle = component.getSubtitle();
        int split = title == null ? -1 : title.lastIndexOf(" · ");
        String name = split < 0 ? title : title.substring(0, split);
        if (subtitleFirst && subtitle != null) summary(copy, subtitle, name, 17);
        else summary(copy, name, subtitle, 17);
        LinearLayout end = new LinearLayout(mContent.getContext());
        end.setOrientation(LinearLayout.VERTICAL);
        end.setGravity(Gravity.END);
        row.addView(end);
        if (split >= 0) addText(end, title.substring(split + 3), 22, true).setTextColor(accent);
        TextView tag = addText(end, badge, 14, true);
        tag.setPadding(dp(7), dp(2), dp(7), dp(2));
        tag.setTextColor(accent);
        tag.setBackground(cardBackground(0xff294357, 0, 8));
    }

    private void contextCard(LinearLayout parent, String title, String subtitle, int accent,
            int fill) {
        LinearLayout context = new LinearLayout(mContent.getContext());
        context.setOrientation(LinearLayout.VERTICAL);
        context.setPadding(dp(10), dp(3), dp(10), dp(3));
        context.setBackground(cardBackground(fill, 0, 10));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = dp(4);
        params.bottomMargin = dp(2);
        parent.addView(context, params);
        if (mContent.getResources().getConfiguration().screenHeightDp > 600) {
            addText(context, title, 15, true).setTextColor(accent);
        }
        addText(context, subtitle, 14, false);
    }

    private void action(LinearLayout parent, A2uiComponent component, A2uiActionBinder binder,
            @Nullable Integer accent) {
        Button button = button(component.getTitle());
        if (accent != null) styleButton(button, accent, true);
        button.setTag(component.getId());
        A2uiActionPolicy.Decision decision = binder.decisionFor(component);
        button.setEnabled(decision != null && decision != A2uiActionPolicy.Decision.REFUSE);
        button.setOnClickListener(view -> binder.onInvoke(component));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, dp(40));
        params.topMargin = dp(5);
        parent.addView(button, params);
    }

    private void addSlide(List<ArtworkSlideshow.Slide> slides, A2uiComponent root, String id,
            int art) {
        A2uiComponent image = node(root, id, ComponentType.IMAGE);
        if (image != null && image.getTitle() != null) {
            slides.add(new ArtworkSlideshow.Slide(art, image.getTitle(), image.getSubtitle(), null));
        }
    }

    @Nullable
    private static A2uiComponent node(@Nullable A2uiComponent root, String id, ComponentType type) {
        A2uiComponent match = A2uiCarUiActivity.findRendered(root, id);
        return match != null && match.getType() == type ? match : null;
    }

    private void summary(LinearLayout parent, @Nullable String title, @Nullable String subtitle,
            int size) {
        addText(parent, title, size, true);
        if (subtitle != null) addText(parent, subtitle, 14, false);
    }

    private TextView addText(LinearLayout parent, @Nullable CharSequence value, int size,
            boolean emphatic) {
        TextView view = text(value, size, emphatic);
        parent.addView(view);
        return view;
    }

    private TextView text(@Nullable CharSequence value, int size, boolean emphatic) {
        TextView text = new TextView(mContent.getContext());
        text.setText(value);
        text.setTextColor(emphatic ? INK : MUTED);
        text.setTextSize(size);
        text.setIncludeFontPadding(false);
        if (emphatic) text.setTypeface(null, Typeface.BOLD);
        text.setSingleLine();
        text.setEllipsize(TextUtils.TruncateAt.END);
        return text;
    }

    private Button button(@Nullable CharSequence title) {
        Button button = new Button(mContent.getContext());
        button.setText(title);
        button.setTextSize(14);
        button.setTextColor(INK);
        button.setAllCaps(false);
        button.setSingleLine();
        button.setEllipsize(TextUtils.TruncateAt.END);
        button.setGravity(Gravity.CENTER_VERTICAL | Gravity.START);
        button.setBackgroundTintList(new ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled},
                        new int[]{android.R.attr.state_selected}, new int[]{}},
                new int[]{0xff2a4758, 0xff237c79, 0xff365b6e}));
        return button;
    }

    private Button chip(LinearLayout row, CharSequence title, int accent) {
        Button chip = button(title);
        styleButton(chip, accent, false);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(36), 1);
        if (row.getChildCount() > 0) params.leftMargin = dp(5);
        row.addView(chip, params);
        return chip;
    }

    private void styleButton(Button button, int accent, boolean primary) {
        int[][] states = {new int[]{-android.R.attr.state_enabled, android.R.attr.state_selected},
                new int[]{-android.R.attr.state_enabled}, new int[]{android.R.attr.state_selected},
                new int[]{}};
        button.setBackground(new android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(0x557b96ad), cardBackground(0xffffffff, 0, 9), null));
        button.setBackgroundTintList(new ColorStateList(states, new int[]{
                0xff40556b, 0xff26364a, accent, primary ? accent : 0xff2a4157}));
        button.setTextColor(new ColorStateList(states, new int[]{
                INK, MUTED, SURFACE, primary ? SURFACE : INK}));
        button.setTypeface(null, Typeface.BOLD);
        button.setGravity(Gravity.CENTER);
        button.setPadding(dp(8), 0, dp(8), 0);
    }

    private FrameLayout addMediaStage(LinearLayout parent) {
        FrameLayout stage = new FrameLayout(mContent.getContext());
        stage.setBackground(cardBackground(0xff101e30, 0, 10));
        stage.setClipToOutline(true);
        parent.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
        return stage;
    }

    private LinearLayout mediaCaption(FrameLayout stage) {
        LinearLayout caption = new LinearLayout(mContent.getContext());
        caption.setOrientation(LinearLayout.VERTICAL);
        caption.setPadding(dp(12), dp(6), dp(12), dp(6));
        caption.setBackgroundColor(0xe0122030);
        stage.addView(caption, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        return caption;
    }

    private ImageView image(int art) {
        ImageView image = new ImageView(mContent.getContext());
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (art != 0) image.setImageResource(art);
        return image;
    }

    private LinearLayout panel() {
        LinearLayout panel = new LinearLayout(mContent.getContext());
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(12), dp(7), dp(12), dp(7));
        panel.setBackground(cardBackground(SURFACE, 0xff344d65, 14));
        return panel;
    }

    private GradientDrawable cardBackground(int fill, int stroke, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(fill);
        if (stroke != 0) background.setStroke(dp(1), stroke);
        background.setCornerRadius(dp(radius));
        return background;
    }

    private int dp(int value) {
        return Math.round(value * mContent.getResources().getDisplayMetrics().density);
    }
}
