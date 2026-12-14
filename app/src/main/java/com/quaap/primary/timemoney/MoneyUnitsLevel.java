package com.quaap.primary.timemoney;

import android.content.Context;

import com.quaap.primary.R;
import com.quaap.primary.base.StdLevel;
import com.quaap.primary.base.component.InputMode;

public class MoneyUnitsLevel extends StdLevel {

    public enum Mode {
        MONEY_CONVERT,
        MONEY_CHANGE,
        UNIT_LENGTH,
        UNIT_TIME,
        UNIT_MASS,
        UNIT_MIXED
    }

    private final Mode mMode;

    public MoneyUnitsLevel(int subjectkey, Mode mode, int rounds, InputMode inputMode) {
        super(subjectkey, rounds, inputMode);
        mMode = mode;
    }

    public Mode getMode() {
        return mMode;
    }

    @Override
    public String getDescription(Context context) {
        switch (mMode) {
            case MONEY_CONVERT:
                return context.getString(R.string.level_desc_money_convert);
            case MONEY_CHANGE:
                return context.getString(R.string.level_desc_money_change);
            case UNIT_LENGTH:
                return context.getString(R.string.level_desc_unit_length);
            case UNIT_TIME:
                return context.getString(R.string.level_desc_unit_time);
            case UNIT_MASS:
                return context.getString(R.string.level_desc_unit_mass);
            case UNIT_MIXED:
            default:
                return context.getString(R.string.level_desc_unit_mixed);
        }
    }

    @Override
    public String getShortDescription(Context context) {
        return getDescription(context);
    }
}
