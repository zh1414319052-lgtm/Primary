package com.quaap.primary.base.data;

import android.content.Context;

import com.quaap.primary.Levels;
import com.quaap.primary.base.AppLocaleHelper;
import com.quaap.primary.base.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Created by tom on 12/25/16.
 * <p>
 * Copyright (C) 2016  tom
 * Modified 2026 for Haoke Community Edition (locale-aware refresh & deterministic level numbering).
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
public class Subjects {

    private static Subjects inst;
    private static String instLangTag;

    private final Desc[] subjects;
    private final Map<String, Desc> subjectMap = new HashMap<>();
    private final List<String> codes = new ArrayList<>();

    private Subjects(Context context) {
        subjects = loadSubjects(context);
        for (Desc subject : subjects) {
            subjectMap.put(subject.getCode(), subject);
            codes.add(subject.getCode());
        }
    }

    public synchronized static Subjects getInstance(Context context) {
        String currentTag = AppLocaleHelper.resolveCurrentTargetTag();
        if (inst == null || !currentTag.equals(instLangTag)) {
            inst = new Subjects(context);
            instLangTag = currentTag;
        }
        return inst;
    }

    private static Desc[] loadSubjects(Context context) {
        return Levels.getSubjectInstances(context);
    }

    public List<String> getCodes() {
        return codes;
    }

    public List<String> getCodesForGroup(SubjectGroup group) {
        if (group == null) {
            return new ArrayList<>(codes);
        }
        List<String> filtered = new ArrayList<>();
        for (Desc d : subjects) {
            if (d.getGroup() == group) {
                filtered.add(d.getCode());
            }
        }
        return filtered;
    }

    public String getNextCode(String code) {
        int pos = codes.indexOf(code);
        if (pos >= 0 && pos + 1 < codes.size()) {
            return codes.get(pos + 1);
        }
        return null;
    }

    public int getCount() {
        return subjects.length;
    }

    public Desc get(String code) {
        return subjectMap.get(code);
    }

    public Desc get(int num) {
        return subjects[num];
    }

    public static class Desc {

        private final SubjectGroup group;
        private final String code;
        private final int nameResId;
        private final int descResId;
        private final String name;
        private final String desc;
        private final Class<?> activityclass;
        private final Level[] levels;

        public Desc(Context context, SubjectGroup group, int codeRes, int nameRes, int descRes, Class<?> activityClass, Level[] levels) {
            this.group = group;
            this.code = context.getString(codeRes);
            this.nameResId = nameRes;
            this.descResId = descRes;
            this.name = context.getString(nameRes);
            this.desc = context.getString(descRes);
            this.activityclass = activityClass;
            this.levels = levels;
            for (int i = 0; i < levels.length; i++) {
                levels[i].setLevelNum(i + 1);
            }
        }

        public String getCode() {
            return code;
        }

        public String getName() {
            return name;
        }

        public String getName(Context context) {
            return context.getString(nameResId);
        }

        public String getDesc() {
            return desc;
        }

        public String getDesc(Context context) {
            return context.getString(descResId);
        }

        public Class<?> getActivityclass() {
            return activityclass;
        }

        public Level[] getLevels() {
            return levels;
        }

        public SubjectGroup getGroup() {
            return group;
        }
    }
}
