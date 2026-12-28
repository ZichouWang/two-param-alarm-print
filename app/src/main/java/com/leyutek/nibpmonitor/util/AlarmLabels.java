package com.leyutek.nibpmonitor.util;

import com.leyutek.nibpmonitor.data.AlarmRecord;

import java.util.List;

/** Shared, non-diagnostic display names for the stored alarm type codes. */
public final class AlarmLabels {
    private AlarmLabels() {
    }

    public static String displayName(String alarmType) {
        if (AlarmRecord.TYPE_TEMP_HIGH.equals(alarmType)) return "体温偏高";
        if (AlarmRecord.TYPE_TEMP_LOW.equals(alarmType)) return "体温偏低";
        if (AlarmRecord.TYPE_SYS_GRADE1.equals(alarmType)) return "收缩压 1 级";
        if (AlarmRecord.TYPE_SYS_GRADE2.equals(alarmType)) return "收缩压 2 级";
        if (AlarmRecord.TYPE_SYS_GRADE3.equals(alarmType)) return "收缩压 3 级";
        if (AlarmRecord.TYPE_DIA_GRADE1.equals(alarmType)) return "舒张压 1 级";
        if (AlarmRecord.TYPE_DIA_GRADE2.equals(alarmType)) return "舒张压 2 级";
        if (AlarmRecord.TYPE_DIA_GRADE3.equals(alarmType)) return "舒张压 3 级";
        if (AlarmRecord.TYPE_PULSE_HIGH.equals(alarmType)) return "脉率偏高";
        if (AlarmRecord.TYPE_PULSE_LOW.equals(alarmType)) return "脉率偏低";
        return alarmType == null ? "未知异常" : alarmType;
    }

    public static String gradeLabel(int grade) {
        return grade > 0 ? grade + "级" : "—";
    }

    /** Comma-separated type names for compact table cells. */
    public static String summary(List<AlarmRecord> alarms) {
        if (alarms == null || alarms.isEmpty()) return "无";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < alarms.size(); i++) {
            if (i > 0) out.append("、");
            out.append(displayName(alarms.get(i).getAlarmType()));
        }
        return out.toString();
    }
}
