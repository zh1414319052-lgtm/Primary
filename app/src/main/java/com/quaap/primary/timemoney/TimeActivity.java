package com.quaap.primary.timemoney;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Typeface;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.quaap.primary.R;
import com.quaap.primary.base.StdGameActivity;
import com.quaap.primary.base.SubjectBaseActivity;
import com.quaap.primary.base.component.InputMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Created by tom on 1/4/17.
 * <p>
 * Copyright (C) 2017  tom
 * Modified 2026 for Haoke Community Edition (anti-aliased high-DPI clock rendering, localized ZH/EN fuzzy time templates, safe distractor loop & trimmed time matching).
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
public class TimeActivity extends StdGameActivity implements SubjectBaseActivity.AnswerGivenListener<String>, SubjectBaseActivity.AnswerTypedListener {

    private int mClockwidth = 480;
    private int mHour;
    private int mMinute;

    public TimeActivity() {
        super(R.layout.std_time_prob);
    }

    @Override
    protected void onPause() {
        if (!isLevelCompletedPending() && mHour > 0) {
            saveLevelValue("mHour", mHour);
            saveLevelValue("mMinute", mMinute);
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        Point ss = getScreenSize();
        mClockwidth = Math.max(dpToPx(180), Math.min(dpToPx(260), Math.min(ss.x, ss.y) * 58 / 100));
        if (isLandscape()) {
            mClockwidth = Math.max(dpToPx(150), (int) (mClockwidth * 0.78f));
        }
        addToNumpadKeyMap(".", ":");
        setMaxSeenSize(12);
        super.onResume();
    }

    @Override
    protected void onShowLevel() {
        super.onShowLevel();
        clearSeenProblem();
        TimeLevel level = (TimeLevel) getLevel();
        TextView t = findViewById(R.id.txt_time_header);
        if (t != null) {
            if (level.useFuzzy() && level.getMinuteGranularity() == TimeLevel.MinuteGranularity.One) {
                t.setText(R.string.fuzzy_closest_message);
            } else {
                t.setText(R.string.what_time_is_it);
            }
        }

        int fac = level.getMinuteGranularity().ordinal() + 1 + (level.useFuzzy() ? 1 : 0);
        if (level.getInputMode() == InputMode.Buttons) {
            setFasttimes(600 + 250 * fac, 800 + 250 * fac, 1100 + 225 * fac);
        } else {
            setFasttimes(1000 + 250 * fac, 1300 + 250 * fac, 1500 + 275 * fac);
        }
    }

    @Override
    protected void onShowProbImpl() {
        mHour = getSavedLevelValue("mHour", -1);
        mMinute = getSavedLevelValue("mMinute", -1);
        if (mMinute == -1 || mHour == -1) {
            int tries = 0;
            do {
                mHour = getRand(1, 12);
                mMinute = getMinutes();
            } while (tries++ < 100 && seenProblem(mHour, mMinute));
        } else {
            deleteSavedLevelValue("mHour");
            deleteSavedLevelValue("mMinute");
        }

        TimeLevel level = (TimeLevel) getLevel();
        Bitmap bitmap = getClockBitmap(mHour, mMinute);

        ImageView timeimage = findViewById(R.id.timeimage);
        timeimage.setImageBitmap(bitmap);

        if (level.getInputMode() == InputMode.Buttons) {
            List<String> answers = getAnswers(level);
            Collections.shuffle(answers);
            makeChoiceButtons(getAnswerArea(), answers, this);
        } else if (level.getInputMode() == InputMode.Input) {
            makeInputBox(getAnswerArea(), getKeysArea(), this, INPUTTYPE_TIME, 3, 0);
            startHint(level.getLevelNum() + 1);
        }
        TextView timeHint = findViewById(R.id.timeHint);
        timeHint.setText("");
    }

    @NonNull
    private List<String> getAnswers(TimeLevel level) {
        Set<String> answerset = new LinkedHashSet<>();
        answerset.add(formatTime(mHour, mMinute));

        int mindiff = 8;
        int guard = 0;
        while (answerset.size() < 4 && guard++ < 120) {
            int thour = getRand(1, 12);
            int tminute = getMinutes();
            if (getRand(10) > 8 && mHour < 12) {
                thour = mHour + 1;
                tminute = mMinute;
            } else if (getRand(10) > 7 && mHour > 1) {
                thour = mHour - 1;
                tminute = mMinute;
            } else if (getRand(10) > 5) {
                int t = mHour;
                if (mMinute == 0) {
                    thour = 12;
                } else {
                    thour = Math.max(1, Math.min(12, (mMinute + 5) / 5));
                }
                if (level.getMinuteGranularity() != TimeLevel.MinuteGranularity.Hour) {
                    tminute = (t - 1) * 5;
                }
            } else if (getRand(10) > 6 && (
                    level.getMinuteGranularity() == TimeLevel.MinuteGranularity.Five
                            || level.getMinuteGranularity() == TimeLevel.MinuteGranularity.One)) {
                thour = mHour;
                if (mMinute < 60 - mindiff * 2 && getRand(10) > 5) {
                    tminute = mMinute + getRand(mindiff, mindiff * 2);
                } else if (mMinute > mindiff * 2 && getRand(10) > 5) {
                    tminute = mMinute - getRand(mindiff, mindiff * 2);
                }
            }
            if (!(thour == mHour && Math.abs(tminute - mMinute) < mindiff)) {
                answerset.add(formatTime(thour, tminute));
            }
        }

        // Deterministic fallback if fuzzy rounding collapses random options
        for (int dh = 1; answerset.size() < 4 && dh <= 11; dh++) {
            int fh = ((mHour - 1 + dh) % 12) + 1;
            answerset.add(formatTime(fh, mMinute));
        }

        return new ArrayList<>(answerset);
    }

    private String makeFuzzyTime(int hour, int min) {
        if (min <= 2) {
            return getString(R.string.fuzzy_fmt_oclock, hour);
        }
        if (min >= 58) {
            int nextHour = (hour == 12) ? 1 : (hour + 1);
            return getString(R.string.fuzzy_fmt_oclock, nextHour);
        }
        if (min >= 28 && min <= 32) {
            return getString(R.string.fuzzy_fmt_half_past, hour);
        }
        if (min < 28) {
            int rounded = Math.max(5, Math.min(25, ((min + 2) / 5) * 5));
            if (rounded == 15) {
                return getString(R.string.fuzzy_fmt_quarter_after, hour);
            }
            return getString(R.string.fuzzy_fmt_min_after, rounded, hour);
        } else {
            int nextHour = (hour == 12) ? 1 : (hour + 1);
            int rem = 60 - min;
            int rounded = Math.max(5, Math.min(25, ((rem + 2) / 5) * 5));
            if (rounded == 15) {
                return getString(R.string.fuzzy_fmt_quarter_till, nextHour);
            }
            return getString(R.string.fuzzy_fmt_min_till, rounded, nextHour);
        }
    }

    @Override
    protected void onPerformHint(int hintTick) {
        String time = formatTime(mHour, mMinute);
        if (hintTick < time.length()) {
            TextView timeHint = findViewById(R.id.timeHint);
            timeHint.setText(getString(R.string.hint_label, time.substring(0, hintTick + 1)));
        }
        super.onPerformHint(hintTick);
    }

    private int getMinutes() {
        switch (((TimeLevel) getLevel()).getMinuteGranularity()) {
            case Hour:
                return 0;
            case Half:
                return getRand(1) * 30;
            case Quarter:
                return getRand(1, 3) * 15;
            case Five:
                return getRand(1, 11) * 5;
            case One:
            default:
                return getRand(1, 59);
        }
    }

    @Override
    public boolean onAnswerTyped(String answer) {
        if (answer == null || answer.trim().isEmpty()) {
            return false;
        }
        return onAnswerGiven(answer);
    }

    public static String normalizeTypedTime(String raw) {
        if (raw == null) return "";
        String trimmed = raw.trim().replaceFirst("^0+(?=\\d)", "");
        return trimmed.replaceFirst(":00$", "").replaceFirst(":00$", "");
    }

    @Override
    public boolean onAnswerGiven(String answer) {
        String ranswer = formatTime(mHour, mMinute);
        String uanswer = answer != null ? answer.trim() : "";

        TimeLevel level = (TimeLevel) getLevel();
        boolean isright;
        if (level.useFuzzy()) {
            isright = ranswer.equals(uanswer);
        } else {
            isright = normalizeTypedTime(ranswer).equals(normalizeTypedTime(uanswer));
        }

        answerDone(isright, ranswer, ranswer, uanswer);
        return isright;
    }

    @Override
    protected int onCalculatePoints() {
        TimeLevel level = (TimeLevel) getLevel();
        return super.onCalculatePoints() * 50 * (level.getMinuteGranularity().ordinal() + 1);
    }

    private String formatTime(int hour, int minute) {
        TimeLevel level = (TimeLevel) getLevel();
        if (level.useFuzzy()) {
            return makeFuzzyTime(hour, minute);
        }
        return String.format(Locale.US, "%d:%02d", hour, minute);
    }

    private Bitmap getClockBitmap(int hour, int minute) {
        return getClockBitmap(hour, minute, -1);
    }

    private Bitmap getClockBitmap(int hour, int minute, int second) {
        int size = Math.max(200, mClockwidth);
        float centerX = size / 2f;
        float centerY = size / 2f;
        float bezelW = Math.max(10f, size / 22f);
        float radius = size / 2f - bezelW * 0.85f;

        Paint facePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        facePaint.setColor(ContextCompat.getColor(this, R.color.clock_face));
        facePaint.setStyle(Paint.Style.FILL);

        Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        rimPaint.setColor(ContextCompat.getColor(this, R.color.clock_rim));
        rimPaint.setStrokeWidth(bezelW);
        rimPaint.setStyle(Paint.Style.STROKE);

        Paint hourHandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        hourHandPaint.setColor(ContextCompat.getColor(this, R.color.clock_hour_hand));
        hourHandPaint.setStrokeWidth(Math.max(9f, size / 24f));
        hourHandPaint.setStrokeCap(Paint.Cap.ROUND);
        hourHandPaint.setStyle(Paint.Style.STROKE);

        Paint minuteHandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        minuteHandPaint.setColor(ContextCompat.getColor(this, R.color.clock_minute_hand));
        minuteHandPaint.setStrokeWidth(Math.max(7f, size / 32f));
        minuteHandPaint.setStrokeCap(Paint.Cap.ROUND);
        minuteHandPaint.setStyle(Paint.Style.STROKE);

        Paint majorTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        majorTickPaint.setColor(ContextCompat.getColor(this, R.color.text_secondary));
        majorTickPaint.setStrokeWidth(Math.max(3.5f, size / 95f));
        majorTickPaint.setStrokeCap(Paint.Cap.ROUND);

        Paint minorTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        minorTickPaint.setColor(ContextCompat.getColor(this, R.color.clock_tick_minor));
        minorTickPaint.setStrokeWidth(Math.max(1.8f, size / 180f));
        minorTickPaint.setStrokeCap(Paint.Cap.ROUND);

        Paint numberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        numberPaint.setColor(ContextCompat.getColor(this, R.color.clock_text));
        numberPaint.setTextSize(size * 0.105f);
        numberPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        numberPaint.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = numberPaint.getFontMetrics();
        float textCenterOffset = -(fm.ascent + fm.descent) / 2f;

        Paint hubPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        hubPaint.setColor(ContextCompat.getColor(this, R.color.colorPrimary));
        hubPaint.setStyle(Paint.Style.FILL);

        Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        // Dial face and rim
        canvas.drawCircle(centerX, centerY, radius, facePaint);
        canvas.drawCircle(centerX, centerY, radius, rimPaint);

        double hourRadian = 2 * Math.PI / 12.0;
        double minuteRadian = 2 * Math.PI / 60.0;

        float minorLen = radius * 0.06f;
        float majorLen = radius * 0.11f;
        float numRadius = radius * 0.77f;

        for (int mintick = 1; mintick <= 60; mintick++) {
            float dX = (float) Math.cos(minuteRadian * mintick - Math.PI / 2.0);
            float dY = (float) Math.sin(minuteRadian * mintick - Math.PI / 2.0);

            if (mintick % 5 == 0) {
                canvas.drawLine(
                        centerX + dX * (radius - rimPaint.getStrokeWidth()),
                        centerY + dY * (radius - rimPaint.getStrokeWidth()),
                        centerX + dX * (radius - majorLen),
                        centerY + dY * (radius - majorLen),
                        majorTickPaint);
                canvas.drawText(
                        String.valueOf(mintick / 5),
                        centerX + dX * numRadius,
                        centerY + dY * numRadius + textCenterOffset,
                        numberPaint);
            } else {
                canvas.drawLine(
                        centerX + dX * (radius - rimPaint.getStrokeWidth()),
                        centerY + dY * (radius - rimPaint.getStrokeWidth()),
                        centerX + dX * (radius - minorLen),
                        centerY + dY * (radius - minorLen),
                        minorTickPaint);
            }
        }

        // Hour hand
        double hourAdj = minute / 60.0;
        float hX = (float) (Math.cos(hourRadian * (hour + hourAdj) - Math.PI / 2.0) * (radius * 0.50f));
        float hY = (float) (Math.sin(hourRadian * (hour + hourAdj) - Math.PI / 2.0) * (radius * 0.50f));
        canvas.drawLine(centerX, centerY, centerX + hX, centerY + hY, hourHandPaint);

        // Minute hand
        double minuteAdj = (second != -1) ? (second / 60.0) : 0.0;
        float mX = (float) (Math.cos(minuteRadian * (minute + minuteAdj) - Math.PI / 2.0) * (radius * 0.72f));
        float mY = (float) (Math.sin(minuteRadian * (minute + minuteAdj) - Math.PI / 2.0) * (radius * 0.72f));
        canvas.drawLine(centerX, centerY, centerX + mX, centerY + mY, minuteHandPaint);

        // Center hub
        canvas.drawCircle(centerX, centerY, Math.max(6f, size / 44f), hubPaint);
        return bitmap;
    }
}
