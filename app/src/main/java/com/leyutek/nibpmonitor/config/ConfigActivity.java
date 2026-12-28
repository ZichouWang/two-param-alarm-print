package com.leyutek.nibpmonitor.config;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.leyutek.nibpmonitor.R;
import com.leyutek.nibpmonitor.resource.AppLogger;
import com.leyutek.nibpmonitor.resource.ResourceCenterActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Round 2: the threshold and alert-rule settings screen.
 * All values are read from/validated by ConfigManager; this Activity never
 * writes SharedPreferences directly. Saving is explicit (no auto-save).
 */
public class ConfigActivity extends Activity {
    private static final int COLOR_NORMAL = Color.rgb(190, 225, 240);
    private static final int COLOR_DIRTY = Color.rgb(255, 224, 138);
    private static final int COLOR_ERROR = Color.rgb(255, 185, 175);

    private final Map<String, EditText> mFields = new LinkedHashMap<String, EditText>();
    private ConfigManager mConfigManager;
    private AppLogger mLogger;
    private TextView mMessage;
    private TextView mState;
    private boolean mPopulating;
    private boolean mDirty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_config);

        mConfigManager = ConfigManager.getInstance(getApplicationContext());
        mLogger = AppLogger.getInstance(getApplicationContext());
        mLogger.info("ConfigActivity", "config screen opened");
        mMessage = (TextView) findViewById(R.id.tv_config_message);
        mState = (TextView) findViewById(R.id.tv_config_state);

        bindField(R.id.et_temperature_low, ConfigCodec.KEY_TEMPERATURE_LOW);
        bindField(R.id.et_temperature_high, ConfigCodec.KEY_TEMPERATURE_HIGH);
        bindField(R.id.et_systolic_1, ConfigCodec.KEY_SYSTOLIC_GRADE1);
        bindField(R.id.et_systolic_2, ConfigCodec.KEY_SYSTOLIC_GRADE2);
        bindField(R.id.et_systolic_3, ConfigCodec.KEY_SYSTOLIC_GRADE3);
        bindField(R.id.et_diastolic_1, ConfigCodec.KEY_DIASTOLIC_GRADE1);
        bindField(R.id.et_diastolic_2, ConfigCodec.KEY_DIASTOLIC_GRADE2);
        bindField(R.id.et_diastolic_3, ConfigCodec.KEY_DIASTOLIC_GRADE3);
        bindField(R.id.et_pulse_low, ConfigCodec.KEY_PULSE_LOW);
        bindField(R.id.et_pulse_high, ConfigCodec.KEY_PULSE_HIGH);
        bindField(R.id.et_consecutive_count, ConfigCodec.KEY_CONSECUTIVE_ABNORMAL);
        bindField(R.id.et_retest_interval, ConfigCodec.KEY_RETEST_INTERVAL);

        populateFrom(mConfigManager.getConfig());
        String loadWarning = mConfigManager.getLastLoadWarning();
        if (loadWarning != null) {
            mLogger.warn("ConfigActivity", "config load warning: " + loadWarning);
            showLoadWarning(loadWarning);
        } else {
            showNeutralMessage("修改后请点击「保存配置」。");
        }

        findViewById(R.id.btn_config_back).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onBackPressed(); }
        });
        findViewById(R.id.btn_config_save).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { onSaveClicked(); }
        });
        findViewById(R.id.btn_config_reset).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { confirmResetDefaults(); }
        });
        findViewById(R.id.btn_open_resources).setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new android.content.Intent(ConfigActivity.this, ResourceCenterActivity.class));
            }
        });
    }

    private void bindField(int viewId, final String fieldKey) {
        EditText field = (EditText) findViewById(viewId);
        mFields.put(fieldKey, field);
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                if (mPopulating) return;
                markDirty();
            }
        });
    }

    private void populateFrom(AppConfig config) {
        mPopulating = true;
        Map<String, String> values = ConfigFormParser.toRawValues(config);
        for (Map.Entry<String, String> entry : values.entrySet()) {
            EditText field = mFields.get(entry.getKey());
            if (field != null) field.setText(entry.getValue());
        }
        mPopulating = false;
        clearFieldErrors();
        mDirty = false;
        setState("已保存", COLOR_NORMAL);
    }

    private Map<String, String> readRawValues() {
        Map<String, String> raw = new LinkedHashMap<String, String>();
        for (Map.Entry<String, EditText> entry : mFields.entrySet()) {
            raw.put(entry.getKey(), entry.getValue().getText().toString());
        }
        return raw;
    }

    private void markDirty() {
        if (mDirty) return;
        mDirty = true;
        setState("有未保存修改", COLOR_DIRTY);
        showNeutralMessage("有未保存修改。点击「保存配置」进行校验并写入。");
        clearFieldErrors();
    }

    private void onSaveClicked() {
        ConfigFormParser.ParseResult parsed = ConfigFormParser.parse(readRawValues());
        if (!parsed.isValid()) {
            showValidation(parsed.getValidation());
            return;
        }
        ConfigSaveResult result = mConfigManager.saveConfig(parsed.getConfig());
        if (result.isSuccess()) {
            mDirty = false;
            clearFieldErrors();
            setState("已保存", COLOR_NORMAL);
            mMessage.setText("配置已保存到本机。");
            mMessage.setTextColor(getResources().getColor(R.color.ui_success));
            mLogger.info("ConfigActivity", "config saved");
            Toast.makeText(this, "配置已保存", Toast.LENGTH_SHORT).show();
        } else if (result.getStatus() == ConfigSaveResult.Status.VALIDATION_FAILED) {
            showValidation(result.getValidation());
        } else {
            mLogger.warn("ConfigActivity", "config save failed: " + result.getMessage());
            mMessage.setText(result.getMessage());
            mMessage.setTextColor(getResources().getColor(R.color.ui_error));
            Toast.makeText(this, "保存失败：" + result.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void confirmResetDefaults() {
        new AlertDialog.Builder(this)
                .setTitle("恢复默认配置？")
                .setMessage("所有阈值与规则会回到演示默认值，并覆盖已保存的配置。")
                .setNegativeButton("取消", null)
                .setPositiveButton("恢复默认", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) {
                        ConfigSaveResult result = mConfigManager.resetToDefaults();
                        if (result.isSuccess()) {
                            populateFrom(mConfigManager.getConfig());
                            mLogger.info("ConfigActivity", "config reset to demo defaults");
                            mMessage.setText("已恢复演示默认配置并保存。");
                            mMessage.setTextColor(getResources().getColor(R.color.ui_success));
                            Toast.makeText(ConfigActivity.this, "已恢复默认配置", Toast.LENGTH_SHORT).show();
                        } else {
                            mMessage.setText(result.getMessage());
                            mMessage.setTextColor(getResources().getColor(R.color.ui_error));
                        }
                    }
                }).show();
    }

    private void showValidation(ValidationResult validation) {
        clearFieldErrors();
        List<String> messages = new ArrayList<String>();
        for (ValidationResult.Issue issue : validation.getIssues()) {
            EditText field = mFields.get(issue.getField());
            if (field != null) field.setError(issue.getMessage());
            if (!messages.contains(issue.getMessage())) messages.add(issue.getMessage());
        }
        String summary = joinMessages(messages);
        mMessage.setText(getString(R.string.ui_config_validation_summary, summary));
        mMessage.setTextColor(getResources().getColor(R.color.ui_error));
        setState("请检查输入", COLOR_ERROR);
    }

    private String joinMessages(List<String> messages) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < messages.size(); i++) {
            if (i > 0) sb.append("；");
            sb.append(messages.get(i));
        }
        return sb.toString();
    }

    private void showNeutralMessage(String text) {
        mMessage.setText(text);
        mMessage.setTextColor(getResources().getColor(R.color.ui_text_secondary));
    }

    private void clearFieldErrors() {
        for (EditText field : mFields.values()) field.setError(null);
    }

    private void setState(String text, int color) {
        mState.setText(text);
        mState.setTextColor(color);
    }

    @Override
    protected void onRestoreInstanceState(Bundle savedInstanceState) {
        // Framework restores the EditText values after onStart. Suppress the
        // dirty watcher during that step, then derive the visible state from
        // the actual text so a restored unsaved draft never says "已保存".
        mPopulating = true;
        super.onRestoreInstanceState(savedInstanceState);
        mPopulating = false;
        mDirty = !readRawValues().equals(ConfigFormParser.toRawValues(mConfigManager.getConfig()));
        clearFieldErrors();
        if (mDirty) {
            setState("有未保存修改", COLOR_DIRTY);
            showNeutralMessage("有未保存修改。点击「保存配置」进行校验并写入。");
        } else if (mConfigManager.getLastLoadWarning() != null) {
            showLoadWarning(mConfigManager.getLastLoadWarning());
        } else {
            setState("已保存", COLOR_NORMAL);
            showNeutralMessage("修改后请点击「保存配置」。");
        }
    }

    private void showLoadWarning(String warning) {
        setState("已回退默认值", COLOR_ERROR);
        mMessage.setText(getString(R.string.ui_config_load_warning, warning));
        mMessage.setTextColor(getResources().getColor(R.color.ui_error));
    }

    @Override
    public void onBackPressed() {
        if (!mDirty) {
            super.onBackPressed();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("放弃未保存的修改？")
                .setMessage("返回后，这些修改不会生效。")
                .setNegativeButton("继续编辑", null)
                .setPositiveButton("放弃并返回", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface dialog, int which) { finish(); }
                }).show();
    }
}
