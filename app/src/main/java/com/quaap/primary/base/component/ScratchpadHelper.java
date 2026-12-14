package com.quaap.primary.base.component;

import android.app.Activity;
import android.view.View;

import com.quaap.primary.R;

/**
 * Wires the shared scratchpad overlay (undo / clear / close / toggle) inside any practice Activity.
 */
public final class ScratchpadHelper {

    private final View mOverlay;
    private final ScratchpadView mCanvas;

    public ScratchpadHelper(Activity activity) {
        mOverlay = activity.findViewById(R.id.scratchpad_overlay);
        mCanvas = activity.findViewById(R.id.scratchpad_canvas);
        if (mOverlay != null && mCanvas != null) {
            View undo = mOverlay.findViewById(R.id.btn_scratch_undo);
            View clear = mOverlay.findViewById(R.id.btn_scratch_clear);
            View close = mOverlay.findViewById(R.id.btn_scratch_close);
            if (undo != null) undo.setOnClickListener(v -> mCanvas.undo());
            if (clear != null) clear.setOnClickListener(v -> mCanvas.clear());
            if (close != null) close.setOnClickListener(v -> hide());
        }
    }

    public void toggle() {
        if (mOverlay == null) return;
        if (isVisible()) {
            hide();
        } else {
            show();
        }
    }

    public void show() {
        if (mOverlay != null) {
            mOverlay.setVisibility(View.VISIBLE);
        }
    }

    public void hide() {
        if (mOverlay != null) {
            mOverlay.setVisibility(View.GONE);
        }
    }

    public void clear() {
        if (mCanvas != null) {
            mCanvas.clear();
        }
    }

    public boolean isVisible() {
        return mOverlay != null && mOverlay.getVisibility() == View.VISIBLE;
    }
}
