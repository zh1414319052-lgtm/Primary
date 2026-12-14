package com.quaap.primary.base.component;

import android.animation.ObjectAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ProgressBar;

import androidx.appcompat.app.AlertDialog;

import com.quaap.primary.R;

/**
 * Style B (Tactile Toy Blocks) motion and dialog-chrome helper.
 * Respects system reduced-motion preferences (ANIMATOR_DURATION_SCALE == 0).
 */
public final class TactileMotion {

    private TactileMotion() {}

    public static boolean isReducedMotion(Context context) {
        if (context == null) return false;
        try {
            float scale = Settings.Global.getFloat(
                    context.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1.0f);
            return scale == 0f;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Adds crisp physical toy-block press feedback (gentle 0.97 scale down on ACTION_DOWN,
     * light spring rebound on ACTION_UP/CANCEL) without hijacking OnClickListener.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachPressFeedback(View view) {
        if (view == null) return;
        view.setOnTouchListener((v, event) -> {
            if (isReducedMotion(v.getContext())) return false;
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                v.animate().cancel();
                v.animate()
                        .scaleX(0.97f)
                        .scaleY(0.96f)
                        .setDuration(75)
                        .setInterpolator(new DecelerateInterpolator())
                        .start();
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                v.animate().cancel();
                v.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .setDuration(140)
                        .setInterpolator(new OvershootInterpolator(1.4f))
                        .start();
            }
            return false;
        });
    }

    /** Celebratory micro-pop for correct answers, badges, and goal milestones. */
    public static void popSuccess(View view) {
        if (view == null || isReducedMotion(view.getContext())) return;
        view.animate().cancel();
        view.setScaleX(0.94f);
        view.setScaleY(0.94f);
        view.animate()
                .scaleX(1.0f)
                .scaleY(1.0f)
                .setDuration(220)
                .setInterpolator(new OvershootInterpolator(2.2f))
                .start();
    }

    /** Brief non-blocking horizontal shake on wrong answers. */
    public static void shakeWrong(View view) {
        if (view == null || isReducedMotion(view.getContext())) return;
        float d = view.getResources().getDisplayMetrics().density * 7f;
        ObjectAnimator anim = ObjectAnimator.ofFloat(
                view, View.TRANSLATION_X, 0f, -d, d, -d * 0.6f, d * 0.6f, 0f);
        anim.setDuration(260);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.start();
    }

    /** Smoothly animates a ProgressBar towards its real target value. */
    public static void animateProgress(ProgressBar bar, int target) {
        if (bar == null) return;
        int clamped = Math.max(0, Math.min(bar.getMax(), target));
        if (isReducedMotion(bar.getContext()) || !bar.isAttachedToWindow()) {
            bar.setProgress(clamped);
            return;
        }
        ObjectAnimator anim = ObjectAnimator.ofInt(bar, "progress", bar.getProgress(), clamped);
        anim.setDuration(220);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.start();
    }

    /** Applies clean Style B rounded 3D dialog chrome with zero M3 lavender tint. */
    public static void styleDialog(AlertDialog dialog) {
        if (dialog == null) return;
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawableResource(R.drawable.bg_dialog_surface);
            window.setDimAmount(0.58f);
        }
    }

    /** Applies transparent window background when custom dialog root already draws bg_dialog_surface. */
    public static void styleCustomViewDialog(AlertDialog dialog) {
        if (dialog == null) return;
        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setDimAmount(0.58f);
        }
    }
}
