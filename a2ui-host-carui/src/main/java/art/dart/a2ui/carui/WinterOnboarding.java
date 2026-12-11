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

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import art.dart.a2ui.agent.TrustedActionRegistry;
import art.dart.a2ui.demo.DemoTrace;
import art.dart.a2ui.model.A2uiComponent;
import art.dart.a2ui.model.ComponentType;
import art.dart.a2ui.policy.A2uiActionClass;
import art.dart.a2ui.protocol.A2uiMessage;
import art.dart.a2ui.protocol.A2uiMessageProcessor;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class WinterOnboarding {
    static final String SURFACE_ID = "winter";
    static final String OPTION_ID = "option";
    private static final String APPLY_ID = "apply";
    private static final String APPLY_ACTION = "applyWinterSetup";

    interface Admission {
        @Nullable A2uiComponent project(@NonNull A2uiComponent original,
                @NonNull Set<ComponentType> allowed);
    }

    final A2uiMessageProcessor mProcessor = DemoTrace.newProcessor();
    private final A2uiComponent mOriginal;
    private final Admission mAdmission;
    private boolean mOptionChecked;
    @Nullable private Boolean mAppliedOption;

    WinterOnboarding(@NonNull Context context, @NonNull Admission admission)
            throws IOException, JSONException {
        JSONObject proposal;
        try (InputStream input = context.getAssets().open("winter-commute.json")) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
            proposal = new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
        }
        JSONArray components = proposal.getJSONArray("components");
        List<Map<String, Object>> definitions = new ArrayList<>();
        for (int i = 0; i < components.length(); i++) {
            JSONObject component = components.getJSONObject(i);
            Map<String, Object> definition = new LinkedHashMap<>();
            Iterator<String> keys = component.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                if ("children".equals(key)) {
                    JSONArray children = component.getJSONArray(key);
                    List<String> ids = new ArrayList<>();
                    for (int j = 0; j < children.length(); j++) ids.add(children.getString(j));
                    definition.put(key, ids);
                } else {
                    definition.put(key, component.getString(key));
                }
            }
            definitions.add(definition);
        }
        mProcessor.process(A2uiMessage.createSurfaceV1(proposal.getString("surfaceId"),
                proposal.getString("catalogId"), definitions, null, null, false));
        mOriginal = mProcessor.getSurface(SURFACE_ID).project(proposal.getString("root"));
        mAdmission = admission;
        TrustedActionRegistry actions = new TrustedActionRegistry.Builder()
                .addAction(APPLY_ACTION, A2uiActionClass.DESTRUCTIVE, (surface, component, ignored) -> {
                    if (SURFACE_ID.equals(surface) && APPLY_ID.equals(component)) {
                        mAppliedOption = mOptionChecked;
                    }
                })
                .build();
        mProcessor.setActionClassResolver(actions);
        mProcessor.setActionSink(actions);
    }

    @Nullable
    A2uiComponent admittedProjection(@NonNull Set<ComponentType> allowed) {
        return mAdmission.project(mOriginal, allowed);
    }

    boolean isOptionChecked() {
        return mOptionChecked;
    }

    void setOptionChecked(boolean checked) {
        mOptionChecked = checked;
    }

    @Nullable
    Boolean appliedOption() {
        return mAppliedOption;
    }
}
