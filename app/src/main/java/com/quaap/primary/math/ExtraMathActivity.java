package com.quaap.primary.math;

import android.view.Gravity;
import android.widget.TextView;
import android.widget.Toast;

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
 * Handles Fill-in-the-Blank (M-B1) and Division with Remainders / Two-Step Mixed Operations (M-R1).
 */
public class ExtraMathActivity extends StdGameActivity
        implements SubjectBaseActivity.AnswerGivenListener<String>, SubjectBaseActivity.AnswerTypedListener {

    private String mExpr = "";
    private String mAnswerStr = "";
    private int mIntAnswer = 0;
    private int mQuotient = 0;
    private int mRemainder = 0;
    private boolean mIsRemainderMode = false;

    public ExtraMathActivity() {
        super(R.layout.std_extra_math_prob);
    }

    @Override
    protected void onResume() {
        addToNumpadKeyMap(".", "...");
        super.onResume();
    }

    @Override
    protected void onShowProbImpl() {
        ExtraMathLevel level = (ExtraMathLevel) getLevel();
        TextView promptView = findViewById(R.id.extra_math_prompt);
        TextView exprView = findViewById(R.id.extra_math_expr);
        TextView hintView = findViewById(R.id.extra_math_hint);
        hintView.setText("");

        mIsRemainderMode = (level.getMode() == ExtraMathLevel.Mode.REMAINDER);
        generateProblem(level);

        if (mIsRemainderMode) {
            promptView.setText(level.getInputMode() == InputMode.Input
                    ? R.string.remainder_format_hint
                    : R.string.remainder_prompt);
        } else if (level.getMode() == ExtraMathLevel.Mode.BLANK_ADD_SUB
                || level.getMode() == ExtraMathLevel.Mode.BLANK_MUL_DIV) {
            promptView.setText(R.string.blank_prompt);
        } else {
            promptView.setText(R.string.mixed_prompt);
        }

        exprView.setText(mExpr);

        if (level.getInputMode() == InputMode.Buttons) {
            setFasttimes(1600, 2600, 4200);
            List<String> choices = mIsRemainderMode ? buildRemainderChoices() : buildNumericChoices(mIntAnswer);
            makeChoiceButtons(getAnswerArea(), choices, this, dpToPx(20), null, Gravity.CENTER);
        } else {
            setFasttimes(2200, 3600, 5600);
            int inputType = mIsRemainderMode ? INPUTTYPE_TEXT : INPUTTYPE_NUMBER;
            makeInputBox(getAnswerArea(), getKeysArea(), this, inputType, 5, dpToPx(24));
            startHint(3);
        }
    }

    private void generateProblem(ExtraMathLevel level) {
        int max = level.getMaxNum();
        int tries = 0;
        do {
            switch (level.getMode()) {
                case BLANK_ADD_SUB: {
                    boolean isAdd = getRand(1) == 0;
                    int a = getRand(1, Math.max(3, max / 2));
                    int b = getRand(1, Math.max(3, max - a));
                    int sum = a + b;
                    boolean hideFirst = getRand(1) == 0;
                    if (isAdd) {
                        if (hideFirst) {
                            mExpr = "( ) + " + b + " = " + sum;
                            mIntAnswer = a;
                        } else {
                            mExpr = a + " + ( ) = " + sum;
                            mIntAnswer = b;
                        }
                    } else {
                        if (hideFirst) {
                            mExpr = "( ) − " + b + " = " + a;
                            mIntAnswer = sum;
                        } else {
                            mExpr = sum + " − ( ) = " + a;
                            mIntAnswer = b;
                        }
                    }
                    mAnswerStr = String.valueOf(mIntAnswer);
                    break;
                }
                case BLANK_MUL_DIV: {
                    boolean isMul = getRand(1) == 0;
                    int a = getRand(2, max);
                    int b = getRand(2, max);
                    int prod = a * b;
                    boolean hideFirst = getRand(1) == 0;
                    if (isMul) {
                        if (hideFirst) {
                            mExpr = "( ) × " + b + " = " + prod;
                            mIntAnswer = a;
                        } else {
                            mExpr = a + " × ( ) = " + prod;
                            mIntAnswer = b;
                        }
                    } else {
                        if (hideFirst) {
                            mExpr = "( ) ÷ " + b + " = " + a;
                            mIntAnswer = prod;
                        } else {
                            mExpr = prod + " ÷ ( ) = " + a;
                            mIntAnswer = b;
                        }
                    }
                    mAnswerStr = String.valueOf(mIntAnswer);
                    break;
                }
                case REMAINDER: {
                    int divisor = getRand(2, max);
                    mQuotient = getRand(1, Math.min(12, max));
                    mRemainder = getRand(1, divisor - 1);
                    int dividend = divisor * mQuotient + mRemainder;
                    mExpr = dividend + " ÷ " + divisor + " = ?";
                    mAnswerStr = getString(R.string.remainder_choice_fmt, mQuotient, mRemainder);
                    break;
                }
                case MIXED_TWO_STEP: {
                    int type = getRand(2);
                    int a = getRand(2, 9);
                    int b = getRand(2, 9);
                    int c = getRand(2, 20);
                    if (type == 0) {
                        mExpr = c + " + " + a + " × " + b + " = ?";
                        mIntAnswer = c + a * b;
                    } else if (type == 1) {
                        int prod = a * b;
                        int base = prod + getRand(2, 25);
                        mExpr = base + " − " + a + " × " + b + " = ?";
                        mIntAnswer = base - prod;
                    } else {
                        int div = getRand(2, 9);
                        int quo = getRand(2, 9);
                        mExpr = c + " + " + (div * quo) + " ÷ " + div + " = ?";
                        mIntAnswer = c + quo;
                    }
                    mAnswerStr = String.valueOf(mIntAnswer);
                    break;
                }
                case MIXED_PAREN:
                default: {
                    int type = getRand(2);
                    if (type == 0) {
                        int a = getRand(2, 12);
                        int b = getRand(2, 12);
                        int c = getRand(2, 9);
                        mExpr = "(" + a + " + " + b + ") × " + c + " = ?";
                        mIntAnswer = (a + b) * c;
                    } else if (type == 1) {
                        int b = getRand(2, 10);
                        int diff = getRand(2, 10);
                        int a = b + diff;
                        int c = getRand(2, 9);
                        mExpr = "(" + a + " − " + b + ") × " + c + " = ?";
                        mIntAnswer = diff * c;
                    } else {
                        int a = getRand(2, 6);
                        int b = getRand(2, 6);
                        int sum = a + b;
                        int quo = getRand(2, 9);
                        mExpr = (sum * quo) + " ÷ (" + a + " + " + b + ") = ?";
                        mIntAnswer = quo;
                    }
                    mAnswerStr = String.valueOf(mIntAnswer);
                    break;
                }
            }
        } while (tries++ < 40 && seenProblem(mExpr));
    }

    private List<String> buildNumericChoices(int correctVal) {
        Set<Integer> set = new LinkedHashSet<>();
        set.add(correctVal);
        int range = Math.max(4, Math.abs(correctVal) / 4);
        int guard = 0;
        while (set.size() < 4 && guard++ < 80) {
            int candidate = correctVal + getRand(-range, range);
            if (candidate >= 0) {
                set.add(candidate);
            }
        }
        int step = 1;
        while (set.size() < 4) {
            set.add(correctVal + step++);
        }
        List<String> out = new ArrayList<>();
        for (int v : set) {
            out.add(String.valueOf(v));
        }
        Collections.shuffle(out);
        return out;
    }

    private List<String> buildRemainderChoices() {
        Set<String> set = new LinkedHashSet<>();
        set.add(mAnswerStr);
        int[][] deltas = {{0, 1}, {1, 0}, {0, -1}, {-1, 1}, {1, 1}, {2, 0}};
        for (int[] d : deltas) {
            if (set.size() >= 4) break;
            int q = Math.max(0, mQuotient + d[0]);
            int r = Math.max(1, mRemainder + d[1]);
            set.add(getString(R.string.remainder_choice_fmt, q, r));
        }
        List<String> out = new ArrayList<>(set);
        Collections.shuffle(out);
        return out;
    }

    @Override
    protected void onPerformHint(int hintTick) {
        if (hintTick < mAnswerStr.length()) {
            TextView hintView = findViewById(R.id.extra_math_hint);
            hintView.setText(getString(R.string.hint_label, mAnswerStr.substring(0, hintTick + 1)));
        }
        super.onPerformHint(hintTick);
    }

    @Override
    public boolean onAnswerTyped(String answer) {
        if (answer == null || answer.trim().isEmpty()) {
            return false;
        }
        if (!mIsRemainderMode) {
            try {
                Integer.parseInt(answer.trim());
            } catch (NumberFormatException e) {
                Toast.makeText(this, R.string.invalid_number, Toast.LENGTH_SHORT).show();
                return false;
            }
        }
        return onAnswerGiven(answer);
    }

    public static boolean matchRemainderAnswer(int expectedQ, int expectedR, String userInput) {
        if (userInput == null) return false;
        String[] nums = userInput.trim().split("[^0-9]+");
        List<Integer> parsed = new ArrayList<>();
        for (String s : nums) {
            if (!s.isEmpty()) {
                try {
                    parsed.add(Integer.parseInt(s));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return parsed.size() == 2 && parsed.get(0) == expectedQ && parsed.get(1) == expectedR;
    }

    @Override
    public boolean onAnswerGiven(String userAns) {
        String clean = userAns != null ? userAns.trim() : "";
        boolean isRight;
        if (mIsRemainderMode) {
            isRight = clean.equals(mAnswerStr) || matchRemainderAnswer(mQuotient, mRemainder, clean);
        } else {
            try {
                isRight = Integer.parseInt(clean) == mIntAnswer;
            } catch (NumberFormatException e) {
                isRight = clean.equals(mAnswerStr);
            }
        }
        String storedAnswer = mIsRemainderMode
                ? String.format(Locale.US, "%d...%d", mQuotient, mRemainder)
                : mAnswerStr;
        answerDone(isRight, mExpr, storedAnswer, clean);
        return isRight;
    }

    @Override
    protected int onCalculatePoints() {
        return super.onCalculatePoints() * 20;
    }
}
