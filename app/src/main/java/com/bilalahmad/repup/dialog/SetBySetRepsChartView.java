package com.bilalahmad.repup.dialog;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

import java.util.ArrayList;
import java.util.List;

public class SetBySetRepsChartView extends View {

    private final List<Integer> currentReps = new ArrayList<>();
    private final List<Integer> previousReps = new ArrayList<>();

    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint axisTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valueTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint currentLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint currentPointFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint prevLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint prevPointFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public SetBySetRepsChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        initPaints();
    }

    private void initPaints() {
        gridPaint.setColor(0xFFE2E6E1);
        gridPaint.setStrokeWidth(2f);

        axisTextPaint.setColor(0xFF6B7280);
        axisTextPaint.setTextSize(28f);

        valueTextPaint.setColor(0xFFEA580C);
        valueTextPaint.setTextSize(28f);
        valueTextPaint.setTextAlign(Paint.Align.CENTER);

        currentLinePaint.setColor(0xFFEA580C);
        currentLinePaint.setStrokeWidth(6f);
        currentLinePaint.setStyle(Paint.Style.STROKE);
        currentLinePaint.setStrokeCap(Paint.Cap.ROUND);
        currentLinePaint.setStrokeJoin(Paint.Join.ROUND);

        currentPointFillPaint.setColor(0xFFFFFFFF);
        currentPointFillPaint.setStyle(Paint.Style.FILL);

        prevLinePaint.setColor(0xFF9CA3AF);
        prevLinePaint.setStrokeWidth(4f);
        prevLinePaint.setStyle(Paint.Style.STROKE);
        prevLinePaint.setPathEffect(new DashPathEffect(new float[]{12f, 10f}, 0f));

        prevPointFillPaint.setColor(0xFFF4F6F3);
        prevPointFillPaint.setStyle(Paint.Style.FILL);
    }

    public void setSeriesData(List<Integer> current, List<Integer> previous) {
        currentReps.clear();
        previousReps.clear();
        if (current != null) currentReps.addAll(current);
        if (previous != null) previousReps.addAll(previous);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (currentReps.isEmpty()) return;

        int maxVal = 10;
        for (int v : currentReps) maxVal = Math.max(maxVal, v);
        for (int v : previousReps) maxVal = Math.max(maxVal, v);
        maxVal = ((maxVal + 4) / 5) * 5; // Round up to nearest 5

        float leftPad = 56f;
        float rightPad = 32f;
        float topPad = 38f;
        float bottomPad = 46f;

        float chartW = getWidth() - leftPad - rightPad;
        float chartH = getHeight() - topPad - bottomPad;
        if (chartW <= 0 || chartH <= 0) return;

        // Horizontal grid lines (0, mid, max)
        int[] yTicks = {0, maxVal / 2, maxVal};
        for (int tick : yTicks) {
            float y = topPad + chartH - ((float) tick / maxVal) * chartH;
            canvas.drawLine(leftPad, y, leftPad + chartW, y, gridPaint);
            canvas.drawText(String.valueOf(tick), 8f, y + 9f, axisTextPaint);
        }

        int count = currentReps.size();
        float stepX = (count > 1) ? chartW / (count - 1) : 0f;

        // Previous line
        if (!previousReps.isEmpty()) {
            int prevCount = Math.min(count, previousReps.size());
            float prevStepX = (prevCount > 1) ? chartW / (prevCount - 1) : 0f;
            for (int i = 0; i < prevCount; i++) {
                float x = (prevCount == 1) ? leftPad + chartW / 2f : leftPad + i * prevStepX;
                float y = topPad + chartH - ((float) previousReps.get(i) / maxVal) * chartH;

                if (i + 1 < prevCount) {
                    float nextX = leftPad + (i + 1) * prevStepX;
                    float nextY = topPad + chartH - ((float) previousReps.get(i + 1) / maxVal) * chartH;
                    canvas.drawLine(x, y, nextX, nextY, prevLinePaint);
                }
                canvas.drawCircle(x, y, 8f, prevPointFillPaint);
                canvas.drawCircle(x, y, 8f, prevLinePaint);
            }
        }

        // Current session line + set labels + value labels
        for (int i = 0; i < count; i++) {
            float x = (count == 1) ? leftPad + chartW / 2f : leftPad + i * stepX;
            int reps = currentReps.get(i);
            float y = topPad + chartH - ((float) reps / maxVal) * chartH;

            if (i + 1 < count) {
                float nextX = leftPad + (i + 1) * stepX;
                float nextY = topPad + chartH - ((float) currentReps.get(i + 1) / maxVal) * chartH;
                canvas.drawLine(x, y, nextX, nextY, currentLinePaint);
            }

            canvas.drawCircle(x, y, 9f, currentPointFillPaint);
            canvas.drawCircle(x, y, 9f, currentLinePaint);
            canvas.drawText(String.valueOf(reps), x, y - 14f, valueTextPaint);

            axisTextPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("S" + (i + 1), x, getHeight() - 10f, axisTextPaint);
            axisTextPaint.setTextAlign(Paint.Align.LEFT);
        }
    }
}