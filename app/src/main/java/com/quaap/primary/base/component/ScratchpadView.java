package com.quaap.primary.base.component;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.quaap.primary.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Canvas finger scratchpad with faint workbook grid lines for vertical arithmetic drafts.
 */
public class ScratchpadView extends View {

    private final List<Path> mStrokes = new ArrayList<>();
    private Path mCurrentPath;
    private float mLastX;
    private float mLastY;

    private final Paint mStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float mGridStepPx;

    public ScratchpadView(Context context) {
        super(context);
        init(context);
    }

    public ScratchpadView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ScratchpadView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        mStrokePaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        mStrokePaint.setStyle(Paint.Style.STROKE);
        mStrokePaint.setStrokeCap(Paint.Cap.ROUND);
        mStrokePaint.setStrokeJoin(Paint.Join.ROUND);
        mStrokePaint.setStrokeWidth(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 3.2f, getResources().getDisplayMetrics()));

        mGridPaint.setColor(ContextCompat.getColor(context, R.color.stroke_subtle));
        mGridPaint.setAlpha(135);
        mGridPaint.setStrokeWidth(1f);

        mGridStepPx = TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, 26f, getResources().getDisplayMetrics());
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        // Faint square workbook grid for aligning vertical arithmetic digits
        for (float x = mGridStepPx; x < w; x += mGridStepPx) {
            canvas.drawLine(x, 0, x, h, mGridPaint);
        }
        for (float y = mGridStepPx; y < h; y += mGridStepPx) {
            canvas.drawLine(0, y, w, y, mGridPaint);
        }

        for (Path p : mStrokes) {
            canvas.drawPath(p, mStrokePaint);
        }
        if (mCurrentPath != null) {
            canvas.drawPath(mCurrentPath, mStrokePaint);
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        float x = event.getX();
        float y = event.getY();
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                mCurrentPath = new Path();
                mCurrentPath.moveTo(x, y);
                mLastX = x;
                mLastY = y;
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
                if (mCurrentPath != null) {
                    float midX = (mLastX + x) / 2f;
                    float midY = (mLastY + y) / 2f;
                    mCurrentPath.quadTo(mLastX, mLastY, midX, midY);
                    mLastX = x;
                    mLastY = y;
                    invalidate();
                }
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (mCurrentPath != null) {
                    mCurrentPath.lineTo(x, y);
                    mStrokes.add(mCurrentPath);
                    mCurrentPath = null;
                    invalidate();
                }
                return true;
            default:
                return false;
        }
    }

    public void undo() {
        if (!mStrokes.isEmpty()) {
            mStrokes.remove(mStrokes.size() - 1);
            invalidate();
        }
    }

    public void clear() {
        mStrokes.clear();
        mCurrentPath = null;
        invalidate();
    }
}
