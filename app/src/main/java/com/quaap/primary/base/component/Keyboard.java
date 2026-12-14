package com.quaap.primary.base.component;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.quaap.primary.R;

import java.util.HashMap;
import java.util.Map;

/**
 * Created by tom on 12/29/16.
 * <p>
 * Copyright (C) 2016  tom
 * Modified 2026 for Haoke Community Edition (fixes Issue #8 key clipping, column math, empty top row, and selection bounds).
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
public class Keyboard {

    private static final String KEY_BACKSP = "\u0008";
    private static final String KEY_DONE = "\n";
    private final Context mContext;
    private final Map<String, String> mKeyMap = new HashMap<>();

    private Keyboard(Context context) {
        mContext = context;
    }

    private Keyboard(Context context, Map<String, String> keyMap) {
        mContext = context;
        if (keyMap != null) {
            mKeyMap.putAll(keyMap);
        }
    }

    public synchronized static void showKeyboard(Context context, final EditText editText, ViewGroup parentlayout) {
        new Keyboard(context).showKeyboard(editText, parentlayout);
    }

    public synchronized static void showKeyboard(Context context, final EditText editText, ViewGroup parentlayout, Map<String, String> keyMap) {
        new Keyboard(context, keyMap).showKeyboard(editText, parentlayout);
    }

    public synchronized static void showNumberpad(Context context, final EditText editText, ViewGroup parentlayout) {
        new Keyboard(context).showNumberpad(editText, parentlayout);
    }

    public synchronized static void showNumberpad(Context context, final EditText editText, ViewGroup parentlayout, Map<String, String> keyMap) {
        new Keyboard(context, keyMap).showNumberpad(editText, parentlayout);
    }

    public synchronized static void hideKeys(ViewGroup parentlayout) {
        if (parentlayout != null) {
            parentlayout.removeAllViews();
        }
    }

    private void showKeyboard(final EditText editText, ViewGroup parentlayout) {
        String[] keys = mContext.getResources().getStringArray(R.array.keyboard_keys);
        int rows = Math.max(1, mContext.getResources().getInteger(R.integer.keyboard_rows));
        showKeys(editText, parentlayout, keys, rows, false);
    }

    private void showNumberpad(final EditText editText, ViewGroup parentlayout) {
        String[] keys = mContext.getResources().getStringArray(R.array.keypad_keys);
        int rows = Math.max(1, mContext.getResources().getInteger(R.integer.keypad_rows));
        showKeys(editText, parentlayout, keys, rows, true);
    }

    public static int computeColumnCount(int totalKeys, int rows) {
        if (rows <= 0) {
            return Math.max(1, totalKeys);
        }
        return Math.max(1, (totalKeys + rows - 1) / rows);
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, mContext.getResources().getDisplayMetrics()));
    }

    private void showKeys(final EditText editText, ViewGroup parentlayout, String[] keys, int rows, boolean isNumpad) {
        editText.setShowSoftInputOnFocus(false);

        parentlayout.removeAllViews();
        LinearLayout glayout = new LinearLayout(mContext);
        glayout.setOrientation(LinearLayout.VERTICAL);
        glayout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        glayout.setBackgroundResource(R.drawable.bg_card_alt);
        int pad = dpToPx(4);
        glayout.setPadding(pad, pad, pad, pad);

        int cols = computeColumnCount(keys.length, rows);
        int keyHeight = dpToPx(isNumpad ? 52 : 48);
        int keyMargin = dpToPx(isNumpad ? 3 : 2);
        int textSp = isNumpad ? 20 : 16;

        LinearLayout rowlayout = null;
        for (int num = 0; num < keys.length; num++) {
            String k = keys[num];
            if (num % cols == 0) {
                rowlayout = new LinearLayout(mContext);
                rowlayout.setOrientation(LinearLayout.HORIZONTAL);
                rowlayout.setLayoutParams(new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                glayout.addView(rowlayout);
            }

            if (mKeyMap.containsKey(k)) {
                k = mKeyMap.get(k);
            }

            TextView key = new TextView(mContext);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, keyHeight, 1f);
            lp.setMargins(keyMargin, keyMargin, keyMargin, keyMargin);
            key.setLayoutParams(lp);
            key.setClickable(true);
            key.setFocusable(true);
            key.setGravity(Gravity.CENTER);
            key.setSingleLine(true);
            key.setIncludeFontPadding(false);
            key.setPadding(0, 0, 0, dpToPx(3));
            key.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            key.setTypeface(null, Typeface.BOLD);
            TactileMotion.attachPressFeedback(key);

            if (KEY_BACKSP.equals(k)) {
                key.setText("\u232B");
                key.setBackgroundResource(R.drawable.bg_key_back);
                key.setTextColor(ContextCompat.getColor(mContext, R.color.colorPrimary));
                key.setContentDescription(mContext.getString(R.string.clear_input));
            } else if (KEY_DONE.equals(k)) {
                key.setText("\u2713");
                key.setBackgroundResource(R.drawable.bg_key_done);
                key.setTextColor(ContextCompat.getColor(mContext, R.color.text_on_primary));
                key.setContentDescription(mContext.getString(R.string.done));
            } else if (" ".equals(k)) {
                key.setText("\u2423");
                key.setBackgroundResource(R.drawable.bg_key_normal);
                key.setTextColor(ContextCompat.getColor(mContext, R.color.text_primary));
            } else {
                key.setText(k);
                key.setBackgroundResource(R.drawable.bg_key_normal);
                key.setTextColor(ContextCompat.getColor(mContext, R.color.text_primary));
            }

            final String keyVal = k;
            key.setTag(keyVal);
            key.setOnClickListener(view -> handleKeyPress(editText, keyVal));
            if (rowlayout != null) {
                rowlayout.addView(key);
            }
        }

        parentlayout.addView(glayout);
        editText.requestFocus();
    }

    private void handleKeyPress(EditText editText, String k) {
        if (editText == null || k == null) {
            return;
        }
        Editable editable = editText.getText();
        if (editable == null) {
            return;
        }
        if (KEY_DONE.equals(k)) {
            editText.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
            editText.dispatchKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
            return;
        }

        int selStart = editText.getSelectionStart();
        int selEnd = editText.getSelectionEnd();
        int len = editable.length();
        if (selStart < 0 || selStart > len) {
            selStart = len;
        }
        if (selEnd < 0 || selEnd > len) {
            selEnd = selStart;
        }
        int start = Math.min(selStart, selEnd);
        int end = Math.max(selStart, selEnd);

        if (KEY_BACKSP.equals(k)) {
            if (start != end) {
                editable.delete(start, end);
                editText.setSelection(start);
            } else if (start > 0) {
                editable.delete(start - 1, start);
                editText.setSelection(start - 1);
            }
        } else {
            editable.replace(start, end, k);
            int nextPos = Math.min(editable.length(), start + k.length());
            editText.setSelection(nextPos);
        }
    }
}
