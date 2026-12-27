package com.leyutek.nibpmonitor.report;

import android.app.Activity;
import android.app.DatePickerDialog;

import com.leyutek.nibpmonitor.util.DateRanges;

import java.util.Calendar;

/** Shared date-picker entry: select date -> assemble -> preview -> export/print. */
public final class ReportLauncher {
    private ReportLauncher() {
    }

    public static void chooseDateAndPreview(final Activity activity, long initialDayMillis) {
        if (activity == null) throw new IllegalArgumentException("activity == null");
        long initialDay = DateRanges.startOfDay(initialDayMillis > 0L
                ? initialDayMillis : System.currentTimeMillis());
        Calendar initial = Calendar.getInstance();
        initial.setTimeInMillis(initialDay);
        DatePickerDialog dialog = new DatePickerDialog(activity,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(android.widget.DatePicker view, int year,
                                          int monthOfYear, int dayOfMonth) {
                        openPreview(activity,
                                DateRanges.fromPickerDate(year, monthOfYear, dayOfMonth));
                    }
                },
                initial.get(Calendar.YEAR), initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH));
        dialog.setTitle("选择日报日期");
        dialog.show();
    }

    public static void openPreview(Activity activity, long dayStartMillis) {
        if (activity == null) throw new IllegalArgumentException("activity == null");
        activity.startActivity(ReportPreviewActivity.createIntent(activity, dayStartMillis));
    }
}
