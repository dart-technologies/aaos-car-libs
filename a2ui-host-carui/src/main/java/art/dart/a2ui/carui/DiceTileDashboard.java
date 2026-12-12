/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import art.dart.a2ui.model.A2uiComponent;
import art.dart.a2ui.model.ComponentType;
import art.dart.a2ui.policy.A2uiActionBinder;
import art.dart.a2ui.policy.A2uiActionPolicy;
import art.dart.a2ui.policy.A2uiVisibleTree;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class DiceTileDashboard {
    private final LinearLayout mContent;
    private final Map<A2uiComponent, CheckTile> mChecks = new IdentityHashMap<>();
    private boolean mHasTiles;

    private record CheckTile(LinearLayout panel, TextView icon, CheckBox check) {}
    private record Accent(String glyph, int color, int surface) {}

    private static final Accent CHECKLIST = new Accent("☷", 0xff98efbc, 0xff19392f);

    DiceTileDashboard(LinearLayout content) {
        mContent = content;
    }

    boolean render(A2uiComponent root, boolean parked, A2uiActionBinder binder,
            CarUiRenderer.CheckBoxState checks) {
        mChecks.clear();
        mHasTiles = false;
        mContent.removeAllViews();
        List<A2uiComponent> rows = A2uiVisibleTree.renderableRows(root);
        long tileCount = parked ? rows.stream().filter(DiceTileDashboard::isTile).count() : 0;
        int viewportWidth = mContent.getWidth();
        boolean wide = viewportWidth > 0 ? viewportWidth >= dp(900)
                : mContent.getResources().getConfiguration().screenWidthDp >= 900;
        int columns = (wide ? 3 : 2) + (tileCount > 6 ? 1 : 0);
        int rowCount = (int) ((tileCount + columns - 1) / columns);
        int gutter = rowCount > 2 ? 4 : 8;
        A2uiComponent next = null;
        if (parked) {
            for (A2uiComponent component : rows) {
                if (component.getType() == ComponentType.TEXT
                        && "route-next".equals(component.getId())) next = component;
            }
        }
        LinearLayout row = null;
        for (A2uiComponent component : rows) {
            if (component.getType() == ComponentType.TEXT && "route-hero".equals(component.getId())) {
                FittingPanel hero = new FittingPanel(parked ? 0xff193d54 : 0xff18334a, false,
                        parked ? (next == null ? 124 : 166) : 168, next != null);
                hero.addView(text(component.getTitle(), parked ? 52 : 64, true));
                if (component.getSubtitle() != null) {
                    hero.addView(text(component.getSubtitle(), 21, false));
                }
                if (next != null) {
                    hero.addView(text(next.getTitle(), 18, false));
                }
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1,
                        tileCount == 0 || next != null ? -2 : 0,
                        tileCount == 0 ? 0 : next != null ? .55f : .72f);
                params.setMargins(dp(gutter), dp(gutter), dp(gutter), dp(gutter));
                mContent.addView(hero, 0, params);
            } else if (parked && isTile(component)) {
                if (row == null || row.getChildCount() == columns) {
                    row = new LinearLayout(mContent.getContext());
                    mContent.addView(row, new LinearLayout.LayoutParams(-1, 0, 1));
                }
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
                params.setMargins(dp(gutter), dp(gutter), dp(gutter), dp(gutter));
                row.addView(tile(component, binder, checks), params);
                mHasTiles = true;
            }
        }
        return mContent.getChildCount() != 0;
    }

    private static boolean isTile(A2uiComponent component) {
        return component.getType() == ComponentType.CARD
                || component.getType() == ComponentType.CHECK_BOX
                || component.getType() == ComponentType.BUTTON;
    }

    boolean hasTiles() {
        return mHasTiles;
    }

    private View tile(A2uiComponent component, A2uiActionBinder binder,
            CarUiRenderer.CheckBoxState checks) {
        boolean checkbox = component.getType() == ComponentType.CHECK_BOX;
        Accent accent = checkbox ? CHECKLIST : accentFor(component.getId());
        LinearLayout tile = new FittingPanel(accent.surface(), true, 192, false);
        A2uiActionPolicy.Decision decision = binder.decisionFor(component);
        boolean actionable = decision != null && decision != A2uiActionPolicy.Decision.REFUSE;
        TextView icon = text(accent.glyph(), 44, true);
        icon.setGravity(Gravity.CENTER);
        icon.setTextColor(0xff14232b);
        icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        icon.setBackground(round(accent.color(), 34));
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(dp(68), dp(68));
        iconParams.bottomMargin = dp(12);
        tile.addView(icon, iconParams);
        if (checkbox) {
            CheckBox check = new CheckBox(mContent.getContext());
            check.setText(component.getTitle());
            check.setTextSize(30);
            check.setIncludeFontPadding(false);
            check.setEllipsize(TextUtils.TruncateAt.END);
            check.setButtonDrawable((Drawable) null);
            check.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            check.setTextColor(Color.WHITE);
            check.setPadding(0, 0, 0, 0);
            check.setMinHeight(0);
            check.setMinimumHeight(0);
            check.setEnabled(actionable);
            mChecks.put(component, new CheckTile(tile, icon, check));
            setChecked(component, checks.isChecked(component));
            if (actionable) check.setOnClickListener(v -> checks.onChecked(component,
                    check.isChecked()));
            if (actionable) tile.setOnClickListener(v -> check.performClick());
            tile.addView(check, new LinearLayout.LayoutParams(-1, -2));
        } else {
            tile.addView(text(component.getTitle(), 32, true));
            if (checks.isChecked(component)) {
                tile.setBackground(round(0xff285a43, 28));
            } else if ("tile-route-1".equals(component.getId())) {
                tile.setBackground(round(0xff205474, 28));
            }
            if (actionable) {
                tile.setFocusable(true);
                tile.setOnClickListener(v -> binder.onInvoke(component));
            }
        }
        String subtitle = component.getSubtitle();
        if (subtitle != null) tile.addView(text(subtitle, 18, false));
        return tile;
    }

    void setChecked(A2uiComponent component, boolean checked) {
        CheckTile widget = mChecks.get(component);
        if (widget == null) return;
        widget.check().setChecked(checked);
        widget.panel().setBackground(round(checked ? 0xff2c644a : CHECKLIST.surface(), 28));
        widget.icon().setText(checked ? "✓" : "☷");
    }

    private static Accent accentFor(String id) {
        String[] parts = id.split("-", 3);
        String kind = parts.length == 3 && "tile".equals(parts[0]) ? parts[1] : "";
        return switch (kind) {
            case "route" -> new Accent("➜", 0xff88d9ff, 0xff193b54);
            case "dinner" -> new Accent("♨", 0xffffbb83, 0xff4a3026);
            case "coffee" -> new Accent("♨", 0xfff5c99e, 0xff45362d);
            case "store" -> new Accent("▦", 0xfff9a9bc, 0xff472c40);
            case "parking" -> new Accent("P", 0xffadbeff, 0xff293653);
            case "walk" -> new Accent("↗", 0xff9ceada, 0xff1b3b39);
            case "checklist" -> CHECKLIST;
            case "charging" -> new Accent("ϟ", 0xffbdec9a, 0xff303e2c);
            case "weather" -> new Accent("☀", 0xffffd98b, 0xff453c29);
            case "info" -> new Accent("◷", 0xffd2bdff, 0xff3c3050);
            default -> new Accent("◆", 0xffbad8ec, 0xff263a48);
        };
    }

    private final class FittingPanel extends LinearLayout {
        private final boolean mHasGlyph;
        private final int mPreferredHeight;
        private final Map<TextView, Float> mTextSizes = new IdentityHashMap<>();
        private final boolean mKeepAllLines;

        FittingPanel(int color, boolean hasGlyph, int preferredHeight, boolean keepAllLines) {
            super(mContent.getContext());
            mHasGlyph = hasGlyph;
            mPreferredHeight = preferredHeight;
            mKeepAllLines = keepAllLines;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setBackground(round(color, 28));
        }

        @Override
        protected void onMeasure(int widthSpec, int heightSpec) {
            int height = MeasureSpec.getMode(heightSpec) == MeasureSpec.UNSPECIFIED
                    ? dp(mPreferredHeight) : MeasureSpec.getSize(heightSpec);
            if (mKeepAllLines) {
                boolean reservingSpace = MeasureSpec.getMode(heightSpec) != MeasureSpec.EXACTLY
                        && ((LayoutParams) getLayoutParams()).weight > 0;
                float scale = reservingSpace ? 0 : Math.min(1f, (float) height / dp(mPreferredHeight));
                if (measureHeroLines(widthSpec, scale) > height && scale > 0) {
                    measureHeroLines(widthSpec, 0);
                }
                super.onMeasure(widthSpec, heightSpec);
                return;
            }
            float scale = Math.min(1f, (float) height / dp(mPreferredHeight));
            boolean roomy = scale >= .8f && MeasureSpec.getSize(widthSpec) >= dp(280);
            int paddingX = dp(12 + 12 * scale);
            int paddingY = dp(roomy ? 10 * scale : 2);
            if (paddingX != getPaddingLeft() || paddingY != getPaddingTop()) {
                setPadding(paddingX, paddingY, paddingX, paddingY);
            }
            for (int i = 0; i < getChildCount(); i++) {
                TextView text = (TextView) getChildAt(i);
                float original = mTextSizes.computeIfAbsent(text, TextView::getTextSize);
                float size = original * scale;
                if (mHasGlyph && i == 0) {
                    LayoutParams params = (LayoutParams) text.getLayoutParams();
                    params.width = params.height = dp((roomy ? 68 : 52) * scale);
                    params.bottomMargin = dp(roomy ? 8 * scale : 2);
                } else {
                    int lines = mHasGlyph && roomy ? 2 : 1;
                    if (text.getMaxLines() != lines) text.setMaxLines(lines);
                    int width = MeasureSpec.getSize(widthSpec) - 2 * paddingX
                            - text.getCompoundPaddingLeft() - text.getCompoundPaddingRight();
                    float measured = text.getPaint().measureText(text.getText().toString());
                    if (lines == 1 && width > 0 && measured > 0 && text.getTextSize() > 0) {
                        float fit = text.getTextSize() * width / measured;
                        size = Math.min(size, fit);
                    }
                    size = Math.max(minimumTextSize(), size);
                }
                if (Math.abs(text.getTextSize() - size) > .1f) {
                    text.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
                }
            }
            int remaining = height - 2 * paddingY;
            int width = Math.max(0, MeasureSpec.getSize(widthSpec) - 2 * paddingX);
            for (int i = 0; i < getChildCount(); i++) {
                TextView text = (TextView) getChildAt(i);
                LayoutParams params = (LayoutParams) text.getLayoutParams();
                boolean glyph = mHasGlyph && i == 0;
                int desired;
                if (glyph) {
                    desired = params.height + params.bottomMargin;
                } else {
                    text.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
                            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                    desired = text.getMeasuredHeight();
                }
                int visibility = !glyph && i > (mHasGlyph ? 1 : 0) && desired > remaining
                        ? GONE : VISIBLE;
                if (text.getVisibility() != visibility) text.setVisibility(visibility);
                if (visibility == VISIBLE) remaining -= desired;
            }
            super.onMeasure(widthSpec, heightSpec);
        }

        private int measureHeroLines(int widthSpec, float scale) {
            int horizontal = dp(12 + 12 * scale);
            int vertical = dp(scale >= .8f ? 10 * scale : 2);
            if (horizontal != getPaddingLeft() || vertical != getPaddingTop()) {
                setPadding(horizontal, vertical, horizontal, vertical);
            }
            int textWidth = Math.max(0, MeasureSpec.getSize(widthSpec) - 2 * horizontal);
            int needed = 2 * vertical;
            for (int i = 0; i < getChildCount(); i++) {
                TextView text = (TextView) getChildAt(i);
                float original = mTextSizes.computeIfAbsent(text, TextView::getTextSize);
                float size = Math.max(minimumTextSize(), original * scale);
                if (Math.abs(text.getTextSize() - size) > .1f) {
                    text.setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
                }
                if (text.getMaxLines() != 1) text.setMaxLines(1);
                text.measure(MeasureSpec.makeMeasureSpec(textWidth, MeasureSpec.AT_MOST),
                        MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
                needed += text.getMeasuredHeight();
            }
            return needed;
        }

        private float minimumTextSize() {
            return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 14,
                    getResources().getDisplayMetrics());
        }
    }

    private GradientDrawable round(int color, int radius) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(radius));
        return background;
    }

    private TextView text(String value, int size, boolean bold) {
        Context context = mContent.getContext();
        TextView text = new TextView(context);
        text.setText(value);
        text.setTextSize(size);
        text.setIncludeFontPadding(false);
        text.setEllipsize(TextUtils.TruncateAt.END);
        text.setTextColor(bold ? Color.WHITE : 0xffc5dbeb);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private int dp(float value) {
        return Math.round(value * mContent.getResources().getDisplayMetrics().density);
    }
}
