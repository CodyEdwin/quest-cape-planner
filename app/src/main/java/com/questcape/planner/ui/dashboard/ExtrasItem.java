package com.questcape.planner.ui.dashboard;

import com.questcape.core.plan.ExtraRequirement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Card grouping the non-skill requirements (combat, Warriors' Guild, quest points). */
public final class ExtrasItem implements DashboardItem {
    private final List<ExtraRequirement> extras;

    public ExtrasItem(List<ExtraRequirement> extras) {
        this.extras = Collections.unmodifiableList(new ArrayList<>(extras));
    }

    @Override
    public String key() {
        return "extras";
    }

    public List<ExtraRequirement> extras() {
        return extras;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ExtrasItem)) {
            return false;
        }
        return extras.equals(((ExtrasItem) o).extras);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extras);
    }
}
