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
            mDirsState.setText("目录就绪：3 个私有目录可写（Context.getFilesDir() 内）");
        } else {
            mDirsState.setText("目录创建失败，请检查设备存储");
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
                mMessage.setText("已写入一条测试日志。");
                Toast.makeText(ResourceCenterActivity.this, "已写入测试日志", Toast.LENGTH_SHORT).show();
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
            mMessage.setText("已授权：" + label(kind));
            mLogger.info("ResourceCenter", "permission granted: " + kind);
            Toast.makeText(this, "已授权：" + label(kind), Toast.LENGTH_SHORT).show();
        } else {
            mMessage.setText("未授权：" + label(kind) + "。可以重试，或到系统设置中开启。");
            mLogger.warn("ResourceCenter", "permission not granted: " + kind);
            if (!PermissionHelper.shouldShowRationale(this, kind)) {
                new AlertDialog.Builder(this)
                        .setTitle("权限仍未开启")
                        .setMessage("可以在系统应用设置中为该应用开启「" + label(kind) + "」相关权限。")
                        .setNegativeButton("暂不", null)
                        .setPositiveButton("去设置", new DialogInterface.OnClickListener() {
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
                stateView.setText("已授权");
                stateView.setTextColor(getResources().getColor(R.color.ui_success));
                button.setText("已授权");
                button.setEnabled(false);
                button.setAlpha(0.55f);
            } else if (state == PermissionHelper.State.NOT_REQUIRED) {
                stateView.setText("无需授权");
                stateView.setTextColor(getResources().getColor(R.color.ui_text_secondary));
                button.setText("无需授权");
                button.setEnabled(false);
                button.setAlpha(0.55f);
            } else {
                stateView.setText("未授权");
                stateView.setTextColor(getResources().getColor(R.color.ui_error));
                button.setText("申请");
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
