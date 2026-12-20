package com.questcape.core.plan;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** A roadmap tier and its skill goals, sorted from least to most XP remaining. */
public final class PlanStage {
    private final PlanStageTier tier;
    private final List<SkillGoal> goals;
    private final long xpRemaining;
    private final int levelsRemaining;

    PlanStage(PlanStageTier tier, List<SkillGoal> goals) {
        this.tier = Objects.requireNonNull(tier, "tier");
        this.goals = Collections.unmodifiableList(new ArrayList<>(goals));
        long xp = 0L;
        int levels = 0;
        for (SkillGoal goal : this.goals) {
            xp += goal.xpRemaining();
            levels += goal.levelsRemaining();
        }
        this.xpRemaining = xp;
        this.levelsRemaining = levels;
    }

    public PlanStageTier tier() {
        return tier;
    }

    public List<SkillGoal> goals() {
        return goals;
    }

    public long xpRemaining() {
        return xpRemaining;
    }

    public int levelsRemaining() {
        return levelsRemaining;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PlanStage)) {
            return false;
        }
        PlanStage that = (PlanStage) o;
        return tier == that.tier && goals.equals(that.goals);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tier, goals);
    }
}
