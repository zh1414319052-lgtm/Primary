package com.quaap.primary;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (Issue #12 default avatar edit, category filters, locale-safe default user key, quiet first launch).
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

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.SubjectMenuActivity;
import com.quaap.primary.base.component.HorzItemList;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.base.data.DailyGoalManager;
import com.quaap.primary.base.data.MistakeBook;
import com.quaap.primary.base.data.SubjectGroup;
import com.quaap.primary.base.data.Subjects;
import com.quaap.primary.base.data.UserData;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends CommonBaseActivity {

    public static final String USERNAME = "username";
    public static final String SUBJECTCODE = "subjectcode";
    public static final String LEVELSETDONE = "levelsetdone";

    private List<String> avatarlist = new ArrayList<>();
    private HorzItemList userlist;
    private HorzItemList subjectlist;
    private boolean new_user_shown = false;
    private String editingUsername = null;
    private SubjectGroup activeGroupFilter = null;

    private AppData appdata;
    private Subjects subjectDescs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setupToolbarAndInsets(findViewById(R.id.login_root), toolbar, false);

        appdata = AppData.getAppData(this);
        appdata.ensureDefaultUser();
        subjectDescs = Subjects.getInstance(this);

        createNewUserArea();
        setupCategoryFilters();

        View deleteUserLink = findViewById(R.id.delete_user_link);
        deleteUserLink.setOnClickListener(view -> {
            final String selected = userlist != null ? userlist.getSelected() : null;
            if (selected == null || AppData.DEFAULT_USER_KEY.equals(selected)) {
                return;
            }
            new AlertDialog.Builder(MainActivity.this)
                    .setTitle(R.string.delete_user)
                    .setMessage(getString(R.string.sure_delete_user, AppData.getDisplayName(this, selected)))
                    .setPositiveButton(R.string.delete, (dialog, which) -> deleteUser(selected))
                    .setNegativeButton(R.string.cancel, null)
                    .show();
        });

        View editUserLink = findViewById(R.id.edit_user_link);
        editUserLink.setOnClickListener(view -> {
            if (userlist != null && userlist.hasSelected()) {
                showNewUserArea(true, true);
            }
        });

        Button goButton = findViewById(R.id.login_button);
        goButton.setOnClickListener(view -> startSelectedSubject());

        setupQuickTools();
    }

    private void setupQuickTools() {
        findViewById(R.id.tool_btn_mistakes).setOnClickListener(v -> launchToolActivity(MistakeNotebookActivity.class));
        findViewById(R.id.tool_btn_custom).setOnClickListener(v -> launchToolActivity(CustomPracticeActivity.class));
        findViewById(R.id.tool_btn_sprint).setOnClickListener(v -> launchToolActivity(SprintActivity.class));
        findViewById(R.id.tool_btn_pdf).setOnClickListener(v -> launchToolActivity(WorksheetExportActivity.class));
    }

    private void launchToolActivity(Class<?> cls) {
        String user = (userlist != null && userlist.hasSelected())
                ? userlist.getSelected()
                : appdata.getLastSelectedUser(AppData.DEFAULT_USER_KEY);
        Intent intent = new Intent(this, cls);
        intent.putExtra(USERNAME, user);
        startActivity(intent);
    }

    private void updateDailyGoalAndToolBadges(String username) {
        if (username == null) return;
        DailyGoalManager goalMgr = new DailyGoalManager(this, username);
        int solved = goalMgr.getTodaySolvedCount();
        int target = goalMgr.getDailyTarget();
        int streak = goalMgr.getStreakDays();

        ProgressBar bar = findViewById(R.id.daily_goal_bar);
        TextView txt = findViewById(R.id.daily_goal_text);
        TextView streakBadge = findViewById(R.id.daily_streak_badge);

        if (bar != null) {
            bar.setMax(target);
            bar.setProgress(Math.min(solved, target));
        }
        if (txt != null) {
            String progress = getString(R.string.daily_goal_progress, solved, target);
            if (solved >= target) {
                txt.setText(progress + " · " + getString(R.string.daily_goal_done));
                txt.setTextColor(ContextCompat.getColor(this, R.color.status_correct));
            } else {
                txt.setText(progress);
                txt.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            }
        }
        if (streakBadge != null) {
            if (streak > 0) {
                streakBadge.setVisibility(View.VISIBLE);
                streakBadge.setText(getString(R.string.daily_streak_days, streak));
            } else {
                streakBadge.setVisibility(View.GONE);
            }
        }

        int mistakes = new MistakeBook(this, username).getCount();
        TextView mistakeTxt = findViewById(R.id.tool_txt_mistakes);
        if (mistakeTxt != null) {
            mistakeTxt.setText(mistakes > 0
                    ? getString(R.string.tool_mistakes_count, mistakes)
                    : getString(R.string.tool_mistakes));
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        subjectDescs = Subjects.getInstance(this);
        appdata.ensureDefaultUser();

        updateUserList();
        selectUser(appdata.getLastSelectedUser(AppData.DEFAULT_USER_KEY));
    }

    private void setupCategoryFilters() {
        TextView chipAll = findViewById(R.id.chip_filter_all);
        TextView chipMath = findViewById(R.id.chip_filter_math);
        TextView chipTime = findViewById(R.id.chip_filter_time);
        TextView chipLang = findViewById(R.id.chip_filter_lang);

        View.OnClickListener listener = v -> {
            int id = v.getId();
            if (id == R.id.chip_filter_math) {
                activeGroupFilter = SubjectGroup.Math;
            } else if (id == R.id.chip_filter_time) {
                activeGroupFilter = SubjectGroup.TimeMoney;
            } else if (id == R.id.chip_filter_lang) {
                activeGroupFilter = SubjectGroup.LanguageArts;
            } else {
                activeGroupFilter = null;
            }
            updateFilterChipStyles();
            updateSubjectList();
        };

        chipAll.setOnClickListener(listener);
        chipMath.setOnClickListener(listener);
        chipTime.setOnClickListener(listener);
        chipLang.setOnClickListener(listener);
        updateFilterChipStyles();
    }

    private void updateFilterChipStyles() {
        styleChip(findViewById(R.id.chip_filter_all), activeGroupFilter == null);
        styleChip(findViewById(R.id.chip_filter_math), activeGroupFilter == SubjectGroup.Math);
        styleChip(findViewById(R.id.chip_filter_time), activeGroupFilter == SubjectGroup.TimeMoney);
        styleChip(findViewById(R.id.chip_filter_lang), activeGroupFilter == SubjectGroup.LanguageArts);
    }

    private void styleChip(TextView chip, boolean selected) {
        if (chip == null) return;
        chip.setBackgroundResource(selected ? R.drawable.bg_chip_selected : R.drawable.bg_chip_unselected);
        chip.setTextColor(ContextCompat.getColor(this, selected ? R.color.text_on_primary : R.color.text_primary));
    }

    private void updateSubjectList() {
        List<String> filteredCodes = subjectDescs.getCodesForGroup(activeGroupFilter);
        final String[] subcodes = filteredCodes.toArray(new String[0]);

        if (subjectlist != null) {
            subjectlist.clear();
            subjectlist.populate(subcodes);
        } else {
            subjectlist = new HorzItemList(this, R.id.subject_horz_list, R.layout.subject_view, subcodes) {

                @Override
                protected void onItemClicked(String key, ViewGroup item) {
                    setSubjectDesc(key);
                }

                @Override
                protected void populateItem(String key, ViewGroup item, int i) {
                    Subjects.Desc desc = subjectDescs.get(key);
                    if (desc == null) return;

                    setItemTextField(item, R.id.subjectview_code, key);
                    setItemTextField(item, R.id.subjectview_name, desc.getName(MainActivity.this));
                    setItemBackground(item, R.id.subjectview_code, desc.getGroup().getColor(MainActivity.this));

                    String username = userlist != null ? userlist.getSelected() : null;
                    TextView statusView = item.findViewById(R.id.subjectview_status);
                    if (username != null) {
                        UserData.Subject subject = AppData.getSubjectForUser(MainActivity.this, username, key);
                        if (subject != null && subject.getSubjectCompleted()) {
                            statusView.setText(R.string.setcompleted);
                            statusView.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.status_correct));
                        } else if (subject != null && (subject.getTotalPoints() != 0 || subject.getLevelNum() >= 0)) {
                            statusView.setText(getString(R.string.level, subject.getHighestLevelNum() + 1));
                            statusView.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.colorPrimary));
                        } else {
                            statusView.setText(R.string.not_started);
                            statusView.setTextColor(ContextCompat.getColor(MainActivity.this, R.color.text_muted));
                        }
                    }
                }
            };
            subjectlist.showAddButton(false);
        }

        if (userlist != null && userlist.hasSelected() && subcodes.length > 0) {
            String sub = appdata.getUser(userlist.getSelected()).getLatestSubject();
            if (sub == null || !filteredCodes.contains(sub)) {
                sub = subcodes[0];
            } else if (getIntent().getBooleanExtra(LEVELSETDONE, false)) {
                String subnext = subjectDescs.getNextCode(sub);
                if (subnext != null && filteredCodes.contains(subnext)) {
                    sub = subnext;
                }
                getIntent().removeExtra(LEVELSETDONE);
            }
            subjectlist.setSelected(sub);
            setSubjectDesc(sub);
        }
    }

    private void startSelectedSubject() {
        if (userlist != null && userlist.hasSelected() && subjectlist != null) {
            String code = subjectlist.getSelected();
            if (code != null) {
                UserData user = appdata.getUser(userlist.getSelected());
                if (user != null) {
                    user.setLatestSubject(code);
                }
                try {
                    Intent intent = new Intent(MainActivity.this, SubjectMenuActivity.class);
                    intent.putExtra(SUBJECTCODE, code);
                    intent.putExtra(USERNAME, userlist.getSelected());
                    startActivity(intent);
                } catch (Exception e) {
                    Log.e("Primary", "Can't load " + code, e);
                }
            }
        }
    }

    private void setSubjectDesc(String code) {
        Subjects.Desc desc = subjectDescs.get(code);
        if (desc != null) {
            TextView titleView = findViewById(R.id.subject_selected_title);
            TextView descView = findViewById(R.id.subject_desc);
            titleView.setText(desc.getCode() + " · " + desc.getName(this));
            descView.setText(desc.getDesc(this));
        }
    }

    private void createNewUserArea() {
        populateAvatarSpinner();

        Button userCancel = findViewById(R.id.user_cancel_button);
        userCancel.setOnClickListener(view -> {
            EditText namebox = findViewById(R.id.username_input);
            goAwayKeys(namebox);
            String restoreUser = editingUsername != null ? editingUsername : appdata.getLastSelectedUser(AppData.DEFAULT_USER_KEY);
            showNewUserArea(false);
            selectUser(restoreUser);
        });

        Button userAdded = findViewById(R.id.user_added_button);
        userAdded.setOnClickListener(view -> {
            Spinner avatarspinner = findViewById(R.id.user_avatar_spinner);
            EditText newnamebox = findViewById(R.id.username_input);
            String rawName = newnamebox.getText().toString().trim();

            if (!new_user_shown) {
                return;
            }
            if (rawName.isEmpty()) {
                Toast.makeText(MainActivity.this, R.string.name_short, Toast.LENGTH_SHORT).show();
                return;
            }
            if (rawName.contains("/") || rawName.contains("\\")) {
                Toast.makeText(MainActivity.this, R.string.name_invalid, Toast.LENGTH_SHORT).show();
                return;
            }
            if (rawName.length() > 12) {
                Toast.makeText(MainActivity.this, R.string.name_long, Toast.LENGTH_SHORT).show();
                return;
            }
            if (AppData.DEFAULT_USER_KEY.equalsIgnoreCase(rawName) || rawName.equals(getString(R.string.defaultUserName))) {
                Toast.makeText(MainActivity.this, R.string.name_in_use, Toast.LENGTH_SHORT).show();
                return;
            }

            String selectedAvatar = avatarspinner.getSelectedItem() != null
                    ? (String) avatarspinner.getSelectedItem()
                    : UserData.avatars[0];

            UserData user = addUser(rawName, selectedAvatar);
            if (user != null) {
                goAwayKeys(newnamebox);
                userlist.addItem(rawName);
                showNewUserArea(false);
                selectUser(rawName);
            } else {
                Toast.makeText(MainActivity.this, R.string.name_in_use, Toast.LENGTH_SHORT).show();
            }
        });

        Button userChanged = findViewById(R.id.user_change_button);
        userChanged.setOnClickListener(view -> {
            EditText namebox = findViewById(R.id.username_input);
            goAwayKeys(namebox);

            String username = editingUsername;
            if (username == null) {
                showNewUserArea(false);
                return;
            }
            Spinner avatarspinner = findViewById(R.id.user_avatar_spinner);
            String avatar = (String) avatarspinner.getSelectedItem();
            if (avatar != null) {
                setUserAvatar(username, avatar);
                View userview = userlist.getItem(username);
                if (userview != null) {
                    TextView txtavatar = userview.findViewById(R.id.userimage_avatar);
                    if (txtavatar != null) {
                        txtavatar.setText(avatar);
                    }
                }
            }
            showNewUserArea(false);
            selectUser(username);
        });
    }

    private void goAwayKeys(EditText input) {
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) {
            if (input != null && input.getWindowToken() != null) {
                imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
            } else if (getCurrentFocus() != null && getCurrentFocus().getWindowToken() != null) {
                imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
            }
        }
    }

    private void populateAvatarSpinner() {
        populateAvatarSpinner(null);
    }

    private void populateAvatarSpinner(String additional) {
        avatarlist = appdata.getUnusedAvatars(additional);
        Spinner avatarspinner = findViewById(R.id.user_avatar_spinner);
        avatarspinner.setAdapter(new ArrayAdapter<>(this, R.layout.spinner_item, avatarlist));
    }

    private void setUserAvatar(String username, String avatar) {
        UserData user = appdata.getUser(username);
        if (user != null) {
            user.setAvatar(avatar);
            populateAvatarSpinner();
        }
    }

    private UserData addUser(String username, String avatar) {
        UserData user = appdata.addUser(username, avatar);
        if (user != null) {
            populateAvatarSpinner();
        }
        return user;
    }

    private void deleteUser(String username) {
        if (username != null && !AppData.DEFAULT_USER_KEY.equals(username)) {
            appdata.deleteUser(username);
            userlist.removeItem(username);
            populateAvatarSpinner();
            selectUser(AppData.DEFAULT_USER_KEY);
        }
    }

    private void updateUserList() {
        List<String> usernames = appdata.listUsers();

        if (userlist != null) {
            userlist.clear();
            userlist.populate(usernames.toArray(new String[0]));
        } else {
            userlist = new HorzItemList(this, R.id.user_horz_list, R.layout.user_avatar, usernames.toArray(new String[0])) {
                @Override
                protected void onNewItemClicked() {
                    showNewUserArea(true, false);
                }

                @Override
                protected void onItemClicked(String key, ViewGroup item) {
                    showNewUserArea(false);
                    selectUser(key);
                }

                @Override
                protected void populateItem(String key, ViewGroup item, int i) {
                    UserData user = appdata.getUser(key);
                    if (user == null) return;
                    setItemTextField(item, R.id.username_avatar, AppData.getDisplayName(MainActivity.this, user.getUsername()));
                    setItemTextField(item, R.id.userimage_avatar, user.getAvatar());

                    int utot = user.getTotalPoints();
                    int utod = user.getTodayPoints();

                    StringBuilder uscore = new StringBuilder();
                    if (utod > 0) {
                        uscore.append(getString(R.string.today_score, utod));
                    }
                    if (utot > 0) {
                        if (uscore.length() > 0) uscore.append(" · ");
                        uscore.append(getString(R.string.total_score, utot));
                    }
                    TextView scoreView = item.findViewById(R.id.userscore_avatar);
                    if (uscore.length() > 0) {
                        scoreView.setVisibility(View.VISIBLE);
                        scoreView.setText(uscore.toString());
                    } else {
                        scoreView.setVisibility(View.GONE);
                    }
                }
            };
        }
    }

    private void selectUser(String username) {
        if (userlist == null) return;
        userlist.setSelected(username);

        View userControlsArea = findViewById(R.id.user_controls_area);
        View deleteUserLink = findViewById(R.id.delete_user_link);
        Button goButton = findViewById(R.id.login_button);

        if (userlist.hasSelected()) {
            showSteps2and3(true);
            userControlsArea.setVisibility(View.VISIBLE);
            // Issue #12 fix: Default user can change avatar; only non-default users can be deleted.
            boolean isDefault = AppData.DEFAULT_USER_KEY.equals(userlist.getSelected());
            deleteUserLink.setVisibility(isDefault ? View.GONE : View.VISIBLE);

            updateSubjectList();
            updateDailyGoalAndToolBadges(userlist.getSelected());
            goButton.setEnabled(subjectlist != null && subjectlist.hasSelected());
            appdata.setLastSelectedUser(userlist.getSelected());
        } else {
            showSteps2and3(false);
            userControlsArea.setVisibility(View.GONE);
            goButton.setEnabled(false);
        }
    }

    private void showSteps2and3(boolean show) {
        LinearLayout steps2and3 = findViewById(R.id.steps2and3);
        steps2and3.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private void showNewUserArea(boolean show) {
        showNewUserArea(show, false);
    }

    private void showNewUserArea(boolean show, boolean edit) {
        LinearLayout newUserArea = findViewById(R.id.login_new_user_area);
        TextView panelTitle = findViewById(R.id.new_user_panel_title);
        EditText nametxt = findViewById(R.id.username_input);
        Spinner avatarspinner = findViewById(R.id.user_avatar_spinner);
        Button userChangeButton = findViewById(R.id.user_change_button);
        Button userAddedButton = findViewById(R.id.user_added_button);

        if (show) {
            if (edit) {
                editingUsername = userlist.getSelected();
                panelTitle.setText(R.string.edit_user_title);
                nametxt.setEnabled(false);
                userAddedButton.setVisibility(View.GONE);
                userChangeButton.setVisibility(View.VISIBLE);
                UserData user = appdata.getUser(editingUsername);
                if (user != null) {
                    populateAvatarSpinner(user.getAvatar());
                    nametxt.setText(AppData.getDisplayName(this, user.getUsername()));
                    int aindex = avatarlist.indexOf(user.getAvatar());
                    if (aindex >= 0) {
                        avatarspinner.setSelection(aindex);
                    }
                }
            } else {
                editingUsername = null;
                panelTitle.setText(R.string.add_user);
                nametxt.setEnabled(true);
                populateAvatarSpinner();
                if (!avatarlist.isEmpty()) {
                    avatarspinner.setSelection((int) (Math.random() * avatarlist.size()));
                }
                nametxt.setText("");
                userAddedButton.setVisibility(View.VISIBLE);
                userChangeButton.setVisibility(View.GONE);
            }
            newUserArea.setVisibility(View.VISIBLE);
            new_user_shown = true;
            selectUser(null);
            showSteps2and3(false);
        } else {
            editingUsername = null;
            newUserArea.setVisibility(View.GONE);
            new_user_shown = false;
        }
    }
}
