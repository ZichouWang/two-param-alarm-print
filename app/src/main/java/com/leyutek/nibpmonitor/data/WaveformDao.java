package com.leyutek.nibpmonitor.data;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.DatabaseUtils;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.List;

/**
 * Synchronous CRUD for waveform samples. Samples are ordered by sample_index
 * inside their channel so the replay view can draw them without sorting again.
 */
public class WaveformDao {
    public static final String TABLE = "waveform";
    static final String COL_ID = "id";
    static final String COL_MEASUREMENT_ID = "measurement_id";
    static final String COL_CHANNEL = "channel";
    static final String COL_SAMPLE_INDEX = "sample_index";
    static final String COL_OFFSET_MS = "offset_ms";
    static final String COL_VALUE = "value";

    private final AppDatabase database;

    public WaveformDao(AppDatabase database) {
        if (database == null) throw new IllegalArgumentException("database == null");
        this.database = database;
    }

    public long insert(WaveformSample sample) {
        return insert(database.getWritableDatabase(), sample);
    }

    long insert(SQLiteDatabase db, WaveformSample sample) {
        if (sample == null) throw new IllegalArgumentException("sample == null");
        return db.insertOrThrow(TABLE, null, valuesFor(sample));
    }

    public int insertBatch(List<WaveformSample> samples) {
        if (samples == null) throw new IllegalArgumentException("samples == null");
        SQLiteDatabase db = database.getWritableDatabase();
        db.beginTransaction();
        try {
            int inserted = insertBatch(db, samples);
            db.setTransactionSuccessful();
            return inserted;
        } finally {
            db.endTransaction();
        }
    }

    int insertBatch(SQLiteDatabase db, List<WaveformSample> samples) {
        int inserted = 0;
        for (WaveformSample sample : samples) {
            insert(db, sample);
            inserted++;
        }
        return inserted;
    }

    public int update(WaveformSample sample) {
        if (sample == null) throw new IllegalArgumentException("sample == null");
        if (sample.getId() <= 0) throw new IllegalArgumentException("sample id must be > 0");
        return database.getWritableDatabase().update(TABLE, valuesFor(sample),
                COL_ID + " = ?", new String[]{String.valueOf(sample.getId())});
    }

    public int delete(long id) {
        return database.getWritableDatabase().delete(TABLE, COL_ID + " = ?",
                new String[]{String.valueOf(id)});
    }

    public WaveformSample queryById(long id) {
        Cursor cursor = database.getReadableDatabase().query(TABLE, null, COL_ID + " = ?",
                new String[]{String.valueOf(id)}, null, null, null, "1");
        try {
            return cursor.moveToFirst() ? read(cursor) : null;
        } finally {
            cursor.close();
        }
    }

    public List<WaveformSample> queryAll() {
        Cursor cursor = database.getReadableDatabase().query(TABLE, null, null, null,
                null, null, COL_MEASUREMENT_ID + " ASC, " + COL_CHANNEL + " ASC, " +
                        COL_SAMPLE_INDEX + " ASC, " + COL_ID + " ASC");
        try {
            return readAll(cursor);
        } finally {
            cursor.close();
        }
    }

    public List<WaveformSample> queryByMeasurementId(long measurementId) {
        Cursor cursor = database.getReadableDatabase().query(TABLE, null,
                COL_MEASUREMENT_ID + " = ?", new String[]{String.valueOf(measurementId)},
                null, null,
                "CASE " + COL_CHANNEL +
                        " WHEN '" + WaveformSample.CHANNEL_TEMP1 + "' THEN 1" +
                        " WHEN '" + WaveformSample.CHANNEL_TEMP2 + "' THEN 2" +
                        " WHEN '" + WaveformSample.CHANNEL_CUFF + "' THEN 3" +
                        " ELSE 4 END ASC, " + COL_SAMPLE_INDEX + " ASC, " + COL_ID + " ASC");
        try {
            return readAll(cursor);
        } finally {
            cursor.close();
        }
    }

    public List<WaveformSample> queryByMeasurementAndChannel(long measurementId, String channel) {
        Cursor cursor = database.getReadableDatabase().query(TABLE, null,
                COL_MEASUREMENT_ID + " = ? AND " + COL_CHANNEL + " = ?",
                new String[]{String.valueOf(measurementId), channel},
                null, null, COL_SAMPLE_INDEX + " ASC, " + COL_ID + " ASC");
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

    /**
     * Returns counts per channel and the longest channel offset for one
     * measurement. Missing channels are represented by zero counts.
     */
    public WaveformSummary summarizeByMeasurementId(long measurementId) {
        int temp1 = 0;
        int temp2 = 0;
        int cuff = 0;
        long durationMs = 0L;
        Cursor cursor = database.getReadableDatabase().rawQuery(
                "SELECT " + COL_CHANNEL + ", COUNT(*) AS sample_count, " +
                        "MAX(" + COL_OFFSET_MS + ") AS max_offset FROM " + TABLE +
                        " WHERE " + COL_MEASUREMENT_ID + " = ? GROUP BY " + COL_CHANNEL,
                new String[]{String.valueOf(measurementId)});
        try {
            while (cursor.moveToNext()) {
                String channel = cursor.getString(0);
                int count = cursor.getInt(1);
                long maxOffset = cursor.isNull(2) ? 0L : cursor.getLong(2);
                if (WaveformSample.CHANNEL_TEMP1.equals(channel)) {
                    temp1 = count;
                } else if (WaveformSample.CHANNEL_TEMP2.equals(channel)) {
                    temp2 = count;
                } else if (WaveformSample.CHANNEL_CUFF.equals(channel)) {
                    cuff = count;
                }
                if (maxOffset > durationMs) durationMs = maxOffset;
            }
        } finally {
            cursor.close();
        }
        return new WaveformSummary(measurementId, cuff, temp1, temp2, durationMs);
    }

    private static ContentValues valuesFor(WaveformSample s) {
        ContentValues values = new ContentValues();
        values.put(COL_MEASUREMENT_ID, s.getMeasurementId());
        values.put(COL_CHANNEL, s.getChannel());
        values.put(COL_SAMPLE_INDEX, s.getSampleIndex());
        values.put(COL_OFFSET_MS, s.getOffsetMs());
        values.put(COL_VALUE, s.getValue());
        return values;
    }

    private static List<WaveformSample> readAll(Cursor cursor) {
        List<WaveformSample> result = new ArrayList<WaveformSample>();
        while (cursor.moveToNext()) {
            result.add(read(cursor));
        }
        return result;
    }

    private static WaveformSample read(Cursor c) {
        return WaveformSample.builder()
                .id(c.getLong(c.getColumnIndexOrThrow(COL_ID)))
                .measurementId(c.getLong(c.getColumnIndexOrThrow(COL_MEASUREMENT_ID)))
                .channel(c.getString(c.getColumnIndexOrThrow(COL_CHANNEL)))
                .sampleIndex(c.getInt(c.getColumnIndexOrThrow(COL_SAMPLE_INDEX)))
                .offsetMs(c.getLong(c.getColumnIndexOrThrow(COL_OFFSET_MS)))
                .value(c.getDouble(c.getColumnIndexOrThrow(COL_VALUE)))
                .build();
    }
}
