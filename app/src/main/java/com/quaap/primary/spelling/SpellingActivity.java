package com.quaap.primary.spelling;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (fixes Issue #15 missing correct answer in choices, hint repeat boundary, TTS fallback & listener leak).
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

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.quaap.primary.Primary;
import com.quaap.primary.R;
import com.quaap.primary.base.StdGameActivity;
import com.quaap.primary.base.SubjectBaseActivity;
import com.quaap.primary.base.component.InputMode;
import com.quaap.primary.base.component.TextToVoice;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class SpellingActivity extends StdGameActivity
        implements TextToVoice.VoiceReadyListener,
        SubjectBaseActivity.AnswerGivenListener<String>,
        SubjectBaseActivity.AnswerTypedListener {

    private static final int NUM_ANSWERS = 4;
    private static final long TTS_INIT_TIMEOUT_MS = 4000L;

    private TextToVoice v;
    private List<String> words;
    private String word;
    private String[] unspellMap;
    private String wordStart;
    private boolean ttsUnavailable = false;
    private boolean readyTriggered = false;

    public SpellingActivity() {
        super(R.layout.std_spelling_prob);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        unspellMap = getResources().getStringArray(R.array.unspell);
        if (unspellMap.length % 2 != 0) {
            throw new IllegalArgumentException("unspell array must have even number of arguments");
        }
        super.onCreate(savedInstanceState);

        Button btnRepeat = findViewById(R.id.btn_repeat);
        btnRepeat.setOnClickListener(view -> {
            if (v != null && word != null && !ttsUnavailable) {
                v.speak(word);
            }
        });

        Button btnHintNow = findViewById(R.id.btn_spell_hint_now);
        btnHintNow.setOnClickListener(view -> {
            if (word != null) {
                TextView hint = findViewById(R.id.spell_hint);
                hint.setText(getString(R.string.hint_label, word));
            }
        });
    }

    @Override
    protected void onPause() {
        if (v != null) {
            v.stop();
            v.setVoiceReadyListener(null);
            if (!isLevelCompletedPending() && word != null) {
                saveLevelValue("word", word);
            }
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        readyTriggered = false;
        wordStart = null;
        setReadyForProblem(false);

        View problemArea = findViewById(R.id.problem_area);
        if (problemArea != null) problemArea.setVisibility(View.VISIBLE);
        findViewById(R.id.spelling_problem_area).setVisibility(View.INVISIBLE);
        findViewById(R.id.spell_loading).setVisibility(View.VISIBLE);

        super.onResume();

        v = ((Primary) getApplicationContext()).getTextToVoice();
        v.setVoiceReadyListener(this);
        if (v.isReady()) {
            ttsUnavailable = false;
            setWeReady();
        } else if (v.isFailed()) {
            enterTtsFallbackMode();
        } else {
            // Avoid infinite loading spinner if system has no TTS engine installed
            handler.postDelayed(() -> {
                if (isActivityActive() && !readyTriggered) {
                    enterTtsFallbackMode();
                }
            }, TTS_INIT_TIMEOUT_MS);
        }
    }

    private void enterTtsFallbackMode() {
        ttsUnavailable = true;
        View notice = findViewById(R.id.spell_tts_notice);
        if (notice != null) notice.setVisibility(View.VISIBLE);
        View hintBtn = findViewById(R.id.btn_spell_hint_now);
        if (hintBtn != null) hintBtn.setVisibility(View.VISIBLE);
        View repeatBtn = findViewById(R.id.btn_repeat);
        if (repeatBtn != null) repeatBtn.setEnabled(false);
        setWeReady();
    }

    @Override
    protected void onShowLevel() {
        super.onShowLevel();
        SpellingLevel level = (SpellingLevel) getLevel();
        words = Arrays.asList(getResources().getStringArray(level.getmWordlistId()));

        int fac = level.getMaxwordlength();
        if (level.getInputMode() == InputMode.Buttons) {
            setFasttimes(600 + 50 * fac, 700 + 75 * fac, 800 + 125 * fac);
        } else {
            setFasttimes(800 + 200 * fac, 900 + 400 * fac, 1000 + 600 * fac);
        }
    }

    @Override
    protected void onBeforeShowProb() {
    }

    @Override
    protected void onShowProbImpl() {
        wordStart = null;
        word = getSavedLevelValue("word", (String) null);
        if (word == null) {
            int tries = 0;
            do {
                word = words.get(getRand(words.size() - 1));
            } while (tries++ < 50 && seenProblem(word));
        } else {
            deleteSavedLevelValue("word");
        }

        SpellingLevel level = (SpellingLevel) getLevel();
        ((TextView) findViewById(R.id.spell_hint)).setText("");

        if (level.getInputMode() == InputMode.Input) {
            makeInputBox(getAnswerArea(), getKeysArea(), SpellingActivity.this, INPUTTYPE_TEXT, 6, 0);
        } else {
            // Render choices immediately so the learner is never stuck waiting for a TTS callback
            showSpellingChoices();
        }

        if (!ttsUnavailable && v != null && v.isReady()) {
            v.speak(word);
        } else {
            startTimer();
            startHint(word.length());
        }
    }

    private void showSpellingChoices() {
        if (word == null) return;
        List<String> answers = buildAnswerChoices(word, unspellMap, NUM_ANSWERS);
        makeChoiceButtons(getAnswerArea(), answers, SpellingActivity.this);
    }

    @Override
    public boolean onAnswerTyped(String answer) {
        if (answer == null || answer.trim().isEmpty()) {
            return false;
        }
        return onAnswerGiven(answer);
    }

    @Override
    public boolean onAnswerGiven(String answer) {
        if (word == null || answer == null) return false;
        boolean isright = answer.trim().toLowerCase(Locale.US).equals(word.toLowerCase(Locale.US));
        answerDone(isright, word, word, answer.trim());
        return isright;
    }

    @Override
    protected int onCalculatePoints() {
        int len = word != null ? word.length() : 1;
        float scoremult = len - getHintTicks();
        if (scoremult <= 0) {
            scoremult = .3f;
        }
        return super.onCalculatePoints() + (int) (1 + len * scoremult);
    }

    @Override
    public void onVoiceReady(TextToVoice ttv) {
        handler.post(() -> {
            if (!isActivityActive()) return;
            ttsUnavailable = false;
            View notice = findViewById(R.id.spell_tts_notice);
            if (notice != null) notice.setVisibility(View.GONE);
            View repeatBtn = findViewById(R.id.btn_repeat);
            if (repeatBtn != null) repeatBtn.setEnabled(true);
            setWeReady();
        });
    }

    private void setWeReady() {
        if (readyTriggered) return;
        readyTriggered = true;
        findViewById(R.id.spelling_problem_area).setVisibility(View.VISIBLE);
        findViewById(R.id.spell_loading).setVisibility(View.GONE);
        setReadyForProblem(true);
    }

    @Override
    public void onSpeakComplete(TextToVoice ttv) {
        if (word != null && (wordStart == null || !wordStart.equals(word))) {
            wordStart = word;
            handler.post(() -> {
                if (!isActivityActive()) return;
                startTimer();
                startHint(word.length());
            });
        }
    }

    @Override
    protected void onPerformHint(int hintTick) {
        if (word == null) return;
        final TextView hint = findViewById(R.id.spell_hint);
        if (hintTick < word.length()) {
            hint.setText(getString(R.string.hint_label, word.substring(0, hintTick + 1)));
            if (!ttsUnavailable && v != null && (hintTick == 1 || (word.length() > 3 && hintTick == word.length() - 1))) {
                v.speak(word);
            }
        } else {
            cancelHint();
        }
        super.onPerformHint(hintTick);
    }

    @Override
    public void onError(TextToVoice ttv) {
        handler.post(() -> {
            if (!isActivityActive()) return;
            enterTtsFallbackMode();
        });
    }

    /**
     * Pure static helper (fixes upstream Issue #15):
     * Always includes realAnswer in the returned options, plus distinct misspelled distractors.
     */
    public static List<String> buildAnswerChoices(String realAnswer, String[] unspellPairs, int targetCount) {
        Set<String> unique = new LinkedHashSet<>();
        unique.add(realAnswer);

        int maxTries = Math.max(40, unspellPairs.length * 2);
        int tries = 0;
        while (unique.size() < targetCount && tries++ < maxTries) {
            String mutated = unspellOnce(realAnswer, unspellPairs);
            if (mutated != null && !mutated.isEmpty() && !mutated.equalsIgnoreCase(realAnswer)) {
                unique.add(mutated);
            }
        }

        // Deterministic fallback typos if regex table cannot produce enough unique variants
        String[] vowels = {"a", "e", "i", "o", "u"};
        for (String vowel : vowels) {
            if (unique.size() >= targetCount) break;
            if (realAnswer.length() >= 2) {
                String candidate = realAnswer.substring(0, 1) + vowel + realAnswer.substring(2);
                if (!candidate.equalsIgnoreCase(realAnswer)) {
                    unique.add(candidate);
                }
            }
        }
        if (unique.size() < targetCount) {
            unique.add(realAnswer + "e");
        }
        if (unique.size() < targetCount && realAnswer.length() > 2) {
            unique.add(realAnswer + realAnswer.charAt(realAnswer.length() - 1));
        }

        List<String> answers = new ArrayList<>(unique);
        if (answers.size() > targetCount) {
            answers = new ArrayList<>(answers.subList(0, targetCount));
        }
        Collections.shuffle(answers);
        return answers;
    }

    private static String unspellOnce(String word, String[] unspellPairs) {
        if (unspellPairs == null || unspellPairs.length < 2) {
            return word;
        }
        int pairCount = unspellPairs.length / 2;
        int i = ((int) (Math.random() * pairCount)) * 2;
        String find = unspellPairs[i];
        String replacement = unspellPairs[i + 1];
        try {
            return word.replaceFirst(find, replacement);
        } catch (Exception e) {
            return word;
        }
    }
}
