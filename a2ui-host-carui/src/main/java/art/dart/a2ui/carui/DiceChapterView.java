package art.dart.a2ui.carui;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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

final class DiceChapterView {
    private static final int INK = 0xffebf6fb;
    private static final int MUTED = 0xffbdd5e3;
    private static final int ACCENT = 0xff8ee8d4;
    private static final String[] OPTIONS = {"A11+ · Wi-Fi", "A11+ · cellular"};

    private final LinearLayout mContent;
    @Nullable private ArtworkSlideshow mSlideshow;
    @Nullable private AlertDialog mPicker;
    @Nullable private VideoView mVideo;
    @Nullable private Button mVideoPlay;
    @Nullable private DemoMediaController mPlaying;
    private boolean mStops;
    private int mDetour = 10;
    private int mCharge = 80;
    private int mHour = 18;
    private int mMinute = 30;
    private int mOption;
    private boolean mTradeIn;
    private String mName = "";
    @Nullable private EditText mNameField;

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
        if (mPicker != null) {
            mPicker.dismiss();
            mPicker = null;
        }
        if (mPlaying != null) {
            mPlaying.stop();
            mPlaying = null;
        }
        mVideo = null;
        mVideoPlay = null;
    }

    void reset() {
        clear();
        mStops = false;
        mDetour = 10;
        mCharge = 80;
        mHour = 18;
        mMinute = 30;
        mOption = 0;
        mTradeIn = false;
        mName = "";
    }

    boolean render(@Nullable A2uiComponent root, boolean parked, @Nullable DiceChapter chapter,
            boolean readOnly, A2uiActionBinder binder) {
        clear();
        mContent.removeAllViews();
        A2uiComponent hero = node(root, "route-hero", ComponentType.TEXT);
        if (hero == null) return false;
        LinearLayout heading = panel();
        LinearLayout headline = new LinearLayout(mContent.getContext());
        if (node(root, "hero-icon", ComponentType.ICON) != null && chapter != null) {
            TextView icon = text(switch (chapter) {
                case ROUTE -> "↗";
                case ARRIVAL -> "◎";
                case CHARGE -> "⚡";
            }, parked ? 25 : 38, true);
            icon.setTextColor(ACCENT);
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
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, 0, 1);
        params.topMargin = dp(6);
        mContent.addView(body, params);
        LinearLayout left = panel();
        LinearLayout right = panel();
        body.addView(left, new LinearLayout.LayoutParams(0, -1, 1.1f));
        LinearLayout.LayoutParams other = new LinearLayout.LayoutParams(0, -1, 1);
        other.leftMargin = dp(6);
        body.addView(right, other);
        if (chapter == null) {
            live(root, left, right);
        } else {
            switch (chapter) {
                case ROUTE -> route(root, left, right, readOnly);
                case ARRIVAL -> arrival(root, left, right, readOnly, binder);
                case CHARGE -> charge(root, left, right, readOnly, binder);
            }
        }
        return true;
    }

    private void route(A2uiComponent root, LinearLayout left, LinearLayout right,
            boolean readOnly) {
        A2uiComponent map = node(root, "map-route", ComponentType.IMAGE);
        if (map != null) {
            ImageView graphic = image(R.drawable.dice_route_map);
            graphic.setContentDescription(map.getTitle());
            left.addView(graphic, new LinearLayout.LayoutParams(-1, 0, 1));
            addText(left, "Hudson Yards   →   Court Square Diner   →   Queens Center", 14, true);
            addText(left, map.getSubtitle(), 14, false);
        }
        LinearLayout comparison = new LinearLayout(mContent.getContext());
        comparison.setOrientation(LinearLayout.VERTICAL);
        A2uiComponent tabs = node(root, "tabs-route", ComponentType.TABS);
        A2uiComponent routes = node(root, "list-route", ComponentType.LIST);
        if (tabs != null) {
            LinearLayout tabBar = new LinearLayout(mContent.getContext());
            right.addView(tabBar);
            for (A2uiComponent tab : tabs.getChildren()) {
                boolean stops = "tab-stops".equals(tab.getId());
                if (tab.getType() != ComponentType.TEXT
                        || (!stops && !"tab-route".equals(tab.getId()))) continue;
                Button button = button(tab.getTitle());
                tabBar.addView(button, new LinearLayout.LayoutParams(0, dp(40), 1));
                button.setSelected(stops == mStops);
                button.setEnabled(!readOnly);
                button.setOnClickListener(view -> {
                    mStops = stops;
                    for (int i = 0; i < tabBar.getChildCount(); i++) {
                        tabBar.getChildAt(i).setSelected(tabBar.getChildAt(i) == view);
                    }
                    compare(comparison, routes);
                });
            }
        }
        right.addView(comparison, new LinearLayout.LayoutParams(-1, 0, 1));
        compare(comparison, routes);
        if (node(root, "divider-route", ComponentType.DIVIDER) != null) {
            View line = new View(mContent.getContext());
            line.setBackgroundColor(0xff426477);
            right.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
        }
        slider(right, node(root, "slider-detour", ComponentType.SLIDER), readOnly, false);
    }

    private void compare(LinearLayout comparison, @Nullable A2uiComponent routes) {
        comparison.removeAllViews();
        if (routes == null) return;
        addText(comparison, mStops ? "Stops on this trip" : routes.getTitle(), 19, true);
        for (A2uiComponent row : routes.getChildren()) {
            if (row.getType() != ComponentType.ROW) continue;
            LinearLayout line = featureRow(comparison);
            summary(line, mStops ? row.getSubtitle() : row.getTitle(),
                    mStops ? row.getTitle() : row.getSubtitle(), 18);
        }
    }

    private void arrival(A2uiComponent root, LinearLayout left, LinearLayout right,
            boolean readOnly, A2uiActionBinder binder) {
        List<ArtworkSlideshow.Slide> slides = new ArrayList<>();
        addSlide(slides, root, "slides-samsung", R.drawable.dice_poi_samsung);
        addSlide(slides, root, "slides-target", R.drawable.dice_poi_target);
        addSlide(slides, root, "slides-food-court", R.drawable.dice_poi_food_court);
        if (!slides.isEmpty()) {
            LinearLayout gallery = new LinearLayout(mContent.getContext());
            gallery.setOrientation(LinearLayout.VERTICAL);
            left.addView(gallery, new LinearLayout.LayoutParams(-1, 0, 1));
            FrameLayout artwork = new FrameLayout(mContent.getContext());
            gallery.addView(artwork, new LinearLayout.LayoutParams(-1, 0, 1));
            ImageView foreground = image(0);
            artwork.addView(foreground, new FrameLayout.LayoutParams(-1, -1));
            TextView title = addText(gallery, "", 18, true);
            TextView caption = addText(gallery, "", 14, false);
            TextView credit = text("", 14, false);
            TextView counter = addText(gallery, "", 14, false);
            mSlideshow = new ArtworkSlideshow(gallery, image(0), foreground, title, caption,
                    credit, counter, () -> true);
            mSlideshow.show(slides);
        }
        A2uiComponent card = node(root, "tile-store-1", ComponentType.CARD);
        if (card == null) return;
        summary(right, card.getTitle(), card.getSubtitle(), 18);
        for (A2uiComponent field : card.getChildren()) {
            switch (field.getType()) {
                case DATE_TIME_INPUT -> {
                    if ("appointment-slot".equals(field.getId())) time(right, field, readOnly);
                }
                case CHOICE_PICKER -> {
                    if ("appointment-option".equals(field.getId())) choice(right, field, readOnly);
                }
                case TEXT_FIELD -> {
                    if ("appointment-name".equals(field.getId())) name(right, field, readOnly);
                }
                case CHECK_BOX -> {
                    if (!"appointment-trade-in".equals(field.getId())) break;
                    CheckBox trade = new CheckBox(mContent.getContext());
                    trade.setText(field.getTitle());
                    trade.setTextColor(INK);
                    trade.setTextSize(14);
                    trade.setChecked(!readOnly && mTradeIn);
                    trade.setEnabled(!readOnly);
                    trade.setOnCheckedChangeListener((view, checked) -> mTradeIn = checked);
                    right.addView(trade, new LinearLayout.LayoutParams(-1, 0, 1));
                }
                default -> { }
            }
        }
        A2uiComponent checkout = node(root, DiceChapter.CHECKOUT, ComponentType.BUTTON);
        if (checkout != null) action(right, checkout, binder);
    }

    private void time(LinearLayout parent, A2uiComponent field, boolean readOnly) {
        Button control = button(field.getTitle() + " · " + (readOnly ? field.getSubtitle() : slot()));
        parent.addView(control, new LinearLayout.LayoutParams(-1, 0, 1));
        control.setEnabled(!readOnly);
        control.setOnClickListener(view -> {
            mPicker = new TimePickerDialog(mContent.getContext(), (picker, hour, minute) -> {
                mHour = hour;
                mMinute = minute;
                control.setText(field.getTitle() + " · " + slot());
            }, mHour, mMinute, false);
            mPicker.show();
        });
    }

    private String slot() {
        return String.format(java.util.Locale.US, "%d:%02d %s", (mHour + 11) % 12 + 1,
                mMinute, mHour < 12 ? "AM" : "PM");
    }

    private void choice(LinearLayout parent, A2uiComponent field, boolean readOnly) {
        Button control = button(readOnly ? field.getSubtitle() : OPTIONS[mOption]);
        parent.addView(control, new LinearLayout.LayoutParams(-1, 0, 1));
        control.setEnabled(!readOnly);
        control.setOnClickListener(view -> {
            mPicker = new AlertDialog.Builder(mContent.getContext()).setTitle(field.getTitle())
                    .setSingleChoiceItems(OPTIONS, mOption, (dialog, which) -> {
                        mOption = which;
                        control.setText(OPTIONS[which]);
                        dialog.dismiss();
                    }).show();
        });
    }

    private void name(LinearLayout parent, A2uiComponent field, boolean readOnly) {
        EditText edit = new EditText(mContent.getContext());
        edit.setSingleLine();
        edit.setTextSize(14);
        edit.setTextColor(INK);
        edit.setHintTextColor(MUTED);
        edit.setHint(field.getTitle());
        edit.setFilters(new InputFilter[]{new InputFilter.LengthFilter(40)});
        edit.setInputType(android.text.InputType.TYPE_CLASS_TEXT
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS);
        edit.setEnabled(!readOnly);
        if (!readOnly) {
            edit.setText(mName);
            mNameField = edit;
        }
        parent.addView(edit, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private void charge(A2uiComponent root, LinearLayout left, LinearLayout right,
            boolean readOnly, A2uiActionBinder binder) {
        A2uiComponent video = node(root, "video-coffee", ComponentType.VIDEO);
        if (video != null) {
            FrameLayout stage = new FrameLayout(mContent.getContext());
            left.addView(stage, new LinearLayout.LayoutParams(-1, 0, 1));
            stage.addView(image(R.drawable.demo_media_poster), new FrameLayout.LayoutParams(-1, -1));
            mVideo = new VideoView(mContent.getContext());
            mVideo.setVisibility(View.INVISIBLE);
            stage.addView(mVideo, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
            Button play = button("Play bundled clip");
            mVideoPlay = play;
            A2uiActionPolicy.Decision decision = binder.decisionFor(video);
            play.setEnabled(!readOnly && decision == A2uiActionPolicy.Decision.ALLOW);
            play.setOnClickListener(view -> binder.onInvoke(video));
            stage.addView(play, new FrameLayout.LayoutParams(-2, dp(44), Gravity.CENTER));
            addText(left, video.getSubtitle(), 14, false);
        }
        A2uiComponent audio = node(root, "audio-coffee", ComponentType.AUDIO_PLAYER);
        if (audio != null) action(left, audio, binder);
        A2uiComponent chargers = node(root, "list-chargers", ComponentType.LIST);
        if (chargers != null) {
            LinearLayout nearby = new LinearLayout(mContent.getContext());
            nearby.setOrientation(LinearLayout.VERTICAL);
            right.addView(nearby, new LinearLayout.LayoutParams(-1, 0, 1));
            addText(nearby, chargers.getTitle(), 19, true);
            for (A2uiComponent row : chargers.getChildren()) {
                if (row.getType() == ComponentType.ROW) {
                    summary(featureRow(nearby), row.getTitle(), row.getSubtitle(), 18);
                }
            }
        }
        slider(right, node(root, "slider-charge", ComponentType.SLIDER), readOnly, true);
    }

    void play(A2uiComponent component, DemoMediaController media) {
        if (component.getType() == ComponentType.VIDEO && mVideo != null && mVideoPlay != null) {
            mVideo.setVisibility(View.VISIBLE);
            mVideoPlay.setVisibility(View.GONE);
            media.playVideo(mVideo, R.raw.bbb_passenger);
        } else if (component.getType() == ComponentType.AUDIO_PLAYER) {
            if (mVideo != null && mVideoPlay != null) {
                mVideo.setVisibility(View.INVISIBLE);
                mVideoPlay.setVisibility(View.VISIBLE);
            }
            media.toggleAudio();
        } else {
            return;
        }
        mPlaying = media;
    }

    private void slider(LinearLayout parent, @Nullable A2uiComponent component, boolean readOnly,
            boolean charge) {
        if (component == null) return;
        String units = charge ? "%" : " min";
        TextView label = addText(parent, component.getTitle() + " · "
                + (charge ? mCharge : mDetour) + units, 15, true);
        SeekBar slider = new SeekBar(mContent.getContext());
        slider.setContentDescription(component.getTitle());
        slider.setMin(charge ? 50 : 0);
        slider.setMax(charge ? 100 : 20);
        slider.setProgress(charge ? mCharge : mDetour);
        slider.setEnabled(!readOnly);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                if (charge) mCharge = value;
                else mDetour = value;
                label.setText(component.getTitle() + " · " + value + units);
            }

            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        parent.addView(slider, new LinearLayout.LayoutParams(-1, dp(30)));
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

    private LinearLayout featureRow(LinearLayout parent) {
        LinearLayout row = panel();
        row.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, 0, 1);
        params.topMargin = dp(5);
        params.bottomMargin = dp(3);
        parent.addView(row, params);
        return row;
    }

    private void action(LinearLayout parent, A2uiComponent component, A2uiActionBinder binder) {
        Button button = button(component.getTitle());
        button.setTag(component.getId());
        A2uiActionPolicy.Decision decision = binder.decisionFor(component);
        button.setEnabled(decision != null && decision != A2uiActionPolicy.Decision.REFUSE);
        button.setOnClickListener(view -> binder.onInvoke(component));
        parent.addView(button, new LinearLayout.LayoutParams(-1, dp(40)));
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

    private ImageView image(int art) {
        ImageView image = new ImageView(mContent.getContext());
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        if (art != 0) image.setImageResource(art);
        return image;
    }

    private LinearLayout panel() {
        LinearLayout panel = new LinearLayout(mContent.getContext());
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(10), dp(4), dp(10), dp(4));
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xff153346);
        background.setStroke(dp(1), 0xff30556b);
        background.setCornerRadius(dp(12));
        panel.setBackground(background);
        return panel;
    }

    private int dp(int value) {
        return Math.round(value * mContent.getResources().getDisplayMetrics().density);
    }
}
