package com.quaap.primary.math;

import android.content.Context;

import com.quaap.primary.R;
import com.quaap.primary.base.StdLevel;
import com.quaap.primary.base.component.InputMode;

public class ExtraMathLevel extends StdLevel {

    public enum Mode {
        BLANK_ADD_SUB,
        BLANK_MUL_DIV,
        REMAINDER,
        MIXED_TWO_STEP,
        MIXED_PAREN
    }

    private final Mode mMode;
    private final int mMaxNum;

    public ExtraMathLevel(int subjectkey, Mode mode, int maxNum, int rounds, InputMode inputMode) {
        super(subjectkey, rounds, inputMode);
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
            case BLANK_ADD_SUB:
                return context.getString(R.string.level_desc_blank_addsub, mMaxNum);
            case BLANK_MUL_DIV:
                return context.getString(R.string.level_desc_blank_muldiv, mMaxNum);
            case REMAINDER:
                return context.getString(R.string.level_desc_remainder, mMaxNum);
            case MIXED_TWO_STEP:
                return context.getString(R.string.level_desc_mixed_ops);
            case MIXED_PAREN:
            default:
                return context.getString(R.string.level_desc_mixed_paren);
        }
    }

    @Override
    public String getShortDescription(Context context) {
        return getDescription(context);
    }
}
