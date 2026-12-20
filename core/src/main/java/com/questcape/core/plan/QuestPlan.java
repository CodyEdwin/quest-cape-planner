package com.questcape.core.plan;

import com.questcape.core.model.PlayerStats;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Complete computed roadmap for one character: active skill goals grouped into
 * stages, extra requirements (combat, Warriors' Guild, quest points) and totals.
 */
public final class QuestPlan {
    private final PlayerStats stats;
    private final List<PlanStage> stages;
    private final List<SkillGoal> goals;
    private final List<ExtraRequirement> extras;
    private final int metSkillCount;
    private final int totalSkillCount;
    private final long xpRemaining;
    private final int levelsRemaining;
    private final int totalMilestones;
    private final int checkedMilestones;

    QuestPlan(PlayerStats stats, List<PlanStage> stages, List<ExtraRequirement> extras,
              int metSkillCount, int totalSkillCount) {
        this.stats = Objects.requireNonNull(stats, "stats");
        this.stages = Collections.unmodifiableList(new ArrayList<>(stages));
        this.extras = Collections.unmodifiableList(new ArrayList<>(extras));
        List<SkillGoal> allGoals = new ArrayList<>();
        long xp = 0L;
        int levels = 0;
        int totalSteps = 0;
        int checkedSteps = 0;
        for (PlanStage stage : this.stages) {
            for (SkillGoal goal : stage.goals()) {
                allGoals.add(goal);
                xp += goal.xpRemaining();
                levels += goal.levelsRemaining();
                totalSteps += goal.milestoneCount();
                checkedSteps += goal.checkedMilestones();
            }
        }
        this.goals = Collections.unmodifiableList(allGoals);
        this.metSkillCount = metSkillCount;
        this.totalSkillCount = totalSkillCount;
        this.xpRemaining = xp;
        this.levelsRemaining = levels;
        this.totalMilestones = totalSteps;
        this.checkedMilestones = checkedSteps;
    }

    public PlayerStats stats() {
        return stats;
    }

    public List<PlanStage> stages() {
        return stages;
    }

    /** Active goals flattened in roadmap order. */
    public List<SkillGoal> goals() {
        return goals;
    }

    public List<ExtraRequirement> extras() {
        return extras;
    }

    public int metSkillCount() {
        return metSkillCount;
    }

    public int totalSkillCount() {
        return totalSkillCount;
    }

    public int remainingSkillCount() {
        return goals.size();
    }

    public long xpRemaining() {
        return xpRemaining;
    }

    public int levelsRemaining() {
        return levelsRemaining;
    }

    public int totalMilestones() {
        return totalMilestones;
    }

    public int checkedMilestones() {
        return checkedMilestones;
    }

    public boolean allSkillTargetsMet() {
        return goals.isEmpty();
    }

    public int completedExtraCount() {
        int count = 0;
        for (ExtraRequirement extra : extras) {
            if (extra.isSatisfied()) {
                count++;
            }
        }
        return count;
    }

    /** First goal in roadmap order, or {@code null} when every skill target is met. */
    public SkillGoal firstGoal() {
        return goals.isEmpty() ? null : goals.get(0);
    }

    /**
     * First goal in roadmap order whose checklist is not yet fully ticked. When all
     * milestones are ticked but the highscores have not been refreshed this returns
     * {@code null}; compare with {@link #goals()} to distinguish "refresh to confirm"
     * from "all done".
     */
    public SkillGoal nextGoal() {
        for (SkillGoal goal : goals) {
            if (!goal.isChecklistComplete()) {
                return goal;
            }
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof QuestPlan)) {
            return false;
        }
        QuestPlan that = (QuestPlan) o;
        return stages.equals(that.stages) && extras.equals(that.extras) && stats.equals(that.stats);
    }

    @Override
    public int hashCode() {
        return Objects.hash(stats, stages, extras);
    }
}
