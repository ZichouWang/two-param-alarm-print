package com.leyutek.nibpmonitor.resource;

import android.content.Context;
import android.os.Build;
import android.support.test.InstrumentationRegistry;
import android.support.test.runner.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class ResourceInfrastructureInstrumentedTest {
    @Test
    public void appPrivateDirectoriesExistAndAreWritableOnDevice() {
        Context context = InstrumentationRegistry.getTargetContext();
        AppDirs dirs = AppDirs.from(context);

        assertTrue(dirs.ensureBaseDirs());
        assertTrue(dirs.getReportsDir().isDirectory());
        assertTrue(dirs.getLogsDir().isDirectory());
        assertTrue(dirs.getImagesDir().isDirectory());
        String root = context.getFilesDir().getAbsolutePath();
        assertTrue(dirs.getReportsDir().getAbsolutePath().startsWith(root + File.separator));
    }

    @Test
    public void appLoggerWritesToTheRealDeviceLogFile() {
        Context context = InstrumentationRegistry.getTargetContext();
        AppLogger logger = AppLogger.getInstance(context);
        String marker = "instrumentation marker " + System.nanoTime();

        logger.info("Instrumented", marker);

        assertTrue(logger.readRecent(20).contains(marker));
        assertTrue(logger.getLogFile().length() > 0);
    }

    @Test
    public void permissionHelperReadsRealSystemStatesOnDevice() {
        Context context = InstrumentationRegistry.getTargetContext();

        PermissionHelper.State bluetooth = PermissionHelper.getState(context, PermissionKind.BLUETOOTH);
        PermissionHelper.State notification = PermissionHelper.getState(context, PermissionKind.NOTIFICATION);
        PermissionHelper.State storage = PermissionHelper.getState(context, PermissionKind.STORAGE);

        assertTrue(bluetooth == PermissionHelper.State.GRANTED
                || bluetooth == PermissionHelper.State.NOT_GRANTED);
        assertTrue(notification == PermissionHelper.State.GRANTED
                || notification == PermissionHelper.State.NOT_GRANTED
                || notification == PermissionHelper.State.NOT_REQUIRED);
        if (Build.VERSION.SDK_INT >= 29) {
            assertEquals(PermissionHelper.State.NOT_REQUIRED, storage);
        }
    }
}
