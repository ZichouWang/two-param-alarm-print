package com.leyutek.nibpmonitor.history;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import com.leyutek.nibpmonitor.data.Measurement;
import com.leyutek.nibpmonitor.util.DateRanges;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Custom-drawn daily trend: two temperature curves share a °C lane, SYS/DIA
 * share a mmHg lane, and pulse has its own bpm lane. All three lanes share the
 * measurement time axis. No chart library or AndroidX is involved.
 */
public class TrendChartView extends View {
    private final RectF tempLaneRect = new RectF();
    private final RectF bloodPressureLaneRect = new RectF();
    private final RectF pulseLaneRect = new RectF();
    private static final int COLOR_T1 = Color.rgb(166, 27, 27);
    private static final int COLOR_T2 = Color.rgb(30, 107, 77);
    private static final int COLOR_SYS = Color.rgb(166, 27, 27);
    private static final int COLOR_DIA = Color.rgb(10, 110, 146);
    private static final int COLOR_PULSE = Color.rgb(106, 61, 154);
    private static final int COLOR_TEXT = Color.rgb(27, 43, 54);
    private static final int COLOR_SECONDARY = Color.rgb(90, 108, 121);
    private static final int COLOR_LANE = Color.rgb(248, 251, 252);
    private static final int COLOR_BORDER = Color.rgb(216, 226, 233);
    private static final int COLOR_GRID = Color.rgb(221, 231, 237);

    private final float density;
    private final float scaledDensity;
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Measurement> measurements = new ArrayList<Measurement>();

    public TrendChartView(Context context) {
        this(context, null);
    }

    public TrendChartView(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public TrendChartView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = getResources().getDisplayMetrics().density;
        scaledDensity = getResources().getDisplayMetrics().scaledDensity;
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL));
    }

    /** Stores a sorted copy; oldest measurement is drawn at the left edge. */
    public void setMeasurements(List<Measurement> source) {
        measurements.clear();
        if (source != null) measurements.addAll(source);
        Collections.sort(measurements, new Comparator<Measurement>() {
            @Override
            public int compare(Measurement left, Measurement right) {
                int byTime = Long.compare(left.getMeasuredAt(), right.getMeasuredAt());
                if (byTime != 0) return byTime;
                return Long.compare(left.getId(), right.getId());
            }
        });
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;
        if (measurements.isEmpty()) {
            drawEmpty(canvas, width, height, "暂无趋势数据");
            return;
        }

        float top = dp(8f);
        float bottom = dp(24f);
        float gap = dp(7f);
        float available = height - top - bottom - 2f * gap;
        if (available < dp(120f)) {
            drawEmpty(canvas, width, height, "图表区域过小");
            return;
        }
        float tempHeight = available * 0.34f;
        float bpHeight = available * 0.34f;
        float pulseHeight = available - tempHeight - bpHeight;
        float laneLeft = dp(4f);
        float laneRight = width - dp(4f);

        tempLaneRect.set(laneLeft, top, laneRight, top + tempHeight);
        bloodPressureLaneRect.set(laneLeft, tempLaneRect.bottom + gap, laneRight,
                tempLaneRect.bottom + gap + bpHeight);
        pulseLaneRect.set(laneLeft, bloodPressureLaneRect.bottom + gap, laneRight,
                bloodPressureLaneRect.bottom + gap + pulseHeight);

        long xMin = measurements.get(0).getMeasuredAt();
        long xMax = measurements.get(measurements.size() - 1).getMeasuredAt();

        drawTemperatureLane(canvas, tempLaneRect, xMin, xMax);
        drawBloodPressureLane(canvas, bloodPressureLaneRect, xMin, xMax);
        drawPulseLane(canvas, pulseLaneRect, xMin, xMax);

        float xAxisBaseline = height - dp(6f);
        float plotLeft = laneLeft + dp(43f);
        float plotRight = laneRight - dp(10f);
        textPaint.setTextSize(sp(10f));
        textPaint.setColor(COLOR_SECONDARY);
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(DateRanges.formatTime(xMin), plotLeft, xAxisBaseline, textPaint);
        if (xMin != xMax) {
            textPaint.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(DateRanges.formatTime(xMax), plotRight, xAxisBaseline, textPaint);
            textPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText(DateRanges.formatTime(xMin + (xMax - xMin) / 2L),
                    (plotLeft + plotRight) / 2f, xAxisBaseline, textPaint);
        }
    }

    private void drawTemperatureLane(Canvas canvas, RectF lane, long xMin, long xMax) {
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (Measurement m : measurements) {
            if (m.isTemp1Lead() && isTempValue(m.getTemp1())) {
                min = Math.min(min, m.getTemp1());
                max = Math.max(max, m.getTemp1());
            }
            if (m.isTemp2Lead() && isTempValue(m.getTemp2())) {
                min = Math.min(min, m.getTemp2());
                max = Math.max(max, m.getTemp2());
            }
        }
        RectF plot = prepareLane(canvas, lane, "体温  °C");
        if (plot == null) return;
        float right = drawLegend(canvas, lane.right - dp(10f), lane.top + dp(15f), "T2", COLOR_T2);
        drawLegend(canvas, right, lane.top + dp(15f), "T1", COLOR_T1);
        if (min == Float.MAX_VALUE) {
            drawNoLaneData(canvas, plot, "无有效体温数据");
            return;
        }
        float pad = Math.max(0.3f, (max - min) * 0.15f);
        float low = min - pad;
        float high = max + pad;
        drawYLabels(canvas, plot, formatTemperature(high), formatTemperature(low));
        drawTemperatureSeries(canvas, plot, xMin, xMax, low, high, 1, COLOR_T1);
        drawTemperatureSeries(canvas, plot, xMin, xMax, low, high, 2, COLOR_T2);
    }

    private void drawBloodPressureLane(Canvas canvas, RectF lane, long xMin, long xMax) {
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (Measurement m : measurements) {
            if (!m.hasNibp() || m.getSys() <= 0 || m.getDia() <= 0) continue;
            min = Math.min(min, Math.min(m.getSys(), m.getDia()));
            max = Math.max(max, Math.max(m.getSys(), m.getDia()));
        }
        RectF plot = prepareLane(canvas, lane, "血压  mmHg");
        if (plot == null) return;
        float right = drawLegend(canvas, lane.right - dp(10f), lane.top + dp(15f), "舒张压", COLOR_DIA);
        drawLegend(canvas, right, lane.top + dp(15f), "收缩压", COLOR_SYS);
        if (min == Integer.MAX_VALUE) {
            drawNoLaneData(canvas, plot, "无有效血压数据");
            return;
        }
        float pad = Math.max(8f, (max - min) * 0.15f);
        float low = min - pad;
        float high = max + pad;
        drawYLabels(canvas, plot, String.format(Locale.US, "%.0f", high),
                String.format(Locale.US, "%.0f", low));
        drawBloodPressureSeries(canvas, plot, xMin, xMax, low, high, true, COLOR_SYS);
        drawBloodPressureSeries(canvas, plot, xMin, xMax, low, high, false, COLOR_DIA);
    }

    private void drawPulseLane(Canvas canvas, RectF lane, long xMin, long xMax) {
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (Measurement m : measurements) {
            if (!m.hasNibp() || m.getPulseRate() <= 0) continue;
            min = Math.min(min, m.getPulseRate());
            max = Math.max(max, m.getPulseRate());
        }
        RectF plot = prepareLane(canvas, lane, "脉率  次/分");
        if (plot == null) return;
        drawLegend(canvas, lane.right - dp(10f), lane.top + dp(15f), "脉率", COLOR_PULSE);
        if (min == Integer.MAX_VALUE) {
            drawNoLaneData(canvas, plot, "无有效脉率数据");
            return;
        }
        float pad = Math.max(6f, (max - min) * 0.2f);
        float low = Math.max(0f, min - pad);
        float high = max + pad;
        drawYLabels(canvas, plot, String.format(Locale.US, "%.0f", high),
                String.format(Locale.US, "%.0f", low));
        drawPulseSeries(canvas, plot, xMin, xMax, low, high);
    }

    /**
     * Draws the lane background, title and grid. Returns the plot rectangle,
     * or null when the view is too short to draw anything meaningful.
     */
    private RectF prepareLane(Canvas canvas, RectF lane, String title) {
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(COLOR_LANE);
        canvas.drawRoundRect(lane, dp(8f), dp(8f), fillPaint);
        strokePaint.setStrokeWidth(dp(1f));
        strokePaint.setColor(COLOR_BORDER);
        canvas.drawRoundRect(lane, dp(8f), dp(8f), strokePaint);
        float plotLeft = lane.left + dp(43f);
        float plotRight = lane.right - dp(10f);
        float plotTop = lane.top + dp(24f);
        float plotBottom = lane.bottom - dp(6f);
        if (plotRight <= plotLeft || plotBottom <= plotTop) return null;
        RectF plot = new RectF(plotLeft, plotTop, plotRight, plotBottom);
        strokePaint.setStrokeWidth(dp(1f));
        strokePaint.setColor(COLOR_GRID);
        for (int i = 1; i <= 2; i++) {
            float y = plot.top + plot.height() * i / 3f;
            canvas.drawLine(plot.left, y, plot.right, y, strokePaint);
        }
        for (int i = 1; i <= 2; i++) {
            float x = plot.left + plot.width() * i / 3f;
            canvas.drawLine(x, plot.top, x, plot.bottom, strokePaint);
        }
        textPaint.setColor(COLOR_TEXT);
        textPaint.setTextSize(sp(11f));
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif",
                android.graphics.Typeface.BOLD));
        textPaint.setTextAlign(Paint.Align.LEFT);
        canvas.drawText(title, plot.left + dp(3f), lane.top + dp(15f), textPaint);
        return plot;
    }

    private float drawLegend(Canvas canvas, float right, float baseline, String label, int color) {
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif",
                android.graphics.Typeface.NORMAL));
        textPaint.setTextSize(sp(10f));
        textPaint.setColor(COLOR_SECONDARY);
        textPaint.setTextAlign(Paint.Align.LEFT);
        float textWidth = textPaint.measureText(label);
        float textX = right - textWidth;
        canvas.drawText(label, textX, baseline, textPaint);
        float lineEnd = textX - dp(5f);
        float lineStart = lineEnd - dp(13f);
        strokePaint.setStrokeWidth(dp(2f));
        strokePaint.setColor(color);
        canvas.drawLine(lineStart, baseline - dp(4f), lineEnd, baseline - dp(4f), strokePaint);
        return lineStart - dp(9f);
    }

    private void drawYLabels(Canvas canvas, RectF plot, String topValue, String bottomValue) {
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif",
                android.graphics.Typeface.NORMAL));
        textPaint.setTextSize(sp(9f));
        textPaint.setColor(COLOR_SECONDARY);
        textPaint.setTextAlign(Paint.Align.RIGHT);
        float x = plot.left - dp(5f);
        canvas.drawText(topValue, x, plot.top + dp(8f), textPaint);
        canvas.drawText(bottomValue, x, plot.bottom + dp(2f), textPaint);
    }

    private void drawNoLaneData(Canvas canvas, RectF plot, String text) {
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif",
                android.graphics.Typeface.NORMAL));
        textPaint.setTextSize(sp(11f));
        textPaint.setColor(COLOR_SECONDARY);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(text, plot.centerX(), plot.centerY() + dp(4f), textPaint);
    }

    private void drawTemperatureSeries(Canvas canvas, RectF plot, long xMin, long xMax,
                                       float low, float high, int channel, int color) {
        Path path = new Path();
        int points = 0;
        float lastX = 0f;
        float lastY = 0f;
        for (Measurement m : measurements) {
            float value;
            if (channel == 1) {
                if (!m.isTemp1Lead() || !isTempValue(m.getTemp1())) continue;
                value = m.getTemp1();
            } else {
                if (!m.isTemp2Lead() || !isTempValue(m.getTemp2())) continue;
                value = m.getTemp2();
            }
            float x = xFor(m.getMeasuredAt(), xMin, xMax, plot);
            float y = yFor(value, low, high, plot);
            if (points == 0) path.moveTo(x, y); else path.lineTo(x, y);
            lastX = x;
            lastY = y;
            points++;
        }
        if (points == 0) return;
        strokePaint.setStrokeWidth(dp(2f));
        strokePaint.setColor(color);
        if (points == 1) {
            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setColor(color);
            canvas.drawCircle(lastX, lastY, dp(3.5f), fillPaint);
        } else {
            canvas.drawPath(path, strokePaint);
        }
    }

    private void drawBloodPressureSeries(Canvas canvas, RectF plot, long xMin, long xMax,
                                         float low, float high, boolean systolic, int color) {
        Path path = new Path();
        int points = 0;
        float lastX = 0f;
        float lastY = 0f;
        for (Measurement m : measurements) {
            if (!m.hasNibp() || m.getSys() <= 0 || m.getDia() <= 0) continue;
            float value = systolic ? m.getSys() : m.getDia();
            float x = xFor(m.getMeasuredAt(), xMin, xMax, plot);
            float y = yFor(value, low, high, plot);
            if (points == 0) path.moveTo(x, y); else path.lineTo(x, y);
            lastX = x;
            lastY = y;
            points++;
        }
        if (points == 0) return;
        strokePaint.setStrokeWidth(dp(2f));
        strokePaint.setColor(color);
        if (points == 1) {
            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setColor(color);
            canvas.drawCircle(lastX, lastY, dp(3.5f), fillPaint);
        } else {
            canvas.drawPath(path, strokePaint);
        }
    }

    private void drawPulseSeries(Canvas canvas, RectF plot, long xMin, long xMax,
                                 float low, float high) {
        Path path = new Path();
        int points = 0;
        float lastX = 0f;
        float lastY = 0f;
        for (Measurement m : measurements) {
            if (!m.hasNibp() || m.getPulseRate() <= 0) continue;
            float x = xFor(m.getMeasuredAt(), xMin, xMax, plot);
            float y = yFor(m.getPulseRate(), low, high, plot);
            if (points == 0) path.moveTo(x, y); else path.lineTo(x, y);
            lastX = x;
            lastY = y;
            points++;
        }
        if (points == 0) return;
        strokePaint.setStrokeWidth(dp(2f));
        strokePaint.setColor(COLOR_PULSE);
        if (points == 1) {
            fillPaint.setStyle(Paint.Style.FILL);
            fillPaint.setColor(COLOR_PULSE);
            canvas.drawCircle(lastX, lastY, dp(3.5f), fillPaint);
        } else {
            canvas.drawPath(path, strokePaint);
        }
    }

    private void drawEmpty(Canvas canvas, int width, int height, String text) {
        textPaint.setTypeface(android.graphics.Typeface.create("sans-serif",
                android.graphics.Typeface.NORMAL));
        textPaint.setTextSize(sp(15f));
        textPaint.setColor(COLOR_SECONDARY);
        textPaint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(text, width / 2f, height / 2f, textPaint);
    }

    private static boolean isTempValue(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value) && value > 0f && value < 500f;
    }

    private static String formatTemperature(float value) {
        return String.format(Locale.US, "%.1f", value);
    }

    private static float xFor(long time, long xMin, long xMax, RectF plot) {
        if (xMax <= xMin) return plot.centerX();
        float fraction = (float) ((double) (time - xMin) / (double) (xMax - xMin));
        fraction = Math.max(0f, Math.min(1f, fraction));
        return plot.left + plot.width() * fraction;
    }

    private static float yFor(float value, float low, float high, RectF plot) {
        float fraction = (value - low) / (high - low);
        fraction = Math.max(0f, Math.min(1f, fraction));
        return plot.bottom - plot.height() * fraction;
    }

    private float dp(float value) {
        return value * density;
    }

    private float sp(float value) {
        return value * scaledDensity;
    }
}
