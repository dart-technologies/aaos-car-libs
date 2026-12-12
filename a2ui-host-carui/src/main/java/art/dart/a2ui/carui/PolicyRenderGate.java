/*
 * Copyright (C) 2026 Dart Technologies
 * Licensed under the Apache License, Version 2.0.
 */
package art.dart.a2ui.carui;

import android.os.Handler;
import android.os.SystemClock;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;

final class PolicyRenderGate implements AutoCloseable {
    static final long REFRESH_MS = 250;
    static final long LEASE_MS = 750;

    private final PolicyServiceClient mClient;
    private PolicyServiceClient.Proposal mProposal;
    private final Handler mMain;
    private final Runnable mRender;
    private final Runnable mOnAdmissionFailure;
    private final ExecutorService mWorker = Executors.newSingleThreadExecutor();
    private final Runnable mRefresh = this::requestAdmission;
    private final Runnable mExpire = this::expire;

    private boolean mStarted;
    private boolean mLost;
    private long mGeneration;
    private long mExpires;
    private PolicyServiceClient.Admission mAdmission;
    private Future<?> mRefreshWork;
    private Future<?> mActionWork;

    PolicyRenderGate(PolicyServiceClient client, PolicyServiceClient.Proposal proposal,
            Handler main, Runnable render, Runnable onAdmissionFailure) {
        mClient = client;
        mProposal = proposal;
        mMain = main;
        mRender = render;
        mOnAdmissionFailure = onAdmissionFailure;
    }

    void start() {
        mStarted = true;
        restart();
    }

    void restart() {
        reset();
        if (mStarted) requestAdmission();
    }

    private void expire() {
        mLost = true;
        restart();
    }

    void replaceProposal(@Nullable PolicyServiceClient.Proposal proposal) {
        mProposal = proposal;
        restart();
    }

    void stop() {
        mStarted = false;
        reset();
    }

    private void reset() {
        ++mGeneration;
        mMain.removeCallbacks(mExpire);
        mMain.removeCallbacks(mRefresh);
        if (mRefreshWork != null) mRefreshWork.cancel(true);
        if (mActionWork != null) mActionWork.cancel(true);
        mRefreshWork = null;
        mActionWork = null;
        mAdmission = null;
        mExpires = 0;
        mRender.run();
    }

    private void requestAdmission() {
        PolicyServiceClient.Proposal proposal = mProposal;
        if (proposal == null) return;
        long generation = mGeneration;
        mRefreshWork = mWorker.submit(() -> {
            PolicyServiceClient.Admission admission;
            try {
                admission = mClient.admit(proposal);
            } catch (IOException failed) {
                admission = null;
            }
            PolicyServiceClient.Admission result = admission;
            long expires = SystemClock.elapsedRealtime() + LEASE_MS;
            mMain.post(() -> complete(generation, result, expires));
        });
    }

    private void complete(long generation, PolicyServiceClient.Admission result, long expires) {
        if (generation != mGeneration) return;
        mRefreshWork = null;
        long now = SystemClock.elapsedRealtime();
        if (result == null || now >= expires) {
            mLost = true;
            mOnAdmissionFailure.run();
            reset();
        } else {
            mLost = false;
            boolean changed = current() == null || !mAdmission.sameContent(result);
            if (changed) reset();
            mAdmission = result;
            mExpires = expires;
            mMain.removeCallbacks(mExpire);
            mMain.postDelayed(mExpire, expires - now);
            if (changed) {
                mRender.run();
                if (current() != result) return;
            }
        }
        mMain.postDelayed(mRefresh, REFRESH_MS);
    }

    PolicyServiceClient.Admission current() {
        return mStarted && SystemClock.elapsedRealtime() < mExpires ? mAdmission : null;
    }

    /** No admission yet, but one is in flight and the service has not failed or stalled. */
    boolean pending() {
        return mStarted && mProposal != null && !mLost && current() == null;
    }

    long generation() {
        return mGeneration;
    }

    void authorize(long generation, String action, Consumer<PolicyServiceClient.Verdict> callback) {
        if (generation != mGeneration || current() == null || mActionWork != null) return;
        mActionWork = mWorker.submit(() -> {
            PolicyServiceClient.Verdict verdict;
            try {
                verdict = mClient.invoke(action);
            } catch (IOException failed) {
                verdict = null;
            }
            PolicyServiceClient.Verdict result = verdict;
            long completed = SystemClock.elapsedRealtime();
            mMain.post(() -> {
                if (generation != mGeneration) return;
                mActionWork = null;
                PolicyServiceClient.Admission admission = current();
                if (result == null || admission == null
                        || !admission.mReading.equals(result.reading())
                        || SystemClock.elapsedRealtime() - completed >= REFRESH_MS) {
                    restart();
                    return;
                }
                callback.accept(result);
            });
        });
    }

    @Override
    public void close() {
        stop();
        mWorker.shutdownNow();
    }
}
