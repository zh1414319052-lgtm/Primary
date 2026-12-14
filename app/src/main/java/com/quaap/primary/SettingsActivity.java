package com.quaap.primary;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.google.android.material.appbar.MaterialToolbar;
import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.ThemeHelper;
import com.quaap.primary.base.component.ActivityWriter;

import java.io.File;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Created by tom on 12/29/16.
 * <p>
 * Copyright (C) 2016  tom
 * Modified 2026 for Haoke Community Edition (migrated to AndroidX PreferenceFragmentCompat, Theme selector, SAF CSV export).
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

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setupToolbarAndInsets(findViewById(R.id.settings_root), toolbar, true);

        if (savedInstanceState == null) {
            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.settings_container, new SettingsFragment())
                    .commit();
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
    }
}
