package com.quaap.primary.base;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (lifecycle-safe handlers & completion dialog, startover fix, modernized HUD & choice buttons).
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

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.media.AudioManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.quaap.primary.MainActivity;
import com.quaap.primary.Primary;
import com.quaap.primary.R;
import com.quaap.primary.base.component.ActivityWriter;
import com.quaap.primary.base.component.Keyboard;
import com.quaap.primary.base.component.ScratchpadHelper;
import com.quaap.primary.base.component.SoundEffects;
import com.quaap.primary.base.component.TactileMotion;
import com.quaap.primary.base.data.AppData;
import com.quaap.primary.base.data.DailyGoalManager;
import com.quaap.primary.base.data.MistakeBook;
import com.quaap.primary.base.data.Subjects;
import com.quaap.primary.base.data.UserData;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public abstract class SubjectBaseActivity extends CommonBaseActivity {

    public static final String LEVELNUM = "levelnum";
    public static final String START_AT_ZERO = "startover";
    private static final int PROB_START_PREDELAY = 350;
    private static final int PROB_START_POSTDELAY = 250;
    private static final int STATUS_TIMEOUT = 1400;
    private static final int ONWRONG_DELAY = 800;

    protected static final int INPUTTYPE_TEXT = InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_CLASS_TEXT;
    protected static final int INPUTTYPE_NUMBER = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED | InputType.TYPE_NUMBER_FLAG_DECIMAL;
    protected static final int INPUTTYPE_TIME = InputType.TYPE_CLASS_DATETIME | InputType.TYPE_DATETIME_VARIATION_TIME;

    final protected Handler handler = new Handler(Looper.getMainLooper());
    private final int layoutId;
    protected int correct = 0;
    private int incorrect = 0;
    private int levelnum = 0;
    private UserData.Subject mSubjectData;
    private int highestLevelnum = 0;
    private int totalCorrect = 0;
    private int totalIncorrect = 0;
    private int tscore = 0;
    private int todaysScore = 0;
    private long starttime = System.currentTimeMillis();
    private ActivityWriter actwriter;
    private int correctInARow = 0;
    private boolean useInARow = true;
    private String bonuses;
    private Subjects.Desc mSubject;
    private String mSubjectCode;
    private final int[] fasttimes = {1000, 2000, 3000};
    private Level[] levels;
    private String username;
    private boolean startover;
    private AlertDialog levelCompleteDialog;
    private boolean levelCompletedPending = false;
    private boolean readyForProblem = true;
    private boolean resumeDone = false;
    private List<String> seenProblems = new ArrayList<>();
    private SharedPreferences appPreferences;
    private int maxseensize = 40;
    private long timespent;
    private boolean timeMeasured;
    private String correctStatus;
    private String lastCompletedAccuracy = "100%";

    private SoundEffects soundEffects;
    private MistakeBook mMistakeBook;
    private DailyGoalManager mDailyGoalManager;
    private ScratchpadHelper mScratchpadHelper;

    protected SubjectBaseActivity(int layoutIdtxt) {
        layoutId = layoutIdtxt;
    }

    protected static int getRand(int upper) {
        return getRand(0, upper);
    }

    protected static int getRand(int lower, int upper) {
        if (upper < lower) {
            int tmp = lower;
            lower = upper;
            upper = tmp;
        }
        return (int) (Math.random() * (upper + 1 - lower)) + lower;
    }

    protected boolean isActivityActive() {
        return !isFinishing() && !isDestroyed();
    }

    protected boolean isLevelCompletedPending() {
        return levelCompletedPending;
    }

    private Level getLevel(int leveln) {
        int clamped = Math.max(0, Math.min(leveln, levels.length - 1));
        return levels[clamped];
    }

    protected Level getLevel() {
        return getLevel(levelnum);
    }

    private void showProb() {
        handler.postDelayed(() -> {
            if (!isActivityActive()) return;
            if (mScratchpadHelper != null) {
                mScratchpadHelper.clear();
                mScratchpadHelper.hide();
            }
            onBeforeShowProb();
            handler.postDelayed(() -> {
                if (!isActivityActive()) return;
                onShowProbImpl();
                onAfterShowProb();
                startTimer();
            }, PROB_START_POSTDELAY);
        }, PROB_START_PREDELAY);
    }

    protected abstract void onBeforeShowProb();

    protected abstract void onShowProbImpl();

    protected abstract void onAfterShowProb();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        soundEffects = ((Primary) getApplicationContext()).getSoundEffects();
        appPreferences = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());

        if (savedInstanceState == null) {
            Intent intent = getIntent();
            levelnum = intent.getIntExtra(LEVELNUM, 0);
            username = intent.getStringExtra(MainActivity.USERNAME);
            mSubjectCode = intent.getStringExtra(MainActivity.SUBJECTCODE);
            startover = intent.getBooleanExtra(START_AT_ZERO, false);
        } else {
            levelnum = savedInstanceState.getInt(LEVELNUM, 0);
            username = savedInstanceState.getString(MainActivity.USERNAME);
            mSubjectCode = savedInstanceState.getString(MainActivity.SUBJECTCODE);
            startover = false;
        }

        Subjects subjects = Subjects.getInstance(this);
        mSubject = mSubjectCode != null ? subjects.get(mSubjectCode) : null;
        if (mSubject == null || username == null) {
            finish();
            return;
        }
        levels = mSubject.getLevels();
        levelnum = Math.max(0, Math.min(levelnum, levels.length - 1));

        mSubjectData = AppData.getSubjectForUser(this, username, mSubjectCode);
        if (mSubjectData == null) {
            finish();
            return;
        }
        mMistakeBook = new MistakeBook(this, username);
        mDailyGoalManager = new DailyGoalManager(this, username);

        setContentView(layoutId);
        mScratchpadHelper = new ScratchpadHelper(this);

        setupTactileTopBar(findViewById(R.id.std_game), mSubject.getName(this), true);
        bindTopBarScratchpad(() -> {
            if (mScratchpadHelper != null) {
                mScratchpadHelper.toggle();
            }
        });

        setVolumeControlStream(AudioManager.STREAM_MUSIC);
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        super.onCreateOptionsMenu(menu);
        android.view.MenuItem item = menu.findItem(R.id.menu_scratchpad);
        if (item != null) {
            item.setVisible(true);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == R.id.menu_scratchpad) {
            if (mScratchpadHelper != null) {
                mScratchpadHelper.toggle();
            }
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        outState.putInt(LEVELNUM, levelnum);
        outState.putString(MainActivity.SUBJECTCODE, mSubjectCode);
        outState.putString(MainActivity.USERNAME, username);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mSubject == null || mSubjectData == null) {
            return;
        }

        if (appPreferences.getBoolean("use_csv_preference", false)) {
            try {
                actwriter = new ActivityWriter(this, username, mSubjectCode);
            } catch (IOException e) {
                Log.e("Primary", "Could not write CSV file.", e);
                actwriter = null;
            }
        } else {
            actwriter = null;
        }

        restoreGameData();
        resumeDone = true;
        onShowLevel();
        if (readyForProblem && !levelCompletedPending) {
            showProb();
        }
    }

    @Override
    protected void onPause() {
        handler.removeCallbacksAndMessages(null);
        if (mSubjectData != null) {
            saveGameData();
        }
        if (levelCompleteDialog != null) {
            try {
                levelCompleteDialog.dismiss();
            } catch (Exception ignored) {
            }
            levelCompleteDialog = null;
        }
        try {
            if (actwriter != null) actwriter.close();
            actwriter = null;
        } catch (IOException e) {
            Log.e("Primary", "Error closing activity file.", e);
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private void saveGameData() {
        mSubjectData.setLevelNum(levelnum);
        mSubjectData.setCorrect(correct);
        mSubjectData.setIncorrect(incorrect);
        mSubjectData.setTotalCorrect(totalCorrect);
        mSubjectData.setTotalIncorrect(totalIncorrect);
        mSubjectData.setHighestLevelNum(highestLevelnum);
        mSubjectData.setCorrectInARow(correctInARow);
        mSubjectData.setTotalPoints(tscore);
        mSubjectData.setTodayPoints(todaysScore);
        mSubjectData.setPopUpShown(levelCompletedPending);
        mSubjectData.saveValue("seenProblems", seenProblems);
    }

    private void restoreGameData() {
        boolean showpopup = false;

        if (!startover) {
            int savedLevel = mSubjectData.getLevelNum();
            if (savedLevel >= 0 && savedLevel < levels.length) {
                levelnum = savedLevel;
            }
            correct = mSubjectData.getCorrect();
            incorrect = mSubjectData.getIncorrect();
            correctInARow = mSubjectData.getCorrectInARow();
            showpopup = mSubjectData.getPopUpShown();
            seenProblems = mSubjectData.getValue("seenProblems", seenProblems);
        } else {
            // Reset startover flag after initial start so backgrounding/returning preserves mid-level progress
            startover = false;
            correct = 0;
            incorrect = 0;
            levelCompletedPending = false;
            onDeleteLevelValues();
        }

        totalCorrect = mSubjectData.getTotalCorrect();
        totalIncorrect = mSubjectData.getTotalIncorrect();
        highestLevelnum = mSubjectData.getHighestLevelNum();
        tscore = mSubjectData.getTotalPoints();
        todaysScore = mSubjectData.getTodayPoints();

        View todayview = findViewById(R.id.todays_area);
        if (todayview != null) {
            todayview.setVisibility(todaysScore == tscore ? View.GONE : View.VISIBLE);
        }
        setLevelFields();

        levelCompletedPending = showpopup;
        if (showpopup) {
            final boolean allDone = (levelnum + 1 >= levels.length);
            handler.post(() -> showLevelCompletePopup(allDone));
        }
    }

    private static final String LDKEY = "_level_";

    protected void saveLevelValue(String name, int value) {
        if (mSubjectData != null && !levelCompletedPending) {
            mSubjectData.saveValue(name + LDKEY + levelnum, value);
        }
    }

    protected void saveLevelValue(String name, String value) {
        if (mSubjectData != null && !levelCompletedPending && value != null) {
            mSubjectData.saveValue(name + LDKEY + levelnum, value);
        }
    }

    protected int getSavedLevelValue(String name, int value) {
        return mSubjectData != null ? mSubjectData.getValue(name + LDKEY + levelnum, value) : value;
    }

    protected String getSavedLevelValue(String name, String value) {
        return mSubjectData != null ? mSubjectData.getValue(name + LDKEY + levelnum, value) : value;
    }

    protected void deleteSavedLevelValue(String name) {
        if (mSubjectData != null) {
            mSubjectData.deleteValue(name + LDKEY + levelnum);
        }
    }

    protected void saveLevelValue(String name, Set<String> stringset) {
        if (mSubjectData != null && !levelCompletedPending) {
            mSubjectData.saveValue(name + LDKEY + levelnum, stringset);
        }
    }

    protected void saveLevelValue(String name, List<String> stringlist) {
        if (mSubjectData != null && !levelCompletedPending) {
            mSubjectData.saveValue(name + LDKEY + levelnum, stringlist);
        }
    }

    protected Set<String> getSavedLevelValue(String name, Set<String> stringset) {
        return mSubjectData != null ? mSubjectData.getValue(name + LDKEY + levelnum, stringset) : stringset;
    }

    protected List<String> getSavedLevelValue(String name, List<String> stringlist) {
        return mSubjectData != null ? mSubjectData.getValue(name + LDKEY + levelnum, stringlist) : stringlist;
    }

    private void deleteLevelKeys() {
        if (mSubjectData == null) return;
        Set<String> keys = mSubjectData.getKeys("^.*" + LDKEY + levelnum + "$");
        for (String key : keys) {
            mSubjectData.deleteValue(key);
        }
    }

    protected String join(String sep, List<?> list) {
        return join(sep, list.toArray());
    }

    private String join(String sep, Object... list) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Object item : list) {
            if (first) {
                first = false;
            } else {
                sb.append(sep);
            }
            sb.append(item);
        }
        return sb.toString();
    }

    protected List<Integer> splitInts(String sep, String string) {
        List<Integer> intlist = new ArrayList<>();
        if (string == null || string.trim().isEmpty()) {
            return intlist;
        }
        String[] vals = string.split(sep);
        for (String s : vals) {
            try {
                intlist.add(Integer.parseInt(s.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        return intlist;
    }

    protected abstract void onShowLevel();

    protected void setReadyForProblem(boolean ready) {
        readyForProblem = ready;
        if (readyForProblem && resumeDone && !levelCompletedPending) {
            showProb();
        }
    }

    protected void makeInputBox(final ViewGroup answerlayout, final ViewGroup keypadarea, final AnswerTypedListener listener, int inputttpe, int emwidth, float fontsize) {
        makeInputBox(answerlayout, keypadarea, listener, inputttpe, emwidth, fontsize, null);
    }

    protected void makeInputBox(final ViewGroup answerlayout, final ViewGroup keypadarea, final AnswerTypedListener listener, int inputttpe, int emwidth, float fontsize, final String defaultInput) {
        answerlayout.removeAllViews();
        if (answerlayout instanceof GridLayout) {
            ((GridLayout) answerlayout).setColumnCount(1);
        }
        View typeArea = LayoutInflater.from(this).inflate(R.layout.typed_input, answerlayout, false);
        if (answerlayout instanceof GridLayout) {
            GridLayout.LayoutParams glp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED),
                    GridLayout.spec(GridLayout.UNDEFINED, 1f));
            glp.width = 0;
            glp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            typeArea.setLayoutParams(glp);
        }
        answerlayout.addView(typeArea);

        final EditText uinput = typeArea.findViewById(R.id.uinput_edit);

        if (fontsize > 0) {
            uinput.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(fontsize, dpToPx(24)));
        }

        uinput.setPrivateImeOptions("nm");
        uinput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        uinput.setInputType(inputttpe);

        uinput.setOnEditorActionListener((view, actionId, event) -> {
            if ((event != null && event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)
                    || (actionId == EditorInfo.IME_ACTION_DONE)
                    || (actionId == EditorInfo.IME_ACTION_NEXT)
                    || (actionId == EditorInfo.IME_ACTION_GO)) {
                if (!listener.onAnswerTyped(uinput.getText().toString())) {
                    showSoftKeyboard(uinput, keypadarea, defaultInput);
                }
                return true;
            }
            return false;
        });

        boolean isnumeric = ((inputttpe & InputType.TYPE_CLASS_NUMBER) == InputType.TYPE_CLASS_NUMBER)
                || ((inputttpe & InputType.TYPE_CLASS_DATETIME) == InputType.TYPE_CLASS_DATETIME);
        boolean usingInAppPad = willUseInAppKeyboard(isnumeric, keypadarea);

        View buttonsRow = typeArea.findViewById(R.id.uinput_buttons_row);
        Button clear = typeArea.findViewById(R.id.uinput_clear);
        Button done = typeArea.findViewById(R.id.uinput_done);

        if (!usingInAppPad) {
            buttonsRow.setVisibility(View.VISIBLE);
            clear.setOnClickListener(view -> uinput.setText(""));
            done.setOnClickListener(view -> {
                if (!listener.onAnswerTyped(uinput.getText().toString())) {
                    showSoftKeyboard(uinput, keypadarea, defaultInput);
                }
            });
        } else {
            buttonsRow.setVisibility(View.GONE);
        }

        uinput.setText("");
        showSoftKeyboard(uinput, keypadarea, defaultInput);
    }

    private boolean willUseInAppKeyboard(boolean isnumeric, ViewGroup keypadarea) {
        if (keypadarea == null) return false;
        int whichkeyboard = parseIntPref("keyboard_preference", 1);
        int whichkeypad = parseIntPref("keypad_preference", 1);
        boolean gkeyboardAvail = getResources().getBoolean(R.bool.game_keyboard_available);
        boolean gkeypadAvail = getResources().getBoolean(R.bool.game_keypad_available);
        if (isnumeric) {
            return gkeypadAvail && whichkeypad == 1;
        } else {
            return gkeyboardAvail && whichkeyboard == 1;
        }
    }

    private int parseIntPref(String key, int fallback) {
        try {
            return Integer.parseInt(appPreferences.getString(key, String.valueOf(fallback)));
        } catch (Exception e) {
            return fallback;
        }
    }

    private final Map<String, String> mNumpadkeyMap = new TreeMap<>();

    protected void addToNumpadKeyMap(String orig, String repacement) {
        mNumpadkeyMap.put(orig, repacement);
    }

    private final Map<String, String> mKeyboardkeyMap = new TreeMap<>();

    protected void addToKeyboardKeyMap(String orig, String repacement) {
        mKeyboardkeyMap.put(orig, repacement);
    }

    protected <T> List<Button> makeChoiceButtons(
            ViewGroup answerlayout,
            List<T> choices,
            final AnswerGivenListener<T> listener) {
        return makeChoiceButtons(answerlayout, choices, listener, 0, null, Gravity.CENTER);
    }

    protected <T> List<Button> makeChoiceButtons(
            ViewGroup answerlayout,
            List<T> choices,
            final AnswerGivenListener<T> listener,
            float fontsize,
            ViewGroup.LayoutParams lparams,
            int gravity) {
        answerlayout.removeAllViews();

        int colCount = choices.size() >= 2 ? 2 : 1;
        if (answerlayout instanceof GridLayout) {
            ((GridLayout) answerlayout).setColumnCount(colCount);
        }

        int margin = dpToPx(6);
        int minHeight = dpToPx(74);
        int padH = dpToPx(12);
        int padTop = dpToPx(10);
        int padBottom = dpToPx(15);

        final List<Button> buttons = new ArrayList<>();
        for (T choice : choices) {
            final Button ansbutt = new Button(this);
            buttons.add(ansbutt);
            ansbutt.setEnabled(false);
            ansbutt.setTypeface(Typeface.SANS_SERIF, Typeface.BOLD);
            ansbutt.setBackgroundResource(R.drawable.bg_choice_button);
            ansbutt.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            ansbutt.setMinHeight(minHeight);
            ansbutt.setMinimumHeight(minHeight);
            ansbutt.setPadding(padH, padTop, padH, padBottom);
            ansbutt.setStateListAnimator(null);
            TactileMotion.attachPressFeedback(ansbutt);

            if (fontsize > 0) {
                float clampedPx = Math.min(fontsize, dpToPx(28));
                ansbutt.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(clampedPx, dpToPx(20)));
            } else {
                ansbutt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
            }

            ansbutt.setAllCaps(false);
            String text = choice.toString();
            ansbutt.setText(capitalize(text));
            ansbutt.setTag(choice);
            ansbutt.setOnClickListener(view -> {
                for (Button ab : buttons) {
                    ab.setEnabled(false);
                }
                @SuppressWarnings("unchecked")
                T tagVal = (T) view.getTag();
                boolean isright = listener.onAnswerGiven(tagVal);
                if (isright) {
                    ansbutt.setBackgroundResource(R.drawable.bg_choice_correct);
                    ansbutt.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
                    TactileMotion.popSuccess(ansbutt);
                } else {
                    ansbutt.setBackgroundResource(R.drawable.bg_choice_wrong);
                    ansbutt.setTextColor(ContextCompat.getColor(this, R.color.text_on_primary));
                    TactileMotion.shakeWrong(ansbutt);
                    handler.postDelayed(() -> {
                        if (!isActivityActive()) return;
                        ansbutt.setBackgroundResource(R.drawable.bg_choice_button);
                        ansbutt.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
                        for (Button ab : buttons) {
                            ab.setEnabled(true);
                        }
                    }, ONWRONG_DELAY);
                }
            });
            ansbutt.setGravity(Gravity.CENTER);

            if (answerlayout instanceof GridLayout) {
                GridLayout.LayoutParams glp = new GridLayout.LayoutParams(
                        GridLayout.spec(GridLayout.UNDEFINED),
                        GridLayout.spec(GridLayout.UNDEFINED, 1f));
                glp.width = 0;
                glp.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                glp.setMargins(margin, margin, margin, margin);
                ansbutt.setLayoutParams(glp);
            } else if (lparams != null) {
                ansbutt.setLayoutParams(lparams);
            }
            answerlayout.addView(ansbutt);
        }

        // Prevent accidental double-tap on freshly rendered options
        handler.postDelayed(() -> {
            if (!isActivityActive()) return;
            for (Button ab : buttons) {
                ab.setEnabled(true);
            }
        }, 200);

        return buttons;
    }

    protected int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, getResources().getDisplayMetrics()));
    }

    protected String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        return text.substring(0, 1).toUpperCase(Locale.getDefault()) + (text.length() > 1 ? text.substring(1) : "");
    }

    private void showSoftKeyboard(final EditText view, ViewGroup keypadarea, String defaultInput) {
        view.clearFocus();

        if (defaultInput != null) {
            view.setText(defaultInput);
            view.setSelection(defaultInput.length());
        }
        boolean isnumeric = ((view.getInputType() & InputType.TYPE_CLASS_NUMBER) == InputType.TYPE_CLASS_NUMBER)
                || ((view.getInputType() & InputType.TYPE_CLASS_DATETIME) == InputType.TYPE_CLASS_DATETIME);

        int whichkeyboard = parseIntPref("keyboard_preference", 1);
        int whichkeypad = parseIntPref("keypad_preference", 1);

        boolean gkeyboardAvail = getResources().getBoolean(R.bool.game_keyboard_available);
        boolean gkeypadAvail = getResources().getBoolean(R.bool.game_keypad_available);

        if (isnumeric && gkeypadAvail && whichkeypad == 1 && keypadarea != null) {
            Keyboard.showNumberpad(this, view, keypadarea, mNumpadkeyMap);
        } else if (!isnumeric && gkeyboardAvail && whichkeyboard == 1 && keypadarea != null) {
            Keyboard.showKeyboard(this, view, keypadarea, mKeyboardkeyMap);
        } else if (whichkeypad == 2 || whichkeyboard == 2 || (isnumeric && !gkeypadAvail) || (!isnumeric && !gkeyboardAvail)) {
            if (keypadarea != null) {
                Keyboard.hideKeys(keypadarea);
            }
            showSystemKeyboard(view);
        } else if (keypadarea != null) {
            Keyboard.hideKeys(keypadarea);
        }
    }

    private void showSystemKeyboard(final EditText view) {
        view.postDelayed(() -> {
            if (!isActivityActive()) return;
            if (view.requestFocus()) {
                InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(view, InputMethodManager.SHOW_IMPLICIT);
                }
            }
        }, 100);
    }

    protected void setMaxSeenSize(int size) {
        maxseensize = size;
    }

    protected void clearSeenProblem() {
        seenProblems.clear();
    }

    protected boolean seenProblem(Object... parts) {
        while (seenProblems.size() > maxseensize) {
            seenProblems.remove(0);
        }

        StringBuilder key = new StringBuilder();
        for (Object p : parts) {
            key.append(p).append("#.#");
        }
        String k = key.toString();
        if (seenProblems.contains(k)) {
            return true;
        }
        seenProblems.add(k);
        return false;
    }

    protected abstract void onSetStatus(String text);

    protected void onSetStatusStyled(String text, boolean isPositive) {
        onSetStatus(text);
        TextView status = findViewById(R.id.txtstatus);
        if (status != null) {
            if (text == null || text.isEmpty()) {
                status.setBackground(null);
            } else if (isPositive) {
                status.setTextColor(ContextCompat.getColor(this, R.color.status_correct));
                status.setBackgroundResource(R.drawable.bg_status_pill_correct);
            } else {
                status.setTextColor(ContextCompat.getColor(this, R.color.status_wrong));
                status.setBackgroundResource(R.drawable.bg_status_pill_wrong);
            }
        }
    }

    private void onSetStatus(String text, int timeout, boolean isPositive) {
        onSetStatusStyled(text, isPositive);
        final int corrects = correct;
        final int incorrects = incorrect;
        handler.postDelayed(() -> {
            if (!isActivityActive()) return;
            if (corrects == correct && incorrects == incorrect) {
                onSetStatusStyled("", true);
            }
        }, timeout);
    }

    private void onSetStatus(int resid, int timeout, boolean isPositive) {
        onSetStatus(getString(resid), timeout, isPositive);
    }

    protected void startTimer() {
        starttime = System.currentTimeMillis();
        timeMeasured = false;
    }

    protected void stopTimer() {
        if (!timeMeasured) {
            timespent = System.currentTimeMillis() - starttime;
            timeMeasured = true;
        }
    }

    protected int onCalculatePoints() {
        return levelnum + 1;
    }

    protected void answerDone(boolean isright, String problem, String answer, String useranswer) {
        if (!isright) {
            soundEffects.playBad();
        }
        long elapsed = timeMeasured ? timespent : Math.max(0L, System.currentTimeMillis() - starttime);
        if (mDailyGoalManager != null) {
            mDailyGoalManager.recordAnswer(mSubjectCode, isright, elapsed);
        }
        if (!isright && mMistakeBook != null && problem != null && answer != null && !"sorted".equals(answer)) {
            mMistakeBook.recordMistake(mSubjectCode, problem, answer, useranswer, null);
        }

        bonuses = null;
        if (isright) {
            stopTimer();
            correct++;
            correctInARow++;
            totalCorrect++;
            correctStatus = getString(R.string.correct);

            int points = getBonuses(onCalculatePoints(), timespent);
            tscore += points;
            todaysScore += points;

            if (actwriter != null) {
                actwriter.log(levelnum + 1, problem, answer, useranswer, true, timespent, getCurrentPercentFloat(), points);
            }

            if (correct >= getLevel(levelnum).getRounds()) {
                lastCompletedAccuracy = getCurrentPercent();
                onDeleteLevelValues();
                soundEffects.playBaba();
                correct = 0;
                incorrect = 0;
                levelCompletedPending = true;
                onSetStatus(correctStatus, STATUS_TIMEOUT * 2, true);
                if (levelnum + 1 >= levels.length) {
                    mSubjectData.setSubjectCompleted(true);
                    saveGameData();
                    setLevelFields();
                    showLevelCompletePopup(true);
                    return;
                } else {
                    if (highestLevelnum < levelnum + 1) {
                        highestLevelnum = levelnum + 1;
                    }
                    saveGameData();
                    setLevelFields();
                    showLevelCompletePopup(false);
                    return;
                }
            } else {
                onSetStatus(correctStatus, STATUS_TIMEOUT, true);
            }
            showProb();
        } else {
            incorrect++;
            correctInARow = 0;
            totalIncorrect++;
            onSetStatus(R.string.try_again, STATUS_TIMEOUT, false);
            if (actwriter != null) {
                actwriter.log(levelnum + 1, problem, answer, useranswer, false, timespent, getCurrentPercentFloat(), 0);
            }
        }
        setLevelFields();
    }

    private void showLevelCompletePopup(final boolean alldone) {
        if (!isActivityActive()) {
            return;
        }
        if (levelCompleteDialog != null && levelCompleteDialog.isShowing()) {
            return;
        }

        View dialogView = LayoutInflater.from(this).inflate(R.layout.level_complete, null);
        TextView lc = dialogView.findViewById(R.id.level_complete_text);
        lc.setText(getString(R.string.level_complete, getLevel(levelnum).getLevelNum()));

        TextView stats = dialogView.findViewById(R.id.level_complete_stats);
        if (stats != null) {
            stats.setText(getString(R.string.level_complete_summary, lastCompletedAccuracy.trim(), tscore));
        }

        View noMoreLevelsTxt = dialogView.findViewById(R.id.no_more_levels_txt);
        Button nextLevelButton = dialogView.findViewById(R.id.nextlevel_button);
        Button repeatLevelButton = dialogView.findViewById(R.id.repeatlevel_button);
        TactileMotion.attachPressFeedback(nextLevelButton);
        TactileMotion.attachPressFeedback(repeatLevelButton);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(false)
                .create();
        TactileMotion.styleCustomViewDialog(dialog);
        levelCompleteDialog = dialog;

        repeatLevelButton.setOnClickListener(view -> {
            levelCompletedPending = false;
            dialog.dismiss();
            levelCompleteDialog = null;
            repeatLevel();
        });

        if (!alldone) {
            noMoreLevelsTxt.setVisibility(View.GONE);
            nextLevelButton.setText(R.string.next_level);
            nextLevelButton.setOnClickListener(view -> {
                levelCompletedPending = false;
                dialog.dismiss();
                levelCompleteDialog = null;
                nextLevel();
            });
        } else {
            noMoreLevelsTxt.setVisibility(View.VISIBLE);
            nextLevelButton.setText(R.string.back_to_home);
            nextLevelButton.setOnClickListener(view -> {
                levelCompletedPending = false;
                dialog.dismiss();
                levelCompleteDialog = null;
                goBackToMain();
            });
        }

        dialog.show();
    }

    private void repeatLevel() {
        correct = 0;
        incorrect = 0;
        onDeleteLevelValues();
        saveGameData();
        setLevelFields();
        onSetStatusStyled("", true);
        showProb();
    }

    private void nextLevel() {
        if (levelnum + 1 < levels.length) {
            levelnum++;
        }
        onDeleteLevelValues();
        saveGameData();
        setLevelFields();
        onSetStatusStyled("", true);
        onShowLevel();
        showProb();
    }

    private void goBackToMain() {
        saveGameData();
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.LEVELSETDONE, true);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private int getBonuses(int addscore, long timespent) {
        int points = addscore;
        correctStatus = getString(R.string.correct);
        if (timespent < fasttimes[0]) {
            correctStatus = getString(R.string.superfast);
            bonuses = correctStatus + " ×3";
            points *= 3;
            soundEffects.playHit3();
        } else if (timespent < fasttimes[1]) {
            correctStatus = getString(R.string.fast);
            bonuses = correctStatus + " ×2";
            points *= 2;
            soundEffects.playHit2();
        } else if (timespent < fasttimes[2]) {
            correctStatus = getString(R.string.quick);
            bonuses = correctStatus + " +50%";
            points = (int) (points * 1.5);
            soundEffects.playHit1();
        } else {
            soundEffects.playGood();
        }

        if (useInARow) {
            int crbonus = (int) Math.sqrt(correctInARow);
            if (crbonus > 1) {
                String streakStr = getString(R.string.in_a_row, correctInARow) + " ×" + crbonus;
                bonuses = (bonuses == null || bonuses.isEmpty()) ? streakStr : (bonuses + " · " + streakStr);
                points *= crbonus;
            }
        }
        return points;
    }

    private void setLevelFields() {
        Level current = getLevel(levelnum);

        TextView leveltxt = findViewById(R.id.level);
        if (leveltxt != null) {
            leveltxt.setText(getString(R.string.level, current.getLevelNum()));
        }

        TextView leveldesc = findViewById(R.id.level_desc);
        if (leveldesc != null) {
            leveldesc.setText(current.getShortDescription(this));
        }

        int remaining = Math.max(0, current.getRounds() - correct);
        TextView correcttxt = findViewById(R.id.correct);
        if (correcttxt != null) {
            correcttxt.setText(String.format(Locale.getDefault(), "%d", remaining));
        }

        ProgressBar pb = findViewById(R.id.level_progress_bar);
        if (pb != null) {
            pb.setMax(Math.max(1, current.getRounds()));
            TactileMotion.animateProgress(pb, Math.min(correct, current.getRounds()));
        }

        TextView scoretxt = findViewById(R.id.score);
        if (scoretxt != null) {
            scoretxt.setText(getCurrentPercent());
        }

        TextView totalRatio = findViewById(R.id.total_ratio);
        if (totalRatio != null) {
            totalRatio.setText(String.format(Locale.getDefault(), "%d/%d", totalCorrect, totalCorrect + totalIncorrect));
        }

        TextView todayscoreTxt = findViewById(R.id.todayscore);
        if (todayscoreTxt != null) {
            todayscoreTxt.setText(String.format(Locale.getDefault(), "%d", todaysScore));
        }

        TextView tscoreTxt = findViewById(R.id.tscore);
        if (tscoreTxt != null) {
            tscoreTxt.setText(String.format(Locale.getDefault(), "%d", tscore));
        }

        TextView bonusestxt = findViewById(R.id.bonuses);
        if (bonusestxt != null) {
            if (bonuses != null && !bonuses.trim().isEmpty()) {
                bonusestxt.setVisibility(View.VISIBLE);
                bonusestxt.setText(bonuses.trim());
            } else {
                bonusestxt.setVisibility(View.GONE);
                bonusestxt.setText("");
            }
        }
    }

    private float getCurrentPercentFloat() {
        if (correct + incorrect == 0) {
            return 0;
        }
        return 100 * correct / (float) (correct + incorrect);
    }

    private String getCurrentPercent() {
        float per = getCurrentPercentFloat();
        if ((int) per == per) {
            return String.format(Locale.getDefault(), "%.0f%%", per);
        } else {
            return String.format(Locale.getDefault(), "%.1f%%", per);
        }
    }

    protected void setFasttimes(int superfast, int fast, int quick) {
        if (superfast >= fast || fast >= quick) {
            throw new IllegalArgumentException(
                    "'superfast' should be less than 'fast', and 'fast' should be less than 'quick'. " +
                            "Actual values:" + superfast + "," + fast + "," + quick);
        }
        fasttimes[0] = superfast;
        fasttimes[1] = fast;
        fasttimes[2] = quick;
    }

    private void onDeleteLevelValues() {
        deleteLevelKeys();
    }

    protected boolean isLandscape() {
        int orientation = getResources().getConfiguration().orientation;
        return orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    protected Point getScreenSize() {
        DisplayMetrics dm = getResources().getDisplayMetrics();
        return new Point(dm.widthPixels, dm.heightPixels);
    }

    protected void setUseInARow(boolean use) {
        useInARow = use;
    }

    SoundEffects getSoundEffects() {
        return soundEffects;
    }

    public interface AnswerGivenListener<T> {
        boolean onAnswerGiven(T answer);
    }

    public interface AnswerTypedListener {
        boolean onAnswerTyped(String answer);
    }
}
