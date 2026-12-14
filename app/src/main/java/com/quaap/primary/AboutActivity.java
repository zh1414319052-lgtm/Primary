package com.quaap.primary;

/**
 * Created by tom on 12/15/16.
 * <p>
 * Copyright (C) 2016   Tom Kliethermes
 * Modified 2026 for Haoke Community Edition (upstream attribution, GPL-3.0 notice, Haoke Tools external link).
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

import android.app.Dialog;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.component.TactileMotion;
import com.quaap.primary.updates.HaokeUpdateModels.Release;
import com.quaap.primary.updates.HaokeUpdateModels.ResultKind;
import com.quaap.primary.updates.HaokeUpdateRuntime;
import com.quaap.primary.updates.UpdateAvailableDialog;

public class AboutActivity extends CommonBaseActivity {

    private static final String URL_HAOKE = "https://haoke.org";
    private static final String URL_UPSTREAM_REPO = "https://github.com/quaap/Primary";
    private static final String URL_UPSTREAM_ISSUES = "https://github.com/quaap/Primary/issues";
    private static final String URL_UPSTREAM_AUTHOR = "http://quaap.com/D/programming-index?from=primary";

    private HaokeUpdateRuntime updateRuntime;
    private Dialog activeUpdateDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        setupTactileTopBar(findViewById(R.id.activity_about), getString(R.string.about), false);

        TextView txtAppName = findViewById(R.id.txtappname);
        TextView txtVersionBadge = findViewById(R.id.txt_version_badge);

        String version = BuildConfig.VERSION_NAME;
        try {
            PackageInfo pInfo = getPackageManager().getPackageInfo(getPackageName(), 0);
            if (pInfo.versionName != null) {
                version = pInfo.versionName;
            }
        } catch (PackageManager.NameNotFoundException ignored) {
        }

        txtAppName.setText(R.string.app_name);
        txtVersionBadge.setText(getString(R.string.about_edition_badge) + " · v" + version);

        bindExternalLink(R.id.row_haoke_tools, URL_HAOKE);
        bindExternalLink(R.id.row_upstream_repo, URL_UPSTREAM_REPO);
        bindExternalLink(R.id.row_upstream_issues, URL_UPSTREAM_ISSUES);
        bindExternalLink(R.id.row_upstream_author, URL_UPSTREAM_AUTHOR);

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
                activeUpdateDialog = UpdateAvailableDialog.show(AboutActivity.this, release, runtime);
            }

            @Override
            public void showManualStatus(ResultKind kind, String errorCode) {
                if (!isFinishing() && !isDestroyed()) {
                    UpdateAvailableDialog.showManualStatusToast(AboutActivity.this, kind);
                }
            }

            @Override
            public void openExternalUrl(String url) {
                UpdateAvailableDialog.openExternalBrowser(AboutActivity.this, url);
            }
        });

        View updateRow = findViewById(R.id.row_check_updates);
        if (updateRow != null) {
            TactileMotion.attachPressFeedback(updateRow);
            updateRow.setOnClickListener(v -> {
                Toast.makeText(AboutActivity.this, R.string.update_status_checking, Toast.LENGTH_SHORT).show();
                updateRuntime.checkManual();
            });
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

    private void bindExternalLink(int viewId, final String url) {
        View row = findViewById(viewId);
        if (row != null) {
            TactileMotion.attachPressFeedback(row);
            row.setOnClickListener(v -> UpdateAvailableDialog.openExternalBrowser(AboutActivity.this, url));
        }
    }
}
