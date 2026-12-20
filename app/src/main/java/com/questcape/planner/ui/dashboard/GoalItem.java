package com.questcape.planner.ui.dashboard;

import com.questcape.core.model.Skill;
import com.questcape.core.plan.SkillGoal;

import java.util.Objects;

/** One skill goal card; {@code expanded} controls whether the milestone checklist is shown. */
public final class GoalItem implements DashboardItem {
    private final SkillGoal goal;
    private final boolean expanded;

    public GoalItem(SkillGoal goal, boolean expanded) {
        this.goal = goal;
        this.expanded = expanded;
    }

    @Override
    public String key() {
        return "goal:" + goal.skill().name();
    }

    public SkillGoal goal() {
        return goal;
    }

    public Skill skill() {
        return goal.skill();
    }

    public boolean expanded() {
        return expanded;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof GoalItem)) {
            return false;
        }
        GoalItem that = (GoalItem) o;
        return expanded == that.expanded && goal.equals(that.goal);
    }

    @Override
    public int hashCode() {
        return Objects.hash(goal, expanded);
    }
}
