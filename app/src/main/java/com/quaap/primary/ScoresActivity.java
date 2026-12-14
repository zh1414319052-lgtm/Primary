package com.quaap.primary;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (card UI, localized display names, null safety, empty state).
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

import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.base.data.Subjects;
import com.quaap.primary.base.data.UserData;

import java.util.List;
import java.util.Map;

public class ScoresActivity extends CommonBaseActivity {

    private AppData mAppdata;
    private Subjects subjects;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_scores);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setupToolbarAndInsets(findViewById(R.id.activity_scores), toolbar, true);

        subjects = Subjects.getInstance(this);
        mAppdata = AppData.getAppData(this);
        mAppdata.ensureDefaultUser();

        populateScores();
    }

    private void populateScores() {
        LinearLayout list = findViewById(R.id.scores_list);
        list.removeAllViews();

        List<String> users = mAppdata.listUsers();
        boolean anyRecord = false;

        for (String username : users) {
            UserData user = mAppdata.getUser(username);
            if (user == null) continue;
            if (!user.getSubjectsStarted().isEmpty() || user.getTotalPoints() > 0) {
                anyRecord = true;
            }
            showUserData(list, user);
        }

        if (!anyRecord) {
            TextView empty = new TextView(this);
            empty.setText(R.string.scores_empty);
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            empty.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            empty.setBackgroundResource(R.drawable.bg_card_alt);
            int p = dp(16);
            empty.setPadding(p, p, p, p);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = dp(14);
            empty.setLayoutParams(lp);
            list.addView(empty, 0);
        }
    }

    private void showUserData(ViewGroup list, UserData user) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int pad = dp(16);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(14);
        card.setLayoutParams(cardLp);

        // User header row
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView uname = new TextView(this);
        uname.setText(user.getAvatar() + "  " + AppData.getDisplayName(this, user.getUsername()));
        uname.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        uname.setTypeface(null, Typeface.BOLD);
        uname.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        LinearLayout.LayoutParams nameLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        uname.setLayoutParams(nameLp);
        header.addView(uname);

        TextView totalBadge = new TextView(this);
        totalBadge.setText(getString(R.string.scores_user_total, user.getTotalPoints()));
        totalBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        totalBadge.setTypeface(null, Typeface.BOLD);
        totalBadge.setTextColor(ContextCompat.getColor(this, R.color.colorPrimary));
        totalBadge.setBackgroundResource(R.drawable.bg_card_alt);
        totalBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
        header.addView(totalBadge);

        card.addView(header);

        List<String> started = user.getSubjectsStarted();
        if (started.isEmpty()) {
            TextView none = new TextView(this);
            none.setText(R.string.scores_no_subjects);
            none.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            none.setTextColor(ContextCompat.getColor(this, R.color.text_muted));
            none.setPadding(0, dp(10), 0, 0);
            card.addView(none);
        } else {
            for (String sub : started) {
                UserData.Subject subject = user.getSubjectForUser(sub);
                Subjects.Desc desc = subjects.get(sub);
                String subjectTitle = desc != null
                        ? (sub + " · " + desc.getName(this))
                        : sub;

                View divider = new View(this);
                divider.setBackgroundColor(ContextCompat.getColor(this, R.color.stroke_subtle));
                LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
                divLp.topMargin = dp(10);
                divLp.bottomMargin = dp(8);
                divider.setLayoutParams(divLp);
                card.addView(divider);

                card.addView(makeKeyValueRow(subjectTitle, getString(R.string.scores_points_unit, subject.getTotalPoints()), true, 0));

                Map<String, Integer> thist = subject.getTodayPointHistory();
                for (String day : AppData.sort(thist.keySet())) {
                    Integer pts = thist.get(day);
                    card.addView(makeKeyValueRow(day, getString(R.string.scores_points_unit, pts != null ? pts : 0), false, dp(12)));
                }
            }
        }

        list.addView(card);
    }

    private LinearLayout makeKeyValueRow(String leftText, String rightText, boolean bold, int startIndent) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(startIndent, dp(3), 0, dp(3));

        TextView left = new TextView(this);
        left.setText(leftText);
        left.setTextSize(TypedValue.COMPLEX_UNIT_SP, bold ? 14 : 13);
        left.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        left.setTextColor(ContextCompat.getColor(this, bold ? R.color.text_primary : R.color.text_secondary));
        left.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(left);

        TextView right = new TextView(this);
        right.setText(rightText);
        right.setTextSize(TypedValue.COMPLEX_UNIT_SP, bold ? 14 : 13);
        right.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        right.setTextColor(ContextCompat.getColor(this, bold ? R.color.status_correct : R.color.text_secondary));
        row.addView(right);

        return row;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
