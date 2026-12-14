/*
 * Copyright (C) 2026 Haoke Community Optimization Contributors
 * Licensed under the GNU GPLv3 or later (updater module Apache-2.0 compatible).
 */

package com.quaap.primary.updates;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.quaap.primary.R;
import com.quaap.primary.base.component.TactileMotion;
import com.quaap.primary.updates.HaokeUpdateModels.Release;
import com.quaap.primary.updates.HaokeUpdateModels.ResultKind;

import java.util.Locale;

/**
 * Style B (Tactile Toy Blocks) update notification dialog displaying strictly plain-text
 * release notes (never parsed as HTML) with Download, Version Page, Later (24h), and Ignore actions.
 */
public final class UpdateAvailableDialog {

    private UpdateAvailableDialog() {
    }

    private static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private static boolean isChineseLocale() {
        String lang = Locale.getDefault().getLanguage();
        return lang != null && lang.toLowerCase(Locale.US).startsWith("zh");
    }

    @NonNull
    public static Dialog show(@NonNull Context context,
                              @NonNull Release release,
                              @NonNull HaokeUpdateRuntime runtime) {
        boolean zh = isChineseLocale();
        String notes = zh
                ? (release.notesZh != null && !release.notesZh.trim().isEmpty() ? release.notesZh : release.notesEn)
                : (release.notesEn != null && !release.notesEn.trim().isEmpty() ? release.notesEn : release.notesZh);
        if (notes == null || notes.trim().isEmpty()) {
            notes = context.getString(R.string.update_notes_empty);
        }

        Dialog dialog = new Dialog(context, R.style.TactileAlertDialogTheme);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCanceledOnTouchOutside(true);

        int pad20 = dp(context, 20f);
        int pad14 = dp(context, 14f);
        int pad12 = dp(context, 12f);
        int pad8 = dp(context, 8f);
        int divH = Math.max(1, dp(context, 1f));
        int dividerColor = ContextCompat.getColor(context, R.color.stroke_subtle);
        int textPrimary = ContextCompat.getColor(context, R.color.text_primary);
        int textMuted = ContextCompat.getColor(context, R.color.text_muted);
        int colorPrimary = ContextCompat.getColor(context, R.color.colorPrimary);
        int textOnPrimary = ContextCompat.getColor(context, R.color.text_on_primary);

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundResource(R.drawable.bg_dialog_surface);

        // Header
        TextView titleView = new TextView(context);
        titleView.setText(R.string.update_dialog_title);
        titleView.setTextColor(textPrimary);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18.5f);
        titleView.setTypeface(null, Typeface.BOLD);
        titleView.setPadding(pad20, dp(context, 18f), pad20, pad14);
        root.addView(titleView);

        View topDiv = new View(context);
        topDiv.setBackgroundColor(dividerColor);
        root.addView(topDiv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, divH));

        // Body
        LinearLayout body = new LinearLayout(context);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(pad20, dp(context, 16f), pad20, dp(context, 16f));

        TextView versionPill = new TextView(context);
        versionPill.setText(context.getString(R.string.update_dialog_version, release.versionName));
        versionPill.setBackgroundResource(R.drawable.bg_pill_solid_blue);
        versionPill.setTextColor(textOnPrimary);
        versionPill.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        versionPill.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        versionPill.setPadding(pad12, dp(context, 5f), pad12, dp(context, 5f));
        body.addView(versionPill, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView notesView = new TextView(context);
        // Strictly plain text; never render remote release notes as HTML.
        notesView.setText(notes);
        notesView.setTextColor(textPrimary);
        notesView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f);
        notesView.setLineSpacing(dp(context, 3f), 1.0f);
        notesView.setTextIsSelectable(true);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        nlp.topMargin = dp(context, 12f);
        body.addView(notesView, nlp);

        TextView pageLink = new TextView(context);
        pageLink.setText(R.string.update_action_version_page);
        pageLink.setTextColor(colorPrimary);
        pageLink.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        pageLink.setTypeface(null, Typeface.BOLD);
        pageLink.setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_open_external, 0);
        pageLink.setCompoundDrawablePadding(dp(context, 6f));
        pageLink.setPadding(0, pad14, 0, dp(context, 2f));
        pageLink.setClickable(true);
        pageLink.setFocusable(true);
        TactileMotion.attachPressFeedback(pageLink);
        pageLink.setOnClickListener(v -> runtime.onUserOpenVersionPage());
        body.addView(pageLink, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ScrollView scroll = new ScrollView(context);
        scroll.addView(body);
        root.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        View botDiv = new View(context);
        botDiv.setBackgroundColor(dividerColor);
        root.addView(botDiv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, divH));

        // Footer tactile 3D buttons
        LinearLayout footer = new LinearLayout(context);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPadding(pad14, pad12, dp(context, 16f), pad14);

        TextView ignoreBtn = new TextView(context);
        ignoreBtn.setText(R.string.update_action_ignore);
        ignoreBtn.setTextColor(textMuted);
        ignoreBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        ignoreBtn.setTypeface(null, Typeface.BOLD);
        ignoreBtn.setPadding(pad8, pad8, pad8, pad8);
        ignoreBtn.setClickable(true);
        ignoreBtn.setFocusable(true);
        TactileMotion.attachPressFeedback(ignoreBtn);
        ignoreBtn.setOnClickListener(v -> {
            runtime.onUserIgnore();
            dialog.dismiss();
        });
        footer.addView(ignoreBtn);

        View spacer = new View(context);
        footer.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1f));

        TextView laterBtn = new TextView(context);
        laterBtn.setText(R.string.update_action_later);
        laterBtn.setTextColor(textPrimary);
        laterBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        laterBtn.setTypeface(null, Typeface.BOLD);
        laterBtn.setGravity(Gravity.CENTER);
        laterBtn.setBackgroundResource(R.drawable.bg_btn_tactile_white);
        laterBtn.setPadding(pad14, dp(context, 6f), pad14, dp(context, 10f));
        laterBtn.setClickable(true);
        laterBtn.setFocusable(true);
        TactileMotion.attachPressFeedback(laterBtn);
        laterBtn.setOnClickListener(v -> {
            runtime.onUserLater();
            dialog.dismiss();
        });
        LinearLayout.LayoutParams laterLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 44f));
        laterLp.setMarginEnd(pad8);
        footer.addView(laterBtn, laterLp);

        TextView downloadBtn = new TextView(context);
        downloadBtn.setText(R.string.update_action_download);
        downloadBtn.setTextColor(textOnPrimary);
        downloadBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
        downloadBtn.setTypeface(null, Typeface.BOLD);
        downloadBtn.setGravity(Gravity.CENTER);
        downloadBtn.setBackgroundResource(R.drawable.bg_btn_tactile_blue);
        downloadBtn.setPadding(pad14, dp(context, 6f), pad14, dp(context, 10f));
        downloadBtn.setClickable(true);
        downloadBtn.setFocusable(true);
        TactileMotion.attachPressFeedback(downloadBtn);
        downloadBtn.setOnClickListener(v -> {
            runtime.onUserOpenDownload();
            dialog.dismiss();
        });
        footer.addView(downloadBtn, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, dp(context, 44f)));

        root.addView(footer);

        dialog.setContentView(root);
        dialog.setOnDismissListener(d -> runtime.onOfferDismissed());

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setDimAmount(0.55f);
            DisplayMetrics dm = context.getResources().getDisplayMetrics();
            int maxW = dp(context, 348f);
            window.setLayout(Math.min((int) (dm.widthPixels * 0.90f), maxW),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        dialog.show();
        return dialog;
    }

    public static void showManualStatusToast(@NonNull Context context, @NonNull ResultKind kind) {
        int resId;
        switch (kind) {
            case CURRENT:
                resId = R.string.update_status_current;
                break;
            case NONE:
            case WITHDRAWN:
                resId = R.string.update_status_none;
                break;
            case INCOMPATIBLE:
                resId = R.string.update_status_incompatible;
                break;
            default:
                resId = R.string.update_status_error;
                break;
        }
        Toast.makeText(context, resId, Toast.LENGTH_SHORT).show();
    }

    public static void openExternalBrowser(@NonNull Context context, @NonNull String url) {
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, R.string.about_open_link_failed, Toast.LENGTH_SHORT).show();
        }
    }
}
