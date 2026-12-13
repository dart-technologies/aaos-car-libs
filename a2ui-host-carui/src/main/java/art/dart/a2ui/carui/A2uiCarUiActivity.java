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

import android.app.Activity;
import android.app.AlertDialog;
import android.annotation.SuppressLint;
import android.app.Presentation;
import android.car.drivingstate.CarUxRestrictions;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.os.Build;
import android.os.Looper;
import android.os.Handler;
import android.Manifest;
import android.content.pm.PackageManager;
import android.provider.Settings;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.util.Base64;
import android.util.Log;
import android.view.Display;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.VideoView;
import android.window.OnBackInvokedCallback;
import android.window.OnBackInvokedDispatcher;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.car.ui.CarUiLayoutInflaterFactory;
import com.android.car.ui.FocusParkingView;
import com.android.car.ui.baselayout.Insets;
import com.android.car.ui.baselayout.InsetsChangedListener;
import com.android.car.ui.core.CarUi;
import com.android.car.ui.recyclerview.CarUiContentListItem;
import com.android.car.ui.recyclerview.CarUiListItem;
import com.android.car.ui.recyclerview.CarUiListItemAdapter;
import com.android.car.ui.recyclerview.CarUiRecyclerView;
import com.android.car.ui.recyclerview.DelegatingContentLimitingAdapter;
import com.android.car.ui.toolbar.ToolbarController;
import com.android.car.ui.toolbar.SearchMode;
import com.android.car.ui.toolbar.Tab;
import com.android.car.ui.utils.CarUxRestrictionsUtil;
import com.android.car.uxr.UxrContentLimiterImpl;

import art.dart.a2ui.agent.AgentProvider;
import art.dart.a2ui.agent.AgentTransport;
import art.dart.a2ui.agent.AgentTransportException;
import art.dart.a2ui.demo.DemoRestrictions;
import art.dart.a2ui.demo.DemoSurface;
import art.dart.a2ui.protocol.A2uiDisplayBinder;
import art.dart.a2ui.protocol.A2uiMessageProcessor;
import art.dart.a2ui.protocol.A2uiProtocolException;
import art.dart.a2ui.protocol.A2uiSurface;
import art.dart.a2ui.policy.A2uiValueLimits;
import art.dart.a2ui.policy.A2uiActionPolicy;
import art.dart.a2ui.policy.A2uiActionBinder;
import art.dart.a2ui.demo.DemoTrace;
import art.dart.a2ui.demo.UseCaseCorpus;
import com.android.car.ui.AlertDialogBuilder;
import android.widget.Toast;
import art.dart.a2ui.model.A2uiComponent;
import art.dart.a2ui.model.ComponentType;
import art.dart.a2ui.policy.A2uiHandoff;
import art.dart.a2ui.policy.A2uiPruner;
import art.dart.a2ui.policy.A2uiRestrictionPolicy;
import art.dart.a2ui.policy.A2uiVisibleTree;
import art.dart.a2ui.telemetry.A2uiTelemetry;
import art.dart.a2ui.telemetry.LogBackend;
import art.dart.a2ui.telemetry.TelemetryEvent;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Host B: the same A2UI surface as Host A, rendered by {@code car-ui-lib} through the OEM plugin.
 *
 * <p>Two lists over identical data, differing only in which of car-ui-lib's two content-limiting
 * mechanisms drives them: left, {@link DelegatingContentLimitingAdapter} driven by
 * {@link UxrContentLimiterImpl}; right, a bare {@link CarUiListItemAdapter} capped by
 * {@code CarUiRecyclerView.ItemCap}. Under {@code LIMIT_CONTENT} with three items over six rows
 * they report 4 and 3: the left adds a withheld-content row, the right truncates silently (see
 * {@code ContentLimitMechanismTest}). Unlike Host A, where the templates host enforces the limit,
 * here the app enforces it and a wiring mistake is invisible.
 */
// metalava api-lint: ForbiddenSuperClass and ProtectedMember, suppressed: rules for library API,
// and this is an application Activity whose protected methods are framework lifecycle overrides.
@SuppressWarnings("ForbiddenSuperClass")
public class A2uiCarUiActivity extends Activity implements InsetsChangedListener {

    private static final String TAG = "A2uiCarUiActivity";

    @VisibleForTesting
    final A2uiMessageProcessor mProcessor = DemoTrace.newProcessor();
    @NonNull private String mSurfaceId = DemoTrace.SURFACE_ID;

    /** The tree most recently rendered; the only thing voice may reach. */
    @Nullable
    private A2uiComponent mRenderedRoot;
    static final String POLICY_PENDING_NOTE = "Updating\u2026";
    static final String POLICY_UNAVAILABLE_NOTE = "Policy service unavailable";
    private TextView mEmptyState;

    /** Live recogniser, or null when not listening. Released in onStop. */
    @Nullable
    // Package-private so A2uiVoiceWiringTest can assert the recogniser is never constructed.
    @VisibleForTesting
    SpeechRecognizer mRecognizer;

    private static final int REQ_RECORD_AUDIO = 1;

    @Nullable
    private BroadcastReceiver mSpeakReceiver;

    @Nullable
    private BroadcastReceiver mHandoffReceiver;
    @Nullable private BroadcastReceiver mCaseReceiver;
    @Nullable private BroadcastReceiver mDiceTurnReceiver;
    @Nullable private BroadcastReceiver mAgentReceiver;
    @Nullable private BroadcastReceiver mPassengerReceiver;
    @Nullable private BroadcastReceiver mEndCardReceiver;
    /** The closing card: static host text, parked only. */
    private View mEndCard;
    /** Re-renders when the passenger surface changes what it plays. */
    private final PassengerDisplay.Listener mPassengerListener = this::onPassengerChanged;

    private void onPassengerChanged() {
        runOnMain(() -> {
            if (mRestrictions != null) refresh();
        });
    }

    /** The live-agent lane, or null: it exists only where {@link #debugBusAllowed} holds. */
    @Nullable
    @VisibleForTesting
    AgentLane mAgent;

    /** Toolbar chip cycling the providers. Debug builds only, like the lane. */
    @Nullable
    @VisibleForTesting
    com.android.car.ui.toolbar.MenuItem mProviderItem;

    /** True while {@link #mSurfaceId} names an agent surface, which lives on the lane's processor. */
    @VisibleForTesting
    boolean mShowingAgent;

    @Nullable private WinterOnboarding mWinter;
    @Nullable private DiceErrand mDice;
    private DiceTileDashboard mDiceDashboard;
    private View mDiceDashboardView;
    private boolean mDiceVoiceTurn;
    @Nullable private DiceChapter mDiceChapter;
    private DiceChapterView mDiceChapterView;
    @Nullable private DiceChapterView.Reservation mDiceReservation;
    private boolean mShowingDiceTiles;
    @Nullable private String mPendingDiceSpeech;

    private boolean showingWinter() {
        return !mShowingAgent && WinterOnboarding.SURFACE_ID.equals(mSurfaceId);
    }

    private boolean showingDice() {
        return !mShowingAgent && DiceErrand.SURFACE_ID.equals(mSurfaceId);
    }

    private boolean showingDiceTiles() {
        return !mShowingAgent && mShowingDiceTiles;
    }
    private boolean showingPolicyDemo() {
        return showingWinter() || showingDice();
    }

    /** The corpus surface to return to before the lane replaces its surfaces. */
    @NonNull private String mCorpusSurfaceId = DemoTrace.SURFACE_ID;

    /** {@code provider · NNN ms} while the lane is in use, else null. */
    @Nullable
    @VisibleForTesting
    String mAgentBadge;

    /** The window on the destination display, while a handoff is showing. Dismissed in onStop. */
    @Nullable
    private Presentation mHandoffPresentation;

    /** The display a surface is currently handed to, and its live restriction state. */
    @Nullable
    private CarUxRestrictionsUtil mHandoffDestination;

    /** Registered on {@link #mHandoffDestination} while the handoff is up; held in a field because
     * {@code CarUxRestrictionsUtil} keeps observers weakly. */
    @Nullable
    private CarUxRestrictionsUtil.OnUxRestrictionsChangedListener mHandoffUxrListener;

    /** The destination's rows. Mutated in place so its adapter is never replaced — same reason as
     * {@link #mItems}: replacing an adapter races the restriction listener that drives it. */
    private final List<CarUiListItem> mHandoffItems = new ArrayList<>();

    @Nullable
    private CarUiListItemAdapter mHandoffAdapter;

    /**
     * Each display's last genuine reading, captured before a synthetic one replaces it. Not cleared
     * by {@link #releaseHandoffState()}, one entry per display, and static: state that undoes
     * something must outlive what it undoes, and the synthetic reading lives in
     * {@code CarUxRestrictionsUtil}'s static per-display cache.
     */
    private static final android.util.SparseArray<CarUxRestrictions>
            sGenuineDestinationRestrictions = new android.util.SparseArray<>();

    /** Drops every captured genuine reading. Testing only: the static capture outlives a test. */
    @VisibleForTesting
    static void clearGenuineDestinationRestrictionsForTesting() {
        sGenuineDestinationRestrictions.clear();
    }

    /**
     * The rows currently standing on the destination display, exposed so a test can watch the
     * listener's effect rather than its bookkeeping.
     */
    @VisibleForTesting
    @NonNull
    List<CarUiListItem> handoffRowsForTesting() {
        return mHandoffItems;
    }

    /**
     * The live presentation, or null. Exposed so a test can dismiss it as the system does, which
     * fires only the dismiss listener, not onStop's explicit release.
     */
    @VisibleForTesting
    @Nullable
    Presentation handoffPresentationForTesting() {
        return mHandoffPresentation;
    }

    /** True while a destination is being watched. Pairs with {@link #handoffRowsForTesting}. */
    @VisibleForTesting
    boolean isWatchingDestinationForTesting() {
        return mHandoffUxrListener != null && mHandoffDestination != null;
    }

    /**
     * Decides and invokes on behalf of {@link CarUiRenderer} for this activity's display, through
     * {@link #mProcessor} so the policy is not copied into the host. Built in onCreate from
     * {@link #mRestrictions}; another display gets its own binder from {@code binderFor}.
     */
    @Nullable
    private A2uiDisplayBinder mActionBinder;

    /**
     * One display's render inputs, all derived from that display, as a value testable in a local
     * JVM. The allowed set and limits are snapshots that decide what to draw; the reader is live
     * and decides what may run when the finger lands.
     */
    @VisibleForTesting
    static final class DisplayScope {
        final Set<ComponentType> mAllowed;
        final A2uiValueLimits mLimits;
        final A2uiMessageProcessor.RestrictionReader mReader;
        final int mDisplayId;

        DisplayScope(@NonNull Set<ComponentType> allowed, @NonNull A2uiValueLimits limits,
                @NonNull A2uiMessageProcessor.RestrictionReader reader, int displayId) {
            mAllowed = allowed;
            mLimits = limits;
            mReader = reader;
            mDisplayId = displayId;
        }
    }

    /** What one display ended up with: the tree it shows, and the rows built from it. */
    @VisibleForTesting
    static final class Rendered {
        @Nullable final A2uiComponent mTree;
        @NonNull final List<CarUiListItem> mRows;

        Rendered(@Nullable A2uiComponent tree, @NonNull List<CarUiListItem> rows) {
            mTree = tree;
            mRows = rows;
        }
    }

    /**
     * The whole per-display pipeline as one testable call: prune, limit, bind, render. Everything
     * comes from {@code scope}, so the destination's tree cannot meet the source's authorization;
     * covered by {@code A2uiHostWiringTest}.
     */
    /** Reports the host-B session; split out so tests can fire it without an activity. */
    @VisibleForTesting
    static void reportSessionStart() {
        A2uiTelemetry.event(TelemetryEvent.SESSION_START, "root", "demo", "host", "b");
    }

    /**
     * Reports what a render pass drew: the pruned root's catalog type, or {@code empty} when
     * nothing survived. Surface ids are not reported — agent ids carry characters the scrubber
     * rejects.
     */
    @VisibleForTesting
    static void reportRendered(@Nullable A2uiComponent pruned) {
        String template = "empty";
        if (pruned != null && pruned.getType() != null) {
            template = pruned.getType().catalogName();
        }
        A2uiTelemetry.event(TelemetryEvent.TEMPLATE_RENDERED, "template", template, "host", "b");
    }

    @VisibleForTesting
    @NonNull
    static Rendered renderFor(@Nullable A2uiComponent projected,
            @NonNull DisplayScope scope, @NonNull A2uiMessageProcessor processor,
            @NonNull String surfaceId, @NonNull A2uiDisplayBinder.Outcome outcome) {
        A2uiComponent pruned = projected == null ? null
                : A2uiPruner.prune(projected, scope.mAllowed);
        if (pruned != null) {
            pruned = A2uiPruner.applyLimits(pruned, scope.mLimits);
        }
        reportRendered(pruned);
        // Both returned, so callers that need the tree as well as the rows — logEnforcement pairs
        // them to tell a refused Button from an inert Text — cannot re-derive it and drift.
        return new Rendered(pruned, CarUiRenderer.render(pruned, new StaleGuard(
                new A2uiDisplayBinder(processor, surfaceId, scope.mReader, outcome),
                () -> Log.i(TAG, "refused a control whose surface has been replaced"))));
    }

    /**
     * Refuses, rather than crashing on, a control whose surface no longer exists. Agent surfaces
     * are replaced on every ask and provider switch, while a drawn row can still be pressed.
     */
    @VisibleForTesting
    static final class StaleGuard implements A2uiActionBinder {
        private final A2uiActionBinder mDelegate;
        private final Runnable mOnStale;

        StaleGuard(@NonNull A2uiActionBinder delegate, @NonNull Runnable onStale) {
            mDelegate = delegate;
            mOnStale = onStale;
        }

        @Override
        @Nullable
        public A2uiActionPolicy.Decision decisionFor(@NonNull A2uiComponent component) {
            return mDelegate.decisionFor(component);
        }

        @Override
        public void onInvoke(@NonNull A2uiComponent component) {
            try {
                mDelegate.onInvoke(component);
            } catch (A2uiProtocolException gone) {
                mOnStale.run();
            }
        }
    }

    /** The processor that owns {@link #mSurfaceId}. */
    @NonNull
    private A2uiMessageProcessor surfaceProcessor() {
        if (showingWinter() && mWinter != null) return mWinter.mProcessor;
        return mShowingAgent && mAgent != null ? mAgent.processor() : mProcessor;
    }

    /** The current surface projected from its root, or null (renders nothing: fail closed). */
    @Nullable
    private A2uiComponent currentProjection() {
        if (showingPolicyDemo()) return null;
        A2uiSurface surface = surfaceProcessor().getSurface(mSurfaceId);
        try {
            return surface == null ? null : surface.project(DemoTrace.ROOT_ID);
        } catch (A2uiProtocolException unprojectable) {
            return null;
        }
    }

    /** {@link DisplayScope} for a live {@code CarUxRestrictionsUtil}. The host-side half. */
    @NonNull
    private static DisplayScope scopeFor(@NonNull CarUxRestrictionsUtil restrictions) {
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                restrictions.getRestrictionsSnapshot();
        CarUxRestrictions reading = snapshot.getRestrictions();
        CarUxRestrictionsUtil.RestrictionsSource source = snapshot.getSource();
        return new DisplayScope(allowedFor(source, reading), limitsFor(source, reading),
                readerFor(restrictions), restrictions.getDisplayId());
    }

    /**
     * A binder speaking for one display: it reads that display's restrictions, dispatches against
     * them, and shows its dialogs and toasts there ({@code uiContext}), so a destination control
     * never asks on the driver's screen.
     */
    @NonNull
    private A2uiDisplayBinder binderFor(@NonNull CarUxRestrictionsUtil restrictions,
            @NonNull Context uiContext) {
        return new A2uiDisplayBinder(surfaceProcessor(), mSurfaceId,
                readerFor(restrictions),
                outcomeOn(restrictions, uiContext));
    }

    /** What the host does with a decision, on the display the control is actually on. */
    @NonNull
    private A2uiDisplayBinder.Outcome outcomeOn(
            @NonNull CarUxRestrictionsUtil restrictions, @NonNull Context uiContext) {
        return (component, decision) -> {
            Log.i(TAG, "invoked " + component.getAction() + " on display "
                    + restrictions.getDisplayId() + " -> " + decision);
            if (mShowingAgent && mAgent != null) mAgent.onDecided(mSurfaceId, component, decision);
            switch (decision) {
                case ALLOW:
                    // Exact corpus-native handlers provide their own state/UI. Calling those
                    // controls "done" before the picker or route preview even opens is a lie.
                    if (mShowingAgent || DemoNativeContract.resolve(mSurfaceId, component) == null) {
                        Toast.makeText(uiContext, component.getTitle() + " — done",
                                Toast.LENGTH_SHORT).show();
                    }
                    break;
                case CONFIRM:
                    confirm(component, restrictions, uiContext);
                    break;
                case REFUSE:
                default:
                    // Reachable: the vehicle can start moving between building the list and the
                    // press.
                    Toast.makeText(uiContext, A2uiActionBinder.REFUSED_NOTE,
                            Toast.LENGTH_LONG).show();
                    break;
            }
        };
    }

    /**
     * Whether this display's vehicle state permits opening a microphone, by
     * {@code A2uiRestrictionPolicy}'s rule, shared with Host A. Static and parameterised so the
     * rule itself is tested; Host B's DEMO injection already carries provenance in the snapshot.
     */
    @VisibleForTesting
    static boolean allowsListening(
            @NonNull CarUxRestrictionsUtil.RestrictionsSource source,
            @NonNull CarUxRestrictions restrictions) {
        return A2uiRestrictionPolicy.allowsListening(
                restrictions.getActiveRestrictions(),
                isAuthoritative(source));
    }

    private static boolean isAuthoritative(
            @NonNull CarUxRestrictionsUtil.RestrictionsSource source) {
        return source == CarUxRestrictionsUtil.RestrictionsSource.DELIVERED
                || source == CarUxRestrictionsUtil.RestrictionsSource.DEMO;
    }

    /** One display's live vehicle state. Live — every call re-reads. */
    @NonNull
    private static A2uiMessageProcessor.RestrictionReader readerFor(
            @NonNull CarUxRestrictionsUtil restrictions) {
        return new A2uiMessageProcessor.RestrictionReader() {
            @Override
            public int activeRestrictions() {
                return restrictions.getCurrentRestrictions().getActiveRestrictions();
            }

            @Override
            public boolean isTrustworthy() {
                return isAuthoritative(restrictions.getRestrictionsSource());
            }

            @Override
            public A2uiMessageProcessor.RestrictionReading currentReading() {
                CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                        restrictions.getRestrictionsSnapshot();
                return new A2uiMessageProcessor.RestrictionReading(
                        snapshot.getRestrictions().getActiveRestrictions(),
                        isAuthoritative(snapshot.getSource()));
            }
        };
    }

    /**
     * Asks, then has the policy decide again when the driver answers
     * ({@code A2uiMessageProcessor.confirmAction}), against the display the control is on
     * ({@code restrictions}) and on that display ({@code uiContext}).
     */
    private void confirm(A2uiComponent component, CarUxRestrictionsUtil restrictions,
            Context uiContext) {
        A2uiDisplayBinder binder = binderFor(restrictions, uiContext);
        showConfirmation(uiContext, confirmTitle(component), confirmMessage(component),
                (dialog, which) -> {
                    int orders = mOrderSeq;
                    A2uiActionPolicy.Decision again;
                    try {
                        again = binder.confirm(component);
                    } catch (A2uiProtocolException surfaceReplaced) {
                        again = A2uiActionPolicy.Decision.REFUSE;
                    }
                    if (mShowingAgent && mAgent != null) {
                        mAgent.onConfirmed(mSurfaceId, component, again);
                    }
                    Log.i(TAG, "confirmation answered on display " + restrictions.getDisplayId()
                            + "; re-decided as " + again);
                    if (mOrderSeq != orders && uiContext == A2uiCarUiActivity.this) {
                        return; // the pickup card on this display is the confirmation
                    }
                    Toast.makeText(uiContext,
                            again == A2uiActionPolicy.Decision.REFUSE
                                    ? "Not available now — conditions changed"
                                    : component.getTitle() + " — done",
                            Toast.LENGTH_LONG).show();
                });
    }

    /**
     * The one confirmation layout, tapped or spoken: the question and its detail on one left edge,
     * Cancel and Confirm in one row at the bottom right. car-ui's builder offers no custom view
     * and stacks its buttons in a column at the side, so the dialog's content is replaced whole.
     * The visible pills handle touch, rotary and uiautomator; the framework buttons remain
     * detached from the window.
     */
    @VisibleForTesting
    @NonNull
    static AlertDialog showConfirmation(@NonNull Context uiContext, @NonNull CharSequence title,
            @Nullable CharSequence message, @NonNull DialogInterface.OnClickListener onConfirm) {
        AlertDialog dialog = new AlertDialog.Builder(uiContext)
                .setNegativeButton(R.string.a2ui_cancel, null)
                .setPositiveButton(R.string.a2ui_confirm, onConfirm)
                .create();
        View content = LayoutInflater.from(dialog.getContext())
                .inflate(R.layout.a2ui_confirm_dialog, null);
        ((TextView) content.findViewById(R.id.a2ui_confirm_title)).setText(title);
        TextView detail = content.findViewById(R.id.a2ui_confirm_message);
        detail.setText(message);
        detail.setVisibility(message == null || message.length() == 0 ? View.GONE : View.VISIBLE);
        dialog.show();
        // show() installs the framework's layout; this replaces it.
        dialog.setContentView(content);
        content.findViewById(R.id.a2ui_confirm_cancel).setOnClickListener(
                ignored -> dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick());
        content.findViewById(R.id.a2ui_confirm_ok).setOnClickListener(
                ignored -> {
                    if (!dialog.isShowing()) return;
                    try {
                        onConfirm.onClick(dialog, AlertDialog.BUTTON_POSITIVE);
                    } finally {
                        dialog.dismiss();
                    }
                });
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(R.drawable.a2ui_dialog_background);
            // As car-ui's builder does: rotary focus parks here instead of wrapping around.
            ((ViewGroup) window.getDecorView().getRootView())
                    .addView(new FocusParkingView(dialog.getContext()));
        }
        fitDialog(dialog, uiContext);
        return dialog;
    }

    /**
     * A confirmation is a sentence and two buttons: capped at {@link #DIALOG_MAX_WIDTH_DP} and
     * centred, never wider than the display less {@link #DIALOG_MARGIN_DP} each side, so the
     * message wraps rather than clipping a button at the edge.
     */
    @VisibleForTesting
    static void fitDialog(@NonNull AlertDialog dialog, @NonNull Context uiContext) {
        android.view.Window window = dialog.getWindow();
        if (window == null) return;
        android.util.DisplayMetrics metrics = uiContext.getResources().getDisplayMetrics();
        int margin = Math.round(DIALOG_MARGIN_DP * metrics.density);
        int cap = Math.round(DIALOG_MAX_WIDTH_DP * metrics.density);
        window.setLayout(Math.max(0, Math.min(metrics.widthPixels - 2 * margin, cap)),
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    /** Space kept between a confirm dialog and each side edge of its display. */
    static final int DIALOG_MARGIN_DP = 64;

    /** The widest a confirm dialog grows, on a wide display. */
    static final int DIALOG_MAX_WIDTH_DP = 720;

    private CarUxRestrictionsUtil mRestrictions;
    private ToolbarController mToolbar;
    @Nullable private String mPendingSearchQuery;
    private final Consumer<String> mSearchListener = query -> mPendingSearchQuery = query;
    private final Runnable mSearchCompletedListener = this::dispatchPendingSearch;
    // Package-private for the same reason mRecognizer is: the withholding half had no test, and
    // forcing setEnabled(true) left every suite green.
    @VisibleForTesting
    com.android.car.ui.toolbar.MenuItem mSpeakItem;
    @VisibleForTesting
    com.android.car.ui.toolbar.MenuItem mSearchItem;
    /** The debug console's toolbar entry; visible only with the technical details. */
    @Nullable private com.android.car.ui.toolbar.MenuItem mConsoleItem;
    private UxrContentLimiterImpl mLimiter;
    private TextView mStatusBadge;
    /** The vehicle-state chip: Parked, Driving, Simulated or Safe mode. */
    private View mBanner;
    private View mBannerDotView;
    private TextView mBannerTitle;
    private TextView mBannerDetail;
    @Nullable private DriverState.Kind mBannerKind;
    /** The chip's fill and dot as last set, where a state change's crossfade starts. */
    private int mChipFill;
    private int mChipDot;
    @Nullable private android.animation.ValueAnimator mChipAnimator;
    /**
     * The voice control on consumer screens, where the toolbar (and its Speak item) is hidden.
     * Withheld by refresh() under the same rule as {@link #mSpeakItem}.
     */
    @VisibleForTesting
    android.widget.ImageButton mHeaderMic;
    /** The OEM toolbar's views this activity hid, to give back exactly; empty while shown. */
    private final List<View> mHiddenChrome = new ArrayList<>();
    /** car-ui-lib's last insets, re-applied when the toolbar hides or returns. */
    @Nullable private Insets mCarUiInsets;
    /** The transient "what changed" line, and what it diffs against. */
    private TextView mChangeStrip;
    /** The change line shows beside the chip; the context title steps aside while it does. */
    private boolean mStripShowing;
    private boolean mSurfaceHeadingWanted = true;
    private final Runnable mHideChangeStrip = this::hideChangeStrip;
    private final Handler mStripHandler = new Handler(Looper.getMainLooper());
    @Nullable private A2uiComponent mLastPrunedTree;
    private int mLastVisibleRows = -1;
    @Nullable private String mLastSurfaceKey;
    private TextView mSurfaceHeading;
    private TextView mStatus;
    private boolean mDiagnosticsExpanded;
    private TextView mLimitedLabel;
    private TextView mUnlimitedLabel;
    private View mUnlimitedColumn;
    private CarUiRecyclerView mLimitedList;
    private CarUiRecyclerView mUnlimitedList;
    private BroadcastReceiver mDemoReceiver;
    @VisibleForTesting
    DemoMediaController mDemoMedia;
    @Nullable private AlertDialog mDemoContentDialog;
    @Nullable private String mDemoDialogComponentId;
    @Nullable private ComponentType mDemoDialogRequiredType;
    private View mContentColumns;
    private FrameLayout mVideoStage;
    /** Visitor surfaces' cards over {@link #mItems}; the car-ui lists stay the enforcement. */
    private RecyclerView mCardList;
    private CardListAdapter mCards;
    private View mLimitedColumn;
    /** Large imagery for one surviving component; see {@link #updateVisualPanel}. */
    private View mVisualPanel;
    private ImageView mVisualPanelImage;
    private TextView mVisualPanelTitle;
    private TextView mVisualPanelCaption;
    /** Parked-only artwork, tracked like the video: its component must survive, VIDEO allowed. */
    private ArtworkSlideshow mSlideshow;
    @Nullable private OnBackInvokedCallback mGalleryBack;
    /** The parked-only full-bleed video, or null. Tracked like a dialog, with VIDEO required. */
    @Nullable private VideoView mVideoView;
    @Nullable private OnBackInvokedCallback mVideoBack;
    /** The open video is driver media in the player: parked-only on top of VIDEO. */
    private boolean mVideoParkedOnly;
    private View mVideoTitleOverlay;
    private TextView mVideoTitle;
    private TextView mVideoCredit;
    private final Runnable mFadeVideoTitle = this::fadeVideoTitle;
    @Nullable private DemoAudio mAudio;
    /** Between onStart and onStop. The debug bus outlives that window; sound must not. */
    private boolean mStarted;

    /** Set by a confirmed DEMO pickup order; the card reads its words from the trace. */
    @VisibleForTesting
    boolean mOrderPlaced;
    /** Bumped per placed order, so a confirmation can tell the card answered it. */
    private int mOrderSeq;
    private boolean mDroveWithOrder;
    /** Host row keys drawn at the last refresh, for the "collapsed" half of the change line. */
    private final List<String> mLastHostKeys = new ArrayList<>();
    /** The journey the commitment fields above belong to. */
    @Nullable private HostJourney mJourney;
    /** Parked again after driving with an order: the arrival moment. */
    @VisibleForTesting
    boolean mArrived;
    /** Last authoritative reading was parked; null when the reading is not trusted. */
    @Nullable private Boolean mWasParked;
    /** An agent turn is in flight; a thinking row stands in for streaming. */
    @VisibleForTesting
    boolean mAgentThinking;

    /** Diff keys and content signatures for {@link #mItems}, index for index. */
    private final List<String> mItemKeys = new ArrayList<>();
    private final List<String> mItemSignatures = new ArrayList<>();
    /** Bumped with every binder change, so no row survives into another surface. */
    private int mRowEpoch;
    /** The reading the rows were built from. A new one swaps instantly, then crossfades. */
    @Nullable private String mLastReading;
    /** The installed item animators, null while the animator scale is 0. */
    @Nullable private RecyclerView.ItemAnimator mLimitedAnimator;
    @Nullable private RecyclerView.ItemAnimator mUnlimitedAnimator;
    private boolean mAnimatorsApplied;

    /** The one list both adapters read. Mutated in place so neither adapter is ever replaced. */
    private final List<CarUiListItem> mItems = new ArrayList<>();

    private CarUiListItemAdapter mLimitedDelegate;
    private DelegatingContentLimitingAdapter<?> mLimited;
    private CarUiListItemAdapter mUnlimited;

    /** The last genuine reading, captured before the first demo injection overwrites it. */
    @Nullable
    private CarUxRestrictions mGenuineRestrictions;

    /** Accepted synthetic state for this host only; never presented as live provenance. */
    @Nullable
    private Integer mDemoOverride;

    static final String EXTRA_WINTER_COMMUTE = "art.dart.a2ui.carui.extra.WINTER_COMMUTE";
    static final String EXTRA_DICE_ERRAND = "art.dart.a2ui.carui.extra.DICE_ERRAND";
    static final String EXTRA_LAB_POLICY_SOCKET = "art.dart.a2ui.carui.extra.LAB_POLICY_SOCKET";
    private static final String STATE_DICE_ERRAND = "diceErrand";
    private static final String WINTER_OPTION_ACTION = "select";
    private PolicyRenderGate mPolicyGate;
    @Nullable private PolicyLocalReading mPolicyLocalReading;
    private AlertDialog mPolicyConfirmation;
    private PolicyServiceClient mPolicyClient;
    private Runnable mWinterAppliedListener = () -> { };

    private record PolicyLocalReading(CarUxRestrictionsUtil.RestrictionsSource source, int mask,
            boolean requiresOptimization, int maxString, int maxItems, int maxDepth) {
        static PolicyLocalReading from(CarUxRestrictionsUtil.RestrictionsSource source,
                CarUxRestrictions restrictions) {
            return new PolicyLocalReading(source, restrictions.getActiveRestrictions(),
                    restrictions.isRequiresDistractionOptimization(),
                    restrictions.getMaxRestrictedStringLength(),
                    restrictions.getMaxCumulativeContentItems(), restrictions.getMaxContentDepth());
        }
    }

    private final CarUxRestrictionsUtil.OnUxRestrictionsChangedListener mUxrListener =
            this::onLocalRestrictionsChanged;

    private void onLocalRestrictionsChanged(CarUxRestrictions delivered) {
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot = mRestrictions.getRestrictionsSnapshot();
        PolicyLocalReading event = PolicyLocalReading.from(snapshot.getSource(), delivered);
        runOnMain(() -> {
            if (mPolicyGate == null) {
                refresh();
                return;
            }
            PolicyLocalReading current = currentPolicyLocalReading();
            if (!event.equals(mPolicyLocalReading) || !current.equals(mPolicyLocalReading)) {
                mPolicyLocalReading = current;
                mPolicyGate.restart();
            }
        });
    }

    private PolicyLocalReading currentPolicyLocalReading() {
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot = mRestrictions.getRestrictionsSnapshot();
        return PolicyLocalReading.from(snapshot.getSource(), snapshot.getRestrictions());
    }

    private void runOnMain(@NonNull Runnable work) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            work.run();
        } else {
            new Handler(Looper.getMainLooper()).post(work);
        }
    }

    @Override
    // ProtectedMember: a framework-fixed lifecycle signature. See the class comment.
    @SuppressWarnings("ProtectedMember")
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mPolicyClient = PolicyServiceClient.forHost(
                (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0,
                getIntent().getBooleanExtra(EXTRA_LAB_POLICY_SOCKET, false));
        // Debuggable builds log telemetry to logcat; release stays silent until Firebase lands.
        // Same rule as Host A's service; the activity is this host's entry point.
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            A2uiTelemetry.install(new LogBackend());
        }
        reportSessionStart();
        setContentView(R.layout.a2ui_carui_activity);

        // Supplied by the OEM's plugin, so a vendor restyles it without rebuilding this app.
        mToolbar = CarUi.requireToolbar(this);
        mToolbar.setTitle(getTitle());
        // Held so refresh() can withhold it, as Host A does
        // (A2uiShowcaseScreenVoiceTest#theSpeakActionIsWithheldWhenTheVehicleForbidsTranscription);
        // startListening()'s own check is the enforcement.
        mSpeakItem = com.android.car.ui.toolbar.MenuItem.builder(this)
                .setTitle(R.string.a2ui_speak)
                .setIcon(R.drawable.a2ui_ic_mic)
                .setOnClickListener(ignored -> startListening())
                .build();
        // Search-capable corpus cases expose an OEM-styled affordance, but selecting the case must
        // not immediately enter edit mode and cover the demo with an IME. The driver explicitly
        // opens search; refresh() can still withdraw it synchronously if the field is pruned.
        mSearchItem = com.android.car.ui.toolbar.MenuItem.builder(this)
                .setToSearch()
                .setVisible(false)
                .setOnClickListener(ignored -> beginNativeSearch())
                .build();
        List<com.android.car.ui.toolbar.MenuItem> menuItems = new ArrayList<>();
        menuItems.add(mSpeakItem);
        menuItems.add(mSearchItem);
        if (debugBusAllowed(getApplicationInfo(), Build.TYPE)) {
            // Engineering console: shown with the technical details (tap the banner), not on
            // the presentation screen.
            mConsoleItem = com.android.car.ui.toolbar.MenuItem.builder(this)
                    .setTitle("Demo")
                    .setVisible(false)
                    .setOnClickListener(ignored -> showDemoConsole())
                    .build();
            menuItems.add(mConsoleItem);
            mAgent = AgentLane.create(this, getMainExecutor(), mAgentListener);
            // Engineering, like the console: shown only with the technical details.
            mProviderItem = com.android.car.ui.toolbar.MenuItem.builder(this)
                    .setTitle(providerLabel(mAgent.provider()))
                    .setVisible(false)
                    .setOnClickListener(ignored -> cycleProvider())
                    .build();
            menuItems.add(mProviderItem);
        }
        mToolbar.setMenuItems(menuItems);
        mToolbar.registerSearchListener(mSearchListener);
        mToolbar.registerSearchCompletedListener(mSearchCompletedListener);

        mStatusBadge = findViewById(R.id.status_badge);
        mBanner = findViewById(R.id.drive_banner);
        mBannerDotView = findViewById(R.id.drive_banner_dot);
        mBannerTitle = findViewById(R.id.drive_banner_title);
        mBannerDetail = findViewById(R.id.drive_banner_detail);
        mChangeStrip = findViewById(R.id.change_strip);
        mSurfaceHeading = findViewById(R.id.surface_heading);
        mStatus = findViewById(R.id.status);
        boolean mayShowDiagnostics = debugBusAllowed(getApplicationInfo(), Build.TYPE);
        mStatusBadge.setClickable(mayShowDiagnostics);
        mStatusBadge.setFocusable(mayShowDiagnostics);
        if (mayShowDiagnostics) {
            mStatusBadge.setOnClickListener(ignored -> setDiagnosticsExpanded(
                    !mDiagnosticsExpanded));
            // Consumer screens show no engineering affordance: technical details, the console and
            // the provider chip sit behind a long-press on the header row, its vehicle-state chip
            // or its context title (and on the toolbar's title, where the toolbar shows).
            View.OnLongClickListener details = ignored -> {
                setDiagnosticsExpanded(!mDiagnosticsExpanded);
                return true;
            };
            mSurfaceHeading.setOnLongClickListener(details);
            mBanner.setOnLongClickListener(details);
            findViewById(R.id.presentation_header).setOnLongClickListener(details);
            getWindow().getDecorView().post(() -> attachTitleLongPress(details));
        }
        mHeaderMic = findViewById(R.id.header_mic);
        // The same entry as the toolbar's Speak item: startListening() asks the vehicle first.
        mHeaderMic.setOnClickListener(ignored -> startListening());
        mEmptyState = findViewById(R.id.empty_state);
        mLimitedLabel = findViewById(R.id.limited_label);
        mUnlimitedLabel = findViewById(R.id.unlimited_label);
        mUnlimitedColumn = findViewById(R.id.unlimited_column);
        mLimitedList = findViewById(R.id.limited_list);
        LinearLayout diceDashboard = findViewById(R.id.dice_dashboard);
        mDiceDashboardView = diceDashboard;
        mDiceDashboard = new DiceTileDashboard(diceDashboard);
        mDiceChapterView = new DiceChapterView(diceDashboard);
        mUnlimitedList = findViewById(R.id.unlimited_list);
        mLimitedList.setLayoutManager(new LinearLayoutManager(this));
        mUnlimitedList.setLayoutManager(new LinearLayoutManager(this));
        mLimitedColumn = findViewById(R.id.limited_column);
        mCardList = findViewById(R.id.card_list);
        mCardList.setLayoutManager(new LinearLayoutManager(this));
        mCardList.setItemAnimator(null);
        mCards = new CardListAdapter(mItems);
        mCardList.setAdapter(mCards);
        // A recorded frame never shows half a card: one that does not fit is hidden, not cut.
        mCardList.getViewTreeObserver().addOnGlobalLayoutListener(this::hidePartialCards);
        mCardList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView view, int dx, int dy) {
                hidePartialCards();
            }
        });
        mContentColumns = findViewById(R.id.content_columns);
        mVideoStage = findViewById(R.id.video_stage);
        findViewById(R.id.video_close).setOnClickListener(ignored -> dismissDemoContent());
        mVideoTitleOverlay = findViewById(R.id.video_title_overlay);
        mVideoTitle = findViewById(R.id.video_title);
        mVideoCredit = findViewById(R.id.video_credit);
        // A tap on the picture brings the player's title back for a moment.
        mVideoStage.setOnClickListener(ignored -> showVideoTitle());
        mVisualPanel = findViewById(R.id.visual_panel);
        mVisualPanelImage = findViewById(R.id.visual_panel_image);
        mVisualPanelTitle = findViewById(R.id.visual_panel_title);
        mVisualPanelCaption = findViewById(R.id.visual_panel_caption);
        mVisualPanel.setClipToOutline(true);
        mSlideshow = new ArtworkSlideshow(findViewById(R.id.gallery_stage),
                findViewById(R.id.gallery_backdrop), findViewById(R.id.gallery_image),
                findViewById(R.id.gallery_title), findViewById(R.id.gallery_caption),
                findViewById(R.id.gallery_credit), findViewById(R.id.gallery_counter),
                this::animationsEnabled);
        findViewById(R.id.gallery_close).setOnClickListener(ignored -> dismissDemoContent());
        mEndCard = findViewById(R.id.end_card);
        bindEndCardBullets(findViewById(R.id.end_card_bullets));
        PassengerDisplay.addListener(mPassengerListener);

        mRestrictions = CarUxRestrictionsUtil.getInstance(this);
        mLimiter = new UxrContentLimiterImpl(this, R.xml.uxr_config);

        // Protocol state is retained so an action can travel back to its surface.
        mProcessor.processAll(DemoTrace.messages());
        for (UseCaseCorpus.UseCase useCase : UseCaseCorpus.all()) {
            mProcessor.processAll(useCase.getMessages());
        }
        // The processor's own reader is this display's: the fallback for any call that names no
        // display. A handed-off control uses its own (binderFor()).
        mProcessor.setRestrictionReader(readerFor(mRestrictions));
        if (mAgent != null) {
            mAgent.processor().setRestrictionReader(readerFor(mRestrictions));
        }
        // This activity's own display, and this activity as the UI context — which for display 0 is
        // the same thing said twice, and is exactly why the destination case needed both spelled out.
        mActionBinder = binderFor(mRestrictions, this);
        mProcessor.setActionSink((surfaceId, componentId, action, payload) -> {
            Log.i(TAG, "action dispatched: surface=" + surfaceId + " component=" + componentId
                    + " action=" + action);
            if ("handoff_to_driver".equals(surfaceId) && "send".equals(componentId)
                    && "demo.handoff_to_driver".equals(action)) {
                runOnMain(this::showHandoffTargets);
            }
            // An agent surface may reuse a corpus id; native handlers belong to the corpus alone.
            if (!mShowingAgent && surfaceId.equals(mSurfaceId)) {
                runOnMain(() -> handleNativeDemoAction(componentId, payload));
            }
        });

        mDemoMedia = new DemoMediaController(this);
        mAudio = new DemoAudio(this, DemoAudio.SFX_ASSETS);

        // Both adapters are built once over the same list. UxrContentLimiterImpl.setAdapter() does
        // not push the current limit (only start()'s listener does), and replacing adapters per
        // refresh races the limiter's listener, whose notification order is unspecified.
        mLimitedDelegate = new CarUiListItemAdapter(mItems);
        mLimited = new DelegatingContentLimitingAdapter<>(mLimitedDelegate, R.id.a2ui_list);
        mUnlimited = new CarUiListItemAdapter(mItems);
        mLimitedList.setAdapter(mLimited);
        mUnlimitedList.setAdapter(mUnlimited);
        mLimiter.setAdapter(mLimited);

        Bundle diceState = savedInstanceState == null ? null
                : savedInstanceState.getBundle(STATE_DICE_ERRAND);
        String beat = getIntent().getStringExtra(DebugBroadcasts.EXTRA_CASE_ID);
        if (diceState != null) {
            String restoredBeat = diceState.getString("beat");
            selectCase(restoredBeat == null ? DiceErrand.SURFACE_ID : restoredBeat, diceState);
        } else if (DiceErrand.Beat.from(beat) != null || DiceChapter.fromCase(beat) != null) {
            selectCase(beat);
        } else if (getIntent().getBooleanExtra(EXTRA_DICE_ERRAND, false)) {
            selectCase(DiceErrand.SURFACE_ID, diceState);
        } else if (getIntent().getBooleanExtra(EXTRA_WINTER_COMMUTE, false)) {
            selectCase(WinterOnboarding.SURFACE_ID);
        }
        registerDemoReceiverIfDebuggable();
    }

    @Override
    @SuppressWarnings("ProtectedMember")
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (showingDice() && mDiceChapter != null && !mDiceVoiceTurn) {
            Bundle chapterState = new Bundle();
            chapterState.putString("beat", mDiceChapter.caseId());
            if (mDiceReservation != null) {
                chapterState.putBundle("reservation", mDiceReservation.saveState());
            }
            outState.putBundle(STATE_DICE_ERRAND, chapterState);
        } else if (showingDice() && mDice != null && !mDiceVoiceTurn) {
            outState.putBundle(STATE_DICE_ERRAND, mDice.saveState());
        }
    }

    private void setPolicyGate(PolicyServiceClient client,
            @Nullable PolicyServiceClient.Proposal proposal) {
        dismissHandoffPresentation();
        stopListening();
        dismissDemoContent();
        hideEndCard();
        mPolicyLocalReading = currentPolicyLocalReading();
        mPolicyGate = new PolicyRenderGate(client, proposal, new Handler(Looper.getMainLooper()),
                () -> refreshPolicyRows(mRestrictions.getRestrictionsSnapshot()),
                () -> mPendingDiceSpeech = null);
        configureNativeChrome(null);
        mHeaderMic.setVisibility(View.GONE);
        mSpeakItem.setVisible(false);
        if (mProviderItem != null) mProviderItem.setEnabled(false);
        mLimitedColumn.setVisibility(View.VISIBLE);
        mLimitedLabel.setVisibility(View.GONE);
        mUnlimitedColumn.setVisibility(View.GONE);
        mCardList.setVisibility(View.GONE);
        mVisualPanel.setVisibility(View.GONE);
        mChangeStrip.setVisibility(View.GONE);
        mSurfaceHeading.setText(showingDice() ? "DICE · Queens Center" : "Winter commute setup");
        applyToolbarVisibility(mDiagnosticsExpanded);
        if (mStarted) mPolicyGate.start();
    }

    @VisibleForTesting
    void setPolicyClientForTesting(PolicyServiceClient client, Runnable action) {
        mPolicyClient = client;
        mWinterAppliedListener = action;
        if (showingDice() && mPolicyGate != null) {
            mPolicyGate.close();
            setPolicyGate(client, mDiceChapter == null ? diceProposal()
                    : chapterProposal(mDiceChapter, !mDiceVoiceTurn));
        }
    }

    @Override
    // ProtectedMember: a framework-fixed lifecycle signature. See the class comment.
    @SuppressWarnings("ProtectedMember")
    protected void onStart() {
        super.onStart();
        // The limiter first: its registration seeds the adapter's limit before the first refresh.
        mLimiter.start();
        mRestrictions.register(mUxrListener);
        mStarted = true;
        if (mPolicyGate == null) refresh();
        else mPolicyGate.start();
    }

    @Override
    // ProtectedMember: a framework-fixed lifecycle signature. See the class comment.
    @SuppressWarnings("ProtectedMember")
    protected void onStop() {
        // A live recogniser holds the microphone. Leaving one running behind a backgrounded
        // activity is the kind of thing that shows up as a permanently-lit mic indicator.
        stopListening();
        // A Presentation lives on another display and would outlive this activity.
        dismissHandoffPresentation();
        dismissDemoContent();
        if (mDemoMedia != null) {
            mDemoMedia.stop();
        }
        mStarted = false;
        mPendingDiceSpeech = null;
        if (mPolicyGate != null) mPolicyGate.stop();
        if (mAudio != null) {
            mAudio.quiet();
        }
        super.onStop();
        mRestrictions.unregister(mUxrListener);
        mLimiter.stop();
    }

    @Override
    // ProtectedMember: a framework-fixed lifecycle signature. See the class comment.
    @SuppressWarnings("ProtectedMember")
    protected void onDestroy() {
        super.onDestroy();
        if (mPolicyGate != null) mPolicyGate.close();
        if (mDemoMedia != null) {
            mDemoMedia.release();
            mDemoMedia = null;
        }
        if (mAudio != null) {
            mAudio.release();
            mAudio = null;
        }
        if (mToolbar != null) {
            mToolbar.unregisterSearchListener(mSearchListener);
            mToolbar.unregisterSearchCompletedListener(mSearchCompletedListener);
        }
        if (mDemoReceiver != null) {
            unregisterReceiver(mDemoReceiver);
            mDemoReceiver = null;
        }
        if (mSpeakReceiver != null) {
            unregisterReceiver(mSpeakReceiver);
            mSpeakReceiver = null;
        }
        if (mHandoffReceiver != null) {
            unregisterReceiver(mHandoffReceiver);
            mHandoffReceiver = null;
        }
        if (mCaseReceiver != null) {
            unregisterReceiver(mCaseReceiver);
            mCaseReceiver = null;
        }
        if (mDiceTurnReceiver != null) {
            unregisterReceiver(mDiceTurnReceiver);
            mDiceTurnReceiver = null;
        }
        if (mAgentReceiver != null) {
            unregisterReceiver(mAgentReceiver);
            mAgentReceiver = null;
        }
        if (mPassengerReceiver != null) {
            unregisterReceiver(mPassengerReceiver);
            mPassengerReceiver = null;
        }
        if (mEndCardReceiver != null) {
            unregisterReceiver(mEndCardReceiver);
            mEndCardReceiver = null;
        }
        PassengerDisplay.removeListener(mPassengerListener);
        if (mAgent != null) {
            mShowingAgent = false;
            mAgent.close();
            mAgent = null;
        }
    }

    /** Required by car-ui-lib's base layout; this activity draws edge to edge inside it. */
    @Override
    public void onCarUiInsetsChanged(@NonNull Insets insets) {
        mCarUiInsets = insets;
        applyInsets();
    }

    /**
     * Pads the content and the full-screen overlays by car-ui-lib's insets, less the share of the
     * top inset that belonged to a toolbar this activity hid: its views keep their last bounds
     * while gone, and a toolbar never laid out covered nothing.
     */
    private void applyInsets() {
        Insets insets = mCarUiInsets;
        if (insets == null) return;
        int top = insets.getTop();
        if (!mHiddenChrome.isEmpty()) {
            int covered = 0;
            for (View view : mHiddenChrome) covered = Math.max(covered, view.getBottom());
            top = Math.max(0, top - covered);
        }
        findViewById(R.id.content_root).setPadding(
                insets.getLeft(), top, insets.getRight(), insets.getBottom());
        findViewById(R.id.video_stage).setPadding(
                insets.getLeft(), top, insets.getRight(), insets.getBottom());
        // Overlays sit below the OEM toolbar when it shows, which car-ui-lib draws above the
        // content; without it they take the full height.
        View gallery = findViewById(R.id.gallery_stage);
        gallery.setPadding(insets.getLeft(), top, insets.getRight(), insets.getBottom());
        View end = findViewById(R.id.end_card);
        int side = Math.round(96 * getResources().getDisplayMetrics().density);
        end.setPadding(insets.getLeft() + side, top, insets.getRight() + side,
                insets.getBottom());
    }

    /** The tag car-ui-lib's base layout puts on the view it insets the content's top by. */
    private static final String TOP_INSET_TAG = "car_ui_top_inset";

    /**
     * The OEM toolbar: the base layout's child (beside the content container, which it overlays
     * and insets) that holds the view tagged {@link #TOP_INSET_TAG}. Only that one view, so
     * rotary's focus-parking view and any other overlay stay; a layout without the tag (a toolbar
     * at the side or bottom, an unknown plugin) keeps its toolbar.
     */
    @NonNull
    private List<View> toolbarChrome() {
        List<View> chrome = new ArrayList<>();
        View content = findViewById(android.R.id.content);
        if (content == null || !(content.getParent() instanceof View)) return chrome;
        View container = (View) content.getParent();
        if (!(container.getParent() instanceof ViewGroup)) return chrome;
        ViewGroup base = (ViewGroup) container.getParent();
        View toolbar = base.findViewWithTag(TOP_INSET_TAG);
        while (toolbar != null && toolbar.getParent() != base) {
            toolbar = toolbar.getParent() instanceof View ? (View) toolbar.getParent() : null;
        }
        if (toolbar != null && toolbar != container) chrome.add(toolbar);
        return chrome;
    }

    /**
     * A consumer screen gives the toolbar's height to its content: a car has no app title bar.
     * It shows for the engineering comparison, with the technical details (console, provider),
     * and while it carries native chrome the surface earned (search, tabs). Only views this
     * activity hid are shown again, so an OEM layout's own hidden views stay hidden.
     */
    private void applyToolbarVisibility(boolean shown) {
        if (shown) {
            if (mHiddenChrome.isEmpty()) return;
            for (View view : mHiddenChrome) view.setVisibility(View.VISIBLE);
            mHiddenChrome.clear();
        } else {
            if (!mHiddenChrome.isEmpty()) return;
            for (View view : toolbarChrome()) {
                if (view.getVisibility() == View.VISIBLE) {
                    view.setVisibility(View.GONE);
                    mHiddenChrome.add(view);
                }
            }
            if (mHiddenChrome.isEmpty()) return;
        }
        applyInsets();
    }

    @VisibleForTesting
    boolean toolbarHiddenForTesting() {
        return !mHiddenChrome.isEmpty();
    }

    /**
     * Starts listening, asking for the microphone first if needed. (Host A can record too, via
     * {@code androidx.car.app.media.CarAudioRecord}.)
     */
    // Package-private so A2uiVoiceGateTest can pin that this method asks the gate.
    @VisibleForTesting
    void startListening() {
        if (showingPolicyDemo()) return;
        // The vehicle is asked first, before the permission and the recogniser, so the refusal
        // depends on neither.
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                mRestrictions.getRestrictionsSnapshot();
        if (!allowsListening(snapshot.getSource(), snapshot.getRestrictions())) {
            Toast.makeText(this, A2uiActionBinder.REFUSED_NOTE, Toast.LENGTH_LONG).show();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_RECORD_AUDIO);
            return;
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            // Said out loud: emulator images often have no recognition service.
            Toast.makeText(this, "No speech recognition service on this device",
                    Toast.LENGTH_LONG).show();
            return;
        }
        stopListening();
        mRecognizer = SpeechRecognizer.createSpeechRecognizer(this);
        mRecognizer.setRecognitionListener(new RecognitionListenerAdapter() {
            @Override
            public void onResults(Bundle results) {
                List<String> heard = results.getStringArrayList(
                        SpeechRecognizer.RESULTS_RECOGNITION);
                onHeard(heard == null || heard.isEmpty() ? null : heard.get(0));
            }

            @Override
            public void onError(int error) {
                Log.i(TAG, "recognition error " + error);
                Toast.makeText(A2uiCarUiActivity.this, "Did not catch that", Toast.LENGTH_SHORT)
                        .show();
            }
        });
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
        mRecognizer.startListening(intent);
        Toast.makeText(this, "Listening\u2026", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
            @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQ_RECORD_AUDIO) {
            return;
        }
        if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            // Re-enters through the vehicle gate: permission dialogs can outlive a parked reading.
            startListening();
        } else {
            Toast.makeText(this, "Microphone permission is required for voice input",
                    Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Closes the recogniser, posting when called off the main thread: refresh() calls this from
     * the restriction listener, which runs on a binder thread.
     */
    private void stopListening() {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            new Handler(Looper.getMainLooper()).post(this::stopListening);
            return;
        }
        if (mRecognizer != null) {
            mRecognizer.destroy();
            mRecognizer = null;
        }
    }

    /**
     * Routes one utterance through the same policy a tap goes through: {@code dispatchByVoice}
     * against the tree on screen. Hands-free removes the reach, not the consequence.
     */
    @VisibleForTesting
    void onHeard(@Nullable String spoken) {
        if (showingPolicyDemo()) return;
        // Asked here too, not only in startListening(): the debug SPEAK receiver calls this
        // directly, and a result in flight can outlive the reading that authorised the session.
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                mRestrictions.getRestrictionsSnapshot();
        if (!allowsListening(snapshot.getSource(), snapshot.getRestrictions())) {
            Log.i(TAG, "transcript refused: the vehicle forbids transcription");
            Toast.makeText(this, A2uiActionBinder.REFUSED_NOTE, Toast.LENGTH_LONG).show();
            return;
        }
        A2uiMessageProcessor.VoiceDispatchResult result =
                surfaceProcessor().dispatchByVoiceForResult(mSurfaceId, spoken, mRenderedRoot,
                        mActionBinder.reader());
        A2uiMessageProcessor.VoiceOutcome outcome = result.getOutcome();
        Log.i(TAG, "voice outcome: " + outcome);
        if (mShowingAgent && mAgent != null) mAgent.onVoice(mSurfaceId, result);
        switch (outcome) {
            case DISPATCHED:
                // As on tap: a corpus-native handler (the video, a picker) answers for itself.
                if (mShowingAgent || result.getMatchedComponent() == null
                        || DemoNativeContract.resolve(mSurfaceId,
                                result.getMatchedComponent()) == null) {
                    Toast.makeText(this, "\u201c" + spoken + "\u201d \u2014 done",
                            Toast.LENGTH_SHORT).show();
                }
                break;
            case CONFIRMATION_REQUIRED:
                confirmSpoken(spoken, result.getMatchedComponent());
                break;
            case REFUSED_BY_POLICY:
                Toast.makeText(this, A2uiActionBinder.REFUSED_NOTE, Toast.LENGTH_LONG).show();
                break;
            case AMBIGUOUS:
                Toast.makeText(this, "More than one control answers to that",
                        Toast.LENGTH_LONG).show();
                break;
            case NO_MATCH:
            default:
                Toast.makeText(this, "Nothing on screen answers to that", Toast.LENGTH_SHORT)
                        .show();
                break;
        }
    }

    /** A spoken confirmation is answered by touch, and re-decided exactly as a tapped one is. */
    private void confirmSpoken(String spoken, @Nullable A2uiComponent matched) {
        if (matched == null) {
            Toast.makeText(this, "Not available now — conditions changed", Toast.LENGTH_LONG)
                    .show();
            return;
        }
        A2uiDisplayBinder capturedBinder = mActionBinder;
        String capturedSurfaceId = mSurfaceId;
        showConfirmation(this, confirmTitle(matched), confirmMessage(matched),
                (dialog, which) -> {
                    // Asked a third time: a dialog can be answered long after the vehicle changed.
                    if (capturedBinder == null || capturedBinder != mActionBinder
                            || !capturedSurfaceId.equals(mSurfaceId)) {
                        Toast.makeText(this, "Not available now — conditions changed",
                                Toast.LENGTH_LONG).show();
                        return;
                    }
                    CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                            mRestrictions.getRestrictionsSnapshot();
                    if (!allowsListening(snapshot.getSource(), snapshot.getRestrictions())) {
                        Toast.makeText(this, A2uiActionBinder.REFUSED_NOTE, Toast.LENGTH_LONG)
                                .show();
                        return;
                    }
                    try {
                        int orders = mOrderSeq;
                        A2uiActionPolicy.Decision decision = capturedBinder.confirm(matched);
                        Log.i(TAG, "spoken confirmation answered; re-decided as " + decision);
                        if (mShowingAgent && mAgent != null) {
                            mAgent.onConfirmed(mSurfaceId, matched, decision);
                        }
                        if (mOrderSeq == orders) {
                            Toast.makeText(this,
                                    decision == A2uiActionPolicy.Decision.REFUSE
                                            ? "Not available now — conditions changed"
                                            : spoken + " — done",
                                    Toast.LENGTH_LONG).show();
                        }
                    } catch (RuntimeException changed) {
                        Log.i(TAG, "spoken confirmation refused because the surface changed");
                        Toast.makeText(this, "Not available now — conditions changed",
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void refresh() {
        if (mPolicyGate != null) {
            applyToolbarVisibility(mDiagnosticsExpanded);
            return;
        }
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                mRestrictions.getRestrictionsSnapshot();
        CarUxRestrictions current = snapshot.getRestrictions();
        CarUxRestrictionsUtil.RestrictionsSource source = snapshot.getSource();

        // Withhold the microphone control when transcription is forbidden, on every restriction
        // change. setEnabled, not setVisible, so car-ui-lib's restricted styling applies.
        boolean mayListen = allowsListening(source, current);
        if (mSpeakItem != null) {
            mSpeakItem.setEnabled(mayListen);
        }
        // The header's microphone is the same control on consumer screens: withheld alike.
        if (mHeaderMic != null) {
            mHeaderMic.setEnabled(mayListen);
            mHeaderMic.setAlpha(mayListen ? 1f : DISABLED_ALPHA);
        }
        // Disabling the control does not stop a session already running; close it.
        if (!mayListen) {
            stopListening();
        }
        // The provider chip re-asks and replaces the screen: parked and trusted only, like Speak.
        boolean parked = isParked(source, current);
        if (mProviderItem != null) {
            mProviderItem.setEnabled(parked);
        }
        trackJourney(isAuthoritative(source), parked);
        if (!parked && mEndCard != null && mEndCard.getVisibility() == View.VISIBLE) {
            hideEndCard();
        }

        // Agent surfaces take this exact path: same provenance gate, prune, limits and binder.
        Set<ComponentType> allowed = allowedFor(source, current);
        if (mDemoMedia != null) {
            mDemoMedia.setImagesAllowed(allowed.contains(ComponentType.IMAGE));
        }
        A2uiComponent projected = currentProjection();
        A2uiComponent pruned = projected == null ? null : A2uiPruner.prune(projected, allowed);
        // Value limits bound the content inside the allowed components.
        A2uiValueLimits limits = limitsFor(source, current);
        if (pruned != null) {
            pruned = A2uiPruner.applyLimits(pruned, limits);
        }
        // Voice may only reach what the capped lists hold: CarUiRenderer.render draws no
        // grandchildren, and host rows take the first places in both capped lists, so the tree is
        // cut to the surface rows the vehicle's content limit leaves after them. The visitor card
        // list may draw fewer (cardCap, and whole cards only); a row past it stays reachable by
        // voice, as a row past the screen's height always was.
        List<CarUiListItem> rows = new ArrayList<>();
        List<String> keys = new ArrayList<>();
        addHostRows(rows, keys, allowed, limits, parked);
        int hostRowCount = rows.size();
        int surfaceBudget = surfaceRowBudget(current, rows.size());
        mRenderedRoot = A2uiVisibleTree.visibleRoot(pruned, surfaceBudget);
        configureNativeChrome(mRenderedRoot);
        reportRendered(pruned);
        List<CarUiListItem> rendered = CarUiRenderer.render(pruned,
                new StaleGuard(mActionBinder, this::conditionsChanged));
        if (!mShowingAgent) {
            // Host-native artwork and dialogs are keyed to corpus ids; agent ids never select one.
            decorateNativeRows(pruned, rendered, allowed);
        }
        if (mDemoDialogComponentId != null
                && findRendered(mRenderedRoot, mDemoDialogComponentId) == null) {
            dismissDemoContent();
        }
        // A host-native view can require a capability its opener does not: the parked-video
        // dialog must go under NO_VIDEO though its Button survives, even before onPrepared.
        if (mDemoDialogRequiredType != null && !allowed.contains(mDemoDialogRequiredType)) {
            dismissDemoContent();
        }
        if (mDemoMedia != null
                && DemoMediaController.shouldStopVideo(allowed, mDemoMedia.getMode())) {
            dismissDemoContent();
            mDemoMedia.stopVideo();
        }
        // Video pixels exist only while VIDEO is allowed, whatever opened them.
        if (mVideoView != null && !allowed.contains(ComponentType.VIDEO)) {
            dismissDemoContent();
        }
        // Driver media in the player is parked-only on top of that: any other reading takes it.
        if (mVideoView != null && mVideoParkedOnly && !parked) {
            dismissDemoContent();
        }

        // Host cards lead, then the surface's rows, keyed by component id within this binder.
        List<A2uiComponent> drawn = CarUiRenderer.renderableRows(pruned);
        for (int i = 0; i < rendered.size(); i++) {
            String id = i < drawn.size() ? drawn.get(i).getId() : null;
            keys.add(mRowEpoch + ":" + (id == null ? "#" + i : id));
        }
        rows.addAll(rendered);
        String reading = source + ":" + Integer.toHexString(current.getActiveRestrictions())
                + ":" + limits;
        boolean readingChanged = mLastReading != null && !mLastReading.equals(reading);
        mLastReading = reading;
        applyRows(rows, keys, readingChanged);

        // What changed, from the two trees the policy produced and the rows actually drawn. Only
        // across a reading change on the same surface: a case switch is not a restriction change.
        int visibleRows = hostRowCount + Math.min(rendered.size(), Math.max(0, surfaceBudget));
        String surfaceKey = mRowEpoch + ":" + mSurfaceId;
        List<String> hostKeys = new ArrayList<>(keys.subList(0, hostRowCount));
        if (readingChanged && surfaceKey.equals(mLastSurfaceKey) && mLastVisibleRows >= 0) {
            List<String> collapsed = new ArrayList<>();
            for (String key : mLastHostKeys) {
                String label = HostRows.label(key);
                if (!hostKeys.contains(key) && label != null && !collapsed.contains(label)) {
                    collapsed.add(label);
                }
            }
            showChangeStrip(ChangeSummary.between(mLastPrunedTree, pruned,
                    DriverState.kindFor(source, current.getActiveRestrictions()),
                    audioContinues(allowed), this::changeLabel, collapsed).text());
        }
        mLastHostKeys.clear();
        mLastHostKeys.addAll(hostKeys);
        // The cards are a glance, never the whole list: at most four parked, three otherwise.
        // Fewer only: the content limit above still decides which rows exist.
        mCards.setVisibleCount(Math.min(visibleRows, cardCap(parked)));
        mCards.notifyDataSetChanged();
        mLastPrunedTree = pruned;
        mLastVisibleRows = visibleRows;
        mLastSurfaceKey = surfaceKey;
        updateBanner(source, current.getActiveRestrictions());

        // An empty surface after a prune is correct but looks like a crash unless it says so. On a
        // dedicated view, because the counts below are read from the adapters. Host cards do not
        // count.
        if (mEmptyState != null) {
            boolean surfaceShown = Math.min(rendered.size(), surfaceBudget) > 0;
            mEmptyState.setText(A2uiActionBinder.EMPTY_WHILE_DRIVING_NOTE);
            mEmptyState.setVisibility(surfaceShown ? View.GONE : View.VISIBLE);
        }

        // Counts are read from the adapters (getItemCount() is the enforcement), posted because
        // this refresh may run before the limiter's listener inside notifyObservers().
        final int total = mItems.size();
        final boolean comparison = !mShowingAgent && usesComparisonColumns(mSurfaceId);
        mUnlimitedColumn.setVisibility(comparison ? View.VISIBLE : View.GONE);
        mLimitedLabel.setVisibility(comparison ? View.VISIBLE : View.GONE);
        // Visitor surfaces show cards; the car-ui lists keep counting behind them.
        mLimitedColumn.setVisibility(comparison ? View.VISIBLE : View.GONE);
        mCardList.setVisibility(comparison ? View.GONE : View.VISIBLE);
        // One microphone on screen: the header's on consumer screens, else the toolbar's.
        if (mHeaderMic != null) {
            mHeaderMic.setVisibility(comparison ? View.GONE : View.VISIBLE);
        }
        if (mSpeakItem != null) {
            mSpeakItem.setVisible(comparison);
        }
        NativeChromePlan chrome = currentChromePlan(mRenderedRoot);
        applyToolbarVisibility(comparison || mDiagnosticsExpanded || chrome.mShowSearch
                || chrome.mShowBrowseTabs);
        mSurfaceHeadingWanted = !comparison;
        applyHeaderEnd();
        if (!comparison) {
            mSurfaceHeading.setText(themedSurfaceHeading(mSurfaceId));
        }
        updateVisualPanel(pruned, allowed, parked, comparison);
        mLimitedLabel.post(() -> {
            String heading = comparison ? getString(R.string.limited_label)
                    : themedSurfaceHeading(mSurfaceId);
            String count = comparison || mDiagnosticsExpanded
                    ? "\nshowing " + mLimited.getItemCount() + " of " + total : "";
            mLimitedLabel.setText(heading + count);
            mUnlimitedLabel.setText(getString(R.string.unlimited_label)
                    + "\nshowing " + mUnlimited.getItemCount() + " of " + total);
        });

        Integer override = mDemoOverride;
        String status = "display=" + mRestrictions.getDisplayId()
                + "  surface=" + mSurfaceId
                + "  source=" + source
                + "  active=0x" + Integer.toHexString(current.getActiveRestrictions())
                + "  maxItems=" + current.getMaxCumulativeContentItems()
                + "  allowed=" + allowed.size() + "/" + ComponentType.values().length
                + "  rows=" + mItems.size()
                + (override == null ? "  [live]" : "  [DEMO 0x" + Integer.toHexString(override)
                        + "]")
                + (mShowingAgent && mAgent != null ? "  agent=" + mAgent.provider().wireName()
                        : "");
        mStatus.setText(status);
        // The banner carries the vehicle state; this chip carries only the agent lane, and the
        // exact provenance stays in its description and the diagnostics line.
        String compact = compactStatus(source, current.getActiveRestrictions());
        mStatusBadge.setText(mAgentBadge == null ? compact : mAgentBadge);
        mStatusBadge.setVisibility(mDiagnosticsExpanded ? View.VISIBLE : View.GONE);
        mStatusBadge.setContentDescription((mAgentBadge == null ? "" : mAgentBadge + " · ")
                + compact + ". " + (mDiagnosticsExpanded ? "Hide" : "Show")
                + " technical details.");
        Log.i(TAG, status);
        mLimitedLabel.post(() -> Log.i(TAG, "enforced: limited=" + mLimited.getItemCount()
                + " unlimited=" + mUnlimited.getItemCount() + " of " + mItems.size()));
    }

    private void refreshPolicyRows(CarUxRestrictionsUtil.RestrictionsSnapshot snapshot) {
        if (mPolicyConfirmation != null) {
            mPolicyConfirmation.dismiss();
            mPolicyConfirmation = null;
        }
        CarUxRestrictions restrictions = snapshot.getRestrictions();
        Set<ComponentType> allowed = allowedFor(snapshot.getSource(), restrictions);
        if (mDemoMedia != null) {
            mDemoMedia.setImagesAllowed(allowed.contains(ComponentType.IMAGE));
        }
        PolicyServiceClient.Admission admission = mPolicyGate.current();
        if (showingDice() && !showingDiceTiles() && mDice != null && admission != null
                && admission.mReading.trustworthy()
                && mDice.updateJourney(
                        admission.mReading.mask() == 0 && isParked(snapshot.getSource(), restrictions),
                        (admission.mReading.mask()
                                & A2uiRestrictionPolicy.UX_RESTRICTIONS_FULLY_RESTRICTED)
                                == A2uiRestrictionPolicy.UX_RESTRICTIONS_FULLY_RESTRICTED)) {
            mPolicyGate.replaceProposal(diceProposal());
            return;
        }
        A2uiComponent tree = admission == null ? null : admission.mTree;
        if (tree != null) {
            tree = A2uiPruner.prune(tree, allowed);
            if (tree != null) {
                Set<ComponentType> remoteAllowed = admission.mReading.trustworthy()
                        ? A2uiRestrictionPolicy.allowedComponents(admission.mReading.mask())
                        : A2uiRestrictionPolicy.failClosedComponents();
                tree = A2uiPruner.prune(tree, remoteAllowed);
            }
            if (tree != null) {
                tree = A2uiPruner.applyLimits(tree, limitsFor(snapshot.getSource(), restrictions));
            }
        }
        boolean contextual = showingDiceTiles() && (mDiceChapter != null
                || DiceChapterView.hasGroups(tree));
        mRenderedRoot = contextual ? tree
                : A2uiVisibleTree.visibleRoot(tree, surfaceRowBudget(restrictions, 0));
        long generation = mPolicyGate.generation();
        A2uiActionBinder binder = new A2uiActionBinder() {
            @Override
            public A2uiActionPolicy.Decision decisionFor(A2uiComponent component) {
                if (!component.isInteractive()) return null;
                A2uiActionPolicy.Decision remote = admission.mDecisions.get(component.getId());
                if (!admission.mReading.trustworthy() || admission.mReading.mask() != 0) {
                    return A2uiActionPolicy.Decision.REFUSE;
                }
                return stricterPolicyDemoDecision(component, remote);
            }

            @Override
            public void onInvoke(A2uiComponent component) {
                authorizePolicyDemoAction(component, generation, false, null);
            }
        };
        CarUiRenderer.CheckBoxState checks =
                new CarUiRenderer.CheckBoxState() {
                    @Override
                    public boolean isChecked(A2uiComponent component) {
                        return policyDemoChecked(component);
                    }

                    @Override
                    public void onChecked(A2uiComponent component, boolean checked) {
                        if (showingDiceTiles()) {
                            mDiceDashboard.setChecked(component, policyDemoChecked(component));
                        }
                        if (!currentPolicyDemoAction(component, generation)) return;
                        if (!showingDiceTiles()) showPolicyDemoOption(component);
                        authorizePolicyDemoAction(component, generation, false, checked);
                    }
                };
        if (showingDiceTiles()) {
            boolean parked = admission != null && admission.mReading.trustworthy()
                    && admission.mReading.mask() == 0
                    && isParked(snapshot.getSource(), restrictions);
            if (!contextual) mDiceChapterView.clear();
            boolean shown = contextual
                    ? mDiceChapterView.render(mRenderedRoot, parked, mDiceChapter, mDiceVoiceTurn,
                            mDiceVoiceTurn ? null : mDiceReservation, binder)
                    : mDiceDashboard.render(mRenderedRoot, parked, binder, checks);
            mLimitedList.setVisibility(View.GONE);
            mDiceDashboardView.setVisibility(shown ? View.VISIBLE : View.GONE);
            updateBanner(snapshot.getSource(), restrictions.getActiveRestrictions());
            mEmptyState.setText(admission == null ? noAdmissionNote()
                    : A2uiActionBinder.EMPTY_WHILE_DRIVING_NOTE);
            mEmptyState.setVisibility(shown ? View.GONE : View.VISIBLE);
            if (admission != null && mPendingDiceSpeech != null) {
                String speech = mPendingDiceSpeech;
                mPendingDiceSpeech = null;
                if (shown && (mDiceVoiceTurn
                        || (parked && (contextual || mDiceDashboard.hasTiles())))) {
                    speak(speech);
                }
            }
            return;
        }
        List<CarUiListItem> rows = CarUiRenderer.render(mRenderedRoot, binder, checks);
        List<String> keys = new ArrayList<>();
        List<A2uiComponent> drawn = CarUiRenderer.renderableRows(mRenderedRoot);
        for (int i = 0; i < drawn.size(); i++) {
            A2uiComponent component = drawn.get(i);
            keys.add(mRowEpoch + ":" + component.getId());
            if (showingDice() && component.getType() == ComponentType.CARD) {
                ((CarUiContentListItem) rows.get(i)).setIcon(
                        getDrawable(android.R.drawable.ic_menu_info_details));
            }
        }
        mLimitedList.setVisibility(rows.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        applyRows(rows, keys, true);
        updateBanner(snapshot.getSource(), restrictions.getActiveRestrictions());
        mEmptyState.setText(rows.isEmpty() && admission == null
                ? noAdmissionNote() : A2uiActionBinder.EMPTY_WHILE_DRIVING_NOTE);
        mEmptyState.setVisibility(rows.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String noAdmissionNote() {
        return mPolicyGate.pending() ? POLICY_PENDING_NOTE : POLICY_UNAVAILABLE_NOTE;
    }

    private A2uiActionPolicy.Decision localPolicyDemoDecision(A2uiComponent component) {
        boolean handled = showingDice() ? !mDiceVoiceTurn && (mDiceChapter != null
                ? (mDiceReservation == null && mDiceChapter.canCheckout(component))
                        || mDiceChapter.canPlay(component)
                : mDice != null && mDice.handles(component))
                : (WinterOnboarding.APPLY_ID.equals(component.getId())
                && WinterOnboarding.APPLY_ACTION.equals(component.getAction())
                && component.getType() == ComponentType.BUTTON) || isWinterOption(component);
        if (!handled) {
            return A2uiActionPolicy.Decision.REFUSE;
        }
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot = mRestrictions.getRestrictionsSnapshot();
        if (!isParked(snapshot.getSource(), snapshot.getRestrictions())) {
            return A2uiActionPolicy.Decision.REFUSE;
        }
        return A2uiActionPolicy.decide(
                A2uiActionPolicy.classify(component.getAction(), component.getActionClass()),
                snapshot.getRestrictions().getActiveRestrictions(), true);
    }

    private static boolean isWinterOption(A2uiComponent component) {
        return component.getType() == ComponentType.CHECK_BOX
                && WinterOnboarding.OPTION_ID.equals(component.getId())
                && WINTER_OPTION_ACTION.equals(component.getAction());
    }

    private A2uiActionPolicy.Decision stricterPolicyDemoDecision(A2uiComponent component,
            @Nullable A2uiActionPolicy.Decision remote) {
        A2uiActionPolicy.Decision local = localPolicyDemoDecision(component);
        if (local == A2uiActionPolicy.Decision.REFUSE || remote == null
                || remote == A2uiActionPolicy.Decision.REFUSE) {
            return A2uiActionPolicy.Decision.REFUSE;
        }
        return local == A2uiActionPolicy.Decision.CONFIRM
                || remote == A2uiActionPolicy.Decision.CONFIRM
                ? A2uiActionPolicy.Decision.CONFIRM : A2uiActionPolicy.Decision.ALLOW;
    }

    private boolean currentPolicyDemoAction(A2uiComponent component, long generation) {
        return mPolicyGate != null && generation == mPolicyGate.generation()
                && mPolicyGate.current() != null
                && currentPolicyLocalReading().equals(mPolicyLocalReading)
                && findRendered(mRenderedRoot, component.getId()) == component
                && localPolicyDemoDecision(component) != A2uiActionPolicy.Decision.REFUSE;
    }

    private void authorizePolicyDemoAction(A2uiComponent component, long generation, boolean confirmed,
            @Nullable Boolean checked) {
        if (!currentPolicyDemoAction(component, generation)) return;
        mPolicyGate.authorize(generation, component.getAction(), verdict -> {
            if (!currentPolicyDemoAction(component, generation)) return;
            A2uiActionPolicy.Decision decision = stricterPolicyDemoDecision(component,
                    verdict.decision());
            if (decision == A2uiActionPolicy.Decision.REFUSE
                    || !verdict.reading().trustworthy() || verdict.reading().mask() != 0) {
                mPolicyGate.restart();
                return;
            }
            if (confirmed || decision == A2uiActionPolicy.Decision.ALLOW) {
                if (showingDice()) {
                    if (mDiceChapter != null && mDiceChapter.canCheckout(component)) {
                        if (!confirmed) return;
                        mDiceReservation = mDiceChapterView.reservation();
                        mPolicyGate.replaceProposal(chapterProposal(mDiceChapter, true));
                    } else if (mDiceChapter != null && mDiceChapter.canPlay(component)) {
                        mDiceChapterView.play(component, mDemoMedia);
                    } else if (component.getType() == ComponentType.CHECK_BOX && checked != null) {
                        mDice.setChecked(component, checked);
                        showPolicyDemoOption(component);
                    } else if (mDice.apply(component)) {
                        mPolicyGate.replaceProposal(diceProposal());
                    }
                } else if (checked != null && isWinterOption(component)) {
                    mWinter.setOptionChecked(checked);
                    showPolicyDemoOption(component);
                } else if (!isWinterOption(component)) {
                    if (mWinter.mProcessor.confirmAction(WinterOnboarding.SURFACE_ID,
                            component.getId(), component.getAction(), null,
                            component.getActionClass(), readerFor(mRestrictions))
                            != A2uiActionPolicy.Decision.REFUSE) {
                        mWinterAppliedListener.run();
                        Toast.makeText(this, "Winter setup applied (demo)",
                                Toast.LENGTH_SHORT).show();
                    }
                }
            } else if (mPolicyConfirmation == null || !mPolicyConfirmation.isShowing()) {
                A2uiComponent modal = mDiceChapter == null ? null
                        : findRendered(mRenderedRoot, DiceChapter.CONFIRMATION);
                if (mDiceChapter != null && (modal == null
                        || modal.getType() != ComponentType.MODAL)) return;
                mPolicyConfirmation = showConfirmation(this,
                        modal == null ? confirmTitle(component) : modal.getTitle(),
                        modal == null ? confirmMessage(component) : modal.getSubtitle(),
                        (dialog, which) -> {
                            if (mPolicyConfirmation != dialog) return;
                            mPolicyConfirmation = null;
                            authorizePolicyDemoAction(component, generation, true, checked);
                        });
            }
        });
    }

    private boolean policyDemoChecked(A2uiComponent component) {
        return showingDice() ? !mDiceVoiceTurn && mDice != null && mDice.isChecked(component)
                : mWinter != null && isWinterOption(component) && mWinter.isOptionChecked();
    }

    private void showPolicyDemoOption(A2uiComponent component) {
        if (showingDiceTiles()) {
            mDiceDashboard.setChecked(component, policyDemoChecked(component));
            return;
        }
        int index = CarUiRenderer.renderableRows(mRenderedRoot).indexOf(component);
        CarUiContentListItem row = (CarUiContentListItem) mItems.get(index);
        CarUiContentListItem.OnCheckedChangeListener listener = row.getOnCheckedChangeListener();
        row.setOnCheckedChangeListener(null);
        row.setChecked(policyDemoChecked(component));
        row.setOnCheckedChangeListener(listener);
        mItemSignatures.set(index, HostRows.signature(row));
        if (HostRows.exposesAll(mLimited, mItems.size(),
                mLimited.getScrollingLimitedMessageViewType())) {
            mLimited.notifyItemChanged(index, ComponentType.CHECK_BOX);
        }
        mUnlimited.notifyItemChanged(index, ComponentType.CHECK_BOX);
    }

    private static final long CROSSFADE_MS = 180;

    /**
     * Publishes rows to both adapters. Within one reading a keyed diff animates only what changed.
     * Across a reading change everything swaps at once, so a withheld row never lingers fading out,
     * and the new content crossfades in. Not ListAdapter: its asynchronous diff would leave
     * forbidden rows on screen after a restriction arrived.
     */
    private void applyRows(@NonNull List<CarUiListItem> rows, @NonNull List<String> keys,
            boolean readingChanged) {
        if (readingChanged) {
            // A row removed just before the change must not linger, faint, into the new reading.
            if (mLimitedAnimator != null) mLimitedAnimator.endAnimations();
            if (mUnlimitedAnimator != null) mUnlimitedAnimator.endAnimations();
        }
        int message = mLimited.getScrollingLimitedMessageViewType();
        boolean limitedWasExact = HostRows.exposesAll(mLimited, mItems.size(), message);
        boolean unlimitedWasExact = HostRows.exposesAll(mUnlimited, mItems.size(), message);
        List<String> oldKeys = new ArrayList<>(mItemKeys);
        List<String> oldSignatures = new ArrayList<>(mItemSignatures);

        // Same list object behind both adapters: the two columns differ ONLY in whether the
        // adapter was wrapped.
        mItems.clear();
        mItems.addAll(rows);
        mItemKeys.clear();
        mItemKeys.addAll(keys);
        mItemSignatures.clear();
        for (CarUiListItem row : rows) {
            mItemSignatures.add(HostRows.signature(row));
        }
        // Recompute the wrapper's positional range before either adapter announces the mutation,
        // or a 9 -> 2 re-projection crashes in getItemViewType on FULLY_RESTRICTED.
        mLimited.updateUnderlyingDataChanged(mItems.size(), 0);

        boolean animate = animationsEnabled();
        applyItemAnimators(animate);
        if (readingChanged || !animate) {
            mLimitedDelegate.notifyDataSetChanged();
            mUnlimited.notifyDataSetChanged();
            if (readingChanged) {
                crossfade(mContentColumns, animate);
            }
            return;
        }
        // A diff is dispatched only where positions are one to one; a capped or "limited" list
        // takes the full refresh it always had.
        DiffUtil.DiffResult diff = HostRows.diff(oldKeys, oldSignatures, mItemKeys,
                mItemSignatures);
        if (limitedWasExact && HostRows.exposesAll(mLimited, mItems.size(), message)) {
            diff.dispatchUpdatesTo(mLimited);
        } else {
            mLimitedDelegate.notifyDataSetChanged();
        }
        if (unlimitedWasExact && HostRows.exposesAll(mUnlimited, mItems.size(), message)) {
            diff.dispatchUpdatesTo(mUnlimited);
        } else {
            mUnlimited.notifyDataSetChanged();
        }
    }

    /** The gate sets the animator scale to 0; so may a driver. Read every time, never cached. */
    private boolean animationsEnabled() {
        return Settings.Global.getFloat(getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f;
    }

    private void applyItemAnimators(boolean animate) {
        if (mAnimatorsApplied && (mLimitedAnimator != null) == animate) {
            return;
        }
        mAnimatorsApplied = true;
        mLimitedAnimator = animate ? itemAnimator() : null;
        mUnlimitedAnimator = animate ? itemAnimator() : null;
        mLimitedList.setItemAnimator(mLimitedAnimator);
        mUnlimitedList.setItemAnimator(mUnlimitedAnimator);
    }

    /** The most cards a visitor screen shows on a trusted parked reading. */
    @VisibleForTesting
    static final int MAX_CARDS_PARKED = 4;
    /** The most otherwise (moving, or an untrusted reading): what fit before the slim header. */
    @VisibleForTesting
    static final int MAX_CARDS_MOVING = 3;

    /** The visitor card cap for a reading: a presentation limit under the content limit. */
    @VisibleForTesting
    static int cardCap(boolean parked) {
        return parked ? MAX_CARDS_PARKED : MAX_CARDS_MOVING;
    }

    /**
     * Surface rows the capped lists still show once host rows take the first places. The limiter's
     * own rule, as uxr_config.xml sets no per-list override: a cap only under LIMIT_CONTENT, and a
     * negative one is none.
     */
    @VisibleForTesting
    static int surfaceRowBudget(@NonNull CarUxRestrictions reading, int hostRows) {
        int max = reading.getMaxCumulativeContentItems();
        if ((reading.getActiveRestrictions()
                & A2uiRestrictionPolicy.UX_RESTRICTIONS_LIMIT_CONTENT) == 0 || max < 0) {
            return Integer.MAX_VALUE;
        }
        return max - hostRows;
    }

    @NonNull
    private static RecyclerView.ItemAnimator itemAnimator() {
        DefaultItemAnimator animator = new DefaultItemAnimator();
        animator.setAddDuration(CROSSFADE_MS);
        animator.setRemoveDuration(CROSSFADE_MS / 2);
        animator.setMoveDuration(CROSSFADE_MS);
        animator.setChangeDuration(CROSSFADE_MS);
        return animator;
    }

    /** Fades new content in; the old is already gone, so nothing withheld is ever faded out. */
    private static void crossfade(@Nullable View content, boolean animate) {
        if (content == null) {
            return;
        }
        content.animate().cancel();
        if (!animate) {
            content.setAlpha(1f);
            return;
        }
        content.setAlpha(0f);
        content.animate().alpha(1f).setDuration(CROSSFADE_MS).start();
    }

    /** How long the "what changed" line stays up. */
    @VisibleForTesting
    static final long CHANGE_STRIP_MS = 2400;

    /** How long the chip takes to cross from one state's colour and word to the next. */
    @VisibleForTesting
    static final long CHIP_CROSSFADE_MS = 280;

    /** A withheld header control's opacity. */
    private static final float DISABLED_ALPHA = 0.38f;

    /**
     * The chip from the reading the prune used. Its word changes at once (what the screen says
     * is never behind the reading); on a change of state the fill and dot cross to the new
     * state's colours while the word fades in, so the change reads on video. Instant at animator
     * scale 0.
     */
    private void updateBanner(@NonNull CarUxRestrictionsUtil.RestrictionsSource source,
            int active) {
        DriverState.Kind kind = DriverState.kindFor(source, active);
        CharSequence title = getText(DriverState.titleRes(kind));
        CharSequence detail = getText(DriverState.detailRes(source, active));
        mBannerTitle.setText(title);
        mBannerDetail.setText(detail);
        mBanner.setContentDescription(title + ". " + detail + ".");
        if (kind == mBannerKind) {
            return; // already there, or crossing there: a repeat refresh must not cut it short
        }
        int fill = getColor(DriverState.colorRes(kind));
        int dot = getColor(DriverState.dotColorRes(kind));
        if (mChipAnimator != null) {
            mChipAnimator.cancel();
            mChipAnimator = null;
        }
        mBannerTitle.animate().cancel();
        if (mBannerKind != null && animationsEnabled()) {
            final int fromFill = mChipFill;
            final int fromDot = mChipDot;
            android.animation.ArgbEvaluator argb = new android.animation.ArgbEvaluator();
            android.animation.ValueAnimator cross =
                    android.animation.ValueAnimator.ofFloat(0f, 1f);
            cross.setDuration(CHIP_CROSSFADE_MS);
            cross.addUpdateListener(step -> {
                float f = step.getAnimatedFraction();
                tintChip((int) argb.evaluate(f, fromFill, fill),
                        (int) argb.evaluate(f, fromDot, dot));
            });
            mChipAnimator = cross;
            cross.start();
            mBannerTitle.setAlpha(0f);
            mBannerTitle.animate().alpha(1f).setDuration(CHIP_CROSSFADE_MS).start();
        } else {
            tintChip(fill, dot);
            mBannerTitle.setAlpha(1f);
        }
        mChipFill = fill;
        mChipDot = dot;
        mBannerKind = kind;
    }

    private void tintChip(int fill, int dot) {
        mBanner.setBackgroundTintList(android.content.res.ColorStateList.valueOf(fill));
        mBannerDotView.setBackgroundTintList(android.content.res.ColorStateList.valueOf(dot));
    }

    /**
     * Shows the line for {@link #CHANGE_STRIP_MS} in the header row beside the chip, where the
     * context title was, so it never covers a card. Non-interactive; instant at animator scale 0.
     */
    private void showChangeStrip(@NonNull String text) {
        mStripHandler.removeCallbacks(mHideChangeStrip);
        mChangeStrip.animate().cancel();
        mChangeStrip.setText(text);
        mChangeStrip.setVisibility(View.VISIBLE);
        mStripShowing = true;
        applyHeaderEnd();
        if (animationsEnabled()) {
            mChangeStrip.setAlpha(0f);
            mChangeStrip.animate().alpha(1f).setDuration(220).start();
        } else {
            mChangeStrip.setAlpha(1f);
        }
        mStripHandler.postDelayed(mHideChangeStrip, CHANGE_STRIP_MS);
        Log.i(TAG, "changed: " + text);
    }

    private void hideChangeStrip() {
        mChangeStrip.animate().cancel();
        if (animationsEnabled()) {
            mChangeStrip.animate().alpha(0f).setDuration(300)
                    .withEndAction(this::changeStripGone).start();
        } else {
            changeStripGone();
        }
    }

    private void changeStripGone() {
        mChangeStrip.setVisibility(View.GONE);
        mStripShowing = false;
        applyHeaderEnd();
    }

    /** The context title, unless the change line holds its place in the header row. */
    private void applyHeaderEnd() {
        mSurfaceHeading.setVisibility(!mSurfaceHeadingWanted ? View.GONE
                : mStripShowing ? View.INVISIBLE : View.VISIBLE);
    }

    /** Audio is said to continue only if it is playing and the new reading still allows it. */
    private boolean audioContinues(@NonNull Set<ComponentType> allowed) {
        return allowed.contains(ComponentType.AUDIO_PLAYER) && mDemoMedia != null
                && mDemoMedia.getMode() == DemoMediaController.Mode.AUDIO
                && mDemoMedia.isPlaying();
    }

    /** Host-owned nouns for exact corpus components; agent surfaces fall back to type nouns. */
    @Nullable
    private String changeLabel(@NonNull A2uiComponent component) {
        return mShowingAgent ? null : DemoNativeContract.changeLabel(mSurfaceId, component);
    }

    @VisibleForTesting
    @NonNull
    TextView changeStripForTesting() {
        return mChangeStrip;
    }

    @VisibleForTesting
    @NonNull
    TextView bannerTitleForTesting() {
        return mBannerTitle;
    }

    @VisibleForTesting
    @NonNull
    TextView bannerDetailForTesting() {
        return mBannerDetail;
    }

    /** Thinking, arrival and pickup, ahead of the surface's rows. Glanceable text, no actions. */
    private void addHostRows(@NonNull List<CarUiListItem> rows, @NonNull List<String> keys,
            @NonNull Set<ComponentType> allowed, @NonNull A2uiValueLimits limits,
            boolean parked) {
        if (mAgentThinking && mAgent != null) {
            addRow(rows, keys, HostRows.THINKING, HostRows.card(allowed, limits,
                    getString(R.string.a2ui_brand_thinking_title),
                    Collections.singletonList(getString(R.string.a2ui_brand_thinking_body,
                            providerLabel(mAgent.provider()))),
                    null, getDrawable(R.drawable.a2ui_ic_thinking)));
        }
        HostJourney journey = currentJourney();
        if (journey == null) {
            return;
        }
        if (mArrived && parked) {
            addRow(rows, keys, HostRows.ARRIVAL, HostRows.card(allowed, limits,
                    journeyData(journey, journey.mArrivalTitle),
                    Collections.singletonList(journeyData(journey, journey.mArrivalDetail)),
                    // With a hero panel the image is there; the row stays text.
                    journey.mHeroArt != 0 || journey.mArrivalArt == 0 ? null
                            : getDrawable(journey.mArrivalArt), null));
        }
        if (mOrderPlaced) {
            List<String> body = new ArrayList<>();
            for (String pointer : journey.mConfirmBody) body.add(journeyData(journey, pointer));
            addRow(rows, keys, HostRows.ORDER, HostRows.card(allowed, limits,
                    journeyData(journey, journey.mConfirmTitle), body,
                    null, getDrawable(journey.mConfirmGlyph)));
        }
    }

    private boolean parkedNow() {
        CarUxRestrictionsUtil.RestrictionsSnapshot s = mRestrictions.getRestrictionsSnapshot();
        return isParked(s.getSource(), s.getRestrictions());
    }

    private static void addRow(@NonNull List<CarUiListItem> rows, @NonNull List<String> keys,
            @NonNull String key, @Nullable CarUiListItem row) {
        if (row != null) {
            rows.add(row);
            keys.add(key);
        }
    }

    /**
     * The confirmation's question, from the action: a host-owned sentence for exact corpus
     * controls, else the control's own title as a question. Never a bare "Confirm this action?".
     */
    @VisibleForTesting
    @NonNull
    String confirmTitle(@NonNull A2uiComponent component) {
        String exact = mShowingAgent ? null : DemoNativeContract.confirmPrompt(mSurfaceId,
                component);
        if (exact != null) return exact;
        String title = component.getTitle() == null ? "" : component.getTitle().trim();
        return title.isEmpty() ? getString(R.string.a2ui_confirm) + "?"
                : (title.endsWith("?") ? title : title + "?");
    }

    @Nullable
    private String confirmMessage(@NonNull A2uiComponent component) {
        String exact = mShowingAgent ? null : DemoNativeContract.confirmDetail(mSurfaceId,
                component);
        return exact != null ? exact : component.getSubtitle();
    }

    /** Hides any card the list cannot show whole. */
    private void hidePartialCards() {
        if (mCardList == null) return;
        int limit = mCardList.getHeight() - mCardList.getPaddingBottom();
        for (int i = 0; i < mCardList.getChildCount(); i++) {
            View child = mCardList.getChildAt(i);
            child.setVisibility(child.getBottom() <= limit ? View.VISIBLE : View.INVISIBLE);
        }
    }

    /** The OEM toolbar's title view, found by its text, gets the same long-press. */
    private void attachTitleLongPress(@NonNull View.OnLongClickListener details) {
        java.util.ArrayList<View> found = new java.util.ArrayList<>();
        getWindow().getDecorView().findViewsWithText(found, getTitle(),
                View.FIND_VIEWS_WITH_TEXT);
        for (View view : found) {
            if (view instanceof TextView && view != mSurfaceHeading) {
                view.setOnLongClickListener(details);
            }
        }
    }

    @VisibleForTesting
    @NonNull
    RecyclerView cardListForTesting() {
        return mCardList;
    }

    /** The host journey of the corpus surface on screen, or null (agent surfaces have none). */
    @Nullable
    private HostJourney currentJourney() {
        return mShowingAgent ? null : HostJourney.forSurface(mSurfaceId);
    }

    /** A string from the journey trace's data model, or null. */
    @Nullable
    private String journeyData(@NonNull HostJourney journey, @NonNull String pointer) {
        A2uiSurface surface = mProcessor.getSurface(journey.mDataSurface);
        try {
            Object value = surface == null ? null : surface.readDataModel(pointer);
            return value instanceof String ? (String) value : null;
        } catch (RuntimeException malformed) {
            return null;
        }
    }

    /**
     * Park, drive, park again: the earcons and the arrival moment. Only an authoritative reading
     * counts as either; an untrusted one ends the arrival and is never "parked".
     */
    private void trackJourney(boolean authoritative, boolean parked) {
        boolean journey = currentJourney() != null;
        if (authoritative && !parked) {
            if (Boolean.TRUE.equals(mWasParked) && journey) {
                earcon(DemoAudio.FOCUS);
            }
            mDroveWithOrder |= mOrderPlaced;
            mArrived = false;
        } else if (parked && mDroveWithOrder) {
            mDroveWithOrder = false;
            mArrived = true;
            if (journey) {
                earcon(DemoAudio.ARRIVAL);
            }
        } else if (!authoritative) {
            mArrived = false;
        }
        mWasParked = authoritative ? parked : null;
    }

    /** Parked means a trusted reading with no restriction at all. */
    @VisibleForTesting
    static boolean isParked(@NonNull CarUxRestrictionsUtil.RestrictionsSource source,
            @NonNull CarUxRestrictions restrictions) {
        return isAuthoritative(source) && restrictions.getActiveRestrictions()
                == A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE;
    }

    /** A confirmed DEMO purchase becomes the pickup card; the card, not a toast, answers it. */
    private void placeOrder() {
        mOrderSeq++;
        mOrderPlaced = true;
        mDroveWithOrder = false;
        mArrived = false;
        earcon(DemoAudio.CONFIRMED);
        refresh();
    }

    /** A case chosen on the bus: the welcome earcon entering Fifth House, then its own title. */
    private void announce(@Nullable String fromSurface, @NonNull String caseId) {
        if (DemoTrace.SURFACE_ID.equals(caseId) || WinterOnboarding.SURFACE_ID.equals(caseId)) {
            return;
        }
        HostJourney entering = HostJourney.forSurface(caseId);
        if (entering != null && (fromSurface == null
                || HostJourney.forSurface(fromSurface) != entering)) {
            earcon(DemoAudio.WELCOME);
        }
        A2uiComponent root = currentProjection();
        speak(root == null ? null : root.getTitle());
    }

    /** Sound only between onStart and onStop; the debug bus and agent callbacks outlive that. */
    private void earcon(@NonNull String effectId) {
        if (mStarted && mAudio != null) mAudio.earcon(effectId);
    }

    private void speak(@Nullable CharSequence text) {
        if (mStarted && mAudio != null) mAudio.speak(text);
    }

    /** A turn the lane will never answer (switch, close, unsendable) takes its row and badge. */
    private void dropPendingTurn() {
        if (mAgentThinking) {
            mAgentThinking = false;
            mAgentBadge = null;
        }
    }

    /** Keeps the teaching comparison on the base showcase without squeezing visitor workflows. */
    @VisibleForTesting
    static boolean usesComparisonColumns(@NonNull String surfaceId) {
        return DemoTrace.SURFACE_ID.equals(surfaceId);
    }

    @VisibleForTesting
    @NonNull
    static String surfaceHeading(@NonNull String surfaceId) {
        if ("poi_discovery_order".equals(surfaceId)) {
            return "FIFTH HOUSE · PICKUP";
        }
        if ("big_buck_bunny".equals(surfaceId)) {
            return "FIFTH HOUSE · CITY NOTE";
        }
        return "A2UI · " + surfaceId.replace('_', ' ').toUpperCase(java.util.Locale.US);
    }

    @NonNull
    private String themedSurfaceHeading(@NonNull String surfaceId) {
        if ("poi_discovery_order".equals(surfaceId)) {
            return getString(R.string.a2ui_brand_pickup_heading);
        }
        if ("big_buck_bunny".equals(surfaceId)) {
            return getString(R.string.a2ui_brand_city_note_heading);
        }
        return surfaceHeading(surfaceId);
    }

    @VisibleForTesting
    @NonNull
    static String toolbarTitleFor(@NonNull String surfaceId, @NonNull CharSequence defaultTitle) {
        return "poi_discovery_order".equals(surfaceId) || "big_buck_bunny".equals(surfaceId)
                ? "Fifth House · NYC Concierge" : defaultTitle.toString();
    }

    @NonNull
    private String themedToolbarTitle(@NonNull String surfaceId, @NonNull CharSequence defaultTitle) {
        return "poi_discovery_order".equals(surfaceId) || "big_buck_bunny".equals(surfaceId)
                ? getString(R.string.a2ui_brand_toolbar_title) : defaultTitle.toString();
    }

    /** Human-facing provenance summary; exact engineering values stay in the expandable strip. */
    @VisibleForTesting
    @NonNull
    static String compactStatus(@NonNull CarUxRestrictionsUtil.RestrictionsSource source,
            int activeRestrictions) {
        if (source == CarUxRestrictionsUtil.RestrictionsSource.NEVER_DELIVERED) {
            return "SAFE MODE · WAITING";
        }
        if (source == CarUxRestrictionsUtil.RestrictionsSource.DISCONNECTED) {
            return "SAFE MODE · OFFLINE";
        }
        String prefix = source == CarUxRestrictionsUtil.RestrictionsSource.DEMO ? "DEMO" : "LIVE";
        if (activeRestrictions == A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE) {
            return prefix + " · AVAILABLE";
        }
        if (activeRestrictions == A2uiRestrictionPolicy.UX_RESTRICTIONS_NO_VIDEO) {
            return prefix + " · NO VIDEO";
        }
        if (activeRestrictions == A2uiRestrictionPolicy.UX_RESTRICTIONS_LIMIT_CONTENT) {
            return prefix + " · LIMITED";
        }
        if (activeRestrictions == A2uiRestrictionPolicy.UX_RESTRICTIONS_NO_SETUP) {
            return prefix + " · NO SETUP";
        }
        if (activeRestrictions == A2uiRestrictionPolicy.UX_RESTRICTIONS_NO_VOICE_TRANSCRIPTION) {
            return prefix + " · NO VOICE";
        }
        if (activeRestrictions == A2uiRestrictionPolicy.UX_RESTRICTIONS_FULLY_RESTRICTED) {
            return prefix + " · FULLY RESTRICTED";
        }
        return prefix + " · RESTRICTED";
    }

    private void setDiagnosticsExpanded(boolean expanded) {
        mDiagnosticsExpanded = expanded;
        if (mProviderItem != null) mProviderItem.setVisible(expanded);
        if (mConsoleItem != null) mConsoleItem.setVisible(expanded);
        if (mStatus != null) {
            mStatus.setVisibility(expanded ? View.VISIBLE : View.GONE);
        }
        if (mStatusBadge != null) {
            CharSequence current = mStatusBadge.getText();
            mStatusBadge.setContentDescription(current + ". "
                    + (expanded ? "Hide" : "Show") + " technical details.");
        }
        if (mRestrictions != null) {
            refresh();
        }
    }

    /**
     * Uses OEM-native toolbar tabs/search only when the corresponding component survived policy.
     * Labels and destinations are host-owned; agent text never becomes a navigation target.
     */
    private void configureNativeChrome(@Nullable A2uiComponent rendered) {
        if (mToolbar == null) {
            return;
        }
        mToolbar.setTitle(themedToolbarTitle(mSurfaceId, getTitle()));
        NativeChromePlan plan = currentChromePlan(rendered);
        if (plan.mShowBrowseTabs) {
            List<Tab> nativeTabs = new ArrayList<>();
            for (String label : new String[]{"Albums", "Artists", "Playlists"}) {
                nativeTabs.add(Tab.builder().setText(label)
                        .setSelectedListener(ignored -> invokeRendered("tabs", null)).build());
            }
            mToolbar.setTabs(nativeTabs, 0);
        } else {
            mToolbar.setTabs(Collections.emptyList());
        }

        if (mSearchItem != null) {
            mSearchItem.setVisible(plan.mShowSearch);
        }
        if (plan.mShowSearch) {
            mToolbar.setSearchHint(plan.mSearchHint);
        } else {
            mToolbar.setSearchMode(SearchMode.DISABLED);
            mPendingSearchQuery = null;
        }
    }

    /** Enters editing only from the explicit OEM search affordance and after a current-tree check. */
    private void beginNativeSearch() {
        NativeChromePlan current = currentChromePlan(mRenderedRoot);
        if (!current.mShowSearch) {
            mToolbar.setSearchMode(SearchMode.DISABLED);
            Toast.makeText(this, "Search is not available now", Toast.LENGTH_LONG).show();
            return;
        }
        mPendingSearchQuery = null;
        mToolbar.setSearchHint(current.mSearchHint);
        mToolbar.setSearchMode(SearchMode.SEARCH);
    }

    /** Immutable, testable chrome decision; applying it remains an Activity/main-thread concern. */
    @VisibleForTesting
    static final class NativeChromePlan {
        final boolean mShowBrowseTabs;
        final boolean mShowSearch;
        @Nullable final String mSearchHint;

        NativeChromePlan(boolean showBrowseTabs, boolean showSearch,
                @Nullable String searchHint) {
            mShowBrowseTabs = showBrowseTabs;
            mShowSearch = showSearch;
            mSearchHint = searchHint;
        }
    }

    /** Native chrome is keyed to exact corpus cases; an agent surface never earns tabs or search. */
    @NonNull
    private NativeChromePlan currentChromePlan(@Nullable A2uiComponent rendered) {
        return mShowingAgent ? new NativeChromePlan(false, false, null)
                : nativeChromeFor(mSurfaceId, rendered);
    }

    /** Plans chrome from exact host-owned cases and the tree that survived the current UXR. */
    @VisibleForTesting
    @NonNull
    static NativeChromePlan nativeChromeFor(@NonNull String surfaceId,
            @Nullable A2uiComponent rendered) {
        A2uiComponent tabs = findRendered(rendered, "tabs");
        boolean browseTabs = "browse_library".equals(surfaceId) && tabs != null
                && tabs.getType() == ComponentType.TABS;
        A2uiComponent field = findRendered(rendered, "field");
        boolean searchCase = "search_and_filter".equals(surfaceId)
                || "poi_discovery_order".equals(surfaceId)
                || "big_buck_bunny".equals(surfaceId);
        boolean search = searchCase && field != null
                && field.getType() == ComponentType.TEXT_FIELD;
        return new NativeChromePlan(browseTabs, search,
                search ? ("poi_discovery_order".equals(surfaceId)
                        ? "Find a place along the route" : "Search media") : null);
    }

    /** Stores no transcript/query in logs and dispatches only after the toolbar reports completion. */
    private void dispatchPendingSearch() {
        String query = mPendingSearchQuery;
        mPendingSearchQuery = null;
        mToolbar.setSearchMode(SearchMode.DISABLED);
        if (query == null || query.trim().isEmpty()) {
            return;
        }
        A2uiValueLimits limits = limitsFor(mRestrictions.getRestrictionsSource(),
                mRestrictions.getCurrentRestrictions());
        if (query.length() > limits.getMaxStringLength()) {
            Toast.makeText(this, "Search is longer than the vehicle allows", Toast.LENGTH_LONG)
                    .show();
            return;
        }
        invokeRendered("field", query);
    }

    /** Re-resolves against the current visible tree and current display restrictions. */
    private void invokeRendered(@NonNull String componentId, @Nullable Object payload) {
        if (mPolicyGate != null) return;
        A2uiComponent component = findRendered(mRenderedRoot, componentId);
        if (component == null || !component.isInteractive()) {
            Toast.makeText(this, "Not available now — conditions changed", Toast.LENGTH_LONG)
                    .show();
            return;
        }
        A2uiActionPolicy.Decision decision;
        try {
            decision = surfaceProcessor().dispatchAction(mSurfaceId, componentId,
                    component.getAction(), payload, component.getActionClass(),
                    mActionBinder.reader());
        } catch (A2uiProtocolException surfaceReplaced) {
            conditionsChanged();
            return;
        }
        if (decision != A2uiActionPolicy.Decision.ALLOW) {
            Toast.makeText(this, A2uiActionBinder.REFUSED_NOTE, Toast.LENGTH_LONG).show();
        }
    }

    /**
     * Adds repository-owned demo artwork and exact host interactions after policy has pruned.
     * Artwork is an image, so it follows IMAGE: a Button that survives FULLY_RESTRICTED loses it.
     */
    private void decorateNativeRows(@Nullable A2uiComponent renderedTree,
            @NonNull List<CarUiListItem> rows, @NonNull Set<ComponentType> allowed) {
        boolean images = allowed.contains(ComponentType.IMAGE);
        List<A2uiComponent> components = CarUiRenderer.renderableRows(renderedTree);
        for (int i = 0; i < Math.min(components.size(), rows.size()); i++) {
            if (!(rows.get(i) instanceof CarUiContentListItem)) continue;
            A2uiComponent component = components.get(i);
            CarUiContentListItem row = (CarUiContentListItem) rows.get(i);
            DemoNativeContract.Spec spec = DemoNativeContract.resolve(mSurfaceId, component);
            if (spec != null) {
                int art = 0;
                switch (spec.mKind) {
                    case ROUTE:
                        art = R.drawable.demo_route_preview;
                        break;
                    case VIDEO:
                    case AUDIO:
                        art = R.drawable.demo_media_poster;
                        break;
                    case IMAGE:
                        art = R.drawable.demo_album_art;
                        break;
                    case WEATHER:
                        if (allowed.contains(ComponentType.ICON)) {
                            row.setIcon(getDrawable(R.drawable.a2ui_ic_umbrella));
                            row.setPrimaryIconType(CarUiContentListItem.IconType.STANDARD);
                        }
                        break;
                    default:
                        break;
                }
                // One guard for every kind of artwork.
                if (art != 0 && images) {
                    row.setIcon(getDrawable(art));
                    row.setPrimaryIconType(CarUiContentListItem.IconType.CONTENT);
                }
                if (!component.isInteractive() && spec.mKind != DemoNativeContract.Kind.WEATHER) {
                    String componentId = component.getId();
                    row.setOnItemClickedListener(ignored -> openHostOwnedComponent(componentId));
                }
            } else if (component.getType() == ComponentType.IMAGE) {
                row.setIcon(getDrawable(R.drawable.demo_album_art));
                row.setPrimaryIconType(CarUiContentListItem.IconType.CONTENT);
            } else if (component.getType() == ComponentType.ICON) {
                row.setIcon(getDrawable(android.R.drawable.ic_media_play));
                row.setPrimaryIconType(CarUiContentListItem.IconType.STANDARD);
            }
        }
    }

    /** Re-resolves a host interaction against the current frame and current UXR before opening. */
    private void openHostOwnedComponent(@Nullable String componentId) {
        if (componentId == null) return;
        A2uiComponent component = findRendered(mRenderedRoot, componentId);
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                mRestrictions.getRestrictionsSnapshot();
        if (component == null || !allowedFor(snapshot.getSource(), snapshot.getRestrictions())
                .contains(component.getType())) {
            Toast.makeText(this, "Not available now — conditions changed", Toast.LENGTH_LONG)
                    .show();
            return;
        }
        handleNativeDemoAction(componentId, null);
    }

    /** Applies only exact {@link DemoNativeContract} entries; arbitrary agent ids are ignored. */
    private void handleNativeDemoAction(@NonNull String componentId, @Nullable Object payload) {
        A2uiComponent component = findRendered(mRenderedRoot, componentId);
        if (component == null) return;
        DemoNativeContract.Spec spec = DemoNativeContract.resolve(mSurfaceId, component);
        if (spec == null) return;
        if (spec.mKind == DemoNativeContract.Kind.VIDEO) {
            CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                    mRestrictions.getRestrictionsSnapshot();
            if (!allowedFor(snapshot.getSource(), snapshot.getRestrictions())
                    .contains(ComponentType.VIDEO)) {
                Toast.makeText(this, A2uiActionBinder.REFUSED_NOTE, Toast.LENGTH_LONG).show();
                return;
            }
        }
        if (payload != null) {
            Toast.makeText(this, spec.mTitle + ": " + payload, Toast.LENGTH_SHORT).show();
            return;
        }
        switch (spec.mKind) {
            case CHOICE:
                showChoice(componentId, spec);
                break;
            case SLIDER:
                showSlider(componentId, spec);
                break;
            case TIME:
                showTime(componentId, spec);
                break;
            case BROWSE:
                showBrowse(componentId, spec);
                break;
            case ROUTE:
                showRoute(componentId, spec);
                break;
            case IMAGE:
                showImage(componentId, spec);
                break;
            case VIDEO:
                showVideo(componentId);
                break;
            case GALLERY:
                showGallery(componentId);
                break;
            case ORDER:
                placeOrder();
                break;
            case AUDIO:
                // Audio replaces the video; its stage must not stay up, black, over the list.
                if (mVideoView != null) dismissDemoContent();
                if (mDemoMedia != null) mDemoMedia.toggleAudio();
                Toast.makeText(this, "DEMO placeholder audio — play/pause",
                        Toast.LENGTH_SHORT).show();
                break;
            case MODAL:
                trackDialog(componentId, new AlertDialogBuilder(this).setTitle(spec.mTitle)
                        .setMessage("Host-native modal. The separate Buy action still requires "
                                + "policy confirmation.")
                        .setPositiveButton(android.R.string.ok, null).show());
                break;
            default:
                break;
        }
    }

    private void showChoice(String componentId, DemoNativeContract.Spec spec) {
        CharSequence[] choices = spec.mChoices.toArray(new CharSequence[0]);
        trackDialog(componentId, new AlertDialogBuilder(this).setTitle(spec.mTitle)
                .setSingleChoiceItems(choices, spec.mInitial, (dialog, which) -> {
                    dialog.dismiss();
                    invokeRendered(componentId, spec.mChoices.get(which));
                }).show());
    }

    private void showSlider(String componentId, DemoNativeContract.Spec spec) {
        LinearLayout body = dialogBody();
        TextView value = dialogText(String.valueOf(spec.mInitial));
        SeekBar slider = new SeekBar(this);
        slider.setMax(spec.mMaximum - spec.mMinimum);
        slider.setProgress(spec.mInitial - spec.mMinimum);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress,
                    boolean fromUser) { value.setText(String.valueOf(progress + spec.mMinimum)); }
            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        body.addView(value);
        body.addView(slider, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(spec.mTitle).setView(body)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (ignored, which) ->
                        invokeRendered(componentId, slider.getProgress() + spec.mMinimum)).create();
        dialog.show();
        trackDialog(componentId, dialog);
    }

    private void showTime(String componentId, DemoNativeContract.Spec spec) {
        TimePicker picker = new TimePicker(this);
        picker.setIs24HourView(true);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(spec.mTitle).setView(picker)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok, (ignored, which) ->
                        invokeRendered(componentId, String.format(java.util.Locale.US,
                                "%02d:%02d", picker.getHour(), picker.getMinute()))).create();
        dialog.show();
        trackDialog(componentId, dialog);
    }

    private void showBrowse(String componentId, DemoNativeContract.Spec spec) {
        String[] rows;
        if ("places".equals(componentId)) {
            rows = new String[]{"Fifth House Coffee Atelier · FICTIONAL DEMO · 0.4 mi",
                    "Atlantic Avenue Coffee · DEMO · 0.7 mi"};
        } else if ("results".equals(componentId)) {
            rows = new String[]{"Big Buck Bunny · DEMO local decoder fixture"};
        } else if ("list".equals(componentId) && "passenger_video".equals(mSurfaceId)) {
            rows = new String[]{"Episode 1 · 48m", "Episode 2 · 51m"};
        } else {
            rows = new String[]{"Demo album one", "Demo album two", "Demo album three"};
        }
        trackDialog(componentId, new AlertDialogBuilder(this).setTitle(spec.mTitle)
                .setItems(rows, (dialog, which) -> Toast.makeText(this,
                        rows[which] + " — DEMO detail", Toast.LENGTH_SHORT).show()).show());
    }

    private void showRoute(String componentId, DemoNativeContract.Spec spec) {
        LinearLayout body = dialogBody();
        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.demo_route_preview);
        image.setAdjustViewBounds(true);
        body.addView(image, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 360));
        body.addView(dialogText("DEMO route preview · synthetic map · no guidance active"));
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(spec.mTitle).setView(body)
                .setPositiveButton(android.R.string.ok, null).create();
        dialog.show();
        trackDialog(componentId, dialog);
    }

    private void showImage(String componentId, DemoNativeContract.Spec spec) {
        ImageView image = new ImageView(this);
        image.setImageResource(R.drawable.demo_album_art);
        image.setAdjustViewBounds(true);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(spec.mTitle).setView(image)
                .setPositiveButton(android.R.string.ok, null).create();
        dialog.show();
        trackDialog(componentId, dialog);
    }

    /**
     * Parked video, full-bleed over the content. Tracked as host content requiring VIDEO, so
     * refresh() removes the view, and with it the surface, on the reading that forbids it.
     */
    private void showVideo(String componentId) {
        A2uiComponent component = findRendered(mRenderedRoot, componentId);
        showVideoWith(componentId, component == null ? null
                : DemoNativeContract.videoFor(mSurfaceId, component));
    }

    private void showVideoWith(@NonNull String componentId,
            @Nullable DemoNativeContract.Media media) {
        boolean player = media != null && media.mPlayer;
        if (player && !parkedNow()) {
            // Asked again at the moment of opening: a tap can race the reading that withdrew it.
            Log.i(TAG, "driver media refused: the vehicle is not parked");
            Toast.makeText(this, A2uiActionBinder.REFUSED_NOTE, Toast.LENGTH_LONG).show();
            return;
        }
        dismissDemoContent();
        // Players and films fill the stage edge to edge, scaled to cover; other videos keep their
        // whole frame. A film with captions burned in along its bottom is cropped from the top.
        boolean fill = media != null && media.mFill;
        VideoView video = fill ? new CoverVideoView(this) : new VideoView(this);
        mVideoStage.addView(video, 0, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT,
                fill && media.mBottomCaptions ? Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL
                        : Gravity.CENTER));
        mVideoView = video;
        mVideoParkedOnly = player;
        mDemoDialogComponentId = componentId;
        mDemoDialogRequiredType = ComponentType.VIDEO;
        mVideoStage.setVisibility(View.VISIBLE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && mVideoBack == null) {
            // Predictive back (targetSdk 36 on API 36+) never calls onBackPressed.
            mVideoBack = this::dismissDemoContent;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, mVideoBack);
        }
        TextView caption = findViewById(R.id.video_caption);
        caption.setText(media == null ? getString(R.string.a2ui_brand_video_caption)
                : media.mCaption);
        caption.setVisibility(caption.getText().length() == 0 ? View.GONE : View.VISIBLE);
        // The title names only what actually plays: a missing file falls back unnamed.
        boolean named = media != null && rawNamed(media.mRawName, 0) != 0;
        bindVideoTitle(named ? media.mTitle : null, named ? media.mCredit : null);
        if (mDemoMedia != null) {
            // The player joins the passenger where it is when both play the same clip, asked
            // when the file is ready; otherwise it starts from the top.
            DemoMediaController.StartAt startAt = named && player
                    ? duration -> PassengerDisplay.startPositionMs(PassengerDisplay.playing(),
                            PassengerDisplay.positionMs(), media.mRawName, duration)
                    : null;
            mDemoMedia.playVideo(video, media == null ? R.raw.demo_placeholder_video
                    : stageRaw(media.mRawName), startAt);
            if (startAt != null) logSync(video);
        }
    }

    /** How often a joined copy logs its distance from the passenger's (ms). */
    private static final long SYNC_LOG_MS = 500;

    /**
     * While the driver's copy plays the clip the passenger plays, reads both players' positions
     * at the same instant on the main thread, logs them (the device-side evidence for
     * side-by-side sync), and nudges the driver's copy back in step when they drift apart.
     */
    private void logSync(@NonNull VideoView video) {
        mStripHandler.postDelayed(() -> {
            if (mVideoView != video) return;
            int passenger = PassengerDisplay.positionMs();
            if (passenger < 0) return;
            if (video.isPlaying()) {
                int driver = video.getCurrentPosition();
                boolean nudged = mDemoMedia != null && mDemoMedia.correctDrift(driver - passenger);
                Log.i(TAG, "media sync: driver=" + driver + " passenger=" + passenger
                        + " delta=" + (driver - passenger) + " ms" + (nudged ? " (corrected)" : ""));
            }
            logSync(video);
        }, SYNC_LOG_MS);
    }

    /** Suffix of a bundled cut at the stage's own aspect, e.g. {@code <clip>_wide}. */
    @VisibleForTesting
    static final String WIDE_SUFFIX = "_wide";

    /**
     * What the stage plays for {@code rawName}: its wide cut when bundled (made at the stage's
     * aspect, so it fits exactly: no crop, no bars, every painting's top in frame), else the clip,
     * else the decoder fixture. Same timing as the clip, so joining the passenger still holds.
     */
    @VisibleForTesting
    int stageRaw(@NonNull String rawName) {
        int wide = rawNamed(rawName + WIDE_SUFFIX, 0);
        return wide != 0 ? wide : rawNamed(rawName, R.raw.demo_placeholder_video);
    }

    /** How long a player's title stays up after opening or a tap, before it fades. */
    @VisibleForTesting
    static final long VIDEO_TITLE_MS = 3000;

    private void bindVideoTitle(@Nullable String title, @Nullable String credit) {
        mStripHandler.removeCallbacks(mFadeVideoTitle);
        mVideoTitleOverlay.animate().cancel();
        mVideoTitle.setText(title);
        mVideoCredit.setText(credit);
        mVideoCredit.setVisibility(credit == null ? View.GONE : View.VISIBLE);
        mVideoTitleOverlay.setContentDescription(title == null ? null
                : credit == null ? title : title + ". " + credit);
        if (title == null) {
            mVideoTitleOverlay.setVisibility(View.GONE);
            return;
        }
        mVideoTitleOverlay.setAlpha(0f);
        showVideoTitle();
    }

    /** Fades the player's title in, then out after {@link #VIDEO_TITLE_MS}; nothing without one. */
    private void showVideoTitle() {
        if (mVideoView == null || mVideoTitle.getText().length() == 0) return;
        mStripHandler.removeCallbacks(mFadeVideoTitle);
        mVideoTitleOverlay.animate().cancel();
        mVideoTitleOverlay.setVisibility(View.VISIBLE);
        if (animationsEnabled()) {
            mVideoTitleOverlay.animate().alpha(1f).setDuration(200).start();
        } else {
            mVideoTitleOverlay.setAlpha(1f);
        }
        mStripHandler.postDelayed(mFadeVideoTitle, VIDEO_TITLE_MS);
    }

    private void fadeVideoTitle() {
        mVideoTitleOverlay.animate().cancel();
        if (animationsEnabled()) {
            mVideoTitleOverlay.animate().alpha(0f).setDuration(400)
                    .withEndAction(() -> mVideoTitleOverlay.setVisibility(View.GONE)).start();
        } else {
            mVideoTitleOverlay.setAlpha(0f);
            mVideoTitleOverlay.setVisibility(View.GONE);
        }
    }

    @VisibleForTesting
    @NonNull
    View videoTitleOverlayForTesting() {
        return mVideoTitleOverlay;
    }

    /** A bundled raw resource by name (media other agents may not have landed yet), else fallback. */
    int rawNamed(@NonNull String name, int fallback) {
        int id = getResources().getIdentifier(name, "raw", getPackageName());
        return id != 0 ? id : fallback;
    }

    /** Decoding stops first, then the view and its surface leave the window. Idempotent. */
    private void hideVideoStage() {
        VideoView video = mVideoView;
        mVideoView = null;
        mVideoParkedOnly = false;
        if (video != null && mVideoStage != null) {
            if (mDemoMedia != null) mDemoMedia.stopVideo();
            mVideoStage.removeView(video);
        }
        mStripHandler.removeCallbacks(mFadeVideoTitle);
        if (mVideoTitleOverlay != null) {
            mVideoTitleOverlay.animate().cancel();
            mVideoTitleOverlay.setVisibility(View.GONE);
        }
        if (mVideoStage != null) mVideoStage.setVisibility(View.GONE);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && mVideoBack != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(mVideoBack);
            mVideoBack = null;
        }
        if (mSlideshow != null) mSlideshow.stop();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && mGalleryBack != null) {
            getOnBackInvokedDispatcher().unregisterOnBackInvokedCallback(mGalleryBack);
            mGalleryBack = null;
        }
    }

    @Override
    @SuppressWarnings("deprecation") // the legacy path, still what an API 35 head unit calls
    // GestureBackNavigation: same legacy path. Migrating to OnBackPressedDispatcher changes back
    // behavior on every head unit and needs an instrumented run to verify; video/gallery already
    // use OnBackInvokedDispatcher on 33+.
    @SuppressLint("GestureBackNavigation")
    public void onBackPressed() {
        if (mEndCard != null && mEndCard.getVisibility() == View.VISIBLE) {
            hideEndCard();
            return;
        }
        if (mVideoView != null || (mSlideshow != null && mSlideshow.isShowing())) {
            dismissDemoContent();
            return;
        }
        super.onBackPressed();
    }

    /** The full-bleed video stage, for tests. */
    @VisibleForTesting
    @NonNull
    FrameLayout videoStageForTesting() {
        return mVideoStage;
    }

    @VisibleForTesting
    @Nullable
    VideoView videoViewForTesting() {
        return mVideoView;
    }

    /**
     * Opens the slideshow for a gallery that survived the prune: its surviving Image children with
     * a registered artwork, captioned from the pruned tree. Auto-advancing imagery is moving
     * imagery, so it is tracked as needing VIDEO, like the parked video.
     */
    private void showGallery(@NonNull String componentId) {
        A2uiComponent gallery = findRendered(mLastPrunedTree, componentId);
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                mRestrictions.getRestrictionsSnapshot();
        Set<ComponentType> allowed = allowedFor(snapshot.getSource(),
                snapshot.getRestrictions());
        if (gallery == null || !allowed.contains(ComponentType.VIDEO)
                || !allowed.contains(ComponentType.IMAGE)) {
            Toast.makeText(this, A2uiActionBinder.REFUSED_NOTE, Toast.LENGTH_LONG).show();
            return;
        }
        String credit = DemoNativeContract.artworkCredit(mSurfaceId);
        List<ArtworkSlideshow.Slide> slides = new ArrayList<>();
        for (A2uiComponent child : gallery.getChildren()) {
            String name = child.getType() == ComponentType.IMAGE
                    ? DemoNativeContract.artworkFor(mSurfaceId, child) : null;
            int art = name == null ? 0 : drawableNamed(name, 0);
            if (art != 0 && child.getTitle() != null) {
                slides.add(new ArtworkSlideshow.Slide(art, child.getTitle(), child.getSubtitle(),
                        credit));
            }
        }
        dismissDemoContent();
        if (!mSlideshow.show(slides)) return;
        mDemoDialogComponentId = componentId;
        mDemoDialogRequiredType = ComponentType.VIDEO;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && mGalleryBack == null) {
            mGalleryBack = this::dismissDemoContent;
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    OnBackInvokedDispatcher.PRIORITY_DEFAULT, mGalleryBack);
        }
    }

    /**
     * The visual panel: the journey's arrival hero while parked after a drive, else the first
     * surviving component with registered panel imagery. Nothing unless the reading allows IMAGE.
     */
    private void updateVisualPanel(@Nullable A2uiComponent pruned,
            @NonNull Set<ComponentType> allowed, boolean parked, boolean comparison) {
        int art = 0;
        boolean hero = false;
        CharSequence title = null;
        CharSequence caption = null;
        if (!comparison && !mShowingAgent && allowed.contains(ComponentType.IMAGE)) {
            HostJourney journey = currentJourney();
            A2uiComponent hit = firstPanelComponent(pruned);
            if (journey != null && journey.mHeroArt != 0 && mArrived && parked) {
                art = journey.mHeroArt;
                hero = true;
                title = journeyData(journey, journey.mArrivalTitle);
                caption = journeyData(journey, journey.mArrivalDetail);
            } else if (hit != null) {
                DemoNativeContract.PanelSpec spec = DemoNativeContract.panelFor(mSurfaceId, hit);
                art = drawableNamed(spec.mDrawableName, spec.mFallbackDrawable);
                title = hit.getTitle();
                caption = spec.mCaption != null ? spec.mCaption : hit.getSubtitle();
            }
        }
        boolean show = art != 0;
        mVisualPanel.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) {
            // A map carries baked text (distance, labels) to its edges: fit it whole. Only the
            // arrival hero, a painting, fills the panel.
            mVisualPanelImage.setScaleType(hero ? ImageView.ScaleType.CENTER_CROP
                    : ImageView.ScaleType.FIT_CENTER);
            mVisualPanelImage.setImageResource(art);
            mVisualPanelTitle.setText(title);
            mVisualPanelCaption.setText(caption);
            mVisualPanelCaption.setVisibility(caption == null ? View.GONE : View.VISIBLE);
        } else {
            mVisualPanelImage.setImageDrawable(null);
        }
    }

    @VisibleForTesting
    @NonNull
    ImageView visualPanelImageForTesting() {
        return mVisualPanelImage;
    }

    /** Pre-order, any depth: the first surviving component with registered panel imagery. */
    @Nullable
    private A2uiComponent firstPanelComponent(@Nullable A2uiComponent node) {
        if (node == null) return null;
        if (DemoNativeContract.panelFor(mSurfaceId, node) != null) return node;
        for (A2uiComponent child : node.getChildren()) {
            A2uiComponent found = firstPanelComponent(child);
            if (found != null) return found;
        }
        return null;
    }

    /** A bundled drawable by name (assets other agents may not have landed yet), else fallback. */
    private int drawableNamed(@NonNull String name, int fallback) {
        int id = getResources().getIdentifier(name, "drawable", getPackageName());
        return id != 0 ? id : fallback;
    }

    /**
     * Hands a PASSENGER request to the passenger display's activity, which decides with its own
     * display's reading. Without one, the request waits for it to start.
     */
    @VisibleForTesting
    boolean onPassengerRequest(@Nullable String media) {
        if (showingPolicyDemo()) return false;
        boolean taken = PassengerDisplay.request(media);
        if (!taken && PassengerMedia.forName(media) != null) {
            Log.i(TAG, "no passenger surface yet; the request plays when one starts: adb shell am"
                    + " start --display <passenger display id> -n " + getPackageName() + "/"
                    + A2uiPassengerActivity.class.getName());
        }
        return taken;
    }

    /** The closing card, only on a trusted parked reading; refresh() takes it away on any other. */
    @VisibleForTesting
    boolean showEndCard() {
        if (showingPolicyDemo()) return false;
        CarUxRestrictionsUtil.RestrictionsSnapshot snapshot =
                mRestrictions.getRestrictionsSnapshot();
        if (!isParked(snapshot.getSource(), snapshot.getRestrictions())) {
            Log.i(TAG, "end card refused: the vehicle is not parked");
            return false;
        }
        dismissDemoContent();
        mEndCard.animate().cancel();
        mEndCard.setVisibility(View.VISIBLE);
        if (animationsEnabled()) {
            mEndCard.setAlpha(0f);
            mEndCard.animate().alpha(1f).setDuration(400).start();
        } else {
            mEndCard.setAlpha(1f);
        }
        return true;
    }

    private void hideEndCard() {
        if (mEndCard == null) return;
        mEndCard.animate().cancel();
        mEndCard.setVisibility(View.GONE);
    }

    private void bindEndCardBullets(@NonNull LinearLayout container) {
        int[] bullets = {R.string.a2ui_end_card_bullet_1, R.string.a2ui_end_card_bullet_2,
                R.string.a2ui_end_card_bullet_3, R.string.a2ui_end_card_bullet_4};
        float density = getResources().getDisplayMetrics().density;
        for (int bullet : bullets) {
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            line.setPadding(0, Math.round(5 * density), 0, Math.round(5 * density));
            View mark = new View(this);
            mark.setBackgroundColor(getColor(R.color.a2ui_brand_accent));
            LinearLayout.LayoutParams markSize = new LinearLayout.LayoutParams(
                    Math.round(18 * density), Math.round(3 * density));
            markSize.setMarginEnd(Math.round(20 * density));
            line.addView(mark, markSize);
            TextView text = new TextView(this);
            text.setText(bullet);
            text.setTextAppearance(R.style.A2uiBrandBody);
            text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 23);
            line.addView(text);
            container.addView(line);
        }
    }

    @VisibleForTesting
    @NonNull
    View endCardForTesting() {
        return mEndCard;
    }

    @VisibleForTesting
    @NonNull
    ArtworkSlideshow slideshowForTesting() {
        return mSlideshow;
    }

    @VisibleForTesting
    @NonNull
    View visualPanelForTesting() {
        return mVisualPanel;
    }

    private LinearLayout dialogBody() {
        LinearLayout body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(24 * getResources().getDisplayMetrics().density);
        body.setPadding(padding, padding, padding, padding);
        return body;
    }

    private TextView dialogText(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(18);
        return view;
    }

    private void trackDialog(@NonNull String componentId, @NonNull AlertDialog dialog) {
        hideVideoStage();
        if (mDemoContentDialog != null && mDemoContentDialog != dialog) {
            mDemoContentDialog.dismiss();
        }
        mDemoContentDialog = dialog;
        mDemoDialogComponentId = componentId;
        mDemoDialogRequiredType = null;
    }

    private void dismissDemoContent() {
        AlertDialog dialog = mDemoContentDialog;
        mDemoContentDialog = null;
        mDemoDialogComponentId = null;
        mDemoDialogRequiredType = null;
        if (dialog != null) dialog.dismiss();
        hideVideoStage();
    }

    @Nullable
    static A2uiComponent findRendered(@Nullable A2uiComponent root,
            @NonNull String componentId) {
        if (root == null) {
            return null;
        }
        if (componentId.equals(root.getId())) {
            return root;
        }
        for (A2uiComponent child : root.getChildren()) {
            A2uiComponent found = findRendered(child, componentId);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /**
     * The same provenance rule as Host A, duplicated so {@code :a2ui-model} needs no car-ui-lib
     * type. {@code CarUiRendererTest#provenanceRuleAgreesWithHostA} pins it against Host A's rule
     * restated inline, so it would not notice Host A changing.
     */
    @VisibleForTesting
    @NonNull
    static Set<ComponentType> allowedFor(
            @NonNull CarUxRestrictionsUtil.RestrictionsSource source,
            @NonNull CarUxRestrictions restrictions) {
        if (!isAuthoritative(source)) {
            return A2uiRestrictionPolicy.failClosedComponents();
        }
        return A2uiRestrictionPolicy.allowedComponents(restrictions.getActiveRestrictions());
    }

    /**
     * The value limits for a reading, gated on provenance like {@link #allowedFor}: a fail-closed
     * reading's numbers describe no vehicle. Pinned by
     * {@code CarUiRendererTest#limitsFor_agreesWithHostAsRuleAtEveryLevelAndSource}, with the same
     * restated-rule caveat.
     */
    @VisibleForTesting
    @NonNull
    static A2uiValueLimits limitsFor(
            @NonNull CarUxRestrictionsUtil.RestrictionsSource source,
            @NonNull CarUxRestrictions restrictions) {
        if (!isAuthoritative(source)) {
            return A2uiValueLimits.failClosed();
        }
        return A2uiValueLimits.from(
                restrictions.getActiveRestrictions(),
                restrictions.getMaxRestrictedStringLength(),
                restrictions.getMaxCumulativeContentItems(),
                restrictions.getMaxContentDepth());
    }

    /**
     * One display's reading as everything a handoff decides with, all four inputs derived from the
     * same {@code (source, restrictions)} pair so they cannot be mispaired. A non-DELIVERED reading
     * fails closed throughout.
     */
    @VisibleForTesting
    @NonNull
    static A2uiHandoff.Endpoint endpointFor(
            @NonNull CarUxRestrictionsUtil.RestrictionsSource source,
            @NonNull CarUxRestrictions restrictions) {
        return A2uiHandoff.Endpoint.of(
                allowedFor(source, restrictions),
                limitsFor(source, restrictions),
                restrictions.getActiveRestrictions(),
                isAuthoritative(source));
    }

    /**
     * Applies a demo override through the production observer pipeline, tagged DEMO.
     * {@code setDemoUxRestrictions} is itself dual-gated against user and non-debuggable builds.
     */
    private void applyDemoOverride(int active) {
        if (active < 0) {
            // Restoring is required: the injected value lives in the shared per-display util, and
            // clearing only the flag would leave it reported as "[live]".
            if (mGenuineRestrictions != null) {
                mRestrictions.setUxRestrictions(mGenuineRestrictions);
                mGenuineRestrictions = null;
                mDemoOverride = null;
                Log.i(TAG, "demo override cleared; restored the last genuine reading");
            } else {
                Log.i(TAG, "demo override remains active; no genuine reading was captured to "
                        + "restore without mislabelling synthetic state as live");
            }
            refresh();
            return;
        }
        if (mGenuineRestrictions == null
                && mRestrictions.getRestrictionsSource()
                        == CarUxRestrictionsUtil.RestrictionsSource.DELIVERED) {
            // Captured once, before the first injection replaces it.
            mGenuineRestrictions = mRestrictions.getCurrentRestrictions();
        }
        mDemoOverride = active;
        CarUxRestrictions uxr = new CarUxRestrictions.Builder(
                active != A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE, active, 0)
                // 3 rather than the platform default, so truncation is visible on a surface that
                // only ever has eight rows. A limit larger than the content demonstrates nothing.
                .setMaxCumulativeContentItems(3)
                .build();
        mRestrictions.setDemoUxRestrictions(uxr);
    }

    private void registerDemoReceiverIfDebuggable() {
        if (!debugBusAllowed(getApplicationInfo(), Build.TYPE)) {
            return;
        }
        mDemoReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                applyDemoOverride(intent.getIntExtra(DemoRestrictions.EXTRA_ACTIVE, -1));
            }
        };
        registerReceiver(mDemoReceiver, new IntentFilter(DemoRestrictions.ACTION_SET),
                Context.RECEIVER_EXPORTED);

        // A phrase injector, debuggable builds only: emulator images often lack a recognition
        // service, and this feeds onHeard() exactly as a real result does.
        //
        //   adb shell am broadcast -a art.dart.a2ui.carui.action.SPEAK --es art.dart.a2ui.carui.extra.PHRASE "buy album"
        mSpeakReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                onHeard(intent.getStringExtra(DebugBroadcasts.EXTRA_PHRASE));
            }
        };
        registerReceiver(mSpeakReceiver, new IntentFilter(DebugBroadcasts.ACTION_SPEAK),
                Context.RECEIVER_EXPORTED);

        //   adb shell am broadcast -a art.dart.a2ui.carui.action.HANDOFF --ei art.dart.a2ui.carui.extra.TO 2
        //
        // `destActive` also pushes a DEMO reading onto the destination display's own util, so its
        // re-render is observable on an AVD whose display 4 answers 0x1ff forever.
        //
        //   adb shell am broadcast -a art.dart.a2ui.carui.action.HANDOFF --ei art.dart.a2ui.carui.extra.TO 4 --ei art.dart.a2ui.carui.extra.DEST_ACTIVE 0
        mHandoffReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                demonstrateHandoff(intent.getIntExtra(DebugBroadcasts.EXTRA_TO, 2));
                // Absent leaves the display alone, >= 0 injects, -1 restores the genuine reading;
                // Integer.MIN_VALUE marks absent.
                int destActive = intent.getIntExtra(DebugBroadcasts.EXTRA_DEST_ACTIVE, Integer.MIN_VALUE);
                if (destActive != Integer.MIN_VALUE) {
                    overrideDestination(destActive);
                }
            }
        };
        registerReceiver(mHandoffReceiver, new IntentFilter(DebugBroadcasts.ACTION_HANDOFF),
                Context.RECEIVER_EXPORTED);

        mCaseReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String from = mShowingAgent ? null : mSurfaceId;
                String caseId = intent.getStringExtra(DebugBroadcasts.EXTRA_CASE_ID);
                if (selectCase(caseId)) {
                    announce(from, caseId);
                }
            }
        };
        registerReceiver(mCaseReceiver, new IntentFilter(DebugBroadcasts.ACTION_CASE),
                Context.RECEIVER_EXPORTED);

        // scripts/dice-voice.py: speech-to-text and the gateway run on the host; the car gets the
        // candidate proposal, which still renders only once a2uid admits it.
        mDiceTurnReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                onDiceTurnBroadcast(intent);
            }
        };
        registerReceiver(mDiceTurnReceiver, new IntentFilter(DebugBroadcasts.ACTION_DICE_TURN),
                Context.RECEIVER_EXPORTED);

        //   adb shell am broadcast --user current -a art.dart.a2ui.carui.action.PASSENGER \
        //       --es art.dart.a2ui.carui.extra.MEDIA video|stop
        mPassengerReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                onPassengerRequest(intent.getStringExtra(DebugBroadcasts.EXTRA_MEDIA));
            }
        };
        registerReceiver(mPassengerReceiver, new IntentFilter(DebugBroadcasts.ACTION_PASSENGER),
                Context.RECEIVER_EXPORTED);

        //   adb shell am broadcast --user current -a art.dart.a2ui.carui.action.END_CARD
        mEndCardReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                showEndCard();
            }
        };
        registerReceiver(mEndCardReceiver, new IntentFilter(DebugBroadcasts.ACTION_END_CARD),
                Context.RECEIVER_EXPORTED);

        //   adb shell am broadcast -a art.dart.a2ui.carui.action.AGENT \
        //       --es art.dart.a2ui.carui.extra.PROVIDER muse --es art.dart.a2ui.carui.extra.ASK "find coffee"
        if (mAgent != null) {
            mAgentReceiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context context, Intent intent) {
                    String provider = intent.getStringExtra(DebugBroadcasts.EXTRA_PROVIDER);
                    if (provider != null) {
                        selectAgentProvider(AgentProvider.fromWireName(provider));
                    }
                    String ask = intent.getStringExtra(DebugBroadcasts.EXTRA_ASK);
                    if (ask != null) {
                        askAgent(ask);
                    }
                }
            };
            registerReceiver(mAgentReceiver, new IntentFilter(DebugBroadcasts.ACTION_AGENT),
                    Context.RECEIVER_EXPORTED);
        }
    }

    @VisibleForTesting
    boolean selectCase(@Nullable String caseId) {
        return selectCase(caseId, null);
    }

    private boolean selectCase(@Nullable String caseId, @Nullable Bundle diceState) {
        DiceChapter chapter = DiceChapter.fromCase(caseId);
        if (chapter != null) {
            if (!canShowPolicyDemo()) return false;
            mDiceReservation = diceState == null ? null
                    : DiceChapterView.Reservation.from(diceState.getBundle("reservation"));
            return openDiceDashboard(chapterProposal(chapter, true), chapter, false,
                    diceState == null ? chapter.speech : null);
        }
        DiceErrand.Beat beat = DiceErrand.Beat.from(caseId);
        if (beat != null) {
            if (!canShowPolicyDemo() || !loadDice()) return false;
            if (diceState != null) mDice.restoreState(diceState);
            mDice.selectBeat(beat);
            return openDiceDashboard(diceProposal(), null, false,
                    diceState == null ? beat.speech : null);
        }
        boolean dice = DiceErrand.SURFACE_ID.equals(caseId);
        if (dice || WinterOnboarding.SURFACE_ID.equals(caseId)) {
            if (!canShowPolicyDemo()) return false;
            if (mPolicyGate != null) {
                if (caseId.equals(mSurfaceId) && !showingDiceTiles()) {
                    mPolicyGate.restart();
                    return true;
                }
                mPolicyGate.close();
                mPolicyGate = null;
            }
            if (dice) {
                if (loadDice()) {
                    if (diceState != null) mDice.restoreState(diceState);
                    mDice.selectBeat(null);
                }
            } else if (!dice && mWinter == null) {
                try {
                    mWinter = new WinterOnboarding(this);
                } catch (IOException | JSONException | A2uiProtocolException invalid) {
                    Log.w(TAG, "Winter commute fixture unavailable", invalid);
                }
            }
            mDiceVoiceTurn = false;
            mDiceChapter = null;
            mShowingDiceTiles = false;
            mPendingDiceSpeech = null;
            mDiceDashboardView.setVisibility(View.GONE);
            mShowingAgent = false;
            dropPendingTurn();
            mCorpusSurfaceId = caseId;
            mAgentBadge = null;
            mSurfaceId = caseId;
            mRowEpoch++;
            setPolicyGate(mPolicyClient, dice ? diceProposal()
                    : (mWinter == null ? null : mWinter.mProposal));
            return true;
        }
        if (caseId == null || mProcessor.getSurface(caseId) == null) return false;
        try {
            mProcessor.getSurface(caseId).project(DemoTrace.ROOT_ID);
        } catch (RuntimeException invalid) {
            Log.i(TAG, "case selection refused: " + caseId);
            return false;
        }
        if (mPolicyGate != null) {
            mPolicyGate.close();
            mPolicyGate = null;
            mLimitedList.setVisibility(View.VISIBLE);
        }
        mDiceVoiceTurn = false;
        mDiceChapter = null;
        mShowingDiceTiles = false;
        mPendingDiceSpeech = null;
        mDiceDashboardView.setVisibility(View.GONE);
        mShowingAgent = false;
        mCorpusSurfaceId = caseId;
        mAgentBadge = null;
        showSurface(caseId);
        return true;
    }

    private boolean canShowPolicyDemo() {
        return (getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0
                && mRestrictions.getDisplayId() == Display.DEFAULT_DISPLAY;
    }

    private boolean loadDice() {
        if (mDice == null) {
            try {
                mDice = DiceErrand.load(this);
            } catch (IOException | JSONException invalid) {
                Log.w(TAG, "DICE dashboard data unavailable", invalid);
            }
        }
        return mDice != null;
    }

    @androidx.annotation.MainThread
    private void onDiceTurnBroadcast(Intent intent) {
        String utterance = decodeExtra(intent, DebugBroadcasts.EXTRA_UTTERANCE);
        String speech = decodeExtra(intent, DebugBroadcasts.EXTRA_SPEECH);
        String proposal = decodeExtra(intent, DebugBroadcasts.EXTRA_PROPOSAL);
        if (speech == null) return;
        if (proposal == null) {
            if (mStarted && mAudio != null && canShowPolicyDemo()) mAudio.speak(speech);
            return;
        }
        onDiceVoiceTurn(utterance == null ? "" : utterance, proposal, speech);
    }

    @Nullable
    private static String decodeExtra(Intent intent, String name) {
        String encoded = intent.getStringExtra(name);
        if (encoded == null || encoded.isEmpty()) return null;
        try {
            return new String(Base64.decode(encoded, Base64.DEFAULT),
                    StandardCharsets.UTF_8);
        } catch (IllegalArgumentException invalid) {
            Log.w(TAG, "Invalid DICE turn extra " + name);
            return null;
        }
    }

    void onDiceVoiceTurn(String utterance, String proposalJson, String speech) {
        if (!mStarted || !canShowPolicyDemo()) return;
        mPendingDiceSpeech = null;
        try {
            if (proposalJson.getBytes(StandardCharsets.UTF_8).length > 4096) return;
            JSONObject drive = new JSONObject(proposalJson);
            boolean contextual = drive.has("chapter");
            DiceChapter chapter = DiceChapter.from(drive.optString("chapter"));
            if (contextual && chapter == null) return;
            if (contextual) drive.remove("chapter");
            PolicyServiceClient.Proposal wire = new PolicyServiceClient.Proposal(
                    contextual ? drive.toString() : proposalJson);
            if (!wire.isForSurface(DiceErrand.SURFACE_ID)) return;
            openDiceDashboard(chapter == null ? wire : chapterProposal(chapter, false),
                    chapter, true, speech);
        } catch (IOException | JSONException invalid) {
            Log.w(TAG, "Invalid DICE voice proposal");
        }
    }

    private boolean openDiceDashboard(@Nullable PolicyServiceClient.Proposal proposal,
            @Nullable DiceChapter chapter, boolean voiceTurn, @Nullable String speech) {
        if (proposal == null || !proposal.isForSurface(DiceErrand.SURFACE_ID)) return false;
        if (mAudio != null) mAudio.quiet();
        mDiceVoiceTurn = voiceTurn;
        mDiceChapterView.reset();
        mDiceChapter = chapter;
        mPendingDiceSpeech = speech;
        if (showingDiceTiles() && mPolicyGate != null) {
            mPolicyGate.replaceProposal(proposal);
            return true;
        }
        if (mPolicyGate != null) mPolicyGate.close();
        mShowingAgent = false;
        mShowingDiceTiles = true;
        dropPendingTurn();
        mCorpusSurfaceId = DiceErrand.SURFACE_ID;
        mAgentBadge = null;
        mSurfaceId = DiceErrand.SURFACE_ID;
        mRowEpoch++;
        setPolicyGate(mPolicyClient, proposal);
        return true;
    }

    @Nullable
    private PolicyServiceClient.Proposal chapterProposal(DiceChapter chapter, boolean local) {
        try {
            return new PolicyServiceClient.Proposal(
                    chapter.compose(local, local && mDiceReservation != null).toString());
        } catch (IOException | JSONException invalid) {
            Log.w(TAG, "Invalid bundled DICE chapter", invalid);
            return null;
        }
    }

    @Nullable
    private PolicyServiceClient.Proposal diceProposal() {
        if (mDice == null) return null;
        try {
            return new PolicyServiceClient.Proposal(mDice.compose().toString());
        } catch (IOException | JSONException invalid) {
            Log.w(TAG, "DICE proposal unavailable", invalid);
            return null;
        }
    }

    /** Switches the rendered surface; {@link #mShowingAgent} says which processor owns it. */
    private void showSurface(@NonNull String surfaceId) {
        stopListening();
        dismissDemoContent();
        hideEndCard();
        mPendingSearchQuery = null;
        if (mToolbar != null) {
            mToolbar.setSearchMode(SearchMode.DISABLED);
        }
        mSurfaceId = surfaceId;
        // A commitment belongs to its journey: entering another one starts clean, while leaving
        // to a surface with none keeps it for the way back.
        HostJourney next = mShowingAgent ? null : HostJourney.forSurface(surfaceId);
        if (next != null && next != mJourney) {
            mOrderPlaced = false;
            mDroveWithOrder = false;
            mArrived = false;
        }
        if (next != null) mJourney = next;
        mActionBinder = binderFor(mRestrictions, this);
        mRowEpoch++;
        refresh();
    }

    // Live-agent lane. Debug builds only: every entry point returns false without the lane.

    private final AgentLane.Listener mAgentListener = new AgentLane.Listener() {
        @Override
        public void onPending(@NonNull AgentProvider provider) {
            mAgentBadge = provider.wireName() + " · …";
            mAgentThinking = true;
            refresh();
        }

        @Override
        public void onSurface(@NonNull String surfaceId, @NonNull AgentProvider provider,
                @NonNull String badge) {
            if (showingPolicyDemo()) return;
            mAgentThinking = false;
            mAgentBadge = badge;
            mShowingAgent = true;
            showSurface(surfaceId);
            Log.i(TAG, "agent surface: " + badge);
        }

        @Override
        public void onAssistantText(@NonNull String text) {
            if (showingPolicyDemo()) return;
            speak(text);
        }

        @Override
        public void onFailure(@NonNull AgentProvider provider,
                @NonNull AgentTransportException failure) {
            mAgentThinking = false;
            mAgentBadge = provider.wireName() + " · failed";
            // Never on screen: the fixture (or the last good surface) stays, and the log says why.
            Log.i(TAG, "agent turn failed: " + failure.getKind() + "; keeping the current surface");
            refresh();
        }
    };

    @VisibleForTesting
    @NonNull
    static String providerLabel(@NonNull AgentProvider provider) {
        switch (provider) {
            case CHATGPT: return "ChatGPT";
            case GEMINI: return "Gemini";
            case GROK: return "Grok";
            case MUSE: return "Muse";
            case CLAUDE:
            default: return "Claude";
        }
    }

    /** Sends one ask through the lane. The reply renders through refresh() like any surface. */
    @VisibleForTesting
    boolean askAgent(@Nullable String text) {
        if (showingPolicyDemo()) return false;
        if (mAgent == null || text == null || text.trim().isEmpty()) return false;
        // Back to the corpus first: the lane is about to replace the surface on screen.
        if (mShowingAgent) selectCase(mCorpusSurfaceId);
        A2uiMessageProcessor.RestrictionReading reading = readerFor(mRestrictions).currentReading();
        // Parked: the cached, cited lane. Moving: the low-latency one, minimal effort.
        CarUxRestrictionsUtil.RestrictionsSnapshot state = mRestrictions.getRestrictionsSnapshot();
        mAgent.selectProfile(isParked(state.getSource(), state.getRestrictions())
                ? art.dart.a2ui.agent.AgentExecutionProfile.QUALITY_CACHED
                : art.dart.a2ui.agent.AgentExecutionProfile.REALTIME_LOW_LATENCY);
        try {
            mAgent.ask(text.trim(), mRestrictions.getDisplayId(), reading);
        } catch (IllegalArgumentException unencodable) {
            // onPending already ran; nothing will answer it.
            dropPendingTurn();
            refresh();
            Toast.makeText(this, "That request cannot be sent", Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    /** The chip's tap. refresh() withholds it unless parked; this refuses a tap that raced that. */
    @VisibleForTesting
    boolean cycleProvider() {
        if (mAgent == null) return false;
        CarUxRestrictionsUtil.RestrictionsSnapshot reading =
                mRestrictions.getRestrictionsSnapshot();
        if (!isParked(reading.getSource(), reading.getRestrictions())) {
            Toast.makeText(this, A2uiActionBinder.REFUSED_NOTE, Toast.LENGTH_LONG).show();
            return false;
        }
        AgentProvider[] all = AgentProvider.values();
        return selectAgentProvider(all[(mAgent.provider().ordinal() + 1) % all.length]);
    }

    /** Switches provider. The session resets the LANE's processor; the corpus is not touched. */
    @VisibleForTesting
    boolean selectAgentProvider(@Nullable AgentProvider provider) {
        if (showingPolicyDemo()) return false;
        if (mAgent == null || provider == null) return false;
        boolean switched = mAgent.provider() != provider;
        boolean reask = mShowingAgent && mAgent.lastAsk() != null;
        if (mShowingAgent) selectCase(mCorpusSurfaceId);
        mAgent.selectProvider(provider);
        // The session drops an in-flight turn only on a real switch; the same provider keeps it.
        if (switched) dropPendingTurn();
        if (mProviderItem != null) {
            mProviderItem.setTitle(providerLabel(provider));
        }
        if (reask) {
            askAgent(mAgent.lastAsk());
        } else {
            refresh();
        }
        return true;
    }

    /** Replaces the lane's gateway transport; the fallback replay wraps it as in production. */
    @VisibleForTesting
    void setAgentTransportForTesting(@NonNull AgentTransport transport) {
        if (mAgent == null) throw new IllegalStateException("no agent lane on this build");
        if (mShowingAgent) selectCase(mCorpusSurfaceId);
        AgentProvider provider = mAgent.provider();
        mAgent.close();
        dropPendingTurn();
        mAgent = new AgentLane(transport, null, getMainExecutor(), mAgentListener);
        mAgent.selectProvider(provider);
        mAgent.processor().setRestrictionReader(readerFor(mRestrictions));
    }

    /** The rows both adapters read. */
    @VisibleForTesting
    @NonNull
    List<CarUiListItem> renderedRowsForTesting() {
        return mItems;
    }

    @VisibleForTesting
    List<String> renderedRowKeysForTesting() {
        return mItemKeys;
    }

    @VisibleForTesting
    @Nullable
    Boolean winterAppliedOptionForTesting() {
        return mWinter == null ? null : mWinter.appliedOption();
    }

    private void conditionsChanged() {
        Toast.makeText(this, "Not available now — conditions changed", Toast.LENGTH_LONG).show();
    }

    private void showDemoConsole() {
        List<String> labels = new ArrayList<>();
        labels.add(mDiagnosticsExpanded ? "Hide technical details" : "Show technical details");
        labels.add("Live restrictions");
        labels.add("DEMO baseline (0x0)");
        labels.add("DEMO no video (0x10)");
        labels.add("DEMO limit content (0x20)");
        labels.add("DEMO no setup (0x40)");
        labels.add("DEMO no voice (0x100)");
        labels.add("DEMO fully restricted (0x1ff)");
        labels.add("Inject voice: buy album");
        labels.add("Inject voice: play");
        labels.add("Choose handoff display…");
        for (UseCaseCorpus.UseCase useCase : UseCaseCorpus.all()) {
            labels.add("Case: " + useCase.getId());
        }
        labels.add("Case: Winter commute");
        new AlertDialogBuilder(this)
                .setTitle("A2UI demo controls")
                .setItems(labels.toArray(new CharSequence[0]), (dialog, which) -> {
                    if (which == 0) {
                        setDiagnosticsExpanded(!mDiagnosticsExpanded);
                        return;
                    }
                    int selection = which - 1;
                    final int[] masks = {-1, 0,
                            A2uiRestrictionPolicy.UX_RESTRICTIONS_NO_VIDEO,
                            A2uiRestrictionPolicy.UX_RESTRICTIONS_LIMIT_CONTENT,
                            A2uiRestrictionPolicy.UX_RESTRICTIONS_NO_SETUP,
                            A2uiRestrictionPolicy.UX_RESTRICTIONS_NO_VOICE_TRANSCRIPTION,
                            A2uiRestrictionPolicy.UX_RESTRICTIONS_FULLY_RESTRICTED};
                    if (selection < masks.length) {
                        sendBroadcast(new Intent(DemoRestrictions.ACTION_SET)
                                .putExtra(DemoRestrictions.EXTRA_ACTIVE, masks[selection]));
                    } else if (selection == 7) {
                        onHeard("buy album");
                    } else if (selection == 8) {
                        onHeard("play");
                    } else if (selection == 9) {
                        showHandoffTargets();
                    } else {
                        int caseIndex = selection - 10;
                        String caseId = caseIndex == UseCaseCorpus.all().size()
                                ? WinterOnboarding.SURFACE_ID
                                : UseCaseCorpus.all().get(caseIndex).getId();
                        sendBroadcast(new Intent(DebugBroadcasts.ACTION_CASE)
                                .putExtra(DebugBroadcasts.EXTRA_CASE_ID, caseId));
                    }
                })
                .show();
    }

    private void showHandoffTargets() {
        if (showingPolicyDemo()) return;
        android.view.Display[] displays = getSystemService(
                android.hardware.display.DisplayManager.class).getDisplays();
        CharSequence[] labels = new CharSequence[displays.length];
        for (int i = 0; i < displays.length; i++) {
            labels[i] = displays[i].getDisplayId() + ": " + displays[i].getName();
        }
        new AlertDialogBuilder(this).setTitle("Handoff destination")
                .setItems(labels, (dialog, which) -> demonstrateHandoff(
                        displays[which].getDisplayId()))
                .show();
    }

    @VisibleForTesting
    static boolean debugBusAllowed(@NonNull ApplicationInfo info, @NonNull String buildType) {
        return (info.flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0
                && !"user".equals(buildType);
    }

    /**
     * Re-projects the current surface for another display via {@link A2uiHandoff}, re-decides its
     * actions there, and logs what changed: a negative {@code net} (components added, which
     * forwarding cannot produce) and {@code redecided} (controls whose permission changed, such as
     * the glanceable "Buy album" Button).
     */
    @VisibleForTesting
    void demonstrateHandoff(int destinationDisplayId) {
        if (showingPolicyDemo()) return;
        // Logged: a handoff that silently lands on its own display looks like one that worked.
        StringBuilder visible = new StringBuilder();
        android.hardware.display.DisplayManager dm =
                getSystemService(android.hardware.display.DisplayManager.class);
        for (android.view.Display d : dm.getDisplays()) {
            visible.append(d.getDisplayId()).append(':').append(d.getName()).append(' ');
        }
        Log.i(TAG, "displays this app can see: " + visible);

        CarUxRestrictionsUtil destination =
                CarUxRestrictionsUtil.getInstanceForDisplay(this, destinationDisplayId);
        if (destination.getDisplayId() != destinationDisplayId) {
            Log.w(TAG, "requested display " + destinationDisplayId + " is not reachable from this "
                    + "app; fell back to " + destination.getDisplayId()
                    + ". The handoff below is therefore display-to-itself.");
        }
        CarUxRestrictionsUtil.RestrictionsSnapshot destSnapshot =
                destination.getRestrictionsSnapshot();
        CarUxRestrictions destReading = destSnapshot.getRestrictions();
        CarUxRestrictionsUtil.RestrictionsSource destSource = destSnapshot.getSource();
        CarUxRestrictionsUtil.RestrictionsSnapshot srcSnapshot =
                mRestrictions.getRestrictionsSnapshot();
        CarUxRestrictions srcReading = srcSnapshot.getRestrictions();
        CarUxRestrictionsUtil.RestrictionsSource srcSource = srcSnapshot.getSource();

        A2uiComponent projected = currentProjection();
        if (projected == null) {
            Log.w(TAG, "nothing to hand off: surface " + mSurfaceId + " does not project");
            return;
        }
        A2uiHandoff.Result r = A2uiHandoff.reproject(projected,
                endpointFor(srcSource, srcReading),
                endpointFor(destSource, destReading));

        StringBuilder redecided = new StringBuilder();
        for (String id : r.redecided()) {
            redecided.append(' ').append(id).append(": ")
                    .append(r.decisionsAtSource().get(id)).append(" -> ")
                    .append(r.decisionsAtDestination().get(id)).append(';');
        }

        Log.i(TAG, "handoff " + mRestrictions.getDisplayId() + " -> "
                + destination.getDisplayId()
                + " destSource=" + destSource
                + " destActive=0x" + Integer.toHexString(destReading.getActiveRestrictions())
                + " net=" + r.netComponentsRemoved()
                + " (negative means the destination shows MORE — only re-projection can)"
                + " redecided=" + r.redecided().size() + " [" + redecided.toString().trim() + "]"
                + " destDecisions=" + r.decisionsAtDestination());

        // Only the destination is passed. The tree, the limits, the binder and the UI context are
        // all derived from it inside, so there is no second argument that could be the source's.
        showOnDestination(destination);

        Toast.makeText(this,
                "Handoff to display " + destination.getDisplayId() + ": net "
                        + r.netComponentsRemoved() + " components, "
                        + r.redecided().size() + " action(s) re-decided",
                Toast.LENGTH_LONG).show();
    }

    /**
     * Draws the handed-off surface on the destination display, with the destination's tree
     * ({@code r.atDestination()}), its draw-time decisions and its touch-time decision
     * ({@code binderFor(destination)}, see {@link A2uiDisplayBinder}). A {@link Presentation}, not a
     * second Activity, so one process keeps one copy of the protocol state.
     */
    private void showOnDestination(@NonNull CarUxRestrictionsUtil destination) {
        dismissHandoffPresentation();
        android.view.Display display = getSystemService(
                android.hardware.display.DisplayManager.class)
                .getDisplay(destination.getDisplayId());
        if (display == null) {
            Log.w(TAG, "destination display " + destination.getDisplayId()
                    + " vanished before it could be drawn to; nothing was rendered there.");
            return;
        }
        mHandoffDestination = destination;

        try {
            Presentation presentation = new Presentation(this, display);

            // car-ui-lib's LayoutInflater factory on the presentation's own inflater: CarUiInstaller
            // installs it only on Activities, and without it the first row bind throws
            // ClassNotFoundException for CarUiTextView. Set only if nothing claimed the slot, as
            // car-ui-lib's own secondary windows do.
            LayoutInflater presentationInflater =
                    LayoutInflater.from(presentation.getContext());
            if (presentationInflater.getFactory2() == null) {
                presentationInflater.setFactory2(new CarUiLayoutInflaterFactory());
            }

            presentation.setContentView(R.layout.a2ui_handoff_presentation);
            ((TextView) presentation.findViewById(R.id.handoff_label)).setText(
                    "handed-off from display " + mRestrictions.getDisplayId()
                            + " — decided by display " + destination.getDisplayId());

            // Created, not inflated: the CarUiRecyclerView tag needs an Activity's inflater factory.
            CarUiRecyclerView list = CarUiRecyclerView.create(presentation.getContext());
            list.setLayoutManager(new LinearLayoutManager(presentation.getContext()));
            mHandoffAdapter = new CarUiListItemAdapter(mHandoffItems);
            list.setAdapter(mHandoffAdapter);
            ((android.widget.FrameLayout) presentation.findViewById(R.id.handoff_list_container))
                    .addView(list.getView());

            // Registered before show(), so a presentation the system rejects or tears down still
            // releases. Identity-checked: dismiss() is async, so a superseded presentation's late
            // callback must not tear down its replacement.
            final Presentation shown = presentation;
            presentation.setOnDismissListener(dialog -> {
                if (shown != mHandoffPresentation) {
                    Log.i(TAG, "ignoring dismissal of a superseded handoff presentation");
                    return;
                }
                Log.i(TAG, "handoff presentation dismissed; releasing the destination listener");
                releaseHandoffState();
            });
            presentation.show();
            mHandoffPresentation = presentation;
            // The Presentation's own Context, so the destination's dialogs and toasts land there.
            refreshHandoff(presentation.getContext());
            registerHandoffListener(presentation.getContext());
            Log.i(TAG, "rendered " + mHandoffItems.size() + " row(s) on display "
                    + destination.getDisplayId() + ", bound to that display's restrictions");
            return;
        } catch (android.view.WindowManager.InvalidDisplayException e) {
            // Loud: a handoff that renders nowhere looks like one that worked. The display exists;
            // it refuses app windows.
            boolean presentable = false;
            for (android.view.Display d : getSystemService(
                    android.hardware.display.DisplayManager.class)
                    .getDisplays(android.hardware.display.DisplayManager
                            .DISPLAY_CATEGORY_PRESENTATION)) {
                presentable |= d.getDisplayId() == destination.getDisplayId();
            }
            // Decided and reported anyway, so the enforcement evidence survives an AVD that refuses
            // the window; the listener is registered here too so the refresh stays observable.
            refreshHandoff(this);
            registerHandoffListener(this);
            Log.w(TAG, "could not present on display " + destination.getDisplayId()
                    + " (presentation-capable=" + presentable + "). The surface was decided FOR"
                    + " that display — see the enforcement line above — but is not DRAWN there.", e);
        }
    }

    /**
     * Re-runs the destination's whole pipeline against its current reading: at handoff and on
     * every destination restriction change, like display 0's {@code refresh()}, so the surface is
     * never frozen at transfer time.
     */
    private void refreshHandoff(@NonNull Context uiContext) {
        CarUxRestrictionsUtil destination = mHandoffDestination;
        if (destination == null) {
            return;
        }
        DisplayScope scope = scopeFor(destination);
        Rendered rendered = renderFor(currentProjection(), scope, surfaceProcessor(), mSurfaceId,
                outcomeOn(destination, uiContext));

        mHandoffItems.clear();
        mHandoffItems.addAll(rendered.mRows);
        if (mHandoffAdapter != null) {
            mHandoffAdapter.notifyDataSetChanged();
        }
        logEnforcement(destination, rendered.mTree, rendered.mRows);
    }

    /**
     * Pushes a DEMO reading onto the destination display's own util, so its refresh can be watched
     * without claiming the reading came from car service.
     */
    @VisibleForTesting
    void overrideDestination(int active) {
        CarUxRestrictionsUtil destination = mHandoffDestination;
        if (destination == null) {
            Log.w(TAG, "destActive given but no handoff destination is set; ignored");
            return;
        }

        if (active < 0) {
            CarUxRestrictions saved = sGenuineDestinationRestrictions.get(
                    destination.getDisplayId());
            if (saved != null) {
                destination.setUxRestrictions(saved);
                sGenuineDestinationRestrictions.remove(destination.getDisplayId());
                Log.i(TAG, "destination override cleared; restored the last genuine reading for "
                        + "display " + destination.getDisplayId());
            } else {
                Log.i(TAG, "destination override cleared; no genuine reading had been captured"
                        + " for display " + destination.getDisplayId());
            }
            return;
        }

        // Captured once, before the first injection, so clearing DEMO restores an honest pair.
        if (sGenuineDestinationRestrictions.get(destination.getDisplayId()) == null
                && destination.getRestrictionsSource()
                        == CarUxRestrictionsUtil.RestrictionsSource.DELIVERED) {
            sGenuineDestinationRestrictions.put(
                    destination.getDisplayId(), destination.getCurrentRestrictions());
        }
        Log.i(TAG, "pushing SYNTHETIC active=0x" + Integer.toHexString(active) + " onto display "
                + destination.getDisplayId() + "; the enforcement line below is the REFRESH."
                + " Clear it with --ei art.dart.a2ui.carui.extra.DEST_ACTIVE -1.");
        destination.setDemoUxRestrictions(new CarUxRestrictions.Builder(
                active != A2uiRestrictionPolicy.UX_RESTRICTIONS_BASELINE, active, 0)
                .setMaxCumulativeContentItems(3)
                .build());
    }

    /** Watches the destination's own per-display restrictions while its surface is up. */
    private void registerHandoffListener(@NonNull Context uiContext) {
        unregisterHandoffListener();
        CarUxRestrictionsUtil destination = mHandoffDestination;
        if (destination == null) {
            return;
        }
        mHandoffUxrListener = ignored -> runOnMain(() -> refreshHandoff(uiContext));
        destination.register(mHandoffUxrListener);
        Log.i(TAG, "watching display " + destination.getDisplayId()
                + " for restriction changes while its surface is handed over");
    }

    private void unregisterHandoffListener() {
        if (mHandoffUxrListener != null && mHandoffDestination != null) {
            mHandoffDestination.unregister(mHandoffUxrListener);
        }
        mHandoffUxrListener = null;
    }

    /**
     * Reports what the destination's binder did to the rows (a null click listener means
     * withheld), not what the decision map said. Useful even when the Presentation cannot be
     * shown.
     */
    private void logEnforcement(@NonNull CarUxRestrictionsUtil destination,
            @Nullable A2uiComponent atDestination, @NonNull List<CarUiListItem> rows) {
        // Paired with their components: "no listener" is enforcement only for a control that had
        // an action. renderableRows() is the list render() walked, so the pairing cannot drift.
        List<A2uiComponent> components = CarUiRenderer.renderableRows(atDestination);
        StringBuilder offered = new StringBuilder();
        StringBuilder refused = new StringBuilder();
        StringBuilder inert = new StringBuilder();
        int paired = Math.min(components.size(), rows.size());
        for (int i = 0; i < paired; i++) {
            if (!(rows.get(i) instanceof CarUiContentListItem)) {
                continue;
            }
            CarUiContentListItem item = (CarUiContentListItem) rows.get(i);
            A2uiComponent component = components.get(i);
            CharSequence title = item.getTitle() == null ? "?" : item.getTitle().getPreferredText();
            StringBuilder bucket = !component.isInteractive() ? inert
                    : item.getOnClickListener() == null ? refused : offered;
            bucket.append(" \"").append(title).append('"');
        }
        Log.i(TAG, "enforcement on display " + destination.getDisplayId()
                + ": REFUSED (interactive, listener withheld) [" + refused.toString().trim()
                + " ]  offered [" + offered.toString().trim()
                + " ]  inert, no action [" + inert.toString().trim() + " ]"
                + (components.size() == rows.size() ? ""
                        : "  WARNING: " + components.size() + " components vs " + rows.size()
                                + " rows — the pairing above is truncated and unreliable"));
    }

    private void dismissHandoffPresentation() {
        Presentation presentation = mHandoffPresentation;
        if (presentation != null) {
            // Triggers the dismiss listener below, which does the releasing. Called anyway
            // afterwards, because the presentation may never have been shown at all.
            presentation.dismiss();
        }
        releaseHandoffState();
    }

    /**
     * Drops everything the handoff holds. Idempotent; also reached when the system dismisses the
     * Presentation. Unregister before clearing {@code mHandoffDestination}, which the unregister
     * needs.
     */
    private void releaseHandoffState() {
        unregisterHandoffListener();
        mHandoffPresentation = null;
        mHandoffDestination = null;
        mHandoffAdapter = null;
        mHandoffItems.clear();
        // sGenuineDestinationRestrictions is deliberately not cleared (see its declaration).
    }
}
