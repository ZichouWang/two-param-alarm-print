package com.leyutek.nibpmonitor.history;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;

import com.leyutek.nibpmonitor.R;
import com.leyutek.nibpmonitor.data.DayReviewData;
import com.leyutek.nibpmonitor.data.HealthRepository;
import com.leyutek.nibpmonitor.resource.AppLogger;
import com.leyutek.nibpmonitor.report.ReportLauncher;
import com.leyutek.nibpmonitor.util.DateRanges;

import java.util.Calendar;

/**
 * History overview: reverse chronological, grouped by local day, with an
 * optional single-day filter. All queries run through HealthRepository.
 */
public class HistoryListActivity extends Activity {
    private static final String STATE_FILTER_DAY = "filter_day";
    private static final long ALL_DAYS = -1L;

    private HealthRepository repository;
    private AppLogger logger;
    private HistoryAdapter adapter;
    private ListView listView;
    private TextView filterLabel;
    private TextView stateView;
    private ProgressBar progress;
    private Button allButton;
    private long filterDay = ALL_DAYS;
    private int loadGeneration;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history_list);
        repository = HealthRepository.getInstance(getApplicationContext());
        logger = AppLogger.getInstance(getApplicationContext());
        if (savedInstanceState != null) {
            filterDay = savedInstanceState.getLong(STATE_FILTER_DAY, ALL_DAYS);
        }

        listView = (ListView) findViewById(R.id.list_history);
        filterLabel = (TextView) findViewById(R.id.tv_history_filter);
        stateView = (TextView) findViewById(R.id.tv_history_state);
        progress = (ProgressBar) findViewById(R.id.progress_history);
        allButton = (Button) findViewById(R.id.btn_history_all);
        adapter = new HistoryAdapter(this);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                HistoryAdapter.Row row = adapter.getItem(position);
                if (row.type == HistoryAdapter.TYPE_RECORD) {
                    startActivity(RecordDetailActivity.createIntent(
                            HistoryListActivity.this, row.measurement.getId()));
                }
            }
        });
        stateView.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadData(); }
        });
        findViewById(R.id.btn_history_back).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btn_history_pick_date).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showDatePicker(); }
        });
        allButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                filterDay = ALL_DAYS;
                updateFilterLabel();
                loadData();
            }
        });
        findViewById(R.id.btn_history_trend).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openTrend(); }
        });
        findViewById(R.id.btn_history_report).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                long initialDay = filterDay != ALL_DAYS
                        ? filterDay
                        : (adapter.getLatestDayStart() > 0L
                        ? adapter.getLatestDayStart()
                        : DateRanges.startOfDay(System.currentTimeMillis()));
                ReportLauncher.chooseDateAndPreview(HistoryListActivity.this, initialDay);
            }
        });
        updateFilterLabel();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_FILTER_DAY, filterDay);
    }

    private void updateFilterLabel() {
        if (filterDay == ALL_DAYS) {
            filterLabel.setText("全部记录");
            allButton.setVisibility(View.GONE);
        } else {
            filterLabel.setText("筛选日期：" + DateRanges.formatDay(filterDay));
            allButton.setVisibility(View.VISIBLE);
        }
    }

    private void loadData() {
        final int generation = ++loadGeneration;
        progress.setVisibility(View.VISIBLE);
        listView.setVisibility(View.GONE);
        stateView.setVisibility(View.VISIBLE);
        stateView.setText("正在加载…");
        HealthRepository.Callback<DayReviewData> callback =
                new HealthRepository.Callback<DayReviewData>() {
                    @Override
                    public void onSuccess(DayReviewData value) {
                        if (generation != loadGeneration || isFinishing()) return;
                        render(value);
                    }

                    @Override
                    public void onError(Throwable error) {
                        if (generation != loadGeneration || isFinishing()) return;
                        logger.error("History", "load measurement history failed", error);
                        progress.setVisibility(View.GONE);
                        listView.setVisibility(View.GONE);
                        stateView.setVisibility(View.VISIBLE);
                        stateView.setText("历史记录加载失败：" + describe(error)
                                + "\n\n点击此处重试。");
                    }
                };
        if (filterDay == ALL_DAYS) {
            repository.loadAllReview(callback);
        } else {
            repository.loadDayReview(filterDay, callback);
        }
    }

    private void render(DayReviewData data) {
        adapter.setData(data);
        progress.setVisibility(View.GONE);
        if (adapter.getCount() == 0) {
            listView.setVisibility(View.GONE);
            stateView.setVisibility(View.VISIBLE);
            stateView.setText(filterDay == ALL_DAYS
                    ? "暂无测量记录。\n完成一次血压测量后，可在这里按日回顾。"
                    : "所选日期没有测量记录。\n可以选择其他日期，或切换为全部记录。");
        } else {
            stateView.setVisibility(View.GONE);
            listView.setVisibility(View.VISIBLE);
        }
    }

    private void showDatePicker() {
        Calendar initial = Calendar.getInstance();
        initial.setTimeInMillis(filterDay == ALL_DAYS
                ? System.currentTimeMillis() : filterDay);
        DatePickerDialog dialog = new DatePickerDialog(this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(android.widget.DatePicker view, int year,
                                          int monthOfYear, int dayOfMonth) {
                        filterDay = DateRanges.fromPickerDate(year, monthOfYear, dayOfMonth);
                        updateFilterLabel();
                        loadData();
                    }
                },
                initial.get(Calendar.YEAR), initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH));
        dialog.setTitle("选择筛选日期");
        dialog.show();
    }

    private void openTrend() {
        long day;
        if (filterDay != ALL_DAYS) {
            day = filterDay;
        } else if (adapter.getLatestDayStart() > 0L) {
            day = adapter.getLatestDayStart();
        } else {
            day = DateRanges.startOfDay(System.currentTimeMillis());
        }
        startActivity(TrendActivity.createIntent(this, day));
    }

    private static String describe(Throwable error) {
        if (error == null) return "未知错误";
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }
}
