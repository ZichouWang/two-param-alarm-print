package com.leyutek.nibpmonitor.report;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import android.support.test.InstrumentationRegistry;
import android.support.test.runner.AndroidJUnit4;

import com.leyutek.nibpmonitor.config.ConfigDefaults;
import com.leyutek.nibpmonitor.data.AlarmRecord;
import com.leyutek.nibpmonitor.data.Measurement;
import com.leyutek.nibpmonitor.data.WaveformSummary;
import com.leyutek.nibpmonitor.util.DateRanges;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Real Android rendering smoke test: builds a multi-page report, writes it
 * through PdfDocument, then opens the file with PdfRenderer and renders a page.
 * Pure pagination rules themselves are covered by JVM ReportPaginationTest.
 */
@RunWith(AndroidJUnit4.class)
public class ReportPdfInstrumentedTest {
    @Test
    public void generatedMultiPagePdfCanBeOpenedAndRenderedByPdfRenderer() throws Exception {
        Context context = InstrumentationRegistry.getTargetContext();
        long day = DateRanges.fromPickerDate(2026, 11, 27);
        List<Measurement> measurements = new ArrayList<Measurement>();
        for (int i = 0; i < 35; i++) {
            measurements.add(Measurement.builder()
                    .id(i + 1L)
                    .patientId(i % 2 == 0 ? "P-TEST" : null)
                    .measuredAt(day + 8L * 3600_000L + i * 10L * 60_000L)
                    .createdAt(day + 8L * 3600_000L + i * 10L * 60_000L + 1L)
                    .temp1(36.4f + (i % 4) * 0.1f).temp1Lead(true)
                    .temp2(36.3f + (i % 3) * 0.1f).temp2Lead(i % 5 != 0)
                    .sys(126 + (i % 8) * 4).dia(82 + (i % 5) * 2)
                    .map(97 + (i % 8)).pulseRate(66 + (i % 7))
                    .hasNibp(i % 6 != 0).build());
        }
        ReportAssemblyResult result = new DailyReportAssembler().assemble(
                new DailyReportInput(day, measurements, Collections.<AlarmRecord>emptyList(),
                        Collections.<WaveformSummary>emptyList(), ConfigDefaults.create(),
                        System.currentTimeMillis()));
        assertTrue(result.isSuccess());
        ReportData report = result.getReport();
        int expectedPages = ReportPagination.plan(report.getMeasurements().size(),
                report.getAlarms().size(), ReportPagination.a4Layout()).getTotalPages();
        assertTrue("fixture must exercise multi-page pagination", expectedPages > 1);

        File out = new File(context.getCacheDir(), "instrumented_report_" + System.nanoTime() + ".pdf");
        ParcelFileDescriptor descriptor = null;
        PdfRenderer renderer = null;
        PdfRenderer.Page page = null;
        Bitmap bitmap = null;
        try {
            ReportPdfGenerator.write(report, out);
            assertTrue(out.isFile());
            assertTrue(out.length() > 2000L);
            descriptor = ParcelFileDescriptor.open(out, ParcelFileDescriptor.MODE_READ_ONLY);
            renderer = new PdfRenderer(descriptor);
            assertEquals(expectedPages, renderer.getPageCount());
            page = renderer.openPage(0);
            bitmap = Bitmap.createBitmap(page.getWidth(), page.getHeight(), Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(Color.WHITE);
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            boolean hasInk = false;
            for (int y = 0; y < bitmap.getHeight() && !hasInk; y += 3) {
                for (int x = 0; x < bitmap.getWidth(); x += 3) {
                    if (bitmap.getPixel(x, y) != Color.WHITE) {
                        hasInk = true;
                        break;
                    }
                }
            }
            assertTrue("rendered first page should contain report pixels", hasInk);
        } finally {
            if (page != null) page.close();
            if (renderer != null) renderer.close();
            if (descriptor != null) descriptor.close();
            if (bitmap != null && !bitmap.isRecycled()) bitmap.recycle();
            //noinspection ResultOfMethodCallIgnored
            out.delete();
        }
    }
}
