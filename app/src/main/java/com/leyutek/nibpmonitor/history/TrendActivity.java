package com.leyutek.nibpmonitor.history;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.leyutek.nibpmonitor.R;
import com.leyutek.nibpmonitor.data.HealthRepository;
import com.leyutek.nibpmonitor.data.Measurement;
import com.leyutek.nibpmonitor.resource.AppLogger;
import com.leyutek.nibpmonitor.report.ReportLauncher;
import com.leyutek.nibpmonitor.util.DateRanges;

import java.util.Calendar;
import java.util.List;

/** Single-day trend screen; chart drawing is entirely in TrendChartView. */
public class TrendActivity extends Activity {
    private static final String EXTRA_DAY_START = "day_start_millis";
    private static final String STATE_DAY_START = "state_day_start";

    private HealthRepository repository;
    private AppLogger logger;
    private TrendChartView chartView;
    private TextView dateView;
    private TextView stateView;
    private View chartCard;
    private ProgressBar progress;
    private long dayStart;
    private int loadGeneration;

    public static Intent createIntent(Context context, long dayStartMillis) {
        Intent intent = new Intent(context, TrendActivity.class);
        intent.putExtra(EXTRA_DAY_START, DateRanges.startOfDay(dayStartMillis));
        return intent;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_trend);
        repository = HealthRepository.getInstance(getApplicationContext());
        logger = AppLogger.getInstance(getApplicationContext());
        long initial = getIntent().getLongExtra(EXTRA_DAY_START, System.currentTimeMillis());
        if (savedInstanceState != null) {
            initial = savedInstanceState.getLong(STATE_DAY_START, initial);
        }
        dayStart = DateRanges.startOfDay(initial);
        chartView = (TrendChartView) findViewById(R.id.trend_chart_view);
        dateView = (TextView) findViewById(R.id.tv_trend_date);
        stateView = (TextView) findViewById(R.id.tv_trend_state);
        chartCard = findViewById(R.id.layout_trend_chart_card);
        progress = (ProgressBar) findViewById(R.id.progress_trend);

        findViewById(R.id.btn_trend_back).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btn_trend_prev).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { changeDay(-1); }
        });
        findViewById(R.id.btn_trend_next).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { changeDay(1); }
        });
        findViewById(R.id.btn_trend_pick_date).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showDatePicker(); }
        });
        stateView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadDay(); }
        });
        findViewById(R.id.btn_trend_report).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ReportLauncher.openPreview(TrendActivity.this, dayStart);
            }
        });
        updateDateLabel();
        loadDay();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_DAY_START, dayStart);
    }

    private void changeDay(int delta) {
        dayStart = DateRanges.addDays(dayStart, delta);
        updateDateLabel();
        loadDay();
    }

    private void updateDateLabel() {
        dateView.setText(DateRanges.formatDay(dayStart));
    }

    private void loadDay() {
        final int generation = ++loadGeneration;
        progress.setVisibility(View.VISIBLE);
        stateView.setVisibility(View.VISIBLE);
        stateView.setText("正在加载…");
        chartCard.setVisibility(View.GONE);
        repository.queryMeasurementsByDay(dayStart,
                new HealthRepository.Callback<List<Measurement>>() {
                    @Override
                    public void onSuccess(List<Measurement> value) {
                        if (generation != loadGeneration || isFinishing()) return;
                        progress.setVisibility(View.GONE);
                        if (value == null || value.isEmpty()) {
                            chartCard.setVisibility(View.GONE);
                            stateView.setVisibility(View.VISIBLE);
                            stateView.setText("所选日期没有测量记录。\n可以选择其他日期，或先完成一次血压测量。");
                        } else {
                            chartView.setMeasurements(value);
                            chartCard.setVisibility(View.VISIBLE);
                            stateView.setVisibility(View.GONE);
                        }
                    }

                    @Override
                    public void onError(Throwable error) {
                        if (generation != loadGeneration || isFinishing()) return;
                        logger.error("Trend", "load trend data failed", error);
                        progress.setVisibility(View.GONE);
                        chartCard.setVisibility(View.GONE);
                        stateView.setVisibility(View.VISIBLE);
                        stateView.setText("趋势数据加载失败：" + describe(error)
                                + "\n\n点击此处重试。");
                    }
                });
    }

    private void showDatePicker() {
        Calendar initial = Calendar.getInstance();
        initial.setTimeInMillis(dayStart);
        DatePickerDialog dialog = new DatePickerDialog(this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(android.widget.DatePicker view, int year,
                                          int monthOfYear, int dayOfMonth) {
                        dayStart = DateRanges.fromPickerDate(year, monthOfYear, dayOfMonth);
                        updateDateLabel();
                        loadDay();
                    }
                },
                initial.get(Calendar.YEAR), initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH));
        dialog.setTitle("选择趋势日期");
        dialog.show();
    }

    private static String describe(Throwable error) {
        if (error == null) return "未知错误";
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }
}
