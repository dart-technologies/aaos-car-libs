/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import android.content.Context;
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
    private final Map<A2uiComponent, CheckBox> mChecks = new IdentityHashMap<>();

    DiceTileDashboard(LinearLayout content) {
        mContent = content;
    }

    boolean render(A2uiComponent root, boolean parked, A2uiActionBinder binder,
            CarUiRenderer.CheckBoxState checks) {
        mChecks.clear();
        mContent.removeAllViews();
        LinearLayout row = null;
        for (A2uiComponent component : A2uiVisibleTree.renderableRows(root)) {
            boolean heroText = "route-hero".equals(component.getId());
            if (component.getType() == ComponentType.TEXT
                    && (heroText || (parked && "route-next".equals(component.getId())))) {
                LinearLayout hero = panel(parked ? 0xff18334b : 0xff18222c);
                hero.addView(text(component.getTitle(), heroText && parked ? 36 : 24, true));
                if (component.getSubtitle() != null) {
                    hero.addView(text(component.getSubtitle(), 16, false));
                }
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
                params.setMargins(dp(8), dp(8), dp(8), dp(8));
                mContent.addView(hero, params);
            } else if (parked && (component.getType() == ComponentType.CARD
                    || component.getType() == ComponentType.CHECK_BOX
                    || component.getType() == ComponentType.BUTTON)) {
                if (row == null || row.getChildCount() == 2) {
                    row = new LinearLayout(mContent.getContext());
                    mContent.addView(row, new LinearLayout.LayoutParams(-1, -2));
                }
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -1, 1);
                params.setMargins(dp(8), dp(8), dp(8), dp(8));
                row.addView(tile(component, binder, checks), params);
            }
        }
        if (row != null && row.getChildCount() == 1) {
            row.addView(new View(mContent.getContext()),
                    new LinearLayout.LayoutParams(0, 0, 1));
        }
        return mContent.getChildCount() != 0;
    }

    private View tile(A2uiComponent component, A2uiActionBinder binder,
            CarUiRenderer.CheckBoxState checks) {
        boolean checkbox = component.getType() == ComponentType.CHECK_BOX;
        LinearLayout tile = panel(checkbox ? 0xff223b37 : 0xff233448);
        tile.setMinimumHeight(dp(118));
        A2uiActionPolicy.Decision decision = binder.decisionFor(component);
        boolean actionable = decision != null && decision != A2uiActionPolicy.Decision.REFUSE;
        if (checkbox) {
            CheckBox check = new CheckBox(mContent.getContext());
            check.setText(component.getTitle());
            check.setTextSize(22);
            check.setTextColor(Color.WHITE);
            check.setMinHeight(dp(56));
            check.setEnabled(actionable);
            mChecks.put(component, check);
            setChecked(component, checks.isChecked(component));
            if (actionable) check.setOnClickListener(v -> checks.onChecked(component,
                    check.isChecked()));
            tile.addView(check, new LinearLayout.LayoutParams(-1, -2));
        } else {
            TextView icon = text(glyphFor(component.getId()), 24, true);
            icon.setTextColor(0xff9edbff);
            icon.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            tile.addView(icon);
            tile.addView(text(component.getTitle(), 28, true));
            if (actionable) {
                tile.setFocusable(true);
                tile.setOnClickListener(v -> binder.onInvoke(component));
            }
        }
        if (component.getSubtitle() != null) tile.addView(text(component.getSubtitle(), 16, false));
        return tile;
    }

    void setChecked(A2uiComponent component, boolean checked) {
        CheckBox widget = mChecks.get(component);
        if (widget != null) widget.setChecked(checked);
    }

    private static String glyphFor(String id) {
        if (id.startsWith("tile-route-")) return "➜";
        if (id.startsWith("tile-dinner-")) return "♨";
        if (id.startsWith("tile-coffee-")) return "☕";
        if (id.startsWith("tile-store-")) return "▦";
        if (id.startsWith("tile-parking-")) return "Ⓟ";
        if (id.startsWith("tile-walk-")) return "↗";
        if (id.startsWith("tile-checklist-")) return "✓";
        if (id.startsWith("tile-charging-")) return "ϟ";
        if (id.startsWith("tile-weather-")) return "☀";
        if (id.startsWith("tile-info-")) return "ⓘ";
        return "◆";
    }

    private LinearLayout panel(int color) {
        LinearLayout panel = new LinearLayout(mContent.getContext());
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setGravity(Gravity.CENTER_VERTICAL);
        panel.setPadding(dp(20), dp(12), dp(20), dp(12));
        GradientDrawable background = new GradientDrawable();
        background.setColor(color);
        background.setCornerRadius(dp(24));
        panel.setBackground(background);
        return panel;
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
