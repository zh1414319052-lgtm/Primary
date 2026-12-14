package com.quaap.primary.timemoney;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.quaap.primary.R;

/**
 * Interactive anti-aliased analog clock dial where learners drag the minute hand
 * (automatically advancing/rewinding the coupled hour hand across 12 o'clock).
 */
public class InteractiveClockView extends View {

    private int mHour = 12;   // 1..12
    private int mMinute = 0;  // 0..59
    private int mSnapStep = 5;

    private final Paint mFacePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mRimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHourHandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mMinuteHandPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mMajorTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mMinorTickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mNumberPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mHubPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mKnobPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public InteractiveClockView(Context context) {
        super(context);
        init(context);
    }

    public InteractiveClockView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public InteractiveClockView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        mFacePaint.setColor(ContextCompat.getColor(context, R.color.clock_face));
        mFacePaint.setStyle(Paint.Style.FILL);

        mRimPaint.setColor(ContextCompat.getColor(context, R.color.clock_rim));
        mRimPaint.setStyle(Paint.Style.STROKE);

        mHourHandPaint.setColor(ContextCompat.getColor(context, R.color.clock_hour_hand));
        mHourHandPaint.setStyle(Paint.Style.STROKE);
        mHourHandPaint.setStrokeCap(Paint.Cap.ROUND);

        mMinuteHandPaint.setColor(ContextCompat.getColor(context, R.color.clock_minute_hand));
        mMinuteHandPaint.setStyle(Paint.Style.STROKE);
        mMinuteHandPaint.setStrokeCap(Paint.Cap.ROUND);

        mMajorTickPaint.setColor(ContextCompat.getColor(context, R.color.clock_rim));
        mMajorTickPaint.setStrokeCap(Paint.Cap.ROUND);

        mMinorTickPaint.setColor(ContextCompat.getColor(context, R.color.clock_tick_minor));
        mMinorTickPaint.setStrokeCap(Paint.Cap.ROUND);

        mNumberPaint.setColor(ContextCompat.getColor(context, R.color.clock_text));
        mNumberPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        mNumberPaint.setTextAlign(Paint.Align.CENTER);

        mHubPaint.setColor(ContextCompat.getColor(context, R.color.colorPrimary));
        mHubPaint.setStyle(Paint.Style.FILL);

        mKnobPaint.setColor(ContextCompat.getColor(context, R.color.clock_minute_hand));
        mKnobPaint.setStyle(Paint.Style.FILL);
    }

    public void setTime(int hour, int minute) {
        int h = ((hour - 1) % 12 + 12) % 12 + 1;
        int m = ((minute % 60) + 60) % 60;
        mHour = h;
        mMinute = m;
        invalidate();
    }

    public void setSnapStep(int step) {
        mSnapStep = Math.max(1, step);
    }

    public void stepHour(int delta) {
        setTime(mHour + delta, mMinute);
    }

    public void stepMinute(int delta) {
        int total = (mHour % 12) * 60 + mMinute + delta;
        total = ((total % 720) + 720) % 720;
        int newH = total / 60;
        if (newH == 0) newH = 12;
        mHour = newH;
        mMinute = total % 60;
        invalidate();
    }

    public int getHour() {
        return mHour;
    }

    public int getMinute() {
        return mMinute;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int size = Math.min(getWidth(), getHeight());
        if (size <= 0) return;

        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = size / 2f - size * 0.045f;

        mRimPaint.setStrokeWidth(Math.max(4f, size / 65f));
        mHourHandPaint.setStrokeWidth(Math.max(7f, size / 32f));
        mMinuteHandPaint.setStrokeWidth(Math.max(5f, size / 44f));
        mMajorTickPaint.setStrokeWidth(Math.max(3f, size / 110f));
        mMinorTickPaint.setStrokeWidth(Math.max(1.5f, size / 200f));
        mNumberPaint.setTextSize(size * 0.105f);

        Paint.FontMetrics fm = mNumberPaint.getFontMetrics();
        float textCenterOffset = -(fm.ascent + fm.descent) / 2f;

        canvas.drawCircle(cx, cy, radius, mFacePaint);
        canvas.drawCircle(cx, cy, radius, mRimPaint);

        double hourRad = 2 * Math.PI / 12.0;
        double minRad = 2 * Math.PI / 60.0;
        float minorLen = radius * 0.06f;
        float majorLen = radius * 0.11f;
        float numRadius = radius * 0.77f;

        for (int t = 1; t <= 60; t++) {
            float dx = (float) Math.cos(minRad * t - Math.PI / 2.0);
            float dy = (float) Math.sin(minRad * t - Math.PI / 2.0);
            if (t % 5 == 0) {
                canvas.drawLine(cx + dx * (radius - mRimPaint.getStrokeWidth()),
                        cy + dy * (radius - mRimPaint.getStrokeWidth()),
                        cx + dx * (radius - majorLen),
                        cy + dy * (radius - majorLen), mMajorTickPaint);
                canvas.drawText(String.valueOf(t / 5), cx + dx * numRadius, cy + dy * numRadius + textCenterOffset, mNumberPaint);
            } else {
                canvas.drawLine(cx + dx * (radius - mRimPaint.getStrokeWidth()),
                        cy + dy * (radius - mRimPaint.getStrokeWidth()),
                        cx + dx * (radius - minorLen),
                        cy + dy * (radius - minorLen), mMinorTickPaint);
            }
        }

        // Hour hand (coupled continuously with minutes)
        double hAngle = hourRad * (mHour + mMinute / 60.0) - Math.PI / 2.0;
        float hx = (float) (Math.cos(hAngle) * radius * 0.48f);
        float hy = (float) (Math.sin(hAngle) * radius * 0.48f);
        canvas.drawLine(cx, cy, cx + hx, cy + hy, mHourHandPaint);

        // Minute hand + draggable tip knob
        double mAngle = minRad * mMinute - Math.PI / 2.0;
        float mx = (float) (Math.cos(mAngle) * radius * 0.72f);
        float my = (float) (Math.sin(mAngle) * radius * 0.72f);
        canvas.drawLine(cx, cy, cx + mx, cy + my, mMinuteHandPaint);
        canvas.drawCircle(cx + mx, cy + my, Math.max(8f, size / 30f), mKnobPaint);

        canvas.drawCircle(cx, cy, Math.max(7f, size / 40f), mHubPaint);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN
                || event.getActionMasked() == MotionEvent.ACTION_MOVE) {
            if (getParent() != null) {
                getParent().requestDisallowInterceptTouchEvent(true);
            }
            float cx = getWidth() / 2f;
            float cy = getHeight() / 2f;
            float dx = event.getX() - cx;
            float dy = event.getY() - cy;
            if (Math.hypot(dx, dy) < 16) {
                return true;
            }
            double angle = Math.atan2(dy, dx) + Math.PI / 2.0;
            if (angle < 0) angle += 2 * Math.PI;
            int rawMin = (int) Math.round(angle / (2 * Math.PI) * 60.0) % 60;
            int snapped = (Math.round(rawMin / (float) mSnapStep) * mSnapStep) % 60;

            // Detect wrap across 12 o'clock to couple hour hand naturally
            int diff = snapped - mMinute;
            if (diff < -30) {
                mHour = (mHour % 12) + 1;
            } else if (diff > 30) {
                mHour = (mHour == 1) ? 12 : (mHour - 1);
            }
            mMinute = snapped;
            invalidate();
            return true;
        }
        return super.onTouchEvent(event);
    }
}
