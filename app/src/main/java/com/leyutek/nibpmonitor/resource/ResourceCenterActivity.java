package com.leyutek.nibpmonitor.resource;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.leyutek.nibpmonitor.R;

import java.util.EnumMap;
import java.util.Map;

/**
 * Round 3 diagnostic screen: shows real Android permission state, the app's
 * private directories and recent lines from the basic file logger. This is
 * also the integration point that exercises PermissionHelper, AppDirs and
 * AppLogger together.
 */
public class ResourceCenterActivity extends Activity {
    private static final int REQUEST_PERMISSION = 4101;

    private final Map<PermissionKind, TextView> stateViews = new EnumMap<PermissionKind, TextView>(PermissionKind.class);
    private final Map<PermissionKind, Button> permissionButtons = new EnumMap<PermissionKind, Button>(PermissionKind.class);

    private AppDirs mDirs;
    private AppLogger mLogger;
    private TextView mMessage;
    private TextView mLogTail;
    private TextView mLogPath;
    private TextView mDirsState;
    private PermissionKind mPendingKind;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_resource_center);

        mMessage = (TextView) findViewById(R.id.tv_resource_message);
        mDirsState = (TextView) findViewById(R.id.tv_dirs_state);
        mLogTail = (TextView) findViewById(R.id.tv_log_tail);
        mLogPath = (TextView) findViewById(R.id.tv_log_path);

        mDirs = AppDirs.from(getApplicationContext());
        boolean dirsReady = mDirs.ensureBaseDirs();
        mLogger = AppLogger.getInstance(getApplicationContext());
        mLogger.info("ResourceCenter", "resource center opened");

        ((TextView) findViewById(R.id.tv_dir_reports)).setText(mDirs.getReportsDir().getAbsolutePath());
        ((TextView) findViewById(R.id.tv_dir_logs)).setText(mDirs.getLogsDir().getAbsolutePath());
        ((TextView) findViewById(R.id.tv_dir_images)).setText(mDirs.getImagesDir().getAbsolutePath());
        mLogPath.setText(mDirs.getLogFile().getAbsolutePath());

        if (dirsReady) {
            mDirsState.setText(R.string.ui_resource_dirs_ready);
        } else {
            mDirsState.setText(R.string.ui_resource_dirs_failed);
        }

        bindPermission(PermissionKind.BLUETOOTH, R.id.tv_perm_bluetooth_state, R.id.btn_perm_bluetooth);
        bindPermission(PermissionKind.NOTIFICATION, R.id.tv_perm_notification_state, R.id.btn_perm_notification);
        bindPermission(PermissionKind.STORAGE, R.id.tv_perm_storage_state, R.id.btn_perm_storage);

        findViewById(R.id.btn_resource_back).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        findViewById(R.id.btn_open_app_settings).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { PermissionHelper.openAppSettings(ResourceCenterActivity.this); }
        });
        findViewById(R.id.btn_write_log).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                mLogger.info("ResourceCenter", "manual log test " + System.currentTimeMillis());
                refreshLog();
                mMessage.setText(R.string.ui_resource_log_written);
                Toast.makeText(ResourceCenterActivity.this, R.string.ui_resource_log_written_toast, Toast.LENGTH_SHORT).show();
            }
        });

        refreshPermissions();
        refreshLog();
    }

    private void bindPermission(final PermissionKind kind, int stateViewId, int buttonId) {
        stateViews.put(kind, (TextView) findViewById(stateViewId));
        Button button = (Button) findViewById(buttonId);
        permissionButtons.put(kind, button);
        button.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { request(kind); }
        });
    }

    private void request(PermissionKind kind) {
        PermissionHelper.State state = PermissionHelper.getState(this, kind);
        if (state != PermissionHelper.State.NOT_GRANTED) {
            return;
        }
        mPendingKind = kind;
        boolean requested = PermissionHelper.request(this, kind, REQUEST_PERMISSION);
        if (!requested) {
            mPendingKind = null;
            refreshPermissions();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mDirs != null) {
            refreshPermissions();
            refreshLog();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_PERMISSION) return;
        PermissionKind kind = mPendingKind;
        mPendingKind = null;
        refreshPermissions();
        refreshLog();
        if (kind == null) return;

        PermissionHelper.State state = PermissionHelper.getState(this, kind);
        if (state == PermissionHelper.State.GRANTED || state == PermissionHelper.State.NOT_REQUIRED) {
            mMessage.setText(getString(R.string.ui_resource_permission_granted, label(kind)));
            mLogger.info("ResourceCenter", "permission granted: " + kind);
            Toast.makeText(this, getString(R.string.ui_resource_permission_granted, label(kind)), Toast.LENGTH_SHORT).show();
        } else {
            mMessage.setText(getString(R.string.ui_resource_permission_denied, label(kind)));
            mLogger.warn("ResourceCenter", "permission not granted: " + kind);
            if (!PermissionHelper.shouldShowRationale(this, kind)) {
                new AlertDialog.Builder(this)
                        .setTitle(R.string.ui_resource_permission_dialog_title)
                        .setMessage(getString(R.string.ui_resource_permission_dialog_message, label(kind)))
                        .setNegativeButton(R.string.ui_resource_not_now, null)
                        .setPositiveButton(R.string.ui_resource_go_settings, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface dialog, int which) {
                                PermissionHelper.openAppSettings(ResourceCenterActivity.this);
                            }
                        }).show();
            }
        }
    }

    private void refreshPermissions() {
        for (Map.Entry<PermissionKind, TextView> entry : stateViews.entrySet()) {
            PermissionKind kind = entry.getKey();
            TextView stateView = entry.getValue();
            Button button = permissionButtons.get(kind);
            PermissionHelper.State state = PermissionHelper.getState(this, kind);
            if (state == PermissionHelper.State.GRANTED) {
                stateView.setText(R.string.ui_resource_state_granted);
                stateView.setTextColor(getResources().getColor(R.color.ui_success));
                button.setText(R.string.ui_resource_state_granted);
                button.setEnabled(false);
                button.setAlpha(0.55f);
            } else if (state == PermissionHelper.State.NOT_REQUIRED) {
                stateView.setText(R.string.ui_resource_state_not_required);
                stateView.setTextColor(getResources().getColor(R.color.ui_text_secondary));
                button.setText(R.string.ui_resource_state_not_required);
                button.setEnabled(false);
                button.setAlpha(0.55f);
            } else {
                stateView.setText(R.string.ui_resource_010);
                stateView.setTextColor(getResources().getColor(R.color.ui_error));
                button.setText(R.string.ui_resource_011);
                button.setEnabled(true);
                button.setAlpha(1f);
            }
        }
    }

    private void refreshLog() {
        String tail = mLogger.readRecent(8);
        String lastError = mLogger.getLastError();
        if (lastError != null) {
            tail = tail + "\n[logger error] " + lastError;
        }
        mLogTail.setText(tail);
    }

    private static String label(PermissionKind kind) {
        switch (kind) {
            case BLUETOOTH: return "蓝牙扫描（位置）";
            case NOTIFICATION: return "系统通知";
            case STORAGE: return "旧版存储";
            default: return kind.name();
        }
    }
}
