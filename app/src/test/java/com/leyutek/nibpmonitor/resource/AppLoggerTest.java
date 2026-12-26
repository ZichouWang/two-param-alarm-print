package com.leyutek.nibpmonitor.resource;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class AppLoggerTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void writesLevelTagAndMessageToFile() {
        File log = new File(temp.getRoot(), "logs/app.log");
        AppLogger logger = new AppLogger(log, 1024 * 10);
        logger.info("ConfigActivity", "saved");
        logger.warn("PermissionHelper", "denied");

        String text = logger.readRecent(10);
        assertTrue(text.contains("I/ConfigActivity: saved"));
        assertTrue(text.contains("W/PermissionHelper: denied"));
        assertNull(logger.getLastError());
        assertTrue(log.length() > 0);
    }

    @Test
    public void asyncLoggerWritesOnBackgroundThreadAndReadWaitsForIt() {
        File log = new File(temp.getRoot(), "async/app.log");
        AppLogger logger = new AppLogger(log, 1024 * 10, true);

        logger.info("Async", "queued line");

        assertTrue(logger.readRecent(10).contains("I/Async: queued line"));
        assertNull(logger.getLastError());
    }

    @Test
    public void writeFailureNeverThrowsAndIsRecorded() throws Exception {
        File logPathIsDirectory = new File(temp.getRoot(), "app.log");
        assertTrue(logPathIsDirectory.mkdirs());
        AppLogger logger = new AppLogger(logPathIsDirectory, 1024);

        logger.info("Test", "should not crash");

        assertNotNull(logger.getLastError());
    }

    @Test
    public void rotatesAfterConfiguredMaximum() throws Exception {
        File log = new File(temp.getRoot(), "app.log");
        AppLogger logger = new AppLogger(log, 50);
        logger.info("T", "1234567890123456789012345678901234567890");
        logger.info("T", "second line after rotation");

        assertFalse(logger.getLastError() != null);
        assertTrue(new File(temp.getRoot(), "app.log.1").isFile());
        assertTrue(logger.readRecent(5).contains("second line after rotation"));
    }

    @Test
    public void readRecentReturnsOnlyRequestedTailAndHandlesMissingFile() {
        File log = new File(temp.getRoot(), "app.log");
        AppLogger logger = new AppLogger(log, 1024);
        logger.info("T", "alpha");
        logger.info("T", "bravo");
        logger.info("T", "charlie");
        String tail = logger.readRecent(2);
        assertFalse(tail.contains("alpha"));
        assertTrue(tail.contains("bravo"));
        assertTrue(tail.contains("charlie"));

        AppLogger missing = new AppLogger(new File(temp.getRoot(), "missing/app.log"), 1024);
        assertEqualsMissing(missing.readRecent(2));
    }

    private static void assertEqualsMissing(String text) {
        assertTrue(text.contains("暂无日志"));
    }
}
