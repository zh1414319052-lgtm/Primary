package com.quaap.primary;

import android.app.Dialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.ThemeHelper;
import com.quaap.primary.base.component.ActivityWriter;
import com.quaap.primary.base.component.TactileMotion;
import com.quaap.primary.base.data.DailyGoalManager;
import com.quaap.primary.updates.HaokeUpdateModels.Release;
import com.quaap.primary.updates.HaokeUpdateModels.ResultKind;
import com.quaap.primary.updates.HaokeUpdateRuntime;
import com.quaap.primary.updates.UpdateAvailableDialog;

import java.io.File;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/**
 * Created by tom on 12/29/16.
 * <p>
 * Copyright (C) 2016  tom
 * Modified 2026 for Haoke Community Edition (AndroidX PreferenceFragmentCompat, Theme, Daily Goal, Parent-verified Unlock All, PDF & SAF CSV export).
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
public class SettingsActivity extends CommonBaseActivity {

    private final ActivityResultLauncher<String> exportCsvLauncher =
            registerForActivityResult(new ActivityResultContracts.CreateDocument("text/csv"), this::handleCsvExportUri);
    private HaokeUpdateRuntime updateRuntime;
    private Dialog activeUpdateDialog;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        setupTactileTopBar(findViewById(R.id.settings_root), getString(R.string.settings), true);

        updateRuntime = new HaokeUpdateRuntime(this, new HaokeUpdateRuntime.UiCallbacks() {
            @Override
            public boolean canPresentOfferNow() {
                return !isFinishing() && !isDestroyed();
            }

            @Override
            public void showUpdateOffer(Release release, HaokeUpdateRuntime runtime) {
                if (activeUpdateDialog != null && activeUpdateDialog.isShowing()) {
                    activeUpdateDialog.dismiss();
                }
                activeUpdateDialog = UpdateAvailableDialog.show(SettingsActivity.this, release, runtime);
            }

            @Override
            public void showManualStatus(ResultKind kind, String errorCode) {
                if (!isFinishing() && !isDestroyed()) {
                    UpdateAvailableDialog.showManualStatusToast(SettingsActivity.this, kind);
                }
            }

            @Override
            public void openExternalUrl(String url) {
                UpdateAvailableDialog.openExternalBrowser(SettingsActivity.this, url);
            }
        });

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.settings_container, new SettingsFragment())
                    .commit();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (updateRuntime != null) {
            updateRuntime.updateLifecycle(false, false);
        }
    }

    @Override
    protected void onDestroy() {
        if (activeUpdateDialog != null && activeUpdateDialog.isShowing()) {
            activeUpdateDialog.dismiss();
        }
        activeUpdateDialog = null;
        if (updateRuntime != null) {
            updateRuntime.dispose();
            updateRuntime = null;
        }
        super.onDestroy();
    }

    void requestManualUpdateCheck() {
        if (updateRuntime != null) {
            Toast.makeText(this, R.string.update_status_checking, Toast.LENGTH_SHORT).show();
            updateRuntime.checkManual();
        }
    }

    void requestCsvExport() {
        File[] files = ActivityWriter.listCsvFiles(this);
        if (files.length == 0) {
            Toast.makeText(this, R.string.export_csv_empty, Toast.LENGTH_LONG).show();
            return;
        }
        String stamp = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        exportCsvLauncher.launch("Primary_records_" + stamp + ".csv");
    }

    private void handleCsvExportUri(@Nullable Uri uri) {
        if (uri == null) {
            return;
        }
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) {
                Toast.makeText(this, R.string.export_csv_failed, Toast.LENGTH_LONG).show();
                return;
            }
            int rows = ActivityWriter.exportAllCsvToStream(this, out);
            Toast.makeText(this, getString(R.string.export_csv_success, rows), Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Log.e("Primary", "Failed exporting CSV", e);
            Toast.makeText(this, R.string.export_csv_failed, Toast.LENGTH_LONG).show();
        }
    }

    public static class SettingsFragment extends PreferenceFragmentCompat {

        @Override
        public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
            setPreferencesFromResource(R.xml.preferences, rootKey);

            SwitchPreferenceCompat unlockPref = findPreference(DailyGoalManager.PREF_UNLOCK_ALL);
            if (unlockPref != null) {
                unlockPref.setOnPreferenceChangeListener((preference, newValue) -> {
                    boolean wantEnable = Boolean.TRUE.equals(newValue);
                    if (!wantEnable) {
                        return true;
                    }
                    showParentCheckDialog(unlockPref);
                    return false;
                });
            }

            Preference pdfPref = findPreference("print_pdf_action");
            if (pdfPref != null) {
                pdfPref.setOnPreferenceClickListener(preference -> {
                    if (getActivity() != null) {
                        startActivity(new Intent(getActivity(), WorksheetExportActivity.class));
                    }
                    return true;
                });
            }

            ListPreference themePref = findPreference(ThemeHelper.PREF_THEME);
            if (themePref != null) {
                themePref.setOnPreferenceChangeListener((preference, newValue) -> {
                    if (newValue instanceof String) {
                        ThemeHelper.applyThemeMode((String) newValue);
                    }
                    return true;
                });
            }

            Preference exportPref = findPreference("export_csv_action");
            if (exportPref != null) {
                exportPref.setOnPreferenceClickListener(preference -> {
                    if (getActivity() instanceof SettingsActivity) {
                        ((SettingsActivity) getActivity()).requestCsvExport();
                    }
                    return true;
                });
            }

            Preference updatePref = findPreference("check_updates_action");
            if (updatePref != null) {
                updatePref.setOnPreferenceClickListener(preference -> {
                    if (getActivity() instanceof SettingsActivity) {
                        ((SettingsActivity) getActivity()).requestManualUpdateCheck();
                    }
                    return true;
                });
            }

            Preference aboutPref = findPreference("open_about_action");
            if (aboutPref != null) {
                aboutPref.setOnPreferenceClickListener(preference -> {
                    if (getActivity() != null) {
                        Intent intent = new Intent(getActivity(), AboutActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
                        startActivity(intent);
                    }
                    return true;
                });
            }
        }

        private void showParentCheckDialog(SwitchPreferenceCompat unlockPref) {
            if (getContext() == null) return;
            Random rnd = new Random();
            int a = 13 + rnd.nextInt(7); // 13..19
            int b = 6 + rnd.nextInt(4);  // 6..9
            int expected = a * b;

            android.widget.FrameLayout box = new android.widget.FrameLayout(getContext());
            int pad = Math.round(20 * getResources().getDisplayMetrics().density);
            box.setPadding(pad, pad / 2, pad, pad / 4);
            EditText input = new EditText(getContext());
            input.setInputType(InputType.TYPE_CLASS_NUMBER);
            input.setHint(R.string.parent_check_hint);
            input.setBackgroundResource(R.drawable.bg_input_box);
            input.setTextColor(androidx.core.content.ContextCompat.getColor(getContext(), R.color.text_primary));
            input.setHintTextColor(androidx.core.content.ContextCompat.getColor(getContext(), R.color.text_muted));
            input.setGravity(android.view.Gravity.CENTER);
            input.setPadding(pad / 2, pad / 2, pad / 2, pad / 2);
            box.addView(input);

            AlertDialog dlg = new AlertDialog.Builder(getContext())
                    .setTitle(R.string.parent_check_title)
                    .setMessage(getString(R.string.parent_check_msg, a, b))
                    .setView(box)
                    .setPositiveButton(R.string.confirm, (dialog, which) -> {
                        String ans = input.getText().toString().trim();
                        if (String.valueOf(expected).equals(ans)) {
                            unlockPref.setChecked(true);
                            Toast.makeText(getContext(), R.string.parent_check_ok, Toast.LENGTH_SHORT).show();
                        } else {
                            Toast.makeText(getContext(), R.string.parent_check_wrong, Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton(R.string.cancel, null)
                    .create();
            dlg.show();
            TactileMotion.styleDialog(dlg);
        }
    }
}
