package com.leyutek.nibpmonitor.resource;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.support.v4.app.ActivityCompat;
import android.support.v4.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

/** Single Android entry point for checking, requesting and guiding permissions. */
public final class PermissionHelper {
    public enum State { GRANTED, NOT_GRANTED, NOT_REQUIRED }

    private PermissionHelper() {
    }

    public static State getState(Context context, PermissionKind kind) {
        String[] required = PermissionPolicy.requiredPermissions(kind, Build.VERSION.SDK_INT);
        if (required.length == 0) return State.NOT_REQUIRED;
        for (String permission : required) {
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                return State.NOT_GRANTED;
            }
        }
        return State.GRANTED;
    }

    public static boolean isGranted(Context context, PermissionKind kind) {
        State state = getState(context, kind);
        return state == State.GRANTED || state == State.NOT_REQUIRED;
    }

    public static String[] missingPermissions(Context context, PermissionKind kind) {
        String[] required = PermissionPolicy.requiredPermissions(kind, Build.VERSION.SDK_INT);
        List<String> missing = new ArrayList<String>();
        for (String permission : required) {
            if (ContextCompat.checkSelfPermission(context, permission) != PackageManager.PERMISSION_GRANTED) {
                missing.add(permission);
            }
        }
        return missing.toArray(new String[missing.size()]);
    }

    /** Requests only the missing permissions. Returns false if there is nothing to ask. */
    public static boolean request(Activity activity, PermissionKind kind, int requestCode) {
        String[] missing = missingPermissions(activity, kind);
        if (missing.length == 0) return false;
        ActivityCompat.requestPermissions(activity, missing, requestCode);
        return true;
    }

    /** After a denial, false usually means the user chose "don't ask again". */
    public static boolean shouldShowRationale(Activity activity, PermissionKind kind) {
        String[] required = PermissionPolicy.requiredPermissions(kind, Build.VERSION.SDK_INT);
        for (String permission : required) {
            if (ContextCompat.checkSelfPermission(activity, permission) != PackageManager.PERMISSION_GRANTED
                    && ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)) {
                return true;
            }
        }
        return false;
    }

    public static void openAppSettings(Activity activity) {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", activity.getPackageName(), null));
        activity.startActivity(intent);
    }
}
