package com.quaap.primary.base.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.preference.PreferenceManager;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Tracks per-learner daily goal progress, consecutive streak days, 7-day trend metrics,
 * per-subject accuracy/speed insights, and timed sprint personal records.
 */
public class DailyGoalManager {

    public static final String PREF_DAILY_GOAL = "daily_goal_preference";
    public static final String PREF_UNLOCK_ALL = "unlock_all_levels";
    public static final int DEFAULT_DAILY_GOAL = 20;

    public static class DayStat {
        public final String dateKey;
        public final String shortLabel;
        public final int total;
        public final int correct;
        public final int accuracyPercent;

        public DayStat(String dateKey, String shortLabel, int total, int correct) {
            this.dateKey = dateKey;
            this.shortLabel = shortLabel;
            this.total = total;
            this.correct = correct;
            this.accuracyPercent = total > 0 ? Math.round(100f * correct / total) : -1;
        }
    }

    public static class SubjectInsight {
        public final String subjectCode;
        public final int correct;
        public final int total;
        public final int accuracyPercent;
        public final float avgSeconds;

        public SubjectInsight(String subjectCode, int correct, int total, long totalMs) {
            this.subjectCode = subjectCode;
            this.correct = correct;
            this.total = total;
            this.accuracyPercent = total > 0 ? Math.round(100f * correct / total) : 0;
            this.avgSeconds = total > 0 ? (totalMs / 1000f) / total : 0f;
        }
    }

    private final SharedPreferences mPrefs;
    private final SharedPreferences mAppPrefs;

    public DailyGoalManager(Context context, String username) {
        Context appCtx = context.getApplicationContext();
        String safeUser = (username == null || username.isEmpty()) ? AppData.DEFAULT_USER_KEY : username;
        mPrefs = appCtx.getSharedPreferences("user:" + safeUser + ":stats", Context.MODE_PRIVATE);
        mAppPrefs = PreferenceManager.getDefaultSharedPreferences(appCtx);
    }

    public static boolean isUnlockAllEnabled(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context.getApplicationContext())
                .getBoolean(PREF_UNLOCK_ALL, false);
    }

    public int getDailyTarget() {
        try {
            int v = Integer.parseInt(mAppPrefs.getString(PREF_DAILY_GOAL, String.valueOf(DEFAULT_DAILY_GOAL)));
            return Math.max(5, Math.min(200, v));
        } catch (Exception e) {
            return DEFAULT_DAILY_GOAL;
        }
    }

    private static String formatDate(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date);
    }

    private static String formatShortDate(Date date) {
        return new SimpleDateFormat("MM-dd", Locale.US).format(date);
    }

    public synchronized void recordAnswer(String subjectCode, boolean isCorrect, long elapsedMs) {
        String today = formatDate(new Date());
        int dayTotal = mPrefs.getInt("day_total_" + today, 0) + 1;
        int dayCorrect = mPrefs.getInt("day_correct_" + today, 0) + (isCorrect ? 1 : 0);

        String sub = (subjectCode == null || subjectCode.isEmpty()) ? "CUSTOM" : subjectCode;
        int subTotal = mPrefs.getInt("sub_total_" + sub, 0) + 1;
        int subCorrect = mPrefs.getInt("sub_correct_" + sub, 0) + (isCorrect ? 1 : 0);
        long safeMs = Math.max(0L, Math.min(elapsedMs, 120000L));
        long subMs = mPrefs.getLong("sub_ms_" + sub, 0L) + safeMs;

        long allMs = mPrefs.getLong("all_ms", 0L) + safeMs;
        int allTotal = mPrefs.getInt("all_total", 0) + 1;

        Set<String> storedSubs = mPrefs.getStringSet("tracked_subs", null);
        Set<String> subs = storedSubs != null ? new TreeSet<>(storedSubs) : new TreeSet<>();
        subs.add(sub);

        mPrefs.edit()
                .putInt("day_total_" + today, dayTotal)
                .putInt("day_correct_" + today, dayCorrect)
                .putInt("sub_total_" + sub, subTotal)
                .putInt("sub_correct_" + sub, subCorrect)
                .putLong("sub_ms_" + sub, subMs)
                .putLong("all_ms", allMs)
                .putInt("all_total", allTotal)
                .putStringSet("tracked_subs", subs)
                .apply();
    }

    public int getTodaySolvedCount() {
        return mPrefs.getInt("day_total_" + formatDate(new Date()), 0);
    }

    public int getStreakDays() {
        Calendar cal = Calendar.getInstance();
        int streak = 0;
        // Count consecutive active days ending today (or yesterday if today hasn't started yet)
        if (mPrefs.getInt("day_total_" + formatDate(cal.getTime()), 0) == 0) {
            cal.add(Calendar.DAY_OF_YEAR, -1);
        }
        for (int i = 0; i < 365; i++) {
            int count = mPrefs.getInt("day_total_" + formatDate(cal.getTime()), 0);
            if (count > 0) {
                streak++;
                cal.add(Calendar.DAY_OF_YEAR, -1);
            } else {
                break;
            }
        }
        return streak;
    }

    public List<DayStat> getLast7Days() {
        List<DayStat> stats = new ArrayList<>(7);
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -6);
        for (int i = 0; i < 7; i++) {
            Date d = cal.getTime();
            String key = formatDate(d);
            int total = mPrefs.getInt("day_total_" + key, 0);
            int correct = mPrefs.getInt("day_correct_" + key, 0);
            stats.add(new DayStat(key, formatShortDate(d), total, correct));
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        return stats;
    }

    public List<SubjectInsight> getSubjectInsights() {
        Set<String> storedSubs = mPrefs.getStringSet("tracked_subs", null);
        List<SubjectInsight> out = new ArrayList<>();
        if (storedSubs == null) return out;
        for (String sub : new TreeSet<>(storedSubs)) {
            int total = mPrefs.getInt("sub_total_" + sub, 0);
            if (total <= 0) continue;
            int correct = mPrefs.getInt("sub_correct_" + sub, 0);
            long ms = mPrefs.getLong("sub_ms_" + sub, 0L);
            out.add(new SubjectInsight(sub, correct, total, ms));
        }
        return out;
    }

    public float getOverallAvgSeconds() {
        int total = mPrefs.getInt("all_total", 0);
        if (total <= 0) return 0f;
        return (mPrefs.getLong("all_ms", 0L) / 1000f) / total;
    }

    public int getSprintBest(String presetKey, int durationSec) {
        return mPrefs.getInt("sprint_best_" + presetKey + "_" + durationSec, 0);
    }

    public boolean updateSprintBestIfHigher(String presetKey, int durationSec, int correctCount) {
        int oldBest = getSprintBest(presetKey, durationSec);
        if (correctCount > oldBest) {
            mPrefs.edit().putInt("sprint_best_" + presetKey + "_" + durationSec, correctCount).apply();
            return true;
        }
        return false;
    }
}
