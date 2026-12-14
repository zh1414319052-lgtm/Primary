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

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.quaap.primary.base.CommonBaseActivity;
import com.quaap.primary.base.component.TactileMotion;

public class AboutActivity extends CommonBaseActivity {

    private static final String URL_HAOKE = "https://haoke.org";
    private static final String URL_UPSTREAM_REPO = "https://github.com/quaap/Primary";
    private static final String URL_UPSTREAM_ISSUES = "https://github.com/quaap/Primary/issues";
    private static final String URL_UPSTREAM_AUTHOR = "http://quaap.com/D/programming-index?from=primary";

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
    }

    private void bindExternalLink(int viewId, final String url) {
        View row = findViewById(viewId);
        if (row != null) {
            TactileMotion.attachPressFeedback(row);
            row.setOnClickListener(v -> openExternalBrowser(url));
        }
    }

    private void openExternalBrowser(String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.about_open_link_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
