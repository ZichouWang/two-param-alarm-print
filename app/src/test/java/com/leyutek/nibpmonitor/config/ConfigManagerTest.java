package com.leyutek.nibpmonitor.config;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ConfigManagerTest {
    @Test
    public void publicFacadeReadsSavesValidatesAndResets() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        ConfigManager manager = ConfigManager.createForTest(store);

        assertEquals(ConfigDefaults.create(), manager.getConfig());
        AppConfig candidate = manager.getConfig().toBuilder().temperatureHighC(37.5).build();
        assertTrue(manager.validateConfig(candidate).isValid());
        assertTrue(manager.saveConfig(candidate).isSuccess());
        assertEquals(candidate, manager.getConfig());
        assertTrue(manager.resetToDefaults().isSuccess());
        assertEquals(ConfigDefaults.create(), manager.getConfig());
    }

    @Test
    public void publicFacadeReturnsValidationResultFromRejectedSave() {
        ConfigManager manager = ConfigManager.createForTest(new InMemoryConfigStore());
        AppConfig invalid = manager.getConfig().toBuilder().pulseLowBpm(200).build();

        ConfigSaveResult result = manager.saveConfig(invalid);

        assertFalse(result.isSuccess());
        assertEquals(ConfigSaveResult.Status.VALIDATION_FAILED, result.getStatus());
        assertTrue(manager.validateConfig(invalid).hasIssueOnField("pulseLowBpm"));
    }
}
