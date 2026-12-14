package com.quaap.primary.base;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.quaap.primary.AboutActivity;
import com.quaap.primary.R;
import com.quaap.primary.ScoresActivity;
import com.quaap.primary.SettingsActivity;
import com.quaap.primary.base.component.TactileMotion;

/**
 * Created by tom on 12/29/16.
 * <p>
 * Copyright (C) 2016  tom
 * Modified 2026 for Haoke Community Edition (primary-language wrapping, Edge-to-Edge insets, Material Toolbar, single-instance menu nav).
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
@SuppressLint("Registered")
public class CommonBaseActivity extends AppCompatActivity {

    private String mAppliedLangTag;

    @Override
    protected void attachBaseContext(Context newBase) {
        mAppliedLangTag = AppLocaleHelper.resolveCurrentTargetTag();
        super.attachBaseContext(AppLocaleHelper.wrapContext(newBase));
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        AppLocaleHelper.syncApplicationLocale(this);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        updateSystemBarAppearance();
    }

    @Override
    protected void onResume() {
        super.onResume();
        String currentTag = AppLocaleHelper.resolveCurrentTargetTag();
        if (mAppliedLangTag != null && !mAppliedLangTag.equals(currentTag)) {
            mAppliedLangTag = currentTag;
            recreate();
        }
    }

    private void updateSystemBarAppearance() {
        int nightFlags = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDark = nightFlags == Configuration.UI_MODE_NIGHT_YES;
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.setAppearanceLightStatusBars(!isDark);
            controller.setAppearanceLightNavigationBars(!isDark);
        }
    }

    protected void setupEdgeInsets(View rootView) {
        if (rootView != null) {
            final int origL = rootView.getPaddingLeft();
            final int origT = rootView.getPaddingTop();
            final int origR = rootView.getPaddingRight();
            final int origB = rootView.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(rootView, (v, insets) -> {
                Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
                v.setPadding(origL + bars.left, origT + bars.top, origR + bars.right, origB + bars.bottom);
                return insets;
            });
            ViewCompat.requestApplyInsets(rootView);
        }
    }

    protected void setupToolbarAndInsets(View rootView, @Nullable MaterialToolbar toolbar, boolean showBack) {
        if (toolbar != null) {
            setSupportActionBar(toolbar);
            ActionBar ab = getSupportActionBar();
            if (ab != null) {
                ab.setDisplayHomeAsUpEnabled(showBack);
            }
            if (showBack) {
                toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
            }
        }
        setupEdgeInsets(rootView);
    }

    protected void navigateSingleTop(Class<?> target) {
        if (target.isInstance(this)) return;
        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        startActivity(intent);
    }

    protected void showTactileOverflowMenu(View anchor) {
        if (anchor == null) return;
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.main_menu, popup.getMenu());
        Menu m = popup.getMenu();
        MenuItem scratch = m.findItem(R.id.menu_scratchpad);
        if (scratch != null) scratch.setVisible(false);
        if (this instanceof ScoresActivity) {
            MenuItem mi = m.findItem(R.id.menu_scores);
            if (mi != null) mi.setVisible(false);
        }
        if (this instanceof SettingsActivity) {
            MenuItem mi = m.findItem(R.id.menu_settings);
            if (mi != null) mi.setVisible(false);
        }
        if (this instanceof AboutActivity) {
            MenuItem mi = m.findItem(R.id.menu_about);
            if (mi != null) mi.setVisible(false);
        }
        popup.setOnMenuItemClickListener(this::onOptionsItemSelected);
        popup.show();
    }

    protected void setupTactileTopBar(View rootView, CharSequence title, boolean showMore) {
        setupEdgeInsets(rootView);
        View backBtn = findViewById(R.id.topbar_back_btn);
        if (backBtn != null) {
            TactileMotion.attachPressFeedback(backBtn);
            backBtn.setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        }
        android.widget.TextView titleTv = findViewById(R.id.topbar_title);
        if (titleTv != null && title != null) {
            titleTv.setText(title);
        }
        View moreBtn = findViewById(R.id.topbar_more_btn);
        if (moreBtn != null) {
            if (showMore) {
                moreBtn.setVisibility(View.VISIBLE);
                TactileMotion.attachPressFeedback(moreBtn);
                moreBtn.setOnClickListener(this::showTactileOverflowMenu);
            } else {
                moreBtn.setVisibility(View.GONE);
            }
        }
    }

    protected void setTactileTopBarTitle(CharSequence title) {
        android.widget.TextView titleTv = findViewById(R.id.topbar_title);
        if (titleTv != null && title != null) {
            titleTv.setText(title);
        }
    }

    protected void bindTopBarScratchpad(@Nullable Runnable onToggle) {
        View btn = findViewById(R.id.topbar_scratchpad_btn);
        if (btn == null) return;
        if (onToggle != null) {
            btn.setVisibility(View.VISIBLE);
            TactileMotion.attachPressFeedback(btn);
            btn.setOnClickListener(v -> onToggle.run());
        } else {
            btn.setVisibility(View.GONE);
        }
    }

    protected AlertDialog showTactileDialog(AlertDialog.Builder builder) {
        AlertDialog dialog = builder.create();
        dialog.show();
        TactileMotion.styleDialog(dialog);
        return dialog;
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        super.onCreateOptionsMenu(menu);
        getMenuInflater().inflate(R.menu.main_menu, menu);
        if (this instanceof ScoresActivity) {
            MenuItem m = menu.findItem(R.id.menu_scores);
            if (m != null) m.setVisible(false);
        } else if (this instanceof SettingsActivity) {
            MenuItem m = menu.findItem(R.id.menu_settings);
            if (m != null) m.setVisible(false);
        } else if (this instanceof AboutActivity) {
            MenuItem m = menu.findItem(R.id.menu_about);
            if (m != null) m.setVisible(false);
        }
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            getOnBackPressedDispatcher().onBackPressed();
            return true;
        }
        Intent intent = null;
        if (id == R.id.menu_about && !(this instanceof AboutActivity)) {
            intent = new Intent(this, AboutActivity.class);
        } else if (id == R.id.menu_scores && !(this instanceof ScoresActivity)) {
            intent = new Intent(this, ScoresActivity.class);
        } else if (id == R.id.menu_settings && !(this instanceof SettingsActivity)) {
            intent = new Intent(this, SettingsActivity.class);
        }
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            startActivity(intent);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
