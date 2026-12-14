package com.quaap.primary.math;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.graphics.Typeface;
import android.os.Build;
import android.util.TypedValue;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.quaap.primary.R;
import com.quaap.primary.base.StdGameActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * Created by tom on 1/1/17.
 * <p>
 * Copyright (C) 2017  tom
 * Modified 2026 for Haoke Community Edition (added Tap-to-Swap alongside Drag-and-Drop, null-safe lifecycle & rounded theme tiles).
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
public class SortingActivity extends StdGameActivity implements
        View.OnTouchListener, View.OnDragListener {

    private List<Integer> numlist;
    private boolean problemDone = false;
    private int moves = 0;
    private int numcolumns = 3;

    private View selectedTile = null;
    private float downX;
    private float downY;
    private boolean draggingStarted = false;
    private int touchSlop;

    public SortingActivity() {
        super(R.layout.std_sorting_prob);
        setUseInARow(false);
    }

    @Override
    protected void onPause() {
        if (numlist != null && !problemDone && !isLevelCompletedPending()) {
            // Save current visual tile order so user resumes mid-sort seamlessly
            GridLayout sortArea = findViewById(R.id.sort_area);
            List<Integer> currentOrder = new ArrayList<>();
            if (sortArea != null && sortArea.getChildCount() > 0) {
                for (int i = 0; i < sortArea.getChildCount(); i++) {
                    Object tag = sortArea.getChildAt(i).getTag();
                    if (tag instanceof Integer) {
                        currentOrder.add((Integer) tag);
                    }
                }
            }
            saveLevelValue("numlist", join(",", currentOrder.isEmpty() ? numlist : currentOrder));
        }
        super.onPause();
    }

    @Override
    protected void onResume() {
        touchSlop = ViewConfiguration.get(this).getScaledTouchSlop();
        super.onResume();
        GridLayout sortArea = findViewById(R.id.sort_area);
        numcolumns = isLandscape() ? 6 : 3;
        if (sortArea != null) {
            sortArea.setColumnCount(numcolumns);
        }

        View totalCorrectArea = findViewById(R.id.score_total_correct_area);
        if (totalCorrectArea != null) totalCorrectArea.setVisibility(View.GONE);
        View levelPercentArea = findViewById(R.id.score_level_percent_area);
        if (levelPercentArea != null) levelPercentArea.setVisibility(View.GONE);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onShowProbImpl() {
        selectedTile = null;
        GridLayout sortArea = findViewById(R.id.sort_area);
        sortArea.removeAllViews();
        sortArea.setColumnCount(numcolumns);
        sortArea.setOnDragListener(this);

        Set<Integer> nums = new TreeSet<>();
        SortingLevel level = (SortingLevel) getLevel();

        String numliststr = getSavedLevelValue("numlist", (String) null);
        List<Integer> restored = (numliststr != null && !numliststr.isEmpty()) ? splitInts(",", numliststr) : null;
        if (restored == null || restored.size() < 2 || isSorted(restored)) {
            int tries = 0;
            do {
                nums.add(getRand(level.getMaxNum()));
            } while (tries++ < 150 && nums.size() < level.getNumItems());

            numlist = new ArrayList<>(nums);
            int shuffleGuard = 0;
            do {
                Collections.shuffle(numlist);
            } while (shuffleGuard++ < 20 && isSorted(numlist));
        } else {
            numlist = restored;
            deleteSavedLevelValue("numlist");
        }

        int mlen = String.valueOf(level.getMaxNum()).length();
        int textSp = mlen >= 3 ? 22 : 26;
        int tileMargin = dpToPx(6);
        int tileMinW = dpToPx(mlen >= 3 ? 84 : 76);
        int tileMinH = dpToPx(58);
        int padH = dpToPx(14);
        int padV = dpToPx(10);

        for (int num : numlist) {
            TextView item = new TextView(this);
            item.setText(String.valueOf(num));
            item.setTag(num);
            item.setOnTouchListener(this);
            item.setOnDragListener(this);
            item.setMaxLines(1);
            item.setTextSize(TypedValue.COMPLEX_UNIT_SP, textSp);
            item.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
            item.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            item.setGravity(Gravity.CENTER);
            item.setMinWidth(tileMinW);
            item.setMinHeight(tileMinH);
            item.setPadding(padH, padV, padH, padV);
            item.setBackgroundResource(R.drawable.bg_sort_tile);

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.setMargins(tileMargin, tileMargin, tileMargin, tileMargin);
            lp.setGravity(Gravity.FILL);
            item.setLayoutParams(lp);

            sortArea.addView(item);
        }
        problemDone = false;
        moves = 0;

        setFasttimes(level.getNumItems() * 300, level.getNumItems() * 500, level.getNumItems() * 750);
        startHint(level.getNumItems());
    }

    @Override
    public boolean onDrag(View view, DragEvent event) {
        boolean islayout = view instanceof GridLayout;
        switch (event.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                break;
            case DragEvent.ACTION_DRAG_ENTERED:
                if (!islayout) {
                    view.setBackgroundResource(R.drawable.bg_sort_tile_selected);
                }
                break;
            case DragEvent.ACTION_DRAG_EXITED:
                if (!islayout) {
                    resetTileBackground(view);
                }
                break;
            case DragEvent.ACTION_DROP:
                if (!islayout) {
                    resetTileBackground(view);
                }
                Object local = event.getLocalState();
                if (!(local instanceof View)) {
                    break;
                }
                View dragged = (View) local;
                if (dragged == view) {
                    break;
                }
                ViewGroup owner = (ViewGroup) dragged.getParent();
                GridLayout container = islayout ? (GridLayout) view : (GridLayout) view.getParent();
                if (owner == null || container == null) {
                    break;
                }

                int targetIndex = -1;
                for (int i = 0; i < container.getChildCount(); i++) {
                    if (container.getChildAt(i) == view) {
                        targetIndex = i;
                        break;
                    }
                }

                clearSelectedTile();
                owner.removeView(dragged);
                if (targetIndex == -1 || targetIndex > container.getChildCount()) {
                    container.addView(dragged);
                } else {
                    container.addView(dragged, targetIndex);
                }
                moves++;
                checkDone();
                break;
            case DragEvent.ACTION_DRAG_ENDED:
                if (!islayout && !problemDone) {
                    resetTileBackground(view);
                }
                break;
            default:
                break;
        }
        return true;
    }

    private void resetTileBackground(View v) {
        if (v == selectedTile) {
            v.setBackgroundResource(R.drawable.bg_sort_tile_selected);
        } else {
            v.setBackgroundResource(R.drawable.bg_sort_tile);
        }
    }

    private void clearSelectedTile() {
        if (selectedTile != null) {
            selectedTile.setBackgroundResource(R.drawable.bg_sort_tile);
            selectedTile = null;
        }
    }

    private void handleTileTap(View tile) {
        if (problemDone) return;
        if (selectedTile == null) {
            selectedTile = tile;
            tile.setBackgroundResource(R.drawable.bg_sort_tile_selected);
        } else if (selectedTile == tile) {
            clearSelectedTile();
        } else {
            swapTiles(selectedTile, tile);
            clearSelectedTile();
            moves++;
            checkDone();
        }
    }

    private void swapTiles(View first, View second) {
        GridLayout sortArea = findViewById(R.id.sort_area);
        if (sortArea == null) return;
        int idx1 = sortArea.indexOfChild(first);
        int idx2 = sortArea.indexOfChild(second);
        if (idx1 < 0 || idx2 < 0 || idx1 == idx2) return;

        // Swap in-place preserving layout order
        if (idx1 > idx2) {
            int tmp = idx1;
            idx1 = idx2;
            idx2 = tmp;
            View tmpV = first;
            first = second;
            second = tmpV;
        }
        sortArea.removeViewAt(idx2);
        sortArea.removeViewAt(idx1);
        sortArea.addView(second, idx1);
        sortArea.addView(first, idx2);
    }

    private void checkDone() {
        if (!problemDone) {
            final GridLayout sortArea = findViewById(R.id.sort_area);
            if (sortArea == null || sortArea.getChildCount() < 2) return;

            boolean sorted = true;
            for (int i = 0; i < sortArea.getChildCount() - 1; i++) {
                int num1 = (int) sortArea.getChildAt(i).getTag();
                int num2 = (int) sortArea.getChildAt(i + 1).getTag();
                if (num1 > num2) {
                    sorted = false;
                    break;
                }
            }
            if (sorted) {
                cancelHint();
                clearSelectedTile();
                problemDone = true;
                stopTimer();

                int count = sortArea.getChildCount();
                for (int i = 0; i < count; i++) {
                    final int c = i;
                    handler.postDelayed(() -> {
                        if (!isActivityActive()) return;
                        if (c < sortArea.getChildCount()) {
                            sortArea.getChildAt(c).setBackgroundResource(R.drawable.bg_sort_tile_done);
                        }
                    }, (long) (c + 1) * 700 / Math.max(1, count));
                }

                handler.postDelayed(() -> {
                    if (!isActivityActive()) return;
                    finishDone();
                }, 900);
            }
        }
    }

    private void finishDone() {
        StringBuilder prob = new StringBuilder();
        for (int p : numlist) {
            prob.append(p).append(";");
        }
        answerDone(true, prob.toString(), "sorted", "sorted");
    }

    @Override
    protected int onCalculatePoints() {
        SortingLevel level = (SortingLevel) getLevel();
        if (moves == 0) moves = 1;
        return super.onCalculatePoints() + (int) (Math.sqrt(level.getMaxNum()) * level.getNumItems() / moves);
    }

    private boolean isSorted(List<Integer> list) {
        for (int i = 0; i < list.size() - 1; i++) {
            if (list.get(i) > list.get(i + 1)) {
                return false;
            }
        }
        return true;
    }

    private void markSorted() {
        final GridLayout sortArea = findViewById(R.id.sort_area);
        if (sortArea == null || problemDone) return;

        for (int i = 0; i < sortArea.getChildCount() - 1; i++) {
            int num1 = (int) sortArea.getChildAt(i).getTag();
            int num2 = (int) sortArea.getChildAt(i + 1).getTag();
            if (num1 > num2) {
                sortArea.getChildAt(i + 1).setBackgroundResource(R.drawable.bg_sort_tile_wrong);
            }
        }
    }

    @Override
    protected void onPerformHint(int hintTick) {
        markSorted();
        super.onPerformHint(hintTick);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouch(View view, MotionEvent event) {
        if (problemDone) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                draggingStarted = false;
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!draggingStarted) {
                    float dx = Math.abs(event.getX() - downX);
                    float dy = Math.abs(event.getY() - downY);
                    if (dx > touchSlop || dy > touchSlop) {
                        draggingStarted = true;
                        ClipData data = ClipData.newPlainText(view.getTag().toString(), view.getTag().toString());
                        View.DragShadowBuilder shadowBuilder = new View.DragShadowBuilder(view);
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                            view.startDragAndDrop(data, shadowBuilder, view, 0);
                        } else {
                            @SuppressWarnings("deprecation")
                            boolean ignored = view.startDrag(data, shadowBuilder, view, 0);
                        }
                    }
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (!draggingStarted) {
                    handleTileTap(view);
                }
                return true;
            default:
                return false;
        }
    }
}
