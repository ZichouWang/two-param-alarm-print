package com.leyutek.nibpmonitor.resource;

import android.content.Context;

import java.io.File;

/**
 * All application-private directories come from this class. They live under
 * Context.getFilesDir()'s files/ directory, never on external storage, so the
 * app-private paths do not need a runtime storage permission.
 */
public final class AppDirs {
    public static final String REPORTS = "reports";
    public static final String LOGS = "logs";
    public static final String IMAGES = "images";
    public static final String LOG_FILE_NAME = "app.log";

    private final File filesDir;

    public AppDirs(File filesDir) {
        if (filesDir == null) throw new IllegalArgumentException("filesDir == null");
        this.filesDir = filesDir;
    }

    public static AppDirs from(Context context) {
        Context app = context.getApplicationContext();
        if (app == null) app = context;
        return new AppDirs(app.getFilesDir());
    }

    public File getReportsDir() { return new File(filesDir, REPORTS); }
    public File getLogsDir() { return new File(filesDir, LOGS); }
    public File getImagesDir() { return new File(filesDir, IMAGES); }
    public File getLogFile() { return new File(getLogsDir(), LOG_FILE_NAME); }

    /** Creates all managed directories. Returns false if a path cannot be made usable. */
    public boolean ensureBaseDirs() {
        return ensureDirectory(getReportsDir())
                && ensureDirectory(getLogsDir())
                && ensureDirectory(getImagesDir());
    }

    public static boolean ensureDirectory(File directory) {
        if (directory == null) return false;
        if (directory.isDirectory()) return true;
        if (directory.exists()) return false;
        return directory.mkdirs() || directory.isDirectory();
    }
}
