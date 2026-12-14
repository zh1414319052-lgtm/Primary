package com.quaap.primary.math;

import android.view.Gravity;
import android.widget.GridLayout;
import android.widget.TextView;

import com.quaap.primary.R;
import com.quaap.primary.base.StdGameActivity;
import com.quaap.primary.base.SubjectBaseActivity;

import java.util.Arrays;
import java.util.List;

/**
 * Compare numbers, signed integers, and expressions with <, =, > (Subject M-C1).
 */
public class CompareActivity extends StdGameActivity implements SubjectBaseActivity.AnswerGivenListener<String> {

    private String mLeftExpr;
    private String mRightExpr;
    private int mLeftVal;
    private int mRightVal;
    private String mExpectedOp;

    public CompareActivity() {
        super(R.layout.std_compare_prob);
    }

    @Override
    protected void onShowProbImpl() {
        CompareLevel level = (CompareLevel) getLevel();
        generateProblem(level);

        TextView leftView = findViewById(R.id.compare_left);
        TextView rightView = findViewById(R.id.compare_right);
        TextView circleView = findViewById(R.id.compare_circle);
        leftView.setText(mLeftExpr);
        rightView.setText(mRightExpr);
        circleView.setText("?");

        setFasttimes(1200, 2200, 3500);
        GridLayout area = getAnswerArea();
        List<String> ops = Arrays.asList("<", "=", ">");
        makeChoiceButtons(area, ops, this, dpToPx(26), null, Gravity.CENTER);
        area.setColumnCount(3);
    }

    private void generateProblem(CompareLevel level) {
        int max = level.getMaxNum();
        int tries = 0;
        do {
            boolean wantEqual = getRand(3) == 0; // ~25% equal cases
            switch (level.getMode()) {
                case NUMBERS: {
                    mLeftVal = getRand(0, max);
                    mRightVal = wantEqual ? mLeftVal : getRand(0, max);
                    mLeftExpr = String.valueOf(mLeftVal);
                    mRightExpr = String.valueOf(mRightVal);
                    break;
                }
                case SIGNED_NUMBERS: {
                    mLeftVal = getRand(-max, max);
                    mRightVal = wantEqual ? mLeftVal : getRand(-max, max);
                    mLeftExpr = String.valueOf(mLeftVal);
                    mRightExpr = String.valueOf(mRightVal);
                    break;
                }
                case EXPR_ADD_SUB: {
                    boolean addL = getRand(1) == 0;
                    int a = getRand(2, max);
                    int b = getRand(1, max);
                    if (addL) {
                        mLeftVal = a + b;
                        mLeftExpr = a + " + " + b;
                    } else {
                        int big = Math.max(a, b);
                        int small = Math.min(a, b);
                        mLeftVal = big - small;
                        mLeftExpr = big + " − " + small;
                    }
                    if (wantEqual) {
                        int c = getRand(1, Math.max(2, mLeftVal));
                        int d = mLeftVal - c;
                        if (d >= 0 && c != a) {
                            mRightVal = mLeftVal;
                            mRightExpr = c + " + " + d;
                        } else {
                            mRightVal = mLeftVal;
                            mRightExpr = String.valueOf(mLeftVal);
                        }
                    } else {
                        if (getRand(1) == 0) {
                            mRightVal = Math.max(0, mLeftVal + getRand(-5, 5));
                            mRightExpr = String.valueOf(mRightVal);
                        } else {
                            int c = getRand(2, max);
                            int d = getRand(1, max);
                            mRightVal = c + d;
                            mRightExpr = c + " + " + d;
                        }
                    }
                    break;
                }
                case EXPR_MUL_DIV:
                default: {
                    int a = getRand(2, max);
                    int b = getRand(2, max);
                    mLeftVal = a * b;
                    mLeftExpr = a + " × " + b;
                    if (wantEqual) {
                        int c = getRand(2, Math.max(2, max));
                        mRightVal = mLeftVal;
                        mRightExpr = (mLeftVal * c) + " ÷ " + c;
                    } else {
                        int c = getRand(2, max);
                        int d = getRand(2, max);
                        mRightVal = c * d;
                        mRightExpr = c + " × " + d;
                    }
                    break;
                }
            }
        } while (tries++ < 35 && seenProblem(mLeftExpr, mRightExpr));

        if (mLeftVal < mRightVal) {
            mExpectedOp = "<";
        } else if (mLeftVal > mRightVal) {
            mExpectedOp = ">";
        } else {
            mExpectedOp = "=";
        }
    }

    @Override
    public boolean onAnswerGiven(String answer) {
        boolean isRight = mExpectedOp.equals(answer);
        if (isRight) {
            TextView circleView = findViewById(R.id.compare_circle);
            if (circleView != null) {
                circleView.setText(mExpectedOp);
            }
        }
        answerDone(isRight, mLeftExpr + " ○ " + mRightExpr, mExpectedOp, answer);
        return isRight;
    }

    @Override
    protected int onCalculatePoints() {
        return super.onCalculatePoints() * 15;
    }
}
