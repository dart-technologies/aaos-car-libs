/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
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
        LinearLayout row = null;
        int columns = mContent.getResources().getConfiguration().screenWidthDp >= 900 ? 3 : 2;
        for (A2uiComponent component : A2uiVisibleTree.renderableRows(root)) {
            boolean heroText = "route-hero".equals(component.getId());
            if (component.getType() == ComponentType.TEXT
                    && (heroText || (parked && "route-next".equals(component.getId())))) {
                row = null;
                LinearLayout hero = panel(parked ? 0xff193d54 : 0xff18334a);
                hero.addView(text(component.getTitle(), heroText ? (parked ? 52 : 64) : 26, true));
                if (component.getSubtitle() != null) {
                    hero.addView(text(component.getSubtitle(), heroText ? 21 : 18, false));
                }
                if (heroText) hero.setMinimumHeight(dp(parked ? 124 : 168));
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
                params.setMargins(dp(8), dp(8), dp(8), dp(8));
                mContent.addView(hero, params);
            } else if (parked && (component.getType() == ComponentType.CARD
                    || component.getType() == ComponentType.CHECK_BOX
                    || component.getType() == ComponentType.BUTTON)) {
                if (row == null || row.getChildCount() == columns) {
                    row = new LinearLayout(mContent.getContext());
                    mContent.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
                params.setMargins(dp(8), dp(8), dp(8), dp(8));
                row.addView(tile(component, binder, checks), params);
                mHasTiles = true;
            }
        }
        return mContent.getChildCount() != 0;
    }

    boolean hasTiles() {
        return mHasTiles;
    }

    private View tile(A2uiComponent component, A2uiActionBinder binder,
            CarUiRenderer.CheckBoxState checks) {
        boolean checkbox = component.getType() == ComponentType.CHECK_BOX;
        Accent accent = checkbox ? CHECKLIST : accentFor(component.getId());
        LinearLayout tile = panel(accent.surface());
        tile.setMinimumHeight(dp(192));
        A2uiActionPolicy.Decision decision = binder.decisionFor(component);
        boolean actionable = decision != null && decision != A2uiActionPolicy.Decision.REFUSE;
        TextView icon = text(accent.glyph(), 44, true);
        icon.setGravity(Gravity.CENTER);
        icon.setIncludeFontPadding(false);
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
            check.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
            check.setTextColor(Color.WHITE);
            check.setPadding(0, 0, 0, 0);
            check.setMinHeight(0);
            check.setMinimumHeight(0);
            check.setButtonTintList(ColorStateList.valueOf(CHECKLIST.color()));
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

    private LinearLayout panel(int color) {
        LinearLayout panel = new LinearLayout(mContent.getContext());
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(24), dp(14), dp(24), dp(14));
        panel.setBackground(round(color, 28));
        return panel;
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
        text.setTextColor(bold ? Color.WHITE : 0xffc5dbeb);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private int dp(float value) {
        return Math.round(value * mContent.getResources().getDisplayMetrics().density);
    }
}
