package com.quaap.primary.base.component;

import android.app.Activity;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.quaap.primary.R;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Collection;

/**
 * Created by tom on 12/20/16.
 * <p>
 * Copyright (C) 2016  tom
 * Modified 2026 for Haoke Community Edition (Style B 3D tactile cards, custom selection hook, press feedback).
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
public abstract class HorzItemList {

    private final Activity mParent;
    private final int mItemLayoutId;
    private final View mHorzList;
    private final LinearLayout mItemsListView;
    private final Map<String, ViewGroup> mListItems = new HashMap<>();
    private final Map<ViewGroup, String> mListItemsRev = new HashMap<>();
    private String selected;

    public HorzItemList(Activity parent, int includeID, int itemLayoutId) {
        this(parent, includeID, itemLayoutId, null);
    }

    public HorzItemList(Activity parent, int includeID, int itemLayoutId, String[] itemkeys) {
        mParent = parent;
        mItemLayoutId = itemLayoutId;
        mHorzList = parent.findViewById(includeID);
        mItemsListView = mHorzList.findViewById(R.id.items_list_area);
        View newbutton = mHorzList.findViewById(R.id.add_list_item_button);
        if (newbutton != null) {
            TactileMotion.attachPressFeedback(newbutton);
            newbutton.setOnClickListener(view -> onNewItemClicked());
        }
        populate(itemkeys);
    }

    public void populate(String[] itemkeys) {
        if (itemkeys != null) {
            for (int i = 0; i < itemkeys.length; i++) {
                addItem(i, itemkeys[i]);
            }
        }
    }

    public void showAddButton(boolean show) {
        View btn = mHorzList.findViewById(R.id.add_list_item_button);
        if (btn != null) {
            btn.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    public ViewGroup addItem(String key) {
        return addItem(-1, key);
    }

    protected void onStyleItem(ViewGroup item, boolean isSelected) {
        item.setBackgroundResource(isSelected ? R.drawable.bg_card_selected : R.drawable.bg_card);
    }

    private ViewGroup addItem(int pos, String key) {
        if (mListItems.containsKey(key)) {
            return mListItems.get(key);
        }
        ViewGroup item = (ViewGroup) LayoutInflater.from(mParent).inflate(mItemLayoutId, mItemsListView, false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                item.getLayoutParams() != null ? item.getLayoutParams().width : ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        int marginH = dpToPx(5);
        int marginV = dpToPx(3);
        lp.setMargins(marginH, marginV, marginH, marginV);
        item.setLayoutParams(lp);
        onStyleItem(item, false);
        TactileMotion.attachPressFeedback(item);

        if (pos == -1) pos = mListItems.size();
        populateItem(key, item, pos);

        item.setOnClickListener(view -> {
            setSelected(view);
            String clickedKey = mListItemsRev.get(view);
            if (clickedKey != null) {
                onItemClicked(clickedKey, (ViewGroup) view);
            }
        });
        item.setTag(key);
        mItemsListView.addView(item);
        mListItems.put(key, item);
        mListItemsRev.put(item, key);

        return item;
    }

    private int dpToPx(int dp) {
        return Math.round(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp, mParent.getResources().getDisplayMetrics()));
    }

    public void removeItem(String key) {
        if (!mListItems.containsKey(key)) {
            return;
        }
        ViewGroup item = mListItems.get(key);
        mItemsListView.removeView(item);
        mListItemsRev.remove(item);
        mListItems.remove(key);
        if (key.equals(selected)) {
            setSelected((String) null);
        }
    }

    public void clear() {
        mItemsListView.removeAllViews();
        mListItems.clear();
        mListItemsRev.clear();
        selected = null;
    }

    public void setItemTextField(View item, int itemFieldId, String value) {
        TextView itemfield = item.findViewById(itemFieldId);
        if (itemfield != null) {
            itemfield.setText(value);
        }
    }

    public void setItemBackground(View item, int itemFieldId, int color) {
        View itemfield = item.findViewById(itemFieldId);
        if (itemfield != null) {
            GradientDrawable pill = new GradientDrawable();
            pill.setShape(GradientDrawable.RECTANGLE);
            pill.setCornerRadius(dpToPx(999));
            pill.setColor(color);
            itemfield.setBackground(pill);
        }
    }

    public Collection<String> getKeys() {
        return Collections.unmodifiableSet(mListItems.keySet());
    }

    public ViewGroup getItem(String key) {
        return mListItems.get(key);
    }

    protected void onNewItemClicked() {
    }

    protected void onItemClicked(String key, ViewGroup item) {
    }

    protected void populateItem(String key, ViewGroup item, int i) {
    }

    public boolean hasSelected() {
        return selected != null;
    }

    public String getSelected() {
        return selected;
    }

    public void setSelected(String key) {
        if (selected != null) {
            ViewGroup oldSelected = mListItems.get(selected);
            if (oldSelected != null) {
                onStyleItem(oldSelected, false);
                oldSelected.setSelected(false);
            }
        }
        selected = key;
        if (selected != null) {
            final HorizontalScrollView hsv = mHorzList.findViewById(R.id.horz_list_scroller);
            final ViewGroup newSelected = mListItems.get(selected);
            if (newSelected != null) {
                onStyleItem(newSelected, true);
                newSelected.setSelected(true);
                if (hsv != null) {
                    hsv.post(() -> {
                        int left = newSelected.getLeft();
                        int right = newSelected.getRight();
                        int width = hsv.getWidth();
                        if (width > 0) {
                            hsv.smoothScrollTo(Math.max(0, (left + right - width) / 2), 0);
                        }
                    });
                }
            }
        }
    }

    private void setSelected(View item) {
        setSelected(mListItemsRev.get(item));
    }
}
