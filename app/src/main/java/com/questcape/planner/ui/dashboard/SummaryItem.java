package com.questcape.planner.ui.dashboard;

import java.util.Objects;

/** Hero summary card: overall XP progress and headline counts. */
public final class SummaryItem implements DashboardItem {
    private final int percent;
    private final int metSkillCount;
    private final int totalSkillCount;
    private final int remainingSkillCount;
    private final int levelsRemaining;
    private final long xpRemaining;
    private final int checkedMilestones;
    private final int totalMilestones;
    private final boolean allSkillTargetsMet;

    public SummaryItem(int percent, int metSkillCount, int totalSkillCount,
                       int remainingSkillCount, int levelsRemaining, long xpRemaining,
                       int checkedMilestones, int totalMilestones, boolean allSkillTargetsMet) {
        this.percent = percent;
        this.metSkillCount = metSkillCount;
        this.totalSkillCount = totalSkillCount;
        this.remainingSkillCount = remainingSkillCount;
        this.levelsRemaining = levelsRemaining;
        this.xpRemaining = xpRemaining;
        this.checkedMilestones = checkedMilestones;
        this.totalMilestones = totalMilestones;
        this.allSkillTargetsMet = allSkillTargetsMet;
    }

    @Override
    public String key() {
        return "summary";
    }

    public int percent() {
        return percent;
    }

    public int metSkillCount() {
        return metSkillCount;
    }

    public int totalSkillCount() {
        return totalSkillCount;
    }

    public int remainingSkillCount() {
        return remainingSkillCount;
    }

    public int levelsRemaining() {
        return levelsRemaining;
    }

    public long xpRemaining() {
        return xpRemaining;
    }

    public int checkedMilestones() {
        return checkedMilestones;
    }

    public int totalMilestones() {
        return totalMilestones;
    }

    public boolean allSkillTargetsMet() {
        return allSkillTargetsMet;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SummaryItem)) {
            return false;
        }
        SummaryItem that = (SummaryItem) o;
        return percent == that.percent
                && metSkillCount == that.metSkillCount
                && totalSkillCount == that.totalSkillCount
                && remainingSkillCount == that.remainingSkillCount
                && levelsRemaining == that.levelsRemaining
                && xpRemaining == that.xpRemaining
                && checkedMilestones == that.checkedMilestones
                && totalMilestones == that.totalMilestones
                && allSkillTargetsMet == that.allSkillTargetsMet;
    }

    @Override
    public int hashCode() {
        return Objects.hash(percent, metSkillCount, totalSkillCount, remainingSkillCount,
                levelsRemaining, xpRemaining, checkedMilestones, totalMilestones, allSkillTargetsMet);
    }
}
