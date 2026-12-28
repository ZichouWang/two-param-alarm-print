package com.leyutek.nibpmonitor.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Local-time calendar helpers. The project supports API 24, so date handling
 * deliberately uses Calendar/SimpleDateFormat rather than java.time.
 */
public final class DateRanges {
    private DateRanges() {
    }

    /** Returns local midnight for the day containing {@code millis}. */
    public static long startOfDay(long millis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(millis);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    /** Returns the exclusive upper bound of the local day containing {@code millis}. */
    public static long endExclusive(long millis) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(startOfDay(millis));
        calendar.add(Calendar.DATE, 1);
        return calendar.getTimeInMillis();
    }

    /** Adds a number of local calendar days, keeping the local midnight boundary. */
    public static long addDays(long dayMillis, int days) {
        Calendar calendar = Calendar.getInstance();
        calendar.setTimeInMillis(startOfDay(dayMillis));
        calendar.add(Calendar.DATE, days);
        return calendar.getTimeInMillis();
    }

    /** Converts a DatePicker selection (month is zero-based) into local midnight. */
    public static long fromPickerDate(int year, int monthZeroBased, int dayOfMonth) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, monthZeroBased, dayOfMonth);
        return startOfDay(calendar.getTimeInMillis());
    }

    public static String formatDay(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date(millis));
    }

    public static String formatDateTime(long millis) {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date(millis));
    }

    public static String formatTime(long millis) {
        return new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(millis));
    }
}
