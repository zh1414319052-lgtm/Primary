package com.quaap.primary.base.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Per-learner offline mistake notebook backed by SharedPreferences JSON.
 * Answering a recorded mistake correctly twice in a row automatically marks it mastered and removes it.
 */
public class MistakeBook {

    public static final String INPUT_NUMBER = "number";
    public static final String INPUT_TEXT = "text";
    public static final String INPUT_COMPARE = "compare";
    public static final int MASTERY_TARGET = 2;
    private static final int MAX_STORED_MISTAKES = 200;
    private static final String KEY_ITEMS = "items_json";

    public static class MistakeItem {
        public final String id;
        public final String subjectCode;
        public final String problem;
        public final String answer;
        public String lastWrongAnswer;
        public int wrongCount;
        public int reviewStreak;
        public final String inputType;
        public long timestampMs;

        public MistakeItem(String id, String subjectCode, String problem, String answer,
                           String lastWrongAnswer, int wrongCount, int reviewStreak,
                           String inputType, long timestampMs) {
            this.id = id;
            this.subjectCode = subjectCode;
            this.problem = problem;
            this.answer = answer;
            this.lastWrongAnswer = lastWrongAnswer;
            this.wrongCount = wrongCount;
            this.reviewStreak = reviewStreak;
            this.inputType = inputType;
            this.timestampMs = timestampMs;
        }
    }

    private final SharedPreferences mPrefs;

    public MistakeBook(Context context, String username) {
        String safeUser = (username == null || username.isEmpty()) ? AppData.DEFAULT_USER_KEY : username;
        mPrefs = context.getApplicationContext()
                .getSharedPreferences("user:" + safeUser + ":mistakes", Context.MODE_PRIVATE);
    }

    public static String makeId(String subjectCode, String problem) {
        return (subjectCode != null ? subjectCode : "GEN") + "|" + (problem != null ? problem.trim() : "");
    }

    public static String inferInputType(String answer) {
        if (answer == null) return INPUT_TEXT;
        String trimmed = answer.trim();
        if ("<".equals(trimmed) || ">".equals(trimmed) || "=".equals(trimmed)) {
            return INPUT_COMPARE;
        }
        if (trimmed.matches("^-?\\d+$")) {
            return INPUT_NUMBER;
        }
        return INPUT_TEXT;
    }

    public synchronized void recordMistake(String subjectCode, String problem, String answer, String userAnswer, String inputType) {
        if (problem == null || problem.trim().isEmpty() || answer == null || answer.trim().isEmpty()) {
            return;
        }
        String id = makeId(subjectCode, problem);
        List<MistakeItem> list = loadAllInternal();
        MistakeItem found = null;
        for (MistakeItem item : list) {
            if (item.id.equals(id)) {
                found = item;
                break;
            }
        }
        long now = System.currentTimeMillis();
        if (found != null) {
            found.wrongCount++;
            found.reviewStreak = 0;
            found.lastWrongAnswer = userAnswer != null ? userAnswer.trim() : "";
            found.timestampMs = now;
        } else {
            String resolvedType = (inputType != null && !inputType.isEmpty()) ? inputType : inferInputType(answer);
            list.add(0, new MistakeItem(
                    id,
                    subjectCode != null ? subjectCode : "CUSTOM",
                    problem.trim(),
                    answer.trim(),
                    userAnswer != null ? userAnswer.trim() : "",
                    1,
                    0,
                    resolvedType,
                    now
            ));
        }
        while (list.size() > MAX_STORED_MISTAKES) {
            list.remove(list.size() - 1);
        }
        saveAllInternal(list);
    }

    /**
     * Records a review result. Returns true if the mistake reached MASTERY_TARGET and was removed.
     */
    public synchronized boolean recordReviewResult(String id, boolean isCorrect, String userAnswer) {
        List<MistakeItem> list = loadAllInternal();
        boolean mastered = false;
        for (int i = 0; i < list.size(); i++) {
            MistakeItem item = list.get(i);
            if (item.id.equals(id)) {
                if (isCorrect) {
                    item.reviewStreak++;
                    if (item.reviewStreak >= MASTERY_TARGET) {
                        list.remove(i);
                        mastered = true;
                    }
                } else {
                    item.reviewStreak = 0;
                    item.wrongCount++;
                    item.lastWrongAnswer = userAnswer != null ? userAnswer.trim() : "";
                    item.timestampMs = System.currentTimeMillis();
                }
                break;
            }
        }
        saveAllInternal(list);
        return mastered;
    }

    public synchronized void removeMistake(String id) {
        List<MistakeItem> list = loadAllInternal();
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id.equals(id)) {
                list.remove(i);
                break;
            }
        }
        saveAllInternal(list);
    }

    public synchronized void clearAll() {
        mPrefs.edit().remove(KEY_ITEMS).apply();
    }

    public synchronized List<MistakeItem> listMistakes() {
        List<MistakeItem> list = loadAllInternal();
        Collections.sort(list, (a, b) -> Long.compare(b.timestampMs, a.timestampMs));
        return list;
    }

    public synchronized int getCount() {
        return loadAllInternal().size();
    }

    private List<MistakeItem> loadAllInternal() {
        List<MistakeItem> result = new ArrayList<>();
        String raw = mPrefs.getString(KEY_ITEMS, null);
        if (raw == null || raw.isEmpty()) {
            return result;
        }
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) continue;
                String id = obj.optString("id", "");
                String problem = obj.optString("problem", "");
                String answer = obj.optString("answer", "");
                if (id.isEmpty() || problem.isEmpty() || answer.isEmpty()) continue;
                result.add(new MistakeItem(
                        id,
                        obj.optString("subjectCode", "CUSTOM"),
                        problem,
                        answer,
                        obj.optString("lastWrongAnswer", ""),
                        Math.max(1, obj.optInt("wrongCount", 1)),
                        Math.max(0, obj.optInt("reviewStreak", 0)),
                        obj.optString("inputType", INPUT_TEXT),
                        obj.optLong("timestampMs", 0L)
                ));
            }
        } catch (JSONException ignored) {
        }
        return result;
    }

    private void saveAllInternal(List<MistakeItem> items) {
        JSONArray arr = new JSONArray();
        for (MistakeItem item : items) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", item.id);
                obj.put("subjectCode", item.subjectCode);
                obj.put("problem", item.problem);
                obj.put("answer", item.answer);
                obj.put("lastWrongAnswer", item.lastWrongAnswer);
                obj.put("wrongCount", item.wrongCount);
                obj.put("reviewStreak", item.reviewStreak);
                obj.put("inputType", item.inputType);
                obj.put("timestampMs", item.timestampMs);
                arr.put(obj);
            } catch (JSONException ignored) {
            }
        }
        mPrefs.edit().putString(KEY_ITEMS, arr.toString()).apply();
    }
}
