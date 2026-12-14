package com.quaap.primary.timemoney;

import android.os.Bundle;
import android.widget.TextView;

import com.quaap.primary.R;
import com.quaap.primary.base.StdGameActivity;

import java.util.Locale;

/**
 * Reverse interactive clock practice (Subject TM-T3): given a target time, drag the clock hands to match.
 */
public class InteractiveClockActivity extends StdGameActivity {

    private int mTargetHour;
    private int mTargetMinute;
    private InteractiveClockView mDial;

    public InteractiveClockActivity() {
        super(R.layout.std_iclock_prob);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mDial = findViewById(R.id.iclock_dial);

        findViewById(R.id.btn_iclock_mh).setOnClickListener(v -> mDial.stepHour(-1));
        findViewById(R.id.btn_iclock_ph).setOnClickListener(v -> mDial.stepHour(1));
        findViewById(R.id.btn_iclock_mm).setOnClickListener(v -> mDial.stepMinute(-5));
        findViewById(R.id.btn_iclock_pm).setOnClickListener(v -> mDial.stepMinute(5));

        findViewById(R.id.btn_iclock_check).setOnClickListener(v -> checkDialAnswer());
    }

    @Override
    protected void onShowLevel() {
        super.onShowLevel();
        clearSeenProblem();
        TimeLevel level = (TimeLevel) getLevel();
        if (mDial != null) {
            mDial.setSnapStep(level.getMinuteGranularity() == TimeLevel.MinuteGranularity.One ? 1 : 5);
        }
        setFasttimes(2500, 4500, 7000);
    }

    @Override
    protected void onShowProbImpl() {
        TimeLevel level = (TimeLevel) getLevel();
        int tries = 0;
        do {
            mTargetHour = getRand(1, 12);
            mTargetMinute = generateTargetMinute(level.getMinuteGranularity());
        } while (tries++ < 40 && seenProblem(mTargetHour, mTargetMinute));

        TextView targetText = findViewById(R.id.iclock_target_text);
        targetText.setText(formatTargetDisplay(mTargetHour, mTargetMinute, level.useFuzzy()));

        // Start dial at a neutral distinct position (12:00 unless target is 12:00)
        if (mTargetHour == 12 && mTargetMinute == 0) {
            mDial.setTime(6, 0);
        } else {
            mDial.setTime(12, 0);
        }
        getAnswerArea().removeAllViews();
    }

    private int generateTargetMinute(TimeLevel.MinuteGranularity gran) {
        switch (gran) {
            case Hour:
                return 0;
            case Half:
                return getRand(1) * 30;
            case Quarter:
                return getRand(1, 3) * 15;
            case Five:
            case One:
            default:
                return getRand(0, 11) * 5;
        }
    }

    private String formatTargetDisplay(int hour, int min, boolean fuzzy) {
        if (!fuzzy) {
            return String.format(Locale.US, "%d:%02d", hour, min);
        }
        if (min == 0) return getString(R.string.fuzzy_fmt_oclock, hour);
        if (min == 30) return getString(R.string.fuzzy_fmt_half_past, hour);
        if (min == 15) return getString(R.string.fuzzy_fmt_quarter_after, hour);
        if (min == 45) return getString(R.string.fuzzy_fmt_quarter_till, hour == 12 ? 1 : hour + 1);
        if (min < 30) return getString(R.string.fuzzy_fmt_min_after, min, hour);
        return getString(R.string.fuzzy_fmt_min_till, 60 - min, hour == 12 ? 1 : hour + 1);
    }

    private void checkDialAnswer() {
        int uHour = mDial.getHour();
        int uMin = mDial.getMinute();
        boolean isRight = (uHour == mTargetHour && uMin == mTargetMinute);
        String targetStr = String.format(Locale.US, "%d:%02d", mTargetHour, mTargetMinute);
        String userStr = String.format(Locale.US, "%d:%02d", uHour, uMin);
        answerDone(isRight, getString(R.string.iclock_prompt) + " " + targetStr, targetStr, userStr);
    }

    @Override
    protected int onCalculatePoints() {
        return super.onCalculatePoints() * 40;
    }
}
