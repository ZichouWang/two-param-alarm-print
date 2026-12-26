package com.leyutek.nibpmonitor.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Result of validating a candidate configuration snapshot. */
public final class ValidationResult {
    public static final class Issue {
        private final String field;
        private final String message;

        public Issue(String field, String message) {
            this.field = field;
            this.message = message;
        }

        public String getField() { return field; }
        public String getMessage() { return message; }

        @Override
        public String toString() { return field + ": " + message; }
    }

    private final List<Issue> issues;

    public ValidationResult(List<Issue> issues) {
        this.issues = Collections.unmodifiableList(new ArrayList<Issue>(issues));
    }

    public static ValidationResult ok() {
        return new ValidationResult(Collections.<Issue>emptyList());
    }

    public boolean isValid() { return issues.isEmpty(); }
    public List<Issue> getIssues() { return issues; }

    public boolean hasIssueOnField(String field) {
        for (Issue issue : issues) {
            if (issue.getField().equals(field)) return true;
        }
        return false;
    }

    public String getSummary() {
        if (issues.isEmpty()) return "OK";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < issues.size(); i++) {
            if (i > 0) sb.append("; ");
            sb.append(issues.get(i).getField()).append(": ").append(issues.get(i).getMessage());
        }
        return sb.toString();
    }

    @Override
    public String toString() { return "ValidationResult{" + getSummary() + '}'; }
}
