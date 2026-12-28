package com.leyutek.nibpmonitor.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import com.leyutek.nibpmonitor.util.DateRanges;

import java.util.ArrayList;
import java.util.List;

/** Synchronous CRUD for alarm rows; failures propagate as SQLite exceptions. */
public class AlarmDao {
    public static final String TABLE = "alarm";
    static final String COL_ID = "id";
    static final String COL_MEASUREMENT_ID = "measurement_id";
    static final String COL_PATIENT_ID = "patient_id";
    static final String COL_ALARM_TYPE = "alarm_type";
    static final String COL_GRADE = "grade";
    static final String COL_PARAM_VALUE = "param_value";
    static final String COL_THRESHOLD_VALUE = "threshold_value";
    static final String COL_UNIT = "unit";
    static final String COL_MESSAGE = "message";
    static final String COL_ALARM_AT = "alarm_at";
    static final String COL_ACKNOWLEDGED = "acknowledged";

    private final AppDatabase database;

    public AlarmDao(AppDatabase database) {
        if (database == null) throw new IllegalArgumentException("database == null");
        this.database = database;
    }

    public long insert(AlarmRecord alarm) {
        return insert(database.getWritableDatabase(), alarm);
    }

    long insert(SQLiteDatabase db, AlarmRecord alarm) {
        if (alarm == null) throw new IllegalArgumentException("alarm == null");
        return db.insertOrThrow(TABLE, null, valuesFor(alarm));
    }

    public int insertBatch(List<AlarmRecord> alarms) {
        if (alarms == null) throw new IllegalArgumentException("alarms == null");
        SQLiteDatabase db = database.getWritableDatabase();
        db.beginTransaction();
        try {
            int inserted = insertBatch(db, alarms);
            db.setTransactionSuccessful();
            return inserted;
        } finally {
            db.endTransaction();
        }
    }

    int insertBatch(SQLiteDatabase db, List<AlarmRecord> alarms) {
        int inserted = 0;
        for (AlarmRecord alarm : alarms) {
            insert(db, alarm);
            inserted++;
        }
        return inserted;
    }

    public int update(AlarmRecord alarm) {
        if (alarm == null) throw new IllegalArgumentException("alarm == null");
        if (alarm.getId() <= 0) throw new IllegalArgumentException("alarm id must be > 0");
        return database.getWritableDatabase().update(TABLE, valuesFor(alarm),
                COL_ID + " = ?", new String[]{String.valueOf(alarm.getId())});
    }

    public int delete(long id) {
        return database.getWritableDatabase().delete(TABLE, COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public AlarmRecord queryById(long id) {
        Cursor cursor = database.getReadableDatabase().query(TABLE, null, COL_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null, "1");
        try {
            return cursor.moveToFirst() ? read(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    public List<AlarmRecord> queryAll() {
        Cursor cursor = database.getReadableDatabase().query(TABLE, null, null, null,
                null, null, COL_ALARM_AT + " DESC, " + COL_ID + " DESC");
        try {
            return readAll(cursor);
        } finally {
            cursor.close();
        }
    }

    public List<AlarmRecord> queryByRange(long startInclusive, long endExclusive) {
        Cursor cursor = database.getReadableDatabase().query(TABLE, null,
                COL_ALARM_AT + " >= ? AND " + COL_ALARM_AT + " < ?",
                new String[]{String.valueOf(startInclusive), String.valueOf(endExclusive)},
                null, null, COL_ALARM_AT + " DESC, " + COL_ID + " DESC");
        try {
            return readAll(cursor);
        } finally {
            cursor.close();
        }
    }

    public List<AlarmRecord> queryByDay(long dayStartMillis) {
        return queryByRange(dayStartMillis, DateRanges.endExclusive(dayStartMillis));
    }

    /** Oldest first, convenient for reading a record's alarm timeline. */
    public List<AlarmRecord> queryByMeasurementId(long measurementId) {
        Cursor cursor = database.getReadableDatabase().query(TABLE, null,
                COL_MEASUREMENT_ID + " = ?", new String[]{String.valueOf(measurementId)},
                null, null, COL_ALARM_AT + " ASC, " + COL_ID + " ASC");
        try {
            return readAll(cursor);
        } finally {
            cursor.close();
        }
    }

    public long count() {
        return DatabaseUtils.queryNumEntries(database.getReadableDatabase(), TABLE);
    }

    public long countByMeasurementId(long measurementId) {
        return DatabaseUtils.queryNumEntries(database.getReadableDatabase(), TABLE,
                COL_MEASUREMENT_ID + " = ?", new String[]{String.valueOf(measurementId)});
    }

    private static ContentValues valuesFor(AlarmRecord a) {
        ContentValues values = new ContentValues();
        values.put(COL_MEASUREMENT_ID, a.getMeasurementId());
        if (a.getPatientId() == null) {
            values.putNull(COL_PATIENT_ID);
        } else {
            values.put(COL_PATIENT_ID, a.getPatientId());
        }
        values.put(COL_ALARM_TYPE, a.getAlarmType());
        values.put(COL_GRADE, a.getGrade());
        values.put(COL_PARAM_VALUE, a.getParamValue());
        values.put(COL_THRESHOLD_VALUE, a.getThresholdValue());
        values.put(COL_UNIT, a.getUnit());
        values.put(COL_MESSAGE, a.getMessage());
        values.put(COL_ALARM_AT, a.getAlarmAt());
        values.put(COL_ACKNOWLEDGED, a.isAcknowledged() ? 1 : 0);
        return values;
    }

    private static List<AlarmRecord> readAll(Cursor cursor) {
        List<AlarmRecord> result = new ArrayList<AlarmRecord>();
        while (cursor.moveToNext()) {
            result.add(read(cursor));
        }
        return result;
    }

    private static AlarmRecord read(Cursor c) {
        return AlarmRecord.builder()
                .id(c.getLong(c.getColumnIndexOrThrow(COL_ID)))
                .measurementId(c.getLong(c.getColumnIndexOrThrow(COL_MEASUREMENT_ID)))
                .patientId(c.isNull(c.getColumnIndexOrThrow(COL_PATIENT_ID))
                        ? null : c.getString(c.getColumnIndexOrThrow(COL_PATIENT_ID)))
                .alarmType(c.getString(c.getColumnIndexOrThrow(COL_ALARM_TYPE)))
                .grade(c.getInt(c.getColumnIndexOrThrow(COL_GRADE)))
                .paramValue(c.getDouble(c.getColumnIndexOrThrow(COL_PARAM_VALUE)))
                .thresholdValue(c.getDouble(c.getColumnIndexOrThrow(COL_THRESHOLD_VALUE)))
                .unit(c.getString(c.getColumnIndexOrThrow(COL_UNIT)))
                .message(c.getString(c.getColumnIndexOrThrow(COL_MESSAGE)))
                .alarmAt(c.getLong(c.getColumnIndexOrThrow(COL_ALARM_AT)))
                .acknowledged(c.getInt(c.getColumnIndexOrThrow(COL_ACKNOWLEDGED)) != 0)
                .build();
    }
}
