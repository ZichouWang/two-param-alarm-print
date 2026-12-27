package com.leyutek.nibpmonitor.report;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Filesystem boundary for PDF generation. Renders to a unique .part file,
 * fsyncs, then renames; the destination must not already exist, so an export
 * can never silently overwrite an earlier report. Temporary output is removed
 * if rendering or finalisation fails.
 */
public final class ReportPdfGenerator {
    private ReportPdfGenerator() {
    }

    public static void write(ReportData data, File target) throws IOException {
        if (data == null) throw new IllegalArgumentException("data == null");
        if (target == null) throw new IllegalArgumentException("target == null");
        File parent = target.getParentFile();
        if (parent == null || !parent.isDirectory()) {
            throw new IOException("报告目录不存在: " + parent);
        }
        if (target.exists()) {
            throw new IOException("报告目标文件已存在，拒绝覆盖: " + target.getName());
        }
        File part = File.createTempFile("nibp-report-", ".part", parent);
        boolean moved = false;
        try {
            FileOutputStream out = new FileOutputStream(part);
            try {
                ReportPdfRenderer.write(data, out);
                out.flush();
                out.getFD().sync();
            } finally {
                out.close();
            }
            if (target.exists()) {
                throw new IOException("报告目标文件在生成期间出现，拒绝覆盖: " + target.getName());
            }
            moved = part.renameTo(target);
            if (!moved) throw new IOException("无法完成报告文件写入: " + target.getName());
            part = null;
        } finally {
            if (!moved && part != null && part.exists() && !part.delete()) {
                // The original render/write exception remains the one reported;
                // a leftover .part file is harmless and never named report_*.pdf.
            }
            if (moved && part != null && part.exists()) {
                part.delete();
            }
        }
    }
}
