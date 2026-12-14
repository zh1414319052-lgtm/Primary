package com.quaap.primary.base.component;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.quaap.primary.R;
import com.quaap.primary.base.data.DailyGoalManager;

import java.util.Collections;
import java.util.List;

/**
 * Compact 7-day activity chart: rounded bars for daily solved questions + smooth emerald line for daily accuracy %.
 */
public class WeeklyTrendChartView extends View {

    private List<DailyGoalManager.DayStat> mStats = Collections.emptyList();

    private final Paint mBarPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mBarEmptyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mDotPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mDotRingPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mLabelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mValuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint mGridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public WeeklyTrendChartView(Context context) {
        super(context);
        init(context);
    }

    public WeeklyTrendChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public WeeklyTrendChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        mBarPaint.setColor(ContextCompat.getColor(context, R.color.colorPrimary));
        mBarPaint.setStyle(Paint.Style.FILL);

        mBarEmptyPaint.setColor(ContextCompat.getColor(context, R.color.bg_surface_alt));
        mBarEmptyPaint.setStyle(Paint.Style.FILL);

        mLinePaint.setColor(ContextCompat.getColor(context, R.color.colorAccent));
        mLinePaint.setStyle(Paint.Style.STROKE);
        mLinePaint.setStrokeWidth(dp(2.8f));
        mLinePaint.setStrokeCap(Paint.Cap.ROUND);
        mLinePaint.setStrokeJoin(Paint.Join.ROUND);

        mDotPaint.setColor(ContextCompat.getColor(context, R.color.colorAccent));
        mDotPaint.setStyle(Paint.Style.FILL);

        mDotRingPaint.setColor(ContextCompat.getColor(context, R.color.bg_surface));
        mDotRingPaint.setStyle(Paint.Style.STROKE);
        mDotRingPaint.setStrokeWidth(dp(2.2f));

        mLabelPaint.setColor(ContextCompat.getColor(context, R.color.text_secondary));
        mLabelPaint.setTextSize(sp(11.5f));
        mLabelPaint.setTextAlign(Paint.Align.CENTER);

        mValuePaint.setColor(ContextCompat.getColor(context, R.color.text_primary));
        mValuePaint.setTextSize(sp(10.5f));
        mValuePaint.setTextAlign(Paint.Align.CENTER);

        mGridPaint.setColor(ContextCompat.getColor(context, R.color.stroke_subtle));
        mGridPaint.setStrokeWidth(dp(1f));
        mGridPaint.setPathEffect(new DashPathEffect(new float[]{dp(4), dp(4)}, 0));
    }

    public void setStats(List<DailyGoalManager.DayStat> stats) {
        mStats = stats != null ? stats : Collections.emptyList();
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (mStats.isEmpty()) return;

        int w = getWidth();
        int h = getHeight();
        float padLeft = dp(10);
        float padRight = dp(10);
        float padTop = dp(22);
        float padBottom = dp(26);

        float chartW = w - padLeft - padRight;
        float chartH = h - padTop - padBottom;
        if (chartW <= 0 || chartH <= 0) return;

        // Baseline & mid guide
        float baseY = padTop + chartH;
        canvas.drawLine(padLeft, baseY, w - padRight, baseY, mGridPaint);
        canvas.drawLine(padLeft, padTop + chartH / 2f, w - padRight, padTop + chartH / 2f, mGridPaint);

        int maxTotal = 10;
        for (DailyGoalManager.DayStat s : mStats) {
            if (s.total > maxTotal) maxTotal = s.total;
        }

        int n = mStats.size();
        float slotW = chartW / n;
        float barW = Math.min(dp(24), slotW * 0.46f);
        float radius = dp(6);

        Path accPath = new Path();
        boolean pathStarted = false;

        for (int i = 0; i < n; i++) {
            DailyGoalManager.DayStat s = mStats.get(i);
            float cx = padLeft + slotW * i + slotW / 2f;

            // Bar
            float barH = s.total > 0 ? Math.max(dp(6), (s.total / (float) maxTotal) * chartH) : dp(4);
            RectF rect = new RectF(cx - barW / 2f, baseY - barH, cx + barW / 2f, baseY);
            canvas.drawRoundRect(rect, radius, radius, s.total > 0 ? mBarPaint : mBarEmptyPaint);

            // Count label above bar
            if (s.total > 0) {
                canvas.drawText(String.valueOf(s.total), cx, baseY - barH - dp(5), mValuePaint);
            }

            // Date label below axis
            canvas.drawText(s.shortLabel, cx, baseY + dp(16), mLabelPaint);

            // Accuracy trend line point
            if (s.accuracyPercent >= 0) {
                float accY = baseY - (s.accuracyPercent / 100f) * chartH;
                if (!pathStarted) {
                    accPath.moveTo(cx, accY);
                    pathStarted = true;
                } else {
                    accPath.lineTo(cx, accY);
                }
            }
        }

        if (pathStarted) {
            canvas.drawPath(accPath, mLinePaint);
            for (int i = 0; i < n; i++) {
                DailyGoalManager.DayStat s = mStats.get(i);
                if (s.accuracyPercent >= 0) {
                    float cx = padLeft + slotW * i + slotW / 2f;
                    float accY = baseY - (s.accuracyPercent / 100f) * chartH;
                    canvas.drawCircle(cx, accY, dp(4.5f), mDotPaint);
                    canvas.drawCircle(cx, accY, dp(4.5f), mDotRingPaint);
                }
            }
        }
    }

    private float dp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private float sp(float v) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, v, getResources().getDisplayMetrics());
    }
}
