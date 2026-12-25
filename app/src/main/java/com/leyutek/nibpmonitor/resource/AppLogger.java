package com.leyutek.nibpmonitor.resource;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Minimal, thread-safe file logger for the demo. Logging must never crash the
 * app: write failures are recorded in getLastError() while the caller continues.
 */
public final class AppLogger {
    private static final long DEFAULT_MAX_BYTES = 256 * 1024;
    private static volatile AppLogger instance;

    private final File logFile;
    private final long maxBytes;
    private String lastError;

    public AppLogger(File logFile, long maxBytes) {
        this.logFile = logFile;
        this.maxBytes = maxBytes;
    }

    public static AppLogger getInstance(Context context) {
        if (instance == null) {
            synchronized (AppLogger.class) {
                if (instance == null) {
                    AppDirs dirs = AppDirs.from(context);
                    dirs.ensureBaseDirs();
                    instance = new AppLogger(dirs.getLogFile(), DEFAULT_MAX_BYTES);
                }
            }
        }
        return instance;
    }

    public File getLogFile() { return logFile; }
    public synchronized String getLastError() { return lastError; }

    public void info(String tag, String message) { append("I", tag, message, null); }
    public void warn(String tag, String message) { append("W", tag, message, null); }
    public void error(String tag, String message, Throwable throwable) { append("E", tag, message, throwable); }

    private synchronized void append(String level, String tag, String message, Throwable throwable) {
        try {
            if (logFile == null) throw new IOException("logFile == null");
            File parent = logFile.getParentFile();
            if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
                throw new IOException("Cannot create log directory: " + parent);
            }
            rotateIfNeeded();
            String line = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US).format(new Date())
                    + " " + level + "/" + tag + ": " + message + "\n";
            FileOutputStream out = new FileOutputStream(logFile, true);
            try {
                out.write(line.getBytes("UTF-8"));
                if (throwable != null) {
                    out.write(("    " + throwable.toString() + "\n").getBytes("UTF-8"));
                }
                out.getFD().sync();
            } finally {
                out.close();
            }
            lastError = null;
        } catch (Exception e) {
            lastError = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
    }

    private void rotateIfNeeded() throws IOException {
        if (maxBytes <= 0 || !logFile.isFile() || logFile.length() <= maxBytes) return;
        File old = new File(logFile.getParentFile(), logFile.getName() + ".1");
        if (old.exists() && !old.delete()) throw new IOException("Cannot remove old log");
        if (!logFile.renameTo(old)) throw new IOException("Cannot rotate log");
    }

    /** Returns the last maxLines lines for the diagnostic screen, or a short error message. */
    public synchronized String readRecent(int maxLines) {
        if (logFile == null || !logFile.isFile()) return "（暂无日志）";
        try {
            String[] ring = new String[Math.max(1, maxLines)];
            int count = 0;
            BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(logFile), "UTF-8"));
            try {
                String line;
                while ((line = reader.readLine()) != null) {
                    ring[count % ring.length] = line;
                    count++;
                }
            } finally {
                reader.close();
            }
            if (count == 0) return "（暂无日志）";
            StringBuilder sb = new StringBuilder();
            int start = count < ring.length ? 0 : count % ring.length;
            int n = Math.min(count, ring.length);
            for (int i = 0; i < n; i++) {
                if (i > 0) sb.append('\n');
                sb.append(ring[(start + i) % ring.length]);
            }
            return sb.toString();
        } catch (IOException e) {
            return "（日志读取失败: " + e.getMessage() + "）";
        }
    }
}
