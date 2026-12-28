package com.leyutek.nibpmonitor.resource;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class AppDirsTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void ensuresAllPrivateDirectoriesAndAllowsRepeatedCalls() {
        AppDirs dirs = new AppDirs(temp.getRoot());
        assertTrue(dirs.ensureBaseDirs());
        assertTrue(dirs.getReportsDir().isDirectory());
        assertTrue(dirs.getLogsDir().isDirectory());
        assertTrue(dirs.getImagesDir().isDirectory());
        assertTrue(dirs.ensureBaseDirs());
        assertTrue(dirs.getLogFile().getParentFile().equals(dirs.getLogsDir()));
    }

    @Test
    public void reportsFailureIfAPathIsBlockedByAFile() throws Exception {
        File blocker = new File(temp.getRoot(), AppDirs.LOGS);
        assertTrue(blocker.createNewFile());
        AppDirs dirs = new AppDirs(temp.getRoot());
        assertFalse(dirs.ensureBaseDirs());
    }

    @Test
    public void ensureDirectoryRejectsNullAndRegularFile() throws Exception {
        assertFalse(AppDirs.ensureDirectory(null));
        File f = temp.newFile("notdir");
        assertFalse(AppDirs.ensureDirectory(f));
        assertNotNull(temp.getRoot());
    }
}
