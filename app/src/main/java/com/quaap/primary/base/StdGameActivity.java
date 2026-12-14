package com.quaap.primary.base;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;

import com.quaap.primary.R;
import com.quaap.primary.base.component.InputMode;
import com.quaap.primary.base.component.Keyboard;

import java.util.Timer;
import java.util.TimerTask;

/**
 * Created by tom on 12/28/16.
 * <p>
 * Copyright (C) 2016  tom
 * Modified 2026 for Haoke Community Edition (safe timer cleanup & responsive top-HUD layout).
 * <p>
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 3 of the License, or
 * (at your option) any later version.
 * <p>
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 */
public abstract class StdGameActivity extends SubjectBaseActivity {

    private final int mProblemView;

    private volatile Timer timer;
    private volatile TimerTask hinttask;

    private volatile boolean showHint = false;
    private volatile int hintTick;

    private static final int BASE_HINT_TIME = 20000;
    private static final int BASE_HINT_REPEAT_TIME = 3000;

    public StdGameActivity(int problemView) {
        super(R.layout.std_game_layout);
        mProblemView = problemView;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ViewGroup probarea = findViewById(R.id.problem_area);
        if (probarea != null) {
            LayoutInflater.from(this).inflate(mProblemView, probarea);
        }
    }

    @Override
    protected void onPause() {
        cancelHint();
        if (timer != null) {
            timer.cancel();
            timer.purge();
            timer = null;
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        timer = new Timer();
        super.onResume();
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            if (isLandscape()) {
                actionBar.hide();
            } else {
                actionBar.show();
            }
        }
    }

    @Override
    protected void onSetStatus(String text) {
        final TextView status = findViewById(R.id.txtstatus);
        if (status != null) {
            status.setText(text);
        }
    }

    @Override
    protected void onShowLevel() {
        if (((StdLevel) getLevel()).getInputMode() == InputMode.Buttons) {
            showHint = false;
        } else {
            showHint = true;
        }
        Keyboard.hideKeys(getKeysArea());
    }

    @Override
    protected void onBeforeShowProb() {
        View problemArea = findViewById(R.id.problem_area);
        if (problemArea != null) problemArea.setVisibility(View.INVISIBLE);
        View answerArea = findViewById(R.id.answer_area);
        if (answerArea != null) answerArea.setVisibility(View.INVISIBLE);
    }

    @Override
    protected void onAfterShowProb() {
        View problemArea = findViewById(R.id.problem_area);
        if (problemArea != null) problemArea.setVisibility(View.VISIBLE);
        View answerArea = findViewById(R.id.answer_area);
        if (answerArea != null) answerArea.setVisibility(View.VISIBLE);
    }

    @Override
    protected void answerDone(boolean isright, String problem, String answer, String useranswer) {
        if (isright) cancelHint();
        super.answerDone(isright, problem, answer, useranswer);
    }

    protected ViewGroup getKeysArea() {
        return findViewById(R.id.keypad_area);
    }

    protected GridLayout getAnswerArea() {
        return findViewById(R.id.answer_area);
    }

    protected void startHint(int difficultyFactor) {
        startHint(BASE_HINT_TIME + 1000 * difficultyFactor, BASE_HINT_REPEAT_TIME + 250 * difficultyFactor);
    }

    private void startHint(int firstHintDelayMillis, int repeatHintDelaysMillis) {
        cancelHint();
        if (showHint) {
            hintTick = 0;
            hinttask = new TimerTask() {
                @Override
                public void run() {
                    handler.post(() -> {
                        if (!isActivityActive()) return;
                        onPerformHint(hintTick++);
                    });
                }
            };
            Timer activeTimer = timer;
            if (activeTimer != null) {
                try {
                    activeTimer.scheduleAtFixedRate(hinttask, firstHintDelayMillis, repeatHintDelaysMillis);
                } catch (IllegalStateException ignored) {
                }
            }
        }
    }

    protected int getHintTicks() {
        return hintTick;
    }

    protected void onPerformHint(int hintTick) {
        if (hintTick == 0 && getSoundEffects() != null) {
            getSoundEffects().playHighClick();
        }
    }

    protected void cancelHint() {
        if (hinttask != null) {
            hinttask.cancel();
            hinttask = null;
        }
    }
}
