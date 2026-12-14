package com.quaap.primary.partsofspeech.plurals;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (guaranteed distinct distractors & null safety).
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
import android.widget.TextView;

import com.quaap.primary.R;
import com.quaap.primary.base.StdGameActivity;
import com.quaap.primary.base.SubjectBaseActivity;
import com.quaap.primary.base.component.InputMode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public class PluralActivity extends StdGameActivity
        implements SubjectBaseActivity.AnswerGivenListener<String>,
        SubjectBaseActivity.AnswerTypedListener {

    private static final int NUM_ANSWERS = 4;

    private List<String> words;
    private String word;
    private String answer;
    private String[] unpluralMap;
    private Map<String, String> pluralsMap;
    private String[] wordScores;

    public PluralActivity() {
        super(R.layout.std_plural_prob);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        words = Arrays.asList(getResources().getStringArray(R.array.common_nouns));
        unpluralMap = getResources().getStringArray(R.array.unplural);
        wordScores = getResources().getStringArray(R.array.plural_word_scores);
        pluralsMap = arrayPairsToMap(getResources().getStringArray(R.array.plurals));
    }

    private Map<String, String> arrayPairsToMap(String[] array) {
        if (array.length % 2 != 0) {
            throw new IllegalArgumentException("array to map must have even number of elements");
        }
        Map<String, String> map = new TreeMap<>();
        for (int j = 0; j < array.length; j += 2) {
            map.put(array[j], array[j + 1]);
        }
        return map;
    }

    @Override
    protected void onPause() {
        if (word != null && !isLevelCompletedPending()) {
            saveLevelValue("word", word);
        }
        super.onPause();
    }

    @Override
    protected void onShowProbImpl() {
        PluralLevel level = (PluralLevel) getLevel();
        word = getSavedLevelValue("word", (String) null);
        if (word == null || !pluralsMap.containsKey(word)) {
            int tries = 0;
            do {
                int score;
                int innerTries = 0;
                do {
                    word = words.get(getRand(words.size() - 1));
                    score = scoreWord(word);
                } while (innerTries++ < 200 && (!pluralsMap.containsKey(word)
                        || (getRand(10) > 2 && score < 2)
                        || (getRand(10) > 3 && score < 3)));
            } while (tries++ < 200 && (word.length() < level.getMinWordLength()
                    || word.length() > level.getMaxWordLength()
                    || seenProblem(word)));

            if (!pluralsMap.containsKey(word)) {
                word = pluralsMap.keySet().iterator().next();
            }
        } else {
            deleteSavedLevelValue("word");
        }

        int score = scoreWord(word);
        if (level.getInputMode() == InputMode.Buttons) {
            setFasttimes(800 + score * 100, 900 + score * 250, 1000 + score * 320);
        } else {
            setFasttimes(900 + score * 100, 1100 + score * 300, 1400 + score * 500);
        }

        answer = pluralsMap.get(word);

        TextView plural = findViewById(R.id.txtplural);
        plural.setText(capitalize(word));

        final TextView hint = findViewById(R.id.plurHint);
        hint.setText("");

        if (level.getInputMode() == InputMode.Buttons) {
            List<String> answers = getAnswerChoices(answer);
            makeChoiceButtons(getAnswerArea(), answers, this);
        } else if (level.getInputMode() == InputMode.Input) {
            makeInputBox(getAnswerArea(), getKeysArea(), this, INPUTTYPE_TEXT, 6, 0, word);
            startHint(word.length());
        } else {
            throw new IllegalArgumentException("Unknown inputMode! " + level.getInputMode());
        }
    }

    @Override
    public boolean onAnswerTyped(String answer) {
        if (answer == null || answer.trim().isEmpty()) {
            return false;
        }
        return onAnswerGiven(answer);
    }

    @Override
    public boolean onAnswerGiven(String userAnswer) {
        if (this.answer == null || userAnswer == null) return false;
        boolean isright = userAnswer.trim().toLowerCase(Locale.US).equals(this.answer.toLowerCase(Locale.US));
        answerDone(isright, word, this.answer, userAnswer.trim());
        return isright;
    }

    @Override
    protected int onCalculatePoints() {
        int ansLen = answer != null ? answer.length() : 1;
        float scoremult = ansLen - getHintTicks();
        if (scoremult <= 0) {
            scoremult = .3f;
        }
        return super.onCalculatePoints() + (int) (1 + word.length() * scoreWord(word) * scoremult);
    }

    private List<String> getAnswerChoices(String realanswer) {
        Set<String> answers = new LinkedHashSet<>();
        answers.add(realanswer);

        int maxtries = Math.max(40, unpluralMap.length * 2);
        int tries = 0;
        while (answers.size() < NUM_ANSWERS && tries++ < maxtries) {
            String badspell = unplural(word);
            if (badspell != null && !badspell.isEmpty() && !badspell.equalsIgnoreCase(realanswer)) {
                answers.add(badspell);
            }
        }

        // Deterministic fallback plural suffixes
        String[] fallbacks = {word + "s", word + "es", word + "ies", word + "en"};
        for (String fb : fallbacks) {
            if (answers.size() >= NUM_ANSWERS) break;
            if (!fb.equalsIgnoreCase(realanswer)) {
                answers.add(fb);
            }
        }

        List<String> list = new ArrayList<>(answers);
        if (list.size() > NUM_ANSWERS) {
            list = new ArrayList<>(list.subList(0, NUM_ANSWERS));
        }
        Collections.shuffle(list);
        return list;
    }

    @Override
    protected void onPerformHint(int hintTick) {
        if (answer == null) return;
        final TextView hint = findViewById(R.id.plurHint);
        if (hintTick < answer.length()) {
            hint.setText(getString(R.string.hint_label, answer.substring(0, hintTick + 1)));
        } else {
            cancelHint();
        }
        super.onPerformHint(hintTick);
    }

    private String unplural(String w) {
        if (unpluralMap == null || unpluralMap.length < 2) {
            return w;
        }
        int pairCount = unpluralMap.length / 2;
        int i = ((int) (Math.random() * pairCount)) * 2;
        try {
            return w.replaceFirst(unpluralMap[i], unpluralMap[i + 1]);
        } catch (Exception e) {
            return w;
        }
    }

    private int scoreWord(String candidate) {
        for (int difflevel = wordScores.length - 1; difflevel >= 0; difflevel--) {
            if (candidate.matches(wordScores[difflevel])) {
                return difflevel + 1;
            }
        }
        return 1;
    }
}
