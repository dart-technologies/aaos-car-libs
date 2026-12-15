// Copyright (C) 2026 Dart Technologies. Licensed under the Apache License, Version 2.0.
package art.dart.a2ui.carui;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.graphics.Rect;
import android.text.Layout;
import android.util.Base64;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.core.view.OneShotPreDrawListener;

import java.nio.charset.StandardCharsets;

final class ConciergeBenchEvidence {
    private static final String TAG = "ConciergeBenchNative";

    private ConciergeBenchEvidence() {}

    private static boolean enabled(Context context) {
        return (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0
                && Log.isLoggable(TAG, Log.VERBOSE);
    }

    static void frame(View root) {
        if (enabled(root.getContext())) {
            OneShotPreDrawListener.add(root, () -> {
                Log.v(TAG, "frame");
                textViews(root);
                Log.v(TAG, "end-frame");
            });
        }
    }

    static void speech(Context context, String id, int result, String line) {
        if (enabled(context)) Log.v(TAG, "tts " + id + " " + result + " " + encode(line));
    }

    private static String encode(String text) {
        return Base64.encodeToString(text.getBytes(StandardCharsets.UTF_8), Base64.NO_WRAP);
    }

    private static void textViews(View view) {
        if (!view.isShown()) return;
        if (view instanceof TextView text && text.length() > 0
                && view.isImportantForAccessibility()) {
            Layout layout = text.getLayout();
            Rect visible = new Rect();
            boolean clipped = !text.getLocalVisibleRect(visible) || visible.left != 0
                    || visible.top != 0 || visible.right < text.getWidth()
                    || visible.bottom < text.getHeight() || layout == null;
            if (layout != null && layout.getLineCount() > 0) {
                int lastLine = layout.getLineCount() - 1;
                clipped |= layout.getLineEnd(lastLine) < text.length()
                        || layout.getHeight() > text.getHeight()
                                - text.getCompoundPaddingTop() - text.getCompoundPaddingBottom();
                for (int i = 0; i <= lastLine; i++) {
                    clipped |= layout.getEllipsisCount(i) != 0;
                }
            }
            Log.v(TAG, "text " + clipped + " " + encode(text.getText().toString()));
        }
        if (view instanceof ViewGroup group) {
            for (int i = 0; i < group.getChildCount(); i++) textViews(group.getChildAt(i));
        }
    }
}
