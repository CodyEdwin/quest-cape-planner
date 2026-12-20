package com.questcape.core.plan;

import java.util.Objects;

/**
 * A non-skill Quest Cape requirement: combat level 85, the Warriors' Guild
 * Attack+Strength gate, or the manually tracked 200 quest points.
 */
public final class ExtraRequirement {
    public enum Status {
        MET,
        NOT_MET,
        MANUAL
    }

    private final String id;
    private final String title;
    private final String detail;
    private final String currentValue;
    private final String targetValue;
    private final Status status;
    private final boolean manuallyChecked;
    private final String checklistKey;

    public ExtraRequirement(String id, String title, String detail,
                            String currentValue, String targetValue,
                            Status status, boolean manuallyChecked, String checklistKey) {
        this.id = Objects.requireNonNull(id, "id");
        this.title = Objects.requireNonNull(title, "title");
        this.detail = Objects.requireNonNull(detail, "detail");
        this.currentValue = Objects.requireNonNull(currentValue, "currentValue");
        this.targetValue = Objects.requireNonNull(targetValue, "targetValue");
        this.status = Objects.requireNonNull(status, "status");
        this.manuallyChecked = manuallyChecked;
        this.checklistKey = checklistKey;
        if (status == Status.MANUAL && (checklistKey == null || checklistKey.isEmpty())) {
            throw new IllegalArgumentException("Manual extras need a checklist key");
        }
    }

    public String id() {
        return id;
    }

    public String title() {
        return title;
    }

    public String detail() {
        return detail;
    }

    public String currentValue() {
        return currentValue;
    }

    public String targetValue() {
        return targetValue;
    }

    public Status status() {
        return status;
    }

    public boolean isManual() {
        return status == Status.MANUAL;
    }

    public boolean isSatisfied() {
        return isManual() ? manuallyChecked : status == Status.MET;
    }

    public boolean manuallyChecked() {
        return manuallyChecked;
    }

    public String checklistKey() {
        return checklistKey;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ExtraRequirement)) {
            return false;
        }
        ExtraRequirement that = (ExtraRequirement) o;
        return manuallyChecked == that.manuallyChecked
                && id.equals(that.id)
                && title.equals(that.title)
                && detail.equals(that.detail)
                && currentValue.equals(that.currentValue)
                && targetValue.equals(that.targetValue)
                && status == that.status
                && Objects.equals(checklistKey, that.checklistKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, detail, currentValue, targetValue, status, manuallyChecked, checklistKey);
    }
}
