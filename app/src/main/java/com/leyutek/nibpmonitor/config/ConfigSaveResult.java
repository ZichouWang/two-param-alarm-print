package com.leyutek.nibpmonitor.config;

/** Outcome of a save or reset operation. */
public final class ConfigSaveResult {
    public enum Status { SUCCESS, VALIDATION_FAILED, STORAGE_FAILED }

    private final Status status;
    private final ValidationResult validation;
    private final String message;

    private ConfigSaveResult(Status status, ValidationResult validation, String message) {
        this.status = status;
        this.validation = validation;
        this.message = message;
    }

    public static ConfigSaveResult success() {
        return new ConfigSaveResult(Status.SUCCESS, ValidationResult.ok(), "配置已保存");
    }

    public static ConfigSaveResult validationFailure(ValidationResult validation) {
        return new ConfigSaveResult(Status.VALIDATION_FAILED, validation, "配置校验失败：" + validation.getSummary());
    }

    public static ConfigSaveResult storageFailure(String message) {
        return new ConfigSaveResult(Status.STORAGE_FAILED, ValidationResult.ok(), message);
    }

    public boolean isSuccess() { return status == Status.SUCCESS; }
    public Status getStatus() { return status; }
    public ValidationResult getValidation() { return validation; }
    public String getMessage() { return message; }

    @Override
    public String toString() { return "ConfigSaveResult{" + status + ", " + message + '}'; }
}
