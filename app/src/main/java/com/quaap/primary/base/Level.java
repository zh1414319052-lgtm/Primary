package com.quaap.primary.base;

import android.content.Context;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (removed leaking static level counter).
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
public abstract class Level {

    private final int mRounds;
    private int mLevel = 1;
    private final int mSubjectkey;

    Level(int subjectkey, int rounds) {
        mSubjectkey = subjectkey;
        mRounds = rounds;
    }

    public void setLevelNum(int levelNum) {
        mLevel = levelNum;
    }

    public abstract String getDescription(Context context);

    public abstract String getShortDescription(Context context);

    public int getLevelNum() {
        return mLevel;
    }

    public int getRounds() {
        return mRounds;
    }

    public int getSubjectkey() {
        return mSubjectkey;
    }
}
