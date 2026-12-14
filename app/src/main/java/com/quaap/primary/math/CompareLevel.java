package com.quaap.primary.math;

import android.content.Context;

import com.quaap.primary.R;
import com.quaap.primary.base.StdLevel;
import com.quaap.primary.base.component.InputMode;

public class CompareLevel extends StdLevel {

    public enum Mode {
        NUMBERS,
        SIGNED_NUMBERS,
        EXPR_ADD_SUB,
        EXPR_MUL_DIV
    }

    private final Mode mMode;
    private final int mMaxNum;

    public CompareLevel(int subjectkey, Mode mode, int maxNum, int rounds) {
        super(subjectkey, rounds, InputMode.Buttons);
        mMode = mode;
        mMaxNum = maxNum;
    }

    public Mode getMode() {
        return mMode;
    }

    public int getMaxNum() {
        return mMaxNum;
    }

    @Override
    public String getDescription(Context context) {
        switch (mMode) {
            case NUMBERS:
                return context.getString(R.string.level_desc_compare_num, mMaxNum);
            case SIGNED_NUMBERS:
                return context.getString(R.string.level_desc_compare_neg, mMaxNum);
            case EXPR_ADD_SUB:
            case EXPR_MUL_DIV:
            default:
                return context.getString(R.string.level_desc_compare_expr, mMaxNum);
        }
    }

    @Override
    public String getShortDescription(Context context) {
        return getDescription(context);
    }
}
