package com.questcape.planner.ui.dashboard;

import com.questcape.core.plan.PlanStageTier;

import java.util.Objects;

/** Header for one roadmap stage. */
public final class StageHeaderItem implements DashboardItem {
    private final PlanStageTier tier;
    private final int goalCount;
    private final int levelsRemaining;
    private final long xpRemaining;

    public StageHeaderItem(PlanStageTier tier, int goalCount, int levelsRemaining, long xpRemaining) {
        this.tier = tier;
        this.goalCount = goalCount;
        this.levelsRemaining = levelsRemaining;
        this.xpRemaining = xpRemaining;
    }

    @Override
    public String key() {
        return "stage:" + tier.name();
    }

    public PlanStageTier tier() {
        return tier;
    }

    public int goalCount() {
        return goalCount;
    }

    public int levelsRemaining() {
        return levelsRemaining;
    }

    public long xpRemaining() {
        return xpRemaining;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof StageHeaderItem)) {
            return false;
        }
        StageHeaderItem that = (StageHeaderItem) o;
        return goalCount == that.goalCount
                && levelsRemaining == that.levelsRemaining
                && xpRemaining == that.xpRemaining
                && tier == that.tier;
    }

    @Override
    public int hashCode() {
        return Objects.hash(tier, goalCount, levelsRemaining, xpRemaining);
    }
}
