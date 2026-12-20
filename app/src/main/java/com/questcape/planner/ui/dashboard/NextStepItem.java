package com.questcape.planner.ui.dashboard;

import com.questcape.core.model.Skill;

import java.util.Objects;

/**
 * "Up next" card: either the first unchecked milestone of the next goal, or a
 * prompt to refresh highscores once every step has been ticked.
 */
public final class NextStepItem implements DashboardItem {
    private final boolean refreshPrompt;
    private final Skill skill;
    private final int currentLevel;
    private final int targetLevel;
    private final int milestoneLevel;
    private final long xpToMilestone;
    private final int checkedSteps;
    private final int totalSteps;

    private NextStepItem(boolean refreshPrompt, Skill skill, int currentLevel, int targetLevel,
                         int milestoneLevel, long xpToMilestone, int checkedSteps, int totalSteps) {
        this.refreshPrompt = refreshPrompt;
        this.skill = skill;
        this.currentLevel = currentLevel;
        this.targetLevel = targetLevel;
        this.milestoneLevel = milestoneLevel;
        this.xpToMilestone = xpToMilestone;
        this.checkedSteps = checkedSteps;
        this.totalSteps = totalSteps;
    }

    public static NextStepItem milestone(Skill skill, int currentLevel, int targetLevel,
                                         int milestoneLevel, long xpToMilestone,
                                         int checkedSteps, int totalSteps) {
        return new NextStepItem(false, skill, currentLevel, targetLevel, milestoneLevel,
                xpToMilestone, checkedSteps, totalSteps);
    }

    public static NextStepItem refreshPrompt(int totalSteps) {
        return new NextStepItem(true, null, 0, 0, 0, 0L, totalSteps, totalSteps);
    }

    @Override
    public String key() {
        return "next_step";
    }

    public boolean isRefreshPrompt() {
        return refreshPrompt;
    }

    public Skill skill() {
        return skill;
    }

    public int currentLevel() {
        return currentLevel;
    }

    public int targetLevel() {
        return targetLevel;
    }

    public int milestoneLevel() {
        return milestoneLevel;
    }

    public long xpToMilestone() {
        return xpToMilestone;
    }

    public int checkedSteps() {
        return checkedSteps;
    }

    public int totalSteps() {
        return totalSteps;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof NextStepItem)) {
            return false;
        }
        NextStepItem that = (NextStepItem) o;
        return refreshPrompt == that.refreshPrompt
                && currentLevel == that.currentLevel
                && targetLevel == that.targetLevel
                && milestoneLevel == that.milestoneLevel
                && xpToMilestone == that.xpToMilestone
                && checkedSteps == that.checkedSteps
                && totalSteps == that.totalSteps
                && skill == that.skill;
    }

    @Override
    public int hashCode() {
        return Objects.hash(refreshPrompt, skill, currentLevel, targetLevel, milestoneLevel,
                xpToMilestone, checkedSteps, totalSteps);
    }
}
