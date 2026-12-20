package com.questcape.core.plan;

import com.questcape.core.checklist.ChecklistState;
import com.questcape.core.model.Skill;
import com.questcape.core.requirements.SkillRequirement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * One unmet skill target: current vs. target level, XP remaining, the reason
 * (key quests, boost note, training options) and a level-by-level checklist.
 */
public final class SkillGoal {
    private final SkillRequirement requirement;
    private final int currentLevel;
    private final long currentXp;
    private final int targetLevel;
    private final long targetXp;
    private final int levelsRemaining;
    private final long xpRemaining;
    private final List<Milestone> milestones;
    private final int checkedMilestones;

    SkillGoal(SkillRequirement requirement, int currentLevel, long currentXp,
              long targetXp, List<Milestone> milestones) {
        this.requirement = requirement;
        this.currentLevel = currentLevel;
        this.currentXp = currentXp;
        this.targetLevel = requirement.targetLevel();
        this.targetXp = targetXp;
        this.levelsRemaining = targetLevel - currentLevel;
        this.xpRemaining = Math.max(0L, targetXp - currentXp);
        this.milestones = Collections.unmodifiableList(new ArrayList<>(milestones));
        int checked = 0;
        for (Milestone milestone : this.milestones) {
            if (milestone.checked()) {
                checked++;
            }
        }
        this.checkedMilestones = checked;
    }

    public Skill skill() {
        return requirement.skill();
    }

    public SkillRequirement requirement() {
        return requirement;
    }

    public int currentLevel() {
        return currentLevel;
    }

    public long currentXp() {
        return currentXp;
    }

    public int targetLevel() {
        return targetLevel;
    }

    public long targetXp() {
        return targetXp;
    }

    public int levelsRemaining() {
        return levelsRemaining;
    }

    public long xpRemaining() {
        return xpRemaining;
    }

    public List<Milestone> milestones() {
        return milestones;
    }

    public int milestoneCount() {
        return milestones.size();
    }

    public int checkedMilestones() {
        return checkedMilestones;
    }

    public boolean isChecklistComplete() {
        return checkedMilestones == milestones.size();
    }

    /** First unchecked milestone in level order, or {@code null} when everything is ticked. */
    public Milestone firstUncheckedMilestone() {
        for (Milestone milestone : milestones) {
            if (!milestone.checked()) {
                return milestone;
            }
        }
        return null;
    }

    /** Checklist completion fraction in [0, 1]. */
    public double checklistFraction() {
        if (milestones.isEmpty()) {
            return 1.0;
        }
        return (double) checkedMilestones / (double) milestones.size();
    }

    /** Milestone key for a target level of this goal, e.g. {@code AGILITY:65}. */
    public String milestoneKey(int level) {
        return ChecklistState.milestoneKey(skill(), level);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SkillGoal)) {
            return false;
        }
        SkillGoal that = (SkillGoal) o;
        return currentLevel == that.currentLevel
                && currentXp == that.currentXp
                && targetLevel == that.targetLevel
                && targetXp == that.targetXp
                && requirement.equals(that.requirement)
                && milestones.equals(that.milestones);
    }

    @Override
    public int hashCode() {
        return Objects.hash(requirement, currentLevel, currentXp, targetLevel, targetXp, milestones);
    }

    @Override
    public String toString() {
        return "SkillGoal{" + skill() + " " + currentLevel + "->" + targetLevel
                + ", xpRemaining=" + xpRemaining + ", checked=" + checkedMilestones
                + "/" + milestones.size() + '}';
    }
}
