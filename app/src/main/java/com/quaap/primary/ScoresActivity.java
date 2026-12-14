package com.quaap.primary;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (7-day activity/accuracy chart, weakness & speed insights, mistake review shortcut, card UI).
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

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.component.TactileMotion;
import com.quaap.primary.base.component.WeeklyTrendChartView;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.base.data.DailyGoalManager;
import com.quaap.primary.base.data.MistakeBook;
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

        setupTactileTopBar(findViewById(R.id.activity_scores), getString(R.string.all_scores), true);

        subjects = Subjects.getInstance(this);
        mAppdata = AppData.getAppData(this);
        mAppdata.ensureDefaultUser();

        String activeUser = mAppdata.getLastSelectedUser(AppData.DEFAULT_USER_KEY);
        UserData activeObj = mAppdata.getUser(activeUser);
        TextView rightPill = findViewById(R.id.topbar_right_pill);
        if (rightPill != null && activeObj != null) {
            rightPill.setVisibility(View.VISIBLE);
            rightPill.setText(AppData.getDisplayName(this, activeUser) + " " + activeObj.getAvatar());
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        populateScores();
    }

    private void populateScores() {
        LinearLayout list = findViewById(R.id.scores_list);
        list.removeAllViews();

        String activeUser = mAppdata.getLastSelectedUser(AppData.DEFAULT_USER_KEY);
        addTrendAndInsightsCards(list, activeUser);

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
            list.addView(empty);
        }
    }

    private void addTrendAndInsightsCards(ViewGroup list, final String username) {
        DailyGoalManager goalMgr = new DailyGoalManager(this, username);
        MistakeBook mistakeBook = new MistakeBook(this, username);
        String dispName = AppData.getDisplayName(this, username);

        // 1. 7-Day Activity Chart Card
        LinearLayout chartCard = makeCard();
        TextView chartTitle = new TextView(this);
        chartTitle.setText(getString(R.string.scores_chart_title) + " · " + dispName);
        chartTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        chartTitle.setTypeface(null, Typeface.BOLD);
        chartTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        chartCard.addView(chartTitle);

        TextView chartSub = new TextView(this);
        chartSub.setText(R.string.scores_chart_subtitle);
        chartSub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        chartSub.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
        chartSub.setPadding(0, dp(2), 0, dp(8));
        chartCard.addView(chartSub);

        WeeklyTrendChartView chart = new WeeklyTrendChartView(this);
        chart.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(156)));
        chart.setStats(goalMgr.getLast7Days());
        chartCard.addView(chart);
        list.addView(chartCard);

        // 2. Insights & Weakness Card
        LinearLayout insightCard = makeCard();
        TextView insTitle = new TextView(this);
        insTitle.setText(R.string.scores_insights_title);
        insTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        insTitle.setTypeface(null, Typeface.BOLD);
        insTitle.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        insightCard.addView(insTitle);

        List<DailyGoalManager.SubjectInsight> insights = goalMgr.getSubjectInsights();
        int mistakeCount = mistakeBook.getCount();
        float avgSec = goalMgr.getOverallAvgSeconds();

        if (insights.isEmpty() && mistakeCount == 0) {
            TextView none = new TextView(this);
            none.setText(R.string.scores_no_insights);
            none.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            none.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            none.setPadding(0, dp(8), 0, 0);
            insightCard.addView(none);
        } else {
            DailyGoalManager.SubjectInsight weakest = null;
            DailyGoalManager.SubjectInsight strongest = null;
            for (DailyGoalManager.SubjectInsight ins : insights) {
                if (weakest == null || ins.accuracyPercent < weakest.accuracyPercent) {
                    weakest = ins;
                }
                if (strongest == null || ins.accuracyPercent > strongest.accuracyPercent) {
                    strongest = ins;
                }
            }
            if (weakest != null) {
                insightCard.addView(makeInsightLine(
                        getString(R.string.scores_weak_area, resolveSubName(weakest.subjectCode), weakest.accuracyPercent),
                        R.color.status_wrong, R.drawable.bg_status_pill_wrong));
            }
            if (strongest != null && (weakest == null || !strongest.subjectCode.equals(weakest.subjectCode))) {
                insightCard.addView(makeInsightLine(
                        getString(R.string.scores_strong_area, resolveSubName(strongest.subjectCode), strongest.accuracyPercent),
                        R.color.status_correct, R.drawable.bg_status_pill_correct));
            }
            if (avgSec > 0f) {
                TextView speed = new TextView(this);
                speed.setText(getString(R.string.scores_avg_speed, avgSec));
                speed.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
                speed.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
                speed.setPadding(0, dp(8), 0, 0);
                insightCard.addView(speed);
            }
            if (mistakeCount > 0) {
                Button reviewBtn = new Button(this);
                reviewBtn.setText(getString(R.string.scores_open_mistakes, mistakeCount));
                reviewBtn.setAllCaps(false);
                reviewBtn.setTypeface(null, Typeface.BOLD);
                reviewBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f);
                reviewBtn.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
                reviewBtn.setBackgroundResource(R.drawable.bg_btn_tactile_coral);
                reviewBtn.setStateListAnimator(null);
                reviewBtn.setMinHeight(dp(50));
                reviewBtn.setPadding(dp(16), dp(10), dp(16), dp(14));
                TactileMotion.attachPressFeedback(reviewBtn);
                LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                blp.topMargin = dp(12);
                reviewBtn.setLayoutParams(blp);
                reviewBtn.setOnClickListener(v -> {
                    Intent i = new Intent(this, MistakeNotebookActivity.class);
                    i.putExtra(MainActivity.USERNAME, username);
                    startActivity(i);
                });
                insightCard.addView(reviewBtn);
            }
        }
        list.addView(insightCard);
    }

    private String resolveSubName(String code) {
        Subjects.Desc desc = subjects.get(code);
        if (desc != null) return code + " " + desc.getName(this);
        if ("CUSTOM".equals(code)) return getString(R.string.tool_custom);
        if ("SPRINT".equals(code)) return getString(R.string.tool_sprint);
        return code;
    }

    private TextView makeInsightLine(String text, int colorRes, int bgRes) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setTextColor(ContextCompat.getColor(this, colorRes));
        tv.setBackgroundResource(bgRes);
        tv.setPadding(dp(12), dp(7), dp(12), dp(7));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(8);
        tv.setLayoutParams(lp);
        return tv;
    }

    private LinearLayout makeCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundResource(R.drawable.bg_card);
        int pad = dp(16);
        card.setPadding(pad, dp(14), pad, dp(18));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.bottomMargin = dp(14);
        card.setLayoutParams(cardLp);
        return card;
    }

    private void showUserData(ViewGroup list, UserData user) {
        LinearLayout card = makeCard();

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView uname = new TextView(this);
        uname.setText(user.getAvatar() + "  " + AppData.getDisplayName(this, user.getUsername()));
        uname.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        uname.setTypeface(null, Typeface.BOLD);
        uname.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        uname.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(uname);

        TextView totalBadge = new TextView(this);
        totalBadge.setText(getString(R.string.scores_user_total, user.getTotalPoints()));
        totalBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        totalBadge.setTypeface(null, Typeface.BOLD);
        totalBadge.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
        totalBadge.setBackgroundResource(R.drawable.bg_pill_solid_blue);
        totalBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
        header.addView(totalBadge);

        if (user.getTodayPoints() > 0) {
            TextView todayBadge = new TextView(this);
            todayBadge.setText(getString(R.string.scores_user_today, user.getTodayPoints()));
            todayBadge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
            todayBadge.setTypeface(null, Typeface.BOLD);
            todayBadge.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
            todayBadge.setBackgroundResource(R.drawable.bg_pill_orange_3d);
            todayBadge.setPadding(dp(9), dp(3), dp(9), dp(5));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tlp.setMarginStart(dp(6));
            todayBadge.setLayoutParams(tlp);
            header.addView(todayBadge);
        }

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
