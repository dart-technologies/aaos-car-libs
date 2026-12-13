/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import static art.dart.a2ui.carui.A2uiHostCardsTest.drive;
import static art.dart.a2ui.carui.A2uiHostCardsTest.reading;
import static art.dart.a2ui.carui.LoopbackPolicyServer.reply;
import static art.dart.a2ui.carui.LoopbackPolicyServer.request;
import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;
import static org.robolectric.Shadows.shadowOf;

import android.app.AlertDialog;
import android.car.drivingstate.CarUxRestrictions;
import android.content.Intent;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Bundle;
import android.os.Looper;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.view.View;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.recyclerview.widget.RecyclerView;

import com.android.car.ui.core.CarUiInstaller;
import com.android.car.ui.recyclerview.CarUiContentListItem;
import com.android.car.ui.recyclerview.CarUiRecyclerView;
import com.android.car.ui.utils.CarUxRestrictionsUtil;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowTextToSpeech;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;

@RunWith(RobolectricTestRunner.class)
public class A2uiPolicyGateTest {
    private static final String SUMMARY = """
            {"id":"summary","type":"Text","title":"Winter commute","children":[]}
            """;
    private static final String SELECT = """
            {"id":"option","type":"CheckBox","title":"Preheat cabin","action":"select","children":[]}
            """;
    private static final String APPLY = """
            {"id":"apply","type":"Button","title":"Apply","action":"applyWinterSetup","children":[]}
            """;
    private static final String PARKED = root(SUMMARY + "," + SELECT + "," + APPLY);
    private static final String MOVING = root(SUMMARY + "," + APPLY);
    private final AtomicInteger mApplied = new AtomicInteger();
    private final AtomicInteger mCorpusCalls = new AtomicInteger();
    private ActivityController<A2uiCarUiActivity> mController;
    private A2uiCarUiActivity mActivity;

    @Before
    public void setUp() {
        CarUiInstaller.register(RuntimeEnvironment.getApplication());
        CarUxRestrictionsUtil.clearInstancesForTesting();
        Settings.Global.putFloat(RuntimeEnvironment.getApplication().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 0f);
    }

    @After
    public void tearDown() {
        if (mController != null) mController.pause().stop().destroy();
        shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void missingOrRefusedAdmissionNeverRendersOrFallsBack() throws Exception {
        for (String admit : new String[]{null, "{\"admit\":\"superseded-state\"}",
                "{\"admit\":\"expired\"}", "{\"admit\":\"unknown-reason\"}"}) {
            CountDownLatch replied = new CountDownLatch(1);
            try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
                request(in);
                reply(out, parked());
                assertThat(request(in).get("op")).isEqualTo("admit");
                if (admit != null) reply(out, admit);
                replied.countDown();
            })) {
                start(server);
                assertThat(replied.await(2, TimeUnit.SECONDS)).isTrue();
                shadowOf(Looper.getMainLooper()).idle();
                assertThat(titles()).isEmpty();
                mActivity.onHeard("apply");
                assertThat(mApplied.get()).isEqualTo(0);
                assertThat(mCorpusCalls.get()).isEqualTo(0);
                mController.pause().stop().destroy();
                mController = null;
            }
        }
    }

    @Test
    public void serviceLossOrStallRemovesRowsAndDismissesConfirmation() throws Exception {
        for (boolean stall : new boolean[]{false, true}) {
            CountDownLatch disconnect = new CountDownLatch(1);
            AtomicInteger invokeCalls = new AtomicInteger();
            CountDownLatch refreshReceived = new CountDownLatch(1);
            try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
                Map<?, ?> call = request(in);
                if ("invoke".equals(call.get("op"))) {
                    invokeCalls.incrementAndGet();
                    reply(out, invoke("applyWinterSetup", "CONFIRM", "DESTRUCTIVE"));
                } else if (disconnect.getCount() != 0) {
                    reply(out, parked());
                    request(in);
                    reply(out, "{\"admit\":\"allow\"}");
                } else {
                    assertThat(call.get("op")).isEqualTo("drive");
                    refreshReceived.countDown();
                    if (stall) assertThat(in.read()).isEqualTo(-1);
                }
            })) {
                start(server);
                await(() -> titles().contains("Apply"));
                tapApply();
                await(() -> confirmation() != null && confirmation().isShowing());
                AlertDialog stale = confirmation();
                disconnect.countDown();
                tick(PolicyRenderGate.REFRESH_MS);
                assertThat(refreshReceived.await(3, TimeUnit.SECONDS)).isTrue();
                if (stall) {
                    // Advance Robolectric's clock through the admission lease, not just one
                    // refresh period. Waiting in wall time does not run the lease-expiry callback.
                    tick(PolicyRenderGate.LEASE_MS - PolicyRenderGate.REFRESH_MS);
                }
                await(() -> titles().isEmpty());
                await(() -> A2uiCarUiActivity.POLICY_UNAVAILABLE_NOTE.equals(emptyNote()));
                assertThat(stale.isShowing()).isFalse();
                stale.findViewById(R.id.a2ui_confirm_ok).performClick();
                shadowOf(Looper.getMainLooper()).idle();
                assertThat(invokeCalls.get()).isEqualTo(1);
                assertThat(mApplied.get()).isEqualTo(0);
                assertThat(mCorpusCalls.get()).isEqualTo(0);
                mController.pause().stop().destroy();
                mController = null;
            }
        }
    }

    @Test
    public void previousGenerationAllowCannotRepaintAfterLocalTransition() throws Exception {
        CountDownLatch admitWaiting = new CountDownLatch(1);
        CountDownLatch allowLate = new CountDownLatch(1);
        AtomicInteger drives = new AtomicInteger();
        try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
            request(in);
            if (drives.incrementAndGet() == 1) {
                reply(out, parked());
                request(in);
                admitWaiting.countDown();
                assertThat(allowLate.await(2, TimeUnit.SECONDS)).isTrue();
                reply(out, "{\"admit\":\"allow\"}");
            }
        })) {
            start(server);
            assertThat(admitWaiting.await(2, TimeUnit.SECONDS)).isTrue();
            shadowOf(Looper.getMainLooper()).idle();
            assertThat(emptyNote()).isEqualTo(A2uiCarUiActivity.POLICY_PENDING_NOTE);
            drive(mActivity, 511);
            assertThat(titles()).isEmpty();
            assertThat(emptyNote()).isEqualTo(A2uiCarUiActivity.POLICY_PENDING_NOTE);
            allowLate.countDown();
            await(() -> drives.get() > 1);
            assertThat(titles()).isEmpty();
            assertThat(mApplied.get()).isEqualTo(0);
            assertThat(mCorpusCalls.get()).isEqualTo(0);
        }
    }

    @Test
    public void bothPoliciesVetoAndNewParkedConfirmationReauthorizesExactlyOnce()
            throws Exception {
        AtomicInteger mask = new AtomicInteger();
        AtomicInteger invokes = new AtomicInteger();
        try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> {
            Map<?, ?> request = request(in);
            if ("invoke".equals(request.get("op"))) {
                if ("applyWinterSetup".equals(request.get("action"))) {
                    invokes.incrementAndGet();
                    reply(out, invoke("applyWinterSetup", "CONFIRM", "DESTRUCTIVE"));
                } else {
                    assertThat(request.get("action")).isEqualTo("select");
                    reply(out, invoke("select", "ALLOW", "NAVIGATION"));
                }
            } else {
                reply(out, mask.get() == 0 ? parked() : PolicyServiceClientTest.drive(511,
                        MOVING, "{\"apply\":\"REFUSE\"}"));
                request(in);
                reply(out, "{\"admit\":\"allow\"}");
            }
        })) {
            start(server);
            await(() -> titles().contains("Apply"));
            assertThat(titles()).containsExactly("Winter commute", "Preheat cabin", "Apply");
            row("Preheat cabin").setChecked(true);
            await(() -> row("Preheat cabin").isChecked());
            tapApply();
            await(() -> confirmation() != null && confirmation().isShowing());
            AlertDialog stale = confirmation();

            CarUxRestrictionsUtil.getInstance(mActivity).setUxRestrictions(reading(511));
            assertThat(titles()).isEmpty();
            assertThat(stale.isShowing()).isFalse();
            await(() -> titles().contains("Apply"));
            assertThat(titles()).containsExactly("Winter commute", "Apply");
            assertThat(row("Apply").getOnClickListener()).isNull();
            stale.findViewById(R.id.a2ui_confirm_ok).performClick();
            assertThat(mApplied.get()).isEqualTo(0);

            mask.set(511);
            drive(mActivity, 0);
            await(() -> titles().contains("Apply"));
            assertThat(titles()).containsExactly("Winter commute", "Apply");
            assertThat(row("Apply").getOnClickListener()).isNull();

            mask.set(0);
            tick(PolicyRenderGate.REFRESH_MS);
            await(() -> titles().contains("Preheat cabin"));
            assertThat(row("Preheat cabin").isChecked()).isTrue();
            tapApply();
            await(() -> confirmation() != stale && confirmation().isShowing());
            confirmation().findViewById(R.id.a2ui_confirm_ok).performClick();
            await(() -> mApplied.get() == 1);
            assertThat(invokes.get()).isEqualTo(3);
            assertThat(mCorpusCalls.get()).isEqualTo(0);
        }
    }

    @Test
    public void diceComposesAndAdmitsEachJourneyAndStoreIntent() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, new AtomicInteger())) {
            start(server, "dice-errand");
            await(() -> titles().contains("Start trip"));
            assertThat(titles()).containsExactly("Queens Center", "Start trip", "Target", "Food court")
                    .inOrder();
            tap("Start trip");
            await(() -> !titles().contains("Start trip") && titles().contains("Target"));
            mask.set(511);
            drive(mActivity, 511);
            await(() -> titles().equals(java.util.List.of("Queens Center")));
            assertThat(row("Queens Center").getOnClickListener()).isNull();
            mask.set(0);
            drive(mActivity, 0);
            await(() -> titles().contains("Arrived: Queens Center"));
            tap("Target");
            await(() -> titles().contains("Save list"));
            tap("Add stop");
            await(() -> titles().contains("Stop added"));
            saveDiceList();
            tap("All stores");
            await(() -> titles().contains("Saved list: Target"));
            tap("Food court");
            await(() -> titles().contains("Save list"));
            saveDiceList();
            tap("All stores");
            await(() -> titles().contains("Saved list: Food court"));
            assertThat(titles()).containsAtLeast("Saved list: Target", "Saved list: Food court");
            assertThat(mCorpusCalls.get()).isEqualTo(0);
        }
    }

    @Test
    public void diceRestoresJourneyWithoutReusingAnAdmission() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, new AtomicInteger())) {
            start(server, "dice-errand");
            await(() -> titles().contains("Start trip"));
            tap("Start trip");
            await(() -> !titles().contains("Start trip") && titles().contains("Target"));
            mask.set(511);
            drive(mActivity, 511);
            await(() -> titles().equals(java.util.List.of("Queens Center")));
            mask.set(0);
            drive(mActivity, 0);
            await(() -> titles().contains("Arrived: Queens Center"));
            tap("Target");
            await(() -> titles().contains("Save list"));
            tap("Add stop");
            await(() -> titles().contains("Stop added"));
            saveDiceList();
            Bundle state = new Bundle();
            mController.saveInstanceState(state).pause().stop().destroy();
            mController = Robolectric.buildActivity(A2uiCarUiActivity.class).create(state);
            mActivity = mController.get();
            assertThat(titles()).isEmpty();
            mActivity.setPolicyClientForTesting(server.client(), mApplied::incrementAndGet);
            drive(mActivity, 0);
            mController.start().resume();
            await(() -> titles().contains("Arrived: Queens Center"));
            assertThat(titles()).containsAtLeast("List saved", "Stop added");
            tap("All stores");
            await(() -> titles().contains("Saved list: Target"));
        }
    }

    private void saveDiceList() throws Exception {
        tap("Save list");
        await(() -> confirmation() != null && confirmation().isShowing());
        confirmation().findViewById(R.id.a2ui_confirm_ok).performClick();
        await(() -> titles().contains("List saved"));
    }

    @Test
    public void diceCheckBoxesAreScopedToTheStoreAndSurviveRepark() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, new AtomicInteger())) {
            start(server, "dice-errand");
            await(() -> titles().contains("Target"));
            tap("Target");
            await(() -> titles().contains("Paper towels"));
            assertThat(row("Paper towels").getAction())
                    .isEqualTo(CarUiContentListItem.Action.CHECK_BOX);
            assertThat(row("Paper towels").isChecked()).isFalse();
            row("Paper towels").setChecked(true);
            await(() -> titles().contains("Paper towels") && row("Paper towels").isChecked());
            tap("All stores");
            await(() -> titles().contains("Food court"));
            tap("Food court");
            await(() -> titles().contains("Dinner to go"));
            assertThat(row("Dinner to go").isChecked()).isFalse();
            tap("All stores");
            await(() -> titles().contains("Start trip") && titles().contains("Target"));
            tap("Start trip");
            await(() -> !titles().contains("Start trip") && titles().contains("Target"));
            mask.set(511);
            drive(mActivity, 511);
            await(() -> titles().equals(java.util.List.of("Queens Center")));
            mask.set(0);
            drive(mActivity, 0);
            await(() -> titles().contains("Arrived: Queens Center"));
            tap("Target");
            await(() -> titles().contains("Paper towels"));
            assertThat(row("Paper towels").isChecked()).isTrue();
            row("Paper towels").setChecked(false);
            await(() -> titles().contains("Paper towels") && !row("Paper towels").isChecked());
        }
    }

    @Test
    public void diceCheckboxToggleRebindsOnlyItsOwnRow() throws Exception {
        try (LoopbackPolicyServer server = diceServer(new AtomicInteger(), new AtomicInteger())) {
            start(server, "dice-errand");
            await(() -> titles().contains("Target"));
            tap("Target");
            await(() -> titles().contains("Paper towels"));
            CarUiRecyclerView list = mActivity.findViewById(R.id.limited_list);
            @SuppressWarnings("unchecked")
            RecyclerView.Adapter<RecyclerView.ViewHolder> adapter =
                    (RecyclerView.Adapter<RecyclerView.ViewHolder>) list.getAdapter();
            int checkbox = titles().indexOf("Paper towels");
            int chevron = titles().indexOf("All stores");
            RecyclerView.ViewHolder holder = adapter.createViewHolder(
                    new FrameLayout(mActivity), adapter.getItemViewType(checkbox));
            CheckBox widget = holder.itemView.findViewById(
                    com.android.car.ui.R.id.car_ui_list_item_checkbox_widget);
            View arrow = holder.itemView.findViewById(
                    com.android.car.ui.R.id.car_ui_list_item_supplemental_icon);
            adapter.onBindViewHolder(holder, chevron);
            assertThat(widget.getVisibility()).isEqualTo(View.GONE);
            assertThat(arrow.getVisibility()).isEqualTo(View.VISIBLE);
            adapter.onBindViewHolder(holder, checkbox);
            assertThat(widget.getVisibility()).isEqualTo(View.VISIBLE);
            assertThat(arrow.getVisibility()).isEqualTo(View.GONE);

            List<String> changes = new ArrayList<>();
            adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
                @Override
                public void onChanged() {
                    changes.add("full refresh");
                }

                @Override
                public void onItemRangeChanged(int start, int count, Object payload) {
                    changes.add(start + ":" + count);
                }
            });
            List<String> before = titles();
            CarUiContentListItem original = row("Paper towels");
            widget.setChecked(true);
            await(original::isChecked);
            assertThat(row("Paper towels")).isSameInstanceAs(original);
            assertThat(titles()).containsExactlyElementsIn(before).inOrder();
            assertThat(changes).containsExactly(checkbox + ":1", checkbox + ":1");
            adapter.onBindViewHolder(holder, checkbox);
            assertThat(widget.isChecked()).isTrue();
            adapter.onBindViewHolder(holder, chevron);
            assertThat(widget.getVisibility()).isEqualTo(View.GONE);
            assertThat(arrow.getVisibility()).isEqualTo(View.VISIBLE);
        }
    }

    @Test
    public void diceConfirmReinvokesOnceAndCannotReplayTheSave() throws Exception {
        for (String secondDecision : new String[]{"ALLOW", "CONFIRM"}) {
            AtomicInteger mask = new AtomicInteger();
            AtomicInteger saveInvokes = new AtomicInteger();
            try (LoopbackPolicyServer server = diceServer(mask, saveInvokes, secondDecision)) {
                start(server, "dice-errand");
                await(() -> titles().contains("Target"));
                tap("Target");
                await(() -> titles().contains("Save list"));
                tap("Save list");
                await(() -> confirmation() != null && confirmation().isShowing());
                assertThat(saveInvokes.get()).isEqualTo(1);
                assertThat(titles()).doesNotContain("List saved");
                AlertDialog dialog = confirmation();
                dialog.findViewById(R.id.a2ui_confirm_ok).performClick();
                assertThat(dialog.isShowing()).isFalse();
                dialog.findViewById(R.id.a2ui_confirm_ok).performClick();
                await(() -> titles().contains("List saved"));
                assertThat(row("List saved").getOnClickListener()).isNull();
                assertThat(saveInvokes.get()).isEqualTo(2);
            } finally {
                mController.pause().stop().destroy();
                mController = null;
            }
        }
    }

    @Test
    public void diceConfirmSurvivesIdenticalLocalAndRemoteParkedRefreshes() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        AtomicInteger saveInvokes = new AtomicInteger();
        AtomicInteger admissions = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, saveInvokes, "CONFIRM", admissions)) {
            start(server, "dice-errand");
            await(() -> titles().contains("Target"));
            tap("Target");
            await(() -> titles().contains("Save list"));
            tap("Save list");
            await(() -> confirmation() != null && confirmation().isShowing());
            AlertDialog dialog = confirmation();
            CarUiContentListItem save = row("Save list");
            int previousAdmissions = admissions.get();

            drive(mActivity, 0);
            assertThat(dialog.isShowing()).isTrue();
            tick(PolicyRenderGate.REFRESH_MS);
            await(() -> admissions.get() > previousAdmissions);
            assertThat(dialog.isShowing()).isTrue();
            assertThat(row("Save list")).isSameInstanceAs(save);
            assertThat(saveInvokes.get()).isEqualTo(1);

            dialog.findViewById(R.id.a2ui_confirm_ok).performClick();
            await(() -> titles().contains("List saved"));
            assertThat(saveInvokes.get()).isEqualTo(2);
        }
    }

    @Test
    public void diceConfirmRefusesAfterParkedLimitsChange() throws Exception {
        AtomicInteger saveInvokes = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(new AtomicInteger(), saveInvokes)) {
            start(server, "dice-errand");
            await(() -> titles().contains("Target"));
            tap("Target");
            await(() -> titles().contains("Save list"));
            tap("Save list");
            await(() -> confirmation() != null && confirmation().isShowing());
            AlertDialog stale = confirmation();

            CarUxRestrictionsUtil.getInstance(mActivity).setUxRestrictions(
                    new CarUxRestrictions.Builder(false, 0, 0)
                            .setMaxCumulativeContentItems(9).build());
            assertThat(stale.isShowing()).isFalse();
            await(() -> titles().contains("Save list"));
            stale.findViewById(R.id.a2ui_confirm_ok).performClick();
            saveDiceList();
            assertThat(saveInvokes.get()).isEqualTo(3);
        }
    }

    @Test
    public void diceConfirmRefusesAfterDrivingInvalidatesTheDialog() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        AtomicInteger saveInvokes = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, saveInvokes)) {
            start(server, "dice-errand");
            await(() -> titles().contains("Target"));
            tap("Target");
            await(() -> titles().contains("Save list"));
            tap("Save list");
            await(() -> confirmation() != null && confirmation().isShowing());
            AlertDialog stale = confirmation();
            mask.set(511);
            drive(mActivity, 511);
            assertThat(stale.isShowing()).isFalse();
            mask.set(0);
            drive(mActivity, 0);
            await(() -> titles().contains("Save list"));
            stale.findViewById(R.id.a2ui_confirm_ok).performClick();
            saveDiceList();
            assertThat(saveInvokes.get()).isEqualTo(3);
        }
    }

    @Test
    @Config(qualifiers = "w1408dp-h792dp-land")
    public void diceDashboardRestoresTilesOnlyAfterFreshParkedAdmission() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        AtomicInteger admissions = new AtomicInteger();
        AdmissionBarrier repark = new AdmissionBarrier();
        try (LoopbackPolicyServer server = diceServer(mask, new AtomicInteger(), "CONFIRM",
                admissions, repark::awaitRelease)) {
            start(server, "dice-route");
            LinearLayout dashboard = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> dashboard.getChildCount() == 3);
            assertThat(((TextView) ((LinearLayout) dashboard.getChildAt(0)).getChildAt(0))
                    .getText().toString()).isEqualTo("35 min");
            assertThat(dashboard.getChildAt(0).getLayoutParams().width).isEqualTo(-1);
            assertThat(((LinearLayout) dashboard.getChildAt(1)).getChildCount()).isEqualTo(3);
            assertThat(((LinearLayout) dashboard.getChildAt(2)).getChildCount()).isEqualTo(2);
            assertDashboardFits(dashboard, 1408, 600);
            int routeAdmissions = admissions.get();
            assertThat(mActivity.selectCase("dice-arrival")).isTrue();
            await(() -> admissions.get() > routeAdmissions && dashboard.getChildCount() == 3);
            LinearLayout garage = (LinearLayout) ((LinearLayout) dashboard.getChildAt(1))
                    .getChildAt(0);
            assertThat(((TextView) garage.getChildAt(1)).getText().toString())
                    .isEqualTo("Parking garage");
            LinearLayout arrivalRow = (LinearLayout) dashboard.getChildAt(2);
            arrivalRow.getChildAt(1).performClick();
            await(() -> dashboard.getChildCount() == 3
                    && ((TextView) ((LinearLayout) ((LinearLayout) dashboard.getChildAt(2))
                    .getChildAt(1)).getChildAt(1)).getText().toString().equals("Spot saved"));

            assertThat(mActivity.selectCase("dice-shopping")).isTrue();
            await(() -> dashboard.getChildCount() == 3);
            CheckBox stale = dashboardCheckBox(dashboard);
            stale.performClick();
            await(stale::isChecked);

            int parkedAdmissions = admissions.get();
            mask.set(511);
            drive(mActivity, 511);
            await(() -> dashboard.getChildCount() == 1 && admissions.get() > parkedAdmissions);
            assertDashboardFits(dashboard, 1408, 600);
            int drivingAdmissions = admissions.get();
            repark.whileHeld(() -> {
                mask.set(0);
                drive(mActivity, 0);
                assertThat(dashboard.getChildCount()).isLessThan(3);
            });
            await(() -> dashboard.getChildCount() == 3 && admissions.get() > drivingAdmissions);
            assertDashboardFits(dashboard, 1408, 600);
            CheckBox current = dashboardCheckBox(dashboard);
            assertThat(current.isChecked()).isTrue();
            stale.performClick();
            tick(50);
            assertThat(current.isChecked()).isTrue();
        }
    }

    @Test
    @Config(qualifiers = "w1024dp-h600dp-land")
    public void diceDashboardFitsFullVoiceAnswerAtCompactViewport() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, new AtomicInteger())) {
            start(server, DiceErrand.SURFACE_ID);
            await(() -> titles().contains("Target"));
            org.json.JSONObject proposal = DiceErrand.load(mActivity).compose();
            org.json.JSONArray components = new org.json.JSONArray();
            org.json.JSONArray children = new org.json.JSONArray();
            components.put(new org.json.JSONObject().put("id", "root")
                    .put("component", "Column").put("children", children));
            addVoiceRow(components, children, "route-hero", "Text", "Plan for Queens Center");
            addVoiceRow(components, children, "route-next", "Text", "Dinner in Long Island City");
            for (int i = 1; i <= 6; i++) {
                addVoiceRow(components, children, "tile-dinner-" + i, "Card", "Court Square Diner");
            }
            for (int i = 1; i <= 5; i++) {
                addVoiceRow(components, children, "check-" + i, "CheckBox", "Laundry detergent");
            }
            for (int i = 1; i <= 2; i++) {
                addVoiceRow(components, children, "action-" + i, "Button", "View route");
            }
            proposal.put("components", components);
            mActivity.onDiceVoiceTurn("Plan the trip", proposal.toString(), "Here is your plan");
            LinearLayout dashboard = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> dashboard.getChildCount() == 5);
            assertThat(((LinearLayout) dashboard.getChildAt(0)).getChildCount()).isEqualTo(3);
            int tiles = 0;
            for (int i = 1; i < dashboard.getChildCount(); i++) {
                tiles += ((LinearLayout) dashboard.getChildAt(i)).getChildCount();
            }
            assertThat(tiles).isEqualTo(13);
            assertDashboardFits(dashboard, 1024, 372);
            assertDashboardFits(dashboard, 1024, 300);
            TextView next = (TextView) ((LinearLayout) dashboard.getChildAt(0)).getChildAt(2);
            assertThat(next.getText().toString()).isEqualTo("Dinner in Long Island City");
            assertThat(next.getVisibility()).isEqualTo(View.VISIBLE);
            assertThat(next.getMeasuredHeight()).isGreaterThan(0);
            mask.set(511);
            drive(mActivity, 511);
            await(() -> dashboard.getChildCount() == 1);
            assertThat(((LinearLayout) dashboard.getChildAt(0)).getChildCount()).isEqualTo(2);
        }
    }

    private static void addVoiceRow(org.json.JSONArray components, org.json.JSONArray children,
            String id, String type, String title) throws Exception {
        org.json.JSONObject component = new org.json.JSONObject().put("id", id)
                .put("component", type).put("title", title);
        if ("Card".equals(type) || "route-hero".equals(id)) {
            component.put("subtitle", "Hudson Yards to Queens Center · preview");
        }
        if ("Button".equals(type)) component.put("action", "navigate");
        components.put(component);
        children.put(id);
    }

    private static void assertDashboardFits(LinearLayout dashboard, int width, int height) {
        dashboard.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        dashboard.layout(0, 0, width, height);
        assertThat(dashboard.getMeasuredHeight()).isEqualTo(height);
        assertThat(dashboard.canScrollVertically(-1)).isFalse();
        assertThat(dashboard.canScrollVertically(1)).isFalse();
        assertChildrenFit(dashboard);
    }

    private static void assertChildrenFit(LinearLayout parent) {
        int occupied = parent.getPaddingTop() + parent.getPaddingBottom();
        for (int i = 0; i < parent.getChildCount(); i++) {
            View child = parent.getChildAt(i);
            if (child.getVisibility() == View.GONE) continue;
            LinearLayout.LayoutParams params = (LinearLayout.LayoutParams) child.getLayoutParams();
            int extent = child.getMeasuredHeight() + params.topMargin + params.bottomMargin;
            if (parent.getOrientation() == LinearLayout.VERTICAL) {
                occupied += extent;
            } else {
                occupied = Math.max(occupied, extent + parent.getPaddingTop()
                        + parent.getPaddingBottom());
            }
            assertWithMessage("height of %s in %s; remaining before child: %s; visibility: %s",
                    child instanceof TextView text ? text.getText() : child.getClass().getSimpleName(),
                    parent.getHeight(), parent.getMeasuredHeight() - occupied + extent,
                    child.getVisibility())
                    .that(child.getMeasuredHeight()).isGreaterThan(0);
            assertWithMessage("top of %s in %s", child instanceof TextView text
                    ? text.getText() : child.getClass().getSimpleName(), parent.getHeight())
                    .that(child.getTop()).isAtLeast(0);
            assertWithMessage("bottom of %s (child %s in %s-child %s)",
                    child instanceof TextView text ? text.getText() : child.getClass().getSimpleName(),
                    i, parent.getChildCount(), parent.getClass().getSimpleName())
                    .that(child.getBottom()).isAtMost(parent.getHeight());
            if (child instanceof LinearLayout layout) assertChildrenFit(layout);
        }
        assertThat(occupied).isAtMost(parent.getMeasuredHeight());
    }

    @Test
    public void diceCachedNarrationIsNotSpokenWhileDrivingOrOnRepark() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, new AtomicInteger())) {
            start(server, DiceErrand.SURFACE_ID);
            await(() -> titles().contains("Target"));
            mask.set(511);
            drive(mActivity, 511);
            assertThat(mActivity.selectCase("dice-route")).isTrue();
            LinearLayout dashboard = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> dashboard.getChildCount() == 1);
            assertThat(ShadowTextToSpeech.getLastTextToSpeechInstance()).isNull();
            mask.set(0);
            drive(mActivity, 0);
            await(() -> dashboard.getChildCount() > 1);
            assertThat(ShadowTextToSpeech.getLastTextToSpeechInstance()).isNull();
        }
    }

    @Test
    public void diceDashboardRecreationDoesNotRepeatNarration() throws Exception {
        try (LoopbackPolicyServer server = diceServer(new AtomicInteger(), new AtomicInteger())) {
            start(server, "dice-route");
            await(() -> ShadowTextToSpeech.getLastTextToSpeechInstance() != null);
            TextToSpeech original = ShadowTextToSpeech.getLastTextToSpeechInstance();
            Bundle state = new Bundle();
            mController.saveInstanceState(state).pause().stop().destroy();
            mController = Robolectric.buildActivity(A2uiCarUiActivity.class).create(state);
            mActivity = mController.get();
            mActivity.setPolicyClientForTesting(server.client(), mApplied::incrementAndGet);
            drive(mActivity, 0);
            mController.start().resume();
            LinearLayout dashboard = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> dashboard.getChildCount() > 1);
            assertThat(ShadowTextToSpeech.getLastTextToSpeechInstance()).isSameInstanceAs(original);
        }
    }

    @Test
    public void diceVoiceTurnSpeaksOnlyAfterAdmissionAndDoesNotEnableActions() throws Exception {
        try (LoopbackPolicyServer server = diceServer(new AtomicInteger(), new AtomicInteger(),
                "CONFIRM", new AtomicInteger())) {
            start(server, DiceErrand.SURFACE_ID);
            await(() -> titles().contains("Target"));
            DiceErrand dice = DiceErrand.load(mActivity);
            dice.selectBeat(DiceErrand.Beat.SHOPPING);
            mActivity.onDiceVoiceTurn("Show my checklist", dice.compose().toString(),
                    "Here is your checklist");
            assertThat(ShadowTextToSpeech.getLastTextToSpeechInstance()).isNull();
            await(() -> ShadowTextToSpeech.getLastTextToSpeechInstance() != null);
            TextToSpeech tts = ShadowTextToSpeech.getLastTextToSpeechInstance();
            shadowOf(tts).getOnInitListener().onInit(TextToSpeech.SUCCESS);
            assertThat(shadowOf(tts).getLastSpokenText()).isEqualTo("Here is your checklist");
            LinearLayout dashboard = mActivity.findViewById(R.id.dice_dashboard);
            assertThat(dashboardCheckBox(dashboard).isEnabled()).isFalse();
        }
    }

    @Test
    public void diceTurnBroadcastRendersAfterAdmissionOrSpeaksAlone() throws Exception {
        AdmissionBarrier admission = new AdmissionBarrier();
        try (LoopbackPolicyServer server = diceServer(new AtomicInteger(), new AtomicInteger(),
                "CONFIRM", new AtomicInteger(), admission::awaitRelease)) {
            start(server, DiceErrand.SURFACE_ID);
            await(() -> titles().contains("Target"));
            DiceErrand dice = DiceErrand.load(mActivity);
            dice.selectBeat(DiceErrand.Beat.SHOPPING);
            Intent proposal = diceTurn("Show my checklist", "Here is your checklist",
                    dice.compose().toString());
            admission.whileHeld(() -> {
                mActivity.sendBroadcast(proposal);
                shadowOf(Looper.getMainLooper()).idle();
                assertThat(ShadowTextToSpeech.getLastTextToSpeechInstance()).isNull();
            });
            await(() -> ShadowTextToSpeech.getLastTextToSpeechInstance() != null);
            TextToSpeech tts = ShadowTextToSpeech.getLastTextToSpeechInstance();
            shadowOf(tts).getOnInitListener().onInit(TextToSpeech.SUCCESS);
            assertThat(shadowOf(tts).getLastSpokenText()).isEqualTo("Here is your checklist");

            mActivity.sendBroadcast(diceTurn("Anything fun nearby?",
                    "Sorry, that took too long. Try asking again.", null));
            shadowOf(Looper.getMainLooper()).idle();
            assertThat(shadowOf(tts).getLastSpokenText())
                    .isEqualTo("Sorry, that took too long. Try asking again.");
            assertThat(mActivity.findViewById(R.id.dice_dashboard).getVisibility())
                    .isEqualTo(View.VISIBLE);
        }
    }

    private static Intent diceTurn(String utterance, String speech, String proposal) {
        Intent intent = new Intent(DebugBroadcasts.ACTION_DICE_TURN);
        intent.putExtra(DebugBroadcasts.EXTRA_UTTERANCE, base64(utterance));
        intent.putExtra(DebugBroadcasts.EXTRA_SPEECH, base64(speech));
        if (proposal != null) intent.putExtra(DebugBroadcasts.EXTRA_PROPOSAL, base64(proposal));
        return intent;
    }

    @Test
    @Config(qualifiers = "w1024dp-h600dp-land-mdpi")
    public void contextualChaptersFitAndRestoreOnlyAfterRepark() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        AdmissionBarrier repark = new AdmissionBarrier();
        try (LoopbackPolicyServer server = diceServer(mask, new AtomicInteger(), "CONFIRM",
                new AtomicInteger(), repark::awaitRelease)) {
            start(server, DiceChapter.ROUTE.caseId());
            LinearLayout dashboard = mActivity.findViewById(R.id.dice_dashboard);
            for (DiceChapter chapter : DiceChapter.values()) {
                assertThat(mActivity.selectCase(chapter.caseId())).isTrue();
                await(() -> dashboard.getChildCount() == 2);
                int width = View.MeasureSpec.makeMeasureSpec(1024, View.MeasureSpec.EXACTLY);
                int height = View.MeasureSpec.makeMeasureSpec(372, View.MeasureSpec.EXACTLY);
                dashboard.measure(width, height);
                dashboard.layout(0, 0, 1024, 372);
                System.out.printf("%s dashboard viewport=%dx%d, remaining after hero=%d%n",
                        chapter, dashboard.getMeasuredWidth(), dashboard.getMeasuredHeight(),
                        dashboard.getMeasuredHeight() - dashboard.getChildAt(0).getBottom());
                assertChildrenFit(dashboard);
                if (chapter == DiceChapter.ARRIVAL) {
                    TextView checkout = dashboard.findViewWithTag(DiceChapter.CHECKOUT);
                    assertThat(checkout.getText().toString())
                            .isEqualTo("Reserve & checkout · $229.99");
                    assertThat(checkout.getVisibility()).isEqualTo(View.VISIBLE);
                    assertThat(checkout.getMeasuredHeight()).isGreaterThan(0);
                }
                assertThat(dashboard.canScrollVertically(1)).isFalse();
                mask.set(511);
                drive(mActivity, 511);
                await(() -> dashboard.getChildCount() == 1);
                repark.whileHeld(() -> {
                    mask.set(0);
                    drive(mActivity, 0);
                    assertThat(dashboard.getChildCount()).isEqualTo(0);
                });
                await(() -> dashboard.getChildCount() == 2);
            }
        }
    }

    @Test
    @Config(qualifiers = "w1408dp-h792dp-land-mdpi")
    public void wideChaptersTopAlignPanelsAndShowSliderTracks() throws Exception {
        try (LoopbackPolicyServer server = diceServer(new AtomicInteger(), new AtomicInteger())) {
            start(server, DiceChapter.ROUTE.caseId());
            LinearLayout dashboard = mActivity.findViewById(R.id.dice_dashboard);
            for (DiceChapter chapter : DiceChapter.values()) {
                assertThat(mActivity.selectCase(chapter.caseId())).isTrue();
                await(() -> dashboard.getChildCount() == 2);
                dashboard.measure(View.MeasureSpec.makeMeasureSpec(1408, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(564, View.MeasureSpec.EXACTLY));
                dashboard.layout(0, 0, 1408, 564);
                LinearLayout body = (LinearLayout) dashboard.getChildAt(1);
                assertThat(body.getChildAt(1).getTop()).isEqualTo(body.getChildAt(0).getTop());
                assertChildrenFit(dashboard);
                assertThat(dashboard.canScrollVertically(1)).isFalse();
                if (chapter != DiceChapter.ARRIVAL) {
                    boolean charge = chapter == DiceChapter.CHARGE;
                    SeekBar slider = dashboard.findViewWithTag(
                            charge ? "slider-charge" : "slider-detour");
                    LayerDrawable track = (LayerDrawable) slider.getProgressDrawable();
                    GradientDrawable inactive = (GradientDrawable)
                            track.findDrawableByLayerId(android.R.id.background);
                    ClipDrawable fill = (ClipDrawable)
                            track.findDrawableByLayerId(android.R.id.progress);
                    assertThat(inactive.getColor().getDefaultColor()).isEqualTo(0xff58748c);
                    assertThat(((GradientDrawable) fill.getDrawable()).getColor().getDefaultColor())
                            .isEqualTo(charge ? 0xffffd18a : 0xff86ebd5);
                    slider.setProgress(slider.getMin());
                    assertThat(fill.getLevel()).isEqualTo(0);
                    slider.setProgress(slider.getMax());
                    assertThat(fill.getLevel()).isEqualTo(10_000);
                }
            }
        }
    }

    @Test
    public void chapterCheckoutConfirmsTwiceAndVoiceCheckoutIsReadOnly() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        AtomicInteger mask = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, calls)) {
            start(server, DiceChapter.ARRIVAL.caseId());
            View dashboard = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> dashboard.findViewWithTag(DiceChapter.CHECKOUT) != null);
            dashboard.findViewWithTag(DiceChapter.CHECKOUT).performClick();
            await(() -> confirmation() != null && confirmation().isShowing());
            AlertDialog stale = confirmation();
            mask.set(511);
            drive(mActivity, 511);
            assertThat(stale.isShowing()).isFalse();
            assertThat(calls.get()).isEqualTo(1);
            mask.set(0);
            drive(mActivity, 0);
            await(() -> dashboard.findViewWithTag(DiceChapter.CHECKOUT) != null);
            dashboard.findViewWithTag(DiceChapter.CHECKOUT).performClick();
            await(() -> confirmation() != null && confirmation().isShowing());
            confirmation().findViewById(R.id.a2ui_confirm_ok).performClick();
            await(() -> dashboard.findViewWithTag(DiceChapter.CHECKOUT) instanceof TextView t
                    && "Reservation confirmed".contentEquals(t.getText()));
            assertThat(calls.get()).isEqualTo(3);

            mActivity.onDiceVoiceTurn("Show Samsung", DiceChapter.ARRIVAL.compose(true, false)
                    .put("chapter", "arrival").toString(), "Samsung at six thirty.");
            await(() -> dashboard.findViewWithTag(DiceChapter.CHECKOUT) != null);
            assertThat(dashboard.findViewWithTag(DiceChapter.CHECKOUT).isEnabled()).isFalse();
            assertThat(calls.get()).isEqualTo(3);
        }
    }

    @Test
    public void inlineChapterVideoStopsFromItsVisibleControlAndOnMotion() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, new AtomicInteger())) {
            start(server, DiceChapter.CHARGE.caseId());
            android.media.session.MediaSession session =
                    org.mockito.Mockito.mock(android.media.session.MediaSession.class);
            mActivity.mDemoMedia.release();
            mActivity.mDemoMedia = new DemoMediaController(mActivity, session);
            View dashboard = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> chapterText(dashboard, "Play bundled clip") != null);
            chapterText(dashboard, "Play bundled clip").performClick();
            await(() -> chapterText(dashboard, "Stop video") != null);
            org.mockito.Mockito.verify(session).setActive(true);

            chapterText(dashboard, "Stop video").performClick();
            org.mockito.Mockito.verify(session).setActive(false);
            assertThat(chapterText(dashboard, "Play bundled clip")).isNotNull();
            assertThat(chapterText(dashboard, "Stop video")).isNull();

            chapterText(dashboard, "Play bundled clip").performClick();
            await(() -> chapterText(dashboard, "Stop video") != null);
            mask.set(511);
            drive(mActivity, 511);
            await(() -> chapterText(dashboard, "Nearby chargers") == null);
            org.mockito.Mockito.verify(session, org.mockito.Mockito.times(2)).setActive(false);
            assertThat(chapterText(dashboard, "Stop video")).isNull();
        }
    }

    @Test
    public void routeDetourLimitUpdatesDinnerOnBothTabs() throws Exception {
        try (LoopbackPolicyServer server = diceServer(new AtomicInteger(), new AtomicInteger())) {
            start(server, DiceChapter.ROUTE.caseId());
            View dashboard = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> dashboard.findViewWithTag("slider-detour") != null);
            SeekBar detour = dashboard.findViewWithTag("slider-detour");
            assertThat(chapterText(dashboard, "Dinner")).isNotNull();
            detour.setProgress(5);
            assertThat(chapterText(dashboard, "Over 5 min limit")).isNotNull();
            assertThat(chapterText(dashboard, "Court Square Diner")).isNotNull();
            chapterText(dashboard, "Stops").performClick();
            assertThat(chapterText(dashboard, "Over 5 min limit")).isNotNull();
            detour.setProgress(8);
            assertThat(chapterText(dashboard, "Over 5 min limit")).isNull();
            assertThat(chapterText(dashboard, "Dinner")).isNotNull();
        }
    }

    private static View chapterText(View dashboard, String text) {
        ArrayList<View> matches = new ArrayList<>();
        dashboard.findViewsWithText(matches, text, View.FIND_VIEWS_WITH_TEXT);
        for (View match : matches) {
            if (match instanceof TextView label && text.contentEquals(label.getText())) {
                return label;
            }
        }
        return null;
    }

    @Test
    public void confirmedChapterBookingKeepsItsSelectionsAndLocksAfterRecreation() throws Exception {
        try (LoopbackPolicyServer server = diceServer(new AtomicInteger(), new AtomicInteger())) {
            start(server, DiceChapter.ARRIVAL.caseId());
            View dashboard = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> dashboard.findViewWithTag(DiceChapter.CHECKOUT) != null);
            dashboard.findViewWithTag("appointment-slot:2").performClick();
            dashboard.findViewWithTag("appointment-option:1").performClick();
            dashboard.findViewWithTag("appointment-option-storage:1").performClick();
            ((TextView) dashboard.findViewWithTag("appointment-name")).setText("Sam Lee");
            ((CheckBox) dashboard.findViewWithTag("appointment-trade-in")).setChecked(true);
            dashboard.findViewWithTag(DiceChapter.CHECKOUT).performClick();
            await(() -> confirmation() != null && confirmation().isShowing());
            confirmation().findViewById(R.id.a2ui_confirm_ok).performClick();
            await(() -> dashboard.findViewWithTag(DiceChapter.CHECKOUT) instanceof TextView button
                    && "Reservation confirmed".contentEquals(button.getText()));
            assertLockedReservation(dashboard);

            Bundle state = new Bundle();
            mController.saveInstanceState(state).pause().stop().destroy();
            mController = Robolectric.buildActivity(A2uiCarUiActivity.class).create(state);
            mActivity = mController.get();
            mActivity.setPolicyClientForTesting(server.client(), mApplied::incrementAndGet);
            drive(mActivity, 0);
            mController.start().resume();
            View restored = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> restored.findViewWithTag(DiceChapter.CHECKOUT) != null);
            assertLockedReservation(restored);
        }
    }

    private static void assertLockedReservation(View dashboard) {
        for (String selected : List.of("appointment-slot:2", "appointment-option:1",
                "appointment-option-storage:1")) {
            View option = dashboard.findViewWithTag(selected);
            assertThat(option.isSelected()).isTrue();
            assertThat(option.isEnabled()).isFalse();
        }
        assertThat(dashboard.findViewWithTag("appointment-slot:1").isEnabled()).isFalse();
        TextView name = dashboard.findViewWithTag("appointment-name");
        assertThat(name.getText().toString()).isEqualTo("Sam Lee");
        assertThat(name.isEnabled()).isFalse();
        CheckBox tradeIn = dashboard.findViewWithTag("appointment-trade-in");
        assertThat(tradeIn.isChecked()).isTrue();
        assertThat(tradeIn.isEnabled()).isFalse();
        assertThat(((TextView) dashboard.findViewWithTag(DiceChapter.CHECKOUT)).getText().toString())
                .isEqualTo("Reservation confirmed");
    }

    @Test
    public void liveGroupRendersNestedRowsButNotWhileDriving() throws Exception {
        AtomicInteger mask = new AtomicInteger();
        try (LoopbackPolicyServer server = diceServer(mask, new AtomicInteger())) {
            start(server, DiceErrand.SURFACE_ID);
            mActivity.onDiceVoiceTurn("Show chargers", """
                    {"op":"drive","version":"1.0","catalogId":"automotive","display":"driver",
                     "surfaceId":"dice-errand","root":"root","dataModel":{},"components":[
                       {"id":"root","component":"Column",
                        "children":["route-hero","list-charging-1"]},
                       {"id":"route-hero","component":"Text","title":"Charging preview"},
                       {"id":"list-charging-1","component":"List","title":"Nearby",
                        "children":["row-charging-1-1"]},
                       {"id":"row-charging-1-1","component":"Row","title":"Queens Center"}]}
                    """, "Charging preview.");
            LinearLayout dashboard = mActivity.findViewById(R.id.dice_dashboard);
            await(() -> dashboard.getChildCount() == 2);
            ArrayList<View> found = new ArrayList<>();
            dashboard.findViewsWithText(found, "Queens Center", View.FIND_VIEWS_WITH_TEXT);
            assertThat(found).hasSize(1);
            mask.set(511);
            drive(mActivity, 511);
            await(() -> dashboard.getChildCount() == 1);
            found.clear();
            dashboard.findViewsWithText(found, "Queens Center", View.FIND_VIEWS_WITH_TEXT);
            assertThat(found).isEmpty();
        }
    }

    private static String base64(String text) {
        return java.util.Base64.getEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private static CheckBox dashboardCheckBox(LinearLayout dashboard) {
        for (int i = 1; i < dashboard.getChildCount(); i++) {
            LinearLayout row = (LinearLayout) dashboard.getChildAt(i);
            for (int j = 0; j < row.getChildCount(); j++) {
                LinearLayout tile = (LinearLayout) row.getChildAt(j);
                if (tile.getChildAt(1) instanceof CheckBox check) return check;
            }
        }
        throw new AssertionError("No checklist tile rendered");
    }

    private static LoopbackPolicyServer diceServer(AtomicInteger mask, AtomicInteger saveInvokes)
            throws Exception {
        return diceServer(mask, saveInvokes, "CONFIRM");
    }

    private static LoopbackPolicyServer diceServer(AtomicInteger mask, AtomicInteger saveInvokes,
            String secondDecision) throws Exception {
        return diceServer(mask, saveInvokes, secondDecision, new AtomicInteger());
    }

    private static LoopbackPolicyServer diceServer(AtomicInteger mask, AtomicInteger saveInvokes,
            String secondDecision, AtomicInteger admissions) throws Exception {
        return diceServer(mask, saveInvokes, secondDecision, admissions, () -> { });
    }

    private static LoopbackPolicyServer diceServer(AtomicInteger mask, AtomicInteger saveInvokes,
            String secondDecision, AtomicInteger admissions, ParkedAdmission beforeParkedAdmission)
            throws Exception {
        return new LoopbackPolicyServer((in, out) -> {
            Map<?, ?> call = request(in);
            if ("invoke".equals(call.get("op"))) {
                assertThat(mask.get()).isEqualTo(0);
                String action = (String) call.get("action");
                if ("checkout".equals(action)) {
                    saveInvokes.incrementAndGet();
                    reply(out, invoke(action, "CONFIRM", "CONSEQUENTIAL"));
                    return;
                }
                reply(out, "diceSaveList".equals(action)
                        ? invoke(action, saveInvokes.incrementAndGet() % 2 == 1
                                ? "CONFIRM" : secondDecision, "DESTRUCTIVE")
                        : invoke(action, "ALLOW", "NAVIGATION"));
                return;
            }
            assertThat(call.get("surfaceId")).isEqualTo("dice-errand");
            org.json.JSONObject decisions = new org.json.JSONObject();
            int reading = mask.get();
            Map<String, Map<?, ?>> definitions = new java.util.LinkedHashMap<>();
            for (Object item : (java.util.List<?>) call.get("components")) {
                Map<?, ?> def = (Map<?, ?>) item;
                definitions.put((String) def.get("id"), def);
            }
            reply(out, PolicyServiceClientTest.drive(reading,
                    diceProjection(definitions, (String) call.get("root"), reading, decisions)
                            .toString(),
                    decisions.toString()));
            assertThat(request(in).get("op")).isEqualTo("admit");
            if (reading == 0) beforeParkedAdmission.run();
            reply(out, "{\"admit\":\"allow\"}");
            admissions.incrementAndGet();
        });
    }

    @FunctionalInterface
    private interface ParkedAdmission {
        void run() throws InterruptedException;
    }

    private static final class AdmissionBarrier {
        private final AtomicReference<CountDownLatch> mRelease = new AtomicReference<>();

        void whileHeld(Runnable transition) {
            CountDownLatch release = new CountDownLatch(1);
            mRelease.set(release);
            try {
                transition.run();
            } finally {
                mRelease.set(null);
                release.countDown();
            }
        }

        void awaitRelease() throws InterruptedException {
            CountDownLatch release = mRelease.get();
            if (release != null) assertThat(release.await(2, TimeUnit.SECONDS)).isTrue();
        }
    }

    private static org.json.JSONObject diceProjection(Map<String, Map<?, ?>> definitions,
            String id, int mask, org.json.JSONObject decisions) throws org.json.JSONException {
        Map<?, ?> def = definitions.get(id);
        String type = (String) def.get("component");
        if (mask != 0 && !java.util.Set.of("Column", "Row", "Text", "Icon", "Divider", "Button")
                .contains(type)) return null;
        org.json.JSONArray children = new org.json.JSONArray();
        if (def.get("children") instanceof List<?> ids) {
            for (Object child : ids) {
                org.json.JSONObject projected = diceProjection(definitions, (String) child, mask,
                        decisions);
                if (projected != null) children.put(projected);
            }
        }
        if (def.get("action") instanceof String action) {
            decisions.put(id, "checkout".equals(action) && mask != 0 ? "REFUSE"
                    : "checkout".equals(action) || "diceSaveList".equals(action)
                    ? "CONFIRM" : "ALLOW");
        }
        return new org.json.JSONObject(def).put("type", type).put("children", children);
    }

    private void tap(String title) {
        CarUiContentListItem item = row(title);
        item.getOnClickListener().onClick(item);
    }

    private void start(LoopbackPolicyServer server) throws Exception {
        start(server, "winter");
    }

    private void start(LoopbackPolicyServer server, String surfaceId) throws Exception {
        mController = Robolectric.buildActivity(A2uiCarUiActivity.class).create().start().resume();
        mActivity = mController.get();
        drive(mActivity, 0);
        mActivity.mProcessor.setActionSink((surface, component, action, payload) ->
                mCorpusCalls.incrementAndGet());
        mActivity.setPolicyClientForTesting(server.client(), mApplied::incrementAndGet);
        assertThat(mActivity.selectCase(surfaceId)).isTrue();
    }

    private String emptyNote() {
        return ((TextView) mActivity.findViewById(R.id.empty_state)).getText().toString();
    }

    private java.util.List<String> titles() {
        return mActivity.renderedRowsForTesting().stream()
                .map(row -> ((CarUiContentListItem) row).getTitle().getPreferredText().toString())
                .collect(Collectors.toList());
    }

    private CarUiContentListItem row(String title) {
        return mActivity.renderedRowsForTesting().stream().map(CarUiContentListItem.class::cast)
                .filter(item -> title.contentEquals(item.getTitle().getPreferredText()))
                .findFirst().orElseThrow();
    }

    private void tapApply() {
        CarUiContentListItem apply = row("Apply");
        apply.getOnClickListener().onClick(apply);
    }

    private static AlertDialog confirmation() {
        return ShadowAlertDialog.getLatestAlertDialog();
    }

    private static void tick(long milliseconds) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(milliseconds));
    }

    static void await(BooleanSupplier ready) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(3);
        do {
            shadowOf(Looper.getMainLooper()).idle();
            if (ready.getAsBoolean()) return;
            Thread.sleep(5);
        } while (System.nanoTime() < deadline);
        assertThat(ready.getAsBoolean()).isTrue();
    }

    private static String root(String children) {
        return "{\"id\":\"root\",\"type\":\"Column\",\"children\":[" + children + "]}";
    }

    private static String parked() {
        return PolicyServiceClientTest.drive(0, PARKED,
                "{\"apply\":\"CONFIRM\",\"option\":\"ALLOW\"}");
    }

    static LoopbackPolicyServer winterServer() throws Exception {
        return new LoopbackPolicyServer((in, out) -> {
            Map<?, ?> call = request(in);
            if ("invoke".equals(call.get("op"))) {
                boolean option = "select".equals(call.get("action"));
                reply(out, option ? invoke("select", "ALLOW", "NAVIGATION")
                        : invoke("applyWinterSetup", "CONFIRM", "DESTRUCTIVE"));
            } else {
                assertThat(call.get("surfaceId")).isEqualTo("winter");
                assertThat((java.util.List<?>) call.get("components")).hasSize(4);
                reply(out, parked());
                assertThat(request(in).get("op")).isEqualTo("admit");
                reply(out, "{\"admit\":\"allow\"}");
            }
        });
    }

    private static String invoke(String action, String verdict, String cls) {
        return "{\"display\":\"driver\",\"mask\":0,\"trustworthy\":true,\"source\":\"delivered\","
                + "\"class\":\"" + cls + "\",\"action\":\"" + action + "\","
                + "\"decision\":\"" + verdict + "\"}";
    }
}
