package com.leyutek.nibpmonitor.config;

import android.content.Context;
import android.content.SharedPreferences;
import android.support.test.InstrumentationRegistry;
import android.support.test.runner.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Real Android SharedPreferences check on a connected device/emulator. */
@RunWith(AndroidJUnit4.class)
public class ConfigSharedPreferencesInstrumentedTest {
    @Test
    public void savedSnapshotSurvivesFreshSharedPreferencesAndRepository() {
        Context context = InstrumentationRegistry.getTargetContext();
        String prefsName = "nibp_config_test_" + System.nanoTime();
        SharedPreferences prefs1 = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
        prefs1.edit().clear().commit();
        try {
            ConfigRepository repo1 = new ConfigRepository(new SharedPreferencesConfigStore(prefs1));
            assertEquals(ConfigDefaults.create(), repo1.getConfig());

            AppConfig changed = ConfigDefaults.create().toBuilder()
                    .temperatureHighC(37.5)
                    .retestIntervalMinutes(30)
                    .build();
            assertTrue(repo1.saveConfig(changed).isSuccess());

            SharedPreferences prefs2 = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
            ConfigRepository repo2 = new ConfigRepository(new SharedPreferencesConfigStore(prefs2));
            assertEquals(changed, repo2.getConfig());
            assertNull(repo2.getLastLoadWarning());
        } finally {
            prefs1.edit().clear().commit();
            context.deleteSharedPreferences(prefsName);
        }
    }

    @Test
    public void invalidCandidateDoesNotChangePersistedValue() {
        Context context = InstrumentationRegistry.getTargetContext();
        String prefsName = "nibp_config_test_" + System.nanoTime();
        SharedPreferences prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE);
        prefs.edit().clear().commit();
        try {
            ConfigRepository repo = new ConfigRepository(new SharedPreferencesConfigStore(prefs));
            AppConfig good = ConfigDefaults.create().toBuilder().temperatureHighC(37.5).build();
            assertTrue(repo.saveConfig(good).isSuccess());

            ConfigSaveResult bad = repo.saveConfig(good.toBuilder().temperatureHighC(20.0).build());
            assertEquals(ConfigSaveResult.Status.VALIDATION_FAILED, bad.getStatus());

            ConfigRepository freshReader = new ConfigRepository(
                    new SharedPreferencesConfigStore(context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)));
            assertEquals(good, freshReader.getConfig());
        } finally {
            prefs.edit().clear().commit();
            context.deleteSharedPreferences(prefsName);
        }
    }

    @Test
    public void configManagerInstanceReadsAValidProductionSnapshot() {
        Context context = InstrumentationRegistry.getTargetContext();
        ConfigManager manager = ConfigManager.getInstance(context);
        AppConfig snapshot = manager.getConfig();
        assertTrue(ConfigValidator.validate(snapshot).isValid());
    }
}
