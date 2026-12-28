package com.leyutek.nibpmonitor.report;

/** Explicit outcome of report assembly: a report, no data, or invalid input. */
public final class ReportAssemblyResult {
    public enum Status {
        SUCCESS,
        NO_DATA,
        INVALID_INPUT
    }

    private final Status status;
    private final ReportData report;
    private final String message;

    private ReportAssemblyResult(Status status, ReportData report, String message) {
        this.status = status;
        this.report = report;
        this.message = message;
    }

    public static ReportAssemblyResult success(ReportData report) {
        if (report == null) throw new IllegalArgumentException("report == null");
        return new ReportAssemblyResult(Status.SUCCESS, report, null);
    }

    public static ReportAssemblyResult noData(String message) {
        return new ReportAssemblyResult(Status.NO_DATA, null, message);
    }

    public static ReportAssemblyResult invalidInput(String message) {
        return new ReportAssemblyResult(Status.INVALID_INPUT, null, message);
    }

    public Status getStatus() { return status; }
    public boolean isSuccess() { return status == Status.SUCCESS; }
    public ReportData getReport() { return report; }
    public String getMessage() { return message; }
}
