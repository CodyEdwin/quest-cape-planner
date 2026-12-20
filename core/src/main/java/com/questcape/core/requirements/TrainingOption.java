package com.questcape.core.requirements;

import java.util.Objects;

/**
 * One way to train a skill: a short cost/effort tag (for example
 * {@code "Budget · relaxed"}), a method title and a practical description.
 */
public final class TrainingOption {
    private final String tag;
    private final String title;
    private final String detail;

    public TrainingOption(String tag, String title, String detail) {
        if (tag == null || tag.trim().isEmpty()) {
            throw new IllegalArgumentException("tag must not be empty");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("title must not be empty");
        }
        if (detail == null || detail.trim().isEmpty()) {
            throw new IllegalArgumentException("detail must not be empty");
        }
        this.tag = tag.trim();
        this.title = title.trim();
        this.detail = detail.trim();
    }

    /** Short cost/effort label such as "Fast · expensive" or "Budget · relaxed". */
    public String tag() {
        return tag;
    }

    public String title() {
        return title;
    }

    public String detail() {
        return detail;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof TrainingOption)) {
            return false;
        }
        TrainingOption that = (TrainingOption) o;
        return tag.equals(that.tag) && title.equals(that.title) && detail.equals(that.detail);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tag, title, detail);
    }

    @Override
    public String toString() {
        return "TrainingOption{" + tag + ": " + title + '}';
    }
}
