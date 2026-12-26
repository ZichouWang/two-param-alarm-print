package com.leyutek.nibpmonitor.resource;

/**
 * Pure-Java permission requirements by Android API level. Kept free of
 * android.* calls so every compatibility rule is covered by JVM unit tests.
 *
 * <p>Bluetooth: because the project stays at targetSdk 28, the legacy
 * location-based scan permission path still applies. Do not jump to the
 * Android 12 BLUETOOTH_SCAN model without a team targetSdk decision.
 */
public final class PermissionPolicy {
    public static final String FINE_LOCATION = "android.permission.ACCESS_FINE_LOCATION";
    public static final String COARSE_LOCATION = "android.permission.ACCESS_COARSE_LOCATION";
    public static final String POST_NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS";
    public static final String WRITE_EXTERNAL_STORAGE = "android.permission.WRITE_EXTERNAL_STORAGE";

    private PermissionPolicy() {
    }

    /** Returns all runtime permissions needed for this kind on the given API level. */
    public static String[] requiredPermissions(PermissionKind kind, int sdkInt) {
        switch (kind) {
            case BLUETOOTH:
                return new String[]{FINE_LOCATION, COARSE_LOCATION};
            case NOTIFICATION:
                if (sdkInt >= 33) return new String[]{POST_NOTIFICATIONS};
                return new String[0];
            case STORAGE:
                // The app-private directories need no permission on API 29+.
                if (sdkInt < 29) return new String[]{WRITE_EXTERNAL_STORAGE};
                return new String[0];
            default:
                throw new IllegalArgumentException("Unknown permission kind: " + kind);
        }
    }

    /** True only when every recorded grant result is GRANTED. Empty is not enough. */
    public static boolean allGranted(int[] grantResults) {
        if (grantResults == null || grantResults.length == 0) return false;
        for (int result : grantResults) {
            if (result != 0) return false; // PackageManager.PERMISSION_GRANTED == 0
        }
        return true;
    }
}
