package com.leyutek.nibpmonitor.config;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ConfigRepositoryTest {
    @Rule
    public TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void freshStoreReturnsDefaultsWithoutWarning() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        ConfigRepository repo = new ConfigRepository(store);

        assertEquals(ConfigDefaults.create(), repo.getConfig());
        assertNull(repo.getLastLoadWarning());
    }

    @Test
    public void validSaveUpdatesCurrentSnapshotAndStore() throws Exception {
        InMemoryConfigStore store = new InMemoryConfigStore();
        ConfigRepository repo = new ConfigRepository(store);
        AppConfig candidate = ConfigDefaults.create().toBuilder().temperatureHighC(37.5).build();

        ConfigSaveResult result = repo.saveConfig(candidate);

        assertTrue(result.isSuccess());
        assertEquals(candidate, repo.getConfig());
        assertEquals(candidate, ConfigCodec.decode(store.value));
    }

    @Test
    public void invalidSaveIsRejectedAndOldValueIsKept() throws Exception {
        InMemoryConfigStore store = new InMemoryConfigStore();
        ConfigRepository repo = new ConfigRepository(store);
        AppConfig old = repo.getConfig().toBuilder().temperatureHighC(37.5).build();
        assertTrue(repo.saveConfig(old).isSuccess());
        int writesBefore = store.writeCalls;
        String storedBefore = store.value;

        ConfigSaveResult result = repo.saveConfig(old.toBuilder().temperatureHighC(20.0).build());

        assertEquals(ConfigSaveResult.Status.VALIDATION_FAILED, result.getStatus());
        assertTrue(result.getValidation().hasIssueOnField("temperatureHighC"));
        assertEquals(old, repo.getConfig());
        assertEquals(writesBefore, store.writeCalls);
        assertEquals(storedBefore, store.value);
    }

    @Test
    public void failedWriteLeavesCurrentAndPersistedValueUntouched() throws Exception {
        InMemoryConfigStore store = new InMemoryConfigStore();
        ConfigRepository repo = new ConfigRepository(store);
        AppConfig old = repo.getConfig().toBuilder().temperatureHighC(37.5).build();
        assertTrue(repo.saveConfig(old).isSuccess());
        String storedBefore = store.value;
        store.failWrite = true;

        ConfigSaveResult result = repo.saveConfig(old.toBuilder().temperatureHighC(37.8).build());

        assertEquals(ConfigSaveResult.Status.STORAGE_FAILED, result.getStatus());
        assertEquals(old, repo.getConfig());
        assertEquals(storedBefore, store.value);
    }

    @Test
    public void resetToDefaultsWritesThroughSamePath() throws Exception {
        InMemoryConfigStore store = new InMemoryConfigStore();
        ConfigRepository repo = new ConfigRepository(store);
        AppConfig changed = ConfigDefaults.create().toBuilder().temperatureHighC(37.7).build();
        assertTrue(repo.saveConfig(changed).isSuccess());

        ConfigSaveResult result = repo.resetToDefaults();

        assertTrue(result.isSuccess());
        assertEquals(ConfigDefaults.create(), repo.getConfig());
        assertEquals(ConfigDefaults.create(), ConfigCodec.decode(store.value));
    }

    @Test
    public void corruptStoredSnapshotFallsBackToDefaultsWithoutOverwriting() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        store.value = "temperatureHighC=broken";
        ConfigRepository repo = new ConfigRepository(store);

        assertEquals(ConfigDefaults.create(), repo.getConfig());
        assertNotNull(repo.getLastLoadWarning());
        assertEquals("temperatureHighC=broken", store.value);
    }

    @Test
    public void missingKnownFieldFallsBackAndProducesAVisibleWarning() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        store.value = ConfigCodec.encode(ConfigDefaults.create())
                .replace("temperatureHighC=37.3\n", "");
        String original = store.value;
        ConfigRepository repo = new ConfigRepository(store);

        assertEquals(ConfigDefaults.TEMPERATURE_HIGH_C, repo.getConfig().getTemperatureHighC(), 0.0);
        assertNotNull(repo.getLastLoadWarning());
        assertTrue(repo.getLastLoadWarning().contains("temperatureHighC"));
        assertEquals(original, store.value);
    }

    @Test
    public void readExceptionFallsBackToDefaults() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        store.failRead = true;
        ConfigRepository repo = new ConfigRepository(store);

        assertEquals(ConfigDefaults.create(), repo.getConfig());
        assertNotNull(repo.getLastLoadWarning());
    }

    @Test
    public void successfulSaveClearsPreviousLoadWarning() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        store.value = "not-valid";
        ConfigRepository repo = new ConfigRepository(store);
        repo.getConfig();
        assertNotNull(repo.getLastLoadWarning());

        assertTrue(repo.saveConfig(ConfigDefaults.create().toBuilder().temperatureHighC(37.4).build()).isSuccess());

        assertNull(repo.getLastLoadWarning());
    }

    @Test
    public void lastSaveWinsWhenSavingRepeatedly() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        ConfigRepository repo = new ConfigRepository(store);
        AppConfig first = ConfigDefaults.create().toBuilder().temperatureHighC(37.4).build();
        AppConfig second = ConfigDefaults.create().toBuilder().temperatureHighC(37.6).build();

        assertTrue(repo.saveConfig(first).isSuccess());
        assertTrue(repo.saveConfig(second).isSuccess());

        assertEquals(second, repo.getConfig());
    }

    @Test
    public void persistedSnapshotIsReadableByANewRepositoryFromSameFile() throws Exception {
        File file = new File(temporaryFolder.getRoot(), "app_config_snapshot.txt");
        ConfigRepository firstRepo = new ConfigRepository(new TemporaryFileConfigStore(file));
        AppConfig changed = ConfigDefaults.create().toBuilder()
                .temperatureHighC(37.6).retestIntervalMinutes(30).build();

        assertTrue(firstRepo.saveConfig(changed).isSuccess());
        ConfigRepository secondRepo = new ConfigRepository(new TemporaryFileConfigStore(file));

        assertEquals(changed, secondRepo.getConfig());
        assertNull(secondRepo.getLastLoadWarning());
    }

    @Test
    public void invalidSaveBeforeAnyLoadStillAllowsReadingStoredValue() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        store.value = ConfigCodec.encode(ConfigDefaults.create().toBuilder().temperatureHighC(37.5).build());
        ConfigRepository repo = new ConfigRepository(store);

        assertEquals(ConfigSaveResult.Status.VALIDATION_FAILED,
                repo.saveConfig(ConfigDefaults.create().toBuilder().temperatureHighC(20.0).build()).getStatus());
        assertEquals(37.5, repo.getConfig().getTemperatureHighC(), 0.0);
    }

    @Test
    public void blankStoredSnapshotFallsBackToDefaultsWithWarning() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        store.value = "   \n  ";
        ConfigRepository repo = new ConfigRepository(store);

        assertEquals(ConfigDefaults.create(), repo.getConfig());
        assertNotNull(repo.getLastLoadWarning());
        assertEquals("   \n  ", store.value);
    }

    @Test
    public void unsupportedStoredVersionFallsBackWithWarning() {
        InMemoryConfigStore store = new InMemoryConfigStore();
        store.value = ConfigCodec.encode(ConfigDefaults.create()).replace("schemaVersion=1", "schemaVersion=0");
        ConfigRepository repo = new ConfigRepository(store);

        assertEquals(ConfigDefaults.create(), repo.getConfig());
        assertNotNull(repo.getLastLoadWarning());
    }

    @Test
    public void failedStatusThatMutatedTheStoreIsRolledBackToPreviousSnapshot() {
        AndroidLikeCommitStore store = new AndroidLikeCommitStore();
        ConfigRepository repo = new ConfigRepository(store);
        AppConfig old = ConfigDefaults.create().toBuilder().temperatureHighC(37.5).build();
        assertTrue(repo.saveConfig(old).isSuccess());
        store.failNextWrites = 1; // SharedPreferencesImpl.commitToMemory() already changed the map

        ConfigSaveResult result = repo.saveConfig(old.toBuilder().temperatureHighC(37.8).build());

        assertEquals(ConfigSaveResult.Status.STORAGE_FAILED, result.getStatus());
        assertEquals(old, repo.getConfig());
        assertEquals(ConfigCodec.encode(old), store.value);
    }

    @Test
    public void failedStatusThatMutatedTheStoreIsRolledBackEvenIfRollbackWriteFails() {
        AndroidLikeCommitStore store = new AndroidLikeCommitStore();
        ConfigRepository repo = new ConfigRepository(store);
        AppConfig old = ConfigDefaults.create().toBuilder().temperatureHighC(37.5).build();
        assertTrue(repo.saveConfig(old).isSuccess());
        store.failNextWrites = 2; // initial write and rollback write both return false after mutation

        ConfigSaveResult result = repo.saveConfig(old.toBuilder().temperatureHighC(37.8).build());

        assertEquals(ConfigSaveResult.Status.STORAGE_FAILED, result.getStatus());
        assertEquals(old, repo.getConfig());
        assertEquals(ConfigCodec.encode(old), store.value);
    }

    @Test
    public void concurrentSavesAndReadsNeverThrowOrExposeInvalidState() throws Exception {
        final ConfigRepository repo = new ConfigRepository(new InMemoryConfigStore());
        ExecutorService pool = Executors.newFixedThreadPool(4);
        List<Future<?>> futures = new ArrayList<Future<?>>();
        for (int i = 0; i < 4; i++) {
            final int index = i;
            futures.add(pool.submit(new Runnable() {
                @Override public void run() {
                    for (int j = 0; j < 50; j++) {
                        AppConfig candidate = ConfigDefaults.create().toBuilder()
                                .temperatureHighC(37.01 + index * 0.1).build();
                        assertTrue(repo.saveConfig(candidate).isSuccess());
                        assertTrue(ConfigValidator.validate(repo.getConfig()).isValid());
                    }
                }
            }));
        }
        try {
            for (Future<?> f : futures) f.get(10, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        assertTrue(ConfigValidator.validate(repo.getConfig()).isValid());
    }

    /** Simulates android.app.SharedPreferencesImpl: memory changes before commit() reports failure. */
    private static final class AndroidLikeCommitStore implements ConfigStore {
        String value;
        int failNextWrites;

        @Override public String read() { return value; }

        @Override
        public boolean write(String snapshot) {
            value = snapshot;
            if (failNextWrites > 0) {
                failNextWrites--;
                return false;
            }
            return true;
        }
    }

    /** Minimal real-file test double used to prove the snapshot survives a new reader. */
    private static final class TemporaryFileConfigStore implements ConfigStore {
        private final File file;

        TemporaryFileConfigStore(File file) { this.file = file; }

        @Override
        public String read() {
            if (!file.exists()) return null;
            try {
                return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }

        @Override
        public boolean write(String snapshot) {
            try {
                byte[] bytes = snapshot.getBytes(StandardCharsets.UTF_8);
                Files.write(file.toPath(), bytes);
                return true;
            } catch (IOException e) {
                return false;
            }
        }
    }
}
