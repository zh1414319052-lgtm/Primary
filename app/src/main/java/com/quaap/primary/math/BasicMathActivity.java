package com.quaap.primary.math;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (fixed Math.random() > 5 bug, choice generation guard, input trim).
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
import android.view.Gravity;
import android.widget.GridLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.quaap.primary.R;
import com.quaap.primary.base.StdGameActivity;
import com.quaap.primary.base.SubjectBaseActivity;
import com.quaap.primary.base.component.InputMode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

public class BasicMathActivity extends StdGameActivity implements SubjectBaseActivity.AnswerGivenListener<Integer>, SubjectBaseActivity.AnswerTypedListener {

    private int num1;
    private int num2;
    private MathOp op;
    private int answer;

    public BasicMathActivity() {
        super(R.layout.std_math_prob);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    protected void onPause() {
        if (op != null && !isLevelCompletedPending()) {
            saveLevelValue("num1", num1);
            saveLevelValue("num2", num2);
            saveLevelValue("op", op.name());
        }
        super.onPause();
    }

    @Override
    protected void onShowProbImpl() {
        TextView txtMathHint = findViewById(R.id.txtMathHint);
        txtMathHint.setText("");

        TextView num1txt = findViewById(R.id.num1);
        TextView num2txt = findViewById(R.id.num2);
        TextView optxt = findViewById(R.id.op);

        num1 = getSavedLevelValue("num1", Integer.MIN_VALUE);
        num2 = getSavedLevelValue("num2", Integer.MIN_VALUE);
        String savedOp = getSavedLevelValue("op", "Plus");
        try {
            op = MathOp.valueOf(savedOp);
        } catch (IllegalArgumentException e) {
            op = MathOp.Plus;
        }

        if (num1 == Integer.MIN_VALUE || num2 == Integer.MIN_VALUE || (op == MathOp.Divide && num2 == 0)) {
            makeRandomProblem();
        } else {
            deleteSavedLevelValue("num1");
            deleteSavedLevelValue("num2");
            deleteSavedLevelValue("op");
        }

        num1txt.setText(String.format(Locale.getDefault(), "%d", num1));
        num2txt.setText(String.format(Locale.getDefault(), "%d", num2));
        optxt.setText(op.toString());
        answer = getAnswer(num1, num2, op);

        float fontsize = num1txt.getTextSize();
        BasicMathLevel level = (BasicMathLevel) getLevel();

        int fac = Math.max(3, (int) Math.sqrt(level.getMaxNum() + (op.ordinal() * 2)));

        if (level.getInputMode() == InputMode.Buttons) {
            setFasttimes(fac * 300, fac * 400, fac * 600);
            makeAnswerButtons(getAnswerArea(), fontsize);
        } else if (level.getInputMode() == InputMode.Input) {
            setFasttimes(fac * 400, fac * 600, fac * 800);
            makeInputBox(getAnswerArea(), getKeysArea(), this, INPUTTYPE_NUMBER, 3, fontsize / 2);
            startHint(op.ordinal() + 1);
        } else {
            throw new IllegalArgumentException("Unknown inputMode! " + level.getInputMode());
        }
    }

    @Override
    protected void onPerformHint(int hintTick) {
        String a = String.valueOf(answer);
        if (hintTick < a.length()) {
            TextView txtMathHint = findViewById(R.id.txtMathHint);
            txtMathHint.setText(getString(R.string.hint_label, a.substring(0, hintTick + 1)));
        }
        super.onPerformHint(hintTick);
    }

    public static int getAnswer(int n1, int n2, MathOp op) {
        switch (op) {
            case Plus:
                return n1 + n2;
            case Minus:
                return n1 - n2;
            case Times:
                return n1 * n2;
            case Divide:
                return n1 / n2;
            default:
                throw new IllegalArgumentException("Unknown operator: " + op);
        }
    }

    @Override
    public boolean onAnswerTyped(String answerStr) {
        if (answerStr == null || answerStr.trim().isEmpty()) {
            return false;
        }
        int ans;
        try {
            ans = Integer.parseInt(answerStr.trim());
        } catch (NumberFormatException ne) {
            Toast.makeText(this, R.string.invalid_number, Toast.LENGTH_SHORT).show();
            return false;
        }
        return onAnswerGiven(ans);
    }

    @Override
    public boolean onAnswerGiven(Integer ans) {
        boolean isright = ans != null && ans == answer;
        answerDone(isright, num1 + op.toString() + num2, String.valueOf(answer), String.valueOf(ans));
        return isright;
    }

    @Override
    protected int onCalculatePoints() {
        float scoremult = String.valueOf(answer).length() - getHintTicks();
        if (scoremult <= 0) {
            scoremult = .3f;
        }
        return super.onCalculatePoints() + (int) ((1 + Math.abs(num1) + Math.abs(num2)) * (op.ordinal() + 1) * scoremult);
    }

    private void makeRandomProblem() {
        int tries = 0;
        BasicMathLevel level = (BasicMathLevel) getLevel();
        boolean negsallowed = level.getNegatives() != Negatives.None;
        do {
            int min = 0;
            int max = level.getMaxNum();
            if (negsallowed) {
                min = -max;
            }

            op = MathOp.random(level.getMinMathOp(), level.getMaxMathOp());

            if (correct > level.getRounds() / 2) {
                if (negsallowed) {
                    // Fixed upstream typo: Math.random() > 5 was always false; intended 0.5
                    num1 = Math.random() > 0.5 ? getRand(max / 2 - 1, max) : getRand(min, min / 2 + 1);
                } else {
                    num1 = getRand(max / 2 - 1, max);
                }
            } else {
                num1 = getRand(min / 2, max / 2 + 1);
            }

            if (level.getDoubles()) {
                if (num1 == 0) {
                    num1 = getRand(1, max);
                }
                num2 = num1;
            } else {
                num2 = getRand(min, max);
                if ((num2 == 0 || num2 == 1) && Math.random() > .3) {
                    num2 = getRand(2, max);
                }
                if (level.getNegatives() == Negatives.Required && num1 >= 0 && num2 >= 0) {
                    num1 = -getRand(1, max);
                }
            }

            if ((op == MathOp.Minus && level.getNegatives() == Negatives.None) || op == MathOp.Divide) {
                if (num1 < num2) {
                    int tmp = num1;
                    num1 = num2;
                    num2 = tmp;
                }
                if (op == MathOp.Divide) {
                    if (num2 == 0) {
                        num2 = getRand(1, max);
                        if (num1 < num2) num1 = getRand(num2, max);
                    }
                    num1 = num1 * num2;
                }
            }
            if (op == MathOp.Minus) {
                num1 = num1 + num2;
            }
        } while (tries++ < 50 && seenProblem(num1, num2, op));
    }

    private List<Integer> getAnswerChoices(int numans) {
        List<Integer> answers = new ArrayList<>();
        answers.add(answer);

        boolean allownegs = ((BasicMathLevel) getLevel()).getNegatives() != Negatives.None;
        int range = Math.abs(answer / 10);
        for (int i = 1; i < numans; i++) {
            int tmpans = answer;
            int guard = 0;
            do {
                if (allownegs) {
                    if (getRand(10) > 8) {
                        tmpans = Math.abs(num1) + Math.abs(num2);
                    } else if (getRand(10) > 5) {
                        tmpans = -answer;
                    } else {
                        tmpans = answer + getRand(-3 - range, 3 + range);
                    }
                } else if (getRand(10) > 3) {
                    tmpans = answer + getRand(-3 - range, 3 + range);
                } else {
                    switch (op) {
                        case Plus:
                            tmpans = Math.max(num1, num2) - Math.min(num1, num2);
                            break;
                        case Times:
                            tmpans = num1 * (num2 + getRand(1, 2));
                            break;
                        case Divide:
                            tmpans = num1 - num2;
                            break;
                        case Minus:
                        default:
                            tmpans = num1 + num2;
                            break;
                    }
                }
            } while (guard++ < 60 && (answers.contains(tmpans) || (!allownegs && tmpans < 0)));

            // Deterministic fallback if random attempts collide
            int offset = 1;
            while (answers.contains(tmpans) || (!allownegs && tmpans < 0)) {
                tmpans = answer + offset;
                offset = offset > 0 ? -offset : (-offset + 1);
                if (!allownegs && tmpans < 0) {
                    tmpans = answer + Math.abs(offset) + i;
                }
            }
            answers.add(tmpans);
        }
        Collections.shuffle(answers);
        return answers;
    }

    private void makeAnswerButtons(GridLayout answerarea, float fontsize) {
        List<Integer> answers = getAnswerChoices(4);
        makeChoiceButtons(answerarea, answers, this, fontsize, null, Gravity.CENTER);
    }
}
