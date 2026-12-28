package com.leyutek.nibpmonitor.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * SQLite schema owner for the measurement, alarm and waveform tables.
 *
 * <p>Production code obtains the single helper through HealthRepository. The
 * package-private name constructor exists only so instrumentation tests can
 * use an isolated database file.
 */
public class AppDatabase extends SQLiteOpenHelper {
    public static final String NAME = "nibpmonitor.db";
    public static final String DATABASE_NAME = NAME;
    public static final int VERSION = 1;

    static final String CREATE_MEASUREMENT_TABLE =
            "CREATE TABLE measurement (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "patient_id TEXT, " +
                    "measured_at INTEGER NOT NULL, " +
                    "temp1 REAL NOT NULL, " +
                    "temp2 REAL NOT NULL, " +
                    "temp1_lead INTEGER NOT NULL DEFAULT 0, " +
                    "temp2_lead INTEGER NOT NULL DEFAULT 0, " +
                    "sys INTEGER NOT NULL DEFAULT 0, " +
                    "dia INTEGER NOT NULL DEFAULT 0, " +
                    "map INTEGER NOT NULL DEFAULT 0, " +
                    "pulse_rate INTEGER NOT NULL DEFAULT 0, " +
                    "has_nibp INTEGER NOT NULL DEFAULT 0, " +
                    "created_at INTEGER NOT NULL" +
                    ")";

    static final String CREATE_ALARM_TABLE =
            "CREATE TABLE alarm (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "measurement_id INTEGER NOT NULL, " +
                    "patient_id TEXT, " +
                    "alarm_type TEXT NOT NULL, " +
                    "grade INTEGER NOT NULL DEFAULT 0, " +
                    "param_value REAL NOT NULL, " +
                    "threshold_value REAL NOT NULL, " +
                    "unit TEXT NOT NULL, " +
                    "message TEXT NOT NULL, " +
                    "alarm_at INTEGER NOT NULL, " +
                    "acknowledged INTEGER NOT NULL DEFAULT 0, " +
                    "FOREIGN KEY(measurement_id) REFERENCES measurement(id) ON DELETE CASCADE" +
                    ")";

    static final String CREATE_WAVEFORM_TABLE =
            "CREATE TABLE waveform (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "measurement_id INTEGER NOT NULL, " +
                    "channel TEXT NOT NULL, " +
                    "sample_index INTEGER NOT NULL, " +
                    "offset_ms INTEGER NOT NULL, " +
                    "value REAL NOT NULL, " +
                    "FOREIGN KEY(measurement_id) REFERENCES measurement(id) ON DELETE CASCADE" +
                    ")";

    static final String CREATE_INDEX_MEASURED_AT =
            "CREATE INDEX idx_measurement_measured_at ON measurement(measured_at)";
    static final String CREATE_INDEX_PATIENT_ID =
            "CREATE INDEX idx_measurement_patient_id ON measurement(patient_id)";
    static final String CREATE_INDEX_ALARM_MEASUREMENT_ID =
            "CREATE INDEX idx_alarm_measurement_id ON alarm(measurement_id)";
    static final String CREATE_INDEX_ALARM_AT =
            "CREATE INDEX idx_alarm_alarm_at ON alarm(alarm_at)";
    static final String CREATE_INDEX_WAVEFORM_LOOKUP =
            "CREATE INDEX idx_waveform_measurement_channel_sample " +
                    "ON waveform(measurement_id, channel, sample_index)";

    public AppDatabase(Context context) {
        this(context, NAME);
    }

    AppDatabase(Context context, String databaseName) {
        super(context.getApplicationContext() == null ? context : context.getApplicationContext(),
                databaseName, null, VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_MEASUREMENT_TABLE);
        db.execSQL(CREATE_ALARM_TABLE);
        db.execSQL(CREATE_WAVEFORM_TABLE);
        db.execSQL(CREATE_INDEX_MEASURED_AT);
        db.execSQL(CREATE_INDEX_PATIENT_ID);
        db.execSQL(CREATE_INDEX_ALARM_MEASUREMENT_ID);
        db.execSQL(CREATE_INDEX_ALARM_AT);
        db.execSQL(CREATE_INDEX_WAVEFORM_LOOKUP);
    }

    /**
     * Migration skeleton. Version 1 is the initial schema; each future schema
     * version must add its own step inside this loop. Never edit a released
     * CREATE statement in place: add a migration here instead.
     */
    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        for (int version = oldVersion + 1; version <= newVersion; version++) {
            switch (version) {
                // case 2:
                //     db.execSQL("ALTER TABLE measurement ADD COLUMN ...");
                //     break;
                default:
                    throw new IllegalStateException(
                            "No migration defined for database version " + version);
            }
        }
    }
}
