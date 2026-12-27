package com.leyutek.nibpmonitor.report;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Pure-Java report file helpers. They never overwrite an existing final file:
 * same-day exports get _2, _3, ... suffixes. These helpers are JVM-testable.
 */
public final class ReportFileStore {
    private ReportFileStore() {
    }

    /** Returns the first non-existing {@code base.pdf}, {@code base_2.pdf}, ... */
    public static File nextAvailableFile(File directory, String baseName) {
        validateDirectory(directory);
        validateBaseName(baseName);
        for (int attempt = 1; attempt <= 10000; attempt++) {
            File candidate = new File(directory,
                    baseName + (attempt == 1 ? "" : "_" + attempt) + ".pdf");
            if (!candidate.exists()) return candidate;
        }
        throw new IllegalStateException("无法为报告分配唯一文件名");
    }

    /**
     * Copies {@code source} to a newly created unique final file and fsyncs
     * it. A partial target is deleted on failure so no half PDF is left behind.
     */
    public static File copyToUnique(File source, File directory, String baseName) throws IOException {
        validateDirectory(directory);
        validateBaseName(baseName);
        if (source == null || !source.isFile()) {
            throw new IOException("报告源文件不存在");
        }
        File target = null;
        for (int attempt = 1; attempt <= 10000; attempt++) {
            File candidate = new File(directory,
                    baseName + (attempt == 1 ? "" : "_" + attempt) + ".pdf");
            if (candidate.createNewFile()) {
                target = candidate;
                break;
            }
        }
        if (target == null) throw new IOException("无法为导出的报告创建唯一文件");
        boolean success = false;
        try {
            FileInputStream in = new FileInputStream(source);
            try {
                FileOutputStream out = new FileOutputStream(target);
                try {
                    byte[] buffer = new byte[8192];
                    int count;
                    while ((count = in.read(buffer)) > 0) {
                        out.write(buffer, 0, count);
                    }
                    out.flush();
                    out.getFD().sync();
                } finally {
                    out.close();
                }
            } finally {
                in.close();
            }
            success = true;
            return target;
        } finally {
            if (!success && target.exists()) {
                // Best effort only: the original copy failure is still thrown.
                target.delete();
            }
        }
    }

    /** Deletes stale preview PDFs; final report_*.pdf files are never touched. */
    public static int deleteOldPreviews(File reportsDir, long maxAgeMillis, long nowMillis) {
        if (reportsDir == null || !reportsDir.isDirectory()) return 0;
        File[] files = reportsDir.listFiles();
        if (files == null) return 0;
        int deleted = 0;
        for (File file : files) {
            if (!file.isFile()) continue;
            String name = file.getName();
            if (!name.startsWith(ReportFileNames.PREVIEW_PREFIX) || !name.endsWith(".pdf")) {
                continue;
            }
            if (nowMillis - file.lastModified() > maxAgeMillis && file.delete()) deleted++;
        }
        return deleted;
    }

    private static void validateDirectory(File directory) {
        if (directory == null || !directory.isDirectory()) {
            throw new IllegalArgumentException("reports directory is not available");
        }
    }

    private static void validateBaseName(String baseName) {
        if (baseName == null || baseName.length() == 0
                || baseName.indexOf('/') >= 0 || baseName.indexOf('\\') >= 0
                || baseName.contains("..")) {
            throw new IllegalArgumentException("invalid report base name");
        }
    }
}
