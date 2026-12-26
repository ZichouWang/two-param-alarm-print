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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;

/**
 * Minimal thread-safe file logger for the demo. Logging must never crash the
 * app: write failures are recorded in getLastError() while the caller continues.
 *
 * <p>The singleton used by UI code writes on a single daemon background thread,
 * so opening/saving a page never waits for the file system. Direct construction
 * (used by JVM tests) is synchronous for deterministic assertions. There is no
 * per-line fsync; content is flushed when the stream closes.
 */
public final class AppLogger {
    private static final long DEFAULT_MAX_BYTES = 256 * 1024;
    private static volatile AppLogger instance;

    private final File logFile;
    private final long maxBytes;
    private final ExecutorService writer;
    private final Object pendingLock = new Object();
    private int pending;
    private volatile String lastError;

    public AppLogger(File logFile, long maxBytes) {
        this(logFile, maxBytes, false);
    }

    AppLogger(File logFile, long maxBytes, boolean async) {
        this.logFile = logFile;
        this.maxBytes = maxBytes;
        if (async) {
            writer = Executors.newSingleThreadExecutor(new ThreadFactory() {
                @Override public Thread newThread(Runnable runnable) {
                    Thread thread = new Thread(runnable, "nibp-logger");
                    thread.setDaemon(true);
                    return thread;
                }
            });
        } else {
            writer = null;
        }
    }

    public static AppLogger getInstance(Context context) {
        if (instance == null) {
            synchronized (AppLogger.class) {
                if (instance == null) {
                    AppDirs dirs = AppDirs.from(context);
                    dirs.ensureBaseDirs();
                    instance = new AppLogger(dirs.getLogFile(), DEFAULT_MAX_BYTES, true);
                }
            }
        }
        return instance;
    }

    public File getLogFile() { return logFile; }
    public String getLastError() { return lastError; }

    public void info(String tag, String message) { append("I", tag, message, null); }
    public void warn(String tag, String message) { append("W", tag, message, null); }
    public void error(String tag, String message, Throwable throwable) { append("E", tag, message, throwable); }

    private void append(final String level, final String tag, final String message,
                        final Throwable throwable) {
        if (writer == null) {
            synchronized (this) {
                appendNow(level, tag, message, throwable);
            }
            return;
        }
        synchronized (pendingLock) {
            pending++;
        }
        try {
            writer.execute(new Runnable() {
                @Override public void run() {
                    try {
                        synchronized (AppLogger.this) {
                            appendNow(level, tag, message, throwable);
                        }
                    } finally {
                        synchronized (pendingLock) {
                            pending--;
                            pendingLock.notifyAll();
                        }
                    }
                }
            });
        } catch (RejectedExecutionException e) {
            synchronized (pendingLock) {
                pending--;
            }
            lastError = "RejectedExecutionException: " + e.getMessage();
        }
    }

    private void appendNow(String level, String tag, String message, Throwable throwable) {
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
                out.flush();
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

    /** Wait up to two seconds for queued writes before reading the diagnostic tail. */
    private void awaitPending(long timeoutMs) {
        if (writer == null) return;
        long deadline = System.currentTimeMillis() + timeoutMs;
        synchronized (pendingLock) {
            while (pending > 0) {
                long remaining = deadline - System.currentTimeMillis();
                if (remaining <= 0) break;
                try {
                    pendingLock.wait(remaining);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }
    }

    /** Returns the last maxLines lines for the diagnostic screen, or a short error message. */
    public String readRecent(int maxLines) {
        awaitPending(2000);
        synchronized (this) {
            return readRecentNow(maxLines);
        }
    }

    private String readRecentNow(int maxLines) {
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
