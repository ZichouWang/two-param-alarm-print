package com.leyutek.nibpmonitor.report;

import com.leyutek.nibpmonitor.util.DateRanges;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Deterministic report base names (without .pdf); uniqueness is added by file creation. */
public final class ReportFileNames {
    public static final String PREVIEW_PREFIX = "preview_report_";

    private ReportFileNames() {
    }

    /** Example: report_2026-12-27_150405 (same-day exports get _2, _3, ... suffixes). */
    public static String finalBase(long dayStartMillis, long nowMillis) {
        String date = DateRanges.formatDay(dayStartMillis);
        String time = new SimpleDateFormat("HHmmss", Locale.US).format(new Date(nowMillis));
        return "report_" + date + "_" + time;
    }

    /** Temporary preview file base kept inside the app-private reports directory. */
    public static String previewBase(long dayStartMillis, long nowMillis) {
        String date = DateRanges.formatDay(dayStartMillis);
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US)
                .format(new Date(nowMillis));
        return PREVIEW_PREFIX + date + "_" + stamp;
    }
}
