package com.quaap.primary.base.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.quaap.primary.R;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static android.content.Context.MODE_PRIVATE;

/**
 * Created by tom on 12/20/16.
 * <p>
 * Copyright (C) 2016  tom
 * Modified 2026 for Haoke Community Edition (defensive StringSet copies, canonical default user key, avatar cleanup).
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
public class AppData {

    public static final String DEFAULT_USER_KEY = "Default";
    private static final String USERS_KEY = "users";
    private final SharedPreferences mPrefs;

    private final Context mContext;
    private final Map<String, UserData> users = new HashMap<>();

    private AppData(Context context) {
        mContext = context.getApplicationContext();
        mPrefs = mContext.getSharedPreferences("app", MODE_PRIVATE);
    }

    public static AppData getAppData(Context context) {
        return new AppData(context);
    }

    public static UserData.Subject getSubjectForUser(Context context, String username, String subject) {
        if (username == null || subject == null) {
            return null;
        }
        UserData user = AppData.getAppData(context).getUser(username);
        return user != null ? user.getSubjectForUser(subject) : null;
    }

    public static String getDisplayName(Context context, String username) {
        if (username == null) {
            return "";
        }
        if (DEFAULT_USER_KEY.equals(username)) {
            return context.getString(R.string.defaultUserName);
        }
        return username;
    }

    public static <T extends Comparable<? super T>> List<T> sort(Collection<T> collection) {
        List<T> list = new ArrayList<>(collection);
        Collections.sort(list);
        return list;
    }

    Context getContext() {
        return mContext;
    }

    public void setLastSelectedUser(String username) {
        mPrefs.edit().putString("lastselecteduser", username).apply();
    }

    public String getLastSelectedUser(String defaultname) {
        String last = mPrefs.getString("lastselecteduser", defaultname);
        if (last != null && getUsersSet().contains(last)) {
            return last;
        }
        return defaultname;
    }

    public List<String> listUsers() {
        List<String> sorted = sort(getUsersSet());
        if (sorted.remove(DEFAULT_USER_KEY)) {
            sorted.add(0, DEFAULT_USER_KEY);
        }
        return sorted;
    }

    private Set<String> getUsersSet() {
        Set<String> stored = mPrefs.getStringSet(USERS_KEY, null);
        if (stored == null) {
            return new TreeSet<>();
        }
        return new TreeSet<>(stored);
    }

    public UserData addUser(String username, String avatar) {
        if (username == null || username.trim().isEmpty()) {
            return null;
        }
        Set<String> usernames = getUsersSet();
        if (usernames.contains(username)) {
            return null;
        }
        usernames.add(username);
        mPrefs.edit().putStringSet(USERS_KEY, usernames).apply();

        UserData user = getUser(username);
        if (avatar != null && !avatar.isEmpty()) {
            user.setAvatar(avatar);
        }
        return user;
    }

    public void ensureDefaultUser() {
        Set<String> usernames = getUsersSet();
        if (!usernames.contains(DEFAULT_USER_KEY)) {
            addUser(DEFAULT_USER_KEY, UserData.avatars[0]);
        } else {
            UserData def = getUser(DEFAULT_USER_KEY);
            setAvatarInUse(def.getAvatar(), true);
        }
    }

    private boolean avatarInUse(String avatar) {
        return mPrefs.getBoolean("avatar:" + avatar, false);
    }

    public void setAvatarInUse(String avatar, boolean inuse) {
        if (avatar != null) {
            mPrefs.edit().putBoolean("avatar:" + avatar, inuse).apply();
        }
    }

    public UserData getUser(String username) {
        if (username == null) {
            return null;
        }
        UserData data = users.get(username);
        if (data == null) {
            data = new UserData(this, username);
            users.put(username, data);
        }
        return data;
    }

    public boolean deleteUser(String username) {
        if (username == null || DEFAULT_USER_KEY.equals(username)) {
            return false;
        }
        UserData user = getUser(username);
        if (user != null) {
            user.delete();
        }
        users.remove(username);

        Set<String> usernames = getUsersSet();
        if (usernames.remove(username)) {
            mPrefs.edit().putStringSet(USERS_KEY, usernames).apply();
            return true;
        }
        return false;
    }

    public List<String> getUnusedAvatars() {
        return getUnusedAvatars(null);
    }

    public List<String> getUnusedAvatars(String additional) {
        List<String> avatarlist = new ArrayList<>();
        for (String avatar : UserData.avatars) {
            if (!avatarInUse(avatar) || avatar.equals(additional)) {
                avatarlist.add(avatar);
            }
        }
        if (additional != null && !avatarlist.contains(additional)) {
            avatarlist.add(additional);
        }
        if (avatarlist.isEmpty()) {
            Collections.addAll(avatarlist, UserData.avatars);
        }
        Collections.sort(avatarlist);
        return avatarlist;
    }
}
