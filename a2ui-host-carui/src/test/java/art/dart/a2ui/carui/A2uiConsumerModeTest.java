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

import static art.dart.a2ui.carui.A2uiHostCardsTest.started;
import static com.google.common.truth.Truth.assertThat;
import static org.robolectric.Shadows.shadowOf;

import android.app.AlertDialog;
import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import com.android.car.ui.core.CarUi;
import com.android.car.ui.core.CarUiInstaller;
import com.android.car.ui.recyclerview.CarUiContentListItem;
import com.android.car.ui.toolbar.MenuItem;
import com.android.car.ui.utils.CarUxRestrictionsUtil;

import art.dart.a2ui.policy.A2uiRestrictionPolicy;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.shadows.ShadowAlertDialog;

import java.util.Arrays;
import java.util.Collections;

/** Consumer screens: no engineering chrome, cards from the same rows, contextual confirmations. */
@RunWith(RobolectricTestRunner.class)
public class A2uiConsumerModeTest {

    private Application mApp;
    private int mOriginalFlags;

    @Before
    public void setUp() {
        mApp = RuntimeEnvironment.getApplication();
        CarUiInstaller.register(mApp);
        CarUxRestrictionsUtil.clearInstancesForTesting();
        mOriginalFlags = mApp.getApplicationInfo().flags;
        Settings.Global.putFloat(mApp.getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 0f);
    }

    @After
    public void tearDown() {
        shadowOf(Looper.getMainLooper()).idle();
        mApp.getApplicationInfo().flags = mOriginalFlags;
    }

    @Test
    public void engineeringChromeHidesUntilTechnicalDetailsAreAskedFor() {
        mApp.getApplicationInfo().flags |= ApplicationInfo.FLAG_DEBUGGABLE;
        A2uiCarUiActivity activity = started(A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE);
        activity.selectCase("now_playing");
        assertThat(activity.mProviderItem.isVisible()).isFalse();
        TextView badge = activity.findViewById(R.id.status_badge);
        assertThat(badge.getVisibility()).isEqualTo(View.GONE);
        // No demo label and no "Ask by voice" line: the microphone says it.
        assertThat(String.join(" ", texts(activity.getWindow().getDecorView(), true)))
                .doesNotContainMatch("(?i)demo|ask by voice|not sent");
        assertThat(activity.toolbarHiddenForTesting()).isTrue();

        // A long-press on the vehicle-state chip opens the details, the toolbar and the badge
        // with them; again closes them.
        activity.findViewById(R.id.drive_banner).performLongClick();
        assertThat(activity.mProviderItem.isVisible()).isTrue();
        assertThat(badge.getVisibility()).isEqualTo(View.VISIBLE);
        assertThat(activity.toolbarHiddenForTesting()).isFalse();
        activity.findViewById(R.id.drive_banner).performLongClick();
        assertThat(activity.mProviderItem.isVisible()).isFalse();
        assertThat(activity.toolbarHiddenForTesting()).isTrue();

        // So do the header row and the context title.
        activity.findViewById(R.id.presentation_header).performLongClick();
        assertThat(activity.mProviderItem.isVisible()).isTrue();
        activity.findViewById(R.id.presentation_header).performLongClick();
        activity.findViewById(R.id.surface_heading).performLongClick();
        assertThat(activity.mProviderItem.isVisible()).isTrue();
    }

    @Test
    public void winterCommuteKeepsTheDemoConsoleAvailableThroughDiagnostics() throws Exception {
        mApp.getApplicationInfo().flags |= ApplicationInfo.FLAG_DEBUGGABLE;
        try (LoopbackPolicyServer server = new LoopbackPolicyServer((in, out) -> { })) {
            A2uiCarUiActivity activity = started(A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE);
            activity.selectCase("search_and_filter");
            activity.setPolicyClientForTesting(server.client(), () -> { });
            View heading = activity.findViewById(R.id.surface_heading);
            heading.performLongClick();
            assertThat(activity.mProviderItem.isEnabled()).isTrue();
            assertThat(activity.selectCase("winter")).isTrue();
            assertThat(activity.mProviderItem.isEnabled()).isFalse();
            MenuItem console = CarUi.requireToolbar(activity).getMenuItems().stream()
                    .filter(item -> "Demo".contentEquals(item.getTitle())).findFirst().orElseThrow();
            assertThat(activity.toolbarHiddenForTesting()).isFalse();
            assertThat(console.isVisible()).isTrue();

            heading.performLongClick();
            assertThat(activity.toolbarHiddenForTesting()).isTrue();
            heading.performLongClick();
            assertThat(activity.toolbarHiddenForTesting()).isFalse();
            assertThat(console.isVisible()).isTrue();
            console.performClick();
            AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
            assertThat(dialog).isNotNull();
            android.widget.ListView cases = dialog.getListView();
            for (int i = 0; i < cases.getCount(); i++) {
                if ("Case: now_playing".equals(cases.getItemAtPosition(i))) {
                    cases.performItemClick(null, i, cases.getItemIdAtPosition(i));
                    break;
                }
            }
            shadowOf(Looper.getMainLooper()).idle();
            assertThat(activity.mHeaderMic.getVisibility()).isEqualTo(View.VISIBLE);
            assertThat(activity.mProviderItem.isEnabled()).isTrue();
        }
    }

    @Test
    public void aConsumerScreenHidesTheToolbarAndKeepsOneMicrophone() {
        A2uiCarUiActivity activity = started(A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE);
        // The engineering comparison keeps the OEM toolbar and its Speak item.
        assertThat(activity.toolbarHiddenForTesting()).isFalse();
        assertThat(activity.mHeaderMic.getVisibility()).isEqualTo(View.GONE);
        assertThat(activity.mSpeakItem.isVisible()).isTrue();

        activity.selectCase("now_playing");
        // No app title bar in a car: the toolbar's views go, and its title with them.
        assertThat(activity.toolbarHiddenForTesting()).isTrue();
        View title = viewWithText(activity.getWindow().getDecorView(),
                activity.getTitle().toString());
        assertThat(title == null || !title.isShown()).isTrue();
        // One microphone: the header's.
        assertThat(activity.mHeaderMic.getVisibility()).isEqualTo(View.VISIBLE);
        assertThat(activity.mHeaderMic.isEnabled()).isTrue();
        assertThat(activity.mSpeakItem.isVisible()).isFalse();
        // The context title, in the header row.
        assertThat(((TextView) activity.findViewById(R.id.surface_heading)).getText().toString())
                .isEqualTo(A2uiCarUiActivity.surfaceHeading("now_playing"));

        // A surface whose search survived keeps the toolbar that carries it.
        activity.selectCase("poi_discovery_order");
        assertThat(activity.mSearchItem.isVisible()).isTrue();
        assertThat(activity.toolbarHiddenForTesting()).isFalse();
        activity.selectCase("video_trailer");
        assertThat(activity.toolbarHiddenForTesting()).isTrue();
        assertThat(((TextView) activity.findViewById(R.id.surface_heading)).getText().toString())
                .isEqualTo(A2uiCarUiActivity.surfaceHeading("video_trailer"));
    }

    @Test
    public void visitorSurfacesShowCardsAndTheComparisonKeepsItsLists() {
        A2uiCarUiActivity activity = started(A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE);
        assertThat(activity.cardListForTesting().getVisibility()).isEqualTo(View.GONE);
        activity.selectCase("poi_discovery_order");
        assertThat(activity.cardListForTesting().getVisibility()).isEqualTo(View.VISIBLE);
        // The cards read the same rows: no more of them than the rows held, and a glance's worth.
        assertThat(activity.cardListForTesting().getAdapter().getItemCount())
                .isEqualTo(Math.min(activity.renderedRowsForTesting().size(),
                        A2uiCarUiActivity.MAX_CARDS_PARKED));
        assertThat(activity.findViewById(R.id.limited_column).getVisibility())
                .isEqualTo(View.GONE);
    }

    @Test
    public void cardsAreAGlanceFourParkedThreeMoving() {
        A2uiCarUiActivity activity = A2uiHostCardsTest.started(
                A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE);
        activity.selectCase("big_buck_bunny");
        // More rows than the cap, so the cap is what is measured.
        assertThat(activity.renderedRowsForTesting().size())
                .isGreaterThan(A2uiCarUiActivity.MAX_CARDS_PARKED);
        assertThat(activity.cardListForTesting().getAdapter().getItemCount())
                .isEqualTo(A2uiCarUiActivity.MAX_CARDS_PARKED);

        A2uiHostCardsTest.drive(activity, 0xff);
        assertThat(activity.renderedRowsForTesting().size())
                .isGreaterThan(A2uiCarUiActivity.MAX_CARDS_MOVING);
        assertThat(activity.cardListForTesting().getAdapter().getItemCount())
                .isEqualTo(A2uiCarUiActivity.MAX_CARDS_MOVING);

        // An untrusted reading is not parked: the moving cap.
        assertThat(A2uiCarUiActivity.cardCap(false)).isEqualTo(3);
        assertThat(A2uiCarUiActivity.cardCap(true)).isEqualTo(4);
    }

    @Test
    public void aConfirmationAsksTheActionsOwnQuestion() {
        A2uiCarUiActivity activity = started(A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE);
        activity.selectCase("poi_discovery_order");
        CarUiContentListItem order = A2uiHostCardsTest.row(activity, "Order cold brew + bagel");
        order.getOnClickListener().onClick(order);
        AlertDialog dialog = ShadowAlertDialog.getLatestAlertDialog();
        assertThat(texts(dialog.getWindow().getDecorView()))
                .contains("Order a cold brew and a bagel for pickup?");
        assertThat(dialog.getButton(AlertDialog.BUTTON_POSITIVE).getText().toString())
                .isEqualTo("Confirm");
        assertThat(dialog.getButton(AlertDialog.BUTTON_NEGATIVE).getText().toString())
                .isEqualTo("Cancel");
    }

    private static java.util.List<String> texts(View root) {
        return texts(root, false);
    }

    /** Every TextView's text under {@code root}; with {@code shownOnly}, only those drawn. */
    private static java.util.List<String> texts(View root, boolean shownOnly) {
        java.util.List<String> out = new java.util.ArrayList<>();
        if (shownOnly && root.getVisibility() != View.VISIBLE) return out;
        if (root instanceof TextView) out.add(((TextView) root).getText().toString());
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                out.addAll(texts(group.getChildAt(i), shownOnly));
            }
        }
        return out;
    }

    private static View viewWithText(View root, String text) {
        if (root instanceof TextView && text.contentEquals(((TextView) root).getText())) {
            return root;
        }
        if (root instanceof android.view.ViewGroup) {
            android.view.ViewGroup group = (android.view.ViewGroup) root;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = viewWithText(group.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }

    @Test
    public void cardsLiftMetaAndDropVoiceHintsButInventNothing() {
        CardListAdapter.Card route = CardListAdapter.cardFor("Arrive 2:41 PM · 19 min",
                Collections.singletonList("Hudson Yards → Brooklyn Museum"));
        assertThat(route.mTitle).isEqualTo("Arrive 2:41 PM");
        assertThat(route.mMeta).isEqualTo("19 min");

        CardListAdapter.Card cafe = CardListAdapter.cardFor("Fifth House Coffee Atelier",
                Arrays.asList("0.4 mi · Open until 6 PM", "say “order ahead”"));
        assertThat(cafe.mMeta).isEqualTo("0.4 mi");
        assertThat(cafe.mSubtitle).isEqualTo("Open until 6 PM");
        assertThat(cafe.mExtra).isEmpty();

        CardListAdapter.Card episode = CardListAdapter.cardFor("Now playing · Podcast",
                Collections.singletonList("Episode 12 (4/6)"));
        assertThat(episode.mSubtitle).isEqualTo("Episode 12");
        assertThat(episode.mMeta).isEqualTo("4/6");

        CardListAdapter.Card plain = CardListAdapter.cardFor("Today at the museum",
                Arrays.asList("Open 10 AM–5 PM", "Source · brooklynmuseum.org"));
        assertThat(plain.mMeta).isNull();
        assertThat(plain.mExtra).containsExactly("Source · brooklynmuseum.org");
    }
}
