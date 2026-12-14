package com.quaap.primary.base;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import androidx.core.content.ContextCompat;

import com.quaap.primary.MainActivity;
import com.quaap.primary.R;
import com.quaap.primary.base.component.TactileMotion;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.base.data.DailyGoalManager;
import com.quaap.primary.base.data.Subjects;
import com.quaap.primary.base.data.UserData;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (null guards, rich level cards, progress bar, accessible lock/done states).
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
public class SubjectMenuActivity extends CommonBaseActivity implements View.OnClickListener {

    private UserData mUserData;
    private UserData.Subject mSubjectData;
    private Subjects.Desc mSubject;
    private String mSubjectCode;
    private String username;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (savedInstanceState == null) {
            Intent intent = getIntent();
            mSubjectCode = intent.getStringExtra(MainActivity.SUBJECTCODE);
            username = intent.getStringExtra(MainActivity.USERNAME);
        } else {
            mSubjectCode = savedInstanceState.getString("mSubjectCode", mSubjectCode);
            username = savedInstanceState.getString("username", username);
        }

        if (mSubjectCode == null || username == null) {
            SharedPreferences state = getSharedPreferences(this.getClass().getName(), MODE_PRIVATE);
            mSubjectCode = state.getString("mSubjectCode", mSubjectCode);
            username = state.getString("username", username);
        }

        Subjects subjects = Subjects.getInstance(this);
        mSubject = mSubjectCode != null ? subjects.get(mSubjectCode) : null;
        if (mSubject == null || username == null) {
            finish();
            return;
        }

        mUserData = AppData.getAppData(this).getUser(username);
        if (mUserData == null) {
            finish();
            return;
        }
        mSubjectData = mUserData.getSubjectForUser(mSubjectCode);

        setContentView(R.layout.activity_subject_menu);

        setupTactileTopBar(findViewById(R.id.subject_menu_root), mSubject.getName(this), true);
        TextView rightPill = findViewById(R.id.topbar_right_pill);
        if (rightPill != null) {
            rightPill.setVisibility(View.VISIBLE);
            rightPill.setText(mSubject.getCode());
        }

        TextView descView = findViewById(R.id.subject_menu_desc);
        descView.setText(mSubject.getDesc(this));

        Button resumeButton = findViewById(R.id.resume_button);
        resumeButton.setTag(-1);
        TactileMotion.attachPressFeedback(resumeButton);
        resumeButton.setOnClickListener(this);

        Button clearButton = findViewById(R.id.clear_button);
        TactileMotion.attachPressFeedback(clearButton);
        clearButton.setOnClickListener(view -> showTactileDialog(new AlertDialog.Builder(SubjectMenuActivity.this)
                .setTitle(R.string.clear_progress)
                .setMessage(R.string.sure_clear_progress)
                .setPositiveButton(R.string.clear, (dialog, which) -> clearProgress())
                .setNegativeButton(R.string.cancel, null)));
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putString("mSubjectCode", mSubjectCode);
        outState.putString("username", username);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mSubject == null || mSubjectData == null) {
            return;
        }
        showHideGip();
        showLevelButtons();
    }

    @Override
    protected void onPause() {
        if (mSubjectCode != null && username != null) {
            SharedPreferences state = getSharedPreferences(this.getClass().getName(), MODE_PRIVATE);
            state.edit()
                    .putString("mSubjectCode", mSubjectCode)
                    .putString("username", username)
                    .apply();
        }
        super.onPause();
    }

    private void showLevelButtons() {
        int highest = mSubjectData.getHighestLevelNum();
        boolean allCompleted = mSubjectData.getSubjectCompleted();
        boolean unlockAll = DailyGoalManager.isUnlockAllEnabled(this);

        LinearLayout buttonLayout = findViewById(R.id.button_layout);
        buttonLayout.removeAllViews();

        LayoutInflater inflater = LayoutInflater.from(this);
        for (Level level : mSubject.getLevels()) {
            View row = inflater.inflate(R.layout.item_level_row, buttonLayout, false);
            int zeroIdx = level.getLevelNum() - 1;
            boolean unlocked = unlockAll || zeroIdx <= highest;
            boolean cleared = allCompleted || zeroIdx < highest;

            TextView badge = row.findViewById(R.id.level_num_badge);
            TextView desc = row.findViewById(R.id.level_desc_text);
            TextView meta = row.findViewById(R.id.level_meta_text);
            ImageView icon = row.findViewById(R.id.level_status_icon);

            badge.setText(getString(R.string.level, level.getLevelNum()));
            desc.setText(level.getDescription(this));

            String modeStr = (level instanceof StdLevel)
                    ? ((StdLevel) level).getInputModeString(this)
                    : "";
            String roundsStr = getString(R.string.level_rounds, level.getRounds());
            String stateStr = cleared ? getString(R.string.level_done_tag)
                    : (unlocked ? getString(R.string.level_current_tag) : getString(R.string.level_locked));

            StringBuilder metaText = new StringBuilder();
            metaText.append(roundsStr);
            if (!modeStr.isEmpty()) {
                metaText.append(" · ").append(modeStr);
            }
            metaText.append(" · ").append(stateStr);
            meta.setText(metaText.toString());

            row.setEnabled(unlocked);
            row.setClickable(unlocked);
            row.setAlpha(unlocked ? 1.0f : 0.48f);

            if (cleared) {
                icon.setImageResource(R.drawable.ic_check_circle);
                badge.setBackgroundResource(R.drawable.bg_pill_solid_green);
                badge.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
                row.setBackgroundResource(R.drawable.bg_card_done);
            } else if (unlocked) {
                icon.setImageResource(R.drawable.ic_play);
                badge.setBackgroundResource(R.drawable.bg_pill_solid_blue);
                badge.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
                row.setBackgroundResource(R.drawable.bg_card_selected);
            } else {
                icon.setImageResource(R.drawable.ic_lock);
                badge.setBackgroundResource(R.drawable.bg_card_alt);
                badge.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                row.setBackgroundResource(R.drawable.bg_card);
            }

            row.setTag(zeroIdx);
            if (unlocked) {
                TactileMotion.attachPressFeedback(row);
                row.setOnClickListener(this);
            }
            buttonLayout.addView(row);
        }
    }

    private void clearProgress() {
        mSubjectData.clearProgress();
        showHideGip();
        showLevelButtons();
    }

    private void showHideGip() {
        LinearLayout gipLayout = findViewById(R.id.gip_layout);
        TextView scoreOverview = findViewById(R.id.score_overview);
        ProgressBar progressBar = findViewById(R.id.subject_progress_bar);

        int totalLevels = mSubject.getLevels().length;
        progressBar.setMax(totalLevels);

        if (mSubjectData.getLevelNum() == -1) {
            gipLayout.setVisibility(View.GONE);
            scoreOverview.setText(R.string.score_overview_ready);
            progressBar.setProgress(0);
        } else {
            gipLayout.setVisibility(View.VISIBLE);
            int correct = mSubjectData.getTotalCorrect();
            int incorrect = mSubjectData.getTotalIncorrect();

            int highest = Math.min(mSubjectData.getHighestLevelNum() + 1, totalLevels);
            int clearedCount = mSubjectData.getSubjectCompleted() ? totalLevels : mSubjectData.getHighestLevelNum();
            TactileMotion.animateProgress(progressBar, Math.min(clearedCount, totalLevels));

            int tscore = mSubjectData.getTotalPoints();
            if (correct + incorrect > 0) {
                scoreOverview.setText(getString(R.string.score_overview, highest, correct, (correct + incorrect), tscore, totalLevels));
            } else {
                scoreOverview.setText(R.string.score_overview_ready);
            }
        }
    }

    @Override
    public void onClick(View view) {
        Object tag = view.getTag();
        if (!(tag instanceof Integer)) {
            return;
        }
        int levelIdx = (Integer) tag;
        Intent intent = new Intent(this, mSubject.getActivityclass());
        if (levelIdx != -1) {
            intent.putExtra(SubjectBaseActivity.START_AT_ZERO, true);
            intent.putExtra(SubjectBaseActivity.LEVELNUM, levelIdx);
        }
        intent.putExtra(MainActivity.USERNAME, username);
        intent.putExtra(MainActivity.SUBJECTCODE, mSubjectCode);
        startActivity(intent);
    }
}
